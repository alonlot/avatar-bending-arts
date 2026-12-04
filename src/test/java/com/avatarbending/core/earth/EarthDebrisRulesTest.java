package com.avatarbending.core.earth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.avatarbending.core.combat.CleanVfx;
import org.junit.jupiter.api.Test;

class EarthDebrisRulesTest {

    @Test
    void aHeadSizeRockBreaksIntoSixToTenChunks() {
        for (float mass : new float[] {0f, 0.05f, 0.2f, 0.5f, 0.89f}) {
            int n = EarthDebrisRules.pieces(mass);
            assertFalse(EarthDebrisRules.slabs(mass), "mass " + mass);
            assertTrue(n >= EarthDebrisRules.CHUNKS_MIN && n <= EarthDebrisRules.CHUNKS_MAX, "mass " + mass + " gave " + n);
        }
        assertEquals(6, EarthDebrisRules.pieces(0f));
        assertEquals(CleanVfx.EARTH_CHUNKS_MIN, EarthDebrisRules.CHUNKS_MIN);
        assertEquals(CleanVfx.EARTH_CHUNKS_MAX, EarthDebrisRules.CHUNKS_MAX);
    }

    @Test
    void aBoulderBreaksIntoThreeOrFourSlabs() {
        for (float mass : new float[] {0.9f, 1f, 1.9f, 2f, 5f, 40f}) {
            int n = EarthDebrisRules.pieces(mass);
            assertTrue(EarthDebrisRules.slabs(mass), "mass " + mass);
            assertTrue(n >= EarthDebrisRules.SLABS_MIN && n <= EarthDebrisRules.SLABS_MAX, "mass " + mass + " gave " + n);
        }
        assertEquals(3, EarthDebrisRules.pieces(1f));
        assertEquals(4, EarthDebrisRules.pieces(3f));
        assertTrue(EarthDebrisRules.pieceScale(1f) > EarthDebrisRules.pieceScale(0.3f), "slabs are bigger than chunks");
        assertEquals(CleanVfx.EARTH_SLABS_MIN, EarthDebrisRules.SLABS_MIN);
        assertEquals(CleanVfx.EARTH_SLABS_MAX, EarthDebrisRules.SLABS_MAX);
    }

    @Test
    void piecesAreGoneFast() {
        assertTrue(EarthDebrisRules.pieceLife(0.3f) <= 14);
        assertTrue(EarthDebrisRules.pieceLife(2f) <= 16);
        // the sprite adds up to a third on top of its base life
        assertTrue(EarthDebrisRules.pieceLife(2f) * 4 / 3 + 1 < 25);
    }

    @Test
    void breakPuffsAreThreeToEightAndLiveTenToFiftyFiveTicks() {
        for (float mass : new float[] {0f, 0.2f, 0.9f, 1f, 3f, 100f, Float.NaN}) {
            int n = EarthDebrisRules.puffs(mass);
            assertTrue(n >= EarthDebrisRules.PUFFS_MIN && n <= EarthDebrisRules.PUFFS_MAX, "mass " + mass + " gave " + n);
            int life = EarthDebrisRules.puffLife(mass);
            assertTrue(life >= CleanVfx.PUFF_LIFE_MIN, "life " + life);
            int longest = life + life / 3;
            assertTrue(longest <= CleanVfx.PUFF_LIFE_MAX, "longest life " + longest);
            float size = EarthDebrisRules.puffScale(mass);
            assertTrue(size >= 2f && size <= 4.5f, "size " + size);
        }
    }

    @Test
    void puffsOnAStruckCreatureAreSmallAndShort() {
        assertTrue(EarthDebrisRules.CREATURE_PUFF_SCALE < EarthDebrisRules.puffScale(0f) * 0.7f);
        assertTrue(EarthDebrisRules.CREATURE_PUFF_LIFE >= CleanVfx.PUFF_LIFE_MIN);
        assertTrue(EarthDebrisRules.CREATURE_PUFF_LIFE * 4 / 3 < 30, "gone well inside 55 ticks");
    }

    @Test
    void capLifeKeepsEveryPuffInsideTheCleanRange() {
        assertEquals(10, EarthDebrisRules.capLife(1));
        assertEquals(10, EarthDebrisRules.capLife(8));
        assertEquals(24, EarthDebrisRules.capLife(24));
        assertEquals(EarthDebrisRules.PUFF_BASE_LIFE_MAX, EarthDebrisRules.capLife(500));
        assertTrue(EarthDebrisRules.PUFF_BASE_LIFE_MAX + EarthDebrisRules.PUFF_BASE_LIFE_MAX / 3 <= CleanVfx.PUFF_LIFE_MAX);
    }

    @Test
    void oldCallCountsAreCutToAFewBoldPieces() {
        assertEquals(1, EarthDebrisRules.chunksFromLegacy(0));
        assertEquals(6, EarthDebrisRules.chunksFromLegacy(30));
        assertEquals(6, EarthDebrisRules.chunksFromLegacy(500));
        assertEquals(1, EarthDebrisRules.puffsFromLegacy(2));
        assertEquals(4, EarthDebrisRules.puffsFromLegacy(24));
        assertEquals(4, EarthDebrisRules.puffsFromLegacy(500));
        int tear = EarthDebrisRules.tearOutChunks(1f);
        assertTrue(tear >= 6 && tear <= 10);
        assertEquals(6, EarthDebrisRules.tearOutChunks(0f));
    }

    @Test
    void aBurstSharedByManyCallsStaysInsideTheRules() {
        EarthDebrisRules.Budget b = new EarthDebrisRules.Budget();
        int chunks = 0, puffs = 0;
        // an impact that used to ask chips 24 + crumble 30 + debris 12 + dust 16 + ring 14, all in one tick
        for (int want : new int[] {6, 6, 6, 6}) chunks += b.take(0, 1, 64, 1, 100, EarthDebrisRules.Kind.CHUNK, want);
        for (int want : new int[] {4, 4, 4, 4}) puffs += b.take(0, 1, 64, 1, 101, EarthDebrisRules.Kind.PUFF, want);
        assertEquals(EarthDebrisRules.BURST_CHUNKS, chunks);
        assertEquals(EarthDebrisRules.BURST_PUFFS, puffs);
        assertEquals(0, b.take(0, 1, 64, 1, 102, EarthDebrisRules.Kind.CHUNK, 3), "still inside the window");
        // the window ends: a new burst gets its own budget
        assertEquals(6, b.take(0, 1, 64, 1, 100 + EarthDebrisRules.WINDOW, EarthDebrisRules.Kind.CHUNK, 6));
        // another place is another burst
        assertEquals(6, b.take(0, 40, 64, 1, 100, EarthDebrisRules.Kind.CHUNK, 6));
        assertEquals(0, b.take(0, 1, 64, 1, 100, EarthDebrisRules.Kind.PUFF, 0));
    }
}
