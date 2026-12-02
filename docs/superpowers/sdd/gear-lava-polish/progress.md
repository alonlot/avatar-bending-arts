# lane-gear-lava-polish progress

Branch `lane-gear-lava-polish` from origin/dev. Two groups, two READY reports, then stop.

## Group 2: lava disc (READY sent, 4ff1260e)
- Root cause of "wall stays whole" (r3): not a gameplay bug. The disc burned a plus-shaped tunnel along its
  flight through the middle of the 5-wide wall; the recorder camera stands to the caster's side and sees only
  the wall's intact end columns. Proven by the existing disc GameTests and a new showcase-geometry GameTest
  (`lavaDiscOpensAHoleInTheShowcaseWallThatShowsFromTheSide`).
- Fix: showcase wall 3 wide (burned bottom row opens the near end face); palm look: three rock chips rise over
  8 t, heat, merge into an opaque orange-red spinning disc (tipped toward the camera); no white flash.
- Judgement (evidence/earth/lavabending_primary_tap_r5.jpg, 2 recordings): PASS. After impact the bottom
  plank row is gone and a glowing molten slot with smoke shows under the top row; the dummy burns. Palm disc
  is orange and spins on the palm t19-t29. Weak: chips read as dark smudges at contact-sheet size; the disc is
  about 30 px in a sheet cell; the top plank row floats over the slot (no gravity for planks).

## Group 1: gear (2 rounds used)
- Imperial Firebender helmet: PASS (evidence/gear/fire_headgear_r4.jpg). Near-black iron bell, exactly three
  tapered spikes, three see-through eye holes. Round 1 (r3) spikes were 1 px sticks (antennas): fixed.
- Monk/nun robes: WEAK (evidence/gear/air_robes_r4.jpg). Narrow sleeves, dark cuffs, fold gradients, flat
  painted U cord and 3D wooden 3x3 disc. Round 1 (r3) cord + disc read as a deer head with antlers: fixed.
- Rows updated in docs/superpowers/sdd/final-review/world.md.

## Resume point
Both groups done; session stops after the second READY. Open findings, in order of value:
1. Monk/nun pendant: the swirl is not readable; try a 5x5 flat-painted disc with a clear spiral; let the nun's
   cord show below the mantle. Robe skirt (leggings) for monk, nun, young airbender.
2. Imperial helmet: side spikes small at 5 blocks; bell is a box with a lip (mechanism has no rotation).
3. Lava disc: chips crisper (sharper rock texture), disc larger in sheet cells; consider letting the top plank
   row fall or burn so the hole reads as a clean see-through opening.
No WIP branches. The gear worktree branch `worktree-agent-a2df214a83b03fce0` is merged.
