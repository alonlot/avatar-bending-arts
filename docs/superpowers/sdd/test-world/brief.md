# Lane test-world: brief

## Problem
`./gradlew runGameTestServer` ran about 1600 GameTests in one normal-terrain world (fixed seed).
Plot positions depend on the test count and order. When a lane adds tests, other tests move onto
caves, gravel and mineshafts. Falling gravel, popped mineshaft rails and gravel columns then break
unrelated tests (lion, lemur, door tests, `aBladeCutsTimberWithinItsBudgetAndStopsAtMetal`).

## Decision (coordinator)
1. Main run `runGameTestServer`: superflat world, no structures, no caves, no gravity blocks.
2. Second run `runGameTestServerWorldgen`: normal terrain, fixed seed, only the tests that need the
   real generator, biome source or structures.
3. Each test runs in exactly one run. No assertion changes. No test is deleted or disabled.
4. Per-test terrain patches from other lanes stay. This lane lists them for a later cleanup.

## Design
- Annotation `com.avatarbending.gametest.world.WorldgenGameTest` (class or method, with a required
  reason string) marks the worldgen tests.
- `GameTestWorldSplit` reads the system property `avatarbending.gametest.world`
  (`flat` or `worldgen`). At `ServerAboutToStartEvent` (after Forge registered all tests, before the
  GameTest server starts its batches on the first tick) it removes from the server's batch list the
  tests that belong to the other run. It logs `GameTest world split: world=..., registered=T,
  running=N, skipped=M`. A marker that matches no registered test stops the run (typo guard).
  Without the property (the `/test` command in a dev client) nothing is filtered.
- Forge 1.20.1 builds the GameTest server world from `server.properties` (not from the vanilla
  `GameTestServer.create` flat preset), so the world type stays in the `doFirst` blocks of
  `build.gradle`.
- Flat layers: bedrock, 2 dirt, grass (surface y=-61). These are the same layers the GameTest
  framework writes under a cleared plot (`StructureUtils.clearBlock` uses the default flat layers),
  so the ground under a plot is the same as before. Biome plains, `features:false`, `lakes:false`,
  `structure_overrides:[]`.
- `./gradlew gameTestAll` runs both.
