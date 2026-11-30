package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirStateTest {

    @Test
    void freshStateIsAttachmentFreeNeverKilledAndPlain() {
        AirState s = new AirState();
        assertEquals(0f, s.getAttachment());
        assertEquals(0f, s.getKillScore());
        assertEquals(AirState.KILL_SECONDS_CAP, s.getSecondsSinceLastKill(),
                "a player who never killed must read as 'long ago', not 'just now'");
        assertEquals(0, s.clearedTierCount());
        assertFalse(s.isTattooed());
        assertEquals(HeadStyle.NONE, s.getHeadStyle());
        assertFalse(s.isStrictVow());
        assertFalse(s.isTempleBarred());
        assertFalse(s.isGliding());
    }

    @Test
    void attachmentAndKillScoreAreClampedAndRejectNonFinite() {
        AirState s = new AirState();
        s.setAttachment(250f);
        assertEquals(AirState.MAX_ATTACHMENT, s.getAttachment());
        s.setAttachment(-5f);
        assertEquals(0f, s.getAttachment());
        s.setAttachment(Float.NaN);
        assertEquals(0f, s.getAttachment());
        s.setKillScore(Float.POSITIVE_INFINITY);
        assertEquals(0f, s.getKillScore(), "infinity is rejected to the floor, not clamped to max");
        s.setKillScore(999f);
        assertEquals(AirState.MAX_KILL_SCORE, s.getKillScore());
    }

    @Test
    void secondsSinceKillIsClampedToZeroAndCap() {
        AirState s = new AirState();
        s.setSecondsSinceLastKill(-3);
        assertEquals(0, s.getSecondsSinceLastKill());
        s.setSecondsSinceLastKill(Integer.MAX_VALUE);
        assertEquals(AirState.KILL_SECONDS_CAP, s.getSecondsSinceLastKill());
    }

    @Test
    void tiersAreIndexedZeroToThirtyFiveAndCountedOnce() {
        AirState s = new AirState();
        assertTrue(s.clearTier(0));
        assertTrue(s.clearTier(35));
        assertFalse(s.clearTier(35), "clearing an already-cleared tier reports false");
        assertFalse(s.clearTier(36), "tier 36 does not exist (0-based, 36 tiers)");
        assertFalse(s.clearTier(-1));
        assertEquals(2, s.clearedTierCount());
        assertTrue(s.isTierCleared(35));
        assertFalse(s.isTierCleared(36));
    }

    @Test
    void restoredMaskDropsBitsAboveTier35() {
        AirState s = new AirState();
        s.restoreTierMask(-1L); // all 64 bits set, e.g. a corrupt save
        assertEquals(AirState.TIER_COUNT, s.clearedTierCount());
        assertEquals(AirState.ALL_TIERS_MASK, s.tierMask());
    }

    @Test
    void setClearedTierCountClearsExactlyTheFirstN() {
        AirState s = new AirState();
        s.setClearedTierCount(36);
        assertEquals(36, s.clearedTierCount());
        s.setClearedTierCount(5);
        assertEquals(5, s.clearedTierCount());
        assertTrue(s.isTierCleared(4));
        assertFalse(s.isTierCleared(5));
        s.setClearedTierCount(99);
        assertEquals(36, s.clearedTierCount());
        s.setClearedTierCount(-1);
        assertEquals(0, s.clearedTierCount());
    }

    @Test
    void nullHeadStyleBecomesNone() {
        AirState s = new AirState();
        s.setHeadStyle(HeadStyle.SHAVED);
        s.setHeadStyle(null);
        assertEquals(HeadStyle.NONE, s.getHeadStyle());
    }

    @Test
    void headStyleDecodersAreBounded() {
        assertEquals(HeadStyle.FOREHEAD, HeadStyle.byName("FOREHEAD"));
        assertEquals(HeadStyle.NONE, HeadStyle.byName("mohawk"));
        assertEquals(HeadStyle.NONE, HeadStyle.byName(null));
        assertEquals(HeadStyle.SHAVED, HeadStyle.byOrdinal(1));
        assertEquals(HeadStyle.NONE, HeadStyle.byOrdinal(99));
        assertEquals(HeadStyle.NONE, HeadStyle.byOrdinal(-1));
    }

    @Test
    void copyFromCopiesEveryPersistedField() {
        AirState a = new AirState();
        a.setAttachment(12f);
        a.setKillScore(34f);
        a.setSecondsSinceLastKill(56);
        a.clearTier(7);
        a.setTattooed(true);
        a.setHeadStyle(HeadStyle.FOREHEAD);
        a.setStrictVow(true);
        a.setTempleBarred(true);
        a.setGliding(true);

        AirState b = new AirState();
        b.copyFrom(a);
        assertEquals(12f, b.getAttachment());
        assertEquals(34f, b.getKillScore());
        assertEquals(56, b.getSecondsSinceLastKill());
        assertTrue(b.isTierCleared(7));
        assertTrue(b.isTattooed());
        assertEquals(HeadStyle.FOREHEAD, b.getHeadStyle());
        assertTrue(b.isStrictVow());
        assertTrue(b.isTempleBarred());
        assertTrue(b.isGliding());
    }
}
