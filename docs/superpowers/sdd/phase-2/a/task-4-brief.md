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

