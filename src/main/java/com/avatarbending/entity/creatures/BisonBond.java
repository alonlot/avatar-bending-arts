package com.avatarbending.entity.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Who is bonded to which flying bison, and where that bison was last seen (creatures spec 3.1:
 * Bonding Day, the whistle call across distance). World saved data in the overworld's storage.
 *
 * <p>One living bond per player (the spec's "one-time choice"): a bond is recorded when a bison
 * bonds and released when it dies. The record also carries the bison's dimension and last block
 * position, refreshed by the bison every few seconds and when its chunk unloads, so a whistle can
 * find a bison that is not loaded.
 */
public final class BisonBond extends SavedData {
    public static final String NAME = "avatarbending_bison_bonds";

    /** One bond. */
    public record Entry(UUID owner, UUID bison, ResourceKey<Level> dimension, BlockPos lastPos) {}

    private final Map<UUID, Entry> byOwner = new LinkedHashMap<>();

    public static BisonBond get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BisonBond::load, BisonBond::new, NAME);
    }

    public Optional<Entry> forOwner(UUID owner) {
        return Optional.ofNullable(byOwner.get(owner));
    }

    public Optional<Entry> forBison(UUID bison) {
        return byOwner.values().stream().filter(e -> e.bison().equals(bison)).findFirst();
    }

    /** Records a new bond, replacing any record of that owner. */
    public void bond(UUID owner, UUID bison, ResourceKey<Level> dimension, BlockPos pos) {
        byOwner.values().removeIf(e -> e.bison().equals(bison));
        byOwner.put(owner, new Entry(owner, bison, dimension, pos.immutable()));
        setDirty();
    }

    /** Refreshes where a bonded bison is. No-op for a bison nobody is bonded to. */
    public void update(UUID bison, ResourceKey<Level> dimension, BlockPos pos) {
        forBison(bison).ifPresent(e -> {
            if (!e.dimension().equals(dimension) || !e.lastPos().equals(pos)) {
                byOwner.put(e.owner(), new Entry(e.owner(), bison, dimension, pos.immutable()));
                setDirty();
            }
        });
    }

    /** Ends the bond of a bison (it died, or it is lost). */
    public void release(UUID bison) {
        if (byOwner.values().removeIf(e -> e.bison().equals(bison))) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry e : byOwner.values()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("Owner", e.owner());
            t.putUUID("Bison", e.bison());
            t.putString("Dimension", e.dimension().location().toString());
            t.putLong("Pos", e.lastPos().asLong());
            list.add(t);
        }
        tag.put("Bonds", list);
        return tag;
    }

    public static BisonBond load(CompoundTag tag) {
        BisonBond data = new BisonBond();
        for (Tag raw : tag.getList("Bonds", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dimension"));
            if (dim == null || !t.hasUUID("Owner") || !t.hasUUID("Bison")) continue;
            data.byOwner.put(t.getUUID("Owner"), new Entry(t.getUUID("Owner"), t.getUUID("Bison"),
                    ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(t.getLong("Pos"))));
        }
        return data;
    }
}
