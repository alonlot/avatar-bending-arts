package com.avatarbending.client.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RockHandGeometryTest {

    @Test
    void fingersAreOpenInFlightAndCurledWhenClosed() {
        float open = RockHandGeometry.closeFraction(0f);
        float shut = RockHandGeometry.closeFraction(100f);
        assertEquals(0f, open);
        assertEquals(1f, shut);
        assertTrue(RockHandGeometry.proximalCurlDeg(open) < 10f, "open: fingers nearly straight");
        assertTrue(RockHandGeometry.proximalCurlDeg(shut) > 70f, "closed: a fist");
        assertTrue(RockHandGeometry.distalCurlDeg(shut) > RockHandGeometry.proximalCurlDeg(shut), "tips tuck in further");
        assertEquals(0f, RockHandGeometry.spreadDeg(shut));
        assertTrue(RockHandGeometry.spreadDeg(open) > 5f, "open fingers are fanned");
    }

    @Test
    void closingIsMonotonicOverTheGrabTicks() {
        float prev = -1f;
        for (float t = 0f; t <= RockHandGeometry.CLOSE_TICKS + 1; t += 0.5f) {
            float c = RockHandGeometry.closeFraction(t);
            assertTrue(c >= prev);
            prev = c;
        }
        assertEquals(0f, RockHandGeometry.closeFraction(-3f));
    }

    @Test
    void middleFingersAreLongest() {
        double[] l = RockHandGeometry.FINGER_LENGTH_D;
        assertEquals(4, l.length);
        assertTrue(l[1] > l[0] && l[1] > l[3] && l[2] > l[0]);
    }

    @Test
    void wristHandsFormOverSixTicksThenHoldUntilThePush() {
        assertEquals(0f, RockHandGeometry.formProgress(-1, -1, 9, 0f));
        assertEquals(0f, RockHandGeometry.formProgress(0, -1, 9, 0f));
        assertEquals(0.5f, RockHandGeometry.formProgress(3, -1, 9, 0f), 1e-5);
        assertEquals(1f, RockHandGeometry.formProgress(6, -1, 9, 0f));
        assertEquals(1f, RockHandGeometry.formProgress(50, -1, 9, 0f));
        assertEquals(1f, RockHandGeometry.formProgress(-1, 0, 9, 0f), "release clip start: hands are on");
        assertEquals(1f, RockHandGeometry.formProgress(-1, 9, 9, 0f));
        assertEquals(0f, RockHandGeometry.formProgress(-1, 10, 9, 0f), "gone after the push");
        assertEquals(6, RockHandGeometry.FORM_TICKS);
    }

    @Test
    void wristHandIsPalmFourFingersAndAThumbAndShrinksToNothing() {
        assertTrue(RockHandGeometry.wristHand(true, 0f).isEmpty());
        assertEquals(7, RockHandGeometry.wristHand(true, 1f).size());
        ArmBox full = RockHandGeometry.wristHand(true, 1f).get(1);
        ArmBox half = RockHandGeometry.wristHand(true, 0.5f).get(1);
        assertTrue(half.sx() < full.sx());
        ArmBox thumbL = RockHandGeometry.wristHand(false, 1f).get(6);
        assertTrue(thumbL.x() < 0f, "left hand mirrors to the left arm");
    }

    @Test
    void wristHandIsAtLeastOneAndAHalfArmWidths() {
        ArmBox palm = RockHandGeometry.wristHand(true, 1f).get(1);
        assertTrue(palm.sx() >= 1.5f * 4f, "arm is 4 px wide");
    }
}
