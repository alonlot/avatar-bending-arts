package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthScrollFamilies;
import com.avatarbending.item.ScrollItem;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootDataManager;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Plan 3C's data actually loads in a running server: scroll items teach their family, the chest
 * loot tables parse (a table naming an unknown item fails to load and reads back as
 * {@link LootTable#EMPTY}), and every structure's templates, worldgen entries and biome tag exist.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWorldDataGameTests {
    /** A start piece is placed at its chunk's corner and may be rotated; ChunkGenerator.createReferences
     *  reaches 8 chunks, so no template may exceed 128 blocks across (see the plan's verified limits). */
    private static final int MAX_HORIZONTAL = 128;
    /** Ruling W-10: Omashu is a spire city (~111 high); 128 keeps a full template inside the 384-high world. */
    private static final int MAX_VERTICAL = 128;

    private EarthWorldDataGameTests() {}

    /** The loot tables name scroll_<family> ids; the items are ElementScrolls' (coordinator ruling). */
    @GameTest(template = "empty", batch = "earth_world_data")
    public static void everyScrollTeachesItsFamily(GameTestHelper helper) {
        for (String family : EarthScrollFamilies.all()) {
            ResourceLocation id = new ResourceLocation(AvatarBending.MODID, EarthScrollFamilies.itemPath(family));
            Item item = ForgeRegistries.ITEMS.getValue(id);
            helper.assertTrue(item instanceof ScrollItem, id + " is not a registered ScrollItem");
            helper.assertTrue(((ScrollItem) item).abilityId().equals(EarthScrollFamilies.abilityId(family)),
                    id + " teaches " + ((ScrollItem) item).abilityId());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_data")
    public static void earthChestLootTablesLoad(GameTestHelper helper) {
        LootDataManager loot = helper.getLevel().getServer().getLootData();
        for (String table : List.of("earth_town_novice", "earth_omashu_adept", "earth_rumble_adept")) {
            LootTable loaded = loot.getLootTable(new ResourceLocation(AvatarBending.MODID, "chests/" + table));
            helper.assertTrue(loaded != LootTable.EMPTY, "loot table failed to load: chests/" + table);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_data")
    public static void walledTownLoads(GameTestHelper helper) {
        assertStructureLoads(helper, "earth_walled_town", "earth/walled_town", "earth/town_farm");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL)
                        .containsKey(new ResourceLocation(AvatarBending.MODID, "earth_town_farm")),
                "worldgen/template_pool earth_town_farm missing");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_data")
    public static void omashuLoads(GameTestHelper helper) {
        assertStructureLoads(helper, "earth_omashu", "earth/omashu");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_data")
    public static void earthRumbleLoads(GameTestHelper helper) {
        assertStructureLoads(helper, "earth_rumble", "earth/earth_rumble");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_data")
    public static void badgermoleCavernLoads(GameTestHelper helper) {
        assertStructureLoads(helper, "earth_badgermole_cavern", "earth/badgermole_cavern",
                "earth/badgermole_maze_a", "earth/badgermole_maze_b", "earth/badgermole_maze_c");
        helper.succeed();
    }

    /** Templates present and non-empty within the verified limits; structure, set and pool
     *  registered; biome tag non-empty. {@code name} is the shared worldgen id (earth_walled_town...). */
    static void assertStructureLoads(GameTestHelper helper, String name, String... templates) {
        for (String t : templates) {
            Optional<StructureTemplate> template = helper.getLevel().getStructureManager()
                    .get(new ResourceLocation(AvatarBending.MODID, t));
            helper.assertTrue(template.isPresent(), "structure template missing: " + t);
            Vec3i size = template.get().getSize();
            helper.assertTrue(size.getX() > 0 && size.getY() > 0 && size.getZ() > 0,
                    "structure template is empty: " + t + " " + size);
            helper.assertTrue(size.getX() <= MAX_HORIZONTAL && size.getZ() <= MAX_HORIZONTAL && size.getY() <= MAX_VERTICAL,
                    "structure template exceeds the verified limits: " + t + " " + size);
        }
        RegistryAccess access = helper.getLevel().registryAccess();
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, name);
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE).containsKey(id), "worldgen/structure missing: " + id);
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(id), "worldgen/structure_set missing: " + id);
        helper.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL).containsKey(id), "worldgen/template_pool missing: " + id);
        TagKey<Biome> tag = TagKey.create(Registries.BIOME, new ResourceLocation(AvatarBending.MODID, "has_structure/" + name));
        int biomes = access.registryOrThrow(Registries.BIOME).getTag(tag).map(HolderSet.Named::size).orElse(0);
        helper.assertTrue(biomes > 0, "biome tag is empty or missing: " + tag.location());
    }
}
