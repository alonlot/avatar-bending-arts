# Phase 1A — Bending Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A working Forge mod where a player can become a firebender, spend chi, learn an ability from a scroll, pick it from a radial wheel, and fire it — end to end, server-authoritative.

**Architecture:** All game-logic state (chi, cooldowns, learned abilities, tier gating) lives in **plain Java classes that import nothing from Minecraft**, so they are unit-testable with JUnit without launching a game. A thin capability layer wraps that core and handles persistence and sync. Abilities are Java classes built on shared primitives; anything that travels or persists becomes a real server-side entity in a later plan.

**Tech Stack:** Minecraft 1.20.1, Forge 47.3.0, Java 17, ForgeGradle 6, JUnit 5, GeckoLib 4.8.4, playerAnimator 1.0.2-rc1+1.20.

**Spec:**
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master)
- `docs/superpowers/specs/2026-09-17-fire-nation-design.md` (Fire content)

## Global Constraints

- Minecraft **1.20.1**, Forge **47.3.0**, Java **17**. Do not upgrade.
- mod_id is exactly `avatarbending`. Base package `com.avatarbending`.
- **Server is authoritative.** No ability may apply damage, consume chi, or change the world from the client. The client sends intent; the server validates cost, cooldown, range and line of sight.
- **Classes under `core/`, `ability/` (except ability implementations) and `primitive/` that hold logic must not import `net.minecraft.*` or `net.minecraftforge.*`** unless the task explicitly says otherwise. This is what keeps them testable.
- **No invented abilities.** Every ability maps to a technique named in the Fire spec.
- Every task ends with a passing test run and a commit.

---

## File Structure

| File | Responsibility |
|---|---|
| `AvatarBending.java` | `@Mod` entry point, registry bootstrapping |
| `core/Element.java` | enum of the four elements + NONE. Pure. |
| `core/MasteryTier.java` | enum NOVICE / ADEPT / MASTER with ordering. Pure. |
| `core/ChiPool.java` | chi amount, max, regen, spend/refund. Pure. |
| `core/CooldownTracker.java` | per-ability cooldown ticks. Pure. |
| `core/BenderState.java` | element, tier, learned set, equipped ability; composes ChiPool + CooldownTracker. Pure. |
| `core/BenderData.java` | capability holder wrapping `BenderState`; NBT serialize/deserialize |
| `core/BenderCapability.java` | capability registration, attach, player-clone handling |
| `ability/Ability.java` | ability interface |
| `ability/AbilityContext.java` | what an ability receives when fired |
| `ability/AbilityRegistry.java` | id -> ability lookup, tier queries. Pure. |
| `ability/fire/FireFists.java` | first real ability |
| `primitive/Targeting.java` | raycast helpers (Minecraft-aware) |
| `network/Net.java` | channel setup |
| `network/CUseAbilityPacket.java` | client -> server "I fired ability X" |
| `network/SSyncBenderPacket.java` | server -> client full state sync |
| `item/ScrollItem.java` | teaches one ability on use |
| `registry/ModItems.java` | item DeferredRegister |
| `client/KeyBinds.java` | keybind registration |
| `client/RadialScreen.java` | ability selection wheel |

---

### Task 1: Project scaffold that builds and runs tests

**Files:**
- Create: `build.gradle`, `gradle.properties`, `settings.gradle`, `gradlew`, `gradlew.bat`, `gradle/wrapper/*`
- Create: `src/main/java/com/avatarbending/AvatarBending.java`
- Create: `src/main/resources/META-INF/mods.toml`, `src/main/resources/pack.mcmeta`
- Create: `.gitignore`
- Test: `src/test/java/com/avatarbending/ScaffoldTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `AvatarBending.MODID` (`String`, value `"avatarbending"`); a Gradle build with a working `test` task.

- [ ] **Step 1: Get the Forge 1.20.1 MDK**

Download and unpack the MDK into the project root, keeping `gradlew`, `gradlew.bat`, `gradle/wrapper/`, `build.gradle`, `gradle.properties`, `settings.gradle`. Do not keep the MDK's example mod sources.

```bash
curl -L -o /tmp/mdk.zip "https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-47.3.0/forge-1.20.1-47.3.0-mdk.zip"
cd "C:/Users/alonl/OneDrive/Desktop/avatar_mod"
unzip -o /tmp/mdk.zip -x 'src/*' 'changelog.txt' 'CREDITS.txt' 'LICENSE.txt' 'README.txt'
```

- [ ] **Step 2: Set `gradle.properties`**

Replace the mod block. Keep the Forge/ForgeGradle block from the MDK.

```properties
org.gradle.jvmargs=-Xmx3G
org.gradle.daemon=false

minecraft_version=1.20.1
minecraft_version_range=[1.20.1,1.21)
forge_version=47.3.0
forge_version_range=[47,)
loader_version_range=[47,)
mapping_channel=official
mapping_version=1.20.1

mod_id=avatarbending
mod_name=Avatar Bending Arts
mod_license=All Rights Reserved
mod_version=0.1.0
mod_group_id=com.avatarbending
mod_authors=alonl
mod_description=Bending from Avatar: The Last Airbender. Four elements, custom animations and effects.
```

- [ ] **Step 3: Add repositories, dependencies and the test task to `build.gradle`**

Add these blocks (merge into the existing `repositories`/`dependencies`, do not duplicate them):

```groovy
repositories {
    maven { name = 'GeckoLib'; url = 'https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/' }
    maven { name = 'KosmX';    url = 'https://maven.kosmx.dev/' }
}

dependencies {
    minecraft "net.minecraftforge:forge:${minecraft_version}-${forge_version}"

    implementation fg.deobf('software.bernie.geckolib:geckolib-forge-1.20.1:4.8.4')
    implementation fg.deobf('dev.kosmx.player-anim:player-animation-lib-forge:1.0.2-rc1+1.20')

    testImplementation platform('org.junit:junit-bom:5.10.2')
    testImplementation 'org.junit.jupiter:junit-jupiter'
    testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}

test {
    useJUnitPlatform()
    testLogging { events 'passed', 'skipped', 'failed' }
}
```

- [ ] **Step 4: Write the mod entry point**

Create `src/main/java/com/avatarbending/AvatarBending.java`:

```java
package com.avatarbending;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(AvatarBending.MODID)
public class AvatarBending {
    public static final String MODID = "avatarbending";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AvatarBending() {
        LOGGER.info("Avatar Bending Arts loading");
    }
}
```

- [ ] **Step 5: Write `mods.toml`**

Create `src/main/resources/META-INF/mods.toml`:

```toml
modLoader="javafml"
loaderVersion="${loader_version_range}"
license="${mod_license}"

[[mods]]
modId="${mod_id}"
version="${mod_version}"
displayName="${mod_name}"
authors="${mod_authors}"
description='''${mod_description}'''

[[dependencies.${mod_id}]]
    modId="forge"
    type="required"
    versionRange="${forge_version_range}"
    ordering="NONE"
    side="BOTH"

[[dependencies.${mod_id}]]
    modId="minecraft"
    type="required"
    versionRange="${minecraft_version_range}"
    ordering="NONE"
    side="BOTH"

[[dependencies.${mod_id}]]
    modId="geckolib"
    type="required"
    versionRange="[4.8,)"
    ordering="AFTER"
    side="BOTH"

[[dependencies.${mod_id}]]
    modId="playeranimator"
    type="required"
    versionRange="[1.0,)"
    ordering="AFTER"
    side="CLIENT"
