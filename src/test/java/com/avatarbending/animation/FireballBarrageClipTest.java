package com.avatarbending.animation;

import com.avatarbending.ability.fire.FireballBarrageCurve;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fireball Barrage's three clips (Plan 1D task 7), checked against the raw JSON that was authored
 * (there is no Java mirror by design): the hand-off seam from the chamber windup, whole-tick key
 * times, every channel keyed from t = 0, and - the point of the abilities' timing - that the jabs
 * in the clips land on the beats at which the volley throws its darts
 * ({@link FireballBarrageCurve#jabTick}), so the animation cannot drift away from the gameplay.
 */
class FireballBarrageClipTest {

    private static final String WINDUP = "fireball_barrage_windup";
    private static final String RELEASE = "fireball_barrage_release";
    private static final String SCATTER_RELEASE = "fireball_barrage_scatter_release";

    /** A jab is the arm fully extended: pitch at or beyond this (negative = forward). */
    private static final double EXTENDED_PITCH = -70.0;
    /** The arm reaches full extension this many ticks after its dart leaves the hand. */
    private static final int ARM_LAG_TICKS = 2;

    private static JsonObject bones(String clip) throws Exception {
        String path = "/assets/avatarbending/player_animation/" + clip + ".json";
        try (InputStream in = FireballBarrageClipTest.class.getResourceAsStream(path)) {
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

    /** playerAnimator's own key-to-tick conversion: {@code (int)(Float.parseFloat(key) * 20f)}. */
    private static int tick(String key) {
        return (int) (Float.parseFloat(key) * 20f);
    }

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

    /** The ticks at which {@code bone}'s rotation is extended forward (a jab landing). */
    private static List<Integer> extensionTicks(String clip, String bone) throws Exception {
        JsonObject rotation = bones(clip).getAsJsonObject(bone).getAsJsonObject("rotation");
        List<Integer> out = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : rotation.entrySet()) {
            if (vector(e.getValue().getAsJsonObject())[0] <= EXTENDED_PITCH) out.add(tick(e.getKey()));
        }
        out.sort(Integer::compare);
        return out;
    }

    @Test
    void everyReleaseStartsWhereTheChamberWindupEnds() throws Exception {
        JsonObject windup = bones(WINDUP);
        for (String release : List.of(RELEASE, SCATTER_RELEASE)) {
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
        for (String clip : List.of(WINDUP, RELEASE, SCATTER_RELEASE)) {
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
    void everyKeyframeTimeIsAWholeTickAsTheLoaderReadsIt() throws Exception {
        // The loader truncates seconds*20 to an int; a time like 0.65 (12.9999995 in float) would
        // silently land one tick early. Each key must round-trip: tick/20 reads back as the same key.
        for (String clip : List.of(WINDUP, RELEASE, SCATTER_RELEASE)) {
            JsonObject b = bones(clip);
            for (String bone : b.keySet()) {
                for (String chan : b.getAsJsonObject(bone).keySet()) {
                    for (String key : b.getAsJsonObject(bone).getAsJsonObject(chan).keySet()) {
                        double seconds = Double.parseDouble(key);
                        assertEquals(Math.round(seconds * 20), tick(key),
                                clip + " " + bone + "." + chan + " key " + key + " truncates to the wrong tick");
                    }
                }
            }
        }
    }

    @Test
    void thePrimaryJabsLandTwoTicksAfterEachDartLeavesAndAlternateHands() throws Exception {
        var shape = FireballBarrageCurve.PRIMARY;
        List<Integer> right = extensionTicks(RELEASE, "right_arm");
        List<Integer> left = extensionTicks(RELEASE, "left_arm");

        List<Integer> all = new ArrayList<>(right);
        all.addAll(left);
        all.sort(Integer::compare);
        List<Integer> expected = new ArrayList<>();
        for (int j = 0; j < shape.jabs(); j++) expected.add(FireballBarrageCurve.jabTick(shape, j) + ARM_LAG_TICKS);
        assertEquals(expected, all, "one extension per jab, on the jab's beat plus the arm's travel");

        // Alternating: jab 0 right, jab 1 left, jab 2 right...
        for (int j = 0; j < shape.jabs(); j++) {
            int t = FireballBarrageCurve.jabTick(shape, j) + ARM_LAG_TICKS;
            assertEquals(j % 2 == 0, right.contains(t), "jab " + j + " is thrown by the "
                    + (j % 2 == 0 ? "right" : "left") + " hand");
            assertEquals(j % 2 == 1, left.contains(t));
        }
    }

    @Test
    void theTorsoSnapsIntoEachJabAndTheOtherWayForTheOtherHand() throws Exception {
        // Torso JSON Y: negative = right shoulder driven forward (right jab), positive = left.
        JsonObject torso = bones(RELEASE).getAsJsonObject("torso").getAsJsonObject("rotation");
        for (int t : extensionTicks(RELEASE, "right_arm")) {
            assertTrue(yawAtTick(torso, t) < -10, "right jab at tick " + t + " drives the torso right: " + yawAtTick(torso, t));
        }
        for (int t : extensionTicks(RELEASE, "left_arm")) {
            assertTrue(yawAtTick(torso, t) > 10, "left jab at tick " + t + " drives the torso left: " + yawAtTick(torso, t));
        }
    }

    private static double yawAtTick(JsonObject rotation, int tick) {
        for (Map.Entry<String, JsonElement> e : rotation.entrySet()) {
            if (tick(e.getKey()) == tick) return vector(e.getValue().getAsJsonObject())[1];
        }
        fail("no torso key at tick " + tick);
        return 0;
    }

    @Test
    void theScatterFlingsBothHandsOnEachJabBeatSweepingOutwards() throws Exception {
        var shape = FireballBarrageCurve.SCATTER;
        List<Integer> right = extensionTicks(SCATTER_RELEASE, "right_arm");
        List<Integer> left = extensionTicks(SCATTER_RELEASE, "left_arm");
        List<Integer> expected = new ArrayList<>();
        for (int j = 0; j < shape.jabs(); j++) expected.add(FireballBarrageCurve.jabTick(shape, j) + ARM_LAG_TICKS);
        assertEquals(expected, right, "the right hand throws on every jab");
        assertEquals(expected, left, "and so does the left");

        // Outward sweep: arm yaw + = toward the player's right (outward for the right arm), so the
        // left arm's yaw is the negative of the right's on every throw (a sign slip would cross them).
        JsonObject r = bones(SCATTER_RELEASE).getAsJsonObject("right_arm").getAsJsonObject("rotation");
        JsonObject l = bones(SCATTER_RELEASE).getAsJsonObject("left_arm").getAsJsonObject("rotation");
        for (int t : expected) {
            double ry = yawAtTick(r, t), ly = yawAtTick(l, t);
            assertTrue(ry > 20, "right arm sweeps out to the right on tick " + t + ": " + ry);
            assertEquals(-ry, ly, 1e-9, "left arm mirrors it on tick " + t);
        }
    }
}
