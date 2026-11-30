package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.BadgermoleTrialRewards;
import com.avatarbending.world.earth.EarthBenders;
import com.avatarbending.world.earth.EarthPersistentFlags;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BadgermoleTrialRewardsGameTests {
    private BadgermoleTrialRewardsGameTests() {}

    private static ServerPlayer student(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthEquipmentTestSupport.networked(helper, 8.5, 1, 1.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(p, Element.EARTH, MasteryTier.MASTER);
        return p;
    }

    private static int purses(ServerPlayer p) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) {
            if (s.is(EarthItems.COIN_PURSE.get())) n += s.getCount();
        }
        return n;
    }

    @GameTest(template = "empty", batch = "earth_trial_rewards")
    public static void grantTeachesEarthArmorAndGivesOnePurse(GameTestHelper helper) {
        ServerPlayer p = student(helper);
        helper.assertTrue(BadgermoleTrialRewards.grant(p), "the first grant reports it granted something");
        helper.assertTrue(EarthBenders.knows(p, BadgermoleTrialRewards.EARTH_ARMOR_ID), "earth_armor is taught");
        helper.assertTrue(purses(p) == 1, "exactly one coin purse is given, got " + purses(p));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_trial_rewards")
    public static void aSecondGrantGivesNothing(GameTestHelper helper) {
        ServerPlayer p = student(helper);
        BadgermoleTrialRewards.grant(p);
        helper.assertFalse(BadgermoleTrialRewards.grant(p), "the second grant reports nothing granted");
        helper.assertTrue(purses(p) == 1, "no second purse, got " + purses(p));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_trial_rewards")
    public static void grantLeavesSeismicSenseAndBlindBanditAlone(GameTestHelper helper) {
        ServerPlayer p = student(helper);
        boolean before = EarthPersistentFlags.blindBandit(p);
        BadgermoleTrialRewards.grant(p);
        helper.assertFalse(EarthBenders.knows(p, "avatarbending:seismic_sense"), "seismic_sense is not taught");
        helper.assertTrue(EarthPersistentFlags.blindBandit(p) == before, "the Blind Bandit flag is unchanged");
        helper.succeed();
    }
}
