package com.avatarbending.ability.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/**
 * Water spec 2.1 "Arm dependence": waterbending is "almost entirely dependent on the movement of
 * the bender's arms"; arm-bound, grappled or chi-blocked states disable everything except #3
 * shift, #9 and #10 (enforced by {@code WaterCastRules} through
 * {@code WaterPassives.allowedWhileArmsBound}). The state is an expiry game time in the entity's
 * Forge persistent data, so any system (Ice Prison's full encasement, Bloodbending's hold, a
 * future chi-blocker) can bind anyone, player or mob.
 */
public final class ArmBinding {
    public static final String KEY = "avatarbending_arms_bound_until";

    private ArmBinding() {}

    /** Binds for at least {@code ticks} more ticks (never shortens an existing binding). */
    public static void bind(LivingEntity entity, int ticks) {
        long until = entity.level().getGameTime() + Math.max(0, ticks);
        CompoundTag data = entity.getPersistentData();
        if (data.getLong(KEY) < until) data.putLong(KEY, until);
    }

    public static boolean isBound(LivingEntity entity) {
        return entity.getPersistentData().getLong(KEY) > entity.level().getGameTime();
    }

    public static void release(LivingEntity entity) { entity.getPersistentData().remove(KEY); }
}
