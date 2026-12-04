package com.avatarbending.ability.water;

import com.avatarbending.core.water.BigWaterRules;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where a waterbender's water physically comes from (spec 2.1 "Water source proximity", section 5
 * water skin). The cast gate only decides whether a cast is allowed (Plan A's scanner +
 * {@code WaterCastRules}); abilities that move real water use this to find and take the actual
 * block (master spec 5.4: "picks up real water source blocks"). The water skin goes through
 * {@link WaterPlanHooks} (Plan B is not on this branch, ruling R-T1-2) and is found by item id.
 */
public final class WaterSources {
    public static final int DRAW_RADIUS = 8;
    public static final ResourceLocation WATER_SKIN_ID = WaterPlanHooks.WATER_SKIN_ID;

    private WaterSources() {}

    public static boolean isDrawable(BlockState s) {
        return (s.is(Blocks.WATER) && s.getFluidState().isSource()) || s.is(BlockTags.ICE)
                || s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)
                || s.is(Blocks.WATER_CAULDRON);
    }

    /**
     * The block being looked at if drawable, else the nearest drawable block the bender can see
     * within a true sphere of {@code radius} (fix batch I2: the old cube reached ~13.8 blocks at
     * its corners and drew through walls).
     */
    @Nullable
    public static BlockPos nearestDrawable(ServerPlayer player, int radius) {
        return nearestDrawable(player, radius, java.util.Set.of());
    }

    /** {@link #nearestDrawable(ServerPlayer, int)} that skips the blocks in {@code exclude} (a draw of several blocks). */
    @Nullable
    public static BlockPos nearestDrawable(ServerPlayer player, int radius, java.util.Set<BlockPos> exclude) {
        ServerLevel level = player.serverLevel();
        int r = Math.max(0, radius);
        Vec3 eye = player.getEyePosition();
        BlockHitResult look = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(r)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (look.getType() == HitResult.Type.BLOCK && isDrawable(level.getBlockState(look.getBlockPos()))
                && !exclude.contains(look.getBlockPos())) {
            return look.getBlockPos();
        }
        BlockPos center = player.blockPosition();
        double maxSq = (double) r * r;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            double d = pos.distSqr(center);
            if (d > maxSq || d >= bestDist || exclude.contains(pos)) continue;
            if (!level.isLoaded(pos) || !isDrawable(level.getBlockState(pos))) continue;
            if (!inSight(level, player, eye, pos)) continue;
            bestDist = d;
            best = pos.immutable();
        }
        return best;
    }

    /**
     * Line of sight from the eye to the block: its centre, or a point just under its top face (a
     * source sunk into the floor is seen over the rim). Fluids do not block; the block itself may.
     */
    static boolean inSight(ServerLevel level, ServerPlayer player, Vec3 eye, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        for (Vec3 target : new Vec3[] {center, center.add(0, 0.45, 0)}) {
            BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos)) return true;
        }
        return false;
    }

    /** Water source blocks in the box [-h..h] x [-down..up] x [-h..h] around {@code center}. */
    public static int countWater(ServerLevel level, BlockPos center, int horizontal, int down, int up) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-horizontal, -down, -horizontal),
                center.offset(horizontal, up, horizontal))) {
            BlockState s = level.getBlockState(pos);
            if (s.is(Blocks.WATER) && s.getFluidState().isSource()) n++;
        }
        return n;
    }

    /**
     * Round-2 items 02 and 13: whether {@code center} is next to a LARGE source - at least
     * {@link BigWaterRules#MIN_SOURCES} water source blocks within the draw radius (a lake, not the staged pool).
     */
    public static boolean isLargeSource(ServerLevel level, BlockPos center) {
        return BigWaterRules.isLarge(countWater(level, center, BigWaterRules.SCAN_RADIUS, BigWaterRules.SCAN_DOWN,
                BigWaterRules.SCAN_UP));
    }

    /** Spec #15 shift: "any water-bearing liquid (potion, stew, wine)" held in the main hand. */
    public static boolean holdingBendableLiquid(Player player) {
        return !emptiedContainer(player.getMainHandItem()).isEmpty();
    }

    /** The colour (0xRRGGBB) of the liquid in a bendable container: a potion's own colour, a stew's brown; else -1. */
    public static int liquidTint(ItemStack held) {
        if (held.getItem() instanceof PotionItem) {
            return net.minecraft.world.item.alchemy.PotionUtils.getColor(held) & 0xFFFFFF;
        }
        if (held.is(Items.MUSHROOM_STEW) || held.is(Items.SUSPICIOUS_STEW)) return 0x8A5A32;
        if (held.is(Items.BEETROOT_SOUP)) return 0x8E1B34;
        if (held.is(Items.RABBIT_STEW)) return 0x9A6A3C;
        return -1;
    }

    /** The empty container a bent liquid leaves behind, or EMPTY if the stack is not bendable. */
    public static ItemStack emptiedContainer(ItemStack held) {
        if (held.getItem() instanceof PotionItem) return new ItemStack(Items.GLASS_BOTTLE);
        if (held.is(Items.MUSHROOM_STEW) || held.is(Items.BEETROOT_SOUP) || held.is(Items.RABBIT_STEW)
                || held.is(Items.SUSPICIOUS_STEW)) return new ItemStack(Items.BOWL);
        return ItemStack.EMPTY;
    }

    /** First water skin in the inventory, charged or not ({@link WaterPlanHooks.Skin#isSkin}), or EMPTY. */
    public static ItemStack findSkin(Player player) {
        WaterPlanHooks.Skin hook = WaterPlanHooks.skin();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && hook.isSkin(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** First water skin that still holds at least one charge, or EMPTY (fix batch I1). */
    public static ItemStack findChargedSkin(Player player) {
        WaterPlanHooks.Skin hook = WaterPlanHooks.skin();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && hook.isSkin(stack) && hook.charges(stack) > 0) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** A water skin is a source only while it holds water (fix batch I1). */
    public static boolean hasChargedSkin(Player player) {
        return !findChargedSkin(player).isEmpty();
    }

    /** Takes one charge from the first charged skin; false if there is none or the hook refuses. */
    public static boolean consumeSkinCharge(Player player) {
        ItemStack skin = findChargedSkin(player);
        return !skin.isEmpty() && WaterPlanHooks.skin().consume(skin, 1);
    }

    /** Adds charges to the first water skin; returns how many were actually added. */
    public static int fillSkin(ServerPlayer player, int charges) {
        ItemStack skin = findSkin(player);
        if (skin.isEmpty()) return 0;
        WaterPlanHooks.Skin hook = WaterPlanHooks.skin();
        int before = hook.charges(skin);
        hook.fill(skin, charges);
        return hook.charges(skin) - before;
    }
}
