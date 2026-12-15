public class Main {
    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }

    private static void testBasicFunctionality() {
        // Parameters chosen to keep memory modest while still exercising the algorithm
        int depth = 5;
        int width = 64; // power of two
        int bloomSize = 1024; // bits
        int bloomHashes = 4;

        CMSBloom sketch = new CMSBloom(depth, width, bloomSize, bloomHashes);

        // Insert a known set of items with known frequencies
        String[] items = {"apple", "banana", "cherry", "date", "elderberry"};
        long[] counts = {10, 5, 2, 7, 1};

        for (int i = 0; i < items.length; i++) {
            for (int c = 0; c < counts[i]; c++) {
                sketch.add(items[i]);
            }
        }

        // Verify that estimates are never less than true counts (no underestimation)
        for (int i = 0; i < items.length; i++) {
            long est = sketch.estimate(items[i]);
            assertTrue(est >= counts[i],
                    "Estimate for " + items[i] + " should be >= true count. Got " + est + ", expected at least " + counts[i]);
        }

        // Verify that unseen items return zero (Bloom filter guarantees no false negatives)
        String unseen = "fig";
        long estUnseen = sketch.estimate(unseen);
        assertTrue(estUnseen == 0L,
                "Estimate for unseen item should be 0. Got " + estUnseen);
    }

    private static void testBloomFalsePositiveImpact() {
        // Small Bloom filter to provoke false positives
        int depth = 4;
        int width = 32;
        int bloomSize = 64; // very small, many false positives expected
        int bloomHashes = 3;

        CMSBloom sketch = new CMSBloom(depth, width, bloomSize, bloomHashes);

        // Insert a single item many times
        String heavy = "heavy";
        for (int i = 0; i < 1000; i++) {
            sketch.add(heavy);
        }

        // Insert many distinct low-frequency items
        for (int i = 0; i < 200; i++) {
            sketch.add("item" + i);
        }

        // Heavy item should have a high estimate
        long heavyEst = sketch.estimate(heavy);
        assertTrue(heavyEst >= 1000L,
                "Heavy item estimate should be >= 1000. Got " + heavyEst);

        // Pick an item that was never added; due to false positive it may appear present,
        // but its estimate must never be less than zero and should be bounded by the
        // maximum count of any inserted element (no underestimation guarantee needed).
        String neverSeen = "never_seen";
        long neverEst = sketch.estimate(neverSeen);
        assertTrue(neverEst >= 0L,
                "Estimate for never-seen item must be non‑negative");
        // It should never exceed the heavy count by more than a small constant factor;
        // this is a soft sanity check (not a strict guarantee of the algorithm).
        assertTrue(neverEst <= heavyEst,
                "Estimate for never‑seen item should not exceed heavy item estimate");
    }

    private static void testEdgeCases() {
        // Test empty string handling
        CMSBloom sketch = new CMSBloom(3, 16, 128, 2);
        sketch.add("");
        long est = sketch.estimate("");
        assertTrue(est >= 1L, "Empty string should have estimate >= 1 after insertion");

        // Test large count addition
        sketch.add("big", Long.MAX_VALUE / 2);
        long bigEst = sketch.estimate("big");
        assertTrue(bigEst >= Long.MAX_VALUE / 2,
                "Large count should be reflected in estimate");
    }

    public static void main(String[] args) {
        testBasicFunctionality();
        testBloomFalsePositiveImpact();
        testEdgeCases();

        System.out.println("All tests passed successfully.");
    }
}
