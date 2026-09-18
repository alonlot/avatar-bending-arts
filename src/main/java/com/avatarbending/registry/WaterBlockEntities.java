package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Every Water Tribe block entity type (Plans B and C). */
public final class WaterBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AvatarBending.MODID);

    private WaterBlockEntities() {}
}
