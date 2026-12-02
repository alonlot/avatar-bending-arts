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
- Omashu: round 3 (rebuilt tall): 7-ring terrace cone on a rounded-square spire, STEP 10 (70-block rise from T0 to the palace
  floor), 124x125x124, GRADE 20 (start_height -20), city above the rim ~105 high on an 82-wide spire (about 1.3:1). Four
  3-wide chutes (polished deepslate sides, dark oak slab caps, dark oak keel and posts, polished andesite floor) wrap the east
  and west faces and meet the south face; 24 lift pads. Ribbed switchback avenue (STEP 10 flights, piers every third step).
  Gates (60..64, 21..29, 22..23), (60..64, 51..59, 37..38), (60..64, 91..99, 54..55); 7 adept chests; no test reads Omashu
  positions. Evidence omashu_r3_* (first build) and omashu_r4_* (final). Open: bridge still ~21 blocks (template is
  capped at 124), rings 5 and 6 carry pavilions only, chutes look brown-black on a grey mountain, no chute on the north face.
- Southern Water Tribe village, raided: WEAK (2 rounds). Snow watchtower, broken snow wall with a sea breach (rubble,
  keel furrow, smashed igloo), soot streak, burnt tents, feathered edge, lighter tents. Rebuilt .nbt byte-identical.
  Open: small brown/grey tents still lumpy domes, burnt tents read as stumps, no ship.
- Merge note: dev (lane structures) also reworked the Southern villages; resolved in a7c4284c: rebuilt .nbt byte-identical to dev, raided keeps this lane's raid features (skins 6-8 are this lane's). Dev's water_agna_qela and rebuilt marker JSONs are stale against their builders (not refreshed here).

## Final polish round (2026-12-02, session_01RfGAowPgKxSCnxcMP7jMLZ, max 2 render rounds per row)
- Omashu: PASS. Tall steep cone (STEP 10, 70-block rise, 124x125x124, start_height -20), 4 visible 3-wide chutes on
  the east/west/south faces, 24 lift pads, ribbed avenue. Evidence omashu_r4_*. Open: bridge a short stub (124 cap),
  chutes read as timber.
- Southern village, raided: WEAK (near PASS). Steep hide tipis with crossing poles, burnt pole skeletons, a raider bow
  in the breach. Ice-dodging lane volume block-identical (scripted check vs a7c4284c); rebuilt .nbt byte-identical.
  Evidence southern_village_raided_r4_*. Open: the bow is small (lane constraint) and reads as a dark stub.
- Sun Warrior ruins: WEAK. Dragons fill their panels (fixed); spire clusters over a lagoon; obelisk crown to y42;
  96x43x61, SUN_WARRIOR_RUINS_SIZE updated, 147 functional blocks and y<=7 identical. Evidence sun_warrior_ruins_r6_*.
  Open: peaks read as a noisy crag heap, lagoon a moat strip, obelisks look gothic.
- Badgermole cavern: WEAK. Oma and Shu on two panels (distinct figures, 2x2 faces); mazes are bent 2-4 wide burrows
  (same cell tree, script checks pass, sizes unchanged). Evidence badgermole_murals_r4_*, badgermole_maze_r2_*.
  Open: flat-looking tunnel ceiling in the cut view, close colours.

## Resume point
- Final polish round done for Omashu, raided village, Sun Warrior ruins, badgermole cavern (verdicts above and in
  final-review/world.md). No more rounds planned for these rows.
- If more work is wanted: Sun Warrior peaks as two smooth tapering mountains over a wide lake (drop the obelisks,
  raise the tiers by moving the flame chest only if a test allows it); a longer Omashu bridge (needs a wider footprint
  than 124 or a separate bridge piece); raided-village bow larger on the sea side outside the lane; Caldera gold hips.
- Render tip: export assets to a private dir per agent if two agents render at once.
- Gates at 4a5f8013+docs (dev 04e36829 merged): `./gradlew test` green (2745 passed), `runGameTestServer` green (All 1569 required tests passed), no flakes.
- No WIP branches. READY sent; session stopped.
