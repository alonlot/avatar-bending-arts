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
 * Fire Fists' clips read straight from the JSON, for what the Java mirror
 * ({@code FireFistsAnimation}, checked against the game's player by {@code FireFistsClipDriftTest})
 * deliberately does NOT model: the head (an offset on the look direction) and the torso's forward
 * lean, which never move the fist. Plus the chain's structural invariants over EVERY bone and
 * channel, the head included (seams, loop, neutral end, loader-known eases).
 */
class FireFistsClipTest {

    private static final String WINDUP = "fire_fists_windup";
    private static final String LOOP = "fire_fists_charge_loop";
    private static final String RELEASE = "fire_fists_release";
    private static final String CHARGED = "fire_fists_charged_release";
    private static final List<String> BONES =
            List.of("right_arm", "left_arm", "torso", "right_leg", "left_leg", "head", "body");
    private static final double EPS = 1e-6;
    private static final double STRIKE = 0.1;   // FireFistsAnimation.STRIKE_SECONDS (2 ticks)

    private record Key(double[] v, String easing) {}

    private record Clip(double length, boolean loop, Map<String, Map<String, TreeMap<Double, Key>>> bones) {
        TreeMap<Double, Key> track(String bone, String channel) { return bones.get(bone).get(channel); }
        double[] at(String bone, String channel, double t) {
            Key k = track(bone, channel).get(t);
            assertNotNull(k, bone + "." + channel + " has no key at " + t);
            return k.v;
        }
    }

    private static Clip load(String name) throws Exception {
        String path = "/assets/avatarbending/player_animation/" + name + ".json";
        try (InputStream in = FireFistsClipTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            JsonObject anim = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("animations").getAsJsonObject(name);
            Map<String, Map<String, TreeMap<Double, Key>>> bones = new TreeMap<>();
            for (var bone : anim.getAsJsonObject("bones").entrySet()) {
                Map<String, TreeMap<Double, Key>> channels = new TreeMap<>();
                for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                    TreeMap<Double, Key> keys = new TreeMap<>();
                    for (var k : channel.getValue().getAsJsonObject().entrySet()) {
                        JsonObject kf = k.getValue().getAsJsonObject();
                        var arr = kf.getAsJsonArray("vector");
                        keys.put(Double.parseDouble(k.getKey()), new Key(
                                new double[] {arr.get(0).getAsDouble(), arr.get(1).getAsDouble(), arr.get(2).getAsDouble()},
                                kf.has("easing") ? kf.get("easing").getAsString() : null));
                    }
                    channels.put(channel.getKey(), keys);
                }
                bones.put(bone.getKey(), channels);
            }
            return new Clip(anim.get("animation_length").getAsDouble(), anim.get("loop").getAsBoolean(), bones);
        }
    }

    @Test
    void everyBoneIncludingTheHeadIsKeyedFromZeroOnWholeTicksWithEasesTheLoaderKnows() throws Exception {
        for (String name : List.of(WINDUP, LOOP, RELEASE, CHARGED)) {
            Clip clip = load(name);
            assertEquals(Set.copyOf(BONES), clip.bones.keySet(), name + " keys the six rig bones and the head");
            for (String bone : BONES) {
                for (var channel : clip.bones.get(bone).entrySet()) {
                    TreeMap<Double, Key> keys = channel.getValue();
                    assertEquals(0.0, keys.firstKey(), EPS, name + " " + bone + " keyed from t=0");
                    assertEquals(clip.length, keys.lastKey(), EPS, name + " " + bone + " keyed to the clip end");
                    for (var k : keys.entrySet()) {
                        assertEquals(Math.round(k.getKey() * 20), k.getKey() * 20, 1e-6, "whole tick " + k.getKey());
                        if (k.getValue().easing != null) {
                            assertTrue(FireClipStyleTest.LOADER_EASES.contains(k.getValue().easing), "ease " + k.getValue().easing);
                        }
                    }
                }
            }
        }
    }

    @Test
    void theChainJoinsUpOnEveryBoneLoopsAndEndsNeutral() throws Exception {
        Clip windup = load(WINDUP), loop = load(LOOP), release = load(RELEASE), charged = load(CHARGED);
        assertTrue(loop.loop, "the charge hold loops");
        assertFalse(charged.loop);
        assertFalse(windup.loop);
        assertFalse(release.loop);
        for (String bone : BONES) {
            for (String channel : windup.bones.get(bone).keySet()) {
                double[] hold = windup.track(bone, channel).lastEntry().getValue().v;
                assertArrayEquals(hold, loop.track(bone, channel).firstEntry().getValue().v, EPS, "windup end == loop start " + bone);
                assertArrayEquals(hold, loop.track(bone, channel).lastEntry().getValue().v, EPS, "loop end == loop start " + bone);
                assertArrayEquals(hold, release.track(bone, channel).firstEntry().getValue().v, EPS, "windup end == release start " + bone);
                assertArrayEquals(new double[] {0, 0, 0}, release.track(bone, channel).lastEntry().getValue().v, EPS,
                        "the release ends at the vanilla pose: " + bone + "." + channel);
                assertArrayEquals(hold, charged.track(bone, channel).firstEntry().getValue().v, EPS,
                        "windup end == charged release start " + bone);
                assertArrayEquals(new double[] {0, 0, 0}, charged.track(bone, channel).lastEntry().getValue().v, EPS,
                        "the charged release ends at the vanilla pose: " + bone + "." + channel);
            }
        }
    }

    @Test
    void theChargedReleaseDrivesBothPalmsOutSquareWithAChinTuckAndARecoilSnap() throws Exception {
        Clip charged = load(CHARGED);
        double[] ra = charged.at("right_arm", "rotation", STRIKE), la = charged.at("left_arm", "rotation", STRIKE);
        assertArrayEquals(ra, la, EPS, "both palms identical on the strike: a double-palm thrust");
        assertTrue(ra[0] <= -88, "fully extended, pitch " + ra[0]);
        double[] torso = charged.at("torso", "rotation", STRIKE);
        assertEquals(0.0, torso[1], EPS, "square to the target");
        assertTrue(torso[0] >= 15, "leaning 15+ into the thrust, pitch " + torso[0]);
        double chin = charged.at("head", "rotation", STRIKE)[0];
        assertTrue(chin >= 15, "chin tucked behind the palms, pitch " + chin);
        assertTrue(chin - charged.at("head", "rotation", 0.2)[0] >= 20, "the head snaps back with the blast");
        assertEquals("easeOutBack", charged.track("right_arm", "rotation").get(STRIKE).easing,
                "the blast kicks the arms up with an overshoot");
        assertEquals(0.0, charged.at("right_leg", "rotation", STRIKE)[0], EPS, "a horse stance: feet level");
        assertTrue(charged.at("right_leg", "rotation", STRIKE)[2] >= 34, "and deep");
    }

    @Test
    void theChinTucksIntoTheStrikeAndTheEyesStayOnTheFistsLine() throws Exception {
        Clip windup = load(WINDUP), release = load(RELEASE);
        double[] ready = release.at("head", "rotation", 0.0);
        double[] strike = release.at("head", "rotation", STRIKE);
        assertTrue(ready[0] > 0, "ready: chin already tucked, pitch " + ready[0]);
        assertTrue(strike[0] >= 15 && strike[0] > ready[0], "the chin tucks further into the strike, pitch " + strike[0]);
        assertEquals(0.0, strike[1], EPS, "a straight punch: the eyes stay on the fist's line (no head yaw)");
        assertTrue(windup.at("head", "rotation", 0.3)[0] - windup.at("head", "rotation", 0.55)[0] >= 20,
                "the gather looks down at the hands, the chamber snap lifts the eyes to the target");
        assertTrue(strike[0] - release.at("head", "rotation", 0.35)[0] >= 20,
                "the head snaps back with the recoil (>= 20 deg), so the beat reads from the game camera");
        assertEquals("easeOutExpo", release.track("head", "rotation").get(0.25).easing, "and the snap is sharp");
        for (Clip clip : List.of(windup, load(LOOP), release)) {
            for (Key k : clip.track("head", "rotation").values()) {
                for (double c : k.v) assertTrue(Math.abs(c) <= 25, "the head is an offset on the look (big enough to read in game, never a pose), got " + c);
            }
        }
    }

    @Test
    void theTorsoLeansIntoThePunchAndTheHipsTurnFortyFiveDegrees() throws Exception {
        Clip release = load(RELEASE);
        double[] ready = release.at("torso", "rotation", 0.0);
        double[] strike = release.at("torso", "rotation", STRIKE);
        assertTrue(strike[0] >= 10 && strike[0] > ready[0], "the torso leans forward behind the fist, pitch " + strike[0]);
        // JSON torso Y = -torsoYaw: + = wound back (right shoulder back), - = into the right punch
        assertTrue(ready[1] >= 10, "the hips start wound back, JSON yaw " + ready[1]);
        assertTrue(release.at("torso", "rotation", 0.05)[1] <= -35, "and peak turned into the punch one tick before it lands");
        assertEquals("easeOutExpo", release.track("torso", "rotation").get(0.0).easing, "the hip turn is explosive");
    }
}
