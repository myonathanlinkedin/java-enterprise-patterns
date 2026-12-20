import java.util.*;

enum NodeState {FOLLOWER, CANDIDATE, LEADER}

class LogEntry {
    final int term;
    final String command;
    LogEntry(int term, String command) { this.term = term; this.command = command; }
}

class Node {
    final int id;
    NodeState state = NodeState.FOLLOWER;
    int currentTerm = 0;
    Integer votedFor = null;
    final List<LogEntry> log = new ArrayList<>();
    int commitIndex = 0;
    int lastApplied = 0;
    final int electionTimeout = 5; // ticks
    final int heartbeatInterval = 1; // ticks
    int timeoutCounter = 0;
    boolean alive = true;
    final Cluster cluster;

    Node(int id, Cluster cluster) { this.id = id; this.cluster = cluster; }

    void tick() {
        if (!alive) return;
        timeoutCounter++;
        if (state == NodeState.LEADER) {
            if (timeoutCounter >= heartbeatInterval) {
                timeoutCounter = 0;
                sendAppendEntries();
            }
        } else {
            if (timeoutCounter >= electionTimeout) {
                timeoutCounter = 0;
                startElection();
            }
        }
    }

    void startElection() {
        state = NodeState.CANDIDATE;
        currentTerm++;
        votedFor = id;
        int votes = 1; // vote for self
        for (Node n : cluster.nodes) {
            if (n.id == id) continue;
            if (!n.alive) continue;
            if (n.receiveRequestVote(id, currentTerm)) votes++;
        }
        if (votes > cluster.nodes.size() / 2) {
            becomeLeader();
        }
    }

    boolean receiveRequestVote(int candidateId, int term) {
        if (!alive) return false;
        if (term < currentTerm) return false;
        if (term > currentTerm) {
            currentTerm = term;
            state = NodeState.FOLLOWER;
            votedFor = null;
        }
        if (votedFor == null || votedFor == candidateId) {
            votedFor = candidateId;
            timeoutCounter = 0;
            return true;
        }
        return false;
    }

    void becomeLeader() {
        state = NodeState.LEADER;
        timeoutCounter = 0;
        sendAppendEntries();
    }

    void sendAppendEntries() {
        for (Node n : cluster.nodes) {
            if (n.id == id || !n.alive) continue;
            n.receiveAppendEntries(id, currentTerm, log, commitIndex);
        }
    }

    void receiveAppendEntries(int leaderId, int term, List<LogEntry> leaderLog, int leaderCommit) {
        if (!alive) return;
        if (term < currentTerm) return;
        currentTerm = term;
        state = NodeState.FOLLOWER;
        timeoutCounter = 0;
        if (leaderLog.size() > log.size()) {
            log.clear();
            log.addAll(leaderLog);
        }
        if (leaderCommit > commitIndex) {
            commitIndex = Math.min(leaderCommit, log.size());
        }
    }

    void appendCommand(String cmd) {
        if (state != NodeState.LEADER) return;
        log.add(new LogEntry(currentTerm, cmd));
        commitIndex = log.size();
        sendAppendEntries();
    }
}

class Cluster {
    final List<Node> nodes = new ArrayList<>();

    Cluster(int nodeCount) {
        for (int i = 0; i < nodeCount; i++) {
            nodes.add(new Node(i, this));
        }
    }

    void tickAll() {
        for (Node n : nodes) n.tick();
    }

    void stopNode(int id) {
        for (Node n : nodes) if (n.id == id) n.alive = false;
    }

    void startNode(int id) {
        for (Node n : nodes) if (n.id == id) n.alive = true;
    }

    List<String> getCommittedLog(int id) {
        Node n = nodes.get(id);
        List<String> cmds = new ArrayList<>();
        for (int i = 0; i < n.commitIndex; i++) {
            cmds.add(n.log.get(i).command);
        }
        return cmds;
    }
}
