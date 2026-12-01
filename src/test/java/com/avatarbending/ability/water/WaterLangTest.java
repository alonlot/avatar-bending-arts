package com.avatarbending.ability.water;

import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterCastRules;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Every water id, deny message and entity has an English name (canon names, rule 5). */
class WaterLangTest {
    private static final Path LANG = Path.of("src/main/resources/assets/avatarbending/lang/en_us.json");

    @Test
    void everyWaterKeyIsNamed() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
        for (String name : WaterAbilityIds.allNames()) present(lang, "ability.avatarbending." + name);
        for (String key : List.of(WaterCastRules.DENY_ECLIPSE, WaterCastRules.DENY_ARMS_BOUND,
                WaterCastRules.DENY_NO_SOURCE, WaterCastRules.DENY_BLOODBENDING_DISABLED,
                WaterCastRules.DENY_NOT_FULL_MOON, WaterCastRules.DENY_NEEDS_RAIN,
                WaterCastRules.DENY_NEEDS_SNOW, WaterCastRules.DENY_NO_LIQUID)) present(lang, key);
        for (String entity : List.of("water_mass", "water_projectile", "water_ward", "vapor_cloud", "water_cloak",
                "ice_sled", "water_spout", "suspended_rain", "huu_vine", "blood_hold")) {
            present(lang, "entity.avatarbending." + entity);
        }
        present(lang, "death.attack.avatarbending.water_bending");
        assertTrue(lang.get("ability.avatarbending.water_whip_kick").getAsString().contains("post-war"),
                "the water kick is labelled as a later-era (pro-bending) technique");
    }

    private static void present(JsonObject lang, String key) {
        assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "missing lang key " + key);
    }
}
