package raft;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Core Raft state machine for leader election.
 * This implementation is deterministic for unit testing: timeouts are supplied
 * explicitly by the caller via {@code tick()}.
 */
public class RaftNode {
    /** Identifier of this node (must be unique within a cluster). */
    public final int id;

    /** Current term, monotonically increasing. */
    private int currentTerm = 0;

    /** CandidateId that received vote in current term (or -1 if none). */
    private int votedFor = -1;

    /** Current role. */
    private Role role = Role.FOLLOWER;

    /** Number of votes received in the current election (including self). */
    private int votesReceived = 0;

    /** Election timeout counter (ticks remaining). */
    private int electionTimeoutTicks;

    /** Heartbeat timeout counter (ticks remaining). */
    private int heartbeatTimeoutTicks;

    /** Fixed timeout values for deterministic behaviour. */
    private final int electionTimeout;
    private final int heartbeatTimeout;

    /** Reference to the cluster for message passing (in‑memory simulation). */
    private final Cluster cluster;

    /** Random source – deterministic when seeded. */
    private final Random random;

    public RaftNode(int id, Cluster cluster, int electionTimeout, int heartbeatTimeout, long randomSeed) {
        this.id = id;
        this.cluster = cluster;
        this.electionTimeout = electionTimeout;
        this.heartbeatTimeout = heartbeatTimeout;
        this.random = new Random(randomSeed);
        resetElectionTimeout();
        resetHeartbeatTimeout();
    }

    /** Public getters for test assertions. */
    public int getCurrentTerm() { return currentTerm; }
    public Role getRole() { return role; }
    public int getVotedFor() { return votedFor; }

    /** Simulate a single time tick. */
    public void tick() {
        if (role != Role.LEADER) {
            electionTimeoutTicks--;
            if (electionTimeoutTicks <= 0) {
                startElection();
            }
        } else {
            heartbeatTimeoutTicks--;
            if (heartbeatTimeoutTicks <= 0) {
                sendHeartbeats();
                resetHeartbeatTimeout();
            }
        }
    }

    /** Transition to candidate and request votes. */
    private void startElection() {
        role = Role.CANDIDATE;
        currentTerm++;
        votedFor = id;
        votesReceived = 1; // vote for self
        resetElectionTimeout();
        // Broadcast RequestVote to all other nodes.
        RequestVote rv = new RequestVote(currentTerm, id, 0, 0);
        cluster.broadcastRequestVote(this, rv);
    }

    /** Process a RequestVote RPC received from a peer. */
    public RequestVoteResponse onRequestVote(RequestVote req) {
        if (req.term > currentTerm) {
            becomeFollower(req.term);
        }

        boolean voteGranted = false;
        if (req.term == currentTerm &&
                (votedFor == -1 || votedFor == req.candidateId) &&
                isLogUpToDate(req.lastLogIndex, req.lastLogTerm)) {
            voteGranted = true;
            votedFor = req.candidateId;
            resetElectionTimeout();
        }

        return new RequestVoteResponse(currentTerm, voteGranted);
    }

    /** Process a RequestVoteResponse from a peer. */
    public void onRequestVoteResponse(RequestVoteResponse resp) {
        if (resp.term > currentTerm) {
            becomeFollower(resp.term);
            return;
        }

        if (role != Role.CANDIDATE || resp.term < currentTerm) {
            // stale response – ignore
            return;
        }

        if (resp.voteGranted) {
            votesReceived++;
            if (votesReceived > cluster.getMajority()) {
                becomeLeader();
            }
        }
    }

    /** Process an AppendEntries (heartbeat) RPC. */
    public AppendEntriesResponse onAppendEntries(AppendEntries ae) {
        if (ae.term > currentTerm) {
            becomeFollower(ae.term);
        }

        boolean success = false;
        if (ae.term == currentTerm) {
            // valid leader
            becomeFollower(ae.term); // ensures role = FOLLOWER
            resetElectionTimeout();
            success = true;
        }

        return new AppendEntriesResponse(currentTerm, success);
    }

    /** Send heartbeat AppendEntries to all peers. */
    private void sendHeartbeats() {
        AppendEntries ae = new AppendEntries(currentTerm, id, 0, 0, 0);
        cluster.broadcastAppendEntries(this, ae);
    }

    /** Transition to leader role. */
    private void becomeLeader() {
        role = Role.LEADER;
        resetHeartbeatTimeout();
        // Immediately send initial heartbeat
        sendHeartbeats();
    }

    /** Transition to follower role with given term. */
    private void becomeFollower(int term) {
        role = Role.FOLLOWER;
        currentTerm = term;
        votedFor = -1;
        resetElectionTimeout();
    }

    /** Helper: log up‑to‑date check (simplified – always true). */
    private boolean isLogUpToDate(int lastLogIndex, int lastLogTerm) {
        // For this pure election engine we ignore log contents.
        return true;
    }

    private void resetElectionTimeout() {
        // deterministic: use fixed timeout; could add jitter via random if desired.
        electionTimeoutTicks = electionTimeout;
    }

    private void resetHeartbeatTimeout() {
        heartbeatTimeoutTicks = heartbeatTimeout;
    }

    /** Simple in‑memory cluster abstraction for unit testing. */
    public static class Cluster {
        private final List<RaftNode> nodes = new ArrayList<>();

        public void addNode(RaftNode node) {
            nodes.add(node);
        }

        public int getMajority() {
            return nodes.size() / 2 + 1;
        }

        /** Deliver RequestVote to all nodes except the sender. */
        public void broadcastRequestVote(RaftNode sender, RequestVote rv) {
            for (RaftNode n : nodes) {
                if (n.id == sender.id) continue;
                RequestVoteResponse resp = n.onRequestVote(rv);
                sender.onRequestVoteResponse(resp);
            }
        }

        /** Deliver AppendEntries (heartbeat) to all nodes except the sender. */
        public void broadcastAppendEntries(RaftNode sender, AppendEntries ae) {
            for (RaftNode n : nodes) {
                if (n.id == sender.id) continue;
                n.onAppendEntries(ae);
            }
        }

        /** Tick all nodes (simulates passage of time). */
        public void tickAll() {
            for (RaftNode n : nodes) {
                n.tick();
            }
        }
    }
}
