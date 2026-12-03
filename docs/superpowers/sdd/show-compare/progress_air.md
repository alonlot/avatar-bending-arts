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

## Resume point
- Step 1: scooter, kick, Avatar State glow/sphere/hover done. Gust round 2 (blast R2-05, push R2-06, bomb,
  tornado, cyan AIR, glow R2-10) with a sub-agent in the main tree.
- Step 2: cocoon, wind run wisps, glider, red particles with a sub-agent in worktree branch lane-show-air-close.

## Judgements (lead, from images)
- 11 Avatar State round 1 (scene avatar_state_air, front camera): state starts on an air Avatar after the scene
  opened a second element (b28f1532). Eyes flat white: OK. Still wrong: white diamond/star particles all state long,
  teal "+" particles, pixel puffs, no warm halo visible, arrow tattoo stays blue, a translucent blue box round the head.
  Round 2 given to a sub-agent together with 12 (sphere + levitation).
- 01 scooter round 1 (54cdd4ac): crouched ride pose reads well (body ~30 deg forward, knees bent, arms back); teal ball,
  dark shadow and tan dust trail visible. FAIL: ball is a clear glass bubble round the shins, rider's feet at its
  bottom (not standing on it). Round 2 sent.
- 04 blast round 1 (54cdd4ac): a ~3.5-block band of white lines leaves the hand and stays ~0.3 s; it ends ~2 blocks
  short of the target and is line art, not a filled band. Round 2 pending.

- Coordinator rule (2026-12-03 17:43): keep our version where it is clearly cooler and still recognisable; mark it "KEPT OURS: <why>" in the gap list.
- Coordinator correction (18:06): Avatar State glow near-white core with faint cyan edge (not yellow), no blue outer sprites; big gusts pale cyan-grey ~#D4E8E8 (not neutral grey). Sent to the gust sub-agent round 2.
