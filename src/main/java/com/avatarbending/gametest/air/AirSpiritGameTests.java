package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.AttachmentModel;
import com.avatarbending.core.air.MeditationTracker;
import com.avatarbending.core.air.SpiritualAwarenessHandler;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSpiritGameTests {

    private AirSpiritGameTests() {}

    @GameTest(template = "empty")
    public static void carriedValuablesRaiseAttachmentAndPocketsOfFluffDoNot(GameTestHelper helper) {
        ServerPlayer hoarder = AirTestSupport.networkedPlayer(helper);
        ServerPlayer monk = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(hoarder);
        AirTestSupport.makeAirBender(monk);
        hoarder.getInventory().add(new ItemStack(Items.DIAMOND, 64));
        monk.getInventory().add(new ItemStack(Items.WHEAT, 64));

        for (int i = 0; i < 30; i++) {
            SpiritualAwarenessHandler.secondTick(hoarder, AirTestSupport.airData(hoarder));
            SpiritualAwarenessHandler.secondTick(monk, AirTestSupport.airData(monk));
        }

        helper.assertTrue(AirTestSupport.airData(hoarder).state().getAttachment() > 20f,
                "30 s with 64 diamonds must build attachment");
        helper.assertTrue(AirTestSupport.airData(monk).state().getAttachment() == 0f,
                "wheat is not wealth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void storageBlocksCountNineUnits(GameTestHelper helper) {
        helper.assertTrue(SpiritualAwarenessHandler.valuableUnits(new ItemStack(Items.DIAMOND_BLOCK, 2)) == 18,
                "a block of diamonds is nine diamonds");
        helper.assertTrue(SpiritualAwarenessHandler.valuableUnits(new ItemStack(Items.EMERALD, 3)) == 3, "gems count one each");
        helper.assertTrue(SpiritualAwarenessHandler.valuableUnits(new ItemStack(Items.STICK, 64)) == 0, "sticks are not wealth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nearbyChestsCountAndFarChestsDoNot(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 1, Blocks.CHEST);
        helper.setBlock(15, 1, 11, Blocks.CHEST);
        ((Container) helper.getBlockEntity(new BlockPos(3, 1, 1))).setItem(0, new ItemStack(Items.DIAMOND, 10));
        ((Container) helper.getBlockEntity(new BlockPos(15, 1, 11))).setItem(0, new ItemStack(Items.DIAMOND, 30));
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 1, 1, 1, 0f, 0f);

        int stored = SpiritualAwarenessHandler.storedUnits(player);

        helper.assertTrue(stored == 10, "only the chest within 8 blocks counts (got " + stored + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theEnderChestCountsAsStored(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 1, 1, 1, 0f, 0f);
        player.getEnderChestInventory().setItem(0, new ItemStack(Items.EMERALD, 5));
        helper.assertTrue(SpiritualAwarenessHandler.storedUnits(player) >= 5,
                "the ender chest is a container the player owns");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void killingCostsSharplyAndSustainedKillingBarsTheTemples(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));

        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(zombie, bender.damageSources().playerAttack(bender)));
        AirState s = AirTestSupport.airData(bender).state();
        helper.assertTrue(Math.abs(s.getAttachment() - AttachmentModel.MONSTER_KILL_COST) < 1e-4f,
                "a monster kill costs MONSTER_KILL_COST through the real death event");
        helper.assertTrue(s.getSecondsSinceLastKill() == 0, "the kill window restarts");

        for (int i = 0; i < 3; i++) {
            LivingEntity villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4 + i, 1, 4));
            MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(villager, bender.damageSources().playerAttack(bender)));
        }
        helper.assertTrue(s.isTempleBarred(), "three villager kills bar an airbender from the temples");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nonBenderKillsCostNothing(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeNonBender(plain);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(zombie, plain.damageSources().playerAttack(plain)));
        helper.assertTrue(AirTestSupport.airData(plain).state().getAttachment() == 0f,
                "attachment is an airbender's burden only");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meatCostsUnlessStarvingOrGiftedAndTheVowRemovesBoth(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirState s = AirTestSupport.airData(bender).state();

        // Through the real Finish event: food level 20 after eating cooked beef -> was 12 -> not starving.
        bender.getFoodData().setFoodLevel(20);
        ItemStack beef = new ItemStack(Items.COOKED_BEEF);
        MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(bender, beef, 0, ItemStack.EMPTY));
        helper.assertTrue(Math.abs(s.getAttachment() - AttachmentModel.MEAT_COST) < 1e-4f, "ordinary meat costs");

        helper.assertFalse(SpiritualAwarenessHandler.applyMeat(bender, new ItemStack(Items.COOKED_BEEF), 3),
                "no penalty when starving");
        ItemStack gift = new ItemStack(Items.COOKED_CHICKEN);
        SpiritualAwarenessHandler.markGiftedFood(gift, "fire");
        helper.assertFalse(SpiritualAwarenessHandler.applyMeat(bender, gift, 20),
                "no penalty for food shared by another nation");
        ItemStack airGift = new ItemStack(Items.COOKED_CHICKEN);
        SpiritualAwarenessHandler.markGiftedFood(airGift, "air");
        helper.assertTrue(SpiritualAwarenessHandler.applyMeat(bender, airGift, 20),
                "a fellow Air Nomad's meat is no exemption");

        s.setStrictVow(true);
        helper.assertTrue(SpiritualAwarenessHandler.applyMeat(bender, gift, 3),
                "the strict vow removes both exemptions");
        helper.assertTrue(SpiritualAwarenessHandler.applyMeat(bender, new ItemStack(Items.COOKED_COD), 20),
                "fish is meat (air_meat tag)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void givingValuablesAwayRelievesAttachment(GameTestHelper helper) {
        ServerPlayer tosser = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(tosser);
        AirState s = AirTestSupport.airData(tosser).state();
        s.setAttachment(50f);

        SpiritualAwarenessHandler.creditGift(tosser, new ItemStack(Items.DIAMOND, 10));

        helper.assertTrue(Math.abs(s.getAttachment() - (50f - 10 * AttachmentModel.GIVE_RELIEF_PER_UNIT)) < 1e-4f,
                "ten diamonds given away lower attachment by ten gifts' worth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tossingStampsTheTosserOnTheItem(GameTestHelper helper) {
        ServerPlayer tosser = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(tosser);
        BlockPos p = helper.absolutePos(new BlockPos(2, 1, 2));
        ItemEntity item = new ItemEntity(helper.getLevel(), p.getX(), p.getY(), p.getZ(), new ItemStack(Items.DIAMOND));

        MinecraftForge.EVENT_BUS.post(new ItemTossEvent(item, tosser));

        helper.assertTrue(item.getPersistentData().hasUUID(SpiritualAwarenessHandler.TOSSER_UUID_KEY)
                        && item.getPersistentData().getUUID(SpiritualAwarenessHandler.TOSSER_UUID_KEY).equals(tosser.getUUID()),
                "the toss is recorded so a later pickup can credit the giver");
        helper.assertTrue("air".equals(item.getPersistentData().getString(SpiritualAwarenessHandler.TOSSER_ELEMENT_KEY)),
                "the tosser's element is recorded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meditatingClearsAttachmentFasterThanTime(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        data.state().setAttachment(50f);
        for (int i = 0; i <= MeditationTracker.SETTLE_TICKS; i++) {
            data.meditation().tick(true, bender.getX(), bender.getZ(), false);
        }
        helper.assertTrue(data.meditation().isMeditating(), "precondition: meditating");

        SpiritualAwarenessHandler.secondTick(bender, data);

        float expected = 50f - AttachmentModel.DECAY_PER_SECOND - AttachmentModel.MEDITATION_RELIEF_PER_SECOND;
        helper.assertTrue(Math.abs(data.state().getAttachment() - expected) < 1e-4f,
                "one meditating second clears " + (50f - expected));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theNecklaceGivesASmallResistance(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        helper.assertTrue(SpiritualAwarenessHandler.resistance(bender) == 0f, "no necklace, no resistance");
        bender.getInventory().add(new ItemStack(AirItems.AIR_NOMAD_NECKLACE.get()));
        helper.assertTrue(Math.abs(SpiritualAwarenessHandler.resistance(bender)
                - SpiritualAwarenessHandler.NECKLACE_RESISTANCE) < 1e-6f, "carried necklace resists");
        helper.succeed();
    }

    /**
     * Review fix: AirState.secondsSinceLastKill only advances through AttachmentModel.tickSecond,
     * so the production one-second driver must reach it. Drives the real onPlayerTick listener
     * (Phase.END, tickCount on a second boundary) and watches the kill clock advance.
     */
    @GameTest(template = "empty")
    public static void theSecondDriverAdvancesTheKillClock(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirState s = AirTestSupport.airData(bender).state();
        s.setSecondsSinceLastKill(0);

        bender.tickCount = 40; // % 20 == 0, % 100 != 0
        SpiritualAwarenessHandler.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, bender));
        helper.assertTrue(s.getSecondsSinceLastKill() == 1,
                "one driven second advances the kill clock (got " + s.getSecondsSinceLastKill() + ")");

        bender.tickCount = 41; // not a second boundary: no advance
        SpiritualAwarenessHandler.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, bender));
        helper.assertTrue(s.getSecondsSinceLastKill() == 1, "between seconds the clock does not move");

        bender.tickCount = 60;
        SpiritualAwarenessHandler.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, bender));
        helper.assertTrue(s.getSecondsSinceLastKill() == 1, "only the END phase drives the clock");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theDriverRefreshesTheStoredUnitsCache(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 1, Blocks.CHEST);
        ((Container) helper.getBlockEntity(new BlockPos(3, 1, 1))).setItem(0, new ItemStack(Items.DIAMOND, 10));
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 1, 1, 1, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        helper.assertTrue(data.cachedStoredUnits() == 0, "precondition: nothing cached");

        bender.tickCount = SpiritualAwarenessHandler.STORED_SCAN_INTERVAL_TICKS;
        SpiritualAwarenessHandler.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, bender));

        helper.assertTrue(data.cachedStoredUnits() >= 10,
                "the throttled scan fills the cache (got " + data.cachedStoredUnits() + ")");
        helper.succeed();
    }

    // ------------------------------------------------------------------ batch-3 review fixes

    /**
     * Review fix M4: an unopened loot chest beside the airbender is neither rolled by the scan nor
     * counted; an ordinary chest next to it still is.
     * Break-line: storedUnits' {@code if (holdsUnrolledLoot(...)) continue;}.
     */
    @GameTest(template = "empty")
    public static void theWealthScanNeverRollsALootChest(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 1, Blocks.CHEST);
        helper.setBlock(1, 1, 3, Blocks.CHEST);
        ((Container) helper.getBlockEntity(new BlockPos(3, 1, 1))).setItem(0, new ItemStack(Items.DIAMOND, 10));
        RandomizableContainerBlockEntity loot = (RandomizableContainerBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 3));
        loot.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 42L);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 1, 1, 1, 0f, 0f);

        int stored = SpiritualAwarenessHandler.storedUnits(player);

        helper.assertTrue(loot.saveWithoutMetadata().contains("LootTable"), "the loot chest is still unrolled");
        helper.assertTrue(SpiritualAwarenessHandler.holdsUnrolledLoot(loot), "and still reads as unrolled");
        helper.assertTrue(stored == 10, "only the ordinary chest counts (got " + stored + ")");
        helper.succeed();
    }

    /**
     * Review fix m10: "before eating" is the food level recorded when the meal started, not a
     * reconstruction from the level after it (here something else topped the bar up to 20
     * mid-meal, which the old arithmetic would read as 12, not starving).
     * Break-line: onFinishEating's {@code recorded >= 0 ? recorded : ...}.
     */
    @GameTest(template = "empty")
    public static void aStarvingMealIsJudgedByTheLevelWhenEatingBegan(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirState s = AirTestSupport.airData(bender).state();
        ItemStack beef = new ItemStack(Items.COOKED_BEEF);

        bender.getFoodData().setFoodLevel(3);
        MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(bender, beef, 32));
        bender.getFoodData().setFoodLevel(20);
        MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(bender, beef, 0, ItemStack.EMPTY));
        helper.assertTrue(s.getAttachment() == 0f, "began starving: no penalty (got " + s.getAttachment() + ")");
        helper.assertTrue(AirTestSupport.airData(bender).foodLevelAtUseStart() == -1, "the record is consumed");

        bender.getFoodData().setFoodLevel(14);
        MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(bender, beef, 32));
        bender.getFoodData().setFoodLevel(20);
        MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(bender, beef, 0, ItemStack.EMPTY));
        helper.assertTrue(Math.abs(s.getAttachment() - AttachmentModel.MEAT_COST) < 1e-4f, "a fed airbender pays");
        helper.succeed();
    }

    /**
     * Review fix M3 + m12: the real toss and pickup path. Tossing diamonds to a partner and
     * taking them back again and again relieves attachment once, not every round.
     * Break-line: creditGift's GiftLedger.give (net giving).
     */
    @GameTest(template = "empty")
    public static void aGiveAndTakeBackLoopRelievesAttachmentOnlyOnce(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer partner = AirTestSupport.placedPlayer(helper, 3, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(partner);
        AirState s = AirTestSupport.airData(bender).state();
        s.setAttachment(80f);
        s.setKillScore(50f);
        float afterOneGift = 80f - 10 * AttachmentModel.GIVE_RELIEF_PER_UNIT;
        // Test players are not in the server's player list: let the handler find these two.
        SpiritualAwarenessHandler.giverLookup = (receiver, id) ->
                id.equals(bender.getUUID()) ? bender : id.equals(partner.getUUID()) ? partner : null;
        try {
        for (int round = 0; round < 4; round++) {
            ItemEntity there = toss(bender, round == 0 ? new ItemStack(Items.DIAMOND, 10) : takeDiamonds(bender, 10));
            there.playerTouch(partner);
            helper.assertTrue(there.isRemoved(), "round " + round + ": the partner picks it all up");
            helper.assertTrue(Math.abs(s.getAttachment() - afterOneGift) < 1e-4f,
                    "round " + round + ": only the first gift relieves (got " + s.getAttachment() + ")");

            ItemEntity back = toss(partner, takeDiamonds(partner, 10));
            back.playerTouch(bender);
            helper.assertTrue(back.isRemoved(), "round " + round + ": the airbender takes it back");
        }
        } finally {
            SpiritualAwarenessHandler.giverLookup = SpiritualAwarenessHandler.defaultGiverLookup();
        }
        helper.assertTrue(Math.abs(s.getKillScore() - (50f - 10 * AttachmentModel.KILL_SCORE_GIVE_RELIEF_PER_UNIT)) < 1e-4f,
                "the kill score is relieved once too (got " + s.getKillScore() + ")");
        helper.assertTrue(countDiamonds(bender) == 10, "the diamonds ended where they started");
        helper.succeed();
    }

    /**
     * Review fix M3: the toss stamp lives on the stack, so a stamped stack cannot merge with
     * someone else's on the ground; it comes off on pickup (stacks normally again); and picking
     * one's own toss back up is no gift.
     * Break-line: onToss's {@code stamped.getOrCreateTag().put(TOSS_STAMP_KEY, stamp)}.
     */
    @GameTest(template = "empty")
    public static void theTossStampIsMergeProofAndComesOffOnPickup(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer other = AirTestSupport.placedPlayer(helper, 3, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(other);
        AirState s = AirTestSupport.airData(bender).state();
        s.setAttachment(40f);

        ItemEntity mine = toss(bender, new ItemStack(Items.DIAMOND, 3));
        ItemEntity theirs = toss(other, new ItemStack(Items.DIAMOND, 30));
        helper.assertTrue(bender.getUUID().equals(SpiritualAwarenessHandler.giverOf(mine, mine.getItem())),
                "the stack itself names its giver");
        helper.assertFalse(ItemEntity.areMergable(mine.getItem(), theirs.getItem()),
                "two givers' tosses never merge on the ground");
        helper.assertFalse(ItemEntity.areMergable(mine.getItem(), new ItemStack(Items.DIAMOND)),
                "nor does a toss merge with an unstamped drop");
        theirs.discard();

        mine.playerTouch(bender);
        helper.assertTrue(mine.isRemoved(), "picked back up");
        helper.assertTrue(s.getAttachment() == 40f, "re-picking one's own toss is no gift");
        helper.assertTrue(AirTestSupport.airData(bender).receivedGiftUnits() == 0, "nor a receipt");
        for (ItemStack stack : bender.getInventory().items) {
            helper.assertFalse(stack.hasTag() && stack.getTag().contains(SpiritualAwarenessHandler.TOSS_STAMP_KEY),
                    "the stamp comes off on pickup");
        }
        helper.succeed();
    }

    /**
     * Review fix m12: the gift listeners through the real pickup events. Meat tossed by a
     * firebender is "gifted" once an airbender picks it up; a fellow nomad's is not.
     * Break-line: onTouchItem's markGiftedFood call.
     */
    @GameTest(template = "empty")
    public static void meatPickedUpFromAnotherNationIsGifted(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer firebender = AirTestSupport.placedPlayer(helper, 3, 1, 2, 0f, 0f);
        ServerPlayer nomad = AirTestSupport.placedPlayer(helper, 4, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeAirBender(nomad);
        BenderData.of(firebender).resolve().orElseThrow().state().forceElement(Element.FIRE);

        toss(firebender, new ItemStack(Items.COOKED_CHICKEN)).playerTouch(bender);
        toss(nomad, new ItemStack(Items.COOKED_BEEF)).playerTouch(bender);

        boolean chickenGifted = false, beefGifted = false;
        for (ItemStack stack : bender.getInventory().items) {
            boolean gifted = stack.hasTag() && stack.getTag().getBoolean(SpiritualAwarenessHandler.GIFTED_TAG);
            if (stack.is(Items.COOKED_CHICKEN)) chickenGifted |= gifted;
            if (stack.is(Items.COOKED_BEEF)) beefGifted |= gifted;
        }
        helper.assertTrue(chickenGifted, "a firebender's chicken is a gift");
        helper.assertFalse(beefGifted, "a fellow Air Nomad's beef is not");
        helper.succeed();
    }

    /** A real toss (Player.drop -> ItemTossEvent -> level), ready to be picked up at once. */
    private static ItemEntity toss(ServerPlayer player, ItemStack stack) {
        ItemEntity item = player.drop(stack, true);
        if (item == null) throw new IllegalStateException("the toss was refused");
        item.setNoPickUpDelay();
        return item;
    }

    private static ItemStack takeDiamonds(ServerPlayer player, int count) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.DIAMOND) && stack.getCount() >= count) return stack.split(count);
        }
        throw new IllegalStateException("no " + count + " diamonds to toss back");
    }

    private static int countDiamonds(ServerPlayer player) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(Items.DIAMOND)) n += stack.getCount();
        return n;
    }
}
