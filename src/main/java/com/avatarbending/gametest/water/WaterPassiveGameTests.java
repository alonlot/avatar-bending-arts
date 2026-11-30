package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.LunarCalendar;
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
import java.util.List;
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
                "a water bender eating bread must get the +1 healer's-touch bonus, got " + bread + diag(bender));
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

    // ------------------------------------------------------------------ out-of-combat rule

    /** A damaged water bender standing in water, so healer's touch is active unless combat blocks it. */
    private static ServerPlayer woundedBenderInWater(GameTestHelper helper) {
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        bender.setHealth(10f);
        return bender;
    }

    @GameTest(template = "empty")
    public static void healersTouchIsOffAfterBeingHurtByAMob(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer bender = woundedBenderInWater(helper);
        bender.setLastHurtByMob(WaterTestPlayers.detached(helper));

        float healed = WaterPassiveHandler.applyHealersTouch(bender);

        helper.assertTrue(healed == 0f && bender.getHealth() == 10f,
                "a bender hurt by a mob this very tick is in combat: no healer's touch, healed=" + healed);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void healersTouchIsOffAfterHittingAMob(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer bender = woundedBenderInWater(helper);
        bender.setLastHurtMob(WaterTestPlayers.detached(helper));

        float healed = WaterPassiveHandler.applyHealersTouch(bender);

        helper.assertTrue(healed == 0f && bender.getHealth() == 10f,
                "a bender who just hit a mob is in combat: no healer's touch, healed=" + healed);
        helper.succeed();
    }

    /**
     * Vanilla clears lastHurtByMob 100 ticks after the hit but clears lastHurtMob only when the
     * target dies, so a single old hit on a cow leaves lastHurtMob non-null forever. Combat must be
     * judged by the timestamps: still in combat at exactly 100 ticks, out of it from 101.
     */
    @GameTest(template = "empty")
    public static void healersTouchResumesOnceTheCombatTimestampsAreOld(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.WATER);
        ServerPlayer hurtBy = woundedBenderInWater(helper);
        ServerPlayer hitter = woundedBenderInWater(helper);
        ServerPlayer both = woundedBenderInWater(helper);
        hurtBy.setLastHurtByMob(WaterTestPlayers.detached(helper));
        hitter.setLastHurtMob(WaterTestPlayers.detached(helper));
        both.setLastHurtByMob(WaterTestPlayers.detached(helper));
        both.setLastHurtMob(WaterTestPlayers.detached(helper));
        for (ServerPlayer p : List.of(hurtBy, hitter, both)) p.tickCount += 100;

        helper.assertTrue(WaterPassiveHandler.applyHealersTouch(hurtBy) == 0f
                        && WaterPassiveHandler.applyHealersTouch(hitter) == 0f
                        && WaterPassiveHandler.applyHealersTouch(both) == 0f,
                "exactly 100 ticks after the hit the bender is still in combat");

        for (ServerPlayer p : List.of(hurtBy, hitter, both)) p.tickCount += 1;
        helper.assertTrue(hitter.getLastHurtMob() != null,
                "setup: lastHurtMob is still non-null (vanilla keeps it until the target dies)");

        helper.assertTrue(WaterPassiveHandler.applyHealersTouch(hurtBy) > 0f,
                "101 ticks after being hurt, healer's touch must resume");
        helper.assertTrue(WaterPassiveHandler.applyHealersTouch(hitter) > 0f,
                "101 ticks after hitting a mob that is still alive, healer's touch must resume");
        helper.assertTrue(WaterPassiveHandler.applyHealersTouch(both) > 0f,
                "101 ticks after both, healer's touch must resume");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ally bonus (explicit candidates)

    /** Places {@code player} {@code dx} blocks east of {@code anchor}, on the same row. */
    private static ServerPlayer eastOf(ServerPlayer anchor, ServerPlayer player, double dx) {
        player.moveTo(anchor.getX() + dx, anchor.getY(), anchor.getZ(), 0f, 0f);
        return player;
    }

    @GameTest(template = "empty")
    public static void allyBonusReachesOnlyWithinSixBlocks(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 2, 1, 3);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        ServerPlayer near = eastOf(bender, WaterTestPlayers.detached(helper), 5.9);
        ServerPlayer far = eastOf(bender, WaterTestPlayers.detached(helper), 6.1);
        near.setHealth(10f);
        far.setHealth(10f);
        List<ServerPlayer> everyone = List.of(bender, near, far);

        float nearBonus = WaterPassiveHandler.applyConsumeBonus(near, new ItemStack(Items.BREAD), everyone);
        float farBonus = WaterPassiveHandler.applyConsumeBonus(far, new ItemStack(Items.BREAD), everyone);

        helper.assertTrue(nearBonus == 1f && near.getHealth() == 11f,
                "a non-bender 5.9 blocks from a water bender gets the +1 bonus, got " + nearBonus);
        helper.assertTrue(farBonus == 0f && far.getHealth() == 10f,
                "a non-bender 6.1 blocks from a water bender gets nothing, got " + farBonus);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void allyBonusNeedsAWaterBenderNotJustAPlayer(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer fireBender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 2, 1, 3);
        WaterTestPlayers.makeBender(fireBender, Element.FIRE, MasteryTier.NOVICE);
        ServerPlayer eater = eastOf(fireBender, WaterTestPlayers.detached(helper), 2.0);
        eater.setHealth(10f);

        float bonus = WaterPassiveHandler.applyConsumeBonus(eater, new ItemStack(Items.BREAD),
                List.of(fireBender, eater));

        helper.assertTrue(bonus == 0f && eater.getHealth() == 10f,
                "a fire bender next to the eater is not a water bender: no bonus, got " + bonus);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterBenderConsumingForThemselvesStillGetsTheBonus(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 3, 1, 3);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        bender.setHealth(10f);

        float alone = WaterPassiveHandler.applyConsumeBonus(bender, new ItemStack(Items.BREAD), List.of());
        float inList = WaterPassiveHandler.applyConsumeBonus(bender, new ItemStack(Items.BREAD), List.of(bender));

        helper.assertTrue(alone == 1f && inList == 1f && bender.getHealth() == 12f,
                "a water bender eating gets +1 per meal with or without candidates, got "
                        + alone + " and " + inList);
        helper.succeed();
    }

    /** Failure context: the world state the water passives read. */
    private static String diag(ServerPlayer p) {
        var level = p.serverLevel();
        return " [dayTime=" + level.getDayTime() + " gameTime=" + level.getGameTime()
                + " negated=" + com.avatarbending.core.water.WaterChiSampler.negatedNow(p)
                + " waterBender=" + com.avatarbending.core.water.LunarEvents.isWaterBender(p)
                + " health=" + p.getHealth() + "/" + p.getMaxHealth() + " inCombat=" + WaterPassiveHandler.inCombat(p) + "]";
    }

    // ------------------------------------------------------------------ eclipse / stripped gating

    /**
     * The first eclipse day under the configured period is 8 * (period - 1); t=18000 is mid-window
     * (same derivation as WaterSourceGameTests.samplerEclipseWindowNegatesAndZeroesMultiplier).
     */
    private static long eclipseMidnight() {
        return 8L * (WaterConfig.eclipsePeriod() - 1L) * LunarCalendar.DAY_LENGTH + LunarCalendar.MIDNIGHT;
    }

    @GameTest(template = "empty")
    public static void eclipsedWaterBenderGivesNoConsumeBonus(GameTestHelper helper) {
        WaterTestPlayers.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 2, 1, 3);
        WaterTestPlayers.makeBender(bender, Element.WATER, MasteryTier.NOVICE);
        ServerPlayer ally = eastOf(bender, WaterTestPlayers.detached(helper), 3.0);
        ServerPlayer lone = WaterTestPlayers.at(WaterTestPlayers.detached(helper), helper, 2, 1, 3);
        WaterTestPlayers.makeBender(lone, Element.WATER, MasteryTier.NOVICE);
        bender.setHealth(10f);
        ally.setHealth(10f);
        lone.setHealth(10f);

        float[] selfEclipsed = new float[1];
        float[] allyEclipsed = new float[1];
        WaterTestPlayers.pinned(helper, eclipseMidnight(), false, () -> {
            selfEclipsed[0] = WaterPassiveHandler.applyConsumeBonus(lone, new ItemStack(Items.BREAD),
                    List.of(lone));
            allyEclipsed[0] = WaterPassiveHandler.applyConsumeBonus(ally, new ItemStack(Items.BREAD),
                    List.of(bender, ally));
        });
        // Control, outside the eclipse window: the very same setup must give both bonuses.
        float[] selfNoon = new float[1];
        float[] allyNoon = new float[1];
        WaterTestPlayers.pinned(helper, 6000L, false, () -> {
            selfNoon[0] = WaterPassiveHandler.applyConsumeBonus(lone, new ItemStack(Items.BREAD),
                    List.of(lone));
            allyNoon[0] = WaterPassiveHandler.applyConsumeBonus(ally, new ItemStack(Items.BREAD),
                    List.of(bender, ally));
        });

        helper.assertTrue(selfNoon[0] == 1f && allyNoon[0] == 1f,
                "control: outside the eclipse both bonuses apply, got " + selfNoon[0] + " / " + allyNoon[0]);
        helper.assertTrue(selfEclipsed[0] == 0f,
                "an eclipsed water bender eating gets no bonus (as applyHealersTouch), got " + selfEclipsed[0]);
        helper.assertTrue(allyEclipsed[0] == 0f,
                "an eclipsed bender does not count as a nearby water bender, got " + allyEclipsed[0]);
        helper.succeed();
    }
}
