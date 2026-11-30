package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static com.avatarbending.primitive.AirborneHoldTracker.Action.*;
import static org.junit.jupiter.api.Assertions.*;

/** The airborne hold's selection logic: when the client loops the flight pose, and when it lands. */
class AirborneHoldTrackerTest {

    private static final AirborneHold HOLD = new AirborneHold("m:release", 28, "m:hold", "m:land", 200);
    private static final int P = 7;

    private static AirborneHoldTracker armed() {
        AirborneHoldTracker t = new AirborneHoldTracker();
        t.clipStarted(P, "m:release", HOLD);
        return t;
    }

    @Test
    void nothingHappensBeforeTheHandOffThenAnAirborneCasterStartsTheHold() {
        AirborneHoldTracker t = armed();
        assertEquals("m:release", t.expectedClip(P));
        for (int tick = 0; tick < 28; tick++) assertEquals(NONE, t.tick(P, tick, true), "tick " + tick);
        assertEquals(START_HOLD, t.tick(P, 28, true));
        assertTrue(t.isHolding(P));
        assertEquals("m:hold", t.expectedClip(P));
        t.clipStarted(P, "m:hold", null); // the driver plays the hold clip: it must not disarm itself
        assertTrue(t.isHolding(P));
    }

    @Test
    void aCasterAlreadyDownAtTheHandOffGetsTheReleasesOwnRecovery() {
        AirborneHoldTracker t = armed();
        assertEquals(NONE, t.tick(P, 28, false));
        assertNull(t.expectedClip(P), "nothing chained");
    }

    @Test
    void aCasterWhoComesBackDownBeforeTheHandOffLandsAtOnce() {
        // e.g. an air walk that bumps into a mob: the server ends the jet, the clip must not keep stepping
        AirborneHoldTracker t = armed();
        assertEquals(NONE, t.tick(P, 0, false), "the take-off tick, still on the ground");
        for (int tick = 1; tick < 12; tick++) assertEquals(NONE, t.tick(P, tick, true));
        assertEquals(LAND, t.tick(P, 12, false));
        assertNull(t.expectedClip(P), "done after landing");
    }

    @Test
    void neitherTheTakeOffNorAnEarlyTouchdownInsideTheFirstTicksLands() {
        AirborneHoldTracker t = armed();
        for (int tick = 0; tick < AirborneHoldTracker.MIN_TICKS_BEFORE_EARLY_LANDING; tick++) {
            assertEquals(NONE, t.tick(P, tick, tick % 2 == 0), "tick " + tick + ": ground contact at take-off is ignored");
        }
        AirborneHoldTracker never = armed();
        for (int tick = 0; tick < 28; tick++) assertEquals(NONE, never.tick(P, tick, false), "never left the ground: no landing");
        assertEquals(NONE, never.tick(P, 28, false));
        assertNull(never.expectedClip(P), "and nothing chained: the release's own recovery plays");
    }

    @Test
    void theHoldLastsAsLongAsTheCasterIsAirborneThenLandsOnTouchdown() {
        AirborneHoldTracker t = armed();
        t.tick(P, 28, true);
        t.clipStarted(P, "m:hold", null);
        for (int i = 0; i < 120; i++) assertEquals(NONE, t.tick(P, i % 32, true), "still flying " + i);
        assertEquals(LAND, t.tick(P, 5, false));
        assertNull(t.expectedClip(P), "done after landing");
        assertEquals(NONE, t.tick(P, 5, false), "lands once");
    }

    @Test
    void theHoldIsBoundedSoAMissedLandingCannotFreezeThePose() {
        AirborneHoldTracker t = armed();
        t.tick(P, 28, true);
        int ticks = 0;
        AirborneHoldTracker.Action a;
        do { a = t.tick(P, 0, true); ticks++; } while (a == NONE && ticks < 1000);
        assertEquals(LAND, a);
        assertEquals(200, ticks);
    }

    @Test
    void anyOtherClipOrALostClipDisarmsIt() {
        AirborneHoldTracker t = armed();
        t.clipStarted(P, "m:some_windup", null);
        assertNull(t.expectedClip(P), "a new windup owns the pose");

        t = armed();
        assertEquals(NONE, t.tick(P, -1, true), "the release was replaced");
        assertNull(t.expectedClip(P));

        t = armed();
        t.tick(P, 28, true);
        assertEquals(NONE, t.tick(P, -1, true), "the hold was replaced mid-flight: no landing on top of it");
        assertNull(t.expectedClip(P));

        t = armed();
        t.stop(P);
        assertNull(t.expectedClip(P));
    }

    @Test
    void entitiesAreIndependentAndPrunedWhenUnloaded() {
        AirborneHoldTracker t = armed();
        t.clipStarted(9, "m:release", HOLD);
        assertEquals(1, t.prune(Set.of(9)));
        assertNull(t.expectedClip(P));
        assertEquals("m:release", t.expectedClip(9));
    }

    @Test
    void theRecordRejectsNonsense() {
        assertThrows(IllegalArgumentException.class, () -> new AirborneHold("a", -1, "b", "c", 10));
        assertThrows(IllegalArgumentException.class, () -> new AirborneHold("a", 1, "b", "c", 0));
        assertThrows(IllegalArgumentException.class, () -> new AirborneHold("a", 1, "a", "c", 10));
        AnimationBinding binding = new AnimationBinding();
        binding.registerAirborneHold(HOLD);
        assertThrows(IllegalArgumentException.class, () -> binding.registerAirborneHold(HOLD));
        assertEquals(HOLD, binding.airborneHoldFor("m:release").orElseThrow());
        binding.clear();
        assertTrue(binding.airborneHoldFor("m:release").isEmpty());
    }
}
