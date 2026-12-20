import java.util.*;

public final class Main {
    public static void main(String[] args) {
        runTests();
        System.out.println("All tests passed.");
    }

    private static void runTests() {
        testEmptySequence();
        testCapacityZero();
        testCapacityLarge();
        testSimpleSequence();
        testRepeatedPages();
        testCapacityOne();
        testComplexSequence();
        testCapacityTwo();
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " Expected: " + expected + ", Actual: " + actual);
        }
    }

    private static void testEmptySequence() {
        int[] refs = new int[0];
        int misses = PageReplacementEngine.optimalPageFaults(refs, 3);
        assertEquals(0, misses, "Empty sequence");
    }

    private static void testCapacityZero() {
        int[] refs = {1, 2, 3, 4};
        int misses = PageReplacementEngine.optimalPageFaults(refs, 0);
        assertEquals(refs.length, misses, "Capacity zero");
    }

    private static void testCapacityLarge() {
        int[] refs = {1, 2, 3, 4, 5};
        int misses = PageReplacementEngine.optimalPageFaults(refs, 10);
        assertEquals(5, misses, "Capacity larger than distinct pages");
    }

    private static void testSimpleSequence() {
        int[] refs = {1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5};
        int misses = PageReplacementEngine.optimalPageFaults(refs, 3);
        assertEquals(8, misses, "Simple sequence");
    }

    private static void testRepeatedPages() {
        int[] refs = {1, 1, 1, 1};
        int misses = PageReplacementEngine.optimalPageFaults(refs, 1);
        assertEquals(1, misses, "Repeated pages");
    }

    private static void testCapacityOne() {
        int[] refs = {1, 2, 1, 2, 1, 2};
        int misses = PageReplacementEngine.optimalPageFaults(refs, 1);
        assertEquals(6, misses, "Capacity one");
    }

    private static void testComplexSequence() {
        int[] refs = {1, 2, 3, 1, 2, 3};
        int misses = PageReplacementEngine.optimalPageFaults(refs, 2);
        assertEquals(4, misses, "Complex sequence");
    }

    private static void testCapacityTwo() {
        int[] refs = {1, 2, 3, 4, 5};
        int misses = PageReplacementEngine.optimalPageFaults(refs, 2);
        assertEquals(5, misses, "Capacity two");
    }
}
