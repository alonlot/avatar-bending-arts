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
 *   <li>{@link #vaultBurst}, {@link #brakePulse}, {@link #landingBurst}: the wall run's exit - a heavy jet off the
 *       top, foot-jet braking pulses on the way down, and a flare at touchdown.</li>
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

    /** One tick of a tap flight's exhaust: foot jets only. */
    public static VfxSpec exhaust(Vec3 at, Vec3 travel, VfxRamp ramp) {
        return exhaust(at, travel, ramp, false);
    }

    /**
     * One tick of the flight's exhaust at {@code at}, opposite to {@code travel} (a zero travel fires straight
     * down): one thick ribbon jet {@link #TRAIL_LENGTH} blocks long behind the feet (orange body, pale hot core),
     * jets from the fists too on a full hold ({@code fists}), and a little heat.
     */
    public static VfxSpec exhaust(Vec3 at, Vec3 travel, VfxRamp ramp, boolean fists) {
        return exhaust(at, travel, ramp, fists, 1f);
    }

    /** As above, with every jet's length and width scaled by {@code scale} (0..1: the coast fades the jets out). */
    public static VfxSpec exhaust(Vec3 at, Vec3 travel, VfxRamp ramp, boolean fists, float scale) {
        double len = travel.length();
        Vec3 axis = (Double.isFinite(len) && len > 1e-6) ? travel.scale(-1.0 / len) : DOWN;
        Vec3 fwd = axis.scale(-1);
        Vec3 side = new Vec3(-axis.z, 0, axis.x);
        side = side.lengthSqr() > 1e-6 ? side.normalize().scale(0.16) : new Vec3(0.16, 0, 0);
        Vec3 sole = at.add(0, 0.3, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        // The emitter comes first: it carries the exhaust direction. A few short-lived flames at the feet only.
        b.emitter(VfxSpec.Emitter.cone(sole, axis, 14f).count(3).speed(0.12f).scale(1.0f).lifetime(5).ramp(ramp));
        // One thick, continuous jet behind the feet: ribbons that start inside the body and run back
        // TRAIL_LENGTH blocks, so overlapping plays (one every 2 ticks) join into a single streak that
        // fades in about a third of a second, leaving nothing hanging in the air.
        boolean still = !(Double.isFinite(len) && len > 1e-6);
        float length = (still ? 2.5f : TRAIL_LENGTH) * scale;
        for (int k = 0; k < TRAIL_LAYERS.length; k++) {
            float[] layer = TRAIL_LAYERS[k]; // {length fraction, width, brightness}
            b.ribbon(new VfxSpec.Ribbon(trailPoints(sole, axis, length * layer[0]), layer[1] * scale,
                    TRAIL_LIFE_TICKS, ramp, layer[2]));
        }
        if (fists) {
            Vec3 hands = at.add(0, 0.5, 0).add(fwd.scale(1.1));
            for (int sign = -1; sign <= 1; sign += 2) {
                addJet(b, hands.add(side.scale(2.6 * sign)), axis, FLIGHT_FIST_JET_LENGTH * scale, 0.32f * scale, ramp);
            }
        }
        if (ramp == VfxRamp.BLUE_FIRE) addBlueClouds(b, sole, axis, scale);
        return b.heat(sole.add(axis.scale(0.8)), 0.4f).build();
    }

    /**
     * Blue fire's exhaust is not a thin cone: it puffs into bulbous cloud masses behind the jet, 1-2
     * blocks across with pale highlights (Azula's jets, final Agni Kai). Two soft cloud sprite emitters
     * (scale 1.5 and 2.4, 14 to 18 ticks, low speed) and two glowing orbs, every part in the blue ramp.
     */
    private static void addBlueClouds(VfxSpec.Builder b, Vec3 sole, Vec3 axis, float scale) {
        b.emitter(VfxSpec.Emitter.sphere(sole.add(axis.scale(1.4 * scale)), 0.45f)
                .count(2).speed(0.03f).scale(2.4f).lifetime(18).turbulence(0.05f).ramp(VfxRamp.BLUE_FIRE));
        b.emitter(VfxSpec.Emitter.sphere(sole.add(axis.scale(3.0 * scale)), 0.6f)
                .count(2).speed(0.02f).scale(1.5f).lifetime(14).turbulence(0.05f).ramp(VfxRamp.BLUE_FIRE));
        b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, sole.add(axis.scale(1.6 * scale))).radius(0.75f * scale)
                .lifetime(8).ramp(VfxRamp.BLUE_FIRE).intensity(0.9f));
        b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, sole.add(axis.scale(3.4 * scale))).radius(0.55f * scale)
                .lifetime(8).ramp(VfxRamp.BLUE_FIRE).intensity(0.7f));
    }

    /** Length of the flight's jet trail behind the feet, blocks. */
    public static final float TRAIL_LENGTH = 7f;
    /** Ticks a trail ribbon lives. */
    static final int TRAIL_LIFE_TICKS = 6;
    /** Control points per trail ribbon. */
    static final int TRAIL_POINTS = 6;
    /** How far ahead of the soles a trail ribbon starts (inside the body: the ribbon tapers to nothing there). */
    static final double TRAIL_LEAD = 0.7;
    /** Trail layers, {length fraction, width in blocks, brightness}: a long orange body over shorter, hotter cores. */
    static final float[][] TRAIL_LAYERS = {{1f, 1.0f, 0.8f}, {0.6f, 0.85f, 1.0f}, {0.3f, 0.6f, 1.4f}};

    /** Control points of a trail ribbon: from the far end of the trail to just ahead of {@code sole}. */
    static java.util.List<Vec3> trailPoints(Vec3 sole, Vec3 axis, float length) {
        java.util.List<Vec3> pts = new java.util.ArrayList<>(TRAIL_POINTS);
        Vec3 start = sole.subtract(axis.scale(TRAIL_LEAD));
        Vec3 end = sole.add(axis.scale(length));
        for (int i = 0; i < TRAIL_POINTS; i++) {
            pts.add(end.add(start.subtract(end).scale(i / (double) (TRAIL_POINTS - 1))));
        }
        return pts;
    }

    /** One flame jet: an orange shell cone with a pale, hot core cone inside it. */
    private static void addJet(VfxSpec.Builder b, Vec3 from, Vec3 axis, float length, float radius, VfxRamp ramp) {
        b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, from).axis(axis).length(length).radius(radius)
                .lifetime(3).ramp(ramp).intensity(1.3f));
        b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, from).axis(axis).length(length * 0.7f).radius(radius * 0.42f)
                .lifetime(3).ramp(ramp).intensity(2.4f));
    }

    /** Length of each flight foot jet, in blocks. */
    public static final float FLIGHT_JET_LENGTH = 1.9f;
    /** Length of each fist jet on a full-hold flight. */
    public static final float FLIGHT_FIST_JET_LENGTH = 1.5f;
    /** Length of the downward flame cone of an Air Walk step. */
    public static final float STEP_JET_LENGTH = 1.3f;

    /** A jet step under the foot at {@code feet}: a cone of flame 1.3 blocks long straight down, a flash and a ring. */
    public static VfxSpec step(Vec3 feet, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        Vec3 sole = feet.add(0, 0.15, 0);
        // The emitter comes first: it carries the burst direction.
        b.emitter(VfxSpec.Emitter.cone(sole, DOWN, 30f).radius(0.15f).count(18).speed(0.22f).scale(1.2f)
                .lifetime(12).ramp(ramp));
        b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, sole).axis(DOWN).length(STEP_JET_LENGTH).radius(0.75f)
                .lifetime(5).ramp(ramp).intensity(1.3f)); // the orange cone
        b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, sole).axis(DOWN).length(STEP_JET_LENGTH * 0.75f).radius(0.3f)
                .lifetime(5).ramp(ramp).intensity(2.4f)); // the pale core
        return b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet).axis(UP).radius(1.6f).length(0.5f).lifetime(7)
                        .ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, sole).radius(0.7f).lifetime(3).ramp(ramp))
                .heat(feet, 0.4f)
                .build();
    }

    /**
     * The wall run's jets from the feet at {@code feet}, running up a wall whose inward direction is
     * {@code (wallDx, wallDz)}: one jet per foot, each a pale hot core inside an orange shell, 1.5 blocks long,
     * thrown down and back off the wall, plus a short heat trail streaking down the path just climbed.
     */
    public static VfxSpec wallBurst(Vec3 feet, double wallDx, double wallDz, VfxRamp ramp) {
        Vec3 axis = new Vec3(-0.4 * wallDx, -1.0, -0.4 * wallDz);
        Vec3 side = new Vec3(-wallDz, 0, wallDx).scale(0.16); // one foot each side of the body line
        Vec3 sole = feet.add(0, 0.2, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 foot = sole.add(side.scale(sign));
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, foot).axis(axis).length(WALL_JET_LENGTH).radius(0.4f)
                    .lifetime(3).ramp(ramp).intensity(1.3f)); // the orange shell
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, foot).axis(axis).length(WALL_JET_LENGTH * 0.7f).radius(0.17f)
                    .lifetime(3).ramp(ramp).intensity(2.4f)); // the pale, hot core
        }
        return b.emitter(VfxSpec.Emitter.cone(sole, axis, 24f)
                        .count(8)
                        .speed(0.24f)
                        .scale(1.1f)
                        .lifetime(12)
                        .ramp(ramp))
                .emitter(VfxSpec.Emitter.line(sole, sole.add(0, 1.8, 0)).count(5).speed(0.02f).scale(0.8f)
                        .lifetime(14).ramp(ramp)) // the heat trail along the wall below the runner
                .heat(sole.add(0, 0.1, 0), 0.5f)
                .build();
    }

    /**
     * The jet burst from the feet as the runner vaults off the top of the wall: both feet fire a long, fat
     * jet down and back off the wall, with a flash and a heavy flame cone.
     */
    public static VfxSpec vaultBurst(Vec3 feet, double wallDx, double wallDz, VfxRamp ramp) {
        Vec3 axis = new Vec3(-0.5 * wallDx, -1.0, -0.5 * wallDz);
        Vec3 side = new Vec3(-wallDz, 0, wallDx).scale(0.16);
        Vec3 sole = feet.add(0, 0.2, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 foot = sole.add(side.scale(sign));
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, foot).axis(axis).length(2.6f).radius(0.6f)
                    .lifetime(7).ramp(ramp).intensity(1.5f));
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, foot).axis(axis).length(1.9f).radius(0.24f)
                    .lifetime(7).ramp(ramp).intensity(2.6f));
        }
        return b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, sole).radius(1.1f).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(sole, axis, 28f).count(22).speed(0.3f).scale(1.3f)
                        .lifetime(16).ramp(ramp))
                .heat(sole, 0.7f)
                .build();
    }

    /** One braking pulse of the descent: both feet fire a short jet straight down. */
    public static VfxSpec brakePulse(Vec3 feet, VfxRamp ramp) {
        VfxSpec.Builder b = VfxSpec.builder();
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 foot = feet.add(0.16 * sign, 0.2, 0);
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, foot).axis(DOWN).length(1.4f).radius(0.34f)
                    .lifetime(4).ramp(ramp).intensity(1.4f));
            b.mesh(VfxSpec.Mesh.of(MeshKind.CONE, foot).axis(DOWN).length(1.0f).radius(0.14f)
                    .lifetime(4).ramp(ramp).intensity(2.4f));
        }
        return b.emitter(VfxSpec.Emitter.cone(feet.add(0, 0.2, 0), DOWN, 24f).count(7).speed(0.2f).scale(1.0f)
                        .lifetime(10).ramp(ramp))
                .heat(feet, 0.3f)
                .build();
    }

    /** The landing burst at the feet at {@code feet}: a flare ring along the ground and flame thrown up and out. */
    public static VfxSpec landingBurst(Vec3 feet, VfxRamp ramp) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.05, 0)).axis(UP).radius(2.2f).length(0.6f)
                        .lifetime(8).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, feet.add(0, 0.2, 0)).radius(1.2f).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 1.0f).count(18).speed(0.2f).scale(1.2f)
                        .lifetime(14).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(feet.add(0, 0.1, 0), UP, 55f).count(16).speed(0.22f).scale(1.2f)
                        .lifetime(14).ramp(ramp))
                .heat(feet.add(0, 0.2, 0), 0.6f)
                .build();
    }

    /** Length of each wall-run foot jet, in blocks. */
    public static final float WALL_JET_LENGTH = 1.5f;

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
