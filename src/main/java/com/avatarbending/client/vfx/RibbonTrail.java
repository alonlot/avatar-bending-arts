package com.avatarbending.client.vfx;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.PositionHistory;
import com.avatarbending.primitive.RibbonShading;
import com.avatarbending.primitive.Spline;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;

/**
 * One active ribbon on the client: its shape source, look and life, built from a
 * {@link VfxSpec.Ribbon}. Three shape sources (Plan 1D task F4):
 * <ul>
 *   <li><b>STATIC</b> - world-space control points from the spec (one-shots, world-space
 *       sustained effects). Spline samples are computed once and cached until the points or the
 *       segment count change.</li>
 *   <li><b>OFFSET</b> - an anchored sustained effect's ribbon: control points = the anchor
 *       entity's position at the frame's partial tick + the spec's offsets, so the ribbon moves
 *       smoothly with the entity (recomputed per frame, allocation-free).</li>
 *   <li><b>TRAIL</b> - an anchor trail: control points = the anchor's positions over the last
 *       {@code anchorTrailTicks} client ticks (oldest first), with the newest replaced by the
 *       anchor's interpolated render position, so the ribbon ends exactly at the rendered entity
 *       and follows its real path.</li>
 * </ul>
 *
 * <p><b>Life.</b> A one-shot ribbon ages 0..lifeTicks and fades in then out. A sustained ribbon
 * is {@code held}: it fades in over the first half of its life and then holds at full strength;
 * {@link #release()} (effect stopped/expired/anchor gone) lets it fade out over the second half.
 * Ages advance only on the client tick ({@link #tick()}), never per frame.
 *
 * <p><b>Allocation (F3 review minor, fixed here):</b> per-vertex colour (now including the ramp's
 * alpha) is a table precomputed by {@link RibbonShading#colorTable} once per look/segment count,
 * and spline samples, tangents and half-widths are written into reused arrays - nothing is
 * allocated per vertex per frame (the dev machine runs at 82-96% memory commit).
 */
public class RibbonTrail {

    /** Where an anchored ribbon's anchor is at a given partial tick; false if it is gone. */
    public interface AnchorSource {
        boolean position(float partialTick, double[] out);
    }

    /** Ticks an anchor trail needs to disappear once its anchor is gone. */
    static final int COLLAPSE_TICKS = 2;

    private enum Mode { STATIC, OFFSET, TRAIL }

    private static final int MAX_POINTS = Math.max(VfxSpec.MAX_RIBBON_POINTS, VfxSpec.MAX_TRAIL_TICKS + 1);

    // --- look ---
    int lifeTicks;
    float maxWidth;
    float brightness;
    ColorRamp ramp;
    /** The ramp's identity: picks the ribbon's texture and style (flame, bolt, water...). */
    VfxRamp rampKind = VfxRamp.FIRE;
    /** Per-ribbon random phase for texture scroll and bolt crackle, so two ribbons never move in lockstep. */
    final long seed = java.util.concurrent.ThreadLocalRandom.current().nextLong();

    // --- life ---
    int age = 0;
    private boolean held;

    // --- shape source ---
    private Mode mode;
    private final AnchorSource anchor;          // null for STATIC-only trails
    private final PositionHistory history;      // null unless it may become a TRAIL
    private int trailTicks;
    private final double[][] pts = new double[MAX_POINTS][3];
    private final List<double[]> allPts = Arrays.asList(pts);
    private int pointCount;
    private final double[][] offsets = new double[VfxSpec.MAX_RIBBON_POINTS][3];
    private int offsetCount;
    private final double[] anchorPos = new double[3];
    private boolean anchorKnown;
    private Spline spline;
    private int splinePointCount = -1;

    // --- caches ---
    private boolean geometryDirty = true;
    private boolean colorsDirty = true;
    private int geometrySegments = -1;
    private int colorSegments = -1;
    private double[] centers = new double[0];
    private double[] tangents = new double[0];
    private double[] halfWidths = new double[0];
    private float[] colors;

    private final double[] ahead = new double[3];
    private final double[] behind = new double[3];

    /** A one-shot ribbon through the spec's world-space points. */
    public RibbonTrail(VfxSpec.Ribbon spec) {
        this(spec, false, null, null);
    }

    /**
     * A held ribbon for a sustained effect.
     *
     * @param anchor  the anchor's position source, or null for a world-space effect.
     * @param history the anchor's recent positions (for anchor trails), or null.
     */
    public static RibbonTrail sustained(VfxSpec.Ribbon spec, AnchorSource anchor, PositionHistory history) {
        return new RibbonTrail(spec, true, anchor, history);
    }

    private RibbonTrail(VfxSpec.Ribbon spec, boolean held, AnchorSource anchor, PositionHistory history) {
        this.held = held;
        this.anchor = anchor;
        this.history = history;
        reconfigure(spec);
    }

    /** Applies a new spec (a sustained UPDATE) while keeping age, hold state and anchor. */
    public void reconfigure(VfxSpec.Ribbon spec) {
        if (lifeTicks != spec.lifetimeTicks() || maxWidth != spec.width()) geometryDirty = true;
        if (brightness != spec.brightness() || ramp != spec.ramp().ramp()) colorsDirty = true;
        this.lifeTicks = spec.lifetimeTicks();
        this.maxWidth = spec.width();
        this.brightness = spec.brightness();
        this.ramp = spec.ramp().ramp();
        this.rampKind = spec.ramp();
        this.trailTicks = spec.anchorTrailTicks();

        if (spec.isAnchorTrail() && anchor != null && history != null) {
            mode = Mode.TRAIL;
        } else if (!spec.isAnchorTrail() && anchor != null) {
            mode = Mode.OFFSET;
            offsetCount = spec.points().size();
            for (int i = 0; i < offsetCount; i++) setVec(offsets[i], spec.points().get(i));
            pointCount = offsetCount;
        } else {
            // STATIC. An anchor trail without an anchor has no points: never drawn (the server
            // rejects that combination, this is only the client's defensive fallback).
            mode = Mode.STATIC;
            pointCount = spec.isAnchorTrail() ? 0 : spec.points().size();
            for (int i = 0; i < pointCount; i++) setVec(pts[i], spec.points().get(i));
        }
        geometryDirty = true;
    }

