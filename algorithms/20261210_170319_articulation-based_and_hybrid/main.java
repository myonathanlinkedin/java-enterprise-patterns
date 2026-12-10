import java.util.*;

public class Main {
    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError(msg + " Expected: " + expected + " Actual: " + actual);
    }

    /** Helper to compare two collections of cuts irrespective of order. */
    private static boolean cutsEqual(List<Set<Integer>> a, List<Set<Integer>> b) {
        if (a.size() != b.size()) return false;
        List<Set<Integer>> copyB = new ArrayList<>(b);
        for (Set<Integer> ca : a) {
            boolean found = false;
            Iterator<Set<Integer>> it = copyB.iterator();
            while (it.hasNext()) {
                Set<Integer> cb = it.next();
                if (ca.equals(cb)) {
                    found = true;
                    it.remove();
                    break;
                }
            }
            if (!found) return false;
        }
        return copyB.isEmpty();
    }

    private static void testTriangleGraph() {
        Graph g = new Graph(3);
        int e0 = g.addEdge(0, 1);
        int e1 = g.addEdge(1, 2);
        int e2 = g.addEdge(0, 2);
        List<Set<Integer>> cuts = g.enumerateMinimalSTCuts(0, 2);
        List<Set<Integer>> expected = new ArrayList<>();
        expected.add(new HashSet<>(Arrays.asList(e0, e2)));
        expected.add(new HashSet<>(Arrays.asList(e1, e2)));
        assertTrue(cutsEqual(cuts, expected), "Triangle graph minimal cuts mismatch");
    }

    private static void testPathGraph() {
        Graph g = new Graph(3);
        int e0 = g.addEdge(0, 1);
        int e1 = g.addEdge(1, 2);
        List<Set<Integer>> cuts = g.enumerateMinimalSTCuts(0, 2);
        List<Set<Integer>> expected = new ArrayList<>();
        expected.add(Collections.singleton(e0));
        expected.add(Collections.singleton(e1));
        assertTrue(cutsEqual(cuts, expected), "Path graph minimal cuts mismatch");
    }

    private static void testSquareWithDiagonal() {
        // vertices: 0-1-2-3 forming a square, diagonal 0-2
        Graph g = new Graph(4);
        int e01 = g.addEdge(0, 1);
        int e12 = g.addEdge(1, 2);
        int e23 = g.addEdge(2, 3);
        int e30 = g.addEdge(3, 0);
        int e02 = g.addEdge(0, 2); // diagonal
        List<Set<Integer>> cuts = g.enumerateMinimalSTCuts(0, 2);
        // Minimal s‑t cuts are: {e02}, {e01, e12}, {e30, e23}
        List<Set<Integer>> expected = new ArrayList<>();
        expected.add(Collections.singleton(e02));
        expected.add(new HashSet<>(Arrays.asList(e01, e12)));
        expected.add(new HashSet<>(Arrays.asList(e30, e23)));
        assertTrue(cutsEqual(cuts, expected), "Square+diagonal minimal cuts mismatch");
    }

    private static void runAllTests() {
        testTriangleGraph();
        testPathGraph();
        testSquareWithDiagonal();
        System.out.println("All unit tests passed.");
    }

    public static void main(String[] args) {
        runAllTests();
    }
}
