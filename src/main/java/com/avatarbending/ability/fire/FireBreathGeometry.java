package com.avatarbending.ability.fire;

import com.avatarbending.primitive.TargetingMath;

/**
 * The shape of Fire Breathing's flame (Fire spec ability 11) as pure geometry (no Minecraft
 * types, JUnit-tested): a cone that starts {@link FireBreathCurve#MOUTH_RADIUS} wide at the mouth
 * and opens linearly to its far-end radius, tested against a creature's bounding box.
 *
 * <p>The cone is tested as a CHAIN OF SPHERES centred on the axis every {@link #SAMPLE_SPACING}
 * blocks, each with the cone's radius at that distance ({@link #radiusAt}); a box touches the cone
 * if it touches any sphere ({@link TargetingMath#boxInSphere}: distance to the box, not to the
 * creature's centre, so a big mob whose flank is in the flame is hit), and the cone is FLAT-ENDED:
 * a box wholly beyond the flame's reach or wholly behind the mouth is out whatever a sphere's rounded
 * edge would reach (a slab test along the axis, so a charged 2.5 block cone does not hit a creature
 * 2 blocks past its end). The spacing is below the
 * smallest sphere's diameter, so the chain has no gaps; it slightly over-covers the cone's outer
 * surface between spheres by well under a tenth of a block. A creature counted by the chain still
 * has to be SEEN by the caster (cover is checked by the construct, not here).
 */
public final class FireBreathGeometry {

    /** Distance between the sphere centres of the chain (below 2 * MOUTH_RADIUS so it has no gaps). */
    public static final double SAMPLE_SPACING = 0.4;

    private FireBreathGeometry() {}

    /** Radius of the cone {@code d} blocks from its apex: linear from {@code startRadius} to {@code endRadius} at {@code length}. */
    public static double radiusAt(double d, double length, double startRadius, double endRadius) {
        if (!(length > 0.0)) return startRadius;
        double f = Math.max(0.0, Math.min(1.0, d / length));
        return startRadius + (endRadius - startRadius) * f;
    }

    /**
     * Half-angle in degrees of the cone that opens from {@code startRadius} to {@code endRadius}
     * over {@code length} (for the particle emitter's spread). 0 for a non-positive length.
     */
    public static double halfAngleDegrees(double length, double startRadius, double endRadius) {
        if (!(length > 0.0)) return 0.0;
        return Math.toDegrees(Math.atan2(Math.max(0.0, endRadius - startRadius), length));
    }

    /**
     * The mouth: {@code eye} moved {@link FireBreathCurve#MOUTH_AHEAD} along {@code look} and
     * {@link FireBreathCurve#MOUTH_BELOW} down. {@code look} need not be normalised (it is
     * normalised here; a zero look leaves only the downward offset).
     */
    public static double[] mouth(double[] eye, double[] look) {
        double len = Math.sqrt(look[0] * look[0] + look[1] * look[1] + look[2] * look[2]);
        double s = len > 0.0 ? FireBreathCurve.MOUTH_AHEAD / len : 0.0;
        return new double[] {eye[0] + look[0] * s, eye[1] + look[1] * s - FireBreathCurve.MOUTH_BELOW, eye[2] + look[2] * s};
    }

    /**
     * Whether the box {@code (min, max)} touches the cone with apex {@code apex}, opening along
     * {@code dir} (any non-zero length) out to {@code reach} blocks (the part of {@code length} the
     * flame has actually reached), whose radius grows from {@code startRadius} to {@code endRadius}
     * over the full {@code length}. Non-finite input, a zero axis or a non-positive reach match
     * nothing.
     */
    public static boolean touchesCone(double[] apex, double[] dir, double reach, double length,
                                      double startRadius, double endRadius,
                                      double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (!(reach > 0.0) || !(length > 0.0) || !Double.isFinite(reach) || !Double.isFinite(length)) return false;
        double len = Math.sqrt(dir[0] * dir[0] + dir[1] * dir[1] + dir[2] * dir[2]);
        if (!(len > 0.0) || !Double.isFinite(len)) return false;
        double ux = dir[0] / len, uy = dir[1] / len, uz = dir[2] / len;
        double r = Math.min(reach, length);
        // Slab test: a flat-ended cone. A box entirely behind the apex plane, or entirely beyond the
        // flame's reach, is out even if a sphere's rounded edge would poke into it.
        double lo = 0.0, hi = 0.0;
        double[] min = {minX, minY, minZ}, max = {maxX, maxY, maxZ}, u = {ux, uy, uz};
        for (int i = 0; i < 3; i++) {
            double a = u[i] * (min[i] - apex[i]), b = u[i] * (max[i] - apex[i]);
            lo += Math.min(a, b);
            hi += Math.max(a, b);
        }
        if (!(hi >= 0.0) || !(lo <= r)) return false; // also false for NaN
        for (double d = 0.0; ; d += SAMPLE_SPACING) {
            double at = Math.min(d, r);
            TargetingMath.Vec centre = new TargetingMath.Vec(apex[0] + ux * at, apex[1] + uy * at, apex[2] + uz * at);
            if (TargetingMath.boxInSphere(centre, radiusAt(at, length, startRadius, endRadius),
                    minX, minY, minZ, maxX, maxY, maxZ)) {
                return true;
            }
            if (at >= r) return false;
        }
    }
}
