package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.fire.CombustionRules;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The look of Combustion as data (VfxSpec parts only). Colour comes from the two combustion ramps:
 * {@link VfxRamp#COMBUSTION_BLAST} (yellow body) and {@link VfxRamp#COMBUSTION_CORE} (white-yellow heart),
 * with smoke from {@link VfxRamp#SMOKE}.
 *
 * <ul>
 *   <li>{@link #charge}: sent every other tick while the key is held - a glow dot on the forehead (the third
 *       eye), three thin rings round the head facing the aim line, and sparkles drawn inward.</li>
 *   <li>{@link #streak}: the thin bright line from the forehead to the hit point.</li>
 *   <li>{@link #explosion}: the very large ball. It reuses {@link FireLook#impact} for the flame, sparks, embers
 *       and smoke and adds ball, core, flash and shockwave meshes scaled to the blast radius, so the ball is
 *       about {@code 1.6 * radius} across (5.6 blocks for the main blast).</li>
 * </ul>
 */
public final class CombustionVfx {
    private CombustionVfx() {}

    /** Ticks one charge pulse lives; the server resends every {@link #PULSE_PERIOD} ticks. */
    public static final int PULSE_LIFE = 3;
    public static final int PULSE_PERIOD = 2;

    private static Vec3 unit(Vec3 v) {
        return v.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : v.normalize();
    }

    /** The forehead point for a caster with eye position {@code eye} looking along {@code look}. */
    public static Vec3 forehead(Vec3 eye, Vec3 look) {
        return eye.add(unit(look).scale(0.3)).add(0, 0.12, 0);
    }

    /** One pulse of the charge: glow dot, 3 thin rings facing the aim, sparkles. {@code glow} is 0..1. */
    public static VfxSpec charge(Vec3 forehead, Vec3 look, float glow) {
        float g = Math.max(0f, Math.min(1f, glow));
        Vec3 dir = unit(look);
        Vec3 head = forehead.subtract(dir.scale(0.3)).subtract(0, 0.12, 0); // the head centre
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, forehead).radius(0.05f + 0.07f * g).lifetime(PULSE_LIFE)
                        .ramp(VfxRamp.COMBUSTION_CORE).intensity(1.6f + g))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, forehead).radius(0.25f + 0.35f * g).lifetime(PULSE_LIFE)
                        .ramp(VfxRamp.COMBUSTION_BLAST));
        // Three thin concentric rings, the outer ones further out and further forward.
        for (int i = 0; i < 3; i++) {
            float radius = 0.55f + 0.3f * i + 0.08f * g;
            Vec3 at = head.add(0, 0.1, 0).add(dir.scale(0.15 + 0.22 * i));
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, at).axis(dir).radius(radius).length(0.03f)
                    .lifetime(PULSE_LIFE + 1).ramp(i == 0 ? VfxRamp.COMBUSTION_CORE : VfxRamp.COMBUSTION_BLAST)
                    .intensity(1.2f + 0.8f * g));
        }
        b.emitter(VfxSpec.Emitter.ring(head.add(0, 0.1, 0).add(dir.scale(0.4)), dir, 0.9f).sprite(VfxSprite.SPARK.id())
                .count(2 + Math.round(3 * g)).speed(-0.05f).scale(0.8f).lifetime(8).ramp(VfxRamp.COMBUSTION_BLAST))
                .emitter(VfxSpec.Emitter.sphere(forehead, 0.12f).sprite(VfxSprite.SPARK.id()).count(1 + Math.round(2 * g))
                        .speed(0.06f).scale(0.7f).lifetime(7).ramp(VfxRamp.COMBUSTION_CORE))
                .heat(forehead, 0.3f + 0.4f * g);
        return b.build();
    }

    /** The head snap at the release: a flash on the forehead (sent during the cast, so it carries the release clip). */
    public static VfxSpec release(Vec3 forehead, Vec3 look, boolean small) {
        Vec3 dir = unit(look);
        float s = small ? 0.6f : 1f;
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, forehead).radius(0.9f * s).lifetime(4).ramp(VfxRamp.COMBUSTION_CORE))
                .emitter(VfxSpec.Emitter.cone(forehead, dir, 12f).sprite(VfxSprite.SPARK.id()).count(Math.round(10 * s))
                        .speed(0.5f).scale(0.9f).lifetime(7).ramp(VfxRamp.COMBUSTION_BLAST))
                .build();
    }

    /** The streak: a thin, bright, short-lived line from the forehead to the hit point. */
    public static VfxSpec streak(Vec3 from, Vec3 to) {
        Vec3 axis = to.subtract(from);
        double len = axis.length();
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(List.of(from, to), 0.07f, CombustionRules.STREAK_TICKS,
                        VfxRamp.COMBUSTION_CORE, 3.5f))
                .ribbon(new VfxSpec.Ribbon(List.of(from, to), 0.2f, CombustionRules.STREAK_TICKS + 1,
                        VfxRamp.COMBUSTION_BLAST, 1.4f))
                .mesh(VfxSpec.Mesh.of(MeshKind.BOLT, from).axis(axis).length((float) Math.min(127.0, len)).radius(0.05f)
                        .lifetime(CombustionRules.STREAK_TICKS).ramp(VfxRamp.COMBUSTION_CORE).intensity(2f))
                .build();
    }

    /**
     * The explosion at {@code point}. {@code radius} is the blast radius in blocks (3.5 main, 1.5 spark, 2.0
     * misfire); {@code smoke} adds the brief smoke after (always for the main blast and the misfire).
     */
    public static VfxSpec explosion(Vec3 point, double radius, boolean smoke) {
        float r = (float) radius;
        float ball = 0.8f * r;                    // body radius: 2.8 for the main blast, so 5.6 blocks across
        float scale = Math.max(0.35f, r / 3.5f * 1.0f);
        VfxSpec.Builder b = VfxSpec.builder();
        // FireLook's impact pieces (flash, ball, flame, sparks, embers, smoke), here in the combustion ramp.
        FireLook.impact(b, point, VfxRamp.COMBUSTION_BLAST, 1f, true);
        b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, point).radius(ball).lifetime(12).ramp(VfxRamp.COMBUSTION_BLAST).intensity(1.6f))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, point).radius(ball * 0.55f).lifetime(9).ramp(VfxRamp.COMBUSTION_CORE)
                        .intensity(2.2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, point).radius(ball * 1.8f).lifetime(5).ramp(VfxRamp.COMBUSTION_CORE))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, point).axis(new Vec3(0, 1, 0)).radius(r * 1.6f).length(0.5f * scale)
                        .lifetime(8).ramp(VfxRamp.COMBUSTION_BLAST))
                .emitter(VfxSpec.Emitter.sphere(point, ball * 0.7f).count(Math.round(60 * scale)).speed(0.18f * scale + 0.04f)
                        .scale(2.6f * scale + 0.6f).lifetime(16).ramp(VfxRamp.COMBUSTION_BLAST))
                .emitter(VfxSpec.Emitter.sphere(point, ball * 0.4f).count(Math.round(24 * scale)).speed(0.1f)
                        .scale(2.0f * scale + 0.4f).lifetime(12).ramp(VfxRamp.COMBUSTION_CORE))
                .emitter(VfxSpec.Emitter.sphere(point, 0.3f).sprite(VfxSprite.SPARK.id()).count(Math.round(40 * scale))
                        .speed(0.7f * scale + 0.1f).scale(1f).lifetime(14).ramp(VfxRamp.COMBUSTION_BLAST))
                .shake(point, 0.5f * scale, 24f * scale + 6f);
        if (smoke) {
            b.emitter(VfxSpec.Emitter.sphere(point.add(0, ball * 0.3, 0), ball * 0.6f).sprite(VfxSprite.SMOKE.id())
                    .count(Math.round(10 * scale) + 2).speed(0.05f).scale(2.2f * scale + 0.5f).lifetime(40)
                    .ramp(VfxRamp.SMOKE).emissive(0f));
        }
        return b.build();
    }

    /** The fizzle of a release before the minimum charge: a small spark puff at the forehead. */
    public static VfxSpec fizzle(Vec3 forehead) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(forehead, 0.1f).sprite(VfxSprite.SPARK.id()).count(6).speed(0.08f)
                        .scale(0.6f).lifetime(8).ramp(VfxRamp.COMBUSTION_BLAST))
                .build();
    }
}
