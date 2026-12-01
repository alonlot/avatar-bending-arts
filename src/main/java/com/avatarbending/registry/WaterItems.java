package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.item.water.BattleClubItem;
import com.avatarbending.item.water.BetrothalItem;
import com.avatarbending.item.water.BoneSpearItem;
import com.avatarbending.item.water.BoomerangItem;
import com.avatarbending.item.water.FlowerStarItem;
import com.avatarbending.item.water.JawBladeItem;
import com.avatarbending.item.water.SpiritOasisVialItem;
import com.avatarbending.item.water.SwampSkiffItem;
import com.avatarbending.item.water.TangleMineItem;
import com.avatarbending.item.water.WaterArmorItem;
import com.avatarbending.item.water.WaterArmorSets;
import com.avatarbending.item.water.WaterFoodItem;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.item.water.WaterToolTiers;
import com.avatarbending.item.water.WolfShieldItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every Water Tribe item (Plans B and C). Each entry appears in the Water Tribes creative tab. */
public final class WaterItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    /** The water skin (water spec 5): 8 bendable charges, the contract item Plan A/D look up by id. */
    public static final RegistryObject<Item> WATER_SKIN = ITEMS.register("water_skin",
            () -> new WaterSkinItem(new Item.Properties().stacksTo(1)));

    static {
        // Plan D's seam (ruling R-T1-2): install the real skin accessors once, when the registry loads.
        WaterPlanHooks.setSkin(WaterSkinItem.HOOK);
        // Plan A's seam (drift D-5): the full Northern Water Warrior set feeds the night chi bonus.
        WaterChiSampler.setNorthernWarriorSetCheck(WaterArmorSets::isNorthernWarriorFullSet);
    }

    // ---- Plan B Task 2: the five Water Tribe armor sets (water spec section 4) ----
    // One literal line per piece (drift D-4): AbilityLangTest scans registry/*.java for register*("name").
    private static final Map<String, RegistryObject<Item>> ARMOR = new LinkedHashMap<>();

    private static RegistryObject<Item> registerArmor(String id, WaterArmorMaterials m, ArmorItem.Type t) {
        if (!id.equals(m.setName() + "_" + t.getName())) throw new IllegalStateException("armor id " + id);
        RegistryObject<Item> item = ITEMS.register(id, () -> new WaterArmorItem(m, t, new Item.Properties()));
        ARMOR.put(id, item);
        return item;
    }

    static {
        registerArmor("water_tribe_parka_helmet", WaterArmorMaterials.WATER_TRIBE_PARKA, ArmorItem.Type.HELMET);
        registerArmor("water_tribe_parka_chestplate", WaterArmorMaterials.WATER_TRIBE_PARKA, ArmorItem.Type.CHESTPLATE);
        registerArmor("water_tribe_parka_leggings", WaterArmorMaterials.WATER_TRIBE_PARKA, ArmorItem.Type.LEGGINGS);
        registerArmor("water_tribe_parka_boots", WaterArmorMaterials.WATER_TRIBE_PARKA, ArmorItem.Type.BOOTS);
        registerArmor("southern_warrior_helmet", WaterArmorMaterials.SOUTHERN_WARRIOR, ArmorItem.Type.HELMET);
        registerArmor("southern_warrior_chestplate", WaterArmorMaterials.SOUTHERN_WARRIOR, ArmorItem.Type.CHESTPLATE);
        registerArmor("southern_warrior_leggings", WaterArmorMaterials.SOUTHERN_WARRIOR, ArmorItem.Type.LEGGINGS);
        registerArmor("southern_warrior_boots", WaterArmorMaterials.SOUTHERN_WARRIOR, ArmorItem.Type.BOOTS);
        registerArmor("wolf_armor_helmet", WaterArmorMaterials.WOLF_ARMOR, ArmorItem.Type.HELMET);
        registerArmor("wolf_armor_chestplate", WaterArmorMaterials.WOLF_ARMOR, ArmorItem.Type.CHESTPLATE);
        registerArmor("wolf_armor_leggings", WaterArmorMaterials.WOLF_ARMOR, ArmorItem.Type.LEGGINGS);
        registerArmor("wolf_armor_boots", WaterArmorMaterials.WOLF_ARMOR, ArmorItem.Type.BOOTS);
        registerArmor("northern_water_warrior_helmet", WaterArmorMaterials.NORTHERN_WATER_WARRIOR, ArmorItem.Type.HELMET);
        registerArmor("northern_water_warrior_chestplate", WaterArmorMaterials.NORTHERN_WATER_WARRIOR, ArmorItem.Type.CHESTPLATE);
        registerArmor("northern_water_warrior_leggings", WaterArmorMaterials.NORTHERN_WATER_WARRIOR, ArmorItem.Type.LEGGINGS);
        registerArmor("northern_water_warrior_boots", WaterArmorMaterials.NORTHERN_WATER_WARRIOR, ArmorItem.Type.BOOTS);
        registerArmor("foggy_swamp_helmet", WaterArmorMaterials.FOGGY_SWAMP, ArmorItem.Type.HELMET);
        registerArmor("foggy_swamp_chestplate", WaterArmorMaterials.FOGGY_SWAMP, ArmorItem.Type.CHESTPLATE);
        registerArmor("foggy_swamp_leggings", WaterArmorMaterials.FOGGY_SWAMP, ArmorItem.Type.LEGGINGS);
        registerArmor("foggy_swamp_boots", WaterArmorMaterials.FOGGY_SWAMP, ArmorItem.Type.BOOTS);
    }

    /** helmet/chestplate/leggings/boots ids of all five sets, in registration order. Plan C loots by these. */
    public static final List<String> ARMOR_IDS = List.copyOf(ARMOR.keySet());

    public static RegistryObject<Item> armor(String id) {
        RegistryObject<Item> item = ARMOR.get(id);
        if (item == null) throw new IllegalArgumentException("unknown water armor piece " + id);
        return item;
    }

    // ---- Plan B Task 4: bone-headed spear and the notched wolf shield (water spec 4, 5) ----
    public static final RegistryObject<Item> BONE_SPEAR = ITEMS.register("bone_spear",
            () -> new BoneSpearItem(WaterToolTiers.BONE, new Item.Properties()));
    public static final RegistryObject<Item> WOLF_SHIELD = ITEMS.register("wolf_shield",
            () -> new WolfShieldItem(new Item.Properties().durability(420)));

    // ---- Plan B Task 6: thrown weapons (water spec 5) ----
    public static final RegistryObject<Item> BOOMERANG = ITEMS.register("boomerang",
            () -> new BoomerangItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FLOWER_STAR = ITEMS.register("flower_star",
            () -> new FlowerStarItem(new Item.Properties().stacksTo(16)));

    // ---- Plan B Task 5: village weapons (water spec 5) ----
    /** Polar bear femur, heavy ball head, and the hooking notch that disarms. */
    public static final RegistryObject<Item> BATTLE_CLUB = ITEMS.register("battle_club",
            () -> new BattleClubItem(WaterToolTiers.BONE, new Item.Properties()));
    /** Arctic wolf jawbone and teeth: an intruder detector while held. */
    public static final RegistryObject<Item> JAW_BLADE = ITEMS.register("jaw_blade",
            () -> new JawBladeItem(WaterToolTiers.BONE, new Item.Properties()));
    /** Made from the tooth of a whale dolphin. */
    public static final RegistryObject<Item> WHALE_TOOTH_SCIMITAR = ITEMS.register("whale_tooth_scimitar",
            () -> new SwordItem(WaterToolTiers.WHALE_TOOTH, 3, -2.4f, new Item.Properties()));
    /** Machete with whale teeth set along the dull side of the blade. */
    public static final RegistryObject<Item> WHALE_TOOTH_MACHETE = ITEMS.register("whale_tooth_machete",
            () -> new SwordItem(WaterToolTiers.WHALE_TOOTH, 2, -2.2f, new Item.Properties()));
    /** Blue-and-white blade, medium white handle. */
    public static final RegistryObject<Item> WATER_TRIBE_AXE = ITEMS.register("water_tribe_axe",
            () -> new AxeItem(WaterToolTiers.WHALE_TOOTH, 5.0f, -3.0f, new Item.Properties()));

    // ---- Plan B Task 8: travel and provisions (water spec 5; the water skin is above, drift D-11) ----
    // WaterFoodItem(properties, chi restored to a waterbender, ticks of warmth, returns a bowl)
    /** The tribe's favorite. */
    public static final RegistryObject<Item> SEA_PRUNES = ITEMS.register("sea_prunes",
            () -> new WaterFoodItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(3).saturationMod(0.4f).build()), 8.0f, 600, false));
    public static final RegistryObject<Item> SEAWEED_BREAD = ITEMS.register("seaweed_bread",
            () -> new WaterFoodItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(5).saturationMod(0.6f).build()), 4.0f, 1200, false));
    public static final RegistryObject<Item> SEAWEED_NOODLES = ITEMS.register("seaweed_noodles",
            () -> new WaterFoodItem(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder()
                    .nutrition(6).saturationMod(0.7f).build()), 6.0f, 2400, true));
    public static final RegistryObject<Item> SEAWEED_COOKIES = ITEMS.register("seaweed_cookies",
            () -> new WaterFoodItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(2).saturationMod(0.1f).fast().build()), 3.0f, 300, false));
    /** Foggy Swamp skiff: a flat raft hull a waterbender propels faster (ruling B-12). */
    public static final RegistryObject<Item> SWAMP_SKIFF = ITEMS.register("swamp_skiff",
            () -> new SwampSkiffItem(new Item.Properties().stacksTo(1)));

    // ---- Plan B Task 7: Hakoda's tangle mine and the portable water pump (water spec 5) ----
    public static final RegistryObject<Item> TANGLE_MINE = ITEMS.register("tangle_mine",
            () -> new TangleMineItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PORTABLE_WATER_PUMP = ITEMS.register("portable_water_pump",
            () -> new BlockItem(WaterBlocks.PORTABLE_WATER_PUMP.get(), new Item.Properties()));

    // ---- Plan B Task 11: the ice-dodging lane markers ----
    public static final RegistryObject<Item> ICE_DODGING_START = ITEMS.register("ice_dodging_start",
            () -> new BlockItem(WaterBlocks.ICE_DODGING_START.get(), new Item.Properties()));
    public static final RegistryObject<Item> ICE_DODGING_FINISH = ITEMS.register("ice_dodging_finish",
            () -> new BlockItem(WaterBlocks.ICE_DODGING_FINISH.get(), new Item.Properties()));

    // ---- Plan B Task 9 ----
    public static final RegistryObject<Item> SPIRIT_OASIS_SPRING = ITEMS.register("spirit_oasis_spring",
            () -> new net.minecraft.world.item.BlockItem(WaterBlocks.SPIRIT_OASIS_SPRING.get(),
                    new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> SPIRIT_OASIS_VIAL = ITEMS.register("spirit_oasis_vial",
            () -> new SpiritOasisVialItem(new Item.Properties().stacksTo(1)
                    .rarity(net.minecraft.world.item.Rarity.EPIC)));

    // ---- Plan B Task 10: betrothal (water spec 5, 6) ----
    public static final RegistryObject<Item> BETROTHAL_NECKLACE = ITEMS.register("betrothal_necklace",
            () -> new BetrothalItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BETROTHAL_ARMBAND = ITEMS.register("betrothal_armband",
            () -> new BetrothalItem(new Item.Properties().stacksTo(1)));

    private WaterItems() {}
}
