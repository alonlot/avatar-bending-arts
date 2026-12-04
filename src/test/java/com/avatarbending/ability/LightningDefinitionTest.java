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

/** Lightning (Fire spec ability 13): the family, its two members, their numbers and strings. */
class LightningDefinitionTest {

    private static final String BOLT = "avatarbending:lightning";
    private static final String REDIRECT = "avatarbending:lightning_redirect";

    @Test
    void bothMembersAreMasterTierFireAbilities() {
        Abilities.bootstrap();
        for (String id : new String[] {BOLT, REDIRECT}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.MASTER, a.requiredTier(), id);
            assertTrue(a.chiCost() > 0f && a.cooldownTicks() > 0);
        }
    }

    @Test
    void lightningIsTheMostExpensiveAndSlowestAbilityOfTheWholeRoster() {
        Abilities.bootstrap();
        Ability bolt = Abilities.REGISTRY.get(BOLT).orElseThrow();
        assertTrue(bolt.chiCost() >= 25f, "lightning must be the most expensive Fire ability");
        assertTrue(bolt.cooldownTicks() >= 100, "lightning must have the longest cooldown");
        for (Ability other : Abilities.REGISTRY.all()) {
            // Scoped to FIRE (4B drift E4): the bolt is the most expensive FIRE ability; other elements tune their own.
            if (other.id().equals(BOLT) || other.element() != Element.FIRE) continue;
            assertTrue(bolt.chiCost() > other.chiCost(), "costs more chi than " + other.id());
            assertTrue(bolt.cooldownTicks() > other.cooldownTicks(), "recharges slower than " + other.id());
        }
    }

    @Test
    void theRedirectionStanceIsTheModifierVariantOfTheBoltFamily() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get(BOLT).orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(BOLT, root.family());
        Ability redirect = Abilities.REGISTRY.get(REDIRECT).orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, redirect.variant(), "the spec's R is the modifier variant");
        assertEquals(BOLT, redirect.family());
        assertEquals(BOLT, Abilities.REGISTRY.resolve(BOLT, AbilityVariant.PRIMARY));
        assertEquals(REDIRECT, Abilities.REGISTRY.resolve(BOLT, AbilityVariant.MODIFIER));
        assertEquals(BOLT, Abilities.REGISTRY.resolve(BOLT, AbilityVariant.SHIFT),
                "the spec has no shift variant: shift falls back to the primary");
        assertTrue(Abilities.REGISTRY.isFamilyRoot(BOLT));
        assertFalse(Abilities.REGISTRY.isFamilyRoot(REDIRECT), "only the root is on the wheel");
    }

    @Test
    void onlyTheBoltUsesTheHeldChargeSoOnlyItIsBilledForIt() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.get(BOLT).orElseThrow().usesCharge(), "hold L: charge, then bolt");
        assertFalse(Abilities.REGISTRY.get(REDIRECT).orElseThrow().usesCharge());
    }

    @Test
    void theStanceCooldownOutlastsTheStanceSoItCannotBeHeldUpPermanently() {
        Abilities.bootstrap();
        Ability redirect = Abilities.REGISTRY.get(REDIRECT).orElseThrow();
        assertTrue(redirect.cooldownTicks() >= 2 * com.avatarbending.ability.fire.LightningCurve.STANCE_TICKS);
    }

    @Test
    void theLangFileNamesAndDescribesBothAndNamesTheEntity() throws Exception {
        try (InputStream in = LightningDefinitionTest.class.getResourceAsStream("/assets/avatarbending/lang/en_us.json")) {
            assertNotNull(in);
            JsonObject lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : new String[] {
                    "ability.avatarbending.lightning", "ability.avatarbending.lightning.desc",
                    "ability.avatarbending.lightning_redirect", "ability.avatarbending.lightning_redirect.desc",
                    "entity.avatarbending.lightning_bolt_construct"}) {
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "missing lang key " + key);
            }
        }
    }

    @Test
    void bothMembersHaveAnAnimationClipSetBecauseEachEmitsItsOwnCastEffect() {
        Abilities.bootstrap();
        var root = Abilities.ANIMATIONS.get(BOLT).orElseThrow();
        assertEquals("avatarbending:lightning_windup", root.windup());
        assertEquals("avatarbending:lightning_charge_loop", root.loop(), "lightning charges (hold L)");
        assertEquals("avatarbending:lightning_release", root.release());
        assertEquals("avatarbending:lightning_redirect_release", root.modifier());
        var redirect = Abilities.ANIMATIONS.get(REDIRECT).orElseThrow();
        assertEquals("avatarbending:lightning_redirect_release", redirect.release(),
                "a stance cast's packet carries the VARIANT id, so it needs its own release binding");
        assertNull(redirect.loop(), "the stance never charges");
        assertEquals("avatarbending:lightning_redirect_absorb", redirect.modifier(),
                "the catch plays its own clip (server phase MODIFIER)");
        assertEquals(com.avatarbending.ability.fire.Lightning.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(BOLT),
                "the bolt leaves on the release clip's strike beat, after the gathering cock");
        assertEquals(4, com.avatarbending.ability.fire.Lightning.STRIKE_TICKS, "0.2 s: a 0.1 s cock then the point; the bolt is out within 2-4 t of the push-out pose (was 8 t)");
        assertEquals(0, Abilities.ANIMATIONS.strikeTicks(REDIRECT),
                "the redirect stance is an instant guard (a bolt may already be in flight): never delayed");
    }
}
