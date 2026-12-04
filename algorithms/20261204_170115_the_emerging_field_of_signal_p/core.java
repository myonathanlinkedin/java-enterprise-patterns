package core;

public class Graph {
    private final int n;
    private final double[][] adjacency;

    public Graph(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("Number of vertices must be positive");
        }
        this.n = n;
        this.adjacency = new double[n][n];
    }

    public int size() {
        return n;
    }

    public void addUndirectedEdge(int u, int v, double weight) {
        if (u < 0 || v < 0 || u >= n || v >= n) {
            throw new IndexOutOfBoundsException("Vertex index out of bounds");
        }
        if (weight < 0) {
            throw new IllegalArgumentException("Weight must be non‑negative");
        }
        adjacency[u][v] = weight;
        adjacency[v][u] = weight;
    }

    public double[][] getAdjacencyMatrix() {
        double[][] copy = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(adjacency[i], 0, copy[i], 0, n);
        }
        return copy;
    }
}

class MatrixUtils {
    static double[][] transpose(double[][] m) {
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

    static double[][] multiply(double[][] a, double[][] b) {
        int aRows = a.length;
        int aCols = a[0].length;
        int bRows = b.length;
        int bCols = b[0].length;
        if (aCols != bRows) {
            throw new IllegalArgumentException("Incompatible matrix dimensions");
        }
        double[][] c = new double[aRows][bCols];
        for (int i = 0; i < aRows; i++) {
            for (int k = 0; k < aCols; k++) {
                double aik = a[i][k];
                for (int j = 0; j < bCols; j++) {
                    c[i][j] += aik * b[k][j];
                }
            }
        }
        return c;
    }

    static double[] multiply(double[][] a, double[] v) {
        int rows = a.length;
        int cols = a[0].length;
        if (v.length != cols) {
            throw new IllegalArgumentException("Incompatible dimensions");
        }
        double[] res = new double[rows];
        for (int i = 0; i < rows; i++) {
            double sum = 0.0;
            for (int j = 0; j < cols; j++) {
                sum += a[i][j] * v[j];
            }
            res[i] = sum;
        }
        return res;
    }

    static double[][] identity(int n) {
        double[][] I = new double[n][n];
        for (int i = 0; i < n; i++) {
            I[i][i] = 1.0;
        }
        return I;
    }

    static double maxOffDiagonal(double[][] a) {
        int n = a.length;
        double max = 0.0;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double val = Math.abs(a[i][j]);
                if (val > max) {
                    max = val;
                }
            }
        }
        return max;
    }
}

/**
 * Implements the Jacobi eigenvalue algorithm for symmetric matrices.
 * Returns eigenvectors as columns of V and eigenvalues as a vector.
 */
class JacobiEigenDecomposition {
    private final int n;
    private final double[][] V; // eigenvectors (columns)
    private final double[] eigenvalues;
    private static final double EPS = 1e-12;
    private static final int MAX_ITER = 100;

    public JacobiEigenDecomposition(double[][] A) {
        if (A.length != A[0].length) {
            throw new IllegalArgumentException("Matrix must be square");
        }
        this.n = A.length;
        this.V = MatrixUtils.identity(n);
        double[][] D = copyMatrix(A);
        int iter = 0;
        while (MatrixUtils.maxOffDiagonal(D) > EPS && iter < MAX_ITER) {
            // Find pivot (p,q)
            int p = 0, q = 1;
            double max = Math.abs(D[0][1]);
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    double val = Math.abs(D[i][j]);
                    if (val > max) {
                        max = val;
                        p = i;
                        q = j;
                    }
                }
            }
            if (max < EPS) break;

            double phi = 0.5 * Math.atan2(2 * D[p][q], D[q][q] - D[p][p]);
            double c = Math.cos(phi);
            double s = Math.sin(phi);

