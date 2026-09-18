package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Fire Nation items (Ruling R12): block items now; later Plan 1E tasks add quest items,
 * scrolls, weapons and armor here. Kept separate from the shared {@code ModItems}.
 */
public final class FireItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    public static final RegistryObject<Item> DRAGON_STEP_PLATE = ITEMS.register(
            "dragon_step_plate",
            () -> new BlockItem(FireBlocks.DRAGON_STEP_PLATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> RISING_PEDESTAL = ITEMS.register(
            "rising_pedestal",
            () -> new BlockItem(FireBlocks.RISING_PEDESTAL.get(), new Item.Properties()));

    private FireItems() {}
}
