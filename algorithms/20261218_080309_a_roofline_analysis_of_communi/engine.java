package roofline;

public class RooflineEngine {

    /**
     * Computes the roofline performance for a given hardware configuration and operation.
     *
     * @param hw hardware specifications (peak FLOPs and memory bandwidth)
     * @param op operation metrics (total FLOPs and total bytes moved)
     * @return a {@link RooflineResult} containing intensity, achievable performance and the limiting bound
     */
    public static RooflineResult compute(HardwareSpecs hw, OperationMetrics op) {
        double intensity;
        if (op.bytes == 0) {
            // No data movement → infinite intensity, limited only by compute peak
            intensity = Double.POSITIVE_INFINITY;
        } else {
            intensity = op.flops / op.bytes;
        }

        double memoryBoundPerformance = hw.memoryBandwidth * intensity;
        double achievablePerformance = Math.min(hw.peakFlops, memoryBoundPerformance);
        Bound bound = (achievablePerformance >= hw.peakFlops - 1e-12) ? Bound.COMPUTE : Bound.MEMORY;

        // Edge case: zero FLOPs → zero performance regardless of bandwidth
        if (op.flops == 0) {
            achievablePerformance = 0.0;
            bound = Bound.MEMORY;
        }

        return new RooflineResult(intensity, achievablePerformance, bound);
    }
}
