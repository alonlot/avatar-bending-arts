package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.AirBlockEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Air temple client registrations (merge-safe: its own class, not ClientSetup). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AirClientSetup {
    private AirClientSetup() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AirBlockEntities.GATE_PANEL.get(), SpinningBoardRenderer::new);
    }
}
