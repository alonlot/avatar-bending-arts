# Plan A Tasks 8-10 report

Status: DONE (all three tasks committed). A controller STOP message came in during Task 10's
break-to-red step. See "Where I stopped" at the end.

Base: 3f47d9a. Commits:
- 4badb76 feat(water): persist WaterProfile under PlayerPersisted so it survives death (Task 8)
- 52b289e feat(water): add bounded, cached WaterSourceScanner with GameTests (Task 9)
- aa51890 feat(water): add WaterChiSampler (wired into BenderCapability by Plan D) (Task 10)

Deviations from plan text: **none**. Every file is the brief's code taken byte-for-byte, extracted
programmatically from the brief. It compiled against 1.20.1 / Forge 47.4.23 unchanged:
`ServerPlayer.serverLevel()`, `Level.canSeeSky`, `Biome.getPrecipitationAt(BlockPos)`,
`Tags.Biomes.IS_COLD/IS_HOT/IS_DRY`, `DimensionType.ultraWarm()/hasFixedTime()`,
`new Connection(PacketFlow)`, the `ServerPlayer(MinecraftServer, ServerLevel, GameProfile)` constructor
and `restoreFrom`. `core/BenderCapability.java` was not touched. Task 5-7 files were not modified.

All Gradle commands went through `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew ... --console=plain`.
I read the GameTest results from the gradle output and from `run/logs/latest.log`.

## Task 8: WaterProfiles + WaterTestPlayers
Files: `src/main/java/com/avatarbending/core/water/WaterProfiles.java`,
`src/main/java/com/avatarbending/gametest/water/WaterTestPlayers.java`,
`src/main/java/com/avatarbending/gametest/water/WaterProfilesGameTests.java`.
- RED (compile): `compileJava` failed with 8 `cannot find symbol` errors, all in WaterProfilesGameTests (WaterProfiles). The helper compiled cleanly.
- GREEN: `build` BUILD SUCCESSFUL (unit 193 tests, 0 failures/errors). `runGameTestServer`: `All 18 required tests passed :)`.
- Break-to-red: stored at the root of Forge data instead of under `PlayerPersisted` (the save body became `player.getPersistentData().put(KEY, toTag(profile));`, and `get` read `player.getPersistentData()`). Result: `2 required tests failed :(`:
  - `waterprofilesurvivesdeathclone failed! the water profile must survive a death clone, expected WaterProfile{... bloodbender=true ...} got WaterProfile{... bloodbender=false ...}`
  - `waterprofileiswrittenintosavedplayerdata failed!` (expected too, because it reads the PlayerPersisted path).
  After restoring: `All 18 required tests passed :)`.

## Task 9: WaterSourceScanner
Files: `src/main/java/com/avatarbending/core/water/WaterSourceScanner.java`,
`src/main/java/com/avatarbending/gametest/water/WaterSourceGameTests.java`.
- RED (compile): `cannot find symbol` for WaterSourceScanner in WaterSourceGameTests.
- GREEN: `build` BUILD SUCCESSFUL. `runGameTestServer`: `All 21 required tests passed :)`.
- Break 1: deleted the `fluid.is(FluidTags.WATER)` block in `classify`. Result: `standinginwaterreportswatersource failed! a player standing in a water source must get WATER_SOURCE, got [CONDENSATION]` (1 failed).
- Break 2: changed `!level.dimensionType().ultraWarm()` to `level.dimensionType().ultraWarm()`. Result: `drygroundleavesonlycondensation failed! dry overworld ground must report only CONDENSATION, got []` (1 failed).
- Restored both breaks: `All 21 required tests passed :)`.

## Task 10: WaterChiSampler
Files: `src/main/java/com/avatarbending/core/water/WaterChiSampler.java`, plus the modified
`WaterSourceGameTests.java` (3 imports and 2 methods placed after `dryGroundLeavesOnlyCondensation`, as specified).
- RED (compile): `cannot find symbol` for WaterChiSampler.
- GREEN: `build` BUILD SUCCESSFUL, unit **193** tests, 0 failures/errors (WaterPurityTest and ClientBoundaryTest still pass). `runGameTestServer`: `All 23 required tests passed :)`.
- Break-to-red: replaced `sources.hasBulk(),` with `true,` in `inputsFor`. Result: `samplerseeswatercontactandsources failed! dry ground with only condensation must not count as a source in range` (1 failed).
- Restore: the file was copied back from the backup of the exact green-tested version, and `cmp` confirmed it is byte-identical. **I did NOT re-run `runGameTestServer` after this restore**, because the controller's STOP message arrived during the red run and said to start no new Gradle run. The committed bytes are the ones that produced `All 23 required tests passed :)` at 10:43:05. Recommended: run one confirming `runGameTestServer` when work resumes.

## Concerns
- Task 10's post-restore GameTest re-run is still owed (see above). Risk is low, because the restored file is byte-identical to the one that went green.
- The plan's "3 water" count at Task 8 includes the existing WaterFoundationGameTests. The actual totals matched the plan: 18 / 21 / 23.
- Carried over (Plan A caveat, not changed): `costMultiplierFor` does not account for the eclipse. Callers must gate on `negatedNow` first.
- Scanner cost: `cached` is throttled only when callers use it. `scan` at MAX_RADIUS reads 4913 positions. Plan D should call `cached`, not `scan`, on hot paths.
- git reported LF→CRLF warnings for the new files (normal for this repo on Windows, no action).

## Where I stopped
The STOP arrived during the Task 10 break-to-red GameTest run. I let that run finish (RED as expected),
restored the broken line (so the tree is not left broken), committed Task 10's complete work (aa51890), and
started no further Gradle run. Working tree is clean apart from the controller's untracked plan files
(`docs/superpowers/plans/2026-09-18-phase-2-water-c-world.md`, `...-d-abilities.md`), which I left alone.
