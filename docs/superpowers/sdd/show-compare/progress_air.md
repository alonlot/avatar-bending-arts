# lane-show-air progress

Branch `lane-show-air` from origin/dev 275bc0a6. Source: `gaps_air.md` (show comparison).

## Plan
- Step 1 (Top fixes, GAP): 01 scooter ball + crouch, 02 mount/dismount, 04 blast stream, 11 Avatar State glow
  (warm white, no END_ROD) recorded on an airbender, systemic AIR_BILLOW ramp, 15 bomb billows, 14 push billow,
  13 tornado tall/narrow, 05 kick ground sweep.
- Step 2 (CLOSE with a concrete gap): 06 cocoon bands, 07 wind run foot wisps, 08 glider colour + pitch,
  10 red particles after wall run.
- Step 3 (MISSING): 03 seated scooter, 09 air-boosted high leap, 12 Avatar State wind sphere + levitation.

## Process
- Coding by sonnet sub-agents; every Gradle call under `flock /tmp/avatar-gradle.lock` (one build at a time).
- Recording: `SHOWCASE_GRADLE_LOCK=/tmp/avatar-gradle.lock build_scripts/showcase/run_showcase.sh <id>`.

## Round 2 (origin/dev 6cf8bd03 merged)
- Coordinator order: finish round-1 steps 1+2, then round-2 GAP/CLOSE (top: energybending light at show scale,
  cyan-grey air colour, blast as widening cyan tube with a fan of curls), then all MISSING moves of both rounds as
  step 3 (incl. Avatar State orbiting element rings R2-09, air jump, seated scooter).
- KEEP OURS (coordinator): bold air blades crescent (add the rock-split-to-dust beat); energybending 55 ticks.

## Resume point (19:50)
- Done and seen: round-1 01-15 except 01 (reopened: evidence framing), 10 (not ours / deferred); gust round 2; glow R2-10.
- In flight after a container restart (all resumed):
  - main tree: round-2 R2-01/02/03/04/07/08 (commits up to c092d91a); recording + gap lines pending.
  - worktree branch lane-show-air-new: wind_run_leap (09), seated scooter (03), scooter framing + dismount (01/02).
  - worktree branch lane-show-air-avs2: energybending scale (R2-11), Avatar State element rings (R2-09),
    scene avatar_state_all; ENERGY_ORANGE_* ids 32/33.
- Then: merge both branches, merge origin/dev, full test + GameTest server, READY message.
