import java.util.*;

public class MajorityIllusionEliminator {

    /**
     * Eliminates the majority illusion by deleting vertices.
     *
     * @param g               the input graph (will be mutated: vertices are marked deleted)
     * @param degreeThreshold vertices whose original degree >= threshold are considered "high‑degree"
     * @return the set of vertex ids that were deleted to eliminate the illusion
     */
    public static Set<Integer> eliminate(Graph g, int degreeThreshold) {
        Objects.requireNonNull(g, "Graph must not be null");
        if (degreeThreshold < 0) throw new IllegalArgumentException("Threshold cannot be negative");

        int n = g.vertexCount();
        // Pre‑compute the intrinsic property based on original degree.
        boolean[] highDegree = new boolean[n];
        for (int v = 0; v < n; v++) {
            highDegree[v] = g.neighbors(v).size() >= degreeThreshold;
        }

        Set<Integer> deleted = new HashSet<>();

        boolean progress;
        do {
            progress = false;
            for (int v = 0; v < n; v++) {
                if (g.isDeleted(v)) continue;

                int deg = g.currentDegree(v);
                if (deg == 0) continue; // No neighbors → cannot have a majority illusion.

                int highCount = 0;
                for (int nb : g.neighbors(v)) {
                    if (!g.isDeleted(nb) && highDegree[nb]) {
                        highCount++;
                    }
                }

                // Majority illusion condition: more than half of the *remaining* neighbors are high‑degree.
                if (highCount * 2 > deg) {
                    g.deleteVertex(v);
                    deleted.add(v);
                    progress = true;
                    // After deleting v we restart scanning because degrees changed.
                    break;
                }
            }
        } while (progress);

        return deleted;
    }
}