            // Rotate D
            double[] Dpp = D[p];
            double[] Dqq = D[q];
            for (int k = 0; k < n; k++) {
                double dik = D[p][k];
                double djk = D[q][k];
                D[p][k] = c * dik - s * djk;
                D[q][k] = s * dik + c * djk;
            }
            for (int k = 0; k < n; k++) {
                double dkp = D[k][p];
                double dkq = D[k][q];
                D[k][p] = c * dkp - s * dkq;
                D[k][q] = s * dkp + c * dkq;
            }
            D[p][p] = c * c * Dpp[p] - 2 * s * c * Dpp[q] + s * s * Dqq[q];
            D[q][q] = s * s * Dpp[p] + 2 * s * c * Dpp[q] + c * c * Dqq[q];
            D[p][q] = D[q][p] = 0.0;

            // Update eigenvector matrix V
            for (int i = 0; i < n; i++) {
                double vip = V[i][p];
                double viq = V[i][q];
                V[i][p] = c * vip - s * viq;
                V[i][q] = s * vip + c * viq;
            }
            iter++;
        }
        this.eigenvalues = new double[n];
        for (int i = 0; i < n; i++) {
            eigenvalues[i] = D[i][i];
        }
    }

    private double[][] copyMatrix(double[][] src) {
        double[][] dst = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(src[i], 0, dst[i], 0, n);
        }
        return dst;
    }

    public double[] getEigenvalues() {
        return eigenvalues.clone();
    }

    public double[][] getEigenvectors() {
        // Return a copy where columns are eigenvectors
        double[][] copy = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(V[i], 0, copy[i], 0, n);
        }
        return copy;
    }
}

/**
 * Core class providing Graph Signal Processing utilities:
 * - Laplacian construction
 * - Eigen‑decomposition via Jacobi method
 * - Graph Fourier Transform (GFT) and its inverse
 */
public class GraphSignalProcessor {

    /**
     * Returns the combinatorial Laplacian L = D - A.
     */
    public static double[][] laplacian(Graph g) {
        int n = g.size();
        double[][] A = g.getAdjacencyMatrix();
        double[][] L = new double[n][n];
        for (int i = 0; i < n; i++) {
            double degree = 0.0;
            for (int j = 0; j < n; j++) {
                degree += A[i][j];
            }
            L[i][i] = degree;
            for (int j = 0; j < n; j++) {
                if (i != j) {
                    L[i][j] = -A[i][j];
                }
            }
        }
        return L;
    }

    /**
     * Computes eigenvalues and eigenvectors of a symmetric matrix (the Laplacian).
     * Returns a container object.
     */
    public static EigenDecomposition eigenDecompose(double[][] symmetricMatrix) {
        JacobiEigenDecomposition jacobi = new JacobiEigenDecomposition(symmetricMatrix);
        return new EigenDecomposition(jacobi.getEigenvalues(), jacobi.getEigenvectors());
    }

    /**
     * Graph Fourier Transform: \hat{x} = V^T x,
     * where columns of V are orthonormal eigenvectors of L.
     */
    public static double[] gft(double[] signal, double[][] eigenvectors) {
        double[][] Vt = MatrixUtils.transpose(eigenvectors);
        return MatrixUtils.multiply(Vt, signal);
    }

    /**
     * Inverse Graph Fourier Transform: x = V \hat{x}
     */
    public static double[] inverseGft(double[] spectral, double[][] eigenvectors) {
        return MatrixUtils.multiply(eigenvectors, spectral);
    }

    /**
     * Simple container for eigen decomposition results.
     */
    public static class EigenDecomposition {
        private final double[] eigenvalues;
        private final double[][] eigenvectors; // columns are eigenvectors

        public EigenDecomposition(double[] eigenvalues, double[][] eigenvectors) {
            this.eigenvalues = eigenvalues.clone();
            this.eigenvectors = copyMatrix(eigenvectors);
        }

        private double[][] copyMatrix(double[][] src) {
            int n = src.length;
            double[][] dst = new double[n][n];
            for (int i = 0; i < n; i++) {
                System.arraycopy(src[i], 0, dst[i], 0, n);
            }
            return dst;
        }

        public double[] getEigenvalues() {
            return eigenvalues.clone();
        }

        public double[][] getEigenvectors() {
            return copyMatrix(eigenvectors);
        }
    }
}
