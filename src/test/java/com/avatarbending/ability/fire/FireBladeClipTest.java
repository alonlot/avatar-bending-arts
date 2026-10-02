package com.avatarbending.ability.fire;

import com.avatarbending.ability.Abilities;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Structural guards for Fire Blade's three animation clips (the generic
 * {@code AbilityClipJsonTest} already proves each one exists and parses through playerAnimator's
 * loader). No Java mirror of the poses is kept, by instruction; this only pins the things that
 * silently drift: the windup/release seam, whole-tick keyframe times, the strike beat the
 * ability registers, and that every release recovers to the neutral pose.
 */
class FireBladeClipTest {

    private static final String WINDUP = "fire_blade_windup";
    private static final String RELEASE = "fire_blade_release";
    private static final String DISC_RELEASE = "fire_blade_disc_release";

    /** bone -> channel -> (time seconds -> vector), in time order. */
    private static Map<String, Map<String, TreeMap<Double, double[]>>> load(String clip) throws IOException {
        try (InputStream in = FireBladeClipTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + clip + ".json")) {
            assertNotNull(in, "missing clip " + clip);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject anim = root.getAsJsonObject("animations").getAsJsonObject(clip);
            Map<String, Map<String, TreeMap<Double, double[]>>> out = new TreeMap<>();
            for (var bone : anim.getAsJsonObject("bones").entrySet()) {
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
    }

    /** A float constant as the decimal the JSON writes (0.15f is not the double 0.15). */
    private static double seconds(float s) {
        return Double.parseDouble(Float.toString(s));
    }

    private static double length(String clip) throws IOException {
        try (InputStream in = FireBladeClipTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + clip + ".json")) {
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return root.getAsJsonObject("animations").getAsJsonObject(clip).get("animation_length").getAsDouble();
        }
    }

    @Test
    void bothReleasesStartExactlyWhereTheWindupEnds() throws IOException {
        var windup = load(WINDUP);
        for (String releaseName : List.of(RELEASE, DISC_RELEASE)) {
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
        for (String clip : List.of(WINDUP, RELEASE, DISC_RELEASE)) {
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
        for (String clip : List.of(RELEASE, DISC_RELEASE)) {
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
        assertTrue(load(RELEASE).get("right_arm").get("rotation").containsKey(seconds(FireBlade.STRIKE_SECONDS)),
                "the slash's registered strike beat must be a keyframe of the lead arm (the sharp stop)");
        assertTrue(load(DISC_RELEASE).get("right_arm").get("rotation").containsKey(seconds(FireBlade.DISC_THROW_BEAT_SECONDS)),
                "the throw beat must be a keyframe of the lead arm (full extension)");
        // The slash ends on a hold: the arm does not move between the strike and the recovery start.
        var arm = load(RELEASE).get("right_arm").get("rotation");
        assertArrayEquals(arm.get(seconds(FireBlade.STRIKE_SECONDS)), arm.get(0.3), 0.0,
                "a tight, sharp STOP: the arm holds the end of the crescent before it recovers");
    }

    @Test
    void theSlashSweepsAcrossTheBodyAndTheThrowReachesForward() throws IOException {
        // Rigid-arm reading of FA-2: the lead (right) arm goes from drawn back/low (positive pitch)
        // to raised (past horizontal, pitch < -90) and across the body (yaw < 0 = toward the left).
        double[] strike = load(RELEASE).get("right_arm").get("rotation").get(seconds(FireBlade.STRIKE_SECONDS));
        assertTrue(strike[0] < -90.0, "the slash ends with the arm raised above horizontal");
        assertTrue(strike[1] < 0.0, "...and swept across the body");
        // The disc throw is a forward reach: the arm is horizontal at the release beat.
        double[] throwPose = load(DISC_RELEASE).get("right_arm").get("rotation").get(seconds(FireBlade.DISC_THROW_BEAT_SECONDS));
        assertEquals(-90.0, throwPose[0], 1e-9, "the arm reaches straight forward as the disc leaves");
    }

    @Test
    void theAbilityRegistersItsBeatsAndEveryClipAgainstTheRightIds() {
        Abilities.bootstrap();
        assertEquals(Math.round(FireBlade.STRIKE_SECONDS * 20), Abilities.ANIMATIONS.strikeTicks(FireBlade.ID));
        assertEquals(Math.round(FireBlade.DISC_STRIKE_SECONDS * 20), Abilities.ANIMATIONS.strikeTicks(FireBladeDisc.ID));
        assertEquals(3, Abilities.ANIMATIONS.strikeTicks(FireBlade.ID));
        assertEquals(0, Abilities.ANIMATIONS.strikeTicks(FireBladeDisc.ID),
                "the disc is a server entity visible at once: its flourish is not delayed");
        assertEquals(2, Math.round(FireBlade.DISC_THROW_BEAT_SECONDS * 20), "the throw keyframe stays at tick 2");

        var root = Abilities.ANIMATIONS.get(FireBlade.ID).orElseThrow();
        assertEquals("avatarbending:" + WINDUP, root.windup());
        assertEquals("avatarbending:" + RELEASE, root.release());
        assertNull(root.loop(), "Fire Blade does not charge: no hold clip");
        assertEquals("avatarbending:" + DISC_RELEASE, root.modifier(), "the family documents its disc pose");

        var disc = Abilities.ANIMATIONS.get(FireBladeDisc.ID).orElseThrow();
        assertEquals("avatarbending:" + DISC_RELEASE, disc.release(),
                "a disc cast's packet carries the VARIANT id, so it needs its own release binding");
        assertEquals("avatarbending:" + WINDUP, disc.windup());
    }
}
