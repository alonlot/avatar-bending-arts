package com.avatarbending.primitive;

/**
 * Pure steering maths for homing constructs (Fire Stream's tracking missiles now; any later
 * element's seeking projectile). No Minecraft types, so it is JUnit-testable without a game; the
 * Minecraft-aware adapter is {@code entity.fire.FireProjectileConstruct}.
 *
 * <p>A homing projectile does not snap to its target: each tick its heading is turned toward the
 * target by at most a fixed angle ({@link #steer}), so it visibly curves, and it gives up the lock
 * ({@link #keepsLock}) once the target is too far off its nose (it has flown past), instead of
 * orbiting forever. Headings and offsets are plain {@code double[3]} arrays {x, y, z}.
 */
public final class HomingMath {

    private HomingMath() {}

    /**
     * The new heading after turning {@code heading} toward {@code toTarget} by at most
     * {@code maxTurnRadians} (along the great circle between them, so the speed is untouched).
     * The result is a UNIT vector. If the target is within the turn limit the result points
     * exactly at it; if it is further off, the heading rotates by exactly the limit. A degenerate
     * input leaves the heading alone (normalised): a zero or non-finite {@code toTarget}, or a
     * turn limit that is not positive. A target dead astern (180 degrees) still turns - sideways,
     * about an arbitrary but deterministic axis - rather than stalling.
     *
     * @param heading   current direction, any non-zero length (a zero or non-finite heading is
     *                  returned as {@code {0, 0, 0}}: there is nothing to steer)
     * @param toTarget  vector from the projectile to the target, any non-zero length
     */
    public static double[] steer(double[] heading, double[] toTarget, double maxTurnRadians) {
        double[] h = unit(heading);
        if (h == null) return new double[] {0, 0, 0};
        double[] t = unit(toTarget);
        if (t == null || !(maxTurnRadians > 0.0) || !Double.isFinite(maxTurnRadians)) return h;

        double cos = clamp(dot(h, t), -1.0, 1.0);
        double angle = Math.acos(cos);
        if (angle <= maxTurnRadians) return t;

        // The unit direction perpendicular to h, in the plane of h and t, on t's side.
        double[] perp = {t[0] - h[0] * cos, t[1] - h[1] * cos, t[2] - h[2] * cos};
        double[] u = unit(perp);
        if (u == null) {
            // t is (almost exactly) opposite h: any perpendicular will do; use h x up, or h x east
            // when h is vertical.
            u = unit(cross(h, new double[] {0, 1, 0}));
            if (u == null) u = unit(cross(h, new double[] {1, 0, 0}));
        }
        double c = Math.cos(maxTurnRadians);
        double s = Math.sin(maxTurnRadians);
        double[] turned = {h[0] * c + u[0] * s, h[1] * c + u[1] * s, h[2] * c + u[2] * s};
        double[] result = unit(turned);
        return result != null ? result : h;
    }

    /**
     * The angle in radians, in [0, PI], between two vectors; PI/2 if either is zero or non-finite
     * (no direction means no preference).
     */
    public static double angleBetween(double[] a, double[] b) {
        double[] ua = unit(a);
        double[] ub = unit(b);
        if (ua == null || ub == null) return Math.PI / 2.0;
        return Math.acos(clamp(dot(ua, ub), -1.0, 1.0));
    }

    /**
     * Whether a homing projectile keeps tracking a target that is {@code angleToTargetRadians}
     * off its heading: yes up to and including {@code maxLockRadians}, no beyond (or for NaN).
     * A missile that has overshot its target stops turning and flies on straight.
     */
    public static boolean keepsLock(double angleToTargetRadians, double maxLockRadians) {
        return angleToTargetRadians <= maxLockRadians;
    }

    private static double[] unit(double[] v) {
        if (v == null || v.length != 3) return null;
        for (double d : v) if (!Double.isFinite(d)) return null;
        double len = Math.sqrt(dot(v, v));
        if (len < 1e-9) return null;
        return new double[] {v[0] / len, v[1] / len, v[2] / len};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]};
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
