package federated;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple test harness for FederatedAverager.
 * No external testing framework is used; failures throw AssertionError.
 */
public class Main {

    public static void main(String[] args) {
        testSimpleAggregation();
        testZeroWeightAggregation();
        testMismatchedDimensions();
        testEmptyUpdateList();
        System.out.println("All tests passed.");
    }

    private static void assertEquals(Model expected, Model actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + " Expected: " + expected + ", Actual: " + actual);
        }
    }

    private static void assertThrows(Class<? extends Throwable> expected, Runnable block, String msg) {
        try {
            block.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return; // success
            } else {
                throw new AssertionError(msg + " Threw unexpected exception: " + t);
            }
        }
        throw new AssertionError(msg + " Expected exception of type " + expected.getName());
    }

    // Test 1: basic weighted average
    private static void testSimpleAggregation() {
        Model m1 = new Model(new double[]{1.0, 2.0, 3.0});
        Model m2 = new Model(new double[]{4.0, 5.0, 6.0});
        ClientUpdate u1 = new ClientUpdate(m1, 2.0); // weight 2
        ClientUpdate u2 = new ClientUpdate(m2, 1.0); // weight 1

        List<ClientUpdate> updates = new ArrayList<>();
        updates.add(u1);
        updates.add(u2);

        FederatedAverager averager = new FederatedAverager();
        Model result = averager.aggregate(updates);

        // Expected: (2*m1 + 1*m2) / 3 = [(2*1+4)/3, (2*2+5)/3, (2*3+6)/3] = [2.0, 3.0, 4.0]
        Model expected = new Model(new double[]{2.0, 3.0, 4.0});
        assertEquals(expected, result, "Simple aggregation failed");
    }

    // Test 2: all zero weights should yield zero model
    private static void testZeroWeightAggregation() {
        Model m1 = new Model(new double[]{7.0, -3.0});
        Model m2 = new Model(new double[]{-2.0, 5.0});
        ClientUpdate u1 = new ClientUpdate(m1, 0.0);
        ClientUpdate u2 = new ClientUpdate(m2, 0.0);

        List<ClientUpdate> updates = List.of(u1, u2);
        FederatedAverager averager = new FederatedAverager();
        Model result = averager.aggregate(updates);
        Model expected = Model.zero(2);
        assertEquals(expected, result, "Zero‑weight aggregation failed");
    }

    // Test 3: mismatched dimensions must raise exception
    private static void testMismatchedDimensions() {
        Model m1 = new Model(new double[]{1.0, 2.0});
        Model m2 = new Model(new double[]{3.0, 4.0, 5.0}); // different dimension
        ClientUpdate u1 = new ClientUpdate(m1, 1.0);
        ClientUpdate u2 = new ClientUpdate(m2, 1.0);
        List<ClientUpdate> updates = List.of(u1, u2);
        FederatedAverager averager = new FederatedAverager();

        assertThrows(IllegalArgumentException.class,
                () -> averager.aggregate(updates),
                "Mismatched dimensions should cause IllegalArgumentException");
    }

    // Test 4: empty list must raise exception
    private static void testEmptyUpdateList() {
        FederatedAverager averager = new FederatedAverager();
        List<ClientUpdate> empty = new ArrayList<>();
        assertThrows(IllegalArgumentException.class,
                () -> averager.aggregate(empty),
                "Empty update list should cause IllegalArgumentException");
    }
}
