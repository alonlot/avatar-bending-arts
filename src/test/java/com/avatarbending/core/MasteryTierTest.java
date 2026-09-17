package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MasteryTierTest {
    @Test
    void higherTierAllowsLowerRequirements() {
        assertTrue(MasteryTier.MASTER.allows(MasteryTier.NOVICE));
        assertTrue(MasteryTier.MASTER.allows(MasteryTier.MASTER));
        assertTrue(MasteryTier.ADEPT.allows(MasteryTier.NOVICE));
    }

    @Test
    void lowerTierRejectsHigherRequirements() {
        assertFalse(MasteryTier.NOVICE.allows(MasteryTier.ADEPT));
        assertFalse(MasteryTier.ADEPT.allows(MasteryTier.MASTER));
    }

    @Test
    void elementRoundTripsByName() {
        assertEquals(Element.FIRE, Element.byName("fire"));
        assertEquals("fire", Element.FIRE.getSerializedName());
        assertEquals(Element.NONE, Element.byName("nonsense"));
    }
}
