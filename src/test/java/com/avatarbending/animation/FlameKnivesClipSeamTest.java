package com.avatarbending.animation;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Flame Knives' release clips must start exactly where the shared guard windup ends (the hand-off
 * seam), or the player snaps between poses when the hold turns into a cast. Reads the raw clip
 * JSON, so it guards the numbers that were authored, not a Java mirror (there is none by design).
 */
class FlameKnivesClipSeamTest {
    private static final List<String> RELEASES = List.of(
            "flame_knives_release", "flame_knives_blowtorch_release", "flame_knives_heat_touch_release");

    private static JsonObject bones(String clip) throws Exception {
        String path = "/assets/avatarbending/player_animation/" + clip + ".json";
        try (InputStream in = FlameKnivesClipSeamTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            return root.getAsJsonObject("animations").getAsJsonObject(clip).getAsJsonObject("bones");
        }
    }

    private static double[] vector(JsonObject keyframe) {
        var a = keyframe.getAsJsonArray("vector");
        return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    /** The keyframe with the smallest (first) or largest (last) time. */
    private static JsonObject keyAt(JsonObject channel, boolean first) {
        String best = null;
        for (Map.Entry<String, JsonElement> e : channel.entrySet()) {
            double t = Double.parseDouble(e.getKey());
            if (best == null || (first ? t < Double.parseDouble(best) : t > Double.parseDouble(best))) {
                best = e.getKey();
            }
        }
        return channel.getAsJsonObject(best);
    }

    @Test
    void everyReleaseStartsWhereTheWindupEnds() throws Exception {
        JsonObject windup = bones("flame_knives_windup");
        for (String release : RELEASES) {
            JsonObject rb = bones(release);
            for (String bone : windup.keySet()) {
                assertTrue(rb.has(bone), release + " must key bone " + bone);
                for (String chan : windup.getAsJsonObject(bone).keySet()) {
                    assertTrue(rb.getAsJsonObject(bone).has(chan), release + " must key " + bone + "." + chan);
                    double[] end = vector(keyAt(windup.getAsJsonObject(bone).getAsJsonObject(chan), false));
                    double[] start = vector(keyAt(rb.getAsJsonObject(bone).getAsJsonObject(chan), true));
                    assertArrayEquals(end, start, 1e-9,
                            release + " " + bone + "." + chan + " must start at the windup's last pose");
                }
            }
        }
    }

    @Test
    void everyClipKeysEveryChannelFromTimeZero() throws Exception {
        for (String clip : List.of("flame_knives_windup", "flame_knives_release",
                "flame_knives_blowtorch_release", "flame_knives_heat_touch_release")) {
            JsonObject b = bones(clip);
            for (String bone : b.keySet()) {
                for (String chan : b.getAsJsonObject(bone).keySet()) {
                    assertTrue(b.getAsJsonObject(bone).getAsJsonObject(chan).has("0.0"),
                            clip + " " + bone + "." + chan + " must be keyed at t=0");
                }
            }
        }
    }

    @Test
    void theSlashReallyCrossesTheBody() throws Exception {
        // The primary release's striking arm must sweep its yaw from outside (+) to across the
        // body (-): a slash, not a punch. Guards against a sign slip in the arm yaw.
        JsonObject arm = bones("flame_knives_release").getAsJsonObject("right_arm").getAsJsonObject("rotation");
        double startYaw = vector(keyAt(arm, true))[1];
        double strikeYaw = vector(arm.getAsJsonObject("0.1"))[1];
        assertTrue(startYaw > 30, "the knife hand starts wound out to the right, yaw " + startYaw);
        assertTrue(strikeYaw < -20, "and cuts across to the left, yaw " + strikeYaw);
    }
}
