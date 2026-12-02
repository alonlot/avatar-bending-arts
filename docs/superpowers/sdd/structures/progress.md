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

## Resume point
- Next: finish Group 1 (render, judge, tests, READY), then Group 2.
