package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

/**
 * The whole look of a thrown body of water or ice ({@code WaterProjectileConstruct}: #2's bullet,
 * blast, ice slug and snowball now; darts, spears and discs later), as data in ONE place so the
 * VFX engine lane can re-skin it. Built on {@link WaterVfx}'s droplet sprite and phase ramps.
 * <ul>
 *   <li>{@link #flight}: ANCHORED sustained effect (offsets from the projectile) around the body the
 *       renderer draws ({@code client/water/WaterConstructRenderer}: a teardrop glob, a broad
 *       wavy blast, an ice shard). Liquid: droplets shedding off the skin, a spray trail densest
 *       right behind the body, mist, drips and a thin short streak. Ice: frost glinting on the
 *       skin, a frost-sparkle trail, a thin cold mist and a thin short ice streak. Per-tick counts are
 *       small (sustained bases are particles per client tick).</li>
 *   <li>{@link #impact}: one-shot splash (crown ring on the struck face, spray cone thrown back
 *       off it, a heavy droplet burst) or shatter (shards, frost puff, spray).</li>
 *   <li>{@link #muzzle}: the compress beat at the hands as the shot leaves (water drawn inward,
 *       then out; ice crystallising).</li>
 *   <li>{@link #fizzle}: what is left when it runs out of range.</li>
 * </ul>
 */
public final class WaterProjectileVfx {
    private static final int TRAIL_TICKS = 3;

    private WaterProjectileVfx() {}

