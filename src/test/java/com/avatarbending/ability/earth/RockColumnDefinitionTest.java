package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.earth.ColumnTravel;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.AnimationPhase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 3B Task 6: Rock Column (#2) and its ground shift modifier are registered with their clips. */
class RockColumnDefinitionTest {

    @Test
    void rockColumnFamilyIsRegistered() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:rock_column").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.NOVICE, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals("avatarbending:rock_column", root.family());
        assertEquals(8f, root.chiCost());
        assertEquals(20, root.cooldownTicks());
        assertTrue(root.usesCharge(), "hold-L rut stream needs the charge");
        assertDoesNotThrow(() -> RockColumn.class.getDeclaredMethod("chargingTick",
                net.minecraft.server.level.ServerPlayer.class, int.class), "a hold must show feedback in the world (chargingTick on the root)");

        Ability shift = Abilities.REGISTRY.get("avatarbending:rock_column_ground_shift").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, shift.variant());
        assertEquals("avatarbending:rock_column", shift.family());
        assertEquals(MasteryTier.NOVICE, shift.requiredTier());
        assertEquals(10f, shift.chiCost());
        assertEquals(40, shift.cooldownTicks());
        assertFalse(shift.usesCharge(), "ground shift is a tap");
    }

    @Test
    void theRootCarriesTheUppercutAndTheGroundShiftSweep() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get("avatarbending:rock_column").orElseThrow();
        assertEquals(RockColumn.WINDUP_CLIP, root.windup());
        assertEquals(RockColumn.CHARGE_LOOP_CLIP, root.loop());
        assertEquals(RockColumn.RELEASE_CLIP, root.release());
        assertEquals(RockColumnGroundShift.SHIFT_CLIP, root.modifier());
        AnimationClipSet shift = Abilities.ANIMATIONS.get("avatarbending:rock_column_ground_shift").orElseThrow();
        assertEquals(RockColumnGroundShift.SHIFT_CLIP, shift.release());
        assertEquals(AnimationPhase.CHARGED_RELEASE, Abilities.ANIMATIONS.releasePhase("avatarbending:rock_column", 1f),
                "a held cast plays the stream's own forward press");
        assertEquals(AnimationPhase.RELEASE, Abilities.ANIMATIONS.releasePhase("avatarbending:rock_column", 0f),
                "a tap plays the uppercut");
        assertEquals(RockColumn.STREAM_CLIP,
                Abilities.ANIMATIONS.clipFor("avatarbending:rock_column", AnimationPhase.CHARGED_RELEASE).orElseThrow());
    }

    @Test
    void theColumnRisesAfterTheStampAndTheMoundsRun() {
        assertEquals(ColumnTravel.STAMP_TICKS, Math.round(RockColumn.STRIKE_SECONDS * 20f));
        assertTrue(RockColumn.RISE_TICKS >= 3 && RockColumn.RISE_TICKS < ColumnTravel.MAX_ERUPT_TICKS,
                "the rock is seen rising before it stands");
        assertTrue(ColumnTravel.eruptTicks(3, RockColumn.RISE_TICKS) < ColumnTravel.eruptTicks(10, RockColumn.RISE_TICKS));
        assertTrue(ColumnTravel.MAX_ERUPT_TICKS <= 16, "never later than 0.8 s");
    }
}
