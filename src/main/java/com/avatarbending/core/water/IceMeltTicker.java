package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * Melts due bent ice back to what it replaced (D2, ruling R-D3). Runs every
 * {@link #PERIOD_TICKS} server ticks per dimension, at most {@link #MAX_PER_PASS} blocks a pass.
 * No block event is posted: melting is a natural process (vanilla ice melting posts none) that
 * undoes an edit which already passed the place event. Ice that is no longer there (mined,
 * replaced) is simply forgotten. Overdue entries (a restart or {@code /stop} passed their due
 * tick) melt on the first pass after load; entries in unloaded chunks wait
 * {@link #UNLOADED_RETRY_TICKS} and retry.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class IceMeltTicker {
    public static final int PERIOD_TICKS = 10;
    public static final int MAX_PER_PASS = 64;
    public static final int UNLOADED_RETRY_TICKS = 200;

    private IceMeltTicker() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.level instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (now % PERIOD_TICKS != 0) return;
        IceMeltData data = IceMeltData.get(level);
        for (MeltQueue.Entry entry : data.pollDue(now, MAX_PER_PASS)) melt(level, data, entry, now);
    }

    static void melt(ServerLevel level, IceMeltData data, MeltQueue.Entry entry, long now) {
        BlockPos pos = BlockPos.of(entry.pos());
        if (!level.isLoaded(pos)) {
            data.schedule(pos, now + UNLOADED_RETRY_TICKS, entry.revertToWater());
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.ICE) && !state.is(Blocks.PACKED_ICE)) return;
        BlockState result = entry.revertToWater() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        level.setBlock(pos, result, Block.UPDATE_ALL);
    }
}
