package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

/**
 * The look of a travelling fire projectile, as data (Plan 1D T1+FFP; replaces Fire Fists'
 * instant-beam {@code describeCast}). Pure apart from {@link Vec3}: it only builds
 * {@link VfxSpec}s, which the {@code BendingConstruct} emitter ships to viewers; nothing here
 * touches a renderer or the client.
 *
 * <ul>
 *   <li>{@link #flight}: an ANCHORED sustained effect, started once and following the entity -
 *       a bright core, a trailing ember stream, an anchor-trail ribbon along the entity's real
 *       path, and held heat. Every offset is relative to the entity, so everything is
 *       {@link Vec3#ZERO}. Emitter counts are per client tick.</li>
 *   <li>{@link #impact}: a one-shot burst plus heat at the point of contact.</li>
 *   <li>{@link #fizzle}: a small one-shot puff where the fireball ran out of range.</li>
 * </ul>
 *
 * <p>{@code power} (0 to 1, clamped, NaN as 0) is the shot's strength - for Fire Fists, its
 * charge: a stronger shot is larger, denser and brighter. {@code ramp} selects orange or blue
 * fire.
 */
public final class FireProjectileVfx {

    private static final int CORE_LIFE_TICKS = 6;
    private static final int EMBER_LIFE_TICKS = 14;
    private static final int IMPACT_LIFE_TICKS = 20;
    /** Client ticks of path history the trail ribbon is built from (0.3 s). */
    private static final int TRAIL_TICKS = 6;
    private static final int RIBBON_LIFE_TICKS = 10;

    private FireProjectileVfx() {}

    public static VfxSpec flight(VfxRamp ramp, float power) {
        float p = clamp(power);
        return VfxSpec.builder()
                // The fireball body: a small dense bright core, tight around the entity.
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.04f)
                        .count(1 + Math.round(p * 2f))
                        .speed(0f)
                        .scale(0.9f + p * 0.8f)
                        .lifetime(CORE_LIFE_TICKS)
                        .ramp(ramp))
                // The ember stream left behind (the client smears it along the last tick's move).
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.07f + p * 0.05f)
                        .count(3 + Math.round(p * 3f))
                        .speed(0.02f)
                        .scale(0.7f + p * 0.5f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, 0.25f + p * 0.2f, RIBBON_LIFE_TICKS,
                        ramp, 0.8f + p * 0.2f))
                .heat(Vec3.ZERO, 0.3f + p * 0.4f)
                .build();
    }

    public static VfxSpec impact(Vec3 point, VfxRamp ramp, float power) {
        float p = clamp(power);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(point, 0.1f)
                        .count(8 + Math.round(p * 8f))
                        .speed(0.05f)
                        .scale(1.2f + p * 0.6f)
                        .lifetime(IMPACT_LIFE_TICKS)
                        .ramp(ramp))
                .heat(point, 0.3f + p * 0.4f)
                .build();
    }

    public static VfxSpec fizzle(Vec3 point, VfxRamp ramp, float power) {
        float p = clamp(power);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(point, 0.05f)
                        .count(3 + Math.round(p * 2f))
                        .speed(0.02f)
                        .scale(0.6f + p * 0.3f)
                        .lifetime(CORE_LIFE_TICKS + 4)
                        .ramp(ramp))
                .build();
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
