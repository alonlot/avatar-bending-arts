package com.avatarbending.core.combat.clash;

import com.avatarbending.core.Element;
import com.avatarbending.core.combat.clash.ClashOutcome.Kind;
import com.avatarbending.core.combat.clash.ClashOutcome.Side;

/**
 * Decides what happens when two bending bodies meet (fight-feel SPEC 1.5 and the section 0 fire-versus-water
 * ruling). Pure: no Minecraft types, no state. Whether two bodies may clash at all (different owners) is the
 * caller's business.
 *
 * <p>Rules, first match wins:
 * <ol>
 *   <li>two defences (wall, shield, spin) do not interact;</li>
 *   <li>a master's water shield or spin meets incoming water: CATCH;</li>
 *   <li>two streams: a push struggle (40-55 t) won by the stronger; at a ratio of {@link #SWALLOW_RATIO} or more
 *       the bigger one swallows the smaller instead;</li>
 *   <li>fire meets water: at {@link #SWALLOW_RATIO} or more the bigger swallows the smaller with no steam; a
 *       water stream held on fire at least as strong breaks it into embers; otherwise a steam puff (7 t), or a
 *       steam cloud (30 t) when the water is ice;</li>
 *   <li>an air stream held on fire: embers (12-17 t), unless the fire is 2:1 stronger and swallows it;</li>
 *   <li>a defence meets a shot or stream: the wall blocks, the shield or spin splits it, the defender slides
 *       0.3-0.6 block; a body 2:1 stronger than the defence swallows it instead;</li>
 *   <li>a stream meets a shot: 2:1 swallows, else the stream absorbs a weaker shot, else both are destroyed;</li>
 *   <li>two shots: 2:1 swallows, else both are destroyed (starburst, 4-tick flash, casters pushed).</li>
 * </ol>
 * Blue fire meeting orange fire adds a white flash of 4-7 ticks to whichever row applies.
 */
public final class ClashResolver {
    /** The ratio at which the bigger body swallows the smaller (SPEC 1.5: "about 2:1 or more"). */
    public static final double SWALLOW_RATIO = 2.0;
    /** Float noise allowed when comparing a computed ratio with {@link #SWALLOW_RATIO}. */
    static final double EPS = 1e-9;

    public static final int STARBURST_MIN = 10, STARBURST_MAX = 20;
    public static final int STRUGGLE_MIN = 40, STRUGGLE_MAX = 55;
    public static final int SPLIT_CLEAR_MIN = 7, SPLIT_CLEAR_MAX = 20;
    public static final int COUNTER_MAX = 10;
    public static final int EMBERS_MIN = 12, EMBERS_MAX = 17;
    public static final int STEAM_PUFF_TICKS = 7, STEAM_CLOUD_TICKS = 30;
    public static final int CLASH_FLASH_TICKS = 4, WHITE_FLASH_MAX = 7;
    public static final double SPLIT_PUSH_MIN = 0.3, SPLIT_PUSH_MAX = 0.6;
    public static final double CASTER_PUSH_MIN = 1.0, CASTER_PUSH_MAX = 2.0;
    /** Fraction of its remaining life a swallowing body loses ("a little weakened"). */
    public static final double SWALLOW_WEAKEN = 0.25;
    /** Casters closer than this to a clash are pushed back (the glue applies it). */
    public static final double CASTER_PUSH_RANGE = 6.0;

    private ClashResolver() {}

    public static ClashOutcome resolve(ClashBody a, ClashBody b) {
        if (a == null || b == null) throw new IllegalArgumentException("bodies");
        // Every rule is written for an ordered pair (x = the higher role); ordering the arguments the same way
        // for (a, b) and (b, a) makes the result a mirror image by construction.
        if (before(a, b)) return withFlash(a, b, ordered(a, b));
        return withFlash(b, a, ordered(b, a)).mirrored();
    }

    // ----------------------------------------------------------------------------- ordering

    private static int rank(ClashBody body) {
        return body.shape().isDefence() ? 2 : body.shape() == ClashShape.STREAM ? 1 : 0;
    }

    /** True if {@code a} takes the first place of the ordered pair. A total order on the bodies. */
    private static boolean before(ClashBody a, ClashBody b) {
        int c = Integer.compare(rank(b), rank(a));
        if (c == 0) c = Integer.compare(a.element().ordinal(), b.element().ordinal());
        if (c == 0) c = Double.compare(b.strength(), a.strength());
        if (c == 0) c = Boolean.compare(b.blueFire(), a.blueFire());
        if (c == 0) c = Boolean.compare(b.ice(), a.ice());
        if (c == 0) c = Boolean.compare(b.master(), a.master());
        if (c == 0) c = Integer.compare(a.shape().ordinal(), b.shape().ordinal());
        return c <= 0;
    }

