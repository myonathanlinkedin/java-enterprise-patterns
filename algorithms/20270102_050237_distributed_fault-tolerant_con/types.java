public final class Agent {
    private final int id;
    private double value;
    private final double weight; // confidence weight, must be > 0

    public Agent(int id, double initialValue, double weight) {
        if (weight <= 0) {
            throw new IllegalArgumentException("Weight must be positive");
        }
        this.id = id;
        this.value = initialValue;
        this.weight = weight;
    }

    public int getId() {
        return id;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double v) {
        this.value = v;
    }

    public double getWeight() {
        return weight;
    }
}

public final class ConsensusResult {
    private final double consensusValue;
    private final int rounds;
    private final boolean converged;

    public ConsensusResult(double consensusValue, int rounds, boolean converged) {
        this.consensusValue = consensusValue;
        this.rounds = rounds;
        this.converged = converged;
    }

    public double getConsensusValue() {
        return consensusValue;
    }

    public int getRounds() {
        return rounds;
    }

    public boolean isConverged() {
        return converged;
    }
}
