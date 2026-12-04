package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.SeismicOverlayStyle;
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

    /**
     * The spec's other declared upright exception (earth spec #10): dust-stepping is "the elegant
     * one: upright, chin level, an unhurried walking cadence", so its clips do not sink either.
     */
    private static final List<String> UPRIGHT_PREFIXES = List.of(DAI_LI_PREFIX, "dust_cloud_dust_stepping", "dust_cloud_step_");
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
        // Dust-stepping's walk / float on air: played by the client off the synced status.
        for (String pose : DustCloudDustStepping.POSE_CLIPS) put(pose, true);
        // The war hammer's overhead swing: its binding id is not an ability (the root names it when a hammer is held).
        Abilities.ANIMATIONS.get(EarthquakeStomp.HAMMER_BINDING).ifPresent(set -> put(set.release(), false));
        // Earth Fists' low kick: its own animation-only binding, started by the ability on a downward look.
        Abilities.ANIMATIONS.get(EarthFists.KICK_BINDING).ifPresent(set -> put(set.release(), false));
        // Rock Column's flying island: its own animation-only binding, started by the ground shift on a Jing-full release.
        Abilities.ANIMATIONS.get(RockColumnGroundShift.ISLAND_BINDING).ifPresent(set -> put(set.release(), false));
        // Mire's mud surge: its own animation-only binding, started by mudbending on a Jing-full release.
        Abilities.ANIMATIONS.get("avatarbending:mire_mud_surge").ifPresent(set -> put(set.release(), false));
        // Charged release clips (a hold's own release, e.g. Rock Column's rut stream).
        Abilities.ANIMATIONS.forEachChargedRelease((id, clip) -> {
            if (id.startsWith(NS) && Abilities.REGISTRY.get(id).map(x -> x.element() == Element.EARTH).orElse(false)) {
                put(clip, false);
            }
        });
        // Earth Wave's ride and elevator poses: played by the client off the synced vehicle.
        for (String pose : EarthWave.POSE_CLIPS) put(pose, true);
        // Line skating's pose: held by the client while the LINE_SKATING status is on.
        put(Metalbending.LINE_SKATING_CLIP, true);
        // Sand sailing's pose: held by the client while the SAND_SAILING status is on.
        put(SandSpoutSail.LOOP_CLIP, true);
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
        assertTrue(CLIPS.keySet().containsAll(List.of("seismic_sense_windup", "seismic_sense_release",
                "seismic_sense_truth_seeing", "seismic_sense_cavity_probe", "seismic_sense_still")), CLIPS.keySet().toString());
        assertTrue(CLIPS.keySet().containsAll(List.of("dust_cloud_windup", "dust_cloud_shimmy", "dust_cloud_storm",
                "dust_cloud_step_windup", "dust_cloud_dust_stepping", "dust_cloud_step_walk", "dust_cloud_step_float")),
                CLIPS.keySet().toString());
        assertTrue(CLIPS.keySet().containsAll(List.of("rock_column_windup", "rock_column_charge_loop",
                "rock_column_release", "rock_column_ground_shift", "rock_column_stream")), "" + CLIPS.keySet());
        assertTrue(CLIPS.keySet().containsAll(List.of("earth_wave_windup", "earth_wave_charge_loop", "earth_wave_release",
                "earth_wave_ride", "earth_wave_outward_surge", "earth_wave_earth_elevator", "earth_wave_elevator_ride",
                "earth_wave_stair_fold")), "Earth Wave's eight clips are bound or posed: " + CLIPS.keySet());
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
        // ...and the caster stays upright: no bow forward, the arm hangs down towards the ground.
        JsonObject etchBones = raw("earth_gauntlet_etching").getAsJsonObject("bones");
        for (String t : List.of("0.25", "0.5", "0.75")) {
            JsonObject torso = etchBones.getAsJsonObject("torso").getAsJsonObject("rotation");
            assertTrue(torso.has(t), "torso keyed at " + t);
            assertTrue(Math.abs(torso.getAsJsonObject(t).getAsJsonArray("vector").get(0).getAsFloat()) <= 3f,
                    "an upright torso, not a bow, at " + t);
            float head = etchBones.getAsJsonObject("head").getAsJsonObject("rotation").getAsJsonObject(t)
                    .getAsJsonArray("vector").get(0).getAsFloat();
            assertTrue(Math.abs(head) <= 14f, "the head only glances down at " + t + ", was " + head);
            float armPitch = etch.getAsJsonObject(t).getAsJsonArray("vector").get(0).getAsFloat();
            assertTrue(armPitch > -30f && armPitch <= 5f, "two fingers pointing at the ground at " + t + ", pitch " + armPitch);
        }
    }

    @Test
    void slabShacklesCuffClapHasAnticipationAndComesSixTicksBeforeTheCuffsClose() throws IOException {
        assertTrue(SlabShackles.STRIKE_SECONDS >= 0.3f && SlabShackles.STRIKE_SECONDS <= 0.4f,
                "tap anticipation 0.3 - 0.4 s, was " + SlabShackles.STRIKE_SECONDS);
        // the cast fires on the clap; the cuffs close this many ticks later
        assertEquals(6, com.avatarbending.core.earth.SlabShacklesRules.CUFF_SNAP_TICK, "the cuffs close 0.3 s after the clap");
        JsonObject bones = raw("slab_shackles_release").getAsJsonObject("bones");
        for (String side : List.of("right_arm", "left_arm")) {
            JsonObject rot = bones.getAsJsonObject(side).getAsJsonObject("rotation");
            assertTrue(rot.has(String.valueOf(SlabShackles.STRIKE_SECONDS)), side + " claps on the cast beat");
        }
    }

    @Test
    void earthWallIsADoubleIronBridgeWithFourTenthsOfASecondOfAnticipation() throws IOException {
        JsonObject bones = raw("earth_wall_release").getAsJsonObject("bones");
        String beat = String.valueOf(EarthWall.STRIKE_SECONDS);
        assertTrue(EarthWall.STRIKE_SECONDS >= 0.4f, "the bridge lands no sooner than 0.4 s into the clip");
        float[] right = new float[3], left = new float[3];
        for (String side : List.of("right_arm", "left_arm")) {
            JsonObject rot = bones.getAsJsonObject(side).getAsJsonObject("rotation");
            assertTrue(rot.has(beat), side + " is keyed at the bridge beat " + beat);
            var v = rot.getAsJsonObject(beat).getAsJsonArray("vector");
            float[] out = side.startsWith("right") ? right : left;
            for (int i = 0; i < 3; i++) out[i] = v.get(i).getAsFloat();
        }
        assertTrue(right[0] < -75f && right[0] > -95f && left[0] < -75f && left[0] > -95f,
                "both forearms at chest height, pitch " + right[0] + " / " + left[0]);
        assertTrue(Math.abs(right[1]) >= 15f && Math.abs(left[1]) >= 15f && right[1] * left[1] < 0f,
                "both arms cross the centre line (mirrored yaw), " + right[1] + " / " + left[1]);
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
    void earthquakeStompBindsItsSixClips() {
        assertTrue(CLIPS.keySet().containsAll(List.of("earthquake_stomp_windup", "earthquake_stomp_charge_loop",
                "earthquake_stomp_release", "earthquake_stomp_fissure", "earthquake_stomp_hammer",
                "earthquake_stomp_earth_bomb")), "Earthquake Stomp's six clips are bound: " + CLIPS.keySet());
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
            if (UPRIGHT_PREFIXES.stream().anyMatch(path::startsWith)) continue; // upright (spec exceptions)
            if (path.startsWith(STILLNESS_PREFIX)) continue; // seismic stillness (spec exception)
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
    void theShimmyStampsOnTheServersDustBeatsAndTheClimbPlantsOnThePillars() throws IOException {
        JsonObject shimmy = raw("dust_cloud_shimmy").getAsJsonObject("bones");
        for (int i = 0; i < DustCloud.STAMP_TICKS.length; i++) {
            String beat = String.valueOf(DustCloud.STAMP_TICKS[i] / 20f);
            String leg = i % 2 == 0 ? "right_leg" : "left_leg";
            assertTrue(shimmy.getAsJsonObject(leg).getAsJsonObject("rotation").has(beat),
                    "stamp " + i + " must slam the " + leg + " down on the dust beat " + beat);
            assertTrue(shimmy.getAsJsonObject("body").getAsJsonObject("position").has(beat),
                    "and drop the body through it");
        }
        JsonObject climb = raw("dust_cloud_dust_stepping").getAsJsonObject("bones");
        for (int n = 1; n <= com.avatarbending.core.earth.DustCloudRules.CLIMB_STRIDES; n++) {
            String plant = String.valueOf(n * com.avatarbending.core.earth.DustCloudRules.CLIMB_STRIDE_TICKS / 20f);
            assertTrue(climb.getAsJsonObject("left_leg").getAsJsonObject("rotation").has(plant),
                    "a foot is planted on the pillar at " + plant);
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
    void theTapIsAReadableKneeLiftAndStampBeforeThePunch() throws IOException {
        Abilities.bootstrap();
        JsonObject bones = raw("earth_fists_release").getAsJsonObject("bones");
        JsonObject leg = bones.getAsJsonObject("right_leg").getAsJsonObject("rotation");
        String stamp = String.valueOf(EarthFists.STAMP_SECONDS);
        assertTrue(EarthFists.STAMP_SECONDS >= 0.3f && EarthFists.STAMP_SECONDS <= 0.4f,
                "0.3 - 0.4 s of anticipation before the rock rises, was " + EarthFists.STAMP_SECONDS);
        assertTrue(leg.has(stamp), "the stamp is keyed at " + stamp);
        // the lead knee is up (a hip-high lift: the leg raised past 60 degrees forward) before the stamp...
        float lift = Float.MAX_VALUE;
        for (String k : leg.keySet()) {
            if (Float.parseFloat(k) < EarthFists.STAMP_SECONDS) {
                lift = Math.min(lift, leg.getAsJsonObject(k).getAsJsonArray("vector").get(0).getAsFloat());
            }
        }
        assertTrue(lift <= -60f && lift >= -95f, "knee lifted to about hip height before the stamp, pitch " + lift);
        // ...and the foot is back down in the horse stance on the stamp (forward-angled like the deep stance, not raised)
        float down = leg.getAsJsonObject(stamp).getAsJsonArray("vector").get(0).getAsFloat();
        assertTrue(down > -40f, "planted on the stamp beat, pitch " + down);
        // the rock's first move is the stamp; it pops out in 2 ticks (show 1-2), hangs 4, the punch follows (fight-feel 2.3:
        // same claim as before, the rock leaves on the stamp and is met on the punch beat, the rise now 2 ticks + a hover)
        assertEquals(EarthFists.STAMP_TICKS + EarthFists.RISE_TICKS + EarthFists.HOVER_TICKS, EarthFists.LIFT_TICKS);
        assertEquals(2, EarthFists.RISE_TICKS, "the rock comes out of the ground in 1-2 ticks");
        assertEquals(4, EarthFists.HOVER_TICKS);
        // a hold's release has no stamp: the charge already stands in the stance
        assertEquals(EarthFists.CHARGED_LIFT_TICKS, Math.round(EarthFists.CHARGED_STRIKE_SECONDS * 20f));
        JsonObject chargedArm = raw("earth_fists_release_charged").getAsJsonObject("bones").getAsJsonObject("right_arm")
                .getAsJsonObject("rotation");
        assertEquals(-90f, chargedArm.getAsJsonObject(String.valueOf(EarthFists.CHARGED_STRIKE_SECONDS))
                .getAsJsonArray("vector").get(0).getAsFloat(), 1e-4f, "the hold's punch lands on its own beat");
        assertEquals("avatarbending:earth_fists_release_charged", Abilities.ANIMATIONS.clipFor(
                "avatarbending:earth_fists", com.avatarbending.primitive.AnimationPhase.CHARGED_RELEASE).orElseThrow());
        assertEquals(com.avatarbending.primitive.AnimationPhase.CHARGED_RELEASE,
                Abilities.ANIMATIONS.releasePhase("avatarbending:earth_fists", 1f));
        assertEquals(com.avatarbending.primitive.AnimationPhase.RELEASE,
                Abilities.ANIMATIONS.releasePhase("avatarbending:earth_fists", 0f));
    }

    @Test
    void theKickSweepsTheLegForwardOnTheKickBeat() throws IOException {
        Abilities.bootstrap();
        assertEquals(EarthFists.KICK_TICKS, Abilities.ANIMATIONS.strikeTicks(EarthFists.KICK_BINDING));
        assertEquals(EarthFists.KICK_CLIP, Abilities.ANIMATIONS.get(EarthFists.KICK_BINDING).orElseThrow().release());
        JsonObject leg = raw("earth_fists_kick").getAsJsonObject("bones").getAsJsonObject("right_leg")
                .getAsJsonObject("rotation");
        float wind = leg.getAsJsonObject("0.2").getAsJsonArray("vector").get(0).getAsFloat();
        float hit = leg.getAsJsonObject(String.valueOf(EarthFists.KICK_STRIKE_SECONDS)).getAsJsonArray("vector").get(0).getAsFloat();
        assertTrue(wind > 10f, "the leg winds back first, pitch " + wind);
        assertTrue(hit < -40f, "the leg has swept forward on the kick beat, pitch " + hit);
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
    void seismicSenseHoldsStillButItsCastsAreRootedStomps() throws IOException {
        // The held sense: only the breathing moves - head and legs are keyed but never move.
        JsonObject still = raw("seismic_sense_still").getAsJsonObject("bones");
        for (String bone : List.of("head", "right_leg", "left_leg")) {
            for (int axis = 0; axis < 3; axis++) {
                assertEquals(0f, range(still, bone, "rotation", axis), 1e-4f, "seismic_sense_still: " + bone + " must not move");
            }
        }
        assertTrue(range(still, "torso", "rotation", 0) > 0.5f, "the breath must lift the chest");
        // The sense's windup hangs still: head level, arms hanging.
        JsonObject windup = raw("seismic_sense_windup").getAsJsonObject("bones");
        assertEquals(0f, range(windup, "head", "rotation", 0), 1e-4f, "windup: head level");
        for (String arm : List.of("right_arm", "left_arm")) {
            assertTrue(range(windup, arm, "rotation", 0) <= 6f, "windup: " + arm + " must hang still");
        }
        // The release is a real stomp: knee lift (a big leg swing), the landing keyed at the tap beat,
        // the weight sinking and the head dipping, held longer than a tap.
        JsonObject release = raw("seismic_sense_release").getAsJsonObject("bones");
        assertTrue(range(release, "right_leg", "rotation", 0) >= 40f, "the knee lifts high before the stomp");
        String beat = String.valueOf(SeismicSenseToggle.TAP_SECONDS);
        assertTrue(release.getAsJsonObject("right_leg").getAsJsonObject("rotation").has(beat),
                "the right leg must be keyed at the stomp beat " + beat);
        assertTrue(range(release, "body", "position", 1) >= 2.5f, "the weight drops into the stance");
        assertTrue(range(release, "head", "rotation", 0) >= 10f, "the head dips with the stomp");
        assertEquals(SeismicOverlayStyle.REVEAL_TOGGLE_TICKS, Math.round(SeismicSenseToggle.TAP_SECONDS * 20f),
                "the overlay is revealed on the landing");
        assertTrue(length("seismic_sense_release") >= 1.2f, "a stomp of over a second, not a tap");
        // Truth-seeing plants the foot at 0.4 s and holds the stance through the read.
        JsonObject truth = raw("seismic_sense_truth_seeing").getAsJsonObject("bones");
        assertTrue(range(truth, "right_leg", "rotation", 0) >= 10f, "the foot is planted forward");
        assertTrue(range(truth, "body", "position", 1) >= 1.5f, "the weight drops onto the planted foot");
        assertTrue(length("seismic_sense_truth_seeing") >= 3.5f, "the stance is held through the read");
        // The probe is the heaviest stomp.
        JsonObject probe = raw("seismic_sense_cavity_probe").getAsJsonObject("bones");
        assertTrue(range(probe, "right_leg", "rotation", 0) >= 50f, "a high knee lift");
        assertTrue(range(probe, "body", "position", 1) >= 3.5f, "a heavy landing");
        assertTrue(range(probe, "head", "rotation", 0) >= 15f, "the head tips down to listen");
        assertEquals(SeismicOverlayStyle.REVEAL_PROBE_TICKS, 12, "the probe lands at 0.6 s");
        assertTrue(probe.getAsJsonObject("right_leg").getAsJsonObject("rotation").has("0.6"), "keyed at the landing");
    }

    private static float length(String clip) throws IOException {
        return raw(clip).get("animation_length").getAsFloat();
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
            // sand sailing is the declared low-stance exception: a wide, low run with both arms thrown back
            if (!path.startsWith("sand_spout_") || path.startsWith("sand_spout_sail")) continue;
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
        assertTrue(CLIPS.keySet().containsAll(List.of("sand_spout_sail", "sand_spout_sail_loop")), "sand sailing's two clips");
        for (String path : List.of("sand_spout_sail", "sand_spout_sail_loop")) {
            JsonObject body = raw(path).getAsJsonObject("bones").getAsJsonObject("body").getAsJsonObject("position");
            float lowest = 0f;
            for (Map.Entry<String, JsonElement> kf : body.entrySet()) {
                lowest = Math.min(lowest, kf.getValue().getAsJsonObject().getAsJsonArray("vector").get(1).getAsFloat());
            }
            assertTrue(lowest <= -1.0f, path + ": a low stance, lowest " + lowest);
            for (String arm : List.of("right_arm", "left_arm")) {
                float maxPitch = -999f;
                for (Map.Entry<String, JsonElement> kf : raw(path).getAsJsonObject("bones").getAsJsonObject(arm)
                        .getAsJsonObject("rotation").entrySet()) {
                    maxPitch = Math.max(maxPitch, kf.getValue().getAsJsonObject().getAsJsonArray("vector").get(0).getAsFloat());
                }
                assertTrue(maxPitch >= 55f, path + " " + arm + " is thrust back behind the body, max pitch " + maxPitch);
            }
        }
        assertEquals(SandSpoutCompaction.LIFT_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:sand_spout_compaction"),
                "the compacted stone leaves on the push beat");
    }
}
