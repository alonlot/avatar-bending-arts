package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Plan 4C ruling R-MANIFEST: the structure generators write every block id they place into
 * {@code data/avatarbending/air_worldgen_manifest.json}; every {@code avatarbending:} id there
 * must be a registered block, or the templates would place air where a temple block belongs
 * (catches id drift between the Python generators and the Java registries).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirManifestGameTests {
    static final ResourceLocation MANIFEST = new ResourceLocation(AvatarBending.MODID, "air_worldgen_manifest.json");

    private AirManifestGameTests() {}

    // Break it: add "avatarbending:no_such_block" to the manifest's "blocks" -> red.
    @GameTest(template = "empty", batch = "airmanifest")
    public static void everyModBlockTheTemplatesPlaceIsRegistered(GameTestHelper h) {
        JsonObject manifest = JsonParser.parseString(
                AirWorldDataGameTests.read(h.getLevel().getServer(), MANIFEST)).getAsJsonObject();
        List<String> missing = new ArrayList<>();
        int ours = 0;
        for (JsonElement e : manifest.getAsJsonArray("blocks")) {
            String id = e.getAsString();
            if (!id.startsWith(AvatarBending.MODID + ":")) continue;
            ours++;
            if (!ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(id))) missing.add(id);
        }
        h.assertTrue(ours >= 20, "the manifest must list the temple blocks, found only " + ours);
        h.assertTrue(missing.isEmpty(), "R-MANIFEST: templates place unregistered blocks " + missing);
        h.succeed();
    }
}
