package com.avatarbending.core.air;

import java.util.Locale;

/**
 * Air spec lines 228-230: head shaving is "voluntary but encouraged"; female airbenders
 * "canonically shave the forehead and leave the back of the hair uncut". Feeds Hypersensitivity
 * (line 98). Pure.
 */
public enum HeadStyle {
    NONE,
    SHAVED,
    FOREHEAD;

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static HeadStyle byName(String name) {
        if (name == null) return NONE;
        String wanted = name.toLowerCase(Locale.ROOT);
        for (HeadStyle h : values()) {
            if (h.getSerializedName().equals(wanted)) return h;
        }
        return NONE;
    }

    /** Bounded decode for the wire: anything out of range is NONE, never an exception. */
    public static HeadStyle byOrdinal(int ordinal) {
        HeadStyle[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : NONE;
    }
}
