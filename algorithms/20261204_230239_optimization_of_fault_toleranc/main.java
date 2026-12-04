import java.util.*;

public class Main {
    public static void main(String[] args) {
        testBasicConsensus();
        testConsensusWithFailedAcceptor();
        testMultipleProposersConflict();
        testProposerFailureRecovery();
        System.out.println("All tests passed.");
    }

    /** Test that a single proposer reaches consensus when all acceptors are alive. */
    private static void testBasicConsensus() {
        List<PaxosCore.Acceptor<String>> acceptors = createAcceptors(5);
        PaxosCore.Learner<String> learner = new PaxosCore.Learner<>();
        PaxosCore.PaxosSimulator<String> sim = new PaxosCore.PaxosSimulator<>(acceptors, new ArrayList<>(), learner);
        PaxosCore.Proposer<String> proposer = new PaxosCore.Proposer<>(1, "VALUE_A", sim);
        sim.proposers.add(proposer);
        boolean decided = proposer.propose();
        assert decided : "Proposer should have decided";
        Optional<String> result = sim.getDecidedValue();
        assert result.isPresent() && result.get().equals("VALUE_A") : "Decided value mismatch";
    }

    /** Test that consensus is still reached when one acceptor is down. */
    private static void testConsensusWithFailedAcceptor() {
        List<PaxosCore.Acceptor<String>> acceptors = createAcceptors(5);
        // Fail one acceptor
        acceptors.get(0).setAlive(false);
        PaxosCore.Learner<String> learner = new PaxosCore.Learner<>();
        PaxosCore.PaxosSimulator<String> sim = new PaxosCore.PaxosSimulator<>(acceptors, new ArrayList<>(), learner);
        PaxosCore.Proposer<String> proposer = new PaxosCore.Proposer<>(2, "VALUE_B", sim);
        sim.proposers.add(proposer);
        boolean decided = proposer.propose();
        assert decided : "Proposer should decide despite one failed acceptor";
        Optional<String> result = sim.getDecidedValue();
        assert result.isPresent() && result.get().equals("VALUE_B") : "Decided value mismatch with failure";
    }

    /** Test that two proposers with different values converge to a single value. */
    private static void testMultipleProposersConflict() {
        List<PaxosCore.Acceptor<String>> acceptors = createAcceptors(7);
        PaxosCore.Learner<String> learner = new PaxosCore.Learner<>();
        PaxosCore.PaxosSimulator<String> sim = new PaxosCore.PaxosSimulator<>(acceptors, new ArrayList<>(), learner);
        PaxosCore.Proposer<String> p1 = new PaxosCore.Proposer<>(1, "VAL1", sim);
        PaxosCore.Proposer<String> p2 = new PaxosCore.Proposer<>(2, "VAL2", sim);
        sim.proposers.add(p1);
        sim.proposers.add(p2);
        // Run proposers sequentially; Paxos guarantees safety
        boolean d1 = p1.propose();
        boolean d2 = p2.propose();
        assert d1 || d2 : "At least one proposer must succeed";
        Optional<String> result = sim.getDecidedValue();
        assert result.isPresent() : "A value must be decided";
        String decided = result.get();
        assert decided.equals("VAL1") || decided.equals("VAL2") : "Decided value must be one of the proposals";
    }

    /** Test that if the first proposer fails after prepare, the second can still achieve consensus. */
    private static void testProposerFailureRecovery() {
        List<PaxosCore.Acceptor<String>> acceptors = createAcceptors(5);
        PaxosCore.Learner<String> learner = new PaxosCore.Learner<>();
        PaxosCore.PaxosSimulator<String> sim = new PaxosCore.PaxosSimulator<>(acceptors, new ArrayList<>(), learner);
        PaxosCore.Proposer<String> p1 = new PaxosCore.Proposer<>(1, "FIRST", sim);
        PaxosCore.Proposer<String> p2 = new PaxosCore.Proposer<>(2, "SECOND", sim);
        sim.proposers.add(p1);
        sim.proposers.add(p2);

        // Simulate p1 failing after sending prepare (no accept phase)
        int proposalNumber = 100; // arbitrary high number to ensure uniqueness
        List<PaxosCore.Acceptor<String>> promises = sim.broadcastPrepare(p1, proposalNumber);
        // p1 does not send accept; now p2 runs full protocol
        boolean decided = p2.propose();
        assert decided : "Second proposer should achieve consensus after first failure";
        Optional<String> result = sim.getDecidedValue();
        assert result.isPresent() && result.get().equals("SECOND") : "Decided value should be from second proposer";
    }

    /** Helper to create a list of acceptors with sequential IDs. */
    private static List<PaxosCore.Acceptor<String>> createAcceptors(int count) {
        List<PaxosCore.Acceptor<String>> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new PaxosCore.Acceptor<>(i));
        }
        return list;
    }
}
