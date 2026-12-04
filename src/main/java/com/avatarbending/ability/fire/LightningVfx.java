package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The look of Lightning as data (Fire spec ability 13); builds {@link VfxSpec}s only, nothing here
 * touches a renderer or the client. Master tier is the only tier that can cast it, so there is no
 * ramp choice to make: everything uses {@link VfxRamp#LIGHTNING} (white flash, then violet to
 * blue - Azula's blue-white lightning; the orange ramp would be wrong and BLUE_FIRE reads as flame).
 *
 * <p>Deviation (labelled): the plan spawned a real vanilla {@code LightningBolt} at the impact for
 * its sound and look. A vanilla bolt, even {@code setVisualOnly(true)}, still runs
 * {@code clearCopperOnLightningStrike} and powers lightning rods at the strike point through plain
 * {@code setBlockAndUpdate} - a world edit that bypasses {@code FireWorldEdit}'s spawn-protection,
 * border and claim checks. So the stroke is drawn here instead (a sky-to-ground jagged ribbon from
 * {@link LightningBoltPath}) with vanilla thunder sounds, and ALL damage and ignition stay under
 * this mod's rules.
 *
 * <ul>
 *   <li>{@link #cast}: one-shot at the raised hand when the bolt is released - crackling sparks and
 *       a short arc. A player-emitter play at cast time is the cast start, which is what carries the
 *       release clip to every viewer.</li>
 *   <li>{@link #flight}: ANCHORED sustained effect on the travelling bolt: a white-hot core, sparks
 *       and a short trail ribbon along its real path.</li>
 *   <li>{@link #impact}: one-shot where the bolt lands - a jagged stroke falling out of the sky, two
 *       forks, a spark burst, a flash and a strong heat pulse.</li>
 *   <li>{@link #fizzle}: a small spark puff where the bolt ran out of range.</li>
 *   <li>{@link #stance}: the redirection stance - an ANCHORED sustained effect on the bender: a
 *       ring of sparks around the torso and a crackling core (Iroh's circuit through the stomach).</li>
 *   <li>{@link #stanceCast}: the one-shot at the start of the stance (carries its release clip).</li>
 *   <li>{@link #absorb}: the one-shot flash when a strike is turned away.</li>
 * </ul>
 * {@code power} (0 to 1, clamped, NaN as 0) is the charge: a stronger bolt is wider and brighter.
 */
public final class LightningVfx {

    /** How high above the strike point the stroke starts. */
    public static final double SKY_HEIGHT = 16.0;
    private static final int STROKE_SEGMENTS = 10;
    private static final int STROKE_LIFE_TICKS = 8;
    private static final int SPARK_LIFE_TICKS = 6;
    private static final int TRAIL_TICKS = 4;

    /** Ticks the resolved channel stays on screen (about 1.8 s: full strength for 60%, then it fades). */
    public static final int CHANNEL_TICKS = 36;

    private LightningVfx() {}

    public static VfxSpec cast(Vec3 hand, Vec3 forward, float power) {
        float p = clamp(power);
        Vec3 dir = unit(forward);
        VfxSpec.Builder spec = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(hand, 0.3f)
                        .count(12 + Math.round(p * 12f))
                        .speed(0.08f)
                        .scale(0.8f + p * 0.4f)
                        .lifetime(SPARK_LIFE_TICKS)
                        .ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.cone(hand, dir, 30f)
                        .count(8)
                        .speed(0.3f)
                        .scale(0.7f)
                        .lifetime(SPARK_LIFE_TICKS)
                        .ramp(VfxRamp.LIGHTNING))
                .heat(hand, 0.8f)
                // VFX engine: the snap - a flash at the two fingers and a branching bolt leaping out.
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, hand).radius(1.1f + p * 0.6f).lifetime(4).ramp(VfxRamp.LIGHTNING))
                .mesh(VfxSpec.Mesh.of(MeshKind.BOLT, hand).axis(dir).length(3.0f).radius(0.08f + p * 0.05f)
                        .lifetime(5).ramp(VfxRamp.LIGHTNING).intensity(1.5f))
                .shake(hand, 0.12f + p * 0.1f, 8f);
        spec.ribbon(new VfxSpec.Ribbon(toPoints(LightningBoltPath.stroke(vec(hand), vec(hand.add(dir.scale(2.2))),
                6, 0.25, LightningBoltPath.seedFor(hand.x, hand.y, hand.z))),
                0.22f, 5, VfxRamp.LIGHTNING, 2.5f));
        return spec.build();
    }

    public static VfxSpec flight(float power) {
        return flight(power, 1f);
    }

    /** {@link #flight(float)} with the sprites scaled (a redirected bolt leaves with small ones: the flash is {@link #release}'s). */
    public static VfxSpec flight(float power, float size) {
        float p = clamp(power);
        return VfxSpec.builder()
                // The bolt is instant: the full channel is drawn by {@link #channel} when it resolves.
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO)
                        .radius(0.04f)
                        .count(2)
                        .speed(0f)
                        .scale((1.2f + p * 0.6f) * size)
                        .lifetime(4)
                        .ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.25f)
                        .count(3 + Math.round(p * 3f))
                        .speed(0.12f)
                        .scale(0.6f)
                        .lifetime(SPARK_LIFE_TICKS)
                        .ramp(VfxRamp.LIGHTNING))
                .ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, 0.14f + p * 0.16f, 5, VfxRamp.LIGHTNING, 2.2f))
                .heat(Vec3.ZERO, 0.6f + p * 0.5f)
                .build();
    }

    /**
     * The resolved bolt: the WHOLE jagged channel from the hand to where it ended, drawn at once and
     * held about 1.8 s (the client re-shapes it every 2 ticks, so it crackles), with 3-5 short side
     * branches, a white core in a cyan rim, and a white flash across the fingers.
     */
    public static VfxSpec channel(Vec3 hand, Vec3 end, float power) {
        return channel(hand, end, power, 1f);
    }

    /** {@link #channel(Vec3, Vec3, float)} with the flash at the fingers scaled (a redirected bolt leaves with a small one). */
    public static VfxSpec channel(Vec3 hand, Vec3 end, float power, float flashScale) {
        float p = clamp(power);
        Vec3 d = end.subtract(hand);
        float len = (float) Math.min(127.0, d.length());
        if (len < 0.3f) return VfxSpec.builder().mesh(VfxSpec.Mesh.of(MeshKind.FLASH, hand).radius(0.9f + p * 0.3f)
                .lifetime(5).ramp(VfxRamp.LIGHTNING)).build();
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.BOLT, hand).axis(d).length(len).radius(0.09f + p * 0.05f)
                        .lifetime(CHANNEL_TICKS).ramp(VfxRamp.LIGHTNING).intensity(2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, hand).radius((0.9f + p * 0.3f) * flashScale).lifetime(6).ramp(VfxRamp.LIGHTNING))
                .build();
    }

    public static VfxSpec impact(Vec3 point, float power) {
        return impact(point, power, true);
    }

    /** The strike point when the whole channel from the hand is drawn: the flash, ring, sparks and heat only,
     *  with no stroke falling from the sky (the show has none). */
    public static VfxSpec impactAtEnd(Vec3 point, float power) {
        return impact(point, power, false);
    }

    private static VfxSpec impact(Vec3 point, float power, boolean withSky) {
        float p = clamp(power);
        long seed = LightningBoltPath.seedFor(point.x, point.y, point.z);
        double[] ground = vec(point);
        // The main stroke falls out of the sky onto the strike point, leaning a little.
        double[] sky = {point.x + 1.2, point.y + SKY_HEIGHT, point.z - 0.8};
        double[][] main = LightningBoltPath.stroke(sky, ground, STROKE_SEGMENTS, 1.1, seed);
        VfxSpec.Builder spec = VfxSpec.builder();
        if (withSky) spec.ribbon(new VfxSpec.Ribbon(toPoints(main), 0.45f + p * 0.35f, STROKE_LIFE_TICKS,
                        VfxRamp.LIGHTNING, 3.2f));
        // Two forks leaving the stroke at about 40% and 65% of its height, thinner and shorter.
        for (int fork = 0; withSky && fork < 2; fork++) {
            double[] start = main[fork == 0 ? 6 : 4];
            double side = fork == 0 ? 1.0 : -1.0;
            double[] end = {start[0] + 2.5 * side, start[1] - 3.5, start[2] + 2.0 * side};
            spec.ribbon(new VfxSpec.Ribbon(toPoints(LightningBoltPath.stroke(start, end, 4, 0.5, seed + 1 + fork)),
                    0.18f, STROKE_LIFE_TICKS - 2, VfxRamp.LIGHTNING, 2.2f));
        }
        // VFX engine: a crackling branched stroke from the sky, a blinding flash, a ground ring and a jolt.
        if (withSky) spec.mesh(VfxSpec.Mesh.of(MeshKind.BOLT, new Vec3(sky[0], sky[1], sky[2]))
                        .axis(point.subtract(sky[0], sky[1], sky[2])).length((float) SKY_HEIGHT + 1f)
                        .radius(0.22f + p * 0.12f).lifetime(STROKE_LIFE_TICKS).ramp(VfxRamp.LIGHTNING).intensity(2f));
        spec.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, point).radius(2.4f + p * 1.6f).lifetime(5).ramp(VfxRamp.LIGHTNING))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, point.add(0, 0.1, 0)).axis(new Vec3(0, 1, 0))
                        .radius(3.0f + p * 2f).length(0.6f).lifetime(8).ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.sphere(point, 0.2f).sprite(VfxSprite.SPARK.id()).count(16 + Math.round(p * 10f))
                        .speed(0.45f).lifetime(10).ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.sphere(point, 0.4f).sprite(VfxSprite.SMOKE.id()).count(4).speed(0.04f)
                        .scale(1.4f).lifetime(34).ramp(VfxRamp.SMOKE).emissive(0f))
                .shake(point, 0.45f + p * 0.3f, 28f, VfxSpec.ShakeKind.EXPLOSION);
        spec.emitter(VfxSpec.Emitter.sphere(point, 0.2f)
                        .count(10 + Math.round(p * 10f))
                        .speed(0.2f)
                        .scale(1.0f + p * 0.5f)
                        .lifetime(10)
                        .ramp(VfxRamp.LIGHTNING))
                // The flash: a few huge short-lived sprites at the strike.
                .emitter(VfxSpec.Emitter.point(point)
                        .radius(0.1f)
                        .count(3)
                        .speed(0f)
                        .scale(3.0f + p * 1.5f)
                        .lifetime(4)
                        .ramp(VfxRamp.LIGHTNING))
                .heat(point, 2.0f + p * 1.5f);
        return spec.build();
    }

    public static VfxSpec fizzle(Vec3 point, float power) {
        float p = clamp(power);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(point, 0.1f)
                        .count(6 + Math.round(p * 4f))
                        .speed(0.1f)
                        .scale(0.7f)
                        .lifetime(SPARK_LIFE_TICKS + 2)
                        .ramp(VfxRamp.LIGHTNING))
                .build();
    }

    /** The sustained effect of the redirection stance; every offset is relative to the bender. */
    public static VfxSpec stance() {
        Vec3 torso = new Vec3(0, 1.0, 0);
        return VfxSpec.builder()
                // A charge held in the body, ready to be guided through: a small crackling orb.
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, torso).radius(0.15f).lifetime(6).ramp(VfxRamp.LIGHTNING)
                        .intensity(0.6f))
                .emitter(VfxSpec.Emitter.ring(torso, new Vec3(0, 1, 0), 0.8f)
                        .count(3)
                        .speed(0.03f)
                        .scale(0.4f)
                        .lifetime(SPARK_LIFE_TICKS)
                        .ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.point(torso)
                        .radius(0.35f)
                        .count(2)
                        .speed(0.02f)
                        .scale(0.9f)
                        .lifetime(SPARK_LIFE_TICKS)
                        .ramp(VfxRamp.LIGHTNING))
                .heat(torso, 0.5f)
                .build();
    }

    /** One-shot at the moment the stance is taken; stamped with the variant's id it carries the
     *  stance's release clip to every viewer. */
    public static VfxSpec stanceCast(Vec3 center) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(center, new Vec3(0, 1, 0), 0.9f)
                        .count(14)
                        .speed(0.05f)
                        .scale(0.45f)
                        .lifetime(10)
                        .ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.sphere(center, 0.4f)
                        .count(10)
                        .speed(0.1f)
                        .scale(0.8f)
                        .lifetime(SPARK_LIFE_TICKS)
                        .ramp(VfxRamp.LIGHTNING))
                .heat(center, 0.8f)
                .build();
    }

    /**
     * The turned-away strike: the incoming bolt's last stretch reaching the catching hand's fingertips,
     * with a small flash there. The charge's run through the body is drawn frame by frame by
     * {@link #arcHead}; the new bolt leaves later ({@link #release}).
     *
     * @param feet     where the bender stands
     * @param yaw      the bender's look yaw (degrees)
     * @param incoming the direction the incoming bolt was travelling (any non-zero vector)
     */
    public static VfxSpec absorb(Vec3 feet, float yaw, Vec3 incoming) {
        double[][] local = LightningCurve.redirectPath(0);
        Vec3 in = unit(incoming);
        Vec3 tipIn = world(local[0], feet, yaw);
        Vec3 belly = world(local[4], feet, yaw);
        long seed = LightningBoltPath.seedFor(feet.x, feet.y, feet.z);
        VfxSpec.Builder spec = VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(toPoints(LightningBoltPath.stroke(vec(tipIn.subtract(in.scale(7.0))),
                        vec(tipIn), 8, 0.7, seed)), 0.2f, ABSORB_STROKE_TICKS, VfxRamp.LIGHTNING, 3.0f));
        // Small flashes only: the caster stays visible every frame (the travelling arc is the show).
        spec.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, tipIn).radius(0.3f).lifetime(3).ramp(VfxRamp.LIGHTNING))
                .shake(belly, 0.12f, 6f)
                .emitter(VfxSpec.Emitter.sphere(tipIn, 0.12f).count(6).speed(0.15f).scale(0.5f).lifetime(6)
                        .ramp(VfxRamp.LIGHTNING))
                .heat(belly, 0.4f);
        return spec.build();
    }

    /** Where the redirected bolt leaves: the out-hand's fingertips at the end of the lunge (world space). */
    public static Vec3 outTip(Vec3 feet, float yaw) {
        double[][] local = LightningCurve.redirectPath(LightningCurve.LUNGE_TICKS);
        return world(local[local.length - 1], feet, yaw);
    }

    /** Where the incoming bolt is caught: the catching hand's fingertips (world space). */
    public static Vec3 catchTip(Vec3 feet, float yaw) {
        return world(LightningCurve.redirectPath(0)[0], feet, yaw);
    }

    /** The moment the new bolt leaves the out-hand: a white flash and sparks along the look. */
    public static VfxSpec release(Vec3 tip, Vec3 forward) {
        Vec3 dir = unit(forward);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, tip).radius(0.45f).lifetime(4).ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.cone(tip, dir, 30f).count(10).speed(0.3f).scale(0.7f)
                        .lifetime(SPARK_LIFE_TICKS).ramp(VfxRamp.LIGHTNING))
                .shake(tip, 0.15f, 8f)
                .heat(tip, 0.6f)
                .build();
    }

    /** How far the grabbed bolt's drawn channel reaches up into the sky, blocks. */
    public static final double GRAB_CHANNEL_LENGTH = 30.0;

    /**
     * The wrist grab: the caster's wrist is seized and forced up. A white-blue flash at the grabbed hand and a
     * stroke of lightning leaving at the forced angle (the bolt itself is drawn by its own effect).
     */
    public static VfxSpec wristGrab(Vec3 wrist, Vec3 newDir) {
        Vec3 dir = unit(newDir);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, wrist).radius(0.9f).lifetime(6).ramp(VfxRamp.LIGHTNING))
                .mesh(VfxSpec.Mesh.of(MeshKind.BOLT, wrist).axis(dir).length(2.5f).radius(0.06f).lifetime(4)
                        .ramp(VfxRamp.LIGHTNING).intensity(2.5f))
                .emitter(VfxSpec.Emitter.cone(wrist, dir, 45f).count(14).speed(0.3f).scale(0.7f)
                        .lifetime(SPARK_LIFE_TICKS).ramp(VfxRamp.LIGHTNING))
                .shake(wrist, 0.2f, 8f)
                .heat(wrist, 0.5f)
                .build()
                .and(channel(wrist, wrist.add(dir.scale(GRAB_CHANNEL_LENGTH)), 1f));
    }

    /** Ticks the absorb's incoming stroke stays bright (short: the arc is the show). */
    public static final int ABSORB_STROKE_TICKS = 6;
    /** Samples along the lit part of the body path. */
    private static final int ARC_SAMPLES = 18;
    /** Sideways crackle of the arc, blocks. */
    private static final double ARC_JITTER = 0.05;

    /**
     * One frame of the charge's run through the body, {@code tick} ticks after the catch: a thick bright arc
     * from the catching hand's fingertips along {@link LightningCurve#redirectPath} (the arms move with the
     * animation) up to a head that runs down the arm, through the stomach and up the other arm to the
     * out-hand's fingertips within {@link LightningCurve#ARC_TRAVEL_TICKS} ticks; after that the whole path
     * stays lit while the out-hand's fingertips swell with the gathered charge. Played every tick.
     */
    public static VfxSpec arcHead(Vec3 feet, float yaw, int tick) {
        double[][] local = LightningCurve.redirectPath(tick);
        double end = Math.max(0.0, Math.min(1.0, (tick + 1) / (double) LightningCurve.ARC_TRAVEL_TICKS));
        List<Vec3> pts = new ArrayList<>(ARC_SAMPLES);
        java.util.Random rnd = new java.util.Random(tick * 7919L + 17);
        for (int i = 0; i < ARC_SAMPLES; i++) {
            double t = end * i / (ARC_SAMPLES - 1);
            Vec3 p = world(LightningCurve.pathPoint(local, t), feet, yaw);
            boolean ends = i == 0 || i == ARC_SAMPLES - 1;
            pts.add(ends ? p : p.add((rnd.nextDouble() - 0.5) * 2 * ARC_JITTER,
                    (rnd.nextDouble() - 0.5) * 2 * ARC_JITTER, (rnd.nextDouble() - 0.5) * 2 * ARC_JITTER));
        }
        Vec3 head = pts.get(ARC_SAMPLES - 1);
        Vec3 outTip = world(local[local.length - 1], feet, yaw);
        float swell = Math.max(0f, (tick - LightningCurve.ARC_TRAVEL_TICKS) / (float) (LightningCurve.ARC_TICKS - LightningCurve.ARC_TRAVEL_TICKS));
        VfxSpec.Builder spec = VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(pts, ARC_WIDTH, 3, VfxRamp.LIGHTNING, 3.5f))
                .ribbon(new VfxSpec.Ribbon(pts, ARC_WIDTH * 1.8f, 3, VfxRamp.LIGHTNING, 0.9f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, head).radius(0.22f).lifetime(3).ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.sphere(head, 0.06f).count(3).speed(0.08f).scale(0.5f)
                        .lifetime(SPARK_LIFE_TICKS).ramp(VfxRamp.LIGHTNING));
        // Crackling bolt strokes along the lit path (6 spans), so it reads as lightning running along the body.
        for (int a = 0; a + 3 < ARC_SAMPLES; a += 3) {
            Vec3 from = pts.get(a), to = pts.get(a + 3);
            if (to.distanceToSqr(from) < 1e-4) continue;
            spec.mesh(VfxSpec.Mesh.of(MeshKind.BOLT, from).axis(to.subtract(from)).length((float) from.distanceTo(to))
                    .radius(0.05f).lifetime(3).ramp(VfxRamp.LIGHTNING).intensity(2.5f));
        }
        if (swell > 0f) spec.mesh(VfxSpec.Mesh.of(MeshKind.ORB, outTip).radius(0.1f + 0.15f * swell).lifetime(3)
                .ramp(VfxRamp.LIGHTNING).intensity(1.0f + 0.5f * swell));
        return spec.build();
    }

    /** Width of the arc's bright core, blocks (the show's arc is a thick white line, about a fifth of a block). */
    public static final float ARC_WIDTH = 0.16f;

    private static Vec3 world(double[] local, Vec3 feet, float yaw) {
        double[] w = LightningCurve.toWorld(local, feet.x, feet.y, feet.z, yaw);
        return new Vec3(w[0], w[1], w[2]);
    }

    private static List<Vec3> toPoints(double[][] pts) {
        List<Vec3> out = new ArrayList<>(pts.length);
        for (double[] p : pts) out.add(new Vec3(p[0], p[1], p[2]));
        return out;
    }

    private static double[] vec(Vec3 v) {
        return new double[] {v.x, v.y, v.z};
    }

    private static Vec3 unit(Vec3 v) {
        double len = v.length();
        if (!(len > 1e-9) || !Double.isFinite(len)) return new Vec3(0, 0, 1);
        return v.scale(1.0 / len);
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
