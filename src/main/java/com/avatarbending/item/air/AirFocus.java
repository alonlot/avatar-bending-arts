package com.avatarbending.item.air;

import com.avatarbending.core.air.StaffFocus;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Resolves which focus an entity is holding. Plan 4B's entry point: {@link #multiplier}. */
public final class AirFocus {
    private AirFocus() {}

    public static StaffFocus.Kind of(ItemStack stack) {
        return stack.getItem() instanceof AirFocusItem focus ? focus.focusKind(stack) : StaffFocus.Kind.NONE;
    }

    public static StaffFocus.Kind kindFor(LivingEntity entity) {
        StaffFocus.Kind main = of(entity.getMainHandItem());
        return main != StaffFocus.Kind.NONE ? main : of(entity.getOffhandItem());
    }

    public static float multiplier(LivingEntity entity, StaffFocus.Stat stat) {
        return StaffFocus.multiplier(kindFor(entity), stat);
    }
}
