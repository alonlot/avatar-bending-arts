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

    // Plan 1E Task 3: quest items (Fire spec section 5; Fire Lord portrait: section 3).
    public static final RegistryObject<Item> SUNSTONE = ITEMS.register(
            "sunstone", () -> new com.avatarbending.item.SunstoneItem(new Item.Properties()));

    public static final RegistryObject<Item> ETERNAL_FLAME = ITEMS.register(
            "eternal_flame", () -> new com.avatarbending.item.EternalFlameItem(new Item.Properties()));

    public static final RegistryObject<Item> FIRE_LORD_PORTRAIT = ITEMS.register(
            "fire_lord_portrait", () -> new Item(new Item.Properties().stacksTo(1)));

    // Plan 1E Task 5: the Caldera Town awakening brazier's block item.
    public static final RegistryObject<Item> AWAKENING_BRAZIER = ITEMS.register(
            "awakening_brazier",
            () -> new BlockItem(FireBlocks.AWAKENING_BRAZIER.get(), new Item.Properties()));

    private FireItems() {}
}
