# Phase 3D — Earth Kingdom Equipment and Master Gates: armor, items, sound, badgermoles, the neutral-jing trial, the coin lesson

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking. Read `C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md` and `C:\Users\alonl\avatar_wt\phase-3-earth\.superpowers\sdd\phase-3\hard-rules.md` before Task 1; both bind every step below.

**Goal:** Everything an Earth Kingdom player wears, carries and earns outside the ability roster: ten armor sets with their set effects, the canon weapon and kit list, the large earth coin (all four canon uses), the badgermole, the badgermole cavern with the neutral-jing master trial, the metalbending coin lesson, a free Tier 1/2 sound identity for every earth ability and moment, and the eight ElevenLabs hero cues — each generated once.

**Architecture:** Pure rules (set-effect maths, vibration sense, the three-beat trial state machine, the coin-lesson rule, cavern geometry, sound names) live in `com.avatarbending.core.earth` and are JUnit-tested first. Minecraft-facing code is thin: items and entities under `item.earth` / `entity.earth`, services and Forge event hooks under `world.earth`, registrations in the earth-specific registries (`EarthItems`, `EarthBlocks`, `EarthEntities`, `EarthSounds`, `EarthArmorMaterials`, `EarthBlockEntities`). Teaching never needs Plan 3B: `BenderState.learn(id, Element.EARTH, tier)` only checks element, duplicates and tier — it never consults `AbilityRegistry` (verified in `core/BenderState.java`) — so the trial and the lesson write the fixed family ids straight into the learned set. The trial is server-authoritative, SavedData-backed per player, and every GameTest drives the real service with a real (detached or channel-less) `ServerPlayer`. Tier 2 sound layering is done in code (`EarthSounds.play`), because `sounds.json` picks ONE weighted entry per play, never several (verified: `WeighedSoundEvents.getSound`).

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, GeckoLib 4.8.4 (already a dependency), JUnit 5, Python 3.10 + Pillow 10.4, ffmpeg 6.0 (`C:/FFmpeg/ffmpeg`), the ElevenLabs sound-generation API, the `rendering-minecraft-structures` skill (copied by Plan 3C) with headless Playwright + system Chrome.

**Spec:**
- `docs/superpowers/specs/2026-09-17-earth-kingdom-design.md` — sections 3 (master gate: badgermole cavern, neutral jing, metalbending coin lesson), 5 (armor), 6 (items), 7 (badgermoles and music), 8 (sound). The authority for this plan.
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` — sections 5.1, 8 (progression), 10.1 (sound tiers), 11 (verification).
- `.superpowers/sdd/phase-3/progress.md` phase rulings P-4, P-5, P-6, P-7, P-8, P-9, P-16 (and P-2, P-3, P-14, P-17, P-18).
- `.superpowers/sdd/phase-3/interfaces.md` — fixed cross-plan names; this plan adds members only.
- Sibling pattern: `docs/superpowers/plans/2026-09-17-phase-1e-fire-world.md` Tasks 2-4, 9-12 and the 1E ledger rulings R3, R4, R7, R10, R11, R12.

## Global Constraints

- Worktree root is `C:\Users\alonl\avatar_wt\phase-3-earth` (branch `phase-3-earth`); every path below is relative to it; never write in any other worktree or in `C:\Users\alonl\OneDrive\Desktop\avatar_mod`.
- Minecraft `1.20.1`, Forge `47.4.23`, Java `17`, GeckoLib `4.8.4`, mod_id `avatarbending`, package `com.avatarbending`; never change versions.
- Every Gradle command: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew <args> --console=plain` from the worktree root; never run `./gradlew` directly; waiting for the lock is normal.
- Execution order is 3A → 3C → **3D (this plan)** → merge 1D → 3B; no earth ability class exists while this plan runs.
- Earth family ids (fixed, interfaces.md): `avatarbending:earth_fists`, `rock_column`, `earth_wall`, `earth_gauntlet`, `earthquake_stomp`, `slab_shackles`, `mire`, `earth_wave`, `rock_gloves`, `dust_cloud`, `sand_spout`, `seismic_sense`, `metalbending`, `earth_armor` (all `avatarbending:`); no lava id (P-2).
- Teaching a family is `BenderState.learn(id, Element.EARTH, MasteryTier.MASTER)` on the live capability followed by `BenderCapability.sync(player)`; it needs no `AbilityRegistry` entry.
- Sound event paths are `earth.<family>.<cue>` (cue ∈ `windup`, `release`, `impact`, `loop`) and `earth.hero.<name>`; exactly 8 hero cues (P-16), each generated once, never regenerated.
- ElevenLabs key file `C:\Users\alonl\eleven_key.txt`: read only inside the generator, never printed, never committed.
- Pure logic lives in `com.avatarbending.core.earth` with no `net.minecraft.*` / `net.minecraftforge.*` imports; `ClientBoundaryTest` must stay green.
- Structure templates: `src/main/resources/data/avatarbending/structures/earth/*.nbt`, written only through `build_scripts/earth/earth_nbt.py` (P-17); a textured `--cut z` render is required before the structure commit.
- Shared files (`AvatarBending.java`, `en_us.json`, `sounds.json`) receive append-only edits; each task lists its touches; `ModItems.java`, `Abilities.java`, `Net.java`, `BenderCapability.java`, `build.gradle` are not touched at all.
- Earth weapons that 1E also names use earth-specific registry ids (`earth_kingdom_dadao`, `earth_army_spear`, `earth_army_axe`, `kyoshi_katana`) because 1E registers `dadao` and `spear` in the same namespace.
- No GUI: verification is JUnit (`test`) and GameTests (`runGameTestServer`, success line `All N required tests passed :)`), plus textured renders for the structure.
- Every test guarding key behaviour is proved able to fail: the step names the exact break, the implementer runs it red, restores, runs it green, and reports doing so.
- Commits add specific paths only (never `git add -A`), never `build/`, `.gradle/`, `run/`, `run-data/`, `.superpowers/`; message trailer names the model that wrote the commit (CONTROLLER_RULES, 2026-10-02): `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` for routine tasks, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` for a task escalated to opus; identity fallback `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.
- Rule on ambiguity instead of stopping: write `Ruling: <what> — <why> — <cost if wrong>` in the task report and continue.

---

## File Structure

| File | Responsibility |
|---|---|
| `src/main/java/com/avatarbending/core/earth/EarthSoundNames.java` | the 93 earth sound event paths (pure) |
| `src/main/java/com/avatarbending/core/earth/EarthSoundLayers.java` | Tier 2 extra layers played alongside a cue (pure table) |
| `src/main/java/com/avatarbending/core/earth/EarthEquipmentRules.java` | set-effect maths: frontal test, helmet shield, Kyoshi counter, shield formation, hook-sword reach |
| `src/main/java/com/avatarbending/core/earth/MetalbendingEligibility.java` | P-6 "latent metalbender" predicate |
| `src/main/java/com/avatarbending/core/earth/VibrationSense.java` | badgermole blind sensing and music constants |
| `src/main/java/com/avatarbending/core/earth/NeutralJingTrialModel.java` | the three-beat trial state machine |
| `src/main/java/com/avatarbending/core/earth/BadgermoleCavernGeometry.java` | cavern layout constants, mirrored at the top of the Python generator |
| `src/main/java/com/avatarbending/core/earth/CoinLessonModel.java` | the remote-bend coin lesson rule |
| `src/main/java/com/avatarbending/registry/EarthSounds.java` | `DeferredRegister<SoundEvent>` + `play(...)` with Tier 2 layers |
| `src/main/java/com/avatarbending/registry/EarthArmorMaterials.java` | 11 `ArmorMaterial`s (10 sets; Omashu/Ba Sing Se share a row) |
| `src/main/java/com/avatarbending/registry/EarthEntities.java` | war fan, chains, large coin, badgermole, lesson coin entity types |
| `src/main/java/com/avatarbending/registry/EarthBlockEntities.java` | trial controller block entity type (created here if 3C did not) |
| `src/main/java/com/avatarbending/registry/EarthItems.java` (3C's) | + 39 armor pieces, weapons, kit, coins, bracelet, ingot, coin, purse, spawn egg, block items |
| `src/main/java/com/avatarbending/registry/EarthBlocks.java` (3C's) | + jennamite crystal, trial controller, tremor pad |
| `src/main/java/com/avatarbending/item/earth/*.java` | `EarthMeleeWeaponItem`, `HookSwordItem`, `MetalWarFanItem`, `SurveyorsChainsItem`, `WristShieldItem`, `EarthKitItem`, `MeteoriteBraceletItem`, `MeteoriteIngotItem`, `LargeEarthCoinItem`, `CoinPurseItem` |
| `src/main/java/com/avatarbending/entity/earth/*.java` | `MetalWarFanEntity`, `SurveyorsChainsEntity`, `LargeEarthCoinEntity`, `BadgermoleEntity` + 3 goals, `LessonCoinEntity` |
| `src/main/java/com/avatarbending/block/earth/*.java` | `JennamiteCrystalBlock`, `BadgermoleTrialControllerBlock`, `BadgermoleTrialControllerBlockEntity`, `TremorPadBlock` |
| `src/main/java/com/avatarbending/world/earth/EarthArmorEffects.java` | helmet fire shield, Kyoshi counter, `immuneToDustBlind(Player)` |
| `src/main/java/com/avatarbending/world/earth/EarthWeaponEvents.java` | paired hook-sword reach |
| `src/main/java/com/avatarbending/world/earth/WristShieldFormation.java` | Kyoshi shield-wall projectile reduction |
| `src/main/java/com/avatarbending/world/earth/SurveyorsChains.java` | `inhibited(ServerPlayer)` for 3B's cast hook |
| `src/main/java/com/avatarbending/world/earth/EarthBenders.java` | capability lookups: earthbender / knows / latent metalbender |
| `src/main/java/com/avatarbending/world/earth/BadgermoleMusic.java` | note block / jukebox / goat horn pacification (VanillaGameEvent) |
| `src/main/java/com/avatarbending/world/earth/EarthEntityAttributes.java` | badgermole attribute registration (mod bus) |
| `src/main/java/com/avatarbending/world/earth/BadgermoleCavern.java` | layout stamping, darkness sweep, night-vision strip |
| `src/main/java/com/avatarbending/world/earth/BadgermoleTrial.java` | the neutral-jing trial service and its fail hooks |
| `src/main/java/com/avatarbending/world/earth/BadgermoleTrialData.java` | per-player trial progress SavedData |
| `src/main/java/com/avatarbending/world/earth/EarthGateSetup.java` | registers the trial's `EarthCastBus` listener at common setup |
| `src/main/java/com/avatarbending/world/earth/CoinLesson.java` | the metalbending coin lesson service |
| `src/main/java/com/avatarbending/world/earth/EarthCreativeTabs.java` | puts 3D items into vanilla creative tabs |
| `src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java` | entity renderers + layer definitions |
| `src/main/java/com/avatarbending/client/earth/LargeEarthCoinRenderer.java` | the stepped-disc coin model |
| `src/main/java/com/avatarbending/client/earth/BadgermoleModel.java` | GeckoLib model resource locations |
| `src/main/java/com/avatarbending/gametest/earth/*.java` | `EarthEquipmentTestSupport` + 11 GameTest holders |
| `src/test/java/com/avatarbending/core/earth/*Test.java` | JUnit for every pure class + JSON/asset/loot checks |
| `build_scripts/earth/generate_earth_sounds_json.py` | writes the earth entries of `sounds.json` + subtitles |
| `build_scripts/earth/generate_earth_sounds.py` | ElevenLabs: the 8 hero cues, once each, guarded |
| `build_scripts/earth/earth_pixels.py` | Pillow helpers shared by the 3D texture scripts |
| `build_scripts/earth/generate_earth_armor_textures.py` | 11 armor layer pairs, 39 icons, 39 item models |
| `build_scripts/earth/generate_earth_weapon_textures.py` | 10 melee weapon icons + models |
| `build_scripts/earth/generate_earth_kit_textures.py` | war fan, chains, wrist shield icons + models |
| `build_scripts/earth/generate_earth_metal_textures.py` | coins, spool, bracelet, ingot, gloves, shoes, tile, belt, jennamite |
| `build_scripts/earth/generate_large_earth_coin_textures.py` | coin icon + 128x64 entity texture |
| `build_scripts/earth/generate_badgermole_assets.py` | geo model, animations, 256x128 texture, spawn-egg model |
| `build_scripts/earth/generate_coin_purse_texture.py` | purse icon + model |
| `build_scripts/earth/generate_trial_block_textures.py` | controller + tremor pad textures, models, blockstates |
| `build_scripts/earth/generate_badgermole_cavern.py` | cavern shell + three maze layouts (`.nbt`) |
| `build_scripts/earth/append_equipment_loot.py` | appends 3D pools to 3C's `chests/earth_*.json` |
| `src/main/resources/assets/avatarbending/sounds.json` (shared) | earth entries appended by the generator |
| `src/main/resources/data/avatarbending/worldgen/{structure,structure_set,template_pool}/...badgermole_cavern.json` + biome tag | cavern placement |

---

### Task 1: Earth sound registry and the free Tier 1/2 palette

Earth spec 8 and master spec 10.1: every cue starts free. This task registers all 93 earth sound events, writes their Tier 1 (retuned vanilla) primaries into `sounds.json`, declares the Tier 2 extra layers in Java, and ships `EarthSounds.play(...)` which fires a cue plus its layers together. The eight hero events get free placeholders now; Task 14 replaces them with generated audio.

**Why layering is in code, not JSON (verified):** `SoundManager$Preparations.handleRegistration` adds each `sounds.json` entry to a `WeighedSoundEvents`, and `WeighedSoundEvents.getSound` returns exactly one weighted entry per play. An entry of `"type": "event"` does multiply its own `volume`/`pitch` onto the referenced event (`SoundManager$Preparations$1.getSound` builds `MultipliedFloats`), so Tier 1 retuning works in JSON, but Tier 2 layering needs two plays.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/EarthSoundNames.java`
- Create: `src/main/java/com/avatarbending/core/earth/EarthSoundLayers.java`
- Create: `src/main/java/com/avatarbending/registry/EarthSounds.java`
- Create: `build_scripts/earth/generate_earth_sounds_json.py`
- Create (generated): `src/main/resources/assets/avatarbending/sounds.json` (shared file; earth keys only — if it already exists the generator keeps every non-`earth.` key)
- Modify (generated, append-only): `src/main/resources/assets/avatarbending/lang/en_us.json` (93 subtitle keys)
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (+1 line)
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthEquipmentTestSupport.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthSoundGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/EarthSoundNamesTest.java`
- Test: `src/test/java/com/avatarbending/core/earth/EarthSoundsJsonTest.java`

**Interfaces:**
- Consumes: `AvatarBending.MODID`, `AvatarBending.LOGGER`, `core.BenderData`, `core.BenderState`, `core.Element`, `core.MasteryTier`.
- Produces:
  - `EarthSoundNames.FAMILIES`, `CUES`, `EXTRA`, `MOMENTS`, `HERO` (`List<String>`); `static String family(String family, String cue)`; `static String hero(String name)`; `static List<String> all()` (93 paths).
  - `EarthSoundLayers.Layer(String event, float volume, float pitch)` record; `static List<Layer> of(String name)`; `static Map<String, List<Layer>> all()`.
  - `EarthSounds.SOUNDS` (`DeferredRegister<SoundEvent>`); `static RegistryObject<SoundEvent> get(String name)`; `static RegistryObject<SoundEvent> cue(String family, String cue)`; `static RegistryObject<SoundEvent> hero(String name)`; `static void play(Level, @Nullable Player except, double x, double y, double z, RegistryObject<SoundEvent>, SoundSource, float volume, float pitch)`; named handles `LARGE_COIN_PLACE, LARGE_COIN_HURL, LARGE_COIN_IMPACT, WAR_FAN_THROW, WAR_FAN_CATCH, CHAINS_THROW, CHAINS_BIND, WRIST_SHIELD_LOCK, BRACELET_TREMBLE, LOCKPICK, JENNAMITE_CREEP, COIN_LIFT, COIN_DROP, COIN_MASTERED, BADGERMOLE_AMBIENT, BADGERMOLE_HURT, BADGERMOLE_DEATH, BADGERMOLE_SNIFF, BADGERMOLE_PACIFIED, BADGERMOLE_STAMP, TORCH_SNUFF, TRIAL_BEGIN, JING_FULL, TRIAL_MATCH, TRIAL_FAIL, TRIAL_COMPLETE, METAL_GROAN_PING`.
  - `EarthEquipmentTestSupport.floor(GameTestHelper, Block)`, `at(GameTestHelper, double, double, double) : Vec3`, `detached(GameTestHelper, double x, double y, double z, float yaw, float pitch) : ServerPlayer`, `networked(...) : ServerPlayer`, `bend(ServerPlayer, Element, MasteryTier) : BenderState`.

- [ ] **Step 1: Write the failing name test**

`src/test/java/com/avatarbending/core/earth/EarthSoundNamesTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EarthSoundNamesTest {

    @Test
    void thereAreNinetyThreeUniqueNames() {
        List<String> all = EarthSoundNames.all();
        assertEquals(93, all.size(), "14 families x 4 cues + 3 sub-art voices + 26 moments + 8 hero cues");
        assertEquals(all.size(), new HashSet<>(all).size(), "no duplicate sound event paths");
    }

    @Test
    void everyFamilyHasAllFourCues() {
        for (String family : EarthSoundNames.FAMILIES) {
            for (String cue : EarthSoundNames.CUES) {
                assertTrue(EarthSoundNames.all().contains(EarthSoundNames.family(family, cue)),
                        "missing " + family + "." + cue);
            }
        }
    }

    @Test
    void familiesAreTheFourteenFixedIdsWithoutLava() {
        assertEquals(14, EarthSoundNames.FAMILIES.size());
        assertFalse(EarthSoundNames.FAMILIES.contains("lavabending"), "P-2 defers lavabending");
    }

    @Test
    void heroCuesAreExactlyRulingP16() {
        assertEquals(List.of("earth_release", "earthquake_thud", "seismic_pulse", "metal_groan_ping",
                "earth_grind_loop", "sand_hiss", "badgermole_rumble", "neutral_jing_gate"),
                EarthSoundNames.HERO);
    }

    @Test
    void everyNameIsAValidResourcePath() {
        for (String name : EarthSoundNames.all()) {
            assertTrue(name.matches("[a-z0-9_.]+"), "invalid resource path " + name);
            assertTrue(name.startsWith("earth."), "earth sounds live under earth.*: " + name);
        }
    }
}
```

- [ ] **Step 2: Run it and see it fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "com.avatarbending.core.earth.EarthSoundNamesTest" --console=plain`
Expected: FAIL — `cannot find symbol: class EarthSoundNames`.

- [ ] **Step 3: Implement `EarthSoundNames`**

`src/main/java/com/avatarbending/core/earth/EarthSoundNames.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Every earth sound event path under the {@code avatarbending} namespace, named per
 * interfaces.md: {@code earth.<ability_family>.<cue>} and {@code earth.hero.<name>}. Pure: the
 * registry ({@code registry.EarthSounds}), the {@code sounds.json} generator and the JUnit
 * coverage tests all read this one list.
 *
 * <p>Earth spec 8: four cues per ability — windup (the low grind of stone sliding on stone),
 * release (a dry, hard crack), impact (gravel patter and skittering debris), loop (a sustained
 * grinding rumble). Every family has a hold-to-charge input (spec 3), so every family has a
 * meaningful loop — at minimum its charge hold — and all 56 are registered so Plan 3B never meets
 * a missing name.
 */
public final class EarthSoundNames {

    /** The fourteen fixed family paths (interfaces.md); lavabending is deferred (P-2). */
    public static final List<String> FAMILIES = List.of(
            "earth_fists", "rock_column", "earth_wall", "earth_gauntlet", "earthquake_stomp",
            "slab_shackles", "mire", "earth_wave", "rock_gloves", "dust_cloud", "sand_spout",
            "seismic_sense", "metalbending", "earth_armor");

    public static final List<String> CUES = List.of("windup", "release", "impact", "loop");

    /** Earth spec 8's sub-art voices beyond the standard four: cable zip, cable whip crack, and
     *  seismic sense's barely-there ping per detected entity. */
    public static final List<String> EXTRA = List.of(
            "earth.metalbending.cable_zip",
            "earth.metalbending.cable_crack",
            "earth.seismic_sense.ping");

    /** Item, entity, lesson and gate moments owned by Plan 3D. */
    public static final List<String> MOMENTS = List.of(
            "earth.item.large_coin_place",
            "earth.item.large_coin_hurl",
            "earth.item.large_coin_impact",
            "earth.item.war_fan_throw",
            "earth.item.war_fan_catch",
            "earth.item.chains_throw",
            "earth.item.chains_bind",
            "earth.item.wrist_shield_lock",
            "earth.item.bracelet_tremble",
            "earth.item.lockpick",
            "earth.item.jennamite_creep",
            "earth.lesson.coin_lift",
            "earth.lesson.coin_drop",
            "earth.lesson.coin_mastered",
            "earth.badgermole.ambient",
            "earth.badgermole.hurt",
            "earth.badgermole.death",
            "earth.badgermole.sniff",
            "earth.badgermole.pacified",
            "earth.badgermole.stamp",
            "earth.gate.torch_snuff",
            "earth.gate.trial_begin",
            "earth.gate.jing_full",
            "earth.gate.match",
            "earth.gate.trial_fail",
            "earth.gate.trial_complete");

    /** Ruling P-16: the eight ElevenLabs hero cues, each generated exactly once (Task 14). */
    public static final List<String> HERO = List.of(
            "earth_release", "earthquake_thud", "seismic_pulse", "metal_groan_ping",
            "earth_grind_loop", "sand_hiss", "badgermole_rumble", "neutral_jing_gate");

    private EarthSoundNames() {}

    public static String family(String family, String cue) {
        return "earth." + family + "." + cue;
    }

    public static String hero(String name) {
        return "earth.hero." + name;
    }

    /** All 93 paths: 56 family cues, 3 extras, 26 moments, 8 hero cues, in that order. */
    public static List<String> all() {
        List<String> out = new ArrayList<>();
        for (String f : FAMILIES) {
            for (String c : CUES) out.add(family(f, c));
        }
        out.addAll(EXTRA);
        out.addAll(MOMENTS);
        for (String h : HERO) out.add(hero(h));
        return Collections.unmodifiableList(out);
    }
}
```

- [ ] **Step 4: Run the name test and see it pass**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "com.avatarbending.core.earth.EarthSoundNamesTest" --console=plain`
Expected: PASS, 5 tests.
Prove it can fail: delete `"earth.gate.match",` from `MOMENTS`, re-run, see `thereAreNinetyThreeUniqueNames` red (92), restore, re-run green. Report it.

- [ ] **Step 5: Implement `EarthSoundLayers` (Tier 2 extra layers)**

`src/main/java/com/avatarbending/core/earth/EarthSoundLayers.java`:

```java
package com.avatarbending.core.earth;

import java.util.List;
import java.util.Map;

/**
 * Tier 2 composites (master spec 10.1): extra vanilla sound events played at the same instant as
 * a cue's own {@code sounds.json} primary, with their own volume and pitch multipliers. Played by
 * {@code registry.EarthSounds.play}. Hero cues and cues whose primary is a hero cue carry no
 * layers, so that Task 14's generated audio replaces the whole placeholder rather than sitting on
 * top of a vanilla layer (enforced by EarthSoundsJsonTest).
 */
public final class EarthSoundLayers {

    public record Layer(String event, float volume, float pitch) {}

    private static final Map<String, List<Layer>> LAYERS = Map.ofEntries(
            Map.entry("earth.earth_fists.impact", List.of(new Layer("minecraft:block.gravel.break", 0.6f, 0.9f))),
            Map.entry("earth.rock_column.impact", List.of(new Layer("minecraft:entity.ravager.step", 0.7f, 0.7f))),
            Map.entry("earth.earth_wall.release", List.of(new Layer("minecraft:entity.ravager.step", 0.7f, 0.6f))),
            Map.entry("earth.earth_gauntlet.impact", List.of(new Layer("minecraft:block.gravel.break", 0.5f, 1.0f))),
            Map.entry("earth.earthquake_stomp.release", List.of(new Layer("minecraft:block.gravel.break", 0.6f, 0.5f))),
            Map.entry("earth.slab_shackles.impact", List.of(new Layer("minecraft:block.chain.place", 0.4f, 0.6f))),
            Map.entry("earth.mire.release", List.of(new Layer("minecraft:block.mud.step", 0.6f, 0.6f))),
            Map.entry("earth.earth_wave.release", List.of(new Layer("minecraft:entity.ravager.step", 0.8f, 0.5f))),
            Map.entry("earth.dust_cloud.release", List.of(new Layer("minecraft:block.gravel.break", 0.6f, 0.7f))),
            Map.entry("earth.sand_spout.release", List.of(new Layer("minecraft:item.brush.brushing.sand", 0.5f, 1.2f))),
            Map.entry("earth.metalbending.windup", List.of(new Layer("minecraft:block.anvil.use", 0.3f, 0.5f))),
            Map.entry("earth.earth_armor.release", List.of(new Layer("minecraft:block.amethyst_block.place", 0.5f, 0.8f))),
            Map.entry("earth.item.large_coin_place", List.of(new Layer("minecraft:block.stone.place", 0.7f, 0.6f))),
            Map.entry("earth.item.large_coin_hurl", List.of(new Layer("minecraft:item.trident.throw", 0.6f, 0.7f))),
            Map.entry("earth.item.chains_throw", List.of(new Layer("minecraft:block.chain.fall", 0.6f, 1.2f))),
            Map.entry("earth.badgermole.stamp", List.of(new Layer("minecraft:block.gravel.break", 0.7f, 0.6f))),
            Map.entry("earth.gate.torch_snuff", List.of(new Layer("minecraft:block.stone.step", 0.4f, 0.5f))),
            Map.entry("earth.gate.trial_fail", List.of(new Layer("minecraft:block.stone.break", 0.6f, 0.4f))));

    private EarthSoundLayers() {}

    public static List<Layer> of(String name) {
        return LAYERS.getOrDefault(name, List.of());
    }

    public static Map<String, List<Layer>> all() {
        return LAYERS;
    }
}
```

- [ ] **Step 6: Implement `EarthSounds` and hook it**

`src/main/java/com/avatarbending/registry/EarthSounds.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthSoundLayers;
import com.avatarbending.core.earth.EarthSoundNames;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every earth sound event (earth spec 8, master spec 10.1). Names come from
 * {@link EarthSoundNames}; the Tier 1 primary of each lives in {@code sounds.json}
 * (build_scripts/earth/generate_earth_sounds_json.py) and the Tier 2 extra layers in
 * {@link EarthSoundLayers}. Plan 3B wires ability cues with {@link #cue(String, String)} +
 * {@link #play}.
 */
public final class EarthSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    /** Declared first: the named handles below read it during class initialisation. */
    private static final Map<String, RegistryObject<SoundEvent>> BY_NAME = registerAll();

    public static final RegistryObject<SoundEvent> LARGE_COIN_PLACE = get("earth.item.large_coin_place");
    public static final RegistryObject<SoundEvent> LARGE_COIN_HURL = get("earth.item.large_coin_hurl");
    public static final RegistryObject<SoundEvent> LARGE_COIN_IMPACT = get("earth.item.large_coin_impact");
    public static final RegistryObject<SoundEvent> WAR_FAN_THROW = get("earth.item.war_fan_throw");
    public static final RegistryObject<SoundEvent> WAR_FAN_CATCH = get("earth.item.war_fan_catch");
    public static final RegistryObject<SoundEvent> CHAINS_THROW = get("earth.item.chains_throw");
    public static final RegistryObject<SoundEvent> CHAINS_BIND = get("earth.item.chains_bind");
    public static final RegistryObject<SoundEvent> WRIST_SHIELD_LOCK = get("earth.item.wrist_shield_lock");
    public static final RegistryObject<SoundEvent> BRACELET_TREMBLE = get("earth.item.bracelet_tremble");
    public static final RegistryObject<SoundEvent> LOCKPICK = get("earth.item.lockpick");
    public static final RegistryObject<SoundEvent> JENNAMITE_CREEP = get("earth.item.jennamite_creep");
    public static final RegistryObject<SoundEvent> COIN_LIFT = get("earth.lesson.coin_lift");
    public static final RegistryObject<SoundEvent> COIN_DROP = get("earth.lesson.coin_drop");
    public static final RegistryObject<SoundEvent> COIN_MASTERED = get("earth.lesson.coin_mastered");
    public static final RegistryObject<SoundEvent> BADGERMOLE_AMBIENT = get("earth.badgermole.ambient");
    public static final RegistryObject<SoundEvent> BADGERMOLE_HURT = get("earth.badgermole.hurt");
    public static final RegistryObject<SoundEvent> BADGERMOLE_DEATH = get("earth.badgermole.death");
    public static final RegistryObject<SoundEvent> BADGERMOLE_SNIFF = get("earth.badgermole.sniff");
    public static final RegistryObject<SoundEvent> BADGERMOLE_PACIFIED = get("earth.badgermole.pacified");
    public static final RegistryObject<SoundEvent> BADGERMOLE_STAMP = get("earth.badgermole.stamp");
    public static final RegistryObject<SoundEvent> TORCH_SNUFF = get("earth.gate.torch_snuff");
    public static final RegistryObject<SoundEvent> TRIAL_BEGIN = get("earth.gate.trial_begin");
    public static final RegistryObject<SoundEvent> JING_FULL = get("earth.gate.jing_full");
    public static final RegistryObject<SoundEvent> TRIAL_MATCH = get("earth.gate.match");
    public static final RegistryObject<SoundEvent> TRIAL_FAIL = get("earth.gate.trial_fail");
    public static final RegistryObject<SoundEvent> TRIAL_COMPLETE = get("earth.gate.trial_complete");
    public static final RegistryObject<SoundEvent> METAL_GROAN_PING = get("earth.hero.metal_groan_ping");

    private EarthSounds() {}

    private static Map<String, RegistryObject<SoundEvent>> registerAll() {
        Map<String, RegistryObject<SoundEvent>> map = new LinkedHashMap<>();
        for (String name : EarthSoundNames.all()) {
            map.put(name, SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                    new ResourceLocation(AvatarBending.MODID, name))));
        }
        return Collections.unmodifiableMap(map);
    }

    public static RegistryObject<SoundEvent> get(String name) {
        RegistryObject<SoundEvent> sound = BY_NAME.get(name);
        if (sound == null) throw new IllegalArgumentException("Unknown earth sound " + name);
        return sound;
    }

    public static RegistryObject<SoundEvent> cue(String family, String cue) {
        return get(EarthSoundNames.family(family, cue));
    }

    public static RegistryObject<SoundEvent> hero(String name) {
        return get(EarthSoundNames.hero(name));
    }

    public static Collection<RegistryObject<SoundEvent>> all() {
        return BY_NAME.values();
    }

    /**
     * Plays {@code sound} and, at the same instant, every Tier 2 layer declared for it in
     * {@link EarthSoundLayers}. Server side only: the client hears it through the normal sound
     * packets. A layer naming an unknown vanilla event is logged at error level and skipped.
     */
    public static void play(Level level, @Nullable Player except, double x, double y, double z,
                            RegistryObject<SoundEvent> sound, SoundSource source, float volume, float pitch) {
        if (level.isClientSide) return;
        level.playSound(except, x, y, z, sound.get(), source, volume, pitch);
        for (EarthSoundLayers.Layer layer : EarthSoundLayers.of(sound.getId().getPath())) {
            SoundEvent extra = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(layer.event()));
            if (extra == null) {
                AvatarBending.LOGGER.error("Earth sound layer {} of {} is not a registered sound event",
                        layer.event(), sound.getId());
                continue;
            }
            level.playSound(except, x, y, z, extra, source, volume * layer.volume(), pitch * layer.pitch());
        }
    }
}
```

In `AvatarBending`'s constructor, append after the last `...register(modBus);` line (shared-file touch #1 of this plan):

```java
        com.avatarbending.registry.EarthSounds.SOUNDS.register(modBus);
```

- [ ] **Step 7: Write the `sounds.json` generator**

`build_scripts/earth/generate_earth_sounds_json.py`:

```python
"""Writes the earth entries of assets/avatarbending/sounds.json and their subtitles.

    python build_scripts/earth/generate_earth_sounds_json.py

This table is the single source of every earth cue's Tier 1 primary (master spec 10.1): a
vanilla sound event retuned by volume and pitch (`"type": "event"` multiplies both onto the
referenced event), or a reference to one of the eight hero events. Tier 2 extra layers live in
com.avatarbending.core.earth.EarthSoundLayers and are played by EarthSounds.play.

Hero events (earth.hero.*) use a free placeholder until Task 14 has generated
assets/avatarbending/sounds/earth/<name>.ogg; once the file exists, re-running this script points
the event at the file. Keys that do not start with "earth." are preserved untouched, and every
earth key is rewritten after them, so re-runs are stable and merges stay append-shaped.
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
SOUNDS_JSON = os.path.join(ASSETS, 'sounds.json')
LANG = os.path.join(ASSETS, 'lang', 'en_us.json')
HERO_DIR = os.path.join(ASSETS, 'sounds', 'earth')


def hero(name, subtitle):
    return ('hero:' + name, 1.0, 1.0, subtitle)


def v(event, volume, pitch, subtitle):
    return ('minecraft:' + event, volume, pitch, subtitle)


ENTRIES = {
    # --- Novice families (earth spec 3) ---
    'earth.earth_fists.windup': v('block.grindstone.use', 0.8, 0.6, 'Stone grinds'),
    'earth.earth_fists.release': hero('earth_release', 'Rock hurled'),
    'earth.earth_fists.impact': v('block.stone.break', 1.0, 0.8, 'Rock shatters'),
    'earth.earth_fists.loop': v('block.stone.hit', 0.7, 0.5, 'Rock compresses'),
    'earth.rock_column.windup': v('block.stone.hit', 0.8, 0.5, 'Ground tenses'),
    'earth.rock_column.release': hero('earth_release', 'Column erupts'),
    'earth.rock_column.impact': v('block.stone.place', 1.0, 0.6, 'Column slams'),
    'earth.rock_column.loop': v('block.gravel.step', 0.8, 0.6, 'Ruts race'),
    'earth.earth_wall.windup': v('block.grindstone.use', 0.8, 0.5, 'Earth gathers'),
    'earth.earth_wall.release': v('block.stone.place', 1.0, 0.5, 'Wall rises'),
    'earth.earth_wall.impact': v('block.deepslate.place', 1.0, 0.7, 'Wall braces'),
    'earth.earth_wall.loop': v('block.grindstone.use', 0.6, 0.4, 'Slab grinds'),
    'earth.earth_gauntlet.windup': v('block.stone.hit', 0.8, 0.7, 'Rock sheathes'),
    'earth.earth_gauntlet.release': v('block.deepslate.break', 1.0, 0.8, 'Gauntlet strikes'),
    'earth.earth_gauntlet.impact': v('entity.iron_golem.attack', 1.0, 0.8, 'Heavy blow lands'),
    'earth.earth_gauntlet.loop': v('block.stone.hit', 0.5, 0.6, 'Stone etches'),
    'earth.earthquake_stomp.windup': v('block.stone.hit', 0.8, 0.4, 'Heel lifts'),
    'earth.earthquake_stomp.release': v('entity.ravager.step', 1.0, 0.5, 'Stomp'),
    'earth.earthquake_stomp.impact': hero('earthquake_thud', 'Earth quakes'),
    'earth.earthquake_stomp.loop': v('block.gravel.break', 0.8, 0.5, 'Fissure runs'),
    # --- Adept families ---
    'earth.slab_shackles.windup': v('block.stone.hit', 0.8, 0.9, 'Stone snaps'),
    'earth.slab_shackles.release': v('block.stone.place', 1.0, 1.2, 'Cuffs clap'),
    'earth.slab_shackles.impact': v('block.deepslate_bricks.place', 1.0, 0.9, 'Shackles lock'),
    'earth.slab_shackles.loop': v('block.mud.step', 0.8, 0.6, 'Earth sinks'),
    'earth.mire.windup': v('block.mud.step', 0.8, 0.8, 'Ground softens'),
    'earth.mire.release': v('block.mud.place', 1.0, 0.7, 'Quicksand churns'),
    'earth.mire.impact': v('block.mud.break', 1.0, 0.8, 'Mud splatters'),
    'earth.mire.loop': v('block.mud.hit', 0.7, 0.5, 'Mud churns'),
    'earth.earth_wave.windup': v('block.grindstone.use', 0.9, 0.45, 'Earth heaves'),
    'earth.earth_wave.release': v('block.stone.break', 1.0, 0.5, 'Wave surges'),
    'earth.earth_wave.impact': v('block.gravel.break', 1.0, 0.6, 'Wave crashes'),
    'earth.earth_wave.loop': hero('earth_grind_loop', 'Earth wave rumbles'),
    'earth.rock_gloves.windup': v('block.stone.hit', 0.7, 1.0, 'Stone hands form'),
    'earth.rock_gloves.release': v('block.stone.place', 0.9, 1.4, 'Rock glove flies'),
    'earth.rock_gloves.impact': v('block.stone.break', 0.9, 1.2, 'Rock glove grabs'),
    'earth.rock_gloves.loop': v('block.stone.step', 0.7, 0.9, 'Rock shoes slide'),
    'earth.dust_cloud.windup': v('block.gravel.step', 0.8, 0.8, 'Ground shakes'),
    'earth.dust_cloud.release': v('block.sand.break', 1.0, 0.6, 'Dust billows'),
    'earth.dust_cloud.impact': v('block.sand.fall', 0.8, 0.8, 'Grit scatters'),
    'earth.dust_cloud.loop': hero('sand_hiss', 'Grit swirls'),
    'earth.sand_spout.windup': v('block.sand.step', 0.8, 1.0, 'Sand stirs'),
    'earth.sand_spout.release': v('block.sand.break', 1.0, 0.8, 'Sand spouts'),
    'earth.sand_spout.impact': v('block.sand.place', 1.0, 0.7, 'Sand compacts'),
    'earth.sand_spout.loop': hero('sand_hiss', 'Sand hisses'),
    # --- Master families ---
    'earth.seismic_sense.windup': v('block.stone.step', 0.5, 0.4, 'Toe taps'),
    'earth.seismic_sense.release': hero('seismic_pulse', 'Vibration pulses'),
    'earth.seismic_sense.impact': v('entity.warden.heartbeat', 0.3, 1.2, 'Heartbeat felt'),
    'earth.seismic_sense.loop': v('entity.warden.listening', 0.2, 0.5, 'Earth listens'),
    'earth.metalbending.windup': v('block.iron_door.close', 0.9, 0.5, 'Metal strains'),
    'earth.metalbending.release': hero('metal_groan_ping', 'Metal groans'),
    'earth.metalbending.impact': v('block.anvil.land', 0.8, 1.2, 'Metal rings'),
    'earth.metalbending.loop': v('block.chain.step', 0.7, 0.8, 'Metal creeps'),
    'earth.earth_armor.windup': v('block.deepslate.place', 0.9, 0.6, 'Armor gathers'),
    'earth.earth_armor.release': v('block.stone.place', 1.0, 0.5, 'Armor claps on'),
    'earth.earth_armor.impact': hero('earthquake_thud', 'Meteor fall lands'),
    'earth.earth_armor.loop': hero('earth_grind_loop', 'Earth parts'),
    # --- Sub-art voices (earth spec 8) ---
    'earth.metalbending.cable_zip': v('item.crossbow.loading_middle', 0.8, 1.6, 'Cable zips'),
    'earth.metalbending.cable_crack': v('item.crossbow.shoot', 0.9, 1.5, 'Cable cracks'),
    'earth.seismic_sense.ping': v('block.amethyst_block.chime', 0.2, 0.5, 'Something stirs'),
    # --- Items, lesson, badgermole, gate ---
    'earth.item.large_coin_place': v('block.anvil.place', 0.6, 0.7, 'Earth coin set down'),
    'earth.item.large_coin_hurl': v('entity.ravager.step', 1.0, 0.9, 'Earth coin hurled'),
    'earth.item.large_coin_impact': v('block.anvil.land', 0.9, 0.6, 'Earth coin crashes'),
    'earth.item.war_fan_throw': v('item.trident.throw', 0.8, 1.6, 'War fan thrown'),
    'earth.item.war_fan_catch': v('item.armor.equip_iron', 0.8, 1.4, 'War fan caught'),
    'earth.item.chains_throw': v('item.crossbow.shoot', 0.8, 1.2, 'Chains thrown'),
    'earth.item.chains_bind': v('block.chain.place', 1.0, 0.8, 'Chains bind'),
    'earth.item.wrist_shield_lock': v('item.shield.block', 0.8, 1.3, 'Shields lock'),
    'earth.item.bracelet_tremble': v('block.amethyst_block.resonate', 0.5, 1.6, 'Bracelet trembles'),
    'earth.item.lockpick': v('block.iron_door.open', 0.8, 1.2, 'Lock gives'),
    'earth.item.jennamite_creep': v('block.amethyst_cluster.place', 0.5, 0.6, 'Crystal creeps'),
    'earth.lesson.coin_lift': v('block.chain.step', 0.4, 1.8, 'Coin lifts'),
    'earth.lesson.coin_drop': v('block.chain.fall', 0.6, 1.4, 'Coin drops'),
    'earth.lesson.coin_mastered': v('block.amethyst_block.chime', 0.8, 1.2, 'Coin answers'),
    'earth.badgermole.ambient': hero('badgermole_rumble', 'Badgermole rumbles'),
    'earth.badgermole.hurt': v('entity.hoglin.hurt', 1.0, 0.6, 'Badgermole hurts'),
    'earth.badgermole.death': v('entity.ravager.death', 1.0, 0.8, 'Badgermole dies'),
    'earth.badgermole.sniff': v('entity.sniffer.sniffing', 1.0, 0.6, 'Badgermole sniffs'),
    'earth.badgermole.pacified': v('entity.sniffer.happy', 1.0, 0.6, 'Badgermole calms'),
    'earth.badgermole.stamp': v('entity.ravager.step', 1.0, 0.6, 'Badgermole stamps'),
    'earth.gate.torch_snuff': v('block.fire.extinguish', 0.8, 0.8, 'Light snuffed'),
    'earth.gate.trial_begin': v('entity.warden.listening', 0.4, 0.6, 'The badgermoles listen'),
    'earth.gate.jing_full': v('block.beacon.power_select', 0.6, 0.5, 'Jing settles'),
    'earth.gate.match': v('block.note_block.basedrum', 0.8, 0.7, 'Step matched'),
    'earth.gate.trial_fail': v('entity.warden.dig', 0.8, 0.8, 'The earth goes quiet'),
    'earth.gate.trial_complete': hero('neutral_jing_gate', 'Neutral jing'),
}

# Free placeholders for the eight hero events until Task 14 generates each one (P-16).
HERO_PLACEHOLDER = {
    'earth_release': v('block.stone.break', 1.0, 0.6, 'Earth releases'),
    'earthquake_thud': v('entity.ravager.step', 1.0, 0.4, 'Earth thuds'),
    'seismic_pulse': v('entity.warden.heartbeat', 0.6, 0.7, 'Seismic pulse'),
    'metal_groan_ping': v('block.anvil.land', 0.8, 1.6, 'Metal pings'),
    'earth_grind_loop': v('block.grindstone.use', 0.8, 0.4, 'Stone grinds'),
    'sand_hiss': v('item.brush.brushing.sand', 0.8, 0.8, 'Sand hisses'),
    'badgermole_rumble': v('entity.ravager.ambient', 1.0, 0.6, 'Low rumble'),
    'neutral_jing_gate': v('block.beacon.activate', 1.0, 0.6, 'The earth answers'),
}


def sound_entry(primary, volume, pitch):
    if primary.startswith('hero:'):
        return {'name': 'avatarbending:earth.hero.' + primary[len('hero:'):], 'type': 'event'}
    return {'name': primary, 'type': 'event', 'volume': volume, 'pitch': pitch}


def load(path):
    if not os.path.isfile(path):
        return {}
    with open(path, encoding='utf-8') as fh:
        return json.load(fh)


def save(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(obj, fh, indent=2, ensure_ascii=False)
        fh.write('\n')


def main():
    sounds = {k: val for k, val in load(SOUNDS_JSON).items() if not k.startswith('earth.')}
    lang = load(LANG)
    for name, (primary, volume, pitch, subtitle) in ENTRIES.items():
        key = 'subtitle.avatarbending.' + name
        sounds[name] = {'subtitle': key, 'sounds': [sound_entry(primary, volume, pitch)]}
        lang[key] = subtitle
    generated = 0
    for short, (primary, volume, pitch, subtitle) in HERO_PLACEHOLDER.items():
        name = 'earth.hero.' + short
        key = 'subtitle.avatarbending.' + name
        if os.path.isfile(os.path.join(HERO_DIR, short + '.ogg')):
            entry = {'name': 'avatarbending:earth/' + short, 'stream': False}
            generated += 1
        else:
            entry = sound_entry(primary, volume, pitch)
        sounds[name] = {'subtitle': key, 'sounds': [entry]}
        lang[key] = subtitle
    save(SOUNDS_JSON, sounds)
    save(LANG, lang)
    print('wrote %d earth sound events (%d hero cues on generated audio)'
          % (len(ENTRIES) + len(HERO_PLACEHOLDER), generated))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_earth_sounds_json.py`
Expected output: `wrote 93 earth sound events (0 hero cues on generated audio)`.
Then `git diff --stat src/main/resources/assets/avatarbending/lang/en_us.json` must show only added lines (plus the comma added to the old last line). If it shows reordered or rewritten existing lines, stop and restore the original formatting by hand — the file is shared.

- [ ] **Step 8: Write the failing JSON coverage test**

`src/test/java/com/avatarbending/core/earth/EarthSoundsJsonTest.java`:

```java
package com.avatarbending.core.earth;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Keeps sounds.json, en_us.json, EarthSoundNames and EarthSoundLayers in agreement. */
class EarthSoundsJsonTest {
    private static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "avatarbending");

    private static JsonObject read(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static JsonObject sounds() throws IOException {
        return read(ASSETS.resolve("sounds.json"));
    }

    @Test
    void everyEarthNameHasAnEntryWithATranslatedSubtitle() throws IOException {
        JsonObject sounds = sounds();
        JsonObject lang = read(ASSETS.resolve("lang").resolve("en_us.json"));
        for (String name : EarthSoundNames.all()) {
            assertTrue(sounds.has(name), "sounds.json lacks " + name);
            JsonObject entry = sounds.getAsJsonObject(name);
            assertTrue(entry.getAsJsonArray("sounds").size() > 0, name + " has no sounds");
            String subtitle = entry.get("subtitle").getAsString();
            assertTrue(lang.has(subtitle), "en_us.json lacks " + subtitle);
        }
    }

    @Test
    void thereAreNoStrayEarthEntries() throws IOException {
        for (Map.Entry<String, JsonElement> e : sounds().entrySet()) {
            if (e.getKey().startsWith("earth.")) {
                assertTrue(EarthSoundNames.all().contains(e.getKey()), "stray sounds.json key " + e.getKey());
            }
        }
    }

    @Test
    void eventReferencesAreVanillaOrAnEarthHeroCue() throws IOException {
        JsonObject sounds = sounds();
        for (String name : EarthSoundNames.all()) {
            for (JsonElement el : sounds.getAsJsonObject(name).getAsJsonArray("sounds")) {
                JsonObject s = el.getAsJsonObject();
                String ref = s.get("name").getAsString();
                if (s.has("type") && s.get("type").getAsString().equals("event")) {
                    boolean vanilla = ref.startsWith("minecraft:");
                    boolean hero = ref.startsWith("avatarbending:earth.hero.")
                            && EarthSoundNames.HERO.contains(ref.substring("avatarbending:earth.hero.".length()));
                    assertTrue(vanilla || hero, name + " references " + ref);
                } else {
                    assertTrue(ref.startsWith("avatarbending:earth/"), name + " file reference " + ref);
                    String file = ref.substring("avatarbending:".length()) + ".ogg";
                    assertTrue(Files.isRegularFile(ASSETS.resolve("sounds").resolve(file)),
                            name + " references a missing file " + file);
                }
            }
        }
    }

    @Test
    void layersOnlyDecorateNonHeroCues() throws IOException {
        JsonObject sounds = sounds();
        for (String name : EarthSoundLayers.all().keySet()) {
            assertTrue(EarthSoundNames.all().contains(name), "layer for unknown cue " + name);
            assertFalse(name.startsWith("earth.hero."), "hero cue " + name + " must not carry vanilla layers");
            String ref = sounds.getAsJsonObject(name).getAsJsonArray("sounds").get(0)
                    .getAsJsonObject().get("name").getAsString();
            assertFalse(ref.startsWith("avatarbending:earth.hero."),
                    name + " plays a hero cue, so it must not carry vanilla layers");
            for (EarthSoundLayers.Layer layer : EarthSoundLayers.of(name)) {
                assertTrue(layer.event().startsWith("minecraft:"), "layers are vanilla only: " + layer.event());
            }
        }
    }
}
```

- [ ] **Step 9: Run the unit tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL; the 5 `EarthSoundNamesTest` and 4 `EarthSoundsJsonTest` tests pass with every earlier test.
Prove it can fail: remove the `'earth.gate.match'` line from `ENTRIES`, re-run the generator, see `everyEarthNameHasAnEntryWithATranslatedSubtitle` red; restore, re-run the generator, green. Report it.

- [ ] **Step 10: Shared GameTest scaffolding**

`src/main/java/com/avatarbending/gametest/earth/EarthEquipmentTestSupport.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.UUID;

/**
 * Shared GameTest scaffolding for Plan 3D. Players are built the two ways the existing suites
 * established: {@link #detached} (FireFistsGameTests — no connection, never added to the level;
 * only for code that sends no packets) and {@link #networked} (ScrollAndEquipGameTests — a
 * channel-less {@link Connection}, so chat messages and BenderCapability.sync are queued and
 * dropped instead of NPE-ing). Neither goes through PlayerList#placeNewPlayer.
 */
public final class EarthEquipmentTestSupport {
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private EarthEquipmentTestSupport() {}

    public static void floor(GameTestHelper helper, Block block) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) helper.setBlock(x, 0, z, block);
        }
    }

    /** Absolute world position of a structure-relative point. */
    public static Vec3 at(GameTestHelper helper, double x, double y, double z) {
        return Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO)).add(x, y, z);
    }

    public static ServerPlayer detached(GameTestHelper helper, double x, double y, double z, float yaw, float pitch) {
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "earth-test"));
        // A fresh ServerPlayer starts with 60 ticks of spawn invulnerability, counted down only by
        // ServerPlayer#tick, which never runs for a detached player; ServerPlayer#hurt returns false
        // until it reaches 0. Clear it (SRG name of ServerPlayer.spawnInvulnerableTime, from
        // build/createMcpToSrg/output.tsrg) so damage tests exercise the real hurt path.
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, player, 0, "f_8921_");
        Vec3 pos = at(helper, x, y, z);
        player.moveTo(pos.x, pos.y, pos.z, yaw, pitch);
        return player;
    }

    public static ServerPlayer networked(GameTestHelper helper, double x, double y, double z, float yaw, float pitch) {
        ServerPlayer player = detached(helper, x, y, z, yaw, pitch);
        new ServerGamePacketListenerImpl(helper.getLevel().getServer(),
                new Connection(PacketFlow.SERVERBOUND), player);
        return player;
    }

    public static BenderState bend(ServerPlayer player, Element element, MasteryTier tier) {
        BenderState state = BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData was not attached to the test player"))
                .state();
        state.forceElement(element);
        state.setTier(tier);
        return state;
    }
}
```

- [ ] **Step 11: GameTests — every event registered, every reference resolves**

`src/main/java/com/avatarbending/gametest/earth/EarthSoundGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthSoundLayers;
import com.avatarbending.core.earth.EarthSoundNames;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthSoundGameTests {
    private EarthSoundGameTests() {}

    @GameTest(template = "empty")
    public static void everyEarthSoundEventIsRegistered(GameTestHelper helper) {
        for (String name : EarthSoundNames.all()) {
            helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(new ResourceLocation(AvatarBending.MODID, name)),
                    "sound event avatarbending:" + name + " is not registered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyTier2LayerIsARealVanillaEvent(GameTestHelper helper) {
        for (Map.Entry<String, java.util.List<EarthSoundLayers.Layer>> e : EarthSoundLayers.all().entrySet()) {
            for (EarthSoundLayers.Layer layer : e.getValue()) {
                helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(new ResourceLocation(layer.event())),
                        e.getKey() + " layers unknown event " + layer.event());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everySoundsJsonEventReferenceResolves(GameTestHelper helper) {
        InputStream in = EarthSoundGameTests.class.getResourceAsStream("/assets/avatarbending/sounds.json");
        if (in == null) {
            helper.fail("assets/avatarbending/sounds.json is not on the mod's classpath");
            return;
        }
        JsonObject sounds = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        for (String name : EarthSoundNames.all()) {
            for (JsonElement el : sounds.getAsJsonObject(name).getAsJsonArray("sounds")) {
                JsonObject s = el.getAsJsonObject();
                if (s.has("type") && s.get("type").getAsString().equals("event")) {
                    String ref = s.get("name").getAsString();
                    helper.assertTrue(ForgeRegistries.SOUND_EVENTS.containsKey(new ResourceLocation(ref)),
                            name + " references unregistered event " + ref);
                }
            }
        }
        helper.succeed();
    }
}
```

- [ ] **Step 12: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All N required tests passed :)` where N is the previous count + 3.
Prove it can fail: change `"minecraft:block.gravel.break"` in the first `EarthSoundLayers` entry to `"minecraft:block.gravel.brake"`, run, see `everytier2layerisarealvanillaevent` fail; restore, green. Report it.

- [ ] **Step 13: Commit**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/core/earth/EarthSoundNames.java \
        src/main/java/com/avatarbending/core/earth/EarthSoundLayers.java \
        src/main/java/com/avatarbending/registry/EarthSounds.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/java/com/avatarbending/gametest/earth/EarthEquipmentTestSupport.java \
        src/main/java/com/avatarbending/gametest/earth/EarthSoundGameTests.java \
        src/test/java/com/avatarbending/core/earth/EarthSoundNamesTest.java \
        src/test/java/com/avatarbending/core/earth/EarthSoundsJsonTest.java \
        build_scripts/earth/generate_earth_sounds_json.py \
        src/main/resources/assets/avatarbending/sounds.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): register the earth sound palette with free Tier 1/2 composites

93 sound events (14 families x 4 cues, sub-art voices, item/lesson/badgermole/gate moments,
8 hero placeholders), sounds.json generated from one table, Tier 2 layers played in code.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

### Task 2: Earth Kingdom armor — materials, 39 pieces, textures

Earth spec 5: ten sets (the Omashu leaf-green / Ba Sing Se mixed row is two cosmetic variants of the bender set, so there are eleven materials). The **Earth Army bender set has no boots piece by design** — the set is built around the bare-feet passive. The nonbender set, officer, Kyoshi Warrior, Si Wong, farmer and Metal Clan sets have boots.

**Rulings baked into this task:**
- Ruling: the conical straw hat item (spec 6) is the farmer/refugee set's helmet (spec 5), registered once as `conical_straw_hat` — spec 5 and spec 6 describe the same hat — cost if wrong: a second hat id later.
- Ruling: bender-style sets (bender, Omashu, Ba Sing Se, Royal Guard, Dai Li) have no boots piece: canon puts bending troops barefoot and Dai Li footwear is the rock-shoe technique (Plan 3B) — cost if wrong: add boots items later.
- Ruling: the officer set follows the nonbender shape (four pieces, boots) — canon only says "officers wear yellow armor instead of the standard green"; officers command both kinds of troops — cost if wrong: one boots item too many.

**Deviation (labelled): sculpted silhouettes.** The conical pointed helmet, the Dai Li summer hat brim, the Kyoshi headdress and the sandbender goggles need 3D armor models. This task ships a complete, correct flat-texture pass on the vanilla humanoid armor model (the 1E Task 9 precedent) and flags the sculpted pass as follow-up modelling work. **Deviation (labelled): Kyoshi face paint** is folded into the headdress texture (the head layer covers the face) — spec 5's "cosmetic layer with both readings" ships as one texture: a white field (the outsider's face) with the red of honour buried around the eyes and lips, which is exactly the canon composition.

**Files:**
- Create: `src/main/java/com/avatarbending/registry/EarthArmorMaterials.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java` (3C's; append fields + one helper)
- Create: `build_scripts/earth/earth_pixels.py`
- Create: `build_scripts/earth/generate_earth_armor_textures.py`
- Create (generated): `src/main/resources/assets/avatarbending/textures/models/armor/<material>_layer_{1,2}.png` (22 files), `textures/item/<piece>.png` (39), `models/item/<piece>.json` (39)
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append)
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthArmorGameTests.java`

**Interfaces:**
- Consumes: `EarthItems.ITEMS` (3C's `DeferredRegister<Item>`; see Cross-plan requests).
- Produces: `enum EarthArmorMaterials implements ArmorMaterial { EARTH_ARMY_BENDER, EARTH_ARMY_NONBENDER, EARTH_OFFICER, OMASHU_LEAF_GREEN, BA_SING_SE_MIXED, ROYAL_EARTHBENDER_GUARD, DAI_LI, KYOSHI_WARRIOR, SI_WONG_SANDBENDER, EARTH_FARMER, METAL_CLAN }` with `boolean benderHelmet()`; 39 `RegistryObject<Item>` fields in `EarthItems` named `<SET>_<PIECE>` (e.g. `EARTH_ARMY_BENDER_HELMET`, `SI_WONG_SANDBENDER_HELMET`, `CONICAL_STRAW_HAT`, `KYOSHI_WARRIOR_CHESTPLATE`).

- [ ] **Step 1: Implement `EarthArmorMaterials`**

`src/main/java/com/avatarbending/registry/EarthArmorMaterials.java`:

```java
package com.avatarbending.registry;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Earth spec 5. Texture path: Forge's HumanoidArmorLayer#getArmorResource resolves
 * {@code getName()} = "avatarbending:x" to {@code avatarbending:textures/models/armor/x_layer_1.png}
 * (layer_2 for leggings) — verified in the 47.4.23 HumanoidArmorLayer patch.
 */
public enum EarthArmorMaterials implements ArmorMaterial {
    /** Earth Army bender: specially-armoured conical helmet with the emblem; green, beige, yellow; often barefoot. */
    EARTH_ARMY_BENDER("earth_army_bender", 14, 2, 5, 4, 0, 12, SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, Items.IRON_INGOT, true),
    /** Earth Army nonbender: conical helmet over a headdress, more heavily protected, wears boots; olive drab. */
    EARTH_ARMY_NONBENDER("earth_army_nonbender", 18, 2, 6, 5, 2, 10, SoundEvents.ARMOR_EQUIP_IRON, 1.0f, 0f, Items.IRON_INGOT, false),
    /** Officers wear yellow armor instead of the standard green. Aura buff to Earth Kingdom NPCs: no-op until NPCs exist (P-4). */
    EARTH_OFFICER("earth_officer", 20, 3, 6, 5, 2, 14, SoundEvents.ARMOR_EQUIP_GOLD, 1.0f, 0f, Items.GOLD_INGOT, true),
    /** Cosmetic bender-set variant: Omashu leaf green. */
    OMASHU_LEAF_GREEN("omashu_leaf_green", 14, 2, 5, 4, 0, 12, SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, Items.IRON_INGOT, true),
    /** Cosmetic bender-set variant: Ba Sing Se troops in dark green, light green, brown and yellow. */
    BA_SING_SE_MIXED("ba_sing_se_mixed", 14, 2, 5, 4, 0, 12, SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, Items.IRON_INGOT, true),
    /** Royal Earthbender Guards: elite palace troops of Ba Sing Se; rarest military set. */
    ROYAL_EARTHBENDER_GUARD("royal_earthbender_guard", 24, 3, 7, 5, 0, 15, SoundEvents.ARMOR_EQUIP_IRON, 2.0f, 0.1f, Items.IRON_INGOT, true),
    /** Dai Li: Qing-Mandarin court robe with the emblem rank badge, black official's summer hat; low armour. */
    DAI_LI("dai_li", 10, 1, 3, 2, 0, 18, SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, Items.LEATHER, false),
    /** Kyoshi Warriors: armored green kimono, metal headdress, white-faced makeup; parry and counter, not raw armour. */
    KYOSHI_WARRIOR("kyoshi_warrior", 15, 2, 4, 3, 1, 16, SoundEvents.ARMOR_EQUIP_CHAIN, 0f, 0f, Items.IRON_INGOT, false),
    /** Si Wong sandbenders: head wraps and goggles; tan and brown with some traditional green. */
    SI_WONG_SANDBENDER("si_wong_sandbender", 11, 1, 3, 2, 1, 12, SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, Items.LEATHER, false),
    /** Farmer / refugee: conical straw hat secured with a string, simple greens and browns. */
    EARTH_FARMER("earth_farmer", 6, 1, 2, 1, 1, 15, SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, Items.WHEAT, false),
    /** Metal Clan (Zaofu). Deviation: post-war era, flagged anachronistic (spec 5). */
    METAL_CLAN("metal_clan", 22, 2, 6, 5, 2, 12, SoundEvents.ARMOR_EQUIP_IRON, 1.5f, 0f, Items.IRON_INGOT, false);

    /** Vanilla's per-slot base durability, in HELMET, CHESTPLATE, LEGGINGS, BOOTS order. */
    private static final int[] BASE_DURABILITY = {11, 16, 15, 13};

    private final String name;
    private final int durabilityMultiplier;
    private final int[] defense;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final ItemLike repair;
    private final boolean benderHelmet;

    EarthArmorMaterials(String name, int durabilityMultiplier, int helmet, int chest, int legs, int boots,
                        int enchantmentValue, SoundEvent equipSound, float toughness,
                        float knockbackResistance, ItemLike repair, boolean benderHelmet) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defense = new int[]{helmet, chest, legs, boots};
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repair = repair;
        this.benderHelmet = benderHelmet;
    }

    private static int index(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 0;
            case CHESTPLATE -> 1;
            case LEGGINGS -> 2;
            case BOOTS -> 3;
        };
    }

    /** True for the bending-troop helmets that can be raised against fire (earth spec 5). */
    public boolean benderHelmet() { return benderHelmet; }

    @Override public int getDurabilityForType(ArmorItem.Type type) { return BASE_DURABILITY[index(type)] * durabilityMultiplier; }
    @Override public int getDefenseForType(ArmorItem.Type type) { return defense[index(type)]; }
    @Override public int getEnchantmentValue() { return enchantmentValue; }
    @Override public SoundEvent getEquipSound() { return equipSound; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(repair); }
    @Override public String getName() { return "avatarbending:" + name; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockbackResistance; }
}
```

- [ ] **Step 2: Register the 39 pieces in `EarthItems`**

Open `src/main/java/com/avatarbending/registry/EarthItems.java` (created by Plan 3C). Add these imports if absent:

```java
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.RegistryObject;
```

Append after the last existing `RegistryObject` field (before the private constructor, if any):

```java
    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 2 — Earth Kingdom armor (earth spec 5). Bender-style sets have no boots.
    // ---------------------------------------------------------------------------------------
    private static RegistryObject<Item> earthArmorPiece(String id, EarthArmorMaterials material,
                                                       ArmorItem.Type type, Rarity rarity) {
        return ITEMS.register(id, () -> new ArmorItem(material, type, new Item.Properties().rarity(rarity)));
    }

    public static final RegistryObject<Item> EARTH_ARMY_BENDER_HELMET = earthArmorPiece("earth_army_bender_helmet", EarthArmorMaterials.EARTH_ARMY_BENDER, ArmorItem.Type.HELMET, Rarity.COMMON);
    public static final RegistryObject<Item> EARTH_ARMY_BENDER_CHESTPLATE = earthArmorPiece("earth_army_bender_chestplate", EarthArmorMaterials.EARTH_ARMY_BENDER, ArmorItem.Type.CHESTPLATE, Rarity.COMMON);
    public static final RegistryObject<Item> EARTH_ARMY_BENDER_LEGGINGS = earthArmorPiece("earth_army_bender_leggings", EarthArmorMaterials.EARTH_ARMY_BENDER, ArmorItem.Type.LEGGINGS, Rarity.COMMON);

    public static final RegistryObject<Item> EARTH_ARMY_NONBENDER_HELMET = earthArmorPiece("earth_army_nonbender_helmet", EarthArmorMaterials.EARTH_ARMY_NONBENDER, ArmorItem.Type.HELMET, Rarity.COMMON);
    public static final RegistryObject<Item> EARTH_ARMY_NONBENDER_CHESTPLATE = earthArmorPiece("earth_army_nonbender_chestplate", EarthArmorMaterials.EARTH_ARMY_NONBENDER, ArmorItem.Type.CHESTPLATE, Rarity.COMMON);
    public static final RegistryObject<Item> EARTH_ARMY_NONBENDER_LEGGINGS = earthArmorPiece("earth_army_nonbender_leggings", EarthArmorMaterials.EARTH_ARMY_NONBENDER, ArmorItem.Type.LEGGINGS, Rarity.COMMON);
    public static final RegistryObject<Item> EARTH_ARMY_NONBENDER_BOOTS = earthArmorPiece("earth_army_nonbender_boots", EarthArmorMaterials.EARTH_ARMY_NONBENDER, ArmorItem.Type.BOOTS, Rarity.COMMON);

    public static final RegistryObject<Item> EARTH_OFFICER_HELMET = earthArmorPiece("earth_officer_helmet", EarthArmorMaterials.EARTH_OFFICER, ArmorItem.Type.HELMET, Rarity.UNCOMMON);
    public static final RegistryObject<Item> EARTH_OFFICER_CHESTPLATE = earthArmorPiece("earth_officer_chestplate", EarthArmorMaterials.EARTH_OFFICER, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON);
    public static final RegistryObject<Item> EARTH_OFFICER_LEGGINGS = earthArmorPiece("earth_officer_leggings", EarthArmorMaterials.EARTH_OFFICER, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);
    public static final RegistryObject<Item> EARTH_OFFICER_BOOTS = earthArmorPiece("earth_officer_boots", EarthArmorMaterials.EARTH_OFFICER, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);

    public static final RegistryObject<Item> OMASHU_LEAF_GREEN_HELMET = earthArmorPiece("omashu_leaf_green_helmet", EarthArmorMaterials.OMASHU_LEAF_GREEN, ArmorItem.Type.HELMET, Rarity.COMMON);
    public static final RegistryObject<Item> OMASHU_LEAF_GREEN_CHESTPLATE = earthArmorPiece("omashu_leaf_green_chestplate", EarthArmorMaterials.OMASHU_LEAF_GREEN, ArmorItem.Type.CHESTPLATE, Rarity.COMMON);
    public static final RegistryObject<Item> OMASHU_LEAF_GREEN_LEGGINGS = earthArmorPiece("omashu_leaf_green_leggings", EarthArmorMaterials.OMASHU_LEAF_GREEN, ArmorItem.Type.LEGGINGS, Rarity.COMMON);

    public static final RegistryObject<Item> BA_SING_SE_MIXED_HELMET = earthArmorPiece("ba_sing_se_mixed_helmet", EarthArmorMaterials.BA_SING_SE_MIXED, ArmorItem.Type.HELMET, Rarity.COMMON);
    public static final RegistryObject<Item> BA_SING_SE_MIXED_CHESTPLATE = earthArmorPiece("ba_sing_se_mixed_chestplate", EarthArmorMaterials.BA_SING_SE_MIXED, ArmorItem.Type.CHESTPLATE, Rarity.COMMON);
    public static final RegistryObject<Item> BA_SING_SE_MIXED_LEGGINGS = earthArmorPiece("ba_sing_se_mixed_leggings", EarthArmorMaterials.BA_SING_SE_MIXED, ArmorItem.Type.LEGGINGS, Rarity.COMMON);

    public static final RegistryObject<Item> ROYAL_EARTHBENDER_GUARD_HELMET = earthArmorPiece("royal_earthbender_guard_helmet", EarthArmorMaterials.ROYAL_EARTHBENDER_GUARD, ArmorItem.Type.HELMET, Rarity.RARE);
    public static final RegistryObject<Item> ROYAL_EARTHBENDER_GUARD_CHESTPLATE = earthArmorPiece("royal_earthbender_guard_chestplate", EarthArmorMaterials.ROYAL_EARTHBENDER_GUARD, ArmorItem.Type.CHESTPLATE, Rarity.RARE);
    public static final RegistryObject<Item> ROYAL_EARTHBENDER_GUARD_LEGGINGS = earthArmorPiece("royal_earthbender_guard_leggings", EarthArmorMaterials.ROYAL_EARTHBENDER_GUARD, ArmorItem.Type.LEGGINGS, Rarity.RARE);

    public static final RegistryObject<Item> DAI_LI_HELMET = earthArmorPiece("dai_li_helmet", EarthArmorMaterials.DAI_LI, ArmorItem.Type.HELMET, Rarity.UNCOMMON);
    public static final RegistryObject<Item> DAI_LI_CHESTPLATE = earthArmorPiece("dai_li_chestplate", EarthArmorMaterials.DAI_LI, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON);
    public static final RegistryObject<Item> DAI_LI_LEGGINGS = earthArmorPiece("dai_li_leggings", EarthArmorMaterials.DAI_LI, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);

    public static final RegistryObject<Item> KYOSHI_WARRIOR_HELMET = earthArmorPiece("kyoshi_warrior_helmet", EarthArmorMaterials.KYOSHI_WARRIOR, ArmorItem.Type.HELMET, Rarity.UNCOMMON);
    public static final RegistryObject<Item> KYOSHI_WARRIOR_CHESTPLATE = earthArmorPiece("kyoshi_warrior_chestplate", EarthArmorMaterials.KYOSHI_WARRIOR, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON);
    public static final RegistryObject<Item> KYOSHI_WARRIOR_LEGGINGS = earthArmorPiece("kyoshi_warrior_leggings", EarthArmorMaterials.KYOSHI_WARRIOR, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);
    public static final RegistryObject<Item> KYOSHI_WARRIOR_BOOTS = earthArmorPiece("kyoshi_warrior_boots", EarthArmorMaterials.KYOSHI_WARRIOR, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);

    public static final RegistryObject<Item> SI_WONG_SANDBENDER_HELMET = earthArmorPiece("si_wong_sandbender_helmet", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.HELMET, Rarity.UNCOMMON);
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_CHESTPLATE = earthArmorPiece("si_wong_sandbender_chestplate", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON);
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_LEGGINGS = earthArmorPiece("si_wong_sandbender_leggings", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);
    public static final RegistryObject<Item> SI_WONG_SANDBENDER_BOOTS = earthArmorPiece("si_wong_sandbender_boots", EarthArmorMaterials.SI_WONG_SANDBENDER, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);

    /** Spec 6 conical straw hat = spec 5 farmer/refugee helmet (Task 2 ruling). */
    public static final RegistryObject<Item> CONICAL_STRAW_HAT = earthArmorPiece("conical_straw_hat", EarthArmorMaterials.EARTH_FARMER, ArmorItem.Type.HELMET, Rarity.COMMON);
    public static final RegistryObject<Item> EARTH_FARMER_CHESTPLATE = earthArmorPiece("earth_farmer_chestplate", EarthArmorMaterials.EARTH_FARMER, ArmorItem.Type.CHESTPLATE, Rarity.COMMON);
    public static final RegistryObject<Item> EARTH_FARMER_LEGGINGS = earthArmorPiece("earth_farmer_leggings", EarthArmorMaterials.EARTH_FARMER, ArmorItem.Type.LEGGINGS, Rarity.COMMON);
    public static final RegistryObject<Item> EARTH_FARMER_BOOTS = earthArmorPiece("earth_farmer_boots", EarthArmorMaterials.EARTH_FARMER, ArmorItem.Type.BOOTS, Rarity.COMMON);

    public static final RegistryObject<Item> METAL_CLAN_HELMET = earthArmorPiece("metal_clan_helmet", EarthArmorMaterials.METAL_CLAN, ArmorItem.Type.HELMET, Rarity.UNCOMMON);
    public static final RegistryObject<Item> METAL_CLAN_CHESTPLATE = earthArmorPiece("metal_clan_chestplate", EarthArmorMaterials.METAL_CLAN, ArmorItem.Type.CHESTPLATE, Rarity.UNCOMMON);
    public static final RegistryObject<Item> METAL_CLAN_LEGGINGS = earthArmorPiece("metal_clan_leggings", EarthArmorMaterials.METAL_CLAN, ArmorItem.Type.LEGGINGS, Rarity.UNCOMMON);
    public static final RegistryObject<Item> METAL_CLAN_BOOTS = earthArmorPiece("metal_clan_boots", EarthArmorMaterials.METAL_CLAN, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);
```

- [ ] **Step 3: Shared Pillow helpers**

`build_scripts/earth/earth_pixels.py`:

```python
"""Shared Pillow helpers for Plan 3D's texture scripts. Deterministic: no RNG anywhere, so a
re-run with no design change is byte-identical and does not dirty git."""
import json
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
TEX_BLOCK = os.path.join(ASSETS, 'textures', 'block')
TEX_ENTITY = os.path.join(ASSETS, 'textures', 'entity')
TEX_ARMOR = os.path.join(ASSETS, 'textures', 'models', 'armor')
MODELS_ITEM = os.path.join(ASSETS, 'models', 'item')
MODELS_BLOCK = os.path.join(ASSETS, 'models', 'block')
BLOCKSTATES = os.path.join(ASSETS, 'blockstates')
CLEAR = (0, 0, 0, 0)


def hash01(x, y, salt=0):
    h = (x * 73856093) ^ (y * 19349663) ^ (salt * 83492791)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def shade(rgb, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in rgb[:3]) + (255,)


def fill_rect(img, x0, y0, x1, y1, rgb, salt=0, grain=12):
    """Fill [x0, x1) x [y0, y1) with rgb plus deterministic grain."""
    px = img.load()
    for x in range(max(0, x0), min(img.width, x1)):
        for y in range(max(0, y0), min(img.height, y1)):
            px[x, y] = shade(rgb, (hash01(x, y, salt) - 0.5) * grain)


def put(img, x, y, rgb):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.load()[x, y] = tuple(rgb[:3]) + (255,)


def new(w, h):
    return Image.new('RGBA', (w, h), CLEAR)


def save(img, *parts):
    path = os.path.join(*parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    return path


def write_json(obj, *parts):
    path = os.path.join(*parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(obj, fh, indent=2)
        fh.write('\n')
    return path


def item_model(name, parent='minecraft:item/generated', texture=None):
    write_json({'parent': parent, 'textures': {'layer0': texture or ('avatarbending:item/' + name)}},
               MODELS_ITEM, name + '.json')


def cube_block(name, texture=None):
    """cube_all block model + a single-variant blockstate + the block item model."""
    tex = texture or ('avatarbending:block/' + name)
    write_json({'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}}, MODELS_BLOCK, name + '.json')
    write_json({'variants': {'': {'model': 'avatarbending:block/' + name}}}, BLOCKSTATES, name + '.json')
    write_json({'parent': 'avatarbending:block/' + name}, MODELS_ITEM, name + '.json')


EMBLEM = ['.###.',
          '#...#',
          '#.#.#',
          '#...#',
          '.###.']


def emblem(img, x0, y0, rgb):
    """The Earth Kingdom emblem: a square inscribed with a circle around a much smaller square."""
    for dy, row in enumerate(EMBLEM):
        for dx, ch in enumerate(row):
            if ch == '#':
                put(img, x0 + dx, y0 + dy, rgb)
```

- [ ] **Step 4: The armor texture script**

`build_scripts/earth/generate_earth_armor_textures.py`:

```python
"""Earth Kingdom armor (earth spec 5): layer_1/layer_2 humanoid sheets for 11 materials, one
16x16 icon and one item model per piece (39).

    python build_scripts/earth/generate_earth_armor_textures.py

Flat texture pass on the vanilla armor model; the sculpted silhouettes (conical helmet, summer
hat brim, headdress, goggles) are a flagged follow-up (plan Task 2 deviation). Box UVs follow
vanilla's 64x32 humanoid armor layout: head (0,0,8,8,8), hat (32,0,8,8,8), body (16,16,8,12,4),
arm (40,16,4,12,4), leg (0,16,4,12,4).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import (TEX_ARMOR, TEX_ITEM, emblem, fill_rect, item_model, new, put, save)  # noqa: E402

HEAD, HAT, BODY, ARM, LEG = (0, 0, 8, 8, 8), (32, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)

# material -> helm, body, trim, legs, boots, accent, style, pieces
SETS = {
    'earth_army_bender': ((86, 116, 64), (196, 180, 132), (212, 176, 60), (104, 128, 72), None, (212, 176, 60), 'conical', ['helmet', 'chestplate', 'leggings']),
    'earth_army_nonbender': ((98, 104, 60), (92, 100, 58), (140, 120, 70), (84, 90, 52), (70, 58, 40), (140, 120, 70), 'conical', ['helmet', 'chestplate', 'leggings', 'boots']),
    'earth_officer': ((214, 176, 56), (200, 164, 60), (120, 90, 40), (150, 130, 70), (90, 70, 40), (120, 90, 40), 'conical', ['helmet', 'chestplate', 'leggings', 'boots']),
    'omashu_leaf_green': ((104, 168, 72), (120, 180, 90), (212, 190, 110), (96, 150, 70), None, (212, 190, 110), 'conical', ['helmet', 'chestplate', 'leggings']),
    'ba_sing_se_mixed': ((52, 92, 52), (132, 168, 96), (120, 86, 52), (52, 92, 52), None, (214, 184, 72), 'conical', ['helmet', 'chestplate', 'leggings']),
    'royal_earthbender_guard': ((40, 76, 48), (58, 98, 62), (206, 170, 70), (46, 82, 52), None, (206, 170, 70), 'conical', ['helmet', 'chestplate', 'leggings']),
    'dai_li': ((28, 28, 30), (44, 70, 52), (196, 160, 72), (36, 56, 42), None, (196, 160, 72), 'dai_li', ['helmet', 'chestplate', 'leggings']),
    'kyoshi_warrior': ((208, 170, 60), (60, 120, 72), (208, 170, 60), (48, 96, 58), (40, 60, 40), (208, 170, 60), 'kyoshi', ['helmet', 'chestplate', 'leggings', 'boots']),
    'si_wong_sandbender': ((196, 170, 120), (170, 136, 90), (110, 80, 50), (150, 120, 80), (120, 90, 60), (90, 120, 70), 'si_wong', ['helmet', 'chestplate', 'leggings', 'boots']),
    'earth_farmer': ((214, 188, 110), (110, 130, 70), (120, 90, 55), (120, 96, 60), (170, 150, 90), (120, 90, 55), 'straw', ['helmet', 'chestplate', 'leggings', 'boots']),
    'metal_clan': ((150, 156, 160), (70, 110, 80), (30, 30, 34), (60, 64, 70), (40, 40, 44), (190, 196, 200), 'metal', ['helmet', 'chestplate', 'leggings', 'boots']),
}

# item ids that do not follow <material>_<piece>
ITEM_ID = {('earth_farmer', 'helmet'): 'conical_straw_hat'}


def faces(box):
    u, v, w, h, d = box
    return {'top': (u + d, v, u + d + w, v + d), 'bottom': (u + d + w, v, u + d + 2 * w, v + d),
            'right': (u, v + d, u + d, v + d + h), 'front': (u + d, v + d, u + d + w, v + d + h),
            'left': (u + d + w, v + d, u + 2 * d + w, v + d + h), 'back': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h)}


def paint_box(img, box, rgb, salt, rows=None):
    """Paint every face of a box; rows=(from_bottom) limits the side faces to their last N rows."""
    for name, (x0, y0, x1, y1) in faces(box).items():
        if rows is not None and name not in ('bottom',):
            if name == 'top':
                continue
            y0 = max(y0, y1 - rows)
        fill_rect(img, x0, y0, x1, y1, rgb, salt)


def layer1(material, spec):
    helm, body, trim, legs, boots, accent, style, pieces = spec
    img = new(64, 32)
    paint_box(img, HEAD, helm, 1)
    fx0, fy0, _, _ = faces(HEAD)['front']
    if style in ('conical', 'metal'):
        emblem(img, fx0 + 1, fy0, accent)                                   # emblem on the helmet brow
    elif style == 'kyoshi':
        fill_rect(img, fx0, fy0 + 2, fx0 + 8, fy0 + 8, (240, 236, 228), 3, 4)  # white face
        for x in (1, 2, 5, 6):
            put(img, fx0 + x, fy0 + 3, (178, 34, 34))                        # red buried around the eyes
            put(img, fx0 + x, fy0 + 4, (178, 34, 34))
        put(img, fx0 + 3, fy0 + 6, (178, 34, 34))
        put(img, fx0 + 4, fy0 + 6, (178, 34, 34))                            # red lips
        fill_rect(img, *faces(HAT)['top'], trim, 7)                          # metal headdress crown
    elif style == 'si_wong':
        for x in (1, 2, 5, 6):
            put(img, fx0 + x, fy0 + 3, (40, 36, 30))                         # goggle lenses
        for x in (0, 3, 4, 7):
            put(img, fx0 + x, fy0 + 3, (176, 140, 60))                       # brass rims
        fill_rect(img, fx0, fy0 + 5, fx0 + 8, fy0 + 8, accent, 5)            # green wrap across the mouth
    elif style == 'dai_li':
        for name, (x0, y0, x1, y1) in faces(HAT).items():
            if name in ('top', 'front', 'left', 'right', 'back'):
                fill_rect(img, x0, y0, x1, min(y1, y0 + 3), helm, 9)         # the black summer-hat crown
        img.paste((0, 0, 0, 0), (fx0, fy0 + 3, fx0 + 8, fy0 + 8))            # the face is left clear
    elif style == 'straw':
        fill_rect(img, *faces(HAT)['top'], helm, 11)                          # broad straw crown
        for name in ('front', 'left', 'right', 'back'):
            x0, y0, x1, _ = faces(HAT)[name]
            fill_rect(img, x0, y0, x1, y0 + 2, helm, 12)
        put(img, fx0 + 1, fy0 + 7, (90, 70, 40))
        put(img, fx0 + 6, fy0 + 7, (90, 70, 40))                             # the securing string
    paint_box(img, BODY, body, 2)
    paint_box(img, ARM, body, 4)
    bx0, by0, _, _ = faces(BODY)['front']
    fill_rect(img, bx0, by0 + 7, bx0 + 8, by0 + 8, trim, 6)                  # belt/trim line
    if style == 'dai_li':
        fill_rect(img, bx0 + 1, by0 + 1, bx0 + 7, by0 + 7, accent, 8)        # Mandarin square rank badge
        emblem(img, bx0 + 1, by0 + 1, (44, 70, 52))
    else:
        emblem(img, bx0 + 1, by0 + 1, accent)
    if boots is not None:
        paint_box(img, LEG, boots, 5, rows=4)
    return img


def layer2(material, spec):
    helm, body, trim, legs, boots, accent, style, pieces = spec
    img = new(64, 32)
    paint_box(img, LEG, legs, 21)
    paint_box(img, BODY, legs, 22, rows=4)
    return img


def icon(piece, spec):
    helm, body, trim, legs, boots, accent, style, pieces = spec
    img = new(16, 16)
    if piece == 'helmet':
        if style in ('conical', 'straw'):
            for y in range(2, 10):
                half = (y - 1) if style == 'conical' else (y + 2)
                fill_rect(img, 8 - min(half, 7), y, 8 + min(half, 7), y + 1, helm, 30)
            fill_rect(img, 1, 10, 15, 11, trim, 31)
        else:
            fill_rect(img, 4, 3, 12, 11, helm, 30)
            fill_rect(img, 4, 10, 12, 11, trim, 31)
        emblem(img, 6, 4, accent)
    elif piece == 'chestplate':
        fill_rect(img, 2, 2, 14, 13, body, 32)
        fill_rect(img, 2, 9, 14, 10, trim, 33)
        emblem(img, 6, 3, accent)
    elif piece == 'leggings':
        fill_rect(img, 4, 2, 12, 6, legs, 34)
        fill_rect(img, 4, 6, 7, 14, legs, 35)
        fill_rect(img, 9, 6, 12, 14, legs, 36)
        fill_rect(img, 4, 2, 12, 3, trim, 37)
    else:
        fill_rect(img, 3, 9, 7, 14, boots, 38)
        fill_rect(img, 9, 9, 13, 14, boots, 39)
    return img


def main():
    count = 0
    for material, spec in SETS.items():
        save(layer1(material, spec), TEX_ARMOR, material + '_layer_1.png')
        save(layer2(material, spec), TEX_ARMOR, material + '_layer_2.png')
        for piece in spec[7]:
            item_id = ITEM_ID.get((material, piece), material + '_' + piece)
            save(icon(piece, spec), TEX_ITEM, item_id + '.png')
            item_model(item_id)
            count += 1
    print('wrote %d armor layer sheets and %d pieces' % (2 * len(SETS), count))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_earth_armor_textures.py`
Expected output: `wrote 22 armor layer sheets and 39 pieces`.

Note: the `dai_li` branch leaves the lower face transparent (the summer hat has no face cover), so the wearer's own face shows under the brim.

- [ ] **Step 5: Lang entries**

Append to `src/main/resources/assets/avatarbending/lang/en_us.json` (before the closing brace; add a comma to the previous last line):

```json
  "item.avatarbending.earth_army_bender_helmet": "Earth Army Conical Helmet",
  "item.avatarbending.earth_army_bender_chestplate": "Earth Army Bender Armor",
  "item.avatarbending.earth_army_bender_leggings": "Earth Army Bender Trousers",
  "item.avatarbending.earth_army_nonbender_helmet": "Earth Army Helmet and Headdress",
  "item.avatarbending.earth_army_nonbender_chestplate": "Earth Army Soldier Armor",
  "item.avatarbending.earth_army_nonbender_leggings": "Earth Army Soldier Trousers",
  "item.avatarbending.earth_army_nonbender_boots": "Earth Army Soldier Boots",
  "item.avatarbending.earth_officer_helmet": "Earth Kingdom Officer's Helmet",
  "item.avatarbending.earth_officer_chestplate": "Earth Kingdom Officer's Armor",
  "item.avatarbending.earth_officer_leggings": "Earth Kingdom Officer's Trousers",
  "item.avatarbending.earth_officer_boots": "Earth Kingdom Officer's Boots",
  "item.avatarbending.omashu_leaf_green_helmet": "Omashu Leaf Green Helmet",
  "item.avatarbending.omashu_leaf_green_chestplate": "Omashu Leaf Green Armor",
  "item.avatarbending.omashu_leaf_green_leggings": "Omashu Leaf Green Trousers",
  "item.avatarbending.ba_sing_se_mixed_helmet": "Ba Sing Se Helmet",
  "item.avatarbending.ba_sing_se_mixed_chestplate": "Ba Sing Se Armor",
  "item.avatarbending.ba_sing_se_mixed_leggings": "Ba Sing Se Trousers",
  "item.avatarbending.royal_earthbender_guard_helmet": "Royal Earthbender Guard Helmet",
  "item.avatarbending.royal_earthbender_guard_chestplate": "Royal Earthbender Guard Armor",
  "item.avatarbending.royal_earthbender_guard_leggings": "Royal Earthbender Guard Trousers",
  "item.avatarbending.dai_li_helmet": "Official's Summer Hat",
  "item.avatarbending.dai_li_chestplate": "Dai Li Court Robe",
  "item.avatarbending.dai_li_leggings": "Dai Li Robe Skirt",
  "item.avatarbending.kyoshi_warrior_helmet": "Kyoshi Warrior Headdress",
  "item.avatarbending.kyoshi_warrior_chestplate": "Kyoshi Warrior Armored Kimono",
  "item.avatarbending.kyoshi_warrior_leggings": "Kyoshi Warrior Leggings",
  "item.avatarbending.kyoshi_warrior_boots": "Kyoshi Warrior Boots",
  "item.avatarbending.si_wong_sandbender_helmet": "Sandbender Head Wrap and Goggles",
  "item.avatarbending.si_wong_sandbender_chestplate": "Sandbender Robe",
  "item.avatarbending.si_wong_sandbender_leggings": "Sandbender Trousers",
  "item.avatarbending.si_wong_sandbender_boots": "Sandbender Boots",
  "item.avatarbending.conical_straw_hat": "Conical Straw Hat",
  "item.avatarbending.earth_farmer_chestplate": "Farmer's Tunic",
  "item.avatarbending.earth_farmer_leggings": "Farmer's Trousers",
  "item.avatarbending.earth_farmer_boots": "Straw Sandals",
  "item.avatarbending.metal_clan_helmet": "Metal Clan Helmet",
  "item.avatarbending.metal_clan_chestplate": "Metal Clan Armor",
  "item.avatarbending.metal_clan_leggings": "Metal Clan Trousers",
  "item.avatarbending.metal_clan_boots": "Metal Clan Boots"
```

- [ ] **Step 6: GameTest — the set shapes are canon**

`src/main/java/com/avatarbending/gametest/earth/EarthArmorGameTests.java` (Task 3 appends more tests to this class):

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.EarthArmorMaterials;
import com.avatarbending.registry.EarthItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthArmorGameTests {
    private EarthArmorGameTests() {}

    private static boolean registered(String id) {
        return ForgeRegistries.ITEMS.containsKey(new ResourceLocation(AvatarBending.MODID, id));
    }

    @GameTest(template = "empty")
    public static void benderSetHasNoBootsByDesign(GameTestHelper helper) {
        helper.assertTrue(registered("earth_army_bender_helmet"), "bender helmet missing");
        helper.assertTrue(registered("earth_army_bender_chestplate"), "bender chestplate missing");
        helper.assertTrue(registered("earth_army_bender_leggings"), "bender leggings missing");
        helper.assertFalse(registered("earth_army_bender_boots"),
                "earth spec 5: the bender set's boots slot is empty by design (bare feet)");
        helper.assertTrue(registered("earth_army_nonbender_boots"),
                "earth spec 5: the nonbender set wears boots");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nonbenderIsMoreHeavilyProtectedThanBender(GameTestHelper helper) {
        int bender = 0, nonbender = 0;
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            bender += EarthArmorMaterials.EARTH_ARMY_BENDER.getDefenseForType(type);
            nonbender += EarthArmorMaterials.EARTH_ARMY_NONBENDER.getDefenseForType(type);
        }
        helper.assertTrue(nonbender > bender, "spec 5: the nonbender set is more heavily protected ("
                + nonbender + " vs " + bender + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void conicalStrawHatIsTheFarmerHelmet(GameTestHelper helper) {
        Item hat = EarthItems.CONICAL_STRAW_HAT.get();
        helper.assertTrue(hat instanceof ArmorItem armor
                        && armor.getMaterial() == EarthArmorMaterials.EARTH_FARMER
                        && armor.getType() == ArmorItem.Type.HELMET,
                "the conical straw hat must be the farmer set's helmet");
        helper.succeed();
    }
}
```

- [ ] **Step 7: Build and run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` then `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL; `All N required tests passed :)` with N = previous + 3.
Prove it can fail: temporarily add a `EARTH_ARMY_BENDER_BOOTS` registration line, see `benderSetHasNoBootsByDesign` fail, delete it, green. Report it.

- [ ] **Step 8: Commit**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/registry/EarthArmorMaterials.java \
        src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/gametest/earth/EarthArmorGameTests.java \
        build_scripts/earth/earth_pixels.py build_scripts/earth/generate_earth_armor_textures.py \
        src/main/resources/assets/avatarbending/textures/models/armor \
        src/main/resources/assets/avatarbending/textures/item \
        src/main/resources/assets/avatarbending/models/item \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): add the ten Earth Kingdom armor sets (39 pieces) with flat textures

Bender set has no boots by design; conical straw hat doubles as the farmer helmet; sculpted
silhouettes flagged as follow-up modelling.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

### Task 3: Armor set effects — the raised helmet, the Kyoshi counter, sandbender goggles

Earth spec 5 set effects that need no NPC:
- **Earth Army bender helmet** — canon shows the helmet raised as an improvised shield against fire blasts. Mechanic: while **sneaking** (the "raise helmet" pose) and wearing any bender-style helmet (bender, Omashu, Ba Sing Se, Royal Guard, officer), fire damage from a source in front (within 60° of the look direction) is reduced by 60%.
- **Kyoshi Warrior** — the style uses the opponent's force against them. Mechanic: wearing at least 3 Kyoshi pieces, a frontal melee hit is reduced by 40% and 40% of the original blow is returned to the attacker as thorns damage.
- **Si Wong sandbender** — head wraps and goggles give immunity to sandstorm blindness. Exposed as `EarthArmorEffects.immuneToDustBlind(Player)` for Plan 3B's Dust Cloud.
- **Officer aura, farmer disguise, Dai Li stealth** — no-ops until Earth Kingdom NPCs exist (P-4); declared in Deviations.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/EarthEquipmentRules.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthArmorEffects.java`
- Modify: `src/main/java/com/avatarbending/gametest/earth/EarthArmorGameTests.java` (append 4 tests)
- Test: `src/test/java/com/avatarbending/core/earth/EarthEquipmentRulesTest.java`

**Interfaces:**
- Consumes: `EarthArmorMaterials.benderHelmet()`, `EarthItems.*` armor pieces.
- Produces:
  - `EarthEquipmentRules`: constants `FRONTAL_COS = 0.5`, `HELMET_SHIELD_FACTOR = 0.4f`, `KYOSHI_TAKEN_FACTOR = 0.6f`, `KYOSHI_REFLECT_FRACTION = 0.4f`, `KYOSHI_MIN_PIECES = 3`, `FORMATION_FACTOR = 0.5f`, `FORMATION_MIN_SHIELDS = 2`, `FORMATION_RADIUS = 1.6`, `HOOK_SWORD_REACH_BONUS = 1.5`; `static boolean isFrontal(double lookX, double lookZ, double toSourceX, double toSourceZ)`; `static float helmetShieldFactor(boolean benderHelmet, boolean sneaking, boolean fire, boolean frontal)`; `record Counter(float takenFactor, float reflectFraction)`; `static Counter kyoshiCounter(int piecesWorn, boolean melee, boolean frontal)`; `static float formationFactor(int raisedShieldsInRange, boolean projectile)`; `static double hookSwordReachBonus(boolean mainHook, boolean offHook)`.
  - `EarthArmorEffects`: `static boolean immuneToDustBlind(Player)`, `static boolean wearsBenderHelmet(LivingEntity)`, `static int kyoshiPieces(LivingEntity)`, `@SubscribeEvent static void onLivingHurt(LivingHurtEvent)`.

- [ ] **Step 1: Write the failing rules test**

`src/test/java/com/avatarbending/core/earth/EarthEquipmentRulesTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthEquipmentRulesTest {

    @Test
    void frontalMeansWithinSixtyDegreesOfTheLook() {
        assertTrue(EarthEquipmentRules.isFrontal(0, 1, 0, 5), "straight ahead");
        assertTrue(EarthEquipmentRules.isFrontal(0, 1, 2, 3), "about 34 degrees off");
        assertFalse(EarthEquipmentRules.isFrontal(0, 1, 5, 0), "90 degrees off");
        assertFalse(EarthEquipmentRules.isFrontal(0, 1, 0, -5), "behind");
        assertFalse(EarthEquipmentRules.isFrontal(0, 1, 0, 0), "a source on top of the victim has no direction");
    }

    @Test
    void helmetShieldNeedsHelmetSneakFireAndFront() {
        assertEquals(EarthEquipmentRules.HELMET_SHIELD_FACTOR,
                EarthEquipmentRules.helmetShieldFactor(true, true, true, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.helmetShieldFactor(false, true, true, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.helmetShieldFactor(true, false, true, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.helmetShieldFactor(true, true, false, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.helmetShieldFactor(true, true, true, false), 1e-6);
    }

    @Test
    void kyoshiCounterNeedsThreePiecesAFrontalMeleeBlow() {
        EarthEquipmentRules.Counter on = EarthEquipmentRules.kyoshiCounter(3, true, true);
        assertEquals(EarthEquipmentRules.KYOSHI_TAKEN_FACTOR, on.takenFactor(), 1e-6);
        assertEquals(EarthEquipmentRules.KYOSHI_REFLECT_FRACTION, on.reflectFraction(), 1e-6);
        for (EarthEquipmentRules.Counter off : new EarthEquipmentRules.Counter[]{
                EarthEquipmentRules.kyoshiCounter(2, true, true),
                EarthEquipmentRules.kyoshiCounter(4, false, true),
                EarthEquipmentRules.kyoshiCounter(4, true, false)}) {
            assertEquals(1f, off.takenFactor(), 1e-6);
            assertEquals(0f, off.reflectFraction(), 1e-6);
        }
    }

    @Test
    void formationNeedsTwoRaisedShieldsAndOnlyStopsProjectiles() {
        assertEquals(1f, EarthEquipmentRules.formationFactor(1, true), 1e-6);
        assertEquals(EarthEquipmentRules.FORMATION_FACTOR, EarthEquipmentRules.formationFactor(2, true), 1e-6);
        assertEquals(EarthEquipmentRules.FORMATION_FACTOR, EarthEquipmentRules.formationFactor(5, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.formationFactor(5, false), 1e-6);
    }

    @Test
    void hookSwordsExtendReachOnlyWhenPaired() {
        assertEquals(EarthEquipmentRules.HOOK_SWORD_REACH_BONUS, EarthEquipmentRules.hookSwordReachBonus(true, true), 1e-9);
        assertEquals(0.0, EarthEquipmentRules.hookSwordReachBonus(true, false), 1e-9);
        assertEquals(0.0, EarthEquipmentRules.hookSwordReachBonus(false, true), 1e-9);
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "com.avatarbending.core.earth.EarthEquipmentRulesTest" --console=plain`
Expected: FAIL — `cannot find symbol: class EarthEquipmentRules`.

- [ ] **Step 2: Implement `EarthEquipmentRules`**

`src/main/java/com/avatarbending/core/earth/EarthEquipmentRules.java`:

```java
package com.avatarbending.core.earth;

/**
 * Pure set-effect maths for Plan 3D's equipment (earth spec 5 and 6). The Minecraft side
 * (world.earth.EarthArmorEffects, WristShieldFormation, EarthWeaponEvents) only gathers booleans
 * and counts and applies the factors returned here.
 */
public final class EarthEquipmentRules {
    /** cos(60 degrees): a source counts as frontal within 60 degrees of the horizontal look. */
    public static final double FRONTAL_COS = 0.5;
    /** Raised bender helmet: frontal fire damage x0.4 (60% blocked). */
    public static final float HELMET_SHIELD_FACTOR = 0.4f;
    /** Kyoshi counter: the wearer takes x0.6 of a frontal melee blow ... */
    public static final float KYOSHI_TAKEN_FACTOR = 0.6f;
    /** ... and returns 40% of the original blow to the attacker. */
    public static final float KYOSHI_REFLECT_FRACTION = 0.4f;
    public static final int KYOSHI_MIN_PIECES = 3;
    /** Kyoshi shield wall: projectile damage x0.5 inside a formation of at least two raised shields. */
    public static final float FORMATION_FACTOR = 0.5f;
    public static final int FORMATION_MIN_SHIELDS = 2;
    public static final double FORMATION_RADIUS = 1.6;
    /** Hook swords hooked end to end (both hands): +1.5 blocks of entity reach. */
    public static final double HOOK_SWORD_REACH_BONUS = 1.5;

    public record Counter(float takenFactor, float reflectFraction) {}

    private static final Counter NO_COUNTER = new Counter(1f, 0f);

    private EarthEquipmentRules() {}

    public static boolean isFrontal(double lookX, double lookZ, double toSourceX, double toSourceZ) {
        double a = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double b = Math.sqrt(toSourceX * toSourceX + toSourceZ * toSourceZ);
        if (a < 1e-6 || b < 1e-6) return false;
        return (lookX * toSourceX + lookZ * toSourceZ) / (a * b) >= FRONTAL_COS;
    }

    public static float helmetShieldFactor(boolean benderHelmet, boolean sneaking, boolean fire, boolean frontal) {
        return benderHelmet && sneaking && fire && frontal ? HELMET_SHIELD_FACTOR : 1f;
    }

    public static Counter kyoshiCounter(int piecesWorn, boolean melee, boolean frontal) {
        return piecesWorn >= KYOSHI_MIN_PIECES && melee && frontal
                ? new Counter(KYOSHI_TAKEN_FACTOR, KYOSHI_REFLECT_FRACTION) : NO_COUNTER;
    }

    public static float formationFactor(int raisedShieldsInRange, boolean projectile) {
        return projectile && raisedShieldsInRange >= FORMATION_MIN_SHIELDS ? FORMATION_FACTOR : 1f;
    }

    public static double hookSwordReachBonus(boolean mainHook, boolean offHook) {
        return mainHook && offHook ? HOOK_SWORD_REACH_BONUS : 0.0;
    }
}
```

Run the test again. Expected: PASS, 5 tests.
Prove it can fail: change `>= FRONTAL_COS` to `> -1.0`, see `frontalMeansWithinSixtyDegreesOfTheLook` red, restore, green. Report it.

- [ ] **Step 3: Implement `EarthArmorEffects`**

`src/main/java/com/avatarbending/world/earth/EarthArmorEffects.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.registry.EarthArmorMaterials;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Earth spec 5 set effects that need no NPC. Server side only; maths in EarthEquipmentRules.
 * LivingHurtEvent fires before armour absorption (Forge's actuallyHurt hook), so the Kyoshi
 * reflection returns a share of the blow as dealt, not as absorbed.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthArmorEffects {
    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private EarthArmorEffects() {}

    @Nullable
    private static EarthArmorMaterials material(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem armor && armor.getMaterial() instanceof EarthArmorMaterials m ? m : null;
    }

    /** Si Wong head wraps and goggles keep out sand: Plan 3B's Dust Cloud skips blinding this player. */
    public static boolean immuneToDustBlind(Player player) {
        return material(player.getItemBySlot(EquipmentSlot.HEAD)) == EarthArmorMaterials.SI_WONG_SANDBENDER;
    }

    public static boolean wearsBenderHelmet(LivingEntity entity) {
        EarthArmorMaterials m = material(entity.getItemBySlot(EquipmentSlot.HEAD));
        return m != null && m.benderHelmet();
    }

    public static int kyoshiPieces(LivingEntity entity) {
        int n = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (material(entity.getItemBySlot(slot)) == EarthArmorMaterials.KYOSHI_WARRIOR) n++;
        }
        return n;
    }

    static boolean frontal(LivingEntity victim, @Nullable Vec3 source) {
        if (source == null) return false;
        Vec3 look = victim.getViewVector(1f);
        return EarthEquipmentRules.isFrontal(look.x, look.z, source.x - victim.getX(), source.z - victim.getZ());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player victim) || victim.level().isClientSide) return;
        DamageSource source = event.getSource();
        boolean front = frontal(victim, source.getSourcePosition());
        float original = event.getAmount();

        float factor = EarthEquipmentRules.helmetShieldFactor(wearsBenderHelmet(victim),
                victim.isShiftKeyDown(), source.is(DamageTypeTags.IS_FIRE), front);

        Entity direct = source.getDirectEntity();
        boolean melee = direct instanceof LivingEntity && direct == source.getEntity()
                && !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypes.THORNS);
        EarthEquipmentRules.Counter counter = EarthEquipmentRules.kyoshiCounter(kyoshiPieces(victim), melee, front);
        factor *= counter.takenFactor();

        if (factor != 1f) event.setAmount(original * factor);
        if (counter.reflectFraction() > 0f && direct instanceof LivingEntity attacker) {
            attacker.hurt(victim.damageSources().thorns(victim), original * counter.reflectFraction());
        }
    }
}
```

- [ ] **Step 4: GameTests that drive real damage**

Append to `EarthArmorGameTests` (add imports `com.avatarbending.world.earth.EarthArmorEffects`, `net.minecraft.core.BlockPos`, `net.minecraft.core.registries.Registries`, `net.minecraft.server.level.ServerPlayer`, `net.minecraft.world.damagesource.DamageSource`, `net.minecraft.world.damagesource.DamageTypes`, `net.minecraft.world.entity.EntityType`, `net.minecraft.world.entity.EquipmentSlot`, `net.minecraft.world.entity.monster.Zombie`, `net.minecraft.world.item.ItemStack`, `net.minecraft.world.level.block.Blocks`, `net.minecraft.world.phys.Vec3`):

```java
    private static DamageSource fireFrom(GameTestHelper helper, Vec3 from) {
        var holder = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.IN_FIRE);
        // A positioned source with no causing entity: in_fire never scales with difficulty then.
        return new DamageSource(holder, from);
    }

    private static float damageTaken(ServerPlayer player, DamageSource source, float amount) {
        float before = player.getHealth();
        player.hurt(source, amount);
        return before - player.getHealth();
    }

    @GameTest(template = "empty")
    public static void raisedBenderHelmetBlocksFrontalFire(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer raised = EarthEquipmentTestSupport.detached(helper, 3.5, 1, 2.5, 0f, 0f);
        ServerPlayer open = EarthEquipmentTestSupport.detached(helper, 11.5, 1, 2.5, 0f, 0f);
        raised.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        open.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        raised.setShiftKeyDown(true);   // the "raise helmet" pose

        float shielded = damageTaken(raised, fireFrom(helper, raised.position().add(0, 1.5, 3)), 10f);
        float unshielded = damageTaken(open, fireFrom(helper, open.position().add(0, 1.5, 3)), 10f);

        helper.assertTrue(shielded > 0f, "some fire still gets through");
        helper.assertTrue(shielded < unshielded * 0.7f,
                "a raised bender helmet must cut frontal fire (" + shielded + " vs " + unshielded + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void raisedHelmetDoesNothingAgainstFireFromBehind(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer raised = EarthEquipmentTestSupport.detached(helper, 3.5, 1, 6.5, 0f, 0f);
        ServerPlayer open = EarthEquipmentTestSupport.detached(helper, 11.5, 1, 6.5, 0f, 0f);
        raised.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        open.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        raised.setShiftKeyDown(true);

        float behindRaised = damageTaken(raised, fireFrom(helper, raised.position().add(0, 1.5, -3)), 10f);
        float behindOpen = damageTaken(open, fireFrom(helper, open.position().add(0, 1.5, -3)), 10f);

        helper.assertTrue(Math.abs(behindRaised - behindOpen) < 0.001f,
                "the helmet only shields the front (" + behindRaised + " vs " + behindOpen + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void kyoshiWarriorTurnsAFrontalBlowBack(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer facing = EarthEquipmentTestSupport.detached(helper, 2.5, 1, 2.5, 0f, 0f);
        ServerPlayer turned = EarthEquipmentTestSupport.detached(helper, 11.5, 1, 6.5, 0f, 0f);
        for (ServerPlayer p : new ServerPlayer[]{facing, turned}) {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.KYOSHI_WARRIOR_HELMET.get()));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(EarthItems.KYOSHI_WARRIOR_CHESTPLATE.get()));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(EarthItems.KYOSHI_WARRIOR_LEGGINGS.get()));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(EarthItems.KYOSHI_WARRIOR_BOOTS.get()));
        }
        Zombie ahead = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        Zombie behind = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(11, 1, 4));

        float frontTaken = damageTaken(facing, facing.damageSources().mobAttack(ahead), 8f);
        float backTaken = damageTaken(turned, turned.damageSources().mobAttack(behind), 8f);

        helper.assertTrue(frontTaken < backTaken,
                "a frontal blow is turned (" + frontTaken + " vs " + backTaken + ")");
        helper.assertTrue(ahead.getHealth() < ahead.getMaxHealth(), "the frontal attacker takes its own force back");
        helper.assertTrue(behind.getHealth() == behind.getMaxHealth(), "an attacker from behind is not countered");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sandbenderGogglesGrantDustImmunity(GameTestHelper helper) {
        ServerPlayer player = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        helper.assertFalse(EarthArmorEffects.immuneToDustBlind(player), "bare head is not immune");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.SI_WONG_SANDBENDER_HELMET.get()));
        helper.assertTrue(EarthArmorEffects.immuneToDustBlind(player), "head wrap and goggles keep out sand");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        helper.assertFalse(EarthArmorEffects.immuneToDustBlind(player), "only the sandbender headgear");
        helper.succeed();
    }
```

- [ ] **Step 5: Run everything**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` then `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL; `All N required tests passed :)` with N = previous + 4.
Prove each can fail: (a) comment out `if (factor != 1f) event.setAmount(original * factor);` → `raisedBenderHelmetBlocksFrontalFire` and `kyoshiWarriorTurnsAFrontalBlowBack` go red; (b) replace `front` with `true` in the helmet call → `raisedHelmetDoesNothingAgainstFireFromBehind` goes red. Restore, green. Report both.

- [ ] **Step 6: Commit**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/core/earth/EarthEquipmentRules.java \
        src/main/java/com/avatarbending/world/earth/EarthArmorEffects.java \
        src/main/java/com/avatarbending/gametest/earth/EarthArmorGameTests.java \
        src/test/java/com/avatarbending/core/earth/EarthEquipmentRulesTest.java
git commit -F - <<'EOF'
feat(earth): armor set effects - raised helmet fire shield, Kyoshi counter, sand goggles

Exposes EarthArmorEffects.immuneToDustBlind(Player) for Plan 3B's Dust Cloud.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---
### Task 4: Melee weapons and real reach

Earth spec 6: dual war hammers (Gow; with hammers equipped Earthquake Stomp becomes a hammer strike and gains reach — the stomp variant is Plan 3B's, this task supplies `EarthItems.WAR_HAMMER` and its reach), hammer and chain (a sledgehammer on an iron chain as a medium-distance weapon), meteor hammer (Kori Morishita; two weights on a rope or chain), kama (a sickle-type farming implement doubling as a weapon), the Earth Army axe, spear and polearm, the dadao (single-edged chopping sword), hook swords (Jet; the ends hook together to double reach) and the Kyoshi Warriors' katana.

**Reach is real in 47.4.23 (verified):** `ForgeMod.ENTITY_REACH` (`forge:entity_reach`, default 3.0, `setSyncable(true)`) is on every player (`Player.createAttributes` patch), the server validates attacks with `IForgePlayer.canReach/isCloseEnough(entity, padding)` reading it, and the client pick uses it. So a main-hand attribute modifier on `ENTITY_REACH` is genuine extended reach — 1E's "no reach attribute in 1.20.1" deviation does not apply to Forge 47.

**Rulings baked into this task:**
- Ruling: registry ids `earth_kingdom_dadao`, `earth_army_spear`, `earth_army_axe`, `kyoshi_katana` — 1E registers `dadao` and `spear` in the same namespace; a duplicate id crashes registry freeze after merge — cost if wrong: none.
- Ruling: "dual war hammers" ships as one `war_hammer` item carried in pairs; vanilla has no off-hand attack, so there is no dual-wield mechanic — cost if wrong: an off-hand swing mechanic later.
- Ruling: hook swords are one `hook_sword` item; holding one in each hand counts as hooked together and grants +1.5 blocks of entity reach (the spec's "double reach": a sword length of about 1.5 blocks, doubled) through a transient modifier maintained each server tick — cost if wrong: one constant.
- Ruling: the kama is a real `HoeItem` (tills soil) with a weapon's damage — canon calls it a farming implement first — cost if wrong: none.

**Files:**
- Create: `src/main/java/com/avatarbending/item/earth/EarthMeleeWeaponItem.java`
- Create: `src/main/java/com/avatarbending/item/earth/HookSwordItem.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthWeaponEvents.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java` (append 10 fields)
- Create: `build_scripts/earth/generate_earth_weapon_textures.py`
- Create (generated): 10 icons in `textures/item/`, 10 models in `models/item/`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append)
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthWeaponGameTests.java`

**Interfaces:**
- Consumes: `EarthEquipmentRules.hookSwordReachBonus`, `ForgeMod.ENTITY_REACH`.
- Produces: `EarthMeleeWeaponItem(Tier, float attackDamage, float attackSpeed, double reachBonus, Item.Properties)` with `double reachBonus()`; `HookSwordItem extends EarthMeleeWeaponItem`; `EarthWeaponEvents.HOOKED_UUID`, `static void updateHookSwordReach(Player)`; `EarthItems.WAR_HAMMER, HAMMER_AND_CHAIN, METEOR_HAMMER, KAMA, EARTH_ARMY_AXE, EARTH_ARMY_SPEAR, EARTH_ARMY_POLEARM, EARTH_KINGDOM_DADAO, HOOK_SWORD, KYOSHI_KATANA` (`RegistryObject<Item>`).

- [ ] **Step 1: `EarthMeleeWeaponItem` and `HookSwordItem`**

`src/main/java/com/avatarbending/item/earth/EarthMeleeWeaponItem.java`:

```java
package com.avatarbending.item.earth;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

/**
 * Earth Kingdom melee weapons (earth spec 6) whose profile fits neither SwordItem nor AxeItem:
 * damage and speed are set directly, and long weapons add real entity reach through Forge's
 * {@code forge:entity_reach} attribute. The modifier map is built on first use, not in the
 * constructor, because items register before the attribute RegistryObject is guaranteed bound.
 */
public class EarthMeleeWeaponItem extends TieredItem {
    public static final UUID REACH_UUID = UUID.fromString("5f2d4a8e-3b1c-4e6f-9a7d-2c8b1e0f4a31");

    private final float attackDamage;
    private final float attackSpeed;
    private final double reachBonus;
    private Multimap<Attribute, AttributeModifier> mainHand;

    public EarthMeleeWeaponItem(Tier tier, float attackDamage, float attackSpeed, double reachBonus, Properties properties) {
        super(tier, properties);
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeed;
        this.reachBonus = reachBonus;
    }

    public double reachBonus() {
        return reachBonus;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        if (mainHand == null) {
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                    attackDamage + getTier().getAttackDamageBonus(), AttributeModifier.Operation.ADDITION));
            b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                    attackSpeed, AttributeModifier.Operation.ADDITION));
            if (reachBonus != 0.0) {
                b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_UUID, "Weapon reach",
                        reachBonus, AttributeModifier.Operation.ADDITION));
            }
            mainHand = b.build();
        }
        return mainHand;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }
}
```

`src/main/java/com/avatarbending/item/earth/HookSwordItem.java`:

```java
package com.avatarbending.item.earth;

import net.minecraft.world.item.Tier;

/** Jet's hook swords (earth spec 6): three weapons in one; two held together hook end to end
 *  for reach (EarthWeaponEvents). */
public class HookSwordItem extends EarthMeleeWeaponItem {
    public HookSwordItem(Tier tier, float attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, 0.0, properties);
    }
}
```

- [ ] **Step 2: `EarthWeaponEvents` — paired hook-sword reach**

`src/main/java/com/avatarbending/world/earth/EarthWeaponEvents.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.item.earth.HookSwordItem;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Hook swords hooked together (one in each hand) extend entity reach; server-authoritative,
 *  and the attribute is syncable so the client pick follows. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthWeaponEvents {
    public static final UUID HOOKED_UUID = UUID.fromString("0b7e5c2d-8a4f-4d19-b6e3-7f1a2c9d5e84");

    private EarthWeaponEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        updateHookSwordReach(event.player);
    }

    public static void updateHookSwordReach(Player player) {
        AttributeInstance reach = player.getAttribute(ForgeMod.ENTITY_REACH.get());
        if (reach == null) return;
        double bonus = EarthEquipmentRules.hookSwordReachBonus(
                player.getMainHandItem().getItem() instanceof HookSwordItem,
                player.getOffhandItem().getItem() instanceof HookSwordItem);
        AttributeModifier current = reach.getModifier(HOOKED_UUID);
        if (bonus > 0.0 && current == null) {
            reach.addTransientModifier(new AttributeModifier(HOOKED_UUID, "Hooked hook swords", bonus,
                    AttributeModifier.Operation.ADDITION));
        } else if (bonus <= 0.0 && current != null) {
            reach.removeModifier(HOOKED_UUID);
        }
    }
}
```

- [ ] **Step 3: Register the weapons**

Append to `EarthItems` (imports `com.avatarbending.item.earth.EarthMeleeWeaponItem`, `com.avatarbending.item.earth.HookSwordItem`, `net.minecraft.world.item.AxeItem`, `net.minecraft.world.item.HoeItem`, `net.minecraft.world.item.SwordItem`, `net.minecraft.world.item.Tiers`):

```java
    // ---------------------------------------------------------------------------------------
    // Plan 3D Task 4 — melee weapons (earth spec 6). Reach via forge:entity_reach.
    // ---------------------------------------------------------------------------------------
    /** Gow's war hammer, carried in pairs; Plan 3B keys the Earthquake Stomp hammer variant off it. */
    public static final RegistryObject<Item> WAR_HAMMER = ITEMS.register("war_hammer",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 7.0f, -3.2f, 0.5, new Item.Properties()));
    /** A sledgehammer connected to an iron chain: a medium-distance weapon. */
    public static final RegistryObject<Item> HAMMER_AND_CHAIN = ITEMS.register("hammer_and_chain",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 8.0f, -3.4f, 2.0, new Item.Properties()));
    /** Kori Morishita's meteor hammer: two weights on a rope or chain, easily concealed. */
    public static final RegistryObject<Item> METEOR_HAMMER = ITEMS.register("meteor_hammer",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 5.0f, -2.8f, 2.5, new Item.Properties()));
    /** Sickle-type farming implement doubling as a weapon. */
    public static final RegistryObject<Item> KAMA = ITEMS.register("kama",
            () -> new HoeItem(Tiers.IRON, 1, -1.0f, new Item.Properties()));
    public static final RegistryObject<Item> EARTH_ARMY_AXE = ITEMS.register("earth_army_axe",
            () -> new AxeItem(Tiers.IRON, 6.0f, -3.1f, new Item.Properties()));
    public static final RegistryObject<Item> EARTH_ARMY_SPEAR = ITEMS.register("earth_army_spear",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 5.0f, -2.6f, 1.0, new Item.Properties()));
    public static final RegistryObject<Item> EARTH_ARMY_POLEARM = ITEMS.register("earth_army_polearm",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 7.0f, -3.0f, 1.5, new Item.Properties()));
    /** Dadao: single-edged chopping sword. */
    public static final RegistryObject<Item> EARTH_KINGDOM_DADAO = ITEMS.register("earth_kingdom_dadao",
            () -> new EarthMeleeWeaponItem(Tiers.IRON, 7.0f, -2.9f, 0.0, new Item.Properties()));
    /** Jet's hook swords: one item per sword; two held together hook for reach. */
    public static final RegistryObject<Item> HOOK_SWORD = ITEMS.register("hook_sword",
            () -> new HookSwordItem(Tiers.IRON, 4.0f, -2.2f, new Item.Properties()));
    /** Kyoshi Warrior sidearm. */
    public static final RegistryObject<Item> KYOSHI_KATANA = ITEMS.register("kyoshi_katana",
            () -> new SwordItem(Tiers.IRON, 3, -2.2f, new Item.Properties()));
```

- [ ] **Step 4: Weapon icons**

`build_scripts/earth/generate_earth_weapon_textures.py`:

```python
"""Icons + handheld item models for Plan 3D's melee weapons (earth spec 6).

    python build_scripts/earth/generate_earth_weapon_textures.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import TEX_ITEM, fill_rect, item_model, new, put, save  # noqa: E402

STEEL, STEEL_DARK = (196, 198, 204), (116, 118, 126)
HAFT, HAFT_DARK = (112, 78, 44), (78, 52, 28)
CHAIN = (150, 150, 158)
GREEN, GOLD = (70, 120, 72), (210, 172, 62)


def diagonal(img, x0, y0, x1, y1, rgb, width=1):
    steps = max(abs(x1 - x0), abs(y1 - y0))
    for i in range(steps + 1):
        x = round(x0 + (x1 - x0) * i / steps)
        y = round(y0 + (y1 - y0) * i / steps)
        for w in range(width):
            put(img, x + w, y, rgb)


def war_hammer():
    img = new(16, 16)
    diagonal(img, 2, 14, 10, 6, HAFT, 2)
    fill_rect(img, 8, 1, 15, 7, STEEL, 1)
    fill_rect(img, 8, 1, 15, 2, STEEL_DARK, 2, 4)
    return img


def hammer_and_chain():
    img = new(16, 16)
    for i in range(0, 10, 2):
        put(img, 1 + i, 14 - i, CHAIN)
        put(img, 2 + i, 14 - i, STEEL_DARK)
    fill_rect(img, 10, 2, 15, 7, STEEL, 3)
    diagonal(img, 9, 6, 11, 4, HAFT, 1)
    return img


def meteor_hammer():
    img = new(16, 16)
    for i in range(12):
        put(img, 2 + i, 8 + (1 if i % 4 < 2 else 0), HAFT_DARK)
    fill_rect(img, 0, 6, 4, 11, STEEL_DARK, 4)
    fill_rect(img, 12, 6, 16, 11, STEEL_DARK, 5)
    return img


def kama():
    img = new(16, 16)
    diagonal(img, 3, 15, 9, 7, HAFT, 2)
    for i, (x, y) in enumerate([(9, 7), (10, 5), (11, 4), (12, 4), (13, 5), (14, 6)]):
        put(img, x, y, STEEL if i % 2 == 0 else STEEL_DARK)
    return img


def axe():
    img = new(16, 16)
    diagonal(img, 3, 15, 11, 3, HAFT, 2)
    fill_rect(img, 9, 1, 15, 8, STEEL, 6)
    fill_rect(img, 9, 1, 10, 8, STEEL_DARK, 7, 4)
    return img


def spear():
    img = new(16, 16)
    diagonal(img, 1, 15, 12, 4, HAFT, 1)
    fill_rect(img, 12, 1, 15, 5, STEEL, 8)
    put(img, 11, 5, GREEN)
    put(img, 10, 6, GREEN)
    return img


def polearm():
    img = new(16, 16)
    diagonal(img, 1, 15, 11, 5, HAFT, 1)
    fill_rect(img, 10, 1, 15, 6, STEEL, 9)
    fill_rect(img, 13, 0, 15, 3, STEEL_DARK, 10, 4)
    return img


def dadao():
    img = new(16, 16)
    diagonal(img, 4, 12, 13, 2, STEEL, 2)
    diagonal(img, 5, 12, 14, 3, STEEL_DARK, 1)
    fill_rect(img, 2, 12, 5, 15, HAFT, 11)
    fill_rect(img, 3, 11, 6, 12, GOLD, 12, 4)
    return img


def hook_sword():
    img = new(16, 16)
    diagonal(img, 4, 13, 10, 3, STEEL, 1)
    for x, y in [(10, 3), (11, 2), (12, 2), (13, 3), (13, 4)]:
        put(img, x, y, STEEL)
    fill_rect(img, 2, 12, 6, 13, GOLD, 13, 4)      # crescent guard
    fill_rect(img, 3, 13, 5, 16, HAFT, 14)
    return img


def katana():
    img = new(16, 16)
    diagonal(img, 5, 11, 14, 1, STEEL, 1)
    diagonal(img, 4, 11, 13, 1, STEEL_DARK, 1)
    fill_rect(img, 3, 11, 6, 12, GOLD, 15, 4)
    diagonal(img, 1, 15, 4, 12, (40, 60, 44), 2)
    return img


WEAPONS = {'war_hammer': war_hammer, 'hammer_and_chain': hammer_and_chain, 'meteor_hammer': meteor_hammer,
           'kama': kama, 'earth_army_axe': axe, 'earth_army_spear': spear, 'earth_army_polearm': polearm,
           'earth_kingdom_dadao': dadao, 'hook_sword': hook_sword, 'kyoshi_katana': katana}


def main():
    for name, draw in WEAPONS.items():
        save(draw(), TEX_ITEM, name + '.png')
        item_model(name, parent='minecraft:item/handheld')
    print('wrote %d weapon icons' % len(WEAPONS))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_earth_weapon_textures.py` → `wrote 10 weapon icons`.

- [ ] **Step 5: Lang**

Append to `en_us.json`:

```json
  "item.avatarbending.war_hammer": "War Hammer",
  "item.avatarbending.hammer_and_chain": "Hammer and Chain",
  "item.avatarbending.meteor_hammer": "Meteor Hammer",
  "item.avatarbending.kama": "Kama",
  "item.avatarbending.earth_army_axe": "Earth Army Axe",
  "item.avatarbending.earth_army_spear": "Earth Army Spear",
  "item.avatarbending.earth_army_polearm": "Earth Army Polearm",
  "item.avatarbending.earth_kingdom_dadao": "Dadao",
  "item.avatarbending.hook_sword": "Hook Sword",
  "item.avatarbending.kyoshi_katana": "Kyoshi Warrior Katana"
```

- [ ] **Step 6: GameTests — reach is real, pairing matters, the kama farms**

`src/main/java/com/avatarbending/gametest/earth/EarthWeaponGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthWeaponEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWeaponGameTests {
    private EarthWeaponGameTests() {}

    private static double reachOf(RegistryObject<Item> item) {
        double sum = 0;
        for (AttributeModifier m : new ItemStack(item.get()).getAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(ForgeMod.ENTITY_REACH.get())) {
            sum += m.getAmount();
        }
        return sum;
    }

    @GameTest(template = "empty")
    public static void longWeaponsCarryRealEntityReach(GameTestHelper helper) {
        Map<RegistryObject<Item>, Double> expected = Map.of(
                EarthItems.WAR_HAMMER, 0.5, EarthItems.HAMMER_AND_CHAIN, 2.0, EarthItems.METEOR_HAMMER, 2.5,
                EarthItems.EARTH_ARMY_SPEAR, 1.0, EarthItems.EARTH_ARMY_POLEARM, 1.5, EarthItems.EARTH_KINGDOM_DADAO, 0.0);
        for (Map.Entry<RegistryObject<Item>, Double> e : expected.entrySet()) {
            double reach = reachOf(e.getKey());
            helper.assertTrue(Math.abs(reach - e.getValue()) < 1e-9,
                    e.getKey().getId() + " reach " + reach + " != " + e.getValue());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hookSwordsExtendReachOnlyWhenHookedTogether(GameTestHelper helper) {
        ServerPlayer player = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        double base = player.getAttributeValue(ForgeMod.ENTITY_REACH.get());

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.HOOK_SWORD.get()));
        EarthWeaponEvents.updateHookSwordReach(player);
        helper.assertTrue(player.getAttributeValue(ForgeMod.ENTITY_REACH.get()) == base,
                "one hook sword alone does not extend reach");

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(EarthItems.HOOK_SWORD.get()));
        EarthWeaponEvents.updateHookSwordReach(player);
        helper.assertTrue(Math.abs(player.getAttributeValue(ForgeMod.ENTITY_REACH.get())
                        - (base + EarthEquipmentRules.HOOK_SWORD_REACH_BONUS)) < 1e-9,
                "hooked together, the pair doubles its reach");

        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        EarthWeaponEvents.updateHookSwordReach(player);
        helper.assertTrue(player.getAttributeValue(ForgeMod.ENTITY_REACH.get()) == base,
                "unhooking removes the bonus again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void kamaTillsSoil(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(4, 1, 4, Blocks.DIRT);
        ServerPlayer player = EarthEquipmentTestSupport.detached(helper, 4.5, 2, 2.5, 0f, 45f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.KAMA.get()));
        BlockPos dirt = helper.absolutePos(new BlockPos(4, 1, 4));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(dirt).add(0, 0.5, 0), Direction.UP, dirt, false);
        EarthItems.KAMA.get().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 4)).is(Blocks.FARMLAND),
                "the kama is a sickle-type farming implement first");
        helper.succeed();
    }
}
```

- [ ] **Step 7: Run and commit**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All N required tests passed :)`, N = previous + 3.
Prove it can fail: return `0.0` from `EarthEquipmentRules.hookSwordReachBonus` → `hookSwordsExtendReachOnlyWhenHookedTogether` red; delete the `if (reachBonus != 0.0)` block → `longWeaponsCarryRealEntityReach` red. Restore both, green. Report.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/item/earth/EarthMeleeWeaponItem.java \
        src/main/java/com/avatarbending/item/earth/HookSwordItem.java \
        src/main/java/com/avatarbending/world/earth/EarthWeaponEvents.java \
        src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/gametest/earth/EarthWeaponGameTests.java \
        build_scripts/earth/generate_earth_weapon_textures.py \
        src/main/resources/assets/avatarbending/textures/item \
        src/main/resources/assets/avatarbending/models/item \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): add Earth Kingdom melee weapons with real forge:entity_reach

War hammer, hammer and chain, meteor hammer, kama (a real hoe), axe, spear, polearm, dadao,
hook swords (paired reach) and the Kyoshi katana.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

### Task 5: Thrown and defensive kit — war fans, surveyors' chains, wrist shields

Earth spec 6: **metal war fans** (Kyoshi's fans, the Kyoshi Warriors' main weapon, thrown and returned); **surveyors' chains** (Dai Li binding weapon thrown from the sleeves, used specifically to inhibit other earthbenders' bending); **retractable wrist shields** (Kyoshi Warrior gear that combine edge to edge to shield the whole unit — a genuine multiplayer formation bonus).

**Rulings baked into this task:**
- Ruling: the war fan is a melee `SwordItem` whose use throws it; the thrown fan flies 12 ticks, turns back through blocks toward the thrower's eyes and returns to the inventory within 1.5 blocks; it drops as an item if the thrower is gone or after 100 ticks — cost if wrong: timings.
- Ruling: surveyors' chains bind any player they hit (not only earthbenders) for `INHIBIT_TICKS = 100` (5 s) plus Slowness II; the chains drop as an item where they land; Plan 3B's cast hook calls `SurveyorsChains.inhibited(ServerPlayer)` — cost if wrong: one constant, and 3B chooses which elements respect it.
- Ruling: a wrist shield is "raised" while it is the item in use (no 5-tick vanilla delay); any player within 1.6 blocks horizontally of two or more raised wrist shields (their own included) takes half damage from projectiles — the formation shields the whole unit, not only the frontal arc that vanilla blocking already covers — cost if wrong: formation tuning.

**Files:**
- Create: `src/main/java/com/avatarbending/registry/EarthEntities.java` (if Plan 3A/3C already created it, append the two fields only and skip the `AvatarBending` hook)
- Create: `src/main/java/com/avatarbending/entity/earth/MetalWarFanEntity.java`
- Create: `src/main/java/com/avatarbending/entity/earth/SurveyorsChainsEntity.java`
- Create: `src/main/java/com/avatarbending/item/earth/MetalWarFanItem.java`
- Create: `src/main/java/com/avatarbending/item/earth/SurveyorsChainsItem.java`
- Create: `src/main/java/com/avatarbending/item/earth/WristShieldItem.java`
- Create: `src/main/java/com/avatarbending/world/earth/SurveyorsChains.java`
- Create: `src/main/java/com/avatarbending/world/earth/WristShieldFormation.java`
- Create: `src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java` (append 3 fields)
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (+1 line: `EarthEntities.ENTITIES.register(modBus)`)
- Create: `build_scripts/earth/generate_earth_kit_textures.py`
- Modify: `en_us.json` (append)
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthThrownKitGameTests.java`

**Interfaces:**
- Consumes: `EarthSounds.WAR_FAN_THROW/WAR_FAN_CATCH/CHAINS_THROW/CHAINS_BIND/WRIST_SHIELD_LOCK`, `EarthEquipmentRules.formationFactor`, `FORMATION_RADIUS`.
- Produces: `EarthEntities.ENTITIES`, `METAL_WAR_FAN`, `SURVEYORS_CHAINS` (`RegistryObject<EntityType<...>>`); `EarthItems.METAL_WAR_FAN, SURVEYORS_CHAINS, WRIST_SHIELD`; `SurveyorsChains.UNTIL_KEY`, `INHIBIT_TICKS = 100`, `static void bind(ServerPlayer)`, `static boolean inhibited(ServerPlayer)`, `static long remainingTicks(ServerPlayer)`; `SurveyorsChainsEntity.bind(Entity)`; `MetalWarFanEntity.isReturning()`; `WristShieldFormation.shieldRaised(Player)`, `raisedShieldsNear(Player, List<? extends Player>)`, `formationFactor(Player, List<? extends Player>, boolean projectile)`.

- [ ] **Step 1: `EarthEntities`**

`src/main/java/com/avatarbending/registry/EarthEntities.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.MetalWarFanEntity;
import com.avatarbending.entity.earth.SurveyorsChainsEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Earth entity types (interfaces.md). Plan 3B appends its construct types here. */
public final class EarthEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<EntityType<MetalWarFanEntity>> METAL_WAR_FAN = ENTITIES.register("metal_war_fan",
            () -> EntityType.Builder.<MetalWarFanEntity>of(MetalWarFanEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(2).build("avatarbending:metal_war_fan"));

    public static final RegistryObject<EntityType<SurveyorsChainsEntity>> SURVEYORS_CHAINS = ENTITIES.register("surveyors_chains",
            () -> EntityType.Builder.<SurveyorsChainsEntity>of(SurveyorsChainsEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(4).updateInterval(10).build("avatarbending:surveyors_chains"));

    private EarthEntities() {}
}
```

In `AvatarBending`'s constructor append (shared-file touch #2):

```java
        com.avatarbending.registry.EarthEntities.ENTITIES.register(modBus);
```

- [ ] **Step 2: The war fan**

`src/main/java/com/avatarbending/entity/earth/MetalWarFanEntity.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Kyoshi's metal war fan, thrown and returned (earth spec 6). Server-authoritative flight. */
public class MetalWarFanEntity extends ThrowableItemProjectile {
    public static final int OUTBOUND_TICKS = 12;
    public static final int MAX_LIFE_TICKS = 100;
    public static final float DAMAGE = 6.0f;
    public static final double RETURN_SPEED = 1.2;
    public static final double CATCH_DISTANCE = 1.5;

    private boolean returning;
    private int life;

    public MetalWarFanEntity(EntityType<? extends MetalWarFanEntity> type, Level level) {
        super(type, level);
    }

    public MetalWarFanEntity(Level level, LivingEntity thrower) {
        super(EarthEntities.METAL_WAR_FAN.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return EarthItems.METAL_WAR_FAN.get();
    }

    @Override
    protected float getGravity() {
        return 0f;
    }

    public boolean isReturning() {
        return returning;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity != getOwner() && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), DAMAGE);
        returning = true;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        returning = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        life++;
        if (life >= OUTBOUND_TICKS) returning = true;
        Entity owner = getOwner();
        if (life >= MAX_LIFE_TICKS || owner == null || !owner.isAlive()) {
            spawnAtLocation(getItem().copy());
            discard();
            return;
        }
        if (returning) {
            noPhysics = true;
            Vec3 toOwner = owner.getEyePosition().subtract(position());
            if (toOwner.length() <= CATCH_DISTANCE) {
                catchBy(owner);
                return;
            }
            setDeltaMovement(toOwner.normalize().scale(RETURN_SPEED));
        }
    }

    private void catchBy(Entity owner) {
        if (owner instanceof Player player) {
            if (!player.getAbilities().instabuild && !player.getInventory().add(getItem().copy())) {
                player.drop(getItem().copy(), false);
            }
            level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    EarthSounds.WAR_FAN_CATCH.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        } else {
            spawnAtLocation(getItem().copy());
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Returning", returning);
        tag.putInt("Life", life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        returning = tag.getBoolean("Returning");
        life = tag.getInt("Life");
    }
}
```

`src/main/java/com/avatarbending/item/earth/MetalWarFanItem.java`:

```java
package com.avatarbending.item.earth;

import com.avatarbending.entity.earth.MetalWarFanEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;

/** Kyoshi's metal war fan: a melee weapon; use throws it and it returns (earth spec 6). */
public class MetalWarFanItem extends SwordItem {
    public MetalWarFanItem(Tier tier, int attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                EarthSounds.WAR_FAN_THROW.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        if (!level.isClientSide) {
            MetalWarFanEntity fan = new MetalWarFanEntity(level, player);
            fan.setItem(stack.copyWithCount(1));
            fan.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 1.6f, 0.5f);
            level.addFreshEntity(fan);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
```

- [ ] **Step 3: Surveyors' chains**

`src/main/java/com/avatarbending/world/earth/SurveyorsChains.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.server.level.ServerPlayer;

/**
 * Dai Li surveyors' chains inhibit a bound bender's bending (earth spec 6). Plan 3B's cast hook
 * calls {@link #inhibited(ServerPlayer)} and refuses the cast while it is true. The binding is a
 * game-time deadline in the player's Forge persistent data.
 */
public final class SurveyorsChains {
    public static final String UNTIL_KEY = "avatarbending_surveyors_chains_until";
    public static final int INHIBIT_TICKS = 100;

    private SurveyorsChains() {}

    public static void bind(ServerPlayer player) {
        player.getPersistentData().putLong(UNTIL_KEY, player.level().getGameTime() + INHIBIT_TICKS);
    }

    public static boolean inhibited(ServerPlayer player) {
        return remainingTicks(player) > 0;
    }

    public static long remainingTicks(ServerPlayer player) {
        return Math.max(0L, player.getPersistentData().getLong(UNTIL_KEY) - player.level().getGameTime());
    }
}
```

`src/main/java/com/avatarbending/entity/earth/SurveyorsChainsEntity.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.SurveyorsChains;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Dai Li surveyors' chains thrown from the sleeves (earth spec 6, spec 7). */
public class SurveyorsChainsEntity extends ThrowableItemProjectile {
    public static final float DAMAGE = 2.0f;
    public static final int SLOW_TICKS = 100;

    public SurveyorsChainsEntity(EntityType<? extends SurveyorsChainsEntity> type, Level level) {
        super(type, level);
    }

    public SurveyorsChainsEntity(Level level, LivingEntity thrower) {
        super(EarthEntities.SURVEYORS_CHAINS.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return EarthItems.SURVEYORS_CHAINS.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        bind(hit.getEntity());
    }

    /** Wraps the target: a light blow, Slowness II, and for a player a bending inhibition. */
    public void bind(Entity target) {
        if (!(target instanceof LivingEntity living)) return;
        living.hurt(damageSources().thrown(this, getOwner()), DAMAGE);
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 1));
        if (living instanceof ServerPlayer player) SurveyorsChains.bind(player);
        level().playSound(null, getX(), getY(), getZ(), EarthSounds.CHAINS_BIND.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            spawnAtLocation(getItem().copy());
            discard();
        }
    }
}
```

`src/main/java/com/avatarbending/item/earth/SurveyorsChainsItem.java`:

```java
package com.avatarbending.item.earth;

import com.avatarbending.entity.earth.SurveyorsChainsEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Throws the chains; Dai Li kit (P-4: looted until the Dai Li exist). */
public class SurveyorsChainsItem extends Item {
    public SurveyorsChainsItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    EarthSounds.CHAINS_THROW.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
            SurveyorsChainsEntity chains = new SurveyorsChainsEntity(level, player);
            chains.setItem(stack.copyWithCount(1));
            chains.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 1.5f, 1.0f);
            level.addFreshEntity(chains);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
```

- [ ] **Step 4: Wrist shields and the formation**

`src/main/java/com/avatarbending/item/earth/WristShieldItem.java`:

```java
package com.avatarbending.item.earth;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

/**
 * Kyoshi Warrior retractable wrist shield (earth spec 6). A ShieldItem, so vanilla blocking works:
 * Forge's LivingEntity#isBlocking patch asks canPerformAction(SHIELD_BLOCK), which ShieldItem
 * answers. The shield-wall bonus is WristShieldFormation.
 */
public class WristShieldItem extends ShieldItem {
    public WristShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.IRON_INGOT);
    }
}
```

`src/main/java/com/avatarbending/world/earth/WristShieldFormation.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.item.earth.WristShieldItem;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Wrist shields combine edge to edge to shield the whole unit (earth spec 6). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WristShieldFormation {
    private WristShieldFormation() {}

    public static boolean shieldRaised(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof WristShieldItem;
    }

    public static int raisedShieldsNear(Player victim, List<? extends Player> nearby) {
        double r = EarthEquipmentRules.FORMATION_RADIUS;
        int count = 0;
        for (Player p : nearby) {
            if (!shieldRaised(p)) continue;
            double dx = p.getX() - victim.getX();
            double dz = p.getZ() - victim.getZ();
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - victim.getY()) <= 1.5) count++;
        }
        return count;
    }

    public static float formationFactor(Player victim, List<? extends Player> nearby, boolean projectile) {
        return EarthEquipmentRules.formationFactor(raisedShieldsNear(victim, nearby), projectile);
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player victim) || victim.level().isClientSide) return;
        if (!event.getSource().is(DamageTypeTags.IS_PROJECTILE)) return;
        double r = EarthEquipmentRules.FORMATION_RADIUS + 0.5;
        List<Player> nearby = new ArrayList<>(victim.level().getEntitiesOfClass(Player.class,
                victim.getBoundingBox().inflate(r, 1.5, r)));
        if (!nearby.contains(victim)) nearby.add(victim);
        float factor = formationFactor(victim, nearby, true);
        if (factor < 1f) {
            event.setAmount(event.getAmount() * factor);
            victim.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                    EarthSounds.WRIST_SHIELD_LOCK.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        }
    }
}
```

- [ ] **Step 5: Register the items and the client renderers**

Append to `EarthItems` (imports `com.avatarbending.item.earth.MetalWarFanItem`, `com.avatarbending.item.earth.SurveyorsChainsItem`, `com.avatarbending.item.earth.WristShieldItem`):

```java
    // Plan 3D Task 5 — thrown and defensive kit (earth spec 6)
    public static final RegistryObject<Item> METAL_WAR_FAN = ITEMS.register("metal_war_fan",
            () -> new MetalWarFanItem(Tiers.IRON, 2, -2.0f, new Item.Properties()));
    /** Dai Li kit; looted until the Dai Li exist (P-4). */
    public static final RegistryObject<Item> SURVEYORS_CHAINS = ITEMS.register("surveyors_chains",
            () -> new SurveyorsChainsItem(new Item.Properties().stacksTo(4)));
    public static final RegistryObject<Item> WRIST_SHIELD = ITEMS.register("wrist_shield",
            () -> new WristShieldItem(new Item.Properties().durability(250)));
```

`src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java` (later tasks append to it):

```java
package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only renderer registration for Plan 3D's entities. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EarthEquipmentClientSetup {
    private EarthEquipmentClientSetup() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EarthEntities.METAL_WAR_FAN.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(EarthEntities.SURVEYORS_CHAINS.get(), ThrownItemRenderer::new);
    }
}
```

- [ ] **Step 6: Kit icons and lang**

`build_scripts/earth/generate_earth_kit_textures.py`:

```python
"""Icons + models for the war fan, surveyors' chains and wrist shield (earth spec 6).

    python build_scripts/earth/generate_earth_kit_textures.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import TEX_ITEM, fill_rect, item_model, new, put, save  # noqa: E402

STEEL, STEEL_DARK, GOLD, GREEN = (200, 202, 208), (110, 112, 120), (210, 172, 62), (60, 120, 72)


def war_fan():
    img = new(16, 16)
    for i in range(7):                       # seven ribs spreading from the pivot at (8, 13)
        for r in range(2, 12):
            x = 8 + round(r * (i - 3) * 0.28)
            put(img, x, 13 - r, STEEL if i % 2 == 0 else STEEL_DARK)
    fill_rect(img, 1, 1, 15, 3, GOLD, 1, 4)  # the gilded edge
    fill_rect(img, 7, 12, 9, 15, GREEN, 2)   # the grip
    return img


def surveyors_chains():
    img = new(16, 16)
    for i in range(6):
        x, y = 2 + i * 2, 13 - i * 2
        put(img, x, y, STEEL)
        put(img, x + 1, y, STEEL_DARK)
        put(img, x, y - 1, STEEL_DARK)
    fill_rect(img, 12, 1, 15, 4, STEEL_DARK, 3)  # the weighted end
    return img


def wrist_shield():
    img = new(16, 16)
    for y in range(2, 14):
        half = 5 if y < 10 else 5 - (y - 9)
        fill_rect(img, 8 - half, y, 8 + half, y + 1, GREEN, 4)
    fill_rect(img, 3, 2, 13, 3, GOLD, 5, 4)
    fill_rect(img, 7, 4, 9, 11, GOLD, 6, 4)
    return img


def main():
    icons = {'metal_war_fan': war_fan, 'surveyors_chains': surveyors_chains, 'wrist_shield': wrist_shield}
    for name, draw in icons.items():
        save(draw(), TEX_ITEM, name + '.png')
        item_model(name, parent='minecraft:item/handheld' if name == 'metal_war_fan' else 'minecraft:item/generated')
    print('wrote %d kit icons' % len(icons))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_earth_kit_textures.py` → `wrote 3 kit icons`.

Append to `en_us.json`:

```json
  "item.avatarbending.metal_war_fan": "Metal War Fan",
  "item.avatarbending.surveyors_chains": "Surveyors' Chains",
  "item.avatarbending.wrist_shield": "Retractable Wrist Shield",
  "entity.avatarbending.metal_war_fan": "Metal War Fan",
  "entity.avatarbending.surveyors_chains": "Surveyors' Chains"
```

- [ ] **Step 7: GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthThrownKitGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.entity.earth.SurveyorsChainsEntity;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.SurveyorsChains;
import com.avatarbending.world.earth.WristShieldFormation;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Coverage note: the wrist-shield formation's LivingHurtEvent handler queries
 * Level#getEntitiesOfClass, which never sees detached players; the formation test drives
 * {@link WristShieldFormation#formationFactor}, the production function that handler calls,
 * with explicit players.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthThrownKitGameTests {
    private EarthThrownKitGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void warFanStrikesAndReturnsToTheThrower(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer thrower = EarthEquipmentTestSupport.detached(helper, 4.5, 1, 1.5, 0f, 0f);
        thrower.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METAL_WAR_FAN.get()));
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 6));
        float health = target.getHealth();

        EarthItems.METAL_WAR_FAN.get().use(helper.getLevel(), thrower, InteractionHand.MAIN_HAND);
        helper.assertTrue(thrower.getMainHandItem().isEmpty(), "the fan leaves the hand when thrown");

        helper.succeedWhen(() -> {
            helper.assertTrue(target.getHealth() < health, "the fan must strike the zombie");
            helper.assertTrue(thrower.getInventory().contains(new ItemStack(EarthItems.METAL_WAR_FAN.get())),
                    "the fan must come back to the thrower");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void chainsInhibitABoundBenderForFiveSeconds(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer dai = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer bound = EarthEquipmentTestSupport.detached(helper, 2, 1, 6, 180f, 0f);
        SurveyorsChainsEntity chains = new SurveyorsChainsEntity(helper.getLevel(), dai);

        helper.assertFalse(SurveyorsChains.inhibited(bound), "not bound before the chains land");
        chains.bind(bound);
        helper.assertTrue(SurveyorsChains.inhibited(bound), "bound: bending is inhibited");
        helper.assertTrue(bound.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "bound: slowed");

        helper.runAtTickTime(SurveyorsChains.INHIBIT_TICKS + 10, () -> {
            helper.assertFalse(SurveyorsChains.inhibited(bound), "the inhibition wears off after five seconds");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void thrownChainsSlowAMob(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer dai = EarthEquipmentTestSupport.detached(helper, 4.5, 1, 1.5, 0f, 0f);
        dai.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.SURVEYORS_CHAINS.get()));
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 5));
        EarthItems.SURVEYORS_CHAINS.get().use(helper.getLevel(), dai, InteractionHand.MAIN_HAND);
        helper.succeedWhen(() -> helper.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "thrown chains must wrap the zombie"));
    }

    @GameTest(template = "empty")
    public static void wristShieldsFormAShieldWall(GameTestHelper helper) {
        ServerPlayer left = EarthEquipmentTestSupport.detached(helper, 4.5, 1, 4.5, 0f, 0f);
        ServerPlayer right = EarthEquipmentTestSupport.detached(helper, 5.5, 1, 4.5, 0f, 0f);
        ServerPlayer behind = EarthEquipmentTestSupport.detached(helper, 5.0, 1, 3.5, 0f, 0f);
        ServerPlayer far = EarthEquipmentTestSupport.detached(helper, 12.0, 1, 4.5, 0f, 0f);
        for (ServerPlayer p : new ServerPlayer[]{left, right}) {
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(EarthItems.WRIST_SHIELD.get()));
            p.startUsingItem(InteractionHand.OFF_HAND);
        }
        List<ServerPlayer> unit = List.of(left, right, behind, far);

        helper.assertTrue(new ItemStack(EarthItems.WRIST_SHIELD.get()).canPerformAction(ToolActions.SHIELD_BLOCK),
                "a wrist shield blocks like a shield");
        helper.assertTrue(WristShieldFormation.formationFactor(behind, unit, true) == EarthEquipmentRules.FORMATION_FACTOR,
                "a player tucked behind two raised shields is covered");
        helper.assertTrue(WristShieldFormation.formationFactor(behind, unit, false) == 1f,
                "the wall stops projectiles, not melee");
        helper.assertTrue(WristShieldFormation.formationFactor(far, unit, true) == 1f,
                "a player away from the wall is not covered");

        right.stopUsingItem();
        helper.assertTrue(WristShieldFormation.formationFactor(behind, unit, true) == 1f,
                "one raised shield is not a formation");
        helper.succeed();
    }
}
```

- [ ] **Step 8: Run and commit**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All N required tests passed :)`, N = previous + 4.
Prove it can fail: (a) in `MetalWarFanEntity.tick` replace `catchBy(owner); return;` with `return;` → `warFanStrikesAndReturnsToTheThrower` times out red; (b) change `+ INHIBIT_TICKS` in `bind` to `+ 1000` → `chainsInhibitABoundBenderForFiveSeconds` red; (c) change `FORMATION_MIN_SHIELDS` to 1 → `wristShieldsFormAShieldWall` red. Restore, green. Report.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/registry/EarthEntities.java \
        src/main/java/com/avatarbending/entity/earth/MetalWarFanEntity.java \
        src/main/java/com/avatarbending/entity/earth/SurveyorsChainsEntity.java \
        src/main/java/com/avatarbending/item/earth/MetalWarFanItem.java \
        src/main/java/com/avatarbending/item/earth/SurveyorsChainsItem.java \
        src/main/java/com/avatarbending/item/earth/WristShieldItem.java \
        src/main/java/com/avatarbending/world/earth/SurveyorsChains.java \
        src/main/java/com/avatarbending/world/earth/WristShieldFormation.java \
        src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java \
        src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/java/com/avatarbending/gametest/earth/EarthThrownKitGameTests.java \
        build_scripts/earth/generate_earth_kit_textures.py \
        src/main/resources/assets/avatarbending/textures/item \
        src/main/resources/assets/avatarbending/models/item \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): war fans that return, surveyors' chains, wrist-shield formations

Exposes SurveyorsChains.inhibited(ServerPlayer) for Plan 3B's cast hook.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---
### Task 6: Metal, money and trophies — coins, cable, meteorite, jennamite, Dai Li kit

Earth spec 6 items that are not weapons: Earth Kingdom coins (metalbending training currency), the spool of metal cable (grapple and line skating — Plan 3B's metalbending uses it), the **meteorite bracelet** (canon: meteorite metal vibrates when a latent metalbender is near — the eligibility tell), the **meteorite ingot** ("space metal", easier to bend, canonically reformed into a lockpick), rock gloves and rock shoes (Dai Li kit items; the techniques are Plan 3B abilities, P-4), the Pai Sho "Rock" tile (the emblem in miniature, a collectible and the academy's teaching token), the Earth Rumble belt (P-4: the belt item ships; the bracket does not), and **jennamite** (creeping crystal: a trap and a building material, bendable).

**Rulings baked into this task:**
- Ruling P-6 applied: "latent metalbender" = `Element.EARTH` + `MasteryTier.MASTER` + has not learned `avatarbending:metalbending`. The bracelet trembles (sound, particles, tooltip, enchant glint) when its holder is latent or a latent player is within 8 blocks, checked every 40 ticks — canon: it trembles near a latent metalbender while in the master's possession — cost if wrong: radius tuning.
- Ruling: the meteorite lockpick works only for a player who has learned metalbending (the reforming is bending), on iron doors and iron trapdoors; others get a message and nothing happens — cost if wrong: one condition.
- Ruling: jennamite creeps by random tick into an adjacent air block that has some other sturdy face to cling to; every block spreads at most once, and a seed's chain stops at generation 3 (at most four blocks per seed); a sneaking player places it dormant (generation 3) as a building material; anything walking on it is slowed (the trap) — cost if wrong: growth tuning.
- Ruling: the Earth Rumble belt is a trophy item; there is no cosmetic slot in this mod and Curios is not a dependency — deviation, labelled — cost if wrong: a wearable later.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/MetalbendingEligibility.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthBenders.java`
- Create: `src/main/java/com/avatarbending/item/earth/EarthKitItem.java`
- Create: `src/main/java/com/avatarbending/item/earth/MeteoriteBraceletItem.java`
- Create: `src/main/java/com/avatarbending/item/earth/MeteoriteIngotItem.java`
- Create: `src/main/java/com/avatarbending/block/earth/JennamiteCrystalBlock.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthBlocks.java` (3C's; append 1 field)
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java` (append 9 fields)
- Modify: `src/main/resources/data/avatarbending/tags/blocks/bendable.json` (3A's; append one value)
- Create: `src/main/resources/data/avatarbending/loot_tables/blocks/jennamite_crystal.json`
- Create: `build_scripts/earth/generate_earth_metal_textures.py`
- Modify: `en_us.json` (append)
- Test: `src/test/java/com/avatarbending/core/earth/MetalbendingEligibilityTest.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthMetalItemGameTests.java`

**Interfaces:**
- Consumes: `EarthBlocks.BLOCKS` (3C), `world.earth.EarthBlockTags.canBend(BlockGetter, BlockPos, BlockState, boolean)` (3A), `EarthSounds.BRACELET_TREMBLE/LOCKPICK/JENNAMITE_CREEP`.
- Produces: `MetalbendingEligibility.METALBENDING_ID = "avatarbending:metalbending"`, `static boolean latent(Element, MasteryTier, boolean knowsMetalbending)`; `EarthBenders.state(Player) : Optional<BenderState>`, `isEarthbender(Player)`, `knows(Player, String)`, `latentMetalbender(Player)`; `EarthKitItem(Item.Properties, String tooltipKey)`; `MeteoriteBraceletItem.TREMBLING`, `CHECK_INTERVAL = 40`, `SENSE_RADIUS = 8.0`, `static boolean shouldTremble(Player, List<? extends Player>)`, `static boolean updateTremble(ItemStack, Player, List<? extends Player>)`, `static boolean isTrembling(ItemStack)`; `JennamiteCrystalBlock.GROWTH` (0..3), `MAX_GROWTH = 3`, `static boolean creep(BlockState, ServerLevel, BlockPos, RandomSource)`; `EarthBlocks.JENNAMITE_CRYSTAL`; `EarthItems.EARTH_KINGDOM_COIN, METAL_CABLE_SPOOL, METEORITE_BRACELET, METEORITE_INGOT, ROCK_GLOVES, ROCK_SHOES, PAI_SHO_ROCK_TILE, EARTH_RUMBLE_BELT, JENNAMITE_CRYSTAL`.

- [ ] **Step 1: Failing eligibility test**

`src/test/java/com/avatarbending/core/earth/MetalbendingEligibilityTest.java`:

```java
package com.avatarbending.core.earth;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetalbendingEligibilityTest {
    @Test
    void anEarthMasterWhoCannotYetMetalbendIsLatent() {
        assertTrue(MetalbendingEligibility.latent(Element.EARTH, MasteryTier.MASTER, false));
    }

    @Test
    void nobodyElseIsLatent() {
        assertFalse(MetalbendingEligibility.latent(Element.EARTH, MasteryTier.ADEPT, false), "not yet a master");
        assertFalse(MetalbendingEligibility.latent(Element.EARTH, MasteryTier.MASTER, true), "already metalbends");
        assertFalse(MetalbendingEligibility.latent(Element.FIRE, MasteryTier.MASTER, false), "not an earthbender");
        assertFalse(MetalbendingEligibility.latent(Element.NONE, MasteryTier.MASTER, false), "not a bender");
    }

    @Test
    void theFamilyIdIsTheFixedOne() {
        assertEquals("avatarbending:metalbending", MetalbendingEligibility.METALBENDING_ID);
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "com.avatarbending.core.earth.MetalbendingEligibilityTest" --console=plain` → FAIL (missing class).

- [ ] **Step 2: Implement the eligibility rule and `EarthBenders`**

`src/main/java/com/avatarbending/core/earth/MetalbendingEligibility.java`:

```java
package com.avatarbending.core.earth;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;

/**
 * Ruling P-6: every MASTER earthbender who has not learned metalbending is "latent" — the
 * meteorite bracelet trembles for them and the coin lesson accepts them. No 1-in-100 roll.
 */
public final class MetalbendingEligibility {
    public static final String METALBENDING_ID = "avatarbending:metalbending";

    private MetalbendingEligibility() {}

    public static boolean latent(Element element, MasteryTier tier, boolean knowsMetalbending) {
        return element == Element.EARTH && tier == MasteryTier.MASTER && !knowsMetalbending;
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthBenders.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.MetalbendingEligibility;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/** Capability lookups Plan 3D needs on the Minecraft side. */
public final class EarthBenders {
    private EarthBenders() {}

    public static Optional<BenderState> state(Player player) {
        return BenderData.of(player).resolve().map(BenderData::state);
    }

    public static boolean isEarthbender(Player player) {
        return state(player).map(s -> s.getElement() == Element.EARTH).orElse(false);
    }

    public static boolean knows(Player player, String abilityId) {
        return state(player).map(s -> s.hasLearned(abilityId)).orElse(false);
    }

    public static boolean latentMetalbender(Player player) {
        return state(player).map(s -> MetalbendingEligibility.latent(s.getElement(), s.getTier(),
                s.hasLearned(MetalbendingEligibility.METALBENDING_ID))).orElse(false);
    }
}
```

Run the test → PASS, 3 tests. Prove it can fail: change `tier == MasteryTier.MASTER` to `tier.allows(MasteryTier.ADEPT)` → `nobodyElseIsLatent` red; restore → green. Report.

- [ ] **Step 3: Items**

`src/main/java/com/avatarbending/item/earth/EarthKitItem.java`:

```java
package com.avatarbending.item.earth;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A plain earth item with a one-line canon tooltip (coins, cable spool, Dai Li kit, tile, belt). */
public class EarthKitItem extends Item {
    private final String tooltipKey;

    public EarthKitItem(Properties properties, String tooltipKey) {
        super(properties);
        this.tooltipKey = tooltipKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY));
    }
}
```

`src/main/java/com/avatarbending/item/earth/MeteoriteBraceletItem.java`:

```java
package com.avatarbending.item.earth;

import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Toph's meteorite bracelet (earth spec 3, 6): meteorite metal vibrates when a latent
 * metalbender is near — the tell that the player is eligible (P-6). The server writes the state
 * into the stack's NBT, which is what the client tooltip and glint read.
 */
public class MeteoriteBraceletItem extends Item {
    public static final String TREMBLING = "Trembling";
    public static final int CHECK_INTERVAL = 40;
    public static final double SENSE_RADIUS = 8.0;

    public MeteoriteBraceletItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player holder) || holder.tickCount % CHECK_INTERVAL != 0) return;
        List<Player> nearby = level.getEntitiesOfClass(Player.class, holder.getBoundingBox().inflate(SENSE_RADIUS));
        updateTremble(stack, holder, nearby);
    }

    public static boolean shouldTremble(Player holder, List<? extends Player> nearby) {
        if (EarthBenders.latentMetalbender(holder)) return true;
        for (Player p : nearby) {
            if (p != holder && p.distanceTo(holder) <= SENSE_RADIUS && EarthBenders.latentMetalbender(p)) return true;
        }
        return false;
    }

    public static boolean updateTremble(ItemStack stack, Player holder, List<? extends Player> nearby) {
        boolean tremble = shouldTremble(holder, nearby);
        CompoundTag tag = stack.getTag();
        boolean was = tag != null && tag.getBoolean(TREMBLING);
        if (was != tremble) stack.getOrCreateTag().putBoolean(TREMBLING, tremble);
        if (tremble && holder.level() instanceof ServerLevel level) {
            level.playSound(null, holder.getX(), holder.getY(), holder.getZ(),
                    EarthSounds.BRACELET_TREMBLE.get(), SoundSource.PLAYERS, 0.5f, 1.0f);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, holder.getX(), holder.getY() + 1.0, holder.getZ(),
                    4, 0.25, 0.25, 0.25, 0.02);
        }
        return tremble;
    }

    public static boolean isTrembling(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(TREMBLING);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isTrembling(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(isTrembling(stack)
                ? "tooltip.avatarbending.meteorite_bracelet.trembling"
                : "tooltip.avatarbending.meteorite_bracelet.still").withStyle(ChatFormatting.GRAY));
    }
}
```

`src/main/java/com/avatarbending/item/earth/MeteoriteIngotItem.java`:

```java
package com.avatarbending.item.earth;

import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Meteorite ("space metal", earth spec 6): easier to bend than other metals, and canonically
 * reformed into a lockpick. A metalbender uses it on an iron door or iron trapdoor to open it.
 */
public class MeteoriteIngotItem extends Item {
    public MeteoriteIngotItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        boolean lock = state.is(Blocks.IRON_DOOR) || state.is(Blocks.IRON_TRAPDOOR);
        if (!lock || player == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!EarthBenders.knows(player, MetalbendingEligibility.METALBENDING_ID)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.lockpick_needs_metalbending"), true);
            return InteractionResult.FAIL;
        }
        if (state.getBlock() instanceof DoorBlock door) {
            door.setOpen(player, level, state, pos, !door.isOpen(state));
        } else {
            level.setBlock(pos, state.cycle(TrapDoorBlock.OPEN), Block.UPDATE_ALL);
        }
        level.playSound(null, pos, EarthSounds.LOCKPICK.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
        return InteractionResult.CONSUME;
    }
}
```

- [ ] **Step 4: Jennamite**

`src/main/java/com/avatarbending/block/earth/JennamiteCrystalBlock.java`:

```java
package com.avatarbending.block.earth;

import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Jennamite, the creeping crystal (earth spec 1, 6): bendable growing crystal, a trap and a
 * building material. GROWTH is the generation from the seed; each block creeps at most once.
 */
public class JennamiteCrystalBlock extends Block {
    public static final IntegerProperty GROWTH = IntegerProperty.create("growth", 0, 3);
    public static final int MAX_GROWTH = 3;
    public static final int SLOW_TICKS = 40;

    public JennamiteCrystalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GROWTH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GROWTH);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        return defaultBlockState().setValue(GROWTH, player != null && player.isShiftKeyDown() ? MAX_GROWTH : 0);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(GROWTH) < MAX_GROWTH;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        creep(state, level, pos, random);
    }

    /** One creep attempt; returns true when the crystal grew into a neighbour. */
    public static boolean creep(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int growth = state.getValue(GROWTH);
        if (growth >= MAX_GROWTH) return false;
        BlockPos target = pos.relative(Direction.getRandom(random));
        if (!level.getBlockState(target).isAir() || !hasSupport(level, target, pos)) return false;
        level.setBlock(target, state.setValue(GROWTH, growth + 1), Block.UPDATE_ALL);
        level.setBlock(pos, state.setValue(GROWTH, MAX_GROWTH), Block.UPDATE_ALL);
        level.playSound(null, target, EarthSounds.JENNAMITE_CREEP.get(), SoundSource.BLOCKS, 0.5f, 1.0f);
        return true;
    }

    static boolean hasSupport(LevelReader level, BlockPos target, BlockPos parent) {
        for (Direction d : Direction.values()) {
            BlockPos n = target.relative(d);
            if (n.equals(parent)) continue;
            if (level.getBlockState(n).isFaceSturdy(level, n, d.getOpposite())) return true;
        }
        return false;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living && !living.isSteppingCarefully()) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 1));
        }
        super.stepOn(level, pos, state, entity);
    }
}
```

Append to `EarthBlocks` (3C's; imports `com.avatarbending.block.earth.JennamiteCrystalBlock`, `net.minecraft.world.level.block.SoundType`, `net.minecraft.world.level.material.MapColor` if absent):

```java
    // Plan 3D Task 6 — jennamite, the creeping crystal (earth spec 6)
    public static final RegistryObject<Block> JENNAMITE_CRYSTAL = BLOCKS.register("jennamite_crystal",
            () -> new JennamiteCrystalBlock(Block.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .strength(1.5f, 3.0f).sound(SoundType.AMETHYST)));
```

Append the value `"avatarbending:jennamite_crystal"` to the `"values"` array of 3A's `src/main/resources/data/avatarbending/tags/blocks/bendable.json` (one line; keep `"replace": false`).

`src/main/resources/data/avatarbending/loot_tables/blocks/jennamite_crystal.json`:

```json
{
  "type": "minecraft:block",
  "pools": [
    {
      "rolls": 1,
      "bonus_rolls": 0,
      "entries": [ { "type": "minecraft:item", "name": "avatarbending:jennamite_crystal" } ],
      "conditions": [ { "condition": "minecraft:survives_explosion" } ]
    }
  ]
}
```

- [ ] **Step 5: Register the items**

Append to `EarthItems` (imports `com.avatarbending.item.earth.EarthKitItem`, `com.avatarbending.item.earth.MeteoriteBraceletItem`, `com.avatarbending.item.earth.MeteoriteIngotItem`, `net.minecraft.world.item.BlockItem`):

```java
    // Plan 3D Task 6 — metal, money, Dai Li kit and trophies (earth spec 6)
    /** Metalbending training currency; the master's lesson item. */
    public static final RegistryObject<Item> EARTH_KINGDOM_COIN = ITEMS.register("earth_kingdom_coin",
            () -> new EarthKitItem(new Item.Properties(), "tooltip.avatarbending.earth_kingdom_coin"));
    /** Republic City police and Zaofu guard kit; Plan 3B's metalbending grapple and line skating. */
    public static final RegistryObject<Item> METAL_CABLE_SPOOL = ITEMS.register("metal_cable_spool",
            () -> new EarthKitItem(new Item.Properties().stacksTo(16), "tooltip.avatarbending.metal_cable_spool"));
    public static final RegistryObject<Item> METEORITE_BRACELET = ITEMS.register("meteorite_bracelet",
            () -> new MeteoriteBraceletItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> METEORITE_INGOT = ITEMS.register("meteorite_ingot",
            () -> new MeteoriteIngotItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    /** Dai Li kit (P-4); the rock-glove technique is Plan 3B's. */
    public static final RegistryObject<Item> ROCK_GLOVES = ITEMS.register("rock_gloves",
            () -> new EarthKitItem(new Item.Properties().stacksTo(1), "tooltip.avatarbending.rock_gloves"));
    /** Dai Li kit (P-4); the rock-shoe technique is Plan 3B's. */
    public static final RegistryObject<Item> ROCK_SHOES = ITEMS.register("rock_shoes",
            () -> new EarthKitItem(new Item.Properties().stacksTo(1), "tooltip.avatarbending.rock_shoes"));
    public static final RegistryObject<Item> PAI_SHO_ROCK_TILE = ITEMS.register("pai_sho_rock_tile",
            () -> new EarthKitItem(new Item.Properties().stacksTo(16), "tooltip.avatarbending.pai_sho_rock_tile"));
    public static final RegistryObject<Item> EARTH_RUMBLE_BELT = ITEMS.register("earth_rumble_belt",
            () -> new EarthKitItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "tooltip.avatarbending.earth_rumble_belt"));
    public static final RegistryObject<Item> JENNAMITE_CRYSTAL = ITEMS.register("jennamite_crystal",
            () -> new BlockItem(EarthBlocks.JENNAMITE_CRYSTAL.get(), new Item.Properties()));
```

- [ ] **Step 6: Textures, models, blockstate**

`build_scripts/earth/generate_earth_metal_textures.py`:

```python
"""Icons for coins, cable spool, meteorite bracelet and ingot, rock gloves and shoes, the Pai Sho
Rock tile, the Earth Rumble belt; the jennamite block texture, models and blockstate.

    python build_scripts/earth/generate_earth_metal_textures.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import (BLOCKSTATES, MODELS_BLOCK, MODELS_ITEM, TEX_BLOCK, TEX_ITEM, emblem, fill_rect,  # noqa: E402
                          hash01, item_model, new, put, save, write_json)

BRONZE = (176, 132, 70)
STEEL, STEEL_DARK = (190, 192, 198), (100, 102, 110)
METEOR, METEOR_DARK = (70, 66, 74), (40, 38, 44)
STONE, STONE_DARK = (128, 124, 118), (88, 84, 80)
JADE, JADE_DARK, JADE_LIGHT = (126, 196, 150), (74, 140, 100), (190, 236, 204)
GOLD = (214, 176, 60)


def disc(img, cx, cy, r, rgb, salt):
    for x in range(16):
        for y in range(16):
            if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                fill_rect(img, x, y, x + 1, y + 1, rgb, salt)


def coin():
    img = new(16, 16)
    disc(img, 7.5, 7.5, 6, BRONZE, 1)
    img.paste((0, 0, 0, 0), (6, 6, 10, 10))          # the square hole
    return img


def spool():
    img = new(16, 16)
    fill_rect(img, 3, 2, 13, 4, STEEL_DARK, 2)
    fill_rect(img, 3, 12, 13, 14, STEEL_DARK, 3)
    for y in range(4, 12):
        fill_rect(img, 4, y, 12, y + 1, STEEL if y % 2 else STEEL_DARK, 4)
    return img


def bracelet():
    img = new(16, 16)
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 4.5 <= d <= 6.5:
                put(img, x, y, METEOR if hash01(x, y, 5) > 0.3 else METEOR_DARK)
    return img


def ingot():
    img = new(16, 16)
    for y in range(5, 12):
        inset = max(0, 7 - y)
        fill_rect(img, 2 + inset, y, 14 - inset, y + 1, METEOR, 6, 30)
    fill_rect(img, 5, 5, 11, 6, (120, 116, 126), 7)
    return img


def rock_glove():
    img = new(16, 16)
    fill_rect(img, 4, 5, 12, 14, STONE, 8, 24)
    for x in (4, 6, 8, 10):
        fill_rect(img, x, 2, x + 2, 6, STONE_DARK, 9, 20)
    fill_rect(img, 12, 7, 14, 11, STONE_DARK, 10, 20)
    return img


def rock_shoes():
    img = new(16, 16)
    fill_rect(img, 1, 9, 7, 14, STONE, 11, 24)
    fill_rect(img, 9, 9, 15, 14, STONE, 12, 24)
    fill_rect(img, 1, 13, 7, 14, STONE_DARK, 13)
    fill_rect(img, 9, 13, 15, 14, STONE_DARK, 14)
    return img


def pai_sho_tile():
    img = new(16, 16)
    disc(img, 7.5, 7.5, 7, (224, 214, 188), 15)
    emblem(img, 6, 6, (60, 100, 64))                  # the 'Rock' tile is the emblem in miniature
    return img


def belt():
    img = new(16, 16)
    fill_rect(img, 0, 6, 16, 10, (120, 40, 36), 16)
    fill_rect(img, 5, 4, 11, 12, GOLD, 17, 20)
    emblem(img, 6, 5, (120, 90, 30))
    return img


def jennamite_block():
    img = new(16, 16)
    for x in range(16):
        for y in range(16):
            v = hash01(x // 3, y // 3, 18)
            base = JADE_LIGHT if v > 0.8 else JADE if v > 0.35 else JADE_DARK
            fill_rect(img, x, y, x + 1, y + 1, base, 19, 18)
    return img


ICONS = {'earth_kingdom_coin': coin, 'metal_cable_spool': spool, 'meteorite_bracelet': bracelet,
         'meteorite_ingot': ingot, 'rock_gloves': rock_glove, 'rock_shoes': rock_shoes,
         'pai_sho_rock_tile': pai_sho_tile, 'earth_rumble_belt': belt}


def main():
    for name, draw in ICONS.items():
        save(draw(), TEX_ITEM, name + '.png')
        item_model(name)
    save(jennamite_block(), TEX_BLOCK, 'jennamite_crystal.png')
    write_json({'parent': 'minecraft:block/cube_all', 'textures': {'all': 'avatarbending:block/jennamite_crystal'}},
               MODELS_BLOCK, 'jennamite_crystal.json')
    write_json({'variants': {'growth=%d' % g: {'model': 'avatarbending:block/jennamite_crystal'} for g in range(4)}},
               BLOCKSTATES, 'jennamite_crystal.json')
    write_json({'parent': 'avatarbending:block/jennamite_crystal'}, MODELS_ITEM, 'jennamite_crystal.json')
    print('wrote %d icons and the jennamite block' % len(ICONS))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_earth_metal_textures.py` → `wrote 8 icons and the jennamite block`.

- [ ] **Step 7: Lang**

Append to `en_us.json`:

```json
  "item.avatarbending.earth_kingdom_coin": "Earth Kingdom Coin",
  "item.avatarbending.metal_cable_spool": "Spool of Metal Cable",
  "item.avatarbending.meteorite_bracelet": "Meteorite Bracelet",
  "item.avatarbending.meteorite_ingot": "Meteorite Ingot",
  "item.avatarbending.rock_gloves": "Rock Gloves",
  "item.avatarbending.rock_shoes": "Rock Shoes",
  "item.avatarbending.pai_sho_rock_tile": "Pai Sho 'Rock' Tile",
  "item.avatarbending.earth_rumble_belt": "Earth Rumble Belt",
  "block.avatarbending.jennamite_crystal": "Jennamite",
  "tooltip.avatarbending.earth_kingdom_coin": "Unpurified earth still lives in the metal",
  "tooltip.avatarbending.metal_cable_spool": "Police and Zaofu guard kit: grapple and line skating",
  "tooltip.avatarbending.rock_gloves": "Dai Li kit: detachable stone hands",
  "tooltip.avatarbending.rock_shoes": "Dai Li kit: slide, cling to walls, hang from ceilings",
  "tooltip.avatarbending.pai_sho_rock_tile": "The Earth Kingdom emblem in miniature",
  "tooltip.avatarbending.earth_rumble_belt": "Champion of Earth Rumble",
  "tooltip.avatarbending.meteorite_bracelet.trembling": "The bracelet trembles. A latent metalbender is near.",
  "tooltip.avatarbending.meteorite_bracelet.still": "The space metal lies still",
  "message.avatarbending.lockpick_needs_metalbending": "Only a metalbender can reform it into a lockpick"
```

- [ ] **Step 8: GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthMetalItemGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.JennamiteCrystalBlock;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.item.earth.MeteoriteBraceletItem;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthMetalItemGameTests {
    private EarthMetalItemGameTests() {}

    @GameTest(template = "empty")
    public static void braceletTremblesNearALatentMetalbender(GameTestHelper helper) {
        ServerPlayer holder = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer latent = EarthEquipmentTestSupport.detached(helper, 5, 1, 2, 0f, 0f);
        EarthEquipmentTestSupport.bend(latent, Element.EARTH, MasteryTier.MASTER);
        ItemStack bracelet = new ItemStack(EarthItems.METEORITE_BRACELET.get());

        helper.assertTrue(MeteoriteBraceletItem.updateTremble(bracelet, holder, List.of(holder, latent)),
                "a latent metalbender three blocks away makes the bracelet tremble");
        helper.assertTrue(MeteoriteBraceletItem.isTrembling(bracelet), "the tremble is written to the stack");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void braceletStaysStillForTheIneligible(GameTestHelper helper) {
        ServerPlayer holder = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer adept = EarthEquipmentTestSupport.detached(helper, 4, 1, 2, 0f, 0f);
        EarthEquipmentTestSupport.bend(adept, Element.EARTH, MasteryTier.ADEPT);
        ServerPlayer metalbender = EarthEquipmentTestSupport.detached(helper, 5, 1, 2, 0f, 0f);
        EarthEquipmentTestSupport.bend(metalbender, Element.EARTH, MasteryTier.MASTER)
                .learn(MetalbendingEligibility.METALBENDING_ID, Element.EARTH, MasteryTier.MASTER);
        ServerPlayer farLatent = EarthEquipmentTestSupport.detached(helper, 2, 1, 2 + 12, 0f, 0f);
        EarthEquipmentTestSupport.bend(farLatent, Element.EARTH, MasteryTier.MASTER);

        helper.assertFalse(MeteoriteBraceletItem.shouldTremble(holder, List.of(holder, adept, metalbender, farLatent)),
                "adepts, existing metalbenders and a latent player 12 blocks away do not move it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void braceletTremblesInALatentHoldersInventory(GameTestHelper helper) {
        ServerPlayer holder = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        EarthEquipmentTestSupport.bend(holder, Element.EARTH, MasteryTier.MASTER);
        ItemStack bracelet = new ItemStack(EarthItems.METEORITE_BRACELET.get());
        // tickCount is 0 for a fresh entity, a multiple of CHECK_INTERVAL: the real inventoryTick runs its check.
        EarthItems.METEORITE_BRACELET.get().inventoryTick(bracelet, helper.getLevel(), holder, 0, true);
        helper.assertTrue(MeteoriteBraceletItem.isTrembling(bracelet), "the real inventory tick sets the tremble");
        helper.succeed();
    }

    private static BlockPos ironDoor(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        BlockState lower = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        helper.setBlock(new BlockPos(4, 1, 4), lower);
        helper.setBlock(new BlockPos(4, 2, 4), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        return helper.absolutePos(new BlockPos(4, 1, 4));
    }

    private static void pick(ServerPlayer player, BlockPos door) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METEORITE_INGOT.get()));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(door), Direction.NORTH, door, false);
        EarthItems.METEORITE_INGOT.get().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    @GameTest(template = "empty")
    public static void metalbenderPicksAnIronDoorWithMeteorite(GameTestHelper helper) {
        BlockPos door = ironDoor(helper);
        ServerPlayer player = EarthEquipmentTestSupport.networked(helper, 4.5, 1, 2.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(player, Element.EARTH, MasteryTier.MASTER)
                .learn(MetalbendingEligibility.METALBENDING_ID, Element.EARTH, MasteryTier.MASTER);
        pick(player, door);
        helper.assertTrue(helper.getLevel().getBlockState(door).getValue(DoorBlock.OPEN), "the lock gives");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meteoriteIsJustMetalToANonMetalbender(GameTestHelper helper) {
        BlockPos door = ironDoor(helper);
        ServerPlayer player = EarthEquipmentTestSupport.networked(helper, 4.5, 1, 2.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(player, Element.EARTH, MasteryTier.MASTER);
        pick(player, door);
        helper.assertFalse(helper.getLevel().getBlockState(door).getValue(DoorBlock.OPEN), "the door stays shut");
        helper.succeed();
    }

    private static int countJennamite(GameTestHelper helper) {
        int n = 0;
        for (int x = 0; x < EarthEquipmentTestSupport.WIDTH; x++)
            for (int y = 1; y < 6; y++)
                for (int z = 0; z < EarthEquipmentTestSupport.DEPTH; z++)
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(EarthBlocks.JENNAMITE_CRYSTAL.get())) n++;
        return n;
    }

    @GameTest(template = "empty")
    public static void jennamiteCreepsButOnlyThreeGenerations(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(8, 1, 6), EarthBlocks.JENNAMITE_CRYSTAL.get().defaultBlockState());
        ServerLevel level = helper.getLevel();
        for (int round = 0; round < 300; round++) {
            for (int x = 0; x < EarthEquipmentTestSupport.WIDTH; x++)
                for (int y = 1; y < 6; y++)
                    for (int z = 0; z < EarthEquipmentTestSupport.DEPTH; z++) {
                        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
                        BlockState s = level.getBlockState(abs);
                        if (s.is(EarthBlocks.JENNAMITE_CRYSTAL.get())) JennamiteCrystalBlock.creep(s, level, abs, level.getRandom());
                    }
        }
        int count = countJennamite(helper);
        helper.assertTrue(count >= 2, "the crystal must creep (found " + count + ")");
        helper.assertTrue(count <= 1 + JennamiteCrystalBlock.MAX_GROWTH,
                "the creep is capped at three generations (found " + count + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dormantJennamiteIsABendableBuildingMaterial(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        BlockState dormant = EarthBlocks.JENNAMITE_CRYSTAL.get().defaultBlockState()
                .setValue(JennamiteCrystalBlock.GROWTH, JennamiteCrystalBlock.MAX_GROWTH);
        helper.setBlock(new BlockPos(8, 1, 6), dormant);
        BlockPos abs = helper.absolutePos(new BlockPos(8, 1, 6));
        for (int i = 0; i < 100; i++) {
            helper.assertFalse(JennamiteCrystalBlock.creep(dormant, helper.getLevel(), abs, helper.getLevel().getRandom()),
                    "dormant jennamite never creeps");
        }
        helper.assertTrue(EarthBlockTags.canBend(helper.getLevel(), abs, dormant, false),
                "jennamite is bendable (earth spec 1, 2.3)");
        helper.succeed();
    }
}
```

- [ ] **Step 9: Run and commit**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` then `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL; `All N required tests passed :)`, N = previous + 7.
Prove it can fail: (a) remove `level.setBlock(pos, state.setValue(GROWTH, MAX_GROWTH), ...)` in `creep` → `jennamiteCreepsButOnlyThreeGenerations` red (a block keeps spawning children); (b) drop the `knows(...)` check → `meteoriteIsJustMetalToANonMetalbender` red; (c) remove the jennamite line from `bendable.json` → `dormantJennamiteIsABendableBuildingMaterial` red. Restore, green. Report.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/core/earth/MetalbendingEligibility.java \
        src/main/java/com/avatarbending/world/earth/EarthBenders.java \
        src/main/java/com/avatarbending/item/earth/EarthKitItem.java \
        src/main/java/com/avatarbending/item/earth/MeteoriteBraceletItem.java \
        src/main/java/com/avatarbending/item/earth/MeteoriteIngotItem.java \
        src/main/java/com/avatarbending/block/earth/JennamiteCrystalBlock.java \
        src/main/java/com/avatarbending/registry/EarthBlocks.java \
        src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/gametest/earth/EarthMetalItemGameTests.java \
        src/test/java/com/avatarbending/core/earth/MetalbendingEligibilityTest.java \
        src/main/resources/data/avatarbending/tags/blocks/bendable.json \
        src/main/resources/data/avatarbending/loot_tables/blocks/jennamite_crystal.json \
        build_scripts/earth/generate_earth_metal_textures.py \
        src/main/resources/assets/avatarbending/textures/item \
        src/main/resources/assets/avatarbending/textures/block/jennamite_crystal.png \
        src/main/resources/assets/avatarbending/models \
        src/main/resources/assets/avatarbending/blockstates/jennamite_crystal.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): coins, cable spool, meteorite bracelet and lockpick, Dai Li kit, jennamite

The bracelet trembles for latent metalbenders (P-6); jennamite creeps three generations and is
bendable.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

### Task 7: The large earth coin — thrown, walled, stacked, ridden (P-9)

Earth spec 6: large earth coins are the emblem discs, ten feet across with a three-foot square hole. Canon uses: catapult shot / thrown projectile, positioned side by side as a mobile defensive wall, stacked into a makeshift lookout tower, and ridden as a vehicle by standing in the centre hole. **All four uses ship** (P-9: item + entity).

**How each use works:**
- **Place:** using the item on a block stands a coin upright on that face, its disc across the player's view (a wall section). Sneak-use lays it flat.
- **Wall:** upright coins are collidable like boats (`canBeCollidedWith` true), 3 blocks wide and 0.5 thick; placed side by side they make a wall.
- **Tower:** using the item while looking at a coin puts a new coin on top of it, same orientation; coins collide with coins, so a stack stands.
- **Ride:** right-click a coin to stand in its centre hole (a passenger). An earthbender rider holding forward drives it (it rolls in the rider's look direction, 0.25 blocks/tick); a non-bender just stands in it.
- **Throw:** an earthbender using the item at the air, or sneak-right-clicking a standing coin, hurls it (10 damage and knockback to anything it strikes; it stops when it lands or hits a wall). Non-benders cannot throw a ten-foot coin.

**Rulings baked into this task:**
- Ruling: 3 blocks across (10 ft at a metre per block), the hole 1 block (3 ft); the hitbox is axis-aligned, snapped to the nearest 90° — cost if wrong: coins at 45° angles impossible.
- Ruling: driving is server-side only (no client prediction; `getControllingPassenger` stays null), `updateInterval(2)` — cost if wrong: slightly steppy motion for riders.
- Ruling: punching a coin (a direct player attack) picks it back up as an item (unless creative) — the coin is equipment, not a bending construct — cost if wrong: none.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/earth/LargeEarthCoinEntity.java`
- Create: `src/main/java/com/avatarbending/item/earth/LargeEarthCoinItem.java`
- Create: `src/main/java/com/avatarbending/client/earth/LargeEarthCoinRenderer.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthEntities.java` (append `LARGE_EARTH_COIN`)
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java` (append `LARGE_EARTH_COIN`)
- Modify: `src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java` (renderer + layer)
- Create: `build_scripts/earth/generate_large_earth_coin_textures.py`
- Modify: `en_us.json` (append)
- Create: `src/main/java/com/avatarbending/gametest/earth/LargeEarthCoinGameTests.java`

**Interfaces:**
- Consumes: `EarthBenders.isEarthbender(Player)`, `EarthSounds.LARGE_COIN_*`, `EarthSounds.play`.
- Produces: `EarthEntities.LARGE_EARTH_COIN` (`RegistryObject<EntityType<LargeEarthCoinEntity>>`, the interfaces.md name); `EarthItems.LARGE_EARTH_COIN`; `LargeEarthCoinEntity`: constants `RADIUS = 1.5, THICKNESS = 0.5, HEIGHT = 3.0, DRIVE_SPEED = 0.25, HURL_SPEED = 1.4, IMPACT_DAMAGE = 10f`; `static LargeEarthCoinEntity create(Level, Vec3, float yaw, boolean flat)`; `static float snapYaw(float)`; `boolean isFlat()`, `void setFlat(boolean)`, `boolean isThrown()`, `boolean faceAlongZ()`, `boolean hurl(Player, Vec3 direction)` (Plan 3B may call it), `void driveTick(@Nullable Entity rider)`; `LargeEarthCoinItem.PLACE_REACH = 5.0`, `static @Nullable LargeEarthCoinEntity placeOrThrow(Level, Player)`; `LargeEarthCoinRenderer.LAYER`, `static LayerDefinition createLayer()`.

- [ ] **Step 1: The entity**

`src/main/java/com/avatarbending/entity/earth/LargeEarthCoinEntity.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A large earth coin (earth spec 6, ruling P-9): ten feet across with a three-foot square hole,
 * the Earth Kingdom insignia made physical. Upright it is a wall section and a vehicle; flat it
 * stacks into a tower; an earthbender can hurl it. Collidable like a boat.
 *
 * <p>The bounding box is not the EntityType's square footprint: {@link #makeBoundingBox()} builds
 * a 3 x 3 x 0.5 slab (upright) or a 3 x 0.5 x 3 disc (flat), snapped to the nearest axis. It is
 * rebuilt every tick, because vanilla's refreshDimensions and the client's lerpTo set a box
 * without consulting it. Entity's constructor defines synched data before its first setPos, so
 * FLAT exists the first time makeBoundingBox runs (verified in the 1.20.1 bytecode).
 */
public class LargeEarthCoinEntity extends Entity {
    public static final double RADIUS = 1.5;
    public static final double THICKNESS = 0.5;
    public static final double HEIGHT = 3.0;
    public static final double DRIVE_SPEED = 0.25;
    public static final double HURL_SPEED = 1.4;
    public static final float IMPACT_DAMAGE = 10f;

    private static final EntityDataAccessor<Boolean> FLAT =
            SynchedEntityData.defineId(LargeEarthCoinEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> THROWN =
            SynchedEntityData.defineId(LargeEarthCoinEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable private UUID throwerId;
    private final Set<Integer> struck = new HashSet<>();

    public LargeEarthCoinEntity(EntityType<? extends LargeEarthCoinEntity> type, Level level) {
        super(type, level);
    }

    public static LargeEarthCoinEntity create(Level level, Vec3 pos, float yaw, boolean flat) {
        LargeEarthCoinEntity coin = new LargeEarthCoinEntity(EarthEntities.LARGE_EARTH_COIN.get(), level);
        coin.setFlat(flat);
        coin.moveTo(pos.x, pos.y, pos.z, snapYaw(yaw), 0f);
        return coin;
    }

    public static float snapYaw(float yaw) {
        return Math.round(Mth.wrapDegrees(yaw) / 90f) * 90f;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FLAT, false);
        entityData.define(THROWN, false);
    }

    public boolean isFlat() {
        return entityData.get(FLAT);
    }

    public void setFlat(boolean flat) {
        entityData.set(FLAT, flat);
        refreshBox();
    }

    public boolean isThrown() {
        return entityData.get(THROWN);
    }

    private void setThrown(boolean thrown) {
        entityData.set(THROWN, thrown);
    }

    /** Upright: true when the disc faces along Z, so its face spans X. */
    public boolean faceAlongZ() {
        float y = Math.abs(Mth.wrapDegrees(getYRot()));
        return y < 45f || y > 135f;
    }

    private void refreshBox() {
        setBoundingBox(makeBoundingBox());
    }

    @Override
    protected AABB makeBoundingBox() {
        double x = getX(), y = getY(), z = getZ();
        if (isFlat()) return new AABB(x - RADIUS, y, z - RADIUS, x + RADIUS, y + THICKNESS, z + RADIUS);
        double half = THICKNESS / 2;
        return faceAlongZ()
                ? new AABB(x - RADIUS, y, z - half, x + RADIUS, y + HEIGHT, z + half)
                : new AABB(x - half, y, z - RADIUS, x + half, y + HEIGHT, z + RADIUS);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FLAT.equals(key)) refreshBox();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    /** Feet at the bottom of the centre hole (upright) or on top of the disc (flat); a player's own
     *  riding offset is -0.35 (verified). */
    @Override
    public double getPassengersRidingOffset() {
        return isFlat() ? THICKNESS + 0.35 : 1.0 + 0.35;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            if (!EarthBenders.isEarthbender(player)) {
                player.displayClientMessage(Component.translatable("message.avatarbending.large_coin_needs_bender"), true);
                return InteractionResult.FAIL;
            }
            return hurl(player, player.getLookAngle()) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        if (isThrown() || !getPassengers().isEmpty()) return InteractionResult.PASS;
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /** An earthbender hurls the coin (catapult shot / thrown projectile). */
    public boolean hurl(Player thrower, Vec3 direction) {
        if (isFlat() || !getPassengers().isEmpty()) return false;
        throwerId = thrower.getUUID();
        struck.clear();
        setThrown(true);
        setDeltaMovement(direction.normalize().scale(HURL_SPEED).add(0, 0.25, 0));
        EarthSounds.play(level(), null, getX(), getY(), getZ(), EarthSounds.LARGE_COIN_HURL, SoundSource.PLAYERS, 1.0f, 1.0f);
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        refreshBox();
        if (level().isClientSide) return;
        driveTick(getFirstPassenger());
    }

    /** One tick of motion: an earthbender rider drives, anything else coasts under gravity. */
    public void driveTick(@Nullable Entity rider) {
        Vec3 motion = getDeltaMovement();
        if (!isThrown() && !isFlat() && rider instanceof Player driver && driver.zza > 0f
                && EarthBenders.isEarthbender(driver)) {
            setYRot(driver.getYRot() + 90f);   // the disc rolls edge-first along the rider's heading
            refreshBox();
            Vec3 heading = Vec3.directionFromRotation(0f, driver.getYRot());
            motion = new Vec3(heading.x * DRIVE_SPEED, motion.y, heading.z * DRIVE_SPEED);
        } else if (!isThrown()) {
            motion = new Vec3(motion.x * 0.5, motion.y, motion.z * 0.5);
        }
        motion = motion.add(0, -0.08, 0);
        setDeltaMovement(motion);
        if (isThrown()) strikeAlong(motion);
        move(MoverType.SELF, getDeltaMovement());
        if (isThrown() && (onGround() || horizontalCollision)) {
            setThrown(false);
            struck.clear();
            EarthSounds.play(level(), null, getX(), getY(), getZ(), EarthSounds.LARGE_COIN_IMPACT, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0.0, 0.5));
    }

    private void strikeAlong(Vec3 motion) {
        Entity thrower = throwerId != null && level() instanceof ServerLevel sl ? sl.getEntity(throwerId) : null;
        AABB sweep = getBoundingBox().expandTowards(motion).inflate(0.2);
        for (Entity e : level().getEntities(this, sweep, e -> e instanceof LivingEntity && e != thrower
                && !struck.contains(e.getId()) && !isPassengerOfSameVehicle(e))) {
            struck.add(e.getId());
            e.hurt(damageSources().thrown(this, thrower), IMPACT_DAMAGE);
            e.push(motion.x * 0.5, 0.3, motion.z * 0.5);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || isInvulnerableTo(source)) return false;
        if (source.getEntity() instanceof Player player && source.getDirectEntity() == player) {
            if (!player.getAbilities().instabuild) spawnAtLocation(new ItemStack(EarthItems.LARGE_EARTH_COIN.get()));
            ejectPassengers();
            discard();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(EarthItems.LARGE_EARTH_COIN.get());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Flat", isFlat());
        tag.putBoolean("Thrown", isThrown());
        if (throwerId != null) tag.putUUID("Thrower", throwerId);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setFlat(tag.getBoolean("Flat"));
        setThrown(tag.getBoolean("Thrown"));
        throwerId = tag.hasUUID("Thrower") ? tag.getUUID("Thrower") : null;
    }
}
```

- [ ] **Step 2: The item**

`src/main/java/com/avatarbending/item/earth/LargeEarthCoinItem.java`:

```java
package com.avatarbending.item.earth;

import com.avatarbending.entity.earth.LargeEarthCoinEntity;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Places, stacks or (earthbenders only) throws a large earth coin (P-9). */
public class LargeEarthCoinItem extends Item {
    public static final double PLACE_REACH = 5.0;

    public LargeEarthCoinItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (placeOrThrow(level, player) == null) return InteractionResultHolder.fail(stack);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Nullable
    public static LargeEarthCoinEntity placeOrThrow(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(PLACE_REACH));
        AABB sweep = player.getBoundingBox().expandTowards(look.scale(PLACE_REACH)).inflate(1.0);
        EntityHitResult onCoin = ProjectileUtil.getEntityHitResult(level, player, eye, end, sweep,
                e -> e instanceof LargeEarthCoinEntity);

        LargeEarthCoinEntity coin;
        if (onCoin != null && onCoin.getEntity() instanceof LargeEarthCoinEntity base) {
            // Stacked into a makeshift lookout tower: same orientation, resting on the coin below.
            coin = LargeEarthCoinEntity.create(level, new Vec3(base.getX(), base.getBoundingBox().maxY, base.getZ()),
                    base.getYRot(), base.isFlat());
        } else {
            BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos at = hit.getBlockPos().relative(hit.getDirection());
                coin = LargeEarthCoinEntity.create(level, Vec3.atBottomCenterOf(at), player.getYRot(), player.isShiftKeyDown());
            } else if (EarthBenders.isEarthbender(player)) {
                coin = LargeEarthCoinEntity.create(level,
                        eye.add(look.scale(2.0)).subtract(0, LargeEarthCoinEntity.HEIGHT / 2, 0), player.getYRot(), false);
                if (!level.noCollision(coin, coin.getBoundingBox())) return null;
                level.addFreshEntity(coin);
                coin.hurl(player, look);
                return coin;
            } else {
                player.displayClientMessage(Component.translatable("message.avatarbending.large_coin_needs_bender"), true);
                return null;
            }
        }
        if (!level.noCollision(coin, coin.getBoundingBox())) return null;
        level.addFreshEntity(coin);
        EarthSounds.play(level, null, coin.getX(), coin.getY(), coin.getZ(), EarthSounds.LARGE_COIN_PLACE,
                SoundSource.BLOCKS, 1.0f, 1.0f);
        return coin;
    }
}
```

- [ ] **Step 3: Registration**

Append to `EarthEntities` (import `com.avatarbending.entity.earth.LargeEarthCoinEntity`):

```java
    /** interfaces.md: LARGE_EARTH_COIN (P-9). */
    public static final RegistryObject<EntityType<LargeEarthCoinEntity>> LARGE_EARTH_COIN = ENTITIES.register("large_earth_coin",
            () -> EntityType.Builder.<LargeEarthCoinEntity>of(LargeEarthCoinEntity::new, MobCategory.MISC)
                    .sized(3.0f, 3.0f).clientTrackingRange(10).updateInterval(2).build("avatarbending:large_earth_coin"));
```

Append to `EarthItems` (import `com.avatarbending.item.earth.LargeEarthCoinItem`):

```java
    // Plan 3D Task 7 — the large earth coin (earth spec 6, P-9)
    public static final RegistryObject<Item> LARGE_EARTH_COIN = ITEMS.register("large_earth_coin",
            () -> new LargeEarthCoinItem(new Item.Properties().stacksTo(4)));
```

- [ ] **Step 4: The renderer**

`src/main/java/com/avatarbending/client/earth/LargeEarthCoinRenderer.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.LargeEarthCoinEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The coin as a stepped disc: twelve 4-pixel rows whose widths follow a 24-pixel-radius circle,
 * with the four middle rows split around a 16-pixel (one block) square hole. Built upright in the
 * XY plane, 48 px (3 blocks) across and 8 px (0.5 block) thick; laid flat by a 90 degree X rotation.
 */
public class LargeEarthCoinRenderer extends EntityRenderer<LargeEarthCoinEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(AvatarBending.MODID, "large_earth_coin"), "main");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/large_earth_coin.png");

    private final ModelPart disc;

    public LargeEarthCoinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.disc = context.bakeLayer(LAYER).getChild("disc");
        this.shadowRadius = 1.2f;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder b = CubeListBuilder.create();
        for (int row = 0; row < 12; row++) {
            float y0 = row * 4f;
            float mid = y0 + 2f - 24f;
            int half = (int) Math.floor(Math.sqrt(24f * 24f - mid * mid));
            if (row >= 4 && row < 8) {
                b.texOffs(0, 0).addBox(-half, y0, -4f, half - 8, 4f, 8f);
                b.texOffs(0, 0).addBox(8f, y0, -4f, half - 8, 4f, 8f);
            } else {
                b.texOffs(0, 0).addBox(-half, y0, -4f, half * 2, 4f, 8f);
            }
        }
        mesh.getRoot().addOrReplaceChild("disc", b, PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void render(LargeEarthCoinEntity coin, float entityYaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-coin.getYRot()));
        if (coin.isFlat()) {
            pose.translate(0.0, LargeEarthCoinEntity.THICKNESS / 2, 0.0);
            pose.mulPose(Axis.XP.rotationDegrees(90f));
            pose.translate(0.0, -LargeEarthCoinEntity.HEIGHT / 2, 0.0);
        }
        disc.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(coin, entityYaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(LargeEarthCoinEntity coin) {
        return TEXTURE;
    }
}
```

In `EarthEquipmentClientSetup` add this method:

```java
    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LargeEarthCoinRenderer.LAYER, LargeEarthCoinRenderer::createLayer);
    }
```

and this line inside `registerRenderers`:

```java
        event.registerEntityRenderer(EarthEntities.LARGE_EARTH_COIN.get(), LargeEarthCoinRenderer::new);
```

- [ ] **Step 5: Textures and lang**

`build_scripts/earth/generate_large_earth_coin_textures.py`:

```python
"""Large earth coin: the 16x16 icon and the 128x64 entity texture (bronze with patina).

    python build_scripts/earth/generate_large_earth_coin_textures.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import TEX_ENTITY, TEX_ITEM, fill_rect, hash01, item_model, new, save  # noqa: E402

BRONZE, BRONZE_DARK, PATINA = (170, 128, 66), (118, 84, 40), (96, 140, 110)


def icon():
    img = new(16, 16)
    for x in range(16):
        for y in range(16):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 7.2 ** 2 and not (5 <= x <= 10 and 5 <= y <= 10):
                fill_rect(img, x, y, x + 1, y + 1, BRONZE_DARK if (x + y) % 5 == 0 else BRONZE, 1)
    for x in range(4, 12):                              # raised rim around the square hole
        for y in (4, 11):
            fill_rect(img, x, y, x + 1, y + 1, BRONZE_DARK, 2)
    return img


def entity_texture():
    img = new(128, 64)
    for x in range(128):
        for y in range(64):
            base = PATINA if hash01(x // 4, y // 4, 3) > 0.86 else (BRONZE_DARK if hash01(x, y, 4) > 0.8 else BRONZE)
            fill_rect(img, x, y, x + 1, y + 1, base, 5, 14)
    return img


def main():
    save(icon(), TEX_ITEM, 'large_earth_coin.png')
    item_model('large_earth_coin')
    save(entity_texture(), TEX_ENTITY, 'large_earth_coin.png')
    print('wrote the large earth coin icon and entity texture')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_large_earth_coin_textures.py`. Append to `en_us.json`:

```json
  "item.avatarbending.large_earth_coin": "Large Earth Coin",
  "entity.avatarbending.large_earth_coin": "Large Earth Coin",
  "message.avatarbending.large_coin_needs_bender": "A ten-foot coin moves only for an earthbender"
```

Deviation (labelled): the emblem is not drawn on the entity — the box UVs of a stepped disc cannot carry one centred emblem; the coin reads as bronze with patina. The item icon carries the square hole.

- [ ] **Step 6: GameTests — all four canon uses**

`src/main/java/com/avatarbending/gametest/earth/LargeEarthCoinGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.LargeEarthCoinEntity;
import com.avatarbending.item.earth.LargeEarthCoinItem;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LargeEarthCoinGameTests {
    private LargeEarthCoinGameTests() {}

    @GameTest(template = "empty")
    public static void coinsStandSideBySideAsAWall(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        // Both players look down at the floor three blocks ahead; the coins stand across their view.
        ServerPlayer a = EarthEquipmentTestSupport.detached(helper, 3.5, 1, 3.5, 0f, 28f);
        ServerPlayer b = EarthEquipmentTestSupport.detached(helper, 6.5, 1, 3.5, 0f, 28f);
        LargeEarthCoinEntity left = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), a);
        LargeEarthCoinEntity right = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), b);

        helper.assertTrue(left != null && right != null, "both coins must be placed, side by side");
        helper.assertFalse(left.isFlat(), "placed coins stand upright");
        helper.assertTrue(left.faceAlongZ(), "the disc stands across the placer's view");
        helper.assertTrue(Math.abs(left.getBoundingBox().getXsize() - 3.0) < 1e-6
                && Math.abs(left.getBoundingBox().getZsize() - 0.5) < 1e-6, "3 wide, 0.5 thick");
        helper.assertTrue(left.canBeCollidedWith(), "a coin is a wall, not a ghost");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void flatCoinsStackIntoATower(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer placer = EarthEquipmentTestSupport.detached(helper, 8.5, 1, 3.5, 0f, 28f);
        placer.setShiftKeyDown(true);
        LargeEarthCoinEntity base = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), placer);
        helper.assertTrue(base != null && base.isFlat(), "sneak-placing lays the coin flat");

        // From the side, the stacker looks at the flat coin: the item stacks onto the coin it sees.
        ServerPlayer stacker = EarthEquipmentTestSupport.detached(helper, 4.5, 1, 6.5, -90f, 17f);
        LargeEarthCoinEntity top = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), stacker);
        helper.assertTrue(top != null, "the second coin must be stacked");
        helper.assertTrue(Math.abs(top.getY() - base.getBoundingBox().maxY) < 1e-6, "it rests on the first coin");

        helper.runAtTickTime(20, () -> {
            helper.assertTrue(top.getY() >= base.getBoundingBox().maxY - 1e-3,
                    "after a second of gravity the upper coin still stands on the lower one");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void anEarthbenderRiderDrivesTheCoin(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        Vec3 start = EarthEquipmentTestSupport.at(helper, 8.5, 1, 2.5);
        LargeEarthCoinEntity coin = LargeEarthCoinEntity.create(helper.getLevel(), start, 90f, false);
        helper.getLevel().addFreshEntity(coin);
        ServerPlayer rider = EarthEquipmentTestSupport.networked(helper, 8.5, 2, 2.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(rider, Element.EARTH, MasteryTier.NOVICE);

        helper.assertTrue(coin.interact(rider, InteractionHand.MAIN_HAND).consumesAction(), "a player steps into the hole");
        helper.assertTrue(rider.getVehicle() == coin, "the rider stands in the centre hole");
        rider.stopRiding();   // the detached rider is never ticked by the level; drive the real step directly

        rider.zza = 1.0f;
        for (int i = 0; i < 10; i++) coin.driveTick(rider);
        helper.assertTrue(coin.getZ() - start.z >= 2.0,
                "an earthbender rolls the coin along (moved " + (coin.getZ() - start.z) + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aNonbenderCannotDriveTheCoin(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        Vec3 start = EarthEquipmentTestSupport.at(helper, 8.5, 1, 2.5);
        LargeEarthCoinEntity coin = LargeEarthCoinEntity.create(helper.getLevel(), start, 90f, false);
        helper.getLevel().addFreshEntity(coin);
        ServerPlayer rider = EarthEquipmentTestSupport.detached(helper, 8.5, 2, 2.5, 0f, 0f);
        rider.zza = 1.0f;
        for (int i = 0; i < 10; i++) coin.driveTick(rider);
        helper.assertTrue(Math.abs(coin.getZ() - start.z) < 0.01, "a non-bender only stands in it");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void anEarthbenderHurlsTheCoin(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer thrower = EarthEquipmentTestSupport.detached(helper, 8.5, 1, 0.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(thrower, Element.EARTH, MasteryTier.NOVICE);
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 8));
        float health = target.getHealth();

        LargeEarthCoinEntity coin = LargeEarthCoinItem.placeOrThrow(helper.getLevel(), thrower);
        helper.assertTrue(coin != null && coin.isThrown(), "looking at the air, an earthbender throws the coin");
        helper.assertTrue(coin.getType() == EarthEntities.LARGE_EARTH_COIN.get(), "it is the interfaces.md entity type");
        helper.succeedWhen(() -> helper.assertTrue(target.getHealth() < health, "the thrown coin strikes"));
    }
}
```

- [ ] **Step 7: Run and commit**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All N required tests passed :)`, N = previous + 5.
Prove it can fail: (a) make `canBeCollidedWith` return false → `flatCoinsStackIntoATower` red (the upper coin sinks through); (b) drop the `EarthBenders.isEarthbender(driver)` condition → `aNonbenderCannotDriveTheCoin` red; (c) delete `strikeAlong(motion)` → `anEarthbenderHurlsTheCoin` red. Restore, green. Report.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/entity/earth/LargeEarthCoinEntity.java \
        src/main/java/com/avatarbending/item/earth/LargeEarthCoinItem.java \
        src/main/java/com/avatarbending/client/earth/LargeEarthCoinRenderer.java \
        src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java \
        src/main/java/com/avatarbending/registry/EarthEntities.java \
        src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/gametest/earth/LargeEarthCoinGameTests.java \
        build_scripts/earth/generate_large_earth_coin_textures.py \
        src/main/resources/assets/avatarbending/textures/item/large_earth_coin.png \
        src/main/resources/assets/avatarbending/textures/entity/large_earth_coin.png \
        src/main/resources/assets/avatarbending/models/item/large_earth_coin.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): large earth coin entity - wall, tower, vehicle and thrown shot (P-9)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---
### Task 8: The badgermole — blind, vibration-sensing, calmed by music (P-7)

Earth spec 3 and 6-7: badgermoles are enormous, blind, brown-furred with one white stripe between two black ones down the back and white mask-like patches on the face. They enjoy music, which puts them in an almost tranquil state; hostile if approached without music. They are the earthbending master in every sense that matters — Oma, Shu and Toph learned from them.

**Ruling P-7 applied:** GeckoLib 4.8.4 entity, model/texture/animations generated by script; pacified by music — a note block played, a jukebox starting a disc, or a goat horn used within 16 blocks (Forge's `VanillaGameEvent` for `GameEvent.NOTE_BLOCK_PLAY` / `JUKEBOX_PLAY` / `INSTRUMENT_PLAY`, verified; ServerLevel posts it for every vanilla game event) — for 5 minutes (6000 ticks); otherwise hostile to players within 6 blocks; **not** a rideable mount and no path paving (deferred to Phase 5).

**Rulings baked into this task:**
- Ruling: blind = the badgermole has no sight-based targeting at all. It "hears" players through the ground: every 10 ticks it samples each nearby player's position; a player who moved at least 0.3 blocks since the last sample (or rose/fell that much), is not sneaking, and is within 6 blocks becomes its target, walls or no walls, light or no light. Sneaking players make no vibration (the same rule vanilla's sculk uses). A target that stops moving is forgotten after 40 ticks — cost if wrong: two constants.
- Ruling: the badgermole never spawns naturally; the cavern controller (Task 11) keeps two alive; a spawn egg exists for testing and creative play — cost if wrong: none.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/VibrationSense.java`
- Create: `src/main/java/com/avatarbending/entity/earth/BadgermoleEntity.java`
- Create: `src/main/java/com/avatarbending/entity/earth/BadgermoleVibrationTargetGoal.java`
- Create: `src/main/java/com/avatarbending/entity/earth/BadgermoleCircleGoal.java`
- Create: `src/main/java/com/avatarbending/entity/earth/BadgermoleLeadGoal.java`
- Create: `src/main/java/com/avatarbending/world/earth/BadgermoleMusic.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthEntityAttributes.java`
- Create: `src/main/java/com/avatarbending/client/earth/BadgermoleModel.java`
- Create: `src/main/java/com/avatarbending/client/earth/BadgermoleRenderer.java`
- Modify: `src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java` (+1 renderer line)
- Modify: `src/main/java/com/avatarbending/registry/EarthEntities.java` (append `BADGERMOLE`)
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java` (append the spawn egg)
- Create: `build_scripts/earth/generate_badgermole_assets.py`
- Create (generated): `assets/avatarbending/geo/entity/badgermole.geo.json`, `assets/avatarbending/animations/entity/badgermole.animation.json`, `assets/avatarbending/textures/entity/badgermole.png`, `assets/avatarbending/models/item/badgermole_spawn_egg.json`
- Modify: `en_us.json` (append)
- Test: `src/test/java/com/avatarbending/core/earth/VibrationSenseTest.java`
- Test: `src/test/java/com/avatarbending/core/earth/BadgermoleAssetsTest.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/BadgermoleGameTests.java`

**Interfaces:**
- Consumes: `EarthSounds.BADGERMOLE_*`, GeckoLib (`GeoEntity`, `AnimatableInstanceCache`, `GeckoLibUtil.createInstanceCache`, `AnimatableManager.ControllerRegistrar`, `AnimationController`, `RawAnimation`, `GeoModel`, `GeoEntityRenderer`), Forge `VanillaGameEvent`, `EntityAttributeCreationEvent`, `ForgeSpawnEggItem`.
- Produces: `VibrationSense.HOSTILE_RANGE = 6.0`, `MOVE_THRESHOLD = 0.3`, `SAMPLE_TICKS = 10`, `FORGET_TICKS = 40`, `PACIFY_TICKS = 6000`, `MUSIC_RADIUS = 16.0`, `static boolean perceives(double dx, double dy, double dz, boolean sneaking, double distance)`; `EarthEntities.BADGERMOLE` (interfaces.md name); `EarthItems.BADGERMOLE_SPAWN_EGG`; `BadgermoleEntity`: `static AttributeSupplier.Builder createAttributes()`, `void updateVibrationTarget(Iterable<? extends Player>, long now)`, `boolean isPacified(long)`, `void pacify(long until)`, `boolean isTeaching()`, `@Nullable BlockPos getHome()`, `void setHome(BlockPos)`, `@Nullable UUID getCircleTarget()`, `void setCircleTarget(@Nullable UUID)`, `@Nullable BlockPos getLeadPad()`, `void setLeadPad(@Nullable BlockPos)`; `BadgermoleMusic.pacifyNear(ServerLevel, Vec3) : int`.

- [ ] **Step 1: Failing vibration test**

`src/test/java/com/avatarbending/core/earth/VibrationSenseTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VibrationSenseTest {
    @Test
    void aWalkingPlayerNearbyIsFelt() {
        assertTrue(VibrationSense.perceives(1.0, 0, 0, false, 4.0));
        assertTrue(VibrationSense.perceives(0, 0, VibrationSense.MOVE_THRESHOLD, false, 4.0), "exactly the threshold");
        assertTrue(VibrationSense.perceives(0, 0.5, 0, false, 4.0), "landing from a jump shakes the ground");
    }

    @Test
    void stillnessSneakingAndDistanceAreSilent() {
        assertFalse(VibrationSense.perceives(0.1, 0, 0.1, false, 4.0), "shuffling in place is below the threshold");
        assertFalse(VibrationSense.perceives(1.0, 0, 0, true, 4.0), "sneaking makes no vibration");
        assertFalse(VibrationSense.perceives(1.0, 0, 0, false, VibrationSense.HOSTILE_RANGE + 0.01), "too far");
    }
}
```

Run: `... -- bash ./gradlew test --tests "com.avatarbending.core.earth.VibrationSenseTest" --console=plain` → FAIL (missing class).

- [ ] **Step 2: `VibrationSense`**

`src/main/java/com/avatarbending/core/earth/VibrationSense.java`:

```java
package com.avatarbending.core.earth;

/**
 * Badgermole senses (earth spec 3, 7; ruling P-7). Badgermoles are blind: they target by the
 * vibration of movement through the ground, never by sight or light. Music calms them.
 */
public final class VibrationSense {
    /** P-7: hostile to players within 6 blocks. */
    public static final double HOSTILE_RANGE = 6.0;
    /** Blocks travelled between two samples that count as a footfall (walking covers ~2). */
    public static final double MOVE_THRESHOLD = 0.3;
    /** Sampling interval; must be even because goal selection runs on even ticks. */
    public static final int SAMPLE_TICKS = 10;
    /** A target that stops making vibration is forgotten after this long. */
    public static final int FORGET_TICKS = 40;
    /** P-7: music pacifies for 5 minutes. */
    public static final long PACIFY_TICKS = 6000L;
    /** P-7: music within 16 blocks. */
    public static final double MUSIC_RADIUS = 16.0;

    private VibrationSense() {}

    public static boolean perceives(double dx, double dy, double dz, boolean sneaking, double distance) {
        if (sneaking || distance > HOSTILE_RANGE) return false;
        return Math.sqrt(dx * dx + dz * dz) >= MOVE_THRESHOLD || Math.abs(dy) >= MOVE_THRESHOLD;
    }
}
```

Run the test → PASS, 2 tests. Prove it can fail: remove `sneaking ||` → red; restore → green. Report.

- [ ] **Step 3: The entity and its goals**

`src/main/java/com/avatarbending/entity/earth/BadgermoleEntity.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.core.earth.VibrationSense;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The badgermole (earth spec 3, 6, 7; ruling P-7): enormous, blind, brown-furred with one white
 * stripe between two black down the back and white mask-like face patches. Targets by vibration
 * only (VibrationSense), calmed by music (BadgermoleMusic), and — inside its cavern — the
 * teacher of the neutral-jing trial (circle and lead orders from the trial service).
 */
public class BadgermoleEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.badgermole.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.badgermole.walk");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<UUID, Vec3> lastHeard = new HashMap<>();
    private long pacifiedUntil;
    private long lastPerceivedTarget;
    @Nullable private BlockPos home;
    @Nullable private UUID circleTarget;
    @Nullable private BlockPos leadPad;

    public BadgermoleEntity(EntityType<? extends BadgermoleEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BadgermoleCircleGoal(this));
        goalSelector.addGoal(1, new BadgermoleLeadGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        targetSelector.addGoal(1, new BadgermoleVibrationTargetGoal(this));
    }

    public boolean isPacified(long now) {
        return now < pacifiedUntil;
    }

    public void pacify(long until) {
        if (until > pacifiedUntil) pacifiedUntil = until;
        setTarget(null);
    }

    /** True while the trial service has it circling a student or leading the follow sequence. */
    public boolean isTeaching() {
        return circleTarget != null || leadPad != null;
    }

    @Nullable public BlockPos getHome() { return home; }
    public void setHome(BlockPos home) { this.home = home.immutable(); }
    @Nullable public UUID getCircleTarget() { return circleTarget; }
    public void setCircleTarget(@Nullable UUID player) { this.circleTarget = player; if (player != null) setTarget(null); }
    @Nullable public BlockPos getLeadPad() { return leadPad; }
    public void setLeadPad(@Nullable BlockPos pad) { this.leadPad = pad == null ? null : pad.immutable(); if (pad != null) setTarget(null); }

    /**
     * The blind hunt: remembers where each candidate was at the last sample, and targets the
     * nearest one whose movement since then is felt (VibrationSense). No line of sight, no light.
     */
    public void updateVibrationTarget(Iterable<? extends Player> candidates, long now) {
        if (isPacified(now) || isTeaching()) {
            lastHeard.clear();
            if (getTarget() != null) setTarget(null);
            return;
        }
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player p : candidates) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                lastHeard.remove(p.getUUID());
                continue;
            }
            Vec3 pos = p.position();
            Vec3 previous = lastHeard.put(p.getUUID(), pos);
            if (previous == null) continue;
            double distance = distanceTo(p);
            if (VibrationSense.perceives(pos.x - previous.x, pos.y - previous.y, pos.z - previous.z,
                    p.isShiftKeyDown(), distance) && distance < bestDistance) {
                best = p;
                bestDistance = distance;
            }
        }
        if (best != null) {
            setTarget(best);
            lastPerceivedTarget = now;
        } else if (getTarget() != null && now - lastPerceivedTarget > VibrationSense.FORGET_TICKS) {
            setTarget(null);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() { return EarthSounds.BADGERMOLE_AMBIENT.get(); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return EarthSounds.BADGERMOLE_HURT.get(); }

    @Override
    protected SoundEvent getDeathSound() { return EarthSounds.BADGERMOLE_DEATH.get(); }

    @Override
    public int getAmbientSoundInterval() { return 200; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("PacifiedUntil", pacifiedUntil);
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        pacifiedUntil = tag.getLong("PacifiedUntil");
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5,
                state -> state.setAndContinue(state.isMoving() ? WALK : IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
```

`src/main/java/com/avatarbending/entity/earth/BadgermoleVibrationTargetGoal.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.core.earth.VibrationSense;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.List;

/** Samples nearby players every SAMPLE_TICKS and hands them to updateVibrationTarget. */
public class BadgermoleVibrationTargetGoal extends Goal {
    private final BadgermoleEntity mole;

    public BadgermoleVibrationTargetGoal(BadgermoleEntity mole) {
        this.mole = mole;
        setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        return mole.tickCount % VibrationSense.SAMPLE_TICKS == 0;
    }

    @Override
    public void start() {
        List<Player> near = mole.level().getEntitiesOfClass(Player.class,
                mole.getBoundingBox().inflate(VibrationSense.HOSTILE_RANGE + 2.0));
        mole.updateVibrationTarget(near, mole.level().getGameTime());
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}
```

`src/main/java/com/avatarbending/entity/earth/BadgermoleCircleGoal.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.registry.EarthSounds;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/**
 * Neutral-jing beat 2 (earth spec 3): "the badgermoles circle ... an approaching, sniffing,
 * enormous blind animal doing nothing in particular". Every 60 ticks the mole walks to the next
 * point of a 3.5-block ring round the student; every fourth leg it closes to 1.8 blocks and sniffs.
 */
public class BadgermoleCircleGoal extends Goal {
    public static final double RADIUS = 3.5;
    public static final double SNIFF_RADIUS = 1.8;
    public static final int LEG_TICKS = 60;

    private final BadgermoleEntity mole;
    private int timer;
    private int leg;

    public BadgermoleCircleGoal(BadgermoleEntity mole) {
        this.mole = mole;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mole.getCircleTarget() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        timer = 0;
    }

    @Override
    public void tick() {
        Player student = mole.level().getPlayerByUUID(mole.getCircleTarget());
        if (student == null) return;
        mole.getLookControl().setLookAt(student, 30f, 30f);
        if (timer-- > 0) return;
        timer = LEG_TICKS;
        leg++;
        boolean sniff = leg % 4 == 0;
        double angle = leg * (Math.PI / 3.5) + mole.getId();
        double r = sniff ? SNIFF_RADIUS : RADIUS;
        mole.getNavigation().moveTo(student.getX() + Math.cos(angle) * r, student.getY(),
                student.getZ() + Math.sin(angle) * r, 0.6);
        if (sniff) mole.playSound(EarthSounds.BADGERMOLE_SNIFF.get(), 1.0f, 1.0f);
    }
}
```

`src/main/java/com/avatarbending/entity/earth/BadgermoleLeadGoal.java`:

```java
package com.avatarbending.entity.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Neutral-jing beat 3 (earth spec 3): the lead badgermole walks to the pad it will stamp. */
public class BadgermoleLeadGoal extends Goal {
    private final BadgermoleEntity mole;
    private int timer;

    public BadgermoleLeadGoal(BadgermoleEntity mole) {
        this.mole = mole;
        setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return mole.getLeadPad() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        BlockPos pad = mole.getLeadPad();
        if (pad == null || timer-- > 0) return;
        timer = 20;
        if (mole.distanceToSqr(pad.getX() + 0.5, pad.getY() + 1.0, pad.getZ() + 0.5) > 2.25) {
            mole.getNavigation().moveTo(pad.getX() + 0.5, pad.getY() + 1.0, pad.getZ() + 0.5, 0.8);
        }
    }
}
```

- [ ] **Step 4: Music, attributes, registration**

`src/main/java/com/avatarbending/world/earth/BadgermoleMusic.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.VibrationSense;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Badgermoles and music (earth spec 7): canon shows nomads pacifying them with song. A note block
 * played, a jukebox starting a disc or a goat horn sounded within 16 blocks pacifies every
 * badgermole in range for 5 minutes (P-7).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class BadgermoleMusic {
    private BadgermoleMusic() {}

    @SubscribeEvent
    public static void onVanillaGameEvent(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        GameEvent e = event.getVanillaEvent();
        if (e != GameEvent.NOTE_BLOCK_PLAY && e != GameEvent.JUKEBOX_PLAY && e != GameEvent.INSTRUMENT_PLAY) return;
        pacifyNear(level, event.getEventPosition());
    }

    public static int pacifyNear(ServerLevel level, Vec3 at) {
        double r = VibrationSense.MUSIC_RADIUS;
        long now = level.getGameTime();
        int count = 0;
        for (BadgermoleEntity mole : level.getEntitiesOfClass(BadgermoleEntity.class, AABB.ofSize(at, 2 * r, 2 * r, 2 * r))) {
            if (mole.distanceToSqr(at) > r * r) continue;
            boolean wasCalm = mole.isPacified(now);
            mole.pacify(now + VibrationSense.PACIFY_TICKS);
            count++;
            if (!wasCalm) {
                level.playSound(null, mole.getX(), mole.getY(), mole.getZ(),
                        EarthSounds.BADGERMOLE_PACIFIED.get(), SoundSource.NEUTRAL, 1.0f, 1.0f);
            }
        }
        return count;
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthEntityAttributes.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthEntities;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Attribute suppliers for earth mobs (mod bus). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EarthEntityAttributes {
    private EarthEntityAttributes() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(EarthEntities.BADGERMOLE.get(), BadgermoleEntity.createAttributes().build());
    }
}
```

Append to `EarthEntities` (import `com.avatarbending.entity.earth.BadgermoleEntity`):

```java
    /** interfaces.md: BADGERMOLE (P-7). */
    public static final RegistryObject<EntityType<BadgermoleEntity>> BADGERMOLE = ENTITIES.register("badgermole",
            () -> EntityType.Builder.<BadgermoleEntity>of(BadgermoleEntity::new, MobCategory.CREATURE)
                    .sized(2.2f, 1.8f).clientTrackingRange(10).build("avatarbending:badgermole"));
```

Append to `EarthItems` (import `net.minecraftforge.common.ForgeSpawnEggItem`):

```java
    // Plan 3D Task 8 — badgermole spawn egg (brown with a white stripe)
    public static final RegistryObject<Item> BADGERMOLE_SPAWN_EGG = ITEMS.register("badgermole_spawn_egg",
            () -> new ForgeSpawnEggItem(EarthEntities.BADGERMOLE, 0x6B4A2E, 0xF2EFE6, new Item.Properties()));
```

- [ ] **Step 5: Client model and renderer**

`src/main/java/com/avatarbending/client/earth/BadgermoleModel.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.BadgermoleEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** Resource locations of the generated badgermole geo model, texture and animations. */
public class BadgermoleModel extends GeoModel<BadgermoleEntity> {
    private static final ResourceLocation MODEL = new ResourceLocation(AvatarBending.MODID, "geo/entity/badgermole.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation(AvatarBending.MODID, "textures/entity/badgermole.png");
    private static final ResourceLocation ANIMATIONS = new ResourceLocation(AvatarBending.MODID, "animations/entity/badgermole.animation.json");

    @Override
    public ResourceLocation getModelResource(BadgermoleEntity animatable) { return MODEL; }

    @Override
    public ResourceLocation getTextureResource(BadgermoleEntity animatable) { return TEXTURE; }

    @Override
    public ResourceLocation getAnimationResource(BadgermoleEntity animatable) { return ANIMATIONS; }
}
```

`src/main/java/com/avatarbending/client/earth/BadgermoleRenderer.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.BadgermoleEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BadgermoleRenderer extends GeoEntityRenderer<BadgermoleEntity> {
    public BadgermoleRenderer(EntityRendererProvider.Context context) {
        super(context, new BadgermoleModel());
        this.shadowRadius = 1.1f;
    }
}
```

Inside `EarthEquipmentClientSetup.registerRenderers` add:

```java
        event.registerEntityRenderer(EarthEntities.BADGERMOLE.get(), BadgermoleRenderer::new);
```

- [ ] **Step 6: Generate the model, animations and texture**

`build_scripts/earth/generate_badgermole_assets.py`:

```python
"""Badgermole assets for GeckoLib 4 (earth spec 3, 6; ruling P-7).

    python build_scripts/earth/generate_badgermole_assets.py

Writes the Bedrock-format geo model (front = -Z, pixels, Y up), two looping animations
(idle: breathing and a slow blind head sweep; walk: diagonal-pair leg swing), a 256x128 texture
with brown fur, ONE white stripe between TWO black stripes down the back, white mask-like face
patches and closed (blind) eyes, big pale digging claws, and the spawn-egg item model.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import ASSETS, MODELS_ITEM, TEX_ENTITY, fill_rect, new, put, save, write_json  # noqa: E402

TEX_W, TEX_H = 256, 128

# name -> (parent, pivot, origin, size, uv)
BONES = [
    ('root', None, [0, 0, 0], None, None, None),
    ('body', 'root', [0, 12, 0], [-16, 8, -20], [32, 22, 40], [0, 0]),
    ('head', 'body', [0, 20, -20], [-10, 12, -36], [20, 16, 16], [144, 0]),
    ('snout', 'head', [0, 16, -36], [-5, 13, -42], [10, 8, 6], [144, 32]),
    ('leg_front_left', 'body', [9, 12, -12], [5, 0, -16], [9, 12, 9], [0, 64]),
    ('leg_front_right', 'body', [-9, 12, -12], [-14, 0, -16], [9, 12, 9], [0, 64]),
    ('leg_back_left', 'body', [9, 12, 12], [5, 0, 8], [9, 12, 9], [0, 64]),
    ('leg_back_right', 'body', [-9, 12, 12], [-14, 0, 8], [9, 12, 9], [0, 64]),
    ('claw_left', 'leg_front_left', [9, 0, -16], [4, 0, -22], [11, 3, 6], [40, 64]),
    ('claw_right', 'leg_front_right', [-9, 0, -16], [-15, 0, -22], [11, 3, 6], [40, 64]),
    ('tail', 'body', [0, 24, 20], [-3, 20, 20], [6, 6, 8], [80, 64]),
]

FUR, FUR_DARK, BELLY = (107, 74, 46), (82, 56, 34), (138, 104, 72)
WHITE, BLACK, CLAW, NOSE = (242, 239, 230), (24, 22, 20), (226, 214, 186), (58, 40, 38)


def geo():
    bones = []
    for name, parent, pivot, origin, size, uv in BONES:
        bone = {'name': name, 'pivot': pivot}
        if parent:
            bone['parent'] = parent
        if origin:
            bone['cubes'] = [{'origin': origin, 'size': size, 'uv': uv}]
        bones.append(bone)
    return {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.badgermole', 'texture_width': TEX_W, 'texture_height': TEX_H,
                        'visible_bounds_width': 4, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]},
        'bones': bones}]}


def swing(a):
    return {'0.0': [-a, 0, 0], '0.6': [a, 0, 0], '1.2': [-a, 0, 0]}


def animations():
    return {'format_version': '1.8.0', 'animations': {
        'animation.badgermole.idle': {'loop': True, 'animation_length': 4.0, 'bones': {
            'body': {'scale': {'0.0': [1.0, 1.0, 1.0], '2.0': [1.0, 1.03, 1.0], '4.0': [1.0, 1.0, 1.0]}},
            'head': {'rotation': {'0.0': [0.0, 0.0, 0.0], '1.5': [6.0, 8.0, 0.0], '3.0': [4.0, -6.0, 0.0], '4.0': [0.0, 0.0, 0.0]}},
            'snout': {'rotation': {'0.0': [0.0, 0.0, 0.0], '0.25': [-4.0, 0.0, 0.0], '0.5': [0.0, 0.0, 0.0]}}}},
        'animation.badgermole.walk': {'loop': True, 'animation_length': 1.2, 'bones': {
            'leg_front_left': {'rotation': swing(22.0)},
            'leg_back_right': {'rotation': swing(22.0)},
            'leg_front_right': {'rotation': swing(-22.0)},
            'leg_back_left': {'rotation': swing(-22.0)},
            'body': {'rotation': {'0.0': [0, 0, 2.0], '0.6': [0, 0, -2.0], '1.2': [0, 0, 2.0]}},
            'head': {'rotation': {'0.0': [4.0, 0, 0], '0.6': [-2.0, 0, 0], '1.2': [4.0, 0, 0]}}}}}}


def faces(uv, size):
    (u, v), (w, h, d) = uv, size
    return {'top': (u + d, v, u + d + w, v + d), 'bottom': (u + d + w, v, u + d + 2 * w, v + d),
            'side_a': (u, v + d, u + d, v + d + h), 'front': (u + d, v + d, u + d + w, v + d + h),
            'side_b': (u + d + w, v + d, u + 2 * d + w, v + d + h), 'back': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h)}


def texture():
    img = new(TEX_W, TEX_H)
    for name, parent, pivot, origin, size, uv in BONES:
        if not origin:
            continue
        colour = CLAW if name.startswith('claw') else FUR
        for face, (x0, y0, x1, y1) in faces(uv, size).items():
            shade = BELLY if face == 'bottom' and not name.startswith('claw') else colour
            fill_rect(img, x0, y0, x1, y1, shade, len(name), 16)
    # Down the back: one white stripe between two black ones (body top face, then head top, then tail top).
    for (x0, y0, x1, y1), (b0, w0, w1, b1) in [
            (faces([0, 0], [32, 22, 40])['top'], (11, 13, 19, 21)),
            (faces([144, 0], [20, 16, 16])['top'], (6, 8, 12, 14)),
            (faces([80, 64], [6, 6, 8])['top'], (1, 2, 4, 5))]:
        fill_rect(img, x0 + b0, y0, x0 + w0, y1, BLACK, 90, 6)
        fill_rect(img, x0 + w0, y0, x0 + w1, y1, WHITE, 91, 6)
        fill_rect(img, x0 + w1, y0, x0 + b1, y1, BLACK, 92, 6)
    # The face: white mask-like patches, eyes closed (blind), a dark nose on the snout.
    fx0, fy0, _, _ = faces([144, 0], [20, 16, 16])['front']
    fill_rect(img, fx0 + 2, fy0 + 3, fx0 + 8, fy0 + 10, WHITE, 93, 6)
    fill_rect(img, fx0 + 12, fy0 + 3, fx0 + 18, fy0 + 10, WHITE, 94, 6)
    for x in (4, 5, 14, 15):
        put(img, fx0 + x, fy0 + 6, BLACK)
    sx0, sy0, _, _ = faces([144, 32], [10, 8, 6])['front']
    fill_rect(img, sx0 + 3, sy0 + 2, sx0 + 7, sy0 + 5, NOSE, 95, 6)
    return img


def main():
    write_json(geo(), ASSETS, 'geo', 'entity', 'badgermole.geo.json')
    write_json(animations(), ASSETS, 'animations', 'entity', 'badgermole.animation.json')
    save(texture(), TEX_ENTITY, 'badgermole.png')
    write_json({'parent': 'minecraft:item/template_spawn_egg'}, MODELS_ITEM, 'badgermole_spawn_egg.json')
    print('wrote badgermole geo, animations, texture and spawn egg model')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_badgermole_assets.py`.

- [ ] **Step 7: Asset consistency test (JUnit)**

`src/test/java/com/avatarbending/core/earth/BadgermoleAssetsTest.java`:

```java
package com.avatarbending.core.earth;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The generated GeckoLib assets agree with each other and with BadgermoleEntity's animation names. */
class BadgermoleAssetsTest {
    private static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "avatarbending");

    private static JsonObject read(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void animationsOnlyMoveBonesTheModelHas() throws IOException {
        JsonObject geo = read(ASSETS.resolve("geo/entity/badgermole.geo.json"));
        Set<String> bones = new HashSet<>();
        for (JsonElement b : geo.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
            bones.add(b.getAsJsonObject().get("name").getAsString());
        }
        JsonObject anims = read(ASSETS.resolve("animations/entity/badgermole.animation.json")).getAsJsonObject("animations");
        assertTrue(anims.has("animation.badgermole.idle"), "BadgermoleEntity plays animation.badgermole.idle");
        assertTrue(anims.has("animation.badgermole.walk"), "BadgermoleEntity plays animation.badgermole.walk");
        for (Map.Entry<String, JsonElement> anim : anims.entrySet()) {
            for (String bone : anim.getValue().getAsJsonObject().getAsJsonObject("bones").keySet()) {
                assertTrue(bones.contains(bone), anim.getKey() + " animates missing bone " + bone);
            }
        }
    }

    @Test
    void textureMatchesTheDeclaredSizeAndCarriesTheStripes() throws IOException {
        BufferedImage img = ImageIO.read(ASSETS.resolve("textures/entity/badgermole.png").toFile());
        assertEquals(256, img.getWidth());
        assertEquals(128, img.getHeight());
        // Body top face starts at (40, 0); stripes at columns 11-12 black, 13-18 white, 19-20 black.
        int black = img.getRGB(40 + 11, 20) & 0xFFFFFF;
        int white = img.getRGB(40 + 15, 20) & 0xFFFFFF;
        int fur = img.getRGB(40 + 3, 20) & 0xFFFFFF;
        assertTrue(((white >> 16) & 0xFF) > 200, "the white stripe");
        assertTrue(((black >> 16) & 0xFF) < 60, "a black stripe beside it");
        assertTrue(((fur >> 16) & 0xFF) > 60 && ((fur >> 16) & 0xFF) < 160, "brown fur either side");
    }
}
```

- [ ] **Step 8: Lang**

Append to `en_us.json`:

```json
  "entity.avatarbending.badgermole": "Badgermole",
  "item.avatarbending.badgermole_spawn_egg": "Badgermole Spawn Egg"
```

- [ ] **Step 9: GameTests — blind hunting, sneaking, music**

`src/main/java/com/avatarbending/gametest/earth/BadgermoleGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BadgermoleGameTests {
    private BadgermoleGameTests() {}

    private static BadgermoleEntity mole(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        return helper.spawnWithNoFreeWill(EarthEntities.BADGERMOLE.get(), new BlockPos(3, 1, 6));
    }

    /** Two samples: the second after the player moved by (dx, dz). */
    private static void hear(GameTestHelper helper, BadgermoleEntity mole, ServerPlayer p, double dx, double dz) {
        long t = helper.getLevel().getGameTime();
        mole.updateVibrationTarget(List.of(p), t);
        p.moveTo(p.getX() + dx, p.getY(), p.getZ() + dz, p.getYRot(), p.getXRot());
        mole.updateVibrationTarget(List.of(p), t + 10);
    }

    @GameTest(template = "empty")
    public static void aWalkingPlayerNearbyBecomesTheTarget(GameTestHelper helper) {
        BadgermoleEntity mole = mole(helper);
        ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 7.5, 1, 6.5, 0f, 0f);
        hear(helper, mole, walker, 0, 1.0);
        helper.assertTrue(mole.getTarget() == walker, "a moving player four blocks away is felt and targeted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aStillOrSneakingPlayerIsNotFelt(GameTestHelper helper) {
        BadgermoleEntity mole = mole(helper);
        ServerPlayer still = EarthEquipmentTestSupport.detached(helper, 7.5, 1, 6.5, 0f, 0f);
        hear(helper, mole, still, 0, 0);
        helper.assertTrue(mole.getTarget() == null, "standing still makes no vibration");

        ServerPlayer sneaker = EarthEquipmentTestSupport.detached(helper, 7.5, 1, 4.5, 0f, 0f);
        sneaker.setShiftKeyDown(true);
        hear(helper, mole, sneaker, 0, 1.0);
        helper.assertTrue(mole.getTarget() == null, "sneaking steps make no vibration");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blindnessMeansWallsDoNotHideYou(GameTestHelper helper) {
        BadgermoleEntity mole = mole(helper);
        for (int y = 1; y <= 4; y++) for (int z = 3; z <= 9; z++) helper.setBlock(5, y, z, Blocks.STONE);
        ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 7.5, 1, 6.5, 0f, 0f);
        hear(helper, mole, walker, 0, 1.0);
        helper.assertTrue(mole.getTarget() == walker, "it hunts by vibration, not by sight");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPlayerBeyondSixBlocksIsIgnored(GameTestHelper helper) {
        BadgermoleEntity mole = mole(helper);
        ServerPlayer far = EarthEquipmentTestSupport.detached(helper, 12.5, 1, 6.5, 0f, 0f);
        hear(helper, mole, far, 0, 1.0);
        helper.assertTrue(mole.getTarget() == null, "P-7: hostile only within six blocks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aNoteBlockCalmsTheBadgermole(GameTestHelper helper) {
        BadgermoleEntity mole = mole(helper);
        helper.setBlock(new BlockPos(10, 1, 6), Blocks.NOTE_BLOCK);
        // The real wiring: ServerLevel#gameEvent posts Forge's VanillaGameEvent, BadgermoleMusic listens.
        helper.getLevel().gameEvent(null, GameEvent.NOTE_BLOCK_PLAY, helper.absolutePos(new BlockPos(10, 1, 6)));
        helper.assertTrue(mole.isPacified(helper.getLevel().getGameTime()), "music puts it in a tranquil state");

        ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 7.5, 1, 6.5, 0f, 0f);
        hear(helper, mole, walker, 0, 1.0);
        helper.assertTrue(mole.getTarget() == null, "a calmed badgermole ignores footsteps");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void calmWearsOff(GameTestHelper helper) {
        BadgermoleEntity mole = mole(helper);
        mole.pacify(helper.getLevel().getGameTime() + 5);
        helper.runAtTickTime(10, () -> {
            helper.assertFalse(mole.isPacified(helper.getLevel().getGameTime()), "pacification is timed");
            ServerPlayer walker = EarthEquipmentTestSupport.detached(helper, 7.5, 1, 6.5, 0f, 0f);
            hear(helper, mole, walker, 0, 1.0);
            helper.assertTrue(mole.getTarget() == walker, "without music it hunts again");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theBadgermoleIsEnormousAndStays(GameTestHelper helper) {
        BadgermoleEntity mole = mole(helper);
        helper.assertTrue(mole.getMaxHealth() >= 80f, "enormous");
        helper.assertFalse(mole.removeWhenFarAway(1000.0), "the cavern's residents never despawn");
        helper.succeed();
    }
}
```

- [ ] **Step 10: Run and commit**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` then `... runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL (VibrationSenseTest 2, BadgermoleAssetsTest 2 new); `All N required tests passed :)`, N = previous + 7. The server log must contain no GeckoLib or attribute errors for `avatarbending:badgermole`.
Prove it can fail: (a) add `mole.pacify(...)` removal — comment the body of `BadgermoleMusic.onVanillaGameEvent` → `aNoteBlockCalmsTheBadgermole` red; (b) in `updateVibrationTarget` replace `p.isShiftKeyDown()` with `false` → `aStillOrSneakingPlayerIsNotFelt` red. Restore, green. Report.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/core/earth/VibrationSense.java \
        src/main/java/com/avatarbending/entity/earth/BadgermoleEntity.java \
        src/main/java/com/avatarbending/entity/earth/BadgermoleVibrationTargetGoal.java \
        src/main/java/com/avatarbending/entity/earth/BadgermoleCircleGoal.java \
        src/main/java/com/avatarbending/entity/earth/BadgermoleLeadGoal.java \
        src/main/java/com/avatarbending/world/earth/BadgermoleMusic.java \
        src/main/java/com/avatarbending/world/earth/EarthEntityAttributes.java \
        src/main/java/com/avatarbending/client/earth/BadgermoleModel.java \
        src/main/java/com/avatarbending/client/earth/BadgermoleRenderer.java \
        src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java \
        src/main/java/com/avatarbending/registry/EarthEntities.java \
        src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/gametest/earth/BadgermoleGameTests.java \
        src/test/java/com/avatarbending/core/earth/VibrationSenseTest.java \
        src/test/java/com/avatarbending/core/earth/BadgermoleAssetsTest.java \
        build_scripts/earth/generate_badgermole_assets.py \
        src/main/resources/assets/avatarbending/geo/entity/badgermole.geo.json \
        src/main/resources/assets/avatarbending/animations/entity/badgermole.animation.json \
        src/main/resources/assets/avatarbending/textures/entity/badgermole.png \
        src/main/resources/assets/avatarbending/models/item/badgermole_spawn_egg.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): the badgermole - blind vibration hunter calmed by music (P-7)

GeckoLib entity with a generated model, animations and striped texture; spawn egg.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

### Task 9: The neutral-jing trial as a pure model (TDD)

Earth spec 3, master gate, three canon beats: (1) **enter without light**; (2) **neutral jing — wait and listen**: the chamber has no puzzle and no enemy, the badgermoles circle, any attack, any bending, any attempt to force a passage fails the trial and resets it, and the player must stand still and let the Jing meter fill "through several minutes" — "passed by doing nothing, correctly, for a long time ... it should not be softened"; (3) **copy the badgermoles**: a short follow-and-match sequence.

Beat 1 is enforced by the cavern itself (Task 11: light is snuffed, night vision stripped). This task models beats 2 and 3 as a pure state machine, plus the cavern geometry every other piece shares.

**Rulings baked into this task (the concrete trial):**
- Ruling: beat 2 requires **3600 consecutive still ticks (three full minutes)** in the central chamber **and** a full Jing meter (3A's `JingMeter.full()`) at the end; "still" means under 0.05 blocks of horizontal movement per tick (turning the head is still). Moving does **not** fail the trial — it silently restarts the wait; only attack, bending and forcing a passage fail — "several minutes" read literally, and the spec's own list of failures — cost if wrong: one constant.
- Ruling: beat 3 is five pads out of eight tremor pads in a ring on the chamber floor (the maze reconfigures, so the pads live in the fixed chamber: deviation, labelled). The lead badgermole walks to a pad; **60 ticks** after the previous match (or after the wait ends) it **stamps** that pad (sound and dust through the floor); the student must step onto that pad within **160 ticks** of the stamp. Stepping on a pad before the stamp is ignored (the lead is still walking); after a stamp, stepping on the wrong pad, or missing the window, restarts beat 3 with a new sequence — only attack, bending and forcing fail the whole trial. Re-stepping the pad just matched is ignored (standing on it) — the 1E R4 lesson — cost if wrong: constants.
- Ruling: a failed trial puts the student on a **200-tick** cooldown before the chamber accepts them again — so failing is felt — cost if wrong: one constant.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/NeutralJingTrialModel.java`
- Create: `src/main/java/com/avatarbending/core/earth/BadgermoleCavernGeometry.java`
- Test: `src/test/java/com/avatarbending/core/earth/NeutralJingTrialModelTest.java`
- Test: `src/test/java/com/avatarbending/core/earth/BadgermoleCavernGeometryTest.java`

**Interfaces:**
- Produces:
  - `NeutralJingTrialModel`: `enum Phase { IDLE, WAITING, FOLLOWING, COMPLETE }`; `enum Event { NONE, BEGAN, LEFT, STILLNESS_BROKEN, JING_FULL, STAMP, MATCH, MISMATCH, COMPLETED, FAILED }`; constants `REQUIRED_STILL_TICKS = 3600`, `STILL_EPSILON = 0.05`, `SEQUENCE_LENGTH = 5`, `LEAD_DELAY_TICKS = 60`, `MATCH_WINDOW_TICKS = 160`, `FAIL_COOLDOWN_TICKS = 200`, `NO_STAMP = Long.MIN_VALUE`; `NeutralJingTrialModel(int padCount, long seed)`; `Event tick(long now, boolean inChamber, double movedHorizontal, boolean jingFull)`; `Event step(long now, int pad)`; `Event fail(long now)`; `int currentPad()`; `boolean isStudent()`; getters `phase(), stillTicks(), seed(), followIndex(), stampTick(), readyTick(), lastMatchedPad(), cooldownUntil(), padCount(), sequence()`; `static int[] sequenceFor(long seed, int padCount)`; `static NeutralJingTrialModel restore(int padCount, Phase, int stillTicks, long seed, int followIndex, long stampTick, long readyTick, int lastMatchedPad, long cooldownUntil)`.
  - `BadgermoleCavernGeometry` (constants mirrored at the top of `build_scripts/earth/generate_badgermole_cavern.py`): `MAZE_CELLS = 8`, `CELL_PITCH = 4`, `MAZE_SIZE = 33`, `MAZE_HEIGHT = 4`, `MAZE_ORIGIN = {-16, 1, -16}`, `CHAMBER_HALF = 7`, `CHAMBER_TOP = 7`, `CAVERN_MIN_X = -16`, `CAVERN_MAX_X = 17`, `CAVERN_HALF_Z = 16`, `CAVERN_MAX_Y = 8`, `PADS` (8 x `{dx, dz}`), `MOLE_SPAWNS` (2 x `{dx, dy, dz}`), `LAYOUT_NAMES` (3), `RESTAMP_INTERVAL_TICKS = 72000`, `RESPAWN_TICKS = 24000`; `static boolean inChamber(int dx, int dy, int dz)`, `inCavern(...)`, `inCorridors(...)`, `static int padIndex(int dx, int dz)`, `static int nextLayout(int)`.

- [ ] **Step 1: Write the failing model tests**

`src/test/java/com/avatarbending/core/earth/NeutralJingTrialModelTest.java`:

```java
package com.avatarbending.core.earth;

import com.avatarbending.core.earth.NeutralJingTrialModel.Event;
import com.avatarbending.core.earth.NeutralJingTrialModel.Phase;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static com.avatarbending.core.earth.NeutralJingTrialModel.*;
import static org.junit.jupiter.api.Assertions.*;

class NeutralJingTrialModelTest {
    private static final int PADS = 8;

    /** Begins at t=0 and waits the full three minutes with a full Jing meter. Returns the model at t=REQUIRED. */
    private static NeutralJingTrialModel waited() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 42L);
        assertEquals(Event.BEGAN, m.tick(0, true, 0, false));
        Event last = Event.NONE;
        for (int t = 1; t <= REQUIRED_STILL_TICKS; t++) last = m.tick(t, true, 0, true);
        assertEquals(Event.JING_FULL, last);
        return m;
    }

    @Test
    void theTrialBeginsOnlyInTheChamber() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        assertEquals(Event.NONE, m.tick(0, false, 0, true));
        assertEquals(Phase.IDLE, m.phase());
        assertEquals(Event.BEGAN, m.tick(1, true, 0, true));
        assertEquals(Phase.WAITING, m.phase());
        assertTrue(m.isStudent());
    }

    @Test
    void threeFullMinutesOfStillnessAreRequired() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, true);
        for (int t = 1; t < REQUIRED_STILL_TICKS; t++) assertNotEquals(Event.JING_FULL, m.tick(t, true, 0, true));
        assertEquals(Phase.WAITING, m.phase(), "3599 still ticks are not enough");
        assertEquals(Event.JING_FULL, m.tick(REQUIRED_STILL_TICKS, true, 0, true));
        assertEquals(Phase.FOLLOWING, m.phase());
    }

    @Test
    void anUnfilledJingMeterHoldsTheWaitOpen() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, false);
        for (int t = 1; t <= REQUIRED_STILL_TICKS + 500; t++) m.tick(t, true, 0, false);
        assertEquals(Phase.WAITING, m.phase(), "still long enough but the meter is not full");
        assertEquals(Event.JING_FULL, m.tick(REQUIRED_STILL_TICKS + 501, true, 0, true));
    }

    @Test
    void movingRestartsTheWaitButIsNotAFailure() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, true);
        for (int t = 1; t <= 1000; t++) m.tick(t, true, 0, true);
        assertEquals(Event.STILLNESS_BROKEN, m.tick(1001, true, 0.3, true));
        assertEquals(0, m.stillTicks());
        assertEquals(Phase.WAITING, m.phase());
        assertEquals(Event.NONE, m.tick(1002, true, STILL_EPSILON / 2, true), "a head turn or sway is still");
        assertEquals(1, m.stillTicks());
    }

    @Test
    void leavingTheChamberEndsTheAttemptWithoutACooldown() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, true);
        assertEquals(Event.LEFT, m.tick(1, false, 0, true));
        assertEquals(Phase.IDLE, m.phase());
        assertEquals(Event.BEGAN, m.tick(2, true, 0, true));
    }

    @Test
    void failingResetsAndImposesACooldown() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, true);
        for (int t = 1; t <= 2000; t++) m.tick(t, true, 0, true);
        assertEquals(Event.FAILED, m.fail(2001));
        assertEquals(Phase.IDLE, m.phase());
        assertEquals(0, m.stillTicks());
        assertEquals(Event.NONE, m.tick(2002, true, 0, true), "cooling down");
        assertEquals(Event.BEGAN, m.tick(2001 + FAIL_COOLDOWN_TICKS, true, 0, true));
        assertEquals(Event.NONE, new NeutralJingTrialModel(PADS, 1L).fail(0), "failing an idle model does nothing");
    }

    @Test
    void theLeadStampsAfterItsDelayAndEarlyStepsAreIgnored() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS;
        int pad = m.currentPad();
        assertEquals(Event.NONE, m.step(t + 1, pad), "the lead has not stamped yet");
        assertEquals(Event.NONE, m.step(t + 2, (pad + 1) % PADS), "wandering before the stamp is not a guess");
        assertEquals(Event.NONE, m.tick(t + LEAD_DELAY_TICKS - 1, true, 0, true));
        assertEquals(Event.STAMP, m.tick(t + LEAD_DELAY_TICKS, true, 0, true));
    }

    @Test
    void matchingEveryStampedPadCompletesTheTrial() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS;
        for (int i = 0; i < SEQUENCE_LENGTH; i++) {
            t += LEAD_DELAY_TICKS;
            assertEquals(Event.STAMP, m.tick(t, true, 0, true));
            Event e = m.step(t + 20, m.currentPad());
            t += 20;
            assertEquals(i == SEQUENCE_LENGTH - 1 ? Event.COMPLETED : Event.MATCH, e);
        }
        assertEquals(Phase.COMPLETE, m.phase());
        assertFalse(m.isStudent());
        assertEquals(Event.NONE, m.fail(t + 1), "a completed trial cannot be failed");
    }

    @Test
    void standingOnTheMatchedPadIsNotAMistake() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS;
        m.tick(t, true, 0, true);
        int first = m.currentPad();
        assertEquals(Event.MATCH, m.step(t + 5, first));
        m.tick(t + LEAD_DELAY_TICKS + 5, true, 0, true);   // the next stamp
        assertEquals(Event.NONE, m.step(t + LEAD_DELAY_TICKS + 6, first), "still standing where you matched");
        assertEquals(1, m.followIndex());
    }

    @Test
    void aWrongPadAfterTheStampRestartsTheFollowOnly() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS;
        m.tick(t, true, 0, true);
        long seedBefore = m.seed();
        int wrong = (m.currentPad() + 1) % PADS;
        assertEquals(Event.MISMATCH, m.step(t + 3, wrong));
        assertEquals(Phase.FOLLOWING, m.phase(), "a guess is not a failure of neutral jing");
        assertEquals(0, m.followIndex());
        assertNotEquals(seedBefore, m.seed(), "a new sequence is drawn");
        assertEquals(NO_STAMP, m.stampTick());
    }

    @Test
    void missingTheWindowRestartsTheFollow() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS;
        m.tick(t, true, 0, true);
        assertEquals(Event.NONE, m.tick(t + MATCH_WINDOW_TICKS, true, 0, true));
        assertEquals(Event.MISMATCH, m.tick(t + MATCH_WINDOW_TICKS + 1, true, 0, true));
        assertEquals(0, m.followIndex());
    }

    @Test
    void sequencesAreDeterministicInRangeAndNeverRepeatAPadTwiceInARow() {
        int[] a = sequenceFor(7L, PADS);
        assertArrayEquals(a, sequenceFor(7L, PADS));
        assertEquals(SEQUENCE_LENGTH, a.length);
        for (int i = 0; i < a.length; i++) {
            assertTrue(a[i] >= 0 && a[i] < PADS);
            if (i > 0) assertNotEquals(a[i - 1], a[i]);
        }
        assertFalse(Arrays.equals(a, sequenceFor(8L, PADS)), "different seeds, different dances");
    }

    @Test
    void worksAtAnyGameTimeIncludingNegativeOnes() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 3L);
        long t = -10_000L;
        assertEquals(Event.BEGAN, m.tick(t, true, 0, true), "no default cooldown blocks an early start");
        for (int i = 1; i <= REQUIRED_STILL_TICKS; i++) m.tick(t + i, true, 0, true);
        t += REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS;
        assertEquals(Event.STAMP, m.tick(t, true, 0, true));
        assertEquals(Event.MATCH, m.step(t + 1, m.currentPad()), "a stamp at a negative time is still a stamp");
    }

    @Test
    void restoreRoundTripsEveryField() {
        NeutralJingTrialModel m = waited();
        m.tick(REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS, true, 0, true);
        NeutralJingTrialModel r = NeutralJingTrialModel.restore(m.padCount(), m.phase(), m.stillTicks(), m.seed(),
                m.followIndex(), m.stampTick(), m.readyTick(), m.lastMatchedPad(), m.cooldownUntil());
        assertEquals(m.phase(), r.phase());
        assertEquals(m.currentPad(), r.currentPad());
        assertEquals(m.stampTick(), r.stampTick());
        assertArrayEquals(m.sequence(), r.sequence());
    }
}
```

`src/test/java/com/avatarbending/core/earth/BadgermoleCavernGeometryTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.BadgermoleCavernGeometry.*;
import static org.junit.jupiter.api.Assertions.*;

class BadgermoleCavernGeometryTest {
    @Test
    void padsAreInsideTheChamberDistinctAndSpacedForABadgermole() {
        assertEquals(8, PADS.length);
        for (int i = 0; i < PADS.length; i++) {
            assertTrue(inChamber(PADS[i][0], 1, PADS[i][1]), "pad " + i + " inside the chamber");
            assertEquals(i, padIndex(PADS[i][0], PADS[i][1]));
            for (int j = i + 1; j < PADS.length; j++) {
                double d = Math.hypot(PADS[i][0] - PADS[j][0], PADS[i][1] - PADS[j][1]);
                assertTrue(d >= 3.0, "pads " + i + "," + j + " at least 3 apart (a badgermole is 2.2 wide)");
            }
        }
        assertEquals(-1, padIndex(0, 0), "the controller is not a pad");
    }

    @Test
    void theChamberSitsInsideTheCavernAndCorridorsAreTheRest() {
        assertTrue(inChamber(0, 1, 0));
        assertTrue(inCavern(0, 1, 0));
        assertFalse(inCorridors(0, 1, 0));
        assertTrue(inCorridors(-12, 1, 12));
        assertTrue(inCavern(CAVERN_MAX_X, 1, 0), "the threshold corridor is dark too");
        assertFalse(inCavern(CAVERN_MAX_X + 1, 1, 0), "the shaft is outside the dark");
        assertFalse(inCavern(0, -1, 0));
    }

    @Test
    void theMazeGridClosesAroundTheChamber() {
        assertEquals(MAZE_CELLS * CELL_PITCH + 1, MAZE_SIZE);
        assertEquals(-(MAZE_SIZE / 2), MAZE_ORIGIN[0]);
        assertEquals(2 * CELL_PITCH + 1 - MAZE_SIZE / 2, -CHAMBER_HALF, "the chamber is the centre 4x4 cells");
    }

    @Test
    void layoutsCycleThroughAllThree() {
        assertEquals(3, LAYOUT_NAMES.length);
        assertEquals(1, nextLayout(0));
        assertEquals(2, nextLayout(1));
        assertEquals(0, nextLayout(2));
        assertEquals(72000L, RESTAMP_INTERVAL_TICKS, "P-8: every three in-game days");
    }

    @Test
    void residentsSpawnInsideTheChamber() {
        assertEquals(2, MOLE_SPAWNS.length, "two adult badgermoles live in it");
        for (int[] s : MOLE_SPAWNS) assertTrue(inChamber(s[0], s[1], s[2]));
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "com.avatarbending.core.earth.*Trial*" --tests "com.avatarbending.core.earth.BadgermoleCavernGeometryTest" --console=plain`
Expected: FAIL — missing classes.

- [ ] **Step 2: Implement `NeutralJingTrialModel`**

`src/main/java/com/avatarbending/core/earth/NeutralJingTrialModel.java`:

```java
package com.avatarbending.core.earth;

import java.util.Random;

/**
 * The badgermole master gate (earth spec 3), beats 2 and 3, as a pure per-student state machine.
 * Beat 1 (enter without light) is enforced by the cavern. See plan Task 9 for the rulings.
 *
 * <p>IDLE --in chamber--> WAITING --3600 still ticks + full Jing--> FOLLOWING --5 matched stamps-->
 * COMPLETE. Moving restarts the wait; a guess or a missed stamp restarts the follow; only
 * {@link #fail(long)} (attack, bending, forcing a passage) resets the trial, with a cooldown.
 */
public final class NeutralJingTrialModel {
    public enum Phase { IDLE, WAITING, FOLLOWING, COMPLETE }

    public enum Event { NONE, BEGAN, LEFT, STILLNESS_BROKEN, JING_FULL, STAMP, MATCH, MISMATCH, COMPLETED, FAILED }

    /** Three full minutes of stillness: "several minutes ... it should not be softened". */
    public static final int REQUIRED_STILL_TICKS = 3600;
    /** Horizontal blocks per tick below which the student counts as still. */
    public static final double STILL_EPSILON = 0.05;
    public static final int SEQUENCE_LENGTH = 5;
    public static final int LEAD_DELAY_TICKS = 60;
    public static final int MATCH_WINDOW_TICKS = 160;
    public static final int FAIL_COOLDOWN_TICKS = 200;
    /** "Not stamped" sentinel; game times may be any long, so no small number will do. */
    public static final long NO_STAMP = Long.MIN_VALUE;

    private final int padCount;
    private Phase phase = Phase.IDLE;
    private int stillTicks;
    private long seed;
    private int[] sequence = new int[0];
    private int followIndex;
    private long stampTick = NO_STAMP;
    private long readyTick;
    private int lastMatchedPad = -1;
    private long cooldownUntil = Long.MIN_VALUE;

    public NeutralJingTrialModel(int padCount, long seed) {
        if (padCount < 2) throw new IllegalArgumentException("need at least two pads");
        this.padCount = padCount;
        this.seed = seed;
    }

    public Event tick(long now, boolean inChamber, double movedHorizontal, boolean jingFull) {
        switch (phase) {
            case IDLE -> {
                if (!inChamber || now < cooldownUntil) return Event.NONE;
                phase = Phase.WAITING;
                stillTicks = 0;
                return Event.BEGAN;
            }
            case WAITING -> {
                if (!inChamber) {
                    toIdle();
                    return Event.LEFT;
                }
                if (movedHorizontal > STILL_EPSILON) {
                    boolean had = stillTicks > 0;
                    stillTicks = 0;
                    return had ? Event.STILLNESS_BROKEN : Event.NONE;
                }
                if (stillTicks < REQUIRED_STILL_TICKS) stillTicks++;
                if (stillTicks >= REQUIRED_STILL_TICKS && jingFull) {
                    startFollowing(now);
                    return Event.JING_FULL;
                }
                return Event.NONE;
            }
            case FOLLOWING -> {
                if (!inChamber) {
                    toIdle();
                    return Event.LEFT;
                }
                if (stampTick == NO_STAMP) {
                    if (now >= readyTick) {
                        stampTick = now;
                        return Event.STAMP;
                    }
                    return Event.NONE;
                }
                if (now - stampTick > MATCH_WINDOW_TICKS) {
                    restartFollowing(now);
                    return Event.MISMATCH;
                }
                return Event.NONE;
            }
            default -> {
                return Event.NONE;
            }
        }
    }

    public Event step(long now, int pad) {
        if (phase != Phase.FOLLOWING || pad == lastMatchedPad || stampTick == NO_STAMP) return Event.NONE;
        if (pad != currentPad() || now - stampTick > MATCH_WINDOW_TICKS) {
            restartFollowing(now);
            return Event.MISMATCH;
        }
        lastMatchedPad = pad;
        followIndex++;
        stampTick = NO_STAMP;
        if (followIndex >= sequence.length) {
            phase = Phase.COMPLETE;
            return Event.COMPLETED;
        }
        readyTick = now + LEAD_DELAY_TICKS;
        return Event.MATCH;
    }

    public Event fail(long now) {
        if (phase != Phase.WAITING && phase != Phase.FOLLOWING) return Event.NONE;
        toIdle();
        cooldownUntil = now + FAIL_COOLDOWN_TICKS;
        seed++;
        return Event.FAILED;
    }

    private void startFollowing(long now) {
        phase = Phase.FOLLOWING;
        sequence = sequenceFor(seed, padCount);
        followIndex = 0;
        stampTick = NO_STAMP;
        readyTick = now + LEAD_DELAY_TICKS;
        lastMatchedPad = -1;
    }

    private void restartFollowing(long now) {
        seed++;
        startFollowing(now);
    }

    private void toIdle() {
        phase = Phase.IDLE;
        stillTicks = 0;
        followIndex = 0;
        stampTick = NO_STAMP;
        lastMatchedPad = -1;
        sequence = new int[0];
    }

    public static int[] sequenceFor(long seed, int padCount) {
        Random random = new Random(seed);
        int[] out = new int[SEQUENCE_LENGTH];
        int previous = -1;
        for (int i = 0; i < SEQUENCE_LENGTH; i++) {
            int pad;
            do {
                pad = random.nextInt(padCount);
            } while (pad == previous);
            out[i] = pad;
            previous = pad;
        }
        return out;
    }

    /** The pad the lead is walking to or has stamped; -1 outside the follow. */
    public int currentPad() {
        return phase == Phase.FOLLOWING && followIndex < sequence.length ? sequence[followIndex] : -1;
    }

    public boolean isStudent() {
        return phase == Phase.WAITING || phase == Phase.FOLLOWING;
    }

    public Phase phase() { return phase; }
    public int stillTicks() { return stillTicks; }
    public long seed() { return seed; }
    public int followIndex() { return followIndex; }
    public long stampTick() { return stampTick; }
    public long readyTick() { return readyTick; }
    public int lastMatchedPad() { return lastMatchedPad; }
    public long cooldownUntil() { return cooldownUntil; }
    public int padCount() { return padCount; }
    public int[] sequence() { return sequence.clone(); }

    public static NeutralJingTrialModel restore(int padCount, Phase phase, int stillTicks, long seed, int followIndex,
                                                long stampTick, long readyTick, int lastMatchedPad, long cooldownUntil) {
        NeutralJingTrialModel m = new NeutralJingTrialModel(padCount, seed);
        m.phase = phase;
        m.stillTicks = stillTicks;
        m.followIndex = followIndex;
        m.stampTick = stampTick;
        m.readyTick = readyTick;
        m.lastMatchedPad = lastMatchedPad;
        m.cooldownUntil = cooldownUntil;
        m.sequence = phase == Phase.FOLLOWING || phase == Phase.COMPLETE ? sequenceFor(seed, padCount) : new int[0];
        return m;
    }
}
```

- [ ] **Step 3: Implement `BadgermoleCavernGeometry`**

`src/main/java/com/avatarbending/core/earth/BadgermoleCavernGeometry.java`:

```java
package com.avatarbending.core.earth;

/**
 * The badgermole cavern's layout, relative to the trial controller block (the chamber's centre
 * floor block). MIRRORED at the top of build_scripts/earth/generate_badgermole_cavern.py — change
 * both together (master spec 11 mirror rule).
 *
 * <p>An 8x8-cell labyrinth (3-wide corridors, 1-thick walls, pitch 4: 33x33 blocks, 4 tall) in the
 * manner of the Cave of Two Lovers, whose centre 4x4 cells are one 15x15 chamber, 7 tall. The dark
 * zone ("cavern") is the maze, the chamber and the threshold corridor east of the maze.
 */
public final class BadgermoleCavernGeometry {
    public static final int MAZE_CELLS = 8;
    public static final int CELL_PITCH = 4;
    public static final int MAZE_SIZE = MAZE_CELLS * CELL_PITCH + 1;
    public static final int MAZE_HEIGHT = 4;
    /** Where a maze layout template is stamped, relative to the controller. */
    public static final int[] MAZE_ORIGIN = {-16, 1, -16};
    public static final int CHAMBER_HALF = 7;
    public static final int CHAMBER_TOP = 7;
    public static final int CAVERN_MIN_X = -16;
    public static final int CAVERN_MAX_X = 17;
    public static final int CAVERN_HALF_Z = 16;
    public static final int CAVERN_MAX_Y = 8;
    /** The eight tremor pads, a ring of radius about 5 in the chamber floor ({dx, dz}). */
    public static final int[][] PADS = {{5, 0}, {4, 4}, {0, 5}, {-4, 4}, {-5, 0}, {-4, -4}, {0, -5}, {4, -4}};
    /** "Two adult badgermoles live in it" ({dx, dy, dz}). */
    public static final int[][] MOLE_SPAWNS = {{-3, 1, 3}, {3, 1, -3}};
    public static final String[] LAYOUT_NAMES = {"badgermole_maze_a", "badgermole_maze_b", "badgermole_maze_c"};
    /** P-8: the badgermoles rearrange the tunnels every three in-game days. */
    public static final long RESTAMP_INTERVAL_TICKS = 72000L;
    /** A slain resident is replaced after one in-game day. */
    public static final long RESPAWN_TICKS = 24000L;

    private BadgermoleCavernGeometry() {}

    public static boolean inChamber(int dx, int dy, int dz) {
        return Math.abs(dx) <= CHAMBER_HALF && Math.abs(dz) <= CHAMBER_HALF && dy >= 1 && dy <= CHAMBER_TOP;
    }

    public static boolean inCavern(int dx, int dy, int dz) {
        return dx >= CAVERN_MIN_X && dx <= CAVERN_MAX_X && Math.abs(dz) <= CAVERN_HALF_Z && dy >= 0 && dy <= CAVERN_MAX_Y;
    }

    public static boolean inCorridors(int dx, int dy, int dz) {
        return inCavern(dx, dy, dz) && !inChamber(dx, dy, dz);
    }

    public static int padIndex(int dx, int dz) {
        for (int i = 0; i < PADS.length; i++) {
            if (PADS[i][0] == dx && PADS[i][1] == dz) return i;
        }
        return -1;
    }

    public static int nextLayout(int current) {
        return (current + 1) % LAYOUT_NAMES.length;
    }
}
```

- [ ] **Step 4: Run the tests green, prove they bite**

Run the command from Step 1 again. Expected: PASS — 14 model tests, 5 geometry tests.
Prove they can fail: (a) change `REQUIRED_STILL_TICKS` to 3599 → `threeFullMinutesOfStillnessAreRequired` red; (b) in `step`, delete `pad == lastMatchedPad ||` → `standingOnTheMatchedPadIsNotAMistake` red; (c) in the WAITING branch make movement call `fail(now)` → `movingRestartsTheWaitButIsNotAFailure` red. Restore, green. Report all three.

- [ ] **Step 5: Commit**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/core/earth/NeutralJingTrialModel.java \
        src/main/java/com/avatarbending/core/earth/BadgermoleCavernGeometry.java \
        src/test/java/com/avatarbending/core/earth/NeutralJingTrialModelTest.java \
        src/test/java/com/avatarbending/core/earth/BadgermoleCavernGeometryTest.java
git commit -F - <<'EOF'
feat(earth): pure neutral-jing trial model and badgermole cavern geometry

Three minutes of stillness with a full Jing meter, then a five-stamp follow-and-match; only
attack, bending or forcing a passage fails.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---
### Task 10: The metalbending coin lesson (second gate, P-6)

Earth spec 3: metalbending is a second, later gate. The master teaches it exactly as Toph taught her first students — by making them **remotely bend coins, never by direct contact**, to break down the illusion that purified metal and bendable earth are separate things. The player is given a purse of Earth Kingdom coins and must move them from a distance, with the seismic overlay showing the trace unpurified earth inside each one. The meteorite bracelet (Task 6) is the eligibility tell.

**The lesson, concretely (works before Plan 3B exists):**
1. A latent metalbender (P-6: earth MASTER who cannot yet metalbend) sneak-uses the **coin purse** on the ground: three lesson coins drop there. Anyone else is refused with a message.
2. Holding use with the purse while looking at a lesson coin (up to 16 blocks) **grabs it remotely**; the coin floats along the look ray at the distance it was grabbed (clamped 3-8 blocks) and follows the player's gaze.
3. The coin must be **held for 100 ticks (5 s)** while it stays **at least 2 blocks** from the player's feet. Walking up to it or pulling it into yourself (**touching**) drops it and resets that coin; punching a coin counts as touching. Releasing use drops it and resets it too.
4. Each held-out coin "answers" and disappears; the purse remembers how many. After **three**, the player learns `avatarbending:metalbending` (`BenderState.learn(id, EARTH, MASTER)`).
5. **Seismic overlay stand-in:** every lesson coin sheds a faint falling-dust particle of dirt every 10 ticks — the trace earth inside the metal, visible to all, server-sent (P-14 style). Plan 3B's seismic sense may add a proper outline.

**Rulings baked into this task:**
- Ruling: the lesson needs no NPC — the purse is the master's lesson kit; the badgermole trial gives one on completion (Task 12) and it is also looted (Task 13) — P-4 has no human master NPC — cost if wrong: a later NPC hands out the purse instead.
- Ruling: constants `COINS = 3`, `HOLD_TICKS = 100`, `MIN_DISTANCE = 2.0`, `MAX_RANGE = 16.0`, hold distance clamped `[3, 8]`, pull speed 0.35 blocks/tick — cost if wrong: tuning.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/CoinLessonModel.java`
- Create: `src/main/java/com/avatarbending/entity/earth/LessonCoinEntity.java`
- Create: `src/main/java/com/avatarbending/item/earth/CoinPurseItem.java`
- Create: `src/main/java/com/avatarbending/world/earth/CoinLesson.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthEntities.java` (append `LESSON_COIN`)
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java` (append `COIN_PURSE`)
- Modify: `src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java` (+1 renderer line)
- Create: `build_scripts/earth/generate_coin_purse_texture.py`
- Modify: `en_us.json` (append)
- Test: `src/test/java/com/avatarbending/core/earth/CoinLessonModelTest.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/CoinLessonGameTests.java`

**Interfaces:**
- Consumes: `EarthBenders.latentMetalbender/state`, `MetalbendingEligibility.METALBENDING_ID`, `EarthItems.EARTH_KINGDOM_COIN`, `EarthSounds.COIN_*`, `EarthSounds.METAL_GROAN_PING`, `BenderCapability.sync`.
- Produces: `CoinLessonModel` (`COINS, HOLD_TICKS, MIN_DISTANCE, MAX_RANGE, MIN_HOLD, MAX_HOLD, PULL_SPEED`; `enum Outcome { HOLDING, TOUCHED, MASTERED }`; `static Outcome tick(int heldTicksBefore, double distance)`; `static double holdDistance(double)`; `static boolean complete(int mastered)`); `EarthEntities.LESSON_COIN`; `EarthItems.COIN_PURSE`; `LessonCoinEntity.spawn(ServerLevel, Player, Vec3)`, `isOwnedBy(Player)`, `heldTicks()`, `isHeld()`; `CoinLesson.MASTERED_TAG`, `static int mastered(ItemStack)`, `static boolean begin(ServerLevel, ServerPlayer, ItemStack purse, BlockPos clicked)`, `static @Nullable CoinLessonModel.Outcome pullTick(ServerLevel, ServerPlayer, ItemStack purse)`, `static void release(Player)`, `static void touched(Player, LessonCoinEntity)`, `static List<LessonCoinEntity> ownedCoins(ServerLevel, Player)`.

- [ ] **Step 1: Failing model test**

`src/test/java/com/avatarbending/core/earth/CoinLessonModelTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.CoinLessonModel.*;
import static org.junit.jupiter.api.Assertions.*;

class CoinLessonModelTest {
    @Test
    void holdingFromADistanceForFiveSecondsMastersACoin() {
        int held = 0;
        for (int i = 0; i < HOLD_TICKS - 1; i++) {
            assertEquals(Outcome.HOLDING, tick(held, 5.0));
            held++;
        }
        assertEquals(Outcome.MASTERED, tick(held, 5.0), "the hundredth held tick");
    }

    @Test
    void closerThanTwoBlocksIsTouching() {
        assertEquals(Outcome.TOUCHED, tick(50, MIN_DISTANCE - 0.01));
        assertEquals(Outcome.TOUCHED, tick(HOLD_TICKS - 1, 0.0), "touching wins even on the last tick");
        assertEquals(Outcome.HOLDING, tick(0, MIN_DISTANCE));
    }

    @Test
    void holdDistanceIsClamped() {
        assertEquals(MIN_HOLD, holdDistance(1.0), 1e-9);
        assertEquals(5.5, holdDistance(5.5), 1e-9);
        assertEquals(MAX_HOLD, holdDistance(15.0), 1e-9);
    }

    @Test
    void threeCoinsCompleteTheLesson() {
        assertFalse(complete(COINS - 1));
        assertTrue(complete(COINS));
    }
}
```

Run: `... -- bash ./gradlew test --tests "com.avatarbending.core.earth.CoinLessonModelTest" --console=plain` → FAIL.

- [ ] **Step 2: `CoinLessonModel`**

`src/main/java/com/avatarbending/core/earth/CoinLessonModel.java`:

```java
package com.avatarbending.core.earth;

/**
 * The metalbending coin lesson (earth spec 3): remotely bend coins, never by direct contact.
 * A coin held from at least MIN_DISTANCE for HOLD_TICKS answers; COINS answered coins teach
 * metalbending. Pure; the Minecraft side is world.earth.CoinLesson.
 */
public final class CoinLessonModel {
    public static final int COINS = 3;
    public static final int HOLD_TICKS = 100;
    public static final double MIN_DISTANCE = 2.0;
    public static final double MAX_RANGE = 16.0;
    public static final double MIN_HOLD = 3.0;
    public static final double MAX_HOLD = 8.0;
    public static final double PULL_SPEED = 0.35;

    public enum Outcome { HOLDING, TOUCHED, MASTERED }

    private CoinLessonModel() {}

    public static Outcome tick(int heldTicksBefore, double distance) {
        if (distance < MIN_DISTANCE) return Outcome.TOUCHED;
        return heldTicksBefore + 1 >= HOLD_TICKS ? Outcome.MASTERED : Outcome.HOLDING;
    }

    public static double holdDistance(double lockDistance) {
        return Math.max(MIN_HOLD, Math.min(MAX_HOLD, lockDistance));
    }

    public static boolean complete(int mastered) {
        return mastered >= COINS;
    }
}
```

Run → PASS, 4 tests. Prove it can fail: swap the two `if` lines' order (MASTERED checked before TOUCHED) → `closerThanTwoBlocksIsTouching` red; restore → green. Report.

- [ ] **Step 3: The lesson coin entity**

`src/main/java/com/avatarbending/entity/earth/LessonCoinEntity.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.core.earth.CoinLessonModel;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.CoinLesson;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * One Earth Kingdom coin of the metalbending lesson (earth spec 3). It sheds a faint dust of the
 * unpurified earth inside it — the seismic overlay's stand-in until Plan 3B's seismic sense exists.
 */
public class LessonCoinEntity extends Entity implements ItemSupplier {
    public static final int TRACE_INTERVAL = 10;
    public static final int ABANDON_TICKS = 12000;

    @Nullable private UUID owner;
    private int heldTicks;
    private boolean held;
    private int age;

    public LessonCoinEntity(EntityType<? extends LessonCoinEntity> type, Level level) {
        super(type, level);
    }

    public static LessonCoinEntity spawn(ServerLevel level, Player owner, Vec3 at) {
        LessonCoinEntity coin = new LessonCoinEntity(EarthEntities.LESSON_COIN.get(), level);
        coin.owner = owner.getUUID();
        coin.moveTo(at.x, at.y, at.z, 0f, 0f);
        level.addFreshEntity(coin);
        return coin;
    }

    @Override
    protected void defineSynchedData() {}

    public boolean isOwnedBy(Player player) {
        return owner != null && owner.equals(player.getUUID());
    }

    public int heldTicks() { return heldTicks; }

    public boolean isHeld() { return held; }

    public void grab() {
        held = true;
        setNoGravity(true);
    }

    public void release() {
        held = false;
        heldTicks = 0;
        setNoGravity(false);
    }

    public int advanceHold() {
        return ++heldTicks;
    }

    public void pullToward(Vec3 target) {
        Vec3 d = target.subtract(position());
        double len = d.length();
        Vec3 step = len > CoinLessonModel.PULL_SPEED ? d.scale(CoinLessonModel.PULL_SPEED / len) : d;
        setDeltaMovement(step);
        move(MoverType.SELF, step);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        age++;
        if (!held) {
            setDeltaMovement(getDeltaMovement().add(0, -0.04, 0).multiply(0.9, 0.98, 0.9));
            move(MoverType.SELF, getDeltaMovement());
            if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0.0, 0.5));
        }
        if (age % TRACE_INTERVAL == 0 && level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.DIRT.defaultBlockState()),
                    getX(), getY() + 0.1, getZ(), 1, 0.05, 0.02, 0.05, 0.0);
        }
        if (age > ABANDON_TICKS && !held) discard();
    }

    /** Never by direct contact: striking your own lesson coin counts as touching it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player player && isOwnedBy(player)) {
            CoinLesson.touched(player, this);
        }
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(EarthItems.EARTH_KINGDOM_COIN.get());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Age", age);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        age = tag.getInt("Age");
    }
}
```

- [ ] **Step 4: The lesson service and the purse**

`src/main/java/com/avatarbending/world/earth/CoinLesson.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.CoinLessonModel;
import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.entity.earth.LessonCoinEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The metalbending coin lesson (earth spec 3), server side. The purse's use-tick drives
 * {@link #pullTick}; progress (coins answered) lives in the purse's NBT.
 */
public final class CoinLesson {
    public static final String MASTERED_TAG = "LessonMastered";

    private static final Map<UUID, UUID> HELD = new HashMap<>();
    private static final Map<UUID, Double> HOLD_DISTANCE = new HashMap<>();

    private CoinLesson() {}

    public static int mastered(ItemStack purse) {
        return purse.getTag() == null ? 0 : purse.getTag().getInt(MASTERED_TAG);
    }

    public static boolean begin(ServerLevel level, ServerPlayer player, ItemStack purse, BlockPos clicked) {
        if (!EarthBenders.latentMetalbender(player)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_not_ready"), true);
            return false;
        }
        if (!ownedCoins(level, player).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_coins_out"), true);
            return false;
        }
        int remaining = CoinLessonModel.COINS - mastered(purse);
        Vec3 base = Vec3.atBottomCenterOf(clicked.above());
        for (int i = 0; i < remaining; i++) {
            LessonCoinEntity.spawn(level, player, base.add((i - (remaining - 1) / 2.0) * 0.8, 0, 0));
        }
        level.playSound(null, base.x, base.y, base.z, EarthSounds.COIN_DROP.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_begin"), false);
        return true;
    }

    @Nullable
    public static CoinLessonModel.Outcome pullTick(ServerLevel level, ServerPlayer player, ItemStack purse) {
        LessonCoinEntity coin = held(level, player);
        if (coin == null) {
            coin = aimed(level, player);
            if (coin == null) return null;
            coin.grab();
            HELD.put(player.getUUID(), coin.getUUID());
            HOLD_DISTANCE.put(player.getUUID(),
                    CoinLessonModel.holdDistance(player.getEyePosition().distanceTo(coin.position())));
            level.playSound(null, coin.getX(), coin.getY(), coin.getZ(), EarthSounds.COIN_LIFT.get(), SoundSource.PLAYERS, 0.6f, 1.0f);
        }
        CoinLessonModel.Outcome outcome = CoinLessonModel.tick(coin.heldTicks(), player.position().distanceTo(coin.position()));
        switch (outcome) {
            case TOUCHED -> touched(player, coin);
            case HOLDING -> {
                coin.advanceHold();
                double distance = HOLD_DISTANCE.getOrDefault(player.getUUID(), CoinLessonModel.MIN_HOLD);
                coin.pullToward(player.getEyePosition().add(player.getLookAngle().scale(distance)));
            }
            case MASTERED -> mastered(level, player, purse, coin);
        }
        return outcome;
    }

    public static void release(Player player) {
        UUID id = HELD.remove(player.getUUID());
        HOLD_DISTANCE.remove(player.getUUID());
        if (id != null && player.level() instanceof ServerLevel level && level.getEntity(id) instanceof LessonCoinEntity coin) {
            coin.release();
        }
    }

    public static void touched(Player player, LessonCoinEntity coin) {
        coin.release();
        HELD.remove(player.getUUID());
        HOLD_DISTANCE.remove(player.getUUID());
        player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_touched"), true);
        player.level().playSound(null, coin.getX(), coin.getY(), coin.getZ(), EarthSounds.COIN_DROP.get(), SoundSource.PLAYERS, 0.6f, 1.0f);
    }

    private static void mastered(ServerLevel level, ServerPlayer player, ItemStack purse, LessonCoinEntity coin) {
        HELD.remove(player.getUUID());
        HOLD_DISTANCE.remove(player.getUUID());
        level.playSound(null, coin.getX(), coin.getY(), coin.getZ(), EarthSounds.COIN_MASTERED.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        coin.discard();
        int answered = mastered(purse) + 1;
        if (CoinLessonModel.complete(answered)) {
            purse.getOrCreateTag().remove(MASTERED_TAG);
            teach(level, player);
        } else {
            purse.getOrCreateTag().putInt(MASTERED_TAG, answered);
            player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_progress",
                    answered, CoinLessonModel.COINS), true);
        }
    }

    private static void teach(ServerLevel level, ServerPlayer player) {
        EarthBenders.state(player).ifPresent(s ->
                s.learn(MetalbendingEligibility.METALBENDING_ID, Element.EARTH, MasteryTier.MASTER));
        BenderCapability.sync(player);
        EarthSounds.play(level, null, player.getX(), player.getY(), player.getZ(), EarthSounds.METAL_GROAN_PING,
                SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_complete"), false);
    }

    @Nullable
    private static LessonCoinEntity held(ServerLevel level, Player player) {
        UUID id = HELD.get(player.getUUID());
        if (id == null) return null;
        Entity e = level.getEntity(id);
        if (e instanceof LessonCoinEntity coin && coin.isAlive()) return coin;
        HELD.remove(player.getUUID());
        HOLD_DISTANCE.remove(player.getUUID());
        return null;
    }

    @Nullable
    private static LessonCoinEntity aimed(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(CoinLessonModel.MAX_RANGE));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end,
                player.getBoundingBox().expandTowards(look.scale(CoinLessonModel.MAX_RANGE)).inflate(1.0),
                e -> e instanceof LessonCoinEntity c && c.isOwnedBy(player), 0.4f);
        return hit != null && hit.getEntity() instanceof LessonCoinEntity coin ? coin : null;
    }

    public static List<LessonCoinEntity> ownedCoins(ServerLevel level, Player player) {
        return level.getEntitiesOfClass(LessonCoinEntity.class, player.getBoundingBox().inflate(32.0),
                c -> c.isOwnedBy(player));
    }
}
```

`src/main/java/com/avatarbending/item/earth/CoinPurseItem.java`:

```java
package com.avatarbending.item.earth;

import com.avatarbending.core.earth.CoinLessonModel;
import com.avatarbending.world.earth.CoinLesson;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A purse of Earth Kingdom coins: the master's metalbending lesson kit (earth spec 3). */
public class CoinPurseItem extends Item {
    public CoinPurseItem(Properties properties) {
        super(properties);
    }

    /** Sneak-use on the ground lays out the lesson coins. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        return CoinLesson.begin((ServerLevel) context.getLevel(), (ServerPlayer) player, context.getItemInHand(),
                context.getClickedPos()) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    /** Hold use to bend the coin you are looking at. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            CoinLesson.pullTick((ServerLevel) level, player, stack);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!level.isClientSide && entity instanceof Player player) CoinLesson.release(player);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.avatarbending.coin_purse").withStyle(ChatFormatting.GRAY));
        int answered = CoinLesson.mastered(stack);
        if (answered > 0) {
            tooltip.add(Component.translatable("tooltip.avatarbending.coin_purse.progress", answered, CoinLessonModel.COINS)
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}
```

- [ ] **Step 5: Registration, renderer, icon, lang**

Append to `EarthEntities` (import `com.avatarbending.entity.earth.LessonCoinEntity`):

```java
    public static final RegistryObject<EntityType<LessonCoinEntity>> LESSON_COIN = ENTITIES.register("lesson_coin",
            () -> EntityType.Builder.<LessonCoinEntity>of(LessonCoinEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.25f).clientTrackingRange(8).updateInterval(2).build("avatarbending:lesson_coin"));
```

Append to `EarthItems` (import `com.avatarbending.item.earth.CoinPurseItem`):

```java
    // Plan 3D Task 10 — the metalbending coin lesson (earth spec 3, P-6)
    public static final RegistryObject<Item> COIN_PURSE = ITEMS.register("coin_purse",
            () -> new CoinPurseItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
```

Inside `EarthEquipmentClientSetup.registerRenderers` add:

```java
        event.registerEntityRenderer(EarthEntities.LESSON_COIN.get(), ThrownItemRenderer::new);
```

`build_scripts/earth/generate_coin_purse_texture.py`:

```python
"""The coin purse icon and model (earth spec 3's lesson kit).

    python build_scripts/earth/generate_coin_purse_texture.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import TEX_ITEM, fill_rect, item_model, new, put, save  # noqa: E402

CLOTH, CLOTH_DARK, CORD, BRONZE = (74, 110, 70), (50, 80, 48), (190, 160, 90), (176, 132, 70)


def purse():
    img = new(16, 16)
    for y in range(5, 15):
        half = 3 + min(y - 5, 4)
        fill_rect(img, 8 - half, y, 8 + half, y + 1, CLOTH if y % 3 else CLOTH_DARK, 1, 10)
    fill_rect(img, 5, 3, 11, 5, CLOTH_DARK, 2)
    fill_rect(img, 4, 5, 12, 6, CORD, 3, 6)
    for x, y in ((6, 1), (7, 2), (9, 2), (10, 1)):
        put(img, x, y, CORD)
    fill_rect(img, 11, 12, 14, 15, BRONZE, 4)          # a coin peeking out
    return img


def main():
    save(purse(), TEX_ITEM, 'coin_purse.png')
    item_model('coin_purse')
    print('wrote the coin purse icon')


if __name__ == '__main__':
    main()
```

Run it. Append to `en_us.json`:

```json
  "item.avatarbending.coin_purse": "Purse of Earth Kingdom Coins",
  "entity.avatarbending.lesson_coin": "Earth Kingdom Coin",
  "tooltip.avatarbending.coin_purse": "Sneak-use on the ground to lay out the lesson; hold use while looking at a coin to bend it",
  "tooltip.avatarbending.coin_purse.progress": "Coins that answered: %s of %s",
  "message.avatarbending.coin_lesson_not_ready": "The coins do not answer you. Only a master earthbender who cannot yet bend metal may take this lesson.",
  "message.avatarbending.coin_lesson_coins_out": "Your coins are already laid out",
  "message.avatarbending.coin_lesson_begin": "Move the coins without touching them. Feel the earth still inside the metal.",
  "message.avatarbending.coin_lesson_touched": "Never touch the metal. Bend it from a distance.",
  "message.avatarbending.coin_lesson_progress": "Coin %s of %s answers you",
  "message.avatarbending.coin_lesson_complete": "Metal is only earth, purified. You are a metalbender."
```

- [ ] **Step 6: GameTests**

`src/main/java/com/avatarbending/gametest/earth/CoinLessonGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.CoinLessonModel;
import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.entity.earth.LessonCoinEntity;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.CoinLesson;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CoinLessonGameTests {
    private CoinLessonGameTests() {}

    private static ServerPlayer student(GameTestHelper helper, MasteryTier tier) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthEquipmentTestSupport.networked(helper, 8.5, 1, 1.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(p, Element.EARTH, tier);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.COIN_PURSE.get()));
        return p;
    }

    private static BlockPos ground(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(8, 0, 7));
    }

    @GameTest(template = "empty")
    public static void threeRemoteHoldsTeachMetalbending(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = student(helper, MasteryTier.MASTER);
        ItemStack purse = p.getMainHandItem();
        helper.assertTrue(CoinLesson.begin(level, p, purse, ground(helper)), "a latent metalbender may begin");
        List<LessonCoinEntity> coins = CoinLesson.ownedCoins(level, p);
        helper.assertTrue(coins.size() == CoinLessonModel.COINS, "three coins are laid out");

        for (LessonCoinEntity coin : coins) {
            p.lookAt(EntityAnchorArgument.Anchor.EYES, coin.position().add(0, 0.1, 0));
            for (int i = 0; i < CoinLessonModel.HOLD_TICKS + 5 && !coin.isRemoved(); i++) {
                EarthItems.COIN_PURSE.get().onUseTick(level, p, purse, 72000 - i);   // the real use-tick path
            }
            helper.assertTrue(coin.isRemoved(), "held from a distance for five seconds, the coin answers");
        }
        helper.assertTrue(EarthBenders.knows(p, MetalbendingEligibility.METALBENDING_ID), "the lesson teaches metalbending");
        helper.assertTrue(CoinLesson.mastered(purse) == 0, "the purse is ready to teach again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void touchingACoinBreaksTheHold(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = student(helper, MasteryTier.MASTER);
        ItemStack purse = p.getMainHandItem();
        CoinLesson.begin(level, p, purse, ground(helper));
        LessonCoinEntity coin = CoinLesson.ownedCoins(level, p).get(0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, coin.position().add(0, 0.1, 0));
        for (int i = 0; i < 20; i++) CoinLesson.pullTick(level, p, purse);
        helper.assertTrue(coin.isHeld() && coin.heldTicks() > 0, "the coin is being bent");

        p.moveTo(coin.getX(), coin.getY(), coin.getZ(), p.getYRot(), p.getXRot());
        helper.assertTrue(CoinLesson.pullTick(level, p, purse) == CoinLessonModel.Outcome.TOUCHED,
                "walking into the coin is touching it");
        helper.assertFalse(coin.isHeld(), "a touched coin drops");
        helper.assertTrue(coin.heldTicks() == 0, "and its hold resets");
        helper.assertTrue(CoinLesson.mastered(purse) == 0, "no progress from a touched coin");
        helper.assertFalse(EarthBenders.knows(p, MetalbendingEligibility.METALBENDING_ID), "never by direct contact");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void punchingYourCoinIsTouchingIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = student(helper, MasteryTier.MASTER);
        ItemStack purse = p.getMainHandItem();
        CoinLesson.begin(level, p, purse, ground(helper));
        LessonCoinEntity coin = CoinLesson.ownedCoins(level, p).get(0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, coin.position().add(0, 0.1, 0));
        for (int i = 0; i < 10; i++) CoinLesson.pullTick(level, p, purse);
        coin.hurt(p.damageSources().playerAttack(p), 1.0f);
        helper.assertFalse(coin.isHeld(), "striking the coin drops it");
        helper.assertFalse(coin.isRemoved(), "the coin is not destroyed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyALatentMetalbenderMayBegin(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer adept = student(helper, MasteryTier.ADEPT);
        helper.assertFalse(CoinLesson.begin(level, adept, adept.getMainHandItem(), ground(helper)), "adepts are not ready");
        helper.assertTrue(CoinLesson.ownedCoins(level, adept).isEmpty(), "no coins for a refused student");

        ServerPlayer metalbender = EarthEquipmentTestSupport.networked(helper, 3.5, 1, 1.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(metalbender, Element.EARTH, MasteryTier.MASTER)
                .learn(MetalbendingEligibility.METALBENDING_ID, Element.EARTH, MasteryTier.MASTER);
        helper.assertFalse(CoinLesson.begin(level, metalbender, new ItemStack(EarthItems.COIN_PURSE.get()), ground(helper)),
                "a metalbender has nothing left to learn here");
        helper.succeed();
    }
}
```

- [ ] **Step 7: Run and commit**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` then `... runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL; `All N required tests passed :)`, N = previous + 4.
Prove it can fail: (a) in `CoinLessonModel.tick` change `MIN_DISTANCE` comparison to `distance < 0` → `touchingACoinBreaksTheHold` red; (b) in `CoinLesson.begin` remove the latent check → `onlyALatentMetalbenderMayBegin` red; (c) in `mastered(...)` skip `teach(...)` → `threeRemoteHoldsTeachMetalbending` red. Restore, green. Report.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/core/earth/CoinLessonModel.java \
        src/main/java/com/avatarbending/entity/earth/LessonCoinEntity.java \
        src/main/java/com/avatarbending/item/earth/CoinPurseItem.java \
        src/main/java/com/avatarbending/world/earth/CoinLesson.java \
        src/main/java/com/avatarbending/registry/EarthEntities.java \
        src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/client/earth/EarthEquipmentClientSetup.java \
        src/main/java/com/avatarbending/gametest/earth/CoinLessonGameTests.java \
        src/test/java/com/avatarbending/core/earth/CoinLessonModelTest.java \
        build_scripts/earth/generate_coin_purse_texture.py \
        src/main/resources/assets/avatarbending/textures/item/coin_purse.png \
        src/main/resources/assets/avatarbending/models/item/coin_purse.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): the metalbending coin lesson - remote bending, never direct contact

Three lesson coins held from two blocks away for five seconds each teach metalbending to a latent
metalbender (P-6); coins shed trace-earth dust as the seismic overlay stand-in.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

### Task 11: The badgermole cavern — labyrinth, controller, pads, darkness, layout swaps

Earth spec 3: a lightless cavern system beneath a mountain, generated as a labyrinth in the manner of the **Cave of Two Lovers**; two adult badgermoles live in it; canon says they rearrange the tunnels with their own earthbending, so the maze reconfigures between visits. P-8: three authored layout templates; the controller re-stamps a different layout after each trial reset and every three in-game days.

**The build (constants mirrored with `BadgermoleCavernGeometry`):** a single rigid jigsaw piece `earth/badgermole_cavern` (39 x 30 x 33): an 8x8-cell maze (3-wide, 4-tall corridors between 1-thick rock walls, 33x33) whose centre 4x4 cells are one 15x15 chamber, 7 tall; the trial controller in the centre of the chamber floor with eight tremor pads in a ring round it; the maze entrance always on the east side at cell row 3; east of it a short threshold corridor (smooth basalt floor — where the dark begins) and a 5x5 spiral-stair shaft up to the surface. Layout A is baked into the piece; layouts `badgermole_maze_a|b|c` are 33x4x33 templates that contain only maze positions (never the chamber), so re-stamping can never touch the chamber, the controller or the pads.

**Rulings baked into this task:**
- Ruling: "torches are extinguished at the threshold" = while any player is inside the dark zone (maze, chamber, threshold corridor), once a second the controller puts out every light in it — a lit block (campfire, candle, furnace) has `LIT` set false in place; any other light-emitting block without a block entity (torches, lanterns, glowstone, lava, glow lichen, amethyst) is removed without a drop — and strips Night Vision from players inside. Vanilla has no hand-held light, so carried torches give none — cost if wrong: a torch placed inside burns for up to a second.
- Ruling: the maze layouts are generated by a seeded depth-first carve with six extra loops (a labyrinth, not a tree) and two chamber doorways chosen per layout, seeds 11 / 23 / 37: "authored" by fixed seeds, identical on every run — cost if wrong: hand-edit a layout later.
- Ruling: placement — biome tag `#minecraft:is_mountain` + windswept hills, `random_spread` spacing 48 / separation 24, `start_height` absolute -27 projected from `WORLD_SURFACE_WG` (the shaft mouth lands at the surface measured at the piece's centre). **Deviation (labelled):** on steep terrain the shaft mouth can be buried a few blocks or stand proud of the slope — a rigid single piece cannot follow a mountainside — cost if wrong: a two-piece jigsaw later.
- Ruling: a restamp is deferred while anyone stands in the maze corridors (never entomb a player); it runs as soon as they are only in the chamber or gone — cost if wrong: none.
- Ruling: slain residents are replaced after one in-game day (24000 ticks); the first population happens on the controller's first check — cost if wrong: one constant.

**Files:**
- Create: `src/main/java/com/avatarbending/block/earth/BadgermoleTrialControllerBlock.java`
- Create: `src/main/java/com/avatarbending/block/earth/BadgermoleTrialControllerBlockEntity.java`
- Create: `src/main/java/com/avatarbending/block/earth/TremorPadBlock.java`
- Create: `src/main/java/com/avatarbending/registry/EarthBlockEntities.java` (if 3C already created it, append only the field and skip the hook)
- Create: `src/main/java/com/avatarbending/world/earth/BadgermoleCavern.java`
- Modify: `src/main/java/com/avatarbending/registry/EarthBlocks.java` (append 2 blocks)
- Modify: `src/main/java/com/avatarbending/registry/EarthItems.java` (append 2 block items)
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (+1 line: `EarthBlockEntities.BLOCK_ENTITIES.register(modBus)`)
- Create: `build_scripts/earth/generate_trial_block_textures.py`
- Create: `build_scripts/earth/generate_badgermole_cavern.py`
- Create (generated): `src/main/resources/data/avatarbending/structures/earth/{badgermole_cavern,badgermole_maze_a,badgermole_maze_b,badgermole_maze_c}.nbt`
- Create: `src/main/resources/data/avatarbending/worldgen/structure/earth_badgermole_cavern.json`
- Create: `src/main/resources/data/avatarbending/worldgen/structure_set/earth_badgermole_cavern.json`
- Create: `src/main/resources/data/avatarbending/worldgen/template_pool/earth/badgermole_cavern.json`
- Create: `src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/earth_badgermole_cavern.json`
- Modify: `en_us.json` (append)
- Create: `src/main/java/com/avatarbending/gametest/earth/BadgermoleCavernGameTests.java`

**Interfaces:**
- Consumes: `BadgermoleCavernGeometry.*`, `EarthEntities.BADGERMOLE`, `BadgermoleEntity.setHome/getHome`, `EarthSounds.TORCH_SNUFF`, `build_scripts/earth/earth_nbt.py` (`write_nbt`, `build_template`, `tex`; see Cross-plan requests), the rendering skill + `build_scripts/render_textured.py`.
- Produces: `EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER`, `EarthBlocks.TREMOR_PAD`; `TremorPadBlock.INDEX` (0..7); `EarthBlockEntities.BLOCK_ENTITIES`, `EarthBlockEntities.BADGERMOLE_TRIAL_CONTROLLER`; `BadgermoleTrialControllerBlockEntity`: `static void serverTick(Level, BlockPos, BlockState, BadgermoleTrialControllerBlockEntity)`, `int ensureResidents(ServerLevel, long now)`, `boolean maybeRestamp(ServerLevel, long now, boolean corridorsOccupied)`, `void requestRestamp()`, `boolean restampPending()`, `int layout()`; `BadgermoleCavern`: `static boolean inCavern(BlockPos ctrl, Vec3)`, `static boolean inChamber(BlockPos ctrl, Vec3)`, `static BlockPos padPos(BlockPos ctrl, int index)`, `static boolean stamp(ServerLevel, BlockPos ctrl, int layout)`, `static int sweepLight(ServerLevel, BlockPos ctrl)`, `static boolean enforceDarkness(ServerPlayer)`, `static List<BadgermoleEntity> residents(ServerLevel, BlockPos ctrl)`; structure `avatarbending:earth_badgermole_cavern`, templates `avatarbending:earth/badgermole_*`.

- [ ] **Step 1: Blocks and the block entity**

`src/main/java/com/avatarbending/block/earth/TremorPadBlock.java`:

```java
package com.avatarbending.block.earth;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * One of the eight pads in the badgermole chamber floor where the lead badgermole stamps and the
 * student must follow (neutral-jing beat 3). INDEX is baked in by the structure script and matches
 * BadgermoleCavernGeometry.PADS. The step hook is added by Task 12.
 */
public class TremorPadBlock extends Block {
    public static final IntegerProperty INDEX = IntegerProperty.create("index", 0, 7);

    public TremorPadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(INDEX, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(INDEX);
    }
}
```

`src/main/java/com/avatarbending/block/earth/BadgermoleTrialControllerBlock.java`:

```java
package com.avatarbending.block.earth;

import com.avatarbending.registry.EarthBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The heart of the badgermole cavern: the chamber's centre floor block, unbreakable. */
public class BadgermoleTrialControllerBlock extends BaseEntityBlock {
    public BadgermoleTrialControllerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BadgermoleTrialControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                EarthBlockEntities.BADGERMOLE_TRIAL_CONTROLLER.get(), BadgermoleTrialControllerBlockEntity::serverTick);
    }
}
```

`src/main/java/com/avatarbending/block/earth/BadgermoleTrialControllerBlockEntity.java`:

```java
package com.avatarbending.block.earth;

import com.avatarbending.core.earth.BadgermoleCavernGeometry;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthBlockEntities;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.BadgermoleCavern;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Cavern upkeep (earth spec 3, P-8): keeps two residents, keeps the dark, and swaps the maze
 * layout every three in-game days or when a trial resets. Task 12 adds the trial service call.
 */
public class BadgermoleTrialControllerBlockEntity extends BlockEntity {
    private int layout;
    private long lastStamp;
    private boolean restampPending;
    private boolean populated;
    private long missingSince = -1L;

    public BadgermoleTrialControllerBlockEntity(BlockPos pos, BlockState state) {
        super(EarthBlockEntities.BADGERMOLE_TRIAL_CONTROLLER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BadgermoleTrialControllerBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        long now = serverLevel.getGameTime();
        if (now % 200L == 0L) be.ensureResidents(serverLevel, now);
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer p : serverLevel.players()) {
            if (BadgermoleCavern.inCavern(pos, p.position())) inside.add(p);
        }
        if (!inside.isEmpty() && now % 20L == 0L) {
            BadgermoleCavern.sweepLight(serverLevel, pos);
            for (ServerPlayer p : inside) BadgermoleCavern.enforceDarkness(p);
        }
        boolean corridorsOccupied = false;
        for (ServerPlayer p : inside) {
            if (!BadgermoleCavern.inChamber(pos, p.position())) corridorsOccupied = true;
        }
        be.maybeRestamp(serverLevel, now, corridorsOccupied);
    }

    /** Two adult badgermoles live in it; a slain one is replaced after a day. Returns how many spawned. */
    public int ensureResidents(ServerLevel level, long now) {
        int alive = BadgermoleCavern.residents(level, getBlockPos()).size();
        int wanted = BadgermoleCavernGeometry.MOLE_SPAWNS.length;
        if (alive >= wanted) {
            missingSince = -1L;
            populated = true;
            return 0;
        }
        if (populated) {
            if (missingSince < 0L) {
                missingSince = now;
                setChanged();
                return 0;
            }
            if (now - missingSince < BadgermoleCavernGeometry.RESPAWN_TICKS) return 0;
        }
        BlockPos c = getBlockPos();
        int spawned = 0;
        for (int i = alive; i < wanted; i++) {
            int[] s = BadgermoleCavernGeometry.MOLE_SPAWNS[i];
            BadgermoleEntity mole = EarthEntities.BADGERMOLE.get().create(level);
            if (mole == null) continue;
            mole.moveTo(c.getX() + s[0] + 0.5, c.getY() + s[1], c.getZ() + s[2] + 0.5, level.getRandom().nextFloat() * 360f, 0f);
            mole.setHome(c);
            level.addFreshEntity(mole);
            spawned++;
        }
        populated = true;
        missingSince = -1L;
        setChanged();
        return spawned;
    }

    /** P-8 layout swap; never while someone stands in the maze corridors. */
    public boolean maybeRestamp(ServerLevel level, long now, boolean corridorsOccupied) {
        if (lastStamp == 0L) {           // worldgen placed layout A; start the three-day clock now
            lastStamp = now;
            setChanged();
            return false;
        }
        boolean due = restampPending || now - lastStamp >= BadgermoleCavernGeometry.RESTAMP_INTERVAL_TICKS;
        if (!due || corridorsOccupied) return false;
        int next = BadgermoleCavernGeometry.nextLayout(layout);
        if (!BadgermoleCavern.stamp(level, getBlockPos(), next)) return false;
        layout = next;
        lastStamp = now;
        restampPending = false;
        setChanged();
        return true;
    }

    public void requestRestamp() {
        restampPending = true;
        setChanged();
    }

    public boolean restampPending() { return restampPending; }

    public int layout() { return layout; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Layout", layout);
        tag.putLong("LastStamp", lastStamp);
        tag.putBoolean("RestampPending", restampPending);
        tag.putBoolean("Populated", populated);
        tag.putLong("MissingSince", missingSince);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        layout = tag.getInt("Layout");
        lastStamp = tag.getLong("LastStamp");
        restampPending = tag.getBoolean("RestampPending");
        populated = tag.getBoolean("Populated");
        missingSince = tag.contains("MissingSince") ? tag.getLong("MissingSince") : -1L;
    }
}
```

`src/main/java/com/avatarbending/registry/EarthBlockEntities.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.BadgermoleTrialControllerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Earth block entity types (interfaces.md). */
public final class EarthBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<BlockEntityType<BadgermoleTrialControllerBlockEntity>> BADGERMOLE_TRIAL_CONTROLLER =
            BLOCK_ENTITIES.register("badgermole_trial_controller", () -> BlockEntityType.Builder.of(
                    BadgermoleTrialControllerBlockEntity::new, EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER.get()).build(null));

    private EarthBlockEntities() {}
}
```

`AvatarBending` constructor append (shared-file touch #3; skip if 3C already hooked `EarthBlockEntities`):

```java
        com.avatarbending.registry.EarthBlockEntities.BLOCK_ENTITIES.register(modBus);
```

Append to `EarthBlocks` (imports `com.avatarbending.block.earth.BadgermoleTrialControllerBlock`, `com.avatarbending.block.earth.TremorPadBlock`):

```java
    // Plan 3D Task 11 — the badgermole cavern's trial apparatus (unbreakable, no drops)
    public static final RegistryObject<Block> BADGERMOLE_TRIAL_CONTROLLER = BLOCKS.register("badgermole_trial_controller",
            () -> new BadgermoleTrialControllerBlock(Block.Properties.of().mapColor(MapColor.DEEPSLATE)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.DEEPSLATE).noLootTable()));
    public static final RegistryObject<Block> TREMOR_PAD = BLOCKS.register("tremor_pad",
            () -> new TremorPadBlock(Block.Properties.of().mapColor(MapColor.DEEPSLATE)
                    .strength(-1.0f, 3600000.0f).sound(SoundType.DEEPSLATE).noLootTable()));
```

Append to `EarthItems`:

```java
    public static final RegistryObject<Item> BADGERMOLE_TRIAL_CONTROLLER = ITEMS.register("badgermole_trial_controller",
            () -> new BlockItem(EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER.get(), new Item.Properties()));
    public static final RegistryObject<Item> TREMOR_PAD = ITEMS.register("tremor_pad",
            () -> new BlockItem(EarthBlocks.TREMOR_PAD.get(), new Item.Properties()));
```

- [ ] **Step 2: Cavern services**

`src/main/java/com/avatarbending/world/earth/BadgermoleCavern.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.BadgermoleCavernGeometry;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/** The badgermole cavern as a place (earth spec 3): its bounds, its dark, its shifting maze. */
public final class BadgermoleCavern {
    private BadgermoleCavern() {}

    private static int dx(BlockPos ctrl, Vec3 pos) { return Mth.floor(pos.x) - ctrl.getX(); }
    private static int dy(BlockPos ctrl, Vec3 pos) { return Mth.floor(pos.y) - ctrl.getY(); }
    private static int dz(BlockPos ctrl, Vec3 pos) { return Mth.floor(pos.z) - ctrl.getZ(); }

    public static boolean inCavern(BlockPos ctrl, Vec3 pos) {
        return BadgermoleCavernGeometry.inCavern(dx(ctrl, pos), dy(ctrl, pos), dz(ctrl, pos));
    }

    public static boolean inChamber(BlockPos ctrl, Vec3 pos) {
        return BadgermoleCavernGeometry.inChamber(dx(ctrl, pos), dy(ctrl, pos), dz(ctrl, pos));
    }

    public static BlockPos padPos(BlockPos ctrl, int index) {
        int[] pad = BadgermoleCavernGeometry.PADS[index];
        return ctrl.offset(pad[0], 0, pad[1]);
    }

    public static AABB bounds(BlockPos ctrl) {
        return new AABB(ctrl.getX() + BadgermoleCavernGeometry.CAVERN_MIN_X, ctrl.getY(),
                ctrl.getZ() - BadgermoleCavernGeometry.CAVERN_HALF_Z,
                ctrl.getX() + BadgermoleCavernGeometry.CAVERN_MAX_X + 1, ctrl.getY() + BadgermoleCavernGeometry.CAVERN_MAX_Y + 1,
                ctrl.getZ() + BadgermoleCavernGeometry.CAVERN_HALF_Z + 1);
    }

    public static List<BadgermoleEntity> residents(ServerLevel level, BlockPos ctrl) {
        return level.getEntitiesOfClass(BadgermoleEntity.class, bounds(ctrl), m -> ctrl.equals(m.getHome()));
    }

    /** P-8: stamp maze layout {@code layout} (0..2). The template holds only maze positions. */
    public static boolean stamp(ServerLevel level, BlockPos ctrl, int layout) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID,
                "earth/" + BadgermoleCavernGeometry.LAYOUT_NAMES[layout]);
        Optional<StructureTemplate> template = level.getStructureManager().get(id);
        if (template.isEmpty()) {
            AvatarBending.LOGGER.error("Badgermole maze layout {} is missing; the cavern cannot reconfigure", id);
            return false;
        }
        int[] o = BadgermoleCavernGeometry.MAZE_ORIGIN;
        BlockPos origin = ctrl.offset(o[0], o[1], o[2]);
        return template.get().placeInWorld(level, origin, origin,
                new StructurePlaceSettings().setIgnoreEntities(true), level.getRandom(), Block.UPDATE_CLIENTS);
    }

    /**
     * "Torches are extinguished at the threshold": lit blocks go out in place, other light sources
     * without a block entity are removed without a drop. Returns how many lights went out.
     */
    public static int sweepLight(ServerLevel level, BlockPos ctrl) {
        int snuffed = 0;
        for (BlockPos p : BlockPos.betweenClosed(
                ctrl.getX() + BadgermoleCavernGeometry.CAVERN_MIN_X, ctrl.getY(), ctrl.getZ() - BadgermoleCavernGeometry.CAVERN_HALF_Z,
                ctrl.getX() + BadgermoleCavernGeometry.CAVERN_MAX_X, ctrl.getY() + BadgermoleCavernGeometry.CAVERN_MAX_Y,
                ctrl.getZ() + BadgermoleCavernGeometry.CAVERN_HALF_Z)) {
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            if (s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT)) {
                level.setBlock(p, s.setValue(BlockStateProperties.LIT, false), Block.UPDATE_ALL);
            } else if (s.hasBlockEntity() || s.getLightEmission(level, p) <= 0) {
                continue;
            } else {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            level.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.1, 0.1, 0.1, 0.01);
            snuffed++;
        }
        if (snuffed > 0) level.playSound(null, ctrl, EarthSounds.TORCH_SNUFF.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
        return snuffed;
    }

    /** Enter without light: no night vision in the badgermoles' dark. */
    public static boolean enforceDarkness(ServerPlayer player) {
        if (!player.hasEffect(MobEffects.NIGHT_VISION)) return false;
        player.removeEffect(MobEffects.NIGHT_VISION);
        return true;
    }
}
```

- [ ] **Step 3: Trial block textures, models, blockstates**

`build_scripts/earth/generate_trial_block_textures.py`:

```python
"""Textures, models and blockstates for the badgermole trial controller and tremor pads.

    python build_scripts/earth/generate_trial_block_textures.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import (BLOCKSTATES, MODELS_BLOCK, MODELS_ITEM, TEX_BLOCK, fill_rect, new, put, save,  # noqa: E402
                          write_json)

SLATE, SLATE_DARK, SLATE_LIGHT = (72, 72, 78), (46, 46, 52), (104, 104, 110)


def controller():
    img = new(16, 16)
    fill_rect(img, 0, 0, 16, 16, SLATE, 1, 14)
    for x in range(16):
        for y in range(16):
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 2.5 <= r < 3.5 or 5.5 <= r < 6.5:          # concentric rings worn by circling feet
                put(img, x, y, SLATE_DARK)
    fill_rect(img, 7, 7, 9, 9, SLATE_LIGHT, 2)
    return img


def tremor_pad():
    img = new(16, 16)
    fill_rect(img, 0, 0, 16, 16, SLATE, 3, 14)
    for x in (4, 7, 10):                                  # a badgermole's three-claw print
        fill_rect(img, x, 3, x + 2, 8, SLATE_DARK, 4, 6)
    fill_rect(img, 4, 9, 12, 13, SLATE_DARK, 5, 6)
    return img


def cube(name, img, blockstate):
    save(img, TEX_BLOCK, name + '.png')
    write_json({'parent': 'minecraft:block/cube_all', 'textures': {'all': 'avatarbending:block/' + name}},
               MODELS_BLOCK, name + '.json')
    write_json(blockstate, BLOCKSTATES, name + '.json')
    write_json({'parent': 'avatarbending:block/' + name}, MODELS_ITEM, name + '.json')


def main():
    cube('badgermole_trial_controller', controller(),
         {'variants': {'': {'model': 'avatarbending:block/badgermole_trial_controller'}}})
    cube('tremor_pad', tremor_pad(),
         {'variants': {'index=%d' % i: {'model': 'avatarbending:block/tremor_pad'} for i in range(8)}})
    print('wrote the trial controller and tremor pad')


if __name__ == '__main__':
    main()
```

Run it.

- [ ] **Step 4: The cavern generator**

First confirm Plan 3C's helper exists: `ls build_scripts/earth/earth_nbt.py` and that it defines `write_nbt(path, root)`, `build_template(blocks, entities=None)` taking `{(x, y, z): (name, props_or_None, block_entity_dict_or_None)}`, and `tex(palette, x, y, z, salt=0)` (the 1E `nbt_writer` API; see Cross-plan requests). If it is absent or differs, stop and ledger it — do not write a second NBT helper (P-17).

`build_scripts/earth/generate_badgermole_cavern.py`:

```python
"""The badgermole cavern (earth spec 3 master gate): the Cave of Two Lovers labyrinth under a
mountain, a lightless central chamber with the trial controller and eight tremor pads, a threshold
corridor and a spiral-stair shaft to the surface; plus three maze layouts the controller swaps
(ruling P-8).

    python build_scripts/earth/generate_badgermole_cavern.py

Writes data/avatarbending/structures/earth/badgermole_cavern.nbt (the jigsaw piece, layout A baked
in) and badgermole_maze_{a,b,c}.nbt (maze positions only: never the chamber).
"""
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import build_template, tex, write_nbt  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'structures', 'earth')

# --- MIRRORED in com.avatarbending.core.earth.BadgermoleCavernGeometry: change both together ---
MAZE_CELLS = 8
CELL_PITCH = 4
MAZE_SIZE = MAZE_CELLS * CELL_PITCH + 1           # 33
MAZE_HEIGHT = 4
CONTROLLER = (16, 0, 16)                          # shell coords; the maze occupies shell x/z 0..32
CHAMBER_HALF = 7
CHAMBER_TOP = 7
PADS = [(5, 0), (4, 4), (0, 5), (-4, 4), (-5, 0), (-4, -4), (0, -5), (4, -4)]
LAYOUTS = {'badgermole_maze_a': 11, 'badgermole_maze_b': 23, 'badgermole_maze_c': 37}
# --------------------------------------------------------------------------------------------

CH_LO, CH_HI = CONTROLLER[0] - CHAMBER_HALF, CONTROLLER[0] + CHAMBER_HALF   # 9..23
CENTER_CELLS = {(i, j) for i in range(2, 6) for j in range(2, 6)}
ENTRY_CELL = (7, 3)                               # its east border wall (x = 32) is always open
ENTRY_Z = (13, 15)
SHAFT_X0, SHAFT_X1, SHAFT_Z0, SHAFT_Z1 = 34, 38, 12, 16
SHAFT_TOP = 29
RING = [(35, 14), (35, 15), (36, 15), (37, 15), (37, 14), (37, 13), (36, 13), (35, 13)]
EXTRA_LOOPS = 6

ROCK = [('minecraft:deepslate', 5), ('minecraft:tuff', 3), ('minecraft:cobbled_deepslate', 2)]
AIR = 'minecraft:air'


def rock(x, y, z, salt=1):
    return (tex(ROCK, x, y, z, salt), None, None)


def in_grid(c):
    return 0 <= c[0] < MAZE_CELLS and 0 <= c[1] < MAZE_CELLS


def neighbours(c):
    for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        n = (c[0] + di, c[1] + dj)
        if in_grid(n) and n not in CENTER_CELLS:
            yield n


def carve(seed):
    """Depth-first carve from the entry cell, then extra loops, then two chamber doorways."""
    rng = random.Random(seed)
    cells = [(i, j) for i in range(MAZE_CELLS) for j in range(MAZE_CELLS) if (i, j) not in CENTER_CELLS]
    open_walls = set()
    seen = {ENTRY_CELL}
    stack = [ENTRY_CELL]
    while stack:
        c = stack[-1]
        options = [n for n in neighbours(c) if n not in seen]
        if not options:
            stack.pop()
            continue
        n = rng.choice(options)
        open_walls.add(frozenset((c, n)))
        seen.add(n)
        stack.append(n)
    assert len(seen) == len(cells), 'the carve must reach every cell'
    closed = sorted({frozenset((c, n)) for c in cells for n in neighbours(c)} - open_walls, key=sorted)
    rng.shuffle(closed)
    open_walls.update(closed[:EXTRA_LOOPS])
    ring = sorted(c for c in cells
                  if any((c[0] + di, c[1] + dj) in CENTER_CELLS for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1))))
    doors = set(rng.sample(ring, 2))
    return open_walls, doors


def solid(x, z, open_walls, doors):
    on_x, on_z = x % CELL_PITCH == 0, z % CELL_PITCH == 0
    if on_x and on_z:
        return True                                   # pillar
    if not on_x and not on_z:
        return False                                  # cell interior
    if on_x:
        j = z // CELL_PITCH
        a, b = (x // CELL_PITCH - 1, j), (x // CELL_PITCH, j)
    else:
        i = x // CELL_PITCH
        a, b = (i, z // CELL_PITCH - 1), (i, z // CELL_PITCH)
    if not in_grid(a) or not in_grid(b):
        inside = a if in_grid(a) else b
        return not (inside == ENTRY_CELL and on_x and x == MAZE_SIZE - 1)
    if a in CENTER_CELLS and b in CENTER_CELLS:
        return False
    if a in CENTER_CELLS or b in CENTER_CELLS:
        return (b if a in CENTER_CELLS else a) not in doors
    return frozenset((a, b)) not in open_walls


def maze_blocks(seed):
    """Template-local: x/z 0..32, y 0..3 (world y 1..4 above the controller's floor)."""
    open_walls, doors = carve(seed)
    b = {}
    for x in range(MAZE_SIZE):
        for z in range(MAZE_SIZE):
            if CH_LO <= x <= CH_HI and CH_LO <= z <= CH_HI:
                continue                              # the chamber is never part of a layout
            is_solid = solid(x, z, open_walls, doors)
            for y in range(MAZE_HEIGHT):
                b[(x, y, z)] = rock(x, y, z, seed) if is_solid else (AIR, None, None)
    return b


def shell_blocks(layout):
    b = {}
    for x in range(MAZE_SIZE):
        for z in range(MAZE_SIZE):
            b[(x, 0, z)] = rock(x, 0, z)
            chamber = CH_LO <= x <= CH_HI and CH_LO <= z <= CH_HI
            ring = CH_LO - 1 <= x <= CH_HI + 1 and CH_LO - 1 <= z <= CH_HI + 1
            if chamber:
                for y in range(1, CHAMBER_TOP + 1):
                    b[(x, y, z)] = (AIR, None, None)
                b[(x, CHAMBER_TOP + 1, z)] = rock(x, CHAMBER_TOP + 1, z)
            else:
                b[(x, MAZE_HEIGHT + 1, z)] = rock(x, MAZE_HEIGHT + 1, z)
                if ring:                              # seal the tall chamber above the maze roof
                    for y in range(MAZE_HEIGHT + 2, CHAMBER_TOP + 2):
                        b[(x, y, z)] = rock(x, y, z)
    for (x, y, z), v in layout.items():
        b[(x, y + 1, z)] = v
    cx, cy, cz = CONTROLLER
    b[(cx, cy, cz)] = ('avatarbending:badgermole_trial_controller', None,
                       {'id': 'avatarbending:badgermole_trial_controller'})
    for i, (dx, dz) in enumerate(PADS):
        b[(cx + dx, cy, cz + dz)] = ('avatarbending:tremor_pad', {'index': str(i)}, None)
    # The threshold corridor: where the dark begins (smooth basalt underfoot).
    tx = MAZE_SIZE
    for z in range(ENTRY_Z[0] - 1, ENTRY_Z[1] + 2):
        edge = z in (ENTRY_Z[0] - 1, ENTRY_Z[1] + 1)
        b[(tx, 0, z)] = ('minecraft:smooth_basalt', None, None) if not edge else rock(tx, 0, z)
        for y in range(1, MAZE_HEIGHT):
            b[(tx, y, z)] = rock(tx, y, z) if edge else (AIR, None, None)
        b[(tx, MAZE_HEIGHT, z)] = rock(tx, MAZE_HEIGHT, z)
    # The spiral-stair shaft up to the surface.
    for x in range(SHAFT_X0, SHAFT_X1 + 1):
        for z in range(SHAFT_Z0, SHAFT_Z1 + 1):
            wall = x in (SHAFT_X0, SHAFT_X1) or z in (SHAFT_Z0, SHAFT_Z1)
            for y in range(0, SHAFT_TOP):
                if wall:
                    opening = x == SHAFT_X0 and ENTRY_Z[0] <= z <= ENTRY_Z[1] and 1 <= y <= 3
                    top = y == SHAFT_TOP - 1
                    b[(x, y, z)] = (AIR, None, None) if opening else (
                        ('minecraft:mossy_cobblestone', None, None) if top else rock(x, y, z, 2))
                elif (x, z) == (36, 14) or y == 0:
                    b[(x, y, z)] = rock(x, y, z, 3)   # centre pillar and shaft floor
                else:
                    b[(x, y, z)] = (AIR, None, None)
            b[(x, SHAFT_TOP, z)] = (AIR, None, None)  # the open mouth
    for k in range(SHAFT_TOP):
        x, z = RING[k % len(RING)]
        b[(x, k, z)] = rock(x, k, z, 4)               # one step up per ring cell
    return b


def main():
    os.makedirs(OUT, exist_ok=True)
    layouts = {name: maze_blocks(seed) for name, seed in LAYOUTS.items()}
    for name, blocks in layouts.items():
        write_nbt(os.path.join(OUT, name + '.nbt'), build_template(blocks))
    shell = shell_blocks(layouts['badgermole_maze_a'])
    write_nbt(os.path.join(OUT, 'badgermole_cavern.nbt'), build_template(shell))
    size = [max(p[i] for p in shell) + 1 for i in range(3)]
    print('wrote badgermole_cavern.nbt', size, 'and', len(layouts), 'maze layouts')
    assert size == [39, 30, 33], 'shell size drifted from BadgermoleCavernGeometry'
    for name, blocks in layouts.items():
        assert [max(p[i] for p in blocks) + 1 for i in range(3)] == [MAZE_SIZE, MAZE_HEIGHT, MAZE_SIZE], name


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/generate_badgermole_cavern.py`
Expected: `wrote badgermole_cavern.nbt [39, 30, 33] and 3 maze layouts` and no assertion error.

- [ ] **Step 5: Worldgen data**

`src/main/resources/data/avatarbending/worldgen/structure/earth_badgermole_cavern.json`:

```json
{
  "type": "minecraft:jigsaw",
  "biomes": "#avatarbending:has_structure/earth_badgermole_cavern",
  "step": "underground_structures",
  "spawn_overrides": {},
  "terrain_adaptation": "none",
  "start_pool": "avatarbending:earth/badgermole_cavern",
  "size": 1,
  "start_height": { "absolute": -27 },
  "project_start_to_heightmap": "WORLD_SURFACE_WG",
  "max_distance_from_center": 80,
  "use_expansion_hack": false
}
```

`src/main/resources/data/avatarbending/worldgen/structure_set/earth_badgermole_cavern.json`:

```json
{
  "structures": [ { "structure": "avatarbending:earth_badgermole_cavern", "weight": 1 } ],
  "placement": { "type": "minecraft:random_spread", "spacing": 48, "separation": 24, "salt": 1843020716 }
}
```

`src/main/resources/data/avatarbending/worldgen/template_pool/earth/badgermole_cavern.json`:

```json
{
  "fallback": "minecraft:empty",
  "elements": [
    {
      "weight": 1,
      "element": {
        "element_type": "minecraft:single_pool_element",
        "location": "avatarbending:earth/badgermole_cavern",
        "projection": "rigid",
        "processors": "minecraft:empty"
      }
    }
  ]
}
```

`src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/earth_badgermole_cavern.json`:

```json
{
  "replace": false,
  "values": ["#minecraft:is_mountain", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills"]
}
```

- [ ] **Step 6: Textured cut renders (mandatory before commit)**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
S=.claude/skills/rendering-minecraft-structures
python $S/textured/export_assets.py \
  src/main/resources/data/avatarbending/structures/earth/badgermole_cavern.nbt \
  src/main/resources/data/avatarbending/structures/earth/badgermole_maze_a.nbt \
  src/main/resources/data/avatarbending/structures/earth/badgermole_maze_b.nbt \
  src/main/resources/data/avatarbending/structures/earth/badgermole_maze_c.nbt \
  --jar C:/Users/alonl/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
mkdir -p .superpowers/sdd/phase-3/renders/3d
python build_scripts/render_textured.py badgermole_cavern.nbt --out .superpowers/sdd/phase-3/renders/3d --cut z --suffix _cutz
python build_scripts/render_textured.py badgermole_cavern.nbt --out .superpowers/sdd/phase-3/renders/3d --cut x --yaw 1.2 --suffix _cutx
python build_scripts/render_textured.py badgermole_maze_a.nbt badgermole_maze_b.nbt badgermole_maze_c.nbt \
  --out .superpowers/sdd/phase-3/renders/3d --yaw 0.0 --pitch 1.35 --suffix _plan
```

Look at every PNG (Read them) and check, writing what you saw in the task report:
- `_cutz` / `_cutx`: the chamber reads as one tall open room inside a solid rock mass, the controller and the eight pads visible in its floor, maze corridors running off it at low height, the threshold corridor and the spiral shaft climbing to an open mouth at the top edge; no light sources anywhere (the census below double-checks).
- `_plan` x3: three visibly different labyrinths; each has the east entrance at the same place and two doorways into the (missing) centre square; corridors 3 wide; no sealed pockets.
- Block census: `python $S/block_census.py src/main/resources/data/avatarbending/structures/earth/badgermole_cavern.nbt` — expect no torch, lantern, glowstone, shroomlight or froglight entries.
If a render is wrong, fix the script and re-render; never commit an unseen structure.

- [ ] **Step 7: GameTests**

`src/main/java/com/avatarbending/gametest/earth/BadgermoleCavernGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.BadgermoleTrialControllerBlockEntity;
import com.avatarbending.core.earth.BadgermoleCavernGeometry;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.BadgermoleCavern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BadgermoleCavernGameTests {
    private BadgermoleCavernGameTests() {}

    private static Vec3i size(GameTestHelper helper, String name) {
        Optional<StructureTemplate> t = helper.getLevel().getStructureManager()
                .get(new ResourceLocation(AvatarBending.MODID, "earth/" + name));
        helper.assertTrue(t.isPresent(), "template earth/" + name + " must load");
        return t.get().getSize();
    }

    @GameTest(template = "empty")
    public static void cavernTemplatesLoadAtTheMirroredSizes(GameTestHelper helper) {
        helper.assertTrue(size(helper, "badgermole_cavern").equals(new Vec3i(39, 30, 33)), "the jigsaw piece");
        for (String layout : BadgermoleCavernGeometry.LAYOUT_NAMES) {
            helper.assertTrue(size(helper, layout).equals(new Vec3i(BadgermoleCavernGeometry.MAZE_SIZE,
                    BadgermoleCavernGeometry.MAZE_HEIGHT, BadgermoleCavernGeometry.MAZE_SIZE)), layout + " size");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCavernIsARegisteredStructure(GameTestHelper helper) {
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE)
                        .containsKey(new ResourceLocation(AvatarBending.MODID, "earth_badgermole_cavern")),
                "worldgen/structure/earth_badgermole_cavern.json must parse and register");
        helper.succeed();
    }

    private static boolean[] solidity(ServerLevel level, BlockPos ctrl) {
        int n = BadgermoleCavernGeometry.MAZE_SIZE;
        boolean[] out = new boolean[n * n * BadgermoleCavernGeometry.MAZE_HEIGHT];
        int i = 0;
        int[] o = BadgermoleCavernGeometry.MAZE_ORIGIN;
        for (int x = 0; x < n; x++)
            for (int y = 0; y < BadgermoleCavernGeometry.MAZE_HEIGHT; y++)
                for (int z = 0; z < n; z++)
                    out[i++] = !level.getBlockState(ctrl.offset(o[0] + x, o[1] + y, o[2] + z)).isAir();
        return out;
    }

    @GameTest(template = "empty")
    public static void restampingSwapsTheMazeButNeverTheChamber(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ctrl = helper.absolutePos(new BlockPos(8, 60, 6));   // far above every other test
        BlockPos marker = ctrl.above();                                // inside the chamber
        level.setBlock(marker, Blocks.GOLD_BLOCK.defaultBlockState(), 2);

        helper.assertTrue(BadgermoleCavern.stamp(level, ctrl, 0), "layout A stamps");
        boolean[] a = solidity(level, ctrl);
        helper.assertTrue(BadgermoleCavern.stamp(level, ctrl, 1), "layout B stamps");
        boolean[] b = solidity(level, ctrl);
        int changed = 0;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) changed++;
        helper.assertTrue(changed > 40, "the badgermoles rearranged the tunnels (" + changed + " blocks changed)");
        helper.assertTrue(level.getBlockState(marker).is(Blocks.GOLD_BLOCK), "a layout never touches the chamber");

        int[] o = BadgermoleCavernGeometry.MAZE_ORIGIN;
        for (BlockPos p : BlockPos.betweenClosed(ctrl.offset(o[0], o[1], o[2]),
                ctrl.offset(-o[0], o[1] + BadgermoleCavernGeometry.MAZE_HEIGHT - 1, -o[2]))) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lightIsPutOutInsideTheCavernOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // High above the test grid: the sweep covers 34x9x33 blocks and must never reach another
        // test's fire or torches. sweepLight needs only the controller's position, not the block.
        BlockPos ctrl = helper.absolutePos(new BlockPos(8, 40, 6));
        BlockPos torchIn = ctrl.offset(2, 1, 0);
        BlockPos campfire = ctrl.offset(4, 1, 0);
        BlockPos torchOut = ctrl.offset(-4, -1, 0);                   // below the cavern floor
        for (BlockPos p : new BlockPos[]{torchIn, campfire, torchOut}) {
            level.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
        }
        level.setBlock(torchIn, Blocks.TORCH.defaultBlockState(), 3);
        level.setBlock(campfire, Blocks.CAMPFIRE.defaultBlockState(), 3);
        level.setBlock(torchOut, Blocks.TORCH.defaultBlockState(), 3);

        int snuffed = BadgermoleCavern.sweepLight(level, ctrl);
        helper.assertTrue(snuffed == 2, "both lights inside go out (got " + snuffed + ")");
        helper.assertTrue(level.getBlockState(torchIn).isAir(), "the torch is extinguished");
        helper.assertTrue(level.getBlockState(campfire).is(Blocks.CAMPFIRE)
                        && !level.getBlockState(campfire).getValue(BlockStateProperties.LIT),
                "the campfire is put out in place, its block entity untouched");
        helper.assertTrue(level.getBlockState(torchOut).is(Blocks.TORCH), "outside the dark, light survives");

        for (BlockPos p : new BlockPos[]{torchIn, campfire, torchOut}) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(p.below(), Blocks.AIR.defaultBlockState(), 3);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nightVisionIsStrippedInTheDark(GameTestHelper helper) {
        ServerPlayer p = EarthEquipmentTestSupport.detached(helper, 4, 1, 4, 0f, 0f);
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 6000, 0));
        helper.assertTrue(BadgermoleCavern.enforceDarkness(p), "night vision is taken away");
        helper.assertFalse(p.hasEffect(MobEffects.NIGHT_VISION), "enter without light");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twoResidentsArePopulatedOnce(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(8, 1, 6, EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER.get());
        BlockPos ctrl = helper.absolutePos(new BlockPos(8, 1, 6));
        BadgermoleTrialControllerBlockEntity be =
                (BadgermoleTrialControllerBlockEntity) helper.getLevel().getBlockEntity(ctrl);
        helper.assertTrue(be != null, "the controller has its block entity");
        long now = helper.getLevel().getGameTime();
        helper.assertTrue(be.ensureResidents(helper.getLevel(), now) == 2, "two adult badgermoles live in it");
        helper.assertTrue(be.ensureResidents(helper.getLevel(), now + 1) == 0, "no duplicates");
        helper.assertTrue(BadgermoleCavern.residents(helper.getLevel(), ctrl).size() == 2, "both are homed here");
        helper.succeed();
    }
}
```

- [ ] **Step 8: Lang, run, commit**

Append to `en_us.json`:

```json
  "block.avatarbending.badgermole_trial_controller": "Heart of the Badgermole Cavern",
  "block.avatarbending.tremor_pad": "Tremor Pad"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` then `... runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL; `All N required tests passed :)`, N = previous + 6; no worldgen registry errors in the server log.
Prove it can fail: (a) change `LAYOUTS` seed of `badgermole_maze_b` to 11 (same as A), regenerate → `restampingSwapsTheMazeButNeverTheChamber` red; restore seed 23, regenerate; (b) in `sweepLight` drop the `LIT` branch → `lightIsPutOutInsideTheCavernOnly` red (the campfire stays lit). Restore, green. Report.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/block/earth/TremorPadBlock.java \
        src/main/java/com/avatarbending/block/earth/BadgermoleTrialControllerBlock.java \
        src/main/java/com/avatarbending/block/earth/BadgermoleTrialControllerBlockEntity.java \
        src/main/java/com/avatarbending/registry/EarthBlockEntities.java \
        src/main/java/com/avatarbending/registry/EarthBlocks.java \
        src/main/java/com/avatarbending/registry/EarthItems.java \
        src/main/java/com/avatarbending/world/earth/BadgermoleCavern.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/java/com/avatarbending/gametest/earth/BadgermoleCavernGameTests.java \
        build_scripts/earth/generate_trial_block_textures.py \
        build_scripts/earth/generate_badgermole_cavern.py \
        src/main/resources/data/avatarbending/structures/earth/badgermole_cavern.nbt \
        src/main/resources/data/avatarbending/structures/earth/badgermole_maze_a.nbt \
        src/main/resources/data/avatarbending/structures/earth/badgermole_maze_b.nbt \
        src/main/resources/data/avatarbending/structures/earth/badgermole_maze_c.nbt \
        src/main/resources/data/avatarbending/worldgen/structure/earth_badgermole_cavern.json \
        src/main/resources/data/avatarbending/worldgen/structure_set/earth_badgermole_cavern.json \
        src/main/resources/data/avatarbending/worldgen/template_pool/earth/badgermole_cavern.json \
        src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure/earth_badgermole_cavern.json \
        src/main/resources/assets/avatarbending/textures/block/badgermole_trial_controller.png \
        src/main/resources/assets/avatarbending/textures/block/tremor_pad.png \
        src/main/resources/assets/avatarbending/models/block/badgermole_trial_controller.json \
        src/main/resources/assets/avatarbending/models/block/tremor_pad.json \
        src/main/resources/assets/avatarbending/models/item/badgermole_trial_controller.json \
        src/main/resources/assets/avatarbending/models/item/tremor_pad.json \
        src/main/resources/assets/avatarbending/blockstates/badgermole_trial_controller.json \
        src/main/resources/assets/avatarbending/blockstates/tremor_pad.json \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): the badgermole cavern - lightless labyrinth under the mountains (P-8)

Cave of Two Lovers maze with three swappable layouts, a sealed central chamber with the trial
controller and tremor pads, a threshold where light goes out, and two resident badgermoles.
Textured cut renders reviewed before commit.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---
### Task 12: The neutral-jing trial service — SavedData, fail hooks, the reward

The server-authoritative shell around Task 9's model: per-player progress in SavedData, the controller's per-tick call, the tremor pads' step hook, the three ways to fail (attack, bending, forcing a passage), the badgermoles' orders (circle the waiting student, lead the follow), and the P-5 reward.

**Ruling P-5 applied (the reward):** set `MasteryTier.MASTER`; teach `avatarbending:seismic_sense` and `avatarbending:earth_armor` with `BenderState.learn(id, Element.EARTH, MasteryTier.MASTER)` (no ability registration needed, verified); `EarthPersistentFlags.setBlindBandit(player, true)` (P-3's hook for the Blind Bandit animation set); sync. Metalbending is **not** taught here (P-5). Additionally the student receives the **coin purse** — the lesson kit of the second gate (Task 10 ruling).

**Rulings baked into this task:**
- Ruling: only earthbenders (any tier) are taken as students; one student per cavern at a time (the controller's active student); others are ignored until the chamber is free — the badgermoles can only circle one listener — cost if wrong: a queue later.
- Ruling: "any attempt to force a passage" = a block break or placement inside the cavern bounds by the student during the trial: the edit is cancelled and the trial fails. "Any attack" = any `LivingAttackEvent` whose attacker is the student, on anything. "Any bending" = any `EarthCastBus` event for the student (3A's bus; 3B fires it on every successful earth cast). Moving is not a failure (Task 9) — cost if wrong: none.
- Ruling: every failure and every completion requests a maze restamp (P-8 "after each trial reset"); the controller applies it once no one is in the corridors — cost if wrong: none.
- Ruling: badgermoles never hunt a student (the trial is theirs to judge); circling and leading suppress their targeting — cost if wrong: none.
- Ruling: trial progress is stored in the overworld's DimensionDataStorage (`computeIfAbsent(load, new, name)`; `SavedData.Factory` does not exist in 1.20.1) and marked dirty on every event and every 100 ticks of waiting — cost if wrong: a crash can lose up to 5 s of a wait.

**Files:**
- Create: `src/main/java/com/avatarbending/world/earth/BadgermoleTrialData.java`
- Create: `src/main/java/com/avatarbending/world/earth/BadgermoleTrial.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthGateSetup.java`
- Modify: `src/main/java/com/avatarbending/block/earth/BadgermoleTrialControllerBlockEntity.java` (+2 lines in `serverTick`)
- Modify: `src/main/java/com/avatarbending/block/earth/TremorPadBlock.java` (+`stepOn`)
- Modify: `src/main/java/com/avatarbending/entity/earth/BadgermoleEntity.java` (1 condition)
- Modify: `en_us.json` (append)
- Create: `src/main/java/com/avatarbending/gametest/earth/NeutralJingTrialGameTests.java`

**Interfaces:**
- Consumes: `NeutralJingTrialModel`, `BadgermoleCavernGeometry`, `BadgermoleCavern.inChamber/padPos/residents`, `BadgermoleEntity.setCircleTarget/setLeadPad`, 3A's `EarthPlayerTracker.jing(ServerPlayer).full()`, `EarthCastBus.addListener(BiConsumer<ServerPlayer,String>)`, `EarthPersistentFlags.setBlindBandit(Player, boolean)`, `EarthBenders`, `EarthItems.COIN_PURSE`, `EarthSounds.TRIAL_*`/`JING_FULL`/`BADGERMOLE_STAMP`, `BenderCapability.sync`.
- Produces: `BadgermoleTrialData` (`NAME`, `static get(ServerLevel)`, `Entry { BlockPos controller; NeutralJingTrialModel model; }`, `entry(UUID, BlockPos)`, `@Nullable existing(UUID)`, `@Nullable activeStudent(BlockPos)`, `setActiveStudent(BlockPos, @Nullable UUID)`, `requestRestamp(BlockPos)`, `takeRestampRequest(BlockPos)`, `restampRequested(BlockPos)`); `BadgermoleTrial` (`SEISMIC_SENSE`, `EARTH_ARMOR`; `static void tickController(ServerLevel, BlockPos, List<ServerPlayer>, long)`; `static Event tickStudent(ServerLevel, BlockPos, ServerPlayer, long)`; `static Event step(ServerLevel, BlockPos, ServerPlayer, int pad, long)`; `static void onPadStep(ServerLevel, BlockPos padPos, BlockState, ServerPlayer)`; `static boolean fail(ServerLevel, ServerPlayer, String reasonKey)`; `static boolean isStudent(Player)`; `static @Nullable NeutralJingTrialModel progress(ServerPlayer)`; `static void onCast(ServerPlayer, String)`).

- [ ] **Step 1: Per-player progress in SavedData**

`src/main/java/com/avatarbending/world/earth/BadgermoleTrialData.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.BadgermoleCavernGeometry;
import com.avatarbending.core.earth.NeutralJingTrialModel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Neutral-jing trial progress, per player (earth spec 3), plus each cavern's active student and
 * pending layout swap. Stored in the overworld's DimensionDataStorage via computeIfAbsent — in
 * 1.20.1 there is no SavedData.Factory (verified).
 */
public class BadgermoleTrialData extends SavedData {
    public static final String NAME = "avatarbending_badgermole_trial";

    public static final class Entry {
        public BlockPos controller;
        public NeutralJingTrialModel model;

        Entry(BlockPos controller, NeutralJingTrialModel model) {
            this.controller = controller;
            this.model = model;
        }
    }

    private final Map<UUID, Entry> students = new HashMap<>();
    private final Map<BlockPos, UUID> active = new HashMap<>();
    private final Set<BlockPos> restamp = new HashSet<>();

    public static BadgermoleTrialData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(BadgermoleTrialData::load, BadgermoleTrialData::new, NAME);
    }

    public Entry entry(UUID player, BlockPos controller) {
        Entry e = students.get(player);
        if (e == null) {
            e = new Entry(controller.immutable(), new NeutralJingTrialModel(BadgermoleCavernGeometry.PADS.length,
                    player.getLeastSignificantBits() ^ controller.asLong()));
            students.put(player, e);
            setDirty();
        }
        return e;
    }

    @Nullable
    public Entry existing(UUID player) {
        return students.get(player);
    }

    @Nullable
    public UUID activeStudent(BlockPos controller) {
        return active.get(controller);
    }

    public void setActiveStudent(BlockPos controller, @Nullable UUID player) {
        if (player == null) active.remove(controller);
        else active.put(controller.immutable(), player);
        setDirty();
    }

    public void requestRestamp(BlockPos controller) {
        restamp.add(controller.immutable());
        setDirty();
    }

    public boolean restampRequested(BlockPos controller) {
        return restamp.contains(controller);
    }

    public boolean takeRestampRequest(BlockPos controller) {
        boolean had = restamp.remove(controller);
        if (had) setDirty();
        return had;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        students.forEach((id, e) -> {
            CompoundTag t = new CompoundTag();
            NeutralJingTrialModel m = e.model;
            t.putUUID("Player", id);
            t.putLong("Controller", e.controller.asLong());
            t.putString("Phase", m.phase().name());
            t.putInt("Still", m.stillTicks());
            t.putLong("Seed", m.seed());
            t.putInt("Follow", m.followIndex());
            t.putLong("Stamp", m.stampTick());
            t.putLong("Ready", m.readyTick());
            t.putInt("LastPad", m.lastMatchedPad());
            t.putLong("Cooldown", m.cooldownUntil());
            list.add(t);
        });
        tag.put("Students", list);
        ListTag actives = new ListTag();
        active.forEach((pos, id) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("Controller", pos.asLong());
            t.putUUID("Player", id);
            actives.add(t);
        });
        tag.put("Active", actives);
        tag.putLongArray("Restamp", restamp.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }

    public static BadgermoleTrialData load(CompoundTag tag) {
        BadgermoleTrialData data = new BadgermoleTrialData();
        ListTag list = tag.getList("Students", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            NeutralJingTrialModel.Phase phase;
            try {
                phase = NeutralJingTrialModel.Phase.valueOf(t.getString("Phase"));
            } catch (IllegalArgumentException bad) {
                phase = NeutralJingTrialModel.Phase.IDLE;
            }
            NeutralJingTrialModel m = NeutralJingTrialModel.restore(BadgermoleCavernGeometry.PADS.length, phase,
                    t.getInt("Still"), t.getLong("Seed"), t.getInt("Follow"), t.getLong("Stamp"), t.getLong("Ready"),
                    t.getInt("LastPad"), t.getLong("Cooldown"));
            data.students.put(t.getUUID("Player"), new Entry(BlockPos.of(t.getLong("Controller")), m));
        }
        ListTag actives = tag.getList("Active", Tag.TAG_COMPOUND);
        for (int i = 0; i < actives.size(); i++) {
            CompoundTag t = actives.getCompound(i);
            data.active.put(BlockPos.of(t.getLong("Controller")), t.getUUID("Player"));
        }
        for (long pos : tag.getLongArray("Restamp")) data.restamp.add(BlockPos.of(pos));
        return data;
    }
}
```

- [ ] **Step 2: The trial service**

`src/main/java/com/avatarbending/world/earth/BadgermoleTrial.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.TremorPadBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.BadgermoleCavernGeometry;
import com.avatarbending.core.earth.NeutralJingTrialModel;
import com.avatarbending.core.earth.NeutralJingTrialModel.Event;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The badgermole master gate (earth spec 3): neutral jing — wait and listen — then copy the
 * badgermoles. Server-authoritative: nothing here trusts the client beyond its position.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class BadgermoleTrial {
    public static final String SEISMIC_SENSE = "avatarbending:seismic_sense";
    public static final String EARTH_ARMOR = "avatarbending:earth_armor";

    private static final Map<UUID, Vec3> LAST_POSITION = new HashMap<>();

    private BadgermoleTrial() {}

    /** Called by the controller every tick with the players inside the cavern. */
    public static void tickController(ServerLevel level, BlockPos ctrl, List<ServerPlayer> inside, long now) {
        BadgermoleTrialData data = BadgermoleTrialData.get(level);
        UUID active = data.activeStudent(ctrl);
        if (active != null && inside.stream().noneMatch(p -> p.getUUID().equals(active))) {
            BadgermoleTrialData.Entry e = data.existing(active);
            if (e != null && e.model.isStudent()) e.model.tick(now, false, 0.0, false);   // left the cavern: LEFT
            data.setActiveStudent(ctrl, null);
            releaseResidents(level, ctrl);
        }
        for (ServerPlayer p : inside) tickStudent(level, ctrl, p, now);
    }

    public static Event tickStudent(ServerLevel level, BlockPos ctrl, ServerPlayer player, long now) {
        if (player.isSpectator() || !EarthBenders.isEarthbender(player)) return Event.NONE;
        BadgermoleTrialData data = BadgermoleTrialData.get(level);
        UUID active = data.activeStudent(ctrl);
        if (active != null && !active.equals(player.getUUID())) return Event.NONE;
        BadgermoleTrialData.Entry e = data.entry(player.getUUID(), ctrl);
        if (e.model.phase() == NeutralJingTrialModel.Phase.COMPLETE) return Event.NONE;
        if (!e.controller.equals(ctrl)) {
            if (e.model.isStudent()) return Event.NONE;
            e.controller = ctrl.immutable();
        }
        Vec3 pos = player.position();
        Vec3 previous = LAST_POSITION.put(player.getUUID(), pos);
        double moved = previous == null ? 0.0 : Math.hypot(pos.x - previous.x, pos.z - previous.z);
        Event ev = e.model.tick(now, BadgermoleCavern.inChamber(ctrl, pos), moved,
                EarthPlayerTracker.jing(player).full());
        if (ev != Event.NONE || now % 100L == 0L) data.setDirty();
        react(level, ctrl, player, e, ev, data);
        return ev;
    }

    public static Event step(ServerLevel level, BlockPos ctrl, ServerPlayer player, int pad, long now) {
        BadgermoleTrialData data = BadgermoleTrialData.get(level);
        BadgermoleTrialData.Entry e = data.existing(player.getUUID());
        if (e == null || !e.controller.equals(ctrl)) return Event.NONE;
        Event ev = e.model.step(now, pad);
        if (ev != Event.NONE) data.setDirty();
        react(level, ctrl, player, e, ev, data);
        return ev;
    }

    /** TremorPadBlock#stepOn: the pad's own index locates its controller exactly. */
    public static void onPadStep(ServerLevel level, BlockPos padPos, BlockState state, ServerPlayer player) {
        int index = state.getValue(TremorPadBlock.INDEX);
        int[] offset = BadgermoleCavernGeometry.PADS[index];
        BlockPos ctrl = padPos.offset(-offset[0], 0, -offset[1]);
        if (!level.getBlockState(ctrl).is(EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER.get())) return;
        step(level, ctrl, player, index, level.getGameTime());
    }

    public static boolean fail(ServerLevel level, ServerPlayer player, String reasonKey) {
        BadgermoleTrialData data = BadgermoleTrialData.get(level);
        BadgermoleTrialData.Entry e = data.existing(player.getUUID());
        if (e == null || !e.model.isStudent()) return false;
        if (e.model.fail(level.getGameTime()) != Event.FAILED) return false;
        data.setActiveStudent(e.controller, null);
        data.requestRestamp(e.controller);
        releaseResidents(level, e.controller);
        EarthSounds.play(level, null, player.getX(), player.getY(), player.getZ(), EarthSounds.TRIAL_FAIL,
                SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable(reasonKey), false);
        return true;
    }

    public static boolean isStudent(Player player) {
        if (!(player instanceof ServerPlayer sp)) return false;
        BadgermoleTrialData.Entry e = BadgermoleTrialData.get(sp.serverLevel()).existing(sp.getUUID());
        return e != null && e.model.isStudent();
    }

    @Nullable
    public static NeutralJingTrialModel progress(ServerPlayer player) {
        BadgermoleTrialData.Entry e = BadgermoleTrialData.get(player.serverLevel()).existing(player.getUUID());
        return e == null ? null : e.model;
    }

    /** EarthCastBus listener (registered by EarthGateSetup): any bending fails the trial. */
    public static void onCast(ServerPlayer caster, String abilityId) {
        if (isStudent(caster)) fail(caster.serverLevel(), caster, "message.avatarbending.trial_failed_bending");
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && isStudent(attacker)) {
            fail(attacker.serverLevel(), attacker, "message.avatarbending.trial_failed_attack");
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && forcing(player, event.getPos())) {
            event.setCanceled(true);
            fail(player.serverLevel(), player, "message.avatarbending.trial_failed_force");
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && forcing(player, event.getPos())) {
            event.setCanceled(true);
            fail(player.serverLevel(), player, "message.avatarbending.trial_failed_force");
        }
    }

    private static boolean forcing(ServerPlayer player, BlockPos pos) {
        BadgermoleTrialData.Entry e = BadgermoleTrialData.get(player.serverLevel()).existing(player.getUUID());
        if (e == null || !e.model.isStudent()) return false;
        return BadgermoleCavernGeometry.inCavern(pos.getX() - e.controller.getX(), pos.getY() - e.controller.getY(),
                pos.getZ() - e.controller.getZ());
    }

    private static void react(ServerLevel level, BlockPos ctrl, ServerPlayer player, BadgermoleTrialData.Entry e,
                              Event ev, BadgermoleTrialData data) {
        switch (ev) {
            case BEGAN -> {
                data.setActiveStudent(ctrl, player.getUUID());
                for (BadgermoleEntity mole : BadgermoleCavern.residents(level, ctrl)) {
                    mole.setLeadPad(null);
                    mole.setCircleTarget(player.getUUID());
                }
                EarthSounds.play(level, null, player.getX(), player.getY(), player.getZ(), EarthSounds.TRIAL_BEGIN,
                        SoundSource.AMBIENT, 1.0f, 1.0f);
                player.displayClientMessage(Component.translatable("message.avatarbending.trial_begin"), true);
            }
            case STILLNESS_BROKEN -> player.displayClientMessage(Component.translatable("message.avatarbending.trial_be_still"), true);
            case LEFT -> {
                data.setActiveStudent(ctrl, null);
                releaseResidents(level, ctrl);
            }
            case JING_FULL -> {
                EarthSounds.play(level, null, player.getX(), player.getY(), player.getZ(), EarthSounds.JING_FULL,
                        SoundSource.AMBIENT, 1.0f, 1.0f);
                player.displayClientMessage(Component.translatable("message.avatarbending.trial_jing_full"), true);
                lead(level, ctrl, e.model.currentPad());
            }
            case STAMP -> {
                BlockPos pad = BadgermoleCavern.padPos(ctrl, e.model.currentPad());
                EarthSounds.play(level, null, pad.getX() + 0.5, pad.getY() + 1.0, pad.getZ() + 0.5,
                        EarthSounds.BADGERMOLE_STAMP, SoundSource.NEUTRAL, 1.0f, 1.0f);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()),
                        pad.getX() + 0.5, pad.getY() + 1.05, pad.getZ() + 0.5, 12, 0.4, 0.05, 0.4, 0.05);
            }
            case MATCH -> {
                EarthSounds.play(level, null, player.getX(), player.getY(), player.getZ(), EarthSounds.TRIAL_MATCH,
                        SoundSource.AMBIENT, 1.0f, 1.0f);
                lead(level, ctrl, e.model.currentPad());
            }
            case MISMATCH -> {
                player.displayClientMessage(Component.translatable("message.avatarbending.trial_listen_again"), true);
                lead(level, ctrl, e.model.currentPad());
            }
            case COMPLETED -> {
                data.setActiveStudent(ctrl, null);
                data.requestRestamp(ctrl);
                releaseResidents(level, ctrl);
                reward(level, player);
            }
            default -> {
            }
        }
    }

    private static void lead(ServerLevel level, BlockPos ctrl, int pad) {
        List<BadgermoleEntity> residents = BadgermoleCavern.residents(level, ctrl);
        for (int i = 0; i < residents.size(); i++) {
            BadgermoleEntity mole = residents.get(i);
            mole.setCircleTarget(null);
            mole.setLeadPad(i == 0 && pad >= 0 ? BadgermoleCavern.padPos(ctrl, pad) : null);
        }
    }

    private static void releaseResidents(ServerLevel level, BlockPos ctrl) {
        for (BadgermoleEntity mole : BadgermoleCavern.residents(level, ctrl)) {
            mole.setCircleTarget(null);
            mole.setLeadPad(null);
        }
    }

    /** P-5: Master tier, seismic sense and earth armor, the Blind Bandit flag; plus the lesson purse. */
    private static void reward(ServerLevel level, ServerPlayer player) {
        EarthBenders.state(player).ifPresent(s -> {
            if (!s.getTier().allows(MasteryTier.MASTER)) s.setTier(MasteryTier.MASTER);
            s.learn(SEISMIC_SENSE, Element.EARTH, MasteryTier.MASTER);
            s.learn(EARTH_ARMOR, Element.EARTH, MasteryTier.MASTER);
        });
        EarthPersistentFlags.setBlindBandit(player, true);
        ItemStack purse = new ItemStack(EarthItems.COIN_PURSE.get());
        if (!player.getInventory().add(purse)) player.drop(purse, false);
        BenderCapability.sync(player);
        EarthSounds.play(level, null, player.getX(), player.getY(), player.getZ(), EarthSounds.TRIAL_COMPLETE,
                SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable("message.avatarbending.trial_complete"), false);
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthGateSetup.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** Registers the trial's bending listener on 3A's EarthCastBus once, at common setup. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EarthGateSetup {
    private EarthGateSetup() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> EarthCastBus.addListener(BadgermoleTrial::onCast));
    }
}
```

- [ ] **Step 3: Wire the controller, the pads and the badgermoles**

In `BadgermoleTrialControllerBlockEntity.serverTick`, insert immediately before the line `boolean corridorsOccupied = false;`:

```java
        com.avatarbending.world.earth.BadgermoleTrial.tickController(serverLevel, pos, inside, now);
        if (com.avatarbending.world.earth.BadgermoleTrialData.get(serverLevel).takeRestampRequest(pos)) be.requestRestamp();
```

In `TremorPadBlock` add (imports `com.avatarbending.world.earth.BadgermoleTrial`, `net.minecraft.core.BlockPos`, `net.minecraft.server.level.ServerLevel`, `net.minecraft.server.level.ServerPlayer`, `net.minecraft.world.entity.Entity`, `net.minecraft.world.level.Level`):

```java
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
            BadgermoleTrial.onPadStep(serverLevel, pos, state, player);
        }
        super.stepOn(level, pos, state, entity);
    }
```

In `BadgermoleEntity.updateVibrationTarget`, change the skip condition to also skip students (import `com.avatarbending.world.earth.BadgermoleTrial`):

```java
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || BadgermoleTrial.isStudent(p)) {
```

- [ ] **Step 4: Lang**

Append to `en_us.json`:

```json
  "message.avatarbending.trial_begin": "The badgermoles are listening. Be still.",
  "message.avatarbending.trial_be_still": "Be still. The earth is listening.",
  "message.avatarbending.trial_jing_full": "Neutral jing. Now follow them.",
  "message.avatarbending.trial_listen_again": "You guessed. Listen for the stamp.",
  "message.avatarbending.trial_failed_attack": "You struck out. The earth goes quiet.",
  "message.avatarbending.trial_failed_bending": "You forced the earth. The earth goes quiet.",
  "message.avatarbending.trial_failed_force": "You forced a passage. The earth goes quiet.",
  "message.avatarbending.trial_complete": "You waited, you listened, then you acted. You are a master earthbender."
```

- [ ] **Step 5: GameTests driving the real service**

No controller block is placed in these tests except the pad-routing one: a placed controller ticks, and a restamp stamps a 33x33 maze that would reach into neighbouring tests. The service needs only the controller's position.

`src/main/java/com/avatarbending/gametest/earth/NeutralJingTrialGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.TremorPadBlock;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.core.earth.NeutralJingTrialModel;
import com.avatarbending.core.earth.NeutralJingTrialModel.Event;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.BadgermoleCavern;
import com.avatarbending.world.earth.BadgermoleTrial;
import com.avatarbending.world.earth.BadgermoleTrialData;
import com.avatarbending.world.earth.EarthCastBus;
import com.avatarbending.world.earth.EarthPersistentFlags;
import com.avatarbending.world.earth.EarthPlayerTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.core.earth.NeutralJingTrialModel.*;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class NeutralJingTrialGameTests {
    private NeutralJingTrialGameTests() {}

    private static BlockPos ctrl(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(8, 1, 6));
    }

    /** Feet one block above the controller: inside the chamber (dy = 1). */
    private static ServerPlayer student(GameTestHelper helper, Element element) {
        ServerPlayer p = EarthEquipmentTestSupport.networked(helper, 8.5, 2, 6.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(p, element, MasteryTier.ADEPT);
        return p;
    }

    private static void fillJing(ServerPlayer p) {
        JingMeter jing = EarthPlayerTracker.jing(p);
        for (int i = 0; i < 200_000 && !jing.full(); i++) jing.tick(true, false);
    }

    /** Runs the wait from {@code t} and returns the time the wait ended. */
    private static long waitOut(ServerLevel level, BlockPos ctrl, ServerPlayer p, long t, GameTestHelper helper) {
        helper.assertTrue(BadgermoleTrial.tickStudent(level, ctrl, p, t) == Event.BEGAN, "entering the chamber begins the trial");
        Event ev = Event.NONE;
        for (int i = 1; i <= REQUIRED_STILL_TICKS; i++) ev = BadgermoleTrial.tickStudent(level, ctrl, p, t + i);
        helper.assertTrue(ev == Event.JING_FULL, "three still minutes with a full Jing meter end the wait (got " + ev + ")");
        return t + REQUIRED_STILL_TICKS;
    }

    @GameTest(template = "empty")
    public static void aStudentWhoWaitsAndFollowsBecomesAMaster(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ctrl = ctrl(helper);
        ServerPlayer p = student(helper, Element.EARTH);
        fillJing(p);
        long t = waitOut(level, ctrl, p, level.getGameTime(), helper);
        Event ev = Event.NONE;
        for (int k = 0; k < SEQUENCE_LENGTH; k++) {
            t += LEAD_DELAY_TICKS;
            helper.assertTrue(BadgermoleTrial.tickStudent(level, ctrl, p, t) == Event.STAMP, "the lead stamps pad " + k);
            ev = BadgermoleTrial.step(level, ctrl, p, BadgermoleTrial.progress(p).currentPad(), t + 10);
            t += 10;
        }
        helper.assertTrue(ev == Event.COMPLETED, "copying the badgermoles completes the trial");

        BenderState s = EarthEquipmentTestSupport.bend(p, Element.EARTH, MasteryTier.MASTER);   // re-read; tier already MASTER
        helper.assertTrue(s.getTier() == MasteryTier.MASTER, "P-5: Master tier");
        helper.assertTrue(s.hasLearned(BadgermoleTrial.SEISMIC_SENSE), "P-5: seismic sense, a badgermole technique");
        helper.assertTrue(s.hasLearned(BadgermoleTrial.EARTH_ARMOR), "P-5: earth armor");
        helper.assertFalse(s.hasLearned(MetalbendingEligibility.METALBENDING_ID), "P-5: metalbending is the coin lesson's");
        helper.assertTrue(EarthPersistentFlags.blindBandit(p), "P-3: the Blind Bandit flag is set");
        helper.assertTrue(p.getInventory().contains(new ItemStack(EarthItems.COIN_PURSE.get())), "the lesson purse is given");
        helper.assertTrue(BadgermoleTrialData.get(level).restampRequested(ctrl), "P-8: the tunnels rearrange afterwards");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bendingFailsAndResetsTheTrial(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ctrl = ctrl(helper);
        ServerPlayer p = student(helper, Element.EARTH);
        long t = level.getGameTime();
        BadgermoleTrial.tickStudent(level, ctrl, p, t);
        for (int i = 1; i <= 100; i++) BadgermoleTrial.tickStudent(level, ctrl, p, t + i);

        EarthCastBus.fire(p, "avatarbending:earth_fists");   // the real bus 3B fires on every earth cast

        helper.assertTrue(BadgermoleTrial.progress(p).phase() == Phase.IDLE, "any bending fails the trial");
        helper.assertTrue(BadgermoleTrialData.get(level).restampRequested(ctrl), "a reset reconfigures the maze");
        helper.assertTrue(BadgermoleTrial.tickStudent(level, ctrl, p, t + 101) == Event.NONE, "and the student must wait");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anAttackFailsTheTrial(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        BlockPos ctrl = ctrl(helper);
        ServerPlayer p = student(helper, Element.EARTH);
        BadgermoleTrial.tickStudent(level, ctrl, p, level.getGameTime());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        zombie.hurt(p.damageSources().playerAttack(p), 1.0f);   // LivingAttackEvent, the real hook
        helper.assertTrue(BadgermoleTrial.progress(p).phase() == Phase.IDLE, "any attack fails the trial");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void forcingAPassageIsRefusedAndFails(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ctrl = ctrl(helper);
        ServerPlayer p = student(helper, Element.EARTH);
        BadgermoleTrial.tickStudent(level, ctrl, p, level.getGameTime());
        BlockPos wall = ctrl.offset(-10, 2, 3);                 // a maze wall position inside the cavern
        BlockState rock = Blocks.DEEPSLATE.defaultBlockState();
        boolean cancelled = MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, wall, rock, p));
        helper.assertTrue(cancelled, "the passage is not forced");
        helper.assertTrue(BadgermoleTrial.progress(p).phase() == Phase.IDLE, "trying fails the trial");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void movingOnlyRestartsTheWait(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ctrl = ctrl(helper);
        ServerPlayer p = student(helper, Element.EARTH);
        long t = level.getGameTime();
        BadgermoleTrial.tickStudent(level, ctrl, p, t);
        for (int i = 1; i <= 500; i++) BadgermoleTrial.tickStudent(level, ctrl, p, t + i);
        p.moveTo(p.getX() + 1.0, p.getY(), p.getZ(), p.getYRot(), p.getXRot());
        helper.assertTrue(BadgermoleTrial.tickStudent(level, ctrl, p, t + 501) == Event.STILLNESS_BROKEN, "moving is noticed");
        NeutralJingTrialModel m = BadgermoleTrial.progress(p);
        helper.assertTrue(m.phase() == Phase.WAITING && m.stillTicks() == 0, "the wait starts over, the trial goes on");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyEarthbendersAreTakenAndOneAtATime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ctrl = ctrl(helper);
        ServerPlayer firebender = student(helper, Element.FIRE);
        helper.assertTrue(BadgermoleTrial.tickStudent(level, ctrl, firebender, level.getGameTime()) == Event.NONE,
                "the badgermoles teach earthbending only");
        ServerPlayer first = student(helper, Element.EARTH);
        ServerPlayer second = student(helper, Element.EARTH);
        helper.assertTrue(BadgermoleTrial.tickStudent(level, ctrl, first, level.getGameTime()) == Event.BEGAN, "first in");
        helper.assertTrue(BadgermoleTrial.tickStudent(level, ctrl, second, level.getGameTime()) == Event.NONE,
                "one listener at a time");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTremorPadRoutesTheStepToItsController(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(8, 1, 6), EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER.get());
        BlockPos ctrl = ctrl(helper);
        ServerPlayer p = student(helper, Element.EARTH);
        fillJing(p);
        long g = level.getGameTime();
        long t = waitOut(level, ctrl, p, g - REQUIRED_STILL_TICKS - LEAD_DELAY_TICKS - 10, helper);
        helper.assertTrue(BadgermoleTrial.tickStudent(level, ctrl, p, t + LEAD_DELAY_TICKS) == Event.STAMP, "stamped 10 ticks ago");
        int index = BadgermoleTrial.progress(p).currentPad();
        BlockPos pad = BadgermoleCavern.padPos(ctrl, index);
        BlockState padState = EarthBlocks.TREMOR_PAD.get().defaultBlockState().setValue(TremorPadBlock.INDEX, index);
        level.setBlock(pad, padState, 3);

        EarthBlocks.TREMOR_PAD.get().stepOn(level, pad, padState, p);   // the block's real hook

        helper.assertTrue(BadgermoleTrial.progress(p).followIndex() == 1, "the stamped pad, stepped in time, matches");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theBadgermolesDoNotHuntTheirStudent(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        BlockPos ctrl = ctrl(helper);
        ServerPlayer p = student(helper, Element.EARTH);
        BadgermoleTrial.tickStudent(level, ctrl, p, level.getGameTime());
        BadgermoleEntity mole = helper.spawnWithNoFreeWill(EarthEntities.BADGERMOLE.get(), new BlockPos(5, 1, 6));
        long t = level.getGameTime();
        mole.updateVibrationTarget(List.of(p), t);
        p.moveTo(p.getX(), p.getY(), p.getZ() + 1.0, p.getYRot(), p.getXRot());
        mole.updateVibrationTarget(List.of(p), t + 10);
        helper.assertTrue(mole.getTarget() == null, "a student is the badgermoles' to judge, not to hunt");
        helper.succeed();
    }
}
```

Note on `BenderState s = EarthEquipmentTestSupport.bend(p, Element.EARTH, MasteryTier.MASTER)` above: `bend` calls `forceElement(EARTH)` (no-op for an earthbender: `forceElement` only clears learned abilities for `NONE`) and `setTier(MASTER)` — which would mask a missing tier promotion. Replace that line with a plain read so the tier assertion can fail:

```java
        BenderState s = com.avatarbending.core.BenderData.of(p).resolve().orElseThrow().state();
```

- [ ] **Step 6: Run and commit**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` then `... runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL; `All N required tests passed :)`, N = previous + 8.
Prove it can fail: (a) comment out `s.learn(SEISMIC_SENSE, ...)` in `reward` → `aStudentWhoWaitsAndFollowsBecomesAMaster` red; (b) in `EarthGateSetup` comment out the `addListener` call → `bendingFailsAndResetsTheTrial` red; (c) in `onBlockBreak` drop `event.setCanceled(true)` → `forcingAPassageIsRefusedAndFails` red; (d) remove the `|| BadgermoleTrial.isStudent(p)` condition → `theBadgermolesDoNotHuntTheirStudent` red. Restore, green. Report each.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add src/main/java/com/avatarbending/world/earth/BadgermoleTrialData.java \
        src/main/java/com/avatarbending/world/earth/BadgermoleTrial.java \
        src/main/java/com/avatarbending/world/earth/EarthGateSetup.java \
        src/main/java/com/avatarbending/block/earth/BadgermoleTrialControllerBlockEntity.java \
        src/main/java/com/avatarbending/block/earth/TremorPadBlock.java \
        src/main/java/com/avatarbending/entity/earth/BadgermoleEntity.java \
        src/main/java/com/avatarbending/gametest/earth/NeutralJingTrialGameTests.java \
        src/main/resources/assets/avatarbending/lang/en_us.json
git commit -F - <<'EOF'
feat(earth): the neutral-jing master trial - wait, listen, then copy the badgermoles

SavedData-backed per-player progress; attack, bending or forcing a passage fails and restamps
the maze; completion grants Master, seismic sense and earth armor, the Blind Bandit flag and the
coin-lesson purse (P-5).

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

### Task 13: Loot and the creative tabs

P-4: until the Dai Li and Earth Rumble NPCs exist, their kit (rock gloves, rock shoes, surveyors' chains, the belt) comes from Omashu palace and Earth Rumble loot. P-5: master scrolls are never looted (untouched here). This task appends 3D pools to Plan 3C's `data/avatarbending/loot_tables/chests/earth_*.json` and lists every 3D item in the vanilla creative tabs.

**Rulings baked into this task:**
- Ruling: tables are classified by file name — `town`, `academy` or `walled` → town pool (Novice settlement: commoner, soldier and Kyoshi Warrior kit); `omashu` or `palace` → Omashu pool (Dai Li kit, Royal Guard, officers, leaf green, large coins); `rumble`, `gaoling` or `marketplace` → Earth Rumble pool (belt, bracelet, purse as "prize money", hammers, Si Wong and Metal Clan pieces sold in the Gaoling market). An unmatched `earth_*` table stops the script: the implementer adds it to a category and ledgers the ruling — cost if wrong: loot tuning.
- Ruling: the appender is idempotent (skips a table that already has a pool containing that category's marker item) — cost if wrong: none.

**Files:**
- Create: `build_scripts/earth/append_equipment_loot.py`
- Modify (generated): Plan 3C's `src/main/resources/data/avatarbending/loot_tables/chests/earth_*.json` (one pool appended to each)
- Create: `src/main/java/com/avatarbending/world/earth/EarthCreativeTabs.java`
- Test: `src/test/java/com/avatarbending/core/earth/EarthLootPoolsTest.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthLootGameTests.java`

**Interfaces:**
- Consumes: every `EarthItems` field from Tasks 2-10; 3C's chest tables.
- Produces: `EarthCreativeTabs.onBuildTabs(BuildCreativeModeTabContentsEvent)`.

- [ ] **Step 1: The appender**

`build_scripts/earth/append_equipment_loot.py`:

```python
"""Append Plan 3D's equipment pools to Plan 3C's earth chest loot tables (rulings P-4, P-5).

    python build_scripts/earth/append_equipment_loot.py

Idempotent. Stops with an error listing any chests/earth_*.json it cannot classify.
"""
import glob
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CHESTS = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'loot_tables', 'chests')


def item(name, weight, lo=None, hi=None):
    e = {'type': 'minecraft:item', 'name': 'avatarbending:' + name, 'weight': weight}
    if lo is not None:
        e['functions'] = [{'function': 'minecraft:set_count',
                           'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


def empty(weight):
    return {'type': 'minecraft:empty', 'weight': weight}


def pool(entries):
    return {'rolls': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}, 'bonus_rolls': 0, 'entries': entries}


POOLS = {
    'town': ('avatarbending:pai_sho_rock_tile', pool([
        item('earth_kingdom_coin', 10, 2, 8), item('pai_sho_rock_tile', 3), item('conical_straw_hat', 4),
        item('earth_farmer_chestplate', 2), item('earth_farmer_leggings', 2), item('earth_farmer_boots', 2),
        item('kama', 3), item('earth_army_spear', 2), item('earth_army_axe', 2), item('war_hammer', 1),
        item('earth_army_bender_helmet', 1), item('earth_army_bender_chestplate', 1), item('earth_army_bender_leggings', 1),
        item('earth_army_nonbender_helmet', 1), item('earth_army_nonbender_chestplate', 1),
        item('earth_army_nonbender_leggings', 1), item('earth_army_nonbender_boots', 1),
        item('kyoshi_warrior_helmet', 1), item('kyoshi_warrior_chestplate', 1), item('metal_war_fan', 1),
        item('wrist_shield', 1), item('kyoshi_katana', 1), empty(25)])),
    'omashu': ('avatarbending:rock_gloves', pool([
        item('rock_gloves', 2), item('rock_shoes', 2), item('surveyors_chains', 3, 1, 2),
        item('dai_li_helmet', 1), item('dai_li_chestplate', 1), item('dai_li_leggings', 1),
        item('royal_earthbender_guard_helmet', 1), item('royal_earthbender_guard_chestplate', 1),
        item('royal_earthbender_guard_leggings', 1), item('large_earth_coin', 2),
        item('omashu_leaf_green_helmet', 2), item('omashu_leaf_green_chestplate', 2), item('omashu_leaf_green_leggings', 2),
        item('earth_officer_helmet', 1), item('earth_officer_chestplate', 1), item('earth_officer_leggings', 1),
        item('earth_officer_boots', 1), item('earth_kingdom_dadao', 2), item('earth_army_polearm', 2),
        item('hook_sword', 1), item('meteorite_ingot', 1), item('metal_cable_spool', 1),
        item('jennamite_crystal', 2, 2, 6), item('earth_kingdom_coin', 6, 3, 10), empty(20)])),
    'rumble': ('avatarbending:earth_rumble_belt', pool([
        item('earth_rumble_belt', 1), item('meteorite_bracelet', 1), item('coin_purse', 2),
        item('rock_gloves', 1), item('rock_shoes', 1), item('surveyors_chains', 1),
        item('war_hammer', 3), item('hammer_and_chain', 2), item('meteor_hammer', 2), item('meteorite_ingot', 2),
        item('ba_sing_se_mixed_helmet', 1), item('ba_sing_se_mixed_chestplate', 1), item('ba_sing_se_mixed_leggings', 1),
        item('si_wong_sandbender_helmet', 1), item('si_wong_sandbender_chestplate', 1),
        item('si_wong_sandbender_leggings', 1), item('si_wong_sandbender_boots', 1),
        item('metal_clan_helmet', 1), item('metal_clan_chestplate', 1), item('metal_clan_leggings', 1),
        item('metal_clan_boots', 1), item('metal_cable_spool', 1), item('pai_sho_rock_tile', 2),
        item('earth_kingdom_coin', 8, 4, 12), empty(20)])),
}

CATEGORY_WORDS = {'town': ('town', 'academy', 'walled'), 'omashu': ('omashu', 'palace'),
                  'rumble': ('rumble', 'gaoling', 'marketplace')}


def category(filename):
    name = filename.lower()
    for cat, words in CATEGORY_WORDS.items():
        if any(w in name for w in words):
            return cat
    return None


def has_marker(table, marker):
    return any(e.get('name') == marker for p in table.get('pools', []) for e in p.get('entries', []))


def main():
    files = sorted(glob.glob(os.path.join(CHESTS, 'earth_*.json')))
    if not files:
        sys.exit('no chests/earth_*.json found: Plan 3C creates them; run this after 3C')
    unmatched = [os.path.basename(f) for f in files if category(os.path.basename(f)) is None]
    if unmatched:
        sys.exit('cannot classify %s: add each to CATEGORY_WORDS and ledger the ruling' % ', '.join(unmatched))
    seen = set()
    for path in files:
        cat = category(os.path.basename(path))
        seen.add(cat)
        marker, new_pool = POOLS[cat]
        with open(path, encoding='utf-8') as fh:
            table = json.load(fh)
        if has_marker(table, marker):
            print('already has the 3D pool:', os.path.basename(path))
            continue
        table.setdefault('pools', []).append(new_pool)
        with open(path, 'w', encoding='utf-8', newline='\n') as fh:
            json.dump(table, fh, indent=2)
            fh.write('\n')
        print('appended the %s pool to %s' % (cat, os.path.basename(path)))
    missing = set(POOLS) - seen
    if missing:
        sys.exit('no earth chest table for: %s' % ', '.join(sorted(missing)))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/earth/append_equipment_loot.py`. Expected: one `appended ...` line per 3C table, all three categories seen. Run it a second time: every line says `already has the 3D pool`.

- [ ] **Step 2: Loot guard test (JUnit)**

`src/test/java/com/avatarbending/core/earth/EarthLootPoolsTest.java`:

```java
package com.avatarbending.core.earth;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** P-4 kit is lootable, P-5 master scrolls are not, and every looted 3D id has an item model. */
class EarthLootPoolsTest {
    private static final Path RES = Paths.get("src", "main", "resources");

    private static Set<String> lootedNames() throws IOException {
        Set<String> names = new HashSet<>();
        try (DirectoryStream<Path> dir = Files.newDirectoryStream(RES.resolve("data/avatarbending/loot_tables/chests"), "earth_*.json")) {
            for (Path p : dir) {
                JsonObject table = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement pool : table.getAsJsonArray("pools")) {
                    for (JsonElement e : pool.getAsJsonObject().getAsJsonArray("entries")) {
                        JsonObject entry = e.getAsJsonObject();
                        if (entry.has("name")) names.add(entry.get("name").getAsString());
                    }
                }
            }
        }
        return names;
    }

    @Test
    void daiLiKitAndTheBeltAreLootableUntilTheirNpcsExist() throws IOException {
        Set<String> names = lootedNames();
        for (String id : new String[]{"rock_gloves", "rock_shoes", "surveyors_chains", "earth_rumble_belt",
                "meteorite_bracelet", "coin_purse", "large_earth_coin", "war_hammer"}) {
            assertTrue(names.contains("avatarbending:" + id), id + " must be lootable (P-4)");
        }
    }

    @Test
    void masterScrollsAreNeverLooted() throws IOException {
        for (String name : lootedNames()) {
            assertFalse(name.matches("avatarbending:scroll_(seismic_sense|metalbending|earth_armor)"),
                    name + " is taught by the master only (P-5)");
        }
    }

    @Test
    void everyLootedEarthItemHasAnItemModel() throws IOException {
        for (String name : lootedNames()) {
            if (!name.startsWith("avatarbending:")) continue;
            Path model = RES.resolve("assets/avatarbending/models/item/" + name.substring("avatarbending:".length()) + ".json");
            assertTrue(Files.isRegularFile(model), name + " has no item model (typo or unregistered item?)");
        }
    }
}
```

- [ ] **Step 3: Creative tabs**

`src/main/java/com/avatarbending/world/earth/EarthCreativeTabs.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.EarthItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/** Lists Plan 3D's items in the vanilla creative tabs (mod bus). The trial apparatus is left out. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EarthCreativeTabs {
    private EarthCreativeTabs() {}

    private static List<RegistryObject<Item>> combat() {
        return List.of(
                EarthItems.EARTH_ARMY_BENDER_HELMET, EarthItems.EARTH_ARMY_BENDER_CHESTPLATE, EarthItems.EARTH_ARMY_BENDER_LEGGINGS,
                EarthItems.EARTH_ARMY_NONBENDER_HELMET, EarthItems.EARTH_ARMY_NONBENDER_CHESTPLATE,
                EarthItems.EARTH_ARMY_NONBENDER_LEGGINGS, EarthItems.EARTH_ARMY_NONBENDER_BOOTS,
                EarthItems.EARTH_OFFICER_HELMET, EarthItems.EARTH_OFFICER_CHESTPLATE, EarthItems.EARTH_OFFICER_LEGGINGS,
                EarthItems.EARTH_OFFICER_BOOTS,
                EarthItems.OMASHU_LEAF_GREEN_HELMET, EarthItems.OMASHU_LEAF_GREEN_CHESTPLATE, EarthItems.OMASHU_LEAF_GREEN_LEGGINGS,
                EarthItems.BA_SING_SE_MIXED_HELMET, EarthItems.BA_SING_SE_MIXED_CHESTPLATE, EarthItems.BA_SING_SE_MIXED_LEGGINGS,
                EarthItems.ROYAL_EARTHBENDER_GUARD_HELMET, EarthItems.ROYAL_EARTHBENDER_GUARD_CHESTPLATE,
                EarthItems.ROYAL_EARTHBENDER_GUARD_LEGGINGS,
                EarthItems.DAI_LI_HELMET, EarthItems.DAI_LI_CHESTPLATE, EarthItems.DAI_LI_LEGGINGS,
                EarthItems.KYOSHI_WARRIOR_HELMET, EarthItems.KYOSHI_WARRIOR_CHESTPLATE, EarthItems.KYOSHI_WARRIOR_LEGGINGS,
                EarthItems.KYOSHI_WARRIOR_BOOTS,
                EarthItems.SI_WONG_SANDBENDER_HELMET, EarthItems.SI_WONG_SANDBENDER_CHESTPLATE,
                EarthItems.SI_WONG_SANDBENDER_LEGGINGS, EarthItems.SI_WONG_SANDBENDER_BOOTS,
                EarthItems.CONICAL_STRAW_HAT, EarthItems.EARTH_FARMER_CHESTPLATE, EarthItems.EARTH_FARMER_LEGGINGS,
                EarthItems.EARTH_FARMER_BOOTS,
                EarthItems.METAL_CLAN_HELMET, EarthItems.METAL_CLAN_CHESTPLATE, EarthItems.METAL_CLAN_LEGGINGS,
                EarthItems.METAL_CLAN_BOOTS,
                EarthItems.WAR_HAMMER, EarthItems.HAMMER_AND_CHAIN, EarthItems.METEOR_HAMMER, EarthItems.EARTH_ARMY_AXE,
                EarthItems.EARTH_ARMY_SPEAR, EarthItems.EARTH_ARMY_POLEARM, EarthItems.EARTH_KINGDOM_DADAO,
                EarthItems.HOOK_SWORD, EarthItems.KYOSHI_KATANA, EarthItems.METAL_WAR_FAN, EarthItems.SURVEYORS_CHAINS,
                EarthItems.WRIST_SHIELD, EarthItems.LARGE_EARTH_COIN);
    }

    private static List<RegistryObject<Item>> tools() {
        return List.of(EarthItems.KAMA, EarthItems.METAL_CABLE_SPOOL, EarthItems.COIN_PURSE, EarthItems.METEORITE_BRACELET,
                EarthItems.ROCK_GLOVES, EarthItems.ROCK_SHOES, EarthItems.EARTH_RUMBLE_BELT);
    }

    private static List<RegistryObject<Item>> ingredients() {
        return List.of(EarthItems.EARTH_KINGDOM_COIN, EarthItems.METEORITE_INGOT, EarthItems.PAI_SHO_ROCK_TILE);
    }

    @SubscribeEvent
    public static void onBuildTabs(BuildCreativeModeTabContentsEvent event) {
        ResourceKey<CreativeModeTab> tab = event.getTabKey();
        List<RegistryObject<Item>> items =
                tab == CreativeModeTabs.COMBAT ? combat()
                : tab == CreativeModeTabs.TOOLS_AND_UTILITIES ? tools()
                : tab == CreativeModeTabs.INGREDIENTS ? ingredients()
                : tab == CreativeModeTabs.SPAWN_EGGS ? List.of(EarthItems.BADGERMOLE_SPAWN_EGG)
                : tab == CreativeModeTabs.NATURAL_BLOCKS ? List.of(EarthItems.JENNAMITE_CRYSTAL)
                : List.of();
        for (RegistryObject<Item> item : items) event.accept(item);
    }
}
```

- [ ] **Step 4: GameTest — the server loads every earth chest table**

`src/main/java/com/avatarbending/gametest/earth/EarthLootGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootDataManager;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthLootGameTests {
    private EarthLootGameTests() {}

    /** A table with an unknown item id or bad JSON fails to load and resolves to LootTable.EMPTY. */
    @GameTest(template = "empty")
    public static void everyEarthChestTableLoads(GameTestHelper helper) {
        LootDataManager loot = helper.getLevel().getServer().getLootData();
        int count = 0;
        for (ResourceLocation id : loot.getKeys(LootDataType.TABLE)) {
            if (!id.getNamespace().equals(AvatarBending.MODID) || !id.getPath().startsWith("chests/earth_")) continue;
            count++;
            helper.assertTrue(loot.getLootTable(id) != LootTable.EMPTY, id + " failed to load");
        }
        helper.assertTrue(count >= 3, "town, Omashu and Earth Rumble tables (found " + count + ")");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Run and commit**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain` then `... runGameTestServer --console=plain`
Expected: BUILD SUCCESSFUL (3 new JUnit tests); `All N required tests passed :)`, N = previous + 1.
Prove it can fail: change one appended entry to `avatarbending:rock_glovez` by hand → `everyLootedEarthItemHasAnItemModel` and `everyEarthChestTableLoads` red; restore. Report.

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add build_scripts/earth/append_equipment_loot.py \
        src/main/resources/data/avatarbending/loot_tables/chests \
        src/main/java/com/avatarbending/world/earth/EarthCreativeTabs.java \
        src/main/java/com/avatarbending/gametest/earth/EarthLootGameTests.java \
        src/test/java/com/avatarbending/core/earth/EarthLootPoolsTest.java
git commit -F - <<'EOF'
feat(earth): loot the Earth Kingdom kit in 3C's chests and list it in creative tabs

Dai Li kit, belt, bracelet and purse from Omashu and Earth Rumble loot (P-4); master scrolls
never looted (P-5).

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

### Task 14: The eight hero cues — generated once — and final verification

P-16 names the eight earth hero cues, each generated **once**: `earth_release`, `earthquake_thud`, `seismic_pulse`, `metal_groan_ping`, `earth_grind_loop`, `sand_hiss`, `badgermole_rumble`, `neutral_jing_gate`. Each already has a free placeholder (Task 1). The spec 8 palette directs the prompts: the low grind of stone on stone, a dry hard crack, a sub-bass thud felt more than heard with a long tail, gravel patter, a sustained grinding rumble, a dry hiss for sand, metal that groans then pings, and seismic sense as the quietest thing in the mod.

- Ruling (1E R10 precedent): the eight are generated without first judging the free versions in game — no GUI is available and P-16 pre-names exactly these eight — cost if wrong: up to eight generations on cues a composite could have covered.

**Files:**
- Create: `build_scripts/earth/generate_earth_sounds.py`
- Create (generated, once): `src/main/resources/assets/avatarbending/sounds/earth/{8 names}.ogg`
- Modify (regenerated): `src/main/resources/assets/avatarbending/sounds.json`
- Test: `src/test/java/com/avatarbending/core/earth/EarthHeroCueScriptTest.java`

**Interfaces:**
- Consumes: `EarthSoundNames.HERO`, `generate_earth_sounds_json.py`.
- Produces: 8 mono OGG Vorbis files; `earth.hero.*` events pointing at them.

- [ ] **Step 1: The generator, with its guards**

`build_scripts/earth/generate_earth_sounds.py`:

```python
"""Generate the eight Tier 3 hero cues for earthbending (ruling P-16) through the ElevenLabs
sound-generation API -- ONCE each. Pattern: the Hogwarts Magic mod's
build_scripts/generate_dementor_sounds.py (read the key, POST, MP3 -> mono OGG Vorbis with ffmpeg).

    python build_scripts/earth/generate_earth_sounds.py --dry-run   # show what would be generated; spends nothing
    python build_scripts/earth/generate_earth_sounds.py             # generate each cue whose .ogg does not exist

Hard guards (the user's ElevenLabs credits are limited):
  * exactly the eight P-16 cues; names cannot be passed on the command line (no re-takes, no variants);
  * a cue whose assets/avatarbending/sounds/earth/<name>.ogg exists is NEVER regenerated;
  * an MP3 already paid for by an interrupted run is converted, never bought again;
  * the key is read from C:\\Users\\alonl\\eleven_key.txt and never printed, logged or committed.
Afterwards run build_scripts/earth/generate_earth_sounds_json.py to point the hero events at the files.
"""
import json
import os
import subprocess
import sys
import urllib.error
import urllib.request

KEY_FILE = r"C:\Users\alonl\eleven_key.txt"
API = "https://api.elevenlabs.io/v1/sound-generation"

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "sounds", "earth")
TMP_DIR = os.path.join(os.environ.get("TEMP", "."), "earth_sfx")

# name -> (prompt, seconds, prompt_influence)
SOUNDS = {
    "earth_release": (
        "A heavy, decisive release of rock: a short low grind of stone on stone that snaps into a dry, "
        "hard crack and a deep thump as a boulder is launched. Dense and weighty, no metallic ring. "
        "No music, no voice.",
        1.5,
        0.6,
    ),
    "earthquake_thud": (
        "A single enormous sub-bass impact, felt more than heard, like a giant heel slamming into bedrock, "
        "followed by a long low rumbling tail and faint gravel patter settling. No music, no voice.",
        4.0,
        0.6,
    ),
    "seismic_pulse": (
        "The quietest possible sound: one soft, low, round pulse, like a heartbeat heard through the ground "
        "with an ear pressed to stone, with a faint hollow resonance. Intimate and almost subliminal. "
        "No music, no voice.",
        2.0,
        0.5,
    ),
    "metal_groan_ping": (
        "Stressed metal: a slow structural groan and creak of thick iron being squeezed, tension building, "
        "then releasing into a single bright tensile ping that rings briefly. No music, no voice.",
        3.0,
        0.55,
    ),
    "earth_grind_loop": (
        "A sustained grinding rumble of earth and stone sliding over stone, steady and continuous with no "
        "accent at the start or end so it can loop seamlessly, low and heavy with small debris. "
        "No music, no voice.",
        4.0,
        0.5,
    ),
    "sand_hiss": (
        "A dry, airy hiss of fine sand whirling and pouring, grains streaming like wind-driven desert sand, "
        "soft and continuous, lighter and brighter than rock. No music, no voice.",
        3.0,
        0.55,
    ),
    "badgermole_rumble": (
        "A huge blind burrowing animal's low contented rumble: a deep chest vibration and throaty snuffling "
        "from something the size of a bear, calm rather than aggressive, with earthy sniffing. "
        "No music, no voice, no words.",
        3.0,
        0.55,
    ),
    "neutral_jing_gate": (
        "A reverent earthen moment of arrival: a very deep, slow swelling rumble rising from underground, "
        "resolving into a single warm hollow resonance like a great stone settling perfectly into place, "
        "then stillness. Ancient and calm. No music, no voice, no words.",
        4.0,
        0.5,
    ),
}


def read_key():
    with open(KEY_FILE, encoding="utf-8") as fh:
        return fh.read().strip()


def generate(key, name, prompt, seconds, influence, mp3):
    payload = {"text": prompt, "duration_seconds": seconds, "prompt_influence": influence}
    req = urllib.request.Request(API, data=json.dumps(payload).encode("utf-8"),
                                 headers={"xi-api-key": key, "Content-Type": "application/json"},
                                 method="POST")
    try:
        with urllib.request.urlopen(req, timeout=180) as resp:
            data = resp.read()
    except urllib.error.HTTPError as e:
        sys.exit("ElevenLabs refused %s: HTTP %d (nothing written; do not loop on this)" % (name, e.code))
    with open(mp3, "wb") as fh:
        fh.write(data)


def to_ogg(mp3, name):
    ogg = os.path.join(OUT_DIR, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-c:a", "libvorbis", "-q:a", "5", ogg],
                   check=True, capture_output=True)
    return ogg


def main():
    args = sys.argv[1:]
    dry = args == ["--dry-run"]
    if args and not dry:
        sys.exit("usage: generate_earth_sounds.py [--dry-run]   (each hero cue is generated once; no re-takes)")
    if len(SOUNDS) != 8:
        sys.exit("P-16 allows exactly eight earth hero cues")
    os.makedirs(OUT_DIR, exist_ok=True)
    os.makedirs(TMP_DIR, exist_ok=True)
    todo = []
    for name in SOUNDS:
        if os.path.exists(os.path.join(OUT_DIR, name + ".ogg")):
            print("exists, never regenerated:", name)
        else:
            todo.append(name)
    if not todo:
        print("nothing to generate")
        return
    if dry:
        print("would generate:", ", ".join(todo))
        return
    key = read_key()
    for name in todo:
        prompt, seconds, influence = SOUNDS[name]
        mp3 = os.path.join(TMP_DIR, name + ".mp3")
        if os.path.exists(mp3) and os.path.getsize(mp3) > 0:
            print("reusing the already-paid mp3 for", name)
        else:
            print("generating", name, "...")
            generate(key, name, prompt, seconds, influence, mp3)
        ogg = to_ogg(mp3, name)
        print("  wrote %s (%d bytes)" % (ogg, os.path.getsize(ogg)))


if __name__ == "__main__":
    main()
```

- [ ] **Step 2: A test that keeps the script and the ruling in step (JUnit)**

`src/test/java/com/avatarbending/core/earth/EarthHeroCueScriptTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class EarthHeroCueScriptTest {
    @Test
    void theGeneratorNamesExactlyTheEightP16CuesAndGuardsReruns() throws IOException {
        String script = Files.readString(Paths.get("build_scripts", "earth", "generate_earth_sounds.py"), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("(?m)^    \"([a-z_]+)\": \\($").matcher(script);
        List<String> names = new ArrayList<>();
        while (m.find()) names.add(m.group(1));
        assertEquals(EarthSoundNames.HERO, names, "the script's cues are P-16's, in order");
        assertTrue(script.contains("never regenerated"), "the existing-file guard is present");
        assertFalse(script.contains("print(key"), "the key is never printed");
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "com.avatarbending.core.earth.EarthHeroCueScriptTest" --console=plain` → PASS.
Prove it can fail: rename `"sand_hiss"` in the script to `"sand_hush"` → red; restore → green. Report.

- [ ] **Step 3: Generate, once**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
python build_scripts/earth/generate_earth_sounds.py --dry-run
```
Expected: `would generate: earth_release, earthquake_thud, seismic_pulse, metal_groan_ping, earth_grind_loop, sand_hiss, badgermole_rumble, neutral_jing_gate`.

```bash
python build_scripts/earth/generate_earth_sounds.py
```
Expected: eight `wrote ...\earth\<name>.ogg (N bytes)` lines. Run it **once**. If it stops on an HTTP error, do not retry in a loop: report the status code; a second run later generates only what is missing and reuses any paid MP3. Do not play-and-regenerate for taste.

Check the files are mono Vorbis:

```bash
for f in src/main/resources/assets/avatarbending/sounds/earth/*.ogg; do ffprobe -v error -select_streams a:0 -show_entries stream=codec_name,channels -of csv=p=0 "$f"; done
```
Expected: eight lines `vorbis,1`.

- [ ] **Step 4: Point the hero events at the files**

Run: `python build_scripts/earth/generate_earth_sounds_json.py`
Expected: `wrote 93 earth sound events (8 hero cues on generated audio)`. `git diff src/main/resources/assets/avatarbending/sounds.json` shows exactly eight entries changed from `"type": "event"` placeholders to `{"name": "avatarbending:earth/<name>", "stream": false}`.

- [ ] **Step 5: Final verification of the whole plan**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew build --console=plain
python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain
```
Expected: BUILD SUCCESSFUL, every unit test green including `ClientBoundaryTest` (core/earth imports nothing from Minecraft) and `EarthSoundsJsonTest.eventReferencesAreVanillaOrAnEarthHeroCue` (now checking the eight files exist); `All N required tests passed :)` with this plan's 55 GameTests included. Grep the GameTest server log for `avatarbending` together with `ERROR` or `Exception` and account for every hit in the report.

- [ ] **Step 6: Commit**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
git add build_scripts/earth/generate_earth_sounds.py \
        src/test/java/com/avatarbending/core/earth/EarthHeroCueScriptTest.java \
        src/main/resources/assets/avatarbending/sounds/earth \
        src/main/resources/assets/avatarbending/sounds.json
git commit -F - <<'EOF'
feat(earth): generate the eight earth hero cues once (P-16)

earth_release, earthquake_thud, seismic_pulse, metal_groan_ping, earth_grind_loop, sand_hiss,
badgermole_rumble, neutral_jing_gate - mono OGG Vorbis; the generator refuses to regenerate.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
EOF
```

---

## Deviations

Every gameplay or content departure from the earth spec made by this plan, labelled. Numbers are tuning.

1. **Deviation — sculpted silhouettes (Task 2).** The conical pointed helmet, the Dai Li summer-hat brim, the Kyoshi headdress and the sandbender goggles are flat textures on the vanilla humanoid armor model (1E Task 9 precedent). The sculpted 3D models are a follow-up.
2. **Deviation — no boots for the bender-style sets (Task 2).** Earth Army bender, Omashu, Ba Sing Se, Royal Guard and Dai Li sets have no boots piece: canon puts bending troops barefoot (the bare-feet passive), and Dai Li footwear is Plan 3B's rock-shoes technique.
3. **Deviation — Metal Clan set is anachronistic (Task 2).** Spec 5 flags it as post-war (Zaofu era); it ships with that label in its javadoc and lang.
4. **Deviation — officer aura, farmer disguise and Dai Li stealth do nothing yet (Task 3).** They need Earth Kingdom NPCs (P-4, master-spec Phase 5). The armor pieces exist and the rules are in `EarthEquipmentRules`, but no listener applies them.
5. **Deviation — dual war hammers (Task 4).** One `war_hammer` item, carried in pairs. Vanilla has no off-hand attack, so there is no dual-wield mechanic.
6. **Deviation — hook-sword "double reach" (Task 4).** Holding a hook sword in each hand adds +1.5 blocks of `forge:entity_reach` (one sword length of about 1.5 blocks, doubled), not a literal hook-and-swing move.
7. **Deviation — the Earth Rumble belt is a trophy (Task 6).** No cosmetic slot exists and Curios is not a dependency. It cannot be worn.
8. **Deviation — metalbending eligibility (Task 6, P-6).** Every MASTER earthbender who has not learned metalbending is "latent", with no 1-in-100 roll. Metalbending is therefore commoner than in canon.
9. **Deviation — the large coin's emblem (Task 7).** The coin entity reads as patinated bronze with no centred emblem, because box UVs on a stepped disc cannot carry one. The item icon shows the square hole.
10. **Deviation — the large coin's hitbox (Task 7, P-9).** The hitbox is axis-aligned and snapped to the nearest 90°, so coins at 45° are impossible. Driving runs on the server only, with no client prediction.
11. **Deviation — the badgermole (Task 8, P-7).** It is blind (no sight targeting) and finds players by footstep vibration. It is not a rideable mount, does no path paving and never spawns naturally (the cavern keeps two alive). Music pacifies it for 5 minutes.
12. **Deviation — the neutral-jing trial's tremor pads (Tasks 9, 12).** Beat 3 is five of eight pads in a ring in the fixed central chamber. The maze reconfigures but the chamber does not, so the pads live there.
13. **Deviation — trial timing (Task 9).** "Several minutes" of waiting becomes 3600 consecutive still ticks (3 min) in the chamber plus a full Jing meter at the end. Moving restarts the wait silently and does not fail the trial. Failing gives a 200-tick cooldown.
14. **Deviation — the coin lesson needs no NPC (Task 10).** The coin purse stands in for the master's lesson kit. The badgermole trial gives one, and it is also looted. P-4 has no human master NPC.
15. **Deviation — the cavern shaft on steep terrain (Task 11).** The shaft mouth is projected from the surface height at the piece's centre, so on steep slopes it can be buried or overhang by a few blocks.
16. **Deviation — "torches are extinguished at the threshold" (Task 11).** While anyone is inside the dark zone, once a second the controller puts out every light in it (`LIT` set false, or the light block removed with no drop), and strips night vision from players in the zone.
17. **Deviation — the maze is "authored" by fixed seeds (Task 11, P-8).** Three seeded depth-first carves (seeds 11 / 23 / 37) plus six extra loops, identical on every run.
18. **Deviation — hero cues are generated before anyone hears the free versions (Task 14, 1E R10).** No GUI is available and P-16 already names exactly these eight cues.

## Deferred

| What | Why | Owner |
|---|---|---|
| Sculpted armor models (pointed helmet, Dai Li brim, Kyoshi headdress, sandbender goggles) | need custom `HumanoidModel` layers; the flat pass is complete | follow-up after Phase 3 |
| Officer aura, farmer disguise, Dai Li stealth effects | need EK NPCs (P-4) | master-spec Phase 5 |
| Badgermole mount and path paving | spec 9 open item 2: the gate only needs the animals to exist (P-7) | Phase 5 |
| Human master NPC handing out the coin lesson | P-4 | Phase 5 |
| Blind Bandit (Praying Mantis) animation set keyed off `EarthPersistentFlags.blindBandit` | needs Plan 1C's clip format (P-3) | follow-up after 1C |
| Wearable Earth Rumble belt | no cosmetic slot, no Curios | later, if a slot system lands |
| Off-hand war-hammer swing | vanilla has no off-hand attack | later |
| Lavabending sound cues | lavabending is deferred (P-2) | Phase 5 |
| Armor stands wearing the conical straw hat at 3C's `HAT_PEGS` (3C cross-plan request 3) | no task in this plan does it; it needs 3C's town generator and a re-render | see Cross-plan requests item 6 — a small follow-up task after Task 13 |
| A GameTest that hears a Tier 2 layer (`EarthSounds.play` firing several sounds) | sounds cannot be heard in a headless server; the layers table is checked by JUnit and every layer event is checked as registered by GameTest | declared |
| Re-judging the free placeholders in game before generating hero cues | no GUI (rules) | declared (Deviation 18) |

## Cross-plan requests

No renames of interfaces.md names. Additions and confirmations:

1. **To Plan 3B (abilities): the real 3D names.** 3B's "Engine assumptions" rows E1-E5 were written before this plan's names were fixed. Use these (3B's text has been aligned to them in this commit):
   - `registry.EarthEntities.ENTITIES` (the `DeferredRegister<EntityType<?>>`; not `ENTITY_TYPES`).
   - `world.earth.EarthArmorEffects.immuneToDustBlind(Player)`. The package is `world.earth`, not `item.earth`, and it takes a `Player`, so a mob is never immune.
   - `world.earth.SurveyorsChains.inhibited(ServerPlayer)` and `SurveyorsChains.bind(ServerPlayer)` (`INHIBIT_TICKS = 100`). There is no `inhibit(LivingEntity, int)`.
   - `EarthItems.WAR_HAMMER`, `METAL_CABLE_SPOOL`, `METEORITE_INGOT`, `SI_WONG_SANDBENDER_HELMET` (the Si Wong head wrap is the sandbender set's helmet; there is no `SI_WONG_HEADWRAP`).
   - Sounds: play every earth cue through `EarthSounds.play(...)` (or `EarthSounds.get(name)` + `play`) so the Tier 2 layers in `EarthSoundLayers` fire. A bare `level.playSound` of the event plays only the `sounds.json` primary (CONTROLLER_RULES "Sound layering is done in CODE"). Extra cue names available to 3B: `earth.metalbending.cable_zip`, `earth.metalbending.cable_crack`, `earth.seismic_sense.ping`.
2. **To Plan 3B:** the badgermole trial fails the student on any `EarthCastBus` event (3A's bus). 3B's cast hook must keep firing `EarthCastBus.fire` after every successful earth cast (3B Task 5 does).
3. **To Plan 3B:** `BenderState.learn` is all this plan needs to teach `seismic_sense`, `earth_armor` (trial, P-5) and `metalbending` (coin lesson). 3B must keep those three family ids exactly as interfaces.md fixes them; its `EarthRosterTest` (3B Task 20) guards them.
4. **To Plan 3A (information):** the trial counts its own still ticks (Task 9 model) and reads `JingMeter.full()` at the end of the wait. It does not need `JingMeter.fullTicks()`, which stays available. The Blind Bandit flag uses `EarthPersistentFlags.setBlindBandit/blindBandit`; trial progress lives in this plan's own `BadgermoleTrialData`, not in `EarthPersistentFlags.setFlag`.
5. **To Plan 3C:** this plan appends to 3C's `EarthItems.java` and `EarthBlocks.java` and never recreates them. Task 11 uses 3C's `build_scripts/earth/earth_nbt.py` (`write_nbt`, `build_template`, `tex`; confirmed present in 3C Task 1's listing). Task 13 appends equipment pools to 3C's `data/avatarbending/loot_tables/chests/earth_*.json` (PLURAL `loot_tables/`, the 1.20.1 name) and never touches the scroll pools. This answers 3C's request 2.
6. **3C's request 3 (straw hats on pegs) is accepted but not yet scheduled.** Ruling: it runs as a follow-up step after Task 13. Add one `earth_nbt.entity(x + 0.5, y, z + 0.5, 'minecraft:armor_stand', {...})` per `generate_walled_town.HAT_PEGS` entry, with `ArmorItems` holding `avatarbending:conical_straw_hat` in the head slot. Then regenerate `data/avatarbending/structures/earth/walled_town.nbt` (PLURAL `structures/`), run 3C Task 6's textured `--cut z` render, and look at the render before committing. Why: the hat item only exists after this plan's Task 2, and the town generator is 3C's file. Cost if wrong: the town ships without hats until the step runs.

## API verification

Re-checked on 2026-10-02 against `javap` on `forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (minecraft_user_repo) and `geckolib-forge-1.20.1-4.8.4_mapped_official_1.20.1.jar`, plus the class lists of the fmlcore, fmlloader and javafmllanguage 47.4.23 jars and eventbus 6.0.5. Every one of the 150 distinct `net.minecraft.*` / `net.minecraftforge.*` / `software.bernie.*` / `com.mojang.*` classes imported in this plan's code resolves to a class in those jars (`Dist` in fmlloader, `Mod` in javafmllanguage, `GameProfile` in authlib). The members below are the ones the design depends on. Names already used on this branch (GameTest scaffolding, `DeferredRegister`, `RegistryObject`, `BenderData.of`, `Commands`) are not repeated.

| API / fact | Where verified | Verdict |
|---|---|---|
| `WeighedSoundEvents.getSound(RandomSource)` picks one weighted entry, so `sounds.json` lists never layer | javap; Task 1 rationale | ✅ (layering stays in `EarthSounds.play`) |
| `SoundEvent.createVariableRangeEvent(ResourceLocation)`; `ForgeRegistries.SOUND_EVENTS.getValue` | javap | ✅ |
| `ArmorMaterial` methods `getDurabilityForType`, `getDefenseForType`, `getEnchantmentValue`, `getEquipSound`, `getRepairIngredient`, `getName`, `getToughness`, `getKnockbackResistance`; `ArmorItem.Type.HELMET/CHESTPLATE/LEGGINGS/BOOTS` | javap | ✅ |
| Armor texture path `textures/models/armor/<name>_layer_1/_2.png` (layer_2 = leggings) | `ForgeHooksClient.getArmorTexture` hook present in the 47.4.23 sources (L264); the `_layer_N` naming is vanilla `HumanoidArmorLayer` (planner's check, carried forward) | ✅ |
| `ForgeMod.ENTITY_REACH`, `ForgeMod.BLOCK_REACH` | javap `ForgeMod` | ✅ |
| `AttributeInstance.addTransientModifier`, `removeModifier(UUID)`, `getModifier(UUID)`; `Attributes.ARMOR/ATTACK_SPEED/KNOCKBACK_RESISTANCE/MOVEMENT_SPEED` | javap | ✅ |
| `SwordItem(Tier, int, float, Properties)`, `HoeItem(Tier, int, float, Properties)` | javap | ✅ |
| `LivingHurtEvent(LivingEntity, DamageSource, float)` + `getAmount/setAmount/getSource`; `LivingAttackEvent.getSource/getAmount` | javap | ✅ |
| `DamageSources.inFire()/onFire()/lava()/generic()`; `DamageTypeTags.IS_FIRE/IS_PROJECTILE` | javap | ✅ |
| `Projectile.onHitEntity/onHitBlock/shootFromRotation`; `ThrowableItemProjectile.getDefaultItem` | javap | ✅ |
| `Entity.canBeCollidedWith`, `isPickable`, `getControllingPassenger`, `positionRider` (large coin) | javap | ✅ |
| `VanillaGameEvent.getVanillaEvent/getEventPosition/getCause/getLevel`; `GameEvent.NOTE_BLOCK_PLAY/JUKEBOX_PLAY/INSTRUMENT_PLAY` | javap | ✅ |
| `JukeboxBlock.HAS_RECORD`; `BlockStateProperties.LIT` | javap | ✅ |
| `Goal.canUse/canContinueToUse/start/stop/tick`; `LivingEntity.createLivingAttributes`; `EntityAttributeCreationEvent.put` | javap | ✅ |
| GeckoLib 4.8.4: `GeoEntity` (inherits `getAnimatableInstanceCache`, `registerControllers` from `core.animatable.GeoAnimatable`), `GeckoLibUtil.createInstanceCache`, `GeoEntityRenderer(Context, GeoModel)`, `DefaultedEntityGeoModel(ResourceLocation…)` | javap geckolib jar | ✅ |
| `ForgeSpawnEggItem(Supplier, int, int, Properties)` | javap | ✅ |
| `MobEffects.NIGHT_VISION/DARKNESS/BLINDNESS/MOVEMENT_SLOWDOWN` | javap | ✅ |
| `BlockEvent.BreakEvent(Level, BlockPos, BlockState, Player)`; `BlockEvent.EntityPlaceEvent.getEntity` (trial "force a passage") | javap | ✅ |
| `DimensionDataStorage.computeIfAbsent(Function, Supplier, String)`; no `SavedData.Factory` in 1.20.1 | javap; CONTROLLER_RULES known fact | ✅ |
| `Container.countItem(Item)` (inherited by `Inventory`); `Inventory.getContainerSize/getItem/removeItem`; `ItemHandlerHelper.giveItemToPlayer(Player, ItemStack)` | javap | ✅ |
| `BuildCreativeModeTabContentsEvent.getTabKey/accept`; `CreativeModeTabs.COMBAT/TOOLS_AND_UTILITIES/INGREDIENTS/SPAWN_EGGS/FUNCTIONAL_BLOCKS` | javap | ✅ |
| `EntityRenderersEvent.RegisterRenderers.registerEntityRenderer`, `RegisterLayerDefinitions.registerLayerDefinition` | javap | ✅ |
| Loot lookup in GameTests: `MinecraftServer.getLootData().getLootTable(ResourceLocation)` is the default method on `LootDataResolver` (not declared on `LootDataManager` itself) | 3C API table; javap shows it absent on `LootDataManager`, so it is inherited | ✅ via the interface |
| Worldgen registry folders are singular in 1.20.1 (`worldgen/structure`, `worldgen/structure_set`, `worldgen/template_pool`); templates are `structures/` and loot tables `loot_tables/` (PLURAL) | CONTROLLER_RULES (verified in `StructureTemplateManager`); vanilla `data/minecraft/worldgen/structure/*.json` in client-extra.jar | ✅ (this plan uses exactly these) |
| `BenderState.learn(id, Element, MasteryTier)` never consults `AbilityRegistry` | read `core/BenderState.java` on this branch | ✅ (planner) |

## Self-Review

**1. Spec coverage.** Earth spec 5 (armor): ten sets as 11 materials and 39 pieces with textures (Task 2), plus the set effects: raised helmet vs fire, Kyoshi counter, sandbender dust immunity (Task 3). Earth spec 6 (items): melee weapons with real reach (Task 4); war fans, surveyors' chains, wrist shields with the formation (Task 5); coins, cable spool, meteorite bracelet/ingot/lockpick, jennamite, Dai Li kit, belt (Task 6); the large earth coin with all four uses (Task 7, P-9). Earth spec 7: the badgermole and music pacification (Task 8, P-7). Earth spec 3 master gate: the neutral-jing trial model (Task 9), the coin lesson (Task 10, P-6), the cavern with its labyrinth, darkness and layout swaps (Task 11, P-8), and the trial service with its reward (Task 12, P-5). Loot and creative tabs (Task 13, P-4, P-5). Earth spec 8 sound: 93 events with Tier 1 primaries in `sounds.json` and Tier 2 layers in code (Task 1), and the eight hero cues each generated once (Task 14, P-16). Not covered, and declared: NPC-dependent effects, the mount, sculpted models, straw hats on pegs (Deferred).

**2. Rules re-check (2026-10-02).** Templates go to `data/avatarbending/structures/earth/` and loot to `data/avatarbending/loot_tables/` (PLURAL). The worldgen JSON uses the 1.20.1 singular registry folders, which is correct. Sound layering is done in code (`EarthSounds.play` + `EarthSoundLayers`). `sounds.json` lists are used only for single retuned entries and hero files, and `EarthSoundsJsonTest` forbids vanilla layers on hero cues. No `sounds.json` composite is relied on for layering.

**3. Placeholder scan.** Every step has complete code or an exact command. No TBD/TODO. The eight hero sounds have free placeholders until Task 14, and that is intended (P-16), not a gap.

**4. Type consistency.** `EarthSoundNames` feeds `EarthSounds`, the generator and the JSON test. `EarthEquipmentRules` constants are shared by the effect listeners and their GameTests. `NeutralJingTrialModel` beats and constants are used unchanged by `BadgermoleTrial`. `BadgermoleCavernGeometry` is mirrored at the top of `generate_badgermole_cavern.py` with a "change both together" banner. Family ids taught by Tasks 10 and 12 are interfaces.md's.

**5. Count fix.** Task 14 Step 5 said "57 GameTests". The plan text has 55 `@GameTest` methods (Tasks 1-13: 3+3+4+3+4+7+5+7+0+4+6+8+1). Task 14's expectation now reads 55.

**6. Test failure proofs.** Every task names a break-it step for its guarding tests. The hero-cue script test is proved by renaming a cue (Task 14 Step 2).
