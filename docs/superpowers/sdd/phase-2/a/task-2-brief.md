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

