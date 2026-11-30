package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.ScrollItem;
import com.avatarbending.item.earth.EarthKitItem;
import com.avatarbending.item.earth.EarthMeleeWeaponItem;
import com.avatarbending.item.earth.MeteoriteIngotItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Earth Kingdom items. Created as a stub by Plan 3B Task 1 (ruling P-29), registered on the mod
 * bus in {@code AvatarBending}. Plan 3C appends block items and scrolls, Plan 3D equipment; neither
 * adds a second {@code ITEMS.register(modBus)} line (ruling P-32).
 *
 * <p>Every registration spells its id as a literal inside a {@code register*("id"} call, so
 * {@code AbilityLangTest}'s source scan sees it.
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

    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 2 — Earth Kingdom armor (earth spec 5). Bender-style sets have no boots.
    // ---------------------------------------------------------------------------------------
    private static RegistryObject<Item> registerArmor(String id, EarthArmorMaterials material,
                                                      ArmorItem.Type type, Rarity rarity) {
        return ITEMS.register(id, () -> new ArmorItem(material, type, new Item.Properties().rarity(rarity)));
    }

    /** Si Wong sandbenders' head wrap with goggles: immune to sandstorm blindness
     *  ({@code EarthArmorEffects.immuneToDustBlind}); Plan 3B's Dust Cloud and Sand Spout read it. */
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_HELMET = registerArmor("si_wong_sandbender_helmet", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.HELMET, Rarity.UNCOMMON);
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_CHESTPLATE = registerArmor("si_wong_sandbender_chestplate", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON);
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_LEGGINGS = registerArmor("si_wong_sandbender_leggings", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_BOOTS = registerArmor("si_wong_sandbender_boots", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);

    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 4 — melee weapons (earth spec 6). Reach via forge:entity_reach.
    // ---------------------------------------------------------------------------------------
    /** Gow's war hammer, carried in pairs: a heavy iron head that throws a target back. Plan 3B
     *  keys the Earthquake Stomp hammer variant (a hammer strike with extra reach) off it. */
    public static final RegistryObject<Item> WAR_HAMMER = ITEMS.register("war_hammer",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 7.0f, -3.2f, 0.5, 1.0, new Item.Properties()));

    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 6 — metal, money and trophies (earth spec 6).
    // ---------------------------------------------------------------------------------------
    /** Earth Kingdom coin: everyday currency and the metalbending training coin. */
    public static final RegistryObject<Item> EARTH_KINGDOM_COIN = ITEMS.register("earth_kingdom_coin",
            () -> new EarthKitItem(new Item.Properties(), "tooltip.avatarbending.earth_kingdom_coin"));
    /** Spool of metal cable: a metalbender holding it grapples and line-skates (Plan 3B metalbending). */
    public static final RegistryObject<Item> METAL_CABLE_SPOOL = ITEMS.register("metal_cable_spool",
            () -> new EarthKitItem(new Item.Properties().stacksTo(16), "tooltip.avatarbending.metal_cable_spool"));
    /** Meteorite ("space metal"): easier to bend; a metalbender reforms it into a lockpick for
     *  iron doors and trapdoors, and it counts double in Plan 3B's metal armor. */
    public static final RegistryObject<Item> METEORITE_INGOT = ITEMS.register("meteorite_ingot",
            () -> new MeteoriteIngotItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
}
