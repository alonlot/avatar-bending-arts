package com.avatarbending.server;

import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The gate verdict is sanitised before AbilityCaster multiplies a chi cost by it (fix batch minors). */
class CastGatesTest {
    @Test
    void theCostMultiplierIsClampedToZeroToFour() {
        assertEquals(4f, new CastGates.Verdict(true, 1000f, null, () -> {}).costMultiplier());
        assertEquals(0f, new CastGates.Verdict(true, -3f, null, () -> {}).costMultiplier(),
                "a negative multiplier would REFUND chi");
        assertEquals(4f, new CastGates.Verdict(true, Float.POSITIVE_INFINITY, null, () -> {}).costMultiplier());
        assertEquals(1f, new CastGates.Verdict(true, Float.NaN, null, () -> {}).costMultiplier(),
                "NaN is not a price: it falls back to the plain cost");
        assertEquals(0.5f, new CastGates.Verdict(true, 0.5f, null, () -> {}).costMultiplier());
    }

    @Test
    void aNullCommitIsANoOp() {
        CastGates.Verdict v = new CastGates.Verdict(true, 1f, null, null);
        assertNotNull(v.onCommit());
        assertDoesNotThrow(() -> v.onCommit().run());
    }

    @Test
    void registerReturnsTheReplacedGateAndRestorePutsItBack() {
        CastGates.Gate a = (p, s, ab, c) -> CastGates.Verdict.ALLOW;
        CastGates.Gate b = (p, s, ab, c) -> CastGates.Verdict.deny("x");
        CastGates.Gate original = CastGates.unregister(Element.AIR);
        try {
            assertNull(CastGates.register(Element.AIR, a));
            assertSame(a, CastGates.register(Element.AIR, b));
            CastGates.restore(Element.AIR, a);
            assertSame(a, CastGates.unregister(Element.AIR));
            CastGates.restore(Element.AIR, null);
            assertNull(CastGates.unregister(Element.AIR), "restoring 'none' leaves no gate");
        } finally {
            CastGates.restore(Element.AIR, original);
        }
    }
}
