# SDD ledger: lane-earth-b (earth abilities split B)

Branch `lane-earth-b` from origin/lane-earth 8bc99e9 (cloud session, Linux). Scope: Plan 3B Task 8 Earth
Gauntlet, Task 10 Slab Shackles, Task 11 Mire, Task 15 Sand Spout, every variant and transformation the
earth spec lists. Coordinator: session_01RfGAouYW6XPdgB7P1aKzJR. Binding: LANE_RULES.md,
phase-3/ability-brief.md, phase-3/hard-rules.md (Windows paths / heavy.py superseded).

## Process
- Controller (this session) + two implementer agents in git worktrees, one Gradle process each
  (container limit 2): agent A `/home/user/wt-earth-b-a` branch `earth-b-a`: Task 10 then Task 8 (the trap
  glyph reuses the rock cuff); agent B `/home/user/wt-earth-b-b` branch `earth-b-b`: Task 11 then Task 15.
  Recorder displays: A uses SHOWCASE_DISPLAY=:97, B uses :98.
- Controller merges each finished family into lane-earth-b, runs test + runGameTestServer, merges
  origin/dev, pushes, reports READY TO MERGE.

## Rulings
Ruling: LB-1 visuals stay in one `<Ability>Vfx` class per family (vfx-engine toolkit not yet declared usable
  on 2026-11-30) - cost if wrong: re-skin later.
Ruling: LB-2 lessons from the first Earth Fists recording apply to every family before it is recorded:
  source search must work when the caster looks level (fall back to the ground in front / under the
  caster); every hold must show visible charge feedback (rock/dust/sand gathering, squeeze) every tick or
  few ticks; every clip keys legs, body position (sink) and head: no straight-legged "zombie arm" poses -
  cost if wrong: a re-record round.

Ruling: LB-3 owner model split (LANE_RULES "Process", 21:00): the two running agents (started before the rule)
  finish their assigned scope (A: Earth Gauntlet; B: Mire rework + Sand Spout, already started). Every NEW
  sub-agent (fixes, re-dispatch, follow-ups) runs with model "sonnet"; this session only plans, reviews,
  integrates - cost if wrong: two families coded by the older agents.
Ruling: LB-4 every sheet recorded before dev aaea13af (camera fix) is re-recorded before acceptance;
  Slab Shackles' evidence is re-recorded at the end of agent A's run - cost if wrong: none.

## Families
| Task | Family | Agent | State |
|---|---|---|---|
| 10 | slab_shackles | A | merged e36a8b0, accepted (controller read primary_full_caster + closeup_shackles) |
| 8 | earth_gauntlet | A | in progress |
| 11 | mire | B | merged a994a2e7, ACCEPTED (controller read mire_primary_full_caster_front after camera fix: deep horse, dropped body, alternating low arms, held press) |
| 15 | sand_spout | B + sonnet fix | merged d645dc05, ACCEPTED (controller read sand_spout_primary_full_front: continuous twisting sand column floor-to-feet through the ride) |

## RESUME POINT
PAUSED 2026-11-30 ~22:40 by coordinator (owner order). All agents stopped, no builds running.
- DONE on lane-earth-b 802678e6 (pushed): Slab Shackles (also on dev via e623691), Mire (accepted), Sand Spout
  (accepted, ridden column fixed d645dc05). Unit 2064/0 at 8d9fe146.
- OPEN, not on lane-earth-b:
  1. Drop-count GameTests position-dependent ("nothing drops"): SlabShackles CloseOnACuffedTargetAndSettleBack +
     EarthSinkingForcesTheTargetDown (red on dev after plots moved), Mire mireTurnsTheGroundToQuicksand.
     Agent A's fix for Slab Shackles + Gauntlet tests (sealed stone box) is commit 85ba2554 on branch
     `lane-earth-b-wip-gauntlet` (pushed), NOT yet reviewed: check it counts only items from its own edit cells
     and still goes red with a real-drop mutation. Mire/Sand Spout drop tests: fix agent was stopped before
     committing anything (wt-earth-b-b clean at d645dc05).
  2. Earth Gauntlet (#4): branch `lane-earth-b-wip-gauntlet` bb7237b3 (pushed): d1737f62 "complete" per the agent,
     plus WIP bb7237b3 (EarthGauntletEarthWriting, RockBindingConstruct, earth_gauntlet.md). Not verified by the
     controller: no test run, no recording read.
- EXACT NEXT STEP on RESUME: (a) dispatch a sonnet agent in /home/user/wt-earth-b-a (branch earth-b-a = the WIP
  branch) to finish Earth Gauntlet from bb7237b3, review 85ba2554 against the drop-count rule, and fix the Mire
  and Sand Spout drop-count tests the same way (own-edit item count + sealed cells, red-with-mutation proof);
  test + runGameTestServer; record earth_gauntlet and re-record slab_shackles after the camera fix (LB-4);
  (b) controller reads the sheets, merges, runs full GameTests, sends READY TO MERGE.
2026-11-30 22:35: Sand Spout accepted (d645dc05). Open: drop-count GameTests position-independent (sonnet agent: Mire/Sand Spout in wt-earth-b-b; agent A: Slab Shackles), then Earth Gauntlet (agent A). READY after full GameTests green.
2026-11-30 21:55: Mire accepted + merged; Sand Spout merged, ridden-spout look being fixed (sonnet agent, wt-earth-b-b); agent A: fix shackles sinking GameTest, finish Earth Gauntlet. Not READY until our GameTest is green.
2026-11-30 21:15: Slab Shackles merged (e36a8b0) and reported. A on Earth Gauntlet, B on Mire rework then Sand Spout.
2026-11-30: branch created and pushed; worktrees and agents being set up. If agents are gone: check
branches earth-b-a / earth-b-b for commits, merge finished families into lane-earth-b, re-dispatch the rest.

## Verification log
- 2026-11-30 21:00 lane-earth-b e36a8b0 (dev 49d0da9 + Slab Shackles): unit 1935/0. GameTests twice: 3 failed
  both times, none earth-b: `BadgermoleGameTests.calmWearsOff`, `FlyingBisonGameTests.aDrivenBisonTakesOff...`,
  `EarthbentGateGameTests.gateStaysOpenWhileSomethingStandsInIt` (block at the gate cell is minecraft:water).
  Plain origin/dev 49d0da9 in a scratch worktree: calmWearsOff + bison fail there too (dev is red); the gate test
  passes on dev. Suspected cause (not proven): GameTest plots sit under natural terrain (R-INT-5); the added
  Slab Shackles tests shift the plot layout and the gate plot meets aquifer water through the open gate cell.
  Reported to the coordinator; owner lane-earth-world. Not hidden, not weakened.
- 2026-11-30 21:52 lane-earth-b a994a2e7 (+ Mire, Sand Spout): unit 1974/0. GameTests: 3 failed:
  `calmWearsOff` (badgermole, red on dev), `placedIceMeltsBackInAHotBiome` (water lane), and OURS
  `SlabShacklesGameTests.slabShacklesEarthSinkingForcesTheTargetDown` ("nothing drops"; agent B saw it twice too):
  suspected position dependence, sent to agent A to make position-independent. Bison and gate tests passed this run.
