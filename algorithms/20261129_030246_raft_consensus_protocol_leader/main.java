package raft;

public class Main {
    public static void main(String[] args) {
        testSingleNodeElectionTimeout();
        testThreeNodeLeaderElection();
        testLeaderStepDownOnHigherTerm();
        testFollowerResetsElectionTimeoutOnHeartbeat();
        System.out.println("All Raft election engine tests passed.");
    }

    /** Test that a solitary follower becomes candidate after timeout. */
    private static void testSingleNodeElectionTimeout() {
        RaftNode.Cluster cluster = new RaftNode.Cluster();
        RaftNode node = new RaftNode(1, cluster, 3, 2, 42L);
        cluster.addNode(node);

        // advance time until election timeout fires
        for (int i = 0; i < 3; i++) {
            node.tick();
        }

        assert node.getRole() == Role.CANDIDATE : "Node should be candidate after timeout";
        assert node.getCurrentTerm() == 1 : "Term should have incremented to 1";
        assert node.getVotedFor() == 1 : "Node should have voted for itself";
    }

    /** Test that in a 3‑node cluster one node becomes leader after receiving majority votes. */
    private static void testThreeNodeLeaderElection() {
        RaftNode.Cluster cluster = new RaftNode.Cluster();
        RaftNode n1 = new RaftNode(1, cluster, 5, 2, 1L);
        RaftNode n2 = new RaftNode(2, cluster, 5, 2, 2L);
        RaftNode n3 = new RaftNode(3, cluster, 5, 2, 3L);
        cluster.addNode(n1);
        cluster.addNode(n2);
        cluster.addNode(n3);

        // Force n1 to start election (simulate timeout)
        for (int i = 0; i < 5; i++) n1.tick();

        // n1 should now be leader because it receives votes from n2 and n3
        assert n1.getRole() == Role.LEADER : "Node 1 should have become leader";
        assert n1.getCurrentTerm() == 1 : "Leader term should be 1";

        // Followers must have updated term and votedFor cleared
        assert n2.getRole() == Role.FOLLOWER : "Node 2 should be follower";
        assert n3.getRole() == Role.FOLLOWER : "Node 3 should be follower";
        assert n2.getCurrentTerm() == 1 : "Followers term should match leader";
        assert n3.getCurrentTerm() == 1 : "Followers term should match leader";
    }

    /** Test that a leader steps down when it receives an AppendEntries with higher term. */
    private static void testLeaderStepDownOnHigherTerm() {
        RaftNode.Cluster cluster = new RaftNode.Cluster();
        RaftNode leader = new RaftNode(1, cluster, 5, 2, 10L);
        RaftNode follower = new RaftNode(2, cluster, 5, 2, 20L);
        cluster.addNode(leader);
        cluster.addNode(follower);

        // Make node 1 leader
        for (int i = 0; i < 5; i++) leader.tick(); // election timeout -> candidate -> leader
        assert leader.getRole() == Role.LEADER;

        // Simulate a higher‑term leader (node 2) sending heartbeat
        AppendEntries higherTermAE = new AppendEntries(5, 2, 0, 0, 0);
        leader.onAppendEntries(higherTermAE);

        assert leader.getRole() == Role.FOLLOWER : "Leader should step down to follower on higher term";
        assert leader.getCurrentTerm() == 5 : "Term should be updated to higher term";
    }

    /** Test that a follower resets its election timeout upon receiving a valid heartbeat. */
    private static void testFollowerResetsElectionTimeout() {
        RaftNode.Cluster cluster = new RaftNode.Cluster();
        RaftNode follower = new RaftNode(1, cluster, 4, 2, 30L);
        RaftNode leader = new RaftNode(2, cluster, 4, 2, 40L);
        cluster.addNode(follower);
        cluster.addNode(leader);

        // Leader becomes leader immediately (force term)
        leader.becomeLeader(); // use reflection via public method? We'll simulate via internal call.
        // Since becomeLeader is private, we trigger via heartbeat after election.
        // Simulate leader's first heartbeat
        AppendEntries hb = new AppendEntries(0, leader.id, 0, 0, 0);
        follower.onAppendEntries(hb);
        // At this point follower's election timeout should have been reset to 4.

        // Advance 3 ticks – still should be follower (timeout not yet expired)
        for (int i = 0; i < 3; i++) follower.tick();
        assert follower.getRole() == Role.FOLLOWER : "Follower should remain follower before timeout";

        // One more tick should trigger election timeout -> candidate
        follower.tick();
        assert follower.getRole() == Role.CANDIDATE : "Follower should become candidate after timeout";
    }
}
