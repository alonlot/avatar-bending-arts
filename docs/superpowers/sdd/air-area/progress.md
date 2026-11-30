# SDD ledger: lane-air-area (Plan 4B Tasks 15, 16, 17, 21, 23)

Branch `lane-air-area` from `origin/lane-air` 8436a94 (Air Blast, Ball, Shield present), cloud session.
Coordinator: session_01RfGAouYW6XPdgB7P1aKzJR. Binding: `docs/superpowers/sdd/LANE_RULES.md`,
`docs/superpowers/sdd/phase-4/4B_DRIFT.md`. Plan: `docs/superpowers/plans/2026-10-02-phase-4-air-b-abilities.md`.
Owns: Air Bomb, Breath of Wind, Directed Funnel + AirFunnelConstruct, Tornado + AirVortexConstruct,
Concussive Wake; LapCounter, WakePower.

## Resume point (PAUSED by coordinator 2026-11-30 ~22:10 UTC)

Done (pushed):
- All five families implemented: fee988b, 2edf9cd, 82ab0b9; dev merged bdf70b44; look pass db8ca0e5.
- JUnit 2011/0 at db8ca0e5. GameTests: all 24 air-area tests green, each proven red by its
  sabotage line (scratchpad sabotage.py sets 1 and 2). Evidence JPEGs for all five families in
  docs/superpowers/evidence/air/ (air_bomb*, breath_of_wind, directed_funnel*, tornado*, concussive_wake*).
- Judgement (from the sheets): gameplay right in all five. Looks: Air Bomb and Breath of Wind
  good; returning-wind cyclone good (caster visible); tornado funnel reads, core still a bit bright;
  Concussive Wake body silhouette still faint (weakest look).
- F-1 ruled by the coordinator: bracket scrolls filed ADEPT (npc-avatar 088d2232, now on dev).

In flight when paused (committed as WIP, NOT verified: not compiled, no tests run):
- Review-fix sub-agent was stopped mid-work. WIP commit holds its partial edits for review findings
  (from an Opus review of bdf70b44): 1 funnel re-aims fireball power, 2 per-shot damage dedupe,
  3 funnel wall clip, 4 no pearl/hook feeding and no trident re-own, 5 ride climbs only on a face,
  6 shockwave leap only from the ground, 7 merge ignores spectators, 8 one funnel per bender anywhere,
  9 oneFunnelAtATime asserts the recast, 10 vortex saves edit budget and plays birth once,
  11 wake curtain timer, 12 wake body look. Which of these are complete is UNKNOWN.

Exact next step on RESUME:
1. `git diff db8ca0e5 HEAD` and review the WIP fixes item by item against the list above; finish
   the missing ones through a sonnet sub-agent (owner rule), with red-then-green tests.
2. Merge origin/dev (brings 088d2232 scroll ruling and lane-air 2f949192 with
   docs/superpowers/sdd/phase-4/AIRLOOK.md); rebase the family looks onto AirVfx/AirLook public
   methods where AIRLOOK provides them (column for tornado/funnel, shockRing/compressedRing for the
   wake), keeping AirAreaVfx meshes only where nothing equivalent exists.
3. ./gradlew test + runGameTestServer green (confirm everyElementScrollTeachesItsFamilyAtItsTier
   passes); re-record changed families; update evidence; send READY TO MERGE lane-air-area <commit>.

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
