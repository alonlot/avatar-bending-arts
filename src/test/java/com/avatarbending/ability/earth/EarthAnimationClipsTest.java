package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationClipSet;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import dev.kosmx.playerAnim.core.util.Ease;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every Hung Gar clip an earth ability's binding names must exist and load through
 * playerAnimator's OWN parser (the one the game uses), and must be the kind of clip the earth
 * style asks for: head, torso, both arms and both legs keyed, the stance sunk through the body,
 * easings the loader really knows (an unknown name silently becomes linear in game), whole-tick
 * keyframes, a seamless loop, and a release long enough to carry anticipation and follow-through.
 */
class EarthAnimationClipsTest {

    private static final String NS = "avatarbending:";
    /**
     * The spec's declared exception to Hung Gar (earth spec #9): Rock Gloves is Dai Li posture,
     * "upright, robed, minimal", so its clips are not held to the sunk horse stance.
     */
    private static final String DAI_LI_PREFIX = "rock_gloves_";
    /**
     * The spec's second declared exception (earth spec #12): Seismic Sense is "absolute stillness ...
     * knees soft", so its clips only settle the body a little; they are held to stillness instead
     * ({@link #seismicSenseIsStillnessWithTheToeTapAsTheLegBeat}).
     */
    private static final String STILLNESS_PREFIX = "seismic_sense_";
    private static final List<String> STYLE_PARTS =
            List.of("head", "torso", "rightArm", "leftArm", "rightLeg", "leftLeg");

    /** clip name (path) -> whether it is a LOOP slot, over every earth binding. */
    private static final Map<String, Boolean> CLIPS = new LinkedHashMap<>();

