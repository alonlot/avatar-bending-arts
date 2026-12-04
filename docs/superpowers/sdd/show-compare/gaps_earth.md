# Earthbending: show vs mod gap list

Scope: earthbending, sandbending, lavabending, metalbending and seismic sense in the reference parts p5, p6, p9, p10, p11
(640x360, 23.976 fps) compared with the committed contact sheets in `docs/superpowers/evidence/earth/`.
The test is "would a viewer of the show recognise this move in our frame?". Block texture is ignored; silhouette,
motion, scale and timing are judged. Sizes: 1 block = 1 m, a bender is about 1.8 blocks tall.
Sheet tiles are quoted as `sheet @ tick` (the tick printed on the sheet, 20 ticks = 1 s).

Verdicts: 0 MATCH, 7 CLOSE, 7 GAP, 1 MISSING (15 items from 14 compared show moves).

What the parts contain (scan at 0.5 fps, then 3 to 10 fps around each hit):
- p5 4:35 to 9:15: Earth Rumble. Nearly all usable earth material is here (rock punch, jump stomp, slab hurl,
  overhead boulder, angled pillars, earth wave, dust clouds, Toph's seismic sense, kick line, stomp line to a column,
  two-palm shove).
- p6 8:50 to 9:40: Si Wong sandbenders (sand sailer, sand storm wall, sand vortex). p6 10:56 to 11:00: Aang hurls
  round rock balls on the drill. No sand spout and no wall-sliding earthbenders could be identified.
- p9 9:00 to 11:05: Roku's volcano. Natural lava (fountain, flows, a rising lava spout, a lava wall), no bender
  shapes the lava, so this is a look reference for lava only.
- p10 7:31 to 7:38: invasion earthbenders kick round boulders along the ground at a tank.
- p11 0:40 to 1:58 and 6:40 to 7:58: no earthbending or metalbending (theatre talk, Combustion Man explosions).
- No metalbending anywhere in these parts.

---

## 01 Rock punch (Boulder vs Hippo)  ->  earth_fists, primary tap
- Show: p5 4:35.7 to 4:39.0. Windup 4:35.7: wide stance, one knee lifted (lift and stamp). Release 4:36.0 to
  4:36.3: an angular, faceted rock about 1.1 m tall and 0.7 m wide (about 0.6x his height) shoots out of the floor
  beside him with dust jets at its base. 4:36.7: he punches it. Flight is a cut (under 0.3 s). Impact 4:37.7 to
  4:39.0: the rock bursts on the Hippo in a big pale dust puff and crumbles to pieces.
- Ours: earth_fists_primary_tap.jpg. Rock rises beside the caster @16.67-19, flies at chest height @21-24, hits
  @26 with chunks @28-31. Side-by-side: cmp/earth/01_earth_fists.jpg.
- Verdict: CLOSE.
- Gaps:
  1. Silhouette: ours is a perfect 1-block cube; the show rock is irregular and faceted (taller than wide, pointed top).
  2. Windup: the knee-lift stamp before the rock rises is not readable at recorder distance (caster is about 60 px tall).
  3. Rise: the show rock rises in about 0.3 s with dust jets shooting up at its base; ours rises with a low grey strip.
- Suggested fix: a rough-rock render mode for thrown earth: in `client/earth/EarthBlockConstructRenderer.java`
  draw the construct as 2 to 3 offset, slightly rotated sub-boxes (for example 1.0 x 1.15 x 0.8 plus a 0.6 cap)
  instead of one unit cube when it is flying (EarthFists, EarthquakeStompEarthBomb, EarthWallRockShield). Keep the
  block texture.
- Priority: M (rock throw is the most common earth move; it already reads, the cube is the main tell).
- FIXED 8910f087, 1556dbf2: new RockShapes (ROUGH, BOULDER, DISC) render modes; earth_fists uses a stepped boulder from loose ground and a rough rock from solid rock; upward dust jets at the rise. earth_fists_primary_tap.jpg @21 shows a stepped round lump, not a cube. Knee-lift stamp still not readable (gap 2 left). The dust is still heavy and brown until item 06.
- FIXED 943ec4cd: the tap is now knee lift (0.2 s), stamp (0.3 s), scoop, punch at 0.6 s; the rock waits in its hole and leaves the ground on the stamp with dust jets. earth_fists_primary_tap_caster.jpg @16.67 leg raised forward, @19 stamp crouch, @21-26 rock rises in dust, impact @30; head and limbs attached in 10 fps frames. Left: the rig has no knee joint, so the knee lift is a straight raised leg.

