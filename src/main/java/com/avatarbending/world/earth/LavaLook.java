package com.avatarbending.world.earth;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Lavabending's shared beats on the VFX toolkit (mirror of {@code FireLook}), so the disc, the column,
 * the moat and cool-to-stone read as one substance: molten rock that is a light source and a fluid,
 * not a block. Orange-red with a yellow-white heart ({@link VfxRamp#LAVA}), a dark crust that creeps
 * over it ({@link VfxRamp#LAVA_CRUST}) and ends as grey stone. Pure data (VfxSpec parts); nothing here
 * touches a renderer.
 *
 * <p>Beats: {@link #gather} (rock chips rise to the palm and melt into a disc), {@link #release}
 * (flash and sparks along the flick), {@link #splatter} (impact: sparks, embers, sizzle, scorch),
 * {@link #burnHole} (a glowing hole where a block melted), {@link #groundGlow} (the aimed ground
 * heating), {@link #crustFlash} and {@link #steam} (cooling).
 */
public final class LavaLook {
    public static final Vec3 UP = new Vec3(0, 1, 0);
    /** How long a scorch mark stays, ticks (25 s). */
    public static final int SCORCH_TICKS = 500;
    /** Rock chips that rise from the ground to the palm. */
    public static final int CHIPS = 3;

    private LavaLook() {}

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
        return a.add(b.subtract(a).scale(t));
    }

    /** Where chip {@code i} lies on the ground round {@code feet} before it rises. */
    public static Vec3 chipStart(Vec3 feet, int i) {
        double ang = 0.6 + i * 2.0 * Math.PI / CHIPS;
        return feet.add(Math.cos(ang) * 0.75, 0.12, Math.sin(ang) * 0.75);
    }

    /** Where chip {@code i} is {@code f} (0..1) of the way up to the palm: an eased, arcing climb. */
    public static Vec3 chipAt(Vec3 feet, Vec3 palm, int i, float f) {
        float e = f * f * (3 - 2 * f);
        return lerp(chipStart(feet, i), palm, e).add(0, Math.sin(Math.PI * f) * 0.3, 0);
    }

    /** Ticks the rock chips take to rise from the ground to the palm (the rest of the windup is the molten disc). */
    public static final int CHIP_TICKS = 10;
    /** Radius of a rising rock chip (a small stone-coloured ORB). */
    public static final float CHIP_RADIUS = 0.16f;
    /** Radius of the molten disc on the palm at its first tick and at the flick. */
    public static final float PALM_DISC_MIN = 0.36f, PALM_DISC_MAX = 0.52f;

    /** Which ramp a chip wears {@code f} (0..1) of the way up: stone, then glowing crust, then molten. */
    public static VfxRamp chipRamp(float f) {
        return f < 0.45f ? VfxRamp.EARTH_STONE : f < 0.8f ? VfxRamp.LAVA_CRUST : VfxRamp.LAVA;
    }

    /** Where the circling hand's embers are on {@code tick}: an orbit round the palm. */
    public static Vec3 swirlAt(Vec3 palm, int tick, double phase) {
        double ang = tick * 0.9 + phase;
        return palm.add(Math.cos(ang) * 0.6, 0.1 + 0.06 * Math.sin(tick * 0.7 + phase), Math.sin(ang) * 0.6);
    }

    /**
     * One tick of the disc windup ({@code tick} of {@code total}, the whole of the cast up to the flick):
     * over the first {@link #CHIP_TICKS} three stone-coloured ORBs of radius {@link #CHIP_RADIUS} climb
     * from the ground at the feet to the palm, turning from stone to glowing crust to molten as they
     * arrive, with grit kicked up. From there a molten disc ON the palm (a spinning CRESCENT ring of
     * radius at least {@link #PALM_DISC_MIN}, over an ORB) spins faster and brightens up to the flick,
     * while EMBERs and SPARKs swirl round it from the circling other hand. Big enough to read at 8 blocks.
     */
    public static VfxSpec.Builder gather(VfxSpec.Builder b, Vec3 feet, Vec3 palm, int tick, int total) {
        int last = Math.max(1, total - 1);
        if (tick < CHIP_TICKS) {
            float f = clamp((tick + 1) / (float) CHIP_TICKS);
            for (int i = 0; i < CHIPS; i++) {
                Vec3 at = chipAt(feet, palm, i, f);
                b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, at).radius(CHIP_RADIUS).lifetime(3).ramp(chipRamp(f))
                        .intensity(f < 0.45f ? 0.9f : 1.2f));
                b.emitter(VfxSpec.Emitter.point(at).radius(0.08f).sprite(VfxSprite.DEBRIS.id()).count(2).speed(0.01f)
                        .scale(1.5f).lifetime(8).ramp(VfxRamp.EARTH_STONE).emissive(0f));
                if (f >= 0.45f) {
                    b.emitter(VfxSpec.Emitter.point(at).radius(0.06f).sprite(VfxSprite.EMBER.id()).count(2).speed(0.01f)
                            .scale(1.1f).lifetime(10).ramp(VfxRamp.LAVA));
                }
            }
        }
        if (tick == 0) {
            b.emitter(VfxSpec.Emitter.sphere(feet.add(0, 0.1, 0), 0.8f).sprite(VfxSprite.DUST.id()).count(8).speed(0.04f)
                    .scale(1.1f).lifetime(16).ramp(VfxRamp.EARTH_STONE).emissive(0f));
            b.emitter(VfxSpec.Emitter.ring(feet.add(0, 0.12, 0), UP, 0.75f).sprite(VfxSprite.DEBRIS.id()).count(6).speed(0.08f)
                    .scale(1.4f).lifetime(14).ramp(VfxRamp.EARTH_STONE).emissive(0f));
        }
        int meltFrom = CHIP_TICKS - 2;
        if (tick >= meltFrom) {
            float g = clamp((tick - meltFrom) / (float) Math.max(1, last - meltFrom));
            Vec3 disc = palm.add(0, 0.04, 0);
            b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, disc).radius(0.2f + 0.2f * g).lifetime(3).ramp(VfxRamp.LAVA)
                    .intensity(0.9f + 0.8f * g));
            b.mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, disc).axis(UP).side(new Vec3(1, 0, 0))
                    .radius(PALM_DISC_MIN + (PALM_DISC_MAX - PALM_DISC_MIN) * g).length(0.2f + 0.1f * g).arc(340f)
                    .spin(1.5f + 4.5f * g).lifetime(3).ramp(VfxRamp.LAVA).intensity(1.0f + 0.9f * g));
            if (tick >= last) {
                b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, disc).radius(0.9f).lifetime(4).ramp(VfxRamp.LAVA));
            }
        }
        if (tick >= 3) {
            for (int k = 0; k < 2; k++) {
                Vec3 hand = swirlAt(palm, tick, k * Math.PI);
                b.emitter(VfxSpec.Emitter.point(hand).radius(0.05f).sprite(VfxSprite.EMBER.id()).count(3).speed(0.012f)
                        .scale(1.2f).lifetime(12).ramp(VfxRamp.LAVA));
                b.emitter(VfxSpec.Emitter.point(hand).radius(0.04f).sprite(VfxSprite.SPARK.id()).count(1).speed(0.05f)
                        .scale(1f).lifetime(8).ramp(VfxRamp.LAVA));
            }
        }
        b.emitter(VfxSpec.Emitter.sphere(palm, 0.4f).sprite(VfxSprite.EMBER.id()).count(2).speed(-0.02f)
                .scale(1.0f).lifetime(10).ramp(VfxRamp.LAVA));
        return b.heat(palm, 0.15f + 0.4f * clamp(tick / (float) last));
    }

    /** The sidearm flick: a flash at the palm and sparks along the swing and forward. */
    public static VfxSpec.Builder release(VfxSpec.Builder b, Vec3 palm, Vec3 dir, Vec3 side) {
        Vec3 d = dir.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 s = side.lengthSqr() < 1e-9 ? new Vec3(1, 0, 0) : side.normalize();
        return b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, palm).radius(1.0f).lifetime(4).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.cone(palm, d, 35f).sprite(VfxSprite.SPARK.id()).count(12).speed(0.4f)
                        .scale(1f).lifetime(10).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.line(palm.subtract(s.scale(0.8)), palm.add(s.scale(0.8)))
                        .radius(0.1f).sprite(VfxSprite.SPARK.id()).count(8).speed(0.18f).scale(1f).lifetime(8)
                        .ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.cone(palm, d, 40f).sprite(VfxSprite.EMBER.id()).count(6).speed(0.12f)
                        .scale(1f).lifetime(16).ramp(VfxRamp.LAVA))
                .heat(palm, 0.5f);
    }

    /**
     * A splash of molten rock at {@code point}: flash, a swelling blob, sparks and embers thrown out,
     * sizzling smoke wisps rising after and, on a block face ({@code normal} not null), a scorch mark with
     * a heated spot and a shockwave lying in the face's plane.
     */
    public static VfxSpec.Builder splatter(VfxSpec.Builder b, Vec3 point, @Nullable Vec3 normal, float power) {
        float p = clamp(power);
        Vec3 n = normal == null || normal.lengthSqr() < 1e-9 ? UP : normal.normalize();
        b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, point).radius(0.9f + 0.7f * p).lifetime(5).ramp(VfxRamp.LAVA))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, point).radius(0.4f + 0.3f * p).lifetime(8).ramp(VfxRamp.LAVA)
                        .intensity(1.1f))
                .emitter(VfxSpec.Emitter.sphere(point, 0.15f).sprite(VfxSprite.SPARK.id()).count(14 + Math.round(8 * p))
                        .speed(0.34f).scale(1f).lifetime(12).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.cone(point, n, 45f).sprite(VfxSprite.SPARK.id()).count(8).speed(0.28f)
                        .scale(1.1f).lifetime(14).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.sphere(point, 0.3f).sprite(VfxSprite.EMBER.id()).count(10).speed(0.09f)
                        .scale(1f).lifetime(28).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.sphere(point, 0.25f).sprite(VfxSprite.SMOKE.id()).count(3).speed(0.03f)
                        .scale(0.9f).lifetime(34).ramp(VfxRamp.SMOKE).emissive(0f))
                .heat(point, 0.5f + 0.4f * p);
        if (normal != null) {
            b.decal(point.add(n.scale(0.012)), n, 0.5f + 0.25f * p, DecalKind.SCORCH, SCORCH_TICKS)
                    .decal(point.add(n.scale(0.02)), n, 0.55f, DecalKind.HEAT, 50)
                    .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, point.add(n.scale(0.05))).axis(n).radius(1.2f + 0.5f * p)
                            .length(0.4f).lifetime(7).ramp(VfxRamp.LAVA));
        }
        return b;
    }

    /** A block melting away, seen from nowhere in particular (no faces known): the glow, embers and smoke. */
    public static VfxSpec.Builder burnHole(VfxSpec.Builder b, Vec3 centre) {
        return burnHole(b, centre, new Vec3(0, 0, 1), List.of());
    }

    /**
     * A block the disc melted through, leaving a hole that glows at its edges: a flash and swelling blob,
     * a ring of embers clinging to the hole's rim, and on every face of the hole that still has a solid
     * block behind it ({@code solidFaces}, the direction from the hole into that block) a heat decal
     * (a short-lived glow), a lasting scorch, embers and, for the floor of the hole, a glowing POOL patch.
     * Sparks and sizzling smoke rise out of it.
     */
    public static VfxSpec.Builder burnHole(VfxSpec.Builder b, Vec3 centre, Vec3 travel, List<Direction> solidFaces) {
        Vec3 t = travel.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : travel.normalize();
        b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, centre).radius(1.3f).lifetime(6).ramp(VfxRamp.LAVA).intensity(1.2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, centre).radius(0.55f).lifetime(8).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.ring(centre, t, 0.5f).sprite(VfxSprite.EMBER.id()).count(10).speed(0.012f)
                        .scale(1.1f).lifetime(34).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.sphere(centre, 0.4f).sprite(VfxSprite.EMBER.id()).count(10).speed(0.08f)
                        .scale(1f).lifetime(24).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.sphere(centre, 0.3f).sprite(VfxSprite.SPARK.id()).count(8).speed(0.25f)
                        .scale(1f).lifetime(11).ramp(VfxRamp.LAVA))
                .emitter(VfxSpec.Emitter.sphere(centre, 0.4f).sprite(VfxSprite.SMOKE.id()).count(6).speed(0.03f)
                        .scale(1.1f).lifetime(50).ramp(VfxRamp.SMOKE).emissive(0f))
                .heat(centre, 0.7f);
        for (Direction d : solidFaces) {
            Vec3 out = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ()); // from the hole into the solid block
            Vec3 face = centre.add(out.scale(0.5));
            Vec3 in = out.scale(-1);
            b.decal(face.add(in.scale(0.012)), in, 0.55f, DecalKind.HEAT, 80)
                    .decal(face.add(in.scale(0.02)), in, 0.52f, DecalKind.SCORCH, SCORCH_TICKS)
                    .emitter(VfxSpec.Emitter.cone(face.add(in.scale(0.05)), in, 55f).radius(0.3f)
                            .sprite(VfxSprite.EMBER.id()).count(3).speed(0.025f).scale(1f).lifetime(28).ramp(VfxRamp.LAVA));
            if (d == Direction.DOWN) {
                b.mesh(VfxSpec.Mesh.of(MeshKind.POOL, face.add(0, 0.03, 0)).radius(0.5f).lifetime(50).ramp(VfxRamp.LAVA)
                        .intensity(1.4f));
            }
        }
        return b;
    }

    /**
     * The aimed ground glowing while the column's hold builds: a flat molten patch under the aim that
     * brightens with {@code held}, embers rising off it, heat haze and, now and then, a crack.
     */
    public static VfxSpec.Builder groundGlow(VfxSpec.Builder b, Vec3 groundTop, int held) {
        float k = clamp(held / 30f);
        b.mesh(VfxSpec.Mesh.of(MeshKind.POOL, groundTop.add(0, 0.02, 0)).radius(0.7f + 0.45f * k).lifetime(6)
                        .ramp(VfxRamp.LAVA).intensity(0.5f + 0.7f * k))
                .emitter(VfxSpec.Emitter.cone(groundTop.add(0, 0.1, 0), UP, 22f).radius(0.5f)
                        .sprite(VfxSprite.EMBER.id()).count(3 + Math.round(2 * k)).speed(0.05f).scale(0.9f)
                        .lifetime(18).ramp(VfxRamp.LAVA))
                .heat(groundTop.add(0, 0.3, 0), 0.25f + 0.35f * k);
        if (held % 8 == 0) {
            b.decal(groundTop.add(0, 0.01, 0), UP, 0.9f, DecalKind.CRACK, 80)
                    .decal(groundTop.add(0, 0.02, 0), UP, 0.8f, DecalKind.HEAT, 40);
        }
        return b;
    }

    /** Steam: soft white wisps rising off something that just cooled. */
    public static VfxSpec.Builder steam(VfxSpec.Builder b, Vec3 at, float radius, int count) {
        return b.emitter(VfxSpec.Emitter.sphere(at, radius).sprite(VfxSprite.MIST.id()).count(count).speed(0.045f)
                .scale(1.3f).lifetime(36).ramp(VfxRamp.VAPOR).emissive(0f));
    }

    /** The crust flash on something that cooled: a dull red flash fading to grey, grit and steam. */
    public static VfxSpec.Builder crustFlash(VfxSpec.Builder b, Vec3 at, float radius) {
        b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(radius).lifetime(5).ramp(VfxRamp.LAVA_CRUST).intensity(1.2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, at).radius(radius * 0.45f).lifetime(8).ramp(VfxRamp.LAVA_CRUST))
                .emitter(VfxSpec.Emitter.sphere(at, radius * 0.3f).sprite(VfxSprite.DEBRIS.id()).count(4).speed(0.1f)
                        .scale(0.8f).lifetime(14).ramp(VfxRamp.EARTH_STONE).emissive(0f));
        return steam(b, at, radius * 0.5f, 4);
    }

    // ---------------------------------------------------------------- setting to stone

    /** Ticks one cell takes to go from bright orange through dark red and charcoal to stone grey. */
    public static final int COOL_TICKS = 10;
    /** Ticks the change takes to ripple from the inner edge of the ring to the outer one. */
    public static final int COOL_RIPPLE_TICKS = 8;
    /** The whole setting, first cell to last. */
    public static final int COOL_TOTAL_TICKS = COOL_TICKS + COOL_RIPPLE_TICKS;
    /** The crust is drawn this far above the stone's top face, so it covers the stone while it sets. */
    public static final double COOL_LIFT = 0.04;

    /** The tick a cell {@code dist} blocks from the caster starts to set: the ripple runs from the caster outward. */
    public static int coolStart(double dist, double inner, double outer) {
        double f = outer <= inner ? 0 : (dist - inner) / (outer - inner);
        return (int) Math.round(clamp((float) f) * (COOL_RIPPLE_TICKS - 1));
    }

    /** How far through its phase change a cell is {@code since} ticks after it started (0 molten, 1 stone grey). */
    public static float coolProgress(int since) {
        return clamp(since / (float) (COOL_TICKS - 1));
    }

    /**
     * One tick of one cell setting ({@code since} ticks after its start): a POOL a little above the stone's
     * top whose {@code length} is the phase change (the painter takes it from bright orange through dark red
     * and charcoal crust to grey), a steam burst a third of the way through and a last wisp as it greys.
     */
    public static VfxSpec.Builder coolCell(VfxSpec.Builder b, Vec3 stoneTop, int since) {
        float p = coolProgress(since);
        Vec3 at = stoneTop.add(0, COOL_LIFT, 0);
        b.mesh(VfxSpec.Mesh.of(MeshKind.POOL, at).radius(0.53f).length(p).lifetime(3).ramp(VfxRamp.LAVA)
                .intensity(1.5f - 0.5f * p));
        if (since == 3) {
            b.emitter(VfxSpec.Emitter.sphere(at.add(0, 0.2, 0), 0.4f).sprite(VfxSprite.MIST.id()).count(8).speed(0.05f)
                    .scale(1.4f).lifetime(36).ramp(VfxRamp.VAPOR).emissive(0f))
                    .emitter(VfxSpec.Emitter.sphere(at.add(0, 0.1, 0), 0.3f).sprite(VfxSprite.DEBRIS.id()).count(2).speed(0.08f)
                            .scale(1f).lifetime(12).ramp(VfxRamp.EARTH_STONE).emissive(0f));
        } else if (since == COOL_TICKS - 1) {
            b.emitter(VfxSpec.Emitter.sphere(at.add(0, 0.2, 0), 0.4f).sprite(VfxSprite.MIST.id()).count(4).speed(0.04f)
                    .scale(1.3f).lifetime(30).ramp(VfxRamp.VAPOR).emissive(0f));
        }
        return b;
    }
}
