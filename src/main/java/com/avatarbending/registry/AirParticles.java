package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.vfx.air.AirParticleOptions;
import com.avatarbending.vfx.air.AirSprite;
import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

/** Air's particle types, one per {@link AirSprite} (its own register, hooked by one line in the air block of AvatarBending). */
public final class AirParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, AvatarBending.MODID);

    public static final Map<AirSprite, RegistryObject<ParticleType<AirParticleOptions>>> TYPES = registerAll();

    private AirParticles() {}

    private static Map<AirSprite, RegistryObject<ParticleType<AirParticleOptions>>> registerAll() {
        Map<AirSprite, RegistryObject<ParticleType<AirParticleOptions>>> map = new EnumMap<>(AirSprite.class);
        for (AirSprite sprite : AirSprite.values()) {
            Codec<AirParticleOptions> codec = AirParticleOptions.codec(sprite);
            map.put(sprite, PARTICLES.register(sprite.path(),
                    () -> new ParticleType<>(false, AirParticleOptions.deserializer(sprite)) {
                        @Override
                        public Codec<AirParticleOptions> codec() { return codec; }
                    }));
        }
        return map;
    }

    public static ParticleType<AirParticleOptions> type(AirSprite sprite) { return TYPES.get(sprite).get(); }
}
