package com.avatarbending.item.air;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AirBenders;
import com.avatarbending.core.air.AirFoods;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Air spec lines 395 and 431-433: the filling is "airbent to rise into a spiral cone"; "a
 * non-bender can bake the pie but not raise the filling". Use = eat. Sneak-use = raise (airbender,
 * costs a little chi, server-side); a sneaking non-bender or an airbender short of chi eats it.
 */
public class FruitPieItem extends Item {
    private final Supplier<? extends Item> raisedForm;

    public FruitPieItem(Properties properties, Supplier<? extends Item> raisedForm) {
        super(properties);
        this.raisedForm = raisedForm;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return super.use(level, player, hand); // eat
        if (!canRaise(player)) {
            // A non-bender, or an airbender short of chi, just eats the pie (batch-2 review n2).
            if (!level.isClientSide && AirBenders.isAirBender(player)) {
                player.displayClientMessage(Component.translatable("message.avatarbending.not_enough_chi"), true);
            }
            return super.use(level, player, hand);
        }
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        return raise(serverPlayer, stack)
                ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    /**
     * Whether sneak-use raises the filling instead of eating: an airbender with at least
     * RAISE_CHI_COST chi. Both sides agree because the owner's BenderData (chi included) is synced.
     */
    public static boolean canRaise(Player player) {
        return AirBenders.airBenderState(player)
                .map(s -> s.chi().canSpend(AirFoods.RAISE_CHI_COST))
                .orElse(false);
    }

    public boolean raise(ServerPlayer player, ItemStack stack) {
        Optional<BenderState> bender = AirBenders.airBenderState(player);
        if (bender.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.pie_needs_airbender"), true);
            return false;
        }
        if (!bender.get().chi().spend(AirFoods.RAISE_CHI_COST)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.not_enough_chi"), true);
            return false;
        }
        stack.shrink(1);
        ItemStack raised = new ItemStack(raisedForm.get());
        if (!player.getInventory().add(raised)) player.drop(raised, false);
        player.level().playSound(null, player.blockPosition(), SoundEvents.HORSE_BREATHE,
                SoundSource.PLAYERS, 0.4f, 1.6f);
        BenderCapability.sync(player);
        return true;
    }
}
