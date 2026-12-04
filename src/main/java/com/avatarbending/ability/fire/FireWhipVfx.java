package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The look of Fire Whip as data (Plan 1D Task 10); builds {@link VfxSpec}s only, nothing here
 * touches a renderer or the client (Plan 1B amendment D: Fire Whip sends its own ribbon control
 * points, and amendment E: the ribbon's brightest point is its tip, which is fine now that every
 * ribbon is its own draw batch).
 *
 * <ul>
 *   <li>{@link #cast}: a small flare at the shoulder. Played from the PLAYER emitter at cast time,
 *       so it is the cast start (R29) that carries the release clip; the lash itself comes from
 *       the construct.</li>
 *   <li>{@link #lash}: the lash(es) as an ANCHORED sustained effect on the whip construct (every
 *       offset is relative to the construct, which sits at the shoulder): one ribbon through each
 *       lash's own curve - the very polyline the hit test uses - with embers shed along it, a hot
 *       core at the tip and held heat. Re-sent every tick while the lash unfurls and while it
 *       drags a creature in, so it grows and follows.</li>
 *   <li>{@link #crack}: a one-shot burst at each tip the instant the lash is fully extended - the
 *       "crack" of the whip.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}). {@code power} is 0-1 (clamped, NaN as 0): the charge of
 * an L lash, which makes it thicker and denser.
 */
public final class FireWhipVfx {

    private static final int RIBBON_LIFE_TICKS = 6;
    private static final int EMBER_LIFE_TICKS = 8;
    private static final int CRACK_LIFE_TICKS = 6;
    /** Arc point indices (of {@link FireWhipCurve#ARC_POINTS}) that shed embers, besides the tip. */
    private static final int[] EMBER_POINTS = {2, 5};
    /** Points of the licks ribbon (the client splines through them). */
    private static final int LICK_POINTS = 17;

    /** The lash is drawn this much thicker than its hit width: a rope of fire, not a wire. */
    static final float LASH_THICKNESS = 2.4f;
    /** The outer, dark layer of the rope is this much wider than its body (a hard-edged band, no halo; fight feel 1.7), the licks this much narrower. */
    static final float OUTER_WIDTH = 1.2f, LICK_WIDTH = 0.5f;
    /** A barrage lash's outer layer: only a little wider than its body. */
    static final float SLIM_OUTER_WIDTH = 1.1f;
    /** The hot core is a quarter of the body's width. */
    static final float CORE_WIDTH = 0.25f;

    private FireWhipVfx() {}

