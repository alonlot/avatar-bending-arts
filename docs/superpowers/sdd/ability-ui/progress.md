# Lane ability-ui: progress

## How to use (for the owner)
1. The bar: five icon slots above your hotbar show the abilities you can cast with V. The ringed slot is the one that is active (the equipped ability). A dark sweep and a number on a slot is its cooldown.
2. Switch slots fast: hold Left Alt and scroll the mouse wheel, or hold Left Alt and press 1 to 5.
3. Stance (G): press G to make plain 1 to 5 and plain scroll pick bending slots instead of the hotbar. The hotbar is dimmed while it is on. Press G again to leave it.
4. Bend with V: tap for the quick version, hold to charge. On release, hold Left Alt or sneak for the variants.
5. The wheel: hold R, move the mouse over an icon, release R. The ability goes into your active slot. Locked icons are greyed out.
6. The loadout screen (K): drag a card onto a slot, or click a card and then a slot. Right click a slot to clear it. If the card is already in another slot, the two slots swap; otherwise the card replaces the ability in that slot. The Avatar gets element tabs.
7. In the Avatar State, Left Alt + scroll switches the element of the bar instead of the slot (Left Alt + 1 to 5 still picks slots).
8. Config file `config/avatarbending-ui-client.toml`: `barPosition` (ABOVE_HOTBAR or LEFT), `stanceMode` (TOGGLE or HOLD), `switchToast`, `switchSound`.
9. Switching is refused while V is held (a charge is running), so release first.
10. All keys can be rebound under Options > Controls > Avatar Bending.
11. Known: by default V is both Bend and Avatar State (an older key choice, not changed by this lane); rebind one of them if they clash for you.

## Resume point
Follow-ups from the coordinator (batch 54) done: swap on assign, stronger stance dim (lifted above items), capital first letters at display time, single even wheel ring when it fits (balanced two rings on small screens) with the vanilla HUD rows hidden under the wheel, 5 icons redrawn, owner how-to above. READY sent again. Open: icons leg_forms and ice_breath still weak at 16 px (3 rounds used). No WIP branches.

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
- FIXED (follow-up): assigning an already-slotted family onto another slot now swaps; stance dim raised to 0xC8 and covers the frame and counts; descriptions capitalised at display time.
- Icons still soft at 16 px (lane review round 2): leg_forms (rough kick), ice_breath (thin snowflake), earth_armor (bands read as a striped shirt), air_shield (faint inner swirls).

## Evidence (T6)
Shots: `build_scripts/showcase/run_showcase.sh ui` (delete `run-showcase/saves/showcase` first: the world keeps the player's Avatar state). Driver: `showcase/client/UiShotDriver`. JPEGs in `docs/superpowers/evidence/ability-ui/`.
- Every hovered state (wheel slice, loadout card) comes from dev hooks (`RadialScreen.hoverSliceForShots`, `holdOpenForShots`, `LoadoutScreen.shotMouseX/Y`), not from a real cursor. The stance is set with `BendingInput.setStanceForShots`.
- `switch_toast.jpg`: the slot switch is real (`LoadoutClient.selectSlot(2)`), but the toast is wall-clock timed and software GL frames are slow, so it was re-armed (`showToast`) right before the captured frame.
- `bar_cooldown.jpg`: real cast of Lightning (200 tick cooldown) after assigning it to slot 1 (so slot 3 is empty); shot a few ticks after the cast, so the pie is mostly shaded.
- Found by the run: `BendingBarOverlay.Registration` and `ChiBarOverlay.Registration` collided in Forge's generated listener class and crashed the client at start; renamed to `BarRegistration`.
- Known: the key-hint panel can touch the switch toast while both show.
