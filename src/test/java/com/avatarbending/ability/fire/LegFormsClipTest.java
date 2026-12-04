package com.avatarbending.ability.fire;

import com.avatarbending.ability.Abilities;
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
 * Structural guards for Leg Forms' five animation clips (the generic {@code AbilityClipJsonTest}
 * already proves each exists and parses through playerAnimator's loader). No Java mirror of the
 * poses is kept, by instruction; this pins what silently drifts: the windup/release seam, whole-tick
 * keyframe times, the registered strike beats, recovery to neutral, and the things unique to this
 * family: the somersault turns the body one full backward revolution that ends HELD at -360 (JSON
 * body X is NEGATED by the loader, so -X is the backward direction), the
 * spiral one full turn about the vertical axis, and each release keeps the pose its pose-reference
 * row describes (the kick leg is up in FA-12 terms, the dropkick leans back with both legs thrust).
 */
class LegFormsClipTest {

    private static final String WINDUP = "leg_forms_windup";
    private static final String SOMERSAULT = "leg_forms_release";
    private static final String SPIRAL = "leg_forms_spiral_release";
    private static final String DROPKICK = "leg_forms_dropkick_release";
    private static final String BOMB = "leg_forms_fire_bomb_release";
    private static final String WAVE = "leg_forms_wave_release";
    private static final List<String> RELEASES = List.of(SOMERSAULT, SPIRAL, DROPKICK, BOMB, WAVE);
    /** Copy of FireClipStyleTest.LOADER_EASES (other package): every name Easing.easeFromString maps. */
    private static final java.util.Set<String> LOADER_EASES = loaderEases();

    private static java.util.Set<String> loaderEases() {
        java.util.Set<String> out = new java.util.HashSet<>(java.util.Set.of("linear", "step"));
        for (String d : List.of("In", "Out", "InOut")) {
            for (String f : List.of("Sine", "Quad", "Cubic", "Quart", "Quint", "Expo", "Circ", "Back", "Elastic", "Bounce")) {
                out.add("ease" + d + f);
            }
        }
        return java.util.Set.copyOf(out);
    }

