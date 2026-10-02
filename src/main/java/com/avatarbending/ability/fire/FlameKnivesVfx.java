package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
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
 *   <li>{@link #slash}: the knife-hand arc, a short bright ribbon with embers shed along it.</li>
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

    /** The slash along {@code arc} (caster side first, see {@link FlameKnivesMath#slashArc}). */
    public static VfxSpec slash(List<Vec3> arc, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        if (arc.size() >= 2) {
            b.ribbon(new VfxSpec.Ribbon(arc, 0.32f, 7, ramp, 1.6f));
            // Embers shed at the start, middle and end of the stroke.
            int[] picks = {0, arc.size() / 2, arc.size() - 1};
            for (int i : picks) {
                b.emitter(VfxSpec.Emitter.point(arc.get(i))
                        .radius(0.1f)
                        .count(5)
                        .speed(0.03f)
                        .scale(0.8f)
                        .lifetime(10)
                        .ramp(ramp));
            }
            b.heat(arc.get(arc.size() / 2), 0.4f);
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
            // The jet itself: a thin, bright, straight ribbon...
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.0, 4), 0.14f, 8, ramp, 2.2f));
            // ...and a dense line of embers along it (about 4 per block, capped by the spec).
            b.emitter(VfxSpec.Emitter.line(from, to)
                    .radius(0.04f)
                    .count(Math.min(VfxSpec.MAX_BASE_COUNT, 6 + (int) Math.round(length * 4)))
                    .speed(0.01f)
                    .scale(0.5f)
                    .lifetime(8)
                    .ramp(ramp));
        }
        // A hot tip where the jet ends.
        b.emitter(VfxSpec.Emitter.sphere(to, 0.12f)
                .count(10).speed(0.04f).scale(0.9f).lifetime(10).ramp(ramp));
        b.heat(to, 0.7f);
        b.heat(from, 0.3f);
        int drawn = 0;
        for (Vec3 cut : cuts) {
            if (drawn++ >= FlameKnivesMath.BEAM_MAX_CUTS) break;
            // Molten sparks spitting out of the cut metal (a vanilla SimpleParticleType).
            b.emitter(VfxSpec.Emitter.sphere(cut, 0.25f)
                    .sprite(LAVA).count(8).speed(0.05f).lifetime(20).ramp(ramp));
        }
        return b.build();
    }

    /** The heat-touch glow at {@code hand}, plus sparks at {@code block} when {@code changed}. */
    public static VfxSpec touch(Vec3 hand, Vec3 block, boolean changed, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.point(hand)
                .radius(0.06f).count(4).speed(0.01f).scale(0.7f).lifetime(10).ramp(ramp));
        b.heat(hand, 0.3f);
        if (changed) {
            b.emitter(VfxSpec.Emitter.sphere(block, 0.4f)
                    .sprite(LAVA).count(10).speed(0.03f).lifetime(20).ramp(ramp));
            b.emitter(VfxSpec.Emitter.sphere(block, 0.35f)
                    .count(10).speed(0.03f).scale(0.9f).lifetime(14).ramp(ramp));
            b.heat(block, 0.6f);
        }
        return b.build();
    }

    /** Converts the pure slash points to {@link Vec3}s. */
    public static List<Vec3> toVec3(double[][] points) {
        List<Vec3> out = new ArrayList<>(points.length);
        for (double[] p : points) out.add(new Vec3(p[0], p[1], p[2]));
        return out;
    }
}
