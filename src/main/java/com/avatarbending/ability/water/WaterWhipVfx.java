package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterWhipRules;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole look of #3 Water Whip, as data in ONE place so the VFX engine lane can re-skin it.
 * Built on {@link WaterVfx}'s droplet sprite and the WATER / ICE / VAPOR ramps.
 * <ul>
 *   <li>{@link #path}: the curved line of a whip (the ability's hit sweep uses the same points):
 *       it leaves the lead palm, bows out to the side the palm swept from and cracks on the aim
 *       line ({@link WaterWhipRules#lateral}).</li>
 *   <li>{@link #lash}: a dense, continuous ribbon of droplets along that curve - one line emitter
 *       per segment (the droplets run toward the tip) plus a water ribbon through every point,
 *       thickest at the palm and thinning to the tip - and the crack at the end: a ring of spray
 *       across the line, a burst and a forward cone. The partial ice whip draws its far end in the
 *       ICE ramp with frost sparkle and a frozen burst around the target.</li>
 *   <li>{@link #kick}: the D6 water kick - a high arc up off the foot, then a low stream racing
 *       along the ground with a spray wake and a splash where it ends.</li>
 * </ul>
 * Counts are one-shot (each emitter fires once), kept under {@link WaterVfx#MAX_BASE_COUNT}.
 */
public final class WaterWhipVfx {
    private WaterWhipVfx() {}

    /**
     * The whip's points from {@code palm} to {@code tip}, {@link WaterWhipRules#PATH_POINTS} of
     * them, bowing toward {@code side} (a horizontal unit vector: the side the palm swept from).
     */
    public static List<Vec3> path(Vec3 palm, Vec3 tip, Vec3 side) {
        Vec3 chord = tip.subtract(palm);
        double len = chord.length();
        Vec3 s = unit(side, new Vec3(1, 0, 0));
        Vec3 up = new Vec3(0, 1, 0);
        int n = WaterWhipRules.PATH_POINTS;
        List<Vec3> pts = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double f = i / (double) (n - 1);
            pts.add(palm.add(chord.scale(f))
                    .add(s.scale(WaterWhipRules.lateral(f, len)))
                    .add(up.scale(WaterWhipRules.lift(f, len))));
        }
        return pts;
    }

    /**
     * The lash along {@code path}. {@code frozenTip}: the partial ice whip (the far
     * {@link WaterWhipRules#FROZEN_SHARE} is ice). {@code heft} is the whip's weight (hold, held
     * mass, moon); {@code struck} adds the impact splash at the tip.
     */
    public static VfxSpec lash(List<Vec3> path, boolean frozenTip, float heft, boolean struck) {
        float h = clampHeft(heft);
        VfxSpec.Builder b = VfxSpec.builder();
        int segments = path.size() - 1;
        for (int i = 0; i < segments; i++) {
            double f = (i + 0.5) / segments;
            boolean ice = frozenTip && WaterWhipRules.frozenAt(f);
            VfxRamp ramp = ice ? VfxRamp.ICE : VfxRamp.WATER;
            float taper = (float) (1.0 - 0.55 * f); // thick at the palm, thin at the tip
            b.emitter(drop(VfxSpec.Emitter.line(path.get(i), path.get(i + 1)).radius(0.07f * h * taper), ramp)
                    .count(n(7 + 4 * h)).speed(0.03f).scale(px((0.55f + 0.25f * h) * taper))
                    .lifetime(ice ? 16 : 9).emissive(ice ? 0.35f : 0f));
        }
        // The body as one continuous ribbon (liquid part), and the frozen end as a bright thin one.
        int split = frozenTip ? firstFrozenPoint(path.size()) : path.size();
        if (split >= 2) {
            b.ribbon(new VfxSpec.Ribbon(path.subList(0, split), Math.min(16f, 0.3f + 0.18f * h), 12,
                    VfxRamp.WATER, 0.9f));
        }
        if (frozenTip && path.size() - (split - 1) >= 2) {
            b.ribbon(new VfxSpec.Ribbon(path.subList(Math.max(0, split - 1), path.size()),
                    Math.min(16f, 0.22f + 0.1f * h), 20, VfxRamp.ICE, 1.4f));
        }
        Vec3 tip = path.get(path.size() - 1);
        Vec3 heading = unit(tip.subtract(path.get(path.size() - 2)), new Vec3(0, 0, 1));
        VfxRamp tipRamp = frozenTip ? VfxRamp.ICE : VfxRamp.WATER;
        // The crack: a ring of spray thrown across the line, a burst, droplets flung on forward.
        b.emitter(drop(VfxSpec.Emitter.ring(tip, heading, 0.25f + 0.1f * h), tipRamp)
                .count(n(14 + 6 * h)).speed(0.18f).scale(px(0.45f)).lifetime(12));
        b.emitter(drop(VfxSpec.Emitter.cone(tip, heading, 30f), tipRamp)
                .count(n(10 + 6 * h)).speed(0.35f).scale(px(0.4f)).lifetime(12));
        if (struck || frozenTip) {
            b.emitter(drop(VfxSpec.Emitter.sphere(tip, 0.2f + 0.15f * h), tipRamp)
                    .count(n(18 + 10 * h)).speed(0.16f).scale(px(0.6f)).lifetime(18)
                    .emissive(frozenTip ? 0.35f : 0f));
        }
        if (frozenTip) {
            // Frost locking round the target, and the cold breath of it.
            b.emitter(drop(VfxSpec.Emitter.ring(tip, new Vec3(0, 1, 0), 0.6f), VfxRamp.ICE)
                    .count(n(16)).speed(-0.02f).scale(px(0.5f)).lifetime(24).emissive(0.4f));
            b.emitter(drop(VfxSpec.Emitter.sphere(tip, 0.5f), VfxRamp.VAPOR)
                    .count(n(8)).speed(0.02f).scale(px(1.1f)).lifetime(26).turbulence(0.06f));
        }
        return b.build();
    }

    /**
     * The water kick (D6): {@code foot} kicks up through an arc of height
     * {@link WaterWhipRules#KICK_ARC_HEIGHT}, and the water drops into a low stream from
     * {@code groundStart} to {@code groundEnd}.
     */
    public static VfxSpec kick(Vec3 foot, Vec3 groundStart, Vec3 groundEnd, float heft) {
        float h = clampHeft(heft);
        List<Vec3> arc = VfxSpec.Ribbon.arc(foot, groundStart, WaterWhipRules.KICK_ARC_HEIGHT, 8);
        VfxSpec.Builder b = VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(arc, Math.min(16f, 0.32f + 0.12f * h), 10, VfxRamp.WATER, 0.9f));
        for (int i = 0; i < arc.size() - 1; i++) {
            b.emitter(drop(VfxSpec.Emitter.line(arc.get(i), arc.get(i + 1)).radius(0.08f), VfxRamp.WATER)
                    .count(n(5 + 2 * h)).speed(0.03f).scale(px(0.5f)).lifetime(9));
        }
        // The low stream: a flat ribbon skimming the ground, dense droplets, a spray wake every two blocks.
        Vec3 run = groundEnd.subtract(groundStart);
        double len = run.length();
        int pieces = Math.max(1, Math.min(10, (int) Math.ceil(len / 1.0)));
        List<Vec3> low = new ArrayList<>(pieces + 1);
        for (int i = 0; i <= pieces; i++) low.add(groundStart.add(run.scale(i / (double) pieces)));
        b.ribbon(new VfxSpec.Ribbon(low, Math.min(16f, 0.55f + 0.2f * h), 12, VfxRamp.WATER, 0.85f));
        Vec3 dir = unit(run, new Vec3(0, 0, 1));
        for (int i = 0; i < pieces; i++) {
            b.emitter(drop(VfxSpec.Emitter.line(low.get(i), low.get(i + 1)).radius(0.18f), VfxRamp.WATER)
                    .count(n(8 + 3 * h)).speed(0.08f).scale(px(0.6f)).lifetime(10));
            if (i % 2 == 1) {
                b.emitter(drop(VfxSpec.Emitter.cone(low.get(i), new Vec3(0, 1, 0).add(dir.scale(0.4)), 35f),
                        VfxRamp.WATER).count(n(6 + 2 * h)).speed(0.2f).scale(px(0.45f)).lifetime(14));
            }
        }
        b.emitter(drop(VfxSpec.Emitter.cone(groundEnd, new Vec3(0, 1, 0).add(dir.scale(0.6)), 50f), VfxRamp.WATER)
                .count(n(16 + 6 * h)).speed(0.28f).scale(px(0.55f)).lifetime(18));
        b.emitter(drop(VfxSpec.Emitter.sphere(groundEnd, 0.3f), VfxRamp.VAPOR)
                .count(n(4)).speed(0.02f).scale(px(1f)).lifetime(20).turbulence(0.05f));
        return b.build();
    }

    /** The index of the first point in the frozen end. */
    static int firstFrozenPoint(int points) {
        for (int i = 0; i < points; i++) {
            if (WaterWhipRules.frozenAt(i / (double) (points - 1))) return i;
        }
        return points;
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    /**
     * The droplet sprite's quad is 0.22 x scale blocks ({@code WaterDropParticle}), so the sizes
     * written in this class (tuned as fractions of a drop) are multiplied up to read at fighting
     * distance - a lash or a ward must be visible from ten blocks, not only up close.
     */
    private static final float DROP_SCALE = 2.6f;

    private static float px(float scale) { return Math.max(0f, Math.min(64f, scale * DROP_SCALE)); }

    private static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }

    private static float clampHeft(float heft) {
        return Float.isFinite(heft) ? Math.max(0.5f, Math.min(2.5f, heft)) : 1f;
    }

    private static Vec3 unit(Vec3 v, Vec3 fallback) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return fallback;
        return v.normalize();
    }
}
