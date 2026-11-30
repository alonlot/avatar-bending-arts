package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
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
import net.minecraftforge.registries.ForgeRegistries;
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
    public static final ResourceLocation WATER_SKIN_ID = new ResourceLocation(AvatarBending.MODID, "water_skin");

    private WaterSources() {}

    public static boolean isDrawable(BlockState s) {
        return (s.is(Blocks.WATER) && s.getFluidState().isSource()) || s.is(BlockTags.ICE)
                || s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)
                || s.is(Blocks.WATER_CAULDRON);
    }

    /** The block being looked at if drawable, else the nearest drawable block within {@code radius}. */
    @Nullable
    public static BlockPos nearestDrawable(ServerPlayer player, int radius) {
        ServerLevel level = player.serverLevel();
        BlockHitResult look = level.clip(new ClipContext(player.getEyePosition(),
                player.getEyePosition().add(player.getLookAngle().scale(radius)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (look.getType() == HitResult.Type.BLOCK && isDrawable(level.getBlockState(look.getBlockPos()))) {
            return look.getBlockPos();
        }
        BlockPos center = player.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            if (!isDrawable(level.getBlockState(pos))) continue;
            double d = pos.distSqr(center);
            if (d < bestDist) {
                bestDist = d;
                best = pos.immutable();
            }
        }
        return best;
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

    /** Spec #15 shift: "any water-bearing liquid (potion, stew, wine)" held in the main hand. */
    public static boolean holdingBendableLiquid(Player player) {
        return !emptiedContainer(player.getMainHandItem()).isEmpty();
    }

    /** The empty container a bent liquid leaves behind, or EMPTY if the stack is not bendable. */
    public static ItemStack emptiedContainer(ItemStack held) {
        if (held.getItem() instanceof PotionItem) return new ItemStack(Items.GLASS_BOTTLE);
        if (held.is(Items.MUSHROOM_STEW) || held.is(Items.BEETROOT_SOUP) || held.is(Items.RABBIT_STEW)
                || held.is(Items.SUSPICIOUS_STEW)) return new ItemStack(Items.BOWL);
        return ItemStack.EMPTY;
    }

    /** First water skin in the inventory (by item id, Plan B), or EMPTY. */
    public static ItemStack findSkin(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && WATER_SKIN_ID.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()))) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static boolean consumeSkinCharge(ServerPlayer player) {
        ItemStack skin = findSkin(player);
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
