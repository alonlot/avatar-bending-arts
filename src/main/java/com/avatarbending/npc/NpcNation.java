package com.avatarbending.npc;

import com.avatarbending.core.Element;

import java.util.Locale;

/** The four nations; each NPC entity type belongs to one. */
public enum NpcNation {
    FIRE_NATION(Element.FIRE, "fire"),
    WATER_TRIBE(Element.WATER, "water"),
    EARTH_KINGDOM(Element.EARTH, "earth"),
    AIR_NOMADS(Element.AIR, "air");

    private final Element element;
    private final String key;

    NpcNation(Element element, String key) {
        this.element = element;
        this.key = key;
    }

    public Element element() { return element; }

    /** Short key used in ids, textures, sounds and lang ({@code fire}, {@code water}, ...). */
    public String key() { return key; }

    public static NpcNation of(Element element) {
        for (NpcNation n : values()) if (n.element == element) return n;
        return FIRE_NATION;
    }

    public static NpcNation byKey(String key) {
        for (NpcNation n : values()) if (n.key.equals(key.toLowerCase(Locale.ROOT))) return n;
        return FIRE_NATION;
    }
}
