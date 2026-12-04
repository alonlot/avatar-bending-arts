package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The look of Flame Shield as data (Plan 1D Task 12); builds {@link VfxSpec}s only, nothing here
 * touches a renderer or the client.
 *
 * <ul>
 *   <li>{@link #deflect}: the held disc, an ANCHORED sustained effect (every offset relative to the
 *       shield entity, which sits at the disc's centre): a bright ring of flame on the disc's rim facing
 *       {@code normal} and a faint see-through shell, nothing opaque inside (the caster shows through). The ring's plane is fixed in the
 *       spec, so the shield re-sends it when the caster turns (see {@code FlameShieldConstruct}).</li>
 *   <li>{@link #wall}: the placed wall, anchored to the wall entity at the middle of its foot:
 *       rows of flame across its width at four heights, and tongues rising from its top.</li>
 *   <li>{@link #sphere}: the sphere round the caster, anchored to the shield entity at its centre:
 *       five rings of flame (a sphere reads from any angle) on a see-through shell, dense at the
 *       rim and clear in the middle so the caster stays readable ("a sphere of fire that masks an escape").</li>
 *   <li>{@link #flare}: a one-shot burst where the shield turned a projectile away or swallowed
 *       it.</li>
 *   <li>{@link #cast}: the cast-time flourish of the sphere variant (and the wall's), a player
 *       emitter play, so it carries that variant's release clip.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class FlameShieldVfx {

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int SUSTAINED_LIFE_TICKS = 8;
    private static final int FLARE_LIFE_TICKS = 10;
    private static final int CAST_LIFE_TICKS = 14;

    /** Cap angle of the deflection dome, degrees. */
    static final float DEFLECT_CAP = 55f;

    private FlameShieldVfx() {}

    public static VfxSpec deflect(Vec3 normal, VfxRamp ramp) {
        float r = (float) FlameShieldMath.DEFLECT_RADIUS;
        // VFX engine: a shallow dome of fire bulging toward the threat, its rim licking with flame.
        // A cap of DEFLECT_CAP degrees on a sphere sized so the cap's rim has the disc's radius,
        // centred behind the disc so the rim sits where the old ring of embers was.
        double cap = Math.toRadians(DEFLECT_CAP);
        double sphereR = r / Math.sin(cap);
        Vec3 n = normal.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : normal.normalize();
        Vec3 centre = n.scale(-sphereR * Math.cos(cap));
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, centre).axis(n).radius((float) sphereR).arc(DEFLECT_CAP)
                        .spin(0.35f).lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp).intensity(0.3f))
                // A continuous closed band of fire round the rim (the ring mesh: an even curtain on the
                // circle, centred on the disc's plane), bright and even in width.
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, n.scale(-0.15)).axis(n).radius(r).length(0.3f)
                        .lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp).intensity(0.75f))
                // Many small flames licking outward off the rim.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, normal, r)
                        .count(8).speed(0.03f).scale(0.8f).lifetime(SUSTAINED_LIFE_TICKS)
                        .turbulence(0.04f).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, normal, r * 0.98f)
                        .count(8).speed(0.02f).scale(0.7f).lifetime(SUSTAINED_LIFE_TICKS)
                        .turbulence(0.04f).ramp(ramp))
                .heat(Vec3.ZERO, 0.15f)
                .build();
    }

    /** Ticks the placed wall takes to grow from the floor to its full height (about 1.25 s). */
    public static final int WALL_GROW_TICKS = 25;

    /** The wall at full height (the hit volume's height). */
    public static VfxSpec wall(double normalX, double normalZ, VfxRamp ramp) {
        return wall(normalX, normalZ, ramp, WALL_GROW_TICKS);
    }

    /**
     * @param normalX the wall's horizontal unit normal; the wall extends along its perpendicular
     * @param ageTicks ticks since the wall was placed: the visible sheet grows from the floor over
     *                 {@link #WALL_GROW_TICKS} (the hit volume is the full height from the first tick)
     */
    public static VfxSpec wall(double normalX, double normalZ, VfxRamp ramp, int ageTicks) {
        Vec3 u = new Vec3(-normalZ, 0, normalX).normalize();
        double hw = FlameShieldMath.WALL_HALF_WIDTH;
        double grow = wallGrowth(ageTicks);
        double h = FlameShieldMath.WALL_HEIGHT * grow;
        // A continuous sheet: a low base band that never has gaps, the tall curtain on it (tongue cards are
        // painted overlapping, spin > 0 asks for that), loose embers and tongues rising off the crest.
        VfxSpec.Builder spec = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.WALL, Vec3.ZERO).axis(new Vec3(normalX, 0, normalZ))
                        .radius((float) hw).length((float) Math.max(0.3, h * 0.6)).spin(1f)
                        .lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp).intensity(0.75f))
                .mesh(VfxSpec.Mesh.of(MeshKind.WALL, Vec3.ZERO).axis(new Vec3(normalX, 0, normalZ))
                        .radius((float) hw).length((float) Math.max(0.3, h)).spin(1f)
                        .lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp).intensity(0.8f));
        double[] heights = {0.15, 1.0, 1.9, 2.7};
        int[] counts = {3, 3, 2, 1};
        float[] scales = {1.5f, 1.4f, 1.2f, 1.0f};
        for (int i = 0; i < heights.length; i++) {
            double y = Math.min(heights[i], h);
            spec.emitter(VfxSpec.Emitter.line(u.scale(-hw).add(0, y, 0), u.scale(hw).add(0, y, 0))
                    .count(counts[i]).speed(0f).scale(scales[i]).lifetime(SUSTAINED_LIFE_TICKS)
                    .turbulence(0.03f).ramp(ramp));
        }
        // Tongues rising off the crest of the wall.
        for (int i = -2; i <= 2; i++) {
            spec.emitter(VfxSpec.Emitter.cone(u.scale(i * hw * 0.4).add(0, h * 0.8, 0), UP, 12f)
                    .count(1).speed(0.06f).scale(0.9f).lifetime(SUSTAINED_LIFE_TICKS + 4).ramp(ramp));
        }
        spec.heat(new Vec3(0, h * 0.5, 0), 0.6f);
        return spec.build();
    }

    /** 0..1: how much of its height the wall has grown after {@code ageTicks} (ease-out). */
    public static double wallGrowth(int ageTicks) {
        double t = Math.max(0.0, Math.min(1.0, ageTicks / (double) WALL_GROW_TICKS));
        return 0.08 + 0.92 * (1 - Math.pow(1 - t, 2));
    }

    public static VfxSpec sphere(VfxRamp ramp) {
        float r = (float) FlameShieldMath.SPHERE_RADIUS;
        // A full turning shell of fire, see-through across its face and bright at the rim, drawn by
        // the construct. The escape is masked by the fire of the shell itself: nothing fills the
        // middle, so the caster stays readable through it.
        VfxSpec.Builder spec = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, Vec3.ZERO).axis(UP).radius(r).arc(180f).spin(0.15f)
                        .lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp).intensity(0.8f));
        // Five rings of flame (three perpendicular, two diagonal) on the real radius: the shell is
        // densest where the rings cross its edge.
        Vec3[] planes = {UP, new Vec3(1, 0, 0), new Vec3(0, 0, 1), new Vec3(1, 0, 1), new Vec3(1, 0, -1)};
        for (Vec3 normal : planes) {
            spec.emitter(VfxSpec.Emitter.ring(Vec3.ZERO, normal, r)
                    .count(4).speed(0f).scale(1.3f).lifetime(SUSTAINED_LIFE_TICKS)
                    .turbulence(0.03f).ramp(ramp));
        }
        spec.heat(Vec3.ZERO, 0.5f);
        return spec.build();
    }

    /** A burst at {@code at}, thrown back along {@code normal} (the way the shield's face points). */
    public static VfxSpec flare(Vec3 at, Vec3 normal, VfxRamp ramp) {
        return VfxSpec.builder()
                // A blocked hit: a flash on the shield and sparks off its face.
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.9f).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, normal, 60f).sprite(VfxSprite.SPARK.id())
                        .count(10).speed(0.35f).lifetime(9).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, normal, 50f)
                        .count(12).speed(0.18f).scale(1.0f).lifetime(FLARE_LIFE_TICKS).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(at, 0.2f)
                        .count(5).speed(0.05f).scale(0.8f).lifetime(FLARE_LIFE_TICKS).ramp(ramp))
                .heat(at, 0.3f)
                .build();
    }

    /** Control points per split ribbon. */
    static final int SPLIT_POINTS = 9;
    /** Ticks a split ribbon lives (about 0.5 s). */
    static final int SPLIT_LIFE_TICKS = 10;
    /** How far to either side of the caster's centre line the split flame sweeps, blocks. */
    static final double SPLIT_SWING = 1.0;

    /**
     * The two paths of a blocked attack splitting round the body: from {@code impact} on the shield face, one
     * curves out round the caster's left arm and shoulder, the other round the right, and each ends behind
     * the shoulder line. {@code normal} points from the shield toward the threat, {@code centre} is the shield's
     * centre (the caster stands {@link FlameShieldMath#DEFLECT_DISTANCE} behind it). Index 0 is the
     * caster's left (+side), index 1 the right.
     */
    public static List<List<Vec3>> splitPaths(Vec3 impact, Vec3 centre, Vec3 normal) {
        Vec3 n = new Vec3(normal.x, 0, normal.z);
        n = n.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : n.normalize();
        Vec3 side = new Vec3(-n.z, 0, n.x); // the caster's left when it faces -n
        Vec3 chest = centre.subtract(n.scale(FlameShieldMath.DEFLECT_DISTANCE)).add(0, -0.15, 0);
        Vec3 rel = impact.subtract(chest);
        double depth0 = rel.dot(n);
        double lat0 = rel.dot(side);
        double h0 = rel.y;
        List<List<Vec3>> out = new ArrayList<>(2);
        for (int sign = 1; sign >= -1; sign -= 2) {
            List<Vec3> pts = new ArrayList<>(SPLIT_POINTS);
            for (int i = 0; i < SPLIT_POINTS; i++) {
                double t = i / (double) (SPLIT_POINTS - 1);
                double out1 = Math.sin(t * Math.PI / 2); // swings out fast, then settles
                double lat = lat0 * (1 - out1) + sign * SPLIT_SWING * out1;
                double depth = depth0 * (1 - t) - 0.8 * t; // from the shield face to past the shoulder line
                double h = h0 * (1 - t) + 0.25 * t + 0.45 * Math.sin(t * Math.PI);
                pts.add(chest.add(n.scale(depth)).add(side.scale(lat)).add(0, h, 0));
            }
            out.add(pts);
        }
        return out;
    }

    /**
     * A blocked attack parting round the body: two short flame ribbons (an orange body over a pale core) that
     * start at {@code impact} and curve out round each side of the caster, fading over about half a second.
     */
    public static VfxSpec split(Vec3 impact, Vec3 centre, Vec3 normal, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        for (List<Vec3> path : splitPaths(impact, centre, normal)) {
            b.ribbon(new VfxSpec.Ribbon(path, 1.4f, SPLIT_LIFE_TICKS, ramp, 0.9f));
            b.ribbon(new VfxSpec.Ribbon(path, 0.55f, SPLIT_LIFE_TICKS, ramp, 1.4f));
        }
        return b.build();
    }

    /**
     * The cast-time flourish. {@code radius} 0 is the wall's crossed-arms flash at the caster's
     * hands; a positive radius is the sphere closing round the caster (a ring of flame spreading
     * out to it and a short ember fade).
     */
    public static VfxSpec cast(Vec3 centre, VfxRamp ramp, double radius) {
        VfxSpec.Builder spec = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, centre).radius((float) Math.max(0.8, radius * 0.6)).lifetime(5)
                        .ramp(ramp));
        if (radius > 0.0) {
            spec.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, centre).axis(UP).radius((float) radius + 0.5f)
                    .length(0.6f).lifetime(8).ramp(ramp));
            spec.emitter(VfxSpec.Emitter.ring(centre, UP, (float) radius)
                    .count(24).speed(0.05f).scale(1.2f).lifetime(CAST_LIFE_TICKS).ramp(ramp));
            // A short warm ember fade at the edge as the shell closes (no grey smoke).
            spec.emitter(VfxSpec.Emitter.ring(centre.add(0, 0.3, 0), UP, (float) radius * 0.9f)
                    .count(10).speed(0.03f).scale(0.8f).lifetime(CAST_LIFE_TICKS).ramp(ramp));
        } else {
            spec.emitter(VfxSpec.Emitter.sphere(centre, 0.4f)
                    .count(14).speed(0.1f).scale(1.0f).lifetime(CAST_LIFE_TICKS).ramp(ramp));
        }
        spec.heat(centre, 0.4f);
        return spec.build();
    }
}
