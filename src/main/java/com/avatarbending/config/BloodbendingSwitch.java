package com.avatarbending.config;

import org.jetbrains.annotations.Nullable;

/**
 * The one place Plan C (Hama's scroll, the prison loot condition) reads the P-7 server switch
 * {@code bloodbending.enabled}. It defers to {@link WaterConfig#bloodbendingEnabled()} unless a
 * GameTest has set an override. Tests use the override instead of {@code WaterConfig.BLOODBENDING_ENABLED.set}
 * because Forge's config file watcher can reload the on-disk value on another thread in the middle
 * of a test (seen once in {@code prisonChestNeverYieldsHamasScrollWhenDisabled}).
 */
public final class BloodbendingSwitch {
    private static volatile @Nullable Boolean testOverride;

    private BloodbendingSwitch() {}

    public static boolean enabled() {
        Boolean o = testOverride;
        return o != null ? o : WaterConfig.bloodbendingEnabled();
    }

    /** GameTests only: force the switch; {@code null} returns to the server config. */
    public static void overrideForTests(@Nullable Boolean value) {
        testOverride = value;
    }
}
