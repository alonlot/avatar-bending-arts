package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The whole look of #6 Water Cloak in ONE place (re-skinnable by the VFX engine lane), on
 * {@link WaterVfx#SPRITE} with the WATER / ICE / VAPOR ramps.
 * <ul>
 *   <li>{@link #cloak}: the sustained body - each tendril is a HELD ribbon (the client reshapes it in
 *       place on every update, so the arms visibly weave and strike), thickened by droplets streaming
 *       along it and shedding drips; the reservoir across the shoulder blades churns. Frozen tips:
 *       bright ice ribbons with frost glittering at each tip.</li>
 *   <li>{@link #lash}: the splash (or ice shatter) where a tendril lands; {@link #swat}: a projectile
 *       batted out of the air.</li>
 *   <li>{@link #climb}: the cast - water climbing the back from the feet to the shoulders.</li>
 * </ul>
 */
public final class WaterCloakVfx {
    private WaterCloakVfx() {}

    public static VfxSpec cloak(Vec3 reservoir, float size, List<List<Vec3>> arms, boolean octopus, boolean ice) {
        VfxRamp ramp = ice ? VfxRamp.ICE : VfxRamp.WATER;
        // Frozen: thin cold strands ending in the renderer's ice spikes, not fat white loops that hide the head.
        float width = 0.14f;
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(drop(VfxSpec.Emitter.sphere(reservoir, 0.3f + 0.2f * size), VfxRamp.WATER)
                .count(8).speed(0.01f).scale(0.9f).lifetime(8).turbulence(0.05f));
        for (List<Vec3> arm : arms) {
            // Liquid arms are round opaque tubes drawn by the construct renderer (see WaterBodyRenderer.tendril);
            // only the frozen tips are ribbons here.
            if (ice) b.ribbon(new VfxSpec.Ribbon(arm, width, 4, ramp, 1.0f));
            Vec3 root = arm.get(0), tip = arm.get(arm.size() - 1), mid = arm.get(arm.size() / 2);
            if (!ice) {
                b.emitter(drop(VfxSpec.Emitter.line(root, mid), ramp).radius(0.08f)
                        .count(2).speed(0.005f).scale(1.6f).lifetime(5));
                b.emitter(drop(VfxSpec.Emitter.line(mid, tip), ramp).radius(0.06f)
                        .count(2).speed(0.005f).scale(1.2f).lifetime(5));
            }
            if (ice) {
                b.emitter(drop(VfxSpec.Emitter.sphere(tip, 0.12f), VfxRamp.ICE)
                        .count(1).speed(0.01f).scale(0.60f).lifetime(10).emissive(0.5f));
            } else {
                b.emitter(drop(VfxSpec.Emitter.cone(tip, new Vec3(0, -1, 0), 30f), VfxRamp.WATER)
                        .count(1).speed(0.05f).scale(0.80f).lifetime(14));
            }
        }
        return b.build();
    }

    /** Without its owner (should not last a tick): just the reservoir. */
    public static VfxSpec reservoir(Vec3 at, float size, boolean ice) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.3f + 0.2f * size), ice ? VfxRamp.ICE : VfxRamp.WATER)
                        .count(4).speed(0.02f).scale(0.8f).lifetime(10))
                .build();
    }

    public static VfxSpec climb(Vec3 feet, Vec3 shoulders) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.line(feet, shoulders), VfxRamp.WATER).radius(0.25f)
                        .count(40).speed(0.04f).scale(0.8f).lifetime(14).turbulence(0.04f))
                .emitter(drop(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), new Vec3(0, 1, 0), 0.7f), VfxRamp.WATER)
                        .count(20).speed(0.06f).scale(1.20f).lifetime(12))
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(feet, shoulders, 0.25, 6), 0.35f, 10, VfxRamp.WATER, 0.9f))
                .build();
    }

    public static VfxSpec lash(Vec3 at, boolean ice) {
        VfxRamp ramp = ice ? VfxRamp.ICE : VfxRamp.WATER;
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.2f), ramp)
                        .count(24).speed(0.18f).scale(ice ? 0.4f : 0.6f).lifetime(16).emissive(ice ? 0.35f : 0f))
                .emitter(drop(VfxSpec.Emitter.ring(at, new Vec3(0, 1, 0), 0.4f), ramp)
                        .count(14).speed(0.1f).scale(0.5f).lifetime(12))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.3f), VfxRamp.VAPOR)
                        .count(4).speed(0.02f).scale(3.0f).lifetime(18))
                .build();
    }

    public static VfxSpec swat(Vec3 at, boolean ice) {
        VfxRamp ramp = ice ? VfxRamp.ICE : VfxRamp.WATER;
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.15f), ramp)
                        .count(18).speed(0.22f).scale(0.45f).lifetime(12))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.25f), VfxRamp.VAPOR)
                        .count(6).speed(0.04f).scale(3.0f).lifetime(16))
                .build();
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }
}
