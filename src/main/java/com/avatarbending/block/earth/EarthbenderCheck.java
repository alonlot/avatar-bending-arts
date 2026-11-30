package com.avatarbending.block.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.world.entity.player.Player;

/** Earth pulses only do anything for an earthbender; the receivers check it themselves too. */
final class EarthbenderCheck {
    private EarthbenderCheck() {}

    static boolean isEarthbender(Player player) {
        return BenderData.of(player).resolve()
                .map(data -> data.state().getElement() == Element.EARTH)
                .orElse(false);
    }
}
