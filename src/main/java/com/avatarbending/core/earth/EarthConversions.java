package com.avatarbending.core.earth;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Pure block-id tables for the earth techniques that change what a block IS rather than where
 * it is. Ids are plain strings so this stays free of Minecraft types; {@code world.earth.EarthStates}
 * turns them into block states.
 *
 * <ul>
 *   <li><b>Earth compression</b> (earth spec #1, master spec 5.4 "converts gravel to stone and
 *       stone to deepslate"; canon: Haru, Tyro compressing coal). Cobblestone re-knits to stone;
 *       sand compacts to sandstone (Sand Spout's canon "compaction").</li>
 *   <li><b>Earth etching</b> (earth spec #4: engrave a mark without touching the ground) — a
 *       stone-family block becomes its chiselled or polished form; a second etch arms a glyph.</li>
 *   <li><b>Mire</b> (earth spec #7: quicksand, thick mud) — soil and sand only.</li>
 *   <li><b>Stair folding</b> (earth spec #8) — a stair folds flat into its material's slab.</li>
 * </ul>
 */
public final class EarthConversions {
    public static final String QUICKSAND_ID = "avatarbending:quicksand";
    public static final String THICK_MUD_ID = "avatarbending:thick_mud";
    public static final String GLYPH_ID = "avatarbending:earth_glyph";

    private static final Map<String, String> COMPRESS = Map.of(
            "minecraft:gravel", "minecraft:stone",
            "minecraft:cobblestone", "minecraft:stone",
            "minecraft:stone", "minecraft:deepslate",
            "minecraft:smooth_stone", "minecraft:deepslate",
            "minecraft:cobbled_deepslate", "minecraft:deepslate",
            "minecraft:sand", "minecraft:sandstone",
            "minecraft:red_sand", "minecraft:red_sandstone",
            "minecraft:mud", "minecraft:packed_mud");

    private static final Map<String, String> ETCH = Map.ofEntries(
            Map.entry("minecraft:stone", "minecraft:chiseled_stone_bricks"),
            Map.entry("minecraft:stone_bricks", "minecraft:chiseled_stone_bricks"),
            Map.entry("minecraft:cobblestone", "minecraft:chiseled_stone_bricks"),
            Map.entry("minecraft:deepslate", "minecraft:chiseled_deepslate"),
            Map.entry("minecraft:cobbled_deepslate", "minecraft:chiseled_deepslate"),
            Map.entry("minecraft:polished_deepslate", "minecraft:chiseled_deepslate"),
            Map.entry("minecraft:sandstone", "minecraft:chiseled_sandstone"),
            Map.entry("minecraft:red_sandstone", "minecraft:chiseled_red_sandstone"),
            Map.entry("minecraft:andesite", "minecraft:polished_andesite"),
            Map.entry("minecraft:granite", "minecraft:polished_granite"),
            Map.entry("minecraft:diorite", "minecraft:polished_diorite"),
            Map.entry("minecraft:tuff", "minecraft:chiseled_stone_bricks"),
            Map.entry("minecraft:smooth_stone", "minecraft:chiseled_stone_bricks"));

    private static final Set<String> ETCHED = Set.copyOf(ETCH.values());

    private static final Set<String> MIREABLE = Set.of(
            "minecraft:sand", "minecraft:red_sand", "minecraft:dirt", "minecraft:coarse_dirt",
            "minecraft:grass_block", "minecraft:rooted_dirt", "minecraft:podzol", "minecraft:mycelium",
            "minecraft:mud", "minecraft:gravel", "minecraft:clay");

    private EarthConversions() {}

    public static Optional<String> compress(String id) {
        return Optional.ofNullable(COMPRESS.get(id));
    }

    public static Optional<String> etch(String id) {
        return Optional.ofNullable(ETCH.get(id));
    }

    public static boolean isEtched(String id) {
        return ETCHED.contains(id);
    }

    public static boolean mireable(String id) {
        return MIREABLE.contains(id);
    }

    public static Optional<String> foldStair(String id) {
        if (id == null || !id.endsWith("_stairs")) return Optional.empty();
        return Optional.of(id.substring(0, id.length() - "_stairs".length()) + "_slab");
    }
}
