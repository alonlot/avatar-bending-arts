package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.air.AirAppearanceCache;
import com.avatarbending.core.air.GliderController;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The glider hanging pose (Air spec line 131) on the bending layer: while a player glides (the
 * synced appearance flag, so every client sees it on every glider), loop {@link #GLIDE_CLIP} -
 * body pitched forward, arms straight up gripping the lift wings' leading spars, legs trailing
 * toward the stabilisers. A cast's own clip wins while it plays; the glide pose comes back once it
 * has finished. When the glide ends the pose fades back to vanilla.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GlidePoseAnimator {
    public static final ResourceLocation GLIDE_CLIP = new ResourceLocation(AvatarBending.MODID, "air_glider_glide");

    private GlidePoseAnimator() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        KeyframeAnimation glide = PlayerAnimationRegistry.getAnimation(GLIDE_CLIP);
        if (glide == null) return;
        for (AbstractClientPlayer player : level.players()) {
            boolean gliding = AirAppearanceCache.get(player.getId()).gliding()
                    && GliderController.heldOpenGlider(player).isPresent()
                    && !player.onGround();
            KeyframeAnimationPlayer current = PlayerAnimDriver.currentClip(player);
            boolean busy = current != null && current.isActive();
            boolean showingGlide = busy && current.getData() == glide;
            if (gliding && !busy && PlayerAnimDriver.chargeOf(player) == null) {
                PlayerAnimDriver.play(player, GLIDE_CLIP, false);
            } else if (!gliding && showingGlide) {
                PlayerAnimDriver.recoverToNeutral(player);
            }
        }
    }
}
