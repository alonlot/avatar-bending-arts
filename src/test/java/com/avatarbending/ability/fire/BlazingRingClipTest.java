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
    }

    @Test
    void theAbilityRegistersItsBeatsAndEveryClipAgainstTheRightIds() {
        Abilities.bootstrap();
        assertEquals(Math.round(BlazingRing.STRIKE_SECONDS * 20), Abilities.ANIMATIONS.strikeTicks(BlazingRing.ID));
        assertEquals(Math.round(BlazingRing.SUN_STRIKE_SECONDS * 20),
                Abilities.ANIMATIONS.strikeTicks(BlazingRingSunWarrior.ID));
        assertEquals(3, Abilities.ANIMATIONS.strikeTicks(BlazingRing.ID));
        assertEquals(4, Abilities.ANIMATIONS.strikeTicks(BlazingRingSunWarrior.ID));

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
