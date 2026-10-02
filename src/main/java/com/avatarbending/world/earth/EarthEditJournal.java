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
import net.minecraft.resources.ResourceLocation;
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
        // What the world actually holds now is what a restore must find (BlockStates are interned).
        BlockState actualNew = level != null ? level.getBlockState(pos) : newState;
        Snapshot snapshot = new Snapshot(oldState, oldBeNbt == null ? null : oldBeNbt.copy(), actualNew);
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
        return restoreOps(bind(level), model.takeNewest(owner, count));
    }

    /** The journal belongs to one dimension: adopt the first level seen, reject any other. */
    private ServerLevel bind(ServerLevel passed) {
        if (this.level == null) {
            this.level = passed;
        } else if (this.level != passed) {
            throw new IllegalArgumentException("Earth journal belongs to " + this.level.dimension().location()
                    + " but was used with " + passed.dimension().location());
        }
        return this.level;
    }

    /** REVERTING cap reached: 3B degrades the ability to construct-only. Never true under PERMANENT. */
    public boolean atLiveCap(UUID owner) {
        return model.liveEntries(owner) >= EarthConfig.journalCapPerPlayer();
    }

    public int liveEntries(UUID owner) { return model.liveEntries(owner); }
    public int entries(UUID owner) { return model.entries(owner); }

    public int restoreExpired(ServerLevel level) {
        ServerLevel lvl = bind(level);
        return restoreOps(lvl, model.takeExpired(lvl.getGameTime()));
    }

    /** Server stop / level unload: reverting entries in chunks that are loaded right now. */
    public int restoreLoadedReverting(ServerLevel level) {
        ServerLevel lvl = bind(level);
        int restored = 0;
        boolean any = false;
        for (long chunk : List.copyOf(model.revertingChunks())) {
            if (!lvl.getChunkSource().hasChunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))) continue;
            for (Entry<Snapshot> e : model.takeRevertingInChunk(chunk, EarthEditJournal::yOf)) {
                any = true;
                if (safeRestoreEntry(lvl, e)) restored++;
            }
        }
        if (any) setDirty();
        return restored;
    }

    /** ChunkEvent.Unload: write old states straight into the chunk before it is saved. */
    public int restoreUnloadingChunk(LevelChunk chunk) {
        List<Entry<Snapshot>> entries = model.takeRevertingInChunk(chunk.getPos().toLong(), EarthEditJournal::yOf);
        if (entries.isEmpty()) return 0;
        int restored = 0;
        for (Entry<Snapshot> e : entries) {
            try {
                if (restoreIntoChunk(chunk, BlockPos.of(e.pos()), e.payload())) restored++;
            } catch (Exception ex) {
                logPoison(e, ex);
            }
        }
        chunk.setUnsaved(true);
        setDirty();
        return restored;
    }

    /** Boot: roll back incomplete operations and restore leftover borrowed edits. */
    public int recoverOnLoad(ServerLevel level) {
        return restoreOps(bind(level), model.takeForRecovery());
    }

    private int restoreOps(ServerLevel lvl, List<Op<Snapshot>> ops) {
        int restored = 0;
        for (Op<Snapshot> op : ops) {
            for (Entry<Snapshot> e : op.restoreOrder(EarthEditJournal::yOf)) {
                if (safeRestoreEntry(lvl, e)) restored++;
            }
        }
        if (!ops.isEmpty()) setDirty();
        return restored;
    }

    private static int yOf(long packedPos) {
        return BlockPos.getY(packedPos);
    }

    /** One bad entry must never take the server down or loop a boot: log it, count it as skipped, go on. */
    private static boolean safeRestoreEntry(ServerLevel lvl, Entry<Snapshot> e) {
        try {
            return restoreEntry(lvl, BlockPos.of(e.pos()), e.payload());
        } catch (Exception ex) {
            logPoison(e, ex);
            return false;
        }
    }

    private static void logPoison(Entry<Snapshot> e, Exception ex) {
        Snapshot s = e.payload();
        AvatarBending.LOGGER.error("Earth journal: skipping entry that failed to restore: pos={} ability={}"
                        + " old={} new={}", BlockPos.of(e.pos()), e.abilityId(),
                s == null ? null : s.oldState(), s == null ? null : s.newState(), ex);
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

    static boolean restoreIntoChunk(@Nullable LevelChunk chunk, BlockPos pos, @Nullable Snapshot s) {
        if (chunk == null || s == null || s.oldState() == null || s.newState() == null) return false;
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
            String ability = o.getString("ability");
            if (!o.hasUUID("owner")) {
                AvatarBending.LOGGER.error("Earth journal: dropping operation {} ({}) with no owner UUID",
                        o.getLong("id"), ability);
                continue;
            }
            ListTag list = o.getList("entries", Tag.TAG_COMPOUND);
            List<Entry<Snapshot>> entries = new ArrayList<>();
            for (int j = 0; j < list.size(); j++) {
                CompoundTag t = list.getCompound(j);
                long pos = t.getLong("pos");
                try {
                    BlockState oldState = readState(blocks, t.getCompound("old"));
                    BlockState newState = readState(blocks, t.getCompound("new"));
                    if (oldState == null || newState == null) {
                        AvatarBending.LOGGER.error("Earth journal: dropping entry at {} ({}): block id missing from"
                                + " the registry (old={}, new={})", BlockPos.of(pos), ability,
                                t.getCompound("old").getString("Name"), t.getCompound("new").getString("Name"));
                        continue;
                    }
                    Snapshot s = new Snapshot(oldState,
                            t.contains("be", Tag.TAG_COMPOUND) ? t.getCompound("be") : null, newState);
                    entries.add(new Entry<>(pos, ChunkPos.asLong(BlockPos.of(pos)), s, ability));
                } catch (Exception ex) {
                    AvatarBending.LOGGER.error("Earth journal: dropping unreadable entry at {} ({})",
                            BlockPos.of(pos), ability, ex);
                }
            }
            journal.model.restore(o.getLong("id"), o.getUUID("owner"), ability,
                    o.getLong("expiry"), o.getBoolean("complete"), entries);
        }
        journal.model.restoreNextId(tag.getLong("next_id"));
        return journal;
    }

    /** NbtUtils.readBlockState turns an unknown block into air silently; here it is an error instead. */
    @Nullable
    private static BlockState readState(HolderGetter<Block> blocks, CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Name"));
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) return null;
        return NbtUtils.readBlockState(blocks, tag);
    }
}