    // ----------------------------------------------------------------------------- rules

    /** x is A, y is B; rank(x) >= rank(y). */
    private static ClashOutcome ordered(ClashBody x, ClashBody y) {
        if (x.shape().isDefence() && y.shape().isDefence()) return ClashOutcome.NO_CLASH;

        if (isWaterCatch(x, y)) {
            return new ClashOutcome(Kind.CATCH, Side.A, 10, 0, 0, 0, false, COUNTER_MAX, 0, false, false);
        }

        boolean bothStreams = x.shape() == ClashShape.STREAM && y.shape() == ClashShape.STREAM;
        if (bothStreams) {
            if (bigger(x, y)) return swallow(x, y, Side.A);
            if (bigger(y, x)) return swallow(y, x, Side.B);
            double ratio = Math.max(x.strength(), y.strength()) / Math.min(x.strength(), y.strength());
            if (ratio <= 1.0 + EPS) return struggleOf(Side.NONE, 1.0);
            return struggleOf(x.strength() > y.strength() ? Side.A : Side.B, ratio);
        }

        if (fireAndWater(x, y)) return fireWater(x, y);

        if (isAirStreamOnFire(x, y)) return airStreamOnFire(x, y, true);
        if (isAirStreamOnFire(y, x)) return airStreamOnFire(y, x, false);

        if (x.shape().isDefence()) return defence(x, y);

        // x is a stream and y a shot, or two shots (x.strength >= y.strength is not guaranteed for shots).
        if (bigger(x, y)) return swallow(x, y, Side.A);
        if (bigger(y, x)) return swallow(y, x, Side.B);
        if (x.shape() == ClashShape.STREAM && x.strength() >= y.strength()) {
            // A held stream absorbs a lighter shot and carries on.
            return new ClashOutcome(Kind.SWALLOW, Side.A, 8, 0, 0, 0, false, 0, 0.1, false, true);
        }
        return bothDestroyed(x, y);
    }

    private static boolean isWaterCatch(ClashBody defence, ClashBody incoming) {
        return defence.element() == Element.WATER && defence.master()
                && (defence.shape() == ClashShape.SHIELD || defence.shape() == ClashShape.SPIN)
                && incoming.element() == Element.WATER && incoming.shape() == ClashShape.SHOT;
    }

    private static boolean fireAndWater(ClashBody x, ClashBody y) {
        return (x.element() == Element.FIRE && y.element() == Element.WATER)
                || (x.element() == Element.WATER && y.element() == Element.FIRE);
    }

    private static ClashOutcome fireWater(ClashBody x, ClashBody y) {
        if (bigger(x, y)) return swallow(x, y, Side.A);
        if (bigger(y, x)) return swallow(y, x, Side.B);
        boolean xWaterStream = x.element() == Element.WATER && x.shape() == ClashShape.STREAM
                && y.shape() != ClashShape.STREAM;
        boolean yWaterStream = y.element() == Element.WATER && y.shape() == ClashShape.STREAM
                && x.shape() != ClashShape.STREAM;
        if (xWaterStream && x.strength() >= y.strength()) return embers(x, y, Side.A);
        if (yWaterStream && y.strength() >= x.strength()) return embers(y, x, Side.B);
        boolean ice = (x.element() == Element.WATER && x.ice()) || (y.element() == Element.WATER && y.ice());
        return new ClashOutcome(ice ? Kind.STEAM_CLOUD : Kind.STEAM_PUFF, Side.NONE,
                ice ? STEAM_CLOUD_TICKS : STEAM_PUFF_TICKS, 0, 0, 0, false, 0, 0, true, true);
    }

    private static boolean isAirStreamOnFire(ClashBody stream, ClashBody fire) {
        return stream.element() == Element.AIR && stream.shape() == ClashShape.STREAM
                && fire.element() == Element.FIRE && fire.shape() != ClashShape.STREAM;
    }

    private static ClashOutcome airStreamOnFire(ClashBody stream, ClashBody fire, boolean streamIsA) {
        Side streamSide = streamIsA ? Side.A : Side.B;
        if (fire.strength() / stream.strength() >= SWALLOW_RATIO - EPS) {
            return swallow(fire, stream, streamSide.other());
        }
        return embers(stream, fire, streamSide);
    }

