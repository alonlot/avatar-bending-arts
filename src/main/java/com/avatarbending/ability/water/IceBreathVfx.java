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
        float k = (float) Math.max(0.2, Math.min(2, range / 6.0));
        // Particles slow by friction 0.92 a tick, so a speed s carries about 12.5 s blocks: three
        // speeds fill the cone near, middle and far at once.
        VfxSpec.Builder b = VfxSpec.builder();
        float[] speeds = {0.07f, 0.15f, 0.26f, 0.4f};
        for (float sp : speeds) {
            b.emitter(drop(VfxSpec.Emitter.cone(mouth, d, half * 0.6f), VfxRamp.ICE)
                    .count(36).speed(sp * k).scale(3.2f).lifetime(22).turbulence(0.03f));
            b.emitter(drop(VfxSpec.Emitter.cone(mouth, d, half), VfxRamp.VAPOR)
                    .count(48).speed(sp * k).scale(5.0f).lifetime(28).turbulence(0.05f));
        }
        // The visible body of the exhale: streams of white breath fanning out along the cone.
        Vec3 side = new Vec3(-d.z, 0, d.x).lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : new Vec3(-d.z, 0, d.x).normalize();
        Vec3 up = side.cross(d).normalize();
        double spread = Math.tan(Math.toRadians(half * 0.7));
        double reach = 6 * k;
        double[][] fan = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0.7, 0.7}, {-0.7, -0.7}};
        for (int i = 0; i < fan.length; i++) {
            Vec3 dir = d.add(side.scale(fan[i][0] * spread)).add(up.scale(fan[i][1] * spread)).normalize();
            Vec3 end = mouth.add(dir.scale(reach));
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(mouth.add(dir.scale(0.3)), end, 0.15 * (i % 2 == 0 ? 1 : -1), 6),
                    i == 0 ? 0.7f : 0.45f, 14, i == 0 ? VfxRamp.ICE : VfxRamp.VAPOR, i == 0 ? 1.4f : 1.1f));
        }
        // Glittering ice crystals riding it out.
        b.emitter(drop(VfxSpec.Emitter.cone(mouth, d, half * 0.8f), VfxRamp.ICE)
                .count(48).speed(0.38f * k).scale(0.9f).lifetime(22).emissive(0.6f));
        return b.build();
    }

    /** A lighter pulse of the long exhale: white breath and a few crystals running out along the held direction. */
    public static VfxSpec exhale(Vec3 mouth, Vec3 look, double range) {
        Vec3 d = unit(look);
        float k = (float) Math.max(0.2, Math.min(2, range / 6.0));
        VfxSpec.Builder b = VfxSpec.builder();
        for (float sp : new float[]{0.12f, 0.24f, 0.38f}) {
            b.emitter(drop(VfxSpec.Emitter.cone(mouth, d, 14f), VfxRamp.VAPOR)
                    .count(30).speed(sp * k).scale(4.4f).lifetime(22).turbulence(0.04f));
        }
        b.emitter(drop(VfxSpec.Emitter.cone(mouth, d, 12f), VfxRamp.ICE)
                .count(24).speed(0.32f * k).scale(0.9f).lifetime(20).emissive(0.6f));
        return b.build();
    }

    /** How much of its body the cloud shows {@code age} ticks after it was blown: nothing until the breath arrives. */
    static float buildUp(int age) {
        return Math.max(0f, Math.min(1f, (age - 4) / 10f));
    }

    /** Hoar frost off one freshly frozen surface. */
    public static VfxSpec frostAt(Vec3 top) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(top, new Vec3(0, 1, 0), 0.45f), VfxRamp.ICE)
                        .count(10).speed(0.04f).scale(0.80f).lifetime(16).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(top, 0.4f), VfxRamp.VAPOR)
                        .count(5).speed(0.02f).scale(1.1f).lifetime(22).turbulence(0.04f))
                .build();
    }

    /** The deep inhale of the held breath: vapour pulled in to the mouth. */
    public static VfxSpec inhale(Vec3 mouth) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(mouth, 1.4f), VfxRamp.VAPOR)
                        .count(40).speed(-0.08f).scale(3f).lifetime(14).turbulence(0.02f))
                .build();
    }

    /**
     * The sustained body of a cloud, re-sent every 2 ticks (counts are per client tick, so small).
     * {@code age} turns the churn so the fog visibly rolls.
     */
    public static VfxSpec cloud(Vec3 centre, double radius, boolean steam, int age) {
        if (steam) return steamRising(centre, radius);
        float r = (float) Math.max(1, Math.min(6, radius));
        // A thin fog, and none of it until the exhale has reached it.
        float f = buildUp(age) * 0.35f;
        if (f <= 0f) return VfxSpec.builder().build();
        Vec3 c = centre.add(0, steam ? 0.2 * r : 0, 0);
        double spin = age * 0.15;
        Vec3 swirl = new Vec3(Math.cos(spin) * r * 0.5, 0.3, Math.sin(spin) * r * 0.5);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(c, r * 0.9f), VfxRamp.VAPOR)
                        .count(n((6 + 3f * r) * f)).speed(steam ? 0.03f : 0.012f).scale(6f + 0.8f * r)
                        .lifetime(40).turbulence(0.06f))
                .emitter(drop(VfxSpec.Emitter.ring(c.add(0, -0.4 * r, 0), new Vec3(0, 1, 0), r * 0.8f), VfxRamp.VAPOR)
                        .count(n((3 + 2 * r) * f)).speed(0.02f).scale(6.5f).lifetime(36).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.sphere(c, r * 0.6f), steam ? VfxRamp.VAPOR : VfxRamp.ICE)
                        .count(n((2 + r) * f)).speed(0.01f).scale(steam ? 7f : 4f).lifetime(30).turbulence(0.04f))
                .emitter(drop(VfxSpec.Emitter.sphere(c.add(swirl), r * 0.35f), VfxRamp.VAPOR)
                        .count(3).speed(0.03f).scale(5.5f).lifetime(30).turbulence(0.08f));
        // Slow swirls of fog rolling round the cloud: held ribbons, reshaped every update.
        for (int k = 0; k < (f > 0.3f ? 3 : 0); k++) {
            double a0 = spin * 0.6 + k * 2.094;
            java.util.List<Vec3> pts = new java.util.ArrayList<>();
            for (int j = 0; j < 7; j++) {
                double a = a0 + j * 0.5;
                double rr = r * (0.55 + 0.25 * Math.sin(j * 0.9 + k));
                pts.add(c.add(Math.cos(a) * rr, (j / 6.0 - 0.5) * r * (steam ? 1.4 : 0.8), Math.sin(a) * rr));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, Math.min(16f, 0.5f + 0.25f * r), 4, steam ? VfxRamp.VAPOR : VfxRamp.ICE,
                    steam ? 1.2f : 0.9f));
        }
        if (!steam) {
            b.emitter(drop(VfxSpec.Emitter.sphere(c, r * 0.85f), VfxRamp.ICE)
                    .count(n((3 + 1.2f * r) * f)).speed(0.01f).scale(0.8f).lifetime(20).emissive(0.6f));
        } else {
            b.emitter(drop(VfxSpec.Emitter.cone(c.add(0, -0.5 * r, 0), new Vec3(0, 1, 0), 35f), VfxRamp.VAPOR)
                    .count(n(2 + r)).speed(0.07f).scale(6f).lifetime(34).turbulence(0.04f));
        }
        return b.build();
    }

    /**
     * The steam screen's body: soft puffs welling up off the boiled water's surface (the cloud's centre sits a block
     * above it) and drifting up and out, two to three seconds each, so the steam stays at its source and above it
     * instead of filling the view. Small puffs only: no ribbons, no streak sprites, nothing big enough to cover a
     * viewer's camera.
     */
    static VfxSpec steamRising(Vec3 centre, double radius) {
        float r = (float) Math.max(1, Math.min(6, radius));
        Vec3 surface = centre.add(0, -0.95, 0);
        Vec3 up = new Vec3(0, 1, 0);
        float spread = Math.min(2.0f, 0.5f * r);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(surface, up, spread), VfxRamp.VAPOR)
                        .count(6).speed(0.04f).scale(3.2f).lifetime(56).turbulence(0.04f))
                .emitter(drop(VfxSpec.Emitter.ring(surface.add(0, 0.5, 0), up, spread * 0.6f), VfxRamp.VAPOR)
                        .count(6).speed(0.05f).scale(3.2f).lifetime(52).turbulence(0.04f))
                .emitter(drop(VfxSpec.Emitter.cone(surface, up, 28f), VfxRamp.VAPOR)
                        .count(6).speed(0.06f).scale(3.2f).lifetime(50).turbulence(0.045f))
                .emitter(drop(VfxSpec.Emitter.cone(surface, up, 40f), VfxRamp.VAPOR)
                        .count(6).speed(0.05f).scale(3.0f).lifetime(46).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.sphere(surface.add(0, 1.0, 0), spread), VfxRamp.VAPOR)
                        .count(6).speed(0.025f).scale(3.2f).lifetime(48).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.sphere(surface.add(0, 1.8, 0), spread * 0.8f), VfxRamp.VAPOR)
                        .count(5).speed(0.02f).scale(3.2f).lifetime(44).turbulence(0.05f))
                .build();
    }

    public static VfxSpec disperse(Vec3 centre, double radius, boolean steam) {
        float r = (float) Math.max(1, Math.min(6, radius));
        if (steam) {
            return VfxSpec.builder()
                    .emitter(drop(VfxSpec.Emitter.sphere(centre.add(0, -0.4, 0), Math.min(1.5f, 0.4f * r)), VfxRamp.VAPOR)
                            .count(8).speed(0.04f).scale(2.6f).lifetime(36).turbulence(0.05f))
                    .build();
        }
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(centre, r), VfxRamp.VAPOR)
                        .count(n(16 + 6 * r)).speed(0.06f).scale(6f).lifetime(34).turbulence(0.08f))
                .build();
    }

    /** A real source boiling into steam: a column of vapour and a ring of bubbles on its surface. */
    public static VfxSpec boil(Vec3 surface) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.cone(surface, new Vec3(0, 1, 0), 30f), VfxRamp.VAPOR)
                        .count(14).speed(0.08f).scale(2.6f).lifetime(44).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.ring(surface, new Vec3(0, 1, 0), 0.9f), VfxRamp.WATER)
                        .count(30).speed(0.11f).scale(0.9f).lifetime(14))
                .build();
    }

    /** Condensation: haze drawn in from all around to the cupped hands, beading into water. */
    public static VfxSpec condense(Vec3 hands) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 2.2f), VfxRamp.VAPOR)
                        .count(48).speed(-0.12f).scale(3.5f).lifetime(18).turbulence(0.02f))
                .emitter(drop(VfxSpec.Emitter.sphere(hands, 0.25f), VfxRamp.WATER)
                        .count(16).speed(0.02f).scale(1.20f).lifetime(20))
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
