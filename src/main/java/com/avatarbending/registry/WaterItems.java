package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Every Water Tribe item (Plans B and C). Each entry appears in the Water Tribes creative tab. */
public final class WaterItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    private WaterItems() {}
}
