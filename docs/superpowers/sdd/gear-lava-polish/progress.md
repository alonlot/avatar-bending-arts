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

## Group 3: gear WEAK rows (session 3, 2 rounds used)
- Monk/nun/young airbender: sculpted robe skirts on the leggings (`AirClothing.legsStyle`, styles monk_skirt,
  nun_skirt, young_skirt in air_garments.json). Read as robes to the ankles. Pendant: round 5x5 tan disc with
  a dark curl on a U cord; nun cord strands show below the mantle. Round 1 (gear_r5.jpg) the disc read as a
  square tile with a digit "5": fixed to a round disc. Verdict WEAK: a dark square still shows behind the disc
  (gear_r6.jpg), so the pendant reads as an eye on a tile.
- Fire Sage headpiece: one tall flame/spade plate with gold rim, painted gold flame, 2x2 gold tip. PASS
  (gear_r6.jpg). Weak: thin from the side, a fine pale line at the tip.
- Rows updated in final-review/world.md (Fire Sage robes, Monk, Nun, Young airbender garb).

## Group 4: air clothing final polish (session 4, 2 rounds used)
- Rounds: gear_r7.jpg (round 1), gear_r8.jpg (round 2). Scenes build_scripts/air/scenes/gear_r7.txt, gear_r8.txt.
- Dark square behind the monk/nun pendant: FIXED. Cause: a dark rim ring painted around a 3x3 tan centre, plus
  black cleared texels in the UV block bleeding through mip-maps. Cord is now a thin light-brown V.
- Young airbender: PASS (loose trousers with shin cuff, ankle boots). Pilgrim wrap: PASS (band, rope belt, wraps).
- Monk/nun: WEAK, the 5x5 glyph (ring + dot + tail) reads as a target/eye, not a swirl.
- Anointing: WEAK, new hood (headStyle anointing_hood) reads as a box helm with a slot face.
- ./gradlew test green; runGameTestServer 1569 required tests passed, no flakes seen.

## Resume point
Group 4 done (READY sent). Open findings, in order of visibility:
1. Air pendant glyph: make the pendant 7x7 so a real spiral fits, or a swirl decal without a closed ring.
2. Anointing hood: lower the crown step, wider sagging cowl, shade gradient on top so it reads as cloth.
3. Older: earth/water WEAK gear sets (other sessions now), sage headpiece side tip line, imperial helmet side
   spikes, lava disc chips.
No WIP branches.

## Previous resume point (session 3)
Group 3 done (READY sent). Open findings, in order of visibility:
1. Air pendant: remove the dark square behind the disc (check the chest texture under the disc and the
   pendant cube's back/side faces in build_scripts/air/gen_air_garments.py). Scene: build_scripts/air/scenes/gear_r5.txt.
2. Not started (time): earth WEAK sets (Royal Earthbender Guard helmet shape, Metal Clan open face, Omashu mark,
   Ba Sing Se brown), water (Southern warrior face paint, Foggy Swamp leaf brim and chest straps), then a fire
   weapons contact sheet (in hand, third person, thrown stiletto) and the Dai Li chains as linked segments.
   Kyoshi headdress and Dai Li hat already have sculpted models in earth_headgear.json.
3. Sage headpiece side tip line; imperial helmet side spikes; lava disc chips (older findings below).

## Previous resume point (sessions 1-2)
Both groups done; session stops after the second READY. Open findings, in order of value:
1. Monk/nun pendant: the swirl is not readable; try a 5x5 flat-painted disc with a clear spiral; let the nun's
   cord show below the mantle. Robe skirt (leggings) for monk, nun, young airbender.
2. Imperial helmet: side spikes small at 5 blocks; bell is a box with a lip (mechanism has no rotation).
3. Lava disc: chips crisper (sharper rock texture), disc larger in sheet cells; consider letting the top plank
   row fall or burn so the hole reads as a clean see-through opening.
No WIP branches. The gear worktree branch `worktree-agent-a2df214a83b03fce0` is merged.

## lane-gear-air-c (2026-12-03, 2 rounds per row)
- Evidence: evidence/gear/air_robes_c_r2.jpg, air_items_c_r2.jpg. Scene build_scripts/air/scenes/air_gear_c_r1.txt
  (white concrete wall with item_display entities, stands, first-person hold).
- Monk/nun: PASS (7x7 medallion, cream open spiral). Metal fans: PASS (steel plates, brass band). Glider: PASS (blue
  rectangular wings, evidence added). Anointing robe: WEAK (front is still a box with a window). Air small items: WEAK
  (bison whistle reads as a drumstick).
- Next: anointing hood as two stepped boxes; a better whistle silhouette (show whistle).

## lane-gear-d (2026-12-03, 2 rounds per row, max)
- Evidence: evidence/gear/gear_d_r{1,2}_{warrior,fire_light,anointing,air_items}.jpg. Scenes build_scripts/air/scenes/gear_d_r1.txt, gear_d_r2.txt.
- Shared change: EarthHeadgear box parser accepts optional `rotation` + `pivot` per box (EarthHeadgearRotationTest).
- Verdicts: Southern warrior WEAK (paint overhangs the head sides like goggles); Fire Army light WEAK (near PASS) (the front dome is a tall stepped beehive);
  Anointing robe WEAK (the side peak reads as a horn, the cheek panels are flat); Air small items WEAK (near PASS) (the whistle is close to a cow head and big in hand).
- Resume point: each row's "Next:" in final-review/world.md. All 4 rows have used their rounds for this lane.

## lane-gear-e (2026-12-03, at most 3 rounds per row)
- Evidence: evidence/gear/gear_e_r{1,2,3}_*.jpg. Scene build_scripts/gear/scenes/gear_e.txt (run with build_scripts/water/gear_photo.sh; build_scripts/earth/gear_showcase.sh uses a different scene language).
- New tool: build_scripts/gear/voxel_sculpt.py (signed-distance shapes, 0.5 px voxels, greedy box merge, solid swatch UVs) and build_scripts/gear/preview_sculpt.py (offline preview).
- Verdicts: Southern warrior PASS (sculpted hair and wolf tail, front-only paint plane, sculpted parka `southern_parka` with fur collar, hem and cuffs); Fire Army light PASS (voxel dome and flared guard);
  Anointing robe PASS (voxel hood with arch opening, folds and cowl); Air small items WEAK (near PASS) (whistle reads as a bison head with Appa's arrow; mouthpiece hidden from the front).
- Open: whistle mouthpiece visible from the front; anointing robe without the hood has a bare neck (the cowl moved onto the hood).
