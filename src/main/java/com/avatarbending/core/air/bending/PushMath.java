package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;

/**
 * The vectors of moving air (Plan 4B). Pure; non-finite input gives {@link Vec#ZERO}.
 * Conventions: +Y up; "counter-clockwise" is seen from above, the Air Nomad spiral.
 */
public final class PushMath {
    private PushMath() {}

    public static Vec add(Vec a, Vec b) { return new Vec(a.x() + b.x(), a.y() + b.y(), a.z() + b.z()); }

    public static Vec normalize(Vec v) {
        if (!v.isFinite()) return Vec.ZERO;
        double l = v.length();
        return l < 1e-12 ? Vec.ZERO : v.scale(1.0 / l);
    }

    /** Horizontal push away from {@code centre} plus {@code lift}; directly above/below it blows straight up. */
    public static Vec radial(Vec centre, Vec target, double strength, double lift) {
        if (!centre.isFinite() || !target.isFinite() || !Double.isFinite(strength) || !Double.isFinite(lift)) return Vec.ZERO;
        double dx = target.x() - centre.x();
        double dz = target.z() - centre.z();
        double h = Math.hypot(dx, dz);
        if (h < 1e-6) return new Vec(0, lift + strength * 0.5, 0);
        return new Vec(dx / h * strength, lift, dz / h * strength);
    }

    /** Along {@code dir} (normalised) at {@code strength}, plus {@code lift} upward. */
    public static Vec along(Vec dir, double strength, double lift) {
        Vec n = normalize(dir);
        if (n.equals(Vec.ZERO) || !Double.isFinite(strength) || !Double.isFinite(lift)) return Vec.ZERO;
        return new Vec(n.x() * strength, n.y() * strength + lift, n.z() * strength);
    }

    /** 1 at the centre, 0 at and beyond {@code radius}; 0 for a non-positive radius. */
    public static double falloff(double distance, double radius) {
        if (!(radius > 0) || !Double.isFinite(distance)) return 0.0;
        return Math.max(0.0, Math.min(1.0, 1.0 - distance / radius));
    }

    /**
     * A shield's deflection: reflects only the component of {@code velocity} that approaches the
     * centre ({@code centreToProjectile} points from the centre to the projectile). Pushed aside,
     * not stopped (spec 3, Air Shield). A receding projectile is returned unchanged.
     */
    public static Vec deflect(Vec velocity, Vec centreToProjectile) {
        Vec n = normalize(centreToProjectile);
        if (!velocity.isFinite() || n.equals(Vec.ZERO)) return velocity;
        double approach = velocity.dot(n);
        if (approach >= 0) return velocity;
        return add(velocity, n.scale(-2.0 * approach));
    }

    /** {@code velocity}'s speed, aimed from {@code from} at {@code target}. */
    public static Vec redirect(Vec velocity, Vec from, Vec target) {
        Vec dir = normalize(target.minus(from));
        if (dir.equals(Vec.ZERO) || !velocity.isFinite()) return velocity;
        return dir.scale(velocity.length());
    }

    /**
     * A vortex: tangential (counter-clockwise from above) at {@code tangential}, plus a pull of
     * {@code pull} toward the ring at {@code ringRadius} (inward outside it, outward inside it), plus
     * {@code lift}.
     */
    public static Vec swirl(Vec centre, Vec point, double tangential, double ringRadius, double pull, double lift) {
        if (!centre.isFinite() || !point.isFinite()) return Vec.ZERO;
        double dx = point.x() - centre.x();
        double dz = point.z() - centre.z();
        double h = Math.hypot(dx, dz);
        if (h < 1e-6) return new Vec(0, lift, 0);
        double ux = dx / h, uz = dz / h;
        // Counter-clockwise seen from +Y: the tangent at (ux, uz) is (uz, -ux).
        double tx = uz * tangential, tz = -ux * tangential;
        double radial = (ringRadius - h) > 0 ? pull : -pull;
        return new Vec(tx + ux * radial, lift, tz + uz * radial);
    }
}