## 02 Jump stomp tilts the floor (Hippo)  ->  earthquake_stomp, primary tap
- Show: p5 4:42.0 to 4:48.3. Windup 4:42.0: deep sumo squat. 4:43.0: two-footed jump, about 0.5 m off the floor.
  4:44.0: lands in the squat. 4:44.7: a low dust line runs along the floor from his feet toward the opponent.
  4:46.8 to 4:48.3: a large floor plate under the opponent tips up into a steep ramp (about 30 to 40 degrees);
  the Boulder is thrown off balance and slides on it.
- Ours: earthquake_stomp_stomp_tap.jpg. Knee lift @16.67-21, slam @24, chunks burst round both husks and they are
  thrown straight up @24-36; low dust after. Side-by-side: cmp/earth/02_earthquake_stomp.jpg.
- Verdict: GAP.
- Gaps:
  1. Body: show is a two-footed jump and landing in a squat; ours is a one-leg knee lift and stamp (fine for Toph-style
     stomps, but no jump variant exists).
  2. Effect path: show sends a visible line from the caster to the target, then the ground under the target tilts;
     ours erupts at the targets at once with nothing between.
  3. Impact: show tips a whole floor plate (several blocks) into a ramp; ours throws loose chunks and the targets go
     straight up.
- Suggested fix: in `ability/earth/EarthquakeStomp.java` (primary tap), before the slam effect at the target, run a
  2-tick-per-block dust/crack line from the feet to each target (reuse the fissure cell walk, `CELL_TICKS`), and at
  the target tilt a 3x3 plate with `rock_column_ground_shift`'s plate visual pitched 30 degrees instead of only
  chunks. Optional: a `jump` start in `earthquake_stomp_windup.json` when the charge is full.
- Priority: M.
- FIXED d2f3e786: a dust/chip line runs heel to each target at 2 ticks per block (StompPlate, capped 20 ticks) and the effect waits for it; a 3x3 plate tips to 30 degrees under the target over 4 ticks and the target skids sideways and up off it; chunks reduced. earthquake_stomp_stomp_tap.jpg @35-50 shows the tilted ramp with both husks thrown off it. KEPT OURS: the one-leg knee-lift stamp (no two-footed jump). Left: large heel chunks @24-30 hide the short dust line at this camera.

## 03 Slab pull and hurl (Boulder)  ->  earth_wall_rock_shield, modifier tap
- Show: p5 4:49.8 to 4:51.8. 4:50.3: crouched, he tears a slab up out of the floor. 4:50.7: the slab stands against
  his shoulder: a flat rectangular plate about 1.8 m tall, 1.0 m wide, 0.3 m thick (as tall as he is). 4:51.0:
  shoulder and palm shove. 4:51.2: the slab flies flat face first. 4:51.8: it smashes on the Hippo in a pale burst.
  Lift to impact about 1.5 s.
- Ours: earth_wall_rock_shield_tap.jpg. A 1.4-block dirt cube is already held in front of the waist @7, thrown @13,
  hits @17 and breaks into chunks @19-26. Side-by-side: cmp/earth/03_earth_wall_rock_shield.jpg.
- Verdict: GAP.
- Gaps:
  1. Silhouette: ours is a cube (`SLAB_SCALE = 1.4f`, uniform); the show piece is a thin plate, 6x taller than thick.
  2. Pull-up: the tear-out from the floor is not in the take (the slab is already held at the first tile).
  3. Hold: show holds it upright beside the shoulder; ours holds a cube at waist height in front of the body.
- Suggested fix: `ability/earth/EarthWallRockShield.java`: replace `drawScale(SLAB_SCALE)` with a non-uniform
  scale (about 1.1 wide x 1.9 tall x 0.35 thick) facing the target; that needs a `drawScale(x, y, z)` on
  `entity/earth/EarthBlockConstruct.java` (today `drawScale(float)` sets one render scale) and in
  `EarthBlockConstructRenderer`. Lift it at the shoulder (LIFT_HEIGHT 2.0 to about 1.0, beside the body).
- Priority: H (slab tear-out and hurl is a stock earth move; the cube does not read as a slab).
- FIXED 8910f087, 1556dbf2, 5495e5a8: synced non-uniform drawScale; the slab is a 1.1 x 1.9 x 0.35 plate torn out of the floor with chips (earth_wall_rock_shield_tap.jpg @7-9), held upright beside the right shoulder @11-13, thrown, pale burst @18-23. KEPT OURS: the plate is turned 45 degrees when held and 25 degrees in flight (not face first), so it reads as a slab and not a post from the side camera.

