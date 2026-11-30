package com.avatarbending.registry;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Earth spec 5. Texture path: Forge's HumanoidArmorLayer#getArmorResource resolves
 * {@code getName()} = "avatarbending:x" to {@code avatarbending:textures/models/armor/x_layer_1.png}
 * (layer_2 for leggings) — verified in the 47.4.23 HumanoidArmorLayer patch.
 */
public enum EarthArmorMaterials implements ArmorMaterial {
    /** Earth Army bender: specially-armoured conical helmet with the emblem; green, beige, yellow; often barefoot. */
    EARTH_ARMY_BENDER("earth_army_bender", 14, 2, 5, 4, 0, 12, SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, Items.IRON_INGOT, true),
    /** Earth Army nonbender: conical helmet over a headdress, more heavily protected, wears boots; olive drab. */
    EARTH_ARMY_NONBENDER("earth_army_nonbender", 18, 2, 6, 5, 2, 10, SoundEvents.ARMOR_EQUIP_IRON, 1.0f, 0f, Items.IRON_INGOT, false),
    /** Officers wear yellow armor instead of the standard green. Aura buff to Earth Kingdom NPCs: no-op until NPCs exist (P-4). */
    EARTH_OFFICER("earth_officer", 20, 3, 6, 5, 2, 14, SoundEvents.ARMOR_EQUIP_GOLD, 1.0f, 0f, Items.GOLD_INGOT, true),
    /** Cosmetic bender-set variant: Omashu leaf green. */
    OMASHU_LEAF_GREEN("omashu_leaf_green", 14, 2, 5, 4, 0, 12, SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, Items.IRON_INGOT, true),
    /** Cosmetic bender-set variant: Ba Sing Se troops in dark green, light green, brown and yellow. */
    BA_SING_SE_MIXED("ba_sing_se_mixed", 14, 2, 5, 4, 0, 12, SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, Items.IRON_INGOT, true),
    /** Royal Earthbender Guards: elite palace troops of Ba Sing Se; rarest military set. */
    ROYAL_EARTHBENDER_GUARD("royal_earthbender_guard", 24, 3, 7, 5, 0, 15, SoundEvents.ARMOR_EQUIP_IRON, 2.0f, 0.1f, Items.IRON_INGOT, true),
    /** Dai Li: Qing-Mandarin court robe with the emblem rank badge, black official's summer hat; low armour. */
    DAI_LI("dai_li", 10, 1, 3, 2, 0, 18, SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, Items.LEATHER, false),
    /** Kyoshi Warriors: armored green kimono, metal headdress, white-faced makeup; parry and counter, not raw armour. */
    KYOSHI_WARRIOR("kyoshi_warrior", 15, 2, 4, 3, 1, 16, SoundEvents.ARMOR_EQUIP_CHAIN, 0f, 0f, Items.IRON_INGOT, false),
    /** Si Wong sandbenders: head wraps and goggles; tan and brown with some traditional green. */
    SI_WONG_SANDBENDER("si_wong_sandbender", 11, 1, 3, 2, 1, 12, SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, Items.LEATHER, false),
    /** Farmer / refugee: conical straw hat secured with a string, simple greens and browns. */
    EARTH_FARMER("earth_farmer", 6, 1, 2, 1, 1, 15, SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, Items.WHEAT, false),
    /** Metal Clan (Zaofu). Deviation: post-war era, flagged anachronistic (spec 5). */
    METAL_CLAN("metal_clan", 22, 2, 6, 5, 2, 12, SoundEvents.ARMOR_EQUIP_IRON, 1.5f, 0f, Items.IRON_INGOT, false);

    /** Vanilla's per-slot base durability, in HELMET, CHESTPLATE, LEGGINGS, BOOTS order. */
    private static final int[] BASE_DURABILITY = {11, 16, 15, 13};

    private final String name;
    private final int durabilityMultiplier;
    private final int[] defense;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final ItemLike repair;
    private final boolean benderHelmet;

    EarthArmorMaterials(String name, int durabilityMultiplier, int helmet, int chest, int legs, int boots,
                        int enchantmentValue, SoundEvent equipSound, float toughness,
                        float knockbackResistance, ItemLike repair, boolean benderHelmet) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defense = new int[]{helmet, chest, legs, boots};
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repair = repair;
        this.benderHelmet = benderHelmet;
    }

    private static int index(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 0;
            case CHESTPLATE -> 1;
            case LEGGINGS -> 2;
            case BOOTS -> 3;
        };
    }

    /** True for the bending-troop helmets that can be raised against fire (earth spec 5). */
    public boolean benderHelmet() { return benderHelmet; }

    @Override public int getDurabilityForType(ArmorItem.Type type) { return BASE_DURABILITY[index(type)] * durabilityMultiplier; }
    @Override public int getDefenseForType(ArmorItem.Type type) { return defense[index(type)]; }
    @Override public int getEnchantmentValue() { return enchantmentValue; }
    @Override public SoundEvent getEquipSound() { return equipSound; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(repair); }
    @Override public String getName() { return "avatarbending:" + name; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockbackResistance; }
}