```

- [ ] **Step 6: Write the failing scaffold test**

Create `src/test/java/com/avatarbending/ScaffoldTest.java`:

```java
package com.avatarbending;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ScaffoldTest {
    @Test
    void modIdIsStable() {
        assertEquals("avatarbending", AvatarBending.MODID);
    }
}
```

- [ ] **Step 7: Run the test**

Run: `./gradlew test --console=plain`
Expected: PASS, 1 test. If Gradle cannot resolve GeckoLib or playerAnimator, the repository URLs in Step 3 are wrong — re-check them before continuing.

- [ ] **Step 8: Write `.gitignore` and commit**

```gitignore
.gradle/
build/
run/
run-data/
.idea/
*.iml
eclipse/
logs/
```

```bash
git add -A
git commit -m "feat: scaffold Forge 1.20.1 mod with GeckoLib, playerAnimator and JUnit 5"
```

---

### Task 2: Element and MasteryTier enums

**Files:**
- Create: `src/main/java/com/avatarbending/core/Element.java`
- Create: `src/main/java/com/avatarbending/core/MasteryTier.java`
- Test: `src/test/java/com/avatarbending/core/MasteryTierTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `Element` (`NONE, FIRE, WATER, EARTH, AIR`) with `String getSerializedName()` and `static Element byName(String)`; `MasteryTier` (`NOVICE, ADEPT, MASTER`) with `boolean allows(MasteryTier required)`.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MasteryTierTest {
    @Test
    void higherTierAllowsLowerRequirements() {
        assertTrue(MasteryTier.MASTER.allows(MasteryTier.NOVICE));
        assertTrue(MasteryTier.MASTER.allows(MasteryTier.MASTER));
        assertTrue(MasteryTier.ADEPT.allows(MasteryTier.NOVICE));
    }

    @Test
    void lowerTierRejectsHigherRequirements() {
        assertFalse(MasteryTier.NOVICE.allows(MasteryTier.ADEPT));
        assertFalse(MasteryTier.ADEPT.allows(MasteryTier.MASTER));
    }

    @Test
    void elementRoundTripsByName() {
        assertEquals(Element.FIRE, Element.byName("fire"));
        assertEquals("fire", Element.FIRE.getSerializedName());
        assertEquals(Element.NONE, Element.byName("nonsense"));
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*MasteryTierTest*' --console=plain`
Expected: FAIL — cannot find symbol `Element` / `MasteryTier`.

- [ ] **Step 3: Implement `Element`**

```java
package com.avatarbending.core;

import java.util.Locale;

public enum Element {
    NONE, FIRE, WATER, EARTH, AIR;

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Element byName(String name) {
        if (name == null) return NONE;
        for (Element e : values()) {
            if (e.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return e;
        }
        return NONE;
    }

    public boolean isBender() {
        return this != NONE;
    }
}
```

- [ ] **Step 4: Implement `MasteryTier`**

```java
package com.avatarbending.core;

import java.util.Locale;

public enum MasteryTier {
    NOVICE, ADEPT, MASTER;

    /** True when a bender at this tier may use content requiring {@code required}. */
    public boolean allows(MasteryTier required) {
        return this.ordinal() >= required.ordinal();
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MasteryTier byName(String name) {
        if (name == null) return NOVICE;
        for (MasteryTier t : values()) {
            if (t.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return t;
        }
        return NOVICE;
    }
}
```

- [ ] **Step 5: Run the tests**

Run: `./gradlew test --tests '*MasteryTierTest*' --console=plain`
Expected: PASS, 3 tests.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core src/test/java/com/avatarbending/core
git commit -m "feat(core): add Element and MasteryTier enums"
```

---

### Task 3: ChiPool

Chi is the resource every ability spends. Regeneration is scaled by an externally supplied multiplier so the element-specific conditions from the spec (sun height for fire, moon phase for water) can be computed by Minecraft-aware code and handed in — keeping this class pure.

**Files:**
- Create: `src/main/java/com/avatarbending/core/ChiPool.java`
- Test: `src/test/java/com/avatarbending/core/ChiPoolTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `ChiPool(float max)`; `float get()`; `float getMax()`; `void setMax(float)`; `boolean canSpend(float)`; `boolean spend(float)`; `void refund(float)`; `void tick(float regenPerTick, float multiplier)`; `void setFraction(float)`.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChiPoolTest {
    @Test
    void startsFull() {
        ChiPool pool = new ChiPool(100f);
        assertEquals(100f, pool.get(), 0.001f);
    }

    @Test
    void spendingDeductsAndReportsSuccess() {
        ChiPool pool = new ChiPool(100f);
        assertTrue(pool.spend(30f));
        assertEquals(70f, pool.get(), 0.001f);
    }

    @Test
    void spendingMoreThanAvailableFailsAndChangesNothing() {
        ChiPool pool = new ChiPool(100f);
        pool.spend(80f);
        assertFalse(pool.spend(30f));
        assertEquals(20f, pool.get(), 0.001f);
    }

    @Test
    void regenIsScaledByMultiplierAndClampsAtMax() {
        ChiPool pool = new ChiPool(100f);
        pool.spend(50f);
        pool.tick(1f, 2f);
        assertEquals(52f, pool.get(), 0.001f);
        for (int i = 0; i < 1000; i++) pool.tick(1f, 2f);
        assertEquals(100f, pool.get(), 0.001f);
    }

    @Test
    void zeroMultiplierMeansNoRegen() {
        ChiPool pool = new ChiPool(100f);
        pool.spend(50f);
        pool.tick(1f, 0f);
        assertEquals(50f, pool.get(), 0.001f);
    }

    @Test
    void refundClampsAtMax() {
        ChiPool pool = new ChiPool(100f);
        pool.spend(10f);
        pool.refund(50f);
        assertEquals(100f, pool.get(), 0.001f);
    }

    @Test
    void raisingMaxKeepsCurrentAndLoweringClamps() {
        ChiPool pool = new ChiPool(100f);
        pool.setMax(200f);
        assertEquals(100f, pool.get(), 0.001f);
        pool.setMax(40f);
        assertEquals(40f, pool.get(), 0.001f);
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*ChiPoolTest*' --console=plain`
Expected: FAIL — cannot find symbol `ChiPool`.

- [ ] **Step 3: Implement `ChiPool`**

```java
package com.avatarbending.core;

/** The bending resource. Pure logic: no Minecraft types, so it is unit testable. */
public class ChiPool {
    private float max;
    private float current;

    public ChiPool(float max) {
        this.max = max;
        this.current = max;
    }

    public float get() { return current; }
    public float getMax() { return max; }

    public void setMax(float newMax) {
        this.max = Math.max(1f, newMax);
        if (current > this.max) current = this.max;
    }

    public boolean canSpend(float cost) { return current >= cost; }

    /** Deducts {@code cost} and returns true, or changes nothing and returns false. */
    public boolean spend(float cost) {
        if (!canSpend(cost)) return false;
        current -= cost;
        return true;
    }

    public void refund(float amount) {
        current = Math.min(max, current + Math.max(0f, amount));
    }

    /**
     * @param regenPerTick base regeneration
     * @param multiplier   element conditions, supplied by the caller
     *                     (0 during a solar eclipse for fire, 2 at full moon for water)
     */
    public void tick(float regenPerTick, float multiplier) {
        if (multiplier <= 0f) return;
        refund(regenPerTick * multiplier);
    }

    /** Used by network sync to apply an authoritative value. */
    public void setFraction(float fraction) {
        current = Math.max(0f, Math.min(max, max * fraction));
    }

    public void setAbsolute(float value) {
        current = Math.max(0f, Math.min(max, value));
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*ChiPoolTest*' --console=plain`
Expected: PASS, 7 tests.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/core/ChiPool.java src/test/java/com/avatarbending/core/ChiPoolTest.java
git commit -m "feat(core): add ChiPool with multiplier-scaled regeneration"
```

---

### Task 4: CooldownTracker

**Files:**
- Create: `src/main/java/com/avatarbending/core/CooldownTracker.java`
- Test: `src/test/java/com/avatarbending/core/CooldownTrackerTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `void set(String id, int ticks)`; `boolean isReady(String id)`; `int remaining(String id)`; `void tick()`; `Map<String,Integer> snapshot()`; `void restore(Map<String,Integer>)`.

Ability ids are passed as `String` here, not `ResourceLocation`, to keep the class free of Minecraft types.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class CooldownTrackerTest {
    @Test
    void unknownAbilityIsReady() {
        assertTrue(new CooldownTracker().isReady("avatarbending:fire_fists"));
    }

    @Test
    void settingACooldownBlocksUntilItExpires() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 3);
        assertFalse(cd.isReady("a"));
        cd.tick();
        cd.tick();
        assertFalse(cd.isReady("a"));
        cd.tick();
        assertTrue(cd.isReady("a"));
    }

    @Test
    void cooldownsAreIndependent() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 5);
        cd.set("b", 1);
        cd.tick();
        assertFalse(cd.isReady("a"));
        assertTrue(cd.isReady("b"));
    }

    @Test
    void remainingCountsDownAndFloorsAtZero() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 2);
        assertEquals(2, cd.remaining("a"));
        cd.tick();
        assertEquals(1, cd.remaining("a"));
        cd.tick();
        cd.tick();
        assertEquals(0, cd.remaining("a"));
    }

    @Test
    void expiredEntriesAreDroppedSoTheMapDoesNotGrow() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 1);
        cd.tick();
        assertTrue(cd.snapshot().isEmpty());
    }

    @Test
    void snapshotRestoreRoundTrips() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 7);
        Map<String, Integer> snap = cd.snapshot();
        CooldownTracker other = new CooldownTracker();
        other.restore(snap);
        assertEquals(7, other.remaining("a"));
    }

    @Test
    void settingZeroOrNegativeLeavesAbilityReady() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 0);
        assertTrue(cd.isReady("a"));
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*CooldownTrackerTest*' --console=plain`
Expected: FAIL — cannot find symbol `CooldownTracker`.

- [ ] **Step 3: Implement `CooldownTracker`**

