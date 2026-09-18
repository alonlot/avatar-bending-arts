package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterSampling;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.vfx.FlameParticleOptions;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;

/**
 * The ONE generic interpreter of {@link VfxSpec} (Plan 1D task F3, ruling R-VFX). Reached only
 * through {@code SPlayVfxPacket.handle}'s {@code Dist.CLIENT} gate, so a dedicated server never
 * loads it. It knows nothing about any ability - no ability class is imported here (amendment B):
 * every look arrives as data.
 *
 * <ul>
 *   <li><b>Emitter:</b> the viewer's count is {@code VfxConfig.get().scaleParticles(baseCount)}
 *       (quality is per viewer, read per call; scaling lives in {@code primitive/VfxQuality}),
 *       distributed over the shape by {@link EmitterSampling}. The sprite id resolves to
 *       {@code avatarbending:flame_ember} (carrying ramp, scale, lifetime, turbulence and
 *       emissive via {@link FlameParticleOptions}) or to a registered vanilla
 *       {@link SimpleParticleType} (which keeps its own look; only count, shape and speed apply).
 *       Any other id - unknown, or a type that needs extra options - is skipped with one
 *       error-level log line per id, never a crash.</li>
 *   <li><b>Ribbon:</b> spawned from its own control points via {@link RibbonRenderer}.</li>
 *   <li><b>Heat source:</b> handed to {@link AvatarPostChain#markHeatSource}.</li>
 * </ul>
 * Particles are spawned with {@code ClientLevel.addParticle}, so the player's own particle
 * setting (All/Decreased/Minimal) and vanilla's 32-block spawn cull still apply on top.
 */
public final class ClientVfxHandler {

    /** Sprite ids already reported as unusable, so a bad id logs once, not once per cast. */
    private static final Set<ResourceLocation> REPORTED_BAD_SPRITES = new HashSet<>();

    private ClientVfxHandler() {}

    /**
     * @param casterId  the caster's entity id (R-1 review finding) - resolvable via
     *                  {@code Minecraft.getInstance().level.getEntity(casterId)} - so a consumer
     *                  (Plan 1C's remote animation-clip trigger, F4's entity-anchored trails) can
     *                  address the real entity. Not yet consumed by rendering below.
     * @param abilityId which ability produced this effect; same reasoning as {@code casterId}.
     */
    public static void play(int casterId, ResourceLocation abilityId, VfxSpec spec) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        VfxQuality quality = VfxConfig.get();
        for (VfxSpec.Emitter emitter : spec.emitters()) {
            emit(level, emitter, quality);
        }
        for (VfxSpec.Ribbon ribbon : spec.ribbons()) {
            RibbonRenderer.spawn(ribbon);
        }
        // AvatarPostChain itself decides (via VfxConfig.postChainShouldRun()) whether a heat
        // source does anything at the current quality tier / shaderpack state.
        for (VfxSpec.HeatSource heat : spec.heatSources()) {
            AvatarPostChain.markHeatSource(heat.position(), heat.intensity());
        }
    }

    private static void emit(ClientLevel level, VfxSpec.Emitter e, VfxQuality quality) {
        ParticleOptions options = optionsFor(e);
        if (options == null) return;

        int count = quality.scaleParticles(e.baseCount());
        RandomSource random = level.random;
        double[] origin = toArray(e.origin());
        double[] axis = toArray(e.axis());
        double halfAngle = Math.toRadians(e.halfAngleDegrees());

        for (int i = 0; i < count; i++) {
            EmitterSampling.Sample s = EmitterSampling.sample(e.shape(), i, count, origin, axis,
                    e.radius(), halfAngle, e.speed(), random::nextDouble);
            level.addParticle(options, s.pos()[0], s.pos()[1], s.pos()[2],
                    s.vel()[0], s.vel()[1], s.vel()[2]);
        }
    }

    /** @return the particle options to spawn for this emitter's sprite, or null to skip it. */
    private static ParticleOptions optionsFor(VfxSpec.Emitter e) {
        if (VfxSpec.FLAME_EMBER.equals(e.sprite())) {
            return new FlameParticleOptions(e.ramp(), e.scale(), e.lifetimeTicks(), e.turbulence(),
                    e.emissive());
        }
        ParticleType<?> type = ForgeRegistries.PARTICLE_TYPES.getValue(e.sprite());
        if (type instanceof SimpleParticleType simple) return simple;
        if (REPORTED_BAD_SPRITES.add(e.sprite())) {
            AvatarBending.LOGGER.error("VfxSpec emitter sprite {} is not {} or a registered vanilla "
                            + "SimpleParticleType ({}); its emitters will be skipped. This is a bug in "
                            + "the ability that built the spec.",
                    e.sprite(), VfxSpec.FLAME_EMBER, type == null ? "unregistered" : type.getClass().getName());
        }
        return null;
    }

    private static double[] toArray(Vec3 v) {
        return new double[] {v.x, v.y, v.z};
    }
}
