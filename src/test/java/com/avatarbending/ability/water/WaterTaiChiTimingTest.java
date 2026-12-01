package com.avatarbending.ability.water;

import com.avatarbending.ability.Abilities;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Water is Tai Chi: long anticipation and follow-through. Every press (an ability that does not read
 * the charge) gets a release whose strike comes at least 0.45 s in and whose follow-through
 * (length - strike) lasts at least 0.6 s, with the head and both legs keyed. The mist step is a dodge
 * and stays quick (ruling: a dodge is not a press to be slowed).
 */
class WaterTaiChiTimingTest {

    private static final double MIN_STRIKE = 0.45;
    private static final double MIN_FOLLOW_THROUGH = 0.6;
    private static final String QUICK_DODGE = "ice_sled_mist_step";

    @Test
    void everyPressHasALongAnticipationAndFollowThroughAndKeysHeadAndLegs() throws Exception {
        Abilities.bootstrap();
        List<String> failures = new ArrayList<>();
        int checked = 0;
        for (WaterAbility a : WaterAbilities.all()) {
            if (a.usesCharge()) continue;
            String name = com.avatarbending.core.water.WaterAbilityIds.name(a.id());
            if (name.equals(QUICK_DODGE)) continue;
            checked++;
            String clip = WaterAnimations.clipBase(name) + "_release";
            JsonObject anim = load(clip).getAsJsonObject("animations").getAsJsonObject(clip);
            double length = anim.get("animation_length").getAsDouble();
            double strike = WaterAnimations.strikeSeconds(name);
            if (strike < MIN_STRIKE - 1e-4) failures.add(name + ": strike " + strike + " s < " + MIN_STRIKE);
            if (length - strike < MIN_FOLLOW_THROUGH - 1e-4) {
                failures.add(name + ": follow-through " + (length - strike) + " s < " + MIN_FOLLOW_THROUGH);
            }
            JsonObject bones = anim.getAsJsonObject("bones");
            for (String bone : List.of("head", "right_leg", "left_leg")) {
                boolean keyed = false;
                if (bones.has(bone)) {
                    for (var channel : bones.getAsJsonObject(bone).entrySet()) {
                        if (channel.getValue().getAsJsonObject().size() >= 2) keyed = true;
                    }
                }
                if (!keyed) failures.add(name + ": " + bone + " is not keyed");
            }
        }
        assertTrue(checked > 0, "the roster has presses");
        assertTrue(failures.isEmpty(), "presses too abrupt for Tai Chi:\n" + String.join("\n", failures));
    }

    private static JsonObject load(String clip) throws Exception {
        try (InputStream in = WaterTaiChiTimingTest.class
                .getResourceAsStream("/assets/avatarbending/player_animation/" + clip + ".json")) {
            assertNotNull(in, "missing clip " + clip);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
