package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.client.KeyBinds;
import com.avatarbending.client.anim.ChargePrediction;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.StaleOutcomeGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Client end of {@link SPlayAnimationPacket}. Isolated from the packet record and reached only
 * through {@code DistExecutor}/{@code Dist.CLIENT}, so a dedicated server never loads client or
 * {@code dev.kosmx.playerAnim} types (same pattern as {@code ClientSyncHandler} and
 * {@code SPlayVfxPacket}/{@code ClientVfxHandler}).
 */
public final class ClientAnimationHandler {
    private ClientAnimationHandler() {}

    public static void apply(int entityId, String abilityId, AnimationPhase phase) {
        Minecraft mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        // Null means this client isn't tracking the entity (out of range, or it despawned the
        // same tick): that IS "a client that can't see the player"; nothing to animate.
        if (!(level.getEntity(entityId) instanceof AbstractClientPlayer player)) return;

        boolean self = player == mc.player;
        AvatarBending.LOGGER.debug("SPlayAnimationPacket: entity {} {} {} (self={})",
                entityId, abilityId, phase, self);

        if (phase == AnimationPhase.WINDUP && self && ChargePrediction.isOwnEcho(abilityId)) {
            AvatarBending.LOGGER.debug("Ignored own WINDUP echo for {} (already predicted)", abilityId);
            return;
        }
        // A late outcome of the PREVIOUS cast must not stop a charge the local player has just
        // predicted again (final-review M1); the new windup's echo would then be swallowed too.
        if ((phase == AnimationPhase.RECOVER || phase == AnimationPhase.RELEASE
                || phase == AnimationPhase.CHARGED_RELEASE)
                && StaleOutcomeGuard.ignoreOutcome(self, KeyBinds.isLocalHoldCharging())) {
            AvatarBending.LOGGER.debug("Ignored stale {} for {} (local hold is charging again)",
                    phase, abilityId);
            return;
        }
        switch (phase) {
            case RECOVER -> {
                PlayerAnimDriver.stopCharging(player);
                PlayerAnimDriver.recoverToNeutral(player);
            }
            case WINDUP -> {
                // The hand-off to the loop and the charge-loop ember cue ride on this charge
                // state (PlayerAnimChainTicker); it ends on RELEASE / RECOVER / a cancel / unload.
                PlayerAnimDriver.beginCharging(player, abilityId);
                play(player, abilityId, phase);
            }
            case RELEASE, CHARGED_RELEASE -> {
                // A RELEASE reaching this handler is only ever the server's no-VFX fallback: a
                // cast that emitted a VfxSpec broadcasts no phase at all (CastAnimationRules), and
                // its release clip is started by CastAnimations off SPlayVfxPacket instead
                // (rulings P13/P14), which also ends the charge state. The two paths are mutually
                // exclusive by construction, so the clip can never start twice. CHARGED_RELEASE is
                // the same fallback for a charged cast of an ability with its own charged clip
                // (the server chose it from its authoritative charge; AnimationBinding.releasePhase).
                PlayerAnimDriver.stopCharging(player);
                play(player, abilityId, phase);
            }
            default -> play(player, abilityId, phase);
        }
    }

    private static void play(AbstractClientPlayer player, String abilityId, AnimationPhase phase) {
        Abilities.ANIMATIONS.clipFor(abilityId, phase).ifPresent(clip ->
                PlayerAnimDriver.play(player, new ResourceLocation(clip), true));
    }
}
