package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.ChuteLiftPadBlock;
import com.avatarbending.core.Element;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.ChuteLiftTracker;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Omashu delivery chute's loading points (P-19), on a real ramp with a real minecart ticking
 * through vanilla rail physics, the real pad and the real tracker.
 *
 * <p>Ramp (relative, all at z=5): bottom pad at (1,1) under a flat rail at (1,2); ascending rails
 * at (2,2) and (4,3); flat rail at (3,3); upper pad at (5,3) under a flat rail at (5,4); five more
 * flat rails (6..10, 4); a stop block at (11,4). Without the tracker a launched cart would run on
 * past the upper pad to the stop block -- which is what makes "it parked on the pad" meaningful.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ChuteLiftPadGameTests {

    private static final BlockPos LOWER_PAD = new BlockPos(1, 1, 5);
    private static final BlockPos LOWER_RAIL = new BlockPos(1, 2, 5);
    private static final BlockPos UPPER_RAIL = new BlockPos(5, 4, 5);

    private ChuteLiftPadGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 200, batch = "earth_world_chute")
    public static void raisePulseLiftsTheCartUphillAndItParksAtTheNextPad(GameTestHelper helper) {
        buildRamp(helper);
        Minecart cart = helper.spawn(EntityType.MINECART, new Vec3(1.5D, 2.0D, 5.5D));
        ServerPlayer bender = EarthWorldTestSupport.player(helper, Element.EARTH);
        helper.runAfterDelay(5, () -> EarthPulses.deliver(helper.getLevel(), helper.absolutePos(LOWER_PAD),
                bender, EarthPulseKind.RAISE));
        helper.runAfterDelay(85, () -> {
            // Compare ABSOLUTE positions: GameTestHelper.relativePos mirrors x/z in 1.20.1.
            BlockPos at = cart.blockPosition();
            helper.assertTrue(at.equals(helper.absolutePos(UPPER_RAIL)),
                    "the lifted cart must stop on the next loading point's rail "
                            + helper.absolutePos(UPPER_RAIL) + ", is at " + at);
            helper.assertTrue(cart.getDeltaMovement().horizontalDistance() < 0.01D,
                    "the parked cart must be at rest, speed " + cart.getDeltaMovement().horizontalDistance());
            helper.assertFalse(ChuteLiftTracker.isTracked(cart), "a parked cart is no longer tracked");
            finish(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "earth_world_chute")
    public static void strikesAndNonEarthbendersDoNotLift(GameTestHelper helper) {
        buildRamp(helper);
        Minecart cart = helper.spawn(EntityType.MINECART, new Vec3(1.5D, 2.0D, 5.5D));
        ServerLevel level = helper.getLevel();
        BlockPos pad = helper.absolutePos(LOWER_PAD);
        helper.runAfterDelay(5, () -> {
            EarthPulses.deliver(level, pad, EarthWorldTestSupport.player(helper, Element.FIRE), EarthPulseKind.RAISE);
            EarthPulses.deliver(level, pad, EarthWorldTestSupport.player(helper, Element.NONE), EarthPulseKind.WAVE);
            EarthPulses.deliver(level, pad, EarthWorldTestSupport.player(helper, Element.EARTH), EarthPulseKind.STRIKE);
        });
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(cart.blockPosition().equals(helper.absolutePos(LOWER_RAIL)),
                    "only an earthbender's RAISE or WAVE pulse may lift a cart");
            helper.assertFalse(ChuteLiftTracker.isTracked(cart), "nothing was launched, nothing is tracked");
            finish(helper);
        });
    }

    /**
     * Ends the test without leaving loose rails: clearing the plot afterwards would pop each rail
     * as an item that lands in a neighbouring plot, where another test's "nothing drops" sees it.
     * The rails go first with no neighbour update (so no drop), then any item in the plot is discarded.
     */
    private static void finish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos rel : RAIL_CELLS) {
            BlockPos abs = helper.absolutePos(rel);
            if (level.getBlockState(abs).is(Blocks.RAIL)) level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, EarthTestSupport.arena(helper).inflate(2))
                .forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    private static final java.util.List<BlockPos> RAIL_CELLS = railCells();

    private static java.util.List<BlockPos> railCells() {
        java.util.List<BlockPos> cells = new java.util.ArrayList<>();
        cells.add(LOWER_RAIL);
        cells.add(new BlockPos(2, 2, 5));
        cells.add(new BlockPos(3, 3, 5));
        cells.add(new BlockPos(4, 3, 5));
        for (int x = 5; x <= 10; x++) cells.add(new BlockPos(x, 4, 5));
        return cells;
    }

    private static void buildRamp(GameTestHelper helper) {
        EarthWorldTestSupport.floor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        BlockState padEast = EarthBlocks.CHUTE_LIFT_PAD.get().defaultBlockState()
                .setValue(ChuteLiftPadBlock.FACING, Direction.EAST);
        helper.setBlock(new BlockPos(0, 1, 5), Blocks.STONE);           // west stop
        helper.setBlock(new BlockPos(0, 2, 5), Blocks.STONE);
        helper.setBlock(LOWER_PAD, padEast);
        helper.setBlock(new BlockPos(2, 1, 5), Blocks.STONE);
        for (int y = 1; y <= 2; y++) {
            helper.setBlock(new BlockPos(3, y, 5), Blocks.STONE);
            helper.setBlock(new BlockPos(4, y, 5), Blocks.STONE);
            helper.setBlock(new BlockPos(5, y, 5), Blocks.STONE);
        }
        helper.setBlock(new BlockPos(5, 3, 5), padEast);                // upper pad
        for (int x = 6; x <= 10; x++) {
            for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        }
        for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(11, y, 5), Blocks.STONE);   // east stop

        Map<BlockPos, RailShape> rails = new LinkedHashMap<>();
        rails.put(LOWER_RAIL, RailShape.EAST_WEST);
        rails.put(new BlockPos(2, 2, 5), RailShape.ASCENDING_EAST);
        rails.put(new BlockPos(3, 3, 5), RailShape.EAST_WEST);
        rails.put(new BlockPos(4, 3, 5), RailShape.ASCENDING_EAST);
        for (int x = 5; x <= 10; x++) rails.put(new BlockPos(x, 4, 5), RailShape.EAST_WEST);
        // Two passes. Placing a rail over air runs BaseRailBlock.onPlace, which re-shapes it against
        // its neighbours; re-setting the same block skips that (onPlace returns early when the old
        // state is the same block -- verified with javap), so pass two pins the intended shapes.
        // Flag UPDATE_CLIENTS: no neighbour updates.
        for (int pass = 0; pass < 2; pass++) {
            for (Map.Entry<BlockPos, RailShape> e : rails.entrySet()) {
                level.setBlock(helper.absolutePos(e.getKey()),
                        Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, e.getValue()), Block.UPDATE_CLIENTS);
            }
        }
        for (Map.Entry<BlockPos, RailShape> e : rails.entrySet()) {
            helper.assertTrue(helper.getBlockState(e.getKey()).getValue(RailBlock.SHAPE) == e.getValue(),
                    "setup: rail at " + e.getKey() + " is not " + e.getValue());
        }
    }
}
