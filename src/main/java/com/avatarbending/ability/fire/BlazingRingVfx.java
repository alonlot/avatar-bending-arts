package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

/**
 * The look of Blazing Ring as data (Plan 1D Task 9); builds {@link VfxSpec}s only, nothing here
 * touches a renderer or the client.
 *
 * <ul>
 *   <li>{@link #sweep}: L - concentric rings of flame spreading outward from the caster's feet to
 *       the edge of the sweep, and a flash of heat. A one-shot sent from the player emitter at cast
 *       time, so it is the cast start that carries the release clip.</li>
 *   <li>{@link #conjure}: R - the circle igniting in the air: one ring at the circle's radius
 *       flaring outward and a burst of sparks, also a cast-time play (it carries the Sun Warrior
 *       release clip).</li>
 *   <li>{@link #suspended}: R - the circle hanging in the air: an ANCHORED sustained effect (every
 *       offset relative to the ring entity) of a horizontal ring of flame, a thin inner edge,
 *       sparks lifting off the band and held heat. Particle sprites are camera-facing, so the flat
 *       ring reads from any angle (unlike a flat ribbon, which would be edge-on at eye level).</li>
 *   <li>{@link #fizzle}: R - the circle collapsing inward when it runs out.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class BlazingRingVfx {

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int SWEEP_LIFE_TICKS = 14;
    private static final int SUSTAINED_LIFE_TICKS = 8;
    private static final int FIZZLE_LIFE_TICKS = 10;

    private BlazingRingVfx() {}

    public static VfxSpec sweep(Vec3 centre, VfxRamp ramp) {
        Vec3 low = centre.add(0, 0.2, 0);
        VfxSpec.Builder spec = VfxSpec.builder();
        // Four rings, the outer ones denser, each already moving outward: together they read as one
        // ring racing out to the edge of the sweep.
        double[] radii = {0.8, 1.8, 2.8, BlazingRingMath.SWEEP_RADIUS - 0.2};
        int[] counts = {10, 14, 18, 22};
        for (int i = 0; i < radii.length; i++) {
            spec.emitter(VfxSpec.Emitter.ring(low, UP, (float) radii[i])
                    .count(counts[i])
                    .speed(0.12f)
                    .scale(1.1f)
                    .lifetime(SWEEP_LIFE_TICKS)
                    .ramp(ramp));
        }
        spec.heat(centre.add(0, 0.5, 0), 0.6f);
        return spec.build();
    }

    public static VfxSpec conjure(Vec3 ringCentre, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(ringCentre, UP, (float) BlazingRingMath.RING_RADIUS)
                        .count(24)
                        .speed(0.06f)
                        .scale(1.2f)
                        .lifetime(SWEEP_LIFE_TICKS)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(ringCentre, 0.4f)
                        .count(10)
                        .speed(0.1f)
                        .scale(0.8f)
                        .lifetime(SWEEP_LIFE_TICKS)
                        .ramp(ramp))
                .heat(ringCentre, 0.5f)
                .build();
    }

    public static VfxSpec suspended(VfxRamp ramp) {
        return VfxSpec.builder()
                // The flame band itself.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, UP, (float) BlazingRingMath.RING_RADIUS)
                        .count(7)
                        .speed(0f)
                        .scale(1.2f)
                        .lifetime(SUSTAINED_LIFE_TICKS)
                        .turbulence(0.03f)
                        .ramp(ramp))
                // A thinner, brighter inner edge.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, UP, (float) (BlazingRingMath.RING_RADIUS - 0.25))
                        .count(3)
                        .speed(0f)
                        .scale(0.7f)
                        .lifetime(SUSTAINED_LIFE_TICKS)
                        .ramp(ramp))
                // Sparks lifting off the band.
                .emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.2, 0), UP, (float) BlazingRingMath.RING_RADIUS)
                        .count(1)
                        .speed(0.02f)
                        .scale(0.6f)
                        .lifetime(SUSTAINED_LIFE_TICKS + 6)
                        .ramp(ramp))
                .heat(Vec3.ZERO, 0.5f)
                .build();
    }

    public static VfxSpec fizzle(Vec3 ringCentre, VfxRamp ramp) {
        return VfxSpec.builder()
                // Negative speed: the ring collapses inward.
                .emitter(VfxSpec.Emitter.ring(ringCentre, UP, (float) BlazingRingMath.RING_RADIUS)
                        .count(20)
                        .speed(-0.08f)
                        .scale(1.0f)
                        .lifetime(FIZZLE_LIFE_TICKS)
                        .ramp(ramp))
                .heat(ringCentre, 0.3f)
                .build();
    }
}
