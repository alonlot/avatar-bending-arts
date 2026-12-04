package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IceShardRulesTest {
    private static List<IceShardRules.Shard> of(IceShardRules.Kind k, double p, double h, long seed) {
        return IceShardRules.shards(k, p, h, seed);
    }

    @Test
    void theSpireConeStandsAboveTheBlocksAndLeaningShardsRingTheFoot() {
        for (int height = 4; height <= 6; height++) {
            List<IceShardRules.Shard> s = of(IceShardRules.Kind.SPIRE, height, 0, 7);
            IceShardRules.Shard cone = s.get(0);
            assertEquals(1.0, cone.dy(), 1e-9, "straight up");
            assertEquals(height + IceShardRules.SPIRE_TIP_OVER, cone.tipY(), 1e-9, "the point clears the top block");
            assertTrue(cone.radius() >= 1.3, "the foot covers the 3x3 base");
            assertTrue(s.size() >= 8, "a jagged crown of side shards");
            for (IceShardRules.Shard sh : s.subList(1, s.size())) {
                assertTrue(sh.tipY() < cone.tipY(), "the side shards are shorter than the spire");
                assertTrue(Math.hypot(sh.dx(), sh.dz()) > 0.2, "and lean outward");
                assertTrue(Math.hypot(sh.ox(), sh.oz()) > 1.4, "from outside the cone's foot");
            }
        }
    }

    @Test
    void creepingRowShardsAreSmallAndLeanForward() {
        double heading = 0.8;
        for (long seed = 0; seed < 20; seed++) {
            List<IceShardRules.Shard> s = of(IceShardRules.Kind.ROW, 0, heading, seed);
            assertEquals(3, s.size());
            double lo = 9, hi = 0;
            for (IceShardRules.Shard sh : s) {
                assertTrue(sh.length() >= 0.3 && sh.length() <= 1.0, "0.3-1.0 tall: " + sh.length());
                assertTrue(sh.dx() * Math.cos(heading) + sh.dz() * Math.sin(heading) > 0.3, "leans forward");
                assertTrue(Math.abs(sh.ox() * -Math.sin(heading) + sh.oz() * Math.cos(heading)) <= 0.75, "a 1-1.5 wide band");
                lo = Math.min(lo, sh.length());
                hi = Math.max(hi, sh.length());
            }
            assertTrue(hi > lo, "ragged heights");
        }
    }

    @Test
    void theLockRingLeansInRoundTheTarget() {
        for (long seed = 0; seed < 20; seed++) {
            List<IceShardRules.Shard> s = of(IceShardRules.Kind.RING, 1.1, 0, seed);
            assertTrue(s.size() >= 6 && s.size() <= 8, "6-8 shards, got " + s.size());
            for (IceShardRules.Shard sh : s) {
                assertTrue(sh.length() >= 1.2 && sh.length() <= 1.8, "1.2-1.8 tall");
                assertEquals(1.1, Math.hypot(sh.ox(), sh.oz()), 1e-9, "on the ring");
                assertTrue(sh.ox() * sh.dx() + sh.oz() * sh.dz() < 0, "leaning toward the centre");
            }
        }
    }

    @Test
    void aLineColumnIsCappedByAPointAboveItsTopBlock() {
        List<IceShardRules.Shard> s = of(IceShardRules.Kind.COLUMN, 3, 0, 3);
        assertEquals(3 + IceShardRules.COLUMN_TIP_OVER, s.get(0).tipY(), 1e-9);
        assertTrue(s.get(0).radius() >= 0.5 && s.get(0).radius() <= 0.6);
    }

    @Test
    void theSameSeedGivesTheSameShardsAndBadInputsStayFinite() {
        assertEquals(of(IceShardRules.Kind.RING, 1, 0, 5), of(IceShardRules.Kind.RING, 1, 0, 5));
        for (IceShardRules.Kind k : IceShardRules.Kind.values()) {
            for (IceShardRules.Shard sh : of(k, Double.NaN, Double.POSITIVE_INFINITY, 1)) {
                assertTrue(Double.isFinite(sh.length()) && Double.isFinite(sh.dx()) && Double.isFinite(sh.ox()));
            }
        }
    }

    @Test
    void growAndFadeAreEasedAndClamped() {
        assertEquals(0, IceShardRules.grow(-2, 5), 1e-9);
        assertEquals(1, IceShardRules.grow(50, 5), 1e-9);
        assertTrue(IceShardRules.grow(1, 5) > 0.2 && IceShardRules.grow(1, 5) < 1);
        assertEquals(1, IceShardRules.fade(5, 100, 12), 1e-9);
        assertEquals(0, IceShardRules.fade(100, 100, 12), 1e-9);
        assertEquals(0.5, IceShardRules.fade(94, 100, 12), 1e-9);
    }
}
