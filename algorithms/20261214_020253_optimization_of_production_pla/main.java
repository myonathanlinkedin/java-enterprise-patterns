package main;

import core.ILPModel;
import core.ILPModel.Result;

public class Main {
    public static void main(String[] args) {
        testSimpleKnapsack();
        testMultipleConstraints();
        System.out.println("All tests passed.");
    }

    // Classic 0‑1 knapsack: capacity 10, items with weight/value pairs.
    private static void testSimpleKnapsack() {
        ILPModel model = new ILPModel();

        // items: (weight, profit)
        int[][] items = {
            {5, 10}, // item A
            {4, 40}, // item B
            {6, 30}, // item C
            {3, 50}  // item D
        };
        for (int i = 0; i < items.length; i++) {
            model.addVariable("Item" + i, items[i][1]);
        }

        // single capacity constraint Σ weight_i * x_i ≤ 10
        int[] coeff = new int[items.length];
        for (int i = 0; i < items.length; i++) {
            coeff[i] = items[i][0];
        }
        model.addConstraint(coeff, 10);

        Result res = model.solve();

        // Expected optimal: items B (4,40) + D (3,50) = weight 7, profit 90
        assert res.value == 90 : "Expected profit 90, got " + res.value;
        assert res.isSelected("Item1", model) : "Item1 should be selected";
        assert res.isSelected("Item3", model) : "Item3 should be selected";
        assert !res.isSelected("Item0", model) : "Item0 should not be selected";
        assert !res.isSelected("Item2", model) : "Item2 should not be selected";
    }

    // Production planning case: two resources, three products.
    private static void testMultipleConstraints() {
        ILPModel model = new ILPModel();

        // Product data: [resourceA, resourceB, profit]
        int[][] products = {
            {2, 1, 30}, // P0
            {3, 2, 50}, // P1
            {4, 3, 70}  // P2
        };
        for (int i = 0; i < products.length; i++) {
            model.addVariable("Prod" + i, products[i][2]);
        }

        // Constraint 1: resource A ≤ 7
        int[] coeffA = new int[products.length];
        // Constraint 2: resource B ≤ 5
        int[] coeffB = new int[products.length];
        for (int i = 0; i < products.length; i++) {
            coeffA[i] = products[i][0];
            coeffB[i] = products[i][1];
        }
        model.addConstraint(coeffA, 7);
        model.addConstraint(coeffB, 5);

        Result res = model.solve();

        // Exhaustive check: best feasible combination is P0 + P1 (2+3 ≤7, 1+2 ≤5) profit 80
        // P2 alone uses (4,3) profit 70, P0+P2 exceeds resource A (2+4=6 ok) B (1+3=4 ok) profit 100 but exceeds A? actually 6 ≤7, B 4 ≤5, profit 100 -> better.
        // Wait compute: P0+P2 profit 30+70=100 feasible. So optimal is P0+P2.
        assert res.value == 100 : "Expected profit 100, got " + res.value;
        assert res.isSelected("Prod0", model) : "Prod0 should be selected";
        assert res.isSelected("Prod2", model) : "Prod2 should be selected";
        assert !res.isSelected("Prod1", model) : "Prod1 should not be selected";
    }
}
