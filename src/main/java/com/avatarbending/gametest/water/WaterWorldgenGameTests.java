package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.gametest.world.WorldgenGameTest;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Plan C Task 16: the data-driven worldgen really assembles. For every water structure the
 * structure, structure set, start pool and biome tag parse into the registries, and vanilla's own
 * {@link Structure#generate} -- the code path chunk generation and {@code /place structure} use --
 * produces a valid start whose single piece has the template's size (ruling C-1) and whose
 * contract ground layer lands on the surface. Biomes are bypassed with an always-true predicate
 * (the generation runs at far chunks, AM-3); the tags are checked apart. Sizes and start heights
 * are the structure contracts' (docs/superpowers/sdd/water-world/structure-contracts.md).
 */
@WorldgenGameTest("generates structures with the real biome source and terrain heightmaps")
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterWorldgenGameTests {

    /** AM-2: Plan C's own batch; nothing here moves the clock. */
    public static final String BATCH = "water_world_gen";

    /**
     * name; the template sizes it may generate (x, y, z; the Southern village has two variants);
     * the template y that replaces the natural top block (vanilla puts template y = -start_height
     * there: JigsawPlacement moves the piece to firstFreeHeight + start_height - 1); the heightmap
     * it projects to; and its own far chunk.
     */
    private record Expected(String name, int[][] sizes, int gradeY, Heightmap.Types heightmap, ChunkPos chunk) {}

    private static final List<Expected> STRUCTURES = List.of(
            // template y 5, the bay's surface, sits at grade
            new Expected("agna_qela", new int[][] {{112, 92, 112}}, 5, Heightmap.Types.WORLD_SURFACE_WG,
                    new ChunkPos(2000, 2000)),
            // y 0..2 below grade, y 3 the ground block replacing the natural top block, feet at y 4
            new Expected("southern_village", new int[][] {{104, 34, 64}, {80, 28, 80}}, 3,
                    Heightmap.Types.WORLD_SURFACE_WG, new ChunkPos(2100, 2000)),
            // y 0 is the swamp floor (ocean floor heightmap, the swamp's own water stands round the stilts)
            new Expected("foggy_swamp_village", new int[][] {{72, 30, 72}}, 0, Heightmap.Types.OCEAN_FLOOR_WG,
                    new ChunkPos(2200, 2000)),
            // y 0 is the swamp surface under the tree
            new Expected("banyan_grove_tree", new int[][] {{96, 52, 96}}, 0, Heightmap.Types.WORLD_SURFACE_WG,
                    new ChunkPos(2300, 2000)),
            // the floor (y 0) sits half a step into the ground: y 1 at grade
            new Expected("fire_nation_prison", new int[][] {{27, 14, 21}}, 1, Heightmap.Types.WORLD_SURFACE_WG,
                    new ChunkPos(2400, 2000)));

    private WaterWorldgenGameTests() {}

    private static ResourceLocation id(String path) {
        return new ResourceLocation(AvatarBending.MODID, path);
    }

    private static Set<String> biomeIds(Structure structure) {
        Set<String> ids = new TreeSet<>();
        for (Holder<Biome> biome : structure.biomes()) {
            biome.unwrapKey().ifPresent(k -> ids.add(k.location().toString()));
        }
        return ids;
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void waterWorldgenRegistriesParse(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var biomes = access.registryOrThrow(Registries.BIOME);
        for (Expected e : STRUCTURES) {
            Structure structure = access.registryOrThrow(Registries.STRUCTURE).get(id("water/" + e.name()));
            helper.assertTrue(structure != null, "structure avatarbending:water/" + e.name() + " must parse");
            helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).get(id("water/" + e.name())) != null,
                    "structure set water/" + e.name() + " must parse");
            helper.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL).get(id("water/" + e.name())) != null,
                    "template pool water/" + e.name() + " must parse");
            var tag = biomes.getTag(TagKey.create(Registries.BIOME, id("has_structure/" + e.name())));
            helper.assertTrue(tag.isPresent() && tag.get().size() > 0, "biome tag has_structure/" + e.name() + " must list biomes");
            helper.assertTrue(structure.biomes().size() == tag.get().size(), e.name() + " must place in exactly its tag's biomes");
        }
        // The biomes each settlement belongs in (master spec 9; P-7 for the prison's hot biomes).
        Structure north = access.registryOrThrow(Registries.STRUCTURE).get(id("water/agna_qela"));
        Structure south = access.registryOrThrow(Registries.STRUCTURE).get(id("water/southern_village"));
        Structure swamp = access.registryOrThrow(Registries.STRUCTURE).get(id("water/foggy_swamp_village"));
        Structure banyan = access.registryOrThrow(Registries.STRUCTURE).get(id("water/banyan_grove_tree"));
        Structure prison = access.registryOrThrow(Registries.STRUCTURE).get(id("water/fire_nation_prison"));
        for (Structure snowy : List.of(north, south)) {
            helper.assertTrue(snowy.biomes().contains(biomes.getHolderOrThrow(Biomes.SNOWY_PLAINS))
                    && !snowy.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)),
                    "the Water Tribes build in the snow: " + biomeIds(snowy));
        }
        for (Structure s : List.of(swamp, banyan)) {
            helper.assertTrue(biomeIds(s).equals(Set.of("minecraft:swamp", "minecraft:mangrove_swamp")),
                    "the Foggy Swamp is swamp and mangrove swamp: " + biomeIds(s));
        }
        helper.assertTrue(prison.biomes().contains(biomes.getHolderOrThrow(Biomes.DESERT))
                        && prison.biomes().contains(biomes.getHolderOrThrow(Biomes.BADLANDS))
                        && !biomeIds(prison).stream().anyMatch(b -> b.contains("snow") || b.contains("frozen")
                        || b.contains("ice") || b.contains("swamp") || b.contains("ocean")),
                "the prison ruin stands in hot, dry biomes (P-7): " + biomeIds(prison));
        assertExclusion(helper, "fire_nation_prison", "avatarbending:caldera_town", 4);
        assertExclusion(helper, "southern_village", "avatarbending:water/agna_qela", 10);
        assertExclusion(helper, "banyan_grove_tree", "avatarbending:water/foggy_swamp_village", 6);
        helper.succeed();
    }

    /** The placement's exclusion zone, read back through the codec (its accessor is protected). */
    private static void assertExclusion(GameTestHelper helper, String name, String otherSet, int chunks) {
        var access = helper.getLevel().registryAccess();
        StructureSet set = access.registryOrThrow(Registries.STRUCTURE_SET).get(id("water/" + name));
        JsonElement json = StructurePlacement.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, access),
                set.placement()).result().orElse(null);
        helper.assertTrue(json != null && json.isJsonObject(), name + "'s placement must encode");
        JsonObject zone = json.getAsJsonObject().getAsJsonObject("exclusion_zone");
        helper.assertTrue(zone != null && otherSet.equals(zone.get("other_set").getAsString())
                        && zone.get("chunk_count").getAsInt() == chunks,
                name + " must keep " + chunks + " chunks away from " + otherSet + ", placement " + json);
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET)
                        .containsKey(ResourceKey.create(Registries.STRUCTURE_SET, new ResourceLocation(otherSet))),
                name + "'s exclusion names a structure set that exists: " + otherSet);
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH, timeoutTicks = 400)
    public static void waterStructuresAssembleThroughJigsaw(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState randomState = level.getChunkSource().randomState();
        for (Expected e : STRUCTURES) {
            Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id("water/" + e.name()));
            helper.assertTrue(structure != null, "structure water/" + e.name() + " must be registered");
            Set<Integer> heightsSeen = new TreeSet<>();
            int attempts = e.sizes().length > 1 ? 40 : 1;
            for (int i = 0; i < attempts; i++) {
                ChunkPos at = new ChunkPos(e.chunk().x + i * 3, e.chunk().z);
                StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(),
                        randomState, level.getStructureManager(), level.getSeed(), at, 0, level, biome -> true);
                helper.assertTrue(start.isValid(), e.name() + " must produce a valid structure start at " + at
                        + " (template or pool missing?)");
                helper.assertTrue(start.getPieces().size() == 1, e.name() + " is a single-piece jigsaw (ruling C-1), got "
                        + start.getPieces().size() + " pieces");
                // The start's own box is inflated for beard terrain adaptation; the piece's box is the template.
                BoundingBox box = start.getPieces().get(0).getBoundingBox();
                boolean matches = false;
                for (int[] size : e.sizes()) {
                    boolean flat = (box.getXSpan() == size[0] && box.getZSpan() == size[2])
                            || (box.getXSpan() == size[2] && box.getZSpan() == size[0]);   // rotated 90 degrees
                    matches |= flat && box.getYSpan() == size[1];
                }
                helper.assertTrue(matches, e.name() + " piece must span its template, got " + box);
                int centreX = (box.minX() + box.maxX()) / 2;
                int centreZ = (box.minZ() + box.maxZ()) / 2;
                int topSolid = generator.getFirstFreeHeight(centreX, centreZ, e.heightmap(), level, randomState) - 1;
                helper.assertTrue(box.minY() + e.gradeY() == topSolid, e.name() + ": template y " + e.gradeY()
                        + " must replace the natural top block (world y " + topSolid + "), but it lands at world y "
                        + (box.minY() + e.gradeY()) + ": start_height is wrong");
                heightsSeen.add(box.getYSpan());
            }
            if (e.sizes().length > 1) {
                helper.assertTrue(heightsSeen.size() == e.sizes().length,
                        e.name() + " must generate every variant of its start pool in " + attempts + " tries, saw heights "
                                + heightsSeen);
            }
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void everyWaterChestNamesALoadedLootTable(GameTestHelper helper) {
        var keys = helper.getLevel().getServer().getLootData().getKeys(LootDataType.TABLE);
        int chests = 0;
        for (String path : WaterStructureTemplateGameTests.WATER_TEMPLATES) {
            StructureTemplate template = helper.getLevel().getStructureManager().get(id(path)).orElse(null);
            helper.assertTrue(template != null, "template " + path + " must load");
            for (String table : WaterStructureTemplateGameTests.chestTables(template)) {
                chests++;
                helper.assertTrue(!table.isEmpty() && ResourceLocation.isValidResourceLocation(table)
                                && keys.contains(new ResourceLocation(table)),
                        path + " has a chest naming loot table '" + table + "', which is not loaded");
                helper.assertTrue(!table.endsWith("fire_nation_prison") || path.endsWith("fire_nation_prison"),
                        "only the prison's chest may hold Hama's scroll (P-7), found in " + path);
            }
        }
        helper.assertTrue(chests >= 20, "the water templates' chests were all examined (" + chests + ")");
        helper.succeed();
    }
}
