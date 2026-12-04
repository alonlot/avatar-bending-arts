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
Coordinator 10:45: READY ff799aa8 accepted (merge with water after batch 74); round complete, wait for a new task.
Fight-feel 2.3 trap rule READY at cf0c5b22 (origin/dev batch 73 f85ff10e merged). Lane run: unit 3353, 0 failed; gameTestAll 1720 + 38 required, all passed.
- AbilityCaster.canAct(player) strict again (lines 32-34); new canAct(player, Element) (lines 43-47): an earth-bound bender may cast or charge only EARTH abilities; cast() passes the ability's element; CBeginChargePacket.begin and EarthChargeTicker use it. GameTest CastRefusalGameTests.aFirebenderHeldByAnEarthBindingCannotCastUntilItEnds. earthFistsSmashBreaksOutOfBindings untouched and green.
- slabShacklesCloseOnACuffedTargetAndSettleBack: cause inferred, not reproduced (husk chunk not entity-ticking, so both aim queries miss); setup now uses EarthTestSupport.whenArenaHeld, timeout 40 to 60, no assertion changed; no repeat runs.

Fight-feel 2.3 review fixes READY at 984f996a (coordinator 09:46; merged origin/dev a08078f3). Lane run: unit 3352, 0 failed; gameTestAll 1719 + 38 required, all passed.
- Trap: core ReactionTimeline.endTrap (lines 97-104) and HitReactions.untrap (lines 129-140); EarthBindings.bind traps, release untraps (break-out, expiry, rival smash). Core AbilityCaster.canAct (lines 29-35) lets an earth-bound bender cast (the smash that breaks the binding). Trap clamped to 120 t while bindings can last 600 t. GameTest aBindingTrapsTheTargetOnlyWhileItHolds.
- Dust on a struck creature: 3 puffs, scale 1.4, life 20 or less; dust wall and bomb ring smaller.
- Coordinator 10:23: endTrap and untrap accepted; the canAct change is NOT accepted: narrow it so an earth-bound bender may cast only earth abilities (agent running, plus a GameTest that a bound firebender cannot cast fire_fists). Charged boulder camera: NOT MET after 3 rounds, no 4th try. Watch: SlabShacklesGameTests.slabShacklesCloseOnACuffedTargetAndSettleBack failed once on dev batch 73.
- Camera SHOWCASE_WIDTH=1920 SHOWCASE_HEIGHT=720 SHOWCASE_CAMERA=7.2,1.6,7.8,0,1.2,7.8,52: both fighters whole in the fists tap, bomb and wall strips. Not met: the charged boulder strip hides the target behind the arena wall t76-128; the kick target ends half behind a dummy and the wall.

Fight-feel 2.3 READY at 45ec5664 (merged origin/dev fbb9e29c; timing-table conflict kept both the earth and air helpers). Lane run: unit 3346 tests, 0 failed; gameTestAll 1718 + 38 required, all passed.
- Part A (3ca64c14, 9be8205f, 03af09e3): earth entries in AttackTimingTable (stomp 6-10 t, rock out 2 t, hover, launch), HitReactions for earth hits (skid, knockdown, flinch; EarthReactionRules), target flash via core.
- Part B (17ff1ee2, 9a2af651, 745ff425, 6bbf62e4, 7aa4ba1b): EarthDebrisRules (6-10 chunks under mass 0.9, 3-4 slabs above, 3-8 two-tone DUST_LIGHT/DUST_DARK puffs, life under 55 t, burst budget), shared landing break through EarthLook.impact, raw crumb sprays routed, bomb and shield rock-out 2 t, a rock that strikes a creature breaks and leaves nothing.
- Lane review: earth_fists_tap_strip10fps.jpg dust gone by about frame 28, no rock left; earthquake_stomp_earth_bomb_tap_strip10fps.jpg fast rock-out, hover, landing puffs.
- Open: earth shackles/sinking not on HitReactions.trap (no untrap call in core); kick, charged boulder, wall (round-1 strip only) and the wave/mire/sand effects are not recorded after round 2; a rock that misses and the bomb centre still settle as terrain blocks (deliberate). Flaky in agent runs: earthquakeStompTipsAPlateUnderTheTargetAfterTheLineRuns, airmonkhurtsapigbutneverkillsit, aredirectedboltisnotredirectedagainsotwobenderscannotpingpong, annpcbenderdodgesthroughthesamecall (each passed on rerun).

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

## Shackles flake (coordinator 11:24)
- Before: 1 failure in the field (fire lane run 79a7a793, with the first whenArenaHeld fix). In local repeats the cuffed test did not fail: 0/30 alone, about 0/368 in 4 full runs, 0/183 under 6 CPU-hog processes. Diagnostics never fired.
- Under 8 CPU hogs, a sibling test (`slabShacklesConstructsBreakWhenTheBindingBreaks`) failed with the same symptom: the aimed cast at tick 3 found no husk, because the arena chunks were not yet entity-ticking.
- Fix 20de6712: `whenArenaHeld` now waits until every arena chunk is entity-ticking (not a fixed 5 ticks). All 8 slab shackles tests that cast at tick 3 now go through it. No assertion changed and no retries were added. Only the timeouts are longer.
- After: the full run with 30 temporary copies of the cuffed test gave 0/30 failed (flat 1775/1775, worldgen 38/38). A stressed full run gave 1805/1805. The harness was removed.
- Open: the exact cause of the cuffed failure is not proven. Slow chunk promotion is the hypothesis, supported by the sibling repro. If it recurs, log the two CastResults and the ray target.
