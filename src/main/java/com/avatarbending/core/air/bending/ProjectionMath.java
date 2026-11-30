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
}
