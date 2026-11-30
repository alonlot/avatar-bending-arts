package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JingMeterTest {
    private static final float EPS = 1e-6f;

    private static JingMeter filled() {
        JingMeter m = new JingMeter();
        for (int i = 0; i < JingMeter.TICKS_TO_FULL; i++) m.tick(true, false);
        return m;
    }

    @Test
    void fillsAfterExactlyOneHundredStillTicks() {
        JingMeter m = new JingMeter();
        for (int i = 0; i < JingMeter.TICKS_TO_FULL - 1; i++) m.tick(true, false);
        assertFalse(m.full());
        m.tick(true, false);
        assertTrue(m.full());
        assertEquals(1f, m.value(), EPS);
    }

    @Test
    void fullTicksCountsTheHoldAndMovingResetsIt() {
        JingMeter m = filled();
        assertEquals(1, m.fullTicks());
        for (int i = 0; i < 40; i++) m.tick(true, false);
        assertEquals(41, m.fullTicks());
        m.tick(false, false);
        assertEquals(0, m.fullTicks());
        assertFalse(m.full());
    }

    @Test
    void movingDrainsTwiceAsFastAsStillnessFills() {
        JingMeter m = filled();
        m.tick(false, false);
        assertEquals(1f - 2f / JingMeter.TICKS_TO_FULL, m.value(), EPS);
        for (int i = 0; i < 100; i++) m.tick(false, false);
        assertEquals(0f, m.value(), EPS);
    }

    @Test
    void fleeingEmptiesTheMeterAndDoublesCost() {
        JingMeter m = filled();
        m.tick(false, true);
        assertEquals(0f, m.value(), EPS);
        assertTrue(m.fleeing());
        assertEquals(2.0f, m.costMultiplier(), EPS);
        m.tick(false, false);
        assertFalse(m.fleeing());
        assertEquals(1.0f, m.costMultiplier(), EPS);
    }

    @Test
    void interruptEmptiesTheMeter() {
        JingMeter m = filled();
        m.interrupt();
        assertEquals(0f, m.value(), EPS);
        assertEquals(0, m.fullTicks());
    }

    @Test
    void releaseAtFullPaysTheBonusOnceAndResets() {
        JingMeter m = filled();
        assertEquals(JingMeter.FULL_RELEASE_MULTIPLIER, m.releaseMultiplier(), EPS);
        assertEquals(0f, m.value(), EPS);
        assertEquals(1f, m.releaseMultiplier(), EPS);
    }

    @Test
    void releaseBelowFullGivesNoBonusAndKeepsProgress() {
        JingMeter m = new JingMeter();
        for (int i = 0; i < 50; i++) m.tick(true, false);
        assertEquals(1f, m.releaseMultiplier(), EPS);
        assertEquals(0.5f, m.value(), EPS);
    }

    @Test
    void fleeingMeansMovingDirectlyAwayFromTheThreat() {
        assertTrue(JingMeter.isFleeing(0, 0.25, 0, 3));                 // straight away
        double c30 = Math.cos(Math.toRadians(30)), s30 = Math.sin(Math.toRadians(30));
        assertTrue(JingMeter.isFleeing(0.25 * s30, 0.25 * c30, 0, 3));  // 30 degrees off
        double c60 = Math.cos(Math.toRadians(60)), s60 = Math.sin(Math.toRadians(60));
        assertFalse(JingMeter.isFleeing(0.25 * s60, 0.25 * c60, 0, 3)); // 60 degrees off
        assertFalse(JingMeter.isFleeing(0.25, 0, 0, 3));                // sideways
        assertFalse(JingMeter.isFleeing(0, -0.25, 0, 3));               // charging in
    }

    @Test
    void exactlyFortyFiveDegreesIsFleeing() {
        // the boundary is inclusive ("within 45 degrees"); 1/sqrt(2) rounds one ulp under cos(45deg)
        assertTrue(JingMeter.isFleeing(1, 0, 1, 1));
        assertTrue(JingMeter.isFleeing(-1, 0, -1, 1));
        assertFalse(JingMeter.isFleeing(1, 0, 1, 1.1)); // just past 45 degrees stays not fleeing
    }

    @Test
    void slowBackingAwayAndDegenerateInputsAreNotFleeing() {
        assertFalse(JingMeter.isFleeing(0, 0.05, 0, 3));
        assertFalse(JingMeter.isFleeing(0, 0.25, 0, 0));
    }

    @Test
    void stillMeansGroundedAndBarelyMoving() {
        assertTrue(JingMeter.isStill(0.001, 0, 0.001, true));
        assertFalse(JingMeter.isStill(0, 0, 0, false));
        assertFalse(JingMeter.isStill(0.05, 0, 0, true));
        assertFalse(JingMeter.isStill(0, 0.2, 0, true));
    }
}
