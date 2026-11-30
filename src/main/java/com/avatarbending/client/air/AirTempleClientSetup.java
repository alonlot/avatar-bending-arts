package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.AirBlockEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Plan 4C (air temples) client registrations. Its own class, separate from lane-air's
 * {@link AirClientSetup}, so the two lanes never edit the same file (ruling R-AW-CLIENTSETUP).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AirTempleClientSetup {
    private AirTempleClientSetup() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AirBlockEntities.GATE_PANEL.get(), SpinningBoardRenderer::new);
        event.registerBlockEntityRenderer(AirBlockEntities.AIRBALL_GOAL.get(), SpinningBoardRenderer::new);
        event.registerBlockEntityRenderer(AirBlockEntities.SAND_PAINTING.get(), SandPaintingRenderer::new);
        event.registerEntityRenderer(com.avatarbending.registry.AirEntities.AIRBALL.get(),
                ctx -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(ctx, 2.0f, false));
    }
}
