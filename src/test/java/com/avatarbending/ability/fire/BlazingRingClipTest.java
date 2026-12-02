package com.avatarbending.ability.fire;

import com.avatarbending.ability.Abilities;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Structural guards for Blazing Ring's three animation clips (the generic
 * {@code AbilityClipJsonTest} already proves each one exists and parses through playerAnimator's
 * loader). No Java mirror of the poses is kept, by instruction; this only pins the things that
 * silently drift: the windup/release seam, whole-tick keyframe times, the strike beats the ability
 * registers, that every release recovers to the neutral pose, and the one thing unique to the spin
 * kick: the full turn must END on a held 360 and never unwind.
 */
class BlazingRingClipTest {

    private static final String WINDUP = "blazing_ring_windup";
    private static final String RELEASE = "blazing_ring_release";
    private static final String SUN_RELEASE = "blazing_ring_sun_warrior_release";
    /** Copy of FireClipStyleTest.LOADER_EASES (other package): every name Easing.easeFromString maps. */
    private static final java.util.Set<String> LOADER_EASES = loaderEases();

    private static java.util.Set<String> loaderEases() {
        java.util.Set<String> out = new java.util.HashSet<>(java.util.Set.of("linear", "step"));
        for (String d : List.of("In", "Out", "InOut")) {
            for (String f : List.of("Sine", "Quad", "Cubic", "Quart", "Quint", "Expo", "Circ", "Back", "Elastic", "Bounce")) {
                out.add("ease" + d + f);
            }
        }
        return java.util.Set.copyOf(out);
    }

