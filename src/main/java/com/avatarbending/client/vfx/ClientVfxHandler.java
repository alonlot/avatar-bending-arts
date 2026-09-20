package com.avatarbending.client.vfx;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireFists;
import com.avatarbending.client.anim.CastAnimations;
import com.avatarbending.primitive.VfxQuality;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The only class that turns a {@link VfxSpec} into actual rendering. Reached exclusively through
 * {@code SPlayVfxPacket.handle}'s {@code Dist.CLIENT} gate, so a dedicated server never loads
 * this class - it is the sole consumer of {@link VfxConfig}, {@link FlameParticleOptions},
 * {@link RibbonRenderer} and {@link AvatarPostChain} for the VfxSpec seam (Plan 1B's Amendment
 * 1). Quality is read here, per call, i.e. per viewer: two players with different
 * {@code avatarbending-client.toml} quality settings each decide their own particle counts from
 * the same server-sent spec, which is also why the server never scales anything itself.
 */
public final class ClientVfxHandler {
    private static final float DEFAULT_IMPACT_BASE_COUNT = 8;

    private ClientVfxHandler() {}

    /**
     * @param casterId  the caster's entity id (R-1 review finding) - resolvable via
     *                  {@code Minecraft.getInstance().level.getEntity(casterId)} - so a future
     *                  consumer (Plan 1C's remote animation-clip trigger) can address the real
     *                  entity instead of the frozen world-space snapshot the wire format used to
     *                  be limited to. Consumed by Plan 1C Task 5B's {@link CastAnimations} hook,
     *                  which starts the caster's release clip, delays this effect to the strike
     *                  beat and moves a flame trail's origin to the animated fist.
     * @param abilityId which ability produced this effect; same reasoning as {@code casterId}.
     */
    public static void play(int casterId, ResourceLocation abilityId, VfxSpec spec) {
        CastAnimations.onCast(casterId, abilityId, spec, ClientVfxHandler::playNow);
    }

    /** The old body of {@link #play}: draw this spec, here, now. */
    private static void playNow(VfxSpec spec) {
        if (spec instanceof VfxSpec.FlameTrail trail) {
            playFlameTrail(trail);
        }
    }

    private static void playFlameTrail(VfxSpec.FlameTrail trail) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;

        VfxQuality quality = VfxConfig.get();

        Vec3 span = trail.end().subtract(trail.start());
        double distance = span.length();
        if (distance < 1.0e-4) return;
        Vec3 dir = span.scale(1.0 / distance);

        spawnEmberTrail(level, trail, dir, distance, quality);
        spawnRibbon(trail, dir, distance);
        if (trail.hitTarget()) {
            spawnImpactBurst(level, trail, quality);
        }

        // Heat-source contribution to the bloom/heat-haze post chain: always at the trail's end
        // point, regardless of whether a living target was hit - a fire jab is hot at its tip
        // either way. AvatarPostChain itself decides (via VfxConfig.postChainShouldRun()) whether
        // this actually does anything at the current quality tier / shaderpack state.
        AvatarPostChain.markHeatSource(trail.end(), 0.3f + trail.charge() * 0.4f);
    }

    private static void spawnEmberTrail(ClientLevel level, VfxSpec.FlameTrail trail, Vec3 dir,
                                         double distance, VfxQuality quality) {
        int particleCount = FireFists.particleCountFor(quality, trail.charge());
        float particleScale = 0.7f + trail.charge() * 0.5f;
        RandomSource random = level.random;

        for (int i = 0; i < particleCount; i++) {
            double frac = (i + 1) / (double) particleCount;
            Vec3 p = trail.start().add(dir.scale(distance * frac));
            double jitter = 0.03;
            level.addParticle(FlameParticleOptions.defaultFire(particleScale),
                    p.x + (random.nextDouble() - 0.5) * jitter,
                    p.y + (random.nextDouble() - 0.5) * jitter,
                    p.z + (random.nextDouble() - 0.5) * jitter,
                    dir.x * 0.02, 0.02, dir.z * 0.02);
        }
    }

    private static void spawnRibbon(VfxSpec.FlameTrail trail, Vec3 dir, double distance) {
        List<Vec3> ribbonPoints = List.of(
                trail.start(),
                trail.start().add(dir.scale(distance * 0.5)),
                trail.end());
        RibbonRenderer.spawn(ribbonPoints, trail.ribbonLifeTicks(),
                1.0f, 0.55f + trail.charge() * 0.2f, 0.15f);
    }

    private static void spawnImpactBurst(ClientLevel level, VfxSpec.FlameTrail trail,
                                          VfxQuality quality) {
        int impactCount = quality.scaleParticles((int) DEFAULT_IMPACT_BASE_COUNT);
        float impactScale = 1.2f + trail.charge() * 0.6f;
        RandomSource random = level.random;
        Vec3 p = trail.impactPoint();

        for (int i = 0; i < impactCount; i++) {
            double spread = 0.2;
            level.addParticle(FlameParticleOptions.defaultFire(impactScale),
                    p.x + (random.nextDouble() - 0.5) * spread,
                    p.y + (random.nextDouble() - 0.5) * spread,
                    p.z + (random.nextDouble() - 0.5) * spread,
                    0.0, 0.02, 0.0);
        }
    }
}
