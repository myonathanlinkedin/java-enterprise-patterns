import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        testSimpleConvergence();
        testFaultTolerance();
        testSingleAgent();
        testInvalidParameters();
        System.out.println("All tests passed.");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    // Test that a set of well‑behaved agents converge to the arithmetic mean
    private static void testSimpleConvergence() {
        List<Agent> agents = new ArrayList<>();
        agents.add(new Agent(1, 10.0, 1.0));
        agents.add(new Agent(2, 12.0, 1.0));
        agents.add(new Agent(3, 11.0, 1.0));

        ConsensusResult res = ConsensusEngine.runConsensus(agents, 100, 1e-6, 0);
        double expected = 11.0; // (10+12+11)/3
        assertTrue(Math.abs(res.getConsensusValue() - expected) < 1e-5,
                "Simple convergence failed: expected " + expected + " got " + res.getConsensusValue());
        assertTrue(res.isConverged(), "Simple convergence should have converged");
    }

    // Test that a single extreme outlier is ignored when maxFaulty = 1
    private static void testFaultTolerance() {
        List<Agent> agents = new ArrayList<>();
        agents.add(new Agent(1, 20.0, 1.0));
        agents.add(new Agent(2, 22.0, 1.0));
        agents.add(new Agent(3, 21.0, 1.0));
        // Faulty outlier far away from the rest
        agents.add(new Agent(4, 100.0, 0.5));

        ConsensusResult res = ConsensusEngine.runConsensus(agents, 200, 1e-6, 1);
        double expected = 21.0; // average of 20,22,21
        assertTrue(Math.abs(res.getConsensusValue() - expected) < 1e-4,
                "Fault tolerance failed: expected " + expected + " got " + res.getConsensusValue());
        assertTrue(res.isConverged(), "Fault tolerance should have converged");
    }

    // Edge case: only one agent present
    private static void testSingleAgent() {
        List<Agent> agents = Collections.singletonList(new Agent(1, 42.0, 1.0));
        ConsensusResult res = ConsensusEngine.runConsensus(agents, 10, 1e-9, 0);
        assertTrue(Math.abs(res.getConsensusValue() - 42.0) < 1e-9,
                "Single agent consensus incorrect");
        assertTrue(res.isConverged(), "Single agent should converge immediately");
    }

    // Verify that illegal arguments are detected
    private static void testInvalidParameters() {
        boolean caught = false;
        try {
            ConsensusEngine.runConsensus(new ArrayList<>(), 10, 1e-6, 0);
        } catch (IllegalArgumentException e) {
            caught = true;
        }
        assertTrue(caught, "Empty agent list should throw IllegalArgumentException");
    }
}
