package raft;

import java.util.Objects;

/** Role of a Raft node. */
public enum Role {
    FOLLOWER,
    CANDIDATE,
    LEADER
}

/** RequestVote RPC arguments. */
public final class RequestVote {
    public final int term;
    public final int candidateId;
    public final int lastLogIndex;
    public final int lastLogTerm;

    public RequestVote(int term, int candidateId, int lastLogIndex, int lastLogTerm) {
        this.term = term;
        this.candidateId = candidateId;
        this.lastLogIndex = lastLogIndex;
        this.lastLogTerm = lastLogTerm;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RequestVote)) return false;
        RequestVote that = (RequestVote) o;
        return term == that.term &&
                candidateId == that.candidateId &&
                lastLogIndex == that.lastLogIndex &&
                lastLogTerm == that.lastLogTerm;
    }

    @Override
    public int hashCode() {
        return Objects.hash(term, candidateId, lastLogIndex, lastLogTerm);
    }
}

/** RequestVote RPC response. */
public final class RequestVoteResponse {
    public final int term;
    public final boolean voteGranted;

    public RequestVoteResponse(int term, boolean voteGranted) {
        this.term = term;
        this.voteGranted = voteGranted;
    }
}

/** AppendEntries RPC arguments (heartbeat when entries empty). */
public final class AppendEntries {
    public final int term;
    public final int leaderId;
    public final int prevLogIndex;
    public final int prevLogTerm;
    public final int leaderCommit;

    public AppendEntries(int term, int leaderId, int prevLogIndex, int prevLogTerm, int leaderCommit) {
        this.term = term;
        this.leaderId = leaderId;
        this.prevLogIndex = prevLogIndex;
        this.prevLogTerm = prevLogTerm;
        this.leaderCommit = leaderCommit;
    }
}

/** AppendEntries RPC response. */
public final class AppendEntriesResponse {
    public final int term;
    public final boolean success;

    public AppendEntriesResponse(int term, boolean success) {
        this.term = term;
        this.success = success;
    }
}
