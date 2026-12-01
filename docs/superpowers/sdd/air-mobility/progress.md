# SDD ledger: air mobility split (lane-air-mobility)

Branch `lane-air-mobility` from `origin/lane-air` 8436a94 (Air Blast, Ball, Shield done there); merged
`origin/dev` f912744 and `origin/vfx-engine` (clean merge, toolkit usable per vfx progress.md).
Scope (coordinator): Plan 4B Task 14 Wind Run, 19 Air Scooter, 20 Air Spout + CloudPlatformConstruct,
24 Spiritual Projection, 26 Unassisted flight + poses. Owned: AirMotion, FloatGrants, HoverMath,
ProjectionMath, AirFlight. Binding: LANE_RULES.md, phase-4/4B_DRIFT.md.

## Resume point
PAUSED by the coordinator (owner order) at 2026-11-30 ~22:25. State at the pause:
- In flight: nothing. A final verification recording of all five families on the merged tree was
  stopped mid-run (no new evidence from it; the committed JPEGs are from the passes before the merge).
- Not yet sent: READY TO MERGE.
- Exact next step on RESUME: (1) merge origin/dev (lane-air 2f949192 AIRLOOK.md + the foundation fix
  commit: AirForce.mayAffect, Avatar State, levitation gravity); (2) per the owner rule (coding by sonnet
  sub-agents) brief a sonnet agent to move AirMobilityVfx onto the AirLook/AirVfx public methods where
  AIRLOOK.md says (column() for the spout, vortexShell for spheres), keeping the recorder-verified looks;
  (3) `./gradlew test --rerun` + runGameTestServer; (4) re-record
  `wind_run,air_scooter,air_spout,spiritual_projection,air_flight`, refresh evidence; (5) READY TO MERGE.

- DONE: Tasks 14 Wind Run, 19 Air Scooter, 20 Air Spout + CloudPlatformConstruct, 24 Spiritual Projection,
  26 Unassisted flight + poses. Each: gameplay, JUnit definition test, GameTests, VFX (AirMobilityVfx +
  vfx-engine meshes), clips (existing Baguazhang clips, judged in the recorder), sounds by name (cue rows).
