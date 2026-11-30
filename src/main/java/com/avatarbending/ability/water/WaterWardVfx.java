package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The whole look of water's defensive masses ({@code WaterWardConstruct}: #4's shield disc and
 * water sphere, #12's rings) and of #4 R's ice wall, as data in ONE place so the VFX engine lane
 * can re-skin it. Built on {@link WaterVfx}'s droplet sprite and phase ramps.
 *
 * <p>The sustained shapes ({@link #disc}, {@link #sphere}, {@link #rings}) are re-sent by the
 * construct every 2 ticks in world space and their counts are PER CLIENT TICK, so they stay small;
 * {@code age} turns them (the parry is a circle, never a flat block):
 * <ul>
 *   <li>disc: concentric rings in the plane facing the crosshair plus two spinning spokes. A
 *       compressed disc is dense, tight and drawn inward; an uncompressed one is sparse, loose and
 *       shedding drops - you can see it will not hold.</li>
 *   <li>sphere: an equator and three meridians whose planes rotate around the bender, and a
 *       ripple at the feet.</li>
 *   <li>rings: one to three horizontal rings at waist, chest and overhead; razor rings are thin,
 *       bright ice.</li>
 * </ul>
 * One-shots: {@link #forming}, {@link #parry} (a deflection), {@link #douse} (fire swallowed into
 * steam), {@link #dissolve} (the ward lets go), {@link #iceWall}.
 */
public final class WaterWardVfx {
    private WaterWardVfx() {}

    public static VfxSpec disc(Vec3 center, Vec3 normal, double radius, float compression, WaterPhase phase, int age) {
        float c = clamp01(compression);
        float r = (float) clampR(radius);
        Vec3 n = unit(normal, new Vec3(0, 0, 1));
        VfxRamp ramp = WaterVfx.ramp(phase);
        float loose = 1f - c;
        VfxSpec.Builder b = VfxSpec.builder();
        float[] radii = {r, r * 0.68f, r * 0.36f};
        for (int i = 0; i < radii.length; i++) {
            b.emitter(drop(VfxSpec.Emitter.ring(center, n, radii[i]), ramp)
                    .count(n(3 + 5 * c - i)).speed(-0.012f * c + 0.02f * loose).scale(px(0.55f + 0.2f * c))
                    .lifetime(5 + Math.round(2 * c)).turbulence(0.02f + 0.08f * loose));
        }
        // The body of the disc: rings of water swirling in its plane (ribbons read at any distance).
        // A compressed disc is three thick, steady rings; a tapped one two thin, wobbling ones.
        Vec3[] basis = basis(n);
        int bands = c >= 0.5f ? 3 : 2;
        for (int i = 0; i < bands; i++) {
            double wobble = (0.04 + 0.16 * loose) * radii[i];
            b.ribbon(new VfxSpec.Ribbon(loop(center, basis, radii[i], 20, age * (0.35 - 0.1 * i) + i, wobble, 3 + i),
                    0.12f + 0.22f * c, 4, ramp, 0.7f + 0.3f * c));
        }
        // Two spokes spinning in the disc plane: the circular parry.
        for (int k = 0; k < 2; k++) {
            double a = age * 0.45 + k * Math.PI / 2;
            Vec3 spoke = basis[0].scale(Math.cos(a)).add(basis[1].scale(Math.sin(a))).scale(r * 0.95);
            b.emitter(drop(VfxSpec.Emitter.line(center.subtract(spoke), center.add(spoke)).radius(0.05f), ramp)
                    .count(n(2 + 3 * c)).speed(0.01f).scale(px(0.45f)).lifetime(4));
        }
        if (loose > 0.4f) {
            // An uncompressed disc sheds: drops falling off its lower rim.
            b.emitter(drop(VfxSpec.Emitter.cone(center.subtract(0, r * 0.7, 0), new Vec3(0, -1, 0), 25f), ramp)
                    .count(n(2)).speed(0.08f).scale(px(0.4f)).lifetime(14));
        }
        return b.build();
    }

    public static VfxSpec sphere(Vec3 center, double radius, WaterPhase phase, int age) {
        float r = (float) clampR(radius);
        VfxRamp ramp = WaterVfx.ramp(phase);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.ring(center, new Vec3(0, 1, 0), r), ramp)
                        .count(n(6)).speed(-0.005f).scale(px(0.6f)).lifetime(7));
        for (int k = 0; k < 3; k++) {
            double a = age * 0.12 + k * Math.PI / 3;
            Vec3 axis = new Vec3(Math.cos(a), 0.25, Math.sin(a));
            b.emitter(drop(VfxSpec.Emitter.ring(center, axis, r), ramp)
                    .count(n(5)).speed(0f).scale(px(0.55f)).lifetime(7));
        }
        b.emitter(drop(VfxSpec.Emitter.ring(center.subtract(0, 0.95, 0), new Vec3(0, 1, 0), r * 0.85f), ramp)
                .count(n(3)).speed(0.03f).scale(px(0.5f)).lifetime(10));
        // The shell: an equator and three meridians of flowing water, their planes turning round the bender.
        b.ribbon(new VfxSpec.Ribbon(loop(center, basis(new Vec3(0, 1, 0)), r, 24, age * 0.2, 0.06 * r, 4),
                0.22f, 4, ramp, 0.85f));
        for (int k = 0; k < 3; k++) {
            double a = age * 0.12 + k * Math.PI / 3;
            Vec3 axis = new Vec3(Math.cos(a), 0.25, Math.sin(a)).normalize();
            b.ribbon(new VfxSpec.Ribbon(loop(center, basis(axis), r, 24, age * 0.25 + k, 0.05 * r, 3),
                    0.18f, 4, ramp, 0.75f));
        }
        return b.build();
    }

    public static VfxSpec rings(Vec3 center, double radius, int rings, boolean razor, WaterPhase phase, int age) {
        float r = (float) clampR(radius);
        VfxRamp ramp = razor ? VfxRamp.ICE : WaterVfx.ramp(phase);
        double[] heights = {-0.4, 0.25, 0.95};
        VfxSpec.Builder b = VfxSpec.builder();
        int count = Math.max(1, Math.min(3, rings));
        for (int i = 0; i < count; i++) {
            Vec3 tilt = new Vec3(0.08 * Math.sin(age * 0.2 + i), 1, 0.08 * Math.cos(age * 0.2 + i));
            b.emitter(drop(VfxSpec.Emitter.ring(center.add(0, heights[i], 0), tilt, r), ramp)
                    .count(n(razor ? 5 : 7)).speed(0f).scale(px(razor ? 0.35f : 0.6f)).lifetime(razor ? 5 : 7)
                    .emissive(razor ? 0.45f : 0f));
            b.ribbon(new VfxSpec.Ribbon(loop(center.add(0, heights[i], 0), basis(tilt.normalize()), r, 24,
                    age * 0.3 + i, razor ? 0.0 : 0.05 * r, 4), razor ? 0.1f : 0.24f, 4, ramp, razor ? 1.5f : 0.85f));
        }
        return b.build();
    }

    /**
     * A closed loop of {@code points} + 1 points round {@code center} in the plane of {@code basis},
     * turned by {@code phase} radians, its radius rippling by {@code wobble} in {@code lobes} waves
     * (water flowing round the ring, not a rigid hoop).
     */
    static List<Vec3> loop(Vec3 center, Vec3[] basis, double radius, int points, double phase, double wobble, int lobes) {
        List<Vec3> pts = new java.util.ArrayList<>(points + 1);
        for (int i = 0; i <= points; i++) {
            double a = phase + 2 * Math.PI * i / points;
            double rr = radius + wobble * Math.sin(lobes * a - phase * 2);
            pts.add(center.add(basis[0].scale(Math.cos(a) * rr)).add(basis[1].scale(Math.sin(a) * rr)));
        }
        return pts;
    }

    /** Water gathering into the shape as it forms (negative speed: drawn inward). */
    public static VfxSpec forming(Vec3 center, double radius, WaterPhase phase) {
        float r = (float) clampR(radius);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(center, r * 1.2f), WaterVfx.ramp(phase))
                        .count(n(30)).speed(-0.08f).scale(px(0.6f)).lifetime(12))
                .build();
    }

    /** A projectile turned back off the face whose outward normal is {@code normal}. */
    public static VfxSpec parry(Vec3 at, Vec3 normal, WaterPhase phase) {
        Vec3 n = unit(normal, new Vec3(0, 1, 0));
        VfxRamp ramp = WaterVfx.ramp(phase);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.cone(at, n, 50f), ramp).count(n(22)).speed(0.3f).scale(px(0.5f)).lifetime(14))
                .emitter(drop(VfxSpec.Emitter.ring(at, n, 0.45f), ramp).count(n(16)).speed(0.14f).scale(px(0.55f)).lifetime(12))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.2f), ramp).count(n(12)).speed(0.1f).scale(px(0.6f)).lifetime(14))
                .build();
    }

    /** Fire swallowed by the water: a hiss of steam. */
    public static VfxSpec douse(Vec3 at) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.4f), VfxRamp.VAPOR)
                        .count(n(24)).speed(0.06f).scale(px(1.3f)).lifetime(30).turbulence(0.08f))
                .emitter(drop(VfxSpec.Emitter.cone(at, new Vec3(0, 1, 0), 30f), VfxRamp.VAPOR)
                        .count(n(12)).speed(0.12f).scale(px(1.0f)).lifetime(26).turbulence(0.06f))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.25f), VfxRamp.WATER)
                        .count(n(10)).speed(0.12f).scale(px(0.5f)).lifetime(12))
                .build();
    }

    /** The ward lets go: its water falls out of the air. */
    public static VfxSpec dissolve(Vec3 center, double radius, WaterPhase phase) {
        float r = (float) clampR(radius);
        VfxRamp ramp = WaterVfx.ramp(phase);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(center, r), ramp).count(n(34)).speed(0.04f).scale(px(0.6f)).lifetime(18))
                .emitter(drop(VfxSpec.Emitter.cone(center, new Vec3(0, -1, 0), 40f), ramp)
                        .count(n(18)).speed(0.15f).scale(px(0.5f)).lifetime(18))
                .build();
    }

    /**
     * R: the shield's water climbs into place and freezes - water sheeting up each column, a frost
     * burst in every block, splinters thrown off the face toward {@code facing}, a cold mist.
     */
    public static VfxSpec iceWall(List<BlockPos> blocks, Vec3 facing) {
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 f = unit(facing, new Vec3(0, 0, 1));
        int emitters = 0;
        for (BlockPos p : blocks) {
            if (emitters >= VfxSpec.MAX_EMITTERS - 6) break;
            Vec3 c = Vec3.atCenterOf(p);
            b.emitter(drop(VfxSpec.Emitter.sphere(c, 0.55f), VfxRamp.ICE)
                    .count(n(10)).speed(0.05f).scale(px(0.5f)).lifetime(22).emissive(0.35f));
            emitters++;
        }
        if (!blocks.isEmpty()) {
            BlockPos first = blocks.get(0);
            BlockPos last = blocks.get(blocks.size() - 1);
            Vec3 bottom = Vec3.atBottomCenterOf(first);
            Vec3 top = Vec3.atBottomCenterOf(last).add(0, 1, 0);
            Vec3 mid = bottom.add(top).scale(0.5);
            // Water sheeting up the wall, then the cold mist and splinters off its face.
            b.emitter(drop(VfxSpec.Emitter.line(bottom, new Vec3(bottom.x, top.y, bottom.z)).radius(0.5f), VfxRamp.WATER)
                    .count(n(24)).speed(0.1f).scale(px(0.6f)).lifetime(10));
            b.emitter(drop(VfxSpec.Emitter.line(new Vec3(top.x, bottom.y, top.z), top).radius(0.5f), VfxRamp.WATER)
                    .count(n(24)).speed(0.1f).scale(px(0.6f)).lifetime(10));
            b.emitter(drop(VfxSpec.Emitter.cone(mid, f, 60f), VfxRamp.ICE)
                    .count(n(26)).speed(0.25f).scale(px(0.4f)).lifetime(16).emissive(0.3f));
            b.emitter(drop(VfxSpec.Emitter.sphere(mid, 1.6f), VfxRamp.VAPOR)
                    .count(n(20)).speed(0.02f).scale(px(1.3f)).lifetime(34).turbulence(0.06f));
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(bottom, top, 0.3, 6), 0.6f, 10, VfxRamp.ICE, 1.3f));
        }
        return b.build();
    }

    private static Vec3[] basis(Vec3 n) {
        Vec3 h = Math.abs(n.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = n.cross(h).normalize();
        Vec3 v = n.cross(u).normalize();
        return new Vec3[] {u, v};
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

    private static double clampR(double r) {
        return Double.isFinite(r) ? Math.max(0.1, Math.min(8.0, r)) : 1.0;
    }

    private static float clamp01(float v) { return Float.isFinite(v) ? Math.max(0f, Math.min(1f, v)) : 0f; }

    private static Vec3 unit(Vec3 v, Vec3 fallback) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return fallback;
        return v.normalize();
    }
}
