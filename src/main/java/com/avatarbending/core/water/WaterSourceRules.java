package com.avatarbending.core.water;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Water spec 2.1 "Water source proximity" — canon's defining weakness: power scales with water in
 * the vicinity. WaterSourceScanner builds a {@link SourceReport} from the world; abilities (Plan D)
 * ask {@link #canDraw} and scale their mass by {@link #volumeScale}. Pure: no Minecraft types.
 */
public final class WaterSourceRules {
    public enum SourceKind {
        WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON, RAIN, WATER_SKIN, PLANT, CONDENSATION
    }

    /** Sources any water ability can draw from. */
    public static final Set<SourceKind> BULK_KINDS = Collections.unmodifiableSet(EnumSet.of(
            SourceKind.WATER_SOURCE, SourceKind.FLOWING_WATER, SourceKind.ICE, SourceKind.SNOW,
            SourceKind.CAULDRON, SourceKind.RAIN, SourceKind.WATER_SKIN));
    /** Bulk sources that are blocks in the world, and so have a distance. */
    public static final Set<SourceKind> BULK_BLOCK_KINDS = Collections.unmodifiableSet(EnumSet.of(
            SourceKind.WATER_SOURCE, SourceKind.FLOWING_WATER, SourceKind.ICE, SourceKind.SNOW,
            SourceKind.CAULDRON));
    /** Canon: Ice Claws "uses very little water"; Ice Breath condenses vapor from the air. */
    public static final Set<String> CONDENSATION_FAMILIES = Set.of("ice_claws", "ice_breath");
    /** Plantbending #15 draws water out of plants. */
    public static final Set<String> PLANT_FAMILIES = Set.of("plantbending");
    /** Bloodbending bends the target's own blood; Phase Change re-phases water already held. */
    public static final Set<String> SOURCE_FREE_FAMILIES = Set.of("bloodbending", "phase_change");

    public static final float RAIN_SCALE = 0.8f;
    public static final float WATER_SKIN_SCALE = 0.6f;
    public static final float PLANT_SCALE = 0.5f;
    public static final float CONDENSATION_SCALE = 0.25f;

    /**
     * @param nearestDistance blocks from the player to the nearest bulk block source
     *                        (WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON); +infinity if none.
     */
    public record SourceReport(Set<SourceKind> kinds, double nearestDistance) {
        public SourceReport {
            EnumSet<SourceKind> copy = EnumSet.noneOf(SourceKind.class);
            if (kinds != null) copy.addAll(kinds);
            kinds = Collections.unmodifiableSet(copy);
            if (Double.isNaN(nearestDistance) || nearestDistance < 0) {
                nearestDistance = Double.POSITIVE_INFINITY;
            }
        }

        public static SourceReport none() {
            return new SourceReport(Set.of(), Double.POSITIVE_INFINITY);
        }

        public boolean has(SourceKind kind) {
            return kinds.contains(kind);
        }

        public boolean hasBulk() {
            for (SourceKind k : kinds) if (BULK_KINDS.contains(k)) return true;
            return false;
        }
    }

    private WaterSourceRules() {}

    public static boolean isBulkBlockKind(SourceKind kind) {
        return BULK_BLOCK_KINDS.contains(kind);
    }

    /** @param abilityFamily the family root id, namespaced or bare ("avatarbending:ice_claws"). */
    public static boolean canDraw(String abilityFamily, SourceReport report) {
        if (report == null) return false;
        String family = WaterIds.path(abilityFamily);
        if (SOURCE_FREE_FAMILIES.contains(family)) return true;
        if (report.hasBulk()) return true;
        if (CONDENSATION_FAMILIES.contains(family) && report.has(SourceKind.CONDENSATION)) return true;
        return PLANT_FAMILIES.contains(family) && report.has(SourceKind.PLANT);
    }

    /** 0..1 multiplier on how much water a cast can gather; the best available source wins. */
    public static float volumeScale(SourceReport report) {
        if (report == null) return 0f;
        float best = 0f;
        boolean anyBlock = false;
        for (SourceKind k : report.kinds()) if (isBulkBlockKind(k)) anyBlock = true;
        if (anyBlock) {
            float byDistance = (float) (1.25 - report.nearestDistance() / 8.0);
            best = Math.max(best, Math.max(0.5f, Math.min(1.0f, byDistance)));
        }
        if (report.has(SourceKind.RAIN)) best = Math.max(best, RAIN_SCALE);
        if (report.has(SourceKind.WATER_SKIN)) best = Math.max(best, WATER_SKIN_SCALE);
        if (report.has(SourceKind.PLANT)) best = Math.max(best, PLANT_SCALE);
        if (report.has(SourceKind.CONDENSATION)) best = Math.max(best, CONDENSATION_SCALE);
        return best;
    }
}
