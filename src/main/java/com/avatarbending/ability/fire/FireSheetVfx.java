package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The look of the two flat travelling sheets (Leg Forms' kick wave, Fire Blade's thrown crescent) as
 * {@link VfxSpec} data. Nothing here touches a renderer or the client. The flight effects are
 * ANCHORED sustained effects (every offset is relative to the sheet entity, which flies at the
 * height of the shins or the waist): a horizontal crescent as the leading edge, an upright curtain
 * the width and height of the hit box behind it, a trail ribbon along the real path and a low
 * line of sparks across the width. When a sheet runs out of range it leaves a curling tail
 * ({@link #waveTail}, {@link #crescentTail}); in all it is on screen for about a second.
 */
public final class FireSheetVfx {

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int FLIGHT_LIFE = 4;
    private static final int TRAIL_TICKS = 8;

    private FireSheetVfx() {}

    private static Vec3 flat(Vec3 dir) {
        Vec3 h = new Vec3(dir.x, 0, dir.z);
        return h.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : h.normalize();
    }

    private static Vec3 lateral(Vec3 d) {
        return new Vec3(-d.z, 0, d.x);
    }

    // ---- kick wave ------------------------------------------------------------------------------

    /** The kick wave in flight: a long low sheet (anchored at the sheet's centre). */
    public static VfxSpec waveFlight(VfxRamp ramp, Vec3 travel) {
        Vec3 d = flat(travel);
        Vec3 l = lateral(d);
        float halfW = (float) FireSheetMath.halfWidth(FireSheetMath.WAVE_WIDTH);
        float h = (float) FireSheetMath.WAVE_HEIGHT;
        VfxSpec.Builder b = VfxSpec.builder();
        // Three comets abreast with long tails: from the side they merge into one thick low streak
        // (the sheet's height), from the front they span its width.
        for (double off : new double[] {-0.62, 0.0, 0.62}) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, l.scale(off * halfW)).axis(d).radius(0.46f).length(3.2f)
                    .lifetime(FLIGHT_LIFE).ramp(ramp).intensity(1.3f));
        }
        b
                // The leading edge: a flat crescent bulging forward, lying in the horizontal plane.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, d.scale(-0.2)).axis(UP).side(d)
                        .radius(halfW * 1.08f).length(0.9f).arc(150f).lifetime(FLIGHT_LIFE).ramp(ramp).intensity(1.5f))
                // The body of the sheet: an upright curtain as wide and as high as the hit box.
                .mesh(VfxSpec.Mesh.of(MeshKind.WALL, d.scale(-0.6)).axis(d)
                        .radius(halfW).length(h).lifetime(FLIGHT_LIFE).ramp(ramp).intensity(1.2f))
                // A long tail streaming back along the path.
                .ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, 1.0f, 5, ramp, 1.5f))
                // A low line of embers across the whole width, hugging the ground.
                .emitter(VfxSpec.Emitter.line(l.scale(-halfW).add(0, -0.25, 0), l.scale(halfW).add(0, -0.25, 0))
                        .sprite(VfxSprite.SPARK.id()).count(6).speed(0.03f).scale(0.9f).lifetime(7).ramp(ramp))
                .emitter(VfxSpec.Emitter.line(l.scale(-halfW * 0.8).add(d.scale(-0.8)), l.scale(halfW * 0.8).add(d.scale(-0.8)))
                        .count(3).speed(0.02f).scale(0.9f).lifetime(4).ramp(ramp))
                .heat(Vec3.ZERO, 0.5f);
        return b.build();
    }

    /** The strike beat: a flash at the foot and a burst thrown along the ground. */
    public static VfxSpec waveLaunch(Vec3 at, VfxRamp ramp, Vec3 travel) {
        Vec3 d = flat(travel);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.9f).lifetime(4).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, at.add(d.scale(-0.3))).axis(UP).side(d)
                        .radius(1.2f).length(0.8f).arc(160f).lifetime(5).ramp(ramp).intensity(1.7f))
                .emitter(VfxSpec.Emitter.cone(at, d, 35f).sprite(VfxSprite.SPARK.id())
                        .count(10).speed(0.4f).scale(1f).lifetime(8).ramp(ramp))
                .shake(at, 0.12f, 8f)
                .heat(at, 0.6f)
                .build();
    }

    /** The end of the wave's range: a crescent that curls and fades (the show's curling tail). */
    public static VfxSpec waveTail(Vec3 at, VfxRamp ramp, Vec3 travel) {
        return tail(at, ramp, travel, 1.5f, 1.0f);
    }

    // ---- thrown crescent ------------------------------------------------------------------------

    /** Lean of the claw's plane from the vertical, degrees: a near-vertical arc that still shows from behind. */
    private static final double CLAW_LEAN_DEGREES = 20.0;

    /**
     * One thrown claw arc in flight: a near-vertical curved crescent about {@code CRESCENT_HEIGHT} tall,
     * its curved front edge leading and its horns trailing, a hot narrow edge over a broader body, a
     * ribbon along the path and a line of sparks on the floor.
     */
    public static VfxSpec crescentFlight(VfxRamp ramp, Vec3 travel) {
        Vec3 d = flat(travel);
        Vec3 l = lateral(d);
        float radius = (float) (FireSheetMath.CRESCENT_HEIGHT / 2.0);
        double lean = Math.toRadians(CLAW_LEAN_DEGREES);
        // The plane's normal: sideways, tipped slightly up so the claw is seen from the side and from behind.
        Vec3 normal = l.scale(Math.cos(lean)).add(UP.scale(Math.sin(lean))).normalize();
        float halfW = (float) FireSheetMath.halfWidth(FireSheetMath.CRESCENT_WIDTH);
        return VfxSpec.builder()
                // The body: a broad, saturated claw.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, d.scale(-0.2)).axis(normal).side(d)
                        .radius(radius).length(0.75f).arc(150f).lifetime(FLIGHT_LIFE).ramp(ramp).intensity(1.5f))
                // The hot leading edge, thinner and brighter, on the curved front.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, d.scale(0.1)).axis(normal).side(d)
                        .radius(radius * 1.04f).length(0.3f).arc(140f).lifetime(FLIGHT_LIFE).ramp(ramp).intensity(1.9f))
                // A second, lighter arc just behind it (the claw has thickness).
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, d.scale(-0.55)).axis(normal).side(d)
                        .radius(radius * 0.9f).length(0.5f).arc(150f).lifetime(FLIGHT_LIFE).ramp(ramp).intensity(1.2f))
                .ribbon(VfxSpec.Ribbon.anchorTrail(5, 0.5f, 5, ramp, 1.5f))
                .emitter(VfxSpec.Emitter.line(l.scale(-halfW * 0.8).add(0, -radius * 0.9, 0), l.scale(halfW * 0.8).add(0, -radius * 0.9, 0))
                        .sprite(VfxSprite.SPARK.id()).count(5).speed(0.03f).scale(0.9f).lifetime(7).ramp(ramp))
                .heat(Vec3.ZERO, 0.5f)
                .build();
    }

    public static VfxSpec crescentTail(Vec3 at, VfxRamp ramp, Vec3 travel) {
        return tail(at, ramp, travel, 1.75f, 1.2f);
    }

    /**
     * A small ring of flame at the caster's waist on the swing (cast-time effect, held to the strike beat
     * by the client): only {@link FireSheetMath#WRAP_RADIUS} across so that the vertical slash and the
     * thrown claw stay the picture.
     */
    public static VfxSpec wrap(Vec3 waist, Vec3 forward, VfxRamp ramp) {
        Vec3 d = flat(forward);
        Vec3 l = lateral(d);
        float radius = (float) FireSheetMath.WRAP_RADIUS;
        List<Vec3> swirl = new ArrayList<>();
        int n = 7;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(-110 + 220.0 * i / (n - 1));
            double r = radius * 0.9;
            swirl.add(waist.add(l.scale(-Math.sin(a) * r)).add(d.scale(Math.cos(a) * r)));
        }
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, waist).axis(UP).side(d)
                        .radius(radius).length(0.35f).arc(220f).lifetime(6).ramp(ramp).intensity(1.1f))
                .ribbon(new VfxSpec.Ribbon(swirl, 0.3f, 6, ramp, 1.2f))
                .heat(waist, 0.4f)
                .build();
    }

    // ---- shared ---------------------------------------------------------------------------------

    private static VfxSpec tail(Vec3 at, VfxRamp ramp, Vec3 travel, float radius, float scale) {
        Vec3 d = flat(travel);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, at).axis(UP).side(d)
                        .radius(radius).length(0.8f * scale).arc(240f).spin(1.2f).lifetime(10).ramp(ramp).intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at.add(0, -0.3, 0)).axis(UP)
                        .radius(radius * 1.2f).length(0.4f).lifetime(10).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(at, UP, radius * 0.7f).sprite(VfxSprite.SPARK.id())
                        .count(10).speed(0.08f).scale(0.9f).lifetime(10).ramp(ramp))
                .heat(at, 0.4f)
                .build();
    }

    /** Where a sheet cuts a creature or hits a wall: a flash and a spray of sparks. */
    public static VfxSpec sheetImpact(Vec3 at, VfxRamp ramp, Vec3 travel) {
        Vec3 d = flat(travel);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(1.1f).lifetime(5).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, at).radius(0.5f).lifetime(7).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, d, 70f).sprite(VfxSprite.SPARK.id())
                        .count(16).speed(0.35f).scale(1f).lifetime(10).ramp(ramp))
                .heat(at, 0.6f)
                .build();
    }
}
