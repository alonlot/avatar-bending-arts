package com.avatarbending.core.combat.timing;

/** The three timing classes of the fight-feel spec (section 1.1). */
public enum AttackClass {
    /** Jab, kick, crescent, quick water shot. */
    LIGHT,
    /** Charged blast, big wave, boulder. */
    HEAVY,
    /** Avatar moves, lightning, combustion: no cancel. */
    ULTIMATE
}
