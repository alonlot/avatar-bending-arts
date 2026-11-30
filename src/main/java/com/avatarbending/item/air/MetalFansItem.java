package com.avatarbending.item.air;

import com.avatarbending.core.air.StaffFocus;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Air spec line 389: "war fans used to create and focus air currents - Jesa, Kyoshi, Aang". */
public class MetalFansItem extends Item implements AirFocusItem {
    public MetalFansItem(Properties properties) {
        super(properties);
    }

    @Override
    public StaffFocus.Kind focusKind(ItemStack stack) {
        return StaffFocus.Kind.METAL_FANS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.metal_fans.lore").withStyle(ChatFormatting.GRAY));
    }
}
