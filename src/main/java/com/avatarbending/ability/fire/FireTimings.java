package com.avatarbending.ability.fire;

/**
 * The fire timing numbers of the fight-feel pass (spec 2.1) in one place; the abilities read them from here.
 * The shared timing table of the combat core will take these over, one entry per ability variant.
 * Clip lengths are keyed in the generators (build_scripts/fire_anim/families) and mirrored by these constants.
 */
public final class FireTimings {
    private FireTimings() {}

    /** Fire fist tap: seconds from the release to full extension (3 ticks); the fireball spawns then. */
    public static final float FIRE_FISTS_STRIKE_SECONDS = 0.15f;
    /** Fire fist tap release clip length (was 1.2 s). */
    public static final float FIRE_FISTS_RELEASE_SECONDS = 0.5f;
    /** Charged double-palm blast: seconds from the release to both palms out (4 ticks, was 8). */
    public static final float FIRE_FISTS_CHARGED_STRIKE_SECONDS = 0.2f;
    /** Charged release clip length (was 1.5 s). */
    public static final float FIRE_FISTS_CHARGED_RELEASE_SECONDS = 1.0f;
    /** Fire fist tap speed, blocks per tick (was 1.2): 12 blocks in 8 ticks. */
    public static final double FIRE_FISTS_TAP_SPEED = 1.5;
    /** A full charge flies at this fraction of the tap speed (was 0.6). */
    public static final double FIRE_FISTS_CHARGED_SPEED_FACTOR = 0.8;

    /** Lightning: seconds from the release to the point; the bolt leaves then (4 ticks, was 8). */
    public static final float LIGHTNING_STRIKE_SECONDS = 0.2f;
    /** Fire stream: seconds from the release to full extension; the jet is out then (4 ticks, was 8). */
    public static final float FIRE_STREAM_STRIKE_SECONDS = 0.2f;

    /** Light fire release clips end within this many seconds (whip was 1.6, somersault 1.1). */
    public static final float LIGHT_RELEASE_MAX_SECONDS = 0.95f;

    /** Leg forms root cooldown in ticks: one kick every 13-15 ticks (was 25). */
    public static final int LEG_KICK_COOLDOWN_TICKS = 14;
    /** Grounded kick forward step, initial blocks per tick: about 0.7 block carried. */
    public static final double LEG_KICK_STEP_SPEED = 0.32;

    /** Kick wave and crescent speed, blocks per tick (were 1.2). */
    public static final double SHEET_SPEED = 1.5;
    /** Fire stream tracking missile speed, blocks per tick (was 1.2). */
    public static final double TRACK_SPEED = 1.5;
}
