### Task 2: `WaterPhase`, `LunarCalendar`, `LunarEclipseSchedule` (D8) and `LunarWatch`

Water spec 2.1 "Lunar attunement" (power scales with night and moon phase, "absolute zenith during a
full moon") and "Lunar eclipse" (a complete loss of waterbending), with D8's schedule. Mirrors 1D's
`SolarEclipseSchedule`, but the unit is full moons, not days.

**Vanilla facts this task relies on (verified with `javap -c` on the mapped Forge jar):**
`DimensionType.moonPhase(long)` compiles to `(int)(dayTime / 24000L % 8L + 8L) % 8`;
`LevelTimeAccess.getMoonPhase()` is `dimensionType().moonPhase(dayTime())`; and
`DimensionType.MOON_BRIGHTNESS_PER_PHASE[0] == 1.0f` (the static initialiser stores `fconst_1` at
index 0), so **phase 0 is the full moon** and phase 4 the new moon. Night is `[13000, 23000)` of the
day (contract), midnight is 18000.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterPhase.java`
- Create: `src/main/java/com/avatarbending/core/water/LunarCalendar.java`
- Create: `src/main/java/com/avatarbending/core/water/LunarEclipseSchedule.java`
- Create: `src/main/java/com/avatarbending/core/water/LunarWatch.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterPhaseTest.java`
- Test: `src/test/java/com/avatarbending/core/water/LunarCalendarTest.java`
- Test: `src/test/java/com/avatarbending/core/water/LunarEclipseScheduleTest.java`
- Test: `src/test/java/com/avatarbending/core/water/LunarWatchTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces (all pure):
  - `enum WaterPhase { LIQUID, ICE, VAPOR }`, `WaterPhase next()`, `String getSerializedName()`, `static WaterPhase byName(String)` (unknown/null → `LIQUID`).
  - `LunarCalendar`: `DAY_LENGTH = 24000L`, `NIGHT_START = 13000L`, `NIGHT_END = 23000L`, `MIDNIGHT = 18000L`; `static int moonPhase(long dayTime)`; `static long timeOfDay(long dayTime)` (`floorMod`); `static long dayIndex(long dayTime)` (`floorDiv`); `static boolean isNight(long)`; `static boolean isFullMoonNight(long)`; `static float nightStrength(long)`; `static float moonFullness(int phase)`.
  - `LunarEclipseSchedule`: `PERIOD_FULL_MOONS = 8`, `WINDOW_START = 16000L`, `WINDOW_END = 20000L`; `static boolean isEclipse(long dayTime)`; `static boolean isEclipse(long dayTime, int periodFullMoons)`; `static long nextFullMoonDay(long dayTime)` (the first full-moon **day index** strictly after the current day).
  - `LunarWatch`: `enum Event { FULL_MOON_RISE, ECLIPSE_START, ECLIPSE_END }`; `record Phase(boolean fullMoonNight, boolean eclipse)` with `static Phase at(long dayTime, int periodFullMoons)`; `static List<Event> between(Phase before, Phase after)` (`before == null` → empty list).

**Numbers, each justified against the spec:**

| Constant | Value | Why |
|---|---|---|
| `nightStrength` | 0 at 13000, 1 at 18000, 0 at 23000 (linear) | contract "0..1 peaking at 18000"; spec "stronger at night" |
| `moonFullness(p)` | `1 - min(p, 8-p)/4` → 1, .75, .5, .25, 0, .25, .5, .75 | contract "1 at 0, 0 at 4"; identical to vanilla's own moon-brightness table |
| eclipse full moon | the **8th, 16th, ...** full moon (full-moon index `% 8 == 7`, first on day 56) | D8 "every 8th full moon"; counting day 0 as the 1st means a brand-new world is never eclipsed on its first night |
| eclipse window | ticks 16000-20000 of that night | D8 / ruling P-4 (shortened per spec open item 6) |

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/WaterPhaseTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterPhaseTest {
    @Test
    void nextCyclesLiquidIceVaporLiquid() {
        assertEquals(WaterPhase.ICE, WaterPhase.LIQUID.next());
        assertEquals(WaterPhase.VAPOR, WaterPhase.ICE.next());
        assertEquals(WaterPhase.LIQUID, WaterPhase.VAPOR.next());
    }

    @Test
    void serializedNamesRoundTrip() {
        for (WaterPhase p : WaterPhase.values()) {
            assertEquals(p, WaterPhase.byName(p.getSerializedName()));
        }
    }

    @Test
    void unknownNameFallsBackToLiquid() {
        assertEquals(WaterPhase.LIQUID, WaterPhase.byName("plasma"));
        assertEquals(WaterPhase.LIQUID, WaterPhase.byName(null));
    }
}
```

`src/test/java/com/avatarbending/core/water/LunarCalendarTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LunarCalendarTest {
    private static final long DAY = 24000L;

    @Test
    void moonPhaseMatchesVanillaKnownValues() {
        assertEquals(0, LunarCalendar.moonPhase(0L));
        assertEquals(0, LunarCalendar.moonPhase(23999L));
        assertEquals(1, LunarCalendar.moonPhase(DAY));
        assertEquals(7, LunarCalendar.moonPhase(7 * DAY));
        assertEquals(0, LunarCalendar.moonPhase(8 * DAY));
        assertEquals(4, LunarCalendar.moonPhase(4 * DAY + 18000L));
    }

    @Test
    void moonPhaseUsesVanillaTruncationForNegativeTimes() {
        // vanilla: (int)(dayTime / 24000L % 8L + 8L) % 8 truncates toward zero
        assertEquals(0, LunarCalendar.moonPhase(-1L));
        assertEquals(7, LunarCalendar.moonPhase(-DAY));
    }

    @Test
    void nightIsThirteenThousandToTwentyThreeThousand() {
        assertFalse(LunarCalendar.isNight(12999L));
        assertTrue(LunarCalendar.isNight(13000L));
        assertTrue(LunarCalendar.isNight(22999L));
        assertFalse(LunarCalendar.isNight(23000L));
        assertTrue(LunarCalendar.isNight(5 * DAY + 18000L));
    }

    @Test
    void nightStrengthPeaksAtMidnight() {
        assertEquals(0f, LunarCalendar.nightStrength(6000L), 1e-6f);
        assertEquals(0f, LunarCalendar.nightStrength(13000L), 1e-6f);
        assertEquals(1f, LunarCalendar.nightStrength(18000L), 1e-6f);
        assertEquals(0.5f, LunarCalendar.nightStrength(15500L), 1e-6f);
        assertEquals(0.5f, LunarCalendar.nightStrength(20500L), 1e-6f);
    }

    @Test
    void fullMoonNightNeedsBothPhaseZeroAndNight() {
        assertTrue(LunarCalendar.isFullMoonNight(18000L));
        assertFalse(LunarCalendar.isFullMoonNight(6000L));
        assertFalse(LunarCalendar.isFullMoonNight(DAY + 18000L));
        assertTrue(LunarCalendar.isFullMoonNight(8 * DAY + 14000L));
    }

    @Test
    void moonFullnessIsOneAtFullAndZeroAtNew() {
        assertEquals(1f, LunarCalendar.moonFullness(0), 1e-6f);
        assertEquals(0.75f, LunarCalendar.moonFullness(1), 1e-6f);
        assertEquals(0f, LunarCalendar.moonFullness(4), 1e-6f);
        assertEquals(0.75f, LunarCalendar.moonFullness(7), 1e-6f);
        assertEquals(1f, LunarCalendar.moonFullness(8), 1e-6f);
    }

    @Test
    void dayIndexAndTimeOfDayFloor() {
        assertEquals(3L, LunarCalendar.dayIndex(3 * DAY + 5L));
        assertEquals(5L, LunarCalendar.timeOfDay(3 * DAY + 5L));
        assertEquals(-1L, LunarCalendar.dayIndex(-1L));
        assertEquals(23999L, LunarCalendar.timeOfDay(-1L));
    }
}
```

`src/test/java/com/avatarbending/core/water/LunarEclipseScheduleTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LunarEclipseScheduleTest {
    private static final long DAY = 24000L;
    /** Full moons fall on days 0, 8, 16, ...; the 8th full moon is day 56. */
    private static final long FIRST_ECLIPSE_DAY = 56L;

    @Test
    void theEighthFullMoonIsEclipsedInsideTheWindow() {
        assertTrue(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 16000L));
        assertTrue(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 19999L));
    }

    @Test
    void theWindowIsHalfOpen() {
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 15999L));
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 20000L));
    }

    @Test
    void aNewWorldsFirstFullMoonIsNotEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(18000L));
    }

    @Test
    void otherFullMoonsAreNotEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(48L * DAY + 18000L));
        assertFalse(LunarEclipseSchedule.isEclipse(64L * DAY + 18000L));
    }

    @Test
    void theSixteenthFullMoonIsEclipsed() {
        assertTrue(LunarEclipseSchedule.isEclipse(120L * DAY + 18000L));
    }

    @Test
    void nonFullMoonNightsAreNeverEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse((FIRST_ECLIPSE_DAY + 1) * DAY + 18000L));
    }

    @Test
    void aPeriodOfOneEclipsesEveryFullMoon() {
        assertTrue(LunarEclipseSchedule.isEclipse(18000L, 1));
        assertTrue(LunarEclipseSchedule.isEclipse(8 * DAY + 18000L, 1));
    }

    @Test
    void negativeTimesAndBadPeriodsAreNeverEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(-DAY + 18000L));
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 18000L, 0));
    }

    @Test
    void nextFullMoonDayIsStrictlyAfterToday() {
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(0L));
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(18000L));
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(7 * DAY + 23999L));
        assertEquals(16L, LunarEclipseSchedule.nextFullMoonDay(8 * DAY + 18000L));
    }
}
```

`src/test/java/com/avatarbending/core/water/LunarWatchTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LunarWatchTest {
    private static final long DAY = 24000L;

    @Test
    void firstObservationFiresNothing() {
        assertEquals(List.of(), LunarWatch.between(null, LunarWatch.Phase.at(18000L, 8)));
    }

    @Test
    void enteringAFullMoonNightFiresFullMoonRiseOnce() {
        LunarWatch.Phase dusk = LunarWatch.Phase.at(12980L, 8);
        LunarWatch.Phase night = LunarWatch.Phase.at(13000L, 8);
        LunarWatch.Phase later = LunarWatch.Phase.at(13020L, 8);
        assertEquals(List.of(LunarWatch.Event.FULL_MOON_RISE), LunarWatch.between(dusk, night));
        assertEquals(List.of(), LunarWatch.between(night, later));
    }

    @Test
    void aNonFullMoonNightFiresNothing() {
        assertEquals(List.of(), LunarWatch.between(
                LunarWatch.Phase.at(DAY + 12980L, 8), LunarWatch.Phase.at(DAY + 13000L, 8)));
    }

    @Test
    void eclipseStartAndEndAreBothReported() {
        long d = 56L * DAY;
        assertEquals(List.of(LunarWatch.Event.ECLIPSE_START), LunarWatch.between(
                LunarWatch.Phase.at(d + 15980L, 8), LunarWatch.Phase.at(d + 16000L, 8)));
        assertEquals(List.of(LunarWatch.Event.ECLIPSE_END), LunarWatch.between(
                LunarWatch.Phase.at(d + 19980L, 8), LunarWatch.Phase.at(d + 20000L, 8)));
    }

    @Test
    void jumpingStraightIntoAnEclipseReportsRiseAndStart() {
        long d = 56L * DAY;
        assertEquals(List.of(LunarWatch.Event.FULL_MOON_RISE, LunarWatch.Event.ECLIPSE_START),
                LunarWatch.between(LunarWatch.Phase.at(d + 6000L, 8),
                        LunarWatch.Phase.at(d + 17000L, 8)));
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterPhaseTest*' --tests '*LunarCalendarTest*' --tests '*LunarEclipseScheduleTest*' --tests '*LunarWatchTest*' --console=plain`
Expected: FAIL — compilation errors, `cannot find symbol` for `WaterPhase`, `LunarCalendar`, `LunarEclipseSchedule`, `LunarWatch`.

- [ ] **Step 3: Implement `WaterPhase`**

`src/main/java/com/avatarbending/core/water/WaterPhase.java`:

```java
package com.avatarbending.core.water;

import java.util.Locale;

/**
 * The three states of water. Water spec section 1: "the mark of a master waterbender is the
 * ability to swiftly change from one state of water to another" — Pakku's deflect, freeze, slide.
 * Pure: no Minecraft types.
 */
public enum WaterPhase {
    LIQUID, ICE, VAPOR;

    /** LIQUID -> ICE -> VAPOR -> LIQUID (Phase Change #13 L re-phases along this cycle). */
    public WaterPhase next() {
        WaterPhase[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static WaterPhase byName(String name) {
        if (name == null) return LIQUID;
        for (WaterPhase p : values()) {
            if (p.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return p;
        }
        return LIQUID;
    }
}
```

- [ ] **Step 4: Implement `LunarCalendar`**

`src/main/java/com/avatarbending/core/water/LunarCalendar.java`:

```java
package com.avatarbending.core.water;

/**
 * Moon and night arithmetic for water spec 2.1 "Lunar attunement": "the moon was the first
 * waterbender; power is stronger at night, at its absolute zenith during a full moon". Uses
 * vanilla's own moon formula so the sky and the mod always agree. Pure: no Minecraft types.
 */
public final class LunarCalendar {
    public static final long DAY_LENGTH = 24000L;
    public static final long NIGHT_START = 13000L;
    public static final long NIGHT_END = 23000L;
    public static final long MIDNIGHT = 18000L;

    private LunarCalendar() {}

    /** 0 = full moon, 4 = new moon. Byte-for-byte vanilla DimensionType.moonPhase(long). */
    public static int moonPhase(long dayTime) {
        return (int) (dayTime / DAY_LENGTH % 8L + 8L) % 8;
    }

    public static long timeOfDay(long dayTime) {
        return Math.floorMod(dayTime, DAY_LENGTH);
    }

    public static long dayIndex(long dayTime) {
        return Math.floorDiv(dayTime, DAY_LENGTH);
    }

    public static boolean isNight(long dayTime) {
        long t = timeOfDay(dayTime);
        return t >= NIGHT_START && t < NIGHT_END;
    }

    public static boolean isFullMoonNight(long dayTime) {
        return isNight(dayTime) && moonPhase(dayTime) == 0;
    }

    /** 0 outside the night, rising linearly to 1 at midnight (18000) and back to 0 at 23000. */
    public static float nightStrength(long dayTime) {
        if (!isNight(dayTime)) return 0f;
        long t = timeOfDay(dayTime);
        float halfNight = (NIGHT_END - NIGHT_START) / 2f;
        return 1f - Math.abs(t - MIDNIGHT) / halfNight;
    }

    /** 1 at the full moon (phase 0), 0 at the new moon (phase 4); vanilla's brightness table. */
    public static float moonFullness(int phase) {
        int p = Math.floorMod(phase, 8);
        return 1f - Math.min(p, 8 - p) / 4f;
    }
}
```

- [ ] **Step 5: Implement `LunarEclipseSchedule`**

`src/main/java/com/avatarbending/core/water/LunarEclipseSchedule.java`:

```java
package com.avatarbending.core.water;

/**
 * Deviation D8 (ruling P-4). Vanilla has no eclipse, so the mod defines one: every
 * {@link #PERIOD_FULL_MOONS}th full moon (the 8th, 16th, ... counting day 0 as the first), night
 * ticks {@link #WINDOW_START}-{@link #WINDOW_END} of that night. Water spec 2.1 "Lunar eclipse": the
 * moon's absence is a complete loss of waterbending. The window is shortened per spec open item 6.
 * The period is configurable (WaterConfig lunar.eclipse_period_full_moons); callers that know the
 * config pass it to the two-argument overload. Pure: no Minecraft types.
 */
public final class LunarEclipseSchedule {
    public static final int PERIOD_FULL_MOONS = 8;
    public static final long WINDOW_START = 16000L;
    public static final long WINDOW_END = 20000L;

    private LunarEclipseSchedule() {}

    public static boolean isEclipse(long dayTime) {
        return isEclipse(dayTime, PERIOD_FULL_MOONS);
    }

    public static boolean isEclipse(long dayTime, int periodFullMoons) {
        if (dayTime < 0L || periodFullMoons < 1) return false;
        if (LunarCalendar.moonPhase(dayTime) != 0) return false;
        long t = LunarCalendar.timeOfDay(dayTime);
        if (t < WINDOW_START || t >= WINDOW_END) return false;
        long fullMoonIndex = LunarCalendar.dayIndex(dayTime) / 8L;
        return fullMoonIndex % periodFullMoons == periodFullMoons - 1;
    }

    /**
     * The day index (dayTime / 24000) of the first full moon strictly after the current day.
     * Used for "stripped until the next full moon" (water spec 6, harming the koi).
     */
    public static long nextFullMoonDay(long dayTime) {
        long day = LunarCalendar.dayIndex(dayTime);
        return (Math.floorDiv(day, 8L) + 1L) * 8L;
    }
}
```

- [ ] **Step 6: Implement `LunarWatch`**

`src/main/java/com/avatarbending/core/water/LunarWatch.java`:

```java
package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure transition detection for LunarEvents: compares the lunar state at two observations and
 * reports the full-moon rise and eclipse start/end between them. A null "before" (first
 * observation after server start) reports nothing, so a restart never replays an announcement.
 */
public final class LunarWatch {
    public enum Event { FULL_MOON_RISE, ECLIPSE_START, ECLIPSE_END }

    public record Phase(boolean fullMoonNight, boolean eclipse) {
        public static Phase at(long dayTime, int periodFullMoons) {
            return new Phase(LunarCalendar.isFullMoonNight(dayTime),
                    LunarEclipseSchedule.isEclipse(dayTime, periodFullMoons));
        }
    }

    private LunarWatch() {}

    public static List<Event> between(Phase before, Phase after) {
        List<Event> events = new ArrayList<>();
        if (before == null || after == null) return events;
        if (!before.fullMoonNight() && after.fullMoonNight()) events.add(Event.FULL_MOON_RISE);
        if (!before.eclipse() && after.eclipse()) events.add(Event.ECLIPSE_START);
        if (before.eclipse() && !after.eclipse()) events.add(Event.ECLIPSE_END);
        return events;
    }
}
```

- [ ] **Step 7: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterPhaseTest*' --tests '*LunarCalendarTest*' --tests '*LunarEclipseScheduleTest*' --tests '*LunarWatchTest*' --console=plain`
Expected: PASS, 24 tests (3 + 7 + 9 + 5), zero failures.

- [ ] **Step 8: Prove the eclipse tests can fail**

In `LunarEclipseSchedule.isEclipse(long, int)` temporarily change `== periodFullMoons - 1` to `== 0`.
Re-run the Step 7 command. Expected: RED — `theEighthFullMoonIsEclipsedInsideTheWindow` and
`aNewWorldsFirstFullMoonIsNotEclipsed` fail. Restore and re-run to green.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterPhase.java src/main/java/com/avatarbending/core/water/LunarCalendar.java src/main/java/com/avatarbending/core/water/LunarEclipseSchedule.java src/main/java/com/avatarbending/core/water/LunarWatch.java src/test/java/com/avatarbending/core/water/WaterPhaseTest.java src/test/java/com/avatarbending/core/water/LunarCalendarTest.java src/test/java/com/avatarbending/core/water/LunarEclipseScheduleTest.java src/test/java/com/avatarbending/core/water/LunarWatchTest.java
git commit -m "feat(water): add lunar calendar, D8 eclipse schedule and lunar transition watch

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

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

### Task 4: `WaterChiConditions` — water's chi, cost and construct multipliers

Water spec section 1 chi conditions table, verbatim: **stronger** — night; absolute zenith at full
moon; rain and snow; cold biomes and winter; standing in or adjacent to water. **Weaker** — hot/dry
biomes, desert, nether; no water source in range. **Negated** — lunar eclipse. Plus passives
"Lunar attunement" ("chi regen and construct size scale with moon phase and with night; at full moon,
ability cost drops sharply and construct mass roughly doubles"), "Lunar eclipse", "Rain and snow"
("chi regen bonus. Snow and cold biomes give a smaller standing bonus") and section 6's temporary
lunar blessing from the Spirit Oasis offering; spec 4's Northern Water Warrior set ("chi regen at
night"). Mirrors 1D Task 4's `FireChiConditions` shape: one `Inputs` record of booleans gathered by a
sampler, one pure `multiplier`, a clamp floor and ceiling.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterChiConditions.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterChiConditionsTest.java`

**Interfaces:**
- Consumes: `LunarCalendar.nightStrength/moonPhase/moonFullness`, `LunarEclipseSchedule.isEclipse(long, int)`, `LunarEclipseSchedule.PERIOD_FULL_MOONS`.
- Produces (pure):
  - `record WaterChiConditions.Inputs(long dayTime, boolean raining, boolean snowing, boolean coldBiome, boolean hotBiome, boolean nether, boolean inOrAdjacentWater, boolean anySourceInRange, boolean oasisBlessing, boolean northernWarriorArmorAtNight, boolean eclipseStripped)` — exactly the contract's field order.
  - `static boolean negated(Inputs)` / `negated(Inputs, int periodFullMoons)` — eclipse or stripped.
  - `static float multiplier(Inputs)` / `multiplier(Inputs, int periodFullMoons)` — 0 when negated, else clamped to `[MIN_MULTIPLIER, MAX_MULTIPLIER]`.
  - `static float costMultiplier(Inputs)` — ≈0.5 at full-moon midnight, 1.0 by day.
  - `static float constructScale(Inputs)` / `constructScale(Inputs, int periodFullMoons)` — 2.0 at full-moon midnight, 1.0 by day, 0 when negated (constructs collapse).
  - Constants below, all `public static final float`.

**Numbers, each justified against the spec wording:**

| Constant | Value | Why |
|---|---|---|
| base | 1.0 by day | water is not named weaker by day, only stronger at night |
| `NIGHT_BONUS` | +0.4 × nightStrength | "stronger at night" — even a new moon helps |
| `FULL_MOON_BONUS` | +0.6 × fullness × nightStrength | "absolute zenith at full moon" → full-moon midnight = 2.0, twice the day |
| `PRECIPITATION_BONUS` | +0.3 (rain **or** snowfall, not both) | "chi regen bonus" during precipitation |
| `COLD_BIOME_BONUS` | +0.15 | "a smaller standing bonus" — half the precipitation bonus |
| `WATER_CONTACT_BONUS` | +0.25 | "standing in or adjacent to water" |
| `OASIS_BLESSING_BONUS` | +0.25 | spec 6 "temporary lunar blessing" — a quarter of the moon's own bonus |
| `NORTHERN_WARRIOR_BONUS` | +0.2 | spec 4 "bonuses ... to chi regen at night" (input is already night-gated) |
| `HOT_BIOME_PENALTY` | −0.3 | "hot/dry biomes, desert" — mirrors fire's cold penalty |
| `NETHER_PENALTY` | −0.5 | "nether" — harsher than any overworld biome, mirrors fire's nether bonus |
| `NO_SOURCE_PENALTY` | −0.4 | "no water source in range" — canon's defining weakness |
| `MIN_MULTIPLIER` / `MAX_MULTIPLIER` | 0.1 / 3.0 | weakened never means zero (only the eclipse is total); cap matches fire |
| `FULL_MOON_COST_REDUCTION` | 0.5 × fullness × nightStrength | "ability cost drops sharply" → half cost at full-moon midnight |
| `NIGHT_CONSTRUCT_BONUS` / `FULL_MOON_CONSTRUCT_BONUS` | +0.25 × night / +0.75 × fullness × night | "construct mass roughly doubles" → 2.0 at full-moon midnight, 1.25 at new-moon midnight |

- [ ] **Step 1: Write the failing test**

`src/test/java/com/avatarbending/core/water/WaterChiConditionsTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterChiConditionsTest {
    private static final long DAY = 24000L;
    private static final long NOON = 6000L;
    private static final long FULL_MOON_MIDNIGHT = 18000L;             // day 0, phase 0
    private static final long NEW_MOON_MIDNIGHT = 4 * DAY + 18000L;    // phase 4
    private static final long HALF_MOON_MIDNIGHT = 2 * DAY + 18000L;   // phase 2
    private static final long ECLIPSE_MIDNIGHT = 56 * DAY + 18000L;    // 8th full moon

    /** A neutral bender: dry weather, temperate biome, overworld, a source nearby, nothing special. */
    private static WaterChiConditions.Inputs at(long dayTime) {
        return new WaterChiConditions.Inputs(dayTime, false, false, false, false, false,
                false, true, false, false, false);
    }

    @Test
    void dayBaselineIsOne() {
        assertEquals(1.0f, WaterChiConditions.multiplier(at(NOON)), 1e-4f);
    }

    @Test
    void fullMoonMidnightIsTheZenith() {
        assertEquals(2.0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT)), 1e-4f);
    }

    @Test
    void newMoonMidnightIsStillStrongerThanDay() {
        assertEquals(1.4f, WaterChiConditions.multiplier(at(NEW_MOON_MIDNIGHT)), 1e-4f);
    }

    @Test
    void eclipseNegatesEverything() {
        var best = new WaterChiConditions.Inputs(ECLIPSE_MIDNIGHT, true, false, true, false, false,
                true, true, true, true, false);
        assertEquals(0f, WaterChiConditions.multiplier(best), 0f);
        assertTrue(WaterChiConditions.negated(best));
    }

    @Test
    void strippedBenderIsNegatedAtAnyTime() {
        var stripped = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                false, true, false, false, true);
        assertEquals(0f, WaterChiConditions.multiplier(stripped), 0f);
        assertEquals(0f, WaterChiConditions.constructScale(stripped), 0f);
    }

    @Test
    void configuredPeriodIsHonoured() {
        // with period 1 every full moon is eclipsed, so day 0's full moon at 18000 is too
        assertEquals(0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT), 1), 0f);
        assertEquals(2.0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT), 8), 1e-4f);
    }

    @Test
    void rainAndSnowGiveOneBonusNotTwo() {
        var rain = new WaterChiConditions.Inputs(NOON, true, false, false, false, false,
                false, true, false, false, false);
        var both = new WaterChiConditions.Inputs(NOON, true, true, false, false, false,
                false, true, false, false, false);
        assertEquals(1.3f, WaterChiConditions.multiplier(rain), 1e-4f);
        assertEquals(1.3f, WaterChiConditions.multiplier(both), 1e-4f);
    }

    @Test
    void coldBiomeIsASmallerStandingBonusThanPrecipitation() {
        var cold = new WaterChiConditions.Inputs(NOON, false, false, true, false, false,
                false, true, false, false, false);
        float coldGain = WaterChiConditions.multiplier(cold) - 1f;
        assertTrue(coldGain > 0f && coldGain < WaterChiConditions.PRECIPITATION_BONUS);
    }

    @Test
    void noSourceInRangeWeakens() {
        var dry = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                false, false, false, false, false);
        assertEquals(0.6f, WaterChiConditions.multiplier(dry), 1e-4f);
    }

    @Test
    void standingInWaterStrengthens() {
        var wet = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                true, true, false, false, false);
        assertEquals(1.25f, WaterChiConditions.multiplier(wet), 1e-4f);
    }

    @Test
    void hotNetherWithoutWaterHitsTheFloor() {
        var worst = new WaterChiConditions.Inputs(NOON, false, false, false, true, true,
                false, false, false, false, false);
        assertEquals(WaterChiConditions.MIN_MULTIPLIER, WaterChiConditions.multiplier(worst), 1e-6f);
    }

    @Test
    void everythingGoodHitsTheCeiling() {
        var best = new WaterChiConditions.Inputs(FULL_MOON_MIDNIGHT, true, false, true, false, false,
                true, true, true, true, false);
        assertEquals(WaterChiConditions.MAX_MULTIPLIER, WaterChiConditions.multiplier(best), 1e-6f);
    }

    @Test
    void costHalvesAtFullMoonMidnightAndIsFullByDay() {
        assertEquals(0.5f, WaterChiConditions.costMultiplier(at(FULL_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(0.75f, WaterChiConditions.costMultiplier(at(HALF_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.0f, WaterChiConditions.costMultiplier(at(NOON)), 1e-4f);
    }

    @Test
    void constructMassRoughlyDoublesAtFullMoon() {
        assertEquals(2.0f, WaterChiConditions.constructScale(at(FULL_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.25f, WaterChiConditions.constructScale(at(NEW_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.0f, WaterChiConditions.constructScale(at(NOON)), 1e-4f);
    }

    @Test
    void constructsCollapseDuringTheEclipse() {
        assertEquals(0f, WaterChiConditions.constructScale(at(ECLIPSE_MIDNIGHT)), 0f);
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterChiConditionsTest*' --console=plain`
Expected: FAIL — `cannot find symbol: class WaterChiConditions`.

- [ ] **Step 3: Implement `WaterChiConditions`**

`src/main/java/com/avatarbending/core/water/WaterChiConditions.java`:

```java
package com.avatarbending.core.water;

/**
 * Water's chi, cost and construct multipliers — water spec section 1 chi conditions (stronger:
 * night, full-moon zenith, rain and snow, cold biomes, in or adjacent to water; weaker: hot/dry
 * biomes, nether, no source in range; negated: lunar eclipse) and passives "Lunar attunement",
 * "Lunar eclipse", "Rain and snow", "Water source proximity". Pure logic: WaterChiSampler gathers
 * the booleans from the world, exactly as FireChiSampler does for FireChiConditions.
 */
public final class WaterChiConditions {
    public static final float MIN_MULTIPLIER = 0.1f;
    public static final float MAX_MULTIPLIER = 3.0f;

    public static final float NIGHT_BONUS = 0.4f;
    public static final float FULL_MOON_BONUS = 0.6f;
    public static final float PRECIPITATION_BONUS = 0.3f;
    public static final float COLD_BIOME_BONUS = 0.15f;
    public static final float WATER_CONTACT_BONUS = 0.25f;
    public static final float OASIS_BLESSING_BONUS = 0.25f;
    public static final float NORTHERN_WARRIOR_BONUS = 0.2f;
    public static final float HOT_BIOME_PENALTY = 0.3f;
    public static final float NETHER_PENALTY = 0.5f;
    public static final float NO_SOURCE_PENALTY = 0.4f;

    public static final float FULL_MOON_COST_REDUCTION = 0.5f;
    public static final float NIGHT_CONSTRUCT_BONUS = 0.25f;
    public static final float FULL_MOON_CONSTRUCT_BONUS = 0.75f;

    private WaterChiConditions() {}

    /**
     * @param dayTime                     the level's day time (vanilla getDayTime)
     * @param northernWarriorArmorAtNight full Northern Water Warrior set worn AND it is night
     * @param eclipseStripped             the bender's own bending is stripped (koi harm, spec 6)
     */
    public record Inputs(long dayTime, boolean raining, boolean snowing, boolean coldBiome,
                         boolean hotBiome, boolean nether, boolean inOrAdjacentWater,
                         boolean anySourceInRange, boolean oasisBlessing,
                         boolean northernWarriorArmorAtNight, boolean eclipseStripped) {}

    public static boolean negated(Inputs in) {
        return negated(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    public static boolean negated(Inputs in, int periodFullMoons) {
        return in.eclipseStripped() || LunarEclipseSchedule.isEclipse(in.dayTime(), periodFullMoons);
    }

    public static float multiplier(Inputs in) {
        return multiplier(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    public static float multiplier(Inputs in, int periodFullMoons) {
        if (negated(in, periodFullMoons)) return 0f;
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));

        float m = 1f + NIGHT_BONUS * night + FULL_MOON_BONUS * fullness * night;
        if (in.raining() || in.snowing()) m += PRECIPITATION_BONUS;
        if (in.coldBiome()) m += COLD_BIOME_BONUS;
        if (in.inOrAdjacentWater()) m += WATER_CONTACT_BONUS;
        if (in.oasisBlessing()) m += OASIS_BLESSING_BONUS;
        if (in.northernWarriorArmorAtNight()) m += NORTHERN_WARRIOR_BONUS;
        if (in.hotBiome()) m -= HOT_BIOME_PENALTY;
        if (in.nether()) m -= NETHER_PENALTY;
        if (!in.anySourceInRange()) m -= NO_SOURCE_PENALTY;
        return clamp(m, MIN_MULTIPLIER, MAX_MULTIPLIER);
    }

    /** "At full moon, ability cost drops sharply": 0.5 at full-moon midnight, 1.0 by day. */
    public static float costMultiplier(Inputs in) {
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));
        return 1f - FULL_MOON_COST_REDUCTION * fullness * night;
    }

    public static float constructScale(Inputs in) {
        return constructScale(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    /** "Construct mass roughly doubles" at full moon; 0 during an eclipse — constructs collapse. */
    public static float constructScale(Inputs in, int periodFullMoons) {
        if (negated(in, periodFullMoons)) return 0f;
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));
        return 1f + NIGHT_CONSTRUCT_BONUS * night + FULL_MOON_CONSTRUCT_BONUS * fullness * night;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
```

- [ ] **Step 4: Run the test**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterChiConditionsTest*' --console=plain`
Expected: PASS, 15 tests.

- [ ] **Step 5: Prove the eclipse and full-moon tests can fail**

(a) In `multiplier(Inputs, int)` temporarily delete the line `if (negated(in, periodFullMoons)) return 0f;`.
Re-run Step 4. Expected: RED — `eclipseNegatesEverything`, `strippedBenderIsNegatedAtAnyTime`,
`configuredPeriodIsHonoured` fail. Restore.
(b) Temporarily change `FULL_MOON_BONUS` to `0.0f`. Re-run. Expected: RED —
`fullMoonMidnightIsTheZenith` fails. Restore; green.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterChiConditions.java src/test/java/com/avatarbending/core/water/WaterChiConditionsTest.java
git commit -m "feat(water): add WaterChiConditions lunar, weather and source multipliers

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

