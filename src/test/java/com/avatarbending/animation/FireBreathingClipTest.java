package com.avatarbending.animation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Hand-authored Fire Breathing clips (Plan 1D task 15; pose reference FA-17, section 5.2 row 11):
 * the five clips must join up (the generic {@link AbilityClipJsonTest} only proves they parse), keep
 * the ability's defining rule - ZERO ARM MOTION, so it still works with bound arms - and read as the
 * pose they cite: an inhale (the torso arched slightly back, standing in for the head the rig cannot
 * key), then an exhale snapping the torso forward (the head driving forward). Reads the JSON
 * directly; there is deliberately no Java mirror of the pose.
 */
class FireBreathingClipTest {

    private static final String WINDUP = "fire_breathing_windup";
    private static final String LOOP = "fire_breathing_charge_loop";
    private static final String RELEASE = "fire_breathing_release";
    private static final String WALL = "fire_breathing_wall_release";
    private static final String SMOKE = "fire_breathing_smoke_release";
    private static final List<String> ALL = List.of(WINDUP, LOOP, RELEASE, WALL, SMOKE);
    private static final List<String> RELEASES = List.of(RELEASE, WALL, SMOKE);
    private static final Set<String> KNOWN_EASES = Set.of("easeOutQuad", "easeInQuad", "easeInOutQuad", "linear");
    private static final double EPS = 1e-6;

    private record Key(double[] v, String easing) {}

    /** One parsed clip: bone -> channel -> time (seconds, sorted) -> {vector, easing}. */
    private record Clip(String name, double length, boolean loop, Map<String, Map<String, TreeMap<Double, Key>>> bones) {
        TreeMap<Double, Key> track(String bone, String channel) { return bones.get(bone).get(channel); }
        double[] first(String bone) { return track(bone, "rotation").firstEntry().getValue().v; }
        double[] last(String bone) { return track(bone, "rotation").lastEntry().getValue().v; }
        double peak(String bone) {
            double peak = 0;
            for (Key k : track(bone, "rotation").values()) peak = Math.max(peak, k.v[0]);
            return peak;
        }
        /** Seconds the torso stays within 20 percent of its peak pitch (the held part of the exhale). */
        double heldSeconds() {
            double peak = peak("torso"), held = 0;
            var entries = track("torso", "rotation").entrySet().stream().toList();
            for (int i = 0; i + 1 < entries.size(); i++) {
                var a = entries.get(i);
                var b = entries.get(i + 1);
                if (a.getValue().v[0] >= peak * 0.8 && b.getValue().v[0] >= peak * 0.8) held += b.getKey() - a.getKey();
            }
            return held;
        }
    }

