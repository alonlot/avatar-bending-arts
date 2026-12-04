package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

/**
 * The look of Fireball Barrage as data (Plan 1D Task 7); builds {@link VfxSpec}s only, nothing
 * here touches a renderer or the client.
 *
 * <ul>
 *   <li>{@link #muzzle}: a small cone of sparks where a jab throws its darts. The cast-time one
 *       (jab 0) is sent from the PLAYER emitter, so it is the cast start that carries the release
 *       clip (R29); the later jabs send theirs from the volley construct's emitter.</li>
 *   <li>{@link #dartFlight}: one dart in flight - a lean ANCHORED sustained effect (every offset
 *       is relative to the dart): a small hot core, a thin ember stream, a short trail ribbon and a
 *       faint heat source. Up to nine darts fly at once, so it is deliberately lighter than
 *       {@link FireProjectileVfx#flight}. The impact and fizzle are the shared ones in
 *       {@link FireProjectileVfx}, scaled down by the dart's small {@code power}.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class FireballBarrageVfx {

    private static final int MUZZLE_LIFE_TICKS = 10;
    /** 40 % under the shared release flash (0.585 at power 0.3). */
    static final float MUZZLE_FLASH_RADIUS = 0.35f;
    private static final int CORE_LIFE_TICKS = 4;
    private static final int EMBER_LIFE_TICKS = 5;
    private static final int TRAIL_TICKS = 3;
    private static final int RIBBON_LIFE_TICKS = 8;

    /** The scatter's muzzle sits this far below the eye line (the fists), clear of the caster's face. */
    public static final double FIST_DROP = -0.5;

    private FireballBarrageVfx() {}

    /** The claw hand (see {@link FireballBarrageCurve#handOrigin}) as a vector. */
    public static Vec3 handAt(Vec3 eye, Vec3 look) {
        double[] h = FireballBarrageCurve.handOrigin(new double[] {eye.x, eye.y, eye.z},
                new double[] {look.x, look.y, look.z});
        return new Vec3(h[0], h[1], h[2]);
    }

    /** Sparks leaving the hand: a cone of {@code coneDegrees} half-angle about {@code forward}. */
    public static VfxSpec muzzle(Vec3 at, Vec3 forward, VfxRamp ramp, float coneDegrees) {
        float cone = Float.isNaN(coneDegrees) ? 10f : Math.max(1f, Math.min(60f, coneDegrees));
        VfxSpec.Builder b = VfxSpec.builder();
        // The muzzle flash is kept small (0.35 block): the fists must stay visible through the jab.
        return b
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(MUZZLE_FLASH_RADIUS).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, forward, cone)
                        .count(4)
                        .speed(0.1f)
                        .scale(0.7f)
                        .lifetime(MUZZLE_LIFE_TICKS)
                        .ramp(ramp))
                .heat(at, 0.2f)
                .build();
    }

    /**
     * The scatter's muzzle: a few sparks and a small flash at the fists, nothing that blooms over
     * the caster's body (the darts' own flight effects carry the picture).
     */
    public static VfxSpec fanMuzzle(Vec3 at, Vec3 forward, VfxRamp ramp) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.16f).lifetime(3).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, forward, 25f).count(3).speed(0.12f).scale(0.45f)
                        .lifetime(6).ramp(ramp))
                .build();
    }

    public static VfxSpec dartFlight(VfxRamp ramp, float power) {
        float p = clamp(power);
        return VfxSpec.builder()
                // VFX engine: each dart is a small burning ball with a short flame tail.
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).radius(0.26f + p * 1.3f).lifetime(3).ramp(ramp).intensity(1.4f))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.03f)
                        .count(1)
                        .speed(0f)
                        .scale(0.7f + p * 0.5f)
                        .lifetime(CORE_LIFE_TICKS)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.04f)
                        .count(2)
                        .speed(0f)
                        .scale(0.4f + p * 0.3f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, 0.4f + p * 0.14f, RIBBON_LIFE_TICKS,
                        ramp, 0.7f))
                .heat(Vec3.ZERO, 0.12f + p * 0.2f)
                .build();
    }

    /** Ticks of path the claw rod's ribbon follows: at the scatter's speed, about nine blocks from the hand. */
    static final int CLAW_TRAIL_TICKS = 7;

    /**
     * One rod of Ozai's five-finger claw (the scatter's dart): a thin fire rod along {@code direction}
     * that stays joined to the hand while it grows (an orb with a long comet tail and an anchor ribbon
     * over the last {@link #CLAW_TRAIL_TICKS} ticks), a small shock ring at the head and a thin sleeve
     * of sparks round the rod where the shock rings sit. Deep orange layers
     * (the whip's outer and the energy orange) with a thin yellow core; blue fire keeps its own ramp.
     */
    public static VfxSpec clawFlight(VfxRamp ramp, float power, Vec3 direction) {
        float p = clamp(power);
        Vec3 dir = direction == null || direction.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : direction.normalize();
        boolean blue = ramp == VfxRamp.BLUE_FIRE;
        VfxRamp body = blue ? ramp : VfxRamp.ENERGY_ORANGE_BODY;
        VfxRamp outer = blue ? ramp : VfxRamp.WHIP_OUTER;
        VfxRamp core = blue ? ramp : VfxRamp.WHIP_CORE;
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).axis(dir).length(3.2f)
                        .radius(0.2f + p * 0.5f).lifetime(3).ramp(body).intensity(1.0f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, Vec3.ZERO).axis(dir).radius(0.3f).length(0.12f)
                        .lifetime(4).ramp(outer).intensity(0.9f))
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, dir, 0.27f)
                        .count(3).speed(0f).scale(0.3f).lifetime(5).ramp(outer))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.03f).count(1).speed(0f)
                        .scale(0.4f).lifetime(CORE_LIFE_TICKS).ramp(core))
                .ribbon(VfxSpec.Ribbon.anchorTrail(CLAW_TRAIL_TICKS, 0.34f, RIBBON_LIFE_TICKS, outer, 0.9f))
                .heat(Vec3.ZERO, 0.1f)
                .build();
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