```java
package com.avatarbending.core;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Per-ability cooldowns in ticks. Pure logic: no Minecraft types. */
public class CooldownTracker {
    private final Map<String, Integer> cooldowns = new HashMap<>();

    public void set(String abilityId, int ticks) {
        if (ticks <= 0) {
            cooldowns.remove(abilityId);
            return;
        }
        cooldowns.put(abilityId, ticks);
    }

    public boolean isReady(String abilityId) {
        return !cooldowns.containsKey(abilityId);
    }

    public int remaining(String abilityId) {
        return cooldowns.getOrDefault(abilityId, 0);
    }

    /** Advances every cooldown by one tick, dropping the ones that reach zero. */
    public void tick() {
        Iterator<Map.Entry<String, Integer>> it = cooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Integer> entry = it.next();
            int left = entry.getValue() - 1;
            if (left <= 0) it.remove();
            else entry.setValue(left);
        }
    }

    public Map<String, Integer> snapshot() {
        return new HashMap<>(cooldowns);
    }

    public void restore(Map<String, Integer> saved) {
        cooldowns.clear();
        saved.forEach((id, ticks) -> { if (ticks > 0) cooldowns.put(id, ticks); });
    }

    public void clear() { cooldowns.clear(); }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*CooldownTrackerTest*' --console=plain`
Expected: PASS, 7 tests.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/core/CooldownTracker.java src/test/java/com/avatarbending/core/CooldownTrackerTest.java
git commit -m "feat(core): add CooldownTracker"
```

---

### Task 5: BenderState — element, tier and learned abilities

This is the class that enforces the progression rules from the master spec: one element, permanent; scrolls check element and tier and refuse otherwise.

**Files:**
- Create: `src/main/java/com/avatarbending/core/BenderState.java`
- Test: `src/test/java/com/avatarbending/core/BenderStateTest.java`

**Interfaces:**
- Consumes: `Element`, `MasteryTier`, `ChiPool`, `CooldownTracker`
- Produces: `BenderState()`; `Element getElement()`; `boolean awaken(Element)`; `MasteryTier getTier()`; `void setTier(MasteryTier)`; `enum LearnResult { LEARNED, ALREADY_KNOWN, WRONG_ELEMENT, TIER_TOO_LOW, NOT_A_BENDER }`; `LearnResult learn(String abilityId, Element required, MasteryTier requiredTier)`; `boolean hasLearned(String)`; `Set<String> getLearned()`; `String getEquipped()`; `boolean equip(String)`; `ChiPool chi()`; `CooldownTracker cooldowns()`.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BenderStateTest {
    private static final String JAB = "avatarbending:fire_fists";
    private static final String LIGHTNING = "avatarbending:lightning";

    @Test
    void startsAsANonBender() {
        BenderState s = new BenderState();
        assertEquals(Element.NONE, s.getElement());
        assertEquals(MasteryTier.NOVICE, s.getTier());
    }

    @Test
    void awakeningSetsTheElementOnce() {
        BenderState s = new BenderState();
        assertTrue(s.awaken(Element.FIRE));
        assertEquals(Element.FIRE, s.getElement());
        assertFalse(s.awaken(Element.WATER), "element must be permanent");
        assertEquals(Element.FIRE, s.getElement());
    }

    @Test
    void awakeningToNoneIsRejected() {
        BenderState s = new BenderState();
        assertFalse(s.awaken(Element.NONE));
    }

    @Test
    void nonBenderCannotLearn() {
        BenderState s = new BenderState();
        assertEquals(BenderState.LearnResult.NOT_A_BENDER,
                s.learn(JAB, Element.FIRE, MasteryTier.NOVICE));
    }

    @Test
    void learningTheRightElementAtTheRightTierSucceeds() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        assertEquals(BenderState.LearnResult.LEARNED,
                s.learn(JAB, Element.FIRE, MasteryTier.NOVICE));
        assertTrue(s.hasLearned(JAB));
    }

    @Test
    void wrongElementScrollIsRefused() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        assertEquals(BenderState.LearnResult.WRONG_ELEMENT,
                s.learn("avatarbending:water_whip", Element.WATER, MasteryTier.NOVICE));
        assertFalse(s.hasLearned("avatarbending:water_whip"));
    }

    @Test
    void masterTierScrollIsRefusedToANovice() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        assertEquals(BenderState.LearnResult.TIER_TOO_LOW,
                s.learn(LIGHTNING, Element.FIRE, MasteryTier.MASTER));
        s.setTier(MasteryTier.MASTER);
        assertEquals(BenderState.LearnResult.LEARNED,
                s.learn(LIGHTNING, Element.FIRE, MasteryTier.MASTER));
    }

    @Test
    void learningTwiceReportsAlreadyKnown() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        assertEquals(BenderState.LearnResult.ALREADY_KNOWN,
                s.learn(JAB, Element.FIRE, MasteryTier.NOVICE));
    }

    @Test
    void onlyLearnedAbilitiesCanBeEquipped() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        assertFalse(s.equip(JAB));
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        assertTrue(s.equip(JAB));
        assertEquals(JAB, s.getEquipped());
    }

    @Test
    void learnedSetIsNotExternallyMutable() {
        BenderState s = new BenderState();
        s.awaken(Element.FIRE);
        s.learn(JAB, Element.FIRE, MasteryTier.NOVICE);
        assertThrows(UnsupportedOperationException.class,
                () -> s.getLearned().add("avatarbending:cheat"));
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*BenderStateTest*' --console=plain`
Expected: FAIL — cannot find symbol `BenderState`.

- [ ] **Step 3: Implement `BenderState`**

```java
package com.avatarbending.core;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Everything the mod knows about one player's bending, with no Minecraft types.
 * The capability layer wraps this and handles persistence and sync.
 */
public class BenderState {
    public enum LearnResult { LEARNED, ALREADY_KNOWN, WRONG_ELEMENT, TIER_TOO_LOW, NOT_A_BENDER }

    public static final float DEFAULT_MAX_CHI = 100f;

    private Element element = Element.NONE;
    private MasteryTier tier = MasteryTier.NOVICE;
    private final Set<String> learned = new LinkedHashSet<>();
    private String equipped = "";

    private final ChiPool chi = new ChiPool(DEFAULT_MAX_CHI);
    private final CooldownTracker cooldowns = new CooldownTracker();

    public Element getElement() { return element; }

    /** Awakens a non-bender. Returns false if already awakened, which makes the choice permanent. */
    public boolean awaken(Element newElement) {
        if (newElement == null || newElement == Element.NONE) return false;
        if (element != Element.NONE) return false;
        element = newElement;
        return true;
    }

    /** Only for the rare item that resets a bender; not reachable through normal play. */
    public void forceElement(Element newElement) {
        element = newElement == null ? Element.NONE : newElement;
        if (element == Element.NONE) {
            learned.clear();
            equipped = "";
            tier = MasteryTier.NOVICE;
        }
    }

    public MasteryTier getTier() { return tier; }
    public void setTier(MasteryTier newTier) { if (newTier != null) tier = newTier; }

    public LearnResult learn(String abilityId, Element required, MasteryTier requiredTier) {
        if (element == Element.NONE) return LearnResult.NOT_A_BENDER;
        if (element != required) return LearnResult.WRONG_ELEMENT;
        if (!tier.allows(requiredTier)) return LearnResult.TIER_TOO_LOW;
        if (!learned.add(abilityId)) return LearnResult.ALREADY_KNOWN;
        if (equipped.isEmpty()) equipped = abilityId;
        return LearnResult.LEARNED;
    }

    public boolean hasLearned(String abilityId) { return learned.contains(abilityId); }

    public Set<String> getLearned() { return Collections.unmodifiableSet(learned); }

    /** Used by NBT load and network sync, which bypass the learn() rules deliberately. */
    public void restoreLearned(Set<String> ids) {
        learned.clear();
        learned.addAll(ids);
    }

    public String getEquipped() { return equipped; }

    public boolean equip(String abilityId) {
        if (!learned.contains(abilityId)) return false;
        equipped = abilityId;
        return true;
    }

    public void restoreEquipped(String abilityId) {
        equipped = abilityId == null ? "" : abilityId;
    }

    public ChiPool chi() { return chi; }
    public CooldownTracker cooldowns() { return cooldowns; }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*BenderStateTest*' --console=plain`
Expected: PASS, 10 tests.

- [ ] **Step 5: Run the whole suite to check nothing regressed**

