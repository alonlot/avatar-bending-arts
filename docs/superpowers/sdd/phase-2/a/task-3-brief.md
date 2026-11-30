### Task 3: `WaterIds` and `WaterSourceRules` — the source-proximity rules

Water spec 2.1 "Water source proximity": "a scaling radius check on water, ice, snow, cauldrons,
rain and the water skin. Away from all of it, only Ice Claws and Ice Breath remain usable, both via
condensation." Ice Claws (#5): "uses very little water, so it is the one attack that works off pure
condensation". Plantbending (#15) draws water out of plants.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterIds.java`
- Create: `src/main/java/com/avatarbending/core/water/WaterSourceRules.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterIdsTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterSourceRulesTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces (pure):
  - `WaterIds`: `NAMESPACE_PREFIX = "avatarbending:"`; `static String path(String id)` (strips our prefix only, null → `""`); `static boolean inFamily(String id, String root)` (path equals `root` or starts with `root + "_"`).
  - `WaterSourceRules.SourceKind { WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON, RAIN, WATER_SKIN, PLANT, CONDENSATION }`.
  - `record WaterSourceRules.SourceReport(Set<SourceKind> kinds, double nearestDistance)` — the compact constructor copies `kinds` into an unmodifiable `EnumSet` view (null → empty) and turns NaN/negative distance into `+∞`; methods `boolean has(SourceKind)`, `boolean hasBulk()`; `static SourceReport none()`. `nearestDistance` = distance to the nearest **bulk block** (WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON), `+∞` if none.
  - Constants `BULK_KINDS` (WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON, RAIN, WATER_SKIN), `BULK_BLOCK_KINDS` (the first five), `CONDENSATION_FAMILIES = Set.of("ice_claws", "ice_breath")`, `PLANT_FAMILIES = Set.of("plantbending")`, `SOURCE_FREE_FAMILIES = Set.of("bloodbending", "phase_change")`.
  - `static boolean isBulkBlockKind(SourceKind)`; `static boolean canDraw(String abilityFamily, SourceReport)`; `static float volumeScale(SourceReport)`.
- `canDraw` takes the **family root** (`Ability.family()` per 1D ruling R-INPUT), namespaced or bare.

**Numbers:**

| Rule | Value | Why |
|---|---|---|
| bulk block scale | `clamp(1.25 - d/8, 0.5, 1.0)` → full within 2 blocks, 0.5 from 6 blocks | "power scales with water in the vicinity" |
| rain / snowfall | 0.8 | "every ability may draw from the weather with no source block" — plenty, but not a lake |
| water skin | 0.6 | a carried pouch (8 charges, Plan B) — a traveller's supply, not a river |
| plants | 0.5 | plantbending "water extraction from plants" — modest |
| condensation only | 0.25 | Ice Claws "uses very little water" |
| source-free families | `bloodbending`, `phase_change` | bloodbending bends the target's own blood; Phase Change re-phases constructs the bender already holds (Ruling A-2) |

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/WaterIdsTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterIdsTest {
    @Test
    void pathStripsOnlyOurNamespace() {
        assertEquals("water_whip", WaterIds.path("avatarbending:water_whip"));
        assertEquals("water_whip", WaterIds.path("water_whip"));
        assertEquals("minecraft:water", WaterIds.path("minecraft:water"));
        assertEquals("", WaterIds.path(null));
    }

    @Test
    void familyMatchesRootAndVariantsButNotLookalikes() {
        assertTrue(WaterIds.inFamily("avatarbending:ice_sled", "ice_sled"));
        assertTrue(WaterIds.inFamily("avatarbending:ice_sled_mist_step", "ice_sled"));
        assertFalse(WaterIds.inFamily("avatarbending:ice_sledge", "ice_sled"));
        assertFalse(WaterIds.inFamily("avatarbending:water_whip", "ice_sled"));
    }
}
```

`src/test/java/com/avatarbending/core/water/WaterSourceRulesTest.java`:

```java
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
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterIdsTest*' --tests '*WaterSourceRulesTest*' --console=plain`
Expected: FAIL — `cannot find symbol` for `WaterIds` / `WaterSourceRules`.

- [ ] **Step 3: Implement `WaterIds`**

`src/main/java/com/avatarbending/core/water/WaterIds.java`:

```java
package com.avatarbending.core.water;

/**
 * Ability-id helpers shared by the water rules. Ability ids are stored namespaced
 * ("avatarbending:water_whip"); the contract's family lists are bare paths. Pure.
 */
public final class WaterIds {
    public static final String NAMESPACE_PREFIX = "avatarbending:";

    private WaterIds() {}

    public static String path(String id) {
        if (id == null) return "";
        return id.startsWith(NAMESPACE_PREFIX) ? id.substring(NAMESPACE_PREFIX.length()) : id;
    }

    /** True for the family root itself and its variants ("ice_sled", "ice_sled_ramp"). */
    public static boolean inFamily(String id, String root) {
        String p = path(id);
        return p.equals(root) || p.startsWith(root + "_");
    }
}
```

- [ ] **Step 4: Implement `WaterSourceRules`**

`src/main/java/com/avatarbending/core/water/WaterSourceRules.java`:

```java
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
```

- [ ] **Step 5: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterIdsTest*' --tests '*WaterSourceRulesTest*' --console=plain`
Expected: PASS, 11 tests (2 + 9).

- [ ] **Step 6: Prove the condensation rule can fail**

In `canDraw`, temporarily replace `CONDENSATION_FAMILIES.contains(family) && report.has(SourceKind.CONDENSATION)`
with `report.has(SourceKind.CONDENSATION)`. Re-run Step 5. Expected: RED —
`condensationAloneOnlyFeedsIceClawsAndIceBreath` fails on `water_bullet`. Restore; green.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterIds.java src/main/java/com/avatarbending/core/water/WaterSourceRules.java src/test/java/com/avatarbending/core/water/WaterIdsTest.java src/test/java/com/avatarbending/core/water/WaterSourceRulesTest.java
git commit -m "feat(water): add water source kinds, draw rules and volume scaling

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

