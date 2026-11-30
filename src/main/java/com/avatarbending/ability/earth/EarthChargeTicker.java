package com.avatarbending.ability.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.ChargeClock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Drives {@link EarthCharging}: each server tick, for a player whose charge start names an earth
 * ability that implements it, calls {@link EarthCharging#chargingTick} with the ticks held. The
 * charge start is the server's own (P12), so nothing here trusts the client; it is cleared by the
 * cast or a cancel, which ends the feedback.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthChargeTicker {
    private EarthChargeTicker() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player) || !player.isAlive()) return;
        tick(player);
    }

    /** One tick of feedback for {@code player}; public for GameTests. */
    public static void tick(ServerPlayer player) {
        BenderData.of(player).ifPresent(data -> {
            ChargeClock.Start start = data.state().chargeStart();
            if (start == null) return;
            int held = player.server.getTickCount() - start.tick();
            if (held <= 0 || held > EarthCharging.MAX_FEEDBACK_TICKS) return;
            Abilities.REGISTRY.get(start.abilityId()).ifPresent(a -> {
                if (!(a instanceof EarthCharging charging)) return;
                try {
                    charging.chargingTick(player, held);
                } catch (RuntimeException e) {
                    AvatarBending.LOGGER.error("Earth charge feedback failed for {}", start.abilityId(), e);
                }
            });
        });
    }
}
