package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

/**
 * The whole look of #10 Ice Breath in ONE place (re-skinnable by the VFX engine lane), on
 * {@link WaterVfx#SPRITE} with the ICE / VAPOR ramps.
 * <ul>
 *   <li>{@link #breath}: a long white exhale from the mouth - a dense core cone of freezing vapour,
 *       a wider soft mist envelope and glittering ice crystals that ride it out to the range.</li>
 *   <li>{@link #frostAt}: hoar frost bursting off a water surface the breath froze.</li>
 *   <li>{@link #cloud}: the sustained body of a mist or steam cloud (dense, slowly churning fog;
 *       the mist glitters with ice, the steam is warm white and billows upward);
 *       {@link #disperse} when it ends.</li>
 *   <li>{@link #boil}: a source boiling off into steam (the R screen); {@link #condense}: vapour
 *       pulled in out of the air to the hands (shift).</li>
 * </ul>
 */
public final class IceBreathVfx {
    private IceBreathVfx() {}

    public static VfxSpec breath(Vec3 mouth, Vec3 look, double range, double halfAngle) {
        Vec3 d = unit(look);
        float half = (float) Math.max(5, Math.min(60, halfAngle));
        float r = (float) Math.max(1, Math.min(12, range));
        return VfxSpec.builder()
                // The dense core: fast, narrow, white.
                .emitter(drop(VfxSpec.Emitter.cone(mouth, d, half * 0.55f), VfxRamp.VAPOR)
                        .count(48).speed(0.32f * r / 6f).scale(1.3f).lifetime(20).turbulence(0.03f))
                // The soft envelope that fills the whole cone.
                .emitter(drop(VfxSpec.Emitter.cone(mouth, d, half), VfxRamp.VAPOR)
                        .count(40).speed(0.22f * r / 6f).scale(1.9f).lifetime(26).turbulence(0.06f))
                // Ice crystals glittering in it.
                .emitter(drop(VfxSpec.Emitter.cone(mouth, d, half * 0.8f), VfxRamp.ICE)
                        .count(36).speed(0.3f * r / 6f).scale(0.35f).lifetime(22).emissive(0.5f))
                .build();
    }

    /** Hoar frost off one freshly frozen surface. */
    public static VfxSpec frostAt(Vec3 top) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(top, new Vec3(0, 1, 0), 0.45f), VfxRamp.ICE)
                        .count(10).speed(0.04f).scale(0.4f).lifetime(16).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(top, 0.4f), VfxRamp.VAPOR)
                        .count(5).speed(0.02f).scale(1.1f).lifetime(22).turbulence(0.04f))
                .build();
    }

    /** The deep inhale of the held breath: vapour pulled in to the mouth. */
    public static VfxSpec inhale(Vec3 mouth) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(mouth, 1.4f), VfxRamp.VAPOR)
                        .count(30).speed(-0.08f).scale(0.8f).lifetime(14).turbulence(0.02f))
                .build();
    }

    /**
     * The sustained body of a cloud, re-sent every 2 ticks (counts are per client tick, so small).
     * {@code age} turns the churn so the fog visibly rolls.
     */
    public static VfxSpec cloud(Vec3 centre, double radius, boolean steam, int age) {
        float r = (float) Math.max(1, Math.min(6, radius));
        Vec3 c = centre.add(0, steam ? 0.2 * r : 0, 0);
        double spin = age * 0.15;
        Vec3 swirl = new Vec3(Math.cos(spin) * r * 0.5, 0.3, Math.sin(spin) * r * 0.5);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(c, r * 0.9f), VfxRamp.VAPOR)
                        .count(n(3 + 1.6f * r)).speed(steam ? 0.03f : 0.012f).scale(2.2f + 0.3f * r)
                        .lifetime(34).turbulence(0.06f))
                .emitter(drop(VfxSpec.Emitter.ring(c.add(0, -0.4 * r, 0), new Vec3(0, 1, 0), r * 0.8f), VfxRamp.VAPOR)
                        .count(n(2 + r)).speed(0.02f).scale(2.6f).lifetime(30).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.sphere(c.add(swirl), r * 0.35f), VfxRamp.VAPOR)
                        .count(2).speed(0.03f).scale(2.0f).lifetime(28).turbulence(0.08f));
        if (!steam) {
            b.emitter(drop(VfxSpec.Emitter.sphere(c, r * 0.85f), VfxRamp.ICE)
                    .count(n(2 + 0.8f * r)).speed(0.01f).scale(0.3f).lifetime(20).emissive(0.55f));
        } else {
            b.emitter(drop(VfxSpec.Emitter.cone(c.add(0, -0.5 * r, 0), new Vec3(0, 1, 0), 35f), VfxRamp.VAPOR)
                    .count(n(1 + 0.5f * r)).speed(0.07f).scale(2.4f).lifetime(30).turbulence(0.04f));
        }
        return b.build();
    }

    public static VfxSpec disperse(Vec3 centre, double radius, boolean steam) {
        float r = (float) Math.max(1, Math.min(6, radius));
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(centre, r), VfxRamp.VAPOR)
                        .count(n(10 + 4 * r)).speed(0.06f).scale(2f).lifetime(30).turbulence(0.08f))
                .build();
    }

    /** A real source boiling into steam: a column of vapour and a ring of bubbles on its surface. */
    public static VfxSpec boil(Vec3 surface) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.cone(surface, new Vec3(0, 1, 0), 25f), VfxRamp.VAPOR)
                        .count(36).speed(0.18f).scale(2.2f).lifetime(30).turbulence(0.06f))
                .emitter(drop(VfxSpec.Emitter.ring(surface, new Vec3(0, 1, 0), 0.45f), VfxRamp.WATER)
                        .count(16).speed(0.09f).scale(0.4f).lifetime(10))
                .build();
    }

    /** Condensation: haze drawn in from all around to the cupped hands, beading into water. */
    public static VfxSpec condense(Vec3 hands) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 2.2f), VfxRamp.VAPOR)
                        .count(40).speed(-0.12f).scale(1.1f).lifetime(18).turbulence(0.02f))
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 0.25f), VfxRamp.WATER)
                        .count(16).speed(0.02f).scale(0.6f).lifetime(20))
                .build();
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    private static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }

    private static Vec3 unit(Vec3 v) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return new Vec3(0, 0, 1);
        return v.normalize();
    }
}
