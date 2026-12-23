import java.util.*;
public class Main {
    public static void main(String[] args) {
        testAllHonest();
        testByzantineWithinTolerance();
        testByzantineExceedsTolerance();
        System.out.println("All tests passed.");
    }

    /** Helper to build a node list. */
    private static List<Node> buildNodes(int startId, int count, double repBase, int byzantineCount) {
        List<Node> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            boolean byz = i < byzantineCount;
            double rep = repBase + i * 0.1;
            list.add(new Node(startId + i, rep, byz));
        }
        return list;
    }

    /** Test where every node is honest – consensus must succeed. */
    private static void testAllHonest() {
        List<Group> groups = new ArrayList<>();
        for (int g = 0; g < 3; g++) {
            List<Node> nodes = buildNodes(g * 10, 7, 1.0, 0); // n=7 => f=2, needed=5
            groups.add(new Group(nodes));
        }
        HierarchicalConsensus hc = new HierarchicalConsensus(groups);
        Integer result = hc.propose(42);
        assert result != null && result == 42 : "All‑honest test failed";
    }

    /** Test with Byzantine nodes within the tolerated bound – consensus must still succeed. */
    private static void testByzantineWithinTolerance() {
        List<Group> groups = new ArrayList<>();
        // each group: 7 nodes, tolerate up to 2 Byzantine
        for (int g = 0; g < 3; g++) {
            List<Node> nodes = buildNodes(g * 10, 7, 1.0, 2); // 2 Byzantine per group
            groups.add(new Group(nodes));
        }
        HierarchicalConsensus hc = new HierarchicalConsensus(groups);
        Integer result = hc.propose(99);
        assert result != null && result == 99 : "Byzantine‑within‑tolerance test failed";
    }

    /** Test where a sub‑group exceeds its Byzantine limit – overall consensus must fail. */
    private static void testByzantineExceedsTolerance() {
        List<Group> groups = new ArrayList<>();
        // First group exceeds tolerance (5 Byzantine out of 7)
        groups.add(new Group(buildNodes(0, 7, 1.0, 5)));
        // Remaining groups are honest
        for (int g = 1; g < 3; g++) {
            groups.add(new Group(buildNodes(g * 10, 7, 1.0, 0)));
        }
        HierarchicalConsensus hc = new HierarchicalConsensus(groups);
        Integer result = hc.propose(123);
        assert result == null : "Byzantine‑exceeds‑tolerance test should have failed";
    }
}
