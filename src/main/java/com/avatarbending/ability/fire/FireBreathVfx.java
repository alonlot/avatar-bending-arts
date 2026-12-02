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
    /** Below this reach there is no flame to speak of (a wall at the mouth). */
    private static final double MIN_REACH = 0.1;
    /** The curtain mesh fades toward its top, so it is drawn taller than the band reads. */
    private static final float MESH_GAIN = 1.8f;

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
        return flame(mode, mouth, dir, reach, length, endRadius, ramp, power, FireBreathCurve.FRONT_TICKS);
    }

    /** As above; {@code age} (ticks of the breath's life) shapes the wall's band: it rises, holds, sinks. */
    public static VfxSpec flame(FireBreathMode mode, Vec3 mouth, Vec3 dir, double reach, double length,
                                double endRadius, VfxRamp ramp, float power, int age) {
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
        if (wall) return wallSheet(mouth, dir, r, endRadius, ramp, age);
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
     * The wall of breath: one continuous upright band of flame of even height standing across the aim,
     * part of the way between the caster and a target (not on it), held for half a second, then sinking
     * into the ground line. Its fire on the ground is owned by the wall's ground flames; no smoke.
     */
    private static VfxSpec wallSheet(Vec3 mouth, Vec3 dir, double reach, double endRadius, VfxRamp ramp, int age) {
        float frac = FireBreathCurve.wallBandFraction(age);
        if (frac <= 0.02f) return VfxSpec.builder().build();
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        Vec3 n = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 u = new Vec3(-n.z, 0, n.x);
        double band = Math.min(reach, FireBreathCurve.WALL_BAND_DISTANCE);
        double hw = Math.max(0.5, Math.min(2.2, endRadius * Math.min(1.0, reach / FireBreathCurve.WALL_LENGTH)));
        double foot = -1.3; // from the mouth down to about the caster's feet
        float h = FireBreathCurve.WALL_BAND_HEIGHT * frac;
        Vec3 base = new Vec3(mouth.x + n.x * band, mouth.y + foot, mouth.z + n.z * band);
        VfxSpec.Builder spec = VfxSpec.builder();
        for (int i = 0; i < 2; i++) {
            Vec3 at = base.subtract(n.scale(i * 0.35));
            spec.mesh(VfxSpec.Mesh.of(MeshKind.WALL, at).axis(n).radius((float) hw)
                    .length(h * MESH_GAIN * (i == 0 ? 1f : 0.9f)).lifetime(3).ramp(ramp).intensity(i == 0 ? 1.0f : 0.8f));
        }
        for (double y : new double[] {0.2, 0.2, 0.9, 1.6, 2.3}) {
            Vec3 c = base.add(0, y * frac, 0);
            spec.emitter(VfxSpec.Emitter.line(c.subtract(u.scale(hw * 0.9)), c.add(u.scale(hw * 0.9)))
                    .count(4).speed(0.01f).scale(1.0f).lifetime(5).turbulence(0.02f).ramp(ramp));
        }
        spec.heat(base.add(0, 1.0, 0), 0.6f * frac);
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
