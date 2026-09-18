package com.avatarbending.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/**
 * Sunstone (Fire spec section 5: "gem raised by performing the Dancing Dragon"). A trophy/quest
 * item, not a crafting ingredient — canon gives it no other use.
 */
public class SunstoneItem extends Item {
    public SunstoneItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC));
    }
}
