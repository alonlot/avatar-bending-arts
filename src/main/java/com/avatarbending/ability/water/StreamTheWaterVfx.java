package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Every look of #1 Stream the Water in one place (re-skinnable by the VFX engine lane), on
 * {@link WaterVfx}'s droplet sprite and phase ramps:
 * <ul>
 *   <li>{@link #draw}: a dense continuous ribbon of droplets arcing from the source block up into
 *       the lead hand, with a lift splash where the water leaves the source;</li>
 *   <li>{@link #heldMass}: the held mass as a dense swirling sphere - a droplet shell, an orbiting
 *       band whose tilt turns with time, a closed swirl ribbon around it and a few drips; ice is a
 *       glinting frost shell with cold mist (the block model is drawn by the renderer);</li>
 *   <li>{@link #freeze}: the crystallising crackle when R sets the mass;</li>
 *   <li>{@link #giveBack}: the stream pouring back down into the block it came from.</li>
 * </ul>
 */
public final class StreamTheWaterVfx {
    private static final int STREAM_POINTS = 10;
    private static final int SWIRL_POINTS = 14;

    private StreamTheWaterVfx() {}

    public static VfxSpec draw(Vec3 source, Vec3 hand, float size) {
        float s = clampSize(size);
        Vec3 chord = hand.subtract(source);
        double lift = 0.5 + 0.15 * chord.length();
        List<Vec3> arc = VfxSpec.Ribbon.arc(source, hand, lift, STREAM_POINTS);
        VfxSpec.Builder b = VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(arc, Math.min(16f, 0.3f + 0.15f * s), 18, VfxRamp.WATER, 1f))
                // A second, thinner strand twisting around the first: the stream reads as a rope.
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(source, hand, lift * 0.7, STREAM_POINTS),
                        Math.min(16f, 0.15f + 0.08f * s), 14, VfxRamp.WATER, 0.7f))
                .emitter(drop(VfxSpec.Emitter.sphere(source.add(0, 0.5, 0), 0.4f), VfxRamp.WATER)
                        .count(n(14 + 6 * s)).speed(0.12f).scale(0.6f).lifetime(16));
        // Droplets sampled densely along the arc, segment by segment (a straight LINE would cut the curve).
        for (int i = 0; i + 1 < arc.size(); i++) {
            b.emitter(drop(VfxSpec.Emitter.line(arc.get(i), arc.get(i + 1)).radius(0.08f * s), VfxRamp.WATER)
                    .count(n(5 + 2 * s)).speed(0.015f).scale(0.6f + 0.2f * s).lifetime(14));
        }
        return b.build();
    }

    /** The sustained look of the held mass, re-sent every 2 ticks; {@code tick} turns the swirl. */
    public static VfxSpec heldMass(Vec3 center, float size, WaterPhase phase, int tick) {
        float s = clampSize(size);
        float r = 0.25f + 0.22f * s;
        double a = tick * 0.21;
        // The orbiting band's normal precesses, so the surface visibly churns.
        Vec3 normal = new Vec3(Math.sin(a) * 0.6, 1, Math.cos(a) * 0.6).normalize();
        if (phase == WaterPhase.ICE) {
            return VfxSpec.builder()
                    .emitter(drop(VfxSpec.Emitter.sphere(center, r * 1.05f), VfxRamp.ICE)
                            .count(n(1 + s)).speed(0f).scale(0.3f).lifetime(10).emissive(0.4f))
                    .emitter(drop(VfxSpec.Emitter.sphere(center, r * 1.2f), VfxRamp.VAPOR)
                            .count(1).speed(0.01f).scale(0.8f).lifetime(20).turbulence(0.04f))
                    .build();
        }
        VfxRamp ramp = phase == WaterPhase.VAPOR ? VfxRamp.VAPOR : VfxRamp.WATER;
        return VfxSpec.builder()
                // The shell: droplets all over the sphere, curling (turbulence) instead of sitting still.
                .emitter(drop(VfxSpec.Emitter.sphere(center, r), ramp)
                        .count(n(3 + 1.5f * s)).speed(0.004f).scale(0.75f + 0.25f * s).lifetime(8).turbulence(0.1f))
                // The core: fills the sphere so it reads solid, not hollow.
                .emitter(drop(VfxSpec.Emitter.sphere(center, r * 0.55f), ramp)
                        .count(n(2 + s)).speed(0f).scale(0.9f + 0.3f * s).lifetime(6))
                // An orbiting band, tilted by the precessing normal.
                .emitter(drop(VfxSpec.Emitter.ring(center, normal, r * 1.1f), ramp)
                        .count(n(2 + s)).speed(0.02f).scale(0.5f).lifetime(8))
                // Drips off the bottom.
                .emitter(drop(VfxSpec.Emitter.cone(center.add(0, -r, 0), new Vec3(0, -1, 0), 25f), ramp)
                        .count(1).speed(0.05f).scale(0.35f).lifetime(16))
                .ribbon(new VfxSpec.Ribbon(swirl(center, r * 1.15, normal, a), Math.min(16f, 0.12f + 0.06f * s),
                        6, ramp, 0.8f))
                .build();
    }

    /** R: the mass crystallises - a crackle of ice shards and a cold breath. */
    public static VfxSpec freeze(Vec3 center, float size) {
        float s = clampSize(size);
        float r = 0.25f + 0.22f * s;
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(center, r * 1.3f), VfxRamp.ICE)
                        .count(n(18 + 8 * s)).speed(-0.03f).scale(0.4f).lifetime(14).emissive(0.4f))
                .emitter(drop(VfxSpec.Emitter.sphere(center, r * 1.1f), VfxRamp.VAPOR)
                        .count(n(8 + 4 * s)).speed(0.04f).scale(1f).lifetime(24).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.ring(center, new Vec3(0, 1, 0), r * 1.5f), VfxRamp.ICE)
                        .count(n(12 + 4 * s)).speed(0.08f).scale(0.3f).lifetime(12).emissive(0.3f))
                .build();
    }

    /** Shift: the held water pours back down into {@code origin} (block centre). */
    public static VfxSpec giveBack(Vec3 from, Vec3 origin, WaterPhase phase, float size) {
        float s = clampSize(size);
        VfxRamp ramp = phase == WaterPhase.ICE ? VfxRamp.ICE : VfxRamp.WATER;
        List<Vec3> arc = VfxSpec.Ribbon.arc(from, origin, 0.4 + 0.1 * from.distanceTo(origin), STREAM_POINTS);
        VfxSpec.Builder b = VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(arc, Math.min(16f, 0.25f + 0.1f * s), 16, ramp, 0.9f))
                .emitter(drop(VfxSpec.Emitter.sphere(origin.add(0, 0.5, 0), 0.35f), ramp)
                        .count(n(14 + 4 * s)).speed(0.1f).scale(0.6f).lifetime(16));
        for (int i = 0; i + 1 < arc.size(); i += 2) {
            b.emitter(drop(VfxSpec.Emitter.line(arc.get(i), arc.get(i + 1)).radius(0.07f), ramp)
                    .count(n(4 + s)).speed(0.02f).scale(0.55f).lifetime(12));
        }
        return b.build();
    }

    /** A closed loop around {@code center} in the plane of {@code normal}, rotated by {@code phase}. */
    static List<Vec3> swirl(Vec3 center, double radius, Vec3 normal, double phase) {
        Vec3 n = normal.normalize();
        Vec3 u = Math.abs(n.y) < 0.9 ? n.cross(new Vec3(0, 1, 0)).normalize() : n.cross(new Vec3(1, 0, 0)).normalize();
        Vec3 v = n.cross(u).normalize();
        List<Vec3> pts = new ArrayList<>(SWIRL_POINTS + 1);
        for (int i = 0; i <= SWIRL_POINTS; i++) {
            double t = phase + i * (Math.PI * 2 / SWIRL_POINTS);
            // A slight wobble in and out keeps the loop from looking like a hoop.
            double rr = radius * (1 + 0.12 * Math.sin(3 * t));
            pts.add(center.add(u.scale(Math.cos(t) * rr)).add(v.scale(Math.sin(t) * rr)));
        }
        return pts;
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    private static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }

    private static float clampSize(float size) {
        return Float.isFinite(size) ? Math.max(0.2f, Math.min(4f, size)) : 1f;
    }
}
