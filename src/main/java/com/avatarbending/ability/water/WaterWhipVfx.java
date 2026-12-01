package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterWhipRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole look of #3 Water Whip, as data in ONE place so the VFX engine lane can re-skin it.
 * Built on {@link WaterLook}: textured water ribbons, spray, glints and the crack.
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
            float taper = (float) (1.0 - 0.45 * f); // thick at the palm, thinner at the tip
            if (ice) {
                b.emitter(WaterLook.glints(VfxSpec.Emitter.line(path.get(i), path.get(i + 1)).radius(0.1f * h * taper),
                        1.4f).count(n(2 + h)).speed(0.03f).lifetime(12));
            } else {
                b.emitter(WaterLook.spray(VfxSpec.Emitter.line(path.get(i), path.get(i + 1)).radius(0.12f * h * taper),
                        VfxRamp.WATER, WaterLook.SPRAY_SCALE * 0.8f * taper)
                        .count(n(3 + 2 * h)).speed(0.03f).lifetime(10));
            }
        }
        // The body as one continuous textured ribbon (liquid part), and the frozen end as a bright crisp one.
        int split = frozenTip ? firstFrozenPoint(path.size()) : path.size();
        if (split >= 2) {
            b.ribbon(WaterLook.ribbon(path.subList(0, split), 0.3f + 0.14f * h, 14, WaterPhase.LIQUID, 1.2f));
        }
        if (frozenTip && path.size() - (split - 1) >= 2) {
            b.ribbon(WaterLook.ribbon(path.subList(Math.max(0, split - 1), path.size()), 0.22f + 0.1f * h, 22,
                    WaterPhase.ICE, 1.4f));
        }
        Vec3 tip = path.get(path.size() - 1);
        Vec3 heading = unit(tip.subtract(path.get(path.size() - 2)), new Vec3(0, 0, 1));
        WaterPhase tipPhase = frozenTip ? WaterPhase.ICE : WaterPhase.LIQUID;
        // The crack: a ring thrown across the line, spray and a burst on forward.
        WaterLook.crack(b, tip, heading, tipPhase, (h - 0.5f) / 2f);
        if (struck && !frozenTip) {
            b.emitter(WaterLook.spray(VfxSpec.Emitter.sphere(tip, 0.25f + 0.15f * h), VfxRamp.WATER,
                    WaterLook.SPRAY_SCALE * 1.2f).count(n(16 + 10 * h)).speed(0.2f).lifetime(20))
                    .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(tip, 0.4f), WaterLook.MIST_SCALE)
                            .count(5).speed(0.03f).lifetime(24));
        }
        if (frozenTip) {
            // Frost locking round the target, and the cold breath of it.
            b.emitter(WaterLook.glints(VfxSpec.Emitter.ring(tip, new Vec3(0, 1, 0), 0.7f), 1.5f)
                    .count(n(16)).speed(-0.03f).lifetime(18));
            b.emitter(WaterLook.chips(VfxSpec.Emitter.sphere(tip, 0.3f), WaterLook.CHIP_SCALE * 0.8f)
                    .count(n(10 + 4 * h)).speed(0.18f).lifetime(20));
            b.emitter(WaterLook.mist(VfxSpec.Emitter.sphere(tip, 0.5f), WaterLook.MIST_SCALE * 1.2f)
                    .count(n(8)).speed(0.03f).lifetime(28));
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
                .ribbon(WaterLook.ribbon(arc, 0.32f + 0.1f * h, 12, WaterPhase.LIQUID, 1.2f));
        for (int i = 0; i < arc.size() - 1; i += 2) {
            b.emitter(WaterLook.spray(VfxSpec.Emitter.line(arc.get(i), arc.get(i + 1)).radius(0.1f), VfxRamp.WATER, 1.8f)
                    .count(n(3 + h)).speed(0.03f).lifetime(10));
        }
        // The low stream: a thick flat ribbon skimming the ground, a spray wake every two blocks.
        Vec3 run = groundEnd.subtract(groundStart);
        double len = run.length();
        int pieces = Math.max(1, Math.min(10, (int) Math.ceil(len / 1.0)));
        List<Vec3> low = new ArrayList<>(pieces + 1);
        for (int i = 0; i <= pieces; i++) low.add(groundStart.add(run.scale(i / (double) pieces)));
        b.ribbon(WaterLook.ribbon(low, 0.65f + 0.2f * h, 14, WaterPhase.LIQUID, 1.2f));
        Vec3 dir = unit(run, new Vec3(0, 0, 1));
        for (int i = 0; i < pieces; i++) {
            b.emitter(WaterLook.spray(VfxSpec.Emitter.line(low.get(i), low.get(i + 1)).radius(0.2f), VfxRamp.WATER,
                    WaterLook.SPRAY_SCALE * 0.9f).count(n(4 + h)).speed(0.08f).lifetime(12));
            if (i % 2 == 1) {
                b.emitter(WaterLook.spray(VfxSpec.Emitter.cone(low.get(i), new Vec3(0, 1, 0).add(dir.scale(0.4)), 35f))
                        .count(n(5 + h)).speed(0.2f).lifetime(16));
            }
        }
        WaterLook.splash(b, groundEnd, new Vec3(0, 1, 0).add(dir.scale(-0.5)), 0.4f, false);
        return b.build();
    }

    /** The index of the first point in the frozen end. */
    static int firstFrozenPoint(int points) {
        for (int i = 0; i < points; i++) {
            if (WaterWhipRules.frozenAt(i / (double) (points - 1))) return i;
        }
        return points;
    }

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
