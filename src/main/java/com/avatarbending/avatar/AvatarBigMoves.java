package com.avatarbending.avatar;

import com.avatarbending.core.Element;

import java.util.Locale;

/**
 * The Avatar State's big moves (fight feel SPEC 2.5, show beats G5-G7): a 25-60 t windup, then CONTROL of the
 * target for 34-58 t instead of only knocking it back. Pure rules (timings, which move for which element, range,
 * cooldown, the carry path); the world side is {@link AvatarBigMoveControl}, the effects are {@link AvatarBigMoveVfx}.
 *
 * <ul>
 *   <li>Water carry (G5): windup 25 t, then a white-water stream carries the target about 5.5 blocks away in 58 t.</li>
 *   <li>Stone pin (G7): windup 30 t, then the target is pressed to the ground and held for 50 t.</li>
 *   <li>Air dome (G6): windup 40 t, then a translucent dome holds the target flat for 34 t.</li>
 *   <li>Fire: no big move yet.</li>
 * </ul>
 */
public final class AvatarBigMoves {
    /** One big move: the element that casts it and its two phases in ticks. */
    public enum Move {
        WATER_CARRY("water_carry", Element.WATER, 25, 58),
        EARTH_PIN("earth_pin", Element.EARTH, 30, 50),
        AIR_DOME("air_dome", Element.AIR, 40, 34);

        private final String id;
        private final Element element;
        private final int windup;
        private final int control;

        Move(String id, Element element, int windup, int control) {
            this.id = id;
            this.element = element;
            this.windup = windup;
            this.control = control;
        }

        public String id() { return id; }
        public Element element() { return element; }
        /** Ticks of anticipation before the target is touched. */
        public int windupTicks() { return windup; }
        /** Ticks the target is controlled, counted from the end of the windup. */
        public int controlTicks() { return control; }
        /** Windup plus control: the tick of the cast on which the target is released. */
        public int totalTicks() { return windup + control; }
        /** Lang key of the action-bar name of the move. */
        public String langKey() { return "message.avatarbending.avatar_move." + id; }
    }

    /** Where a move is in its timeline. */
    public enum Phase { WINDUP, CONTROL, DONE }

    /** How far the look target may be (blocks). */
    public static final double RANGE = 16.0;
    /** Ticks after a move ends before the next may start. */
    public static final int COOLDOWN_TICKS = 100;
    /** Horizontal distance the water carry moves the target (blocks, spec: about 5 to 6). */
    public static final double CARRY_DISTANCE = 5.5;
    /** How far the carried target hangs above the ground (blocks): walking height, never a launch. */
    public static final double CARRY_LIFT = 0.35;
    /** Radius of the air dome (blocks). */
    public static final double DOME_RADIUS = 2.5;
    /** The pinned or domed target stays within this many blocks of where it was pressed (spec: 0.2). */
    public static final double HOLD_TOLERANCE = 0.2;
    /** Reach the target may drift from the caster during a windup before the move whiffs (blocks). */
    public static final double WHIFF_RANGE = RANGE + 6.0;

    private AvatarBigMoves() {}

    /** The big move of {@code element}, or {@code null} when it has none (fire for now, and no element). */
    public static Move forElement(Element element) {
        if (element == null) return null;
        for (Move m : Move.values()) if (m.element == element) return m;
        return null;
    }

    /** Whether {@code element} has a big move. */
    public static boolean hasMove(Element element) { return forElement(element) != null; }

    /** The phase at {@code age} ticks after the cast started (0 is the first tick). */
    public static Phase phaseAt(Move move, int age) {
        if (age < move.windup) return Phase.WINDUP;
        if (age < move.totalTicks()) return Phase.CONTROL;
        return Phase.DONE;
    }

    /** Game time at which the caster may cast again: the end of the move plus the cooldown. */
    public static long readyAt(long startTick, Move move) {
        return startTick + move.totalTicks() + COOLDOWN_TICKS;
    }

    /** Whether a cooldown that ends at {@code readyAt} is over at {@code now}. */
    public static boolean ready(long now, long readyAt) { return now >= readyAt; }

    /** Progress 0..1 of the carry after {@code controlAge} ticks of control: eased in and out so the target is lifted and set down gently. */
    public static double carryProgress(Move move, int controlAge) {
        double x = Math.max(0.0, Math.min(1.0, controlAge / (double) move.control));
        return x * x * (3 - 2 * x);
    }

    /** Height of the carried target above where it was taken: a small lift and a gentle bob, back to zero at both ends. */
    public static double carryLift(Move move, int controlAge) {
        double x = Math.max(0.0, Math.min(1.0, controlAge / (double) move.control));
        double edge = Math.min(1.0, Math.min(x, 1.0 - x) / 0.12);
        double bob = 1.0 + 0.12 * Math.sin(controlAge * 0.35);
        return CARRY_LIFT * edge * bob;
    }

    /** Lang key of the refusal {@code r} shows on the action bar. */
    public static String refusalKey(Refusal r) {
        return "message.avatarbending.avatar_move." + r.name().toLowerCase(Locale.ROOT);
    }

    /** Why a big move did not start (OK means it started). */
    public enum Refusal { OK, NOT_IN_STATE, NO_FIRE_MOVE, NO_TARGET, COOLDOWN, BUSY, TARGET_BUSY }

    /**
     * The decision before any target search: only in the Avatar State, only for an element that has a move, not
     * while another move runs, not on cooldown.
     */
    public static Refusal canStart(boolean inAvatarState, Element element, boolean busy, long now, long readyAt) {
        if (!inAvatarState) return Refusal.NOT_IN_STATE;
        if (!hasMove(element)) return Refusal.NO_FIRE_MOVE;
        if (busy) return Refusal.BUSY;
        if (!ready(now, readyAt)) return Refusal.COOLDOWN;
        return Refusal.OK;
    }
}
