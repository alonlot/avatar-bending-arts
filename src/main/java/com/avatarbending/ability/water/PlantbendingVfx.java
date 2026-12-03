package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Every Plantbending (#15) visual in one place: swamp-green vines ({@link VfxRamp#SWAMP}) as thick
 * ribbons, water drawn out of plants on the {@link VfxRamp#WATER} ramp, and real leaf / dirt debris
 * (vanilla block particles of the plants involved). Foggy Swamp style: the vines snap straight to
 * the target and coil, rigid rather than flowing.
 */
public final class PlantbendingVfx {
    /** Vanilla spore-blossom drift: green motes hanging around a living plant construct. */
    static final ResourceLocation SPORES = new ResourceLocation("minecraft", "spore_blossom_air");
    /** Vanilla villager-happy sparkle: a crop that just grew. */
    static final ResourceLocation GROWTH = new ResourceLocation("minecraft", "happy_villager");

    private PlantbendingVfx() {}

    /** Vine strand colour: dark matte moss, no glow (brightness at most 1.0). */
    static final float VINE_BRIGHTNESS = 0.9f;
    /** Ticks the coils take to climb from the feet to the shoulders (about 1 s). */
    static final double COIL_TICKS = 20.0;

    /**
     * Seize, per tick while the target is bound: dark vines grow UP out of the ground under the target
     * and coil from the legs to the shoulders in about a second, a few more run in from the nearest plants.
     */
    public static VfxSpec bind(List<Vec3> plants, LivingEntity target, int age) {
        VfxSpec.Builder b = VfxSpec.builder();
        double grow = Math.min(1.0, (age + 1) / COIL_TICKS);
        double h = target.getBbHeight();
        double r = Math.max(0.4, target.getBbWidth() * 0.75);
        Vec3 base = target.position();
        double top = h * 0.92 * grow;
        // Four thick strands (0.25 block) spiralling up, 90 degrees apart, climbing together.
        for (int k = 0; k < 4; k++) {
            double phase = k * Math.PI / 2 + age * 0.02;
            b.ribbon(new VfxSpec.Ribbon(HealingVfx.helix(base, r, -0.1, top, phase, 2.0 * grow + 0.3, 20),
                    0.25f, 6, VfxRamp.SWAMP, VINE_BRIGHTNESS));
        }
        // Two fine counter-coils (0.15 block) binding the thick ones together.
        for (int k = 0; k < 2; k++) {
            b.ribbon(new VfxSpec.Ribbon(HealingVfx.helix(base, r * 1.12, -0.05, top * 0.9, -k * Math.PI + 0.8, 1.6 * grow + 0.3, 16),
                    0.15f, 6, VfxRamp.SWAMP, VINE_BRIGHTNESS));
        }
        // A few vines run in from the nearest plants and fasten at the legs.
        int i = 0;
        for (Vec3 plant : plants) {
            if (i >= 3) break;
            double a = i * 2.4 + 0.7;
            Vec3 grip = base.add(Math.cos(a) * r, h * (0.2 + 0.1 * i), Math.sin(a) * r);
            List<Vec3> line = VfxSpec.Ribbon.arc(plant, grip, 0.3 + 0.1 * i, 8);
            b.ribbon(new VfxSpec.Ribbon(truncate(line, grow), 0.22f, 6, VfxRamp.SWAMP, VINE_BRIGHTNESS));
            i++;
        }
        // Dirt and leaf kicked up where the vines break out of the ground.
        b.emitter(VfxSpec.Emitter.ring(base.add(0, 0.1, 0), new Vec3(0, 1, 0), (float) r).sprite(WaterVfx.SPRITE)
                .ramp(VfxRamp.SWAMP).count(age < 12 ? 6 : 2).lifetime(16).scale(0.9f).speed(0.04f).emissive(0f).build());
        return b.build();
    }

    /** Hold L: Huu's vine construct heaves itself up out of the ground with a splash of mud and water. */
    public static VfxSpec rise(Vec3 at, double height) {
        VfxSpec.Builder b = VfxSpec.builder();
        // Dark thick strands (0.3 block) writhing up the whole body: no glow.
        for (int k = 0; k < 5; k++) {
            double phase = k * Math.PI * 2 / 5;
            b.ribbon(new VfxSpec.Ribbon(HealingVfx.helix(at, 1.0 + 0.1 * (k % 2), 0, height * 0.9, phase, 1.6, 24),
                    0.3f, 30, VfxRamp.SWAMP, VINE_BRIGHTNESS));
        }
        b.emitter(VfxSpec.Emitter.cone(at, new Vec3(0, 1, 0), 30f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.SWAMP)
                .count(90).lifetime(26).scale(1.3f).speed(0.3f).emissive(0f).build());
        // Splash burst ring (water) and mud / debris ring (dark) at the base.
        b.emitter(VfxSpec.Emitter.ring(at.add(0, 0.1, 0), new Vec3(0, 1, 0), 2.2f).sprite(WaterVfx.SPRITE)
                .ramp(VfxRamp.WATER).count(90).lifetime(18).scale(1.1f).speed(0.22f).emissive(0f).build());
        b.emitter(VfxSpec.Emitter.ring(at.add(0, 0.2, 0), new Vec3(0, 1, 0), 1.6f).sprite(WaterVfx.SPRITE)
                .ramp(VfxRamp.SWAMP).count(80).lifetime(22).scale(1.4f).speed(0.16f).emissive(0f).build());
        b.emitter(VfxSpec.Emitter.sphere(at.add(0, height * 0.5, 0), 1.6f).sprite(SPORES).ramp(VfxRamp.SWAMP)
                .count(30).lifetime(40).scale(1f).speed(0.02f).emissive(0f).build());
        return b.build();
    }

    /** The gathering ring lasts half a second (ticks) and is drawn as this many snapshots, two ticks apart. */
    public static final int RING_TICKS = 10;
    public static final int RING_FRAMES = 5;
    /** Ring band height above the bender's feet: it spans 0.4 to 0.8 block (shin to knee). */
    public static final double RING_Y_LOW = 0.4, RING_Y_HIGH = 0.8;
    /** Ring radius when it has gathered at the hands. */
    public static final double RING_END_RADIUS = 0.4;
    /** Width of the plant-to-hand arcs. */
    public static final float DRAIN_ARC_WIDTH = 0.2f;

    /** Radius of the drain ring at snapshot {@code frame} (0..RING_FRAMES-1): starts at {@code radius}, contracts to the hands. */
    public static double ringRadius(double radius, int frame) {
        double t = Math.min(1.0, Math.max(0.0, frame / (double) (RING_FRAMES - 1)));
        return radius + (RING_END_RADIUS - radius) * t;
    }

    /** Points of a horizontal circle of {@code r} round {@code centre} at height {@code y} above it. */
    static List<Vec3> circle(Vec3 centre, double r, double y, int points) {
        List<Vec3> out = new ArrayList<>(points + 1);
        for (int i = 0; i <= points; i++) {
            double a = Math.PI * 2 * i / points;
            out.add(centre.add(Math.cos(a) * r, y, Math.sin(a) * r));
        }
        return out;
    }

    /**
     * One snapshot of the water band that seeps out of the plants round the bender (deep blue body, white
     * highlight line) and contracts inward to the hands: a thick 0.4 block band at 0.6 block height and a
     * thin bright line along its upper edge (0.8).
     */
    public static VfxSpec drainRing(Vec3 feet, double radius, int frame) {
        double r = ringRadius(radius, frame);
        int life = RING_TICKS / (RING_FRAMES - 1);
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(circle(feet, r, (RING_Y_LOW + RING_Y_HIGH) / 2, 48), 0.4f, life + 1,
                        VfxRamp.WATER, 0.9f))
                .ribbon(new VfxSpec.Ribbon(circle(feet, r, RING_Y_HIGH, 48), 0.07f, life + 1, VfxRamp.WATER, 2.2f))
                .build();
    }

    /** Drain (R): water streams out of every withered plant into the bender's palms. */
    public static VfxSpec drain(List<Vec3> plants, Vec3[] hands) {
        VfxSpec.Builder b = VfxSpec.builder();
        int i = 0;
        for (Vec3 plant : plants) {
            if (i >= 12) break;
            Vec3 hand = hands[i % 2];
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(plant, hand, 0.8 + 0.2 * (i % 3), 10), DRAIN_ARC_WIDTH, 18,
                    VfxRamp.WATER, 1.2f));
            b.emitter(VfxSpec.Emitter.line(plant, hand).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER)
                    .count(10).lifetime(14).scale(0.7f).speed(0.02f).emissive(0f).build());
            i++;
        }
        for (Vec3 hand : hands) {
            b.emitter(VfxSpec.Emitter.sphere(hand, 0.3f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER)
                    .count(16).lifetime(18).scale(1f).speed(0.03f).emissive(0f).build());
        }
        return b.build();
    }

    /** Shift: the water inside a potion or stew leaves the container and gathers at the palm. */
    public static VfxSpec liquid(Vec3 container, Vec3 mass) {
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(container, mass, 0.4, 8), 0.12f, 14, VfxRamp.WATER, 1.2f))
                .emitter(VfxSpec.Emitter.line(container, mass).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER)
                        .count(16).lifetime(12).scale(0.8f).speed(0.02f).emissive(0f).build())
                .emitter(VfxSpec.Emitter.sphere(mass, 0.35f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER)
                        .count(20).lifetime(14).scale(1f).speed(0.05f).emissive(0f).build())
                .build();
    }

    /** A crop seize made grow: green sparkles over it. */
    public static VfxSpec growth(List<Vec3> crops) {
        VfxSpec.Builder b = VfxSpec.builder();
        int i = 0;
        for (Vec3 c : crops) {
            if (i++ >= 8) break;
            b.emitter(VfxSpec.Emitter.sphere(c, 0.4f).sprite(GROWTH).ramp(VfxRamp.SWAMP).count(6).lifetime(20)
                    .scale(1f).speed(0.02f).emissive(0f).build());
        }
        return b.build();
    }

    /**
     * Real debris of the plant itself (leaves, grass, vines): vanilla block particles sent straight
     * to the clients. Not a VfxSpec part - the engine has no block-particle emitter yet.
     */
    public static void debris(ServerLevel level, Vec3 at, BlockState plant, int count, double spread) {
        BlockState state = plant.isAir() ? Blocks.OAK_LEAVES.defaultBlockState() : plant;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z,
                count, spread, spread, spread, 0.05);
    }

    /** Debris of whatever plant stands at {@code pos} now. */
    public static void debrisAt(ServerLevel level, BlockPos pos, int count) {
        debris(level, Vec3.atCenterOf(pos), level.getBlockState(pos), count, 0.3);
    }

    /** The first {@code fraction} of a polyline, cut at a point between two vertices. */
    static List<Vec3> truncate(List<Vec3> line, double fraction) {
        if (fraction >= 1.0 || line.size() < 2) return line;
        double f = Math.max(0.05, fraction) * (line.size() - 1);
        int whole = (int) Math.floor(f);
        List<Vec3> out = new ArrayList<>(line.subList(0, whole + 1));
        if (whole + 1 < line.size()) {
            Vec3 a = line.get(whole), c = line.get(whole + 1);
            out.add(a.add(c.subtract(a).scale(f - whole)));
        }
        if (out.size() < 2) out.add(line.get(1));
        return out;
    }
}
