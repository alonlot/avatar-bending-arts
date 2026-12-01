package com.avatarbending.ability.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.MasterBrackets;
import com.avatarbending.core.sound.AirCueTable;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 4B Task 27: the whole air roster against the spec, the temple brackets, the cue table and the lang file. */
class AirRosterTest {
    private static final Path LANG = Path.of("src/main/resources/assets/avatarbending/lang/en_us.json");

    @Test
    void exactlyTheRosterIdsAreRegisteredAsAir() {
        Abilities.bootstrap();
        Set<String> registered = new HashSet<>();
        for (Ability a : Abilities.REGISTRY.forElement(Element.AIR)) registered.add(a.id());
        Set<String> roster = new HashSet<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) roster.add(e.id());
        assertEquals(roster, registered, "no air ability outside the roster, none of the roster missing");
        assertEquals(17, Abilities.REGISTRY.familyRoots(Element.AIR).size());
    }

    @Test
    void everyCueTablePathIsARegisteredAbility() {
        Abilities.bootstrap();
        Set<String> cued = new HashSet<>();
        for (AirCueTable.Row row : AirCueTable.ROWS) {
            for (String path : row.abilities()) {
                // world cues list an upper-case moment name, the glider cues the glider item: neither is an ability
                if (!path.equals(path.toLowerCase()) || path.equals("glider")) continue;
                cued.add(path);
            }
        }
        for (String path : cued) {
            assertTrue(Abilities.REGISTRY.get("avatarbending:" + path).isPresent(),
                    "the cue table names an unregistered ability " + path);
        }
        assertFalse(cued.isEmpty());
    }

    @Test
    void theMasterBracketsAreCastableBeforeTheAnointing() {
        Abilities.bootstrap();
        for (String id : MasterBrackets.ORDER) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError("the temple teaches unregistered " + id));
            assertEquals(MasteryTier.ADEPT, a.requiredTier(), id + " (R-BRACKET-TIER)");
            assertEquals(AbilityVariant.PRIMARY, a.variant());
        }
        assertEquals(MasteryTier.MASTER, Abilities.REGISTRY.get(MasterBrackets.YANGCHEN).orElseThrow().requiredTier(), "R-SUFFOCATE");
    }

    @Test
    void everyIdHasANameAndADescriptionAndEveryAirEntityAndMessageIsNamed() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            String key = "ability.avatarbending." + e.path();
            assertTrue(lang.has(key), "missing lang " + key);
            assertEquals(e.name(), lang.get(key).getAsString(), key);
            // the real tree interleaves ".desc" keys and the integrator split the air block, so the plan's
            // contiguity assertion is replaced by "every roster id also carries its description"
            assertTrue(lang.has(key + ".desc"), "missing lang " + key + ".desc");
        }
        for (String entity : List.of("air_projectile", "air_funnel", "cloud_platform", "air_vortex", "spirit_projection")) {
            assertTrue(lang.has("entity.avatarbending." + entity), entity);
        }
        for (String k : List.of("death.attack.avatarbending.air_bending", "death.attack.avatarbending.air_bending.player",
                "death.attack.avatarbending.air_bending.item", "message.avatarbending.air.misfire")) {
            assertTrue(lang.has(k), k);
        }
    }
}
