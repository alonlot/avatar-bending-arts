package com.avatarbending.ability.fire;

import com.avatarbending.ability.Abilities;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fight feel 2.1 (fire timing): light fire release clips end within 0.95 s with their strike beat kept as a
 * keyframe, and the fire / bolt / jet appears within 4 ticks of the release (no empty ticks after the pose).
 * The shared timing table and cancel point belong to the combat core; each ability's strike beat is registered
 * with its clips here until that table exists (TODO: move into the table).
 */
class FireLightTimingTest {
    /** clip name -> strike seconds (the ability's registered beat). */
    private static final Map<String, Float> LIGHT_RELEASES = Map.of(
            "fire_fists_release", FireFistsAnimation.STRIKE_SECONDS,
            "fire_blade_release", FireBlade.STRIKE_SECONDS,
            "fire_whip_release", FireWhip.STRIKE_SECONDS,
            "flame_knives_release", FlameKnives.STRIKE_SECONDS,
            "leg_forms_release", LegForms.STRIKE_SECONDS,
            "leg_forms_spiral_release", LegForms.SPIRAL_STRIKE_SECONDS,
            "leg_forms_wave_release", LegForms.WAVE_STRIKE_SECONDS,
            "leg_forms_dropkick_release", LegFormsDropkick.STRIKE_SECONDS);

    private static JsonObject clip(String name) throws IOException {
        try (InputStream in = FireLightTimingTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + name + ".json")) {
            assertNotNull(in, name);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("animations").getAsJsonObject(name);
        }
    }

    @Test
    void lightReleaseClipsEndWithinNinetyFiveHundredthsWithTheStrikeKeyKept() throws IOException {
        for (var e : LIGHT_RELEASES.entrySet()) {
            JsonObject anim = clip(e.getKey());
            double length = anim.get("animation_length").getAsDouble();
            assertTrue(length <= FireTimings.LIGHT_RELEASE_MAX_SECONDS + 1e-6, e.getKey() + " ends at " + length + " s, light class is <= 0.95 s");
            String strike = String.valueOf((double) Math.round(e.getValue() * 100) / 100.0);
            boolean found = false;
            for (var bone : anim.getAsJsonObject("bones").entrySet()) {
                for (var ch : bone.getValue().getAsJsonObject().entrySet()) {
                    if (ch.getValue().getAsJsonObject().has(strike)) found = true;
                }
            }
            assertTrue(found, e.getKey() + " keeps a keyframe on its strike beat " + strike);
        }
    }

    @Test
    void theFireIsOutWithinFourTicksOfTheRelease() {
        assertTrue(FireFists.LAUNCH_DELAY_TICKS <= 3, "tap jab: strike 2-3 t");
        assertTrue(FireFists.CHARGED_LAUNCH_DELAY_TICKS <= 4, "charged blast: strike 2-4 t (was 8)");
        assertTrue(Lightning.STRIKE_TICKS <= 4, "lightning: the bolt leaves 2-4 t after the push-out (was 8)");
        assertTrue(FireStream.STRIKE_TICKS <= 4, "fire stream: the jet is out within 4 t (was 8)");
        Abilities.bootstrap();
        assertEquals(FireStream.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(FireStream.ID));
    }

    @Test
    void firstShotsCrossADuelGapInFourToEightTicks() {
        double gap = 12.0;
        assertTrue(gap / FireFistsCurve.speed(0f) <= 8.0, "fire fist tap: 12 blocks in " + gap / FireFistsCurve.speed(0f) + " t");
        assertTrue(FireFistsCurve.speed(0f) >= 1.5 && FireFistsCurve.speed(0f) <= 3.0);
    }
}
