package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DustCloudDefinitionTest {
    @Test
    void dustCloudFamilyHasStormAndDustStepping() {
        Abilities.bootstrap();
        Ability cloud = Abilities.REGISTRY.get("avatarbending:dust_cloud").orElseThrow();
        assertEquals(MasteryTier.ADEPT, cloud.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, cloud.variant());
        assertEquals(10f, cloud.chiCost());
        assertEquals(60, cloud.cooldownTicks());
        Ability storm = Abilities.REGISTRY.get("avatarbending:dust_cloud_summon_the_storm").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, storm.variant());
        assertEquals("avatarbending:dust_cloud", storm.family());
        assertEquals(MasteryTier.ADEPT, storm.requiredTier());
        assertEquals(14f, storm.chiCost());
        assertEquals(200, storm.cooldownTicks());
        Ability step = Abilities.REGISTRY.get("avatarbending:dust_cloud_dust_stepping").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, step.variant());
        assertEquals("avatarbending:dust_cloud", step.family());
        assertEquals(MasteryTier.ADEPT, step.requiredTier());
        assertEquals(12f, step.chiCost());
        assertEquals(200, step.cooldownTicks());
    }

    @Test
    void theStampsSitOnTheShimmysBeats() {
        Abilities.bootstrap();
        assertEquals(DustCloud.STAMP_TICKS[0], Abilities.ANIMATIONS.strikeTicks("avatarbending:dust_cloud"),
                "the cloud rises on the shimmy's first stamp");
        for (int i = 1; i < DustCloud.STAMP_TICKS.length; i++) {
            assertEquals(6, DustCloud.STAMP_TICKS[i] - DustCloud.STAMP_TICKS[i - 1], "an even, fast stamping cadence");
        }
    }
}
