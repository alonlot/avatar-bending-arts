package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.primitive.AnimationClipSet;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AirClipsTest {
    @Test
    void everyTechniqueHasItsOwnClipSet() {
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            AnimationClipSet set = AirClips.of(e.id());
            assertNotNull(set.loop(), e.id() + " can be held, so it needs a loop clip");
        }
        assertEquals(AirTuning.ROSTER.size() + 5, AirClips.all().size(), "43 techniques + glide, flight, leap, seated-scooter and wall-kick poses");
        assertTrue(AirClips.all().containsKey(AirClips.GLIDE_POSE));
        assertTrue(AirClips.all().containsKey(AirClips.FLIGHT_POSE));
        assertThrows(IllegalArgumentException.class, () -> AirClips.of("avatarbending:fire_fists"));
    }

    @Test
    void variantsShareTheirFamilysWindupAndLoop() {
        // The client predicts the windup of the EQUIPPED family root (ChargePrediction); a variant
        // is only chosen at release, so its windup/loop must be the root's.
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            if (e.variant() == AbilityVariant.PRIMARY) continue;
            AnimationClipSet root = AirClips.of(e.family());
            assertEquals(root.windup(), AirClips.of(e.id()).windup(), e.id());
            assertEquals(root.loop(), AirClips.of(e.id()).loop(), e.id());
        }
    }

    @Test
    void sixtySixDistinctClipsAndEveryLoopingNameIsUsed() {
        assertEquals(70, AirClips.clipNames().size());
        for (String loop : AirClips.LOOPING) {
            assertTrue(AirClips.clipNames().contains("avatarbending:" + loop), loop + " is not used by any binding");
        }
        for (String clip : AirClips.clipNames()) assertTrue(clip.startsWith("avatarbending:air_"), clip);
    }

    @Test
    void everyLoopSlotIsALoopingClip() {
        for (AnimationClipSet s : AirClips.all().values())
            assertTrue(AirClips.LOOPING.contains(strip(s.loop())), s.loop() + " sits in a loop slot");
    }

    @Test
    void breathOfWindWindupIsTheRaisedArmsInhale() {
        // R4B-BREATH-ARMS: the pose reference (AA-7) overrides the spec's "zero arm motion".
        assertEquals("avatarbending:air_breath_windup", AirClips.of("avatarbending:breath_of_wind").windup());
    }

    @Test
    void theGlidePoseReusesTheGliderClipAlreadyShipped() {
        // 4A Task 11 ships air_glider_glide (GliderClipTest); a second glide clip would drift from it.
        assertEquals("avatarbending:air_glider_glide", AirClips.of(AirClips.GLIDE_POSE).loop());
    }

    @Test
    void everyClipHasALengthInsideTheAnimationBar() {
        // LANE_RULES quality bar / drift P7: long anticipation (windups), 1-2.5 s signature releases
        // with follow-through, loops long enough to read as a cycle.
        Set<String> windups = new HashSet<>();
        Set<String> releases = new HashSet<>();
        for (AnimationClipSet s : AirClips.all().values()) {
            windups.add(strip(s.windup()));
            releases.add(strip(s.release()));
        }
        assertEquals(AirClips.clipNames().size(), AirClips.SECONDS.size(), "one length per clip, no strays");
        for (String clip : AirClips.clipNames()) {
            String name = strip(clip);
            float sec = AirClips.seconds(clip);
            assertEquals(Math.round(sec * 20f), sec * 20f, 1e-4f, name + " must be whole ticks");
            if (AirClips.LOOPING.contains(name)) {
                assertTrue(sec >= AirClips.LOOP_MIN_SECONDS && sec <= AirClips.MAX_SECONDS, name + " loop " + sec);
            } else if (AirClips.LIGHT_RELEASES.contains(name)) {
                assertTrue(sec < AirClips.LIGHT_RELEASE_MAX_SECONDS && sec >= 0.6f, name + " light release " + sec);
            } else if (releases.contains(name)) {
                assertTrue(sec >= AirClips.RELEASE_MIN_SECONDS && sec <= AirClips.MAX_SECONDS, name + " release " + sec);
            } else {
                assertTrue(windups.contains(name), name);
                assertTrue(sec >= AirClips.WINDUP_MIN_SECONDS && sec <= AirClips.WINDUP_MAX_SECONDS, name + " windup " + sec);
            }
        }
        assertThrows(IllegalArgumentException.class, () -> AirClips.seconds("avatarbending:air_nope"));
    }

    @Test
    void theSignatureMovesUseTheLongEndOfTheBar() {
        // The spec's showpieces: the cocoon's jumping spin, the explosion of air, returning wind's
        // stop-dead, the wake's double-palm thrust, the tornado's jumping roundhouse.
        for (String id : new String[] {"air_shield_cocoon", "air_bomb_explosion", "directed_funnel_returning",
                "concussive_wake", "tornado"}) {
            float sec = AirClips.seconds(AirClips.of(AirTuning.NS + id).release());
            assertTrue(sec >= 1.6f, id + " release is only " + sec + " s");
        }
    }

    @Test
    void everyReleaseClipHasAStrikeOnAWholeTickBeforeItsFollowThrough() {
        // R-AIR-STRIKE: the effect lands on the strike keyframe, never at 0 and never late in the clip.
        Set<String> releases = new HashSet<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) releases.add(strip(AirClips.of(e.id()).release()));
        assertEquals(releases, AirClips.STRIKES.keySet(), "exactly the release-slot clips carry a strike");
        for (String clip : releases) {
            float strike = AirClips.strikeSeconds(clip);
            float length = AirClips.seconds(clip);
            assertTrue(strike > 0f, clip + " strike must be > 0 (R-AIR-STRIKE)");
            assertTrue(strike <= length * AirClips.STRIKE_MAX_FRACTION, clip + " strike " + strike + " of " + length);
            assertEquals(Math.round(strike * 20f), strike * 20f, 1e-4f, clip + " strike is not a whole tick");
        }
        assertEquals(0.2f, AirClips.strikeSeconds("avatarbending:air_blast_kick_release"));
        assertThrows(IllegalArgumentException.class, () -> AirClips.strikeSeconds("air_blast_windup"));
    }

    @Test
    void theCountersLandTwoToFourTicksAfterTheInput() {
        // fight feel 2.4: swipe redirect, stunning stance and aircupressure catch strike 3 ticks after the input
        for (String clip : new String[] {"air_swipe_redirect_release", "air_shield_stance_release", "air_acu_catch_release"}) {
            int ticks = Math.round(AirClips.strikeSeconds("avatarbending:" + clip) * 20f);
            assertTrue(ticks >= AirClips.COUNTER_STRIKE_MIN_TICKS && ticks <= AirClips.COUNTER_STRIKE_MAX_TICKS, clip + " strikes at " + ticks);
        }
    }

    @Test
    void everyLightReleaseIsUnderOneSecond() {
        for (String clip : AirClips.LIGHT_RELEASES) {
            assertTrue(AirClips.seconds("avatarbending:" + clip) < 1.0f, clip);
            assertTrue(AirClips.clipNames().contains("avatarbending:" + clip), clip + " is bound");
        }
    }

    private static String strip(String clip) {
        assertTrue(clip.startsWith("avatarbending:"), clip);
        return clip.substring("avatarbending:".length());
    }
}
