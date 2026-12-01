package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.SpiritProjectionConstruct;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Spiritual projection's view (ruling R4B-PROJECTION). Client only. While the local player's spirit
 * exists, the camera rides it; the body stays where it is, because LocalPlayer ignores movement input
 * whenever it is not the camera entity (mouse look still turns it, which steers the spirit on the
 * server). When the spirit is gone the camera returns. Never takes over a camera some other code set
 * (spectating another entity): it only swaps between the player and its own spirit.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class SpiritCameraHandler {
    private SpiritCameraHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        Entity camera = mc.getCameraEntity();
        SpiritProjectionConstruct mine = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof SpiritProjectionConstruct s && s.isAlive() && s.isProjectionOf(mc.player.getUUID())) {
                mine = s;
                break;
            }
        }
        if (mine != null && camera == mc.player) mc.setCameraEntity(mine);
        else if (mine == null && camera instanceof SpiritProjectionConstruct) mc.setCameraEntity(mc.player);
    }
}
