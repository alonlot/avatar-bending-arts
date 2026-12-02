package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.HeldMassOrbit;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Every look of #1 Stream the Water in one place (re-skinnable by the VFX engine lane), on
 * {@link WaterLook}'s spray, mist, glints and textured ribbons:
 * <ul>
 *   <li>{@link #draw}: a dense continuous ribbon of droplets arcing from the source block up into
 *       the lead hand, with a lift splash where the water leaves the source;</li>
 *   <li>{@link #heldMass}: droplets beading, flung and dripping off the held mass; the body itself
 *       (a wobbling glossy globe, or a faceted ice chunk) is drawn by
 *       {@code client/water/WaterConstructRenderer};</li>
 *   <li>{@link #freeze}: the crystallising crackle when R sets the mass;</li>
 *   <li>{@link #giveBack}: the stream pouring back down into the block it came from.</li>
 * </ul>
 */
public final class StreamTheWaterVfx {
    private static final int STREAM_POINTS = 10;

    private StreamTheWaterVfx() {}

    public static VfxSpec draw(Vec3 source, Vec3 hand, float size) {
        float s = clampSize(size);
        Vec3 chord = hand.subtract(source);
        double lift = 0.5 + 0.15 * chord.length();
        List<Vec3> arc = VfxSpec.Ribbon.arc(source, hand, lift, STREAM_POINTS);
        Vec3 surface = source.add(0, 0.5, 0);
        VfxSpec.Builder b = VfxSpec.builder()
                // The stream itself: textured water with a foam edge and a bright core.
                .ribbon(WaterLook.ribbon(arc, 0.34f + 0.1f * s, 22, WaterPhase.LIQUID, 1.15f))
                // A second, thinner strand twisting around the first: the stream reads as a rope.
                .ribbon(WaterLook.ribbon(VfxSpec.Ribbon.arc(source, hand, lift * 0.7, STREAM_POINTS),
                        0.18f + 0.05f * s, 18, WaterPhase.LIQUID, 0.95f))
                // Where the water leaves the source: a ring on the surface, a crown of spray, mist.
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, surface.add(0, 0.04, 0)).axis(new Vec3(0, 1, 0))
                        .radius(0.9f).length(0.45f).lifetime(10).ramp(VfxRamp.WATER))
                .emitter(WaterLook.spray(VfxSpec.Emitter.ring(surface, new Vec3(0, 1, 0), 0.4f))
                        .count(n(14 + 6 * s)).speed(0.13f).lifetime(18))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(surface, new Vec3(0, 1, 0), 35f))
                        .count(n(14 + 6 * s)).speed(0.26f).lifetime(22))
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(surface.add(0, 0.2, 0), 0.4f), WaterLook.MIST_SCALE)
                        .count(5).speed(0.03f).lifetime(24))
                // And at the hand: the water gathers into the palm.
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(hand, 0.5f + 0.1f * s))
                        .count(n(10 + 4 * s)).speed(-0.05f).lifetime(10));
        // Droplets sampled densely along the arc, segment by segment (a straight LINE would cut the curve).
        for (int i = 0; i + 1 < arc.size(); i++) {
            b.emitter(WaterLook.spray(VfxSpec.Emitter.line(arc.get(i), arc.get(i + 1)).radius(0.12f * s),
                    VfxRamp.WATER, 1.9f).count(n(3 + s)).speed(0.015f).lifetime(14));
        }
        return b.build();
    }

    /**
     * The sustained look of the held mass, re-sent every 2 ticks, around the glossy body the
     * renderer draws: droplets shedding off its skin (big enough to see), a few flung round with the
     * swirl and drips off the bottom (no mist: a haze round a body of water reads as fog); ice is
     * a glint of frost with an occasional puff of cold mist, vapour a mist.
     */
    public static VfxSpec heldMass(Vec3 center, float size, WaterPhase phase, int tick) {
        float s = clampSize(size);
        float r = (float) HeldMassOrbit.bodyRadius(s);
        return WaterLook.shed(VfxSpec.builder(), center, r, phase, s, tick).build();
    }

    /** R: the mass crystallises - a flash of cold, glints drawn in then thrown out, a cold breath. */
    public static VfxSpec freeze(Vec3 center, float size) {
        float s = clampSize(size);
        float r = 0.25f + 0.22f * s;
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, center).radius(0.55f + 0.2f * s).lifetime(6).ramp(VfxRamp.ICE))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, center).axis(new Vec3(0, 1, 0)).radius(1.2f + 0.3f * s)
                        .length(0.4f).lifetime(10).ramp(VfxRamp.ICE))
                .emitter(WaterLook.glints(VfxSpec.Emitter.sphere(center, r * 1.5f), 1.5f)
                        .count(n(14 + 6 * s)).speed(-0.04f).lifetime(12))
                .emitter(WaterLook.glints(VfxSpec.Emitter.sphere(center, r * 0.6f), 1.6f)
                        .count(n(10 + 4 * s)).speed(0.2f).lifetime(14))
                .emitter(WaterLook.chips(VfxSpec.Emitter.sphere(center, r), WaterLook.CHIP_SCALE * 0.8f)
                        .count(n(8 + 4 * s)).speed(0.12f).lifetime(20))
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(center, r * 1.1f), WaterLook.MIST_SCALE)
                        .count(n(7 + 3 * s)).speed(0.04f).lifetime(28))
                .build();
    }

    /** Shift: the held water pours back down into {@code origin} (block centre). */
    public static VfxSpec giveBack(Vec3 from, Vec3 origin, WaterPhase phase, float size) {
        float s = clampSize(size);
        WaterPhase p = phase == WaterPhase.ICE ? WaterPhase.ICE : WaterPhase.LIQUID;
        List<Vec3> arc = VfxSpec.Ribbon.arc(from, origin, 0.9 + 0.15 * from.distanceTo(origin), STREAM_POINTS);
        VfxSpec.Builder b = VfxSpec.builder()
                .ribbon(WaterLook.ribbon(arc, 0.3f + 0.1f * s, 18, p, 1.1f));
        for (int i = 0; i + 1 < arc.size(); i += 2) {
            b.emitter(WaterLook.spray(VfxSpec.Emitter.line(arc.get(i), arc.get(i + 1)).radius(0.1f),
                    WaterVfx.ramp(p), 1.8f).count(n(3 + s)).speed(0.02f).lifetime(12));
        }
        // It lands in its block with a splash (a small one: not a hit).
        Vec3 top = origin.add(0, 0.5, 0);
        if (p == WaterPhase.ICE) WaterLook.frost(b, top, new Vec3(0, 1, 0), 0.5f);
        else WaterLook.splash(b, top, new Vec3(0, 1, 0), 0.2f, false);
        return b.build();
    }

    private static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }

    private static float clampSize(float size) {
        return Float.isFinite(size) ? Math.max(0.2f, Math.min(4f, size)) : 1f;
    }
}
