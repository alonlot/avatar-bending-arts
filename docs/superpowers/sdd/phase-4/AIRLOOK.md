# AirLook: how air families draw wind (VFX toolkit)

Abilities call **`AirVfx`** (public names are stable). New looks are composed inside `AirVfx` from
**`AirLook`** (wind meshes/ribbons) + AirVfx's particle vocabulary (`puffLook`, `swirlRing`,
`dustSwirl`, `burst`, `streakTrail`). Any mesh/ribbon in an air ramp is drawn by
`client/vfx/WindPainter` (wind_* textures, `WIND` styles: painted over the scene, no hot core,
~no bloom). Textures: `build_scripts/vfx/gen_wind_textures.py`.

## Which shape for which move
| Shape | AirLook call | Use for |
|---|---|---|
| Vortex shell | `vortexShell(b, centre, axis, radius, capDeg, spin, life, power)` | dome 90 (shield, landing cushion), sphere 180 (cocoon, spirit ball); spout/tornado bodies wrap a `column` |
| Column / funnel | `column(b, base, axis, height, r0, r1, twist, life, power)` | spout, tornado (r1 > r0), scooter base, directed funnel |
| Ball | `ball(b, centre, radius, heading, tail, life, power)` | air ball, scooter ball (radius ~0.5-0.8), Yangchen head sphere |
| Gust cone | `gustCone(b, apex, dir, length, endRadius, twist, life, power)` | push, breath of wind, gale, jet-like thrust under flight |
| Suction | `suction(b, palm, dir, reach, mouth, life, power)` | pull, vacuum, anything drawn IN |
| Wind ribbon / helix | `windRibbon(b, points, width, life, bright)`, `twist(b, from, to, r0, r1, turns, phase, width, life, bright)` | currents, wind run streaks, spiralling gathers; wind flows FIRST point -> LAST |
| Wind blade | `crescentBlade(b, belly, heading, planeNormal, radius, width, arcDeg, life, power)` | swipe (width ~0.35), blades (width <= 0.12), concussive wake front |
| Compressed ring | `compressedRing(b, centre, axis, radius, band, life)` | a strike punching through air, held ring at hands; axis = strike direction |
| Shock ring | `shockRing(b, centre, normal, radius, life, power)` | impacts, landings, air bomb, stomps (normal UP on ground) |
| Puff | `puff(b, at, radius, life)` | releases, deflections, catches (a curling swirl, not a flash) |
| Current body | `currentBody(shape, power, halfWidth, heading, travelled)` | drawn by `AirCurrentRenderer` every frame from synced state; do NOT also send a body mesh in `flight` specs |

## Parameters that matter
- Sizes in blocks. A body-sized shield: dome radius 1.6-2.5; cocoon radius = body + 0.4.
- `spin` turns/s: 0.5 calm shield, 0.9-1.2 cocoon/stance, 1.5+ tornado. Bands also scroll.
- Sustained (anchored) specs: origins are offsets from the anchor (the bender's feet). `lifetime`
  is the fade-out on stop (8 is good). Keep `AirVfx.keepAlive` for >10 s effects; re-aim with
  `update()` (anchored axes are not rotated with the entity).
- CONE wire meaning for air: `spin < 0` = flow toward apex; `arcDegrees/360` = apex radius / end
  radius. Use the AirLook calls rather than raw `VfxSpec.Mesh` so these stay consistent.
- Max 16 meshes and 16 ribbons per spec; a shell costs ~2x(12x24) quads, keep 1-2 shells per spec.

## Do
- Pair every mesh with particles: shells + `swirlRing`/wisps, cones + streaks, impacts + `burst`
  + `dustSwirl` at the feet. Meshes give the silhouette, particles the motion.
- Read it against BOTH the sky and the pale stone floor in the recorder (`run_showcase.sh <id>`),
  and look at the contact sheet before claiming it reads.
- Big blasts only (air bomb, concussive wake landing): add `b.shake(at, 0.15-0.35, 10-16)`.
- Dust on the ground: `dustSwirl` (AIR_DUST ramp), never a decal.

## Don't
- No `VfxRamp.FIRE`/flame embers/heat sources on air; no intensity > 1 (alpha is a byte).
- No glow: air is never white-hot or blooming. No decals (a scuff only if a design asks for it).
- Don't fill a sphere with an opaque body: shells must stay see-through (the bender visible inside).
- Don't use thick plain ribbons for "a wall of wind": use `gustCone` / `column` / `vortexShell`.
- Don't rename or change the signatures of public `AirVfx` methods; add new ones.
