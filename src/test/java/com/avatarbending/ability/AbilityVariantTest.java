package com.avatarbending.ability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** R-INPUT precedence: modifier wins over shift; neither is the primary. */
class AbilityVariantTest {
    @Test
    void neitherKeyHeldIsThePrimary() {
        assertEquals(AbilityVariant.PRIMARY, AbilityVariant.fromInput(false, false));
    }

    @Test
    void modifierAloneIsTheModifierVariant() {
        assertEquals(AbilityVariant.MODIFIER, AbilityVariant.fromInput(true, false));
    }

    @Test
    void shiftAloneIsTheShiftVariant() {
        assertEquals(AbilityVariant.SHIFT, AbilityVariant.fromInput(false, true));
    }

    @Test
    void modifierWinsWhenBothAreHeld() {
        assertEquals(AbilityVariant.MODIFIER, AbilityVariant.fromInput(true, true));
    }
}
