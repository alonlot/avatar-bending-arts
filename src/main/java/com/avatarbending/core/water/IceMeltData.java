package com.avatarbending.core.water;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.List;

/**
 * Per-dimension {@link SavedData} holding every scheduled melt (D2, ruling R-D3), so placed ice
 * melts back even across a restart. Obtained through
 * {@code DimensionDataStorage.computeIfAbsent(load, create, name)} — 1.20.1 has no
 * {@code SavedData.Factory} (CONTROLLER_RULES known fact).
 */
public final class IceMeltData extends SavedData {
    public static final String NAME = "avatarbending_ice_melt";

    private final MeltQueue queue = new MeltQueue();

    public static IceMeltData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(IceMeltData::load, IceMeltData::new, NAME);
    }

    public static IceMeltData load(CompoundTag tag) {
        IceMeltData data = new IceMeltData();
        ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            data.queue.schedule(e.getLong("Pos"), e.getLong("Due"), e.getBoolean("Water"), e.getBoolean("Packed"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (MeltQueue.Entry entry : queue.entries()) {
            CompoundTag e = new CompoundTag();
            e.putLong("Pos", entry.pos());
            e.putLong("Due", entry.dueTick());
            e.putBoolean("Water", entry.revertToWater());
            if (entry.packed()) e.putBoolean("Packed", true);
            list.add(e);
        }
        tag.put("Entries", list);
        return tag;
    }

    public void schedule(BlockPos pos, long dueTick, boolean revertToWater) {
        schedule(pos, dueTick, revertToWater, false);
    }

    /** @param packed the placed block is packed ice (else plain ice); only that exact block melts */
    public void schedule(BlockPos pos, long dueTick, boolean revertToWater, boolean packed) {
        queue.schedule(pos.asLong(), dueTick, revertToWater, packed);
        setDirty();
    }

    public void cancel(BlockPos pos) {
        if (queue.cancel(pos.asLong())) setDirty();
    }

    public boolean isScheduled(BlockPos pos) { return queue.isScheduled(pos.asLong()); }

    public List<MeltQueue.Entry> pollDue(long now, int max) {
        List<MeltQueue.Entry> due = queue.pollDue(now, max);
        if (!due.isEmpty()) setDirty();
        return due;
    }

    public MeltQueue queue() { return queue; }

    /** Drops every scheduled melt (GameTest hygiene: batches share one level). */
    public void clear() {
        if (queue.size() > 0) setDirty();
        queue.clear();
    }
}
