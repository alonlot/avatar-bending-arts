package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.DragonStepPlateBlock;
import com.avatarbending.block.RisingPedestalBlock;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.EternalFlameTemperature;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.item.EternalFlameItem;
import com.avatarbending.registry.FireBlocks;
import com.avatarbending.registry.FireItems;
import com.avatarbending.worldgen.fire.DancingDragonTrial;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

/**
 * Headless verification of Plan 1E's Fire Nation world blocks and structures. Shares the
 * "empty" template with {@link FireFistsGameTests} (see its class javadoc for the template and
 * the headless-player constraints). Later Plan 1E tasks add their tests here.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireWorldGameTests {

    private FireWorldGameTests() {}

    // ------------------------------------------------------------------
    // Task 2: a player standing on a Dancing Dragon step pad powers it, and the pad resets
    // after DragonStepPlateBlock.RESET_TICKS.
    //
    // The player is moved with Entity#move, which is exactly the path a real player's
    // movement takes into Entity#checkInsideBlocks -> Block#entityInside, so the production
    // entityInside/scheduleTick/tick code is what flips and resets POWERED - nothing is
    // hand-copied here. makeMockPlayer's Player is never added to the level, so it is not
    // re-ticked afterward and cannot re-trigger the pad while we wait for the reset.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void dragonStepPlatePowersUnderPlayerAndResets(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        BlockPos plate = new BlockPos(2, 1, 2);
        BlockState placed = FireBlocks.DRAGON_STEP_PLATE.get().defaultBlockState()
                .setValue(DragonStepPlateBlock.STEP, 7);
        helper.setBlock(plate, placed);
        helper.assertBlockProperty(plate, DragonStepPlateBlock.POWERED, false);

        Player player = helper.makeMockPlayer();
        BlockPos abs = helper.absolutePos(plate);
        // Feet just above the pad's 1/16-high top face; the small downward move settles the
        // player onto it and runs the inside-block check like any real movement tick.
        player.moveTo(abs.getX() + 0.5, abs.getY() + 0.1, abs.getZ() + 0.5, 0f, 0f);
        player.move(MoverType.SELF, new Vec3(0.0, -0.1, 0.0));

        helper.assertBlockProperty(plate, DragonStepPlateBlock.POWERED, true);
        helper.assertBlockProperty(plate, DragonStepPlateBlock.STEP, 7);

        int resetTicks = DragonStepPlateBlock.RESET_TICKS;
        helper.runAtTickTime(resetTicks - 5, () ->
                helper.assertBlockProperty(plate, DragonStepPlateBlock.POWERED, true));
        helper.runAtTickTime(resetTicks + 5, () -> {
            helper.assertBlockProperty(plate, DragonStepPlateBlock.POWERED, false);
            helper.assertBlockProperty(plate, DragonStepPlateBlock.STEP, 7);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Task 2 fix round 1: a player standing exactly on the shared corner of two diagonally
    // touching pads fires at most one of them. 1.20.1's Entity#checkInsideBlocks calls
    // entityInside for every block the player's bounding box overlaps (0.6 wide, so it spans
    // both pads here), so without DragonStepPlateBlock's feet-position guard both would power
    // in the same tick, in loop order rather than form order.
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void dragonStepPlateOnSharedCornerFiresAtMostOnePad(GameTestHelper helper) {
        for (int x = 0; x < 6; x++) {
            for (int z = 0; z < 6; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        BlockPos padA = new BlockPos(2, 1, 2);
        BlockPos padB = new BlockPos(3, 1, 3);
        BlockState pad = FireBlocks.DRAGON_STEP_PLATE.get().defaultBlockState();
        helper.setBlock(padA, pad.setValue(DragonStepPlateBlock.STEP, 0));
        helper.setBlock(padB, pad.setValue(DragonStepPlateBlock.STEP, 1));

        Player player = helper.makeMockPlayer();
        BlockPos corner = helper.absolutePos(padB); // padB's min x/z corner == padA's max corner
        player.moveTo(corner.getX(), corner.getY() + 0.1, corner.getZ(), 0f, 0f);
        player.move(MoverType.SELF, new Vec3(0.0, -0.1, 0.0));

        boolean aPowered = helper.getBlockState(padA).getValue(DragonStepPlateBlock.POWERED);
        boolean bPowered = helper.getBlockState(padB).getValue(DragonStepPlateBlock.POWERED);
        helper.assertFalse(aPowered && bPowered,
                "a player on the shared corner of two diagonal pads must fire at most one of them");
        helper.assertTrue(aPowered || bPowered,
                "setup: the player on the corner must still fire the pad under its feet");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 2 fix round 1 ruling: both trial blocks are unbreakable and blast-proof (they have
    // no loot table, so breaking one would permanently soft-lock the trial).
    // ------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void trialBlocksAreUnbreakableAndBlastProof(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        for (var block : new net.minecraft.world.level.block.Block[] {
                FireBlocks.DRAGON_STEP_PLATE.get(), FireBlocks.RISING_PEDESTAL.get()}) {
            BlockState state = block.defaultBlockState();
            helper.assertTrue(state.getDestroySpeed(helper.getLevel(), helper.absolutePos(pos)) < 0f,
                    block + " must be unbreakable (destroy speed -1)");
            helper.assertTrue(block.getExplosionResistance() >= 3600000.0f,
                    block + " must be immune to explosions");
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 3: the Eternal Flame (Fire spec: "must be held at constant temperature ... too small
    // and it dies, too large and it spirals out of control").
    //
    // Every test drives the real production path: Inventory#tick is exactly what
    // Player#aiStep calls each tick, and it calls ItemStack#inventoryTick ->
    // EternalFlameItem#inventoryTick for every carried stack; right-clicks go through
    // EternalFlameItem#use. The player is a real ServerPlayer with a channel-less Connection
    // (same construction as ScrollAndEquipGameTests#newNetworkedServerPlayer) so the
    // displayClientMessage calls on the died/surged paths run instead of NPEing.
    // ------------------------------------------------------------------
    private static final float FLAME_EPS = 1e-4f;

    @GameTest(template = "empty")
    public static void eternalFlameCoolsWhileCarried(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        ItemStack flame = new ItemStack(FireItems.ETERNAL_FLAME.get());
        EternalFlameItem.setTemperature(flame, 0.6f);
        player.getInventory().setItem(3, flame);

        int ticks = 100;
        for (int i = 0; i < ticks; i++) player.getInventory().tick();

        float expected = 0.6f - ticks * EternalFlameTemperature.DECAY_PER_TICK;
        float actual = EternalFlameItem.temperature(player.getInventory().getItem(3));
        helper.assertTrue(Math.abs(actual - expected) < FLAME_EPS,
                "a carried Eternal Flame must cool by DECAY_PER_TICK each tick: expected "
                        + expected + ", got " + actual);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eternalFlameGoesOutWhenTooCold(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        ItemStack flame = new ItemStack(FireItems.ETERNAL_FLAME.get());
        EternalFlameItem.setTemperature(flame, EternalFlameTemperature.DECAY_PER_TICK / 2f);
        player.getInventory().setItem(3, flame);

        player.getInventory().tick();

        helper.assertTrue(player.getInventory().getItem(3).isEmpty(),
                "an Eternal Flame that cools to zero must go out and leave the inventory");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eternalFlameFeedingRevivesAWaveringFlame(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        ItemStack flame = new ItemStack(FireItems.ETERNAL_FLAME.get());
        EternalFlameItem.setTemperature(flame, 0.3f);
        player.setItemInHand(InteractionHand.MAIN_HAND, flame);
        helper.assertTrue(EternalFlameTemperature.state(EternalFlameItem.temperature(flame))
                == EternalFlameTemperature.State.WAVERING, "setup: 0.3 must be wavering");

        FireItems.ETERNAL_FLAME.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        float temp = EternalFlameItem.temperature(flame);
        helper.assertTrue(Math.abs(temp - (0.3f + EternalFlameTemperature.FEED_AMOUNT)) < FLAME_EPS,
                "right-clicking must feed the flame by FEED_AMOUNT, got " + temp);
        helper.assertTrue(EternalFlameTemperature.state(temp) == EternalFlameTemperature.State.STEADY,
                "one feed must bring a wavering flame back to steady");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eternalFlameOverfedSpiralsOutOfControlThenSettles(GameTestHelper helper) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        ItemStack flame = new ItemStack(FireItems.ETERNAL_FLAME.get());
        EternalFlameItem.setTemperature(flame, 0.6f);
        player.setItemInHand(InteractionHand.MAIN_HAND, flame);

        for (int i = 0; i < 3; i++) {
            FireItems.ETERNAL_FLAME.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        }
        float fed = EternalFlameItem.temperature(flame);
        helper.assertTrue(fed > EternalFlameTemperature.SAFE_HIGH,
                "setup: three feeds from 0.6 must push the flame past SAFE_HIGH, got " + fed);
        helper.assertTrue(player.getRemainingFireTicks() <= 0, "setup: holder not yet burning");

        player.getInventory().tick();

        ItemStack held = player.getInventory().getItem(player.getInventory().selected);
        helper.assertTrue(held.is(FireItems.ETERNAL_FLAME.get()),
                "a surge is recoverable: the flame must still be held");
        helper.assertTrue(Math.abs(EternalFlameItem.temperature(held)
                        - EternalFlameTemperature.RESET_TEMP) < FLAME_EPS,
                "after surging the flame must settle to RESET_TEMP, got "
                        + EternalFlameItem.temperature(held));
        helper.assertTrue(player.getRemainingFireTicks() > 0,
                "a flame spiralling out of control must set its holder on fire");
        helper.succeed();
    }

    // Task 3 fix round 1: the per-tick Temperature NBT rewrite must not replay the re-equip
    // animation or reset mining progress (Forge's defaults compare the tags).
    @GameTest(template = "empty")
    public static void eternalFlameTemperatureChangeDoesNotReequipOrResetMining(GameTestHelper helper) {
        ItemStack before = new ItemStack(FireItems.ETERNAL_FLAME.get());
        EternalFlameItem.setTemperature(before, 0.6f);
        ItemStack after = before.copy();
        EternalFlameItem.setTemperature(after, 0.6f - EternalFlameTemperature.DECAY_PER_TICK);
        var item = FireItems.ETERNAL_FLAME.get();

        helper.assertFalse(item.shouldCauseReequipAnimation(before, after, false),
                "a temperature-only change must not replay the re-equip animation");
        helper.assertFalse(item.shouldCauseBlockBreakReset(before, after),
                "a temperature-only change must not reset mining progress");
        helper.assertTrue(item.shouldCauseReequipAnimation(before, after, true),
                "a slot change must still re-equip");
        helper.assertTrue(item.shouldCauseBlockBreakReset(before,
                        new ItemStack(FireItems.SUNSTONE.get())),
                "switching to a different item must still reset mining");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 4: the Dancing Dragon master gate (Fire spec section 2; Rulings R4, R14, R15).
    //
    // Each test builds a miniature chamber inside the 16x6x12 "empty" template: a stone floor,
    // a lowered RisingPedestal in the middle and the 20 step pads around it (all within 6
    // blocks of the pedestal, far closer than any neighbouring test's pedestal, so the trial's
    // nearest-pedestal scan resolves this test's own pedestal). Everything runs inside one
    // tick, so the gap rule never trips and neighbouring tests cannot interleave.
    // ------------------------------------------------------------------
    private static final BlockPos CHAMBER_PEDESTAL = new BlockPos(7, 1, 6);

    /** Builds the chamber and returns the 20 pad positions (relative), index == STEP. */
    private static BlockPos[] buildDragonChamber(GameTestHelper helper, boolean pedestalRaised) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 12; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        helper.setBlock(CHAMBER_PEDESTAL, FireBlocks.RISING_PEDESTAL.get().defaultBlockState()
                .setValue(RisingPedestalBlock.RAISED, pedestalRaised));
        BlockPos[] pads = new BlockPos[DancingDragonTrial.TOTAL_STEPS];
        int[] xs = {3, 5, 7, 9, 11};
        int[] zs = {2, 4, 8, 10};
        int i = 0;
        for (int z : zs) {
            for (int x : xs) {
                pads[i] = new BlockPos(x, 1, z);
                helper.setBlock(pads[i], FireBlocks.DRAGON_STEP_PLATE.get().defaultBlockState()
                        .setValue(DragonStepPlateBlock.STEP, i));
                i++;
            }
        }
        return pads;
    }

    /** Drives the real trial entry point for each step in {@code order}. */
    private static void performSteps(GameTestHelper helper, BlockPos[] pads, Player player, int... order) {
        for (int step : order) {
            DancingDragonTrial.onStep(helper.getLevel(), helper.absolutePos(pads[step]), player, step);
        }
    }

    private static int[] inOrder() {
        int[] order = new int[DancingDragonTrial.TOTAL_STEPS];
        for (int i = 0; i < order.length; i++) order[i] = i;
        return order;
    }

    private static ServerPlayer benderPlayer(GameTestHelper helper, Element element) {
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BenderData data = BenderData.of(player).orElseThrow(IllegalStateException::new);
        data.state().forceElement(element);
        data.state().setTier(MasteryTier.NOVICE);
        return player;
    }

    private static MasteryTier tierOf(Player player) {
        return BenderData.of(player).map(d -> d.state().getTier()).orElse(null);
    }

    private static int sunstones(Player player) {
        return player.getInventory().countItem(FireItems.SUNSTONE.get());
    }

    // (a) A firebender who walks pads 0..19 in order - through the REAL DragonStepPlateBlock
    // entityInside path (Entity#move -> checkInsideBlocks) - becomes a Master, the pedestal
    // rises, and exactly one Sunstone is granted.
    @GameTest(template = "empty")
    public static void dancingDragonInOrderThroughRealPadsGrantsMasterAndOneSunstone(GameTestHelper helper) {
        BlockPos[] pads = buildDragonChamber(helper, false);
        ServerPlayer player = benderPlayer(helper, Element.FIRE);

        for (BlockPos pad : pads) {
            BlockPos abs = helper.absolutePos(pad);
            player.moveTo(abs.getX() + 0.5, abs.getY() + 0.1, abs.getZ() + 0.5, 0f, 0f);
            player.move(MoverType.SELF, new Vec3(0.0, -0.1, 0.0));
            helper.assertBlockProperty(pad, DragonStepPlateBlock.POWERED, true);
        }

        helper.assertBlockProperty(CHAMBER_PEDESTAL, RisingPedestalBlock.RAISED, true);
        helper.assertTrue(tierOf(player) == MasteryTier.MASTER,
                "a firebender who performs the Dancing Dragon must become a Master, got " + tierOf(player));
        helper.assertTrue(sunstones(player) == 1,
                "exactly one Sunstone must be granted, got " + sunstones(player));
        helper.succeed();
    }

    // (b) Every pad pressed exactly once, but 10..12 performed in reverse: the form is wrong,
    // nothing is granted. (A reversed triple, not a swapped pair: after ...9,11 a swapped pair's
    // "10" is also the R4 repeat-of-previous-step case, which would hide an order-blind bug.)
    @GameTest(template = "empty")
    public static void dancingDragonOutOfOrderGrantsNothing(GameTestHelper helper) {
        BlockPos[] pads = buildDragonChamber(helper, false);
        ServerPlayer player = benderPlayer(helper, Element.FIRE);

        int[] order = inOrder();
        order[10] = 12;
        order[12] = 10;
        performSteps(helper, pads, player, order);

        helper.assertBlockProperty(CHAMBER_PEDESTAL, RisingPedestalBlock.RAISED, false);
        helper.assertTrue(tierOf(player) == MasteryTier.NOVICE,
                "an out-of-order form must not change the tier, got " + tierOf(player));
        helper.assertTrue(sunstones(player) == 0, "an out-of-order form must not grant a Sunstone");
        helper.succeed();
    }

    // (c) Ruling R14: one Sunstone per chamber. Completing again at the raised pedestal (the
    // same player, then a second firebender) grants no second Sunstone, but Master tier is
    // still granted to the second firebender.
    @GameTest(template = "empty")
    public static void dancingDragonRaisedPedestalGrantsNoSecondSunstone(GameTestHelper helper) {
        BlockPos[] pads = buildDragonChamber(helper, false);
        ServerPlayer first = benderPlayer(helper, Element.FIRE);

        performSteps(helper, pads, first, inOrder());
        helper.assertBlockProperty(CHAMBER_PEDESTAL, RisingPedestalBlock.RAISED, true);
        helper.assertTrue(sunstones(first) == 1, "setup: the first completion grants one Sunstone");

        performSteps(helper, pads, first, inOrder());
        helper.assertTrue(sunstones(first) == 1,
                "a second completion at a raised pedestal must not grant another Sunstone, got "
                        + sunstones(first));

        ServerPlayer second = benderPlayer(helper, Element.FIRE);
        performSteps(helper, pads, second, inOrder());
        helper.assertTrue(sunstones(second) == 0,
                "the chamber's one Sunstone is already taken, got " + sunstones(second));
        helper.assertTrue(tierOf(second) == MasteryTier.MASTER,
                "Master tier does not depend on the pedestal state, got " + tierOf(second));
        helper.succeed();
    }

    // (d) Only firebenders gain Master tier: a non-bender and a waterbender completing the form
    // keep their tier (the pedestal/sunstone still behave per R14).
    @GameTest(template = "empty")
    public static void dancingDragonGrantsNoTierToNonFirebenders(GameTestHelper helper) {
        BlockPos[] pads = buildDragonChamber(helper, false);
        ServerPlayer nonBender = benderPlayer(helper, Element.NONE);
        ServerPlayer waterbender = benderPlayer(helper, Element.WATER);

        performSteps(helper, pads, nonBender, inOrder());
        helper.assertBlockProperty(CHAMBER_PEDESTAL, RisingPedestalBlock.RAISED, true);
        helper.assertTrue(tierOf(nonBender) == MasteryTier.NOVICE,
                "a non-bender must get no tier, got " + tierOf(nonBender));
        helper.assertTrue(BenderData.of(nonBender).map(d -> d.state().getElement()).orElse(null)
                == Element.NONE, "a non-bender must stay a non-bender");

        performSteps(helper, pads, waterbender, inOrder());
        helper.assertTrue(tierOf(waterbender) == MasteryTier.NOVICE,
                "a waterbender must not gain firebending Master tier, got " + tierOf(waterbender));
        helper.succeed();
    }

    // (e) Ruling R16: progress belongs to the performer, not the chamber. Player A performs
    // steps 0..18 and player B steps only on pad 19: nobody performed the whole form, so
    // nobody becomes a Master and the pedestal stays lowered.
    @GameTest(template = "empty")
    public static void dancingDragonFinishingSomeoneElsesFormGrantsNothing(GameTestHelper helper) {
        BlockPos[] pads = buildDragonChamber(helper, false);
        ServerPlayer a = benderPlayer(helper, Element.FIRE);
        ServerPlayer b = benderPlayer(helper, Element.FIRE);

        int[] first19 = new int[DancingDragonTrial.TOTAL_STEPS - 1];
        for (int i = 0; i < first19.length; i++) first19[i] = i;
        performSteps(helper, pads, a, first19);
        performSteps(helper, pads, b, DancingDragonTrial.TOTAL_STEPS - 1);

        helper.assertBlockProperty(CHAMBER_PEDESTAL, RisingPedestalBlock.RAISED, false);
        helper.assertTrue(tierOf(a) == MasteryTier.NOVICE,
                "A never stepped on the last pad, got " + tierOf(a));
        helper.assertTrue(tierOf(b) == MasteryTier.NOVICE,
                "B only stepped on the last pad and must not become a Master, got " + tierOf(b));
        helper.assertTrue(sunstones(a) + sunstones(b) == 0, "no Sunstone for an unperformed form");
        helper.succeed();
    }

    // (f) Ruling R16: two firebenders performing in the same chamber at the same time do not
    // reset each other. The first to finish raises the pedestal and takes the one Sunstone
    // (R14); the second still earns Master tier.
    @GameTest(template = "empty")
    public static void dancingDragonInterleavedPerformersBothComplete(GameTestHelper helper) {
        BlockPos[] pads = buildDragonChamber(helper, false);
        ServerPlayer a = benderPlayer(helper, Element.FIRE);
        ServerPlayer b = benderPlayer(helper, Element.FIRE);

        for (int step = 0; step < DancingDragonTrial.TOTAL_STEPS; step++) {
            performSteps(helper, pads, a, step);
            performSteps(helper, pads, b, step);
        }

        helper.assertBlockProperty(CHAMBER_PEDESTAL, RisingPedestalBlock.RAISED, true);
        helper.assertTrue(tierOf(a) == MasteryTier.MASTER, "A completed the form, got " + tierOf(a));
        helper.assertTrue(tierOf(b) == MasteryTier.MASTER,
                "B completed the form interleaved with A and must not have been reset, got " + tierOf(b));
        helper.assertTrue(sunstones(a) == 1, "the first completer takes the Sunstone, got " + sunstones(a));
        helper.assertTrue(sunstones(b) == 0, "one Sunstone per chamber, got " + sunstones(b));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 5: the Caldera Town awakening brazier (Fire spec section 3; the ceremony itself is
    // this mod's labelled filling-in). Each test right-clicks the REAL placed block through
    // BlockState#use - the same call ServerPlayerGameMode#useItemOn makes for a real click -
    // with a networked ServerPlayer so BenderCapability.sync and the chat messages run.
    // ------------------------------------------------------------------
    private static final BlockPos BRAZIER = new BlockPos(2, 1, 2);

    private static net.minecraft.world.InteractionResult useBrazier(GameTestHelper helper, ServerPlayer player) {
        helper.setBlock(BRAZIER.below(), Blocks.STONE);
        if (!helper.getBlockState(BRAZIER).is(FireBlocks.AWAKENING_BRAZIER.get())) {
            helper.setBlock(BRAZIER, FireBlocks.AWAKENING_BRAZIER.get().defaultBlockState());
        }
        BlockPos abs = helper.absolutePos(BRAZIER);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0.0, 0.5, 0.0),
                Direction.UP, abs, false);
        return helper.getBlockState(BRAZIER).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }

    private static Element elementOf(Player player) {
        return BenderData.of(player).map(d -> d.state().getElement()).orElse(null);
    }

    // (a) A non-bender who uses the brazier awakens as a Novice firebender.
    @GameTest(template = "empty")
    public static void awakeningBrazierAwakensNonBenderAsNoviceFirebender(GameTestHelper helper) {
        ServerPlayer player = benderPlayer(helper, Element.NONE);
        helper.assertTrue(elementOf(player) == Element.NONE, "setup: the player must be a non-bender");

        var result = useBrazier(helper, player);

        helper.assertTrue(result.consumesAction(), "using the brazier must consume the click, got " + result);
        helper.assertTrue(elementOf(player) == Element.FIRE,
                "a non-bender using the brazier must awaken as a firebender, got " + elementOf(player));
        helper.assertTrue(tierOf(player) == MasteryTier.NOVICE,
                "an awakened firebender must start as a Novice, got " + tierOf(player));
        helper.succeed();
    }

    // (b) A bender of another element is refused: the brazier cannot change an element.
    @GameTest(template = "empty")
    public static void awakeningBrazierRefusesBenderOfAnotherElement(GameTestHelper helper) {
        ServerPlayer player = benderPlayer(helper, Element.WATER);
        BenderData.of(player).ifPresent(d -> d.state().setTier(MasteryTier.ADEPT));

        useBrazier(helper, player);

        helper.assertTrue(elementOf(player) == Element.WATER,
                "a waterbender must stay a waterbender, got " + elementOf(player));
        helper.assertTrue(tierOf(player) == MasteryTier.ADEPT,
                "a refused bender must keep their tier, got " + tierOf(player));
        helper.succeed();
    }

    // (c) A firebender who is already Adept or Master is refused and is never demoted to Novice.
    @GameTest(template = "empty")
    public static void awakeningBrazierNeverDemotesAnExperiencedFirebender(GameTestHelper helper) {
        for (MasteryTier tier : new MasteryTier[] {MasteryTier.ADEPT, MasteryTier.MASTER}) {
            ServerPlayer player = benderPlayer(helper, Element.FIRE);
            BenderData.of(player).ifPresent(d -> d.state().setTier(tier));

            useBrazier(helper, player);

            helper.assertTrue(elementOf(player) == Element.FIRE,
                    "a firebender must stay a firebender, got " + elementOf(player));
            helper.assertTrue(tierOf(player) == tier,
                    "a " + tier + " firebender must keep their tier, got " + tierOf(player));
        }
        helper.succeed();
    }

    // Ruling R13 extended: the brazier lives in a generated structure with no loot table, so it
    // is unbreakable and blast-proof like the trial blocks, and it still glows (light 12).
    @GameTest(template = "empty")
    public static void awakeningBrazierIsUnbreakableAndLit(GameTestHelper helper) {
        BlockState state = FireBlocks.AWAKENING_BRAZIER.get().defaultBlockState();
        helper.assertTrue(state.getDestroySpeed(helper.getLevel(), helper.absolutePos(BRAZIER)) < 0f,
                "the awakening brazier must be unbreakable (destroy speed -1)");
        helper.assertTrue(FireBlocks.AWAKENING_BRAZIER.get().getExplosionResistance() >= 3600000.0f,
                "the awakening brazier must be immune to explosions");
        helper.assertTrue(state.getLightEmission() == 12,
                "the awakening brazier must emit light 12, got " + state.getLightEmission());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Task 6: Caldera Town (Fire spec section 3). No GUI is available, so instead of /locate
    // these load the template through the server's own StructureTemplateManager (the exact
    // lookup the jigsaw single_pool_element makes for "location": "avatarbending:caldera_town")
    // and check the worldgen registries the datapack JSONs feed. The template is scanned through
    // its public API (filterBlocks / save) rather than placed: at 41x17x41 it would spill across
    // neighbouring GameTest plots of the shared 16x6x12 "empty" template.
    // ------------------------------------------------------------------
    private static final ResourceLocation CALDERA_TOWN = new ResourceLocation(AvatarBending.MODID, "caldera_town");
    /** Written by build_scripts/generate_caldera_town.py; re-run it and update this if the town changes. */
    private static final Vec3i CALDERA_TOWN_SIZE = new Vec3i(41, 17, 41);
    private static final String CALDERA_NOVICE_LOOT = "avatarbending:chests/caldera_town_novice";

    private static StructureTemplate calderaTown(GameTestHelper helper) {
        Optional<StructureTemplate> template = helper.getLevel().getStructureManager().get(CALDERA_TOWN);
        helper.assertTrue(template.isPresent(),
                "structure template " + CALDERA_TOWN + " must load from data/avatarbending/structures/caldera_town.nbt");
        return template.get();
    }

    // (a) the template resolves under the id the template pool uses, at the generated size
    @GameTest(template = "empty")
    public static void calderaTownTemplateLoadsWithExpectedSize(GameTestHelper helper) {
        Vec3i size = calderaTown(helper).getSize();
        helper.assertTrue(size.equals(CALDERA_TOWN_SIZE),
                "caldera_town must be " + CALDERA_TOWN_SIZE + ", got " + size);
        helper.succeed();
    }

    // (b) the academy's awakening brazier, the Novice scroll chest and the framed Fire Lord
    // portrait are really in the template
    @GameTest(template = "empty")
    public static void calderaTownHasBrazierNoviceChestAndPortrait(GameTestHelper helper) {
        StructureTemplate town = calderaTown(helper);
        StructurePlaceSettings identity = new StructurePlaceSettings();

        List<StructureTemplate.StructureBlockInfo> braziers =
                town.filterBlocks(BlockPos.ZERO, identity, FireBlocks.AWAKENING_BRAZIER.get());
        helper.assertTrue(braziers.size() == 1,
                "the academy must hold exactly one awakening brazier, found " + braziers.size());

        List<StructureTemplate.StructureBlockInfo> chests = town.filterBlocks(BlockPos.ZERO, identity, Blocks.CHEST);
        helper.assertTrue(!chests.isEmpty(), "Caldera Town must contain a chest");
        for (StructureTemplate.StructureBlockInfo chest : chests) {
            String loot = chest.nbt() == null ? null : chest.nbt().getString("LootTable");
            helper.assertTrue(CALDERA_NOVICE_LOOT.equals(loot),
                    "chest at " + chest.pos() + " must roll " + CALDERA_NOVICE_LOOT + ", got " + loot);
        }

        // Entities are only reachable through save(); build each one the way
        // StructureTemplate#addEntitiesToWorld does (copy the nbt, stamp "Pos", create).
        CompoundTag saved = town.save(new CompoundTag());
        ListTag entities = saved.getList("entities", Tag.TAG_COMPOUND);
        ItemFrame portrait = null;
        for (int i = 0; i < entities.size(); i++) {
            CompoundTag info = entities.getCompound(i);
            CompoundTag nbt = info.getCompound("nbt").copy();
            nbt.put("Pos", info.getList("pos", Tag.TAG_DOUBLE).copy());
            var entity = EntityType.create(nbt, helper.getLevel()).orElse(null);
            if (entity instanceof ItemFrame frame && frame.getItem().is(FireItems.FIRE_LORD_PORTRAIT.get())) {
                portrait = frame;
            }
        }
        helper.assertTrue(portrait != null, "Caldera Town must hang a framed Fire Lord portrait");
        helper.assertTrue(portrait.getDirection() == Direction.SOUTH,
                "the portrait must face south into the academy, got " + portrait.getDirection());
        // the frame must hang on a solid block (HangingEntity#survives), not on air or glass
        BlockPos portraitPos = portrait.getPos();
        BlockPos wall = portraitPos.relative(portrait.getDirection().getOpposite());
        BlockState wallState = null;
        for (StructureTemplate.StructureBlockInfo info : town.filterBlocks(BlockPos.ZERO, identity, Blocks.RED_TERRACOTTA)) {
            if (info.pos().equals(wall)) {
                wallState = info.state();
            }
        }
        helper.assertTrue(wallState != null,
                "the portrait at " + portraitPos + " must hang on the academy's red wall at " + wall);
        helper.succeed();
    }

    // (c) the datapack registers the structure, its set and its pool, and the structure's
    // biome tag resolves to the hot, dry vanilla biomes the plan targets
    @GameTest(template = "empty")
    public static void calderaTownIsRegisteredInWorldgenRegistries(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE).containsKey(CALDERA_TOWN),
                "Registries.STRUCTURE must contain " + CALDERA_TOWN);
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(CALDERA_TOWN),
                "Registries.STRUCTURE_SET must contain " + CALDERA_TOWN);
        helper.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL).containsKey(CALDERA_TOWN),
                "Registries.TEMPLATE_POOL must contain " + CALDERA_TOWN);

        Structure town = access.registryOrThrow(Registries.STRUCTURE).get(CALDERA_TOWN);
        var biomes = access.registryOrThrow(Registries.BIOME);
        helper.assertTrue(town.biomes().contains(biomes.getHolderOrThrow(Biomes.BADLANDS)),
                "caldera_town's biome tag must include minecraft:badlands");
        helper.assertTrue(town.biomes().contains(biomes.getHolderOrThrow(Biomes.SAVANNA)),
                "caldera_town's biome tag must include minecraft:savanna");
        helper.assertFalse(town.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)),
                "caldera_town must not generate in minecraft:plains");
        helper.succeed();
    }

    // (d) Every structure template the mod ships loads by id, and every avatarbending template
    // pool element points at one. A template under the 1.21 folder name "structure/" (or any
    // misfiled .nbt) is never found by the StructureTemplateManager and the jigsaw silently
    // places nothing, so this fails loudly instead. Generic on purpose: later tasks add more
    // templates and pools and are covered without edits (only caldera_town is pinned as the
    // floor, so an empty or misfiled folder cannot pass vacuously).
    //
    // A pool element's template id is private (SinglePoolElement#template is protected), but
    // SinglePoolElement#getSize runs getTemplate -> StructureTemplateManager#getOrCreate, which
    // returns a 0x0x0 blank template for an id with no .nbt behind it; so "resolves" == "size is
    // not zero".
    @GameTest(template = "empty")
    public static void everyAvatarbendingTemplateLoadsAndEveryPoolElementResolves(GameTestHelper helper) {
        var level = helper.getLevel();
        StructureTemplateManager manager = level.getStructureManager();

        // (a) enumerate every avatarbending structure .nbt on the data pack path and load each by id
        var found = level.getServer().getResourceManager().listResources("structures",
                id -> id.getNamespace().equals(AvatarBending.MODID) && id.getPath().endsWith(".nbt"));
        List<ResourceLocation> ids = new ArrayList<>();
        for (ResourceLocation file : found.keySet()) {
            String path = file.getPath();
            ids.add(new ResourceLocation(file.getNamespace(),
                    path.substring("structures/".length(), path.length() - ".nbt".length())));
        }
        helper.assertTrue(ids.contains(CALDERA_TOWN),
                "data/avatarbending/structures/ must contain caldera_town.nbt, found " + ids
                        + " (wrong folder? 1.20.1 is 'structures', not 'structure')");
        for (ResourceLocation id : ids) {
            helper.assertTrue(manager.get(id).isPresent(),
                    "structure template " + id + " exists on disk but StructureTemplateManager#get cannot load it");
        }

        // (b) every avatarbending template pool's single elements resolve to a loaded template
        var pools = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        int singleElements = 0;
        boolean sawCalderaPool = false;
        for (var entry : pools.entrySet()) {
            ResourceLocation poolId = entry.getKey().location();
            if (!poolId.getNamespace().equals(AvatarBending.MODID)) {
                continue;
            }
            sawCalderaPool |= poolId.equals(CALDERA_TOWN);
            StructureTemplatePool pool = entry.getValue();
            Set<StructurePoolElement> distinct = Collections.newSetFromMap(new IdentityHashMap<>());
            distinct.addAll(pool.getShuffledTemplates(RandomSource.create(0L)));
            for (StructurePoolElement element : distinct) {
                if (!(element instanceof SinglePoolElement single)) {
                    continue;
                }
                singleElements++;
                Vec3i size = single.getSize(manager, Rotation.NONE);
                helper.assertTrue(!size.equals(Vec3i.ZERO),
                        "template pool " + poolId + " element " + single
                                + " points at a template that does not exist (size 0x0x0)");
            }
        }
        helper.assertTrue(sawCalderaPool, "the avatarbending:caldera_town template pool must be registered");
        helper.assertTrue(singleElements > 0, "no avatarbending template pool element was checked");
        helper.succeed();
    }

    /**
     * A real {@link ServerPlayer} in the test level with a channel-less {@link Connection}, built
     * exactly like {@code ScrollAndEquipGameTests#newNetworkedServerPlayer} (see that class's
     * javadoc for why {@code PlayerList#placeNewPlayer} is avoided headlessly).
     */
    private static ServerPlayer newNetworkedServerPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-test"));
        new ServerGamePacketListenerImpl(level.getServer(),
                new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
        player.moveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);
        return player;
    }
}
