package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The earth Dust Cloud (earth spec #10) shakes its dust and grit from: the bendable block the bender
 * stands on, else the nearest bendable ground block (open to the air) within {@link #NEAR} blocks of
 * the feet - one tile of paving underfoot does not stop the ground around it shaking.
 */
public final class DustGround {
    public static final int NEAR = 2;

    private DustGround() {}

    /** The earth near the bender's feet, or null (no earth, no dust). */
    @Nullable
    public static BlockState near(ServerPlayer player) {
        BlockPos g = EarthTargets.groundUnder(player, 2);
        if (g == null) return null;
        if (EarthTargets.bendableAt(player.level(), g)) return player.level().getBlockState(g);
        BlockPos best = null;
        int bestD = Integer.MAX_VALUE;
        for (int dx = -NEAR; dx <= NEAR; dx++) {
            for (int dz = -NEAR; dz <= NEAR; dz++) {
                BlockPos c = g.offset(dx, 0, dz);
                if (!EarthTargets.bendableAt(player.level(), c) || !player.level().getBlockState(c.above()).isAir()) continue;
                int d = dx * dx + dz * dz;
                if (d < bestD) {
                    bestD = d;
                    best = c;
                }
            }
        }
        return best == null ? null : player.level().getBlockState(best);
    }
}
