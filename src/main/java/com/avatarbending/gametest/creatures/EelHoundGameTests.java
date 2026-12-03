package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.creatures.FlightModel;
import com.avatarbending.entity.creatures.EelHoundEntity;
import com.avatarbending.gametest.air.AirTestSupport;
import com.avatarbending.registry.CreatureEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The eel hound (creatures spec 3.6): fish taming, saddling, a fast ridden swim, rider air. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EelHoundGameTests {
    private static final String BATCH = "creatures_eel_hound";

    private EelHoundGameTests() {}

    private static void pool(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 12; z++) {
            helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
        }
    }

    private static EelHoundEntity tamedSaddled(GameTestHelper helper, ServerPlayer owner, BlockPos at) {
        EelHoundEntity hound = helper.spawnWithNoFreeWill(CreatureEntities.EEL_HOUND.get(), at);
        hound.tame(owner);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SADDLE));
        hound.mobInteract(owner, InteractionHand.MAIN_HAND);
        return hound;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fishTamesAnEelHoundAndItsOwnerSaddlesIt(GameTestHelper helper) {
        pool(helper);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 5, 2, 0f, 0f);
        EelHoundEntity hound = helper.spawnWithNoFreeWill(CreatureEntities.EEL_HOUND.get(), new BlockPos(8, 2, 6));
        int fish = 0;
        while (!hound.isTame() && fish < 60) {
            hound.feedFish(player, new ItemStack(Items.SALMON));
            fish++;
        }
        helper.assertTrue(hound.isTame() && hound.isOwnedBy(player), "tamed with fish (" + fish + ")");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SADDLE));
        hound.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(hound.isSaddled(), "the owner saddles it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void aRiddenEelHoundSwimsFastAndKeepsItsRiderBreathing(GameTestHelper helper) {
        pool(helper);
        ServerPlayer owner = AirTestSupport.placedPlayer(helper, 2, 2, 1, 0f, 0f);
        EelHoundEntity hound = tamedSaddled(helper, owner, new BlockPos(2, 2, 1));
        hound.setYRot(-90f); // facing +x along the pool
        hound.setYBodyRot(-90f);
        owner.setYRot(-90f);
        owner.startRiding(hound, true);
        owner.setAirSupply(10);
        double x0 = hound.getX();
        hound.setTestDriven(true, new FlightModel.Input(1f, 0f, false, false));
        helper.runAfterDelay(20, () -> {
            double moved = hound.getX() - x0;
            helper.assertTrue(moved > 6.0, "fast in water: " + moved + " blocks in 1 s");
            helper.assertTrue(owner.getAirSupply() == owner.getMaxAirSupply(), "the rider's air is topped up");
            helper.assertTrue(hound.getControllingPassenger() == owner, "the owner steers");
            hound.setTestDriven(false, null);
            hound.ejectPassengers();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anEelHoundBreathesUnderwaterAndKeepsItsRider(GameTestHelper helper) {
        pool(helper);
        ServerPlayer owner = AirTestSupport.placedPlayer(helper, 8, 1, 6, 0f, 0f);
        EelHoundEntity hound = tamedSaddled(helper, owner, new BlockPos(8, 1, 6));
        helper.assertTrue(hound.canBreatheUnderwater(), "no drowning");
        helper.assertTrue(hound.canBeRiddenUnderFluidType(net.minecraftforge.common.ForgeMod.WATER_TYPE.get(), owner),
                "a rider is not thrown off underwater");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aRiddenEelHoundWithoutDescendRisesToTheSurface(GameTestHelper helper) {
        pool(helper);
        ServerPlayer owner = AirTestSupport.placedPlayer(helper, 8, 3, 6, 0f, 0f);
        EelHoundEntity hound = tamedSaddled(helper, owner, new BlockPos(8, 3, 6)); // two blocks under the surface (y 5)
        owner.startRiding(hound, true);
        hound.setTestDriven(true, FlightModel.Input.NONE);
        helper.runAfterDelay(80, () -> {
            double water = hound.getFluidHeight(net.minecraft.tags.FluidTags.WATER);
            hound.setTestDriven(false, null);
            hound.ejectPassengers();
            helper.assertTrue(water < 1.0 && water > 0.0, "floating at the surface, water over the feet: " + water);
            helper.succeed();
        });
    }
}
