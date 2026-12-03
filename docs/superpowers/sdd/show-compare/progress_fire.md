# lane-show-fire progress

Branch `lane-show-fire` from origin/dev 275bc0a6. Source of work: `gaps_fire.md` (Top fixes order), then CLOSE items,
then MISSING moves (13 combustion, 14 redirect).

Process: coding by sub-agents (sonnet), one Gradle build at a time; the lane session reviews diffs and reads
every contact sheet itself. At most 3 record-judge-fix rounds per move.

## Plan
1. Batch A: ramps (C1 FIRE, 06 BLUE_FIRE, 08 LIGHTNING ramp) + lightning channel/arm arcs (08).
2. Batch B: fire punch comet + cock-back (01), fire jet tap (03), barrage balls (16).
3. Batch C: kick wave (07), horizontal thrown crescent (11), continuous wall (10), two-arm whips (05).
4. CLOSE items: 02, 04, 09, 12.
5. MISSING: 13 combustion (new variant), 14 fire redirect (flame_shield variant).

## Resume point
Batch A + B done. Next: Batch C (07, 11, 10, 05), then step 2 (02, 04, 09, 12), then step 3 (13, 14).

## Log
- Batch A: ff85eb48, e93a7e82, 54f14571 accepted after reading lightning_primary_full/_tap sheets and 10 fps tiles; blue fire_fists sheet reads Azula cyan.
- Coordinator rule (2026-12-03 17:43): keep our version where it is clearly cooler/better and a show viewer still recognises the move; then write "KEPT OURS: <why>" in the gap list instead of FIXED. A gaps addendum may arrive on origin/dev.
- Batch B: 57a7b0a6 accepted after reading fire_fists 10 fps tiles, fire_stream_primary_tap sheet, barrage 10 fps tiles. Tests 2801/0 failures.
- Ruling: FireFistsCurve.TAP_SPEED 2.5 -> 1.2 b/t (the fireball must be seen in flight, show 0.75-1.5 s on screen) - cost if wrong: tap fireballs are easier to dodge at long range; revert to about 1.8 if playtests say so.
- Next: Batch C (07 kick wave, 11 thrown horizontal crescent, 10 continuous wall, 05 two-arm whips). fire_fists_primary_full sheet is from an earlier build: re-record with item 02.
