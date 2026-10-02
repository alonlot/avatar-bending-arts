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
 * Hand-authored Fire Stream clips (Plan 1D task 6; pose reference section 5.2 row 2): the three
 * clips must join up (the generic {@link AbilityClipJsonTest} only proves they parse), keep the
 * rig's rules (rigid limbs, soles on the ground, shoulders carried by the torso) and read as the
 * pose they cite. Reads the JSON directly; there is deliberately no Java mirror of the pose.
 */
class FireStreamClipTest {

    private static final String WINDUP = "fire_stream_windup";
    private static final String LOOP = "fire_stream_charge_loop";
    private static final String RELEASE = "fire_stream_release";
    private static final List<String> BONES =
            List.of("right_arm", "left_arm", "torso", "right_leg", "left_leg", "body");
    private static final Set<String> KNOWN_EASES = Set.of("easeOutQuad", "easeInQuad", "easeInOutQuad", "linear");
    private static final double EPS = 1e-6;

    /** One parsed clip: bone -> channel -> time (seconds, sorted) -> {vector, easing}. */
    private record Clip(String name, double length, boolean loop, Map<String, Map<String, TreeMap<Double, Key>>> bones) {
        double[] first(String bone, String channel) { return bones.get(bone).get(channel).firstEntry().getValue().v; }
        double[] last(String bone, String channel) { return bones.get(bone).get(channel).lastEntry().getValue().v; }
    }

    private record Key(double[] v, String easing) {}

