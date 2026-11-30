package com.avatarbending.item.earth;

import com.avatarbending.core.earth.CoinLessonModel;
import com.avatarbending.world.earth.CoinLesson;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A purse of Earth Kingdom coins: the master's metalbending lesson kit (earth spec 3). */
public class CoinPurseItem extends Item {
    public CoinPurseItem(Properties properties) {
        super(properties);
    }

    /** Sneak-use on the ground lays out the lesson coins. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        return CoinLesson.begin((ServerLevel) context.getLevel(), (ServerPlayer) player, context.getItemInHand(),
                context.getClickedPos()) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    /** Hold use to bend the coin you are looking at. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            CoinLesson.pullTick((ServerLevel) level, player, stack);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!level.isClientSide && entity instanceof Player player) CoinLesson.release(player);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.avatarbending.coin_purse").withStyle(ChatFormatting.GRAY));
        int answered = CoinLesson.mastered(stack);
        if (answered > 0) {
            tooltip.add(Component.translatable("tooltip.avatarbending.coin_purse.progress", answered, CoinLessonModel.COINS)
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}
