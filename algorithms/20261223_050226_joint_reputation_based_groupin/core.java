import java.util.*;
import java.util.stream.*;

class Node {
    final int id;
    final double reputation;
    final boolean byzantine;

    Node(int id, double reputation, boolean byzantine) {
        this.id = id;
        this.reputation = reputation;
        this.byzantine = byzantine;
    }

    /** Returns the vote for a given integer proposal.
     *  Honest nodes repeat the proposal, Byzantine nodes flip the least‑significant bit. */
    int vote(int proposal) {
        return byzantine ? (proposal ^ 1) : proposal;
    }
}

class Group {
    final List<Node> members;
    final int f;               // maximum tolerated Byzantine nodes (n >= 3f+1)
    final int needed;          // votes required for consensus (2f+1)

    Group(List<Node> members) {
        if (members == null || members.isEmpty())
            throw new IllegalArgumentException("Group must contain at least one node");
        this.members = new ArrayList<>(members);
        this.f = (members.size() - 1) / 3;
        this.needed = 2 * f + 1;
        if (members.size() < 3 * f + 1)
            throw new IllegalArgumentException("Group size violates n >= 3f+1");
    }

    /** Runs a single‑round BFT consensus on the supplied integer proposal.
     *  Returns the agreed value or null if consensus cannot be reached. */
    Integer runConsensus(int proposal) {
        Map<Integer, Integer> tally = new HashMap<>();
        for (Node n : members) {
            int v = n.vote(proposal);
            tally.merge(v, 1, Integer::sum);
        }
        for (Map.Entry<Integer, Integer> e : tally.entrySet()) {
            if (e.getValue() >= needed) {
                return e.getKey();
            }
        }
        return null;
    }
}

class HierarchicalConsensus {
    final List<Group> subGroups;
    final Group topGroup;   // representatives of each sub‑group

    HierarchicalConsensus(List<Group> subGroups) {
        if (subGroups == null || subGroups.isEmpty())
            throw new IllegalArgumentException("At least one sub‑group required");
        this.subGroups = new ArrayList<>(subGroups);
        List<Node> reps = subGroups.stream()
                .map(g -> g.members.stream()
                        .max(Comparator.comparingDouble(n -> n.reputation))
                        .orElseThrow())
                .collect(Collectors.toList());
        this.topGroup = new Group(reps);
    }

    /** Proposes an integer value to the whole hierarchy.
     *  Returns the final agreed value or null if any level fails. */
    Integer propose(int value) {
        List<Integer> subResults = new ArrayList<>();
        for (Group g : subGroups) {
            Integer r = g.runConsensus(value);
            if (r == null) return null;          // sub‑group could not reach consensus
            subResults.add(r);
        }
        // Simple aggregation: majority of sub‑group results becomes the top‑group proposal
        int proposal = mostCommon(subResults);
        return topGroup.runConsensus(proposal);
    }

    private static int mostCommon(List<Integer> values) {
        Map<Integer, Long> freq = values.stream()
                .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
        return freq.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElseThrow()
                .getKey();
    }
}
