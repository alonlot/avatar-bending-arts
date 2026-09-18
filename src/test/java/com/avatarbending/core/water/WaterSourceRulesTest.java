package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WaterSourceRulesTest {
    private static SourceReport report(double distance, SourceKind... kinds) {
        return new SourceReport(kinds.length == 0 ? Set.of() : EnumSet.of(kinds[0], kinds), distance);
    }

    @Test
    void condensationAloneOnlyFeedsIceClawsAndIceBreath() {
        SourceReport air = report(Double.POSITIVE_INFINITY, SourceKind.CONDENSATION);
        assertTrue(WaterSourceRules.canDraw("ice_claws", air));
        assertTrue(WaterSourceRules.canDraw("avatarbending:ice_breath", air));
        assertFalse(WaterSourceRules.canDraw("water_bullet", air));
        assertFalse(WaterSourceRules.canDraw("water_whip", air));
        assertFalse(WaterSourceRules.canDraw("healing", air));
    }

    @Test
    void anyBulkSourceFeedsEveryFamily() {
        for (SourceKind bulk : WaterSourceRules.BULK_KINDS) {
            SourceReport r = report(1.0, bulk);
            assertTrue(WaterSourceRules.canDraw("water_bullet", r), bulk.name());
            assertTrue(WaterSourceRules.canDraw("water_spout", r), bulk.name());
        }
    }

    @Test
    void plantsFeedOnlyPlantbending() {
        SourceReport garden = report(2.0, SourceKind.PLANT, SourceKind.CONDENSATION);
        assertTrue(WaterSourceRules.canDraw("plantbending", garden));
        assertFalse(WaterSourceRules.canDraw("water_whip", garden));
    }

    @Test
    void bloodbendingAndPhaseChangeNeedNoSource() {
        assertTrue(WaterSourceRules.canDraw("bloodbending", SourceReport.none()));
        assertTrue(WaterSourceRules.canDraw("phase_change", SourceReport.none()));
        assertFalse(WaterSourceRules.canDraw("ice_claws", SourceReport.none()));
    }

    @Test
    void nullReportDrawsNothing() {
        assertFalse(WaterSourceRules.canDraw("water_whip", null));
        assertEquals(0f, WaterSourceRules.volumeScale(null), 1e-6f);
    }

    @Test
    void volumeScaleFallsOffWithDistanceToTheNearestBlock() {
        assertEquals(1.0f, WaterSourceRules.volumeScale(report(0.5, SourceKind.WATER_SOURCE)), 1e-6f);
        assertEquals(1.0f, WaterSourceRules.volumeScale(report(2.0, SourceKind.ICE)), 1e-6f);
        assertEquals(0.75f, WaterSourceRules.volumeScale(report(4.0, SourceKind.SNOW)), 1e-6f);
        assertEquals(0.5f, WaterSourceRules.volumeScale(report(7.0, SourceKind.CAULDRON)), 1e-6f);
    }

    @Test
    void volumeScaleTakesTheBestAvailableSource() {
        assertEquals(0.8f, WaterSourceRules.volumeScale(
                report(Double.POSITIVE_INFINITY, SourceKind.RAIN, SourceKind.CONDENSATION)), 1e-6f);
        assertEquals(0.6f, WaterSourceRules.volumeScale(
                report(Double.POSITIVE_INFINITY, SourceKind.WATER_SKIN)), 1e-6f);
        assertEquals(0.25f, WaterSourceRules.volumeScale(
                report(Double.POSITIVE_INFINITY, SourceKind.CONDENSATION)), 1e-6f);
        assertEquals(0f, WaterSourceRules.volumeScale(SourceReport.none()), 1e-6f);
    }

    @Test
    void reportIsImmutableAndSanitised() {
        SourceReport r = new SourceReport(null, Double.NaN);
        assertTrue(r.kinds().isEmpty());
        assertEquals(Double.POSITIVE_INFINITY, r.nearestDistance());
        assertThrows(UnsupportedOperationException.class,
                () -> report(1.0, SourceKind.ICE).kinds().add(SourceKind.RAIN));
    }

    @Test
    void hasBulkIgnoresPlantAndCondensation() {
        assertFalse(report(1.0, SourceKind.PLANT, SourceKind.CONDENSATION).hasBulk());
        assertTrue(report(1.0, SourceKind.FLOWING_WATER).hasBulk());
    }
}
