package core;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a single decision variable (binary) in the ILP model.
 */
final class Variable {
    final String name;
    final int index; // position in the model's variable list

    Variable(String name, int index) {
        this.name = name;
        this.index = index;
    }
}

/**
 * Represents a linear constraint of the form
 *   Σ (coeff[i] * x_i) ≤ bound
 * where x_i are binary variables.
 */
final class Constraint {
    final int[] coeff; // coefficient per variable (same order as model.variables)
    final int bound;   // right‑hand side

    Constraint(int[] coeff, int bound) {
        this.coeff = coeff.clone();
        this.bound = bound;
    }
}

/**
 * Integer Linear Programming model for binary variables.
 * Objective: maximize Σ (value[i] * x_i)
 */
public final class ILPModel {
    final List<Variable> variables = new ArrayList<>();
    final List<Integer> values = new ArrayList<>(); // profit per variable
    final List<Constraint> constraints = new ArrayList<>();

    /**
     * Adds a new binary variable with a given profit.
     *
     * @param name  human readable identifier
     * @param profit contribution to the objective function
     * @return the created Variable instance
     */
    public Variable addVariable(String name, int profit) {
        Variable v = new Variable(name, variables.size());
        variables.add(v);
        values.add(profit);
        return v;
    }

    /**
     * Adds a linear inequality constraint.
     *
     * @param coeff array of coefficients (must match number of variables)
     * @param bound right‑hand side of the inequality
     */
    public void addConstraint(int[] coeff, int bound) {
        if (coeff.length != variables.size()) {
            throw new IllegalArgumentException("Coefficient length mismatch.");
        }
        constraints.add(new Constraint(coeff, bound));
    }

    /**
     * Solves the model using a depth‑first branch‑and‑bound algorithm.
     *
     * @return a Result object containing optimal value and variable assignment
     */
    public Result solve() {
        int n = variables.size();
        int[] assignment = new int[n]; // 0/1 values, initially all 0
        Result best = new Result(-1, new int[n]); // start with infeasible low bound
        branch(0, 0, assignment, best);
        return best;
    }

    // Recursive branch‑and‑bound search
    private void branch(int idx, int currentValue, int[] assignment, Result best) {
        int n = variables.size();

        // Compute optimistic bound: current value + sum of profits of all remaining vars
        int optimistic = currentValue;
        for (int i = idx; i < n; i++) {
            optimistic += values.get(i);
        }
        if (optimistic <= best.value) {
            // Cannot beat current best, prune
            return;
        }

        if (idx == n) {
            // All variables decided – check feasibility
            if (feasible(assignment)) {
                if (currentValue > best.value) {
                    best.value = currentValue;
                    System.arraycopy(assignment, 0, best.assignment, 0, n);
                }
            }
            return;
        }

        // Branch 1: set variable idx = 1
        assignment[idx] = 1;
        int newValue = currentValue + values.get(idx);
        if (partialFeasible(idx, assignment)) {
            branch(idx + 1, newValue, assignment, best);
        }

        // Branch 0: set variable idx = 0
        assignment[idx] = 0;
        if (partialFeasible(idx, assignment)) {
            branch(idx + 1, currentValue, assignment, best);
        }

        // Reset for caller (not strictly needed)
        assignment[idx] = 0;
    }

    // Checks feasibility of a *complete* assignment
    private boolean feasible(int[] assignment) {
        for (Constraint c : constraints) {
            int sum = 0;
            for (int i = 0; i < assignment.length; i++) {
                sum += c.coeff[i] * assignment[i];
            }
            if (sum > c.bound) {
                return false;
            }
        }
        return true;
    }

    // Checks feasibility of constraints that can already be violated
    // given decisions up to index idx (inclusive). Unassigned vars are treated as 0.
    private boolean partialFeasible(int idx, int[] assignment) {
        for (Constraint c : constraints) {
            int sum = 0;
            for (int i = 0; i <= idx; i++) {
                sum += c.coeff[i] * assignment[i];
            }
            if (sum > c.bound) {
                return false;
            }
        }
        return true;
    }

    /**
     * Result container for the solver.
     */
    public static final class Result {
        public int value;          // optimal objective value
        public final int[] assignment; // binary vector of variable values

        Result(int value, int[] assignment) {
            this.value = value;
            this.assignment = assignment;
        }

        /**
         * Returns true if variable with given name is selected (value 1).
         */
        public boolean isSelected(String varName, ILPModel model) {
            for (Variable v : model.variables) {
                if (v.name.equals(varName)) {
                    return assignment[v.index] == 1;
                }
            }
            throw new IllegalArgumentException("Variable not found: " + varName);
        }
    }
}
