package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnimationChainingTest {

    @Test
    void startsTheLoopOnceWindupFinishesWhileStillHeld() {
        assertTrue(AnimationChaining.shouldStartLoop(true, false));
    }

    @Test
    void staysOnWindupWhileItIsStillPlaying() {
        assertFalse(AnimationChaining.shouldStartLoop(true, true));
    }

    @Test
    void doesNothingOnceTheKeyHasAlreadyBeenReleased() {
        assertFalse(AnimationChaining.shouldStartLoop(false, false));
        assertFalse(AnimationChaining.shouldStartLoop(false, true));
    }

    // M1: the real Fire Fists windup is 10 ticks (0.5 s) and the driver's fade is 4 ticks.
    @Test
    void handoffBeginsOneFadeBeforeTheWindupsLastTick() {
        assertEquals(6, AnimationChaining.handoffTick(10, 4));
    }

    @Test
    void handoffNeverGoesNegativeForAWindupShorterThanTheFade() {
        assertEquals(0, AnimationChaining.handoffTick(3, 4));
        assertEquals(0, AnimationChaining.handoffTick(0, 4));
        assertEquals(10, AnimationChaining.handoffTick(10, -2), "a negative fade is treated as 0");
    }

    @Test
    void windupIsLeftAloneUntilTheHandoffTickAndNotAfter() {
        for (int tick = 0; tick < 6; tick++) {
            assertTrue(AnimationChaining.windupStillPlaying(true, tick, 10, 4), "tick " + tick);
        }
        for (int tick = 6; tick <= 13; tick++) {
            assertFalse(AnimationChaining.windupStillPlaying(true, tick, 10, 4), "tick " + tick);
        }
    }

    @Test
    void handoffHappensBeforeThePoseWouldStartFadingOutOnItsOwn() {
        // stopTick = endTick + 3 and the last pose is held ~1 tick (M1): the loop must already
        // be fading in by the windup's last keyframe tick, never on isActive() flipping false.
        int endTick = 10;
        int firstHandoffTick = 0;
        while (AnimationChaining.windupStillPlaying(true, firstHandoffTick, endTick, 4)) firstHandoffTick++;
        assertTrue(firstHandoffTick + 4 <= endTick,
                "the cross-fade must finish by the windup's last tick, started at " + firstHandoffTick);
    }

    @Test
    void aClipThatIsNotActiveCountsAsFinishedWhateverItsTick() {
        assertFalse(AnimationChaining.windupStillPlaying(false, 0, 10, 4));
        assertTrue(AnimationChaining.shouldStartLoop(true,
                AnimationChaining.windupStillPlaying(false, 0, 10, 4)));
    }
}
