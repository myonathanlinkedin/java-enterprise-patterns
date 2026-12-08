import java.util.Objects;

public final class Node {
    public final String id;
    public final long stake;
    public final boolean isByzantine;

    public Node(String id, long stake, boolean isByzantine) {
        this.id = Objects.requireNonNull(id);
        this.stake = stake;
        this.isByzantine = isByzantine;
    }

    public Block proposeBlock() {
        return new Block("Block by " + id, id);
    }

    public Vote vote(Block proposal) {
        if (isByzantine) {
            // Byzantine node votes against the proposal
            return new Vote(id, proposal.data, false);
        } else {
            // Honest node votes for the proposal
            return new Vote(id, proposal.data, true);
        }
    }
}

public final class Block {
    public final String data;
    public final String proposerId;

    public Block(String data, String proposerId) {
        this.data = Objects.requireNonNull(data);
        this.proposerId = Objects.requireNonNull(proposerId);
    }
}

public final class Vote {
    public final String voterId;
    public final String blockData;
    public final boolean support;

    public Vote(String voterId, String blockData, boolean support) {
        this.voterId = Objects.requireNonNull(voterId);
        this.blockData = Objects.requireNonNull(blockData);
        this.support = support;
    }
}
