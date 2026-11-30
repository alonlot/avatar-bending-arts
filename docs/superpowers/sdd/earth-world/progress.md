# SDD ledger: earth world lane (Plan 3C)

Branch `lane-earth-world`, created from `origin/dev` 7b27c76 on 2026-11-30 (cloud session).
Plan: `docs/superpowers/plans/2026-09-18-phase-3-earth-c-world.md`. Spec: earth spec section 4.
Other earth lanes: `lane-earth` (3B abilities), `lane-earth-gear` (3D equipment).
Builder brief for structure agents: `structure-brief.md` (this folder).

## Drift check of Plan 3C against dev (2026-11-30)

| Plan says | dev has | Ruling |
|---|---|---|
| Task 2 creates `EarthBlocks` / `EarthItems` and adds two `register(modBus)` lines | stubs exist, registered once in `AvatarBending` | W-1 |
| Task 1 copies the rendering skill and render scripts from 1E | already on dev | W-2 |
| Windows paths, `heavy.py` memory lock | Linux container | W-3 |
| GameTests without `batch` | dev runs batch-per-class | W-4 |
| `helper.relativePos(cart.blockPosition())` in the chute tests | mirrors x/z in 1.20.1 | W-5 |
| `EarthItems.SCROLLS` built in a loop | `AbilityLangTest` scans literal `register*("name")` calls | W-6 |
| renders saved to `.superpowers/sdd/phase-3/renders/` | lane rules: evidence under `docs/superpowers/evidence/<lane>/` | W-7 |
| structure generators in the plan (run clean) | v0 renders do not read as Earth Kingdom | W-8 |
| `export_assets.py` default namespace | defaults to `hogwartsmagic` | W-9 |

Ruling: W-1 3C extends the stubs `registry/EarthBlocks` and `registry/EarthItems` in place, each in a
"Plan 3C" section; `AvatarBending.java` is NOT touched (P-32: a second register line crashes
startup) - cost if wrong: none.
Ruling: W-2 The skill and `render_textured.py` / `render_flythrough.py` already on dev are used.
Both render scripts get one small change: `AVATAR_CHROME`, else `/opt/pw-browsers/chromium` when it
exists, else the old Windows Chrome / `channel='chrome'` logic. The plan's "never edit them" rule
was for byte-identical merging with 1E, which is already merged - cost if wrong: a trivial conflict
if another lane patches the same lines.
Ruling: W-3 Gradle runs directly (`./gradlew test`, `./gradlew runGameTestServer`), at most two
builds at once in this container, never two on the same build dir - cost if wrong: none.
Ruling: W-4 Every 3C GameTest class has its own batch (`earth_world_gate`, `earth_world_chute`,
`earth_world_awakening`, `earth_world_data`) - cost if wrong: none.
Ruling: W-5 Chute tests compare absolute block positions (`cart.blockPosition()` vs
`helper.absolutePos(...)`) - cost if wrong: none; the relative form failed for the wrong reason.
Ruling: W-6 The 14 scrolls are registered by literal `registerScroll("scroll_<family>", "<family>")`
calls (FireItems pattern) and `EarthItems.SCROLLS` is a map over those fields, so the lang scan
sees them - cost if wrong: none.
Ruling: W-7 Evidence JPEGs under `docs/superpowers/evidence/earth-world/`, work-in-progress PNGs
under `docs/superpowers/evidence/earth-world/wip/` (not committed) - cost if wrong: none.
Ruling: W-8 The plan's generators are the starting point only. Each structure is rebuilt for the
show's look (upturned-eave hip roofs, pagoda gatehouse, Ba Sing Se style battered wall and rings,
terraced Omashu spire, huge Earth Rumble cavern), larger where the limits allow (town <= 116,
Omashu and Earth Rumble <= 128 per axis). Template names, loot ids, gate rules (<= 96 per gate,
`audit_gates`) and the block ids stay as the plan fixed them - cost if wrong: worldgen JSON
`start_height` values must follow the new templates (checked by the data GameTests).
Ruling: W-10 Template height cap in `EarthWorldDataGameTests` raised from the plan's 96 to 128:
Omashu is a spire city about 111 high with `terrain_adaptation: none`; the world is 384 high, the
horizontal 128 limit (createReferences) is the one that matters and is unchanged - cost if wrong: none.
Ruling: W-11 The badgermole cavern moves from Plan 3D to this lane (coordinator ruling, 2026-11-30).
Ruling: W-12 Earth scrolls come from lane-npc-avatar's `ElementScrolls` (coordinator ruling);
`EarthItems.SCROLL_*` removed, loot tables already named the same ids.
Ruling: W-9 Always pass `--mod-namespace avatarbending` to `export_assets.py` - cost if wrong:
mod blocks render as missing.

