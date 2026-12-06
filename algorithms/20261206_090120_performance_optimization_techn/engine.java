import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Set;
import java.util.HashSet;

/**
 * Core engine implementing a quorum‑based replicated key‑value store.
 * The algorithm guarantees strong consistency when R + W > N,
 * where N = replicationFactor, R = readQuorum, W = writeQuorum.
 */
public class DistributedStore {
    private final List<Node> nodes;
    private final int replicationFactor;
    private final int readQuorum;
    private final int writeQuorum;

    /**
     * Constructs a store.
     *
     * @param nodeCount          total number of nodes in the cluster
     * @param replicationFactor  number of replicas for each key (N)
     * @param readQuorum         minimum number of up replicas required for a read (R)
     * @param writeQuorum        minimum number of up replicas required for a write (W)
     */
    public DistributedStore(int nodeCount, int replicationFactor, int readQuorum, int writeQuorum) {
        if (replicationFactor > nodeCount) {
            throw new IllegalArgumentException("replicationFactor cannot exceed nodeCount");
        }
        if (readQuorum + writeQuorum <= replicationFactor) {
            throw new IllegalArgumentException("R + W must be greater than N for strong consistency");
        }
        this.nodes = new ArrayList<>();
        for (int i = 0; i < nodeCount; i++) {
            nodes.add(new Node(i));
        }
        this.replicationFactor = replicationFactor;
        this.readQuorum = readQuorum;
        this.writeQuorum = writeQuorum;
    }

    /** Returns an immutable snapshot of the current node list (for testing). */
    public List<Node> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    /** Marks the node with the given id as failed (down). */
    public void failNode(int nodeId) {
        Node n = getNodeById(nodeId);
        n.up = false;
    }

    /** Recovers a previously failed node; its data is cleared and it becomes up. */
    public void recoverNode(int nodeId) {
        Node n = getNodeById(nodeId);
        n.up = true;
        n.clear();
        // After recovery we rebalance to restore replication factor.
        rebalance();
    }

    /** Writes a key/value pair to the store respecting the write quorum. */
    public void write(String key, String value) {
        List<Node> upNodes = getUpNodes();
        if (upNodes.size() < writeQuorum) {
            throw new IllegalStateException("Not enough up nodes to satisfy write quorum");
        }

        // Choose the first 'replicationFactor' up nodes as replica set (deterministic order by id).
        List<Node> replicaSet = upNodes.subList(0, Math.min(replicationFactor, upNodes.size()));

        // Write to the first 'writeQuorum' nodes in the replica set.
        for (int i = 0; i < writeQuorum; i++) {
            Node n = replicaSet.get(i);
            n.put(key, value);
        }

        // For the remaining replicas (if any), we lazily propagate the value to keep them consistent.
        for (int i = writeQuorum; i < replicaSet.size(); i++) {
            Node n = replicaSet.get(i);
            // Propagation is optional; we store the value to simplify later reads.
            n.put(key, value);
        }
    }

    /** Reads the value for a key respecting the read quorum. */
    public String read(String key) {
        List<Node> upNodes = getUpNodes();

        // Gather nodes that have the key.
        List<Node> candidates = new ArrayList<>();
        for (Node n : upNodes) {
            if (n.containsKey(key)) {
                candidates.add(n);
            }
        }

        if (candidates.size() < readQuorum) {
            throw new IllegalStateException("Not enough up replicas containing the key to satisfy read quorum");
        }

        // Since writes store the same value on all replicas, any value from the quorum is correct.
        // We simply return the value from the first node in the quorum.
        return candidates.get(0).get(key);
    }

    /** Rebalances the data to ensure each key has exactly 'replicationFactor' replicas on up nodes. */
    public void rebalance() {
        // Collect all keys present in the cluster.
        Set<String> allKeys = new HashSet<>();
        for (Node n : nodes) {
            if (n.up) {
                allKeys.addAll(n.store.keySet());
            }
        }

        // For each key, ensure it is replicated on enough up nodes.
        for (String key : allKeys) {
            // Determine current up replicas holding the key.
            List<Node> currentReplicas = new ArrayList<>();
            for (Node n : nodes) {
                if (n.up && n.containsKey(key)) {
                    currentReplicas.add(n);
                }
            }

            // If we already have enough replicas, continue.
            if (currentReplicas.size() >= replicationFactor) {
                continue;
            }

            // Need to create additional replicas.
            String value = currentReplicas.get(0).get(key); // value is identical across replicas.
            List<Node> upNodes = getUpNodes();
            // Sort up nodes by id for deterministic selection.
            upNodes.sort(Comparator.comparingInt(node -> node.id));

            for (Node n : upNodes) {
                if (currentReplicas.size() >= replicationFactor) {
                    break;
                }
                if (!n.containsKey(key)) {
                    n.put(key, value);
                    currentReplicas.add(n);
                }
            }
        }
    }

    /** Helper: returns a list of nodes that are currently up, sorted by id. */
    private List<Node> getUpNodes() {
        List<Node> up = new ArrayList<>();
        for (Node n : nodes) {
            if (n.up) {
                up.add(n);
            }
        }
        up.sort(Comparator.comparingInt(node -> node.id));
        return up;
    }

    /** Helper: retrieves a node by its identifier. */
    private Node getNodeById(int nodeId) {
        for (Node n : nodes) {
            if (n.id == nodeId) {
                return n;
            }
        }
        throw new IllegalArgumentException("Node with id " + nodeId + " does not exist");
    }
}
