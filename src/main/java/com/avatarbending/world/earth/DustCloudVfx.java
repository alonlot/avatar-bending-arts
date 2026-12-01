package com.avatarbending.world.earth;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle Dust Cloud (earth spec #10) emits - the stamps and the cloud, the summoned storm,
 * the dust-stepping pillars - in ONE class so the VFX toolkit can re-skin it here.
 *
 * <p>Look (earth look pass): the body of the cloud and of the storm is the toolkit's soft SMOKE and
 * DUST sprites in the ground block's own colour ({@link EarthLook#cloudBody}, {@link EarthLook#billow},
 * {@link EarthLook#swirl}): big puffs that swell and thin out, so the cloud billows instead of
 * showing as a grainy curtain of points; the storm is a visible turning ring of dust round the bender
 * with a banded RING mesh. The block's own vanilla crumbs and falling dust stay (P-14).
 *
 * <p>Intent: the shimmy shakes a burst of grit out of the ground under each stamp, then the cloud
 * billows out and hangs as a dense, churning mass of the ground's colour; the storm is a tight
 * spinning ring of grit round the bender; dust-stepping is near silent - a puff where each thin
 * pillar leaves the ground and a little grit off its top under the foot.
 */
public final class DustCloudVfx {
    /** The cloud body: puff size (smaller and more of them reads as fine dust, not blotches) and points per tick. */
    static final int CLOUD_POINTS = 20;

    private DustCloudVfx() {}

    /** {@code count} soft smoke puffs of the block's dust colour round {@code at}, within about {@code spread}. */
    static void puffs(ServerLevel level, Vec3 at, BlockState state, int count, double spread, double spreadY) {
        if (state.isAir()) return;
        EarthLook.cloud(level, at, state, (float) Math.max(0.2, Math.max(spread, spreadY)), Math.max(1, count / 2));
    }

    // ---------------------------------------------------------------- dust cloud (L)

    /** One stamp of the shimmy: grit jumps out of the ground under the foot, a low ring of dust. */
    public static void stamp(ServerLevel level, Vec3 foot, BlockState ground) {
        EarthParticles.crumble(level, foot.add(0, 0.15, 0), ground, 14);
        EarthParticles.ring(level, foot.add(0, 0.05, 0), ground, 0.8, 10);
        puffs(level, foot.add(0, 0.4, 0), ground, 8, 0.6, 0.2);
    }

    /** The cloud billows out of the shaken ground: a wide ring and a burst of dust. */
    public static void billow(ServerLevel level, Vec3 foot, BlockState dust, double radius) {
        EarthParticles.ring(level, foot.add(0, 0.05, 0), dust, radius * 0.5, 14);
        EarthParticles.ring(level, foot.add(0, 0.05, 0), dust, radius * 0.9, 16);
        EarthLook.billow(level, foot, dust, (float) radius);
        EarthParticles.dust(level, foot.add(0, 1.5, 0), dust, 30, radius * 0.4);
    }

    /**
     * The standing cloud, every tick: tinted dust puffs at {@link #CLOUD_POINTS} random points
     * spread evenly through the whole cylinder (more of them low down, where the dust is
     * thickest), a little of the block's own falling dust, and grit kicked up at the rim.
     * {@code fade} (1..0) thins it out as the cloud settles.
     */
    public static void cloud(ServerLevel level, Vec3 foot, BlockState dust, double radius, double height,
                             int tick, float fade) {
        RandomSource r = level.getRandom();
        if ((tick & 1) == 0) {
            int points = Math.max(2, Math.round(CLOUD_POINTS * fade * 0.22f));
            EarthLook.cloudBody(level, foot, dust, radius, height, points, new java.util.Random(r.nextLong()));
        }
        if ((tick & 1) == 0) EarthParticles.dust(level, foot.add(0, height * 0.7, 0), dust, 3, radius * 0.4);
        if (tick % 3 == 0) {
            double a = r.nextDouble() * Math.PI * 2.0;
            Vec3 rim = foot.add(Math.cos(a) * radius * 0.85, 0.2, Math.sin(a) * radius * 0.85);
            EarthParticles.crumble(level, rim, dust, 6);
        }
    }

    /** The cloud has settled: a last fall of dust. */
    public static void settle(ServerLevel level, Vec3 foot, BlockState dust, double radius) {
        EarthParticles.dust(level, foot.add(0, 1.0, 0), dust, 30, radius * 0.5);
    }

    // ---------------------------------------------------------------- summon the storm (R)

    /** The storm is summoned: grit torn up all round the feet. */
    public static void stormRise(ServerLevel level, Vec3 feet, BlockState grit, double radius) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), grit, radius * 0.6, 14);
        EarthParticles.ring(level, feet.add(0, 0.05, 0), grit, radius, 16);
        EarthParticles.crumble(level, feet.add(0, 0.6, 0), grit, 24);
        puffs(level, feet.add(0, 1.0, 0), grit, 16, radius * 0.5, 0.5);
    }

    /**
     * The storm, every tick: a tight band of tinted dust spun round the bender on rotating helix arms
     * (radius 0.6 to 0.95 of the storm's reach, ankle to above the head; the body itself stays
     * clear), grit crumbs thrown off the arms, the block's own falling dust through it.
     */
    public static void storm(ServerLevel level, Vec3 feet, BlockState grit, double radius, int tick) {
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, grit);
        double spin = tick * 0.55;
        int arms = 8;
        for (int i = 0; i < arms; i++) {
            double a = spin + i * (Math.PI * 2.0 / arms);
            double rr = radius * (0.6 + 0.35 * (((i * 5 + tick) % 7) / 6.0));
            double y = 0.1 + ((tick * 0.17 + i * 0.31) % 2.4);
            double x = feet.x + Math.cos(a) * rr;
            double z = feet.z + Math.sin(a) * rr;
            // Tangent of the circle (counter-clockwise seen from above): grit flung along it.
            if ((tick + i) % 2 == 0) level.sendParticles(crumb, x, feet.y + y, z, 0, -Math.sin(a), 0.2, Math.cos(a), 0.35);
        }
        // The swirl itself: a visible ring of dust turning round the body, with a banded dust RING mesh.
        EarthLook.swirl(level, feet, grit, (float) (radius * 0.8), 2.4f, spin, tick % 6 == 0);
    }

    /** Grit abrading a creature that came into the storm. */
    public static void abrade(ServerLevel level, Vec3 body, BlockState grit) {
        EarthParticles.chips(level, body, grit, 10, 0.25);
        puffs(level, body, grit, 3, 0.3, 0.3);
    }

    // ---------------------------------------------------------------- dust-stepping (shift)

    /** A thin pillar leaves the ground under the next foot: a puff at its base. */
    public static void pillarRise(ServerLevel level, Vec3 base, BlockState state) {
        EarthParticles.dust(level, base.add(0, 0.1, 0), state, 5, 0.15);
        EarthParticles.crumble(level, base.add(0, 0.1, 0), state, 4);
    }

    /** The foot meets the top of the pillar: a little grit off it. */
    public static void footfall(ServerLevel level, Vec3 top, BlockState state) {
        EarthParticles.chips(level, top, state, 4, 0.1);
    }

    /** A pillar sinks back: grit falls off it. */
    public static void pillarSink(ServerLevel level, Vec3 top, BlockState state) {
        EarthParticles.dust(level, top, state, 3, 0.1);
    }
}
