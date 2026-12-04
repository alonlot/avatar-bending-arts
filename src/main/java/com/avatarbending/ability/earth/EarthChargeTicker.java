package com.avatarbending.ability.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.server.AbilityCaster;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The ONE server ticker behind {@link EarthAbility#chargingTick}: every server tick, for a player
 * who can act and whose server-stamped charge start ({@code BenderState.chargeStart()}, set by
 * {@code CBeginChargePacket}, cleared by the release or a cancel) names the EQUIPPED earth ability,
 * it calls that ability's hook with the ticks held so far. Nothing else drives earth charge
 * feedback.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthChargeTicker {
    private EarthChargeTicker() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player instanceof ServerPlayer player) tick(player);
    }

    /** One tick for one player (the tick handler; GameTests drive detached players with it). */
    public static void tick(ServerPlayer player) {
        if (player.isRemoved() || !AbilityCaster.canAct(player, com.avatarbending.core.Element.EARTH)) return;
        BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
        if (state == null) return;
        ChargeClock.Start start = state.chargeStart();
        if (start == null || !start.abilityId().equals(state.getEquipped())) return;
        if (!(Abilities.REGISTRY.get(start.abilityId()).orElse(null) instanceof EarthAbility ability)) return;
        int held = player.server.getTickCount() - start.tick();
        if (held <= 0) return;
        ability.chargingTick(player, held);
    }
}
