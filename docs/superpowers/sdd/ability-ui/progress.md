# Lane ability-ui: progress

## Resume point
Brief written. Next: T1 (core model + packets) and T2 (icons) in parallel.

## Tasks
- T1 core loadout model, packets, server rules, client prediction, tests: TODO
- T2 icons (61) + sheets: DONE (00c0571, 2 review rounds; lane viewed icons_16 after each)
- T3 bending bar, fast switch, stance, toast, config, keys: TODO
- T4 icon wheel: TODO
- T5 loadout screen + categories: TODO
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

## Open findings
- Icons still soft at 16 px (lane review round 2): leg_forms (rough kick), ice_breath (thin snowflake), earth_armor (bands read as a striped shirt), air_shield (faint inner swirls).
