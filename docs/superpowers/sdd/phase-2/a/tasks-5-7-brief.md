### Task 5: `WaterPassives`, `WaterProgression` (D9) and `HeldWaterTracker`

Every row of water spec 2.1 that is pure math: Healer's touch, Push and pull, Arm dependence,
Conductivity, Emotional state (Lunar attunement / eclipse / rain / proximity live in Tasks 3-4).
D9's Adept rule. And the per-player "what am I holding" tracker that conductivity reads and Plan D's
constructs write.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterPassives.java`
- Create: `src/main/java/com/avatarbending/core/water/WaterProgression.java`
- Create: `src/main/java/com/avatarbending/core/water/HeldWaterTracker.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterPassivesTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterProgressionTest.java`
- Test: `src/test/java/com/avatarbending/core/water/HeldWaterTrackerTest.java`

**Interfaces:**
- Consumes: `WaterIds.path/inFamily`, `WaterPhase`.
- Produces (pure):
  - `WaterPassives`: `static boolean allowedWhileArmsBound(String abilityId)`; `static float conductivityMultiplier(boolean holdingLiquidConstruct)`; `static float emotionalScale(float healthFraction)`; `static float emotionalAccuracyPenalty(float healthFraction)` (extra aim spread in **degrees**); `static float healersTouchRegenPerSecond(boolean inWater, boolean inCombat)`; `static float consumeHealBonus(boolean waterBenderNearby)`; `PUSH_PULL_WINDOW_TICKS = 60`; `static float pushPullCostMultiplier(boolean windowOpen)`; `static float pushPullDamageMultiplier(boolean windowOpen)`; constants `CONDUCTIVITY_MULTIPLIER = 1.75f`, `EMOTIONAL_THRESHOLD = 0.3f`, `MAX_EMOTIONAL_SCALE = 1.5f`, `MAX_ACCURACY_PENALTY_DEGREES = 12f`, `HEALERS_TOUCH_REGEN_PER_SECOND = 0.25f`, `HEALERS_TOUCH_CONSUME_BONUS = 1.0f`, `HEALERS_TOUCH_ALLY_RADIUS = 6.0`, `PUSH_PULL_COST = 0.6f`, `PUSH_PULL_DAMAGE = 1.4f`.
  - `WaterProgression`: `NOVICE_FAMILIES = List.of("stream_the_water","water_bullet","water_whip","water_shield","ice_claws")`; `static boolean earnsAdept(Set<String> learnedIds)` (ids namespaced or bare; null → false).
  - `HeldWaterTracker`: `static void set(UUID, WaterPhase)` (null phase = clear); `static void clear(UUID)`; `static boolean holdsLiquid(UUID)`; `static WaterPhase phaseOf(UUID)` (**null** when holding nothing); `static void clearAll()` (tests and server stop).

**Numbers:**

| Constant | Value | Why |
|---|---|---|
| arm-bound allowed | `water_whip_kick`, the `ice_sled` family, the `ice_breath` family | spec "everything except #3 shift, #9 and #10" |
| `CONDUCTIVITY_MULTIPLIER` | 1.75 while holding LIQUID; 1.0 for ICE / VAPOR / nothing | "amplifies the damage. Freezing it first removes the penalty" (contract value) |
| emotional kick-in | below 30 % health | contract "kick in below 0.3" |
| `MAX_EMOTIONAL_SCALE` | 1.5 at 0 health, linear from 1.0 at 30 % | "constructs grow" — half again, not double (the full moon owns doubling) |
| `MAX_ACCURACY_PENALTY_DEGREES` | 12° at 0 health, linear from 0 | "accuracy and control degrade" — 12° misses a mob at ~10 blocks |
| healer's touch | 0.25 HP/s in water, out of combat | "slow" — below vanilla Regeneration I's 0.4 HP/s |
| consume bonus | +1 HP when a water bender is within 6 blocks | "a small bonus to potion/food effects applied to nearby allies" |
| push/pull | 60-tick window, cost ×0.6, damage ×1.4 | contract values; "costs less and hits harder" |
| D9 | all five Novice family roots learned | ruling P-5 |

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/WaterPassivesTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterPassivesTest {
    @Test
    void armBindingAllowsOnlyLowerBodyAndBreath() {
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip_kick"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled_ramp"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled_mist_step"));
        assertTrue(WaterPassives.allowedWhileArmsBound("ice_breath"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_breath_steam"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip_ice"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:bloodbending"));
        assertFalse(WaterPassives.allowedWhileArmsBound(null));
    }

    @Test
    void conductivityAmplifiesOnlyLiquid() {
        assertEquals(1.75f, WaterPassives.conductivityMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.conductivityMultiplier(false), 1e-6f);
    }

    @Test
    void emotionalStateKicksInBelowThirtyPercent() {
        assertEquals(1.0f, WaterPassives.emotionalScale(1.0f), 1e-6f);
        assertEquals(1.0f, WaterPassives.emotionalScale(0.3f), 1e-6f);
        assertEquals(1.25f, WaterPassives.emotionalScale(0.15f), 1e-5f);
        assertEquals(1.5f, WaterPassives.emotionalScale(0.0f), 1e-6f);
        assertEquals(0f, WaterPassives.emotionalAccuracyPenalty(0.5f), 1e-6f);
        assertEquals(6f, WaterPassives.emotionalAccuracyPenalty(0.15f), 1e-4f);
        assertEquals(12f, WaterPassives.emotionalAccuracyPenalty(0.0f), 1e-6f);
    }

    @Test
    void emotionalStateIgnoresGarbageHealth() {
        assertEquals(1.0f, WaterPassives.emotionalScale(Float.NaN), 1e-6f);
        assertEquals(1.5f, WaterPassives.emotionalScale(-3f), 1e-6f);
        assertEquals(0f, WaterPassives.emotionalAccuracyPenalty(Float.NaN), 1e-6f);
    }

    @Test
    void healersTouchNeedsWaterAndCalm() {
        assertEquals(0.25f, WaterPassives.healersTouchRegenPerSecond(true, false), 1e-6f);
        assertEquals(0f, WaterPassives.healersTouchRegenPerSecond(true, true), 1e-6f);
        assertEquals(0f, WaterPassives.healersTouchRegenPerSecond(false, false), 1e-6f);
    }

    @Test
    void consumeBonusNeedsANearbyWaterBender() {
        assertEquals(1.0f, WaterPassives.consumeHealBonus(true), 1e-6f);
        assertEquals(0f, WaterPassives.consumeHealBonus(false), 1e-6f);
    }

    @Test
    void pushPullWindowMakesTheCounterCheaperAndHarder() {
        assertEquals(60, WaterPassives.PUSH_PULL_WINDOW_TICKS);
        assertEquals(0.6f, WaterPassives.pushPullCostMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.pushPullCostMultiplier(false), 1e-6f);
        assertEquals(1.4f, WaterPassives.pushPullDamageMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.pushPullDamageMultiplier(false), 1e-6f);
    }
}
```