    @BeforeAll
    static void collect() {
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.forElement(Element.EARTH)) {
            AnimationClipSet set = Abilities.ANIMATIONS.get(a.id()).orElse(null);
            if (set == null) continue;
            put(set.windup(), false);
            put(set.loop(), true);
            put(set.release(), false);
            put(set.modifier(), false);
        }
        // Rock Gloves' sustained hanging / wall-walking poses: played by the client off the synced
        // grip, not by a cast binding, so they are listed here explicitly.
        for (String pose : RockGloves.POSE_CLIPS) put(pose, true);
        // Seismic Sense's breathing stillness: held by the client while the sense is on.
        put(SeismicSenseToggle.STILL_CLIP, true);
        // Line skating's pose: held by the client while the LINE_SKATING status is on.
        put(Metalbending.LINE_SKATING_CLIP, true);
    }

    private static void put(String id, boolean loop) {
        if (id == null) return;
        assertTrue(id.startsWith(NS), "clip ids are namespaced: " + id);
        String path = id.substring(NS.length());
        Boolean before = CLIPS.put(path, loop);
        assertTrue(before == null || before == loop, path + " is used both as a loop and as a one-shot");
    }

    private static InputStream open(String path) {
        return EarthAnimationClipsTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + path + ".json");
    }

    private static KeyframeAnimation load(String path) throws IOException {
        try (InputStream in = open(path)) {
            assertNotNull(in, "missing clip resource for " + path);
            List<KeyframeAnimation> all = AnimationSerializing.deserializeAnimation(in);
            assertEquals(1, all.size(), path + " must hold exactly one animation");
            return all.get(0);
        }
    }

    private static JsonObject raw(String path) throws IOException {
        try (InputStream in = open(path)) {
            assertNotNull(in, "missing clip resource for " + path);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return root.getAsJsonObject("animations").getAsJsonObject(path);
        }
    }

    private static boolean keyed(KeyframeAnimation.StateCollection part) {
        for (KeyframeAnimation.StateCollection.State s : List.of(part.pitch, part.yaw, part.roll, part.x, part.y, part.z)) {
            if (!s.getKeyFrames().isEmpty()) return true;
        }
        return false;
    }

    @Test
    void everyEarthAbilityHasABindingAndTheFistsUseAllFourClips() {
        for (Ability a : Abilities.REGISTRY.forElement(Element.EARTH)) {
            assertTrue(Abilities.ANIMATIONS.get(a.id()).isPresent(), a.id() + " has no animation binding");
        }
        assertEquals(List.of("earth_fists_windup", "earth_fists_charge_loop", "earth_fists_release", "earth_fists_smash"),
                new ArrayList<>(CLIPS.keySet()).subList(0, 4));
        assertTrue(CLIPS.keySet().containsAll(List.of("rock_gloves_windup", "rock_gloves_release",
                "rock_gloves_rock_shoes", "rock_gloves_magnetization", "rock_gloves_wall_hang",
                "rock_gloves_ceiling_hang", "rock_gloves_wall_walk", "rock_gloves_ceiling_walk")), CLIPS.keySet().toString());
        assertTrue(CLIPS.keySet().containsAll(List.of("seismic_sense_windup", "seismic_sense_release",
                "seismic_sense_truth_seeing", "seismic_sense_cavity_probe", "seismic_sense_still")), CLIPS.keySet().toString());
    }

    @Test
    void everyClipLoadsThroughPlayerAnimatorWithItsNameAndLoopFlag() throws IOException {
        for (Map.Entry<String, Boolean> e : CLIPS.entrySet()) {
            KeyframeAnimation anim = load(e.getKey());
            assertEquals(e.getKey(), anim.extraData.get("name"), "animation key must be the clip name");
            assertEquals(e.getValue(), anim.isInfinite(), e.getKey() + " loop flag");
            assertFalse(anim.isEasingBefore, "leaving-keyframe ease convention");
        }
    }

    @Test
    void everyClipKeysTheHeadTorsoArmsAndLegsAndSinksTheStance() throws IOException {
        for (String path : CLIPS.keySet()) {
            KeyframeAnimation anim = load(path);
            for (String part : STYLE_PARTS) {
                KeyframeAnimation.StateCollection c = anim.getPart(part);
                assertNotNull(c, path + " has no " + part);
                assertTrue(keyed(c), path + " must key " + part + " (Hung Gar: the whole body moves, not just the arms)");
            }
            JsonObject body = raw(path).getAsJsonObject("bones").getAsJsonObject("body");
            assertNotNull(body, path + " must move the body (stance drop)");
            if (path.startsWith(DAI_LI_PREFIX)) continue; // upright Dai Li posture (spec exception)
            if (path.startsWith(STILLNESS_PREFIX)) continue; // seismic stillness (spec exception)
            float lowest = 0f;
            for (Map.Entry<String, JsonElement> kf : body.getAsJsonObject("position").entrySet()) {
                lowest = Math.min(lowest, kf.getValue().getAsJsonObject().getAsJsonArray("vector").get(1).getAsFloat());
            }
            assertTrue(lowest <= -1.5f, path + ": a rooted horse stance drops the body at least 1.5 px, lowest " + lowest);
        }
    }

    @Test
    void everyEasingIsOneTheLoaderKnowsAndTheyAreVaried() throws IOException {
        List<String> used = new ArrayList<>();
        for (String path : CLIPS.keySet()) {
            JsonObject bones = raw(path).getAsJsonObject("bones");
            for (Map.Entry<String, JsonElement> bone : bones.entrySet()) {
                for (Map.Entry<String, JsonElement> channel : bone.getValue().getAsJsonObject().entrySet()) {
                    for (Map.Entry<String, JsonElement> kf : channel.getValue().getAsJsonObject().entrySet()) {
                        float t = Float.parseFloat(kf.getKey());
                        assertEquals(Math.round(t * 20f), t * 20f, 1e-4f, path + ": keyframe " + kf.getKey() + " is not a whole tick");
                        JsonObject frame = kf.getValue().getAsJsonObject();
                        if (!frame.has("easing")) continue;
                        String name = frame.get("easing").getAsString();
                        assertTrue(name.startsWith("ease"), path + ": easing " + name);
                        assertDoesNotThrow(() -> Ease.valueOf(name.substring(4).toUpperCase()),
                                path + ": unknown easing " + name + " (the game would silently use LINEAR)");
                        if (!used.contains(name)) used.add(name);
                    }
                }
            }
        }
        assertTrue(used.size() >= 6, "earth clips should use varied easing curves, not one family: " + used);
        assertTrue(used.stream().anyMatch(n -> !n.endsWith("Quad")), "not only quad easings: " + used);
    }

    @Test
    void theLoopIsSeamlessAndTheReleasesCarryAnticipationAndFollowThrough() throws IOException {
        for (Map.Entry<String, Boolean> e : CLIPS.entrySet()) {
            JsonObject clip = raw(e.getKey());
            float length = clip.get("animation_length").getAsFloat();
            if (e.getValue()) {
                for (Map.Entry<String, JsonElement> bone : clip.getAsJsonObject("bones").entrySet()) {
                    for (Map.Entry<String, JsonElement> channel : bone.getValue().getAsJsonObject().entrySet()) {
                        JsonObject frames = channel.getValue().getAsJsonObject();
                        assertTrue(frames.has("0.0") && frames.has(String.valueOf(length)),
                                e.getKey() + " " + bone.getKey() + " must key both ends of the loop");
                        assertEquals(frames.getAsJsonObject("0.0").get("vector"),
                                frames.getAsJsonObject(String.valueOf(length)).get("vector"),
                                e.getKey() + " " + bone.getKey() + "." + channel.getKey() + " loop seam");
                    }
                }
            } else if (e.getKey().endsWith("_release") || e.getKey().endsWith("_smash")) {
                assertTrue(length >= 0.8f && length <= 1.2f, e.getKey() + " release length " + length);
            }
        }
    }

    @Test
    void theStoneHandsLeaveOnTheTwoPalmPush() throws IOException {
        Abilities.bootstrap();
        assertEquals(RockGloves.LIFT_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:rock_gloves"),
                "the hands must leave on the push beat of the release clip");
        JsonObject bones = raw("rock_gloves_release").getAsJsonObject("bones");
        String beat = String.valueOf(RockGloves.STRIKE_SECONDS);
        for (String arm : List.of("right_arm", "left_arm")) {
            JsonObject rot = bones.getAsJsonObject(arm).getAsJsonObject("rotation");
            assertTrue(rot.has(beat), arm + " must be keyed at the push beat " + beat);
            assertEquals(-90f, rot.getAsJsonObject(beat).getAsJsonArray("vector").get(0).getAsFloat(), 1e-4f,
                    "a flat push of BOTH palms: " + arm + " level at the beat");
        }
    }

    @Test
    void theServerLiftsTheRockForExactlyTheReleaseClipsPunchBeat() throws IOException {
        Abilities.bootstrap();
        assertEquals(EarthFists.LIFT_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:earth_fists"),
                "the rock must leave on the strike beat of the release clip");
        // The beat must be the keyframe where the right fist is fully extended forward (pitch -90).
        JsonObject arm = raw("earth_fists_release").getAsJsonObject("bones").getAsJsonObject("right_arm")
                .getAsJsonObject("rotation");
        String beat = String.valueOf(EarthFists.STRIKE_SECONDS);
        assertTrue(arm.has(beat), "release must key the right arm at the strike beat " + beat);
        assertEquals(-90f, arm.getAsJsonObject(beat).getAsJsonArray("vector").get(0).getAsFloat(), 1e-4f,
                "the straight punch is horizontal at the beat");
        JsonObject smashArm = raw("earth_fists_smash").getAsJsonObject("bones").getAsJsonObject("right_arm")
                .getAsJsonObject("rotation");
        assertTrue(smashArm.has(String.valueOf(EarthFistsEarthSmash.STRIKE_SECONDS)),
                "smash must key the right arm at its strike beat");
    }

    @Test
    void metalbendingClipsSqueezeBeforeTheyShove() throws IOException {
        Abilities.bootstrap();
        assertTrue(CLIPS.keySet().containsAll(List.of("metalbending_windup", "metalbending_charge_loop",
                "metalbending_release", "metalbending_creeping_metal", "metalbending_metal_armor",
                "metalbending_line_skating")), CLIPS.keySet().toString());
        // The shove leaves on the release clip's beat: both arms level (pitch -90) exactly then.
        JsonObject bones = raw("metalbending_release").getAsJsonObject("bones");
        String beat = String.valueOf(Metalbending.STRIKE_SECONDS);
        for (String arm : List.of("right_arm", "left_arm")) {
            JsonObject rot = bones.getAsJsonObject(arm).getAsJsonObject("rotation");
            assertTrue(rot.has(beat), arm + " must be keyed at the shove beat " + beat);
            assertEquals(-90f, rot.getAsJsonObject(beat).getAsJsonArray("vector").get(0).getAsFloat(), 1e-4f,
                    "a flat two-handed shove: " + arm + " level at the beat");
            // The squeeze before it: the hands close inward (roll falls through zero) well before the beat.
            float open = rot.getAsJsonObject("0.0").getAsJsonArray("vector").get(2).getAsFloat();
            float clench = rot.getAsJsonObject("0.4").getAsJsonArray("vector").get(2).getAsFloat();
            assertTrue(Math.abs(open - clench) >= 15f, arm + " must visibly close before the shove: " + open + " -> " + clench);
        }
        for (String clip : List.of("metalbending_creeping_metal", "metalbending_metal_armor")) {
            assertTrue(raw(clip).getAsJsonObject("bones").getAsJsonObject("right_arm").getAsJsonObject("rotation").size() >= 6,
                    clip + ": a slow squeeze and then the move needs many keys");
        }
        assertEquals(Metalbending.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:metalbending"));
    }

    /** Largest absolute value a channel of {@code bone} takes over the clip, per vector component. */
    private static float range(JsonObject bones, String bone, String channel, int axis) {
        JsonObject frames = bones.getAsJsonObject(bone).getAsJsonObject(channel);
        float lo = Float.POSITIVE_INFINITY, hi = Float.NEGATIVE_INFINITY;
        for (Map.Entry<String, JsonElement> kf : frames.entrySet()) {
            float v = kf.getValue().getAsJsonObject().getAsJsonArray("vector").get(axis).getAsFloat();
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        return hi - lo;
    }

    @Test
    void seismicSenseIsStillnessWithTheToeTapAsTheLegBeat() throws IOException {
        // The held sense: only the breathing moves - head and legs are keyed but never move.
        JsonObject still = raw("seismic_sense_still").getAsJsonObject("bones");
        for (String bone : List.of("head", "right_leg", "left_leg")) {
            for (int axis = 0; axis < 3; axis++) {
                assertEquals(0f, range(still, bone, "rotation", axis), 1e-4f, "seismic_sense_still: " + bone + " must not move");
            }
        }
        assertTrue(range(still, "torso", "rotation", 0) > 0.5f, "the breath must lift the chest");
        // The head stays level in every seismic clip except the probe's small listening tilt.
        for (String clip : List.of("seismic_sense_windup", "seismic_sense_release", "seismic_sense_truth_seeing")) {
            JsonObject bones = raw(clip).getAsJsonObject("bones");
            assertEquals(0f, range(bones, "head", "rotation", 0), 1e-4f, clip + ": head level");
        }
        // The release is a single toe-tap: the right leg lifts and comes down by the tap beat.
        JsonObject release = raw("seismic_sense_release").getAsJsonObject("bones");
        assertTrue(range(release, "right_leg", "rotation", 0) >= 5f, "the toe-tap is the leg beat");
        String beat = String.valueOf(SeismicSenseToggle.TAP_SECONDS);
        assertTrue(release.getAsJsonObject("right_leg").getAsJsonObject("rotation").has(beat),
                "the right leg must be keyed at the tap beat " + beat);
        // Stillness: no arm swings in the sense's own clips (arms hang within a few degrees).
        for (String clip : List.of("seismic_sense_windup", "seismic_sense_release", "seismic_sense_still")) {
            JsonObject bones = raw(clip).getAsJsonObject("bones");
            for (String arm : List.of("right_arm", "left_arm")) {
                assertTrue(range(bones, arm, "rotation", 0) <= 6f, clip + ": " + arm + " must hang still");
            }
        }
    }
}
