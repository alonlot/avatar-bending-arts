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
Steps 1 and 2 and the round-2 GAP/CLOSE items are done (last code c6d34cc4). Step 3: sand sailing done (913fe2c1). Flying island done (c16a7177, GameTests 1592 per agent). Mud surge added (91fa6522), look not fixed. origin/dev merged (0ac71c44). Unit 2991/0 failed. GameTests run 1: 1 required failed (air aBladeCutsTimberWithinItsBudgetAndStopsAtMetal, 'no drops'); rerun in progress. Before READY: fix flaky EarthWaveGameTests.earthWaveEarthElevatorGrindsUpTheFaceAndSetsALedge (coordinator 03:24: caster y not > 5.1 at LIFT_TICKS+3 once on dev 6ca65068; make deterministic without weakening it; if an assertion must change and is refused, stop and tell the coordinator). Queued after the lane steps: fight-feel SPEC section 2.3 (dev 41fe07fe), including the shared earth landing break (coordinator 01:21: today a landed slab breaks into 8-10 small dark chips that linger about 0.5 s; SPEC 1.7 wants 3-4 slabs from a boulder or 6-10 chunks from a head-size rock, plus one flat two-tone dust puff, nothing lingering; seen on air_blades_primary_tap_strip10fps.jpg, lane-show-air 340cca45).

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
