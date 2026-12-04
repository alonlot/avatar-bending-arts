# Lane ability-ui: brief

Owner request (verbatim): "add the ability switchings faster and cleaner and the ability selection with visual gui".
Branch `lane-ability-ui` from `dev` 46f52fdb. Coordinator design decisions 1-7 are in force; changes below are marked "Ruling".

## Current state (read 2026-12-03)
- `client/KeyBinds`: V = BEND (hold/release via `ChargeInput`), R = WHEEL, Left Alt = MODIFIER. Sneak = SHIFT variant at release.
- `client/RadialScreen`: hold R, ring of text boxes, release sends `CEquipAbilityPacket(familyRoot)`. Release safety = `primitive/WheelInput` (+ `WheelInputTest`).
- `core/BenderState.equipped` is the ONE ability cast by V. `CBeginChargePacket` refuses a charge whose family is not the equipped one. Cooldowns are keyed by the cast id (root or variant), counted down on the server and, between syncs, on the client (`ChiBarOverlay.Ticker`).
- Sync: `BenderCapability.sync(player)` sends the full NBT (`SSyncBenderPacket`), applied on the client by `ClientSyncHandler`.
- Existing key defaults: V (bend), V (avatar_state, already a collision; not this lane's), R, Left Alt, X (mount_descend, collides with vanilla "load hotbar"; not this lane's), energybend unbound.

## Model (task T1, pure core + server)
- New pure `core/AbilityLoadout`: `slots: Map<Element, String[5]>` (family root ids, "" = empty), `activeSlot` (0-4), `barElement` (the element whose bar shows; the birth element by default), `ackSeq` (last client select seq the server processed). Persisted in `BenderCodec` under key `loadout` (absent in old saves -> defaults). Synced inside the normal NBT.
- `equipped` stays the casting source. Invariant (server): `equipped == slots[barElement][activeSlot]` whenever that slot is non-empty.
- `BenderState.equip(id)` keeps its signature; it now also places the family into the bar: if the id is already in a slot of its element, that slot becomes active; else it is written into the active slot. The element of an id comes from a static resolver `BenderState.setElementResolver(Function<String, Element>)` set by `Abilities.bootstrap()` (null-safe: no resolver = old behaviour). So the wheel, `/bending equip` and gametests stay coherent with the bar.
- Default fill (pure `LoadoutRules.fillDefaults(state, roots)`): empty slots of an element get learned family roots not yet in a slot, in registration order. Called by the server before every `BenderCapability.sync` (all learn paths sync).
- Packets (appended at the END of `Net`): `CSelectSlotPacket(int slot, int seq)`; `CAssignSlotPacket(Element element, int slot, String familyId)` (family "" clears); `CSetBarElementPacket(Element)` for the Avatar. Server validates (slot range, root, learned, element bent, not charging) and ALWAYS syncs back with `ackSeq = seq` (accept or reject), so the client reconciles.
- Ruling R-UI-1 (charge held): a slot switch while a charge is held is REFUSED (client ignores the input; server refuses if `chargeStart != null`). Reason: Left Alt is the modifier key and is legitimately held during a charge, so Alt+scroll cancelling a charge would destroy casts by accident. Cost if wrong: players must release before switching (one extra beat).
- Client prediction (pure `primitive/SlotPrediction`): on switch the client sets activeSlot + equipped locally on the same frame, remembers `pendingSeq`. `ClientSyncHandler` keeps the predicted fields when a sync arrives with `ackSeq < pendingSeq` (older sync in flight), takes the server's values once `ackSeq >= pendingSeq`, and drops a prediction older than 40 ticks.
- Switching never touches cooldowns (test).

## Client (T3 bar + input, T4 wheel, T5 loadout)
- Bending bar overlay: 5 icon slots (20 px) centred above the hotbar (above the chi/health rows using `gui.leftHeight/rightHeight`; config `barPosition = ABOVE_HOTBAR | LEFT`). Active slot ring in element colour; cooldown = dark sweep (clockwise from 12 o'clock) + whole seconds. Cooldown of a slot = max remaining over the family's ids; sweep fraction = remaining / max(seen max for that id, ability.cooldownTicks()). Hidden for non-benders, F1, spectator.
- Fast switch: MODIFIER + scroll (cancel `InputEvent.MouseScrollingEvent`), MODIFIER + 1..5 (consume `keyHotbarSlots[i]` clicks in `ClientTickEvent` START so vanilla never sees them). New key `key.avatarbending.stance` default G: toggles stance; in stance plain 1..5 and plain scroll select bending slots and the vanilla hotbar is dimmed (overlay above HOTBAR). Config `stanceMode = TOGGLE | HOLD`.
- Feedback: UI click sound (pitch 1.6, volume 0.35) and a toast (icon + name) above the bar, fade over 0.5 s, config `switchToast`.
- Wheel (replaces RadialScreen's drawing, keeps its WheelInput release logic): icons in element-coloured discs, hover scale ease over 3 ticks, open/close ease 3 ticks; >10 families -> two rings (inner 8 max). Centre panel: name, one-line description (`hint.avatarbending.<id>`), variant inputs (tap/hold/modifier/shift, from registry `resolve`), cooldown (s), chi cost. Not-learned families greyed with "Locked: <tier> - learn from a scroll or a teacher". Release over a learned slice -> equip into ACTIVE slot (via `CEquipAbilityPacket`, which now goes through `equip()` -> active slot). Pure `primitive/WheelLayout` (ring split, slice centres, hit test).
- Loadout screen (key K, `key.avatarbending.loadout`): cards grouped by category (pure table `ability/AbilityCategory` covering all 61 families: ATTACK, DEFENCE, MOBILITY, UTILITY, MASTER(= requiredTier MASTER)), search box, description + variant inputs on hover, lock state; drag a card to a slot or click card then slot; right-click a slot clears it. Avatar: element tabs, the chosen tab also sets `barElement`.
- Config: new CLIENT config file `avatarbending-ui-client.toml` (own class `config/BendingUiConfig`, in-memory safe getters like `VfxConfig`).
- Lang: keys added as one contiguous block at the end of en_us.json.

## Icons (T2)
`build_scripts/gen_ability_icons.py` (PIL, no external art): 32x32 PNG per family at `assets/avatarbending/textures/gui/abilities/<id>.png`; element disc (fire red-orange, water blue, earth green-brown, air pale yellow/teal), 1 px darker rim, bold glyph in white or dark, 2-3 tones, drawn at 4x and downsampled. Sheets at 32 px and 16 px in `docs/superpowers/evidence/ability-ui/icons_32.png`, `icons_16.png`. Every sheet viewed by the lane; unreadable glyphs redrawn.

## Evidence (T6)
UI shot mode: `-Davatarbending.uishots=<dir>` (`runShowcase -Pshowcase=ui` path in `ShowcaseBoot`) sets up a fire bender in survival, runs a cooldown, switches a slot (toast), opens the wheel with a hovered slice (fire, then water), opens the loadout screen, and saves screenshots. Committed as JPEG under `docs/superpowers/evidence/ability-ui/`.

## Tests
Unit: AbilityLoadout/LoadoutRules (defaults, assign, select, equip coherence, codec round trip + legacy), SlotPrediction, WheelLayout, AbilityCategory covers all families, key default collision check. GameTests: select slot equips, select refused while charging, assign unlearned refused, cooldown unchanged by switch, persistence through NBT.
