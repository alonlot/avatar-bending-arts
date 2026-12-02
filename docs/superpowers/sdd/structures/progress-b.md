# Lane settlements-b: progress

Branch `lane-settlements-b` (from origin/dev a34f9f76). Source: the EARTH and FIRE place rows in
`docs/superpowers/sdd/final-review/world.md`. Coding by sub-agents (sonnet); renders judged by the lane.
Evidence: `docs/superpowers/evidence/world/<place>_r<N>_*.jpg`.

## Results (2026-12-02, max 2 render rounds per place)
- Walled town: WEAK -> PASS (1 round). Flat parapet, green guard pavilions on the 4 corner towers, flush plain
  earthbent gate slab (70 gate blocks moved z 6..7 -> z 0..1; no test reads their position), upturned eave flicks
  (`ek_parts.FLICK`, off by default, so the badgermole cavern is unchanged). town_farm.nbt unchanged.
- Earth Rumble: PASS kept, all 3 polish items done (green crystals, worn ring with a border, one-tone rock).
  `docs/superpowers/sdd/earth-world/npc_spawns/earth_rumble.json` gained a lava_master entry when the script was
  re-run: the committed JSON was stale against the script; kept because the script is the source.
- Badgermole cavern: FAIL -> WEAK. Murals only (182 blocks at z=12/18; maze templates byte-identical).
  South badgermole reads; north Oma-and-Shu still FAIL strict (panel 13x7 too small).
- Caldera Town: WEAK (2 rounds). Red roofs, gold, flame mural, terraces, ground fixed. Academy chest, brazier
  and portrait moved up 2 (platform); GameTests read them by type/loot table, not by coordinate. Open: gold hip cubes
  read studded.
- Sun Warrior ruins: WEAK (2 rounds). Overgrowth, figure statues, dragon panels. Chamber ceiling raised to y7.
  All 37 markers unchanged. Open: dragons read as zigzags, plaza still a grey slab, findings 4 and 5.
- Fire Nation prison: re-judged PASS from lane-structures' r3 renders (no change on this branch).
- Omashu: NOT STARTED (needs a silhouette rebuild: a cone on a rock spire in a gorge, a long bridge, a wide palace).

## Resume point
- Next tasks, in order: Omashu (row findings 1-6); Caldera gold hips -> slabs/stairs and a ridge line on the square
  roofs; Sun Warrior dragons on a taller panel + plaza terraces; the badgermole mazes (bent corridors, JUnit-safe);
  the north Oma-and-Shu mural (one figure per wall, or a taller hall).
- Render tip: export assets to a private dir per agent if two agents render at once.
- Gates at eaf72dc1: `./gradlew test` green (2677 passed), `runGameTestServer` green (All 1566 required tests passed), no flakes.
- No WIP branches.