Run: `./gradlew test --console=plain`
Expected: PASS, 28 tests total (1+3+7+7+10).

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/BenderState.java src/test/java/com/avatarbending/core/BenderStateTest.java
git commit -m "feat(core): add BenderState with permanent element and tier-gated learning"
```

---

### Task 6: Ability interface, context and registry

**Files:**
- Create: `src/main/java/com/avatarbending/ability/AbilityTier.java` — re-exported alias not needed; use `MasteryTier` directly
- Create: `src/main/java/com/avatarbending/ability/Ability.java`
- Create: `src/main/java/com/avatarbending/ability/AbilityRegistry.java`
- Test: `src/test/java/com/avatarbending/ability/AbilityRegistryTest.java`

**Interfaces:**
- Consumes: `Element`, `MasteryTier`, `BenderState`
- Produces:
  - `interface Ability { String id(); Element element(); MasteryTier requiredTier(); float chiCost(); int cooldownTicks(); }`
  - `AbilityRegistry.register(Ability)`; `Optional<Ability> get(String id)`; `List<Ability> forElement(Element)`; `List<Ability> available(BenderState)`; `void clear()`.

`Ability` has no `execute` method in this task — execution needs Minecraft types and arrives in Task 8, via a separate `ServerAbility` interface so the registry stays pure.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AbilityRegistryTest {

    private record TestAbility(String id, Element element, MasteryTier requiredTier,
                               float chiCost, int cooldownTicks) implements Ability {}

    private static final Ability JAB =
            new TestAbility("avatarbending:fire_fists", Element.FIRE, MasteryTier.NOVICE, 5f, 10);
    private static final Ability LIGHTNING =
            new TestAbility("avatarbending:lightning", Element.FIRE, MasteryTier.MASTER, 40f, 200);
    private static final Ability WHIP =
            new TestAbility("avatarbending:water_whip", Element.WATER, MasteryTier.NOVICE, 6f, 12);

    private AbilityRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new AbilityRegistry();
        registry.register(JAB);
        registry.register(LIGHTNING);
        registry.register(WHIP);
    }

    @Test
    void lookupByIdReturnsTheAbility() {
        assertEquals(JAB, registry.get("avatarbending:fire_fists").orElseThrow());
    }

    @Test
    void unknownIdIsEmptyRatherThanNull() {
        assertTrue(registry.get("avatarbending:nope").isEmpty());
    }

    @Test
    void registeringADuplicateIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> registry.register(JAB));
    }

    @Test
    void forElementFiltersByElement() {
        List<Ability> fire = registry.forElement(Element.FIRE);
        assertEquals(2, fire.size());
        assertTrue(fire.contains(JAB));
        assertTrue(fire.contains(LIGHTNING));
    }

    @Test
    void availableReturnsOnlyLearnedAbilities() {
        BenderState state = new BenderState();
        state.awaken(Element.FIRE);
        state.learn(JAB.id(), Element.FIRE, MasteryTier.NOVICE);
        List<Ability> available = registry.available(state);
        assertEquals(List.of(JAB), available);
    }

    @Test
    void availableIsEmptyForANonBender() {
        assertTrue(registry.available(new BenderState()).isEmpty());
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*AbilityRegistryTest*' --console=plain`
Expected: FAIL — cannot find symbol `Ability` / `AbilityRegistry`.

- [ ] **Step 3: Implement `Ability`**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;

/**
 * The element-agnostic description of an ability. Deliberately free of Minecraft types so the
 * registry and its tests can run without a game. Execution lives in {@code ServerAbility}.
 */
public interface Ability {
    /** Namespaced id, e.g. {@code avatarbending:fire_fists}. */
    String id();

    Element element();

    MasteryTier requiredTier();

    /** Chi spent on a basic (uncharged) use. */
    float chiCost();

    int cooldownTicks();
}
```

- [ ] **Step 4: Implement `AbilityRegistry`**

```java
package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Id to ability lookup. Pure logic: no Minecraft types. */
public class AbilityRegistry {
    private final Map<String, Ability> byId = new LinkedHashMap<>();

    public void register(Ability ability) {
        if (byId.putIfAbsent(ability.id(), ability) != null) {
            throw new IllegalArgumentException("Duplicate ability id: " + ability.id());
        }
    }

