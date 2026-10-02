package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newDetachedServerPlayer;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Plan 1D task F2: headless checks of {@link FireWorldEdit}, the shared vetoable block-edit
 * primitive every fire ability copies (master spec 5.4, Amendment 3, ruling R-FWE). Same
 * "empty" template and helpers as {@link AbilityGameTestSupport}.
 *
 * <p>Event listeners are global to the Forge bus, so every listening test registers its
 * listener, runs its edits synchronously, and unregisters in {@code finally}; each listener
 * also filters on the test's own absolute positions, so another GameTest running in the same
 * batch can never be observed or vetoed by it.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireWorldEditGameTests {

    private FireWorldEditGameTests() {}

    // ------------------------------------------------------------------
    // 1. The place event sees the real placed block (set BEFORE post), and the real hit face.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void placeEventSeesTheRealBlock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(4, 1, 4, Blocks.OAK_PLANKS);
        BlockPos target = helper.absolutePos(new BlockPos(4, 2, 4));

        List<BlockState> placed = new ArrayList<>();
        List<BlockState> against = new ArrayList<>();
        Consumer<BlockEvent.EntityPlaceEvent> listener = e -> {
            if (e.getPos().equals(target)) {
                placed.add(e.getPlacedBlock());
                against.add(e.getPlacedAgainst());
            }
        };
        boolean ignited;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                BlockEvent.EntityPlaceEvent.class, listener);
        try {
            ignited = FireWorldEdit.ignite(level, actor, target, Direction.UP, new BlockEditBudget(1));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }

        helper.assertTrue(ignited, "ignite on air above planks must succeed");
        helper.assertTrue(placed.size() == 1, "exactly one place event must be posted, got " + placed.size());
        helper.assertTrue(placed.get(0).is(Blocks.FIRE),
                "the place event must report the fire that was placed, not " + placed.get(0)
                        + " (set the block BEFORE posting the event - Amendment 3)");
        helper.assertTrue(against.get(0).is(Blocks.OAK_PLANKS),
                "placedAgainst must be the block behind the real hit face, got " + against.get(0));
        helper.assertTrue(level.getBlockState(target).is(Blocks.FIRE), "the fire must stay placed");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 2. A vetoed place event restores the original block and returns false.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void vetoedPlaceRestoresTheOriginalBlock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(3, 1, 3, Blocks.OAK_PLANKS);
        helper.setBlock(6, 1, 3, Blocks.SAND);
        BlockPos firePos = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockPos sandPos = helper.absolutePos(new BlockPos(6, 1, 3));
        Set<BlockPos> mine = Set.of(firePos, sandPos);

        List<BlockPos> vetoed = new ArrayList<>();
        Consumer<BlockEvent.EntityPlaceEvent> listener = e -> {
            if (mine.contains(e.getPos())) {
                vetoed.add(e.getPos().immutable());
                e.setCanceled(true);
            }
        };
        boolean ignited;
        boolean smelted;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                BlockEvent.EntityPlaceEvent.class, listener);
        try {
            BlockEditBudget budget = new BlockEditBudget(4);
            ignited = FireWorldEdit.ignite(level, actor, firePos, Direction.UP, budget);
            smelted = FireWorldEdit.heatTransform(level, actor, sandPos, Direction.UP, budget);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }

        helper.assertTrue(vetoed.size() == 2, "both edits must have posted a place event, got " + vetoed);
        helper.assertFalse(ignited, "a vetoed ignite must return false");
        helper.assertFalse(smelted, "a vetoed heatTransform must return false");
        helper.assertTrue(level.getBlockState(firePos).isAir(),
                "a vetoed ignite must restore the air, got " + level.getBlockState(firePos));
        helper.assertTrue(level.getBlockState(sandPos).is(Blocks.SAND),
                "a vetoed heatTransform must restore the sand, got " + level.getBlockState(sandPos));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 3. A cancelled BreakEvent leaves the block in place.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void vetoedBreakLeavesTheBlock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(3, 1, 3, Blocks.SNOW_BLOCK);
        helper.setBlock(6, 1, 3, persistentLeaves());
        BlockPos snowPos = helper.absolutePos(new BlockPos(3, 1, 3));
        BlockPos leavesPos = helper.absolutePos(new BlockPos(6, 1, 3));
        Set<BlockPos> mine = Set.of(snowPos, leavesPos);

        List<BlockPos> vetoed = new ArrayList<>();
        Consumer<BlockEvent.BreakEvent> listener = e -> {
            if (mine.contains(e.getPos())) {
                vetoed.add(e.getPos().immutable());
                e.setCanceled(true);
            }
        };
        boolean snowRemoved;
        boolean leavesBurnt;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                BlockEvent.BreakEvent.class, listener);
        try {
            BlockEditBudget budget = new BlockEditBudget(4);
            snowRemoved = FireWorldEdit.removeSnow(level, actor, snowPos, Direction.UP, budget);
            leavesBurnt = FireWorldEdit.burnAway(level, actor, leavesPos, Direction.UP, budget);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }

        helper.assertTrue(vetoed.size() == 2, "both edits must have posted a BreakEvent, got " + vetoed);
        helper.assertFalse(snowRemoved, "a vetoed removeSnow must return false");
        helper.assertFalse(leavesBurnt, "a vetoed burnAway must return false");
        helper.assertTrue(level.getBlockState(snowPos).is(Blocks.SNOW_BLOCK),
                "a vetoed removeSnow must leave the snow, got " + level.getBlockState(snowPos));
        helper.assertTrue(level.getBlockState(leavesPos).is(Blocks.OAK_LEAVES),
                "a vetoed burnAway must leave the leaves, got " + level.getBlockState(leavesPos));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 4. Hit face on a +X wall: Fire Fists (through FireWorldEdit) lights the near side.
    //    The +Z and +Y cases are FireFistsGameTests 6c/6d; this adds the +X axis the original
    //    downward-only test never covered.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void fireFistsIgnitesNearSideOfPositiveXWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(6, 1, 3, Blocks.OAK_PLANKS);
        helper.setBlock(6, 2, 3, Blocks.OAK_PLANKS);

        // yaw -90 = looking east, along +X. Eye height at relY=1 clips the upper wall block.
        ServerPlayer caster = spawnCaster(helper, 2, 1, 3, -90f, 0f);
        boolean cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 0f);

        helper.assertTrue(cast, "setup: the cast must be accepted");
        // The fireball flies there over a couple of ticks (Plan 1D T1+FFP).
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(5, 2, 3)).is(Blocks.FIRE),
                    "casting at a wall along +X must ignite the air on the wall's near (west) face, got "
                            + helper.getBlockState(new BlockPos(5, 2, 3)));
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 2, 3)).is(Blocks.OAK_PLANKS),
                    "the wall block itself must be untouched");
        });
    }

    // ------------------------------------------------------------------
    // 5. A budget of N allows exactly N edits.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void budgetAllowsExactlyNEdits(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        int n = 3;
        int sandCount = 6;
        for (int x = 1; x <= sandCount; x++) helper.setBlock(x, 1, 3, Blocks.SAND);

        BlockEditBudget budget = new BlockEditBudget(n);
        int succeeded = 0;
        for (int x = 1; x <= sandCount; x++) {
            if (FireWorldEdit.heatTransform(level, actor, helper.absolutePos(new BlockPos(x, 1, 3)),
                    Direction.UP, budget)) {
                succeeded++;
            }
        }
        int glass = 0;
        for (int x = 1; x <= sandCount; x++) {
            if (helper.getBlockState(new BlockPos(x, 1, 3)).is(Blocks.GLASS)) glass++;
        }

        helper.assertTrue(succeeded == n, "a budget of " + n + " must allow exactly " + n
                + " edits, got " + succeeded);
        helper.assertTrue(glass == n, "exactly " + n + " sand blocks must have turned to glass, got " + glass);
        helper.assertTrue(budget.exhausted() && budget.spent() == n,
                "the budget must be exhausted at " + n + ", spent " + budget.spent());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 6. Block entities (and the unbendable list) are never edited.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void blockEntityAndUnbendableBlocksAreNeverEdited(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(3, 1, 3, Blocks.CHEST);
        BlockPos chestPos = helper.absolutePos(new BlockPos(3, 1, 3));
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
        helper.assertTrue(chest != null, "setup: the chest must have a block entity");
        chest.setItem(0, new ItemStack(Items.DIAMOND, 5));

        helper.assertFalse(FireWorldEdit.canEdit(level, chestPos),
                "a block with a block entity (chest) must never be editable");
        BlockEditBudget budget = new BlockEditBudget(16);
        boolean any = FireWorldEdit.ignite(level, actor, chestPos, Direction.UP, budget)
                | FireWorldEdit.meltIce(level, actor, chestPos, Direction.UP, budget)
                | FireWorldEdit.removeSnow(level, actor, chestPos, Direction.UP, budget)
                | FireWorldEdit.burnAway(level, actor, chestPos, Direction.UP, budget)
                | FireWorldEdit.lightIfLightable(level, actor, chestPos, Direction.UP, budget)
                | FireWorldEdit.heatTransform(level, actor, chestPos, Direction.UP, budget);
        helper.assertFalse(any, "no fire edit may succeed on a chest");
        helper.assertTrue(level.getBlockState(chestPos).is(Blocks.CHEST), "the chest must still be there");
        ChestBlockEntity after = (ChestBlockEntity) level.getBlockEntity(chestPos);
        helper.assertTrue(after != null && after.getItem(0).is(Items.DIAMOND)
                        && after.getItem(0).getCount() == 5,
                "the chest's contents must be intact");

        Block[] unbendable = {Blocks.BEDROCK, Blocks.OBSIDIAN, Blocks.REINFORCED_DEEPSLATE,
                Blocks.END_PORTAL_FRAME, Blocks.SPAWNER, Blocks.COMMAND_BLOCK, Blocks.NETHERITE_BLOCK};
        for (int i = 0; i < unbendable.length; i++) {
            BlockPos rel = new BlockPos(1 + i, 1, 7);
            helper.setBlock(rel, unbendable[i]);
            helper.assertFalse(FireWorldEdit.canEdit(level, helper.absolutePos(rel)),
                    unbendable[i] + " is on master spec 5.4's unbendable list");
        }
        helper.setBlock(10, 1, 7, Blocks.COBBLESTONE);
        helper.assertTrue(FireWorldEdit.canEdit(level, helper.absolutePos(new BlockPos(10, 1, 7))),
                "control: ordinary cobblestone must be editable");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 7. Burning plants away drops nothing.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void burnAwayAndRemoveSnowDropNoItems(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);

        helper.setBlock(2, 1, 3, persistentLeaves());
        helper.setBlock(4, 0, 3, Blocks.DIRT);
        helper.setBlock(4, 1, 3, Blocks.GRASS);
        helper.setBlock(6, 0, 3, Blocks.DIRT);
        helper.setBlock(6, 1, 3, Blocks.TALL_GRASS.defaultBlockState()
                .setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(6, 2, 3, Blocks.TALL_GRASS.defaultBlockState()
                .setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(8, 0, 3, Blocks.FARMLAND);
        helper.setBlock(8, 1, 3, Blocks.WHEAT);
        helper.setBlock(10, 1, 3, Blocks.SNOW_BLOCK);

        BlockEditBudget budget = new BlockEditBudget(8);
        int burnt = 0;
        for (int x : new int[] {2, 4, 6, 8}) {
            if (FireWorldEdit.burnAway(level, actor, helper.absolutePos(new BlockPos(x, 1, 3)),
                    Direction.UP, budget)) {
                burnt++;
            }
        }
        boolean snow = FireWorldEdit.removeSnow(level, actor,
                helper.absolutePos(new BlockPos(10, 1, 3)), Direction.UP, budget);

        helper.assertTrue(burnt == 4, "leaves, grass, tall grass and wheat must all burn away, got " + burnt);
        helper.assertTrue(snow, "the snow block must be removed");
        for (int x : new int[] {2, 4, 6, 8, 10}) {
            helper.assertTrue(helper.getBlockState(new BlockPos(x, 1, 3)).isAir(),
                    "position x=" + x + " must be air, got " + helper.getBlockState(new BlockPos(x, 1, 3)));
        }
        assertNoItems(helper, "immediately after the edits");
        // Neighbour-driven pops (the tall grass's upper half) and any delayed drop would show
        // up within a few ticks.
        helper.runAfterDelay(5, () -> {
            assertNoItems(helper, "5 ticks after the edits");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // 8. Heat control smelts in place, ice melts, candles light.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void heatTransformMeltIceAndLightCandle(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(1, 1, 3, Blocks.SAND);
        helper.setBlock(3, 1, 3, Blocks.RED_SAND);
        helper.setBlock(5, 1, 3, Blocks.COBBLESTONE);
        helper.setBlock(7, 1, 3, Blocks.CLAY);
        helper.setBlock(9, 1, 3, Blocks.ICE);
        helper.setBlock(11, 1, 3, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, false));
        helper.setBlock(13, 1, 3, Blocks.STONE_BRICKS);

        BlockEditBudget budget = new BlockEditBudget(16);
        boolean sand = FireWorldEdit.heatTransform(level, actor, abs(helper, 1), Direction.UP, budget);
        boolean redSand = FireWorldEdit.heatTransform(level, actor, abs(helper, 3), Direction.UP, budget);
        boolean cobble = FireWorldEdit.heatTransform(level, actor, abs(helper, 5), Direction.UP, budget);
        boolean clay = FireWorldEdit.heatTransform(level, actor, abs(helper, 7), Direction.UP, budget);
        boolean ice = FireWorldEdit.meltIce(level, actor, abs(helper, 9), Direction.UP, budget);
        boolean candle = FireWorldEdit.lightIfLightable(level, actor, abs(helper, 11), Direction.UP, budget);
        boolean bricks = FireWorldEdit.heatTransform(level, actor, abs(helper, 13), Direction.UP, budget);

        helper.assertTrue(sand && helper.getBlockState(new BlockPos(1, 1, 3)).is(Blocks.GLASS),
                "sand must smelt to glass");
        helper.assertTrue(redSand && helper.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.GLASS),
                "red sand must smelt to glass");
        helper.assertTrue(cobble && helper.getBlockState(new BlockPos(5, 1, 3)).is(Blocks.STONE),
                "cobblestone must smelt to stone");
        helper.assertTrue(clay && helper.getBlockState(new BlockPos(7, 1, 3)).is(Blocks.TERRACOTTA),
                "clay must smelt to terracotta");
        helper.assertTrue(ice && helper.getBlockState(new BlockPos(9, 1, 3)).is(Blocks.WATER),
                "ice must melt to water, got " + helper.getBlockState(new BlockPos(9, 1, 3)));
        BlockState candleState = helper.getBlockState(new BlockPos(11, 1, 3));
        helper.assertTrue(candle && candleState.is(Blocks.CANDLE) && candleState.getValue(CandleBlock.LIT),
                "an unlit candle must be lit, got " + candleState);
        helper.assertFalse(bricks, "control: stone bricks have no smelted form in the table");
        helper.assertTrue(helper.getBlockState(new BlockPos(13, 1, 3)).is(Blocks.STONE_BRICKS),
                "control: stone bricks must be untouched");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 9. R-NODROP: a torch standing on removed snow breaks, but drops nothing.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void removeSnowUnderATorchDropsNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(3, 1, 3, Blocks.SNOW_BLOCK);
        helper.setBlock(3, 2, 3, Blocks.TORCH);

        boolean removed = FireWorldEdit.removeSnow(level, actor,
                helper.absolutePos(new BlockPos(3, 1, 3)), Direction.UP, new BlockEditBudget(1));

        helper.assertTrue(removed, "the snow block must be removed");
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 3)).isAir(), "snow must be gone");
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 3)).isAir(),
                "the unsupported torch breaks (a real, permanent world change)");
        assertNoItems(helper, "after removing snow under a torch");
        helper.runAfterDelay(5, () -> {
            assertNoItems(helper, "5 ticks after removing snow under a torch");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // 10. R-NODROP: burning the UPPER half of tall grass clears both halves, drops nothing.
    //     NOTE: this one cannot be driven red by removing the suppression. In 1.20.1 the
    //     tall_grass loot table gates each half's pool on a location_check that the OTHER
    //     half is still present, so a half destroyed by the neighbour update after its partner
    //     is gone never has loot (verified in the break-to-red run: suppression and pairing
    //     both removed, this test stayed green). It stays as a regression check that both
    //     halves go and nothing appears; the torch tests (9, 11) are the ones that prove the
    //     suppression works.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void burnAwayUpperTallGrassClearsBothHalvesWithoutDrops(GameTestHelper helper) {
        buildFloor(helper, Blocks.DIRT);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        List<BlockPos> plants = new ArrayList<>();
        for (int z = 1; z <= 9; z += 2) {
            for (int x = 1; x <= 8; x++) {
                helper.setBlock(x, 1, z, Blocks.TALL_GRASS.defaultBlockState()
                        .setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                helper.setBlock(x, 2, z, Blocks.TALL_GRASS.defaultBlockState()
                        .setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                plants.add(new BlockPos(x, 1, z));
            }
        }

        BlockEditBudget budget = new BlockEditBudget(plants.size());
        int burnt = 0;
        for (BlockPos lower : plants) {
            if (FireWorldEdit.burnAway(level, actor, helper.absolutePos(lower.above()), Direction.UP, budget)) {
                burnt++;
            }
        }

        helper.assertTrue(burnt == plants.size(), "every upper half must burn, got " + burnt);
        for (BlockPos lower : plants) {
            helper.assertTrue(helper.getBlockState(lower).isAir() && helper.getBlockState(lower.above()).isAir(),
                    "both halves of the tall grass at " + lower + " must be gone");
        }
        assertNoItems(helper, "after burning the upper halves of tall grass");
        helper.runAfterDelay(5, () -> {
            assertNoItems(helper, "5 ticks after burning tall grass");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // 11. R-NODROP: a torch standing on melted ice breaks, but drops nothing.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void meltIceUnderATorchDropsNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(3, 1, 3, Blocks.ICE);
        helper.setBlock(3, 2, 3, Blocks.TORCH);

        boolean melted = FireWorldEdit.meltIce(level, actor,
                helper.absolutePos(new BlockPos(3, 1, 3)), Direction.UP, new BlockEditBudget(1));

        helper.assertTrue(melted, "the ice must melt");
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.WATER), "ice must become water");
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 3)).isAir(),
                "the torch loses its support and breaks");
        assertNoItems(helper, "after melting ice under a torch");
        helper.runAfterDelay(5, () -> {
            assertNoItems(helper, "5 ticks after melting ice under a torch");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // 12. A vetoed ignite inside an obsidian portal frame has NO side effects (captured
    //     placement, ForgeHooks#onPlaceItemIntoWorld). Control frame: the same ignite, not
    //     vetoed, does build a portal - so the vetoed frame's emptiness is not vacuous.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void vetoedIgniteInPortalFrameChangesNothingElse(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        buildPortalFrame(helper, 1);  // vetoed frame, interior x 2..3
        buildPortalFrame(helper, 8);  // control frame, interior x 9..10
        BlockPos vetoedPos = helper.absolutePos(new BlockPos(2, 2, 3));
        BlockPos controlPos = helper.absolutePos(new BlockPos(9, 2, 3));

        List<BlockState> seen = new ArrayList<>();
        Consumer<BlockEvent.EntityPlaceEvent> listener = e -> {
            if (e.getPos().equals(vetoedPos)) {
                seen.add(e.getPlacedBlock());
                e.setCanceled(true);
            }
        };
        boolean vetoedResult;
        boolean controlResult;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                BlockEvent.EntityPlaceEvent.class, listener);
        try {
            BlockEditBudget budget = new BlockEditBudget(2);
            vetoedResult = FireWorldEdit.ignite(level, actor, vetoedPos, Direction.UP, budget);
            controlResult = FireWorldEdit.ignite(level, actor, controlPos, Direction.UP, budget);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }

        helper.assertTrue(controlResult, "control: an unvetoed ignite in a frame must succeed");
        helper.assertTrue(helper.getBlockState(new BlockPos(10, 4, 3)).is(Blocks.NETHER_PORTAL),
                "control: an unvetoed ignite in an obsidian frame must build a portal, got "
                        + helper.getBlockState(new BlockPos(10, 4, 3)));
        helper.assertFalse(vetoedResult, "the vetoed ignite must return false");
        helper.assertTrue(seen.size() == 1 && seen.get(0).is(Blocks.FIRE),
                "the vetoed event must report the fire itself, got " + seen);
        for (int x = 2; x <= 3; x++) {
            for (int y = 2; y <= 4; y++) {
                helper.assertTrue(helper.getBlockState(new BlockPos(x, y, 3)).isAir(),
                        "a vetoed ignite must leave the frame interior empty, (" + x + "," + y + ") is "
                                + helper.getBlockState(new BlockPos(x, y, 3)));
            }
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 13. M1: the block-entity guard inside the place routine, through a real entry point.
    //     lightIfLightable accepts furnaces (spec 5.4) and only the guard refuses them.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void furnaceIsRefusedByTheBlockEntityGuard(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(3, 1, 3, Blocks.FURNACE);
        BlockPos furnacePos = helper.absolutePos(new BlockPos(3, 1, 3));
        AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) level.getBlockEntity(furnacePos);
        helper.assertTrue(furnace != null, "setup: the furnace must have a block entity");
        furnace.setItem(0, new ItemStack(Items.IRON_ORE, 7));

        BlockEditBudget budget = new BlockEditBudget(1);
        boolean lit = FireWorldEdit.lightIfLightable(level, actor, furnacePos, Direction.UP, budget);

        helper.assertFalse(lit, "lighting a furnace must be refused (it has a block entity)");
        helper.assertFalse(helper.getBlockState(new BlockPos(3, 1, 3)).getValue(AbstractFurnaceBlock.LIT),
                "the furnace must not have been lit");
        AbstractFurnaceBlockEntity after = (AbstractFurnaceBlockEntity) level.getBlockEntity(furnacePos);
        helper.assertTrue(after != null && after.getItem(0).is(Items.IRON_ORE) && after.getItem(0).getCount() == 7,
                "the furnace contents must be intact");
        helper.assertTrue(budget.spent() == 0, "a refused edit must not spend budget");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 14. R-CAMPFIRE: an unlit campfire with food on it is lit and keeps the food.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void campfireIsLitAndKeepsItsFood(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(3, 1, 3, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        BlockPos campfirePos = helper.absolutePos(new BlockPos(3, 1, 3));
        CampfireBlockEntity campfire = (CampfireBlockEntity) level.getBlockEntity(campfirePos);
        helper.assertTrue(campfire != null, "setup: the campfire must have a block entity");
        helper.assertTrue(campfire.placeFood(null, new ItemStack(Items.BEEF), 600),
                "setup: the beef must go onto the campfire");

        boolean lit = FireWorldEdit.lightIfLightable(level, actor, campfirePos, Direction.UP,
                new BlockEditBudget(1));

        BlockState after = helper.getBlockState(new BlockPos(3, 1, 3));
        helper.assertTrue(lit && after.is(Blocks.CAMPFIRE) && after.getValue(CampfireBlock.LIT),
                "the unlit campfire must be lit, got " + after);
        CampfireBlockEntity be = (CampfireBlockEntity) level.getBlockEntity(campfirePos);
        boolean hasBeef = false;
        if (be != null) {
            for (ItemStack stack : be.getItems()) hasBeef |= stack.is(Items.BEEF);
        }
        helper.assertTrue(hasBeef, "the campfire must keep the food cooking on it");
        assertNoItems(helper, "after lighting the campfire");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 15. M3: a charged Fire Fists into a narrow +Z wall reports, for every fire it places, the
    //     block that fire really sits against - never air (the single hit face would claim
    //     the air beside the 1-wide wall for positions next to it).
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void chargedFireFistsReportsRealSupportForEachFire(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 5, Blocks.OAK_PLANKS);
        helper.setBlock(3, 2, 5, Blocks.OAK_PLANKS);
        ServerPlayer caster = spawnCaster(helper, 3, 1, 2, 0f, 0f); // looking +Z

        List<String> bad = new ArrayList<>();
        List<BlockPos> placedAt = new ArrayList<>();
        Consumer<BlockEvent.EntityPlaceEvent> listener = e -> {
            if (!inTestArea(helper, e.getPos())) return;
            placedAt.add(e.getPos().immutable());
            BlockState against = e.getPlacedAgainst();
            if (against.isAir() || against.getBlock() instanceof BaseFireBlock) {
                bad.add(e.getPos() + " against " + against);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                BlockEvent.EntityPlaceEvent.class, listener);
        boolean cast;
        try {
            cast = cast(caster, freshFireState(), FIRE_FISTS_ID, 1f);
        } catch (RuntimeException | Error e) {
            MinecraftForge.EVENT_BUS.unregister(listener);
            throw e;
        }
        helper.assertTrue(cast, "setup: the charged cast must be accepted");

        // The fireball ignites when it ARRIVES (Plan 1D T1+FFP), so the listener must outlive
        // the cast: it reaches the wall in 2 ticks, and 15 is long past that. The listener is
        // always removed in the finally, even when an assertion fails.
        helper.runAfterDelay(15, () -> {
            try {
                helper.assertTrue(placedAt.size() > 1, "setup: the charged cast must place several fires, got " + placedAt);
                helper.assertTrue(bad.isEmpty(), "every fire must report a real supporting block as placedAgainst: " + bad);
                helper.succeed();
            } finally {
                MinecraftForge.EVENT_BUS.unregister(listener);
            }
        });
    }

    // ------------------------------------------------------------------
    // 16. The world border refuses every edit entry, before the budget or any event. Open air above
    // a stone floor, sand to smelt and a pair of iron bars to cut; the border is moved so that the
    // test position lies outside it for the duration of this one synchronous body (restored in
    // `finally`; GameTests of one level run on the server thread one tick at a time, so nothing else
    // can observe the narrowed border). Control: with the border restored the same calls succeed, so
    // it is the border, not the setup, that refused them. Spawn protection cannot be exercised
    // headlessly: vanilla turns it off while the ops list is empty and adding an op would write
    // ops.json; it shares the single ServerLevel.mayInteract call with the border.
    // Red if FireWorldEdit.place / breakBlock stop calling mayEdit (or it drops level.mayInteract):
    // the refused calls then succeed, the fire / glass / removed bars appear and the budget is spent.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void theWorldBorderRefusesEveryEdit(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(4, 1, 4, Blocks.SAND);
        helper.setBlock(8, 1, 4, Blocks.IRON_BARS);
        BlockPos firePos = helper.absolutePos(new BlockPos(6, 1, 8));   // air over the stone floor
        BlockPos sandPos = helper.absolutePos(new BlockPos(4, 1, 4));
        BlockPos barsPos = helper.absolutePos(new BlockPos(8, 1, 4));
        BlockEditBudget budget = new BlockEditBudget(9);

        var border = level.getWorldBorder();
        double centreX = border.getCenterX(), centreZ = border.getCenterZ(), size = border.getSize();
        boolean ignited, smelted, cut;
        try {
            border.setCenter(firePos.getX() + 1000.0, firePos.getZ());
            border.setSize(10.0);
            helper.assertFalse(border.isWithinBounds(firePos), "setup: the position must be outside the narrowed border");
            ignited = FireWorldEdit.ignite(level, actor, firePos, Direction.UP, budget);
            smelted = FireWorldEdit.heatTransform(level, actor, sandPos, Direction.UP, budget);
            cut = FireWorldEdit.meltMetal(level, actor, barsPos, Direction.UP, budget);
        } finally {
            border.setCenter(centreX, centreZ);
            border.setSize(size);
        }

        helper.assertFalse(ignited, "ignite outside the world border must be refused");
        helper.assertFalse(smelted, "heatTransform (place path) outside the world border must be refused");
        helper.assertFalse(cut, "meltMetal (break path) outside the world border must be refused");
        helper.assertTrue(level.getBlockState(firePos).isAir(), "no fire may appear outside the border");
        helper.assertTrue(level.getBlockState(sandPos).is(Blocks.SAND), "the sand must be untouched");
        helper.assertTrue(level.getBlockState(barsPos).is(Blocks.IRON_BARS), "the bars must be untouched");
        helper.assertTrue(budget.spent() == 0, "a refused position must not spend budget, spent " + budget.spent());

        // Control: border restored, the very same edits go through.
        helper.assertTrue(FireWorldEdit.ignite(level, actor, firePos, Direction.UP, budget), "control: ignite inside the border");
        helper.assertTrue(FireWorldEdit.heatTransform(level, actor, sandPos, Direction.UP, budget), "control: smelt inside the border");
        helper.assertTrue(FireWorldEdit.meltMetal(level, actor, barsPos, Direction.UP, budget), "control: cut inside the border");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 17. A player who may not build (Adventure mode clears the ability; Spectator too) cannot burn,
    // smelt or cut: the same three entries as test 16, with the ability cleared the way
    // GameType.updatePlayerAbilities does for Adventure. Control: with it restored the edits go through.
    // Red if FireWorldEdit.mayEdit drops `actor.mayBuild()` (the actor stays a Survival player, so
    // blockActionRestricted alone does not catch this) - the refused calls then succeed.
    // ------------------------------------------------------------------
    @GameTest(template = "empty", batch = "fireworldedit")
    public static void aPlayerWhoMayNotBuildCannotEdit(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(4, 1, 4, Blocks.SAND);
        helper.setBlock(8, 1, 4, Blocks.IRON_BARS);
        BlockPos firePos = helper.absolutePos(new BlockPos(6, 1, 8));
        BlockPos sandPos = helper.absolutePos(new BlockPos(4, 1, 4));
        BlockPos barsPos = helper.absolutePos(new BlockPos(8, 1, 4));
        BlockEditBudget budget = new BlockEditBudget(9);

        actor.getAbilities().mayBuild = false;
        helper.assertTrue(FireWorldEdit.mayEdit(level, actor, firePos) == false, "setup: mayEdit must refuse a non-builder");
        boolean ignited = FireWorldEdit.ignite(level, actor, firePos, Direction.UP, budget);
        boolean smelted = FireWorldEdit.heatTransform(level, actor, sandPos, Direction.UP, budget);
        boolean cut = FireWorldEdit.meltMetal(level, actor, barsPos, Direction.UP, budget);
        helper.assertFalse(ignited, "a player who may not build must not ignite");
        helper.assertFalse(smelted, "a player who may not build must not smelt");
        helper.assertFalse(cut, "a player who may not build must not cut");
        helper.assertTrue(level.getBlockState(firePos).isAir(), "no fire");
        helper.assertTrue(level.getBlockState(sandPos).is(Blocks.SAND), "sand untouched");
        helper.assertTrue(level.getBlockState(barsPos).is(Blocks.IRON_BARS), "bars untouched");
        helper.assertTrue(budget.spent() == 0, "a refused position must not spend budget, spent " + budget.spent());

        actor.getAbilities().mayBuild = true;
        helper.assertTrue(FireWorldEdit.ignite(level, actor, firePos, Direction.UP, budget), "control: ignite as a builder");
        helper.assertTrue(FireWorldEdit.heatTransform(level, actor, sandPos, Direction.UP, budget), "control: smelt as a builder");
        helper.assertTrue(FireWorldEdit.meltMetal(level, actor, barsPos, Direction.UP, budget), "control: cut as a builder");
        helper.succeed();
    }

    private static void buildPortalFrame(GameTestHelper helper, int x0) {
        for (int y = 1; y <= 5; y++) {
            helper.setBlock(x0, y, 3, Blocks.OBSIDIAN);
            helper.setBlock(x0 + 3, y, 3, Blocks.OBSIDIAN);
        }
        for (int x = x0 + 1; x <= x0 + 2; x++) {
            helper.setBlock(x, 1, 3, Blocks.OBSIDIAN);
            helper.setBlock(x, 5, 3, Blocks.OBSIDIAN);
        }
    }

    private static boolean inTestArea(GameTestHelper helper, BlockPos absolute) {
        BlockPos a = helper.absolutePos(BlockPos.ZERO);
        BlockPos b = helper.absolutePos(new BlockPos(15, 5, 11));
        return absolute.getX() >= Math.min(a.getX(), b.getX()) && absolute.getX() <= Math.max(a.getX(), b.getX())
                && absolute.getY() >= Math.min(a.getY(), b.getY()) && absolute.getY() <= Math.max(a.getY(), b.getY())
                && absolute.getZ() >= Math.min(a.getZ(), b.getZ()) && absolute.getZ() <= Math.max(a.getZ(), b.getZ());
    }

    // ------------------------------------------------------------------

    private static BlockPos abs(GameTestHelper helper, int relX) {
        return helper.absolutePos(new BlockPos(relX, 1, 3));
    }

    private static BlockState persistentLeaves() {
        // Persistent, so the test leaves never decay (and drop saplings) on a random tick.
        return Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static void assertNoItems(GameTestHelper helper, String when) {
        BlockPos min = helper.absolutePos(BlockPos.ZERO);
        BlockPos max = helper.absolutePos(new BlockPos(16, 6, 12));
        AABB area = new AABB(min, max).inflate(1.0);
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
        helper.assertTrue(items.isEmpty(), "no item may drop " + when + ", found " + items);
    }
}