    public static VfxSpec cast(Vec3 shoulder, Vec3 forward, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        FireLook.windup(b, shoulder, ramp, 0.5f);
        return b
                .emitter(VfxSpec.Emitter.sphere(shoulder, 0.15f).sprite(VfxSprite.EMBER.id())
                        .count(5)
                        .speed(0.05f)
                        .scale(0.9f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(shoulder, forward, 20f).sprite(VfxSprite.SPARK.id())
                        .count(4)
                        .speed(0.2f)
                        .scale(0.9f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .heat(shoulder, 0.3f)
                .build();
    }

    /**
     * The lash(es) drawn along {@code arcs} (world-space polylines from the shoulder out, each at
     * least 2 points), as offsets from {@code origin} (the construct's position), fully unfurled.
     *
     * @param width ribbon width in blocks (before the {@code power} thickening)
     */
    public static VfxSpec lash(Vec3 origin, List<double[][]> arcs, VfxRamp ramp, float power, float width) {
        return lash(origin, arcs, ramp, power, width, 1.0);
    }

    /**
     * As {@link #lash(Vec3, List, VfxRamp, float, float)}, drawn {@code fraction} (0-1) of the way
     * through its unfurl. Each lash is a ROPE of three ribbons: the body (first; exactly the lash's
     * curve through the tip), a wider, darker outer layer that starts a little behind the hand so
     * the rope is thick from the fist on, and a thinner licks ribbon that wobbles around the body
     * like flame tongues. The hot yellow-white core is the renderer's narrow inner layer.
     */
    public static VfxSpec lash(Vec3 origin, List<double[][]> arcs, VfxRamp ramp, float power, float width,
                               double fraction) {
        double[] fractions = new double[arcs.size()];
        java.util.Arrays.fill(fractions, fraction);
        return lash(origin, arcs, ramp, power, width, fractions, arcs.size() > 1);
    }

    /**
     * As above with a fraction per lash (a staggered barrage has lashes at different stages of their
     * unfurl). {@code slim}: a barrage lash, whose outer layer is only a little wider than the body and
     * no brighter, so several lashes read as distinct ropes with the target visible between them
     * instead of one haze.
     */
    public static VfxSpec lash(Vec3 origin, List<double[][]> arcs, VfxRamp ramp, float power, float width,
                               double[] fractions, boolean slim) {
        float p = clamp(power);
        VfxSpec.Builder spec = VfxSpec.builder();
        Vec3 mid = null;
        int lashIndex = 0;
        for (double[][] arc : arcs) {
            List<Vec3> points = new ArrayList<>(arc.length);
            for (double[] pt : FireWhipGeometry.swingArc(arc, fractions[lashIndex], slim)) {
                points.add(new Vec3(pt[0] - origin.x, pt[1] - origin.y, pt[2] - origin.z));
            }
            float body = (width + p * 0.15f) * LASH_THICKNESS;
            boolean blue = ramp == VfxRamp.BLUE_FIRE;
            // Saturated orange body, a solid deep red-orange outer layer, red-orange licks and a thin hot
            // core on the first two thirds (blue fire keeps its own ramp for every layer).
            spec.ribbon(new VfxSpec.Ribbon(points, body, RIBBON_LIFE_TICKS, blue ? ramp : VfxRamp.WHIP_BODY, 1.0f));
            spec.ribbon(new VfxSpec.Ribbon(withLeadIn(points), Math.min(16f, body * (slim ? SLIM_OUTER_WIDTH : OUTER_WIDTH)), RIBBON_LIFE_TICKS,
                    blue ? ramp : VfxRamp.WHIP_OUTER, slim ? 1.0f : 1.3f));
            spec.ribbon(new VfxSpec.Ribbon(points.subList(0, Math.max(2, points.size() * 2 / 3)), body * CORE_WIDTH,
                    RIBBON_LIFE_TICKS, blue ? ramp : VfxRamp.WHIP_CORE, 1.0f));
            if (arcs.size() * 4 <= VfxSpec.MAX_RIBBONS) {
                spec.ribbon(new VfxSpec.Ribbon(licks(points, lashIndex), body * LICK_WIDTH, RIBBON_LIFE_TICKS,
                        blue ? ramp : VfxRamp.WHIP_LICKS, 1.0f));
            }
            lashIndex++;

            for (int index : EMBER_POINTS) {
                if (index >= points.size() - 1) continue;
                spec.emitter(VfxSpec.Emitter.point(points.get(index))
                        .sprite(VfxSprite.EMBER.id())
                        .radius(0.12f)
                        .count(1 + Math.round(p))
                        .speed(0.02f)
                        .scale(0.8f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp));
            }
            Vec3 tip = points.get(points.size() - 1);
            // A soft glow at the hand (the rope's root) and a burning knot at the tip.
            if (spec.build().meshes().size() + 2 <= VfxSpec.MAX_MESHES) {
                spec.mesh(VfxSpec.Mesh.of(MeshKind.ORB, points.get(0)).radius(0.2f + p * 0.05f)
                        .lifetime(RIBBON_LIFE_TICKS).ramp(ramp).intensity(1.1f));
                spec.mesh(VfxSpec.Mesh.of(MeshKind.ORB, tip).radius(0.2f + p * 0.1f).lifetime(RIBBON_LIFE_TICKS)
                        .ramp(ramp).intensity(1.3f));
            }
            // The hot core at the tip.
            spec.emitter(VfxSpec.Emitter.point(tip)
                    .sprite(VfxSprite.EMBER.id())
                    .radius(0.06f)
                    .count(2 + Math.round(p * 2f))
                    .speed(0.01f)
                    .scale(1.0f + p * 0.4f)
                    .lifetime(EMBER_LIFE_TICKS)
                    .ramp(ramp));
            if (mid == null || arc == arcs.get(arcs.size() / 2)) mid = tip;
        }
        if (mid != null) spec.heat(mid, 0.4f + p * 0.3f);
        return spec.build();
    }

    /** {@code points} with one extra point a short way behind the first, along its opposite heading. */
    private static List<Vec3> withLeadIn(List<Vec3> points) {
        Vec3 first = points.get(0);
        Vec3 heading = points.get(1).subtract(first);
        double chord = points.get(points.size() - 1).subtract(first).length();
        double back = Math.min(0.9, Math.max(0.3, chord * 0.12));
        Vec3 lead = heading.lengthSqr() < 1e-9 ? first : first.subtract(heading.normalize().scale(back));
        List<Vec3> out = new ArrayList<>(points.size() + 1);
        out.add(lead);
        out.addAll(points);
        return out;
    }

    /**
     * A ribbon that weaves around the body: {@link #LICK_POINTS} samples of the curve pushed
     * sideways and up/down by a wave whose amplitude is zero at the hand and the tip, so the rope
     * looks like it is made of flame tongues. Deterministic (phase from the lash's index).
     */
    private static List<Vec3> licks(List<Vec3> points, int lashIndex) {
        int last = points.size() - 1;
        List<Vec3> out = new ArrayList<>(LICK_POINTS);
        for (int i = 0; i < LICK_POINTS; i++) {
            double t = i / (double) (LICK_POINTS - 1);
            double scaled = t * last;
            int seg = Math.min(last - 1, (int) Math.floor(scaled));
            double local = scaled - seg;
            Vec3 a = points.get(seg), b = points.get(seg + 1);
            Vec3 pos = a.add(b.subtract(a).scale(local));
            Vec3 d = b.subtract(a);
            Vec3 u = d.cross(new Vec3(0, 1, 0));
            if (u.lengthSqr() < 1e-9) u = d.cross(new Vec3(1, 0, 0));
            u = u.lengthSqr() < 1e-9 ? new Vec3(1, 0, 0) : u.normalize();
            Vec3 v = d.lengthSqr() < 1e-9 ? new Vec3(0, 1, 0) : d.cross(u).normalize();
            double amp = 0.16 * Math.sin(Math.PI * t);
            double phase = lashIndex * 1.7 + t * 17.0;
            out.add(pos.add(u.scale(amp * Math.sin(phase))).add(v.scale(amp * Math.cos(phase * 1.3))));
        }
        return out;
    }

    /**
     * The crack at each tip (world positions) when the lash(es) reach full length: a big flash
     * with a hot glow, a snap ring and a radial burst of sparks that reads at several blocks, for
     * about {@value #CRACK_LIFE_TICKS} ticks.
     */
    public static VfxSpec crack(List<Vec3> tips, VfxRamp ramp, float power) {
        return crack(tips, ramp, power, tips.size() > 1);
    }

    /** As above; {@code small} makes each burst a barrage-lash crack (smaller and dimmer, so one lash's crack does not white out the view). */
    public static VfxSpec crack(List<Vec3> tips, VfxRamp ramp, float power, boolean small) {
        float p = clamp(power);
        VfxSpec.Builder spec = VfxSpec.builder();
        boolean glow = tips.size() * 3 <= VfxSpec.MAX_MESHES;
        // A barrage cracks several tips at once: each is smaller and dimmer so they do not white out the view.
        float size = small ? 0.5f : 1f;
        float glare = small ? 0.6f : 1f;
        for (Vec3 tip : tips) {
            spec.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, tip).radius((2.2f + p * 0.8f) * size).lifetime(CRACK_LIFE_TICKS).ramp(ramp)
                    .intensity(3f * glare));
            if (glow) {
                spec.mesh(VfxSpec.Mesh.of(MeshKind.ORB, tip).radius((0.8f + p * 0.3f) * size).lifetime(CRACK_LIFE_TICKS - 1)
                        .ramp(ramp).intensity(2.5f * glare));
            }
            if (spec.build().meshes().size() < VfxSpec.MAX_MESHES) {
                spec.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, tip).axis(new Vec3(0, 1, 0)).radius((1.8f + p * 0.8f) * size)
                        .length(0.5f).lifetime(CRACK_LIFE_TICKS).ramp(ramp).intensity(2.5f * glare));
            }
            // A radial burst of sparks, a starburst sprite and a few embers: the snap of the whip.
            spec.emitter(VfxSpec.Emitter.sphere(tip, 0.1f).sprite(VfxSprite.SPARK.id()).count(14 + Math.round(p * 6f))
                    .speed(0.5f).lifetime(CRACK_LIFE_TICKS).ramp(ramp));
            spec.emitter(VfxSpec.Emitter.point(tip).sprite(VfxSprite.FLASH.id()).count(2).scale((3.5f + p) * size)
                    .speed(0f).lifetime(CRACK_LIFE_TICKS - 1).ramp(ramp));
            spec.emitter(VfxSpec.Emitter.sphere(tip, 0.1f).sprite(VfxSprite.EMBER.id()).count(6 + Math.round(p * 4f))
                    .speed(0.16f).lifetime(CRACK_LIFE_TICKS + 4).ramp(ramp));
            spec.emitter(VfxSpec.Emitter.sphere(tip, 0.1f)
                    .count(3 + Math.round(p * 3f))
                    .speed(0.12f)
                    .scale(1.1f + p * 0.4f)
                    .lifetime(CRACK_LIFE_TICKS)
                    .ramp(ramp));
        }
        if (!tips.isEmpty()) {
            spec.heat(tips.get(tips.size() / 2), 0.8f);
            spec.shake(tips.get(tips.size() / 2), 0.08f + p * 0.1f, 8f);
        }
        return spec.build();
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
