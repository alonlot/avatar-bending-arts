package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.avatar.EnergyPoseClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;

/**
 * Keeps the energybending stance on while the server says it is on: a cast's clips (or the recovery fade
 * after one) take over the same animation layer, so the pose is played again once nothing else holds it.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class EnergyPoseKeeper {
    private EnergyPoseKeeper() {}

    /** The stance is played again when its clip is not the one playing ({@code clipTick < 0}) and no charge is running. */
    public static boolean shouldReplay(int poseClipTick, boolean charging) {
        return poseClipTick < 0 && !charging;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (EnergyPoseClient.active().isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) { EnergyPoseClient.clear(); return; }
        Iterator<Integer> it = EnergyPoseClient.active().iterator();
        while (it.hasNext()) {
            if (!(level.getEntity(it.next()) instanceof AbstractClientPlayer player)) { it.remove(); continue; }
            if (shouldReplay(PlayerAnimDriver.clipTick(player, EnergyPoseClient.CLIP), PlayerAnimDriver.chargeOf(player) != null)) {
                PlayerAnimDriver.play(player, EnergyPoseClient.CLIP, false);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        EnergyPoseClient.clear();
    }
}
