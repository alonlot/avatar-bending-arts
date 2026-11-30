package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Every particle Dust Cloud (earth spec #10) emits - the stamps and the cloud, the summoned storm,
 * the dust-stepping pillars - in ONE class so the VFX toolkit can re-skin it later.
 *
 * <p>P-14 says earth's particles are the actual block's crumbs and falling dust. That alone does
 * not make a cloud: falling dust is a fleck that drops and fades. Ruling (P-14 reading for this one
 * ability, whose subject IS dust): the body of the cloud and the storm is vanilla's coloured dust
 * particle ({@link DustParticleOptions}) at its largest size, tinted with the ground block's own map
 * colour (a little darkened: dust in the shade of its own cloud) - still "dust and grit" of the
 * actual block, no smoke, no custom sprite - with the block's own falling dust and crumbs through
 * it. Cost if wrong: swap {@link #puffs} for falling dust only.
 *
 * <p>Intent: the shimmy shakes a burst of grit out of the ground under each stamp, then the cloud
 * billows out and hangs as a dense, churning wall of the ground's colour; the storm is a tight
 * spinning ring of grit round the bender; dust-stepping is near silent - a puff where each thin
 * pillar leaves the ground and a little grit off its top under the foot.
 */
public final class DustCloudVfx {
    /** Coloured dust size: the largest vanilla allows. */
    static final float PUFF_SCALE = 4.0f;
    static final float SHADE = 0.82f;
    /** The cloud body: puff size (smaller and more of them reads as fine dust, not blotches) and points per tick. */
    static final float CLOUD_SCALE = 3.0f;
    static final int CLOUD_POINTS = 20;

    private DustCloudVfx() {}

    /** The dust particle tinted with {@code state}'s map colour (darkened by {@link #SHADE}). */
    static DustParticleOptions tint(ServerLevel level, BlockPos at, BlockState state, float scale) {
        int rgb = state.getMapColor(level, at).col;
        float r = ((rgb >> 16) & 0xFF) / 255f * SHADE;
        float g = ((rgb >> 8) & 0xFF) / 255f * SHADE;
        float b = (rgb & 0xFF) / 255f * SHADE;
        return new DustParticleOptions(new Vector3f(r, g, b), scale);
    }

    /** {@code count} big tinted puffs scattered (gaussian) by {@code spread} / {@code spreadY} round {@code at}. */
    static void puffs(ServerLevel level, Vec3 at, BlockState state, int count, double spread, double spreadY) {
        if (state.isAir()) return;
        level.sendParticles(tint(level, BlockPos.containing(at), state, PUFF_SCALE), at.x, at.y, at.z,
                EarthParticles.clamp(count), spread, spreadY, spread, 0.0);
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
        puffs(level, foot.add(0, 0.8, 0), dust, 40, radius * 0.4, 0.5);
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
        DustParticleOptions puff = tint(level, BlockPos.containing(foot), dust, CLOUD_SCALE);
        int points = Math.max(2, Math.round(CLOUD_POINTS * fade));
        for (int i = 0; i < points; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(r.nextDouble()) * radius;
            double y = Math.pow(r.nextDouble(), 1.4) * height;
            level.sendParticles(puff, foot.x + Math.cos(a) * d, foot.y + 0.2 + y, foot.z + Math.sin(a) * d,
                    4, 0.45, 0.35, 0.45, 0.0);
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
        BlockParticleOption fall = new BlockParticleOption(ParticleTypes.FALLING_DUST, grit);
        DustParticleOptions dust = tint(level, BlockPos.containing(feet), grit, 2.5f);
        double spin = tick * 0.55;
        int arms = 12;
        for (int i = 0; i < arms; i++) {
            double a = spin + i * (Math.PI * 2.0 / arms);
            double rr = radius * (0.6 + 0.35 * (((i * 5 + tick) % 7) / 6.0));
            double y = 0.1 + ((tick * 0.17 + i * 0.31) % 2.4);
            double x = feet.x + Math.cos(a) * rr;
            double z = feet.z + Math.sin(a) * rr;
            level.sendParticles(dust, x, feet.y + y, z, 3, 0.12, 0.25, 0.12, 0.0);
            // Tangent of the circle (counter-clockwise seen from above): grit flung along it.
            if ((tick + i) % 2 == 0) level.sendParticles(crumb, x, feet.y + y, z, 0, -Math.sin(a), 0.2, Math.cos(a), 0.35);
            if ((tick + i) % 4 == 0) level.sendParticles(fall, x, feet.y + y + 0.3, z, 1, 0.2, 0.2, 0.2, 0.0);
        }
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
