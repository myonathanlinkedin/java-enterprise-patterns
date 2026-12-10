import java.util.*;

public class Graph {
    private static class Edge {
        final int u;
        final int v;
        Edge(int u, int v) {
            this.u = u;
            this.v = v;
        }
    }

    private final int n;                     // number of vertices
    private final List<Edge> edges;          // indexed list of edges
    private final Map<Integer, List<Integer>> incident; // vertex -> list of edge indices

    public Graph(int n) {
        if (n < 0) throw new IllegalArgumentException("Vertex count cannot be negative");
        this.n = n;
        this.edges = new ArrayList<>();
        this.incident = new HashMap<>();
        for (int i = 0; i < n; i++) incident.put(i, new ArrayList<>());
    }

    /** Adds an undirected edge (u,v). Returns the index of the new edge. */
    public int addEdge(int u, int v) {
        if (u < 0 || u >= n || v < 0 || v >= n)
            throw new IllegalArgumentException("Vertex out of bounds");
        Edge e = new Edge(u, v);
        int idx = edges.size();
        edges.add(e);
        incident.get(u).add(idx);
        incident.get(v).add(idx);
        return idx;
    }

    /** Returns true iff there exists a path from s to t that does NOT use any edge in removedEdges. */
    private boolean isConnected(int s, int t, Set<Integer> removedEdges) {
        if (s == t) return true;
        boolean[] visited = new boolean[n];
        Deque<Integer> dq = new ArrayDeque<>();
        visited[s] = true;
        dq.add(s);
        while (!dq.isEmpty()) {
            int cur = dq.poll();
            for (int eIdx : incident.get(cur)) {
                if (removedEdges.contains(eIdx)) continue;
                Edge e = edges.get(eIdx);
                int nxt = (e.u == cur) ? e.v : e.u;
                if (!visited[nxt]) {
                    if (nxt == t) return true;
                    visited[nxt] = true;
                    dq.add(nxt);
                }
            }
        }
        return false;
    }

    /** Enumerates all inclusion‑minimal edge sets whose removal separates s from t.
     *  Each cut is represented as a Set of edge indices.
     *  The algorithm is exponential but exact; suitable for small graphs (≤15 edges). */
    public List<Set<Integer>> enumerateMinimalSTCuts(int s, int t) {
        if (s < 0 || s >= n || t < 0 || t >= n)
            throw new IllegalArgumentException("Source/target out of bounds");
        int m = edges.size();
        if (m > 20) throw new IllegalArgumentException("Graph too large for exhaustive enumeration (max 20 edges).");

        List<Set<Integer>> minimalCuts = new ArrayList<>();

        // Iterate over all non‑empty subsets using bit masks.
        int total = 1 << m;
        for (int mask = 1; mask < total; mask++) {
            Set<Integer> cut = new HashSet<>();
            for (int i = 0; i < m; i++) {
                if ((mask & (1 << i)) != 0) cut.add(i);
            }
            // If removal disconnects s and t, test minimality.
            if (!isConnected(s, t, cut)) {
                boolean isMinimal = true;
                for (int eIdx : cut) {
                    Set<Integer> smaller = new HashSet<>(cut);
                    smaller.remove(eIdx);
                    if (!isConnected(s, t, smaller)) {
                        isMinimal = false; // a proper subset also separates s and t
                        break;
                    }
                }
                if (isMinimal) {
                    minimalCuts.add(cut);
                }
            }
        }
        return minimalCuts;
    }

    /** Utility: returns a human‑readable description of a cut (list of edges). */
    public String cutToString(Set<Integer> cut) {
        List<String> parts = new ArrayList<>();
        for (int idx : cut) {
            Edge e = edges.get(idx);
            parts.add(String.format("(%d-%d)", e.u, e.v));
        }
        Collections.sort(parts);
        return parts.toString();
    }
}
