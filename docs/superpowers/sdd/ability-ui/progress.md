# Lane ability-ui: progress

## Resume point
T1-T5 code done (unit 2889/0). T6 (UI screenshot mode `run_showcase.sh ui`) running. Then: lane reviews shots, full GameTest run, merge origin/dev, READY.

## Tasks
- T1 core loadout model, packets, server rules, client prediction, tests: DONE (e42b4f2; unit 2863/0; GameTests 1587 run, 1 required failure earthwaveearthelevatorgrindsupthefaceandsetsaledge, not this lane, to check against dev). Deviations accepted: per-element `custom` flag stops fillDefaults refilling a hand-arranged bar (cost: new abilities not auto-slotted there); LoadoutRules.reconcile; packets carry element names.
- T2 icons (61) + sheets: DONE (00c0571, 2 review rounds; lane viewed icons_16 after each)
- T3 bending bar, fast switch, stance, toast, config, keys: DONE (b243856). Deviation: bar overlay registered above AIR_LEVEL so gui.leftHeight already includes hearts/hunger/chi rows. Its 2 new GameTests not yet run.
- T4 icon wheel: DONE (6b40489). Radii 100 (one ring) / 96+140 (two rings, outer staggered) so the centre panel fits; scales down on small screens.
- T5 loadout screen + categories: DONE (9459e78). 61 roots: 31 attack, 8 defence, 8 mobility, 14 utility by hand; MASTER computed from requiredTier (12 roots).
- T6 UI screenshots: TODO
- Final: unit + GameTests green, merge origin/dev, READY

## Rulings
- R-UI-1: slot switch while a charge is held is refused (see brief). Cost if wrong: one extra beat to switch.

- R-UI-2 (coordinator addition, fight-feel SPEC 2.5): in the Avatar State, MODIFIER + scroll steps the bar
  ELEMENT (fire, water, earth, air, only elements the Avatar bends) instead of the slot; the new element's active
  slot is equipped on the same frame (client prediction, one packet). MODIFIER + 1..5 and stance scroll still pick
  slots. Reason: keeps the per-element loadouts (no special mixed bar to persist or explain), one notch = one element
  switch, 0 ticks of menu. Rejected: a mixed 4+1 bar in the Avatar State, because its slot contents would need a
  second persisted loadout and would change under the player's fingers when the state starts and ends.
  Cost if wrong: the Avatar cannot scroll slots with Alt while glowing (Alt+1..5 still works).

- T1 review finding (fixed in T3): ackSeq is persisted but the client seq counter restarts each session, so after a relog every prediction looks acked. Client seeds its counter from the synced ackSeq.
- T1 review note: Avatar setBarElement to a bar whose active slot is empty leaves the old equipped; reconcile then moves the bar back. T3 makes the client skip such elements when cycling.

## Open findings
- Icons still soft at 16 px (lane review round 2): leg_forms (rough kick), ice_breath (thin snowflake), earth_armor (bands read as a striped shirt), air_shield (faint inner swirls).
