package tpm;

import java.util.*;

/**
 * Two‑Phase Locking manager with Wait‑Die deadlock prevention.
 *
 * Guarantees:
 * - No deadlock (wait‑die rule)
 * - Strict 2PL (no lock acquisition after shrinking)
 */
public class LockManager {
    /** Global monotonic timestamp generator */
    private long tsCounter = 0L;

    /** Mapping from resource identifier to its lock state */
    private final Map<String, LockTableEntry> lockTable = new HashMap<>();

    /** Mapping from transaction to the set of resources it currently holds */
    private final Map<Transaction, Set<String>> txLocks = new HashMap<>();

    /** Starts a new transaction and returns it */
    public Transaction beginTransaction() {
        Transaction tx = new Transaction(++tsCounter);
        txLocks.put(tx, new HashSet<>());
        return tx;
    }

    /** Request a shared lock */
    public boolean lockShared(Transaction tx, String resource) {
        return requestLock(tx, resource, LockMode.SHARED);
    }

    /** Request an exclusive lock */
    public boolean lockExclusive(Transaction tx, String resource) {
        return requestLock(tx, resource, LockMode.EXCLUSIVE);
    }

    /** Release a lock held by a transaction */
    public void unlock(Transaction tx, String resource) {
        Objects.requireNonNull(tx);
        Objects.requireNonNull(resource);
        if (tx.getState() == TxState.ABORTED || tx.getState() == TxState.COMMITTED) {
            // No operation needed; transaction already finished.
            return;
        }

        LockTableEntry entry = lockTable.get(resource);
        if (entry == null) {
            throw new IllegalStateException("Unlock on non‑existent lock entry");
        }

        boolean removed = entry.release(tx);
        if (!removed) {
            throw new IllegalStateException("Transaction does not hold lock on resource: " + resource);
        }

        txLocks.get(tx).remove(resource);

        // Transition to shrinking phase if this is the first release
        if (tx.getState() == TxState.GROWING) {
            tx.setState(TxState.SHRINKING);
        }

        // Try to grant waiting requests now that a lock may be free
        grantWaitingRequests(resource);
    }

    /** Commit a transaction (strict 2PL: release all locks) */
    public void commit(Transaction tx) {
        Objects.requireNonNull(tx);
        if (tx.getState() == TxState.ABORTED) {
            throw new IllegalStateException("Cannot commit an aborted transaction");
        }
        // Release all held locks
        Set<String> held = new HashSet<>(txLocks.getOrDefault(tx, Collections.emptySet()));
        for (String r : held) {
            unlock(tx, r);
        }
        tx.setState(TxState.COMMITTED);
        txLocks.remove(tx);
    }

    /** Abort a transaction (release all locks) */
    public void abort(Transaction tx) {
        Objects.requireNonNull(tx);
        // Release all held locks
        Set<String> held = new HashSet<>(txLocks.getOrDefault(tx, Collections.emptySet()));
        for (String r : held) {
            // Direct release without triggering waiting grants to avoid cascading aborts
            LockTableEntry entry = lockTable.get(r);
            if (entry != null) {
                entry.forceRelease(tx);
            }
        }
        tx.setState(TxState.ABORTED);
        txLocks.remove(tx);
        // After abort, try to grant waiting requests for all affected resources
        for (String r : held) {
            grantWaitingRequests(r);
        }
    }

    /** Internal lock request handling */
    private boolean requestLock(Transaction tx, String resource, LockMode mode) {
        Objects.requireNonNull(tx);
        Objects.requireNonNull(resource);
        Objects.requireNonNull(mode);

        if (tx.getState() == TxState.ABORTED) {
            return false;
        }
        if (tx.getState() == TxState.SHRINKING) {
            // 2PL violation: cannot acquire new locks after shrinking
            abort(tx);
            return false;
        }

        LockTableEntry entry = lockTable.computeIfAbsent(resource, k -> new LockTableEntry());

        synchronized (entry) {
            if (entry.canGrant(tx, mode)) {
                entry.grant(tx, mode);
                txLocks.get(tx).add(resource);
                return true;
            } else {
                // Conflict exists – apply wait‑die rule
                if (tx.getTimestamp() < entry.oldestHolderTimestamp()) {
                    // Older transaction may wait
                    entry.enqueue(new LockRequest(tx, mode));
                    // Transaction stays in GROWING state while waiting
                    return false; // Indicate that lock is not yet granted
                } else {
                    // Younger transaction must abort (die)
                    abort(tx);
                    return false;
                }
            }
        }
    }

    /** After a lock release, try to satisfy waiting requests in FIFO order */
    private void grantWaitingRequests(String resource) {
        LockTableEntry entry = lockTable.get(resource);
        if (entry == null) return;

        synchronized (entry) {
            Iterator<LockRequest> it = entry.waitQueue.iterator();
            while (it.hasNext()) {
                LockRequest req = it.next();
                if (entry.canGrant(req.tx, req.mode)) {
                    entry.grant(req.tx, req.mode);
                    txLocks.get(req.tx).add(resource);
                    it.remove();
                } else {
                    // The first waiting request cannot be granted now; stop scanning
                    break;
                }
            }
        }
    }

    /** Internal representation of a lock on a single resource */
    private static class LockTableEntry {
        /** Transactions currently holding the lock */
        private final Set<Transaction> holders = new HashSet<>();
        /** Current mode (if any holders) */
        private LockMode currentMode = null;
        /** FIFO queue of waiting requests */
        private final Deque<LockRequest> waitQueue = new ArrayDeque<>();

        /** Checks if a lock can be granted immediately */
        boolean canGrant(Transaction tx, LockMode mode) {
            if (holders.isEmpty()) {
                return true;
            }
            if (holders.contains(tx)) {
                // Re‑entrant request: same transaction already holds lock
                // Allow shared→shared trivially; exclusive→exclusive trivially.
                // Upgrade from shared to exclusive only if this tx is the sole holder.
                if (currentMode == LockMode.SHARED && mode == LockMode.EXCLUSIVE) {
                    return holders.size() == 1;
                }
                return true;
            }
            // Conflict detection
            if (currentMode == LockMode.SHARED && mode == LockMode.SHARED) {
                return true; // multiple shared allowed
            }
            return false; // any exclusive involvement conflicts
        }

        /** Grants the lock to the transaction */
        void grant(Transaction tx, LockMode mode) {
            holders.add(tx);
            currentMode = mode == LockMode.EXCLUSIVE ? LockMode.EXCLUSIVE : currentMode;
        }

        /** Releases a lock held by a transaction; returns true if it was held */
        boolean release(Transaction tx) {
            boolean removed = holders.remove(tx);
            if (holders.isEmpty()) {
                currentMode = null;
            } else if (currentMode == LockMode.EXCLUSIVE) {
                // Exclusive lock should never have multiple holders; but guard anyway
                currentMode = null;
            }
            return removed;
        }

        /** Force release without affecting waiting queue (used on abort) */
        void forceRelease(Transaction tx) {
            holders.remove(tx);
            if (holders.isEmpty()) {
                currentMode = null;
            }
        }

        /** Returns the smallest timestamp among current holders */
        long oldestHolderTimestamp() {
            return holders.stream()
                    .mapToLong(Transaction::getTimestamp)
                    .min()
                    .orElse(Long.MAX_VALUE);
        }
    }
}
