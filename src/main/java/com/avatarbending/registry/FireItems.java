package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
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
    public static final RegistryObject<Item> DRAGON_OFFERING_ALTAR = ITEMS.register(
            "dragon_offering_altar",
            () -> new BlockItem(FireBlocks.DRAGON_OFFERING_ALTAR.get(), new Item.Properties()));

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
    // ModItems, Ruling R12). Each carries its ability id by string (Ruling R6); since the Plan 1D
    // merge every one resolves to a registered fire family root of the same tier (pinned by
    // FireScrollResourcesTest / FireScrollGameTests). Novice and Adept scrolls are loot-tabled; the three Master scrolls are
    // registered but deliberately in NO loot table (Fire spec section 2: master NPC only; master
    // spec 8.5) and are reachable only by /give.
    // The registry name is spelled out in full at each call (registerScroll("scroll_<x>", ...)) so
    // AbilityLangTest's source scan of register*("name") calls sees every item (merge with Plan 1D).
    private static RegistryObject<Item> registerScroll(String itemName, String abilityId) {
        return ITEMS.register(itemName,
                () -> new com.avatarbending.item.ScrollItem(new Item.Properties().stacksTo(1),
                        "avatarbending:" + abilityId));
    }

    // Novice
    public static final RegistryObject<Item> SCROLL_FIRE_STREAM = registerScroll("scroll_fire_stream", "fire_stream");
    public static final RegistryObject<Item> SCROLL_FIREBALL_BARRAGE = registerScroll("scroll_fireball_barrage", "fireball_barrage");
    public static final RegistryObject<Item> SCROLL_FLAME_KNIVES = registerScroll("scroll_flame_knives", "flame_knives");
    public static final RegistryObject<Item> SCROLL_BLAZING_RING = registerScroll("scroll_blazing_ring", "blazing_ring");

    // Adept
    public static final RegistryObject<Item> SCROLL_FIRE_WHIP = registerScroll("scroll_fire_whip", "fire_whip");
    public static final RegistryObject<Item> SCROLL_FIRE_BLADE = registerScroll("scroll_fire_blade", "fire_blade");
    public static final RegistryObject<Item> SCROLL_FLAME_SHIELD = registerScroll("scroll_flame_shield", "flame_shield");
    public static final RegistryObject<Item> SCROLL_LEG_FORMS = registerScroll("scroll_leg_forms", "leg_forms");
    public static final RegistryObject<Item> SCROLL_FLAME_CHARGE = registerScroll("scroll_flame_charge", "flame_charge");

    // Master: registered for data completeness only; never loot-tabled
    public static final RegistryObject<Item> SCROLL_FIRE_BREATHING = registerScroll("scroll_fire_breathing", "fire_breathing");
    public static final RegistryObject<Item> SCROLL_JET_PROPULSION = registerScroll("scroll_jet_propulsion", "jet_propulsion");
    public static final RegistryObject<Item> SCROLL_LIGHTNING = registerScroll("scroll_lightning", "lightning");
    public static final RegistryObject<Item> SCROLL_COMBUSTION = registerScroll("scroll_combustion", "combustion");

    // Plan 1E Task 9: armor (Fire spec sections 4 and 5; the plan's ModItems additions, Ruling R12).
    // 5 sets x 4 pieces + the two regalia headpieces = 22 items. One registerArmor line per piece
    // (names spelled out in full so AbilityLangTest's register*("name") source scan sees each);
    // nothing else references the pieces by field. No crafting recipes
    // (the brief adds none): worn armor is for loot, /give and later quest rewards.
    private static void registerArmor(String name, FireArmorMaterials material, ArmorItem.Type type,
                              boolean fireResistant, Rarity rarity) {
        // sculpted 3D headgear (client.gear.SculptedGear) for these helmets only; other pieces stay vanilla-model
        String style = switch (name) {
            case "imperial_firebender_helmet" -> "imperial_helmet";
            case "fire_lord_headpiece" -> "fire_lord_crown";
            case "crown_prince_headpiece" -> "crown_prince_crown";
            case "fire_sage_helmet" -> "fire_sage_headpiece";
            case "fire_army_heavy_helmet" -> "fire_army_heavy_helmet";
            case "fire_army_light_helmet" -> "fire_army_light_helmet";
            case "yuyan_archer_helmet" -> "yuyan_headband";
            default -> null;
        };
        ITEMS.register(name, () -> {
            Item.Properties props = new Item.Properties().rarity(rarity);
            if (fireResistant) props.fireResistant();
            return new com.avatarbending.item.fire.FireArmorItem(material, type, props, style);
        });
    }

    static {
        // Fire Army light is "fire-resistant" in the spec's armor table; read narrowly as the item
        // property (survives fire and lava as a dropped item). No damage reduction is invented.
        registerArmor("fire_army_light_helmet", FireArmorMaterials.FIRE_ARMY_LIGHT, ArmorItem.Type.HELMET, true, Rarity.COMMON);
        registerArmor("fire_army_light_chestplate", FireArmorMaterials.FIRE_ARMY_LIGHT, ArmorItem.Type.CHESTPLATE, true, Rarity.COMMON);
        registerArmor("fire_army_light_leggings", FireArmorMaterials.FIRE_ARMY_LIGHT, ArmorItem.Type.LEGGINGS, true, Rarity.COMMON);
        registerArmor("fire_army_light_boots", FireArmorMaterials.FIRE_ARMY_LIGHT, ArmorItem.Type.BOOTS, true, Rarity.COMMON);
        registerArmor("fire_army_heavy_helmet", FireArmorMaterials.FIRE_ARMY_HEAVY, ArmorItem.Type.HELMET, false, Rarity.COMMON);
        registerArmor("fire_army_heavy_chestplate", FireArmorMaterials.FIRE_ARMY_HEAVY, ArmorItem.Type.CHESTPLATE, false, Rarity.COMMON);
        registerArmor("fire_army_heavy_leggings", FireArmorMaterials.FIRE_ARMY_HEAVY, ArmorItem.Type.LEGGINGS, false, Rarity.COMMON);
        registerArmor("fire_army_heavy_boots", FireArmorMaterials.FIRE_ARMY_HEAVY, ArmorItem.Type.BOOTS, false, Rarity.COMMON);
        registerArmor("imperial_firebender_helmet", FireArmorMaterials.IMPERIAL_FIREBENDER, ArmorItem.Type.HELMET, false, Rarity.COMMON);
        registerArmor("imperial_firebender_chestplate", FireArmorMaterials.IMPERIAL_FIREBENDER, ArmorItem.Type.CHESTPLATE, false, Rarity.COMMON);
        registerArmor("imperial_firebender_leggings", FireArmorMaterials.IMPERIAL_FIREBENDER, ArmorItem.Type.LEGGINGS, false, Rarity.COMMON);
        registerArmor("imperial_firebender_boots", FireArmorMaterials.IMPERIAL_FIREBENDER, ArmorItem.Type.BOOTS, false, Rarity.COMMON);
        registerArmor("yuyan_archer_helmet", FireArmorMaterials.YUYAN_ARCHER, ArmorItem.Type.HELMET, false, Rarity.COMMON);
        registerArmor("yuyan_archer_chestplate", FireArmorMaterials.YUYAN_ARCHER, ArmorItem.Type.CHESTPLATE, false, Rarity.COMMON);
        registerArmor("yuyan_archer_leggings", FireArmorMaterials.YUYAN_ARCHER, ArmorItem.Type.LEGGINGS, false, Rarity.COMMON);
        registerArmor("yuyan_archer_boots", FireArmorMaterials.YUYAN_ARCHER, ArmorItem.Type.BOOTS, false, Rarity.COMMON);
        registerArmor("fire_sage_helmet", FireArmorMaterials.FIRE_SAGE, ArmorItem.Type.HELMET, false, Rarity.COMMON);
        registerArmor("fire_sage_chestplate", FireArmorMaterials.FIRE_SAGE, ArmorItem.Type.CHESTPLATE, false, Rarity.COMMON);
        registerArmor("fire_sage_leggings", FireArmorMaterials.FIRE_SAGE, ArmorItem.Type.LEGGINGS, false, Rarity.COMMON);
        registerArmor("fire_sage_boots", FireArmorMaterials.FIRE_SAGE, ArmorItem.Type.BOOTS, false, Rarity.COMMON);
        registerArmor("fire_lord_headpiece", FireArmorMaterials.FIRE_LORD_HEADPIECE, ArmorItem.Type.HELMET,
                false, Rarity.EPIC);
        registerArmor("crown_prince_headpiece", FireArmorMaterials.CROWN_PRINCE_HEADPIECE, ArmorItem.Type.HELMET,
                false, Rarity.RARE);
    }

    // Plan 1E Task 10: weapons (Fire spec section 5; the plan's ModItems additions, Ruling R12).
    // Stats are the plan's draft rebalanced against vanilla: no weapon out-hits a netherite sword's 8
    // per swing except the kanabo, a slow club (10 at 0.8 speed, a netherite axe's 10 at 1.0).
    // damage = the value below + Tiers.IRON's 2.0 bonus + the player's base 1.0.
    //   dao 5 @1.8 (a firebender adds +2 and ignites) | dadao 8 @1.2 | spear 6 @1.4 +1 reach
    //   jii 7 @1.2 +1 reach | kanabo 10 @0.8
    // Reach uses Forge's ENTITY_REACH attribute (the draft claimed 1.20.1 had none).
    public static final RegistryObject<Item> FIRE_DAO = ITEMS.register("fire_dao",
            () -> new com.avatarbending.item.FireDaoItem(Tiers.IRON, 2, -2.2f, new Item.Properties()));

    public static final RegistryObject<Item> DADAO = ITEMS.register("dadao",
            () -> new com.avatarbending.item.HeavyWeaponItem(Tiers.IRON, 5.0f, -2.8f, 0.0, new Item.Properties()));

    public static final RegistryObject<Item> SPEAR = ITEMS.register("spear",
            () -> new com.avatarbending.item.HeavyWeaponItem(Tiers.IRON, 3.0f, -2.6f, 1.0, new Item.Properties()));

    public static final RegistryObject<Item> JII = ITEMS.register("jii",
            () -> new com.avatarbending.item.HeavyWeaponItem(Tiers.IRON, 4.0f, -2.8f, 1.0, new Item.Properties()));

    public static final RegistryObject<Item> KANABO = ITEMS.register("kanabo",
            () -> new com.avatarbending.item.HeavyWeaponItem(Tiers.IRON, 7.0f, -3.2f, 0.0, new Item.Properties()));

    // Yuyan Archers' composite bow: a plain BowItem (400 uses) whose model carries pull/pulling stages.
    public static final RegistryObject<Item> COMPOSITE_BOW = ITEMS.register("composite_bow",
            () -> new net.minecraft.world.item.BowItem(new Item.Properties().durability(400)));

    public static final RegistryObject<Item> FLAMING_ARROW = ITEMS.register("flaming_arrow",
            () -> new com.avatarbending.item.FlamingArrowItem(new Item.Properties()));

    public static final RegistryObject<Item> STILETTO = ITEMS.register("stiletto",
            () -> new com.avatarbending.item.StilettoItem(new Item.Properties().stacksTo(16)));

    // Festival goods, knives and the chili (Fire spec section 5).
    public static final RegistryObject<Item> POISON_KNIFE = ITEMS.register("poison_knife",
            () -> new com.avatarbending.item.festival.PoisonKnifeItem(new Item.Properties()));

    public static final RegistryObject<Item> PEARL_HANDLED_DAGGER = ITEMS.register("pearl_handled_dagger",
            () -> new com.avatarbending.item.festival.PearlHandledDaggerItem(new Item.Properties()));

    public static final RegistryObject<Item> KABUKI_MASK = ITEMS.register("kabuki_mask",
            () -> new com.avatarbending.item.festival.KabukiMaskItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> PAPER_DRAGON = ITEMS.register("paper_dragon",
            () -> new com.avatarbending.item.festival.PaperDragonItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> FIRE_FLAKES = ITEMS.register("fire_flakes",
            () -> new com.avatarbending.item.festival.SpicyFoodItem(new Item.Properties().food(
                    new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3f)
                            .fast().effect(() -> new net.minecraft.world.effect.MobEffectInstance(
                                    net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 200), 1.0f)
                            .build()), false));

    public static final RegistryObject<Item> CHILI = ITEMS.register("chili",
            () -> new com.avatarbending.item.festival.SpicyFoodItem(new Item.Properties().food(
                    new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationMod(0.2f)
                            .alwaysEat().build()), true));

    private FireItems() {}
}
