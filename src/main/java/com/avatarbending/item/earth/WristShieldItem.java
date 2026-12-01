package com.avatarbending.item.earth;

import com.avatarbending.registry.EarthSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Kyoshi Warrior retractable wrist shield (earth spec 6). A ShieldItem, so vanilla blocking works:
 * Forge's LivingEntity#isBlocking patch asks canPerformAction(SHIELD_BLOCK), which ShieldItem
 * answers. Raising it snaps the plates out (the lock sound; the client swaps the retracted bracer
 * model for the extended shield). The shield-wall bonus is {@code world.earth.WristShieldFormation}.
 */
public class WristShieldItem extends ShieldItem {
    public WristShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResultHolder<ItemStack> result = super.use(level, player, hand);
        if (!level.isClientSide && player.isUsingItem()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    EarthSounds.WRIST_SHIELD_LOCK.get(), SoundSource.PLAYERS, 0.6f, 1.2f);
        }
        return result;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return getDescriptionId();   // ShieldItem would name a banner colour
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.IRON_INGOT) || repair.is(Items.GOLD_INGOT);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.avatarbending.wrist_shield").withStyle(ChatFormatting.GRAY));
    }
}
