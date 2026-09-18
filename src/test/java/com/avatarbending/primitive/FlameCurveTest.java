package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FlameCurveTest {

    @Test
    void scaleGrowsThenShrinks() {
        float early = FlameCurve.scaleAt(0.1f);
        float mid = FlameCurve.scaleAt(0.4f);
        float late = FlameCurve.scaleAt(0.95f);
        assertTrue(mid > early, "a flame particle grows out of the emitter");
        assertTrue(mid > late, "and shrinks as it dies");
    }

    @Test
    void turbulenceIsStrongestInTheMiddleOfLife() {
        float start = FlameCurve.turbulenceAt(0f);
        float mid = FlameCurve.turbulenceAt(0.5f);
        assertTrue(mid >= start, "turbulence should not be weaker mid-life than at spawn");
    }

    @Test
    void inputsOutsideZeroOneAreClamped() {
        assertEquals(FlameCurve.scaleAt(0f), FlameCurve.scaleAt(-1f), 1e-4f);
        assertEquals(FlameCurve.scaleAt(1f), FlameCurve.scaleAt(2f), 1e-4f);
    }

    @Test
    void scaleIsNeverNegative() {
        for (float t = 0f; t <= 1f; t += 0.05f) {
            assertTrue(FlameCurve.scaleAt(t) >= 0f);
        }
    }
}
