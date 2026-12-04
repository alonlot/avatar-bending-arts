# lane-combat-core: progress

Brief: `core-brief.md`. Branch `lane-combat-core`.

## Resume point
- 2026-12-03: brief written.
- 2026-12-04: T1, T2, T7 (2f99f6d) and T3, T4, T8 (merge 3e0e49c) merged; unit 2927/0 on the merged tree.
  T5 clashes and T6 dodges dispatched in worktrees. Next: T9 duels, then visual check of flash/poses.
- 2026-12-04: T6 (bf1b92b), T5 (1a56a7a), GameTest plot isolation fix (073d81a), T9 duels (8ab51e2) merged.
  Lead read all 28 duel sheets. Next: merge origin/dev, full unit + GameTest run, READY.
- 2026-12-04: merged origin/dev 9abf8f6c (06df5148); timing entries for combustion, combustion_spark, fire_stream_pillar,
  sand_spout_sail (164); kick wave hit forced to SKID via HitReactions.overrideQueued (10f75906). Unit 3317/0,
  gameTestAll 1711 + 38 passed. One earlier run failed the lightning redirect stance test (0 bolts sent back); it
  passed on the rerun with the same code. A lion roll failure was gravel from an earth test (pre flat world).

- 2026-12-04 short round (agni kai only): clash destroys a fireball without fizzle smoke (215b9e27); first windup k 9;
  close camera that tracks both fighters and pulls back on a knockdown; white flash counted in client ticks (seen: Rhe white
  k 227-228 on duel_agni_kai_knockdown_20fps_1.jpg); screen flash decided from the camera and drawn when the GUI is hidden
  (seen: k 227-229); hit-stop 2 for duel recordings (pose not clearly held on camera: not proved). Unit 3357/0, gameTestAll
  1718 + 38. Sheets duel_agni_kai_1..7.jpg (crop 0,0.2,1,0.8) replace the old wide ones; the other 3 duels are still wide.

## Tasks
| Task | State | Commit | Notes |
|---|---|---|---|
| T1 timing, buffer, cancel | done | 1838d4d | 160 entries, 77 gated; lock in CUseAbilityPacket only (ruling C-1); 3 GameTests |
| T2 shake policy | done | ccfe8ed | ShakeKind on VfxSpec.Shake; 11 sites kept, 32 filtered; survey core-shake-survey.md |
| T3 hit reactions | done, seen in duel sheets | 2068971 | flinch <5, skid 5-8, knockdown >=8 (air 3/6); 12 GameTests |
| T4 flash, hit-stop | target flash seen in duel sheets (white body 1 tile); screen flash and hit-stop not seen | 3748cee | overlay re-render, about 75% white (vanilla overlay cap) |
| T5 clashes | done | 9c3adc1 | ClashResolver + ClashRegistry (auto-register on join), 61 profiles, 45 unit tests, 10 GameTests; clash burst seen in duel sheets |
| T6 dodges | done | 10ecf70 | double-tap sidestep/back-step, air back-flip and leap, visible auto sidestep; 9 GameTests; sidestep reads weakly from a side camera |
| T7 no hit-scan | audit done | 2f99f6d | 6 hit-scan abilities listed in core-hitscan-audit.md; conversions belong to element lanes |
| T8 clean VFX helpers | done | af1592f | CleanVfx; ramps 52-55 |
| T9 duel showcase | done, four duels recorded and read | see T9 duels below | sheets in evidence/fight-feel |

## Findings
- Knockback-resistant bodies are not moved by reactions (needed by fire whip GameTests).
- No catch-up for clients that start tracking a body mid-reaction. NpcBenderEntity hit clip is overridden by react_flinch.
- Dropped presses during the cast lock are silent (no action-bar message).
- Two GameTests (falling lemur, portable pump) failed only because new tests moved the plots: debris from parallel earth
  tests fell in. Fixed by roofing and walling those plots (073d81a), no assertion changed.
- Seen in duels: air swipe deflects and never clashes; earth rock (about 1.5 blocks wide) and air blast are too wide for a
  sidestep to clear; rock debris cubes stay on the floor; a knockdown softens to a skid for 30 t after any recovery.
- No ability calls `HitReactions.markNext` yet; reactions come from the central damage rule.

## T9 duels

