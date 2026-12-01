package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The look of Flame Knives, as {@link VfxSpec} data (VFX seam, ruling R-C): nothing here touches a
 * renderer or the client; the specs travel through {@code ctx.vfx()}. Pure apart from
 * {@link Vec3}, so {@code FlameKnivesVfxTest} can check the shapes without a game.
 *
 * <ul>
 *   <li>{@link #slash}: the knife-hand slash, a thin crescent blade of fire (nested ribbons swept along
 *       the arc) with sparks and embers shed along it.</li>
 *   <li>{@link #blowtorch}: a thin, hot, straight jet (ribbon plus a dense line of embers) with a
 *       lava-spark burst at each fixture it cut and a glowing tip.</li>
 *   <li>{@link #touch}: a small glow at the hand, and sparks at the block if it changed.</li>
 * </ul>
 * {@code ramp} is orange fire, or blue fire for an opted-in Master (the caller decides, from
 * {@code FirePassives.rampFor}).
 */
public final class FlameKnivesVfx {
    private static final ResourceLocation LAVA = new ResourceLocation("minecraft", "lava");

    private FlameKnivesVfx() {}

    /** The slash blade lives this many ticks (the release clip's cut is about 2 ticks). */
    static final int SLASH_LIFE_TICKS = 7;
    /** The blade is drawn this much larger than the hit arc (length and width): it must read at recorder distance. */
    static final double SLASH_VISUAL_SCALE = 1.8;

    /**
     * The slash along {@code arc} (caster side first, see {@link FlameKnivesMath#slashArc}): a thin
     * CRESCENT blade of fire swept along the arc, three nested ribbons (each ribbon tapers to a point at
     * both ends, so the stack is fat in the middle and fine at the tips): a wide, deep red-orange outer
     * layer, an orange body that stops short of the trailing end (so the blade fades along its trailing
     * edge), and a thin hot core only along the leading half. A few toolkit sparks and embers are shed
     * along it. Blue fire keeps its own ramp for every layer.
     */
    public static VfxSpec slash(List<Vec3> hitArc, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        if (hitArc.size() >= 2) {
            List<Vec3> arc = enlarge(hitArc, SLASH_VISUAL_SCALE);
            boolean blue = ramp == VfxRamp.BLUE_FIRE;
            int n = arc.size();
            b.ribbon(new VfxSpec.Ribbon(arc, 0.62f * (float) SLASH_VISUAL_SCALE, SLASH_LIFE_TICKS, blue ? ramp : VfxRamp.WHIP_OUTER, 1.0f));
            b.ribbon(new VfxSpec.Ribbon(arc.subList(n > 3 ? 1 : 0, n), 0.36f * (float) SLASH_VISUAL_SCALE, SLASH_LIFE_TICKS,
                    blue ? ramp : VfxRamp.WHIP_BODY, 0.9f));
            b.ribbon(new VfxSpec.Ribbon(arc.subList(Math.max(0, Math.min(n - 2, n / 2)), n), 0.1f, SLASH_LIFE_TICKS,
                    blue ? ramp : VfxRamp.WHIP_CORE, 0.7f));
            VfxRamp spark = blue ? ramp : VfxRamp.WHIP_BODY;
            b.emitter(VfxSpec.Emitter.line(arc.get(0), arc.get(arc.size() - 1)).radius(0.15f)
                    .sprite(VfxSprite.SPARK.id()).count(5).speed(0.25f).lifetime(8).ramp(spark));
            // Embers shed at the middle and the leading end of the stroke.
            int[] picks = {arc.size() / 2, arc.size() - 1};
            for (int i : picks) {
                b.emitter(VfxSpec.Emitter.point(arc.get(i))
                        .sprite(VfxSprite.EMBER.id())
                        .radius(0.1f)
                        .count(3)
                        .speed(0.03f)
                        .scale(0.8f)
                        .lifetime(10)
                        .ramp(spark));
            }
            b.heat(arc.get(arc.size() / 2), 0.25f);
        }
        return b.build();
    }

    /**
     * The blowtorch jet from {@code from} (at the hand) to {@code to} (where the beam ended), with a
     * spark burst at each of {@code cuts} (the centres of the fixtures it melted). At most
     * {@link FlameKnivesMath#BEAM_MAX_CUTS} cuts are drawn.
     */
    public static VfxSpec blowtorch(Vec3 from, Vec3 to, List<Vec3> cuts, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        double length = from.distanceTo(to);
        if (length > 1e-6) {
            // VFX engine: a narrow, roaring jet cone from the fingers to the cut, and a flash at the tip.
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, from).axis(to.subtract(from)).length((float) Math.min(64.0, length))
                    .radius(0.22f).lifetime(8).ramp(ramp).intensity(1.4f));
            b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, to).radius(0.55f).lifetime(3).ramp(ramp));
            // The jet itself: a thin, bright, straight ribbon...
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.0, 4), 0.14f, 8, ramp, 2.2f));
            // ...and a dense line of embers along it (about 4 per block, capped by the spec).
            b.emitter(VfxSpec.Emitter.line(from, to)
                    .sprite(VfxSprite.EMBER.id())
                    .radius(0.04f)
                    .count(Math.min(VfxSpec.MAX_BASE_COUNT, 6 + (int) Math.round(length * 4)))
                    .speed(0.01f)
                    .scale(0.5f)
                    .lifetime(8)
                    .ramp(ramp));
        }
        // A hot tip where the jet ends.
        b.emitter(VfxSpec.Emitter.sphere(to, 0.12f).sprite(VfxSprite.EMBER.id())
                .count(10).speed(0.04f).scale(0.9f).lifetime(10).ramp(ramp));
        b.heat(to, 0.7f);
        b.heat(from, 0.3f);
        int drawn = 0;
        for (Vec3 cut : cuts) {
            if (drawn++ >= FlameKnivesMath.BEAM_MAX_CUTS) break;
            // Molten sparks spitting out of the cut metal (a vanilla SimpleParticleType).
            b.emitter(VfxSpec.Emitter.sphere(cut, 0.25f)
                    .sprite(LAVA).count(4).speed(0.05f).lifetime(20).ramp(ramp));
            b.emitter(VfxSpec.Emitter.sphere(cut, 0.2f).sprite(VfxSprite.SPARK.id()).count(6).speed(0.3f)
                    .lifetime(10).ramp(ramp));
        }
        return b.build();
    }

    /** The heat-touch glow at {@code hand}, plus sparks at {@code block} when {@code changed}. */
    public static VfxSpec touch(Vec3 hand, Vec3 block, boolean changed, VfxRamp ramp) {
        return touch(hand, block, changed, null, ramp);
    }

    /**
     * As {@link #touch(Vec3, Vec3, boolean, VfxRamp)}, plus a visible glowing heat on the touched
     * spot {@code touched} (the ray's hit point; null when nothing was in reach): a hot orb, a ring
     * spreading over the surface and embers lifting off it - drawn whether or not the block changed.
     */
    public static VfxSpec touch(Vec3 hand, Vec3 block, boolean changed, Vec3 touched, VfxRamp ramp) {
        return touch(hand, block, changed, touched, null, ramp);
    }

    /** Heat decal life: the spot cools from yellow-white to dull red over this many ticks. */
    static final int HEAT_SPOT_TICKS = 40;

    /**
     * As above, with {@code normal} the face that was touched: the heat shows ON that face as a
     * glowing decal (about 0.7 block, cooling yellow to dull red) with embers lifting off it. No
     * ring or orb stands in the air, so the caster is never washed over.
     */
    public static VfxSpec touch(Vec3 hand, Vec3 block, boolean changed, Vec3 touched, Vec3 normal, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        if (touched != null) {
            Vec3 n = normal != null && normal.lengthSqr() > 1e-9 ? normal : new Vec3(0, 1, 0);
            b.decal(touched, n, 0.38f, com.avatarbending.primitive.DecalKind.HEAT, HEAT_SPOT_TICKS);
            Vec3 off = touched.add(n.scale(0.08));
            b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, off).radius(0.35f).lifetime(4).ramp(ramp).intensity(1.0f));
            b.emitter(VfxSpec.Emitter.sphere(off, 0.2f).sprite(VfxSprite.EMBER.id()).count(8).speed(0.03f).scale(0.8f).lifetime(18).ramp(ramp));
            b.emitter(VfxSpec.Emitter.sphere(off, 0.15f).sprite(VfxSprite.SPARK.id()).count(5).speed(0.12f).lifetime(8).ramp(ramp));
            b.heat(touched, 0.7f);
        } else {
            // Nothing in reach: the glowing hand itself stays visibly hot.
            b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, hand).radius(0.4f).lifetime(14).ramp(ramp).intensity(2.2f));
        }
        FireLook.windup(b, hand, ramp, 1f);
        b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, hand).radius(0.22f).lifetime(3).ramp(ramp));
        b.emitter(VfxSpec.Emitter.point(hand).sprite(VfxSprite.EMBER.id())
                .radius(0.06f).count(4).speed(0.01f).scale(0.7f).lifetime(10).ramp(ramp));
        b.heat(hand, 0.3f);
        if (changed) {
            b.emitter(VfxSpec.Emitter.sphere(block, 0.4f)
                    .sprite(LAVA).count(10).speed(0.03f).lifetime(20).ramp(ramp));
            b.emitter(VfxSpec.Emitter.sphere(block, 0.35f).sprite(VfxSprite.EMBER.id())
                    .count(10).speed(0.03f).scale(0.9f).lifetime(14).ramp(ramp));
            b.heat(block, 0.6f);
            b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, block).radius(0.4f).lifetime(4).ramp(ramp));
            FireLook.smokeWisps(b, block, 0.4f, 3);
        }
        return b.build();
    }

    /** The arc scaled about its middle point (the blade drawn bigger than the swing it stands for). */
    static List<Vec3> enlarge(List<Vec3> arc, double k) {
        Vec3 mid = arc.get(arc.size() / 2);
        List<Vec3> out = new ArrayList<>(arc.size());
        for (Vec3 p : arc) out.add(mid.add(p.subtract(mid).scale(k)));
        return out;
    }

    /** Converts the pure slash points to {@link Vec3}s. */
    public static List<Vec3> toVec3(double[][] points) {
        List<Vec3> out = new ArrayList<>(points.length);
        for (double[] p : points) out.add(new Vec3(p[0], p[1], p[2]));
        return out;
    }
}
