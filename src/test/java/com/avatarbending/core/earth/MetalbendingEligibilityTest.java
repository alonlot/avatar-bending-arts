package com.avatarbending.core.earth;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetalbendingEligibilityTest {
    @Test
    void anEarthMasterWhoCannotYetMetalbendIsLatent() {
        assertTrue(MetalbendingEligibility.latent(Element.EARTH, MasteryTier.MASTER, false));
    }

    @Test
    void nobodyElseIsLatent() {
        assertFalse(MetalbendingEligibility.latent(Element.EARTH, MasteryTier.ADEPT, false), "not yet a master");
        assertFalse(MetalbendingEligibility.latent(Element.EARTH, MasteryTier.MASTER, true), "already metalbends");
        assertFalse(MetalbendingEligibility.latent(Element.FIRE, MasteryTier.MASTER, false), "not an earthbender");
        assertFalse(MetalbendingEligibility.latent(Element.NONE, MasteryTier.MASTER, false), "not a bender");
    }

    @Test
    void theFamilyIdIsTheFixedOne() {
        assertEquals("avatarbending:metalbending", MetalbendingEligibility.METALBENDING_ID);
    }
}
