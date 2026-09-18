package com.avatarbending.core.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Stores a player's {@link WaterProfile} at
 * {@code getPersistentData()/PlayerPersisted/avatarbending_water} (ruling P-11). Forge's patched
 * {@code ServerPlayer.restoreFrom} copies the whole {@code PlayerPersisted} compound to the new
 * player before firing {@code PlayerEvent.Clone}, on death and on End return alike, so no clone
 * handler is needed; {@code Entity.saveWithoutId} writes it under {@code ForgeData}. The format is
 * owned by WaterProfile.write/read; this class only converts to and from CompoundTag.
 */
public final class WaterProfiles {
    public static final String KEY = "avatarbending_water";

    private WaterProfiles() {}

    /** A fresh copy; mutate it and call {@link #save} to persist. */
    public static WaterProfile get(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return fromTag(persisted.getCompound(KEY));
    }

    public static void save(ServerPlayer player, WaterProfile profile) {
        CompoundTag root = player.getPersistentData();
        // getCompound returns the live child when present, or a new detached tag when absent,
        // so always put it back.
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(KEY, toTag(profile));
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static CompoundTag toTag(WaterProfile profile) {
        Map<String, Object> flat = profile.write();
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(WaterProfile.BLOODBENDER, (Boolean) flat.get(WaterProfile.BLOODBENDER));
        tag.putLong(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY,
                ((Number) flat.get(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY)).longValue());
        tag.putLong(WaterProfile.OASIS_BLESSING_UNTIL,
                ((Number) flat.get(WaterProfile.OASIS_BLESSING_UNTIL)).longValue());
        tag.putLong(WaterProfile.PUSH_PULL_WINDOW_UNTIL,
                ((Number) flat.get(WaterProfile.PUSH_PULL_WINDOW_UNTIL)).longValue());
        tag.putString(WaterProfile.ICE_DODGING_MARK, (String) flat.get(WaterProfile.ICE_DODGING_MARK));
        if (flat.get(WaterProfile.BETROTHED_TO) instanceof String partner) {
            tag.putString(WaterProfile.BETROTHED_TO, partner);
        }
        tag.putBoolean(WaterProfile.WATER_SKIN_GRANTED, (Boolean) flat.get(WaterProfile.WATER_SKIN_GRANTED));
        return tag;
    }

    /** Only keys the tag actually has reach the map, so missing fields take WaterProfile's defaults. */
    public static WaterProfile fromTag(CompoundTag tag) {
        Map<String, Object> flat = new HashMap<>();
        if (tag.contains(WaterProfile.BLOODBENDER)) {
            flat.put(WaterProfile.BLOODBENDER, tag.getBoolean(WaterProfile.BLOODBENDER));
        }
        for (String key : new String[] {WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY,
                WaterProfile.OASIS_BLESSING_UNTIL, WaterProfile.PUSH_PULL_WINDOW_UNTIL}) {
            if (tag.contains(key)) flat.put(key, tag.getLong(key));
        }
        if (tag.contains(WaterProfile.ICE_DODGING_MARK)) {
            flat.put(WaterProfile.ICE_DODGING_MARK, tag.getString(WaterProfile.ICE_DODGING_MARK));
        }
        if (tag.contains(WaterProfile.BETROTHED_TO)) {
            flat.put(WaterProfile.BETROTHED_TO, tag.getString(WaterProfile.BETROTHED_TO));
        }
        if (tag.contains(WaterProfile.WATER_SKIN_GRANTED)) {
            flat.put(WaterProfile.WATER_SKIN_GRANTED, tag.getBoolean(WaterProfile.WATER_SKIN_GRANTED));
        }
        return WaterProfile.read(flat);
    }
}
