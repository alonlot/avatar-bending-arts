package com.avatarbending.core.combat.clash;

/**
 * The result of two bodies meeting (SPEC 1.5). Sides are A and B in the order given to
 * {@link ClashResolver#resolve}. Push distances are in blocks; for a {@link Kind#STRUGGLE} they apply to the
 * loser when the struggle ends, for every other kind at the moment of contact.
 *
 * @param effectTicks   how long the effect lasts: starburst 10-20, struggle 40-55, split clear 7-20, steam puff 7,
 *                      steam cloud 30; for EMBERS the ticks the fire takes to break up (12-17)
 * @param flashTicks    length of the screen flash at the contact point (4 for equal shots; 4-7 when whiteFlash)
 * @param counterWindow ticks after a split in which the defender may strike back (0-10)
 * @param winnerWeaken  fraction of the winner's remaining life lost when it swallows (about 0.25)
 * @param destroysA     side A's construct is removed (for STRUGGLE: when it ends)
 * @param destroysB     side B's construct is removed (for STRUGGLE: when it ends)
 */
public record ClashOutcome(Kind kind, Side winner, int effectTicks, int flashTicks, double pushA, double pushB,
                           boolean whiteFlash, int counterWindow, double winnerWeaken,
                           boolean destroysA, boolean destroysB) {

    public enum Kind {
        /** The two bodies do not interact (two defences). */
        NONE,
        BOTH_DESTROYED, STRUGGLE, SWALLOW, SPLIT, BLOCK, EMBERS, STEAM_PUFF, STEAM_CLOUD, CATCH
    }

    public enum Side {
        A, B, NONE;

        public Side other() { return this == A ? B : this == B ? A : NONE; }
    }

    public static final ClashOutcome NO_CLASH = new ClashOutcome(Kind.NONE, Side.NONE, 0, 0, 0, 0, false, 0, 0,
            false, false);

    /** The same outcome with A and B exchanged (the mirror image used for symmetry). */
    public ClashOutcome mirrored() {
        return new ClashOutcome(kind, winner.other(), effectTicks, flashTicks, pushB, pushA, whiteFlash,
                counterWindow, winnerWeaken, destroysB, destroysA);
    }

    public boolean destroys(Side side) { return side == Side.A ? destroysA : side == Side.B && destroysB; }

    public double pushOf(Side side) { return side == Side.A ? pushA : side == Side.B ? pushB : 0.0; }

    public boolean interacts() { return kind != Kind.NONE; }
}
