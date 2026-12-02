package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MudBlindMathTest {
    @Test
    void fullThenFadesThenGone() {
        assertEquals(MudBlindMath.MAX_ALPHA, MudBlindMath.alpha(80), 1e-6);
        assertTrue(MudBlindMath.alpha(10) < MudBlindMath.alpha(20));
        assertEquals(0f, MudBlindMath.alpha(0));
        assertEquals(0f, MudBlindMath.alpha(-5));
    }

    @Test
    void blobsAreStableAndOnScreen() {
        for (int i = 0; i < MudBlindMath.BLOBS; i++) {
            float[] a = MudBlindMath.blob(i, 7), b = MudBlindMath.blob(i, 7);
            assertArrayEquals(a, b);
            assertTrue(a[0] >= 0 && a[0] <= 1 && a[1] >= 0 && a[1] <= 1 && a[2] > 0.05f && a[2] < 0.2f);
        }
        assertFalse(java.util.Arrays.equals(MudBlindMath.blob(0, 7), MudBlindMath.blob(1, 7)));
    }
}
