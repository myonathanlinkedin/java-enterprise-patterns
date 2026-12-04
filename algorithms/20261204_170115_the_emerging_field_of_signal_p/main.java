package main;

import core.Graph;
import core.GraphSignalProcessor;
import core.GraphSignalProcessor.EigenDecomposition;

public class Main {
    private static final double TOL = 1e-8;

    public static void main(String[] args) {
        testPathGraphThreeNodes();
        testGftRoundTrip();
        System.out.println("All tests passed.");
    }

    private static void assertClose(double a, double b, double tol, String msg) {
        if (Math.abs(a - b) > tol) {
            throw new AssertionError(msg + ": expected " + b + " but got " + a);
        }
    }

    private static void assertArrayClose(double[] a, double[] b, double tol, String msg) {
        if (a.length != b.length) {
            throw new AssertionError(msg + ": length mismatch");
        }
        for (int i = 0; i < a.length; i++) {
            assertClose(a[i], b[i], tol, msg + " at index " + i);
        }
    }

    private static void testPathGraphThreeNodes() {
        // Build path graph: 0-1-2
        Graph g = new Graph(3);
        g.addUndirectedEdge(0, 1, 1.0);
        g.addUndirectedEdge(1, 2, 1.0);

        double[][] L = GraphSignalProcessor.laplacian(g);
        // Expected Laplacian:
        // [ 1 -1  0]
        // [-1  2 -1]
        // [ 0 -1  1]
        double[][] expected = {
            {1.0, -1.0, 0.0},
            {-1.0, 2.0, -1.0},
            {0.0, -1.0, 1.0}
        };
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                assertClose(L[i][j], expected[i][j], TOL, "Laplacian entry mismatch");
            }
        }

        EigenDecomposition ed = GraphSignalProcessor.eigenDecompose(L);
        double[] vals = ed.getEigenvalues();
        double[][] vecs = ed.getEigenvectors();

        // Verify that L * v_i ≈ λ_i * v_i for each eigenpair
        for (int i = 0; i < 3; i++) {
            double lambda = vals[i];
            double[] vi = new double[3];
            for (int row = 0; row < 3; row++) {
                vi[row] = vecs[row][i];
            }
            double[] Lvi = multiplyMatrixVector(L, vi);
            double[] lambdaVi = scaleVector(vi, lambda);
            assertArrayClose(Lvi, lambdaVi, 1e-6, "Eigenpair verification failed for index " + i);
        }

        // Verify orthonormality of eigenvectors: V^T V ≈ I
        double[][] VtV = multiplyMatrices(transpose(vecs), vecs);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                double expected = (i == j) ? 1.0 : 0.0;
                assertClose(VtV[i][j], expected, 1e-6, "Orthonormality check failed");
            }
        }
    }

    private static void testGftRoundTrip() {
        // Same path graph
        Graph g = new Graph(4);
        g.addUndirectedEdge(0, 1, 1.0);
        g.addUndirectedEdge(1, 2, 1.0);
        g.addUndirectedEdge(2, 3, 1.0);

        double[][] L = GraphSignalProcessor.laplacian(g);
        EigenDecomposition ed = GraphSignalProcessor.eigenDecompose(L);
        double[][] V = ed.getEigenvectors();

        double[] signal = {1.0, 2.0, 3.0, 4.0};
        double[] spectral = GraphSignalProcessor.gft(signal, V);
        double[] reconstructed = GraphSignalProcessor.inverseGft(spectral, V);
        assertArrayClose(signal, reconstructed, 1e-6, "GFT round‑trip reconstruction");
    }

    // Helper linear‑algebra utilities (duplicate of core.MatrixUtils to keep main self‑contained)
    private static double[] multiplyMatrixVector(double[][] M, double[] v) {
        int rows = M.length;
        int cols = M[0].length;
        if (v.length != cols) {
            throw new IllegalArgumentException("Dimension mismatch");
        }
        double[] res = new double[rows];
        for (int i = 0; i < rows; i++) {
            double sum = 0.0;
            for (int j = 0; j < cols; j++) {
                sum += M[i][j] * v[j];
            }
            res[i] = sum;
        }
        return res;
    }

    private static double[] scaleVector(double[] v, double s) {
        double[] out = new double[v.length];
        for (int i = 0; i < v.length; i++) {
            out[i] = v[i] * s;
        }
        return out;
    }

    private static double[][] transpose(double[][] m) {
        int rows = m.length;
        int cols = m[0].length;
        double[][] t = new double[cols][rows];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                t[j][i] = m[i][j];
            }
        }
        return t;
    }

    private static double[][] multiplyMatrices(double[][] A, double[][] B) {
        int aRows = A.length;
        int aCols = A[0].length;
        int bRows = B.length;
        int bCols = B[0].length;
        if (aCols != bRows) {
            throw new IllegalArgumentException("Incompatible dimensions");
        }
        double[][] C = new double[aRows][bCols];
        for (int i = 0; i < aRows; i++) {
            for (int k = 0; k < aCols; k++) {
                double aik = A[i][k];
                for (int j = 0; j < bCols; j++) {
                    C[i][j] += aik * B[k][j];
                }
            }
        }
        return C;
    }
}
