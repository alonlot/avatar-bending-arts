package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthEditJournal;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Plan 3B Task 2: {@link EarthEditSession} against the real level. Global event listeners filter
 * on this test's own absolute positions; config changes are set and restored synchronously
 * inside one test body, so concurrent GameTests never observe them.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWorldEditGameTests {

    private static final Block[] LAYERS = {Blocks.GRANITE, Blocks.ANDESITE, Blocks.STONE, Blocks.COARSE_DIRT, Blocks.DIRT};

    private EarthWorldEditGameTests() {}

    private static void layeredColumn(GameTestHelper h, int x, int z) {
        for (int y = 0; y < LAYERS.length; y++) h.setBlock(x, y, z, LAYERS[y]);
    }

    private static void assertColumn(GameTestHelper h, int x, int z, Block[] expected, String when) {
        for (int y = 0; y < expected.length; y++) {
            BlockState s = EarthTestSupport.at(h, x, y, z);
            h.assertTrue(s.is(expected[y]), when + ": y=" + y + " must be " + expected[y] + ", got " + s);
        }
    }

    // A raised column moves REAL blocks, keeps their order, conserves material, and stays.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit", timeoutTicks = 140)
    public static void earthEditRaiseMovesRealBlocksThatStay(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        layeredColumn(h, 5, 5);
        ServerPlayer actor = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        ServerLevel level = h.getLevel();
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        int raised;
        try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:rock_column", 24)) {
            raised = s.raise(h.absolutePos(new BlockPos(5, 4, 5)), Direction.UP, 2);
        }
        h.assertTrue(raised == 2, "the column must rise 2 blocks, got " + raised);
        Block[] expected = {Blocks.GRANITE, Blocks.AIR, Blocks.AIR, Blocks.ANDESITE, Blocks.STONE,
                Blocks.COARSE_DIRT, Blocks.DIRT};
        assertColumn(h, 5, 5, expected, "right after the raise");
        h.runAtTickTime(100, () -> {
            assertColumn(h, 5, 5, expected, "100 ticks later (permanent)");
            h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(5, 2, 5), new BlockPos(5, 6, 5)) == 0,
                    "a raise must never drop an item");
            h.succeed();
        });
    }

    // A raise through ONE uniform material writes stone onto stone: setBlock reports no change
    // there, which must not be mistaken for a veto (the raise has to succeed and conserve blocks).
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditRaiseThroughUniformStoneIsNotAVeto(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        int raised;
        try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:rock_column", 24)) {
            raised = s.raise(h.absolutePos(new BlockPos(9, 4, 9)), Direction.UP, 2);
        }
        h.assertTrue(raised == 2, "a uniform-stone raise must still rise 2, got " + raised);
        Block[] expected = {Blocks.STONE, Blocks.AIR, Blocks.AIR, Blocks.STONE, Blocks.STONE,
                Blocks.STONE, Blocks.STONE};
        assertColumn(h, 9, 9, expected, "after a uniform-stone raise");
        h.succeed();
    }

    // The per-ability cap degrades the session instead of editing past it.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditCapDegradesToConstructOnly(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        BlockPos a = h.absolutePos(new BlockPos(6, 4, 6));
        BlockPos b = h.absolutePos(new BlockPos(7, 4, 6));
        BlockPos c = h.absolutePos(new BlockPos(8, 4, 6));
        EarthEditSession.Take ta, tb, tc;
        boolean degraded;
        try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_test_cap", 2)) {
            ta = s.take(a, Direction.UP);
            tb = s.take(b, Direction.UP);
            tc = s.take(c, Direction.UP);
            degraded = s.degraded();
        }
        h.assertTrue(ta.outcome() == EarthEditSession.Outcome.EDITED, "first take within cap: " + ta);
        h.assertTrue(tb.outcome() == EarthEditSession.Outcome.EDITED, "second take within cap: " + tb);
        h.assertTrue(tc.outcome() == EarthEditSession.Outcome.DEGRADED, "third take must degrade: " + tc);
        h.assertTrue(tc.construct() && tc.phantom(), "a degraded take still yields a phantom construct");
        h.assertTrue(h.getLevel().getBlockState(c).is(Blocks.STONE), "the degraded block must stay in the ground");
        h.assertTrue(h.getLevel().getBlockState(a).isAir(), "an edited take must remove the block");
        h.assertTrue(degraded, "the session must report degraded after the cap");
        h.succeed();
    }

    // Tags: block entities, netherite, bedrock never; iron only for a metalbender's metal session.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditRespectsBendabilityTags(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(3, 4, 3, Blocks.CHEST);
        h.setBlock(3, 4, 5, Blocks.NETHERITE_BLOCK);
        h.setBlock(3, 4, 7, Blocks.BEDROCK);
        h.setBlock(3, 4, 9, Blocks.IRON_BLOCK);
        h.setBlock(5, 4, 9, Blocks.IRON_BLOCK);
        ServerLevel level = h.getLevel();
        ServerPlayer plain = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        EarthTestSupport.learnRaw(plain, MasteryTier.MASTER);
        ServerPlayer metal = EarthTestSupport.caster(h, 1.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.learnRaw(metal, MasteryTier.MASTER, EarthWorldEdit.METALBENDING_ID);
        BlockPos chest = h.absolutePos(new BlockPos(3, 4, 3));
        BlockPos netherite = h.absolutePos(new BlockPos(3, 4, 5));
        BlockPos bedrock = h.absolutePos(new BlockPos(3, 4, 7));
        BlockPos iron = h.absolutePos(new BlockPos(3, 4, 9));
        BlockPos iron2 = h.absolutePos(new BlockPos(5, 4, 9));
        BlockPos stone = h.absolutePos(new BlockPos(3, 4, 11));
        try (EarthEditSession s = EarthWorldEdit.begin(level, plain, "avatarbending:earth_fists", 16)) {
            h.assertTrue(s.take(chest, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED, "chest");
            h.assertTrue(s.take(netherite, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED, "netherite");
            h.assertTrue(s.take(bedrock, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED, "bedrock");
            h.assertTrue(s.take(iron, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED,
                    "iron must be refused by a non-metal session");
            h.assertTrue(s.take(stone, Direction.UP).outcome() == EarthEditSession.Outcome.EDITED, "stone");
        }
        try (EarthEditSession s = EarthWorldEdit.beginMetal(level, plain, "avatarbending:metalbending", 16)) {
            h.assertTrue(s.take(iron2, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED,
                    "a player who never learned metalbending must not bend iron");
        }
        try (EarthEditSession s = EarthWorldEdit.beginMetal(level, metal, "avatarbending:metalbending", 16)) {
            h.assertTrue(s.take(iron, Direction.UP).outcome() == EarthEditSession.Outcome.EDITED,
                    "a metalbender's metal session bends iron");
            h.assertTrue(s.take(netherite, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED,
                    "netherite (platinum) is refused even to a metalbender");
            h.assertTrue(s.take(chest, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED,
                    "a block entity is refused even to a metalbender");
        }
        h.assertTrue(level.getBlockState(chest).is(Blocks.CHEST), "the chest must be untouched");
        h.assertTrue(level.getBlockState(netherite).is(Blocks.NETHERITE_BLOCK), "netherite untouched");
        h.assertTrue(level.getBlockState(bedrock).is(Blocks.BEDROCK), "bedrock untouched");
        h.assertTrue(level.getBlockState(iron2).is(Blocks.IRON_BLOCK), "iron2 untouched");
        h.succeed();
    }

    // Veto: a cancelled place restores, a cancelled break keeps the block, a vetoed raise rolls back whole.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditVetoRestoresEverything(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(4, 4, 4, Blocks.GRAVEL);
        layeredColumn(h, 10, 10);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos gravel = h.absolutePos(new BlockPos(4, 4, 4));
        BlockPos stone = h.absolutePos(new BlockPos(6, 4, 4));
        // The raise of (10,4,10) by 2 moves y4->y6, y3->y5, y2->y4, y1->y3 in that order; vetoing
        // the LAST move (into y3) forces the three earlier writes to be rolled back.
        BlockPos raiseVeto = h.absolutePos(new BlockPos(10, 3, 10));
        List<EarthEditSession.Outcome> results = new ArrayList<>();
        int[] raised = {-1};
        EarthTestSupport.withListener(BlockEvent.EntityPlaceEvent.class, e -> {
            if (e.getPos().equals(gravel) || e.getPos().equals(raiseVeto)) e.setCanceled(true);
        }, () -> EarthTestSupport.withListener(BlockEvent.BreakEvent.class, e -> {
            if (e.getPos().equals(stone)) e.setCanceled(true);
        }, () -> {
            try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:earth_fists", 16)) {
                results.add(s.convert(gravel, Blocks.STONE.defaultBlockState(), Direction.UP));
                results.add(s.take(stone, Direction.UP).outcome());
                raised[0] = s.raise(h.absolutePos(new BlockPos(10, 4, 10)), Direction.UP, 2);
                results.add(s.lastOutcome());
            }
        }));
        h.assertTrue(results.get(0) == EarthEditSession.Outcome.VETOED, "vetoed convert: " + results.get(0));
        h.assertTrue(level.getBlockState(gravel).is(Blocks.GRAVEL), "a vetoed convert must restore the gravel");
        h.assertTrue(results.get(1) == EarthEditSession.Outcome.VETOED, "vetoed take: " + results.get(1));
        h.assertTrue(level.getBlockState(stone).is(Blocks.STONE), "a vetoed break must leave the stone");
        h.assertTrue(raised[0] == 0 && results.get(2) == EarthEditSession.Outcome.VETOED,
                "a raise with one vetoed cell must report VETOED and 0, got " + raised[0] + " " + results.get(2));
        assertColumn(h, 10, 10, LAYERS, "after the vetoed raise rolled back");
        h.assertTrue(EarthEditJournal.get(level).entries(actor.getUUID()) == 0,
                "a vetoed edit must leave nothing in the journal, found "
                        + EarthEditJournal.get(level).entries(actor.getUUID()));
        h.assertTrue(EarthTestSupport.at(h, 10, 5, 10).isAir() && EarthTestSupport.at(h, 10, 6, 10).isAir(),
                "no raised block may survive a rollback");
        h.succeed();
    }

    // constructs_only: no world writes, the ability still gets a (phantom) construct.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditConstructsOnlyModeNeverWrites(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos pos = h.absolutePos(new BlockPos(6, 4, 6));
        EarthEditSession.Take[] take = new EarthEditSession.Take[1];
        boolean[] writes = {true};
        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.CONSTRUCTS_ONLY, () -> {
            try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_fists", 16)) {
                take[0] = s.take(pos, Direction.UP);
                writes[0] = s.writesAllowed();
            }
        });
        h.assertTrue(take[0].outcome() == EarthEditSession.Outcome.DEGRADED, "constructs_only take: " + take[0]);
        h.assertTrue(take[0].construct() && take[0].phantom(), "the rock is still shown, as a phantom");
        h.assertFalse(writes[0], "constructs_only sessions allow no writes");
        h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.STONE), "the ground must be untouched");
        h.succeed();
    }

    // reverting mode with the live journal cap hit degrades (P-12).
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditRevertingJournalCapDegrades(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos pos = h.absolutePos(new BlockPos(6, 4, 6));
        EarthEditSession.Take[] take = new EarthEditSession.Take[1];
        EarthTestSupport.withJournalCap(0, () ->
            EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.REVERTING, () -> {
                try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_fists", 16)) {
                    take[0] = s.take(pos, Direction.UP);
                }
            }));
        h.assertTrue(take[0].outcome() == EarthEditSession.Outcome.DEGRADED,
                "reverting mode at the live journal cap must degrade, got " + take[0]);
        h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.STONE), "the ground must be untouched");
        h.succeed();
    }

    // Nothing drops: ores and soil removed, a column raised; zero item entities.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit", timeoutTicks = 60)
    public static void earthEditNeverDropsItems(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(3, 4, 3, Blocks.IRON_ORE);
        h.setBlock(4, 4, 3, Blocks.COAL_ORE);
        h.setBlock(5, 4, 3, Blocks.GRAVEL);
        h.setBlock(6, 4, 3, Blocks.DIRT);
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        BlockPos[] edited = {new BlockPos(3, 4, 3), new BlockPos(4, 4, 3), new BlockPos(5, 4, 3),
                new BlockPos(6, 4, 3), new BlockPos(9, 4, 9), new BlockPos(9, 6, 9)};
        try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_fists", 16)) {
            for (int x = 3; x <= 6; x++) {
                EarthEditSession.Outcome o = s.remove(h.absolutePos(new BlockPos(x, 4, 3)), Direction.UP);
                h.assertTrue(o == EarthEditSession.Outcome.EDITED, "x=" + x + " must be removed, got " + o);
            }
            s.raise(h.absolutePos(new BlockPos(9, 4, 9)), Direction.UP, 2);
        }
        h.runAtTickTime(20, () -> {
            int dropped = EarthTestSupport.newItemsNear(h, before, edited);
            h.assertTrue(dropped == 0, "earthbending must never drop an item, found " + dropped);
            h.succeed();
        });
    }

    // Every committed edit is journalled: an undo restores the raised column exactly.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditIsJournalledForUndo(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        layeredColumn(h, 7, 7);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:rock_column", 24)) {
            s.raise(h.absolutePos(new BlockPos(7, 4, 7)), Direction.UP, 2);
        }
        h.assertTrue(EarthTestSupport.at(h, 7, 6, 7).is(Blocks.DIRT), "setup: the raise must have happened");
        int undone = EarthEditJournal.get(level).undo(level, actor.getUUID(), 1);
        h.assertTrue(undone > 0, "the journal must hold the raise, undo returned " + undone);
        assertColumn(h, 7, 7, LAYERS, "after undo");
        h.assertTrue(EarthTestSupport.at(h, 7, 5, 7).isAir() && EarthTestSupport.at(h, 7, 6, 7).isAir(),
                "undo must clear the raised cells");
        h.succeed();
    }

    // The place event reports the real placed block and the real face (R-FWE).
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditPlaceEventSeesRealBlockAndFace(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos target = h.absolutePos(new BlockPos(6, 5, 6));
        List<BlockState> placed = new ArrayList<>();
        List<BlockState> against = new ArrayList<>();
        EarthEditSession.Outcome[] out = new EarthEditSession.Outcome[1];
        EarthTestSupport.withListener(BlockEvent.EntityPlaceEvent.class, e -> {
            if (e.getPos().equals(target)) {
                placed.add(e.getPlacedBlock());
                against.add(e.getPlacedAgainst());
            }
        }, () -> {
            try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_fists", 4)) {
                out[0] = s.place(target, Blocks.GRANITE.defaultBlockState(), Direction.UP);
            }
        });
        h.assertTrue(out[0] == EarthEditSession.Outcome.EDITED, "place: " + out[0]);
        h.assertTrue(placed.size() == 1 && placed.get(0).is(Blocks.GRANITE),
                "the event must see the granite that was placed, got " + placed);
        h.assertTrue(against.get(0).is(Blocks.DIRT), "placedAgainst must be the block behind the UP face, got " + against);
        h.succeed();
    }

    // ---- 3B Task 2 fix round (review majors M1-M4) ----

    private static int journalled(ServerLevel level, ServerPlayer actor) {
        return EarthEditJournal.get(level).entries(actor.getUUID());
    }

    // M1: blocks that break BECAUSE of an edit (a torch on the taken stone, both halves of tall
    // grass on the taken dirt) are journalled with it, so undo puts them back exactly.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit", timeoutTicks = 60)
    public static void earthEditJournalsDependentsAndUndoRestoresThem(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(6, 5, 6, Blocks.TORCH);
        h.setBlock(8, 4, 6, Blocks.DIRT);
        h.setBlock(8, 5, 6, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        h.setBlock(8, 6, 6, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:earth_fists", 16)) {
            h.assertTrue(s.take(h.absolutePos(new BlockPos(6, 4, 6)), Direction.UP).outcome()
                    == EarthEditSession.Outcome.EDITED, "take the stone under the torch");
            h.assertTrue(s.take(h.absolutePos(new BlockPos(8, 4, 6)), Direction.UP).outcome()
                    == EarthEditSession.Outcome.EDITED, "take the dirt under the tall grass");
        }
        h.assertTrue(EarthTestSupport.at(h, 6, 5, 6).isAir(), "the torch must fall with its support");
        h.assertTrue(EarthTestSupport.at(h, 8, 5, 6).isAir() && EarthTestSupport.at(h, 8, 6, 6).isAir(),
                "both halves of the tall grass must go with the dirt");
        int entries = journalled(level, actor);
        h.assertTrue(entries == 5, "2 taken blocks + torch + 2 grass halves must be journalled, got " + entries);
        int undone = EarthEditJournal.get(level).undo(level, actor.getUUID(), 1);
        h.assertTrue(undone == 5, "undo must restore all 5 cells, restored " + undone);
        h.assertTrue(EarthTestSupport.at(h, 6, 4, 6).is(Blocks.STONE) && EarthTestSupport.at(h, 6, 5, 6).is(Blocks.TORCH),
                "undo must put the stone AND the torch back");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 6).is(Blocks.DIRT)
                        && EarthTestSupport.at(h, 8, 5, 6).is(Blocks.TALL_GRASS)
                        && EarthTestSupport.at(h, 8, 6, 6).is(Blocks.TALL_GRASS),
                "undo must put the dirt and both grass halves back");
        h.runAtTickTime(20, () -> {
            int dropped = EarthTestSupport.newItemsNear(h, before, new BlockPos(6, 5, 6), new BlockPos(8, 5, 6));
            h.assertTrue(dropped == 0, "no item may drop, found " + dropped);
            h.assertTrue(EarthTestSupport.at(h, 6, 5, 6).is(Blocks.TORCH)
                    && EarthTestSupport.at(h, 8, 6, 6).is(Blocks.TALL_GRASS), "restored dependents must stay");
            h.succeed();
        });
    }

    // M3: sugar cane and cactus do not break in the same tick as their ground; vanilla schedules
    // a tick and drops them a tick later. The edit must take them with the ground, no drops.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit", timeoutTicks = 80)
    public static void earthEditNeverDropsScheduledTickDependents(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(5, 4, 5, Blocks.SAND);
        h.setBlock(6, 4, 5, Blocks.WATER);
        h.setBlock(5, 5, 5, Blocks.SUGAR_CANE);
        h.setBlock(5, 6, 5, Blocks.SUGAR_CANE);
        h.setBlock(5, 4, 9, Blocks.SAND);
        h.setBlock(5, 5, 9, Blocks.CACTUS);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:earth_fists", 16)) {
            h.assertTrue(s.remove(h.absolutePos(new BlockPos(5, 4, 5)), Direction.UP) == EarthEditSession.Outcome.EDITED,
                    "remove the sand under the cane");
            h.assertTrue(s.remove(h.absolutePos(new BlockPos(5, 4, 9)), Direction.UP) == EarthEditSession.Outcome.EDITED,
                    "remove the sand under the cactus");
        }
        h.assertTrue(EarthTestSupport.at(h, 5, 5, 5).isAir() && EarthTestSupport.at(h, 5, 6, 5).isAir(),
                "the whole cane stalk must go in the same tick as its sand");
        h.assertTrue(EarthTestSupport.at(h, 5, 5, 9).isAir(), "the cactus must go in the same tick as its sand");
        int entries = journalled(level, actor);
        h.assertTrue(entries == 5, "2 sand + 2 cane + 1 cactus must be journalled, got " + entries);
        h.runAtTickTime(40, () -> {
            int dropped = EarthTestSupport.newItemsNear(h, before, new BlockPos(5, 5, 5), new BlockPos(5, 5, 9));
            h.assertTrue(dropped == 0, "cane and cactus must never drop, found " + dropped);
            h.succeed();
        });
    }

    // M2: a listener that THROWS in the middle of a multi-block raise must not leave half a
    // column in the world: everything written so far is rolled back, nothing is journalled.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditRollsBackWhenAWriteThrows(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        layeredColumn(h, 10, 10);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos boom = h.absolutePos(new BlockPos(10, 3, 10)); // the LAST move of the raise
        int[] raised = {-1};
        EarthEditSession.Outcome[] out = new EarthEditSession.Outcome[1];
        boolean[] threw = {false};
        EarthTestSupport.withListener(BlockEvent.EntityPlaceEvent.class, e -> {
            if (e.getPos().equals(boom)) throw new IllegalStateException("protection plugin crashed (test)");
        }, () -> {
            try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:rock_column", 24)) {
                raised[0] = s.raise(h.absolutePos(new BlockPos(10, 4, 10)), Direction.UP, 2);
                out[0] = s.lastOutcome();
            } catch (RuntimeException e) {
                threw[0] = true;
            }
        });
        h.assertFalse(threw[0], "a failing listener must not escape the edit session");
        h.assertTrue(raised[0] == 0 && out[0] == EarthEditSession.Outcome.VETOED,
                "a raise whose write threw must report VETOED and 0, got " + raised[0] + " " + out[0]);
        assertColumn(h, 10, 10, LAYERS, "after the throwing raise rolled back");
        h.assertTrue(EarthTestSupport.at(h, 10, 5, 10).isAir() && EarthTestSupport.at(h, 10, 6, 10).isAir(),
                "no raised block may survive the rollback");
        h.assertTrue(journalled(level, actor) == 0, "nothing may be journalled, got " + journalled(level, actor));
        h.succeed();
    }

    // M4: vetoing a VACATED cell (a break, not a place) rolls the whole raise back; vetoing the
    // break half of move() undoes its place half; the break event sees the block still there.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditVetoedBreakRollsBackRaiseAndMove(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        layeredColumn(h, 12, 12);
        h.setBlock(3, 4, 12, Blocks.GRANITE);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos vacated = h.absolutePos(new BlockPos(12, 2, 12));
        BlockPos from = h.absolutePos(new BlockPos(3, 4, 12));
        BlockPos to = h.absolutePos(new BlockPos(3, 5, 12));
        List<BlockState> seenState = new ArrayList<>();
        List<BlockState> seenInWorld = new ArrayList<>();
        int[] raised = {-1};
        EarthEditSession.Outcome[] out = new EarthEditSession.Outcome[2];
        EarthTestSupport.withListener(BlockEvent.BreakEvent.class, e -> {
            if (e.getPos().equals(vacated)) e.setCanceled(true);
            if (e.getPos().equals(from)) {
                seenState.add(e.getState());
                seenInWorld.add(level.getBlockState(from));
                e.setCanceled(true);
            }
        }, () -> {
            try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:rock_column", 24)) {
                raised[0] = s.raise(h.absolutePos(new BlockPos(12, 4, 12)), Direction.UP, 2);
                out[0] = s.lastOutcome();
                out[1] = s.move(from, to, Direction.UP);
            }
        });
        h.assertTrue(raised[0] == 0 && out[0] == EarthEditSession.Outcome.VETOED,
                "a vetoed vacated cell must veto the raise, got " + raised[0] + " " + out[0]);
        assertColumn(h, 12, 12, LAYERS, "after the vacated-cell veto");
        h.assertTrue(EarthTestSupport.at(h, 12, 5, 12).isAir() && EarthTestSupport.at(h, 12, 6, 12).isAir(),
                "no raised block may survive the vacated-cell veto");
        h.assertTrue(out[1] == EarthEditSession.Outcome.VETOED, "move with a vetoed break: " + out[1]);
        h.assertTrue(level.getBlockState(from).is(Blocks.GRANITE) && level.getBlockState(to).isAir(),
                "a vetoed move must leave the granite where it was and nothing at the target");
        h.assertTrue(seenState.size() == 1 && seenState.get(0).is(Blocks.GRANITE)
                        && seenInWorld.get(0).is(Blocks.GRANITE),
                "the break event must see the granite, still in the world, got " + seenState + " / " + seenInWorld);
        h.assertTrue(journalled(level, actor) == 0, "nothing may be journalled, got " + journalled(level, actor));
        h.succeed();
    }

    // M4: the reverting cap counts the writes an edit WOULD make (cap 2, a raise needs 6):
    // it must degrade before writing instead of overshooting. Cap 1: one take, then degrade.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditRevertingCapCountsTheWritesOfOneEdit(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        layeredColumn(h, 4, 10);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        ServerPlayer other = EarthTestSupport.caster(h, 1.5, 5, 3.5, 0f, 0f);
        BlockPos a = h.absolutePos(new BlockPos(8, 4, 3));
        BlockPos b = h.absolutePos(new BlockPos(9, 4, 3));
        int[] raised = {-1};
        EarthEditSession.Outcome[] out = new EarthEditSession.Outcome[3];
        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.REVERTING, () -> {
            EarthTestSupport.withJournalCap(2, () -> {
                try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:rock_column", 24)) {
                    raised[0] = s.raise(h.absolutePos(new BlockPos(4, 4, 10)), Direction.UP, 2);
                    out[0] = s.lastOutcome();
                }
            });
            EarthTestSupport.withJournalCap(1, () -> {
                try (EarthEditSession s = EarthWorldEdit.begin(level, other, "avatarbending:earth_fists", 16)) {
                    out[1] = s.take(a, Direction.UP).outcome();
                    out[2] = s.take(b, Direction.UP).outcome();
                }
            });
        });
        h.assertTrue(raised[0] == 0 && out[0] == EarthEditSession.Outcome.DEGRADED,
                "a raise that would pass the live cap must degrade, got " + raised[0] + " " + out[0]);
        assertColumn(h, 4, 10, LAYERS, "a degraded raise writes nothing");
        h.assertTrue(out[1] == EarthEditSession.Outcome.EDITED, "first take under cap 1: " + out[1]);
        h.assertTrue(out[2] == EarthEditSession.Outcome.DEGRADED, "second take at cap 1: " + out[2]);
        h.assertTrue(level.getBlockState(b).is(Blocks.STONE), "the degraded take leaves the stone");
        h.succeed();
    }

    // M4: the per-ability budget is all-or-nothing for a raise; a same-state place is not an edit.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditBudgetIsAllOrNothingAndNoOpIsRefused(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        layeredColumn(h, 6, 12);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        int raised;
        EarthEditSession.Outcome raiseOut;
        EarthEditSession.Outcome noop;
        try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:earth_test_budget", 3)) {
            raised = s.raise(h.absolutePos(new BlockPos(6, 4, 12)), Direction.UP, 2);
            raiseOut = s.lastOutcome();
        }
        try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:earth_fists", 4)) {
            noop = s.place(h.absolutePos(new BlockPos(2, 8, 2)), Blocks.AIR.defaultBlockState(), Direction.UP);
        }
        h.assertTrue(raised == 0 && raiseOut == EarthEditSession.Outcome.DEGRADED,
                "a raise over budget must degrade whole, got " + raised + " " + raiseOut);
        assertColumn(h, 6, 12, LAYERS, "an over-budget raise writes nothing");
        h.assertTrue(noop == EarthEditSession.Outcome.REFUSED, "placing air into air is no edit: " + noop);
        h.assertTrue(journalled(level, actor) == 0, "nothing may be journalled, got " + journalled(level, actor));
        h.succeed();
    }
}
