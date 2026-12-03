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

## Resume point (21:30, READY)
- All lane work merged into lane-show-air with origin/dev; unit 2836/0 failures, GameTest 1582 required passed.
- Fix lines: end of gaps_air.md and gaps_air_2.md. Evidence: docs/superpowers/evidence/air/.
- Open findings (next session):
  - R2-04 air swipe lens band: code added, NOT visible on the sheet (camera behind the caster).
  - 10 wall-to-wall kicks not done; red particles are the recorder's RED_CONCRETE marks.
  - R2-09 flying bubble not done (needs a design ok).
  - Energybending wide shot not recorded (scene camera overrides SHOWCASE_CAMERA).
  - Leap measured 4.5 up / 9.9 across (target 3.5-4 / 6-8); landing pose weak.
  - Scooter shadow faint; dismount checked for primary_tap only; cocoon drilling orientation not seen.
  - Tornado bands still brighter than the show's grey.

## Follow-up after ACCEPT (21:28, batch 51)
- Coordinator: blades sheet shows the rock already broken at tick 7 (before release 13): fix staging/reset.
- In flight: main tree (blades clean take, energybending wide shot, R2-04 swipe lens band);
  worktree branch lane-show-air-fly (10 wall-to-wall kicks, R2-09 flight in the bubble, scene avatar_state_fly).
- Done after accept: blades clean take FIXED b667f197 (rock trail hid the split), energybending wide FIXED b667f197, R2-04 swipe lens NOT FIXED after 3 rounds (34b35333; wind_fill texture alpha, needs a renderer change).
- QUEUED NEXT (coordinator 22:30): fight feel, dev 41fe07fe docs/superpowers/sdd/fight-feel/SPEC.md sections 2.4 (air) and 2.5 (Avatar), with fight_feel_air_avatar.md. Start after the kicks + bubble flight branch is merged. Dodges belong to lane-combat-core (use its API); element switch: coordinate with lane-ability-ui (session_01RfGAottzcM1dBujsKFxr9q); VfxRamp 52-55 reserved for combat-core.
- Follow-up READY (23:32): wall-to-wall kicks FIXED (runner crosses the gap backwards: yaw is client-owned, server teleport yaw broke the climb), Avatar State flight in the bubble FIXED (follow camera, impact dome seen), blades take, energybending wide FIXED; R2-04 NOT FIXED. Unit 2842/0, GameTest 1586 passed. Next: fight-feel SPEC 2.4/2.5 (fresh session from this resume point).

## Fight feel (coordinator go 23:32)
- 2.4 air pass with a sub-agent in the main tree (strokes, crescent size/life, bomb dust, ground gust V, rock split into 2-4 slabs, blades cooldown 5 t, counters 2-4 t, release clips < 1.0 s). SPEC 1.1 timing table / cancel point waits for lane-combat-core.
- 2.5: asked lane-ability-ui (session_01RfGAottzcM1dBujsKFxr9q) about one bar slot per element in the Avatar State. Rings + flight done earlier. Big moves 25-60 t windup + control: not started.
- 2.5 element switch: owned by lane-ability-ui (ruling R-UI-2: Alt+scroll steps the bar element in the Avatar State, 0 menu ticks; API LoadoutRules.setBarElement / LoadoutClient.selectBarElement). Do not edit their files; an optional switch cue can hook their handler after merge.
