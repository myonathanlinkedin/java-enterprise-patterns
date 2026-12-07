package sprint;

import java.util.*;

public class IndexedNeighborTree<K extends Comparable<K>, V> {
    private Node<K, V> root;
    private int size;
    // Map for O(1) node lookup
    private final HashMap<K, Node<K, V>> nodeMap = new HashMap<>();
    // In‑order list for neighbor indexing
    private final ArrayList<Node<K, V>> inorderList = new ArrayList<>();

    public int size() {
        return size;
    }

    /** Insert a key/value pair. If the key already exists, its value is replaced. */
    public void insert(K key, V value) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");

        Node<K, V> existing = nodeMap.get(key);
        if (existing != null) {
            existing.value = value;
            return;
        }

        root = insertRecursive(root, key, value, null);
        size++;
    }

    private Node<K, V> insertRecursive(Node<K, V> current, K key, V value, Node<K, V> parent) {
        if (current == null) {
            Node<K, V> newNode = new Node<>(key, value, parent);
            // maintain auxiliary structures
            nodeMap.put(key, newNode);
            int idx = Collections.binarySearch(inorderList, newNode, Comparator.comparing(n -> n.key));
            if (idx < 0) idx = -idx - 1;
            inorderList.add(idx, newNode);
            return newNode;
        }
        int cmp = key.compareTo(current.key);
        if (cmp < 0) {
            current.left = insertRecursive(current.left, key, value, current);
        } else {
            current.right = insertRecursive(current.right, key, value, current);
        }
        return current;
    }

    /** Retrieve the value associated with the given key, or null if absent. */
    public V get(K key) {
        Node<K, V> node = nodeMap.get(key);
        return node == null ? null : node.value;
    }

    /** Retrieve the value whose key is the immediate predecessor of the given key. */
    public V getPrev(K key) {
        Node<K, V> node = nodeMap.get(key);
        if (node == null) return null;
        int idx = Collections.binarySearch(inorderList, node, Comparator.comparing(n -> n.key));
        if (idx <= 0) return null;
        return inorderList.get(idx - 1).value;
    }

    /** Retrieve the value whose key is the immediate successor of the given key. */
    public V getNext(K key) {
        Node<K, V> node = nodeMap.get(key);
        if (node == null) return null;
        int idx = Collections.binarySearch(inorderList, node, Comparator.comparing(n -> n.key));
        if (idx < 0) return null; // should not happen
        if (idx >= inorderList.size() - 1) return null;
        return inorderList.get(idx + 1).value;
    }

    /** Return a list of values whose keys lie in the inclusive range [fromKey, toKey] in sorted order. */
    public List<V> rangeQuery(K fromKey, K toKey) {
        if (fromKey.compareTo(toKey) > 0) {
            return Collections.emptyList();
        }
        // Find first index >= fromKey
        Node<K, V> dummyFrom = new Node<>(fromKey, null, null);
        int startIdx = Collections.binarySearch(inorderList, dummyFrom, Comparator.comparing(n -> n.key));
        if (startIdx < 0) startIdx = -startIdx - 1;

        // Find last index <= toKey
        Node<K, V> dummyTo = new Node<>(toKey, null, null);
        int endIdx = Collections.binarySearch(inorderList, dummyTo, Comparator.comparing(n -> n.key));
        if (endIdx < 0) endIdx = -endIdx - 2; // last element less than toKey

        if (startIdx > endIdx) {
            return Collections.emptyList();
        }

        List<V> result = new ArrayList<>(endIdx - startIdx + 1);
        for (int i = startIdx; i <= endIdx; i++) {
            result.add(inorderList.get(i).value);
        }
        return result;
    }
}
