package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EditJournalModel;
import com.avatarbending.core.earth.EditJournalModel.Entry;
import com.avatarbending.core.earth.EditJournalModel.Op;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The earth edit journal (earth spec 2.2, P-12), one per dimension. Every earth world edit is
 * recorded here by 3B's EarthWorldEdit. PERMANENT: kept for crash safety and
 * {@code /bending earth undo}; REVERTING (the Borrowed tier): restored on expiry, chunk unload,
 * dimension unload and server stop. Restores are state-and-NBT exact, skip positions changed by
 * someone else since, never destroy a block entity and never trigger neighbour drops.
 */
public final class EarthEditJournal extends SavedData {
    public static final String DATA_NAME = "avatarbending_earth_journal";
    /** UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE: no neighbour reactions, so nothing pops into items. */
    public static final int RESTORE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public static final int EXPIRY_CHECK_PERIOD = 20;

    public record Snapshot(BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState) {}

    private final EditJournalModel<Snapshot> model = new EditJournalModel<>();
    @Nullable
    private ServerLevel level;

    /** Also the DimensionDataStorage "create" supplier. */
    public EarthEditJournal() {}

    public static EarthEditJournal get(ServerLevel level) {
        EarthEditJournal journal = level.getDataStorage()
                .computeIfAbsent(EarthEditJournal::load, EarthEditJournal::new, DATA_NAME);
        journal.level = level;
        return journal;
    }

    /** Opens an operation using the configured tier: REVERTING gets an expiry, anything else never expires. */
    public long beginOperation(UUID owner, String abilityId) {
        long expiry = EditJournalModel.NEVER;
        if (level != null && EarthConfig.worldEdits() == EarthConfig.WorldEditMode.REVERTING) {
            expiry = level.getGameTime() + EarthConfig.borrowedDurationTicks();
        }
        return beginOperation(owner, abilityId, expiry);
    }

    /** Explicit expiry (game time), or {@link EditJournalModel#NEVER}. */
    public long beginOperation(UUID owner, String abilityId, long expiryTick) {
        long id = model.begin(owner, abilityId, expiryTick);
        setDirty();
        return id;
    }

    /** Call right after the block at {@code pos} was changed from oldState to newState. */
    public void record(long op, BlockPos pos, BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState) {
        Snapshot snapshot = new Snapshot(oldState, oldBeNbt == null ? null : oldBeNbt.copy(), newState);
        boolean ok = model.record(op, pos.asLong(), ChunkPos.asLong(pos), snapshot, EarthConfig.journalCapPerPlayer());
        if (!ok) {
            AvatarBending.LOGGER.error("Earth journal: record into unknown or finished operation {} at {}", op, pos);
        }
        setDirty();
    }

    public void endOperation(long op) {
        model.end(op);
        setDirty();
    }

    /** Admin undo: the owner's newest {@code count} operations. Returns blocks restored. */
    public int undo(ServerLevel level, UUID owner, int count) {
        return restoreOps(level, model.takeNewest(owner, count));
    }

    /** REVERTING cap reached: 3B degrades the ability to construct-only. Never true under PERMANENT. */
    public boolean atLiveCap(UUID owner) {
        return model.liveEntries(owner) >= EarthConfig.journalCapPerPlayer();
    }

    public int liveEntries(UUID owner) { return model.liveEntries(owner); }
    public int entries(UUID owner) { return model.entries(owner); }

    public int restoreExpired(ServerLevel level) {
        return restoreOps(level, model.takeExpired(level.getGameTime()));
    }

