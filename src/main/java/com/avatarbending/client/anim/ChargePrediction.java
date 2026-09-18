package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.WindupEchoFilter;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The local player's windup prediction (master spec 5.1, ruling P13). Client-only; call on the
 * client thread.
 *
 * <p>On BEND key-down {@code KeyBinds} calls {@link #predictWindup}: the windup clip starts on
 * this screen immediately, with zero latency. The server's WINDUP broadcast also reaches this
 * client (TRACKING_ENTITY_AND_SELF); {@code ClientAnimationHandler} asks {@link #isOwnEcho} and
 * does not restart a clip this client already predicted, which would otherwise stutter one round
 * trip in.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ChargePrediction {
    private static final WindupEchoFilter ECHOES = new WindupEchoFilter();
    /** Our own 20 Hz client tick counter (never per render frame). */
    private static int clientTicks;

    private ChargePrediction() {}

    /** Plays {@code abilityId}'s windup on the local player now and remembers the prediction. */
    public static void predictWindup(AbstractClientPlayer self, String abilityId) {
        ECHOES.predicted(abilityId, clientTicks);
        Abilities.ANIMATIONS.clipFor(abilityId, AnimationPhase.WINDUP).ifPresent(clip -> {
            AvatarBending.LOGGER.debug("Predicted windup {} locally", clip);
            PlayerAnimDriver.play(self, new ResourceLocation(clip), true);
        });
    }

    /** True (consuming the prediction) if this WINDUP for the local player is our own echo. */
    public static boolean isOwnEcho(String abilityId) {
        return ECHOES.consumeEcho(abilityId, clientTicks);
    }

    /**
     * A hold ended without a release (a screen opened mid-hold): fade the local player back to
     * neutral. No cast is sent. The server-side cancel (clearing the charge start and releasing
     * bystanders from the windup) is Task 6's CCancelChargePacket, sent from this same call site.
     */
    public static void abandon(AbstractClientPlayer self, String abilityId) {
        AvatarBending.LOGGER.debug("Charge of {} abandoned locally (screen opened)", abilityId);
        PlayerAnimDriver.recoverToNeutral(self);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) clientTicks++;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ECHOES.reset();
    }
}
