# Avatar: Bending Arts test builds

For Minecraft 1.20.1 with Forge 1.20.1 (47.x). Also put **GeckoLib for Forge 1.20.1, version 4.8 or newer** in the
`mods` folder. Player Animator is already inside the jar.

Put only ONE of these jars in `mods`:

| File | What it is |
|---|---|
| `avatarbending-0.1.0-DEV-e8285a9c.jar` | **Newest (2026-12-04, 15:15 Israel time).** The `dev` branch: merged and fully tested. Has the new fight feel (hit reactions, clashes, dodges) with earth, fire and air tuned on it, flat show-style fire, the new ability selection, combustion bending, the water source-draw, and the water, earth, air and fire show fixes (see below). |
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

## What is new in DEV-e8285a9c

- **Water source draw (all held water moves):** when you hold the bend key for the whip, bullet, rings, spout, ice prison,
  ice breath, stream the water or shield, a stream of water flows from the pool (or the plants) to your hands. A small ball
  of water then stays at your hands until you release the key, and the move forms from it.
- **Water moves:** snare ring, crash wave (the shield sphere bursts into a ring wave), joint freeze in water, Ocean Spirit
  tendril; the shield is a clear water lens; the bullet and the whip throw big water blobs, not small droplets.
- **Water rings:** hold aimed at a creature within 12 blocks = snare on that creature; hold aimed away = rings around you.
- **Earth rule:** when earth holds you (cuffs, shackles), you can only use earth bending until it breaks.
- **Fire:** the whip barrage ribbon is about 1 block wide (it filled the screen before); the kick flame shows again.
- **NPCs:** after an NPC sidesteps, it stands still for 0.6 s, so you can hit back.
- Known weak: the water rings are thick and hide you in a close camera; the crescent blade is too fast to see; the boat jet
  wake is a row of white balls; some water blobs fall and stay at the feet with the shield.

## What is new in DEV-624aba59

- **Fire:** the stream is one solid flat beam with no pale discs; the whip is thinner; no soft glow strip around the flames.
- **Clashes:** when two attacks meet, you see only the clash burst. No grey smoke puff.
- **Hard hits:** a short screen flash when a hard hit lands near you. It shows only when the hit is on your screen.

## What is new in DEV-e3aa95f1

- **Earth:** stomp first, the rock comes out of the ground in 2 ticks, then launches; feet stay planted. Tapped rocks make
  the target skid; charged rocks, columns, the earth bomb and the stomp knock it down. Rocks break into a few chunks or
  slabs with flat beige/brown dust that clears in under 3 s; a rock that hits a creature breaks and leaves nothing.
- **Fire:** flat show colours (yellow core, orange, dark red rim) in place of the white-hot glow; 3-8 sparks per hit; no grey
  smoke; the kick shows a flame on the foot up to the fire sheet; fewer flames at the stream target.
- **Air:** air attacks use the shared timing; air swipe now clashes with other attacks (the stronger one wins).
- **Avatar:** the water big move is a thick blue water body; the Avatar State rings stay thin during big moves.
- Known weak: the knives and whip crack still have a soft glow; earth dust can hide the target for about 1.5 s.

## New fight feel (DEV-40bd1013)

- **Hit reactions:** a light hit makes the target flinch, a medium hit makes it skid, a heavy hit knocks it down
  (it flies, falls, stays down a short time and gets up). Players who are down cannot bend for that time.
- **Clashes:** two attacks that meet break each other or the bigger one wins; fire on water gives steam; a shield
  splits a shot around you.
- **Dodges:** double-tap left or right to sidestep, double-tap back to step back. Airbenders back-flip, and
  double-tap jump for an air leap.
- **Timing:** attacks have a short tell before the hit; you can press the next attack a little early and it comes out
  as soon as the current one allows (input buffer).
- **Faster fire:** fire fists, lightning and the fire stream strike faster, with no empty pause.
- Client settings: `config/avatarbending-combat-client.toml` (`flashStrength` 0-1 for the hit flash, 0 turns it off;
  `hitStopTicks` 0-3, a short freeze of the poses on heavy hits, default 0).
- Known limits: the element passes on top of the new core are not done yet (earth, air, more water and fire); the screen
  flash and the sidestep were not checked on camera.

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

## Combustion bending

A Master fire skill. Only the master Vessa Kaitan in Caldera Town teaches it (or the combustion scroll). Hold V to charge
(the forehead glows), release to fire a streak that explodes at the target. Left Alt + V: a quick small spark. If you are
hurt during the charge, or your head is in water, it misfires and explodes at your own head. Blocks break only when the
mobGriefing game rule is on.

## Verification

DEV-e3aa95f1: 3350 unit tests and 1756 in-game tests pass; it started on a real Forge 1.20.1-47.4.28 dedicated server
with GeckoLib 4.8.4 without errors. PLAYTEST-4851980b: 1591 in-game tests pass; it also started on that server. The
client side of both was not tested in a real launcher.

The first builds (DEV-909a3766, PLAYTEST-ca85dfb2) crashed a real client (not reobfuscated). They are removed.
DEV-b07a7e90 (V key clash), DEV-8e578367, DEV-9abf8f6c and DEV-40bd1013 are replaced by DEV-e3aa95f1.

To download: click the jar name, then click the download button (arrow) at the top right of the file view.
