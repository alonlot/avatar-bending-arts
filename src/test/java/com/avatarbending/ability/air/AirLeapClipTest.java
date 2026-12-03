package com.avatarbending.ability.air;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The three pose clips of the Wind Run leap and the seated scooter ({@code gen_air_leap_clips.py}):
 * the shapes the show asks for, read back from the shipped JSON.
 */
class AirLeapClipTest {
    private static final Path DIR = Path.of("src/main/resources/assets/avatarbending/player_animation");
    private static final List<String> BONES = List.of("head", "torso", "right_arm", "left_arm", "right_leg", "left_leg", "body");

    /** Every key's vector of {@code bone}'s {@code channel}, in time order. */
    private static List<double[]> keys(String clip, String bone, String channel) throws IOException {
        JsonObject a = anim(clip);
        JsonObject frames = a.getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject(channel);
        List<Double> times = new ArrayList<>();
        frames.keySet().forEach(k -> times.add(Double.parseDouble(k)));
        times.sort(Double::compare);
        List<double[]> out = new ArrayList<>();
        for (double t : times) {
            String k = frames.keySet().stream().filter(s -> Double.parseDouble(s) == t).findFirst().orElseThrow();
            var v = frames.getAsJsonObject(k).getAsJsonArray("vector");
            out.add(new double[] {v.get(0).getAsDouble(), v.get(1).getAsDouble(), v.get(2).getAsDouble()});
        }
        return out;
    }

    private static JsonObject anim(String clip) throws IOException {
        return JsonParser.parseString(Files.readString(DIR.resolve(clip + ".json"), StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonObject("animations").getAsJsonObject(clip);
    }

    @Test
    void everyClipKeysTheWholeRigFromTheFirstToTheLastTick() throws IOException {
        for (String clip : List.of("air_leap_tuck", "air_leap_land", "air_scooter_sit")) {
            JsonObject a = anim(clip);
            assertEquals(AirClips.seconds(clip), a.get("animation_length").getAsFloat(), 1e-6f, clip);
            assertEquals(AirClips.LOOPING.contains(clip), a.get("loop").getAsBoolean(), clip);
            for (String bone : BONES) {
                var rot = a.getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject("rotation");
                assertTrue(rot.has("0.0"), clip + " " + bone + " keyed at 0");
                assertTrue(rot.size() >= 2, clip + " " + bone);
            }
        }
    }

    @Test
    void theTuckPitchesTheBodyForwardAndRaisesTheLegsAndLoopsSeamlessly() throws IOException {
        List<double[]> body = keys("air_leap_tuck", "body", "rotation");
        for (double[] k : body) assertTrue(k[0] >= 45, "body leaned forward " + k[0]);
        for (String leg : List.of("right_leg", "left_leg")) {
            for (double[] k : keys("air_leap_tuck", leg, "rotation")) assertTrue(k[0] <= -35, leg + " drawn up, pitch " + k[0]);
        }
        for (String bone : BONES) {
            List<double[]> r = keys("air_leap_tuck", bone, "rotation");
            for (int i = 0; i < 3; i++) assertEquals(r.get(0)[i], r.get(r.size() - 1)[i], 1e-9, bone + " loops");
        }
    }

    @Test
    void theLandingIsAWideCrouchWithTheArmsSpreadThenBackToNeutral() throws IOException {
        List<double[]> lowest = keys("air_leap_land", "body", "position");
        assertTrue(lowest.stream().anyMatch(k -> k[1] <= -3.0), "the body drops into the crouch");
        for (double[] k : keys("air_leap_land", "right_leg", "rotation").subList(0, 3)) assertTrue(k[2] >= 38, "right leg out wide " + k[2]);
        for (double[] k : keys("air_leap_land", "left_leg", "rotation").subList(0, 3)) assertTrue(k[2] <= -38, "left leg out wide " + k[2]);
        for (double[] k : keys("air_leap_land", "right_arm", "rotation").subList(0, 3)) assertTrue(k[2] >= 60, "arm spread " + k[2]);
        for (double[] k : keys("air_leap_land", "left_arm", "rotation").subList(0, 3)) assertTrue(k[2] <= -60, "arm spread " + k[2]);
        for (String bone : BONES) {
            double[] last = keys("air_leap_land", bone, "rotation").get(keys("air_leap_land", bone, "rotation").size() - 1);
            for (double v : last) assertEquals(0.0, v, 1e-9, bone + " ends on neutral");
        }
    }

    @Test
    void theSeatIsCrossLeggedWithTheHandsOnTheKneesAndAnUprightBack() throws IOException {
        for (double[] k : keys("air_scooter_sit", "right_leg", "rotation")) {
            assertTrue(k[0] <= -80, "right leg forward and level, pitch " + k[0]);
            assertTrue(k[1] <= -10, "right shin crossed toward the middle, yaw " + k[1]);
        }
        for (double[] k : keys("air_scooter_sit", "left_leg", "rotation")) {
            assertTrue(k[0] <= -80, "left leg forward and level, pitch " + k[0]);
            assertTrue(k[1] >= 10, "left shin crossed toward the middle, yaw " + k[1]);
        }
        for (String arm : List.of("right_arm", "left_arm")) {
            for (double[] k : keys("air_scooter_sit", arm, "rotation")) {
                assertTrue(k[0] <= -30 && k[0] >= -60, arm + " reaches forward and down to the knee, pitch " + k[0]);
            }
        }
        for (double[] k : keys("air_scooter_sit", "body", "rotation")) assertTrue(Math.abs(k[0]) <= 6, "upright back " + k[0]);
        for (double[] k : keys("air_scooter_sit", "head", "rotation")) assertTrue(Math.abs(k[0]) <= 10, "head level " + k[0]);
    }

    @Test
    void theNewPosesAreBoundButNeverRegisteredAsAbilities() {
        assertEquals("avatarbending:air_leap_tuck", AirClips.of(AirClips.LEAP_POSE).loop());
        assertEquals("avatarbending:air_leap_land", AirClips.of(AirClips.LEAP_POSE).release());
        assertEquals("avatarbending:air_scooter_sit", AirClips.of(AirClips.SCOOTER_SIT_POSE).loop());
        assertTrue(AirTuning.ROSTER.stream().noneMatch(e -> e.id().equals(AirClips.LEAP_POSE) || e.id().equals(AirClips.SCOOTER_SIT_POSE)));
    }
}
