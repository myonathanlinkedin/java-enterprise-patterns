package roofline;

public class Main {
    public static void main(String[] args) {
        // Enable assertions when running: java -ea roofline.Main
        testTypicalComputeBound();
        testTypicalMemoryBound();
        testZeroBytes();
        testZeroFlops();
        testExtremeIntensity();
        demo();
        System.out.println("All roofline tests passed.");
    }

    private static void assertClose(double a, double b, double eps) {
        assert Math.abs(a - b) <= eps : "Expected " + b + " but got " + a;
    }

    private static void testTypicalComputeBound() {
        HardwareSpecs hw = new HardwareSpecs(1000.0, 100.0); // 1000 GFLOPS, 100 GB/s
        OperationMetrics op = new OperationMetrics(200.0, 2.0); // intensity = 100 FLOP/byte
        RooflineResult res = RooflineEngine.compute(hw, op);
        assert res.bound == Bound.COMPUTE : "Expected compute bound";
        assertClose(res.operationalIntensity, 100.0, 1e-12);
        assertClose(res.achievablePerformance, 1000.0, 1e-9);
    }

    private static void testTypicalMemoryBound() {
        HardwareSpecs hw = new HardwareSpecs(1000.0, 100.0);
        OperationMetrics op = new OperationMetrics(200.0, 50.0); // intensity = 4 FLOP/byte
        RooflineResult res = RooflineEngine.compute(hw, op);
        assert res.bound == Bound.MEMORY : "Expected memory bound";
        assertClose(res.operationalIntensity, 4.0, 1e-12);
        assertClose(res.achievablePerformance, 400.0, 1e-9); // 100 GB/s * 4 = 400 GFLOPS
    }

    private static void testZeroBytes() {
        HardwareSpecs hw = new HardwareSpecs(800.0, 80.0);
        OperationMetrics op = new OperationMetrics(123.45, 0.0);
        RooflineResult res = RooflineEngine.compute(hw, op);
        assert res.bound == Bound.COMPUTE : "Zero bytes should be compute bound";
        assert Double.isInfinite(res.operationalIntensity) : "Intensity must be infinite";
        assertClose(res.achievablePerformance, 800.0, 1e-9);
    }

    private static void testZeroFlops() {
        HardwareSpecs hw = new HardwareSpecs(500.0, 50.0);
        OperationMetrics op = new OperationMetrics(0.0, 10.0);
        RooflineResult res = RooflineEngine.compute(hw, op);
        assert res.bound == Bound.MEMORY : "Zero FLOPs should be memory bound (performance zero)";
        assertClose(res.operationalIntensity, 0.0, 1e-12);
        assertClose(res.achievablePerformance, 0.0, 1e-12);
    }

    private static void testExtremeIntensity() {
        HardwareSpecs hw = new HardwareSpecs(2000.0, 200.0);
        OperationMetrics op = new OperationMetrics(1_000_000.0, 0.1); // intensity = 10,000,000 FLOP/byte
        RooflineResult res = RooflineEngine.compute(hw, op);
        assert res.bound == Bound.COMPUTE : "Extreme intensity should be compute bound";
        assertClose(res.operationalIntensity, 10_000_000.0, 1e-3);
        assertClose(res.achievablePerformance, 2000.0, 1e-9);
    }

    private static void demo() {
        // Simple demonstration of roofline analysis for a hypothetical transformer layer
        HardwareSpecs hw = new HardwareSpecs(1500.0, 120.0);
        // Assume a layer does 2e5 GFLOPs and moves 500 GB of data per inference step
        OperationMetrics op = new OperationMetrics(200_000.0, 500.0);
        RooflineResult res = RooflineEngine.compute(hw, op);
        System.out.println("=== Roofline Demo ===");
        System.out.printf("Operational intensity: %.3f FLOP/byte%n", res.operationalIntensity);
        System.out.printf("Achievable performance: %.3f GFLOPS (%s bound)%n",
                res.achievablePerformance, res.bound);
    }
}
