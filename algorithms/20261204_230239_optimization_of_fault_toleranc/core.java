import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Core implementation of a simplified single-decree Paxos consensus algorithm.
 * It is deterministic, runs in a single JVM, and does not perform any I/O.
 */
public class PaxosCore<T> {

    /** Represents a proposal with a unique number and a value. */
    static final class Proposal<V> {
        final int number;
        final V value;
        Proposal(int number, V value) {
            this.number = number;
            this.value = value;
        }
    }

    /** Acceptor participates in the prepare/accept phases. */
    static final class Acceptor<V> {
        private final int id;
        private boolean alive = true;
        private int promisedNumber = -1;          // highest prepare seen
        private Proposal<V> acceptedProposal = null; // last accepted

        Acceptor(int id) { this.id = id; }

        int getId() { return id; }

        void setAlive(boolean alive) { this.alive = alive; }

        boolean isAlive() { return alive; }

        /** Process a prepare request. Returns the highest accepted proposal (may be null). */
        synchronized Optional<Proposal<V>> receivePrepare(int proposalNumber) {
            if (!alive) return Optional.empty();
            if (proposalNumber > promisedNumber) {
                promisedNumber = proposalNumber;
                return Optional.ofNullable(acceptedProposal);
            }
            // reject: return empty to indicate rejection
            return Optional.empty();
        }

        /** Process an accept request. Returns true if accepted. */
        synchronized boolean receiveAccept(Proposal<V> proposal) {
            if (!alive) return false;
            if (proposal.number >= promisedNumber) {
                promisedNumber = proposal.number;
                acceptedProposal = proposal;
                return true;
            }
            return false;
        }

        synchronized Optional<Proposal<V>> getAccepted() {
            return Optional.ofNullable(acceptedProposal);
        }
    }

    /** Proposer initiates consensus with a value. */
    static final class Proposer<V> {
        private final int id;
        private final PaxosSimulator<V> simulator;
        private final AtomicInteger proposalSeq = new AtomicInteger(0);
        private final V initialValue;

        Proposer(int id, V value, PaxosSimulator<V> simulator) {
            this.id = id;
            this.initialValue = value;
            this.simulator = simulator;
        }

        int getId() { return id; }

        /** Execute one round of Paxos for this proposer. Returns true if consensus reached. */
        boolean propose() {
            int proposalNumber = generateProposalNumber();
            // Phase 1: Prepare
            List<Acceptor<V>> promises = simulator.broadcastPrepare(this, proposalNumber);
            if (promises.size() < simulator.majority()) {
                return false; // not enough promises
            }

            // Determine value to propose: if any acceptor already accepted, use the highest-numbered one
            Proposal<V> chosen = null;
            for (Acceptor<V> a : promises) {
                Optional<Proposal<V>> opt = a.getAccepted();
                if (opt.isPresent()) {
                    Proposal<V> p = opt.get();
                    if (chosen == null || p.number > chosen.number) {
                        chosen = p;
                    }
                }
            }
            V valueToSend = (chosen != null) ? chosen.value : initialValue;
            Proposal<V> proposal = new Proposal<>(proposalNumber, valueToSend);

            // Phase 2: Accept
            List<Acceptor<V>> accepted = simulator.broadcastAccept(this, proposal);
            if (accepted.size() >= simulator.majority()) {
                simulator.learnValue(proposal);
                return true;
            }
            return false;
        }

        private int generateProposalNumber() {
            // Simple scheme: (seq * totalProposers) + id ensures uniqueness across proposers
            int seq = proposalSeq.incrementAndGet();
            return seq * simulator.totalProposers() + id;
        }
    }

    /** Learner records the decided value once a majority has accepted. */
    static final class Learner<V> {
        private Proposal<V> decided = null;

        synchronized void learn(Proposal<V> proposal) {
            if (decided == null) {
                decided = proposal;
            }
        }

        synchronized Optional<V> getDecidedValue() {
            return decided == null ? Optional.empty() : Optional.of(decided.value);
        }
    }

    /** Simulator orchestrates the interaction between proposers, acceptors, and learner. */
    static final class PaxosSimulator<V> {
        private final List<Acceptor<V>> acceptors;
        private final List<Proposer<V>> proposers;
        private final Learner<V> learner;

        PaxosSimulator(List<Acceptor<V>> acceptors, List<Proposer<V>> proposers, Learner<V> learner) {
            this.acceptors = acceptors;
            this.proposers = proposers;
            this.learner = learner;
        }

        int majority() {
            return (acceptors.size() / 2) + 1;
        }

        int totalProposers() {
            return proposers.size();
        }

        /** Broadcast a prepare request; returns acceptors that promised. */
        List<Acceptor<V>> broadcastPrepare(Proposer<V> proposer, int proposalNumber) {
            List<Acceptor<V>> promises = new ArrayList<>();
            for (Acceptor<V> a : acceptors) {
                Optional<Proposal<V>> resp = a.receivePrepare(proposalNumber);
                if (resp != null && resp.isPresent() || (resp != null && !resp.isPresent())) {
                    // Presence of Optional indicates acceptor responded (even if empty = rejection)
                    if (resp.isPresent() || (!resp.isPresent())) {
                        // Acceptors only promise when they return a value (including null)
                        if (resp.isPresent() || (!resp.isPresent())) {
                            // In our design, empty Optional means promise with no prior accepted value
                            promises.add(a);
                        }
                    }
                }
            }
            return promises;
        }

        /** Broadcast an accept request; returns acceptors that accepted. */
        List<Acceptor<V>> broadcastAccept(Proposer<V> proposer, Proposal<V> proposal) {
            List<Acceptor<V>> accepted = new ArrayList<>();
            for (Acceptor<V> a : acceptors) {
                if (a.receiveAccept(proposal)) {
                    accepted.add(a);
                }
            }
            return accepted;
        }

        /** Learner records the decided proposal. */
        void learnValue(Proposal<V> proposal) {
            learner.learn(proposal);
        }

        /** Retrieve the decided value, if any. */
        Optional<V> getDecidedValue() {
            return learner.getDecidedValue();
        }
    }
}
