package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.combat.CleanVfx;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

/**
 * Fire's shared visual vocabulary on the VFX engine (VFX engine upgrade): the beats every fire
 * family is built from, so thirteen families read as one element - a windup glow gathering at the
 * hands or feet, a release burst, a burning body in travel, and an impact with a flash, sparks,
 * smoke, a scorch mark and, when heavy, a camera jolt. Pure data (VfxSpec parts); colour comes from
 * the ramp, so blue fire is the same calls with {@link VfxRamp#BLUE_FIRE}.
 *
 * <p>{@code power} is 0..1 everywhere (charge, or how heavy the move is) and is clamped.
 */
public final class FireLook {

    /** How long a scorch mark stays, ticks (30 s), and its fade is the last third of that. */
    public static final int SCORCH_TICKS = 600;

    private FireLook() {}

    /** The gathering glow at a hand or foot during a windup: a small orb and embers drawn inward. */
    public static VfxSpec.Builder windup(VfxSpec.Builder b, Vec3 at, VfxRamp ramp, float power) {
        float p = clamp(power);
        return b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, at).radius(0.12f + 0.14f * p).lifetime(8).ramp(ramp)
                        .intensity(0.8f + 0.4f * p))
                .emitter(VfxSpec.Emitter.sphere(at, 0.45f).sprite(VfxSprite.EMBER.id()).count(4 + Math.round(6 * p))
                        .speed(-0.04f).lifetime(10).scale(1f).ramp(ramp));
    }

    /** The release: a short flash and a puff of flame thrown along {@code dir}. */
    public static VfxSpec.Builder release(VfxSpec.Builder b, Vec3 at, Vec3 dir, VfxRamp ramp, float power) {
        float p = clamp(power);
        return b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.45f + 0.45f * p).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, dir, 30f).count(5 + Math.round(5 * p)).speed(0.18f + 0.1f * p)
                        .scale(0.9f + 0.4f * p).lifetime(8).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, dir, 40f).sprite(VfxSprite.SPARK.id()).count(3 + Math.round(4 * p))
                        .speed(0.35f).scale(1f).lifetime(8).ramp(ramp));
    }

    /**
     * An impact burst at {@code point}: a flash, a bloom of fire and 3-8 bold sparks, with a flat dust puff
     * after. {@code heavy} adds a camera jolt for viewers nearby.
     */
    public static VfxSpec.Builder impact(VfxSpec.Builder b, Vec3 point, VfxRamp ramp, float power, boolean heavy) {
        float p = clamp(power);
        b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, point).radius(0.8f + 1.0f * p).lifetime(5).ramp(ramp))
                // A ball of fire blooming out of the hit (a one-shot orb swells over its life).
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, point).radius(0.45f + 0.55f * p).lifetime(8).ramp(ramp)
                        .intensity(1.1f))
                // Fight feel 1.7: 3-8 bold sparks (heavy hits at the top), no cloud of embers.
                .emitter(VfxSpec.Emitter.sphere(point, 0.1f).sprite(VfxSprite.SPARK.id()).count(sparkCount(p))
                        .speed(0.3f + 0.1f * p).scale(1.8f + 0.6f * p).lifetime(10).ramp(ramp))
                .heat(point, 0.4f + 0.6f * p);
        // Heavy hits leave a flat two-tone puff (fight feel 1.7: beige body, brown rim, 10-55 t), not grey smoke.
        if (heavy) {
            CleanVfx.PuffSpec body = CleanVfx.dustPuff(1.1f + 0.7f * p, 30);
            CleanVfx.PuffSpec rim = CleanVfx.dustPuff(0.8f + 0.5f * p, 22);
            b.emitter(VfxSpec.Emitter.sphere(point, 0.25f).sprite(VfxSprite.DUST.id()).count(1 + Math.round(p))
                            .speed(0.03f).scale(body.size()).lifetime(body.lifetime()).ramp(VfxRamp.DUST_LIGHT).emissive(0f))
                    .emitter(VfxSpec.Emitter.sphere(point, 0.3f).sprite(VfxSprite.DUST.id()).count(1 + Math.round(p))
                            .speed(0.04f).scale(rim.size()).lifetime(rim.lifetime()).ramp(VfxRamp.DUST_DARK).emissive(0f));
        }
        if (heavy) b.shake(point, 0.18f + 0.3f * p, 10f + 10f * p);
        return b;
    }

    /** Bold sparks an impact throws: 3 at power 0 to 8 at power 1 (fight feel 1.7). */
    public static final int MIN_SPARKS = 3, MAX_SPARKS = 8;

    static int sparkCount(float power) {
        return MIN_SPARKS + Math.round((MAX_SPARKS - MIN_SPARKS) * clamp(power));
    }

    /** What a hit on a block face adds: the scorch mark and a shockwave lying in the face's plane. */
    public static VfxSpec.Builder scorch(VfxSpec.Builder b, Vec3 point, Vec3 faceNormal, VfxRamp ramp, float power) {
        float p = clamp(power);
        Vec3 n = faceNormal.lengthSqr() < 1e-9 ? new Vec3(0, 1, 0) : faceNormal.normalize();
        return b.decal(point, n, 0.35f + 0.45f * p, DecalKind.SCORCH, SCORCH_TICKS)
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, point.add(n.scale(0.05))).axis(n)
                        .radius(1.0f + 1.0f * p).length(0.35f).lifetime(7).ramp(ramp));
    }

    /** Smoke left hanging where fire has been (wisps, not a cloud). */
    public static VfxSpec.Builder smokeWisps(VfxSpec.Builder b, Vec3 at, float radius, int count) {
        return b.emitter(VfxSpec.Emitter.sphere(at, radius).sprite(VfxSprite.SMOKE.id()).count(count).speed(0.02f)
                .scale(0.9f).lifetime(30).ramp(VfxRamp.SMOKE).emissive(0f));
    }

    static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
