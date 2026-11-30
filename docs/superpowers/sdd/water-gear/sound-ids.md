# Water sound ids (Plan 2B owns registration; Plan 2D plays them)

Status: AUTHORITATIVE table for lane-water (2D) and lane-water-gear (2B). Registered by
`registry/WaterSounds` from the pure list `core/water/WaterSoundCatalog` (2B Task 1). Every id is
`avatarbending:<id>`. Data lives in `assets/avatarbending/sounds.json` (written by
`build_scripts/water/generate_water_sounds_json.py`, which only touches keys starting `water.`).

## How 2D plays a cue
- Preferred: `WaterSoundPlayer.play(level, x, y, z, cueId, volume, pitch)` (server only; it also fires
  the Tier-2 layers listed below in the same tick). `WaterSoundPlayer.play(entity, cueId)` for 1/1.
- `ability/water/WaterSoundCues` (2D, on dev) keeps working unchanged: every id in its `Cue` enum is
  registered by 2B (table A), so `resolve()` returns the mod event and never the vanilla fallback.
- Family cue ids are built with `WaterSoundCatalog.familyCue(root, phase)`; it throws on an unknown
  root or phase, so a typo fails a test instead of shipping silence.
- Need an id that is not here? Ask lane-water-gear (via the coordinator) to add it to the catalog.
  Do not register water sounds anywhere else (a duplicate registry name crashes startup).

## A. Shared palette and hero cues (20)
Ruling WG-S1: Plan B's original palette names were renamed to the ids 2D already uses on dev
(`water.impact`, `water.creeping_ice`, `water.sled`, `water.steam`, `water.plant`).

| id | kind | what it sounds like |
|---|---|---|
| water.release | hero | the element release: low pressurised surge |
| water.ice_freeze | hero | every R-press freeze: rising crystalline crackle, stop, low groan |
| water.whip | hero | rising draw into a sharp liquid crack |
| water.ice_breath | hero | inhale, held hush, soft hissing exhale, frost crackle |
| water.spout_loop | hero (loop) | deep rotating rumble with a hollow core |
| water.healing | hero | watery shimmer, the one non-percussive cue |
| water.bloodbending | hero | low wet pulse at heartbeat tempo |
| water.full_moon | hero | the full moon rises (Plan A LunarEvents) |
| water.draw | palette | water gathered up from a source |
| water.hold_slosh | palette (loop) | held mass sloshing |
| water.impact | palette | wet slap of water striking |
| water.stream_loop | palette (loop) | a rolling stream in the air |
| water.ice_shatter | palette | dry ice shatter |
| water.ice_groan | palette | structural groan of a mass of ice |
| water.creeping_ice | palette | travelling tick of ice spreading over ground |
| water.sled | palette (loop) | ice sled scraping hiss |
| water.steam | palette | steam hiss (phase change to vapour) |
| water.plant | palette | plants writhe / vines whip |
| water.plant_wither | palette | plant drained, dries out |
| water.frost_spread | palette | frost crystallising on a surface |

## B. Family cues (64): `water.<root>.<phase>`
Roots (architecture contract order): stream_the_water, water_bullet, water_whip, water_shield,
ice_claws, water_cloak, ice_spear, ice_prison, ice_sled, ice_breath, water_spout, water_rings,
phase_change, healing, plantbending, bloodbending.
Phases: windup, release, impact, loop. Example: `water.ice_spear.impact`.
Each family cue is a retuned reference to a palette/hero cue, so it inherits generated audio.
Tier-2 layers fired in code by WaterSoundPlayer: `water.ice_prison.release` + ice_groan;
`water.ice_spear.impact` + impact; `water.water_spout.windup` + stream_loop;
`water.phase_change.release` + steam.

## C. Item and culture cues (21, 2B only)
water.item.water_skin_fill, water.item.spring_draw, water.item.vial_revive,
water.item.battle_club_disarm, water.item.jaw_blade_sense, water.item.boomerang_throw,
water.item.boomerang_catch, water.item.flower_star_throw, water.item.flower_star_shatter,
water.item.tangle_mine_arm, water.item.tangle_mine_burst, water.item.pump_spray,
water.item.wolf_shield_thrust, water.item.betrothal_carve, water.item.betrothal_bond,
water.item.betrothal_partner_fell, water.item.skiff_paddle, water.ice_dodging.start,
water.ice_dodging.collision, water.ice_dodging.finish, water.ice_dodging.mark

Total 105 ids.

## Test touch-point (coordination)
`WaterDamageGameTests.unregisteredCueFallsBackToVanilla` (2D review finding I7) fails as soon as
2B registers `water.release`. lane-water-gear replaces it in 2B Task 1 with
`everyWaterSoundCueResolvesToAModEvent` (each `WaterSoundCues.Cue` resolves to its
`avatarbending:` event) and keeps a fallback test on an id that is deliberately unregistered
only if 2D's code exposes such a seam. lane-water: please do not edit that test; leave I7 to 2B.
