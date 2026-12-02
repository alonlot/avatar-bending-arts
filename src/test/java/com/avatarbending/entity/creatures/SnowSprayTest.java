package com.avatarbending.entity.creatures;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The polar bear dog's snow spray rules: only on snow or ice, only when running, more when sprinting. */
class SnowSprayTest {
    @Test
    void nothingOffSnowOrWhenStanding() {
        assertEquals(0, SnowSpray.puffsPerPaw(false, 0.5));
        assertEquals(0, SnowSpray.puffsPerPaw(true, 0.0));
        assertEquals(0, SnowSpray.puffsPerPaw(true, SnowSpray.MIN_SPEED - 0.01));
    }

    @Test
    void aRunOnSnowThrowsOnePuffAndASprintTwo() {
        assertEquals(1, SnowSpray.puffsPerPaw(true, SnowSpray.MIN_SPEED));
        assertEquals(1, SnowSpray.puffsPerPaw(true, SnowSpray.FAST_SPEED - 0.01));
        assertEquals(2, SnowSpray.puffsPerPaw(true, SnowSpray.FAST_SPEED));
    }

    @Test
    void fourPawsTwoFrontTwoBackOnBothSides() {
        assertEquals(4, SnowSpray.PAWS.length);
        double front = 0, right = 0;
        for (double[] p : SnowSpray.PAWS) { right += p[0]; front += p[1]; }
        assertEquals(0.0, right, 1e-9);
        assertEquals(0.0, front, 1e-9);
    }
}
