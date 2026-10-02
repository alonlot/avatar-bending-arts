package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthMatter.Bendability;
import com.avatarbending.world.earth.EarthBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Earth spec 2.3 against real, loaded tags. A typo'd id in a tag file empties the whole tag in
 *  1.20.1, which makes stoneAndOresBendForEveryone (or the metal/unbendable tests) go red. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthMatterGameTests {
    private EarthMatterGameTests() {}

    @GameTest(template = "empty", batch = "earth_matter")
    public static void stoneAndOresBendForEveryone(GameTestHelper helper) {
        check(helper, 1, Blocks.STONE, Bendability.BENDABLE, true, true);
        check(helper, 2, Blocks.DEEPSLATE, Bendability.BENDABLE, true, true);
        check(helper, 3, Blocks.IRON_ORE, Bendability.BENDABLE, true, true);
        check(helper, 4, Blocks.SAND, Bendability.BENDABLE, true, true);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_matter")
    public static void blockEntitiesNeverBend(GameTestHelper helper) {
        check(helper, 1, Blocks.CHEST, Bendability.NEVER, false, false);
        // suspicious sand IS tagged bendable (Task 1 ruling) but carries a block entity: the code
        // rule must win over the tag, or an archaeology site could be bent away with its loot
        check(helper, 2, Blocks.SUSPICIOUS_SAND, Bendability.NEVER, false, false);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_matter")
    public static void netheriteNeverBendsEvenForMetalbenders(GameTestHelper helper) {
        check(helper, 1, Blocks.NETHERITE_BLOCK, Bendability.NEVER, false, false);
        // the NEVER result must come from the platinum tag, not from the block being untagged
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(1, 1, 2)));
        helper.assertTrue(state.is(EarthBlockTags.PLATINUM), "netherite_block must be in avatarbending:platinum");
        helper.assertFalse(state.is(EarthBlockTags.BENDABLE), "netherite_block must not be in avatarbending:bendable");
        helper.assertFalse(state.is(EarthBlockTags.METAL), "netherite_block must not be in avatarbending:metal");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_matter")
    public static void unbendableBlocksNeverBend(GameTestHelper helper) {
        check(helper, 1, Blocks.BEDROCK, Bendability.NEVER, false, false);
        check(helper, 2, Blocks.OBSIDIAN, Bendability.NEVER, false, false);
        // NEVER must come from the unbendable tag, not from the blocks being untagged
        for (int x = 1; x <= 2; x++) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(x, 1, 2)));
            helper.assertTrue(state.is(EarthBlockTags.UNBENDABLE), "block " + x + " must be in avatarbending:unbendable");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_matter")
    public static void ironIsForMetalbendersOnly(GameTestHelper helper) {
        check(helper, 1, Blocks.IRON_BLOCK, Bendability.METAL, false, true);
        check(helper, 2, Blocks.RAW_IRON_BLOCK, Bendability.METAL, false, true);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_matter")
    public static void untaggedBlocksNeverBend(GameTestHelper helper) {
        check(helper, 1, Blocks.OAK_PLANKS, Bendability.NEVER, false, false);
        helper.succeed();
    }

    /** P-30: glass is bendable matter (earth spec line 27) though a weak ground surface. */
    @GameTest(template = "empty", batch = "earth_matter")
    public static void glassIsBendableMatterButPanesAreNot(GameTestHelper helper) {
        check(helper, 1, Blocks.GLASS, Bendability.BENDABLE, true, true);
        check(helper, 2, Blocks.RED_STAINED_GLASS, Bendability.BENDABLE, true, true);
        check(helper, 3, Blocks.TINTED_GLASS, Bendability.BENDABLE, true, true);
        check(helper, 4, Blocks.GLASS_PANE, Bendability.NEVER, false, false);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, int x, Block block, Bendability expected,
                              boolean nonMetalbenderCanBend, boolean metalbenderCanBend) {
        BlockPos rel = new BlockPos(x, 1, 2);
        helper.setBlock(rel, block);
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(rel);
        BlockState state = level.getBlockState(abs);
        Bendability got = EarthBlockTags.of(level, abs, state);
        String name = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block));
        helper.assertTrue(got == expected, name + ": expected " + expected + " but was " + got);
        helper.assertTrue(EarthBlockTags.canBend(level, abs, state, false) == nonMetalbenderCanBend,
                name + ": non-metalbender canBend should be " + nonMetalbenderCanBend);
        helper.assertTrue(EarthBlockTags.canBend(level, abs, state, true) == metalbenderCanBend,
                name + ": metalbender canBend should be " + metalbenderCanBend);
    }
}