`src/test/java/com/avatarbending/core/water/WaterProgressionTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WaterProgressionTest {
    private static Set<String> namespaced(String... paths) {
        Set<String> ids = new HashSet<>();
        for (String p : paths) ids.add("avatarbending:" + p);
        return ids;
    }

    @Test
    void allFiveNovicesEarnAdept() {
        assertTrue(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws")));
    }

    @Test
    void bareIdsCountToo() {
        assertTrue(WaterProgression.earnsAdept(Set.of(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws")));
    }

    @Test
    void fourOfFiveDoNot() {
        assertFalse(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield")));
    }

    @Test
    void variantsDoNotStandInForRoots() {
        assertFalse(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws_darts")));
    }

    @Test
    void extraAbilitiesAreFine() {
        assertTrue(WaterProgression.earnsAdept(namespaced("stream_the_water", "water_bullet",
                "water_whip", "water_shield", "ice_claws", "fire_fists")));
    }

    @Test
    void nullOrEmptyEarnsNothing() {
        assertFalse(WaterProgression.earnsAdept(null));
        assertFalse(WaterProgression.earnsAdept(Set.of()));
    }
}
```

`src/test/java/com/avatarbending/core/water/HeldWaterTrackerTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class HeldWaterTrackerTest {
    private final UUID player = UUID.randomUUID();

    @AfterEach
    void reset() {
        HeldWaterTracker.clearAll();
    }

    @Test
    void nothingHeldByDefault() {
        assertNull(HeldWaterTracker.phaseOf(player));
        assertFalse(HeldWaterTracker.holdsLiquid(player));
    }

    @Test
    void liquidIsLiquidAndIceIsNot() {
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        assertTrue(HeldWaterTracker.holdsLiquid(player));
        HeldWaterTracker.set(player, WaterPhase.ICE);
        assertFalse(HeldWaterTracker.holdsLiquid(player));
        assertEquals(WaterPhase.ICE, HeldWaterTracker.phaseOf(player));
    }

    @Test
    void clearAndNullPhaseBothForget() {
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        HeldWaterTracker.clear(player);
        assertNull(HeldWaterTracker.phaseOf(player));
        HeldWaterTracker.set(player, WaterPhase.VAPOR);
        HeldWaterTracker.set(player, null);
        assertNull(HeldWaterTracker.phaseOf(player));
    }

    @Test
    void playersAreIndependentAndNullIdsAreIgnored() {
        UUID other = UUID.randomUUID();
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        assertFalse(HeldWaterTracker.holdsLiquid(other));
        assertFalse(HeldWaterTracker.holdsLiquid(null));
        assertDoesNotThrow(() -> HeldWaterTracker.set(null, WaterPhase.LIQUID));
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterPassivesTest*' --tests '*WaterProgressionTest*' --tests '*HeldWaterTrackerTest*' --console=plain`
Expected: FAIL — `cannot find symbol` for `WaterPassives`, `WaterProgression`, `HeldWaterTracker`.

- [ ] **Step 3: Implement `WaterPassives`**

`src/main/java/com/avatarbending/core/water/WaterPassives.java`:

```java
package com.avatarbending.core.water;

/**
 * Water spec 2.1 passives that are pure math. Plan A's WaterPassiveHandler applies healer's touch
 * and conductivity; Plan D's cast path applies arm dependence, emotional state and push/pull.
 * Pure: no Minecraft types.
 */
public final class WaterPassives {
    public static final float CONDUCTIVITY_MULTIPLIER = 1.75f;
    public static final float EMOTIONAL_THRESHOLD = 0.3f;
    public static final float MAX_EMOTIONAL_SCALE = 1.5f;
    public static final float MAX_ACCURACY_PENALTY_DEGREES = 12f;
    public static final float HEALERS_TOUCH_REGEN_PER_SECOND = 0.25f;
    public static final float HEALERS_TOUCH_CONSUME_BONUS = 1.0f;
    public static final double HEALERS_TOUCH_ALLY_RADIUS = 6.0;
    public static final int PUSH_PULL_WINDOW_TICKS = 60;
    public static final float PUSH_PULL_COST = 0.6f;
    public static final float PUSH_PULL_DAMAGE = 1.4f;

    private WaterPassives() {}

    /**
     * "Arm dependence": waterbending is "almost entirely dependent on the movement of the bender's
     * arms", so arm-bound, grappled or chi-blocked states disable everything except #3 shift
     * (water kick, D6), #9 Ice Sled and #10 Ice Breath.
     */
    public static boolean allowedWhileArmsBound(String abilityId) {
        if (abilityId == null) return false;
        return WaterIds.path(abilityId).equals("water_whip_kick")
                || WaterIds.inFamily(abilityId, "ice_sled")
                || WaterIds.inFamily(abilityId, "ice_breath");
    }

    /** "Conductivity": impure water conducts — how Mako beat Ming-Hua. Freezing removes it. */
    public static float conductivityMultiplier(boolean holdingLiquidConstruct) {
        return holdingLiquidConstruct ? CONDUCTIVITY_MULTIPLIER : 1.0f;
    }

    /** "Emotional state": below 30% health constructs grow, up to x1.5 at zero health. */
    public static float emotionalScale(float healthFraction) {
        return 1f + (MAX_EMOTIONAL_SCALE - 1f) * distress(healthFraction);
    }

    /** ... and accuracy degrades: extra aim spread in degrees, up to 12 at zero health. */
    public static float emotionalAccuracyPenalty(float healthFraction) {
        return MAX_ACCURACY_PENALTY_DEGREES * distress(healthFraction);
    }

    /** "Healer's touch": slow regeneration while standing in water and out of combat. */
    public static float healersTouchRegenPerSecond(boolean inWater, boolean inCombat) {
        return inWater && !inCombat ? HEALERS_TOUCH_REGEN_PER_SECOND : 0f;
    }

    /** "Healer's touch": a small bonus to food/potion effects for allies near a water bender. */
    public static float consumeHealBonus(boolean waterBenderNearby) {
        return waterBenderNearby ? HEALERS_TOUCH_CONSUME_BONUS : 0f;
    }

    /** "Push and pull": after a block or deflect with #4 or #12, the next attack costs less ... */
    public static float pushPullCostMultiplier(boolean windowOpen) {
        return windowOpen ? PUSH_PULL_COST : 1.0f;
    }

    /** ... and hits harder. */
    public static float pushPullDamageMultiplier(boolean windowOpen) {
        return windowOpen ? PUSH_PULL_DAMAGE : 1.0f;
    }

    /** 0 at or above the threshold, rising linearly to 1 at zero health. NaN counts as healthy. */
    private static float distress(float healthFraction) {
        if (Float.isNaN(healthFraction) || healthFraction >= EMOTIONAL_THRESHOLD) return 0f;
        float h = Math.max(0f, healthFraction);
        return (EMOTIONAL_THRESHOLD - h) / EMOTIONAL_THRESHOLD;
    }
}
```

