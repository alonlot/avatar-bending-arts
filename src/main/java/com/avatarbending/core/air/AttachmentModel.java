package com.avatarbending.core.air;

/**
 * Spiritual awareness state transitions (Air spec line 97, lines 422-456; ruling R-SPIRIT).
 * Pure. Valuables are counted in "units": one gem or ingot = 1, one storage block = 9.
 * Every number below is CONSTANT: balance, not canon.
 */
public final class AttachmentModel {
    public enum KillKind { PERSON, ANIMAL, MONSTER }

    // Hoarding (line 97: "hoarded valuables carried and stored nearby")
    public static final float CARRY_GAIN_PER_UNIT_SECOND = 0.02f;
    public static final float STORE_GAIN_PER_UNIT_SECOND = 0.01f;
    public static final float HOARD_GAIN_CAP_PER_SECOND = 1.0f;

    // Relief (line 97: "Cleared by meditating, giving goods away, and time")
    public static final float DECAY_PER_SECOND = 0.02f;
    public static final float MEDITATION_RELIEF_PER_SECOND = 0.5f;
    public static final float GIVE_RELIEF_PER_UNIT = 2.0f;

    // Kills (line 450: "Killing raises attachment sharply")
    public static final float PERSON_KILL_COST = 25f;
    public static final float ANIMAL_KILL_COST = 10f;
    public static final float MONSTER_KILL_COST = 5f;

    // Temple bar (line 451: "Sustained killing gets the player barred from the temples")
    public static final float KILL_SCORE_DECAY_PER_SECOND = 0.005f;
    public static final float KILL_SCORE_MEDITATION_RELIEF_PER_SECOND = 0.05f;
    public static final float KILL_SCORE_GIVE_RELIEF_PER_UNIT = 0.5f;
    public static final float TEMPLE_BAR_THRESHOLD = 60f;
    public static final float TEMPLE_RESTORE_THRESHOLD = 20f;

    // Vegetarianism (lines 422-429)
    public static final float MEAT_COST = 4f;
    /** Vanilla stops sprinting at food 6; the canon "extreme hunger" exemption uses the same line. */
    public static final int STARVING_FOOD_LEVEL = 6;

    public static final float MAX_RESISTANCE = 0.9f;

    private AttachmentModel() {}

    public static float hoardGainPerSecond(int carriedUnits, int storedUnits) {
        float raw = Math.max(0, carriedUnits) * CARRY_GAIN_PER_UNIT_SECOND
                + Math.max(0, storedUnits) * STORE_GAIN_PER_UNIT_SECOND;
        return Math.min(HOARD_GAIN_CAP_PER_SECOND, raw);
    }

    public static float clampResistance(float resistance) {
        if (!Float.isFinite(resistance)) return 0f;
        return Math.max(0f, Math.min(MAX_RESISTANCE, resistance));
    }

    /** One second of the passive's clock: hoarding raises, time and meditation lower. */
    public static void tickSecond(AirState s, int carriedUnits, int storedUnits, boolean meditating,
                                  float resistance) {
        float gain = hoardGainPerSecond(carriedUnits, storedUnits) * (1f - clampResistance(resistance));
        float relief = DECAY_PER_SECOND + (meditating ? MEDITATION_RELIEF_PER_SECOND : 0f);
        s.setAttachment(s.getAttachment() + gain - relief);

        float killRelief = KILL_SCORE_DECAY_PER_SECOND
                + (meditating ? KILL_SCORE_MEDITATION_RELIEF_PER_SECOND : 0f);
        s.setKillScore(s.getKillScore() - killRelief);
        s.setSecondsSinceLastKill(s.getSecondsSinceLastKill() + 1);
        updateTempleBar(s);
    }

    public static float killCost(KillKind kind) {
        return switch (kind) {
            case PERSON -> PERSON_KILL_COST;
            case ANIMAL -> ANIMAL_KILL_COST;
            case MONSTER -> MONSTER_KILL_COST;
        };
    }

    /** Kills ignore clothing/necklace resistance: nothing excuses a kill. */
    public static void onKill(AirState s, KillKind kind) {
        float cost = killCost(kind);
        s.setAttachment(s.getAttachment() + cost);
        s.setKillScore(s.getKillScore() + cost);
        s.setSecondsSinceLastKill(0);
        updateTempleBar(s);
    }

    /** Western Air Temple rule (lines 425-429); the strict vow removes both exemptions. */
    public static boolean meatIsExempt(boolean strictVow, int foodLevelBeforeEating, boolean gifted) {
        if (strictVow) return false;
        return foodLevelBeforeEating <= STARVING_FOOD_LEVEL || gifted;
    }

    /** @return true when the meat cost was applied. */
    public static boolean onAteMeat(AirState s, int foodLevelBeforeEating, boolean gifted,
                                    float resistance) {
        if (meatIsExempt(s.isStrictVow(), foodLevelBeforeEating, gifted)) return false;
        s.setAttachment(s.getAttachment() + MEAT_COST * (1f - clampResistance(resistance)));
        return true;
    }

    public static void onGave(AirState s, int units) {
        if (units <= 0) return;
        s.setAttachment(s.getAttachment() - units * GIVE_RELIEF_PER_UNIT);
        s.setKillScore(s.getKillScore() - units * KILL_SCORE_GIVE_RELIEF_PER_UNIT);
        updateTempleBar(s);
    }

    /** Bar at >= 60, lift at <= 20 (hysteresis). @return true when the flag changed. */
    public static boolean updateTempleBar(AirState s) {
        boolean before = s.isTempleBarred();
        if (!before && s.getKillScore() >= TEMPLE_BAR_THRESHOLD) s.setTempleBarred(true);
        else if (before && s.getKillScore() <= TEMPLE_RESTORE_THRESHOLD) s.setTempleBarred(false);
        return before != s.isTempleBarred();
    }
}
