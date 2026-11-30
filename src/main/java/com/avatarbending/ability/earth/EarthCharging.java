package com.avatarbending.ability.earth;

import net.minecraft.server.level.ServerPlayer;

/**
 * Optional for an earth ability that charges: world feedback WHILE the bend key is held (lane
 * lesson from the first Earth Fists recording: "nothing is visible during the charge"). The
 * server calls {@link #chargingTick} once per tick, on the server thread, for as long as the
 * player's server-stamped charge start names this ability (the family root: a hold always begins
 * on the root id). The release itself still happens in {@code execute}.
 */
public interface EarthCharging {
    /** Ticks after which the callback stops (well past a full charge); a held key does nothing more. */
    int MAX_FEEDBACK_TICKS = 200;

    /**
     * @param ticksHeld server ticks since the charge began, from 1
     */
    void chargingTick(ServerPlayer player, int ticksHeld);
}
