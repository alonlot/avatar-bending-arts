package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.culture.water.IceDodgingMarks;
import com.avatarbending.culture.water.IceDodgingRuns;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * Water spec 6: a boat run from the start marker to the finish marker paints a mark chosen by
 * how it was sailed and gives the first water skin. The tests drive IceDodgingRuns.observe, the
 * method the player tick handler calls with the player's vehicle, and move the boat between the
 * markers themselves (a test player does not tick).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class IceDodgingGameTests {
    private IceDodgingGameTests() {}

    private static Boat laneWithBoat(GameTestHelper h) {
        floor(h, Blocks.STONE);
        h.setBlock(new BlockPos(1, 1, 1), WaterBlocks.ICE_DODGING_START.get());
        h.setBlock(new BlockPos(1, 1, 10), WaterBlocks.ICE_DODGING_FINISH.get());
        return h.spawn(EntityType.BOAT, new BlockPos(2, 1, 2));
    }

    private static void moveBoat(GameTestHelper h, Boat boat, int x, int y, int z) {
        BlockPos abs = h.absolutePos(new BlockPos(x, y, z));
        boat.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void aCleanFastRunPaintsTheMarkOfTheWiseAndGivesTheFirstWaterSkin(GameTestHelper h) {
        Boat boat = laneWithBoat(h);
        ServerPlayer player = named(h, "wt-dodge1", 2, 1, 2, 0f, 0f);

        h.assertTrue(IceDodgingRuns.observe(player, boat) == IceDodgingRuns.Outcome.STARTED,
                "a boat beside the start marker starts the run");
        h.runAtTickTime(10, () -> {
            moveBoat(h, boat, 2, 1, 10);
            h.assertTrue(IceDodgingRuns.observe(player, boat) == IceDodgingRuns.Outcome.FINISHED,
                    "reaching the finish marker completes the run");
            WaterProfile profile = WaterProfiles.get(player);
            h.assertTrue("wise".equals(profile.getIceDodgingMark()),
                    "a clean run well under par is the Mark of the Wise, got '" + profile.getIceDodgingMark() + "'");
            h.assertTrue(profile.isWaterSkinGranted(), "the run grants the first water skin");
            ItemStack skin = player.getInventory().items.stream()
                    .filter(s -> s.is(WaterItems.WATER_SKIN.get())).findFirst().orElse(ItemStack.EMPTY);
            h.assertTrue(WaterSkinItem.charges(skin) == WaterSkinItem.MAX_CHARGES, "a full water skin");
            h.assertTrue(player.getAttribute(Attributes.LUCK).getValue() > 0.0, "the Wise mark's rider applies");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void takingTheHitsPaintsTheMarkOfTheBraveWithItsRider(GameTestHelper h) {
        Boat boat = laneWithBoat(h);
        ServerPlayer player = named(h, "wt-dodge-brave", 2, 1, 2, 0f, 0f);
        double attack = player.getAttribute(Attributes.ATTACK_DAMAGE).getValue();

        IceDodgingRuns.observe(player, boat);
        IceDodgingRuns.recordDamage(player, 8f); // what the LivingHurtEvent tally feeds in
        moveBoat(h, boat, 2, 1, 10);
        h.assertTrue(IceDodgingRuns.observe(player, boat) == IceDodgingRuns.Outcome.FINISHED, "the run completes");
        h.assertTrue("brave".equals(WaterProfiles.get(player).getIceDodgingMark()),
                "eight points absorbed is the Mark of the Brave, got '" + WaterProfiles.get(player).getIceDodgingMark() + "'");
        h.assertTrue(player.getAttribute(Attributes.ATTACK_DAMAGE).getValue() > attack + 0.4,
                "the Brave rider adds attack damage");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void theTrustedRiderAddsKnockbackResistanceAndRespawnReappliesIt(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer player = named(h, "wt-trusted", 2, 1, 2, 0f, 0f);
        WaterProfile profile = WaterProfiles.get(player);
        profile.setIceDodgingMark("trusted");
        WaterProfiles.save(player, profile);

        h.assertTrue(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue() == 0.0, "setup: no rider yet");
        IceDodgingMarks.applyRider(player);
        h.assertTrue(Math.abs(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue() - 0.1) < 1e-6,
                "the Trusted rider is +0.1 knockback resistance");
        IceDodgingMarks.applyRider(player); // login/respawn/dimension change re-apply: never stacks
        h.assertTrue(Math.abs(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue() - 0.1) < 1e-6,
                "re-applying the rider must not stack it");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void aSecondRunKeepsTheFirstMarkAndGivesNoSecondSkin(GameTestHelper h) {
        Boat boat = laneWithBoat(h);
        ServerPlayer player = named(h, "wt-dodge2", 2, 1, 2, 0f, 0f);
        WaterProfile profile = WaterProfiles.get(player);
        profile.setIceDodgingMark("brave");
        profile.setWaterSkinGranted(true);
        WaterProfiles.save(player, profile);

        IceDodgingRuns.observe(player, boat);
        moveBoat(h, boat, 2, 1, 10);
        h.assertTrue(IceDodgingRuns.observe(player, boat) == IceDodgingRuns.Outcome.FINISHED, "the run completes");
        h.assertTrue("brave".equals(WaterProfiles.get(player).getIceDodgingMark()), "a mark is painted once");
        h.assertTrue(player.getInventory().countItem(WaterItems.WATER_SKIN.get()) == 0, "the first skin is given once");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void leavingTheBoatCancelsTheRun(GameTestHelper h) {
        Boat boat = laneWithBoat(h);
        ServerPlayer player = named(h, "wt-dodge3", 2, 1, 2, 0f, 0f);
        IceDodgingRuns.observe(player, boat);
        h.assertTrue(IceDodgingRuns.isRunning(player.getUUID()), "setup: the run started");
        h.assertTrue(IceDodgingRuns.observe(player, null) == IceDodgingRuns.Outcome.CANCELLED,
                "stepping out of the boat abandons the run");
        h.assertFalse(IceDodgingRuns.isRunning(player.getUUID()), "no run is left behind");
        h.assertTrue(WaterProfiles.get(player).getIceDodgingMark().isEmpty(), "no mark for an abandoned run");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void aBoatFarFromTheStartMarkerStartsNothing(GameTestHelper h) {
        Boat boat = laneWithBoat(h);
        moveBoat(h, boat, 8, 1, 6);
        ServerPlayer player = named(h, "wt-dodge4", 8, 1, 6, 0f, 0f);
        h.assertTrue(IceDodgingRuns.observe(player, boat) == IceDodgingRuns.Outcome.NONE,
                "a marker more than two blocks away does not start a run");
        h.assertFalse(IceDodgingRuns.isRunning(player.getUUID()), "no run");
        h.succeed();
    }
}