    private static ClashOutcome embers(ClashBody stream, ClashBody fire, Side streamSide) {
        double sf = stream.strength() / fire.strength();
        double k = Math.max(0.0, Math.min(1.0, (sf - 0.5) / 1.5));
        int ticks = clamp((int) Math.round(EMBERS_MAX - (EMBERS_MAX - EMBERS_MIN) * k), EMBERS_MIN, EMBERS_MAX);
        boolean destroyA = streamSide == Side.B;
        return new ClashOutcome(Kind.EMBERS, streamSide, ticks, 0, 0, 0, false, 0, 0, destroyA, !destroyA);
    }

    /** x is the defence; y a shot or a stream. */
    private static ClashOutcome defence(ClashBody x, ClashBody y) {
        if (y.strength() / x.strength() >= SWALLOW_RATIO - EPS) return swallow(y, x, Side.B);
        int clear = clamp((int) Math.round(SPLIT_CLEAR_MIN + 3 * y.strength()), SPLIT_CLEAR_MIN, SPLIT_CLEAR_MAX);
        if (x.shape() == ClashShape.WALL) {
            return new ClashOutcome(Kind.BLOCK, Side.A, clear, 0, 0, 0, false, COUNTER_MAX, 0, false, true);
        }
        double push = Math.max(SPLIT_PUSH_MIN, Math.min(SPLIT_PUSH_MAX, SPLIT_PUSH_MIN + 0.1 * (y.strength() - 1)));
        int counter = clamp((int) Math.round(COUNTER_MAX - 2 * y.strength()), 0, COUNTER_MAX);
        return new ClashOutcome(Kind.SPLIT, Side.A, clear, 0, push, 0, false, counter, 0, false, true);
    }

    private static ClashOutcome bothDestroyed(ClashBody x, ClashBody y) {
        double avg = (x.strength() + y.strength()) / 2.0;
        int ticks = clamp((int) Math.round(8 + 4 * avg), STARBURST_MIN, STARBURST_MAX);
        double push = Math.max(CASTER_PUSH_MIN, Math.min(CASTER_PUSH_MAX, 0.8 + 0.4 * avg));
        return new ClashOutcome(Kind.BOTH_DESTROYED, Side.NONE, ticks, CLASH_FLASH_TICKS, push, push, false, 0, 0,
                true, true);
    }

    /** A struggle won by {@code winner} (NONE = a draw of equal streams: both end) at a strength ratio of {@code ratio} >= 1. */
    private static ClashOutcome struggleOf(Side winner, double ratio) {
        int ticks = clamp((int) Math.round(STRUGGLE_MAX - 15 * (1.0 - 1.0 / ratio)), STRUGGLE_MIN, STRUGGLE_MAX);
        boolean aEnds = winner != Side.A, bEnds = winner != Side.B;
        return new ClashOutcome(Kind.STRUGGLE, winner, ticks, 0, aEnds ? CASTER_PUSH_MAX * 0.75 : 0,
                bEnds ? CASTER_PUSH_MAX * 0.75 : 0, false, 0, 0, aEnds, bEnds);
    }

    /** The bigger body {@code win} swallows {@code lose}: the loser goes, the winner carries on a little weaker. */
    private static ClashOutcome swallow(ClashBody win, ClashBody lose, Side winSide) {
        boolean loserIsA = winSide == Side.B;
        double push = CASTER_PUSH_MIN;
        return new ClashOutcome(Kind.SWALLOW, winSide, 8, 0, loserIsA ? push : 0, loserIsA ? 0 : push, false, 0,
                SWALLOW_WEAKEN, loserIsA, !loserIsA);
    }

    // ----------------------------------------------------------------------------- flash

    private static ClashOutcome withFlash(ClashBody x, ClashBody y, ClashOutcome o) {
        if (x.element() != Element.FIRE || y.element() != Element.FIRE || x.blueFire() == y.blueFire()
                || !o.interacts()) {
            return o;
        }
        int ticks = CLASH_FLASH_TICKS + clamp((int) Math.round(Math.min(x.strength(), y.strength())) - 1, 0,
                WHITE_FLASH_MAX - CLASH_FLASH_TICKS);
        return new ClashOutcome(o.kind(), o.winner(), o.effectTicks(), Math.max(o.flashTicks(), ticks), o.pushA(),
                o.pushB(), true, o.counterWindow(), o.winnerWeaken(), o.destroysA(), o.destroysB());
    }

    // ----------------------------------------------------------------------------- helpers

    /** True if {@code big} is at least {@link #SWALLOW_RATIO} times as strong as {@code small}. */
    private static boolean bigger(ClashBody big, ClashBody small) {
        return big.strength() / small.strength() >= SWALLOW_RATIO - EPS;
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
