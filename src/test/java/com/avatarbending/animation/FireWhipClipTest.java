package com.avatarbending.animation;

import com.avatarbending.ability.fire.FireWhipCurve;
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
 * Hand-authored Fire Whip clips (Plan 1D task 10; pose reference FA-2, section 5.2 row 6): the
 * four clips must join up (the generic {@link AbilityClipJsonTest} only proves they parse), keep
 * the rig's rules (rigid limbs, soles on the ground, shoulders carried by the torso) and read as the
 * pose they cite. Reads the JSON directly; there is deliberately no Java mirror of the pose.
 */
class FireWhipClipTest {

    private static final String WINDUP = "fire_whip_windup";
    private static final String LOOP = "fire_whip_charge_loop";
    private static final String RELEASE = "fire_whip_release";
    private static final String BARRAGE = "fire_whip_barrage_release";
    private static final List<String> BONES =
            List.of("right_arm", "left_arm", "torso", "right_leg", "left_leg", "body");
    private static final Set<String> KNOWN_EASES = Set.of("easeOutQuad", "easeInQuad", "easeInOutQuad", "linear");
    private static final double EPS = 1e-6;

    private record Key(double[] v, String easing) {}

    /** One parsed clip: bone -> channel -> time (seconds, sorted) -> {vector, easing}. */
    private record Clip(String name, double length, boolean loop, Map<String, Map<String, TreeMap<Double, Key>>> bones) {
        double[] first(String bone, String channel) { return bones.get(bone).get(channel).firstEntry().getValue().v; }
        double[] last(String bone, String channel) { return bones.get(bone).get(channel).lastEntry().getValue().v; }
        double[] at(String bone, String channel, double t) { return bones.get(bone).get(channel).get(t).v; }
    }

    private static Clip load(String name) throws Exception {
        String path = "/assets/avatarbending/player_animation/" + name + ".json";
        try (InputStream in = FireWhipClipTest.class.getResourceAsStream(path)) {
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

    /** A tick count as the seconds the JSON writes it. */
    private static double seconds(int ticks) {
        return Double.parseDouble(Double.toString(ticks / 20.0));
    }

    @Test
    void theWindupHoldAndBothReleasesJoinUpPoseForPose() throws Exception {
        Clip windup = load(WINDUP), loop = load(LOOP), release = load(RELEASE), barrage = load(BARRAGE);
        for (String bone : BONES) {
            for (String channel : windup.bones.get(bone).keySet()) {
                double[] hold = windup.last(bone, channel);
                for (Clip next : List.of(loop, release, barrage)) {
                    assertTrue(next.bones.get(bone).containsKey(channel), next.name + " keys " + bone + "." + channel);
                    assertArrayEquals(hold, next.first(bone, channel), EPS,
                            "windup end == " + next.name + " start for " + bone + "." + channel);
                }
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
                assertArrayEquals(loop.first(bone, channel), loop.last(bone, channel), EPS,
                        "loop end == loop start for " + bone + "." + channel);
                assertEquals(loop.length, loop.bones.get(bone).get(channel).lastKey(), EPS,
                        "the loop's last key sits on its length: " + bone + "." + channel);
            }
        }
    }

    @Test
    void windupAndReleasesAreOneShotsAndEveryReleaseEndsAtTheVanillaPoseAtItsLength() throws Exception {
        assertFalse(load(WINDUP).loop);
        for (String name : List.of(RELEASE, BARRAGE)) {
            Clip release = load(name);
            assertFalse(release.loop, name + " is a one-shot");
            for (String bone : BONES) {
                for (String channel : release.bones.get(bone).keySet()) {
                    assertEquals(release.length, release.bones.get(bone).get(channel).lastKey(), EPS,
                            name + " " + bone + "." + channel + " last key is the clip's end");
                    assertArrayEquals(new double[] {0, 0, 0}, release.last(bone, channel), 0.0,
                            name + ": the recovery returns " + bone + "." + channel + " to neutral");
                }
            }
        }
    }

    @Test
    void everyChannelIsKeyedFromTimeZeroOnWholeTicksWithEasesThePlayerLoaderKnows() throws Exception {
        for (String name : List.of(WINDUP, LOOP, RELEASE, BARRAGE)) {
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
                    for (double t : keys.keySet()) {
                        assertEquals(Math.round(t * 20), t * 20, 1e-6, "whole-tick time " + t + " in " + name);
                    }
                }
            }
        }
    }

