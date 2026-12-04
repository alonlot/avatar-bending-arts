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
 *   <li>{@link #explosion}: the very large ball. It builds a yellow ball with a small pale core, a brief small
 *       flash, a shockwave, flame, sparks, embers and a few big short-lived smoke puffs, all scaled to the blast radius, so the ball is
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
        return eye.add(unit(look).scale(0.25)).add(0, 0.2, 0);
    }

    /** One pulse of the charge: glow dot, 3 thin rings facing the aim, sparkles. {@code glow} is 0..1. */
    public static VfxSpec charge(Vec3 forehead, Vec3 look, float glow) {
        float g = Math.max(0f, Math.min(1f, glow));
        Vec3 dir = unit(look);
        Vec3 head = forehead.subtract(dir.scale(0.25)).subtract(0, 0.2, 0).add(0, 0.1, 0); // the head centre
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, forehead).radius(0.05f + 0.07f * g).lifetime(PULSE_LIFE)
                        .ramp(VfxRamp.COMBUSTION_CORE).intensity(1.6f + g))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, forehead).radius(0.08f + 0.10f * g).lifetime(PULSE_LIFE)
                        .ramp(VfxRamp.COMBUSTION_BLAST));
        // Three thin, faint rings that encircle the head like halos: centred on the head, not in front of the face,
        // so the face stays visible from the side.
        float[] radii = {0.45f, 0.6f, 0.75f};
        for (int i = 0; i < 3; i++) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, head).axis(dir).radius(radii[i] + 0.03f * g).length(0.01f)
                    .lifetime(PULSE_LIFE + 1).ramp(VfxRamp.COMBUSTION_BLAST).intensity(0.35f + 0.25f * g));
        }
        b.emitter(VfxSpec.Emitter.ring(head, dir, 0.75f).sprite(VfxSprite.SPARK.id())
                .count(1 + Math.round(g)).speed(-0.05f).scale(1.0f).lifetime(8).ramp(VfxRamp.COMBUSTION_BLAST))
                .emitter(VfxSpec.Emitter.sphere(forehead, 0.1f).sprite(VfxSprite.SPARK.id()).count(1)
                        .speed(0.06f).scale(0.9f).lifetime(7).ramp(VfxRamp.COMBUSTION_CORE))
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
                // Show colours: a yellow ball (mid), a small pale core only in the centre, a brief small flash.
        b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, point).radius(ball).lifetime(12).ramp(VfxRamp.COMBUSTION_BLAST).intensity(1.4f))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, point).radius(ball * 0.3f).lifetime(7).ramp(VfxRamp.COMBUSTION_CORE)
                        .intensity(1.6f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, point).radius(ball * 0.7f).lifetime(2).ramp(VfxRamp.COMBUSTION_BLAST))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, point).axis(new Vec3(0, 1, 0)).radius(r * 1.6f).length(0.5f * scale)
                        .lifetime(8).ramp(VfxRamp.COMBUSTION_BLAST))
                .emitter(VfxSpec.Emitter.sphere(point, ball * 0.7f).count(Math.round(60 * scale)).speed(0.18f * scale + 0.04f)
                        .scale(2.6f * scale + 0.6f).lifetime(16).ramp(VfxRamp.COMBUSTION_BLAST))
                .emitter(VfxSpec.Emitter.sphere(point, ball * 0.15f).count(Math.round(6 * scale) + 1).speed(0.06f)
                        .scale(1.2f * scale + 0.3f).lifetime(8).ramp(VfxRamp.COMBUSTION_CORE))
                .emitter(VfxSpec.Emitter.sphere(point, 0.3f).sprite(VfxSprite.SPARK.id()).count(Math.round(8 * scale) + 3)
                        .speed(0.7f * scale + 0.1f).scale(1.2f).lifetime(14).ramp(VfxRamp.COMBUSTION_BLAST))
                .emitter(VfxSpec.Emitter.sphere(point, ball * 0.5f).sprite(VfxSprite.EMBER.id()).count(Math.round(8 * scale) + 2)
                        .speed(0.08f).scale(1f).lifetime(18).ramp(VfxRamp.COMBUSTION_BLAST))
                .heat(point, 0.4f + 0.6f * scale)
                .shake(point, 0.5f * scale, 24f * scale + 6f);
        if (smoke) {
            // A few big puffs that are gone about 20 ticks after the blast.
            b.emitter(VfxSpec.Emitter.sphere(point.add(0, ball * 0.3, 0), ball * 0.6f).sprite(VfxSprite.SMOKE.id())
                    .count(Math.round(3 * scale) + 1).speed(0.04f).scale(3.4f * scale + 0.8f).lifetime(18)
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