    private static JsonObject animation(String clip) throws IOException {
        try (InputStream in = BlazingRingClipTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + clip + ".json")) {
            assertNotNull(in, "missing clip " + clip);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return root.getAsJsonObject("animations").getAsJsonObject(clip);
        }
    }

    /** bone -> channel -> (time seconds -> vector), in time order. */
    private static Map<String, Map<String, TreeMap<Double, double[]>>> load(String clip) throws IOException {
        Map<String, Map<String, TreeMap<Double, double[]>>> out = new TreeMap<>();
        for (var bone : animation(clip).getAsJsonObject("bones").entrySet()) {
            Map<String, TreeMap<Double, double[]>> channels = new TreeMap<>();
            for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                TreeMap<Double, double[]> frames = new TreeMap<>();
                for (var key : channel.getValue().getAsJsonObject().entrySet()) {
                    var vec = key.getValue().getAsJsonObject().getAsJsonArray("vector");
                    double[] v = {vec.get(0).getAsDouble(), vec.get(1).getAsDouble(), vec.get(2).getAsDouble()};
                    frames.put(Double.parseDouble(key.getKey()), v);
                }
                channels.put(channel.getKey(), frames);
            }
            out.put(bone.getKey(), channels);
        }
        return out;
    }

    /** A float constant as the decimal the JSON writes (0.15f is not the double 0.15). */
    private static double seconds(float s) {
        return Double.parseDouble(Float.toString(s));
    }

    private static double length(String clip) throws IOException {
        return animation(clip).get("animation_length").getAsDouble();
    }

    @Test
    void bothReleasesStartExactlyWhereTheWindupEnds() throws IOException {
        var windup = load(WINDUP);
        for (String releaseName : List.of(RELEASE, SUN_RELEASE)) {
            var release = load(releaseName);
            for (var bone : windup.entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    double[] end = channel.getValue().lastEntry().getValue();
                    var relChannel = release.getOrDefault(bone.getKey(), Map.of()).get(channel.getKey());
                    assertNotNull(relChannel, releaseName + " must key " + bone.getKey() + "." + channel.getKey()
                            + " because the windup does (or the pose would snap at the seam)");
                    assertArrayEquals(end, relChannel.firstEntry().getValue(), 1e-9,
                            releaseName + " " + bone.getKey() + "." + channel.getKey()
                                    + " frame 0 must equal the windup's last frame");
                }
            }
        }
    }

    @Test
    void everyChannelIsKeyedFromTimeZeroOnWholeTicks() throws IOException {
        for (String clip : List.of(WINDUP, RELEASE, SUN_RELEASE)) {
            for (var bone : load(clip).entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    String at = clip + " " + bone.getKey() + "." + channel.getKey();
                    assertEquals(0.0, channel.getValue().firstKey(), 0.0, at + " must be keyed from t=0");
                    for (double t : channel.getValue().keySet()) {
                        assertEquals(Math.rint(t * 20.0), t * 20.0, 1e-6, at + " key " + t + " is not a whole tick");
                    }
                }
            }
        }
    }

    @Test
    void everyReleaseEndsInTheNeutralPoseAtItsLength() throws IOException {
        for (String clip : List.of(RELEASE, SUN_RELEASE)) {
            double length = length(clip);
            for (var bone : load(clip).entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    var last = channel.getValue().lastEntry();
                    String at = clip + " " + bone.getKey() + "." + channel.getKey();
                    assertEquals(length, last.getKey(), 1e-9, at + " last key must be the clip's end");
                    assertArrayEquals(new double[] {0, 0, 0}, last.getValue(), 0.0, at + " must recover to neutral");
                }
            }
        }
    }

    @Test
    void theStrikeBeatsAreRealKeyframesOfTheirClips() throws IOException {
        assertTrue(load(RELEASE).get("right_leg").get("rotation").containsKey(seconds(BlazingRing.STRIKE_SECONDS)),
                "the kick's registered strike beat must be a keyframe of the kicking leg (fully extended)");
        assertTrue(load(SUN_RELEASE).get("right_arm").get("rotation").containsKey(seconds(BlazingRing.SUN_STRIKE_SECONDS)),
                "the circle's registered strike beat must be a keyframe of the raised arm (it arrives overhead)");
    }

    @Test
    void theKickIsAFullTurnThatEndsHeldAtThreeSixtyAndNeverUnwinds() throws IOException {
        var spin = load(RELEASE).get("body").get("rotation");
        assertNotNull(spin, "the spin kick turns the whole body bone");
        double peak = 0;
        for (double[] v : spin.values()) peak = Math.max(peak, Math.abs(v[1]));
        assertEquals(360.0, peak, 0.0, "one full turn (FA-11 'spinning')");
        // The turn is keyed with a 'step' leaving key so that, once 360 is reached, the pose HOLDS
        // it (360 == 0 on screen) until the next whole tick: a linear key from 360 straight back to
        // 0 would play the whole turn in reverse.
        var raw = animation(RELEASE).getAsJsonObject("bones").getAsJsonObject("body")
                .getAsJsonObject("rotation");
        String peakKey = spin.entrySet().stream().filter(e -> Math.abs(e.getValue()[1]) == 360.0)
                .map(e -> e.getKey().toString()).findFirst().orElseThrow();
        // Keys are written like "0.35"; find it by value rather than by string formatting.
        String easing = null;
        for (var e : raw.entrySet()) {
            if (Math.abs(Double.parseDouble(e.getKey()) - Double.parseDouble(peakKey)) < 1e-9) {
                easing = e.getValue().getAsJsonObject().get("easing").getAsString();
            }
        }
        assertEquals("step", easing, "the 360 key must leave with a constant (step) ease");
    }

    @Test
    void theCircleLungesLowWithOneArmRaisedAndOneFlungOut() throws IOException {
        // FA-10: one arm raised overhead (pitch beyond -150), the other horizontal out to its side.
        var release = load(SUN_RELEASE);
        double[] raised = release.get("right_arm").get("rotation").get(seconds(BlazingRing.SUN_STRIKE_SECONDS));
        assertTrue(raised[0] < -150.0, "the raised arm goes overhead");
        double[] out = release.get("left_arm").get("rotation").get(seconds(BlazingRing.SUN_STRIKE_SECONDS));
        assertEquals(0.0, out[0], 0.0, "the other arm is level, not forward or back");
        assertTrue(Math.abs(out[2]) >= 85.0, "...and flung out to its side (roll near 90)");
        double[] body = release.get("body").get("position").get(seconds(BlazingRing.SUN_STRIKE_SECONDS));
        assertTrue(body[1] < -2.0, "a low lunge: the body is dropped");
        assertTrue(Math.abs(release.get("torso").get("rotation").get(seconds(BlazingRing.SUN_STRIKE_SECONDS))[1]) >= 35.0,
                "the torso turns toward the horizontal arm");
        assertEquals("easeOutExpo", easingAt(SUN_RELEASE, "right_leg", "rotation", 0.0), "the lunge snaps in");
        assertTrue(length(SUN_RELEASE) > seconds(BlazingRing.SUN_STRIKE_SECONDS) + 0.6,
                "the circle is held before recovering (long follow-through)");
    }

    private static String easingAt(String clip, String bone, String channel, double t) throws IOException {
        var raw = animation(clip).getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject(channel);
        for (var e : raw.entrySet()) {
            if (Math.abs(Double.parseDouble(e.getKey()) - t) < 1e-9) {
                var k = e.getValue().getAsJsonObject();
                return k.has("easing") ? k.get("easing").getAsString() : "linear";
            }
        }
        return "<no key at " + t + ">";
    }

    @Test
    void everyClipKeysTheHeadAndUsesOnlyEasesTheLoaderKnows() throws IOException {
        for (String clip : List.of(WINDUP, RELEASE, SUN_RELEASE)) {
            var head = load(clip).get("head");
            assertNotNull(head, clip + " keys the head (an offset on the look direction)");
            assertTrue(head.get("rotation").values().stream().anyMatch(v -> v[0] != 0 || v[1] != 0),
                    clip + ": the head moves");
            for (var bone : animation(clip).getAsJsonObject("bones").entrySet()) {
                for (var ch : bone.getValue().getAsJsonObject().entrySet()) {
                    for (var k : ch.getValue().getAsJsonObject().entrySet()) {
                        var kf = k.getValue().getAsJsonObject();
                        String e = kf.has("easing") ? kf.get("easing").getAsString() : "linear";
                        assertTrue(LOADER_EASES.contains(e),
                                clip + ": easing " + e + " is not one the loader knows");
                    }
                }
            }
        }
    }

    @Test
    void theWindupCoilsIntoALowCrouchStanceSittingOnTheSupportingLeg() throws IOException {
        var windup = load(WINDUP);
        assertTrue(length(WINDUP) >= 0.8, "long anticipation: the coil is not a snap");
        double[] sweep = windup.get("right_leg").get("rotation").lastEntry().getValue();
        double[] support = windup.get("left_leg").get("rotation").lastEntry().getValue();
        assertTrue(sweep[2] >= 40.0, "pu bu: the sweeping leg is stretched out to the side, roll " + sweep[2]);
        assertTrue(support[0] <= -40.0, "the body sits on the supporting leg, pitch " + support[0]);
        assertTrue(windup.get("body").get("position").lastEntry().getValue()[1] <= -3.5, "the body is dropped low");
        assertTrue(windup.get("torso").get("rotation").lastEntry().getValue()[1] >= 30.0,
                "the torso is coiled right-shoulder-back (JSON yaw +) before the sweep");
        // the coil is anticipated by a small counter-twist the other way
        assertTrue(windup.get("torso").get("rotation").values().stream().anyMatch(v -> v[1] < 0),
                "a counter-twist before the coil");
    }

    @Test
    void theSweepSnapsTheLegOutLowOnTheSupportingLegAndIsASignatureLengthMove() throws IOException {
        var release = load(RELEASE);
        double beat = seconds(BlazingRing.STRIKE_SECONDS);
        double[] sweep = release.get("right_leg").get("rotation").get(beat);
        assertTrue(sweep[2] >= 60.0, "the sweeping leg is fully out to the side at the beat, roll " + sweep[2]);
        assertTrue(release.get("left_leg").get("rotation").get(beat)[0] <= -50.0, "deep on the supporting leg");
        assertTrue(release.get("body").get("position").get(beat)[1] <= -5.0, "the body dropped onto the supporting leg");
        double yaw = release.get("body").get("rotation").get(beat)[1];
        assertTrue(yaw <= -90.0, "the spin is well under way at the beat (a FRONT sweep: JSON yaw -), was " + yaw);
        assertTrue(release.get("body").get("rotation").values().stream().noneMatch(v -> v[1] > 0),
                "one direction only, never unwinding");
        double[] right = release.get("right_arm").get("rotation").get(beat);
        double[] left = release.get("left_arm").get("rotation").get(beat);
        assertTrue(right[2] >= 80.0 && left[2] <= -55.0, "the arms are flung wide for the spin");
        assertTrue(release.get("torso").get("rotation").get(beat)[1] <= -35.0, "the coiled torso unwinds hard into the sweep (yaw 35-50 reads in game)");
        assertTrue(release.get("head").get("rotation").get(beat)[0] >= 15.0, "chin tucked into the sweep (head offsets under 15 do not read in game)");
        assertEquals("easeOutExpo", easingAt(RELEASE, "right_leg", "rotation", 0.3),
                "the kick snaps out of the chamber");
        double len = length(RELEASE);
        assertTrue(len >= 1.0 && len <= 2.5, "a signature move with its follow-through: 1-2.5 s, was " + len);
        // follow-through: it rises out of the sweep into a guard before recovering
        var lead = release.get("left_arm").get("rotation");
        assertTrue(lead.entrySet().stream().anyMatch(e -> e.getKey() > 0.6 && e.getKey() < len && e.getValue()[0] <= -70.0),
                "the follow-through rises into a guard, the lead palm forward");
    }

    @Test
    void theReleaseOpensWithAThreeTenthsSecondChamberBeforeTheSpinKick() throws IOException {
        var release = load(RELEASE);
        double chamber = 0.3, beat = seconds(BlazingRing.STRIKE_SECONDS);
        assertEquals(0.15, beat - chamber, 1e-9, "the snap out of the chamber is 3 ticks");
        double[] legStart = release.get("right_leg").get("rotation").firstEntry().getValue();
        double[] leg = release.get("right_leg").get("rotation").get(chamber);
        assertTrue(leg[0] <= -60.0 && legStart[0] > leg[0] + 40, "the sweeping leg is drawn up and tucked, pitch " + leg[0]);
        assertTrue(release.get("left_leg").get("rotation").get(chamber)[0]
                < release.get("left_leg").get("rotation").firstEntry().getValue()[0], "the weight sinks deeper onto the supporting leg");
        assertTrue(release.get("body").get("position").get(chamber)[1]
                < release.get("body").get("position").firstEntry().getValue()[1], "the body drops lower in the chamber");
        assertTrue(release.get("torso").get("rotation").get(chamber)[1]
                > release.get("torso").get("rotation").firstEntry().getValue()[1] + 10, "the torso winds further");
        assertTrue(release.get("head").get("rotation").get(chamber)[1]
                < release.get("head").get("rotation").firstEntry().getValue()[1] - 8, "the head turns first, leading the kick");
        assertEquals(0.0, release.get("body").get("rotation").get(chamber)[1], 1e-9, "the spin has not started in the chamber");
        assertEquals("easeOutExpo", easingAt(RELEASE, "torso", "rotation", chamber), "the torso snaps first");
    }

    @Test
    void theAbilityRegistersItsBeatsAndEveryClipAgainstTheRightIds() {
        Abilities.bootstrap();
        assertEquals(Math.round(BlazingRing.STRIKE_SECONDS * 20), Abilities.ANIMATIONS.strikeTicks(BlazingRing.ID));
        assertEquals(Math.round(BlazingRing.SUN_STRIKE_SECONDS * 20),
                Abilities.ANIMATIONS.strikeTicks(BlazingRingSunWarrior.ID));
        assertEquals(9, Abilities.ANIMATIONS.strikeTicks(BlazingRing.ID), "0.3 s chamber then a 3 tick snap");
        assertEquals(BlazingRing.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(BlazingRing.ID));
        assertEquals(6, Abilities.ANIMATIONS.strikeTicks(BlazingRingSunWarrior.ID), "a 0.3 s arm-sweep windup");
        assertEquals(BlazingRing.SUN_STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(BlazingRingSunWarrior.ID),
                "the circle is spawned (DelayedCasts) on the same beat the client releases its flare");

        var root = Abilities.ANIMATIONS.get(BlazingRing.ID).orElseThrow();
        assertEquals("avatarbending:" + WINDUP, root.windup());
        assertEquals("avatarbending:" + RELEASE, root.release());
        assertNull(root.loop(), "Blazing Ring does not charge: no hold clip");
        assertEquals("avatarbending:" + SUN_RELEASE, root.modifier(), "the family documents its circle pose");

        var sun = Abilities.ANIMATIONS.get(BlazingRingSunWarrior.ID).orElseThrow();
        assertEquals("avatarbending:" + SUN_RELEASE, sun.release(),
                "a circle cast's packet carries the VARIANT id, so it needs its own release binding");
        assertEquals("avatarbending:" + WINDUP, sun.windup());
    }
}
