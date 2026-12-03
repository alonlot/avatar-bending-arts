# Source draw (phase A): design note

Owner request: every water ability must show where its water comes from, as an animation from the source to the
caster's hands. Phase A builds the shared core and hooks 11 abilities; phase B (water_bullet, water_shield, ice_spear,
ice_prison) uses the same call.

## How sources are chosen today

- `WaterCastGate` scans once per cast (`WaterSourceScanner.scan`, radius 8) into a `SourceReport` of `SourceKind`s and
  asks `WaterCastRules`. Only `WATER_SKIN` is ever consumed there (one charge, only when the skin is the sole source).
- Abilities that move real blocks use `WaterSources.nearestDrawable(player, DRAW_RADIUS)`: the drawable block looked at,
  else the nearest in sight inside a sphere of 8 (water source, ice, snow, powder snow, water cauldron). Stream the Water
  (`drawMass`), Water Cloak, Healing, Water Spout (maelstrom) and Water Bullet / Ice Spear use it.
- Whip, Rings, Claws, Sled, Breath and Phase Change only pass the gate; they never named a source.
- Rain, plants (leaves, crops, vines; the drain list also holds grass) and condensation are report kinds only.

## The shared call

`WaterSourceDraw` (server, `ability/water`):

- `resolve(player, family)` picks the source the server uses: block from `nearestDrawable` (kind from
  `WaterSourceScanner.classify`), else flowing water in sight, else the skin (the gate calls `noteSkinUsed` when it
  takes the charge), else rain, else plants (plantbending first; water_rings on grass), else condensation.
- `playFor(ability, caster)`: resolve, then `play`. `playBlocks(ability, caster, n)`: one ribbon per block for a draw of
  several blocks (Stream hold, Cloak), each block chosen with `nearestDrawable(..., exclude)`.
- `play(caster, source, releaseTicks)`: sends `SWaterSourceDrawPacket` (entity id, kind, position, travel ticks, start
  delay, up to 12 extra plant points) to the caster and every tracker. Appended at the end of `Net.java`.
- Test seam: `lastSent(uuid)` / `allSent(uuid)` keep the last 64 messages.

## Timing rule (`core/water/SourceDrawRules`, pure)

- Travel = 6 ticks at the feet to 12 ticks at distance 8 (0.3 to 0.6 s), linear.
- `releaseTicks` = `WaterStrikes.strikeTicks(id)`, the ability's existing strike beat (0 when it acts at once).
  Start delay = max(0, release - travel), so the water arrives on the release tick. If the windup is shorter than the
  draw, the draw starts at the press and is compressed (minimum 3 ticks) to arrive on the release tick.
- Nothing waits on the draw: it is only a message; the server logic and cooldowns are unchanged.
- The ribbon front reaches the hands after half the travel and the ribbon stays joined to both ends until the travel
  ends, then fades over 4 ticks. The hand end is re-read from the caster every frame (follows movement).

## Client looks (`client/water/WaterSourceDrawClient`, queued from `VfxFrame`)

| Kind | Look |
|---|---|
| WATER_SOURCE, FLOWING_WATER, CAULDRON | surface swell (orb + ring + spray), then foam/body/core ribbon 0.3-0.5 thick, snaking |
| ICE, SNOW | chips, cold mist and spray at the face; ribbon white at the source fading to blue |
| WATER_SKIN | pouch at the right hip (first person: low right of the view), spray at the mouth, ribbon to the hands |
| PLANT | crumbling block particles on each plant, 0.07 thick droplet streaks merging into a 0.3 ribbon |
| RAIN | 7 thin streaks from the air above and around the caster merge near the hands, falling drops bend in |
| CONDENSATION | mist converges on the hands into a small ball (no ribbon) |

No new `VfxRamp` ids (WATER, ICE, VAPOR, EARTH_DIRT are reused).

## Call site per ability

| Ability | Call | Notes |
|---|---|---|
| stream_the_water (L) | `playBlocks(this, p, blocksToDraw(charge))` in `run`, before `onStrike` | the old per-block `StreamTheWaterVfx.draw` at the strike is removed |
| water_whip (L/R/shift) | `playFor` in `run` | arrives on the strike beat |
| water_rings | `playFor` unless a ring is spent as the water (`isFiringPlatform`) | grass streaks (`drawFromGrass`) removed; on grass with no other source the PLANT look replaces them |
| water_spout | `playFor` in `run` | |
| water_cloak | `playBlocks` in `spawn` | held-mass case keeps its own mass-to-body stream (no world source) |
| ice_claws, ice_sled, ice_breath | `playFor` in `run` | condensation when no block is near |
| healing | `playFor` in `run` | replaces `HealingVfx.draw` |
| phase_change | `playFor` only when the caster owns no construct | it re-phases held water |
| plantbending | PLANT source from the drain's plant list, arriving on the drain strike | replaces `PlantbendingVfx.drain`; the seep ring stays; seize / vine / liquids take no water from the world and draw nothing |
| bloodbending | not hooked | consumes no water |

Phase B (not touched here): water_bullet, water_shield, ice_spear, ice_prison.

## Staging for the recorder

`WaterMasterStaging` gets a source-draw mode (env `AVATARBENDING_SHOWCASE_SOURCE_DRAW`) that puts a pond 4-6 blocks in
front of the caster instead of under the caster; the normal takes are unchanged.
