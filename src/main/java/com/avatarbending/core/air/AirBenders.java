package com.avatarbending.core.air;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/** "Is this player an airbender?" in one place. Works on both sides (the owner's BenderData is synced). */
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
