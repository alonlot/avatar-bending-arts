package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthCommandAndPulseGameTests {
    private EarthCommandAndPulseGameTests() {}

    /** Both "bending" registrations must coexist in the live dispatcher. */
    @GameTest(template = "empty", batch = "earth_command_pulse")
    public static void earthUndoMergesIntoTheBendingCommand(GameTestHelper helper) {
        CommandNode<CommandSourceStack> bending = helper.getLevel().getServer().getCommands()
                .getDispatcher().getRoot().getChild("bending");
        helper.assertTrue(bending != null, "/bending must exist");
        CommandNode<CommandSourceStack> earth = bending.getChild("earth");
        helper.assertTrue(earth != null && earth.getChild("undo") != null, "/bending earth undo must exist");
        helper.assertTrue(bending.getChild("awaken") != null, "BendCommand's /bending awaken must survive the merge");
        helper.succeed();
    }

    /** No receiver blocks exist before Plan 3C; plain terrain must report "not handled". */
    @GameTest(template = "empty", batch = "earth_command_pulse")
    public static void pulsesAgainstPlainTerrainAreNotHandled(GameTestHelper helper) {
        helper.setBlock(2, 1, 2, Blocks.STONE);
        ServerPlayer bender = EarthTestPlayers.earthbender(helper, 4, 1, 4, false);
        BlockPos stone = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos air = helper.absolutePos(new BlockPos(2, 2, 2));
        for (EarthPulseKind kind : EarthPulseKind.values()) {
            helper.assertTrue(!EarthPulses.deliver(helper.getLevel(), stone, bender, kind), "stone is not a receiver");
            helper.assertTrue(!EarthPulses.deliver(helper.getLevel(), air, bender, kind), "air is not a receiver");
        }
        helper.succeed();
    }
}
