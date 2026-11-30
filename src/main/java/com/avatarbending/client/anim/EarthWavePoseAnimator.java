package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.EarthWave;
import com.avatarbending.ability.earth.EarthWaveEarthElevator;
import com.avatarbending.entity.earth.EarthWaveConstruct;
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
 * Earth Wave's sustained poses on the bending layer (the {@link GlidePoseAnimator} pattern): while a
 * player rides an earth wave (their synced vehicle, so every client sees it on every rider) loop the
 * surfer's stance ({@link EarthWave#RIDE_CLIP}); on the earth elevator loop the rooted palms-up
 * stance ({@link EarthWaveEarthElevator#RIDE_CLIP}). A cast's own clip (the release that rises onto
 * the wave) wins while it plays; the pose takes over once it has finished, and fades back to
 * vanilla when the ride ends.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class EarthWavePoseAnimator {
    private static final ResourceLocation RIDE = new ResourceLocation(EarthWave.RIDE_CLIP);
    private static final ResourceLocation ELEVATOR = new ResourceLocation(EarthWaveEarthElevator.RIDE_CLIP);

    private EarthWavePoseAnimator() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        KeyframeAnimation ride = PlayerAnimationRegistry.getAnimation(RIDE);
        KeyframeAnimation lift = PlayerAnimationRegistry.getAnimation(ELEVATOR);
        if (ride == null || lift == null) return;
        for (AbstractClientPlayer player : level.players()) {
            KeyframeAnimation wanted = null;
            ResourceLocation wantedId = null;
            if (player.getVehicle() instanceof EarthWaveConstruct wave) {
                boolean elevator = wave.mode() == EarthWaveConstruct.Mode.ELEVATOR;
                wanted = elevator ? lift : ride;
                wantedId = elevator ? ELEVATOR : RIDE;
            }
            KeyframeAnimationPlayer current = PlayerAnimDriver.currentClip(player);
            boolean busy = current != null && current.isActive();
            boolean showingPose = busy && (current.getData() == ride || current.getData() == lift);
            if (wanted != null) {
                if ((!busy || (showingPose && current.getData() != wanted)) && PlayerAnimDriver.chargeOf(player) == null) {
                    PlayerAnimDriver.play(player, wantedId, false);
                }
            } else if (showingPose) {
                PlayerAnimDriver.recoverToNeutral(player);
            }
        }
    }
}
