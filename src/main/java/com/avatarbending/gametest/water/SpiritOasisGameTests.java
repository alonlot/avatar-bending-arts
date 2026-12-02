package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.entity.water.SpiritKoi;
import com.avatarbending.entity.water.WaterWorldEntityEvents;
import com.avatarbending.registry.WaterWorldBlocks;
import com.avatarbending.registry.WaterWorldEntities;
import com.avatarbending.worldgen.water.HealingHutTrial;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Plan C Task 5: the Spirit Oasis -- offering, lunar blessing, rite arming, the rite's completion
 * seam for Plan D, and the koi-harm eclipse -- through the real threshold block and koi entity.
 *
 * <p>These tests set the level's day time, which every test in a batch shares, so each one that
 * does runs in its own {@code water_world_moon_*} batch, and {@link WaterWorldBatchHygiene} puts
 * an ordinary day back after each (AM-2). Times: day 8 is a full moon (phase 0); day 2 is not.
 * Time of day 14000 is night and outside D8's eclipse window (16000-20000), whatever the eclipse
 * schedule. The rite follows AM-14: an armed offering teaches Phase Change at once, and Plan D's
 * counter only completes the rite.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpiritOasisGameTests {

    /** No clock change: the koi path and the seam installation. */
    public static final String BATCH = "water_world_moon";
    public static final String BATCH_OFFERING_FULL = "water_world_moon_offering_full";
    public static final String BATCH_TEACHES = "water_world_moon_teaches";
    public static final String BATCH_OTHER_NIGHT = "water_world_moon_other_night";
    public static final String BATCH_NOON = "water_world_moon_noon";
    public static final String BATCH_COUNTER = "water_world_moon_counter";
    public static final String BATCH_BLOODBENDER = "water_world_moon_bloodbender";
    public static final String BATCH_KOI = "water_world_moon_koi";

    static final int FULL_MOON_NIGHT = 8 * 24000 + 14000;
    static final int OTHER_NIGHT = 2 * 24000 + 14000;
    static final int FULL_MOON_NOON = 8 * 24000 + 6000;
    private static final BlockPos THRESHOLD = new BlockPos(5, 1, 5);

    private SpiritOasisGameTests() {}

    private static ServerPlayer healerHolding(GameTestHelper helper, ItemStack offering) {
        ServerPlayer player = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER, HealingHutTrial.HEALING_ID);
        player.setItemInHand(InteractionHand.MAIN_HAND, offering);
        return player;
    }

    private static void placeThreshold(GameTestHelper helper) {
        WaterWorldTestSupport.sealedArena(helper);
        WaterWorldTestSupport.floor(helper, 12, 12, Blocks.GRASS_BLOCK);
        helper.setBlock(THRESHOLD, WaterWorldBlocks.MOON_GATE_THRESHOLD.get());
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_OFFERING_FULL)
    public static void fullMoonOfferingBlessesAndArmsTheRite(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NIGHT);
        placeThreshold(helper);
        ItemStack offering = new ItemStack(Items.COOKED_COD);
        ServerPlayer player = healerHolding(helper, offering);
        helper.useBlock(THRESHOLD, player);
        long now = helper.getLevel().getGameTime();
        WaterProfile profile = WaterProfiles.get(player);
        helper.assertTrue(offering.isEmpty(), "the offering is placed beneath the gate (consumed)");
        helper.assertTrue(profile.hasOasisBlessing(now), "a full-moon offering grants the lunar blessing");
        helper.assertTrue(WaterChiSampler.inputsFor(player).oasisBlessing(),
                "Plan A's chi sampler must see the blessing (contract seam)");
        helper.assertTrue(SpiritOasisRite.isRiteArmed(helper.getLevel(), player),
                "a healer's offering on a full moon arms the rite");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_OTHER_NIGHT)
    public static void offeringOnAnotherNightIsRefused(GameTestHelper helper) {
        helper.setDayTime(OTHER_NIGHT);
        placeThreshold(helper);
        ItemStack offering = new ItemStack(Items.COOKED_COD);
        ServerPlayer player = healerHolding(helper, offering);
        helper.useBlock(THRESHOLD, player);
        helper.assertTrue(offering.getCount() == 1, "no offering is taken without a full moon");
        helper.assertFalse(WaterProfiles.get(player).hasOasisBlessing(helper.getLevel().getGameTime()),
                "no blessing without a full moon");
        helper.assertFalse(SpiritOasisRite.isRiteArmed(helper.getLevel(), player), "no rite without a full moon");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_NOON)
    public static void offeringByDayIsRefused(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NOON);
        placeThreshold(helper);
        ItemStack offering = new ItemStack(Items.COOKED_COD);
        ServerPlayer player = healerHolding(helper, offering);
        helper.useBlock(THRESHOLD, player);
        helper.assertTrue(offering.getCount() == 1, "the full moon must be up: no offering by day");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_TEACHES)
    public static void armedOfferingTeachesPhaseChange(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NIGHT);
        placeThreshold(helper);
        ServerPlayer player = healerHolding(helper, new ItemStack(Items.COOKED_COD));
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SpiritOasisRite.PHASE_CHANGE_ID),
                "precondition: the healer does not know Phase Change yet");
        helper.useBlock(THRESHOLD, player);
        helper.assertTrue(WaterWorldTestSupport.state(player).hasLearned(SpiritOasisRite.PHASE_CHANGE_ID),
                "an armed offering teaches Phase Change at once (AM-14: a client can only cast a learned family)");
        helper.assertTrue(SpiritOasisRite.isRiteArmed(helper.getLevel(), player),
                "and the rite stays armed until dawn for the master's counter");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_COUNTER)
    public static void completeCounterCompletesOnlyWhenArmed(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NIGHT);
        placeThreshold(helper);
        ServerPlayer player = healerHolding(helper, new ItemStack(Items.COOKED_COD));
        // Through the object installed into Plan D's seam, as phase_change_counter calls it.
        WaterWorldEntityEvents.RITE.completeCounter(helper.getLevel(), player);
        helper.assertFalse(WaterProfiles.get(player).hasOasisBlessing(helper.getLevel().getGameTime()),
                "the counter completes nothing unless the rite was armed by an offering");
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SpiritOasisRite.PHASE_CHANGE_ID),
                "an unarmed counter teaches nothing");

        helper.useBlock(THRESHOLD, player);
        helper.assertTrue(WaterWorldEntityEvents.RITE.isRiteArmed(helper.getLevel(), player),
                "the installed seam sees the armed rite");
        expireBlessing(player);
        WaterWorldEntityEvents.RITE.completeCounter(helper.getLevel(), player);
        helper.assertTrue(WaterProfiles.get(player).hasOasisBlessing(helper.getLevel().getGameTime()),
                "completing the rite refreshes the lunar blessing");
        helper.assertTrue(WaterWorldTestSupport.state(player).hasLearned(SpiritOasisRite.PHASE_CHANGE_ID),
                "Phase Change stays learned");
        helper.assertFalse(SpiritOasisRite.isRiteArmed(helper.getLevel(), player), "the rite is spent");

        expireBlessing(player);
        WaterWorldEntityEvents.RITE.completeCounter(helper.getLevel(), player);
        helper.assertFalse(WaterProfiles.get(player).hasOasisBlessing(helper.getLevel().getGameTime()),
                "a second counter after the rite is complete does nothing");
        helper.succeed();
    }

    private static void expireBlessing(ServerPlayer player) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setOasisBlessingUntil(0L);
        WaterProfiles.save(player, profile);
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_BLOODBENDER)
    public static void aBloodbendersOfferingNeverArmsTheRite(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NIGHT);
        placeThreshold(helper);
        ServerPlayer player = healerHolding(helper, new ItemStack(Items.COOKED_COD));
        WaterWorldTestSupport.markBloodbender(player);
        helper.useBlock(THRESHOLD, player);
        helper.assertFalse(SpiritOasisRite.isRiteArmed(helper.getLevel(), player),
                "the master never completes a bloodbender's training (spec 2.3, ruling P-6)");
        helper.assertTrue(WaterProfiles.get(player).hasOasisBlessing(helper.getLevel().getGameTime()),
                "the spirits' blessing itself is for anyone who makes the offering");
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SpiritOasisRite.PHASE_CHANGE_ID),
                "nor does a bloodbender learn Phase Change from the offering");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_KOI)
    public static void harmingAKoiStripsWaterbendingUntilTheNextFullMoon(GameTestHelper helper) {
        helper.setDayTime(OTHER_NIGHT);
        WaterWorldTestSupport.sealedArena(helper);
        WaterWorldTestSupport.floor(helper, 12, 12, Blocks.STONE);
        SpiritKoi koi = helper.spawn(WaterWorldEntities.SPIRIT_KOI.get(), new BlockPos(5, 1, 5));
        ServerPlayer player = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        boolean hurt = koi.hurt(helper.getLevel().damageSources().playerAttack(player), 4.0f);
        WaterProfile profile = WaterProfiles.get(player);
        long expected = LunarEclipseSchedule.nextFullMoonDay(OTHER_NIGHT);
        helper.assertFalse(hurt, "the spirit itself cannot be hurt by mortal hands");
        helper.assertTrue(koi.isAlive(), "the koi lives");
        helper.assertTrue(profile.getEclipseStrippedUntilDay() == expected,
                "stripped until the next full moon (day " + expected + "), got " + profile.getEclipseStrippedUntilDay());
        helper.assertTrue(WaterChiSampler.inputsFor(player).eclipseStripped(),
                "Plan A's chi sampler must see the local eclipse (contract seam)");
        helper.setDayTime((int) (expected * 24000L + 14000L));
        helper.assertFalse(WaterChiSampler.inputsFor(player).eclipseStripped(),
                "waterbending returns with the next full moon");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = 120, batch = BATCH)
    public static void theKoiCircleThePond(GameTestHelper helper) {
        WaterWorldTestSupport.sealedArena(helper);
        WaterWorldTestSupport.floor(helper, 16, 16, Blocks.STONE);
        SpiritKoi koi = helper.spawn(WaterWorldEntities.SPIRIT_KOI.get(), new BlockPos(8, 1, 8));
        koi.setCircle(3.0f, 0f);
        helper.runAfterDelay(40, () -> {
            Vec3 center = koi.center();
            helper.assertTrue(center != null, "the koi remembers its spawn point as the centre");
            double r = Math.hypot(koi.getX() - center.x, koi.getZ() - center.z);
            helper.assertTrue(Math.abs(r - 3.0) < 0.3, "the koi circles at its radius, got " + r);
            Vec3 before = koi.position();
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(koi.position().distanceTo(before) > 0.5, "the koi keeps moving round the pond");
                helper.succeed();
            });
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = 120, batch = BATCH)
    public static void tuiAndLaKeepToOppositeSidesOfOneCircle(GameTestHelper helper) {
        WaterWorldTestSupport.sealedArena(helper);
        WaterWorldTestSupport.floor(helper, 16, 16, Blocks.STONE);
        SpiritKoi tui = helper.spawn(WaterWorldEntities.SPIRIT_KOI.get(), new BlockPos(8, 1, 8));
        SpiritKoi la = helper.spawn(WaterWorldEntities.SPIRIT_KOI.get(), new BlockPos(8, 1, 8));
        tui.setVariant(SpiritKoi.TUI);
        la.setVariant(SpiritKoi.LA);
        tui.setCircle(2.0f, 0f);
        la.setCircle(2.0f, (float) Math.PI);
        helper.runAfterDelay(30, () -> {
            checkOpposite(helper, tui, la);
            helper.runAfterDelay(25, () -> {
                checkOpposite(helper, tui, la);
                helper.succeed();
            });
        });
    }

    private static void checkOpposite(GameTestHelper helper, SpiritKoi tui, SpiritKoi la) {
        double dist = Math.hypot(tui.getX() - la.getX(), tui.getZ() - la.getZ());
        helper.assertTrue(Math.abs(dist - 4.0) < 0.3, "the pair stays on opposite sides of the circle, apart by " + dist);
        double midX = (tui.getX() + la.getX()) / 2, midZ = (tui.getZ() + la.getZ()) / 2;
        helper.assertTrue(Math.hypot(midX - tui.center().x, midZ - tui.center().z) < 0.3,
                "the circle's centre lies between them");
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void theRiteIsInstalledInPlanDsSeam(GameTestHelper helper) {
        helper.assertTrue(WaterWorldEntityEvents.riteInstalledAtSetup(),
                "common setup must install the Spirit Oasis rite into WaterPlanHooks.setRite (AM-15)");
        helper.succeed();
    }
}
