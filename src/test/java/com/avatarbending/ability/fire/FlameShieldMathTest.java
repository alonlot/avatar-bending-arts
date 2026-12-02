package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static com.avatarbending.ability.fire.FlameShieldMath.*;
import static org.junit.jupiter.api.Assertions.*;

class FlameShieldMathTest {

    // ---- life ----------------------------------------------------------------------------------

    @Test
    void aTapIsTheShortShieldAndAFullHoldTheLongOne() {
        assertEquals(DEFLECT_MIN_LIFE_TICKS, deflectLifeTicks(0f));
        assertEquals(DEFLECT_MAX_LIFE_TICKS, deflectLifeTicks(1f));
        assertEquals((DEFLECT_MIN_LIFE_TICKS + DEFLECT_MAX_LIFE_TICKS) / 2, deflectLifeTicks(0.5f));
        assertEquals(DEFLECT_MIN_LIFE_TICKS, deflectLifeTicks(-3f), "an out-of-range charge is clamped");
        assertEquals(DEFLECT_MAX_LIFE_TICKS, deflectLifeTicks(9f));
        assertEquals(DEFLECT_MIN_LIFE_TICKS, deflectLifeTicks(Float.NaN), "NaN is a tap");
    }

    // ---- reflection ----------------------------------------------------------------------------

    @Test
    void reflectionMirrorsTheNormalComponentAndKeepsTheSlideAndScalesBySpeedKept() {
        // Hitting a +Z facing shield with an arrow flying (1, -0.5, -2): z flips, x and y slide.
        double[] r = reflect(1, -0.5, -2, 0, 0, 1, 1.0);
        assertArrayEquals(new double[] {1, -0.5, 2}, r, 1e-12);
        double[] slow = reflect(1, -0.5, -2, 0, 0, 1, REFLECT_SPEED_KEEP);
        assertArrayEquals(new double[] {REFLECT_SPEED_KEEP, -0.5 * REFLECT_SPEED_KEEP, 2 * REFLECT_SPEED_KEEP}, slow, 1e-12);
    }

    @Test
    void aReflectedProjectileLeavesTheFaceItHit() {
        double nx = 0.6, ny = 0.0, nz = 0.8;
        double[] v = {-1.0, 0.2, -2.0};
        assertTrue(approachesOutward(v[0] * nx + v[1] * ny + v[2] * nz), "setup: it is flying into the face");
        double[] r = reflect(v[0], v[1], v[2], nx, ny, nz, REFLECT_SPEED_KEEP);
        assertFalse(approachesOutward(r[0] * nx + r[1] * ny + r[2] * nz),
                "after the bounce it is flying away, so the shield cannot intercept it a second time");
        assertTrue(r[0] * nx + r[1] * ny + r[2] * nz > 0);
    }

    @Test
    void approachRulesSeparateIncomingFromOutgoing() {
        assertTrue(approachesOutward(-0.5));
        assertFalse(approachesOutward(0.5));
        assertFalse(approachesOutward(0.0), "grazing along the face is not incoming");
        // The wall is two-sided: it stops what comes at it from whichever side.
        assertTrue(approachesPlane(-1.0, 2.0), "on the + side moving toward the plane");
        assertTrue(approachesPlane(1.0, -2.0), "on the - side moving toward the plane");
        assertFalse(approachesPlane(1.0, 2.0), "on the + side moving away");
        assertFalse(approachesPlane(-1.0, -2.0), "on the - side moving away");
        assertTrue(approachesPlane(-1.0, 0.0), "exactly on the plane and moving across it");
        assertFalse(approachesPlane(0.0, 0.0));
    }

    // ---- disc ------------------------------------------------------------------------------------

    @Test
    void aFastProjectileCannotTunnelThroughTheDisc() {
        // Disc at the origin, axis +Z, slab z in [-0.5, 0.5]. A fireball at 2.5 b/t or a step of 8 starts
        // and ends OUTSIDE the slab: only the swept test sees it cross.
        assertTrue(segmentHitsDisc(0, 0, 5, 0, 0, -8, 0, 0, 0, 0, 0, 1, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS));
        assertTrue(segmentHitsDisc(0.3, 0.2, 1.2, 0, 0, -2.5, 0, 0, 0, 0, 0, 1, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS));
    }

