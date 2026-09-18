package com.avatarbending.core.water;

import java.util.Locale;

/**
 * The three states of water. Water spec section 1: "the mark of a master waterbender is the
 * ability to swiftly change from one state of water to another" — Pakku's deflect, freeze, slide.
 * Pure: no Minecraft types.
 */
public enum WaterPhase {
    LIQUID, ICE, VAPOR;

    /** LIQUID -> ICE -> VAPOR -> LIQUID (Phase Change #13 L re-phases along this cycle). */
    public WaterPhase next() {
        WaterPhase[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static WaterPhase byName(String name) {
        if (name == null) return LIQUID;
        for (WaterPhase p : values()) {
            if (p.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return p;
        }
        return LIQUID;
    }
}
