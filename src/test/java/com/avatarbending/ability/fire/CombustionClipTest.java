package com.avatarbending.ability.fire;

import com.avatarbending.core.fire.CombustionRules;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/** Structural guards for Combustion's clips: the strike beat equals the rules constant, whole-tick keys, a held wide stance, a clean recovery. */
class CombustionClipTest {
    private static JsonObject animation(String clip) throws IOException {
        try (InputStream in = CombustionClipTest.class.getResourceAsStream("/assets/avatarbending/player_animation/" + clip + ".json")) {
            assertNotNull(in, "missing clip " + clip);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return root.getAsJsonObject("animations").getAsJsonObject(clip);
        }
    }

    private static TreeMap<Double, double[]> channel(String clip, String bone, String channel) throws IOException {
        TreeMap<Double, double[]> out = new TreeMap<>();
        for (Map.Entry<String, com.google.gson.JsonElement> k : animation(clip).getAsJsonObject("bones")
                .getAsJsonObject(bone).getAsJsonObject(channel).entrySet()) {
            var v = k.getValue().getAsJsonObject().getAsJsonArray("vector");
            out.put(Double.parseDouble(k.getKey()), new double[]{v.get(0).getAsDouble(), v.get(1).getAsDouble(), v.get(2).getAsDouble()});
        }
        return out;
    }

    // Red if: the head's snap keyframe in the release clip moves off the rules' strike beat.
    @Test
    void theReleaseClipStrikesOnTheRulesBeat() throws IOException {
        var head = channel("combustion_release", "head", "rotation");
        assertTrue(head.containsKey(Double.parseDouble(Float.toString(CombustionRules.STRIKE_SECONDS))), "head key at the strike beat " + head.keySet());
        assertEquals(3, CombustionRules.STRIKE_TICKS);
        assertTrue(head.get(Double.parseDouble(Float.toString(CombustionRules.STRIKE_SECONDS)))[0] > 10, "the head snaps forward (pitch down)");
    }

    // Red if: a key time is not a whole server tick, or a clip does not end back at the neutral pose.
    @Test
    void keysAreWholeTicksAndTheReleaseRecovers() throws IOException {
        for (String clip : new String[]{"combustion_charge", "combustion_charge_loop", "combustion_release"}) {
            for (var bone : animation(clip).getAsJsonObject("bones").entrySet()) {
                for (var ch : bone.getValue().getAsJsonObject().entrySet()) {
                    for (String t : ch.getValue().getAsJsonObject().keySet()) {
                        double ticks = Double.parseDouble(t) * 20.0;
                        assertEquals(Math.rint(ticks), ticks, 1e-6, clip + " " + bone.getKey() + " key " + t);
                    }
                }
            }
        }
        for (String bone : new String[]{"head", "torso", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            var last = channel("combustion_release", bone, "rotation").lastEntry().getValue();
            assertArrayEquals(new double[]{0, 0, 0}, last, 1e-9, bone + " recovers to neutral");
        }
    }

    // Red if: the charge no longer reads as a held wide stance with the chest out (legs wide, torso pitched back, arms low and out).
    @Test
    void theChargeIsAHeldWideStanceWithTheChestOut() throws IOException {
        for (String clip : new String[]{"combustion_charge", "combustion_charge_loop"}) {
            var pose = channel(clip, "right_leg", "rotation").lastEntry().getValue();
            assertTrue(pose[2] >= 20, clip + " legs wide");
            assertTrue(channel(clip, "torso", "rotation").lastEntry().getValue()[0] < -5, clip + " torso pitched back");
            assertTrue(channel(clip, "right_arm", "rotation").lastEntry().getValue()[2] >= 25, clip + " arm out");
        }
        // the pose is reached inside the minimum charge (0.6 s) and held
        assertTrue(channel("combustion_charge", "torso", "rotation").ceilingKey(0.3) <= 0.6);
        assertTrue(animation("combustion_charge_loop").get("loop").getAsBoolean());
        for (var v : channel("combustion_charge_loop", "torso", "rotation").values()) assertTrue(v[0] < -5, "chest stays out through the loop");
    }
}
