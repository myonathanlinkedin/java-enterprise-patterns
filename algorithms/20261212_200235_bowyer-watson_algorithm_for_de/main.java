package delaunay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Driver program containing exhaustive unit‑tests for the Bowyer‑Watson implementation.
 * All tests are executed via Java assertions; run with the -ea flag.
 */
public class Main {
    public static void main(String[] args) {
        testSimpleTriangle();
        testSquareSubdivision();
        testCollinearRejection();
        testRandomPointsStability();
        System.out.println("All Delaunay tests passed.");
    }

    /** A single triangle – the algorithm should return exactly one triangle. */
    private static void testSimpleTriangle() {
        List<Point> pts = List.of(
                new Point(0.0, 0.0),
                new Point(1.0, 0.0),
                new Point(0.0, 1.0)
        );
        BowyerWatson bw = new BowyerWatson();
        List<Triangle> result = bw.triangulate(pts);
        assert result.size() == 1 : "Expected 1 triangle, got " + result.size();
        Triangle t = result.get(0);
        assert containsAll(t, pts) : "Triangle does not contain the original points";
    }

    /** Four points forming a convex square – expect two triangles. */
    private static void testSquareSubdivision() {
        List<Point> pts = List.of(
                new Point(0.0, 0.0),
                new Point(1.0, 0.0),
                new Point(1.0, 1.0),
                new Point(0.0, 1.0)
        );
        BowyerWatson bw = new BowyerWatson();
        List<Triangle> result = bw.triangulate(pts);
        assert result.size() == 2 : "Expected 2 triangles for a square, got " + result.size();

        // Verify that each original point appears in exactly two triangles (internal edge shared).
        for (Point p : pts) {
            int count = 0;
            for (Triangle t : result) {
                if (t.p1.equals(p) || t.p2.equals(p) || t.p3.equals(p)) {
                    count++;
                }
            }
            assert count == 2 : "Vertex " + p + " appears in " + count + " triangles, expected 2";
        }
    }

    /** Ensure collinear input throws an exception. */
    private static void testCollinearRejection() {
        List<Point> pts = List.of(
                new Point(0.0, 0.0),
                new Point(0.5, 0.0),
                new Point(1.0, 0.0)
        );
        BowyerWatson bw = new BowyerWatson();
        boolean threw = false;
        try {
            bw.triangulate(pts);
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        assert threw : "Collinear points should cause IllegalArgumentException";
    }

    /** Random point set – verify basic invariants (no duplicate triangles, all points used). */
    private static void testRandomPointsStability() {
        List<Point> pts = new ArrayList<>();
        java.util.Random rng = new java.util.Random(42);
        for (int i = 0; i < 30; i++) {
            // Points confined to the unit disk (hyperbolic Poincaré model)
            double r = Math.sqrt(rng.nextDouble()); // uniform in area
            double theta = rng.nextDouble() * 2 * Math.PI;
            double x = r * Math.cos(theta);
            double y = r * Math.sin(theta);
            pts.add(new Point(x, y));
        }

        BowyerWatson bw = new BowyerWatson();
        List<Triangle> tris = bw.triangulate(pts);

        // 1. No triangle should be degenerate (collinear vertices)
        for (Triangle t : tris) {
            assert !areCollinear(t.p1, t.p2, t.p3) : "Degenerate triangle found: " + t;
        }

        // 2. Every input point must belong to at least one triangle.
        for (Point p : pts) {
            boolean found = false;
            for (Triangle t : tris) {
                if (t.p1.equals(p) || t.p2.equals(p) || t.p3.equals(p)) {
                    found = true;
                    break;
                }
            }
            assert found : "Point " + p + " does not belong to any triangle";
        }

        // 3. No duplicate triangles (set size equals list size)
        java.util.Set<Triangle> set = new java.util.HashSet<>(tris);
        assert set.size() == tris.size() : "Duplicate triangles detected";
    }

    /** Helper to verify a triangle contains exactly the supplied points (order‑independent). */
    private static boolean containsAll(Triangle t, List<Point> pts) {
        return pts.stream().allMatch(p ->
                p.equals(t.p1) || p.equals(t.p2) || p.equals(t.p3));
    }

    /** Re‑use collinearity test from Triangle (package‑private). */
    private static boolean areCollinear(Point a, Point b, Point c) {
        double area = a.x * (b.y - c.y) +
                      b.x * (c.y - a.y) +
                      c.x * (a.y - b.y);
        return Math.abs(area) < 1e-12;
    }
}
