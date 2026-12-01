package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who armed each earth glyph in a dimension (SavedData via computeIfAbsent — no SavedData.Factory in 1.20.1). */
public final class EarthGlyphs extends SavedData {
    private static final String NAME = "avatarbending_earth_glyphs";
    private final Map<Long, UUID> owners = new HashMap<>();

    public static EarthGlyphs get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(EarthGlyphs::load, EarthGlyphs::new, NAME);
    }

    public void arm(BlockPos pos, UUID owner) {
        owners.put(pos.asLong(), owner);
        setDirty();
    }

    @Nullable
    public UUID owner(BlockPos pos) {
        return owners.get(pos.asLong());
    }

    public void disarm(BlockPos pos) {
        if (owners.remove(pos.asLong()) != null) setDirty();
    }

    static EarthGlyphs load(CompoundTag tag) {
        EarthGlyphs g = new EarthGlyphs();
        ListTag list = tag.getList("Glyphs", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            if (c.hasUUID("Owner")) g.owners.put(c.getLong("Pos"), c.getUUID("Owner"));
        }
        return g;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, UUID> e : owners.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putLong("Pos", e.getKey());
            c.putUUID("Owner", e.getValue());
            list.add(c);
        }
        tag.put("Glyphs", list);
        return tag;
    }
}
