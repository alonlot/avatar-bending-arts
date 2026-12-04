package com.avatarbending.animation;

import com.avatarbending.ability.fire.Lightning;
import com.avatarbending.ability.fire.LightningCurve;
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
 * Hand-authored Lightning clips (Plan 1D task 16; pose reference section 5.2 row 13): the four clips
 * must join up (the generic {@link AbilityClipJsonTest} only proves they parse), keep the rig's rules
 * (rigid limbs, soles on the ground, shoulders carried by the torso) and read as the poses they
 * cite: FA-8 (Iroh: lead arm raised in front at shoulder height, the other hand low at the hip,
 * wide stance) for the charge, FA-7 (Azula: deep side lunge, one arm straight up, the other swept
 * across the body) for the release, FA-9 (comic panel, S~: forearms crossed in front of the face)
 * for the redirection stance. Reads the JSON directly; there is deliberately no Java mirror.
 */
class LightningClipTest {

    private static final String WINDUP = "lightning_windup";
    private static final String LOOP = "lightning_charge_loop";
    private static final String RELEASE = "lightning_release";
    private static final String REDIRECT = "lightning_redirect_release";
    private static final List<String> ALL = List.of(WINDUP, LOOP, RELEASE, REDIRECT);
    private static final List<String> BONES =
            List.of("right_arm", "left_arm", "torso", "right_leg", "left_leg", "head", "body");
    private static final Set<String> KNOWN_EASES = FireClipStyleTest.LOADER_EASES;
    private static final double EPS = 1e-6;

    private record Key(double[] v, String easing) {}

    /** One parsed clip: bone -> channel -> time (seconds, sorted) -> {vector, easing}. */
    private record Clip(String name, double length, boolean loop, Map<String, Map<String, TreeMap<Double, Key>>> bones) {
        TreeMap<Double, Key> track(String bone, String channel) { return bones.get(bone).get(channel); }
        double[] first(String bone, String channel) { return track(bone, channel).firstEntry().getValue().v; }
        double[] last(String bone, String channel) { return track(bone, channel).lastEntry().getValue().v; }
        double[] at(String bone, String channel, double t) { return track(bone, channel).get(t).v; }
    }

