package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fire spec passive "Breath of Fire" - Zuko surviving the North Pole, the Boiling Rock's
 * coolers. Body warming that negates the cold/wet chi penalty (FireChiSampler reads isActive())
 * and resists freezing outright by clearing vanilla's freeze-tick counter every tick. Any
 * awakened firebender has this - it is not a separately learned ability.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class BreathOfFireHandler {
    private BreathOfFireHandler() {}

    public static boolean isActive(ServerPlayer player) {
        return BenderData.of(player)
                .map(data -> data.state().getElement() == Element.FIRE)
                .orElse(false);
    }

    @SubscribeEvent
    public static void resistFreezing(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.getTicksFrozen() > 0 && isActive(player)) {
            player.setTicksFrozen(0);
        }
    }
}
