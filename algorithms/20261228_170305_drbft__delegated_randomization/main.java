import java.util.*;

public class Main {
    public static void main(String[] args) {
        testConsensusNormal();
        testConsensusWithFaulty();
        testRandomization();
        System.out.println("All tests passed.");
    }

    private static void testConsensusNormal() {
        List<DRBFT.Node> nodes = Arrays.asList(
                new DRBFT.Node("A", false),
                new DRBFT.Node("B", false),
                new DRBFT.Node("C", false),
                new DRBFT.Node("D", false)
        );
        DRBFT protocol = new DRBFT(nodes, 1, "secret");
        for (int i = 0; i < 5; i++) {
            protocol.runRound();
        }
        assert protocol.getChainLength() == 5 : "Chain length should be 5";
        for (int h = 1; h <= 5; h++) {
            DRBFT.Block block = protocol.getBlock(h);
            assert block != null : "Block at height " + h + " should exist";
            assert block.height == h : "Block height mismatch";
        }
    }

    private static void testConsensusWithFaulty() {
        List<DRBFT.Node> nodes = Arrays.asList(
                new DRBFT.Node("A", false),
                new DRBFT.Node("B", false),
                new DRBFT.Node("C", true), // faulty
                new DRBFT.Node("D", false)
        );
        DRBFT protocol = new DRBFT(nodes, 1, "secret");
        for (int i = 0; i < 5; i++) {
            protocol.runRound();
        }
        assert protocol.getChainLength() == 5 : "Chain length should be 5 even with faulty node";
    }

    private static void testRandomization() {
        List<DRBFT.Node> nodes = Arrays.asList(
                new DRBFT.Node("A", false),
                new DRBFT.Node("B", false),
                new DRBFT.Node("C", false),
                new DRBFT.Node("D", false)
        );
        DRBFT protocol = new DRBFT(nodes, 1, "secret");
        List<String> leaders = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            protocol.runRound();
            leaders.add(protocol.getLeaders().get(i));
        }
        Set<String> uniqueLeaders = new HashSet<>(leaders);
        assert uniqueLeaders.size() > 1 : "Leaders should vary across rounds";
    }
}
