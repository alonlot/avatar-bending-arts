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

## Fight feel 2.4 (air)

Commits: e1e37f63 (code), 3f00fc01 (tests, clips), then the blast GameTest window and the sheets. Recorded once (round 1 of 2 used).

1. Clean strokes: DONE e1e37f63. Cocoon is 3 band strokes and nothing else (edge bands and wisps removed; gather = 1 ring + 3 dust puffs, fling = 1 flat ring + 4 puffs). Blade: ONE bold crescent (WindPainter ghosts, echoes and halo removed; the thin razor twin is no longer drawn for blades) plus ONE edge ribbon, 4 ticks. Crescent chord 1.3 (hand blade), swipe and counter crescents 0.9-1.3, life 4 ticks (AirLook.CRESCENT_*). Blade flight 5 ticks (speed 3.4 over 16 blocks, staff 4.25 over 20) and swipe 5 ticks (2.9 over 14). Blast: ONE tube (flight = 2 ribbons, no curls, swirl, streaks, 7 stacked crescent ribbons gone), STREAM_LIFE 17, tube up to 16 blocks. Impact burst cut to 4-6 streaks + 3 fan strokes. Sheets: air_blades_primary_tap(.jpg, _strip10fps), air_shield_shift_tap, air_blast_modifier_tap. Seen: one crescent leaves the hand and one flies to the rock; the cocoon is a few thin arcs, caster clear (reads faint). NOT changed: the staff crescent keeps its 3.2 chord (its hit width is 2.4); the swipe crescent is drawn 1.3 long while its hit width is 3-6 blocks (visual and hitbox now differ).
2. Air Bomb: DONE e1e37f63. New VfxRamp.AIR_BEIGE (wire id 40, flat two-tone #DDCAA2 / #B3A491). Plumes (6 jets + ring, 10 puffs, 14 ticks) use it; no AIR_BILLOW, AIR_GREY or poof in any bomb variant (unit test); bomb streak/wisp emitters cut to 3-10. Seen in air_bomb_primary_full.jpg ticks 70-82: beige flat puffs, gone by tick 82, no grey.
3. Ground gust V: DONE e1e37f63 (AirVfx.groundV, 2 beige ribbons + puffs, 16 ticks, 28 degrees each side): kick sweep trail, sustained push, blast impact. Seen in air_blast_modifier_tap.jpg: beige dust at the kicker's feet; the V along the path reads only faintly on the sheet (thin on the floor). Concussive wake and other gusts NOT changed.
4. Rock split: DONE e1e37f63. EarthBlockConstruct.splitAcross: 2-4 thrown slab pieces (EarthLookMath.splitSlabs by size, splitVelocities fly apart left and right, existing chunk tumble code) plus a small 3 puff beige dust (AirVfx.rockSplit) instead of 12 billows. Chunks are not split again. Seen in air_blades_primary_tap.jpg and its strip: dark chips fly apart with a small dust puff. Pieces are small cubes, not flat slabs.
5. Faster: DONE e1e37f63 / 3f00fc01. Air Blades cooldown 24 -> 5 t (both rows; chi per crescent unchanged 9 and 10). Counters strike 3 t after input (redirect, stance, catch: strike 0.15 s). Twelve light release clips are now 0.8-0.95 s (blast 0.9, kick 0.9, ball 0.95, swipe 0.95, redirect 0.8, pull 0.95, augment 0.9, stance 0.8, acu 0.9, catch 0.8, blades 0.8, staff 0.95), retimed by build_scripts/air/retime_light_releases.py with the strike key kept; blast strikes at 3 t, kick 4 t. Signature, channel and heavy releases keep their length. TODO hook: the shared timing table / cancel point / input buffer (SPEC 1.1, lane-combat-core) is not built; AirClips.LIGHT_RELEASES and STRIKES are where an air ability would register its timing.

## Fight feel 2.5 big moves

Branch lane-show-air-bigmoves. Code: com.avatarbending.avatar.AvatarBigMoves (pure rules), AvatarBigMoveControl (server session), AvatarBigMoveVfx, SAvatarMovePosePacket; clips by build_scripts/air/gen_avatar_move_clips.py; scenes avatar_bigmove_water / _earth / _air in showcase/NpcScenes.

1. Moves (Avatar State only, look target up to 16 blocks, cooldown 100 t after the move ends): water carry = windup 25 t, carry 5.5 blocks in 58 t at walking height then set down; stone pin = windup 30 t, held 50 t, one white ground ring at pin start; air dome = windup 40 t, dome radius 2.5 holds 34 t. Fire: no move, action bar says so.
2. Input: action 2 of CAvatarActionPacket, key "Avatar move", default B (no other binding of this mod or vanilla 1.20.1 uses it; mod keys are V, R, Left Alt, G, K, X and unbound). Element = the ability bar's element, BenderState.effectiveBarElement() (lane-ability-ui's bar element; switched with their Alt+scroll).
3. Control: mobs and NPCs get noAi (and noGravity for the carry); players get slowness plus being put back on the spot (pin, dome) or teleported along the carry path. Every exit (timeout, state end, caster death or logout, target death or leaving the level, server stop) restores gravity, AI and movement.
4. Ramps WATER_WHITE 41, RING_WHITE 42, DOME_GLASS 43. Sounds: existing mod cues (stream_the_water, slab_shackles, air_bomb); no new ElevenLabs cue was generated.
5. Evidence: docs/superpowers/evidence/air/avatar_bigmove_{water,earth,air}.jpg and _strip10fps.jpg. Rounds used: water 3, earth 3, air 2.
6. Weak: water, the third camera (narrower) loses the target off the right edge for the last ~12 ticks of the carry; the caster is small and the arm sweep is not readable at that size. Earth, the camera behind the Avatar puts the target next to him and the existing Avatar State aura ribbons cross it; pin rocks are small. Air reads best (sphere ribbon, one slam stroke, translucent dome with the target visible, crouched). Targets that are not NPC benders (plain mobs) hold still but show no pose clip.

## Status after READY 772e422b
- The coordinator received it; merge waits for batch 59 (earth).
- Stone pin: logged NOT FIXED after 3 rounds. Stop work on it.
- No more per-test terrain patches from this lane. lane-test-world moves GameTests to a flat world.
- Next: SPEC 1.1 timing table after lane-combat-core merges. No other 2.4/2.5 item remains that does not need it. Lane is idle until then.
