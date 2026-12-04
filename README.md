# Avatar: Bending Arts test builds

For Minecraft 1.20.1 with Forge 1.20.1 (47.x). Also put **GeckoLib for Forge 1.20.1, version 4.8 or newer** in the
`mods` folder. Player Animator is already inside the jar.

Put only ONE of these jars in `mods`:

| File | What it is |
|---|---|
| `avatarbending-0.1.0-DEV-b07a7e90.jar` | **Newest.** The `dev` branch: merged and fully tested. Has the new ability selection (see below), combustion bending, and the air show and fight-feel fixes. |
| `avatarbending-0.1.0-PLAYTEST-4851980b.jar` | Older. Unfinished fire/water/earth show fixes from 2026-12-03. Does NOT have the new ability selection. |

## New ability selection

| Key | What it does |
|---|---|
| V | Bend (tap or hold) with the ability in the active slot |
| Left Alt + mouse wheel, or Left Alt + 1..5 | Switch the active bending slot |
| G | Bending stance on/off: plain 1..5 and the mouse wheel select bending slots instead of items |
| R (hold) | Icon wheel: aim at an icon and release R to put it in the active slot |
| K | Loadout screen: drag an ability onto a slot, or click it and then a slot; right-click a slot to clear it |

In the Avatar State, Left Alt + mouse wheel switches the element. Keys can be changed in Options > Controls.
Settings: `config/avatarbending-ui-client.toml`.

Not tested yet with a real keyboard and mouse: please report any key that does not work.

## Combustion bending (DEV-b07a7e90)

A Master fire skill. Only the master Vessa Kaitan in Caldera Town teaches it (or the combustion scroll). Hold V to charge
(the forehead glows), release to fire a streak that explodes at the target. Left Alt + V: a quick small spark. If you are
hurt during the charge, or your head is in water, it misfires and explodes at your own head. Blocks break only when the
mobGriefing game rule is on.

## Verification

DEV-b07a7e90: 2935 unit tests and 1612 in-game tests pass; it started on a real Forge 1.20.1-47.4.28 dedicated server
with GeckoLib 4.8.4 without errors. PLAYTEST-4851980b: 1591 in-game tests pass; it also started on that server. The
client side of both was not tested in a real launcher.

The first builds (DEV-909a3766, PLAYTEST-ca85dfb2) crashed a real client (not reobfuscated). They are removed.

To download: click the jar name, then click the download button (arrow) at the top right of the file view.
