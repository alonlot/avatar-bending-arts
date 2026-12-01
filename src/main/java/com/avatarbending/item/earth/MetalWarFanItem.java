package com.avatarbending.item.earth;

import com.avatarbending.entity.earth.MetalWarFanEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Kyoshi's metal war fan (earth spec 6): a melee weapon with a sharp steel edge; use throws it
 * and it comes back to the thrower's hand ({@link MetalWarFanEntity}).
 */
public class MetalWarFanItem extends SwordItem {
    public static final float THROW_SPEED = 1.6f;

    public MetalWarFanItem(Tier tier, int attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    EarthSounds.WAR_FAN_THROW.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
            MetalWarFanEntity fan = new MetalWarFanEntity(level, player);
            fan.setItem(stack.copyWithCount(1));
            fan.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, THROW_SPEED, 0.5f);
            level.addFreshEntity(fan);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.avatarbending.metal_war_fan").withStyle(ChatFormatting.GRAY));
    }
}
