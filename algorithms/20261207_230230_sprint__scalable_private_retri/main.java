package sprint;

import java.util.*;

public class Main {
    public static void main(String[] args) {
        testInsertionAndSize();
        testGet();
        testNeighbors();
        testRangeQuery();
        testUpdateExistingKey();
        System.out.println("All SPRINT IndexedNeighborTree tests passed.");
    }

    private static void testInsertionAndSize() {
        IndexedNeighborTree<Integer, String> tree = new IndexedNeighborTree<>();
        int[] keys = {5, 3, 7, 2, 4, 6, 8};
        for (int k : keys) {
            tree.insert(k, "v" + k);
        }
        if (tree.size() != keys.length) {
            throw new AssertionError("Size mismatch after insertions.");
        }
    }

    private static void testGet() {
        IndexedNeighborTree<Integer, String> tree = new IndexedNeighborTree<>();
        for (int i = 1; i <= 5; i++) {
            tree.insert(i, "val" + i);
        }
        for (int i = 1; i <= 5; i++) {
            String expected = "val" + i;
            String actual = tree.get(i);
            if (!expected.equals(actual)) {
                throw new AssertionError("Get failed for key " + i + ": expected " + expected + ", got " + actual);
            }
        }
        if (tree.get(99) != null) {
            throw new AssertionError("Get should return null for absent key.");
        }
    }

    private static void testNeighbors() {
        IndexedNeighborTree<Integer, String> tree = new IndexedNeighborTree<>();
        int[] keys = {5, 3, 7, 2, 4, 6, 8};
        for (int k : keys) {
            tree.insert(k, "v" + k);
        }
        // Predecessor tests
        if (!"v4".equals(tree.getPrev(5))) {
            throw new AssertionError("Prev of 5 should be v4.");
        }
        if (tree.getPrev(2) != null) {
            throw new AssertionError("Prev of smallest key should be null.");
        }
        // Successor tests
        if (!"v6".equals(tree.getNext(5))) {
            throw new AssertionError("Next of 5 should be v6.");
        }
        if (tree.getNext(8) != null) {
            throw new AssertionError("Next of largest key should be null.");
        }
    }

    private static void testRangeQuery() {
        IndexedNeighborTree<Integer, String> tree = new IndexedNeighborTree<>();
        int[] keys = {5, 3, 7, 2, 4, 6, 8};
        for (int k : keys) {
            tree.insert(k, "v" + k);
        }
        List<String> range = tree.rangeQuery(3, 6);
        List<String> expected = Arrays.asList("v3", "v4", "v5", "v6");
        if (!range.equals(expected)) {
            throw new AssertionError("Range query [3,6] failed. Expected " + expected + " got " + range);
        }
        // Empty range
        if (!tree.rangeQuery(9, 10).isEmpty()) {
            throw new AssertionError("Range query on empty interval should return empty list.");
        }
    }

    private static void testUpdateExistingKey() {
        IndexedNeighborTree<Integer, String> tree = new IndexedNeighborTree<>();
        tree.insert(5, "old");
        if (!"old".equals(tree.get(5))) {
            throw new AssertionError("Initial insert failed.");
        }
        tree.insert(5, "new");
        if (!"new".equals(tree.get(5))) {
            throw new AssertionError("Update of existing key failed.");
        }
        // Ensure neighbor structure unchanged
        tree.insert(4, "v4");
        tree.insert(6, "v6");
        if (!"v4".equals(tree.getPrev(5))) {
            throw new AssertionError("Prev after update incorrect.");
        }
        if (!"v6".equals(tree.getNext(5))) {
            throw new AssertionError("Next after update incorrect.");
        }
    }
}
