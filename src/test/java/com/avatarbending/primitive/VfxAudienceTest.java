package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The construct emitter's "owner is (probably) not tracking the anchor" predicate, mirroring
 *  vanilla ChunkMap.TrackedEntity#updatePlayer's horizontal range test. */
class VfxAudienceTest {

    @Test
    void withinTheSmallerOfEntityRangeAndViewDistance() {
        // projectile range 64 blocks, view distance 10 chunks (160 blocks): range 64 wins
        assertTrue(VfxAudience.withinTrackingRange(40, 40, 64, 10));   // 56.6 blocks
        assertFalse(VfxAudience.withinTrackingRange(50, 50, 64, 10));  // 70.7 blocks
        // view distance 2 chunks (32 blocks) wins over a 64-block entity range
        assertFalse(VfxAudience.withinTrackingRange(0, 40, 64, 2));
        assertTrue(VfxAudience.withinTrackingRange(0, 32, 64, 2), "boundary is inclusive like vanilla");
    }

    @Test
    void verticalDistanceDoesNotMatterLikeVanilla() {
        assertTrue(VfxAudience.withinTrackingRange(0, 0, 16, 10));
    }
}
