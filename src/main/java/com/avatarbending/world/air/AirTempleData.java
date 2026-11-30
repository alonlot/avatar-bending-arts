package com.avatarbending.world.air;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * World-scoped air temple memory: who has performed an invented technique (the air scooter) for
 * a master seat (spec 4 stage 2). Stored once, in the overworld's data storage. 1.20.1 has no
 * SavedData.Factory; computeIfAbsent(load, create, name) is the verified API.
 */
public class AirTempleData extends SavedData {
    private static final String NAME = "avatarbending_air_temple";
    private static final int MAX_ENTRIES = 100_000;
    private final Set<UUID> inventors = new HashSet<>();

    public static AirTempleData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(AirTempleData::load, AirTempleData::new, NAME);
    }

    public boolean isInventor(UUID id) { return inventors.contains(id); }

    public boolean addInventor(UUID id) {
        boolean added = inventors.add(id);
        if (added) setDirty();
        return added;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (UUID id : inventors) list.add(NbtUtils.createUUID(id));
        tag.put("Inventors", list);
        return tag;
    }

    public static AirTempleData load(CompoundTag tag) {
        AirTempleData data = new AirTempleData();
        ListTag list = tag.getList("Inventors", Tag.TAG_INT_ARRAY);
        for (int i = 0; i < list.size() && i < MAX_ENTRIES; i++) {
            try {
                data.inventors.add(NbtUtils.loadUUID(list.get(i)));
            } catch (IllegalArgumentException ignored) {
                // a corrupt entry is skipped, never fatal
            }
        }
        return data;
    }
}
