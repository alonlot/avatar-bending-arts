package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

/**
 * The look of the fire pillar as data (through the VfxSpec seam). A pillar is drawn as short-lived columns
 * re-sent every {@link #REFRESH_TICKS} ticks at the pillar's CURRENT height ({@link FirePillarMath#heightAt}),
 * so the rise, the stand and the sink are all in the sent data: an upright band of flame round the axis
 * (a hollow cylinder), a thinner hotter band inside it, a narrow cone up the middle, embers streaming up the
 * axis, and a ground flare at the base. {@link #eruption} is the one-shot ground flash when it appears.
 */
public final class FirePillarVfx {
    private FirePillarVfx() {}

    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Ticks between two refreshes of a standing column. */
    public static final int REFRESH_TICKS = 2;
    private static final int LIFE_TICKS = 4;

    private static VfxRamp body(VfxRamp ramp) { return ramp == VfxRamp.BLUE_FIRE ? ramp : VfxRamp.WHIP_BODY; }
    private static VfxRamp outer(VfxRamp ramp) { return ramp == VfxRamp.BLUE_FIRE ? ramp : VfxRamp.WHIP_OUTER; }
    private static VfxRamp core(VfxRamp ramp) { return ramp == VfxRamp.BLUE_FIRE ? ramp : VfxRamp.WHIP_CORE; }

    /** One refresh of the column: {@code base} is the ground point on the axis, {@code height} its current height. */
    public static VfxSpec column(Vec3 base, double height, VfxRamp ramp) {
        double h = Math.max(0.2, height);
        float hf = (float) h;
        double r = FirePillarMath.RADIUS;
        VfxSpec.Builder b = VfxSpec.builder()
                // The wall of the column: an orange band the full height, and a hotter yellow one inside it.
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, base.add(0, h / 2.0, 0)).axis(UP).radius((float) r)
                        .length(hf).spin(0.35f).lifetime(LIFE_TICKS).ramp(outer(ramp)).intensity(1.5f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, base.add(0, h / 2.0, 0)).axis(UP).radius((float) (r * 0.62))
                        .length(hf).spin(-0.5f).lifetime(LIFE_TICKS).ramp(body(ramp)).intensity(1.3f))
                // The bright heart: a narrow cone up the axis.
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, base).axis(UP).length(hf).radius(0.55f)
                        .lifetime(LIFE_TICKS).ramp(core(ramp)).intensity(1.0f))
                // Flame and embers streaming up the whole height.
                .emitter(VfxSpec.Emitter.line(base, base.add(0, h, 0)).radius((float) (r * 0.8))
                        .count(Math.max(3, (int) Math.round(h * 1.2))).speed(0.18f).scale(2.2f)
                        .lifetime(10).ramp(outer(ramp)))
                .emitter(VfxSpec.Emitter.line(base, base.add(0, h, 0)).radius((float) r)
                        .sprite(VfxSprite.EMBER.id()).count(Math.max(2, (int) Math.round(h * 0.5)))
                        .speed(0.12f).scale(1.1f).lifetime(18).ramp(body(ramp)))
                // The ground flare at the foot.
                .emitter(VfxSpec.Emitter.ring(base.add(0, 0.15, 0), UP, (float) r).count(6).speed(0.04f)
                        .scale(1.2f).lifetime(8).ramp(outer(ramp)))
                .heat(base.add(0, 0.8, 0), 0.5f);
        return b.build();
    }

    /** The warning at the foot of a column about to erupt: an amber glow ring on the ground and a few rising sparks. */
    public static VfxSpec precursor(Vec3 base, VfxRamp ramp) {
        Vec3 low = base.add(0, 0.12, 0);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low).axis(UP).radius((float) FirePillarMath.RADIUS + 0.4f)
                        .length(0.6f).lifetime(FirePillarMath.PRECURSOR_TICKS + 2).ramp(body(ramp)).intensity(0.9f))
                .emitter(VfxSpec.Emitter.ring(low, UP, (float) FirePillarMath.RADIUS * 0.7f).sprite(VfxSprite.SPARK.id())
                        .count(5).speed(0.1f).scale(0.5f).lifetime(10).ramp(body(ramp)))
                .heat(low, 0.3f)
                .build();
    }

    /** The eruption: a flash and a shock ring on the ground, sparks thrown up and a little shake. */
    public static VfxSpec eruption(Vec3 base, VfxRamp ramp) {
        Vec3 low = base.add(0, 0.2, 0);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, base.add(0, 0.8, 0)).radius(1.8f).lifetime(5).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low).axis(UP).radius(3.2f).length(0.8f)
                        .lifetime(10).ramp(outer(ramp)).intensity(1.2f))
                .emitter(VfxSpec.Emitter.sphere(low, 0.8f).sprite(VfxSprite.SPARK.id()).count(14)
                        .speed(0.35f).scale(0.8f).lifetime(16).ramp(body(ramp)))
                .shake(base, 0.25f, 14f)
                .heat(base.add(0, 0.8, 0), 0.6f)
                .build();
    }

    /** The column sinking back into the ground: a ring of embers drawn in and a puff of smoke. */
    public static VfxSpec fizzle(Vec3 base, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(base.add(0, 0.3, 0), UP, (float) FirePillarMath.RADIUS).count(10)
                        .speed(-0.05f).scale(1.0f).lifetime(10).ramp(outer(ramp)))
                .emitter(VfxSpec.Emitter.sphere(base.add(0, 0.8, 0), 0.5f).sprite(VfxSprite.SMOKE.id()).count(3)
                        .speed(0.03f).scale(1.0f).lifetime(30).ramp(VfxRamp.SMOKE).emissive(0f))
                .build();
    }

    /** The cast-time play (stamped with the variant id: it carries the pillar release clip): a flare in the palms. */
    public static VfxSpec cast(Vec3 palms, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        FireLook.windup(b, palms, ramp, 0.6f);
        return b.build();
    }
}