    public Optional<Ability> get(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<Ability> forElement(Element element) {
        List<Ability> out = new ArrayList<>();
        for (Ability a : byId.values()) if (a.element() == element) out.add(a);
        return out;
    }

    /** Everything this bender has actually learned, in registration order. */
    public List<Ability> available(BenderState state) {
        List<Ability> out = new ArrayList<>();
        for (Ability a : byId.values()) {
            if (a.element() == state.getElement() && state.hasLearned(a.id())) out.add(a);
        }
        return out;
    }

    public List<Ability> all() { return new ArrayList<>(byId.values()); }

    public void clear() { byId.clear(); }
}
```

- [ ] **Step 5: Run the tests**

Run: `./gradlew test --tests '*AbilityRegistryTest*' --console=plain`
Expected: PASS, 6 tests.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/ability src/test/java/com/avatarbending/ability
git commit -m "feat(ability): add Ability interface and AbilityRegistry"
```

---

### Task 7: Capability, persistence and sync

This is the first Minecraft-aware task. It wraps `BenderState` so it saves to the player's NBT, survives death and dimension change, and reaches the client.

**Files:**
- Create: `src/main/java/com/avatarbending/core/BenderData.java`
- Create: `src/main/java/com/avatarbending/core/BenderCapability.java`
- Create: `src/main/java/com/avatarbending/network/Net.java`
- Create: `src/main/java/com/avatarbending/network/SSyncBenderPacket.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java`
- Test: `src/test/java/com/avatarbending/core/BenderNbtRoundTripTest.java`

**Interfaces:**
- Consumes: `BenderState`, `Element`, `MasteryTier`
- Produces:
  - `BenderData implements INBTSerializable<CompoundTag>`; `BenderState state()`; `static LazyOptional<BenderData> of(Player)`; `CompoundTag serializeNBT()`; `void deserializeNBT(CompoundTag)`
  - `BenderCapability.BENDER` (`Capability<BenderData>`)
  - `Net.CHANNEL`; `Net.register()`; `Net.sendToClient(ServerPlayer, Object)`; `Net.sendToServer(Object)`
  - `SSyncBenderPacket(CompoundTag)`; `static void encode(SSyncBenderPacket, FriendlyByteBuf)`; `static SSyncBenderPacket decode(FriendlyByteBuf)`; `static void handle(SSyncBenderPacket, Supplier<NetworkEvent.Context>)`

- [ ] **Step 1: Write the failing NBT round-trip test**

The serialization format is defined by a pair of static helpers so it can be tested without Minecraft's `CompoundTag`. Create `src/main/java/com/avatarbending/core/BenderCodec.java` in Step 3; the test drives its shape.

```java
package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class BenderNbtRoundTripTest {
    @Test
    void stateSurvivesAWriteReadCycle() {
        BenderState original = new BenderState();
        original.awaken(Element.FIRE);
        original.setTier(MasteryTier.ADEPT);
        original.learn("avatarbending:fire_fists", Element.FIRE, MasteryTier.NOVICE);
        original.learn("avatarbending:fire_whip", Element.FIRE, MasteryTier.ADEPT);
        original.equip("avatarbending:fire_whip");
        original.chi().spend(35f);
        original.cooldowns().set("avatarbending:fire_whip", 42);

        Map<String, Object> flat = BenderCodec.write(original);
        BenderState restored = BenderCodec.read(flat);

        assertEquals(Element.FIRE, restored.getElement());
        assertEquals(MasteryTier.ADEPT, restored.getTier());
        assertEquals(original.getLearned(), restored.getLearned());
        assertEquals("avatarbending:fire_whip", restored.getEquipped());
        assertEquals(65f, restored.chi().get(), 0.001f);
        assertEquals(42, restored.cooldowns().remaining("avatarbending:fire_whip"));
    }

    @Test
    void readingAnEmptyMapYieldsAFreshNonBender() {
        BenderState restored = BenderCodec.read(Map.of());
        assertEquals(Element.NONE, restored.getElement());
        assertEquals(MasteryTier.NOVICE, restored.getTier());
        assertTrue(restored.getLearned().isEmpty());
        assertEquals(BenderState.DEFAULT_MAX_CHI, restored.chi().get(), 0.001f);
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*BenderNbtRoundTripTest*' --console=plain`
Expected: FAIL — cannot find symbol `BenderCodec`.

- [ ] **Step 3: Implement `BenderCodec`**

```java
package com.avatarbending.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The persistence format for {@link BenderState}, expressed over plain maps so it is testable
 * without Minecraft. {@code BenderData} translates between this and {@code CompoundTag}.
 */
public final class BenderCodec {
    public static final String ELEMENT   = "element";
    public static final String TIER      = "tier";
    public static final String LEARNED   = "learned";
    public static final String EQUIPPED  = "equipped";
    public static final String CHI       = "chi";
    public static final String CHI_MAX   = "chiMax";
    public static final String COOLDOWNS = "cooldowns";

    private BenderCodec() {}

    public static Map<String, Object> write(BenderState state) {
        Map<String, Object> out = new HashMap<>();
        out.put(ELEMENT, state.getElement().getSerializedName());
        out.put(TIER, state.getTier().getSerializedName());
        out.put(LEARNED, new ArrayList<>(state.getLearned()));
        out.put(EQUIPPED, state.getEquipped());
        out.put(CHI, state.chi().get());
        out.put(CHI_MAX, state.chi().getMax());
        out.put(COOLDOWNS, state.cooldowns().snapshot());
        return out;
    }

    @SuppressWarnings("unchecked")
    public static BenderState read(Map<String, Object> in) {
        BenderState state = new BenderState();
        state.forceElement(Element.byName((String) in.get(ELEMENT)));
        state.setTier(MasteryTier.byName((String) in.get(TIER)));

        Object learned = in.get(LEARNED);
        if (learned instanceof List<?> list) {
            Set<String> ids = new LinkedHashSet<>();
            for (Object o : list) ids.add(String.valueOf(o));
            state.restoreLearned(ids);
        }

        state.restoreEquipped((String) in.getOrDefault(EQUIPPED, ""));

        Object chiMax = in.get(CHI_MAX);
        if (chiMax instanceof Number n) state.chi().setMax(n.floatValue());
        Object chi = in.get(CHI);
        state.chi().setAbsolute(chi instanceof Number n ? n.floatValue() : state.chi().getMax());

        Object cd = in.get(COOLDOWNS);
        if (cd instanceof Map<?, ?> map) {
            Map<String, Integer> restored = new HashMap<>();
            map.forEach((k, v) -> {
                if (v instanceof Number n) restored.put(String.valueOf(k), n.intValue());
            });
            state.cooldowns().restore(restored);
        }
        return state;
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*BenderNbtRoundTripTest*' --console=plain`
Expected: PASS, 2 tests.

- [ ] **Step 5: Implement `BenderData` (Minecraft-aware wrapper)**

```java
package com.avatarbending.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class BenderData implements INBTSerializable<CompoundTag> {
    private final BenderState state = new BenderState();

    public BenderState state() { return state; }

    public static LazyOptional<BenderData> of(Player player) {
        return player.getCapability(BenderCapability.BENDER);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString(BenderCodec.ELEMENT, state.getElement().getSerializedName());
        tag.putString(BenderCodec.TIER, state.getTier().getSerializedName());
        tag.putString(BenderCodec.EQUIPPED, state.getEquipped());
        tag.putFloat(BenderCodec.CHI, state.chi().get());
        tag.putFloat(BenderCodec.CHI_MAX, state.chi().getMax());

        ListTag learned = new ListTag();
        state.getLearned().forEach(id -> learned.add(StringTag.valueOf(id)));
        tag.put(BenderCodec.LEARNED, learned);

        CompoundTag cooldowns = new CompoundTag();
        state.cooldowns().snapshot().forEach(cooldowns::putInt);
        tag.put(BenderCodec.COOLDOWNS, cooldowns);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        state.forceElement(Element.byName(tag.getString(BenderCodec.ELEMENT)));
        state.setTier(MasteryTier.byName(tag.getString(BenderCodec.TIER)));

        Set<String> learned = new LinkedHashSet<>();
        ListTag list = tag.getList(BenderCodec.LEARNED, 8); // 8 = string tag
        for (int i = 0; i < list.size(); i++) learned.add(list.getString(i));
        state.restoreLearned(learned);

        state.restoreEquipped(tag.getString(BenderCodec.EQUIPPED));

        if (tag.contains(BenderCodec.CHI_MAX)) state.chi().setMax(tag.getFloat(BenderCodec.CHI_MAX));
        state.chi().setAbsolute(tag.contains(BenderCodec.CHI)
                ? tag.getFloat(BenderCodec.CHI) : state.chi().getMax());

        CompoundTag cooldowns = tag.getCompound(BenderCodec.COOLDOWNS);
        Map<String, Integer> restored = new HashMap<>();
        for (String key : cooldowns.getAllKeys()) restored.put(key, cooldowns.getInt(key));
        state.cooldowns().restore(restored);
    }
}
```

- [ ] **Step 6: Implement `BenderCapability`**

```java
package com.avatarbending.core;

import com.avatarbending.AvatarBending;
import com.avatarbending.network.Net;
import com.avatarbending.network.SSyncBenderPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public class BenderCapability {

    public static final Capability<BenderData> BENDER =
            CapabilityManager.get(new CapabilityToken<>() {});

    public static final ResourceLocation ID =
            new ResourceLocation(AvatarBending.MODID, "bender");

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(BenderData.class);
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) return;
        if (event.getCapabilities().containsKey(ID)) return;
        event.addCapability(ID, new Provider());
    }

    /** Bending survives death and dimension change. */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        BenderData.of(event.getOriginal()).ifPresent(old ->
                BenderData.of(event.getEntity()).ifPresent(fresh ->
                        fresh.deserializeNBT(old.serializeNBT())));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void syncOnJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void syncOnRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void syncOnDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    /** Server-side tick: cooldowns count down and chi regenerates. */
    @SubscribeEvent
    public static void tickPlayer(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        BenderData.of(player).ifPresent(data -> {
            BenderState state = data.state();
            if (!state.getElement().isBender()) return;
            state.cooldowns().tick();
            state.chi().tick(0.25f, 1.0f); // element multipliers arrive with Task 8's conditions
            if (player.tickCount % 20 == 0) sync(player);
        });
    }

    public static void sync(ServerPlayer player) {
        BenderData.of(player).ifPresent(data ->
                Net.sendToClient(player, new SSyncBenderPacket(data.serializeNBT())));
    }

    private static class Provider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
        private final BenderData data = new BenderData();
        private final LazyOptional<BenderData> optional = LazyOptional.of(() -> data);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                          @Nullable Direction side) {
            return cap == BENDER ? optional.cast() : LazyOptional.empty();
        }

        @Override public CompoundTag serializeNBT() { return data.serializeNBT(); }
        @Override public void deserializeNBT(CompoundTag tag) { data.deserializeNBT(tag); }
    }
}
```

- [ ] **Step 7: Implement `Net` and `SSyncBenderPacket`**

`src/main/java/com/avatarbending/network/Net.java`:

```java
package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    private static final String PROTOCOL = "1";
    private static int id = 0;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AvatarBending.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private Net() {}

    public static void register() {
        CHANNEL.registerMessage(id++, SSyncBenderPacket.class,
                SSyncBenderPacket::encode, SSyncBenderPacket::decode, SSyncBenderPacket::handle);
    }

    public static void sendToClient(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }
}
```

`src/main/java/com/avatarbending/network/SSyncBenderPacket.java`:

```java
package com.avatarbending.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: the authoritative bender state. */
public record SSyncBenderPacket(CompoundTag data) {

    public static void encode(SSyncBenderPacket msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.data());
    }

    public static SSyncBenderPacket decode(FriendlyByteBuf buf) {
        return new SSyncBenderPacket(buf.readNbt());
    }

    public static void handle(SSyncBenderPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientSyncHandler.apply(msg.data()));
        ctx.get().setPacketHandled(true);
    }
}
```

`src/main/java/com/avatarbending/network/ClientSyncHandler.java`:

```java
package com.avatarbending.network;

import com.avatarbending.core.BenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** Isolated so the packet class never touches client-only types on a dedicated server. */
public final class ClientSyncHandler {
    private ClientSyncHandler() {}

    public static void apply(CompoundTag tag) {
        if (tag == null) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        BenderData.of(player).ifPresent(data -> data.deserializeNBT(tag));
    }
}
```

- [ ] **Step 8: Wire it up in `AvatarBending`**

Replace the constructor body:

```java
package com.avatarbending;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.network.Net;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AvatarBending.MODID)
public class AvatarBending {
    public static final String MODID = "avatarbending";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AvatarBending() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(BenderCapability::registerCapabilities);
        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(Net::register);
        LOGGER.info("Avatar Bending Arts ready");
    }
}
```

- [ ] **Step 9: Verify it compiles and the suite still passes**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL, 36 tests passing (28 + 6 registry + 2 round-trip).

- [ ] **Step 10: Verify in game**

Run: `./gradlew runClient`
Create a world. The game must reach the main menu and load a world with no crash and no errors from `avatarbending` in the log. Quit.

- [ ] **Step 11: Commit**

```bash
git add src/main/java/com/avatarbending src/test/java/com/avatarbending
git commit -m "feat(core): add bender capability with NBT persistence and client sync"
```

---

### Task 8: Fire Fists — one ability, end to end

The first real ability, using **only vanilla particles**. The custom VFX engine is Plan 1B; this task proves the mechanical path (keybind, packet, server validation, chi, cooldown, damage) works before visuals land on top of it.

Canon reference (Fire spec, ability 1): *fire fists / fire jabs* — "jabs and punches produce miniature fireballs and missiles of flame."

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/Targeting.java`
- Create: `src/main/java/com/avatarbending/ability/ServerAbility.java`
- Create: `src/main/java/com/avatarbending/ability/AbilityContext.java`
- Create: `src/main/java/com/avatarbending/ability/Abilities.java`
- Create: `src/main/java/com/avatarbending/ability/fire/FireFists.java`
- Create: `src/main/java/com/avatarbending/network/CUseAbilityPacket.java`
- Create: `src/main/java/com/avatarbending/client/KeyBinds.java`
- Modify: `src/main/java/com/avatarbending/network/Net.java` (register the new packet)
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (register abilities)
- Test: `src/test/java/com/avatarbending/ability/FireFistsDefinitionTest.java`

**Interfaces:**
- Consumes: `Ability`, `AbilityRegistry`, `BenderState`, `BenderData`, `Net`
- Produces:
  - `Abilities.REGISTRY` (`AbilityRegistry`); `Abilities.FIRE_FISTS` (`FireFists`); `Abilities.bootstrap()`
  - `interface ServerAbility extends Ability { void execute(AbilityContext ctx); }`
  - `record AbilityContext(ServerPlayer player, BenderState state, float charge)`
  - `Targeting.raycastEntity(Player, double range)` returns `@Nullable LivingEntity`
  - `CUseAbilityPacket(String abilityId, float charge)`

- [ ] **Step 1: Write the failing definition test**

```java
package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireFistsDefinitionTest {
    @Test
    void fireFistsIsANoviceFireAbility() {
        Abilities.bootstrap();
        Ability a = Abilities.REGISTRY.get("avatarbending:fire_fists").orElseThrow();
        assertEquals(Element.FIRE, a.element());
        assertEquals(MasteryTier.NOVICE, a.requiredTier());
        assertTrue(a.chiCost() > 0f, "an ability must cost chi");
        assertTrue(a.cooldownTicks() >= 0);
    }

    @Test
    void bootstrapIsIdempotent() {
        Abilities.bootstrap();
        int first = Abilities.REGISTRY.all().size();
        Abilities.bootstrap();
        assertEquals(first, Abilities.REGISTRY.all().size(),
                "calling bootstrap twice must not double-register");
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FireFistsDefinitionTest*' --console=plain`
Expected: FAIL — cannot find symbol `Abilities`.

- [ ] **Step 3: Implement `ServerAbility`, `AbilityContext` and `Targeting`**

`ability/ServerAbility.java`:

```java
package com.avatarbending.ability;

/** An ability that can actually run on the server. Minecraft-aware. */
public interface ServerAbility extends Ability {
    void execute(AbilityContext ctx);
}
```

`ability/AbilityContext.java`:

```java
package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import net.minecraft.server.level.ServerPlayer;

/**
 * @param charge 0.0 for a tap, up to 1.0 for a fully held charge.
 */
public record AbilityContext(ServerPlayer player, BenderState state, float charge) {}
```

`primitive/Targeting.java`:

```java
package com.avatarbending.primitive;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Shared aiming helpers. Every ability targets through this, so aiming behaves consistently. */
public final class Targeting {
    private Targeting() {}

    /** The first living entity on the player's look vector within {@code range}, or null. */
    @Nullable
    public static LivingEntity raycastEntity(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);

        LivingEntity best = null;
        double bestDist = range * range;
        List<Entity> candidates = player.level().getEntities(player, box,
                e -> e instanceof LivingEntity && e.isAlive() && e.isPickable());

        for (Entity e : candidates) {
            AABB hit = e.getBoundingBox().inflate(0.3);
            var clip = hit.clip(eye, end);
            if (clip.isEmpty()) continue;
            double d = eye.distanceToSqr(clip.get());
            if (d < bestDist) {
                bestDist = d;
                best = (LivingEntity) e;
            }
        }
        return best;
    }

    /** The point the player is looking at, stopping at blocks, at most {@code range} away. */
    public static Vec3 lookPoint(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        var hit = player.level().clip(new net.minecraft.world.level.ClipContext(
                eye, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                player));
        return hit.getLocation();
    }
}
```

- [ ] **Step 4: Implement `FireFists`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "fire fists / fire jabs" — jabs and punches produce miniature fireballs and missiles
 * of flame, and can be charged for a larger, slower burst.
 * Spec: docs/superpowers/specs/2026-09-17-fire-nation-design.md, ability 1.
 *
 * Visuals here are vanilla placeholders. The custom particle engine replaces them in Plan 1B.
 */
public class FireFists implements ServerAbility {
    private static final double RANGE = 18.0;
    private static final float BASE_DAMAGE = 3.0f;
    private static final float CHARGED_DAMAGE = 9.0f;
    private static final int BASE_IGNITE_SECONDS = 3;

    @Override public String id() { return "avatarbending:fire_fists"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 6f; }
    @Override public int cooldownTicks() { return 8; }

    @Override
    public void execute(AbilityContext ctx) {
        var player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = Targeting.lookPoint(player, RANGE);

        // Placeholder trail: vanilla flame along the look vector.
        int steps = (int) (eye.distanceTo(end) * 2);
        for (int i = 0; i < steps; i++) {
            Vec3 p = eye.add(look.scale(i * 0.5));
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z,
                    1 + (int) (charge * 3), 0.05, 0.05, 0.05, 0.01);
        }

        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.8f, 1.2f - charge * 0.4f);

        // Fire affects the world: the impact point ignites, per master spec 5.4.
        igniteAt(level, player, end, charge);

        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        if (target != null) {
            float damage = BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * charge;
            target.hurt(level.damageSources().playerAttack(player), damage);
            target.setSecondsOnFire(BASE_IGNITE_SECONDS + (int) (charge * 4));
            level.sendParticles(ParticleTypes.LAVA,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    6 + (int) (charge * 10), 0.2, 0.2, 0.2, 0.02);
        }
    }

    /**
     * Sets the impact point alight. Goes through Forge's place event with the bending player
     * as actor, so claim mods and spawn protection veto it exactly as they veto flint and
     * steel (master spec 5.4).
     */
    private static void igniteAt(ServerLevel level, ServerPlayer player, Vec3 point, float charge) {
        BlockPos hit = BlockPos.containing(point);
        int radius = charge > 0.5f ? 1 : 0;

        for (BlockPos pos : BlockPos.betweenClosed(hit.offset(-radius, -radius, -radius),
                                                   hit.offset(radius, radius, radius))) {
            BlockPos target = pos.immutable();
            if (!level.getBlockState(target).isAir()) continue;
            if (!BaseFireBlock.canBePlacedAt(level, target, player.getDirection())) continue;
            BlockState fire = BaseFireBlock.getState(level, target);
            if (net.minecraftforge.event.ForgeEventFactory
                    .onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, target),
                                  net.minecraft.core.Direction.UP)) {
                continue; // a protection mod vetoed it
            }
            level.setBlockAndUpdate(target, fire);
        }
    }
}
```

Add these imports to `FireFists`:

```java
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.BlockSnapshot;
```

- [ ] **Step 5: Implement `Abilities`**

```java
package com.avatarbending.ability;

