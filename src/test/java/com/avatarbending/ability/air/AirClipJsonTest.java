package com.avatarbending.ability.air;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import dev.kosmx.playerAnim.core.util.Ease;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 4B Task 8: the airbending clips written by {@code build_scripts/air/gen_air_clips.py}. Every
 * clip any air binding names exists, parses through playerAnimator's own loader, has exactly the
 * length and loop flag of {@link AirClips}; every clip this task generated keys the whole rig (head,
 * torso, both arms, both legs, body) and actually moves the head and legs (drift P7: Baguazhang
 * footwork, not arms-only); lengths keep the animation bar; and each release clip's strike
 * ({@link AirClips#STRIKES}, R-AIR-STRIKE) is a keyframe of that clip.
 */
class AirClipJsonTest {
    private static final Path DIR = Path.of("src/main/resources/assets/avatarbending/player_animation");
    private static final String NS = "avatarbending:";
    /** 4A Task 11's glide clip: bound by AirClips, authored elsewhere (GliderClipTest pins it). */
    private static final Set<String> NOT_GENERATED = Set.of("air_glider_glide", "air_leap_tuck", "air_leap_land", "air_scooter_sit", "air_wall_kick");
    private static final List<String> BONES =
            List.of("head", "torso", "right_arm", "left_arm", "right_leg", "left_leg", "body");
    private static final double EPS = 1e-6;

    private record Key(double[] v, String easing) {}

    /** bone -> channel -> time -> key. */
    private static Map<String, Map<String, TreeMap<Double, Key>>> bones(String clip) throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(DIR.resolve(clip + ".json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonObject anims = root.getAsJsonObject("animations");
        assertEquals(Set.of(clip), anims.keySet(), clip + " holds exactly one animation named after its file");
        Map<String, Map<String, TreeMap<Double, Key>>> out = new TreeMap<>();
        for (Map.Entry<String, JsonElement> bone : anims.getAsJsonObject(clip).getAsJsonObject("bones").entrySet()) {
            Map<String, TreeMap<Double, Key>> channels = new TreeMap<>();
            for (Map.Entry<String, JsonElement> ch : bone.getValue().getAsJsonObject().entrySet()) {
                TreeMap<Double, Key> keys = new TreeMap<>();
                for (Map.Entry<String, JsonElement> k : ch.getValue().getAsJsonObject().entrySet()) {
                    assertTrue(k.getValue().isJsonObject(), clip + ": a bare-array keyframe is CONSTANT in the game");
                    JsonObject kf = k.getValue().getAsJsonObject();
                    JsonArray a = kf.getAsJsonArray("vector");
                    keys.put(Double.parseDouble(k.getKey()), new Key(
                            new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()},
                            kf.has("easing") ? kf.get("easing").getAsString() : null));
                }
                channels.put(ch.getKey(), keys);
            }
            out.put(bone.getKey(), channels);
        }
        return out;
    }

    private static JsonObject anim(String clip) throws IOException {
        return JsonParser.parseString(Files.readString(DIR.resolve(clip + ".json"), StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonObject("animations").getAsJsonObject(clip);
    }

    private static Set<String> allClips() {
        Set<String> out = new HashSet<>();
        for (String c : AirClips.clipNames()) out.add(c.substring(NS.length()));
        return out;
    }

    private static Set<String> generated() {
        Set<String> out = allClips();
        out.removeAll(NOT_GENERATED);
        return out;
    }

    private static Set<String> releaseSlots() {
        Set<String> out = new HashSet<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) out.add(AirClips.of(e.id()).release().substring(NS.length()));
        return out;
    }

    @Test
    void sixtyFiveClipsAreGeneratedBesidesTheShippedGlidePose() {
        assertEquals(70, allClips().size());
        assertEquals(65, generated().size());
    }

    @Test
    void everyAirClipExistsParsesAndHasTheLengthAndLoopFlagOfAirClips() throws IOException {
        for (String clip : allClips()) {
            String path = "/assets/avatarbending/player_animation/" + clip + ".json";
            try (InputStream in = AirClipJsonTest.class.getResourceAsStream(path)) {
                assertNotNull(in, "missing " + path + " - run python3 build_scripts/air/gen_air_clips.py");
                List<KeyframeAnimation> parsed = AnimationSerializing.deserializeAnimation(in);
                assertEquals(1, parsed.size(), path);
                KeyframeAnimation a = parsed.get(0);
                // GeckoLibSerializer: endTick = ceil(animation_length * 20) - 1 (unless "hold_on_last_frame")
                int ticks = Math.round(AirClips.seconds(clip) * 20f) - 1;
                assertEquals(ticks, a.endTick, clip + " length in ticks");
                assertEquals(AirClips.LOOPING.contains(clip), a.isInfinite, clip + " loop flag");
            }
            assertEquals(AirClips.seconds(clip), anim(clip).get("animation_length").getAsFloat(), 1e-6f,
                    clip + " animation_length must equal AirClips.seconds");
        }
    }

    @Test
    void noStrayAirClipFiles() throws IOException {
        try (Stream<Path> files = Files.list(DIR)) {
            for (Path f : files.filter(p -> p.getFileName().toString().startsWith("air_")).toList()) {
                String name = f.getFileName().toString().replace(".json", "");
                assertTrue(allClips().contains(name), "unbound clip file " + f);
            }
        }
    }

    @Test
    void everyGeneratedClipKeysTheWholeRigOnWholeTicksAndMovesTheHeadAndLegs() throws IOException {
        for (String clip : generated()) {
            Map<String, Map<String, TreeMap<Double, Key>>> b = bones(clip);
            assertEquals(Set.copyOf(BONES), b.keySet(), clip + " keys head, torso, both arms, both legs and body");
            double length = AirClips.seconds(clip);
            for (Map.Entry<String, Map<String, TreeMap<Double, Key>>> bone : b.entrySet()) {
                for (Map.Entry<String, TreeMap<Double, Key>> ch : bone.getValue().entrySet()) {
                    TreeMap<Double, Key> keys = ch.getValue();
                    assertTrue(keys.size() >= 2, clip + " " + bone.getKey() + " has a start and an end key");
                    assertEquals(0.0, keys.firstKey(), EPS, clip + " " + bone.getKey() + " keyed from t = 0");
                    assertEquals(length, keys.lastKey(), EPS, clip + " " + bone.getKey() + " keyed to the end");
                    for (double t : keys.keySet()) {
                        assertEquals((int) (Float.parseFloat(Double.toString(t)) * 20f), t * 20, 1e-4,
                                clip + ": key " + t + " is not a whole tick");
                    }
                }
            }
            if (clip.equals("air_projection_loop")) continue;   // spec 16: the vacated body does not move
            for (String bone : List.of("head", "right_leg", "left_leg", "torso")) {
                assertTrue(range(b.get(bone).get("rotation")) >= 1.0, clip + ": " + bone + " is keyed but frozen");
            }
        }
    }

    private static double range(TreeMap<Double, Key> keys) {
        double r = 0;
        for (Key a : keys.values()) for (Key c : keys.values()) for (int i = 0; i < 3; i++) r = Math.max(r, Math.abs(a.v[i] - c.v[i]));
        return r;
    }

    @Test
    void lengthsKeepTheAnimationBar() {
        // Drift P7 / LANE_RULES: long anticipation, 1-2.5 s signature moves.
        for (String clip : generated()) {
            float s = AirClips.seconds(clip);
            assertTrue(s <= AirClips.MAX_SECONDS + 1e-6f, clip + " longer than " + AirClips.MAX_SECONDS);
            if (clip.endsWith("_windup")) {
                assertTrue(s >= AirClips.WINDUP_MIN_SECONDS - 1e-6f && s <= AirClips.WINDUP_MAX_SECONDS + 1e-6f,
                        clip + " windup " + s);
            } else if (AirClips.LOOPING.contains(clip)) {
                assertTrue(s >= AirClips.LOOP_MIN_SECONDS - 1e-6f, clip + " loop cycle " + s);
            } else if (AirClips.LIGHT_RELEASES.contains(clip)) {
                assertTrue(s < AirClips.LIGHT_RELEASE_MAX_SECONDS, clip + " light release " + s);
            } else {
                assertTrue(s >= AirClips.RELEASE_MIN_SECONDS - 1e-6f, clip + " release " + s);
            }
        }
    }

    @Test
    void oneShotReleasesEndOnNeutralAndNoClipEndsMidTurn() throws IOException {
        for (String clip : generated()) {
            Map<String, Map<String, TreeMap<Double, Key>>> b = bones(clip);
            // playerAnimator blends angles linearly (cross-fades, the return-to-default tail): a whole turn
            // must be unwound inside the clip, never left at +-360 on an end key.
            for (TreeMap<Double, Key> keys : List.of(b.get("body").get("rotation"))) {
                assertTrue(Math.abs(keys.firstEntry().getValue().v[1]) <= 90, clip + " starts mid-turn");
                assertTrue(Math.abs(keys.lastEntry().getValue().v[1]) <= 90, clip + " ends mid-turn");
            }
            boolean oneShot = !AirClips.LOOPING.contains(clip) && clip.endsWith("_release");
            if (!oneShot) continue;
            for (Map.Entry<String, Map<String, TreeMap<Double, Key>>> bone : b.entrySet()) {
                for (Map.Entry<String, TreeMap<Double, Key>> ch : bone.getValue().entrySet()) {
                    for (double v : ch.getValue().lastEntry().getValue().v) {
                        assertEquals(0.0, v, 1e-6, clip + " " + bone.getKey() + "." + ch.getKey() + " ends off neutral");
                    }
                }
            }
        }
    }

    @Test
    void everyEaseIsOneTheLoaderKnowsAndTheEasingIsVaried() throws IOException {
        Set<String> used = new HashSet<>();
        for (String clip : generated()) {
            for (Map<String, TreeMap<Double, Key>> bone : bones(clip).values()) {
                for (TreeMap<Double, Key> keys : bone.values()) {
                    for (Key k : keys.values()) {
                        if (k.easing == null) continue;
                        used.add(k.easing);
                        String e = k.easing.toLowerCase(Locale.ROOT).startsWith("ease")
                                ? k.easing.substring(4).toUpperCase(Locale.ROOT) : k.easing.toUpperCase(Locale.ROOT);
                        if (!e.equals("STEP")) {
                            assertDoesNotThrow(() -> Ease.valueOf(e), clip + ": unknown ease " + k.easing);
                        }
                    }
                }
            }
        }
        assertTrue(used.size() >= 12, "varied easing per beat, not quad-only: " + used);
    }

    @Test
    void eachReleaseStrikesOnOneOfItsOwnKeyframes() throws IOException {
        // R-AIR-STRIKE: the generator's keyframes are the source of AirClips.STRIKES. A one-shot release has
        // its strike pose keyed exactly at strikeSeconds (the palms arrive there, so the arms key it); a
        // channel (looping) release strikes within its first beat, before its first interior arm key.
        for (String clip : releaseSlots()) {
            float strike = AirClips.strikeSeconds(clip);
            TreeMap<Double, Key> arms = bones(clip).get("right_arm").get("rotation");
            if (AirClips.LOOPING.contains(clip)) {
                double firstInterior = arms.higherKey(0.0);
                assertTrue(strike > 0 && strike <= firstInterior + EPS,
                        clip + " channel strike " + strike + " after its first beat " + firstInterior);
            } else {
                assertTrue(arms.containsKey((double) Math.round(strike * 20f) / 20.0),
                        clip + ": no keyframe at its strike " + strike + " (keys " + arms.keySet() + ")");
            }
        }
    }

    @Test
    void theBreathOfWindInhaleKeepsTheArmsDownAndRaisesTheChest() throws IOException {
        // Air spec ability 8: "zero arm motion required, the air mirror of Fire Breathing - a deep inhale with the chest and
        // shoulders rising" (the final review ruled for the spec over the show's raised arms, pose reference AA-7).
        for (String clip : new String[] {"air_breath_windup", "air_breath_loop"}) {
            Map<String, Map<String, TreeMap<Double, Key>>> b = bones(clip);
            for (String arm : new String[] {"right_arm", "left_arm"}) {
                for (Key k : b.get(arm).get("rotation").values()) {
                    assertTrue(k.v[0] >= -20 && k.v[0] <= 10, clip + " " + arm + " stays down at the side, pitch " + k.v[0]);
                }
            }
        }
        TreeMap<Double, Key> chest = bones("air_breath_loop").get("torso").get("rotation");
        assertTrue(chest.values().stream().anyMatch(k -> k.v[0] <= -10), "the chest rises (leans up) on the inhale");
    }

    @Test
    void theProjectionLoopHasNoMotionAtAll() throws IOException {
        // Spec 16: "no motion at all - the body must read as genuinely vacated".
        for (Map.Entry<String, Map<String, TreeMap<Double, Key>>> bone : bones("air_projection_loop").entrySet()) {
            for (Map.Entry<String, TreeMap<Double, Key>> ch : bone.getValue().entrySet()) {
                assertEquals(0.0, range(ch.getValue()), 0.0, bone.getKey() + "." + ch.getKey() + " moves");
            }
        }
    }

    @Test
    void theCircleWalksTurnTheTorsoInAndStepToeInAndToeOut() throws IOException {
        // Pose reference 4.2: torso turned 45-90 toward the centre; kou bu / bai bu = the legs' yaw changes sign.
        for (String clip : List.of("air_bagua_loop", "air_wake_circle_loop")) {
            Map<String, Map<String, TreeMap<Double, Key>>> b = bones(clip);
            for (Key k : b.get("torso").get("rotation").values()) {
                assertTrue(Math.abs(k.v[1]) >= 40, clip + " torso yaw " + k.v[1] + " not turned in");
            }
            // leg yaw: + turns the toes to the player's right. The outside (right) foot steps in toe-in
            // (kou bu, yaw < 0); the inside (left) foot steps out toe-out (bai bu, yaw < 0 for the left leg).
            double right = 0, left = 0;
            for (Key k : b.get("right_leg").get("rotation").values()) right = Math.min(right, k.v[1]);
            for (Key k : b.get("left_leg").get("rotation").values()) left = Math.min(left, k.v[1]);
            assertTrue(right <= -20, clip + ": no kou bu (right toe-in), min yaw " + right);
            assertTrue(left <= -20, clip + ": no bai bu (left toe-out), min yaw " + left);
        }
    }
}
