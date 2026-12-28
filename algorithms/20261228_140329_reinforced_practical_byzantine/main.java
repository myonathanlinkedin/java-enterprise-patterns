package pbft;

import java.util.Map;

/**
 * Driver program that runs unit‑tests for the PBFT implementation.
 */
public class Main {

    public static void main(String[] args) {
        testNormalOperation();
        testByzantinePrepare();
        System.out.println("All tests passed.");
    }

    /**
     * Test that all honest replicas agree on the client request when no faults exist.
     */
    private static void testNormalOperation() {
        Engine engine = new Engine(1); // N = 4, f = 1
        int request = 42;
        Map<Integer, Integer> result = engine.runProtocol(request);

        for (Map.Entry<Integer, Integer> e : result.entrySet()) {
            int replicaId = e.getKey();
            Integer committed = e.getValue();
            if (committed == null) {
                throw new AssertionError("Replica " + replicaId + " did not commit any value in normal operation.");
            }
            if (committed != request) {
                throw new AssertionError("Replica " + replicaId + " committed wrong value: " + committed);
            }
        }
    }

    /**
     * Test that the protocol tolerates a single Byzantine replica that sends a conflicting PREPARE.
     */
    private static void testByzantinePrepare() {
        Engine engine = new Engine(1); // N = 4, f = 1
        // Mark replica 2 as Byzantine (it will send a wrong PREPARE)
        engine.setByzantine(2);
        int request = 99;
        Map<Integer, Integer> result = engine.runProtocol(request);

        for (Map.Entry<Integer, Integer> e : result.entrySet()) {
            int replicaId = e.getKey();
            Integer committed = e.getValue();
            if (replicaId == 2) {
                // Byzantine replica may or may not commit; we do not assert its value.
                continue;
            }
            if (committed == null) {
                throw new AssertionError("Honest replica " + replicaId + " failed to commit under Byzantine fault.");
            }
            if (committed != request) {
                throw new AssertionError("Honest replica " + replicaId + " committed incorrect value: " + committed);
            }
        }
    }
}
