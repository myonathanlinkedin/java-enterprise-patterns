import java.util.*;

public class Main {
    private static final double EPS = 1e-12;

    private static void assertClose(double a, double b, double eps, String msg) {
        if (Math.abs(a - b) > eps) {
            throw new AssertionError(msg + ": " + a + " vs " + b);
        }
    }

    private static void testRoundTrip(Healpix hp, double theta, double phi) {
        int pix = hp.ang2pix(theta, phi);
        double[] ang = hp.pix2ang(pix);
        assertClose(theta, ang[0], 1e-10, "Theta mismatch");
        // phi is periodic; bring both to [0,2π)
        double phi1 = ((phi % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
        double phi2 = ((ang[1] % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
        double dphi = Math.abs(phi1 - phi2);
        if (dphi > Math.PI) dphi = 2 * Math.PI - dphi;
        if (dphi > 1e-10) {
            throw new AssertionError("Phi mismatch: " + phi1 + " vs " + phi2);
        }
    }

    private static void runTests() {
        int[] nsides = {1, 2, 4, 8, 16};
        Random rng = new Random(0xDEADBEEF);
        for (int nside : nsides) {
            Healpix hp = new Healpix(nside);
            // deterministic edge cases
            testRoundTrip(hp, 0.0, 0.0);                     // north pole
            testRoundTrip(hp, Math.PI, 0.0);                 // south pole
            testRoundTrip(hp, Math.PI / 2, 0.0);             // equator, phi=0
            testRoundTrip(hp, Math.PI / 2, Math.PI);        // equator, phi=π
            testRoundTrip(hp, Math.PI / 2, 2 * Math.PI - 1e-15); // near 2π

            // random points
            for (int i = 0; i < 1000; i++) {
                double theta = Math.acos(2 * rng.nextDouble() - 1); // uniform on sphere
                double phi = 2 * Math.PI * rng.nextDouble();
                testRoundTrip(hp, theta, phi);
            }

            // verify pixel count consistency
            int npix = hp.getNumPixels();
            Set<Integer> seen = new HashSet<>();
            for (int i = 0; i < npix; i++) {
                double[] ang = hp.pix2ang(i);
                int pixBack = hp.ang2pix(ang[0], ang[1]);
                if (pixBack != i) {
                    throw new AssertionError("Inconsistent mapping at pixel " + i);
                }
                if (!seen.add(pixBack)) {
                    throw new AssertionError("Duplicate pixel index detected");
                }
            }
        }
        System.out.println("All HEALPix tests passed.");
    }

    public static void main(String[] args) {
        runTests();
    }
}
