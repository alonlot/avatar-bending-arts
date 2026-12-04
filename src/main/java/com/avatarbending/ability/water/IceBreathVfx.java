package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.CondensationRules;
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
        for (int i = 0; i < 3; i++) {
            Vec3 dir = d.add(side.scale(fan[i][0] * spread)).add(up.scale(fan[i][1] * spread)).normalize();
            Vec3 end = mouth.add(dir.scale(reach));
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(mouth.add(dir.scale(0.3)), end, 0.15 * (i % 2 == 0 ? 1 : -1), 6),
                    i == 0 ? 0.45f : 0.3f, 12, i == 0 ? VfxRamp.ICE : VfxRamp.VAPOR, i == 0 ? 1.4f : 1.1f));
        }
        // Glittering ice crystals riding it out.
        b.emitter(drop(VfxSpec.Emitter.cone(mouth, d, half * 0.8f), VfxRamp.ICE)
                .count(24).speed(0.38f * k).scale(0.9f).lifetime(22).emissive(0.6f));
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
        // A thin, soft frosty mist, and none of it until the exhale has reached it. Round puffs only (the same soft
        // sprite the steam uses): no ribbons, no streak or shard sprites, so the targets show through.
        float f = buildUp(age);
        if (f <= 0f) return VfxSpec.builder().build();
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 low = centre.add(0, -0.6, 0);
        float spread = Math.min(2.2f, 0.55f * r);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(low, up, spread), VfxRamp.VAPOR)
                        .count(n(2 * f + 1)).speed(0.02f).scale(3.0f).lifetime(44).turbulence(0.04f))
                .emitter(drop(VfxSpec.Emitter.sphere(centre.add(0, 0.3, 0), spread), VfxRamp.VAPOR)
                        .count(n(2 * f + 1)).speed(0.015f).scale(3.2f).lifetime(48).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.sphere(centre.add(0, 1.0, 0), spread * 0.8f), VfxRamp.VAPOR)
                        .count(n(2 * f)).speed(0.015f).scale(3.0f).lifetime(40).turbulence(0.05f))
                // Frost sparkle drifting in the mist.
                .emitter(drop(VfxSpec.Emitter.sphere(centre, spread), VfxRamp.ICE)
                        .count(n(4 * f)).speed(0.01f).scale(0.5f).lifetime(24).emissive(0.6f))
                .build();
    }

    /**
     * Frost settling on one body standing in the freezing mist: a glitter of rime round it and a frost mark on the
     * ground under its feet. Played a few times while the cloud lasts.
     */
    public static VfxSpec frostOn(Vec3 feet, double height, double width) {
        float h = (float) Math.max(0.5, Math.min(3, height));
        float w = (float) Math.max(0.3, Math.min(1.5, width));
        Vec3 mid = feet.add(0, h * 0.5, 0);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(mid, Math.max(w, h * 0.45f)), VfxRamp.ICE)
                        .count(16).speed(0.005f).scale(0.5f).lifetime(30).emissive(0.6f))
                .emitter(drop(VfxSpec.Emitter.ring(feet.add(0, 0.05, 0), new Vec3(0, 1, 0), w * 1.2f), VfxRamp.VAPOR)
                        .count(4).speed(0.02f).scale(2.6f).lifetime(34).turbulence(0.04f))
                .decal(feet.add(0, 0.02, 0), new Vec3(0, 1, 0), Math.max(0.8f, w * 1.6f),
                        com.avatarbending.primitive.DecalKind.FROST, 200)
                .build();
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

    /** Fog-bank sprites: ~13 blocks across once grown (a handful hide a whole harbour). */
    static final float FOG_SPRITE_SCALE = 18f;
    /** Fog-bank puff life (ticks): long, so a few sprites per second hold the bank. */
    static final int FOG_PUFF_LIFE = 100;
    /** Heights above the water surface of the fog's three layers (blocks): a bank some 3-8 blocks tall. */
    static final double[] FOG_LAYERS = {1.2, 2.8, 4.4};
    /** Ring radii as fractions of the fog radius. */
    static final double[] FOG_RINGS = {0.25, 0.5, 0.75, 1.0};

    /**
     * The fog bank (steam next to a big water body): a few very large soft puffs, dense grey-white with alpha 0.8
     * ({@link VfxRamp#VAPOR_FOG}), in three layers of four rings. For the first
     * {@value com.avatarbending.core.water.CondensationRules#FOG_ROLL_TICKS} ticks every ring runs and the rings
     * grow from the middle to the full radius, so the fog rolls outward; after that one ring in three feeds a puff per
     * update, which keeps the bank thick with about five new sprites a tick. No ribbons, no streaks.
     */
    public static VfxSpec fogBank(Vec3 centre, double radius, int age) {
        double r = Math.max(CondensationRules.STEAM_MAX_RADIUS, Math.min(CondensationRules.FOG_MAX_RADIUS, radius));
        double roll = CondensationRules.fogRoll(age);
        boolean rolling = age < CondensationRules.FOG_ROLL_TICKS + 4;
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 surface = centre.add(0, -1.0, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        int j = 0;
        for (double layer : FOG_LAYERS) {
            for (double frac : FOG_RINGS) {
                boolean active = rolling || ((age / 2) + j) % 3 == 0;
                j++;
                if (!active) continue;
                float ringR = (float) Math.max(0.5, r * frac * roll);
                b.emitter(drop(VfxSpec.Emitter.ring(surface.add(0, layer, 0), up, ringR), VfxRamp.VAPOR_FOG)
                        .count(frac >= 0.75 ? 2 : 1).speed(0.03f).scale(FOG_SPRITE_SCALE)
                        .lifetime(FOG_PUFF_LIFE).turbulence(0.01f));
            }
        }
        return b.build();
    }

    /** The fog bank thinning out at its end: a few puffs, no new wall. */
    public static VfxSpec fogDisperse(Vec3 centre, double radius) {
        float r = (float) Math.max(CondensationRules.STEAM_MAX_RADIUS, Math.min(CondensationRules.FOG_MAX_RADIUS, radius));
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(centre.add(0, 0.5, 0), new Vec3(0, 1, 0), r * 0.6f), VfxRamp.VAPOR)
                        .count(8).speed(0.02f).scale(6f).lifetime(40).turbulence(0.04f))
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
