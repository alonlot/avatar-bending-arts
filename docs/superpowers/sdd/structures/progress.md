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

## Resume point (2026-12-02, session stopped after its two READY reports)
- READY 1: 83c0a180 Hanging Air Temple. READY 2: 375ca0a5 Fire Nation prison. Both had `./gradlew test`
  and `runGameTestServer` green (All 1534 required tests passed), run in a clean worktree at that
  commit. No flakes seen.
- Next task: the badgermole cavern (the final-review FAIL row): see the note under Group 2. Keep
  BadgermoleCavernGeometry, its JUnit and BadgermoleTrialGameTests green, and keep the cavern lightless
  (theDarkStripsNightVisionAndPutsOutPlacedLight): any "glowing crystal" must be a non-emitting block
  (amethyst_block, not amethyst clusters, which give light), or the coordinator must rule on light.
- Optional polish, from the open findings above: the hanging temple's tier-B gallery and back face; the prison's
  guard-roof west end.
- No WIP branches. Render helper scripts (gameplay-block verify for the temple) were scratch only.
