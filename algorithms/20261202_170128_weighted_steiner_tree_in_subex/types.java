import java.util.ArrayList;
import java.util.List;

public class Edge {
    public final int to;
    public final double weight;

    public Edge(int to, double weight) {
        this.to = to;
        this.weight = weight;
    }
}

public class Graph {
    private final int n;
    @SuppressWarnings("unchecked")
    private final List<Edge>[] adj;

    public Graph(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("Number of vertices must be positive");
        }
        this.n = n;
        this.adj = new List[n];
        for (int i = 0; i < n; i++) {
            adj[i] = new ArrayList<>();
        }
    }

    public int vertexCount() {
        return n;
    }

    public void addUndirectedEdge(int u, int v, double weight) {
        if (u < 0 || u >= n || v < 0 || v >= n) {
            throw new IndexOutOfBoundsException("Vertex index out of bounds");
        }
        if (weight < 0) {
            throw new IllegalArgumentException("Edge weight cannot be negative");
        }
        adj[u].add(new Edge(v, weight));
        adj[v].add(new Edge(u, weight));
    }

    public List<Edge> neighbors(int v) {
        if (v < 0 || v >= n) {
            throw new IndexOutOfBoundsException("Vertex index out of bounds");
        }
        return adj[v];
    }
}
