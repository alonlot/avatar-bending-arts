package com.avatarbending.world.earth;

import net.minecraft.server.level.ServerPlayer;

/**
 * Dai Li surveyors' chains inhibit a bound bender's bending (earth spec 6). Plan 3B's cast hook
 * calls {@link #inhibited(ServerPlayer)} and refuses the cast while it is true. The binding is a
 * game-time deadline in the player's Forge persistent data.
 *
 * <p>Created by Plan 3B Task 1 (ruling P-29) with Plan 3D Task 5's exact code; Plan 3D adds the
 * thrown chains entity and item that call {@link #bind(ServerPlayer)}.
 */
public final class SurveyorsChains {
    public static final String UNTIL_KEY = "avatarbending_surveyors_chains_until";
    public static final int INHIBIT_TICKS = 100;

    private SurveyorsChains() {}

    public static void bind(ServerPlayer player) {
        player.getPersistentData().putLong(UNTIL_KEY, player.level().getGameTime() + INHIBIT_TICKS);
    }

    public static boolean inhibited(ServerPlayer player) {
        return remainingTicks(player) > 0;
    }

    public static long remainingTicks(ServerPlayer player) {
        return Math.max(0L, player.getPersistentData().getLong(UNTIL_KEY) - player.level().getGameTime());
    }
}
