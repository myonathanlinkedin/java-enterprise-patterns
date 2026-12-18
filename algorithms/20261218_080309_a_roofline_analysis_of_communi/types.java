package roofline;

public class HardwareSpecs {
    public final double peakFlops; // in GFLOPS
    public final double memoryBandwidth; // in GB/s

    public HardwareSpecs(double peakFlops, double memoryBandwidth) {
        if (peakFlops < 0 || memoryBandwidth < 0) {
            throw new IllegalArgumentException("Peak FLOPs and memory bandwidth must be non‑negative");
        }
        this.peakFlops = peakFlops;
        this.memoryBandwidth = memoryBandwidth;
    }
}

public class OperationMetrics {
    public final double flops; // in GFLOPs
    public final double bytes; // in GB

    public OperationMetrics(double flops, double bytes) {
        if (flops < 0 || bytes < 0) {
            throw new IllegalArgumentException("FLOPs and bytes must be non‑negative");
        }
        this.flops = flops;
        this.bytes = bytes;
    }
}

public enum Bound {
    COMPUTE,
    MEMORY
}

public class RooflineResult {
    public final double operationalIntensity; // FLOPs per byte
    public final double achievablePerformance; // GFLOPS
    public final Bound bound;

    public RooflineResult(double operationalIntensity, double achievablePerformance, Bound bound) {
        this.operationalIntensity = operationalIntensity;
        this.achievablePerformance = achievablePerformance;
        this.bound = bound;
    }
}
