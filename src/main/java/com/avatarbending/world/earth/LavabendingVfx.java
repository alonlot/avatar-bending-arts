package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Every visual of Lavabending in ONE place (disc, column, moat, cool to stone), so the VFX pass can
 * re-skin the family by editing only this class. For now: vanilla particles, server side. Nothing
 * here changes gameplay; each method is safe to empty.
 */
public final class LavabendingVfx {
    private LavabendingVfx() {}

    private static void puff(ServerLevel level, net.minecraft.core.particles.ParticleOptions type, Vec3 at,
                             int count, double spread, double speed) {
        level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    // ---------------------------------------------------------------- disc

    /** Chips rise from the ground to the palm and melt (tick 0 .. spin-up). */
    public static void windup(ServerPlayer player, ServerLevel level, int tick, int spinUpTicks) {
        Vec3 palm = player.position().add(0, 1.1, 0);
        double t = Math.min(1.0, tick / (double) Math.max(1, spinUpTicks));
        puff(level, ParticleTypes.LAVA, player.position().add(0, 0.1 + t, 0), 1, 0.25, 0);
        if (tick % 3 == 0) puff(level, ParticleTypes.FLAME, palm, 2, 0.15, 0.01);
    }

    /** The sidearm flick: the disc leaves the palm. */
    public static void release(ServerLevel level, Vec3 from, Vec3 dir) {
        puff(level, ParticleTypes.FLAME, from, 8, 0.2, 0.05);
        puff(level, ParticleTypes.LAVA, from.add(dir.scale(0.5)), 4, 0.2, 0);
    }

    /** One tick of the disc in flight. */
    public static void discTrail(ServerLevel level, Vec3 at) {
        puff(level, ParticleTypes.FLAME, at, 3, 0.15, 0.01);
        puff(level, ParticleTypes.SMOKE, at, 1, 0.1, 0.01);
    }

    /** A block melts away under the disc. */
    public static void burn(ServerLevel level, BlockPos pos) {
        Vec3 c = Vec3.atCenterOf(pos);
        puff(level, ParticleTypes.LAVA, c, 6, 0.3, 0);
        puff(level, ParticleTypes.SMOKE, c, 8, 0.3, 0.02);
    }

    // ---------------------------------------------------------------- column

    /** While the hold builds, the aimed ground glows. */
    public static void aim(ServerPlayer player, ServerLevel level, BlockPos ground, int held) {
        if (held % 4 != 0) return;
        puff(level, ParticleTypes.LAVA, Vec3.atCenterOf(ground).add(0, 0.55, 0), 1, 0.3, 0);
        puff(level, ParticleTypes.SMOKE, Vec3.atCenterOf(ground).add(0, 0.55, 0), 1, 0.2, 0.01);
    }

    /** The column erupts. */
    public static void erupt(ServerLevel level, Vec3 foot, double height) {
        for (double y = 0; y <= height; y += 0.5) {
            puff(level, ParticleTypes.LAVA, foot.add(0, y, 0), 2, 0.3, 0);
            puff(level, ParticleTypes.FLAME, foot.add(0, y, 0), 2, 0.25, 0.02);
        }
    }

    /** One tick of a standing column. */
    public static void columnTick(ServerLevel level, Vec3 foot, double height, boolean cooling) {
        Vec3 top = foot.add(0, height, 0);
        puff(level, cooling ? ParticleTypes.SMOKE : ParticleTypes.FLAME, top, 2, 0.3, 0.02);
        if (!cooling) puff(level, ParticleTypes.FALLING_LAVA, foot.add(0, height * 0.6, 0), 1, 0.4, 0);
    }

    // ---------------------------------------------------------------- moat

    /** The ring melts: one cell opens. */
    public static void moatMelt(ServerLevel level, BlockPos cell) {
        Vec3 c = Vec3.atCenterOf(cell).add(0, 0.5, 0);
        puff(level, ParticleTypes.LAVA, c, 4, 0.3, 0);
        puff(level, ParticleTypes.FLAME, c, 3, 0.25, 0.02);
    }

    /** One tick of a molten cell. */
    public static void moatTick(ServerLevel level, BlockPos cell, int age) {
        if (age % 4 != 0) return;
        puff(level, ParticleTypes.FLAME, Vec3.atCenterOf(cell).add(0, 0.5, 0), 1, 0.3, 0.01);
    }

    // ---------------------------------------------------------------- impact / cool / fizzle

    /** A disc splashes against something. */
    public static void impact(ServerLevel level, Vec3 at) {
        puff(level, ParticleTypes.LAVA, at, 8, 0.3, 0);
        puff(level, ParticleTypes.FLAME, at, 8, 0.3, 0.06);
        puff(level, ParticleTypes.SMOKE, at, 4, 0.3, 0.02);
    }

    /** Lava turns to stone here. */
    public static void cool(ServerLevel level, Vec3 at) {
        puff(level, ParticleTypes.CLOUD, at, 6, 0.3, 0.02);
        puff(level, ParticleTypes.SMOKE, at, 6, 0.3, 0.03);
    }

    public static void fizzle(ServerLevel level, Vec3 at) {
        puff(level, ParticleTypes.SMOKE, at, 4, 0.2, 0.01);
    }
}
