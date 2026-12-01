package com.avatarbending.item.earth;

import com.avatarbending.entity.earth.SurveyorsChainsEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Throws the weighted chains (Dai Li kit, earth spec 6; P-4: looted until the Dai Li exist). */
public class SurveyorsChainsItem extends Item {
    public static final float THROW_SPEED = 1.5f;

    public SurveyorsChainsItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    EarthSounds.CHAINS_THROW.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
            SurveyorsChainsEntity chains = new SurveyorsChainsEntity(level, player);
            chains.setItem(stack.copyWithCount(1));
            chains.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, THROW_SPEED, 1.0f);
            level.addFreshEntity(chains);
        }
        player.getCooldowns().addCooldown(this, 10);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.avatarbending.surveyors_chains").withStyle(ChatFormatting.GRAY));
    }
}
