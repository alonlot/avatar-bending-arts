package com.avatarbending.item.water;

import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterItems;
import com.avatarbending.sound.water.WaterSoundPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/**
 * The water skin / pouch (water spec 5): the standard traveling kit that carries a bendable
 * water supply into deserts and cities. Right-click a water source to fill it; waterbending
 * draws from it ({@link #consume}); condensation and plant draining refill it ({@link #fill}).
 */
public class WaterSkinItem extends Item {
    public static final int MAX_CHARGES = 8;
    public static final String TAG = "Charges";
    private static final int BAR_COLOR = 0x3F76E4;

    /** The real implementation of Plan D's {@link WaterPlanHooks.Skin} seam (installed by WaterItems). */
    public static final WaterPlanHooks.Skin HOOK = new WaterPlanHooks.Skin() {
        @Override public int charges(ItemStack stack) { return isSkin(stack) ? WaterSkinItem.charges(stack) : 0; }
        @Override public boolean consume(ItemStack stack, int amount) { return isSkin(stack) && WaterSkinItem.consume(stack, amount); }
        @Override public void fill(ItemStack stack, int amount) { if (isSkin(stack)) WaterSkinItem.fill(stack, amount); }
        @Override public int maxCharges() { return MAX_CHARGES; }
    };

    private static boolean isSkin(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof WaterSkinItem;
    }

    public WaterSkinItem(Properties properties) {
        super(properties);
    }

    public static int charges(ItemStack stack) {
        return stack.hasTag() ? Mth.clamp(stack.getTag().getInt(TAG), 0, MAX_CHARGES) : 0;
    }

    public static void fill(ItemStack stack, int amount) {
        if (amount <= 0) return;
        stack.getOrCreateTag().putInt(TAG, Math.min(MAX_CHARGES, charges(stack) + amount));
    }

    /** Draws {@code amount} charges; returns false and changes nothing if there are not enough. */
    public static boolean consume(ItemStack stack, int amount) {
        if (amount <= 0) return true;
        int have = charges(stack);
        if (have < amount) return false;
        stack.getOrCreateTag().putInt(TAG, have - amount);
        return true;
    }

    public static ItemStack full() {
        ItemStack stack = new ItemStack(WaterItems.WATER_SKIN.get());
        fill(stack, MAX_CHARGES);
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (charges(stack) >= MAX_CHARGES) return InteractionResultHolder.pass(stack);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        boolean source = level.getFluidState(pos).is(FluidTags.WATER);
        boolean cauldron = state.is(Blocks.WATER_CAULDRON);
        if (!source && !cauldron) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            // Ruling B-8: a water source stays (like a bottle). A cauldron gives up one level, like a bottle.
            if (cauldron) LayeredCauldronBlock.lowerFillLevel(state, level, pos);
            fill(stack, MAX_CHARGES);
            WaterSoundPlayer.play(player, WaterSoundCatalog.WATER_SKIN_FILL);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charges(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * charges(stack) / MAX_CHARGES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.water_skin.tooltip", charges(stack), MAX_CHARGES)
                .withStyle(net.minecraft.ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.avatarbending.water_skin.lore").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
