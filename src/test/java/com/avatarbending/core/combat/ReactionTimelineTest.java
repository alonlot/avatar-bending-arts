package com.avatarbending.core.combat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactionTimelineTest {

    private static int ticksUntil(ReactionTimeline t, ReactionPhase target, boolean onGround, int limit) {
        int n = 0;
        while (t.phase() != target && n < limit) { t.tick(onGround); n++; }
        return n;
    }

    @Test
    void flinchLastsEighteenTicks() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.FLINCH, 40, 80);
        assertEquals(ReactionPhase.FLINCH, t.phase());
        for (int i = 0; i < ReactionTimeline.FLINCH_TICKS - 1; i++) assertFalse(t.tick(true));
        assertEquals(ReactionPhase.FLINCH, t.phase());
        assertTrue(t.tick(true));
        assertTrue(t.finished());
        assertTrue(ReactionTimeline.FLINCH_TICKS >= 15 && ReactionTimeline.FLINCH_TICKS <= 25);
    }

    @Test
    void skidLastsFifteenTicks() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.SKID, 40, 80);
        assertEquals(ReactionTimeline.SKID_TICKS, ticksUntil(t, ReactionPhase.NONE, true, 100));
    }

    @Test
    void knockdownRunsAirborneSlideDownGetUp() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.KNOCKDOWN, 40, 80);
        List<ReactionPhase> seen = new ArrayList<>();
        seen.add(t.phase());
        for (int i = 0; i < 200 && !t.finished(); i++) {
            if (t.tick(i >= 9)) seen.add(t.phase());
        }
        assertEquals(List.of(ReactionPhase.AIRBORNE, ReactionPhase.SLIDE, ReactionPhase.DOWN,
                ReactionPhase.GETUP, ReactionPhase.NONE), seen);
    }

    @Test
    void airborneEndsOnLandingButNotBeforeSevenTicks() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.KNOCKDOWN, 40, 80);
        for (int i = 0; i < ReactionTimeline.AIRBORNE_MIN - 1; i++) assertFalse(t.tick(true), "grounded too early: tick " + i);
        assertTrue(t.tick(true));
        assertEquals(ReactionPhase.SLIDE, t.phase());
    }

    @Test
    void airborneIsCappedAtTwentyTicksInTheAir() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.KNOCKDOWN, 40, 80);
        for (int i = 0; i < ReactionTimeline.AIRBORNE_MAX - 1; i++) assertFalse(t.tick(false));
        assertEquals(ReactionPhase.AIRBORNE, t.phase());
        assertTrue(t.tick(false));
        assertEquals(ReactionPhase.SLIDE, t.phase());
    }

    @Test
    void slideDownAndGetUpHaveTheirLengths() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.KNOCKDOWN, 30, 80);
        ticksUntil(t, ReactionPhase.SLIDE, true, 50);
        assertEquals(ReactionTimeline.SLIDE_TICKS, ticksUntil(t, ReactionPhase.DOWN, true, 50));
        assertEquals(30, ticksUntil(t, ReactionPhase.GETUP, true, 100));
        assertEquals(ReactionTimeline.GETUP_TICKS, ticksUntil(t, ReactionPhase.NONE, true, 50));
        assertTrue(ReactionTimeline.SLIDE_TICKS >= 10 && ReactionTimeline.SLIDE_TICKS <= 12);
    }

    @Test
    void downTicksAreClampedTo24To60() {
        assertEquals(24, downLength(1));
        assertEquals(24, downLength(24));
        assertEquals(60, downLength(60));
        assertEquals(60, downLength(500));
        assertEquals(40, downLength(40));
    }

    private static int downLength(int requested) {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.KNOCKDOWN, requested, 80);
        ticksUntil(t, ReactionPhase.DOWN, true, 100);
        return t.phaseLength();
    }

    @Test
    void trapHoldsThenBreaksOutForTwelveTicks() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.TRAP, 40, 90);
        assertEquals(ReactionPhase.TRAPPED, t.phase());
        assertEquals(90, ticksUntil(t, ReactionPhase.BREAKOUT, true, 200));
        assertEquals(12, ticksUntil(t, ReactionPhase.NONE, true, 50));
    }

    @Test
    void endTrapJumpsStraightToTheBreakoutBurst() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.TRAP, 40, 120);
        t.tick(true);
        assertTrue(t.endTrap());
        assertEquals(ReactionPhase.BREAKOUT, t.phase());
        assertFalse(t.endTrap(), "only a running trap can be ended");
        assertEquals(12, ticksUntil(t, ReactionPhase.NONE, true, 50));
        ReactionTimeline flinch = ReactionTimeline.start(HitReaction.FLINCH, 40, 90);
        assertFalse(flinch.endTrap());
        assertEquals(ReactionPhase.FLINCH, flinch.phase());
    }

    @Test
    void trapTicksAreClampedTo60To120() {
        assertEquals(60, ReactionTimeline.start(HitReaction.TRAP, 40, 5).phaseLength());
        assertEquals(120, ReactionTimeline.start(HitReaction.TRAP, 40, 999).phaseLength());
        assertEquals(60, ReactionTimeline.start(HitReaction.TRAP, 40, 60).phaseLength());
        assertEquals(120, ReactionTimeline.start(HitReaction.TRAP, 40, 120).phaseLength());
    }

    @Test
    void aFinishedTimelineStaysFinished() {
        ReactionTimeline t = ReactionTimeline.start(HitReaction.FLINCH, 40, 80);
        ticksUntil(t, ReactionPhase.NONE, true, 100);
        assertFalse(t.tick(true));
        assertTrue(t.finished());
    }

    @Test
    void incapacitationCoversTheKnockdownAndTheTrapButNotFlinchOrBreakout() {
        assertTrue(ReactionPhase.AIRBORNE.incapacitated());
        assertTrue(ReactionPhase.SLIDE.incapacitated());
        assertTrue(ReactionPhase.DOWN.incapacitated());
        assertTrue(ReactionPhase.GETUP.incapacitated());
        assertTrue(ReactionPhase.TRAPPED.incapacitated());
        assertFalse(ReactionPhase.FLINCH.incapacitated());
        assertFalse(ReactionPhase.SKID.incapacitated());
        assertFalse(ReactionPhase.BREAKOUT.incapacitated());
        assertFalse(ReactionPhase.NONE.incapacitated());
        assertEquals(ReactionPhase.NONE, ReactionPhase.byOrdinal(99));
    }

    @Test
    void policyOnlyLetsAHeavierKindReplaceALightOne() {
        assertTrue(ReactionPolicy.canStart(ReactionPhase.NONE, null, HitReaction.FLINCH));
        assertFalse(ReactionPolicy.canStart(ReactionPhase.FLINCH, HitReaction.FLINCH, HitReaction.FLINCH));
        assertTrue(ReactionPolicy.canStart(ReactionPhase.FLINCH, HitReaction.FLINCH, HitReaction.SKID));
        assertTrue(ReactionPolicy.canStart(ReactionPhase.SKID, HitReaction.SKID, HitReaction.KNOCKDOWN));
        assertFalse(ReactionPolicy.canStart(ReactionPhase.SKID, HitReaction.SKID, HitReaction.FLINCH));
        assertFalse(ReactionPolicy.canStart(ReactionPhase.DOWN, HitReaction.KNOCKDOWN, HitReaction.TRAP));
        assertFalse(ReactionPolicy.canStart(ReactionPhase.TRAPPED, HitReaction.TRAP, HitReaction.KNOCKDOWN));
        assertTrue(ReactionPolicy.canStart(ReactionPhase.BREAKOUT, HitReaction.TRAP, HitReaction.KNOCKDOWN));
    }

    @Test
    void policySoftensKnockdowns() {
        assertEquals(HitReaction.SKID, ReactionPolicy.soften(HitReaction.KNOCKDOWN, true, false, -1));
        assertEquals(HitReaction.KNOCKDOWN, ReactionPolicy.soften(HitReaction.KNOCKDOWN, false, false, -1));
        assertEquals(HitReaction.KNOCKDOWN, ReactionPolicy.soften(HitReaction.KNOCKDOWN, true, true, -1));
        assertEquals(HitReaction.SKID, ReactionPolicy.soften(HitReaction.KNOCKDOWN, false, true, 0));
        assertEquals(HitReaction.SKID, ReactionPolicy.soften(HitReaction.KNOCKDOWN, false, true, 29));
        assertEquals(HitReaction.KNOCKDOWN, ReactionPolicy.soften(HitReaction.KNOCKDOWN, false, true, 30));
        assertEquals(HitReaction.FLINCH, ReactionPolicy.soften(HitReaction.FLINCH, true, false, 0));
        assertEquals(HitReaction.TRAP, ReactionPolicy.soften(HitReaction.TRAP, true, false, 0));
    }
}
