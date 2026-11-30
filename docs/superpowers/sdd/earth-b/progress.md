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

## Families
| Task | Family | Agent | State |
|---|---|---|---|
| 10 | slab_shackles | A | dispatched |
| 8 | earth_gauntlet | A | queued |
| 11 | mire | B | dispatched |
| 15 | sand_spout | B | queued |

## RESUME POINT
2026-11-30: branch created and pushed; worktrees and agents being set up. If agents are gone: check
branches earth-b-a / earth-b-b for commits, merge finished families into lane-earth-b, re-dispatch the rest.
