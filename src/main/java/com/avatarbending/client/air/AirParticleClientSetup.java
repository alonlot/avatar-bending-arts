package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.RampSpriteFactories;
import com.avatarbending.registry.AirParticles;
import com.avatarbending.vfx.air.AirParticleOptions;
import com.avatarbending.vfx.air.AirSprite;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only registration of the air particle providers and their ramp-sprite factories (so VfxSpec emitters can name them). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AirParticleClientSetup {
    private AirParticleClientSetup() {}

    @SubscribeEvent
    public static void registerProviders(RegisterParticleProvidersEvent event) {
        for (AirSprite sprite : AirSprite.values()) {
            event.registerSpriteSet(AirParticles.type(sprite), AirParticle.Provider::new);
        }
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        for (AirSprite sprite : AirSprite.values()) {
            RampSpriteFactories.register(sprite.id(),
                    (ramp, scale, lifetime) -> AirParticleOptions.of(sprite, ramp, scale, lifetime));
        }
    }
}
