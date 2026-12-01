package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.ScrollItem;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Plan 4C: the air-world data files as the real server loads them -- the temple loot tables' tier
 * split, the two one-piece temple templates (ruling R-AW-ONEPIECE), their worldgen entries, and the
 * flying-bison painting the Hanging Temple hangs on its walls.
 *
 * <p>Ruling N-5: the scroll items are registered by lane-npc-avatar, not here, so the loot test
 * reads the table JSON and checks the tier split by item id; it does not require the items to be
 * registered (until they are, the server logs the two tables as unloadable).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirWorldDataGameTests {
    private static final String BATCH = "airworlddata";

    static final ResourceLocation NOVICE_FILE =
            new ResourceLocation(AvatarBending.MODID, "loot_tables/chests/summit_temple_novice.json");
    static final ResourceLocation ADEPT_FILE =
            new ResourceLocation(AvatarBending.MODID, "loot_tables/chests/hanging_temple_adept.json");

    /** Master spec 8 / Plan 4C Task 10: the air technique ids per tier (Plan 4B ids). */
    static final List<String> NOVICE = List.of("air_blast", "air_ball", "air_shield", "air_swipe", "air_pull");
    static final List<String> ADEPT = List.of("wind_run", "air_bomb", "breath_of_wind", "directed_funnel", "aircupressure");
    static final List<String> MASTER = List.of("air_scooter", "air_spout", "tornado", "air_blades",
            "concussive_wake", "spiritual_projection");

    private AirWorldDataGameTests() {}

    static String read(MinecraftServer server, ResourceLocation file) {
        try (BufferedReader r = server.getResourceManager().getResource(file)
                .orElseThrow(() -> new IllegalStateException("missing resource " + file)).openAsReader()) {
            return r.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Set<String> scrollIds(List<String> names) {
        return names.stream().map(n -> AvatarBending.MODID + ":scroll_" + n).collect(Collectors.toCollection(TreeSet::new));
    }

    /** Every {@code avatarbending:scroll_*} item entry of a chest table, over all its pools. */
    static Set<String> scrollEntries(GameTestHelper h, ResourceLocation file) {
        JsonObject table = JsonParser.parseString(read(h.getLevel().getServer(), file)).getAsJsonObject();
        h.assertTrue("minecraft:chest".equals(table.get("type").getAsString()), file + " must be a chest table");
        Set<String> out = new TreeSet<>();
        for (JsonElement pool : table.getAsJsonArray("pools")) {
            for (JsonElement entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
                JsonObject e = entry.getAsJsonObject();
                if (!"minecraft:item".equals(e.get("type").getAsString())) continue;
                String name = e.get("name").getAsString();
                if (name.startsWith(AvatarBending.MODID + ":scroll_")) out.add(name);
            }
        }
        return out;
    }

    // Break it: add { "type": "minecraft:item", "name": "avatarbending:scroll_tornado" } to the
    // adept table -> red (a Master scroll is looted).
    @GameTest(template = "empty", batch = BATCH)
    public static void templeLootIsTieredAndNoMasterScrollIsEverLooted(GameTestHelper h) {
        Set<String> summit = scrollEntries(h, NOVICE_FILE);
        Set<String> library = scrollEntries(h, ADEPT_FILE);
        h.assertTrue(summit.equals(scrollIds(NOVICE)),
                "the summit chests hold exactly the five Novice scrolls, found " + summit);
        h.assertTrue(library.equals(scrollIds(ADEPT)),
                "the Great Library holds exactly the five Adept scrolls, found " + library);
        for (String m : scrollIds(MASTER)) {
            h.assertFalse(summit.contains(m) || library.contains(m),
                    "master spec 8: " + m + " must never be looted");
        }
        h.succeed();
    }

    private static void rollTable(GameTestHelper h, ResourceLocation tableId, List<String> tier) {
        LootTable table = h.getLevel().getServer().getLootData().getLootTable(tableId);
        h.assertTrue(table != LootTable.EMPTY, "loot table " + tableId
                + " failed to load (an unregistered item id drops the whole table)");
        Set<String> allowed = scrollIds(tier);
        Set<String> master = scrollIds(MASTER);
        Set<String> seen = new TreeSet<>();
        for (int i = 0; i < 200; i++) {
            LootParams params = new LootParams.Builder(h.getLevel())
                    .withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
            for (ItemStack stack : table.getRandomItems(params, 1000L + i)) {
                ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
                if (!id.getPath().startsWith("scroll_")) continue;
                h.assertTrue(stack.getItem() instanceof ScrollItem, id + " must be a registered ScrollItem");
                h.assertFalse(master.contains(id.toString()), tableId + " rolled Master scroll " + id);
                h.assertTrue(allowed.contains(id.toString()), tableId + " rolled " + id + ", not in its tier " + allowed);
                seen.add(id.toString());
            }
        }
        h.assertFalse(seen.isEmpty(), tableId + " never rolled an air scroll in 200 rolls");
    }

    // Break it: add { "type": "minecraft:item", "name": "avatarbending:scroll_tornado" } to the
    // adept table -> red (a Master scroll rolls).
    @GameTest(template = "empty", batch = BATCH)
    public static void templeChestsRollRegisteredScrollsOfTheirTierOnly(GameTestHelper h) {
        rollTable(h, new ResourceLocation(AvatarBending.MODID, "chests/summit_temple_novice"), NOVICE);
        rollTable(h, new ResourceLocation(AvatarBending.MODID, "chests/hanging_temple_adept"), ADEPT);
        h.succeed();
    }

    // Break it: rename structures/air/hanging_temple.nbt -> red (template missing).
    @GameTest(template = "empty", batch = BATCH)
    public static void bothTempleTemplatesLoadAndAreNotEmpty(GameTestHelper h) {
        for (String path : new String[]{"air/summit_temple", "air/hanging_temple"}) {
            ResourceLocation id = new ResourceLocation(AvatarBending.MODID, path);
            Optional<StructureTemplate> template = h.getLevel().getStructureManager().get(id);
            h.assertTrue(template.isPresent(), "template " + id + " must load from data/avatarbending/structures/");
            var size = template.get().getSize();
            h.assertTrue(size.getX() > 0 && size.getY() > 0 && size.getZ() > 0,
                    id + " must not be empty, size " + size);
        }
        h.succeed();
    }

    // Break it: rename worldgen/template_pool/air/summit_temple.json -> red (pool missing).
    @GameTest(template = "empty", batch = BATCH)
    public static void bothTemplesAreRegisteredWorldgen(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        for (String name : new String[]{"summit", "hanging"}) {
            ResourceLocation structure = new ResourceLocation(AvatarBending.MODID, name + "_air_temple");
            ResourceLocation pool = new ResourceLocation(AvatarBending.MODID, "air/" + name + "_temple");
            h.assertTrue(access.registryOrThrow(Registries.STRUCTURE).containsKey(structure),
                    "structure " + structure + " registered");
            h.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(structure),
                    "structure set " + structure + " registered");
            h.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL).containsKey(pool),
                    "template pool " + pool + " registered");
        }
        h.succeed();
    }

    // Break it: comment out the AirPaintings.PAINTINGS.register line in AvatarBending -> red.
    @GameTest(template = "empty", batch = BATCH)
    public static void theFlyingBisonPaintingIsRegistered(GameTestHelper h) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, "flying_bison");
        h.assertTrue(ForgeRegistries.PAINTING_VARIANTS.containsKey(id),
                "the Hanging Temple's paintings need their variant " + id + " registered");
        PaintingVariant v = ForgeRegistries.PAINTING_VARIANTS.getValue(id);
        h.assertTrue(v != null && v.getWidth() == 64 && v.getHeight() == 32,
                "flying_bison is a 4 x 2 block painting (64 x 32 px)");
        h.succeed();
    }
}
