import java.util.*;

public final class Healpix {
    private final int nside;
    private final int npix;
    private final int ncap;          // pixels in one polar cap
    private final int nequatorial;   // pixels in equatorial region

    public Healpix(int nside) {
        if (nside <= 0 || (nside & (nside - 1)) != 0) {
            throw new IllegalArgumentException("nside must be a positive power of two");
        }
        this.nside = nside;
        this.npix = 12 * nside * nside;
        this.ncap = 2 * nside * (nside - 1);          // pixels in ONE polar cap
        this.nequatorial = npix - 2 * ncap;          // pixels in the middle belt
    }

    /** Convert spherical angles (theta,phi) to a nested pixel index.
     *  theta ∈ [0,π] (colatitude, 0 at north pole)
     *  phi   ∈ [0,2π) (longitude)
     *  Returns an integer in [0, npix).
     */
    public int ang2pix(double theta, double phi) {
        double z = Math.cos(theta);
        double za = Math.abs(z);
        double phiMod = phi % (2 * Math.PI);
        if (phiMod < 0) phiMod += 2 * Math.PI;

        // ---------- north polar cap ----------
        if (z > 2.0 / 3.0) {
            int iring = (int) Math.floor(nside * Math.sqrt(3.0 * (1.0 - z)));
            int iphi = (int) Math.floor(phiMod / (2 * Math.PI) * (4 * iring));
            return 2 * iring * (iring - 1) + iphi;
        }

        // ---------- south polar cap ----------
        if (z < -2.0 / 3.0) {
            int iring = (int) Math.floor(nside * Math.sqrt(3.0 * (1.0 + z)));
            int iphi = (int) Math.floor(phiMod / (2 * Math.PI) * (4 * iring));
            int pix = npix - 2 * iring * (iring + 1) + iphi;
            return pix;
        }

        // ---------- equatorial region ----------
        // ring index (starting at nside)
        int iring = nside + (int) Math.floor(nside * (2.0 - 1.5 * z));
        int iphi = (int) Math.floor(phiMod / (2 * Math.PI) * (4 * nside));
        int kshift = (iring + nside) & 1;               // 0 for even, 1 for odd
        iphi = (iphi + kshift) % (4 * nside);
        int ip = (iring - nside) * (4 * nside) + iphi;
        return ncap + ip;
    }

    /** Convert a pixel index (nested ordering) to spherical angles (theta,phi).
     *  Returns a double[2] where [0]=theta, [1]=phi.
     */
    public double[] pix2ang(int pix) {
        if (pix < 0 || pix >= npix) {
            throw new IllegalArgumentException("pixel index out of range");
        }

        // ---------- north polar cap ----------
        if (pix < ncap) {
            // solve pix = 2*iring*(iring-1) + iphi
            int iring = (int) Math.floor((1 + Math.sqrt(1 + 2.0 * pix)) / 2.0);
            int iphi = pix - 2 * iring * (iring - 1);
            double z = 1.0 - (iring * iring) / (3.0 * nside * nside);
            double theta = Math.acos(z);
            double phi = (iphi + 0.5) * Math.PI / (2.0 * iring);
            return new double[]{theta, phi};
        }

        // ---------- south polar cap ----------
        if (pix >= npix - ncap) {
            int ip = npix - pix - 1;
            int iring = (int) Math.floor((1 + Math.sqrt(1 + 2.0 * ip)) / 2.0);
            int iphi = ip - 2 * iring * (iring - 1);
            double z = -1.0 + (iring * iring) / (3.0 * nside * nside);
            double theta = Math.acos(z);
            double phi = (iphi + 0.5) * Math.PI / (2.0 * iring);
            return new double[]{theta, phi};
        }

        // ---------- equatorial region ----------
        int ip = pix - ncap;
        int iring = nside + ip / (4 * nside);
        int iphi = ip % (4 * nside);
        int kshift = (iring + nside) & 1;
        iphi = (iphi + 4 * nside - kshift) % (4 * nside);
        double z = (2.0 / 3.0) - (iring - nside + 0.5) * (2.0 / (3.0 * nside));
        double theta = Math.acos(z);
        double phi = (iphi + 0.5) * Math.PI / (2.0 * nside);
        return new double[]{theta, phi};
    }

    /** Return total number of pixels for this instance. */
    public int getNumPixels() {
        return npix;
    }

    /** Return the nside parameter. */
    public int getNside() {
        return nside;
    }
}
