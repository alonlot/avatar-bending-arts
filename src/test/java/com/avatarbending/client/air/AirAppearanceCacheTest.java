package com.avatarbending.client.air;

import com.avatarbending.core.air.HeadStyle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Batch-1 review m2/m3: bounded without clearing everyone, forgets entities that leave. */
class AirAppearanceCacheTest {
    private static final AirAppearanceCache.Appearance TATTOOED =
            new AirAppearanceCache.Appearance(true, HeadStyle.NONE, false);

    @AfterEach
    void reset() {
        AirAppearanceCache.clear();
    }

    @Test
    void overflowEvictsOnlyTheLeastRecentlyUsedEntry() {
        for (int id = 0; id < AirAppearanceCache.MAX_ENTRIES; id++) AirAppearanceCache.put(id, TATTOOED);
        AirAppearanceCache.get(0); // 0 was just rendered, so 1 is now the stalest

        AirAppearanceCache.put(10_000, TATTOOED);

        assertEquals(AirAppearanceCache.MAX_ENTRIES, AirAppearanceCache.size());
        assertEquals(TATTOOED, AirAppearanceCache.get(0), "a recently read entry survives");
        assertEquals(AirAppearanceCache.Appearance.NONE, AirAppearanceCache.get(1), "the stalest one goes");
        assertEquals(TATTOOED, AirAppearanceCache.get(2), "everything else survives (no clear-all)");
        assertEquals(TATTOOED, AirAppearanceCache.get(10_000));
    }

    @Test
    void anEntityThatLeavesIsForgotten() {
        AirAppearanceCache.put(7, TATTOOED);
        AirAppearanceCache.put(8, TATTOOED);

        AirAppearanceCache.remove(7);

        assertEquals(AirAppearanceCache.Appearance.NONE, AirAppearanceCache.get(7));
        assertEquals(TATTOOED, AirAppearanceCache.get(8));
    }

    @Test
    void clearForgetsEverything() {
        AirAppearanceCache.put(7, TATTOOED);
        AirAppearanceCache.clear();
        assertEquals(0, AirAppearanceCache.size());
    }
}
