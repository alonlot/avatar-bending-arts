# SDD ledger: lane-air-area (Plan 4B Tasks 15, 16, 17, 21, 23)

Branch `lane-air-area` from `origin/lane-air` 8436a94 (Air Blast, Ball, Shield present), cloud session.
Coordinator: session_01RfGAouYW6XPdgB7P1aKzJR. Binding: `docs/superpowers/sdd/LANE_RULES.md`,
`docs/superpowers/sdd/phase-4/4B_DRIFT.md`. Plan: `docs/superpowers/plans/2026-10-02-phase-4-air-b-abilities.md`.
Owns: Air Bomb, Breath of Wind, Directed Funnel + AirFunnelConstruct, Tornado + AirVortexConstruct,
Concussive Wake; LapCounter, WakePower.

## Resume point

- Merged origin/dev and origin/vfx-engine (toolkit usable per its progress.md) into the branch.
- All five families coded (fee988b, fix 2edf9cd). JUnit 1956/0. runGameTestServer: all 24 new
  GameTests pass; each was proven red by its named sabotage line (two sabotage runs, set 1 and set 2
  in the session scratchpad `sabotage.py`). Remaining GameTest failures are not ours (see findings).
- BLOCKED on a coordinator ruling: scroll tier vs R-BRACKET-TIER (finding F-1).
- NEXT: record all five (in progress), judge, iterate looks; evidence JPEGs; READY per family.

## Families

| Task | Family | Code | JUnit | GameTests | Anim | VFX | Evidence | Ready |
|---|---|---|---|---|---|---|---|---|
| 15 | Air Bomb | done | 6 | 8 green, red-proven | existing clips; armed pose id | AirAreaVfx bomb* | v1 recorded | - |
| 16 | Breath of Wind | done | 4 | 5 green, red-proven | existing clips | breath cone mesh, amplify/twisting rings | pending | - |
| 17 | Directed Funnel | done | 4 | 4 green, red-proven | existing clips | barrel cone+rings, vortex | pending | - |
| 21 | Tornado | done | 5 | 4 green, red-proven | existing clips | vortex bands+arcs+dust | pending | - |
| 23 | Concussive Wake | done | 5 | 3 green, red-proven | existing clips | body WALL curtain, palm burst | pending | - |

## Rulings

- Ruling AA-2 (Air Bomb): the arming cast must not play the landing fling. Arming emits its cast
  look through a player emitter keyed to the animation-only id `avatarbending:air_bomb_armed`
  (bound windup/loop = the bomb's, "release" = the compressing loop, strike 0), so the client holds
  the compressing pose while armed; the landing broadcasts RELEASE for `air_bomb` (the fling) at the
  landing; an unspent window broadcasts RECOVER. Cost if wrong: the fling plays at arming (plan text).
- Ruling AA-3: every effect of these families lands on the release clip's strike keyframe
  (R-AIR-STRIKE, as Air Blast): channels (breath, returning wind, ride, armed shockwave leap) start at
  the release so a re-press can end them, but act from `age >= strikeTicks`; one-shots use
  `AirCast.atStrike`. Sustained anticipation looks (the explosion's gather) use `startAnchored`, which
  is never a cast start. Cost if wrong: effects a few ticks early/late.
- Ruling AA-4: air constructs render with the vfx-engine `ConstructVfxRenderer` instead of the no-op
  renderer (one line per type in `client/air/AirConstructRenderers`, including lane-air's
  AIR_PROJECTILE): anchored meshes (funnel barrel, vortex bands, the wake's body curtain) are drawn
  only by that renderer. With no meshes it draws nothing, so lane-air's currents look the same.
  Cost if wrong: one line back.
- Ruling AA-5: recorder staging profiles appended (append-only, like the creatures lane):
  `ledge` (Air Bomb PRIMARY: stand on a 4-block ledge, step off after the release) and `circle_walk`
  (Concussive Wake: hold for 150 ticks while walking 3 circles, ending facing the dummies; its take
  is labelled `laps`, the standing tap is kept). Cost if wrong: recorder-only.
- Ruling AA-6 (Tornado): the tap's hop starts `HOP_LEAD` = 6 ticks before the strike keyframe so the
  roundhouse lands at the top of the hop (canon: the kick is thrown from the air); the vortex /
  tornado spawns on the strike. Cost if wrong: timing only.
- Ruling AA-1: this lane's looks live in `ability/air/AirAreaVfx.java` (new class, composes the
  public `AirVfx` vocabulary plus vfx-engine meshes with the AIR ramps), not appended to `AirVfx`,
  so lane-air's own appends to `AirVfx` never conflict with ours. The 7 base looks are untouched.
  Cost if wrong: a later move of a few methods into AirVfx.

## Open findings

- F-1 (BLOCKER, ruling asked 21:15): `ElementScrollGameTests.everyElementScrollTeachesItsFamilyAtItsTier`
  fails once Tornado / Concussive Wake register: AirTuning (lane-air R-BRACKET-TIER) says ADEPT,
  `ElementScrolls` (npc-avatar) files their scrolls MASTER, which keeps them out of chests
  (`elementChestTablesRollOnlyTheirTierAndNeverMaster`). Filing them ADEPT breaks the chest test,
  so it was reverted. Will hit Air Blades, Scooter, Spout, Projection too.
- F-2 (not ours): GameTests failing on this branch and owned elsewhere: `CreatureGameTests
  aDrivenBisonTakesOffClimbsThenSinksAndLands` and canal lock `canalLockFallsBackWhenBentAgain`
  (position-sensitive, listed in integration progress), `earthFistsHitsTheWallFaceOnPositiveZ` (1 of
  4 runs), `aWallRunClimbsAFacedWallAndHopsOverTheTop` (2 of 4 runs), `hamaScrollRefusesWhen...` (1 of 4).
  Adding GameTests shifts every plot (the known position sensitivity).
- F-3 Air Bomb v1 recording: the landing fling did not play because AirChannels' end broadcasts
  RECOVER after the channel's own RELEASE; fixed by sending the RELEASE one tick later. The dome was
  an opaque glass bubble; now a faint 5-tick pressure front. Re-recording.
