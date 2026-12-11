import java.util.*;

public class Graph {
    private final int n;
    private final List<Set<Integer>> adj;
    private final boolean[] deleted;

    public Graph(int n) {
        if (n < 0) throw new IllegalArgumentException("Number of vertices cannot be negative");
        this.n = n;
        this.adj = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            adj.add(new HashSet<>());
        }
        this.deleted = new boolean[n];
    }

    public int vertexCount() {
        return n;
    }

    public void addEdge(int u, int v) {
        validateVertex(u);
        validateVertex(v);
        if (u == v) throw new IllegalArgumentException("Self-loops are not allowed");
        adj.get(u).add(v);
        adj.get(v).add(u);
    }

    public Set<Integer> neighbors(int v) {
        validateVertex(v);
        return Collections.unmodifiableSet(adj.get(v));
    }

    /** Returns the current degree of v considering only non‑deleted vertices. */
    public int currentDegree(int v) {
        validateVertex(v);
        if (deleted[v]) return 0;
        int deg = 0;
        for (int nb : adj.get(v)) {
            if (!deleted[nb]) deg++;
        }
        return deg;
    }

    /** Marks vertex v as deleted. Subsequent calls treat it as absent. */
    public void deleteVertex(int v) {
        validateVertex(v);
        deleted[v] = true;
    }

    public boolean isDeleted(int v) {
        validateVertex(v);
        return deleted[v];
    }

    private void validateVertex(int v) {
        if (v < 0 || v >= n) {
            throw new IndexOutOfBoundsException("Vertex " + v + " out of bounds");
        }
    }
}
