package com.avatarbending.item.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirClothing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One piece of an Air Nomad garment. The garment picks the texture (monk vs nun: same stats). */
public class AirClothingItem extends ArmorItem {
    private final AirClothing.Garment garment;

    public AirClothingItem(ArmorItem.Type type, AirClothing.Garment garment, Properties properties) {
        super(AirClothMaterial.INSTANCE, type, properties);
        this.garment = garment;
    }

    public AirClothing.Garment garment() { return garment; }

    /**
     * Forge's HumanoidArmorLayer.getArmorResource calls this with the default
     * "ns:textures/models/armor/air_cloth_layer_N.png" as the fallback; layer 2 is leggings.
     */
    @Override
    public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot,
                                            @Nullable String type) {
        if (type != null) return null; // no dye overlay layer
        return AvatarBending.MODID + ":textures/models/armor/" + garment.textureName()
                + (slot == EquipmentSlot.LEGS ? "_layer_2" : "_layer_1") + ".png";
    }
}
