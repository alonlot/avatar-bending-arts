package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.ChargeEmberCue;
import com.avatarbending.primitive.ChargeTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Once per client tick (20 Hz, never per render frame), for every loaded player: hands a finished
 * windup off to the charge loop and plays the charge-loop ember cue ({@link ChargeEmberCue}) for
 * everyone who is mid-charge. Both read the charge state in {@link PlayerAnimDriver}, which is
 * what ends them (Plan 1C Task 6).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class PlayerAnimChainTicker {
    private PlayerAnimChainTicker() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            PlayerAnimDriver.clearCharging();
            return;
        }
        PlayerAnimDriver.tickChaining(level.players());
        for (AbstractClientPlayer player : level.players()) {
            ChargeTracker.State charge = PlayerAnimDriver.chargeOf(player);
            if (charge != null) ChargeEmberCue.emit(level, player, charge.abilityId(), charge.heldTicks());
            else ChargeEmberCue.emitAfterglow(level, player);
        }
        ChargeEmberCue.endTick();
    }

    /** Leaving a world drops every charge, so none can carry into the next one. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        PlayerAnimDriver.clearCharging();
    }

    /** Respawn / dimension change swaps the player entity: its charge cannot carry over. */
    @SubscribeEvent
    public static void onRespawnOrDimensionChange(ClientPlayerNetworkEvent.Clone event) {
        PlayerAnimDriver.clearCharging();
    }
}
