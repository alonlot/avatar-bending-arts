package com.avatarbending.item.water;

import com.avatarbending.entity.water.BoomerangEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Throws Sokka's boomerang (water spec 5). The thrown stack travels with the entity and comes
 * back, so it leaves the hand even in creative mode.
 */
public class BoomerangItem extends Item {
    public static final float THROW_SPEED = 0.8f;

    public BoomerangItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            BoomerangEntity boomerang = new BoomerangEntity(level, player);
            boomerang.setItem(stack.copyWithCount(1));
            boomerang.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, THROW_SPEED, 0.5f);
            level.addFreshEntity(boomerang);
            GearSounds.play(player, GearSounds.BOOMERANG_THROW);
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
