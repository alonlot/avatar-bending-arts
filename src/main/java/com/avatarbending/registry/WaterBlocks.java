package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.IceDodgingMarkerBlock;
import com.avatarbending.block.water.PortableWaterPumpBlock;
import com.avatarbending.block.water.SpiritOasisSpringBlock;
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

    // ---- Plan B Task 9: placed by Plan C in the Spirit Oasis pond ----
    public static final RegistryObject<Block> SPIRIT_OASIS_SPRING = BLOCKS.register("spirit_oasis_spring",
            () -> new SpiritOasisSpringBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WATER).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion()
                    .lightLevel(state -> 12).sound(SoundType.AMETHYST)));

    // ---- Plan B Task 11: placed by Plan C at the ends of the Southern village's ice-dodging lane ----
    public static final RegistryObject<Block> ICE_DODGING_START = BLOCKS.register("ice_dodging_start",
            () -> new IceDodgingMarkerBlock(IceDodgingMarkerBlock.Kind.START, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion()
                    .sound(SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> ICE_DODGING_FINISH = BLOCKS.register("ice_dodging_finish",
            () -> new IceDodgingMarkerBlock(IceDodgingMarkerBlock.Kind.FINISH, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion()
                    .sound(SoundType.BONE_BLOCK)));

    private WaterBlocks() {}
}
