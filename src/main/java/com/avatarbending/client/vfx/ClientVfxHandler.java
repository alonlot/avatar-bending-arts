package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.client.anim.CastAnimations;
import com.avatarbending.primitive.CastAnimationRules;
import com.avatarbending.primitive.EmitterSampling;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.vfx.FlameParticleOptions;
import com.avatarbending.vfx.VfxParticleOptions;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;
import java.util.function.DoubleSupplier;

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
    private static final Set<ResourceLocation> ANCHOR_TRAIL_IN_PLAY = new HashSet<>();

    // Sampling scratch, reused for every particle (client thread only; F4 allocation fix).
    private static final double[] ORIGIN = new double[3];
    private static final double[] AXIS = new double[3];
    private static final double[] POS = new double[3];
    private static final double[] VEL = new double[3];

    private ClientVfxHandler() {}

    /**
     * @param casterId  the caster's entity id (R-1 review finding) - resolvable via
     *                  {@code Minecraft.getInstance().level.getEntity(casterId)} - so a consumer
     *                  can address the real entity instead of a frozen world-space snapshot.
     *                  Consumed by Plan 1C Task 5B's {@link CastAnimations} hook, which starts the
     *                  caster's release clip and delays this effect to the strike beat. For an
     *                  entity-emitted effect this is the emitting entity (a construct), not a player.
     *                  Entity-anchored effects are sustained ones: see {@link ClientSustainedVfx}.
     * @param abilityId which ability produced this effect; same reasoning as {@code casterId}.
     */
    public static void play(int casterId, ResourceLocation abilityId, VfxSpec spec) {
        play(casterId, abilityId, spec, true);
    }

    /**
     * @param castStart true when the spec comes from the casting player's own emitter and so marks
     *                  the START of a cast (the only kind {@link CastAnimations#onCast} may react
     *                  to); false for an effect a construct emits later in flight (impact, fizzle,
     *                  travel). Ruling R29, see {@link CastAnimationRules#routeVfx}: without this a
     *                  late impact spec carrying the ability's id would restart the release clip,
     *                  stop the next charge and be held back by the strike delay.
     */
    public static void play(int casterId, ResourceLocation abilityId, VfxSpec spec, boolean castStart) {
        switch (CastAnimationRules.routeVfx(castStart)) {
            case CAST_START -> CastAnimations.onCast(casterId, abilityId, spec,
                    s -> playNow(abilityId, s));
            case DIRECT -> playNow(abilityId, spec);
        }
    }

    /** The generic interpreter (Plan 1D F3): draw this spec, here, now. */
    private static void playNow(ResourceLocation abilityId, VfxSpec spec) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        VfxQuality quality = VfxConfig.get();
        for (VfxSpec.Emitter emitter : spec.emitters()) {
            // A splash blob count is a rule (5-10 big blobs, WaterSplashRules): it does not follow the quality tier.
            int count = com.avatarbending.vfx.VfxSprite.BLOB.id().equals(emitter.sprite()) ? emitter.baseCount()
                    : quality.scaleParticles(emitter.baseCount());
            emit(level, emitter, count, 0, 0, 0, 0, 0, 0);
        }
        for (VfxSpec.Ribbon ribbon : spec.ribbons()) {
            if (ribbon.isAnchorTrail()) {
                // The server rejects this (ServerVfxHandle.requirePlayable); defensive only.
                reportOnce(ANCHOR_TRAIL_IN_PLAY, "VfxSpec for {} has an anchor-trail ribbon in a one-shot "
                        + "play; it has no anchor and is skipped", abilityId);
                continue;
            }
            RibbonRenderer.spawn(ribbon);
        }
        // AvatarPostChain itself decides (via VfxConfig.postChainShouldRun()) whether a heat
        // source does anything at the current quality tier / shaderpack state, and gates it by
        // distance and view cone (amendment G).
        for (VfxSpec.HeatSource heat : spec.heatSources()) {
            AvatarPostChain.markHeatSource(heat.position(), heat.intensity());
        }
        // VFX engine upgrade: volume meshes, camera shake and decals.
        for (VfxSpec.Mesh mesh : spec.meshes()) MeshEffects.spawn(mesh);
        for (VfxSpec.Shake shake : spec.shakes()) CameraShaker.impulse(shake);
        for (VfxSpec.Decal decal : spec.decals()) DecalRenderer.add(decal);
    }

    /**
     * Spawns {@code count} particles for one emitter. Shared by one-shots and sustained effects
     * (Plan 1D task F4). Allocation-free per particle: sampling writes into reused scratch arrays.
     *
     * @param offX   added to the emitter origin - an anchored effect's anchor position (else 0).
     * @param smearX a sustained anchored emitter's movement since the previous tick (anchor's
     *               previous minus current position, else 0): each particle's spawn point is
     *               pushed back along it by a random fraction, so a fast projectile leaves a
     *               continuous stream instead of one clump per tick.
     */
    static void emit(ClientLevel level, VfxSpec.Emitter e, int count,
                     double offX, double offY, double offZ,
                     double smearX, double smearY, double smearZ) {
        if (count <= 0) return;
        ParticleOptions options = optionsFor(e);
        if (options == null) return;

        RandomSource random = level.random;
        DoubleSupplier rnd = random::nextDouble;
        ORIGIN[0] = e.origin().x; ORIGIN[1] = e.origin().y; ORIGIN[2] = e.origin().z;
        AXIS[0] = e.axis().x; AXIS[1] = e.axis().y; AXIS[2] = e.axis().z;
        double halfAngle = Math.toRadians(e.halfAngleDegrees());
        boolean smear = smearX != 0 || smearY != 0 || smearZ != 0;

        for (int i = 0; i < count; i++) {
            EmitterSampling.sampleInto(e.shape(), i, count, ORIGIN, AXIS, e.radius(), halfAngle, e.speed(), rnd,
                    offX, offY, offZ, POS, VEL);
            if (smear) {
                double f = random.nextDouble();
                POS[0] += smearX * f;
                POS[1] += smearY * f;
                POS[2] += smearZ * f;
            }
            level.addParticle(options, POS[0], POS[1], POS[2], VEL[0], VEL[1], VEL[2]);
        }
    }

    /** @return the particle options to spawn for this emitter's sprite, or null to skip it. */
    private static final ResourceLocation VANILLA_SMOKE = new ResourceLocation("minecraft", "large_smoke");
    private static final ResourceLocation VANILLA_SMOKE_SMALL = new ResourceLocation("minecraft", "smoke");

    private static ParticleOptions optionsFor(VfxSpec.Emitter e) {
        // Plan D Task 5 engine touch: element sprites that honour a ramp (water_drop) register here.
        ParticleOptions rampSprite = RampSpriteFactories.create(e.sprite(), e.ramp(), e.scale(), e.lifetimeTicks());
        if (rampSprite != null) return rampSprite;
        VfxSprite vfxSprite = VfxSprite.byId(e.sprite());
        if (vfxSprite != null) {
            return new VfxParticleOptions(vfxSprite, e.ramp(), e.scale(), e.lifetimeTicks(), e.turbulence(),
                    e.emissive());
        }
        if (VfxSpec.FLAME_EMBER.equals(e.sprite())) {
            return new FlameParticleOptions(e.ramp(), e.scale(), e.lifetimeTicks(), e.turbulence(),
                    e.emissive());
        }
        // Vanilla smoke draws as hard dark squares at emitter scale (black specks in the fire takes):
        // the mod's soft translucent smoke sprite stands in for it.
        if (VANILLA_SMOKE.equals(e.sprite()) || VANILLA_SMOKE_SMALL.equals(e.sprite())) {
            return new VfxParticleOptions(VfxSprite.SMOKE, VfxRamp.SMOKE, Math.max(0.6f, e.scale()) * 1.2f,
                    Math.max(20, e.lifetimeTicks()), e.turbulence(), 0f);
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

    private static void reportOnce(Set<ResourceLocation> seen, String message, ResourceLocation abilityId) {
        if (seen.add(abilityId)) AvatarBending.LOGGER.error(message, abilityId);
    }
}
