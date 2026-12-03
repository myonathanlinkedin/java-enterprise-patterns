package federated;

import java.util.List;
import java.util.Objects;

/**
 * Immutable representation of a model as a vector of doubles.
 */
public final class Model {
    private final double[] weights;

    public Model(double[] weights) {
        this.weights = Objects.requireNonNull(weights).clone();
    }

    public int dimension() {
        return weights.length;
    }

    public double[] getWeights() {
        return weights.clone();
    }

    /**
     * Returns a new Model that is this model scaled by a scalar.
     */
    public Model scale(double scalar) {
        double[] result = new double[weights.length];
        for (int i = 0; i < weights.length; i++) {
            result[i] = weights[i] * scalar;
        }
        return new Model(result);
    }

    /**
     * Returns a new Model that is the element‑wise sum of this and other.
     */
    public Model add(Model other) {
        if (other == null) {
            throw new IllegalArgumentException("Other model must not be null");
        }
        if (this.dimension() != other.dimension()) {
            throw new IllegalArgumentException("Model dimensions must match");
        }
        double[] result = new double[weights.length];
        for (int i = 0; i < weights.length; i++) {
            result[i] = this.weights[i] + other.weights[i];
        }
        return new Model(result);
    }

    /**
     * Returns a zero model of the same dimension.
     */
    public static Model zero(int dimension) {
        if (dimension < 0) {
            throw new IllegalArgumentException("Dimension must be non‑negative");
        }
        return new Model(new double[dimension]);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Model model = (Model) o;
        if (this.dimension() != model.dimension()) return false;
        for (int i = 0; i < weights.length; i++) {
            if (Double.compare(this.weights[i], model.weights[i]) != 0) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        return Objects.hash(weights.length, java.util.Arrays.hashCode(weights));
    }

    @Override
    public String toString() {
        return java.util.Arrays.toString(weights);
    }
}

/**
 * Container for a client’s model update together with its relative weight
 * (e.g., number of local samples).
 */
public final class ClientUpdate {
    private final Model model;
    private final double weight; // must be non‑negative

    public ClientUpdate(Model model, double weight) {
        if (model == null) {
            throw new IllegalArgumentException("Model must not be null");
        }
        if (weight < 0) {
            throw new IllegalArgumentException("Weight must be non‑negative");
        }
        this.model = model;
        this.weight = weight;
    }

    public Model getModel() {
        return model;
    }

    public double getWeight() {
        return weight;
    }
}

/**
 * Implements the classic Federated Averaging (FedAvg) aggregation rule.
 */
public final class FederatedAverager {

    /**
     * Aggregates a list of client updates into a global model.
     *
     * @param updates non‑empty list of client updates
     * @return weighted average model
     * @throws IllegalArgumentException if the list is empty,
     *                                  if any model dimensions differ,
     *                                  or if total weight is zero.
     */
    public Model aggregate(List<ClientUpdate> updates) {
        if (updates == null || updates.isEmpty()) {
            throw new IllegalArgumentException("Update list must be non‑empty");
        }

        // Determine dimension from first update
        int dim = updates.get(0).getModel().dimension();

        // Validate dimensions and compute total weight
        double totalWeight = 0.0;
        for (ClientUpdate cu : updates) {
            if (cu == null) {
                throw new IllegalArgumentException("ClientUpdate entry cannot be null");
            }
            if (cu.getModel().dimension() != dim) {
                throw new IllegalArgumentException("All models must share the same dimension");
            }
            totalWeight += cu.getWeight();
        }

        if (totalWeight == 0.0) {
            // Return zero model of appropriate dimension
            return Model.zero(dim);
        }

        // Weighted sum
        Model weightedSum = Model.zero(dim);
        for (ClientUpdate cu : updates) {
            Model scaled = cu.getModel().scale(cu.getWeight());
            weightedSum = weightedSum.add(scaled);
        }

        // Divide by total weight
        return weightedSum.scale(1.0 / totalWeight);
    }
}
