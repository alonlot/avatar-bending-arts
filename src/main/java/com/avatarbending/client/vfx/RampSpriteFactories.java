package com.avatarbending.client.vfx;

import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lets the generic VFX interpreter spawn mod sprites other than flame_ember that take a ramp
 * (1B Amendment C: the emitter's colour must be honoured). An element registers its sprite id
 * and how to build the particle options from (ramp, scale, lifetime); the interpreter asks here
 * before falling back to vanilla SimpleParticleTypes. Client-only.
 */
public final class RampSpriteFactories {
    @FunctionalInterface
    public interface Factory {
        ParticleOptions create(VfxRamp ramp, float scale, int lifetimeTicks);
    }

    private static final Map<ResourceLocation, Factory> FACTORIES = new ConcurrentHashMap<>();

    private RampSpriteFactories() {}

    public static void register(ResourceLocation sprite, Factory factory) { FACTORIES.put(sprite, factory); }

    @Nullable
    public static ParticleOptions create(ResourceLocation sprite, VfxRamp ramp, float scale, int lifetimeTicks) {
        Factory f = FACTORIES.get(sprite);
        return f == null ? null : f.create(ramp, scale, lifetimeTicks);
    }
}