Batch 2 (agni kai, not yet recorded): fighters at x -3.5 and +3.5 (`AGNI_GAP`), camera eye {0, 1.6, 6.8}, look {0, 1.1, 0}, vfov 56
(frame 7.2 x 12.9 blocks, a fighter is about 25% of the frame height); recorder body still at {0,1,14.5}. First clash meets at k 24
(was 52), first windup about k 9. Duel recordings run with client hitStopTicks 2 (`run_showcase.sh` passes `-PshowcaseHitStop=2` when the
target names a duel; `SHOWCASE_HITSTOP` overrides; players keep the config default 0). Sheet command for the close camera (crops to the
fighters, about 2x larger):
`python3 build_scripts/showcase/duel_sheets.py scene_duel_agni_kai <out_prefix> --cols 4 --tile 400 --per 44 --crop 0.1,0.2,0.9,0.8`
A clash destroy of a fireball now removes it without fizzle smoke (`FireProjectileConstruct.discardQuietly`).

Scenes `duel_agni_kai`, `duel_fire_water`, `duel_earth_air`, `duel_avatar_fire` (`showcase/DuelScenes.java`, registered from
`WaterScenes` like `StoryScenes`; the arena is a bare floor, no template). Record one at a time:
`flock <gradle.lock> build_scripts/showcase/run_showcase.sh scene:duel_agni_kai`. Sheets:
`python3 build_scripts/showcase/duel_sheets.py scene_duel_agni_kai <out_prefix> --cols 4 --tile 400 --per 44 --crop 0,0.25,1,0.75`
(10 fps = every 2nd tick, 44 tiles per JPEG q80, 1600 px wide). Tile label k = script tick; a shot shows about 2 ticks after
its cast log line. Camera: side view from z +16, vfov 56, fighters 9 blocks apart (x -4.5 and +4.5), noon, flat sandstone
(Agni Kai: stone-brick platform with a blackstone rim, flat with the ground, not raised). Every beat and every
clash/hit/reaction/dodge result is in the game log (`[duel]` and `[combat]` lines; `CombatTrace` is on for the scenes only).
NPC fighters are healed every tick and walk back to their marks when idle. The light shots are cast at charge 0.3
(a full-charge fireball is a knockdown by itself). The knockdown requests use `HitReactions.markNext` (the logs show the
damage and whether the hit was heavy on its own: fire disc 12.5, rock 10-15, fireball at full charge 14).

Common beat table (k = script tick, same in all four, fighter A at the west mark, B at the east mark):
windup 12 ticks before every cast; CLASH 1 cast 44-48, meets at x 0 about k 52-58; DODGE cast 95-100; BLOCK guard cast 128 then
the foe's shot 140-142; two light shots of the guard owner 160-187; heavy of the guard owner 215-250; two light shots of the
other fighter 340-383; heavy of the other fighter 400-430; CLASH 2 cast about 549.

### duel_agni_kai (sheets `duel_agni_kai_1..7.jpg`, all read)
- Windup: k 38-48 (arms drawn back, both fighters), 84-98, 118-128 (guard).
- CLASH: k 52-62 (white starburst between them, both skid back; log `clash FIRE SHOT vs FIRE SHOT BOTH_DESTROYED` at k 52). Second clash k 554-566.
- DODGE: Kaen sidesteps at k 98 (log), pose visible k 110-116, the fireball passes (k 100-110) and no hit is logged. The sidestep
  moves along the camera axis, so the move itself is small on screen; the lean and the dust are what reads.
- BLOCK: flame shield cast k 128, visible k 132-262, Rhe's fireball bursts on it k 146-158 (no hit logged).
- Hits: Kaen light shots hit Rhe at k 166 and 179 (skid 7.5, k 168-190 flung and staggering).
- KNOCKDOWN + GET-UP: Rhe k 227 (12.5 damage, airborne k 228-240, lying 244-290, get-up 292-336). Second: Kaen k 412, lying 426-476, get-up 478-500.
- Remaining: the first 36 ticks are standing still; the fallen fighter is at the very edge of the frame (x about 12) for 40 ticks; the lying time (about 50 ticks) and the walk back leave k 440-526 with one fighter on the floor; the flame shield stays 130 ticks.

