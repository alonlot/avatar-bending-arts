package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.MoonPeachCropBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Air-only blocks (R-REGISTRIES). Plan 4C appends its temple blocks here. */
public final class AirBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    public static final RegistryObject<Block> MOON_PEACH_CROP = BLOCKS.register("moon_peach_crop",
            () -> new MoonPeachCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT)));

    private AirBlocks() {}
}
