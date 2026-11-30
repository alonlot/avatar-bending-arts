package com.avatarbending.item.air;

import com.avatarbending.AvatarBending;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * R-ARMOR / Air spec line 356: Air Nomads wear no armour. One cloth material, 1 defense on the
 * chest, 0 elsewhere. The value of the clothes is the set bonus (see AirClothing), not protection.
 */
public enum AirClothMaterial implements ArmorMaterial {
    INSTANCE;

    private static final int DURABILITY_MULTIPLIER = 5;

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        // Same base durabilities as leather (helmet 11, chest 16, legs 15, boots 13) per slot.
        int base = switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
        return base * DURABILITY_MULTIPLIER;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return type == ArmorItem.Type.CHESTPLATE ? 1 : 0;
    }

    @Override public int getEnchantmentValue() { return 15; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.WHITE_WOOL); }
    /** Namespaced: Forge's armor layer splits "domain:name" into the texture domain. */
    @Override public String getName() { return AvatarBending.MODID + ":air_cloth"; }
    @Override public float getToughness() { return 0f; }
    @Override public float getKnockbackResistance() { return 0f; }
}
