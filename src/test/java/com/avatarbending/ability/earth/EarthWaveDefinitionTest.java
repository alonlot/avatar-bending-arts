package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationClipSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthWaveDefinitionTest {

    @Test
    void earthWaveFamilyHasSurgeAndElevator() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:earth_wave").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.ADEPT, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(16f, root.chiCost());
        assertEquals(80, root.cooldownTicks());
        assertTrue(root.usesCharge(), "hold L: a longer, faster, taller ride");
        assertDoesNotThrow(() -> root.getClass().getDeclaredMethod("chargingTick",
                net.minecraft.server.level.ServerPlayer.class, int.class),
                "the hold shows the ground swelling under the feet (overrides EarthAbility.chargingTick)");

        Ability surge = Abilities.REGISTRY.get("avatarbending:earth_wave_outward_surge").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, surge.variant());
        assertEquals("avatarbending:earth_wave", surge.family());
        assertEquals(MasteryTier.ADEPT, surge.requiredTier());
        assertEquals(16f, surge.chiCost());
        assertEquals(80, surge.cooldownTicks());
        assertFalse(surge.usesCharge());

        Ability elevator = Abilities.REGISTRY.get("avatarbending:earth_wave_earth_elevator").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, elevator.variant());
        assertEquals("avatarbending:earth_wave", elevator.family());
        assertEquals(MasteryTier.ADEPT, elevator.requiredTier());
        assertEquals(14f, elevator.chiCost());
        assertEquals(60, elevator.cooldownTicks());
        assertFalse(elevator.usesCharge());
    }

    @Test
    void everyVariantHasItsOwnHungGarClipAndBeat() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get("avatarbending:earth_wave").orElseThrow();
        assertEquals(EarthWave.WINDUP_CLIP, root.windup());
        assertEquals(EarthWave.CHARGE_LOOP_CLIP, root.loop());
        assertEquals(EarthWave.RELEASE_CLIP, root.release());
        assertEquals(EarthWaveOutwardSurge.SURGE_CLIP, root.modifier());
        AnimationClipSet surge = Abilities.ANIMATIONS.get("avatarbending:earth_wave_outward_surge").orElseThrow();
        assertEquals(EarthWaveOutwardSurge.SURGE_CLIP, surge.release());
        AnimationClipSet elevator = Abilities.ANIMATIONS.get("avatarbending:earth_wave_earth_elevator").orElseThrow();
        assertEquals(EarthWaveEarthElevator.ELEVATOR_CLIP, elevator.release());
        assertEquals(EarthWaveEarthElevator.FOLD_CLIP, elevator.modifier(), "stair folding presses the palms flat");
        assertEquals(EarthWave.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:earth_wave"),
                "the crest heaves up on the release clip's rise");
        assertEquals(EarthWaveOutwardSurge.PUSH_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:earth_wave_outward_surge"),
                "the surge leaves on the double push");
        assertEquals(EarthWaveEarthElevator.LIFT_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:earth_wave_earth_elevator"),
                "the chunk breaks loose as the palms lift");
        assertTrue(EarthWave.POSE_CLIPS.contains(EarthWave.RIDE_CLIP));
        assertTrue(EarthWave.POSE_CLIPS.contains(EarthWaveEarthElevator.RIDE_CLIP));
    }
}
