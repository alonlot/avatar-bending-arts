package com.avatarbending.ability;

/**
 * Which input flavour of an ability family is being requested (master spec 5.3, Plan 1D
 * amendment 4 / ruling R-INPUT). {@link #PRIMARY} is the family root (tap fires, hold charges);
 * {@link #MODIFIER} is the spec's "right click" variant (client: the modifier key held on
 * release); {@link #SHIFT} is the third variant (client: sneak held on release). Pure.
 */
public enum AbilityVariant {
    PRIMARY, MODIFIER, SHIFT;

    /**
     * R-INPUT precedence: the modifier key wins over sneak when both are held; neither held is the
     * primary. Pure so the rule is unit-tested; the client only supplies the two booleans.
     */
    public static AbilityVariant fromInput(boolean modifierHeld, boolean shiftHeld) {
        if (modifierHeld) return MODIFIER;
        if (shiftHeld) return SHIFT;
        return PRIMARY;
    }
}
