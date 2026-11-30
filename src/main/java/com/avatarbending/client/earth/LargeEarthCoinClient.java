package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client registration for the large earth coin (plan Task 7) and the lesson coin (Task 10). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LargeEarthCoinClient {
    private LargeEarthCoinClient() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EarthEntities.LARGE_EARTH_COIN.get(), LargeEarthCoinRenderer::new);
        // Plan 3D Task 10: a lesson coin draws as the Earth Kingdom coin item
        event.registerEntityRenderer(EarthEntities.LESSON_COIN.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LargeEarthCoinRenderer.LAYER, LargeEarthCoinRenderer::createLayer);
    }
}
