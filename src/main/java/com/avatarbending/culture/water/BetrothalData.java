package com.avatarbending.culture.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Death-location markers for betrothed partners (water spec 6), keyed by the partner who
 * should receive them, stored world-wide so an offline partner receives theirs on login.
 */
public class BetrothalData extends SavedData {
    public static final String NAME = "avatarbending_betrothal_markers";

    public record Marker(String fallenName, int x, int y, int z, String dimension, long gameTime) {}

    private final Map<UUID, Marker> markers = new HashMap<>();
    private final Set<UUID> undelivered = new HashSet<>();

    public static BetrothalData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BetrothalData::load, BetrothalData::new, NAME);
    }

    public static BetrothalData load(CompoundTag tag) {
        BetrothalData data = new BetrothalData();
        ListTag list = tag.getList("Markers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag m = list.getCompound(i);
            UUID partner = m.getUUID("Partner");
            data.markers.put(partner, new Marker(m.getString("Fallen"), m.getInt("X"), m.getInt("Y"), m.getInt("Z"),
                    m.getString("Dimension"), m.getLong("Time")));
            if (m.getBoolean("Undelivered")) data.undelivered.add(partner);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        markers.forEach((partner, marker) -> {
            CompoundTag m = new CompoundTag();
            m.putUUID("Partner", partner);
            m.putString("Fallen", marker.fallenName());
            m.putInt("X", marker.x());
            m.putInt("Y", marker.y());
            m.putInt("Z", marker.z());
            m.putString("Dimension", marker.dimension());
            m.putLong("Time", marker.gameTime());
            m.putBoolean("Undelivered", undelivered.contains(partner));
            list.add(m);
        });
        tag.put("Markers", list);
        return tag;
    }

    public Optional<Marker> markerFor(UUID partner) {
        return Optional.ofNullable(markers.get(partner));
    }

    public void setMarker(UUID partner, Marker marker) {
        markers.put(partner, marker);
        undelivered.add(partner);
        setDirty();
    }

    /** True once, the first time a pending marker is handed to its partner. */
    public boolean takeUndelivered(UUID partner) {
        boolean pending = undelivered.remove(partner);
        if (pending) setDirty();
        return pending;
    }
}
