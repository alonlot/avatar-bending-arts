package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WaterProfileTest {
    private static WaterProfile everythingSet() {
        WaterProfile p = new WaterProfile();
        p.setBloodbender(true);
        p.setEclipseStrippedUntilDay(64L);
        p.setOasisBlessingUntil(123_456L);
        p.setPushPullWindowUntil(789L);
        p.setIceDodgingMark("wise");
        p.setBetrothedTo(UUID.fromString("12345678-1234-1234-1234-123456789abc"));
        p.setWaterSkinGranted(true);
        return p;
    }

    @Test
    void defaultsAreEmpty() {
        WaterProfile p = new WaterProfile();
        assertFalse(p.isBloodbender());
        assertEquals(-1L, p.getEclipseStrippedUntilDay());
        assertEquals(-1L, p.getOasisBlessingUntil());
        assertEquals(-1L, p.getPushPullWindowUntil());
        assertEquals("", p.getIceDodgingMark());
        assertNull(p.getBetrothedTo());
        assertFalse(p.isWaterSkinGranted());
    }

    @Test
    void roundTripPreservesEveryField() {
        WaterProfile original = everythingSet();
        WaterProfile restored = WaterProfile.read(original.write());
        assertEquals(original, restored);
        assertEquals(original.hashCode(), restored.hashCode());
    }

    @Test
    void roundTripOfDefaultsOmitsThePartner() {
        Map<String, Object> flat = new WaterProfile().write();
        assertFalse(flat.containsKey(WaterProfile.BETROTHED_TO));
        assertEquals(new WaterProfile(), WaterProfile.read(flat));
    }

    @Test
    void emptyOrNullMapReadsAsDefaults() {
        assertEquals(new WaterProfile(), WaterProfile.read(Map.of()));
        assertEquals(new WaterProfile(), WaterProfile.read(null));
    }

    @Test
    void readerAcceptsAnyNumberForLongs() {
        Map<String, Object> flat = new HashMap<>();
        flat.put(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY, 16);
        assertEquals(16L, WaterProfile.read(flat).getEclipseStrippedUntilDay());
    }

    @Test
    void badDataFallsBackInsteadOfThrowing() {
        Map<String, Object> flat = new HashMap<>();
        flat.put(WaterProfile.ICE_DODGING_MARK, "coward");
        flat.put(WaterProfile.BETROTHED_TO, "not-a-uuid");
        flat.put(WaterProfile.BLOODBENDER, "yes");
        WaterProfile p = WaterProfile.read(flat);
        assertEquals("", p.getIceDodgingMark());
        assertNull(p.getBetrothedTo());
        assertFalse(p.isBloodbender());
    }

    @Test
    void invalidMarkIsNormalised() {
        WaterProfile p = new WaterProfile();
        p.setIceDodgingMark("brave");
        assertEquals("brave", p.getIceDodgingMark());
        p.setIceDodgingMark(null);
        assertEquals("", p.getIceDodgingMark());
        p.setIceDodgingMark("Trusted");
        assertEquals("", p.getIceDodgingMark());
    }

    @Test
    void untilFieldsAreExclusiveAndMinusOneMeansNever() {
        WaterProfile p = new WaterProfile();
        assertFalse(p.isStripped(0L));
        assertFalse(p.hasOasisBlessing(0L));
        assertFalse(p.pushPullWindowOpen(0L));
        p.setEclipseStrippedUntilDay(8L);
        p.setOasisBlessingUntil(1000L);
        p.setPushPullWindowUntil(60L);
        assertTrue(p.isStripped(7L));
        assertFalse(p.isStripped(8L));
        assertTrue(p.hasOasisBlessing(999L));
        assertFalse(p.hasOasisBlessing(1000L));
        assertTrue(p.pushPullWindowOpen(59L));
        assertFalse(p.pushPullWindowOpen(60L));
    }
}
