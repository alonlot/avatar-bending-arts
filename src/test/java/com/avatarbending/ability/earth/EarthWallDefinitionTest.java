package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationClipSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthWallDefinitionTest {

    @Test
    void wallStandsWithinAFifthOfASecondEvenAtFullWidth() {
        int rings = 7 / 2; // widest wall (7) has rings at 1, 2, 3 columns out
        assertTrue(rings * EarthWall.STAGGER_TICKS <= 8, "all columns stand within 0.4 s of the bridge beat");
        assertEquals(1, EarthWall.STAGGER_TICKS);
    }

    @Test
    void earthWallFamilyHasShieldAndShelter() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:earth_wall").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.NOVICE, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(10f, root.chiCost());
        assertEquals(40, root.cooldownTicks());
        assertTrue(root.usesCharge(), "hold L: taller and wider");
        assertDoesNotThrow(() -> root.getClass().getDeclaredMethod("chargingTick",
                net.minecraft.server.level.ServerPlayer.class, int.class),
                "the hold shows the ground trembling along the wall line (overrides EarthAbility.chargingTick)");

        Ability shield = Abilities.REGISTRY.get("avatarbending:earth_wall_rock_shield").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, shield.variant());
        assertEquals("avatarbending:earth_wall", shield.family());
        assertEquals(MasteryTier.NOVICE, shield.requiredTier());
        assertEquals(10, shield.cooldownTicks(), "short: the second cast hurls the slab");
        assertFalse(shield.usesCharge());

        Ability shelter = Abilities.REGISTRY.get("avatarbending:earth_wall_earth_shelter").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, shelter.variant());
        assertEquals("avatarbending:earth_wall", shelter.family());
        assertEquals(MasteryTier.NOVICE, shelter.requiredTier());
        assertEquals(100, shelter.cooldownTicks());
        assertFalse(shelter.usesCharge());
    }

    @Test
    void everyVariantHasItsOwnHungGarClip() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get("avatarbending:earth_wall").orElseThrow();
        assertEquals(EarthWall.WINDUP_CLIP, root.windup());
        assertEquals(EarthWall.CHARGE_LOOP_CLIP, root.loop());
        assertEquals(EarthWall.RELEASE_CLIP, root.release());
        assertEquals(EarthWallRockShield.SHIELD_CLIP, root.modifier());
        AnimationClipSet shield = Abilities.ANIMATIONS.get("avatarbending:earth_wall_rock_shield").orElseThrow();
        assertEquals(EarthWallRockShield.SHIELD_CLIP, shield.release());
        assertEquals(EarthWallRockShield.HURL_CLIP, shield.modifier(), "the hurl drives the cocked palm through");
        AnimationClipSet shelter = Abilities.ANIMATIONS.get("avatarbending:earth_wall_earth_shelter").orElseThrow();
        assertEquals(EarthWallEarthShelter.SHELTER_CLIP, shelter.release());
        assertEquals(EarthWall.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:earth_wall"),
                "the wall rises on the release clip's bridge beat");
    }
}
