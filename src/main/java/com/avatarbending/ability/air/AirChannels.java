package com.avatarbending.ability.air;

import com.avatarbending.core.BenderState;
import net.minecraft.server.level.ServerPlayer;

/**
 * Skeleton (Plan 4B Task 2); Plan 4B Task 6 replaces this file and MUST keep
 * {@link #releaseGuarded}, which the AIR cast gate ({@link AirCastGuard}) calls.
 */
public final class AirChannels {
    private AirChannels() {}

    public static void start(ServerPlayer p, BenderState s, String family, AirChannel c, int max, float drain) {
        throw new UnsupportedOperationException("AirChannels arrives in Plan 4B Task 6");
    }

    /**
     * True while {@code family}'s channel re-press release guard is active for {@code player}
     * (R4B-CHANNEL, drift E7): the release that follows a re-press which ENDED the channel must not
     * restart it. Task 6 fills this; no channel exists before it, so nothing is guarded.
     */
    public static boolean releaseGuarded(ServerPlayer player, String family) {
        return false;
    }
}
