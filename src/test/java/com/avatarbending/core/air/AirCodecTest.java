package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AirCodecTest {

    @Test
    void everyFieldSurvivesAWriteReadCycle() {
        AirState s = new AirState();
        s.setAttachment(42.5f);
        s.setKillScore(61f);
        s.setSecondsSinceLastKill(900);
        s.clearTier(3);
        s.clearTier(30);
        s.setTattooed(true);
        s.setHeadStyle(HeadStyle.SHAVED);
        s.setStrictVow(true);
        s.setTempleBarred(true);
        s.setGliding(true);

        AirState r = AirCodec.read(AirCodec.write(s));

        assertEquals(42.5f, r.getAttachment(), 1e-6f);
        assertEquals(61f, r.getKillScore(), 1e-6f);
        assertEquals(900, r.getSecondsSinceLastKill());
        assertEquals(s.tierMask(), r.tierMask());
        assertTrue(r.isTattooed());
        assertEquals(HeadStyle.SHAVED, r.getHeadStyle());
        assertTrue(r.isStrictVow());
        assertTrue(r.isTempleBarred());
        assertTrue(r.isGliding());
    }

    @Test
    void writeUsesTheExactBoxedTypesTheNbtBridgeExpects() {
        Map<String, Object> m = AirCodec.write(new AirState());
        assertInstanceOf(Float.class, m.get(AirCodec.ATTACHMENT));
        assertInstanceOf(Float.class, m.get(AirCodec.KILL_SCORE));
        assertInstanceOf(Integer.class, m.get(AirCodec.SECONDS_SINCE_KILL));
        assertInstanceOf(Long.class, m.get(AirCodec.TIERS));
        assertInstanceOf(Boolean.class, m.get(AirCodec.TATTOOED));
        assertInstanceOf(String.class, m.get(AirCodec.HEAD));
        assertInstanceOf(Boolean.class, m.get(AirCodec.STRICT_VOW));
        assertInstanceOf(Boolean.class, m.get(AirCodec.TEMPLE_BARRED));
        assertInstanceOf(Boolean.class, m.get(AirCodec.GLIDING));
        assertEquals(9, m.size(), "one key per persisted field, nothing else");
    }

    @Test
    void emptyMapReadsAsAFreshState() {
        AirState r = AirCodec.read(Map.of());
        assertEquals(0f, r.getAttachment());
        assertEquals(AirState.KILL_SECONDS_CAP, r.getSecondsSinceLastKill());
        assertEquals(0, r.clearedTierCount());
        assertEquals(HeadStyle.NONE, r.getHeadStyle());
    }

    @Test
    void wrongTypesAreIgnoredNotThrown() {
        Map<String, Object> bad = new HashMap<>();
        bad.put(AirCodec.ATTACHMENT, "lots");
        bad.put(AirCodec.TIERS, "all of them");
        bad.put(AirCodec.TATTOOED, 1);
        bad.put(AirCodec.HEAD, 7);
        AirState r = assertDoesNotThrow(() -> AirCodec.read(bad));
        assertEquals(0f, r.getAttachment());
        assertEquals(0, r.clearedTierCount());
        assertFalse(r.isTattooed());
        assertEquals(HeadStyle.NONE, r.getHeadStyle());
    }

    @Test
    void outOfRangeValuesAreClampedOnRead() {
        Map<String, Object> m = new HashMap<>();
        m.put(AirCodec.ATTACHMENT, 1000f);
        m.put(AirCodec.TIERS, -1L);
        AirState r = AirCodec.read(m);
        assertEquals(AirState.MAX_ATTACHMENT, r.getAttachment());
        assertEquals(AirState.TIER_COUNT, r.clearedTierCount());
        assertEquals(AirState.ALL_TIERS_MASK, r.tierMask(), "bits above tier 35 must be dropped on read");
    }
}
