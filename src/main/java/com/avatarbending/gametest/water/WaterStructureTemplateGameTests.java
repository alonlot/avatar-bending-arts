package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

/**
 * Plan C structure checks: every water template loads at the size its build script declares,
 * and the mechanism pieces work when placed from their real templates -- which is what proves
 * the Python builds and the Java blocks agree (geometry, properties, lighting).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterStructureTemplateGameTests {

    /** AM-2: Plan C tests never run in the default batch. This batch does not move the clock. */
    public static final String BATCH = "water_world_templates";

    private WaterStructureTemplateGameTests() {}

    // ------------------------------------------------------------------ shared

    static StructureTemplate template(GameTestHelper helper, String path, int x, int y, int z) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, path);
        Optional<StructureTemplate> template = helper.getLevel().getStructureManager().get(id);
        helper.assertTrue(template.isPresent(), "template " + id + " must load from data/avatarbending/structures/");
        Vec3i size = template.get().getSize();
        helper.assertTrue(size.getX() == x && size.getY() == y && size.getZ() == z,
                id + " must be " + x + "x" + y + "x" + z + " as its build script declares, got " + size);
        return template.get();
    }

    static int count(StructureTemplate template, Block block) {
        return template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block).size();
    }

    /** The snowy-plains biome's own freeze/snow rules, applied at a real position in the test. */
    static Biome snowyPlains(GameTestHelper helper) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(Biomes.SNOWY_PLAINS).value();
    }

    // ------------------------------------------------------------------ Task 1

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void waterArenaTemplateLoads(GameTestHelper helper) {
        template(helper, "water/pieces/arena", 24, 12, 24);
        helper.succeed();
    }
}
