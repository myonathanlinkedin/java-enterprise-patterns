import java.util.*;

public class Main {
    public static void main(String[] args) {
        testLeaderElection();
        testLogReplication();
        testFaultTolerance();
        System.out.println("All tests passed.");
    }

    static void testLeaderElection() {
        Cluster c = new Cluster(5);
        for (int i = 0; i < 20; i++) c.tickAll();
        int leaderCount = 0;
        int leaderId = -1;
        for (Node n : c.nodes) {
            if (n.state == NodeState.LEADER) {
                leaderCount++;
                leaderId = n.id;
            }
        }
        if (leaderCount != 1) throw new AssertionError("Expected one leader, found " + leaderCount);
        if (leaderId == -1) throw new AssertionError("Leader not found");
    }

    static void testLogReplication() {
        Cluster c = new Cluster(5);
        for (int i = 0; i < 20; i++) c.tickAll();
        Node leader = null;
        for (Node n : c.nodes) if (n.state == NodeState.LEADER) leader = n;
        if (leader == null) throw new AssertionError("No leader for log replication test");
        leader.appendCommand("cmd1");
        for (int i = 0; i < 5; i++) c.tickAll();
        List<String> expected = Arrays.asList("cmd1");
        for (Node n : c.nodes) {
            if (!n.alive) continue;
            List<String> log = c.getCommittedLog(n.id);
            if (!log.equals(expected)) throw new AssertionError("Node " + n.id + " log mismatch: " + log);
        }
    }

    static void testFaultTolerance() {
        Cluster c = new Cluster(5);
        for (int i = 0; i < 20; i++) c.tickAll();
        Node leader = null;
        for (Node n : c.nodes) if (n.state == NodeState.LEADER) leader = n;
        if (leader == null) throw new AssertionError("No leader for fault tolerance test");
        c.stopNode(leader.id);
        for (int i = 0; i < 20; i++) c.tickAll();
        int newLeaderCount = 0;
        for (Node n : c.nodes) if (n.state == NodeState.LEADER) newLeaderCount++;
        if (newLeaderCount != 1) throw new AssertionError("Expected one new leader after failure, found " + newLeaderCount);
        Node newLeader = null;
        for (Node n : c.nodes) if (n.state == NodeState.LEADER) newLeader = n;
        if (newLeader == null) throw new AssertionError("No new leader after failure");
        newLeader.appendCommand("cmd2");
        for (int i = 0; i < 5; i++) c.tickAll();
        List<String> expected = Arrays.asList("cmd2");
        for (Node n : c.nodes) {
            if (!n.alive) continue;
            List<String> log = c.getCommittedLog(n.id);
            if (!log.equals(expected)) throw new AssertionError("Node " + n.id + " log mismatch after failure: " + log);
        }
    }
}
