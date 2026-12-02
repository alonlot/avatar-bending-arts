package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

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
 *   <li>{@link #groundFlame}, {@link #groundScorch}, {@link #groundSmoke}: L - one lingering ground
 *       flame of the kick (anchored soft flame sprites and ribbon tongues in saturated orange-red,
 *       a scorched glowing decal, soft smoke), owned by the ring: no vanilla fire block.</li>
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
        // Saturated orange and red layers (the Fire Whip's), not the FIRE ramp's white-hot core: the
        // caster stands inside the burst and must stay readable. Blue fire keeps its own ramp.
        boolean blue = ramp == VfxRamp.BLUE_FIRE;
        VfxRamp body = blue ? ramp : VfxRamp.WHIP_BODY;
        VfxRamp outer = blue ? ramp : VfxRamp.WHIP_OUTER;
        VfxSpec.Builder spec = VfxSpec.builder();
        // Three rings, none near the caster, each already moving outward fast: together they read as
        // one wall racing out to the edge of the sweep.
        double[] radii = {1.8, 2.8, BlazingRingMath.SWEEP_RADIUS - 0.2};
        int[] counts = {6, 10, 14};
        for (int i = 0; i < radii.length; i++) {
            spec.emitter(VfxSpec.Emitter.ring(low, UP, (float) radii[i])
                    .count(counts[i])
                    .speed(0.24f)
                    .scale(0.9f)
                    .lifetime(SWEEP_LIFE_TICKS - 4)
                    .ramp(i % 2 == 0 ? outer : body));
        }
        // The kick's ring as one expanding band of orange-red fire along the ground and a second at
        // waist height, short-lived so the wall leaves the caster at once; a ground shockwave; sparks
        // and soft smoke thrown outward; and a jolt. Modest intensity: no flash on the caster.
        spec.mesh(VfxSpec.Mesh.of(MeshKind.RING, low.subtract(0, 0.15, 0)).axis(UP)
                        .radius((float) BlazingRingMath.SWEEP_RADIUS).length(0.8f).lifetime(10).ramp(outer).intensity(1.2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, centre.add(0, 0.5, 0)).axis(UP)
                        .radius((float) BlazingRingMath.SWEEP_RADIUS).length(0.4f).lifetime(8).ramp(body).intensity(0.9f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low).axis(UP).radius((float) BlazingRingMath.SWEEP_RADIUS + 0.4f)
                        .length(1.4f).lifetime(8).ramp(outer).intensity(1.3f))
                .emitter(VfxSpec.Emitter.ring(low, UP, 2.2f).sprite(VfxSprite.SPARK.id()).count(8).speed(0.5f)
                        .lifetime(9).ramp(body))
                .emitter(VfxSpec.Emitter.ring(low, UP, (float) BlazingRingMath.SWEEP_RADIUS - 0.5f)
                        .sprite(VfxSprite.SMOKE.id()).count(3).speed(0.06f).scale(0.8f).lifetime(24)
                        .ramp(VfxRamp.SMOKE).emissive(0f))
                .shake(centre, 0.2f, 12f);
        spec.heat(centre.add(0, 0.5, 0), 0.25f);
        return spec.build();
    }

    /** The saturated orange and red layers of a ground flame (blue fire keeps its own ramp). */
    private static VfxRamp flameBody(VfxRamp ramp) { return ramp == VfxRamp.BLUE_FIRE ? ramp : VfxRamp.WHIP_BODY; }
    private static VfxRamp flameOuter(VfxRamp ramp) { return ramp == VfxRamp.BLUE_FIRE ? ramp : VfxRamp.WHIP_OUTER; }
    private static VfxRamp flameCore(VfxRamp ramp) { return ramp == VfxRamp.BLUE_FIRE ? ramp : VfxRamp.WHIP_CORE; }

    /**
     * One lingering ground flame, an ANCHORED sustained effect (offsets from the flame construct,
     * which stands on the ground): soft flame sprites licking up in two layers, three ribbon tongues
     * with a thin hot core, and a few embers. No vanilla fire, no vanilla particle.
     */
    public static VfxSpec groundFlame(VfxRamp ramp) {
        VfxSpec.Builder spec = VfxSpec.builder();
        // Sparse, separate upright tongues: a red-orange outer sheet, an orange body and a thin
        // yellow-white base core; no big soft sprites (their additive overlap reads pink).
        for (int i = 0; i < 2; i++) {
            double a = i * Math.PI + 0.6;
            Vec3 base = new Vec3(Math.cos(a) * 0.14, 0.04, Math.sin(a) * 0.14);
            double h = 0.75 + 0.25 * i;
            List<Vec3> tongue = new ArrayList<>(4);
            for (int k = 0; k < 4; k++) {
                double t = k / 3.0;
                double sway = 0.06 * Math.sin(t * 3.0 + i * 1.9);
                tongue.add(new Vec3(base.x * (1 - 0.8 * t) + sway, base.y + t * h, base.z * (1 - 0.8 * t) - sway * 0.7));
            }
            spec.ribbon(new VfxSpec.Ribbon(tongue, 0.3f, 8, flameOuter(ramp), 1.0f));
            spec.ribbon(new VfxSpec.Ribbon(tongue.subList(0, 3), 0.17f, 8, flameBody(ramp), 0.9f));
        }
        spec.ribbon(new VfxSpec.Ribbon(List.of(new Vec3(0, 0.04, 0), new Vec3(0.01, 0.22, 0)),
                0.09f, 8, flameCore(ramp), 0.9f));
        spec.emitter(VfxSpec.Emitter.sphere(new Vec3(0, 0.4, 0), 0.3f).sprite(VfxSprite.EMBER.id()).count(1)
                .speed(0.03f).scale(0.5f).lifetime(14).ramp(flameBody(ramp)));
        spec.heat(new Vec3(0, 0.4, 0), 0.15f);
        return spec.build();
    }

    /** {@code ground} is the surface point (the top face of the block under the flame), as the decal renderer expects.
     *  The scorched ground under a flame: a glowing mark that cools over {@code lifeTicks}. World space. */
    public static VfxSpec groundScorch(Vec3 ground, int lifeTicks) {
        return VfxSpec.builder()
                .decal(ground, UP, 0.9f, DecalKind.CHAR, Math.max(1, Math.min(VfxSpec.MAX_DECAL_TICKS, lifeTicks)))
                .build();
    }

    /** A soft puff of smoke off a ground flame (world space), played once per pulse. */
    public static VfxSpec groundSmoke(Vec3 ground) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(ground.add(0, 0.8, 0), 0.25f).sprite(VfxSprite.SMOKE.id()).count(1)
                        .speed(0.02f).scale(0.55f).lifetime(20).ramp(VfxRamp.SMOKE).emissive(0f))
                .build();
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
                        .length(BlazingRingMath.RING_FLAME_HEIGHT).spin(0.12f).lifetime(8).ramp(ramp).intensity(1.1f))
                // Loose flames along the band.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, UP, (float) BlazingRingMath.RING_RADIUS)
                        .count(2)
                        .speed(0f)
                        .scale(0.6f)
                        .lifetime(SUSTAINED_LIFE_TICKS)
                        .turbulence(0.03f)
                        .ramp(ramp))
                // A thinner, brighter inner edge.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, UP, (float) (BlazingRingMath.RING_RADIUS - 0.25))
                        .count(2)
                        .speed(0f)
                        .scale(0.4f)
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
