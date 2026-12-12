package delaunay;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Core Bowyer‑Watson Delaunay triangulation engine.
 * Works for any set of points that lie inside the unit disk (Poincaré model) but
 * uses Euclidean circumcircles – sufficient for demonstration and unit testing.
 */
public final class BowyerWatson {

    /**
     * Computes the Delaunay triangulation of the supplied points.
     *
     * @param points input point set; must contain at least three non‑collinear points.
     * @return list of triangles forming the Delaunay triangulation.
     */
    public List<Triangle> triangulate(List<Point> points) {
        if (points == null) {
            throw new IllegalArgumentException("Point list cannot be null");
        }
        if (points.size() < 3) {
            throw new IllegalArgumentException("At least three points are required");
        }

        // 1. Create a super‑triangle that definitely contains all points.
        Triangle superTriangle = createSuperTriangle(points);
        List<Triangle> triangulation = new ArrayList<>();
        triangulation.add(superTriangle);

        // 2. Incrementally add each point to the triangulation.
        for (Point p : points) {
            List<Triangle> badTriangles = new ArrayList<>();
            for (Triangle t : triangulation) {
                if (t.circumcircleContains(p)) {
                    badTriangles.add(t);
                }
            }

            // 3. Find the polygonal hole boundary (edges that appear only once).
            Set<Edge> polygon = new HashSet<>();
            for (Triangle bad : badTriangles) {
                for (Edge e : bad.edges()) {
                    if (!polygon.add(e)) {
                        // Edge already present → it is interior; remove it.
                        polygon.remove(e);
                    }
                }
            }

            // 4. Remove bad triangles from the current triangulation.
            triangulation.removeAll(badTriangles);

            // 5. Re‑triangulate the hole with new triangles formed from point p.
            for (Edge edge : polygon) {
                Triangle newTri = new Triangle(edge.a, edge.b, p);
                triangulation.add(newTri);
            }
        }

        // 6. Discard any triangle that shares a vertex with the super‑triangle.
        Iterator<Triangle> it = triangulation.iterator();
        while (it.hasNext()) {
            Triangle t = it.next();
            if (sharesVertex(t, superTriangle)) {
                it.remove();
            }
        }

        return triangulation;
    }

    /** Constructs a large triangle that encloses all supplied points. */
    private Triangle createSuperTriangle(List<Point> points) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;

        for (Point p : points) {
            if (p.x < minX) minX = p.x;
            if (p.y < minY) minY = p.y;
            if (p.x > maxX) maxX = p.x;
            if (p.y > maxY) maxY = p.y;
        }

        double dx = maxX - minX;
        double dy = maxY - minY;
        double deltaMax = Math.max(dx, dy);
        double midX = (minX + maxX) / 2.0;
        double midY = (minY + maxY) / 2.0;

        // Vertices far enough to contain the convex hull.
        Point p1 = new Point(midX - 20 * deltaMax, midY - deltaMax);
        Point p2 = new Point(midX, midY + 20 * deltaMax);
        Point p3 = new Point(midX + 20 * deltaMax, midY - deltaMax);
        return new Triangle(p1, p2, p3);
    }

    /** Returns true if triangle a shares any vertex with triangle b. */
    private boolean sharesVertex(Triangle a, Triangle b) {
        return a.p1.equals(b.p1) || a.p1.equals(b.p2) || a.p1.equals(b.p3) ||
               a.p2.equals(b.p1) || a.p2.equals(b.p2) || a.p2.equals(b.p3) ||
               a.p3.equals(b.p1) || a.p3.equals(b.p2) || a.p3.equals(b.p3);
    }
}
