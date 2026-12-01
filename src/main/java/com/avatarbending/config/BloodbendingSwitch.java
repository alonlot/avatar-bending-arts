package com.avatarbending.config;

import org.jetbrains.annotations.Nullable;

/**
 * The one place Plan C (Hama's scroll, the prison loot condition) reads the P-7 server switch
 * {@code bloodbending.enabled}. It defers to {@link WaterConfig#bloodbendingEnabled()} unless a
 * test has set the (single, WaterConfig-held) override. Tests use the override instead of {@code WaterConfig.BLOODBENDING_ENABLED.set}
 * because Forge's config file watcher can reload the on-disk value on another thread in the middle
 * of a test (seen once in {@code prisonChestNeverYieldsHamasScrollWhenDisabled}).
 */
public final class BloodbendingSwitch {
    private BloodbendingSwitch() {}

    public static boolean enabled() {
        return WaterConfig.bloodbendingEnabled();
    }

    /**
     * GameTests only: force the switch; {@code null} returns to the server config. Delegates to
     * {@link WaterConfig#overrideBloodbendingEnabled} (the single override), so every reader sees it.
     * Returns the previous override so the caller can restore it in {@code finally}.
     */
    public static @Nullable Boolean overrideForTests(@Nullable Boolean value) {
        return WaterConfig.overrideBloodbendingEnabled(value);
    }
}
