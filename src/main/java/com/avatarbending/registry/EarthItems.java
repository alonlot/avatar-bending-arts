package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.ScrollItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Earth Kingdom items. Created as a stub by Plan 3B Task 1 (ruling P-29) and registered ONCE on
 * the mod bus in {@code AvatarBending}. Plan 3C adds block items and the 14 scrolls; Plan 3D adds
 * equipment, each in its own section, in place. Nobody adds a second
 * {@code ITEMS.register(modBus)} line (ruling P-32).
 */
public final class EarthItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    // ---- Plan 3C (world): block items ---------------------------------------------------------

    public static final RegistryObject<Item> EARTHBENT_GATE_ITEM = ITEMS.register("earthbent_gate",
            () -> new BlockItem(EarthBlocks.EARTHBENT_GATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> CHUTE_LIFT_PAD_ITEM = ITEMS.register("chute_lift_pad",
            () -> new BlockItem(EarthBlocks.CHUTE_LIFT_PAD.get(), new Item.Properties()));

    public static final RegistryObject<Item> EARTH_AWAKENING_STONE_ITEM = ITEMS.register("earth_awakening_stone",
            () -> new BlockItem(EarthBlocks.EARTH_AWAKENING_STONE.get(), new Item.Properties()));

    // ---- Plan 3C (world): the 14 earth scrolls -------------------------------------------------
    // Each teaches its family root avatarbending:<family> (ids fixed by interfaces.md). The names
    // are spelled out at each call so AbilityLangTest's source scan sees every registered item.

    // Novice (common scrolls: town loot)
    public static final RegistryObject<Item> SCROLL_EARTH_FISTS = registerScroll("scroll_earth_fists", "earth_fists");
    public static final RegistryObject<Item> SCROLL_ROCK_COLUMN = registerScroll("scroll_rock_column", "rock_column");
    public static final RegistryObject<Item> SCROLL_EARTH_WALL = registerScroll("scroll_earth_wall", "earth_wall");
    public static final RegistryObject<Item> SCROLL_EARTH_GAUNTLET = registerScroll("scroll_earth_gauntlet", "earth_gauntlet");
    public static final RegistryObject<Item> SCROLL_EARTHQUAKE_STOMP = registerScroll("scroll_earthquake_stomp", "earthquake_stomp");
    // Adept (rare scrolls: Omashu and Earth Rumble loot)
    public static final RegistryObject<Item> SCROLL_SLAB_SHACKLES = registerScroll("scroll_slab_shackles", "slab_shackles");
    public static final RegistryObject<Item> SCROLL_MIRE = registerScroll("scroll_mire", "mire");
    public static final RegistryObject<Item> SCROLL_EARTH_WAVE = registerScroll("scroll_earth_wave", "earth_wave");
    public static final RegistryObject<Item> SCROLL_ROCK_GLOVES = registerScroll("scroll_rock_gloves", "rock_gloves");
    public static final RegistryObject<Item> SCROLL_DUST_CLOUD = registerScroll("scroll_dust_cloud", "dust_cloud");
    public static final RegistryObject<Item> SCROLL_SAND_SPOUT = registerScroll("scroll_sand_spout", "sand_spout");
    // Master (taught by the master only, never looted: P-5; creative and /give)
    public static final RegistryObject<Item> SCROLL_SEISMIC_SENSE = registerScroll("scroll_seismic_sense", "seismic_sense");
    public static final RegistryObject<Item> SCROLL_METALBENDING = registerScroll("scroll_metalbending", "metalbending");
    public static final RegistryObject<Item> SCROLL_EARTH_ARMOR = registerScroll("scroll_earth_armor", "earth_armor");

    /** The 14 earth scrolls keyed by family id, in {@code EarthScrollFamilies.all()} order. */
    public static final Map<String, RegistryObject<Item>> SCROLLS = scrollMap();

    private static RegistryObject<Item> registerScroll(String itemName, String family) {
        return ITEMS.register(itemName,
                () -> new ScrollItem(new Item.Properties().stacksTo(1), "avatarbending:" + family));
    }

    private static Map<String, RegistryObject<Item>> scrollMap() {
        Map<String, RegistryObject<Item>> m = new LinkedHashMap<>();
        m.put("earth_fists", SCROLL_EARTH_FISTS);
        m.put("rock_column", SCROLL_ROCK_COLUMN);
        m.put("earth_wall", SCROLL_EARTH_WALL);
        m.put("earth_gauntlet", SCROLL_EARTH_GAUNTLET);
        m.put("earthquake_stomp", SCROLL_EARTHQUAKE_STOMP);
        m.put("slab_shackles", SCROLL_SLAB_SHACKLES);
        m.put("mire", SCROLL_MIRE);
        m.put("earth_wave", SCROLL_EARTH_WAVE);
        m.put("rock_gloves", SCROLL_ROCK_GLOVES);
        m.put("dust_cloud", SCROLL_DUST_CLOUD);
        m.put("sand_spout", SCROLL_SAND_SPOUT);
        m.put("seismic_sense", SCROLL_SEISMIC_SENSE);
        m.put("metalbending", SCROLL_METALBENDING);
        m.put("earth_armor", SCROLL_EARTH_ARMOR);
        return Collections.unmodifiableMap(m);
    }

    private EarthItems() {}
}