    @Test
    void theDiscMissesWhatPassesBesideItOrStopsShortOfIt() {
        assertFalse(segmentHitsDisc(3, 0, 5, 0, 0, -8, 0, 0, 0, 0, 0, 1, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS),
                "passes 3 blocks to the side of a 1.6 radius disc");
        assertFalse(segmentHitsDisc(0, 0, 5, 0, 0, -3, 0, 0, 0, 0, 0, 1, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS),
                "the step ends 2 blocks short of the slab");
        assertFalse(segmentHitsDisc(0, 0, -5, 0, 0, -3, 0, 0, 0, 0, 0, 1, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS),
                "flying away from it");
    }

    @Test
    void theDiscIsRoundNotSquare() {
        // A point at (1.0, 1.0) is inside the 1.1 square half-extent but 1.41 from the axis: outside the disc.
        assertFalse(segmentHitsDisc(1.0, 1.0, 5, 0, 0, -8, 0, 0, 0, 0, 0, 1, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS));
        assertTrue(segmentHitsDisc(0.75, 0.75, 5, 0, 0, -8, 0, 0, 0, 0, 0, 1, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS));
    }

    @Test
    void theDiscFollowsItsAxis() {
        // Axis +X: the slab is x in [-0.5, 0.5]; a shot along X hits, the same shot along Z does not.
        assertTrue(segmentHitsDisc(6, 0, 0, -9, 0, 0, 0, 0, 0, 1, 0, 0, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS));
        assertFalse(segmentHitsDisc(2, 0, 6, 0, 0, -9, 0, 0, 0, 1, 0, 0, DEFLECT_RADIUS, DEFLECT_HALF_THICKNESS));
    }

    // ---- sphere ----------------------------------------------------------------------------------

    @Test
    void theSphereCatchesASweptSegmentThatNeverEndsInsideIt() {
        assertTrue(segmentHitsSphere(10, 0, 0, -20, 0, 0, 0, 0, 0, SPHERE_RADIUS), "straight through");
        assertTrue(segmentHitsSphere(10, 1.5, 0, -20, 0, 0, 0, 0, 0, SPHERE_RADIUS), "through the cap");
        assertFalse(segmentHitsSphere(10, 3, 0, -20, 0, 0, 0, 0, 0, SPHERE_RADIUS), "passes 3 blocks off");
        assertFalse(segmentHitsSphere(10, 0, 0, -5, 0, 0, 0, 0, 0, SPHERE_RADIUS), "stops 5 short");
    }

    // ---- wall ------------------------------------------------------------------------------------

    @Test
    void theWallStopsWhatFliesThroughItFromEitherSide() {
        // Wall on the origin, facing +Z (normal (0, 1)), 5 wide, 3 tall.
        assertTrue(segmentHitsWall(0, 1, 5, 0, 0, -8, 0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS));
        assertTrue(segmentHitsWall(0, 1, -5, 0, 0, 8, 0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS));
    }

    @Test
    void theWallIsOnlyAsWideAndTallAsItIs() {
        assertFalse(segmentHitsWall(3.0, 1, 5, 0, 0, -8, 0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS),
                "beside the 2.5 half width");
        assertFalse(segmentHitsWall(0, 3.5, 5, 0, 0, -8, 0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS),
                "over the 3 block top");
        assertFalse(segmentHitsWall(0, -0.5, 5, 0, 0, -8, 0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS),
                "under the foot");
        assertFalse(segmentHitsWall(0, 1, 5, 0, 0, -3, 0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS),
                "stops short");
    }

    @Test
    void theWallIsOrientedByItsNormalAndStandsOnItsBase() {
        // Wall at (10, 5, 20) facing +X: a shot along X at its middle hits, one along X beside it does not.
        assertTrue(segmentHitsWall(16, 6, 20, -12, 0, 0, 10, 5, 20, 1, 0, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS));
        assertFalse(segmentHitsWall(16, 6, 23.5, -12, 0, 0, 10, 5, 20, 1, 0, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS),
                "3.5 blocks along the wall's width axis (Z) is past its end");
        assertFalse(segmentHitsWall(16, 1, 20, -12, 0, 0, 10, 5, 20, 1, 0, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS),
                "below the base height 5");
    }

    // ---- creature contact ------------------------------------------------------------------------

