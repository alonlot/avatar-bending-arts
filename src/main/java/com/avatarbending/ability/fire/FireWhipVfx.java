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
    private static final int CRACK_LIFE_TICKS = 10;
    /** Arc point indices (of {@link FireWhipCurve#ARC_POINTS}) that shed embers, besides the tip. */
    private static final int[] EMBER_POINTS = {2, 4, 6};

    /** The lash is drawn this much thicker than its hit width: a whip of fire, not a wire. */
    static final float LASH_THICKNESS = 1.8f;

    private FireWhipVfx() {}

    public static VfxSpec cast(Vec3 shoulder, Vec3 forward, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        FireLook.windup(b, shoulder, ramp, 0.5f);
        return b
                .emitter(VfxSpec.Emitter.sphere(shoulder, 0.15f)
                        .count(6)
                        .speed(0.05f)
                        .scale(0.8f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(shoulder, forward, 20f)
                        .count(6)
                        .speed(0.14f)
                        .scale(0.9f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .heat(shoulder, 0.3f)
                .build();
    }

    /**
     * The lash(es) drawn along {@code arcs} (world-space polylines from the shoulder out, each at
     * least 2 points), as offsets from {@code origin} (the construct's position).
     *
     * @param width ribbon width in blocks (before the {@code power} thickening)
     */
    public static VfxSpec lash(Vec3 origin, List<double[][]> arcs, VfxRamp ramp, float power, float width) {
        float p = clamp(power);
        VfxSpec.Builder spec = VfxSpec.builder();
        Vec3 mid = null;
        for (double[][] arc : arcs) {
            List<Vec3> points = new ArrayList<>(arc.length);
            for (double[] pt : FireWhipGeometry.swingArc(arc)) points.add(new Vec3(pt[0] - origin.x, pt[1] - origin.y, pt[2] - origin.z));
            spec.ribbon(new VfxSpec.Ribbon(points, (width + p * 0.15f) * LASH_THICKNESS, RIBBON_LIFE_TICKS, ramp, 1.5f));
            for (int index : EMBER_POINTS) {
                if (index >= points.size() - 1) continue;
                spec.emitter(VfxSpec.Emitter.point(points.get(index))
                        .radius(0.1f)
                        .count(1)
                        .speed(0.02f)
                        .scale(0.8f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp));
            }
            Vec3 tip = points.get(points.size() - 1);
            // VFX engine: a small burning knot at the lash's tip (the ribbon itself is textured flame).
            if (spec.build().meshes().size() < VfxSpec.MAX_MESHES) {
                spec.mesh(VfxSpec.Mesh.of(MeshKind.ORB, tip).radius(0.14f + p * 0.08f).lifetime(RIBBON_LIFE_TICKS)
                        .ramp(ramp).intensity(1.1f));
            }
            // The hot core at the tip.
            spec.emitter(VfxSpec.Emitter.point(tip)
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

    /** The crack at each tip (world positions) when the lash(es) reach full length. */
    public static VfxSpec crack(List<Vec3> tips, VfxRamp ramp, float power) {
        float p = clamp(power);
        VfxSpec.Builder spec = VfxSpec.builder();
        for (Vec3 tip : tips) {
            // The crack: a flash and sparks snapping off the tip.
            spec.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, tip).radius(1.2f + p * 0.6f).lifetime(5).ramp(ramp).intensity(2f));
            if (spec.build().meshes().size() < VfxSpec.MAX_MESHES) {
                spec.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, tip).axis(new Vec3(0, 1, 0)).radius(1.1f + p * 0.5f)
                        .length(0.4f).lifetime(6).ramp(ramp).intensity(2f));
            }
            spec.emitter(VfxSpec.Emitter.sphere(tip, 0.1f).sprite(VfxSprite.SPARK.id()).count(6 + Math.round(p * 4f))
                    .speed(0.35f).lifetime(8).ramp(ramp));
            spec.emitter(VfxSpec.Emitter.sphere(tip, 0.1f)
                    .count(8 + Math.round(p * 6f))
                    .speed(0.12f)
                    .scale(1.1f + p * 0.4f)
                    .lifetime(CRACK_LIFE_TICKS)
                    .ramp(ramp));
        }
        if (!tips.isEmpty()) {
            spec.heat(tips.get(tips.size() / 2), 0.6f);
            spec.shake(tips.get(tips.size() / 2), 0.08f + p * 0.1f, 8f);
        }
        return spec.build();
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
