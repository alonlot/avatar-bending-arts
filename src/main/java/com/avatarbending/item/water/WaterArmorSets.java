package com.avatarbending.item.water;

import com.avatarbending.registry.WaterArmorMaterials;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Full-set checks. {@link #isNorthernWarriorFullSet} is installed into Plan A's seam
 * {@code WaterChiSampler.setNorthernWarriorSetCheck} from {@code WaterItems}' static initialiser
 * (drift D-5), which feeds {@code WaterChiConditions.Inputs.northernWarriorArmorAtNight}
 * (water spec 4: the bending-tier set, bonuses to construct size and chi regen at night).
 */
public final class WaterArmorSets {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private WaterArmorSets() {}

    public static boolean wearsFullSet(LivingEntity entity, WaterArmorMaterials material) {
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem armor) || armor.getMaterial() != material) return false;
        }
        return true;
    }

    public static boolean isNorthernWarriorFullSet(LivingEntity entity) {
        return wearsFullSet(entity, WaterArmorMaterials.NORTHERN_WATER_WARRIOR);
    }
}
