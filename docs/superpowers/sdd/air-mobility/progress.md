# SDD ledger: air mobility split (lane-air-mobility)

Branch `lane-air-mobility` from `origin/lane-air` 8436a94 (Air Blast, Ball, Shield done there); merged
`origin/dev` f912744 and `origin/vfx-engine` (clean merge, toolkit usable per vfx progress.md).
Scope (coordinator): Plan 4B Task 14 Wind Run, 19 Air Scooter, 20 Air Spout + CloudPlatformConstruct,
24 Spiritual Projection, 26 Unassisted flight + poses. Owned: AirMotion, FloatGrants, HoverMath,
ProjectionMath, AirFlight. Binding: LANE_RULES.md, phase-4/4B_DRIFT.md.

## Resume point
(updated per family, newest last)
- All five families are coded with JUnit definition tests and GameTests (Tasks 14, 19, 20, 24, 26).
- Recording passes 1-4 done (see Evidence); fixes from each pass are in.
- NEXT: judge pass 4 sheets, record the flight take, full test + runGameTestServer, commit evidence,
  READY TO MERGE.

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
- Known unrelated GameTest failure on dev: CreatureGameTests aDrivenBisonTakesOffClimbsThenSinksAndLands
  (lane-creatures, position-sensitive; integration ledger 20:31).

## Evidence and judgements
- (pending)
