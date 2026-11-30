package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Every Water Tribe block (Plans B and C add entries here, never to a shared registry class). */
public final class WaterBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    private WaterBlocks() {}
}
