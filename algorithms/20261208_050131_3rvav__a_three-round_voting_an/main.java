import java.util.*;

public final class Main {
    private Main() {
        // Utility class
    }

    public static void main(String[] args) {
        // Enable assertions
        boolean assertionsEnabled = false;
        assert assertionsEnabled = true; // Intentional side effect
        if (!assertionsEnabled) {
            System.err.println("Assertions are not enabled. Run with -ea.");
            System.exit(1);
        }

        testConsensusHonest();
        testConsensusByzantineLessThanThird();
        testConsensusByzantineMoreThanThird();
        testSingleNode();
        testZeroStake();
        testEmptyNodes();

        System.out.println("All tests passed.");
    }

    private static void testConsensusHonest() {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            nodes.add(new Node("Node" + i, 1L, false));
        }
        Block result = ConsensusEngine.runConsensus(nodes, 42L);
        assert result != null : "Honest consensus should commit.";
        assert result.proposerId.startsWith("Node") : "Proposer should be a node.";
    }

    private static void testConsensusByzantineLessThanThird() {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            boolean byz = i < 3; // 3 Byzantine nodes
            nodes.add(new Node("Node" + i, 1L, byz));
        }
        Block result = ConsensusEngine.runConsensus(nodes, 123L);
        assert result != null : "Consensus should commit with <1/3 Byzantine stake.";
    }

    private static void testConsensusByzantineMoreThanThird() {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            boolean byz = i < 4; // 4 Byzantine nodes
            nodes.add(new Node("Node" + i, 1L, byz));
        }
        Block result = ConsensusEngine.runConsensus(nodes, 456L);
        assert result == null : "Consensus should not commit with >=1/3 Byzantine stake.";
    }

    private static void testSingleNode() {
        List<Node> nodes = Collections.singletonList(new Node("Solo", 10L, false));
        Block result = ConsensusEngine.runConsensus(nodes, 789L);
        assert result != null : "Single honest node should commit.";
        assert result.proposerId.equals("Solo") : "Proposer should be the single node.";
    }

    private static void testZeroStake() {
        List<Node> nodes = new ArrayList<>();
        nodes.add(new Node("ZeroStake", 0L, false));
        nodes.add(new Node("Honest", 5L, false));
        Block result = ConsensusEngine.runConsensus(nodes, 101L);
        assert result != null : "Consensus should commit ignoring zero stake node.";
        assert result.proposerId.equals("Honest") : "Proposer should be the honest node.";
    }

    private static void testEmptyNodes() {
        List<Node> nodes = Collections.emptyList();
        Block result = ConsensusEngine.runConsensus(nodes, 202L);
        assert result == null : "Empty node list should return null.";
    }
}
