package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.EarthMatter.Bendability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The four earth block tags (earth spec 2.3, P-13) and the classification of a real block.
 * Packs override the tags; the block-entity rule is code and cannot be overridden, so a chest
 * (or any inventory) can never be dissolved even if a pack tags it bendable.
 */
public final class EarthBlockTags {
    public static final TagKey<Block> BENDABLE = tag("bendable");
    public static final TagKey<Block> UNBENDABLE = tag("unbendable");
    public static final TagKey<Block> METAL = tag("metal");
    /** Netherite stands in for canon's platinum: unbendable by everyone, forever. */
    public static final TagKey<Block> PLATINUM = tag("platinum");

    private EarthBlockTags() {}

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, new ResourceLocation(AvatarBending.MODID, path));
    }

    /** Callers pass a state they just read from {@code level} at {@code pos}, so the chunk is loaded. */
    public static Bendability of(BlockGetter level, BlockPos pos, BlockState state) {
        boolean hasBlockEntity = state.hasBlockEntity() || level.getBlockEntity(pos) != null;
        return EarthMatter.classify(hasBlockEntity, state.is(PLATINUM), state.is(UNBENDABLE),
                state.is(METAL), state.is(BENDABLE));
    }

    public static boolean canBend(BlockGetter level, BlockPos pos, BlockState state, boolean metalbender) {
        return EarthMatter.canBend(of(level, pos, state), metalbender);
    }
}
