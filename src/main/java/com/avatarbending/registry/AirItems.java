package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirClothing;
import com.avatarbending.core.air.AirFoods;
import com.avatarbending.item.air.AirClothingItem;
import com.avatarbending.item.air.AirLoreItem;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.item.air.FruitPieItem;
import com.avatarbending.item.air.AirbenderStaffItem;
import com.avatarbending.item.air.MetalFansItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Air-only items (R-REGISTRIES). Later tasks append fields directly above the constructor. */
public final class AirItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder()
                .nutrition(nutrition).saturationMod(saturation).build());
    }

    // --- Lore objects (Air spec lines 390, 391, 393) ---
    public static final RegistryObject<Item> PRAYER_BEADS = ITEMS.register("prayer_beads",
            () -> new AirLoreItem(new Item.Properties().stacksTo(1), "item.avatarbending.prayer_beads.lore"));
    public static final RegistryObject<Item> AIR_NOMAD_NECKLACE = ITEMS.register("air_nomad_necklace",
            () -> new AirLoreItem(new Item.Properties().stacksTo(1), "item.avatarbending.air_nomad_necklace.lore"));
    public static final RegistryObject<Item> SAND_VIAL_RED = ITEMS.register("sand_vial_red",
            () -> new AirLoreItem(new Item.Properties().stacksTo(16), "item.avatarbending.sand_vial.lore"));
    public static final RegistryObject<Item> SAND_VIAL_YELLOW = ITEMS.register("sand_vial_yellow",
            () -> new AirLoreItem(new Item.Properties().stacksTo(16), "item.avatarbending.sand_vial.lore"));
    public static final RegistryObject<Item> SAND_VIAL_BLUE = ITEMS.register("sand_vial_blue",
            () -> new AirLoreItem(new Item.Properties().stacksTo(16), "item.avatarbending.sand_vial.lore"));
    public static final RegistryObject<Item> SAND_VIAL_GREEN = ITEMS.register("sand_vial_green",
            () -> new AirLoreItem(new Item.Properties().stacksTo(16), "item.avatarbending.sand_vial.lore"));

    // --- Bison whistle (line 387, R-BISON) ---
    public static final RegistryObject<Item> BISON_WHISTLE = ITEMS.register("bison_whistle",
            () -> new BisonWhistleItem(new Item.Properties().stacksTo(1)));

    // --- Fruit pies (line 395): raised forms first, so the unraised suppliers can name them ---
    public static final RegistryObject<Item> RAISED_FRUIT_PIE_ORANGE = ITEMS.register("raised_fruit_pie_orange",
            () -> new Item(food(AirFoods.RAISED_PIE_NUTRITION, AirFoods.RAISED_PIE_SATURATION)));
    public static final RegistryObject<Item> RAISED_FRUIT_PIE_PURPLE = ITEMS.register("raised_fruit_pie_purple",
            () -> new Item(food(AirFoods.RAISED_PIE_NUTRITION, AirFoods.RAISED_PIE_SATURATION)));
    public static final RegistryObject<Item> RAISED_FRUIT_PIE_RED = ITEMS.register("raised_fruit_pie_red",
            () -> new Item(food(AirFoods.RAISED_PIE_NUTRITION, AirFoods.RAISED_PIE_SATURATION)));
    public static final RegistryObject<Item> RAISED_FRUIT_PIE_YELLOW = ITEMS.register("raised_fruit_pie_yellow",
            () -> new Item(food(AirFoods.RAISED_PIE_NUTRITION, AirFoods.RAISED_PIE_SATURATION)));
    public static final RegistryObject<Item> FRUIT_PIE_ORANGE = ITEMS.register("fruit_pie_orange",
            () -> new FruitPieItem(food(AirFoods.FRUIT_PIE_NUTRITION, AirFoods.FRUIT_PIE_SATURATION), RAISED_FRUIT_PIE_ORANGE));
    public static final RegistryObject<Item> FRUIT_PIE_PURPLE = ITEMS.register("fruit_pie_purple",
            () -> new FruitPieItem(food(AirFoods.FRUIT_PIE_NUTRITION, AirFoods.FRUIT_PIE_SATURATION), RAISED_FRUIT_PIE_PURPLE));
    public static final RegistryObject<Item> FRUIT_PIE_RED = ITEMS.register("fruit_pie_red",
            () -> new FruitPieItem(food(AirFoods.FRUIT_PIE_NUTRITION, AirFoods.FRUIT_PIE_SATURATION), RAISED_FRUIT_PIE_RED));
    public static final RegistryObject<Item> FRUIT_PIE_YELLOW = ITEMS.register("fruit_pie_yellow",
            () -> new FruitPieItem(food(AirFoods.FRUIT_PIE_NUTRITION, AirFoods.FRUIT_PIE_SATURATION), RAISED_FRUIT_PIE_YELLOW));

    // --- Baking and temple crops (lines 396, 397) ---
    public static final RegistryObject<Item> EGG_CUSTARD_TART = ITEMS.register("egg_custard_tart",
            () -> new Item(food(AirFoods.CUSTARD_TART_NUTRITION, AirFoods.CUSTARD_TART_SATURATION)));
    public static final RegistryObject<Item> MOON_PEACH = ITEMS.register("moon_peach",
            () -> new Item(food(AirFoods.MOON_PEACH_NUTRITION, AirFoods.MOON_PEACH_SATURATION)));
    public static final RegistryObject<Item> MOON_PEACH_PIT = ITEMS.register("moon_peach_pit",
            () -> new ItemNameBlockItem(AirBlocks.MOON_PEACH_CROP.get(), new Item.Properties()));

    // --- Clothing (Air spec section 6, R-ARMOR) ---
    private static RegistryObject<Item> registerGarment(String name, ArmorItem.Type type, AirClothing.Garment g) {
        return ITEMS.register(name, () -> new AirClothingItem(type, g, new Item.Properties()));
    }

    public static final RegistryObject<Item> YOUNG_AIRBENDER_SHAWL =
            registerGarment("young_airbender_shawl", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.YOUNG_GARB);
    public static final RegistryObject<Item> YOUNG_AIRBENDER_TROUSERS =
            registerGarment("young_airbender_trousers", ArmorItem.Type.LEGGINGS, AirClothing.Garment.YOUNG_GARB);
    public static final RegistryObject<Item> YOUNG_AIRBENDER_BOOTS =
            registerGarment("young_airbender_boots", ArmorItem.Type.BOOTS, AirClothing.Garment.YOUNG_GARB);
    public static final RegistryObject<Item> MONK_ROBE =
            registerGarment("monk_robe", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.MONK_ROBES);
    public static final RegistryObject<Item> MONK_TROUSERS =
            registerGarment("monk_trousers", ArmorItem.Type.LEGGINGS, AirClothing.Garment.MONK_ROBES);
    public static final RegistryObject<Item> NUN_ROBE =
            registerGarment("nun_robe", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.NUN_ROBES);
    public static final RegistryObject<Item> NUN_TROUSERS =
            registerGarment("nun_trousers", ArmorItem.Type.LEGGINGS, AirClothing.Garment.NUN_ROBES);
    public static final RegistryObject<Item> ANOINTING_HOOD =
            registerGarment("anointing_hood", ArmorItem.Type.HELMET, AirClothing.Garment.ANOINTING_ROBE);
    public static final RegistryObject<Item> ANOINTING_ROBE =
            registerGarment("anointing_robe", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.ANOINTING_ROBE);
    public static final RegistryObject<Item> PILGRIM_WRAP =
            registerGarment("pilgrim_wrap", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.PILGRIM_WRAP);
    public static final RegistryObject<Item> PILGRIM_LEGGINGS =
            registerGarment("pilgrim_leggings", ArmorItem.Type.LEGGINGS, AirClothing.Garment.PILGRIM_WRAP);

    // --- Metal fans (Air spec line 389): a bending focus ---
    public static final RegistryObject<Item> METAL_FANS = ITEMS.register("metal_fans",
            () -> new MetalFansItem(new Item.Properties().stacksTo(1)));

    // --- The glider staff (Air spec §3, Task 11) ---
    public static final RegistryObject<Item> AIRBENDER_STAFF = ITEMS.register("airbender_staff",
            () -> new AirbenderStaffItem(new Item.Properties(), AirbenderStaffItem.Variant.AIRBENDER_STAFF));
    public static final RegistryObject<Item> MECHANIST_GLIDER = ITEMS.register("mechanist_glider",
            () -> new AirbenderStaffItem(new Item.Properties(), AirbenderStaffItem.Variant.MECHANIST_GLIDER));

    private AirItems() {}
    // ==== Plan 4C ====
    public static final RegistryObject<Item> AIRBALL = ITEMS.register("airball",
            () -> new Item(new Item.Properties().stacksTo(16)));

    // The Western temple's giant Pai Sho table, as a collectible game set.
    public static final RegistryObject<Item> PAI_SHO_TILE_SET = ITEMS.register("pai_sho_tile_set",
            () -> new AirLoreItem(new Item.Properties().stacksTo(1), "item.avatarbending.pai_sho_tile_set.lore"));
}
