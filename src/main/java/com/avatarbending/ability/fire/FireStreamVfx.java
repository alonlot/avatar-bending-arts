package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The look of Fire Stream's jet, as data (R-C: through the VfxSpec seam, never a particle call).
 * Pure apart from {@link Vec3}: it only builds a {@link VfxSpec} that {@code ctx.vfx().play} ships
 * to viewers. One cast = one one-shot spec (the jet is resolved instantly, see
 * {@link FireStreamCurve}): a jittered LINE of embers along the whole path, a CONE of fast embers
 * streaming out of the palm, a bright ribbon along the axis, an impact burst where it ends (when it
 * ended on something) and held heat at both ends. {@code charge} (0 to 1, clamped, NaN as 0) makes
 * the torrent wider, denser and brighter. The tracking variant's missile uses
 * {@code FireProjectileVfx} instead.
 */
public final class FireStreamVfx {

    private static final int LINE_LIFE_TICKS = 14;
    private static final int CONE_LIFE_TICKS = 12;
    private static final int RIBBON_LIFE_TICKS = 16;
    private static final int IMPACT_LIFE_TICKS = 14;
    /** Control points of the (straight) axis ribbon. */
    private static final int RIBBON_POINTS = 6;
    /** Jet particle density: embers per block of path at a tap / extra at full charge. */
    private static final float LINE_PER_BLOCK = 0.14f;
    private static final float LINE_PER_BLOCK_CHARGED = 0.1f;

    private FireStreamVfx() {}

    /**
     * @param muzzle  where the jet leaves the palm (world space)
     * @param end     where it ends (a block face, the last creature it struck, or max reach)
     * @param impact  whether it ended ON something: adds the burst there
     */
    public static VfxSpec beam(Vec3 muzzle, Vec3 end, VfxRamp ramp, float charge, boolean impact) {
        return build(muzzle, end, ramp, charge, impact, true);
    }

    /** The cast-time flare at the fist: carries the release clip start (the jet itself leaves on the strike beat). */
    public static VfxSpec cast(Vec3 muzzle, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        FireLook.windup(b, muzzle, ramp, 0.5f);
        return b.build();
    }

    /** One more pulse of the flowing jet (no opening flash, no impact burst): re-sent while a full torrent keeps flowing. */
    public static VfxSpec flow(Vec3 muzzle, Vec3 end, VfxRamp ramp, float charge) {
        return build(muzzle, end, ramp, charge, false, false);
    }

    private static VfxSpec build(Vec3 muzzle, Vec3 end, VfxRamp ramp, float charge, boolean impact, boolean opening) {
        float c = clamp(charge);
        Vec3 axis = end.subtract(muzzle);
        double length = axis.length();
        Vec3 dir = length > 1e-6 ? axis.scale(1.0 / length) : new Vec3(0, 0, 1);
        // Path density follows the path length; capped well under VfxSpec.MAX_BASE_COUNT.
        int lineCount = Math.min(120, Math.max(1, Math.round((float) length
                * (LINE_PER_BLOCK + LINE_PER_BLOCK_CHARGED * c))));

        VfxSpec.Builder b = VfxSpec.builder()
                // VFX engine: the jet as a volume - a churning cone of flame from the palm to the end of
                // the path, scrolling outward, wider and hotter when charged - and a flash at the palm.
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, muzzle).axis(dir).length((float) Math.max(0.1, Math.min(120.0, length)))
                        .radius(0.55f + c * 0.15f).lifetime(LINE_LIFE_TICKS).ramp(ramp).intensity(0.68f + c * 0.04f));
        if (opening) b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, muzzle).radius(0.6f + c * 0.5f).lifetime(4).ramp(ramp));
        b
                // The body of the jet: embers scattered along the whole path, wider when charged.
                .emitter(VfxSpec.Emitter.line(muzzle, end)
                        .radius(0.2f + c * 0.1f)
                        .count(lineCount)
                        .speed(0.02f)
                        .scale(1.8f + c * 0.3f) // few, large and flat (fight feel 1.7): a pulse every 4 t must not pile up at the target
                        .lifetime(LINE_LIFE_TICKS)
                        .ramp(ramp))
                // The pressure: a fast narrow cone streaming out of the palm along the jet.
                .emitter(VfxSpec.Emitter.cone(muzzle, dir, 4f + c * 2f)
                        .count(4 + Math.round(c * 6f))
                        .speed(0.5f + c * 0.4f)
                        .scale(1.4f + c * 0.2f)
                        .lifetime(CONE_LIFE_TICKS)
                        .ramp(ramp))
                .ribbon(new VfxSpec.Ribbon(
                        VfxSpec.Ribbon.arc(muzzle, end, 0.0, RIBBON_POINTS),
                        0.35f + c * 0.15f, RIBBON_LIFE_TICKS, ramp, 0.6f + c * 0.05f))
                .heat(muzzle, 0.4f + c * 0.4f);
        if (impact) {
            FireLook.impact(b, end, ramp, 0.3f + c * 0.5f, c > 0.6f);
            b.emitter(VfxSpec.Emitter.sphere(end, 0.15f)
                            .count(2 + Math.round(c * 3f))
                            .speed(0.05f)
                            .scale(1.6f + c * 0.6f)
                            .lifetime(IMPACT_LIFE_TICKS)
                            .ramp(ramp))
                    .heat(end, 0.3f + c * 0.4f);
        }
        return b.build();
    }

    /** The ribbon control points of {@link #beam}, exposed for tests: muzzle first, end last. */
    static List<Vec3> axisPoints(Vec3 muzzle, Vec3 end) {
        return VfxSpec.Ribbon.arc(muzzle, end, 0.0, RIBBON_POINTS);
    }

    private static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
