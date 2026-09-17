package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.ScrollItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    public static final RegistryObject<Item> SCROLL_FIRE_FISTS = ITEMS.register(
            "scroll_fire_fists",
            () -> new ScrollItem(new Item.Properties().stacksTo(1),
                    "avatarbending:fire_fists"));

    private ModItems() {}
}
