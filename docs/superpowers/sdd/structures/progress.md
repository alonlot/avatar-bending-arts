# Lane structures: progress

Branch `lane-structures` (from origin/dev cfdc953f). Source of the work: FAIL rows in
`docs/superpowers/sdd/final-review/world.md` (Hanging Air Temple, badgermole cavern, Fire Nation prison).

## Group 1: Hanging Air Temple rebuild
- Status: rebuilt in 3 render-judge rounds (the limit). Evidence: `docs/superpowers/evidence/world/hanging_temple_r3_*.jpg`
  (canyon view, from below, Hall of Statues cutaway) and `hanging_temple_r2_iso.jpg`.
- What changed: the moss cones and olive trays are gone. 6 main halls plus 5 decorative pagodas have white
  calcite/quartz walls, orange terracotta pillars, a dark oak band and a white skirt, and below them
  2 to 3 inverted roof tiers of dark prismarine with warped-wood eave lips and trim, each ending in a
  thin down-spire with a gold tip. Decks and walkways are spruce and dark oak. The landing gallery
  roof is split into 3 inverted roofs. The cliff is mixed stone with moss and vines and has ledges.
  The canyon floor is a rubble foot with a river; the far-bank spur joins the Mushroom Rock island.
  The nun statues are smooth quartz with a flared hem, shoulders, a hood round a recessed face and
  folded hands, 15 tall, on 7x7 daises.
- Kept: all 70 gameplay blocks (every avatarbending id plus the 3 chests) at the same position,
  state and NBT (checked with a script against the old build), the 4 bison paintings, the NPC spawn
  keys, template 100x104x80, checks() (12/12 reachable, 0 built blocks visible from above).
  checks() `natural` set: added mossy_cobblestone, moss_block, vine and water (new cliff dressing).
- Judgement (strict): from the canyon it reads as the Western Air Temple: three tiers of white
  halls with teal inverted roofs and down-spires along a cliff. Open findings (not fixed, round
  limit): the tier-B gallery still reads as one long block; the grey shelf underside fills the
  top quarter of the canyon view; the back face is only lightly terraced (the rooms reach z=2);
  the sanctuary is not enlarged; the lower ledge pagodas have no stairs (decorative); no waterfall.
- Constraints kept: template 100x104x80, GameTest coordinates (presiding master 58,82,35; master seat
  58,82,32; adept chests 13/33,81,26 and 33,81,42; 4 bison paintings), checks() walkability and
  invisible-from-above.

## Group 2: Fire Nation prison rebuild (`build_scripts/water/fire_nation_prison.py`)
- Status: rebuilt in 3 render-judge rounds. Evidence: `docs/superpowers/evidence/world/fire_nation_prison_r3_*.jpg`,
  `fire_nation_prison_r2_opposite_side.jpg` (opposite side, before the round-3 roof-edge fix).
- What changed: the walls are deepslate bricks with a polished-blackstone coping and red nether-brick
  bands. The guard room and the gate tower have red nether-brick hip roofs with a gold ridge line, gold
  finials and one upswept flick per free corner. A 7x7 red flame insignia with a gold outline is on the
  gate tower (the script prints the grid and asserts the outline and the red are each one piece).
  8 iron-bar cages (bar tops) hang on chains from 3 dark-oak beams over an open courtyard, about 4
  blocks above the dry deepslate-tile floor, and Hama's barred cell is on a plinth. There is a
  crenellated watchtower and a stepped outer wall.
- Kept: size 27x14x21 (now also asserted per block), no water/ice/snow/kelp/seagrass/cauldron, exactly one
  chest (Hama's, the prison loot table; moved from 23,5,10 to 22,5,8, still in her cell), AM-19 assert
  extended (every chain under a beam log, each beam on standing columns at both ends).
- Judgement (strict): from outside it reads as a Fire Nation prison (red roofs with gold ridges, the
  flame over the gate, cages hanging in the yard), no longer a Nether fortress. Open findings: the
  guard roof's west end reads stepped/jagged; the 7-wide flame is simple (a curled three-tongue flame needs
  a face of 9 or more); the watchtower is no taller than the gate roof (the template height is
  capped at 14 by tests); the gate opening is only 2 high.
