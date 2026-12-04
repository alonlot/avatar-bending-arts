package com.avatarbending.ability.water;

import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.AnimationPhase;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import dev.kosmx.playerAnim.core.util.Ease;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every waterbending clip and the {@link WaterAnimations} catalog (lane water-anim): the catalog covers
 * the whole roster, every clip it names exists and loads through playerAnimator's own parser, the
 * clips keep the rig contract (head and both legs keyed, whole ticks, eases the loader knows, the
 * phases join pose for pose) and the strike beat lies inside each release.
 */
class WaterAnimationClipTest {

    private static final String DIR = "/assets/avatarbending/player_animation/";
    private static final List<String> BONES =
            List.of("head", "torso", "right_arm", "left_arm", "right_leg", "left_leg", "body");
    private static final double EPS = 1e-6;

    private record Key(double[] v, String easing) {}

    private record Clip(String name, double length, boolean loop, Map<String, Map<String, TreeMap<Double, Key>>> bones) {
        TreeMap<Double, Key> keys(String bone, String channel) { return bones.get(bone).get(channel); }
        double[] first(String bone, String channel) { return keys(bone, channel).firstEntry().getValue().v; }
        double[] last(String bone, String channel) { return keys(bone, channel).lastEntry().getValue().v; }
    }

    private static String base(String clipId) {
        assertTrue(clipId.startsWith(WaterAnimations.CLIP_NAMESPACE), "namespaced clip id: " + clipId);
        return clipId.substring(WaterAnimations.CLIP_NAMESPACE.length());
    }

