package com.avatarbending.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code net.minecraft.*}-facing side of persistence. The actual format is owned by
 * {@link BenderCodec}, which is Minecraft-free and unit tested directly; this class only
 * converts between its {@code Map<String, Object>} form and {@link CompoundTag}, so there is
 * exactly one implementation of the format itself.
 */
public class BenderData implements INBTSerializable<CompoundTag> {
    private final BenderState state = new BenderState();

    public BenderState state() { return state; }

    public static LazyOptional<BenderData> of(Player player) {
        return player.getCapability(BenderCapability.BENDER);
    }

    @Override
    public CompoundTag serializeNBT() {
        return toTag(BenderCodec.write(state));
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        applyTo(state, BenderCodec.read(toMap(tag)));
    }

    /** Copies every field BenderCodec.read produced onto the live, already-attached state. */
    private static void applyTo(BenderState state, BenderState restored) {
        state.forceElement(restored.getElement());
        state.setTier(restored.getTier());
        state.setBlueFireEnabled(restored.isBlueFireEnabled());
        state.restoreLearned(restored.getLearned());
        state.avatar().copyFrom(restored.avatar());
        state.restoreEquipped(restored.getEquipped());
        state.loadout().copyFrom(restored.loadout());
        state.chi().setMax(restored.chi().getMax());
        state.chi().setAbsolute(restored.chi().get());
        state.cooldowns().restore(restored.cooldowns().snapshot());
    }

    private static CompoundTag toTag(Map<String, Object> flat) {
        CompoundTag tag = new CompoundTag();
        tag.putString(BenderCodec.ELEMENT, String.valueOf(flat.get(BenderCodec.ELEMENT)));
        tag.putString(BenderCodec.TIER, String.valueOf(flat.get(BenderCodec.TIER)));
        tag.putString(BenderCodec.EQUIPPED, String.valueOf(flat.get(BenderCodec.EQUIPPED)));
        tag.putFloat(BenderCodec.CHI, ((Number) flat.get(BenderCodec.CHI)).floatValue());
        tag.putFloat(BenderCodec.CHI_MAX, ((Number) flat.get(BenderCodec.CHI_MAX)).floatValue());
        tag.putBoolean(BenderCodec.BLUE_FIRE, Boolean.TRUE.equals(flat.get(BenderCodec.BLUE_FIRE)));

        ListTag learned = new ListTag();
        Object learnedObj = flat.get(BenderCodec.LEARNED);
        if (learnedObj instanceof List<?> list) {
            list.forEach(id -> learned.add(StringTag.valueOf(String.valueOf(id))));
        }
        tag.put(BenderCodec.LEARNED, learned);

        CompoundTag cooldowns = new CompoundTag();
        Object cooldownsObj = flat.get(BenderCodec.COOLDOWNS);
        if (cooldownsObj instanceof Map<?, ?> map) {
            map.forEach((k, v) -> { if (v instanceof Number n) cooldowns.putInt(String.valueOf(k), n.intValue()); });
        }
        tag.put(BenderCodec.COOLDOWNS, cooldowns);
        if (flat.get(BenderCodec.AVATAR) instanceof Map<?, ?> avatar) tag.put(BenderCodec.AVATAR, mapToTag(avatar));
        if (flat.get(BenderCodec.LOADOUT) instanceof Map<?, ?> lo) tag.put(BenderCodec.LOADOUT, mapToTag(lo));
        return tag;
    }

    /** NPC/Avatar lane: a nested map of strings, numbers, booleans and maps (the Avatar's data). */
    private static CompoundTag mapToTag(Map<?, ?> map) {
        CompoundTag tag = new CompoundTag();
        map.forEach((k, v) -> {
            String key = String.valueOf(k);
            if (v instanceof Boolean b) tag.putBoolean(key, b);
            else if (v instanceof Long l) tag.putLong(key, l);
            else if (v instanceof Number n) tag.putInt(key, n.intValue());
            else if (v instanceof Map<?, ?> m) tag.put(key, mapToTag(m));
            else if (v != null) tag.putString(key, String.valueOf(v));
        });
        return tag;
    }

    private static Map<String, Object> tagToMap(CompoundTag tag) {
        Map<String, Object> out = new HashMap<>();
        for (String key : tag.getAllKeys()) {
            var t = tag.get(key);
            if (t instanceof CompoundTag c) out.put(key, tagToMap(c));
            else if (t instanceof net.minecraft.nbt.ByteTag b) out.put(key, b.getAsByte() != 0);
            else if (t instanceof net.minecraft.nbt.LongTag l) out.put(key, l.getAsLong());
            else if (t instanceof net.minecraft.nbt.NumericTag n) out.put(key, n.getAsInt());
            else if (t != null) out.put(key, t.getAsString());
        }
        return out;
    }

    /**
     * Only includes a key when the tag actually has it, so a partial/legacy tag maps onto a
     * partial {@code Map} - matching what {@link BenderCodec#read} already expects for a
     * missing field (fall back to a sensible default) rather than feeding it a manufactured
     * zero/empty value that would look like real data.
     */
    private static Map<String, Object> toMap(CompoundTag tag) {
        Map<String, Object> flat = new HashMap<>();
        if (tag.contains(BenderCodec.ELEMENT)) flat.put(BenderCodec.ELEMENT, tag.getString(BenderCodec.ELEMENT));
        if (tag.contains(BenderCodec.TIER)) flat.put(BenderCodec.TIER, tag.getString(BenderCodec.TIER));
        if (tag.contains(BenderCodec.EQUIPPED)) flat.put(BenderCodec.EQUIPPED, tag.getString(BenderCodec.EQUIPPED));
        if (tag.contains(BenderCodec.CHI)) flat.put(BenderCodec.CHI, tag.getFloat(BenderCodec.CHI));
        if (tag.contains(BenderCodec.CHI_MAX)) flat.put(BenderCodec.CHI_MAX, tag.getFloat(BenderCodec.CHI_MAX));
        if (tag.contains(BenderCodec.BLUE_FIRE)) flat.put(BenderCodec.BLUE_FIRE, tag.getBoolean(BenderCodec.BLUE_FIRE));

        if (tag.contains(BenderCodec.LEARNED)) {
            List<String> learned = new ArrayList<>();
            ListTag list = tag.getList(BenderCodec.LEARNED, 8); // 8 = string tag
            for (int i = 0; i < list.size(); i++) learned.add(list.getString(i));
            flat.put(BenderCodec.LEARNED, learned);
        }

        if (tag.contains(BenderCodec.COOLDOWNS)) {
            Map<String, Object> cooldowns = new HashMap<>();
            CompoundTag cdTag = tag.getCompound(BenderCodec.COOLDOWNS);
            for (String key : cdTag.getAllKeys()) cooldowns.put(key, cdTag.getInt(key));
            flat.put(BenderCodec.COOLDOWNS, cooldowns);
        }
        if (tag.contains(BenderCodec.AVATAR)) flat.put(BenderCodec.AVATAR, tagToMap(tag.getCompound(BenderCodec.AVATAR)));
        if (tag.contains(BenderCodec.LOADOUT)) flat.put(BenderCodec.LOADOUT, tagToMap(tag.getCompound(BenderCodec.LOADOUT)));
        return flat;
    }
}
