# Plan A Task 1 report — Water registries, creative tab, WaterConfig, D8-D12

Status: DONE_WITH_CONCERNS (concern is process-only: master drift, see below)
Commit: `b4ebd98` feat(water): add Water registries, creative tab, server config and deviations D8-D12
Base: `fe4cbcf`, branch `phase-2-water`.

## What was built (verbatim from the brief)
- D8-D12 rows appended directly after the `| **D7** |` row of section 2.4 in
  `docs/superpowers/specs/2026-09-17-water-tribes-design.md` (blank line after the table kept).
- Empty DeferredRegisters: `WaterBlocks.BLOCKS`, `WaterBlockEntities.BLOCK_ENTITIES`, `WaterItems.ITEMS`,
  `WaterEntities.ENTITIES`, `WaterSounds.SOUNDS`.
- `WaterCreativeTab.TABS` + `WATER_TRIBES` (`avatarbending:water_tribes`, water-bucket icon, lists every
  `WaterItems.ITEMS` entry automatically).
- `WaterRegistries.register(IEventBus)` — registers all six and logs entry counts.
- `WaterConfig` — SERVER config, file `avatarbending-water-server.toml`; `bloodbending.enabled` (true),
  `lunar.eclipse_period_full_moons` (8, 1..64), `world.max_water_edits_per_cast` (64, 1..4096); `register()`;
  load logger; safe readers `bloodbendingEnabled()`, `eclipsePeriod()`, `maxWaterEditsPerCast()`.
- `AvatarBending` constructor: exactly two lines appended after `VfxConfig.register();`.
- `en_us.json`: `itemGroup.avatarbending.water_tribes` = "Water Tribes" inserted before `}` (JSON validated).
- GameTest `gametest/water/WaterFoundationGameTests.waterRegistriesAndConfigLoad`.

## TDD evidence
- RED (Step 3): `heavy.py P2 -- bash ./gradlew compileJava` with only the test present →
  `WaterFoundationGameTests.java:4: error: package com.avatarbending.config does not exist` … `BUILD FAILED`.
- GREEN build (Step 10): `./gradlew build` → `BUILD SUCCESSFUL`; unit tests 91 run, 0 failures/errors
  (counted from build/test-results/test/*.xml), `ClientBoundaryTest` included and passing.
- GREEN GameTests (Step 11): `./gradlew runGameTestServer` exit 0, `All 16 required tests passed :)`.
  `run/logs/latest.log`:
  - line 21: `Water registries registered: blocks=0, block_entities=0, items=0, entities=0, sounds=0, tabs=1`
  - line 67: `Water config loaded: bloodbending.enabled=true, lunar.eclipse_period_full_moons=8, world.max_water_edits_per_cast=64`

## Break-to-red evidence
1. Commented out `com.avatarbending.registry.WaterRegistries.register(modBus);` in `AvatarBending`, ran
   `runGameTestServer` → exit 1:
   `[LogTestReporter]: waterregistriesandconfigload failed! the avatarbending:water_tribes creative tab must be registered (WaterRegistries.register must run from the mod constructor)`.
   Restored.
2. (Extra) Commented out `com.avatarbending.config.WaterConfig.register();`, ran `runGameTestServer` → exit 1:
   `waterregistriesandconfigload failed! the Water SERVER config (avatarbending-water-server.toml) must be loaded by the time a server runs tests`
   / `1 required tests failed :(`. Restored.
3. After restore: `runGameTestServer` exit 0, `All 16 required tests passed :)`. `git diff` of `AvatarBending.java`
   vs. the committed version is the intended +2 lines only.

## Files
- `docs/superpowers/specs/2026-09-17-water-tribes-design.md` (modified)
- `src/main/java/com/avatarbending/registry/{WaterBlocks,WaterBlockEntities,WaterItems,WaterEntities,WaterSounds,WaterCreativeTab,WaterRegistries}.java` (new)
- `src/main/java/com/avatarbending/config/WaterConfig.java` (new)
- `src/main/java/com/avatarbending/AvatarBending.java` (+2 lines)
- `src/main/resources/assets/avatarbending/lang/en_us.json` (+1 key)
- `src/main/java/com/avatarbending/gametest/water/WaterFoundationGameTests.java` (new)

## Deviations from the plan text
None. All code compiled and ran against Forge 47.4.23 as written (`ConfigValue.getDefault()`,
`ModConfig.getFileName()`, `registerConfig(Type, IConfigSpec, String)` all resolved).

## Concerns
- **Master has moved**: `git log fe4cbcf..master` shows `d40cbef fix(client): keep the radial wheel open while R is held`
  (the known radial-wheel hotfix). CONTROLLER_RULES says to merge master before final review, but common-rules
  rule 6 forbids implementers from merging, so I did NOT merge. Controller should `git merge master` into
  `phase-2-water` (the hotfix touches `client/KeyBinds.java`, `client/RadialScreen.java`, adds
  `primitive/WheelInput`; no overlap with this task's files) and re-run tests.
- New files were written with LF endings; git warns they will be normalised to CRLF (autocrlf). Harmless.
- Untracked `docs/superpowers/plans/2026-09-18-phase-2-water-d-abilities.md` was present before I started;
  not mine, left untouched and uncommitted.
