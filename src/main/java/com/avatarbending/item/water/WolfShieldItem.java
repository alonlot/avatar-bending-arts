package com.avatarbending.item.water;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

/**
 * The Water Tribe wolf armor shield (water spec 4): hexagonal, blue, rimmed in white bone-like
 * material, notched on each side to fit a spear through. Blocks like a vanilla shield (it
 * inherits ShieldItem's SHIELD_BLOCK tool action); the notch is {@link WolfShieldEvents}.
 */
public class WolfShieldItem extends ShieldItem {
    public WolfShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack shield, ItemStack repair) {
        return repair.is(Items.BONE);
    }
}
