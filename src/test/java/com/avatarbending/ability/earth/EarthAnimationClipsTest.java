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
        // Charged release clips (a hold's own release, e.g. Rock Column's rut stream).
        Abilities.ANIMATIONS.forEachChargedRelease((id, clip) -> {
            if (id.startsWith(NS) && Abilities.REGISTRY.get(id).map(x -> x.element() == Element.EARTH).orElse(false)) {
                put(clip, false);
            }
        });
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
        List<String> clips = new ArrayList<>(CLIPS.keySet());
        assertEquals(List.of("earth_fists_windup", "earth_fists_charge_loop", "earth_fists_release", "earth_fists_smash"),
                clips.subList(0, 4));
        assertTrue(clips.containsAll(List.of("earth_wall_windup", "earth_wall_charge_loop", "earth_wall_release",
                "earth_wall_rock_shield", "earth_wall_rock_shield_hurl", "earth_wall_earth_shelter")),
                "Earth Wall's six clips are bound: " + clips);
        assertTrue(CLIPS.keySet().containsAll(List.of("rock_gloves_windup", "rock_gloves_release",
                "rock_gloves_rock_shoes", "rock_gloves_magnetization", "rock_gloves_wall_hang",
                "rock_gloves_ceiling_hang", "rock_gloves_wall_walk", "rock_gloves_ceiling_walk")), CLIPS.keySet().toString());
        assertTrue(CLIPS.keySet().containsAll(List.of("rock_column_windup", "rock_column_charge_loop",
                "rock_column_release", "rock_column_ground_shift", "rock_column_stream")), "" + CLIPS.keySet());
    }

    @Test
    void earthGauntletBindsItsFiveClipsAndTheStraightLandsOnTheStrikeBeat() throws IOException {
        assertTrue(CLIPS.keySet().containsAll(List.of("earth_gauntlet_windup", "earth_gauntlet_charge_loop",
                "earth_gauntlet_release", "earth_gauntlet_etching", "earth_gauntlet_writing")),
                "Earth Gauntlet's five clips: " + CLIPS.keySet());
        assertTrue(CLIPS.get("earth_gauntlet_charge_loop"), "both gauntlets: the chambered fists are the held loop");
        JsonObject arm = raw("earth_gauntlet_release").getAsJsonObject("bones").getAsJsonObject("right_arm");
        String beat = String.valueOf(EarthGauntlet.STRIKE_SECONDS);
        assertTrue(arm.getAsJsonObject("rotation").has(beat), "the straight is keyed at the strike beat " + beat);
        float pitch = arm.getAsJsonObject("rotation").getAsJsonObject(beat).getAsJsonArray("vector").get(0).getAsFloat();
        assertTrue(pitch < -75f && pitch > -95f, "a straight at full extension, pitch " + pitch);
        float elbow = arm.getAsJsonObject("position").getAsJsonObject(beat).getAsJsonArray("vector").get(1).getAsFloat();
        assertTrue(elbow < 0f, "the elbow is dropped (shoulder lowered) at the strike, y " + elbow);
        // Etching: two fingers trace across the ground: the arm sweeps (yaw) while pointing down.
        JsonObject etch = raw("earth_gauntlet_etching").getAsJsonObject("bones").getAsJsonObject("right_arm")
                .getAsJsonObject("rotation");
        float from = etch.getAsJsonObject("0.25").getAsJsonArray("vector").get(1).getAsFloat();
        float to = etch.getAsJsonObject("0.75").getAsJsonArray("vector").get(1).getAsFloat();
        assertTrue(to - from > 30f, "the tracing sweeps across the body: yaw " + from + " -> " + to);
    }

    @Test
    void slabShacklesBindsItsFourClipsAndTheBeatsMatchTheServer() throws IOException {
        assertTrue(CLIPS.keySet().containsAll(List.of("slab_shackles_windup", "slab_shackles_sink_loop",
                "slab_shackles_release", "slab_shackles_shackles")), "Slab Shackles' four clips: " + CLIPS.keySet());
        assertTrue(CLIPS.get("slab_shackles_sink_loop"), "earth sinking's press is the held loop");
        // The wrists clap shut (the arms meet: roll turns inward) exactly when the cuffs snap.
        JsonObject arm = raw("slab_shackles_release").getAsJsonObject("bones").getAsJsonObject("right_arm")
                .getAsJsonObject("rotation");
        String snap = String.valueOf(SlabShackles.STRIKE_SECONDS);
        assertTrue(arm.has(snap), "release must key the clap at the cuff snap " + snap);
        assertTrue(arm.getAsJsonObject(snap).getAsJsonArray("vector").get(2).getAsFloat() < 0f, "the clap closes inward");
        assertTrue(arm.getAsJsonObject("0.0").getAsJsonArray("vector").get(2).getAsFloat() > 20f, "from open, wide hands");
        JsonObject slabArm = raw("slab_shackles_shackles").getAsJsonObject("bones").getAsJsonObject("right_arm")
                .getAsJsonObject("rotation");
        String clap = String.valueOf(SlabShacklesSlabShackles.STRIKE_SECONDS);
        assertTrue(slabArm.has(clap), "shackles must key the clap on the slab clap tick " + clap);
        assertTrue(slabArm.getAsJsonObject(clap).getAsJsonArray("vector").get(2).getAsFloat() < 0f, "the arms meet");
        float length = raw("slab_shackles_shackles").get("animation_length").getAsFloat();
        assertTrue(length >= 1.0f && length <= 2.5f, "a signature move is 1 - 2.5 s, was " + length);
    }

    @Test
    void mireUsesItsChurnClipsAndEveryVariantHasItsOwnRelease() {
        assertTrue(CLIPS.keySet().containsAll(List.of("mire_windup", "mire_churn_loop", "mire_release",
                "mire_thick_mud", "mire_mudbending")), "Mire's five clips: " + CLIPS.keySet());
        assertEquals(Boolean.TRUE, CLIPS.get("mire_churn_loop"), "the churn is the hold loop");
        assertEquals("avatarbending:mire_thick_mud",
                Abilities.ANIMATIONS.get("avatarbending:mire_thick_mud").orElseThrow().release());
        assertEquals("avatarbending:mire_mudbending",
                Abilities.ANIMATIONS.get("avatarbending:mire_mudbending").orElseThrow().release());
        assertEquals(MireMudbending.LIFT_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:mire_mudbending"),
                "the bolus leaves on the push beat");
    }

    /** Spec #7: wrists rolling in small ALTERNATING circles - the two arms move in opposition in the loop. */
    @Test
    void theMireChurnRollsTheTwoArmsInOpposition() throws IOException {
        JsonObject bones = raw("mire_churn_loop").getAsJsonObject("bones");
        JsonObject right = bones.getAsJsonObject("right_arm").getAsJsonObject("rotation");
        JsonObject left = bones.getAsJsonObject("left_arm").getAsJsonObject("rotation");
        int opposed = 0;
        for (Map.Entry<String, JsonElement> kf : right.entrySet()) {
            float rp = kf.getValue().getAsJsonObject().getAsJsonArray("vector").get(0).getAsFloat();
            float lp = left.getAsJsonObject(kf.getKey()).getAsJsonArray("vector").get(0).getAsFloat();
            assertTrue(rp > -90f && rp < -30f && lp > -90f && lp < -30f, "palms stay low and forward over the ground: " + kf.getKey());
            if (Math.abs(rp - lp) > 6f) opposed++;
        }
        assertTrue(opposed >= 4, "the arms must circle half a turn apart, opposed keys: " + opposed);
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
            float lowest = 0f;
            for (Map.Entry<String, JsonElement> kf : body.getAsJsonObject("position").entrySet()) {
                lowest = Math.min(lowest, kf.getValue().getAsJsonObject().getAsJsonArray("vector").get(1).getAsFloat());
            }
            if (path.startsWith("sand_spout_")) continue; // spec #11: deliberately NOT Hung Gar (see sandSpout... below)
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
                // up to 1.5 s: a release may hold its follow-through before a slow recovery (Mire)
                assertTrue(length >= 0.8f && length <= 1.5f, e.getKey() + " release length " + length);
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

    /**
     * Earth spec #11: Sand Spout is "deliberately not Hung Gar" - weight high (the body never sinks,
     * it rises onto the toes), and both arms describe long spirals (big swings of both shoulder
     * pitch and roll through the loop).
     */
    @Test
    void sandSpoutClipsKeepTheWeightHighAndSpiralTheArms() throws IOException {
        assertTrue(CLIPS.keySet().containsAll(List.of("sand_spout_windup", "sand_spout_spiral_loop",
                "sand_spout_release", "sand_spout_compaction")), "Sand Spout's four clips: " + CLIPS.keySet());
        for (String path : CLIPS.keySet()) {
            if (!path.startsWith("sand_spout_")) continue;
            JsonObject body = raw(path).getAsJsonObject("bones").getAsJsonObject("body").getAsJsonObject("position");
            float lowest = 0f;
            float highest = 0f;
            for (Map.Entry<String, JsonElement> kf : body.entrySet()) {
                float y = kf.getValue().getAsJsonObject().getAsJsonArray("vector").get(1).getAsFloat();
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
            }
            assertTrue(lowest >= -0.3f, path + ": weight high - the body never sinks into a stance, lowest " + lowest);
            assertTrue(highest >= 0.5f, path + ": the body rises onto the toes, highest " + highest);
        }
        for (String arm : List.of("right_arm", "left_arm")) {
            JsonObject rot = raw("sand_spout_spiral_loop").getAsJsonObject("bones").getAsJsonObject(arm)
                    .getAsJsonObject("rotation");
            float pMin = 999f, pMax = -999f, rMin = 999f, rMax = -999f;
            for (Map.Entry<String, JsonElement> kf : rot.entrySet()) {
                var v = kf.getValue().getAsJsonObject().getAsJsonArray("vector");
                pMin = Math.min(pMin, v.get(0).getAsFloat());
                pMax = Math.max(pMax, v.get(0).getAsFloat());
                rMin = Math.min(rMin, Math.abs(v.get(2).getAsFloat()));
                rMax = Math.max(rMax, Math.abs(v.get(2).getAsFloat()));
            }
            assertTrue(pMax - pMin >= 90f && rMax - rMin >= 50f,
                    arm + " must describe a long spiral: pitch swing " + (pMax - pMin) + ", roll swing " + (rMax - rMin));
        }
        assertEquals(SandSpoutCompaction.LIFT_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:sand_spout_compaction"),
                "the compacted stone leaves on the push beat");
    }
}