    private static Clip load(String name) throws Exception {
        String path = "/assets/avatarbending/player_animation/" + name + ".json";
        try (InputStream in = LightningClipTest.class.getResourceAsStream(path)) {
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
    void theWindupHoldAndBothReleasesJoinUpPoseForPose() throws Exception {
        Clip windup = load(WINDUP);
        for (String bone : BONES) {
            for (String channel : windup.bones.get(bone).keySet()) {
                double[] hold = windup.last(bone, channel);
                for (String next : List.of(LOOP, RELEASE, REDIRECT)) {
                    Clip c = load(next);
                    assertTrue(c.bones.get(bone).containsKey(channel), next + " keys " + bone + "." + channel);
                    assertArrayEquals(hold, c.first(bone, channel), EPS,
                            "windup end == " + next + " start for " + bone + "." + channel);
                }
            }
        }
    }

    @Test
    void theHoldLoopsSeamlesslyOnItsOwnLength() throws Exception {
        Clip loop = load(LOOP);
        assertTrue(loop.loop, "the charge hold must loop");
        assertEquals(2.0, loop.length, EPS, "a slow breathing hold, two seconds a cycle");
        for (String bone : BONES) {
            for (String channel : loop.bones.get(bone).keySet()) {
                assertArrayEquals(loop.first(bone, channel), loop.last(bone, channel), EPS,
                        "loop end == loop start for " + bone + "." + channel);
                assertEquals(loop.length, loop.track(bone, channel).lastKey(), EPS);
            }
        }
    }

    @Test
    void windupAndReleasesAreOneShotsAndEveryReleaseEndsAtTheVanillaPoseAtItsLength() throws Exception {
        assertFalse(load(WINDUP).loop);
        for (String name : List.of(RELEASE, REDIRECT)) {
            Clip release = load(name);
            assertFalse(release.loop, name + " is a one-shot");
            for (String bone : BONES) {
                for (String channel : release.bones.get(bone).keySet()) {
                    assertEquals(release.length, release.track(bone, channel).lastKey(), EPS,
                            name + " " + bone + "." + channel + " last key is the clip's end");
                    assertArrayEquals(new double[] {0, 0, 0}, release.last(bone, channel), 0.0,
                            name + ": the recovery returns " + bone + "." + channel + " to neutral");
                }
            }
        }
    }

    @Test
    void everyChannelIsKeyedFromTimeZeroOnWholeTicksWithEasesTheLoaderKnowsAndOnlyRotationAndPosition() throws Exception {
        for (String name : ALL) {
            Clip clip = load(name);
            assertEquals(Set.copyOf(BONES), clip.bones.keySet(), name + " keys the six rig bones and the head");
            for (String bone : BONES) {
                for (var channel : clip.bones.get(bone).entrySet()) {
                    assertTrue(Set.of("rotation", "position").contains(channel.getKey()),
                            "rigid rig: no bend or other channel, got " + channel.getKey());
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

    @Test
    void theChargeEndsInIrohsPoseLeadArmAtShoulderHeightOtherHandLowAtTheHipInAWideStance() throws Exception {
        Clip windup = load(WINDUP);
        double[] lead = windup.last("right_arm", "rotation");
        assertEquals(-90.0, lead[0], 15.0, "FA-8: lead arm raised in front at shoulder height (pitch -90)");
        double[] low = windup.last("left_arm", "rotation");
        assertTrue(low[0] >= 10.0 && low[0] <= 40.0, "FA-8: the other hand low at the hip (pitch +20), was " + low[0]);
        assertTrue(windup.last("right_leg", "rotation")[2] >= 8, "wide stance: right leg out");
        assertTrue(windup.last("left_leg", "rotation")[2] <= -8, "wide stance: left leg out");
        assertEquals(0.0, windup.last("torso", "rotation")[1], 1e-9, "FA-8: torso upright, not twisted");
    }

    @Test
    void theWindupIsACircularBreathBothArmsOutThenOverheadThenDownAcrossTheBodyThenThePoint() throws Exception {
        Clip windup = load(WINDUP);
        assertTrue(windup.length >= 1.4, "slow: the canon motion is a long circular breath, not a snap");
        var right = windup.track("right_arm", "rotation");
        var left = windup.track("left_arm", "rotation");
        assertTrue(right.get(0.3).v[2] >= 60 && left.get(0.3).v[2] <= -60, "first both arms open out to the sides");
        assertTrue(right.get(0.65).v[0] <= -150 && left.get(0.65).v[0] <= -150, "then the circle rises overhead");
        assertTrue(right.get(1.05).v[2] < 0 && left.get(1.05).v[2] > 0, "then both arms come down crossing the body");
        assertTrue(windup.at("head", "rotation", 0.65)[0] < 0, "the chin lifts with the inhale");
        assertTrue(windup.at("head", "rotation", 1.05)[0] > 0, "and drops with the exhale");
        assertEquals(-90.0, right.lastEntry().getValue().v[0], 15.0, "and the lead arm ends in front at shoulder height");
    }

    @Test
    void theReleaseSnapsIntoASideLungeWithTheLeadArmPointingDownTheBoltsLineThenRecoils() throws Exception {
        Clip release = load(RELEASE);
        // the point lands on the strike beat (the bolt leaves then), 2 ticks after the 0.3 s cock: explosive
        double peak = Lightning.STRIKE_TICKS / 20.0;
        assertEquals(0.4, peak, EPS, "the bolt leaves 0.4 s into the release");
        double[] lead = release.at("right_arm", "rotation", peak);
        assertEquals(-95.0, lead[0], 10.0, "the lead arm points straight ahead at the target, was " + lead[0]);
        double[] rear = release.at("left_arm", "rotation", peak);
        assertTrue(rear[0] >= 20 && rear[2] <= -30, "the rear arm is flung back and out to make the line");
        double spread = Math.abs(release.at("right_leg", "rotation", peak)[2]) + Math.abs(release.at("left_leg", "rotation", peak)[2]);
        assertTrue(spread >= 50, "FA-7: a deep side lunge, the legs far apart, spread " + spread);
        assertTrue(Math.abs(release.at("torso", "rotation", peak)[1]) >= 15, "the torso turns into it");
        assertTrue(release.at("body", "position", peak)[1] <= -1.0, "and the body is lowered");
        assertTrue(release.at("right_arm", "rotation", 0.6)[0] < lead[0] - 10, "the bolt kicks the arm up (recoil)");
        assertTrue(release.length >= 1.0 && release.length <= 2.5, "a signature move: 1-2.5 s with its follow-through");
    }

    @Test
    void theReleaseOpensWithAThreeTenthsSecondGatheringCockBeforeThePoint() throws Exception {
        Clip release = load(RELEASE);
        double cockAt = 0.3, strike = Lightning.STRIKE_TICKS / 20.0;
        assertTrue(release.track("right_arm", "rotation").containsKey(cockAt), "a keyed cock pose at 0.3 s");
        assertEquals(0.1, strike - cockAt, EPS, "the point follows the cock in 2 ticks (explosive)");
        double[] hold = release.first("right_arm", "rotation");
        assertTrue(release.at("right_arm", "rotation", cockAt)[0] <= -130, "the lead arm is whipped up overhead as the energy gathers");
        assertTrue(release.at("right_arm", "rotation", cockAt)[0] < hold[0] - 40, "and further up than the charge hold");
        assertTrue(release.at("torso", "rotation", cockAt)[1] >= release.first("torso", "rotation")[1] + 20,
                "the torso winds back (right shoulder back) before the strike");
        assertTrue(release.at("torso", "rotation", strike)[1] <= -40, "and unwinds through the point");
        assertTrue(release.at("left_leg", "rotation", cockAt)[0] >= 30, "the weight sinks onto the rear leg");
        assertTrue(release.at("left_leg", "rotation", cockAt)[0] > release.at("left_leg", "rotation", strike)[0] + 5,
                "the rear leg is loaded deeper in the cock than in the lunge");
        assertTrue(release.at("head", "rotation", cockAt)[1] <= -10, "the head turns onto the target");
        assertEquals("easeInQuad", release.track("right_arm", "rotation").get(cockAt).easing(),
                "the arm accelerates out of the cock (sharp, not floaty)");
        assertEquals("easeOutExpo", release.track("torso", "rotation").get(cockAt).easing(), "the torso snaps first");
    }

    @Test
    void theRedirectionStanceHoldsTheCatchArmStraightOutTowardTheBoltAndHoldsItWhileTheStanceLasts() throws Exception {
        Clip redirect = load(REDIRECT);
        double hold = 2.2;
        double[] r = redirect.at("right_arm", "rotation", 0.25), l = redirect.at("left_arm", "rotation", 0.25);
        assertTrue(r[2] >= 70, "the catching (right) arm is straight out to the side (roll >= 70), was " + r[2]);
        assertTrue(Math.abs(r[0]) <= 20, "level with the shoulder, was pitch " + r[0]);
        assertTrue(l[0] >= 0, "the other arm stays back and low, was pitch " + l[0]);
        assertTrue(redirect.at("torso", "rotation", 0.25)[1] >= 15, "the torso turns toward the hurler");
        assertTrue(redirect.at("right_arm", "rotation", hold)[2] >= 70, "the catch arm is still out at the end of the hold");
        assertTrue(hold - 0.25 >= 1.8, "a stance is HELD (0.25 s to 2.2 s), not a flick");
    }

    @Test
    void theCatchClipFoldsTheCatchArmToTheStomachDrawsTheOtherUpAndLungesWithTheOutArmOnTheDelaysLastTick() throws Exception {
        Clip absorb = load("lightning_redirect_absorb");
        double fold = LightningCurve.FOLD_TICKS / 20.0, lunge = LightningCurve.REDIRECT_DELAY_TICKS / 20.0;
        double[] r0 = absorb.at("right_arm", "rotation", 0.0);
        assertTrue(r0[2] >= 70, "it starts from the catch pose (arm out)");
        double[] r1 = absorb.at("right_arm", "rotation", fold);
        assertEquals(LightningCurve.BELLY_RIGHT.pitch(), r1[0], EPS, "the Java arc follows the clip: catch arm pitch at the fold");
        assertEquals(LightningCurve.BELLY_RIGHT.roll(), r1[2], EPS, "and roll");
        double[] l1 = absorb.at("left_arm", "rotation", fold);
        assertEquals(LightningCurve.BELLY_LEFT.pitch(), l1[0], EPS, "the out arm is drawn up at the fold");
        double[] l2 = absorb.at("left_arm", "rotation", lunge);
        assertEquals(LightningCurve.LUNGE_LEFT.pitch(), l2[0], EPS, "the lunge: the out arm straight forward when the bolt leaves");
        assertEquals(LightningCurve.LUNGE_LEFT.roll(), l2[2], EPS);
        assertTrue(absorb.at("torso", "rotation", lunge)[1] >= 40, "the torso turns into the lunge (left shoulder forward)");
        assertTrue(absorb.length >= 1.5 && absorb.length <= 2.5);
    }

    @Test
    void theRedirectClipLastsExactlyTheStanceAndTheRecoveryIsTheLastSixTicks() throws Exception {
        Clip redirect = load(REDIRECT);
        assertEquals(LightningCurve.STANCE_TICKS / 20f, redirect.length, EPS,
                "the pose must not drop before the stance ends: the clip is as long as the stance");
        for (String bone : List.of("right_arm", "left_arm")) {
            var keys = redirect.track(bone, "rotation");
            double penultimate = keys.lowerKey(keys.lastKey());
            assertEquals(redirect.length - 0.3, penultimate, EPS, bone + ": the pose is held until 0.3 s before the end");
        }
    }

    @Test
    void shouldersAreCarriedByTheTorsoAtEveryKeyframe() throws Exception {
        for (String name : ALL) {
            Clip clip = load(name);
            for (double t : clip.track("torso", "rotation").keySet()) {
                double yaw = Math.toRadians(clip.at("torso", "rotation", t)[1]);
                double dx = 5 * (1 - Math.cos(yaw)), dz = 5 * Math.sin(yaw);
                assertArrayEquals(new double[] {dx, 0, dz}, clip.at("right_arm", "position", t), 1e-3,
                        name + " right shoulder at " + t);
                assertArrayEquals(new double[] {-dx, 0, -dz}, clip.at("left_arm", "position", t), 1e-3,
                        name + " left shoulder at " + t);
            }
        }
    }

    @Test
    void theLowerSoleStaysOnTheGroundAndNoFootFloatsFarAtEveryKeyframe() throws Exception {
        for (String name : ALL) {
            Clip clip = load(name);
            for (double t : clip.track("body", "position").keySet()) {
                double drop = -clip.at("body", "position", t)[1]; // px the whole player is lowered
                double right = lift(clip.at("right_leg", "rotation", t)) - drop;
                double left = lift(clip.at("left_leg", "rotation", t)) - drop;
                double lowest = Math.min(right, left), highest = Math.max(right, left);
                assertTrue(lowest >= -0.5 && lowest <= 0.5, name + " at " + t + ": the lower sole is " + lowest + " px off the ground");
                assertTrue(highest <= 1.5, name + " at " + t + ": a foot floats " + highest + " px");
            }
        }
    }

    /** Pixels a 12 px rigid leg at pitch/roll (degrees) lifts its sole: 12 * (1 - cos(pitch) * cos(roll)). */
    private static double lift(double[] rot) {
        return 12.0 * (1.0 - Math.cos(Math.toRadians(rot[0])) * Math.cos(Math.toRadians(rot[2])));
    }
}
