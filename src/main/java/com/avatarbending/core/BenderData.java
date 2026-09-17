package com.avatarbending.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class BenderData implements INBTSerializable<CompoundTag> {
    private final BenderState state = new BenderState();

    public BenderState state() { return state; }

    public static LazyOptional<BenderData> of(Player player) {
        return player.getCapability(BenderCapability.BENDER);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString(BenderCodec.ELEMENT, state.getElement().getSerializedName());
        tag.putString(BenderCodec.TIER, state.getTier().getSerializedName());
        tag.putString(BenderCodec.EQUIPPED, state.getEquipped());
        tag.putFloat(BenderCodec.CHI, state.chi().get());
        tag.putFloat(BenderCodec.CHI_MAX, state.chi().getMax());

        ListTag learned = new ListTag();
        state.getLearned().forEach(id -> learned.add(StringTag.valueOf(id)));
        tag.put(BenderCodec.LEARNED, learned);

        CompoundTag cooldowns = new CompoundTag();
        state.cooldowns().snapshot().forEach(cooldowns::putInt);
        tag.put(BenderCodec.COOLDOWNS, cooldowns);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        state.forceElement(Element.byName(tag.getString(BenderCodec.ELEMENT)));
        state.setTier(MasteryTier.byName(tag.getString(BenderCodec.TIER)));

        Set<String> learned = new LinkedHashSet<>();
        ListTag list = tag.getList(BenderCodec.LEARNED, 8); // 8 = string tag
        for (int i = 0; i < list.size(); i++) learned.add(list.getString(i));
        state.restoreLearned(learned);

        state.restoreEquipped(tag.getString(BenderCodec.EQUIPPED));

        if (tag.contains(BenderCodec.CHI_MAX)) state.chi().setMax(tag.getFloat(BenderCodec.CHI_MAX));
        state.chi().setAbsolute(tag.contains(BenderCodec.CHI)
                ? tag.getFloat(BenderCodec.CHI) : state.chi().getMax());

        CompoundTag cooldowns = tag.getCompound(BenderCodec.COOLDOWNS);
        Map<String, Integer> restored = new HashMap<>();
        for (String key : cooldowns.getAllKeys()) restored.put(key, cooldowns.getInt(key));
        state.cooldowns().restore(restored);
    }
}
