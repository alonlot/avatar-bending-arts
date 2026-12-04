# Avatar: Bending Arts test builds

For Minecraft 1.20.1 with Forge 1.20.1 (47.x). Also put **GeckoLib for Forge 1.20.1, version 4.8 or newer** in the
`mods` folder. Player Animator is already inside the jar.

Put only ONE of these jars in `mods`:

| File | What it is |
|---|---|
| `avatarbending-0.1.0-DEV-9abf8f6c.jar` | **Newest (2026-12-04).** The `dev` branch: merged and fully tested. Has the new ability selection, combustion bending, the water source-draw, and the water, earth, air and fire show fixes (see below). |
| `avatarbending-0.1.0-PLAYTEST-4851980b.jar` | Older. Unfinished fire/water/earth show fixes from 2026-12-03. Does NOT have the new ability selection, and has the V key clash (each bend also tries the Avatar State). Not recommended. |

## New ability selection

| Key | What it does |
|---|---|
| V | Bend (tap or hold) with the ability in the active slot |
| Left Alt + mouse wheel, or Left Alt + 1..5 | Switch the active bending slot |
| G | Bending stance on/off: plain 1..5 and the mouse wheel select bending slots instead of items |
| R (hold) | Icon wheel: aim at an icon and release R to put it in the active slot |
| K | Loadout screen: drag an ability onto a slot, or click it and then a slot; right-click a slot to clear it |
| H | Enter the Avatar State (the Avatar only, after mastering all four elements) |
| B | Avatar: the big move of the element in the active slot |

In the Avatar State, Left Alt + mouse wheel switches the element. Keys can be changed in Options > Controls.
Settings: `config/avatarbending-ui-client.toml`.

Not tested yet with a real keyboard and mouse: please report any key that does not work.

## What is new in DEV-9abf8f6c

- **Key fix:** the Avatar State key was V, the same key as Bend. Each bend press also tried to enter the Avatar State
  (most players saw "You do not command the Avatar State."). It is now H. If you changed the key before, your choice stays.
- **Earth:** earth fists pull the rock out of the ground first; a flying island (Rock Column, ground shift); mud surge;
  sand spout sail.
- **Air:** air swipe is one crescent as wide as its hit; air scooter, air bomb with flat dust puffs, Air Blades split
  rock; Avatar State element rings; big Avatar moves on B.
- **Fire:** Flame Shield tap is a parry; fire pillar; lightning redirect grab; blue fire versions.
- **Water:** every water ability shows where its water comes from (a pond, rain, snow, plants or your skin) and the
  water flows from there to you. The whip tip travels (a sidestep can beat it) and the water flies back to you after a
  whip or a bullet. Ice traps freeze fast. New: big-water curtain, ground wave, whip flip of a heavy target, Avatar State
  water tornado. Known weak: the ground wave looks like grey lumps; the water shield looks thin.
- Not in this build yet: the new fight timing (hit reactions, clashes, dodges) and the faster fire timing.

## Combustion bending

A Master fire skill. Only the master Vessa Kaitan in Caldera Town teaches it (or the combustion scroll). Hold V to charge
(the forehead glows), release to fire a streak that explodes at the target. Left Alt + V: a quick small spark. If you are
hurt during the charge, or your head is in water, it misfires and explodes at your own head. Blocks break only when the
mobGriefing game rule is on.

## Verification

DEV-9abf8f6c: 3156 unit tests and 1715 in-game tests pass; it started on a real Forge 1.20.1-47.4.28 dedicated server
with GeckoLib 4.8.4 without errors. PLAYTEST-4851980b: 1591 in-game tests pass; it also started on that server. The
client side of both was not tested in a real launcher.

The first builds (DEV-909a3766, PLAYTEST-ca85dfb2) crashed a real client (not reobfuscated). They are removed.
DEV-b07a7e90 (V key clash) and DEV-8e578367 are replaced by DEV-9abf8f6c.

To download: click the jar name, then click the download button (arrow) at the top right of the file view.
