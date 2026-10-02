package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Earth Kingdom items. STUB created by Plan 3B Task 1 (ruling P-29), registered on the mod bus in
 * {@code AvatarBending}. Plan 3C appends block items and scrolls, Plan 3D equipment; neither adds
 * a second {@code ITEMS.register(modBus)} line.
 */
public final class EarthItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    private EarthItems() {}
}