    private static JsonObject animation(String clip) throws IOException {
        try (InputStream in = LegFormsClipTest.class.getResourceAsStream(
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

    /** A float constant as the decimal the JSON writes (0.15f is not the double 0.15). */
    private static double seconds(float s) {
        return Double.parseDouble(Float.toString(s));
    }

    private static double length(String clip) throws IOException {
        return animation(clip).get("animation_length").getAsDouble();
    }

    /** The easing written on the key whose vector component {@code axis} equals {@code value}. */
    private static String easingOfKeyWith(String clip, String bone, String channel, int axis, double value)
            throws IOException {
        var raw = animation(clip).getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject(channel);
        for (var e : raw.entrySet()) {
            var key = e.getValue().getAsJsonObject();
            if (key.getAsJsonArray("vector").get(axis).getAsDouble() == value) {
                return key.has("easing") ? key.get("easing").getAsString() : null;
            }
        }
        return "<no such key>";
    }

    @Test
    void everyReleaseStartsExactlyWhereTheWindupEnds() throws IOException {
        var windup = load(WINDUP);
        for (String releaseName : RELEASES) {
            var release = load(releaseName);
            for (var bone : windup.entrySet()) {
                for (var channel : bone.getValue().entrySet()) {
                    double[] end = channel.getValue().lastEntry().getValue();
                    var relChannel = release.getOrDefault(bone.getKey(), Map.of()).get(channel.getKey());
                    assertNotNull(relChannel, releaseName + " must key " + bone.getKey() + "." + channel.getKey()
                            + " because the windup does (or the pose would snap at the seam)");
                    assertArrayEquals(end, relChannel.firstEntry().getValue(), 1e-9,
                            releaseName + " " + bone.getKey() + "." + channel.getKey()
                                    + " frame 0 must equal the windup's last frame");
                }
            }
        }
    }

    @Test
    void everyChannelIsKeyedFromTimeZeroOnWholeTicks() throws IOException {
        for (String clip : List.of(WINDUP, SOMERSAULT, SPIRAL, DROPKICK, BOMB, WAVE)) {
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
    void theStrikeBeatsAreRealKeyframesOfTheirClips() throws IOException {
        assertTrue(load(SOMERSAULT).get("right_leg").get("rotation").containsKey(seconds(LegForms.STRIKE_SECONDS)),
                "the somersault's strike beat must be a keyframe of the kicking leg (leg fully up)");
        assertTrue(load(SPIRAL).get("right_leg").get("rotation").containsKey(seconds(LegForms.SPIRAL_STRIKE_SECONDS)),
                "the spiral's strike beat must be a keyframe of the kicking leg (out level)");
        assertTrue(load(DROPKICK).get("right_leg").get("rotation").containsKey(seconds(LegFormsDropkick.STRIKE_SECONDS)),
                "the dropkick's strike beat must be a keyframe of its legs (thrust)");
        assertTrue(load(BOMB).get("body").get("position").containsKey(seconds(LegFormsFireBomb.STRIKE_SECONDS)),
                "the bomb's strike beat must be the keyframe where the body lands low");
    }

    @Test
    void theSomersaultTurnsOneBackwardRevolutionThatEndsHeldAtThreeSixtyAndNeverUnwinds() throws IOException {
        var spin = load(SOMERSAULT).get("body").get("rotation");
        assertNotNull(spin, "the somersault turns the whole body bone");
        double peak = 0;
        for (double[] v : spin.values()) {
            peak = Math.max(peak, Math.abs(v[0]));
            assertEquals(0.0, v[1], 0.0, "a backflip is a pitch turn: no yaw");
            assertEquals(0.0, v[2], 0.0, "...and no roll");
        }
        assertEquals(360.0, peak, 0.0, "one full revolution");
        assertTrue(spin.values().stream().anyMatch(v -> v[0] == -360.0),
                "the loader NEGATES body X, so JSON +X on the body bone is a lean FORWARD (flame_charge_release"
                        + " +62, jet air walk +55): a BACKflip must turn toward -X");
        assertTrue(spin.values().stream().noneMatch(v -> v[0] > 0.0), "the somersault never leans forward");
        // A 'step' leaving the -360 key holds it until the next whole tick, instead of playing the turn in reverse.
        assertEquals("step", easingOfKeyWith(SOMERSAULT, "body", "rotation", 0, -360.0),
                "the -360 key must leave with a constant (step) ease");
    }

    @Test
    void theSpiralTurnsOneFullTurnAboutTheVerticalAxisAndHoldsIt() throws IOException {
        var spin = load(SPIRAL).get("body").get("rotation");
        double peak = 0;
        for (double[] v : spin.values()) {
            peak = Math.max(peak, Math.abs(v[1]));
            assertEquals(0.0, v[0], 0.0, "a tornado kick turns about the vertical axis only");
        }
        assertEquals(360.0, peak, 0.0);
        assertEquals("step", easingOfKeyWith(SPIRAL, "body", "rotation", 1, 360.0),
                "the 360 key must leave with a constant (step) ease");
    }

    @Test
    void theKickingLegIsRaisedLevelOrHigherInTheKickReleases() throws IOException {
        // FA-12: leg up at ~100 degrees. Rigid rig: a straight leg at pitch -85 or beyond (level or higher).
        double[] somersault = load(SOMERSAULT).get("right_leg").get("rotation").get(seconds(LegForms.STRIKE_SECONDS));
        double[] spiral = load(SPIRAL).get("right_leg").get("rotation").get(seconds(LegForms.SPIRAL_STRIKE_SECONDS));
        assertTrue(somersault[0] <= -85.0, "somersault: the kicking leg must be level or higher, was pitch " + somersault[0]);
        assertTrue(spiral[0] <= -85.0, "spiral: the kicking leg must be level or higher, was pitch " + spiral[0]);
    }

    @Test
    void theWindupIsAOneLegStanceWithTheKickingLegRaisedAndTheLeadArmForward() throws IOException {
        var windup = load(WINDUP);
        double[] kicking = windup.get("right_leg").get("rotation").lastEntry().getValue();
        double[] support = windup.get("left_leg").get("rotation").lastEntry().getValue();
        double[] lead = windup.get("left_arm").get("rotation").lastEntry().getValue();
        double[] torso = windup.get("torso").get("rotation").lastEntry().getValue();
        assertTrue(kicking[0] <= -45.0, "FA-3: the kicking leg is raised");
        assertTrue(Math.abs(support[0]) <= 10.0, "FA-3: the support leg stays under the body");
        assertTrue(lead[0] <= -75.0, "FA-3: the lead arm is punched forward at shoulder height");
        assertTrue(torso[0] < 0.0, "FA-3: the torso leans back (negative torso pitch)");
    }

    @Test
    void theDropkickLeansBackWithBothLegsThrustAndTheBombLandsLowWithArmsFlungOut() throws IOException {
        var kick = load(DROPKICK);
        double beat = seconds(LegFormsDropkick.STRIKE_SECONDS);
        // JSON body X is negated by the loader: negative = lean BACK (positive = forward, as in flame_charge_release).
        assertTrue(kick.get("body").get("rotation").get(beat)[0] <= -45.0, "FA-13: the body leans well back about the hips");
        assertTrue(kick.get("right_leg").get("rotation").get(beat)[0] < -20.0);
        assertTrue(kick.get("left_leg").get("rotation").get(beat)[0] < -20.0, "a DOUBLE-leg kick: both legs forward");

        var bomb = load(BOMB);
        double bombBeat = seconds(LegFormsFireBomb.STRIKE_SECONDS);
        assertTrue(bomb.get("body").get("position").get(bombBeat)[1] < -1.0, "the landing is low");
        assertTrue(bomb.get("right_arm").get("rotation").get(bombBeat)[2] >= 80.0);
        assertTrue(bomb.get("left_arm").get("rotation").get(bombBeat)[2] <= -80.0, "arms flung out wide, one each way");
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

    @Test
    void everyClipKeysAMovingHeadAndUsesOnlyEasesTheLoaderKnows() throws IOException {
        for (String clip : List.of(WINDUP, SOMERSAULT, SPIRAL, DROPKICK, BOMB)) {
            var head = load(clip).get("head");
            assertNotNull(head, clip + " keys the head (an offset on the look direction)");
            assertTrue(head.get("rotation").values().stream().anyMatch(v -> v[0] != 0 || v[1] != 0), clip + ": the head moves");
            for (var bone : animation(clip).getAsJsonObject("bones").entrySet()) {
                for (var ch : bone.getValue().getAsJsonObject().entrySet()) {
                    for (var k : ch.getValue().getAsJsonObject().entrySet()) {
                        var kf = k.getValue().getAsJsonObject();
                        String e = kf.has("easing") ? kf.get("easing").getAsString() : "linear";
                        assertTrue(LOADER_EASES.contains(e), clip + ": easing " + e + " is not one the loader knows");
                    }
                }
            }
        }
    }

    @Test
    void theWindupSinksIntoABowStanceBeforeRisingIntoTheChamber() throws IOException {
        var windup = load(WINDUP);
        assertTrue(length(WINDUP) >= 0.6, "long anticipation before the kicks");
        var right = windup.get("right_leg").get("rotation");
        var left = windup.get("left_leg").get("rotation");
        assertTrue(right.keySet().stream().anyMatch(t -> right.get(t)[0] <= -30.0 && left.get(t) != null && left.get(t)[0] >= 25.0),
                "a deep bow stance (lead leg forward, rear leg back) loads the kick");
        assertTrue(windup.get("body").get("position").values().stream().anyMatch(v -> v[1] <= -1.5), "the stance sinks");
    }

    @Test
    void theWaveKickChambersLowThenSnapsTheLegOutOnTheStrikeBeat() throws IOException {
        var wave = load(WAVE);
        double beat = seconds(LegForms.WAVE_STRIKE_SECONDS);
        assertEquals(0.3, beat, 1e-9, "the chamber is 0.3 s (6 ticks, light windup; was 0.35 with the leg out 3 ticks before the fire)");
        assertEquals(LegForms.WAVE_STRIKE_SECONDS * 20, LegForms.WAVE_DELAY_TICKS, 1e-9, "the server beat is whole ticks");
        assertTrue(wave.get("right_leg").get("rotation").containsKey(beat), "the strike beat is a keyframe of the kicking leg");
        assertTrue(wave.get("right_leg").get("rotation").get(beat)[0] <= -90.0,
                "the kicking leg is straight out, level or higher, sole forward");
        double[] chamber = wave.get("right_leg").get("rotation").get(0.1);
        assertTrue(chamber != null && chamber[0] > -70.0 && chamber[0] <= -45.0,
                "at the chamber the knee is up but the leg is still tucked, got " + java.util.Arrays.toString(chamber));
        assertTrue(wave.get("left_leg").get("rotation").get(0.1)[0] >= 25.0, "a low crouch on the standing leg");
        assertTrue(wave.get("torso").get("rotation").get(beat)[0] < 0, "the body leans back into the kick");
        assertEquals("easeInOutCubic", easingAt(WAVE, "right_leg", "rotation", 0.1), "the leg arrives on the strike beat, not ticks before the fire");
        assertFalse(wave.get("body").get("rotation") != null
                        && wave.get("body").get("rotation").values().stream().anyMatch(v -> Math.abs(v[0]) > 1 || Math.abs(v[1]) > 1),
                "a standing kick: the body never flips or spins");
        assertTrue(length(WAVE) >= 0.8 && length(WAVE) <= 0.95, "a light kick: the clip ends within 0.95 s (was 1.0)");
    }

    @Test
    void theSomersaultRisesOnAnArcAndLandsLow() throws IOException {
        var flip = load(SOMERSAULT);
        double beat = seconds(LegForms.STRIKE_SECONDS);
        assertTrue(flip.get("body").get("position").get(beat)[1] >= 4.0, "rising arc: the body is lifted at the kick");
        double apex = flip.get("body").get("position").values().stream().mapToDouble(v -> v[1]).max().orElseThrow();
        assertTrue(apex >= 8.0, "the inverted body is lifted clear (the head stays over the ground), apex " + apex);
        assertTrue(flip.get("body").get("rotation").get(beat)[0] <= -45.0, "the flip is under way at the kick");
        assertEquals("easeOutExpo", easingAt(SOMERSAULT, "right_leg", "rotation", 0.0), "the kick snaps up");
        assertTrue(length(SOMERSAULT) >= 0.8 && length(SOMERSAULT) <= 0.95, "a light kick: the clip ends within 0.95 s (was 1.1)");
    }

    @Test
    void theTornadoKickJumpsAndTheLegComesRoundAtTheBeat() throws IOException {
        var spiral = load(SPIRAL);
        double beat = seconds(LegForms.SPIRAL_STRIKE_SECONDS);
        assertTrue(spiral.get("body").get("position").get(beat)[1] >= 4.0, "a JUMPING tornado kick: airborne at the beat");
        assertTrue(Math.abs(spiral.get("body").get("rotation").get(beat)[1]) >= 150.0, "half way round at the beat");
        assertTrue(spiral.get("torso").get("rotation").get(beat)[0] < 0, "FA-12: the torso leans back");
        assertTrue(Math.abs(spiral.get("torso").get("rotation").get(beat)[1]) >= 35.0, "and twists hard into the kick");
        assertTrue(spiral.get("right_leg").get("rotation").get(beat)[0] <= -90.0, "the kicking leg is level or higher");
        assertEquals("easeOutExpo", easingAt(SPIRAL, "right_leg", "rotation", 0.0), "the kick snaps out");
        assertTrue(length(SPIRAL) <= 0.95, "a light kick: the clip ends within 0.95 s (was 1.1)");
    }

    @Test
    void theDropkickIsAirborneAndTheBombStampsDownIntoAWideHorseStance() throws IOException {
        var kick = load(DROPKICK);
        double beat = seconds(LegFormsDropkick.STRIKE_SECONDS);
        assertTrue(kick.get("body").get("position").get(beat)[1] >= 2.0, "the dropkick leaves the ground");
        assertTrue(kick.get("head").get("rotation").get(beat)[0] >= 15.0, "chin tucked into the kick (15+ to read in game)");

        var bomb = load(BOMB);
        double bombBeat = seconds(LegFormsFireBomb.STRIKE_SECONDS);
        double spread = bomb.get("right_leg").get("rotation").get(bombBeat)[2] - bomb.get("left_leg").get("rotation").get(bombBeat)[2];
        assertTrue(spread >= 70.0, "a wide horse stance (legs rolled out), spread " + spread);
        assertTrue(bomb.get("body").get("position").get(bombBeat)[1] <= -2.5, "the body slams low");
        assertEquals("easeInQuart", easingAt(BOMB, "right_leg", "rotation", 0.0), "the stamp accelerates down");
        assertTrue(easingAt(BOMB, "right_arm", "rotation", bombBeat).matches("easeOut(Elastic|Back)"),
                "the flung arms recoil after the slam");
    }

    @Test
    void theBombLeapsTucksAndDivesBeforeItStamps() throws IOException {
        var bomb = load(BOMB);
        var y = bomb.get("body").get("position");
        double beat = seconds(LegFormsFireBomb.STRIKE_SECONDS);
        double apex = y.entrySet().stream().filter(e -> e.getKey() < beat).mapToDouble(e -> e.getValue()[1]).max().orElseThrow();
        assertTrue(apex >= 3.0, "the body rises before the stamp, apex " + apex);
        assertTrue(beat >= 0.4, "a long anticipation: the stamp comes at least 0.4 s into the clip");
        assertTrue(bomb.get("right_leg").get("rotation").get(0.2)[0] <= -60.0, "knees tucked in the leap");
        assertTrue(bomb.get("right_arm").get("rotation").get(0.3)[0] <= -150.0, "arms thrown overhead at the top");
    }

    @Test
    void theAbilityRegistersItsBeatsAgainstTheRightIds() {
        Abilities.bootstrap();
        assertEquals(4, Abilities.ANIMATIONS.strikeTicks(LegForms.ID));
        assertEquals(4, Abilities.ANIMATIONS.strikeTicks(LegForms.SPIRAL_ANIMATION_ID));
        assertEquals(3, Abilities.ANIMATIONS.strikeTicks(LegFormsDropkick.ID));
        assertEquals(10, Abilities.ANIMATIONS.strikeTicks(LegFormsFireBomb.ID));
        assertEquals(LegFormsFireBomb.IMPACT_TICKS, Abilities.ANIMATIONS.strikeTicks(LegFormsFireBomb.ID),
                "the blast goes off on the clip's strike beat");

        var root = Abilities.ANIMATIONS.get(LegForms.ID).orElseThrow();
        assertEquals("avatarbending:" + WINDUP, root.windup());
        assertEquals("avatarbending:" + SOMERSAULT, root.release());
        assertNull(root.loop(), "Leg Forms does not charge: no hold clip");
        assertEquals("avatarbending:" + DROPKICK, root.modifier(), "the family documents its modifier pose");

        var spiral = Abilities.ANIMATIONS.get(LegForms.SPIRAL_ANIMATION_ID).orElseThrow();
        assertEquals("avatarbending:" + SPIRAL, spiral.release(),
                "the airborne kick stamps its cast-time effect with the spiral id, so it needs its own binding");
        assertEquals("avatarbending:" + WINDUP, spiral.windup());
    }
}
