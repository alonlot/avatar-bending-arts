package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterWorldEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Plan C's client registrations, in their own subscriber so no other plan's client class is
 * edited (ruling C-19). Client-only; nothing server-side references this package.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterWorldClientSetup {

    private WaterWorldClientSetup() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WaterWorldEntities.SPIRIT_KOI.get(), SpiritKoiRenderer::new);
    }
}
