package com.avatarbending.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The persistence format for {@link BenderState}, expressed over plain maps so it is testable
 * without Minecraft. {@code BenderData} translates between this and {@code CompoundTag}.
 */
public final class BenderCodec {
    public static final String ELEMENT   = "element";
    public static final String TIER      = "tier";
    public static final String LEARNED   = "learned";
    public static final String EQUIPPED  = "equipped";
    public static final String CHI       = "chi";
    public static final String CHI_MAX   = "chiMax";
    public static final String COOLDOWNS = "cooldowns";
    public static final String BLUE_FIRE = "blueFire";
    /** NPC/Avatar lane: the Avatar's data, written only when it differs from the default. */
    public static final String AVATAR    = "avatar";

    /** Ability lane: the ability bar, written only when it differs from the default. */
    public static final String LOADOUT   = "loadout";

    private BenderCodec() {}

    public static Map<String, Object> write(BenderState state) {
        Map<String, Object> out = new HashMap<>();
        out.put(ELEMENT, state.getElement().getSerializedName());
        out.put(TIER, state.getTier().getSerializedName());
        out.put(LEARNED, new ArrayList<>(state.getLearned()));
        out.put(EQUIPPED, state.getEquipped());
        out.put(CHI, state.chi().get());
        out.put(CHI_MAX, state.chi().getMax());
        out.put(COOLDOWNS, state.cooldowns().snapshot());
        out.put(BLUE_FIRE, state.isBlueFireEnabled());
        if (!state.avatar().isDefault()) out.put(AVATAR, state.avatar().write());
        if (!state.loadout().isDefault()) out.put(LOADOUT, state.loadout().write());
        return out;
    }

    @SuppressWarnings("unchecked")
    public static BenderState read(Map<String, Object> in) {
        BenderState state = new BenderState();
        state.forceElement(Element.byName((String) in.get(ELEMENT)));
        state.setTier(MasteryTier.byName((String) in.get(TIER)));

        // Old saves have no such key: absent (or not a Boolean) loads as false, i.e. orange fire.
        state.setBlueFireEnabled(in.get(BLUE_FIRE) instanceof Boolean b && b);
        // Old saves have no avatar key: not the Avatar.
        if (in.get(AVATAR) instanceof Map<?, ?> av) state.avatar().read((Map<String, Object>) av);

        Object learned = in.get(LEARNED);
        if (learned instanceof List<?> list) {
            Set<String> ids = new LinkedHashSet<>();
            for (Object o : list) ids.add(String.valueOf(o));
            state.restoreLearned(ids);
        }

        state.restoreEquipped((String) in.getOrDefault(EQUIPPED, ""));

        // Old saves have no loadout key: defaults (the server fills the bar before its next sync).
        if (in.get(LOADOUT) instanceof Map<?, ?> lo) state.loadout().read(lo);

        Object chiMax = in.get(CHI_MAX);
        if (chiMax instanceof Number n) state.chi().setMax(n.floatValue());
        Object chi = in.get(CHI);
        state.chi().setAbsolute(chi instanceof Number n ? n.floatValue() : state.chi().getMax());

        Object cd = in.get(COOLDOWNS);
        if (cd instanceof Map<?, ?> map) {
            Map<String, Integer> restored = new HashMap<>();
            map.forEach((k, v) -> {
                if (v instanceof Number n) restored.put(String.valueOf(k), n.intValue());
            });
            state.cooldowns().restore(restored);
        }
        return state;
    }
}
