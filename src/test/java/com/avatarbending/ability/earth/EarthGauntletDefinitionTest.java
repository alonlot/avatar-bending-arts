package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthGauntletDefinitionTest {
    @Test
    void earthGauntletFamilyHasEtchingAndWriting() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:earth_gauntlet").orElseThrow();
        assertEquals(MasteryTier.NOVICE, root.requiredTier());
        assertTrue(root.usesCharge(), "hold L is both gauntlets");
        Ability etch = Abilities.REGISTRY.get("avatarbending:earth_gauntlet_earth_etching").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, etch.variant());
        assertEquals("avatarbending:earth_gauntlet", etch.family());
        Ability write = Abilities.REGISTRY.get("avatarbending:earth_gauntlet_earth_writing").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, write.variant());
        assertEquals("avatarbending:earth_gauntlet", write.family());
    }

    @Test
    void everyInputHasItsOwnHungGarClip() {
        Abilities.bootstrap();
        var root = Abilities.ANIMATIONS.get("avatarbending:earth_gauntlet").orElseThrow();
        assertEquals(EarthGauntlet.WINDUP_CLIP, root.windup());
        assertEquals(EarthGauntlet.CHARGE_LOOP_CLIP, root.loop());
        assertEquals(EarthGauntlet.RELEASE_CLIP, root.release());
        assertEquals(EarthGauntletEarthEtching.ETCHING_CLIP,
                Abilities.ANIMATIONS.get("avatarbending:earth_gauntlet_earth_etching").orElseThrow().release());
        assertEquals(EarthGauntletEarthWriting.WRITING_CLIP,
                Abilities.ANIMATIONS.get("avatarbending:earth_gauntlet_earth_writing").orElseThrow().release());
        assertEquals(EarthGauntlet.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:earth_gauntlet"));
    }
}
