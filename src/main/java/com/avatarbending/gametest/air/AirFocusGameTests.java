package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.StaffFocus;
import com.avatarbending.item.air.AirFocus;
import com.avatarbending.registry.AirItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirFocusGameTests {

    private AirFocusGameTests() {}

    @GameTest(template = "empty")
    public static void fansInEitherHandFocusAirAndAStickDoesNot(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        helper.assertTrue(AirFocus.kindFor(player) == StaffFocus.Kind.NONE, "empty hands: no focus");

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AirItems.METAL_FANS.get()));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertTrue(AirFocus.kindFor(player) == StaffFocus.Kind.METAL_FANS,
                "a non-focus main hand falls through to the fans in the off hand");
        helper.assertTrue(AirFocus.multiplier(player, StaffFocus.Stat.RANGE) > 1f, "and they extend range");
        helper.succeed();
    }
}
