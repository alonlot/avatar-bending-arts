package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.DragonStepPlateBlock;
import com.avatarbending.block.RisingPedestalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Fire Nation blocks (the plan's {@code ModBlocks}, renamed per Ruling R12). */
public final class FireBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    /** Dancing Dragon pressure foot-pad (Fire spec section 3). */
    public static final RegistryObject<Block> DRAGON_STEP_PLATE = BLOCKS.register(
            "dragon_step_plate",
            () -> new DragonStepPlateBlock(Block.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    /** The sunstone chamber's rising pedestal (Fire spec section 3). */
    public static final RegistryObject<Block> RISING_PEDESTAL = BLOCKS.register(
            "rising_pedestal",
            () -> new RisingPedestalBlock(Block.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(4.0f, 1200.0f) // survives the glue-geyser trap; not player-breakable in practice
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    private FireBlocks() {}
}
