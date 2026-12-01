package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

/**
 * The look of Flame Charge as {@link VfxSpec} data (VFX seam, ruling R-C): builds specs only,
 * nothing here touches a renderer or the client.
 *
 * <ul>
 *   <li>{@link #launch}: the cast-time burst of the dash - a cone of flame thrown out BEHIND the
 *       caster (the rocket's exhaust), a ring of fire on the ground where they pushed off and a
 *       flash of heat. Sent from the PLAYER emitter at cast time, so it is the cast start that
 *       carries the release clip (R29).</li>
 *   <li>{@link #trail}: one tick of the dash's streak, a short ribbon and a line of embers from
 *       where the caster was to where they are (sent from the construct emitter).</li>
 *   <li>{@link #impact}: the burst where the dash ends.</li>
 *   <li>{@link #recoil}: the recoil variant's cast-time blast - the jets fire FORWARD (the hands
 *       pushed out, pose ref FA-14) and throw the caster back - plus smoke.</li>
 *   <li>{@link #fizzle}: a puff of smoke for a cast that could not move the caster.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class FlameChargeVfx {

    private static final Vec3 UP = new Vec3(0, 1, 0);

    private FlameChargeVfx() {}

    /** The dash's push-off at {@code feet}, moving along {@code dir} (any length; zero falls back to forward +Z). */
    public static VfxSpec launch(Vec3 feet, Vec3 dir, VfxRamp ramp) {
        Vec3 back = unit(dir).scale(-1);
        Vec3 chest = feet.add(0, 0.9, 0);
        return VfxSpec.builder()
                // VFX engine: a rocket burst out of the back, a blast ring at the feet and a jolt.
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, chest.add(back.scale(0.2))).axis(back).length(2.6f).radius(0.8f)
                        .lifetime(6).ramp(ramp).intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, chest).radius(1.2f).lifetime(4).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.05, 0)).axis(UP).radius(2.2f).length(0.6f)
                        .lifetime(8).ramp(ramp))
                .shake(chest, 0.2f, 10f)
                .emitter(VfxSpec.Emitter.cone(chest.add(back.scale(0.3)), back, 22f)
                        .count(22)
                        .speed(0.28f)
                        .scale(1.1f)
                        .lifetime(12)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 0.9f)
                        .count(12)
                        .speed(0.1f)
                        .scale(0.9f)
                        .lifetime(10)
                        .ramp(ramp))
                .heat(chest, 0.6f)
                .build();
    }

    /** One tick of the dash, from {@code from} (last tick's position) to {@code to}. */
    public static VfxSpec trail(Vec3 from, Vec3 to, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        double length = from.distanceTo(to);
        Vec3 a = from.add(0, 0.9, 0), z = to.add(0, 0.9, 0);
        if (length > 1e-3) {
            // The bender as a comet: a flame cone streaming back from the chest and a glow round it.
            Vec3 backDir = a.subtract(z);
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, z).axis(backDir).length((float) Math.min(2.4, 0.8 + length))
                    .radius(0.75f).lifetime(3).ramp(ramp).intensity(1.2f));
            b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, z).radius(0.45f).lifetime(3).ramp(ramp).intensity(0.8f));
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(a, z, 0.0, 3), 0.35f, 8, ramp, 1.6f));
            b.emitter(VfxSpec.Emitter.line(a, z)
                    .radius(0.25f)
                    .count(Math.min(24, 4 + (int) Math.round(length * 6)))
                    .speed(0.02f)
                    .scale(0.9f)
                    .lifetime(10)
                    .ramp(ramp));
        }
        b.heat(z, 0.35f);
        return b.build();
    }

    /**
     * The burst where the dash ends (a wall, a creature, or the end of its run): a compact flash and
     * ball of fire at the impact point, a few sparks, and a brief light puff of smoke (about 8 ticks).
     * Kept small so it never swallows the caster standing beside the point.
     */
    public static VfxSpec impact(Vec3 at, VfxRamp ramp) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.9f).lifetime(4).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, at).radius(0.55f).lifetime(5).ramp(ramp).intensity(1.1f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at.add(0, -0.8, 0)).axis(UP).radius(1.6f).length(0.5f)
                        .lifetime(6).ramp(ramp))
                .shake(at, 0.15f, 8f)
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f)
                        .count(10)
                        .speed(0.12f)
                        .scale(1.0f)
                        .lifetime(8)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).sprite(VfxSprite.SPARK.id())
                        .count(8)
                        .speed(0.3f)
                        .scale(0.9f)
                        .lifetime(8)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(at, 0.2f).sprite(VfxSprite.SMOKE.id())
                        .count(2)
                        .speed(0.03f)
                        .scale(0.8f)
                        .lifetime(8)
                        .ramp(VfxRamp.SMOKE)
                        .emissive(0.4f))
                .heat(at, 0.6f)
                .build();
    }

    /** The recoil blast at {@code chest}: jets thrown along {@code forward}, the caster goes the other way. */
    public static VfxSpec recoil(Vec3 chest, Vec3 forward, VfxRamp ramp) {
        Vec3 f = unit(forward);
        Vec3 at = chest.add(f.scale(0.5));
        return VfxSpec.builder()
                // The recoiling blast thrown forward (it hurls the bender back): a jet, a flash, a jolt.
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, at).axis(f).length(3.0f).radius(1.0f).lifetime(6).ramp(ramp)
                        .intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(1.3f).lifetime(4).ramp(ramp))
                .shake(at, 0.22f, 10f)
                .emitter(VfxSpec.Emitter.cone(at, f, 28f)
                        .count(24)
                        .speed(0.3f)
                        .scale(1.1f)
                        .lifetime(12)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, f, 40f)
                        .sprite(VfxSprite.SMOKE.id())
                        .count(6)
                        .speed(0.12f)
                        .scale(1.2f)
                        .lifetime(28)
                        .ramp(VfxRamp.SMOKE)
                        .emissive(0f))
                .heat(at, 0.7f)
                .build();
    }

    /** A puff of smoke at {@code at}: the cast had nothing to push. */
    public static VfxSpec fizzle(Vec3 at, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f)
                        .sprite(VfxSprite.SMOKE.id())
                        .count(6)
                        .speed(0.03f)
                        .lifetime(26)
                        .ramp(VfxRamp.SMOKE)
                        .emissive(0f))
                .build();
    }

    static Vec3 unit(Vec3 v) {
        double len = v.length();
        if (!Double.isFinite(len) || len < 1e-6) return new Vec3(0, 0, 1);
        return v.scale(1.0 / len);
    }
}
