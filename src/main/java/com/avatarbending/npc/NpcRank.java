package com.avatarbending.npc;

import com.avatarbending.core.MasteryTier;

import java.util.Locale;

/**
 * An NPC bender's rank (spec 1.1): decides its mastery tier, how many families it knows at each
 * tier, its health, and how well it chooses (the random term in {@link NpcDecision}).
 */
public enum NpcRank {
    RECRUIT(MasteryTier.NOVICE, 1, 0, 0, 20f, 0.45f),
    SOLDIER(MasteryTier.NOVICE, 3, 0, 0, 24f, 0.3f),
    VETERAN(MasteryTier.ADEPT, 3, 2, 0, 30f, 0.2f),
    MASTER(MasteryTier.MASTER, 99, 99, 1, 40f, 0.1f),
    NAMED_MASTER(MasteryTier.MASTER, 99, 99, 99, 60f, 0.05f);

    private final MasteryTier tier;
    private final int novice;
    private final int adept;
    private final int master;
    private final float maxHealth;
    private final float sloppiness;

    NpcRank(MasteryTier tier, int novice, int adept, int master, float maxHealth, float sloppiness) {
        this.tier = tier;
        this.novice = novice;
        this.adept = adept;
        this.master = master;
        this.maxHealth = maxHealth;
        this.sloppiness = sloppiness;
    }

    public MasteryTier tier() { return tier; }
    public float maxHealth() { return maxHealth; }

    /** Size of the random term added to every score: recruits choose badly, named masters well. */
    public float sloppiness() { return sloppiness; }

    /** How many families of {@code familyTier} this rank learns (capped by the pool's size). */
    public int familiesAt(MasteryTier familyTier) {
        if (!tier.allows(familyTier)) return 0;
        return switch (familyTier) {
            case NOVICE -> novice;
            case ADEPT -> adept;
            case MASTER -> master;
        };
    }

    public boolean teaches() { return this == MASTER || this == NAMED_MASTER; }

    public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

    public static NpcRank byName(String name) {
        for (NpcRank r : values()) if (r.getSerializedName().equals(name)) return r;
        return SOLDIER;
    }
}
