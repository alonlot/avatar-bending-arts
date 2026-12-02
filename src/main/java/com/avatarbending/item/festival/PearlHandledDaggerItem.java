package com.avatarbending.item.festival;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The pearl-handled dagger, inscribed "Never give up without a fight". A touch better than a stiletto. */
public class PearlHandledDaggerItem extends SwordItem {
    public PearlHandledDaggerItem(Properties properties) {
        super(Tiers.IRON, 1, -1.8f, properties.durability(200));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.pearl_handled_dagger.lore")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
