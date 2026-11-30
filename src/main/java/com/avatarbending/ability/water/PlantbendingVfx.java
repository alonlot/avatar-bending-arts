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

    /**
     * Seize, per tick while the target is bound: one vine from each seized plant to the target,
     * growing out over the first ticks, then a coil around the legs and torso.
     */
    public static VfxSpec bind(List<Vec3> plants, LivingEntity target, int age) {
        VfxSpec.Builder b = VfxSpec.builder();
        double grow = Math.min(1.0, (age + 1) / 6.0);
        double h = target.getBbHeight();
        double r = Math.max(0.35, target.getBbWidth() * 0.7);
        Vec3 base = target.position();
        int i = 0;
        for (Vec3 plant : plants) {
            if (i >= 8) break;
            double a = i * 2.4 + age * 0.05;
            Vec3 grip = base.add(Math.cos(a) * r, h * (0.2 + 0.08 * (i % 5)), Math.sin(a) * r);
            List<Vec3> line = VfxSpec.Ribbon.arc(plant, grip, 0.6 + 0.15 * (i % 3), 8);
            b.ribbon(new VfxSpec.Ribbon(truncate(line, grow), 0.13f, 6, VfxRamp.SWAMP, 1.5f));
            i++;
        }
        if (grow >= 1.0) {
            b.ribbon(new VfxSpec.Ribbon(HealingVfx.helix(base, r, 0.05, h * 0.75, age * 0.08, 2.2, 24),
                    0.16f, 6, VfxRamp.SWAMP, 1.6f));
            b.ribbon(new VfxSpec.Ribbon(HealingVfx.helix(base, r * 1.08, 0.1, h * 0.5, -age * 0.06 + 1.7, 1.6, 16),
                    0.12f, 6, VfxRamp.SWAMP, 1.3f));
        }
        b.emitter(VfxSpec.Emitter.sphere(base.add(0, h * 0.4, 0), (float) r).sprite(WaterVfx.SPRITE).ramp(VfxRamp.SWAMP)
                .count(2).lifetime(14).scale(0.8f).speed(0.01f).emissive(0f).build());
        return b.build();
    }

    /** Hold L: Huu's vine construct heaves itself up out of the ground. */
    public static VfxSpec rise(Vec3 at, double height) {
        VfxSpec.Builder b = VfxSpec.builder();
        for (int k = 0; k < 4; k++) {
            double phase = k * Math.PI / 2;
            b.ribbon(new VfxSpec.Ribbon(HealingVfx.helix(at, 0.9, 0, height, phase, 1.2, 16), 0.2f, 30,
                    VfxRamp.SWAMP, 1.6f));
        }
        b.emitter(VfxSpec.Emitter.cone(at, new Vec3(0, 1, 0), 30f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.SWAMP)
                .count(60).lifetime(24).scale(1.2f).speed(0.25f).emissive(0f).build());
        b.emitter(VfxSpec.Emitter.ring(at.add(0, 0.1, 0), new Vec3(0, 1, 0), 1.4f).sprite(WaterVfx.SPRITE)
                .ramp(VfxRamp.WATER).count(40).lifetime(16).scale(1f).speed(0.12f).emissive(0f).build());
        b.emitter(VfxSpec.Emitter.sphere(at.add(0, height * 0.5, 0), 1.2f).sprite(SPORES).ramp(VfxRamp.SWAMP)
                .count(30).lifetime(40).scale(1f).speed(0.02f).emissive(0f).build());
        return b.build();
    }

    /** Drain (R): water streams out of every withered plant into the bender's palms. */
    public static VfxSpec drain(List<Vec3> plants, Vec3[] hands) {
        VfxSpec.Builder b = VfxSpec.builder();
        int i = 0;
        for (Vec3 plant : plants) {
            if (i >= 12) break;
            Vec3 hand = hands[i % 2];
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(plant, hand, 0.8 + 0.2 * (i % 3), 10), 0.09f, 18,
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
