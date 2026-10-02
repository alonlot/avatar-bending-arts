package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Ruling P13: which phase the server broadcasts after a release attempt. */
class CastAnimationRulesTest {

    @Test
    void refusedReleaseRecovers() {
        assertEquals(AnimationPhase.RECOVER, CastAnimationRules.phaseAfterRelease(false, false));
        assertEquals(AnimationPhase.RECOVER, CastAnimationRules.phaseAfterRelease(false, true));
    }

    @Test
    void successfulCastWithVfxBroadcastsNothingBecauseTheVfxPacketDrivesRelease() {
        assertNull(CastAnimationRules.phaseAfterRelease(true, true));
    }

    @Test
    void successfulCastWithoutVfxFallsBackToRelease() {
        assertEquals(AnimationPhase.RELEASE, CastAnimationRules.phaseAfterRelease(true, false));
    }

    // ---- R29: only the caster's own cast emission may start a release clip ----

    @Test
    void aCastEmissionStartsTheCastAndAnythingElseGoesStraightToTheRenderer() {
        assertEquals(CastAnimationRules.VfxRoute.CAST_START, CastAnimationRules.routeVfx(true));
        assertEquals(CastAnimationRules.VfxRoute.DIRECT, CastAnimationRules.routeVfx(false));
    }

    /**
     * The scenario R29 exists for, driven through the same two pieces the client uses
     * ({@code routeVfx} then {@code ReleaseDedupe}): Fire Fists-style cast spec at tick 0, then the
     * projectile's impact spec (same caster, same ability id, emitted by the construct) several
     * ticks later, after the 2-tick dedupe window has expired. The impact must NOT start a second
     * release clip.
     */
    @Test
    void aLateImpactSpecDoesNotRestartTheReleaseClip() {
        ReleaseDedupe dedupe = new ReleaseDedupe();
        int casterId = 7;
        String ability = "avatarbending:fire_fists";
        int clipStarts = 0;

        // Tick 0: the cast spec (castStart = true) starts the clip once.
        if (CastAnimationRules.routeVfx(true) == CastAnimationRules.VfxRoute.CAST_START
                && dedupe.shouldStart(casterId, ability, 0, false)) clipStarts++;
        // Tick 6: the fireball's impact (castStart = false); the clip is still playing, but the
        // window has long expired, so only the routing keeps it from restarting.
        if (CastAnimationRules.routeVfx(false) == CastAnimationRules.VfxRoute.CAST_START
                && dedupe.shouldStart(casterId, ability, 6, true)) clipStarts++;
        // Tick 9: a fizzle/travel spec, same story, clip no longer active.
        if (CastAnimationRules.routeVfx(false) == CastAnimationRules.VfxRoute.CAST_START
                && dedupe.shouldStart(casterId, ability, 9, false)) clipStarts++;

        assertEquals(1, clipStarts, "late impact/travel specs must not restart the release clip");
    }
}
