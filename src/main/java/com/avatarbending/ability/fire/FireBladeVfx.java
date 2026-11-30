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
    private static final int TRAIL_TICKS = 8;
    private static final int TRAIL_LIFE_TICKS = 10;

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
                        .axis(normal.normalize()).side(fwd).radius((float) (reach * 0.92)).length(0.95f)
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
        VfxSpec.Builder b = VfxSpec.builder();
        FireLook.windup(b, at, ramp, 0.6f);
        return b
                .emitter(VfxSpec.Emitter.cone(at, forward, 25f)
                        .count(10)
                        .speed(0.12f)
                        .scale(0.9f)
                        .lifetime(EMBER_LIFE_TICKS)
                        .ramp(ramp))
                .heat(at, 0.4f)
                .build();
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
        return VfxSpec.builder()
                // The pinwheel (VFX engine): a near-full spinning crescent with motion ghosts, flat
                // (normal = up), and a small hot hub, drawn by the disc's renderer.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, Vec3.ZERO).axis(spinAxis)
                        .radius(0.62f + p * 0.18f).length(0.32f + p * 0.08f).arc(300f).spin(3.2f)
                        .lifetime(4).ramp(ramp).intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).radius(0.13f + p * 0.05f).lifetime(4).ramp(ramp))
                // Sparks thrown off the rim.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, new Vec3(0, 1, 0), 0.5f + p * 0.15f)
                        .count(2 + Math.round(p * 2f))
                        .speed(0.03f)
                        .scale(0.7f + p * 0.3f)
                        .lifetime(RING_LIFE_TICKS)
                        .ramp(ramp))
                // The hot core.
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.05f)
                        .count(2)
                        .speed(0f)
                        .scale(1.0f + p * 0.4f)
                        .lifetime(RING_LIFE_TICKS)
                        .ramp(ramp))
                .ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, 0.2f + p * 0.2f, TRAIL_LIFE_TICKS, ramp,
                        0.9f + p * 0.3f))
                .heat(Vec3.ZERO, 0.3f + p * 0.3f)
                .build();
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
