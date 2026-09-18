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
}
