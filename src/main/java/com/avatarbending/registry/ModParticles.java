package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.vfx.FlameParticleOptions;
import com.avatarbending.vfx.VfxParticleOptions;
import com.avatarbending.vfx.VfxSprite;
import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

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

    /** One particle type per {@link VfxSprite} (VFX engine upgrade): smoke, embers, sparks, ... */
    public static final Map<VfxSprite, RegistryObject<ParticleType<VfxParticleOptions>>> SPRITES = registerSprites();

    private ModParticles() {}

    private static Map<VfxSprite, RegistryObject<ParticleType<VfxParticleOptions>>> registerSprites() {
        Map<VfxSprite, RegistryObject<ParticleType<VfxParticleOptions>>> map = new EnumMap<>(VfxSprite.class);
        for (VfxSprite sprite : VfxSprite.values()) {
            Codec<VfxParticleOptions> codec = VfxParticleOptions.codec(sprite);
            map.put(sprite, PARTICLES.register(sprite.path(),
                    () -> new ParticleType<>(false, VfxParticleOptions.deserializer(sprite)) {
                        @Override
                        public Codec<VfxParticleOptions> codec() {
                            return codec;
                        }
                    }));
        }
        return map;
    }

    public static ParticleType<VfxParticleOptions> type(VfxSprite sprite) {
        return SPRITES.get(sprite).get();
    }
}
