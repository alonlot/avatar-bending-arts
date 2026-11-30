package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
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

    /** Cap angle of the deflection dome, degrees. */
    static final float DEFLECT_CAP = 55f;

    private FlameShieldVfx() {}

    public static VfxSpec deflect(Vec3 normal, VfxRamp ramp) {
        float r = (float) FlameShieldMath.DEFLECT_RADIUS;
        // VFX engine: a shallow dome of fire bulging toward the threat, its rim licking with flame.
        // A cap of DEFLECT_CAP degrees on a sphere sized so the cap's rim has the disc's radius,
        // centred behind the disc so the rim sits where the old ring of embers was.
        double cap = Math.toRadians(DEFLECT_CAP);
        double sphereR = r / Math.sin(cap);
        Vec3 n = normal.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : normal.normalize();
        Vec3 centre = n.scale(-sphereR * Math.cos(cap));
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, centre).axis(n).radius((float) sphereR).arc(DEFLECT_CAP)
                        .spin(0.35f).lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp).intensity(1.1f))
                // The rim of the disc.
                .emitter(VfxSpec.Emitter.ring(Vec3.ZERO, normal, r)
                        .count(3).speed(0f).scale(1.2f).lifetime(SUSTAINED_LIFE_TICKS)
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
        // VFX engine: a standing curtain of flame tongues in three depth layers (cool rim, body, hot
        // core), rising and flickering, drawn by the wall's renderer; loose embers on top of it.
        VfxSpec.Builder spec = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.WALL, Vec3.ZERO).axis(new Vec3(normalX, 0, normalZ))
                        .radius((float) hw).length((float) h).lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp));
        double[] heights = {0.15, 1.0, 1.9, 2.7};
        int[] counts = {2, 2, 1, 1};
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
        // VFX engine: a full turning shell of fire with a glowing rim, drawn by the construct.
        VfxSpec.Builder spec = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, Vec3.ZERO).axis(UP).radius(r).arc(180f).spin(0.15f)
                        .lifetime(SUSTAINED_LIFE_TICKS).ramp(ramp));
        Vec3[] planes = {UP, new Vec3(1, 0, 0), new Vec3(0, 0, 1)};
        for (Vec3 normal : planes) {
            spec.emitter(VfxSpec.Emitter.ring(Vec3.ZERO, normal, r)
                    .count(2).speed(0f).scale(1.2f).lifetime(SUSTAINED_LIFE_TICKS)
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
                // A blocked hit: a flash on the shield and sparks off its face.
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.9f).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, normal, 60f).sprite(VfxSprite.SPARK.id())
                        .count(10).speed(0.35f).lifetime(9).ramp(ramp))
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
        VfxSpec.Builder spec = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, centre).radius((float) Math.max(0.8, radius * 0.6)).lifetime(5)
                        .ramp(ramp));
        if (radius > 0.0) {
            spec.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, centre).axis(UP).radius((float) radius + 0.5f)
                    .length(0.6f).lifetime(8).ramp(ramp));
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
