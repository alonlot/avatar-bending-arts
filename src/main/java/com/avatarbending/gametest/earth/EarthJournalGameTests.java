package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EditJournalModel;
import com.avatarbending.world.earth.EarthEditJournal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthJournalGameTests {
    private static final String ABILITY = "avatarbending:earth_fists";

    private EarthJournalGameTests() {}

    private static boolean noItemsDropped(GameTestHelper helper) {
        // Only around the blocks these tests edit (rel x 0..6, z 0..4): a 20-block radius reached
        // into neighbouring plots, whose tests may legitimately drop items (it failed once all four
        // element suites ran together).
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(6, 3, 4))).inflate(2);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty();
    }

    @GameTest(template = "empty", batch = "earth_journal")
    public static void undoRestoresExactStateAndBlockEntityData(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();

        BlockPos relA = new BlockPos(2, 1, 2);
        BlockPos a = helper.absolutePos(relA);
        BlockState sideways = Blocks.DEEPSLATE.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        helper.setBlock(relA, sideways);

        BlockPos relB = new BlockPos(4, 1, 2);
        BlockPos b = helper.absolutePos(relB);
        helper.setBlock(relB, Blocks.CHEST);
        BlockState chestState = level.getBlockState(b);
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(b);
        chest.setItem(0, new ItemStack(Items.DIAMOND));
        CompoundTag chestNbt = chest.saveWithFullMetadata();
        chest.clearContent(); // so removing it below cannot spill anything

        long op = journal.beginOperation(owner, ABILITY, EditJournalModel.NEVER);
        helper.setBlock(relA, Blocks.AIR);
        journal.record(op, a, sideways, null, Blocks.AIR.defaultBlockState());
        helper.setBlock(relB, Blocks.AIR);
        journal.record(op, b, chestState, chestNbt, Blocks.AIR.defaultBlockState());
        journal.endOperation(op);

        int restored = journal.undo(level, owner, 1);
        helper.assertTrue(restored == 2, "undo must restore both blocks, restored " + restored);
        helper.assertTrue(level.getBlockState(a) == sideways, "deepslate must come back with axis=x, was " + level.getBlockState(a));
        BlockEntity be = level.getBlockEntity(b);
        helper.assertTrue(be instanceof ChestBlockEntity c && c.getItem(0).is(Items.DIAMOND),
                "the chest must come back with its diamond (NBT-exact restore)");
        helper.assertTrue(noItemsDropped(helper), "restoring must never drop items");
        helper.assertTrue(journal.entries(owner) == 0, "undone operations leave the journal");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_journal")
    public static void undoSkipsPositionsChangedSinceTheEdit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos rel = new BlockPos(2, 1, 2);
        BlockPos pos = helper.absolutePos(rel);
        helper.setBlock(rel, Blocks.STONE);

        long op = journal.beginOperation(owner, ABILITY, EditJournalModel.NEVER);
        helper.setBlock(rel, Blocks.AIR);
        journal.record(op, pos, Blocks.STONE.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        journal.endOperation(op);

        helper.setBlock(rel, Blocks.OAK_PLANKS); // someone built into the hole
        int restored = journal.undo(level, owner, 1);
        helper.assertTrue(restored == 0, "a changed position must be skipped, restored " + restored);
        helper.assertTrue(level.getBlockState(pos).is(Blocks.OAK_PLANKS), "the other player's block must survive");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_journal")
    public static void undoNeverKnocksAttachedBlocksIntoItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos rel = new BlockPos(3, 1, 3);
        BlockPos pos = helper.absolutePos(rel);

        long op = journal.beginOperation(owner, ABILITY, EditJournalModel.NEVER); // a raised pillar
        helper.setBlock(rel, Blocks.STONE);
        journal.record(op, pos, Blocks.AIR.defaultBlockState(), null, Blocks.STONE.defaultBlockState());
        journal.endOperation(op);
        helper.setBlock(rel.above(), Blocks.TORCH); // someone put a torch on the pillar

        helper.assertTrue(journal.undo(level, owner, 1) == 1, "the pillar block must be restored to air");
        helper.assertTrue(level.getBlockState(pos).isAir(), "pillar gone");
        helper.assertTrue(noItemsDropped(helper), "the torch must not pop into an item during a restore");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_journal")
    public static void aPoisonEntryIsSkippedAndTheRestOfTheUndoStillRuns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos relGood = new BlockPos(2, 1, 2);
        BlockPos good = helper.absolutePos(relGood);
        BlockPos relPoison = new BlockPos(4, 1, 2);
        BlockPos poison = helper.absolutePos(relPoison);
        helper.setBlock(relGood, Blocks.STONE);

        long op = journal.beginOperation(owner, ABILITY, EditJournalModel.NEVER);
        helper.setBlock(relGood, Blocks.AIR);
        journal.record(op, good, Blocks.STONE.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        // Poison: a null old state matches the air at its position, then throws inside setBlock.
        journal.record(op, poison, null, null, Blocks.AIR.defaultBlockState());
        journal.endOperation(op);

        int restored = journal.undo(level, owner, 1);
        helper.assertTrue(restored == 1, "the poison entry is skipped, the good one restored; restored " + restored);
        helper.assertTrue(level.getBlockState(good).is(Blocks.STONE), "entries after a poison entry must still restore");
        helper.assertTrue(journal.entries(owner) == 0, "a poison entry must not stay in the journal to loop on");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_journal", timeoutTicks = 200)
    public static void borrowedEditRevertsOnExpiryThroughTheLevelTick(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = EarthEditJournal.get(level); // real journal, real LevelTickEvent
        UUID owner = UUID.randomUUID();
        BlockPos rel = new BlockPos(5, 1, 5);
        BlockPos pos = helper.absolutePos(rel);
        helper.setBlock(rel, Blocks.CLAY); // not gravity-affected
        BlockState clay = level.getBlockState(pos);

        long op = journal.beginOperation(owner, "avatarbending:earth_wall", level.getGameTime() + 40);
        helper.setBlock(rel, Blocks.AIR);
        journal.record(op, pos, clay, null, Blocks.AIR.defaultBlockState());
        journal.endOperation(op);
        helper.assertTrue(journal.liveEntries(owner) == 1, "a borrowed edit is a live entry");

        // Expiry is +40 and the level tick only checks when gameTime % 20 == 0, so nothing can revert by +30.
        helper.runAfterDelay(30, () -> helper.assertTrue(level.getBlockState(pos).isAir(),
                "a borrowed edit must not revert before its expiry"));
        helper.succeedWhen(() -> {
            helper.assertTrue(level.getBlockState(pos) == clay, "borrowed clay must come back on expiry");
            helper.assertTrue(journal.liveEntries(owner) == 0, "expired entries leave the journal");
        });
    }

    @GameTest(template = "empty", batch = "earth_journal")
    public static void incompleteOperationRollsBackOnLoadButFinishedEditsStay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos relDone = new BlockPos(2, 1, 2);
        BlockPos done = helper.absolutePos(relDone);
        BlockPos relHalf = new BlockPos(4, 1, 2);
        BlockPos half = helper.absolutePos(relHalf);
        helper.setBlock(relDone, Blocks.STONE);
        helper.setBlock(relHalf, Blocks.DIRT);

        long finished = journal.beginOperation(owner, "avatarbending:rock_column", EditJournalModel.NEVER);
        helper.setBlock(relDone, Blocks.AIR);
        journal.record(finished, done, Blocks.STONE.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        journal.endOperation(finished);

        long inFlight = journal.beginOperation(owner, "avatarbending:earth_wave", EditJournalModel.NEVER);
        helper.setBlock(relHalf, Blocks.AIR);
        journal.record(inFlight, half, Blocks.DIRT.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        // crash: endOperation never runs; the journal is saved like this

        EarthEditJournal reloaded = EarthEditJournal.load(journal.save(new CompoundTag()));
        int rolledBack = reloaded.recoverOnLoad(level);
        helper.assertTrue(rolledBack == 1, "exactly the in-flight block rolls back, got " + rolledBack);
        helper.assertTrue(level.getBlockState(half).is(Blocks.DIRT), "the half-finished edit must be undone");
        helper.assertTrue(level.getBlockState(done).isAir(), "a completed permanent edit stays");
        helper.assertTrue(reloaded.entries(owner) == 1, "the completed edit is still journalled for undo");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_journal")
    public static void chunkUnloadWritesBorrowedBlocksBackIntoTheChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EarthEditJournal journal = new EarthEditJournal();
        UUID owner = UUID.randomUUID();
        BlockPos rel = new BlockPos(3, 1, 3);
        BlockPos borrowed = helper.absolutePos(rel);
        BlockPos permanent = borrowed.above(); // same column, same chunk
        helper.setBlock(rel, Blocks.CLAY);

        long rev = journal.beginOperation(owner, "avatarbending:earth_wall", level.getGameTime() + 100_000);
        helper.setBlock(rel, Blocks.AIR);
        journal.record(rev, borrowed, Blocks.CLAY.defaultBlockState(), null, Blocks.AIR.defaultBlockState());
        journal.endOperation(rev);

        long perm = journal.beginOperation(owner, "avatarbending:rock_column", EditJournalModel.NEVER);
        helper.setBlock(rel.above(), Blocks.STONE);
        journal.record(perm, permanent, Blocks.AIR.defaultBlockState(), null, Blocks.STONE.defaultBlockState());
        journal.endOperation(perm);

        helper.assertTrue(!journal.atLiveCap(owner), "one live entry is far below the cap");
        // The exact method the ChunkEvent.Unload handler calls, on the (still loaded) chunk.
        int restored = journal.restoreUnloadingChunk(level.getChunkAt(borrowed));
        helper.assertTrue(restored == 1, "only the borrowed block is restored, got " + restored);
        helper.assertTrue(level.getBlockState(borrowed).is(Blocks.CLAY), "borrowed clay must be back");
        helper.assertTrue(level.getBlockState(permanent).is(Blocks.STONE), "permanent edits survive chunk unload");
        helper.assertTrue(journal.liveEntries(owner) == 0 && journal.entries(owner) == 1, "bookkeeping");
        helper.succeed();
    }
}
