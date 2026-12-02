package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import com.avatarbending.registry.WaterWorldBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * Melts due bent ice back to what it replaced (D2, ruling R-D3). Runs every
 * {@link #PERIOD_TICKS} server ticks per dimension, at most {@link #MAX_PER_PASS} blocks a pass.
 * No block event is posted: melting is a natural process (vanilla ice melting posts none) that
 * undoes an edit which already passed the place event. Ice that is no longer there (mined,
 * replaced) is simply forgotten: a break or place event at the spot drops its entry, and a due
 * entry melts only if the exact block it placed (ice or packed ice) is still there. Overdue entries (a restart or {@code /stop} passed their due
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
            data.schedule(pos, now + UNLOADED_RETRY_TICKS, entry.revertToWater(), entry.packed());
            return;
        }
        // Only the exact block the ticker placed melts; anything else there now (another ice block,
        // a player's build after the bent ice was removed without an event) is left alone.
        BlockState now_ = level.getBlockState(pos);
        if (!now_.is(placedBlock(entry)) && !(entry.packed() && now_.is(WaterWorldBlocks.ICE_SPEAR_ANCHOR.get()))) return;
        boolean water = WaterEditRules.meltsBackToWater(entry.revertToWater(), level.dimensionType().ultraWarm());
        level.setBlock(pos, water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    static Block placedBlock(MeltQueue.Entry entry) {
        return entry.packed() ? Blocks.PACKED_ICE : Blocks.ICE;
    }

    /**
     * A player mining the bent ice, or placing a block where it was, takes the spot over: its melt
     * is forgotten. LOWEST priority and not for cancelled events, so a vetoed break or place (the
     * ice stays) keeps the melt. Bending's own edits post these events too, before they schedule.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) IceMeltData.get(level).cancel(event.getPos());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) IceMeltData.get(level).cancel(event.getPos());
    }
}
