package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Batch-2 review n3: BisonWhistleItem.blow(range) is public (Breath of Wind amplifies it), so it is clamped. */
class WhistleRangeTest {

    @Test
    void rangeIsClampedToTheMaximum() {
        assertEquals(WhistleRange.MAX_CALL_RANGE, WhistleRange.clamp(1e9), 1e-9);
        assertEquals(WhistleRange.MAX_CALL_RANGE, WhistleRange.clamp(Double.POSITIVE_INFINITY), 1e-9);
        assertTrue(WhistleRange.MAX_CALL_RANGE > WhistleRange.CALL_RANGE,
                "an amplified whistle can reach further than a plain one");
    }

    @Test
    void ordinaryRangesPassThroughAndNonsenseReachesNobody() {
        assertEquals(6.0, WhistleRange.clamp(6.0), 1e-9);
        assertEquals(WhistleRange.CALL_RANGE, WhistleRange.clamp(WhistleRange.CALL_RANGE), 1e-9);
        assertEquals(0.0, WhistleRange.clamp(-5.0), 1e-9);
        assertEquals(0.0, WhistleRange.clamp(Double.NaN), 1e-9);
    }
}