- Badgermole cavern (the other Group 2 option): not started. Its chamber and maze geometry are mirrored
  in `BadgermoleCavernGeometry` and pinned by JUnit and GameTests; a rebuild must keep `inChamber`
  and the maze grid, so a first pass should change only materials (a smooth dome of packed mud/tuff/dripstone),
  the Oma-and-Shu murals (two figures plus a badgermole) and wall-corner rounding that does not change
  walkable cells.

## Badgermole den chamber (2026-12-02, 2 rounds)
- Only materials and dressing changed in den(). den_hollow, FLARE, the pads, the controller, the mole spawns, the maze and the
  corridors are unchanged, so BadgermoleCavernGeometry stays in step. The walls and ceiling are flowing horizontal strata, one
  block per band (packed_mud / terracotta / brown_terracotta / dripstone_block) with a smooth wave of about 2 blocks. The
  floor is terracotta with one closed brown_terracotta ring through the pads. The crystals are amethyst_block with calcite only:
  16 irregular wall pockets, 5 spire groups, 3 low ledge clusters and 4 hanging points. There are fewer roots and dripstones.
  A new script assert forbids light emitters anywhere in the template, so the cavern stays lightless.
- Renders: docs/superpowers/evidence/world/badgermole_den_r1_*.jpg, badgermole_den_r2_*.jpg (inside, profile, iso).
- Judgement (strict): r1 FAIL (patchwork floor; the crystals were sticks and plates with white caps). r2 PASS. It now reads
  as a carved earthen cave with crystal veins, not speckle.
- Open findings: the lower 15x15 walls (dy 1-4) stay square because the walkable cells are pinned. The crystals are still
  blocky, and the ledge spires are hard to see from the floor. The rock past the skin (the maze mass) is still grey speckle,
  as are the mazes (straight square grid) and the murals (abstract): final-review items 2 and 3 are still open.

## Group 4: water and air WEAK rows (2026-12-02)
Scripts: southern_village.py, foggy_swamp_village.py, banyan_grove_tree.py, agna_qela.py, agna_qela_palace.py,
generate_summit_temple.py, generate_hanging_temple.py. Each built by a sub-agent with a pin check (every avatarbending:*
block, chest LootTable, block entity and entity against the old .nbt: 0 diffs except the notes below) and the scripts'
own asserts (walk checks, water containment, invisible-from-above). Verdicts and still-weak spots are in the rows of
final-review/world.md. Evidence: docs/superpowers/evidence/world/<place>_r<n>_*.jpg.
- Agna Qel'a: 1 round, PASS (north face still sheer). Canal widening moved the procedural houses: house chests capped at
  4 with a fallback, the 5 novice chests total holds.
- Southern raided: 2 rounds, still WEAK (the two brown tents read as domes). Southern rebuilt: 2 rounds, PASS.
  The script regenerates docs/superpowers/sdd/water-world/npc_points.json (lookout warriors follow the tower heights,
  the elder and child sit in the smaller elder tent). One decorative banner and 2 carved_ice_wave facade blocks are gone.
- Foggy Swamp village and banyan tree: 2 rounds each, PASS. The banyan template now holds shallow water pools.
- Summit: 2 rounds, PASS. Template height 129 to 146.
- Hanging: rounds 4 and 5, PASS. The script no longer imports the summit script (local copies of avatar_statue,
  insignia_mosaic, MASONRY, ROBES, AIR from 807051d5); a summit change had broken its sanctuary walk check.

## Resume point (2026-12-02, after Group 4 READY)
- READY 4: water and air WEAK rows, after merging origin/dev cc5cfa71. `./gradlew test` green, `runGameTestServer` green (All 1568 required tests passed), no flakes.
- Next tasks (open findings): the raided village's brown tents (make straight hide cones, the elder tent's chest bay);
  Agna Qel'a's north face; the hanging temple's shelf vault ceiling and waterfall; the badgermole mazes and murals.
- No WIP branches.

## Old resume point (2026-12-02, after the badgermole den READY)
- READY 3: the badgermole den chamber, commit 87ff2b6. `./gradlew test` was green (2579 passed) and `runGameTestServer`
  was green (All 1534 required tests passed), with no flakes.
- Next tasks: the badgermole mazes (bend the corridors and round the corners; keep the maze grid and the 3-wide corridors,
  so they need a JUnit-safe approach) and the Oma-and-Shu murals (two figures plus a badgermole).
- Optional polish: the hanging temple's tier-B gallery and back face; the prison's guard-roof west end.
- No WIP branches.
