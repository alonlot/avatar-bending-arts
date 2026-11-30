package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.EarthEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Renderers of the entities lane-earth-gear (Plan 3D) registers in {@code EarthEntities}. Kept
 * separate from the ability lane's construct renderers (LANE_RULES shared files).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EarthGearEntityRenderers {
    private EarthGearEntityRenderers() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EarthEntities.BADGERMOLE.get(), BadgermoleRenderer::new);
    }
}
