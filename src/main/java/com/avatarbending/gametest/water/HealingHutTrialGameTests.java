package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.ChiPathNodeBlock;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.ChiPathRoute;
import com.avatarbending.registry.WaterWorldBlocks;
import com.avatarbending.worldgen.water.HealingHutTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Comparator;
import java.util.List;

/**
 * Plan C Task 4: the healing-hut chi-path trial, through the real mannequin and node blocks.
 * The figure here mirrors agna_qela_school.py's ROUTE and BRANCHES; Task 10 repeats the passing
 * run on the real healing_hut template.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class HealingHutTrialGameTests {

    /** AM-2: never the default batch. Sessions are per player and the figure search is 6 blocks,
     *  so the tests share one batch; none moves the clock or the weather. */
    public static final String BATCH = "water_world_healing";

    private static final BlockPos HEAD = new BlockPos(10, 6, 5);
    /** Route steps 0..5, then the branches, as (x, y) on the plane z = 5 (same as the hut). */
    private static final int[][] ROUTE = {{10, 5}, {10, 4}, {10, 3}, {11, 3}, {12, 3}, {12, 2}};
    private static final int[][] BRANCHES = {{9, 5}, {11, 5}, {9, 3}, {11, 2}};

    private HealingHutTrialGameTests() {}

    static void buildFigure(GameTestHelper helper) {
        WaterWorldTestSupport.sealedArena(helper);
        WaterWorldTestSupport.floor(helper, 24, 24, Blocks.PACKED_ICE);
        helper.setBlock(HEAD, WaterWorldBlocks.CHI_PATH_MANNEQUIN.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        for (int step = 0; step < ROUTE.length; step++) {
            helper.setBlock(new BlockPos(ROUTE[step][0], ROUTE[step][1], 5), WaterWorldBlocks.CHI_PATH_NODE.get()
                    .defaultBlockState().setValue(ChiPathNodeBlock.STEP, step));
        }
        for (int[] b : BRANCHES) {
            helper.setBlock(new BlockPos(b[0], b[1], 5), WaterWorldBlocks.CHI_PATH_NODE.get().defaultBlockState()
                    .setValue(ChiPathNodeBlock.BRANCH, true));
        }
    }

    /** The route's nodes found in the structure, ordered by step. */
    static List<BlockPos> route(GameTestHelper helper) {
        List<BlockPos> nodes = WaterWorldTestSupport.findAll(helper, s -> s.getBlock() instanceof ChiPathNodeBlock
                && !s.getValue(ChiPathNodeBlock.BRANCH));
        nodes.sort(Comparator.comparingInt(p -> helper.getBlockState(p).getValue(ChiPathNodeBlock.STEP)));
        return nodes;
    }

    static List<BlockPos> branches(GameTestHelper helper) {
        return WaterWorldTestSupport.findAll(helper, s -> s.getBlock() instanceof ChiPathNodeBlock
                && s.getValue(ChiPathNodeBlock.BRANCH));
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void healingTrialTeachesHealingWhenTracedInOrder(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(HEAD, adept);
        helper.assertTrue(HealingHutTrial.isActive(adept), "an Adept using the mannequin must begin the trial");
        List<BlockPos> route = route(helper);
        for (int i = 0; i < route.size() - 1; i++) {
            helper.useBlock(route.get(i), adept);
            helper.assertTrue(helper.getBlockState(route.get(i)).getValue(ChiPathNodeBlock.LIT),
                    "a traced node glows (step " + i + ")");
        }
        helper.useBlock(route.get(route.size() - 1), adept);
        BenderState state = WaterWorldTestSupport.state(adept);
        helper.assertTrue(state.hasLearned(HealingHutTrial.HEALING_ID), "completing the path teaches Healing");
        helper.assertTrue(state.getTier() == MasteryTier.MASTER, "completing the path grants Master tier");
        helper.assertFalse(HealingHutTrial.isActive(adept), "the trial ends on success");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void healingTrialFailsOnABranch(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(HEAD, adept);
        helper.useBlock(route(helper).get(0), adept);
        helper.useBlock(branches(helper).get(0), adept);
        BenderState state = WaterWorldTestSupport.state(adept);
        helper.assertFalse(HealingHutTrial.isActive(adept), "crossing a branch ends the trial");
        helper.assertFalse(state.hasLearned(HealingHutTrial.HEALING_ID), "a failed trial teaches nothing");
        helper.assertTrue(state.getTier() == MasteryTier.ADEPT, "a failed trial grants nothing");
        for (BlockPos p : route(helper)) {
            helper.assertFalse(helper.getBlockState(p).getValue(ChiPathNodeBlock.LIT), "a failed trial puts the path out");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void healingTrialFailsOutOfOrder(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(HEAD, adept);
        helper.useBlock(route(helper).get(2), adept);
        helper.assertFalse(HealingHutTrial.isActive(adept), "skipping ahead on the path ends the trial");
        helper.assertFalse(WaterWorldTestSupport.state(adept).hasLearned(HealingHutTrial.HEALING_ID), "nothing learned");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = ChiPathRoute.TIME_LIMIT_TICKS + 100, batch = BATCH)
    public static void healingTrialFailsOnTimeout(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(HEAD, adept);
        helper.useBlock(route(helper).get(0), adept);
        helper.runAfterDelay(ChiPathRoute.TIME_LIMIT_TICKS + 10, () -> {
            helper.assertFalse(HealingHutTrial.isActive(adept),
                    "the mannequin's scheduled tick must end a trial whose time ran out");
            List<BlockPos> route = route(helper);
            for (BlockPos p : route) helper.useBlock(p, adept);
            helper.assertFalse(WaterWorldTestSupport.state(adept).hasLearned(HealingHutTrial.HEALING_ID),
                    "tracing after the timeout teaches nothing");
            helper.succeed();
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void healingTrialNeedsAdept(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer novice = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        helper.useBlock(HEAD, novice);
        helper.assertFalse(HealingHutTrial.isActive(novice), "a Novice may not take the master trial (ruling P-6)");
        ServerPlayer bloodbender = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        WaterWorldTestSupport.markBloodbender(bloodbender);
        helper.useBlock(HEAD, bloodbender);
        helper.assertFalse(HealingHutTrial.isActive(bloodbender), "the healers refuse a bloodbender (P-3)");
        helper.succeed();
    }

}
