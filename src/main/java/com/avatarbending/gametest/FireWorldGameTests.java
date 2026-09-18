package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.DragonStepPlateBlock;
import com.avatarbending.registry.FireBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless verification of Plan 1E's Fire Nation world blocks and structures. Shares the
 * "empty" template with {@link FireFistsGameTests} (see its class javadoc for the template and
 * the headless-player constraints). Later Plan 1E tasks add their tests here.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireWorldGameTests {

    private FireWorldGameTests() {}

    // ------------------------------------------------------------------
    // Task 2: a player standing on a Dancing Dragon step pad powers it, and the pad resets
    // after DragonStepPlateBlock.RESET_TICKS.
    //
    // The player is moved with Entity#move, which is exactly the path a real player's
    // movement takes into Entity#checkInsideBlocks -> Block#entityInside, so the production
    // entityInside/scheduleTick/tick code is what flips and resets POWERED - nothing is
    // hand-copied here. makeMockPlayer's Player is never added to the level, so it is not
    // re-ticked afterward and cannot re-trigger the pad while we wait for the reset.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void dragonStepPlatePowersUnderPlayerAndResets(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        BlockPos plate = new BlockPos(2, 1, 2);
        BlockState placed = FireBlocks.DRAGON_STEP_PLATE.get().defaultBlockState()
                .setValue(DragonStepPlateBlock.STEP, 7);
        helper.setBlock(plate, placed);
        helper.assertBlockProperty(plate, DragonStepPlateBlock.POWERED, false);

        Player player = helper.makeMockPlayer();
        BlockPos abs = helper.absolutePos(plate);
        // Feet just above the pad's 1/16-high top face; the small downward move settles the
        // player onto it and runs the inside-block check like any real movement tick.
        player.moveTo(abs.getX() + 0.5, abs.getY() + 0.1, abs.getZ() + 0.5, 0f, 0f);
        player.move(MoverType.SELF, new Vec3(0.0, -0.1, 0.0));

        helper.assertBlockProperty(plate, DragonStepPlateBlock.POWERED, true);
        helper.assertBlockProperty(plate, DragonStepPlateBlock.STEP, 7);

        int resetTicks = DragonStepPlateBlock.RESET_TICKS;
        helper.runAtTickTime(resetTicks - 5, () ->
                helper.assertBlockProperty(plate, DragonStepPlateBlock.POWERED, true));
        helper.runAtTickTime(resetTicks + 5, () -> {
            helper.assertBlockProperty(plate, DragonStepPlateBlock.POWERED, false);
            helper.assertBlockProperty(plate, DragonStepPlateBlock.STEP, 7);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Task 2 fix round 1: a player standing exactly on the shared corner of two diagonally
    // touching pads fires at most one of them. 1.20.1's Entity#checkInsideBlocks calls
    // entityInside for every block the player's bounding box overlaps (0.6 wide, so it spans
    // both pads here), so without DragonStepPlateBlock's feet-position guard both would power
    // in the same tick, in loop order rather than form order.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void dragonStepPlateOnSharedCornerFiresAtMostOnePad(GameTestHelper helper) {
        for (int x = 0; x < 6; x++) {
            for (int z = 0; z < 6; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        BlockPos padA = new BlockPos(2, 1, 2);
        BlockPos padB = new BlockPos(3, 1, 3);
        BlockState pad = FireBlocks.DRAGON_STEP_PLATE.get().defaultBlockState();
        helper.setBlock(padA, pad.setValue(DragonStepPlateBlock.STEP, 0));
        helper.setBlock(padB, pad.setValue(DragonStepPlateBlock.STEP, 1));

        Player player = helper.makeMockPlayer();
        BlockPos corner = helper.absolutePos(padB); // padB's min x/z corner == padA's max corner
        player.moveTo(corner.getX(), corner.getY() + 0.1, corner.getZ(), 0f, 0f);
        player.move(MoverType.SELF, new Vec3(0.0, -0.1, 0.0));

        boolean aPowered = helper.getBlockState(padA).getValue(DragonStepPlateBlock.POWERED);
        boolean bPowered = helper.getBlockState(padB).getValue(DragonStepPlateBlock.POWERED);
        helper.assertFalse(aPowered && bPowered,
                "a player on the shared corner of two diagonal pads must fire at most one of them");
        helper.assertTrue(aPowered || bPowered,
                "setup: the player on the corner must still fire the pad under its feet");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 2 fix round 1 ruling: both trial blocks are unbreakable and blast-proof (they have
    // no loot table, so breaking one would permanently soft-lock the trial).
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void trialBlocksAreUnbreakableAndBlastProof(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        for (var block : new net.minecraft.world.level.block.Block[] {
                FireBlocks.DRAGON_STEP_PLATE.get(), FireBlocks.RISING_PEDESTAL.get()}) {
            BlockState state = block.defaultBlockState();
            helper.assertTrue(state.getDestroySpeed(helper.getLevel(), helper.absolutePos(pos)) < 0f,
                    block + " must be unbreakable (destroy speed -1)");
            helper.assertTrue(block.getExplosionResistance() >= 3600000.0f,
                    block + " must be immune to explosions");
        }
        helper.succeed();
    }
}
