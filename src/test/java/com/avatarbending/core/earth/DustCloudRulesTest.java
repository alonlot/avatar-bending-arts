package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DustCloudRulesTest {

    @Test
    void theCloudBlindsEveryoneButItsMakerSeismicSenseAndGoggles() {
        assertTrue(DustCloudRules.blinds(false, false, false), "an ordinary viewer is blinded");
        assertFalse(DustCloudRules.blinds(true, false, false), "never its maker");
        assertFalse(DustCloudRules.blinds(false, true, false), "seismic sense sees through dust");
        assertFalse(DustCloudRules.blinds(false, false, true), "Si Wong goggles keep the sand out");
    }

    @Test
    void theCloudIsAStandingCylinder() {
        double r = 4.5;
        assertTrue(DustCloudRules.inside(0, 0, 0, r));
        assertTrue(DustCloudRules.inside(3, 1.5, 3, r), "4.24 out at chest height");
        assertFalse(DustCloudRules.inside(3.5, 1.5, 3.5, r), "4.95 out is outside");
        assertTrue(DustCloudRules.inside(0, DustCloudRules.CLOUD_HEIGHT, 0, r));
        assertFalse(DustCloudRules.inside(0, DustCloudRules.CLOUD_HEIGHT + 0.1, 0, r), "above the top");
        assertFalse(DustCloudRules.inside(0, -1.5, 0, r), "below the ground");
        assertFalse(DustCloudRules.inside(Double.NaN, 0, 0, r));
    }

    @Test
    void theCloudBillowsOutThenHolds() {
        double full = 4.5;
        double first = DustCloudRules.grownRadius(full, 0);
        assertTrue(first > 0 && first < full * 0.3, "starts small: " + first);
        assertTrue(DustCloudRules.grownRadius(full, 10) > first);
        assertEquals(full, DustCloudRules.grownRadius(full, DustCloudRules.CLOUD_GROW_TICKS), 1e-9);
        assertEquals(full, DustCloudRules.grownRadius(full, 500), 1e-9);
    }

    @Test
    void jingMakesABiggerCloudAndAHarderStormWithinCaps() {
        assertEquals(DustCloudRules.CLOUD_RADIUS, DustCloudRules.cloudRadius(1f), 1e-9);
        assertEquals(DustCloudRules.CLOUD_RADIUS, DustCloudRules.cloudRadius(0.2f), 1e-9, "never smaller");
        assertTrue(DustCloudRules.cloudRadius(1.5f) > DustCloudRules.CLOUD_RADIUS);
        assertEquals(DustCloudRules.MAX_CLOUD_RADIUS, DustCloudRules.cloudRadius(3f), 1e-9);
        assertEquals(DustCloudRules.CLOUD_RADIUS, DustCloudRules.cloudRadius(Float.NaN), 1e-9);
        assertEquals(DustCloudRules.STORM_DAMAGE, DustCloudRules.stormDamage(1f), 1e-6);
        assertTrue(DustCloudRules.stormDamage(2f) > DustCloudRules.STORM_DAMAGE);
    }

    @Test
    void dustSteppingStridesAtAnUnhurriedCadenceOnAlternateFeet() {
        assertFalse(DustCloudRules.strideDue(0.5, 20), "not before a stride is walked");
        assertFalse(DustCloudRules.strideDue(2.0, 3), "not faster than the cadence");
        assertTrue(DustCloudRules.strideDue(DustCloudRules.STRIDE, DustCloudRules.MIN_STRIDE_TICKS));
        assertEquals(1, DustCloudRules.footSide(0));
        assertEquals(-1, DustCloudRules.footSide(1));
        assertEquals(1, DustCloudRules.footSide(2));
    }

    @Test
    void theClimbIsFourStridesThenDone() {
        assertEquals(0, DustCloudRules.climbStride(0));
        assertEquals(0, DustCloudRules.climbStride(DustCloudRules.CLIMB_STRIDE_TICKS - 1));
        assertEquals(1, DustCloudRules.climbStride(DustCloudRules.CLIMB_STRIDE_TICKS));
        assertEquals(DustCloudRules.CLIMB_STRIDES - 1, DustCloudRules.climbStride(DustCloudRules.CLIMB_TICKS - 1));
        assertEquals(-1, DustCloudRules.climbStride(DustCloudRules.CLIMB_TICKS));
        assertEquals(-1, DustCloudRules.climbStride(-1));
        assertEquals(2.4, DustCloudRules.CLIMB_STRIDES * DustCloudRules.CLIMB_RISE, 1e-9, "the climb rises 2.4 blocks");
    }

    @Test
    void sandMakesTheBigStorm() {
        assertEquals(DustCloudRules.STORM_RADIUS, DustCloudRules.stormRadius(false), 1e-9);
        assertEquals(5.5, DustCloudRules.stormRadius(true), 1e-9);
    }
}