## 04 Overhead boulder throw (Hippo)  ->  earthquake_stomp_earth_bomb, modifier tap
- Show: p5 4:58.0 to 5:04.7. 4:58.0 to 4:59.3: the Hippo holds an irregular boulder wider than his torso (about
  2 m) above his head in both arms. 5:02.3: it falls. 5:03.0 to 5:04.7: it lands in a tall pale dust plume, about
  3 m high, that rises and spreads for more than 1.5 s.
- Ours: earthquake_stomp_earth_bomb_tap.jpg. A 1-block dirt cube is pulled out in front @19-28, flies up @31-36,
  lands on the target @39 with chunks; brown dust about 2 blocks tall @43-52. Side-by-side:
  cmp/earth/04_earthquake_stomp_earth_bomb.jpg.
- Verdict: CLOSE.
- Gaps:
  1. Size: ours 1 block, show about 2 blocks (wider than the body).
  2. Hold: show carries the rock over the head in the hands; ours floats in front of the caster (the clip raises
     the arms to -158 degrees, but the rock is not over the head in the sheet).
  3. Landing plume: ours is brown and about 2 blocks; show is pale, about 3 blocks, and keeps rising.
- Suggested fix: `ability/earth/EarthquakeStompEarthBomb.java`: drawScale 1.8 to 2.0 on the rock and raise it to
  over the caster's head (RISE_HEIGHT 2.6 measured above the head, offset 0 forward) before the throw; impact plume
  via `EarthLook.billow` with radius 1.5 and a lighter tint (see 06).
- Priority: M.
- FIXED 1556dbf2, d5fcb243: rock is a 2.2-wide tumbling disc (round-2 item 08) carried over the caster's head (earthquake_stomp_earth_bomb_tap.jpg @21-36), pale plume about 3 blocks tall (radius 1.5) @43-52. Looking up more than 30 degrees throws it along the look (about 16 blocks; GameTest earthquakeStompEarthBombLookingUpThrowsStraight); not recorded.

## 05 Angled pillar launch (Boulder vs Fire Nation Man)  ->  rock_column, primary tap
- Show: p5 5:50.3 to 5:57.7. 5:50.3: a square-section pillar (about 1 m across, flat top) has already shot out of
  the floor at a slant, at least 5 m long. 5:56.3: stamp. 5:56.7 to 5:57.0: a second slanted pillar (about 20 to 30
  degrees off vertical) punches out in 2 to 3 frames (about 0.1 s) under the man, rubble at the base. 5:57.7:
  he is thrown up AND away into the sky (more than 10 m).
- Ours: rock_column_tap.jpg. Lunge @16.67, a 1x3 column rises straight up under the target @21-23 (RISE_TICKS 5 =
  0.25 s after ERUPT_TICKS 9), target launched straight up about 5 blocks and lands next to the column @45-52.
  Side-by-side: cmp/earth/05_rock_column.jpg.
- Verdict: CLOSE.
- Gaps:
  1. Angle: ours always `Direction.UP` when a target is hit; show slants the pillar away from the caster.
  2. Length: ours 3 blocks; show 5 or more.
  3. Speed: show extends in about 0.1 s; ours 0.25 s.
  4. Launch: show throws the target up and away along the tilt; ours straight up, the target falls back by the column.
- Suggested fix: `ability/earth/RockColumn.java` `column(...)`: for a target hit, give the rising constructs a lean
  (tilt the step vector 20 to 25 degrees away from the caster) and launch along it (in `erupt`, add
  `heading * 0.6` to the velocity). Shorten `RISE_TICKS` from 5 to 3. `EarthRules.columnHeight` minimum 4.
  Real blocks can stay vertical; the slant can be only the construct visual plus the launch vector.
- Priority: M.
- FIXED e42fb93c: target column at least 4 blocks, RISE_TICKS 5 to 3, rising constructs lean 22 degrees away from the caster, launch adds heading x 0.6; rock_column_tap.jpg @30-33 shows the leaning column and the target thrown up and away. KEPT OURS: the real blocks stay a vertical column (only the visual leans), so world edits stay predictable.

## 06 Dust clouds  ->  dust_cloud, primary tap
- Show: p5 5:59.3 to 6:05.0 (impact cloud): the cloud is full size 0.7 s after impact, opaque, pale khaki/cream
  cartoon billows 2 to 3 bender heights tall with dark rock flecks inside, and it hangs about 5 s. p5 9:04.7 to
  9:09.0: flat dust banks at waist height roll along the floor on both sides of Toph.
- Ours: dust_cloud_primary_tap.jpg. First small puff @33 (1.0 s after release), still thin @42, full cloud only
  @68-85 (2.75 to 3.6 s), mid brown and half transparent, hangs to @172. Side-by-side: cmp/earth/06_dust_cloud.jpg.