## Status

| Task | State |
|---|---|
| 1 tooling, `earth_nbt.py` | DONE (extracted from the plan; render scripts patched, W-2) |
| 2 earthbent gate | DONE |
| 3 chute lift pad + tracker | DONE |
| 4 awakening stone | DONE |
| 5 scrolls + loot tables | DONE |
| 6 walled town | DONE 2 rounds, committed (112x48x112, evidence `walled_town_*.jpg`) |
| 7 Omashu | DONE round 1, committed (122x111x124); polish round open |
| 8 Earth Rumble | DONE 2 rounds, committed (100x75x100, start_height -55) |
| worldgen JSON + biome tags | DONE for all four; structure-load GameTests for all four |
| badgermole cavern (W-11) | DONE 2 rounds (63x45x35 + 3 maze layouts, start_height -30) |

## Verification (2026-11-30)

- 28dac25 + 65fd7ff: `./gradlew test` 1493 tests, 0 failures. `runGameTestServer` 581/581 pass
  (567 dev baseline + 5 gate + 2 chute + 5 awakening + 2 data).
- Fail-first, one run with three mutations: gate opens only the hit block -> 3 gate tests red
  (whole gate, flood cap, stays-open); chute pad without the earthbender check ->
  `strikesAndNonEarthbendersDoNotLift` red; awakening `barefoot = true` -> `bootsPreventAwakening`
  red. Restored, tree clean.
- Shared-file touch: `FireScrollGameTests.everyScrollTeachesARegisteredFamilyRoot...` counted every
  ScrollItem as fire (27 vs 13 after the earth scrolls); it now checks a scroll when its item is a
  fire scroll or it teaches a fire ability (a mis-wired fire scroll is still counted).

## Ready for other lanes

Pushed and reported to the coordinator: `EarthBlocks.EARTHBENT_GATE`, `CHUTE_LIFT_PAD`,
`EARTH_AWAKENING_STONE`, `EarthItems.SCROLL_*` / `SCROLLS`, the three chest loot tables.

## NPC spawn points (for the NPC lane)

Each generator writes `docs/superpowers/sdd/earth-world/npc_spawns/<template>.json`: a list of
`{role, pos: [x, y, z], note}` in structure-local coordinates (feet position). To place an NPC in
the world, add the structure piece's origin and apply its rotation. Roles: see `structure-brief.md`.

## Evidence judgements

- Block swatch (`wip/earth_blocks_swatch_close.png`): the gate reads as one continuous stone slab
  with vertical draw-marks, clearly not stone bricks; the stripes repeat per block, a mild corduroy
  look. The awakening stone's carved emblem reads at a glance. The chute pad's chevron is hidden by
  the rail on top (expected).

## RESUME POINT

Tasks 1-6 done and pushed; dev merged (d4db69e, 640/640 GameTests). Omashu and Earth Rumble
builder agents still running. Uncommitted: three structure-load GameTests in
EarthWorldDataGameTests (run them once Omashu/Rumble sizes are final; MAX_VERTICAL is 96).
Next: review Omashu + Rumble evidence, set Rumble `start_height` from its plaza y, run test +
GameTests, READY TO MERGE.

