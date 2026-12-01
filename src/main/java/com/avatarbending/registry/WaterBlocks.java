package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.PortableWaterPumpBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every Water Tribe block (Plans B and C add entries here, never to a shared registry class). */
public final class WaterBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    // ---- Plan B Task 7: the portable water pump (water spec 5; always on, ruling B-14) ----
    public static final RegistryObject<Block> PORTABLE_WATER_PUMP = BLOCKS.register("portable_water_pump",
            () -> new PortableWaterPumpBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.0f, 3.0f).sound(SoundType.WOOD).noOcclusion()));

    private WaterBlocks() {}
}
