import java.util.*;

public class Main {
    public static void main(String[] args) {
        runAllTests();
        System.out.println("All tests passed.");
    }

    private static void runAllTests() {
        testBasicHitMiss();
        testLFUEviction();
        testThrashingBoost();
        testAdmissionControlLimit();
        testStabilityUnderRandomAccess();
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("Assertion failed: " + msg);
    }

    private static void assertFalse(boolean cond, String msg) {
        if (cond) throw new AssertionError("Assertion failed: " + msg);
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("Assertion failed: " + msg + " (expected=" + expected + ", actual=" + actual + ")");
    }

    // 1. Basic hit/miss behavior
    private static void testBasicHitMiss() {
        PrefixCache cache = new PrefixCache(3, 5, 3);
        assertFalse(cache.access("alpha"), "First access should be miss");
        assertTrue(cache.access("alpha"), "Second access should be hit");
        assertEquals(2, cache.getHitCount("alpha"), "Hit count after two accesses");
        assertEquals(1, cache.size(), "Cache size after single insertion");
    }

    // 2. LFU eviction when capacity exceeded
    private static void testLFUEviction() {
        PrefixCache cache = new PrefixCache(2, 5, 3);
        cache.access("A"); // miss, insert
        cache.access("B"); // miss, insert
        cache.access("A"); // hit, A count=2
        // Next insertion should evict B (hitCount=1) because A has higher count
        cache.access("C"); // miss, cause eviction
        Set<String> cached = cache.getCachedPrefixes();
        assertTrue(cached.contains("A"), "A should remain after eviction");
        assertTrue(cached.contains("C"), "C should be inserted");
        assertFalse(cached.contains("B"), "B should have been evicted");
        assertEquals(2, cache.getHitCount("A"), "A hit count preserved");
        assertEquals(1, cache.getHitCount("C"), "C initial hit count");
    }

    // 3. Thrashing detection boosts hit count on rapid re‑admission
    private static void testThrashingBoost() {
        PrefixCache cache = new PrefixCache(1, 3, 3);
        cache.access("X"); // miss, insert X
        cache.access("Y"); // miss, evicts X, inserts Y
        // X was evicted at request 2, now request 3 is within thrashWindow=3
        cache.access("X"); // miss, re‑admit X with boosted count
        assertTrue(cache.getCachedPrefixes().contains("X"), "X should be re‑admitted");
        assertEquals(2, cache.getHitCount("X"), "X should have boosted hit count (max+1)");
        // Ensure Y was evicted
        assertFalse(cache.getCachedPrefixes().contains("Y"), "Y should have been evicted");
    }

    // 4. Admission control denies after exceeding thrash limit
    private static void testAdmissionControlLimit() {
        PrefixCache cache = new PrefixCache(1, 2, 2); // allow at most 2 thrashing events
        cache.access("P"); // insert P
        cache.access("Q"); // evict P, insert Q
        cache.access("P"); // thrash 1, re‑admit P, evict Q
        cache.access("Q"); // thrash 2, re‑admit Q, evict P
        // Next re‑admission of P should be denied
        boolean admitted = cache.access("P"); // should be false (miss and denied)
        assertFalse(admitted, "Admission should be denied after exceeding thrash limit");
        // Cache should still contain Q
        assertTrue(cache.getCachedPrefixes().contains("Q"), "Q should remain");
        assertFalse(cache.getCachedPrefixes().contains("P"), "P should not be re‑admitted");
    }

    // 5. Stability under random access pattern (deterministic seed)
    private static void testStabilityUnderRandomAccess() {
        PrefixCache cache = new PrefixCache(4, 5, 3);
        String[] prefixes = {"a","b","c","d","e","f"};
        Random rnd = new Random(42);
        for (int i = 0; i < 1000; i++) {
            String p = prefixes[rnd.nextInt(prefixes.length)];
            cache.access(p);
        }
        // After many accesses, the cache should contain the four most frequently accessed prefixes.
        Map<String, Integer> freq = new HashMap<>();
        for (String p : prefixes) freq.put(p, 0);
        rnd = new Random(42);
        for (int i = 0; i < 1000; i++) {
            String p = prefixes[rnd.nextInt(prefixes.length)];
            freq.put(p, freq.get(p) + 1);
        }
        List<String> sorted = new ArrayList<>(Arrays.asList(prefixes));
        sorted.sort((x, y) -> Integer.compare(freq.get(y), freq.get(x)));
        Set<String> expectedTop = new HashSet<>(sorted.subList(0, 4));
        assertEquals(expectedTop, cache.getCachedPrefixes(), "Cache should hold top‑4 frequent prefixes");
    }
}
