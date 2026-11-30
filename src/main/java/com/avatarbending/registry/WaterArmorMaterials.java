package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

/**
 * The five Water Tribe armor sets (water spec section 4; Plan 2B Task 2, created here per drift
 * D-3). Texture path, per Forge's HumanoidArmorLayer lookup of {@link #getName()} (which MUST be
 * namespaced, see {@link FireArmorMaterials}):
 * {@code avatarbending:textures/models/armor/<setName>_layer_1.png} (helmet, chestplate, boots)
 * and {@code _layer_2.png} (leggings), painted by build_scripts/water/generate_water_armor_textures.py.
 *
 * <p>The equip sound and repair ingredient are suppliers so the enum loads without a vanilla
 * bootstrap (D-3).
 */
public enum WaterArmorMaterials implements ArmorMaterial {
    /** Heavy hooded fur coat with wave designs, fur-trimmed leggings, mukluks. */
    WATER_TRIBE_PARKA("water_tribe_parka", 9, 1, 3, 2, 1, 15, () -> SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0f, 0.0f, 0.0, 0.0, () -> Ingredient.of(Items.LEATHER)),
    /** Gray greaves and bracers each marked with a small white circle; wolf-pattern face paint. */
    SOUTHERN_WARRIOR("southern_warrior", 12, 1, 4, 3, 1, 12, () -> SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0f, 0.0f, 0.025, 0.0, () -> Ingredient.of(Items.BONE)),
    /** Hakoda's invasion force: wolf-head helmet, bracers, greaves. */
    WOLF_ARMOR("wolf_armor", 18, 2, 6, 5, 2, 12, () -> SoundEvents.ARMOR_EQUIP_IRON,
            1.0f, 0.05f, 0.0, 0.0, () -> Ingredient.of(Items.BONE)),
    /** Elite defenders of Agna Qel'a: hood, face mask, three red lines across the forehead. */
    NORTHERN_WATER_WARRIOR("northern_water_warrior", 15, 2, 5, 4, 2, 18, () -> SoundEvents.ARMOR_EQUIP_LEATHER,
            0.5f, 0.0f, 0.0, 0.0, () -> Ingredient.of(Items.LEATHER)),
    /** Giant leaf hat, simple wooden chest and arm guards, loincloth, wrappings, barefoot. */
    FOGGY_SWAMP("foggy_swamp", 6, 0, 2, 1, 0, 15, () -> SoundEvents.ARMOR_EQUIP_GENERIC,
            0.0f, 0.0f, 0.05, 0.25, () -> Ingredient.of(ItemTags.PLANKS));

    private final String setName;
    private final int durabilityMultiplier;
    private final int helmet, chestplate, leggings, boots;
    private final int enchantmentValue;
    private final Supplier<SoundEvent> equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final double movementBonusPerPiece;
    private final double swimBonusPerPiece;
    private final Supplier<Ingredient> repair;

    WaterArmorMaterials(String setName, int durabilityMultiplier, int helmet, int chestplate,
                        int leggings, int boots, int enchantmentValue, Supplier<SoundEvent> equipSound,
                        float toughness, float knockbackResistance, double movementBonusPerPiece,
                        double swimBonusPerPiece, Supplier<Ingredient> repair) {
        this.setName = setName;
        this.durabilityMultiplier = durabilityMultiplier;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.movementBonusPerPiece = movementBonusPerPiece;
        this.swimBonusPerPiece = swimBonusPerPiece;
        this.repair = repair;
    }

    /** The bare set name, e.g. {@code water_tribe_parka}: item id prefix and texture file prefix. */
    public String setName() { return setName; }
    /** MULTIPLY_BASE movement-speed bonus each worn piece adds in its own slot (0 = none). */
    public double movementBonusPerPiece() { return movementBonusPerPiece; }
    /** ADDITION Forge swim-speed bonus each worn piece adds in its own slot (0 = none). */
    public double swimBonusPerPiece() { return swimBonusPerPiece; }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        // Vanilla ArmorMaterials' per-slot base: helmet 11, chest 16, legs 15, boots 13.
        int base = switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
        return base * durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmet;
            case CHESTPLATE -> chestplate;
            case LEGGINGS -> leggings;
            case BOOTS -> boots;
        };
    }

    @Override public int getEnchantmentValue() { return enchantmentValue; }
    @Override public SoundEvent getEquipSound() { return equipSound.get(); }
    @Override public Ingredient getRepairIngredient() { return repair.get(); }
    @Override public String getName() { return AvatarBending.MODID + ":" + setName; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockbackResistance; }
}
