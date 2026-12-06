import java.util.Map;
import java.util.HashMap;

/**
 * Represents a storage node in the simulated distributed system.
 */
public class Node {
    public final int id;
    public boolean up;
    public final Map<String, String> store;

    public Node(int id) {
        this.id = id;
        this.up = true;
        this.store = new HashMap<>();
    }

    /** Returns true if the node contains the given key. */
    public boolean containsKey(String key) {
        return store.containsKey(key);
    }

    /** Retrieves the value for the given key; caller must ensure key exists. */
    public String get(String key) {
        return store.get(key);
    }

    /** Stores the key/value pair. */
    public void put(String key, String value) {
        store.put(key, value);
    }

    /** Clears all stored data (used when node is recovered). */
    public void clear() {
        store.clear();
    }
}
