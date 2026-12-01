package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.creatures.BadgermoleLessonEvent;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.BadgermoleTrialRewards;
import com.avatarbending.world.earth.EarthArmorLessonListener;
import com.avatarbending.world.earth.EarthBenders;
import com.avatarbending.world.earth.EarthPersistentFlags;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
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

    private static int droppedPurses(GameTestHelper helper, ServerPlayer p) {
        int n = 0;
        for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4))) {
            if (e.getItem().is(EarthItems.COIN_PURSE.get())) n += e.getItem().getCount();
        }
        return n;
    }

    @GameTest(template = "empty", batch = "earth_trial_rewards")
    public static void completingTheLessonGivesExactlyOnePurse(GameTestHelper helper) {
        ServerPlayer p = student(helper);
        helper.assertTrue(purses(p) == 0, "no purse before the lesson");
        MinecraftForge.EVENT_BUS.post(new BadgermoleLessonEvent(p));
        helper.assertTrue(purses(p) == 1, "the lesson gives exactly one coin purse, got " + purses(p));
        helper.assertTrue(EarthBenders.knows(p, EarthArmorLessonListener.EARTH_ARMOR), "earth_armor is still taught by the lesson");
        helper.assertTrue(EarthPersistentFlags.flag(p, BadgermoleTrialRewards.TRIAL_PURSE), "the purse flag is set");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_trial_rewards")
    public static void aSecondLessonOrGrantGivesNothingMore(GameTestHelper helper) {
        ServerPlayer p = student(helper);
        MinecraftForge.EVENT_BUS.post(new BadgermoleLessonEvent(p));
        MinecraftForge.EVENT_BUS.post(new BadgermoleLessonEvent(p, BlockPos.ZERO));
        helper.assertFalse(BadgermoleTrialRewards.grant(p), "a direct grant after the lesson reports nothing granted");
        helper.assertTrue(purses(p) == 1, "still one purse, got " + purses(p));
        helper.assertTrue(droppedPurses(helper, p) == 0, "no purse was dropped either");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_trial_rewards")
    public static void grantGivesTheFirstPurseOnlyOnce(GameTestHelper helper) {
        ServerPlayer p = student(helper);
        helper.assertTrue(BadgermoleTrialRewards.grant(p), "the first grant reports it granted the purse");
        helper.assertFalse(BadgermoleTrialRewards.grant(p), "the second grant reports nothing");
        helper.assertTrue(purses(p) == 1, "exactly one purse, got " + purses(p));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_trial_rewards")
    public static void aFullInventoryStillYieldsThePurseOnTheGround(GameTestHelper helper) {
        ServerPlayer p = student(helper);
        for (int i = 0; i < p.getInventory().items.size(); i++) p.getInventory().items.set(i, new ItemStack(Items.STONE, 64));
        helper.assertTrue(BadgermoleTrialRewards.grant(p), "the grant still happens with a full inventory");
        helper.assertTrue(purses(p) == 0, "nothing fits in the inventory");
        helper.assertTrue(droppedPurses(helper, p) == 1, "the purse is dropped, found " + droppedPurses(helper, p));
        helper.assertFalse(BadgermoleTrialRewards.grant(p), "no second purse later");
        helper.assertTrue(droppedPurses(helper, p) == 1, "still only one dropped purse");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_trial_rewards")
    public static void grantLeavesSeismicSenseAndBlindBanditAlone(GameTestHelper helper) {
        ServerPlayer p = student(helper);
        boolean before = EarthPersistentFlags.blindBandit(p);
        BadgermoleTrialRewards.grant(p);
        helper.assertFalse(EarthBenders.knows(p, "avatarbending:seismic_sense"), "seismic_sense is not taught");
        helper.assertFalse(EarthBenders.knows(p, EarthArmorLessonListener.EARTH_ARMOR), "earth_armor is not taught by grant");
        helper.assertTrue(EarthPersistentFlags.blindBandit(p) == before, "the Blind Bandit flag is unchanged");
        helper.succeed();
    }
}
