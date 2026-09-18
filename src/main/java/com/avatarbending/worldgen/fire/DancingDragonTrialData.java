package com.avatarbending.worldgen.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-dimension persistence of every sunstone chamber's in-flight Dancing Dragon attempt,
 * keyed by that chamber's pedestal position. {@link ServerLevel#getDataStorage()} is already
 * per dimension, so positions never collide across dimensions.
 *
 * <p>Ruling R3: 1.20.1 has no {@code SavedData.Factory}; this uses
 * {@code DimensionDataStorage.computeIfAbsent(load, create, name)}.
 */
public class DancingDragonTrialData extends SavedData {
    public static final String NAME = "avatarbending_dancing_dragon";

    /** One chamber's in-progress attempt, keyed by that chamber's pedestal position. */
    public static final class Progress {
        public final DragonSequence sequence = new DragonSequence();
    }

    private final Map<BlockPos, Progress> byPedestal = new HashMap<>();

    public Progress progressFor(BlockPos pedestal) {
        return byPedestal.computeIfAbsent(pedestal.immutable(), p -> new Progress());
    }

    public static DancingDragonTrialData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                DancingDragonTrialData::load, DancingDragonTrialData::new, NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        byPedestal.forEach((pos, progress) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", pos.asLong());
            entry.putInt("progress", progress.sequence.progress());
            entry.putLong("lastStepTick", progress.sequence.lastStepTick());
            list.add(entry);
        });
        tag.put("chambers", list);
        return tag;
    }

    /** Restores progress and the last step's game tick (game time persists with the world,
     *  so the gap rule still applies across a restart). */
    public static DancingDragonTrialData load(CompoundTag tag) {
        DancingDragonTrialData data = new DancingDragonTrialData();
        ListTag list = tag.getList("chambers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            Progress progress = new Progress();
            progress.sequence.restore(entry.getInt("progress"), entry.getLong("lastStepTick"));
            data.byPedestal.put(BlockPos.of(entry.getLong("pos")), progress);
        }
        return data;
    }
}
