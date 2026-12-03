package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.earth.CoinPurseItem;
import com.avatarbending.item.earth.EarthArmorItem;
import com.avatarbending.item.earth.EarthKitItem;
import com.avatarbending.item.earth.EarthMeleeWeaponItem;
import com.avatarbending.item.earth.HookSwordItem;
import com.avatarbending.item.earth.LargeEarthCoinItem;
import com.avatarbending.item.earth.MeteoriteBraceletItem;
import com.avatarbending.item.earth.MeteoriteIngotItem;
import com.avatarbending.item.earth.MetalWarFanItem;
import com.avatarbending.item.earth.SurveyorsChainsItem;
import com.avatarbending.item.earth.WristShieldItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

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

    public static final RegistryObject<Item> BADGERMOLE_TRIAL_CONTROLLER_ITEM = ITEMS.register("badgermole_trial_controller",
            () -> new BlockItem(EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER.get(), new Item.Properties()));

    private EarthItems() {}

    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 2 — Earth Kingdom armor (earth spec 5). Bender-style sets have no boots.
    // ---------------------------------------------------------------------------------------
    private static RegistryObject<Item> registerArmor(String id, EarthArmorMaterials material,
                                                      ArmorItem.Type type, Rarity rarity) {
        return registerArmor(id, material, type, rarity, null);
    }

    /** {@code style}: the sculpted 3D model style of the piece (EarthArmorItem), or null for a flat one. */
    private static RegistryObject<Item> registerArmor(String id, EarthArmorMaterials material, ArmorItem.Type type,
                                                      Rarity rarity, @Nullable String headgear) {
        return ITEMS.register(id, () -> new EarthArmorItem(material, type, new Item.Properties().rarity(rarity), headgear));
    }

    private static final String CONICAL = "conical_helmet";

    public static final RegistryObject<Item> EARTH_ARMY_BENDER_HELMET = registerArmor("earth_army_bender_helmet", EarthArmorMaterials.EARTH_ARMY_BENDER, ArmorItem.Type.HELMET, Rarity.COMMON, CONICAL);
    public static final RegistryObject<Item> EARTH_ARMY_BENDER_CHESTPLATE = registerArmor("earth_army_bender_chestplate", EarthArmorMaterials.EARTH_ARMY_BENDER, ArmorItem.Type.CHESTPLATE, Rarity.COMMON, "army_cuirass");
    public static final RegistryObject<Item> EARTH_ARMY_BENDER_LEGGINGS = registerArmor("earth_army_bender_leggings", EarthArmorMaterials.EARTH_ARMY_BENDER, ArmorItem.Type.LEGGINGS, Rarity.COMMON, "army_tassets");

    public static final RegistryObject<Item> EARTH_ARMY_NONBENDER_HELMET = registerArmor("earth_army_nonbender_helmet", EarthArmorMaterials.EARTH_ARMY_NONBENDER, ArmorItem.Type.HELMET, Rarity.COMMON, CONICAL);
    public static final RegistryObject<Item> EARTH_ARMY_NONBENDER_CHESTPLATE = registerArmor("earth_army_nonbender_chestplate", EarthArmorMaterials.EARTH_ARMY_NONBENDER, ArmorItem.Type.CHESTPLATE, Rarity.COMMON, "army_cuirass_heavy");
    public static final RegistryObject<Item> EARTH_ARMY_NONBENDER_LEGGINGS = registerArmor("earth_army_nonbender_leggings", EarthArmorMaterials.EARTH_ARMY_NONBENDER, ArmorItem.Type.LEGGINGS, Rarity.COMMON, "army_tassets_heavy");
    public static final RegistryObject<Item> EARTH_ARMY_NONBENDER_BOOTS = registerArmor("earth_army_nonbender_boots", EarthArmorMaterials.EARTH_ARMY_NONBENDER, ArmorItem.Type.BOOTS, Rarity.COMMON, "army_boots");

    public static final RegistryObject<Item> EARTH_OFFICER_HELMET = registerArmor("earth_officer_helmet", EarthArmorMaterials.EARTH_OFFICER, ArmorItem.Type.HELMET, Rarity.UNCOMMON, CONICAL);
    public static final RegistryObject<Item> EARTH_OFFICER_CHESTPLATE = registerArmor("earth_officer_chestplate", EarthArmorMaterials.EARTH_OFFICER, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON, "army_cuirass_heavy");
    public static final RegistryObject<Item> EARTH_OFFICER_LEGGINGS = registerArmor("earth_officer_leggings", EarthArmorMaterials.EARTH_OFFICER, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON, "army_tassets_heavy");
    public static final RegistryObject<Item> EARTH_OFFICER_BOOTS = registerArmor("earth_officer_boots", EarthArmorMaterials.EARTH_OFFICER, ArmorItem.Type.BOOTS, Rarity.UNCOMMON, "army_boots");

    public static final RegistryObject<Item> OMASHU_LEAF_GREEN_HELMET = registerArmor("omashu_leaf_green_helmet", EarthArmorMaterials.OMASHU_LEAF_GREEN, ArmorItem.Type.HELMET, Rarity.COMMON, CONICAL);
    public static final RegistryObject<Item> OMASHU_LEAF_GREEN_CHESTPLATE = registerArmor("omashu_leaf_green_chestplate", EarthArmorMaterials.OMASHU_LEAF_GREEN, ArmorItem.Type.CHESTPLATE, Rarity.COMMON, "army_cuirass_omashu");
    public static final RegistryObject<Item> OMASHU_LEAF_GREEN_LEGGINGS = registerArmor("omashu_leaf_green_leggings", EarthArmorMaterials.OMASHU_LEAF_GREEN, ArmorItem.Type.LEGGINGS, Rarity.COMMON, "army_tassets");

    public static final RegistryObject<Item> BA_SING_SE_MIXED_HELMET = registerArmor("ba_sing_se_mixed_helmet", EarthArmorMaterials.BA_SING_SE_MIXED, ArmorItem.Type.HELMET, Rarity.COMMON, CONICAL);
    public static final RegistryObject<Item> BA_SING_SE_MIXED_CHESTPLATE = registerArmor("ba_sing_se_mixed_chestplate", EarthArmorMaterials.BA_SING_SE_MIXED, ArmorItem.Type.CHESTPLATE, Rarity.COMMON, "army_cuirass");
    public static final RegistryObject<Item> BA_SING_SE_MIXED_LEGGINGS = registerArmor("ba_sing_se_mixed_leggings", EarthArmorMaterials.BA_SING_SE_MIXED, ArmorItem.Type.LEGGINGS, Rarity.COMMON, "army_tassets");

    public static final RegistryObject<Item> ROYAL_EARTHBENDER_GUARD_HELMET = registerArmor("royal_earthbender_guard_helmet", EarthArmorMaterials.ROYAL_EARTHBENDER_GUARD, ArmorItem.Type.HELMET, Rarity.RARE, "royal_guard_helm");
    public static final RegistryObject<Item> ROYAL_EARTHBENDER_GUARD_CHESTPLATE = registerArmor("royal_earthbender_guard_chestplate", EarthArmorMaterials.ROYAL_EARTHBENDER_GUARD, ArmorItem.Type.CHESTPLATE, Rarity.RARE, "army_cuirass_royal");
    public static final RegistryObject<Item> ROYAL_EARTHBENDER_GUARD_LEGGINGS = registerArmor("royal_earthbender_guard_leggings", EarthArmorMaterials.ROYAL_EARTHBENDER_GUARD, ArmorItem.Type.LEGGINGS, Rarity.RARE, "army_tassets");

    /** Dai Li: the black official's summer hat over a court robe with the emblem rank badge. */
    public static final RegistryObject<Item> DAI_LI_HELMET = registerArmor("dai_li_helmet", EarthArmorMaterials.DAI_LI, ArmorItem.Type.HELMET, Rarity.UNCOMMON, "dai_li_hat");
    public static final RegistryObject<Item> DAI_LI_CHESTPLATE = registerArmor("dai_li_chestplate", EarthArmorMaterials.DAI_LI, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON, "dai_li_robe");
    public static final RegistryObject<Item> DAI_LI_LEGGINGS = registerArmor("dai_li_leggings", EarthArmorMaterials.DAI_LI, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);

    /** Kyoshi Warriors: metal headdress over the white-and-red face paint, armoured green kimono. */
    public static final RegistryObject<Item> KYOSHI_WARRIOR_HELMET = registerArmor("kyoshi_warrior_helmet", EarthArmorMaterials.KYOSHI_WARRIOR, ArmorItem.Type.HELMET, Rarity.UNCOMMON, "kyoshi_headdress");
    public static final RegistryObject<Item> KYOSHI_WARRIOR_CHESTPLATE = registerArmor("kyoshi_warrior_chestplate", EarthArmorMaterials.KYOSHI_WARRIOR, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON, "kyoshi_armor");
    public static final RegistryObject<Item> KYOSHI_WARRIOR_LEGGINGS = registerArmor("kyoshi_warrior_leggings", EarthArmorMaterials.KYOSHI_WARRIOR, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);
    public static final RegistryObject<Item> KYOSHI_WARRIOR_BOOTS = registerArmor("kyoshi_warrior_boots", EarthArmorMaterials.KYOSHI_WARRIOR, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);

    /** Spec 6 conical straw hat = spec 5 farmer / refugee helmet (plan Task 2 ruling). */
    public static final RegistryObject<Item> CONICAL_STRAW_HAT = registerArmor("conical_straw_hat", EarthArmorMaterials.EARTH_FARMER, ArmorItem.Type.HELMET, Rarity.COMMON, "straw_hat");
    public static final RegistryObject<Item> EARTH_FARMER_CHESTPLATE = registerArmor("earth_farmer_chestplate", EarthArmorMaterials.EARTH_FARMER, ArmorItem.Type.CHESTPLATE, Rarity.COMMON, "farmer_tunic");
    public static final RegistryObject<Item> EARTH_FARMER_LEGGINGS = registerArmor("earth_farmer_leggings", EarthArmorMaterials.EARTH_FARMER, ArmorItem.Type.LEGGINGS, Rarity.COMMON, "farmer_trousers");
    public static final RegistryObject<Item> EARTH_FARMER_BOOTS = registerArmor("earth_farmer_boots", EarthArmorMaterials.EARTH_FARMER, ArmorItem.Type.BOOTS, Rarity.COMMON, "straw_sandals");

    /** Metal Clan (Zaofu). Deviation: post-war era, flagged anachronistic (spec 5). */
    public static final RegistryObject<Item> METAL_CLAN_HELMET = registerArmor("metal_clan_helmet", EarthArmorMaterials.METAL_CLAN, ArmorItem.Type.HELMET, Rarity.UNCOMMON, "metal_clan_cap");
    public static final RegistryObject<Item> METAL_CLAN_CHESTPLATE = registerArmor("metal_clan_chestplate", EarthArmorMaterials.METAL_CLAN, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON, "metal_clan_plate");
    public static final RegistryObject<Item> METAL_CLAN_LEGGINGS = registerArmor("metal_clan_leggings", EarthArmorMaterials.METAL_CLAN, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON, "metal_clan_greaves");
    public static final RegistryObject<Item> METAL_CLAN_BOOTS = registerArmor("metal_clan_boots", EarthArmorMaterials.METAL_CLAN, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);

    /** Si Wong sandbenders' head wrap with goggles: immune to sandstorm blindness
     *  ({@code EarthArmorEffects.immuneToDustBlind}); Plan 3B's Dust Cloud and Sand Spout read it. */
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_HELMET = registerArmor("si_wong_sandbender_helmet", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.HELMET, Rarity.UNCOMMON, "sandbender_hood");
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_CHESTPLATE = registerArmor("si_wong_sandbender_chestplate", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON, "sandbender_robe");
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_LEGGINGS = registerArmor("si_wong_sandbender_leggings", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_BOOTS = registerArmor("si_wong_sandbender_boots", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);

    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 4 — melee weapons (earth spec 6). Reach via forge:entity_reach.
    // ---------------------------------------------------------------------------------------
    /** Gow's war hammer, carried in pairs: a heavy iron head that throws a target back. Plan 3B
     *  keys the Earthquake Stomp hammer variant (a hammer strike with extra reach) off it. */
    public static final RegistryObject<Item> WAR_HAMMER = ITEMS.register("war_hammer",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 7.0f, -3.2f, 0.5, 1.0, new Item.Properties()));
    /** A sledgehammer connected to an iron chain: a medium-distance weapon. */
    public static final RegistryObject<Item> HAMMER_AND_CHAIN = ITEMS.register("hammer_and_chain",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 8.0f, -3.4f, 2.0, new Item.Properties()));
    /** Kori Morishita's meteor hammer: two weights on a rope or chain, easily concealed. */
    public static final RegistryObject<Item> METEOR_HAMMER = ITEMS.register("meteor_hammer",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 5.0f, -2.8f, 2.5, new Item.Properties()));
    /** Sickle-type farming implement doubling as a weapon: a real hoe (tills soil). */
    public static final RegistryObject<Item> KAMA = ITEMS.register("kama",
            () -> new HoeItem(Tiers.IRON, 1, -1.0f, new Item.Properties()));
    /** Earth Army issue axe. */
    public static final RegistryObject<Item> EARTH_ARMY_AXE = ITEMS.register("earth_army_axe",
            () -> new AxeItem(Tiers.IRON, 6.0f, -3.1f, new Item.Properties()));
    /** Earth Army issue spear ("spear" is the fire lane's id). */
    public static final RegistryObject<Item> EARTH_ARMY_SPEAR = ITEMS.register("earth_army_spear",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 5.0f, -2.6f, 1.0, new Item.Properties()));
    /** Earth Army polearm: a guandao-style crescent blade on a long haft. */
    public static final RegistryObject<Item> EARTH_ARMY_POLEARM = ITEMS.register("earth_army_polearm",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 7.0f, -3.0f, 1.5, new Item.Properties()));
    /** Dadao: single-edged chopping sword ("dadao" is the fire lane's id). */
    public static final RegistryObject<Item> EARTH_KINGDOM_DADAO = ITEMS.register("earth_kingdom_dadao",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 7.0f, -2.9f, 0.0, new Item.Properties()));
    /** Jet's hook swords: one item per sword; two held together hook for reach (EarthWeaponEvents). */
    public static final RegistryObject<Item> HOOK_SWORD = ITEMS.register("hook_sword",
            () -> new HookSwordItem(Tiers.IRON, 4.0f, -2.2f, new Item.Properties()));
    /** Kyoshi Warrior sidearm. */
    public static final RegistryObject<Item> KYOSHI_KATANA = ITEMS.register("kyoshi_katana",
            () -> new SwordItem(Tiers.IRON, 3, -2.2f, new Item.Properties()));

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
    /** Toph's meteorite bracelet: trembles near a latent metalbender (P-6). */
    public static final RegistryObject<Item> METEORITE_BRACELET = ITEMS.register("meteorite_bracelet",
            () -> new MeteoriteBraceletItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    /** Dai Li kit (P-4): detachable stone hands; the rock-glove technique is Plan 3B's. */
    public static final RegistryObject<Item> ROCK_GLOVES = ITEMS.register("rock_gloves",
            () -> new EarthKitItem(new Item.Properties().stacksTo(1), "tooltip.avatarbending.rock_gloves"));
    /** Dai Li kit (P-4): slide, cling and hang; the rock-shoe technique is Plan 3B's. */
    public static final RegistryObject<Item> ROCK_SHOES = ITEMS.register("rock_shoes",
            () -> new EarthKitItem(new Item.Properties().stacksTo(1), "tooltip.avatarbending.rock_shoes"));
    /** The Pai Sho "Rock" tile: the emblem in miniature; the academy's teaching token. */
    public static final RegistryObject<Item> PAI_SHO_ROCK_TILE = ITEMS.register("pai_sho_rock_tile",
            () -> new EarthKitItem(new Item.Properties().stacksTo(16), "tooltip.avatarbending.pai_sho_rock_tile"));
    /** The Earth Rumble championship belt: a trophy (no cosmetic slot, plan Deviation 7). */
    public static final RegistryObject<Item> EARTH_RUMBLE_BELT = ITEMS.register("earth_rumble_belt",
            () -> new EarthKitItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "tooltip.avatarbending.earth_rumble_belt"));
    /** Plan 3D Task 7 (P-9): the large earth coin - placed as a wall, stacked as a tower, ridden, hurled. */
    public static final RegistryObject<Item> LARGE_EARTH_COIN = ITEMS.register("large_earth_coin",
            () -> new LargeEarthCoinItem(new Item.Properties().stacksTo(4)));
    /** Plan 3D Task 10: the purse of coins, the master's metalbending lesson kit (P-6). */
    public static final RegistryObject<Item> COIN_PURSE = ITEMS.register("coin_purse",
            () -> new CoinPurseItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> JENNAMITE_CRYSTAL = ITEMS.register("jennamite_crystal",
            () -> new BlockItem(EarthBlocks.JENNAMITE_CRYSTAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> CAVE_CRYSTAL = ITEMS.register("cave_crystal",
            () -> new BlockItem(EarthBlocks.CAVE_CRYSTAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> CAVE_CRYSTAL_DORMANT = ITEMS.register("cave_crystal_dormant",
            () -> new BlockItem(EarthBlocks.CAVE_CRYSTAL_DORMANT.get(), new Item.Properties()));
    public static final RegistryObject<Item> CAVE_CRYSTAL_LARGE = ITEMS.register("cave_crystal_large",
            () -> new BlockItem(EarthBlocks.CAVE_CRYSTAL_LARGE.get(), new Item.Properties()));

    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 8 — the badgermole (P-7): never spawns naturally; the egg is for creative play.
    // ---------------------------------------------------------------------------------------
    /** Brown body with the cream of the back stripe and face mask. */
    public static final RegistryObject<Item> BADGERMOLE_SPAWN_EGG = ITEMS.register("badgermole_spawn_egg",
            () -> new ForgeSpawnEggItem(EarthEntities.BADGERMOLE, 0x6B4A2E, 0xEFE8D8, new Item.Properties()));

    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 5 - thrown and defensive kit (earth spec 6)
    // ---------------------------------------------------------------------------------------
    /** Kyoshi's metal war fan: 5 melee damage (iron tier + 2), thrown and returned. */
    public static final RegistryObject<Item> METAL_WAR_FAN = ITEMS.register("metal_war_fan",
            () -> new MetalWarFanItem(Tiers.IRON, 2, -2.0f, new Item.Properties()));
    /** Dai Li kit; looted until the Dai Li exist (P-4). */
    public static final RegistryObject<Item> SURVEYORS_CHAINS = ITEMS.register("surveyors_chains",
            () -> new SurveyorsChainsItem(new Item.Properties().stacksTo(4)));
    /** Kyoshi Warrior retractable wrist shield: a real shield; two raised ones make a shield wall. */
    public static final RegistryObject<Item> WRIST_SHIELD = ITEMS.register("wrist_shield",
            () -> new WristShieldItem(new Item.Properties().durability(250)));
}
