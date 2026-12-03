package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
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

    private static final int CORE_LIFE_TICKS = 4;
    /**
     * Flame particles carry their own buoyancy (they rise about 0.5 block over 14 ticks), so a long-lived
     * flame left behind a fast ball reads as a loose candle. The flight flames live only a few ticks (they
     * stay in the tail); the long tail is the ribbon.
     */
    private static final int EMBER_LIFE_TICKS = 4;
    private static final int IMPACT_LIFE_TICKS = 20;
    /** Diameter in blocks of the impact bloom at a tap / at full charge, and how long it lasts (0.4 s). */
    private static final float IMPACT_BLOOM_TAP = 2.0f;
    private static final float IMPACT_BLOOM_CHARGED = 3.0f;
    private static final int IMPACT_BLOOM_TICKS = 8;
    /** Client ticks of path history the trail ribbon is built from (0.4 s: a 2-4 block tail at flight speed). */
    private static final int TRAIL_TICKS = 8;
    private static final int RIBBON_LIFE_TICKS = 8;

    private FireProjectileVfx() {}

    public static VfxSpec flight(VfxRamp ramp, float power) {
        float p = clamp(power);
        return VfxSpec.builder()
                // The fireball itself (VFX engine): a layered, flickering ball with a white-hot heart,
                // drawn by the construct's renderer at its interpolated position.
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO)
                        .radius(0.85f + p * 0.2f)
                        .lifetime(4)
                        .ramp(ramp)
                        .intensity(1.0f + p * 0.3f))
                // Flame kept inside the ball: tiny scatter, short life, no loose flames peeling off.
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.05f)
                        .count(1 + Math.round(p))
                        .speed(0f)
                        .scale(0.45f + p * 0.5f)
                        .lifetime(CORE_LIFE_TICKS)
                        .ramp(ramp))
                // The ember stream left behind (the client smears it along the last tick's move).
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.07f + p * 0.05f)
                        .count(3 + Math.round(p * 3f))
                        .speed(0f)
                        .scale(0.45f + p * 0.4f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.1f)
                        .sprite(VfxSprite.EMBER.id())
                        .count(1 + Math.round(p))
                        .speed(0.03f)
                        .scale(1f)
                        .lifetime(8)
                        .ramp(ramp))
                // The comet tail: a textured flame ribbon along the fireball's real path.
                .ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, 0.6f + p * 0.4f, RIBBON_LIFE_TICKS,
                        ramp, 0.8f + p * 0.2f))
                .heat(Vec3.ZERO, 0.3f + p * 0.4f)
                .build();
    }

    /** The burst where the fireball lands (an entity or a block): flash, flame, sparks, embers, smoke. */
    public static VfxSpec impact(Vec3 point, VfxRamp ramp, float power) {
        float p = clamp(power);
        // The ball visibly explodes on the target: a flash and a fireball bloom about 1.5 blocks across at a tap,
        // about 2.5 at full charge, held for about 0.4 s, on top of the shared burst.
        float bloom = IMPACT_BLOOM_TAP + (IMPACT_BLOOM_CHARGED - IMPACT_BLOOM_TAP) * p;
        return FireLook.impact(VfxSpec.builder(), point, ramp, p, p > 0.6f)
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, point).radius(bloom * 0.5f).lifetime(IMPACT_BLOOM_TICKS)
                        .ramp(ramp).intensity(1.2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, point).radius(bloom * 0.6f).lifetime(6).ramp(ramp))
                .build();
    }

    /** What a block hit adds: a scorch on the struck face and a shockwave lying in its plane. */
    public static VfxSpec scorch(Vec3 point, Vec3 faceNormal, VfxRamp ramp, float power) {
        return FireLook.scorch(VfxSpec.builder(), point, faceNormal, ramp, clamp(power)).build();
    }

    public static VfxSpec fizzle(Vec3 point, VfxRamp ramp, float power) {
        float p = clamp(power);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(point, 0.05f)
                        .count(3 + Math.round(p * 2f))
                        .speed(0.02f)
                        .scale(0.6f + p * 0.3f)
                        .lifetime(CORE_LIFE_TICKS + 4)
                        .ramp(ramp));
        return FireLook.smokeWisps(b, point, 0.15f, 1 + Math.round(p * 2f)).build();
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