- [ ] **Step 4: Implement `WaterProgression`**

`src/main/java/com/avatarbending/core/water/WaterProgression.java`:

```java
package com.avatarbending.core.water;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Deviation D9 (ruling P-5): a water bender is promoted to ADEPT on learning all five Novice
 * abilities (water spec section 2 Novice table, #1-#5). Learning teaches the family root (1D
 * ruling R-INPUT), so the check is on roots only. Pure.
 */
public final class WaterProgression {
    public static final List<String> NOVICE_FAMILIES = List.of(
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws");

    private WaterProgression() {}

    public static boolean earnsAdept(Set<String> learnedIds) {
        if (learnedIds == null || learnedIds.isEmpty()) return false;
        Set<String> paths = new HashSet<>();
        for (String id : learnedIds) paths.add(WaterIds.path(id));
        return paths.containsAll(NOVICE_FAMILIES);
    }
}
```

- [ ] **Step 5: Implement `HeldWaterTracker`**

`src/main/java/com/avatarbending/core/water/HeldWaterTracker.java`:

```java
package com.avatarbending.core.water;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which phase of water each player is currently holding as a construct. Plan D's constructs call
 * {@link #set} when they form or re-phase and {@link #clear} when they end; WaterPassiveHandler
 * reads {@link #holdsLiquid} for the Conductivity passive and clears players on logout/death.
 * Server-thread state in a static map (no Minecraft types, so it is pure and unit tested).
 */
public final class HeldWaterTracker {
    private static final Map<UUID, WaterPhase> HELD = new ConcurrentHashMap<>();

    private HeldWaterTracker() {}

    /** A null phase clears. A null player id is ignored. */
    public static void set(UUID player, WaterPhase phase) {
        if (player == null) return;
        if (phase == null) HELD.remove(player);
        else HELD.put(player, phase);
    }

    public static void clear(UUID player) {
        if (player != null) HELD.remove(player);
    }

    public static boolean holdsLiquid(UUID player) {
        return phaseOf(player) == WaterPhase.LIQUID;
    }

    /** @return the held phase, or null when the player holds no water construct. */
    public static WaterPhase phaseOf(UUID player) {
        return player == null ? null : HELD.get(player);
    }

    public static void clearAll() {
        HELD.clear();
    }
}
```

- [ ] **Step 6: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterPassivesTest*' --tests '*WaterProgressionTest*' --tests '*HeldWaterTrackerTest*' --console=plain`
Expected: PASS, 17 tests (7 + 6 + 4).

- [ ] **Step 7: Prove the arm-binding and D9 tests can fail**

(a) In `allowedWhileArmsBound` temporarily replace `WaterIds.path(abilityId).equals("water_whip_kick")`
with `WaterIds.inFamily(abilityId, "water_whip")`. Re-run Step 6. Expected: RED —
`armBindingAllowsOnlyLowerBodyAndBreath` fails on `water_whip`. Restore.
(b) In `earnsAdept` temporarily replace `paths.containsAll(NOVICE_FAMILIES)` with
`paths.stream().filter(NOVICE_FAMILIES::contains).count() >= 4`. Re-run. Expected: RED —
`fourOfFiveDoNot` fails. Restore; green.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterPassives.java src/main/java/com/avatarbending/core/water/WaterProgression.java src/main/java/com/avatarbending/core/water/HeldWaterTracker.java src/test/java/com/avatarbending/core/water/WaterPassivesTest.java src/test/java/com/avatarbending/core/water/WaterProgressionTest.java src/test/java/com/avatarbending/core/water/HeldWaterTrackerTest.java
git commit -m "feat(water): add passive math, D9 Adept rule and held-water tracker

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 6: `PhaseChangeRules` (D1), `MeltTimer` (D2) and `WaterEditRules` (master spec 5.4)

