package com.avatarbending.item.water;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/** Water Tribe weapon materials (water spec 5): bone, and the harder whale tooth. */
public enum WaterToolTiers implements Tier {
    BONE(180, 4.0f, 1.0f, 1, 14),
    WHALE_TOOTH(320, 5.0f, 2.0f, 2, 12);

    private final int uses;
    private final float speed;
    private final float damageBonus;
    private final int level;
    private final int enchantmentValue;

    WaterToolTiers(int uses, float speed, float damageBonus, int level, int enchantmentValue) {
        this.uses = uses;
        this.speed = speed;
        this.damageBonus = damageBonus;
        this.level = level;
        this.enchantmentValue = enchantmentValue;
    }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return damageBonus; }
    @Override public int getLevel() { return level; }
    @Override public int getEnchantmentValue() { return enchantmentValue; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.BONE); }
}
