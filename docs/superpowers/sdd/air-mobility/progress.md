# SDD ledger: air mobility split (lane-air-mobility)

Branch `lane-air-mobility` from `origin/lane-air` 8436a94 (Air Blast, Ball, Shield done there); merged
`origin/dev` f912744 and `origin/vfx-engine` (clean merge, toolkit usable per vfx progress.md).
Scope (coordinator): Plan 4B Task 14 Wind Run, 19 Air Scooter, 20 Air Spout + CloudPlatformConstruct,
24 Spiritual Projection, 26 Unassisted flight + poses. Owned: AirMotion, FloatGrants, HoverMath,
ProjectionMath, AirFlight. Binding: LANE_RULES.md, phase-4/4B_DRIFT.md.

## Resume point
(updated per family, newest last)
- Wind Run: code + JUnit + GameTests (5/5 green in a full runGameTestServer; the only failure in that
  run was the known lane-creatures bison test). Recording pending.
- Air Scooter: code + JUnit green; GameTests written, not yet run. Recording pending.
- NEXT: record wind_run and air_scooter, judge, iterate; then Air Spout (Task 20).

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

## Open findings
- (none yet)

## Evidence and judgements
- (pending)
