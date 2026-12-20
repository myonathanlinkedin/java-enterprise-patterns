import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Core Knowledge Graph engine providing mutation and query operations.
 */
public class KnowledgeGraph {
    // Node identifier → KGNode
    private final Map<String, KGNode> nodes = new HashMap<>();

    // Node identifier → outgoing edges
    private final Map<String, List<KGEdge>> outgoing = new HashMap<>();

    // Node identifier → incoming edges (optional, built lazily)
    private final Map<String, List<KGEdge>> incoming = new HashMap<>();

    /**
     * Adds a node with the given identifier. If the node already exists, the call is a no‑op.
     *
     * @param id unique identifier
     */
    public void addNode(String id) {
        addNode(id, Collections.emptyMap());
    }

    /**
     * Adds a node with the given identifier and properties.
     *
     * @param id         unique identifier
     * @param properties key‑value attributes
     */
    public void addNode(String id, Map<String, String> properties) {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("Node id must be non‑null and non‑empty");
        }
        nodes.computeIfAbsent(id, k -> {
            KGNode node = new KGNode(k, properties);
            outgoing.put(k, new ArrayList<>());
            incoming.put(k, new ArrayList<>());
            return node;
        });
    }

    /**
     * Retrieves a node by its identifier.
     *
     * @param id node identifier
     * @return KGNode instance
     * @throws IllegalArgumentException if node does not exist
     */
    public KGNode getNode(String id) {
        KGNode node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("Node with id '" + id + "' does not exist");
        }
        return node;
    }

    /**
     * Adds a directed edge of the given type between two existing nodes.
     *
     * @param sourceId source node identifier
     * @param targetId target node identifier
     * @param type     relationship type
     */
    public void addEdge(String sourceId, String targetId, String type) {
        addEdge(sourceId, targetId, type, Collections.emptyMap());
    }

    /**
     * Adds a directed edge with properties.
     *
     * @param sourceId   source node identifier
     * @param targetId   target node identifier
     * @param type       relationship type
     * @param properties edge attributes
     */
    public void addEdge(String sourceId, String targetId, String type, Map<String, String> properties) {
        KGNode source = getNode(sourceId);
        KGNode target = getNode(targetId);
        KGEdge edge = new KGEdge(source, target, type, properties);
        outgoing.get(sourceId).add(edge);
        incoming.get(targetId).add(edge);
    }

    /**
     * Returns an immutable list of outgoing edges from the given node.
     *
     * @param nodeId node identifier
     * @return list of KGEdge
     */
    public List<KGEdge> getOutgoingEdges(String nodeId) {
        KGNode node = getNode(nodeId); // validates existence
        return Collections.unmodifiableList(outgoing.get(node.getId()));
    }

    /**
     * Returns an immutable list of incoming edges to the given node.
     *
     * @param nodeId node identifier
     * @return list of KGEdge
     */
    public List<KGEdge> getIncomingEdges(String nodeId) {
        KGNode node = getNode(nodeId);
        return Collections.unmodifiableList(incoming.get(node.getId()));
    }

    /**
     * Finds a shortest path (in number of edges) between two nodes using BFS.
     *
     * @param sourceId start node identifier
     * @param targetId end node identifier
     * @return list of node identifiers representing the path, or empty list if no path exists
     */
    public List<String> findShortestPath(String sourceId, String targetId) {
        if (!nodes.containsKey(sourceId) || !nodes.containsKey(targetId)) {
            throw new IllegalArgumentException("Both source and target nodes must exist");
        }
        if (sourceId.equals(targetId)) {
            return List.of(sourceId);
        }

        Set<String> visited = new HashSet<>();
        Map<String, String> predecessor = new HashMap<>();
        Deque<String> queue = new ArrayDeque<>();

        visited.add(sourceId);
        queue.add(sourceId);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (KGEdge edge : outgoing.get(current)) {
                String neighbor = edge.getTarget().getId();
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    predecessor.put(neighbor, current);
                    if (neighbor.equals(targetId)) {
                        // reconstruct path
                        List<String> path = new ArrayList<>();
                        String step = targetId;
                        while (step != null) {
                            path.add(step);
                            step = predecessor.get(step);
                        }
                        Collections.reverse(path);
                        return path;
                    }
                    queue.add(neighbor);
                }
            }
        }
        // No path found
        return Collections.emptyList();
    }

    /**
     * Returns the total number of nodes in the graph.
     */
    public int nodeCount() {
        return nodes.size();
    }

    /**
     * Returns the total number of edges in the graph.
     */
    public int edgeCount() {
        return outgoing.values().stream().mapToInt(List::size).sum();
    }
}
