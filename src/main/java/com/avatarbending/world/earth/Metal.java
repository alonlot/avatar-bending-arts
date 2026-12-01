package com.avatarbending.world.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/** Metalbending's world helpers: metal sources, carried iron, lines and ripple cells. Netherite is never metal here (3A: platinum = NEVER). */
public final class Metal {
    private Metal() {}

    /** The aimed block within {@code reach} if it is metal this (metalbender) session may bend, else null. */
    @Nullable
    public static BlockPos aimed(ServerPlayer p, EarthEditSession s, double reach) {
        BlockHitResult hit = Targeting.raycastBlock(p, reach);
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        return s.isMetal(pos) && s.canBend(pos) ? pos.immutable() : null;
    }

    /** The aimed metal, else the nearest bendable metal block with air above within 3 of the feet. */
    @Nullable
    public static BlockPos source(ServerPlayer p, EarthEditSession s, double reach) {
        BlockPos aimed = aimed(p, s, reach);
        if (aimed != null) return aimed;
        Level level = p.level();
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos c = under.offset(dx, dy, dz);
                    if (c.equals(under) || !s.isMetal(c) || !s.canBend(c) || !level.getBlockState(c.above()).isAir()) continue;
                    double d = c.distSqr(under);
                    if (d < bestD) {
                        bestD = d;
                        best = c.immutable();
                    }
                }
            }
        }
        return best;
    }

    /** True if the player learned the metalbending family (the only players whose sessions may bend metal). */
    public static boolean isMetalbender(Player p) {
        return BenderData.of(p).resolve().map(d -> d.state().hasLearned(EarthWorldEdit.METALBENDING_ID)).orElse(false);
    }

    public static boolean holdsSpool(Player p) {
        return p.isHolding(EarthItems.METAL_CABLE_SPOOL.get());
    }

    public static int count(Player p, Item item) {
        return p.getInventory().countItem(item);
    }

    /** Removes up to {@code max} of {@code item} from the inventory; returns how many were removed. */
    public static int consume(Player p, Item item, int max) {
        Inventory inv = p.getInventory();
        int left = max;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(item)) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        return max - left;
    }

    /** True if the bender carries iron for a shard cloud (an ingot, or a nugget); the cast consumes it. */
    public static boolean carriesShardIron(Player p) {
        return count(p, Items.IRON_INGOT) > 0 || count(p, Items.IRON_NUGGET) > 0;
    }

    /** The block a carried-iron shard is drawn as. */
    public static BlockState ironShard() {
        return Blocks.IRON_BLOCK.defaultBlockState();
    }

    /** A line for line skating: a metal-tag block (chains, bars, rails...) or any rail. */
    public static boolean isLine(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir()) return false;
        return s.is(BlockTags.RAILS) || EarthBlockTags.of(level, pos, s) == EarthMatter.Bendability.METAL;
    }

    /** A cell creeping metal can travel through: metal a metalbender may bend (never netherite, never a block entity). */
    public static boolean isRippleMetal(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState s = level.getBlockState(pos);
        return !s.isAir() && EarthBlockTags.canBend(level, pos, s, true)
                && EarthBlockTags.of(level, pos, s) == EarthMatter.Bendability.METAL;
    }
}
