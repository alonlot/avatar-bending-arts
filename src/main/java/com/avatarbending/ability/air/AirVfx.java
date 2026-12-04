package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.MeshKind;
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
 *   <li>{@link #burst} - an impact: radial wind streaks, a flat shock ring of wind lines and rings of curls.</li>
 * </ul>
 * The public specs below ({@link #puff}, {@link #gust}, {@link #shell}, ...) are what abilities call;
 * they compose the vocabulary with {@link AirLook}'s wind meshes on the VFX toolkit (vortex shells,
 * gust and suction cones, wind blades, compressed and shock rings, puffs, textured wind ribbons):
 * the meshes give each look its body, the particles its texture and motion. A travelling current's
 * body is drawn by its renderer from {@link AirLook#currentBody}. See
 * docs/superpowers/sdd/phase-4/AIRLOOK.md for which shape suits which move.
 *
 * <p>Air is never fire: no heat sources, no flame embers. The particles are air's own sprites
 * ({@link AirSprite}: wisp, streak, swirl, dust) tinted by the air ramps; ribbons and meshes use
 * {@link VfxRamp#AIR} (drawn as wind, not flame). Sustained (anchored) specs keep per-tick counts at 1..6 (VfxSpec contract).
 * Pure apart from Vec3/ResourceLocation.
 */
public final class AirVfx {
    public static final ResourceLocation WISP = AirSprite.WISP.id();
    public static final ResourceLocation STREAK = AirSprite.STREAK.id();
    public static final ResourceLocation SWIRL = AirSprite.SWIRL.id();
    public static final ResourceLocation DUST = AirSprite.DUST.id();
    public static final ResourceLocation CLOUD = AirSprite.CLOUD.id();
    public static final ResourceLocation POOF = new ResourceLocation("minecraft", "poof");
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private AirVfx() {}

    // ------------------------------------------------------------------ vocabulary

    /** A breath of air leaving a limb or the mouth along {@code dir}. */
    public static VfxSpec.Builder puffLook(VfxSpec.Builder b, Vec3 at, Vec3 dir, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        // Small curls (a fist-sized breath, never a bubble) and thin fast lines along the strike.
        return b
                .emitter(VfxSpec.Emitter.cone(at, d, 28f).sprite(WISP).ramp(VfxRamp.AIR).radius(0.06f)
                        .count(6 + Math.round(p * 6f)).speed(0.14f + 0.12f * p).scale(0.40f + 0.25f * p).lifetime(12))
                .emitter(VfxSpec.Emitter.cone(at, d, 10f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.08f)
                        .count(4 + Math.round(p * 4f)).speed(0.45f + 0.25f * p).scale(0.8f + 0.4f * p).lifetime(8));
    }

    /** A cone of wind from {@code from} along {@code dir}: streaks, wisps and two bowed ribbons. */
    public static VfxSpec.Builder gustCone(VfxSpec.Builder b, Vec3 from, Vec3 dir, float range, float halfAngle, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        float r = Math.max(1f, Math.min(32f, range));
        float half = Math.max(2f, Math.min(80f, halfAngle));
        Vec3 side = side(d);
        double spread = Math.tan(Math.toRadians(half)) * r * 0.45;
        AirLook.gustCone(b, from, d, r * 0.85f, (float) (Math.tan(Math.toRadians(half)) * r * 0.75), 0.8f, 10, p);
        b.emitter(VfxSpec.Emitter.cone(from, d, half * 0.8f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.15f)
                        .count(12 + Math.round(p * 12f)).speed(Math.min(2.5f, r / 7f)).scale(1.0f + 0.5f * p).lifetime(10))
                .emitter(VfxSpec.Emitter.cone(from, d, half).sprite(WISP).ramp(VfxRamp.AIR).radius(0.2f)
                        .count(8 + Math.round(p * 8f)).speed(Math.min(1.2f, r / 12f)).scale(0.55f + 0.35f * p).lifetime(14));
        // Thin bowed wind lines (never a sheet): two each side, the outer one bowing further.
        Vec3 up = side.cross(d);
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 1; k <= 2; k++) {
                Vec3 end = from.add(d.scale(r * (0.7 + 0.15 * k))).add(side.scale(s * spread * k * 0.5))
                        .add(up.scale(0.15 * (k - 1.5)));
                List<Vec3> arc = VfxSpec.Ribbon.arc(from.add(side.scale(s * 0.15)), end, 0.15 * s * k, 10);
                b.ribbon(new VfxSpec.Ribbon(arc, 0.08f + 0.05f * p, 10, VfxRamp.AIR, 0.8f));
            }
        }
        return b;
    }

    /** ANCHORED, sustained: the ribbon a travelling current draws behind itself and the curls it sheds. */
    public static VfxSpec.Builder streakTrail(VfxSpec.Builder b, float width, float jitter, float power) {
        return streakTrail(b, width, jitter, power, 6, 10, 0.85f);
    }

    /** As above with the ribbon's history, fade envelope and brightness given: a fast packet lives 2-3 ticks, so its pale trail lingers. */
    static VfxSpec.Builder streakTrail(VfxSpec.Builder b, float width, float jitter, float power,
                                       int historyTicks, int fadeTicks, float brightness) {
        float p = clamp(power);
        return b
                // A band of wind lines (the wind_strip texture: parallel lines with gaps, never a sheet) along the real path.
                .ribbon(VfxSpec.Ribbon.anchorTrail(historyTicks, trailWidth(width), fadeTicks, VfxRamp.AIR, brightness))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).sprite(WISP).ramp(VfxRamp.AIR).radius(Math.max(0f, Math.min(2f, jitter)))
                        .count(1 + Math.round(p)).speed(0.03f).scale(0.35f + 0.25f * p).lifetime(12));
    }

    /** CONSTANT: the packet stream's ribbon width (blocks), its history (ticks: the whole flight) and life (ticks). */
    public static final float STREAM_WIDTH = 0.7f;   // the head's width; the live tube tapers up to it from 0.25 at the hand
    public static final float STREAM_EDGE_WIDTH = 0.12f;
    public static final int STREAM_HISTORY = 14;
    public static final int STREAM_LIFE = 18;   // the trail fades out over its second half: ~9 ticks after the packet is gone
    /** CONSTANT: how far the release band reaches from the limb (blocks): a typical target distance. */
    public static final double STREAM_BAND_LEN = 9.0;

    /**
     * ANCHORED, sustained: the air blast's stream. A broad tapered neutral off-white ribbon follows the
     * packet's real path from the release point to where it is now (the show's compressed-air band, a
     * torso wide, 60-80 % opaque) with a darker grey line down it, and curled wisps shed from the head.
     * It stays on screen for {@link #STREAM_LIFE} ticks after the packet has passed.
     */
    static VfxSpec.Builder streamTrail(VfxSpec.Builder b, float jitter, float power) {
        float p = clamp(power);
        return b
                .ribbon(VfxSpec.Ribbon.anchorTrail(STREAM_HISTORY, STREAM_WIDTH, STREAM_LIFE, VfxRamp.AIR_CYAN, 1.0f))
                .ribbon(VfxSpec.Ribbon.anchorTrail(STREAM_HISTORY, STREAM_EDGE_WIDTH, STREAM_LIFE, VfxRamp.AIR_GREY, 1.0f))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).sprite(WISP).ramp(VfxRamp.AIR).radius(Math.max(0f, Math.min(2f, jitter)))
                        .count(1 + Math.round(p)).speed(0.03f).scale(0.35f + 0.25f * p).lifetime(12));
    }

    /** The streak trail's ribbon width for a current of this size (the band of wind lines it draws). */
    static float trailWidth(float width) {
        return Math.max(0.06f, Math.min(0.3f, 0.06f + 0.08f * width));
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

    // ------------------------------------------------------------------ billow puffs (the show's filled cloud gusts)

    /** CONSTANT: the narrow spread (degrees) of a single directed billow puff. */
    static final float BILLOW_SPREAD = 10f;

    /**
     * One directed billow puff per call: a soft, lumpy, cel-shaded cloud ({@link AirSprite#CLOUD} tinted by
     * {@link VfxRamp#AIR_BILLOW}, 85 % opaque at peak) leaving {@code pos} along {@code velocity} (blocks per tick;
     * the puff slows to a stop, travelling about 7 times its speed). {@code scale} 1.0 is a puff a block wide;
     * {@code life} in ticks. Per tick when sustained (the builder's usual 1..6 per emitter).
     */
    public static VfxSpec.Builder billowPuff(VfxSpec.Builder b, Vec3 pos, Vec3 velocity, float scale, int life) {
        float speed = (float) Math.min(2.0, velocity.length());
        Vec3 d = velocity.lengthSqr() < 1e-8 ? UP : velocity.normalize();
        return billowBurst(b, pos, d, BILLOW_SPREAD, 0f, 1, speed, scale, life);
    }

    /**
     * A spray of billow puffs: {@code count} puffs from a {@code jitter}-sized box round {@code origin}, thrown along
     * {@code axis} within {@code halfAngle} degrees at {@code speed}. The workhorse for walls, plumes and column bases.
     */
    public static VfxSpec.Builder billowBurst(VfxSpec.Builder b, Vec3 origin, Vec3 axis, float halfAngle, float jitter,
                                              int count, float speed, float scale, int life) {
        return b.emitter(VfxSpec.Emitter.cone(origin, safe(axis), halfAngle).sprite(CLOUD).ramp(VfxRamp.AIR_BILLOW)
                .radius(Math.max(0f, jitter)).count(count).speed(speed).scale(scale).lifetime(life));
    }

    /** A ring of billow puffs thrown straight out from {@code centre} (in the plane normal to {@code normal}). */
    public static VfxSpec.Builder billowRing(VfxSpec.Builder b, Vec3 centre, Vec3 normal, float radius, int count,
                                             float speed, float scale, int life) {
        return b.emitter(VfxSpec.Emitter.ring(centre, safe(normal), radius).sprite(CLOUD).ramp(VfxRamp.AIR_BILLOW)
                .count(count).speed(speed).scale(scale).lifetime(life));
    }

    /** Sandy grit spiralling outward from the feet. {@code count} per tick when sustained. */
    public static VfxSpec.Builder dustSwirl(VfxSpec.Builder b, Vec3 centre, float radius, int count) {
        float r = Math.max(0.1f, Math.min(8f, radius));
        return b.emitter(VfxSpec.Emitter.ring(centre, UP, r * 0.5f).sprite(DUST).ramp(VfxRamp.AIR_DUST)
                .count(count).speed(0.06f + 0.03f * r).scale(1.8f).lifetime(18));
    }

    /** An impact: wind streaks flung outward, a flat shock ring, a cloud and a spun-out ring of curls (no vanilla poof: its opaque pixel puffs read as smoke). */
    public static VfxSpec.Builder burst(VfxSpec.Builder b, Vec3 at, float power) {
        float p = clamp(power);
        AirLook.shockRing(b, at, UP, 2.2f + 1.6f * p, 10, p);
        AirLook.shockRing(b, at, new Vec3(0.3, 0.2, 1), 1.4f + 1.0f * p, 8, p);
        AirLook.puff(b, at, 1.0f + 0.7f * p, 11);
        return b
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(16 + Math.round(p * 10f)).speed(0.40f + 0.25f * p).scale(1.1f + 0.4f * p).lifetime(9))
                // the shock ring: wind lines flung out flat round the point of impact
                .emitter(VfxSpec.Emitter.ring(at, UP, 0.3f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(20 + Math.round(p * 12f)).speed(0.45f + 0.25f * p).scale(1.2f + 0.4f * p).lifetime(10))
                .emitter(VfxSpec.Emitter.sphere(at, 0.4f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(16 + Math.round(p * 10f)).speed(0.13f + 0.07f * p).scale(0.85f + 0.4f * p).lifetime(18))
                // a second, tighter ring of curls spun out flat: the burst reads as a twisting blow, not a puff of smoke
                .emitter(VfxSpec.Emitter.ring(at, UP, 0.4f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(8 + Math.round(p * 6f)).speed(0.18f + 0.08f * p).scale(0.6f + 0.3f * p).lifetime(14));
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
        Vec3 d = safe(dir);
        VfxSpec.Builder b = puffLook(VfxSpec.builder(), limb, d, Math.max(p, heavy ? 0.7f : 0.3f));
        AirLook.compressedRing(b, limb.add(d.scale(0.45)), d, heavy ? 0.6f : 0.4f, heavy ? 0.16f : 0.11f, 7);
        AirLook.puff(b, limb.add(d.scale(0.2)), heavy ? 0.55f : 0.35f, 7);
        // a pale puff that hangs at the palms after the packet has gone, so the release reads
        b.emitter(VfxSpec.Emitter.sphere(limb.add(d.scale(0.3)), heavy ? 0.3f : 0.2f).sprite(WISP).ramp(VfxRamp.AIR)
                .count(heavy ? 8 : 6).speed(0.02f).scale(heavy ? 0.9f : 0.55f).lifetime(16));
        swirlRing(b, limb, heavy ? 0.35f : 0.22f, heavy ? 6 : 4, 8);
        // the head of the stream: a broad tapered band from the limb along the strike, with a darker grey edge line
        // beside it, standing for the first blocks of the packet's flight until its own trail takes over
        float sw = heavy ? 0.8f : STREAM_WIDTH;
        Vec3 sideV = side(d);
        List<Vec3> band = VfxSpec.Ribbon.arc(limb, limb.add(d.scale(STREAM_BAND_LEN)), 0.0, 8);
        b.ribbon(new VfxSpec.Ribbon(band, sw, STREAM_LIFE, VfxRamp.AIR_CYAN, 1.0f));
        List<Vec3> edge = VfxSpec.Ribbon.arc(limb.add(sideV.scale(sw * 0.4)), limb.add(d.scale(STREAM_BAND_LEN)).add(sideV.scale(sw * 0.4)), 0.0, 8);
        b.ribbon(new VfxSpec.Ribbon(edge, STREAM_EDGE_WIDTH, STREAM_LIFE, VfxRamp.AIR_GREY, 1.0f));
        // the ring of compressed air the packet punches through, square to the strike
        b.emitter(VfxSpec.Emitter.ring(limb.add(d.scale(0.35)), d, heavy ? 0.3f : 0.18f).sprite(WISP).ramp(VfxRamp.AIR)
                .count(heavy ? 12 : 8).speed(heavy ? 0.09f : 0.06f).scale(heavy ? 0.45f : 0.32f).lifetime(10));
        dustSwirl(b, feet, heavy ? 2.4f : 1.9f, heavy ? 28 : 20); // grit picked up off the floor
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
        // brief: the thrown ball's own body takes over at once (a longer one reads as a second ball left behind)
        VfxSpec.Builder b = AirLook.ball(VfxSpec.builder(), palm, r * 0.8f, dir, 0f, 3, p)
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

    /** CONSTANTS: the kick's dust trail: history (ticks of the packet's real path, 2 x 1.8 blocks = about 3 blocks), width, life. */
    static final int SWEEP_TRAIL_TICKS = 2;
    static final float SWEEP_TRAIL_WIDTH = 0.55f;
    static final int SWEEP_TRAIL_LIFE = 12;

    /**
     * The ground sweep's trail, ANCHORED to the low packet: a broad tan ribbon on its own path (2-3 blocks behind it) and
     * grit and tan puffs raked up along the floor every tick (the show's dust trail, #CDBF98-ish).
     */
    static void sweepDust(VfxSpec.Builder b, Vec3 heading) {
        b.ribbon(VfxSpec.Ribbon.anchorTrail(SWEEP_TRAIL_TICKS, SWEEP_TRAIL_WIDTH, SWEEP_TRAIL_LIFE, VfxRamp.AIR_DUST, 1.2f))
                .emitter(VfxSpec.Emitter.point(new Vec3(0, -0.15, 0)).sprite(DUST).ramp(VfxRamp.AIR_DUST).radius(0.25f)
                        .count(5).speed(0.04f).scale(2.2f).lifetime(14))
                .emitter(VfxSpec.Emitter.cone(new Vec3(0, -0.1, 0), heading.scale(-1), 25f).sprite(DUST).ramp(VfxRamp.AIR_DUST)
                        .radius(0.3f).count(3).speed(0.12f).scale(1.6f).lifetime(12));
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
        // The packet is fast (2-3 ticks of flight): a wider, brighter, longer-lived trail so the flight still reads.
        boolean sweep = shape == AirProjectileConstruct.Shape.SWEEP;
        VfxSpec.Builder b = shape == AirProjectileConstruct.Shape.PACKET || sweep
                ? streamTrail(VfxSpec.builder(), 0.1f + 0.5f * hw, p)
                : streakTrail(VfxSpec.builder(), 0.2f + hw + 0.2f * p, 0.1f + 0.5f * hw, p);
        float core;
        int arcs;
        switch (shape) {
            case BULLET -> { core = 0.2f; arcs = 1; }
            case BALL -> { core = Math.max(0.5f, hw); arcs = 2; }
            case WAKE -> { core = Math.max(0.6f, hw); arcs = 2; }
            case CRESCENT, BLADE -> { core = Math.max(0.3f, hw * 0.6f); arcs = 1; }
            default -> { core = 0.35f + 0.15f * p; arcs = 1; }
        }
        swirlRing(b, Vec3.ZERO, core, arcs, 8);
        if (sweep) sweepDust(b, d);   // no standing crescents: the packet skims the floor
        if (shape == AirProjectileConstruct.Shape.PACKET) {
            // A white crescent of compressed air leading the packet, square to the heading, so it reads at a distance.
            float cw = 1.0f + hw + 0.4f * p;
            b.ribbon(new VfxSpec.Ribbon(crescentEdge(Vec3.ZERO, d, cw, 11), 0.3f, 6, VfxRamp.AIR, 2.0f))
                    .ribbon(new VfxSpec.Ribbon(crescentEdge(d.scale(-0.5), d, cw * 0.85f, 9), 0.2f, 6, VfxRamp.AIR, 1.0f));
            // Stacked, offset crescents (each a thin band, under the width cap) read as one wide white blade.
            for (int k = -2; k <= 2; k++) {
                if (k == 0) continue;
                b.ribbon(new VfxSpec.Ribbon(crescentEdge(new Vec3(0, 0.16 * k, 0).subtract(d.scale(0.12 * Math.abs(k))), d, cw * (1f - 0.06f * Math.abs(k)), 11),
                        0.3f, 6, VfxRamp.AIR, 1.6f));
            }
            // A burst of white gusts along the heading.
            b.emitter(VfxSpec.Emitter.cone(Vec3.ZERO, d, 35f).sprite(WISP).ramp(VfxRamp.AIR).radius(cw * 0.5f)
                    .count(6).speed(0.12f).scale(1.0f).lifetime(10));
        }
        if (shape == AirProjectileConstruct.Shape.BALL) sphereLook(b, core);
        // curls shed off a ring square to the heading, widening as they fall behind: a tube of wind
        b.emitter(VfxSpec.Emitter.ring(Vec3.ZERO, d, core).sprite(WISP).ramp(VfxRamp.AIR)
                .count(2 + Math.round(p)).speed(0.03f + 0.03f * p).scale(0.3f + 0.25f * p).lifetime(12));
        return b.emitter(VfxSpec.Emitter.cone(Vec3.ZERO, d, 4f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(Math.max(0.1f, core * 0.8f)).count(shape == AirProjectileConstruct.Shape.BULLET ? 2 : 3)
                        .speed(0.30f + 0.20f * p).scale(0.45f + 0.25f * p).lifetime(7))
                .build();
    }

    /** Where a current spends itself. One-shot. */
    public static VfxSpec impact(Vec3 at, float power) {
        return impact(at, power, null);
    }

    /** CONSTANTS: the impact fan: curled streak ribbons thrown back along the heading, their count, length and life (ticks). */
    static final int FAN_STREAKS = 7;
    static final float FAN_LENGTH = 1.0f;
    static final int FAN_LIFE = 8;

    /**
     * Where a current spends itself, with the heading it struck along: a splash of {@link #FAN_STREAKS} short curled
     * streak ribbons in a half fan facing back toward the caster (the show's cyan curls), plus the burst and grit.
     * {@code heading} null (no direction known) leaves out the fan. One-shot.
     */
    public static VfxSpec impact(Vec3 at, float power, Vec3 heading) {
        VfxSpec.Builder b = burst(VfxSpec.builder(), at, power);
        // grit blown out in a ring on the ground under the struck body (the centre is about a body's half-height up)
        AirLook.shockRing(b, at.add(0, -0.8, 0), UP, 2.6f + clamp(power), 12, 1f);
        if (heading != null) {
            Vec3 d = safe(heading);
            Vec3 sideV = side(d);
            for (int k = 0; k < FAN_STREAKS; k++) {
                double f = k / (double) (FAN_STREAKS - 1);              // 0 = low, 1 = straight up
                double th = Math.toRadians(-5 + 85 * f);
                double sw = (k % 2 == 0 ? 1 : -1) * 0.35 * Math.sin(Math.PI * f);
                Vec3 dir = d.scale(-Math.cos(th)).add(UP.scale(Math.sin(th))).add(sideV.scale(sw)).normalize();
                float len = FAN_LENGTH * (0.8f + 0.4f * (float) Math.sin(Math.PI * f));
                Vec3 end = at.add(dir.scale(len));
                b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(at, end, 0.25 * len, 6), 0.12f, FAN_LIFE, VfxRamp.AIR_STREAK, 1.2f));
            }
        }
        return dustSwirl(b, at.add(0, -0.85, 0), 2.0f + clamp(power), 20 + Math.round(clamp(power) * 10f)).build();
    }

    /** A gust cone from {@code from} along {@code dir}. One-shot. */
    public static VfxSpec gust(Vec3 from, Vec3 dir, float range, float halfAngle, float power) {
        return gustCone(VfxSpec.builder(), from, dir, range, halfAngle, power).build();
    }

    /** An outward shockwave ring on the ground plane (Air Bomb, Twisting Wind). One-shot. */
    public static VfxSpec ring(Vec3 centre, float radius, float power) {
        float p = clamp(power);
        float r = Math.min(16f, Math.max(0.2f, radius * 0.3f));
        VfxSpec.Builder b = AirLook.shockRing(VfxSpec.builder(), centre.add(0, 0.1, 0), UP, Math.max(1.5f, radius), 12, p)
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
        AirLook.column(b, Vec3.ZERO, UP, Math.max(0.5f, Math.min(16f, height)), r * 0.7f, r * 1.4f, 1.2f, 8, clamp(power));
        return vortexShell(b, Vec3.ZERO, r, height, 1.4f, clamp(power) > 0.5f ? 2 : 1).build();
    }

    /** A wrapping vortex around a body (shield, cocoon, wheel, spirit), ANCHORED and sustained. */
    public static VfxSpec shell(float radius, float power) {
        float r = Math.max(0.3f, Math.min(6f, radius));
        VfxSpec.Builder b = AirLook.vortexShell(VfxSpec.builder(), new Vec3(0, 1, 0), UP, r, 180f, 0.9f, 8, power);
        vortexShell(b, new Vec3(0, 1 - r * 0.6, 0), r, r * 1.2f + 0.4f, 1f, clamp(power) > 0.5f ? 2 : 1);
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
        return AirLook.crescentBlade(VfxSpec.builder(), centre, d, UP, w * 1.1f, 0.3f + 0.2f * p, 140f, 8, p)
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
        float reach = Math.max(1f, Math.min(24f, range));
        return AirLook.gustCone(VfxSpec.builder(), mouth, d, reach * 0.8f,
                        (float) Math.min(8, Math.tan(Math.toRadians(Math.min(60f, half))) * reach * 0.8), 0.8f, 8, 0.6f)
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
        return AirLook.column(VfxSpec.builder(), a.scale(-l / 2), a, l, 0.35f, 0.8f, 1.5f, 8, 0.6f)
                .emitter(VfxSpec.Emitter.line(a.scale(-l / 2), a.scale(l / 2)).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.3f).count(3).speed(0.25f).scale(0.9f).lifetime(10))
                .emitter(VfxSpec.Emitter.ring(a.scale(l / 2), a, 0.7f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(2).speed(0.08f).scale(0.9f).lifetime(10))
                .build();
    }

    /** The ball of air around a head (Yangchen). One-shot: inward wisps and a ring of orbiting arcs. */
    public static VfxSpec headSphere(Vec3 head) {
        VfxSpec.Builder b = AirLook.ball(VfxSpec.builder(), head, 0.5f, UP, 0f, 16, 0.5f)
                .emitter(VfxSpec.Emitter.sphere(head, 0.5f).sprite(WISP).ramp(VfxRamp.AIR).count(10).speed(-0.02f)
                        .scale(0.5f).lifetime(16));
        return swirlRing(b, head, 0.45f, 6, 16).build();
    }

    /** CONSTANTS: the push's one rolling billow wave: puff launch speeds (a puff coasts about 5.7 times its speed in 8 ticks
     *  and 8 times in 11), half height of the spawn box (spans 0.3 to 3.5 blocks), puff scale, life (ticks). */
    static final float[] PUSH_WAVE_SPEEDS = {0.9f, 1.2f, 1.5f};
    static final float PUSH_WAVE_HALF_HEIGHT = 1.6f;
    static final float PUSH_WAVE_SCALE = 2.4f;
    static final int PUSH_WAVE_LIFE = 11;

    /**
     * The push's single rolling wave, ONE-SHOT at the release (world space): a wall of opaque billow puffs thrown fast
     * along {@code dir} from just in front of the palms, three speed bands so it rolls out in depth; it passes the
     * targets within about 0.4 s and is gone by about 0.6 s. The sustained {@link #push} then keeps only streaks.
     */
    public static VfxSpec pushWave(Vec3 origin, Vec3 dir, float range) {
        Vec3 d = safe(dir);
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 at = origin.add(0, 0.3 + PUSH_WAVE_HALF_HEIGHT, 0).add(d.scale(1.0));
        float reachScale = Math.max(0.5f, Math.min(1.2f, range / 10f));
        for (float v : PUSH_WAVE_SPEEDS) {
            billowBurst(b, at, d, 5f, PUSH_WAVE_HALF_HEIGHT, 6, v * reachScale, PUSH_WAVE_SCALE, PUSH_WAVE_LIFE);
        }
        return b.build();
    }

    /** CONSTANTS: the push jet's cone: the joined palms' height above the feet and how far ahead of the body, the half angle
     *  (degrees) it is clamped to near, and its longest visible length (blocks; ~3 blocks wide over ~5-6). */
    static final float PUSH_PALM_HEIGHT = 1.55f;
    static final float PUSH_PALM_AHEAD = 0.55f;
    static final float PUSH_JET_HALF_ANGLE = 16f;
    static final float PUSH_JET_LENGTH = 6.0f;

    /**
     * The sustained push, ANCHORED to the bender and re-aimed with update(): a dense two-palm jet. The cone starts at the
     * JOINED palms (face height, just ahead of the body) as wide as the hands and opens at {@link #PUSH_JET_HALF_ANGLE}
     * degrees to about 3 blocks across over 5-6 blocks (the show's Roku jet): nested spinning cones all wound the same
     * way and rings widening along it, streaks racing down it, wisps curling off the rim, and grit dragged along the
     * ground. The rolling billow wave is the one-shot {@link #pushWave}.
     */
    public static VfxSpec push(Vec3 dir, float range, float halfAngle) {
        Vec3 d = safe(dir);
        float r = Math.max(1f, Math.min(16f, range));
        float half = Math.min(PUSH_JET_HALF_ANGLE, Math.max(2f, Math.min(60f, halfAngle)));
        Vec3 palms = new Vec3(0, PUSH_PALM_HEIGHT, 0).add(d.scale(PUSH_PALM_AHEAD));
        float len = Math.min(PUSH_JET_LENGTH, r * 0.6f);
        float far = (float) (Math.tan(Math.toRadians(half)) * len);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, palms).axis(d).length(len).radius(far).arc(360f * 0.12f)
                        .spin(2.2f).lifetime(8).ramp(VfxRamp.AIR).intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, palms).axis(d).length(len * 0.9f).radius(far * 0.65f).arc(360f * 0.12f)
                        .spin(3.0f).lifetime(8).ramp(VfxRamp.AIR_STREAK).intensity(1.2f));
        for (int i = 1; i <= 3; i++) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, palms.add(d.scale(len * 0.22 * i))).axis(d)
                    .radius(0.15f + far * 0.2f * i).length(0.22f).spin(2.6f + 0.4f * i).lifetime(8)
                    .ramp(VfxRamp.AIR_STREAK).intensity(1.0f));
        }
        b.emitter(VfxSpec.Emitter.cone(palms, d, half * 0.7f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.08f)
                        .count(6).speed(Math.min(1.6f, r / 8f)).scale(1.3f).lifetime(10))
                .emitter(VfxSpec.Emitter.cone(palms, d, half).sprite(WISP).ramp(VfxRamp.AIR).radius(0.1f)
                        .count(4).speed(Math.min(0.9f, r / 12f)).scale(0.9f).lifetime(14));
        // grit dragged along the ground down the cone, and spun round the feet
        Vec3 flat = new Vec3(d.x, 0, d.z).lengthSqr() < 1e-6 ? d : new Vec3(d.x, 0, d.z).normalize();
        b.emitter(VfxSpec.Emitter.cone(new Vec3(0, 0.15, 0).add(flat.scale(1.2)), flat, half).sprite(DUST)
                .ramp(VfxRamp.AIR_DUST).radius(0.4f).count(3).speed(Math.min(0.8f, r / 14f)).scale(1.1f).lifetime(16));
        return dustSwirl(b, new Vec3(0, 0.1, 0), 1.2f, 1).build();
    }

    // ------------------------------------------------------------------ Air Shield family (4B Task 11)
    // Composed from the vocabulary only; the base looks above are not touched here.

    /**
     * The air shield, ANCHORED to the bender (offsets from the feet) and re-aimed with update(): a
     * dome of wind - four swirl rings stacked from the ground up, each narrower than the one below
     * (a hemisphere of radius {@code radius}, not a column) - wisps drifting over its surface, grit
     * dragged round the feet, and in front of the bender, across {@code facing}, a vertical disc of
     * wind streaks: the travelling circular parry that turns attacks aside. Per tick: 1-2 each.
     */
    public static VfxSpec shieldDome(float radius, Vec3 facing, float power) {
        float r = Math.max(0.8f, Math.min(4f, radius));
        float p = clamp(power);
        Vec3 f = flat(facing);
        // The dome itself: a spinning see-through shell of wind bands standing on the ground.
        VfxSpec.Builder b = AirLook.vortexShell(VfxSpec.builder(), new Vec3(0, 0.05, 0), UP, r, 90f, 0.55f + 0.3f * p, 8, p);
        for (double s : SHIELD_DOME_RINGS) {
            float ringR = (float) Math.max(0.35, r * Math.sqrt(1.0 - s * s));
            // the ring that passes the caster's eye line (y 1.4 - 2.3) stays thin: a single arc, shorter lived
            boolean eyeLine = 0.1 + r * s > 1.4 && 0.1 + r * s < 2.3;
            swirlRing(b, new Vec3(0, 0.1 + r * s, 0), ringR, !eyeLine && s < 0.9 && p > 0.5f ? 2 : 1, eyeLine ? 8 : 14);
        }
        b.emitter(VfxSpec.Emitter.ring(f.scale(r * 0.8).add(0, 1.0, 0), f, r * 0.5f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                .count(2).speed(0.10f).scale(0.9f + 0.3f * p).lifetime(8));
        b.emitter(VfxSpec.Emitter.sphere(new Vec3(0, 0.1, 0), r).sprite(WISP).ramp(VfxRamp.AIR)
                .count(1).speed(0.02f).scale(0.9f).lifetime(14));
        return dustSwirl(b, new Vec3(0, 0.1, 0), r, 1).build();
    }

    /** Heights (as a fraction of the radius) of the shield dome's swirl rings; sin of each ring's elevation. */
    private static final double[] SHIELD_DOME_RINGS = {0.08, 0.45, 0.75, 0.95};

    /**
     * Air Shield's release, one-shot, cast-moment: the forearm sweeping across the centreline throws
     * a breath of wind sideways across the front ({@code facing} turned left), a ring of vortex arcs
     * opens round the chest, and the stepping-round feet drag grit in a circle.
     */
    public static VfxSpec shieldRaise(Vec3 hand, Vec3 facing, Vec3 feet, float power) {
        float p = clamp(power);
        Vec3 f = flat(facing);
        Vec3 across = new Vec3(f.z, 0, -f.x); // the sweep: right to left across the body
        VfxSpec.Builder b = puffLook(VfxSpec.builder(), hand, across.add(f.scale(0.5)), Math.max(0.5f, p));
        AirLook.shockRing(b, feet.add(0, 0.08, 0), UP, 2.2f + 0.8f * p, 10, p);
        AirLook.vortexShell(b, feet.add(0, 0.05, 0), UP, 1.4f + 0.5f * p, 90f, 1.4f, 10, p);
        swirlRing(b, feet.add(0, 1.1, 0), 0.9f + 0.4f * p, 8 + Math.round(4f * p), 12);
        swirlRing(b, feet.add(0, 0.5, 0), 1.2f + 0.5f * p, 6, 12);
        return dustSwirl(b, feet, 1.4f + 0.6f * p, 10).build();
    }

    /**
     * An attack turned aside by the shield or the cocoon, one-shot at the contact point: streaks
     * flung along {@code outward}, a tight twist of vortex arcs where it was caught, and a puff.
     */
    public static VfxSpec shieldDeflect(Vec3 at, Vec3 outward, float power) {
        float p = clamp(power);
        Vec3 d = safe(outward);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, d, 35f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.15f)
                        .count(8 + Math.round(6f * p)).speed(0.45f + 0.2f * p).scale(0.9f + 0.3f * p).lifetime(8))
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f).sprite(POOF).count(2).speed(0.04f).lifetime(8));
        AirLook.compressedRing(b, at, d, 0.5f + 0.3f * p, 0.14f, 8);
        AirLook.puff(b, at, 0.5f + 0.3f * p, 8);
        swirlRing(b, at, 0.45f, 5, 8);
        return puffLook(b, at, d, Math.max(0.4f, p)).build();
    }

    /**
     * Stunning stance, ANCHORED to the bender: the coiled stance - a low ring of vortex arcs round
     * the knees and a tighter one at the hands. Per tick: 1 each.
     */
    public static VfxSpec stanceGuard() {
        // The coiled guard: a low spinning dome of wind round the planted stance and a held ring at the hands.
        VfxSpec.Builder b = AirLook.vortexShell(VfxSpec.builder(), new Vec3(0, 0.05, 0), UP, 1.35f, 90f, 0.9f, 8, 0.6f);
        AirLook.compressedRing(b, new Vec3(0, 1.15, 0), UP, 0.75f, 0.14f, 8);
        swirlRing(b, new Vec3(0, 0.5, 0), 1.0f, 1, 12);
        return swirlRing(b, new Vec3(0, 1.2, 0), 0.6f, 1, 10).build();
    }

    /**
     * Stunning stance's release, one-shot, cast-moment (also its return blast): the rooted double
     * palm - a breath off both palms along {@code dir}, a ring of streaks pushed out round the waist
     * and grit stamped out from the planted feet.
     */
    public static VfxSpec stanceRelease(Vec3 palm, Vec3 dir, Vec3 feet, float power) {
        float p = Math.max(0.5f, clamp(power));
        VfxSpec.Builder b = puffLook(VfxSpec.builder(), palm, dir, p);
        AirLook.shockRing(b, feet.add(0, 1.0, 0), UP, 2.0f + p, 9, p);
        AirLook.gustCone(b, palm, dir, 2.5f + 1.5f * p, 1.0f + 0.4f * p, 1.2f, 8, p);
        b.emitter(VfxSpec.Emitter.ring(feet.add(0, 1.0, 0), UP, 0.6f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                .count(10).speed(0.30f).scale(0.9f).lifetime(8));
        return dustSwirl(b, feet, 1.6f, 12).build();
    }

    /** CONSTANT: the cocoon's band count, band width (blocks), arc (degrees) and spin (turns per second). */
    public static final int COCOON_BANDS = 3;
    public static final float COCOON_BAND_WIDTH = 0.45f;
    static final float COCOON_BAND_ARC = 80f;
    static final float COCOON_SPIN = 1.6f;
    /** How far (radians) each standing band's axis leans from the vertical. */
    static final double COCOON_TILT = Math.toRadians(38);
    /** Horizontal speed (blocks per tick) above which the cocoon's axis turns along the motion (the drilling corkscrew). */
    public static final double COCOON_DRILL_SPEED = 0.4;

    /** The cocoon standing still: bands orbit about the vertical axis. */
    public static VfxSpec cocoonWrap(float radius) {
        return cocoonWrap(radius, Vec3.ZERO);
    }

    /**
     * The air cocoon, ANCHORED to the bender: three broad neutral off-white bands orbit the body in a
     * ring about twice the caster's width, each with a darker grey edge band just behind it and open
     * gaps between, so the caster stays visible (show: two or three grey-white swirl bands). When the
     * caster's horizontal speed in {@code motion} (blocks per tick) passes {@link #COCOON_DRILL_SPEED}
     * the bands' axis turns along the motion: a drilling corkscrew. Re-send with {@code update}.
     */
    public static VfxSpec cocoonWrap(float radius, Vec3 motion) {
        float r = Math.max(0.6f, Math.min(1.1f, radius * 0.55f));
        Vec3 c = new Vec3(0, 0.9, 0);
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        boolean drill = horizontal > COCOON_DRILL_SPEED;
        Vec3 axis = drill ? new Vec3(motion.x, 0, motion.z).normalize() : UP;
        Vec3 ref = drill ? UP : new Vec3(0, 0, 1);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < COCOON_BANDS; i++) {
            double ang = Math.toRadians(360.0 * i / COCOON_BANDS);
            Vec3 bandAxis = axis;
            Vec3 side;
            Vec3 behind;
            if (drill) { // corkscrew: the bands wind round the line of travel
                Vec3 across = ref.cross(axis);
                side = across.scale(Math.sin(ang)).add(ref.scale(Math.cos(ang)));
                behind = across.scale(Math.sin(ang - 0.35)).add(ref.scale(Math.cos(ang - 0.35)));
            } else { // standing: each band is tilted a different way, so a side-on camera sees a broad loop, not an edge
                Vec3 out = new Vec3(Math.sin(ang), 0, Math.cos(ang));
                Vec3 around = new Vec3(Math.cos(ang), 0, -Math.sin(ang));
                bandAxis = UP.scale(Math.cos(COCOON_TILT)).add(out.scale(Math.sin(COCOON_TILT)));
                side = around;
                behind = around.scale(Math.cos(0.35)).add(out.scale(-Math.sin(0.35)));
            }
            double lift = (i - 1) * 0.28; // the bands climb the body in a loose spiral
            Vec3 origin = c.add(UP.scale(drill ? 0 : lift)).add(drill ? axis.scale(lift) : Vec3.ZERO);
            // the darker grey edge, a little wider and turned back along the orbit, drawn first
            b.mesh(VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.CRESCENT, origin).axis(bandAxis).side(behind).radius(r + 0.05f)
                    .length(COCOON_BAND_WIDTH + 0.08f).arc(COCOON_BAND_ARC + 10f).spin(COCOON_SPIN)
                    .lifetime(10).ramp(VfxRamp.AIR_GREY).intensity(1.0f));
            b.mesh(VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.CRESCENT, origin).axis(bandAxis).side(side).radius(r)
                    .length(COCOON_BAND_WIDTH).arc(COCOON_BAND_ARC).spin(COCOON_SPIN)
                    .lifetime(10).ramp(VfxRamp.AIR).intensity(1.3f));
        }
        return b.emitter(VfxSpec.Emitter.sphere(c, r + 0.3f).sprite(WISP).ramp(VfxRamp.AIR)
                .count(1).speed(-0.05f).scale(0.7f).lifetime(10)).build();
    }

    /** The cocoon's release, one-shot, cast-moment: the arms wrapping inward - wisps drawn to the chest, a tight orbit. */
    public static VfxSpec cocoonGather(Vec3 chest, Vec3 feet) {
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(chest, 1.2f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(14).speed(-0.08f).scale(0.8f).lifetime(12));
        AirLook.puff(b, chest, 0.9f, 10);
        AirLook.compressedRing(b, chest, UP, 1.1f, 0.18f, 10);
        swirlRing(b, chest, 0.7f, 8, 12);
        return dustSwirl(b, feet, 1.2f, 8).build();
    }

    /**
     * The cocoon flinging open, one-shot at {@code centre}: the wrapped wind blasted outward in every
     * direction - a sphere of streaks, a ground ring of streaks and wisps, a burst and a dust ring.
     */
    public static VfxSpec cocoonFling(Vec3 centre, float radius) {
        float r = Math.max(0.8f, Math.min(4f, radius));
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(centre, 0.6f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(28).speed(0.55f + 0.1f * r).scale(1.1f).lifetime(10))
                .emitter(VfxSpec.Emitter.ring(centre.add(0, -0.8, 0), UP, 0.8f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(16).speed(0.30f).scale(1.2f).lifetime(14));
        burst(b, centre, 1f);
        AirLook.shockRing(b, centre.add(0, -0.8, 0), UP, r * 2.2f, 12, 1f);
        return dustSwirl(b, centre.add(0, -0.8, 0), r, 16).build();
    }

    // ------------------------------------------------------------------ Air Swipe family (4B Task 12)
    // Composed from the vocabulary only; the base looks above are not touched here.

    /**
     * The swipe's crescent edge, {@code points} points from the left tip to the right tip: wide across
     * {@code heading} ({@code halfWidth} each side), its middle bowed forward (the crescent's belly leads,
     * the horns trail) and tilted low-outside to high-across - the arm's arc, left in the air.
     */
    /** A flat, horizontal chord across the heading {@code d}: {@code 2 * halfWidth} long, bowed slightly forward, no tilt. */
    static List<Vec3> flatChord(Vec3 heading, float halfWidth, int points) {
        Vec3 d = safe(heading);
        Vec3 side = side(d);
        float w = Math.max(0.3f, Math.min(4f, halfWidth));
        int n = Math.max(3, points);
        List<Vec3> out = new java.util.ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = -1.0 + 2.0 * i / (n - 1);
            out.add(side.scale(t * w).add(d.scale(w * 0.12 * (1.0 - t * t))));
        }
        return out;
    }

    static List<Vec3> crescentEdge(Vec3 centre, Vec3 heading, float halfWidth, int points) {
        Vec3 d = safe(heading);
        Vec3 side = side(d);
        float w = Math.max(0.3f, Math.min(4f, halfWidth));
        int n = Math.max(3, points);
        List<Vec3> out = new java.util.ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = -1.0 + 2.0 * i / (n - 1);
            out.add(centre.add(side.scale(t * w)).add(d.scale(w * 0.45 * (1.0 - t * t))).add(0, t * w * 0.18, 0));
        }
        return out;
    }

    /**
     * Air Swipe's release, one-shot, cast-moment: the crescent leaving the hand edge-on - a bright
     * crescent ribbon {@code halfWidth} wide each side and a fainter echo just behind it, wind streaks
     * flung forward off both horns and the belly, the breath of the arm's arc, and grit kicked round the
     * feet by the discus turn. A held swipe is wider and kicks up more dust.
     */
    public static VfxSpec swipeRelease(Vec3 hand, Vec3 dir, Vec3 feet, float halfWidth, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        Vec3 centre = hand.add(d.scale(0.8));
        List<Vec3> edge = crescentEdge(centre, d, halfWidth * 0.6f, 12);
        VfxSpec.Builder b = AirLook.crescentBlade(VfxSpec.builder(), centre.add(d.scale(0.3)), d, UP.add(side(d).scale(0.18)),
                        Math.max(0.6f, halfWidth * 0.65f), 0.25f + 0.15f * p, 140f, 10, p)
                .ribbon(new VfxSpec.Ribbon(edge, 0.35f + 0.3f * p, 10, VfxRamp.AIR, 1.2f))
                .ribbon(new VfxSpec.Ribbon(crescentEdge(centre.subtract(d.scale(0.5)), d, halfWidth * 0.5f, 10),
                        0.2f + 0.15f * p, 8, VfxRamp.AIR, 0.6f));
        for (Vec3 at : new Vec3[] {edge.get(0), edge.get(edge.size() / 2), edge.get(edge.size() - 1)}) {
            b.emitter(VfxSpec.Emitter.cone(at, d, 10f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.2f)
                    .count(4 + Math.round(p * 3f)).speed(0.6f + 0.3f * p).scale(0.9f + 0.3f * p).lifetime(8));
        }
        puffLook(b, hand, d, Math.max(0.4f, p));
        return dustSwirl(b, feet, 1.2f + 0.8f * p, 8 + Math.round(p * 8f)).build();
    }

    /**
     * The swipe's crescent in flight, ANCHORED to the current (offsets from it) and re-aimed with
     * update() on a redirect: the crescent blade itself - a held crescent ribbon across the heading with
     * an echo behind it - the current's streak trail, streaks shed forward off the horns and the belly,
     * and curls of wisp at the horns. Per tick: 1 each.
     */
    public static VfxSpec swipeFlight(float halfWidth, Vec3 heading, float power) {
        float p = clamp(power);
        Vec3 d = safe(heading);
        float w = Math.max(0.3f, Math.min(4f, halfWidth));
        List<Vec3> edge = crescentEdge(Vec3.ZERO, d, w, 11);
        // The show's slice is ONE solid lens band (cyan, about 80 % opaque, #BFE3E8) kept flat and horizontal along the
        // chord, with a thin white core line over it and two thin edge lines behind: the band is drawn with the solid
        // wind_fill style (AIR_LENS), about 0.28 wide, as long as the chord (about 3 blocks for the tap).
        List<Vec3> chord = flatChord(d, w, 11);
        VfxSpec.Builder b = VfxSpec.builder() // no streak trail sprites: they cloud the band
                .ribbon(new VfxSpec.Ribbon(chord, 0.3f, 6, VfxRamp.AIR_LENS, 4.0f))
                .ribbon(new VfxSpec.Ribbon(chord, 0.07f, 6, VfxRamp.AIR_STREAK, 4.0f))
                .ribbon(new VfxSpec.Ribbon(crescentEdge(d.scale(-0.3), d, w * 0.9f, 9), 0.12f, 6, VfxRamp.AIR, 0.7f))
                .ribbon(new VfxSpec.Ribbon(crescentEdge(d.scale(-0.55), d, w * 0.8f, 9), 0.1f, 6, VfxRamp.AIR, 0.5f));
        // No streak sprites off the blade: they read as thin vertical forks cluttering its centre (the crescent
        // ribbon, its echo and the trail already carry the motion). Only curls at the two horns.
        for (Vec3 tip : new Vec3[] {edge.get(0), edge.get(edge.size() - 1)}) {
            b.emitter(VfxSpec.Emitter.point(tip).sprite(WISP).ramp(VfxRamp.AIR).radius(0.15f)
                    .count(1).speed(0.03f).scale(0.6f + 0.3f * p).lifetime(10));
        }
        return b.build();
    }

    /**
     * Air Swipe's redirect, one-shot, cast-moment: the catch on the palm - wisps drawn into it and a
     * tight twist of vortex arcs where the projectile is taken - then the turn that sends it back: a
     * short crescent swept across the front along {@code dir} and grit dragged round the turning feet.
     */
    public static VfxSpec redirectRelease(Vec3 palm, Vec3 dir, Vec3 feet) {
        Vec3 d = safe(dir);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(palm.add(d.scale(0.6)), 1.0f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(10).speed(-0.07f).scale(0.8f).lifetime(10))
                .ribbon(new VfxSpec.Ribbon(crescentEdge(palm.add(d.scale(0.9)), d, 1.7f, 11), 0.45f, 14, VfxRamp.AIR, 1.6f));
        AirLook.crescentBlade(b, palm.add(d.scale(1.0)), d, UP, 1.7f, 0.5f, 140f, 14, 1.0f);
        AirLook.puff(b, palm.add(d.scale(0.6)), 0.5f, 8);
        swirlRing(b, palm.add(d.scale(0.6)), 0.45f, 6, 10);
        puffLook(b, palm, d, 0.6f);
        return dustSwirl(b, feet, 1.3f, 10).build();
    }

    /**
     * A projectile caught and sent back by the redirect, one-shot where it was caught: a twist of vortex
     * arcs round it, streaks flung along its new {@code heading} and a puff.
     */
    public static VfxSpec redirectCatch(Vec3 at, Vec3 heading) {
        Vec3 d = safe(heading);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, d, 15f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.15f)
                        .count(18).speed(0.6f).scale(1.2f).lifetime(10))
                .emitter(VfxSpec.Emitter.sphere(at, 0.25f).sprite(POOF).count(2).speed(0.04f).lifetime(8));
        // The send-back: a bright band of wind laid along the way it now goes, and a ring where it was caught.
        AirLook.windRibbon(b, List.of(at, at.add(d.scale(1.5)), at.add(d.scale(3.0))), 0.4f, 14, 1.6f);
        AirLook.shockRing(b, at, d, 1.2f, 10, 1f);
        AirLook.compressedRing(b, at, d, 0.8f, 0.2f, 12);
        AirLook.puff(b, at, 0.5f, 8);
        swirlRing(b, at, 0.5f, 6, 8);
        return puffLook(b, at, d, 0.7f).build();
    }

    // ------------------------------------------------------------------ Air Pull family (4B Task 13)
    // Composed from the vocabulary only; the base looks above are not touched here.

    /**
     * Air Pull's release, one-shot, cast-moment: suction toward the open palm - five lines of wind
     * streaks running INWARD from a funnel mouth {@code reach} blocks out along {@code dir} to the palm,
     * wisps drawn into the palm, the tight twist of the hooking retraction there, and grit dragged round
     * the feet as the bender spins away (the pull is the bender's own turn).
     */
    public static VfxSpec pullRelease(Vec3 palm, Vec3 dir, float reach, Vec3 feet, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        Vec3 side = side(d);
        Vec3 up = side.cross(d).normalize();
        float r = Math.max(1.5f, Math.min(24f, reach));
        double mouth = Math.min(1.6, 0.12 * r);
        VfxSpec.Builder b = AirLook.suction(VfxSpec.builder(), palm, d, r * 0.9f, (float) Math.max(0.7, mouth), 12, p);
        Vec3[] offsets = {Vec3.ZERO, side.scale(mouth), side.scale(-mouth), up.scale(mouth), up.scale(-mouth)};
        for (Vec3 off : offsets) {
            Vec3 far = palm.add(d.scale(r)).add(off);
            b.emitter(VfxSpec.Emitter.line(far, palm).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.1f)
                    .count(5 + Math.round(p * 3f)).speed(0.55f + 0.25f * p).scale(0.8f + 0.3f * p).lifetime(10));
        }
        b.emitter(VfxSpec.Emitter.sphere(palm.add(d.scale(0.4)), 1.1f).sprite(WISP).ramp(VfxRamp.AIR)
                .count(10 + Math.round(p * 6f)).speed(-0.08f).scale(0.8f + 0.3f * p).lifetime(12));
        swirlRing(b, palm, 0.35f, 6, 10);
        return dustSwirl(b, feet, 1.1f + 0.5f * p, 8 + Math.round(p * 6f)).build();
    }

    /**
     * What the pull has caught, one-shot at {@code at}: a ring of vortex arcs round it and wind streaks
     * running from it {@code toward} the bender - the suction's grip as it is yanked in.
     */
    public static VfxSpec pullDrag(Vec3 at, Vec3 toward) {
        Vec3 d = safe(toward);
        VfxSpec.Builder b = AirLook.twist(VfxSpec.builder(), at, at.add(d.scale(2.5)), 0.6f, 0.2f, 1.0f, 0f, 0.18f, 10, 1f)
                .emitter(VfxSpec.Emitter.cone(at, d, 12f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.3f)
                        .count(10).speed(0.6f).scale(1.0f).lifetime(10))
                .emitter(VfxSpec.Emitter.sphere(at, 0.6f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(6).speed(-0.05f).scale(0.9f).lifetime(10));
        AirLook.compressedRing(b, at, d, 0.7f, 0.15f, 8);
        return swirlRing(b, at, 0.6f, 6, 10).build();
    }

    /**
     * Air Pull: Augment's release, one-shot, cast-moment: the palm drawn back to the ear and swept on -
     * a tight twist of vortex arcs at the palm and the breath of the sweep along {@code dir}.
     */
    public static VfxSpec augmentRelease(Vec3 palm, Vec3 dir) {
        VfxSpec.Builder b = swirlRing(VfxSpec.builder(), palm, 0.3f, 5, 8);
        AirLook.puff(b, palm, 0.4f, 8);
        return puffLook(b, palm, dir, 0.6f).build();
    }

    /** A thrown thing the augment speeds on, one-shot at {@code at}: a fresh tail of wind streaks along its {@code heading}. */
    public static VfxSpec augmentTail(Vec3 at, Vec3 heading) {
        Vec3 d = safe(heading);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, d, 6f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.15f)
                        .count(16).speed(0.7f).scale(1.2f).lifetime(12));
        // The gust that throws it on: a long bright band behind it and a ring of compressed air round it.
        AirLook.windRibbon(b, List.of(at.subtract(d.scale(3.6)), at.subtract(d.scale(1.8)), at), 0.45f, 16, 1.7f);
        AirLook.twist(b, at.subtract(d.scale(3.0)), at, 0.4f, 0.1f, 2.0f, 0f, 0.14f, 14, 1.4f);
        AirLook.compressedRing(b, at.subtract(d.scale(0.3)), d, 0.8f, 0.18f, 10);
        return swirlRing(b, at, 0.4f, 6, 10).build();
    }

    /**
     * Air Pull: Gather's release, one-shot, cast-moment: everything drawn in at once - a ground ring of
     * wind streaks {@code radius} out running INWARD to the feet, a sphere of wisps sucked toward the
     * chest, a wide orbit at the knees and a tight one where the arms fold to the chest, and grit from
     * the full turn.
     */
    public static VfxSpec gatherRelease(Vec3 chest, Vec3 feet, float radius, float power) {
        float p = clamp(power);
        float r = Math.max(1f, Math.min(16f, radius));
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.3, 0), UP, r).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(24 + Math.round(p * 16f)).speed(-Math.min(1.2f, 0.08f * r + 0.2f)).scale(1.0f + 0.4f * p).lifetime(10))
                .emitter(VfxSpec.Emitter.sphere(chest, Math.min(6f, r * 0.6f)).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(14 + Math.round(p * 8f)).speed(-0.12f).scale(1.0f).lifetime(14));
        float rim = Math.min(2.6f, r * 0.35f);
        for (int k = 0; k < 3; k++) {
            AirLook.twist(b, feet.add(0, 0.3, 0), chest, rim, 0.25f, 0.9f, (float) (k * 2.094), 0.22f, 12, 1f);
        }
        AirLook.vortexShell(b, feet.add(0, 0.05, 0), UP, rim, 90f, 1.6f, 10, p);
        swirlRing(b, feet.add(0, 0.5, 0), Math.min(4f, r * 0.35f), 8, 12);
        swirlRing(b, chest, 0.5f, 6, 10);
        return dustSwirl(b, feet, 1.4f + 0.4f * p, 10 + Math.round(p * 6f)).build();
    }

    /**
     * Air Pull: Gather's draw on ONE thing, one-shot at the strike: two spiralling ribbons of wind wound round each
     * other from {@code from} (the item) in to {@code to} (the chest), a puff where it lifts off, so every item that
     * comes in is seen coming in.
     */
    public static VfxSpec gatherPull(Vec3 from, Vec3 to) {
        VfxSpec.Builder b = VfxSpec.builder();
        for (int k = 0; k < 2; k++) {
            AirLook.twist(b, from, to, 0.55f, 0.12f, 2.0f, (float) (k * Math.PI), 0.24f, 14, 1.7f);
        }
        AirLook.windRibbon(b, List.of(from, from.add(to.subtract(from).scale(0.5)).add(0, 0.3, 0), to), 0.12f, 12, 1.4f);
        AirLook.puff(b, from, 0.5f, 8);
        return swirlRing(b, from, 0.4f, 5, 8).build();
    }

    // ------------------------------------------------------------------ Aircupressure family (4B Task 18)
    // Composed from the vocabulary only; the base looks above are not touched here. The smallest-scale
    // looks of the roster: everything is thin, tight and fast.

    /** A vanilla spark: a pressure point struck. */
    public static final ResourceLocation CRIT = new ResourceLocation("minecraft", "crit");

    /**
     * Aircupressure's release, one-shot, cast-moment: no breath of the arm, no dust (the bender stands
     * almost still) - only the two fingers' tight conical twirl (a small fast orbit of vortex arcs at
     * the fingertips and a few wisps wound into it) and the flick's snap: a needle of streaks along
     * {@code dir}. A full hold winds a little more air.
     */
    public static VfxSpec acuRelease(Vec3 fingers, Vec3 dir, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(fingers, 0.25f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(3 + Math.round(p * 2f)).speed(-0.03f).scale(0.35f).lifetime(8))
                .emitter(VfxSpec.Emitter.cone(fingers, d, 3f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.03f)
                        .count(3 + Math.round(p * 2f)).speed(0.9f + 0.3f * p).scale(0.45f).lifetime(5));
        AirLook.compressedRing(b, fingers.add(d.scale(0.2)), d, 0.3f, 0.08f, 6);
        AirLook.shockRing(b, fingers.add(d.scale(0.3)), d, 0.6f, 7, p); // the pressure ripple at the muzzle
        return swirlRing(b, fingers, 0.2f, 4 + Math.round(p * 2f), 6).build();
    }

    /**
     * An air bullet in flight, ANCHORED to the current: a thin fast bullet of compressed air - a narrow
     * streak trail (the tight streak it draws), a needle of streaks along its {@code heading}, and a
     * small bright wisp at its tip. Per tick: 1 each.
     */
    public static VfxSpec acuFlight(Vec3 heading, float power) {
        float p = clamp(power);
        Vec3 d = safe(heading);
        // Bright and long (10 ticks of history): a slow staged bullet must read on a contact sheet as a streak, not a speck.
        VfxSpec.Builder b = streakTrail(VfxSpec.builder(), 0.12f, 0f, 0f, 10, 14, 1.6f)
                .emitter(VfxSpec.Emitter.cone(Vec3.ZERO, d, 2f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.02f)
                        .count(2).speed(0.4f).scale(0.9f + 0.1f * p).lifetime(6))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).sprite(WISP).ramp(VfxRamp.AIR).radius(0.02f)
                        .count(2).speed(0.0f).scale(1.0f).lifetime(4)); // the dense bright core
        // Two spiral ribbons wound round the path behind the core (offsets from the bullet; wind flows to the tip).
        AirLook.twist(b, d.scale(-3.2), Vec3.ZERO, 0.32f, 0.04f, 3.0f, 0f, 0.1f, 6, 1.5f);
        AirLook.twist(b, d.scale(-3.2), Vec3.ZERO, 0.32f, 0.04f, 3.0f, (float) Math.PI, 0.1f, 6, 1.5f);
        return b.build();
    }

    /**
     * Where a bullet strikes, one-shot: a small burst at the point - a tight ring of wind and a few short
     * streaks flung out from it, a spark of the struck point, and the bullet's air spilling on along
     * {@code heading}.
     */
    public static VfxSpec acuImpact(Vec3 at, Vec3 heading) {
        Vec3 d = safe(heading);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.08f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(6).speed(0.22f).scale(0.45f).lifetime(5))
                .emitter(VfxSpec.Emitter.cone(at, d, 25f).sprite(WISP).ramp(VfxRamp.AIR).radius(0.05f)
                        .count(3).speed(0.06f).scale(0.5f).lifetime(8))
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).sprite(CRIT).count(4).speed(0.15f).lifetime(6));
        AirLook.compressedRing(b, at, d, 0.5f, 0.1f, 7);
        AirLook.shockRing(b, at, d, 0.9f, 8, 1f); // the pressure ripple where it lands
        AirLook.puff(b, at, 0.35f, 6);
        return swirlRing(b, at, 0.25f, 4, 6).build();
    }

    /**
     * Aircupressure: Catch's release, one-shot, cast-moment: the open catching palm - wisps drawn into
     * it from in front and a tight twist where the caught air is held.
     */
    public static VfxSpec acuPalm(Vec3 palm, Vec3 dir) {
        Vec3 d = safe(dir);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(palm.add(d.scale(0.5)), 0.7f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(8).speed(-0.06f).scale(0.6f).lifetime(10));
        // The open catching palm: a held ring of compressed air facing the incoming bullets, air spiralling into it.
        // The rings face the bullets' way in: turned 60 degrees toward the bender's right so they read from the front and the side.
        Vec3 face = safe(d.scale(0.5).add(side(d).scale(0.85)));
        AirLook.compressedRing(b, palm.add(d.scale(0.5)), face, 1.0f, 0.22f, 18);
        AirLook.compressedRing(b, palm.add(d.scale(0.8)), face, 0.65f, 0.16f, 16);
        AirLook.shockRing(b, palm.add(d.scale(0.5)), face, 1.6f, 12, 1f);
        AirLook.twist(b, palm.add(d.scale(1.6)), palm.add(d.scale(0.3)), 0.5f, 0.1f, 1.5f, 0f, 0.1f, 10, 1f);
        return swirlRing(b, palm, 0.3f, 5, 10).build();
    }

    /** A bullet caught, one-shot where it was: its air pulled apart toward the palm ({@code toPalm}) and a puff. */
    public static VfxSpec acuCatch(Vec3 at, Vec3 toPalm) {
        Vec3 d = safe(toPalm);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, d, 10f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.08f)
                        .count(6).speed(0.35f).scale(0.6f).lifetime(6))
                .emitter(VfxSpec.Emitter.sphere(at, 0.15f).sprite(POOF).count(1).speed(0.02f).lifetime(8));
        AirLook.shockRing(b, at, d, 1.0f, 10, 1f);
        AirLook.puff(b, at, 0.5f, 10);
        AirLook.twist(b, at, at.add(d.scale(Math.min(2.0, 1.5))), 0.3f, 0.05f, 1.5f, 0f, 0.1f, 8, 1.5f);
        return b.build();
    }

    // ------------------------------------------------------------------ Air Blades family (4B Task 22)
    // Composed from the vocabulary only; the base looks above are not touched here. The one air look
    // with a hard, bright edge: thin, razor ribbons, sparks along the cut, nothing soft or billowing.

    /**
     * Air Blades' release, one-shot, cast-moment: the cutting slash left in the air where the hand
     * stopped. The knife-hand: a thin bright ribbon dropping on a diagonal from high-outside (right) to
     * low-across in front of the hand, a fainter echo, sparks along the edge and a needle of streaks
     * along {@code dir}. The {@code staff} form: the two-handed reaping arc - a long flat crescent
     * {@code halfWidth} each side with its echo and streaks off both horns. No dust: the cut is made by
     * stopping, not by turning.
     */
    public static VfxSpec bladeRelease(Vec3 hand, Vec3 dir, float halfWidth, float power, boolean staff) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        Vec3 side = side(d);
        Vec3 centre = hand.add(d.scale(0.8));
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 from, to;
        if (staff) {
            float w = Math.max(0.6f, Math.min(4f, halfWidth * 1.2f));
            List<Vec3> edge = crescentEdge(centre, d, w, 13);
            b.ribbon(new VfxSpec.Ribbon(edge, 0.12f + 0.06f * p, 7, VfxRamp.AIR, 2.0f))
                    .ribbon(new VfxSpec.Ribbon(crescentEdge(centre.subtract(d.scale(0.35)), d, w * 0.9f, 11), 0.05f, 5, VfxRamp.AIR, 0.8f))
                    .ribbon(new VfxSpec.Ribbon(crescentEdge(centre.subtract(d.scale(0.8)), d, w * 1.1f, 11), 0.38f, 9, VfxRamp.AIR, 2.0f)); // the reaping arc's wide wake
            from = edge.get(0);
            to = edge.get(edge.size() - 1);
            for (Vec3 tip : new Vec3[] {from, to}) {
                b.emitter(VfxSpec.Emitter.cone(tip, d, 5f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.05f)
                        .count(3 + Math.round(p * 2f)).speed(0.8f + 0.3f * p).scale(0.6f).lifetime(6));
            }
        } else {
            from = centre.add(UP.scale(0.7)).subtract(side.scale(0.5)); // high-outside (the right hand's side)
            to = centre.subtract(UP.scale(0.5)).add(side.scale(0.4));    // low-across
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.08, 8), 0.09f + 0.05f * p, 6, VfxRamp.AIR, 1.6f))
                    .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from.subtract(d.scale(0.3)), to.subtract(d.scale(0.3)), 0.06, 6),
                            0.04f, 5, VfxRamp.AIR, 0.7f));
        }
        Vec3 slash = to.subtract(from);
        Vec3 plane = d.cross(slash).lengthSqr() < 1e-6 ? UP : d.cross(slash).normalize();
        // The staff's reaping arc is banked toward the bender's right (60 degrees off flat) so a side view sees its face.
        AirLook.crescentBlade(b, centre.add(d.scale(0.2)), d, staff ? safe(UP.add(side.scale(1.2))) : plane,
                (float) Math.max(staff ? 1.4 : 0.9, slash.length() * 0.8), (staff ? 0.7f : 0.35f) + 0.1f * p, staff ? 160f : 140f, staff ? 6 : 5, p);
        b.emitter(VfxSpec.Emitter.line(from, to).sprite(CRIT).count(4 + Math.round(p * 3f)).speed(0.08f).lifetime(5))
                .emitter(VfxSpec.Emitter.cone(centre, d, 3f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.04f)
                        .count(4 + Math.round(p * 3f)).speed(1.0f + 0.4f * p).scale(0.5f + 0.2f * p).lifetime(5));
        return b.build();
    }

    /**
     * A blade in flight, ANCHORED to the current (offsets from it): a thin razor crescent of air - a
     * narrow bright crescent ribbon across the heading ({@code halfWidth} each side), the current's thin
     * streak trail, and fine streaks shed off its two horns. Per tick: 1 each.
     */
    public static VfxSpec bladeFlight(float halfWidth, Vec3 heading, float power) {
        float p = clamp(power);
        Vec3 d = safe(heading);
        boolean staff = halfWidth > 0.8f; // the staff's reaping crescent: a wide bright echo ribbon behind the edge
        // The bare-hand blade is drawn wider than its hitbox (a crescent about a block across) so it reads in flight.
        float w = Math.max(0.3f, Math.min(4f, staff ? halfWidth : Math.max(halfWidth, 0.5f)));
        List<Vec3> edge = crescentEdge(Vec3.ZERO, d, w, 9);
        // A blade at 2.2 blocks a tick crosses the stage in a few ticks: its path stays drawn for 10 (a fast packet's pale trail lingers).
        VfxSpec.Builder b = (staff ? streakTrail(VfxSpec.builder(), 0.12f + 0.1f * w, 0f, 0f)
                : streakTrail(VfxSpec.builder(), 1.2f, 0f, 0f, 10, 16, 1.2f))
                .ribbon(new VfxSpec.Ribbon(edge, (staff ? 0.2f : 0.26f) + 0.06f * p, staff ? 6 : 10, VfxRamp.AIR, staff ? 2.6f : 3.9f));
        if (staff) {
            b.ribbon(new VfxSpec.Ribbon(crescentEdge(d.scale(-0.45), d, w * 1.1f, 11), 0.6f, 10, VfxRamp.AIR, 2.6f))
                    .ribbon(new VfxSpec.Ribbon(crescentEdge(d.scale(-1.1), d, w * 1.25f, 11), 0.5f, 10, VfxRamp.AIR, 1.8f));
        } else { // a bright edge with a soft wake behind it, and a banked crescent body that a side view sees
            AirLook.crescentBlade(b, Vec3.ZERO, d, safe(UP.add(side(d).scale(1.2))), 1.5f, 0.8f, 150f, 6, 1f);
            AirLook.crescentBlade(b, d.scale(-0.4), d, safe(UP.add(side(d).scale(1.2))), 1.7f, 0.6f, 150f, 6, 1f);
            b.ribbon(new VfxSpec.Ribbon(crescentEdge(d.scale(-0.3), d, w * 1.1f, 9), 0.5f, 12, VfxRamp.AIR, 2.0f))
                    .ribbon(new VfxSpec.Ribbon(crescentEdge(d.scale(-0.7), d, w * 1.2f, 9), 0.35f, 12, VfxRamp.AIR, 1.4f));
        }
        for (Vec3 tip : new Vec3[] {edge.get(0), edge.get(edge.size() - 1)}) {
            b.emitter(VfxSpec.Emitter.cone(tip, d, 4f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.03f)
                    .count(staff ? 3 : 2).speed(0.3f).scale((staff ? 0.8f : 0.6f) + 0.2f * p).lifetime(staff ? 8 : 6));
        }
        return b.build();
    }

    /** Where a swept crescent turns lava to stone, one-shot: a dust billow and a few gritty specks thrown up. */
    public static VfxSpec lavaCooled(Vec3 at, Vec3 heading) {
        VfxSpec.Builder b = VfxSpec.builder();
        billowBurst(b, at, UP.add(safe(heading).scale(0.4)), 30f, 0.2f, 1, 0.1f, 1.4f, 14);
        return b.emitter(VfxSpec.Emitter.sphere(at, 0.3f).sprite(DUST).ramp(VfxRamp.AIR_DUST).count(3).speed(0.12f).scale(0.8f).lifetime(12)).build();
    }

    /**
     * A thrown rock cut in two by a crescent, one-shot: the boulder bursts into a cloud of tan dust puffs about
     * twice its size (12 billow puffs thrown out in a ball, a few carried on along {@code heading}) with gritty
     * specks and a thin cut ring, all gone in 14 ticks.
     */
    public static VfxSpec rockSplit(Vec3 at, Vec3 heading) {
        Vec3 d = safe(heading);
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3[] axes = {UP, UP.scale(-0.4).add(d), side(d), side(d).scale(-1), d.add(0, 0.4, 0), d.scale(-1).add(0, 0.3, 0)};
        for (Vec3 axis : axes) billowBurst(b, at, axis, 38f, 0.3f, 2, 0.13f, 1.7f, 12);
        b.emitter(VfxSpec.Emitter.sphere(at, 0.4f).sprite(DUST).ramp(VfxRamp.AIR_DUST).count(14).speed(0.2f).scale(1.0f).lifetime(12));
        AirLook.compressedRing(b, at, d, 0.9f, 0.05f, 6);
        return b.build();
    }

    /**
     * Where a blade cuts a block, one-shot: a short bright slash across the cut, sparks off it and
     * chips flung forward along {@code heading} (the cut block's own chips - wood, leaf bits - are sent
     * with it by the current).
     */
    public static VfxSpec bladeCut(Vec3 at, Vec3 heading) {
        Vec3 d = safe(heading);
        Vec3 side = side(d);
        Vec3 a = at.add(side.scale(0.5)).add(UP.scale(0.3));
        Vec3 z = at.subtract(side.scale(0.5)).subtract(UP.scale(0.3));
        Vec3 cutPlane = d.cross(z.subtract(a)).lengthSqr() < 1e-6 ? UP : d.cross(z.subtract(a));
        return AirLook.crescentBlade(VfxSpec.builder(), at, d, cutPlane, 0.7f, 0.07f, 110f, 6, 0.6f)
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(a, z, 0.05, 6), 0.07f, 5, VfxRamp.AIR, 1.5f))
                .emitter(VfxSpec.Emitter.line(a, z).sprite(CRIT).count(5).speed(0.12f).lifetime(5))
                .emitter(VfxSpec.Emitter.cone(at, d, 35f).sprite(DUST).ramp(VfxRamp.AIR_DUST).radius(0.3f)
                        .count(8).speed(0.15f).scale(0.8f).lifetime(14))
                .build();
    }

    /**
     * Where a blade spends itself on a body or a wall, one-shot: a sharp cut, not the soft generic
     * burst - a thin bright ring snapping out square to {@code heading}, two crossed slashes across
     * the point, and a spray of thin sparks and chips flung out along the slash plane.
     */
    public static VfxSpec bladeImpact(Vec3 at, Vec3 heading, float power) {
        float p = clamp(power);
        Vec3 d = safe(heading);
        Vec3 side = side(d);
        Vec3 up = side.cross(d).normalize();
        float reach = 0.55f + 0.25f * p;
        VfxSpec.Builder b = VfxSpec.builder();
        AirLook.compressedRing(b, at, d, 0.7f + 0.3f * p, 0.05f, 6);
        for (int k = 0; k < 2; k++) {
            Vec3 across = side.scale(Math.cos(0.8 + k * 1.6)).add(up.scale(Math.sin(0.8 + k * 1.6)));
            Vec3 a = at.add(across.scale(reach));
            Vec3 z = at.subtract(across.scale(reach));
            AirLook.windRibbon(b, VfxSpec.Ribbon.arc(a, z, 0.04, 6), 0.06f, 5, 1.6f);
            b.emitter(VfxSpec.Emitter.line(a, z).sprite(CRIT).count(5).speed(0.14f).lifetime(5));
        }
        // the blade's crescent stays where it spent itself and fades over ten ticks, so the strike reads on a sheet
        b.mesh(AirLook.bladeAfterimage(at, d, false, 12));
        return b
                .emitter(VfxSpec.Emitter.ring(at, d, 0.15f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(12 + Math.round(p * 6f)).speed(0.55f + 0.2f * p).scale(0.7f).lifetime(5))
                .emitter(VfxSpec.Emitter.cone(at, d, 40f).sprite(DUST).ramp(VfxRamp.AIR_DUST).radius(0.2f)
                        .count(6).speed(0.16f).scale(0.7f).lifetime(12))
                .build();
    }

    // ------------------------------------------------------------------ Yangchen's suffocation (4B Task 25)
    // Composed from the vocabulary only; the base looks above are not touched here. The one air look
    // that takes air AWAY: a hollow, drawn-in sphere at the head, wisps peeling off it and streaming
    // out to the bender's hand, a faint shimmer where the air has thinned. Quiet and small, never a gust.

    /**
     * Yangchen's suffocation, one-shot, cast-moment: the Bagua palm cupping and closing - a tight twist
     * of vortex arcs at the palm, wisps drawn INTO it from in front (the air is taken, not sent) and a
     * thin line of streaks back along {@code dir} toward the palm. No dust, no outward gust.
     */
    public static VfxSpec suffocationRelease(Vec3 palm, Vec3 dir, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        Vec3 ahead = palm.add(d.scale(1.6));
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(palm.add(d.scale(0.5)), 0.7f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(8 + Math.round(p * 4f)).speed(-0.06f).scale(0.45f).lifetime(12))
                .emitter(VfxSpec.Emitter.line(ahead, palm).sprite(STREAK).ramp(VfxRamp.AIR_STREAK).radius(0.06f)
                        .count(4 + Math.round(p * 2f)).speed(0.25f).scale(0.5f).lifetime(8));
        swirlRing(b, palm, 0.25f, 5, 10);
        return b.build();
    }

    /**
     * The held suffocation, ANCHORED to the TARGET (offsets from its feet), re-aimed with update():
     * a hollow sphere of air round the head at {@code head} (two narrow swirl rings above and below
     * the eyes, so the arcs trace a ball, not a halo), wisps peeling OUT of it, a faint vacuum
     * shimmer of tiny short-lived curls inside it, and the drawn-off air streaming from the head
     * along {@code toPalm} (head to the bender's hand) as a line of streaks and a thin bowed thread.
     * Per tick: 1..3 each.
     */
    public static VfxSpec suffocationHold(Vec3 head, Vec3 toPalm, float radius) {
        float r = Math.max(0.3f, Math.min(1f, radius));
        double len = Math.max(0.5, Math.min(24.0, toPalm.length()));
        Vec3 d = safe(toPalm);
        Vec3 palm = head.add(d.scale(len));
        VfxSpec.Builder b = VfxSpec.builder();
        // The pale hollow ball round the head: a see-through shell (the head stays visible inside) plus its two arcs.
        AirLook.vortexShell(b, head, UP, r * 1.45f, 180f, 0.9f, 8, 1f);
        swirlRing(b, head.add(0, r * 0.6f, 0), r * 1.0f, 2, 10);
        swirlRing(b, head.add(0, -r * 0.6f, 0), r * 1.0f, 2, 10);
        b.emitter(VfxSpec.Emitter.sphere(head, r * 1.2f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(3).speed(0.03f).scale(0.6f).lifetime(10))        // peeling out of the sphere
                .emitter(VfxSpec.Emitter.sphere(head, r * 0.7f).sprite(WISP).ramp(VfxRamp.AIR)
                        .count(2).speed(0f).scale(0.25f).lifetime(4))           // the thinned-air shimmer
                .emitter(VfxSpec.Emitter.cone(head.add(d.scale(r)), d, 10f).sprite(STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.12f).count(3).speed((float) Math.min(1.2, len / 10.0)).scale(0.8f).lifetime(10))
                .emitter(VfxSpec.Emitter.line(head.add(d.scale(r)), palm).sprite(WISP).ramp(VfxRamp.AIR).radius(0.05f)
                        .count(3).speed(0.12f).scale(0.5f).lifetime(8));
        // The ribbon runs FIRST point -> LAST: out of the head, ending in the bender's hand (never toward the head).
        AirLook.windRibbon(b, VfxSpec.Ribbon.arc(head.add(d.scale(r)), palm, Math.min(0.6, len * 0.05), 10), 0.08f, 8, 1f);
        // Two spiralling wind threads wound along the way, so the drawn air reads at eight blocks.
        for (int k = 0; k < 2; k++) {
            AirLook.twist(b, head.add(d.scale(r)), palm, 0.3f, 0.08f, (float) Math.max(1.5, len * 0.35), (float) (k * Math.PI), 0.1f, 8, 1f);
        }
        return b.build();
    }

    /**
     * The bender's closing palm while it holds, ANCHORED to the BENDER (offsets from its feet),
     * re-aimed with update(): the drawn air arriving - wisps sucked into the palm at {@code palm}
     * from along {@code toTarget}, and a small tight twist there. Per tick: 1..2 each.
     */
    public static VfxSpec suffocationPalm(Vec3 palm, Vec3 toTarget) {
        Vec3 d = safe(toTarget);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(palm.add(d.scale(0.9)), d.scale(-1), 15f).sprite(WISP).ramp(VfxRamp.AIR)
                        .radius(0.15f).count(2).speed(0.08f).scale(0.35f).lifetime(10));
        return swirlRing(b, palm, 0.2f, 1, 8).build();
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0, v.z);
        return h.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : h.normalize();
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
