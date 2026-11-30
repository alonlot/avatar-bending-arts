package com.avatarbending.primitive.vfx;

/**
 * Decal timing and placement, kept pure for tests. A decal fades in over a few ticks, holds, then
 * fades out over the last {@link #FADE_OUT_FRACTION} of its life; a scorch also glows like hot
 * embers for its first {@link #GLOW_TICKS} ticks. It is drawn {@link #LIFT} blocks off the face so
 * it never z-fights with the block.
 */
public final class DecalMath {

    public static final int FADE_IN_TICKS = 3;
    public static final float FADE_OUT_FRACTION = 0.35f;
    public static final int GLOW_TICKS = 50;
    public static final double LIFT = 0.004;

    private DecalMath() {}

    /** Opacity at {@code age} ticks (fractional allowed) of a {@code lifetime}-tick decal; 0 once dead. */
    public static float alpha(double age, int lifetime) {
        if (lifetime <= 0 || age >= lifetime || age < 0) return 0f;
        double in = Math.min(1.0, (age + 1) / FADE_IN_TICKS);
        double fadeStart = lifetime * (1.0 - FADE_OUT_FRACTION);
        double out = age <= fadeStart ? 1.0 : 1.0 - (age - fadeStart) / (lifetime - fadeStart);
        return (float) Math.max(0.0, Math.min(in, out));
    }

    /** Ember glow at {@code age}: 1 at birth, easing to 0 by {@link #GLOW_TICKS}. */
    public static float glow(double age) {
        if (age < 0 || age >= GLOW_TICKS) return 0f;
        double f = 1.0 - age / GLOW_TICKS;
        return (float) (f * f);
    }

    /** A piece of a decal clipped to one block face: cell coordinates in the face plane and the rectangle covered. */
    public record Tile(int cellA, int cellB, double a0, double b0, double a1, double b1) {}

    /**
     * Splits a decal centred at plane coordinates {@code (ca, cb)} that covers {@code half} blocks
     * each way (after rotation, use {@link #coverHalf}) into per-block rectangles, so a scorch
     * bigger than one block lies flat across neighbouring faces and is clipped at block edges
     * instead of hanging in the air. The renderer drops tiles whose block has no exposed face.
     */
    public static java.util.List<Tile> tiles(double ca, double cb, double half) {
        java.util.List<Tile> out = new java.util.ArrayList<>();
        if (!(half > 0)) return out;
        int a0 = (int) Math.floor(ca - half), a1 = (int) Math.floor(ca + half - 1e-9);
        int b0 = (int) Math.floor(cb - half), b1 = (int) Math.floor(cb + half - 1e-9);
        for (int i = a0; i <= a1; i++) {
            for (int j = b0; j <= b1; j++) {
                double ra0 = Math.max(i, ca - half), ra1 = Math.min(i + 1, ca + half);
                double rb0 = Math.max(j, cb - half), rb1 = Math.min(j + 1, cb + half);
                if (ra1 - ra0 > 1e-6 && rb1 - rb0 > 1e-6) out.add(new Tile(i, j, ra0, rb0, ra1, rb1));
            }
        }
        return out;
    }

    /** Half-extent of the axis-aligned square covering a square decal of {@code half} rotated by {@code angle}. */
    public static double coverHalf(double half, double angle) {
        return half * (Math.abs(Math.cos(angle)) + Math.abs(Math.sin(angle)));
    }

    /**
     * Texture coordinates of plane point {@code (pa, pb)} for a decal centred at {@code (ca, cb)}
     * of half-size {@code half} rotated by {@code angle}: the point is turned back by the angle and
     * mapped from [-half, half] to [0, 1]. Points outside the rotated square land outside [0, 1]
     * (the decal texture is clamped and has a transparent border).
     */
    public static void uv(double pa, double pb, double ca, double cb, double half, double angle, float[] out) {
        double x = (pa - ca) / half, y = (pb - cb) / half;
        double c = Math.cos(-angle), s = Math.sin(-angle);
        out[0] = (float) ((x * c - y * s) * 0.5 + 0.5);
        out[1] = (float) ((x * s + y * c) * 0.5 + 0.5);
    }

    /**
     * The four corners of a square decal of half-size {@code half} centred at {@code (px, py, pz)}
     * on a face with unit normal {@code (nx, ny, nz)}, rotated by {@code angle} radians about the
     * normal and lifted by {@link #LIFT}. Writes 12 doubles into {@code out}, wound
     * counter-clockwise when seen from the normal's side.
     */
    public static void corners(double px, double py, double pz, double nx, double ny, double nz,
                               double half, double angle, double[] out) {
        Basis f = Basis.around(nx, ny, nz).rotated(angle);
        double cx = px + f.wx * LIFT, cy = py + f.wy * LIFT, cz = pz + f.wz * LIFT;
        double[] p = new double[3];
        double[][] uv = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            f.point(cx, cy, cz, uv[i][0] * half, uv[i][1] * half, 0, p);
            out[i * 3] = p[0];
            out[i * 3 + 1] = p[1];
            out[i * 3 + 2] = p[2];
        }
    }
}
