package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReleaseDedupeTest {
    private static final String FISTS = "avatarbending:fire_fists";
    private static final String OTHER = "avatarbending:fire_whip";

    @Test
    void firstSpecStartsTheReleaseClip() {
        assertTrue(new ReleaseDedupe().shouldStart(1, FISTS, 100, false));
    }

    @Test
    void secondSpecOfTheSameCastInTheSameTickIsSuppressed() {
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, 100, false));
        assertFalse(d.shouldStart(1, FISTS, 100, true), "one cast = one punch");
        assertFalse(d.shouldStart(1, FISTS, 101, true), "a split packet a tick later is still that cast");
    }

    @Test
    void secondCastWithinCooldownAfterAWindupRestartsTheRelease() {
        // Final-review C1: Fire Fists' cooldown is 8 ticks but the old window was the clip's ~16.
        // Cast, press again (windup), second cast 8 ticks after the first: it must punch.
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, 100, false));
        d.windupBegan(1);
        assertTrue(d.shouldStart(1, FISTS, 108, true),
                "a second cast inside the old clip-length window must still start its release clip");
    }

    @Test
    void aWindupThatBeganBetweenTwoCastsRestartsEvenInsideTheTinyWindow() {
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, 100, false));
        d.windupBegan(1);
        assertTrue(d.shouldStart(1, FISTS, 101, true));
    }

    @Test
    void windowDoesNotOutliveTheCast() {
        // No windup in between and the clip still "active": only the window can end the suppression.
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, 100, false));
        assertTrue(d.shouldStart(1, FISTS, 102, true), "two ticks on, a spec is a new cast");
        assertTrue(d.shouldStart(1, FISTS, 110, true), "and eight ticks on (Fire Fists' cooldown) certainly is");
    }

    @Test
    void aReleaseClipThatIsNoLongerPlayingIsStartedAgain() {
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, 100, false));
        assertTrue(d.shouldStart(1, FISTS, 101, false),
                "something replaced the clip, so this spec must start it, not be swallowed");
    }

    @Test
    void otherCastersAndAbilitiesAreIndependent() {
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, 100, false));
        assertTrue(d.shouldStart(2, FISTS, 100, false));
        assertTrue(d.shouldStart(1, OTHER, 100, false));
    }

    @Test
    void anotherCastersWindupDoesNotClearThisCastersEntry() {
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, 100, false));
        d.windupBegan(2);
        assertFalse(d.shouldStart(1, FISTS, 100, true));
    }

    @Test
    void resetForgetsEverything() {
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, 100, false));
        d.reset();
        assertTrue(d.shouldStart(1, FISTS, 100, true));
    }

    @Test
    void tickCounterWrapIsHandled() {
        ReleaseDedupe d = new ReleaseDedupe();
        assertTrue(d.shouldStart(1, FISTS, Integer.MAX_VALUE, false));
        assertFalse(d.shouldStart(1, FISTS, Integer.MIN_VALUE, true), "MIN_VALUE is one tick after MAX_VALUE");
        assertTrue(d.shouldStart(1, FISTS, Integer.MIN_VALUE + 1, true));
    }

    @Test
    void rememberedStartsAreBounded() {
        ReleaseDedupe d = new ReleaseDedupe();
        for (int caster = 0; caster < ReleaseDedupe.MAX_ENTRIES + 10; caster++) {
            assertTrue(d.shouldStart(caster, FISTS, 100, false));
        }
        // the oldest were evicted, the newest are still remembered
        assertTrue(d.shouldStart(0, FISTS, 100, true));
        assertFalse(d.shouldStart(ReleaseDedupe.MAX_ENTRIES + 9, FISTS, 100, true));
    }
}