import com.avatarbending.ability.fire.FireFists;

public final class Abilities {
    public static final AbilityRegistry REGISTRY = new AbilityRegistry();
    public static final FireFists FIRE_FISTS = new FireFists();

    private static boolean bootstrapped = false;

    private Abilities() {}

    public static synchronized void bootstrap() {
        if (bootstrapped) return;
        REGISTRY.register(FIRE_FISTS);
        bootstrapped = true;
    }
}
```

- [ ] **Step 6: Run the definition tests**

Run: `./gradlew test --tests '*FireFistsDefinitionTest*' --console=plain`
Expected: PASS, 2 tests.

- [ ] **Step 7: Implement `CUseAbilityPacket` with server-side validation**

This is where server authority is enforced. Read it carefully: the client is never trusted for cost, cooldown or knowledge.

```java
package com.avatarbending.network;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: "I want to fire this ability." Everything is re-checked server side. */
public record CUseAbilityPacket(String abilityId, float charge) {

    public static void encode(CUseAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), 128);
        buf.writeFloat(msg.charge());
    }

    public static CUseAbilityPacket decode(FriendlyByteBuf buf) {
        return new CUseAbilityPacket(buf.readUtf(128), buf.readFloat());
    }

    public static void handle(CUseAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            BenderData.of(player).ifPresent(data -> {
                BenderState state = data.state();

                if (!state.getElement().isBender()) return;
                if (!state.hasLearned(msg.abilityId())) return;
                if (!state.cooldowns().isReady(msg.abilityId())) return;

                var maybe = Abilities.REGISTRY.get(msg.abilityId());
                if (maybe.isEmpty()) return;
                if (!(maybe.get() instanceof ServerAbility ability)) return;
                if (ability.element() != state.getElement()) return;
                if (!state.getTier().allows(ability.requiredTier())) return;

                float charge = Math.max(0f, Math.min(1f, msg.charge()));
                float cost = ability.chiCost() * (1f + charge);
                if (!state.chi().spend(cost)) return;

                state.cooldowns().set(ability.id(), ability.cooldownTicks());
                ability.execute(new AbilityContext(player, state, charge));
                BenderCapability.sync(player);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
```

Register it in `Net.register()`, after the existing line:

```java
CHANNEL.registerMessage(id++, CUseAbilityPacket.class,
        CUseAbilityPacket::encode, CUseAbilityPacket::decode, CUseAbilityPacket::handle);
```

- [ ] **Step 8: Implement the keybind and charge tracking**

`client/KeyBinds.java`:

```java
package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.network.CUseAbilityPacket;
import com.avatarbending.network.Net;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public class KeyBinds {

    public static final int MAX_CHARGE_TICKS = 30;

    public static final KeyMapping BEND = new KeyMapping(
            "key.avatarbending.bend", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.avatarbending");

    private static int heldTicks = 0;

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
            value = Dist.CLIENT)
    public static class Registration {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(BEND);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) { heldTicks = 0; return; }

        if (BEND.isDown()) {
            if (heldTicks < MAX_CHARGE_TICKS) heldTicks++;
            return;
        }

        if (heldTicks > 0) {
            float charge = Math.min(1f, heldTicks / (float) MAX_CHARGE_TICKS);
            heldTicks = 0;
            BenderData.of(mc.player).ifPresent(data -> {
                String equipped = data.state().getEquipped();
                if (!equipped.isEmpty()) {
                    Net.sendToServer(new CUseAbilityPacket(equipped, charge));
                }
            });
        }
    }
}
```

Add to `src/main/resources/assets/avatarbending/lang/en_us.json`:

```json
{
  "key.categories.avatarbending": "Avatar Bending",
  "key.avatarbending.bend": "Bend"
}
```

- [ ] **Step 9: Bootstrap abilities at mod load**

In `AvatarBending.commonSetup`, **replace** the existing `event.enqueueWork(Net::register);`
line from Task 7 — do not add this alongside it, or `Net.register()` runs twice and Forge
throws on the duplicate packet ids:

```java
private void commonSetup(final FMLCommonSetupEvent event) {
    event.enqueueWork(() -> {
        Net.register();
        com.avatarbending.ability.Abilities.bootstrap();
    });
    LOGGER.info("Avatar Bending Arts ready");
}
```

- [ ] **Step 10: Add a debug command so the ability can be reached before scrolls exist**

`src/main/java/com/avatarbending/command/BendCommand.java`:

```java
package com.avatarbending.command;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public class BendCommand {

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bending")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("awaken")
                .then(Commands.argument("element", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        Element e = Element.byName(StringArgumentType.getString(ctx, "element"));
                        BenderData.of(player).ifPresent(d -> {
                            d.state().forceElement(e);
                            d.state().setTier(MasteryTier.MASTER);
                        });
                        BenderCapability.sync(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("Awakened as " + e.getSerializedName()), false);
                        return 1;
                    })))
            .then(Commands.literal("learn")
                .then(Commands.argument("ability", StringArgumentType.string())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String abilityId = StringArgumentType.getString(ctx, "ability");
                        BenderData.of(player).ifPresent(d -> {
                            var state = d.state();
                            com.avatarbending.ability.Abilities.REGISTRY.get(abilityId)
                                .ifPresent(a -> {
                                    state.learn(a.id(), a.element(), a.requiredTier());
                                    state.equip(a.id());
                                });
                        });
                        BenderCapability.sync(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("Learned " + abilityId), false);
                        return 1;
                    }))));
    }
}
```

- [ ] **Step 11: Verify in game — this is the task's real acceptance test**

Run: `./gradlew runClient`

In a creative world:

```
/bending awaken fire
/bending learn "avatarbending:fire_fists"
```

Then, with a mob in front of you:
1. Tap **V** — a short flame trail fires along your look vector, the mob takes damage and catches fire.
2. Hold **V** for a second, then release — a visibly denser trail, more damage, longer burn.
3. Tap **V** repeatedly — after the first shot it should briefly refuse to fire (the 8-tick cooldown).
4. Keep firing until chi runs out — it must stop firing, then resume after a few seconds of regeneration.
5. Die and respawn — `/bending learn` should not be needed again; the element and learned ability survive.
6. **Fire the ability at a patch of grass or a wooden wall — it must catch fire and burn.** Charged shots ignite a 3x3. This is the master spec's 5.4 requirement that bending genuinely affects the world; fire that does not burn things is not firebending.

If any of those six fail, the mechanical path is wrong and must be fixed before Plan 1B adds visuals on top of it.

- [ ] **Step 12: Run the full suite and commit**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL, 38 tests passing (36 + 2 Fire Fists definition).

```bash
git add -A
git commit -m "feat(ability): add Fire Fists end to end with server-authoritative validation"
```

---

### Task 9: Scroll item

Replaces the debug command as the real way to learn an ability.

**Files:**
- Create: `src/main/java/com/avatarbending/item/ScrollItem.java`
- Create: `src/main/java/com/avatarbending/registry/ModItems.java`
- Create: `src/main/resources/assets/avatarbending/models/item/scroll_fire_fists.json`
- Create: `src/main/resources/assets/avatarbending/textures/item/scroll_fire_fists.png` (16x16 placeholder: a rolled parchment, tan `#d8c9a3` body with a red `#a8321e` band — replaced by the Python texture pipeline in a later plan)
- Modify: `src/main/java/com/avatarbending/AvatarBending.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json`