    private static Clip json(String name) throws Exception {
        try (InputStream in = WaterAnimationClipTest.class.getResourceAsStream(DIR + name + ".json")) {
            assertNotNull(in, "missing clip " + name);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject anims = root.getAsJsonObject("animations");
            assertEquals(Set.of(name), anims.keySet(), name + " holds exactly one animation named after its file");
            JsonObject anim = anims.getAsJsonObject(name);
            Map<String, Map<String, TreeMap<Double, Key>>> bones = new TreeMap<>();
            for (var bone : anim.getAsJsonObject("bones").entrySet()) {
                Map<String, TreeMap<Double, Key>> channels = new TreeMap<>();
                for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                    TreeMap<Double, Key> keys = new TreeMap<>();
                    for (var k : channel.getValue().getAsJsonObject().entrySet()) {
                        assertTrue(k.getValue().isJsonObject(), name + ": a bare-array keyframe is CONSTANT in the game");
                        JsonObject kf = k.getValue().getAsJsonObject();
                        var arr = kf.getAsJsonArray("vector");
                        double[] v = {arr.get(0).getAsDouble(), arr.get(1).getAsDouble(), arr.get(2).getAsDouble()};
                        keys.put(Double.parseDouble(k.getKey()), new Key(v, kf.has("easing") ? kf.get("easing").getAsString() : null));
                    }
                    channels.put(channel.getKey(), keys);
                }
                bones.put(bone.getKey(), channels);
            }
            return new Clip(name, anim.get("animation_length").getAsDouble(), anim.get("loop").getAsBoolean(), bones);
        }
    }

    private static KeyframeAnimation parsed(String name) throws Exception {
        try (InputStream in = WaterAnimationClipTest.class.getResourceAsStream(DIR + name + ".json")) {
            assertNotNull(in, "missing clip " + name);
            List<KeyframeAnimation> list = AnimationSerializing.deserializeAnimation(in);
            assertEquals(1, list.size(), name + " must parse into exactly one animation");
            return list.get(0);
        }
    }

    /** Every distinct clip the catalog names, with the phase it is used in. */
    private static Map<String, String> catalogClips() {
        Map<String, String> out = new TreeMap<>();
        for (WaterAnimations.Entry e : WaterAnimations.all()) {
            AnimationClipSet c = e.clips();
            out.put(base(c.windup()), "windup");
            out.put(base(c.release()), "release");
            if (c.loop() != null) out.put(base(c.loop()), "loop");
            if (c.modifier() != null) out.put(base(c.modifier()), "release");
        }
        // charged releases (the full water whip's twin lash) are catalog clips too
        AnimationBinding binding = new AnimationBinding();
        WaterAnimations.registerAll(binding);
        binding.forEachChargedRelease((id, clip) -> out.put(base(clip), "release"));
        return out;
    }

    @Test
    void theCatalogCoversExactlyTheRosterAndRegistersEveryId() {
        List<String> names = new ArrayList<>();
        for (WaterAnimations.Entry e : WaterAnimations.all()) names.add(e.ability());
        assertEquals(WaterAbilityIds.allNames(), names, "one entry per water ability, roster order");
        assertEquals(47, names.size());

        AnimationBinding binding = new AnimationBinding();
        WaterAnimations.registerAll(binding);
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            for (String n : f.names()) {
                String id = WaterAbilityIds.id(n);
                assertTrue(binding.get(id).isPresent(), "registered: " + id);
                assertEquals(Math.round(WaterAnimations.strikeSeconds(n) * 20), binding.strikeTicks(id), id);
                assertEquals(WaterAnimations.clipId(n, "release"), binding.clipFor(id, AnimationPhase.RELEASE).orElseThrow());
            }
            assertEquals(WaterAnimations.clipId(f.modifier(), "release"),
                    binding.clipFor(WaterAbilityIds.id(f.root()), AnimationPhase.MODIFIER).orElseThrow(),
                    "the root's modifier slot is its R variant's release");
            assertEquals(WaterAnimations.LOOP_FAMILIES.contains(f.root()),
                    binding.clipFor(WaterAbilityIds.id(f.root()), AnimationPhase.LOOP).isPresent(),
                    f.root() + ": a charge loop exactly when the root has hold-L");
        }
    }

    @Test
    void everyCatalogClipExistsAndLoadsThroughPlayerAnimatorsOwnParser() throws Exception {
        for (var c : catalogClips().entrySet()) {
            KeyframeAnimation anim = parsed(c.getKey());
            assertTrue(anim.endTick > 0, c.getKey() + " has a positive length");
            assertEquals(c.getValue().equals("loop"), anim.isInfinite, c.getKey() + " loops iff it is a charge loop");
        }
    }

    @Test
    void noWaterClipFileIsOrphaned() throws Exception {
        URL dir = WaterAnimationClipTest.class.getResource(DIR);
        assertNotNull(dir);
        Set<String> files = new HashSet<>();
        File[] list = new File(dir.toURI()).listFiles();
        assertNotNull(list);
        for (File f : list) {
            String n = f.getName();
            if (n.startsWith("water_") && n.endsWith(".json")) files.add(n.substring(0, n.length() - 5));
        }
        assertEquals(catalogClips().keySet(), files, "every water_*.json clip is named by the catalog and vice versa");
    }

    @Test
    void durationsAreSignatureLengthsOnWholeTicks() throws Exception {
        for (var c : catalogClips().entrySet()) {
            Clip clip = json(c.getKey());
            double lo = switch (c.getValue()) { case "windup" -> 0.8; case "loop" -> 1.0; default -> 0.9; };
            double hi = switch (c.getValue()) { case "windup" -> 1.6; case "loop" -> 2.5; default -> 2.5; };
            assertTrue(clip.length >= lo - EPS && clip.length <= hi + EPS,
                    clip.name + " is " + clip.length + " s, outside " + lo + ".." + hi);
            for (String bone : clip.bones.keySet()) {
                for (var ch : clip.bones.get(bone).entrySet()) {
                    assertEquals(0.0, ch.getValue().firstKey(), EPS, clip.name + " " + bone + " keyed from t = 0");
                    assertEquals(clip.length, ch.getValue().lastKey(), EPS, clip.name + " " + bone + " keyed to the end");
                    for (double t : ch.getValue().keySet()) {
                        assertEquals((int) (Float.parseFloat(Double.toString(t)) * 20f), t * 20, 1e-4,
                                clip.name + ": key " + t + " is not a whole tick");
                    }
                }
            }
        }
    }

    @Test
    void headAndBothLegsAreKeyedInEveryClipAndTheLoaderSeesThem() throws Exception {
        for (String name : catalogClips().keySet()) {
            Clip clip = json(name);
            assertEquals(Set.copyOf(BONES), clip.bones.keySet(), name + " keys every rig bone");
            KeyframeAnimation anim = parsed(name);
            for (String part : List.of("head", "rightLeg", "leftLeg")) {
                KeyframeAnimation.StateCollection p = anim.getPart(part);
                assertTrue(p.pitch.isEnabled() && p.pitch.getKeyFrames().size() >= 2, name + " keys " + part);
            }
            // the head and legs actually move (a keyed-but-frozen head is not "keyed")
            for (String bone : List.of("head", "right_leg", "left_leg")) {
                double range = 0;
                for (Key a : clip.keys(bone, "rotation").values()) {
                    for (Key b : clip.keys(bone, "rotation").values()) {
                        for (int i = 0; i < 3; i++) range = Math.max(range, Math.abs(a.v[i] - b.v[i]));
                    }
                }
                assertTrue(range >= 1.0, name + ": " + bone + " moves (range " + range + " deg)");
            }
        }
    }

    @Test
    void everyEaseIsOneTheLoaderKnowsAndTheSetUsesAtLeastThree() throws Exception {
        Set<String> used = new LinkedHashSet<>();
        for (String name : catalogClips().keySet()) {
            Clip clip = json(name);
            for (var bone : clip.bones.values()) {
                for (var ch : bone.values()) {
                    for (Key k : ch.values()) {
                        if (k.easing == null) continue;
                        used.add(k.easing);
                        if (k.easing.equals("step")) continue;
                        String e = k.easing.toUpperCase(Locale.ROOT);
                        if (e.startsWith("EASE")) e = e.substring(4);
                        String finalE = e;
                        assertDoesNotThrow(() -> Ease.valueOf(finalE),
                                name + ": unknown ease " + k.easing + " (the game would silently use LINEAR)");
                    }
                }
            }
        }
        used.remove("linear");
        assertTrue(used.size() >= 3, "varied easing across the water clips, got " + used);
    }

    @Test
    void thePhasesJoinPoseForPose() throws Exception {
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            AnimationClipSet root = WaterAnimations.clips(f.root());
            Clip windup = json(base(root.windup()));
            for (String bone : BONES) {
                for (String ch : windup.bones.get(bone).keySet()) {
                    assertArrayEquals(new double[] {0, 0, 0}, windup.first(bone, ch), EPS,
                            windup.name + " starts from neutral: " + bone + "." + ch);
                }
            }
            List<Clip> next = new ArrayList<>();
            if (root.loop() != null) next.add(json(base(root.loop())));
            for (String n : f.names()) next.add(json(base(WaterAnimations.clips(n).release())));
            for (Clip c : next) {
                for (String bone : BONES) {
                    for (String ch : windup.bones.get(bone).keySet()) {
                        assertModEquals(windup.last(bone, ch), c.first(bone, ch),
                                windup.name + " end == " + c.name + " start: " + bone + "." + ch);
                        if (c.loop) {
                            assertModEquals(c.first(bone, ch), c.last(bone, ch), c.name + " loops seamlessly: " + bone + "." + ch);
                        } else {
                            assertArrayEquals(new double[] {0, 0, 0}, c.last(bone, ch), EPS,
                                    c.name + " recovers to neutral: " + bone + "." + ch);
                        }
                    }
                }
            }
        }
    }

    /** Equal vectors, rotations allowed to differ by whole turns (the propeller loop). */
    private static void assertModEquals(double[] a, double[] b, String msg) {
        for (int i = 0; i < 3; i++) {
            double d = (a[i] - b[i]) % 360.0;
            if (d > 180) d -= 360;
            if (d < -180) d += 360;
            assertEquals(0.0, d, EPS, msg + " [" + i + "]");
        }
    }

    @Test
    void theWeightShiftsInEveryTaiChiRelease() throws Exception {
        for (WaterAnimations.Entry e : WaterAnimations.all()) {
            Clip c = json(base(e.clips().release()));
            double range = 0;
            for (Key a : c.keys("body", "position").values()) {
                for (Key b : c.keys("body", "position").values()) {
                    range = Math.max(range, Math.max(Math.abs(a.v[1] - b.v[1]), Math.abs(a.v[2] - b.v[2])));
                }
            }
            assertTrue(range >= 0.5, c.name + ": the body (weight) moves at least half a pixel, was " + range);
        }
    }

    @Test
    void theStrikeLandsInsideEachReleaseOnAWholeTick() throws Exception {
        for (WaterAnimations.Entry e : WaterAnimations.all()) {
            Clip release = json(base(e.clips().release()));
            float s = e.strikeSeconds();
            assertTrue(s > 0f && s < release.length - 0.1, e.ability() + ": strike " + s + " inside " + release.length);
            assertEquals(Math.round(s * 20), s * 20, 1e-4, e.ability() + ": strike on a whole tick");
        }
    }

    @Test
    void lookupsAcceptIdsAndNamesAndRejectStrangers() {
        assertSame(WaterAnimations.entry("water_whip"), WaterAnimations.entry("avatarbending:water_whip"));
        assertEquals("avatarbending:water_stream_the_water_windup", WaterAnimations.clipId("stream_the_water", "windup"));
        assertEquals("avatarbending:water_bullet_release", WaterAnimations.clipId("water_bullet", "release"));
        assertThrows(IllegalArgumentException.class, () -> WaterAnimations.entry("fire_whip"));
    }
}
