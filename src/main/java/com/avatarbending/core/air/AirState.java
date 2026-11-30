package com.avatarbending.core.air;

/**
 * Everything the mod persists about one player's airbending life, with no Minecraft types
 * (ruling R-AIRDATA: its own record, not a field of BenderState). Wrapped by {@code AirData}.
 * Session-only counters (meditation, combat, hover) live on AirData, not here.
 */
public class AirState {
    /** Air spec line 195: "thirty-six tiers". Indexed 0..35. */
    public static final int TIER_COUNT = 36;
    public static final long ALL_TIERS_MASK = (1L << TIER_COUNT) - 1L;
    public static final float MAX_ATTACHMENT = 100f;
    public static final float MAX_KILL_SCORE = 200f;
    /** "Never killed" is stored as this cap (~11.5 days of play-time seconds), not infinity. */
    public static final int KILL_SECONDS_CAP = 1_000_000;

    private float attachment;
    private float killScore;
    private int secondsSinceLastKill = KILL_SECONDS_CAP;
    private long clearedTiers;
    private boolean tattooed;
    private HeadStyle headStyle = HeadStyle.NONE;
    private boolean strictVow;
    private boolean templeBarred;
    private boolean gliding;

    public float getAttachment() { return attachment; }
    public void setAttachment(float value) { attachment = clampFinite(value, 0f, MAX_ATTACHMENT); }

    public float getKillScore() { return killScore; }
    public void setKillScore(float value) { killScore = clampFinite(value, 0f, MAX_KILL_SCORE); }

    public int getSecondsSinceLastKill() { return secondsSinceLastKill; }
    public void setSecondsSinceLastKill(int seconds) {
        secondsSinceLastKill = Math.max(0, Math.min(KILL_SECONDS_CAP, seconds));
    }

    public boolean isTierCleared(int tier) {
        return tier >= 0 && tier < TIER_COUNT && (clearedTiers & (1L << tier)) != 0L;
    }

    /** @return true only if {@code tier} is valid and was not already cleared. */
    public boolean clearTier(int tier) {
        if (tier < 0 || tier >= TIER_COUNT || isTierCleared(tier)) return false;
        clearedTiers |= 1L << tier;
        return true;
    }

    public int clearedTierCount() { return Long.bitCount(clearedTiers & ALL_TIERS_MASK); }
    public long tierMask() { return clearedTiers; }
    public void restoreTierMask(long mask) { clearedTiers = mask & ALL_TIERS_MASK; }

    /** Debug/command helper: exactly the first {@code count} tiers cleared (clamped 0..36). */
    public void setClearedTierCount(int count) {
        int n = Math.max(0, Math.min(TIER_COUNT, count));
        clearedTiers = n == 0 ? 0L : (1L << n) - 1L;
    }

    public boolean isTattooed() { return tattooed; }
    public void setTattooed(boolean value) { tattooed = value; }

    public HeadStyle getHeadStyle() { return headStyle; }
    public void setHeadStyle(HeadStyle value) { headStyle = value == null ? HeadStyle.NONE : value; }

    public boolean isStrictVow() { return strictVow; }
    public void setStrictVow(boolean value) { strictVow = value; }

    public boolean isTempleBarred() { return templeBarred; }
    public void setTempleBarred(boolean value) { templeBarred = value; }

    public boolean isGliding() { return gliding; }
    public void setGliding(boolean value) { gliding = value; }

    /** Copies every persisted field (used by NBT load and by death/dimension clone). */
    public void copyFrom(AirState other) {
        attachment = other.attachment;
        killScore = other.killScore;
        secondsSinceLastKill = other.secondsSinceLastKill;
        clearedTiers = other.clearedTiers;
        tattooed = other.tattooed;
        headStyle = other.headStyle;
        strictVow = other.strictVow;
        templeBarred = other.templeBarred;
        gliding = other.gliding;
    }

    private static float clampFinite(float value, float lo, float hi) {
        if (!Float.isFinite(value)) return lo;
        return Math.max(lo, Math.min(hi, value));
    }
}
