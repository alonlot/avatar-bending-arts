package com.avatarbending.ability.fire;

import com.avatarbending.primitive.SustainedEffects;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Blazing Ring's pure geometry and numbers (Fire spec ability 5). */
class BlazingRingMathTest {

    private static final double R = BlazingRingMath.SWEEP_RADIUS;
    private static final double BELOW = BlazingRingMath.SWEEP_BELOW;
    private static final double ABOVE = BlazingRingMath.SWEEP_ABOVE;

    /** A 0.6 wide, 1.8 tall box standing with its feet at (x, y, z); the caster is at the origin. */
    private static boolean sweeps(double x, double y, double z) {
        return BlazingRingMath.inSweep(0, 0, 0, R, BELOW, ABOVE,
                x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
    }

    // ---- inSweep (L) --------------------------------------------------------------------------

    @Test
    void aCreatureNextToTheCasterIsSwept() {
        assertTrue(sweeps(1.0, 0, 0));
        assertTrue(sweeps(0, 0, -2.0));
    }

    @Test
    void theSweepIsAFullCircleNotACone() {
        // Every compass direction at the same distance, including straight behind.
        assertTrue(sweeps(3.0, 0, 0));
        assertTrue(sweeps(-3.0, 0, 0));
        assertTrue(sweeps(0, 0, 3.0));
        assertTrue(sweeps(0, 0, -3.0));
    }

    @Test
    void aCreatureBeyondTheRadiusIsNotSwept() {
        assertFalse(sweeps(R + 0.5, 0, 0), "nearest face of the box is 0.2 beyond the radius");
        assertFalse(sweeps(0, 0, -(R + 0.5)));
    }

    @Test
    void reachIsMeasuredToTheNearestPointOfTheBoxNotItsCentre() {
        // Centre at 3.6 (beyond 3.5), but the box's near face is at 3.3: inside.
        assertTrue(sweeps(3.6, 0, 0));
        // Diagonal: the near CORNER decides, not either axis alone.
        double d = R / Math.sqrt(2.0);
        assertTrue(sweeps(d + 0.3 - 0.01, 0, d + 0.3 - 0.01), "near corner just inside the radius");
        assertFalse(sweeps(d + 0.3 + 0.2, 0, d + 0.3 + 0.2), "near corner outside the radius");
    }

    @Test
    void theEdgeOfTheRadiusCounts() {
        // Box face exactly at the radius.
        assertTrue(BlazingRingMath.inSweep(0, 0, 0, R, BELOW, ABOVE, R, 0, -0.3, R + 0.6, 1.8, 0.3));
    }

    @Test
    void theSweepIsALowBandNotASphere() {
        assertFalse(sweeps(1.0, ABOVE + 0.5, 0), "something floating well above the kick is missed");
        assertFalse(sweeps(1.0, -(BELOW + 2.0), 0), "something far below the feet is missed");
        assertTrue(sweeps(1.0, 0, 0));
        // Standing one block up a step (feet at +1): still inside the band.
        assertTrue(sweeps(1.0, 1.0, 0));
        // Standing in a one block pit (feet at -1, head at +0.8): its box overlaps the band.
        assertTrue(sweeps(1.0, -1.0, 0));
    }

    @Test
    void aPointInsideTheBoxIsZeroDistanceAwayAndTheFarCornerIsTheDiagonal() {
        assertEquals(0.0, BlazingRingMath.nearestHorizontalSq(0, 0, -1, -1, 1, 1), 0.0);
        assertEquals(2.0, BlazingRingMath.farthestHorizontalSq(0, 0, -1, -1, 1, 1), 1e-12);
    }

    // ---- touchesRing (R) ----------------------------------------------------------------------

    private static boolean touches(double x, double y, double z) {
        return BlazingRingMath.touchesRing(0, 0, 0, BlazingRingMath.RING_RADIUS,
                BlazingRingMath.RING_HALF_WIDTH, BlazingRingMath.RING_HALF_HEIGHT,
                x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
    }

    @Test
    void aCreatureOnTheLineOfTheCircleTouchesIt() {
        assertTrue(touches(BlazingRingMath.RING_RADIUS, 0, 0));
        assertTrue(touches(0, 0, -BlazingRingMath.RING_RADIUS));
        double d = BlazingRingMath.RING_RADIUS / Math.sqrt(2.0);
        assertTrue(touches(d, 0, d), "on the diagonal too");
    }

    @Test
    void aCreatureInTheMiddleOfTheCircleIsSafe() {
        assertFalse(touches(0, 0, 0), "the centre of the circle is safe");
        assertFalse(touches(0.8, 0, 0.5));
    }

    @Test
    void aCreatureWellOutsideTheCircleIsNotTouched() {
        assertFalse(touches(BlazingRingMath.RING_RADIUS + 1.5, 0, 0));
        assertFalse(touches(0, 0, 6.0));
    }

    @Test
    void aBigCreatureCoveringTheLineIsTouchedButOneWhollyInsideIsSafe() {
        // A 6 wide box centred on the circle's middle covers the whole ring horizontally, so it
        // touches the band although neither its centre nor its nearest point is on it.
        assertTrue(BlazingRingMath.touchesRing(0, 0, 0, BlazingRingMath.RING_RADIUS,
                BlazingRingMath.RING_HALF_WIDTH, BlazingRingMath.RING_HALF_HEIGHT,
                -3, 0, -3, 3, 2, 3));
        // ...but a box wholly inside the inner edge, at any height in the band, is safe.
        assertFalse(BlazingRingMath.touchesRing(0, 0, 0, BlazingRingMath.RING_RADIUS,
                BlazingRingMath.RING_HALF_WIDTH, BlazingRingMath.RING_HALF_HEIGHT,
                -1, 0, -1, 1, 2, 1));
    }

    @Test
    void theBandIsLimitedInHeight() {
        assertFalse(touches(BlazingRingMath.RING_RADIUS, BlazingRingMath.RING_HALF_HEIGHT + 0.5, 0),
                "above the band");
        assertFalse(touches(BlazingRingMath.RING_RADIUS, -(BlazingRingMath.RING_HALF_HEIGHT + 2.5), 0),
                "below the band (box top under it)");
        assertTrue(touches(BlazingRingMath.RING_RADIUS, -1.0, 0), "feet below, body through the band");
    }

    @Test
    void theBandHasAWidth() {
        double halfWidth = BlazingRingMath.RING_HALF_WIDTH;
        // A 0.6 wide box whose near face is just inside the outer edge of the band touches it.
        double x = BlazingRingMath.RING_RADIUS + halfWidth + 0.3 - 0.05;
        assertTrue(touches(x, 0, 0));
        assertFalse(touches(x + 0.2, 0, 0));
    }

    // ---- knockback ----------------------------------------------------------------------------

    @Test
    void knockbackPointsDirectlyAwayFromTheCentre() {
        double[] k = BlazingRingMath.knockback(3.0, 4.0, 1.0, 0.4, 0.0);
        assertEquals(0.6, k[0], 1e-12);
        assertEquals(0.4, k[1], 1e-12);
        assertEquals(0.8, k[2], 1e-12);
        double[] west = BlazingRingMath.knockback(-2.0, 0.0, 0.6, 0.4, 0.0);
        assertEquals(-0.6, west[0], 1e-12);
        assertEquals(0.0, west[2], 1e-12);
    }

    @Test
    void aTargetExactlyOverTheCentreIsLiftedNotNaN() {
        double[] k = BlazingRingMath.knockback(0.0, 0.0, 0.6, 0.4, 0.0);
        for (double v : k) assertTrue(Double.isFinite(v), "no NaN: the plan's normalize() of a zero vector");
        assertEquals(0.0, k[0], 0.0);
        assertEquals(0.4, k[1], 1e-12);
        assertEquals(0.0, k[2], 0.0);
    }

    @Test
    void knockbackResistanceScalesTheWholePush() {
        double[] half = BlazingRingMath.knockback(1.0, 0.0, 0.6, 0.4, 0.5);
        assertEquals(0.3, half[0], 1e-12);
        assertEquals(0.2, half[1], 1e-12);
        double[] immune = BlazingRingMath.knockback(1.0, 0.0, 0.6, 0.4, 1.0);
        assertEquals(0.0, immune[0], 0.0);
        assertEquals(0.0, immune[1], 0.0);
        double[] absurd = BlazingRingMath.knockback(1.0, 0.0, 0.6, 0.4, 7.0);
        assertEquals(0.0, absurd[0], 0.0, "resistance is clamped to 0..1: never a negative (inward) push");
        double[] negative = BlazingRingMath.knockback(1.0, 0.0, 0.6, 0.4, -3.0);
        assertEquals(0.6, negative[0], 1e-12, "negative resistance never amplifies");
    }

    // ---- placement ----------------------------------------------------------------------------

    @Test
    void theFireRingIsEvenlySpacedAndOnTheRadius() {
        double[][] pts = BlazingRingMath.circlePoints(10.0, -4.0, 3.5, 12);
        assertEquals(12, pts.length);
        for (double[] p : pts) {
            assertEquals(3.5, Math.hypot(p[0] - 10.0, p[1] + 4.0), 1e-9);
        }
        assertEquals(13.5, pts[0][0], 1e-9, "starts due +X");
        // Equal chord between neighbours (and from the last round to the first).
        double chord = Math.hypot(pts[1][0] - pts[0][0], pts[1][1] - pts[0][1]);
        for (int i = 0; i < pts.length; i++) {
            double[] a = pts[i], b = pts[(i + 1) % pts.length];
            assertEquals(chord, Math.hypot(b[0] - a[0], b[1] - a[1]), 1e-9);
        }
    }

    @Test
    void theGroundFlameCapCoversTheWholeRing() {
        assertTrue(BlazingRingMath.GROUND_FLAME_CAP >= BlazingRingMath.FIRE_POINTS,
                "a smaller cap than points burns only the first arc of the ring (the plan's 6 of 16)");
    }

    @Test
    void theGroundFlamesBurnAboutTwoSecondsAndPulseWithinTheirLife() {
        assertTrue(BlazingRingMath.GROUND_FLAME_LIFE_TICKS >= 30 && BlazingRingMath.GROUND_FLAME_LIFE_TICKS <= 60,
                "the candles stay about 2 s after the band has passed");
        assertTrue(BlazingRingMath.GROUND_FLAME_PULSE_TICKS > 0
                && BlazingRingMath.GROUND_FLAME_PULSE_TICKS <= BlazingRingMath.GROUND_FLAME_LIFE_TICKS / 2,
                "a flame must pulse at least twice in its life");
        assertTrue(BlazingRingMath.GROUND_FLAME_DAMAGE > 0f && BlazingRingMath.GROUND_FLAME_IGNITE_SECONDS > 0);
    }

    @Test
    void theVisibleBandRollsFromOneBlockToTheDamageEdgeAndOnToFiveInFifteenTicks() {
        assertEquals(1.0, BlazingRingMath.rollRadius(0), 1e-9);
        assertEquals(R, BlazingRingMath.rollRadius(BlazingRingMath.ROLL_PEAK_TICK), 1e-9, "the damage edge");
        assertEquals(5.0, BlazingRingMath.rollRadius(BlazingRingMath.ROLL_TICKS), 1e-9);
        assertEquals(15, BlazingRingMath.ROLL_TICKS);
        assertEquals(1.0, BlazingRingMath.rollRadius(-4), 1e-9, "clamped before the start");
        assertEquals(5.0, BlazingRingMath.rollRadius(99), 1e-9, "and after the end");
        double prev = BlazingRingMath.rollRadius(0);
        for (int t = 1; t <= BlazingRingMath.ROLL_TICKS; t++) {
            double r = BlazingRingMath.rollRadius(t);
            assertTrue(r > prev, "the band only moves outward: tick " + t);
            prev = r;
        }
        assertTrue(BlazingRingMath.rollRadius(1) - 1.0 > BlazingRingMath.rollRadius(9) - BlazingRingMath.rollRadius(8),
                "it leaves the caster fast, then slows towards the damage edge");
    }

    @Test
    void theBandIsFullyBrightUpToTheDamageEdgeAndFadesBeyondIt() {
        assertEquals(1.0f, BlazingRingMath.rollIntensity(1.0), 0f);
        assertEquals(1.0f, BlazingRingMath.rollIntensity(R), 0f);
        assertEquals(0.35f, BlazingRingMath.rollIntensity(5.0), 1e-6f);
        assertTrue(BlazingRingMath.rollIntensity(4.2) < 1.0f && BlazingRingMath.rollIntensity(4.2) > 0.35f);
        assertEquals(0.35f, BlazingRingMath.rollIntensity(50.0), 1e-6f);
    }

    @Test
    void theCircleHangsUpFromAFloorAndDownFromACeiling() {
        assertEquals(BlazingRingMath.RING_HANG, BlazingRingMath.hangOffset(1), 0.0);
        assertEquals(-BlazingRingMath.RING_HANG, BlazingRingMath.hangOffset(-1), 0.0);
        assertEquals(0.0, BlazingRingMath.hangOffset(0), 0.0, "a wall: the circle stays at the hit height");
    }

    @Test
    void theCircleOutlivesNothingTheClientWouldDrop() {
        assertTrue(BlazingRingMath.RING_LIFE_TICKS > 0);
        assertTrue(BlazingRingMath.RING_LIFE_TICKS < SustainedEffects.IDLE_TIMEOUT_TICKS,
                "a longer-lived ring would need its sustained effect renewed");
    }
}
