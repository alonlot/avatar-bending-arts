package com.avatarbending.animation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Task 11: the glider hanging pose (client/anim GlidePoseAnimator plays it while a player glides).
 * Pins what silently drifts: it parses and loops seamlessly, the body leans forward (JSON body X
 * positive = forward lean, see FlameCharge), the arms stay straight up in the WORLD (body lean +
 * arm pitch = 180, which is what the open glider's display transform in gen_air_staff.py assumes,
 * with the roll GliderPoseRenderer.ARM_ROLL = 0.2 rad), and the legs trail back.
 */
class GliderClipTest {
    private static final String CLIP = "air_glider_glide";
    private static final double ARM_ROLL_DEGREES = Math.toDegrees(0.2);

    private static JsonObject animation() throws IOException {
        try (InputStream in = GliderClipTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + CLIP + ".json")) {
            assertNotNull(in, "missing clip " + CLIP);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return root.getAsJsonObject("animations").getAsJsonObject(CLIP);
        }
    }

    private static TreeMap<Double, double[]> rotation(String bone) throws IOException {
        TreeMap<Double, double[]> frames = new TreeMap<>();
        var keys = animation().getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject("rotation");
        for (var key : keys.entrySet()) {
            var vec = key.getValue().getAsJsonObject().getAsJsonArray("vector");
            frames.put(Double.parseDouble(key.getKey()),
                    new double[]{vec.get(0).getAsDouble(), vec.get(1).getAsDouble(), vec.get(2).getAsDouble()});
        }
        return frames;
    }

    @Test
    void itParsesThroughPlayerAnimatorAndLoops() throws IOException {
        try (InputStream in = GliderClipTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + CLIP + ".json")) {
            List<KeyframeAnimation> parsed = AnimationSerializing.deserializeAnimation(in);
            assertEquals(1, parsed.size());
            assertTrue(parsed.get(0).endTick > 0);
            assertTrue(parsed.get(0).isInfinite, "a glide pose loops for as long as the glide lasts");
        }
        assertTrue(animation().get("loop").getAsBoolean());
    }

    @Test
    void everyBoneLoopsWithoutASeam() throws IOException {
        for (String bone : List.of("right_arm", "left_arm", "right_leg", "left_leg", "body", "torso")) {
            TreeMap<Double, double[]> r = rotation(bone);
            assertArrayEquals(r.firstEntry().getValue(), r.lastEntry().getValue(), 1e-9, bone + " seam");
            for (double t : r.keySet()) assertEquals(Math.rint(t * 20), t * 20, 1e-9, bone + " whole ticks");
        }
    }

    @Test
    void theBodyLeansForwardAndTheArmsHoldTheGliderStraightOverhead() throws IOException {
        TreeMap<Double, double[]> body = rotation("body");
        for (Map.Entry<Double, double[]> e : body.entrySet()) {
            double lean = e.getValue()[0];
            assertTrue(lean >= 65 && lean <= 75, "body pitched forward under the glider at " + e.getKey());
            for (String arm : List.of("right_arm", "left_arm")) {
                double[] a = rotation(arm).get(e.getKey());
                assertNotNull(a, arm + " keyed with the body at " + e.getKey());
                assertEquals(180.0, lean + a[0], 0.5, arm + " vertical in the world at " + e.getKey());
                assertEquals(ARM_ROLL_DEGREES, Math.abs(a[2]), 1.5, arm + " roll matches the held-glider pose");
            }
            assertTrue(rotation("right_arm").get(e.getKey())[2] > 0, "right arm rolls outward (+)");
            assertTrue(rotation("left_arm").get(e.getKey())[2] < 0, "left arm rolls outward (-)");
        }
    }

    @Test
    void theLegsTrailBackTowardTheStabilisers() throws IOException {
        for (String leg : List.of("right_leg", "left_leg")) {
            for (double[] v : rotation(leg).values()) assertTrue(v[0] > 5, leg + " trails back");
        }
    }
}
