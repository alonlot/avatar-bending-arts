package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

/**
 * The whole look of #8 Ice Prison in ONE place (re-skinnable by the VFX engine lane), on
 * {@link WaterVfx#SPRITE} with the ICE / WATER / VAPOR ramps.
 * <ul>
 *   <li>{@link #creep}: the sustained head of creeping ice (or the ice line) - frost crystals and a
 *       low cold haze skittering along the ground; {@link #creepEnd} where it gives out.</li>
 *   <li>{@link #lock}: shackles snapping shut round the feet.</li>
 *   <li>{@link #envelop}: the dome / prison - a sphere of water wrapping the target, then the
 *       crystallising flash and frost as it seals.</li>
 *   <li>{@link #column}: an ice-line column twisting up out of the ground.</li>
 *   <li>{@link #sweep}: the low sweep at the bender's knee that lays the ice.</li>
 * </ul>
 */
public final class IcePrisonVfx {
    private IcePrisonVfx() {}

    public static VfxSpec creep(Vec3 at, Vec3 heading, boolean line) {
        Vec3 low = at.add(0, 0.08, 0);
        Vec3 back = heading.lengthSqr() < 1e-8 ? new Vec3(0, 0, -1) : heading.normalize().reverse();
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(low, line ? 0.5f : 0.35f), VfxRamp.ICE)
                        .count(line ? 3 : 4).speed(0.03f).scale(0.80f).lifetime(30).emissive(0.45f))
                .emitter(drop(VfxSpec.Emitter.ring(low, new Vec3(0, 1, 0), 0.45f), VfxRamp.ICE)
                        .count(3).speed(0.05f).scale(0.60f).lifetime(24).emissive(0.35f))
                .emitter(drop(VfxSpec.Emitter.cone(low, back.add(0, 0.3, 0), 40f), VfxRamp.VAPOR)
                        .count(2).speed(0.03f).scale(3.6f).lifetime(26).turbulence(0.04f))
                .build();
    }

    public static VfxSpec creepEnd(Vec3 at) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at.add(0, 0.1, 0), 0.4f), VfxRamp.ICE)
                        .count(16).speed(0.06f).scale(0.70f).lifetime(18).emissive(0.35f))
                .build();
    }

    public static VfxSpec lock(Vec3 feet) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(feet.add(0, 0.2, 0), new Vec3(0, 1, 0), 0.9f), VfxRamp.ICE)
                        .count(32).speed(-0.05f).scale(0.90f).lifetime(14).emissive(0.5f))
                .emitter(drop(VfxSpec.Emitter.sphere(feet.add(0, 0.4, 0), 0.6f), VfxRamp.ICE)
                        .count(20).speed(0.1f).scale(0.70f).lifetime(16).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(feet.add(0, 0.3, 0), 0.8f), VfxRamp.VAPOR)
                        .count(10).speed(0.03f).scale(3.9f).lifetime(26).turbulence(0.05f))
                .build();
    }

    /** Water wraps the target (a churning sphere) and the shell crystallises around it. */
    public static VfxSpec envelop(Vec3 centre, double radius) {
        float r = (float) Math.max(0.8, Math.min(4, radius));
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(centre, r), VfxRamp.WATER)
                        .count(60).speed(-0.04f).scale(0.8f).lifetime(14).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.ring(centre, new Vec3(0, 1, 0), r), VfxRamp.WATER)
                        .count(40).speed(0.02f).scale(1.40f).lifetime(12))
                .emitter(drop(VfxSpec.Emitter.sphere(centre.add(0, -r * 0.4, 0), r * 1.05f), VfxRamp.ICE)
                        .count(90).speed(0.05f).scale(1.0f).lifetime(26).emissive(0.8f))
                .emitter(drop(VfxSpec.Emitter.ring(centre.add(0, -r * 0.6, 0), new Vec3(0, 1, 0), r), VfxRamp.ICE)
                        .count(50).speed(0.12f).scale(1.1f).lifetime(14).emissive(0.9f))
                .emitter(drop(VfxSpec.Emitter.sphere(centre, r * 1.1f), VfxRamp.VAPOR)
                        .count(20).speed(0.03f).scale(4.8f).lifetime(30).turbulence(0.05f))
                .build();
    }

    /** The big frost flash when an encasement closes over the head: a crystal burst and a ring of frost around the body. */
    public static VfxSpec frostBurst(Vec3 centre, double height) {
        float h = (float) Math.max(0.8, Math.min(3, height));
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(centre, 0.5f), VfxRamp.ICE)
                        .count(70).speed(0.2f).scale(1.2f).lifetime(14).emissive(1.0f))
                .emitter(drop(VfxSpec.Emitter.ring(centre, new Vec3(0, 1, 0), 0.5f), VfxRamp.ICE)
                        .count(40).speed(0.18f).scale(1.0f).lifetime(12).emissive(0.9f))
                .emitter(drop(VfxSpec.Emitter.sphere(centre.add(0, h * 0.2, 0), 0.7f), VfxRamp.VAPOR)
                        .count(14).speed(0.05f).scale(4.5f).lifetime(22).turbulence(0.05f))
                .build();
    }

    /** Frost spraying off the rising edge of an encasement shell. */
    public static VfxSpec risingEdge(Vec3 at, double radius) {
        float r = (float) Math.max(0.3, radius);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(at, new Vec3(0, 1, 0), r), VfxRamp.ICE)
                        .count(10).speed(0.07f).scale(0.8f).lifetime(10).emissive(0.8f))
                .emitter(drop(VfxSpec.Emitter.sphere(at, r * 0.8f), VfxRamp.ICE)
                        .count(5).speed(0.05f).scale(0.6f).lifetime(8).emissive(0.6f))
                .build();
    }

    /** Water wraps the target before it freezes: three helix streams winding round it, droplets streaming along them. */
    public static VfxSpec waterWrap(Vec3 centre, double radius) {
        float r = (float) Math.max(1.0, Math.min(4, radius));
        VfxSpec.Builder b = VfxSpec.builder();
        for (int k = 0; k < 3; k++) {
            java.util.List<Vec3> pts = new java.util.ArrayList<>();
            for (int i = 0; i < 14; i++) {
                double t = i / 13.0, a = k * 2.094 + t * 7.5;
                pts.add(centre.add(Math.cos(a) * r * 0.85, -1.4 + t * 3.2, Math.sin(a) * r * 0.85));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, 0.55f, 12, VfxRamp.WATER, 1.1f));
        }
        b.emitter(drop(VfxSpec.Emitter.sphere(centre, r), VfxRamp.WATER)
                .count(110).speed(-0.03f).scale(1.4f).lifetime(12).turbulence(0.06f));
        return b.build();
    }

    /** The encasement's frost flash: a bright crystal burst at the feet and rings of frost rising up the body. */
    /** The caster of a joint freeze breaking out: the shared steam puff of a phase change, big (the ice boils off her). */
    public static VfxSpec breakOutSteam(Vec3 centre) {
        return PhaseChangeVfx.steamPuff(centre, 1f);
    }

    public static VfxSpec encaseFlash(Vec3 feet, double height) {
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(drop(VfxSpec.Emitter.sphere(feet.add(0, 0.3, 0), 0.5f), VfxRamp.ICE)
                .count(30).speed(0.12f).scale(1.0f).lifetime(10).emissive(0.9f));
        for (int k = 0; k < 4; k++) {
            b.emitter(drop(VfxSpec.Emitter.ring(feet.add(0, 0.2 + k * height / 4.0, 0), new Vec3(0, 1, 0), 0.7f), VfxRamp.ICE)
                    .count(18).speed(-0.04f).scale(0.9f).lifetime(6 + 2 * k).emissive(0.6f));
        }
        b.emitter(drop(VfxSpec.Emitter.sphere(feet.add(0, height * 0.5, 0), 0.8f), VfxRamp.VAPOR)
                .count(8).speed(0.03f).scale(3.5f).lifetime(18));
        return b.build();
    }

    public static VfxSpec column(Vec3 base, int height, int index) {
        Vec3 top = base.add(0, height, 0);
        double turn = index * 1.3;
        Vec3 twist = new Vec3(Math.cos(turn) * 0.45, 0, Math.sin(turn) * 0.45);
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(java.util.List.of(base.add(twist), base.add(0, height * 0.33, 0).subtract(twist),
                        base.add(0, height * 0.66, 0).add(twist), top.subtract(twist)), 0.2f, 10, VfxRamp.ICE, 1.4f))
                .emitter(drop(VfxSpec.Emitter.cone(base, new Vec3(0, 1, 0), 20f), VfxRamp.ICE)
                        .count(18).speed(0.3f).scale(0.80f).lifetime(12).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.ring(base.add(0, 0.1, 0), new Vec3(0, 1, 0), 0.7f), VfxRamp.ICE)
                        .count(12).speed(0.1f).scale(0.70f).lifetime(12))
                .emitter(drop(VfxSpec.Emitter.sphere(top, 0.5f), VfxRamp.VAPOR)
                        .count(6).speed(0.02f).scale(3.6f).lifetime(20))
                .build();
    }

    /** The low sweep across the knee: water skimming the ground out ahead of the bender. */
    public static VfxSpec sweep(Vec3 feet, Vec3 heading) {
        Vec3 d = heading.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : new Vec3(heading.x, 0, heading.z).normalize();
        Vec3 side = new Vec3(-d.z, 0, d.x);
        Vec3 from = feet.add(side.scale(-0.9)).add(d.scale(0.6)).add(0, 0.25, 0);
        Vec3 to = feet.add(side.scale(0.9)).add(d.scale(0.9)).add(0, 0.15, 0);
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.2, 6), 0.25f, 10, VfxRamp.WATER, 0.9f))
                .emitter(drop(VfxSpec.Emitter.cone(feet.add(d.scale(0.8)).add(0, 0.1, 0), d, 20f), VfxRamp.ICE)
                        .count(20).speed(0.3f).scale(0.70f).lifetime(14).emissive(0.35f))
                .build();
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }
}
