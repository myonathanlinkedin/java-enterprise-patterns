import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Driver class containing exhaustive unit‑test style assertions for the KnowledgeGraph implementation.
 */
public class Main {
    public static void main(String[] args) {
        testNodeCreation();
        testEdgeCreation();
        testDuplicateNodeHandling();
        testPathFinding();
        testInvalidOperations();
        System.out.println("All KnowledgeGraph unit tests passed.");
    }

    private static void testNodeCreation() {
        KnowledgeGraph kg = new KnowledgeGraph();
        kg.addNode("Alice");
        kg.addNode("Bob", Map.of("age", "30"));
        assert kg.nodeCount() == 2 : "Expected 2 nodes";

        KGNode alice = kg.getNode("Alice");
        assert alice.getId().equals("Alice") : "Alice id mismatch";
        assert alice.getProperties().isEmpty() : "Alice should have no properties";

        KGNode bob = kg.getNode("Bob");
        assert bob.getProperties().size() == 1 : "Bob should have one property";
        assert "30".equals(bob.getProperties().get("age")) : "Bob's age property mismatch";
    }

    private static void testEdgeCreation() {
        KnowledgeGraph kg = new KnowledgeGraph();
        kg.addNode("Paris");
        kg.addNode("France");
        kg.addEdge("Paris", "France", "capitalOf");

        assert kg.edgeCount() == 1 : "Edge count should be 1";

        List<KGEdge> out = kg.getOutgoingEdges("Paris");
        assert out.size() == 1 : "Paris should have one outgoing edge";
        KGEdge e = out.get(0);
        assert e.getSource().getId().equals("Paris") : "Edge source mismatch";
        assert e.getTarget().getId().equals("France") : "Edge target mismatch";
        assert e.getType().equals("capitalOf") : "Edge type mismatch";

        List<KGEdge> in = kg.getIncomingEdges("France");
        assert in.size() == 1 : "France should have one incoming edge";
    }

    private static void testDuplicateNodeHandling() {
        KnowledgeGraph kg = new KnowledgeGraph();
        kg.addNode("Node1");
        kg.addNode("Node1", Map.of("key", "value")); // should be ignored, not overwrite
        KGNode n = kg.getNode("Node1");
        assert n.getProperties().isEmpty() : "Duplicate node addition must not overwrite properties";
    }

    private static void testPathFinding() {
        KnowledgeGraph kg = new KnowledgeGraph();
        kg.addNode("A");
        kg.addNode("B");
        kg.addNode("C");
        kg.addNode("D");
        kg.addEdge("A", "B", "rel");
        kg.addEdge("B", "C", "rel");
        kg.addEdge("A", "D", "rel");
        kg.addEdge("D", "C", "rel");

        List<String> path = kg.findShortestPath("A", "C");
        // Shortest paths are A->B->C or A->D->C; both length 3
        assert path.size() == 3 : "Shortest path length should be 3";
        assert path.get(0).equals("A") && path.get(2).equals("C") : "Path endpoints mismatch";

        // Path to self
        List<String> selfPath = kg.findShortestPath("B", "B");
        assert selfPath.size() == 1 && selfPath.get(0).equals("B") : "Self path should contain only the node";

        // No path case
        kg.addNode("E");
        List<String> noPath = kg.findShortestPath("E", "A");
        assert noPath.isEmpty() : "Expected empty list when no path exists";
    }

    private static void testInvalidOperations() {
        KnowledgeGraph kg = new KnowledgeGraph();
        kg.addNode("X");
        boolean caught = false;
        try {
            kg.addEdge("X", "Y", "rel"); // Y does not exist
        } catch (IllegalArgumentException ex) {
            caught = true;
        }
        assert caught : "Adding edge with missing target should throw IllegalArgumentException";

        caught = false;
        try {
            kg.getNode("NonExistent");
        } catch (IllegalArgumentException ex) {
            caught = true;
        }
        assert caught : "Retrieving non‑existent node should throw IllegalArgumentException";

        caught = false;
        try {
            kg.findShortestPath("X", "Z"); // Z missing
        } catch (IllegalArgumentException ex) {
            caught = true;
        }
        assert caught : "Path query with missing node should throw IllegalArgumentException";
    }
}
