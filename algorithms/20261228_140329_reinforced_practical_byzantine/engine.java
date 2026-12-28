package pbft;

import pbft.Types.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Core PBFT engine that simulates message passing among replicas.
 */
public class Engine {

    /** Number of replicas (N = 3f + 1). */
    private final int N;
    /** Maximum number of Byzantine replicas tolerated. */
    private final int f;
    /** All replicas in the system. */
    private final List<Replica> replicas = new ArrayList<>();
    /** Global message queue used for deterministic delivery. */
    private final Queue<Delivery> messageQueue = new ArrayDeque<>();

    /**
     * Simple container for a message destined to a replica.
     */
    private static final class Delivery {
        final int destinationId;
        final Message message;

        Delivery(int destinationId, Message message) {
            this.destinationId = destinationId;
            this.message = message;
        }
    }

    /**
     * Constructs an engine with the given fault tolerance.
     *
     * @param f maximum number of Byzantine replicas (must satisfy N = 3f + 1)
     */
    public Engine(int f) {
        if (f < 0) {
            throw new IllegalArgumentException("f must be non‑negative");
        }
        this.f = f;
        this.N = 3 * f + 1;
        // instantiate replicas (by default honest)
        for (int i = 0; i < N; i++) {
            replicas.add(new Replica(i, false, this));
        }
    }

    /**
     * Marks a replica as Byzantine. Must be called before {@link #runProtocol(int)}.
     *
     * @param replicaId id of the replica to corrupt
     */
    public void setByzantine(int replicaId) {
        checkReplicaId(replicaId);
        replicas.get(replicaId).setByzantine(true);
    }

    /**
     * Runs the PBFT protocol for a single client request.
     *
     * @param requestValue the client request value
     * @return map replicaId → committed value (null if not committed)
     */
    public Map<Integer, Integer> runProtocol(int requestValue) {
        // 1. Primary (replica 0) sends PRE_PREPARE to all replicas
        broadcast(new Message(0, 0, MessageType.PRE_PREPARE, 0, requestValue));

        // 2. Process messages until the queue empties
        while (!messageQueue.isEmpty()) {
            Delivery d = messageQueue.poll();
            Replica r = replicas.get(d.destinationId);
            r.onReceive(d.message);
        }

        // 3. Collect committed values
        Map<Integer, Integer> result = new HashMap<>();
        for (Replica r : replicas) {
            Integer committed = r.getState().getCommitted(0);
            result.put(r.getId(), committed);
        }
        return result;
    }

    /**
     * Sends a message to a specific replica (enqueued for deterministic delivery).
     */
    void send(int destinationId, Message msg) {
        checkReplicaId(destinationId);
        messageQueue.add(new Delivery(destinationId, msg));
    }

    /**
     * Broadcasts a message to all replicas (including the sender).
     */
    void broadcast(Message msg) {
        for (int i = 0; i < N; i++) {
            send(i, msg);
        }
    }

    /**
     * Returns the list of all replicas (read‑only).
     */
    List<Replica> getReplicas() {
        return Collections.unmodifiableList(replicas);
    }

    /**
     * Returns the fault tolerance parameter f.
     */
    int getF() {
        return f;
    }

    /**
     * Returns the total number of replicas N.
     */
    int getN() {
        return N;
    }

    private void checkReplicaId(int id) {
        if (id < 0 || id >= N) {
            throw new IllegalArgumentException("Invalid replica id: " + id);
        }
    }
}

/**
 * Represents a replica (node) participating in PBFT.
 */
class Replica {

    private final int id;
    private boolean byzantine = false;
    private final Engine engine;
    private final ReplicaState state = new ReplicaState();

    // Buffers for counting messages per (value)
    private final Map<Integer, Integer> prepareCount = new HashMap<>();
    private final Map<Integer, Integer> commitCount = new HashMap<>();

    Replica(int id, boolean byzantine, Engine engine) {
        this.id = id;
        this.byzantine = byzantine;
        this.engine = engine;
    }

    int getId() {
        return id;
    }

    ReplicaState getState() {
        return state;
    }

    void setByzantine(boolean byzantine) {
        this.byzantine = byzantine;
    }

    /**
     * Handles an incoming message according to PBFT rules.
     */
    void onReceive(Message msg) {
        switch (msg.type) {
            case PRE_PREPARE:
                handlePrePrepare(msg);
                break;
            case PREPARE:
                handlePrepare(msg);
                break;
            case COMMIT:
                handleCommit(msg);
                break;
            default:
                // ignore unknown types
        }
    }

    private void handlePrePrepare(Message msg) {
        // Honest replicas forward PREPARE for the value they received.
        // Byzantine replica may send a conflicting PREPARE.
        int valueToPrepare = msg.value;
        if (byzantine) {
            // Flip the value (simple deterministic corruption)
            valueToPrepare = msg.value + 1;
        }
        Message prepare = new Message(msg.view, msg.seq, MessageType.PREPARE, id, valueToPrepare);
        engine.broadcast(prepare);
    }

    private void handlePrepare(Message msg) {
        // Count prepares per value
        prepareCount.merge(msg.value, 1, Integer::sum);
        // If we have 2f+1 prepares for a value, send COMMIT
        if (prepareCount.get(msg.value) == 2 * engine.getF() + 1) {
            Message commit = new Message(msg.view, msg.seq, MessageType.COMMIT, id, msg.value);
            engine.broadcast(commit);
        }
    }

    private void handleCommit(Message msg) {
        // Count commits per value
        commitCount.merge(msg.value, 1, Integer::sum);
        // If we have 2f+1 commits for a value, commit locally
        if (commitCount.get(msg.value) == 2 * engine.getF() + 1) {
            // Commit only once
            if (state.getCommitted(msg.seq) == null) {
                state.commit(msg.seq, msg.value);
            }
        }
    }
}
