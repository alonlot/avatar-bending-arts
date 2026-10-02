package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * The look of Flame Shield as data (Plan 1D Task 12); builds {@link VfxSpec}s only, nothing here
 * touches a renderer or the client.
 *
 * <ul>
 *   <li>{@link #deflect}: the held disc, an ANCHORED sustained effect (every offset relative to the
 *       shield entity, which sits at the disc's centre): a ring of flame on the disc's rim facing
 *       {@code normal}, a thinner inner ring and a bright core. The ring's plane is fixed in the
 *       spec, so the shield re-sends it when the caster turns (see {@code FlameShieldConstruct}).</li>
 *   <li>{@link #wall}: the placed wall, anchored to the wall entity at the middle of its foot:
 *       rows of flame across its width at four heights, and tongues rising from its top.</li>
 *   <li>{@link #sphere}: the sphere round the caster, anchored to the shield entity at its centre:
 *       three perpendicular rings of flame (a sphere reads from any angle) and a dense mask of
 *       vanilla smoke inside it ("a sphere of fire that masks an escape").</li>
 *   <li>{@link #flare}: a one-shot burst where the shield turned a projectile away or swallowed
 *       it.</li>
 *   <li>{@link #cast}: the cast-time flourish of the sphere variant (and the wall's), a player
 *       emitter play, so it carries that variant's release clip.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class FlameShieldVfx {

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final ResourceLocation LARGE_SMOKE = new ResourceLocation("minecraft", "large_smoke");
    private static final int SUSTAINED_LIFE_TICKS = 8;
    private static final int FLARE_LIFE_TICKS = 10;
    private static final int CAST_LIFE_TICKS = 14;

    private FlameShieldVfx() {}

    public static VfxSpec deflect(Vec3 normal, VfxRamp ramp) {
        float r = (float) FlameShieldMath.DEFLECT_RADIUS;
        return VfxSpec.builder()
                // The rim of the disc.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, normal, r)
                        .count(7).speed(0f).scale(1.2f).lifetime(SUSTAINED_LIFE_TICKS)
                        .turbulence(0.03f).ramp(ramp))
                // A thinner, brighter inner edge.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, normal, r * 0.55f)
                        .count(4).speed(0f).scale(0.8f).lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp))
                // The glowing core of the disc.
                .emitter(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.5f)
                        .count(2).speed(0.01f).scale(1.0f).lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp))
                .heat(Vec3.ZERO, 0.4f)
                .build();
    }

    /**
     * @param normalX the wall's horizontal unit normal; the wall extends along its perpendicular
     */
    public static VfxSpec wall(double normalX, double normalZ, VfxRamp ramp) {
        Vec3 u = new Vec3(-normalZ, 0, normalX).normalize();
        double hw = FlameShieldMath.WALL_HALF_WIDTH;
        double h = FlameShieldMath.WALL_HEIGHT;
        VfxSpec.Builder spec = VfxSpec.builder();
        double[] heights = {0.15, 1.0, 1.9, 2.7};
        int[] counts = {6, 5, 4, 3};
        float[] scales = {1.4f, 1.3f, 1.1f, 0.9f};
        for (int i = 0; i < heights.length; i++) {
            double y = Math.min(heights[i], h);
            spec.emitter(VfxSpec.Emitter.line(u.scale(-hw).add(0, y, 0), u.scale(hw).add(0, y, 0))
                    .count(counts[i]).speed(0f).scale(scales[i]).lifetime(SUSTAINED_LIFE_TICKS)
                    .turbulence(0.03f).ramp(ramp));
        }
        // Tongues rising off the crest of the wall.
        for (int i = -1; i <= 1; i++) {
            spec.emitter(VfxSpec.Emitter.cone(u.scale(i * hw * 0.6).add(0, h * 0.8, 0), UP, 12f)
                    .count(1).speed(0.06f).scale(0.9f).lifetime(SUSTAINED_LIFE_TICKS + 4).ramp(ramp));
        }
        spec.heat(new Vec3(0, h * 0.5, 0), 0.6f);
        return spec.build();
    }

    public static VfxSpec sphere(VfxRamp ramp) {
        float r = (float) FlameShieldMath.SPHERE_RADIUS;
        VfxSpec.Builder spec = VfxSpec.builder();
        Vec3[] planes = {UP, new Vec3(1, 0, 0), new Vec3(0, 0, 1)};
        for (Vec3 normal : planes) {
            spec.emitter(VfxSpec.Emitter.ring(Vec3.ZERO, normal, r)
                    .count(6).speed(0f).scale(1.2f).lifetime(SUSTAINED_LIFE_TICKS)
                    .turbulence(0.03f).ramp(ramp));
        }
        // The mask: vanilla smoke (it ignores ramps) thickening the inside of the sphere.
        spec.emitter(VfxSpec.Emitter.sphere(Vec3.ZERO, r * 0.9f)
                .sprite(LARGE_SMOKE).count(3).speed(0.005f).lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp));
        spec.heat(Vec3.ZERO, 0.5f);
        return spec.build();
    }

    /** A burst at {@code at}, thrown back along {@code normal} (the way the shield's face points). */
    public static VfxSpec flare(Vec3 at, Vec3 normal, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, normal, 50f)
                        .count(12).speed(0.18f).scale(1.0f).lifetime(FLARE_LIFE_TICKS).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(at, 0.2f)
                        .count(5).speed(0.05f).scale(0.8f).lifetime(FLARE_LIFE_TICKS).ramp(ramp))
                .heat(at, 0.3f)
                .build();
    }

    /**
     * The cast-time flourish. {@code radius} 0 is the wall's crossed-arms flash at the caster's
     * hands; a positive radius is the sphere closing round the caster (a ring of flame spreading
     * out to it and a puff of smoke).
     */
    public static VfxSpec cast(Vec3 centre, VfxRamp ramp, double radius) {
        VfxSpec.Builder spec = VfxSpec.builder();
        if (radius > 0.0) {
            spec.emitter(VfxSpec.Emitter.ring(centre, UP, (float) radius)
                    .count(24).speed(0.05f).scale(1.2f).lifetime(CAST_LIFE_TICKS).ramp(ramp));
            spec.emitter(VfxSpec.Emitter.sphere(centre, (float) radius * 0.6f)
                    .sprite(LARGE_SMOKE).count(20).speed(0.04f).lifetime(CAST_LIFE_TICKS).ramp(ramp));
        } else {
            spec.emitter(VfxSpec.Emitter.sphere(centre, 0.4f)
                    .count(14).speed(0.1f).scale(1.0f).lifetime(CAST_LIFE_TICKS).ramp(ramp));
        }
        spec.heat(centre, 0.4f);
        return spec.build();
    }
}
