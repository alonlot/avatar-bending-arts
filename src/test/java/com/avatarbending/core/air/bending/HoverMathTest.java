package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HoverMathTest {
    @Test
    void risesTowardTheTargetAndSettles() {
        assertEquals(HoverMath.MAX_RISE, HoverMath.verticalSpeed(60, 70), 1e-9, "far below: full climb");
        assertEquals(0.0, HoverMath.verticalSpeed(70, 70), 1e-9, "at height: hover");
        assertTrue(HoverMath.verticalSpeed(70.5, 70) < 0, "above: sink back");
        assertEquals(-HoverMath.MAX_SINK, HoverMath.verticalSpeed(90, 70), 1e-9);
        assertEquals(0.0, HoverMath.verticalSpeed(Double.NaN, 70), 1e-9);
    }
}
