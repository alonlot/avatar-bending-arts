package com.avatarbending.registry;

import com.avatarbending.core.water.WaterScrollCatalog;
import com.avatarbending.item.water.WaterScrollItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.RegistryObject;

import static com.avatarbending.registry.WaterItems.ITEMS;

/**
 * Plan C's (the water world's) items, registered on {@link WaterItems#ITEMS} (ruling WW-2), so
 * {@code WaterCreativeTab} lists them automatically. Every name is a literal in its own
 * {@code ITEMS.register("...")} call (AbilityLangTest reads the registry sources for them).
 */
public final class WaterWorldItems {

    private WaterWorldItems() {}

    /** Touching this loads the class, which adds every entry below to the DeferredRegister. */
    static void bootstrap() {}

    // ---- Plan C, Task 2: block items for the decorative family (later tasks add their own) ----
    public static final RegistryObject<Item> CARVED_ICE_WAVE_ITEM = ITEMS.register("carved_ice_wave",
            () -> new BlockItem(WaterWorldBlocks.CARVED_ICE_WAVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CARVED_ICE_MOON_ITEM = ITEMS.register("carved_ice_moon",
            () -> new BlockItem(WaterWorldBlocks.CARVED_ICE_MOON.get(), new Item.Properties()));
    public static final RegistryObject<Item> CARVED_ICE_ANCESTOR_ITEM = ITEMS.register("carved_ice_ancestor",
            () -> new BlockItem(WaterWorldBlocks.CARVED_ICE_ANCESTOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOTEM_POLE_ITEM = ITEMS.register("totem_pole",
            () -> new BlockItem(WaterWorldBlocks.TOTEM_POLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MOON_GATE_ARC_ITEM = ITEMS.register("moon_gate_arc",
            () -> new BlockItem(WaterWorldBlocks.MOON_GATE_ARC.get(), new Item.Properties()));

    // ---- Plan C, Task 3: Pakku's school ----
    public static final RegistryObject<Item> TRAINING_TARGET_ITEM = ITEMS.register("training_target",
            () -> new BlockItem(WaterWorldBlocks.TRAINING_TARGET.get(), new Item.Properties()));
    public static final RegistryObject<Item> MASTERS_LECTERN_ITEM = ITEMS.register("masters_lectern",
            () -> new BlockItem(WaterWorldBlocks.MASTERS_LECTERN.get(), new Item.Properties()));

    // ---- Plan C, Task 4: the healing huts ----
    public static final RegistryObject<Item> CHI_PATH_MANNEQUIN_ITEM = ITEMS.register("chi_path_mannequin",
            () -> new BlockItem(WaterWorldBlocks.CHI_PATH_MANNEQUIN.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHI_PATH_NODE_ITEM = ITEMS.register("chi_path_node",
            () -> new BlockItem(WaterWorldBlocks.CHI_PATH_NODE.get(), new Item.Properties()));

    // ---- Plan C, Task 5: the Spirit Oasis ----
    public static final RegistryObject<Item> MOON_GATE_THRESHOLD_ITEM = ITEMS.register("moon_gate_threshold",
            () -> new BlockItem(WaterWorldBlocks.MOON_GATE_THRESHOLD.get(), new Item.Properties()));

    // ---- Plan C, Task 6: the canal lock ----
    public static final RegistryObject<Item> CANAL_LOCK_STONE_ITEM = ITEMS.register("canal_lock_stone",
            () -> new BlockItem(WaterWorldBlocks.CANAL_LOCK_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CANAL_LOCK_GATE_ITEM = ITEMS.register("canal_lock_gate",
            () -> new BlockItem(WaterWorldBlocks.CANAL_LOCK_GATE.get(), new Item.Properties()));

    // ---- Plan C, Task 7: Hama's scroll (rulings C-3, P-7; AM-8) ----
    // Coordinator ruling N-5: the scroll_<family> items are lane-npc-avatar's (ElementScrolls).
    /** Hama's scroll: the only bloodbending scroll (C-3), only in the Fire Nation prison (P-7). */
    public static final RegistryObject<Item> HAMA_SCROLL = ITEMS.register("hama_scroll",
            () -> new WaterScrollItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC),
                    WaterScrollCatalog.BLOODBENDING));

    // ---- Plan C, Task 14: the Foggy Swamp elder ----
    public static final RegistryObject<Item> SWAMP_ELDER_SEAT_ITEM = ITEMS.register("swamp_elder_seat",
            () -> new BlockItem(WaterWorldBlocks.SWAMP_ELDER_SEAT.get(), new Item.Properties()));
}
