package com.avatarbending.item.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.entity.water.FlowerStarEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Propels a frozen blossom by bending: waterbenders only (water spec 5, ruling B-9). */
public class FlowerStarItem extends Item {
    public static final float THROW_SPEED = 1.6f;

    public FlowerStarItem(Properties properties) {
        super(properties);
    }

    public static boolean canPropel(Player player) {
        return BenderData.of(player).map(d -> d.state().getElement() == Element.WATER).orElse(false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (!canPropel(player)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.flower_star.not_a_waterbender"), true);
            return InteractionResultHolder.fail(stack);
        }
        FlowerStarEntity star = new FlowerStarEntity(level, player);
        star.setItem(stack.copyWithCount(1));
        star.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, THROW_SPEED, 0.5f);
        level.addFreshEntity(star);
        GearSounds.play(player, GearSounds.FLOWER_STAR_THROW);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
