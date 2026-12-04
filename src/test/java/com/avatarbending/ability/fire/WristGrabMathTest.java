package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The wrist grab (Iroh vs Azula, part4_2 8:17-8:21): within about 3 blocks, a bolt aimed at the stance user goes up. */
class WristGrabMathTest {

    @Test
    void aBoltAimedAtTheStanceUserCountsAndOneAimedAwayDoesNot() {
        double[] from = {0, 1.6, 0};
        double[] user = {0, 1.2, 2};
        assertTrue(WristGrabMath.aimedAt(new double[] {0, 0, 1}, from, user));
        assertTrue(WristGrabMath.aimedAt(new double[] {0.3, 0, 1}, from, user));
        assertFalse(WristGrabMath.aimedAt(new double[] {1, 0, 0}, from, user));
        assertFalse(WristGrabMath.aimedAt(new double[] {0, 0, -1}, from, user));
    }

    @Test
    void raiseTurnsTheBoltSixtyDegreesUpKeepingItsHeading() {
        double[] up = WristGrabMath.raise(new double[] {0, 0, 1}, WristGrabMath.DEFLECT_DEGREES);
        assertEquals(Math.sin(Math.toRadians(60)), up[1], 1e-9);
        assertEquals(0.0, up[0], 1e-9);
        assertEquals(Math.cos(Math.toRadians(60)), up[2], 1e-9);
        double[] diag = WristGrabMath.raise(new double[] {1, 0, 1}, 60);
        assertEquals(diag[0], diag[2], 1e-9, "still heading along the same horizontal bearing");
        assertEquals(1.0, Math.sqrt(diag[0] * diag[0] + diag[1] * diag[1] + diag[2] * diag[2]), 1e-9);
    }

    @Test
    void raiseClampsToStraightUpAndHandlesDegenerateInput() {
        double[] steep = WristGrabMath.raise(new double[] {0, 1, 0.2}, 60);
        assertTrue(steep[1] > 0.99);
        assertArrayEquals(new double[] {0, 1, 0}, WristGrabMath.raise(new double[] {0, -1, 0}, 60), 1e-12);
        assertArrayEquals(new double[] {0, 1, 0}, WristGrabMath.raise(new double[] {0, 0, 0}, 60), 1e-12);
    }

    @Test
    void theRaisedBoltClearsAPlayerStandingAtPointBlankRange() {
        double[] up = WristGrabMath.raise(new double[] {0, 0, 1}, WristGrabMath.DEFLECT_DEGREES);
        double clearance = 1.62 + up[1] / up[2] * 1.0 - (1.8 + 0.6); // eye height + rise over 1 block - head top - hit radius
        assertTrue(clearance > 0, "bolt passes above the stance user's head at 1 block: " + clearance);
    }
}
