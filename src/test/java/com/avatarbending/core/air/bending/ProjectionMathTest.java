package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProjectionMathTest {
    @Test
    void theSpiritCannotDriftBeyondItsLeash() {
        Vec anchor = new Vec(0, 64, 0);
        Vec inside = new Vec(10, 64, 0);
        assertEquals(inside, ProjectionMath.leash(anchor, inside, 48));
        Vec far = ProjectionMath.leash(anchor, new Vec(100, 64, 0), 48);
        assertEquals(48.0, far.minus(anchor).length(), 1e-9);
        assertEquals(anchor, ProjectionMath.leash(anchor, new Vec(Double.NaN, 0, 0), 48));
    }
}
