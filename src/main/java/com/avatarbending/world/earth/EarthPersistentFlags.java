package com.avatarbending.world.earth;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Earth flags that must survive death and relog, stored under
 * {@code getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("avatarbending_earth")}
 * (Forge copies the persisted tag across ServerPlayer.restoreFrom). The Blind Bandit flag is the
 * P-3 unlock set by the badgermole trial (Plan 3D) and read by a later animation follow-up.
 */
public final class EarthPersistentFlags {
    public static final String KEY = "avatarbending_earth";
    public static final String BLIND_BANDIT = "blind_bandit";

    private EarthPersistentFlags() {}

    public static boolean blindBandit(Player player) {
        return flag(player, BLIND_BANDIT);
    }

    public static void setBlindBandit(Player player, boolean value) {
        setFlag(player, BLIND_BANDIT, value);
    }

    public static boolean flag(Player player, String name) {
        return earth(player).getBoolean(name);
    }

    public static void setFlag(Player player, String name, boolean value) {
        CompoundTag root = player.getPersistentData();
        // getCompound returns a detached empty tag when the key is absent: write every level back.
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag earth = persisted.getCompound(KEY);
        earth.putBoolean(name, value);
        persisted.put(KEY, earth);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static CompoundTag earth(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
    }
}
