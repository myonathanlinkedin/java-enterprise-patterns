import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable representation of a node (entity) in a Knowledge Graph.
 */
public final class KGNode {
    private final String id;
    private final Map<String, String> properties;

    public KGNode(String id) {
        this(id, Collections.emptyMap());
    }

    public KGNode(String id, Map<String, String> properties) {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("Node id must be non‑null and non‑empty");
        }
        this.id = id;
        // Defensive copy to guarantee immutability
        this.properties = Collections.unmodifiableMap(new HashMap<>(properties));
    }

    public String getId() {
        return id;
    }

    public Map<String, String> getProperties() {
        return properties;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        KGNode kgNode = (KGNode) o;
        return id.equals(kgNode.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "KGNode{id='" + id + '\'' + ", properties=" + properties + '}';
    }
}

/**
 * Immutable representation of a directed edge (relationship) in a Knowledge Graph.
 */
public final class KGEdge {
    private final KGNode source;
    private final KGNode target;
    private final String type;
    private final Map<String, String> properties;

    public KGEdge(KGNode source, KGNode target, String type) {
        this(source, target, type, Collections.emptyMap());
    }

    public KGEdge(KGNode source, KGNode target, String type, Map<String, String> properties) {
        if (source == null || target == null) {
            throw new IllegalArgumentException("Source and target nodes must be non‑null");
        }
        if (type == null || type.isEmpty()) {
            throw new IllegalArgumentException("Edge type must be non‑null and non‑empty");
        }
        this.source = source;
        this.target = target;
        this.type = type;
        this.properties = Collections.unmodifiableMap(new HashMap<>(properties));
    }

    public KGNode getSource() {
        return source;
    }

    public KGNode getTarget() {
        return target;
    }

    public String getType() {
        return type;
    }

    public Map<String, String> getProperties() {
        return properties;
    }

    @Override
    public String toString() {
        return "KGEdge{source=" + source.getId() +
                ", target=" + target.getId() +
                ", type='" + type + '\'' +
                ", properties=" + properties + '}';
    }
}
