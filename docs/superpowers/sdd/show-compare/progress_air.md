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

## Combat-core hookup

Branch lane-show-air with lane-combat-core merged. Commits: the timing rows, the swipe clash body and their tests (feat(air): air timing rows from the clips and tuning, swipe fan registers as a clash body), the GameTest fix, then the strips.

1. Timing table, one source. AttackTimingTable air rows are no longer typed numbers: `air(m, path, class, gated)` takes the windup from `AirClips.strikeTicks(id)` (the strike keyframe of the ability's release clip, in whole ticks, the same value as `Abilities.ANIMATIONS.strikeTicks`) and the recovery from `AirTuning` (the cooldown). Light rows: blast 3 t / 8, kick 4 / 12, ball 6 / 16, swipe 4 / 14, redirect 3 / 30, stance 3 / 60 (now LIGHT, it is a counter), aircupressure 3 / 20, catch 3 / 30, blades 3 / 5, staff blades 6 / 5. All light rows cancel after 5 t, so the 5 t blades cooldown equals its cancel point. Heavy and ultimate rows follow the clips too (bomb 6, shockwave 14, explosion 15, tornado 19, wake 7). Light release clips stay under 1.0 s (AirClips.LIGHT_RELEASES). Test: `AirTimingRowsTest` pins every air row to the AirClips strike tick and the AirTuning cooldown, counters to 2-4 t, and the gated light attacks. `TimingValidator` still lists the air lights whose gap is outside 8-13 t (blades 5, swipe/ball/redirect above); those are show numbers, not table errors.
2. Buffer and cancel point. The gate is generic: `CUseAbilityPacket` asks `CastGate` for every player press and any ability with a gated table row is locked until its cancel point and buffered for the last 4 ticks. Air lights with `gated = true` (blast, kick, ball, swipe, redirect, blades, staff) therefore use it with no air code. Utility, movement and defence rows stay ungated.
3. Clash registry. Before: blast, kick, ball, blades and the staff crescent registered through `ClashSources` (air projectile, profile row present); the swipe and its redirect crescent never did because `ClashSources.eligible` skips every deflecting air current. After: `ability/air/AirClash` registers a deflecting current through the public `ClashRegistry.register` hook from `AirProjectileConstruct.launch`, with the swipe profile (strength scaled by its power) and a contact radius of its own hit half width (`hitRadius + halfWidth`, 1.8-3.3, so the 3.6-6.6 wide fan meets a shot anywhere across its width; the registry's contact shape is a sphere, so the fan also meets shots up to that far above or below it). The fan no longer absorbs a moving fire shot on its own (`AirClash.leavesToClash`: moving profiled non-air constructs go to the registry); a slow or still fire shot and every air current of another bender are handled as before. `air_swipe_redirect` is a 3 tick catch at the hand and spawns no body, so it has nothing to register; it still returns incoming shots by `AirForce.returnToSender`. `air_ball_levitate` has no profile row (it carries things, not a shot). No shared combat-core file was edited. GameTests (`AirCombatHookupGameTests`): a swipe meets a fire shot and both are destroyed mid-way; every air shot registers a body.
4. Element switch (2.5, lane-ability-ui). Not changed. `CSetBarElementPacket.setBar` switches the bar element in the same server tick (0 menu ticks, limit 4) and the big move key then runs that element: GameTest `switchingTheBarElementInTheAvatarStateIsFastAndTheBigMoveUsesIt` (air bar, switch to water, key B, the water carry moves the target). Passes.
5. Evidence (10 fps strips, one frame every 2 ticks, JPEG q80, under docs/superpowers/evidence/air/): air_blades_primary_tap, air_swipe_primary_full, air_kick_groundV, air_bomb_primary_full (recorded with the stock camera, caster 25-45 percent of the frame height; the swipe scene's own framing is a close-up that cuts the caster at the left edge), avatar_bigmove_air and avatar_bigmove_water (the scene camera is 10.5 blocks out and makes the Avatar 20 percent of the frame, so the frames are cropped to 1120x540 around the Avatar and target: caster about 27 percent). Weak: the Avatar State rings hide the Avatar's body for the whole big move; the water carry leaves the crop on the right in the last ticks; the bomb dust hides the caster for about 8 ticks.

## Round after batch 68

Merged origin/dev first (fast-forward). Evidence under docs/superpowers/evidence/air/ (10 fps strips, one frame every 2 ticks, JPEG q80, width 1600; the big-move strips are cropped around caster and target so the caster is 25-70 percent of the frame height).

1. Water carry reads as water. The stream, the windup sweep, the body wrap, the link and the wake now use the water lane's blue ramp (`VfxRamp.WATER`, drawn by the liquid ribbon renderer: blue body, white foam on the edges, bright core), 0.2-0.32 wide (the renderer doubles it, so a stream about 0.6 thick). White stays on the ground splash rings only. Legs and trunk are wrapped, the head stays clear. Strip: blue stream with white foam edges from the hand to the target, wrap round its legs, caster and arm pose clear; the target leans over during the carry (unchanged pose).
2. Avatar State aura during a big move. `AvatarStateVfx.bigMove(player, on)` re-sends the held aura while a move runs (windup to release, every exit): the three dust ribbons run low and far out (radius SHELL + 0.9, y 0.15-0.55, width 0.1, fainter), the foot ring is wider and fainter, the shell fainter, the fire ring (all-element Avatar) is a thin faint ring at the feet, the water ring sits higher. The look otherwise is unchanged and comes back at the end of the move. Strips (water, air): body, head and the raised arms are clear for the whole move; the thin gold fire ring still shows as a line at foot level, and the orbiting rock and fire blobs still pass the body. Earth contact sheet only checked for the ring change (pin not worked on).
3. Swipe scene camera. The air_swipe take's camera is `AirTakeCameras` (not NpcScenes); it now stands further back (4.5, 2.0, -1.5, look 0, 1.0, 3.5) and yields to SHOWCASE_CAMERA when that is set. Strip: the whole caster including feet is in frame at the left (about 45 percent of frame height) and the target row stays in frame to the right; the crescent crosses to the targets.
4. Alt+scroll on the client path, no lane-ability-ui change. `BendingInput.onScroll` is public and takes a plain Forge event, so UiShotDriver (target `ui`) now sets the modifier key down and calls it with a scroll event in a recorded client while the Avatar is in the Avatar State (entered through the integrated server). Result in `run/showcase/_status.json` notes: `alt_scroll: inAvatarState=true canceled=true bar AIR -> FIRE OK`, and the client state still says FIRE 10 ticks after the server sync. A pure JUnit test of the handler is not possible without changing their code (the handler reads Minecraft, KeyBinds and a private element order); BendingBarMath.step and LoadoutRules.setBarElement are already unit tested.