    @Test
    void aBoxTouchesTheSphereWhenItsNearestPointIsWithinRadius() {
        assertTrue(boxTouchesSphere(0, 0, 0, 2, 1.5, -1, -1, 2.5, 1, 1));
        assertTrue(boxTouchesSphere(0, 0, 0, 2, 2.0, -1, -1, 3, 1, 1), "edges count");
        assertFalse(boxTouchesSphere(0, 0, 0, 2, 2.1, -1, -1, 3, 1, 1));
        assertTrue(boxTouchesSphere(0, 0, 0, 2, -1, -1, -1, 1, 1, 1), "the centre inside the box");
    }

    @Test
    void aBoxTouchesTheWallOnlyWithinItsFootprintAndHeight() {
        // Wall on the origin facing +Z. A husk-sized box (0.6 x 1.95).
        assertTrue(boxTouchesWall(0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS,
                -0.3, 0, -0.3, 0.3, 1.95, 0.3), "standing in it");
        assertTrue(boxTouchesWall(0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS,
                2.3, 0, -0.1, 2.9, 1.95, 0.1), "overlapping the end by the edge of its box");
        assertFalse(boxTouchesWall(0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS,
                3.2, 0, -0.1, 3.8, 1.95, 0.1), "past the end");
        assertFalse(boxTouchesWall(0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS,
                -0.3, 0, 0.8, 0.3, 1.95, 1.4), "in front of it, clear of its thickness");
        assertFalse(boxTouchesWall(0, 0, 0, 0, 1, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS,
                -0.3, 3.2, -0.3, 0.3, 5.0, 0.3), "above it");
    }

    @Test
    void aDiagonalWallIsNotTreatedAsItsBoundingBox() {
        double s = Math.sqrt(0.5);
        // Normal (s, s): the width axis runs along (-s, s). Its ends sit at (-1.77, 1.77) and (1.77, -1.77).
        assertTrue(boxTouchesWall(0, 0, 0, s, s, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS,
                -2.0, 0, 1.5, -1.5, 1.95, 2.0), "on the +Z end of the diagonal");
        // The bounding box of the diagonal wall covers (1.6, 1.6) but the wall itself does not reach it.
        assertFalse(boxTouchesWall(0, 0, 0, s, s, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS,
                1.4, 0, 1.4, 1.8, 1.95, 1.8), "in the empty corner of the bounding box");
        // Within reach along BOTH of the wall's own axes, yet clear of its end along the world X axis: only the
        // box's own axes (the second half of the separating-axis test) can tell.
        assertFalse(boxTouchesWall(0, 0, 0, s, s, WALL_HALF_WIDTH, WALL_HEIGHT, WALL_HALF_THICKNESS,
                -2.7, 0, 1.1, -2.1, 1.95, 1.7), "past the tip of the diagonal wall, separated only along a world axis");
    }

    // ---- placement -------------------------------------------------------------------------------

    @Test
    void theWallDirectionIsTheHorizontalLookOrTheYawWhenLookingStraightUpOrDown() {
        double[] d = horizontalDirection(3, 4, 123);
        assertEquals(0.6, d[0], 1e-12);
        assertEquals(0.8, d[1], 1e-12);
        double[] south = horizontalDirection(0, 0, 0);
        assertEquals(0.0, south[0], 1e-12);
        assertEquals(1.0, south[1], 1e-12, "yaw 0 faces +Z");
        double[] west = horizontalDirection(0, 0, 90);
        assertEquals(-1.0, west[0], 1e-12, "yaw 90 faces -X");
        assertEquals(0.0, west[1], 1e-9);
        double[] nan = horizontalDirection(0, 0, Double.NaN);
        assertEquals(1.0, nan[1], 1e-12, "a non-finite yaw falls back to +Z, never NaN");
    }

    @Test
    void theWallStandsShortOfObstaclesButNeverBehindTheCaster() {
        assertEquals(WALL_RANGE, wallDistance(Double.POSITIVE_INFINITY), 1e-12);
        assertEquals(WALL_RANGE, wallDistance(50.0), 1e-12);
        assertEquals(3.0 - WALL_STANDOFF, wallDistance(3.0), 1e-12);
        assertEquals(WALL_MIN_DISTANCE, wallDistance(1.0), 1e-12);
        assertEquals(WALL_MIN_DISTANCE, wallDistance(-4.0), 1e-12);
        assertEquals(WALL_RANGE, wallDistance(Double.NaN), 1e-12);
    }
}
