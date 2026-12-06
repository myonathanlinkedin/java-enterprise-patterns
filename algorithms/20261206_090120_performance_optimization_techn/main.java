public class Main {
    public static void main(String[] args) {
        // Enable assertions at runtime: java -ea Main
        testWriteReadSuccess();
        testReadQuorumFailure();
        testNodeFailureAndRebalance();
        testConsistencyAfterFailure();
        System.out.println("All tests passed.");
    }

    /** Simple write‑read scenario with sufficient quorum. */
    private static void testWriteReadSuccess() {
        DistributedStore store = new DistributedStore(
                /*nodeCount*/5,
                /*replicationFactor*/3,
                /*readQuorum*/2,
                /*writeQuorum*/2);
        store.write("alpha", "A");
        String v = store.read("alpha");
        assert v.equals("A") : "Read value mismatch";
    }

    /** Verify that a read fails when not enough up replicas contain the key. */
    private static void testReadQuorumFailure() {
        DistributedStore store = new DistributedStore(4, 3, 2, 2);
        store.write("beta", "B");
        // Fail two nodes that hold the key.
        store.failNode(0);
        store.failNode(1);
        boolean caught = false;
        try {
            store.read("beta");
        } catch (IllegalStateException e) {
            caught = true;
        }
        assert caught : "Expected read quorum failure not thrown";
        // Recover nodes for subsequent tests.
        store.recoverNode(0);
        store.recoverNode(1);
    }

    /** Simulate node failure and automatic re‑replication (rebalance). */
    private static void testNodeFailureAndRebalance() {
        DistributedStore store = new DistributedStore(6, 3, 2, 2);
        store.write("gamma", "G");
        // Identify which nodes hold the key.
        int[] holders = store.getNodes().stream()
                .filter(n -> n.up && n.containsKey("gamma"))
                .mapToInt(n -> n.id)
                .toArray();
        assert holders.length == 3 : "Initial replication factor not satisfied";

        // Fail one replica.
        store.failNode(holders[0]);
        // Trigger rebalance.
        store.rebalance();

        // After rebalance, there must be 3 up replicas again.
        long upReplicas = store.getNodes().stream()
                .filter(n -> n.up && n.containsKey("gamma"))
                .count();
        assert upReplicas == 3 : "Rebalance did not restore replication factor";
    }

    /** Ensure that after failures and rebalancing, reads remain consistent. */
    private static void testConsistencyAfterFailure() {
        DistributedStore store = new DistributedStore(5, 3, 2, 2);
        store.write("delta", "D1");
        // Fail two nodes that currently store the key.
        int[] holders = store.getNodes().stream()
                .filter(n -> n.up && n.containsKey("delta"))
                .mapToInt(n -> n.id)
                .toArray();
        store.failNode(holders[0]);
        store.failNode(holders[1]);

        // At this point only one replica remains; read quorum (2) cannot be satisfied.
        boolean readFailed = false;
        try {
            store.read("delta");
        } catch (IllegalStateException e) {
            readFailed = true;
        }
        assert readFailed : "Read should have failed due to insufficient quorum";

        // Recover one node and rebalance.
        store.recoverNode(holders[0]); // brings node back up (empty store)
        store.rebalance();

        // Now read should succeed and return the original value.
        String v = store.read("delta");
        assert v.equals("D1") : "Value after recovery/rebalance mismatch";
    }
}
