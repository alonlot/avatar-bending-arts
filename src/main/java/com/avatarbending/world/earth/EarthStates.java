package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthConversions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** Bridges {@link EarthConversions}' pure id tables to real block states. */
public final class EarthStates {
    private EarthStates() {}

    public static String id(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    /** The default state of the block with this id, or empty when no such block is registered. */
    public static Optional<BlockState> byId(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return Optional.empty();
        Block block = BuiltInRegistries.BLOCK.get(rl);
        if (block == Blocks.AIR && !"minecraft:air".equals(rl.toString())) return Optional.empty();
        return Optional.of(block.defaultBlockState());
    }

    /** Earth compression: the denser form, or the same state when there is none. */
    public static BlockState compressed(BlockState state) {
        return EarthConversions.compress(id(state)).flatMap(EarthStates::byId).orElse(state);
    }

    public static Optional<BlockState> etched(BlockState state) {
        return EarthConversions.etch(id(state)).flatMap(EarthStates::byId);
    }

    public static boolean isEtched(BlockState state) {
        return EarthConversions.isEtched(id(state));
    }

    public static boolean mireable(BlockState state) {
        return EarthConversions.mireable(id(state));
    }

    public static Optional<BlockState> folded(BlockState stair) {
        return EarthConversions.foldStair(id(stair)).flatMap(EarthStates::byId);
    }
}
