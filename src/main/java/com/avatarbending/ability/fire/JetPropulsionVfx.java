package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * The look of Jet Propulsion as {@link VfxSpec} data (VFX seam, ruling R-C): builds specs only,
 * nothing here touches a renderer or the client.
 *
 * <ul>
 *   <li>{@link #liftoff}: the primary's cast-time burst - a cone of flame fired DOWN from the feet
 *       (pose ref FA-6: "jets below") and a ring of fire on the ground.</li>
 *   <li>{@link #exhaust}: one flight tick's jet, a small cone thrown out opposite to the travel
 *       direction (construct emitter).</li>
 *   <li>{@link #step}: a jet step of the Air Walk, a quick flame burst under the foot.</li>
 *   <li>{@link #wallBurst}: the Wall Run's jets, fired down and back off the wall from the feet.</li>
 *   <li>{@link #fizzle}: a puff of smoke for a cast that had nothing to do (no wall, no fuel).</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class JetPropulsionVfx {

    private static final ResourceLocation LARGE_SMOKE = new ResourceLocation("minecraft", "large_smoke");
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 DOWN = new Vec3(0, -1, 0);

    private JetPropulsionVfx() {}

    /** The takeoff at {@code feet}. */
    public static VfxSpec liftoff(Vec3 feet, VfxRamp ramp) {
        return VfxSpec.builder()
                // VFX engine: two jets roaring down from the feet, a blast ring on the ground, a jolt.
                .mesh(jet(feet.add(0.16, 0.15, 0), DOWN, 2.2f, 0.45f, 6, ramp))
                .mesh(jet(feet.add(-0.16, 0.15, 0), DOWN, 2.2f, 0.45f, 6, ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.05, 0)).axis(UP).radius(2.6f).length(0.7f)
                        .lifetime(9).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, feet.add(0, 0.2, 0)).radius(1.2f).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 1.4f).sprite(VfxSprite.SMOKE.id())
                        .count(8).speed(0.08f).scale(1.2f).lifetime(32).ramp(VfxRamp.SMOKE).emissive(0f))
                .shake(feet, 0.18f, 10f)
                .emitter(VfxSpec.Emitter.cone(feet.add(0, 0.2, 0), DOWN, 22f)
                        .count(26)
                        .speed(0.3f)
                        .scale(1.2f)
                        .lifetime(14)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 1.0f)
                        .count(14)
                        .speed(0.14f)
                        .scale(1.0f)
                        .lifetime(12)
                        .ramp(ramp))
                .heat(feet.add(0, 0.3, 0), 0.7f)
                .build();
    }

    /** One tick of the flight's exhaust at {@code at}, opposite to {@code travel} (a zero travel fires straight down). */
    public static VfxSpec exhaust(Vec3 at, Vec3 travel, VfxRamp ramp) {
        double len = travel.length();
        Vec3 axis = (Double.isFinite(len) && len > 1e-6) ? travel.scale(-1.0 / len) : DOWN;
        return VfxSpec.builder()
                // Two short-lived flame jets from the feet, opposite the travel (re-sent every 2 ticks).
                .mesh(jet(at.add(0.16, 0.25, 0), axis, 1.7f, 0.38f, 3, ramp))
                .mesh(jet(at.add(-0.16, 0.25, 0), axis, 1.7f, 0.38f, 3, ramp))
                .emitter(VfxSpec.Emitter.cone(at.add(0, 0.3, 0), axis, 18f)
                        .count(4)
                        .speed(0.2f)
                        .scale(1.0f)
                        .lifetime(10)
                        .ramp(ramp))
                .heat(at, 0.25f)
                .build();
    }

    /** A jet step under the foot at {@code feet}. */
    public static VfxSpec step(Vec3 feet, VfxRamp ramp) {
        return VfxSpec.builder()
                // A burst under the foot to stand on: a jet, a flash and a puff ring.
                .mesh(jet(feet.add(0, 0.1, 0), DOWN, 1.2f, 0.4f, 4, ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet).axis(UP).radius(1.2f).length(0.4f).lifetime(6)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(feet.add(0, 0.1, 0), DOWN, 32f)
                        .radius(0.15f)
                        .count(12)
                        .speed(0.18f)
                        .scale(0.9f)
                        .lifetime(10)
                        .ramp(ramp))
                .heat(feet, 0.3f)
                .build();
    }

    /** The wall run's jets from the feet at {@code feet}, running up a wall whose inward direction is {@code (wallDx, wallDz)}. */
    public static VfxSpec wallBurst(Vec3 feet, double wallDx, double wallDz, VfxRamp ramp) {
        Vec3 axis = new Vec3(-0.4 * wallDx, -1.0, -0.4 * wallDz);
        return VfxSpec.builder()
                .mesh(jet(feet.add(0, 0.2, 0), axis, 1.5f, 0.45f, 4, ramp))
                .emitter(VfxSpec.Emitter.cone(feet.add(0, 0.2, 0), axis, 24f)
                        .count(14)
                        .speed(0.22f)
                        .scale(1.0f)
                        .lifetime(12)
                        .ramp(ramp))
                .heat(feet.add(0, 0.3, 0), 0.4f)
                .build();
    }

    /** A puff of smoke at {@code at}: the cast had nothing to do. */
    public static VfxSpec fizzle(Vec3 at, VfxRamp ramp) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f)
                        .sprite(VfxSprite.SMOKE.id())
                        .count(6)
                        .speed(0.03f)
                        .lifetime(26)
                        .ramp(VfxRamp.SMOKE)
                        .emissive(0f))
                .build();
    }

    /** A flame jet: a cone mesh from {@code at} along {@code dir}. */
    private static VfxSpec.Mesh jet(Vec3 at, Vec3 dir, float length, float radius, int life, VfxRamp ramp) {
        return VfxSpec.Mesh.of(MeshKind.CONE, at).axis(dir).length(length).radius(radius).lifetime(life).ramp(ramp)
                .intensity(1.2f).build();
    }
}
