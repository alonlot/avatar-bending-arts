package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.SwampElderSeatBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.SwampElderRules;
import com.avatarbending.registry.WaterWorldBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan C Task 14: the banyan elder sells Plantbending for sixteen emeralds after Phase Change. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SwampElderGameTests {

    /** AM-2: Plan C's own batch; nothing here moves the clock or the weather. */
    public static final String BATCH = "water_world_elder";

    private static final BlockPos SEAT = new BlockPos(5, 1, 5);

    private SwampElderGameTests() {}

    private static ServerPlayer customer(GameTestHelper helper, int emeralds, String... learned) {
        WaterWorldTestSupport.sealedArena(helper);
        helper.setBlock(SEAT, WaterWorldBlocks.SWAMP_ELDER_SEAT.get());
        ServerPlayer player = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER, learned);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, emeralds));
        return player;
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void swampElderSellsPlantbendingAfterPhaseChange(GameTestHelper helper) {
        ServerPlayer player = customer(helper, 20, SwampElderSeatBlock.PHASE_CHANGE_ID);
        helper.useBlock(SEAT, player);
        helper.assertTrue(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "the elder teaches plantbending (D4, D11)");
        helper.assertTrue(player.getMainHandItem().getCount() == 20 - SwampElderRules.PRICE_EMERALDS,
                "exactly sixteen emeralds are taken, " + player.getMainHandItem().getCount() + " left");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void swampElderRefusesBeforeTheRite(GameTestHelper helper) {
        ServerPlayer player = customer(helper, 64);
        helper.useBlock(SEAT, player);
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "plantbending becomes purchasable only after Phase Change (P-6)");
        helper.assertTrue(player.getMainHandItem().getCount() == 64, "no emeralds are taken");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void swampElderWantsTheFullPrice(GameTestHelper helper) {
        ServerPlayer player = customer(helper, SwampElderRules.PRICE_EMERALDS - 1, SwampElderSeatBlock.PHASE_CHANGE_ID);
        helper.useBlock(SEAT, player);
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "fifteen emeralds are not enough");
        helper.assertTrue(player.getMainHandItem().getCount() == SwampElderRules.PRICE_EMERALDS - 1, "nothing taken");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void swampElderRefusesABloodbender(GameTestHelper helper) {
        ServerPlayer player = customer(helper, 20, SwampElderSeatBlock.PHASE_CHANGE_ID);
        WaterWorldTestSupport.markBloodbender(player);
        helper.useBlock(SEAT, player);
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "ruling C-8: the swamp tribe refuses a bloodbender");
        helper.assertTrue(player.getMainHandItem().getCount() == 20, "a bloodbender's emeralds are not taken");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void swampElderRefusesANonWaterbender(GameTestHelper helper) {
        WaterWorldTestSupport.sealedArena(helper);
        helper.setBlock(SEAT, WaterWorldBlocks.SWAMP_ELDER_SEAT.get());
        ServerPlayer player = WaterWorldTestSupport.player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 20));
        helper.useBlock(SEAT, player);
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "only a waterbender learns plantbending");
        helper.assertTrue(player.getMainHandItem().getCount() == 20, "nothing taken");
        helper.succeed();
    }
}
