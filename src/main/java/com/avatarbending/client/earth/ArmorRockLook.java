package com.avatarbending.client.earth;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the worn earth-armour plates look like for a given source ground: always solid rock, tinted by the
 * ground the plates were torn from (the show's armour is the brown rock of the earth underfoot). Dirt, grass,
 * podzol and the like give a packed brown rock, mud a mud brick, sand sandstone, stone stays stone grey.
 * The mapping works on block ids (pure, unit-testable); {@link #rock} resolves the id to a block.
 */
final class ArmorRockLook {
    private ArmorRockLook() {}

    /** The vanilla block path (no namespace) the plates are drawn as for a ground block path. */
    static String rockPath(String source) {
        if (source.equals("mud") || source.equals("muddy_mangrove_roots") || source.equals("mud_bricks")) return "mud_bricks";
        if (source.equals("dirt") || source.equals("grass_block") || source.equals("coarse_dirt") || source.equals("podzol")
                || source.equals("mycelium") || source.equals("rooted_dirt") || source.equals("dirt_path")
                || source.equals("farmland") || source.equals("moss_block") || source.equals("packed_mud")
                || source.endsWith("_terracotta") && source.startsWith("brown")) return "packed_mud";
        if (source.equals("red_sand") || source.equals("red_sandstone") || source.startsWith("cut_red_sandstone")
                || source.startsWith("smooth_red_sandstone") || source.startsWith("chiseled_red_sandstone")) return "red_sandstone";
        if (source.equals("sand") || source.endsWith("sandstone") || source.equals("suspicious_sand")) return "sandstone";
        if (source.equals("clay") || source.equals("terracotta")) return "terracotta";
        if (source.contains("deepslate")) return "cobbled_deepslate";
        if (source.equals("blackstone") || source.equals("basalt") || source.equals("smooth_basalt")) return "blackstone";
        if (source.equals("netherrack")) return "netherrack";
        if (source.equals("andesite") || source.equals("diorite") || source.equals("granite") || source.equals("tuff")
                || source.equals("calcite") || source.equals("cobblestone") || source.equals("gravel")) {
            return source.equals("gravel") ? "andesite" : source;
        }
        return "stone";
    }

    /** The block the plates are drawn as for {@code source}. */
    static BlockState rock(BlockState source) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(source.getBlock());
        Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation("minecraft", rockPath(id.getPath())));
        return (block == Blocks.AIR ? Blocks.STONE : block).defaultBlockState();
    }
}
