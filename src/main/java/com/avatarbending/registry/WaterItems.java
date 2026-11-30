package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.item.water.BoneSpearItem;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.item.water.WaterToolTiers;
import com.avatarbending.item.water.WolfShieldItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every Water Tribe item (Plans B and C). Each entry appears in the Water Tribes creative tab. */
public final class WaterItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    /** The water skin (water spec 5): 8 bendable charges, the contract item Plan A/D look up by id. */
    public static final RegistryObject<Item> WATER_SKIN = ITEMS.register("water_skin",
            () -> new WaterSkinItem(new Item.Properties().stacksTo(1)));

    static {
        // Plan D's seam (ruling R-T1-2): install the real skin accessors once, when the registry loads.
        WaterPlanHooks.setSkin(WaterSkinItem.HOOK);
    }

    // ---- Plan B Task 4: bone-headed spear and the notched wolf shield (water spec 4, 5) ----
    public static final RegistryObject<Item> BONE_SPEAR = ITEMS.register("bone_spear",
            () -> new BoneSpearItem(WaterToolTiers.BONE, new Item.Properties()));
    public static final RegistryObject<Item> WOLF_SHIELD = ITEMS.register("wolf_shield",
            () -> new WolfShieldItem(new Item.Properties().durability(420)));

    private WaterItems() {}
}
