package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.RampSpriteFactories;
import com.avatarbending.registry.WaterParticles;
import com.avatarbending.vfx.water.WaterDropOptions;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only registration of the water_drop provider and its ramp-sprite factory. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterParticleClientSetup {
    private WaterParticleClientSetup() {}

    @SubscribeEvent
    public static void registerProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WaterParticles.WATER_DROP.get(), WaterDropParticle.Provider::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        // WaterDropOptions carries the ramp as a wire id (never an ordinal).
        RampSpriteFactories.register(WaterParticles.WATER_DROP.getId(),
                (ramp, scale, lifetime) -> WaterDropOptions.of(ramp, scale, lifetime));
    }
}
