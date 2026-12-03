package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The looks of lane-air-area's families (Air Bomb, Breath of Wind, Directed Funnel, Tornado,
 * Concussive Wake), as data (ruling AA-1: a separate class so lane-air's own appends to
 * {@link AirVfx} never collide with these). Composed from the public {@link AirVfx} vocabulary
 * (wisps, streaks, swirl rings, dust) plus the vfx-engine volume meshes ({@link MeshKind}) in the
 * AIR ramps: pale, see-through white-blue air, sandy dust at the feet. Never fire: no embers, no
 * heat. The base looks of {@link AirVfx} are not touched here.
 *
 * <p>Sustained (anchored) specs keep per-tick particle counts at 1..6 (VfxSpec contract); their
 * offsets are from the anchor's feet. Pure apart from Vec3.
 */
public final class AirAreaVfx {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private AirAreaVfx() {}

    // ------------------------------------------------------------------ Air Bomb (4B Task 15)

    /**
     * Arming the bomb (the cast moment of the PRIMARY): air drawn in from all round to a tight
     * ball between the crossed forearms at the chest. One-shot.
     */
    public static VfxSpec bombArm(Vec3 chest, float power) {
        float p = clamp(power);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(chest, 1.4f + 0.6f * p).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(14 + Math.round(10 * p)).speed(-0.09f).scale(0.9f).lifetime(14))
                .emitter(VfxSpec.Emitter.sphere(chest, 1.2f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(8).speed(-0.12f).scale(0.7f).lifetime(9))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, chest).radius(0.22f + 0.1f * p).lifetime(10)
                        .ramp(VfxRamp.AIR).intensity(0.9f))
                .build();
    }

    /**
     * The armed bomb, ANCHORED to the bender: the compressed ball of air held at the chest,
     * spinning, with wisps still being drawn into it, while the bender falls. Sustained.
     */
    public static VfxSpec bombArmed(float power) {
        float p = clamp(power);
        Vec3 chest = new Vec3(0, 1.15, 0);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, chest.add(0, -0.1, 0)).radius(0.2f + 0.08f * p).arc(180f).spin(3f)
                        .lifetime(10).ramp(VfxRamp.AIR).intensity(0.5f))
                .emitter(VfxSpec.Emitter.sphere(chest, 0.9f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(2).speed(-0.05f).scale(0.6f).lifetime(10));
        return AirVfx.swirlRing(b, chest, 0.42f + 0.1f * p, 1, 10).build();
    }

    /** CONSTANTS: the landing's billow puffs: launch speed along each jet (60 degrees above the ground; it coasts about 7.7 times
     *  that in 14 ticks, ~3.6 blocks up), scale, life (ticks), jet count, ring radius round the caster, horizontal part of the jet. */
    static final float BOMB_PUFF_RISE = 0.55f;
    static final float BOMB_PUFF_SCALE = 1.7f;
    static final int BOMB_PUFF_LIFE = 14;
    static final int BOMB_JETS = 6;
    static final float BOMB_RING_R = 1.2f;
    static final float BOMB_JET_OUT = 0.6f;

    /**
     * The landing blast: an outward current in ALL directions along the ground. A flat shockwave
     * ring races out to {@code radius}, a low dome of air bursts and fades, wind streaks fly
     * outward, a ring of opaque billow puffs is thrown up and out, and the ground shakes. {@code dome} = a full sphere
     * (the standing explosion) instead of a low dome. One-shot.
     */
    public static VfxSpec bombBlast(Vec3 centre, float radius, float power, boolean sphere) {
        float p = clamp(power);
        float r = Math.max(1f, Math.min(16f, radius));
        Vec3 ground = centre.add(0, 0.08, 0);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, ground).axis(UP).radius(r).length(1.0f + 0.8f * p)
                        .lifetime(14).ramp(VfxRamp.AIR).intensity(1.6f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, ground.add(0, 0.7, 0)).axis(UP).radius(r * 0.75f)
                        .length(0.35f + 0.3f * p).lifetime(9).ramp(VfxRamp.AIR_STREAK).intensity(1.1f))
                // A faint, fast pressure front: seen for a few frames, never a glass bubble.
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, sphere ? centre.add(0, 1.0, 0) : ground)
                        .radius(sphere ? r * 0.4f : r * 0.35f).arc(sphere ? 180f : 70f).spin(2.5f)
                        .lifetime(5).ramp(VfxRamp.AIR_STREAK).intensity(0.22f))
                .emitter(VfxSpec.Emitter.ring(ground.add(0, 0.3, 0), UP, 0.6f).sprite(AirVfx.STREAK)
                        .ramp(VfxRamp.AIR_STREAK).count(30 + Math.round(20 * p)).speed(0.35f + 0.05f * r)
                        .scale(1.3f + 0.5f * p).lifetime(12))
                .emitter(VfxSpec.Emitter.sphere(centre.add(0, 0.8, 0), 0.6f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(16 + Math.round(10 * p)).speed(0.18f + 0.03f * r).scale(1.4f).lifetime(14));
        // The show's thick billowing plumes: opaque cream-grey puffs on a ring, thrown up AND out, climbing about two
        // body heights (3-4 blocks) in BOMB_PUFF_LIFE ticks, plus a low skid of puffs rolling out along the ground.
        // About 10 puffs only: six slanted jets round a ring just outside the caster (so the bender stays visible inside it),
        // each up and out, plus a low skid ring. All gone by BOMB_PUFF_LIFE ticks.
        for (int k = 0; k < BOMB_JETS; k++) {
            double ang = 2 * Math.PI * (k + 0.5) / BOMB_JETS;
            Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
            Vec3 axis = out.scale(BOMB_JET_OUT).add(0, 1, 0);
            AirVfx.billowBurst(b, ground.add(out.scale(BOMB_RING_R)).add(0, 0.4, 0), axis, 12f, 0.15f, 1, BOMB_PUFF_RISE,
                    BOMB_PUFF_SCALE, BOMB_PUFF_LIFE);
        }
        AirVfx.billowRing(b, ground.add(0, 0.5, 0), UP, BOMB_RING_R, 4, 0.3f, BOMB_PUFF_SCALE * 0.9f, BOMB_PUFF_LIFE);
        b.shake(centre, 0.2f + 0.3f * p + (sphere ? 0.15f : 0f), 8f + r, VfxSpec.ShakeKind.EXPLOSION);
        return b.build();
    }

    /**
     * The standing explosion's gather, ANCHORED to the bender during the clip's anticipation:
     * everything drawn inward to the navel - a shrinking veil of wisps and a spinning core. Sustained.
     */
    public static VfxSpec explosionGather(float power) {
        float p = clamp(power);
        Vec3 navel = new Vec3(0, 0.95, 0);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, navel).radius(0.3f + 0.12f * p).lifetime(10)
                        .ramp(VfxRamp.AIR).intensity(1.3f))
                // Inward-rushing converging cones and a spinning band round the waist.
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, navel).axis(UP).radius(0.9f).length(0.35f).spin(3.5f)
                        .lifetime(8).ramp(VfxRamp.AIR_STREAK).intensity(0.7f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, navel.add(0, 0.3, 0)).axis(UP).radius(0.6f).length(0.3f).spin(-4f)
                        .lifetime(8).ramp(VfxRamp.AIR).intensity(0.7f))
                .emitter(VfxSpec.Emitter.sphere(navel, 2.6f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(6).speed(-0.16f).scale(1.6f).lifetime(14))
                .emitter(VfxSpec.Emitter.sphere(navel, 2.4f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(6).speed(-0.2f).scale(1.5f).lifetime(11))
                .emitter(VfxSpec.Emitter.ring(navel.add(0, -0.7, 0), UP, 2.2f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(4).speed(-0.2f).scale(1.4f).lifetime(10));
        AirVfx.swirlRing(b, navel, 1.1f, 2, 12);
        return AirVfx.dustSwirl(b, new Vec3(0, 0.1, 0), 3.0f, 4).build();
    }

    // ------------------------------------------------------------------ Breath of Wind (4B Task 16)

    /** The mouth, as an offset from the feet, a little along the look. */
    static Vec3 mouthOffset(Vec3 look) { return new Vec3(0, 1.5, 0).add(safe(look).scale(0.3)); }

    /**
     * The held breath, ANCHORED to the bender and re-aimed with update(): a see-through cone of
     * rushing air from the mouth (a needle-thin jet, or the wide gale), streaks racing along it and
     * wisps curling off its rim. Sustained.
     */
    public static VfxSpec breath(Vec3 look, float range, float halfAngle, boolean gale) {
        Vec3 d = safe(look);
        Vec3 mouth = mouthOffset(d);
        Vec3 start = gale ? mouth.add(d.scale(0.25)) : mouth; // the gale's cone opens right at the lips
        float r = Math.max(1f, Math.min(24f, range));
        float half = Math.max(1f, Math.min(60f, halfAngle));
        float far = gale ? Math.min(1.8f, (float) (Math.tan(Math.toRadians(half)) * r * 0.5)) // a wide gust, about 1.8 blocks across at the far end
                : (float) Math.min(16.0, Math.tan(Math.toRadians(half)) * r * 0.5) + 0.06f;
        // The tap's gust: a short visible cone (a scaled-down hold), whatever the needle-thin physics.
        float tapLen = Math.min(r * 0.55f, 6.5f);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, start).axis(d).length(gale ? r * 0.8f : tapLen).radius(gale ? far : 1.15f)
                        .lifetime(8).ramp(VfxRamp.AIR_STREAK).intensity(gale ? 0.9f : 0.55f))
                .emitter(VfxSpec.Emitter.cone(mouth, d, gale ? half * 0.7f : 16f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.05f).count(gale ? 12 : 5).speed(gale ? 1.0f : 0.9f).scale(gale ? 1.4f : 1.2f).lifetime(gale ? 9 : 10))
                .emitter(VfxSpec.Emitter.cone(mouth, d, gale ? half : 22f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .radius(0.1f).count(gale ? 8 : 4).speed(gale ? 0.5f : 0.45f).scale(gale ? 1.5f : 1.0f).lifetime(gale ? 12 : 14));
        if (gale) { // dense nested cones spinning against each other, and rings widening along it: a cone, not lines
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, start).axis(d).length(r * 0.8f).radius(far * 0.7f).spin(2.5f)
                    .lifetime(8).ramp(VfxRamp.AIR).intensity(1.0f));
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, start).axis(d).length(r * 0.7f).radius(far * 0.4f).spin(-3f)
                    .lifetime(8).ramp(VfxRamp.AIR).intensity(1.0f));
            for (int i = 1; i <= 4; i++) {
                b.mesh(VfxSpec.Mesh.of(MeshKind.RING, start.add(d.scale(r * 0.17 * i))).axis(d)
                        .radius(0.25f + far * 0.22f * i).length(0.22f).spin(i % 2 == 0 ? 3f : -3f).lifetime(8)
                        .ramp(VfxRamp.AIR_STREAK).intensity(1.1f));
            }
        }
        if (!gale) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, start).axis(d).length(tapLen * 0.8f).radius(0.8f).spin(2f)
                    .lifetime(8).ramp(VfxRamp.AIR).intensity(0.5f));
            for (int i = 1; i <= 2; i++) {
                b.mesh(VfxSpec.Mesh.of(MeshKind.RING, start.add(d.scale(tapLen * 0.3 * i))).axis(d)
                        .radius(0.3f + 0.28f * i).length(0.2f).spin(i % 2 == 0 ? 3f : -3f).lifetime(8)
                        .ramp(VfxRamp.AIR_STREAK).intensity(0.9f));
            }
        }
        if (gale) AirVfx.dustSwirl(b, new Vec3(0, 0.1, 0), 1.0f, 1);
        return b.build();
    }

    /** The deep inhale's look at the release: air drawn into the mouth from in front. One-shot. */
    public static VfxSpec inhale(Vec3 mouth, Vec3 look, float power) {
        float p = clamp(power);
        Vec3 d = safe(look);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(mouth.add(d.scale(1.2)), 1.0f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(8 + Math.round(8 * p)).speed(-0.07f).scale(0.7f).lifetime(12))
                .build();
    }

    /**
     * Amplify: the whistle's (or chime's) note carried on the breath - three thin rings racing
     * away from the mouth along the look, nearly invisible (the bison whistle is above hearing). One-shot.
     */
    public static VfxSpec amplify(Vec3 mouth, Vec3 look) {
        Vec3 d = safe(look);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < 3; i++) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, mouth.add(d.scale(0.6 + 1.4 * i))).axis(d)
                    .radius(1.2f + 1.2f * i).length(0.12f).lifetime(10 + 4 * i).ramp(VfxRamp.AIR_STREAK).intensity(0.7f));
        }
        return b.emitter(VfxSpec.Emitter.cone(mouth, d, 8f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .count(6).speed(1.2f).scale(0.6f).lifetime(10)).build();
    }

    /** A later ring of the twisting wind, one-shot a few ticks after the first: another pair of rings grows out to {@code radius}. */
    public static VfxSpec twistingWave(Vec3 head, float radius, float power) {
        float p = clamp(power);
        float r = Math.max(1f, Math.min(12f, radius));
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, head.add(0, -0.3, 0)).axis(UP).radius(r).length(0.9f + 0.3f * p)
                        .lifetime(20).ramp(VfxRamp.AIR).intensity(3.0f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, head.add(0, -1.0, 0)).axis(UP).radius(r * 0.85f).length(0.7f)
                        .lifetime(22).ramp(VfxRamp.AIR_STREAK).intensity(2.2f))
                .emitter(VfxSpec.Emitter.ring(head.add(0, -0.5, 0), UP, 0.8f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(18).speed(0.35f + 0.05f * r).scale(1.2f).lifetime(12))
                .build();
    }

    /**
     * Twisting wind (Yangchen's shout): the air round the head ripples outward in visible rings -
     * two horizontal shockwaves at head and chest height and a vertical one ahead of the face -
     * with streaks thrown out all round. One-shot.
     */
    public static VfxSpec twisting(Vec3 head, Vec3 look, float radius, float power) {
        float p = clamp(power);
        float r = Math.max(1f, Math.min(12f, radius));
        Vec3 d = safe(look);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, head).axis(UP).radius(r).length(0.9f + 0.3f * p)
                        .lifetime(20).ramp(VfxRamp.AIR).intensity(3.2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, head.add(0, -0.6, 0)).axis(UP).radius(r * 0.7f).length(0.7f)
                        .lifetime(22).ramp(VfxRamp.AIR_STREAK).intensity(2.4f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, head.add(0, -1.2, 0)).axis(UP).radius(r * 0.5f).length(0.6f)
                        .lifetime(22).ramp(VfxRamp.AIR).intensity(2.0f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, head.add(d.scale(0.5))).axis(d).radius(r * 0.5f).length(0.5f)
                        .lifetime(12).ramp(VfxRamp.AIR_STREAK).intensity(1.8f))
                .emitter(VfxSpec.Emitter.ring(head, UP, 0.5f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(24 + Math.round(12 * p)).speed(0.4f + 0.05f * r).scale(1.1f).lifetime(10));
        b.shake(head, 0.12f + 0.1f * p, r + 4f);
        return AirVfx.dustSwirl(b, head.add(0, -1.5, 0), r * 0.6f, 12).build();
    }

    // ------------------------------------------------------------------ Concussive Wake (4B Task 23)

    /**
     * The wake's body, ANCHORED to its current (the construct): a highly compressed curtain of air
     * shaped like the bender - {@code halfWidth} each side, {@code height} tall - facing its line of
     * travel, with streaks peeling off its edges. Sustained.
     */
    public static VfxSpec wakeBody(Vec3 heading, float halfWidth, float height, float power) {
        float p = clamp(power);
        Vec3 d = flat(heading);
        float hw = Math.max(0.3f, Math.min(4f, halfWidth));
        float h = Math.max(0.5f, Math.min(4f, height));
        // A compressed human-shaped blast. The anchor is the body's centre, but a WALL mesh stands on its
        // origin and rises `length` above it, so the curtains are lowered by half the height: foot to head.
        // The body box (2*hw wide, h tall) is packed with fast streaks and wisps at three heights, with a
        // dust skid at the foot; the trailing walls thin out behind.
        float foot = -h / 2f;
        float row = Math.max(0f, h / 2f - hw);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.WALL, d.scale(0.15).add(0, foot, 0)).axis(d).radius(hw).length(h)
                        .lifetime(6).ramp(VfxRamp.AIR).intensity(2.6f + 0.8f * p))
                .mesh(VfxSpec.Mesh.of(MeshKind.WALL, d.scale(-0.35).add(0, foot, 0)).axis(d).radius(hw * 0.95f).length(h * 0.97f)
                        .lifetime(6).ramp(VfxRamp.AIR_STREAK).intensity(1.6f + 0.5f * p))
                .mesh(VfxSpec.Mesh.of(MeshKind.WALL, d.scale(-0.8).add(0, foot, 0)).axis(d).radius(hw * 0.85f).length(h * 0.9f)
                        .lifetime(6).ramp(VfxRamp.AIR_STREAK).intensity(0.9f + 0.3f * p))
                .emitter(VfxSpec.Emitter.point(new Vec3(0, -row, 0)).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(hw).count(6).speed(0.04f).scale(1.6f).lifetime(8))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .radius(hw).count(6).speed(0.03f).scale(1.8f).lifetime(8))
                .emitter(VfxSpec.Emitter.point(new Vec3(0, row, 0)).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(hw).count(6).speed(0.04f).scale(1.6f).lifetime(8))
                .emitter(VfxSpec.Emitter.point(new Vec3(0, -h * 0.5, 0)).sprite(AirVfx.DUST).ramp(VfxRamp.AIR_DUST)
                        .radius(hw).count(5).speed(0.1f).scale(2.2f).lifetime(16));
        // Seen from the side the curtain is edge-on: the body's outline is drawn too, tall arcs bowed forward in the
        // plane of travel (foot to head, h high), so the wave reads as a body-sized silhouette from any angle.
        for (float[] arc : new float[][] {{0.45f, 1f, 2.6f}, {-0.1f, 0.95f, 2.0f}, {-0.65f, 0.9f, 1.4f}}) {
            List<Vec3> outline = new ArrayList<>(9);
            for (int i = 0; i < 9; i++) {
                float t = i / 8f * 2f - 1f; // foot -1 .. head +1
                outline.add(new Vec3(0, t * h * 0.5f * arc[1], 0).add(d.scale(arc[0] + 0.5f * (1f - t * t))));
            }
            b.ribbon(new VfxSpec.Ribbon(outline, 0.38f + 0.1f * p, 8, VfxRamp.AIR, arc[2] + 0.6f));
        }
        return b.build();
    }

    /**
     * Concussive Wake's walked laps: the wind the walker drags behind it, one-shot every third tick while the laps are
     * walked. It grows with each lap done ({@code laps} 0..3): a longer, wider ribbon trailing along {@code back}, a
     * larger ring of vortex arcs round the feet, more grit.
     */
    public static VfxSpec wakeLapTrail(Vec3 feet, Vec3 back, int laps) {
        int l = Math.max(0, Math.min(3, laps));
        Vec3 d = flat(back);
        float len = 1.6f + 1.2f * l;
        float width = 0.18f + 0.1f * l;
        List<Vec3> low = List.of(feet.add(0, 0.25, 0), feet.add(d.scale(len * 0.5)).add(0, 0.3, 0), feet.add(d.scale(len)).add(0, 0.45, 0));
        List<Vec3> high = List.of(feet.add(0, 0.9, 0), feet.add(d.scale(len * 0.5)).add(0, 0.95, 0), feet.add(d.scale(len)).add(0, 1.1, 0));
        VfxSpec.Builder b = VfxSpec.builder()
                // the wake itself: a cone of compressed wind dragged behind the walker, longer and wider with every lap,
                // and a ring on the floor that opens wider with every lap (meshes read at recorder distance; ribbons alone did not)
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, feet.add(0, 0.9, 0)).axis(d).length(len + 1.0f).radius(0.55f + 0.3f * l)
                        .lifetime(10).ramp(VfxRamp.AIR_STREAK).intensity(0.5f + 0.15f * l))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.05, 0)).axis(UP).radius(1.1f + 0.9f * l).length(0.3f)
                        .lifetime(14).ramp(VfxRamp.AIR).intensity(1.0f + 0.2f * l));
        AirLook.windRibbon(b, low, width, 12, 1.4f + 0.3f * l);
        AirLook.windRibbon(b, high, width * 0.8f, 12, 1.2f + 0.3f * l);
        AirVfx.swirlRing(b, feet.add(0, 0.3, 0), 0.7f + 0.45f * l, 2 + l, 12);
        b.emitter(VfxSpec.Emitter.cone(feet.add(0, 0.5, 0), d, 20f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .radius(0.2f).count(3 + 2 * l).speed(0.25f).scale(1.0f + 0.2f * l).lifetime(10));
        return AirVfx.dustSwirl(b, feet, 0.8f + 0.4f * l, 3 + 2 * l).build();
    }

    /**
     * The release: the full stop and the double-palm thrust down the tangent - a flat burst of air off
     * both palms and a dust ring round the planted feet. One-shot (held to the strike keyframe).
     */
    public static VfxSpec wakeRelease(Vec3 palms, Vec3 dir, Vec3 feet, float power) {
        float p = clamp(power);
        Vec3 d = flat(dir);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, palms).axis(d).radius(0.9f + 0.6f * p).length(0.3f)
                        .lifetime(8).ramp(VfxRamp.AIR).intensity(1.2f))
                .emitter(VfxSpec.Emitter.cone(palms, d, 25f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.3f).count(10 + Math.round(10 * p)).speed(0.8f + 0.6f * p).scale(1.1f).lifetime(9))
                .emitter(VfxSpec.Emitter.cone(palms, d, 35f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .radius(0.3f).count(8 + Math.round(6 * p)).speed(0.3f + 0.2f * p).scale(1.2f).lifetime(14));
        b.shake(palms, 0.1f + 0.2f * p, 10f);
        return AirVfx.dustSwirl(b, feet, 1.4f, 10 + Math.round(10 * p)).build();
    }

    // ------------------------------------------------------------------ vortex (Funnel returning wind, Tornado)

    /**
     * The tornado: a tall, narrow, plainly visible spinning column (height:width >= 3:1), ANCHORED (offsets from its
     * foot) and sustained. A dense neutral grey-white body (two spinning layers wound opposite ways), seven broad
     * billow ribbons wound up it, vortex arcs and streaks climbing it, and billow puffs boiling at the foot. The VISUAL
     * funnel flares {@link #FUNNEL_FLARE} times taller than {@code height} (the physics height the
     * construct pushes entities within), so the top towers over what it can reach. Used by the
     * travelling tornado and the static air vortex; the ride keeps the lighter {@link #rideVortex}
     * (the bender stands inside it) and returning wind its own {@link #cyclone}.
     */
    public static VfxSpec vortex(float radius, float height, float power) {
        float p = clamp(power);
        float r = Math.max(0.4f, Math.min(8f, radius));
        float h = Math.max(1f, Math.min(16f, height));
        float vh = Math.min(16f, h * FUNNEL_FLARE);
        float top = columnRadius(r, vh);   // a tall narrow column: height:width >= 3:1
        float footFrac = COLUMN_FOOT;
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, new Vec3(0, 0.05, 0)).axis(UP).length(vh).radius(top)
                        .arc(360f * footFrac).spin(1.3f).lifetime(8).ramp(VfxRamp.AIR_BILLOW).intensity(1.0f + 0.2f * p))
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, new Vec3(0, 0.05, 0)).axis(UP).length(vh * 0.94f).radius(top * 0.72f)
                        .arc(360f * footFrac).spin(1.8f).lifetime(8).ramp(VfxRamp.AIR_GREY).intensity(0.9f + 0.2f * p));
        float[] fs = {0.14f, 0.3f, 0.46f, 0.62f, 0.78f};
        for (int i = 0; i < fs.length; i++) {
            float f = fs[i];
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, vh * f + 0.05, 0)).axis(UP)
                    .radius(top * (footFrac + (1f - footFrac) * f) * 1.04f).length(0.3f + 0.35f * f)
                    .spin(2.6f + 0.2f * i).lifetime(8)
                    .ramp(i % 2 == 0 ? VfxRamp.AIR_BILLOW : VfxRamp.AIR_GREY).intensity(0.9f + 0.2f * p));
        }
        // Broad spiral ribbons wound up the column (the show's thick grey-white bands), neutral and dense enough to hide
        // what is behind them.
        spiralBands(b, Vec3.ZERO, vh, top * footFrac, top, VORTEX_BANDS, Math.min(0.6f, Math.max(0.4f, top * 0.5f)));
        // The base: soft billow puffs boiling up the foot and a low ring of them dragged round it (no pixel dust).
        AirVfx.billowBurst(b, new Vec3(0, 0.3, 0), UP, 18f, top * 0.8f, 3, 0.14f, 1.5f, 20);
        AirVfx.billowRing(b, new Vec3(0, 0.3, 0), UP, top * 1.3f, 3, 0.1f, 1.8f, 16);
        return b.build();
    }

    /** CONSTANTS: the tornado column. Foot radius as a fraction of the top (near a straight column), spiral ribbon count,
     *  and the widest the column may be relative to its height (width <= height / this). */
    static final float COLUMN_FOOT = 0.7f;
    static final int VORTEX_BANDS = 7;   // x2 with the shaded set = 14 ribbons (the spec holds 16)
    static final float COLUMN_MIN_RATIO = 3.2f;

    /** The column's top radius: the physics radius scaled down, never wider than height / {@link #COLUMN_MIN_RATIO} (width = 2 radii). */
    static float columnRadius(float radius, float visualHeight) {
        return Math.max(0.3f, Math.min(radius * 0.6f, visualHeight / (2f * COLUMN_MIN_RATIO)));
    }

    /**
     * Two sets of {@code n} broad ribbons winding up from {@code base} over {@code height}, radius {@code r0} to {@code r1},
     * 1.4 turns, ALL wound the same way: the lit set in AIR_BILLOW and, offset half a step round and a little inside, the
     * shaded set in AIR_GREY (the show's grey-white bands, darker on the shaded side). Static (offsets from the anchor);
     * the spinning shell meshes (all one handedness) give the motion.
     */
    static void spiralBands(VfxSpec.Builder b, Vec3 base, float height, float r0, float r1, int n, float width) {
        Vec3 to = base.add(0, height, 0);
        for (int i = 0; i < n; i++) {
            float ph = (float) (i * 2 * Math.PI / n);
            b.ribbon(new VfxSpec.Ribbon(AirLook.helix(base, to, r0, r1, 1.4f, ph, 20), width, 8, VfxRamp.AIR_BILLOW, BAND_BRIGHTNESS));
            b.ribbon(new VfxSpec.Ribbon(AirLook.helix(base, to, r0 * 0.9f, r1 * 0.9f, 1.4f, ph + (float) (Math.PI / n), 20),
                    width, 8, VfxRamp.AIR_GREY, BAND_BRIGHTNESS));
        }
    }

    /** CONSTANT: the spiral bands' ribbon brightness (below 1 so they read grey, not glowing white). */
    static final float BAND_BRIGHTNESS = 0.8f;

    /** Visual height of the tornado funnel as a multiple of the height it pushes entities within. */
    static final float FUNNEL_FLARE = 1.3f;

    /**
     * The ride's funnel, ANCHORED (offsets from the rider's feet): the rider is held {@code Tornado.RIDE_HEIGHT}
     * above the ground, so the solid column hangs BELOW them (a narrow foot on the ground, a spinning top just under
     * the rider's feet) and broad spiral bands climb on past the rider's head: tall and narrow (height:width >= 3:1),
     * with billow puffs boiling at the foot. Scaled from the {@link #vortex} look. Sustained.
     */
    public static VfxSpec rideVortex(float radius, float height, float power) {
        float p = clamp(power);
        float r = Math.max(0.4f, Math.min(8f, radius));
        float drop = (float) Tornado.RIDE_HEIGHT;   // ground is this far below the feet
        float vh = drop - 0.05f;                    // the solid column under the rider
        float total = drop + RIDE_BAND_ABOVE;       // the bands climb on past the rider's head
        float top = columnRadius(r, total);         // total height : width >= 3 : 1
        float footFrac = COLUMN_FOOT;
        Vec3 foot = new Vec3(0, -drop, 0);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, foot).axis(UP).length(vh).radius(top)
                        .arc(360f * footFrac).spin(1.6f).lifetime(8).ramp(VfxRamp.AIR_BILLOW).intensity(1.0f + 0.2f * p))
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, foot).axis(UP).length(vh * 0.94f).radius(top * 0.74f)
                        .arc(360f * footFrac).spin(2.2f).lifetime(8).ramp(VfxRamp.AIR_GREY).intensity(0.9f + 0.2f * p));
        float[] fs = {0.15f, 0.35f, 0.55f, 0.75f, 0.97f};
        for (int i = 0; i < fs.length; i++) {
            float f = fs[i];
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, foot.add(0, vh * f, 0)).axis(UP)
                    .radius(top * (footFrac + (1f - footFrac) * f) * 1.04f).length(0.25f + 0.2f * f)
                    .spin(3.0f + 0.2f * i).lifetime(8)
                    .ramp(i % 2 == 0 ? VfxRamp.AIR_BILLOW : VfxRamp.AIR_GREY).intensity(0.9f + 0.2f * p));
        }
        // Broad spiral bands from the ground up past the rider (the rider stays visible between them).
        spiralBands(b, foot, total, top * footFrac, top * 0.9f, RIDE_BANDS, 0.4f);
        // billow puffs boiling at the foot instead of pixel dust
        AirVfx.billowBurst(b, foot.add(0, 0.3, 0), UP, 18f, top * 0.8f, 3, 0.14f, 1.5f, 20);
        AirVfx.billowRing(b, foot.add(0, 0.3, 0), UP, top * 1.3f, 3, 0.1f, 1.8f, 16);
        return b.build();
    }

    /** CONSTANTS: how far above the rider's feet the ride's spiral bands climb (blocks), and their count. */
    static final float RIDE_BAND_ABOVE = 2.4f;
    static final int RIDE_BANDS = 5;

    /**
     * Returning wind round the bender, ANCHORED (offsets from the feet): NO cone body, so the caster
     * stays clearly visible inside it. Three faint spinning bands, orbiting swirl arcs, wind streaks
     * and a dust ring at the feet. Sustained.
     */
    public static VfxSpec cyclone(float radius, float height, float power) {
        float p = clamp(power);
        float r = Math.max(0.4f, Math.min(8f, radius));
        float h = Math.max(1f, Math.min(16f, height));
        VfxSpec.Builder b = VfxSpec.builder();
        // Five distinct bands of wind turning round the caster, narrow low and widening to the full radius at the top
        // (a funnel of wind a viewer can count), instead of a frame-filling shell.
        for (int i = 0; i < 5; i++) {
            float f = (i + 0.5f) / 5f;
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, h * f, 0)).axis(UP).radius(r * (0.55f + 0.45f * f))
                    .length(0.5f).spin(i % 2 == 0 ? 2.6f : -3.0f).lifetime(8)
                    .ramp(i % 2 == 0 ? VfxRamp.AIR : VfxRamp.AIR_STREAK).intensity(1.5f));
        }
        // Three helices of streaks wound up the funnel, so the rotation reads.
        for (int k = 0; k < 2; k++) {
            AirLook.twist(b, new Vec3(0, 0.1, 0), new Vec3(0, h, 0), r * 0.55f, r, 2.0f, k * 3.14f, 0.22f, 8, 1.5f);
        }
        b.mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, 0.12, 0)).axis(UP).radius(r).length(0.6f).spin(2.0f)
                .lifetime(8).ramp(VfxRamp.AIR).intensity(1.4f)); // the foot: the 3.5-block ring the arrows are caught inside
        b.emitter(VfxSpec.Emitter.ring(new Vec3(0, h * 0.5f, 0), UP, r).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .count(3).speed(0.15f).scale(1.1f).lifetime(10));
        return AirVfx.dustSwirl(b, new Vec3(0, 0.15, 0), r * 1.5f, 4).build();
    }

    /** A vortex being born: a burst of dust and arcs at its foot. One-shot. */
    public static VfxSpec vortexBirth(Vec3 foot, float radius, float power) {
        float p = clamp(power);
        float r = Math.max(0.4f, Math.min(8f, radius));
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, foot.add(0, 0.1, 0)).axis(UP).radius(r * 1.6f).length(0.4f)
                        .lifetime(10).ramp(VfxRamp.AIR).intensity(1.0f));
        AirVfx.swirlRing(b, foot.add(0, 0.6, 0), r, 10 + Math.round(8 * p), 14);
        return AirVfx.dustSwirl(b, foot.add(0, 0.1, 0), r * 1.4f, 16 + Math.round(10 * p)).build();
    }

    // ------------------------------------------------------------------ Directed Funnel (4B Task 17)

    /**
     * The funnel's spiral barrel, ANCHORED to the funnel construct (its centre) and re-aimed with
     * update(): a wide spinning mouth at the intake narrowing to the muzzle, spinning bands along
     * the barrel, and streaks racing intake to muzzle. Sustained.
     */
    public static VfxSpec funnelBarrel(Vec3 axis, float length) {
        Vec3 a = safe(axis);
        float l = Math.max(1f, Math.min(8f, length));
        Vec3 intake = a.scale(-l / 2), muzzle = a.scale(l / 2);
        // A horizontal funnel on its side, the show's coal cannon: narrow at the palms, wide toward the target. A FILLED,
        // tinted translucent cone (cyan, about half opaque) with a few broad darker spiral stripes and a bright rim, not a
        // cage of thin lines; the forearms sit inside its narrow end.
        float wide = 1.0f, narrow = 0.22f;
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, intake).axis(a).length(l).radius(wide)
                        .arc(360f * narrow / wide).spin(1.5f).lifetime(8).ramp(VfxRamp.AIR_CYAN).intensity(1.0f))
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, intake).axis(a).length(l * 0.95f).radius(wide * 0.78f)
                        .arc(360f * narrow / wide).spin(-2.2f).lifetime(8).ramp(VfxRamp.AIR_TEAL).intensity(0.9f));
        // 3 broad darker stripes wound along the barrel (teal-grey), plus the 5 thin bands now only 2 and lighter.
        for (int i = 0; i < 3; i++) {
            float ph = (float) (i * 2 * Math.PI / 3);
            b.ribbon(new VfxSpec.Ribbon(AirLook.helix(intake, muzzle, narrow * 1.05f, wide * 1.0f, 1.25f, ph, 20), 0.3f, 8,
                    VfxRamp.AIR_GREY, 0.9f));
        }
        float[] fs = {0.35f, 0.75f};
        for (int i = 0; i < fs.length; i++) {
            float f = fs[i];
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, intake.add(a.scale(l * f))).axis(a)
                    .radius((narrow + (wide - narrow) * f) * 1.05f).length(0.25f)
                    .spin(i % 2 == 0 ? 3.2f : -3.8f).lifetime(8).ramp(VfxRamp.AIR_STREAK).intensity(1.1f));
        }
        // the white rim line at the mouth
        b.mesh(VfxSpec.Mesh.of(MeshKind.RING, muzzle).axis(a).radius(wide * 1.03f).length(0.1f).spin(2.5f)
                .lifetime(8).ramp(VfxRamp.AIR_STREAK).intensity(1.3f));
        return b.emitter(VfxSpec.Emitter.line(intake, muzzle).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .radius(0.3f).count(3).speed(0.4f).scale(1.2f).lifetime(10))
                .emitter(VfxSpec.Emitter.ring(muzzle, a, wide).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(3).speed(0.1f).scale(1.0f).lifetime(10))
                .build();
    }

    /** A shot leaving the muzzle: a ring of air blown off the end of the barrel. One-shot. */
    public static VfxSpec funnelShot(Vec3 muzzle, Vec3 axis) {
        Vec3 a = safe(axis);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, muzzle).axis(a).radius(1.8f).length(0.3f)
                        .lifetime(9).ramp(VfxRamp.AIR_STREAK).intensity(1.6f))
                .emitter(VfxSpec.Emitter.cone(muzzle, a, 14f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                        .count(18).speed(1.2f).scale(1.3f).lifetime(10))
                .emitter(VfxSpec.Emitter.cone(muzzle, a, 25f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(8).speed(0.5f).scale(1.2f).lifetime(14))
                .build();
    }

    /**
     * The aim: the funnel's mouth swinging from {@code from} to {@code to} (axes), one-shot at the funnel's centre
     * {@code centre} - a bright band of wind swept along the path the muzzle took and one along the intake's, a ring
     * snapping out of the new muzzle and streaks thrown along the new axis.
     */
    public static VfxSpec funnelTurn(Vec3 centre, Vec3 from, Vec3 to, float length) {
        Vec3 a0 = safe(from), a1 = safe(to);
        float half = Math.max(1f, Math.min(8f, length)) / 2f;
        List<Vec3> muzzle = new java.util.ArrayList<>();
        List<Vec3> intake = new java.util.ArrayList<>();
        for (int i = 0; i <= 12; i++) {
            Vec3 a = safe(a0.scale(1 - i / 12.0).add(a1.scale(i / 12.0)));
            muzzle.add(centre.add(a.scale(half)));
            intake.add(centre.subtract(a.scale(half)));
        }
        VfxSpec.Builder b = VfxSpec.builder();
        AirLook.windRibbon(b, muzzle, 0.5f, 16, 1.8f);
        AirLook.windRibbon(b, intake, 0.3f, 14, 1.4f);
        AirLook.shockRing(b, centre.add(a1.scale(half)), a1, 1.8f, 12, 1f);
        return b.emitter(VfxSpec.Emitter.cone(centre.add(a1.scale(half)), a1, 14f).sprite(AirVfx.STREAK).ramp(VfxRamp.AIR_STREAK)
                .count(16).speed(1.0f).scale(1.2f).lifetime(10)).build();
    }

    /**
     * Breath of Wind's amplify, one-shot at the strike: the breath's note sent from {@code mouth} to a wind chime at
     * {@code chime} - a band of wind running the whole way, sound rings spaced along the line (bigger toward the
     * chime) and a ring and puff where it arrives.
     */
    public static VfxSpec chimeRings(Vec3 mouth, Vec3 chime) {
        Vec3 line = chime.subtract(mouth);
        double dist = line.length();
        Vec3 d = safe(line);
        VfxSpec.Builder b = VfxSpec.builder();
        AirLook.twist(b, mouth, chime, 0.12f, 0.35f, (float) Math.max(2.0, dist * 0.8), 0f, 0.2f, 16, 1.6f);
        for (int k = 1; k <= 5; k++) {
            Vec3 at = mouth.add(d.scale(dist * k / 6.0));
            AirLook.compressedRing(b, at, d, 0.3f + 0.12f * k, 0.1f, 8 + 4 * k);
        }
        AirLook.shockRing(b, chime, d, 1.4f, 14, 1f);
        AirLook.puff(b, chime, 0.7f, 12);
        return b.build();
    }

    /** Both hands shape the spiral in front of the body: wisps gathered into a turning ring. One-shot. */
    public static VfxSpec funnelShape(Vec3 centre, Vec3 axis) {
        Vec3 a = safe(axis);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, centre).axis(a).radius(0.9f).length(0.35f).spin(3f)
                        .lifetime(14).ramp(VfxRamp.AIR).intensity(1.4f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, centre.add(a.scale(0.6))).axis(a).radius(0.6f).length(0.3f).spin(-3.5f)
                        .lifetime(14).ramp(VfxRamp.AIR_STREAK).intensity(1.4f))
                .emitter(VfxSpec.Emitter.sphere(centre, 1.4f).sprite(AirVfx.WISP).ramp(VfxRamp.AIR)
                        .count(16).speed(-0.09f).scale(0.9f).lifetime(12))
                .build();
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0, v.z);
        return h.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : h.normalize();
    }

    private static Vec3 safe(Vec3 v) { return v.lengthSqr() < 1e-8 ? UP : v.normalize(); }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
