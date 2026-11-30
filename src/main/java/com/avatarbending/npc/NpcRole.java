package com.avatarbending.npc;

import java.util.Locale;

/** What an NPC does in its settlement (spec 1.1). Only benders of a fighting role start fights. */
public enum NpcRole {
    WARRIOR(true), HEALER(false), AGENT(true), MONK(false), SAGE(false), CIVILIAN(false);

    private final boolean aggressive;

    NpcRole(boolean aggressive) { this.aggressive = aggressive; }

    /** Whether the role hunts hostile mobs on its own (non-aggressive roles only defend themselves). */
    public boolean aggressive() { return aggressive; }

    public boolean bends() { return this != CIVILIAN && this != SAGE; }

    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

    public static NpcRole byName(String name) {
        for (NpcRole r : values()) if (r.getSerializedName().equals(name)) return r;
        return WARRIOR;
    }
}
