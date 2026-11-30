package com.avatarbending.culture.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/**
 * Whether this world's Spirit Oasis has already given its one vial (water spec 3 and 5).
 * Stored in the overworld's data storage so it is one per world, not one per oasis.
 * 1.20.1 has no SavedData.Factory: DimensionDataStorage.computeIfAbsent(load, create, name).
 */
public class SpiritOasisSpringData extends SavedData {
    public static final String NAME = "avatarbending_spirit_oasis_vial";

    private UUID claimedBy;
    private String claimedName = "";

    public static SpiritOasisSpringData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(SpiritOasisSpringData::load, SpiritOasisSpringData::new, NAME);
    }

    public static SpiritOasisSpringData load(CompoundTag tag) {
        SpiritOasisSpringData data = new SpiritOasisSpringData();
        if (tag.hasUUID("ClaimedBy")) data.claimedBy = tag.getUUID("ClaimedBy");
        data.claimedName = tag.getString("ClaimedName");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (claimedBy != null) tag.putUUID("ClaimedBy", claimedBy);
        tag.putString("ClaimedName", claimedName);
        return tag;
    }

    public boolean isClaimed() { return claimedBy != null; }
    public UUID claimedBy() { return claimedBy; }
    public String claimedName() { return claimedName; }

    public void claim(UUID player, String name) {
        claimedBy = player;
        claimedName = name == null ? "" : name;
        setDirty();
    }

    /** Clears the claim (operators and tests). */
    public void reset() {
        claimedBy = null;
        claimedName = "";
        setDirty();
    }
}
