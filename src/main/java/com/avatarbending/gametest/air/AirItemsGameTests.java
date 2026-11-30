package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AirFoods;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.item.air.FruitPieItem;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirItemsGameTests {

    private AirItemsGameTests() {}

    @GameTest(template = "empty")
    public static void whistleMakesAnimalsInRangeReactAndOnlyThose(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        Cow near = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 2));
        Cow far = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(14, 1, 10));

        int heard = BisonWhistleItem.blow(player, 6.0);

        helper.assertTrue(heard == 1, "exactly the near cow is inside a 6-block call (got " + heard + ")");
        helper.assertTrue(near.getPersistentData().contains(BisonWhistleItem.HEARD_KEY), "the near cow reacts");
        helper.assertFalse(far.getPersistentData().contains(BisonWhistleItem.HEARD_KEY), "the far cow does not");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void usingTheWhistleCallsAtFullRangeAndCoolsDown(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        Cow far = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(14, 1, 10));
        ItemStack whistle = new ItemStack(AirItems.BISON_WHISTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);

        whistle.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(far.getPersistentData().contains(BisonWhistleItem.HEARD_KEY),
                "a real use calls across CALL_RANGE");
        helper.assertTrue(player.getCooldowns().isOnCooldown(whistle.getItem()), "the whistle cools down");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anAirbenderRaisesThePieForALittleChi(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        BenderState bender = AirTestSupport.makeAirBender(player);
        float chiBefore = bender.chi().get();
        ItemStack pies = new ItemStack(AirItems.FRUIT_PIE_ORANGE.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, pies);
        player.setShiftKeyDown(true);

        pies.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(pies.getCount() == 1, "one unraised pie is used up");
        helper.assertTrue(player.getInventory().contains(new ItemStack(AirItems.RAISED_FRUIT_PIE_ORANGE.get())),
                "the raised pie lands in the inventory");
        helper.assertTrue(Math.abs(chiBefore - AirFoods.RAISE_CHI_COST - bender.chi().get()) < 1e-4f,
                "raising costs exactly RAISE_CHI_COST chi");
        helper.succeed();
    }

    /** Batch-2 review n2: a sneaking non-bender eats the pie instead of being refused. */
    @GameTest(template = "empty")
    public static void aNonBenderCannotRaiseThePieButSneakUseStillEatsIt(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeNonBender(player);
        player.getFoodData().setFoodLevel(10); // hungry, so the pie is edible
        ItemStack pies = new ItemStack(AirItems.FRUIT_PIE_RED.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, pies);
        player.setShiftKeyDown(true);

        boolean raised = ((FruitPieItem) pies.getItem()).raise(player, pies);
        helper.assertFalse(raised, "a non-bender can bake the pie but not raise the filling");
        helper.assertTrue(pies.getCount() == 2, "a refused raise consumes nothing");

        InteractionResult result = pies.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult();

        helper.assertTrue(result.consumesAction(), "sneak-use falls back to eating (got " + result + ")");
        helper.assertTrue(player.isUsingItem() && player.getUseItem() == pies, "the player starts eating the pie");
        helper.assertFalse(player.getInventory().contains(new ItemStack(AirItems.RAISED_FRUIT_PIE_RED.get())),
                "no raised pie appears");
        helper.succeed();
    }

    /** Batch-2 review n2: an airbender short of chi eats the pie too, and keeps the chi. */
    @GameTest(template = "empty")
    public static void anAirbenderShortOfChiEatsThePieInstead(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        BenderState bender = AirTestSupport.makeAirBender(player);
        bender.chi().spend(bender.chi().get() - AirFoods.RAISE_CHI_COST / 2f);
        float chiBefore = bender.chi().get();
        player.getFoodData().setFoodLevel(10);
        ItemStack pies = new ItemStack(AirItems.FRUIT_PIE_PURPLE.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, pies);
        player.setShiftKeyDown(true);

        InteractionResult result = pies.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult();

        helper.assertTrue(result.consumesAction() && player.isUsingItem(), "the pie is eaten (got " + result + ")");
        helper.assertTrue(pies.getCount() == 2, "nothing is raised");
        helper.assertTrue(bender.chi().get() == chiBefore, "no chi is spent");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theRaisedPieIsTheBetterRegisteredFood(GameTestHelper helper) {
        var plain = AirItems.FRUIT_PIE_YELLOW.get().getFoodProperties();
        var raised = AirItems.RAISED_FRUIT_PIE_YELLOW.get().getFoodProperties();
        helper.assertTrue(plain != null && raised != null, "both pies are food");
        helper.assertTrue(raised.getNutrition() > plain.getNutrition(), "raised pie feeds more");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMatureMoonPeachDropsFruitAndAYoungOneOnlyAPit(GameTestHelper helper) {
        Block crop = AirBlocks.MOON_PEACH_CROP.get();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState mature = crop.defaultBlockState().setValue(CropBlock.AGE, 7);
        BlockState young = crop.defaultBlockState().setValue(CropBlock.AGE, 0);

        List<ItemStack> matureDrops = Block.getDrops(mature, helper.getLevel(), pos, null);
        List<ItemStack> youngDrops = Block.getDrops(young, helper.getLevel(), pos, null);

        helper.assertTrue(matureDrops.stream().anyMatch(s -> s.is(AirItems.MOON_PEACH.get())),
                "a mature crop drops moon peaches");
        helper.assertFalse(youngDrops.isEmpty(), "a young crop still drops its pit");
        helper.assertTrue(youngDrops.stream().allMatch(s -> s.is(AirItems.MOON_PEACH_PIT.get())),
                "a young crop drops only its pit");
        helper.succeed();
    }
}
