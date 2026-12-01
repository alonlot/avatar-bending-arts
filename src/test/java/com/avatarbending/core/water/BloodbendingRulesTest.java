package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Spec 2.3 "Resistance": master-tier water players get a struggle-free window. */
class BloodbendingRulesTest {
    @Test
    void onlyMasterWaterbendingPlayersResist() {
        assertTrue(BloodbendingRules.resists(true, true, true));
        assertFalse(BloodbendingRules.resists(true, true, false), "an Adept waterbender does not");
        assertFalse(BloodbendingRules.resists(true, false, true), "a master of another element does not");
        assertFalse(BloodbendingRules.resists(false, true, true), "mobs never do");
    }

    @Test
    void resistanceCapsTheHoldToTheWindow() {
        assertEquals(BloodbendingRules.BASE_HOLD_TICKS, BloodbendingRules.holdTicks(0f, false));
        assertEquals(BloodbendingRules.BASE_HOLD_TICKS + BloodbendingRules.CHARGED_EXTRA_TICKS,
                BloodbendingRules.holdTicks(1f, false));
        assertEquals(BloodbendingRules.RESIST_WINDOW_TICKS, BloodbendingRules.holdTicks(1f, true));
        assertEquals(BloodbendingRules.BASE_HOLD_TICKS, BloodbendingRules.holdTicks(Float.NaN, false));
    }

    @Test
    void thePullIsCappedAndTheBodyHangsStillAtTheAnchor() {
        double[] far = BloodbendingRules.pull(100, -50, 0);
        double len = Math.sqrt(far[0] * far[0] + far[1] * far[1] + far[2] * far[2]);
        assertTrue(len <= BloodbendingRules.MAX_PULL + 0.05, "capped, was " + len);
        assertTrue(far[1] < 0, "a body held above its anchor is lowered to it");
        assertArrayEquals(new double[] {0, 0, 0}, BloodbendingRules.pull(0, 0, 0), 1e-12,
                "at the anchor the body hangs still (no drift up or down)");
        assertTrue(BloodbendingRules.pull(0, 2, 0)[1] > 0, "a body below its anchor is lifted");
        double[] near = BloodbendingRules.pull(1, 1, 0);
        assertEquals(BloodbendingRules.PULL_GAIN, near[0], 1e-9);
    }

    @Test
    void theMarionetteStrikesOnItsBeatAndTheBodyTwitches() {
        assertFalse(BloodbendingRules.strikeDue(0));
        assertTrue(BloodbendingRules.strikeDue(BloodbendingRules.STRIKE_INTERVAL_TICKS));
        assertFalse(BloodbendingRules.strikeDue(BloodbendingRules.STRIKE_INTERVAL_TICKS + 1));
        assertTrue(BloodbendingRules.twitchDue(BloodbendingRules.TWITCH_PERIOD_TICKS));
        assertFalse(BloodbendingRules.twitchDue(0));
    }

    @Test
    void theGripMovesTheBodyOnTwoOfEverySixTicks() {
        int on = 0;
        for (int age = 0; age < 60; age++) if (BloodbendingRules.jerkOn(age)) on++;
        assertEquals(20, on);
        assertTrue(BloodbendingRules.jerkOn(6));
        assertTrue(BloodbendingRules.jerkOn(7));
        assertFalse(BloodbendingRules.jerkOn(8));
        assertFalse(BloodbendingRules.jerkOn(11));
    }

    @Test
    void aJerkPullIsStrongerThanTheSmoothPullButStillCapped() {
        double[] smooth = BloodbendingRules.pull(0.5, 0, 0);
        double[] jerk = BloodbendingRules.jerkPull(0.5, 0, 0);
        assertTrue(jerk[0] > smooth[0]);
        double[] far = BloodbendingRules.jerkPull(30, 0, 0);
        assertEquals(BloodbendingRules.MAX_PULL, far[0], 1e-9);
    }
}
