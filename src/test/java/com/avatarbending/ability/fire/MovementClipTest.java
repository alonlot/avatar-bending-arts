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
 * Structural guards for Flame Charge's and Jet Propulsion's animation clips (the generic
 * {@code AbilityClipJsonTest} already proves each registered clip exists and parses through
 * playerAnimator's loader). No Java mirror of the poses is kept, by instruction; this pins the things
 * that silently drift: the seams (windup to release, windup to loop, loop to itself), whole-tick keyframe
 * times (the loader TRUNCATES a key's seconds times 20 to an int), recovery to neutral, and the signs
 * of the poses that carry the meaning of each move (pose ref FA-14, FA-6 and the Fire spec's text).
 */
class MovementClipTest {

    private static final String CHARGE_WINDUP = "flame_charge_windup";
    private static final List<String> CHARGE_RELEASES = List.of("flame_charge_release", "flame_charge_recoil_release");
    private static final String JET_WINDUP = "jet_propulsion_windup";
    private static final String JET_LOOP = "jet_propulsion_charge_loop";
    private static final List<String> JET_RELEASES = List.of("jet_propulsion_release",
            "jet_propulsion_air_walk_release", "jet_propulsion_wall_run_release");

    private static JsonObject animation(String clip) throws IOException {
        try (InputStream in = MovementClipTest.class.getResourceAsStream(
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
                    frames.put(Double.parseDouble(key.getKey()),
                            new double[] {vec.get(0).getAsDouble(), vec.get(1).getAsDouble(), vec.get(2).getAsDouble()});
                }
                channels.put(channel.getKey(), frames);
            }
            out.put(bone.getKey(), channels);
        }
        return out;
    }

    private static String easingAt(String clip, String bone, String channel, double t) throws IOException {
        var raw = animation(clip).getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject(channel);
        for (var e : raw.entrySet()) {
            if (Math.abs(Double.parseDouble(e.getKey()) - t) < 1e-9) {
                var k = e.getValue().getAsJsonObject();
                return k.has("easing") ? k.get("easing").getAsString() : "linear";
            }
        }
        return "<no key at " + t + ">";
    }

    private static double length(String clip) throws IOException {
        return animation(clip).get("animation_length").getAsDouble();
    }

    private static double[] at(String clip, String bone, String channel, double seconds) throws IOException {
        double[] v = load(clip).get(bone).get(channel).get(seconds);
        assertNotNull(v, clip + " " + bone + "." + channel + " has no key at " + seconds);
        return v;
    }

    private static List<String> all() {
        var l = new java.util.ArrayList<String>(List.of(CHARGE_WINDUP, JET_WINDUP, JET_LOOP));
        l.addAll(CHARGE_RELEASES);
        l.addAll(JET_RELEASES);
        return l;
    }

    private static void assertStartsWhereEnds(String from, String to) throws IOException {
        var a = load(from);
        var b = load(to);
        for (var bone : a.entrySet()) {
            for (var channel : bone.getValue().entrySet()) {
                var next = b.getOrDefault(bone.getKey(), Map.of()).get(channel.getKey());
                assertNotNull(next, to + " must key " + bone.getKey() + "." + channel.getKey()
                        + " because " + from + " does (or the pose snaps at the seam)");
                assertArrayEquals(channel.getValue().lastEntry().getValue(), next.firstEntry().getValue(), 1e-9,
                        to + " " + bone.getKey() + "." + channel.getKey() + " frame 0 must equal " + from + "'s last frame");
            }
        }
    }

    @Test
    void everyReleaseStartsExactlyWhereItsWindupEnds() throws IOException {
        for (String release : CHARGE_RELEASES) assertStartsWhereEnds(CHARGE_WINDUP, release);
        for (String release : JET_RELEASES) assertStartsWhereEnds(JET_WINDUP, release);
    }

    @Test
    void theJetChargeLoopStartsWhereTheWindupEndsAndLoopsSeamlessly() throws IOException {
        assertStartsWhereEnds(JET_WINDUP, JET_LOOP);
        assertStartsWhereEnds(JET_LOOP, JET_LOOP);
        assertTrue(animation(JET_LOOP).get("loop").getAsBoolean(), "the hold clip loops");
        for (String clip : all()) {
            if (!clip.equals(JET_LOOP)) assertFalse(animation(clip).get("loop").getAsBoolean(), clip + " must not loop");
        }
    }

    @Test
    void everyChannelIsKeyedFromTimeZeroOnWholeTicksTheLoaderWillNotTruncate() throws IOException {
        for (String clip : all()) {
            for (var bone : load(clip).entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    String where = clip + " " + bone.getKey() + "." + channel.getKey();
                    assertEquals(0.0, channel.getValue().firstKey(), 0.0, where + " must be keyed from t=0");
                    for (double t : channel.getValue().keySet()) {
                        // The loader computes (int)(Float.parseFloat(key) * 20f): it must land on the intended tick.
                        int loaderTick = (int) (Float.parseFloat(Double.toString(t)) * 20f);
                        assertEquals(Math.round(t * 20.0), loaderTick, where + " key " + t + " is truncated to the wrong tick");
                        assertEquals(Math.rint(t * 20.0), t * 20.0, 1e-6, where + " key " + t + " is not a whole tick");
                    }
                }
            }
        }
    }

    @Test
    void everyReleaseEndsInTheNeutralPoseAtItsLength() throws IOException {
        for (String clip : List.of("flame_charge_release", "flame_charge_recoil_release", "jet_propulsion_release",
                "jet_propulsion_air_walk_release", "jet_propulsion_wall_run_release")) {
            double length = length(clip);
            for (var bone : load(clip).entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    var last = channel.getValue().lastEntry();
                    String where = clip + " " + bone.getKey() + "." + channel.getKey();
                    assertEquals(length, last.getKey(), 1e-9, where + " last key must be the clip's end");
                    assertArrayEquals(new double[] {0, 0, 0}, last.getValue(), 0.0, where + " must recover to neutral");
                }
            }
        }
    }

    @Test
    void flameChargeCrouchesDeepWithTheArmsFlungBackAsTheSpecSaysNotForwardAsFA14Shows() throws IOException {
        // Fire spec ability 10: "Deep launch crouch, arms flung back". FA-14 (weak) has the arms
        // forward; the spec wins for the primary: arms back (positive pitch), only the CROUCH is from the still.
        double end = length(CHARGE_WINDUP);
        assertTrue(end >= 0.5, "long anticipation: the crouch is loaded, not snapped");
        double[] arm = at(CHARGE_WINDUP, "right_arm", "rotation", end);
        assertTrue(arm[0] > 60.0, "arms flung back: pitch " + arm[0]);
        assertTrue(at(CHARGE_WINDUP, "left_arm", "rotation", end)[0] > 60.0);
        assertTrue(at(CHARGE_WINDUP, "body", "position", end)[1] <= -3.5, "a deep crouch: the body is dropped");
        assertTrue(at(CHARGE_WINDUP, "torso", "rotation", end)[0] > 25.0, "leaning into the crouch");
        double[] legs = {at(CHARGE_WINDUP, "right_leg", "rotation", end)[0], at(CHARGE_WINDUP, "left_leg", "rotation", end)[0]};
        assertTrue(legs[0] <= -45 && legs[1] >= 45, "a long, deep bow stance: lead leg forward, rear leg back");
        assertTrue(at(CHARGE_WINDUP, "head", "rotation", end)[0] <= -15.0, "chin up, eyes on the target over the low torso");
        // the counter-move: the arms swing FORWARD first, then are whipped back
        assertTrue(load(CHARGE_WINDUP).get("right_arm").get("rotation").values().stream().anyMatch(v -> v[0] <= -45.0),
                "the arms swing forward before they are flung back");
    }

    @Test
    void theChargeHoldsTheArrowForTheWholeDashThenLandsUprightBeforeRecovering() throws IOException {
        double dashEnd = FlameChargeMath.DASH_TICKS / 20.0;
        var body = load("flame_charge_release").get("body").get("rotation");
        for (var e : body.entrySet()) {
            if (e.getKey() > 0.0 && e.getKey() <= dashEnd + 1e-9) {
                assertTrue(e.getValue()[0] >= 55.0, "still an arrow at " + e.getKey() + " (the dash lasts " + dashEnd + " s)");
            }
        }
        assertNotNull(body.get(dashEnd), "a key marks the end of the server's dash");
        double len = length("flame_charge_release");
        assertTrue(body.entrySet().stream().anyMatch(e -> e.getKey() > dashEnd && e.getKey() < len && e.getValue()[0] == 0.0),
                "it lands upright after the dash, before recovering");
        assertEquals("easeOutExpo", easingAt("flame_charge_release", "body", "rotation", 0.0), "the launch is explosive");
        assertTrue(at("flame_charge_recoil_release", "head", "rotation", 0.1)[0] >= 15.0, "chin tucked behind the blast");
    }

    @Test
    void theChargeLaunchPitchesTheWholeBodyForwardAndTheRecoilTipsItBack() throws IOException {
        // JSON body X is negated by the loader (verified in FireFistsAnimation's javadoc): positive = leaning forward.
        double[] launch = at("flame_charge_release", "body", "rotation", 0.1);
        assertTrue(launch[0] > 45.0, "body arrow-straight, pitched forward: " + launch[0]);
        assertTrue(at("flame_charge_release", "right_arm", "rotation", 0.1)[0] >= 0, "arms trail BEHIND the body line");
        assertEquals(0.0, at("flame_charge_release", "torso", "rotation", 0.1)[0], 0.0, "straight, no crouch left");

        double[] recoil = at("flame_charge_recoil_release", "body", "rotation", 0.1);
        assertTrue(recoil[0] < -20.0, "hurled backward: the body tips back: " + recoil[0]);
        // FA-14: both hands pressed forward and low.
        for (String arm : List.of("right_arm", "left_arm")) {
            double pitch = at("flame_charge_recoil_release", arm, "rotation", 0.1)[0];
            assertTrue(pitch < -30.0 && pitch > -90.0, arm + " forward and LOW (not overhead): " + pitch);
        }
    }

    // ---- Jet Propulsion (generated by build_scripts/fire_anim/families/jet_propulsion.py) ----------
    // Body bone X: positive = the whole body pitched forward into travel. Head pitch is an offset on
    // the look: negative = chin up (keeps the eyes on the line while the body is pitched).

    private static String ease(String clip, String bone, double seconds) throws IOException {
        var k = animation(clip).getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject("rotation");
        for (var e : k.entrySet()) {
            if (Math.abs(Double.parseDouble(e.getKey()) - seconds) < 1e-9) {
                var kf = e.getValue().getAsJsonObject();
                return kf.has("easing") ? kf.get("easing").getAsString() : "linear";
            }
        }
        fail(clip + " " + bone + " has no key at " + seconds);
        return null;
    }

    @Test
    void theJetWindupGathersThenDropsIntoADeepLaunchStanceThatTheChargeLoopBreathesOn() throws IOException {
        double end = length(JET_WINDUP);
        assertTrue(end >= 0.8, "long anticipation in the windup, was " + end);
        // anticipation: the arms swing forward and up first...
        assertTrue(at(JET_WINDUP, "right_arm", "rotation", 0.3)[0] < -30, "the arms rise before they sweep back");
        // ...then the launch stance: lead foot forward, rear leg back, low, torso pitched and twisted, arms back.
        double lead = at(JET_WINDUP, "left_leg", "rotation", end)[0], rear = at(JET_WINDUP, "right_leg", "rotation", end)[0];
        assertTrue(lead <= -38 && rear >= 32, "a deep launch stance (pitch about -40/+35): lead " + lead + ", rear " + rear);
        assertTrue(Math.abs(at(JET_WINDUP, "left_leg", "rotation", end)[2]) >= 12, "the stance is rolled wide too");
        assertTrue(at(JET_WINDUP, "body", "position", end)[1] <= -1.5, "low: the body is dropped");
        double[] torso = at(JET_WINDUP, "torso", "rotation", end);
        assertTrue(torso[0] >= 10 && torso[0] <= 22 && Math.abs(torso[1]) >= 35, "the torso pitched 10-20 into the launch and coiled 35+");
        for (String arm : List.of("right_arm", "left_arm")) {
            assertTrue(at(JET_WINDUP, arm, "rotation", end)[0] >= 30, arm + " swept down and back (the jets gather)");
        }
        assertTrue(at(JET_WINDUP, "head", "rotation", end)[0] <= -15, "the chin up 15+: eyes on the line of flight");

        var loop = load(JET_LOOP);
        assertNotEquals(loop.get("right_arm").get("rotation").get(0.0)[0], loop.get("right_arm").get("rotation").get(0.6)[0], 0.0,
                "the held stance breathes");
        assertTrue(loop.get("body").get("position").get(0.6)[1] < loop.get("body").get("position").get(0.0)[1],
                "the stance sinks as the jets build");
    }

    @Test
    void theFlightSpringsOffInThreeTicksThenTakesAzulasPostureLeaningIntoTravelWithArmsAndLegsBack() throws IOException {
        String clip = "jet_propulsion_release";
        assertEquals(JetPropulsionMath.FLIGHT_MAX_TICKS / 20.0, length(clip), 1e-9, "the clip spans the longest flight");
        assertEquals("easeOutExpo", ease(clip, "right_leg", 0.0), "an explosive take-off");
        assertTrue(at(clip, "body", "position", 0.15)[1] > 0, "3 ticks in the body springs up off the stance");
        for (String leg : List.of("right_leg", "left_leg")) {
            assertEquals(0.0, at(clip, leg, "rotation", 0.15)[0], 8.0, leg + ": the legs snap straight and together");
        }
        double fly = 0.45;
        assertTrue(at(clip, "body", "rotation", fly)[0] > 45.0, "body leaning into travel: " + at(clip, "body", "rotation", fly)[0]);
        for (String limb : List.of("right_arm", "left_arm", "right_leg", "left_leg")) {
            assertTrue(at(clip, limb, "rotation", fly)[0] >= 20.0, limb + " angled BACK (positive pitch)");
        }
        assertTrue(at(clip, "head", "rotation", fly)[0] <= -20.0, "the head lifts against the lean: eyes on travel");
        assertTrue(at(clip, "body", "rotation", 0.9)[2] * at(clip, "body", "rotation", 1.4)[2] < 0
                && Math.abs(at(clip, "body", "rotation", 0.9)[2]) >= 10, "the flight banks one way then the other");
        assertTrue(Math.abs(at(clip, "torso", "rotation", 0.9)[1]) >= 20, "the torso counter-twists in the bank");
    }

    @Test
    void theAirWalkStampsAFlameBurstStepEveryStepPeriodLeaningIntoTravel() throws IOException {
        String clip = "jet_propulsion_air_walk_release";
        double steps = JetPropulsionMath.AIR_WALK_TICKS / 20.0, period = JetPropulsionMath.STEP_PERIOD / 20.0;
        assertTrue(length(clip) > steps && length(clip) <= 2.5, "the steps last the walk, then the recovery: " + length(clip));
        double previous = 0;
        int count = 0;
        // Each step key lands 2 ticks after its burst tick (0, STEP_PERIOD, 2 STEP_PERIOD ...).
        for (int burst = 0; burst < JetPropulsionMath.AIR_WALK_TICKS; burst += JetPropulsionMath.STEP_PERIOD) {
            double key = (burst + 2) / 20.0;
            double drive = at(clip, "right_leg", "rotation", key)[0] - at(clip, "left_leg", "rotation", key)[0];
            assertTrue(Math.abs(drive) >= 50, "a real step at " + key + ": legs " + drive + " apart");
            if (count > 0) assertTrue(drive * previous < 0, "the legs trade at every burst (" + key + ")");
            assertEquals("easeOutExpo", ease(clip, "right_leg", key), "each step snaps (stamps) out of " + key);
            assertTrue(at(clip, "body", "rotation", key)[0] > 30.0, "body leaning into travel at " + key);
            assertTrue(Math.abs(at(clip, "torso", "rotation", key)[1]) >= 20, "the torso twists with each step at " + key);
            for (String arm : List.of("right_arm", "left_arm")) {
                assertTrue(at(clip, arm, "rotation", key)[0] > 20.0, arm + " angled BACK at " + key);
            }
            previous = drive;
            count++;
        }
        assertTrue(count >= 6 && period > 0, "a step per burst over the whole walk, " + count);
    }

    @Test
    void theWallRunIsFA6ArmsStraightOverheadBodyVerticalLegsPumpingThenTheVault() throws IOException {
        String clip = "jet_propulsion_wall_run_release";
        double climb = JetPropulsionMath.WALL_RUN_TICKS / 20.0;
        assertTrue(length(clip) >= 1.0 && length(clip) <= 2.5, "signature chain: 1-2.5 s with the vault");
        double previous = 0;
        for (double t : List.of(0.1, 0.3, 0.5, 0.7)) {
            for (String arm : List.of("right_arm", "left_arm")) {
                double pitch = at(clip, arm, "rotation", t)[0];
                assertTrue(pitch < -150.0, clip + " " + arm + " straight overhead (FA-6) at " + t + ": pitch " + pitch);
            }
            assertEquals(0.0, at(clip, "body", "rotation", t)[0], 0.0, "body vertical while climbing");
            assertTrue(Math.abs(at(clip, "torso", "rotation", t)[0]) <= 8.0, "torso upright");
            double r = at(clip, "right_leg", "rotation", t)[0];
            if (t > 0.1) assertTrue(r * previous < 0, "the legs pump up the wall alternately at " + t);
            assertTrue(Math.abs(at(clip, "torso", "rotation", t)[1]) >= 20, "the torso counter-twists with each stride at " + t);
            previous = r;
        }
        // The climb lasts WALL_RUN_TICKS; then the vault: knees tucked forward, arms come down out of FA-6.
        assertTrue(at(clip, "right_arm", "rotation", climb)[0] > -150.0, "the climb ends at " + climb);
        assertTrue(at(clip, "right_leg", "rotation", climb)[0] < -30 && at(clip, "left_leg", "rotation", climb)[0] < -30,
                "the vault tucks both knees forward");
    }
}