    /** Server stop / level unload: reverting entries in chunks that are loaded right now. */
    public int restoreLoadedReverting(ServerLevel level) {
        int restored = 0;
        boolean any = false;
        for (long chunk : List.copyOf(model.revertingChunks())) {
            if (!level.getChunkSource().hasChunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))) continue;
            for (Entry<Snapshot> e : model.takeRevertingInChunk(chunk)) {
                any = true;
                if (restoreEntry(level, BlockPos.of(e.pos()), e.payload())) restored++;
            }
        }
        if (any) setDirty();
        return restored;
    }

    /** ChunkEvent.Unload: write old states straight into the chunk before it is saved. */
    public int restoreUnloadingChunk(LevelChunk chunk) {
        List<Entry<Snapshot>> entries = model.takeRevertingInChunk(chunk.getPos().toLong());
        if (entries.isEmpty()) return 0;
        int restored = 0;
        for (Entry<Snapshot> e : entries) {
            if (restoreIntoChunk(chunk, BlockPos.of(e.pos()), e.payload())) restored++;
        }
        chunk.setUnsaved(true);
        setDirty();
        return restored;
    }

    /** Boot: roll back incomplete operations and restore leftover borrowed edits. */
    public int recoverOnLoad(ServerLevel level) {
        return restoreOps(level, model.takeForRecovery());
    }

    private int restoreOps(ServerLevel level, List<Op<Snapshot>> ops) {
        int restored = 0;
        for (Op<Snapshot> op : ops) {
            for (Entry<Snapshot> e : op.restoreOrder()) {
                if (restoreEntry(level, BlockPos.of(e.pos()), e.payload())) restored++;
            }
        }
        if (!ops.isEmpty()) setDirty();
        return restored;
    }

    static boolean restoreEntry(ServerLevel level, BlockPos pos, Snapshot s) {
        // BlockStates are interned: identity means "exactly what the edit left".
        if (level.getBlockState(pos) != s.newState()) return false;
        if (level.getBlockEntity(pos) != null) return false;
        level.setBlock(pos, s.oldState(), RESTORE_FLAGS);
        if (s.oldBeNbt() != null) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                be.load(s.oldBeNbt());
                be.setChanged();
                level.sendBlockUpdated(pos, s.oldState(), s.oldState(), Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    static boolean restoreIntoChunk(LevelChunk chunk, BlockPos pos, Snapshot s) {
        if (chunk.getBlockState(pos) != s.newState()) return false;
        if (chunk.getBlockEntity(pos) != null) return false;
        chunk.setBlockState(pos, s.oldState(), false);
        if (s.oldBeNbt() != null && s.oldState().hasBlockEntity()) {
            BlockEntity be = BlockEntity.loadStatic(pos, s.oldState(), s.oldBeNbt());
            if (be != null) chunk.setBlockEntity(be);
        }
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("next_id", model.nextId());
        ListTag ops = new ListTag();
        for (Op<Snapshot> op : model.ops()) {
            CompoundTag o = new CompoundTag();
            o.putLong("id", op.id());
            o.putUUID("owner", op.owner());
            o.putString("ability", op.abilityId());
            o.putLong("expiry", op.expiryTick());
            o.putBoolean("complete", op.complete());
            ListTag entries = new ListTag();
            for (Entry<Snapshot> e : op.entries()) {
                CompoundTag t = new CompoundTag();
                t.putLong("pos", e.pos());
                t.put("old", NbtUtils.writeBlockState(e.payload().oldState()));
                t.put("new", NbtUtils.writeBlockState(e.payload().newState()));
                if (e.payload().oldBeNbt() != null) t.put("be", e.payload().oldBeNbt().copy());
                entries.add(t);
            }
            o.put("entries", entries);
            ops.add(o);
        }
        tag.put("ops", ops);
        return tag;
    }

    public static EarthEditJournal load(CompoundTag tag) {
        EarthEditJournal journal = new EarthEditJournal();
        HolderGetter<Block> blocks = BuiltInRegistries.BLOCK.asLookup();
        ListTag ops = tag.getList("ops", Tag.TAG_COMPOUND);
        for (int i = 0; i < ops.size(); i++) {
            CompoundTag o = ops.getCompound(i);
            if (!o.hasUUID("owner")) continue;
            ListTag list = o.getList("entries", Tag.TAG_COMPOUND);
            List<Entry<Snapshot>> entries = new ArrayList<>();
            for (int j = 0; j < list.size(); j++) {
                CompoundTag t = list.getCompound(j);
                long pos = t.getLong("pos");
                Snapshot s = new Snapshot(
                        NbtUtils.readBlockState(blocks, t.getCompound("old")),
                        t.contains("be", Tag.TAG_COMPOUND) ? t.getCompound("be") : null,
                        NbtUtils.readBlockState(blocks, t.getCompound("new")));
                entries.add(new Entry<>(pos, ChunkPos.asLong(BlockPos.of(pos)), s));
            }
            journal.model.restore(o.getLong("id"), o.getUUID("owner"), o.getString("ability"),
                    o.getLong("expiry"), o.getBoolean("complete"), entries);
        }
        journal.model.restoreNextId(tag.getLong("next_id"));
        return journal;
    }
}
