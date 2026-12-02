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

class FireWhipDefinitionTest {

    private static final String WHIP = "avatarbending:fire_whip";
    private static final String BARRAGE = "avatarbending:fire_whip_barrage";

    @Test
    void bothMembersAreRegisteredAtAdeptTier() {
        Abilities.bootstrap();
        for (String id : new String[] {WHIP, BARRAGE}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.ADEPT, a.requiredTier());
            assertTrue(a.chiCost() > 0f, "an ability must cost chi");
            assertTrue(a.cooldownTicks() > 0);
        }
    }

    @Test
    void theBarrageIsTheModifierVariantOfTheWhipFamily() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(WHIP).orElseThrow();
        Ability barrage = Abilities.REGISTRY.get(BARRAGE).orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(WHIP, root.family());
        assertEquals(AbilityVariant.MODIFIER, barrage.variant(), "the spec's R is the modifier variant");
        assertEquals(WHIP, barrage.family());
    }

    @Test
    void theModifierKeyResolvesTheWhipFamilyToTheBarrage() {
        Abilities.bootstrap();
        assertEquals(BARRAGE, Abilities.REGISTRY.resolve(WHIP, AbilityVariant.MODIFIER));
        assertEquals(WHIP, Abilities.REGISTRY.resolve(WHIP, AbilityVariant.PRIMARY));
        assertEquals(WHIP, Abilities.REGISTRY.resolve(WHIP, AbilityVariant.SHIFT),
                "Fire Whip has no shift variant: falls back to the primary");
    }

    @Test
    void onlyTheRootIsOnTheWheel() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.isFamilyRoot(WHIP));
        assertFalse(Abilities.REGISTRY.isFamilyRoot(BARRAGE));
    }

    @Test
    void theBarrageCostsMoreAndRestsLongerThanTheLash() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(WHIP).orElseThrow();
        Ability barrage = Abilities.REGISTRY.get(BARRAGE).orElseThrow();
        assertTrue(barrage.chiCost() > root.chiCost());
        assertTrue(barrage.cooldownTicks() > root.cooldownTicks());
    }

    @Test
    void theLangFileNamesBothAbilitiesDescribesThemAndNamesTheEntity() throws Exception {
        try (InputStream in = FireWhipDefinitionTest.class.getResourceAsStream("/assets/avatarbending/lang/en_us.json")) {
            assertNotNull(in);
            JsonObject lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : new String[] {
                    "ability.avatarbending.fire_whip", "ability.avatarbending.fire_whip.desc",
                    "ability.avatarbending.fire_whip_barrage", "ability.avatarbending.fire_whip_barrage.desc",
                    "entity.avatarbending.fire_whip"}) {
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "missing lang key " + key);
            }
        }
    }

    @Test
    void theWhipHasAnAnimationClipSetForTheRootAndForTheBarrage() {
        Abilities.bootstrap();
        var root = Abilities.ANIMATIONS.get(WHIP).orElseThrow();
        assertEquals("avatarbending:fire_whip_windup", root.windup());
        assertEquals("avatarbending:fire_whip_charge_loop", root.loop(), "the whip charges (hold = longer reach)");
        assertEquals("avatarbending:fire_whip_release", root.release());
        assertEquals("avatarbending:fire_whip_barrage_release", root.modifier());
        var barrage = Abilities.ANIMATIONS.get(BARRAGE).orElseThrow();
        assertEquals("avatarbending:fire_whip_barrage_release", barrage.release(),
                "a barrage cast's packet carries the VARIANT id, so it needs its own release binding");
        assertEquals("avatarbending:fire_whip_windup", barrage.windup());
        assertEquals(com.avatarbending.ability.fire.FireWhip.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(WHIP),
                "the lash leaves on the release clip's strike beat, after the cock-back");
        assertEquals(8, com.avatarbending.ability.fire.FireWhip.STRIKE_TICKS, "0.4 s of anticipation");
        assertEquals(com.avatarbending.ability.fire.FireWhipBarrage.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(BARRAGE),
                "the barrage lashes leave on its own strike beat, after the cock-back");
        assertEquals(6, com.avatarbending.ability.fire.FireWhipBarrage.STRIKE_TICKS, "0.3 s of anticipation");
    }
}
