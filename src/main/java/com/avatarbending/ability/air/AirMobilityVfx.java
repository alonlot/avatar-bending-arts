package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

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
        Vec3 back = wall ? new Vec3(0, -1, 0) : flat(heading).scale(-1);
        Vec3 hips = new Vec3(0, 0.9, 0).add(back.scale(0.35));
        VfxSpec.Builder b = AirVfx.streakTrail(VfxSpec.builder(), 0.55f, 0.25f, 0.6f);
        b.emitter(VfxSpec.Emitter.cone(hips, back, 14f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .radius(0.3f).count(2).speed(0.5f).scale(1.0f).lifetime(7));
        b.emitter(VfxSpec.Emitter.cone(new Vec3(0, 1.4, 0).add(back.scale(0.3)), back, 20f).sprite(AirVfx.WISP)
                .ramp(VfxRamp.AIR).radius(0.2f).count(1).speed(0.18f).scale(0.9f).lifetime(12));
        Vec3 heels = new Vec3(0, 0.1, 0).add(back.scale(0.35));
        if (water) {
            b.emitter(VfxSpec.Emitter.cone(heels, back.add(0, 1.2, 0), 35f).sprite(SPLASH).radius(0.3f)
                    .count(4).speed(0.25f).lifetime(10));
        } else if (!wall) {
            b.emitter(VfxSpec.Emitter.cone(heels, back.add(0, 0.6, 0), 30f).sprite(AirVfx.DUST).ramp(VfxRamp.AIR_DUST)
                    .radius(0.2f).count(1).speed(0.15f).scale(0.9f).lifetime(12));
        }
        return b.build();
    }

    /**
     * The cannonball, ANCHORED and sustained while it flies: the body balled up inside a spinning
     * sphere of air, a thick trail, streaks torn back off the front.
     */
    public static VfxSpec cannonball(Vec3 heading) {
        Vec3 back = flat(heading).scale(-1);
        Vec3 chest = new Vec3(0, 0.9, 0);
        VfxSpec.Builder b = AirVfx.streakTrail(VfxSpec.builder(), 1.1f, 0.4f, 1f);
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
    public static final float BALL_RADIUS = 0.45f;
    private static final Vec3 BALL_CENTRE = new Vec3(0, 0.4, 0);

    /**
     * The mount, one-shot, cast-moment: two hands circling at knee height in front of the bender
     * form the sphere - a tight orbit of vortex arcs and wisps drawn into it - and the hop onto it
     * flings a ring of grit off the feet.
     */
    public static VfxSpec scooterMount(Vec3 feet, Vec3 heading, float power) {
        float p = clamp(power);
        Vec3 knee = feet.add(flat(heading).scale(0.45)).add(0, 0.5, 0);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(knee, 0.7f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(10 + Math.round(6 * p)).speed(-0.06f).scale(0.8f).lifetime(10));
        AirVfx.swirlRing(b, knee, 0.4f, 8, 10);
        AirVfx.swirlRing(b, knee.add(0, 0.2, 0), 0.3f, 4, 10);
        return AirVfx.dustSwirl(b, feet, 1.3f + 0.4f * p, 12).build();
    }

    /**
     * ANCHORED to the scooter ball, sustained: the spinning sphere of air under the rider - three
     * stacked orbits tracing a ball, wisps drawn into its core, a streak ribbon along its path, grit
     * whipped up where it touches the ground. Hovering ({@code hover}) it also sheds a thin column of
     * wisps beneath it, the air it stands on.
     */
    public static VfxSpec scooterBall(boolean hover) {
        VfxSpec.Builder b = AirVfx.streakTrail(VfxSpec.builder(), 0.5f, 0.15f, 0.6f);
        AirVfx.swirlRing(b, BALL_CENTRE, BALL_RADIUS + 0.05f, 2, 8);
        AirVfx.sphereLook(b.emitter(VfxSpec.Emitter.ring(BALL_CENTRE, UP, BALL_RADIUS).sprite(AirVfx.STREAK)
                .ramp(VfxRamp.AIR_STREAK).count(1).speed(0.05f).scale(0.6f).lifetime(5)), BALL_RADIUS);
        if (hover) {
            b.emitter(VfxSpec.Emitter.line(new Vec3(0, 0, 0), new Vec3(0, -1.0, 0)).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                    .radius(0.15f).count(1).speed(0.03f).scale(0.7f).lifetime(12));
            AirVfx.dustSwirl(b, new Vec3(0, -0.85, 0), 1.0f, 1);
        } else {
            AirVfx.dustSwirl(b, new Vec3(0, 0.05, 0), 0.8f, 1);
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
        VfxSpec.Builder b = AirVfx.streakTrail(VfxSpec.builder(), 0.9f, 0.3f, 0.8f);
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

    // ------------------------------------------------------------------ helpers

    static Vec3 flat(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0, v.z);
        return h.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : h.normalize();
    }

    static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
