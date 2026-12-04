package com.avatarbending.core.combat.timing;

import com.avatarbending.ability.air.AirClips;
import com.avatarbending.ability.air.AirTuning;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The air rows of the timing table are the air clips and tuning, not a second set of numbers. */
class AirTimingRowsTest {

    @Test
    void everyAirRowWindupIsTheStrikeTickOfItsReleaseClipAndRecoveryItsCooldown() {
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            AttackTiming t = AttackTimingTable.get(e.id()).orElseThrow();
            int strikeTicks = Math.round(AirClips.strikeSeconds(AirClips.of(e.id()).release()) * 20f);
            assertEquals(strikeTicks, t.windup(), e.id() + " windup");
            assertFalse(t.estimated(), e.id());
            if (t.attackClass() != AttackClass.ULTIMATE) assertEquals(e.cooldown(), t.recovery(), e.id() + " recovery");
        }
    }

    @Test
    void lightCountersStrikeTwoToFourTicksAfterInputAndLightReleasesAreUnderOneSecond() {
        for (String path : new String[] {"air_shield_stance", "air_swipe_redirect", "aircupressure_catch"}) {
            AttackTiming t = AttackTimingTable.get("avatarbending:" + path).orElseThrow();
            assertEquals(AttackClass.LIGHT, t.attackClass(), path);
            assertTrue(t.windup() >= AirClips.COUNTER_STRIKE_MIN_TICKS && t.windup() <= AirClips.COUNTER_STRIKE_MAX_TICKS, path);
        }
        for (String clip : AirClips.LIGHT_RELEASES) {
            assertTrue(AirClips.seconds(clip) < AirClips.LIGHT_RELEASE_MAX_SECONDS, clip);
        }
    }

    @Test
    void knownAirStrikesMatchTheShow() {
        assertEquals(3, AttackTimingTable.get("avatarbending:air_blast").orElseThrow().windup());
        assertEquals(4, AttackTimingTable.get("avatarbending:air_blast_kick").orElseThrow().windup());
        AttackTiming blades = AttackTimingTable.get("avatarbending:air_blades").orElseThrow();
        assertEquals(3, blades.windup());
        assertEquals(5, blades.recovery());
        assertEquals(5, blades.cancelAfter());
    }

    @Test
    void airLightAttacksAreGatedSoTheBufferAndCancelPointApply() {
        for (String path : new String[] {"air_blast", "air_blast_kick", "air_ball", "air_swipe", "air_swipe_redirect", "air_blades", "air_blades_staff"}) {
            assertTrue(AttackTimingTable.gatedFor("avatarbending:" + path).isPresent(), path);
        }
    }
}