**Interfaces:**
- Consumes: `Abilities`, `BenderData`, `BenderState.LearnResult`
- Produces: `ModItems.ITEMS` (`DeferredRegister<Item>`); `ModItems.SCROLL_FIRE_FISTS` (`RegistryObject<Item>`); `ScrollItem(String abilityId)`

- [ ] **Step 1: Implement `ScrollItem`**

```java
package com.avatarbending.item;

import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A scroll teaches exactly one ability, and refuses if the element or tier is wrong. */
public class ScrollItem extends Item {
    private final String abilityId;

    public ScrollItem(Properties properties, String abilityId) {
        super(properties);
        this.abilityId = abilityId;
    }

    public String abilityId() { return abilityId; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }

        var maybe = Abilities.REGISTRY.get(abilityId);
        if (maybe.isEmpty()) return InteractionResultHolder.fail(stack);
        var ability = maybe.get();

        var holder = BenderData.of(player);
        if (!holder.isPresent()) return InteractionResultHolder.fail(stack);

        BenderState state = holder.resolve().orElseThrow().state();
        BenderState.LearnResult result =
                state.learn(ability.id(), ability.element(), ability.requiredTier());

        switch (result) {
            case LEARNED -> {
                stack.shrink(1);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 0.7f, 1.4f);
                serverPlayer.displayClientMessage(
                        Component.translatable("message.avatarbending.learned",
                                Component.translatable("ability.avatarbending."
                                        + shortName(ability.id()))), true);
                BenderCapability.sync(serverPlayer);
            }
            case ALREADY_KNOWN -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.already_known"), true);
            case WRONG_ELEMENT -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.wrong_element"), true);
            case TIER_TOO_LOW -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.tier_too_low"), true);
            case NOT_A_BENDER -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.not_a_bender"), true);
        }
        return InteractionResultHolder.success(stack);
    }

    private static String shortName(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
```

