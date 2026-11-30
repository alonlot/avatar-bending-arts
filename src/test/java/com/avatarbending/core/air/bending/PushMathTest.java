package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PushMathTest {
    private static final double E = 1e-9;

    @Test
    void radialPushesHorizontallyAwayWithLift() {
        Vec v = PushMath.radial(new Vec(0, 0, 0), new Vec(3, 5, 4), 1.0, 0.2);
        assertEquals(0.6, v.x(), E);
        assertEquals(0.2, v.y(), E);
        assertEquals(0.8, v.z(), E);
        Vec above = PushMath.radial(new Vec(0, 0, 0), new Vec(0, 2, 0), 1.0, 0.2);
        assertEquals(0.0, above.x(), E);
        assertTrue(above.y() > 0.2, "straight above the centre is blown upward");
    }

    @Test
    void falloffIsLinearAndClamped() {
        assertEquals(1.0, PushMath.falloff(0, 4), E);
        assertEquals(0.5, PushMath.falloff(2, 4), E);
        assertEquals(0.0, PushMath.falloff(9, 4), E);
        assertEquals(0.0, PushMath.falloff(1, 0), E);
    }

    @Test
    void deflectReflectsOnlyTheApproachingComponent() {
        // A projectile at +X of the shield centre flying toward it (-X) is turned back out (+X).
        Vec out = PushMath.deflect(new Vec(-1, 0, 0.5), new Vec(2, 0, 0));
        assertEquals(1.0, out.x(), E);
        assertEquals(0.5, out.z(), E, "the sideways component is kept: pushed aside, not stopped (spec 3)");
        // Already leaving: untouched.
        Vec leaving = new Vec(1, 0, 0);
        assertEquals(leaving, PushMath.deflect(leaving, new Vec(2, 0, 0)));
    }

    @Test
    void redirectKeepsSpeedAndAims() {
        Vec v = PushMath.redirect(new Vec(0, 0, 2), new Vec(0, 0, 0), new Vec(3, 0, 4));
        assertEquals(2.0, v.length(), 1e-9);
        assertEquals(1.2, v.x(), 1e-9);
        assertEquals(1.6, v.z(), 1e-9);
    }

    @Test
    void swirlIsCounterClockwiseFromAboveAndPullsToTheRing() {
        // At +X of the axis, counter-clockwise seen from above (+Y) is toward -Z.
        Vec s = PushMath.swirl(new Vec(0, 0, 0), new Vec(4, 0, 0), 0.5, 2.0, 0.1, 0.05);
        assertTrue(s.z() < 0, "tangential toward -Z at +X");
        assertTrue(s.x() < 0, "outside the ring: pulled inward");
        assertEquals(0.05, s.y(), E);
    }

    @Test
    void nonFiniteInputIsZero() {
        assertEquals(Vec.ZERO, PushMath.radial(new Vec(Double.NaN, 0, 0), new Vec(1, 0, 0), 1, 0));
        assertEquals(Vec.ZERO, PushMath.along(new Vec(0, 0, 0), 1, 0));
    }
}
