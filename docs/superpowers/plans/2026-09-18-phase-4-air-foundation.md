# Phase 4A — Air Nomads Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Everything an airbender *is* before any airbending ability exists: a persistent air-only
capability (`AirData`), the Spiritual-awareness attachment mechanic and its unreliability band,
air chi conditions (built, tested, not yet wired), every passive, the glider staff as an item and
a server-driven movement system, Air Nomad clothing, the small canon items, the arrow tattoos on
the player model, and `/bending air ...` debug commands.

**Architecture:** Same split as Plan 1A. All rules live in **pure classes under `core/air/`**
(no `net.minecraft.*` / `net.minecraftforge.*` imports) that JUnit tests directly:
`AirState`/`AirCodec`, `AttachmentModel`, `SpiritualAwareness`, `MeditationTracker`,
`AirChiConditions`, `AirSeason`, `AgilityModel`, `ReedInTheWind`, `Evasion`, `AirCushion`,
`Hypersensitivity`, `UnusedToAir`, `GliderPhysics`, `StaffFocus`, `AirClothing`, `AirFoods`,
`StaffWear`. Thin **MC-aware handlers**, also under `core/air/` (like the existing
`core/BenderCapability`), read the world and call the pure rules: `AirData`, `AirCapability`,
`AirBenders`, `AirTags`, `AirChiSampler`, `SpiritualAwarenessHandler`, `AirClothingHandler`,
`AirPassivesHandler`, `HypersensitivityHandler`, `AirEncounters`, `GliderController`. Nothing
under `core/` references a client class (`ClientBoundaryTest` enforces it). Client-only code lives
in `client/air/`, reached only through `DistExecutor`-gated packet handlers and Forge client events.
Every registration is element-specific (`registry/AirItems`, `registry/AirBlocks`,
`network/air/*`) with one-line hooks in shared files.

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, Forge GameTests
(`runGameTestServer`), Python 3.10 + Pillow 10.4 for textures.

**Spec:**
- `docs/superpowers/specs/2026-09-17-air-nomads-design.md` — **the authority** (cited below as
  "Air spec §N" or "Air spec line L")
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master spec; 5.1 chi table,
  5.4 air world edits, 10.1 sound tiers)
- `docs/superpowers/plans/2026-09-17-phase-1a-foundation.md` (format and the core APIs consumed:
  `BenderData`, `BenderState`, `ChiPool`, `BenderCapability.sync`, `Net`)
- Controller rulings: `.superpowers/sdd/phase-4/progress.md` (R-SPIRIT, R-FLIGHT, R-ARMOR,
  R-TATTOO, R-AIRDATA, R-REGISTRIES, R-CHIWIRE, R-SEASON, R-BISON, R-ANIM, R-SURF, R-TIERS)

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. mod_id `avatarbending`, package
  `com.avatarbending`. Never change versions, `build.gradle`, the mixin refmap properties, the
  playerAnimator patch/JarJar machinery, `CREDITS.txt` or the SHA-256 pin.
- Read `C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md` before starting. It is binding.
- Work only in `C:\Users\alonl\avatar_wt\phase-4-air` (branch `phase-4-air`). Absolute paths.
- **Before Task 1 and before the final review**: `git log --oneline 5727180..master`. At the time
  of writing master is one commit ahead (`d40cbef`, radial-wheel hotfix in `client/KeyBinds.java`,
  `client/RadialScreen.java`, new `primitive/WheelInput`) — `git merge master` first; nothing in
  this plan touches those files.
- **Every Gradle command** is run from the worktree root as
  `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew <args>`. Waiting for the
  lock is normal. Never bypass it. If a dependency jar is suddenly missing/corrupt, re-run (shared
  cache); never edit `build.gradle`.
- **No GUI.** In-game verification is `runGameTestServer` plus `runClient` log inspection only.
- **This plan must not depend on Plan 1D** (running in parallel). It never modifies `Ability`,
  `AbilityCaster`, `CUseAbilityPacket`, `VfxSpec`, `Targeting`, `BendingConstruct`, or
  `BenderCapability` (in particular its chi-regen line — ruling R-CHIWIRE). It only *calls*
  existing public API: `BenderData.of`, `BenderState.getElement/chi()`, `ChiPool.spend/get`,
  `BenderCapability.sync`, `Net.sendToClient`, `Net.CHANNEL`.
- **Purity:** pure classes listed in Architecture import nothing from `net.minecraft.*` or
  `net.minecraftforge.*`. `ClientBoundaryTest` must pass after every task.
- **Server authority:** every chi spend, attachment change, glider motion and item effect is
  computed on the server. The client only renders (arm pose, tattoos, HUD ripple).
- **Packets:** 6-argument `registerMessage` with explicit `NetworkDirection.PLAY_TO_CLIENT`;
  decoders are bounded (enum ordinals clamped, NaN/infinite floats rejected, bitmasks masked).
- **Merge safety (R-REGISTRIES):** shared files get only these hooks —
  `AvatarBending.java`: 3 appended lines (capability listener, `AirBlocks.BLOCKS`,
  `AirItems.ITEMS`); `Net.java`: 2 appended `registerMessage` calls in one contiguous block;
  `en_us.json`: one contiguous air block appended at the end. Everything else is new files.
- **No invented content.** Each item, passive and set cites its Air spec line in a comment and in
  the task text. Gameplay deviations are labelled `DEVIATION:` inline. Tunable numbers are
  labelled `CONSTANT:` (balance, not canon).
- **Sound (master spec 10.1):** only retuned vanilla events in this plan (Tier 1). No ElevenLabs.
  The air sound pass is Plan 4C's (ruling R-SOUND).
- **Tests must be able to fail.** Every task has a "prove it can fail" step: apply the stated
  sabotage, see red, restore, see green. Report having done it.
- **GameTests** follow `gametest/FireFistsGameTests.java` and use the channel-less `Connection`
  player from `verification/ScrollAndEquipGameTests.java` (reproduced in `AirTestSupport`). All
  use the existing `empty` template (16x6x12). Headless players are never added to the level, so
  handlers expose `public static` seams that the event listeners call and the tests drive; the few
  event-plumbing lines that remain untested are named in each task.
- Commits add **specific paths** (never `git add -A`; never `build/`, `.gradle/`, `run/`,
  `.superpowers/`) and end with the trailer
  `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`. If git complains about identity:
  `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.

---

## File Structure

| File | Responsibility | Task |
|---|---|---|
| `core/air/HeadStyle.java` | NONE / SHAVED / FOREHEAD, bounded decode. Pure | 1 |
| `core/air/AirState.java` | all persisted air fields (attachment, kill bookkeeping, 36-tier mask, tattoos, head, vow, temple bar, gliding). Pure | 1 |
| `core/air/AirCodec.java` | `AirState` <-> `Map<String,Object>`. Pure | 1 |
| `core/air/AirData.java` | capability holder: `AirState` + NBT + per-session counters | 2 (+7, 8, 9, 11) |
| `core/air/AirCapability.java` | register/attach/clone/sync (self + trackers) | 2 |
| `core/air/AirBenders.java` | "is this player an air bender" helpers over `BenderData` | 2 |
| `network/air/SSyncAirPacket.java` | S2C: appearance to trackers, full air state to self | 2 |
| `client/air/AirAppearanceCache.java` | client map entityId -> tattoo/head/gliding | 2 |
| `client/air/AirClientHandler.java` | applies `SSyncAirPacket` on the client | 2 |
| `gametest/air/AirTestSupport.java` | channel-less networked test player, floors, air-bender setup | 2 |
| `core/air/AttachmentModel.java` | attachment/kill-score/temple-bar transitions. Pure | 3 |
| `core/air/SpiritualAwareness.java` | unreliability band + zero-attachment flight predicate (API for 4B). Pure | 3 |
| `core/air/MeditationTracker.java` | sneaking + stationary + not attacking for 5 s. Pure | 3 |
| `core/air/AirSeason.java` | season from day count (R-SEASON). Pure | 4 |
| `core/air/AirChiConditions.java` | air chi multiplier, floor/ceiling, no negation. Pure | 4 |
| `core/air/AirChiSampler.java` | reads the world into `AirChiConditions.Inputs` (unwired, R-CHIWIRE) | 4 |
| `core/air/AirFoods.java` | food numbers + pie-raising cost. Pure | 5 |
| `registry/AirItems.java`, `registry/AirBlocks.java` | own DeferredRegisters (R-REGISTRIES) | 5 (+6, 10, 11) |
| `item/air/AirLoreItem.java` | prayer beads, necklace, sand vials (tooltip lore items) | 5 |
| `item/air/BisonWhistleItem.java` | silent puff, animals react, bond field reserved (R-BISON) | 5 |
| `item/air/FruitPieItem.java` | eat, or sneak-use to airbend the filling up | 5 |
| `block/air/MoonPeachCropBlock.java` | temple crop | 5 |
| `build_scripts/air/gen_air_items.py` | Pillow: item icons, crop stages, models, blockstate | 5 |
| `core/air/AirClothing.java` | garment set-bonus table. Pure | 6 |
| `item/air/AirClothMaterial.java`, `item/air/AirClothingItem.java` | one ~0-defense material, per-garment textures (R-ARMOR) | 6 |
| `core/air/AirClothingHandler.java` | applies set bonuses (speed, jump) and exposes resistance/glider factor | 6 |
| `build_scripts/air/gen_air_clothing.py` | Pillow: armor layers + icons | 6 |
| `core/air/AirTags.java` | `air_valuables`, `air_valuables_dense`, `air_meat` item tags | 7 |
| `core/air/SpiritualAwarenessHandler.java` | carried/stored valuables, kills, meat, giving, meditation, temple bar | 7 |
| `core/air/AgilityModel.java`, `ReedInTheWind.java`, `Evasion.java`, `AirCushion.java` | passive rules. Pure | 8 |
| `core/air/AirPassivesHandler.java` | air cushion, heat regulation, agility, reed in the wind | 8 |
| `core/air/Hypersensitivity.java`, `UnusedToAir.java` | detection geometry, first-encounter window. Pure | 9 |
| `core/air/HypersensitivityHandler.java`, `core/air/AirEncounters.java` | threat detection + cue send; mis-track hook for 4B | 9 |
| `network/air/SAirCuePacket.java` | S2C bounded hypersensitivity cue | 9 |
| `client/air/HypersensitivityHud.java`, `client/air/AirClientSetup.java` | HUD ripple; client registrations | 9 (+11, 12) |
| `core/air/StaffFocus.java`, `core/air/GliderPhysics.java` | focus multipliers (4B API), glider flight model. Pure | 10 |
| `item/air/AirFocusItem.java`, `item/air/AirFocus.java`, `item/air/MetalFansItem.java` | focus items + resolver | 10 |
| `build_scripts/air/gen_air_staff.py` | Pillow: staff/mechanist (closed/open), fans; models with `open` override | 10 |
| `core/air/StaffWear.java` | melee wears the staff, bending does not. Pure | 11 |
| `item/air/AirbenderStaffItem.java` | staff + mechanist's glider: snap toggle, quarterstaff, spin, launch, snack | 11 |
| `core/air/GliderController.java` | server glide loop, launch, updraft sampling, spin deflect/hover | 11 |
| `client/air/GliderItemExtensions.java` | hanging arm pose (R-ANIM minimal) | 11 |
| `client/air/AirAppearanceLayer.java`, `client/air/AirHeadStyleHooks.java` | arrow tattoos + head-style overlay (R-TATTOO) | 12 |
| `command/air/AirCommand.java` | `/bending air tattoo|head|attachment|tiers|vow` | 12 |
| `build_scripts/air/gen_air_tattoo.py` | Pillow: tattoo/scalp textures on the 64x64 player UV | 12 |
| `AvatarBending.java`, `network/Net.java`, `lang/en_us.json` | append-only hooks | 2, 5, 9 (+lang every task) |

All Java paths are under `src/main/java/com/avatarbending/`; JUnit tests mirror them under
`src/test/java/com/avatarbending/`; resources under `src/main/resources/`.

---
### Task 1: `AirState`, `HeadStyle` and `AirCodec` — the pure air record

Ruling R-AIRDATA puts air-only persistent state in its own record, mirroring
`BenderState`/`BenderCodec`. Fields and their spec lines:

| Field | Spec |
|---|---|
| `attachment` (0..100) | Air spec line 97 (hidden attachment score) |
| `killScore` (0..200), `secondsSinceLastKill` | line 450-452 (sustained killing bars); line 507 (flight needs "no kills for a long window") |
| `clearedTiers` (36-bit mask) | lines 195-205; consumed by Plan 4C (R-TIERS) |
| `tattooed` | lines 219-224 (R-TATTOO) |
| `headStyle` | lines 228-230 |
| `strictVow` | line 429 |
| `templeBarred` | line 451 |
| `gliding` | section 3 (glider state; shown to other players' clients) |

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/HeadStyle.java`
- Create: `src/main/java/com/avatarbending/core/air/AirState.java`
- Create: `src/main/java/com/avatarbending/core/air/AirCodec.java`
- Test: `src/test/java/com/avatarbending/core/air/AirStateTest.java`
- Test: `src/test/java/com/avatarbending/core/air/AirCodecTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces:
  - `enum HeadStyle { NONE, SHAVED, FOREHEAD }` with `String getSerializedName()`,
    `static HeadStyle byName(String)`, `static HeadStyle byOrdinal(int)` (out of range -> `NONE`).
  - `class AirState` with constants `TIER_COUNT = 36`, `ALL_TIERS_MASK`, `MAX_ATTACHMENT = 100f`,
    `MAX_KILL_SCORE = 200f`, `KILL_SECONDS_CAP = 1_000_000`, and:
    `float getAttachment()`, `void setAttachment(float)`, `float getKillScore()`,
    `void setKillScore(float)`, `int getSecondsSinceLastKill()`, `void setSecondsSinceLastKill(int)`,
    `boolean isTierCleared(int)`, `boolean clearTier(int)`, `int clearedTierCount()`,
    `long tierMask()`, `void restoreTierMask(long)`, `void setClearedTierCount(int)`,
    `boolean isTattooed()`, `void setTattooed(boolean)`, `HeadStyle getHeadStyle()`,
    `void setHeadStyle(HeadStyle)`, `boolean isStrictVow()`, `void setStrictVow(boolean)`,
    `boolean isTempleBarred()`, `void setTempleBarred(boolean)`, `boolean isGliding()`,
    `void setGliding(boolean)`, `void copyFrom(AirState)`.
  - `final class AirCodec` with key constants `ATTACHMENT, KILL_SCORE, SECONDS_SINCE_KILL, TIERS,
    TATTOOED, HEAD, STRICT_VOW, TEMPLE_BARRED, GLIDING` and
    `static Map<String,Object> write(AirState)`, `static AirState read(Map<String,Object>)`.
    `write` emits exactly these Java types: `Float` (attachment, killScore), `Integer`
    (secondsSinceKill), `Long` (tiers), `Boolean` (tattooed, strictVow, templeBarred, gliding),
    `String` (head). Task 2's NBT bridge depends on that.

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/air/AirStateTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirStateTest {

    @Test
    void freshStateIsAttachmentFreeNeverKilledAndPlain() {
        AirState s = new AirState();
        assertEquals(0f, s.getAttachment());
        assertEquals(0f, s.getKillScore());
        assertEquals(AirState.KILL_SECONDS_CAP, s.getSecondsSinceLastKill(),
                "a player who never killed must read as 'long ago', not 'just now'");
        assertEquals(0, s.clearedTierCount());
        assertFalse(s.isTattooed());
        assertEquals(HeadStyle.NONE, s.getHeadStyle());
        assertFalse(s.isStrictVow());
        assertFalse(s.isTempleBarred());
        assertFalse(s.isGliding());
    }

    @Test
    void attachmentAndKillScoreAreClampedAndRejectNonFinite() {
        AirState s = new AirState();
        s.setAttachment(250f);
        assertEquals(AirState.MAX_ATTACHMENT, s.getAttachment());
        s.setAttachment(-5f);
        assertEquals(0f, s.getAttachment());
        s.setAttachment(Float.NaN);
        assertEquals(0f, s.getAttachment());
        s.setKillScore(Float.POSITIVE_INFINITY);
        assertEquals(0f, s.getKillScore(), "infinity is rejected to the floor, not clamped to max");
        s.setKillScore(999f);
        assertEquals(AirState.MAX_KILL_SCORE, s.getKillScore());
    }

    @Test
    void secondsSinceKillIsClampedToZeroAndCap() {
        AirState s = new AirState();
        s.setSecondsSinceLastKill(-3);
        assertEquals(0, s.getSecondsSinceLastKill());
        s.setSecondsSinceLastKill(Integer.MAX_VALUE);
        assertEquals(AirState.KILL_SECONDS_CAP, s.getSecondsSinceLastKill());
    }

    @Test
    void tiersAreIndexedZeroToThirtyFiveAndCountedOnce() {
        AirState s = new AirState();
        assertTrue(s.clearTier(0));
        assertTrue(s.clearTier(35));
        assertFalse(s.clearTier(35), "clearing an already-cleared tier reports false");
        assertFalse(s.clearTier(36), "tier 36 does not exist (0-based, 36 tiers)");
        assertFalse(s.clearTier(-1));
        assertEquals(2, s.clearedTierCount());
        assertTrue(s.isTierCleared(35));
        assertFalse(s.isTierCleared(36));
    }

    @Test
    void restoredMaskDropsBitsAboveTier35() {
        AirState s = new AirState();
        s.restoreTierMask(-1L); // all 64 bits set, e.g. a corrupt save
        assertEquals(AirState.TIER_COUNT, s.clearedTierCount());
        assertEquals(AirState.ALL_TIERS_MASK, s.tierMask());
    }

    @Test
    void setClearedTierCountClearsExactlyTheFirstN() {
        AirState s = new AirState();
        s.setClearedTierCount(36);
        assertEquals(36, s.clearedTierCount());
        s.setClearedTierCount(5);
        assertEquals(5, s.clearedTierCount());
        assertTrue(s.isTierCleared(4));
        assertFalse(s.isTierCleared(5));
        s.setClearedTierCount(99);
        assertEquals(36, s.clearedTierCount());
        s.setClearedTierCount(-1);
        assertEquals(0, s.clearedTierCount());
    }

    @Test
    void nullHeadStyleBecomesNone() {
        AirState s = new AirState();
        s.setHeadStyle(HeadStyle.SHAVED);
        s.setHeadStyle(null);
        assertEquals(HeadStyle.NONE, s.getHeadStyle());
    }

    @Test
    void headStyleDecodersAreBounded() {
        assertEquals(HeadStyle.FOREHEAD, HeadStyle.byName("FOREHEAD"));
        assertEquals(HeadStyle.NONE, HeadStyle.byName("mohawk"));
        assertEquals(HeadStyle.NONE, HeadStyle.byName(null));
        assertEquals(HeadStyle.SHAVED, HeadStyle.byOrdinal(1));
        assertEquals(HeadStyle.NONE, HeadStyle.byOrdinal(99));
        assertEquals(HeadStyle.NONE, HeadStyle.byOrdinal(-1));
    }

    @Test
    void copyFromCopiesEveryPersistedField() {
        AirState a = new AirState();
        a.setAttachment(12f);
        a.setKillScore(34f);
        a.setSecondsSinceLastKill(56);
        a.clearTier(7);
        a.setTattooed(true);
        a.setHeadStyle(HeadStyle.FOREHEAD);
        a.setStrictVow(true);
        a.setTempleBarred(true);
        a.setGliding(true);

        AirState b = new AirState();
        b.copyFrom(a);
        assertEquals(12f, b.getAttachment());
        assertEquals(34f, b.getKillScore());
        assertEquals(56, b.getSecondsSinceLastKill());
        assertTrue(b.isTierCleared(7));
        assertTrue(b.isTattooed());
        assertEquals(HeadStyle.FOREHEAD, b.getHeadStyle());
        assertTrue(b.isStrictVow());
        assertTrue(b.isTempleBarred());
        assertTrue(b.isGliding());
    }
}
```

`src/test/java/com/avatarbending/core/air/AirCodecTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AirCodecTest {

    @Test
    void everyFieldSurvivesAWriteReadCycle() {
        AirState s = new AirState();
        s.setAttachment(42.5f);
        s.setKillScore(61f);
        s.setSecondsSinceLastKill(900);
        s.clearTier(3);
        s.clearTier(30);
        s.setTattooed(true);
        s.setHeadStyle(HeadStyle.SHAVED);
        s.setStrictVow(true);
        s.setTempleBarred(true);
        s.setGliding(true);

        AirState r = AirCodec.read(AirCodec.write(s));

        assertEquals(42.5f, r.getAttachment(), 1e-6f);
        assertEquals(61f, r.getKillScore(), 1e-6f);
        assertEquals(900, r.getSecondsSinceLastKill());
        assertEquals(s.tierMask(), r.tierMask());
        assertTrue(r.isTattooed());
        assertEquals(HeadStyle.SHAVED, r.getHeadStyle());
        assertTrue(r.isStrictVow());
        assertTrue(r.isTempleBarred());
        assertTrue(r.isGliding());
    }

    @Test
    void writeUsesTheExactBoxedTypesTheNbtBridgeExpects() {
        Map<String, Object> m = AirCodec.write(new AirState());
        assertInstanceOf(Float.class, m.get(AirCodec.ATTACHMENT));
        assertInstanceOf(Float.class, m.get(AirCodec.KILL_SCORE));
        assertInstanceOf(Integer.class, m.get(AirCodec.SECONDS_SINCE_KILL));
        assertInstanceOf(Long.class, m.get(AirCodec.TIERS));
        assertInstanceOf(Boolean.class, m.get(AirCodec.TATTOOED));
        assertInstanceOf(String.class, m.get(AirCodec.HEAD));
        assertInstanceOf(Boolean.class, m.get(AirCodec.STRICT_VOW));
        assertInstanceOf(Boolean.class, m.get(AirCodec.TEMPLE_BARRED));
        assertInstanceOf(Boolean.class, m.get(AirCodec.GLIDING));
        assertEquals(9, m.size(), "one key per persisted field, nothing else");
    }

    @Test
    void emptyMapReadsAsAFreshState() {
        AirState r = AirCodec.read(Map.of());
        assertEquals(0f, r.getAttachment());
        assertEquals(AirState.KILL_SECONDS_CAP, r.getSecondsSinceLastKill());
        assertEquals(0, r.clearedTierCount());
        assertEquals(HeadStyle.NONE, r.getHeadStyle());
    }

    @Test
    void wrongTypesAreIgnoredNotThrown() {
        Map<String, Object> bad = new HashMap<>();
        bad.put(AirCodec.ATTACHMENT, "lots");
        bad.put(AirCodec.TIERS, "all of them");
        bad.put(AirCodec.TATTOOED, 1);
        bad.put(AirCodec.HEAD, 7);
        AirState r = assertDoesNotThrow(() -> AirCodec.read(bad));
        assertEquals(0f, r.getAttachment());
        assertEquals(0, r.clearedTierCount());
        assertFalse(r.isTattooed());
        assertEquals(HeadStyle.NONE, r.getHeadStyle());
    }

    @Test
    void outOfRangeValuesAreClampedOnRead() {
        Map<String, Object> m = new HashMap<>();
        m.put(AirCodec.ATTACHMENT, 1000f);
        m.put(AirCodec.TIERS, -1L);
        AirState r = AirCodec.read(m);
        assertEquals(AirState.MAX_ATTACHMENT, r.getAttachment());
        assertEquals(AirState.TIER_COUNT, r.clearedTierCount());
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.*" --console=plain`
Expected: compilation FAILS — `AirState`, `HeadStyle`, `AirCodec` do not exist.

- [ ] **Step 3: Implement `HeadStyle`**

`src/main/java/com/avatarbending/core/air/HeadStyle.java`:

```java
package com.avatarbending.core.air;

import java.util.Locale;

/**
 * Air spec lines 228-230: head shaving is "voluntary but encouraged"; female airbenders
 * "canonically shave the forehead and leave the back of the hair uncut". Feeds Hypersensitivity
 * (line 98). Pure.
 */
public enum HeadStyle {
    NONE,
    SHAVED,
    FOREHEAD;

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static HeadStyle byName(String name) {
        if (name == null) return NONE;
        String wanted = name.toLowerCase(Locale.ROOT);
        for (HeadStyle h : values()) {
            if (h.getSerializedName().equals(wanted)) return h;
        }
        return NONE;
    }

    /** Bounded decode for the wire: anything out of range is NONE, never an exception. */
    public static HeadStyle byOrdinal(int ordinal) {
        HeadStyle[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : NONE;
    }
}
```

- [ ] **Step 4: Implement `AirState`**

`src/main/java/com/avatarbending/core/air/AirState.java`:

```java
package com.avatarbending.core.air;

/**
 * Everything the mod persists about one player's airbending life, with no Minecraft types
 * (ruling R-AIRDATA: its own record, not a field of BenderState). Wrapped by {@code AirData}.
 * Session-only counters (meditation, combat, hover) live on AirData, not here.
 */
public class AirState {
    /** Air spec line 195: "thirty-six tiers". Indexed 0..35. */
    public static final int TIER_COUNT = 36;
    public static final long ALL_TIERS_MASK = (1L << TIER_COUNT) - 1L;
    public static final float MAX_ATTACHMENT = 100f;
    public static final float MAX_KILL_SCORE = 200f;
    /** "Never killed" is stored as this cap (~11.5 days of play-time seconds), not infinity. */
    public static final int KILL_SECONDS_CAP = 1_000_000;

    private float attachment;
    private float killScore;
    private int secondsSinceLastKill = KILL_SECONDS_CAP;
    private long clearedTiers;
    private boolean tattooed;
    private HeadStyle headStyle = HeadStyle.NONE;
    private boolean strictVow;
    private boolean templeBarred;
    private boolean gliding;

    public float getAttachment() { return attachment; }
    public void setAttachment(float value) { attachment = clampFinite(value, 0f, MAX_ATTACHMENT); }

    public float getKillScore() { return killScore; }
    public void setKillScore(float value) { killScore = clampFinite(value, 0f, MAX_KILL_SCORE); }

    public int getSecondsSinceLastKill() { return secondsSinceLastKill; }
    public void setSecondsSinceLastKill(int seconds) {
        secondsSinceLastKill = Math.max(0, Math.min(KILL_SECONDS_CAP, seconds));
    }

    public boolean isTierCleared(int tier) {
        return tier >= 0 && tier < TIER_COUNT && (clearedTiers & (1L << tier)) != 0L;
    }

    /** @return true only if {@code tier} is valid and was not already cleared. */
    public boolean clearTier(int tier) {
        if (tier < 0 || tier >= TIER_COUNT || isTierCleared(tier)) return false;
        clearedTiers |= 1L << tier;
        return true;
    }

    public int clearedTierCount() { return Long.bitCount(clearedTiers & ALL_TIERS_MASK); }
    public long tierMask() { return clearedTiers; }
    public void restoreTierMask(long mask) { clearedTiers = mask & ALL_TIERS_MASK; }

    /** Debug/command helper: exactly the first {@code count} tiers cleared (clamped 0..36). */
    public void setClearedTierCount(int count) {
        int n = Math.max(0, Math.min(TIER_COUNT, count));
        clearedTiers = n == 0 ? 0L : (1L << n) - 1L;
    }

    public boolean isTattooed() { return tattooed; }
    public void setTattooed(boolean value) { tattooed = value; }

    public HeadStyle getHeadStyle() { return headStyle; }
    public void setHeadStyle(HeadStyle value) { headStyle = value == null ? HeadStyle.NONE : value; }

    public boolean isStrictVow() { return strictVow; }
    public void setStrictVow(boolean value) { strictVow = value; }

    public boolean isTempleBarred() { return templeBarred; }
    public void setTempleBarred(boolean value) { templeBarred = value; }

    public boolean isGliding() { return gliding; }
    public void setGliding(boolean value) { gliding = value; }

    /** Copies every persisted field (used by NBT load and by death/dimension clone). */
    public void copyFrom(AirState other) {
        attachment = other.attachment;
        killScore = other.killScore;
        secondsSinceLastKill = other.secondsSinceLastKill;
        clearedTiers = other.clearedTiers;
        tattooed = other.tattooed;
        headStyle = other.headStyle;
        strictVow = other.strictVow;
        templeBarred = other.templeBarred;
        gliding = other.gliding;
    }

    private static float clampFinite(float value, float lo, float hi) {
        if (!Float.isFinite(value)) return lo;
        return Math.max(lo, Math.min(hi, value));
    }
}
```

- [ ] **Step 5: Implement `AirCodec`**

`src/main/java/com/avatarbending/core/air/AirCodec.java`:

```java
package com.avatarbending.core.air;

import java.util.HashMap;
import java.util.Map;

/**
 * Persistence format for {@link AirState} over plain maps (mirrors BenderCodec) so it is
 * testable without Minecraft. {@code AirData} translates to and from CompoundTag.
 */
public final class AirCodec {
    public static final String ATTACHMENT = "attachment";
    public static final String KILL_SCORE = "killScore";
    public static final String SECONDS_SINCE_KILL = "secondsSinceKill";
    public static final String TIERS = "tiers";
    public static final String TATTOOED = "tattooed";
    public static final String HEAD = "head";
    public static final String STRICT_VOW = "strictVow";
    public static final String TEMPLE_BARRED = "templeBarred";
    public static final String GLIDING = "gliding";

    private AirCodec() {}

    public static Map<String, Object> write(AirState s) {
        Map<String, Object> out = new HashMap<>();
        out.put(ATTACHMENT, s.getAttachment());
        out.put(KILL_SCORE, s.getKillScore());
        out.put(SECONDS_SINCE_KILL, s.getSecondsSinceLastKill());
        out.put(TIERS, s.tierMask());
        out.put(TATTOOED, s.isTattooed());
        out.put(HEAD, s.getHeadStyle().getSerializedName());
        out.put(STRICT_VOW, s.isStrictVow());
        out.put(TEMPLE_BARRED, s.isTempleBarred());
        out.put(GLIDING, s.isGliding());
        return out;
    }

    /** Missing or wrongly-typed keys fall back to the fresh-state default; nothing throws. */
    public static AirState read(Map<String, Object> in) {
        AirState s = new AirState();
        if (in.get(ATTACHMENT) instanceof Number n) s.setAttachment(n.floatValue());
        if (in.get(KILL_SCORE) instanceof Number n) s.setKillScore(n.floatValue());
        if (in.get(SECONDS_SINCE_KILL) instanceof Number n) s.setSecondsSinceLastKill(n.intValue());
        if (in.get(TIERS) instanceof Number n) s.restoreTierMask(n.longValue());
        if (in.get(TATTOOED) instanceof Boolean b) s.setTattooed(b);
        if (in.get(HEAD) instanceof String h) s.setHeadStyle(HeadStyle.byName(h));
        if (in.get(STRICT_VOW) instanceof Boolean b) s.setStrictVow(b);
        if (in.get(TEMPLE_BARRED) instanceof Boolean b) s.setTempleBarred(b);
        if (in.get(GLIDING) instanceof Boolean b) s.setGliding(b);
        return s;
    }
}
```

- [ ] **Step 6: Run the tests to verify they pass**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.*" --console=plain`
Expected: PASS, 14 tests.

- [ ] **Step 7: Prove the tests can fail**

(a) In `AirState.restoreTierMask`, change `mask & ALL_TIERS_MASK` to `mask`. Run the command
from Step 6. Expected: `restoredMaskDropsBitsAboveTier35` and `outOfRangeValuesAreClampedOnRead`
FAIL. Restore.
(b) In `AirState.copyFrom`, delete the `gliding = other.gliding;` line. Expected:
`copyFromCopiesEveryPersistedField` FAILS. Restore.
(c) In `AirCodec.read`, delete the `TEMPLE_BARRED` line. Expected:
`everyFieldSurvivesAWriteReadCycle` FAILS. Restore. Re-run: all PASS.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/HeadStyle.java src/main/java/com/avatarbending/core/air/AirState.java src/main/java/com/avatarbending/core/air/AirCodec.java src/test/java/com/avatarbending/core/air/AirStateTest.java src/test/java/com/avatarbending/core/air/AirCodecTest.java
git commit -m "feat(air): pure AirState record and codec for air-only persistent state

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 2: `AirData` capability, clone survival, and the air sync packet

Own capability (R-AIRDATA), own NBT, attached to every player, copied across death and
dimension change. Two audiences (R-TATTOO; Plan 1B Amendment 2 — clients cannot read other
players' bender state): the **owner** gets everything the client may need (appearance, tier mask,
vow, temple bar — attachment stays hidden per Air spec line 97, "a hidden attachment score");
**tracking players** get appearance only (tattoos, head style, gliding).

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/AirData.java`
- Create: `src/main/java/com/avatarbending/core/air/AirCapability.java`
- Create: `src/main/java/com/avatarbending/core/air/AirBenders.java`
- Create: `src/main/java/com/avatarbending/network/air/SSyncAirPacket.java`
- Create: `src/main/java/com/avatarbending/client/air/AirAppearanceCache.java`
- Create: `src/main/java/com/avatarbending/client/air/AirClientHandler.java`
- Create: `src/main/java/com/avatarbending/gametest/air/AirTestSupport.java`
- Create: `src/main/java/com/avatarbending/gametest/air/AirDataGameTests.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (append 1 line)
- Modify: `src/main/java/com/avatarbending/network/Net.java` (append 1 `registerMessage`)

**Interfaces:**
- Consumes: Task 1 `AirState`, `AirCodec`, `HeadStyle`; Plan 1A `BenderData.of(Player)`,
  `BenderState.getElement()`, `Element.AIR`, `Net.CHANNEL`, `Net.sendToClient(ServerPlayer,Object)`.
- Produces:
  - `AirData implements INBTSerializable<CompoundTag>`: `AirState state()`,
    `static LazyOptional<AirData> of(Player)`, `CompoundTag serializeNBT()`,
    `void deserializeNBT(CompoundTag)`.
  - `AirCapability`: `Capability<AirData> AIR`, `ResourceLocation ID`,
    `static void registerCapabilities(RegisterCapabilitiesEvent)`, `static void sync(ServerPlayer)`
    (owner gets the full packet, trackers the appearance packet; no-op when `connection == null`).
  - `AirBenders`: `static Optional<BenderState> airBenderState(Player)`,
    `static boolean isAirBender(Player)`, `static AirState air(Player)` (throws
    `IllegalStateException` if the capability is missing — callers are players, which always
    have it).
  - `SSyncAirPacket(int entityId, boolean self, boolean tattooed, HeadStyle headStyle,
    boolean gliding, long tierMask, boolean strictVow, boolean templeBarred)` with
    `static SSyncAirPacket self(int, AirState)`, `static SSyncAirPacket appearance(int, AirState)`,
    `encode`, `decode`, `handle`.
  - Client: `AirAppearanceCache.Appearance(boolean tattooed, HeadStyle headStyle, boolean gliding)`,
    `AirAppearanceCache.get(int entityId)`, `AirAppearanceCache.put(int, Appearance)`.
  - Test support: `AirTestSupport.WIDTH/DEPTH`, `buildFloor(GameTestHelper, Block)`,
    `networkedPlayer(GameTestHelper)`, `placedPlayer(GameTestHelper, int, int, int, float, float)`,
    `makeAirBender(ServerPlayer) -> BenderState`, `makeNonBender(ServerPlayer) -> BenderState`,
    `airData(ServerPlayer) -> AirData`.

- [ ] **Step 1: Implement `AirBenders` and `AirData`**

`src/main/java/com/avatarbending/core/air/AirBenders.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/** "Is this player an airbender?" in one place. Works on both sides (the owner's BenderData is synced). */
public final class AirBenders {
    private AirBenders() {}

    public static Optional<BenderState> airBenderState(Player player) {
        return BenderData.of(player).resolve()
                .map(BenderData::state)
                .filter(s -> s.getElement() == Element.AIR);
    }

    public static boolean isAirBender(Player player) {
        return airBenderState(player).isPresent();
    }

    public static AirState air(Player player) {
        return AirData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("AirData missing on " + player))
                .state();
    }
}
```

`src/main/java/com/avatarbending/core/air/AirData.java`:

```java
package com.avatarbending.core.air;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;

import java.util.HashMap;
import java.util.Map;

/**
 * Capability holder for {@link AirState}. The format itself is owned by {@link AirCodec}; this
 * class only bridges its map form to CompoundTag. Later tasks add session-only counters here
 * (never serialized).
 */
public class AirData implements INBTSerializable<CompoundTag> {
    private final AirState state = new AirState();

    public AirState state() { return state; }

    public static LazyOptional<AirData> of(Player player) {
        return player.getCapability(AirCapability.AIR);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        AirCodec.write(state).forEach((key, value) -> {
            if (value instanceof Float f) tag.putFloat(key, f);
            else if (value instanceof Integer i) tag.putInt(key, i);
            else if (value instanceof Long l) tag.putLong(key, l);
            else if (value instanceof Boolean b) tag.putBoolean(key, b);
            else if (value instanceof String s) tag.putString(key, s);
            else throw new IllegalStateException("AirCodec wrote an unsupported type for " + key);
        });
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        state.copyFrom(AirCodec.read(toMap(tag)));
    }

    /** Only keys the tag really has, so a partial/legacy tag maps to AirCodec's defaults. */
    private static Map<String, Object> toMap(CompoundTag tag) {
        Map<String, Object> flat = new HashMap<>();
        if (tag.contains(AirCodec.ATTACHMENT)) flat.put(AirCodec.ATTACHMENT, tag.getFloat(AirCodec.ATTACHMENT));
        if (tag.contains(AirCodec.KILL_SCORE)) flat.put(AirCodec.KILL_SCORE, tag.getFloat(AirCodec.KILL_SCORE));
        if (tag.contains(AirCodec.SECONDS_SINCE_KILL)) flat.put(AirCodec.SECONDS_SINCE_KILL, tag.getInt(AirCodec.SECONDS_SINCE_KILL));
        if (tag.contains(AirCodec.TIERS)) flat.put(AirCodec.TIERS, tag.getLong(AirCodec.TIERS));
        if (tag.contains(AirCodec.TATTOOED)) flat.put(AirCodec.TATTOOED, tag.getBoolean(AirCodec.TATTOOED));
        if (tag.contains(AirCodec.HEAD)) flat.put(AirCodec.HEAD, tag.getString(AirCodec.HEAD));
        if (tag.contains(AirCodec.STRICT_VOW)) flat.put(AirCodec.STRICT_VOW, tag.getBoolean(AirCodec.STRICT_VOW));
        if (tag.contains(AirCodec.TEMPLE_BARRED)) flat.put(AirCodec.TEMPLE_BARRED, tag.getBoolean(AirCodec.TEMPLE_BARRED));
        if (tag.contains(AirCodec.GLIDING)) flat.put(AirCodec.GLIDING, tag.getBoolean(AirCodec.GLIDING));
        return flat;
    }
}
```

- [ ] **Step 2: Implement the packet**

`src/main/java/com/avatarbending/network/air/SSyncAirPacket.java`:

```java
package com.avatarbending.network.air;

import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client. {@code self == true}: the owner's own air state (appearance plus tier mask,
 * strict vow, temple bar). {@code self == false}: appearance only, for tracking players (R-TATTOO).
 * Attachment is never sent: Air spec line 97 calls it a hidden score.
 * Direction is pinned PLAY_TO_CLIENT in Net; the Dist.CLIENT gate in handle is the second guard.
 */
public record SSyncAirPacket(int entityId, boolean self, boolean tattooed, HeadStyle headStyle,
                             boolean gliding, long tierMask, boolean strictVow, boolean templeBarred) {

    public static SSyncAirPacket self(int entityId, AirState s) {
        return new SSyncAirPacket(entityId, true, s.isTattooed(), s.getHeadStyle(), s.isGliding(),
                s.tierMask(), s.isStrictVow(), s.isTempleBarred());
    }

    public static SSyncAirPacket appearance(int entityId, AirState s) {
        return new SSyncAirPacket(entityId, false, s.isTattooed(), s.getHeadStyle(), s.isGliding(),
                0L, false, false);
    }

    public static void encode(SSyncAirPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeBoolean(msg.self());
        buf.writeBoolean(msg.tattooed());
        buf.writeByte(msg.headStyle().ordinal());
        buf.writeBoolean(msg.gliding());
        if (msg.self()) {
            buf.writeLong(msg.tierMask());
            buf.writeBoolean(msg.strictVow());
            buf.writeBoolean(msg.templeBarred());
        }
    }

    /** Bounded: head style ordinal clamped to NONE, tier mask cut to 36 bits. Fixed size. */
    public static SSyncAirPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        boolean self = buf.readBoolean();
        boolean tattooed = buf.readBoolean();
        HeadStyle head = HeadStyle.byOrdinal(buf.readByte());
        boolean gliding = buf.readBoolean();
        long mask = 0L;
        boolean vow = false;
        boolean barred = false;
        if (self) {
            mask = buf.readLong() & AirState.ALL_TIERS_MASK;
            vow = buf.readBoolean();
            barred = buf.readBoolean();
        }
        return new SSyncAirPacket(entityId, self, tattooed, head, gliding, mask, vow, barred);
    }

    public static void handle(SSyncAirPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.air.AirClientHandler.applySync(msg)));
        ctx.get().setPacketHandled(true);
    }
}
```

- [ ] **Step 3: Implement `AirCapability`**

`src/main/java/com/avatarbending/core/air/AirCapability.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.network.Net;
import com.avatarbending.network.air.SSyncAirPacket;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Registration, attachment, clone survival and sync for {@link AirData} (R-AIRDATA). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirCapability {

    public static final Capability<AirData> AIR = CapabilityManager.get(new CapabilityToken<>() {});
    public static final ResourceLocation ID = new ResourceLocation(AvatarBending.MODID, "air");

    private AirCapability() {}

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(AirData.class);
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) return;
        if (event.getCapabilities().containsKey(ID)) return;
        event.addCapability(ID, new Provider());
    }

    /**
     * Survives death and dimension change. Revives the original's caps itself rather than relying
     * on BenderCapability's clone listener, because listener order is not defined and that
     * listener invalidates the caps when it finishes.
     */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        AirData.of(event.getOriginal()).ifPresent(old ->
                AirData.of(event.getEntity()).ifPresent(fresh -> {
                    fresh.deserializeNBT(old.serializeNBT());
                    if (event.isWasDeath()) fresh.state().setGliding(false);
                }));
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

    /** A player who starts seeing an airbender learns their tattoos/head/glider state. */
    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target
                && event.getEntity() instanceof ServerPlayer tracker
                && tracker.connection != null) {
            AirData.of(target).ifPresent(d ->
                    Net.sendToClient(tracker, SSyncAirPacket.appearance(target.getId(), d.state())));
        }
    }

    /**
     * Owner: full packet. Everyone tracking the owner: appearance packet. Detached GameTest
     * players have no connection; skipping them is the only difference from real play.
     */
    public static void sync(ServerPlayer player) {
        if (player.connection == null) return;
        AirData.of(player).ifPresent(d -> {
            Net.sendToClient(player, SSyncAirPacket.self(player.getId(), d.state()));
            Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    SSyncAirPacket.appearance(player.getId(), d.state()));
        });
    }

    private static class Provider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
        private final AirData data = new AirData();
        private final LazyOptional<AirData> optional = LazyOptional.of(() -> data);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                          @Nullable Direction side) {
            return cap == AIR ? optional.cast() : LazyOptional.empty();
        }

        @Override public CompoundTag serializeNBT() { return data.serializeNBT(); }
        @Override public void deserializeNBT(CompoundTag tag) { data.deserializeNBT(tag); }
    }
}
```

- [ ] **Step 4: Implement the client side**

`src/main/java/com/avatarbending/client/air/AirAppearanceCache.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.HeadStyle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * What this client knows about every visible player's air appearance (their own included).
 * Bounded: past MAX_ENTRIES it is cleared and refilled by the next StartTracking syncs.
 * Written by the network handler and read by renderers, both on the client main thread.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AirAppearanceCache {
    public record Appearance(boolean tattooed, HeadStyle headStyle, boolean gliding) {
        public static final Appearance NONE = new Appearance(false, HeadStyle.NONE, false);
    }

    public static final int MAX_ENTRIES = 512;
    private static final Map<Integer, Appearance> BY_ENTITY = new HashMap<>();

    private AirAppearanceCache() {}

    public static void put(int entityId, Appearance appearance) {
        if (BY_ENTITY.size() >= MAX_ENTRIES && !BY_ENTITY.containsKey(entityId)) BY_ENTITY.clear();
        BY_ENTITY.put(entityId, appearance);
    }

    public static Appearance get(int entityId) {
        return BY_ENTITY.getOrDefault(entityId, Appearance.NONE);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        BY_ENTITY.clear();
    }
}
```

`src/main/java/com/avatarbending/client/air/AirClientHandler.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.core.air.AirData;
import com.avatarbending.network.air.SSyncAirPacket;
import net.minecraft.client.Minecraft;

/** Applies SSyncAirPacket. Only reachable through the Dist.CLIENT gate in the packet. */
public final class AirClientHandler {
    private AirClientHandler() {}

    public static void applySync(SSyncAirPacket msg) {
        AirAppearanceCache.put(msg.entityId(),
                new AirAppearanceCache.Appearance(msg.tattooed(), msg.headStyle(), msg.gliding()));
        if (!msg.self()) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.getId() != msg.entityId()) return;
        AirData.of(player).ifPresent(d -> {
            d.state().setTattooed(msg.tattooed());
            d.state().setHeadStyle(msg.headStyle());
            d.state().setGliding(msg.gliding());
            d.state().restoreTierMask(msg.tierMask());
            d.state().setStrictVow(msg.strictVow());
            d.state().setTempleBarred(msg.templeBarred());
        });
    }
}
```

- [ ] **Step 5: Hook the shared files (append-only)**

In `src/main/java/com/avatarbending/AvatarBending.java`, replace:

```java
        com.avatarbending.client.vfx.VfxConfig.register();
    }
```

with:

```java
        com.avatarbending.client.vfx.VfxConfig.register();
        // Plan 4A (air) hooks - keep contiguous for merges.
        modBus.addListener(com.avatarbending.core.air.AirCapability::registerCapabilities);
    }
```

In `src/main/java/com/avatarbending/network/Net.java`, replace:

```java
        CHANNEL.registerMessage(id++, SPlayVfxPacket.class,
                SPlayVfxPacket::encode, SPlayVfxPacket::decode, SPlayVfxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
```

with:

```java
        CHANNEL.registerMessage(id++, SPlayVfxPacket.class,
                SPlayVfxPacket::encode, SPlayVfxPacket::decode, SPlayVfxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        // Plan 4A (air) - appended block, keep contiguous for merges. Both pinned
        // PLAY_TO_CLIENT: their handlers reach client-only classes (see SSyncBenderPacket).
        CHANNEL.registerMessage(id++, com.avatarbending.network.air.SSyncAirPacket.class,
                com.avatarbending.network.air.SSyncAirPacket::encode,
                com.avatarbending.network.air.SSyncAirPacket::decode,
                com.avatarbending.network.air.SSyncAirPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
```

(Registration ids shift for nothing already registered: the block is appended after the last
existing message. Client and server always share the jar, as the I-4 comment in `Net` notes.)

- [ ] **Step 6: Write the GameTest support and the failing GameTests**

`src/main/java/com/avatarbending/gametest/air/AirTestSupport.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.AirData;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Block;

import java.util.UUID;

/**
 * Shared GameTest helpers for Phase 4 air tests. The player recipe is ScrollAndEquipGameTests'
 * channel-less Connection player (see that class's javadoc): a real ServerPlayer with a real
 * ServerGamePacketListenerImpl whose Connection has no Netty channel, so every send is queued and
 * dropped instead of NPEing. It is never added to the level (FireFistsGameTests' javadoc explains
 * why), so world scans that look *for players* cannot find it; the handlers therefore expose
 * public static seams that take the player directly.
 */
public final class AirTestSupport {
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private AirTestSupport() {}

    public static void buildFloor(GameTestHelper helper, Block material) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, material);
            }
        }
    }

    public static ServerPlayer networkedPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "air-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        return player;
    }

    /** Networked player standing at a relative block position (feet at relY), facing yaw/pitch. */
    public static ServerPlayer placedPlayer(GameTestHelper helper, int relX, int relY, int relZ,
                                           float yaw, float pitch) {
        ServerPlayer player = networkedPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(relX, relY, relZ));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, pitch);
        player.setYHeadRot(yaw);
        return player;
    }

    public static BenderState makeAirBender(ServerPlayer player) {
        BenderState s = BenderData.of(player).resolve().orElseThrow().state();
        s.forceElement(Element.AIR);
        s.setTier(MasteryTier.MASTER);
        return s;
    }

    public static BenderState makeNonBender(ServerPlayer player) {
        BenderState s = BenderData.of(player).resolve().orElseThrow().state();
        s.forceElement(Element.NONE);
        return s;
    }

    public static AirData airData(ServerPlayer player) {
        return AirData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("AirData capability not attached"));
    }
}
```

`src/main/java/com/avatarbending/gametest/air/AirDataGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import com.avatarbending.network.air.SSyncAirPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirDataGameTests {

    private AirDataGameTests() {}

    private static AirState populated(AirState s) {
        s.setAttachment(33f);
        s.setKillScore(12f);
        s.setSecondsSinceLastKill(77);
        s.clearTier(0);
        s.clearTier(20);
        s.setTattooed(true);
        s.setHeadStyle(HeadStyle.FOREHEAD);
        s.setStrictVow(true);
        s.setTempleBarred(true);
        s.setGliding(true);
        return s;
    }

    @GameTest(template = "empty")
    public static void airStateSurvivesRealNbtRoundTrip(GameTestHelper helper) {
        ServerPlayer source = AirTestSupport.networkedPlayer(helper);
        ServerPlayer sink = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(source).state());

        CompoundTag tag = AirTestSupport.airData(source).serializeNBT();
        AirTestSupport.airData(sink).deserializeNBT(tag);
        AirState r = AirTestSupport.airData(sink).state();

        helper.assertTrue(Math.abs(r.getAttachment() - 33f) < 1e-4f, "attachment must survive NBT");
        helper.assertTrue(Math.abs(r.getKillScore() - 12f) < 1e-4f, "kill score must survive NBT");
        helper.assertTrue(r.getSecondsSinceLastKill() == 77, "kill window must survive NBT");
        helper.assertTrue(r.isTierCleared(20) && r.clearedTierCount() == 2, "tiers must survive NBT");
        helper.assertTrue(r.isTattooed(), "tattoos must survive NBT");
        helper.assertTrue(r.getHeadStyle() == HeadStyle.FOREHEAD, "head style must survive NBT");
        helper.assertTrue(r.isStrictVow() && r.isTempleBarred() && r.isGliding(), "flags must survive NBT");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airStateSurvivesDeathCloneButStopsGliding(GameTestHelper helper) {
        ServerPlayer original = AirTestSupport.networkedPlayer(helper);
        ServerPlayer respawned = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(original).state());

        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(respawned, original, true));

        AirState r = AirTestSupport.airData(respawned).state();
        helper.assertTrue(r.isTattooed() && r.clearedTierCount() == 2,
                "tattoos and tiers must survive death (they are the player's, not the body's)");
        helper.assertTrue(Math.abs(r.getAttachment() - 33f) < 1e-4f, "attachment must survive death");
        helper.assertFalse(r.isGliding(), "a dead airbender is not still gliding after respawn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dimensionCloneKeepsGlidingFlag(GameTestHelper helper) {
        ServerPlayer original = AirTestSupport.networkedPlayer(helper);
        ServerPlayer moved = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(original).state());

        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(moved, original, false));

        helper.assertTrue(AirTestSupport.airData(moved).state().isGliding(),
                "a non-death clone (end portal return) copies gliding unchanged");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void selfPacketRoundTripsEveryField(GameTestHelper helper) {
        AirState s = populated(new AirState());
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSyncAirPacket.encode(SSyncAirPacket.self(42, s), buf);
        SSyncAirPacket r = SSyncAirPacket.decode(buf);

        helper.assertTrue(r.entityId() == 42 && r.self(), "id and audience must round-trip");
        helper.assertTrue(r.tattooed() && r.headStyle() == HeadStyle.FOREHEAD && r.gliding(),
                "appearance must round-trip");
        helper.assertTrue(r.tierMask() == s.tierMask() && r.strictVow() && r.templeBarred(),
                "owner-only fields must round-trip on the self packet");
        helper.assertTrue(buf.readableBytes() == 0, "decode must consume exactly what encode wrote");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void appearancePacketCarriesNoOwnerOnlyFields(GameTestHelper helper) {
        AirState s = populated(new AirState());
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSyncAirPacket.encode(SSyncAirPacket.appearance(7, s), buf);
        SSyncAirPacket r = SSyncAirPacket.decode(buf);

        helper.assertFalse(r.self(), "tracker packet is not a self packet");
        helper.assertTrue(r.tattooed(), "trackers must see the tattoos (R-TATTOO)");
        helper.assertTrue(r.tierMask() == 0L && !r.strictVow() && !r.templeBarred(),
                "trackers must not learn another player's tiers, vow or temple bar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hostilePacketBytesAreClamped(GameTestHelper helper) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(9);
        buf.writeBoolean(true);   // self
        buf.writeBoolean(true);   // tattooed
        buf.writeByte(99);        // no such head style
        buf.writeBoolean(false);  // gliding
        buf.writeLong(-1L);       // all 64 bits set
        buf.writeBoolean(false);
        buf.writeBoolean(false);
        SSyncAirPacket r = SSyncAirPacket.decode(buf);

        helper.assertTrue(r.headStyle() == HeadStyle.NONE, "an out-of-range head style decodes to NONE");
        helper.assertTrue(r.tierMask() == AirState.ALL_TIERS_MASK, "tier bits above 35 are dropped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void syncOnNetworkedPlayerDoesNotThrow(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(player).state());
        com.avatarbending.core.air.AirCapability.sync(player); // must queue silently, not NPE
        helper.succeed();
    }
}
```

- [ ] **Step 7: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL (JUnit, including `ClientBoundaryTest`, passes).

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: the server log reports all required tests passed (the 7 new
`airdatagametests.*` tests plus every existing test) and the task exits 0.

- [ ] **Step 8: Prove the tests can fail**

(a) In `AirCapability.clone`, delete `if (event.isWasDeath()) fresh.state().setGliding(false);`.
Run `runGameTestServer`. Expected: `airstatesurvivesdeathclonebutstopsgliding` FAILS. Restore.
(b) In `AirCapability.clone`, delete `fresh.deserializeNBT(old.serializeNBT());` (keep the braces
valid). Expected: both clone tests FAIL. Restore.
(c) In `SSyncAirPacket.decode`, change `buf.readLong() & AirState.ALL_TIERS_MASK` to
`buf.readLong()`. Expected: `hostilepacketbytesareclamped` FAILS. Restore.
(d) In `SSyncAirPacket.appearance`, pass `s.tierMask()` instead of `0L`. Expected:
`appearancepacketcarriesnoowneronlyfields` FAILS. Restore. Re-run: all PASS.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/AirData.java src/main/java/com/avatarbending/core/air/AirCapability.java src/main/java/com/avatarbending/core/air/AirBenders.java src/main/java/com/avatarbending/network/air/SSyncAirPacket.java src/main/java/com/avatarbending/client/air/AirAppearanceCache.java src/main/java/com/avatarbending/client/air/AirClientHandler.java src/main/java/com/avatarbending/gametest/air/AirTestSupport.java src/main/java/com/avatarbending/gametest/air/AirDataGameTests.java src/main/java/com/avatarbending/AvatarBending.java src/main/java/com/avatarbending/network/Net.java
git commit -m "feat(air): AirData capability with clone survival and owner/tracker sync packet

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 3: Spiritual awareness — `AttachmentModel`, `SpiritualAwareness`, `MeditationTracker`

"The element's defining mechanic" (Air spec line 97). Ruling R-SPIRIT: a hidden attachment score
drives an **unreliability band** — regen cut, cooldown stretch, charged-ability misfire chance —
never a hard block; killing costs, never prevented (line 455: "nothing stops the player killing").
Canon inputs and their lines:

| Input | Direction | Spec |
|---|---|---|
| valuables carried | rises | line 97 "hoarded valuables carried" |
| valuables stored nearby | rises | line 97 "and stored nearby" |
| kills | rises **sharply** | line 97, line 450 |
| eating meat (not starving / not gifted / unless strict vow) | rises | lines 422-429 |
| meditation | falls | line 97 "Cleared by meditating" |
| giving goods away | falls | line 97, line 453 |
| time | falls | line 97 "and time" |
| sustained killing -> temple-barred; restored by meditation, giving, time | | lines 451-453 |

Outputs: `SpiritualAwareness.band(...)` and its sampling functions (consumed by Plan 4B's ability
casting — **not wired here**), and `canFlyUnassisted(...)` (R-FLIGHT: no valuables carried or
stored, no kill inside the window, all 36 tiers; line 507-509).

"Meditation" is defined here (the spec does not): **sneaking, not moving horizontally, and not
having attacked anything in the last 5 seconds, sustained for 5 seconds**. DEVIATION (definition
of an undefined canon state): the Air Nomad seated posture is not a Minecraft pose; sneaking is the
nearest stationary, deliberate one.

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/AttachmentModel.java`
- Create: `src/main/java/com/avatarbending/core/air/SpiritualAwareness.java`
- Create: `src/main/java/com/avatarbending/core/air/MeditationTracker.java`
- Test: `src/test/java/com/avatarbending/core/air/AttachmentModelTest.java`
- Test: `src/test/java/com/avatarbending/core/air/SpiritualAwarenessTest.java`
- Test: `src/test/java/com/avatarbending/core/air/MeditationTrackerTest.java`

**Interfaces:**
- Consumes: Task 1 `AirState`.
- Produces:
  - `AttachmentModel.KillKind { PERSON, ANIMAL, MONSTER }`; constants listed in the code;
    `static float hoardGainPerSecond(int carriedUnits, int storedUnits)`,
    `static float clampResistance(float)`,
    `static void tickSecond(AirState, int carriedUnits, int storedUnits, boolean meditating, float resistance)`,
    `static float killCost(KillKind)`, `static void onKill(AirState, KillKind)`,
    `static boolean meatIsExempt(boolean strictVow, int foodLevelBeforeEating, boolean gifted)`,
    `static boolean onAteMeat(AirState, int foodLevelBeforeEating, boolean gifted, float resistance)`,
    `static void onGave(AirState, int units)`, `static boolean updateTempleBar(AirState)`.
  - `SpiritualAwareness.Band(float regenMin, float regenMax, float cooldownMin, float cooldownMax, float misfireChance)`;
    `static float severity(float attachment)`, `static Band band(float attachment)`,
    `static float regenMultiplier(float attachment, float roll)`,
    `static float cooldownMultiplier(float attachment, float roll)`,
    `static boolean misfires(float attachment, float charge, float roll)`,
    `static boolean canFlyUnassisted(int carriedUnits, int storedUnits, int secondsSinceLastKill, int clearedTiers)`,
    `static boolean canFlyUnassisted(AirState, int carriedUnits, int storedUnits)`;
    constant `FLIGHT_KILL_WINDOW_SECONDS = 3600`.
  - `MeditationTracker`: `SETTLE_TICKS = 100`, `ATTACK_GRACE_TICKS = 100`,
    `void tick(boolean sneaking, double x, double z, boolean attackedRecently)`,
    `boolean isMeditating()`, `int stillTicks()`, `void reset()`.

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/air/AttachmentModelTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.AttachmentModel.*;
import static org.junit.jupiter.api.Assertions.*;

class AttachmentModelTest {

    @Test
    void carryingValuablesRaisesAttachmentOverTime() {
        AirState s = new AirState();
        for (int i = 0; i < 60; i++) tickSecond(s, 64, 0, false, 0f);
        assertTrue(s.getAttachment() > 50f, "a full stack of diamonds for a minute must weigh heavily");
    }

    @Test
    void storedValuablesWeighHalfAsMuchAsCarried() {
        assertEquals(hoardGainPerSecond(10, 0) / 2f, hoardGainPerSecond(0, 10), 1e-6f);
    }

    @Test
    void hoardGainIsCapped() {
        assertEquals(HOARD_GAIN_CAP_PER_SECOND, hoardGainPerSecond(100_000, 100_000), 1e-6f);
        assertEquals(0f, hoardGainPerSecond(-5, -5), 1e-6f);
    }

    @Test
    void timeAloneLetsAttachmentDecay() {
        AirState s = new AirState();
        s.setAttachment(10f);
        tickSecond(s, 0, 0, false, 0f);
        assertEquals(10f - DECAY_PER_SECOND, s.getAttachment(), 1e-5f);
    }

    @Test
    void meditationClearsFarFasterThanTime() {
        AirState idle = new AirState();
        AirState meditating = new AirState();
        idle.setAttachment(50f);
        meditating.setAttachment(50f);
        for (int i = 0; i < 20; i++) {
            tickSecond(idle, 0, 0, false, 0f);
            tickSecond(meditating, 0, 0, true, 0f);
        }
        assertTrue(meditating.getAttachment() < idle.getAttachment() - 5f);
    }

    @Test
    void resistanceScalesHoardGainAndIsCappedBelowOne() {
        AirState plain = new AirState();
        AirState robed = new AirState();
        tickSecond(plain, 64, 0, false, 0f);
        tickSecond(robed, 64, 0, false, 0.5f);
        assertTrue(robed.getAttachment() < plain.getAttachment());
        assertEquals(MAX_RESISTANCE, clampResistance(5f), 1e-6f);
        assertEquals(0f, clampResistance(Float.NaN), 1e-6f);
    }

    @Test
    void killingRaisesAttachmentSharplyAndResetsTheKillWindow() {
        AirState s = new AirState();
        onKill(s, KillKind.PERSON);
        assertEquals(PERSON_KILL_COST, s.getAttachment(), 1e-5f);
        assertEquals(0, s.getSecondsSinceLastKill());
        assertTrue(killCost(KillKind.PERSON) > killCost(KillKind.ANIMAL));
        assertTrue(killCost(KillKind.ANIMAL) > killCost(KillKind.MONSTER));
        assertTrue(killCost(KillKind.MONSTER) > 0f, "pacifism costs even against monsters (line 450)");
    }

    @Test
    void killWindowCountsUpEachSecond() {
        AirState s = new AirState();
        onKill(s, KillKind.MONSTER);
        tickSecond(s, 0, 0, false, 0f);
        tickSecond(s, 0, 0, false, 0f);
        assertEquals(2, s.getSecondsSinceLastKill());
    }

    @Test
    void sustainedKillingBarsFromTheTemplesAndRestorationHasHysteresis() {
        AirState s = new AirState();
        onKill(s, KillKind.PERSON);
        onKill(s, KillKind.PERSON);
        assertFalse(s.isTempleBarred(), "two kills (50) are under the bar (60)");
        onKill(s, KillKind.PERSON);
        assertTrue(s.isTempleBarred(), "three person kills (75) cross the bar");

        s.setKillScore(TEMPLE_RESTORE_THRESHOLD + 1f);
        assertFalse(updateTempleBar(s));
        assertTrue(s.isTempleBarred(), "between the thresholds the bar holds");

        onGave(s, 10); // 10 units * 0.5 kill-score relief
        assertFalse(s.isTempleBarred(), "giving goods away restores temple access (line 453)");
    }

    @Test
    void meditationAndTimeAlsoLowerTheKillScore() {
        AirState s = new AirState();
        s.setKillScore(30f);
        tickSecond(s, 0, 0, true, 0f);
        assertEquals(30f - KILL_SCORE_DECAY_PER_SECOND - KILL_SCORE_MEDITATION_RELIEF_PER_SECOND,
                s.getKillScore(), 1e-5f);
    }

    @Test
    void meatExemptionsFollowTheWesternTempleRule() {
        assertTrue(meatIsExempt(false, STARVING_FOOD_LEVEL, false), "starving (<=6) is exempt");
        assertFalse(meatIsExempt(false, STARVING_FOOD_LEVEL + 1, false));
        assertTrue(meatIsExempt(false, 20, true), "food shared by another nation is exempt");
        assertFalse(meatIsExempt(true, 0, true), "the strict vow removes both exemptions");
    }

    @Test
    void eatingMeatCostsOnlyWhenNotExempt() {
        AirState s = new AirState();
        assertTrue(onAteMeat(s, 20, false, 0f));
        assertEquals(MEAT_COST, s.getAttachment(), 1e-5f);
        assertFalse(onAteMeat(s, 2, false, 0f));
        assertEquals(MEAT_COST, s.getAttachment(), 1e-5f);
        s.setStrictVow(true);
        assertTrue(onAteMeat(s, 2, true, 0f));
        assertEquals(2f * MEAT_COST, s.getAttachment(), 1e-5f);
    }

    @Test
    void givingValuablesAwayRelievesAttachment() {
        AirState s = new AirState();
        s.setAttachment(50f);
        onGave(s, 5);
        assertEquals(50f - 5 * GIVE_RELIEF_PER_UNIT, s.getAttachment(), 1e-5f);
        onGave(s, 0);
        onGave(s, -3);
        assertEquals(50f - 5 * GIVE_RELIEF_PER_UNIT, s.getAttachment(), 1e-5f, "non-gifts change nothing");
    }
}
```

`src/test/java/com/avatarbending/core/air/SpiritualAwarenessTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.SpiritualAwareness.*;
import static org.junit.jupiter.api.Assertions.*;

class SpiritualAwarenessTest {

    @Test
    void calmAttachmentIsAPerfectlyReliableAirbender() {
        Band b = band(CALM_BELOW);
        assertEquals(1f, b.regenMin(), 1e-6f);
        assertEquals(1f, b.regenMax(), 1e-6f);
        assertEquals(1f, b.cooldownMin(), 1e-6f);
        assertEquals(1f, b.cooldownMax(), 1e-6f);
        assertEquals(0f, b.misfireChance(), 1e-6f);
    }

    @Test
    void highAttachmentWidensTheBandRatherThanApplyingAFlatNerf() {
        Band b = band(100f);
        assertTrue(b.regenMax() - b.regenMin() > 0.3f, "'weakened and unreliable': a wide regen band");
        assertTrue(b.cooldownMax() - b.cooldownMin() > 0.5f, "a wide cooldown band");
        assertTrue(b.misfireChance() > 0.4f);
        assertTrue(b.regenMin() > 0f, "never zero: attachment weakens, it never locks away the element");
    }

    @Test
    void theBandWorsensMonotonicallyWithAttachment() {
        float prevRegen = 2f, prevCd = 0f, prevMisfire = -1f;
        for (int a = 0; a <= 100; a += 10) {
            Band b = band(a);
            assertTrue(b.regenMin() <= prevRegen);
            assertTrue(b.cooldownMax() >= prevCd);
            assertTrue(b.misfireChance() >= prevMisfire);
            prevRegen = b.regenMin();
            prevCd = b.cooldownMax();
            prevMisfire = b.misfireChance();
        }
    }

    @Test
    void samplingSpansTheBandAndSanitisesRolls() {
        Band b = band(80f);
        assertEquals(b.regenMin(), regenMultiplier(80f, 0f), 1e-6f);
        assertEquals(b.regenMax(), regenMultiplier(80f, 1f), 1e-6f);
        assertEquals(b.cooldownMin(), cooldownMultiplier(80f, Float.NaN), 1e-6f);
        assertEquals(b.cooldownMax(), cooldownMultiplier(80f, 7f), 1e-6f);
    }

    @Test
    void onlyChargedAbilitiesMisfireAndChargeScalesTheChance() {
        assertFalse(misfires(100f, 0f, 0f), "an uncharged cast never misfires");
        assertFalse(misfires(100f, Float.NaN, 0f));
        assertTrue(misfires(100f, 1f, 0.01f));
        float chance = band(100f).misfireChance();
        assertFalse(misfires(100f, 0.5f, chance * 0.6f), "half charge halves the chance");
        assertTrue(misfires(100f, 0.5f, chance * 0.4f));
        assertFalse(misfires(0f, 1f, 0f), "a calm bender never misfires");
    }

    @Test
    void unassistedFlightNeedsZeroAttachmentInEveryCanonSense() {
        assertTrue(canFlyUnassisted(0, 0, FLIGHT_KILL_WINDOW_SECONDS, AirState.TIER_COUNT));
        assertFalse(canFlyUnassisted(1, 0, FLIGHT_KILL_WINDOW_SECONDS, 36), "one valuable carried switches it off");
        assertFalse(canFlyUnassisted(0, 1, FLIGHT_KILL_WINDOW_SECONDS, 36), "one valuable stored switches it off");
        assertFalse(canFlyUnassisted(0, 0, FLIGHT_KILL_WINDOW_SECONDS - 1, 36), "a kill inside the window");
        assertFalse(canFlyUnassisted(0, 0, FLIGHT_KILL_WINDOW_SECONDS, 35), "all thirty-six tiers");
    }

    @Test
    void flightPredicateReadsTheStateOverload() {
        AirState s = new AirState();
        s.setClearedTierCount(36);
        assertTrue(canFlyUnassisted(s, 0, 0), "a never-killed state reads as outside the window");
        AttachmentModel.onKill(s, AttachmentModel.KillKind.MONSTER);
        assertFalse(canFlyUnassisted(s, 0, 0));
    }
}
```

`src/test/java/com/avatarbending/core/air/MeditationTrackerTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MeditationTrackerTest {

    private static void still(MeditationTracker t, int ticks) {
        for (int i = 0; i < ticks; i++) t.tick(true, 10.0, 20.0, false);
    }

    @Test
    void sneakingStillForFiveSecondsIsMeditation() {
        MeditationTracker t = new MeditationTracker();
        still(t, MeditationTracker.SETTLE_TICKS);   // first tick only sets the reference position
        assertFalse(t.isMeditating());
        still(t, 1);
        assertTrue(t.isMeditating());
    }

    @Test
    void movingBreaksMeditation() {
        MeditationTracker t = new MeditationTracker();
        still(t, MeditationTracker.SETTLE_TICKS + 5);
        t.tick(true, 10.5, 20.0, false);
        assertFalse(t.isMeditating());
        assertEquals(0, t.stillTicks());
    }

    @Test
    void standingUpOrFightingBreaksMeditation() {
        MeditationTracker t = new MeditationTracker();
        still(t, MeditationTracker.SETTLE_TICKS + 5);
        t.tick(false, 10.0, 20.0, false);
        assertFalse(t.isMeditating(), "not sneaking");
        still(t, MeditationTracker.SETTLE_TICKS + 5);
        t.tick(true, 10.0, 20.0, true);
        assertFalse(t.isMeditating(), "attacked something recently");
    }

    @Test
    void resetForgetsPosition() {
        MeditationTracker t = new MeditationTracker();
        still(t, MeditationTracker.SETTLE_TICKS + 5);
        t.reset();
        assertEquals(0, t.stillTicks());
        assertFalse(t.isMeditating());
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.*" --console=plain`
Expected: compilation FAILS — the three classes do not exist.

- [ ] **Step 3: Implement `AttachmentModel`**

`src/main/java/com/avatarbending/core/air/AttachmentModel.java`:

```java
package com.avatarbending.core.air;

/**
 * Spiritual awareness state transitions (Air spec line 97, lines 422-456; ruling R-SPIRIT).
 * Pure. Valuables are counted in "units": one gem or ingot = 1, one storage block = 9.
 * Every number below is CONSTANT: balance, not canon.
 */
public final class AttachmentModel {
    public enum KillKind { PERSON, ANIMAL, MONSTER }

    // Hoarding (line 97: "hoarded valuables carried and stored nearby")
    public static final float CARRY_GAIN_PER_UNIT_SECOND = 0.02f;
    public static final float STORE_GAIN_PER_UNIT_SECOND = 0.01f;
    public static final float HOARD_GAIN_CAP_PER_SECOND = 1.0f;

    // Relief (line 97: "Cleared by meditating, giving goods away, and time")
    public static final float DECAY_PER_SECOND = 0.02f;
    public static final float MEDITATION_RELIEF_PER_SECOND = 0.5f;
    public static final float GIVE_RELIEF_PER_UNIT = 2.0f;

    // Kills (line 450: "Killing raises attachment sharply")
    public static final float PERSON_KILL_COST = 25f;
    public static final float ANIMAL_KILL_COST = 10f;
    public static final float MONSTER_KILL_COST = 5f;

    // Temple bar (line 451: "Sustained killing gets the player barred from the temples")
    public static final float KILL_SCORE_DECAY_PER_SECOND = 0.005f;
    public static final float KILL_SCORE_MEDITATION_RELIEF_PER_SECOND = 0.05f;
    public static final float KILL_SCORE_GIVE_RELIEF_PER_UNIT = 0.5f;
    public static final float TEMPLE_BAR_THRESHOLD = 60f;
    public static final float TEMPLE_RESTORE_THRESHOLD = 20f;

    // Vegetarianism (lines 422-429)
    public static final float MEAT_COST = 4f;
    /** Vanilla stops sprinting at food 6; the canon "extreme hunger" exemption uses the same line. */
    public static final int STARVING_FOOD_LEVEL = 6;

    public static final float MAX_RESISTANCE = 0.9f;

    private AttachmentModel() {}

    public static float hoardGainPerSecond(int carriedUnits, int storedUnits) {
        float raw = Math.max(0, carriedUnits) * CARRY_GAIN_PER_UNIT_SECOND
                + Math.max(0, storedUnits) * STORE_GAIN_PER_UNIT_SECOND;
        return Math.min(HOARD_GAIN_CAP_PER_SECOND, raw);
    }

    public static float clampResistance(float resistance) {
        if (!Float.isFinite(resistance)) return 0f;
        return Math.max(0f, Math.min(MAX_RESISTANCE, resistance));
    }

    /** One second of the passive's clock: hoarding raises, time and meditation lower. */
    public static void tickSecond(AirState s, int carriedUnits, int storedUnits, boolean meditating,
                                  float resistance) {
        float gain = hoardGainPerSecond(carriedUnits, storedUnits) * (1f - clampResistance(resistance));
        float relief = DECAY_PER_SECOND + (meditating ? MEDITATION_RELIEF_PER_SECOND : 0f);
        s.setAttachment(s.getAttachment() + gain - relief);

        float killRelief = KILL_SCORE_DECAY_PER_SECOND
                + (meditating ? KILL_SCORE_MEDITATION_RELIEF_PER_SECOND : 0f);
        s.setKillScore(s.getKillScore() - killRelief);
        s.setSecondsSinceLastKill(s.getSecondsSinceLastKill() + 1);
        updateTempleBar(s);
    }

    public static float killCost(KillKind kind) {
        return switch (kind) {
            case PERSON -> PERSON_KILL_COST;
            case ANIMAL -> ANIMAL_KILL_COST;
            case MONSTER -> MONSTER_KILL_COST;
        };
    }

    /** Kills ignore clothing/necklace resistance: nothing excuses a kill. */
    public static void onKill(AirState s, KillKind kind) {
        float cost = killCost(kind);
        s.setAttachment(s.getAttachment() + cost);
        s.setKillScore(s.getKillScore() + cost);
        s.setSecondsSinceLastKill(0);
        updateTempleBar(s);
    }

    /** Western Air Temple rule (lines 425-429); the strict vow removes both exemptions. */
    public static boolean meatIsExempt(boolean strictVow, int foodLevelBeforeEating, boolean gifted) {
        if (strictVow) return false;
        return foodLevelBeforeEating <= STARVING_FOOD_LEVEL || gifted;
    }

    /** @return true when the meat cost was applied. */
    public static boolean onAteMeat(AirState s, int foodLevelBeforeEating, boolean gifted,
                                    float resistance) {
        if (meatIsExempt(s.isStrictVow(), foodLevelBeforeEating, gifted)) return false;
        s.setAttachment(s.getAttachment() + MEAT_COST * (1f - clampResistance(resistance)));
        return true;
    }

    public static void onGave(AirState s, int units) {
        if (units <= 0) return;
        s.setAttachment(s.getAttachment() - units * GIVE_RELIEF_PER_UNIT);
        s.setKillScore(s.getKillScore() - units * KILL_SCORE_GIVE_RELIEF_PER_UNIT);
        updateTempleBar(s);
    }

    /** Bar at >= 60, lift at <= 20 (hysteresis). @return true when the flag changed. */
    public static boolean updateTempleBar(AirState s) {
        boolean before = s.isTempleBarred();
        if (!before && s.getKillScore() >= TEMPLE_BAR_THRESHOLD) s.setTempleBarred(true);
        else if (before && s.getKillScore() <= TEMPLE_RESTORE_THRESHOLD) s.setTempleBarred(false);
        return before != s.isTempleBarred();
    }
}
```

- [ ] **Step 4: Implement `SpiritualAwareness`**

`src/main/java/com/avatarbending/core/air/SpiritualAwareness.java`:

```java
package com.avatarbending.core.air;

/**
 * Outputs of the attachment score (R-SPIRIT, R-FLIGHT). Pure. Plan 4B calls these from ability
 * casting and chi regen with a random roll in [0,1); nothing in Plan 4A wires them in.
 *
 * <p>"Weakened and unreliable" (Air spec line 97) is modelled as a band, not a flat factor: the
 * worse the attachment, the wider the spread between a good cast and a bad one.
 */
public final class SpiritualAwareness {
    public record Band(float regenMin, float regenMax, float cooldownMin, float cooldownMax,
                       float misfireChance) {}

    /** CONSTANT: below this, an airbender is perfectly reliable. */
    public static final float CALM_BELOW = 20f;
    public static final float WORST_REGEN_MIN = 0.3f;
    public static final float WORST_REGEN_MAX = 0.7f;
    public static final float WORST_COOLDOWN_MIN = 1.2f;
    public static final float WORST_COOLDOWN_MAX = 2.0f;
    public static final float WORST_MISFIRE = 0.45f;
    /** R-FLIGHT "no kills for a long window": three in-game days (3 x 24000 ticks / 20). */
    public static final int FLIGHT_KILL_WINDOW_SECONDS = 3600;

    private SpiritualAwareness() {}

    public static float severity(float attachment) {
        if (!Float.isFinite(attachment)) return 0f;
        float t = (attachment - CALM_BELOW) / (AirState.MAX_ATTACHMENT - CALM_BELOW);
        return Math.max(0f, Math.min(1f, t));
    }

    public static Band band(float attachment) {
        float t = severity(attachment);
        return new Band(lerp(1f, WORST_REGEN_MIN, t), lerp(1f, WORST_REGEN_MAX, t),
                lerp(1f, WORST_COOLDOWN_MIN, t), lerp(1f, WORST_COOLDOWN_MAX, t),
                WORST_MISFIRE * t);
    }

    public static float regenMultiplier(float attachment, float roll) {
        Band b = band(attachment);
        return lerp(b.regenMin(), b.regenMax(), clamp01(roll));
    }

    public static float cooldownMultiplier(float attachment, float roll) {
        Band b = band(attachment);
        return lerp(b.cooldownMin(), b.cooldownMax(), clamp01(roll));
    }

    /** Only charged casts misfire (line 97: "makes charged abilities misfire"). */
    public static boolean misfires(float attachment, float charge, float roll) {
        if (!(charge > 0f)) return false;
        float c = Math.min(1f, charge);
        return clamp01(roll) < band(attachment).misfireChance() * c;
    }

    /** R-FLIGHT, Air spec lines 507-509. Switches off the instant one valuable is carried or stored. */
    public static boolean canFlyUnassisted(int carriedUnits, int storedUnits,
                                           int secondsSinceLastKill, int clearedTiers) {
        return carriedUnits == 0 && storedUnits == 0
                && secondsSinceLastKill >= FLIGHT_KILL_WINDOW_SECONDS
                && clearedTiers >= AirState.TIER_COUNT;
    }

    public static boolean canFlyUnassisted(AirState s, int carriedUnits, int storedUnits) {
        return canFlyUnassisted(carriedUnits, storedUnits, s.getSecondsSinceLastKill(),
                s.clearedTierCount());
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static float clamp01(float v) {
        if (!Float.isFinite(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
```

- [ ] **Step 5: Implement `MeditationTracker`**

`src/main/java/com/avatarbending/core/air/MeditationTracker.java`:

```java
package com.avatarbending.core.air;

/**
 * DEVIATION (definition): meditation = sneaking, horizontally stationary, and no attack in the
 * last {@link #ATTACK_GRACE_TICKS}, sustained for {@link #SETTLE_TICKS}. Pure; one per player
 * session, owned by AirData.
 */
public final class MeditationTracker {
    public static final int SETTLE_TICKS = 100;        // 5 s
    public static final int ATTACK_GRACE_TICKS = 100;  // 5 s
    public static final double STILL_EPSILON = 0.01;   // blocks per tick

    private int stillTicks;
    private double lastX = Double.NaN;
    private double lastZ = Double.NaN;

    public void tick(boolean sneaking, double x, double z, boolean attackedRecently) {
        boolean stationary = !Double.isNaN(lastX)
                && Math.abs(x - lastX) < STILL_EPSILON && Math.abs(z - lastZ) < STILL_EPSILON;
        lastX = x;
        lastZ = z;
        if (sneaking && stationary && !attackedRecently) {
            if (stillTicks < Integer.MAX_VALUE) stillTicks++;
        } else {
            stillTicks = 0;
        }
    }

    public boolean isMeditating() { return stillTicks >= SETTLE_TICKS; }
    public int stillTicks() { return stillTicks; }

    public void reset() {
        stillTicks = 0;
        lastX = Double.NaN;
        lastZ = Double.NaN;
    }
}
```

- [ ] **Step 6: Run the tests to verify they pass**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.*" --console=plain`
Expected: PASS (13 + 7 + 4 new tests, plus Task 1's 14).

- [ ] **Step 7: Prove the tests can fail**

(a) In `AttachmentModel.updateTempleBar`, change `>= TEMPLE_BAR_THRESHOLD` to `> 1000f`. Expected:
`sustainedKillingBarsFromTheTemplesAndRestorationHasHysteresis` FAILS. Restore.
(b) In `AttachmentModel.meatIsExempt`, delete `if (strictVow) return false;`. Expected:
`meatExemptionsFollowTheWesternTempleRule` and `eatingMeatCostsOnlyWhenNotExempt` FAIL. Restore.
(c) In `SpiritualAwareness.misfires`, delete `if (!(charge > 0f)) return false;`. Expected:
`onlyChargedAbilitiesMisfireAndChargeScalesTheChance` FAILS. Restore.
(d) In `SpiritualAwareness.canFlyUnassisted(int,int,int,int)`, delete `storedUnits == 0 &&`.
Expected: `unassistedFlightNeedsZeroAttachmentInEveryCanonSense` FAILS. Restore.
(e) In `MeditationTracker.tick`, delete `&& !attackedRecently`. Expected:
`standingUpOrFightingBreaksMeditation` FAILS. Restore. Re-run: all PASS.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/AttachmentModel.java src/main/java/com/avatarbending/core/air/SpiritualAwareness.java src/main/java/com/avatarbending/core/air/MeditationTracker.java src/test/java/com/avatarbending/core/air/AttachmentModelTest.java src/test/java/com/avatarbending/core/air/SpiritualAwarenessTest.java src/test/java/com/avatarbending/core/air/MeditationTrackerTest.java
git commit -m "feat(air): attachment model, unreliability band and meditation tracker

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 4: Air chi conditions — `AirSeason`, `AirChiConditions`, `AirChiSampler` (built, not wired)

Air spec §1 "Chi conditions" (lines 33-48) and master spec 5.1:

| | Condition | Spec |
|---|---|---|
| Stronger | open sky above the player | line 37 |
| Stronger | altitude | line 37 |
| Stronger | **autumn** | line 37, line 104 |
| Stronger | high wind (rain / thunder stand in) | line 37 ("Aang's bending was enhanced by the windy environment") |
| Weaker | fully enclosed spaces | line 38 |
| Weaker | deep underground | line 38 |
| Negated | **nothing** — never zero | lines 39-48; "Element found in abundance" passive, line 96 |

"Highest floor and the lowest ceiling of the four" (line 45): `FLOOR = 0.5`, `CEILING = 1.5`.
The existing `ChiPool` javadoc names water's full-moon multiplier as 2.0, so 1.5 is below it;
fire's noon peak lands in Plan 1D and must also stay above 1.5 (flagged in the self-review for the
4B merge).

Ruling R-SEASON: no season system exists; autumn is derived from the world day count, 4 seasons
x 8 days. Ruling R-CHIWIRE: **nothing here touches `BenderCapability`**. Plan 4B adds one
`else if (AIR)` branch to Plan 1D's chi line calling `AirChiSampler.multiplier(player)`.
DEVIATION: "high wind" uses rain/thunder because Minecraft has no wind; only counts under open sky.

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/AirSeason.java`
- Create: `src/main/java/com/avatarbending/core/air/AirChiConditions.java`
- Create: `src/main/java/com/avatarbending/core/air/AirChiSampler.java`
- Test: `src/test/java/com/avatarbending/core/air/AirSeasonTest.java`
- Test: `src/test/java/com/avatarbending/core/air/AirChiConditionsTest.java`
- Create: `src/main/java/com/avatarbending/gametest/air/AirChiGameTests.java`

**Interfaces:**
- Consumes: Task 2 `AirTestSupport`.
- Produces:
  - `AirSeason.Season { SPRING, SUMMER, AUTUMN, WINTER }`, `AirSeason.DAYS_PER_SEASON = 8`,
    `static Season of(long dayCount)`, `static boolean isAutumn(long dayCount)`.
  - `AirChiConditions.Inputs(boolean openSky, double blocksAboveSeaLevel, boolean autumn,
    int windLevel, boolean enclosed, double blocksBelowSeaLevel)`; constants `FLOOR`, `CEILING`
    and the bonuses/factors; `static float multiplier(Inputs)`.
  - `AirChiSampler.static AirChiConditions.Inputs sample(Player)`,
    `static float multiplier(Player)` — **the call Plan 4B wires into chi regen**.

- [ ] **Step 1: Write the failing JUnit tests**

`src/test/java/com/avatarbending/core/air/AirSeasonTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirSeasonTest {
    @Test
    void seasonsRunEightDaysEachStartingWithSpring() {
        assertEquals(AirSeason.Season.SPRING, AirSeason.of(0));
        assertEquals(AirSeason.Season.SPRING, AirSeason.of(7));
        assertEquals(AirSeason.Season.SUMMER, AirSeason.of(8));
        assertEquals(AirSeason.Season.AUTUMN, AirSeason.of(16));
        assertEquals(AirSeason.Season.AUTUMN, AirSeason.of(23));
        assertEquals(AirSeason.Season.WINTER, AirSeason.of(24));
        assertEquals(AirSeason.Season.SPRING, AirSeason.of(32), "the year wraps");
    }

    @Test
    void autumnRecursEveryYearAndNegativeDaysDoNotCrash() {
        assertTrue(AirSeason.isAutumn(16 + 32 * 100));
        assertFalse(AirSeason.isAutumn(15));
        assertDoesNotThrow(() -> AirSeason.of(-1));
        assertEquals(AirSeason.Season.WINTER, AirSeason.of(-1), "floorMod: day -1 is the last day of winter");
    }
}
```

`src/test/java/com/avatarbending/core/air/AirChiConditionsTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.AirChiConditions.*;
import static org.junit.jupiter.api.Assertions.*;

class AirChiConditionsTest {

    private static Inputs plain() { return new Inputs(false, 0, false, 0, false, 0); }

    @Test
    void ordinaryGroundIsTheBaseline() {
        assertEquals(1f, multiplier(plain()), 1e-6f);
    }

    @Test
    void everyStrongerConditionRaisesChi() {
        assertTrue(multiplier(new Inputs(true, 0, false, 0, false, 0)) > 1f, "open sky");
        assertTrue(multiplier(new Inputs(false, 60, false, 0, false, 0)) > 1f, "altitude");
        assertTrue(multiplier(new Inputs(false, 0, true, 0, false, 0)) > 1f, "autumn");
        assertTrue(multiplier(new Inputs(false, 0, false, 1, false, 0)) > 1f, "rain wind");
        assertTrue(multiplier(new Inputs(false, 0, false, 2, false, 0))
                > multiplier(new Inputs(false, 0, false, 1, false, 0)), "thunder beats rain");
    }

    @Test
    void everyWeakerConditionLowersChiButNeverToZero() {
        float enclosed = multiplier(new Inputs(false, 0, false, 0, true, 0));
        float deep = multiplier(new Inputs(false, 0, false, 0, true, 64));
        assertTrue(enclosed < 1f);
        assertTrue(deep < enclosed, "deep underground stacks on enclosure");
        assertTrue(deep >= FLOOR, "sealed in a room only reduces it (line 96)");
    }

    @Test
    void nothingNegatesAir() {
        for (boolean sky : new boolean[]{true, false})
            for (boolean autumn : new boolean[]{true, false})
                for (boolean enclosed : new boolean[]{true, false})
                    for (int wind = -3; wind <= 5; wind++)
                        for (double alt : new double[]{-500, 0, 500, Double.NaN})
                            assertTrue(multiplier(new Inputs(sky, alt, autumn, wind, enclosed, -alt)) >= FLOOR);
    }

    @Test
    void theCeilingIsLowAndReachableOnlyWithEverything() {
        float best = multiplier(new Inputs(true, 500, true, 2, false, 0));
        assertEquals(CEILING, best, 1e-6f, "everything together is clamped at the ceiling");
        assertTrue(CEILING < 2.0f, "lower than water's full moon (ChiPool javadoc: 2.0)");
        assertTrue(FLOOR > 0f);
    }

    @Test
    void altitudeBonusSaturates() {
        float mid = multiplier(new Inputs(false, ALTITUDE_FULL_AT / 2, false, 0, false, 0));
        float full = multiplier(new Inputs(false, ALTITUDE_FULL_AT, false, 0, false, 0));
        float beyond = multiplier(new Inputs(false, ALTITUDE_FULL_AT * 4, false, 0, false, 0));
        assertTrue(mid < full);
        assertEquals(full, beyond, 1e-6f);
    }

    @Test
    void depthOnlyCountsWithoutSky() {
        assertEquals(multiplier(new Inputs(true, 0, false, 0, false, 0)),
                multiplier(new Inputs(true, 0, false, 0, false, 64)), 1e-6f,
                "a ravine floor open to the sky is not 'deep underground'");
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.*" --console=plain`
Expected: compilation FAILS.

- [ ] **Step 3: Implement the pure classes**

`src/main/java/com/avatarbending/core/air/AirSeason.java`:

```java
package com.avatarbending.core.air;

/**
 * Ruling R-SEASON: no season system exists, so the season is derived from the world day count,
 * four seasons of eight days. Flagged for Phase 5 to replace with a shared season source. Pure.
 */
public final class AirSeason {
    public enum Season { SPRING, SUMMER, AUTUMN, WINTER }

    public static final int DAYS_PER_SEASON = 8;
    public static final int DAYS_PER_YEAR = DAYS_PER_SEASON * 4;

    private AirSeason() {}

    public static Season of(long dayCount) {
        int dayOfYear = (int) Math.floorMod(dayCount, (long) DAYS_PER_YEAR);
        return Season.values()[dayOfYear / DAYS_PER_SEASON];
    }

    /** Air spec line 104: "airbenders increase in power during autumn". */
    public static boolean isAutumn(long dayCount) {
        return of(dayCount) == Season.AUTUMN;
    }
}
```

`src/main/java/com/avatarbending/core/air/AirChiConditions.java`:

```java
package com.avatarbending.core.air;

/**
 * Air chi-regen multiplier (Air spec lines 33-48). Pure. Highest floor, lowest ceiling, no
 * negation row. Bonuses add, weakening factors multiply, then the result is clamped. Numbers are
 * CONSTANT (balance).
 */
public final class AirChiConditions {
    /**
     * @param windLevel 0 calm, 1 rain, 2 thunder (DEVIATION: weather stands in for wind); the
     *                  sampler passes 0 when the sky is not open. Out-of-range values are clamped.
     */
    public record Inputs(boolean openSky, double blocksAboveSeaLevel, boolean autumn, int windLevel,
                         boolean enclosed, double blocksBelowSeaLevel) {}

    public static final float FLOOR = 0.5f;
    public static final float CEILING = 1.5f;

    public static final float OPEN_SKY_BONUS = 0.10f;
    public static final float ALTITUDE_BONUS_MAX = 0.20f;
    public static final double ALTITUDE_FULL_AT = 96.0;
    public static final float AUTUMN_BONUS = 0.15f;
    public static final float RAIN_WIND_BONUS = 0.05f;
    public static final float THUNDER_WIND_BONUS = 0.15f;

    public static final float ENCLOSED_FACTOR = 0.75f;
    public static final float DEEP_FACTOR = 0.75f;
    public static final double DEEP_UNDERGROUND_AT = 32.0;

    private AirChiConditions() {}

    public static float multiplier(Inputs in) {
        float bonus = 0f;
        if (in.openSky()) bonus += OPEN_SKY_BONUS;
        double above = finiteOrZero(in.blocksAboveSeaLevel());
        if (above > 0) bonus += ALTITUDE_BONUS_MAX * (float) Math.min(1.0, above / ALTITUDE_FULL_AT);
        if (in.autumn()) bonus += AUTUMN_BONUS;
        int wind = Math.max(0, Math.min(2, in.windLevel()));
        bonus += wind == 2 ? THUNDER_WIND_BONUS : wind == 1 ? RAIN_WIND_BONUS : 0f;

        float factor = 1f;
        if (in.enclosed()) factor *= ENCLOSED_FACTOR;
        if (!in.openSky() && finiteOrZero(in.blocksBelowSeaLevel()) >= DEEP_UNDERGROUND_AT) factor *= DEEP_FACTOR;

        return Math.max(FLOOR, Math.min(CEILING, (1f + bonus) * factor));
    }

    private static double finiteOrZero(double v) {
        return Double.isFinite(v) ? v : 0.0;
    }
}
```

- [ ] **Step 4: Implement the sampler**

`src/main/java/com/avatarbending/core/air/AirChiSampler.java`:

```java
package com.avatarbending.core.air;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/**
 * Reads the world into {@link AirChiConditions.Inputs}. Ruling R-CHIWIRE: built and tested here,
 * wired into chi regen by Plan 4B after Plan 1D's chi line lands. MC-aware, server-safe.
 */
public final class AirChiSampler {
    /** "Fully enclosed" = no sky light reaches the eyes at all. */
    public static final int ENCLOSED_SKY_LIGHT_MAX = 0;
    private static final long TICKS_PER_DAY = 24000L;

    private AirChiSampler() {}

    public static AirChiConditions.Inputs sample(Player player) {
        Level level = player.level();
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        boolean openSky = level.canSeeSky(eye);
        int wind = !openSky ? 0 : level.isThundering() ? 2 : level.isRaining() ? 1 : 0;
        boolean enclosed = !openSky && level.getBrightness(LightLayer.SKY, eye) <= ENCLOSED_SKY_LIGHT_MAX;
        double sea = level.getSeaLevel();
        boolean autumn = AirSeason.isAutumn(level.getDayTime() / TICKS_PER_DAY);
        return new AirChiConditions.Inputs(openSky, player.getY() - sea, autumn, wind, enclosed,
                sea - player.getY());
    }

    public static float multiplier(Player player) {
        return AirChiConditions.multiplier(sample(player));
    }
}
```

- [ ] **Step 5: Write the GameTest**

`src/main/java/com/avatarbending/gametest/air/AirChiGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirChiConditions;
import com.avatarbending.core.air.AirChiSampler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirChiGameTests {

    private AirChiGameTests() {}

    /**
     * A player sealed in a stone box reads as enclosed and gets less chi than one under open sky,
     * but still more than zero. Sky light is recomputed by the light engine a few ticks after the
     * blocks are placed, hence succeedWhen.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void sealedRoomReducesAirChiButNeverNegatesIt(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        for (int x = 9; x <= 11; x++)
            for (int y = 1; y <= 3; y++)
                for (int z = 4; z <= 6; z++)
                    if (!(x == 10 && z == 5 && y <= 2)) helper.setBlock(x, y, z, Blocks.STONE);

        ServerPlayer open = AirTestSupport.placedPlayer(helper, 3, 1, 5, 0f, 0f);
        ServerPlayer sealed = AirTestSupport.placedPlayer(helper, 10, 1, 5, 0f, 0f);

        helper.succeedWhen(() -> {
            AirChiConditions.Inputs openIn = AirChiSampler.sample(open);
            AirChiConditions.Inputs sealedIn = AirChiSampler.sample(sealed);
            helper.assertTrue(openIn.openSky(), "precondition: the test lane must see the sky");
            helper.assertFalse(sealedIn.openSky(), "the stone roof hides the sky");
            helper.assertTrue(sealedIn.enclosed(), "no sky light reaches the sealed player");
            float o = AirChiSampler.multiplier(open);
            float s = AirChiSampler.multiplier(sealed);
            helper.assertTrue(s < o, "sealed chi (" + s + ") must be below open-sky chi (" + o + ")");
            helper.assertTrue(s >= AirChiConditions.FLOOR, "air is never negated");
        });
    }
}
```

- [ ] **Step 6: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass, including `airchigametests.sealedroomreducesairchibutnevernegatesit`.

- [ ] **Step 7: Prove the tests can fail**

(a) In `AirChiConditions.multiplier`, change `Math.max(FLOOR, ...)` to `Math.max(0f, ...)` and
`ENCLOSED_FACTOR` to `0f`. Expected: `nothingNegatesAir` and
`everyWeakerConditionLowersChiButNeverToZero` FAIL. Restore.
(b) In `AirChiConditions.multiplier`, delete `!in.openSky() && ` from the depth check. Expected:
`depthOnlyCountsWithoutSky` FAILS. Restore.
(c) In `AirChiSampler.sample`, replace `!openSky && level.getBrightness(...) <= ...` with `false`.
Expected: the GameTest times out with "no sky light reaches the sealed player". Restore.
Re-run both commands: all PASS.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/AirSeason.java src/main/java/com/avatarbending/core/air/AirChiConditions.java src/main/java/com/avatarbending/core/air/AirChiSampler.java src/test/java/com/avatarbending/core/air/AirSeasonTest.java src/test/java/com/avatarbending/core/air/AirChiConditionsTest.java src/main/java/com/avatarbending/gametest/air/AirChiGameTests.java
git commit -m "feat(air): air chi conditions and season, sampled but not yet wired (R-CHIWIRE)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 5: Air registries and the small canon items — whistle, fruit pies, tart, moon peach, beads, necklace, sand vials

Ruling R-REGISTRIES: `registry/AirItems` and `registry/AirBlocks` each own a `DeferredRegister`,
hooked by one line each in `AvatarBending`. Items and their spec lines (Air spec §7 table,
lines 383-400, and §8):

| Item | Spec | Behaviour here |
|---|---|---|
| Bison whistle | line 387; §9 line 489-491 | Silent faint puff (retuned `entity.horse.breathe` at 0.15 volume); animals in range stop and look at the player. Bond field `BondedBison` reserved for Phase 5 (R-BISON). `blow(player, range)` is public so 4B's Breath of Wind can amplify it (line 77). DEVIATION: canon range is "long distance"; capped at 48 blocks. No recipe: canon "keyed to one specific bison... bound on bonding, not crafted generic" (line 416). |
| Fruit pie x4 colours, unraised + raised | line 395; lines 431-437 | Colours orange, purple, red, yellow. Sneak-use as an **airbender** raises the filling into the spiral cone for a little chi (2); the raised pie is the better food. A non-bender "can bake the pie but not raise the filling". |
| Egg custard tart | line 396 | Food. |
| Moon peach (crop block, pit, fruit) | line 397 | Temple crop. Seeds are temple loot (Plan 4C); no pit recipe. |
| Prayer beads with triskele | line 390 | Lore item (Gyatso's). No mechanic in canon, none invented. |
| Air Nomad insignia necklace | line 391, line 372 | Lore item; carried, it gives a small attachment resistance (read by Task 7). DEVIATION: the resistance is this plan's gameplay reading of line 372 ("Spiritual-awareness resistance" on the monk set that includes the necklace). |
| Coloured sand vials x4 | line 393, line 273 | Items only; the sand-painting block is Plan 4C. DEVIATION: canon names no colours; red, yellow, blue, green chosen. |

Recipes: pies are shapeless wheat + egg + sugar + a fruit. DEVIATION: canon never names the
fillings, so each colour is keyed to a vanilla fruit of that colour (orange = moon peach, red =
sweet berries, yellow = glow berries, purple = beetroot). Tart = wheat + egg + sugar + milk
bucket (bucket returned). Sand vial = glass bottle + sand + dye. Beads, necklace, whistle and
pits have no recipe here (temple loot, Plan 4C).

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/AirFoods.java`
- Create: `src/main/java/com/avatarbending/registry/AirBlocks.java`
- Create: `src/main/java/com/avatarbending/registry/AirItems.java`
- Create: `src/main/java/com/avatarbending/block/air/MoonPeachCropBlock.java`
- Create: `src/main/java/com/avatarbending/item/air/AirLoreItem.java`
- Create: `src/main/java/com/avatarbending/item/air/BisonWhistleItem.java`
- Create: `src/main/java/com/avatarbending/item/air/FruitPieItem.java`
- Create: `build_scripts/air/gen_air_items.py` (+ its PNG/JSON outputs)
- Create: `src/main/resources/data/avatarbending/recipes/{fruit_pie_orange,fruit_pie_red,fruit_pie_yellow,fruit_pie_purple,egg_custard_tart,sand_vial_red,sand_vial_yellow,sand_vial_blue,sand_vial_green}.json`
- Create: `src/main/resources/data/avatarbending/loot_tables/blocks/moon_peach_crop.json`
- Create: `src/main/java/com/avatarbending/gametest/air/AirItemsGameTests.java`
- Test: `src/test/java/com/avatarbending/core/air/AirFoodsTest.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (append 2 lines)
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (start the air block)

**Interfaces:**
- Consumes: Task 2 `AirBenders.airBenderState`, `AirTestSupport`; Plan 1A `BenderCapability.sync`.
- Produces:
  - `AirFoods` constants: `FRUIT_PIE_NUTRITION`, `FRUIT_PIE_SATURATION`, `RAISED_PIE_NUTRITION`,
    `RAISED_PIE_SATURATION`, `CUSTARD_TART_NUTRITION`, `CUSTARD_TART_SATURATION`,
    `MOON_PEACH_NUTRITION`, `MOON_PEACH_SATURATION`, `RAISE_CHI_COST`.
  - `AirBlocks.BLOCKS`, `AirBlocks.MOON_PEACH_CROP`.
  - `AirItems.ITEMS` and `RegistryObject<Item>`: `PRAYER_BEADS`, `AIR_NOMAD_NECKLACE`,
    `SAND_VIAL_RED/YELLOW/BLUE/GREEN`, `BISON_WHISTLE`, `RAISED_FRUIT_PIE_ORANGE/PURPLE/RED/YELLOW`,
    `FRUIT_PIE_ORANGE/PURPLE/RED/YELLOW`, `EGG_CUSTARD_TART`, `MOON_PEACH`, `MOON_PEACH_PIT`.
    Later tasks append more fields immediately above `private AirItems() {}`.
  - `BisonWhistleItem.CALL_RANGE`, `COOLDOWN_TICKS`, `HEARD_KEY`, `BONDED_BISON_TAG`,
    `static int blow(ServerPlayer, double range)`, `static Optional<UUID> bondedBison(ItemStack)`.
  - `FruitPieItem.raise(ServerPlayer, ItemStack) -> boolean`.

- [ ] **Step 1: Write the failing JUnit test**

`src/test/java/com/avatarbending/core/air/AirFoodsTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.AirFoods.*;
import static org.junit.jupiter.api.Assertions.*;

class AirFoodsTest {
    @Test
    void theRaisedPieIsTheBetterFood() {
        assertTrue(RAISED_PIE_NUTRITION > FRUIT_PIE_NUTRITION, "line 432: the airbent version is the good one");
        assertTrue(RAISED_PIE_SATURATION > FRUIT_PIE_SATURATION);
    }

    @Test
    void raisingCostsALittleChi() {
        assertTrue(RAISE_CHI_COST > 0f && RAISE_CHI_COST <= 5f);
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.AirFoodsTest" --console=plain`
Expected: compilation FAILS (`AirFoods` missing).

- [ ] **Step 2: Implement `AirFoods`**

`src/main/java/com/avatarbending/core/air/AirFoods.java`:

```java
package com.avatarbending.core.air;

/** Food numbers for Air Nomad food (Air spec lines 395-397, 431-437). CONSTANT. Pure. */
public final class AirFoods {
    public static final int FRUIT_PIE_NUTRITION = 4;
    public static final float FRUIT_PIE_SATURATION = 0.3f;
    public static final int RAISED_PIE_NUTRITION = 7;
    public static final float RAISED_PIE_SATURATION = 0.7f;
    public static final int CUSTARD_TART_NUTRITION = 5;
    public static final float CUSTARD_TART_SATURATION = 0.6f;
    public static final int MOON_PEACH_NUTRITION = 4;
    public static final float MOON_PEACH_SATURATION = 0.4f;
    /** "An airbender raises the filling for a little chi." */
    public static final float RAISE_CHI_COST = 2f;

    private AirFoods() {}
}
```

- [ ] **Step 3: Implement the block and item classes**

`src/main/java/com/avatarbending/block/air/MoonPeachCropBlock.java`:

```java
package com.avatarbending.block.air;

import com.avatarbending.registry.AirItems;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** Air spec line 397: special temple breeds of fruit, "a canon justification for unique temple-only crop blocks". */
public class MoonPeachCropBlock extends CropBlock {
    public MoonPeachCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return AirItems.MOON_PEACH_PIT.get();
    }
}
```

`src/main/java/com/avatarbending/item/air/AirLoreItem.java`:

```java
package com.avatarbending.item.air;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A canon object with a lore tooltip and no invented mechanic (beads, necklace, sand vials). */
public class AirLoreItem extends Item {
    private final String loreKey;

    public AirLoreItem(Properties properties, String loreKey) {
        super(properties);
        this.loreKey = loreKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable(loreKey).withStyle(ChatFormatting.GRAY));
    }
}
```

`src/main/java/com/avatarbending/item/air/BisonWhistleItem.java`:

```java
package com.avatarbending.item.air;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Air spec line 387 and §9 lines 489-491: pitch "above human hearing, so it appears silent" -
 * the player hears a faint air-puff and nothing else, while animals react. Ruling R-BISON: the
 * flying bison is Phase 5, so the keyed-bison field is reserved and unread.
 */
public class BisonWhistleItem extends Item {
    /** CONSTANT. DEVIATION: canon calls from "long distance"; capped for server cost. */
    public static final double CALL_RANGE = 48.0;
    public static final int COOLDOWN_TICKS = 40;
    /** Stamped on every animal that heard the whistle (game time). */
    public static final String HEARD_KEY = "avatarbending:heard_bison_whistle";
    /** Reserved for Phase 5 Bonding Day: the UUID of the one bison this whistle is keyed to. */
    public static final String BONDED_BISON_TAG = "BondedBison";

    public BisonWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        blow(serverPlayer, CALL_RANGE);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.success(stack);
    }

    /**
     * Blows the whistle. Public so Plan 4B's Breath of Wind (Air spec line 77, "amplify a
     * whistle") can call it with a larger range. @return how many animals heard it.
     */
    public static int blow(ServerPlayer player, double range) {
        Level level = player.level();
        level.playSound(null, player.blockPosition(), SoundEvents.HORSE_BREATHE,
                SoundSource.PLAYERS, 0.15f, 1.9f);
        long now = level.getGameTime();
        int heard = 0;
        for (Animal animal : level.getEntitiesOfClass(Animal.class,
                player.getBoundingBox().inflate(range), Animal::isAlive)) {
            if (animal.distanceToSqr(player) > range * range) continue;
            animal.getNavigation().stop();
            animal.getLookControl().setLookAt(player, 30f, 30f);
            animal.getPersistentData().putLong(HEARD_KEY, now);
            heard++;
        }
        return heard;
    }

    public static Optional<UUID> bondedBison(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(BONDED_BISON_TAG)
                ? Optional.of(tag.getUUID(BONDED_BISON_TAG)) : Optional.empty();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.bison_whistle.lore")
                .withStyle(ChatFormatting.GRAY));
    }
}
```

`src/main/java/com/avatarbending/item/air/FruitPieItem.java`:

```java
package com.avatarbending.item.air;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AirBenders;
import com.avatarbending.core.air.AirFoods;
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

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Air spec lines 395 and 431-433: the filling is "airbent to rise into a spiral cone"; "a
 * non-bender can bake the pie but not raise the filling". Use = eat. Sneak-use = raise (airbender,
 * costs a little chi, server-side).
 */
public class FruitPieItem extends Item {
    private final Supplier<? extends Item> raisedForm;

    public FruitPieItem(Properties properties, Supplier<? extends Item> raisedForm) {
        super(properties);
        this.raisedForm = raisedForm;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return super.use(level, player, hand); // eat
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        return raise(serverPlayer, stack)
                ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    public boolean raise(ServerPlayer player, ItemStack stack) {
        Optional<BenderState> bender = AirBenders.airBenderState(player);
        if (bender.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.pie_needs_airbender"), true);
            return false;
        }
        if (!bender.get().chi().spend(AirFoods.RAISE_CHI_COST)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.not_enough_chi"), true);
            return false;
        }
        stack.shrink(1);
        ItemStack raised = new ItemStack(raisedForm.get());
        if (!player.getInventory().add(raised)) player.drop(raised, false);
        player.level().playSound(null, player.blockPosition(), SoundEvents.HORSE_BREATHE,
                SoundSource.PLAYERS, 0.4f, 1.6f);
        BenderCapability.sync(player);
        return true;
    }
}
```

- [ ] **Step 4: Implement the registries**

`src/main/java/com/avatarbending/registry/AirBlocks.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.MoonPeachCropBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Air-only blocks (R-REGISTRIES). Plan 4C appends its temple blocks here. */
public final class AirBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AvatarBending.MODID);

    public static final RegistryObject<Block> MOON_PEACH_CROP = BLOCKS.register("moon_peach_crop",
            () -> new MoonPeachCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT)));

    private AirBlocks() {}
}
```

`src/main/java/com/avatarbending/registry/AirItems.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirFoods;
import com.avatarbending.item.air.AirLoreItem;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.item.air.FruitPieItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Air-only items (R-REGISTRIES). Later tasks append fields directly above the constructor. */
public final class AirItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder()
                .nutrition(nutrition).saturationMod(saturation).build());
    }

    // --- Lore objects (Air spec lines 390, 391, 393) ---
    public static final RegistryObject<Item> PRAYER_BEADS = ITEMS.register("prayer_beads",
            () -> new AirLoreItem(new Item.Properties().stacksTo(1), "item.avatarbending.prayer_beads.lore"));
    public static final RegistryObject<Item> AIR_NOMAD_NECKLACE = ITEMS.register("air_nomad_necklace",
            () -> new AirLoreItem(new Item.Properties().stacksTo(1), "item.avatarbending.air_nomad_necklace.lore"));
    public static final RegistryObject<Item> SAND_VIAL_RED = ITEMS.register("sand_vial_red",
            () -> new AirLoreItem(new Item.Properties().stacksTo(16), "item.avatarbending.sand_vial.lore"));
    public static final RegistryObject<Item> SAND_VIAL_YELLOW = ITEMS.register("sand_vial_yellow",
            () -> new AirLoreItem(new Item.Properties().stacksTo(16), "item.avatarbending.sand_vial.lore"));
    public static final RegistryObject<Item> SAND_VIAL_BLUE = ITEMS.register("sand_vial_blue",
            () -> new AirLoreItem(new Item.Properties().stacksTo(16), "item.avatarbending.sand_vial.lore"));
    public static final RegistryObject<Item> SAND_VIAL_GREEN = ITEMS.register("sand_vial_green",
            () -> new AirLoreItem(new Item.Properties().stacksTo(16), "item.avatarbending.sand_vial.lore"));

    // --- Bison whistle (line 387, R-BISON) ---
    public static final RegistryObject<Item> BISON_WHISTLE = ITEMS.register("bison_whistle",
            () -> new BisonWhistleItem(new Item.Properties().stacksTo(1)));

    // --- Fruit pies (line 395): raised forms first, so the unraised suppliers can name them ---
    public static final RegistryObject<Item> RAISED_FRUIT_PIE_ORANGE = ITEMS.register("raised_fruit_pie_orange",
            () -> new Item(food(AirFoods.RAISED_PIE_NUTRITION, AirFoods.RAISED_PIE_SATURATION)));
    public static final RegistryObject<Item> RAISED_FRUIT_PIE_PURPLE = ITEMS.register("raised_fruit_pie_purple",
            () -> new Item(food(AirFoods.RAISED_PIE_NUTRITION, AirFoods.RAISED_PIE_SATURATION)));
    public static final RegistryObject<Item> RAISED_FRUIT_PIE_RED = ITEMS.register("raised_fruit_pie_red",
            () -> new Item(food(AirFoods.RAISED_PIE_NUTRITION, AirFoods.RAISED_PIE_SATURATION)));
    public static final RegistryObject<Item> RAISED_FRUIT_PIE_YELLOW = ITEMS.register("raised_fruit_pie_yellow",
            () -> new Item(food(AirFoods.RAISED_PIE_NUTRITION, AirFoods.RAISED_PIE_SATURATION)));
    public static final RegistryObject<Item> FRUIT_PIE_ORANGE = ITEMS.register("fruit_pie_orange",
            () -> new FruitPieItem(food(AirFoods.FRUIT_PIE_NUTRITION, AirFoods.FRUIT_PIE_SATURATION), RAISED_FRUIT_PIE_ORANGE));
    public static final RegistryObject<Item> FRUIT_PIE_PURPLE = ITEMS.register("fruit_pie_purple",
            () -> new FruitPieItem(food(AirFoods.FRUIT_PIE_NUTRITION, AirFoods.FRUIT_PIE_SATURATION), RAISED_FRUIT_PIE_PURPLE));
    public static final RegistryObject<Item> FRUIT_PIE_RED = ITEMS.register("fruit_pie_red",
            () -> new FruitPieItem(food(AirFoods.FRUIT_PIE_NUTRITION, AirFoods.FRUIT_PIE_SATURATION), RAISED_FRUIT_PIE_RED));
    public static final RegistryObject<Item> FRUIT_PIE_YELLOW = ITEMS.register("fruit_pie_yellow",
            () -> new FruitPieItem(food(AirFoods.FRUIT_PIE_NUTRITION, AirFoods.FRUIT_PIE_SATURATION), RAISED_FRUIT_PIE_YELLOW));

    // --- Baking and temple crops (lines 396, 397) ---
    public static final RegistryObject<Item> EGG_CUSTARD_TART = ITEMS.register("egg_custard_tart",
            () -> new Item(food(AirFoods.CUSTARD_TART_NUTRITION, AirFoods.CUSTARD_TART_SATURATION)));
    public static final RegistryObject<Item> MOON_PEACH = ITEMS.register("moon_peach",
            () -> new Item(food(AirFoods.MOON_PEACH_NUTRITION, AirFoods.MOON_PEACH_SATURATION)));
    public static final RegistryObject<Item> MOON_PEACH_PIT = ITEMS.register("moon_peach_pit",
            () -> new ItemNameBlockItem(AirBlocks.MOON_PEACH_CROP.get(), new Item.Properties()));

    private AirItems() {}
}
```

- [ ] **Step 5: Hook the registries in `AvatarBending` (append-only)**

Replace:

```java
        modBus.addListener(com.avatarbending.core.air.AirCapability::registerCapabilities);
    }
```

with:

```java
        modBus.addListener(com.avatarbending.core.air.AirCapability::registerCapabilities);
        com.avatarbending.registry.AirBlocks.BLOCKS.register(modBus);
        com.avatarbending.registry.AirItems.ITEMS.register(modBus);
    }
```

- [ ] **Step 6: Data files**

`src/main/resources/data/avatarbending/loot_tables/blocks/moon_peach_crop.json` (the vanilla wheat
table's shape):

```json
{
  "type": "minecraft:block",
  "pools": [
    {
      "rolls": 1,
      "entries": [
        {
          "type": "minecraft:alternatives",
          "children": [
            {
              "type": "minecraft:item",
              "name": "avatarbending:moon_peach",
              "conditions": [
                {
                  "condition": "minecraft:block_state_property",
                  "block": "avatarbending:moon_peach_crop",
                  "properties": { "age": "7" }
                }
              ]
            },
            { "type": "minecraft:item", "name": "avatarbending:moon_peach_pit" }
          ]
        }
      ]
    },
    {
      "rolls": 1,
      "entries": [
        {
          "type": "minecraft:item",
          "name": "avatarbending:moon_peach_pit",
          "functions": [
            {
              "function": "minecraft:apply_bonus",
              "enchantment": "minecraft:fortune",
              "formula": "minecraft:binomial_with_bonus_count",
              "parameters": { "extra": 1, "probability": 0.5714286 }
            }
          ]
        }
      ],
      "conditions": [
        {
          "condition": "minecraft:block_state_property",
          "block": "avatarbending:moon_peach_crop",
          "properties": { "age": "7" }
        }
      ]
    }
  ]
}
```

Recipes (each file is one JSON object; `<fruit>` per colour: orange `avatarbending:moon_peach`,
red `minecraft:sweet_berries`, yellow `minecraft:glow_berries`, purple `minecraft:beetroot`):

`src/main/resources/data/avatarbending/recipes/fruit_pie_orange.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:wheat" },
    { "item": "minecraft:egg" },
    { "item": "minecraft:sugar" },
    { "item": "avatarbending:moon_peach" }
  ],
  "result": { "item": "avatarbending:fruit_pie_orange" }
}
```

`src/main/resources/data/avatarbending/recipes/fruit_pie_red.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:wheat" },
    { "item": "minecraft:egg" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:sweet_berries" }
  ],
  "result": { "item": "avatarbending:fruit_pie_red" }
}
```

`src/main/resources/data/avatarbending/recipes/fruit_pie_yellow.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:wheat" },
    { "item": "minecraft:egg" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:glow_berries" }
  ],
  "result": { "item": "avatarbending:fruit_pie_yellow" }
}
```

`src/main/resources/data/avatarbending/recipes/fruit_pie_purple.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:wheat" },
    { "item": "minecraft:egg" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:beetroot" }
  ],
  "result": { "item": "avatarbending:fruit_pie_purple" }
}
```

`src/main/resources/data/avatarbending/recipes/egg_custard_tart.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:wheat" },
    { "item": "minecraft:egg" },
    { "item": "minecraft:sugar" },
    { "item": "minecraft:milk_bucket" }
  ],
  "result": { "item": "avatarbending:egg_custard_tart", "count": 2 }
}
```

`src/main/resources/data/avatarbending/recipes/sand_vial_red.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:glass_bottle" },
    { "item": "minecraft:sand" },
    { "item": "minecraft:red_dye" }
  ],
  "result": { "item": "avatarbending:sand_vial_red" }
}
```

`src/main/resources/data/avatarbending/recipes/sand_vial_yellow.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:glass_bottle" },
    { "item": "minecraft:sand" },
    { "item": "minecraft:yellow_dye" }
  ],
  "result": { "item": "avatarbending:sand_vial_yellow" }
}
```

`src/main/resources/data/avatarbending/recipes/sand_vial_blue.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:glass_bottle" },
    { "item": "minecraft:sand" },
    { "item": "minecraft:blue_dye" }
  ],
  "result": { "item": "avatarbending:sand_vial_blue" }
}
```

`src/main/resources/data/avatarbending/recipes/sand_vial_green.json`:

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    { "item": "minecraft:glass_bottle" },
    { "item": "minecraft:sand" },
    { "item": "minecraft:green_dye" }
  ],
  "result": { "item": "avatarbending:sand_vial_green" }
}
```

- [ ] **Step 7: Textures, models and blockstate (Pillow)**

`build_scripts/air/gen_air_items.py`:

```python
"""Pillow textures + item/block models for Plan 4A's small Air Nomad items and the moon peach crop.

    python build_scripts/air/gen_air_items.py

Palette: Air spec line 378 ("yellow, orange and brown"); wood per line 385-387.
"""
import json
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
TEX_BLOCK = os.path.join(ASSETS, 'textures', 'block')
MODEL_ITEM = os.path.join(ASSETS, 'models', 'item')
MODEL_BLOCK = os.path.join(ASSETS, 'models', 'block')
BLOCKSTATES = os.path.join(ASSETS, 'blockstates')

WOOD = (150, 104, 60, 255)
WOOD_DARK = (96, 64, 36, 255)
CRUST = (214, 170, 104, 255)
CRUST_DARK = (160, 112, 60, 255)
GLASS = (210, 236, 240, 200)
GLASS_EDGE = (150, 190, 200, 255)
LEAF = (86, 150, 60, 255)
PIE = {'orange': (236, 132, 36, 255), 'purple': (128, 64, 160, 255),
       'red': (200, 40, 48, 255), 'yellow': (240, 208, 64, 255)}
SAND = {'red': (196, 72, 56, 255), 'yellow': (226, 196, 96, 255),
        'blue': (72, 120, 200, 255), 'green': (88, 160, 84, 255)}


def canvas():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def pie(filling, raised):
    img = canvas()
    d = ImageDraw.Draw(img)
    d.ellipse([1, 8, 14, 14], fill=CRUST, outline=CRUST_DARK)
    d.ellipse([3, 8, 12, 12], fill=filling)
    if raised:  # line 395: the filling airbent up into a spiral cone
        for i, y in enumerate(range(7, 1, -1)):
            half = max(0, 3 - i // 2)
            d.line([7 - half, y, 8 + half, y], fill=filling)
        d.point([(6, 6), (9, 5), (7, 3), (8, 2)], fill=(255, 255, 255, 170))
    return img


def tart():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.ellipse([2, 5, 13, 13], fill=CRUST, outline=CRUST_DARK)
    d.ellipse([4, 6, 11, 11], fill=(246, 214, 96, 255))
    d.point([(6, 8), (9, 7), (8, 10)], fill=(196, 130, 50, 255))
    return img


def moon_peach():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.ellipse([3, 4, 12, 13], fill=(244, 176, 128, 255), outline=(200, 110, 80, 255))
    d.arc([5, 5, 11, 12], 200, 300, fill=(255, 220, 190, 255))
    d.polygon([(8, 4), (11, 1), (12, 3)], fill=LEAF)
    return img


def pit():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.ellipse([5, 5, 10, 11], fill=(120, 72, 44, 255), outline=(80, 44, 24, 255))
    d.line([7, 6, 8, 10], fill=(90, 54, 30, 255))
    return img


def whistle():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([2, 6, 13, 10], radius=2, fill=WOOD, outline=WOOD_DARK)
    d.rectangle([10, 7, 11, 8], fill=WOOD_DARK)   # the voicing hole
    d.line([2, 8, 0, 8], fill=WOOD_DARK)          # mouthpiece
    return img


def triskele(d, cx, cy, colour):
    d.arc([cx - 3, cy - 3, cx + 1, cy + 1], 0, 270, fill=colour)
    d.arc([cx - 1, cy - 1, cx + 3, cy + 3], 120, 390, fill=colour)
    d.arc([cx - 3, cy - 1, cx + 1, cy + 3], 240, 510, fill=colour)


def beads():
    img = canvas()
    d = ImageDraw.Draw(img)
    for i in range(12):
        x = 8 + round(5 * math.cos(i * 0.5236))
        y = 6 + round(4 * math.sin(i * 0.5236))
        d.point((x, y), fill=(92, 52, 30, 255))
    d.ellipse([5, 10, 11, 15], fill=(196, 150, 70, 255), outline=WOOD_DARK)
    triskele(d, 8, 12, (70, 40, 20, 255))
    return img


def necklace():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.arc([2, 0, 13, 11], 20, 160, fill=(70, 50, 30, 255))
    d.ellipse([4, 7, 11, 14], fill=WOOD, outline=WOOD_DARK)
    d.arc([5, 8, 10, 13], 0, 300, fill=WOOD_DARK)  # carved insignia whorl
    return img


def sand_vial(colour):
    img = canvas()
    d = ImageDraw.Draw(img)
    d.rectangle([6, 1, 9, 3], fill=(150, 104, 60, 255))
    d.rounded_rectangle([4, 3, 11, 14], radius=2, fill=GLASS, outline=GLASS_EDGE)
    d.rectangle([5, 9, 10, 13], fill=colour)
    return img


def crop_stage(stage):
    img = canvas()
    d = ImageDraw.Draw(img)
    height = [4, 7, 11, 14][stage]
    for x in (3, 7, 11):
        d.line([x, 15, x + 1, 15 - height], fill=LEAF)
    if stage == 3:
        for x, y in ((3, 5), (9, 3), (12, 7)):
            d.ellipse([x, y, x + 3, y + 3], fill=(244, 176, 128, 255))
    return img


def item_model(name):
    with open(os.path.join(MODEL_ITEM, name + '.json'), 'w', encoding='utf-8') as fh:
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': 'avatarbending:item/' + name}}, fh, indent=2)


def save_item(name, img):
    img.save(os.path.join(TEX_ITEM, name + '.png'))
    item_model(name)


def main():
    for folder in (TEX_ITEM, TEX_BLOCK, MODEL_ITEM, MODEL_BLOCK, BLOCKSTATES):
        os.makedirs(folder, exist_ok=True)

    for colour, rgba in PIE.items():
        save_item('fruit_pie_' + colour, pie(rgba, False))
        save_item('raised_fruit_pie_' + colour, pie(rgba, True))
    for colour, rgba in SAND.items():
        save_item('sand_vial_' + colour, sand_vial(rgba))
    save_item('egg_custard_tart', tart())
    save_item('moon_peach', moon_peach())
    save_item('moon_peach_pit', pit())
    save_item('bison_whistle', whistle())
    save_item('prayer_beads', beads())
    save_item('air_nomad_necklace', necklace())

    for stage in range(4):
        name = f'moon_peach_crop_stage{stage}'
        crop_stage(stage).save(os.path.join(TEX_BLOCK, name + '.png'))
        with open(os.path.join(MODEL_BLOCK, name + '.json'), 'w', encoding='utf-8') as fh:
            json.dump({'parent': 'minecraft:block/crop', 'render_type': 'minecraft:cutout',
                       'textures': {'crop': 'avatarbending:block/' + name}}, fh, indent=2)

    age_to_stage = {0: 0, 1: 0, 2: 1, 3: 1, 4: 2, 5: 2, 6: 2, 7: 3}
    variants = {f'age={age}': {'model': f'avatarbending:block/moon_peach_crop_stage{stage}'}
                for age, stage in age_to_stage.items()}
    with open(os.path.join(BLOCKSTATES, 'moon_peach_crop.json'), 'w', encoding='utf-8') as fh:
        json.dump({'variants': variants}, fh, indent=2)

    print('wrote 18 item textures/models, 4 crop stages, 1 blockstate')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/air/gen_air_items.py`
Expected: `wrote 18 item textures/models, 4 crop stages, 1 blockstate`.

- [ ] **Step 8: Lang — start the contiguous air block**

In `src/main/resources/assets/avatarbending/lang/en_us.json`, replace the final line
`  "message.avatarbending.not_a_bender": "You are not a bender"` with:

```json
  "message.avatarbending.not_a_bender": "You are not a bender",
  "item.avatarbending.prayer_beads": "Prayer Beads",
  "item.avatarbending.prayer_beads.lore": "A triskele pendant: a closed, counter-clockwise triple spiral",
  "item.avatarbending.air_nomad_necklace": "Air Nomad Necklace",
  "item.avatarbending.air_nomad_necklace.lore": "Carved wood, worn by the older monks",
  "item.avatarbending.sand_vial_red": "Vial of Red Sand",
  "item.avatarbending.sand_vial_yellow": "Vial of Yellow Sand",
  "item.avatarbending.sand_vial_blue": "Vial of Blue Sand",
  "item.avatarbending.sand_vial_green": "Vial of Green Sand",
  "item.avatarbending.sand_vial.lore": "For impermanent sand paintings",
  "item.avatarbending.bison_whistle": "Bison Whistle",
  "item.avatarbending.bison_whistle.lore": "Pitched above human hearing",
  "item.avatarbending.fruit_pie_orange": "Orange Fruit Pie",
  "item.avatarbending.fruit_pie_purple": "Purple Fruit Pie",
  "item.avatarbending.fruit_pie_red": "Red Fruit Pie",
  "item.avatarbending.fruit_pie_yellow": "Yellow Fruit Pie",
  "item.avatarbending.raised_fruit_pie_orange": "Raised Orange Fruit Pie",
  "item.avatarbending.raised_fruit_pie_purple": "Raised Purple Fruit Pie",
  "item.avatarbending.raised_fruit_pie_red": "Raised Red Fruit Pie",
  "item.avatarbending.raised_fruit_pie_yellow": "Raised Yellow Fruit Pie",
  "item.avatarbending.egg_custard_tart": "Egg Custard Tart",
  "item.avatarbending.moon_peach": "Moon Peach",
  "item.avatarbending.moon_peach_pit": "Moon Peach Pit",
  "block.avatarbending.moon_peach_crop": "Moon Peach",
  "message.avatarbending.pie_needs_airbender": "Only an airbender can raise the filling",
  "message.avatarbending.not_enough_chi": "Not enough chi"
```

(Every later task appends to the end of this block: add a comma to the block's current last line,
then paste the new lines before the closing `}`.)

- [ ] **Step 9: Write the GameTests**

`src/main/java/com/avatarbending/gametest/air/AirItemsGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AirFoods;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.item.air.FruitPieItem;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirItemsGameTests {

    private AirItemsGameTests() {}

    @GameTest(template = "empty")
    public static void whistleMakesAnimalsInRangeReactAndOnlyThose(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        Cow near = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 2));
        Cow far = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(14, 1, 10));

        int heard = BisonWhistleItem.blow(player, 6.0);

        helper.assertTrue(heard == 1, "exactly the near cow is inside a 6-block call (got " + heard + ")");
        helper.assertTrue(near.getPersistentData().contains(BisonWhistleItem.HEARD_KEY), "the near cow reacts");
        helper.assertFalse(far.getPersistentData().contains(BisonWhistleItem.HEARD_KEY), "the far cow does not");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void usingTheWhistleCallsAtFullRangeAndCoolsDown(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        Cow far = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(14, 1, 10));
        ItemStack whistle = new ItemStack(AirItems.BISON_WHISTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);

        whistle.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(far.getPersistentData().contains(BisonWhistleItem.HEARD_KEY),
                "a real use calls across CALL_RANGE");
        helper.assertTrue(player.getCooldowns().isOnCooldown(whistle.getItem()), "the whistle cools down");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anAirbenderRaisesThePieForALittleChi(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        BenderState bender = AirTestSupport.makeAirBender(player);
        float chiBefore = bender.chi().get();
        ItemStack pies = new ItemStack(AirItems.FRUIT_PIE_ORANGE.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, pies);
        player.setShiftKeyDown(true);

        pies.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(pies.getCount() == 1, "one unraised pie is used up");
        helper.assertTrue(player.getInventory().contains(new ItemStack(AirItems.RAISED_FRUIT_PIE_ORANGE.get())),
                "the raised pie lands in the inventory");
        helper.assertTrue(Math.abs(chiBefore - AirFoods.RAISE_CHI_COST - bender.chi().get()) < 1e-4f,
                "raising costs exactly RAISE_CHI_COST chi");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aNonBenderCannotRaiseThePie(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeNonBender(player);
        ItemStack pies = new ItemStack(AirItems.FRUIT_PIE_RED.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, pies);
        player.setShiftKeyDown(true);

        boolean raised = ((FruitPieItem) pies.getItem()).raise(player, pies);

        helper.assertFalse(raised, "a non-bender can bake the pie but not raise the filling");
        helper.assertTrue(pies.getCount() == 2, "nothing is consumed");
        helper.assertFalse(player.getInventory().contains(new ItemStack(AirItems.RAISED_FRUIT_PIE_RED.get())),
                "no raised pie appears");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theRaisedPieIsTheBetterRegisteredFood(GameTestHelper helper) {
        var plain = AirItems.FRUIT_PIE_YELLOW.get().getFoodProperties();
        var raised = AirItems.RAISED_FRUIT_PIE_YELLOW.get().getFoodProperties();
        helper.assertTrue(plain != null && raised != null, "both pies are food");
        helper.assertTrue(raised.getNutrition() > plain.getNutrition(), "raised pie feeds more");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMatureMoonPeachDropsFruitAndAYoungOneOnlyAPit(GameTestHelper helper) {
        Block crop = AirBlocks.MOON_PEACH_CROP.get();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState mature = crop.defaultBlockState().setValue(CropBlock.AGE, 7);
        BlockState young = crop.defaultBlockState().setValue(CropBlock.AGE, 0);

        List<ItemStack> matureDrops = Block.getDrops(mature, helper.getLevel(), pos, null);
        List<ItemStack> youngDrops = Block.getDrops(young, helper.getLevel(), pos, null);

        helper.assertTrue(matureDrops.stream().anyMatch(s -> s.is(AirItems.MOON_PEACH.get())),
                "a mature crop drops moon peaches");
        helper.assertTrue(youngDrops.stream().allMatch(s -> s.is(AirItems.MOON_PEACH_PIT.get())),
                "a young crop drops only its pit");
        helper.succeed();
    }
}
```

- [ ] **Step 10: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass (6 new `airitemsgametests.*`). The server log must show no
`Missing model`/`Unable to load model` lines for `avatarbending:` ids and no loot-table parse error
for `avatarbending:blocks/moon_peach_crop`.

- [ ] **Step 11: Prove the tests can fail**

(a) In `BisonWhistleItem.blow`, delete the `if (animal.distanceToSqr(player) > range * range) continue;`
line and change `inflate(range)` to `inflate(64)`. Expected:
`whistlemakesanimalsinrangereactandonlythose` FAILS. Restore.
(b) In `FruitPieItem.raise`, delete the `if (bender.isEmpty()) {...}` block and use
`BenderData.of(player).resolve().orElseThrow().state()` for the chi spend. Expected:
`anonbendercannotraisethepie` FAILS. Restore.
(c) In `moon_peach_crop.json`, change `"age": "7"` in the first pool to `"age": "8"`. Expected:
`amaturemoonpeachdropsfruitandayoungoneonlyapit` FAILS. Restore. Re-run: all PASS.

- [ ] **Step 12: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/AirFoods.java src/test/java/com/avatarbending/core/air/AirFoodsTest.java src/main/java/com/avatarbending/registry/AirBlocks.java src/main/java/com/avatarbending/registry/AirItems.java src/main/java/com/avatarbending/block/air/MoonPeachCropBlock.java src/main/java/com/avatarbending/item/air/AirLoreItem.java src/main/java/com/avatarbending/item/air/BisonWhistleItem.java src/main/java/com/avatarbending/item/air/FruitPieItem.java src/main/java/com/avatarbending/gametest/air/AirItemsGameTests.java src/main/java/com/avatarbending/AvatarBending.java src/main/resources/assets/avatarbending/lang/en_us.json build_scripts/air/gen_air_items.py src/main/resources/data/avatarbending/recipes src/main/resources/data/avatarbending/loot_tables/blocks/moon_peach_crop.json src/main/resources/assets/avatarbending/textures/item src/main/resources/assets/avatarbending/textures/block src/main/resources/assets/avatarbending/models/item src/main/resources/assets/avatarbending/models/block src/main/resources/assets/avatarbending/blockstates
git status --short   # confirm only this task's files are staged
git commit -m "feat(air): air registries, bison whistle, fruit pies, tart, moon peach crop and lore items

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 6: Air Nomad clothing — one near-zero material, five garments, set bonuses

Ruling R-ARMOR and Air spec §6 (lines 356-378): "there is no armour... the absence is the design".
Every set has near-zero armour points and instead grants movement, chi, Spiritual-awareness
resistance and glider efficiency.

| Garment | Pieces | Spec | Full-set bonus |
|---|---|---|---|
| Young airbender garb | shawl+shirt (chest), double-layered trousers (legs), high boots (feet) | line 371 | +10% speed, +0.08 jump, glider drain x0.85 |
| Monk's robes | robe (chest), trousers (legs) | line 372 | +15% chi regen, 0.25 attachment resistance |
| Nun's robes | robe (chest), trousers (legs) | line 373 "functionally identical; a second model, not a second stat line" | same as monk |
| Anointing robe | hood (head), robe (chest) | line 374 "ceremonial, one-use, cosmetic" | none |
| Pilgrim's wrap | wrap (chest), leggings (legs) | line 375 "no bending bonuses" | none |

Partial sets scale linearly with pieces worn. Bonuses apply to airbenders only (the robes "buff
agility and spirituality" of an airbender; a pilgrim gets nothing anyway). DEVIATION: the spec
lists "glider efficiency" among what sets grant (line 366) without naming a set; it is given to the
young airbender garb, the pupil's everyday flying clothes. The **chi regen** bonus is produced here
but consumed by Plan 4B's chi wiring (R-CHIWIRE); until then only speed, jump, resistance and
glider drain are live. The anointing robe's one-use removal belongs to Plan 4C's ceremony. The
Era-of-Raava garb is deferred (R-SURF: "if that content ever lands").

One `ArmorMaterial`: chest 1 defense, everything else 0, leather equip sound. Monk and nun share
material and stats; the second texture comes from `getArmorTexture`.

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/AirClothing.java`
- Test: `src/test/java/com/avatarbending/core/air/AirClothingTest.java`
- Create: `src/main/java/com/avatarbending/item/air/AirClothMaterial.java`
- Create: `src/main/java/com/avatarbending/item/air/AirClothingItem.java`
- Create: `src/main/java/com/avatarbending/core/air/AirClothingHandler.java`
- Modify: `src/main/java/com/avatarbending/registry/AirItems.java` (append 11 fields)
- Create: `build_scripts/air/gen_air_clothing.py` (+ outputs)
- Create: `src/main/java/com/avatarbending/gametest/air/AirClothingGameTests.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append to the air block)

**Interfaces:**
- Consumes: Task 2 `AirBenders.isAirBender`, `AirTestSupport`; Task 5 `AirItems.ITEMS`.
- Produces:
  - `AirClothing.Garment { YOUNG_GARB, MONK_ROBES, NUN_ROBES, ANOINTING_ROBE, PILGRIM_WRAP }` with
    `String textureName()`, `int pieces()`;
    `AirClothing.Bonus(float speed, float jumpBoost, float chiRegen, float attachmentResistance,
    float gliderDrainFactor)` with `Bonus.NONE`;
    `static Bonus fullSet(Garment)`, `static Bonus bonus(Garment, int piecesWorn)`,
    `static Bonus combine(Map<Garment,Integer> piecesWorn)`.
  - `AirClothingItem(ArmorItem.Type, AirClothing.Garment, Item.Properties)`, `garment()`.
  - `AirClothingHandler.SPEED_MODIFIER_ID`, `static Map<Garment,Integer> worn(LivingEntity)`,
    `static AirClothing.Bonus bonusFor(Player)`, `static void refresh(Player)`.
    **Task 7 reads `bonusFor(p).attachmentResistance()`; Task 11 reads `gliderDrainFactor()`.**
  - `AirItems.YOUNG_AIRBENDER_SHAWL, YOUNG_AIRBENDER_TROUSERS, YOUNG_AIRBENDER_BOOTS, MONK_ROBE,
    MONK_TROUSERS, NUN_ROBE, NUN_TROUSERS, ANOINTING_HOOD, ANOINTING_ROBE, PILGRIM_WRAP,
    PILGRIM_LEGGINGS`.

- [ ] **Step 1: Write the failing JUnit test**

`src/test/java/com/avatarbending/core/air/AirClothingTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static com.avatarbending.core.air.AirClothing.*;
import static org.junit.jupiter.api.Assertions.*;

class AirClothingTest {

    @Test
    void nunsRobesAreTheMonksStatLine() {
        assertEquals(fullSet(Garment.MONK_ROBES), fullSet(Garment.NUN_ROBES), "line 373");
        assertEquals(Garment.MONK_ROBES.pieces(), Garment.NUN_ROBES.pieces());
        assertNotEquals(Garment.MONK_ROBES.textureName(), Garment.NUN_ROBES.textureName(), "a second model");
    }

    @Test
    void ceremonialAndPilgrimClothesGiveNothing() {
        assertEquals(Bonus.NONE, fullSet(Garment.ANOINTING_ROBE));
        assertEquals(Bonus.NONE, fullSet(Garment.PILGRIM_WRAP));
    }

    @Test
    void youngGarbIsMovementAndMonkIsSpirit() {
        Bonus garb = fullSet(Garment.YOUNG_GARB);
        Bonus monk = fullSet(Garment.MONK_ROBES);
        assertTrue(garb.speed() > 0f && garb.jumpBoost() > 0f && garb.gliderDrainFactor() < 1f);
        assertEquals(0f, garb.attachmentResistance());
        assertTrue(monk.chiRegen() > 0f && monk.attachmentResistance() > 0f);
        assertEquals(0f, monk.speed());
    }

    @Test
    void partialSetsScaleLinearlyAndClamp() {
        Bonus one = bonus(Garment.YOUNG_GARB, 1);
        Bonus full = fullSet(Garment.YOUNG_GARB);
        assertEquals(full.speed() / 3f, one.speed(), 1e-6f);
        assertEquals(1f - (1f - full.gliderDrainFactor()) / 3f, one.gliderDrainFactor(), 1e-6f);
        assertEquals(Bonus.NONE, bonus(Garment.YOUNG_GARB, 0));
        assertEquals(full, bonus(Garment.YOUNG_GARB, 99));
    }

    @Test
    void mixedGarmentsCombine() {
        Map<Garment, Integer> worn = new EnumMap<>(Garment.class);
        worn.put(Garment.YOUNG_GARB, 1);
        worn.put(Garment.MONK_ROBES, 1);
        Bonus b = combine(worn);
        assertEquals(bonus(Garment.YOUNG_GARB, 1).speed(), b.speed(), 1e-6f);
        assertEquals(bonus(Garment.MONK_ROBES, 1).attachmentResistance(), b.attachmentResistance(), 1e-6f);
        assertEquals(Bonus.NONE, combine(Map.of()));
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.AirClothingTest" --console=plain`
Expected: compilation FAILS.

- [ ] **Step 2: Implement `AirClothing`**

`src/main/java/com/avatarbending/core/air/AirClothing.java`:

```java
package com.avatarbending.core.air;

import java.util.Map;

/** Air Nomad clothing set bonuses (Air spec §6, R-ARMOR). Pure. Numbers are CONSTANT. */
public final class AirClothing {

    public enum Garment {
        YOUNG_GARB("young_garb", 3),
        MONK_ROBES("monk_robes", 2),
        NUN_ROBES("nun_robes", 2),
        ANOINTING_ROBE("anointing_robe", 2),
        PILGRIM_WRAP("pilgrim_wrap", 2);

        private final String textureName;
        private final int pieces;

        Garment(String textureName, int pieces) {
            this.textureName = textureName;
            this.pieces = pieces;
        }

        public String textureName() { return textureName; }
        public int pieces() { return pieces; }
    }

    /**
     * @param speed              MULTIPLY_BASE movement-speed bonus
     * @param jumpBoost          extra upward velocity on jump, blocks/tick
     * @param chiRegen           fractional chi-regen bonus (consumed by Plan 4B, R-CHIWIRE)
     * @param attachmentResistance fraction of attachment gain ignored (see AttachmentModel)
     * @param gliderDrainFactor  multiplier on glider chi drain (1 = none)
     */
    public record Bonus(float speed, float jumpBoost, float chiRegen, float attachmentResistance,
                        float gliderDrainFactor) {
        public static final Bonus NONE = new Bonus(0f, 0f, 0f, 0f, 1f);
    }

    private AirClothing() {}

    public static Bonus fullSet(Garment garment) {
        return switch (garment) {
            case YOUNG_GARB -> new Bonus(0.10f, 0.08f, 0f, 0f, 0.85f);
            case MONK_ROBES, NUN_ROBES -> new Bonus(0f, 0f, 0.15f, 0.25f, 1f);
            case ANOINTING_ROBE, PILGRIM_WRAP -> Bonus.NONE;
        };
    }

    public static Bonus bonus(Garment garment, int piecesWorn) {
        int worn = Math.max(0, Math.min(garment.pieces(), piecesWorn));
        if (worn == 0) return Bonus.NONE;
        Bonus full = fullSet(garment);
        if (worn == garment.pieces()) return full;
        float f = worn / (float) garment.pieces();
        return new Bonus(full.speed() * f, full.jumpBoost() * f, full.chiRegen() * f,
                full.attachmentResistance() * f, 1f - (1f - full.gliderDrainFactor()) * f);
    }

    public static Bonus combine(Map<Garment, Integer> piecesWorn) {
        float speed = 0f, jump = 0f, chi = 0f, resistance = 0f, drain = 1f;
        for (Map.Entry<Garment, Integer> e : piecesWorn.entrySet()) {
            Bonus b = bonus(e.getKey(), e.getValue());
            speed += b.speed();
            jump += b.jumpBoost();
            chi += b.chiRegen();
            resistance += b.attachmentResistance();
            drain *= b.gliderDrainFactor();
        }
        Bonus result = new Bonus(speed, jump, chi, resistance, drain);
        return result.equals(new Bonus(0f, 0f, 0f, 0f, 1f)) ? Bonus.NONE : result;
    }
}
```

Run the Step 1 command. Expected: PASS (5 tests).

- [ ] **Step 3: Implement the material and item**

`src/main/java/com/avatarbending/item/air/AirClothMaterial.java`:

```java
package com.avatarbending.item.air;

import com.avatarbending.AvatarBending;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** R-ARMOR: Air Nomads wear no armour. One cloth material, 1 defense on the chest, 0 elsewhere. */
public enum AirClothMaterial implements ArmorMaterial {
    INSTANCE;

    private static final int[] BASE_DURABILITY = {13, 15, 16, 11}; // HELMET, CHESTPLATE, LEGGINGS, BOOTS
    private static final int DURABILITY_MULTIPLIER = 5;

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return BASE_DURABILITY[type.ordinal()] * DURABILITY_MULTIPLIER;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return type == ArmorItem.Type.CHESTPLATE ? 1 : 0;
    }

    @Override public int getEnchantmentValue() { return 15; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.WHITE_WOOL); }
    @Override public String getName() { return AvatarBending.MODID + ":air_cloth"; }
    @Override public float getToughness() { return 0f; }
    @Override public float getKnockbackResistance() { return 0f; }
}
```

`src/main/java/com/avatarbending/item/air/AirClothingItem.java`:

```java
package com.avatarbending.item.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirClothing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One piece of an Air Nomad garment. The garment picks the texture (monk vs nun: same stats). */
public class AirClothingItem extends ArmorItem {
    private final AirClothing.Garment garment;

    public AirClothingItem(ArmorItem.Type type, AirClothing.Garment garment, Properties properties) {
        super(AirClothMaterial.INSTANCE, type, properties);
        this.garment = garment;
    }

    public AirClothing.Garment garment() { return garment; }

    @Override
    public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot,
                                            @Nullable String type) {
        if (type != null) return null; // no dye overlay layer
        return AvatarBending.MODID + ":textures/models/armor/" + garment.textureName()
                + (slot == EquipmentSlot.LEGS ? "_layer_2" : "_layer_1") + ".png";
    }
}
```

- [ ] **Step 4: Register the 11 pieces**

In `src/main/java/com/avatarbending/registry/AirItems.java`, add the import
`import com.avatarbending.core.air.AirClothing;`,
`import com.avatarbending.item.air.AirClothingItem;` and
`import net.minecraft.world.item.ArmorItem;`, then insert directly above `private AirItems() {}`:

```java
    // --- Clothing (Air spec §6, R-ARMOR) ---
    private static RegistryObject<Item> garment(String name, ArmorItem.Type type, AirClothing.Garment g) {
        return ITEMS.register(name, () -> new AirClothingItem(type, g, new Item.Properties()));
    }

    public static final RegistryObject<Item> YOUNG_AIRBENDER_SHAWL =
            garment("young_airbender_shawl", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.YOUNG_GARB);
    public static final RegistryObject<Item> YOUNG_AIRBENDER_TROUSERS =
            garment("young_airbender_trousers", ArmorItem.Type.LEGGINGS, AirClothing.Garment.YOUNG_GARB);
    public static final RegistryObject<Item> YOUNG_AIRBENDER_BOOTS =
            garment("young_airbender_boots", ArmorItem.Type.BOOTS, AirClothing.Garment.YOUNG_GARB);
    public static final RegistryObject<Item> MONK_ROBE =
            garment("monk_robe", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.MONK_ROBES);
    public static final RegistryObject<Item> MONK_TROUSERS =
            garment("monk_trousers", ArmorItem.Type.LEGGINGS, AirClothing.Garment.MONK_ROBES);
    public static final RegistryObject<Item> NUN_ROBE =
            garment("nun_robe", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.NUN_ROBES);
    public static final RegistryObject<Item> NUN_TROUSERS =
            garment("nun_trousers", ArmorItem.Type.LEGGINGS, AirClothing.Garment.NUN_ROBES);
    public static final RegistryObject<Item> ANOINTING_HOOD =
            garment("anointing_hood", ArmorItem.Type.HELMET, AirClothing.Garment.ANOINTING_ROBE);
    public static final RegistryObject<Item> ANOINTING_ROBE =
            garment("anointing_robe", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.ANOINTING_ROBE);
    public static final RegistryObject<Item> PILGRIM_WRAP =
            garment("pilgrim_wrap", ArmorItem.Type.CHESTPLATE, AirClothing.Garment.PILGRIM_WRAP);
    public static final RegistryObject<Item> PILGRIM_LEGGINGS =
            garment("pilgrim_leggings", ArmorItem.Type.LEGGINGS, AirClothing.Garment.PILGRIM_WRAP);

```

(A `private static` helper declared between static fields is legal; the fields that call it are
initialised after it in textual order, and it only references `ITEMS`, which is initialised first.)

- [ ] **Step 5: Implement the handler**

`src/main/java/com/avatarbending/core/air/AirClothingHandler.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.air.AirClothingItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** Applies clothing set bonuses to airbenders (Air spec §6). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirClothingHandler {
    public static final UUID SPEED_MODIFIER_ID = UUID.fromString("5b0a3d2e-3c1f-4d8e-9a57-1f0c7a2e4b01");
    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private AirClothingHandler() {}

    public static Map<AirClothing.Garment, Integer> worn(LivingEntity entity) {
        Map<AirClothing.Garment, Integer> counts = new EnumMap<>(AirClothing.Garment.class);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (entity.getItemBySlot(slot).getItem() instanceof AirClothingItem piece) {
                counts.merge(piece.garment(), 1, Integer::sum);
            }
        }
        return counts;
    }

    /** Bonuses only reach airbenders. Safe on both sides (the owner's BenderData is synced). */
    public static AirClothing.Bonus bonusFor(Player player) {
        if (!AirBenders.isAirBender(player)) return AirClothing.Bonus.NONE;
        return AirClothing.combine(worn(player));
    }

    public static void refresh(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SPEED_MODIFIER_ID);
        float bonus = bonusFor(player).speed();
        if (bonus > 0f) {
            speed.addTransientModifier(new AttributeModifier(SPEED_MODIFIER_ID,
                    "Air Nomad clothing", bonus, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (event.player.tickCount % 20 == 0) refresh(event.player);
    }

    /** Runs on both sides: the owning client applies its own jump, the server mirrors it. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        float jump = bonusFor(player).jumpBoost();
        if (jump > 0f) player.setDeltaMovement(player.getDeltaMovement().add(0, jump, 0));
    }
}
```

- [ ] **Step 6: Textures and item models (Pillow)**

`build_scripts/air/gen_air_clothing.py`:

```python
"""Pillow armor layers + item icons/models for the Air Nomad garments (Air spec §6).

    python build_scripts/air/gen_air_clothing.py

Vanilla humanoid armor UV (64x32): head box at (0,0) 8x8x8, body (16,16) 8x12x4,
right arm (40,16) 4x12x4, right leg (0,16) 4x12x4 (left limbs mirror the right).
layer_1 serves head/chest/feet pieces, layer_2 serves leggings.
Palette: yellow, orange and brown (line 378).
"""
import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ARMOR = os.path.join(ASSETS, 'textures', 'models', 'armor')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
MODEL_ITEM = os.path.join(ASSETS, 'models', 'item')

YELLOW = (232, 184, 56, 255)
ORANGE = (222, 110, 36, 255)
BROWN = (110, 72, 40, 255)
DARK_BROWN = (78, 50, 28, 255)
PALE_YELLOW = (238, 202, 72, 255)
TAN = (168, 140, 100, 255)

HEAD = (0, 0, 8, 8, 8)
BODY = (16, 16, 8, 12, 4)
ARM = (40, 16, 4, 12, 4)
LEG = (0, 16, 4, 12, 4)


def faces(box):
    u, v, w, h, d = box
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
            'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}


def rows(img, box, top, bottom, colour, sides=('right', 'front', 'left', 'back')):
    """Paint rows [top, bottom) of the given side faces of a box."""
    d = ImageDraw.Draw(img)
    for name in sides:
        x, y, w, h = faces(box)[name]
        d.rectangle([x, y + top, x + w - 1, y + min(bottom, h) - 1], fill=colour)


def cap(img, box, colour, which='top'):
    x, y, w, h = faces(box)[which]
    ImageDraw.Draw(img).rectangle([x, y, x + w - 1, y + h - 1], fill=colour)


def blank():
    return Image.new('RGBA', (64, 32), (0, 0, 0, 0))


def young_garb():
    l1, l2 = blank(), blank()
    rows(l1, BODY, 0, 12, YELLOW); cap(l1, BODY, ORANGE)       # long-sleeved yellow shirt
    rows(l1, BODY, 0, 4, ORANGE)                                # orange shawl over the shoulders
    rows(l1, BODY, 7, 8, ORANGE)                                # orange sash
    rows(l1, ARM, 0, 12, YELLOW); rows(l1, ARM, 0, 3, ORANGE); cap(l1, ARM, ORANGE)
    rows(l1, LEG, 5, 12, BROWN); cap(l1, LEG, DARK_BROWN, 'bottom')   # high boots below the knee
    rows(l2, BODY, 8, 12, BROWN)                                # waist
    rows(l2, LEG, 0, 12, BROWN); rows(l2, LEG, 0, 8, YELLOW, ('right', 'front', 'left'))  # double layer
    return l1, l2


def robes(main, trim):
    l1, l2 = blank(), blank()
    rows(l1, BODY, 0, 12, main); cap(l1, BODY, trim)
    rows(l1, BODY, 0, 12, trim, ('front',)); rows(l1, BODY, 2, 10, main, ('front',))
    rows(l1, ARM, 0, 12, main); rows(l1, ARM, 10, 12, trim)
    rows(l2, BODY, 8, 12, trim)
    rows(l2, LEG, 0, 12, main)
    return l1, l2


def nun_robes():
    l1, l2 = robes(PALE_YELLOW, ORANGE)
    rows(l1, BODY, 0, 3, ORANGE)             # shoulder mantle: the visual difference from the monk
    rows(l1, ARM, 0, 3, ORANGE)
    rows(l2, LEG, 9, 12, ORANGE)
    return l1, l2


def anointing_robe():
    l1, l2 = robes(PALE_YELLOW, PALE_YELLOW)
    for side in ('right', 'left', 'back'):   # hood covers the head except the face
        rows(l1, HEAD, 0, 8, PALE_YELLOW, (side,))
    cap(l1, HEAD, PALE_YELLOW)
    rows(l1, HEAD, 0, 2, PALE_YELLOW, ('front',))
    return l1, l2


def pilgrim_wrap():
    l1, l2 = robes(TAN, BROWN)
    rows(l1, BODY, 6, 7, BROWN)
    return l1, l2


GARMENTS = {
    'young_garb': young_garb(),
    'monk_robes': robes(ORANGE, YELLOW),
    'nun_robes': nun_robes(),
    'anointing_robe': anointing_robe(),
    'pilgrim_wrap': pilgrim_wrap(),
}

# item name -> (icon shape, main colour, trim colour)
PIECES = {
    'young_airbender_shawl': ('chest', YELLOW, ORANGE),
    'young_airbender_trousers': ('legs', YELLOW, BROWN),
    'young_airbender_boots': ('boots', BROWN, DARK_BROWN),
    'monk_robe': ('chest', ORANGE, YELLOW),
    'monk_trousers': ('legs', ORANGE, YELLOW),
    'nun_robe': ('chest', PALE_YELLOW, ORANGE),
    'nun_trousers': ('legs', PALE_YELLOW, ORANGE),
    'anointing_hood': ('hood', PALE_YELLOW, ORANGE),
    'anointing_robe': ('chest', PALE_YELLOW, PALE_YELLOW),
    'pilgrim_wrap': ('chest', TAN, BROWN),
    'pilgrim_leggings': ('legs', TAN, BROWN),
}


def icon(shape, main, trim):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if shape == 'chest':
        d.polygon([(2, 3), (6, 1), (9, 1), (13, 3), (12, 7), (11, 6), (11, 14), (4, 14), (4, 6), (3, 7)],
                  fill=main, outline=DARK_BROWN)
        d.line([5, 3, 10, 3], fill=trim)
    elif shape == 'legs':
        d.rectangle([4, 1, 11, 4], fill=trim, outline=DARK_BROWN)
        d.rectangle([4, 4, 7, 14], fill=main, outline=DARK_BROWN)
        d.rectangle([8, 4, 11, 14], fill=main, outline=DARK_BROWN)
    elif shape == 'boots':
        d.rectangle([3, 3, 6, 12], fill=main, outline=DARK_BROWN)
        d.rectangle([9, 3, 12, 12], fill=main, outline=DARK_BROWN)
        d.rectangle([2, 12, 6, 14], fill=trim)
        d.rectangle([9, 12, 13, 14], fill=trim)
    else:  # hood
        d.pieslice([2, 2, 13, 18], 180, 360, fill=main, outline=DARK_BROWN)
        d.rectangle([5, 7, 10, 10], fill=(0, 0, 0, 0))
    return img


def main():
    for folder in (TEX_ARMOR, TEX_ITEM, MODEL_ITEM):
        os.makedirs(folder, exist_ok=True)
    for name, (l1, l2) in GARMENTS.items():
        l1.save(os.path.join(TEX_ARMOR, name + '_layer_1.png'))
        l2.save(os.path.join(TEX_ARMOR, name + '_layer_2.png'))
    for name, (shape, main_c, trim) in PIECES.items():
        icon(shape, main_c, trim).save(os.path.join(TEX_ITEM, name + '.png'))
        with open(os.path.join(MODEL_ITEM, name + '.json'), 'w', encoding='utf-8') as fh:
            json.dump({'parent': 'minecraft:item/generated',
                       'textures': {'layer0': 'avatarbending:item/' + name}}, fh, indent=2)
    print('wrote', len(GARMENTS) * 2, 'armor layers and', len(PIECES), 'item icons/models')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/air/gen_air_clothing.py`
Expected: `wrote 10 armor layers and 11 item icons/models`.

- [ ] **Step 7: Lang (append to the air block)**

```json
  "item.avatarbending.young_airbender_shawl": "Young Airbender's Shawl",
  "item.avatarbending.young_airbender_trousers": "Young Airbender's Trousers",
  "item.avatarbending.young_airbender_boots": "Young Airbender's Boots",
  "item.avatarbending.monk_robe": "Monk's Robe",
  "item.avatarbending.monk_trousers": "Monk's Trousers",
  "item.avatarbending.nun_robe": "Nun's Robe",
  "item.avatarbending.nun_trousers": "Nun's Trousers",
  "item.avatarbending.anointing_hood": "Anointing Hood",
  "item.avatarbending.anointing_robe": "Anointing Robe",
  "item.avatarbending.pilgrim_wrap": "Pilgrim's Wrap",
  "item.avatarbending.pilgrim_leggings": "Pilgrim's Leggings"
```

- [ ] **Step 8: Write the GameTests**

`src/main/java/com/avatarbending/gametest/air/AirClothingGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirClothing;
import com.avatarbending.core.air.AirClothingHandler;
import com.avatarbending.item.air.AirClothingItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirClothingGameTests {

    private AirClothingGameTests() {}

    private static void wearYoungGarb(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.YOUNG_AIRBENDER_SHAWL.get()));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AirItems.YOUNG_AIRBENDER_TROUSERS.get()));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(AirItems.YOUNG_AIRBENDER_BOOTS.get()));
    }

    @GameTest(template = "empty")
    public static void youngGarbSpeedsUpAnAirbenderButNotANonBender(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(plain);
        wearYoungGarb(bender);
        wearYoungGarb(plain);

        AirClothingHandler.refresh(bender);
        AirClothingHandler.refresh(plain);

        var mod = bender.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(AirClothingHandler.SPEED_MODIFIER_ID);
        helper.assertTrue(mod != null && Math.abs(mod.getAmount() - 0.10) < 1e-6,
                "a full garb gives an airbender +10% speed");
        helper.assertTrue(plain.getAttribute(Attributes.MOVEMENT_SPEED)
                .getModifier(AirClothingHandler.SPEED_MODIFIER_ID) == null, "robes do nothing for a non-bender");

        bender.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        bender.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        bender.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        AirClothingHandler.refresh(bender);
        helper.assertTrue(bender.getAttribute(Attributes.MOVEMENT_SPEED)
                .getModifier(AirClothingHandler.SPEED_MODIFIER_ID) == null, "taking the clothes off removes it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void youngGarbAddsItsJumpOnTopOfWhateverElseAnAirbenderHas(GameTestHelper helper) {
        ServerPlayer robed = AirTestSupport.networkedPlayer(helper);
        ServerPlayer bare = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(robed);
        AirTestSupport.makeAirBender(bare);
        wearYoungGarb(robed);

        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(robed));
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(bare));

        double extra = robed.getDeltaMovement().y - bare.getDeltaMovement().y;
        helper.assertTrue(Math.abs(extra - AirClothing.fullSet(AirClothing.Garment.YOUNG_GARB).jumpBoost()) < 1e-6,
                "the garb's jump bonus is applied exactly once (got " + extra + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void monkRobesGiveAttachmentResistanceAndNunRobesMatch(GameTestHelper helper) {
        ServerPlayer monk = AirTestSupport.networkedPlayer(helper);
        ServerPlayer nun = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(monk);
        AirTestSupport.makeAirBender(nun);
        monk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.MONK_ROBE.get()));
        monk.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AirItems.MONK_TROUSERS.get()));
        nun.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.NUN_ROBE.get()));
        nun.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AirItems.NUN_TROUSERS.get()));

        float monkRes = AirClothingHandler.bonusFor(monk).attachmentResistance();
        helper.assertTrue(monkRes > 0f, "monk's robes resist attachment");
        helper.assertTrue(monkRes == AirClothingHandler.bonusFor(nun).attachmentResistance(), "nun's robes match");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nunAndMonkRobesUseDifferentTexturesAndNearZeroArmour(GameTestHelper helper) {
        ServerPlayer p = AirTestSupport.networkedPlayer(helper);
        AirClothingItem monk = (AirClothingItem) AirItems.MONK_ROBE.get();
        AirClothingItem nun = (AirClothingItem) AirItems.NUN_ROBE.get();
        String monkTex = monk.getArmorTexture(new ItemStack(monk), p, EquipmentSlot.CHEST, null);
        String nunTex = nun.getArmorTexture(new ItemStack(nun), p, EquipmentSlot.CHEST, null);
        helper.assertTrue("avatarbending:textures/models/armor/monk_robes_layer_1.png".equals(monkTex), "monk texture: " + monkTex);
        helper.assertTrue("avatarbending:textures/models/armor/nun_robes_layer_1.png".equals(nunTex), "nun texture: " + nunTex);
        helper.assertTrue(monk.getDefense() <= 1 && nun.getDefense() == monk.getDefense(),
                "there is no Air Nomad armour (R-ARMOR)");
        String legs = ((AirClothingItem) AirItems.MONK_TROUSERS.get())
                .getArmorTexture(new ItemStack(AirItems.MONK_TROUSERS.get()), p, EquipmentSlot.LEGS, null);
        helper.assertTrue(legs != null && legs.endsWith("monk_robes_layer_2.png"), "leggings use layer 2");
        helper.succeed();
    }
}
```

- [ ] **Step 9: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass (4 new `airclothinggametests.*`).

- [ ] **Step 10: Prove the tests can fail**

(a) In `AirClothingHandler.bonusFor`, delete the `if (!AirBenders.isAirBender(player)) ...` line.
Expected: `youngGarbSpeedsUpAnAirbenderButNotANonBender` FAILS. Restore.
(b) In `AirClothingItem.getArmorTexture`, replace `garment.textureName()` with `"monk_robes"`.
Expected: `nunAndMonkRobesUseDifferentTexturesAndNearZeroArmour` FAILS. Restore.
(c) In `AirClothing.fullSet`, give `NUN_ROBES` its own `new Bonus(0f, 0f, 0.15f, 0.20f, 1f)`.
Expected: `nunsRobesAreTheMonksStatLine` (JUnit) and
`monkRobesGiveAttachmentResistanceAndNunRobesMatch` FAIL. Restore.
(d) In `AirClothingHandler.onJump`, add the jump twice. Expected:
`youngGarbAddsItsJumpOnTopOfWhateverElseAnAirbenderHas` FAILS. Restore. Re-run: all PASS.

- [ ] **Step 11: runClient visual check (log only)**

Run (background, then stop it once the title screen line appears):
`python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runClient --console=plain`
Inspect `run/logs/latest.log`: no `Unable to load` / `Missing` lines mentioning
`avatarbending:textures/models/armor/` or any of the 11 item models. (Seeing the garments on a
player needs a human with a GUI; record that as the one unverified item for this task.)

- [ ] **Step 12: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/AirClothing.java src/test/java/com/avatarbending/core/air/AirClothingTest.java src/main/java/com/avatarbending/item/air/AirClothMaterial.java src/main/java/com/avatarbending/item/air/AirClothingItem.java src/main/java/com/avatarbending/core/air/AirClothingHandler.java src/main/java/com/avatarbending/registry/AirItems.java build_scripts/air/gen_air_clothing.py src/main/resources/assets/avatarbending/textures/models/armor src/main/resources/assets/avatarbending/textures/item src/main/resources/assets/avatarbending/models/item src/main/java/com/avatarbending/gametest/air/AirClothingGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git status --short
git commit -m "feat(air): Air Nomad clothing with near-zero armour and set bonuses (R-ARMOR)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 7: Spiritual awareness in the world — `AirTags` and `SpiritualAwarenessHandler`

Wires Task 3's pure model to real inventories, containers, kills, meals and gifts. Nothing here
blocks anything (line 455); it only moves the hidden score. Details:

- **Valuables** — item tags `avatarbending:air_valuables` (1 unit each: diamond, emerald, gold
  ingot, raw gold, netherite ingot, netherite scrap) and `avatarbending:air_valuables_dense`
  (9 units: the matching storage blocks). Carried = main inventory + armour + offhand.
- **Stored** — the ender chest (a container the player owns) plus every `Container` block entity
  within 8 blocks horizontally / 4 vertically. Bounded (at most 64 containers, 54 slots each) and
  throttled (every 100 ticks, cached on `AirData`). DEVIATION: vanilla has no container
  ownership, so "stored in any container the player owns" (line 508) is read as "the ender chest
  and containers near the player".
- **Kills** — `LivingDeathEvent` whose source entity is an airbender: players and villager-likes
  (`Npc`) count as PERSON, `Enemy` as MONSTER, everything else ANIMAL.
- **Meat** — `LivingEntityUseItemEvent.Finish` for an item in `avatarbending:air_meat` or whose
  `FoodProperties.isMeat()` is true. The food has already been applied when `Finish` fires
  (Forge's `LivingEntity` patch evaluates `finishUsingItem` before posting it), so the level before
  eating is `current - nutrition`. DEVIATION: the tag includes fish (canon: strict vegetarians,
  line 422); vanilla's `isMeat()` does not.
- **Gifted food** — an item a non-air player tosses (`ItemTossEvent`) is stamped with the tosser;
  when a *different* player touches it (`EntityItemPickupEvent`) meat is tagged
  `avatarbending_gifted`. DEVIATION: canon says "food gifted by a non-air NPC" (line 428); nation
  NPCs are Phase 5, so players of any non-air element count now.
- **Giving** — when another player actually picks up (`PlayerEvent.ItemPickupEvent`) valuables an
  airbender tossed, the airbender's attachment and kill score fall.
- **Meditation** — `MeditationTracker` ticked every server tick; attacking anything
  (`AttackEntityEvent`) stamps `lastAttackGameTime`.
- **Resistance** — clothing (`AirClothingHandler.bonusFor(p).attachmentResistance()`) plus the
  Air Nomad necklace carried (0.15), clamped by `AttachmentModel.clampResistance`.
- The temple-bar flag is synced to the owner whenever it flips (Plan 4C reads it server-side).

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/AirTags.java`
- Create: `src/main/resources/data/avatarbending/tags/items/air_valuables.json`
- Create: `src/main/resources/data/avatarbending/tags/items/air_valuables_dense.json`
- Create: `src/main/resources/data/avatarbending/tags/items/air_meat.json`
- Create: `src/main/java/com/avatarbending/core/air/SpiritualAwarenessHandler.java`
- Modify: `src/main/java/com/avatarbending/core/air/AirData.java` (session fields)
- Create: `src/main/java/com/avatarbending/gametest/air/AirSpiritGameTests.java`

**Interfaces:**
- Consumes: Task 3 `AttachmentModel`, `MeditationTracker`; Task 5 `AirItems.AIR_NOMAD_NECKLACE`;
  Task 6 `AirClothingHandler.bonusFor`; Task 2 `AirCapability.sync`, `AirBenders`.
- Produces:
  - `AirTags.VALUABLES`, `VALUABLES_DENSE`, `MEAT` (`TagKey<Item>`), `static boolean isMeat(ItemStack)`.
  - `AirData` session API: `MeditationTracker meditation()`, `long lastAttackGameTime()`,
    `void setLastAttackGameTime(long)`, `int cachedStoredUnits()`, `void setCachedStoredUnits(int)`.
  - `SpiritualAwarenessHandler`: constants `STORED_SCAN_INTERVAL_TICKS`, `SCAN_RADIUS`,
    `SCAN_HEIGHT`, `MAX_CONTAINERS`, `MAX_SLOTS_PER_CONTAINER`, `NECKLACE_RESISTANCE`,
    `GIFTED_TAG`, `TOSSER_UUID_KEY`, `TOSSER_ELEMENT_KEY`;
    `static int valuableUnits(ItemStack)`, `static int carriedUnits(Player)`,
    `static int storedUnits(Player)`, `static boolean carriesNecklace(Player)`,
    `static float resistance(Player)`, `static void secondTick(ServerPlayer, AirData)`,
    `static void recordKill(ServerPlayer, LivingEntity)`,
    `static AttachmentModel.KillKind kindOf(LivingEntity)`,
    `static boolean applyMeat(ServerPlayer, ItemStack, int foodLevelBefore)`,
    `static void markGiftedFood(ItemStack, String tosserElement)`,
    `static void creditGift(ServerPlayer tosser, ItemStack given)`.
    **Plan 4B/4C:** `carriedUnits` + `storedUnits` feed `SpiritualAwareness.canFlyUnassisted`.

- [ ] **Step 1: Tags**

`src/main/resources/data/avatarbending/tags/items/air_valuables.json`:

```json
{
  "replace": false,
  "values": [
    "minecraft:diamond",
    "minecraft:emerald",
    "minecraft:gold_ingot",
    "minecraft:raw_gold",
    "minecraft:netherite_ingot",
    "minecraft:netherite_scrap"
  ]
}
```

`src/main/resources/data/avatarbending/tags/items/air_valuables_dense.json`:

```json
{
  "replace": false,
  "values": [
    "minecraft:diamond_block",
    "minecraft:emerald_block",
    "minecraft:gold_block",
    "minecraft:raw_gold_block",
    "minecraft:netherite_block"
  ]
}
```

`src/main/resources/data/avatarbending/tags/items/air_meat.json`:

```json
{
  "replace": false,
  "values": [
    "minecraft:beef", "minecraft:cooked_beef",
    "minecraft:porkchop", "minecraft:cooked_porkchop",
    "minecraft:mutton", "minecraft:cooked_mutton",
    "minecraft:chicken", "minecraft:cooked_chicken",
    "minecraft:rabbit", "minecraft:cooked_rabbit", "minecraft:rabbit_stew",
    "minecraft:cod", "minecraft:cooked_cod",
    "minecraft:salmon", "minecraft:cooked_salmon",
    "minecraft:tropical_fish", "minecraft:pufferfish",
    "minecraft:rotten_flesh"
  ]
}
```

`src/main/java/com/avatarbending/core/air/AirTags.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Data-driven lists for Spiritual awareness, so server owners can retune them without code. */
public final class AirTags {
    public static final TagKey<Item> VALUABLES = tag("air_valuables");
    public static final TagKey<Item> VALUABLES_DENSE = tag("air_valuables_dense");
    public static final TagKey<Item> MEAT = tag("air_meat");

    private AirTags() {}

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(AvatarBending.MODID, path));
    }

    public static boolean isMeat(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(MEAT)) return true;
        FoodProperties food = stack.getItem().getFoodProperties();
        return food != null && food.isMeat();
    }
}
```

- [ ] **Step 2: Add the session fields to `AirData`**

In `src/main/java/com/avatarbending/core/air/AirData.java`, replace:

```java
    private final AirState state = new AirState();

    public AirState state() { return state; }
```

with:

```java
    private final AirState state = new AirState();

    // --- Session only: never serialized (Task 7, Spiritual awareness) ---
    private final MeditationTracker meditation = new MeditationTracker();
    private long lastAttackGameTime = Long.MIN_VALUE / 4;
    private int cachedStoredUnits;

    public AirState state() { return state; }

    public MeditationTracker meditation() { return meditation; }
    public long lastAttackGameTime() { return lastAttackGameTime; }
    public void setLastAttackGameTime(long gameTime) { lastAttackGameTime = gameTime; }
    public int cachedStoredUnits() { return cachedStoredUnits; }
    public void setCachedStoredUnits(int units) { cachedStoredUnits = Math.max(0, units); }
```

(`Long.MIN_VALUE / 4` means "long ago" without overflowing `now - lastAttackGameTime`.)

- [ ] **Step 3: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/air/AirSpiritGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.AttachmentModel;
import com.avatarbending.core.air.MeditationTracker;
import com.avatarbending.core.air.SpiritualAwarenessHandler;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSpiritGameTests {

    private AirSpiritGameTests() {}

    @GameTest(template = "empty")
    public static void carriedValuablesRaiseAttachmentAndPocketsOfFluffDoNot(GameTestHelper helper) {
        ServerPlayer hoarder = AirTestSupport.networkedPlayer(helper);
        ServerPlayer monk = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(hoarder);
        AirTestSupport.makeAirBender(monk);
        hoarder.getInventory().add(new ItemStack(Items.DIAMOND, 64));
        monk.getInventory().add(new ItemStack(Items.WHEAT, 64));

        for (int i = 0; i < 30; i++) {
            SpiritualAwarenessHandler.secondTick(hoarder, AirTestSupport.airData(hoarder));
            SpiritualAwarenessHandler.secondTick(monk, AirTestSupport.airData(monk));
        }

        helper.assertTrue(AirTestSupport.airData(hoarder).state().getAttachment() > 20f,
                "30 s with 64 diamonds must build attachment");
        helper.assertTrue(AirTestSupport.airData(monk).state().getAttachment() == 0f,
                "wheat is not wealth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void storageBlocksCountNineUnits(GameTestHelper helper) {
        helper.assertTrue(SpiritualAwarenessHandler.valuableUnits(new ItemStack(Items.DIAMOND_BLOCK, 2)) == 18,
                "a block of diamonds is nine diamonds");
        helper.assertTrue(SpiritualAwarenessHandler.valuableUnits(new ItemStack(Items.EMERALD, 3)) == 3, "gems count one each");
        helper.assertTrue(SpiritualAwarenessHandler.valuableUnits(new ItemStack(Items.STICK, 64)) == 0, "sticks are not wealth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nearbyChestsCountAndFarChestsDoNot(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        helper.setBlock(3, 1, 1, Blocks.CHEST);
        helper.setBlock(15, 1, 11, Blocks.CHEST);
        ((Container) helper.getBlockEntity(new BlockPos(3, 1, 1))).setItem(0, new ItemStack(Items.DIAMOND, 10));
        ((Container) helper.getBlockEntity(new BlockPos(15, 1, 11))).setItem(0, new ItemStack(Items.DIAMOND, 30));
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 1, 1, 1, 0f, 0f);

        int stored = SpiritualAwarenessHandler.storedUnits(player);

        helper.assertTrue(stored == 10, "only the chest within 8 blocks counts (got " + stored + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theEnderChestCountsAsStored(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 1, 1, 1, 0f, 0f);
        player.getEnderChestInventory().setItem(0, new ItemStack(Items.EMERALD, 5));
        helper.assertTrue(SpiritualAwarenessHandler.storedUnits(player) >= 5,
                "the ender chest is a container the player owns");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void killingCostsSharplyAndSustainedKillingBarsTheTemples(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));

        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(zombie, bender.damageSources().playerAttack(bender)));
        AirState s = AirTestSupport.airData(bender).state();
        helper.assertTrue(Math.abs(s.getAttachment() - AttachmentModel.MONSTER_KILL_COST) < 1e-4f,
                "a monster kill costs MONSTER_KILL_COST through the real death event");
        helper.assertTrue(s.getSecondsSinceLastKill() == 0, "the kill window restarts");

        for (int i = 0; i < 3; i++) {
            LivingEntity villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4 + i, 1, 4));
            MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(villager, bender.damageSources().playerAttack(bender)));
        }
        helper.assertTrue(s.isTempleBarred(), "three villager kills bar an airbender from the temples");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nonBenderKillsCostNothing(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeNonBender(plain);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(zombie, plain.damageSources().playerAttack(plain)));
        helper.assertTrue(AirTestSupport.airData(plain).state().getAttachment() == 0f,
                "attachment is an airbender's burden only");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meatCostsUnlessStarvingOrGiftedAndTheVowRemovesBoth(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirState s = AirTestSupport.airData(bender).state();

        // Through the real Finish event: food level 20 after eating cooked beef -> was 12 -> not starving.
        bender.getFoodData().setFoodLevel(20);
        ItemStack beef = new ItemStack(Items.COOKED_BEEF);
        MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(bender, beef, 0, ItemStack.EMPTY));
        helper.assertTrue(Math.abs(s.getAttachment() - AttachmentModel.MEAT_COST) < 1e-4f, "ordinary meat costs");

        helper.assertFalse(SpiritualAwarenessHandler.applyMeat(bender, new ItemStack(Items.COOKED_BEEF), 3),
                "no penalty when starving");
        ItemStack gift = new ItemStack(Items.COOKED_CHICKEN);
        SpiritualAwarenessHandler.markGiftedFood(gift, "fire");
        helper.assertFalse(SpiritualAwarenessHandler.applyMeat(bender, gift, 20),
                "no penalty for food shared by another nation");
        ItemStack airGift = new ItemStack(Items.COOKED_CHICKEN);
        SpiritualAwarenessHandler.markGiftedFood(airGift, "air");
        helper.assertTrue(SpiritualAwarenessHandler.applyMeat(bender, airGift, 20),
                "a fellow Air Nomad's meat is no exemption");

        s.setStrictVow(true);
        helper.assertTrue(SpiritualAwarenessHandler.applyMeat(bender, gift, 3),
                "the strict vow removes both exemptions");
        helper.assertTrue(SpiritualAwarenessHandler.applyMeat(bender, new ItemStack(Items.COOKED_COD), 20),
                "fish is meat (air_meat tag)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void givingValuablesAwayRelievesAttachment(GameTestHelper helper) {
        ServerPlayer tosser = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(tosser);
        AirState s = AirTestSupport.airData(tosser).state();
        s.setAttachment(50f);

        SpiritualAwarenessHandler.creditGift(tosser, new ItemStack(Items.DIAMOND, 10));

        helper.assertTrue(Math.abs(s.getAttachment() - (50f - 10 * AttachmentModel.GIVE_RELIEF_PER_UNIT)) < 1e-4f,
                "ten diamonds given away lower attachment by ten gifts' worth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tossingStampsTheTosserOnTheItem(GameTestHelper helper) {
        ServerPlayer tosser = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(tosser);
        BlockPos p = helper.absolutePos(new BlockPos(2, 1, 2));
        ItemEntity item = new ItemEntity(helper.getLevel(), p.getX(), p.getY(), p.getZ(), new ItemStack(Items.DIAMOND));

        MinecraftForge.EVENT_BUS.post(new ItemTossEvent(item, tosser));

        helper.assertTrue(item.getPersistentData().hasUUID(SpiritualAwarenessHandler.TOSSER_UUID_KEY)
                        && item.getPersistentData().getUUID(SpiritualAwarenessHandler.TOSSER_UUID_KEY).equals(tosser.getUUID()),
                "the toss is recorded so a later pickup can credit the giver");
        helper.assertTrue("air".equals(item.getPersistentData().getString(SpiritualAwarenessHandler.TOSSER_ELEMENT_KEY)),
                "the tosser's element is recorded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meditatingClearsAttachmentFasterThanTime(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        data.state().setAttachment(50f);
        for (int i = 0; i <= MeditationTracker.SETTLE_TICKS; i++) {
            data.meditation().tick(true, bender.getX(), bender.getZ(), false);
        }
        helper.assertTrue(data.meditation().isMeditating(), "precondition: meditating");

        SpiritualAwarenessHandler.secondTick(bender, data);

        float expected = 50f - AttachmentModel.DECAY_PER_SECOND - AttachmentModel.MEDITATION_RELIEF_PER_SECOND;
        helper.assertTrue(Math.abs(data.state().getAttachment() - expected) < 1e-4f,
                "one meditating second clears " + (50f - expected));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theNecklaceGivesASmallResistance(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        helper.assertTrue(SpiritualAwarenessHandler.resistance(bender) == 0f, "no necklace, no resistance");
        bender.getInventory().add(new ItemStack(AirItems.AIR_NOMAD_NECKLACE.get()));
        helper.assertTrue(Math.abs(SpiritualAwarenessHandler.resistance(bender)
                - SpiritualAwarenessHandler.NECKLACE_RESISTANCE) < 1e-6f, "carried necklace resists");
        helper.succeed();
    }
}
```

- [ ] **Step 4: Implement the handler**

`src/main/java/com/avatarbending/core/air/SpiritualAwarenessHandler.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Spiritual awareness in the world (Air spec line 97, §8 "Vegetarianism" and "The pacifism
 * constraint"). Reads the world, calls {@link AttachmentModel}. Never cancels anything.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class SpiritualAwarenessHandler {
    public static final int STORED_SCAN_INTERVAL_TICKS = 100;
    public static final int SCAN_RADIUS = 8;
    public static final int SCAN_HEIGHT = 4;
    public static final int MAX_CONTAINERS = 64;
    public static final int MAX_SLOTS_PER_CONTAINER = 54;
    public static final float NECKLACE_RESISTANCE = 0.15f;
    public static final String GIFTED_TAG = "avatarbending_gifted";
    public static final String TOSSER_UUID_KEY = "avatarbending:tosser";
    public static final String TOSSER_ELEMENT_KEY = "avatarbending:tosser_element";

    private SpiritualAwarenessHandler() {}

    // ------------------------------------------------------------------ counting

    public static int valuableUnits(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(AirTags.VALUABLES_DENSE)) return stack.getCount() * 9;
        if (stack.is(AirTags.VALUABLES)) return stack.getCount();
        return 0;
    }

    public static int carriedUnits(Player player) {
        Inventory inv = player.getInventory();
        return sum(inv.items) + sum(inv.armor) + sum(inv.offhand);
    }

    private static int sum(List<ItemStack> stacks) {
        int total = 0;
        for (ItemStack s : stacks) total += valuableUnits(s);
        return total;
    }

    /** Ender chest + containers near the player. Bounded; callers throttle it. */
    public static int storedUnits(Player player) {
        int total = 0;
        Container ender = player.getEnderChestInventory();
        for (int i = 0; i < ender.getContainerSize(); i++) total += valuableUnits(ender.getItem(i));

        Level level = player.level();
        BlockPos c = player.blockPosition();
        int scanned = 0;
        for (int cx = (c.getX() - SCAN_RADIUS) >> 4; cx <= (c.getX() + SCAN_RADIUS) >> 4; cx++) {
            for (int cz = (c.getZ() - SCAN_RADIUS) >> 4; cz <= (c.getZ() + SCAN_RADIUS) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                for (Map.Entry<BlockPos, BlockEntity> e : level.getChunk(cx, cz).getBlockEntities().entrySet()) {
                    BlockPos pos = e.getKey();
                    if (Math.abs(pos.getX() - c.getX()) > SCAN_RADIUS
                            || Math.abs(pos.getZ() - c.getZ()) > SCAN_RADIUS
                            || Math.abs(pos.getY() - c.getY()) > SCAN_HEIGHT) continue;
                    if (!(e.getValue() instanceof Container container)) continue;
                    if (++scanned > MAX_CONTAINERS) return total;
                    int slots = Math.min(container.getContainerSize(), MAX_SLOTS_PER_CONTAINER);
                    for (int i = 0; i < slots; i++) total += valuableUnits(container.getItem(i));
                }
            }
        }
        return total;
    }

    public static boolean carriesNecklace(Player player) {
        Inventory inv = player.getInventory();
        for (List<ItemStack> part : List.of(inv.items, inv.armor, inv.offhand)) {
            for (ItemStack s : part) if (s.is(AirItems.AIR_NOMAD_NECKLACE.get())) return true;
        }
        return false;
    }

    public static float resistance(Player player) {
        float r = AirClothingHandler.bonusFor(player).attachmentResistance();
        if (carriesNecklace(player)) r += NECKLACE_RESISTANCE;
        return AttachmentModel.clampResistance(r);
    }

    // ------------------------------------------------------------------ the clock

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!AirBenders.isAirBender(player)) return;
        AirData.of(player).ifPresent(data -> {
            long now = player.level().getGameTime();
            data.meditation().tick(player.isShiftKeyDown(), player.getX(), player.getZ(),
                    now - data.lastAttackGameTime() < MeditationTracker.ATTACK_GRACE_TICKS);
            if (player.tickCount % STORED_SCAN_INTERVAL_TICKS == 0) {
                data.setCachedStoredUnits(storedUnits(player));
            }
            if (player.tickCount % 20 == 0) secondTick(player, data);
        });
    }

    /** One second of Spiritual awareness. Public so GameTests drive the exact production step. */
    public static void secondTick(ServerPlayer player, AirData data) {
        AirState s = data.state();
        boolean barred = s.isTempleBarred();
        AttachmentModel.tickSecond(s, carriedUnits(player), data.cachedStoredUnits(),
                data.meditation().isMeditating(), resistance(player));
        if (barred != s.isTempleBarred()) AirCapability.sync(player);
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AirData.of(player).ifPresent(d -> d.setLastAttackGameTime(player.level().getGameTime()));
        }
    }

    // ------------------------------------------------------------------ kills

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (killer == event.getEntity() || !AirBenders.isAirBender(killer)) return;
        recordKill(killer, event.getEntity());
    }

    public static void recordKill(ServerPlayer killer, LivingEntity victim) {
        AirData.of(killer).ifPresent(d -> {
            boolean barred = d.state().isTempleBarred();
            AttachmentModel.onKill(d.state(), kindOf(victim));
            if (barred != d.state().isTempleBarred()) AirCapability.sync(killer);
        });
    }

    public static AttachmentModel.KillKind kindOf(LivingEntity victim) {
        if (victim instanceof Player || victim instanceof Npc) return AttachmentModel.KillKind.PERSON;
        if (victim instanceof Enemy) return AttachmentModel.KillKind.MONSTER;
        return AttachmentModel.KillKind.ANIMAL;
    }

    // ------------------------------------------------------------------ meat

    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !AirBenders.isAirBender(player)) return;
        ItemStack eaten = event.getItem();
        if (!AirTags.isMeat(eaten)) return;
        FoodProperties food = eaten.getItem().getFoodProperties();
        // Finish fires after the food was applied (see task text), so undo it to get "before".
        int before = player.getFoodData().getFoodLevel() - (food == null ? 0 : food.getNutrition());
        applyMeat(player, eaten, Math.max(0, before));
    }

    public static boolean applyMeat(ServerPlayer player, ItemStack eaten, int foodLevelBefore) {
        if (!AirTags.isMeat(eaten)) return false;
        boolean gifted = eaten.hasTag() && eaten.getTag().getBoolean(GIFTED_TAG);
        float res = resistance(player);
        return AirData.of(player)
                .map(d -> AttachmentModel.onAteMeat(d.state(), foodLevelBefore, gifted, res))
                .orElse(false);
    }

    // ------------------------------------------------------------------ gifts

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        CompoundTag data = event.getEntity().getPersistentData();
        Player tosser = event.getPlayer();
        data.putUUID(TOSSER_UUID_KEY, tosser.getUUID());
        String element = BenderData.of(tosser).resolve()
                .map(d -> d.state().getElement()).orElse(Element.NONE).getSerializedName();
        data.putString(TOSSER_ELEMENT_KEY, element);
    }

    /** Before pickup: meat tossed by someone else of another nation becomes "gifted". */
    @SubscribeEvent
    public static void onTouchItem(EntityItemPickupEvent event) {
        ItemEntity item = event.getItem();
        CompoundTag data = item.getPersistentData();
        if (!data.hasUUID(TOSSER_UUID_KEY)) return;
        if (data.getUUID(TOSSER_UUID_KEY).equals(event.getEntity().getUUID())) return;
        markGiftedFood(item.getItem(), data.getString(TOSSER_ELEMENT_KEY));
    }

    /** After a real pickup by someone else: credit the airbender who gave it away. */
    @SubscribeEvent
    public static void onPickedUp(PlayerEvent.ItemPickupEvent event) {
        CompoundTag data = event.getOriginalEntity().getPersistentData();
        if (!data.hasUUID(TOSSER_UUID_KEY)) return;
        UUID tosserId = data.getUUID(TOSSER_UUID_KEY);
        if (tosserId.equals(event.getEntity().getUUID())) return;
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        ServerPlayer tosser = level.getServer().getPlayerList().getPlayer(tosserId);
        if (tosser != null) creditGift(tosser, event.getStack());
    }

    public static void markGiftedFood(ItemStack stack, String tosserElement) {
        if (AirTags.isMeat(stack) && !Element.AIR.getSerializedName().equals(tosserElement)) {
            stack.getOrCreateTag().putBoolean(GIFTED_TAG, true);
        }
    }

    public static void creditGift(ServerPlayer tosser, ItemStack given) {
        if (!AirBenders.isAirBender(tosser)) return;
        int units = valuableUnits(given);
        if (units <= 0) return;
        AirData.of(tosser).ifPresent(d -> {
            boolean barred = d.state().isTempleBarred();
            AttachmentModel.onGave(d.state(), units);
            if (barred != d.state().isTempleBarred()) AirCapability.sync(tosser);
        });
    }
}
```

Untested plumbing (headless players are not in the level's player list): the `getPlayerList()`
lookup in `onPickedUp` and the `EntityItemPickupEvent` guard in `onTouchItem`. Everything they
call is tested.

- [ ] **Step 5: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass (11 new `airspiritgametests.*`).

- [ ] **Step 6: Prove the tests can fail**

(a) In `storedUnits`, delete the three-line distance `continue`. Expected:
`nearbychestscountandfarchestsdonot` FAILS (40 instead of 10). Restore.
(b) In `onDeath`, delete `|| !AirBenders.isAirBender(killer)`. Expected:
`nonbenderkillscostnothing` FAILS. Restore.
(c) In `onFinishEating`, replace the whole `int before = ...;` statement with `int before = 0;`.
Expected: `meatcostsunlessstarvingorgiftedandthevowremovesboth` FAILS (the ordinary meal now
reads as starving, so it costs nothing). Restore.
(d) In `markGiftedFood`, delete `&& !Element.AIR.getSerializedName().equals(tosserElement)`.
Expected: the same test FAILS at "a fellow Air Nomad's meat is no exemption". Restore.
(e) In `resistance`, delete the necklace line. Expected: `thenecklacegivesasmallresistance`
FAILS. Restore. Re-run: all PASS.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/AirTags.java src/main/resources/data/avatarbending/tags/items/air_valuables.json src/main/resources/data/avatarbending/tags/items/air_valuables_dense.json src/main/resources/data/avatarbending/tags/items/air_meat.json src/main/java/com/avatarbending/core/air/SpiritualAwarenessHandler.java src/main/java/com/avatarbending/core/air/AirData.java src/main/java/com/avatarbending/gametest/air/AirSpiritGameTests.java
git commit -m "feat(air): Spiritual awareness reads valuables, kills, meat, gifts and meditation

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 8: Body passives — air cushion, heat regulation, enhanced agility, reed in the wind

Air spec §2 passives table (lines 92-104):

| Passive | Line | Implementation |
|---|---|---|
| **Air cushion** | 100 | `LivingFallEvent` for an airbender is cancelled at any chi. For any other falling entity, the first airbender within 6 blocks who can pay 3 chi catches it (event cancelled, chi spent). |
| **Heat regulation** | 101 | Frozen ticks reset to 0 every tick (powder snow included); freezing damage (`DamageTypeTags.IS_FREEZING`) cancelled. |
| **Enhanced agility** | 99 | Permanent step height +0.5 (`ForgeMod.STEP_HEIGHT_ADDITION`), movement speed +10%, jump +0.1 velocity; fall distance is covered by the air cushion (fall damage is already fully negated, so no separate fall-distance bonus is needed — noted, not dropped). **Dodge window that grows with fight length**: 5% at the first blow, +1% per second of continuous fight, capped at 35%; the fight ends after 10 s without a blow either way. |
| **Reed in the wind** | 102 | While the airbender has not attacked for 3 s, each incoming melee swing may whiff (event cancelled) at an escalating rate: 20%, 35%, 50%, 65%, 80% cap. The streak resets when the airbender attacks. **Non-lethal**: a whiff harms no one. |

Agility and reed act only against a living attacker (not fire, lava, fall, `/kill`). The jump
bonus runs on both sides because the owning client simulates its own jump (its `BenderData` is
synced). Speed and step height are attribute modifiers, which vanilla syncs to the owning client.
The chi-cost numbers are CONSTANT.

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/AgilityModel.java`
- Create: `src/main/java/com/avatarbending/core/air/ReedInTheWind.java`
- Create: `src/main/java/com/avatarbending/core/air/Evasion.java`
- Create: `src/main/java/com/avatarbending/core/air/AirCushion.java`
- Test: `src/test/java/com/avatarbending/core/air/AirPassiveRulesTest.java`
- Create: `src/main/java/com/avatarbending/core/air/AirPassivesHandler.java`
- Modify: `src/main/java/com/avatarbending/core/air/AirData.java` (combat session fields)
- Create: `src/main/java/com/avatarbending/gametest/air/AirPassivesGameTests.java`

**Interfaces:**
- Consumes: Task 2 `AirBenders`, `AirData`, `AirTestSupport`; Task 7
  `AirData.lastAttackGameTime()` (set by `SpiritualAwarenessHandler.onAttackEntity`).
- Produces:
  - `AgilityModel`: `STEP_HEIGHT_BONUS`, `SPEED_BONUS`, `JUMP_BOOST`, `DODGE_BASE`,
    `DODGE_PER_SECOND`, `DODGE_MAX`, `COMBAT_TIMEOUT_TICKS`; `static float dodgeChance(int)`,
    `static int fightSeconds(long combatStart, long lastCombat, long now)`,
    `static long nextCombatStart(long combatStart, long lastCombat, long now)`.
  - `ReedInTheWind`: `PASSIVE_AFTER_TICKS`, `BASE`, `PER_STREAK`, `MAX`;
    `static boolean isPassive(long lastAttack, long now)`, `static float whiffChance(int streak)`.
  - `Evasion.Outcome { HIT, WHIFF, DODGE }`, `static Outcome decide(boolean melee, boolean passive,
    int reedStreak, int fightSeconds, float reedRoll, float dodgeRoll)`.
  - `AirCushion`: `CATCH_RADIUS`, `CATCH_CHI_COST`, `CATCH_MIN_FALL`,
    `static boolean worthCatching(float fallDistance)`.
  - `AirData`: `long combatStartGameTime()`, `long lastCombatGameTime()`, `void markCombat(long)`,
    `int reedStreak()`, `void setReedStreak(int)`.
  - `AirPassivesHandler`: `STEP_MODIFIER_ID`, `SPEED_MODIFIER_ID`; `static void heatTick(Player)`,
    `static void refreshAgility(Player, boolean enabled)`,
    `static boolean tryCatch(ServerPlayer catcher, LivingEntity falling, float distance)`,
    `static Evasion.Outcome evade(ServerPlayer, AirData, boolean melee, long now, float reedRoll, float dodgeRoll)`.

- [ ] **Step 1: Write the failing JUnit test**

`src/test/java/com/avatarbending/core/air/AirPassiveRulesTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirPassiveRulesTest {

    @Test
    void theDodgeWindowGrowsTheLongerAFightRuns() {
        assertEquals(AgilityModel.DODGE_BASE, AgilityModel.dodgeChance(0), 1e-6f);
        assertTrue(AgilityModel.dodgeChance(20) > AgilityModel.dodgeChance(5), "line 99: grows, rather than shrinking");
        assertEquals(AgilityModel.DODGE_MAX, AgilityModel.dodgeChance(10_000), 1e-6f);
        assertEquals(AgilityModel.DODGE_BASE, AgilityModel.dodgeChance(-7), 1e-6f);
    }

    @Test
    void aFightLastsUntilTenQuietSeconds() {
        long start = AgilityModel.nextCombatStart(-1, Long.MIN_VALUE / 4, 1000);
        assertEquals(1000, start, "the first blow starts a fight");
        assertEquals(1000, AgilityModel.nextCombatStart(start, 1100, 1200), "blows 5 s apart continue it");
        assertEquals(5, AgilityModel.fightSeconds(1000, 1100, 1100));
        assertEquals(0, AgilityModel.fightSeconds(1000, 1100, 1100 + AgilityModel.COMBAT_TIMEOUT_TICKS + 1),
                "ten quiet seconds end the fight");
        assertEquals(5000, AgilityModel.nextCombatStart(1000, 1100, 5000), "a new fight starts fresh");
    }

    @Test
    void reedInTheWindEscalatesAndCaps() {
        assertEquals(ReedInTheWind.BASE, ReedInTheWind.whiffChance(0), 1e-6f);
        assertTrue(ReedInTheWind.whiffChance(2) > ReedInTheWind.whiffChance(1));
        assertEquals(ReedInTheWind.MAX, ReedInTheWind.whiffChance(50), 1e-6f);
        assertTrue(ReedInTheWind.MAX < 1f, "never a perfect wall");
    }

    @Test
    void reedOnlyWhileNotAttacking() {
        assertFalse(ReedInTheWind.isPassive(1000, 1000 + ReedInTheWind.PASSIVE_AFTER_TICKS - 1));
        assertTrue(ReedInTheWind.isPassive(1000, 1000 + ReedInTheWind.PASSIVE_AFTER_TICKS));
    }

    @Test
    void evasionPrefersReedForPassiveMeleeThenDodge() {
        assertEquals(Evasion.Outcome.WHIFF, Evasion.decide(true, true, 0, 0, 0.1f, 0.99f));
        assertEquals(Evasion.Outcome.HIT, Evasion.decide(true, true, 0, 0, 0.3f, 0.99f));
        assertEquals(Evasion.Outcome.DODGE, Evasion.decide(true, false, 0, 0, 0.0f, 0.01f),
                "an attacking airbender gets no reed, but can still dodge");
        assertEquals(Evasion.Outcome.HIT, Evasion.decide(false, true, 9, 0, 0.0f, 0.99f),
                "reed is melee only: projectiles are not swings");
        assertEquals(Evasion.Outcome.HIT, Evasion.decide(true, true, 0, 0, Float.NaN, Float.NaN),
                "a garbage roll never evades");
    }

    @Test
    void theCushionIgnoresHops() {
        assertFalse(AirCushion.worthCatching(1.5f));
        assertTrue(AirCushion.worthCatching(AirCushion.CATCH_MIN_FALL));
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.AirPassiveRulesTest" --console=plain`
Expected: compilation FAILS.

- [ ] **Step 2: Implement the pure rules**

`src/main/java/com/avatarbending/core/air/AgilityModel.java`:

```java
package com.avatarbending.core.air;

/** Enhanced agility (Air spec line 99). Pure. Numbers are CONSTANT. */
public final class AgilityModel {
    public static final double STEP_HEIGHT_BONUS = 0.5;
    public static final double SPEED_BONUS = 0.10;   // MULTIPLY_BASE
    public static final double JUMP_BOOST = 0.1;     // blocks/tick of extra upward velocity
    public static final float DODGE_BASE = 0.05f;
    public static final float DODGE_PER_SECOND = 0.01f;
    public static final float DODGE_MAX = 0.35f;
    public static final int COMBAT_TIMEOUT_TICKS = 200;

    private AgilityModel() {}

    /** "A dodge window that grows the longer a fight runs, rather than shrinking." */
    public static float dodgeChance(int fightSeconds) {
        return Math.min(DODGE_MAX, DODGE_BASE + DODGE_PER_SECOND * Math.max(0, fightSeconds));
    }

    public static int fightSeconds(long combatStart, long lastCombat, long now) {
        if (combatStart < 0 || now - lastCombat > COMBAT_TIMEOUT_TICKS) return 0;
        return (int) Math.max(0, (now - combatStart) / 20);
    }

    public static long nextCombatStart(long combatStart, long lastCombat, long now) {
        return (combatStart < 0 || now - lastCombat > COMBAT_TIMEOUT_TICKS) ? now : combatStart;
    }
}
```

`src/main/java/com/avatarbending/core/air/ReedInTheWind.java`:

```java
package com.avatarbending.core.air;

/**
 * Reed in the wind (Air spec line 102): "so agile they match and avoid an opponent's movements
 * perfectly"; while not attacking, melee swings whiff at an escalating rate. Non-lethal version
 * only (line 102 / §10). Pure. Numbers are CONSTANT.
 */
public final class ReedInTheWind {
    public static final int PASSIVE_AFTER_TICKS = 60;
    public static final float BASE = 0.2f;
    public static final float PER_STREAK = 0.15f;
    public static final float MAX = 0.8f;

    private ReedInTheWind() {}

    public static boolean isPassive(long lastAttackGameTime, long now) {
        return now - lastAttackGameTime >= PASSIVE_AFTER_TICKS;
    }

    public static float whiffChance(int streak) {
        return Math.min(MAX, BASE + PER_STREAK * Math.max(0, streak));
    }
}
```

`src/main/java/com/avatarbending/core/air/Evasion.java`:

```java
package com.avatarbending.core.air;

/** Combines Reed in the wind and the agility dodge into one incoming-blow decision. Pure. */
public final class Evasion {
    public enum Outcome { HIT, WHIFF, DODGE }

    private Evasion() {}

    public static Outcome decide(boolean melee, boolean passive, int reedStreak, int fightSeconds,
                                 float reedRoll, float dodgeRoll) {
        if (melee && passive && roll(reedRoll) < ReedInTheWind.whiffChance(reedStreak)) return Outcome.WHIFF;
        if (roll(dodgeRoll) < AgilityModel.dodgeChance(fightSeconds)) return Outcome.DODGE;
        return Outcome.HIT;
    }

    /** Non-finite rolls count as the worst roll (1), so garbage never evades. */
    private static float roll(float r) {
        if (!Float.isFinite(r)) return 1f;
        return Math.max(0f, Math.min(1f, r));
    }
}
```

`src/main/java/com/avatarbending/core/air/AirCushion.java`:

```java
package com.avatarbending.core.air;

/** Air cushion (Air spec line 100): "nearby falling entities are caught if chi allows". Pure. CONSTANT. */
public final class AirCushion {
    public static final double CATCH_RADIUS = 6.0;
    public static final float CATCH_CHI_COST = 3f;
    /** Vanilla fall damage starts after 3 blocks. */
    public static final float CATCH_MIN_FALL = 3f;

    private AirCushion() {}

    public static boolean worthCatching(float fallDistance) {
        return fallDistance >= CATCH_MIN_FALL;
    }
}
```

Run the Step 1 command. Expected: PASS (6 tests).

- [ ] **Step 3: Add combat session fields to `AirData`**

In `src/main/java/com/avatarbending/core/air/AirData.java`, replace:

```java
    public void setCachedStoredUnits(int units) { cachedStoredUnits = Math.max(0, units); }
```

with:

```java
    public void setCachedStoredUnits(int units) { cachedStoredUnits = Math.max(0, units); }

    // --- Session only (Task 8, agility + reed in the wind) ---
    private long combatStartGameTime = -1L;
    private long lastCombatGameTime = Long.MIN_VALUE / 4;
    private int reedStreak;

    public long combatStartGameTime() { return combatStartGameTime; }
    public long lastCombatGameTime() { return lastCombatGameTime; }

    public void markCombat(long now) {
        combatStartGameTime = AgilityModel.nextCombatStart(combatStartGameTime, lastCombatGameTime, now);
        lastCombatGameTime = now;
    }

    public int reedStreak() { return reedStreak; }
    public void setReedStreak(int streak) { reedStreak = Math.max(0, streak); }
```

- [ ] **Step 4: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/air/AirPassivesGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AgilityModel;
import com.avatarbending.core.air.AirCushion;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirPassivesHandler;
import com.avatarbending.core.air.Evasion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirPassivesGameTests {

    private AirPassivesGameTests() {}

    @GameTest(template = "empty")
    public static void anAirbenderNeverTakesFallDamage(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        BenderState state = AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(plain);
        state.chi().spend(state.chi().get()); // "at any chi" - even empty

        helper.assertTrue(ForgeHooks.onLivingFall(bender, 40f, 1f) == null,
                "the real LivingFallEvent is cancelled for an airbender with zero chi");
        helper.assertTrue(ForgeHooks.onLivingFall(plain, 40f, 1f) != null, "a non-bender still falls");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCushionCatchesANearbyFallerOnlyIfChiAllows(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        LivingEntity near = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 2));
        LivingEntity far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(14, 1, 10));
        float chi = state.chi().get();

        helper.assertTrue(AirPassivesHandler.tryCatch(bender, near, 10f), "a nearby fall is caught");
        helper.assertTrue(Math.abs(chi - AirCushion.CATCH_CHI_COST - state.chi().get()) < 1e-4f, "and costs chi");
        helper.assertFalse(AirPassivesHandler.tryCatch(bender, far, 10f), "beyond CATCH_RADIUS nobody is caught");
        helper.assertFalse(AirPassivesHandler.tryCatch(bender, near, 1f), "hops are not falls");

        state.chi().spend(state.chi().get());
        helper.assertFalse(AirPassivesHandler.tryCatch(bender, near, 10f), "no chi, no catch");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heatRegulationThawsAndBlocksFreezing(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(plain);
        bender.setTicksFrozen(200);

        AirPassivesHandler.heatTick(bender);

        helper.assertTrue(bender.getTicksFrozen() == 0, "an airbender does not freeze");
        helper.assertFalse(ForgeHooks.onPlayerAttack(bender, bender.damageSources().freeze(), 1f),
                "freezing damage is cancelled for an airbender");
        helper.assertTrue(ForgeHooks.onPlayerAttack(plain, plain.damageSources().freeze(), 1f),
                "and not for anyone else");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void agilityModifiersForAirbendersOnly(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        float vanillaStep = bender.getStepHeight();

        AirPassivesHandler.refreshAgility(bender, true);
        helper.assertTrue(Math.abs(bender.getStepHeight() - vanillaStep - AgilityModel.STEP_HEIGHT_BONUS) < 1e-4,
                "step height +0.5 through Forge's attribute");
        helper.assertTrue(bender.getAttribute(Attributes.MOVEMENT_SPEED)
                .getModifier(AirPassivesHandler.SPEED_MODIFIER_ID) != null, "speed bonus present");

        AirPassivesHandler.refreshAgility(bender, false);
        helper.assertTrue(bender.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get())
                .getModifier(AirPassivesHandler.STEP_MODIFIER_ID) == null, "removed when no longer an airbender");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airbendersJumpHigher(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(plain);

        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(bender));
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(plain));

        double extra = bender.getDeltaMovement().y - plain.getDeltaMovement().y;
        helper.assertTrue(Math.abs(extra - AgilityModel.JUMP_BOOST) < 1e-6, "jump +0.1 (got " + extra + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reedInTheWindEscalatesAndResetsWhenTheAirbenderAttacks(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirData data = AirTestSupport.airData(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        long now = helper.getLevel().getGameTime();

        helper.assertTrue(AirPassivesHandler.evade(bender, data, true, now, 0.25f, 0.99f) == Evasion.Outcome.HIT,
                "first swing: 20% whiff, roll 0.25 hits");
        helper.assertTrue(AirPassivesHandler.evade(bender, data, true, now, 0.25f, 0.99f) == Evasion.Outcome.WHIFF,
                "second swing: the same roll now whiffs (35%)");

        MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(bender, zombie));
        helper.assertTrue(data.reedStreak() == 0, "attacking resets the streak");
        helper.assertTrue(AirPassivesHandler.evade(bender, data, true, now, 0.0f, 0.99f) == Evasion.Outcome.HIT,
                "an airbender who just attacked is not a reed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reedInTheWindThroughTheRealEventIsNonLethal(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        float zombieHealth = zombie.getHealth();

        int whiffed = 0, landed = 0;
        for (int i = 0; i < 60; i++) {
            if (ForgeHooks.onPlayerAttack(bender, bender.damageSources().mobAttack(zombie), 2f)) landed++;
            else whiffed++;
        }

        helper.assertTrue(whiffed > 0, "some swings whiff through the real LivingAttackEvent");
        helper.assertTrue(landed > 0, "never a perfect wall");
        helper.assertTrue(zombie.getHealth() == zombieHealth, "a whiff harms no one (non-lethal)");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Implement the handler**

`src/main/java/com/avatarbending/core/air/AirPassivesHandler.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;
import java.util.UUID;

/** Air cushion, heat regulation, enhanced agility, reed in the wind (Air spec lines 99-102). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirPassivesHandler {
    public static final UUID STEP_MODIFIER_ID = UUID.fromString("0f3c2b7e-4a1d-4c55-8e0b-6a2f9d1c3e11");
    public static final UUID SPEED_MODIFIER_ID = UUID.fromString("7d2e9a41-5b3c-4f60-9c1a-2e8b4f6d0a22");

    private AirPassivesHandler() {}

    // ------------------------------------------------------------------ air cushion

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player player && AirBenders.isAirBender(player)) {
            event.setCanceled(true); // at any chi (line 100)
            return;
        }
        if (entity.level().isClientSide || !AirCushion.worthCatching(event.getDistance())) return;
        for (ServerPlayer catcher : entity.level().getEntitiesOfClass(ServerPlayer.class,
                entity.getBoundingBox().inflate(AirCushion.CATCH_RADIUS))) {
            if (tryCatch(catcher, entity, event.getDistance())) {
                event.setCanceled(true);
                return;
            }
        }
    }

    /** One airbender tries to cushion one faller. Public seam for GameTests. */
    public static boolean tryCatch(ServerPlayer catcher, LivingEntity falling, float distance) {
        if (catcher == falling || !AirCushion.worthCatching(distance)) return false;
        if (catcher.distanceToSqr(falling) > AirCushion.CATCH_RADIUS * AirCushion.CATCH_RADIUS) return false;
        Optional<BenderState> bender = AirBenders.airBenderState(catcher);
        return bender.isPresent() && bender.get().chi().spend(AirCushion.CATCH_CHI_COST);
    }

    // ------------------------------------------------------------------ tick: heat + agility

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        boolean air = AirBenders.isAirBender(player);
        if (air) heatTick(player);
        if (player.tickCount % 20 == 0) refreshAgility(player, air);
    }

    /** Heat regulation (line 101): breathing keeps an airbender warm. */
    public static void heatTick(Player player) {
        if (player.getTicksFrozen() > 0) player.setTicksFrozen(0);
    }

    public static void refreshAgility(Player player, boolean enabled) {
        apply(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_MODIFIER_ID, "Air agility step",
                enabled, AgilityModel.STEP_HEIGHT_BONUS, AttributeModifier.Operation.ADDITION);
        apply(player, Attributes.MOVEMENT_SPEED, SPEED_MODIFIER_ID, "Air agility speed",
                enabled, AgilityModel.SPEED_BONUS, AttributeModifier.Operation.MULTIPLY_BASE);
    }

    private static void apply(Player player, Attribute attribute, UUID id, String name,
                              boolean enabled, double amount, AttributeModifier.Operation op) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        boolean present = instance.getModifier(id) != null;
        if (enabled && !present) instance.addTransientModifier(new AttributeModifier(id, name, amount, op));
        else if (!enabled && present) instance.removeModifier(id);
    }

    /** Both sides: the owning client simulates its own jump. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player && AirBenders.isAirBender(player)) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, AgilityModel.JUMP_BOOST, 0));
        }
    }

    // ------------------------------------------------------------------ incoming blows

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !AirBenders.isAirBender(player)) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FREEZING)) {   // heat regulation
            event.setCanceled(true);
            return;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == player) return;
        boolean melee = source.getDirectEntity() == attacker && !source.is(DamageTypeTags.IS_PROJECTILE);
        AirData.of(player).ifPresent(data -> {
            Evasion.Outcome outcome = evade(player, data, melee, player.level().getGameTime(),
                    player.getRandom().nextFloat(), player.getRandom().nextFloat());
            if (outcome != Evasion.Outcome.HIT) event.setCanceled(true);
        });
    }

    /** Decision + bookkeeping for one incoming blow. Public seam for deterministic GameTests. */
    public static Evasion.Outcome evade(ServerPlayer player, AirData data, boolean melee, long now,
                                        float reedRoll, float dodgeRoll) {
        data.markCombat(now);
        int fight = AgilityModel.fightSeconds(data.combatStartGameTime(), data.lastCombatGameTime(), now);
        boolean passive = ReedInTheWind.isPassive(data.lastAttackGameTime(), now);
        Evasion.Outcome outcome = Evasion.decide(melee, passive, data.reedStreak(), fight, reedRoll, dodgeRoll);
        if (melee && passive) data.setReedStreak(data.reedStreak() + 1);
        return outcome;
    }

    /** The airbender swings: reed streak resets, the fight continues. */
    @SubscribeEvent
    public static void onBenderAttacks(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        AirData.of(player).ifPresent(data -> {
            data.setReedStreak(0);
            data.markCombat(player.level().getGameTime());
        });
    }
}
```

Untested plumbing: the `getEntitiesOfClass(ServerPlayer...)` catcher search in `onFall` (headless
players are not in the level). `tryCatch`, which it calls, is tested.

- [ ] **Step 6: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass (7 new `airpassivesgametests.*`; Task 6's jump test still
passes because it compares two airbenders).

- [ ] **Step 7: Prove the tests can fail**

(a) In `onFall`, move the air-bender cancel behind a `chi > 0` check
(`&& AirBenders.airBenderState(player).get().chi().get() > 0`). Expected:
`anairbendernevertakesfalldamage` FAILS ("at any chi"). Restore.
(b) In `tryCatch`, delete the distance check. Expected:
`thecushioncatchesanearbyfalleronlyifchiallows` FAILS. Restore.
(c) In `onAttacked`, delete the `IS_FREEZING` branch. Expected:
`heatregulationthawsandblocksfreezing` FAILS. Restore.
(d) In `evade`, delete `if (melee && passive) data.setReedStreak(...)`. Expected:
`reedinthewindescalatesandresetswhentheairbenderattacks` FAILS (no escalation). Restore.
(e) In `ReedInTheWind`, set `MAX = 1f` and `BASE = 1f`. Expected:
`reedInTheWindEscalatesAndCaps` (JUnit) and `reedinthewindthroughtherealeventisnonlethal`
("never a perfect wall") FAIL. Restore. Re-run: all PASS.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/AgilityModel.java src/main/java/com/avatarbending/core/air/ReedInTheWind.java src/main/java/com/avatarbending/core/air/Evasion.java src/main/java/com/avatarbending/core/air/AirCushion.java src/test/java/com/avatarbending/core/air/AirPassiveRulesTest.java src/main/java/com/avatarbending/core/air/AirPassivesHandler.java src/main/java/com/avatarbending/core/air/AirData.java src/main/java/com/avatarbending/gametest/air/AirPassivesGameTests.java
git commit -m "feat(air): air cushion, heat regulation, enhanced agility and reed in the wind

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 9: Hypersensitivity and "people unused to fighting air"

**Hypersensitivity** (Air spec line 98): "incoming attacks from outside the field of view are
telegraphed by a directional air-ripple cue. Strength scales with a shaved head... and drops
indoors." Server-authoritative detection every 5 ticks for each airbender: hostile mobs whose
target is the airbender, and projectiles moving toward them, within range, **outside a 140° view
cone**. Strength: hair 0.4, forehead shaved 0.7, fully shaved 1.0; indoors (no sky above the eyes)
x0.5. Range = 4 + 12 x strength blocks (shaved outdoors: 16; hair indoors: 6.4). The nearest threat
sends one small S2C cue (relative yaw, intensity, projectile flag) at most every 10 ticks. The
client draws a short-lived arc of dots around the crosshair in that direction, expanding outward
like a ripple; time advances on `ClientTickEvent` (controller rule).

**People unused to fighting air** (line 103): "first-encounter hostile mobs and nation NPCs
mis-track air abilities briefly". Pure bookkeeping (`UnusedToAir`) + an MC hook
(`AirEncounters.onAirAbilityHit`) that **Plan 4B's abilities call**; nothing in 4A calls it
outside tests. A hostile mob struck by airbending within 10 s of its first ever air encounter drops
its target, stops pathing, looks the wrong way, and cannot re-target that airbender for 1.5 s
(`LivingChangeTargetEvent` cancelled). After the window it has learned. DEVIATION: nation NPCs are
Phase 5; only mobs now.

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/Hypersensitivity.java`
- Create: `src/main/java/com/avatarbending/core/air/UnusedToAir.java`
- Test: `src/test/java/com/avatarbending/core/air/HypersensitivityTest.java`
- Test: `src/test/java/com/avatarbending/core/air/UnusedToAirTest.java`
- Create: `src/main/java/com/avatarbending/core/air/HypersensitivityHandler.java`
- Create: `src/main/java/com/avatarbending/core/air/AirEncounters.java`
- Create: `src/main/java/com/avatarbending/network/air/SAirCuePacket.java`
- Create: `src/main/java/com/avatarbending/client/air/HypersensitivityHud.java`
- Create: `src/main/java/com/avatarbending/client/air/AirClientSetup.java`
- Modify: `src/main/java/com/avatarbending/core/air/AirData.java` (cue cooldown field)
- Modify: `src/main/java/com/avatarbending/network/Net.java` (append 1 `registerMessage` to the air block)
- Create: `src/main/java/com/avatarbending/gametest/air/AirSensesGameTests.java`

**Interfaces:**
- Consumes: Task 1 `HeadStyle`; Task 2 `AirData`, `AirBenders`, `AirTestSupport`, `Net` air block.
- Produces:
  - `Hypersensitivity`: `NONE_STRENGTH`, `FOREHEAD_STRENGTH`, `SHAVED_STRENGTH`, `INDOOR_FACTOR`,
    `BASE_RANGE`, `RANGE_PER_STRENGTH`, `FOV_HALF_ANGLE_DEGREES`, `SCAN_INTERVAL_TICKS`,
    `CUE_COOLDOWN_TICKS`; `static float strength(HeadStyle, boolean indoors)`,
    `static double range(float)`, `static float bearingYawDegrees(double dx, double dz)`,
    `static float wrapDegrees(float)`, `static float relativeYawDegrees(float viewYaw, double dx, double dz)`,
    `static boolean outsideView(float relativeYaw)`,
    `static boolean approaching(double vx, double vy, double vz, double toX, double toY, double toZ)`,
    `static float intensity(float strength, double distance, double range)`.
  - `UnusedToAir`: `FIRST_ENCOUNTER_WINDOW_TICKS = 200`, `MIS_TRACK_TICKS = 30`,
    `static boolean inFirstEncounter(long firstSeenGameTime, long now)` (`firstSeen < 0` = never).
  - `HypersensitivityHandler.Cue(float relativeYaw, float intensity, boolean projectile)`,
    `static Optional<Cue> detect(ServerPlayer)`.
  - `AirEncounters`: `FIRST_SEEN_KEY`, `MIS_TRACK_UNTIL_KEY`, `MIS_TRACK_FROM_KEY`;
    **4B hook** `static boolean onAirAbilityHit(ServerPlayer bender, LivingEntity target)`;
    `static void misTrack(Mob, ServerPlayer, long now)`.
  - `SAirCuePacket(float relativeYaw, float intensity, boolean projectile)`.
  - `AirData`: `long lastCueGameTime()`, `void setLastCueGameTime(long)`.
  - Client: `HypersensitivityHud.push(float, float, boolean)`, `HypersensitivityHud.OVERLAY`;
    `AirClientSetup` (MOD-bus client subscriber; Tasks 11-12 add to it).

- [ ] **Step 1: Write the failing JUnit tests**

`src/test/java/com/avatarbending/core/air/HypersensitivityTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.Hypersensitivity.*;
import static org.junit.jupiter.api.Assertions.*;

class HypersensitivityTest {

    @Test
    void aShavedHeadSensesMostAndIndoorsHalvesIt() {
        assertTrue(strength(HeadStyle.SHAVED, false) > strength(HeadStyle.FOREHEAD, false));
        assertTrue(strength(HeadStyle.FOREHEAD, false) > strength(HeadStyle.NONE, false));
        assertEquals(strength(HeadStyle.SHAVED, false) * INDOOR_FACTOR, strength(HeadStyle.SHAVED, true), 1e-6f);
        assertTrue(strength(HeadStyle.NONE, true) > 0f, "every airbender has some sense");
        assertTrue(range(strength(HeadStyle.SHAVED, false)) > range(strength(HeadStyle.NONE, false)));
    }

    @Test
    void minecraftYawConventionBearings() {
        assertEquals(0f, bearingYawDegrees(0, 1), 1e-4f, "+Z is yaw 0");
        assertEquals(90f, bearingYawDegrees(-1, 0), 1e-4f, "-X is yaw 90");
        assertEquals(-90f, bearingYawDegrees(1, 0), 1e-4f, "+X is yaw -90");
    }

    @Test
    void relativeYawIsWrappedAndBehindIsOutsideView() {
        assertEquals(0f, relativeYawDegrees(0f, 0, 5), 1e-4f, "straight ahead");
        assertEquals(180f, Math.abs(relativeYawDegrees(0f, 0, -5)), 1e-4f, "straight behind");
        assertEquals(-170f, relativeYawDegrees(350f, 0, -5), 1e-3f, "wraps across 360");
        assertFalse(outsideView(relativeYawDegrees(0f, 1, 5)), "slightly left of ahead (+X while facing +Z) is seen");
        assertTrue(outsideView(relativeYawDegrees(0f, 0, -5)), "behind is not seen");
        assertTrue(outsideView(relativeYawDegrees(0f, -5, 0)), "hard right (-X while facing +Z, 90 deg) is outside a 70-deg half cone");
    }

    @Test
    void onlyProjectilesMovingTowardUsCount() {
        assertTrue(approaching(0, 0, 1, 0, 0, 5));
        assertFalse(approaching(0, 0, -1, 0, 0, 5));
        assertFalse(approaching(0, 0, 0, 0, 0, 5), "a stuck arrow is not approaching");
    }

    @Test
    void intensityFallsWithDistanceAndIsBounded() {
        assertTrue(intensity(1f, 2, 16) > intensity(1f, 12, 16));
        assertEquals(0f, intensity(1f, 20, 16), 1e-6f);
        assertEquals(0f, intensity(1f, 2, 0), 1e-6f);
        assertTrue(intensity(5f, 0, 16) <= 1f);
    }
}
```

`src/test/java/com/avatarbending/core/air/UnusedToAirTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UnusedToAirTest {
    @Test
    void aMobIsUnusedToAirOnlyDuringItsFirstEncounter() {
        assertTrue(UnusedToAir.inFirstEncounter(-1, 5000), "never seen air: this is the first encounter");
        assertTrue(UnusedToAir.inFirstEncounter(1000, 1000 + UnusedToAir.FIRST_ENCOUNTER_WINDOW_TICKS));
        assertFalse(UnusedToAir.inFirstEncounter(1000, 1001 + UnusedToAir.FIRST_ENCOUNTER_WINDOW_TICKS),
                "after the window it has learned");
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.*" --console=plain`
Expected: compilation FAILS.

- [ ] **Step 2: Implement the pure classes**

`src/main/java/com/avatarbending/core/air/Hypersensitivity.java`:

```java
package com.avatarbending.core.air;

/**
 * Hypersensitivity geometry (Air spec line 98). Pure. Minecraft yaw: 0 faces +Z, 90 faces -X.
 * Numbers are CONSTANT.
 */
public final class Hypersensitivity {
    public static final float NONE_STRENGTH = 0.4f;
    public static final float FOREHEAD_STRENGTH = 0.7f;
    public static final float SHAVED_STRENGTH = 1.0f;
    public static final float INDOOR_FACTOR = 0.5f;
    public static final double BASE_RANGE = 4.0;
    public static final double RANGE_PER_STRENGTH = 12.0;
    /** Half of a 140-degree view cone. */
    public static final double FOV_HALF_ANGLE_DEGREES = 70.0;
    public static final int SCAN_INTERVAL_TICKS = 5;
    public static final int CUE_COOLDOWN_TICKS = 10;

    private Hypersensitivity() {}

    public static float strength(HeadStyle head, boolean indoors) {
        float base = switch (head) {
            case SHAVED -> SHAVED_STRENGTH;
            case FOREHEAD -> FOREHEAD_STRENGTH;
            case NONE -> NONE_STRENGTH;
        };
        return indoors ? base * INDOOR_FACTOR : base;
    }

    public static double range(float strength) {
        return BASE_RANGE + RANGE_PER_STRENGTH * Math.max(0f, strength);
    }

    public static float bearingYawDegrees(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static float wrapDegrees(float degrees) {
        float w = degrees % 360f;
        if (w > 180f) w -= 360f;
        if (w <= -180f) w += 360f;
        return w;
    }

    /**
     * 0 = dead ahead, 180 = behind. Positive = to the viewer's right: Minecraft yaw increases
     * clockwise seen from above (facing +Z at yaw 0, the right hand points -X, which is yaw 90).
     */
    public static float relativeYawDegrees(float viewYaw, double dx, double dz) {
        return wrapDegrees(bearingYawDegrees(dx, dz) - viewYaw);
    }

    public static boolean outsideView(float relativeYaw) {
        return Math.abs(relativeYaw) > FOV_HALF_ANGLE_DEGREES;
    }

    public static boolean approaching(double vx, double vy, double vz, double toX, double toY, double toZ) {
        return vx * toX + vy * toY + vz * toZ > 0;
    }

    public static float intensity(float strength, double distance, double range) {
        if (!(range > 0) || distance >= range) return 0f;
        float v = strength * (float) (1.0 - distance / range);
        return Math.max(0f, Math.min(1f, v));
    }
}
```

`src/main/java/com/avatarbending/core/air/UnusedToAir.java`:

```java
package com.avatarbending.core.air;

/**
 * "Airbending was near-nonexistent for 170 years; nobody has experience fighting it" (Air spec
 * line 103). A mob's first encounter lasts a short window, then it has learned. Pure. CONSTANT.
 */
public final class UnusedToAir {
    public static final int FIRST_ENCOUNTER_WINDOW_TICKS = 200;
    public static final int MIS_TRACK_TICKS = 30;

    private UnusedToAir() {}

    /** @param firstSeenGameTime {@code < 0} when the mob has never met airbending. */
    public static boolean inFirstEncounter(long firstSeenGameTime, long now) {
        return firstSeenGameTime < 0 || now - firstSeenGameTime <= FIRST_ENCOUNTER_WINDOW_TICKS;
    }
}
```

Run the Step 1 command. Expected: PASS.

- [ ] **Step 3: `AirData` cue cooldown**

In `src/main/java/com/avatarbending/core/air/AirData.java`, replace:

```java
    public void setReedStreak(int streak) { reedStreak = Math.max(0, streak); }
```

with:

```java
    public void setReedStreak(int streak) { reedStreak = Math.max(0, streak); }

    // --- Session only (Task 9, hypersensitivity) ---
    private long lastCueGameTime = Long.MIN_VALUE / 4;

    public long lastCueGameTime() { return lastCueGameTime; }
    public void setLastCueGameTime(long gameTime) { lastCueGameTime = gameTime; }
```

- [ ] **Step 4: The cue packet and its registration**

`src/main/java/com/avatarbending/network/air/SAirCuePacket.java`:

```java
package com.avatarbending.network.air;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: "something is coming from over there" (Hypersensitivity, Air spec line 98).
 * Fixed 9 bytes. Decode is bounded: non-finite floats become 0, yaw clamped to [-180, 180],
 * intensity to [0, 1].
 */
public record SAirCuePacket(float relativeYaw, float intensity, boolean projectile) {

    public static void encode(SAirCuePacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.relativeYaw());
        buf.writeFloat(msg.intensity());
        buf.writeBoolean(msg.projectile());
    }

    public static SAirCuePacket decode(FriendlyByteBuf buf) {
        float yaw = buf.readFloat();
        float intensity = buf.readFloat();
        boolean projectile = buf.readBoolean();
        yaw = Float.isFinite(yaw) ? Math.max(-180f, Math.min(180f, yaw)) : 0f;
        intensity = Float.isFinite(intensity) ? Math.max(0f, Math.min(1f, intensity)) : 0f;
        return new SAirCuePacket(yaw, intensity, projectile);
    }

    public static void handle(SAirCuePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.air.HypersensitivityHud.push(
                        msg.relativeYaw(), msg.intensity(), msg.projectile())));
        ctx.get().setPacketHandled(true);
    }
}
```

In `src/main/java/com/avatarbending/network/Net.java`, inside the Plan 4A block, replace:

```java
                com.avatarbending.network.air.SSyncAirPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
```

with:

```java
                com.avatarbending.network.air.SSyncAirPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.avatarbending.network.air.SAirCuePacket.class,
                com.avatarbending.network.air.SAirCuePacket::encode,
                com.avatarbending.network.air.SAirCuePacket::decode,
                com.avatarbending.network.air.SAirCuePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
```

- [ ] **Step 5: Server detection and the mis-track hook**

`src/main/java/com/avatarbending/core/air/HypersensitivityHandler.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.network.Net;
import com.avatarbending.network.air.SAirCuePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/** Server-side Hypersensitivity (Air spec line 98): finds unseen threats, sends a bounded cue. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class HypersensitivityHandler {
    public record Cue(float relativeYaw, float intensity, boolean projectile) {}

    private HypersensitivityHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % Hypersensitivity.SCAN_INTERVAL_TICKS != 0) return;
        if (!AirBenders.isAirBender(player) || player.connection == null) return;
        AirData.of(player).ifPresent(data -> {
            long now = player.level().getGameTime();
            if (now - data.lastCueGameTime() < Hypersensitivity.CUE_COOLDOWN_TICKS) return;
            detect(player).ifPresent(cue -> {
                data.setLastCueGameTime(now);
                Net.sendToClient(player, new SAirCuePacket(cue.relativeYaw(), cue.intensity(), cue.projectile()));
            });
        });
    }

    /** The nearest unseen approaching threat, if any. Public seam for GameTests. */
    public static Optional<Cue> detect(ServerPlayer player) {
        Level level = player.level();
        HeadStyle head = AirData.of(player).map(d -> d.state().getHeadStyle()).orElse(HeadStyle.NONE);
        boolean indoors = !level.canSeeSky(BlockPos.containing(player.getEyePosition()));
        float strength = Hypersensitivity.strength(head, indoors);
        double range = Hypersensitivity.range(strength);
        AABB box = player.getBoundingBox().inflate(range);
        Vec3 me = player.position();

        Cue best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && m.getTarget() == player)) {
            double d = mob.position().distanceTo(me);
            if (d >= range || d >= bestDistance) continue;
            float rel = Hypersensitivity.relativeYawDegrees(player.getYRot(), mob.getX() - me.x, mob.getZ() - me.z);
            if (!Hypersensitivity.outsideView(rel)) continue;
            best = new Cue(rel, Hypersensitivity.intensity(strength, d, range), false);
            bestDistance = d;
        }
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, p -> p.isAlive() && p.getOwner() != player)) {
            Vec3 v = p.getDeltaMovement();
            Vec3 to = me.subtract(p.position());
            if (!Hypersensitivity.approaching(v.x, v.y, v.z, to.x, to.y, to.z)) continue;
            double d = to.length();
            if (d >= range || d >= bestDistance) continue;
            float rel = Hypersensitivity.relativeYawDegrees(player.getYRot(), p.getX() - me.x, p.getZ() - me.z);
            if (!Hypersensitivity.outsideView(rel)) continue;
            best = new Cue(rel, Hypersensitivity.intensity(strength, d, range), true);
            bestDistance = d;
        }
        return Optional.ofNullable(best);
    }
}
```

`src/main/java/com/avatarbending/core/air/AirEncounters.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * People unused to fighting air (Air spec line 103). The hook Plan 4B's abilities call on hit.
 * State lives on the mob (it is the mob who has never seen airbending), in its persistent data.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirEncounters {
    public static final String FIRST_SEEN_KEY = "avatarbending:first_saw_air";
    public static final String MIS_TRACK_UNTIL_KEY = "avatarbending:mistrack_until";
    public static final String MIS_TRACK_FROM_KEY = "avatarbending:mistrack_from";
    private static final double LOOK_AWAY_DISTANCE = 4.0;

    private AirEncounters() {}

    /**
     * Plan 4B: call from every air ability that strikes a living target.
     * @return true if the target mis-tracked.
     */
    public static boolean onAirAbilityHit(ServerPlayer bender, LivingEntity target) {
        if (!(target instanceof Mob mob)) return false;
        if (!(mob instanceof Enemy) && mob.getTarget() != bender) return false;
        CompoundTag data = mob.getPersistentData();
        long now = mob.level().getGameTime();
        if (!data.contains(FIRST_SEEN_KEY)) data.putLong(FIRST_SEEN_KEY, now);
        if (!UnusedToAir.inFirstEncounter(data.getLong(FIRST_SEEN_KEY), now)) return false;
        misTrack(mob, bender, now);
        return true;
    }

    public static void misTrack(Mob mob, ServerPlayer bender, long now) {
        CompoundTag data = mob.getPersistentData();
        data.putLong(MIS_TRACK_UNTIL_KEY, now + UnusedToAir.MIS_TRACK_TICKS);
        data.putUUID(MIS_TRACK_FROM_KEY, bender.getUUID());
        mob.setTarget(null);
        mob.getNavigation().stop();
        Vec3 away = mob.position().subtract(bender.position());
        Vec3 dir = away.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : away.normalize();
        Vec3 look = mob.getEyePosition().add(dir.scale(LOOK_AWAY_DISTANCE));
        mob.getLookControl().setLookAt(look.x, look.y, look.z);
    }

    /** While mis-tracking, the mob cannot re-acquire the airbender who confused it. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || event.getNewTarget() == null) return;
        CompoundTag data = mob.getPersistentData();
        if (!data.hasUUID(MIS_TRACK_FROM_KEY)) return;
        if (mob.level().getGameTime() >= data.getLong(MIS_TRACK_UNTIL_KEY)) return;
        if (event.getNewTarget().getUUID().equals(data.getUUID(MIS_TRACK_FROM_KEY))) event.setCanceled(true);
    }
}
```

- [ ] **Step 6: The client ripple**

`src/main/java/com/avatarbending/client/air/HypersensitivityHud.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/**
 * Directional air-ripple cue (Air spec line 98). Bounded queue; lifetimes count client ticks
 * (20 Hz), never frames. Screen angle 0 = up (ahead); positive relative yaw is to the right.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class HypersensitivityHud {
    public static final int MAX_CUES = 8;
    public static final int LIFETIME_TICKS = 15;
    private static final int DOTS = 7;
    private static final float DOT_SPACING_DEGREES = 4f;

    private static final class Cue {
        final float yaw;
        final float intensity;
        final boolean projectile;
        int ticksLeft = LIFETIME_TICKS;

        Cue(float yaw, float intensity, boolean projectile) {
            this.yaw = yaw;
            this.intensity = intensity;
            this.projectile = projectile;
        }
    }

    private static final Deque<Cue> CUES = new ArrayDeque<>();

    private HypersensitivityHud() {}

    public static void push(float relativeYaw, float intensity, boolean projectile) {
        if (CUES.size() >= MAX_CUES) CUES.removeFirst();
        CUES.addLast(new Cue(relativeYaw, intensity, projectile));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (Iterator<Cue> it = CUES.iterator(); it.hasNext(); ) {
            Cue cue = it.next();
            if (--cue.ticksLeft <= 0) it.remove();
        }
    }

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> {
        if (CUES.isEmpty()) return;
        int cx = width / 2;
        int cy = height / 2;
        for (Cue cue : CUES) {
            float life = cue.ticksLeft / (float) LIFETIME_TICKS;
            int alpha = (int) (255 * life * Math.max(0.35f, cue.intensity));
            int rgb = cue.projectile ? 0xFFFFFF : 0xB0E8FF;
            int colour = (alpha << 24) | rgb;
            float age = LIFETIME_TICKS - cue.ticksLeft;
            for (int ring = 0; ring < 2; ring++) {
                float radius = 28f + age * 2f + ring * 5f;
                for (int k = 0; k < DOTS; k++) {
                    // Positive relative yaw = right of view = screen +x (see Hypersensitivity).
                    double a = Math.toRadians(cue.yaw + (k - DOTS / 2) * DOT_SPACING_DEGREES);
                    int x = cx + (int) Math.round(Math.sin(a) * radius);
                    int y = cy - (int) Math.round(Math.cos(a) * radius);
                    graphics.fill(x - 1, y - 1, x + 1, y + 1, colour);
                }
            }
        }
    };
}
```

`src/main/java/com/avatarbending/client/air/AirClientSetup.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only MOD-bus registrations for air. Tasks 11 and 12 add their hooks here. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AirClientSetup {
    private AirClientSetup() {}

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("air_hypersensitivity", HypersensitivityHud.OVERLAY);
    }
}
```

- [ ] **Step 7: Write the GameTests**

`src/main/java/com/avatarbending/gametest/air/AirSensesGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirEncounters;
import com.avatarbending.core.air.HeadStyle;
import com.avatarbending.core.air.HypersensitivityHandler;
import com.avatarbending.core.air.UnusedToAir;
import com.avatarbending.network.air.SAirCuePacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSensesGameTests {

    private AirSensesGameTests() {}

    @GameTest(template = "empty")
    public static void aZombieBehindIsSensedAndOneAheadIsNot(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 8, 1, 6, 0f, 0f); // facing +Z
        AirTestSupport.makeAirBender(bender);
        Zombie behind = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 2));
        behind.setTarget(bender);

        Optional<HypersensitivityHandler.Cue> cue = HypersensitivityHandler.detect(bender);
        helper.assertTrue(cue.isPresent(), "a hostile closing from behind is telegraphed");
        helper.assertTrue(Math.abs(cue.get().relativeYaw()) > 150f, "the cue points behind (got " + cue.get().relativeYaw() + ")");
        helper.assertFalse(cue.get().projectile(), "a mob, not a projectile");

        behind.setTarget(null);
        Zombie ahead = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 10));
        ahead.setTarget(bender);
        helper.assertTrue(HypersensitivityHandler.detect(bender).isEmpty(), "what the eyes see needs no cue");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aShavedHeadSensesFartherThanHair(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 8, 1, 11, 0f, 0f); // facing +Z, back to the area
        AirTestSupport.makeAirBender(bender);
        Zombie far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 0)); // 11 blocks behind
        far.setTarget(bender);

        AirTestSupport.airData(bender).state().setHeadStyle(HeadStyle.NONE);
        helper.assertTrue(HypersensitivityHandler.detect(bender).isEmpty(), "hair: range 8.8, too far");
        AirTestSupport.airData(bender).state().setHeadStyle(HeadStyle.SHAVED);
        helper.assertTrue(HypersensitivityHandler.detect(bender).isPresent(), "shaved: range 16, sensed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cuePacketRejectsHostileFloats(GameTestHelper helper) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeFloat(Float.NaN);
        buf.writeFloat(Float.POSITIVE_INFINITY);
        buf.writeBoolean(true);
        SAirCuePacket r = SAirCuePacket.decode(buf);
        helper.assertTrue(r.relativeYaw() == 0f && r.intensity() == 0f, "non-finite floats become 0");

        FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.buffer());
        SAirCuePacket.encode(new SAirCuePacket(9999f, 7f, false), buf2);
        SAirCuePacket r2 = SAirCuePacket.decode(buf2);
        helper.assertTrue(r2.relativeYaw() == 180f && r2.intensity() == 1f, "out-of-range values are clamped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMobMeetingAirForTheFirstTimeMisTracks(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        zombie.setTarget(bender);

        helper.assertTrue(AirEncounters.onAirAbilityHit(bender, zombie), "first encounter: mis-tracks");
        helper.assertTrue(zombie.getTarget() == null, "it loses its target");
        zombie.setTarget(bender);
        helper.assertTrue(zombie.getTarget() == null, "and cannot re-acquire the airbender while confused");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMobThatHasLearnedAirDoesNotMisTrack(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        Zombie veteran = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        veteran.getPersistentData().putLong(AirEncounters.FIRST_SEEN_KEY,
                helper.getLevel().getGameTime() - UnusedToAir.FIRST_ENCOUNTER_WINDOW_TICKS - 1);
        veteran.setTarget(bender);

        helper.assertFalse(AirEncounters.onAirAbilityHit(bender, veteran), "after the first encounter it has learned");
        helper.assertTrue(veteran.getTarget() == bender, "it keeps its target");
        helper.succeed();
    }
}
```

- [ ] **Step 8: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL (`ClientBoundaryTest` passes: `core/air/*` never names `client`).
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass (5 new `airsensesgametests.*`).

- [ ] **Step 9: Prove the tests can fail**

(a) In `HypersensitivityHandler.detect`, delete both `if (!Hypersensitivity.outsideView(rel)) continue;`
lines. Expected: `azombiebehindissensedandoneaheadisnot` FAILS. Restore.
(b) In `Hypersensitivity.strength`, return `SHAVED_STRENGTH` for every head style. Expected:
`ashavedheadsensesfartherthanhair` and `aShavedHeadSensesMostAndIndoorsHalvesIt` FAIL. Restore.
(c) In `SAirCuePacket.decode`, delete the two clamping lines. Expected:
`cuepacketrejectshostilefloats` FAILS. Restore.
(d) In `AirEncounters.onChangeTarget`, delete `event.setCanceled(true)`. Expected:
`amobmeetingairforthefirsttimemistracks` FAILS at "cannot re-acquire". Restore.
(e) In `UnusedToAir.inFirstEncounter`, return `true` always. Expected:
`amobthathaslearnedairdoesnotmistrack` and `UnusedToAirTest` FAIL. Restore. Re-run: all PASS.

- [ ] **Step 10: runClient log check**

Run `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runClient --console=plain`
in the background; once `run/logs/latest.log` shows the title screen resources loaded, stop it.
Expected: no exception mentioning `air_hypersensitivity` or `HypersensitivityHud`. Seeing the
ripple needs a human in a world; record it as unverified in the task report.

- [ ] **Step 11: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/Hypersensitivity.java src/main/java/com/avatarbending/core/air/UnusedToAir.java src/test/java/com/avatarbending/core/air/HypersensitivityTest.java src/test/java/com/avatarbending/core/air/UnusedToAirTest.java src/main/java/com/avatarbending/core/air/HypersensitivityHandler.java src/main/java/com/avatarbending/core/air/AirEncounters.java src/main/java/com/avatarbending/network/air/SAirCuePacket.java src/main/java/com/avatarbending/client/air/HypersensitivityHud.java src/main/java/com/avatarbending/client/air/AirClientSetup.java src/main/java/com/avatarbending/core/air/AirData.java src/main/java/com/avatarbending/network/Net.java src/main/java/com/avatarbending/gametest/air/AirSensesGameTests.java
git commit -m "feat(air): hypersensitivity cue and first-encounter mis-tracking hook

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 10: Glider physics and bending focus — `GliderPhysics`, `StaffFocus`, metal fans, staff art

The rules behind section 3 of the Air spec, pure and tested before any item uses them, plus the
metal fans (the one focus item that is not a staff) and all staff/fan textures and models.

**Glider physics** (Air spec lines 126-138): "unpowered and generates only minimal lift by itself —
this is the single most important mechanical fact. It is not an elytra." So:
- Launch costs a chi burst (12) and gives one upward kick (0.9 blocks/tick) — "Launch requires a
  burst of wind — a chi cost".
- In flight the glider **never climbs by itself**: vertical velocity eases toward a sink rate
  (0.12 blocks/tick calm, 0.05 in an updraft, more when diving) and never above `-MIN_SINK`.
- Continuous drain 0.4 chi/tick (base regen is 0.25, so an unaided glide is net-negative and ends);
  updrafts x0.3 (0.12/tick, under base regen: canon "updrafts reduce the drain" — cliff and chasm
  gliding can go on); enclosed/still air x1.75. Young airbender garb multiplies drain by 0.85.
- `MIN_SINK = 0.04` is above vanilla's 0.03125 "floating" threshold
  (`ServerGamePacketListenerImpl.clientIsFloating`/`aboveGroundTickCount`), so a glider is never
  kicked for flying; the overhead-spin hover (Task 11) holds altitude for at most 40 ticks, under
  vanilla's 80-tick kick.

**Bending focus** (lines 147-151): "Every ability's radius, range or damage gets a staff
multiplier"; the mechanist's glider is "worse at bending augmentation" (line 160); metal fans are
"war fans used to create and focus air currents" (line 389) — DEVIATION: the fans' multiplier is
set between the two staffs; canon does not rank them. `StaffFocus.multiplier` is **the API Plan
4B's abilities call**; nothing here applies it. The staff is a focus only while **closed** (line 143
"Closed — quarterstaff and focus").

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/GliderPhysics.java`
- Create: `src/main/java/com/avatarbending/core/air/StaffFocus.java`
- Test: `src/test/java/com/avatarbending/core/air/GliderPhysicsTest.java`
- Test: `src/test/java/com/avatarbending/core/air/StaffFocusTest.java`
- Create: `src/main/java/com/avatarbending/item/air/AirFocusItem.java`
- Create: `src/main/java/com/avatarbending/item/air/AirFocus.java`
- Create: `src/main/java/com/avatarbending/item/air/MetalFansItem.java`
- Modify: `src/main/java/com/avatarbending/registry/AirItems.java` (append `METAL_FANS`)
- Create: `build_scripts/air/gen_air_staff.py` (+ outputs)
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append)
- Create: `src/main/java/com/avatarbending/gametest/air/AirFocusGameTests.java`

**Interfaces:**
- Consumes: Task 5 `AirItems.ITEMS`; Task 2 `AirTestSupport`.
- Produces:
  - `GliderPhysics` constants (see code) and `static float drainPerTick(boolean updraft, boolean enclosed, float clothingFactor)`,
    `static double targetSink(boolean updraft, double lookY)`,
    `static double[] step(double vx, double vy, double vz, double lookX, double lookY, double lookZ, boolean updraft)`,
    `static double[] launchVelocity(double lookX, double lookZ)`,
    `static boolean inFrontHalf(double lookX, double lookZ, double toX, double toZ)`.
  - `StaffFocus.Kind { NONE, AIRBENDER_STAFF, MECHANIST_GLIDER, METAL_FANS }`,
    `StaffFocus.Stat { RANGE, RADIUS, DAMAGE }`, `static float multiplier(Kind, Stat)`,
    `static boolean isStaff(Kind)` (Air Blades' R input needs a staff, line 88).
  - `AirFocusItem { StaffFocus.Kind focusKind(ItemStack) }`;
    `AirFocus.of(ItemStack)`, `AirFocus.kindFor(LivingEntity)` (main hand first, then off hand),
    `AirFocus.multiplier(LivingEntity, StaffFocus.Stat)` — **4B entry point**.
  - `AirItems.METAL_FANS`.

- [ ] **Step 1: Write the failing JUnit tests**

`src/test/java/com/avatarbending/core/air/GliderPhysicsTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.GliderPhysics.*;
import static org.junit.jupiter.api.Assertions.*;

class GliderPhysicsTest {

    private static double[] glide(double[] v, double lookX, double lookY, double lookZ, boolean updraft, int ticks) {
        for (int i = 0; i < ticks; i++) v = step(v[0], v[1], v[2], lookX, lookY, lookZ, updraft);
        return v;
    }

    @Test
    void theGliderNeverClimbsByItself() {
        double[] v = {0, 0, 0};
        for (int i = 0; i < 400; i++) {
            v = step(v[0], v[1], v[2], 0, 0.5, 1, true); // even looking up, even in an updraft
            assertTrue(v[1] < 0, "minimal lift: never climbs unaided (tick " + i + ", vy " + v[1] + ")");
        }
    }

    @Test
    void steadySinkStaysAboveVanillasFloatingKickThreshold() {
        double calm = glide(new double[]{0, 0, 0}, 0, 0, 1, false, 300)[1];
        double updraft = glide(new double[]{0, 0, 0}, 0, 0, 1, true, 300)[1];
        assertTrue(-updraft >= 0.03125 && -calm >= 0.03125, "never reads as floating to the server");
        assertTrue(-updraft < -calm, "an updraft sinks slower than calm air");
        assertEquals(-CALM_SINK, calm, 1e-3);
    }

    @Test
    void launchIsAnUpwardBurstThatDecays() {
        double[] v = launchVelocity(1, 0);
        assertTrue(v[1] > 0.5 && v[0] > 0, "burst up and forward");
        v = glide(v, 1, 0, 0, false, 40);
        assertTrue(v[1] < 0, "the burst is spent within two seconds");
    }

    @Test
    void theGliderSteersTowardTheLookAndDivingIsFaster() {
        double[] level = glide(new double[]{0, 0, 0}, 1, 0, 0, false, 100);
        assertEquals(GLIDE_SPEED, level[0], 1e-2, "settles at glide speed along the look");
        assertEquals(0, level[2], 1e-6);
        double[] dive = glide(new double[]{0, 0, 0}, 0.7, -0.7, 0, false, 100);
        assertTrue(dive[0] > level[0] && dive[1] < level[1], "diving trades height for speed");
    }

    @Test
    void drainIsReducedByUpdraftsAndRaisedByEnclosure() {
        float base = drainPerTick(false, false, 1f);
        assertEquals(BASE_DRAIN_PER_TICK, base, 1e-6f);
        assertTrue(drainPerTick(true, false, 1f) < base);
        assertTrue(drainPerTick(false, true, 1f) > base);
        assertTrue(drainPerTick(false, false, 0.85f) < base, "the young garb makes gliding cheaper");
        assertTrue(drainPerTick(true, false, 0.01f) > 0f, "never free");
        assertEquals(base, drainPerTick(false, false, Float.NaN), 1e-6f, "garbage clothing factor is ignored");
    }

    @Test
    void anUnaidedGlideEndsButAnUpdraftCanCarryYou() {
        float baseRegenPerTick = 0.25f; // BenderCapability's chi tick (Plan 1A), before element conditions
        assertTrue(drainPerTick(false, false, 1f) > baseRegenPerTick, "flight lasts as long as the bender's strength");
        assertTrue(drainPerTick(true, false, 1f) < baseRegenPerTick, "updrafts reduce the drain (line 137)");
    }

    @Test
    void nonFiniteInputsDoNotPoisonVelocity() {
        double[] v = step(Double.NaN, Double.POSITIVE_INFINITY, 0, Double.NaN, 0, 1, false);
        for (double c : v) assertTrue(Double.isFinite(c));
    }

    @Test
    void frontHalfIsTheLookSide() {
        assertTrue(inFrontHalf(0, 1, 0, 2));
        assertFalse(inFrontHalf(0, 1, 0, -2));
    }
}
```

`src/test/java/com/avatarbending/core/air/StaffFocusTest.java`:

```java
package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.StaffFocus.*;
import static org.junit.jupiter.api.Assertions.*;

class StaffFocusTest {
    @Test
    void theStaffFocusesMostTheFansLessTheMechanistLeast() {
        for (Stat stat : Stat.values()) {
            assertEquals(1f, multiplier(Kind.NONE, stat), 1e-6f);
            assertTrue(multiplier(Kind.AIRBENDER_STAFF, stat) > multiplier(Kind.METAL_FANS, stat), stat.name());
            assertTrue(multiplier(Kind.METAL_FANS, stat) > multiplier(Kind.MECHANIST_GLIDER, stat), stat.name());
            assertTrue(multiplier(Kind.MECHANIST_GLIDER, stat) > 1f, "worse, not useless: " + stat.name());
        }
    }

    @Test
    void onlyStaffsGiveTheBladeForm() {
        assertTrue(isStaff(Kind.AIRBENDER_STAFF));
        assertTrue(isStaff(Kind.MECHANIST_GLIDER));
        assertFalse(isStaff(Kind.METAL_FANS));
        assertFalse(isStaff(Kind.NONE));
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.*" --console=plain`
Expected: compilation FAILS.

- [ ] **Step 2: Implement `GliderPhysics` and `StaffFocus`**

`src/main/java/com/avatarbending/core/air/GliderPhysics.java`:

```java
package com.avatarbending.core.air;

/**
 * The glider staff's flight model (Air spec §3 "Flight", lines 126-138). Pure; velocities are
 * blocks/tick. Numbers are CONSTANT unless a comment names canon.
 */
public final class GliderPhysics {
    // Launch: "requires a burst of wind - a chi cost"
    public static final float LAUNCH_CHI = 12f;
    public static final double LAUNCH_UP = 0.9;
    public static final double LAUNCH_FORWARD = 0.4;
    /** Ticks after launch during which a stale server-side onGround does not end the glide. */
    public static final int LAUNCH_GRACE_TICKS = 5;

    // Drain: "as long as the bender has the strength to maintain the air currents"
    public static final float BASE_DRAIN_PER_TICK = 0.4f;
    public static final float UPDRAFT_DRAIN_FACTOR = 0.3f;
    public static final float ENCLOSED_DRAIN_FACTOR = 1.75f;
    public static final float MIN_CLOTHING_FACTOR = 0.5f;

    // Flight: "generates only minimal lift by itself"
    public static final double GLIDE_SPEED = 0.55;
    public static final double STEER = 0.15;
    public static final double VERTICAL_EASE = 0.25;
    public static final double CALM_SINK = 0.12;
    public static final double UPDRAFT_SINK = 0.05;
    /** Above vanilla's 0.03125 "floating" threshold, so a glider is never kicked for flying. */
    public static final double MIN_SINK = 0.04;
    public static final double DIVE_SPEED_BONUS = 0.6;
    public static final double DIVE_SINK_BONUS = 0.25;

    // Staff spun overhead (hover) / in front (deflect), lines 152-153
    public static final int HOVER_MAX_TICKS = 40;
    public static final float HOVER_CHI_PER_TICK = 0.5f;
    public static final double DEFLECT_RADIUS = 3.0;
    public static final float DEFLECT_CHI_PER_PROJECTILE = 1.5f;
    public static final double DEFLECT_SPEED_FACTOR = 0.8;

    // Updraft sampling (cliff faces, chasms)
    public static final int UPDRAFT_AIR_BELOW = 4;
    public static final int CLIFF_REACH = 3;
    public static final int OVER_DROP_DEPTH = 16;

    private GliderPhysics() {}

    public static float drainPerTick(boolean updraft, boolean enclosed, float clothingFactor) {
        float drain = BASE_DRAIN_PER_TICK;
        if (updraft) drain *= UPDRAFT_DRAIN_FACTOR;
        if (enclosed) drain *= ENCLOSED_DRAIN_FACTOR;
        float c = Float.isFinite(clothingFactor) ? Math.max(MIN_CLOTHING_FACTOR, Math.min(1f, clothingFactor)) : 1f;
        return drain * c;
    }

    public static double targetSink(boolean updraft, double lookY) {
        double dive = Math.max(0.0, Math.min(1.0, -finite(lookY)));
        return Math.max(MIN_SINK, (updraft ? UPDRAFT_SINK : CALM_SINK) + dive * DIVE_SINK_BONUS);
    }

    /** One tick of gliding: steer toward the horizontal look, ease the vertical toward the sink. */
    public static double[] step(double vx, double vy, double vz, double lookX, double lookY, double lookZ,
                                boolean updraft) {
        vx = finite(vx); vy = finite(vy); vz = finite(vz);
        lookX = finite(lookX); lookY = finite(lookY); lookZ = finite(lookZ);
        double h = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double hx, hz;
        if (h > 1e-6) {
            hx = lookX / h;
            hz = lookZ / h;
        } else {
            double vh = Math.sqrt(vx * vx + vz * vz);
            hx = vh > 1e-6 ? vx / vh : 0.0;
            hz = vh > 1e-6 ? vz / vh : 0.0;
        }
        double dive = Math.max(0.0, Math.min(1.0, -lookY));
        double speed = GLIDE_SPEED * (1.0 + DIVE_SPEED_BONUS * dive);
        double nvx = vx + (hx * speed - vx) * STEER;
        double nvz = vz + (hz * speed - vz) * STEER;
        double nvy = vy + (-targetSink(updraft, lookY) - vy) * VERTICAL_EASE;
        return new double[]{nvx, nvy, nvz};
    }

    public static double[] launchVelocity(double lookX, double lookZ) {
        lookX = finite(lookX);
        lookZ = finite(lookZ);
        double h = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double hx = h > 1e-6 ? lookX / h : 0.0;
        double hz = h > 1e-6 ? lookZ / h : 0.0;
        return new double[]{hx * LAUNCH_FORWARD, LAUNCH_UP, hz * LAUNCH_FORWARD};
    }

    public static boolean inFrontHalf(double lookX, double lookZ, double toX, double toZ) {
        return lookX * toX + lookZ * toZ > 0;
    }

    private static double finite(double v) {
        return Double.isFinite(v) ? v : 0.0;
    }
}
```

`src/main/java/com/avatarbending/core/air/StaffFocus.java`:

```java
package com.avatarbending.core.air;

/**
 * Bending focus (Air spec lines 147-151, 160, 389). Plan 4B multiplies each air ability's range,
 * radius or damage by this. Pure. Numbers are CONSTANT; only the ordering is canon.
 */
public final class StaffFocus {
    public enum Kind { NONE, AIRBENDER_STAFF, MECHANIST_GLIDER, METAL_FANS }
    public enum Stat { RANGE, RADIUS, DAMAGE }

    private StaffFocus() {}

    public static float multiplier(Kind kind, Stat stat) {
        return switch (kind) {
            case NONE -> 1f;
            case AIRBENDER_STAFF -> switch (stat) { case RANGE -> 1.30f; case RADIUS -> 1.25f; case DAMAGE -> 1.20f; };
            case METAL_FANS -> switch (stat) { case RANGE -> 1.15f; case RADIUS -> 1.12f; case DAMAGE -> 1.10f; };
            case MECHANIST_GLIDER -> switch (stat) { case RANGE -> 1.10f; case RADIUS -> 1.08f; case DAMAGE -> 1.05f; };
        };
    }

    /** "The narrow profile focuses currents into blade-like crescents" - staffs only. */
    public static boolean isStaff(Kind kind) {
        return kind == Kind.AIRBENDER_STAFF || kind == Kind.MECHANIST_GLIDER;
    }
}
```

Run the Step 1 command. Expected: PASS.

- [ ] **Step 3: Focus items and the resolver**

`src/main/java/com/avatarbending/item/air/AirFocusItem.java`:

```java
package com.avatarbending.item.air;

import com.avatarbending.core.air.StaffFocus;
import net.minecraft.world.item.ItemStack;

/** An item that focuses airbending (staffs, metal fans). */
public interface AirFocusItem {
    StaffFocus.Kind focusKind(ItemStack stack);
}
```

`src/main/java/com/avatarbending/item/air/AirFocus.java`:

```java
package com.avatarbending.item.air;

import com.avatarbending.core.air.StaffFocus;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Resolves which focus an entity is holding. Plan 4B's entry point: {@link #multiplier}. */
public final class AirFocus {
    private AirFocus() {}

    public static StaffFocus.Kind of(ItemStack stack) {
        return stack.getItem() instanceof AirFocusItem focus ? focus.focusKind(stack) : StaffFocus.Kind.NONE;
    }

    public static StaffFocus.Kind kindFor(LivingEntity entity) {
        StaffFocus.Kind main = of(entity.getMainHandItem());
        return main != StaffFocus.Kind.NONE ? main : of(entity.getOffhandItem());
    }

    public static float multiplier(LivingEntity entity, StaffFocus.Stat stat) {
        return StaffFocus.multiplier(kindFor(entity), stat);
    }
}
```

`src/main/java/com/avatarbending/item/air/MetalFansItem.java`:

```java
package com.avatarbending.item.air;

import com.avatarbending.core.air.StaffFocus;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Air spec line 389: "war fans used to create and focus air currents - Jesa, Kyoshi, Aang". */
public class MetalFansItem extends Item implements AirFocusItem {
    public MetalFansItem(Properties properties) {
        super(properties);
    }

    @Override
    public StaffFocus.Kind focusKind(ItemStack stack) {
        return StaffFocus.Kind.METAL_FANS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.metal_fans.lore").withStyle(ChatFormatting.GRAY));
    }
}
```

In `src/main/java/com/avatarbending/registry/AirItems.java` add the import
`import com.avatarbending.item.air.MetalFansItem;` and insert directly above `private AirItems() {}`:

```java
    // --- Metal fans (Air spec line 389): a bending focus ---
    public static final RegistryObject<Item> METAL_FANS = ITEMS.register("metal_fans",
            () -> new MetalFansItem(new Item.Properties().stacksTo(1)));

```

- [ ] **Step 4: Staff and fan art (Pillow)**

`build_scripts/air/gen_air_staff.py`:

```python
"""Pillow textures + models for the airbender staff, the mechanist's glider (closed and open)
and the metal fans (Air spec §3 "Construction", line 160, line 389).

    python build_scripts/air/gen_air_staff.py

Staff: hollow light wood shaft; two diamond-shaped pieces at the quarters holding brass rods (the
only metal, and it should read as metal); four wax-surfaced wings of four thin spars each, two
large central lift wings and two small base stabilisers, flush with the shaft when closed.
Mechanist: rounded shaft, blue rectangular wings, handle bars.
"""
import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
MODEL_ITEM = os.path.join(ASSETS, 'models', 'item')

WOOD = (196, 150, 96, 255)
WOOD_DARK = (132, 94, 56, 255)
BRASS = (212, 170, 64, 255)
BRASS_DARK = (150, 112, 36, 255)
WAX = (206, 102, 52, 255)
WAX_DARK = (160, 70, 34, 255)
MECH_SHAFT = (120, 110, 100, 255)
MECH_BLUE = (60, 110, 200, 255)
MECH_BLUE_DARK = (36, 70, 140, 255)
STEEL = (170, 176, 184, 255)
STEEL_DARK = (100, 106, 114, 255)


def staff_closed():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([2, 13, 13, 2], fill=WOOD_DARK, width=2)
    d.line([3, 13, 13, 3], fill=WOOD)
    d.line([8, 6, 11, 3], fill=WAX)          # folded lift wings, flush
    d.line([3, 11, 5, 9], fill=WAX)          # folded stabilisers
    for cx, cy in ((10, 5), (5, 10)):        # diamond pieces + brass rods
        d.polygon([(cx, cy - 1), (cx + 1, cy), (cx, cy + 1), (cx - 1, cy)], fill=BRASS, outline=BRASS_DARK)
    return img


def wing(d, root, tip_a, tip_b, fill, edge, spar):
    d.polygon([root, tip_a, tip_b], fill=fill, outline=edge)
    for i in range(1, 5):                    # four thin spars
        t = i / 5
        x = tip_a[0] + (tip_b[0] - tip_a[0]) * t
        y = tip_a[1] + (tip_b[1] - tip_a[1]) * t
        d.line([root, (x, y)], fill=spar)


def staff_open():
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    wing(d, (15, 9), (1, 4), (3, 16), WAX, WAX_DARK, WOOD_DARK)     # left lift wing
    wing(d, (16, 9), (30, 4), (28, 16), WAX, WAX_DARK, WOOD_DARK)   # right lift wing
    wing(d, (15, 25), (8, 22), (9, 29), WAX, WAX_DARK, WOOD_DARK)   # left stabiliser
    wing(d, (16, 25), (23, 22), (22, 29), WAX, WAX_DARK, WOOD_DARK) # right stabiliser
    d.rectangle([15, 1, 16, 31], fill=WOOD)
    d.line([15, 1, 15, 31], fill=WOOD_DARK)
    for cy in (9, 25):
        d.polygon([(15, cy - 2), (17, cy), (15, cy + 2), (14, cy)], fill=BRASS, outline=BRASS_DARK)
    return img


def mechanist_closed():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([2, 13, 13, 2], fill=MECH_SHAFT, width=2)
    d.line([7, 7, 11, 3], fill=MECH_BLUE, width=2)
    d.line([6, 6, 8, 8], fill=STEEL_DARK)    # handle bar
    return img


def mechanist_open():
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 6, 14, 14], fill=MECH_BLUE, outline=MECH_BLUE_DARK)    # rectangular wings
    d.rectangle([17, 6, 29, 14], fill=MECH_BLUE, outline=MECH_BLUE_DARK)
    d.rectangle([9, 23, 14, 27], fill=MECH_BLUE, outline=MECH_BLUE_DARK)
    d.rectangle([17, 23, 22, 27], fill=MECH_BLUE, outline=MECH_BLUE_DARK)
    d.rounded_rectangle([14, 1, 17, 31], radius=1, fill=MECH_SHAFT)       # rounded shaft
    d.line([11, 18, 20, 18], fill=STEEL_DARK, width=2)                     # handle bars
    return img


def metal_fans():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for ox in (0, 6):
        d.pieslice([ox, 2, ox + 10, 14], 200, 340, fill=STEEL, outline=STEEL_DARK)
        for a in range(3):
            d.line([ox + 5, 8, ox + 1 + a * 4, 3], fill=STEEL_DARK)
        d.rectangle([ox + 4, 8, ox + 6, 13], fill=WOOD_DARK)
    return img


def model(name, parent, extra=None):
    body = {'parent': parent, 'textures': {'layer0': 'avatarbending:item/' + name}}
    if extra:
        body.update(extra)
    with open(os.path.join(MODEL_ITEM, name + '.json'), 'w', encoding='utf-8') as fh:
        json.dump(body, fh, indent=2)


# Open gliders are held overhead in the hanging pose (Task 11), so third person scales them up.
OPEN_DISPLAY = {'display': {
    'thirdperson_righthand': {'rotation': [0, -90, 0], 'translation': [0, 8, 1], 'scale': [1.6, 1.6, 1.6]},
    'thirdperson_lefthand': {'rotation': [0, 90, 0], 'translation': [0, 8, 1], 'scale': [1.6, 1.6, 1.6]}}}


def main():
    os.makedirs(TEX_ITEM, exist_ok=True)
    os.makedirs(MODEL_ITEM, exist_ok=True)
    for name, img in (('airbender_staff', staff_closed()), ('airbender_staff_open', staff_open()),
                      ('mechanist_glider', mechanist_closed()), ('mechanist_glider_open', mechanist_open()),
                      ('metal_fans', metal_fans())):
        img.save(os.path.join(TEX_ITEM, name + '.png'))
    for base in ('airbender_staff', 'mechanist_glider'):
        model(base, 'minecraft:item/handheld', {'overrides': [
            {'predicate': {'avatarbending:open': 1}, 'model': 'avatarbending:item/' + base + '_open'}]})
        model(base + '_open', 'minecraft:item/handheld', OPEN_DISPLAY)
    model('metal_fans', 'minecraft:item/generated')
    print('wrote 5 textures and 5 models')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/air/gen_air_staff.py`
Expected: `wrote 5 textures and 5 models`.

- [ ] **Step 5: Lang (append to the air block)**

```json
  "item.avatarbending.metal_fans": "Metal Fans",
  "item.avatarbending.metal_fans.lore": "War fans that create and focus air currents"
```

- [ ] **Step 6: GameTest for the resolver**

`src/main/java/com/avatarbending/gametest/air/AirFocusGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.StaffFocus;
import com.avatarbending.item.air.AirFocus;
import com.avatarbending.registry.AirItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirFocusGameTests {

    private AirFocusGameTests() {}

    @GameTest(template = "empty")
    public static void fansInEitherHandFocusAirAndAStickDoesNot(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        helper.assertTrue(AirFocus.kindFor(player) == StaffFocus.Kind.NONE, "empty hands: no focus");

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AirItems.METAL_FANS.get()));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertTrue(AirFocus.kindFor(player) == StaffFocus.Kind.METAL_FANS,
                "a non-focus main hand falls through to the fans in the off hand");
        helper.assertTrue(AirFocus.multiplier(player, StaffFocus.Stat.RANGE) > 1f, "and they extend range");
        helper.succeed();
    }
}
```

- [ ] **Step 7: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass (`airfocusgametests.*` new).

- [ ] **Step 8: Prove the tests can fail**

(a) In `GliderPhysics.targetSink`, replace `Math.max(MIN_SINK, ...)` with the unclamped sum and
set `UPDRAFT_SINK = -0.05`. Expected: `theGliderNeverClimbsByItself` and
`steadySinkStaysAboveVanillasFloatingKickThreshold` FAIL. Restore.
(b) Set `UPDRAFT_DRAIN_FACTOR = 1f`. Expected: `drainIsReducedByUpdraftsAndRaisedByEnclosure` and
`anUnaidedGlideEndsButAnUpdraftCanCarryYou` FAIL. Restore.
(c) In `StaffFocus.multiplier`, swap the `METAL_FANS` and `MECHANIST_GLIDER` rows. Expected:
`theStaffFocusesMostTheFansLessTheMechanistLeast` FAILS. Restore.
(d) In `AirFocus.kindFor`, return `main` unconditionally. Expected:
`fansineitherhandfocusairandastickdoesnot` FAILS. Restore. Re-run: all PASS.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/GliderPhysics.java src/main/java/com/avatarbending/core/air/StaffFocus.java src/test/java/com/avatarbending/core/air/GliderPhysicsTest.java src/test/java/com/avatarbending/core/air/StaffFocusTest.java src/main/java/com/avatarbending/item/air/AirFocusItem.java src/main/java/com/avatarbending/item/air/AirFocus.java src/main/java/com/avatarbending/item/air/MetalFansItem.java src/main/java/com/avatarbending/registry/AirItems.java build_scripts/air/gen_air_staff.py src/main/resources/assets/avatarbending/textures/item src/main/resources/assets/avatarbending/models/item src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/air/AirFocusGameTests.java
git status --short
git commit -m "feat(air): glider physics, bending focus multipliers, metal fans and staff art

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 11: The glider staff — item, quarterstaff, spin, and the server-driven glide

Air spec §3 (lines 106-161) made real. One item class covers both variants:

| Behaviour | Canon | Input / rule |
|---|---|---|
| Open/closed, **single snap** | line 121 | Sneak + use toggles `Open` NBT; one leather-snap sound. Item model switches via the `avatarbending:open` property. |
| Launch | lines 134-135 | Use while **open**: airbender only, costs `LAUNCH_CHI`, upward burst; a non-bender "cannot use the staff at all" (refused with a message, no chi touched). |
| Sustained glide | lines 128-138 | Server tick: while `gliding`, airborne and holding the open glider, apply `GliderPhysics.step` to the player's velocity (`hurtMarked` sends it to the client), drain chi (updraft/enclosure/clothing), reset fall distance. Ends on landing, water, closing/unequipping, or empty chi. |
| Quarterstaff | lines 144-146 | Closed staff hits like a quarterstaff (+3 attack damage, -2.8 speed; mechanist +3.5). **Melee costs 2 durability; bending use costs none.** Tooltip: "hitting people with it is the wrong way to use it". |
| Focus | lines 147-151 | Closed only (`focusKind`), per Task 10. |
| Spun in front | line 152 | Hold use, **closed, on the ground**: projectiles in the front half within 3 blocks that are coming at you are thrown back (velocity reversed x0.8, owner set to you), 1.5 chi each. DEVIATION: canon says it "deflects firebending"; fire constructs are Plan 1D's, so this plan deflects vanilla `Projectile`s (arrows, fire charges, tridents); 1D's constructs join when they extend `Projectile` or via 4B. |
| Spun overhead | line 153 | Hold use, **closed, airborne**: hover (vertical velocity 0) up to 40 ticks per airtime at 0.5 chi/tick. |
| Mechanist's glider | line 160, line 386 | Durability 400 vs 120 ("tougher"), focus multiplier lower, blue rectangular wings; **twisting the handle** = use while held in the **off hand**, closed: dispenses a cookie, 60 s cooldown. DEVIATION: canon names no snack; a cookie is used. |
| Hanging pose | line 131 | Client `IClientItemExtensions.getArmPose`: both arms straight up gripping the lift spars whenever the open glider is held off the ground (R-ANIM minimal: no playerAnimator; legs looped over the stabilisers are not posed — recorded as an R-ANIM follow-up). The open model's third-person transform draws the glider above the hands. |

Multi-person carrying in strong wind (line 139), air-surfing and windsurfing (lines 140-141) are
deferred (R-SURF). Crafting the staff at a temple workbench (line 159) and mechanist loot are
Plan 4C; this plan registers the items (obtainable via `/give` and 4C's loot).

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/StaffWear.java`
- Create: `src/main/java/com/avatarbending/item/air/AirbenderStaffItem.java`
- Create: `src/main/java/com/avatarbending/core/air/GliderController.java`
- Create: `src/main/java/com/avatarbending/client/air/GliderItemExtensions.java`
- Modify: `src/main/java/com/avatarbending/client/air/AirClientSetup.java` (item property)
- Modify: `src/main/java/com/avatarbending/core/air/AirData.java` (hover + launch session fields)
- Modify: `src/main/java/com/avatarbending/registry/AirItems.java` (append 2 items)
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append)
- Create: `src/main/java/com/avatarbending/gametest/air/AirGliderGameTests.java`

**Interfaces:**
- Consumes: Task 10 `GliderPhysics`, `StaffFocus`, `AirFocusItem`; Task 6
  `AirClothingHandler.bonusFor(p).gliderDrainFactor()`; Task 9 `AirClientSetup`,
  `AirAppearanceCache`; Task 2 `AirCapability.sync`, `AirBenders`; Plan 1A `BenderCapability.sync`.
- Produces:
  - `StaffWear.MELEE_WEAR = 2`, `StaffWear.BENDING_WEAR = 0`.
  - `AirbenderStaffItem.Variant { AIRBENDER_STAFF, MECHANIST_GLIDER }` (`durability()`,
    `focus()`, `meleeDamage()`, `dispensesSnacks()`); `AirbenderStaffItem.OPEN_TAG`,
    `static boolean isOpen(ItemStack)`, `static void setOpen(ItemStack, boolean)`, `variant()`.
  - `GliderController`: `SNACK_COOLDOWN_TICKS`, `static boolean tryLaunch(ServerPlayer)`,
    `static void tickGlider(ServerPlayer, AirData)`, `static void stopGliding(ServerPlayer, AirData)`,
    `static Optional<ItemStack> heldOpenGlider(Player)`, `static boolean sampleUpdraft(Player)`,
    `static int spinTick(ServerPlayer)` (returns projectiles deflected, or -1 when it hovered),
    `static boolean dispenseSnack(ServerPlayer, Item glider)`.
  - `AirData`: `int hoverTicks()`, `void setHoverTicks(int)`, `long glideStartGameTime()`,
    `void setGlideStartGameTime(long)`.
  - `AirItems.AIRBENDER_STAFF`, `AirItems.MECHANIST_GLIDER`.

- [ ] **Step 1: `StaffWear`, `AirData` fields, and the failing GameTests**

`src/main/java/com/avatarbending/core/air/StaffWear.java`:

```java
package com.avatarbending.core.air;

/**
 * Air spec lines 144-146: "the staff takes durability damage on melee hits and effectively none on
 * bending use. Hitting people with it is the wrong way to use it". Pure.
 */
public final class StaffWear {
    public static final int MELEE_WEAR = 2;
    public static final int BENDING_WEAR = 0;

    private StaffWear() {}
}
```

In `src/main/java/com/avatarbending/core/air/AirData.java`, replace:

```java
    public void setLastCueGameTime(long gameTime) { lastCueGameTime = gameTime; }
```

with:

```java
    public void setLastCueGameTime(long gameTime) { lastCueGameTime = gameTime; }

    // --- Session only (Task 11, glider staff) ---
    private int hoverTicks;
    private long glideStartGameTime = Long.MIN_VALUE / 4;

    public int hoverTicks() { return hoverTicks; }
    public void setHoverTicks(int ticks) { hoverTicks = Math.max(0, ticks); }
    public long glideStartGameTime() { return glideStartGameTime; }
    public void setGlideStartGameTime(long gameTime) { glideStartGameTime = gameTime; }
```

`src/main/java/com/avatarbending/gametest/air/AirGliderGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.GliderController;
import com.avatarbending.core.air.GliderPhysics;
import com.avatarbending.core.air.StaffFocus;
import com.avatarbending.core.air.StaffWear;
import com.avatarbending.item.air.AirFocus;
import com.avatarbending.item.air.AirbenderStaffItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirGliderGameTests {

    private AirGliderGameTests() {}

    private static ItemStack openStaff() {
        ItemStack s = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        AirbenderStaffItem.setOpen(s, true);
        return s;
    }

    @GameTest(template = "empty")
    public static void sneakUseSnapsTheWingsOpenAndShut(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        player.setShiftKeyDown(true);

        staff.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(AirbenderStaffItem.isOpen(staff), "one snap opens all four wings");
        staff.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertFalse(AirbenderStaffItem.isOpen(staff), "one snap folds them back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anAirbenderLaunchesForAChiBurst(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 3, 3, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        float chi = state.chi().get();

        helper.assertTrue(GliderController.tryLaunch(bender), "an airbender with chi launches");
        helper.assertTrue(AirTestSupport.airData(bender).state().isGliding(), "and is now gliding");
        helper.assertTrue(Math.abs(chi - GliderPhysics.LAUNCH_CHI - state.chi().get()) < 1e-4f, "launch costs the burst");
        helper.assertTrue(bender.getDeltaMovement().y > 0.5, "the burst lifts");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aNonBenderCannotLaunchAtAll(GameTestHelper helper) {
        ServerPlayer plain = AirTestSupport.placedPlayer(helper, 3, 3, 3, 0f, 0f);
        BenderState state = AirTestSupport.makeNonBender(plain);
        plain.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        float chi = state.chi().get();

        helper.assertFalse(GliderController.tryLaunch(plain), "the reason a non-bender cannot use the staff");
        helper.assertFalse(AirTestSupport.airData(plain).state().isGliding(), "not gliding");
        helper.assertTrue(state.chi().get() == chi, "no chi touched");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aClosedStaffOrNoChiCannotLaunch(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 3, 3, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
        helper.assertFalse(GliderController.tryLaunch(bender), "a closed staff is a quarterstaff, not a glider");

        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        state.chi().spend(state.chi().get() - 1f);
        helper.assertFalse(GliderController.tryLaunch(bender), "not enough chi for the burst");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void glidingDrainsChiAndSinksGently(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f); // open lane, no floor
        BenderState state = AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        AirData data = AirTestSupport.airData(bender);
        data.state().setGliding(true);
        bender.setDeltaMovement(Vec3.ZERO);
        float chi = state.chi().get();

        for (int i = 0; i < 20; i++) GliderController.tickGlider(bender, data);

        helper.assertTrue(data.state().isGliding(), "still gliding while airborne with chi");
        helper.assertTrue(state.chi().get() < chi - 20 * GliderPhysics.BASE_DRAIN_PER_TICK * 0.25f,
                "chi drains every tick (got " + (chi - state.chi().get()) + ")");
        double vy = bender.getDeltaMovement().y;
        helper.assertTrue(vy < 0 && vy > -0.5, "sinks gently, never climbs and never free-falls (vy " + vy + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void glidingEndsWhenChiRunsOut(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        AirData data = AirTestSupport.airData(bender);
        data.state().setGliding(true);
        state.chi().spend(state.chi().get());

        GliderController.tickGlider(bender, data);

        helper.assertFalse(data.state().isGliding(), "no strength left to maintain the currents");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCliffFaceIsAnUpdraft(GameTestHelper helper) {
        for (int y = 0; y <= 5; y++) helper.setBlock(5, y, 3, Blocks.STONE); // the cliff
        helper.setBlock(11, 0, 8, Blocks.STONE); // ground 5 below the open-air player: no chasm either
        ServerPlayer nearCliff = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f);  // air below, cliff 2 east
        ServerPlayer openAir = AirTestSupport.placedPlayer(helper, 11, 5, 8, 0f, 0f);

        helper.assertTrue(GliderController.sampleUpdraft(nearCliff), "air rises along a cliff face");
        helper.assertFalse(GliderController.sampleUpdraft(openAir), "no cliff, no drop: no updraft");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meleeWearsTheStaffAndBendingDoesNot(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        bender.setItemInHand(InteractionHand.MAIN_HAND, staff);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 5));

        staff.getItem().hurtEnemy(staff, zombie, bender);
        helper.assertTrue(staff.getDamageValue() == StaffWear.MELEE_WEAR, "a melee hit costs durability");

        for (int i = 0; i < 20; i++) GliderController.spinTick(bender);     // bending: spin
        AirbenderStaffItem.setOpen(staff, true);
        GliderController.tryLaunch(bender);                                // bending: launch
        helper.assertTrue(staff.getDamageValue() == StaffWear.MELEE_WEAR, "bending use costs none");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theTooltipSaysHittingPeopleIsTheWrongUse(GameTestHelper helper) {
        var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>();
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        staff.getItem().appendHoverText(staff, helper.getLevel(), lines, net.minecraft.world.item.TooltipFlag.NORMAL);
        helper.assertTrue(lines.stream().anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                        && t.getKey().equals("item.avatarbending.airbender_staff.wrong_use")),
                "the item says so");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSpunStaffThrowsBackAnIncomingArrow(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f); // facing +Z
        bender.setOnGround(true);
        AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
        BlockPos a = helper.absolutePos(new BlockPos(3, 2, 5));
        Arrow arrow = new Arrow(helper.getLevel(), a.getX() + 0.5, a.getY(), a.getZ() + 0.5);
        arrow.setDeltaMovement(0, 0, -1.5); // flying at the bender's face
        helper.getLevel().addFreshEntity(arrow);

        int deflected = GliderController.spinTick(bender);

        helper.assertTrue(deflected == 1, "one arrow thrown back");
        helper.assertTrue(arrow.getDeltaMovement().z > 0, "it now flies away");
        helper.assertTrue(arrow.getOwner() == bender, "and it is the airbender's now");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aStaffSpunOverheadHoversBriefly(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f); // airborne
        AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
        bender.setDeltaMovement(0, -0.6, 0);

        helper.assertTrue(GliderController.spinTick(bender) == -1, "airborne spin hovers");
        helper.assertTrue(bender.getDeltaMovement().y == 0.0, "hover holds altitude");
        AirTestSupport.airData(bender).setHoverTicks(GliderPhysics.HOVER_MAX_TICKS);
        bender.setDeltaMovement(0, -0.6, 0);
        GliderController.spinTick(bender);
        helper.assertTrue(bender.getDeltaMovement().y < 0, "only briefly: after the budget, you fall");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theMechanistsGliderIsToughAndDispensesASnack(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        ItemStack mech = new ItemStack(AirItems.MECHANIST_GLIDER.get());
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        helper.assertTrue(mech.getMaxDamage() > staff.getMaxDamage(), "tougher");
        helper.assertTrue(StaffFocus.multiplier(AirFocus.of(mech), StaffFocus.Stat.DAMAGE)
                < StaffFocus.multiplier(AirFocus.of(staff), StaffFocus.Stat.DAMAGE), "worse at bending augmentation");

        player.setItemInHand(InteractionHand.OFF_HAND, mech);
        mech.getItem().use(helper.getLevel(), player, InteractionHand.OFF_HAND);
        helper.assertTrue(player.getInventory().contains(new ItemStack(Items.COOKIE)), "twisting the handle dispenses a snack");
        helper.assertTrue(player.getCooldowns().isOnCooldown(mech.getItem()), "and it has to refill");
        helper.succeed();
    }
}
```

- [ ] **Step 2: Implement the item**

`src/main/java/com/avatarbending/item/air/AirbenderStaffItem.java`:

```java
package com.avatarbending.item.air;

import com.avatarbending.core.air.GliderController;
import com.avatarbending.core.air.StaffFocus;
import com.avatarbending.core.air.StaffWear;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** The glider staff (Air spec §3): item, quarterstaff, focus, and the key into GliderController. */
public class AirbenderStaffItem extends Item implements AirFocusItem {

    public enum Variant {
        AIRBENDER_STAFF(120, StaffFocus.Kind.AIRBENDER_STAFF, 3.0, false),
        MECHANIST_GLIDER(400, StaffFocus.Kind.MECHANIST_GLIDER, 3.5, true);

        private final int durability;
        private final StaffFocus.Kind focus;
        private final double meleeDamage;
        private final boolean dispensesSnacks;

        Variant(int durability, StaffFocus.Kind focus, double meleeDamage, boolean dispensesSnacks) {
            this.durability = durability;
            this.focus = focus;
            this.meleeDamage = meleeDamage;
            this.dispensesSnacks = dispensesSnacks;
        }

        public int durability() { return durability; }
        public StaffFocus.Kind focus() { return focus; }
        public double meleeDamage() { return meleeDamage; }
        public boolean dispensesSnacks() { return dispensesSnacks; }
    }

    public static final String OPEN_TAG = "Open";
    private static final int USE_DURATION = 72000;

    private final Variant variant;
    private final Multimap<Attribute, AttributeModifier> mainHandModifiers;

    public AirbenderStaffItem(Properties properties, Variant variant) {
        super(properties.durability(variant.durability()));
        this.variant = variant;
        this.mainHandModifiers = ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Staff modifier",
                        variant.meleeDamage(), AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Staff modifier",
                        -2.8, AttributeModifier.Operation.ADDITION));
    }

    public Variant variant() { return variant; }

    public static boolean isOpen(ItemStack stack) {
        return stack.getItem() instanceof AirbenderStaffItem && stack.hasTag() && stack.getTag().getBoolean(OPEN_TAG);
    }

    public static void setOpen(ItemStack stack, boolean open) {
        stack.getOrCreateTag().putBoolean(OPEN_TAG, open);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {                       // "all four wings... with a single snap"
            if (!level.isClientSide) {
                setOpen(stack, !isOpen(stack));
                level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER,
                        SoundSource.PLAYERS, 0.8f, 1.7f);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (variant.dispensesSnacks() && hand == InteractionHand.OFF_HAND && !isOpen(stack)) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) GliderController.dispenseSnack(sp, this);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (isOpen(stack)) {
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            boolean launched = player instanceof ServerPlayer sp && GliderController.tryLaunch(sp);
            return launched ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);                         // spin the closed staff
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) { return USE_DURATION; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!level.isClientSide && entity instanceof ServerPlayer player && !isOpen(stack)) {
            GliderController.spinTick(player);
        }
    }

    /** "Hitting people with it is the wrong way to use it": melee wears it down. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(StaffWear.MELEE_WEAR, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? mainHandModifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public StaffFocus.Kind focusKind(ItemStack stack) {
        return isOpen(stack) ? StaffFocus.Kind.NONE : variant.focus();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(isOpen(stack)
                ? "item.avatarbending.airbender_staff.open" : "item.avatarbending.airbender_staff.closed")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.avatarbending.airbender_staff.wrong_use")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(com.avatarbending.client.air.GliderItemExtensions.INSTANCE);
    }
}
```

In `src/main/java/com/avatarbending/registry/AirItems.java` add the import
`import com.avatarbending.item.air.AirbenderStaffItem;` and insert directly above
`private AirItems() {}`:

```java
    // --- The glider staff (Air spec §3) ---
    public static final RegistryObject<Item> AIRBENDER_STAFF = ITEMS.register("airbender_staff",
            () -> new AirbenderStaffItem(new Item.Properties(), AirbenderStaffItem.Variant.AIRBENDER_STAFF));
    public static final RegistryObject<Item> MECHANIST_GLIDER = ITEMS.register("mechanist_glider",
            () -> new AirbenderStaffItem(new Item.Properties(), AirbenderStaffItem.Variant.MECHANIST_GLIDER));

```

- [ ] **Step 3: Implement the controller**

`src/main/java/com/avatarbending/core/air/GliderController.java`:

```java
package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.item.air.AirbenderStaffItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/**
 * Server-authoritative glider flight and staff spin (Air spec §3). Physics come from the pure
 * {@link GliderPhysics}; this class only reads the world and applies them.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class GliderController {
    /** DEVIATION (canon names no snack, no refill time): one cookie a minute. */
    public static final int SNACK_COOLDOWN_TICKS = 1200;

    private GliderController() {}

    public static Optional<ItemStack> heldOpenGlider(Player player) {
        if (AirbenderStaffItem.isOpen(player.getMainHandItem())) return Optional.of(player.getMainHandItem());
        if (AirbenderStaffItem.isOpen(player.getOffhandItem())) return Optional.of(player.getOffhandItem());
        return Optional.empty();
    }

    /** "Launch requires a burst of wind - a chi cost, and the reason a non-bender cannot use the staff at all." */
    public static boolean tryLaunch(ServerPlayer player) {
        Optional<BenderState> bender = AirBenders.airBenderState(player);
        if (bender.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.glider_needs_airbender"), true);
            return false;
        }
        if (heldOpenGlider(player).isEmpty() || player.isInWater()) return false;
        if (!bender.get().chi().spend(GliderPhysics.LAUNCH_CHI)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.not_enough_chi"), true);
            return false;
        }
        Vec3 look = player.getLookAngle();
        double[] v = GliderPhysics.launchVelocity(look.x, look.z);
        player.setDeltaMovement(v[0], v[1], v[2]);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.level().playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP,
                SoundSource.PLAYERS, 0.6f, 1.4f);
        AirData.of(player).ifPresent(d -> {
            d.state().setGliding(true);
            d.setGlideStartGameTime(player.level().getGameTime());
        });
        AirCapability.sync(player);
        BenderCapability.sync(player);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        AirData.of(player).ifPresent(data -> {
            if (player.onGround()) data.setHoverTicks(0);
            if (data.state().isGliding()) tickGlider(player, data);
        });
    }

    /** One tick of sustained flight. Public seam for GameTests. */
    public static void tickGlider(ServerPlayer player, AirData data) {
        Optional<BenderState> bender = AirBenders.airBenderState(player);
        long now = player.level().getGameTime();
        boolean inGrace = now - data.glideStartGameTime() < GliderPhysics.LAUNCH_GRACE_TICKS;
        if (bender.isEmpty() || (player.onGround() && !inGrace) || player.isInWater()
                || heldOpenGlider(player).isEmpty()) {
            stopGliding(player, data);
            return;
        }
        boolean updraft = sampleUpdraft(player);
        boolean enclosed = !player.level().canSeeSky(BlockPos.containing(player.getEyePosition()));
        float drain = GliderPhysics.drainPerTick(updraft, enclosed,
                AirClothingHandler.bonusFor(player).gliderDrainFactor());
        if (!bender.get().chi().spend(drain)) {
            stopGliding(player, data);
            return;
        }
        Vec3 v = player.getDeltaMovement();
        Vec3 look = player.getLookAngle();
        double[] next = GliderPhysics.step(v.x, v.y, v.z, look.x, look.y, look.z, updraft);
        player.setDeltaMovement(next[0], next[1], next[2]);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    public static void stopGliding(ServerPlayer player, AirData data) {
        if (!data.state().isGliding()) return;
        data.state().setGliding(false);
        AirCapability.sync(player);
    }

    /** Cliff faces and drops make updrafts (line 137). */
    public static boolean sampleUpdraft(Player player) {
        Level level = player.level();
        BlockPos feet = player.blockPosition();
        for (int i = 1; i <= GliderPhysics.UPDRAFT_AIR_BELOW; i++) {
            if (!level.getBlockState(feet.below(i)).isAir()) return false;   // near the ground: no updraft
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int r = 1; r <= GliderPhysics.CLIFF_REACH; r++) {
                if (!level.getBlockState(feet.relative(dir, r)).isAir()) return true;   // a face beside a drop
            }
        }
        for (int i = GliderPhysics.UPDRAFT_AIR_BELOW + 1; i <= GliderPhysics.OVER_DROP_DEPTH; i++) {
            if (!level.getBlockState(feet.below(i)).isAir()) return false;
        }
        return true;   // a long clear drop: a chasm
    }

    /**
     * One tick of a spun, closed staff. Airborne: hover (returns -1). Grounded: deflect incoming
     * projectiles in front (returns how many). Airbending only - a non-bender just twirls a stick.
     */
    public static int spinTick(ServerPlayer player) {
        Optional<BenderState> bender = AirBenders.airBenderState(player);
        if (bender.isEmpty()) return 0;
        AirData data = AirData.of(player).resolve().orElse(null);
        if (data == null) return 0;

        if (!player.onGround()) {
            if (data.hoverTicks() >= GliderPhysics.HOVER_MAX_TICKS) return 0;
            if (!bender.get().chi().spend(GliderPhysics.HOVER_CHI_PER_TICK)) return 0;
            data.setHoverTicks(data.hoverTicks() + 1);
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.8, 0.0, v.z * 0.8);
            player.hurtMarked = true;
            player.resetFallDistance();
            return -1;
        }

        Vec3 look = player.getLookAngle();
        int deflected = 0;
        for (Projectile p : player.level().getEntitiesOfClass(Projectile.class,
                player.getBoundingBox().inflate(GliderPhysics.DEFLECT_RADIUS),
                p -> p.isAlive() && p.getOwner() != player)) {
            Vec3 v = p.getDeltaMovement();
            Vec3 toPlayer = player.position().subtract(p.position());
            if (!Hypersensitivity.approaching(v.x, v.y, v.z, toPlayer.x, toPlayer.y, toPlayer.z)) continue;
            if (!GliderPhysics.inFrontHalf(look.x, look.z, p.getX() - player.getX(), p.getZ() - player.getZ())) continue;
            if (!bender.get().chi().spend(GliderPhysics.DEFLECT_CHI_PER_PROJECTILE)) break;
            p.setDeltaMovement(v.scale(-GliderPhysics.DEFLECT_SPEED_FACTOR));
            p.setOwner(player);
            p.hurtMarked = true;
            deflected++;
        }
        return deflected;
    }

    /** Mechanist's glider: "dispenses snacks when the handle is twisted" (line 386). */
    public static boolean dispenseSnack(ServerPlayer player, Item glider) {
        if (player.getCooldowns().isOnCooldown(glider)) return false;
        ItemStack snack = new ItemStack(Items.COOKIE);
        if (!player.getInventory().add(snack)) player.drop(snack, false);
        player.getCooldowns().addCooldown(glider, SNACK_COOLDOWN_TICKS);
        return true;
    }
}
```

- [ ] **Step 4: Client — hanging pose and the `open` property**

`src/main/java/com/avatarbending/client/air/GliderItemExtensions.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.item.air.AirbenderStaffItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * The hanging flight pose (Air spec line 131: "grasps the two leading spars of the lift wings").
 * R-ANIM minimal version: both vanilla arms straight overhead, slightly spread. Only reached via
 * AirbenderStaffItem#initializeClient, which Forge calls on the client.
 */
public final class GliderItemExtensions implements IClientItemExtensions {
    public static final GliderItemExtensions INSTANCE = new GliderItemExtensions();

    public static final HumanoidModel.ArmPose GLIDER_HANG = HumanoidModel.ArmPose.create(
            "AVATARBENDING_GLIDER_HANG", true, (model, entity, arm) -> {
                model.rightArm.xRot = (float) Math.PI;
                model.rightArm.yRot = 0f;
                model.rightArm.zRot = 0.3f;
                model.leftArm.xRot = (float) Math.PI;
                model.leftArm.yRot = 0f;
                model.leftArm.zRot = -0.3f;
            });

    private GliderItemExtensions() {}

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (AirbenderStaffItem.isOpen(stack)
                && (!entity.onGround() || AirAppearanceCache.get(entity.getId()).gliding())) {
            return GLIDER_HANG;
        }
        return null; // vanilla pose
    }
}
```

In `src/main/java/com/avatarbending/client/air/AirClientSetup.java`, add the imports

```java
import com.avatarbending.item.air.AirbenderStaffItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
```

and add this method below `registerOverlays`:

```java
    /** Drives the `open` override in the staff models (Task 10's gen_air_staff.py). */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ResourceLocation open = new ResourceLocation(AvatarBending.MODID, "open");
            ItemProperties.register(AirItems.AIRBENDER_STAFF.get(), open,
                    (stack, level, entity, seed) -> AirbenderStaffItem.isOpen(stack) ? 1f : 0f);
            ItemProperties.register(AirItems.MECHANIST_GLIDER.get(), open,
                    (stack, level, entity, seed) -> AirbenderStaffItem.isOpen(stack) ? 1f : 0f);
        });
    }
```

- [ ] **Step 5: Lang (append to the air block)**

```json
  "item.avatarbending.airbender_staff": "Airbender Staff",
  "item.avatarbending.mechanist_glider": "Mechanist's Glider",
  "item.avatarbending.airbender_staff.closed": "Closed - sneak and use to snap the wings open",
  "item.avatarbending.airbender_staff.open": "Open - use to launch on a burst of wind",
  "item.avatarbending.airbender_staff.wrong_use": "Striking people with it is the wrong way to use it",
  "message.avatarbending.glider_needs_airbender": "Only an airbender can raise the wind to fly it"
```

- [ ] **Step 6: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL (`ClientBoundaryTest`: `GliderController` references only
`item/air/AirbenderStaffItem`, never a client class; the client extension is only named from
`item/`, which the test does not scan and Forge only calls on the client).
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass (12 new `airglidergametests.*`). The dedicated GameTest server
must not throw `NoClassDefFoundError` for `GliderItemExtensions` — that proves the client class
stays unreached on a server.

- [ ] **Step 7: Prove the tests can fail**

(a) In `tryLaunch`, delete the `if (bender.isEmpty()) {...}` block and spend from
`BenderData.of(player).resolve().orElseThrow().state()` instead. Expected:
`anonbendercannotlaunchatall` FAILS. Restore.
(b) In `tickGlider`, delete the chi spend (`if (!bender.get().chi().spend(drain)) {...}`). Expected:
`glidingdrainschiandsinksgently` and `glidingendswhenchirunsout` FAIL. Restore.
(c) In `AirbenderStaffItem.hurtEnemy`, change `StaffWear.MELEE_WEAR` to `0`. Expected:
`meleewearsthestaffandbendingdoesnot` FAILS. Restore. Then add
`player.getMainHandItem().hurtAndBreak(1, player, e -> {});` at the top of `spinTick`. Expected:
the same test FAILS at "bending use costs none". Restore.
(d) In `spinTick`, delete `p.setOwner(player);`. Expected: `aspunstaffthrowsbackanincomingarrow`
FAILS at "it is the airbender's now". Restore. Then change `v.scale(-GliderPhysics.DEFLECT_SPEED_FACTOR)`
to `v.scale(GliderPhysics.DEFLECT_SPEED_FACTOR)`. Expected: the same test FAILS at "it now flies
away". Restore.
(e) In `spinTick`, delete `if (data.hoverTicks() >= GliderPhysics.HOVER_MAX_TICKS) return 0;`.
Expected: `astaffspunoverheadhoversbriefly` FAILS. Restore.
(f) In `sampleUpdraft`, return `true` at the top. Expected: `aclifffaceisanupdraft` FAILS. Restore.
Re-run: all PASS.

- [ ] **Step 8: runClient log check**

Run `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runClient --console=plain`
in the background; stop it after the resource reload completes. `run/logs/latest.log` must show no
`Unable to load model` for `avatarbending:item/airbender_staff*` / `mechanist_glider*` and no
exception from `ItemProperties`/`GliderItemExtensions`. Seeing the hanging pose needs a human in a
world; record it as unverified (with the open-model display transform as the likely tuning point).

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/StaffWear.java src/main/java/com/avatarbending/item/air/AirbenderStaffItem.java src/main/java/com/avatarbending/core/air/GliderController.java src/main/java/com/avatarbending/client/air/GliderItemExtensions.java src/main/java/com/avatarbending/client/air/AirClientSetup.java src/main/java/com/avatarbending/core/air/AirData.java src/main/java/com/avatarbending/registry/AirItems.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/air/AirGliderGameTests.java
git commit -m "feat(air): glider staff and mechanist's glider with server-driven flight and staff spin

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
### Task 12: Arrow tattoos, head styles, and `/bending air` debug commands

**Arrow tattoos** (Air spec lines 219-224, ruling R-TATTOO): "Five light-blue arrows: a primary
arrow from the base of the spine, up the back, over the shaven head, ending with the triangle's
bottom tip between the eyebrows; one down each limb ending in arrowheads on the backs of the hands
and the tops of the feet." Rendered by a client `RenderLayer` added to both player renderers
(wide and slim arms) whenever `AirAppearanceCache` says the player is tattooed — the flag reaches
other clients through Task 2's appearance packet. The ceremony that sets it is Plan 4C's; here the
debug command sets it.

**Head style** (lines 228-230): SHAVED paints a light-complexion scalp over the head's top, sides
and back and hides the hat (outer hair) layer; FOREHEAD paints only the front half of the scalp and
the hairline and keeps the hat layer ("leave the back of the hair uncut"). DEVIATION: the real skin
cannot be recoloured without reading the skin texture; the overlay uses the canon Air Nomad
complexion ("light complexion", line 379). The spec's "shaved head on the player skin/model"
(line 98) is honoured on the model.

Overlays are drawn on **slightly inflated copies** of the player model (0.01 scalp, 0.02 tattoos)
so they never z-fight the skin, and they copy the parent model's pose every frame. Armour, drawn
later and far more inflated, covers them as it should.

**Debug commands** — `command/air/AirCommand`, a separate `@EventBusSubscriber` (no shared-file
hook needed; Brigadier merges its `bending` literal with `BendCommand`'s, both permission 2):
`/bending air tattoo <true|false>`, `/bending air head <none|shaved|forehead>`,
`/bending air attachment get|set <0-100>`, `/bending air tiers get|set <0-36>`,
`/bending air vow <true|false>`. Each is a thin wrapper over a public static helper that GameTests
drive directly.

**Files:**
- Create: `build_scripts/air/gen_air_tattoo.py` (+ 4 PNG outputs)
- Create: `src/main/java/com/avatarbending/client/air/AirAppearanceLayer.java`
- Create: `src/main/java/com/avatarbending/client/air/AirHeadStyleHooks.java`
- Modify: `src/main/java/com/avatarbending/client/air/AirClientSetup.java` (add layers)
- Create: `src/main/java/com/avatarbending/command/air/AirCommand.java`
- Create: `src/main/java/com/avatarbending/gametest/air/AirAppearanceGameTests.java`

**Interfaces:**
- Consumes: Task 2 `AirAppearanceCache`, `AirCapability.sync`, `SSyncAirPacket`; Task 1 `HeadStyle`, `AirState`.
- Produces:
  - `AirAppearanceLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>, boolean slim)`,
    constants `TATTOO_WIDE`, `TATTOO_SLIM`, `SCALP_SHAVED`, `SCALP_FOREHEAD`, `static void verifyTextures()`.
  - `AirCommand.Result(boolean ok, String message)`; `static Result setTattooed(ServerPlayer, boolean)`,
    `setHeadStyle(ServerPlayer, String)`, `setAttachment(ServerPlayer, float)`,
    `describeAttachment(ServerPlayer)`, `setTiers(ServerPlayer, int)`, `describeTiers(ServerPlayer)`,
    `setStrictVow(ServerPlayer, boolean)`.

- [ ] **Step 1: Textures (Pillow)**

`build_scripts/air/gen_air_tattoo.py`:

```python
"""Pillow overlays on the 64x64 player skin layout: the Air Nomad arrow tattoos (wide and slim
arms) and the two head styles (Air spec lines 219-230).

    python build_scripts/air/gen_air_tattoo.py

Box UV faces (u, v, w, h, d): top (u+d, v), bottom (u+d+w, v), right (u, v+d), front (u+d, v+d),
left (u+d+w, v+d), back (u+d+w+d, v+d). "Right" is the player's right side of that box, so the
outer face of the right arm is its "right" strip and of the left arm its "left" strip.
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'entity', 'air')

BLUE = (100, 180, 235, 255)     # "light-blue arrows"
SKIN = (236, 198, 160, 255)     # "a light complexion" (line 379)
SKIN_SHADE = (222, 182, 146, 255)

HEAD = (0, 0, 8, 8, 8)
BODY = (16, 16, 8, 12, 4)
R_LEG = (0, 16, 4, 12, 4)
L_LEG = (16, 48, 4, 12, 4)


def arm_boxes(slim):
    w = 3 if slim else 4
    return (40, 16, w, 12, 4), (32, 48, w, 12, 4)


def face(box, name):
    u, v, w, h, d = box
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h),
            'back': (u + d + w + d, v + d, w, h)}[name]


def centre_line(d, rect, top=0, bottom=None):
    x, y, w, h = rect
    bottom = h if bottom is None else bottom
    cx = x + w // 2 - 1
    width = 2 if w >= 4 else 1
    d.rectangle([cx, y + top, cx + width - 1, y + bottom - 1], fill=BLUE)


def arrowhead_down(d, rect, tip_row):
    """A small triangle pointing down, its tip at rect row tip_row."""
    x, y, w, h = rect
    cx = x + (w - 1) / 2
    tip = y + tip_row
    d.polygon([(cx - (w // 2), tip - 2), (cx + (w // 2), tip - 2), (cx, tip)], fill=BLUE)


def tattoo(slim):
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Primary arrow: base of the spine, up the back, over the head, tip between the eyebrows.
    centre_line(d, face(BODY, 'back'))
    centre_line(d, face(HEAD, 'back'))
    centre_line(d, face(HEAD, 'top'))
    fx, fy, fw, fh = face(HEAD, 'front')
    d.polygon([(fx + 1, fy), (fx + fw - 2, fy), (fx + fw // 2, fy + 3), (fx + fw // 2 - 1, fy + 3)], fill=BLUE)
    # One down each arm, arrowhead on the back of the hand (outer face, bottom rows).
    right_arm, left_arm = arm_boxes(slim)
    for box, side in ((right_arm, 'right'), (left_arm, 'left')):
        centre_line(d, face(box, 'top'))
        centre_line(d, face(box, side), 0, 9)
        arrowhead_down(d, face(box, side), 11)
    # One down each leg, arrowhead on the top of the foot (front face, bottom rows).
    for box in (R_LEG, L_LEG):
        centre_line(d, face(box, 'front'), 0, 9)
        arrowhead_down(d, face(box, 'front'), 11)
    return img


def scalp(style):
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    tx, ty, tw, th = face(HEAD, 'top')
    fx, fy, fw, fh = face(HEAD, 'front')
    if style == 'shaved':
        d.rectangle([tx, ty, tx + tw - 1, ty + th - 1], fill=SKIN)
        for side in ('right', 'left'):
            x, y, w, h = face(HEAD, side)
            d.rectangle([x, y, x + w - 1, y + 3], fill=SKIN)
        bx, by, bw, bh = face(HEAD, 'back')
        d.rectangle([bx, by, bx + bw - 1, by + 5], fill=SKIN)
        d.line([bx, by + 5, bx + bw - 1, by + 5], fill=SKIN_SHADE)
    else:  # forehead: front half of the crown only; the back of the hair is left uncut
        d.rectangle([tx, ty + th // 2, tx + tw - 1, ty + th - 1], fill=SKIN)
    d.rectangle([fx, fy, fx + fw - 1, fy + 1], fill=SKIN)       # hairline on the forehead
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    tattoo(False).save(os.path.join(OUT, 'arrow_tattoo_wide.png'))
    tattoo(True).save(os.path.join(OUT, 'arrow_tattoo_slim.png'))
    scalp('shaved').save(os.path.join(OUT, 'scalp_shaved.png'))
    scalp('forehead').save(os.path.join(OUT, 'scalp_forehead.png'))
    print('wrote 4 overlays to', OUT)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/air/gen_air_tattoo.py`
Expected: `wrote 4 overlays to .../textures/entity/air`.

Inspect the result without a GUI: write an 8x upscale to a file and view it with the Read tool.

```bash
python -c "from PIL import Image; Image.open('src/main/resources/assets/avatarbending/textures/entity/air/arrow_tattoo_wide.png').resize((512,512), Image.NEAREST).save('build/tattoo_preview.png')"
```

Check in `build/tattoo_preview.png` (never committed): a vertical stripe on the body back
(x 32-40, y 20-32), on the head back and head top, a downward triangle at the top of the face,
and stripes ending in downward triangles on the outer arm strips (x 40-44 / 40-44 at y 52+) and
the leg fronts. Repeat for `arrow_tattoo_slim.png` and the two scalp files.

- [ ] **Step 2: The render layer and head-style hook**

`src/main/java/com/avatarbending/client/air/AirAppearanceLayer.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.HeadStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Arrow tattoos and head-style overlays (Air spec lines 219-230, R-TATTOO). Reads only
 * AirAppearanceCache, which the server fills for every tracked player.
 */
public class AirAppearanceLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation TATTOO_WIDE = tex("arrow_tattoo_wide");
    public static final ResourceLocation TATTOO_SLIM = tex("arrow_tattoo_slim");
    public static final ResourceLocation SCALP_SHAVED = tex("scalp_shaved");
    public static final ResourceLocation SCALP_FOREHEAD = tex("scalp_forehead");
    private static final float SCALP_INFLATE = 0.01f;
    private static final float TATTOO_INFLATE = 0.02f;

    private final boolean slim;
    private final PlayerModel<AbstractClientPlayer> scalpModel;
    private final PlayerModel<AbstractClientPlayer> tattooModel;

    public AirAppearanceLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                              boolean slim) {
        super(parent);
        this.slim = slim;
        this.scalpModel = bake(SCALP_INFLATE, slim);
        this.tattooModel = bake(TATTOO_INFLATE, slim);
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(AvatarBending.MODID, "textures/entity/air/" + name + ".png");
    }

    private static PlayerModel<AbstractClientPlayer> bake(float inflate, boolean slim) {
        return new PlayerModel<>(LayerDefinition.create(
                PlayerModel.createMesh(new CubeDeformation(inflate), slim), 64, 64).bakeRoot(), slim);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        AirAppearanceCache.Appearance look = AirAppearanceCache.get(player.getId());
        if (!look.tattooed() && look.headStyle() == HeadStyle.NONE) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0f);

        if (look.headStyle() != HeadStyle.NONE) {
            getParentModel().copyPropertiesTo(scalpModel);
            scalpModel.setAllVisible(false);
            scalpModel.head.visible = true;
            ResourceLocation texture = look.headStyle() == HeadStyle.SHAVED ? SCALP_SHAVED : SCALP_FOREHEAD;
            scalpModel.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)),
                    light, overlay, 1f, 1f, 1f, 1f);
        }
        if (look.tattooed()) {
            getParentModel().copyPropertiesTo(tattooModel);
            tattooModel.setAllVisible(true);
            tattooModel.hat.visible = false;
            tattooModel.jacket.visible = false;
            tattooModel.leftSleeve.visible = false;
            tattooModel.rightSleeve.visible = false;
            tattooModel.leftPants.visible = false;
            tattooModel.rightPants.visible = false;
            tattooModel.renderToBuffer(pose,
                    buffers.getBuffer(RenderType.entityCutoutNoCull(slim ? TATTOO_SLIM : TATTOO_WIDE)),
                    light, overlay, 1f, 1f, 1f, 1f);
        }
    }

    /** Log a missing overlay at error level once per resource reload (controller rule). */
    public static void verifyTextures() {
        var resources = Minecraft.getInstance().getResourceManager();
        for (ResourceLocation id : List.of(TATTOO_WIDE, TATTOO_SLIM, SCALP_SHAVED, SCALP_FOREHEAD)) {
            if (resources.getResource(id).isEmpty()) {
                AvatarBending.LOGGER.error("Air appearance texture missing: {} - tattoos/head styles will render wrong", id);
            }
        }
    }
}
```

`src/main/java/com/avatarbending/client/air/AirHeadStyleHooks.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.HeadStyle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A fully shaved head hides the hat (outer hair) layer. RenderPlayerEvent.Pre fires after
 * PlayerRenderer#setModelProperties (Forge patch), which re-applies the skin's own part toggles
 * every frame, so nothing needs restoring afterwards.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AirHeadStyleHooks {
    private AirHeadStyleHooks() {}

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (AirAppearanceCache.get(event.getEntity().getId()).headStyle() == HeadStyle.SHAVED) {
            event.getRenderer().getModel().hat.visible = false;
        }
    }
}
```

In `src/main/java/com/avatarbending/client/air/AirClientSetup.java`, add the imports

```java
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.model.EntityModel;
import net.minecraftforge.client.event.EntityRenderersEvent;
```

and add this method:

```java
    /** Arrow tattoos + head styles on both player models (wide "default" and "slim"). */
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        int added = 0;
        for (String skin : event.getSkins()) {
            LivingEntityRenderer<? extends Player, ? extends EntityModel<? extends Player>> renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new AirAppearanceLayer(playerRenderer, "slim".equals(skin)));
                added++;
            }
        }
        if (added == 0) {
            AvatarBending.LOGGER.error("Air appearance layer: no player renderers found - arrow tattoos will not render");
        } else {
            AvatarBending.LOGGER.info("Air appearance layer attached to {} player renderer(s)", added);
        }
        AirAppearanceLayer.verifyTextures();
    }
```

- [ ] **Step 3: Debug commands**

`src/main/java/com/avatarbending/command/air/AirCommand.java`:

```java
package com.avatarbending.command.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirCapability;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.Locale;

/**
 * {@code /bending air ...} debug commands for GameTests and humans. Brigadier merges this
 * {@code bending} literal with BendCommand's; both require permission 2.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirCommand {
    public record Result(boolean ok, String message) {}

    private AirCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bending")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("air")
                .then(Commands.literal("tattoo")
                    .then(Commands.argument("on", BoolArgumentType.bool())
                        .executes(ctx -> reply(ctx.getSource(), setTattooed(
                                ctx.getSource().getPlayerOrException(), BoolArgumentType.getBool(ctx, "on"))))))
                .then(Commands.literal("head")
                    .then(Commands.argument("style", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                Arrays.stream(HeadStyle.values()).map(HeadStyle::getSerializedName), builder))
                        .executes(ctx -> reply(ctx.getSource(), setHeadStyle(
                                ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "style"))))))
                .then(Commands.literal("attachment")
                    .then(Commands.literal("get")
                        .executes(ctx -> reply(ctx.getSource(), describeAttachment(ctx.getSource().getPlayerOrException()))))
                    .then(Commands.literal("set")
                        .then(Commands.argument("value", FloatArgumentType.floatArg(0f, AirState.MAX_ATTACHMENT))
                            .executes(ctx -> reply(ctx.getSource(), setAttachment(
                                    ctx.getSource().getPlayerOrException(), FloatArgumentType.getFloat(ctx, "value")))))))
                .then(Commands.literal("tiers")
                    .then(Commands.literal("get")
                        .executes(ctx -> reply(ctx.getSource(), describeTiers(ctx.getSource().getPlayerOrException()))))
                    .then(Commands.literal("set")
                        .then(Commands.argument("count", IntegerArgumentType.integer(0, AirState.TIER_COUNT))
                            .executes(ctx -> reply(ctx.getSource(), setTiers(
                                    ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "count")))))))
                .then(Commands.literal("vow")
                    .then(Commands.argument("strict", BoolArgumentType.bool())
                        .executes(ctx -> reply(ctx.getSource(), setStrictVow(
                                ctx.getSource().getPlayerOrException(), BoolArgumentType.getBool(ctx, "strict"))))))));
    }

    private static int reply(CommandSourceStack source, Result result) {
        if (result.ok()) source.sendSuccess(() -> Component.literal(result.message()), false);
        else source.sendFailure(Component.literal(result.message()));
        return result.ok() ? 1 : 0;
    }

    private static AirState air(ServerPlayer p) {
        return AirData.of(p).resolve().orElseThrow().state();
    }

    public static Result setTattooed(ServerPlayer player, boolean on) {
        air(player).setTattooed(on);
        AirCapability.sync(player);
        return new Result(true, on ? "Arrow tattoos applied" : "Arrow tattoos removed");
    }

    public static Result setHeadStyle(ServerPlayer player, String raw) {
        String wanted = raw == null ? "" : raw.toLowerCase(Locale.ROOT);
        HeadStyle style = HeadStyle.byName(wanted);
        if (!style.getSerializedName().equals(wanted)) {
            return new Result(false, "Unknown head style '" + raw + "'. Valid: none, shaved, forehead.");
        }
        air(player).setHeadStyle(style);
        AirCapability.sync(player);
        return new Result(true, "Head style: " + style.getSerializedName());
    }

    public static Result setAttachment(ServerPlayer player, float value) {
        air(player).setAttachment(value);
        return new Result(true, "Attachment " + air(player).getAttachment());
    }

    public static Result describeAttachment(ServerPlayer player) {
        AirState s = air(player);
        return new Result(true, String.format(Locale.ROOT,
                "Attachment %.1f, kill score %.1f, %ds since last kill, temple-barred %s, strict vow %s",
                s.getAttachment(), s.getKillScore(), s.getSecondsSinceLastKill(), s.isTempleBarred(), s.isStrictVow()));
    }

    public static Result setTiers(ServerPlayer player, int count) {
        air(player).setClearedTierCount(count);
        AirCapability.sync(player);
        return new Result(true, "Cleared tiers: " + air(player).clearedTierCount() + "/" + AirState.TIER_COUNT);
    }

    public static Result describeTiers(ServerPlayer player) {
        return new Result(true, "Cleared tiers: " + air(player).clearedTierCount() + "/" + AirState.TIER_COUNT);
    }

    public static Result setStrictVow(ServerPlayer player, boolean strict) {
        air(player).setStrictVow(strict);
        AirCapability.sync(player);
        return new Result(true, strict ? "Strict vow taken" : "Strict vow released");
    }
}
```

- [ ] **Step 4: GameTests**

`src/main/java/com/avatarbending/gametest/air/AirAppearanceGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.command.air.AirCommand;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import com.avatarbending.network.air.SSyncAirPacket;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirAppearanceGameTests {

    private AirAppearanceGameTests() {}

    @GameTest(template = "empty")
    public static void commandHelpersDriveTheAirState(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        AirState s = AirTestSupport.airData(player).state();

        helper.assertTrue(AirCommand.setTattooed(player, true).ok() && s.isTattooed(), "tattoo on");
        helper.assertTrue(AirCommand.setHeadStyle(player, "SHAVED").ok() && s.getHeadStyle() == HeadStyle.SHAVED, "head shaved");
        helper.assertFalse(AirCommand.setHeadStyle(player, "mohawk").ok(), "an unknown style is refused");
        helper.assertTrue(s.getHeadStyle() == HeadStyle.SHAVED, "and changes nothing");
        helper.assertTrue(AirCommand.setTiers(player, 36).ok() && s.clearedTierCount() == 36, "tiers set");
        helper.assertTrue(AirCommand.setStrictVow(player, true).ok() && s.isStrictVow(), "vow taken");
        helper.assertTrue(AirCommand.setAttachment(player, 42f).ok() && s.getAttachment() == 42f, "attachment set");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTattooedAirbenderLooksTattooedToEveryoneTracking(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        AirCommand.setTattooed(player, true);
        AirCommand.setHeadStyle(player, "forehead");

        SSyncAirPacket seen = SSyncAirPacket.appearance(player.getId(), AirTestSupport.airData(player).state());

        helper.assertTrue(seen.tattooed(), "trackers are told about the tattoos");
        helper.assertTrue(seen.headStyle() == HeadStyle.FOREHEAD, "and the head style");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airCommandsMergeUnderTheExistingBendingRoot(GameTestHelper helper) {
        CommandNode<CommandSourceStack> bending = helper.getLevel().getServer().getCommands()
                .getDispatcher().getRoot().getChild("bending");
        helper.assertTrue(bending != null, "/bending exists");
        helper.assertTrue(bending.getChild("air") != null, "/bending air is registered");
        helper.assertTrue(bending.getChild("awaken") != null, "BendCommand's /bending awaken survived the merge");
        helper.assertTrue(bending.getChild("air").getChild("tattoo") != null
                && bending.getChild("air").getChild("tiers") != null, "air subcommands present");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass (3 new `airappearancegametests.*`), and no
`NoClassDefFoundError` for any `client/air` class on the headless server.

- [ ] **Step 6: Prove the tests can fail**

(a) In `AirCommand.setHeadStyle`, delete the unknown-style `if` block. Expected:
`commandhelpersdrivetheairstate` FAILS ("an unknown style is refused"). Restore.
(b) In `AirCommand.register`, rename the `"air"` literal to `"airx"`. Expected:
`aircommandsmergeundertheexistingbendingroot` FAILS. Restore.
(c) In `SSyncAirPacket.appearance`, pass `false` for `tattooed`. Expected:
`atattooedairbenderlookstattooedtoeveryonetracking` FAILS. Restore. Re-run: all PASS.

- [ ] **Step 7: runClient log check (the only in-game check available for the layer)**

Run `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runClient --console=plain`
in the background; once resources have loaded, stop it. `run/logs/latest.log` must contain
`Air appearance layer attached to 2 player renderer(s)` and must **not** contain
`Air appearance texture missing` or `no player renderers found`. (Confirming the arrows sit where
the texture preview says, on a live player, needs a human with a GUI: `/bending air tattoo true`,
`/bending air head shaved`, F5. Record it as unverified.)

- [ ] **Step 8: Commit**

```bash
git add build_scripts/air/gen_air_tattoo.py src/main/resources/assets/avatarbending/textures/entity/air src/main/java/com/avatarbending/client/air/AirAppearanceLayer.java src/main/java/com/avatarbending/client/air/AirHeadStyleHooks.java src/main/java/com/avatarbending/client/air/AirClientSetup.java src/main/java/com/avatarbending/command/air/AirCommand.java src/main/java/com/avatarbending/gametest/air/AirAppearanceGameTests.java
git commit -m "feat(air): arrow tattoos and head-style overlays on the player, /bending air debug commands

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---
## What Plan 4A deliberately does not include

| Item | Owner | Why |
|---|---|---|
| All sixteen air abilities; wiring `SpiritualAwareness` (regen/cooldown/misfire), `AirChiSampler.multiplier`, `AirClothing` chi regen, `AirFocus.multiplier` and `AirEncounters.onAirAbilityHit` into casting and chi regen | Plan 4B | R-SPLIT, R-CHIWIRE: written against Plan 1D's real `AbilityCaster`/chi line after it merges |
| Unassisted flight itself (the move) | Plan 4B | R-FLIGHT: 4A ships only the zero-attachment predicate `SpiritualAwareness.canFlyUnassisted` |
| Temples, the 36 trials, gates, doors, anointing ceremony (removing the robe, setting `tattooed`), airball, sand-painting block, incense, wind chimes, banner, Pai Sho, staff crafting at the temple workbench, loot for beads/necklace/whistle/pits/mechanist's glider, the air sound pass | Plan 4C | R-SPLIT, R-SOUND, R-NPC |
| In-world head-shaving choice | Plan 4C | spec line 229 "stays a player choice"; 4A exposes it only through `/bending air head` (ruling below) |
| Flying bison, winged lemur, Bonding Day, bison polo, keyed whistle behaviour | Phase 5 | R-BISON |
| Air-surfing, windsurfing, carrying passengers on the glider, Era-of-Raava garb | deferred | R-SURF |
| Wingsuit | never | spec line 161: "out of era... not planned" |
| Selling fruit pies for one silver piece to charity (line 434) | Plan 4C / Phase 5 | no currency or shop exists yet; `AttachmentModel.onGave` is the hook it will call |
| Leg pose of the hanging glider pose (feet looped over the stabilisers) | Plan 1C layer, via 4B | R-ANIM |

---

## Rulings made while writing this plan

Format: `Ruling: what — why — cost if wrong`. The controller should copy these into the ledger.

- Ruling: meditation = sneaking + horizontally still + no attack for 5 s, sustained 5 s — the spec
  names meditation but no Minecraft pose; sneaking is the only deliberate stationary one — cost if
  wrong: one predicate in `MeditationTracker`.
- Ruling: "stored in any container the player owns" = the ender chest plus containers within 8
  blocks (bounded 64 containers, scanned every 5 s) — vanilla has no container ownership — cost if
  wrong: hoarders can stash far away; tune radius or add claim-mod ownership later.
- Ruling: gifted food = meat tossed by any player whose element is not AIR — nation NPCs are
  Phase 5 — cost if wrong: an exploit between friends; tighten when NPCs exist.
- Ruling: kill weights PERSON 25 (players, `Npc`) / ANIMAL 10 / MONSTER 5; temple bar at kill
  score 60, lifted at 20 — "killing raises attachment sharply" with pacifism costing even against
  monsters — cost if wrong: constants only.
- Ruling: glider-drain efficiency goes to the young airbender garb — spec lists it among set
  benefits without naming a set — cost if wrong: move one number.
- Ruling: the necklace carried gives 0.15 attachment resistance — the task scope asks for it; spec
  line 372 ties the necklace to the resisting monk set — cost if wrong: one constant.
- Ruling: the spun staff deflects vanilla `Projectile`s only — fire constructs are Plan 1D's —
  cost if wrong: 4B adds a construct check.
- Ruling: head-style overlay uses the canon Air Nomad complexion, and head style is set only by
  `/bending air head` in 4A — the real skin cannot be recoloured without reading it; the in-world
  choice belongs with 4C's temple — cost if wrong: players with dark skins see a light scalp.
- Ruling: whistle range capped at 48 blocks; mechanist's snack is a cookie from the off hand on a
  60 s cooldown — canon gives neither number nor snack — cost if wrong: constants.
- Ruling: tiers stored as a 36-bit mask indexed 0..35; attachment is never sent to any client —
  spec calls it hidden — cost if wrong: a HUD for attachment would need a packet field.
- Ruling: "high wind" = rain (1) / thunder (2) under open sky — Minecraft has no wind — cost if
  wrong: replace the sampler input when a wind system exists.

---

## Self-Review

**1. Spec coverage** (Air spec section -> task):

| Spec | Task |
|---|---|
| §1 chi conditions: open sky, altitude, autumn, high wind, enclosed, deep underground, no negation, highest floor / lowest ceiling | 4 |
| §2 passives: abundance (floor) | 4 |
| spiritual awareness (hoarding carried/stored, kills, band, meditation, giving, time) | 3, 7 |
| hypersensitivity (FOV cue, shaved head, indoors) | 9 |
| enhanced agility (step, sprint/speed, jump, fall distance via cushion, growing dodge) | 8 |
| air cushion (self at any chi, others if chi allows) | 8 |
| heat regulation | 8 |
| reed in the wind (non-lethal, escalating, while not attacking) | 8 |
| people unused to fighting air | 9 (hook for 4B) |
| autumn | 4 |
| §3 construction (art), flight (minimal lift, chi launch, drain, updrafts, enclosure), hanging pose, closed quarterstaff (durability rule, tooltip), focus multiplier, blade form query, spun in front, spun overhead, mechanist's glider | 10, 11 |
| §4 stage 3 reward: arrow tattoos on the model; head styles | 12 (ceremony: 4C) |
| §6 clothing: young garb, monk, nun, anointing, pilgrim; near-zero armour | 6 |
| §7 items: whistle, metal fans, prayer beads, necklace, sand vials, fruit pies, custard tart, moon peach | 5, 10 |
| §8 vegetarianism with both canon exemptions and the strict vow; pacifism costs, temple bar, restoration | 3, 7 |
| §8 fruit pies: airbender raises the filling, non-bender cannot, raised is better | 5 |
| §9 bison whistle sound (silent puff, animals react) | 5 |
| §10 flight option 2 (predicate only) | 3 |

Gaps: none inside the scope given to 4A; everything else is listed in "does not include".

**2. Placeholder scan.** No "TBD"/"TODO"/"similar to Task N". Every recipe file is written out.
Visual results that need a human with a GUI (garments, ripple, hanging pose, tattoos on a live
player) are named as unverified in their tasks, each with a `runClient` log check that can fail.

**3. Type consistency.** `AirState`/`HeadStyle`/`AirCodec` (Task 1) are used with the same
signatures in Tasks 2, 3, 7, 9, 12. `AirData` grows only by the four explicit anchored edits in
Tasks 7, 8, 9, 11, each anchored on the line the previous task added. `AirBenders.airBenderState`
returns `Optional<BenderState>` everywhere (Tasks 5, 8, 11). `AirClothingHandler.bonusFor(Player)`
returns `AirClothing.Bonus` whose accessors `attachmentResistance()` (Task 7) and
`gliderDrainFactor()` (Task 11) match Task 6's record. `Hypersensitivity.approaching` (Task 9) is
reused by `GliderController.spinTick` (Task 11). `AirTestSupport` helpers (Task 2) are the only
player factories in every air GameTest. `Net`'s air block and `AvatarBending`'s air lines are each
anchored on the text the previous air task wrote.

**Found and fixed while writing:** (a) `LivingEntityUseItemEvent.Finish` fires after the food is
applied (verified in Forge's `LivingEntity` patch), so the starving test reads the level minus the
food's nutrition; (b) a server-driven glide would stop on the launch tick because the server's
`onGround` is stale until the client's next move packet — added `LAUNCH_GRACE_TICKS`;
(c) vanilla kicks players who "float" (vertical delta >= -0.03125) for 80 ticks — `MIN_SINK = 0.04`
and a 40-tick hover cap keep the glider legal; (d) Minecraft yaw grows clockwise, so a positive
relative yaw is to the viewer's right — the HUD and the javadoc were corrected to match;
(e) `BenderCapability`'s clone listener invalidates caps when it finishes, so `AirCapability.clone`
revives them itself.

**Open risk for the 4B merge:** air's `CEILING = 1.5` must stay below Plan 1D's fire noon peak; if
1D lands a lower fire peak, lower air's ceiling rather than raising fire's.

---

## API verification

Verified on 2026-09-18 against the real jars: `javap` (JDK 17) on
`forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (official names) and the Forge 47.4.23 sources jar
(`unzip -p`), including its `patches/` for behaviour of patched vanilla methods. This plan uses **no
reflection on Minecraft members**, so no SRG names are needed. Brigadier (`CommandNode.getChild`,
argument types) and Guava (`ImmutableMultimap`) are separate libraries on the classpath, already
used by `BendCommand`/vanilla; they are standard public API and not in the Forge jar.

| Name | Used in | How verified |
|---|---|---|
| `PacketDistributor.TRACKING_ENTITY`, `.PLAYER` | T2 | javap `PacketDistributor` |
| `PlayerEvent.Clone(Player, Player, boolean)`, `isWasDeath()`, `getOriginal()` | T2 | javap |
| `PlayerEvent.StartTracking.getTarget()` | T2 | javap |
| `ClientPlayerNetworkEvent.LoggingOut` | T2 | javap |
| `FriendlyByteBuf(ByteBuf)`, `readVarInt/readLong/readByte/readFloat/readBoolean` + writers | T2, T9 | javap |
| `LevelReader`/`BlockAndTintGetter.canSeeSky(BlockPos)`, `getBrightness(LightLayer, BlockPos)`, `LightLayer.SKY` | T4, T9, T11 | javap |
| `Level.isRaining/isThundering/getDayTime/getSeaLevel/getGameTime/hasChunk(int,int)/getChunk(int,int) -> LevelChunk` | T4, T7 | javap `Level`, `LevelReader` |
| `LevelChunk.getBlockEntities() -> Map<BlockPos, BlockEntity>` | T7 | javap |
| `GameTestHelper.succeedWhen(Runnable)`, `spawnWithNoFreeWill`, `absolutePos`, `getBlockEntity`, `@GameTest(timeoutTicks)` | T4+ | javap `GameTestHelper` |
| `CropBlock(Properties)`, `getBaseSeedId()`, `CropBlock.AGE`, `BlockBehaviour.Properties.copy`, `ItemNameBlockItem(Block, Properties)`, `Block.getDrops(BlockState, ServerLevel, BlockPos, BlockEntity)` | T5 | javap |
| `FoodProperties.Builder.nutrition/saturationMod/build`, `FoodProperties.isMeat/getNutrition`, `Item.getFoodProperties()` | T5, T7 | javap |
| `Item.appendHoverText(ItemStack, Level, List<Component>, TooltipFlag)`, `use`, `hurtEnemy`, `onUseTick`, `getUseDuration`, `getUseAnimation`, `getDefaultAttributeModifiers(EquipmentSlot)`, `initializeClient(Consumer<IClientItemExtensions>)`, protected `BASE_ATTACK_DAMAGE_UUID/BASE_ATTACK_SPEED_UUID` | T5, T11 | javap -p `Item` |
| `Item.Properties.durability/stacksTo/food` | T5, T11 | javap |
| `ItemCooldowns.addCooldown/isOnCooldown` | T5, T11 | javap |
| `CompoundTag.putUUID/getUUID/hasUUID` | T5, T7, T9 | javap |
| `Animal`, `Mob.getNavigation().stop()`, `Mob.getLookControl().setLookAt(Entity,float,float)` and `(double,double,double)`, `Mob.setTarget/getTarget` | T5, T9 | javap |
| `SoundEvents.HORSE_BREATHE/PHANTOM_FLAP/ARMOR_EQUIP_LEATHER` | T5, T6, T11 | javap |
| `ArmorMaterial` (8 methods), `ArmorItem(ArmorMaterial, ArmorItem.Type, Properties)`, `ArmorItem.Type.{HELMET,CHESTPLATE,LEGGINGS,BOOTS}`, `getDefense()` | T6 | javap |
| `IForgeItem.getArmorTexture(ItemStack, Entity, EquipmentSlot, String)` | T6 | javap `IForgeItem` |
| `AttributeModifier(UUID, String, double, Operation)`, `Operation.ADDITION/MULTIPLY_BASE`, `AttributeInstance.getModifier(UUID)/addTransientModifier/removeModifier(UUID)` | T6, T8 | javap |
| `LivingEvent.LivingJumpEvent(LivingEntity)` | T6, T8 | javap |
| `TagKey.create(ResourceKey, ResourceLocation)`, `Registries.ITEM`, `ItemStack.is(TagKey)`; tag folder `data/<ns>/tags/items/` | T7 | javap; vanilla `client-extra.jar` lists `data/minecraft/tags/items/*.json` for 1.20.1 |
| `LivingEntityUseItemEvent.Finish(LivingEntity, ItemStack, int, ItemStack)`, `getItem()`; fired **after** `finishUsingItem` | T7 | javap; Forge `patches/.../LivingEntity.java.patch` (`onItemUseFinish(this, copy, ..., this.useItem.finishUsingItem(...))`) |
| `ItemTossEvent(ItemEntity, Player)`, `getPlayer()`; `EntityItemPickupEvent.getItem()`; `PlayerEvent.ItemPickupEvent.getOriginalEntity/getStack` | T7 | javap; `@Cancelable` read in sources |
| `LivingDeathEvent(LivingEntity, DamageSource)`, `DamageSources.playerAttack/mobAttack/freeze` | T7, T8 | javap |
| `AttackEntityEvent(Player, Entity)` | T7, T8 | javap |
| `Npc`, `Enemy` interfaces; `Player.getEnderChestInventory()`; `Inventory.items/armor/offhand` | T7 | javap |
| `PlayerList.getPlayer(UUID)` | T7 | javap |
| `FoodData.getFoodLevel/setFoodLevel` | T7 | javap |
| `LivingFallEvent` (cancelable, `getDistance`) and `ForgeHooks.onLivingFall` returning `null` when cancelled | T8 | javap; Forge sources `ForgeHooks.java` L315-319 |
| `LivingAttackEvent` (cancelable); `ForgeHooks.onPlayerAttack` returns `!cancelled` (players always use this path) | T8 | Forge sources `ForgeHooks.java` L270-278 |
| `DamageTypeTags.IS_FREEZING/IS_PROJECTILE`, `DamageSource.is(TagKey)`, `getEntity/getDirectEntity` | T8 | javap |
| `Entity.setTicksFrozen/getTicksFrozen/resetFallDistance/hurtMarked/getPersistentData/setShiftKeyDown/setOnGround` | T5-T11 | javap |
| `ForgeMod.STEP_HEIGHT_ADDITION`; present on every `LivingEntity` | T8 | javap; `LivingEntity.java.patch` `createLivingAttributes` adds it; `IForgeEntity.getStepHeight()` in sources |
| `LivingChangeTargetEvent` (cancelable, `getNewTarget`), posted from `Mob.setTarget` | T9 | javap; `Mob.java.patch` |
| `Projectile.getOwner/setOwner`, `Arrow(Level, double, double, double)` | T9, T11 | javap |
| `RegisterGuiOverlaysEvent.registerAboveAll(String, IGuiOverlay)`, `IGuiOverlay.render(ForgeGui, GuiGraphics, float, int, int)`, `GuiGraphics.fill(int,int,int,int,int)` | T9 | javap |
| `Direction.Plane.HORIZONTAL`, `BlockState.isAir()`, `BlockPos.below(int)/relative(Direction,int)` | T11 | javap |
| `IClientItemExtensions.getArmPose(LivingEntity, InteractionHand, ItemStack)` (default `null`) consulted by `PlayerRenderer` for held, not-in-use items | T11 | Forge sources; `PlayerRenderer.java.patch` |
| `HumanoidModel.ArmPose.create(String, boolean, IArmPoseTransformer)`; `IArmPoseTransformer.applyTransform(HumanoidModel<?>, LivingEntity, HumanoidArm)`; `HumanoidModel.rightArm/leftArm/hat/head`, `ModelPart.xRot/yRot/zRot/visible` | T11, T12 | javap |
| `ItemProperties.register(Item, ResourceLocation, ItemPropertyFunction)`, `FMLClientSetupEvent.enqueueWork` | T11 | javap |
| `EntityRenderersEvent.AddLayers.getSkins()/getSkin(String)`, `LivingEntityRenderer.addLayer`, `PlayerRenderer extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>` | T12 | javap |
| `RenderLayer(RenderLayerParent)`, `render(PoseStack, MultiBufferSource, int, T, float x6)`, `getParentModel()`; `LivingEntityRenderer.getOverlayCoords(LivingEntity, float)` | T12 | javap |
| `PlayerModel(ModelPart, boolean)`, `PlayerModel.createMesh(CubeDeformation, boolean)`, `jacket/leftSleeve/rightSleeve/leftPants/rightPants`, `setAllVisible`; `HumanoidModel.copyPropertiesTo`; `LayerDefinition.create(MeshDefinition,int,int).bakeRoot()`; `CubeDeformation(float)`; `Model.renderToBuffer(PoseStack, VertexConsumer, int, int, float x4)`; `RenderType.entityCutoutNoCull(ResourceLocation)` | T12 | javap |
| `RenderPlayerEvent.Pre` fires **after** `PlayerRenderer.setModelProperties` | T12 | `PlayerRenderer.java.patch` |
| `ResourceManager.getResource(ResourceLocation) -> Optional<Resource>` | T12 | javap `ResourceProvider` |
| `MinecraftServer.getCommands().getDispatcher()` | T12 | javap |
| Vanilla anti-flight kick: `ServerGamePacketListenerImpl.clientIsFloating` / `aboveGroundTickCount` | T10 rationale | javap -p (private fields exist); threshold 0.03125 / 80 ticks is from vanilla behaviour and is guarded by `MIN_SINK` and `HOVER_MAX_TICKS` with margin |

**Still unverified until execution:** the open-glider third-person display transform and the
tattoo/scalp UV placement on a live model (human visual check; logged as such in Tasks 11-12), and
whether the GameTest world's test lanes see the sky (Task 4 asserts it as a precondition so a
failure names the cause).
