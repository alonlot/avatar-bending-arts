package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class AbilityLoadoutTest {
    @Test
    void startsEmptyWithDefaults() {
        AbilityLoadout lo = new AbilityLoadout();
        assertEquals("", lo.get(Element.FIRE, 0));
        assertEquals(0, lo.activeSlot());
        assertEquals(Element.NONE, lo.barElement());
        assertTrue(lo.isDefault());
    }

    @Test
    void setMovesAnIdAlreadySlottedInTheSameElement() {
        AbilityLoadout lo = new AbilityLoadout();
        lo.set(Element.FIRE, 0, "a");
        lo.set(Element.FIRE, 3, "a");
        assertEquals("", lo.get(Element.FIRE, 0));
        assertEquals("a", lo.get(Element.FIRE, 3));
        assertEquals(3, lo.indexOf(Element.FIRE, "a"));
    }

    @Test
    void elementsAreIndependentAndBadInputIsIgnored() {
        AbilityLoadout lo = new AbilityLoadout();
        lo.set(Element.FIRE, 0, "a");
        lo.set(Element.WATER, 0, "a");
        assertEquals("a", lo.get(Element.FIRE, 0));
        lo.set(Element.FIRE, 5, "x");
        lo.set(Element.NONE, 0, "x");
        lo.setActiveSlot(9);
        assertEquals(0, lo.activeSlot());
        assertEquals("", lo.get(Element.FIRE, -1));
        lo.clear(Element.FIRE, 0);
        assertEquals("", lo.get(Element.FIRE, 0));
    }

    @Test
    void writeReadRoundTrip() {
        AbilityLoadout lo = new AbilityLoadout();
        lo.set(Element.FIRE, 1, "f1");
        lo.set(Element.FIRE, 4, "f2");
        lo.set(Element.AIR, 0, "a1");
        lo.setActiveSlot(4);
        lo.setBarElement(Element.AIR);
        lo.setAckSeq(7);
        lo.markCustom(Element.FIRE);
        AbilityLoadout copy = new AbilityLoadout();
        copy.read(lo.write());
        assertEquals("f1", copy.get(Element.FIRE, 1));
        assertEquals("", copy.get(Element.FIRE, 0));
        assertEquals("f2", copy.get(Element.FIRE, 4));
        assertEquals("a1", copy.get(Element.AIR, 0));
        assertEquals(4, copy.activeSlot());
        assertEquals(Element.AIR, copy.barElement());
        assertEquals(7, copy.ackSeq());
        assertTrue(copy.isCustom(Element.FIRE));
        assertFalse(copy.isCustom(Element.AIR));
    }

    @Test
    void readToleratesJunk() {
        Map<String, Object> junk = new HashMap<>();
        junk.put("slots", Map.of("fire", 12, "bogus", "x", "water", "a,a,b,,,,,zzz"));
        junk.put("active", "no");
        junk.put("bar", 5);
        junk.put("ack", "x");
        AbilityLoadout lo = new AbilityLoadout();
        assertDoesNotThrow(() -> lo.read(junk));
        assertEquals("a", lo.get(Element.WATER, 0));
        assertEquals("", lo.get(Element.WATER, 1)); // duplicate dropped
        assertEquals("b", lo.get(Element.WATER, 2));
        assertEquals(0, lo.activeSlot());
        assertEquals(Element.NONE, lo.barElement());
        assertDoesNotThrow(() -> lo.read(null));
        assertTrue(lo.isDefault());
    }

    @Test
    void copyFromIsADeepCopy() {
        AbilityLoadout a = new AbilityLoadout();
        a.set(Element.EARTH, 2, "e");
        AbilityLoadout b = new AbilityLoadout();
        b.copyFrom(a);
        a.set(Element.EARTH, 2, "other");
        assertEquals("e", b.get(Element.EARTH, 2));
    }

    @Test
    void swapExchangesTwoSlots() {
        AbilityLoadout lo = new AbilityLoadout();
        lo.set(Element.FIRE, 0, "a");
        lo.swap(Element.FIRE, 0, 3);
        assertEquals("", lo.get(Element.FIRE, 0));
        assertEquals("a", lo.get(Element.FIRE, 3));
        lo.set(Element.FIRE, 1, "b");
        lo.swap(Element.FIRE, 1, 3);
        assertEquals("a", lo.get(Element.FIRE, 1));
        assertEquals("b", lo.get(Element.FIRE, 3));
    }
}
