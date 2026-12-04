package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.IceSledRules;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The whole look of #9 Ice Sled in ONE place (re-skinnable by the VFX engine lane), on
 * {@link WaterVfx#SPRITE} with the ICE / WATER / VAPOR ramps.
 * <ul>
 *   <li>{@link #form}: the low skim - water swept up off the ground by the lead hand and frozen into
 *       the board.</li>
 *   <li>{@link #spray}: the wake - a rooster tail of spray and ice chips thrown up behind the running
 *       sled, sent every 2 ticks (bigger at speed).</li>
 *   <li>{@link #crash}: the board shattering.</li>
 *   <li>{@link #ramp}: a ramp or hooks freezing up a wall; {@link #step} and {@link #mist}: the
 *       mist-step pillar and the cold vapour trailing the bender's feet.</li>
 * </ul>
 */
public final class IceSledVfx {
    private IceSledVfx() {}

    public static VfxSpec form(Vec3 feet, Vec3 heading) {
        Vec3 d = unit(heading);
        Vec3 side = new Vec3(-d.z, 0, d.x);
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(feet.add(side.scale(-1)).add(d.scale(0.5)),
                        feet.add(side.scale(0.6)).add(d.scale(0.2)), 0.25, 6), 0.3f, 10, VfxRamp.WATER, 0.9f))
                .emitter(drop(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), new Vec3(0, 1, 0), 0.8f), VfxRamp.ICE)
                        .count(24).speed(-0.04f).scale(0.80f).lifetime(12).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(feet.add(0, 0.2, 0), 0.6f), VfxRamp.VAPOR)
                        .count(10).speed(0.03f).scale(3.6f).lifetime(20))
                .build();
    }

    public static VfxSpec spray(Vec3 at, Vec3 heading, double speed) {
        Vec3 d = unit(heading);
        Vec3 back = d.reverse().add(0, 0.9, 0);
        float s = (float) IceSledRules.sprayStrength(speed);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.cone(at.subtract(d.scale(0.5)).add(0, 0.1, 0), back, 25f), VfxRamp.WATER)
                        .count(IceSledRules.waterSprayCount(speed, 1)).speed(0.18f * s + 0.05f).scale(0.7f).lifetime(16))
                .emitter(drop(VfxSpec.Emitter.cone(at.subtract(d.scale(0.5)).add(0, 0.1, 0), back, 35f), VfxRamp.ICE)
                        .count(IceSledRules.chipSprayCount(speed, 1)).speed(0.15f * s + 0.04f).scale(0.45f).lifetime(14).emissive(0.3f))
                .emitter(drop(VfxSpec.Emitter.sphere(at.subtract(d.scale(0.8)), 0.4f), VfxRamp.VAPOR)
                        .count(2).speed(0.02f).scale(3.3f).lifetime(20))
                .build();
    }

    /**
     * The wake jet of a pushed boat (show: white foam on the dark sea behind a surging hull): the sled's spray at
     * {@link IceSledRules#BOAT_SPRAY_FACTOR} times the count, white ({@link VfxRamp#WATER_WHITE}, #ffffff at its
     * heart) instead of water blue and ice, thrown up and back from the stern in a tight cone; no vapour cloud.
     */
    public static VfxSpec boatJet(Vec3 boat, Vec3 heading, double speed) {
        Vec3 d = unit(heading);
        Vec3 back = d.reverse().add(0, 0.8, 0);
        Vec3 stern = boat.subtract(d.scale(IceSledRules.BOAT_STERN)).add(0, 0.55, 0);
        float s = (float) IceSledRules.sprayStrength(speed);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.cone(stern, back, 18f), VfxRamp.WATER_WHITE)
                        .count(IceSledRules.waterSprayCount(speed, IceSledRules.BOAT_SPRAY_FACTOR))
                        .speed(0.2f * s + 0.12f).scale(1.2f).lifetime(16))
                .emitter(drop(VfxSpec.Emitter.cone(stern, back, 28f), VfxRamp.WATER_WHITE)
                        .count(IceSledRules.chipSprayCount(speed, IceSledRules.BOAT_SPRAY_FACTOR))
                        .speed(0.16f * s + 0.08f).scale(0.85f).lifetime(14))
                // The body of the jet: big solid white blobs (the clean-splash shape), so it reads at a distance.
                .emitter(WaterLook.blob(VfxSpec.Emitter.cone(stern, back, 22f), 2.3f).ramp(VfxRamp.WATER_WHITE)
                        .count(5).speed(0.22f * s + 0.1f))
                .build();
    }

    /** The jet kicking in at the stern, and the clean splash again where the boat meets a wall. */
    public static VfxSpec boatBurst(Vec3 at, Vec3 normal, float power) {
        return WaterLook.cleanSplash(VfxSpec.builder(), at, normal, power, false).build();
    }

    public static VfxSpec crash(Vec3 at) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.4f), VfxRamp.ICE)
                        .count(36).speed(0.22f).scale(0.90f).lifetime(18).emissive(0.35f))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.5f), VfxRamp.VAPOR)
                        .count(10).speed(0.04f).scale(3.9f).lifetime(24))
                .build();
    }

    /** Ice freezing up a wall: a rising ribbon of water hardening into the steps, frost at each block. */
    public static VfxSpec ramp(Vec3 bottom, Vec3 top, List<Vec3> blocks) {
        VfxSpec.Builder b = VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(bottom, top, 0.4, 8), 0.3f, 12, VfxRamp.ICE, 1.3f));
        int shown = 0;
        for (Vec3 p : blocks) {
            if (shown++ >= 12) break;
            b.emitter(drop(VfxSpec.Emitter.sphere(p, 0.55f), VfxRamp.ICE)
                    .count(6).speed(0.04f).scale(0.70f).lifetime(14).emissive(0.4f));
        }
        return b.build();
    }

    public static VfxSpec step(Vec3 top) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(top, new Vec3(0, 1, 0), 0.5f), VfxRamp.ICE)
                        .count(12).speed(0.05f).scale(0.70f).lifetime(12).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.cone(top.subtract(0, 0.9, 0), new Vec3(0, -1, 0), 30f), VfxRamp.VAPOR)
                        .count(8).speed(0.04f).scale(3.9f).lifetime(24).turbulence(0.04f))
                .build();
    }

    public static VfxSpec mist(Vec3 feet) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(feet.add(0, 0.05, 0), new Vec3(0, 1, 0), 0.45f), VfxRamp.VAPOR)
                        .count(2).speed(0.02f).scale(3.3f).lifetime(20).turbulence(0.04f))
                .emitter(drop(VfxSpec.Emitter.sphere(feet, 0.3f), VfxRamp.ICE)
                        .count(1).speed(0.01f).scale(0.60f).lifetime(14).emissive(0.4f))
                .build();
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    private static Vec3 unit(Vec3 v) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return new Vec3(0, 0, 1);
        return new Vec3(v.x, 0, v.z).lengthSqr() < 1e-12 ? new Vec3(0, 0, 1) : new Vec3(v.x, 0, v.z).normalize();
    }
}
