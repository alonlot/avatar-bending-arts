package com.avatarbending.core;

import java.util.Locale;

public enum Element {
    NONE, FIRE, WATER, EARTH, AIR;

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Element byName(String name) {
        if (name == null) return NONE;
        for (Element e : values()) {
            if (e.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return e;
        }
        return NONE;
    }

    public boolean isBender() {
        return this != NONE;
    }
}
