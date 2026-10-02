package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.vfx.water.WaterDropOptions;
import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Water's particle types (merge safety: its own register, hooked by one line in WaterRegistries). */
public final class WaterParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, AvatarBending.MODID);

    public static final RegistryObject<ParticleType<WaterDropOptions>> WATER_DROP =
            PARTICLES.register("water_drop", () -> new ParticleType<>(false, WaterDropOptions.DESERIALIZER) {
                @Override
                public Codec<WaterDropOptions> codec() { return WaterDropOptions.CODEC; }
            });

    private WaterParticles() {}
}