- Verdict: CLOSE.
- Gaps:
  1. Onset: show is full within 0.7 s; ours needs about 2.8 s.
  2. Colour/value: show dust on an earth floor is pale cream; ours is the dark brown of the ground map colour.
  3. Opacity: show billows are solid; ours are see-through puffs.
- Suggested fix: `ability/earth/DustCloud.java`: on the first stamp (`STAMP_TICKS[0]`) spawn a full-radius burst
  (`EarthLook.cloud` with the final radius and 2x count) instead of `CLOUD_RISES_ON_STAMP = 3` building it up.
  Lighten dust colours by about 35 percent toward cream in `primitive/earth/EarthRamps.java` (`forMapColour`, the
  dust ramp only) so dirt dust reads pale like the show. This also lifts the dust in every other earth move.
- Priority: M.
- FIXED 94c0b0cd, 90179130: the first stamp fires a full-radius burst (34 puffs, 90-tick life); dust ramps 35 percent toward cream; puffs more opaque (alpha 0.92/0.72); cloud 4.4 blocks tall. dust_cloud_primary_tap.jpg: large cloud at @33 (1.0 s after release), solid billows hang to @172. Left: colour reads tan/khaki on the dirt stage, not cream; the gameplay blind still starts at stamp 3 (GameTest pins it).

## 07 Arms-up earth wave (Earth Rumble fighter)  ->  earth_wave_outward_surge, modifier tap
- Show: p5 6:11.7 to 6:14.3. 6:11.7 to 6:12.3: both arms raised straight overhead. 6:12.7 to 6:13.7: a slanted sheet
  of floor rises and surges forward like a breaking wave, its crest a mass of loose rubble. 6:14.3: a fighter
  rides the rubble.
- Ours: earth_wave_outward_surge_tap.jpg. Crouch @16.67, a band of tilted dirt slabs and grey blocks heaves up
  @21-24 and rolls out to the husks @26-29; both thrown @36-38. Side-by-side:
  cmp/earth/07_earth_wave_outward_surge.jpg.
- Verdict: CLOSE.
- Gaps:
  1. Pose: show raises both arms overhead before the wave; ours crouches (`earth_wave_outward_surge.json` arms
     only reach -74 degrees).
  2. Crest: show crest is loose rubble spraying forward; ours is a few big tilted blocks.
- Suggested fix: add an arms-overhead beat (arms x about -170 degrees for 0.25 s, then sweep down and forward) at
  the start of `player_animation/earth_wave_outward_surge.json`; spray small chips off the leading edge in
  `world/earth/EarthWaveVfx.java`.
- Priority: L.
- NOT FIXED (round 1 of 3) 290b8d53, 769c8949: the clip now has an arms-overhead beat (0.1 to 0.25 s) and a palms-to-ground end, and loose sources draw a 3 to 4 block particle crest with chips. earth_wave_outward_surge_tap_jing_caster.jpg @16.67-19 shows a forward lunge; both arms overhead is not readable at this camera. The loose crest is not seen (the stage floor is dirt and stone). Next round: longer overhead hold, loose-floor take.
- FIXED 96daf25a, 4870e14b (round 2): both arms held up in a spread V for 0.4 s, upright, torso turned to the camera, then the push at 0.7 s (PUSH_TICKS 8 to 14) and a palms-to-ground slam. earth_wave_outward_surge_tap_jing_caster.jpg @18-23.33 hands up either side of the head, push stance @26. On loose ground (new tap_gravel take) the crest is a dense gravel spray 3 to 4 blocks high with chips ahead (earth_wave_outward_surge_tap_gravel.jpg @31-33). Left: arms in a V, not straight up (straight up hides behind the head from the side); the gravel crest reads as a tall rubble burst, not a clean forward-curling sheet.

## 08 Seismic sense (Toph)  ->  seismic_sense, primary tap
- Show: p5 7:22.7 to 7:39.7. 7:26.7 to 7:28.0: close-up of the bare foot on the floor; the picture turns
  monochrome. 7:28.7 to 7:29.7: 3 to 4 thick white concentric rings pulse out from the foot at once. 7:30.3 to
  7:31.0: the opponent is a grey figure with bright white horizontal bands sliding over the body. 7:34.0 to
  7:35.0: rings spread round the opponent's feet. 7:38.3 to 7:39.7: a hidden person in the dark is drawn only as
  white bands.
- Ours: seismic_sense_primary_tap.jpg. Toe tap @19-21, one thin gold ground ring @26-33 and @45, the two hostiles as
  red blobs and the sheep as a green blob through the wall, a blue cavity box; the world keeps its colours.
  Side-by-side: cmp/earth/08_seismic_sense.jpg.
