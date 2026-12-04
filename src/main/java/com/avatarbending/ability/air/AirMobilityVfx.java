package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirScooterConstruct;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * How the air MOBILITY techniques look (Plan 4B Tasks 14, 19, 20, 24, 26): Wind Run, Air Scooter,
 * Air Spout, Spiritual Projection and unassisted flight. Composed ONLY from {@link AirVfx}'s public
 * vocabulary (puff, gust cone, streak trail, swirl ring, vortex shell, sphere, dust swirl, burst)
 * plus vanilla water sprites, so a re-skin of the vocabulary re-skins these too. A separate class
 * so the lanes that append air looks in parallel never edit the same lines (ruling R-MOB-VFX).
 *
 * <p>Sustained (anchored) specs: offsets from the bender's feet, per-tick counts 1..6. Pure apart
 * from Vec3/ResourceLocation.
 */
public final class AirMobilityVfx {
    public static final ResourceLocation SPLASH = new ResourceLocation("minecraft", "splash");
    public static final ResourceLocation CLOUD = new ResourceLocation("minecraft", "cloud");
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private AirMobilityVfx() {}

    // ------------------------------------------------------------------ Wind Run (Task 14)

    /**
     * The run's start, one-shot, cast-moment: the push-off. Grit kicked up behind the heels, a cone
     * of wind streaks thrown BACK from the hips (the current is generated behind the runner, spec 6)
     * and a short breath off the trailing hands.
     */
    public static VfxSpec windRunStart(Vec3 feet, Vec3 heading, float power) {
        float p = clamp(power);
        Vec3 back = flat(heading).scale(-1);
        Vec3 hips = feet.add(0, 0.9, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        AirVfx.gustCone(b, hips.add(back.scale(0.3)), back.add(0, 0.15, 0), 3.5f + 2f * p, 22f, 0.4f + 0.5f * p);
        AirVfx.dustSwirl(b, feet.add(back.scale(0.4)), 1.0f + 0.6f * p, 8 + Math.round(6 * p));
        b.emitter(VfxSpec.Emitter.cone(feet.add(back.scale(0.3)).add(0, 0.1, 0), back.add(0, 0.4, 0), 30f)
                .sprite(AirVfx.DUST).ramp(VfxRamp.AIR_DUST).radius(0.25f).count(10 + Math.round(8 * p))
                .speed(0.25f + 0.15f * p).scale(1.1f).lifetime(14));
        return AirVfx.puffLook(b, hips.add(back.scale(0.5)).add(0, 0.1, 0), back, 0.5f).build();
    }

    /**
     * ANCHORED, sustained, re-aimed with {@code update} as the runner turns: the wind current
     * behind the runner. A ribbon drawn along the real path (the speed line), wind streaks blown
     * back from the shoulders and hips, curled wisps shed behind, and grit kicked from the heels
     * each tick. On water ({@code water}) the heels throw spray instead of grit; on a wall
     * ({@code wall}) the current streams down the wall behind the climber.
     */
    public static VfxSpec windRunTrail(Vec3 heading, boolean water, boolean wall) {
        return windRunTrail(heading, water, wall, 0);
    }

    /**
     * As above; on the ground each running step also whips up a short curled wisp ribbon at the
     * planted foot, ankle high, trailing about 1.5 blocks behind and curling upward (show: white-tan
     * wisps per step). {@code step} is the running step count: its parity picks the left or right foot,
     * and the wisp's colour alternates between wind and sandy dust.
     */
    public static VfxSpec windRunTrail(Vec3 heading, boolean water, boolean wall, int step) {
        Vec3 back = wall ? new Vec3(0, -1, 0) : flat(heading).scale(-1);
        Vec3 hips = new Vec3(0, 0.9, 0).add(back.scale(0.35));
        // Across water the wake lingers: a long white band on the surface behind the runner (the track it has crossed).
        VfxSpec.Builder b = water ? AirVfx.streakTrail(VfxSpec.builder(), 1.4f, 0.25f, 0.8f, 20, 24, 1.2f)
                : AirVfx.streakTrail(VfxSpec.builder(), 0.9f, 0.25f, 0.8f);
        windCone(b, hips.add(back.scale(-0.2)), back, 2.4f, 0.75f, 0.55f); // the wind current behind the runner
        b.emitter(VfxSpec.Emitter.cone(hips, back, 14f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .radius(0.3f).count(4).speed(0.5f).scale(1.4f).lifetime(8));
        b.emitter(VfxSpec.Emitter.cone(new Vec3(0, 1.4, 0).add(back.scale(0.3)), back, 20f).sprite(AirVfx.WISP)
                .ramp(VfxRamp.AIR).radius(0.2f).count(1).speed(0.18f).scale(0.9f).lifetime(12));
        Vec3 heels = new Vec3(0, 0.1, 0).add(back.scale(0.35));
        if (water) {
            b.emitter(VfxSpec.Emitter.cone(heels, back.add(0, 1.2, 0), 35f).sprite(SPLASH).radius(0.3f)
                    .count(8).speed(0.3f).lifetime(12));
            // the V of the wake: spray thrown out to both sides along the surface and a low foam ridge behind the heels
            Vec3 side = back.cross(UP).lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : back.cross(UP).normalize();
            for (double sgn : new double[] {-1, 1}) {
                b.emitter(VfxSpec.Emitter.cone(heels.add(back.scale(0.6)), back.add(side.scale(sgn * 1.2)).add(0, 0.5, 0), 25f)
                        .sprite(SPLASH).radius(0.2f).count(5).speed(0.3f).lifetime(12));
            }
            b.emitter(VfxSpec.Emitter.cone(heels.add(back.scale(0.8)), back, 20f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR).radius(0.3f)
                    .count(2).speed(0.12f).scale(1.6f).lifetime(14));
        } else if (!wall) {
            footWisp(b, back, step);
            b.emitter(VfxSpec.Emitter.cone(heels, back.add(0, 0.6, 0), 30f).sprite(AirVfx.DUST).ramp(VfxRamp.AIR_DUST)
                    .radius(0.2f).count(1).speed(0.15f).scale(0.9f).lifetime(12));
        }
        return b.build();
    }

    /** A small streak puff where the runner pushes off a wall: a few streaks thrown back toward the wall left behind (no big effect). */
    public static VfxSpec wallKick(Vec3 feet, Vec3 kickDir) {
        Vec3 back = flat(kickDir).scale(-1);
        Vec3 at = feet.add(0, 0.9, 0).add(back.scale(0.35));
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.cone(at, back.add(0, 0.2, 0), 55f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .radius(0.25f).count(9).speed(0.35f).scale(1.2f).lifetime(8));
        b.emitter(VfxSpec.Emitter.cone(at, back, 70f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                .radius(0.2f).count(3).speed(0.12f).scale(1.0f).lifetime(10));
        return b.build();
    }

    /** CONSTANT: how far behind the foot the step wisp trails (blocks) and how high it curls. */
    static final float WISP_TRAIL = 1.6f;
    static final float WISP_CURL = 0.8f;

    /** A curled wisp ribbon off the planted foot on the side {@code step} picks: ankle height, back along the run, curling up. */
    static VfxSpec.Builder footWisp(VfxSpec.Builder b, Vec3 back, int step) {
        Vec3 side = back.cross(UP).lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : back.cross(UP).normalize();
        double sgn = (step & 1) == 0 ? 1 : -1;
        Vec3 foot = side.scale(0.18 * sgn);
        java.util.List<Vec3> pts = java.util.List.of(
                foot.add(0, 0.12, 0).add(back.scale(0.1)),
                foot.add(0, 0.2, 0).add(back.scale(WISP_TRAIL * 0.35)).add(side.scale(0.12 * sgn)),
                foot.add(0, 0.4, 0).add(back.scale(WISP_TRAIL * 0.7)).add(side.scale(0.2 * sgn)),
                foot.add(0, 0.2 + WISP_CURL, 0).add(back.scale(WISP_TRAIL)).add(side.scale(0.05 * sgn)));
        VfxRamp ramp = (step & 2) == 0 ? VfxRamp.AIR : VfxRamp.AIR_DUST;
        b.ribbon(new VfxSpec.Ribbon(pts, 0.22f, 8, ramp, 1.0f));
        return b.emitter(VfxSpec.Emitter.point(foot.add(0, 0.2, 0)).sprite(AirVfx.DUST).ramp(VfxRamp.AIR_DUST)
                .radius(0.1f).count(1).speed(0.06f).scale(0.7f).lifetime(10));
    }

    /**
     * The cannonball, ANCHORED and sustained while it flies: the body balled up inside a spinning
     * sphere of air, a thick trail, streaks torn back off the front.
     */
    public static VfxSpec cannonball(Vec3 heading) {
        Vec3 back = flat(heading).scale(-1);
        Vec3 chest = new Vec3(0, 0.9, 0);
        VfxSpec.Builder b = AirVfx.streakTrail(VfxSpec.builder(), 1.3f, 0.4f, 1f);
        windSphere(b, chest, 1.05f, 3f, 0.9f);
        windBand(b, chest, UP, 1.15f, 0.35f, -4f, 0.8f);
        AirVfx.swirlRing(b, chest, 0.9f, 2, 8);
        AirVfx.sphereLook(b.emitter(VfxSpec.Emitter.cone(chest.add(back.scale(-0.6)), back, 25f)
                .sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.5f).count(3).speed(0.6f).scale(1.2f)
                .lifetime(6)), 0.9f);
        return b.build();
    }

    /** The cannonball's launch, one-shot, cast-moment: a heavy gust thrown back and dust flung round the feet. */
    public static VfxSpec cannonballLaunch(Vec3 feet, Vec3 heading, float power) {
        float p = clamp(power);
        Vec3 back = flat(heading).scale(-1);
        VfxSpec.Builder b = VfxSpec.builder();
        AirVfx.gustCone(b, feet.add(0, 0.9, 0), back.add(0, 0.2, 0), 5f + 2f * p, 30f, 0.8f + 0.2f * p);
        AirVfx.dustSwirl(b, feet, 1.8f, 16);
        AirVfx.swirlRing(b, feet.add(0, 0.9, 0), 0.9f, 8, 8);
        return b.build();
    }

    /** The cannonball striking: a burst at the target, an outward ring at its feet. One-shot. */
    public static VfxSpec cannonballImpact(Vec3 at, Vec3 heading) {
        VfxSpec.Builder b = AirVfx.burst(VfxSpec.builder(), at, 1f);
        AirVfx.gustCone(b, at, flat(heading).add(0, 0.2, 0), 4f, 35f, 1f);
        return AirVfx.dustSwirl(b, at.add(0, -0.8, 0), 2f, 14).build();
    }

    // ------------------------------------------------------------------ Air Scooter (Task 19)

    /** CONSTANT: the scooter ball's radius and centre height (offsets from the ball's base). */
    public static final float BALL_RADIUS = 0.5f;
    private static final Vec3 BALL_CENTRE = new Vec3(0, 0.5, 0);
    /** CONSTANT: the mount's arcs (count, radius from the body, life in ticks) and the dismount's burst (ribbons, life). */
    public static final int MOUNT_ARCS = 4;
    public static final float MOUNT_ARC_RADIUS = 1.0f;
    public static final int MOUNT_ARC_LIFE = 5;
    public static final int DISMOUNT_STREAKS = 11;
    public static final int DISMOUNT_LIFE = 7;

    /**
     * The mount, one-shot, cast-moment: two hands circling at knee height in front of the bender
     * form the sphere - a tight orbit of vortex arcs and wisps drawn into it - and the hop onto it
     * flings a ring of grit off the feet.
     */
    public static VfxSpec scooterMount(Vec3 feet, Vec3 heading, float power) {
        float p = clamp(power);
        Vec3 h = flat(heading);
        double base = Math.atan2(h.z, h.x);
        VfxSpec.Builder b = VfxSpec.builder();
        // Broad off-white arcs traced from the swinging hands (radius ~1 round the body, chest height) down and in
        // to the ball at the feet: they close into the sphere as the arms finish the circle.
        for (int k = 0; k < MOUNT_ARCS; k++) {
            double phase = base + k * (2 * Math.PI / MOUNT_ARCS);
            List<Vec3> pts = new ArrayList<>(8);
            for (int i = 0; i < 8; i++) {
                double t = i / 7.0;
                double ang = phase + t * Math.PI * 0.9;
                double rad = MOUNT_ARC_RADIUS * (1.0 - t) + 0.15 * t;
                pts.add(feet.add(Math.cos(ang) * rad, 1.35 - 0.85 * t, Math.sin(ang) * rad));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, 0.5f, MOUNT_ARC_LIFE, VfxRamp.AIR_STREAK, 1.0f));
        }
        b.emitter(VfxSpec.Emitter.sphere(feet.add(0, 0.5, 0), 0.8f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                .count(8 + Math.round(6 * p)).speed(-0.08f).scale(0.8f).lifetime(8));
        return AirVfx.dustSwirl(b, feet, 1.3f + 0.4f * p, 12).build();
    }

    /**
     * The dismount, one-shot: as the rider leaves, the ball bursts into a spray of curved streak
     * ribbons flung outward from {@code centre} (the ball's centre) that fade in a few ticks.
     */
    public static VfxSpec scooterDismount(Vec3 centre, Vec3 heading) {
        Vec3 h = flat(heading);
        double base = Math.atan2(h.z, h.x);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int k = 0; k < DISMOUNT_STREAKS; k++) {
            double ang = base + k * (2 * Math.PI / DISMOUNT_STREAKS) + 0.2 * (k % 3);
            double len = 1.7 + 0.5 * (k % 3);
            double rise = 0.15 + 0.12 * (k % 4);
            Vec3 from = centre.add(Math.cos(ang) * 0.3, 0, Math.sin(ang) * 0.3);
            Vec3 to = centre.add(Math.cos(ang) * len, rise * len, Math.sin(ang) * len);
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.25 * (k % 2 == 0 ? 1 : -1), 7), 0.3f,
                    DISMOUNT_LIFE - (k % 2), VfxRamp.AIR_STREAK, 1.0f));
        }
        return AirVfx.dustSwirl(b, centre.add(0, -centre.y + 0.05, 0), 1.6f, 14).build();
    }

    /**
     * ANCHORED to the scooter ball, sustained: the spinning sphere of air under the rider - three
     * stacked orbits tracing a ball, wisps drawn into its core, a streak ribbon along its path, grit
     * whipped up where it touches the ground. Hovering ({@code hover}) it also sheds a thin column of
     * wisps beneath it, the air it stands on.
     */
    public static VfxSpec scooterBall(boolean hover) { return scooterBall(hover, false); }

    /** CONSTANT: with a passenger the one ball is grown so it spans under both riders (its top is the caster's footing). */
    public static final float BALL_RADIUS_PASSENGER = 0.85f;

    public static VfxSpec scooterBall(boolean hover, boolean passenger) {
        float r = passenger ? BALL_RADIUS_PASSENGER : BALL_RADIUS;
        Vec3 c = passenger ? new Vec3(0, r, 0) : BALL_CENTRE;
        VfxSpec.Builder b = VfxSpec.builder();
        // A solid, mostly opaque pale-teal sphere (SHELL with length >= 1 is a filled body), not a cage of lines.
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, c).axis(UP).radius(r).length(1f).arc(180f).spin(2f)
                .lifetime(10).ramp(VfxRamp.AIR_TEAL).intensity(1f));
        // Two lighter horizontal swirl bands spinning fast round it, counter-rotating.
        float dy = 0.17f * r / 0.5f;
        float bandR = (float) Math.sqrt(r * r - dy * dy) + 0.02f;
        b.mesh(VfxSpec.Mesh.of(MeshKind.RING, c.add(0, dy, 0)).axis(UP).radius(bandR).length(0.13f * r / 0.5f).spin(5f)
                .lifetime(10).ramp(VfxRamp.AIR).intensity(1f));
        b.mesh(VfxSpec.Mesh.of(MeshKind.RING, c.add(0, -dy, 0)).axis(UP).radius(bandR).length(0.13f * r / 0.5f).spin(-6f)
                .lifetime(10).ramp(VfxRamp.AIR).intensity(1f));
        // A dark round shadow on the ground under it (a hovering ball casts it down the column of air).
        double ground = hover ? -(AirScooterConstruct.HOVER_HEIGHT - 0.02) : 0.0;
        b.mesh(VfxSpec.Mesh.of(MeshKind.POOL, new Vec3(0, ground, 0)).axis(new Vec3(0, 0, 1)).radius(r * 1.1f).length(r * 1.1f)
                .lifetime(10).ramp(VfxRamp.AIR_GREY).intensity(1f));
        // A rolling tan dust trail along the ball's real path, plus grit whipped up where it touches the ground.
        b.ribbon(VfxSpec.Ribbon.anchorTrail(10, 0.55f, 12, VfxRamp.AIR_DUST, 1.0f));
        AirVfx.swirlRing(b, c, r + 0.05f, 1, 8);
        if (hover) {
            b.emitter(VfxSpec.Emitter.line(new Vec3(0, 0, 0), new Vec3(0, -1.0, 0)).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                    .radius(0.15f).count(1).speed(0.03f).scale(0.7f).lifetime(12));
            AirVfx.dustSwirl(b, new Vec3(0, ground, 0), 1.0f, 1);
        } else {
            AirVfx.dustSwirl(b, new Vec3(0, 0.05, 0), 1.0f, 2);
            b.emitter(VfxSpec.Emitter.sphere(new Vec3(0, 0.15, 0), 0.4f).sprite(AirVfx.DUST).ramp(VfxRamp.AIR_DUST)
                    .count(1).speed(0.02f).scale(1.6f).lifetime(14));
        }
        return b.build();
    }

    /**
     * ANCHORED to the scooter ball in wheel mode, sustained, re-aimed as the rider turns: the same
     * sphere grown round the whole body and turning like a wheel along {@code heading} - orbits at
     * three heights, a vertical band of streaks rolling forward over the top, wisps drawn in.
     */
    public static VfxSpec scooterWheel(Vec3 heading) {
        Vec3 h = flat(heading);
        Vec3 side = new Vec3(-h.z, 0, h.x);
        Vec3 centre = new Vec3(0, 1.0, 0);
        float r = 1.15f;
        VfxSpec.Builder b = AirVfx.streakTrail(VfxSpec.builder(), 1.0f, 0.3f, 0.8f);
        windBand(b, centre, side, r, 0.55f, 2.5f, 1.0f);              // the wheel, rolling forward
        windBand(b, centre, side, r * 0.8f, 0.3f, -2f, 0.6f);
        windSphere(b, centre, r * 0.95f, 1.5f, 0.35f);
        AirVfx.vortexShell(b, new Vec3(0, 0.15, 0), r * 0.85f, 1.8f, 1f, 1);
        // The rolling band: streaks thrown tangentially off a vertical circle (top forward, bottom back).
        b.emitter(VfxSpec.Emitter.ring(centre, side, r).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .count(3).speed(0.12f).scale(1.0f).lifetime(6));
        b.emitter(VfxSpec.Emitter.cone(centre.add(0, r, 0), h, 10f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .radius(0.2f).count(2).speed(0.4f).scale(1.0f).lifetime(6));
        b.emitter(VfxSpec.Emitter.sphere(centre, r).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                .count(2).speed(-0.05f).scale(0.9f).lifetime(10));
        return AirVfx.dustSwirl(b, new Vec3(0, 0.05, 0), 1.2f, 1).build();
    }

    /** Where the air wheel cuts a block: chips of air and a puff. One-shot. */
    public static VfxSpec wheelCut(Vec3 at, Vec3 heading) {
        VfxSpec.Builder b = AirVfx.burst(VfxSpec.builder(), at, 0.5f);
        return AirVfx.puffLook(b, at, flat(heading).add(0, 0.3, 0), 0.6f).build();
    }

    // ------------------------------------------------------------------ Air Spout (Task 20)

    /**
     * The spout's rise, one-shot, cast-moment: feet together, the arms spiral down past the hips -
     * wisps wound down round the hips, a ring of grit blown out from under the feet and a column of
     * wind streaks thrown straight up.
     */
    public static VfxSpec spoutRise(Vec3 feet, float power) {
        float p = clamp(power);
        VfxSpec.Builder b = VfxSpec.builder();
        AirVfx.swirlRing(b, feet.add(0, 1.0, 0), 0.6f, 8, 10);
        AirVfx.swirlRing(b, feet.add(0, 0.5, 0), 0.75f, 8, 10);
        AirVfx.dustSwirl(b, feet, 1.8f + 0.6f * p, 16);
        b.emitter(VfxSpec.Emitter.cone(feet, UP, 12f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.5f)
                .count(14 + Math.round(8 * p)).speed(0.6f + 0.2f * p).scale(1.2f).lifetime(10));
        return b.build();
    }

    /** CONSTANTS: the spout column's shape (show, Avatar State rise): radius at the ground and under the feet, and how
     *  much bigger and taller it is in the Avatar State (radius x, extra visual height). */
    static final float SPOUT_GROUND_R = 1.2f;
    static final float SPOUT_FEET_R = 0.35f;
    static final float SPOUT_AVATAR_SCALE = 1.5f;
    static final float SPOUT_AVATAR_EXTRA = 4f;

    public static VfxSpec spoutColumn(float height) { return spoutColumn(height, false, false); }

    /**
     * ANCHORED to the bender, sustained: the spinning column they stand on, from the ground
     * {@code height} blocks below the feet up to the soles. It is a trumpet: {@link #SPOUT_GROUND_R} wide where it
     * meets the ground and {@link #SPOUT_FEET_R} under the feet (the show's rising column), a filled body of two
     * counter-wound cones, 6 to 8 stacked spinning bands and broad spiral ribbons wound up it, with puffs
     * boiling at the foot. {@code sand}: the ground is sand, dirt or gravel, so the column is carried in the dusty
     * tan ramp (sand-loaded, mostly opaque). {@code avatar}: the Avatar State, radius x{@link #SPOUT_AVATAR_SCALE}
     * and the bands climb on {@link #SPOUT_AVATAR_EXTRA} blocks past the feet. Re-sent when the height changes.
     */
    public static VfxSpec spoutColumn(float height, boolean sand, boolean avatar) {
        float h = Math.max(0.5f, Math.min(16f, height));
        float k = avatar ? SPOUT_AVATAR_SCALE : 1f;
        float rg = SPOUT_GROUND_R * k, rf = SPOUT_FEET_R * k;
        float extra = avatar ? SPOUT_AVATAR_EXTRA : 0f;
        VfxRamp lit = sand ? VfxRamp.AIR_SAND : VfxRamp.AIR_BILLOW;
        VfxRamp shade = sand ? VfxRamp.AIR_SAND : VfxRamp.AIR_GREY;
        float bright = sand ? 1.1f : 1.0f;
        Vec3 ground = new Vec3(0, -h, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        // The body: two counter-wound filled cones from the soles (narrow end) down to the ground (wide end).
        float ratio = rf / rg;
        b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, Vec3.ZERO).axis(new Vec3(0, -1, 0)).length(h).radius(rg)
                .arc(360f * ratio).spin(1.6f).lifetime(10).ramp(lit).intensity(bright));
        b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, Vec3.ZERO).axis(new Vec3(0, -1, 0)).length(h * 0.97f).radius(rg * 0.78f)
                .arc(360f * ratio * 0.85f).spin(-2.2f).lifetime(10).ramp(shade).intensity(bright * 0.9f));
        // 6 to 8 stacked spiral bands (spinning rings), widest at the ground, alternating lit and shaded.
        int bands = Math.max(6, Math.min(8, Math.round(h * 1.4f)));
        for (int i = 0; i < bands; i++) {
            float f = (i + 0.5f) / bands; // 0 at the ground, 1 at the soles
            float rad = (rg + (rf - rg) * f) * 1.04f;
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, ground.add(0, h * f, 0)).axis(UP).radius(rad).length(0.34f + 0.2f * (1f - f))
                    .spin(i % 2 == 0 ? 3.0f : -3.4f).lifetime(10).ramp(i % 2 == 0 ? lit : shade).intensity(bright));
        }
        // Avatar State: the column rises on past the feet, banded round the rider.
        for (int i = 0; i < 3 && avatar; i++) {
            float y = 1.0f + i * (extra - 1f) / 2f;
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, y, 0)).axis(UP).radius(rf * 1.5f + 0.15f * i).length(0.4f)
                    .spin(i % 2 == 0 ? -3.0f : 3.4f).lifetime(10).ramp(i % 2 == 0 ? shade : lit).intensity(bright));
        }
        // Broad ribbons wound up it (four lit, four shaded), the loose ones the show peels off the column's edge.
        Vec3 to = new Vec3(0, extra, 0);
        for (int i = 0; i < 5; i++) {
            float ph = (float) (i * 2 * Math.PI / 5);
            b.ribbon(new VfxSpec.Ribbon(AirLook.helix(ground, to, rg * 0.95f, rf * 1.1f, 1.6f, ph, 22), 0.55f * k, 8, lit, 0.9f * bright));
            b.ribbon(new VfxSpec.Ribbon(AirLook.helix(ground, to, rg * 0.8f, rf * 0.9f, 1.6f, ph + (float) (Math.PI / 5), 22),
                    0.45f * k, 8, shade, 0.85f * bright));
        }
        // Grit and puffs at the foot: the ground shows it.
        b.mesh(VfxSpec.Mesh.of(MeshKind.RING, ground.add(0, 0.12, 0)).axis(UP).radius(rg * 1.3f).length(0.45f).spin(2.5f)
                .lifetime(10).ramp(sand ? VfxRamp.AIR_SAND : VfxRamp.AIR_BILLOW).intensity(1.1f));
        if (sand) {
            b.emitter(VfxSpec.Emitter.cone(ground.add(0, 0.3, 0), UP, 22f).sprite(AirVfx.CLOUD).ramp(VfxRamp.AIR_DUST)
                    .radius(rg * 0.8f).count(3).speed(0.14f).scale(1.6f * k).lifetime(18));
        } else {
            AirVfx.billowBurst(b, ground.add(0, 0.3, 0), UP, 22f, rg * 0.8f, 2, 0.14f, 1.5f * k, 18);
        }
        AirVfx.dustSwirl(b, ground.add(0, 0.1, 0), 3.0f * k, 6);
        b.emitter(VfxSpec.Emitter.cone(ground, UP, 6f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK).radius(rf)
                .count(2).speed(0.55f).scale(1.2f).lifetime(Math.max(4, Math.min(30, Math.round(h / 0.55f)))));
        return b.build();
    }

    /**
     * The column's end, one-shot at the ground: a ring of dust billows thrown out and up (the show's round dust cloud),
     * larger in the Avatar State, tan where the ground is sand. {@code ground} is the world point under the rider.
     */
    public static VfxSpec spoutBlast(Vec3 ground, boolean sand, boolean avatar) {
        float k = avatar ? SPOUT_AVATAR_SCALE : 1f;
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < 6; i++) {
            double ang = 2 * Math.PI * (i + 0.5) / 6;
            Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
            Vec3 axis = out.scale(1.6).add(0, 1, 0);
            Vec3 at = ground.add(out.scale(0.8 * k)).add(0, 0.4, 0);
            if (sand) {
                b.emitter(VfxSpec.Emitter.cone(at, axis, 14f).sprite(AirVfx.CLOUD).ramp(VfxRamp.AIR_DUST).radius(0.15f)
                        .count(2).speed(0.2f * k).scale(2.4f * k).lifetime(16));
            } else {
                AirVfx.billowBurst(b, at, axis, 14f, 0.15f, 2, 0.2f * k, 2.4f * k, 16);
            }
        }
        AirVfx.billowRing(b, ground.add(0, 0.5, 0), UP, 1.2f * k, 5, 0.35f * k, 2.0f * k, 16);
        AirVfx.dustSwirl(b, ground.add(0, 0.1, 0), 3.2f * k, 14);
        return b.build();
    }

    /** The board's forming, one-shot, cast-moment: a puff of cloud gathering under the feet. */
    public static VfxSpec boardForm(Vec3 feet) {
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(feet, UP, 0.6f).sprite(CLOUD).count(14).speed(0.04f).lifetime(20))
                .emitter(VfxSpec.Emitter.sphere(feet, 0.6f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR).count(8).speed(-0.03f)
                        .scale(0.9f).lifetime(12));
        return AirVfx.dustSwirl(b, feet, 1.2f, 8).build();
    }

    /**
     * ANCHORED to the bender, sustained: the cloud-like board underfoot (Gyatso air-surfing) - a
     * flat disc of cloud puffs right under the soles, wisps streaming off its tail and a streak
     * ribbon along the path.
     */
    public static VfxSpec board(Vec3 heading) {
        Vec3 f = flat(heading);
        Vec3 back = f.scale(-1);
        Vec3 side = f.cross(UP).lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : f.cross(UP).normalize();
        // The trail: a long band along the path, lingering behind the board.
        VfxSpec.Builder b = AirVfx.streakTrail(VfxSpec.builder(), 0.9f, 0.2f, 0.5f, 14, 20, 1.0f);
        // The board: a solid slab 1.5 blocks long and 0.6 wide under the soles with a swirl outline round it (the heading is where the nose points; the stance is side-on).
        List<Vec3> outline = new ArrayList<>(18);
        for (int i = 0; i <= 16; i++) {
            double a = i / 16.0 * Math.PI * 2;
            outline.add(f.scale(Math.cos(a) * 0.75).add(side.scale(Math.sin(a) * 0.3)).add(0, -0.06, 0));
        }
        b.ribbon(new VfxSpec.Ribbon(outline, 0.24f, 5, VfxRamp.AIR, 3.6f));
        // The solid board: an opaque pale-blue slab 1.5 x 0.6 blocks, thin, under the soles (painted by the wind painter).
        b.mesh(VfxSpec.Mesh.of(MeshKind.POOL, new Vec3(0, -0.1, 0)).axis(f).radius(0.75f).length(0.3f)
                .ramp(VfxRamp.AIR).intensity(1.0f));
        for (float t : new float[] {-0.4f, 0f, 0.4f}) {
            b.emitter(VfxSpec.Emitter.point(f.scale(t * 1.3).add(0, -0.12, 0)).sprite(AirVfx.WISP).ramp(VfxRamp.AIR).radius(0.2f)
                    .count(2).speed(0.004f).scale(1.6f).lifetime(10));
        }
        b.emitter(VfxSpec.Emitter.cone(back.scale(0.8).add(0, -0.1, 0), back, 18f).sprite(AirVfx.WISP)
                .ramp(VfxRamp.AIR).radius(0.25f).count(2).speed(0.15f).scale(1.0f).lifetime(12));
        return b.build();
    }

    /** Cloudbending's gathering, one-shot, cast-moment: wisps and cloud drawn together at {@code at}. */
    public static VfxSpec cloudGather(Vec3 hand, Vec3 at) {
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 1.6f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR).count(18).speed(-0.05f)
                        .scale(2.2f).lifetime(20))
                .emitter(VfxSpec.Emitter.sphere(at, 1.4f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR).count(10).speed(-0.06f)
                        .scale(1.1f).lifetime(14));
        return AirVfx.puffLook(b, hand, at.subtract(hand), 0.6f).build();
    }

    /**
     * ANCHORED to a cloud platform, sustained (offsets from its base centre): a slab of cloud three
     * blocks across - soft overlapping puffs (wisp billboards, not hard-edged squares) on three nested rings
     * across its top and a lumpy body of translucent shells, a soft orbit at its rim.
     */
    public static VfxSpec cloudPlatform(float halfWidth) {
        float k = Math.max(0.5f, Math.min(4f, halfWidth)) / 1.5f;
        VfxSpec.Builder b = VfxSpec.builder();
        // A compact cumulus cushion about 1.5 x 1.0 blocks and 0.5 tall: opaque lumpy puffs (a SHELL with length 1 is
        // painted solid), soft only at the silhouette. No dome, no swirl round it.
        float[][] puffs = {{0f, 0.2f, 0f, 0.45f}, {0.5f, 0.18f, 0.1f, 0.33f}, {-0.5f, 0.18f, -0.1f, 0.35f},
                {0.2f, 0.15f, 0.35f, 0.3f}, {-0.25f, 0.15f, -0.35f, 0.3f}, {0.1f, 0.3f, 0f, 0.3f},
                {0.7f, 0.12f, -0.2f, 0.22f}, {-0.7f, 0.12f, 0.2f, 0.22f}};
        for (float[] q : puffs) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, new Vec3(q[0] * k, q[1], q[2] * k)).axis(UP)
                    .radius(q[3] * k).length(1f).arc(180f).spin(0.05f).lifetime(10).ramp(VfxRamp.AIR).intensity(1.0f));
        }
        return b.build();
    }

    /** A cloud platform dissolving, one-shot. */
    public static VfxSpec cloudDissolve(Vec3 at, float halfWidth) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, Math.max(0.5f, halfWidth)).sprite(AirVfx.WISP).ramp(VfxRamp.AIR).count(24).speed(0.05f).scale(2.0f).lifetime(20))
                .build();
    }

    // ------------------------------------------------------------------ Spiritual Projection (Task 24)

    public static final ResourceLocation END_ROD = new ResourceLocation("minecraft", "end_rod");

    /**
     * ANCHORED to the projected spirit, sustained: a faint light round the translucent figure -
     * a few slow motes of light shed as it drifts and pale wisps trailing behind. Quiet on purpose:
     * the figure itself (its renderer) is the effect.
     */
    public static VfxSpec spiritAura() {
        // A visible wake: a wide ribbon along the path, pale wisps shed down the whole body and
        // motes of light, so the ghost reads at recorder distance and leaves a trail.
        return VfxSpec.builder()
                .ribbon(VfxSpec.Ribbon.anchorTrail(12, 0.7f, 14, VfxRamp.AIR, 1.2f))
                .emitter(VfxSpec.Emitter.line(new Vec3(0, 0.1, 0), new Vec3(0, 1.7, 0)).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .radius(0.3f).count(2).speed(0.02f).scale(1.2f).lifetime(18))
                .emitter(VfxSpec.Emitter.line(new Vec3(0, 0.2, 0), new Vec3(0, 1.5, 0)).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.35f).count(2).speed(0.04f).scale(1.0f).lifetime(14))
                .build();
    }

    /**
     * The spirit leaving the seated body, one-shot, cast-moment: the out-breath - motes of light
     * lifting off the crown and wisps settling round the folded legs. No gust: nothing else moves.
     */
    public static VfxSpec spiritLeave(Vec3 feet) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(feet.add(0, 1.0, 0), UP, 20f).sprite(END_ROD).radius(0.3f).count(4)
                        .speed(0.06f).lifetime(24))
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 0.7f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(10).speed(0.01f).scale(1.0f).lifetime(20))
                .build();
    }

    /** The snap back: the light gathering into the body at once. One-shot. */
    public static VfxSpec spiritReturn(Vec3 chest) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(chest, 1.2f).sprite(END_ROD).count(14).speed(-0.08f).lifetime(10))
                .emitter(VfxSpec.Emitter.sphere(chest, 0.4f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR).count(6).speed(0.05f)
                        .scale(0.8f).lifetime(10))
                .build();
    }

    // ------------------------------------------------------------------ Unassisted flight (Task 26)

    /**
     * ANCHORED to a flying airbender, sustained: no column, no board - Zaheer simply hangs in the
     * air - so only a quiet sign of the air holding them: wisps drifting off the hands and feet, a
     * slow orbit at the waist and a faint ribbon along the path.
     */
    public static VfxSpec flightAura() {
        // The air sheath: a pale translucent cone of wind round the body with two counter-spinning bands,
        // streaming lines along it, a wake streaming down behind the feet and a ribbon along the path.
        VfxSpec.Builder b = VfxSpec.builder()
                .ribbon(VfxSpec.Ribbon.anchorTrail(10, 0.45f, 12, VfxRamp.AIR, 1.0f))
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, new Vec3(0, -0.15, 0)).axis(UP).length(2.2f).radius(0.85f)
                        .arc(360f * 0.45f).spin(1.4f).lifetime(10).ramp(VfxRamp.AIR_STREAK).intensity(0.55f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, 0.55, 0)).axis(UP).radius(0.62f).length(0.35f)
                        .spin(3f).lifetime(10).ramp(VfxRamp.AIR).intensity(0.7f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, 1.25, 0)).axis(UP).radius(0.68f).length(0.35f)
                        .spin(-3.4f).lifetime(10).ramp(VfxRamp.AIR_STREAK).intensity(0.7f))
                // The wake: a flaring cone of wind hanging behind and below the feet.
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, new Vec3(0, 0.1, 0)).axis(new Vec3(0, -1, 0)).length(2.4f).radius(0.9f)
                        .lifetime(10).ramp(VfxRamp.AIR).intensity(0.45f))
                // Wind lines streaming along the body, and down off the feet.
                .emitter(VfxSpec.Emitter.line(new Vec3(0, 0.0, 0), new Vec3(0, 1.8, 0)).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.5f).count(5).speed(0.05f).scale(1.6f).lifetime(12))
                .emitter(VfxSpec.Emitter.cone(new Vec3(0, 0.05, 0), new Vec3(0, -1, 0), 14f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.3f).count(4).speed(0.5f).scale(1.6f).lifetime(14))
                .emitter(VfxSpec.Emitter.cone(new Vec3(0, 0.05, 0), new Vec3(0, -1, 0), 25f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .radius(0.3f).count(3).speed(0.25f).scale(1.1f).lifetime(16));
        return AirVfx.swirlRing(b, new Vec3(0, 0.9, 0), 0.8f, 2, 14).build();
    }

    /** The take-off: a clear burst of wind at the feet, a ring thrown out and streaks flung up the body. One-shot. */
    public static VfxSpec flightLaunch(Vec3 feet) {
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.1, 0)).axis(UP).radius(3.2f).length(0.8f)
                        .lifetime(14).ramp(VfxRamp.AIR).intensity(1.5f))
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, feet).axis(UP).length(3.0f).radius(1.0f).arc(360f * 0.3f)
                        .spin(2f).lifetime(12).ramp(VfxRamp.AIR_STREAK).intensity(1.2f))
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.2, 0), UP, 0.6f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(30).speed(0.5f).scale(1.4f).lifetime(12))
                .emitter(VfxSpec.Emitter.cone(feet.add(0, 0.3, 0), UP, 20f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.5f).count(16).speed(0.9f).scale(1.6f).lifetime(14))
                .emitter(VfxSpec.Emitter.sphere(feet.add(0, 0.8, 0), 0.7f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(14).speed(0.2f).scale(1.3f).lifetime(16));
        return AirVfx.dustSwirl(b, feet.add(0, 0.1, 0), 2.0f, 24).build();
    }

    // ------------------------------------------------------------------ Wind Run leap

    /**
     * The leap's take-off, one-shot: a small swirl of wind curling up under the feet and a low puff of
     * grit (cyan-grey wind ramp and dust ramp, nothing big: the show's air is in the height).
     */
    public static VfxSpec leapTakeoff(Vec3 feet) {
        VfxSpec.Builder b = VfxSpec.builder();
        AirVfx.swirlRing(b, feet.add(0, 0.15, 0), 0.6f, 5, 9);
        b.emitter(VfxSpec.Emitter.cone(feet.add(0, 0.1, 0), UP, 35f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                .radius(0.3f).count(5).speed(0.1f).scale(0.8f).lifetime(10));
        return AirVfx.dustSwirl(b, feet.add(0, 0.05, 0), 0.8f, 6).build();
    }

    /** The leap's landing, one-shot: a small ring of grit thrown out at the feet and a few wisps. */
    public static VfxSpec leapLanding(Vec3 feet) {
        VfxSpec.Builder b = VfxSpec.builder();
        AirVfx.dustSwirl(b, feet.add(0, 0.05, 0), 1.1f, 10);
        return b.emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 0.4f).sprite(AirVfx.DUST).ramp(VfxRamp.AIR_DUST)
                .count(8).speed(0.14f).scale(1.0f).lifetime(12))
                .emitter(VfxSpec.Emitter.sphere(feet.add(0, 0.2, 0), 0.4f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(4).speed(0.06f).scale(0.7f).lifetime(10))
                .build();
    }

    // ------------------------------------------------------------------ helpers

    /** A spinning see-through sphere of wind (air ramp): the body of a ball, a cocoon, a cannonball. */
    static VfxSpec.Builder windSphere(VfxSpec.Builder b, Vec3 centre, float radius, float spin, float intensity) {
        return b.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, centre).axis(UP).radius(radius).arc(180f).spin(spin)
                .lifetime(10).ramp(VfxRamp.AIR).intensity(intensity));
    }

    /** A spinning band of wind round {@code axis} (a wheel, the orbit of a ball, the lip of a column). */
    static VfxSpec.Builder windBand(VfxSpec.Builder b, Vec3 centre, Vec3 axis, float radius, float height, float spin, float intensity) {
        return b.mesh(VfxSpec.Mesh.of(MeshKind.RING, centre).axis(axis).radius(radius).length(height).spin(spin)
                .lifetime(10).ramp(VfxRamp.AIR).intensity(intensity));
    }

    /** An open cone of wind from {@code apex} along {@code axis} (a wake behind a runner, a column). */
    static VfxSpec.Builder windCone(VfxSpec.Builder b, Vec3 apex, Vec3 axis, float length, float radius, float intensity) {
        return b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, apex).axis(axis).radius(radius).length(length)
                .lifetime(10).ramp(VfxRamp.AIR).intensity(intensity));
    }

    static Vec3 flat(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0, v.z);
        return h.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : h.normalize();
    }

    static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
