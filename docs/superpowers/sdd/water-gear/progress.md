# SDD ledger: lane-water-gear (Phase 2 Plan B: gear, culture, sound)

Branch `lane-water-gear` from origin/dev 7b27c76 (2026-11-30). Plan:
docs/superpowers/plans/2026-09-18-phase-2-water-b-gear-culture-sound.md (14 tasks). Rules:
docs/superpowers/sdd/LANE_RULES.md. Sound id table shared with lane-water: water-gear/sound-ids.md.

## Done
| Commit | What | Verified |
|---|---|---|
| (sound-ids) | sound id table, coordinator told | doc only |
| M1 | Task 1 (catalog, WaterSounds, WaterSoundPlayer, sounds.json, 105 subtitles) + water skin item, real `WaterPlanHooks.skin()` (installed in `WaterItems` static init), cauldron fill, icon + full-variant model, creative-tab icon, I7 test replaced | unit 1489/0; GameTests 575/575; RED: hook install removed -> `theplanhookistherealskinandcastsdrainit` failed, restored |

## Rulings
- Ruling WG-S1: palette ids renamed to the ids 2D already plays on dev (impact_slap->impact,
  ice_creep->creeping_ice, ice_scrape_loop->sled, steam_hiss->steam, plant_rustle->plant) - cost if
  wrong: none (ids only; 2D needs no change).
- Ruling WG-1: the skin hook is installed from `WaterItems`' static initialiser (runs when
  WaterRegistries registers ITEMS, before any cast or GameTest) - cost if wrong: hook missing in a
  context that never loads WaterItems (none in a running mod).
- Ruling WG-2: the water skin also fills from a water cauldron (one level, like a bottle); spec 5
  "refilled from any source" - cost if wrong: one branch.
- Ruling WG-3: `WaterDamageGameTests.unregisteredCueFallsBackToVanilla` (2D finding I7) replaced by
  `everyWaterSoundCueResolvesToAModEvent`; it could only pass while 2B was absent - cost if wrong:
  no test of the fallback path (the fallback is now dead code for registered cues).
- Ruling WG-4: lang sub-key for the charge line is `.tooltip` (AbilityLangTest only accepts
  .lore/.desc/.description/.tooltip) - cost if wrong: none.

## Open findings
- 2D-owned (lane-water): I1 `WaterCastGate` still decides "has a skin" by item id and
  `WaterSources.findSkin` returns the FIRST skin even if empty; with the real hook an empty skin now
  makes `consumeSkinCharge` return false after chi was spent (the free-cast bug is real until 2D's
  fix batch checks `WaterPlanHooks.skin().charges(stack) > 0`).

## RESUME POINT
Next: drift check of the whole plan against dev (amend the plan, record rulings), then Tasks 2-14.
