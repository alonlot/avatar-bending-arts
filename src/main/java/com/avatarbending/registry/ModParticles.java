package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.FlameParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, AvatarBending.MODID);

    public static final RegistryObject<ParticleType<FlameParticleOptions>> FLAME_EMBER =
            PARTICLES.register("flame_ember", () -> new ParticleType<>(false, FlameParticleOptions.DESERIALIZER) {
                @Override
                public com.mojang.serialization.Codec<FlameParticleOptions> codec() {
                    return FlameParticleOptions.CODEC;
                }
            });

    private ModParticles() {}
}