- Verdict: GAP.
- Gaps:
  1. Palette: show is black-and-white with white rings and white figures; ours is gold rings plus red/green/blue.
  2. Rings: show has 3 to 4 thick rings at once (ring width about 0.3 block); ours one thin ring per second.
  3. Figures: show draws a human shape with bright horizontal bands; ours draws a soft coloured blob that at
     recorder distance does not read as a body.
  4. No dimming of the world (the show's strongest cue).
- Suggested fix: colours and timing live in `core/earth/SeismicOverlayStyle.java` (`ringRgb(fidelity)`, the
  `RGB` kind table, `RING_PERIOD = 20`, `ringWidth`), drawing in `client/earth/SeismicOverlayRenderer.java`
  (ground rings around line 101). Ring colour to white, 3 rings per pulse spaced 1.5 blocks (or RING_PERIOD 20 to
  7 for the first second), wider bands; draw felt bodies white with 2 to 3
  bright horizontal bands that move down the body with each pulse (keep hostile/passive tint only as a faint edge);
  add a short grey-out (desaturate and darken the world 60 percent for about 0.6 s on each tap) with a fullscreen
  overlay or post pass. Keep the cavity box but use a white wire.
- Priority: H (Toph's signature, shown at length and very stylised).
- FIXED c453574d, 51a167a2: world greys out to 60 percent for 0.6 s per tap, 4 white rings 0.3 block wide spaced 1.5 blocks per pulse, felt bodies grey with 3 white bands sliding down (kind tint only as a faint edge), white cavity wire. Seen in seismic_sense_primary_tap.jpg @23.67-36 and frame 75. Left: the grey-out keeps a blue-grey tint (no true desaturation shader).
- FIXED bbc865d1, a4e1d494 (round-2 item 10 numbers): 5 rings at once 1.0 block apart, 0.4 wide, out to 5.5 blocks; body bands climb feet to head in 16 ticks, then the head glows; grey-out now neutral grey. seismic_sense_primary_tap.jpg @26-52 shows the rings and banded bodies, no blue cast.

## 09 Kick, line runs across the floor (Toph vs Boulder)  ->  rock_column, primary full (rut stream); also earthquake_stomp_fissure, full
- Show: p5 7:40.3 to 7:46.3. 7:40.3 to 7:40.8: high lift of the lead leg (side kick). 7:41.3: the foot plants
  with a spray of chips. 7:42.0 to 7:43.5: a narrow trail of upturned chips, knee high, runs straight across the
  arena (about 15 to 20 m in about 1.7 s, about 10 m/s) to the Boulder. 7:46.3: he is knocked off his feet and
  thrown down. Afterwards only a scar line is left.
- Ours: rock_column_full.jpg. 1.8 s crouched charge, release @47, a line of 1-block dirt and stone cubes stands up
  from the caster to the husks @53-58 (2 ticks per block = 10 blocks/s), husks thrown high @61-70, the blocks
  stay. earthquake_stomp_fissure_full.jpg shows a thin crack line running @53-63, then targets thrown: closer to the
  show's thin line. Side-by-side: cmp/earth/09_rock_column_full.jpg.
- Verdict: CLOSE.
- Gaps:
  1. Debris: show is a spray of small chips at knee height; ours raises a row of solid 1-block blocks (a low wall).
  2. Afterwards: show leaves a scar; ours leaves blocks standing.
  3. Windup: show is a leg lift and kick plant; ours a long crouched charge (fine for a held move).
  Speed already matches (`STEP_TICKS = 2`).
- Suggested fix: `ability/earth/RockColumn.java` `rutStream`: raise protrusions as constructs that sink back after
  about 1 s (or only every 3rd cell as a block, the rest chip spray via `RockColumnVfx.rut`), so the travelling
  head reads as a spray, not a wall.
- Priority: M.
- FIXED d2f3e786: the rut raises no real blocks; each cell sprays chips with a small lump, every third cell a 0.8 phantom rock that stands 18 ticks then sinks; a crack decal scar stays. rock_column_full.jpg @52-62: chip spray, no wall, nothing standing afterwards; targets still thrown. Left: the scar is faint on the mixed floor.

## 10 Stomp, bulge runs to the target, column under the feet (Toph vs Aang)  ->  rock_column, primary tap
- Show: p5 8:50.4 to 8:53.1. 8:50.7: weight shift. 8:50.9 to 8:51.1: heel lift and stamp, chips at the foot.
  8:51.4 to 8:52.1: a knee-high mound of sharp chips and dust runs along the floor to the target (about 12 m in
  0.8 s, about 15 blocks/s). 8:52.2 to 8:53.1: a rock about 1 m across pops up under the target's feet with a
  dust spray and throws him.
- Ours: rock_column_tap.jpg. Forward lunge with an uppercut arm @16.67-19 (no stamp), nothing between caster and
  target, column appears under the target @21-23. Side-by-side: cmp/earth/10_rock_column_toph.jpg.
- Verdict: GAP.
- Gaps:
  1. Missing travel: the show's cause-and-effect line from the foot to the target is absent; ours pops from nowhere.
  2. Body: show is an upright heel stamp; ours a lunge with the right arm up to -166 degrees
     (`rock_column_release.json`).
- Suggested fix: in `ability/earth/RockColumn.java` `column(...)` when a target is hit and the distance is over
  3 blocks, schedule a travelling bulge (chip spray plus a 0.5-block dirt lump construct, 1 tick per 0.75 block)
  from the caster's feet to the target and start the existing rise when it arrives (ERUPT_TICKS becomes
  distance-dependent, capped at about 0.8 s). Add a heel-stamp start (right leg x about -40 then slam to 0 in
  0.1 s) to `rock_column_windup.json`.
- Priority: H (the most recognisable Toph attack, seen twice in p5).
- FIXED e42fb93c, c5d7ff89: new upright heel-stamp release clip (leg lift @16.67, plant @19 in rock_column_tap_caster.jpg); a chip mound with a 0.5-block dirt lump runs feet to target at 0.75 block/tick (rock_column_tap.jpg @21-28), then the column erupts under the target @30. Left: the mound travel is capped at 7 ticks (0.35 s vs about 0.7 s in the show); dust is heavier than the show.

## 11 Two-palm shove, boulder and dust wave (Toph vs Aang)  ->  earth_fists, primary full
- Show: p5 9:10.0 to 9:14.8. 9:10.3: both hands chambered at the side. 9:10.6: two-palm shove; a large rock
  breaks off in front. 9:11.0: a round boulder about 1 m flies low with a dust trail. 9:12.4: a second boulder
  flies at Aang inside a burst of dust. 9:13.4 to 9:14.8: a waist-high wall of dust rolls over him and pushes him
  out of the ring.
- Ours: earth_fists_primary_full.jpg. Crouch charge with the rock growing in front @28-44, punch @47-53, the
  rock flies and hits @62, husk thrown @65-70. Side-by-side: cmp/earth/11_earth_fists_full.jpg.
- Verdict: CLOSE.
- Gaps:
  1. Shape: cube vs round boulder (see 13).
  2. Push: show adds a rolling dust wall that shoves the target; ours has only the rock.
  3. Punch: show is a two-palm shove; ours a single fist (fine; both appear in the show).
- Suggested fix: rough or round rock render (01/13); on full release spawn a low forward dust wall
  (`EarthLook.billow` along the throw line, 1.2 blocks high, 3 blocks long, moving with the rock).
- Priority: L.
- FIXED (shape part) 8910f087: the charged throw is a stepped boulder (earth_fists_primary_full.jpg). The rolling dust wall is batch G.
- FIXED 943ec4cd: EarthFistsDustWall rolls a 3 wide, 1.2 high dust wall with the charged rock and shoves each creature once (0.35). earth_fists_primary_full.jpg @62-74 shows the wall rolling from the caster to the targets, husks thrown back @70-78. Left: the dust is still brown, not pale.

## 12a Sand storm and sand vortex (Si Wong sandbenders)  ->  dust_cloud_summon_the_storm, modifier tap
- Show: p6 9:13.0: a sand storm wall taller than 10 m behind the sandbenders. 9:30.5 to 9:33.0: a sand vortex with
  spiral rings carved in the sand floor and flying sand streaks round it. 9:37.5: inside the storm the whole picture
  is ochre haze.
- Ours: dust_cloud_modifier_tap.jpg (dirt stage). Pale streaks and brown puffs circle the caster at about 2 blocks
  radius and 2 blocks height @16-43. sand_spout_primary_full.jpg: a thin twisting sand funnel lifts the caster
  about 7 blocks. Side-by-side: cmp/earth/12_sand.jpg.
- Verdict: GAP.
- Gaps:
  1. Scale: show storm and vortex are 10 m or more; ours is a 2-block ring around the caster.
  2. Colour: the take is on dirt, so it is brown; the show's sand look (ochre haze) is not shown.
  3. Ground: show carves spiral lines into the sand floor; ours leaves the floor unchanged.
- Suggested fix: `world/earth/DustCloudVfx.java` storm (`BAND_Y`, `STORM_TURN`): on sand scale the radius to
  5 to 6 blocks and the bands to 4 blocks high, ochre tint; add a ground spiral of sand particles. Re-record on the
  sand stage.
- Priority: M.
- FIXED 94c0b0cd, 90179130: on sand the storm radius is 5.5 with 5 bands up to 3.9 blocks and a ground spiral; the showcase take now stands on a 17x17 sand floor. dust_cloud_modifier_tap.jpg @16-52: a large ochre sandstorm round the caster and both targets. Left: the ground spiral is not readable in the sheet, and the camera sits inside the storm, so the 10-block wall silhouette is not seen.

## 12b Sand sailing (Si Wong sandbenders)  ->  MISSING
- Show: p6 8:51.0 and 9:12 to 9:15: sandbenders ride wind-and-sand sailers; each throws a sand plume behind
  to drive the sailer across the dunes.
- Ours: no ability or item propels a craft or the bender across sand with a sand jet. sand_spout lifts the bender
  vertically only.
- Verdict: MISSING.
- Suggested fix: a sand_spout variant (or a shift variant on the sand sailer item if one exists in
  `docs/superpowers/evidence/earth-gear/`) that pushes the rider forward at about 8 blocks/s with a trailing sand
  plume while on sand.
- Priority: L (one scene, not a combat move).
- FIXED de25fc8a, 95422c9b, 913fe2c1 (new variant): avatarbending:sand_spout_sail, SHIFT slot of sand_spout (ADEPT, 12 chi). On sand or red sand it drives the bender along the look at 8 blocks/s (10-tick ramp, steering at most 9 degrees per tick), coasts 8 ticks off sand, ends on sneak or a second cast (the mod's line-skating pattern, not hold-to-sail, since earth casts fire on release); thick plume behind, low wide stance with both arms back (new clips sand_spout_sail and _loop). Reuses the sand_spout sounds and sand_hiss, no new cue; no new VfxRamp (AIR_DUST). SandSailRulesTest and 6 GameTests. sand_spout_sail_shift_tap.jpg @19-25 plume erupts, @31-86 low crouch driving left to right with sand streaming behind, @92-123 coast and stop. Left: the plume is tan, not ochre; no sailer craft item (optional).

## 13 Round boulders (invasion benders; Aang on the drill)  ->  earth_fists, primary tap
- Show: p10 7:31.5 to 7:37.5: two earthbenders kick round boulders about 0.6 m across along the ground; the
  boulders fly low at shin to knee height and crack the tank's window at 7:36.5. p6 10:58.8 to 11:00.5: Aang
  flicks perfectly round rock balls about 1 m across off the ground with a ring of dust; they fly in an arc.
- Ours: earth_fists_primary_tap.jpg. 1-block cube lifted to chest height and punched @19-26. Side-by-side:
  cmp/earth/13_earth_fists_boulders.jpg.
- Verdict: GAP.
- Gaps:
  1. Shape: round boulders in both scenes; ours always a cube.
  2. Launch: show kicks the rock from the ground at shin height; ours lifts to chest height and punches. There is
     no kick-launch variant.
- Suggested fix: a "boulder" render mode in `client/earth/EarthBlockConstructRenderer.java` (rounded voxel ball
  made of 3 stacked boxes of 0.6/1.0/0.6 width, rolling spin) used by EarthFists when the source is loose
  (sand, gravel, dirt) and by the Earth Smash variant; optionally a low kick-launch path in `EarthFists`.
- Priority: M.
- FIXED (shape part) 8910f087: loose-source rocks render as a stepped round boulder with spin. No kick-launch variant (not done).
- FIXED 943ec4cd: a tap with the look more than 20 degrees down is a kick: a 0.7 round boulder pops up ahead of the feet and skims the floor at shin height (no gravity) to the nearest target within 22 degrees, with a launch dust ring (EarthFistsRulesTest, kick GameTests). earth_fists_kick_primary_tap.jpg @19-24: leg sweep, low boulder, target hit @24. Left: the boulder is small at this wide camera; a level look never kicks.

## 14 Lava (Roku's volcano)  ->  lavabending, primary full and primary tap
- Show: p9 9:04 to 10:44 (natural lava, no lavabender). Lava is opaque: dark red-brown crust plates with bright
  yellow-orange glowing cracks between them; it moves slowly and heavily. 9:42.5 to 9:44.0: a lava spout rises
  from the lake as an opaque, blobby red column with droplets. 10:24: a lava wall. Cooled lava is dark grey rock.
- Ours: lavabending_primary_full_r3.jpg: a translucent orange box about 1.5 x 4 blocks with spiral helix ribbons
  round the target @59-125, cooling to a black pillar @133 and steam @140-147. lavabending_primary_tap_r5.jpg:
  a glowing orange orb from the hand with a ring flash, burns a crate @33-36. Side-by-side:
  cmp/earth/14_lavabending.jpg.
- Verdict: GAP.
- Gaps:
  1. Material: ours is see-through with helix stripes (reads as a fire tornado or force field); show lava is
     opaque crust with glowing cracks.
  2. Tap projectile: reads as a fireball (bright orb, flash ring); show lava would be a heavy glob that arcs and
     splashes.
  3. The cooled black pillar matches the show's cooled rock (keep).
- Suggested fix: `client/earth/LavaConstructRenderer.java` and `world/earth/LavaLook.java`: opaque dark-red crust
  with emissive yellow crack veins (Voronoi-style cells, slow scroll), drop the helix ribbons, add a blobby top
  and dripping drops; tap glob with gravity arc and a splash of crust chips instead of the ring flash. Note: the
  final review says lavabending is deferred (no roster id), but the classes and sheets exist; confirm whether it
  ships before spending on it.
- Priority: M.
- FIXED fa7e6291, 5d33248d, 169ed4ad: lavabending ships (EarthRosterTest). New procedural Voronoi crust/crack textures (build_scripts/vfx/gen_lava_textures.py) and LavaPainter: the column is an opaque uneven dark-red crust with emissive orange/yellow cracks, no helix (lavabending_primary_full.jpg @66-125); the cooled black pillar is kept (@133). The tap is a tumbling cracked glob under gravity (0.02 b/t^2), with crust chips and a few drops on impact, no flash or ring (lavabending_primary_tap.jpg @26-37). Left: the crack cells are large and regular; the column top and drops are out of the recorder frame; the arc is small at crate range.

---

## Not judgeable from these parts
No show reference in p5/p6/p9/p10/p11 for: metalbending (all variants), earth_armor (all), earth_gauntlet (all),
rock_gloves (all), slab_shackles (both), mire (all; the p6 10:18 to 10:26 drill slurry is not bending), sand_spout
(no spout seen), earth_wall plain tap/full and earth_shelter, earth_wave ride and earth_elevator, earthquake_stomp
hammer, seismic truth-seeing and cavity probe, dust stepping. These need other episodes (for example Toph's
metalbending in "The Guru"/"The Earth King" era, the Dai Li in Ba Sing Se, Haru/Omashu episodes).

## Top fixes (ranked)
1. Seismic sense look (08, H): white multi-ring pulses, banded white human silhouettes, short world grey-out.
   `core/earth/SeismicOverlayStyle.java`, `client/earth/SeismicOverlayRenderer.java`.
2. Travelling bulge before the column (10, H): `ability/earth/RockColumn.java` `column(...)` plus a heel-stamp
   start in `rock_column_windup.json`.
3. Thin slab for the rock shield (03, H): non-uniform `drawScale` on `EarthBlockConstruct`, used by
   `EarthWallRockShield` instead of `SLAB_SCALE = 1.4f`; lift beside the shoulder.
4. Rough and round rock render modes (01, 11, 13, M): `client/earth/EarthBlockConstructRenderer.java`.
5. Dust onset and colour (06, M, affects every earth move): full first burst in `DustCloud`, paler dust ramp in
   `primitive/earth/EarthRamps.java`.
6. Angled pillar with an up-and-away launch, faster rise (05, M): `RockColumn.column`/`erupt`, `RISE_TICKS` 5 to 3.
7. Lava material (14, M): opaque crust with glowing cracks, no helix; heavy glob tap. `LavaConstructRenderer`,
   `LavaLook` (only if lavabending ships).
8. Stomp line plus tilted floor plate (02, M): `EarthquakeStomp` primary tap.
9. Sand storm scale and sand look on sand (12a, M): `DustCloudVfx` storm constants; re-record on sand.
10. Rut stream as a chip spray that leaves a scar, not a block wall (09, M): `RockColumn.rutStream`.

## Re-record wanted (10 fps, do not run while other work shares the machine)
- rock_column_tap with a closer caster camera: the stance and arm motion are about 60 px tall in the current sheet,
  so the presence or absence of a stamp cannot be judged.
- earth_wall_rock_shield_tap starting before the lift (the current take starts with the slab already held @7), to
  judge the tear-out.
- seismic_sense_primary_tap from the caster's view (first person or over the shoulder): the overlay is a client
  view effect and the third-person stage camera may not show it as the player sees it.
- dust_cloud_summon_the_storm_tap and dust_cloud_primary_tap on the sand stage, to judge the sand colour and scale.
- earthquake_stomp_earth_bomb_tap with the camera nearer the landing point, to judge the plume size.
- earth_fists_primary_tap from a closer side camera, to judge the stance (knee lift) and the rock rise.
- Lavabending sheets are r1 to r5 takes of uncertain age; re-record only after the material change.
