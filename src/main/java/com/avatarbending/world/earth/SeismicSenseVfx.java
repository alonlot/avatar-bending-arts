package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle Seismic Sense (earth spec #12) puts in the world, in ONE class so the VFX toolkit
 * can re-skin it later (the overlay itself is the client's {@code SeismicOverlayRenderer}). P-14:
 * the actual ground block's dust only.
 *
 * <p>Intent: the quietest art in the mod. The single toe-tap that opens the sense lifts a breath
 * of dust and a small ring at the toes - nothing more; the probe's heavier heel-tap sends a wider,
 * lower ring and a few crumbs. Truth-seeing makes no dust at all: it is pure stillness.
 */
public final class SeismicSenseVfx {
    private SeismicSenseVfx() {}

    /** The toe-tap that opens the sense: a breath of dust at the toes. */
    public static void toeTap(ServerLevel level, ServerPlayer player) {
        BlockState ground = ground(player);
        Vec3 toes = player.position().add(EarthTargets.horizontalLook(player).scale(0.3)).add(0, 0.05, 0);
        EarthParticles.dust(level, toes, ground, 4, 0.12);
        EarthParticles.ring(level, toes, ground, 0.45, 8);
    }

    /** The probe's heel-tap: a wider ring that seems to sink, a few crumbs. */
    public static void heelTap(ServerLevel level, ServerPlayer player) {
        BlockState ground = ground(player);
        Vec3 feet = player.position().add(0, 0.05, 0);
        EarthParticles.crumble(level, feet, ground, 6);
        EarthParticles.ring(level, feet, ground, 0.9, 12);
        EarthParticles.ring(level, feet, ground, 1.6, 16);
    }

    /** The probe found a hollow: a thin trickle of dust over its shallowest cell. */
    public static void hollowFound(ServerLevel level, ServerPlayer player, Vec3 overHollow) {
        EarthParticles.dust(level, overHollow, ground(player), 6, 0.3);
    }

    static BlockState ground(ServerPlayer player) {
        BlockPos g = EarthTargets.groundUnder(player, 2);
        BlockState s = g == null ? null : player.level().getBlockState(g);
        return s == null || s.isAir() ? Blocks.DIRT.defaultBlockState() : s;
    }
}
