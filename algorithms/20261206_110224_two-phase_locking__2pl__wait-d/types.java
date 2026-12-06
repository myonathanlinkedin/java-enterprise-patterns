package tpm;

import java.util.Objects;

/** Transaction state in Two‑Phase Locking */
enum TxState {
    GROWING,
    SHRINKING,
    COMMITTED,
    ABORTED
}

/** Lock mode */
enum LockMode {
    SHARED,
    EXCLUSIVE
}

/** Represents a transaction with a unique timestamp */
final class Transaction {
    private final long timestamp;
    private TxState state;

    Transaction(long timestamp) {
        this.timestamp = timestamp;
        this.state = TxState.GROWING;
    }

    long getTimestamp() {
        return timestamp;
    }

    TxState getState() {
        return state;
    }

    void setState(TxState newState) {
        this.state = newState;
    }

    @Override
    public String toString() {
        return "Tx{" + timestamp + ", " + state + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Transaction)) return false;
        Transaction that = (Transaction) o;
        return timestamp == that.timestamp;
    }

    @Override
    public int hashCode() {
        return Objects.hash(timestamp);
    }
}

/** Internal request record kept in the wait‑queue */
final class LockRequest {
    final Transaction tx;
    final LockMode mode;

    LockRequest(Transaction tx, LockMode mode) {
        this.tx = tx;
        this.mode = mode;
    }
}
