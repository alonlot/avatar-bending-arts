package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.primitive.AnimationClipSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LavabendingDefinitionTest {

    @Test
    void lavabendingFamilyHasTheMoatAndCoolToStone() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:lavabending").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.MASTER, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals("avatarbending:lavabending", root.family());
        assertTrue(root.usesCharge(), "tap: lava disc, hold: lava column");
        assertDoesNotThrow(() -> root.getClass().getDeclaredMethod("chargingTick",
                net.minecraft.server.level.ServerPlayer.class, int.class),
                "the hold glows the aimed ground (overrides EarthAbility.chargingTick)");

        Ability moat = Abilities.REGISTRY.get("avatarbending:lavabending_lava_moat").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, moat.variant());
        assertEquals("avatarbending:lavabending", moat.family());
        assertEquals(MasteryTier.MASTER, moat.requiredTier());
        assertFalse(moat.usesCharge());

        Ability cool = Abilities.REGISTRY.get("avatarbending:lavabending_cool_to_stone").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, cool.variant());
        assertEquals("avatarbending:lavabending", cool.family());
        assertEquals(MasteryTier.MASTER, cool.requiredTier());
        assertFalse(cool.usesCharge());
    }

    @Test
    void everyVariantHasItsOwnClipAndTheBeatsMatchTheRules() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get("avatarbending:lavabending").orElseThrow();
        assertEquals("avatarbending:lavabending_windup", root.windup());
        assertEquals("avatarbending:lavabending_charge_loop", root.loop());
        assertEquals("avatarbending:lavabending_release", root.release());
        assertEquals("avatarbending:lavabending_moat", root.modifier());
        assertEquals("avatarbending:lavabending_moat",
                Abilities.ANIMATIONS.get("avatarbending:lavabending_lava_moat").orElseThrow().release());
        assertEquals("avatarbending:lavabending_cool",
                Abilities.ANIMATIONS.get("avatarbending:lavabending_cool_to_stone").orElseThrow().release());
        assertEquals(LavabendingRules.DISC_STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:lavabending"));
        assertEquals(LavabendingRules.MOAT_STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:lavabending_lava_moat"));
        assertEquals(LavabendingRules.COOL_STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:lavabending_cool_to_stone"));
        java.util.Map<String, String> charged = new java.util.HashMap<>();
        Abilities.ANIMATIONS.forEachChargedRelease(charged::put);
        assertEquals("avatarbending:lavabending_column", charged.get("avatarbending:lavabending"),
                "the held release is the column clip");
        assertEquals(com.avatarbending.primitive.AnimationPhase.CHARGED_RELEASE,
                Abilities.ANIMATIONS.releasePhase("avatarbending:lavabending", EarthRules.HOLD_THRESHOLD));
    }
}
