# lane-show-water progress

Branch `lane-show-water` from origin/dev 275bc0a6. Source: `gaps_water.md` (show vs mod gap list).
Process: LANE_RULES token-efficient mode. Coding by sonnet sub-agents, one Gradle build at a time,
max 3 record-judge-fix rounds per move. The lane session judges every contact sheet itself.

## Work order
1. Top fixes in order: 02 whip, 13 ice daggers, 12/16/15 charged blast, 08 bloodbending pose, 03 crescent
   (step 3), 05/01 vines, 01 Huu, 07 fog, 09 drain ring, 14 shield translucency.
2. CLOSE items with a concrete gap: 04, 06, 10, 11.
3. MISSING 03: thrown crescent water blade (water_rings launch variant).

## Log
- (start) branch created, docs read.
- 02 water whip FIXED (3 rounds): thick overhead arc, growth + hook seen at 10 fps; arm overhead seen in a front-side caster strip (hand at head-top height only).
- 13 ice daggers FIXED (2 rounds), ff9512fb. GameTest iceDartsFlyAndHit fixed but not yet seen passing (full run at the end).
- Coordinator rule (17:43): keep ours where clearly cooler and still recognisable; write KEPT OURS: <why>.
- 08 bloodbending FIXED (1 round, worktree branch lane-show-water-blood merged ff). Note: its commit has a different model trailer than the lane rule asks.
- Round 2 list arrived (origin/dev 6cf8bd03, gaps_water_2.md). Order: finish round-1 steps 1-2, then round-2 GAP/CLOSE (twin whips, octopus arms, iceberg spire, creeping spikes...), then all MISSING of both rounds. Merge origin/dev after the blast agent finishes.
- Parallel mode: up to 2 sub-agents (one in a worktree), all Gradle via flock /tmp/avatar-gradle.lock.
- 12/16 charged blast FIXED (2 rounds), 8ac9941e. 15 (wave/curtain from a big source) is superseded by round-2 item 13/02 (UPDATES round-1 item 15).
- Merged origin/dev (round 2 lists).
- 05 vines and 01 Huu FIXED (2 rounds, lane-show-water-plant merged). The agent did not copy its last take; the lane session built the evidence from run/showcase in its worktree.
- Bloodbending GameTest fixed (LIFT -0.25, 03f55d04); full GameTest server green on lane-show-water-drain (1572 passed).
- 09 drain ring FIXED (1 round), merged.
- 07 fog and 14 shield FIXED (3 and 2 rounds). LavaLookTest ramp-id bound widened for 2 new water ramps (ids 30, 31).
- Step 1 done (round-1 top fixes 1-10 except 03 = step 3).
- Coordinator review 19:23: whip ACCEPTED; daggers PARTLY: make shards larger (0.3-0.4 block) and clearly blue (#4d8fd8..#9cd0ff, white glint), hang 1-1.5 s in a loose cloud, show at 10 fps. Queued as the next task.

- Ramp ids (coordinator 19:43): ours VAPOR_FOG=30, WATER_SHEET=31; new ramps use 34+ and go in the LavaLookTest exception list; report the id.
- Dagger follow-up merged (b5d0cacb). Round-2 07 twin whips FIXED (f8a43493).
- OPEN finding: build_scripts/anim_preview/water_clips.py is out of sync with the hand-edited bloodbending clips and water_whip_release.json; running it reverts them. Do not run it on those clips without porting the edits.
- Step 2 done (2d709b21): 04 radius, 06 partly, 09, 10, 11, 14. Status sent to the coordinator.

- 20:22 NEW TOP PRIORITY (owner via coordinator): source-draw, every water ability shows the stream from its actual source to the hands. Spec copied in source_draw_design.md (phase A agent). Phase A (core + 11 abilities) on worktree branch lane-show-water-draw; phase B (water_bullet, water_shield, ice_spear, ice_prison) after the running round-2 agents merge. Round 2 new items paused until source-draw is done; send the coordinator a short status when done.
- Round-2 08 octopus FIXED (bc3c36ec).
- Round-2 02/13 merged (5d5130b6): 13 curtain FIXED (new variant, seen); 02 ground wave NOT FIXED in images (grey boulder-like lumps, caster out of frame; 3 rounds used); gameplay and GameTests in (1580 passed on that branch). Round-1 15 covered by 13.
- 22:30 Coordinator queued fight-feel work for AFTER source-draw (spec on dev 41fe07fe: docs/superpowers/sdd/fight-feel/SPEC.md section 2.2 + fight_feel_water_earth.md): water visible 5-32t before the strike, coils back onto the bender 20-40t after; reuse the held mass between moves (WaterBullet ~line 93 discards it); water whip travels (no hit-scan); snap variant windup 3-10t; splash 5-10 big blobs gone in 14t, nothing on the floor; traps (ice ring, frozen feet, wall pin) freeze in 2-4t. Shared timing/hit-reaction/clash API comes from lane-combat-core; VfxRamp 52-55 reserved for it.

- READY gate (04:00): lane-show-water a79f3293 = dev batches 54-57 merged + gravel fix (ab140360, 60d594e0: buildFloor swaps gravity blocks 8-140 above the plot and margin; proven by debug logs for lion pig and lemur, door by effect). JUnit 2990/0. GameTest: 1 failure, AirProjectileGameTests.aBladeCutsTimberWithinItsBudgetAndStopsAtMetal "no drops": proven cause = natural mineshaft rails (oak bridge at x86 y-35 z1603-1611) above the cleared space pop and fall to the floor 6-14 blocks outside its plot; its check scans inflate(16). Narrowing the check to its plot +2 was refused by this session's permission check; owner decision pending via coordinator. lane-show-water stays at a79f3293 until then.
- Flat-world note (coordinator ask): build.gradle runGameTestServer doFirst writes server.properties with level-type=minecraft\:normal and a fixed seed; switching to minecraft:flat (+ generator-settings layers) removes rock/gravel/caves/mineshafts over plots. Natural-terrain dependents: FireWorldGameTests, WaterWorldgenGameTests, EarthWorldDataGameTests (real generator); SpoutAndRings, WaterSource, WaterWorldEdit, WaterStructureTemplate GameTests (biome at a point); relYAboveSurface (16 callers) and AirChiGameTests (heightmap). Suggested: second GameTest run on normal terrain for those batches only; Forge 1.20.1 filters by namespace only, so a batch filter is needed.
- Fight-feel 2.2: ff1 (9ffebd1d: whip tip travels at 1.6 b/t, tap whip snap 6 t, held mass returns 85% over 24 t, draw ribbon consumed by the strike) and ff2 (36555d2b: splash 5-10 blobs <= 14 t no decal, traps freeze 2-4 t; ground wave still grey lumps) merged into lane-show-water-r2 (a64ba5c9) with a79f3293, NOT into lane-show-water. Seen in strips: whip tip travel (2 frames), coil-back (lens shape, not a coil), mass reform; open: flight droplets stay on the floor ~16 t after the splash.
- Round-2 leftovers on lane-show-water-r2: agents r2a (03 encase needles, 10 spout column look) and r2b (12 whip flip of large targets, 15 Avatar State spout + travelling tornado).

- 05:00 Coordinator decision: the blade test is fixed at the root by lane-test-world (GameTests move to a flat world, with a separate worldgen run). Nobody narrows the blade assertion. When lane-test-world is in dev: merge dev (into lane-show-water and r2), rerun the full suites, send READY. Step-3 MISSING agents running on r2: m1 (round-1 03 crescent blade, round-2 01 snare ring), m2 (round-2 09 radial crash wave).

- r2 at 100671b3 (fight-feel 2.2 + round-2 03/10/12/15 + a79f3293): JUnit exit 0; GameTest 'All 1661 required tests passed' (the blade test passed in this layout, which fits the terrain cause).

- 05:50 lane-test-world is on dev (2f92154c): GameTests run in a flat world with a stone roof; `./gradlew gameTestAll` runs both the flat and the worldgen run; done rule = `test` + `gameTestAll` green; a test that needs natural terrain carries @WorldgenGameTest("why"). Do not add new per-test terrain patches. Wait for the coordinator's signal (after earth, air and fire merge), then merge dev into lane-show-water, run test + gameTestAll, send READY.

- READY 74151e78 (r2 + dev 4b4cf93a): ./gradlew test 3154/0/0/0; gameTestAll: flat 'All 1677 required tests passed', worldgen 'All 38 required tests passed'. Step-3 MISSING agents (m1 crescent + snare, m2 crash wave) continue on their own branches from r2; they are NOT in this READY.

## Resume point
Source-draw phase A merged (01911aeb..d9c9a23d; JUnit green after merge; 1587 GameTests on the branch). Phase B merged (cedd958d, 1602 GameTests on the branch). Source draw DONE; status sent. Running fight-feel 2.2 in two worktrees: lane-show-water-ff1 (held-mass reuse, coil-back, whip travel, fast snap; display :96) and lane-show-water-ff2 (clean splash blobs, trap freeze 2-4 t, one optional ground-wave look retry; display :97). Evidence goes to evidence/water/fight-feel/.
Done round 2: 04, 05, 07, 08, 13; 02 NOT FIXED (look). Next round-2 GAP/CLOSE: 03 encase needles (CLOSE), 10 spout column look (CLOSE), 12 whips flip a tank, 15 Avatar-State spout + travelling tornado. 06 ice dome: KEEP OURS (coordinator).
Then step 3 MISSING: round-1 03 crescent blade (+ razor ring throw), round-2 01 snare ring, 09 crash ring, 11 vessel jet, 14 joint freeze, 16 spirit tendril.
Order (coordinator 22:31): source-draw A+B, then fight-feel 2.2 (mass reuse, whip travel, splash blobs, fast snap, traps; no wait for lane-combat-core; keep current knockback with a TODO tagged FIGHTFEEL-CORE where a hit reaction is needed), then round-2 leftovers 03 10 12 15, then step-3 MISSING. Ground wave 02 stays NOT FIXED; retry once inside 2.2 only if the blob/splash work fixes its look naturally.
Before READY: merge origin/dev, ./gradlew test, runGameTestServer, all green.
- 2026-12-04 m1 merged into lane-show-water (after dev merge e7abc716): snare FIXED, crescent NOT FIXED (look, blade not visible at 10 fps; cap reached). m2 crash wave still running. Next: m2 review, then CF1-CF3, then 11/14/16.
- 2026-12-04 m2 merged (round-2 09 crash wave FIXED, colour note). Next: CF1-CF3, then 11/14/16.
- 2026-12-04 CF1-CF3 merged (5a994160), all fixed; new CF4 whip spray open. m3 (11, 14) running.
- 2026-12-04 CF4 merged (84e7e87e) fixed; CF5 source-draw spray open.
- 2026-12-04 m4 merged (round-2 16 Ocean Spirit tendril FIXED, notes). Running: m3 (11, 14), CF5.
- 2026-12-04 m3 merged: 14 joint freeze FIXED, 11 boat jet NOT FIXED (look, wake is spaced balls). Running: CF5.
- 2026-12-04 CF5 merged (70023d38): droplets fixed; CF6 open (draw readability). Next: merge dev, full test + gameTestAll, READY.
- 2026-12-04 READY sent for cf8ea5bd (test 3394/0/0/0; gameTestAll 1743 + 38). Resume point: CF6 draw readability re-record, then crescent and boat jet looks if the coordinator asks.
- 2026-12-04 CF6 MET (6b1c8e36) merged by fast-forward; merging dev, then full tests and READY.
- 2026-12-04 READY sent for 50dfed3f (CF6; test 3406/0/0/0; gameTestAll 1745 + 38). Resume point: wait for coordinator; candidate: held draw for other held water abilities.
- 2026-12-04 CF7 merged (fcd6d12b, MET 7 abilities); CF8 open (water vanishes between draw and release). Merging dev, tests, READY.
- 2026-12-04 READY sent 12:05 UTC for 6ee717fd (CF7; test 3409/0/0/0; gameTestAll 1754 + 38). Resume point: CF8 if the coordinator wants it before the jar.
- 2026-12-04 CF8 merged (c4fcbfc3); merging dev, tests, READY.
- 2026-12-04 READY sent 12:38 UTC for c3af93d2 (CF8; test 3413/0/0/0; gameTestAll 1754 + 38). Resume point: wait for coordinator; open: floor blobs during hold, spout/shield-end droplets, crescent and boat jet looks.
- 2026-12-04 CF9 answered (a), staging only, merged 254fffe8.
- 2026-12-04 READY sent 13:03 UTC for 0f0ee0b2 (CF9 answered (a); test 3413/0/0/0; gameTestAll 1754 + 38). Resume point: wait for coordinator.
