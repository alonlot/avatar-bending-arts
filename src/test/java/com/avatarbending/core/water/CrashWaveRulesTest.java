package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrashWaveRulesTest {
    @Test
    void theRadiusGrowsFromOnePointFiveToEightOverTwentyFourTicks() {
        assertEquals(1.5, CrashWaveRules.radius(0), 1e-9);
        assertEquals(8.0, CrashWaveRules.radius(CrashWaveRules.DURATION_TICKS), 1e-9);
        assertEquals(24, CrashWaveRules.DURATION_TICKS, "1.2 s");
        double prev = 0;
        for (float t = 0; t <= 30; t += 0.5f) {
            double r = CrashWaveRules.radius(t);
            assertTrue(r >= prev - 1e-12, "never shrinks at tick " + t);
            assertTrue(r >= 1.5 && r <= 8.0, "inside 1.5..8 at tick " + t);
            prev = r;
        }
        assertEquals(1.5, CrashWaveRules.radius(-5), 1e-9);
        assertEquals(1.5, CrashWaveRules.radius(Float.NaN), 1e-9);
    }

    @Test
    void theTubeStaysBetweenOneAndOnePointTwoBlocksTall() {
        for (float t = 0; t <= 24; t += 0.25f) {
            double h = CrashWaveRules.height(t);
            assertTrue(h >= 1.0 - 1e-9 && h <= 1.2 + 1e-9, "height " + h + " at tick " + t);
        }
        assertEquals(1.2, CrashWaveRules.height(12), 1e-9, "swells mid-run");
    }

    @Test
    void theRingFadesOnlyAtTheEnd() {
        assertEquals(0f, CrashWaveRules.fade(0), 0f);
        assertEquals(0f, CrashWaveRules.fade(10), 0f);
        assertEquals(1f, CrashWaveRules.fade(24), 1e-6f);
    }

    @Test
    void theShoveIsOutwardAtOnePointTwoWithALittleLiftAndModestDamage() {
        assertEquals(1.2, CrashWaveRules.KNOCKBACK, 0);
        assertTrue(CrashWaveRules.LIFT > 0 && CrashWaveRules.LIFT <= 0.3);
        assertTrue(CrashWaveRules.DAMAGE > 0 && CrashWaveRules.DAMAGE <= 4f);
        double[] out = CrashWaveRules.outward(3, 4);
        assertEquals(0.6, out[0], 1e-9);
        assertEquals(0.8, out[1], 1e-9);
        double[] on = CrashWaveRules.outward(0, 0);
        assertEquals(1.0, Math.hypot(on[0], on[1]), 1e-9, "a target on the centre still gets a direction");
    }

    @Test
    void aTargetIsReachedOnlyOnceTheFrontIsAtIt() {
        assertTrue(CrashWaveRules.reached(5.0, 5.5));
        assertTrue(CrashWaveRules.reached(5.0, 3.0), "already behind the front");
        assertFalse(CrashWaveRules.reached(3.0, 5.0), "not yet");
        assertFalse(CrashWaveRules.reached(8.0, 0.2), "inside the sphere itself");
    }

    @Test
    void heightWindowFollowsTheFloor() {
        assertTrue(CrashWaveRules.inHeight(65.0, 65.0));
        assertTrue(CrashWaveRules.inHeight(66.0, 65.0), "on a step up");
        assertFalse(CrashWaveRules.inHeight(70.0, 65.0), "far overhead");
        assertFalse(CrashWaveRules.inHeight(60.0, 65.0), "far below");
        assertFalse(CrashWaveRules.inHeight(65.0, Double.NaN));
    }

    @Test
    void sectorsCoverTheCircleAndMatchTheirAngles() {
        for (int k = 0; k < CrashWaveRules.SECTORS; k++) {
            double a = CrashWaveRules.angleOf(k);
            assertEquals(k, CrashWaveRules.sectorOf(Math.cos(a), Math.sin(a)));
        }
        assertEquals(0, CrashWaveRules.sectorOf(1, 0));
        assertEquals(CrashWaveRules.SECTORS - 1, CrashWaveRules.sectorOf(1, -1e-9));
    }

    @Test
    void theFrontHugsAFlatFloorAndRunsToTheEnd() {
        CrashWaveRules.Front f = new CrashWaveRules.Front(64);
        f.advance(CrashWaveRules.END_RADIUS, (k, r) -> 64);
        for (int k = 0; k < CrashWaveRules.SECTORS; k++) {
            assertFalse(f.broken(k));
            assertEquals(CrashWaveRules.END_RADIUS, f.radius(k), 1e-9);
        }
    }

    @Test
    void theFrontStepsUpAndDownOneBlockButBreaksOnAWall() {
        CrashWaveRules.Front f = new CrashWaveRules.Front(64);
        f.advance(CrashWaveRules.END_RADIUS, (k, r) -> {
            if (k == 0) return r < 4 ? 64 : 65;         // one step up: climbs
            if (k == 1) return r < 4 ? 64 : 63;         // one step down: follows
            if (k == 2) return r < 4 ? 64 : 66;         // two up: a wall
            if (k == 3) return r < 4 ? 64 : Double.NaN; // a hole with no floor: stops
            return 64;
        });
        assertFalse(f.broken(0));
        assertEquals(65, f.floor(0), 1e-9);
        assertFalse(f.broken(1));
        assertEquals(63, f.floor(1), 1e-9);
        assertTrue(f.broken(2), "a two block rise breaks the wave");
        assertTrue(f.radius(2) < 4.3, "and it stops at the wall, ran to " + f.radius(2));
        assertTrue(f.broken(3));
        assertFalse(CrashWaveRules.reached(f.radius(2), 6.0), "a target behind the wall is never reached");
    }

    @Test
    void aBrokenSectorStaysBrokenAsTheRingGrows() {
        CrashWaveRules.Front f = new CrashWaveRules.Front(64);
        CrashWaveRules.FloorProbe wall = (k, r) -> r > 3 ? 67 : 64;
        f.advance(5, wall);
        double stopped = f.radius(0);
        f.advance(8, (k, r) -> 64);
        assertEquals(stopped, f.radius(0), 1e-9);
    }

    @Test
    void eachTargetIsHitOnce() {
        CrashWaveRules.HitOnce once = new CrashWaveRules.HitOnce();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        assertTrue(once.first(a));
        assertFalse(once.first(a));
        assertTrue(once.first(b));
        assertFalse(once.first(b));
        assertEquals(2, once.count());
        assertTrue(once.has(a));
    }
}
