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

