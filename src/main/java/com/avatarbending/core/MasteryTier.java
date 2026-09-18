package com.avatarbending.core;

import java.util.Locale;

public enum MasteryTier {
    NOVICE, ADEPT, MASTER;

    /** True when a bender at this tier may use content requiring {@code required}. */
    public boolean allows(MasteryTier required) {
        return this.ordinal() >= required.ordinal();
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MasteryTier byName(String name) {
        if (name == null) return NOVICE;
        for (MasteryTier t : values()) {
            if (t.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return t;
        }
        return NOVICE;
    }
}
