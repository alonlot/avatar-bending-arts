package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.GliderController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The gliding player's own client predicts its flight (see GliderController's class comment).
 * A player's position is client-authoritative in Minecraft, so this is what makes the glide
 * smooth: each client tick, right after vanilla's travel moved the player, the same
 * {@link GliderController#flightStep} the server uses sets the velocity for the next tick, with
 * vanilla gravity and air drag switched off. The server stays authoritative over whether the
 * player glides (the synced AirState flag), chi, landing and fall damage; when it ends the glide
 * the flag sync stops this prediction.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class GliderClientPrediction {
    /** Client main thread only. */
    private static boolean predicting;

    private GliderClientPrediction() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !event.side.isClient()) return;
        if (!(event.player instanceof LocalPlayer player) || player != Minecraft.getInstance().player) return;
        boolean gliding = AirData.of(player).resolve().map(d -> d.state().isGliding()).orElse(false)
                && GliderController.heldOpenGlider(player).isPresent()
                && !player.onGround() && !player.isInWater() && !player.isPassenger()
                && !player.isFallFlying() && !player.getAbilities().flying;
        if (gliding) {
            GliderController.applyFlightPhysics(player, true);
            player.setDeltaMovement(GliderController.flightStep(player, GliderController.sampleUpdraft(player)));
            predicting = true;
        } else if (predicting) {
            GliderController.forceVanillaPhysics(player);
            predicting = false;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        predicting = false;
    }
}
