package com.avatarbending.block.water;

import com.avatarbending.core.water.WaterPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Architecture contract between Plan C (blocks that react to waterbending, e.g. the canal lock
 * stone) and Plan D's {@code WaterWorldEdit}: a block implementing this is told it was bent and is
 * NOT edited. Created by Plan D (ruling R-T1-2) because Plan C is not on this branch; Plan C
 * implements it and must not recreate it.
 */
public interface WaterBendingTarget {
    void onWaterBending(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase);
}