D1: "Freezing a thrown mass (R) is available from Novice tier ... the Novice freeze is small, slow
to set, and the ice is brittle and short-lived. Phase Change (#13) is what makes it instant, free-form,
mid-flight and applicable to enemy constructs." D2: "Ice constructs persist as real world blocks and
melt on a timer. Melt timers scale with biome temperature." Master spec 5.4 water row: "picks up and
places real water source blocks; freezes water to ice and ice back to water; waterlogs blocks;
extinguishes fire; hydrates farmland and turns dirt to mud; lays snow in cold biomes".

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/PhaseChangeRules.java`
- Create: `src/main/java/com/avatarbending/core/water/MeltTimer.java`
- Create: `src/main/java/com/avatarbending/core/water/WaterEditRules.java`
- Test: `src/test/java/com/avatarbending/core/water/PhaseChangeRulesTest.java`
- Test: `src/test/java/com/avatarbending/core/water/MeltTimerTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterEditRulesTest.java`

**Interfaces:**
- Consumes: `com.avatarbending.core.MasteryTier` (pure, Plan 1A).
- Produces (pure):
  - `PhaseChangeRules.Freeze(int setTicks, int lifetimeTicks, float brittleness)` — `brittleness` is the fraction of a frozen construct's durability lost per hit (1.0 = shatters on the first hit); `static Freeze freezeFor(MasteryTier tier, boolean phaseChangeLearned)` (null tier → NOVICE); `static boolean canCounterPhase(boolean phaseChangeLearned)`; constants `NOVICE_FREEZE`, `ADEPT_FREEZE`, `MASTER_FREEZE`, `PHASE_CHANGE_FREEZE`.
  - `MeltTimer`: `FROZEN_BIOME_THRESHOLD = 0.15f`, `MELT_CONSTANT = 3900.0`, `MIN_MELT_TICKS = 600`, `MAX_FINITE_MELT_TICKS = 72000`, `PACKED_FACTOR = 3`; `static int meltTicks(float biomeTemperature, boolean packed)` (`Integer.MAX_VALUE` = never).
  - `WaterEditRules.Target { FIRE, FARMLAND, DIRT, WATER_SOURCE, ICE, SNOW_LAYER_SPOT, WATERLOGGABLE, OTHER }`, `WaterEditRules.Action { EXTINGUISH, HYDRATE, MUD, FREEZE, MELT, LAY_SNOW, WATERLOG, NONE }`; `static Action onWater(Target, boolean coldBiome)`, `static Action onFreeze(Target)`, `static Action onMelt(Target)` (null target → `NONE`). `SNOW_LAYER_SPOT` = an air position above a solid top face where a snow layer could sit. Plan D maps blocks to `Target` and executes the `Action` through its world-edit routine.
- `biomeTemperature` is the vanilla biome temperature (Plan D passes `Biome.getBaseTemperature()`; `Biome.getTemperature(BlockPos)` is private in 1.20.1).

**Numbers:**

| Rule | Value | Why |
|---|---|---|
| NOVICE freeze | 20 ticks to set, 600-tick life, brittleness 1.0 | D1 "slow to set ... brittle and short-lived" — one second to set, 30 s, shatters on the first hit |
| ADEPT freeze | 10 / 1200 / 0.6 | halfway to mastery |
| MASTER (no #13) | 5 / 2400 / 0.3 | a master's freeze without the phase-change technique is fast but still not instant |
| Phase Change learned | 0 / 6000 / 0.1 | D1 "instant ... Phase Change makes it instant"; long-lived, tough |
| counter-phase | only with Phase Change learned | D1 "applicable to *enemy* constructs — the master-tier version stays master-tier" |
| melt | `round(3900 / (t − 0.15))` ticks, clamped 600..72000 | plains (0.8) = 6000 ticks (5 min); desert (2.0) ≈ 2108 ticks; taiga (0.25) = 39000 |
| frozen biomes | t ≤ 0.15 → never | contract; 0.15 is vanilla's snow line (`coldEnoughToSnow`) |
| packed ice | × 3 | packed/blue ice is denser; vanilla never melts it, the mod still does (D2) but slowly |
| edit table | see `WaterEditRulesTest` | master spec 5.4 water row, one Action per verb |

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/PhaseChangeRulesTest.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PhaseChangeRulesTest {
    @Test
    void noviceFreezeIsSlowBrittleAndShort() {
        PhaseChangeRules.Freeze f = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false);
        assertEquals(20, f.setTicks());
        assertEquals(600, f.lifetimeTicks());
        assertEquals(1.0f, f.brittleness(), 1e-6f);
    }

    @Test
    void phaseChangeMakesItInstantAtAnyTier() {
        for (MasteryTier tier : MasteryTier.values()) {
            PhaseChangeRules.Freeze f = PhaseChangeRules.freezeFor(tier, true);
            assertEquals(0, f.setTicks(), tier.name());
            assertEquals(PhaseChangeRules.PHASE_CHANGE_FREEZE, f);
        }
    }

    @Test
    void higherTiersFreezeFasterTougherAndLonger() {
        PhaseChangeRules.Freeze n = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false);
        PhaseChangeRules.Freeze a = PhaseChangeRules.freezeFor(MasteryTier.ADEPT, false);
        PhaseChangeRules.Freeze m = PhaseChangeRules.freezeFor(MasteryTier.MASTER, false);
        assertTrue(n.setTicks() > a.setTicks() && a.setTicks() > m.setTicks() && m.setTicks() > 0);
        assertTrue(n.lifetimeTicks() < a.lifetimeTicks() && a.lifetimeTicks() < m.lifetimeTicks());
        assertTrue(n.brittleness() > a.brittleness() && a.brittleness() > m.brittleness());
    }

    @Test
    void nullTierIsTreatedAsNovice() {
        assertEquals(PhaseChangeRules.NOVICE_FREEZE, PhaseChangeRules.freezeFor(null, false));
    }

    @Test
    void counterPhaseIsMasterTechniqueOnly() {
        assertTrue(PhaseChangeRules.canCounterPhase(true));
        assertFalse(PhaseChangeRules.canCounterPhase(false));
    }
}
```

`src/test/java/com/avatarbending/core/water/MeltTimerTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MeltTimerTest {
    @Test
    void frozenBiomesNeverMelt() {
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.15f, false));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.0f, false));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(-0.5f, true));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(Float.NaN, false));
    }

    @Test
    void knownBiomes() {
        assertEquals(6000, MeltTimer.meltTicks(0.8f, false));   // plains
        assertEquals(2108, MeltTimer.meltTicks(2.0f, false));   // desert
        assertEquals(39000, MeltTimer.meltTicks(0.25f, false)); // taiga
    }

    @Test
    void hotterMeltsFaster() {
        int previous = Integer.MAX_VALUE;
        for (float t = 0.2f; t <= 2.0f; t += 0.1f) {
            int ticks = MeltTimer.meltTicks(t, false);
            assertTrue(ticks <= previous, "t=" + t);
            previous = ticks;
        }
    }

    @Test
    void finiteTimesAreClamped() {
        assertEquals(MeltTimer.MAX_FINITE_MELT_TICKS, MeltTimer.meltTicks(0.16f, false));
        assertEquals(MeltTimer.MIN_MELT_TICKS, MeltTimer.meltTicks(50f, false));
    }

    @Test
    void packedIceLastsThreeTimesLonger() {
        assertEquals(18000, MeltTimer.meltTicks(0.8f, true));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.1f, true));
    }
}
```

`src/test/java/com/avatarbending/core/water/WaterEditRulesTest.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterEditRules.Action;
import com.avatarbending.core.water.WaterEditRules.Target;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterEditRulesTest {
    @Test
    void waterExtinguishesHydratesMudsAndWaterlogs() {
        assertEquals(Action.EXTINGUISH, WaterEditRules.onWater(Target.FIRE, false));
        assertEquals(Action.HYDRATE, WaterEditRules.onWater(Target.FARMLAND, false));
        assertEquals(Action.MUD, WaterEditRules.onWater(Target.DIRT, false));
        assertEquals(Action.WATERLOG, WaterEditRules.onWater(Target.WATERLOGGABLE, false));
    }

    @Test
    void waterLaysSnowOnlyInColdBiomes() {
        assertEquals(Action.LAY_SNOW, WaterEditRules.onWater(Target.SNOW_LAYER_SPOT, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.SNOW_LAYER_SPOT, false));
    }

    @Test
    void waterLeavesWaterIceAndEverythingElseAlone() {
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.WATER_SOURCE, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.ICE, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.OTHER, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(null, true));
    }

    @Test
    void freezingTurnsWaterToIceSnuffsFireAndFrostsGround() {
        assertEquals(Action.FREEZE, WaterEditRules.onFreeze(Target.WATER_SOURCE));
        assertEquals(Action.EXTINGUISH, WaterEditRules.onFreeze(Target.FIRE));
        assertEquals(Action.LAY_SNOW, WaterEditRules.onFreeze(Target.SNOW_LAYER_SPOT));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.WATERLOGGABLE));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.ICE));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.DIRT));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(null));
    }

    @Test
    void meltingOnlyTurnsIceBackToWater() {
        assertEquals(Action.MELT, WaterEditRules.onMelt(Target.ICE));
        for (Target t : Target.values()) {
            if (t != Target.ICE) assertEquals(Action.NONE, WaterEditRules.onMelt(t), t.name());
        }
        assertEquals(Action.NONE, WaterEditRules.onMelt(null));
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*PhaseChangeRulesTest*' --tests '*MeltTimerTest*' --tests '*WaterEditRulesTest*' --console=plain`
Expected: FAIL — `cannot find symbol` for `PhaseChangeRules`, `MeltTimer`, `WaterEditRules`.

- [ ] **Step 3: Implement `PhaseChangeRules`**

`src/main/java/com/avatarbending/core/water/PhaseChangeRules.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;

/**
 * Deviation D1: freezing a held or thrown mass (R, "the phase-change rule") is available from
 * Novice, scaled so the Novice freeze is small, slow to set, brittle and short-lived. Phase Change
 * (#13, "the mark of a master waterbender") makes it instant and lets the bender counter-phase an
 * enemy's construct. Pure.
 */
public final class PhaseChangeRules {
    /**
     * @param setTicks      ticks between pressing R and the mass being solid
     * @param lifetimeTicks how long a frozen construct lasts before it breaks up
     * @param brittleness   fraction of durability lost per hit (1.0 = shatters on the first hit)
     */
    public record Freeze(int setTicks, int lifetimeTicks, float brittleness) {}

    public static final Freeze NOVICE_FREEZE = new Freeze(20, 600, 1.0f);
    public static final Freeze ADEPT_FREEZE = new Freeze(10, 1200, 0.6f);
    public static final Freeze MASTER_FREEZE = new Freeze(5, 2400, 0.3f);
    public static final Freeze PHASE_CHANGE_FREEZE = new Freeze(0, 6000, 0.1f);

    private PhaseChangeRules() {}

    public static Freeze freezeFor(MasteryTier tier, boolean phaseChangeLearned) {
        if (phaseChangeLearned) return PHASE_CHANGE_FREEZE;
        if (tier == null) return NOVICE_FREEZE;
        return switch (tier) {
            case NOVICE -> NOVICE_FREEZE;
            case ADEPT -> ADEPT_FREEZE;
            case MASTER -> MASTER_FREEZE;
        };
    }

    /** Pakku's counter: seizing an enemy's water and changing its state is Phase Change only. */
    public static boolean canCounterPhase(boolean phaseChangeLearned) {
        return phaseChangeLearned;
    }
}
```

- [ ] **Step 4: Implement `MeltTimer`**

`src/main/java/com/avatarbending/core/water/MeltTimer.java`:

```java
package com.avatarbending.core.water;

/**
 * Deviation D2: bent ice persists as real blocks and melts on a timer that scales with biome
 * temperature, keeping canon's hot-biome weakness meaningful. Frozen biomes (temperature at or
 * below vanilla's 0.15 snow line) never melt it. Pure.
 */
public final class MeltTimer {
    public static final float FROZEN_BIOME_THRESHOLD = 0.15f;
    /** Chosen so plains (0.8) melts in 6000 ticks: 3900 / (0.8 - 0.15) = 6000. */
    public static final double MELT_CONSTANT = 3900.0;
    public static final int MIN_MELT_TICKS = 600;
    public static final int MAX_FINITE_MELT_TICKS = 72000;
    public static final int PACKED_FACTOR = 3;

    private MeltTimer() {}

    /** @return ticks until the ice melts, or Integer.MAX_VALUE for never. */
    public static int meltTicks(float biomeTemperature, boolean packed) {
        if (!(biomeTemperature > FROZEN_BIOME_THRESHOLD)) return Integer.MAX_VALUE; // also NaN
        double excess = (double) biomeTemperature - (double) FROZEN_BIOME_THRESHOLD;
        long ticks = Math.round(MELT_CONSTANT / excess);
        ticks = Math.max(MIN_MELT_TICKS, Math.min(MAX_FINITE_MELT_TICKS, ticks));
        if (packed) ticks *= PACKED_FACTOR;
        return (int) ticks;
    }
}
```

- [ ] **Step 5: Implement `WaterEditRules`**

`src/main/java/com/avatarbending/core/water/WaterEditRules.java`:

```java
package com.avatarbending.core.water;

/**
 * Master spec 5.4, water row: what a water, freezing or melting effect does to the block it
 * reaches. Plan D classifies the block into a {@link Target} and performs the returned
 * {@link Action} through its vetoable, capped world-edit routine (snapshot, set, post the Forge
 * event with the player as actor, restore on veto; never block entities; never drops). Pure.
 */
public final class WaterEditRules {
    public enum Target { FIRE, FARMLAND, DIRT, WATER_SOURCE, ICE, SNOW_LAYER_SPOT, WATERLOGGABLE, OTHER }

    public enum Action { EXTINGUISH, HYDRATE, MUD, FREEZE, MELT, LAY_SNOW, WATERLOG, NONE }

    private WaterEditRules() {}

    /** Liquid water arriving: "extinguishes fire; hydrates farmland and turns dirt to mud;
     *  waterlogs blocks; lays snow in cold biomes". */
    public static Action onWater(Target target, boolean coldBiome) {
        if (target == null) return Action.NONE;
        return switch (target) {
            case FIRE -> Action.EXTINGUISH;
            case FARMLAND -> Action.HYDRATE;
            case DIRT -> Action.MUD;
            case WATERLOGGABLE -> Action.WATERLOG;
            case SNOW_LAYER_SPOT -> coldBiome ? Action.LAY_SNOW : Action.NONE;
            case WATER_SOURCE, ICE, OTHER -> Action.NONE;
        };
    }

    /** A freezing effect (R, Ice Breath): "freezes water to ice"; frost snuffs fire and lays snow. */
    public static Action onFreeze(Target target) {
        if (target == null) return Action.NONE;
        return switch (target) {
            case WATER_SOURCE -> Action.FREEZE;
            case FIRE -> Action.EXTINGUISH;
            case SNOW_LAYER_SPOT -> Action.LAY_SNOW;
            case FARMLAND, DIRT, ICE, WATERLOGGABLE, OTHER -> Action.NONE;
        };
    }

    /** A melting effect (steam, phase change back): "ice back to water". */
    public static Action onMelt(Target target) {
        return target == Target.ICE ? Action.MELT : Action.NONE;
    }
}
```

- [ ] **Step 6: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*PhaseChangeRulesTest*' --tests '*MeltTimerTest*' --tests '*WaterEditRulesTest*' --console=plain`
Expected: PASS, 15 tests (5 + 5 + 5).

- [ ] **Step 7: Prove the key tests can fail**

(a) In `MeltTimer.meltTicks` temporarily change `!(biomeTemperature > FROZEN_BIOME_THRESHOLD)` to
`biomeTemperature < FROZEN_BIOME_THRESHOLD`. Re-run Step 6. Expected: RED — `frozenBiomesNeverMelt`
fails at exactly 0.15 and on NaN. Restore.
(b) In `PhaseChangeRules.freezeFor` temporarily move `if (phaseChangeLearned) return PHASE_CHANGE_FREEZE;`
below the null-tier line and change it to `if (phaseChangeLearned && tier == MasteryTier.MASTER)`.
Re-run. Expected: RED — `phaseChangeMakesItInstantAtAnyTier` fails. Restore; green.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/PhaseChangeRules.java src/main/java/com/avatarbending/core/water/MeltTimer.java src/main/java/com/avatarbending/core/water/WaterEditRules.java src/test/java/com/avatarbending/core/water/PhaseChangeRulesTest.java src/test/java/com/avatarbending/core/water/MeltTimerTest.java src/test/java/com/avatarbending/core/water/WaterEditRulesTest.java
git commit -m "feat(water): add D1 freeze rules, D2 melt timer and water world-edit table

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 7: `WaterProfile` (+ codec round-trip) and `WaterPurityTest`

Ruling P-11: water-specific player data lives in a pure `WaterProfile`, not in `BenderState`
(1A-owned, shared by six plans). Its persistence format is a plain `Map<String, Object>`, the same
pattern as `core/BenderCodec`, so the format itself is unit tested without Minecraft. This task also
adds the compiled-bytes purity guard for every pure class of this plan.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterProfile.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterProfileTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterPurityTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces (pure) — `WaterProfile`:
  - fields with getters/setters: `boolean bloodbender` (`isBloodbender`/`setBloodbender`); `long eclipseStrippedUntilDay` (−1 = none; `get…`/`set…`); `long oasisBlessingUntil` (game time, −1 none); `long pushPullWindowUntil` (game time, −1 none); `String iceDodgingMark` (`""`/`"brave"`/`"wise"`/`"trusted"`; any other value, including null, is stored as `""`); `UUID betrothedTo` (nullable); `boolean waterSkinGranted` (`isWaterSkinGranted`/`setWaterSkinGranted`).
  - `boolean isStripped(long currentDay)`, `boolean hasOasisBlessing(long gameTime)`, `boolean pushPullWindowOpen(long gameTime)` — each "until" is exclusive; −1 means never.
  - `Map<String, Object> write()` / `static WaterProfile read(Map<String, Object>)`; key constants `BLOODBENDER`, `ECLIPSE_STRIPPED_UNTIL_DAY`, `OASIS_BLESSING_UNTIL`, `PUSH_PULL_WINDOW_UNTIL`, `ICE_DODGING_MARK`, `BETROTHED_TO`, `WATER_SKIN_GRANTED`; `MARKS = Set.of("", "brave", "wise", "trusted")`. Value types: `Boolean`, `Long` (reader accepts any `Number`), `String` (UUID as its string form; key absent when null).
  - `equals` / `hashCode` / `toString` over all fields.

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/water/WaterProfileTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WaterProfileTest {
    private static WaterProfile everythingSet() {
        WaterProfile p = new WaterProfile();
        p.setBloodbender(true);
        p.setEclipseStrippedUntilDay(64L);
        p.setOasisBlessingUntil(123_456L);
        p.setPushPullWindowUntil(789L);
        p.setIceDodgingMark("wise");
        p.setBetrothedTo(UUID.fromString("12345678-1234-1234-1234-123456789abc"));
        p.setWaterSkinGranted(true);
        return p;
    }

    @Test
    void defaultsAreEmpty() {
        WaterProfile p = new WaterProfile();
        assertFalse(p.isBloodbender());
        assertEquals(-1L, p.getEclipseStrippedUntilDay());
        assertEquals(-1L, p.getOasisBlessingUntil());
        assertEquals(-1L, p.getPushPullWindowUntil());
        assertEquals("", p.getIceDodgingMark());
        assertNull(p.getBetrothedTo());
        assertFalse(p.isWaterSkinGranted());
    }

    @Test
    void roundTripPreservesEveryField() {
        WaterProfile original = everythingSet();
        WaterProfile restored = WaterProfile.read(original.write());
        assertEquals(original, restored);
        assertEquals(original.hashCode(), restored.hashCode());
    }

    @Test
    void roundTripOfDefaultsOmitsThePartner() {
        Map<String, Object> flat = new WaterProfile().write();
        assertFalse(flat.containsKey(WaterProfile.BETROTHED_TO));
        assertEquals(new WaterProfile(), WaterProfile.read(flat));
    }

    @Test
    void emptyOrNullMapReadsAsDefaults() {
        assertEquals(new WaterProfile(), WaterProfile.read(Map.of()));
        assertEquals(new WaterProfile(), WaterProfile.read(null));
    }

    @Test
    void readerAcceptsAnyNumberForLongs() {
        Map<String, Object> flat = new HashMap<>();
        flat.put(WaterProfile.ECLIPSE_STRIPPED_UNTIL_DAY, 16);
        assertEquals(16L, WaterProfile.read(flat).getEclipseStrippedUntilDay());
    }

    @Test
    void badDataFallsBackInsteadOfThrowing() {
        Map<String, Object> flat = new HashMap<>();
        flat.put(WaterProfile.ICE_DODGING_MARK, "coward");
        flat.put(WaterProfile.BETROTHED_TO, "not-a-uuid");
        flat.put(WaterProfile.BLOODBENDER, "yes");
        WaterProfile p = WaterProfile.read(flat);
        assertEquals("", p.getIceDodgingMark());
        assertNull(p.getBetrothedTo());
        assertFalse(p.isBloodbender());
    }

    @Test
    void invalidMarkIsNormalised() {
        WaterProfile p = new WaterProfile();
        p.setIceDodgingMark("brave");
        assertEquals("brave", p.getIceDodgingMark());
        p.setIceDodgingMark(null);
        assertEquals("", p.getIceDodgingMark());
        p.setIceDodgingMark("Trusted");
        assertEquals("", p.getIceDodgingMark());
    }

    @Test
    void untilFieldsAreExclusiveAndMinusOneMeansNever() {
        WaterProfile p = new WaterProfile();
        assertFalse(p.isStripped(0L));
        assertFalse(p.hasOasisBlessing(0L));
        assertFalse(p.pushPullWindowOpen(0L));
        p.setEclipseStrippedUntilDay(8L);
        p.setOasisBlessingUntil(1000L);
        p.setPushPullWindowUntil(60L);
        assertTrue(p.isStripped(7L));
        assertFalse(p.isStripped(8L));
        assertTrue(p.hasOasisBlessing(999L));
        assertFalse(p.hasOasisBlessing(1000L));
        assertTrue(p.pushPullWindowOpen(59L));
        assertFalse(p.pushPullWindowOpen(60L));
    }
}
```

`src/test/java/com/avatarbending/core/water/WaterPurityTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Plan A purity rule: the pure water classes must never reference net/minecraft or
 * net/minecraftforge, so they stay JUnit-testable. core/water also holds Minecraft-aware classes
 * (WaterProfiles, WaterSourceScanner, WaterChiSampler, LunarEvents, WaterPassiveHandler), so this
 * checks an explicit list, including nested types (Outer$Inner.class). Same byte-scan technique as
 * ClientBoundaryTest; skips when nothing is compiled yet.
 */
class WaterPurityTest {
    private static final List<String> PURE = List.of(
            "WaterPhase", "LunarCalendar", "LunarEclipseSchedule", "LunarWatch", "WaterIds",
            "WaterSourceRules", "WaterChiConditions", "WaterPassives", "WaterProgression",
            "HeldWaterTracker", "PhaseChangeRules", "MeltTimer", "WaterEditRules", "WaterProfile");

    private static final List<byte[]> FORBIDDEN = List.of(
            "net/minecraft".getBytes(StandardCharsets.UTF_8),
            "net/minecraftforge".getBytes(StandardCharsets.UTF_8));

    @Test
    void pureWaterClassesNeverReferenceMinecraftOrForge() throws IOException {
        Path dir = Paths.get("build", "classes", "java", "main", "com", "avatarbending", "core", "water");
        Assumptions.assumeTrue(Files.isDirectory(dir), "nothing compiled yet at " + dir.toAbsolutePath());

        Set<String> seen = new HashSet<>();
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                String name = file.getFileName().toString();
                String outer = name.substring(0, name.length() - ".class".length()).split("\\$")[0];
                if (!PURE.contains(outer)) continue;
                seen.add(outer);
                byte[] bytes = Files.readAllBytes(file);
                for (byte[] needle : FORBIDDEN) {
                    if (indexOf(bytes, needle) >= 0) {
                        violations.add(name + " references " + new String(needle, StandardCharsets.UTF_8));
                    }
                }
            }
        }
        List<String> missing = new ArrayList<>(PURE);
        missing.removeAll(seen);
        if (!missing.isEmpty()) fail("pure water classes not found in " + dir + ": " + missing);
        if (!violations.isEmpty()) fail("pure water classes must not touch Minecraft/Forge:\n"
                + String.join("\n", violations));
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterProfileTest*' --tests '*WaterPurityTest*' --console=plain`
Expected: FAIL — `cannot find symbol: class WaterProfile` (compilation).

- [ ] **Step 3: Implement `WaterProfile`**

`src/main/java/com/avatarbending/core/water/WaterProfile.java`:

```java
package com.avatarbending.core.water;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Water-only per-player data (ruling P-11), persisted by WaterProfiles under the player's
 * persisted Forge NBT so it survives death. The format is a plain map, the same pattern as
 * core/BenderCodec, so it is unit tested without Minecraft.
 *
 * <ul>
 *   <li>bloodbender — learned from Hama's scroll; permanent and public (water spec 2.3)</li>
 *   <li>eclipseStrippedUntilDay — harming Tui or La strips bending until the next full moon (spec 6)</li>
 *   <li>oasisBlessingUntil — the full-moon offering's temporary lunar blessing (spec 6)</li>
 *   <li>pushPullWindowUntil — "Push and pull" window after a block or deflect (spec 2.1)</li>
 *   <li>iceDodgingMark — Mark of the Brave / Wise / Trusted (spec 6)</li>
 *   <li>betrothedTo — the betrothal partner (spec 6)</li>
 *   <li>waterSkinGranted — the ice-dodging run's first water skin was given (spec 6)</li>
 * </ul>
 */
public final class WaterProfile {
    public static final String BLOODBENDER = "bloodbender";
    public static final String ECLIPSE_STRIPPED_UNTIL_DAY = "eclipseStrippedUntilDay";
    public static final String OASIS_BLESSING_UNTIL = "oasisBlessingUntil";
    public static final String PUSH_PULL_WINDOW_UNTIL = "pushPullWindowUntil";
    public static final String ICE_DODGING_MARK = "iceDodgingMark";
    public static final String BETROTHED_TO = "betrothedTo";
    public static final String WATER_SKIN_GRANTED = "waterSkinGranted";

    public static final Set<String> MARKS = Set.of("", "brave", "wise", "trusted");

    private boolean bloodbender;
    private long eclipseStrippedUntilDay = -1L;
    private long oasisBlessingUntil = -1L;
    private long pushPullWindowUntil = -1L;
    private String iceDodgingMark = "";
    private UUID betrothedTo;
    private boolean waterSkinGranted;

    public boolean isBloodbender() { return bloodbender; }
    public void setBloodbender(boolean value) { bloodbender = value; }

    public long getEclipseStrippedUntilDay() { return eclipseStrippedUntilDay; }
    public void setEclipseStrippedUntilDay(long day) { eclipseStrippedUntilDay = day; }

    public long getOasisBlessingUntil() { return oasisBlessingUntil; }
    public void setOasisBlessingUntil(long gameTime) { oasisBlessingUntil = gameTime; }

    public long getPushPullWindowUntil() { return pushPullWindowUntil; }
    public void setPushPullWindowUntil(long gameTime) { pushPullWindowUntil = gameTime; }

    public String getIceDodgingMark() { return iceDodgingMark; }
    /** Anything other than "", "brave", "wise" or "trusted" (exact, lower case) is stored as "". */
    public void setIceDodgingMark(String mark) { iceDodgingMark = MARKS.contains(mark) ? mark : ""; }

    public UUID getBetrothedTo() { return betrothedTo; }
    public void setBetrothedTo(UUID partner) { betrothedTo = partner; }

    public boolean isWaterSkinGranted() { return waterSkinGranted; }
    public void setWaterSkinGranted(boolean value) { waterSkinGranted = value; }

    public boolean isStripped(long currentDay) {
        return eclipseStrippedUntilDay >= 0L && currentDay < eclipseStrippedUntilDay;
    }

    public boolean hasOasisBlessing(long gameTime) {
        return oasisBlessingUntil >= 0L && gameTime < oasisBlessingUntil;
    }

    public boolean pushPullWindowOpen(long gameTime) {
        return pushPullWindowUntil >= 0L && gameTime < pushPullWindowUntil;
    }

    public Map<String, Object> write() {
        Map<String, Object> out = new HashMap<>();
        out.put(BLOODBENDER, bloodbender);
        out.put(ECLIPSE_STRIPPED_UNTIL_DAY, eclipseStrippedUntilDay);
        out.put(OASIS_BLESSING_UNTIL, oasisBlessingUntil);
        out.put(PUSH_PULL_WINDOW_UNTIL, pushPullWindowUntil);
        out.put(ICE_DODGING_MARK, iceDodgingMark);
        if (betrothedTo != null) out.put(BETROTHED_TO, betrothedTo.toString());
        out.put(WATER_SKIN_GRANTED, waterSkinGranted);
        return out;
    }

    public static WaterProfile read(Map<String, Object> in) {
        WaterProfile p = new WaterProfile();
        if (in == null) return p;
        p.bloodbender = in.get(BLOODBENDER) instanceof Boolean b && b;
        p.eclipseStrippedUntilDay = readLong(in, ECLIPSE_STRIPPED_UNTIL_DAY);
        p.oasisBlessingUntil = readLong(in, OASIS_BLESSING_UNTIL);
        p.pushPullWindowUntil = readLong(in, PUSH_PULL_WINDOW_UNTIL);
        p.setIceDodgingMark(in.get(ICE_DODGING_MARK) instanceof String s ? s : "");
        if (in.get(BETROTHED_TO) instanceof String s) {
            try {
                p.betrothedTo = UUID.fromString(s);
            } catch (IllegalArgumentException malformed) {
                p.betrothedTo = null;
            }
        }
        p.waterSkinGranted = in.get(WATER_SKIN_GRANTED) instanceof Boolean b && b;
        return p;
    }

    private static long readLong(Map<String, Object> in, String key) {
        return in.get(key) instanceof Number n ? n.longValue() : -1L;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WaterProfile p)) return false;
        return bloodbender == p.bloodbender
                && eclipseStrippedUntilDay == p.eclipseStrippedUntilDay
                && oasisBlessingUntil == p.oasisBlessingUntil
                && pushPullWindowUntil == p.pushPullWindowUntil
                && iceDodgingMark.equals(p.iceDodgingMark)
                && Objects.equals(betrothedTo, p.betrothedTo)
                && waterSkinGranted == p.waterSkinGranted;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bloodbender, eclipseStrippedUntilDay, oasisBlessingUntil,
                pushPullWindowUntil, iceDodgingMark, betrothedTo, waterSkinGranted);
    }

    @Override
    public String toString() {
        return "WaterProfile" + write();
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --tests '*WaterProfileTest*' --tests '*WaterPurityTest*' --console=plain`
Expected: PASS, 9 tests (8 + 1). `WaterPurityTest` must report PASSED, not SKIPPED (Gradle compiles main before test, so the directory exists).

- [ ] **Step 5: Prove both tests can fail**

(a) In `WaterProfile.write()` temporarily delete the line `out.put(WATER_SKIN_GRANTED, waterSkinGranted);`.
Re-run Step 4. Expected: RED — `roundTripPreservesEveryField`. Restore.
(b) In `MeltTimer.meltTicks` temporarily add, as the first statement,
`if (biomeTemperature == 12345f) return net.minecraft.util.Mth.floor(biomeTemperature);`. Re-run
Step 4. Expected: RED — `WaterPurityTest` reports `MeltTimer.class references net/minecraft`.
Restore; green.

- [ ] **Step 6: Run the whole unit suite**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL — the 91 baseline tests plus the 91 added in Tasks 2-7 (24 + 11 + 15 + 17 + 15 + 9), zero failures; `ClientBoundaryTest` passes.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterProfile.java src/test/java/com/avatarbending/core/water/WaterProfileTest.java src/test/java/com/avatarbending/core/water/WaterPurityTest.java
git commit -m "feat(water): add WaterProfile with map codec and the water purity guard

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

