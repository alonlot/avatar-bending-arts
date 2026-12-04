package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SourceDrawRulesTest {
    private static final double[] SRC = {4, 1, 2};
    private static final double[] HAND = {0, 1.2, 0};

    @Test
    void travelTimeScalesWithDistanceBetweenThreeAndSixTenths() {
        assertEquals(6, SourceDrawRules.travelTicks(0));
        assertEquals(12, SourceDrawRules.travelTicks(8));
        assertEquals(12, SourceDrawRules.travelTicks(40), "beyond the draw radius it is clamped");
        assertEquals(12, SourceDrawRules.travelTicks(Double.NaN), "an unknown distance is treated as far");
        int prev = 0;
        for (double d = 0; d <= 8; d += 0.5) {
            int t = SourceDrawRules.travelTicks(d);
            assertTrue(t >= 6 && t <= 12, "0.3 to 0.6 s, got " + t);
            assertTrue(t >= prev, "a longer distance never draws faster");
            prev = t;
        }
    }

    @Test
    void aLongWindupStartsLateAndArrivesOnTheReleaseTick() {
        int travel = SourceDrawRules.travelTicks(6);
        int release = 20;
        assertEquals(travel, SourceDrawRules.effectiveTravel(travel, release));
        assertEquals(release, SourceDrawRules.startDelay(travel, release) + travel);
    }

    @Test
    void aShortWindupStartsAtThePressAndStillArrivesOnTheReleaseTick() {
        int travel = SourceDrawRules.travelTicks(8);
        int release = 8;
        assertEquals(0, SourceDrawRules.startDelay(travel, release));
        assertEquals(release, SourceDrawRules.effectiveTravel(travel, release));
        assertEquals(SourceDrawRules.MIN_COMPRESSED_TICKS, SourceDrawRules.effectiveTravel(travel, 1));
    }

    @Test
    void anAbilityWithNoWindupKeepsItsOwnTravelTime() {
        assertEquals(9, SourceDrawRules.effectiveTravel(9, 0));
        assertEquals(0, SourceDrawRules.startDelay(9, 0));
    }

    @Test
    void thePathStartsAtTheSourceAndEndsAtTheHands() {
        assertArrayEquals(SRC, SourceDrawRules.point(SRC, HAND, 0), 1e-9);
        assertArrayEquals(HAND, SourceDrawRules.point(SRC, HAND, 1), 1e-9);
        double[] p = SourceDrawRules.path(SRC, HAND, 0, 1, 12);
        assertEquals(36, p.length);
        assertEquals(SRC[0], p[0], 1e-9);
        assertEquals(SRC[1], p[1], 1e-9);
        assertEquals(HAND[0], p[33], 1e-9);
        assertEquals(HAND[2], p[35], 1e-9);
    }

    @Test
    void thePathCurvesUpAndInAboveBothEnds() {
        double[] mid = SourceDrawRules.point(SRC, HAND, 0.5);
        assertTrue(mid[1] > Math.max(SRC[1], HAND[1]) + 0.3, "the ribbon arcs up, got y=" + mid[1]);
        assertTrue(SourceDrawRules.point(SRC, HAND, 0.1)[1] > SRC[1], "it leaves the source going up");
    }

    @Test
    void theRibbonIsConnectedFromTheHalfwayPointAndConsumedIntoTheHandsByTheReleaseTick() {
        int travel = 10;
        assertEquals(0.0, SourceDrawRules.headFraction(0, travel), 1e-9);
        assertTrue(SourceDrawRules.headFraction(2, travel) < 1.0);
        int reach = (int) Math.ceil(travel * SourceDrawRules.HEAD_FRACTION);
        for (int age = reach; age <= travel; age++) {
            assertEquals(1.0, SourceDrawRules.headFraction(age, travel), 1e-9, "connected at age " + age);
        }
        for (int age = 0; age <= reach; age++) {
            assertEquals(0.0, SourceDrawRules.tailFraction(age, travel), 1e-9, "tail still at the source, age " + age);
        }
        double prev = 0;
        for (int age = 0; age <= travel; age++) {
            double t = SourceDrawRules.tailFraction(age, travel);
            assertTrue(t >= prev - 1e-9, "the tail only moves toward the hands");
            prev = t;
        }
        assertEquals(1.0, SourceDrawRules.tailFraction(travel, travel), 1e-9,
                "the tail has reached the hands on the release tick: the ribbon is consumed");
        assertEquals(0.0, SourceDrawRules.fade(travel, travel), 1e-9, "nothing is left after the release tick");
        assertEquals(1.0, SourceDrawRules.fade(travel - 1, travel), 1e-9);
        assertEquals(0, SourceDrawRules.FADE_TICKS, "the connection window ends at the strike");
        assertTrue(SourceDrawRules.finished(travel, travel));
        assertFalse(SourceDrawRules.finished(travel - 1, travel));
    }

    @Test
    void thicknessStaysInsideThreeToFiveTenthsOfABlock() {
        for (double d = 0; d <= 8; d += 0.5) {
            double t = SourceDrawRules.thickness(d);
            assertTrue(t >= 0.3 - 1e-9 && t <= 0.5 + 1e-9, "thickness " + t + " at " + d);
        }
    }

    @Test
    void aHeldDrawIsAtLeastSixTicksLongAndLongerThanAnyCastDraw() {
        for (double d = 0; d <= 8; d += 0.5) {
            int t = SourceDrawRules.chargeTravelTicks(d);
            assertTrue(t >= 6, "at least 0.3 s, got " + t);
            assertTrue(t >= 8 && t <= 16, "0.4 to 0.8 s, got " + t);
            assertTrue(SourceDrawRules.isHeldDraw(t), "a held draw is told apart from a cast draw");
            assertTrue(t > SourceDrawRules.travelTicks(d));
        }
        assertFalse(SourceDrawRules.isHeldDraw(SourceDrawRules.travelTicks(8)));
    }

    @Test
    void aHeldDrawStreamIsConnectedForSeveralFramesAndArrivesByTheEnd() {
        int travel = SourceDrawRules.chargeTravelTicks(5);
        int connectedTicks = 0;
        for (int age = 1; age < travel; age++) {
            if (SourceDrawRules.headFraction(age, travel) >= 0.999 && SourceDrawRules.tailFraction(age, travel) < 0.5) connectedTicks++;
        }
        assertTrue(connectedTicks >= 4, "a stream from source to hands for >= 4 ticks, got " + connectedTicks);
        assertEquals(1.0, SourceDrawRules.tailFraction(travel, travel), 1e-9, "consumed into the hands on the last tick");
        assertEquals(0.0, SourceDrawRules.fade(travel, travel), "nothing is left after it arrives");
    }

    @Test
    void aHeldDrawRibbonIsThickerButACastDrawKeepsItsThickness() {
        int held = SourceDrawRules.chargeTravelTicks(4);
        assertEquals(SourceDrawRules.thickness(4), SourceDrawRules.thickness(4, 8), 1e-12);
        assertTrue(SourceDrawRules.thickness(4, held) >= 0.5, "readable at strip scale");
        assertTrue(SourceDrawRules.thickness(4, held) <= 0.8 + 1e-9);
    }
}