    /** Client tick: ages the ribbon. A held ribbon stops ageing once fully faded in. */
    public void tick() {
        if (held) {
            if (age < lifeTicks) age++;
        } else {
            age++;
        }
    }

    /** Stops holding: the ribbon fades out from its current strength over (at most) half its life. */
    public void release() {
        if (!held) return;
        float shown = Math.min(0.5f, age / (float) lifeTicks);
        held = false;
        age = Math.round(lifeTicks * (1f - shown)); // same brightness, now on the fading side
        // A trail whose anchor is gone no longer follows anything: it would hang in the air as a headless
        // streak. Let it vanish within two ticks instead of fading over its whole life.
        if (mode == Mode.TRAIL) age = Math.max(age, lifeTicks - COLLAPSE_TICKS);
    }

    public boolean isHeld() {
        return held;
    }

    public boolean isDead() {
        return !held && age >= lifeTicks;
    }

    public float lifeFraction(float partialTick) {
        float f = (age + partialTick) / (float) lifeTicks;
        if (held) return Math.max(0f, Math.min(0.5f, f));
        return Math.max(0f, Math.min(1f, f));
    }

    /**
     * Brings the cached geometry up to date for this frame.
     *
     * @return false if there is nothing to draw yet (fewer than 2 points, anchor never seen).
     */
    public boolean prepare(int segments, float partialTick) {
        switch (mode) {
            case STATIC -> {
                if (pointCount < 2) return false;
                if (geometryDirty || segments != geometrySegments) rebuild(segments);
            }
            case OFFSET -> {
                if (anchor.position(partialTick, anchorPos)) anchorKnown = true;
                if (!anchorKnown || offsetCount < 2) return false;
                for (int i = 0; i < offsetCount; i++) {
                    pts[i][0] = anchorPos[0] + offsets[i][0];
                    pts[i][1] = anchorPos[1] + offsets[i][1];
                    pts[i][2] = anchorPos[2] + offsets[i][2];
                }
                pointCount = offsetCount;
                rebuild(segments);
            }
            case TRAIL -> {
                int n = Math.min(history.size(), trailTicks + 1);
                if (n < 1) return false;
                int first = history.size() - n;
                for (int i = 0; i < n; i++) history.get(first + i, pts[i]);
                if (anchor.position(partialTick, anchorPos)) {
                    // End exactly at the rendered entity: the newest tick sample sits up to one
                    // tick AHEAD of the interpolated render position.
                    double[] last = pts[n - 1];
                    last[0] = anchorPos[0];
                    last[1] = anchorPos[1];
                    last[2] = anchorPos[2];
                    if (n >= 2 && distSq(pts[n - 2], last) < 1e-6) n--; // partialTick ~0: duplicate
                }
                if (n < 2) return false;
                pointCount = n;
                rebuild(segments);
            }
        }
        if (colorsDirty || segments != colorSegments) {
            colors = RibbonShading.colorTable(ramp, brightness, segments, colors);
            colorSegments = segments;
            colorsDirty = false;
        }
        return true;
    }

    private void rebuild(int segments) {
        if (pointCount != splinePointCount) {
            spline = new Spline(allPts.subList(0, pointCount)); // a view over the reused buffers
            splinePointCount = pointCount;
        }
        int rows = segments + 1;
        if (centers.length < rows * 3) {
            centers = new double[rows * 3];
            tangents = new double[rows * 3];
            halfWidths = new double[rows];
        }
        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            double[] c = spline.pointAt(t, ahead);
            centers[i * 3] = c[0];
            centers[i * 3 + 1] = c[1];
            centers[i * 3 + 2] = c[2];
            spline.pointAt(Math.min(1f, t + 0.01f), ahead);
            spline.pointAt(Math.max(0f, t - 0.01f), behind);
            tangents[i * 3] = ahead[0] - behind[0];
            tangents[i * 3 + 1] = ahead[1] - behind[1];
            tangents[i * 3 + 2] = ahead[2] - behind[2];
            halfWidths[i] = spline.widthAt(t, maxWidth) * 0.5;
        }
        geometrySegments = segments;
        geometryDirty = false;
    }

    /** Row {@code i}'s spline point, valid after {@link #prepare}: xyz at [i*3 .. i*3+2]. */
    double[] centers() { return centers; }

    /** Row {@code i}'s central-difference tangent (unnormalised), same layout as centers. */
    double[] tangents() { return tangents; }

    double[] halfWidths() { return halfWidths; }

    /** rgba per row from {@link RibbonShading#colorTable}. */
    float[] colors() { return colors; }

    private static void setVec(double[] out, Vec3 v) {
        out[0] = v.x;
        out[1] = v.y;
        out[2] = v.z;
    }

    private static double distSq(double[] a, double[] b) {
        double dx = a[0] - b[0], dy = a[1] - b[1], dz = a[2] - b[2];
        return dx * dx + dy * dy + dz * dz;
    }
}
