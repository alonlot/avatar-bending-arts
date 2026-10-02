package com.avatarbending.primitive;

/**
 * The pure geometry behind {@link Targeting}'s {@code cone}, {@code sphere} and {@code tether}
 * primitives (master spec 5.2). No Minecraft types - just doubles and a tiny vector record - so
 * every edge case is JUnit-testable without a game ({@code TargetingMathTest}).
 * {@code Targeting} is the thin Minecraft-aware wrapper that feeds entity positions in here.
 *
 * <p>Every method treats non-finite input (NaN / infinity) as "no match" / "no pull" rather
 * than propagating it into a velocity or a hit list.
 */
public final class TargetingMath {
    /**
     * Relative tolerance on the cone boundary comparison, so a point placed exactly on the
     * half-angle (e.g. (3,0,3) against a 45 degree cone on +Z) is included despite
     * floating-point rounding in {@code cos}.
     */
    private static final double BOUNDARY_EPSILON = 1e-9;

    private TargetingMath() {}

    /** A minimal immutable 3D vector, so this class needs no Minecraft {@code Vec3}. */
    public record Vec(double x, double y, double z) {
        public static final Vec ZERO = new Vec(0, 0, 0);

        public Vec minus(Vec o) { return new Vec(x - o.x, y - o.y, z - o.z); }
        public Vec scale(double s) { return new Vec(x * s, y * s, z * s); }
        public double dot(Vec o) { return x * o.x + y * o.y + z * o.z; }
        public double length() { return Math.sqrt(dot(this)); }
        public boolean isFinite() {
            return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
        }
    }

    /**
     * Whether {@code point} lies inside the solid cone with its tip at {@code apex}, opening
     * along {@code axis} (any non-zero length; only its direction matters), out to
     * {@code range} (distance from the apex, inclusive) with the given half-angle (inclusive,
     * clamped to [0, 180] degrees).
     *
     * <p>Edge cases, by definition: a point exactly at the apex is inside (an entity whose
     * centre coincides with the eye is touching it); a zero-length or non-finite axis matches
     * nothing (there is no direction to aim along); anything behind the apex plane is outside
     * for every half-angle below 90 degrees.
     */
    public static boolean inCone(Vec apex, Vec axis, Vec point, double range, double halfAngleDegrees) {
        if (!apex.isFinite() || !axis.isFinite() || !point.isFinite()
                || !Double.isFinite(range) || !Double.isFinite(halfAngleDegrees)) {
            return false;
        }
        double axisLen = axis.length();
        if (axisLen == 0.0) return false;

        Vec toPoint = point.minus(apex);
        double dist = toPoint.length();
        if (dist == 0.0) return true;
        if (dist > range) return false;

        double half = Math.toRadians(Math.max(0.0, Math.min(180.0, halfAngleDegrees)));
        double lengths = dist * axisLen;
        // cos(angle between) >= cos(half), rearranged to avoid a division; a small relative
        // tolerance keeps exact-boundary points inside.
        return toPoint.dot(axis) >= lengths * Math.cos(half) - lengths * BOUNDARY_EPSILON;
    }

    /** Squared distance from {@code p} to the closest point of the axis-aligned box; 0 inside. */
    public static double distanceSqToBox(Vec p, double minX, double minY, double minZ,
                                         double maxX, double maxY, double maxZ) {
        double dx = Math.max(0.0, Math.max(minX - p.x(), p.x() - maxX));
        double dy = Math.max(0.0, Math.max(minY - p.y(), p.y() - maxY));
        double dz = Math.max(0.0, Math.max(minZ - p.z(), p.z() - maxZ));
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Whether any part of the box lies within {@code radius} (inclusive) of {@code centre}.
     * {@link Targeting#sphere} uses this - distance to the bounding box, not to the entity's
     * centre - so a large mob whose flank is inside the ring is hit even though its centre is
     * not. A negative or non-finite radius matches nothing.
     */
    public static boolean boxInSphere(Vec centre, double radius, double minX, double minY, double minZ,
                                      double maxX, double maxY, double maxZ) {
        if (!Double.isFinite(radius) || radius < 0.0 || !centre.isFinite()) return false;
        return distanceSqToBox(centre, minX, minY, minZ, maxX, maxY, maxZ) <= radius * radius;
    }

    /**
     * The velocity to add to a tethered target to pull it toward the anchor (Fire Whip's
     * grab-and-pull). Defined as:
     * <ul>
     *   <li>distance {@code <= slack}: {@link Vec#ZERO} - the tether is slack, no pull (this is
     *       also what stops the pull from overshooting into the anchor);</li>
     *   <li>distance {@code > maxLength}: {@link Vec#ZERO} - the tether has snapped; callers
     *       treat this as a release;</li>
     *   <li>otherwise: along the unit vector target -> anchor, with magnitude ramping linearly
     *       from 0 just past {@code slack} to {@code strength} at {@code maxLength}, so the pull
     *       eases off as the target arrives instead of oscillating around the slack length.</li>
     * </ul>
     * {@code maxLength <= slack}, a non-finite input, or a non-positive strength also give
     * {@link Vec#ZERO}.
     */
    public static Vec tetherPull(Vec anchor, Vec target, double slack, double maxLength, double strength) {
        if (!anchor.isFinite() || !target.isFinite() || !Double.isFinite(slack)
                || !Double.isFinite(maxLength) || !Double.isFinite(strength)) {
            return Vec.ZERO;
        }
        double s = Math.max(0.0, slack);
        if (maxLength <= s || strength <= 0.0) return Vec.ZERO;

        Vec toAnchor = anchor.minus(target);
        double dist = toAnchor.length();
        if (dist <= s || dist > maxLength) return Vec.ZERO;

        double magnitude = strength * (dist - s) / (maxLength - s);
        return toAnchor.scale(magnitude / dist);
    }
}
