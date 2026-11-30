package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Earth Kingdom blocks. STUB created by Plan 3B Task 1 (ruling P-29), registered on the mod bus
 * in {@code AvatarBending}. Plan 3C appends its world blocks (earthbent gate, chute lift pad, ...)
 * and Plan 3B its own (quicksand, thick mud, earth glyph); neither adds a second
 * {@code BLOCKS.register(modBus)} line.
 */
public final class EarthBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    private EarthBlocks() {}
}
