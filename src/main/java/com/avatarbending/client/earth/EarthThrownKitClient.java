package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client registration for Plan 3D Task 5's thrown and defensive kit: the spinning in-flight
 * renderers of the war fan and the surveyors' chains, and the {@code blocking} item property that
 * swaps the wrist shield's retracted bracer model for the extended shield while it is raised
 * (vanilla registers that property for the vanilla shield only).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EarthThrownKitClient {
    private EarthThrownKitClient() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EarthEntities.METAL_WAR_FAN.get(),
                ThrownKitRenderer.of(ThrownKitRenderer.Spin.FLAT, 0.75f, 47f));
        event.registerEntityRenderer(EarthEntities.SURVEYORS_CHAINS.get(),
                ThrownKitRenderer.of(ThrownKitRenderer.Spin.TUMBLE, 1.0f, 31f));
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(EarthItems.WRIST_SHIELD.get(), new ResourceLocation("blocking"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1f : 0f));
    }
}
