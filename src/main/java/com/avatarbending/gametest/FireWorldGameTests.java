package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.DragonStepPlateBlock;
import com.avatarbending.core.EternalFlameTemperature;
import com.avatarbending.item.EternalFlameItem;
import com.avatarbending.registry.FireBlocks;
import com.avatarbending.registry.FireItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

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
