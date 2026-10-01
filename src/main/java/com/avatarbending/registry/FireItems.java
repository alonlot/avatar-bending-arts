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

    // Plan 1E Task 8: scrolls for the other 12 fire abilities (Fire Fists' scroll stays in the shared
    // ModItems, Ruling R12). Each carries its ability id by string, so they are inert (ScrollItem
    // fails the use when the ability is unregistered) until Plan 1D registers the abilities
    // (Ruling R6). Novice and Adept scrolls are loot-tabled; the three Master scrolls are
    // registered but deliberately in NO loot table (Fire spec section 2: master NPC only; master
    // spec 8.5) and are reachable only by /give.
    private static RegistryObject<Item> scroll(String name, String abilityId) {
        return ITEMS.register("scroll_" + name,
                () -> new com.avatarbending.item.ScrollItem(new Item.Properties().stacksTo(1),
                        "avatarbending:" + abilityId));
    }

    // Novice
    public static final RegistryObject<Item> SCROLL_FIRE_STREAM = scroll("fire_stream", "fire_stream");
    public static final RegistryObject<Item> SCROLL_FIREBALL_BARRAGE = scroll("fireball_barrage", "fireball_barrage");
    public static final RegistryObject<Item> SCROLL_FLAME_KNIVES = scroll("flame_knives", "flame_knives");
    public static final RegistryObject<Item> SCROLL_BLAZING_RING = scroll("blazing_ring", "blazing_ring");

    // Adept
    public static final RegistryObject<Item> SCROLL_FIRE_WHIP = scroll("fire_whip", "fire_whip");
    public static final RegistryObject<Item> SCROLL_FIRE_BLADE = scroll("fire_blade", "fire_blade");
    public static final RegistryObject<Item> SCROLL_FLAME_SHIELD = scroll("flame_shield", "flame_shield");
    public static final RegistryObject<Item> SCROLL_LEG_FORMS = scroll("leg_forms", "leg_forms");
    public static final RegistryObject<Item> SCROLL_FLAME_CHARGE = scroll("flame_charge", "flame_charge");

    // Master: registered for data completeness only; never loot-tabled
    public static final RegistryObject<Item> SCROLL_FIRE_BREATHING = scroll("fire_breathing", "fire_breathing");
    public static final RegistryObject<Item> SCROLL_JET_PROPULSION = scroll("jet_propulsion", "jet_propulsion");
    public static final RegistryObject<Item> SCROLL_LIGHTNING = scroll("lightning", "lightning");

    private FireItems() {}
}
