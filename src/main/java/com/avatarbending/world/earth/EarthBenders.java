package com.avatarbending.world.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.MetalbendingEligibility;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/** Capability lookups Plan 3D needs on the Minecraft side. */
public final class EarthBenders {
    private EarthBenders() {}

    public static Optional<BenderState> state(Player player) {
        return BenderData.of(player).resolve().map(BenderData::state);
    }

    public static boolean isEarthbender(Player player) {
        return state(player).map(s -> s.getElement() == Element.EARTH).orElse(false);
    }

    public static boolean knows(Player player, String abilityId) {
        return state(player).map(s -> s.hasLearned(abilityId)).orElse(false);
    }

    public static boolean latentMetalbender(Player player) {
        return state(player).map(s -> MetalbendingEligibility.latent(s.getElement(), s.getTier(),
                s.hasLearned(MetalbendingEligibility.METALBENDING_ID))).orElse(false);
    }
}
