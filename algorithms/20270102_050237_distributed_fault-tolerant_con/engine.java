import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ConsensusEngine {

    /**
     * Executes a fault‑tolerant fuzzy consensus algorithm.
     *
     * @param agents    mutable list of agents participating in consensus
     * @param maxRounds maximum number of iterations to perform
     * @param tolerance convergence threshold on the maximum absolute change of any agent
     * @param maxFaulty maximum number of faulty (outlier) agents to discard from each side per round
     * @return a {@link ConsensusResult} describing the final consensus value and metadata
     */
    public static ConsensusResult runConsensus(List<Agent> agents,
                                               int maxRounds,
                                               double tolerance,
                                               int maxFaulty) {
        if (agents == null) {
            throw new IllegalArgumentException("Agents list cannot be null");
        }
        if (agents.isEmpty()) {
            throw new IllegalArgumentException("Agents list cannot be empty");
        }
        if (maxRounds <= 0) {
            throw new IllegalArgumentException("maxRounds must be positive");
        }
        if (tolerance <= 0) {
            throw new IllegalArgumentException("tolerance must be positive");
        }
        if (maxFaulty < 0) {
            throw new IllegalArgumentException("maxFaulty cannot be negative");
        }
        int n = agents.size();
        if (maxFaulty * 2 >= n) {
            throw new IllegalArgumentException("maxFaulty too large for the number of agents");
        }

        boolean converged = false;
        double consensus = Double.NaN;
        int lastRound = 0;

        // Pre‑compute the maximum weight for normalisation (used each round)
        double globalMaxWeight = agents.stream()
                .mapToDouble(Agent::getWeight)
                .max()
                .orElse(1.0);

        for (int round = 1; round <= maxRounds; round++) {
            lastRound = round;

            // Snapshot current values with their weights
            List<ValueWeight> snapshot = new ArrayList<>(n);
            for (Agent a : agents) {
                snapshot.add(new ValueWeight(a.getValue(), a.getWeight()));
            }

            // Sort by value to identify extreme outliers
            snapshot.sort(Comparator.comparingDouble(vw -> vw.value));

            // Trim outliers according to maxFaulty
            int start = maxFaulty;
            int end = snapshot.size() - maxFaulty;
            List<ValueWeight> trimmed = snapshot.subList(start, end);

            // Compute robust weighted average of the trimmed set
            double weightedSum = 0.0;
            double weightTotal = 0.0;
            for (ValueWeight vw : trimmed) {
                weightedSum += vw.value * vw.weight;
                weightTotal += vw.weight;
            }
            double robustAverage = weightedSum / weightTotal;

            // Update each agent towards the robust average, scaled by its relative confidence
            double maxChange = 0.0;
            for (Agent a : agents) {
                double old = a.getValue();
                double alpha = a.getWeight() / globalMaxWeight; // 0 < alpha ≤ 1
                double updated = old + alpha * (robustAverage - old);
                a.setValue(updated);
                double change = Math.abs(updated - old);
                if (change > maxChange) {
                    maxChange = change;
                }
            }

            if (maxChange < tolerance) {
                converged = true;
                consensus = robustAverage;
                break;
            }
        }

        // If not converged, compute a final robust average from the last state
        if (!converged) {
            List<ValueWeight> finalSnapshot = new ArrayList<>(n);
            for (Agent a : agents) {
                finalSnapshot.add(new ValueWeight(a.getValue(), a.getWeight()));
            }
            finalSnapshot.sort(Comparator.comparingDouble(vw -> vw.value));
            int start = maxFaulty;
            int end = finalSnapshot.size() - maxFaulty;
            List<ValueWeight> trimmed = finalSnapshot.subList(start, end);
            double weightedSum = 0.0;
            double weightTotal = 0.0;
            for (ValueWeight vw : trimmed) {
                weightedSum += vw.value * vw.weight;
                weightTotal += vw.weight;
            }
            consensus = weightedSum / weightTotal;
        }

        return new ConsensusResult(consensus, lastRound, converged);
    }

    // Simple immutable pair used internally
    private static final class ValueWeight {
        final double value;
        final double weight;

        ValueWeight(double value, double weight) {
            this.value = value;
            this.weight = weight;
        }
    }
}
