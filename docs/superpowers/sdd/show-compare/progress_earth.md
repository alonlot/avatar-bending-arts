# Lane show-earth: progress

Branch `lane-show-earth` from origin/dev 275bc0a6 (2026-12-03). Brief: close the gaps in
`gaps_earth.md` (top fixes first, then CLOSE items, then the MISSING sand sailing).

Facts checked at start:
- Lavabending SHIPS (EarthRosterTest: 15 families, owner ruling supersedes P-2), so item 14 is in scope.
- Coding by sonnet sub-agents, one Gradle build at a time; the lane session reviews sheets.

## Work batches (order)
| batch | gap items | status |
|---|---|---|
| A | 08 seismic sense look | FIXED c453574d, 51a167a2 |
| B | 10 travelling bulge + heel stamp, 05 angled pillar | FIXED e42fb93c, c5d7ff89 (full GameTest run pending) |
| C | 03 thin slab, 01/11/13 rough and round rock, 04 bomb size | FIXED 8910f087..5495e5a8 (GameTests 1574 green per agent) |
| D | 06 dust onset and colour, 12a storm on sand (+A2 seismic round-2 numbers) | FIXED bbc865d1..8ef30663 |
| E | 14 lava material | FIXED fa7e6291, 5d33248d, 169ed4ad |
| F | 02 stomp line + tilted plate | FIXED d2f3e786 (GameTests 1576 green per agent) |
| G | 09 rut chips FIXED d2f3e786; 01 knee lift, 11 dust wall, 13 kick launch FIXED 943ec4cd (GameTests 1581 green per agent); r2-05 palisade FIXED 290b8d53, 769c8949; 07/r2-06 arms-up pose and gravel crest FIXED 96daf25a, 4870e14b (GameTests 1584 per agent) | done |
| H | 12b sand sailing (new variant sand_spout_sail) | FIXED de25fc8a..913fe2c1 (unit 2843, GameTests 1590 per agent) |

## Resume point
READY (code 75667585). Merged origin/dev at 0ac71c44. Unit 2991 tests, 0 failed (lane run on 0ac71c44, agent run on 75667585). GameTests on 75667585: all 1637 required passed (lane run). On 0ac71c44 one run failed the air test aBladeCutsTimberWithinItsBudgetAndStopsAtMetal ("no drops", under server overload) and the rerun passed; not caused by earth edits (EarthEditSession suppresses drops); a possible source is the air batch's own pie ItemEntity. Flaky elevator test: arena chunks held entity-ticking before the cast (EarthTestSupport.whenArenaHeld), no assertion changed; cause inferred, not reproduced in 41 and 61 isolated copies.
Tally: 21 fixed (round 1: 14; round 2: 7, of which 03 dome only partly), 2 not fixed (r2-01 topple, r2-09 mud look), 3 new variants (sand_spout_sail, flying island, mud surge), r2-04 KEPT OURS.
Fight-feel 2.3 started (coordinator 07:55; origin/dev 40bd1013 with lane-combat-core, already includes this lane). Part A done (3ca64c14, 9be8205f, 03af09e3; unit 3327, gameTestAll 1715 + 38 worldgen green per agent; earthquakeStompTipsAPlateUnderTheTargetAfterTheLineRuns failed once, passed on rerun). Lane review of earth_fists_tap_side_10fps.jpg: stamp t18-20, rock up t22, hover, launch t28, flash and skid t30-40, feet planted; the dust is a large lingering cloud (part B). Open from A: earth bomb rock-out 4 t and rock shield slab-out 3 t (spec 1-2 t), passed to part B; earth shackles/sinking not hooked to HitReactions.trap (EarthBindings has its own break-out and core has no untrap call), report to coordinator. Part B running: debris 6-10 chunks / 3-4 slabs, flat DUST_LIGHT/DUST_DARK puffs, the shared landing break. Rules: test + GameTests green, 10 fps side strips with the fighter >= 1/4 frame, READY with sha, counts, paths. Do not retry stone pin a 4th time with the same method.

## Rulings
- Owner rule (coordinator 17:43): KEEP our version where it is clearly cooler and still recognisable; mark "KEPT OURS: <why>" in the gap list.
- Round 2 (coordinator 18:07, origin/dev 6cf8bd03, gaps_earth_2.md): merge origin/dev when the tree is clean
  (between batches). Order: finish round-1 steps 1 and 2, then round-2 GAP/CLOSE (top: wall >= 3 tall in < 0.4 s
  with dust burst; rounded shelter dome; sinking leaves the head out; Dai Li palisade of tall thin pointed slabs),
  then all MISSING moves of both rounds (sand sailing, flying island, mud surge).
- Round-2 item 10 updates round-1 item 08 (seismic): bands climb feet to head in about 0.8 s with a head glow;
  4-5 rings about 1 block apart, 0.4 wide. Batch A did 4 rings 1.5 apart, 0.3 wide, bands DOWN: re-do as batch A2.
- Round-2 item 04 (rock shackles): KEEP OURS (coordinator decision).
- Round-2 item 08 (disc boulders, upward launch for the earth bomb) was passed to batch C while it runs.
- VfxRamp wire ids: earth uses 36+ (coordinator 19:43); tell the coordinator the id.