### duel_fire_water (sheets `duel_fire_water_1..7.jpg`, all read)
- Windup: k 32-44 (waterbender arms, firebender k 44-54).
- CLASH: k 58-70 (steam puff between them, STEAM_PUFF in the log at k 58); second k 560-572.
- DODGE: Kaen sidestep at k 98 (pose k 120-126), the water bullet runs through his old place k 112-126; no hit logged.
- BLOCK: Nuuk's water shield cast 128, up k 138-174 and after (ice slab look), Kaen's fireball breaks on it k 146-150.
- Hits on Kaen at k 176 (skid 5.6) and 195 (flinch 4.0). KNOCKDOWN Kaen k 265 (airborne 262-276, lying 278-328, get-up 330-352). Kaen lights hit Nuuk k 378, 391; KNOCKDOWN Nuuk k 442 (disc 12.5, lying 458-506, get-up 508-526).
- Remaining: the pool beside the waterbender is not visible in the crop; same dead time as above; the dodge is a depth move.

### duel_earth_air (sheets `duel_earth_air_1..7.jpg`, all read)
- Windup k 35-47 (both). CLASH: rock vs air blast k 56-70 (flash and rock dust; the air SWIPE is not a clash body, it deflects, so the blast is used); second k 558-570.
- DODGE: Sela air-leaps at k 104, airborne k 108-128 (partly above the crop), the rock passes under her; no hit logged (sidestep and back-flip both failed against the rock's wide burst and the blast's width: first recordings).
- BLOCK: earth wall cast 128 (rises k 138-146), Sela's blast breaks on it k 146-158; the wall is broken by the scene at k 168 (crumble, 13 blocks) so it does not close the lane.
- Hits on Sela k 187, 202 (flinch 4.0); KNOCKDOWN Sela k 255 (rock 10.0; airborne 258-270, lying 272-318, get-up 320-350). Sela lights hit Doru k 380, 395; KNOCKDOWN Doru k 443 (air blast 5.0 with the mark; lying 458-508, get-up 510-526).
- Remaining: rock chunks of the light shots stay on the floor (grey cubes), and block Sela's walk back to her mark (she ends 3 blocks nearer than planned); Doru lies at the left edge of the frame for 50 ticks.

### duel_avatar_fire (sheets `duel_avatar_fire_1..7.jpg`, all read)
- The Avatar is the recording player (monk robe, `ShowcaseStage.dressMonk`), Avatar State at k 210 (sphere with orbiting rocks and fire, k 212-420). Elements used: fire (clash), air (blast, swipe), earth (wall, rock).
- CLASH k 52-64 and k 560-570 (the Avatar skids as well, `Dev SKID`; the second skid moves the camera by more than 1.5 blocks, so the last 30 ticks are tilted: camera follow of the recorder).
- DODGE: Rhe sidesteps k 102 vs the air blast (cyan streak k 104-116, Rhe crouched k 114-116), no hit.
- BLOCK: earth wall k 128-168, Rhe's fireball bursts on it k 148-160.
- Hits: Rhe flinch from the swipe k 188. KNOCKDOWN Rhe k 266 (rock 15.0, flung to the right edge k 268-282, lying 284-334 partly out of frame, get-up 336-352).
- Remaining: no windup pose for the Avatar (the WINDUP clip broadcast shows nothing; the Rhe windup k 38-50 is clear); Avatar light fireball at k 187 hit nothing; Rhe's later lights break on the Avatar State shell; stray rock cube stays on the floor; the Avatar floats in the Avatar State so shots rise.

### Core-system problems seen on camera
- Earth fists rock: its burst is wide (about 1.5 blocks), a one-block sidestep or a back-flip does not clear it; the air leap does.
- Air blast is as wide as a body (a sidestep cannot clear it) and travels about 2 blocks per tick; the air swipe deflects projectiles and never clashes.
- Debris from the earth rock stays as grey cubes on the floor and blocks NPC walking.
- A fireball at full charge (14 damage) is a knockdown on its own; light fights need charge about 0.3.
- Knockdown slide is 7-9 blocks, so a fighter that starts 4.5 blocks from the centre ends near the frame edge (fov 56, 16 blocks away).
- Reactions soften a knockdown to a skid for 30 ticks after any get-up or flinch recovery (scene beats are spaced for it).

### Unit tests
`./gradlew test --max-workers=2 -q` exit 0 on the final tree. The first run failed one test (`ShowcaseRosterTest.everyWaterSceneIsOneStagedTakeWithAFiniteCamera` listed the water scenes exactly); the test now also expects the four `duel_` scenes, each one staged take. Nothing else changed.