- [ ] **Step 2: Implement `ModItems`**

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.ScrollItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    public static final RegistryObject<Item> SCROLL_FIRE_FISTS = ITEMS.register(
            "scroll_fire_fists",
            () -> new ScrollItem(new Item.Properties().stacksTo(1),
                    "avatarbending:fire_fists"));

    private ModItems() {}
}
```

- [ ] **Step 3: Register the DeferredRegister**

In the `AvatarBending` constructor, after `modBus.addListener(this::commonSetup);`:

```java
com.avatarbending.registry.ModItems.ITEMS.register(modBus);
```

- [ ] **Step 4: Add the item model**

`src/main/resources/assets/avatarbending/models/item/scroll_fire_fists.json`:

```json
{
  "parent": "minecraft:item/generated",
  "textures": {
    "layer0": "avatarbending:item/scroll_fire_fists"
  }
}
```

- [ ] **Step 5: Extend the lang file**

Replace `src/main/resources/assets/avatarbending/lang/en_us.json`:

```json
{
  "key.categories.avatarbending": "Avatar Bending",
  "key.avatarbending.bend": "Bend",
  "item.avatarbending.scroll_fire_fists": "Scroll: Fire Fists",
  "ability.avatarbending.fire_fists": "Fire Fists",
  "message.avatarbending.learned": "Learned %s",
  "message.avatarbending.already_known": "You already know this technique",
  "message.avatarbending.wrong_element": "This scroll is not for your element",
  "message.avatarbending.tier_too_low": "You are not skilled enough to read this",
  "message.avatarbending.not_a_bender": "You are not a bender"
}
```

- [ ] **Step 6: Verify in game**

Run: `./gradlew runClient`

```
/bending awaken fire
/give @s avatarbending:scroll_fire_fists
```

Right-click the scroll. It must be consumed, print "Learned Fire Fists", and **V** must then work. Then:

```
/give @s avatarbending:scroll_fire_fists
```

Right-click again — it must **not** be consumed and must say you already know it.

- [ ] **Step 7: Build and commit**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

```bash
git add -A
git commit -m "feat(item): add scrolls that teach abilities with element and tier gating"
```

---

### Task 10: Radial selection wheel

**Files:**
- Create: `src/main/java/com/avatarbending/client/RadialScreen.java`
- Create: `src/main/java/com/avatarbending/network/CEquipAbilityPacket.java`
- Modify: `src/main/java/com/avatarbending/client/KeyBinds.java`
- Modify: `src/main/java/com/avatarbending/network/Net.java`

**Interfaces:**
- Consumes: `Abilities.REGISTRY`, `BenderData`, `Net`
- Produces: `RadialScreen.open()`; `CEquipAbilityPacket(String abilityId)`

- [ ] **Step 1: Implement `CEquipAbilityPacket`**

```java
package com.avatarbending.network;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CEquipAbilityPacket(String abilityId) {

    public static void encode(CEquipAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), 128);
    }

    public static CEquipAbilityPacket decode(FriendlyByteBuf buf) {
        return new CEquipAbilityPacket(buf.readUtf(128));
    }

    public static void handle(CEquipAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            BenderData.of(player).ifPresent(data -> {
                // equip() refuses anything not learned, so the client cannot equip a stolen id
                if (data.state().equip(msg.abilityId())) BenderCapability.sync(player);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
```

Register in `Net.register()`:

```java
CHANNEL.registerMessage(id++, CEquipAbilityPacket.class,
        CEquipAbilityPacket::encode, CEquipAbilityPacket::decode, CEquipAbilityPacket::handle);
```

- [ ] **Step 2: Implement `RadialScreen`**

```java
package com.avatarbending.client;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderData;
import com.avatarbending.network.CEquipAbilityPacket;
import com.avatarbending.network.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Hold the wheel key to open; the slice under the cursor is equipped on release. */
public class RadialScreen extends Screen {
    private static final int RADIUS = 70;
    private static final int RING = 26;

    private List<Ability> options = List.of();
    private int hovered = -1;

    public RadialScreen() {
        super(Component.translatable("screen.avatarbending.radial"));
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        BenderData.of(mc.player).ifPresent(data -> {
            if (!data.state().getElement().isBender()) return;
            if (Abilities.REGISTRY.available(data.state()).isEmpty()) return;
            mc.setScreen(new RadialScreen());
        });
    }

    @Override
    protected void init() {
        if (minecraft == null || minecraft.player == null) return;
        BenderData.of(minecraft.player).ifPresent(data ->
                options = Abilities.REGISTRY.available(data.state()));
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int cx = width / 2;
        int cy = height / 2;

        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);

        hovered = -1;
        if (dist > 18 && !options.isEmpty()) {
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0;
            if (angle < 0) angle += Math.PI * 2;
            hovered = (int) (angle / (Math.PI * 2) * options.size()) % options.size();
        }

        for (int i = 0; i < options.size(); i++) {
            double a = (i + 0.5) / options.size() * Math.PI * 2 - Math.PI / 2.0;
            int x = cx + (int) (Math.cos(a) * RADIUS);
            int y = cy + (int) (Math.sin(a) * RADIUS);

            int bg = (i == hovered) ? 0xCCE8A33D : 0x99202020;
            g.fill(x - RING, y - 12, x + RING, y + 12, bg);

            Ability ability = options.get(i);
            String key = "ability.avatarbending." + shortName(ability.id());
            g.drawCenteredString(font, Component.translatable(key), x, y - 4, 0xFFFFFF);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Called by KeyBinds when the wheel key is released. */
    public void confirmAndClose() {
        if (hovered >= 0 && hovered < options.size()) {
            Net.sendToServer(new CEquipAbilityPacket(options.get(hovered).id()));
        }
        onClose();
    }

    private static String shortName(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
```

- [ ] **Step 3: Add the wheel keybind and release handling to `KeyBinds`**

Add the mapping alongside `BEND`:

```java
public static final KeyMapping WHEEL = new KeyMapping(
        "key.avatarbending.wheel", KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.avatarbending");
```

Register it in `Registration.register`:

```java
event.register(WHEEL);
```

And in `onClientTick`, before the existing `BEND` handling:

```java
if (WHEEL.isDown() && !(mc.screen instanceof RadialScreen)) {
    RadialScreen.open();
} else if (!WHEEL.isDown() && mc.screen instanceof RadialScreen radial) {
    radial.confirmAndClose();
}
```

Note the existing `if (mc.screen != null) { heldTicks = 0; return; }` guard must move **below** this block, or the wheel will never close.

- [ ] **Step 4: Extend the lang file**

Add:

```json
"key.avatarbending.wheel": "Ability Wheel",
"screen.avatarbending.radial": "Choose a technique"
```

- [ ] **Step 5: Verify in game**

Run: `./gradlew runClient`

```
/bending awaken fire
/bending learn "avatarbending:fire_fists"
```

Hold **R** — the wheel opens showing Fire Fists. Move the mouse; the slice under the cursor highlights. Release **R** — the wheel closes and that ability is equipped. **V** fires it. With only one ability the wheel is trivial; it becomes meaningful when Plan 1D adds the other twelve.

- [ ] **Step 6: Build and commit**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

```bash
git add -A
git commit -m "feat(client): add radial ability selection wheel"
```

---

## What Plan 1A deliberately does not include

These are the follow-on plans, each of which assumes 1A is complete:

| Plan | Contents |
|---|---|
| **1B** | VFX engine — custom `ParticleRenderType` with additive blending, sprite-sheet flame particles, curl-noise turbulence, ribbon/trail meshes, bloom + heat-haze post-chain, quality config. Replaces the vanilla placeholder particles in `FireFists`. |
| **1C** | Animation layer — playerAnimator binding, `AnimationBinding` primitive, windup/release/recover clips, the Python mirror-preview script. |
| **1D** | The remaining 12 Fire abilities, `BendingConstruct` entity base, element chi conditions (sun height, eclipse), passives. |
| **1E** | Fire Nation worldgen — caldera town, Sun Warrior ruins, the Dancing Dragon master gate, armor, items, and the ElevenLabs sound pass. |

---

## Self-Review

**1. Spec coverage.** Of the master spec, Plan 1A implements: the capability and `BenderState` model (5.1), the primitives approach and server authority (5.2), the ability lifecycle and radial/charge/modifier controls (5.3 — the R modifier variant lands in 1D with abilities that have one), and the scroll progression rules (8). Deliberately deferred with named owners: the VFX engine (6) to 1B, animation (7) to 1C, nations and worldgen (9) to 1E, the asset pipeline (10) to 1E, structure rendering (11) to 1E.

**2. Placeholder scan.** The one deliberate placeholder is the 16x16 scroll texture in Task 9, which is specified with exact colors and explicitly flagged for replacement by the Python pipeline. `FireFists` uses vanilla particles, which is stated as intentional and owned by Plan 1B. No "TBD", no "add error handling", no "similar to Task N".

**3. Type consistency.** `BenderState.learn(String, Element, MasteryTier)` is called with that signature in Tasks 5, 8, 9. `Abilities.REGISTRY.get(String)` returns `Optional<Ability>` in Tasks 6, 8, 9, 10. `BenderData.of(Player)` returns `LazyOptional<BenderData>` and is used with `ifPresent` throughout. `BenderCapability.sync(ServerPlayer)` is defined in Task 7 and called in Tasks 8, 9, 10. `ChiPool.setAbsolute` is added in Task 3 and used in Task 7's `BenderCodec` and `BenderData`. `BenderState.forceElement` and `restoreLearned`/`restoreEquipped` are defined in Task 5 and used in Task 7.

**One gap found and fixed during review:** `ChiPool` originally exposed only `setFraction`, but `BenderCodec` and `BenderData` need to restore an absolute value. `setAbsolute` was added to Task 3's implementation and is covered by the round-trip assertion in Task 7's test.
