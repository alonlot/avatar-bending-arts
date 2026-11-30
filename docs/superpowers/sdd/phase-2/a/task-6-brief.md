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

