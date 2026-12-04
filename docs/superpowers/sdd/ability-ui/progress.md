# Lane ability-ui: progress

## Resume point
READY sent after merging origin/dev (bfe6b3d): unit 2904/0, GameTests 1597 required passed. Next (if the coordinator asks): swap on drop instead of move; stronger stance dim; redraw soft icons (leg_forms, ice_breath, earth_armor, air_shield). No WIP branches.

## Tasks
- T1 core loadout model, packets, server rules, client prediction, tests: DONE (e42b4f2; unit 2863/0; GameTests 1587 run, 1 required failure earthwaveearthelevatorgrindsupthefaceandsetsaledge, not this lane, to check against dev). Deviations accepted: per-element `custom` flag stops fillDefaults refilling a hand-arranged bar (cost: new abilities not auto-slotted there); LoadoutRules.reconcile; packets carry element names.
- T2 icons (61) + sheets: DONE (00c0571, 2 review rounds; lane viewed icons_16 after each)
- T3 bending bar, fast switch, stance, toast, config, keys: DONE (b243856). Deviation: bar overlay registered above AIR_LEVEL so gui.leftHeight already includes hearts/hunger/chi rows. Its 2 new GameTests not yet run.
- T4 icon wheel: DONE (6b40489). Radii 100 (one ring) / 96+140 (two rings, outer staggered) so the centre panel fits; scales down on small screens.
- T5 loadout screen + categories: DONE (9459e78). 61 roots: 31 attack, 8 defence, 8 mobility, 14 utility by hand; MASTER computed from requiredTier (12 roots).
- T6 UI screenshots: DONE (cba0fe9, 2 rounds). Lane viewed bar_cooldown, switch_toast, stance, wheel_fire, wheel_water, loadout, loadout_avatar.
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

- Logic review (Opus reviewer, read-only): 3 bugs + 1 server gap (active-slot clear refilled by reconcile; Avatar bar switch to an element whose same-index slot is empty; stale static prediction across worlds; equip/assign not refused while charging). Fixed in c6b396c with unit + GameTests (also: stale equipped cleared by reconcile; spectators keep vanilla scroll/number keys).

## Open findings
- Assigning a card that is already in another slot onto an occupied slot moves it and drops the occupant (no swap). Seen in bar_cooldown.jpg (slot 3 empty after the shot driver put Lightning in slot 1). A swap would be friendlier.
- Stance hotbar dim reads faint in stance.jpg; the Stance label and underline are clear.
- Icons still soft at 16 px (lane review round 2): leg_forms (rough kick), ice_breath (thin snowflake), earth_armor (bands read as a striped shirt), air_shield (faint inner swirls).

## Evidence (T6)
Shots: `build_scripts/showcase/run_showcase.sh ui` (delete `run-showcase/saves/showcase` first: the world keeps the player's Avatar state). Driver: `showcase/client/UiShotDriver`. JPEGs in `docs/superpowers/evidence/ability-ui/`.
- Every hovered state (wheel slice, loadout card) comes from dev hooks (`RadialScreen.hoverSliceForShots`, `holdOpenForShots`, `LoadoutScreen.shotMouseX/Y`), not from a real cursor. The stance is set with `BendingInput.setStanceForShots`.
- `switch_toast.jpg`: the slot switch is real (`LoadoutClient.selectSlot(2)`), but the toast is wall-clock timed and software GL frames are slow, so it was re-armed (`showToast`) right before the captured frame.
- `bar_cooldown.jpg`: real cast of Lightning (200 tick cooldown) after assigning it to slot 1 (so slot 3 is empty); shot a few ticks after the cast, so the pie is mostly shaded.
- Found by the run: `BendingBarOverlay.Registration` and `ChiBarOverlay.Registration` collided in Forge's generated listener class and crashed the client at start; renamed to `BarRegistration`.
- Known: the key-hint panel can touch the switch toast while both show.