    private static Clip load(String name) throws Exception {
        String path = "/assets/avatarbending/player_animation/" + name + ".json";
        try (InputStream in = FireBreathingClipTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject anim = root.getAsJsonObject("animations").getAsJsonObject(name);
            Map<String, Map<String, TreeMap<Double, Key>>> bones = new TreeMap<>();
            for (var bone : anim.getAsJsonObject("bones").entrySet()) {
                Map<String, TreeMap<Double, Key>> channels = new TreeMap<>();
                for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                    TreeMap<Double, Key> keys = new TreeMap<>();
                    for (var k : channel.getValue().getAsJsonObject().entrySet()) {
                        JsonObject kf = k.getValue().getAsJsonObject();
                        var arr = kf.getAsJsonArray("vector");
                        double[] v = {arr.get(0).getAsDouble(), arr.get(1).getAsDouble(), arr.get(2).getAsDouble()};
                        String easing = kf.has("easing") ? kf.get("easing").getAsString() : null;
                        keys.put(Double.parseDouble(k.getKey()), new Key(v, easing));
                    }
                    channels.put(channel.getKey(), keys);
                }
                bones.put(bone.getKey(), channels);
            }
            return new Clip(name, anim.get("animation_length").getAsDouble(), anim.get("loop").getAsBoolean(), bones);
        }
    }

    @Test
    void theInhaleHoldAndEveryExhaleJoinUpPoseForPose() throws Exception {
        Clip windup = load(WINDUP);
        for (String next : List.of(LOOP, RELEASE, WALL, SMOKE)) {
            Clip clip = load(next);
            for (String bone : List.of("right_arm", "left_arm", "torso")) {
                assertArrayEquals(windup.last(bone), clip.first(bone), EPS, "windup end == " + next + " start for " + bone);
            }
        }
    }

    @Test
    void theHoldLoopsSeamlessly() throws Exception {
        Clip loop = load(LOOP);
        assertTrue(loop.loop, "the charge hold must loop");
        assertEquals(1.0, loop.length, EPS);
        for (String bone : List.of("right_arm", "left_arm", "torso")) {
            assertArrayEquals(loop.first(bone), loop.last(bone), EPS, "loop end == loop start for " + bone);
            assertEquals(loop.length, loop.track(bone, "rotation").lastKey(), EPS, "the loop's last key sits on its length: " + bone);
        }
    }

    @Test
    void theWindupAndExhalesAreOneShotsAndEveryExhaleEndsAtTheVanillaPoseAtItsLength() throws Exception {
        assertFalse(load(WINDUP).loop);
        for (String name : RELEASES) {
            Clip release = load(name);
            assertFalse(release.loop, name + " is a one-shot");
            for (String bone : List.of("right_arm", "left_arm", "torso")) {
                assertEquals(release.length, release.track(bone, "rotation").lastKey(), EPS,
                        name + " " + bone + " last key is the clip's end");
                assertArrayEquals(new double[] {0, 0, 0}, release.last(bone), 0.0, name + ": the recovery returns " + bone + " to neutral");
            }
        }
    }

    @Test
    void everyChannelIsKeyedFromTimeZeroOnWholeTicksWithEasesThePlayerLoaderKnows() throws Exception {
        for (String name : ALL) {
            Clip clip = load(name);
            for (var bone : clip.bones.entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    TreeMap<Double, Key> keys = channel.getValue();
                    assertEquals(0.0, keys.firstKey(), EPS, name + "." + bone.getKey() + "." + channel.getKey() + " keyed from t=0");
                    assertTrue(keys.lastKey() <= clip.length + EPS, "no key past the clip length");
                    for (Key k : keys.values()) {
                        if (k.easing != null) assertTrue(KNOWN_EASES.contains(k.easing), "ease " + k.easing);
                    }
                    for (double t : keys.keySet()) {
                        assertEquals(Math.round(t * 20), t * 20, 1e-6, "whole-tick time " + t + " in " + name);
                    }
                }
            }
        }
    }

    @Test
    void theArmsNeverMoveInAnyClipBecauseTheAbilityNeedsNoArmsAtAll() throws Exception {
        for (String name : ALL) {
            Clip clip = load(name);
            for (String arm : List.of("right_arm", "left_arm")) {
                assertEquals(Set.of("rotation"), clip.bones.get(arm).keySet(), name + " " + arm + ": no position or other channel");
                for (var key : clip.track(arm, "rotation").entrySet()) {
                    assertArrayEquals(new double[] {0, 0, 0}, key.getValue().v, 0.0,
                            name + " " + arm + " at " + key.getKey() + ": the arms stay at rest (zero arm motion)");
                }
            }
        }
    }

    @Test
    void onlyTheArmsAndTheTorsoAreKeyedAndTheTorsoOnlyPitches() throws Exception {
        for (String name : ALL) {
            Clip clip = load(name);
            assertEquals(Set.of("right_arm", "left_arm", "torso"), clip.bones.keySet(),
                    name + ": the legs and body stay vanilla so the caster can still walk and look");
            assertEquals(Set.of("rotation"), clip.bones.get("torso").keySet(), name + ": torso has no position or bend");
            for (var key : clip.track("torso", "rotation").entrySet()) {
                assertEquals(0.0, key.getValue().v[1], 0.0, name + ": no torso yaw at " + key.getKey());
                assertEquals(0.0, key.getValue().v[2], 0.0, name + ": no torso roll at " + key.getKey());
            }
        }
    }

    @Test
    void theInhaleArchesTheTorsoBackAndTheExhaleSnapsItForward() throws Exception {
        // JSON torso X is vanilla body.xRot: positive = the forward hunch (vanilla sneaking uses +0.5 rad),
        // negative = arched back. FA-17: the head drives forward on the exhale.
        for (String name : List.of(WINDUP, LOOP)) {
            Clip clip = load(name);
            for (var key : clip.track("torso", "rotation").entrySet()) {
                if (key.getKey() == 0.0 && name.equals(WINDUP)) continue; // the neutral start of the inhale
                assertTrue(key.getValue().v[0] < 0, name + " at " + key.getKey() + ": the inhale arches back, got " + key.getValue().v[0]);
            }
        }
        for (String name : RELEASES) {
            Clip clip = load(name);
            assertTrue(clip.peak("torso") >= 6, name + " must still drive the torso forward, peak " + clip.peak("torso"));
            double snapTime = 0.1; // the explosive part: backward arch to the peak in two ticks
            assertEquals(snapTime, clip.track("torso", "rotation").higherKey(0.0), EPS, name + ": the exhale snaps within two ticks");
            assertTrue(clip.track("torso", "rotation").get(snapTime).v[0] >= clip.peak("torso") - 5, name + ": the peak is reached by the snap");
        }
    }

    @Test
    void theTorsoHunchStaysSmallBecauseTheReferenceIsOnlyAHeadDrive() throws Exception {
        // FA-17 shows a face close-up: no body lean at all. The torso stands in for the head, so its
        // forward peak is capped (cone 14, wall 18, smoke 8 degrees) - more reads as a bow, not a breath.
        assertTrue(load(RELEASE).peak("torso") <= 14.0 + EPS, "cone peak " + load(RELEASE).peak("torso"));
        assertTrue(load(WALL).peak("torso") <= 18.0 + EPS, "wall peak " + load(WALL).peak("torso"));
        assertTrue(load(SMOKE).peak("torso") <= 8.0 + EPS, "smoke peak " + load(SMOKE).peak("torso"));
        for (String name : RELEASES) {
            for (var key : load(name).track("torso", "rotation").entrySet()) {
                assertTrue(key.getValue().v[0] <= 18.0 + EPS, name + " at " + key.getKey() + ": never past 18 degrees forward");
            }
        }
    }

    @Test
    void theWallIsDrivenHarderAndHeldLongerThanTheConeAndTheSmokeIsSofterAndShorter() throws Exception {
        Clip cone = load(RELEASE), wall = load(WALL), smoke = load(SMOKE);
        assertTrue(wall.peak("torso") > cone.peak("torso"));
        assertTrue(cone.peak("torso") > smoke.peak("torso"));
        assertTrue(wall.length > cone.length && cone.length > smoke.length);
        assertTrue(wall.heldSeconds() > cone.heldSeconds() && cone.heldSeconds() > smoke.heldSeconds(),
                "the exhale is held as long as the breath lasts: wall " + wall.heldSeconds() + " cone "
                        + cone.heldSeconds() + " smoke " + smoke.heldSeconds());
    }
}
