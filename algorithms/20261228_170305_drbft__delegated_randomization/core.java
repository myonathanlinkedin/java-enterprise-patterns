import java.util.*;
import java.security.*;

public class DRBFT {
    public static class Block {
        public final int height;
        public final String data;
        public final String hash;
        public final String proposerId;

        public Block(int height, String data, String proposerId) {
            this.height = height;
            this.data = data;
            this.proposerId = proposerId;
            this.hash = computeHash();
        }

        private String computeHash() {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                String input = height + ":" + data + ":" + proposerId;
                byte[] digest = md.digest(input.getBytes());
                return bytesToHex(digest);
            } catch (NoSuchAlgorithmException e) {
                throw new RuntimeException(e);
            }
        }

        private static String bytesToHex(byte[] bytes) {
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        }
    }

    public static class Node {
        public final String id;
        public final boolean isFaulty;

        public Node(String id, boolean isFaulty) {
            this.id = id;
            this.isFaulty = isFaulty;
        }
    }

    private final List<Node> nodes;
    private final int f;
    private final String secret;
    private int currentHeight = 0;
    private final Map<Integer, Block> chain = new HashMap<>();
    private final Map<Integer, Set<String>> votes = new HashMap<>();

    public DRBFT(List<Node> nodes, int f, String secret) {
        if (nodes.size() < 3 * f + 1) {
            throw new IllegalArgumentException("Insufficient nodes for given f");
        }
        this.nodes = new ArrayList<>(nodes);
        this.f = f;
        this.secret = secret;
    }

    public void runRound() {
        currentHeight++;
        Node leader = selectLeader();
        Block block = new Block(currentHeight, "Block " + currentHeight, leader.id);
        votes.put(currentHeight, new HashSet<>());
        for (Node node : nodes) {
            if (node.isFaulty) {
                continue; // faulty node does not vote
            }
            votes.get(currentHeight).add(node.id);
        }
        if (votes.get(currentHeight).size() >= 2 * f + 1) {
            chain.put(currentHeight, block);
        }
    }

    private Node selectLeader() {
        int seed = getRandomSeed();
        int index = Math.floorMod(seed, nodes.size());
        return nodes.get(index);
    }

    private int getRandomSeed() {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String input = secret + ":" + currentHeight;
            byte[] digest = md.digest(input.getBytes());
            int seed = ((digest[0] & 0xFF) << 24) | ((digest[1] & 0xFF) << 16)
                    | ((digest[2] & 0xFF) << 8) | (digest[3] & 0xFF);
            return seed;
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public Block getBlock(int height) {
        return chain.get(height);
    }

    public int getChainLength() {
        return chain.size();
    }

    public List<String> getLeaders() {
        List<String> leaders = new ArrayList<>();
        for (int h = 1; h <= currentHeight; h++) {
            Node leader = selectLeaderAtHeight(h);
            leaders.add(leader.id);
        }
        return leaders;
    }

    private Node selectLeaderAtHeight(int height) {
        int seed = getRandomSeedAtHeight(height);
        int index = Math.floorMod(seed, nodes.size());
        return nodes.get(index);
    }

    private int getRandomSeedAtHeight(int height) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String input = secret + ":" + height;
            byte[] digest = md.digest(input.getBytes());
            int seed = ((digest[0] & 0xFF) << 24) | ((digest[1] & 0xFF) << 16)
                    | ((digest[2] & 0xFF) << 8) | (digest[3] & 0xFF);
            return seed;
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
