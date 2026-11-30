package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Sanity checks on the four earth block tag files (spec 2.3, P-13). Existence of each vanilla
 *  id is proven in game by EarthMatterGameTests: a single bad id makes 1.20.1 drop the whole tag. */
class EarthTagDataTest {
    private static final Path TAGS = Paths.get("src", "main", "resources", "data", "avatarbending", "tags", "blocks");
    private static final Pattern VALUE = Pattern.compile("\"(#?[a-z0-9_.-]+:[a-z0-9_/.-]+)\"");
    private static final List<String> FILES = List.of("bendable", "unbendable", "metal", "platinum");

    private static List<String> values(String name) throws IOException {
        String json = Files.readString(TAGS.resolve(name + ".json"));
        assertTrue(json.contains("\"replace\": false"), name + ".json must not replace other packs' entries");
        int start = json.indexOf("\"values\"");
        assertTrue(start >= 0, name + ".json has no values array");
        List<String> out = new ArrayList<>();
        Matcher m = VALUE.matcher(json.substring(start));
        while (m.find()) out.add(m.group(1));
        return out;
    }

    @Test
    void platinumIsExactlyNetherite() throws IOException {
        assertEquals(List.of("minecraft:netherite_block"), values("platinum"));
    }

    @Test
    void unbendableCoversTheSpecList() throws IOException {
        assertTrue(values("unbendable").containsAll(List.of(
                "minecraft:bedrock", "minecraft:obsidian", "minecraft:reinforced_deepslate",
                "minecraft:end_portal_frame", "minecraft:spawner", "minecraft:command_block",
                "minecraft:chain_command_block", "minecraft:repeating_command_block")));
    }

    @Test
    void metalCoversIronGoldCopperAndWorkedMetal() throws IOException {
        assertTrue(values("metal").containsAll(List.of(
                "minecraft:iron_block", "minecraft:gold_block", "minecraft:copper_block",
                "minecraft:oxidized_cut_copper", "minecraft:waxed_oxidized_cut_copper_stairs",
                "minecraft:iron_bars", "minecraft:chain", "minecraft:iron_door", "minecraft:iron_trapdoor",
                "minecraft:raw_iron_block", "minecraft:heavy_weighted_pressure_plate",
                "minecraft:light_weighted_pressure_plate", "minecraft:lightning_rod",
                "#minecraft:anvil", "#minecraft:cauldrons")));
    }

    @Test
    void bendableCoversTheSpecList() throws IOException {
        assertTrue(values("bendable").containsAll(List.of(
                "#minecraft:base_stone_overworld", "#minecraft:dirt", "#minecraft:terracotta",
                "minecraft:calcite", "minecraft:mud", "minecraft:packed_mud", "minecraft:gravel",
                "minecraft:sand", "minecraft:red_sand", "minecraft:clay", "minecraft:amethyst_block",
                "minecraft:coal_block", "minecraft:sandstone", "minecraft:dripstone_block",
                "#minecraft:coal_ores", "#minecraft:iron_ores", "#minecraft:copper_ores",
                "#minecraft:gold_ores", "#minecraft:redstone_ores", "#minecraft:lapis_ores",
                "#minecraft:diamond_ores", "#minecraft:emerald_ores")));
    }

    @Test
    void glassIsBendableMatterButPanesAreNot() throws IOException {
        // P-30: earth spec line 27 lists glass; panes are not named, so they stay out
        List<String> bendable = values("bendable");
        assertTrue(bendable.contains("#forge:glass"));
        assertFalse(bendable.contains("#forge:glass_panes"));
    }

    @Test
    void tagsAreDisjoint() throws IOException {
        Map<String, String> owner = new HashMap<>();
        for (String file : FILES) {
            for (String v : values(file)) {
                String prev = owner.put(v, file);
                assertNull(prev, v + " is in both " + prev + " and " + file);
            }
        }
    }

    @Test
    void everyValueIsVanillaNamespacedOrForgeGlass() throws IOException {
        Set<String> earthBlocks = earthBlockIds();
        for (String file : FILES) {
            for (String v : values(file)) {
                // the non-vanilla references are Forge's own glass tag (P-30) and this mod's own
                // earth blocks (Plan 3D: jennamite), each of which must really be registered in
                // EarthBlocks: a typo'd id would empty the whole tag in 1.20.1
                boolean ours = v.startsWith("avatarbending:") && earthBlocks.contains(v.substring("avatarbending:".length()));
                assertTrue(v.startsWith("minecraft:") || v.startsWith("#minecraft:") || v.equals("#forge:glass") || ours,
                        file + ": " + v);
            }
        }
    }

    /** Ids registered by a literal {@code BLOCKS.register("id"} call in EarthBlocks. */
    private static Set<String> earthBlockIds() throws IOException {
        String code = Files.readString(Paths.get("src/main/java/com/avatarbending/registry/EarthBlocks.java"));
        Set<String> ids = new HashSet<>();
        Matcher m = Pattern.compile("BLOCKS\\.register\\(\\s*\"([a-z0-9_]+)\"").matcher(code);
        while (m.find()) ids.add(m.group(1));
        return ids;
    }
}
