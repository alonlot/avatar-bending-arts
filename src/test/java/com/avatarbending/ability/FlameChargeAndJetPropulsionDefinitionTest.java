package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1D task 14: Flame Charge (Adept) with its recoil variant, Jet Propulsion (MASTER) with its
 * air-walk and wall-run variants. Registered through {@code FireAbilities} as families.
 */
class FlameChargeAndJetPropulsionDefinitionTest {

    private static final String CHARGE = "avatarbending:flame_charge";
    private static final String RECOIL = "avatarbending:flame_charge_recoil";
    private static final String JET = "avatarbending:jet_propulsion";
    private static final String AIR_WALK = "avatarbending:jet_propulsion_air_walk";
    private static final String WALL_RUN = "avatarbending:jet_propulsion_wall_run";

    @Test
    void flameChargeVariantsAreAdept() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get(CHARGE).orElseThrow().requiredTier());
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get(RECOIL).orElseThrow().requiredTier());
    }

    @Test
    void jetPropulsionVariantsAreMasterEachChecked() {
        Abilities.bootstrap();
        for (String id : new String[] {JET, AIR_WALK, WALL_RUN}) {
            assertEquals(MasteryTier.MASTER, Abilities.REGISTRY.get(id).orElseThrow().requiredTier(),
                    id + " is Master: the tier is checked per variant");
        }
    }

    @Test
    void everyMemberIsAFireAbilityWithACostAndACooldown() {
        Abilities.bootstrap();
        for (String id : new String[] {CHARGE, RECOIL, JET, AIR_WALK, WALL_RUN}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element(), id);
            assertTrue(a.chiCost() > 0f, id + " must cost chi");
            assertTrue(a.cooldownTicks() > 0, id + " must have a cooldown");
            assertTrue(a instanceof ServerAbility, id + " must be executable");
        }
    }

    @Test
    void theRecoilIsTheModifierVariantOfFlameCharge() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(CHARGE).orElseThrow();
        Ability recoil = Abilities.REGISTRY.get(RECOIL).orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(CHARGE, root.family());
        assertEquals(AbilityVariant.MODIFIER, recoil.variant(), "the spec's R is the modifier variant");
        assertEquals(CHARGE, recoil.family());
        assertEquals(RECOIL, Abilities.REGISTRY.resolve(CHARGE, AbilityVariant.MODIFIER));
        assertEquals(CHARGE, Abilities.REGISTRY.resolve(CHARGE, AbilityVariant.SHIFT),
                "Flame Charge has no shift variant: falls back to the primary");
    }

    @Test
    void jetPropulsionIsOneFamilyWithAModifierAndAShiftVariant() {
        Abilities.bootstrap();
        assertEquals(AbilityVariant.PRIMARY, Abilities.REGISTRY.get(JET).orElseThrow().variant());
        assertEquals(AbilityVariant.MODIFIER, Abilities.REGISTRY.get(AIR_WALK).orElseThrow().variant(),
                "the spec's R (air-walk) is the modifier variant");
        assertEquals(AbilityVariant.SHIFT, Abilities.REGISTRY.get(WALL_RUN).orElseThrow().variant(),
                "the spec's shift (wall run) is the shift variant");
        for (String id : new String[] {JET, AIR_WALK, WALL_RUN}) {
            assertEquals(JET, Abilities.REGISTRY.get(id).orElseThrow().family(), id);
        }
        assertEquals(AIR_WALK, Abilities.REGISTRY.resolve(JET, AbilityVariant.MODIFIER));
        assertEquals(WALL_RUN, Abilities.REGISTRY.resolve(JET, AbilityVariant.SHIFT));
        assertEquals(JET, Abilities.REGISTRY.resolve(JET, AbilityVariant.PRIMARY));
    }

    @Test
    void onlyTheFamilyRootsAreOnTheWheel() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.isFamilyRoot(CHARGE));
        assertTrue(Abilities.REGISTRY.isFamilyRoot(JET));
        for (String id : new String[] {RECOIL, AIR_WALK, WALL_RUN}) {
            assertFalse(Abilities.REGISTRY.isFamilyRoot(id), id);
        }
    }

    @Test
    void theLangFileNamesAndDescribesEveryAbilityAndEntity() throws Exception {
        try (InputStream in = FlameChargeAndJetPropulsionDefinitionTest.class
                .getResourceAsStream("/assets/avatarbending/lang/en_us.json")) {
            assertNotNull(in);
            JsonObject lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String path : new String[] {"flame_charge", "flame_charge_recoil", "jet_propulsion",
                    "jet_propulsion_air_walk", "jet_propulsion_wall_run"}) {
                for (String key : new String[] {"ability.avatarbending." + path, "ability.avatarbending." + path + ".desc"}) {
                    assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "missing lang key " + key);
                }
            }
            for (String key : new String[] {"entity.avatarbending.flame_charge_construct",
                    "entity.avatarbending.jet_propulsion_construct"}) {
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "missing lang key " + key
                        + " (a kill message would show the raw key)");
            }
        }
    }

    @Test
    void everyMemberHasAnimationClipsAndTheRootsCarryTheirWindupAndModifier() {
        Abilities.bootstrap();
        var charge = Abilities.ANIMATIONS.get(CHARGE).orElseThrow();
        assertEquals("avatarbending:flame_charge_windup", charge.windup());
        assertEquals("avatarbending:flame_charge_release", charge.release());
        assertNull(charge.loop(), "Flame Charge does not charge: no hold clip");
        assertEquals("avatarbending:flame_charge_recoil_release", charge.modifier());
        var recoil = Abilities.ANIMATIONS.get(RECOIL).orElseThrow();
        assertEquals("avatarbending:flame_charge_recoil_release", recoil.release(),
                "a recoil cast's packet carries the VARIANT id, so it needs its own release binding");
        assertEquals("avatarbending:flame_charge_windup", recoil.windup());

        var jet = Abilities.ANIMATIONS.get(JET).orElseThrow();
        assertEquals("avatarbending:jet_propulsion_windup", jet.windup());
        assertEquals("avatarbending:jet_propulsion_charge_loop", jet.loop(), "Jet Propulsion charges (hold = longer flight)");
        assertEquals("avatarbending:jet_propulsion_release", jet.release());
        assertEquals("avatarbending:jet_propulsion_air_walk_release", jet.modifier());
        assertEquals("avatarbending:jet_propulsion_air_walk_release",
                Abilities.ANIMATIONS.get(AIR_WALK).orElseThrow().release());
        assertEquals("avatarbending:jet_propulsion_wall_run_release",
                Abilities.ANIMATIONS.get(WALL_RUN).orElseThrow().release());
        for (String id : new String[] {CHARGE, RECOIL, JET, AIR_WALK, WALL_RUN}) {
            assertEquals(0, Abilities.ANIMATIONS.strikeTicks(id), "the server-side movement is never delayed: " + id);
        }
    }
}
