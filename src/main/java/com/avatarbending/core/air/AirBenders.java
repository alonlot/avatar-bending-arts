package com.avatarbending.core.air;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * "Is this player an airbender?" in one place.
 *
 * <p>Client-side limits: BenderData and AirData are synced only to their owner. On a client these
 * answers are therefore right for the local player only. For any other player they read that
 * player's unsynced default capability (element NONE, so {@link #isAirBender} is false and
 * {@link #air} holds defaults), and must not be used. Rendering of other players reads
 * {@code client.air.AirAppearanceCache} instead, which the server fills on StartTracking. The
 * local player's answer can also lag the server by one sync packet.
 */
public final class AirBenders {
    private AirBenders() {}

    public static Optional<BenderState> airBenderState(Player player) {
        return BenderData.of(player).resolve()
                .map(BenderData::state)
                .filter(s -> s.getElement() == Element.AIR);
    }

    public static boolean isAirBender(Player player) {
        return airBenderState(player).isPresent();
    }

    public static AirState air(Player player) {
        return AirData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("AirData missing on " + player))
                .state();
    }
}
