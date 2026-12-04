package com.avatarbending.core.combat;

import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImpactFlashTest {

    @Test
    void screenTicksRunFromTwoToSeven() {
        assertEquals(2, ImpactFlash.screenTicks(8f));
        assertEquals(2, ImpactFlash.screenTicks(0f));
        assertEquals(3, ImpactFlash.screenTicks(11f));
        assertEquals(7, ImpactFlash.screenTicks(23f));
        assertEquals(7, ImpactFlash.screenTicks(500f));
    }

    @Test
    void alphaIsBrightestFirstAndFallsToZero() {
        float a0 = ImpactFlash.alpha(0f, 4, 1f);
        float a2 = ImpactFlash.alpha(2f, 4, 1f);
        assertEquals(ImpactFlash.PEAK_ALPHA, a0, 1e-6f);
        assertEquals(ImpactFlash.PEAK_ALPHA / 2, a2, 1e-6f);
        assertEquals(0f, ImpactFlash.alpha(4f, 4, 1f));
        assertEquals(0f, ImpactFlash.alpha(9f, 4, 1f));
        assertTrue(a0 > ImpactFlash.alpha(1f, 4, 1f));
    }

    @Test
    void strengthScalesTheAlphaAndZeroTurnsItOff() {
        assertEquals(ImpactFlash.PEAK_ALPHA / 2, ImpactFlash.alpha(0f, 4, 0.5f), 1e-6f);
        assertEquals(0f, ImpactFlash.alpha(0f, 4, 0f));
        assertEquals(ImpactFlash.PEAK_ALPHA, ImpactFlash.alpha(0f, 4, 7f), 1e-6f, "strength is clamped to 1");
        assertEquals(0f, ImpactFlash.alpha(0f, 4, -1f));
    }

    @Test
    void alphaGuardsBadInput() {
        assertEquals(0f, ImpactFlash.alpha(-1f, 4, 1f));
        assertEquals(0f, ImpactFlash.alpha(0f, 0, 1f));
    }

    @Test
    void aTwoTickPureWhiteFlashIsVisibleOnTwoFrames() {
        assertTrue(ImpactFlash.alpha(0f, 2, 1f) > 0.5f);
        assertTrue(ImpactFlash.alpha(1f, 2, 1f) > 0f);
        assertEquals(0f, ImpactFlash.alpha(2f, 2, 1f));
    }

    @Test
    void screenFlashRules() {
        assertTrue(ImpactFlash.screenFlashFor(true, 8.0, false, 10f));
        assertFalse(ImpactFlash.screenFlashFor(true, 8.01, false, 10f));
        assertFalse(ImpactFlash.screenFlashFor(false, 2.0, false, 5f));
        assertTrue(ImpactFlash.screenFlashFor(false, 30.0, true, 6f), "the hit player sees a hard hit");
        assertFalse(ImpactFlash.screenFlashFor(false, 0.0, true, 5.9f));
    }

    @Test
    void coloursAreMostlyWhite() {
        for (Element e : Element.values()) {
            int c = ImpactFlash.colorFor(e);
            assertTrue(((c >> 16) & 255) >= 0xBF && ((c >> 8) & 255) >= 0xBF && (c & 255) >= 0x80, e + " " + Integer.toHexString(c));
        }
        assertEquals(0xFFFFFF, ImpactFlash.colorFor(Element.NONE));
        assertEquals(2, ImpactFlash.TARGET_FLASH_TICKS);
    }
}
