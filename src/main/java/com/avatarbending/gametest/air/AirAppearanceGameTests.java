package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.command.air.AirCommand;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import com.avatarbending.network.air.SSyncAirPacket;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** 4A Task 12: the /bending air debug commands and the appearance that reaches other clients. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirAppearanceGameTests {
    private static final String BATCH = "air_appearance";

    private AirAppearanceGameTests() {}

    @GameTest(template = "empty", batch = BATCH)
    public static void commandHelpersDriveTheAirState(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        AirState s = AirTestSupport.airData(player).state();

        helper.assertTrue(AirCommand.setTattooed(player, true).ok() && s.isTattooed(), "tattoo on");
        helper.assertTrue(AirCommand.setHeadStyle(player, "SHAVED").ok() && s.getHeadStyle() == HeadStyle.SHAVED, "head shaved");
        helper.assertFalse(AirCommand.setHeadStyle(player, "mohawk").ok(), "an unknown style is refused");
        helper.assertTrue(s.getHeadStyle() == HeadStyle.SHAVED, "and changes nothing");
        helper.assertTrue(AirCommand.setTiers(player, 36).ok() && s.clearedTierCount() == 36, "tiers set");
        helper.assertTrue(AirCommand.setStrictVow(player, true).ok() && s.isStrictVow(), "vow taken");
        helper.assertTrue(AirCommand.setAttachment(player, 42f).ok() && s.getAttachment() == 42f, "attachment set");
        helper.assertTrue(AirCommand.setTattooed(player, false).ok() && !s.isTattooed(), "tattoo off again");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aTattooedAirbenderLooksTattooedToEveryoneTracking(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        AirCommand.setTattooed(player, true);
        AirCommand.setHeadStyle(player, "forehead");

        SSyncAirPacket seen = SSyncAirPacket.appearance(player.getId(), AirTestSupport.airData(player).state());

        helper.assertTrue(seen.tattooed(), "trackers are told about the tattoos");
        helper.assertTrue(seen.headStyle() == HeadStyle.FOREHEAD, "and the head style");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void airCommandsMergeUnderTheExistingBendingRoot(GameTestHelper helper) {
        CommandNode<CommandSourceStack> bending = helper.getLevel().getServer().getCommands()
                .getDispatcher().getRoot().getChild("bending");
        helper.assertTrue(bending != null, "/bending exists");
        CommandNode<CommandSourceStack> air = bending.getChild("air");
        helper.assertTrue(air != null, "/bending air is registered");
        helper.assertTrue(bending.getChild("awaken") != null, "BendCommand's /bending awaken survived the merge");
        helper.assertTrue(bending.getChild("earth") != null, "EarthCommand's /bending earth survived the merge");
        for (String sub : new String[] {"tattoo", "head", "attachment", "tiers", "vow"}) {
            helper.assertTrue(air.getChild(sub) != null, "/bending air " + sub + " present");
        }
        helper.succeed();
    }

    /** The real dispatcher path, as an operator: parsing, argument bounds and the reply code. */
    @GameTest(template = "empty", batch = BATCH)
    public static void theTypedCommandsReachTheAirState(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        AirState s = AirTestSupport.airData(player).state();
        CommandSourceStack op = player.createCommandSourceStack().withPermission(2);
        var commands = helper.getLevel().getServer().getCommands();

        helper.assertTrue(commands.performPrefixedCommand(op, "bending air tattoo true") == 1 && s.isTattooed(),
                "/bending air tattoo true");
        helper.assertTrue(commands.performPrefixedCommand(op, "bending air head shaved") == 1
                && s.getHeadStyle() == HeadStyle.SHAVED, "/bending air head shaved");
        helper.assertTrue(commands.performPrefixedCommand(op, "bending air head mohawk") == 0
                && s.getHeadStyle() == HeadStyle.SHAVED, "an unknown style fails and changes nothing");
        helper.assertTrue(commands.performPrefixedCommand(op, "bending air tiers set 5") == 1
                && s.clearedTierCount() == 5, "/bending air tiers set 5");
        helper.assertTrue(commands.performPrefixedCommand(op, "bending air tiers set 37") == 0
                && s.clearedTierCount() == 5, "out-of-range tier count is rejected by the argument bounds");
        helper.assertTrue(commands.performPrefixedCommand(op, "bending air vow true") == 1 && s.isStrictVow(),
                "/bending air vow true");
        helper.succeed();
    }
}
