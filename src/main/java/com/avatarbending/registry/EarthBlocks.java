package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.QuicksandBlock;
import com.avatarbending.block.earth.ThickMudBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Earth Kingdom blocks. STUB created by Plan 3B Task 1 (ruling P-29), registered on the mod bus
 * in {@code AvatarBending}. Plan 3C appends its world blocks (earthbent gate, chute lift pad, ...)
 * and Plan 3B its own (quicksand, thick mud, earth glyph); neither adds a second
 * {@code BLOCKS.register(modBus)} line.
 */
public final class EarthBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    /** Plan 3B Mire (#7): earthbent quicksand - no floor, no item, drops nothing. */
    public static final RegistryObject<Block> QUICKSAND = BLOCKS.register("quicksand",
            () -> new QuicksandBlock(BlockBehaviour.Properties.copy(Blocks.MUD).noLootTable()
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)));

    /** Plan 3B Mire (#7): thick mud, sticky and slowing - no item, drops nothing. */
    public static final RegistryObject<Block> THICK_MUD = BLOCKS.register("thick_mud",
            () -> new ThickMudBlock(BlockBehaviour.Properties.copy(Blocks.MUD).speedFactor(0.35f)
                    .jumpFactor(0.5f).noLootTable()));

    private EarthBlocks() {}
}
