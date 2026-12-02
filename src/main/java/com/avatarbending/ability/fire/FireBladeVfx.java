package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The look of Fire Blade as data (Plan 1D Task 11); builds {@link VfxSpec}s only, nothing here
 * touches a renderer or the client (Plan 1B amendment D: Fire Blade sends its own ribbon control
 * points).
 *
 * <ul>
 *   <li>{@link #slash}: L - a one-shot crescent ribbon from low-right to high-left in front of the
 *       caster (the exact curve the damage arc covers, {@link FireBladeArc#crescentLocal}), a few
 *       embers along it and a flash of heat. Sent from the player emitter at cast time, so it is
 *       the cast start that carries the release clip.</li>
 *   <li>{@link #discThrow}: R - a small cone of sparks at the muzzle as the disc leaves the hand
 *       (also a cast-time play, which is what starts the disc's own release clip).</li>
 *   <li>{@link #discFlight}: R - the disc in flight: an ANCHORED sustained effect (every offset
 *       relative to the disc entity) of a flat spinning ring, a hot core, a trail ribbon along its
 *       real path and held heat.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class FireBladeVfx {

    private static final int SLASH_POINTS = 9;
    private static final int SLASH_LIFE_TICKS = 8;
    private static final int EMBER_LIFE_TICKS = 12;
    private static final int RING_LIFE_TICKS = 5;
    private static final int DISC_TRAIL_TICKS = 2;
    private static final int DISC_TRAIL_LIFE_TICKS = 4;
    private static final int DISC_SPOKES = 3;
    /** Radius of the flying disc: about one block across. */
    public static final float DISC_RADIUS = 0.62f;
    private static final float DISC_SPIN_TURNS_PER_SECOND = 2.5f;

    /** How far the flying disc's spin axis leans from vertical. */
    public static final double DISC_TILT_DEGREES = 55.0;

    private FireBladeVfx() {}

    public static VfxSpec slash(Vec3 eye, Vec3 forward, VfxRamp ramp) {
        double[] look = unit(forward);
        double[][] frame = FireBladeArc.frame(look);
        double[][] local = FireBladeArc.crescentLocal(FireBladeArc.CRESCENT_REACH, SLASH_POINTS);

        List<Vec3> points = new ArrayList<>(local.length);
        for (double[] p : local) {
            points.add(new Vec3(
                    eye.x + frame[0][0] * p[0] + frame[1][0] * p[1] + look[0] * p[2],
                    eye.y + frame[0][1] * p[0] + frame[1][1] * p[1] + look[1] * p[2],
                    eye.z + frame[0][2] * p[0] + frame[1][2] * p[1] + look[2] * p[2]));
        }

        // The plane of the cut: spanned by the slash's diagonal and the look.
        Vec3 diag = points.get(0).subtract(points.get(points.size() - 1));
        Vec3 fwd = new Vec3(look[0], look[1], look[2]);
        Vec3 normal = diag.cross(fwd);
        if (normal.lengthSqr() < 1e-9) normal = new Vec3(0, 1, 0);
        double reach = FireBladeArc.CRESCENT_REACH;
        VfxSpec.Builder spec = VfxSpec.builder()
                // The blade itself (VFX engine): a condensed white-hot crescent mesh in the plane of
                // the cut, fading fast - the "condensing" beat - over a textured flame ribbon.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, eye.add(fwd.scale(reach * 0.12)))
                        .axis(normal.normalize()).side(fwd).radius((float) (reach * 0.92)).length(1.3f)
                        .arc(118f).lifetime(SLASH_LIFE_TICKS - 1).ramp(ramp).intensity(1.5f))
                .ribbon(new VfxSpec.Ribbon(points, 0.55f, SLASH_LIFE_TICKS, ramp, 1.8f));
        FireLook.release(spec, eye.add(fwd.scale(0.8)), fwd, ramp, 0.4f);
        spec.emitter(VfxSpec.Emitter.line(points.get(0), points.get(points.size() - 1)).radius(0.3f)
                .sprite(VfxSprite.SPARK.id()).count(6).speed(0.25f).lifetime(8).ramp(ramp));
        // Embers shed along the cut (every other point, so the burst follows the curve).
        for (int i = 0; i < points.size(); i += 4) {
            spec.emitter(VfxSpec.Emitter.point(points.get(i))
                    .radius(0.12f)
                    .count(4)
                    .speed(0.04f)
                    .scale(0.8f)
                    .lifetime(EMBER_LIFE_TICKS)
                    .ramp(ramp));
        }
        spec.heat(points.get(points.size() / 2), 0.5f);
        return spec.build();
    }

    public static VfxSpec discThrow(Vec3 at, Vec3 forward, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, forward, 25f)
                        .count(10)
                        .speed(0.12f)
                        .scale(0.9f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .heat(at, 0.4f);
        return FireLook.windup(b, at, ramp, 0.6f).build();
    }

    public static VfxSpec discFlight(VfxRamp ramp, float power) {
        return discFlight(ramp, power, new Vec3(0, 0, 1));
    }

    /**
     * The flying disc, tilted toward its travel: its spin axis leans {@link #DISC_TILT_DEGREES}
     * from vertical about the travel direction, so it reads as a whirling blade from the side and
     * from behind instead of a flat line seen edge on.
     */
    public static VfxSpec discFlight(VfxRamp ramp, float power, Vec3 travel) {
        float p = clamp(power);
        Vec3 t = new Vec3(travel.x, 0, travel.z);
        Vec3 side = t.lengthSqr() < 1e-9 ? new Vec3(1, 0, 0) : new Vec3(-t.z, 0, t.x).normalize();
        double tilt = Math.toRadians(DISC_TILT_DEGREES);
        Vec3 spinAxis = new Vec3(0, Math.cos(tilt), 0).add(side.scale(Math.sin(tilt)));
        // Two in-plane directions, to place the spokes.
        Vec3 u = spinAxis.cross(new Vec3(travel.x, travel.y, travel.z));
        if (u.lengthSqr() < 1e-9) u = spinAxis.cross(new Vec3(1, 0, 0));
        u = u.normalize();
        Vec3 v = spinAxis.cross(u).normalize();
        float r = DISC_RADIUS + p * 0.06f;

        VfxSpec.Builder b = VfxSpec.builder()
                // The faint filled body of the disc.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, Vec3.ZERO).axis(spinAxis)
                        .radius(r).length(r * 0.9f).arc(359f).spin(0f)
                        .lifetime(4).ramp(ramp).intensity(1.0f))
                // The bright rim: a thin full ring.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, Vec3.ZERO).axis(spinAxis)
                        .radius(r * 1.05f).length(r * 0.16f).arc(359f).spin(0f)
                        .lifetime(4).ramp(ramp).intensity(1.6f));
        // Flame spokes: three swept blades that turn on the disc, so it reads as spinning.
        for (int k = 0; k < DISC_SPOKES; k++) {
            double a = Math.PI * 2 * k / DISC_SPOKES;
            Vec3 dir = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            b.mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, Vec3.ZERO).axis(spinAxis).side(dir)
                    .radius(r * 0.96f).length(r * 0.7f).arc(110f).spin(DISC_SPIN_TURNS_PER_SECOND)
                    .lifetime(4).ramp(ramp).intensity(1.4f));
        }
        return b
                // The hot core.
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).radius(0.16f + p * 0.05f).lifetime(4).ramp(ramp)
                        .intensity(1.5f))
                // Sparks thrown off the rim.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, spinAxis, r)
                        .count(2 + Math.round(p * 2f))
                        .speed(0.05f)
                        .scale(0.7f + p * 0.3f)
                        .lifetime(RING_LIFE_TICKS)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.05f)
                        .count(2)
                        .speed(0f)
                        .scale(1.0f + p * 0.4f)
                        .lifetime(RING_LIFE_TICKS)
                        .ramp(ramp))
                // A SHORT tail only: the disc is the picture, not a streak behind it.
                .ribbon(VfxSpec.Ribbon.anchorTrail(DISC_TRAIL_TICKS, 0.16f + p * 0.1f, DISC_TRAIL_LIFE_TICKS, ramp,
                        0.9f + p * 0.2f))
                .heat(Vec3.ZERO, 0.3f + p * 0.3f)
                .build();
    }

    /**
     * Where the disc bites (a creature or a wall): a white crack flash, a shock ring in the plane of
     * the disc, sparks flung wide and a small ball of flame. Pierced creatures each get one.
     */
    public static VfxSpec discImpact(Vec3 at, VfxRamp ramp, float power) {
        float p = clamp(power);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(1.1f + 0.6f * p).lifetime(5).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at).axis(new Vec3(0, 1, 0)).radius(1.6f + 0.5f * p)
                        .length(0.35f).lifetime(7).ramp(ramp).intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, at).radius(0.35f + 0.2f * p).lifetime(7).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).sprite(VfxSprite.SPARK.id())
                        .count(14 + Math.round(8 * p)).speed(0.42f).scale(1f).lifetime(10).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(at, 0.15f).count(6).speed(0.08f).scale(1.2f)
                        .lifetime(12).ramp(ramp))
                .heat(at, 0.7f);
        return b.build();
    }

    private static double[] unit(Vec3 v) {
        double len = v.length();
        if (!(len > 1e-9) || !Double.isFinite(len)) return new double[] {0, 0, 1};
        return new double[] {v.x / len, v.y / len, v.z / len};
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
