# SDD ledger: lane-earth-a (Earth abilities split A)

Branch `lane-earth-a` from origin/lane-earth 8bc99e9. Cloud session
https://claude.ai/code/session_01RfGAosTkYgHNCHpG1viZWx. Coordinator session_01RfGAouYW6XPdgB7P1aKzJR.
Scope: Plan 3B Task 6 Rock Column, Task 7 Earth Wall, Task 9 Earthquake Stomp, Task 12 Earth Wave, each with
every variant and transformation of the earth spec. Implementer brief: `brief.md` (this folder).

## Resume point
- Worktrees: `/home/user/wt-earth-a-rc` (branch `earth-a-rc`, Rock Column then Earthquake Stomp) and
  `/home/user/wt-earth-a-ew` (branch `earth-a-ew`, Earth Wall then Earth Wave); one implementer each, merged
  into lane-earth-a by the controller after review of tests and contact sheets.
- Next: dispatch Rock Column + Earth Wall implementers.

## Shared work done by the controller
- 6e7e5b7 `ShowcaseStage.earthGround`: earth takes stage a bendable patchwork field (dirt, coarse dirt, stone,
  gravel, packed mud, two deep) from 3 behind to 13 ahead of the caster; the concrete distance marks move to
  x = -2 (caster's right, flush) because the marks on the line of fire were unbendable.
- dc425af `EarthCharging` + `EarthChargeTicker`: per-tick server callback while an earth ability is held (the
  server's own charge start), so a hold shows feedback in the world.

## Rulings
Ruling: EA-1 lane-earth-world (gate block, chute pad) is NOT merged yet: its head is a WIP structure checkpoint and
  its clean feature commit 28dac25 registers 14 scroll items that ruling N-5 forbids. Abilities call
  EarthPulses.deliver (generic); the gate/pad GameTests wait until dev (or a clean world commit) has the blocks -
  cost if wrong: those two GameTests land later.
Ruling: EA-2 charge feedback is an interface (`EarthCharging`) and a separate ticker, not a new method on
  `EarthAbility`, so lane-earth's file is untouched - cost if wrong: one adapter if lane-earth builds its own.
Ruling: EA-3 (agreed with lane-earth 19:33) lane-earth's Earth Fists fix adds the canonical
  `protected void chargingTick(ServerPlayer, int)` on EarthAbility and the one ticker. When it is merged here,
  delete `EarthCharging` and `EarthChargeTicker` (dc425af) and drop `implements EarthCharging` from the family
  roots; their public `chargingTick` overrides then bind to lane-earth's method - cost if wrong: double feedback
  per tick until removed.
