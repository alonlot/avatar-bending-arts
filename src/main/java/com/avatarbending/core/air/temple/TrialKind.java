package com.avatarbending.core.air.temple;

import java.util.Locale;

/**
 * The nine trial kinds of the thirty-six-tier ladder (ruling R-TIERS: 9 kinds x 4 levels; the
 * spec's own "8-10 distinct kinds with escalating parameters" note, section 10). Pure.
 * Order matters: it is the tier index order and is persisted through AirState's tier set.
 */
public enum TrialKind {
    /** "Be like the leaf" -- the airbending gates (spec 4 stage 1). Also the awakening trial. */
    GATES(false, true),
    /** Bamboo pole field, the "heaven-to-earth connection" (spec 4). Unordered caps (R-POLE). */
    POLE_FIELD(false, false),
    /** Obstacle course: sand bags, rope, balancing posts, rock wall (spec 4). */
    OBSTACLE_COURSE(false, true),
    /** Airball scores (spec 4 stage 2, spec 8). */
    AIRBALL(false, false),
    /** The straw-bundle exercise (spec 4): extinguish without igniting the straw. */
    STRAW_BUNDLE(false, false),
    /** Meditation durations (spec 4 stage 2). */
    MEDITATION(false, false),
    /** Bagua Circle courtyard circle-walking (spec 4, Northern Air Temple). */
    BAGUA_CIRCLE(false, false),
    /** A glider run down a wind hallway, the temple's movement spine (spec 5). */
    WIND_HALLWAY_GLIDE(true, false),
    /** The Western temple's racetrack (spec 5 Hanging Temple list; ruling R-TIER9). */
    RACETRACK(true, true);

    private final boolean ordered;
    private final boolean finishOnMat;

    TrialKind(boolean ordered, boolean finishOnMat) {
        this.ordered = ordered;
        this.finishOnMat = finishOnMat;
    }

    /** Checkpoints must be passed in index order. */
    public boolean ordered() { return ordered; }

    /** The attempt ends on a finish mat rather than on its last checkpoint/point. */
    public boolean finishOnMat() { return finishOnMat; }

    public String serializedName() { return name().toLowerCase(Locale.ROOT); }
}
