package com.avatarbending.worldgen.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-dimension persistence of every in-flight Dancing Dragon attempt. Attempts are keyed by
 * the chamber's pedestal position and then by the performer's UUID. {@link ServerLevel#getDataStorage()}
 * is already per dimension, so positions never collide across dimensions.
 *
 * <p>Ruling R16: progress belongs to the performer. Another player cannot finish or reset
 * someone else's form, and two players can perform side by side in one chamber.
 *
 * <p>Ruling R3: 1.20.1 has no {@code SavedData.Factory}; this uses
 * {@code DimensionDataStorage.computeIfAbsent(load, create, name)}.
 */
public class DancingDragonTrialData extends SavedData {
    public static final String NAME = "avatarbending_dancing_dragon";

    /** One chamber's in-progress attempts, one {@link DragonSequence} per performer. */
    public static final class Progress {
        private final Map<UUID, DragonSequence> byPerformer = new HashMap<>();

        public DragonSequence sequenceFor(UUID performer) {
            return byPerformer.computeIfAbsent(performer, u -> new DragonSequence());
        }
    }

    private final Map<BlockPos, Progress> byPedestal = new HashMap<>();

    public Progress progressFor(BlockPos pedestal) {
        return byPedestal.computeIfAbsent(pedestal.immutable(), p -> new Progress());
    }

    public static DancingDragonTrialData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                DancingDragonTrialData::load, DancingDragonTrialData::new, NAME);
    }

    /** Only attempts with progress > 0 are written, so idle entries (never started, reset,
     *  or completed) do not accumulate in the save forever. */
    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        byPedestal.forEach((pos, progress) -> progress.byPerformer.forEach((uuid, seq) -> {
            if (seq.progress() <= 0) return;
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", pos.asLong());
            entry.putUUID("player", uuid);
            entry.putInt("progress", seq.progress());
            entry.putLong("lastStepTick", seq.lastStepTick());
            list.add(entry);
        }));
        tag.put("attempts", list);
        return tag;
    }

    /** Restores progress and the last step's game tick (game time persists with the world,
     *  so the gap rule still applies across a restart). */
    public static DancingDragonTrialData load(CompoundTag tag) {
        DancingDragonTrialData data = new DancingDragonTrialData();
        ListTag list = tag.getList("attempts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!entry.hasUUID("player")) continue;
            data.progressFor(BlockPos.of(entry.getLong("pos")))
                    .sequenceFor(entry.getUUID("player"))
                    .restore(entry.getInt("progress"), entry.getLong("lastStepTick"));
        }
        return data;
    }
}
