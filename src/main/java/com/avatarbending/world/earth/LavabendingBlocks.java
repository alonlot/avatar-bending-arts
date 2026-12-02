package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Block classification for Lavabending: what a lava disc burns through, and what is real lava. */
public final class LavabendingBlocks {
    /** Wood and thin metal a lava disc melts through (data tag; netherite is never in it and never burns). */
    public static final TagKey<Block> LAVA_DISC_BURNABLE = TagKey.create(Registries.BLOCK,
            new ResourceLocation(AvatarBending.MODID, "lava_disc_burnable"));

    private LavabendingBlocks() {}

    public static boolean burnable(BlockState state) {
        return state.is(LAVA_DISC_BURNABLE);
    }

    /** A real lava block (source or flowing), as opposed to a lava cauldron or a lava-logged anything. */
    public static boolean isLava(BlockState state) {
        return state.getBlock() instanceof LiquidBlock && state.getFluidState().is(FluidTags.LAVA);
    }

    public static boolean isLavaSource(BlockState state) {
        return isLava(state) && state.getFluidState().isSource();
    }
}
