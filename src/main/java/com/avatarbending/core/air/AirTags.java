package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Data-driven lists for Spiritual awareness and for air's world edits, so server owners can retune
 * them without code.
 */
public final class AirTags {
    public static final TagKey<Item> VALUABLES = tag("air_valuables");
    public static final TagKey<Item> VALUABLES_DENSE = tag("air_valuables_dense");
    public static final TagKey<Item> MEAT = tag("air_meat");
    /**
     * Blocks an air blade or air wheel may cut (ruling R-WORLD: timber, plants and soft stone, the
     * master spec's "cuts stone or timber"): {@code data/avatarbending/tags/blocks/air_cuttable.json}.
     */
    public static final TagKey<Block> AIR_CUTTABLE =
            TagKey.create(Registries.BLOCK, new ResourceLocation(AvatarBending.MODID, "air_cuttable"));

    private AirTags() {}

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(AvatarBending.MODID, path));
    }

    public static boolean isMeat(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(MEAT)) return true;
        FoodProperties food = stack.getItem().getFoodProperties();
        return food != null && food.isMeat();
    }
}
