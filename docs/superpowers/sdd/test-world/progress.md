# Lane test-world: progress

## Done
- `@WorldgenGameTest(reason)` + `GameTestWorldSplit` (package `com.avatarbending.gametest.world`).
  Property `avatarbending.gametest.world=flat|worldgen`, filter at `ServerAboutToStartEvent`.
  Names are matched the way Forge names a test (method name in lower case, class prefix unless
  `@PrefixGameTestTemplate(false)`). Guards: a marker that matches no registered test, a marked and an
  unmarked test with the same name, and a marked `@GameTestGenerator` stop the run.
- `build.gradle`: run config `gameTestServerWorldgen` (parent `gameTestServer`, own dir
  `run-gametest-worldgen/`), task `gameTestAll` (both runs). `runGameTestServer` writes a superflat
  `server.properties`, `runGameTestServerWorldgen` the old normal-terrain one (same fixed seed).
- Flat world layers: bedrock, 2 dirt, grass (y -64..-61), air to y=59, stone roof y 60..63, grass
  surface y=64. Plains, no features, lakes or structures.

## Decisions and findings
- First try was an open-sky flat world (no roof). Flat run: 4 failures, then 1 more on the re-run.
  All came from open sky and daylight: sky light 15 in the plots (lemur "dark", air "indoors",
  water "under rock"), and zombies that burn in daylight (fire cancels freezing, burning costs
  health). A roof the test builds does not help: sky light updates on a later tick. The tests were
  written for plots under rock with the sky far above, so the world now has a solid stone roof.
  That keeps the plots dark and under rock, and `relYAboveSurface` finds the roof surface like the
  old terrain surface. No gravity block, cave, ore, structure or fluid exists anywhere.
- Roof height: the tallest GameTest template is 45 high (badgermole_cavern) and the framework
  clears 20 blocks above a plot, so a plot reaches y=5 at most, far below the roof at y=60.
- Tests moved to the worldgen run: `FireWorldGameTests` (class, 35 tests: real generator, biome
  source, structure starts, BADLANDS) and `WaterWorldgenGameTests` (class: structure generation
  with the real biome source and heightmaps). 38 tests in all.
- Checked and kept in the flat run (they pass there): EarthWorldDataGameTests (data/registry checks
  only; "createReferences" is a comment), the biome-at-a-point checks in SpoutAndRingsGameTests,
  WaterSourceGameTests, WaterWorldEditGameTests (they set the biome themselves with fillbiome),
  WaterStructureTemplateGameTests (reads the SNOWY_PLAINS registry entry, not the world),
  AirChiGameTests and the 16 relYAboveSurface callers (the roof gives a real surface).
- Setups fixed: none needed with the roof.

## Per-test terrain patches from other lanes (can be removed later, NOT removed here)
- `earth/SandSpoutGameTests` and `earth/MireGameTests`: barrier walls and roof per arena.
- `earth/EarthquakeStompGameTests`: barrier lid over the arena.
- `earth/DustCloudGameTests`, `earth/EarthGauntletGameTests`, `earth/SlabShacklesGameTests`:
  sealed arenas against terrain above (see their javadoc).
- `creatures/WingedLemurGameTests` (~line 154): barrier edge cells (glide stays on the plot; check
  if that one is still wanted for other reasons).
- `creatures/WildCreatureGameTests` (~line 142-147): stone roof at rel y 10 and two cleared rows for
  the owl (the curled-lion barrier patch, if it lands on dev, is in the same class).
- `water/WaterWorldTestSupport` (~line 41): one-block stone shell around the test bounds.
- `AbilityGameTestSupport.relYAboveSurface` javadoc still says "natural terrain"; it works on the
  roof surface too.
- The water lane's buildFloor gravity-block sweep is not on dev 00290a4 (not found).

## Results (branch at e75708d + docs, dev 00290a4 merged: already up to date)
- `./gradlew test --max-workers=2 -q`: 2935 unit tests, 0 failures, 0 errors.
- `./gradlew gameTestAll --continue`:
  - flat: `registered=1613, running=1575, skipped=38`, "All 1575 required tests passed".
  - worldgen: `registered=1613, running=38, skipped=1575`, "All 38 required tests passed".
  - 1575 + 38 = 1613 = registered total. The split filters after registration, and this lane adds
    or removes no @GameTest (1614 `@GameTest` text hits on dev and on the branch; one is a javadoc).
- Dev baseline (origin/dev 00290a4, run in a separate worktree): "1613 tests are now running",
  "All 1613 required tests passed" (about 14 min of tests). Total before = 1613 = total after.
- Run time: the flat run takes about 4 min of tests (no terrain to generate), the worldgen run 30 s.
- Earlier flat run on the roofed world (commit e75708d): 1575/1575 passed as well.
