package com.avatarbending.worldgen.fire;

import com.avatarbending.block.RisingPedestalBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.FireItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Canon-exact per the Fire spec (section 2 "Master gate - the Dancing Dragon"): performing the
 * Dancing Dragon in the sunstone chamber unlocks Master tier. The 20 pads are numbered in the
 * same order as the 20 statues by the structure script, so a correct performance is simply
 * pressing them 0..19 in order without too long a pause - see {@link DragonSequence}.
 *
 * <p>Server-only: called from {@code DragonStepPlateBlock#entityInside}, which returns early on
 * the client.
 *
 * <p>Ruling R15: there is no static plate-to-pedestal cache (one keyed only by BlockPos would
 * hand a stale pedestal to a different world or dimension). The nearest pedestal is resolved
 * per step with a radius-{@value #SEARCH_RADIUS} scan; a pad fires at most once per
 * {@code DragonStepPlateBlock.RESET_TICKS}, so the scan cost is small.
 *
 * <p>Ruling R14: on completion the pedestal rises and grants a Sunstone ONLY if it is currently
 * lowered (one sunstone per chamber). Master tier goes to any firebender who completes the
 * form, whatever the pedestal state; non-firebenders get no tier. No Adept prerequisite.
 * Ruling R8: the spec's "grants flame redirection" is not implemented (no such ability).
 */
public final class DancingDragonTrial {
    public static final int TOTAL_STEPS = DragonSequence.TOTAL_STEPS;
    public static final int SEARCH_RADIUS = 12;

    private DancingDragonTrial() {}

    public static void onStep(ServerLevel level, BlockPos platePos, Player player, int step) {
        BlockPos pedestal = findNearestPedestal(level, platePos);
        if (pedestal == null) return;

        DancingDragonTrialData data = DancingDragonTrialData.get(level);
        DancingDragonTrialData.Progress progress = data.progressFor(pedestal);

        boolean complete = progress.sequence.step(step, level.getGameTime());
        data.setDirty();

        if (complete) {
            complete(level, pedestal, player);
        }
    }

    private static void complete(ServerLevel level, BlockPos pedestal, Player player) {
        BlockState current = level.getBlockState(pedestal);
        if (current.getBlock() instanceof RisingPedestalBlock
                && !current.getValue(RisingPedestalBlock.RAISED)) {
            level.setBlock(pedestal, current.setValue(RisingPedestalBlock.RAISED, true), 3);
            level.playSound(null, pedestal, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0f, 0.8f);
            ItemStack sunstone = new ItemStack(FireItems.SUNSTONE.get());
            if (!player.getInventory().add(sunstone)) {
                // Full inventory: the pedestal is now raised for good, so this chamber's one
                // sunstone must not vanish - drop it at the player's feet instead.
                player.drop(sunstone, false);
            }
        }

        BenderData.of(player).ifPresent(data -> {
            BenderState state = data.state();
            if (state.getElement() == Element.FIRE) {
                state.setTier(MasteryTier.MASTER);
                if (player instanceof ServerPlayer serverPlayer) {
                    BenderCapability.sync(serverPlayer);
                    serverPlayer.displayClientMessage(
                            Component.translatable("message.avatarbending.dancing_dragon_complete"), false);
                }
            }
        });
    }

    private static BlockPos findNearestPedestal(ServerLevel level, BlockPos from) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(
                from.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                from.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            if (level.getBlockState(pos).getBlock() instanceof RisingPedestalBlock) {
                double d = pos.distSqr(from);
                if (d < bestDist) { bestDist = d; best = pos.immutable(); }
            }
        }
        return best;
    }
}