    private static Clip load(String name) throws Exception {
        String path = "/assets/avatarbending/player_animation/" + name + ".json";
        try (InputStream in = FireStreamClipTest.class.getResourceAsStream(path)) {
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

    private static void assertSameVector(double[] expected, double[] actual, String what) {
        assertArrayEquals(expected, actual, EPS, what);
    }

    @Test
    void theClipsJoinUpWindupToHoldToRelease() throws Exception {
        Clip windup = load(WINDUP), loop = load(LOOP), release = load(RELEASE);
        for (String bone : BONES) {
            for (String channel : windup.bones.get(bone).keySet()) {
                assertTrue(loop.bones.get(bone).containsKey(channel), "loop keys " + bone + "." + channel);
                assertTrue(release.bones.get(bone).containsKey(channel), "release keys " + bone + "." + channel);
                double[] hold = windup.last(bone, channel);
                assertSameVector(hold, loop.first(bone, channel), "windup end == loop start for " + bone + "." + channel);
                assertSameVector(hold, release.first(bone, channel),
                        "windup end == release start for " + bone + "." + channel);
            }
        }
    }

    @Test
    void theHoldLoopsSeamlessly() throws Exception {
        Clip loop = load(LOOP);
        assertTrue(loop.loop, "the charge hold must loop");
        assertEquals(1.0, loop.length, EPS);
        for (String bone : BONES) {
            for (String channel : loop.bones.get(bone).keySet()) {
                assertSameVector(loop.first(bone, channel), loop.last(bone, channel),
                        "loop end == loop start for " + bone + "." + channel);
                assertEquals(loop.length, loop.bones.get(bone).get(channel).lastKey(), EPS,
                        "the loop's last key sits on its length: " + bone + "." + channel);
            }
        }
    }

    @Test
    void windupAndReleaseAreOneShotsAndReleaseEndsAtTheVanillaPose() throws Exception {
        Clip windup = load(WINDUP), release = load(RELEASE);
        assertFalse(windup.loop);
        assertFalse(release.loop);
        for (String bone : BONES) {
            for (String channel : release.bones.get(bone).keySet()) {
                assertSameVector(new double[] {0, 0, 0}, release.last(bone, channel),
                        "the recovery returns " + bone + "." + channel + " to neutral");
            }
        }
    }

    @Test
    void everyChannelIsKeyedFromTimeZeroAndEveryEaseIsOneThePlayerLoaderKnows() throws Exception {
        for (String name : List.of(WINDUP, LOOP, RELEASE)) {
            Clip clip = load(name);
            for (String bone : BONES) {
                assertTrue(clip.bones.containsKey(bone), name + " keys " + bone);
                for (var channel : clip.bones.get(bone).entrySet()) {
                    TreeMap<Double, Key> keys = channel.getValue();
                    assertEquals(0.0, keys.firstKey(), EPS, name + "." + bone + "." + channel.getKey() + " keyed from t=0");
                    assertTrue(keys.lastKey() <= clip.length + EPS, "no key past the clip length");
                    for (Key k : keys.values()) {
                        if (k.easing != null) assertTrue(KNOWN_EASES.contains(k.easing), "ease " + k.easing);
                    }
                    // Whole-tick times: playerAnimator truncates seconds*20 to an int.
                    for (double t : keys.keySet()) {
                        assertEquals(Math.round(t * 20), t * 20, 1e-6, "whole-tick time " + t + " in " + name);
                    }
                }
            }
        }
    }

    @Test
    void theRigIsRigidAndTheSolesStayOnTheGround() throws Exception {
        for (String name : List.of(WINDUP, LOOP, RELEASE)) {
            Clip clip = load(name);
            for (var bone : clip.bones.entrySet()) {
                for (String channel : bone.getValue().keySet()) {
                    assertTrue(channel.equals("rotation") || channel.equals("position"),
                            "no bend or other channel: " + channel);
                }
            }
            // A leg swung by a pitch lifts its sole by 12*(1-cos a) px; the body must drop by that much.
            for (double t : clip.bones.get("body").get("position").keySet()) {
                double rightLeg = rotationAt(clip, "right_leg", t)[0], leftLeg = rotationAt(clip, "left_leg", t)[0];
                double lift = 12 * (1 - Math.cos(Math.toRadians(Math.max(Math.abs(rightLeg), Math.abs(leftLeg)))));
                double bodyY = clip.bones.get("body").get("position").get(t).v[1];
                assertEquals(-lift, bodyY, 0.1, name + " t=" + t + ": body drop must equal the sole lift");
            }
        }
    }

    /** The rotation keyed at exactly time {@code t}, or the linear value between the neighbours. */
    private static double[] rotationAt(Clip clip, String bone, double t) {
        TreeMap<Double, Key> keys = clip.bones.get(bone).get("rotation");
        Key exact = keys.get(t);
        if (exact != null) return exact.v;
        var lo = keys.floorEntry(t);
        var hi = keys.ceilingEntry(t);
        double f = (t - lo.getKey()) / (hi.getKey() - lo.getKey());
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) out[i] = lo.getValue().v[i] + (hi.getValue().v[i] - lo.getValue().v[i]) * f;
        return out;
    }

    @Test
    void theShouldersAreCarriedByTheTorsoYawAtEveryKeyframe() throws Exception {
        for (String name : List.of(WINDUP, LOOP, RELEASE)) {
            Clip clip = load(name);
            for (var entry : clip.bones.get("right_arm").get("position").entrySet()) {
                double t = entry.getKey();
                double yawJson = rotationAt(clip, "torso", t)[1]; // JSON torso Y = body.yRot = -torsoYaw
                double theta = Math.toRadians(yawJson);
                double dx = 5 - 5 * Math.cos(theta), dz = 5 * Math.sin(theta);
                assertEquals(dx, entry.getValue().v[0], 1e-4, name + " right shoulder x at t=" + t);
                assertEquals(dz, entry.getValue().v[2], 1e-4, name + " right shoulder z at t=" + t);
                double[] left = clip.bones.get("left_arm").get("position").get(t).v;
                assertEquals(-dx, left[0], 1e-4, name + " left shoulder x at t=" + t);
                assertEquals(-dz, left[2], 1e-4, name + " left shoulder z at t=" + t);
            }
        }
    }

    @Test
    void theHoldIsFa15AndTheReleaseIsTheDd4ArmLine() throws Exception {
        Clip windup = load(WINDUP), release = load(RELEASE);

        // FA-15 / DD-7: lead (right) arm extended forward at about shoulder height with the palm open
        // (no corkscrew roll), rear arm swept back, torso turned so the lead shoulder is forward
        // (JSON torso Y negative), a low lunge with the lead leg forward (negative pitch).
        double[] hold = windup.last("right_arm", "rotation");
        assertTrue(hold[0] <= -70 && hold[0] >= -90, "lead arm forward near horizontal, pitch " + hold[0]);
        assertTrue(Math.abs(hold[2]) <= 5, "open palm, no corkscrew roll");
        assertTrue(windup.last("left_arm", "rotation")[0] > 0, "rear arm swept back");
        assertTrue(windup.last("torso", "rotation")[1] < 0, "lead shoulder forward");
        assertTrue(windup.last("right_leg", "rotation")[0] < 0 && windup.last("left_leg", "rotation")[0] > 0,
                "lead leg forward, rear leg back");
        assertTrue(windup.last("body", "position")[1] < 0, "a low stance");

        // DD-4: at the strike both arms lie in one horizontal line - lead forward (-90), rear out
        // along the shoulder line (roll -90 for the left arm: outward).
        Key strike = release.bones.get("right_arm").get("rotation").get(0.1);
        assertNotNull(strike, "the full-extension key sits on 0.1 s");
        assertSameVector(new double[] {-90, 0, 0}, strike.v, "lead arm fully extended");
        assertSameVector(new double[] {0, 0, -90}, release.bones.get("left_arm").get("rotation").get(0.1).v,
                "rear arm out along the shoulder line");
        // "Steady forward pressure": the pose is held, not snapped back at once.
        assertSameVector(strike.v, release.bones.get("right_arm").get("rotation").get(0.35).v, "the line is held");
    }
}
