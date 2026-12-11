import java.util.*;

public class Main {
    public static void main(String[] args) {
        testTriangleGraph();
        testStarGraph();
        testPathGraph();
        testEmptyGraph();
        System.out.println("All tests passed.");
    }

    private static void testTriangleGraph() {
        Graph g = new Graph(3);
        g.addEdge(0, 1);
        g.addEdge(1, 2);
        g.addEdge(2, 0);
        Set<Integer> deleted = MajorityIllusionEliminator.eliminate(g, 2);
        // All three vertices have original degree 2 (>=2) → each sees a majority of high‑degree neighbors.
        // Greedy algorithm deletes all of them.
        assert deleted.size() == 3 : "Triangle: expected 3 deletions, got " + deleted.size();
        for (int v = 0; v < 3; v++) {
            assert g.isDeleted(v) : "Triangle: vertex " + v + " should be deleted";
        }
    }

    private static void testStarGraph() {
        // Center 0 connected to leaves 1..4
        Graph g = new Graph(5);
        g.addEdge(0, 1);
        g.addEdge(0, 2);
        g.addEdge(0, 3);
        g.addEdge(0, 4);
        Set<Integer> deleted = MajorityIllusionEliminator.eliminate(g, 2);
        // Leaves have degree 1 (<2) → not high‑degree. Center degree 4 (>=2) → high‑degree.
        // Each leaf sees a majority (its only neighbor) of high‑degree vertices → they are deleted.
        // Center ends up isolated, no majority illusion.
        assert deleted.size() == 4 : "Star: expected 4 deletions, got " + deleted.size();
        for (int leaf = 1; leaf <= 4; leaf++) {
            assert g.isDeleted(leaf) : "Star: leaf " + leaf + " should be deleted";
        }
        assert !g.isDeleted(0) : "Star: center should remain";
    }

    private static void testPathGraph() {
        // Path 0-1-2
        Graph g = new Graph(3);
        g.addEdge(0, 1);
        g.addEdge(1, 2);
        Set<Integer> deleted = MajorityIllusionEliminator.eliminate(g, 2);
        // Vertex 1 has original degree 2 (high‑degree). Vertices 0 and 2 have degree 1 (low‑degree).
        // Leaves see a majority of high‑degree neighbor → they are deleted.
        assert deleted.size() == 2 : "Path: expected 2 deletions, got " + deleted.size();
        assert g.isDeleted(0) && g.isDeleted(2) : "Path: leaves should be deleted";
        assert !g.isDeleted(1) : "Path: middle vertex should remain";
        // Verify remaining vertex has no neighbors, thus no illusion.
        assert g.currentDegree(1) == 0 : "Path: middle vertex should have degree 0 after deletions";
    }

    private static void testEmptyGraph() {
        Graph g = new Graph(0);
        Set<Integer> deleted = MajorityIllusionEliminator.eliminate(g, 1);
        assert deleted.isEmpty() : "Empty graph should yield no deletions";
    }
}
