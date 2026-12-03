package com.avatarbending.client.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.anim.NpcAnimDriver;
import com.avatarbending.registry.NpcEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client registration for the NPC / Avatar lane (kept out of the shared ClientSetup). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NpcClientSetup {
    private NpcClientSetup() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        for (var type : NpcEntities.TYPES.values()) event.registerEntityRenderer(type.get(), NpcBenderRenderer::new);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DaiLiHatLayer.LAYER, DaiLiHatLayer::definition);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) NpcAnimDriver.tick();
        });
    }
}
