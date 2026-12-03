package com.avatarbending.item.water;

import com.avatarbending.item.SculptedArmor;
import com.avatarbending.registry.WaterArmorMaterials;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;

import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * A Water Tribe armor piece (water spec 4): vanilla armor plus the set's canon behaviour. The
 * parka's mukluks walk on powder snow; the Southern kit and the Foggy Swamp set add movement speed
 * (and the swamp set swim speed) in the piece's own slot. Freeze immunity is data: the parka and
 * Northern warrior pieces are in {@code #minecraft:freeze_immune_wearables}.
 */
public class WaterArmorItem extends ArmorItem implements SculptedArmor {
    public static final String GEOMETRY = "water_gear";

    private static final Map<ArmorItem.Type, UUID> BONUS_IDS = new EnumMap<>(Map.of(
            ArmorItem.Type.HELMET, UUID.fromString("5b0c7a41-8f3e-4b8e-9a51-6f0e2d1c3a01"),
            ArmorItem.Type.CHESTPLATE, UUID.fromString("5b0c7a41-8f3e-4b8e-9a51-6f0e2d1c3a02"),
            ArmorItem.Type.LEGGINGS, UUID.fromString("5b0c7a41-8f3e-4b8e-9a51-6f0e2d1c3a03"),
            ArmorItem.Type.BOOTS, UUID.fromString("5b0c7a41-8f3e-4b8e-9a51-6f0e2d1c3a04")));

    /** Built lazily: ForgeMod.SWIM_SPEED is resolved after items are constructed. */
    private Multimap<Attribute, AttributeModifier> withBonus;

    public WaterArmorItem(WaterArmorMaterials material, ArmorItem.Type type, Properties properties) {
        super(material, type, properties);
    }

    /**
     * Sculpted style (build_scripts/water/generate_water_headgear.py): the Southern warrior's hair, wolf tail and
     * face paint, its fur-collared parka, the Foggy Swamp hat; null for vanilla's model.
     */
    @Override
    @Nullable
    public String sculptStyle() {
        if (getType() == ArmorItem.Type.CHESTPLATE) {
            return waterMaterial() == WaterArmorMaterials.SOUTHERN_WARRIOR ? "southern_parka" : null;
        }
        if (getType() != ArmorItem.Type.HELMET) return null;
        return switch (waterMaterial()) {
            case SOUTHERN_WARRIOR -> "southern_face_paint";
            case FOGGY_SWAMP -> "leaf_brim_hat";
            default -> null;
        };
    }

    @Override
    public String sculptGeometry() {
        return GEOMETRY;
    }

    @Override
    @Nullable
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        String style = sculptStyle();
        if (style == null || slot != getEquipmentSlot()) return null;
        return getType() == ArmorItem.Type.CHESTPLATE
                ? SculptedArmor.garmentTexture(style, getMaterial().getName())
                : SculptedArmor.headgearTexture(style, getMaterial().getName());
    }

    public WaterArmorMaterials waterMaterial() {
        return (WaterArmorMaterials) getMaterial();
    }

    /** Mukluks: Water Tribe fur boots carry their wearer over powder snow like leather boots. */
    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return waterMaterial() == WaterArmorMaterials.WATER_TRIBE_PARKA && getType() == ArmorItem.Type.BOOTS;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != getType().getSlot()) return base;
        double speed = waterMaterial().movementBonusPerPiece();
        double swim = waterMaterial().swimBonusPerPiece();
        if (speed <= 0.0 && swim <= 0.0) return base;
        if (withBonus == null) {
            UUID id = BONUS_IDS.get(getType());
            ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
            builder.putAll(base);
            if (speed > 0.0) {
                builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, "Water armor movement",
                        speed, AttributeModifier.Operation.MULTIPLY_BASE));
            }
            if (swim > 0.0) {
                builder.put(ForgeMod.SWIM_SPEED.get(), new AttributeModifier(id, "Water armor swimming",
                        swim, AttributeModifier.Operation.ADDITION));
            }
            withBonus = builder.build();
        }
        return withBonus;
    }
}
