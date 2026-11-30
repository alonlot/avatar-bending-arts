package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.EarthbentGateBlock;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthBlockTags;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * P-19 earthbent gates, driven through Plan 3A's real {@link EarthPulses#deliver} and the real
 * scheduled-tick close. Canon: earth spec 4 (Ba Sing Se and Omashu gates, the Omashu palace).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthbentGateGameTests {

    private EarthbentGateGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 200, batch = "earth_world_gate")
    public static void earthPulseOpensTheWholeGateThenItRecloses(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        List<BlockPos> gate = buildGate(helper, 5, 1, 5, 3, 3, 1);
        ServerPlayer bender = EarthWorldTestSupport.player(helper, Element.EARTH);

        EarthPulses.deliver(helper.getLevel(), helper.absolutePos(new BlockPos(6, 2, 5)), bender,
                EarthPulseKind.WALL);

        for (BlockPos p : gate) {
            BlockState s = helper.getBlockState(p);
            helper.assertTrue(s.getValue(EarthbentGateBlock.OPEN),
                    "every block of the connected gate must open, not only the one hit: " + p);
            helper.assertTrue(s.getCollisionShape(helper.getLevel(), helper.absolutePos(p)).isEmpty(),
                    "an open gate block must have no collision: " + p);
        }
        helper.runAfterDelay(EarthbentGateBlock.OPEN_TICKS + 5, () -> {
            for (BlockPos p : gate) {
                helper.assertFalse(helper.getBlockState(p).getValue(EarthbentGateBlock.OPEN),
                        "an unobstructed gate must close again after OPEN_TICKS: " + p);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300, batch = "earth_world_gate")
    public static void gateStaysOpenWhileSomethingStandsInIt(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        List<BlockPos> gate = buildGate(helper, 5, 1, 5, 3, 3, 1);
        ServerPlayer bender = EarthWorldTestSupport.player(helper, Element.EARTH);
        EarthPulses.deliver(helper.getLevel(), helper.absolutePos(new BlockPos(5, 1, 5)), bender,
                EarthPulseKind.STRIKE);
        Mob inTheWay = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 5));

        helper.runAfterDelay(EarthbentGateBlock.OPEN_TICKS + 5, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 5)).getValue(EarthbentGateBlock.OPEN),
                    "a gate must not close on an entity standing in it");
            inTheWay.discard();
        });
        helper.runAfterDelay(EarthbentGateBlock.OPEN_TICKS + EarthbentGateBlock.RETRY_TICKS + 15, () -> {
            for (BlockPos p : gate) {
                helper.assertFalse(helper.getBlockState(p).getValue(EarthbentGateBlock.OPEN),
                        "once clear, the gate must close on its retry tick: " + p);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "earth_world_gate")
    public static void nonEarthbendersCannotOpenTheGate(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        List<BlockPos> gate = buildGate(helper, 5, 1, 5, 3, 3, 1);
        BlockPos hit = helper.absolutePos(new BlockPos(6, 2, 5));
        EarthPulses.deliver(helper.getLevel(), hit, EarthWorldTestSupport.player(helper, Element.FIRE),
                EarthPulseKind.WALL);
        EarthPulses.deliver(helper.getLevel(), hit, EarthWorldTestSupport.player(helper, Element.NONE),
                EarthPulseKind.WALL);
        for (BlockPos p : gate) {
            helper.assertFalse(helper.getBlockState(p).getValue(EarthbentGateBlock.OPEN),
                    "only an earthbender's pulse may open a gate: " + p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_gate")
    public static void floodFillStopsAtTheCap(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        List<BlockPos> wall = buildGate(helper, 0, 1, 4, 16, 5, 2);         // 160 connected blocks
        EarthPulses.deliver(helper.getLevel(), helper.absolutePos(new BlockPos(8, 3, 4)),
                EarthWorldTestSupport.player(helper, Element.EARTH), EarthPulseKind.WALL);
        int open = 0;
        for (BlockPos p : wall) {
            if (helper.getBlockState(p).getValue(EarthbentGateBlock.OPEN)) open++;
        }
        helper.assertTrue(open == EarthbentGateBlock.FLOOD_CAP,
                "the flood fill must open exactly FLOOD_CAP blocks of an oversized gate, opened " + open);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_world_gate")
    public static void gateIsUnbendableAndDropsNothing(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        BlockPos rel = new BlockPos(3, 1, 3);
        helper.setBlock(rel, EarthBlocks.EARTHBENT_GATE.get());
        BlockPos abs = helper.absolutePos(rel);
        helper.assertTrue(EarthBlockTags.of(helper.getLevel(), abs, helper.getBlockState(rel))
                        == EarthMatter.Bendability.NEVER,
                "the gate must classify NEVER -- earthbending opens it, never moves it");
        helper.getLevel().destroyBlock(abs, true);
        helper.assertTrue(helper.getEntities(EntityType.ITEM, rel, 3.0D).isEmpty(),
                "a destroyed gate must drop nothing");
        helper.succeed();
    }

    /** Fills a w x h x d box of closed gate blocks from relative (x0, y0, z0); returns its cells. */
    private static List<BlockPos> buildGate(GameTestHelper helper, int x0, int y0, int z0, int w, int h, int d) {
        List<BlockPos> cells = new ArrayList<>();
        BlockState closed = EarthBlocks.EARTHBENT_GATE.get().defaultBlockState();
        for (int x = x0; x < x0 + w; x++) {
            for (int y = y0; y < y0 + h; y++) {
                for (int z = z0; z < z0 + d; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    helper.setBlock(p, closed);
                    cells.add(p);
                }
            }
        }
        return cells;
    }
}
