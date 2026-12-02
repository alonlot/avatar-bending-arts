package com.avatarbending.ability.fire;

/**
 * The numbers of Fire Whip (Fire spec ability 6; canon "fire whip / fire lashes / fire ribbon"),
 * as pure constants and arithmetic with no Minecraft types, so every curve is JUnit-testable.
 *
 * <ul>
 *   <li><b>L, the lash</b>: "semi-tactile lash, grabs and pulls; hold: longer reach". One lash
 *       that unfurls from the shoulder over {@link #EXTEND_TICKS} ticks, reaches
 *       {@link #BASE_REACH} blocks for a tap and {@link #CHARGED_REACH} at full charge
 *       ({@link #reach}), and on a landed hit grabs that creature and drags it toward the caster
 *       for up to {@link #PULL_TICKS} more ticks ({@code FireWhipConstruct}'s tether).</li>
 *   <li><b>R, the barrage</b>: "multiple lashes blanketing an area": {@link #BARRAGE_LASHES}
 *       lashes fanned {@link #BARRAGE_STEP_DEGREES} degrees apart, {@link #BARRAGE_REACH} blocks
 *       long, which do NOT pull (several simultaneous grapples would fight each other).</li>
 * </ul>
 * Every charge-taking method clamps to [0, 1], NaN counting as 0.
 */
public final class FireWhipCurve {

    // ---- the lash ---------------------------------------------------------------------------

    public static final double BASE_REACH = 6.0;
    public static final double CHARGED_REACH = 12.0;
    /** Fire damage of one lash hit (the plan's number); one creature is hurt at most once per cast. */
    public static final float DAMAGE = 4.0f;
    /** Added to every side of a target's box when testing the lash (the plan's 0.6). */
    public static final float HIT_RADIUS = 0.6f;
    /** Ticks the lash takes to unfurl from the shoulder to full length. */
    public static final int EXTEND_TICKS = 3;
    /** Ticks it then stays fully extended, still able to hit, before it falls away. */
    public static final int HOLD_TICKS = 2;
    /** Total ticks the lash can strike: unfurl plus hold. */
    public static final int LASH_TICKS = EXTEND_TICKS + HOLD_TICKS;

    // ---- the grab-and-pull (L only) -----------------------------------------------------------

    /** Extra ticks the construct lives while it drags a grabbed creature in. */
    public static final int PULL_TICKS = 10;
    /** Within this many blocks of the caster (arm's reach) a grabbed creature is let go. */
    public static final double PULL_SLACK = 2.0;
    /** Blocks per tick of velocity added at full tether stretch (see {@code Targeting.tether}). */
    public static final double PULL_STRENGTH = 0.7;
    /** Upward velocity added on the first pull tick so a grounded creature lifts off friction. */
    public static final double PULL_LIFT = 0.12;
    /** The tether snaps this many blocks beyond the lash's own reach (a creature that is flung
     *  or runs away lets go). */
    public static final double TETHER_MARGIN = 3.0;

    // ---- the barrage (R) ----------------------------------------------------------------------

    public static final int BARRAGE_LASHES = 5;
    public static final double BARRAGE_STEP_DEGREES = 18.0;
    public static final double BARRAGE_REACH = 8.0;
    /** Ticks between one barrage lash and the next (alternating hands): each is a distinct lash with its own crack. */
    public static final int BARRAGE_STAGGER_TICKS = 2;
    /** The order the fan's lashes are thrown in (indices into the fan, outer to inner, left and right hands alternating). */
    public static final int[] BARRAGE_ORDER = {0, 4, 1, 3, 2};

    // ---- the drawn curve ----------------------------------------------------------------------

    /**
     * Sideways bulge of a lash at its midpoint, as a fraction of its length. Deliberately modest:
     * the hit test sweeps this same curve, and a creature dead ahead on the crosshair must never
     * be missed because the lash bows round it - at the longest reach (12 blocks, plus the 0.35
     * shoulder offset) the bulge stays under the 0.6 hit radius plus half a creature's width.
     */
    public static final double LIFT_FRACTION = 0.05;
    /** The same bulge once the lash is taut around a grabbed creature. */
    public static final double TAUT_LIFT_FRACTION = 0.02;
    /** Control points of a lash arc (the hit test and the drawn ribbon share them). */
    public static final int ARC_POINTS = 9;
    /** Where the lash leaves the caster: this far to the right and below the eye (the shoulder). */
    public static final double SHOULDER_RIGHT = 0.35;
    public static final double SHOULDER_DOWN = 0.3;

    private FireWhipCurve() {}

    /** Reach of a lash for a charge: {@link #BASE_REACH} for a tap up to {@link #CHARGED_REACH}. */
    public static double reach(float charge) {
        return BASE_REACH + (CHARGED_REACH - BASE_REACH) * clamp(charge);
    }

    /**
     * How much of its length the lash has unfurled {@code age} ticks after the cast: 0 at age 0,
     * {@code age / EXTEND_TICKS} after, exactly 1 from {@link #EXTEND_TICKS} on.
     */
    public static double extendFraction(int age) {
        if (age <= 0) return 0.0;
        if (age >= EXTEND_TICKS) return 1.0;
        return age / (double) EXTEND_TICKS;
    }

    /** Ticks the construct lives: the strike window, plus the pull window for a pulling lash. */
    public static int lifeTicks(boolean pulls) {
        return LASH_TICKS + (pulls ? PULL_TICKS : 0);
    }

    /** Distance beyond which the grab lets go (the tether snaps) for a lash of this reach. */
    public static double maxTether(double reach) {
        return reach + TETHER_MARGIN;
    }

    /**
     * Whether a grabbed creature {@code distance} blocks from the caster is still pulled: past the
     * slack (not yet arrived) and within the tether (not snapped). Same bounds as
     * {@code TargetingMath.tetherPull}, which is what actually produces the pull.
     */
    public static boolean stillPulling(double distance, double maxTether) {
        return distance > PULL_SLACK && distance <= maxTether;
    }

    /** The lash's lift fraction: {@link #LIFT_FRACTION} while striking, {@link #TAUT_LIFT_FRACTION} once taut. */
    public static double liftFraction(boolean taut) {
        return taut ? TAUT_LIFT_FRACTION : LIFT_FRACTION;
    }

    static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
