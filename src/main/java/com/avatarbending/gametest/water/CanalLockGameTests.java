package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.block.water.CanalLockStoneBlock;
import com.avatarbending.block.water.WaterBendingTarget;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.CanalLockGeometry;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.registry.WaterWorldBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Plan C Task 6: the canal lock, driven through the {@link WaterBendingTarget} seam exactly as
 * Plan D's WaterWorldEdit will call it. The chamber is built in the arena from
 * {@link CanalLockGeometry}; Task 8 repeats the rise on the real canal_lock template, which is
 * what proves canal_lock.py and the Java geometry agree.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CanalLockGameTests {

    /** Stone facing north: inward = south (+z), along = east (+x). */
    private static final BlockPos STONE = new BlockPos(6, 6, 3);
    private static final Direction FACING = Direction.NORTH;
    /** Three layers at 10 ticks each, plus the gate, plus margin. */
    static final int CYCLE_TICKS = 120;

    /** AM-2: Plan C's lock tests run in their own batch; nothing here moves the clock or weather. */
    public static final String BATCH = "water_world_lock";

    private CanalLockGameTests() {}

    static BlockPos rel(BlockPos stone, Direction facing, int along, int inward, int up) {
        return CanalLockStoneBlock.cellPos(stone, facing, new CanalLockGeometry.Cell(along, inward, up));
    }

    /** A LOW lock: walls, floor, low water, lower gate open (air), upper gate shut. */
    static void buildChamber(GameTestHelper helper) {
        WaterWorldTestSupport.sealedArena(helper);
        for (int a = -5; a <= 5; a++) {
            for (int w = 0; w <= 4; w++) {
                helper.setBlock(rel(STONE, FACING, a, w, CanalLockGeometry.FLOOR_DY), Blocks.STONE);
                for (int dy = CanalLockGeometry.FLOOR_DY + 1; dy <= 3; dy++) {
                    boolean wall = w == 0 || w == 4 || Math.abs(a) == 5;
                    if (wall) helper.setBlock(rel(STONE, FACING, a, w, dy), Blocks.STONE);
                    else if (dy <= CanalLockGeometry.LOW_SURFACE_DY) helper.setBlock(rel(STONE, FACING, a, w, dy), Blocks.WATER);
                }
            }
        }
        for (CanalLockGeometry.Cell c : CanalLockGeometry.gate(true)) {
            helper.setBlock(rel(STONE, FACING, c.along(), c.inward(), c.up()), WaterWorldBlocks.CANAL_LOCK_GATE.get());
        }
        helper.setBlock(STONE, WaterWorldBlocks.CANAL_LOCK_STONE.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, FACING));
    }

    static void bend(GameTestHelper helper, BlockPos stoneRel, ServerPlayer bender) {
        BlockState state = helper.getBlockState(stoneRel);
        ((WaterBendingTarget) state.getBlock()).onWaterBending(helper.getLevel(), helper.absolutePos(stoneRel),
                bender, WaterPhase.LIQUID);
    }

    static void assertHigh(GameTestHelper helper, BlockPos stone, Direction facing) {
        helper.assertTrue(helper.getBlockState(stone).getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.HIGH,
                "the lock must come to rest HIGH");
        for (int layer = 0; layer < CanalLockGeometry.LAYERS; layer++) {
            for (CanalLockGeometry.Cell c : CanalLockGeometry.layer(layer)) {
                helper.assertTrue(helper.getBlockState(rel(stone, facing, c.along(), c.inward(), c.up())).is(Blocks.WATER),
                        "the water level must really rise: layer " + layer + " at " + c);
            }
        }
        for (CanalLockGeometry.Cell c : CanalLockGeometry.gate(true)) {
            helper.assertTrue(helper.getBlockState(rel(stone, facing, c.along(), c.inward(), c.up())).is(Blocks.WATER),
                    "the upper gate opens into the upper canal");
        }
        for (CanalLockGeometry.Cell c : CanalLockGeometry.gate(false)) {
            helper.assertTrue(helper.getBlockState(rel(stone, facing, c.along(), c.inward(), c.up()))
                    .is(WaterWorldBlocks.CANAL_LOCK_GATE.get()), "the lower gate closed behind the boat");
        }
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH, timeoutTicks = CYCLE_TICKS)
    public static void canalLockRisesWhenWaterIsBentAtIt(GameTestHelper helper) {
        buildChamber(helper);
        bend(helper, STONE, WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE));
        helper.succeedWhen(() -> assertHigh(helper, STONE, FACING));
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH, timeoutTicks = 2 * CYCLE_TICKS)
    public static void canalLockFallsBackWhenBentAgain(GameTestHelper helper) {
        buildChamber(helper);
        ServerPlayer bender = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        bend(helper, STONE, bender);
        helper.runAfterDelay(CYCLE_TICKS - 20, () -> {
            assertHigh(helper, STONE, FACING);
            bend(helper, STONE, bender);
        });
        helper.runAfterDelay(2 * CYCLE_TICKS - 30, () -> {
            helper.assertTrue(helper.getBlockState(STONE).getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.LOW,
                    "a second bend lowers the lock");
            for (CanalLockGeometry.Cell c : CanalLockGeometry.layer(0)) {
                helper.assertTrue(helper.getBlockState(rel(STONE, FACING, c.along(), c.inward(), c.up())).isAir(),
                        "the risen water drains away");
            }
            for (CanalLockGeometry.Cell c : CanalLockGeometry.gate(false)) {
                helper.assertTrue(helper.getBlockState(rel(STONE, FACING, c.along(), c.inward(), c.up())).isAir(),
                        "the lower gate opens again");
            }
            helper.succeed();
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH, timeoutTicks = CYCLE_TICKS)
    public static void canalLockRefusesABloodbender(GameTestHelper helper) {
        buildChamber(helper);
        ServerPlayer bloodbender = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER);
        WaterWorldTestSupport.markBloodbender(bloodbender);
        bend(helper, STONE, bloodbender);
        helper.runAfterDelay(CYCLE_TICKS - 20, () -> {
            helper.assertTrue(helper.getBlockState(STONE).getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.LOW,
                    "the canal locks refuse to open for a bloodbender (water spec 2.3)");
            for (CanalLockGeometry.Cell c : CanalLockGeometry.layer(0)) {
                helper.assertTrue(helper.getBlockState(rel(STONE, FACING, c.along(), c.inward(), c.up())).isAir(),
                        "no water rose");
            }
            helper.succeed();
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH, timeoutTicks = CYCLE_TICKS)
    public static void canalLockIgnoresANonWaterbender(GameTestHelper helper) {
        buildChamber(helper);
        ServerPlayer firebender = WaterWorldTestSupport.player(helper);
        WaterWorldTestSupport.state(firebender).forceElement(Element.FIRE);
        bend(helper, STONE, firebender);
        helper.runAfterDelay(CYCLE_TICKS - 20, () -> {
            helper.assertTrue(helper.getBlockState(STONE).getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.LOW,
                    "only waterbending opens the lock");
            helper.succeed();
        });
    }

    /**
     * AM-4: Plan D's deferred acceptance test (the placeholder in its WaterWorldEditGameTests). A
     * water cast that reaches a {@link WaterBendingTarget} through Plan D's real edit path
     * ({@link WaterWorldEdit#applyWater}, the entry point of every liquid edit) tells the target it
     * was bent and does NOT edit it: the block is not replaced or waterlogged and no edit budget is
     * spent. The notification is visible because the lock starts to rise.
     */
    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH, timeoutTicks = CYCLE_TICKS)
    public static void waterBendingTargetIsNotifiedNotEdited(GameTestHelper helper) {
        buildChamber(helper);
        ServerPlayer bender = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        BlockEditBudget budget = WaterWorldEdit.budget(8);
        boolean handled = WaterWorldEdit.applyWater(helper.getLevel(), bender, helper.absolutePos(STONE),
                FACING, budget, PhaseChangeRules.NOVICE_FREEZE);
        helper.assertTrue(handled, "applyWater must report the target as handled");
        BlockState after = helper.getBlockState(STONE);
        helper.assertTrue(after.is(WaterWorldBlocks.CANAL_LOCK_STONE.get()), "the target block is not replaced");
        helper.assertTrue(after.getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.RISING,
                "the target was notified: the lock starts to rise");
        helper.assertTrue(budget.spent() == 0, "notifying a target spends no edit budget, spent " + budget.spent());
        helper.succeedWhen(() -> assertHigh(helper, STONE, FACING));
    }
}
