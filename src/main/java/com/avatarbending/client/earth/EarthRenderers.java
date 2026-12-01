package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.EarthEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only renderer registration for the earth entity types (each later task appends one
 * line). Separate from {@code client.ConstructRenderers}, which belongs to the VFX lane.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EarthRenderers {
    private EarthRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EarthEntities.EARTH_BLOCK.get(), EarthBlockConstructRenderer::new);
        event.registerEntityRenderer(EarthEntities.DUST_CLOUD.get(), DustCloudRenderer::new);
        event.registerEntityRenderer(EarthEntities.DUST_STEP.get(), DustStepRenderer::new);
        event.registerEntityRenderer(EarthEntities.EARTH_WAVE.get(), EarthWaveRenderer::new);
        event.registerEntityRenderer(EarthEntities.ROCK_BINDING.get(), RockBindingRenderer::new);
    }
}
