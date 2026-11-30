package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.earth.EarthKitItem;
import com.avatarbending.item.earth.EarthMeleeWeaponItem;
import com.avatarbending.item.earth.HookSwordItem;
import com.avatarbending.item.earth.MeteoriteIngotItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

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
}
