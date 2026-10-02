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

/** Fire Breathing (Fire spec ability 11): the family, its three members, their numbers and strings. */
class FireBreathingDefinitionTest {

    private static final String BREATH = "avatarbending:fire_breathing";
    private static final String WALL = "avatarbending:fire_breathing_wall";
    private static final String SMOKE = "avatarbending:fire_breathing_smoke";

    @Test
    void allThreeMembersAreRegisteredAtMasterTier() {
        Abilities.bootstrap();
        for (String id : new String[] {BREATH, WALL, SMOKE}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.MASTER, a.requiredTier());
            assertTrue(a.chiCost() > 0f, "an ability must cost chi");
            assertTrue(a.cooldownTicks() > 0);
        }
    }

    @Test
    void theWallIsTheModifierAndTheSmokeTheShiftVariantOfTheBreathFamily() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(BREATH).orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(BREATH, root.family());
        Ability wall = Abilities.REGISTRY.get(WALL).orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, wall.variant(), "the spec's R is the modifier variant");
        assertEquals(BREATH, wall.family());
        Ability smoke = Abilities.REGISTRY.get(SMOKE).orElseThrow();
        assertEquals(AbilityVariant.SHIFT, smoke.variant(), "the spec's shift is the shift variant");
        assertEquals(BREATH, smoke.family());
    }

    @Test
    void theInputKeysResolveTheFamilyToTheRightMember() {
        Abilities.bootstrap();
        assertEquals(BREATH, Abilities.REGISTRY.resolve(BREATH, AbilityVariant.PRIMARY));
        assertEquals(WALL, Abilities.REGISTRY.resolve(BREATH, AbilityVariant.MODIFIER));
        assertEquals(SMOKE, Abilities.REGISTRY.resolve(BREATH, AbilityVariant.SHIFT));
    }

    @Test
    void onlyTheRootIsOnTheWheel() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.isFamilyRoot(BREATH));
        assertFalse(Abilities.REGISTRY.isFamilyRoot(WALL));
        assertFalse(Abilities.REGISTRY.isFamilyRoot(SMOKE));
    }

    @Test
    void onlyTheBreathUsesTheHeldChargeSoOnlyItIsBilledForIt() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.get(BREATH).orElseThrow().usesCharge(), "hold: wider");
        assertFalse(Abilities.REGISTRY.get(WALL).orElseThrow().usesCharge());
        assertFalse(Abilities.REGISTRY.get(SMOKE).orElseThrow().usesCharge());
    }

    @Test
    void thePlansCostsAndCooldownsAreKept() {
        Abilities.bootstrap();
        Ability breath = Abilities.REGISTRY.get(BREATH).orElseThrow();
        Ability wall = Abilities.REGISTRY.get(WALL).orElseThrow();
        Ability smoke = Abilities.REGISTRY.get(SMOKE).orElseThrow();
        assertEquals(12f, breath.chiCost(), 0f);
        assertEquals(16f, wall.chiCost(), 0f);
        assertEquals(10f, smoke.chiCost(), 0f);
        assertEquals(30, breath.cooldownTicks());
        assertEquals(50, wall.cooldownTicks());
        assertEquals(70, smoke.cooldownTicks());
    }

    @Test
    void theLangFileNamesAndDescribesAllThreeAndNamesTheEntity() throws Exception {
        try (InputStream in = FireBreathingDefinitionTest.class.getResourceAsStream("/assets/avatarbending/lang/en_us.json")) {
            assertNotNull(in);
            JsonObject lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : new String[] {
                    "ability.avatarbending.fire_breathing", "ability.avatarbending.fire_breathing.desc",
                    "ability.avatarbending.fire_breathing_wall", "ability.avatarbending.fire_breathing_wall.desc",
                    "ability.avatarbending.fire_breathing_smoke", "ability.avatarbending.fire_breathing_smoke.desc",
                    "entity.avatarbending.fire_breath"}) {
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "missing lang key " + key);
            }
        }
    }

    @Test
    void everyMemberHasAnAnimationClipSetBecauseEachEmitsItsOwnCastBurst() {
        Abilities.bootstrap();
        var root = Abilities.ANIMATIONS.get(BREATH).orElseThrow();
        assertEquals("avatarbending:fire_breathing_windup", root.windup());
        assertEquals("avatarbending:fire_breathing_charge_loop", root.loop(), "the breath charges (hold = wider)");
        assertEquals("avatarbending:fire_breathing_release", root.release());
        assertEquals("avatarbending:fire_breathing_wall_release", root.modifier());
        var wall = Abilities.ANIMATIONS.get(WALL).orElseThrow();
        assertEquals("avatarbending:fire_breathing_wall_release", wall.release(),
                "a wall cast's packet carries the VARIANT id, so it needs its own release binding");
        assertEquals("avatarbending:fire_breathing_windup", wall.windup());
        var smoke = Abilities.ANIMATIONS.get(SMOKE).orElseThrow();
        assertEquals("avatarbending:fire_breathing_smoke_release", smoke.release());
        assertEquals("avatarbending:fire_breathing_windup", smoke.windup());
        for (String id : new String[] {BREATH, WALL, SMOKE}) {
            assertEquals(0, Abilities.ANIMATIONS.strikeTicks(id), "the server-side breath is never delayed: " + id);
        }
    }
}
