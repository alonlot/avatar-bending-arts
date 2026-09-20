package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.client.anim.ChargePrediction;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.primitive.AnimationPhase;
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
        if (phase == AnimationPhase.RECOVER) {
            PlayerAnimDriver.recoverToNeutral(player);
            return;
        }
        // A RELEASE reaching this handler is only ever the server's no-VFX fallback: a cast that
        // emitted a VfxSpec broadcasts no phase at all (CastAnimationRules), and its release clip
        // is started by CastAnimations off SPlayVfxPacket instead (rulings P13/P14). The two
        // paths are mutually exclusive by construction, so the clip can never start twice.
        Abilities.ANIMATIONS.clipFor(abilityId, phase).ifPresent(clip ->
                PlayerAnimDriver.play(player, new ResourceLocation(clip), true));
    }
}
