package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * The look of Fire Breathing as data (Plan 1D Task 15); builds {@link VfxSpec}s only, nothing here
 * touches a renderer or the client.
 *
 * <ul>
 *   <li>{@link #cast}: a burst at the mouth, played from the PLAYER emitter at cast time, so it is
 *       the cast start (R29) that carries the release clip (each of the three abilities emits one,
 *       so each has its own clip). The breath itself comes from the construct.</li>
 *   <li>{@link #flame}: the cone or wall of fire as an ANCHORED sustained effect on the breath
 *       construct (every offset is relative to the construct, which sits at the caster's eye):
 *       a body cone of embers and a fast narrow core streaming out of the mouth, plus held heat.
 *       Re-sent while the breath follows the head or its front is still advancing; emitter
 *       directions are not rotated with the entity, so a re-aim is an update.</li>
 *   <li>{@link #cloud}: the smokescreen as an ANCHORED sustained effect: soft grey smoke
 *       puffs in a small low sphere ahead of the caster, emitted for about a third of a second.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller
 * reads {@code FirePassives.rampFor}: orange unless the Master opted in to blue fire).
 * {@code power} is 0-1 (clamped, NaN as 0): the charge of an L breath, which makes it thicker and
 * denser. Sustained emitter counts are PER CLIENT TICK, so they are kept small (VfxSpec docs).
 */
public final class FireBreathVfx {

    /** Vanilla smoke: occludes (unlike the additive embers); the client skips an unknown id. */
    public static final ResourceLocation LARGE_SMOKE = new ResourceLocation("minecraft", "large_smoke");

    private static final int BODY_LIFE_TICKS = 7;
    private static final int CORE_LIFE_TICKS = 8;
    private static final int CAST_LIFE_TICKS = 10;
    private static final int SMOKE_LIFE_TICKS = 9;
    /** Height of the wall's standing sheet. */
    private static final float SHEET_HEIGHT = 2.4f;
    /** Below this reach there is no flame to speak of (a wall at the mouth). */
    private static final double MIN_REACH = 0.1;

    private FireBreathVfx() {}

    /** The burst at the mouth when a breath (or the smoke) is let out. {@code mouth} is a world position. */
    public static VfxSpec cast(FireBreathMode mode, Vec3 mouth, Vec3 look, VfxRamp ramp) {
        if (mode == FireBreathMode.SMOKE) {
            return VfxSpec.builder()
                    .emitter(VfxSpec.Emitter.cone(mouth, look, 35f)
                            .sprite(VfxSprite.SMOKE.id()).count(10).speed(0.15f).scale(1.2f).lifetime(30)
                            .ramp(VfxRamp.SMOKE).emissive(0f))
                    .build();
        }
        return VfxSpec.builder()
                // The explosive exhale: a flash at the mouth.
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, mouth).radius(0.7f).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(mouth, look, 25f)
                        .count(mode == FireBreathMode.WALL ? 14 : 10)
                        .speed(0.35f)
                        .scale(1.1f)
                        .lifetime(CAST_LIFE_TICKS)
                        .ramp(ramp))
                .heat(mouth, 0.4f)
                .build();
    }

    /**
     * The flame of a cone or wall, as offsets from the construct's position.
     *
     * @param mouth     the mouth, as an offset from the construct (see {@link FireBreathGeometry#mouth})
     * @param dir       the unit aim of the flame
     * @param reach     how far the flame reaches now (the front, stopped by any wall)
     * @param endRadius the radius of the cone's far end at full length
     * @param length    the full length of the flame
     */
    public static VfxSpec flame(FireBreathMode mode, Vec3 mouth, Vec3 dir, double reach, double length,
                                double endRadius, VfxRamp ramp, float power) {
        float p = clamp(power);
        double r = Math.max(0.0, Math.min(length, reach));
        if (r < MIN_REACH) {
            // The flame is against the caster's face: a puff at the mouth, nothing travels.
            return VfxSpec.builder()
                    .emitter(VfxSpec.Emitter.sphere(mouth, 0.2f).count(2).speed(0.02f).lifetime(CORE_LIFE_TICKS).ramp(ramp))
                    .heat(mouth, 0.3f)
                    .build();
        }
        float spread = (float) Math.max(4.0, Math.min(45.0,
                FireBreathGeometry.halfAngleDegrees(length, FireBreathCurve.MOUTH_RADIUS, endRadius)));
        float speed = (float) Math.max(0.05, r / BODY_LIFE_TICKS);
        boolean wall = mode == FireBreathMode.WALL;
        if (wall) return wallSheet(mouth, dir, r, endRadius, ramp);
        double endNow = endRadius * (r / Math.max(r, length)) + FireBreathCurve.MOUTH_RADIUS;
        return VfxSpec.builder()
                // The breath itself (VFX engine): a churning cone of flame from the mouth to the
                // front, scrolling outward, drawn by the breath's renderer.
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, mouth).axis(dir).length((float) r)
                        .radius((float) Math.min(16.0, endNow)).lifetime(6).ramp(ramp)
                        .intensity(1.0f + p * 0.3f))
                // The body: embers fanning out to the cone's width.
                .emitter(VfxSpec.Emitter.cone(mouth, dir, spread)
                        .count(5 + Math.round(p * 3f) + (wall ? 2 : 0))
                        .speed(speed)
                        .scale(1.3f + p * 0.8f + (wall ? 0.2f : 0f))
                        .lifetime(BODY_LIFE_TICKS)
                        .ramp(ramp))
                // The core: a fast narrow jet down the middle.
                .emitter(VfxSpec.Emitter.cone(mouth, dir, spread / 3f)
                        .count(3)
                        .speed((float) Math.max(0.05, r / CORE_LIFE_TICKS))
                        .scale(1.0f + p * 0.4f)
                        .lifetime(CORE_LIFE_TICKS)
                        .ramp(ramp))
                // Smoke curling off the far end (last, after the flame emitters).
                .emitter(VfxSpec.Emitter.cone(mouth.add(dir.scale(r * 0.8)), dir, 40f).sprite(VfxSprite.SMOKE.id())
                        .count(1).speed(0.05f).scale(1.2f).lifetime(26).ramp(VfxRamp.SMOKE).emissive(0f))
                .heat(mouth.add(dir.scale(r * 0.4)), 0.5f + p * 0.3f)
                .build();
    }

    /**
     * The wall of breath: a flat, wide, standing sheet of flame across the aim, at the flame's front
     * (and a thinner one behind it), plus a low jet from the mouth. It is a sheet, not a cone, so it
     * does not swallow what stands in front of it; its fire on the ground is owned by the wall's
     * ground flames, and no smoke is drawn.
     */
    private static VfxSpec wallSheet(Vec3 mouth, Vec3 dir, double reach, double endRadius, VfxRamp ramp) {
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        Vec3 n = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 u = new Vec3(-n.z, 0, n.x);
        double hw = Math.max(0.5, endRadius * Math.min(1.0, reach / FireBreathCurve.WALL_LENGTH));
        double foot = -1.3; // from the mouth down to about the caster's feet
        float h = SHEET_HEIGHT;
        VfxSpec.Builder spec = VfxSpec.builder();
        for (int i = 0; i < 2; i++) {
            double back = i == 0 ? 0.0 : 0.9;
            Vec3 at = mouth.add(dir.scale(reach)).subtract(n.scale(back)).add(0, foot, 0);
            spec.mesh(VfxSpec.Mesh.of(MeshKind.WALL, at).axis(n).radius((float) hw * (i == 0 ? 1f : 0.9f))
                    .length(h * (i == 0 ? 1f : 0.85f)).lifetime(6).ramp(ramp).intensity(i == 0 ? 1.0f : 0.7f));
        }
        double[] heights = {0.2, 0.9, 1.6, 2.2};
        for (double y : heights) {
            Vec3 c = mouth.add(dir.scale(reach)).add(0, foot + y, 0);
            spec.emitter(VfxSpec.Emitter.line(c.subtract(u.scale(hw)), c.add(u.scale(hw)))
                    .count(3).speed(0.01f).scale(1.2f).lifetime(BODY_LIFE_TICKS).turbulence(0.03f).ramp(ramp));
        }
        spec.emitter(VfxSpec.Emitter.cone(mouth, dir, 10f).count(4)
                .speed((float) Math.max(0.05, reach / BODY_LIFE_TICKS)).scale(1.0f).lifetime(BODY_LIFE_TICKS).ramp(ramp));
        spec.heat(mouth.add(dir.scale(reach)).add(0, foot + 1.0, 0), 0.6f);
        return spec.build();
    }

    /**
     * The smoke puff: {@code centre} is an offset from the construct, {@code radius} the puff's. Soft grey
     * smoke sprites only (no vanilla pixel smoke, no ember sprites: those read as drops), short lived.
     */
    public static VfxSpec cloud(Vec3 centre, double radius) {
        float r = (float) Math.max(0.5, radius);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(centre, r * 0.55f)
                        .sprite(VfxSprite.SMOKE.id()).count(4).speed(0.02f).scale(1.9f).lifetime(SMOKE_LIFE_TICKS)
                        .ramp(VfxRamp.SMOKE).emissive(0f))
                .emitter(VfxSpec.Emitter.sphere(centre, r * 0.8f)
                        .sprite(VfxSprite.SMOKE.id()).count(2).speed(0.02f).scale(1.5f).lifetime(SMOKE_LIFE_TICKS)
                        .ramp(VfxRamp.SMOKE).emissive(0f))
                .build();
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
