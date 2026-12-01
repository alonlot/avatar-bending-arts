package com.avatarbending.item.water;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** The vial of Spirit Oasis water (water spec 5): carried, it revives its bearer once. */
public class SpiritOasisVialItem extends Item {
    public SpiritOasisVialItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.spirit_oasis_vial.tooltip"));
    }
}