- Merged origin/lane-air and origin/dev (showcase conflicts resolved keeping every lane's staging).
- Verified on the merged tree: `./gradlew test --rerun` 2174 tests, 0 failures; runGameTestServer: all air
  GameTests pass, 1 failure not in air code (earth `slabShacklesEarthSinkingForcesTheTargetDown`, from dev).
  Earlier runs also showed the known bison test and one `bloodbendingServerFlagRefusesEvenAtFullMoon` flake
  (did not recur).
- NEXT (if reopened): polish items under Open findings; the air spec's air surfing / windsurfing remain
  deferred (R-SURF).

## Rulings
- Ruling R-MOB-VFX: the mobility looks live in `ability/air/AirMobilityVfx`, composed only from AirVfx's
  public vocabulary (+ vanilla splash/cloud sprites), not appended to AirVfx: lane-air appends to AirVfx in
  parallel and the same lines would conflict. Cost if wrong: move the methods into AirVfx at integration.
- Ruling R-MOB-LANG: my lang keys go at the START of the air ability block (before air_blast); lane-air
  appends at its end, so the two never touch the same lines. Cost if wrong: none (key-by-key merge).
- Ruling R-SCOOTER-VEHICLE (deviation from the plan's attribute ride): the scooter is a real vehicle
  (`entity/air/AirScooterConstruct`), steered by the rider's own client like a boat (walk keys + look),
  the bender standing on it (`shouldRiderSit` false). Why: a velocity-driven hover overwrites the
  client's horizontal momentum every packet, and airborne players accelerate with flyingSpeed, not the
  movement-speed attribute - the plan's ride could not be fast AND above the ground. The vehicle gives
  the canon read (standing on a spinning ball, carried over water, a passenger behind on the same
  ball). The game logic (life, cutting, the invention hook) stays in the channel so GameTests drive it.
  FloatGrants.SCOOTER is no longer needed (a vehicle with no gravity is never "floating"). Cost if
  wrong: vehicle-move corrections under heavy lag (vanilla's boat behaviour).
- Ruling R-CANNONBALL-OFFENSIVE: wind_run stays NON_OFFENSIVE (a run keeps the passive state); the
  cannonball recast calls AirLinks.markAttacked itself. Cost if wrong: none.
- Ruling R-SHOWCASE-MOTION: the recorder gets scripted movement for mobility takes (append-only:
  `showcase/ShowcaseMotion` (pure, tested), `client/ShowcaseMotionDriver`, `ShowcaseMobilityStage`
  profiles water_ahead / close_dummy / timber_ahead; two small hooks: ShowcaseStage.stage calls
  ShowcaseMobilityStage.apply, the director keeps recording for the script's minFollow and exposes
  currentTake / ticksSinceRelease). Runs circle LEFT (Baguazhang circle, stays in the locked camera).

- Ruling R-MOB-GLIDE: the glide pose is bound (R4B-POSES) but NOT broadcast by AirFlight: 4A's
  client GlidePoseAnimator already plays air_glider_glide from the synced gliding flag; a server
  broadcast would restart it on every viewer. Only the flight pose is broadcast. Cost if wrong: none.
- Ruling R-SPIRIT-LOOK: the projected spirit has its own entity renderer (a translucent, glowing,
  pale-blue copy of its owner on the vanilla player model, inner skin layer only, back faces culled)
  instead of a particle look: the spec's "the projection itself drifts" needs a figure. Cost if
  wrong: none (client only).
- Ruling R-SCOOTER-SNEAK: a sneak held AT THE MOUNT (the wheel's cast key) cannot dismount the ball
  (synced lock on the ball, Forge EntityMountEvent cancelled); it opens after the sneak has been let go
  for 4 server ticks (a riding client re-sends a held sneak every tick). Found by the recorder: the
  wheel was dismounted the instant it formed. Cost if wrong: a rider holding sneak through the mount
  must let go once before sneaking off.
- Ruling R-WALLRUN-PROBE: the wall run detects the wall with a collision probe ahead of the body
  (AirMotion.wallAhead), not only horizontalCollision: a server never sees the collision once the
  client is pressed against the wall. Found by the recorder (the plan's version never climbed).
- Ruling R-MOB-MESHES: mobility looks use the vfx-engine meshes (SHELL/RING/CONE/CRESCENT, AIR ramp)
  for the bodies of wind (wake cone, cannonball sphere, scooter ball, wheel, spout column, board, cloud);
  the scooter ball and the cloud platform use client.ConstructVfxRenderer so their anchored meshes draw.
  Particles alone were invisible against the daylit arena (pass 1).

## Open findings
- lane-air: `air_projectile` still registers NoopRenderer; any mesh anchored to an air current would
  not draw (none today). Tell lane-air if they add meshes to AirVfx.flight.
- ShowcaseRoster.PROFILES is a Map.of with exactly 10 pairs (its maximum) after the lane-air/dev merges:
  the next lane to add a profile must switch it to Map.ofEntries.
- Not verified: the first-person spirit camera (SpiritCameraHandler) and the scooter under real network
  lag (vehicle-move corrections) - the recorder is a single-player third-person client.
- Polish candidates: a richer scooter ride pose (hand trailing, counter-rotation), spout arms lower (past
  the hips), the wind-run wake cone lighter at its root, the cloud less bubble-like.
- runGameTestServer on the merged tree: earth `slabShacklesEarthSinkingForcesTheTargetDown` ("nothing drops")
  fails; it came from dev and touches no air code.
- Known unrelated GameTest failure on dev: CreatureGameTests aDrivenBisonTakesOffClimbsThenSinksAndLands
  (lane-creatures, position-sensitive; integration ledger 20:31).

## Evidence and judgements
Recorder sheets under `docs/superpowers/evidence/air/` (index = every variant; caster = pose close-up).
Recorded with `build_scripts/showcase/run_showcase.sh wind_run,air_scooter,air_spout,spiritual_projection,air_flight`
(scripted motion: ShowcaseMotion). Seven passes; each judgement below is from the final passes.

- **Wind Run** (`wind_run.jpg`, `wind_run_cannonball.jpg`, `wind_run_caster.jpg`): the run reads - body
  pitched forward in a long stride, arms trailing low, a cone of wind visibly streaming BEHIND the runner
  (spec: "a wind current generated behind the runner"), grit off the heels. The held run's recast cannonball
  is a clear sphere of wind that hits dummy 1 and throws it high. Wall run climbs the 5-block wall and steps
  onto its top; water run stays on the surface with spray. Weak: the wake cone is heavy/opaque at its root;
  the wall-run arm cut is not readable at this camera distance.
- **Air Scooter** (`air_scooter.jpg`, `air_scooter_wheel.jpg`, `air_scooter_caster.jpg`): the bender stands
  on a visible spinning ball of air (shell + counter-rotating orbit) ~0.8 above the ground and carves a
  fast circle; held still, the ball lifts and holds in place; the passenger husk rides behind on the same
  ball; the air wheel is a big rolling sphere round the body that cut the oak trunk and shouldered a dummy.
  Weak: the standing ride pose is plain (hand trailing / counter-rotation subtle); the ball is small on screen.
- **Air Spout** (`air_spout.jpg`, `air_spout_column.jpg`, `air_spout_board_caster.jpg`, `air_spout_cloud.jpg`):
  the column is a cone of wind with spinning lips from the ground to the soles, the bender feet together,
  turning slowly on the column's axis with circling arms (canon: Roku) - arms circle at chest height more
  than "past the hips". The board is a spinning disc under the feet with a surfer's stance, riding ~1.2
  above the ground and over the back wall. The cloud platform is a soft white cloud mass hanging in mid-air
  for 30 s (it read as glassy bubbles at first; softened). Weak: cloud still a little bubble-like up close.
- **Spiritual Projection** (`spiritual_projection.jpg`, `_index`, `_caster`): the body folds into seated
  meditation and then does not move at all; a pale, glowing translucent copy of the bender drifts out
  through the dummies and the back wall, shedding motes of light. Reads as Jinora's projection. The
  locked recorder camera does not follow the spirit (in play the owner's camera rides it - not verified
  in a first-person client).
- **Unassisted flight** (`air_flight.jpg`, `air_flight_caster.jpg`): a survival airbender with all 36 tiers
  double-taps jump, rises high and circles in the upright flight pose (legs loosely together, arms out
  and low - Zaheer hovering), then comes down. The flight aura is deliberately faint.
- Sound: every cue plays by name through AirCueTable rows that already existed; the recorder runs with
  sound off (no OpenAL in the container), so no sound was heard. Not verified by ear.
