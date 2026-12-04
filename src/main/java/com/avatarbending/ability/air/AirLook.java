package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Air's shapes on the VFX toolkit (like {@code FireLook} for fire): translucent white-blue WIND
 * meshes and ribbons, drawn on the client by {@code client.vfx.WindPainter} (any mesh or ribbon in an
 * air ramp is wind: streaky band textures, mostly alpha-blended, no hot core, a whisper of bloom).
 * {@link AirVfx} composes these with air's particles (wisps, streaks, swirls, dust); abilities call
 * {@link AirVfx}, never this directly, unless they are building a new AirVfx look.
 *
 * <ul>
 *   <li>{@link #vortexShell} - a spinning see-through shell of swirling bands (shield dome, cocoon,
 *       stance guard; spout/tornado bodies);</li>
 *   <li>{@link #ball} - a ball of compressed, spinning air with an optional tail of wind lines;</li>
 *   <li>{@link #gustCone} / {@link #suction} - a cone of streaks flowing out (push, gust) or in (pull);</li>
 *   <li>{@link #windRibbon} / {@link #twist} - a textured band of wind lines along points, or wound
 *       round an axis as a helix; wind flows from the FIRST point to the LAST;</li>
 *   <li>{@link #crescentBlade} - a wind blade (swipe, staff and knife blades);</li>
 *   <li>{@link #compressedRing} - a ring of compressed air square to a strike; {@link #shockRing} - a
 *       flat expanding ring of wind (impacts, landings, bursts);</li>
 *   <li>{@link #puff} - a curling swirl that opens and fades (a release, a deflection).</li>
 * </ul>
 * No heat, no bloom-weighted glow, no shake (a big blast may add one with {@code b.shake}), no decals.
 * {@code power} is 0..1 and clamped. Pure data apart from Vec3.
 */
public final class AirLook {
    /** Default spin of a held vortex shell, turns per second. */
    public static final float SHELL_SPIN = 0.55f;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private AirLook() {}

    /**
     * A vortex shell centred on {@code centre}, pole on {@code axis}: {@code capDegrees} 180 is a whole
     * sphere, 90 a dome standing on its rim. {@code spin} turns per second (the bands also scroll).
     * {@code lifetime} is the one-shot life, or a sustained shell's fade-out.
     */
    public static VfxSpec.Builder vortexShell(VfxSpec.Builder b, Vec3 centre, Vec3 axis, float radius, float capDegrees,
                                              float spin, int lifetime, float power) {
        float p = clamp(power);
        return b.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, centre).axis(safe(axis)).radius(Math.max(0.2f, Math.min(16f, radius)))
                .arc(Math.max(10f, Math.min(180f, capDegrees))).spin(Math.max(-8f, Math.min(8f, spin)))
                .lifetime(Math.max(1, lifetime)).ramp(VfxRamp.AIR).intensity(0.75f + 0.25f * p));
    }

    /** A spinning ball of air at {@code centre}; a {@code tailLength} &gt; 0 streams wind lines back from {@code heading}. */
    public static VfxSpec.Builder ball(VfxSpec.Builder b, Vec3 centre, float radius, Vec3 heading, float tailLength,
                                       int lifetime, float power) {
        return b.mesh(ballMesh(centre, radius, heading, tailLength, lifetime, power));
    }

    static VfxSpec.Mesh ballMesh(Vec3 centre, float radius, Vec3 heading, float tailLength, int lifetime, float power) {
        float p = clamp(power);
        return VfxSpec.Mesh.of(MeshKind.ORB, centre).axis(safe(heading)).radius(Math.max(0.08f, Math.min(4f, radius)))
                .length(Math.max(0f, Math.min(8f, tailLength))).spin(1.3f + 0.8f * p).lifetime(Math.max(1, lifetime))
                .ramp(VfxRamp.AIR).intensity(0.8f + 0.2f * p).build();
    }

    /**
     * A gust: a cone of wind from {@code apex} along {@code dir}, {@code length} long, {@code radius}
     * wide at its far end, the streaks flowing outward and twisting {@code twist} turns a second.
     */
    public static VfxSpec.Builder gustCone(VfxSpec.Builder b, Vec3 apex, Vec3 dir, float length, float radius,
                                           float twist, int lifetime, float power) {
        float p = clamp(power);
        return b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, apex).axis(safe(dir)).length(Math.max(0.3f, Math.min(32f, length)))
                .radius(Math.max(0.1f, Math.min(16f, radius))).arc(36f).spin(Math.max(0.3f, Math.min(4f, Math.abs(twist))))
                .lifetime(Math.max(1, lifetime)).ramp(VfxRamp.AIR).intensity(0.55f + 0.3f * p));
    }

    /**
     * A spinning column or funnel of wind from {@code base} along {@code axis}, {@code height} long,
     * radius {@code r0} at the base flaring to {@code r1} (spout, tornado, a directed funnel's barrel).
     */
    public static VfxSpec.Builder column(VfxSpec.Builder b, Vec3 base, Vec3 axis, float height, float r0, float r1,
                                         float twist, int lifetime, float power) {
        float p = clamp(power);
        float top = Math.max(0.1f, Math.min(16f, r1));
        float ratio = Math.max(0f, Math.min(1f, r0 / top));
        return b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, base).axis(safe(axis)).length(Math.max(0.3f, Math.min(32f, height)))
                .radius(top).arc(360f * ratio).spin(Math.max(0.3f, Math.min(4f, Math.abs(twist))))
                .lifetime(Math.max(1, lifetime)).ramp(VfxRamp.AIR).intensity(0.75f + 0.25f * p));
    }

    /**
     * Suction: a cone opening from {@code palm} along {@code dir} to a {@code mouth}-wide mouth
     * {@code reach} out, the streaks flowing IN toward the palm, plus two wind ribbons wound round
     * the axis and running inward - the air hooked back to the hand.
     */
    public static VfxSpec.Builder suction(VfxSpec.Builder b, Vec3 palm, Vec3 dir, float reach, float mouth,
                                          int lifetime, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        float r = Math.max(1f, Math.min(24f, reach));
        b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, palm).axis(d).length(r).radius(Math.max(0.2f, Math.min(6f, mouth)))
                .arc(20f).spin(-(1.2f + 0.6f * p)).lifetime(Math.max(1, lifetime)).ramp(VfxRamp.AIR).intensity(0.5f + 0.2f * p));
        Vec3 far = palm.add(d.scale(r));
        for (int k = 0; k < 2; k++) {
            twist(b, far, palm, mouth * 0.9f, 0.1f, 1.25f, (float) (k * Math.PI), 0.26f + 0.1f * p, lifetime, 1.0f);
        }
        return b;
    }

    /** A band of wind lines through {@code points} (2..64), flowing first to last. */
    public static VfxSpec.Builder windRibbon(VfxSpec.Builder b, List<Vec3> points, float width, int lifetime, float brightness) {
        return b.ribbon(new VfxSpec.Ribbon(points, Math.max(0.02f, Math.min(1.5f, width)), Math.max(1, lifetime),
                VfxRamp.AIR, Math.max(0f, Math.min(2f, brightness))));
    }

    /**
     * A helix of wind from {@code from} to {@code to}: radius {@code r0} at the start easing to
     * {@code r1} at the end, {@code turns} turns, starting at angle {@code phase}. The wind flows
     * from {@code from} to {@code to}.
     */
    public static VfxSpec.Builder twist(VfxSpec.Builder b, Vec3 from, Vec3 to, float r0, float r1, float turns,
                                        float phase, float width, int lifetime, float brightness) {
        return windRibbon(b, helix(from, to, r0, r1, turns, phase, 20), width, lifetime, brightness);
    }

    static List<Vec3> helix(Vec3 from, Vec3 to, float r0, float r1, float turns, float phase, int n) {
        Vec3 axis = to.subtract(from);
        Vec3 d = safe(axis);
        Vec3 u = d.cross(UP);
        u = u.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : u.normalize();
        Vec3 v = u.cross(d).normalize();
        List<Vec3> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double f = i / (double) (n - 1);
            double a = phase + f * turns * Math.PI * 2;
            double r = r0 + (r1 - r0) * f;
            out.add(from.add(axis.scale(f)).add(u.scale(Math.cos(a) * r)).add(v.scale(Math.sin(a) * r)));
        }
        return out;
    }

    /**
     * A wind blade whose belly (the middle of its outer edge) is at {@code belly}, leading along
     * {@code heading}, lying in the plane normal to {@code planeNormal}: {@code radius} the curve's
     * outer radius, {@code width} its thickness at the middle, {@code arcDegrees} its span.
     */
    public static VfxSpec.Builder crescentBlade(VfxSpec.Builder b, Vec3 belly, Vec3 heading, Vec3 planeNormal, float radius,
                                                float width, float arcDegrees, int lifetime, float power) {
        return b.mesh(crescentMesh(belly, heading, planeNormal, radius, width, arcDegrees, lifetime, power));
    }

    static VfxSpec.Mesh crescentMesh(Vec3 belly, Vec3 heading, Vec3 planeNormal, float radius, float width,
                                     float arcDegrees, int lifetime, float power) {
        float p = clamp(power);
        Vec3 n = safe(planeNormal);
        Vec3 h = safe(heading);
        Vec3 inPlane = h.subtract(n.scale(h.dot(n)));
        inPlane = inPlane.lengthSqr() < 1e-6 ? safe(n.cross(UP)) : inPlane.normalize();
        float r = Math.max(0.2f, Math.min(8f, radius));
        return VfxSpec.Mesh.of(MeshKind.CRESCENT, belly.subtract(inPlane.scale(r))).axis(n).side(inPlane).radius(r)
                .length(Math.max(0.03f, Math.min(r, width))).arc(Math.max(20f, Math.min(300f, arcDegrees)))
                .lifetime(Math.max(1, lifetime)).ramp(VfxRamp.AIR).intensity(0.85f + 0.15f * p).build();
    }

    /** A ring of compressed air round {@code centre}, square to {@code axis}, snapping outward. */
    public static VfxSpec.Builder compressedRing(VfxSpec.Builder b, Vec3 centre, Vec3 axis, float radius, float band,
                                                 int lifetime) {
        return b.mesh(VfxSpec.Mesh.of(MeshKind.RING, centre).axis(safe(axis)).radius(Math.max(0.1f, Math.min(8f, radius)))
                .length(Math.max(0.04f, Math.min(2f, band))).spin(1.5f).lifetime(Math.max(1, lifetime)).ramp(VfxRamp.AIR)
                .intensity(1f));
    }

    /** A flat ring of wind expanding from {@code centre} to {@code radius} in the plane normal to {@code normal}. */
    public static VfxSpec.Builder shockRing(VfxSpec.Builder b, Vec3 centre, Vec3 normal, float radius, int lifetime,
                                            float power) {
        float p = clamp(power);
        float r = Math.max(0.3f, Math.min(24f, radius));
        return b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, centre).axis(safe(normal)).radius(r).length(0.25f + 0.12f * r)
                .lifetime(Math.max(2, lifetime)).ramp(VfxRamp.AIR).intensity(0.85f + 0.15f * p));
    }

    /** A puff: a curling swirl of {@code radius} that opens and fades over {@code lifetime}. */
    public static VfxSpec.Builder puff(VfxSpec.Builder b, Vec3 at, float radius, int lifetime) {
        return b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(Math.max(0.1f, Math.min(6f, radius)))
                .lifetime(Math.max(2, lifetime)).ramp(VfxRamp.AIR).intensity(1f));
    }

    /** CONSTANTS: the packet tube's radius at the head and at the hand (blocks: 0.7 and 0.25 wide as radii), longest tube drawn. */
    static final float PACKET_TUBE_HEAD = 0.35f;
    static final float PACKET_TUBE_HAND = 0.125f;
    static final float PACKET_TUBE_MAX = 16f;

    /** Where the body's mesh starts, relative to the current: the packet tube starts back where the packet left from. Pure. */
    public static Vec3 bodyShift(AirProjectileConstruct.Shape shape, Vec3 heading, float travelled) {
        if (shape != AirProjectileConstruct.Shape.PACKET && shape != AirProjectileConstruct.Shape.SWEEP) return Vec3.ZERO;
        float len = Math.max(0.05f, Math.min(PACKET_TUBE_MAX, Math.max(0f, travelled)));
        return safe(heading).scale(-len);
    }

    /**
     * The body of a travelling air current, drawn every frame by its entity renderer from the
     * current's synced state (so it shows from the first frame, before any effect packet): a packet
     * or ball is a spinning ball of air with a tail of wind lines; a bullet a small dense ball with a
     * long thin tail; a swipe crescent a wide wind blade, a blade a thin razor one, both lying almost
     * flat across the heading, belly first; a wake a wide ball. Offsets are relative to the current.
     *
     * @param travelled how far the current has flown (its tail never reaches back past the caster)
     */
    public static VfxSpec.Mesh currentBody(AirProjectileConstruct.Shape shape, float power, float halfWidth, Vec3 heading,
                                           float travelled) {
        float p = clamp(power);
        float hw = Math.max(0f, Math.min(3f, halfWidth));
        Vec3 d = safe(heading);
        float room = Math.max(0f, travelled);
        return switch (shape) {
            case BULLET -> // a pressure-point bullet is tiny (0.08 half width: a 0.22 ball); a staged rival one is thicker and reads on a contact sheet
            ballMesh(Vec3.ZERO, 0.06f + 2.0f * hw, d, Math.min(room, 4.5f), 5, Math.max(p, 0.8f));
            case BALL -> ballMesh(Vec3.ZERO, Math.max(0.45f, hw * 0.9f), d, Math.min(room, 1.2f), 6, p);
            case WAKE -> ballMesh(Vec3.ZERO, Math.max(0.55f, hw * 0.8f), d, Math.min(room, 1.5f), 6, p);
            // banked well off flat so a side-on viewer sees the blade, not its edge
            // (the swipe is drawn as the fan of {@link #swipeFan}; this is its middle stroke)
            case CRESCENT -> swipeFan(d, hw < 0.3f ? 1.5f : hw, p).get(1).mesh();
            // the staff's two-handed reaping crescent (half width over 0.8) is longer, thicker and brighter than the hand's razor
            case BLADE -> hw > 0.8f
                    ? crescentMesh(Vec3.ZERO, d, tiltedUp(d, 1.2), hw * 2.2f, 1.2f + 0.1f * p, 160f, 4, 1f)
                    : crescentMesh(Vec3.ZERO, d, tiltedUp(d, 0.4), Math.max(1.6f, hw * 4.5f), 0.8f + 0.1f * p, 140f, 4, Math.max(p, 0.9f));
            // the air blast packet: a translucent cyan tube from where it left to where it is now, narrow at the hand and
            // wider toward the head (show: 0.25 to 0.7 blocks), drawn from {@link #bodyShift}
            case PACKET, SWEEP -> VfxSpec.Mesh.of(MeshKind.CONE, Vec3.ZERO).axis(d)
                    .length(Math.max(0.05f, Math.min(PACKET_TUBE_MAX, room))).radius(PACKET_TUBE_HEAD)
                    .arc(360f * PACKET_TUBE_HAND / PACKET_TUBE_HEAD).spin(1.2f).lifetime(4).ramp(VfxRamp.AIR_CYAN)
                    .intensity(0.9f).build();
            // a blast packet crosses its range in a few ticks: the long tail is what the eye catches
            default -> ballMesh(Vec3.ZERO, 0.42f + 0.18f * p, d, Math.min(room, 2.6f + 1.2f * p), 4, p);
        };
    }

    /**
     * The bold body a flying air blade is drawn with on top of its razor edge (client painter
     * {@code WindPainter.paintBlade}): a wide, bright crescent that reads at recorder distance. The hand's
     * blade is a steep (banked 66 degrees) crescent {@link #BLADE_HAND_CHORD} blocks across; the staff's is
     * wider ({@link #BLADE_STAFF_CHORD}) and flatter (banked 45 degrees). The belly leads along {@code heading}.
     * Visual width only: the hit width is the ability's own ruling.
     */
    public static VfxSpec.Mesh bladeBody(Vec3 heading, boolean staff) {
        Vec3 d = safe(heading);
        float chord = staff ? BLADE_STAFF_CHORD : BLADE_HAND_CHORD;
        float arc = staff ? 110f : 150f;
        float radius = (float) (chord / 2.0 / Math.sin(Math.toRadians(arc / 2.0)));
        return crescentMesh(Vec3.ZERO, d, tiltedUp(d, staff ? 1.0 : 2.2), radius, staff ? 0.6f : 0.4f, arc, CRESCENT_LIFE, 1f);
    }

    /**
     * The blade's bold body left standing where it spent itself: the same crescent as {@link #bladeBody}, centred on
     * {@code at}, fading over {@code lifetime} ticks. Marked by the {@link VfxRamp#AIR_STREAK} ramp (no other
     * crescent uses it), which tells the painter to draw it bold ({@code WindPainter.paintBlade}).
     */
    public static VfxSpec.Mesh bladeAfterimage(Vec3 at, Vec3 heading, boolean staff, int lifetime) {
        VfxSpec.Mesh m = bladeBody(heading, staff);
        return new VfxSpec.Mesh(m.kind(), m.origin().add(at), m.axis(), m.side(), m.radius(), m.length(), m.arcDegrees(), m.spin(),
                Math.max(1, lifetime), VfxRamp.AIR_STREAK, m.intensity());
    }

    /**
     * CONSTANTS (fight feel 2.4): a crescent is 0.9-1.3 blocks long and lives 3-5 ticks. {@code CRESCENT_RADIUS_*} are the
     * outer radii of a 140 degree crescent whose chord is {@link #CRESCENT_CHORD_MIN} and {@link #CRESCENT_CHORD_MAX};
     * {@code CRESCENT_HALF_CHORD} is half the longest, the reach of its flat edge strokes.
     */
    public static final float CRESCENT_CHORD_MIN = 0.9f;
    public static final float CRESCENT_CHORD_MAX = 1.3f;
    public static final int CRESCENT_LIFE = 4;
    public static final float CRESCENT_RADIUS_MIN = 0.48f;
    public static final float CRESCENT_RADIUS_MAX = 0.69f;
    public static final float CRESCENT_HALF_CHORD = CRESCENT_CHORD_MAX / 2f;

    /** CONSTANTS (fight feel 2.4): the swipe is drawn as a fan of this many strokes, each yawed this far off the heading at the wings. */
    public static final int SWIPE_STROKES = 3;
    public static final float SWIPE_FAN_YAW_DEG = 15f;
    /** CONSTANT: the swipe's hit radius around its half width (AirSwipe.crescent): the hit box is {@code 2 * (halfWidth + this)} wide. */
    public static final float SWIPE_HIT_RADIUS = 0.3f;
    /** CONSTANT: how far each stroke's plane is banked toward the side (lean of the plane normal), so a camera behind the caster sees its face. */
    static final double SWIPE_BANK_LEAN = 0.5;

    /**
     * One stroke of the swipe's fan: its {@code mesh} (a flat crescent, offsets from the current), the lateral
     * {@code centre} of its tips across the heading and the {@code span} its tips cover across the heading.
     */
    public record FanStroke(VfxSpec.Mesh mesh, double centre, double span) {}

    /**
     * The swipe's crescent as a FAN of {@link #SWIPE_STROKES} thin flat strokes that together span the full hit width
     * ({@code 2 * (halfWidth + SWIPE_HIT_RADIUS)}) across {@code heading}: the middle stroke straight ahead, the wings yawed out
     * {@link #SWIPE_FAN_YAW_DEG} degrees and trailing a little, each a quarter of the width over a third of it so the
     * tips meet. What is drawn is what hits: the hit is a box that wide. Pure.
     */
    public static java.util.List<FanStroke> swipeFan(Vec3 heading, float halfWidth, float power) {
        Vec3 d = safe(heading);
        Vec3 flat = new Vec3(d.x, 0, d.z);
        flat = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = flat.cross(UP).normalize();
        float w = Math.max(0.3f, Math.min(4f, halfWidth)) + SWIPE_HIT_RADIUS;
        double slot = 2.0 * w / SWIPE_STROKES;
        double yaw = Math.toRadians(SWIPE_FAN_YAW_DEG);
        java.util.List<FanStroke> out = new java.util.ArrayList<>(SWIPE_STROKES);
        for (int i = 0; i < SWIPE_STROKES; i++) {
            double t = i - (SWIPE_STROKES - 1) / 2.0;            // -1, 0, 1
            double a = t * yaw;                                    // wings yawed outward
            Vec3 dir = flat.scale(Math.cos(a)).add(side.scale(Math.sin(a)));
            double span = slot * 1.02;                             // a hair of overlap: no gap between strokes
            double chord = span / Math.max(0.5, Math.cos(a)) / Math.cos(Math.atan(SWIPE_BANK_LEAN)); // tips are across the yawed, banked stroke
            float arc = 140f;
            float radius = (float) (chord / (2.0 * Math.sin(Math.toRadians(arc / 2.0))));
            double lateral = t * slot;
            Vec3 belly = side.scale(lateral).add(flat.scale(-0.3 * Math.abs(t)));
            Vec3 plane = UP.add(side.scale(SWIPE_BANK_LEAN)).normalize();
            VfxSpec.Mesh m = crescentMesh(belly, dir, plane, radius, 0.25f + 0.05f * clamp(power), arc, CRESCENT_LIFE, power);
            out.add(new FanStroke(m, lateral, span));
        }
        return out;
    }

    /** The chord (tip to tip) of a crescent mesh. */
    public static double chordOf(VfxSpec.Mesh m) {
        return 2.0 * m.radius() * Math.sin(Math.toRadians(m.arcDegrees() / 2.0));
    }

    /** CONSTANT: how wide (blocks, tip to tip) the drawn blade crescents are (the hand's: the show's 0.9-1.3). */
    public static final float BLADE_HAND_CHORD = 1.3f;
    public static final float BLADE_STAFF_CHORD = 3.2f;

    /**
     * The denser shell drawn round a levitation sphere that carries a load (half width {@link AirBall#CARRY_SIZE}): two
     * bright spinning orbs about a block across, so the creature inside is seen wrapped in wind. Empty for any other body.
     */
    public static java.util.List<VfxSpec.Mesh> carryShell(AirProjectileConstruct.Shape shape, float halfWidth, Vec3 heading) {
        if (shape != AirProjectileConstruct.Shape.BALL || Math.abs(halfWidth - AirBall.CARRY_SIZE) > 0.01f) {
            return java.util.List.of();
        }
        Vec3 d = safe(heading);
        return java.util.List.of(
                VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).axis(d).radius(1.25f).length(0f).spin(1.1f).lifetime(4)
                        .ramp(VfxRamp.AIR).intensity(1.0f).build(),
                VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).axis(UP).radius(0.95f).length(0f).spin(-1.6f).lifetime(4)
                        .ramp(VfxRamp.AIR).intensity(1.1f).build());
    }

    /** World-up leaned {@code lean} toward the heading's side: a crescent's plane, slightly banked. */
    private static Vec3 tiltedUp(Vec3 d, double lean) {
        Vec3 side = d.cross(UP);
        if (side.lengthSqr() < 1e-6) return new Vec3(1, 0, 0);
        return UP.add(side.normalize().scale(lean)).normalize();
    }

    private static Vec3 safe(Vec3 v) { return v.lengthSqr() < 1e-8 ? UP : v.normalize(); }

    static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
