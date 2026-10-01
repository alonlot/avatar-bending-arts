package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.WaterPassiveHandler;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Plan A Task 12: WaterPassiveHandler's real entry points against real players. Conductivity is
 * driven through ForgeHooks.onLivingHurt — the exact call vanilla's LivingEntity.actuallyHurt makes
 * — rather than player.hurt(), because a freshly constructed ServerPlayer has 60 ticks of spawn
 * invulnerability that would swallow the hit before LivingHurtEvent fires.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterPassiveGameTests {

    private static final String[] NOVICES = {
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws"};

    private WaterPassiveGameTests() {}

    private static Set<String> learned(int count) {
        Set<String> ids = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) ids.add("avatarbending:" + NOVICES[i]);
        return ids;
    }

    @GameTest(template = "empty")
    public static void healersTouchHealsAWaterBenderStandingInWater(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer wet = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer dry = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);
        ServerPlayer wetNonBender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        WaterTestPlayers.makeBender(wet, Element.WATER, MasteryTier.NOVICE);
        WaterTestPlayers.makeBender(dry, Element.WATER, MasteryTier.NOVICE);
        wet.setHealth(10f);
        dry.setHealth(10f);
        wetNonBender.setHealth(10f);

        float healed = WaterPassiveHandler.applyHealersTouch(wet);
        float healedDry = WaterPassiveHandler.applyHealersTouch(dry);
        float healedNonBender = WaterPassiveHandler.applyHealersTouch(wetNonBender);

        helper.assertTrue(healed > 0f && wet.getHealth() > 10f,
                "a damaged water bender standing in water must regenerate, healed=" + healed);
        helper.assertTrue(healedDry == 0f && dry.getHealth() == 10f,
                "a water bender on dry stone must not regenerate from healer's touch");
        helper.assertTrue(healedNonBender == 0f && wetNonBender.getHealth() == 10f,
                "a non-bender standing in water must not get healer's touch");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void healersTouchBoostsFoodForAWaterBender(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        ServerPlayer nonBender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 12, 1, 6);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        bender.setHealth(10f);
        nonBender.setHealth(10f);

        float bread = WaterPassiveHandler.applyConsumeBonus(bender, new ItemStack(Items.BREAD));
        float stone = WaterPassiveHandler.applyConsumeBonus(bender, new ItemStack(Items.STONE));
        float alone = WaterPassiveHandler.applyConsumeBonus(nonBender, new ItemStack(Items.BREAD));

        helper.assertTrue(bread == 1f && bender.getHealth() == 11f,
                "a water bender eating bread must get the +1 healer's-touch bonus, got " + bread);
        helper.assertTrue(stone == 0f, "a non-food item must give no bonus");
        helper.assertTrue(alone == 0f && nonBender.getHealth() == 10f,
                "a non-bender with no water bender nearby must get no bonus");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adeptPromotionWithAllFiveNovices(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = WaterTestPlayers.networked(helper);
        BenderState state = WaterTestPlayers.makeBender(player, Element.WATER, MasteryTier.NOVICE);
        state.restoreLearned(learned(5));

        boolean promoted = WaterPassiveHandler.checkAdeptPromotion(player);

        helper.assertTrue(promoted, "all five Novice water abilities must promote (D9)");
        helper.assertTrue(state.getTier() == MasteryTier.ADEPT,
                "the tier must now be ADEPT, got " + state.getTier());
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(player),
                "promotion happens once; an ADEPT is not promoted again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adeptPromotionRefusals(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);

        ServerPlayer fourOfFive = WaterTestPlayers.networked(helper);
        BenderState four = WaterTestPlayers.makeBender(fourOfFive, Element.WATER, MasteryTier.NOVICE);
        four.restoreLearned(learned(4));

        ServerPlayer fireBender = WaterTestPlayers.networked(helper);
        BenderState fire = WaterTestPlayers.makeBender(fireBender, Element.FIRE, MasteryTier.NOVICE);
        fire.restoreLearned(learned(5));

        ServerPlayer master = WaterTestPlayers.networked(helper);
        BenderState masterState = WaterTestPlayers.makeBender(master, Element.WATER, MasteryTier.MASTER);
        masterState.restoreLearned(learned(5));

        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(fourOfFive), "4 of 5 must not promote");
        helper.assertTrue(four.getTier() == MasteryTier.NOVICE, "4 of 5 stays NOVICE");
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(fireBender), "fire benders are not promoted");
        helper.assertTrue(fire.getTier() == MasteryTier.NOVICE, "the fire bender stays NOVICE");
        helper.assertFalse(WaterPassiveHandler.checkAdeptPromotion(master), "a MASTER is never touched");
        helper.assertTrue(masterState.getTier() == MasteryTier.MASTER, "a MASTER is never demoted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lightningIsAmplifiedOnlyWhileHoldingLiquid(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        var sources = helper.getLevel().damageSources();
        try {
            HeldWaterTracker.set(bender.getUUID(), WaterPhase.LIQUID);
            float liquid = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);
            float generic = ForgeHooks.onLivingHurt(bender, sources.generic(), 4f);
            HeldWaterTracker.set(bender.getUUID(), WaterPhase.ICE);
            float ice = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);
            HeldWaterTracker.clear(bender.getUUID());
            float empty = ForgeHooks.onLivingHurt(bender, sources.lightningBolt(), 4f);

            helper.assertTrue(Math.abs(liquid - 7f) < 1e-4f,
                    "lightning while holding LIQUID must deal 4 x 1.75 = 7, got " + liquid);
            helper.assertTrue(Math.abs(generic - 4f) < 1e-4f,
                    "non-lightning damage must not be amplified, got " + generic);
            helper.assertTrue(Math.abs(ice - 4f) < 1e-4f,
                    "freezing the construct first removes the penalty, got " + ice);
            helper.assertTrue(Math.abs(empty - 4f) < 1e-4f,
                    "holding nothing means no amplification, got " + empty);
            helper.succeed();
        } finally {
            HeldWaterTracker.clear(bender.getUUID());
        }
    }
}
