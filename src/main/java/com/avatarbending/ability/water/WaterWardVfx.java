package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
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
        if (phase == WaterPhase.LIQUID) return liquidDisc(center, n, r, c, age);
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
                    0.2f + 0.3f * c, 4, ramp, 0.85f + 0.3f * c));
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

    /** Alpha of the liquid shield's sheet (the show's is a translucent mid-blue sheet you can see the bender through). */
    public static final float SHEET_ALPHA = 0.55f;

    /**
     * The liquid shield: one smooth translucent sheet of mid-blue water (soft drops of the {@link VfxRamp#WATER_SHEET}
     * ramp, alpha {@value #SHEET_ALPHA}, laid in two rings and a slow swirl so it reads as a surface, not a hoop), a
     * bright foam edge on the rim and a few white glints. No ice facets, no chips, no stripes of ribbon: the bender
     * shows through it. An uncompressed (tapped) sheet is looser and sheds drops off its lower rim.
     */
    static VfxSpec liquidDisc(Vec3 center, Vec3 n, float r, float c, int age) {
        float loose = 1f - c;
        VfxSpec.Builder b = VfxSpec.builder();
        // The sheet: soft translucent water across the whole face.
        float[] fill = {r * 0.86f, r * 0.55f, r * 0.2f};
        for (int i = 0; i < fill.length; i++) {
            b.emitter(drop(VfxSpec.Emitter.ring(center, n, fill[i]), VfxRamp.WATER_SHEET)
                    .count(n(7 + 4 * c - i)).speed(0f).scale(px(2.1f)).lifetime(8).turbulence(0.01f));
        }
        Vec3[] basis = basis(n);
        // A slow swirl through the sheet (the flow), kept faint.
        b.ribbon(new VfxSpec.Ribbon(loop(center, basis, r * 0.6, 20, age * 0.18, 0.05 * r, 3),
                0.28f + 0.12f * c, 4, VfxRamp.WATER, 0.5f));
        // The bright edge.
        // (two loops half a turn apart: a ribbon tapers to nothing at its ends, so one alone would leave a gap)
        for (int k = 0; k < 2; k++) {
            b.ribbon(new VfxSpec.Ribbon(loop(center, basis, r, 24, age * 0.3 + k * Math.PI, (0.02 + 0.06 * loose) * r, 4),
                    0.12f + 0.06f * c, 4, VfxRamp.WATER, 1.7f));
        }
        // A few white glints running round the rim.
        double a = age * 0.45;
        Vec3 rim = basis[0].scale(Math.cos(a)).add(basis[1].scale(Math.sin(a))).scale(r);
        b.emitter(WaterLook.glints(VfxSpec.Emitter.sphere(center.add(rim), 0.12f), 1.1f).count(1).speed(0.02f).lifetime(6));
        if (loose > 0.4f) {
            b.emitter(drop(VfxSpec.Emitter.cone(center.subtract(0, r * 0.7, 0), new Vec3(0, -1, 0), 25f), VfxRamp.WATER)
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
                0.28f, 4, ramp, 1f));
        for (int k = 0; k < 3; k++) {
            double a = age * 0.12 + k * Math.PI / 3;
            Vec3 axis = new Vec3(Math.cos(a), 0.25, Math.sin(a)).normalize();
            b.ribbon(new VfxSpec.Ribbon(loop(center, basis(axis), r, 24, age * 0.25 + k, 0.05 * r, 3),
                    0.22f, 4, ramp, 0.95f));
        }
        return b.build();
    }

    /** Ring heights above the caster's feet: waist, chest and head, a clear hand-span apart. */
    public static final double[] RING_HEIGHTS = {0.85, 1.5, 2.15};
    /** Ring radii (blocks): three separate hoops about a block and a half out, so the bender shows between them. */
    public static final double[] RING_RADII = {1.4, 1.5, 1.6};

    /** Razor (ice) rings sweep wide: the show's razor band is 2-2.5 blocks out, not the 1.4 of the water hoops. */
    public static final double RAZOR_RING_RADIUS = 2.0;

    /** Radius of ring {@code i} (0 = waist) for a ward of {@code radius}. */
    public static double ringRadius(int i, double radius, boolean razor) {
        if (razor) return Math.min(8.0, Math.max(RAZOR_RING_RADIUS, radius) + 0.1 * i);
        return Math.min(RING_RADII[i], Math.max(1.0, radius));
    }

    /** Ribbon width (blocks) of a water ring: the show's ribbon is about 0.3 block. */
    public static final float RING_RIBBON_WIDTH = 0.3f;

    /** Ticks before the ring forms that the grass streaks rise. */
    public static final int GRASS_DRAW_TICKS = 8;
    /** Streaks drawn up out of the grass. */
    public static final int GRASS_STREAKS = 16;

    /** Ticks the streaks take to grow up out of the grass (0.2 s); they then bend in for the rest of the draw. */
    public static final int GRASS_GROW_TICKS = 4;

    /**
     * Water drawn out of the grass, one frame of it: {@link #GRASS_STREAKS} thin ropes of water standing up from a
     * ground ring round the bender. {@code stage} 0..{@link #GRASS_DRAW_TICKS}-1 is the tick of the draw: for the
     * first {@link #GRASS_GROW_TICKS} the tips climb to about 1.5 blocks (a splash at the base on the first),
     * then the ropes bend inward toward the waist ring as it forms. Each frame is a short-lived ribbon, so the
     * caller plays one per tick.
     */
    public static VfxSpec grassDraw(Vec3 feet, int stage) {
        VfxSpec.Builder b = VfxSpec.builder();
        double grow = Math.min(1.0, (stage + 1) / (double) GRASS_GROW_TICKS);
        double bend = Math.max(0.0, Math.min(1.0, (stage - GRASS_GROW_TICKS + 1) / (double) (GRASS_DRAW_TICKS - GRASS_GROW_TICKS)));
        int pts = 8;
        for (int k = 0; k < GRASS_STREAKS; k++) {
            double a = 2 * Math.PI * k / GRASS_STREAKS + 0.37 * (k % 3);
            double rr = 1.2 + 0.35 * ((k * 5) % 4) / 3.0;
            double h = (1.3 + 0.25 * ((k * 7) % 3) / 2.0) * grow;
            java.util.List<Vec3> line = new java.util.ArrayList<>(pts);
            for (int i = 0; i < pts; i++) {
                double t = i / (double) (pts - 1);
                double r = rr * (1.0 - 0.45 * bend * t * t);
                double y = 0.05 + h * t - 0.35 * bend * t * t;
                line.add(feet.add(Math.cos(a) * r, y, Math.sin(a) * r));
            }
            b.ribbon(new VfxSpec.Ribbon(line, 0.05f, 3, VfxRamp.WATER, 1.5f));
        }
        if (stage == 0) {
            b.emitter(drop(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), new Vec3(0, 1, 0), 1.4f), VfxRamp.WATER)
                    .count(n(14)).speed(0.1f).scale(px(0.4f)).lifetime(6));
        }
        return b.build();
    }

    public static VfxSpec rings(Vec3 center, double radius, int rings, boolean razor, WaterPhase phase, int age) {
        VfxRamp ramp = razor ? VfxRamp.ICE : WaterVfx.ramp(phase);
        VfxSpec.Builder b = VfxSpec.builder();
        int count = Math.max(1, Math.min(3, rings));
        // The ward is centred 1.1 above the feet; the rings sit at their own heights round the bender.
        double base = center.y - 1.1;
        for (int i = 0; i < count; i++) {
            double r = ringRadius(i, radius, razor);
            Vec3 at = new Vec3(center.x, base + RING_HEIGHTS[i], center.z);
            Vec3 tilt = new Vec3(0.03 * Math.sin(age * 0.2 + i), 1, 0.03 * Math.cos(age * 0.2 + i));
            b.emitter(drop(VfxSpec.Emitter.ring(at, tilt, (float) r), ramp)
                    .count(n(razor ? 5 : 5)).speed(0f).scale(px(razor ? 0.3f : 0.38f)).lifetime(razor ? 5 : 6)
                    .emissive(razor ? 0.45f : 0f));
            b.ribbon(new VfxSpec.Ribbon(loop(at, basis(tilt.normalize()), r, 28,
                    age * (i % 2 == 0 ? 0.3 : -0.3) + i, razor ? 0.0 : 0.03 * r, 4), razor ? 0.1f : RING_RIBBON_WIDTH, 4, ramp,
                    razor ? 1.6f : 1.2f));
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
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(center, r * 1.2f), WaterVfx.ramp(phase),
                        WaterLook.SPRAY_SCALE).count(n(30)).speed(-0.08f).lifetime(12))
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(center, r * 1.1f), WaterLook.MIST_SCALE)
                        .count(6).speed(-0.03f).lifetime(16))
                .build();
    }

    /**
     * The water curtain's sustained foam (round-2 item 13), world space: the wall body itself is the mesh the renderer draws
     * ({@code WaterBodyRenderer.curtain}); this is the white foam streaming off its top edge, water pouring down both faces
     * and mist rolling off the foot. {@code topple} is the ticks since it began to fall (-1 standing); the edge follows the
     * leaning top, and once it lies down the foam flood sprays along the ground.
     */
    public static VfxSpec curtain(Vec3 foot, Vec3 facing, int topple, int age, WaterPhase phase) {
        Vec3 f = unit(new Vec3(facing.x, 0, facing.z), new Vec3(0, 0, 1));
        Vec3 side = new Vec3(-f.z, 0, f.x).scale(com.avatarbending.core.water.BigWaterRules.CURTAIN_WIDTH * 0.5);
        double h = com.avatarbending.core.water.BigWaterRules.CURTAIN_HEIGHT
                * com.avatarbending.core.water.BigWaterRules.rise(age);
        double lean = Math.toRadians(topple < 0 ? 0 : com.avatarbending.core.water.BigWaterRules.lean(topple));
        Vec3 up = f.scale(Math.sin(lean)).add(0, Math.cos(lean), 0); // along the wall's face, foot to top
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 top = foot.add(up.scale(h));
        Vec3 mid = foot.add(up.scale(h * 0.55));
        b.emitter(WaterLook.spray(VfxSpec.Emitter.line(top.subtract(side), top.add(side)), VfxRamp.VAPOR,
                WaterLook.SPRAY_SCALE * 1.3f).count(n(8)).speed(0.05f).lifetime(10))
                .emitter(WaterLook.spray(VfxSpec.Emitter.line(mid.subtract(side), mid.add(side)), WaterVfx.ramp(phase),
                        WaterLook.SPRAY_SCALE).count(n(5)).speed(0.03f).lifetime(12))
                .emitter(WaterLook.mist(VfxSpec.Emitter.line(foot.subtract(side), foot.add(side)), WaterLook.MIST_SCALE * 1.5f)
                        .count(2).speed(0.04f).lifetime(16));
        if (topple >= 0) {
            Vec3 lip = foot.add(f.scale(Math.max(0.5, h * Math.sin(lean) * 0.8))).add(0, 0.2, 0);
            b.emitter(WaterLook.spray(VfxSpec.Emitter.line(lip.subtract(side), lip.add(side)), VfxRamp.VAPOR,
                    WaterLook.SPRAY_SCALE * 1.4f).count(n(10)).speed(0.12f).lifetime(14));
        }
        return b.build();
    }

    /**
     * The wall hitting the ground: a shockwave ring of water, a wall of white spray thrown forward across the 5 block
     * width, a rolling geyser of foam and a heavy cloud of mist (heavy camera shake).
     */
    public static VfxSpec curtainCrash(Vec3 at, Vec3 facing) {
        Vec3 f = unit(new Vec3(facing.x, 0, facing.z), new Vec3(0, 0, 1));
        Vec3 side = new Vec3(-f.z, 0, f.x).scale(com.avatarbending.core.water.BigWaterRules.CURTAIN_WIDTH * 0.5);
        Vec3 p = at.add(0, 0.3, 0);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, p).axis(new Vec3(0, 1, 0)).radius(3.2f).length(0.6f)
                        .lifetime(14).ramp(VfxRamp.WATER))
                .emitter(WaterLook.spray(VfxSpec.Emitter.line(p.subtract(side), p.add(side)), VfxRamp.VAPOR,
                        WaterLook.SPRAY_SCALE * 1.6f).count(n(60)).speed(0.35f).lifetime(24))
                .emitter(WaterLook.spray(VfxSpec.Emitter.line(p.subtract(side), p.add(side)), VfxRamp.WATER,
                        WaterLook.SPRAY_SCALE * 1.3f).count(n(50)).speed(0.3f).lifetime(22))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(p, new Vec3(0, 1, 0).add(f.scale(0.4)), 40f), VfxRamp.VAPOR,
                        WaterLook.SPRAY_SCALE * 1.5f).count(n(40)).speed(0.45f).lifetime(26))
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(p.add(f.scale(1.5)), 1.8f), WaterLook.MIST_SCALE * 1.8f)
                        .count(n(14)).speed(0.07f).lifetime(34))
                .shake(p, 0.6f, 12f)
                .build();
    }

    /**
     * The sphere's bands letting go (round-2 item 09): a clean splash (5-10 big blobs, gone within 14 ticks, nothing left
     * on the floor) at the caster's feet with a flat ring snapping out along the floor.
     */
    public static VfxSpec bandsDrop(Vec3 centre, double radius) {
        Vec3 floor = centre.subtract(0, 1.0, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        WaterLook.cleanSplash(b, floor.add(0, 0.1, 0), new Vec3(0, 1, 0), 0.8f, true);
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, floor.add(0, 0.15, 0)).axis(new Vec3(0, 1, 0))
                .radius((float) Math.max(1.0, radius)).length(0.4f).lifetime(8).ramp(VfxRamp.WATER));
        return b.build();
    }

    /** A projectile turned back off the face whose outward normal is {@code normal}. */
    public static VfxSpec parry(Vec3 at, Vec3 normal, WaterPhase phase) {
        Vec3 n = unit(normal, new Vec3(0, 1, 0));
        VfxSpec.Builder b = VfxSpec.builder();
        // A splash off the face of the ward (no mark: it floats in the air).
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at.add(n.scale(0.05))).axis(n).radius(1.0f).length(0.45f)
                .lifetime(8).ramp(WaterVfx.ramp(phase)));
        VfxRamp ramp = WaterVfx.ramp(phase);
        b.emitter(WaterLook.spray(VfxSpec.Emitter.cone(at, n, 50f), ramp, WaterLook.SPRAY_SCALE)
                        .count(n(24)).speed(0.3f).lifetime(16))
                .emitter(WaterLook.spray(VfxSpec.Emitter.ring(at, n, 0.45f), ramp, WaterLook.SPRAY_SCALE)
                        .count(n(16)).speed(0.14f).lifetime(14))
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(at, 0.2f), ramp, WaterLook.SPRAY_SCALE * 1.2f)
                        .count(n(12)).speed(0.1f).lifetime(16));
        if (phase == WaterPhase.ICE) {
            b.emitter(WaterLook.glints(VfxSpec.Emitter.sphere(at, 0.2f), 1.5f).count(n(10)).speed(0.3f).lifetime(12));
        }
        return b.build();
    }

    /** Fire swallowed by the water: a hiss of steam. */
    public static VfxSpec douse(Vec3 at) {
        return VfxSpec.builder()
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(at, 0.4f), WaterLook.MIST_SCALE * 1.5f)
                        .count(n(14)).speed(0.06f).lifetime(30).turbulence(0.08f))
                .emitter(WaterLook.mist(VfxSpec.Emitter.cone(at, new Vec3(0, 1, 0), 30f), WaterLook.MIST_SCALE * 1.3f)
                        .count(n(10)).speed(0.12f).lifetime(28))
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(at, 0.25f)).count(n(10)).speed(0.12f).lifetime(14))
                .build();
    }

    /** The ward lets go: its water falls out of the air. */
    public static VfxSpec dissolve(Vec3 center, double radius, WaterPhase phase) {
        float r = (float) clampR(radius);
        VfxRamp ramp = WaterVfx.ramp(phase);
        return VfxSpec.builder()
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(center, r), ramp, WaterLook.SPRAY_SCALE)
                        .count(n(34)).speed(0.04f).lifetime(20))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(center, new Vec3(0, -1, 0), 40f), ramp,
                        WaterLook.SPRAY_SCALE).count(n(18)).speed(0.15f).lifetime(18))
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(center, r * 0.9f), WaterLook.MIST_SCALE)
                        .count(6).speed(0.02f).lifetime(24))
                .build();
    }

    /**
     * R: the shield's water climbs into place and freezes - water sheeting up the wall, a flash of
     * frost, glints and chips in every block, a frost ring and frost marks on the floor and on the
     * wall's face, a cold mist, and a light shake as it sets.
     */
    public static VfxSpec iceWall(List<BlockPos> blocks, Vec3 facing) {
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 f = unit(facing, new Vec3(0, 0, 1));
        if (blocks.isEmpty()) return b.build();
        int emitters = 0;
        for (BlockPos p : blocks) {
            if (emitters >= 10) break;
            Vec3 c = Vec3.atCenterOf(p);
            b.emitter(WaterLook.glints(VfxSpec.Emitter.sphere(c, 0.55f), 1.5f).count(n(6)).speed(0.06f).lifetime(18));
            emitters++;
        }
        BlockPos first = blocks.get(0);
        BlockPos last = blocks.get(blocks.size() - 1);
        Vec3 bottom = Vec3.atBottomCenterOf(first);
        Vec3 top = Vec3.atBottomCenterOf(last).add(0, 1, 0);
        Vec3 mid = bottom.add(top).scale(0.5);
        Vec3 up = new Vec3(0, 1, 0);
        // Water sheeting up the wall, a ribbon of it, then the shatter-bright set.
        b.ribbon(WaterLook.ribbon(VfxSpec.Ribbon.arc(bottom, top, 0.3, 6), 0.5f, 12, WaterPhase.ICE, 1.3f));
        b.emitter(WaterLook.spray(VfxSpec.Emitter.line(bottom, new Vec3(bottom.x, top.y, bottom.z)).radius(0.6f))
                .count(n(22)).speed(0.1f).lifetime(12));
        b.emitter(WaterLook.chips(VfxSpec.Emitter.cone(mid, f, 60f), WaterLook.CHIP_SCALE)
                .count(n(22)).speed(0.25f).lifetime(20));
        b.emitter(WaterLook.glints(VfxSpec.Emitter.cone(mid, f, 70f), 1.6f).count(n(18)).speed(0.3f).lifetime(14));
        b.emitter(WaterLook.mist(VfxSpec.Emitter.sphere(mid, 1.6f), WaterLook.MIST_SCALE * 1.1f)
                .count(n(7)).speed(0.03f).lifetime(30));
        b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, mid.add(f.scale(0.6))).radius(1.0f).lifetime(6).ramp(VfxRamp.ICE));
        // The frost spreads over the floor in front of the wall and over its face.
        Vec3 floor = bottom.add(f.scale(1.1));
        WaterLook.frost(b, floor, up, 1.4f);
        b.decal(bottom.add(f.scale(0.5)).add(0, 0.5, 0), f, 0.9f, DecalKind.FROST, WaterLook.FROST_TICKS);
        b.decal(mid.add(f.scale(0.5)), f, 1.3f, DecalKind.FROST, WaterLook.FROST_TICKS);
        b.decal(top.add(f.scale(0.5)).add(0, -0.5, 0), f, 0.9f, DecalKind.FROST, WaterLook.FROST_TICKS);
        b.shake(mid, 0.28f, 16f);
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
