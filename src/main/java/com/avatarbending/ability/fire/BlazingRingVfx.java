package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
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
        int[] counts = {14, 20, 26, 32};
        for (int i = 0; i < radii.length; i++) {
            spec.emitter(VfxSpec.Emitter.ring(low, UP, (float) radii[i])
                    .count(counts[i])
                    .speed(0.12f)
                    .scale(1.8f)
                    .lifetime(SWEEP_LIFE_TICKS)
                    .ramp(ramp));
        }
        // VFX engine: the kick's ring as one expanding band of fire racing out along the ground,
        // a flash at the kicking foot, sparks and smoke thrown outward, and a jolt.
        spec.mesh(VfxSpec.Mesh.of(MeshKind.RING, low.subtract(0, 0.15, 0)).axis(UP)
                        .radius((float) BlazingRingMath.SWEEP_RADIUS).length(2.4f).lifetime(14).ramp(ramp).intensity(2.8f))
                // A second, waist-high band: thick and bright, the ring the eye follows.
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, centre.add(0, 0.7, 0)).axis(UP)
                        .radius((float) BlazingRingMath.SWEEP_RADIUS).length(1.2f).lifetime(12).ramp(ramp).intensity(3.2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low).axis(UP).radius((float) BlazingRingMath.SWEEP_RADIUS + 0.4f)
                        .length(1.6f).lifetime(11).ramp(ramp).intensity(2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low.add(0, 0.35, 0)).axis(UP)
                        .radius((float) BlazingRingMath.SWEEP_RADIUS).length(0.5f).lifetime(8).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, centre.add(0, 0.4, 0)).radius(1.1f).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(low, UP, 1.2f).sprite(VfxSprite.SPARK.id()).count(14).speed(0.4f)
                        .lifetime(9).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(low, UP, (float) BlazingRingMath.SWEEP_RADIUS - 0.5f)
                        .sprite(VfxSprite.SMOKE.id()).count(6).speed(0.06f).scale(1.1f).lifetime(30)
                        .ramp(VfxRamp.SMOKE).emissive(0f))
                .shake(centre, 0.22f, 12f);
        spec.heat(centre.add(0, 0.5, 0), 0.6f);
        return spec.build();
    }

    public static VfxSpec conjure(Vec3 ringCentre, VfxRamp ramp) {
        return VfxSpec.builder()
                // The circle bursts into being: a flash at its heart and a wave out to its rim.
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, ringCentre).radius(1.2f).lifetime(5).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, ringCentre).axis(UP)
                        .radius((float) BlazingRingMath.RING_RADIUS + 0.2f).length(0.6f).lifetime(8).ramp(ramp))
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
                // The burning circle (VFX engine): a standing band of flame tongues, slowly turning,
                // with a burning line on its underside, drawn by the ring's renderer.
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, Vec3.ZERO).axis(UP).radius((float) BlazingRingMath.RING_RADIUS)
                        .length(1.1f).spin(0.12f).lifetime(8).ramp(ramp).intensity(1.1f))
                // Loose flames along the band.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, UP, (float) BlazingRingMath.RING_RADIUS)
                        .count(3)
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
                // Embers lifting off the band.
                .emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.2, 0), UP, (float) BlazingRingMath.RING_RADIUS)
                        .sprite(VfxSprite.EMBER.id())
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
                .emitter(VfxSpec.Emitter.ring(ringCentre, UP, (float) BlazingRingMath.RING_RADIUS)
                        .sprite(VfxSprite.SMOKE.id()).count(6).speed(0.02f).lifetime(30)
                        .ramp(VfxRamp.SMOKE).emissive(0f))
                .heat(ringCentre, 0.3f)
                .build();
    }
}
