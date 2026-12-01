# Structure contracts (as built, lane-water-world; authoritative over the plan's sizes/coordinates)

Templates under `data/avatarbending/structures/water/` (`pieces/` are GameTest-only, AM-7).
Mechanism blocks are always located by search (`forEveryBlockInStructure` / palette), never by a
hard-coded coordinate; the coordinates below are for reference and renders.

| Template | Size (x, y, z) | Notes |
|---|---|---|
| water/agna_qela | 112 x 92 x 112 | start_height -5 (template y 5 = bay surface at grade) |
| water/pieces/canal_lock | 15 x 9 x 6 | plan geometry verbatim, mirrors CanalLockGeometry |
| water/pieces/agna_qela_palace | 57 x 60 x 44 | >= 12 totem blocks, >= 30 bone |
| water/pieces/agna_qela_armory | 20 x 16 x 30 | >= 40 bone |
| water/pieces/pakku_school | 19 x 13 x 28 | lectern (8,1,4) facing south; 8 targets y 2, ring r 5 around (8,15), postures 0..7 |
| water/pieces/healing_hut | 9 x 15 x 10 | head mannequin (4,5,1) facing south; ROUTE (4,4)(4,3)(4,2)(5,2)(6,2)(6,1), BRANCHES (3,4)(5,4)(3,2)(5,1) on z=1; dome from y 7 |
| water/pieces/spirit_oasis | 49 x 40 x 17 | threshold (24,3,15); pond/koi centre (24,9), koi spawn (24.5,1.2,9.5) r 3; moon gate z 16 centre x 24 y 6, 4 arcs facing south; no ice/snow; >= 400 checkable column tops lit >= 11 |
| water/southern_village_raided | 64 x 24 x 64 | start_height -3 (y 3 replaces the natural top block); 2 chests `chests/water/southern_village`; 3 ice_dodging_start + 3 ice_dodging_finish (Plan B ids, by string) |
| water/southern_village_rebuilt | 80 x 28 x 80 | start_height -3; same chest and marker counts; both seas end in a 1-block packed-ice / snow-block rim on the z=0, z=max and x=max edges (water lanes stay 1 block inside the template, 0 boundary water cells; raided water cells 1585 -> 1407, rebuilt 2452 -> 2252, packed ice +225 / +242) |
| water/foggy_swamp_village | 72 x 30 x 72 | chests `chests/water/foggy_swamp`; no block id containing "ice" or "snow"; no water blocks (swamp provides its own); 4 swamp_skiff entities |
| water/banyan_grove_tree | 96 x 52 x 96 | exactly 1 swamp_elder_seat at (48,1,44) facing south; no chest |
| water/fire_nation_prison | 27 x 14 x 21 | exactly 1 chest `chests/water/fire_nation_prison` at (23,5,10); no water/ice/snow/cauldron; structure set exclusion_zone caldera_town, 4 chunks |

City counts (agna_qela): 1 canal_lock_stone at (54,6,93) facing west (bay surface y 5, canal
surface y 8), 8 training targets, 1 masters_lectern, 2 chi_path_mannequin, 20 chi_path_node,
1 moon_gate_threshold, 4 moon_gate_arc, 60 totem blocks, 590 bone, 18,857 blue ice (was 18,789: the committed template predated the palace spout cradles and the
city's own pipe / cliff-fall cradles, which add 68 blue-ice blocks); chests: 5
`agna_qela_novice` (houses), 2 `agna_qela_palace`, 1 `agna_qela_armory`; standalone school and hut
pieces have one novice chest each. 12 entities (armory frames and stands, 2 koi).

Worldgen rows: city in `build_scripts/water/generate_water_worldgen.py`; the other structures in
`build_scripts/water/worldgen_rows_villages.py` (`ROWS`, `SIZES`), same row format.
NPC and creature points: `npc_points.json` (this folder).

Water containment (lane-water-world): every water or waterlogged cell in every template has tight
blocks on its four horizontal sides and below, or is a falling column over water; `assert_water_contained`
runs at the end of the agna_qela, palace, school, spirit_oasis, canal_lock and southern_village scripts and
the checker reports 0 violations for all 14 water templates. No GameTest count changes: the GameTests
assert sizes, chests, markers and `>=` block minimums only, and those still hold.
