package com.avatarbending.primitive.vfx;

/**
 * An orthonormal frame built around one axis: {@code w} is the (normalised) axis, {@code u} and
 * {@code v} span the plane perpendicular to it, right-handed ({@code u x v = w}). {@code u} is
 * chosen stably: it lies in the horizontal plane whenever the axis is not vertical, so a wall or a
 * disc built on it does not roll as its axis turns. Pure, no Minecraft types.
 */
public final class Basis {

    public final double ux, uy, uz;
    public final double vx, vy, vz;
    public final double wx, wy, wz;

    private Basis(double ux, double uy, double uz, double vx, double vy, double vz,
                  double wx, double wy, double wz) {
        this.ux = ux; this.uy = uy; this.uz = uz;
        this.vx = vx; this.vy = vy; this.vz = vz;
        this.wx = wx; this.wy = wy; this.wz = wz;
    }

    /** A frame around {@code (x, y, z)}; a zero or non-finite axis falls back to +Y. */
    public static Basis around(double x, double y, double z) {
        double len = Math.sqrt(x * x + y * y + z * z);
        if (!(len > 1e-9) || !Double.isFinite(len)) {
            x = 0; y = 1; z = 0; len = 1;
        }
        double wx = x / len, wy = y / len, wz = z / len;
        // u = normalize(up x w) when w is not vertical, else +X.
        double ux, uy, uz;
        double hx = -wz, hz = wx; // (0,1,0) x w = (wz, 0, -wx); use the opposite sign for a right-handed frame below
        double hl = Math.sqrt(hx * hx + hz * hz);
        if (hl < 1e-6) {
            ux = 1; uy = 0; uz = 0;
        } else {
            ux = hx / hl; uy = 0; uz = hz / hl;
        }
        // v = w x u
        double vx = wy * uz - wz * uy;
        double vy = wz * ux - wx * uz;
        double vz = wx * uy - wy * ux;
        double vl = Math.sqrt(vx * vx + vy * vy + vz * vz);
        vx /= vl; vy /= vl; vz /= vl;
        // Re-derive u = v x w so the frame is exactly orthonormal and u x v = w.
        ux = vy * wz - vz * wy;
        uy = vz * wx - vx * wz;
        uz = vx * wy - vy * wx;
        return new Basis(ux, uy, uz, vx, vy, vz, wx, wy, wz);
    }

    /** The same frame turned by {@code angle} radians about its axis. */
    public Basis rotated(double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return new Basis(
                ux * c + vx * s, uy * c + vy * s, uz * c + vz * s,
                vx * c - ux * s, vy * c - uy * s, vz * c - uz * s,
                wx, wy, wz);
    }

    /** Writes {@code origin + a*u + b*v + c*w} into {@code out}. */
    public void point(double ox, double oy, double oz, double a, double b, double c, double[] out) {
        out[0] = ox + a * ux + b * vx + c * wx;
        out[1] = oy + a * uy + b * vy + c * wy;
        out[2] = oz + a * uz + b * vz + c * wz;
    }
}
