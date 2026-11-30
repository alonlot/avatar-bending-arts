package com.avatarbending.core.earth;

import com.avatarbending.core.earth.EarthMatter.Bendability;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthMatterTest {
    @Test
    void blockEntityBeatsEveryTag() {
        assertEquals(Bendability.NEVER, EarthMatter.classify(true, false, false, false, true));
        assertEquals(Bendability.NEVER, EarthMatter.classify(true, false, false, true, false));
    }

    @Test
    void platinumIsNeverEvenForMetalbenders() {
        Bendability b = EarthMatter.classify(false, true, false, true, true);
        assertEquals(Bendability.NEVER, b);
        assertFalse(EarthMatter.canBend(b, true));
    }

    @Test
    void unbendableOverridesBendableAndMetal() {
        assertEquals(Bendability.NEVER, EarthMatter.classify(false, false, true, false, true));
        assertEquals(Bendability.NEVER, EarthMatter.classify(false, false, true, true, false));
    }

    @Test
    void metalIsForMetalbendersOnly() {
        Bendability b = EarthMatter.classify(false, false, false, true, false);
        assertEquals(Bendability.METAL, b);
        assertFalse(EarthMatter.canBend(b, false));
        assertTrue(EarthMatter.canBend(b, true));
    }

    @Test
    void metalWinsOverBendableWhenAPackTagsBoth() {
        assertEquals(Bendability.METAL, EarthMatter.classify(false, false, false, true, true));
    }

    @Test
    void bendableIsForEveryEarthbender() {
        Bendability b = EarthMatter.classify(false, false, false, false, true);
        assertEquals(Bendability.BENDABLE, b);
        assertTrue(EarthMatter.canBend(b, false));
        assertTrue(EarthMatter.canBend(b, true));
    }

    @Test
    void untaggedIsNever() {
        assertEquals(Bendability.NEVER, EarthMatter.classify(false, false, false, false, false));
    }

    @Test
    void exhaustiveTruthTableMatchesTheRuleOrder() {
        for (int bits = 0; bits < 32; bits++) {
            boolean be = (bits & 1) != 0, plat = (bits & 2) != 0, unb = (bits & 4) != 0,
                    metal = (bits & 8) != 0, bend = (bits & 16) != 0;
            Bendability expected = (be || plat || unb) ? Bendability.NEVER
                    : metal ? Bendability.METAL
                    : bend ? Bendability.BENDABLE
                    : Bendability.NEVER;
            assertEquals(expected, EarthMatter.classify(be, plat, unb, metal, bend), "bits=" + bits);
        }
    }

    @Test
    void metalbendingFamilyIdMatchesTheFixedInterface() {
        assertEquals("avatarbending:metalbending", EarthMatter.METALBENDING_FAMILY);
    }
}
