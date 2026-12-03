package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

/**
 * The whole look of #7 Ice Spear in ONE place (re-skinnable by the VFX engine lane), on
 * {@link WaterVfx#SPRITE} with the WATER / ICE / VAPOR ramps. The spear and discs in flight are
 * {@code WaterProjectileConstruct}s ({@link WaterProjectileVfx} and the construct renderer).
 * <ul>
 *   <li>{@link #form}: the stream drawn along the front arm crystallising into the spike as the
 *       wrists split - a ribbon of water hardening to a bright ice line, frost puff.</li>
 *   <li>{@link #eruption}: an iceberg spire bursting up out of the water - a 1.5-wide fountain of water and
 *       ice shards thrown up past the tip, a spray ring on the surface, cold mist (the pointed cone itself is the
 *       {@code IceShardsConstruct} mesh).</li>
 *   <li>{@link #fan}: the discs leaving in a flat fan; {@link #anchor}: the anchor freezing onto a wall.</li>
 * </ul>
 */
public final class IceSpearVfx {
    private IceSpearVfx() {}

    public static VfxSpec form(Vec3 hands, Vec3 aim) {
        Vec3 d = unit(aim);
        Vec3 tip = hands.add(d.scale(1.6));
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(hands.subtract(d.scale(0.4)), tip, 0.08, 5), 0.12f, 8,
                        VfxRamp.ICE, 1.6f))
                .emitter(drop(VfxSpec.Emitter.line(hands, tip), VfxRamp.ICE).radius(0.05f)
                        .count(20).speed(0.02f).scale(0.35f).lifetime(10).emissive(0.5f))
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 0.3f), VfxRamp.VAPOR)
                        .count(8).speed(0.03f).scale(3.0f).lifetime(16))
                .build();
    }

    public static VfxSpec eruption(Vec3 base, int height) {
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 top = base.add(0, height + 1.2, 0);
        return VfxSpec.builder()
                // the fountain on the rise: a 1.5-wide column of water thrown up past the tip, falling back as spray
                .emitter(drop(VfxSpec.Emitter.line(base, base.add(0, 0.6, 0)), VfxRamp.WATER).radius(0.75f)
                        .count(70).speed(0.55f).scale(1.1f).lifetime(22).turbulence(0.04f))
                .emitter(drop(VfxSpec.Emitter.cone(base.add(0, 0.3, 0), up, 14f), VfxRamp.WATER)
                        .count(50).speed(0.7f).scale(0.9f).lifetime(24).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.cone(base, up, 18f), VfxRamp.ICE)
                        .count(32).speed(0.5f).scale(0.90f).lifetime(18).emissive(0.5f))
                .emitter(drop(VfxSpec.Emitter.line(base, top), VfxRamp.ICE).radius(0.9f)
                        .count(24).speed(0.08f).scale(0.5f).lifetime(14).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.ring(base.add(0, 0.1, 0), up, 1.6f), VfxRamp.WATER)
                        .count(40).speed(0.22f).scale(1.30f).lifetime(18))
                .emitter(drop(VfxSpec.Emitter.sphere(top, 0.7f), VfxRamp.VAPOR)
                        .count(10).speed(0.03f).scale(4.2f).lifetime(24).turbulence(0.05f))
                .build();
    }

    public static VfxSpec fan(Vec3 hands, Vec3 aim) {
        Vec3 d = unit(aim);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(hands, d, 0.4f), VfxRamp.ICE)
                        .count(10).speed(0.12f).scale(0.45f).lifetime(8).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 0.25f), VfxRamp.VAPOR)
                        .count(4).speed(0.03f).scale(2.2f).lifetime(12))
                .build();
    }

    public static VfxSpec anchor(Vec3 at, Vec3 from) {
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, at, 0.2, 6), 0.14f, 8, VfxRamp.ICE, 1.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.5f), VfxRamp.ICE)
                        .count(20).speed(0.06f).scale(0.80f).lifetime(14).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.5f), VfxRamp.VAPOR)
                        .count(6).speed(0.02f).scale(3.3f).lifetime(20))
                .build();
    }

    /** An iceberg spike called over dry ground: a ring of frost cracks and a cold puff, nothing more. */
    public static VfxSpec fizzle(Vec3 ground) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(ground.add(0, 0.05, 0), new Vec3(0, 1, 0), 0.9f), VfxRamp.ICE)
                        .count(24).speed(0.02f).scale(1.20f).lifetime(20).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(ground.add(0, 0.3, 0), 0.6f), VfxRamp.VAPOR)
                        .count(10).speed(0.03f).scale(3f).lifetime(22))
                .build();
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    private static Vec3 unit(Vec3 v) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return new Vec3(0, 0, 1);
        return v.normalize();
    }
}
