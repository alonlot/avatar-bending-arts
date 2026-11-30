package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConeMathTest {
    @Test
    void onAxisWithinRangeIsInside() {
        assertTrue(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, 3, 5, 20));
        assertTrue(ConeMath.inCone(0, 0, 0, 0, 0, 7, 0, 0, 5, 5, 20), "the axis length does not matter; range is inclusive");
    }

    @Test
    void justInsideAndJustOutsideTheHalfAngle() {
        double in = Math.tan(Math.toRadians(19));
        double out = Math.tan(Math.toRadians(21));
        assertTrue(ConeMath.inCone(0, 0, 0, 0, 0, 1, in, 0, 1, 5, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, out, 0, 1, 5, 20));
    }

    @Test
    void behindTheApexBeyondRangeAndTheApexItselfAreOutside() {
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, -2, 5, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, 6, 5, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, 0, 5, 20), "the apex (the bender's head) is not in the cone");
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 0, 0, 0, 1, 5, 20), "a zero axis is no cone");
    }

    @Test
    void nonFiniteInputsAreOutside() {
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, Double.NaN, 0, 1, 5, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, 1, Double.POSITIVE_INFINITY, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, 1, 5, Double.NaN));
    }
}
