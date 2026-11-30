package com.avatarbending.world.earth;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * P-14: earth's particles are vanilla block crumbs and falling dust of the ACTUAL block (earth
 * spec 2: "particles are reduced to a supporting role - dust plumes, grit, chips"). These are the
 * primitives; what an ability does with them lives in that ability's own VFX class (e.g.
 * {@code EarthFistsVfx}, {@code EarthConstructVfx}) so a later VFX toolkit can re-skin each one in
 * one place. Counts are capped per call ({@link #MAX_PER_CALL}) and ring points per ring
 * ({@link #MAX_RING_POINTS}), so a busy fight stays light.
 */
public final class EarthParticles {
    public static final int MAX_PER_CALL = 40;
    public static final int MAX_RING_POINTS = 16;

    private EarthParticles() {}

    /** A burst of block crumbs (grit) of {@code state} around {@code at}. */
    public static void crumble(ServerLevel level, Vec3 at, BlockState state, int count) {
        if (state.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                at.x, at.y, at.z, clamp(count), 0.3, 0.3, 0.3, 0.1);
    }

    /** Falling dust of {@code state} spread horizontally by {@code spread} around {@code at}. */
    public static void dust(ServerLevel level, Vec3 at, BlockState state, int count, double spread) {
        if (state.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, state),
                at.x, at.y, at.z, clamp(count), spread, 0.2, spread, 0.02);
    }

    /**
     * Debris chips: crumbs thrown out of a tight point at {@code speed} (vanilla gives each one a
     * random direction scaled by the speed). Used where rock hits rock.
     */
    public static void chips(ServerLevel level, Vec3 at, BlockState state, int count, double speed) {
        if (state.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                at.x, at.y, at.z, clamp(count), 0.08, 0.08, 0.08, Math.max(0.0, Math.min(speed, 0.6)));
    }

    /**
     * A flat ring of crumbs and dust on the ground: {@code points} puffs evenly spaced on a circle
     * of {@code radius} around {@code centre} (the dust ring where rock tears out of the ground or
     * slams into it).
     */
    public static void ring(ServerLevel level, Vec3 centre, BlockState state, double radius, int points) {
        if (state.isAir()) return;
        int n = Math.max(3, Math.min(points, MAX_RING_POINTS));
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, state);
        for (int i = 0; i < n; i++) {
            double a = (Math.PI * 2.0 * i) / n;
            double x = centre.x + Math.cos(a) * radius;
            double z = centre.z + Math.sin(a) * radius;
            level.sendParticles(crumb, x, centre.y, z, 2, 0.08, 0.02, 0.08, 0.12);
            level.sendParticles(dust, x, centre.y + 0.1, z, 1, 0.1, 0.05, 0.1, 0.0);
        }
    }

    static int clamp(int n) {
        return Math.max(1, Math.min(n, MAX_PER_CALL));
    }
}
