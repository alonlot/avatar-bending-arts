package com.avatarbending.worldgen.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/**
 * Minimal stub so Task 2's {@code DragonStepPlateBlock} compiles (Ruling R5).
 * Task 4 replaces this whole class with the real Dancing Dragon trial.
 */
public final class DancingDragonTrial {
    public static final int TOTAL_STEPS = 20;

    private DancingDragonTrial() {}

    public static void onStep(ServerLevel level, BlockPos pos, Player player, int step) {
        // No-op stub: Task 4 replaces this with the real step sequencing.
    }
}
