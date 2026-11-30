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

