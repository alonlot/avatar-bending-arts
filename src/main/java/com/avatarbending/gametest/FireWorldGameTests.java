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
}
