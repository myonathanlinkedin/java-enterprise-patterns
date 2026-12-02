import java.util.PriorityQueue;
import java.util.Arrays;

public class SteinerTreeSolver {

    private static final double INF = Double.POSITIVE_INFINITY;

    /**
     * Computes the weight of a minimum Steiner tree connecting the given terminals.
     *
     * @param g          the undirected weighted graph
     * @param terminals  array of distinct terminal vertex indices
     * @return minimum total weight, or INF if the terminals cannot be connected
     */
    public double solve(Graph g, int[] terminals) {
        validateInput(g, terminals);
        int n = g.vertexCount();
        int k = terminals.length;

        // 1. All‑pairs shortest paths using Dijkstra from each vertex
        double[][] dist = new double[n][n];
        for (int v = 0; v < n; v++) {
            dist[v] = dijkstra(g, v);
        }

        // 2. DP over subsets of terminals
        int fullMask = (1 << k) - 1;
        double[][] dp = new double[1 << k][n];
        for (int mask = 0; mask <= fullMask; mask++) {
            Arrays.fill(dp[mask], INF);
        }

        // Base cases: single terminal subsets
        for (int i = 0; i < k; i++) {
            int term = terminals[i];
            int mask = 1 << i;
            for (int v = 0; v < n; v++) {
                dp[mask][v] = dist[v][term];
            }
        }

        // Iterate over all masks increasing by number of bits
        for (int mask = 1; mask <= fullMask; mask++) {
            // Skip singletons (already initialized)
            if (Integer.bitCount(mask) == 1) {
                continue;
            }

            // Subset merging
            for (int sub = (mask - 1) & mask; sub > 0; sub = (sub - 1) & mask) {
                int other = mask ^ sub;
                // Ensure each partition considered once
                if (sub < other) {
                    continue;
                }
                for (int v = 0; v < n; v++) {
                    double cand = dp[sub][v] + dp[other][v];
                    if (cand < dp[mask][v]) {
                        dp[mask][v] = cand;
                    }
                }
            }

            // Propagation via shortest paths: dp[mask][v] = min_u (dp[mask][u] + dist[u][v])
            // Simple O(n^2) relaxation (acceptable for modest n)
            double[] newVals = new double[n];
            Arrays.fill(newVals, INF);
            for (int v = 0; v < n; v++) {
                double best = INF;
                for (int u = 0; u < n; u++) {
                    double cand = dp[mask][u] + dist[u][v];
                    if (cand < best) {
                        best = cand;
                    }
                }
                newVals[v] = best;
            }
            dp[mask] = newVals;
        }

        // Final answer: minimum over all possible root vertices
        double answer = INF;
        for (int v = 0; v < n; v++) {
            if (dp[fullMask][v] < answer) {
                answer = dp[fullMask][v];
            }
        }
        return answer;
    }

    private void validateInput(Graph g, int[] terminals) {
        if (g == null) {
            throw new IllegalArgumentException("Graph must not be null");
        }
        if (terminals == null || terminals.length == 0) {
            throw new IllegalArgumentException("Terminal set must contain at least one vertex");
        }
        int n = g.vertexCount();
        boolean[] seen = new boolean[n];
        for (int t : terminals) {
            if (t < 0 || t >= n) {
                throw new IndexOutOfBoundsException("Terminal index out of bounds");
            }
            if (seen[t]) {
                throw new IllegalArgumentException("Duplicate terminal vertex: " + t);
            }
            seen[t] = true;
        }
    }

    /**
     * Dijkstra's algorithm for a single source.
     *
     * @param g    graph
     * @param src  source vertex
     * @return array of distances from src to every vertex (INF if unreachable)
     */
    private double[] dijkstra(Graph g, int src) {
        int n = g.vertexCount();
        double[] dist = new double[n];
        Arrays.fill(dist, INF);
        dist[src] = 0.0;

        PriorityQueue<NodeDist> pq = new PriorityQueue<>();
        pq.add(new NodeDist(src, 0.0));

        while (!pq.isEmpty()) {
            NodeDist nd = pq.poll();
            int u = nd.node;
            double d = nd.dist;
            if (d > dist[u]) {
                continue; // stale entry
            }
            for (Edge e : g.neighbors(u)) {
                int v = e.to;
                double ndist = d + e.weight;
                if (ndist < dist[v]) {
                    dist[v] = ndist;
                    pq.add(new NodeDist(v, ndist));
                }
            }
        }
        return dist;
    }

    private static class NodeDist implements Comparable<NodeDist> {
        final int node;
        final double dist;

        NodeDist(int node, double dist) {
            this.node = node;
            this.dist = dist;
        }

        @Override
        public int compareTo(NodeDist o) {
            return Double.compare(this.dist, o.dist);
        }
    }
}