- Walled town (round 2, controller review of `walled_town_overview_*`, `_gatehouse`, `_street`,
  `_academy`): reads as a walled Earth Kingdom town. The three-tier green pagoda gatehouse with the
  9x9 emblem and green/gold hangings carries the Ba Sing Se read; the rings separate by roof colour
  (dark lower, green middle, gold upper on a raised terrace). Round 1 roofs had notched corners that
  read as crenellations; round 2 roofs are smooth stair slopes with lifted corners. Still weak:
  small 3-wide pyramid upper storeys look a little like towers; the academy courtyard is partly
  hidden by its gate and platform roofs from low angles (clear from above); wall buttresses are
  subtle in flat light. Gate x53..57 y1..7 z6..7 (70 blocks); awakening stone (44,1,46);
  chests (34,1,96) (70,2,44) (78,2,38) (31,4,48) (43,6,62); postern door (105,1,64).

- Earth Rumble (round 2): reads as the show's arena: a huge earthen dome, the 25x25 ring a stage
  seen from every seat, the host's booth with the emblem, chandeliers of froglight crystals.
  Round 1 seating was a uniform grey field; round 2 has dark radial aisles, warm mud-brick rows and
  dark-oak best seats. Still weak: the ring-side parapet is grey on grey; banners render as squares
  in the viewer (unjudged); light levels unchecked in game. Chests (45,22,9) (55,22,9) (57,7,82)
  (42,57,5); passage x47..53 y7..13 to z 99; shaft x/z 5..15; plaza y 55.
- Omashu (round 1): from the bridge it reads as the show's city: green upturned-eave roofs piled
  up a rock spire behind a sheer wall, the 9x9 emblem over gate 1, the palace pagoda as the crown.
  Throne room is plain all-rock (as the spec says) and the arena is all earth with balconies.
  Still weak: 8-high retaining walls show as grey bands from east/west; the west flank is mostly
  chute; the south side is bare crag; no ponds (no turtle-duck markers yet). Gates
  (60,25,27)-(64,33,28), (60,33,45)-(64,41,46), (60,57,77)-(64,65,78); palace doors
  (57,57,83)-(58,59,84), (66,57,83)-(67,59,84); 10 chute pads (table in the Omashu report,
  `generate_omashu.py` prints them); minecarts on S4 and S0; chests (70,57,89) (70,50,93)
  (41,25,32) (46,41,53). Ruling W-13: 10 pads (a pad mid-leg) instead of the plan's 4-6, so each
  lift is 8 cells / 4 rise, inside what `LAUNCH_SPEED` was tested for - cost if wrong: none.
- Badgermole cavern (round 2): lightless maze of raw strata rock in three perfect-maze layouts
  (seeds 11/23/37), an earthen den 15x15 at floor level that flares into a 17-high vault with
  ledges and dripstone, a carved mural gallery (Oma and Shu, the badgermole lesson), a spiral shaft
  to a weathered shrine with the emblem. Round 1 den was a low 7-high room; fixed. Still weak:
  patchy grey/brown vault skin, dense crown dripstone, crude 3x7 mural glyphs.
  Geometry for the future trial controller (ruling W-14, replaces Plan 3D's constants where they
  differ): piece 63x45x35; controller (17,1,17) (chiseled stone bricks placeholder); pads
  (22,1,17) (21,1,21) (17,1,22) (13,1,21) (12,1,17) (13,1,13) (17,1,12) (21,1,13); maze template
  origin (1,2,1) (= controller + (-16,1,-16)); CHAMBER_HALF 7 at dy 1..6, CHAMBER_TOP 17 with a
  flared vault above dy 6 (radius test, see `FLARE` in the script); dark threshold x 34 z 14..16;
  mural gallery x 35..49; shaft x 50..54 z 13..17; surface y 29 (start_height -30); badgermole
  markers (14,2,20) (20,2,14). Layout swapping (P-8) needs a controller block: not built here.
