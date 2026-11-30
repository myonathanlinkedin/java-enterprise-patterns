import java.util.Random;

public class Main {
    public static void main(String[] args) {
        testBasicFunctionality();
        testRandomSubstrings();
        testSizeBound();
        System.out.println("All tests passed");
    }

    private static void testBasicFunctionality() {
        SuffixAutomaton sam = new SuffixAutomaton("ababa");
        assertTrue(sam.contains("aba"));
        assertTrue(sam.contains("bab"));
        assertTrue(sam.contains("ababa"));
        assertTrue(sam.contains("ba"));
        assertTrue(sam.contains(""));          // empty string is always a substring
        assertFalse(sam.contains("c"));
        assertFalse(sam.contains("abb"));
    }

    private static void testRandomSubstrings() {
        Random rand = new Random(0);
        int n = 1000;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append((char) ('a' + rand.nextInt(3))); // alphabet {a,b,c}
        }
        String source = sb.toString();
        SuffixAutomaton sam = new SuffixAutomaton(source);

        // Verify that every true substring reported by the automaton really exists.
        for (int i = 0; i < 200; i++) {
            int l = rand.nextInt(n + 1);
            int r = l + rand.nextInt(n - l + 1);
            String sub = source.substring(l, r);
            assertTrue(sam.contains(sub));
        }

        // Verify that a random string not present in source is rejected.
        for (int i = 0; i < 100; i++) {
            int len = rand.nextInt(5) + 1;
            StringBuilder t = new StringBuilder();
            for (int j = 0; j < len; j++) {
                t.append((char) ('a' + rand.nextInt(3)));
            }
            String candidate = t.toString();
            if (!source.contains(candidate)) {
                assertFalse(sam.contains(candidate));
            }
        }
    }

    private static void testSizeBound() {
        String s = "abcdefghijklmnopqrstuvwxyz";
        SuffixAutomaton sam = new SuffixAutomaton(s);
        int maxAllowed = 2 * s.length() - 1;
        if (sam.size() > maxAllowed) {
            throw new AssertionError(
                "Automaton size exceeds theoretical bound: " + sam.size() + " > " + maxAllowed);
        }
    }

    // Simple assertion helpers without relying on the -ea flag.
    private static void assertTrue(boolean condition) {
        if (!condition) {
            throw new AssertionError("Expected true but was false");
        }
    }

    private static void assertFalse(boolean condition) {
        if (condition) {
            throw new AssertionError("Expected false but was true");
        }
    }
}
