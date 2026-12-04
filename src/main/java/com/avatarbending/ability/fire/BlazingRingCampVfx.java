package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

/**
 * The look of the camp ring (Blazing Ring's full hold) as data. The ring is drawn as short-lived bands
 * re-sent every {@link #REFRESH_TICKS} ticks at the ring's current radius and flame height
 * ({@link BlazingRingCampMath#radiusAt}, {@link BlazingRingCampMath#flameHeight}), so the breathing (a swell on
 * each exhale and a settle on each inhale) is in the sent data. {@link #mouthFlame} is the small flame that curls
 * at the caster's mouth on each exhale.
 */
public final class BlazingRingCampVfx {
    private BlazingRingCampVfx() {}

    private static final Vec3 UP = new Vec3(0, 1, 0);
    public static final int REFRESH_TICKS = 3;
    private static final int LIFE_TICKS = 5;

    private static VfxRamp body(VfxRamp ramp) { return ramp == VfxRamp.BLUE_FIRE ? ramp : VfxRamp.WHIP_BODY; }
    private static VfxRamp outer(VfxRamp ramp) { return ramp == VfxRamp.BLUE_FIRE ? ramp : VfxRamp.WHIP_OUTER; }

    /** One refresh of the ring round {@code centre} (a ground point) at {@code radius} with rim flames {@code height} tall. */
    public static VfxSpec ring(Vec3 centre, double radius, double height, VfxRamp ramp) {
        float r = (float) Math.max(0.3, radius);
        float h = (float) height;
        // Rim emitters scale with the circumference so a big ring is as thick with flame as a small one.
        int count = Math.max(10, (int) Math.round(radius * 5.0));
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, centre.add(0, h / 2.0, 0)).axis(UP).radius(r).length(h)
                        .spin(0.1f).lifetime(LIFE_TICKS).ramp(outer(ramp)).intensity(1.5f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, centre.add(0, h * 0.3, 0)).axis(UP).radius(r - 0.25f)
                        .length(h * 0.6f).spin(-0.15f).lifetime(LIFE_TICKS).ramp(body(ramp)).intensity(1.2f))
                .emitter(VfxSpec.Emitter.ring(centre.add(0, 0.2, 0), UP, r).count(count).speed(0.0f).scale(1.6f)
                        .turbulence(0.03f).lifetime(10).ramp(outer(ramp)))
                .emitter(VfxSpec.Emitter.ring(centre.add(0, h * 0.5, 0), UP, r).sprite(VfxSprite.EMBER.id())
                        .count(Math.max(3, count / 3)).speed(0.05f).scale(0.7f).lifetime(18).ramp(body(ramp)))
                .heat(centre.add(0, 0.5, 0), 0.4f)
                .build();
    }

    /** The cast-time inhale: embers drawn inward round the caster's feet, before the ring appears. */
    public static VfxSpec gather(Vec3 centre, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(centre.add(0, 0.3, 0), UP, 2.6f).count(18).speed(-0.1f).scale(1.0f)
                        .lifetime(14).ramp(outer(ramp)))
                .heat(centre.add(0, 0.5, 0), 0.25f)
                .build();
    }

    /** The ring appearing: a flat shock ring out to {@code radius} and a low flash at the caster's feet. */
    public static VfxSpec ignite(Vec3 centre, double radius, VfxRamp ramp) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, centre.add(0, 0.2, 0)).axis(UP).radius((float) radius)
                        .length(1.0f).lifetime(BlazingRingCampMath.GROW_TICKS).ramp(outer(ramp)).intensity(1.1f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, centre.add(0, 0.5, 0)).radius(1.2f).lifetime(5).ramp(ramp))
                .shake(centre, 0.15f, 10f)
                .build();
    }

    /** The small flame that curls at the mouth on an exhale: a short cone of fire along the breath and a few embers. */
    public static VfxSpec mouthFlame(Vec3 mouth, Vec3 dir, VfxRamp ramp) {
        Vec3 d = dir.lengthSqr() > 1e-6 ? dir.normalize() : new Vec3(0, 0, 1);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, mouth).axis(d.add(0, 0.25, 0).normalize()).length(0.9f).radius(0.28f)
                        .lifetime(16).ramp(outer(ramp)).intensity(1.3f))
                .emitter(VfxSpec.Emitter.cone(mouth, d, 14f).count(8).speed(0.06f).scale(0.5f).lifetime(14).ramp(body(ramp)))
                .heat(mouth, 0.2f)
                .build();
    }

    /** The ring sinking: embers drawn inward round its edge. */
    public static VfxSpec fizzle(Vec3 centre, double radius, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(centre.add(0, 0.3, 0), UP, (float) radius).count(24).speed(-0.12f)
                        .scale(1.2f).lifetime(14).ramp(outer(ramp)))
                .emitter(VfxSpec.Emitter.ring(centre.add(0, 0.3, 0), UP, (float) radius).sprite(VfxSprite.SMOKE.id())
                        .count(6).speed(0.02f).lifetime(30).ramp(VfxRamp.SMOKE).emissive(0f))
                .build();
    }
}
