package com.avatarbending.item.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirClothing;
import com.avatarbending.item.SculptedArmor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One piece of an Air Nomad garment. The garment picks the texture (monk vs nun: same stats). */
public class AirClothingItem extends ArmorItem implements SculptedArmor {
    private final AirClothing.Garment garment;

    public AirClothingItem(ArmorItem.Type type, AirClothing.Garment garment, Properties properties) {
        super(AirClothMaterial.INSTANCE, type, properties);
        this.garment = garment;
    }

    public AirClothing.Garment garment() { return garment; }

    /** Style name in air_garments.json for chest pieces (robes) and leggings (robe skirts) of the young garb, monk and nun robes. */
    public static @Nullable String styleFor(AirClothing.Garment garment, ArmorItem.Type type) {
        if (type == ArmorItem.Type.LEGGINGS) return AirClothing.legsStyle(garment);
        if (type == ArmorItem.Type.HELMET) return AirClothing.headStyle(garment);
        if (type != ArmorItem.Type.CHESTPLATE) return null;
        return AirClothing.chestStyle(garment);
    }

    @Override
    public @Nullable String sculptStyle() { return styleFor(garment, getType()); }

    @Override
    public String sculptGeometry() { return "air_garments"; }

    /**
     * Forge's HumanoidArmorLayer.getArmorResource calls this with the default
     * "ns:textures/models/armor/air_cloth_layer_N.png" as the fallback; layer 2 is leggings.
     */
    @Override
    public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot,
                                            @Nullable String type) {
        if (type != null) return null; // no dye overlay layer
        String style = sculptStyle();
        if (style != null) return AvatarBending.MODID + ":textures/models/armor/garments/" + style + ".png";
        return AvatarBending.MODID + ":textures/models/armor/" + garment.textureName()
                + (slot == EquipmentSlot.LEGS ? "_layer_2" : "_layer_1") + ".png";
    }
}
