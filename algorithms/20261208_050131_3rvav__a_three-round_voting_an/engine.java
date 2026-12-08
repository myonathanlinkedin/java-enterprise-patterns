import java.util.*;

public final class ConsensusEngine {
    private ConsensusEngine() {
        // Utility class
    }

    public static Block runConsensus(List<Node> nodes, long seed) {
        if (nodes == null || nodes.isEmpty()) {
            return null;
        }

        // Compute total stake
        long totalStake = 0L;
        for (Node node : nodes) {
            if (node.stake > 0) {
                totalStake += node.stake;
            }
        }
        if (totalStake == 0L) {
            return null;
        }

        // Round 1: proposer selection
        Node proposer = selectProposer(nodes, seed);
        if (proposer == null) {
            return null;
        }
        Block proposal = proposer.proposeBlock();

        // Round 2: voting
        List<Vote> votes = new ArrayList<>();
        for (Node node : nodes) {
            if (node.stake > 0) {
                votes.add(node.vote(proposal));
            }
        }

        // Round 3: commit if supermajority
        long supportStake = 0L;
        for (Vote vote : votes) {
            if (vote.support) {
                Node voter = findNodeById(nodes, vote.voterId);
                if (voter != null && voter.stake > 0) {
                    supportStake += voter.stake;
                }
            }
        }

        // Supermajority threshold: > 2/3 of total stake
        if (supportStake * 3 > totalStake * 2) {
            return proposal;
        } else {
            return null;
        }
    }

    private static Node selectProposer(List<Node> nodes, long seed) {
        Random rnd = new Random(seed);
        double bestScore = -1.0;
        Node bestNode = null;
        for (Node node : nodes) {
            if (node.stake <= 0) {
                continue;
            }
            double score = rnd.nextDouble() * node.stake;
            if (score > bestScore) {
                bestScore = score;
                bestNode = node;
            }
        }
        return bestNode;
    }

    private static Node findNodeById(List<Node> nodes, String id) {
        for (Node node : nodes) {
            if (node.id.equals(id)) {
                return node;
            }
        }
        return null;
    }
}
