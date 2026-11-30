package com.avatarbending.client.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.FireEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Renderers for the fire world entities owned by lane-fire (kept out of {@code ConstructRenderers}, which
 * the vfx-engine lane owns until it is merged): Ran and Shaw.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FireRiteRenderers {
    private FireRiteRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FireEntities.SUN_DRAGON.get(), SunDragonRenderer::new);
    }
}