    /** The rotation at time {@code t}: the exact key, or the linear value between the neighbours. */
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
    void theRigIsRigidAndTheSolesStayOnTheGround() throws Exception {
        for (String name : List.of(WINDUP, LOOP, RELEASE, BARRAGE)) {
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

    @Test
    void theShouldersAreCarriedByTheTorsoYawAtEveryKeyframe() throws Exception {
        for (String name : List.of(WINDUP, LOOP, RELEASE, BARRAGE)) {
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
    void theHoldDrawsTheLeadArmBackWithTheTorsoWoundAndTheRearFistRaisedAtTheHead() throws Exception {
        for (String name : List.of(WINDUP, LOOP)) {
            Clip clip = name.equals(WINDUP) ? load(WINDUP) : load(LOOP);
            // FA-2's windup: the lead (right) arm is drawn back (positive pitch = swung back) ready to
            // sweep through; the torso is wound back (JSON torso Y positive = right shoulder back); the
            // rear (left) fist is raised high at the head (pitch well past horizontal, rolled outward).
            double[] lead = clip.last("right_arm", "rotation");
            assertTrue(lead[0] > 30, name + ": the lead arm is drawn back, pitch " + lead[0]);
            assertTrue(clip.last("torso", "rotation")[1] > 20, name + ": the torso is wound back");
            double[] rear = clip.last("left_arm", "rotation");
            assertTrue(rear[0] < -90, name + ": the rear fist is raised above horizontal, pitch " + rear[0]);
            assertTrue(rear[2] < 0, name + ": and rolled outward (left limbs negative)");
            // A deep lunge: both legs swung, one forward one back, and the body lowered.
            assertTrue(clip.last("right_leg", "rotation")[0] > 0 && clip.last("left_leg", "rotation")[0] < 0);
            assertTrue(clip.last("body", "position")[1] < -1.0, name + ": the body is lowered into the lunge");
        }
    }

    @Test
    void theLashReleaseSweepsTheLeadArmLowToHighAcrossTheBodyAndTheTorsoFollowsThrough() throws Exception {
        Clip release = load(RELEASE);
        double strike = seconds(FireWhipCurve.EXTEND_TICKS);
        assertTrue(release.bones.get("right_arm").get("rotation").containsKey(strike),
                "the lead arm has a keyframe at the tick the lash reaches full length (" + strike + " s)");

        // FA-2: "lead arm swung low and across with a big crescent sweeping from low to high".
        double[] startArm = release.first("right_arm", "rotation");
        double[] low = release.at("right_arm", "rotation", 0.1);
        double[] strikeArm = release.at("right_arm", "rotation", strike);
        assertTrue(startArm[0] > 0, "starts drawn back");
        assertTrue(low[0] < 0 && low[0] > -90, "passes through low-forward, pitch " + low[0]);
        assertTrue(strikeArm[0] < -90, "ends the sweep raised above horizontal, pitch " + strikeArm[0]);
        assertTrue(strikeArm[1] < 0, "and across the body (negative yaw = toward the left)");

        // Real follow-through: the torso keeps turning after the strike, then recovers.
        double[] torsoAtStrike = release.at("torso", "rotation", strike);
        double[] torsoLater = release.at("torso", "rotation", 0.3);
        assertTrue(torsoAtStrike[1] < 0, "the right shoulder is through at the strike");
        assertTrue(torsoLater[1] < torsoAtStrike[1], "the torso whips on past the strike (follow-through)");
        assertEquals(30.0, release.first("torso", "rotation")[1], EPS, "from a wound-back torso");
    }

    @Test
    void theBarrageThrowsBothArmsForwardAndOutInAWideV() throws Exception {
        Clip barrage = load(BARRAGE);
        double strike = seconds(FireWhipCurve.EXTEND_TICKS);
        double[] right = barrage.at("right_arm", "rotation", strike);
        double[] left = barrage.at("left_arm", "rotation", strike);
        assertEquals(-90.0, right[0], 5.0, "right arm forward at about shoulder height");
        assertEquals(-90.0, left[0], 5.0, "left arm forward at about shoulder height");
        assertTrue(right[1] > 30, "right arm swept out to the right (positive yaw)");
        assertTrue(left[1] < -30, "left arm swept out to the left (negative yaw)");
        assertTrue(Math.abs(barrage.at("torso", "rotation", strike)[1]) < Math.abs(load(RELEASE).at("torso", "rotation", strike)[1]),
                "the torso only half-turns for the barrage");
    }
}
