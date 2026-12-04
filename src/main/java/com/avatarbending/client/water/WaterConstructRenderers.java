package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Renderers for every water construct (one line per construct type; Tasks 8-16 append). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterConstructRenderers {
    private WaterConstructRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WaterEntities.WATER_MASS.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.WATER_PROJECTILE.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.WATER_WARD.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.WATER_SPOUT.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.SUSPENDED_RAIN.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.ICE_WHIP.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.VAPOR_CLOUD.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.ICE_GAUNTLET.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.WATER_CLOAK.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.CREEPING_ICE.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.ICE_SHELL.get(), IceShellRenderer::new);
        event.registerEntityRenderer(WaterEntities.ICE_SHARDS.get(), IceShardsRenderer::new);
        event.registerEntityRenderer(WaterEntities.ICE_SLED.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.HEALING.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.VINE_BIND.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.WATER_SNARE.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.SPIRIT_TENDRIL.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.HUU_VINE.get(), HuuVineRenderer::new);
        event.registerEntityRenderer(WaterEntities.BLOOD_HOLD.get(), WaterConstructRenderer::new);
    }
}
