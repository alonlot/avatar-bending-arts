package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Every water effect as a Plan 1D generic {@link VfxSpec} (ruling R-VFX): data, never GL. This is
 * the ONLY class that constructs VfxSpec parts for water - the three private factories at the
 * bottom (rows E11/E12) - so a change in the engine's constructor shapes is a three-method edit.
 * Sprite is always {@link #SPRITE}; colour always comes from a water {@link VfxRamp}. The record
 * constructors throw on out-of-range values, so every public builder clamps first.
 */
public final class WaterVfx {
    public static final ResourceLocation SPRITE = new ResourceLocation(AvatarBending.MODID, "water_drop");
    public static final ResourceLocation CONSTRUCT_EFFECT = new ResourceLocation(AvatarBending.MODID, "water_construct");
    /** Server-side base count cap per emitter; the client scales by quality (1B Amendment B). */
    public static final int MAX_BASE_COUNT = 64;

    private static final float MAX_SCALE = 8f;
    /** VfxSpec.Emitter's radius bound. */
    public static final float MAX_RADIUS = 1024f;
    private static final float MAX_RIBBON_WIDTH = 16f;
    /** Control points per stream ribbon: enough for a visible arc (the engine caps at 64). */
    private static final int STREAM_POINTS = 6;

    private WaterVfx() {}

    public static VfxRamp ramp(WaterPhase phase) {
        return switch (phase) {
            case LIQUID -> VfxRamp.WATER;
            case ICE -> VfxRamp.ICE;
            case VAPOR -> VfxRamp.VAPOR;
        };
    }

    /** A bent stream from hand to target: droplets along the line and a curved ribbon (Amendment D). */
    public static VfxSpec stream(Vec3 from, Vec3 to, WaterPhase phase, float scale) {
        float s = clampScale(scale);
        return compose(
                List.of(emitter(EmitterShape.LINE, from, to.subtract(from), 0.15f * s, 0f,
                        (int) (10 + 14 * s), 14, 0.9f * s, 0.04f, ramp(phase))),
                List.of(ribbon(VfxSpec.Ribbon.arc(from, to, 0.35 * s, STREAM_POINTS), 0.35f * s, 8, ramp(phase))));
    }

    /** Splash, shatter or puff at a point. */
    public static VfxSpec burst(Vec3 at, WaterPhase phase, int count, double radius) {
        return compose(List.of(emitter(EmitterShape.SPHERE, at, Vec3.ZERO, clampRadius(radius), 0f,
                count, 16, 1.0f, 0.12f, ramp(phase))), List.of());
    }

    /** Ice breath / steam: a cone from the mouth. Small origin jitter; the spread is the half angle. */
    public static VfxSpec cone(Vec3 apex, Vec3 direction, double range, double halfAngleDegrees, WaterPhase phase) {
        Vec3 axis = direction.lengthSqr() < 1e-12 || !Double.isFinite(direction.lengthSqr())
                ? new Vec3(0, 0, 1) : direction.normalize();
        axis = axis.scale(clampRadius(range));
        float half = Double.isNaN(halfAngleDegrees) ? 0f : (float) Math.max(0, Math.min(180, halfAngleDegrees));
        return compose(List.of(emitter(EmitterShape.CONE, apex, axis, 0.1f, half, 40, 18, 1.2f, 0.25f,
                ramp(phase))), List.of());
    }

    /** Horizontal ring: water rings, sphere shield equator, maelstrom surface. */
    public static VfxSpec ring(Vec3 center, double radius, WaterPhase phase) {
        float r = clampRadius(radius);
        return compose(List.of(emitter(EmitterShape.RING, center, new Vec3(0, 1, 0), r, 0f,
                (int) (12 + 6 * r), 10, 0.8f, 0.02f, ramp(phase))), List.of());
    }

    /** Healing's silvery-blue glow around a body. */
    public static VfxSpec glow(Vec3 center, double radius) {
        return compose(List.of(emitter(EmitterShape.SPHERE, center, Vec3.ZERO, clampRadius(radius), 0f,
                24, 24, 0.8f, 0.03f, VfxRamp.HEALING)), List.of());
    }

    /** Bloodbending: a small dark-red pulse on the victim. */
    public static VfxSpec blood(Vec3 center) {
        return compose(List.of(emitter(EmitterShape.SPHERE, center, Vec3.ZERO, 0.5f, 0f, 10, 12,
                0.6f, 0.02f, VfxRamp.BLOOD)), List.of());
    }

    /**
     * Sustained-effect sink anchored on a NON-construct entity (e.g. a bent mob). Constructs use
     * their own {@code vfx()} (1D's {@code BendingConstruct}), which already carries the owner.
     */
    public static VfxEmitter emitterFor(Entity anchor, @Nullable ServerPlayer owner) {
        return ServerVfxEmitter.forEntity(anchor, owner, CONSTRUCT_EFFECT);
    }

    /** The engine's radius range is [0, 1024]; NaN or negative becomes 0, +infinity the cap. */
    static float clampRadius(double radius) {
        if (Double.isNaN(radius)) return 0f;
        return (float) Math.max(0, Math.min(MAX_RADIUS, radius));
    }

    private static float clampScale(float scale) {
        return Float.isFinite(scale) ? Math.max(0f, Math.min(MAX_SCALE, scale)) : 1f;
    }

    // ------------------------------------------------ the only engine-shape-dependent code (E11)

    private static VfxSpec.Emitter emitter(EmitterShape shape, Vec3 origin, Vec3 axis, float radius,
                                           float halfAngleDegrees, int baseCount, int lifetimeTicks, float scale,
                                           float speed, VfxRamp ramp) {
        // emissive 0: water is lit by the world, it is not a light source.
        return new VfxSpec.Emitter(shape, origin, axis, radius, halfAngleDegrees, SPRITE,
                Math.max(1, Math.min(MAX_BASE_COUNT, baseCount)), lifetimeTicks, scale, speed, 0.02f, ramp, 0f);
    }

    private static VfxSpec.Ribbon ribbon(List<Vec3> points, float width, int lifetimeTicks, VfxRamp ramp) {
        return new VfxSpec.Ribbon(points, Math.min(MAX_RIBBON_WIDTH, width), lifetimeTicks, ramp, 0.8f);
    }

    private static VfxSpec compose(List<VfxSpec.Emitter> emitters, List<VfxSpec.Ribbon> ribbons) {
        return new VfxSpec(emitters, ribbons, List.of());
    }
}
