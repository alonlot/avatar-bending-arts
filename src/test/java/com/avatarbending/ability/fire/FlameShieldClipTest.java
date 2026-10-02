package com.avatarbending.ability.fire;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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
 * Structural guards for Flame Shield's five animation clips (the generic {@code AbilityClipJsonTest}
 * already proves each one exists and parses through playerAnimator's loader). No Java mirror of the
 * poses is kept, by instruction; this pins what silently drifts: the windup -> hold -> release
 * seams, whole-tick keyframe times, that every release recovers to the neutral pose, and the pose
 * itself (FA-5: a horse stance, crossed forearms, then the arms overhead).
 */
class FlameShieldClipTest {

    private static final String WINDUP = "flame_shield_windup";
    private static final String LOOP = "flame_shield_charge_loop";
    private static final String RELEASE = "flame_shield_release";
    private static final String WALL = "flame_shield_wall_release";
    private static final String SPHERE = "flame_shield_sphere_release";
    private static final List<String> RELEASES = List.of(RELEASE, WALL, SPHERE);

    private static JsonObject animation(String clip) throws IOException {
        try (InputStream in = FlameShieldClipTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + clip + ".json")) {
            assertNotNull(in, "missing clip " + clip);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return root.getAsJsonObject("animations").getAsJsonObject(clip);
        }
    }

    /** bone -> channel -> (time seconds -> vector), in time order. */
    private static Map<String, Map<String, TreeMap<Double, double[]>>> load(String clip) throws IOException {
        Map<String, Map<String, TreeMap<Double, double[]>>> out = new TreeMap<>();
        for (var bone : animation(clip).getAsJsonObject("bones").entrySet()) {
            Map<String, TreeMap<Double, double[]>> channels = new TreeMap<>();
            for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                TreeMap<Double, double[]> frames = new TreeMap<>();
                for (var key : channel.getValue().getAsJsonObject().entrySet()) {
                    var vec = key.getValue().getAsJsonObject().getAsJsonArray("vector");
                    double[] v = {vec.get(0).getAsDouble(), vec.get(1).getAsDouble(), vec.get(2).getAsDouble()};
                    frames.put(Double.parseDouble(key.getKey()), v);
                }
                channels.put(channel.getKey(), frames);
            }
            out.put(bone.getKey(), channels);
        }
        return out;
    }

    private static double length(String clip) throws IOException {
        return animation(clip).get("animation_length").getAsDouble();
    }

    @Test
    void theHoldAndEveryReleaseStartExactlyWhereTheWindupEnds() throws IOException {
        var windup = load(WINDUP);
        for (String next : List.of(LOOP, RELEASE, WALL, SPHERE)) {
            var clip = load(next);
            for (var bone : windup.entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    double[] end = channel.getValue().lastEntry().getValue();
                    var other = clip.getOrDefault(bone.getKey(), Map.of()).get(channel.getKey());
                    assertNotNull(other, next + " must key " + bone.getKey() + "." + channel.getKey()
                            + " because the windup does (or the pose would snap at the seam)");
                    assertArrayEquals(end, other.firstEntry().getValue(), 1e-9,
                            next + " " + bone.getKey() + "." + channel.getKey()
                                    + " frame 0 must equal the windup's last frame");
                }
            }
        }
    }

    @Test
    void theHoldLoopsSeamlesslyAndIsTheOnlyLoop() throws IOException {
        assertTrue(animation(LOOP).get("loop").getAsBoolean(), "the charge hold must loop");
        assertEquals(1.0, length(LOOP), 1e-9);
        for (var bone : load(LOOP).entrySet()) {
            for (var channel : bone.getValue().entrySet()) {
                assertArrayEquals(channel.getValue().firstEntry().getValue(), channel.getValue().lastEntry().getValue(),
                        1e-9, bone.getKey() + "." + channel.getKey() + ": loop end must equal loop start");
                assertEquals(1.0, channel.getValue().lastKey(), 1e-9, "the last key sits on the loop's length");
            }
        }
        for (String clip : List.of(WINDUP, RELEASE, WALL, SPHERE)) {
            assertFalse(animation(clip).get("loop").getAsBoolean(), clip + " is a one-shot");
        }
    }

    @Test
    void everyChannelIsKeyedFromTimeZeroOnWholeTicks() throws IOException {
        for (String clip : List.of(WINDUP, LOOP, RELEASE, WALL, SPHERE)) {
            for (var bone : load(clip).entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    String at = clip + " " + bone.getKey() + "." + channel.getKey();
                    assertEquals(0.0, channel.getValue().firstKey(), 0.0, at + " must be keyed from t=0");
                    for (double t : channel.getValue().keySet()) {
                        assertEquals(Math.rint(t * 20.0), t * 20.0, 1e-6, at + " key " + t + " is not a whole tick");
                    }
                }
            }
        }
    }

    @Test
    void everyReleaseEndsInTheNeutralPoseAtItsLength() throws IOException {
        for (String clip : RELEASES) {
            double length = length(clip);
            for (var bone : load(clip).entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    var last = channel.getValue().lastEntry();
                    String at = clip + " " + bone.getKey() + "." + channel.getKey();
                    assertEquals(length, last.getKey(), 1e-9, at + " last key must be the clip's end");
                    assertArrayEquals(new double[] {0, 0, 0}, last.getValue(), 0.0, at + " must recover to neutral");
                }
            }
        }
    }

    @Test
    void theStanceIsAWideHorseStanceWithTheForearmsCrossedInFront() throws IOException {
        // FA-5 stance + the spec's "crossed forearms".
        var windup = load(WINDUP);
        double[] rightLeg = windup.get("right_leg").get("rotation").lastEntry().getValue();
        double[] leftLeg = windup.get("left_leg").get("rotation").lastEntry().getValue();
        assertTrue(rightLeg[2] >= 25.0 && leftLeg[2] <= -25.0, "legs splayed wide: a horse stance");
        assertTrue(windup.get("body").get("position").lastEntry().getValue()[1] < 0.0, "the body is dropped");
        double[] rightArm = windup.get("right_arm").get("rotation").lastEntry().getValue();
        double[] leftArm = windup.get("left_arm").get("rotation").lastEntry().getValue();
        assertTrue(rightArm[0] < -60.0 && leftArm[0] < -60.0, "both arms raised in front of the chest");
        assertTrue(rightArm[2] < 0.0 && leftArm[2] > 0.0,
                "each arm swung INWARD (right limbs are positive outward, left negative): crossed");
    }

    @Test
    void everyReleaseEndsItsArmsRaisedOverheadBeforeRecovering() throws IOException {
        // FA-5: both arms overhead (pitch beyond -150).
        for (String clip : RELEASES) {
            var arms = load(clip);
            boolean overhead = arms.get("right_arm").get("rotation").values().stream().anyMatch(v -> v[0] < -150.0)
                    && arms.get("left_arm").get("rotation").values().stream().anyMatch(v -> v[0] < -150.0);
            assertTrue(overhead, clip + " must put both arms overhead (FA-5)");
        }
    }

    @Test
    void theSphereDrawsTheArmsDownOutAndUpWhereTheWallThrowsThemStraightUp() throws IOException {
        var sphere = load(SPHERE).get("right_arm").get("rotation");
        var wall = load(WALL).get("right_arm").get("rotation");
        boolean low = sphere.values().stream().anyMatch(v -> v[0] > 0.0);
        boolean level = sphere.values().stream().anyMatch(v -> v[0] == 0.0 && Math.abs(v[2]) >= 85.0);
        assertTrue(low && level, "the sphere's circle goes through below and level out to the side");
        assertTrue(wall.values().stream().noneMatch(v -> v[0] > 0.0 || (v[0] == 0.0 && Math.abs(v[2]) >= 85.0)),
                "the wall does not draw a circle: crossed forearms straight overhead");
        assertTrue(length(SPHERE) > length(WALL), "the sphere's longer sweep takes longer");
    }
}
