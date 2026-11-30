package com.avatarbending.ability.air;

import net.minecraft.server.level.ServerPlayer;

/** Skeleton (Plan 4B Task 6); Plan 4B Task 26 replaces it with unassisted flight. */
public final class AirFlight {
    private AirFlight() {}

    /** One server tick of an airbender's flight; called by {@link AirChannels#tickPlayer}. */
    static void tick(ServerPlayer player) {}
}
