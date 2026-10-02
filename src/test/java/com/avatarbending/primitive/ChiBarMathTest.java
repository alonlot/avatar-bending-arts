package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChiBarMathTest {
    @Test
    void fractionIsClampedAndSafe() {
        assertEquals(0.5f, ChiBarMath.fraction(50f, 100f), 1e-6f);
        assertEquals(1f, ChiBarMath.fraction(150f, 100f), 1e-6f);
        assertEquals(0f, ChiBarMath.fraction(-5f, 100f), 1e-6f);
        assertEquals(0f, ChiBarMath.fraction(5f, 0f), 1e-6f);
        assertEquals(0f, ChiBarMath.fraction(Float.NaN, 100f), 1e-6f);
        assertEquals(0f, ChiBarMath.fraction(5f, Float.POSITIVE_INFINITY), 1e-6f);
    }

    @Test
    void easingMovesTowardTheTargetAndSettlesExactly() {
        float v = 0f;
        float previous = v;
        for (int i = 0; i < 60; i++) {
            v = ChiBarMath.approach(v, 1f);
            assertTrue(v >= previous && v <= 1f);
            previous = v;
        }
        assertEquals(1f, v, 0f);
        float down = 1f;
        for (int i = 0; i < 60; i++) down = ChiBarMath.approach(down, 0.2f);
        assertEquals(0.2f, down, 0f);
        assertEquals(0.5f, ChiBarMath.approach(Float.NaN, 0.5f), 0f);
    }

    @Test
    void oneStepClosesAboutAThirdOfTheGap() {
        assertEquals(0.35f, ChiBarMath.approach(0f, 1f), 1e-6f);
    }

    @Test
    void labelIsWholeChiRoundedDown() {
        assertEquals("73", ChiBarMath.label(73.9f));
        assertEquals("100", ChiBarMath.label(100f));
        assertEquals("0", ChiBarMath.label(-2f));
        assertEquals("0", ChiBarMath.label(Float.NaN));
        assertEquals("74", ChiBarMath.label(73.9999f)); // float noise from regen must not show 73
    }
}
