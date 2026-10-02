package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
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

    private static final ResourceLocation LARGE_SMOKE = new ResourceLocation("minecraft", "large_smoke");
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private FlameChargeVfx() {}

    /** The dash's push-off at {@code feet}, moving along {@code dir} (any length; zero falls back to forward +Z). */
    public static VfxSpec launch(Vec3 feet, Vec3 dir, VfxRamp ramp) {
        Vec3 back = unit(dir).scale(-1);
        Vec3 chest = feet.add(0, 0.9, 0);
        return VfxSpec.builder()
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

    /** The burst where the dash ends (a wall, a creature, or the end of its run). */
    public static VfxSpec impact(Vec3 at, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 1.1f)
                        .count(28)
                        .speed(0.16f)
                        .scale(1.2f)
                        .lifetime(14)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(at, 0.5f)
                        .sprite(LARGE_SMOKE)
                        .count(6)
                        .speed(0.05f)
                        .lifetime(20)
                        .ramp(ramp))
                .heat(at, 0.9f)
                .build();
    }

    /** The recoil blast at {@code chest}: jets thrown along {@code forward}, the caster goes the other way. */
    public static VfxSpec recoil(Vec3 chest, Vec3 forward, VfxRamp ramp) {
        Vec3 f = unit(forward);
        Vec3 at = chest.add(f.scale(0.5));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, f, 28f)
                        .count(24)
                        .speed(0.3f)
                        .scale(1.1f)
                        .lifetime(12)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, f, 40f)
                        .sprite(LARGE_SMOKE)
                        .count(8)
                        .speed(0.12f)
                        .lifetime(20)
                        .ramp(ramp))
                .heat(at, 0.7f)
                .build();
    }

    /** A puff of smoke at {@code at}: the cast had nothing to push. */
    public static VfxSpec fizzle(Vec3 at, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f)
                        .sprite(LARGE_SMOKE)
                        .count(6)
                        .speed(0.03f)
                        .lifetime(20)
                        .ramp(ramp))
                .build();
    }

    static Vec3 unit(Vec3 v) {
        double len = v.length();
        if (!Double.isFinite(len) || len < 1e-6) return new Vec3(0, 0, 1);
        return v.scale(1.0 / len);
    }
}
