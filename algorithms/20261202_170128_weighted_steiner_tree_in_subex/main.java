public class Main {
    private static final double EPS = 1e-9;

    public static void main(String[] args) {
        testTriangleGraph();
        testSquareGraph();
        testStarSteiner();
        testDisconnectedGraph();
        System.out.println("All tests passed.");
    }

    private static void assertApproxEquals(double expected, double actual) {
        if (Double.isInfinite(expected) && Double.isInfinite(actual)) {
            return;
        }
        if (Math.abs(expected - actual) > EPS) {
            throw new AssertionError("Expected: " + expected + ", but got: " + actual);
        }
    }

    private static void testTriangleGraph() {
        Graph g = new Graph(3);
        g.addUndirectedEdge(0, 1, 1.0);
        g.addUndirectedEdge(1, 2, 1.0);
        g.addUndirectedEdge(0, 2, 1.0);
        int[] terminals = {0, 2};
        SteinerTreeSolver solver = new SteinerTreeSolver();
        double result = solver.solve(g, terminals);
        assertApproxEquals(1.0, result);
    }

    private static void testSquareGraph() {
        Graph g = new Graph(4);
        // square edges weight 1
        g.addUndirectedEdge(0, 1, 1.0);
        g.addUndirectedEdge(1, 2, 1.0);
        g.addUndirectedEdge(2, 3, 1.0);
        g.addUndirectedEdge(3, 0, 1.0);
        // diagonal weight 2
        g.addUndirectedEdge(0, 2, 2.0);
        int[] terminals = {0, 2};
        SteinerTreeSolver solver = new SteinerTreeSolver();
        double result = solver.solve(g, terminals);
        assertApproxEquals(2.0, result);
    }

    private static void testStarSteiner() {
        Graph g = new Graph(4);
        // center is vertex 3
        g.addUndirectedEdge(3, 0, 1.0);
        g.addUndirectedEdge(3, 1, 1.0);
        g.addUndirectedEdge(3, 2, 1.0);
        // heavy direct edges between terminals
        g.addUndirectedEdge(0, 1, 10.0);
        g.addUndirectedEdge(1, 2, 10.0);
        g.addUndirectedEdge(0, 2, 10.0);
        int[] terminals = {0, 1, 2};
        SteinerTreeSolver solver = new SteinerTreeSolver();
        double result = solver.solve(g, terminals);
        assertApproxEquals(3.0, result);
    }

    private static void testDisconnectedGraph() {
        Graph g = new Graph(4);
        g.addUndirectedEdge(0, 1, 1.0);
        // vertices 2 and 3 are isolated from 0,1
        int[] terminals = {0, 2};
        SteinerTreeSolver solver = new SteinerTreeSolver();
        double result = solver.solve(g, terminals);
        if (!Double.isInfinite(result)) {
            throw new AssertionError("Expected INF for disconnected terminals, got: " + result);
        }
    }
}
