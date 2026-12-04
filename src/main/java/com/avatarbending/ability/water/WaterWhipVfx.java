package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterWhipRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.MeshKind;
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
        return path(palm, tip, side, false);
    }

    /** {@link #path(Vec3, Vec3, Vec3)}; {@code overhead}: the primary lash's high arc over the caster's head. */
    public static List<Vec3> path(Vec3 palm, Vec3 tip, Vec3 side, boolean overhead) {
        return path(palm, tip, side, overhead, 1.0);
    }

    /**
     * {@link #path(Vec3, Vec3, Vec3, boolean)} drawn only up to {@code grown} (0..1) of its length: the rope
     * growing out of the hand, tip leading.
     */
    public static List<Vec3> path(Vec3 palm, Vec3 tip, Vec3 side, boolean overhead, double grown) {
        return path(palm, tip, side, overhead ? 1.0 : 0.0, grown);
    }

    /** {@link #path(Vec3, Vec3, Vec3, boolean, double)} with the overhead hump scaled by {@code humpScale}. */
    public static List<Vec3> path(Vec3 palm, Vec3 tip, Vec3 side, double humpScale, double grown) {
        double g = Math.max(0.05, Math.min(1.0, grown));
        Vec3 chord = tip.subtract(palm);
        double len = chord.length();
        Vec3 s = unit(side, new Vec3(1, 0, 0));
        Vec3 up = new Vec3(0, 1, 0);
        int n = WaterWhipRules.PATH_POINTS;
        List<Vec3> pts = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double f = g * i / (double) (n - 1);
            pts.add(palm.add(chord.scale(f))
                    .add(s.scale(WaterWhipRules.lateral(f, len)))
                    .add(up.scale(WaterWhipRules.lift(f, len, humpScale))));
        }
        return pts;
    }

    /**
     * The lash along {@code path}: a thin rope that thins toward the tip. {@code frozenTip}: the
     * partial ice whip (the far {@link WaterWhipRules#FROZEN_SHARE} is a white-blue ice segment
     * that grips the target). {@code heft} is the whip's weight (hold, held mass, moon): a heavy
     * whip is thicker, has a second strand twisting round it and a bigger crack; {@code struck}
     * adds the impact splash at the tip.
     */
    public static VfxSpec lash(List<Vec3> path, boolean frozenTip, float heft, boolean struck) {
        return lash(path, frozenTip, heft, struck, false);
    }

    /**
     * {@link #lash(List, boolean, float, boolean)}; {@code follow} draws only the rope (no crack, no
     * burst): the ice whip's end hauling the target back on the line, redrawn as it comes.
     */
    public static VfxSpec lash(List<Vec3> path, boolean frozenTip, float heft, boolean struck, boolean follow) {
        return lash(path, frozenTip, heft, struck, follow, 10);
    }

    /**
     * {@link #lash(List, boolean, float, boolean, boolean)} whose rope ribbons live {@code life} ticks: the travelling
     * tip redraws the rope every tick with a short life so only the current stretch shows (one clean shape).
     */
    public static VfxSpec lash(List<Vec3> path, boolean frozenTip, float heft, boolean struck, boolean follow, int life) {
        float h = clampHeft(heft);
        VfxSpec.Builder b = VfxSpec.builder();
        int segments = path.size() - 1;
        for (int i = 0; i < segments && !(follow && !frozenTip); i++) { // a travelling liquid rope is the ribbon only
            double f = (i + 0.5) / segments;
            boolean ice = frozenTip && WaterWhipRules.frozenAt(f);
            float taper = (float) (1.0 - 0.7 * f); // thick at the palm, thin at the tip
            if (ice) {
                b.emitter(WaterLook.glints(VfxSpec.Emitter.line(path.get(i), path.get(i + 1)).radius(0.08f * h),
                        1.3f).count(n(2 + h)).speed(0.03f).lifetime(12));
            } else {
                b.emitter(WaterLook.spray(VfxSpec.Emitter.line(path.get(i), path.get(i + 1)).radius(0.04f * h * taper),
                        VfxRamp.WATER, WaterLook.SPRAY_SCALE * 0.7f * taper)
                        .count(n(2 + h)).speed(0.03f).lifetime(10));
            }
        }
        // The rope: three ribbons, each thinner than the last, so it tapers from the palm to the tip.
        int split = frozenTip ? firstFrozenPoint(path.size()) : path.size();
        int last = path.size() - 1;
        // The show's lash is as thick as an upper arm (0.2-0.3 block); the ice whip's liquid stretch stays slim.
        float w = frozenTip ? 0.045f + 0.02f * h : (float) WaterWhipRules.ropeWidth(0, h);
        // Liquid rope: four ribbons from the root width down to the tip width; the ice whip's liquid stretch stays slim.
        float[] widths = frozenTip ? new float[] {w, w * 0.72f, w * 0.5f}
                : new float[] {w, (float) WaterWhipRules.ropeWidth(0.3, h), (float) WaterWhipRules.ropeWidth(0.6, h),
                        (float) WaterWhipRules.ropeWidth(0.9, h)};
        int chunks = widths.length;
        int third = Math.max(2, split / chunks);
        for (int k = 0; k < chunks; k++) {
            int from = k * third;
            if (from >= split - 1) break;
            int to = k == chunks - 1 ? split : Math.min(split, (k + 1) * third + 1);
            b.ribbon(WaterLook.ribbon(path.subList(from, to), widths[k], life, WaterPhase.LIQUID, 1.3f));
        }
        if (!frozenTip && !follow && path.size() > 4) {
            // A few white streaks riding the top of the opaque rope.
            int from = Math.max(1, path.size() / 5);
            int to = Math.min(last - 1, path.size() * 3 / 4);
            List<Vec3> streak = new ArrayList<>();
            for (int i = from; i <= to; i++) streak.add(path.get(i).add(0, w * 0.35 * (1.0 - 0.7 * i / (double) last), 0));
            if (streak.size() >= 2) b.ribbon(WaterLook.ribbon(streak, w * 0.2f, life, WaterPhase.ICE, 1.8f));
        }
        if (frozenTip && last - (split - 1) >= 1) {
            // The ice segment itself is a solid body: the client draws it as a chain of faceted ice crystals
            // ({@link com.avatarbending.entity.water.IceWhipConstruct}). Here only a thin cold core line (the
            // crystals' spine, so the rope is continuous) and a few glints.
            b.ribbon(WaterLook.ribbon(path.subList(Math.max(0, split - 1), path.size()), w * 0.3f, 10,
                    WaterPhase.ICE, 1.0f));
            b.emitter(WaterLook.glints(VfxSpec.Emitter.line(path.get(Math.max(0, split - 1)), path.get(last)).radius(0.12f),
                    1.0f).count(n(4)).speed(0.01f).lifetime(8));
        }
        if (h > 1.35f) {
            // A heavy whip: a second strand twisting round the first.
            List<Vec3> twist = new ArrayList<>(path.size());
            for (int i = 0; i < path.size(); i++) {
                Vec3 along = path.get(Math.min(last, i + 1)).subtract(path.get(Math.max(0, i - 1)));
                Vec3 side = unit(along.cross(new Vec3(0, 1, 0)), new Vec3(1, 0, 0));
                Vec3 up = unit(side.cross(along), new Vec3(0, 1, 0));
                double a = i * 1.1;
                double r = 0.16 * (1.0 - 0.6 * i / (double) last);
                twist.add(path.get(i).add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r)));
            }
            int cut = frozenTip ? split : path.size();
            b.ribbon(WaterLook.ribbon(twist.subList(0, cut), w * 0.55f, life, WaterPhase.LIQUID, 1.5f));
        }
        if (follow) {
            // The ice haul redraws only the rope; a liquid follow is the lash still growing out of the hand,
            // with its scythe hook on the travelling tip (a short-lived ribbon, so it moves with the tip).
            if (!frozenTip) hook(b, path, 0.17f, 2);
            return b.build();
        }
        if (!frozenTip) hook(b, path, 0.17f, 7);
        Vec3 tip = path.get(last);
        Vec3 heading = unit(tip.subtract(path.get(path.size() - 2)), new Vec3(0, 0, 1));
        WaterPhase tipPhase = frozenTip ? WaterPhase.ICE : WaterPhase.LIQUID;
        // The crack at the end of the rope: a ring thrown across the line, spray and a burst forward.
        if (!frozenTip) snap(b, path, heading, (h - 0.5f) / 2f);
        if (h > 1.35f) {
            // The water gathered in the hold lets go at the palm.
            Vec3 palm = path.get(0);
            b.emitter(WaterLook.spray(VfxSpec.Emitter.sphere(palm, 0.35f), VfxRamp.WATER, WaterLook.SPRAY_SCALE)
                    .count(n(14)).speed(0.12f).lifetime(14));
        }
        if (struck && !frozenTip) {
            b.emitter(WaterLook.spray(VfxSpec.Emitter.sphere(tip, 0.25f + 0.15f * h), VfxRamp.WATER,
                    WaterLook.SPRAY_SCALE * 1.2f).count(n(16 + 10 * h)).speed(0.2f).lifetime(20))
                    .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(tip, 0.4f), WaterLook.MIST_SCALE)
                            .count(5).speed(0.03f).lifetime(24));
        }
        if (frozenTip) {
            // Frost locking round the target: a quick flash and a ring of glints closing in. No mist or spray is
            // left hanging at the grip: the target is hauled away and the spot must not keep a cloud.
            b.mesh(VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.FLASH, tip).radius(0.5f).lifetime(4)
                    .ramp(VfxRamp.ICE));
            b.emitter(WaterLook.glints(VfxSpec.Emitter.ring(tip, new Vec3(0, 1, 0), 0.7f), 1.5f)
                    .count(n(12)).speed(-0.03f).lifetime(10));
            b.emitter(WaterLook.chips(VfxSpec.Emitter.sphere(tip, 0.3f), WaterLook.CHIP_SCALE * 0.8f)
                    .count(n(8)).speed(0.18f).lifetime(14));
        }
        return b.build();
    }

    /**
     * White spray and a little mist at the hook points of the flip's ropes: the water biting in under the target's
     * two sides as it lifts.
     */
    public static VfxSpec hookSpray(Vec3 first, Vec3 second, float heft) {
        float h = clampHeft(heft);
        VfxSpec.Builder b = VfxSpec.builder();
        for (Vec3 at : new Vec3[] {first, second}) {
            b.emitter(WaterLook.spray(VfxSpec.Emitter.sphere(at, 0.3f + 0.1f * h), VfxRamp.WATER, WaterLook.SPRAY_SCALE * 1.3f)
                    .count(n(14 + 6 * h)).speed(0.18f).lifetime(18));
            b.emitter(WaterLook.mist(VfxSpec.Emitter.sphere(at, 0.4f), WaterLook.MIST_SCALE).count(4).speed(0.03f).lifetime(20));
        }
        return b.build();
    }

    /**
     * The scythe hook on the tip of the lash: the last half block curls up and back on itself, a thick water
     * ribbon with a thin bright white leading edge. Lives {@code life} ticks.
     */
    static void hook(VfxSpec.Builder b, List<Vec3> path, float width, int life) {
        int last = path.size() - 1;
        Vec3 tip = path.get(last);
        Vec3 heading = unit(tip.subtract(path.get(last - 1)), new Vec3(0, 0, 1));
        Vec3 up = new Vec3(0, 1, 0);
        List<Vec3> pts = new ArrayList<>(9);
        List<Vec3> edge = new ArrayList<>(9);
        pts.add(path.get(last - 1));
        for (int i = 0; i <= 7; i++) {
            double a = Math.PI * 0.95 * i / 7.0;
            Vec3 p = tip.add(heading.scale(0.3 * Math.sin(a) - 0.1 * (1.0 - Math.cos(a))))
                    .add(up.scale(0.28 * (1.0 - Math.cos(a))));
            pts.add(p);
            edge.add(p.add(up.scale(width * 0.3)));
        }
        b.ribbon(WaterLook.ribbon(pts, width, life, WaterPhase.LIQUID, 1.3f));
        b.ribbon(WaterLook.ribbon(edge, width * 0.35f, life, WaterPhase.ICE, 2.6f));
    }

    /**
     * The crack of a lashed whip: the rope's last stretch snaps back on itself in a small tight
     * curl past the tip, a bright flash and a thin shock ring open at the very end, and a fine
     * spray flicks forward. Small on purpose: a crisp snap, not a splash.
     */
    static void snap(VfxSpec.Builder b, List<Vec3> path, Vec3 heading, float power) {
        int last = path.size() - 1;
        Vec3 tip = path.get(last);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 side = unit(heading.cross(up), new Vec3(1, 0, 0));
        Vec3 lift = unit(side.cross(heading), up);
        List<Vec3> curl = new ArrayList<>(9);
        curl.add(path.get(last - 1));
        for (int i = 0; i < 8; i++) {
            double f = i / 7.0;
            double a = f * 4.4;
            double r = 0.3 * (1.0 - 0.45 * f);
            curl.add(tip.add(heading.scale(0.1 + 0.35 * Math.sin(a * 0.5) + 0.12 * f))
                    .add(lift.scale(Math.sin(a) * r)).add(side.scale((1.0 - Math.cos(a)) * r * 0.6)));
        }
        b.ribbon(WaterLook.ribbon(curl, 0.15f, 10, WaterPhase.LIQUID, 2.0f));
        b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, tip).radius(0.75f + 0.35f * Math.max(0f, Math.min(1f, power))).lifetime(5)
                .ramp(VfxRamp.ICE).intensity(2.4f));
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, tip).axis(heading).radius(0.9f).length(0.2f).lifetime(5)
                .ramp(VfxRamp.WATER));
        b.emitter(WaterLook.glints(VfxSpec.Emitter.sphere(tip, 0.15f), 1.4f).count(14).speed(0.3f).lifetime(10));
        b.emitter(WaterLook.spray(VfxSpec.Emitter.cone(tip, heading, 25f), VfxRamp.WATER, WaterLook.SPRAY_SCALE)
                .count(12).speed(0.4f).lifetime(10));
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
        WaterLook.cleanSplash(b, groundEnd, new Vec3(0, 1, 0).add(dir.scale(-0.5)), 0.4f, false);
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