    public static VfxSpec flight(WaterPhase phase, float size) {
        float s = clampSize(size);
        if (phase == WaterPhase.ICE) {
            return VfxSpec.builder()
                    // Frost glinting right on the crystal's skin (the renderer draws the shard itself).
                    .emitter(drop(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.3f * s), VfxRamp.ICE)
                            .count(n(3 + 2 * s)).speed(0.005f).scale(0.3f + 0.15f * s).lifetime(5).emissive(0.4f))
                    // The frost-sparkle trail, densest just behind the body.
                    .emitter(drop(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.12f * s), VfxRamp.ICE)
                            .count(n(5 + 3 * s)).speed(0.015f).scale(0.3f).lifetime(10).turbulence(0.1f)
                            .emissive(0.4f))
                    .emitter(drop(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.18f * s), VfxRamp.VAPOR)
                            .count(n(1 + s)).speed(0.01f).scale(0.7f + 0.3f * s).lifetime(14).turbulence(0.05f))
                    // A thin, short cold streak (the body is the mesh, not this ribbon).
                    .ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, Math.min(16f, 0.05f + 0.05f * s), 6,
                            VfxRamp.ICE, 0.35f))
                    .build();
        }
        if (phase == WaterPhase.VAPOR) {
            return VfxSpec.builder()
                    .emitter(drop(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.2f * s), VfxRamp.VAPOR)
                            .count(n(3 + s)).speed(0.02f).scale(1f + 0.5f * s).lifetime(20).turbulence(0.08f))
                    .build();
        }
        return VfxSpec.builder()
                // Droplets clinging to and shedding off the body's skin (the renderer draws the body).
                .emitter(drop(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.3f * s), VfxRamp.WATER)
                        .count(n(4 + 2 * s)).speed(0.02f).scale(0.45f + 0.2f * s).lifetime(6).turbulence(0.06f))
                // The spray trail, densest right behind the body, smeared along each tick's move.
                .emitter(drop(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.12f * s), VfxRamp.WATER)
                        .count(n(7 + 3 * s)).speed(0.025f).scale(0.4f + 0.2f * s).lifetime(10).turbulence(0.04f))
                // Fine mist in the wake.
                .emitter(drop(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.2f * s), VfxRamp.VAPOR)
                        .count(n(1 + s)).speed(0.01f).scale(0.6f + 0.3f * s).lifetime(10).turbulence(0.05f))
                // Drips falling off the underside.
                .emitter(drop(VfxSpec.Emitter.cone(new Vec3(0, -0.2 * s, 0), new Vec3(0, -1, 0), 35f), VfxRamp.WATER)
                        .count(n(1 + s)).speed(0.06f).scale(0.35f).lifetime(16))
                // A thin, short spray streak (the body is the mesh, not this ribbon).
                .ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, Math.min(16f, 0.06f + 0.07f * s), 6,
                        VfxRamp.WATER, 0.3f))
                .build();
    }

    /**
     * One-shot impact at {@code at}. {@code away} points back out of the struck surface (the hit
     * face's normal, or the reverse of the flight for a creature); it shapes the spray and the
     * crown ring.
     */
    public static VfxSpec impact(Vec3 at, Vec3 away, WaterPhase phase, float size) {
        float s = clampSize(size);
        Vec3 n = unit(away);
        if (phase == WaterPhase.ICE) {
            return VfxSpec.builder()
                    // Shards flying out of the shatter point.
                    .emitter(drop(VfxSpec.Emitter.sphere(at, 0.1f * s), VfxRamp.ICE)
                            .count(n(24 + 14 * s)).speed(0.22f + 0.05f * s).scale(0.45f).lifetime(18)
                            .emissive(0.35f))
                    // Splinters thrown back off the face.
                    .emitter(drop(VfxSpec.Emitter.cone(at, n, 55f), VfxRamp.ICE)
                            .count(n(14 + 8 * s)).speed(0.3f).scale(0.35f).lifetime(14).emissive(0.3f))
                    // The cold puff.
                    .emitter(drop(VfxSpec.Emitter.sphere(at, 0.25f * s), VfxRamp.VAPOR)
                            .count(n(10 + 6 * s)).speed(0.04f).scale(1.1f + 0.4f * s).lifetime(26).turbulence(0.06f))
                    .build();
        }
        if (phase == WaterPhase.VAPOR) {
            return VfxSpec.builder()
                    .emitter(drop(VfxSpec.Emitter.sphere(at, 0.3f * s), VfxRamp.VAPOR)
                            .count(n(16 + 8 * s)).speed(0.05f).scale(1.2f).lifetime(28).turbulence(0.08f))
                    .build();
        }
        return VfxSpec.builder()
                // Heavy burst of droplets.
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.15f * s), VfxRamp.WATER)
                        .count(n(26 + 16 * s)).speed(0.2f + 0.06f * s).scale(0.7f + 0.2f * s).lifetime(22))
                // Spray thrown back off the surface.
                .emitter(drop(VfxSpec.Emitter.cone(at, n, 60f), VfxRamp.WATER)
                        .count(n(20 + 10 * s)).speed(0.32f + 0.06f * s).scale(0.5f).lifetime(20))
                // The crown: a ring of splash on the struck plane.
                .emitter(drop(VfxSpec.Emitter.ring(at, n, 0.3f + 0.35f * s), VfxRamp.WATER)
                        .count(n(18 + 10 * s)).speed(0.12f).scale(0.6f).lifetime(16))
                // A little mist hangs after.
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.3f * s), VfxRamp.VAPOR)
                        .count(n(4 + 3 * s)).speed(0.02f).scale(1f).lifetime(24).turbulence(0.05f))
                .build();
    }

    /** The compress-and-drive beat at the hands, played as the shot leaves. */
    public static VfxSpec muzzle(Vec3 hands, Vec3 direction, WaterPhase phase, float size) {
        float s = clampSize(size);
        Vec3 d = unit(direction);
        VfxRamp ramp = phase == WaterPhase.ICE ? VfxRamp.ICE : VfxRamp.WATER;
        return VfxSpec.builder()
                // Water pulled in tight between the palms (negative speed: inward).
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 0.35f + 0.15f * s), ramp)
                        .count(n(16 + 8 * s)).speed(-0.05f).scale(0.5f).lifetime(10)
                        .emissive(ramp == VfxRamp.ICE ? 0.3f : 0f))
                // Driven out along the push.
                .emitter(drop(VfxSpec.Emitter.cone(hands, d, 14f), ramp)
                        .count(n(12 + 6 * s)).speed(0.45f).scale(0.45f).lifetime(10))
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(hands, hands.add(d.scale(1.5)), 0.08, 5),
                        Math.min(16f, 0.06f + 0.06f * s), 5, ramp, 0.6f))
                .build();
    }

    public static VfxSpec fizzle(Vec3 at, WaterPhase phase, float size) {
        float s = clampSize(size);
        VfxRamp ramp = phase == WaterPhase.ICE ? VfxRamp.ICE : phase == WaterPhase.VAPOR ? VfxRamp.VAPOR : VfxRamp.WATER;
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.12f * s), ramp)
                        .count(n(8 + 4 * s)).speed(0.06f).scale(0.5f).lifetime(18))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.2f * s), VfxRamp.VAPOR)
                        .count(n(4 + 2 * s)).speed(0.02f).scale(0.9f).lifetime(20).turbulence(0.05f))
                .build();
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    private static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }

    private static float clampSize(float size) {
        return Float.isFinite(size) ? Math.max(0.2f, Math.min(4f, size)) : 1f;
    }

    private static Vec3 unit(Vec3 v) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return new Vec3(0, 1, 0);
        return v.normalize();
    }
}
