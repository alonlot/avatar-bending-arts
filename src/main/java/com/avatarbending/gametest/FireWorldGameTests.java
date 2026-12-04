package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.gametest.world.WorldgenGameTest;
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
import com.avatarbending.worldgen.fire.DancingDragonTrialData;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

/**
 * Headless verification of Plan 1E's Fire Nation world blocks and structures. Shares the
 * "empty" template with {@link FireFistsGameTests} (see its class javadoc for the template and
 * the headless-player constraints). Later Plan 1E tasks add their tests here.
 */
@WorldgenGameTest("samples the real chunk generator, biome source and structure starts (BADLANDS, getFirstFreeHeight)")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
    public static void trialBlocksAreUnbreakableAndBlastProof(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        for (var block : new net.minecraft.world.level.block.Block[] {
                FireBlocks.DRAGON_STEP_PLATE.get(), FireBlocks.RISING_PEDESTAL.get(),
                FireBlocks.DRAGON_OFFERING_ALTAR.get()}) {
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

    @GameTest(template = "empty", batch = "fireworld")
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

    @GameTest(template = "empty", batch = "fireworld")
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

    @GameTest(template = "empty", batch = "fireworld")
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

    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    // Whole-branch review MAJOR-2 (R16: progress is per performer). The pad's POWERED state is a visual
    // only; it used to double as the "already fired" gate, so with two performers on one pad only the
    // first processed fired the step and the other's progress never moved.
    // ------------------------------------------------------------------

    /** Puts {@code player}'s feet on the pad at {@code pad} (relative) through the real movement path. */
    private static void standOnPad(GameTestHelper helper, Player player, BlockPos pad) {
        BlockPos abs = helper.absolutePos(pad);
        player.moveTo(abs.getX() + 0.5, abs.getY() + 0.1, abs.getZ() + 0.5, 0f, 0f);
        player.move(MoverType.SELF, new Vec3(0.0, -0.1, 0.0));
    }

    private static int progressOf(GameTestHelper helper, Player player) {
        return DancingDragonTrialData.get(helper.getLevel())
                .progressFor(helper.absolutePos(CHAMBER_PEDESTAL)).sequenceFor(player.getUUID()).progress();
    }

    // Two real (networked) test players stand on the SAME pad in the same tick, then on the next pad together:
    // both must have advanced through the two-step sequence. Red against the shared POWERED gate: the second
    // player to be processed is ignored on both pads, so its progress is 0 (a wrong step 1 resets it).
    @GameTest(template = "empty", batch = "fireworld")
    public static void twoPerformersOnTheSamePadInTheSameTickBothAdvance(GameTestHelper helper) {
        BlockPos[] pads = buildDragonChamber(helper, false);
        ServerPlayer a = benderPlayer(helper, Element.FIRE);
        ServerPlayer b = benderPlayer(helper, Element.FIRE);

        standOnPad(helper, a, pads[0]);
        standOnPad(helper, b, pads[0]);
        helper.assertTrue(progressOf(helper, a) == 1, "A stepped pad 0: progress 1, got " + progressOf(helper, a));
        helper.assertTrue(progressOf(helper, b) == 1,
                "B stood on pad 0 with A in the same tick and must also have progress 1, got " + progressOf(helper, b));

        standOnPad(helper, a, pads[1]);
        standOnPad(helper, b, pads[1]);
        helper.assertTrue(progressOf(helper, a) == 2, "A stepped pad 1: progress 2, got " + progressOf(helper, a));
        helper.assertTrue(progressOf(helper, b) == 2,
                "B stood on pad 1 with A and must also have progress 2, got " + progressOf(helper, b));
        helper.succeed();
    }

    // A second performer who steps onto a pad A already powered (a few ticks later, inside the reset window)
    // still advances, and a performer who stays on the pad past the reset window re-fires harmlessly (R4: the
    // repeat of the last step is a no-op) without losing progress or blocking the other. Red against the
    // shared gate on the B assertion.
    @GameTest(template = "empty", batch = "fireworld")
    public static void aPerformerArrivingOnAPoweredPadStillAdvancesAndARefireIsHarmless(GameTestHelper helper) {
        BlockPos[] pads = buildDragonChamber(helper, false);
        ServerPlayer a = benderPlayer(helper, Element.FIRE);
        ServerPlayer b = benderPlayer(helper, Element.FIRE);

        standOnPad(helper, a, pads[0]);
        helper.assertBlockProperty(pads[0], DragonStepPlateBlock.POWERED, true);
        helper.runAfterDelay(3, () -> {
            standOnPad(helper, b, pads[0]); // pad 0 is still powered by A
            helper.assertTrue(progressOf(helper, b) == 1,
                    "B arriving on a pad A powered 3 ticks ago must advance, got " + progressOf(helper, b));
            helper.assertTrue(progressOf(helper, a) == 1, "A is unaffected, got " + progressOf(helper, a));
        });
        helper.runAfterDelay(DragonStepPlateBlock.RESET_TICKS + 4, () -> {
            helper.assertBlockProperty(pads[0], DragonStepPlateBlock.POWERED, false);
            standOnPad(helper, a, pads[0]); // still standing there: the pad re-fires for A
            helper.assertTrue(progressOf(helper, a) == 1, "A's re-fire of the same pad is a no-op, got " + progressOf(helper, a));
            standOnPad(helper, a, pads[1]);
            standOnPad(helper, b, pads[1]);
            helper.assertTrue(progressOf(helper, a) == 2, "A carries on to pad 1, got " + progressOf(helper, a));
            helper.assertTrue(progressOf(helper, b) == 2, "B carries on to pad 1, got " + progressOf(helper, b));
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Whole-branch review MINOR-B: the three trial blocks are unbreakable by players, so a wither or the ender
    // dragon must not be able to eat them either (the chamber's trial would be soft-locked for good).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworld")
    public static void trialBlocksAreWitherAndDragonImmune(GameTestHelper helper) {
        for (var block : new net.minecraft.world.level.block.Block[] {
                FireBlocks.DRAGON_STEP_PLATE.get(), FireBlocks.RISING_PEDESTAL.get(), FireBlocks.AWAKENING_BRAZIER.get(),
                FireBlocks.DRAGON_OFFERING_ALTAR.get()}) {
            BlockState state = block.defaultBlockState();
            helper.assertTrue(state.is(net.minecraft.tags.BlockTags.WITHER_IMMUNE),
                    block + " must be in #minecraft:wither_immune");
            helper.assertTrue(state.is(net.minecraft.tags.BlockTags.DRAGON_IMMUNE),
                    block + " must be in #minecraft:dragon_immune");
        }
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    // its public API (filterBlocks / save) rather than placed: at 65x44x65 it would spill across
    // neighbouring GameTest plots of the shared 16x6x12 "empty" template.
    // ------------------------------------------------------------------
    private static final ResourceLocation CALDERA_TOWN = new ResourceLocation(AvatarBending.MODID, "caldera_town");
    /** Written by build_scripts/generate_caldera_town.py; re-run it and update this if the town changes. */
    private static final Vec3i CALDERA_TOWN_SIZE = new Vec3i(65, 44, 65);
    private static final String CALDERA_NOVICE_LOOT = "avatarbending:chests/caldera_town_novice";

    private static StructureTemplate calderaTown(GameTestHelper helper) {
        Optional<StructureTemplate> template = helper.getLevel().getStructureManager().get(CALDERA_TOWN);
        helper.assertTrue(template.isPresent(),
                "structure template " + CALDERA_TOWN + " must load from data/avatarbending/structures/caldera_town.nbt");
        return template.get();
    }

    // (a) the template resolves under the id the template pool uses, at the generated size
    @GameTest(template = "empty", batch = "fireworld")
    public static void calderaTownTemplateLoadsWithExpectedSize(GameTestHelper helper) {
        Vec3i size = calderaTown(helper).getSize();
        helper.assertTrue(size.equals(CALDERA_TOWN_SIZE),
                "caldera_town must be " + CALDERA_TOWN_SIZE + ", got " + size);
        helper.succeed();
    }

    // (b) the academy's awakening brazier, the Novice scroll chest and the framed Fire Lord
    // portrait are really in the template
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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
    @GameTest(template = "empty", batch = "fireworld")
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

    // ------------------------------------------------------------------
    // Task 7: Sun Warrior Ruins (Fire spec section 3). Like Caldera Town, the 96x29x61 template
    // is scanned through its public API (filterBlocks / save) instead of being placed: it would
    // spill across the neighbouring plots of the shared 16x6x12 "empty" template.
    // ------------------------------------------------------------------
    private static final ResourceLocation SUN_WARRIOR_RUINS = new ResourceLocation(AvatarBending.MODID, "sun_warrior_ruins");
    /** Written by build_scripts/generate_sun_warrior_ruins.py; re-run it and update this if the ruins change. */
    private static final Vec3i SUN_WARRIOR_RUINS_SIZE = new Vec3i(96, 43, 61);
    /** Template-local y of the courtyard's paving layer (GROUND_Y in the generator). */
    private static final int RUINS_GROUND_Y = 8;
    private static final String ETERNAL_FLAME_LOOT = "avatarbending:chests/eternal_flame_chamber";
    private static final String ADEPT_LOOT = "avatarbending:chests/sun_warrior_adept";

    private static StructureTemplate sunWarriorRuins(GameTestHelper helper) {
        Optional<StructureTemplate> template = helper.getLevel().getStructureManager().get(SUN_WARRIOR_RUINS);
        helper.assertTrue(template.isPresent(),
                "structure template " + SUN_WARRIOR_RUINS
                        + " must load from data/avatarbending/structures/sun_warrior_ruins.nbt");
        return template.get();
    }

    /** Every block of the template by template-local position, read back out of {@code save()}. */
    private static Map<BlockPos, BlockState> templateStates(StructureTemplate template) {
        CompoundTag saved = template.save(new CompoundTag());
        ListTag paletteTag = saved.getList("palette", Tag.TAG_COMPOUND);
        List<BlockState> palette = new ArrayList<>();
        for (int i = 0; i < paletteTag.size(); i++) {
            palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), paletteTag.getCompound(i)));
        }
        ListTag blocks = saved.getList("blocks", Tag.TAG_COMPOUND);
        Map<BlockPos, BlockState> states = new HashMap<>();
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag block = blocks.getCompound(i);
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            states.put(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)), palette.get(block.getInt("state")));
        }
        return states;
    }

    private static boolean sturdyAbove(BlockState state) {
        return state != null && state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP);
    }

    // (a) the template resolves under the id the template pool uses, at the generated size
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsTemplateLoadsWithExpectedSize(GameTestHelper helper) {
        Vec3i size = sunWarriorRuins(helper).getSize();
        helper.assertTrue(size.equals(SUN_WARRIOR_RUINS_SIZE),
                "sun_warrior_ruins must be " + SUN_WARRIOR_RUINS_SIZE + ", got " + size);
        helper.succeed();
    }

    // lane-fire: the Ran and Shaw rite's altar. Exactly one, on the bridge between the crags, FACING east
    // (Ran's cave), standing on the bridge deck, and BOTH cave points the rite's choreography flies the
    // dragons from are open air inside the caves. Red if the generator moves the altar or the caves without
    // RanShawChoreography.CAVE_ALONG / CAVE_DOWN following.
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsHoldOneDragonAltarBetweenTheTwoCaves(GameTestHelper helper) {
        Map<BlockPos, BlockState> states = templateStates(sunWarriorRuins(helper));
        List<BlockPos> altars = new ArrayList<>();
        states.forEach((pos, state) -> {
            if (state.is(FireBlocks.DRAGON_OFFERING_ALTAR.get())) altars.add(pos);
        });
        helper.assertTrue(altars.size() == 1, "exactly one dragon altar, found " + altars);
        BlockPos altar = altars.get(0);
        BlockState state = states.get(altar);
        helper.assertTrue(state.getValue(com.avatarbending.block.DragonOfferingAltarBlock.FACING) == Direction.EAST,
                "the altar faces east, toward Ran's cave");
        helper.assertTrue(sturdyAbove(states.get(altar.below())), "the altar stands on the bridge deck");
        net.minecraft.world.phys.Vec3 top = net.minecraft.world.phys.Vec3.atBottomCenterOf(altar).add(0, 1, 0);
        for (int side : new int[] {1, -1}) {
            net.minecraft.world.phys.Vec3 cave = top.add(com.avatarbending.worldgen.fire.RanShawChoreography.cave(
                    new net.minecraft.world.phys.Vec3(1, 0, 0), side));
            BlockPos at = BlockPos.containing(cave);
            BlockState there = states.get(at);
            helper.assertTrue(there != null && there.isAir(), "side " + side + ": the dragon's cave point " + at
                    + " must be open air inside a cave, was " + there);
            BlockState roof = states.get(at.above(2));
            helper.assertTrue(roof != null && !roof.isAir(), "side " + side + ": and roofed (it is a cave), above " + at);
        }
        helper.succeed();
    }

    // (b) the sunstone chamber: exactly 20 pads numbered 0..19 once each, exactly one lowered
    // pedestal, every pad inside the REAL Dancing Dragon trial's pedestal search box, all of it
    // standing on a solid floor (a pad written over the floor course would be a pit)
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsChamberSatisfiesTheDancingDragonTrial(GameTestHelper helper) {
        Map<BlockPos, BlockState> states = templateStates(sunWarriorRuins(helper));
        List<BlockPos> pads = new ArrayList<>();
        List<BlockPos> pedestals = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> e : states.entrySet()) {
            if (e.getValue().getBlock() instanceof DragonStepPlateBlock) {
                pads.add(e.getKey());
            } else if (e.getValue().getBlock() instanceof RisingPedestalBlock) {
                pedestals.add(e.getKey());
            }
        }
        helper.assertTrue(pedestals.size() == 1, "the chamber needs exactly one rising pedestal, found " + pedestals.size());
        helper.assertTrue(pads.size() == DancingDragonTrial.TOTAL_STEPS,
                "the chamber needs exactly " + DancingDragonTrial.TOTAL_STEPS + " dragon step plates, found " + pads.size());
        BlockPos pedestal = pedestals.get(0);
        helper.assertFalse(states.get(pedestal).getValue(RisingPedestalBlock.RAISED),
                "the pedestal must start lowered so the trial can raise it");
        helper.assertTrue(sturdyAbove(states.get(pedestal.below())),
                "the pedestal at " + pedestal + " must stand on a solid floor block, not air or a pit");

        BlockPos[] byStep = new BlockPos[DancingDragonTrial.TOTAL_STEPS];
        for (BlockPos pad : pads) {
            BlockState state = states.get(pad);
            int step = state.getValue(DragonStepPlateBlock.STEP);
            helper.assertTrue(byStep[step] == null, "step " + step + " appears on two pads");
            byStep[step] = pad;
            helper.assertFalse(state.getValue(DragonStepPlateBlock.POWERED), "pad " + step + " must start unpowered");
            // the production search box (DancingDragonTrial#findNearestPedestal scans exactly this)
            int dx = Math.abs(pad.getX() - pedestal.getX());
            int dy = Math.abs(pad.getY() - pedestal.getY());
            int dz = Math.abs(pad.getZ() - pedestal.getZ());
            helper.assertTrue(dx <= DancingDragonTrial.SEARCH_RADIUS && dz <= DancingDragonTrial.SEARCH_RADIUS
                            && dy <= DancingDragonTrial.SEARCH_RADIUS_Y,
                    "pad " + step + " at " + pad + " is outside the trial's pedestal search box around " + pedestal);
            helper.assertTrue(sturdyAbove(states.get(pad.below())),
                    "pad " + step + " at " + pad + " must stand on a solid floor block, found " + states.get(pad.below()));
            helper.assertTrue(states.get(pad.above()).isAir(), "pad " + step + " needs air above it");
        }
        // ring order readable: consecutive steps advance the same way round the pedestal by a
        // small angle (a scrambled numbering would jump about)
        double firstSign = 0;
        for (int i = 0; i < DancingDragonTrial.TOTAL_STEPS; i++) {
            BlockPos a = byStep[i];
            BlockPos b = byStep[(i + 1) % DancingDragonTrial.TOTAL_STEPS];
            double angleA = Math.atan2(a.getZ() - pedestal.getZ(), a.getX() - pedestal.getX());
            double angleB = Math.atan2(b.getZ() - pedestal.getZ(), b.getX() - pedestal.getX());
            double diff = angleB - angleA;
            while (diff > Math.PI) diff -= 2 * Math.PI;
            while (diff <= -Math.PI) diff += 2 * Math.PI;
            helper.assertTrue(Math.abs(diff) < Math.toRadians(45),
                    "steps " + i + " and " + (i + 1) % DancingDragonTrial.TOTAL_STEPS + " are not neighbours on the ring");
            if (i == 0) firstSign = Math.signum(diff);
            helper.assertTrue(Math.signum(diff) == firstSign, "the pad numbering must run one way round the ring");
        }
        helper.succeed();
    }

    /**
     * Copies the REAL chamber out of the ruins template (the 20 dragon step plates with the STEP
     * each carries, and the one rising pedestal), translated so the pedestal sits at
     * {@link #CHAMBER_PEDESTAL}, onto a stone floor in the test plot. The ring is radius 6 (13 wide
     * each way) and the plot is 16 x 12, so the southernmost pad row overhangs the plot by one
     * block into the gap between test plots; every position is asserted to land within that
     * single block. Returns the copied pads in RING order (index i = the pad the template numbers
     * i), whatever STEP is written on them; if {@code swapA}/{@code swapB} are given (>= 0), those
     * two pads' STEP values are exchanged in the copy (a deliberately broken layout).
     */
    private static BlockPos[] copyRealChamber(GameTestHelper helper, int swapA, int swapB) {
        StructureTemplate ruins = sunWarriorRuins(helper);
        StructurePlaceSettings identity = new StructurePlaceSettings();
        List<StructureTemplate.StructureBlockInfo> pedestals =
                ruins.filterBlocks(BlockPos.ZERO, identity, FireBlocks.RISING_PEDESTAL.get());
        List<StructureTemplate.StructureBlockInfo> plates =
                ruins.filterBlocks(BlockPos.ZERO, identity, FireBlocks.DRAGON_STEP_PLATE.get());
        helper.assertTrue(pedestals.size() == 1, "the chamber needs exactly one pedestal, found " + pedestals.size());
        helper.assertTrue(plates.size() == DancingDragonTrial.TOTAL_STEPS,
                "the chamber needs exactly " + DancingDragonTrial.TOTAL_STEPS + " pads, found " + plates.size());
        BlockPos shift = CHAMBER_PEDESTAL.subtract(pedestals.get(0).pos());

        BlockPos[] ring = new BlockPos[DancingDragonTrial.TOTAL_STEPS];
        BlockState[] states = new BlockState[DancingDragonTrial.TOTAL_STEPS];
        for (StructureTemplate.StructureBlockInfo plate : plates) {
            int step = plate.state().getValue(DragonStepPlateBlock.STEP);
            helper.assertTrue(ring[step] == null, "step " + step + " appears on two pads");
            ring[step] = plate.pos().offset(shift);
            states[step] = plate.state();
        }
        if (swapA >= 0) {
            int a = states[swapA].getValue(DragonStepPlateBlock.STEP);
            int b = states[swapB].getValue(DragonStepPlateBlock.STEP);
            states[swapA] = states[swapA].setValue(DragonStepPlateBlock.STEP, b);
            states[swapB] = states[swapB].setValue(DragonStepPlateBlock.STEP, a);
        }

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 12; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        for (BlockPos pos : ring) {
            helper.assertTrue(pos.getX() >= 0 && pos.getX() < 16 && pos.getZ() >= -1 && pos.getZ() <= 12
                            && pos.getY() == CHAMBER_PEDESTAL.getY(),
                    "copied pad " + pos + " does not fit the plot (+1 block of overhang in z)");
            helper.setBlock(pos.below(), Blocks.STONE);
        }
        helper.setBlock(CHAMBER_PEDESTAL, pedestals.get(0).state());
        for (int i = 0; i < ring.length; i++) {
            helper.setBlock(ring[i], states[i]);
        }
        return ring;
    }

    /** Walks a firebender over the ring pads in ring order through the real DragonStepPlateBlock path. */
    private static ServerPlayer walkTheRing(GameTestHelper helper, BlockPos[] ring) {
        ServerPlayer player = benderPlayer(helper, Element.FIRE);
        for (BlockPos pad : ring) {
            BlockPos abs = helper.absolutePos(pad);
            player.moveTo(abs.getX() + 0.5, abs.getY() + 0.1, abs.getZ() + 0.5, 0f, 0f);
            player.move(MoverType.SELF, new Vec3(0.0, -0.1, 0.0));
        }
        return player;
    }

    // (b, behaviour) M1: the committed pad layout is solvable by the REAL code. The chamber's
    // pads and pedestal are copied out of the real template and a firebender steps on them in
    // the template's own ring order; the real DragonStepPlateBlock -> DancingDragonTrial.onStep
    // must raise the pedestal, grant the sunstone and make a Master.
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsChamberCopiedFromTheTemplateIsSolvedByTheRealTrial(GameTestHelper helper) {
        BlockPos[] ring = copyRealChamber(helper, -1, -1);
        ServerPlayer player = walkTheRing(helper, ring);
        helper.assertBlockProperty(CHAMBER_PEDESTAL, RisingPedestalBlock.RAISED, true);
        helper.assertTrue(sunstones(player) == 1, "the committed chamber must grant exactly one Sunstone, got " + sunstones(player));
        helper.assertTrue(tierOf(player) == MasteryTier.MASTER,
                "the committed chamber must make a firebender a Master, got " + tierOf(player));
        helper.succeed();
    }

    // (b, negative control) the same harness with two pad numbers exchanged must FAIL the trial,
    // so the test above is not vacuous: it can only pass for a correctly numbered layout.
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsChamberWithTwoPadsSwappedIsNotSolved(GameTestHelper helper) {
        BlockPos[] ring = copyRealChamber(helper, 7, 12);
        ServerPlayer player = walkTheRing(helper, ring);
        helper.assertBlockProperty(CHAMBER_PEDESTAL, RisingPedestalBlock.RAISED, false);
        helper.assertTrue(sunstones(player) == 0, "a mis-numbered chamber must not grant a Sunstone");
        helper.assertTrue(tierOf(player) == MasteryTier.NOVICE, "a mis-numbered chamber must not grant Master, got " + tierOf(player));
        helper.succeed();
    }

    // (c) both chests roll the right loot table id and the Eternal Flame table really yields the
    // Eternal Flame (loot_tables/ is PLURAL in 1.20.1; a table filed under loot_table/ is silently
    // an empty table, which is exactly what the run below would expose)
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsChestsRollTheirTablesAndTheFlameTableYieldsTheFlame(GameTestHelper helper) {
        StructureTemplate ruins = sunWarriorRuins(helper);
        StructurePlaceSettings identity = new StructurePlaceSettings();
        List<StructureTemplate.StructureBlockInfo> chests = ruins.filterBlocks(BlockPos.ZERO, identity, Blocks.CHEST);
        helper.assertTrue(chests.size() == 2,
                "the ruins hold exactly two chests (flame chamber, sunstone chamber), found " + chests.size());
        boolean sawFlame = false;
        boolean sawAdept = false;
        for (StructureTemplate.StructureBlockInfo chest : chests) {
            String loot = chest.nbt() == null ? null : chest.nbt().getString("LootTable");
            if (ETERNAL_FLAME_LOOT.equals(loot)) {
                sawFlame = true;
                helper.assertTrue(chest.pos().getY() > RUINS_GROUND_Y + 4,
                        "the Eternal Flame chest belongs atop the pyramid, found at " + chest.pos());
            } else if (ADEPT_LOOT.equals(loot)) {
                sawAdept = true;
                helper.assertTrue(chest.pos().getY() < RUINS_GROUND_Y,
                        "the Adept scroll chest belongs in the buried sunstone chamber, found at " + chest.pos());
            } else {
                helper.fail("chest at " + chest.pos() + " rolls an unexpected table: " + loot);
            }
        }
        helper.assertTrue(sawFlame && sawAdept, "need one chest per table (flame chamber, sunstone chamber)");

        // run the real loot table through the server's LootDataManager
        var level = helper.getLevel();
        LootTable table = level.getServer().getLootData().getLootTable(new ResourceLocation(ETERNAL_FLAME_LOOT));
        List<ItemStack> rolled = table.getRandomItems(
                new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                        .create(LootContextParamSets.CHEST));
        boolean flame = false;
        for (ItemStack stack : rolled) {
            flame |= stack.is(FireItems.ETERNAL_FLAME.get());
        }
        helper.assertTrue(flame, ETERNAL_FLAME_LOOT + " must load from data/avatarbending/loot_tables/chests/ and "
                + "roll avatarbending:eternal_flame, rolled " + rolled);
        helper.succeed();
    }

    // (d) the glue-geyser trap is real redstone: two hooks facing each other on solid blocks with
    // an armed tripwire between them, and a dispenser of lingering slowness touching a hook (a
    // powered hook gives weak power 15 to every neighbouring component)
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsGlueGeyserTrapIsWired(GameTestHelper helper) {
        StructureTemplate ruins = sunWarriorRuins(helper);
        StructurePlaceSettings identity = new StructurePlaceSettings();
        Map<BlockPos, BlockState> states = templateStates(ruins);

        List<StructureTemplate.StructureBlockInfo> hooks = ruins.filterBlocks(BlockPos.ZERO, identity, Blocks.TRIPWIRE_HOOK);
        helper.assertTrue(hooks.size() == 2, "the one trap needs exactly two tripwire hooks, found " + hooks.size());
        StructureTemplate.StructureBlockInfo a = hooks.get(0);
        StructureTemplate.StructureBlockInfo b = hooks.get(1);
        Direction facing = a.state().getValue(TripWireHookBlock.FACING);
        helper.assertTrue(facing.getAxis().isHorizontal(), "hooks face a horizontal direction");
        helper.assertTrue(b.state().getValue(TripWireHookBlock.FACING) == facing.getOpposite(),
                "the two hooks must face each other");
        for (StructureTemplate.StructureBlockInfo hook : hooks) {
            Direction f = hook.state().getValue(TripWireHookBlock.FACING);
            helper.assertTrue(hook.state().getValue(TripWireHookBlock.ATTACHED), "hook " + hook.pos() + " must be attached");
            helper.assertFalse(hook.state().getValue(TripWireHookBlock.POWERED), "hook " + hook.pos() + " must start unpowered");
            BlockState support = states.get(hook.pos().relative(f.getOpposite()));
            helper.assertTrue(support != null && support.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, f),
                    "hook " + hook.pos() + " must sit on a solid block behind it");
        }
        // string: starting at hook a and walking along its facing, only armed tripwire until hook b
        BlockPos cursor = a.pos().relative(facing);
        int strung = 0;
        while (!cursor.equals(b.pos())) {
            BlockState wire = states.get(cursor);
            helper.assertTrue(wire != null && wire.is(Blocks.TRIPWIRE),
                    "the cell " + cursor + " between the hooks must be tripwire, found " + wire);
            helper.assertFalse(wire.getValue(TripWireBlock.DISARMED), "tripwire at " + cursor + " must not be disarmed");
            helper.assertTrue(wire.getValue(TripWireBlock.ATTACHED), "tripwire at " + cursor + " must be attached");
            helper.assertFalse(wire.getValue(TripWireBlock.POWERED), "tripwire at " + cursor + " must start unpowered");
            strung++;
            helper.assertTrue(strung <= 8, "the hooks are not in line");
            cursor = cursor.relative(facing);
        }
        helper.assertTrue(strung >= 3, "the string must span the corridor (>= 3 cells), spans " + strung);

        List<StructureTemplate.StructureBlockInfo> dispensers = ruins.filterBlocks(BlockPos.ZERO, identity, Blocks.DISPENSER);
        helper.assertTrue(dispensers.size() == 1, "exactly one dispenser, found " + dispensers.size());
        StructureTemplate.StructureBlockInfo dispenser = dispensers.get(0);
        boolean touchesHook = false;
        for (StructureTemplate.StructureBlockInfo hook : hooks) {
            touchesHook |= hook.pos().distManhattan(dispenser.pos()) == 1;
        }
        helper.assertTrue(touchesHook, "the dispenser at " + dispenser.pos() + " must touch a hook to be powered by it");
        BlockState front = states.get(dispenser.pos().relative(dispenser.state().getValue(DispenserBlock.FACING)));
        helper.assertTrue(front != null && (front.isAir() || front.is(Blocks.TRIPWIRE)),
                "the dispenser must fire into open corridor, front is " + front);
        helper.assertTrue(dispenserPotionCount(dispenser.nbt()) > 0,
                "the dispenser must hold lingering slowness potions: " + dispenser.nbt());
        helper.succeed();
    }

    /** Lingering potions of slowness in a dispenser's block-entity data (0 when the item is wrong). */
    private static int dispenserPotionCount(CompoundTag nbt) {
        int count = 0;
        if (nbt == null) return 0;
        ListTag items = nbt.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag item = items.getCompound(i);
            if (item.getString("id").equals("minecraft:lingering_potion")
                    && item.getCompound("tag").getString("Potion").equals("minecraft:slowness")) {
                count += item.getByte("Count");
            }
        }
        return count;
    }

    // (d, behaviour) copy just the trap's blocks out of the template into the test level and let
    // a pig stand in the string: before it arrives nothing fires, afterwards the dispenser has
    // spent a lingering potion. Entities are what trip a tripwire (TripWireBlock#checkPressed
    // reads level.getEntities, so a mock Player that is not in the level cannot be used here).
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsGlueGeyserFiresWhenSomethingCrossesTheTripwire(GameTestHelper helper) {
        StructureTemplate ruins = sunWarriorRuins(helper);
        StructurePlaceSettings identity = new StructurePlaceSettings();
        List<StructureTemplate.StructureBlockInfo> trap = new ArrayList<>();
        trap.addAll(ruins.filterBlocks(BlockPos.ZERO, identity, Blocks.TRIPWIRE_HOOK));
        trap.addAll(ruins.filterBlocks(BlockPos.ZERO, identity, Blocks.TRIPWIRE));
        trap.addAll(ruins.filterBlocks(BlockPos.ZERO, identity, Blocks.DISPENSER));
        helper.assertTrue(trap.size() == 6, "the trap is 2 hooks + 3 wires + 1 dispenser, found " + trap.size() + " blocks");

        BlockPos min = trap.get(0).pos();
        for (StructureTemplate.StructureBlockInfo info : trap) {
            min = new BlockPos(Math.min(min.getX(), info.pos().getX()), Math.min(min.getY(), info.pos().getY()),
                    Math.min(min.getZ(), info.pos().getZ()));
        }
        Vec3i shift = new BlockPos(3, 1, 3).subtract(min);
        sealPlot(helper);
        for (int x = 0; x < 10; x++) {
            for (int z = 0; z < 10; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        for (StructureTemplate.StructureBlockInfo info : trap) {
            if (info.state().is(Blocks.TRIPWIRE_HOOK)) {
                // the solid wall block the real hook is mounted on
                helper.setBlock(info.pos().offset(shift).relative(info.state().getValue(TripWireHookBlock.FACING).getOpposite()),
                        Blocks.STONE);
            }
        }
        BlockPos dispenserRel = null;
        List<BlockPos> wires = new ArrayList<>();
        for (StructureTemplate.StructureBlockInfo info : trap) {
            BlockPos rel = info.pos().offset(shift);
            helper.setBlock(rel, info.state());
            if (info.state().is(Blocks.TRIPWIRE)) {
                wires.add(rel);
            } else if (info.state().is(Blocks.DISPENSER)) {
                dispenserRel = rel;
                helper.getBlockEntity(rel).load(info.nbt().copy());
            }
        }
        final BlockPos dispenser = dispenserRel;
        final int before = dispenserItemCount(helper, dispenser);
        helper.assertTrue(before > 0, "the copied dispenser must hold potions");
        final BlockPos middle = wires.get(wires.size() / 2);

        helper.runAfterDelay(10, () -> {
            helper.assertTrue(dispenserItemCount(helper, dispenser) == before,
                    "the dispenser must not fire before anything crosses the tripwire");
            helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5));
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(dispenserItemCount(helper, dispenser) < before,
                    "the dispenser must have thrown a potion once a pig stood in the tripwire");
            helper.succeed();
        });
    }

    /**
     * Roots out the flake in the trap test (it failed "the dispenser must not fire before anything crosses the
     * tripwire" in most full runs). A tripwire is pressed by ANY entity in its cell, and the test world is not
     * empty: its chunks come with wandering animals (pigs) and the batch's other plots share it, so a stray pig
     * stood in the string at tick 0 (the diagnosis log showed the wire pressed at tick 1 and the dispenser's
     * potion thrown at tick 5, before the test's own pig existed) or walked in during the ten-tick wait. The fix
     * is isolation, not a retry: remove every non-player entity inside this test's 16 x 6 x 12 plot and wall the
     * plot in (stone perimeter and roof; the caller builds the floor), in the same tick, so nothing can enter
     * afterwards. The dispenser's own lingering potion also bursts on the wall instead of flying out into the
     * neighbouring plots.
     */
    private static void sealPlot(GameTestHelper helper) {
        Vec3 lo = helper.absoluteVec(Vec3.ZERO);
        net.minecraft.world.phys.AABB plot = new net.minecraft.world.phys.AABB(lo, lo.add(16, 6, 12));
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, plot.inflate(1.0),
                e -> !(e instanceof Player)).forEach(net.minecraft.world.entity.Entity::discard);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 12; z++) {
                for (int y = 1; y < 6; y++) {
                    boolean shell = x == 0 || x == 15 || z == 0 || z == 11 || y == 5;
                    if (shell) helper.setBlock(x, y, z, Blocks.STONE);
                }
            }
        }
    }

    private static int dispenserItemCount(GameTestHelper helper, BlockPos rel) {
        DispenserBlockEntity dispenser = (DispenserBlockEntity) helper.getBlockEntity(rel);
        int count = 0;
        for (int i = 0; i < dispenser.getContainerSize(); i++) {
            count += dispenser.getItem(i).getCount();
        }
        return count;
    }

    // (e) the datapack registers the structure, its set and its pool, and the biome tag is the
    // badlands family only; the structure set is the rare 64/24 spread (R25)
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsIsRegisteredInWorldgenRegistries(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE).containsKey(SUN_WARRIOR_RUINS),
                "Registries.STRUCTURE must contain " + SUN_WARRIOR_RUINS);
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(SUN_WARRIOR_RUINS),
                "Registries.STRUCTURE_SET must contain " + SUN_WARRIOR_RUINS);
        helper.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL).containsKey(SUN_WARRIOR_RUINS),
                "Registries.TEMPLATE_POOL must contain " + SUN_WARRIOR_RUINS);

        Structure ruins = access.registryOrThrow(Registries.STRUCTURE).get(SUN_WARRIOR_RUINS);
        var biomes = access.registryOrThrow(Registries.BIOME);
        helper.assertTrue(ruins.biomes().contains(biomes.getHolderOrThrow(Biomes.BADLANDS)),
                "sun_warrior_ruins' biome tag must include minecraft:badlands");
        helper.assertTrue(ruins.biomes().contains(biomes.getHolderOrThrow(Biomes.ERODED_BADLANDS)),
                "sun_warrior_ruins' biome tag must include minecraft:eroded_badlands");
        helper.assertFalse(ruins.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)),
                "sun_warrior_ruins must not generate in minecraft:plains");

        StructureSet set = access.registryOrThrow(Registries.STRUCTURE_SET).get(SUN_WARRIOR_RUINS);
        helper.assertTrue(set.placement() instanceof RandomSpreadStructurePlacement,
                "sun_warrior_ruins must use random_spread placement");
        RandomSpreadStructurePlacement spread = (RandomSpreadStructurePlacement) set.placement();
        helper.assertTrue(spread.spacing() == 64 && spread.separation() == 24,
                "sun_warrior_ruins is the rare 64/24 spread (R25), got " + spread.spacing() + "/" + spread.separation());
        helper.succeed();
    }

    // (f) Where the courtyard really ends up. Runs the REAL jigsaw start (JigsawStructure ->
    // JigsawPlacement, including getGroundLevelDelta() and the heightmap projection) against the
    // test world's chunk generator and checks that the courtyard's paving layer (template y=8)
    // lands exactly on the top solid block of the sampled surface: the first free height minus
    // one. Nothing about start_height is recalled from memory; this fails if it is wrong.
    @GameTest(template = "empty", batch = "fireworld")
    public static void sunWarriorRuinsCourtyardLandsAtGrade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var access = level.registryAccess();
        Structure ruins = access.registryOrThrow(Registries.STRUCTURE).get(SUN_WARRIOR_RUINS);
        helper.assertTrue(ruins != null, "Registries.STRUCTURE must contain " + SUN_WARRIOR_RUINS);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState randomState = level.getChunkSource().randomState();
        StructureStart start = ruins.generate(access, generator, generator.getBiomeSource(), randomState,
                level.getStructureManager(), level.getSeed(), new ChunkPos(2000, 2000), 0, level, biome -> true);
        helper.assertTrue(start.isValid(), "the jigsaw start produced no pieces (template or pool missing?)");
        // The start's own getBoundingBox() is inflated by 12 for beard terrain adaptation (beard_box, R25)
        // (Structure#adjustBoundingBox); the piece's box is the template's real footprint.
        helper.assertTrue(start.getPieces().size() == 1, "one template piece expected, got " + start.getPieces().size());
        BoundingBox box = start.getPieces().get(0).getBoundingBox();
        int centreX = (box.minX() + box.maxX()) / 2;
        int centreZ = (box.minZ() + box.maxZ()) / 2;
        int firstFree = generator.getFirstFreeHeight(centreX, centreZ, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
        int courtyardLayer = box.minY() + RUINS_GROUND_Y;
        helper.assertTrue(courtyardLayer == firstFree - 1,
                "the courtyard paving layer (template y=" + RUINS_GROUND_Y + ") is at world y=" + courtyardLayer
                        + " but the surface's top solid block is y=" + (firstFree - 1)
                        + " (template y=0 at " + box.minY() + "): start_height is wrong");
        helper.assertTrue(box.getXSpan() == SUN_WARRIOR_RUINS_SIZE.getX() || box.getXSpan() == SUN_WARRIOR_RUINS_SIZE.getZ(),
                "the placed piece must span the template's footprint, spans " + box.getXSpan() + "x" + box.getZSpan());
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
