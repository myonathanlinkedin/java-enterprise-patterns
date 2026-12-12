package delaunay;

import java.util.Objects;

/**
 * Immutable point in 2‑D space.
 */
public final class Point {
    public final double x;
    public final double y;

    public Point(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** Euclidean distance (used for debugging, not for hyperbolic metric). */
    public double distance(Point other) {
        double dx = x - other.x;
        double dy = y - other.y;
        return Math.hypot(dx, dy);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Point)) return false;
        Point p = (Point) o;
        return Double.compare(p.x, x) == 0 && Double.compare(p.y, y) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    @Override
    public String toString() {
        return String.format("Point(%.6f, %.6f)", x, y);
    }
}

/**
 * Undirected edge between two points.
 * Equality is independent of vertex order.
 */
public final class Edge {
    public final Point a;
    public final Point b;

    public Edge(Point a, Point b) {
        // canonical ordering to guarantee order‑independent equality
        if (a.hashCode() <= b.hashCode()) {
            this.a = a;
            this.b = b;
        } else {
            this.a = b;
            this.b = a;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Edge)) return false;
        Edge e = (Edge) o;
        return a.equals(e.a) && b.equals(e.b);
    }

    @Override
    public int hashCode() {
        return Objects.hash(a, b);
    }

    @Override
    public String toString() {
        return String.format("Edge[%s – %s]", a, b);
    }
}

/**
 * Immutable triangle defined by three non‑collinear points.
 * Provides circumcircle computation and containment test.
 */
public final class Triangle {
    public final Point p1;
    public final Point p2;
    public final Point p3;

    // circumcenter and squared radius are lazily computed once
    private final double circumX;
    private final double circumY;
    private final double circumR2;

    public Triangle(Point p1, Point p2, Point p3) {
        if (areCollinear(p1, p2, p3)) {
            throw new IllegalArgumentException("Points are collinear: cannot form a triangle");
        }
        this.p1 = p1;
        this.p2 = p2;
        this.p3 = p3;

        // Compute circumcenter using perpendicular bisector intersection
        double d = 2 * (p1.x * (p2.y - p3.y) +
                        p2.x * (p3.y - p1.y) +
                        p3.x * (p1.y - p2.y));
        double ux = ((p1.x * p1.x + p1.y * p1.y) * (p2.y - p3.y) +
                     (p2.x * p2.x + p2.y * p2.y) * (p3.y - p1.y) +
                     (p3.x * p3.x + p3.y * p3.y) * (p1.y - p2.y)) / d;
        double uy = ((p1.x * p1.x + p1.y * p1.y) * (p3.x - p2.x) +
                     (p2.x * p2.x + p2.y * p2.y) * (p1.x - p3.x) +
                     (p3.x * p3.x + p3.y * p3.y) * (p2.x - p1.x)) / d;
        this.circumX = ux;
        this.circumY = uy;
        this.circumR2 = (ux - p1.x) * (ux - p1.x) + (uy - p1.y) * (uy - p1.y);
    }

    /** Returns true if point p lies inside (or on) the circumcircle of this triangle. */
    public boolean circumcircleContains(Point p) {
        double dx = circumX - p.x;
        double dy = circumY - p.y;
        double dist2 = dx * dx + dy * dy;
        // epsilon guards against floating‑point round‑off
        return dist2 <= circumR2 + 1e-12;
    }

    /** Returns the three edges of the triangle. */
    public Edge[] edges() {
        return new Edge[] {
            new Edge(p1, p2),
            new Edge(p2, p3),
            new Edge(p3, p1)
        };
    }

    /** Helper to detect collinearity via area (cross product). */
    private static boolean areCollinear(Point a, Point b, Point c) {
        double area = a.x * (b.y - c.y) +
                      b.x * (c.y - a.y) +
                      c.x * (a.y - b.y);
        return Math.abs(area) < 1e-12;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Triangle)) return false;
        Triangle t = (Triangle) o;
        // Triangles are equal irrespective of vertex ordering
        return (p1.equals(t.p1) || p1.equals(t.p2) || p1.equals(t.p3)) &&
               (p2.equals(t.p1) || p2.equals(t.p2) || p2.equals(t.p3)) &&
               (p3.equals(t.p1) || p3.equals(t.p2) || p3.equals(t.p3));
    }

    @Override
    public int hashCode() {
        // Order‑independent hash: sum of point hashes
        return p1.hashCode() + p2.hashCode() + p3.hashCode();
    }

    @Override
    public String toString() {
        return String.format("Triangle[%s, %s, %s]", p1, p2, p3);
    }
}
