package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.air.AirSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * How air looks, as data (VfxSpec seam, master spec 5.2) - the ONE place every air look is built.
 *
 * <p><b>Vocabulary.</b> Every air effect is composed from seven looks, each appending parts to a
 * {@link VfxSpec.Builder}:
 * <ul>
 *   <li>{@link #puffLook} - a breath of curled wisps and a few streaks leaving the hand, foot or mouth;</li>
 *   <li>{@link #gustCone} - a cone of wind streaks and wisps with two bowed ribbons (blasts, breath, gale);</li>
 *   <li>{@link #streakTrail} - a travelling current's anchored ribbon and the curls it sheds;</li>
 *   <li>{@link #swirlRing} - vortex arcs orbiting a horizontal ring counter-clockwise (from above);</li>
 *   <li>{@link #vortexShell} - stacked swirl rings wrapping a body or column (shield, spout, tornado);</li>
 *   <li>{@link #dustSwirl} - sandy grit spiralling out from the feet;</li>
 *   <li>{@link #burst} - an impact: radial wind streaks, a cloud of wisps and a vanilla poof.</li>
 * </ul>
 * The public specs below ({@link #puff}, {@link #gust}, {@link #shell}, ...) are what abilities call;
 * they only compose the vocabulary. Re-skinning air (e.g. onto mesh shells, cones and scrolling
 * ribbons once the vfx-engine toolkit lands) means editing the vocabulary methods only.
 *
 * <p>Air is never fire: no heat sources, no flame embers. The particles are air's own sprites
 * ({@link AirSprite}: wisp, streak, swirl, dust) tinted by the air ramps; ribbons use
 * {@link VfxRamp#AIR}. Sustained (anchored) specs keep per-tick counts at 1..6 (VfxSpec contract).
 * Pure apart from Vec3/ResourceLocation.
 */
public final class AirVfx {
    public static final ResourceLocation WISP = AirSprite.WISP.id();
    public static final ResourceLocation STREAK = AirSprite.STREAK.id();
    public static final ResourceLocation SWIRL = AirSprite.SWIRL.id();
    public static final ResourceLocation DUST = AirSprite.DUST.id();
    public static final ResourceLocation POOF = new ResourceLocation("minecraft", "poof");
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private AirVfx() {}

    // ------------------------------------------------------------------ vocabulary

    /** A breath of air leaving a limb or the mouth along {@code dir}. */
    public static VfxSpec.Builder puffLook(VfxSpec.Builder b, Vec3 at, Vec3 dir, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        return b
                .emitter(VfxSpec.Emitter.cone(at, d, 30f).sprite(WISP).ramp(VfxRamp.AIR).radius(0.08f)
                        .count(4 + Math.round(p * 4f)).speed(0.12f + 0.10f * p).scale(0.8f + 0.4f * p).lifetime(14))
                .emitter(VfxSpec.Emitter.cone(at, d, 14f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.05f)
                        .count(2 + Math.round(p * 3f)).speed(0.35f + 0.20f * p).scale(0.7f + 0.3f * p).lifetime(8));
    }

    /** A cone of wind from {@code from} along {@code dir}: streaks, wisps and two bowed ribbons. */
    public static VfxSpec.Builder gustCone(VfxSpec.Builder b, Vec3 from, Vec3 dir, float range, float halfAngle, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        float r = Math.max(1f, Math.min(32f, range));
        float half = Math.max(2f, Math.min(80f, halfAngle));
        Vec3 side = side(d);
        double spread = Math.tan(Math.toRadians(half)) * r * 0.45;
        b.emitter(VfxSpec.Emitter.cone(from, d, half * 0.8f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.15f)
                        .count(10 + Math.round(p * 10f)).speed(Math.min(2.5f, r / 7f)).scale(1.0f + 0.5f * p).lifetime(10))
                .emitter(VfxSpec.Emitter.cone(from, d, half).sprite(WISP).ramp(VfxRamp.AIR).radius(0.2f)
                        .count(6 + Math.round(p * 6f)).speed(Math.min(1.5f, r / 12f)).scale(1.2f + 0.6f * p).lifetime(14));
        for (int s = -1; s <= 1; s += 2) {
            Vec3 end = from.add(d.scale(r)).add(side.scale(s * spread));
            List<Vec3> arc = VfxSpec.Ribbon.arc(from.add(side.scale(s * 0.2)), end, 0.25 * s, 10);
            b.ribbon(new VfxSpec.Ribbon(arc, 0.25f + 0.35f * p, 12, VfxRamp.AIR, 0.6f));
        }
        return b;
    }

    /** ANCHORED, sustained: the ribbon a travelling current draws behind itself and the curls it sheds. */
    public static VfxSpec.Builder streakTrail(VfxSpec.Builder b, float width, float jitter, float power) {
        float p = clamp(power);
        return b
                .ribbon(VfxSpec.Ribbon.anchorTrail(6, Math.max(0.1f, Math.min(4f, width)), 10, VfxRamp.AIR, 0.7f))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).sprite(WISP).ramp(VfxRamp.AIR).radius(Math.max(0f, Math.min(2f, jitter)))
                        .count(1 + Math.round(p)).speed(0.03f).scale(0.6f + 0.4f * p).lifetime(10));
    }

    /**
     * Vortex arcs orbiting a horizontal ring of {@code radius} round {@code centre}, counter-clockwise
     * from above. The radial speed is {@link AirSprite#orbitSpeed}, which the swirl sprite turns into
     * the orbit. {@code count} is per tick in a sustained spec.
     */
    public static VfxSpec.Builder swirlRing(VfxSpec.Builder b, Vec3 centre, float radius, int count, int life) {
        float r = Math.max(0.2f, Math.min(8f, radius));
        return b.emitter(VfxSpec.Emitter.ring(centre, UP, r).sprite(SWIRL).ramp(VfxRamp.AIR)
                .count(count).speed(AirSprite.orbitSpeed(r)).scale(Math.max(0.6f, Math.min(3f, r * 0.8f))).lifetime(life));
    }

    /**
     * Stacked swirl rings from {@code base} up {@code height} blocks, the radius going from
     * {@code radius} to {@code radius * flare} at the top (a tornado flares, a shield does not).
     * Three rings at most; {@code perRing} each (per tick when sustained).
     */
    public static VfxSpec.Builder vortexShell(VfxSpec.Builder b, Vec3 base, float radius, float height, float flare, int perRing) {
        float h = Math.max(0.5f, Math.min(16f, height));
        for (int i = 0; i < 3; i++) {
            float f = (i + 0.5f) / 3f;
            swirlRing(b, base.add(0, h * f, 0), radius * (1f + (flare - 1f) * f), perRing, 14);
        }
        return b;
    }

    /**
     * A spinning sphere of air round {@code centre}: two more swirl rings above and below the equator
     * (narrower, so the vortex arcs trace a ball, not a disc) and wisps drawn in toward the core, so
     * the ball reads as compressed air that keeps spinning. Per tick when sustained.
     */
    public static VfxSpec.Builder sphereLook(VfxSpec.Builder b, float radius) {
        float r = Math.max(0.3f, Math.min(3f, radius));
        swirlRing(b, new Vec3(0, r * 0.55, 0), r * 0.8f, 1, 10);
        swirlRing(b, new Vec3(0, -r * 0.55, 0), r * 0.8f, 1, 10);
        return b.emitter(VfxSpec.Emitter.sphere(Vec3.ZERO, r).sprite(WISP).ramp(VfxRamp.AIR)
                .count(1).speed(-0.04f).scale(0.6f + 0.3f * r).lifetime(8));
    }

    /** Sandy grit spiralling outward from the feet. {@code count} per tick when sustained. */
    public static VfxSpec.Builder dustSwirl(VfxSpec.Builder b, Vec3 centre, float radius, int count) {
        float r = Math.max(0.1f, Math.min(8f, radius));
        return b.emitter(VfxSpec.Emitter.ring(centre, UP, r * 0.5f).sprite(DUST).ramp(VfxRamp.AIR_DUST)
                .count(count).speed(0.06f + 0.03f * r).scale(1.0f).lifetime(16));
    }

    /** An impact: wind streaks flung outward, a cloud of wisps and a vanilla poof. */
    public static VfxSpec.Builder burst(VfxSpec.Builder b, Vec3 at, float power) {
        float p = clamp(power);
        return b
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(10 + Math.round(p * 8f)).speed(0.35f + 0.25f * p).scale(0.8f + 0.4f * p).lifetime(8))
                .emitter(VfxSpec.Emitter.sphere(at, 0.4f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(6 + Math.round(p * 4f)).speed(0.08f).scale(1.0f + 0.5f * p).lifetime(14))
                .emitter(VfxSpec.Emitter.sphere(at, 0.2f).sprite(POOF).count(2 + Math.round(p * 3f)).speed(0.05f).lifetime(10));
    }

    // ------------------------------------------------------------------ specs abilities call

    /** The cast moment (R4B-ANIM): a breath of air leaving the hand/foot/mouth. One-shot. */
    public static VfxSpec puff(Vec3 at, Vec3 dir, float power) {
        return puffLook(VfxSpec.builder(), at, dir, power).build();
    }

    /**
     * An Air Blast release (punch or kick), one-shot, cast-moment: the packet's breath leaving the
     * fist or foot along {@code dir}, a tight twist of compressed air round it, and grit kicked up
     * round the planted feet. The thundering gust ({@code heavy}) adds a short cone of wind - the
     * whole front of the bender's body moves air.
     */
    public static VfxSpec blastRelease(Vec3 limb, Vec3 dir, Vec3 feet, float power, boolean heavy) {
        float p = clamp(power);
        VfxSpec.Builder b = puffLook(VfxSpec.builder(), limb, dir, Math.max(p, heavy ? 0.7f : 0.3f));
        swirlRing(b, limb, heavy ? 0.45f : 0.25f, heavy ? 6 : 3, 8);
        dustSwirl(b, feet, heavy ? 1.6f : 0.9f, heavy ? 14 : 6);
        if (heavy) gustCone(b, limb, dir, 4f + 2f * p, 16f, p);
        return b.build();
    }

    /**
     * An Air Ball release, one-shot, cast-moment: the sphere the palms rolled - wisps drawn inward
     * round the lead palm and a tight orbit of vortex arcs (the orbit that visibly tightened), the
     * breath of the throw along {@code dir}, and grit flung round the feet as the whole body turns.
     * A held ball is a bigger sphere and kicks up more dust; {@code carry} (levitation) floats the
     * sphere up gently instead of throwing it - fewer streaks, no dust burst.
     */
    public static VfxSpec ballRelease(Vec3 palm, Vec3 dir, Vec3 feet, float power, boolean carry) {
        float p = clamp(power);
        float r = 0.35f + 0.3f * p;
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(palm, r + 0.25f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(8 + Math.round(p * 6f)).speed(-0.05f).scale(0.7f + 0.4f * p).lifetime(10));
        swirlRing(b, palm, r, 6 + Math.round(p * 4f), 10);
        swirlRing(b, palm.add(0, r * 0.5, 0), r * 0.75f, 3, 10);
        puffLook(b, palm, dir, carry ? 0.2f : Math.max(0.4f, p));
        dustSwirl(b, feet, carry ? 0.8f : 1.1f + 0.6f * p, carry ? 4 : 8 + Math.round(p * 8f));
        return b.build();
    }

    /** A misfire (R-SPIRIT): a small dying puff. One-shot. */
    public static VfxSpec fizzle(Vec3 at) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).sprite(WISP).ramp(VfxRamp.AIR).count(3).speed(0.03f).scale(0.5f).lifetime(10))
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).sprite(POOF).count(2).speed(0.02f).lifetime(8))
                .build();
    }

    /**
     * A travelling current's body, ANCHORED and sustained (offsets from the construct): a visible,
     * swirling packet of wind. The {@link #streakTrail} ribbon follows its real path and sheds curled
     * wisps; a {@link #swirlRing} of vortex arcs wraps its core (sized by the shape - a pinpoint
     * bullet is a tight twist, a ball or a wake a wide vortex); wind streaks are flung along
     * {@code heading} slower than the current, so they lie along its line and fall behind it as
     * speed lines. Anchored axes are not rotated with the entity: re-aim with {@code update} when the
     * current is redirected.
     */
    public static VfxSpec flight(AirProjectileConstruct.Shape shape, float power, float halfWidth, Vec3 heading) {
        float p = clamp(power);
        float hw = Math.max(0f, Math.min(4f, halfWidth));
        Vec3 d = safe(heading);
        VfxSpec.Builder b = streakTrail(VfxSpec.builder(), 0.2f + hw + 0.2f * p, 0.1f + 0.5f * hw, p);
        float core;
        int arcs;
        switch (shape) {
            case BULLET -> { core = 0.2f; arcs = 1; }
            case BALL -> { core = Math.max(0.5f, hw); arcs = 2; }
            case WAKE -> { core = Math.max(0.6f, hw); arcs = 2; }
            case CRESCENT, BLADE -> { core = Math.max(0.3f, hw * 0.6f); arcs = 1; }
            default -> { core = 0.35f + 0.15f * p; arcs = 1; }
        }
        swirlRing(b, Vec3.ZERO, core, arcs, 10);
        if (shape == AirProjectileConstruct.Shape.BALL) sphereLook(b, core);
        return b.emitter(VfxSpec.Emitter.cone(Vec3.ZERO, d, 6f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(Math.max(0.1f, core * 0.6f)).count(shape == AirProjectileConstruct.Shape.BULLET ? 1 : 2)
                        .speed(0.25f + 0.15f * p).scale(0.6f + 0.4f * p).lifetime(6))
                .build();
    }

    /** Where a current spends itself. One-shot. */
    public static VfxSpec impact(Vec3 at, float power) {
        return burst(VfxSpec.builder(), at, power).build();
    }

    /** A gust cone from {@code from} along {@code dir}. One-shot. */
    public static VfxSpec gust(Vec3 from, Vec3 dir, float range, float halfAngle, float power) {
        return gustCone(VfxSpec.builder(), from, dir, range, halfAngle, power).build();
    }

    /** An outward shockwave ring on the ground plane (Air Bomb, Twisting Wind). One-shot. */
    public static VfxSpec ring(Vec3 centre, float radius, float power) {
        float p = clamp(power);
        float r = Math.min(16f, Math.max(0.2f, radius * 0.3f));
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(centre, UP, r).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(24 + Math.round(p * 24f)).speed(0.30f + 0.25f * p).scale(1.0f + 0.5f * p).lifetime(10))
                .emitter(VfxSpec.Emitter.ring(centre, UP, r).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(12 + Math.round(p * 8f)).speed(0.2f + 0.1f * p).scale(1.2f).lifetime(14));
        return dustSwirl(b, centre, Math.max(1f, r), 10 + Math.round(p * 10f)).build();
    }

    /** A spinning column (spout, tornado, scooter base), ANCHORED and sustained: dust at the foot, a flaring vortex above. */
    public static VfxSpec column(float radius, float height, float power) {
        float r = Math.max(0.2f, Math.min(8f, radius));
        VfxSpec.Builder b = dustSwirl(VfxSpec.builder(), new Vec3(0, 0.1, 0), r, 1);
        return vortexShell(b, Vec3.ZERO, r, height, 1.4f, clamp(power) > 0.5f ? 2 : 1).build();
    }

    /** A wrapping vortex around a body (shield, cocoon, wheel, spirit), ANCHORED and sustained. */
    public static VfxSpec shell(float radius, float power) {
        float r = Math.max(0.3f, Math.min(6f, radius));
        VfxSpec.Builder b = vortexShell(VfxSpec.builder(), new Vec3(0, 1 - r * 0.6, 0), r, r * 1.2f + 0.4f, 1f,
                clamp(power) > 0.5f ? 2 : 1);
        return b.emitter(VfxSpec.Emitter.sphere(new Vec3(0, 1, 0), r).sprite(WISP).ramp(VfxRamp.AIR)
                .count(1).speed(0.02f).scale(0.8f).lifetime(12)).build();
    }

    /** The edge-on crescent of Air Swipe / a staff blade at the cast. One-shot. */
    public static VfxSpec crescent(Vec3 centre, Vec3 dir, float halfWidth, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        Vec3 side = side(d);
        float w = Math.max(0.3f, Math.min(6f, halfWidth));
        List<Vec3> arc = VfxSpec.Ribbon.arc(centre.subtract(side.scale(w)), centre.add(side.scale(w)), w * 0.4, 10);
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(arc, 0.35f + 0.3f * p, 8, VfxRamp.AIR, 1.0f))
                .emitter(VfxSpec.Emitter.cone(centre, d, 8f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(w * 0.6f)
                        .count(6 + Math.round(p * 4f)).speed(0.5f + 0.3f * p).scale(0.8f + 0.3f * p).lifetime(8))
                .build();
    }

    /** A held stream from the body along {@code dir} (sustained push, breath, returning wind), ANCHORED; re-aim with update(). */
    public static VfxSpec stream(Vec3 dir, float range, float halfAngle) {
        Vec3 d = safe(dir);
        Vec3 mouth = new Vec3(0, 1.4, 0).add(d.scale(0.5));
        float half = Math.max(1f, Math.min(90f, halfAngle));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(mouth, d, half * 0.8f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(2).speed(Math.min(2.5f, range / 6f)).scale(1.0f).lifetime(10))
                .emitter(VfxSpec.Emitter.cone(mouth, d, half).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(2).speed(Math.min(1.5f, range / 10f)).scale(1.1f).lifetime(12))
                .build();
    }

    /**
     * The directed funnel's spiral barrel along {@code axis}, ANCHORED to the funnel construct; re-aim
     * with update(). The barrel may be tilted, so it uses wisps and streaks (the swirl sprite's orbit is
     * about the vertical only).
     */
    public static VfxSpec funnel(Vec3 axis, float length) {
        Vec3 a = safe(axis);
        float l = Math.max(1f, Math.min(8f, length));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.line(a.scale(-l / 2), a.scale(l / 2)).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.3f).count(3).speed(0.25f).scale(0.9f).lifetime(10))
                .emitter(VfxSpec.Emitter.ring(a.scale(l / 2), a, 0.7f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(2).speed(0.08f).scale(0.9f).lifetime(10))
                .build();
    }

    /** The ball of air around a head (Yangchen). One-shot: inward wisps and a ring of orbiting arcs. */
    public static VfxSpec headSphere(Vec3 head) {
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(head, 0.5f).sprite(WISP).ramp(VfxRamp.AIR).count(10).speed(-0.02f)
                        .scale(0.5f).lifetime(16));
        return swirlRing(b, head, 0.45f, 6, 16).build();
    }

    /**
     * The sustained push, ANCHORED to the bender and re-aimed with update(): the {@link #stream} of
     * streaks and wisps from both palms, and grit dragged round the feet as the bender walks
     * sideways round the target.
     */
    public static VfxSpec push(Vec3 dir, float range, float halfAngle) {
        VfxSpec.Builder b = VfxSpec.builder();
        for (VfxSpec.Emitter e : stream(dir, range, halfAngle).emitters()) b.emitter(e);
        return dustSwirl(b, new Vec3(0, 0.1, 0), 1.2f, 1).build();
    }

    /** Renews a long sustained effect before the client's 10-second idle expiry (VfxHandle contract). */
    public static void keepAlive(VfxHandle handle, VfxSpec spec, int age) {
        if (handle != null && !handle.isStopped() && age > 0 && age % 100 == 0) handle.update(spec);
    }

    private static Vec3 side(Vec3 d) {
        Vec3 s = new Vec3(-d.z, 0, d.x);
        return s.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : s.normalize();
    }

    private static Vec3 safe(Vec3 v) { return v.lengthSqr() < 1e-8 ? UP : v.normalize(); }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
