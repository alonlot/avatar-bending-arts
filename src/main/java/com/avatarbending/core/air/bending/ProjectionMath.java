package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;

/** The projected spirit stays within {@code max} blocks of the body (CONSTANT leash). Pure. */
public final class ProjectionMath {
    private ProjectionMath() {}

    public static Vec leash(Vec anchor, Vec desired, double max) {
        if (!anchor.isFinite()) return Vec.ZERO;
        if (!desired.isFinite() || !(max > 0)) return anchor;
        Vec off = desired.minus(anchor);
        double d = off.length();
        if (d <= max) return desired;
        return PushMath.add(anchor, off.scale(max / d));
    }

    /** CONSTANT: |look.y| above which the spirit follows the gaze up or down (about 17 degrees). */
    public static final double STEEP = 0.3;

    /**
     * The spirit's unit drift for a look: level unless the bender looks clearly up or down, so a
     * spirit sent ahead with a slightly lowered gaze does not sink into the floor.
     */
    public static Vec drift(Vec look) {
        if (look == null || !look.isFinite()) return Vec.ZERO;
        if (Math.abs(look.y()) > STEEP) {
            double n = look.length();
            return n < 1e-9 ? Vec.ZERO : look.scale(1.0 / n);
        }
        double h = Math.sqrt(look.x() * look.x() + look.z() * look.z());
        return h < 1e-9 ? Vec.ZERO : new Vec(look.x() / h, 0, look.z() / h);
    }
}
