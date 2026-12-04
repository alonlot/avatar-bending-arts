# Earthbending: show vs mod gap list, round 2 (new footage)

Scope: the earth rows marked NEW in `catalogue_new.md` (E04, E05, E06, E09, E10, E11, E12, E13, E15, E16, E17; there
are no earth BETTER REF rows), plus the seismic sense row E18 (marked DUP, but part6_2 0:22-0:29 and part13_1
8:43-8:45 are a clearer reference than round 1 had, so it is listed as an update). Reference files are
`<hash>-1000121343_partX_Y.mp4` (640x360, 23.976 fps); times are file times (m:ss.s). Our side: committed
contact sheets in `docs/superpowers/evidence/earth/`, quoted as `sheet @ tick` (20 ticks = 1 s).
The test is "would a viewer of the show recognise this move in our frame?". Block texture is ignored; silhouette,
motion, scale and timing are judged. Sizes: 1 block = 1 m, a bender is about 1.8 blocks tall (Toph and Aang about
1.4 to 1.5 m in the show).
Round-1 items are not repeated; where the new footage changes the target the item says "UPDATES round-1 item <n>".

Show sheets and side-by-sides (scratchpad only): `scratchpad/ref/cmp2/earth/` (`E*.jpg`, `s_*.jpg` show frames;
`sbs_*.jpg` show frames above our sheet).

Verdicts: 0 MATCH, 2 CLOSE, 5 GAP, 2 MISSING, 1 KEEP OURS? (10 items from 11 catalogue rows plus E18; E10 is
folded into item 01, E11 into item 09).

Catalogue corrections found while extracting:
- E11 "rock wave crushes a tank" (part8_2 3:20-3:27): not there. 3:19-3:28 is Appa flying with Toph pointing
  off Appa's head, 3:27.5 an overhead of the city wall. 3:28-3:51 is Appa dodging boulders shot up by
  earthbenders (folded into item 09). No tank crush seen in 3:19-3:51.
- E17 "rock shackles" (part13_1 8:33-8:42): that range is Ozai crawling and Aang's close-up. Ozai lies pinned
  with rock over his forearms at 7:55.1-7:56.7 and 8:14.0-8:23.5; the binding moment itself was not found.
- E10 "Dai Li rock fist" (part8_2 1:56-2:01): it is a stomp that raises a rock block in a dust burst
  (1:56.5-1:57.0), not a thrown fist; the dust bank after it (1:59.8-2:02.0) fills the corridor.
- Dai Li rock gloves / wall clinging: not found in the scans of part8_2 2:02-3:05 and 9:31-10:38, part9_2
  0:00-0:56 and 3:05-4:25. part8_2 10:29-10:33 shows Azula clinging to a cave pillar while Aang blasts its base;
  that is climbing, not earthbending. No metalbending and no new sandbending in the new parts.

---

## 01 Wall raised as cover, then toppled (Toph, Earth King palace; also Dai Li stomp block)  ->  earth_wall, primary tap
- Show: part8_2 4:34.0 to 4:39.0. 4:34.0 to 4:35.1: Toph in a low stance beside Aang, hands come up. 4:35.4 to
  4:35.8: one monolithic slab (flat faces, sharp edges) stands up out of the street in under 0.4 s inside a huge
  tan dust plume that hides both of them to 4:36.5. 4:37.6: the slab stands next to Aang: at least 1.7x his
  height (about 2.5 to 3 m, the top is cut by the frame), about 2 m wide, about 0.5 m thick (top face visible at
  4:38.3). 4:37.9: Toph shoves it with a palm (Aang adds an air swirl); 4:38.3: it tips forward about 40 degrees;
  4:38.6 to 4:39.0 (overhead): it lands flat on the street among the soldiers and slides.
  Same move, other bender: part8_2 1:56.5 to 1:57.0, a Dai Li agent stamps and a rock block bursts up out of the
  floor in a grey dust burst in about 0.2 s and stops a thrown hook sword (dark, fast, low confidence).
- Ours: earth_wall_tap.jpg. Release @13, a 3-wide x 2-high wall of real blocks rises centre first @21-33
  (about 0.6 s, `STAGGER_TICKS = 2`) between the caster and the husks, falling crumbs, and it stays. The wall is
  about 1.1x the caster's height. Side-by-side: cmp2/earth/sbs_E13_wall.jpg.
- Verdict: CLOSE.
- Gaps:
  1. Height: ours 2 blocks (as tall as the caster); show at least 1.7x the bender (about 3 blocks).
  2. Speed: ours about 0.6 s from first block to full wall; show under 0.4 s (Dai Li block about 0.2 s).
  3. Rise effect: show throws a big dust plume at the base; ours drops a few crumbs off the top.
  4. Follow-up: show tips the wall over flat onto the enemy line; ours has no topple (the wall only stays).
- Suggested fix: `core/earth/EarthRules.wallHeight`: tapped minimum 3 (2 to 3), held 4 to 5 unchanged;
  `ability/earth/EarthWall.java` `STAGGER_TICKS` 2 to 1 so the 3 columns stand within about 0.3 s; a one-shot
  base burst in `world/earth/EarthWallVfx.curtain` (ground-coloured billow 1.5 blocks high along the wall foot,
  about 0.5 s life) on the first ring. Topple (optional, L): a second primary tap within about 3 s while looking
  at the standing wall turns its blocks into one slab construct (non-uniform scale, see round-1 item 03) that
  falls forward 90 degrees in 0.4 s and slides 3 to 4 blocks, damaging what it lands on.
- Priority: H for height and speed (two constants; the wall is the top NEW earth move), L for the topple.
- FIXED 4c6a8329, 8d777b0e (gaps 1-3): tapped wall 3 high (EarthRules.wallHeight), STAGGER_TICKS 2 to 1 (3-wide wall stands in 1 tick after the bridge beat), ground-coloured base burst on the first ring (EarthLook.wallBurst). earth_wall_tap.jpg @23.67 full-height wall in chips and dust, @26-33 it stands taller than the caster. NOT FIXED gap 4: no topple (priority L, skipped). Left: the base burst reads more as flying chips than a big plume.

## 02 Sinking a target into the ground (General Fong vs Katara)  ->  slab_shackles, primary full (earth sinking); also mire, primary full
- Show: part4_2 6:49.0 to 6:52.2. 6:49.4 to 6:50.1: close-up of Fong's fist pressing down flat onto the ground
  (arm straight down, slow press, about 0.7 s). 6:50.4: Katara is already hip-deep; the ground round her is
  loose sand in concentric ripples (a ring about 1.2 m across). 6:50.8 to 6:51.5: she sinks from hip to chin in
  about 0.7 s (about 0.8 m). 6:51.5 to 6:52.2: she stops with only the head out, stuck; the ripples settle and the
  ground keeps its own colour. No rubble, no collar.
- Ours: slab_shackles_primary_full.jpg. Release @47, the zombie sinks @47-59 (1 block in 0.5 s,
  `SINK_TICKS_PER_BLOCK = 10`) inside a ring of pale grey stone chunks; from @70 to @206 a pale rubble pile sits
  on the spot and the head no longer reads. mire_primary_full.jpg (final review): dark mud with ripple bands, the
  zombie sinks to the waist @65-74 and is fully under by @86. Side-by-side: cmp2/earth/sbs_E06_sink.jpg.
- Verdict: CLOSE.
- Gaps:
  1. End state: show holds the target with the head out (captured, not buried); ours slab version covers the
     head with the rubble collar, the mire version swallows the target whole.
  2. Surface: show liquefies the ground in rings of its own colour; ours raises a pale grey chunk collar that
     reads as a pile of stones dropped on the target.
  3. Depth: show about 1.2 m (most of the body); ours 1 block plus the collar (`sinkDepth` always 1).
- Suggested fix: `ability/earth/SlabShackles.java` `sink(...)` and `core/earth/SlabShacklesRules`: sink to
  target height minus 0.45 (about 1.5 blocks for a zombie or player) so the head stays above the surface;
  collar (`RockBindingConstruct.Shape`, `CLOSE_HEIGHT 0.38`, `DEEP_CLOSE_HEIGHT 0.62`) down to a flat ring of
  the ground's own block about 0.1 high at the neck; `SlabShacklesVfx.sinkChurn` as 2 to 3 concentric ground
  rings (radius 0.6/1.0/1.4) during the sink. Keep the mire full version as the "swallowed" quicksand.
- Priority: M.
- FIXED c6d34cc4, 8a589077: the target sinks to its height minus 0.45 (1.5 blocks for a zombie) and is held there, head out, until the binding ends (SlabShacklesRules.sinkAmount; GameTest: eye above the surface, cannot jump or walk out); the grey chunk collar is replaced by a flat ground ring about 0.1 high; 3 ripple rings during the sink; hip to chin about 0.7 s. slab_shackles_primary_full.jpg @59.67-80 sinking in dust, @101-164 only the head out on a flat ring, no rubble pile. Left: the ring is lighter than the mixed floor; the ripples read as dust, not separate rings.

## 03 Earth tent / rock dome over the bender (Aang, crystal catacombs)  ->  earth_wall_earth_shelter, shift tap
- Show: part9_2 2:56.0 to 2:58.7. 2:56.0 to 2:57.0: Aang crouched, curved rock plates fold in round him from the
  sides and close over the head (about 1 s). 2:57.8: a rounded, hemispherical mound of round cobbles, about 1.3x
  his height tall and about 2x wide (about 2 m tall, 3 m across), with a ring of dust skirting its base.
- Ours: earth_wall_earth_shelter_tap.jpg and _tap_high.jpg. Gather crouch @16-21, an octagonal ring 5 blocks
  across rises 2 blocks @23-28, a flat 3x3 roof closes @28-31 (about 0.5 s; `core/earth/ShelterShape`, radius 2).
  From the 3/4 camera it reads as a dirt box; from the high camera as a flat-topped bunker 3 blocks tall
  (1.7x the caster). Side-by-side: cmp2/earth/sbs_E16_tent.jpg.
- Verdict: GAP.
- Gaps:
  1. Silhouette: vertical 2-block sides and a flat roof; show is a dome with no straight sides.
  2. Closing: ours rises in horizontal rings straight up; show folds curved plates inward over the bender.
  3. No dust ring at the base.
- Suggested fix: `core/earth/ShelterShape`: give the shell a dome profile with stair blocks: the dy=1 ring as
  stairs with the high side toward the bender (the inner face stays full, so the shell is still closed) and the
  8 edge cells of the roof as stairs, leaving the centre cap as a full block; take the stair of the ground's
  rock look (dirt to mud brick or cobblestone, stone to cobblestone, as `ArmorRockLook` does) so the surface
  reads as rubble. If conserving material forbids stairs, draw the profile as a construct overlay that settles
  into the real blocks. Add a base billow ring in `EarthWallVfx.shelterHeave` on the first ring. Camera: see
  "Re-record wanted".
- Priority: M (the dome is the whole point of the move; the box reads only as "blocks appeared").
- FIXED (partly) 4c6a8329, 8d777b0e: the shell above the ground ring is now inward-facing bottom-half stairs in the ground's rock look (dirt to mud brick, stone to cobblestone) with a full cap, plus a base dust ring (EarthLook.billowRing). earth_wall_earth_shelter_tap_high.jpg @16.67-21 dust ring, @26.33-33 a stepped mound. Left: it reads as a stepped brick pyramid with a flat 3x3 cap, not a smooth cobble dome; the 3/4 camera sits inside it.

## 04 Rock shackles pin a downed target (Aang on Ozai)  ->  slab_shackles_slab_shackles, modifier tap (and slab_shackles primary tap cuffs)
- Show: part13_1 7:55.1 to 7:56.7 and 8:14.0 to 8:23.5. Ozai lies on his back, arms spread wide; flat rock bands
  lie over both forearms and wrists, flush with broken rock ground; he strains but cannot lift his arms. At 8:24.4
  he is up on his knees (the bending is gone). The binding moment itself is not in the footage I found.
- Ours: slab_shackles_modifier_tap.jpg. Target first cuffed at the legs @11-13; two tall dark wedges rise either
  side @19, swing in and clap over arms and torso @21-25, stay to @110, crumble @116-122. Primary tap: dark rock
  rings close on the lower legs @19-27. Side-by-side: cmp2/earth/sbs_E17_pin.jpg.
- Verdict: KEEP OURS?
- Why: the show pins a prone man by the wrists with low flat bands, which needs a lying target (mobs cannot lie
  down) and would be tiny at recorder distance. Our tall clapping wedges read at once as "bound in rock" and a
  show viewer still recognises the capture. The only real miss is that nothing is on the hands.
- Gaps:
  1. Placement: show binds the forearms/wrists; ours binds the shins (tap) and the torso (modifier).
  2. Shape: show flat bands flush with the ground; ours tall wedges.
- Suggested fix (optional): in `ability/earth/SlabShacklesSlabShackles.java`, when the slabs clap, add two small
  rock cuffs (0.35-block rings, `RockBindingConstruct`) at hand height so the arms read as held.
- Priority: L.
- KEPT OURS (coordinator decision): the rock shackles stay as they are.

## 05 Sliding palisade of slabs (Dai Li vs Toph, throne room)  ->  earth_wave_outward_surge, modifier tap
- Show: part8_2 9:26.6 to 9:30.6. 9:26.6: Toph crouched. 9:26.9: a row of thin upright slabs with jagged pointed
  tops, about 1.5x Toph's height (about 2 m), each about 0.3 m thick, packed side by side into a fence about
  5 to 6 m long, leaning about 20 degrees forward, sweeps across the floor at her; 9:27.3: reaches her (about
  0.5 s). 9:27.7: the palisade breaks into flying planks; 9:28.4: a big rectangular block is thrown through the
  hall; 9:29.2 to 9:30.6: dust.
- Ours: earth_wave_outward_surge_tap.jpg. Release @13, three crests of tilted 1-block dirt and stone blocks,
  about 1 block high, roll out @21-29 and throw both husks @33-38. Side-by-side: cmp2/earth/sbs_E15_palisade.jpg.
- Verdict: GAP.
- Gaps:
  1. Height: ours about 1 block; show about 2 blocks (above the target's head).
  2. Shape: ours chunky cubes tumbling; show thin, tall, pointed planks standing across the path like a fence.
  3. Break-up: show's planks fly apart on contact; ours sink into a berm.
  Speed already matches (about 0.4 to 0.5 s to the target).
- Suggested fix: `entity/earth/EarthWaveConstruct` SURGE mode and `world/earth/EarthWaveVfx`: on a held or
  Jing-full release draw each crest as 4 to 5 plank constructs (about 1.0 across x 2.0 tall x 0.35 deep,
  heights 1.6 to 2.2 with a pointed cap) leaning 20 degrees forward, side by side across the path; on hitting an
  entity, fling the planks up and outward. Needs the non-uniform `drawScale(x, y, z)` from round-1 item 03.
  The tap can keep the low surge (Fong's version) if the coordinator wants both.
- Priority: M (Dai Li signature; shares the slab renderer with round-1 item 03).
- FIXED 290b8d53, 769c8949: on the Jing-full release (this modifier has no held charge) the surge is a fence of 5 thin planks (0.96 x 1.6-2.2 x 0.35) with jagged pointed tops, leaning 20 degrees; the first creature hit breaks it into flung planks (GameTests earthWaveOutwardSurgeJingFullIsATallPalisade, earthWavePalisadeBreaksApartOnHit). earth_wave_outward_surge_tap_jing.jpg @23.67-29 tall grey jagged fence, @31-36 planks fly up, husks thrown. KEPT OURS: the plain tap keeps the low surge (Fong's version). Left: the whole fence breaks at once, not plank by plank; plank texture changes dirt to stone mid-run.

## 06 Arms-overhead rubble wave that curls and crashes (Tyro, coal prison rig)  ->  earth_wave_outward_surge, modifier tap; UPDATES round-1 item 07
- Show: part2_2 1:13.3 to 1:20.0. 1:13.3 to 1:14.5: a sweeping arm swing lifts a thick band of loose coal (about
  1 m thick, 6 to 8 m long) that curls round in a C arc at chest height toward the guards. 1:15.8 to 1:17.5:
  both arms rise and are held straight overhead (about 1.7 s, close-up). 1:17.9 to 1:18.3: a towering curl of
  loose coal, 4 to 5x his height, leans over like a breaking wave. 1:19.6: he drops and slams both palms flat to
  the ground; 1:20.0: the mass crashes down on the guards.
- Ours: as round-1 item 07 (crouch @16, low band of tilted blocks @21-29). Side-by-side:
  cmp2/earth/sbs_E04_coal_wave.jpg.
- Verdict: GAP (for this reference; round 1 rated the Earth Rumble wave CLOSE).
- Gaps:
  1. Pose: a second scene confirms round-1 item 07's arms-overhead beat, and adds the end: both palms slammed to
     the ground on the crash.
  2. Material: the wave is all loose rubble, no solid slabs; it curls 4 to 5 body heights high before crashing.
- Suggested fix: keep round-1 item 07's overhead beat in `player_animation/earth_wave_outward_surge.json` and end
  it with a palms-to-ground key (both arms x about -60 degrees, body bent forward, knees bent) on the crash. In
  `world/earth/EarthWaveVfx`, when the source is loose (gravel, sand, coal ore or coal block, soul sand), draw
  the crest as a forward-leaning sheet of block particles 3 to 4 blocks high instead of tilted blocks.
  The C-arc of loose coal at 1:13 has no direct match (nearest: dust_cloud_summon_the_storm's circling grit);
  not listed as its own item.
- Priority: L.
- NOT FIXED (round 1 of 3) 290b8d53: see round-1 item 07: palms-to-ground end key added, overhead beat not readable, loose-rubble crest coded but not yet seen in a take.
- FIXED 96daf25a, 4870e14b (round 2): see round-1 item 07: 0.4 s arms-up hold, palms-to-ground slam, gravel rubble crest 3 to 4 blocks high (earth_wave_outward_surge_tap_gravel.jpg @31-33). Left: the crest bursts upward more than it curls over; it is not 4 to 5 body heights.

## 07 Heap lifted into a flying island with people on it (Tyro's prisoners)  ->  MISSING
- Show: part2_2 2:15.5 to 2:22.0. 2:15.5: one arm raised. 2:16.0 to 2:17.0 (overhead): a round coal heap about
  8 m across with 5 guards on it. 2:18.0 to 2:18.5: the heap lifts off the ground and flies over the fence.
  2:19.0 to 2:22.0: a floating island (flat top, cone underneath, about 10 m wide) carries the guards out over
  the sea.
- Ours: nothing lifts a mass with creatures riding it. Nearest: rock_column_ground_shift_tap.jpg (a 1.3-block
  plate slides 1.5 blocks along the ground carrying one zombie @21-43) and earth_wave_earth_elevator (the
  caster's own block rises). Side-by-side: cmp2/earth/sbs_E05_island.jpg.
- Verdict: MISSING.
- Suggested fix: a full-charge form of rock_column_ground_shift, because ground shift already means "move the
  ground the target stands on" and already carries a rider: cut a 3x3 plate of constructs (cone of 2 smaller
  layers underneath) with everyone on it, raise it 3 blocks in 0.5 s, carry it 10 to 15 blocks along the aim at
  about 5 blocks/s, then drop it (`ability/earth/RockColumnGroundShift.java`, reuse `PLATE_LIFT`/`GLIDE_BLOCKS`
  paths with a charge branch).
- Priority: L (story scene, one shot, high VFX cost).
- FIXED 7745d9dc, c16a7177 (new form): rock_column_ground_shift with a Jing-full release (the modifier has no held charge; the tap keeps the slide) cuts a 3x3 plate of the ground's look with a 5-piece cone under the group of creatures, lifts it 3 blocks in 10 ticks, flies it about 12.5 blocks at 5 blocks/s along the aim, then drops it and it shatters; riders are carried weightless and take only their own 3-block fall; the cut ground is restored (FlyingIslandTest, 2 GameTests). rock_column_ground_shift_island.jpg @24.67-31.67 the plate lifts with all 5 guards on it, @35-63 it flies away over a square pit, @66-73 it drops and breaks. Left: riders show about 0.3 block above the plate @42-56 (client interpolation); the cone is small and grey from this camera.

## 08 Huge mound lifted, disc boulders hurled at a flying target (Ba Sing Se earthbenders)  ->  earthquake_stomp_earth_bomb, modifier tap; also earth_fists; UPDATES round-1 items 04 and 13
- Show: part8_2 3:51.4 to 3:56.5. 3:51.4 to 3:52.1: a flat-topped mound (frustum) about 3x a man's height tall
  and about 8 m across, one bender each side (dark robes, conical hats) with arms raised. 3:52.5: the mound lifts
  out of the ground. 3:52.8 to 3:53.2: two benders hold a huge rock disc over their heads. 3:54.7 to 3:56.2:
  thick round discs about 2 to 3 m across and 0.7 m thick fly up at Appa, tumbling (seen edge-on and face-on).
  3:56.5: Aang smashes one into a dust ball with chips. Also 3:46.2: soldiers stand in round pits in a plaza and a
  round boulder about 1.5 m shoots straight up out of each pit; 3:42.5 to 3:51.0: Appa dodges big rock pieces.
- Ours: earthquake_stomp_earth_bomb_tap.jpg: a 1-block cube (`drawScale(1.25f)`) is pulled out in front @19-28,
  lobbed up @31-36 and comes down on a ground target @39 (aim flattened by `EarthTargets.horizontalLook`).
  earth_fists_primary_tap.jpg: a 1-block cube at chest height. Side-by-side: cmp2/earth/sbs_E12_discs.jpg.
- Verdict: GAP.
- Gaps:
  1. Size: no thrown rock in the mod is bigger than 1.25 blocks; show discs are 2 to 3 blocks and the mound 8.
  2. Shape: flat round discs (and round boulders, round-1 item 13); ours cubes.
  3. Anti-air: show throws up at a flier; our earth bomb always lands on the ground (horizontal look).
- Suggested fix: UPDATES round-1 item 04 (size) and 13 (round rock): add a "disc" render mode next to the round
  boulder in `client/earth/EarthBlockConstructRenderer.java` (stacked boxes about 2.2 x 2.2 x 0.6, tumbling
  spin) and use it for the Jing-full earth bomb. In `ability/earth/EarthquakeStompEarthBomb.java`, when the look
  pitch is above 30 degrees, launch along the look (up to about 16 blocks) instead of the ground lob, so the
  move can hit fliers and gliders.
- Priority: M.
- FIXED 1556dbf2, d5fcb243: the earth bomb is a 2.2-wide tumbling disc, and a look above 30 degrees throws it up along the look (see round-1 item 04).

## 09 Mud / slurry bending, riding a mud mesa (Katara and Toph vs the drill)  ->  MISSING
- Show: part7_2 9:13.0 to 9:31.0. 9:13.0 to 9:14.9: both stand knee-deep in a slurry pool, arms raised, palms
  pushing. 9:15.8 to 9:18.7: a square plug of mud about 2 m wide is shoved up into the drill's mouth.
  9:19.6 to 9:21.5: the mud rises under them as a flat-topped mesa about 2 to 3 m high. 9:22.5 to 9:25.3: they
  stand on top, still pushing. 9:26.3 to 9:31.0: the drill stops and steams.
- Ours: mire_primary_full (quicksand pool under a target), mire_thick_mud (slowing patch), mire_mudbending
  (mud ball thrown, `MireMudbending`), earth_wave_earth_elevator (the caster's block rises). Nothing moves a body of
  mud as a mass. Side-by-side: cmp2/earth/sbs_E09_mud.jpg.
- Verdict: MISSING.
- Suggested fix: a hold form of mire_mudbending ("mud surge"), because mudbending is already the "move mud as a
  thing" variant: from a mire pool, push a 3-wide x 2-high mud construct forward at about 3 blocks/s that shoves
  creatures and stops at walls; standing in the pool while charging lifts the caster on a 2-block mud mesa
  (elevator logic from `EarthWaveEarthElevator`).
- Priority: L (one scene, two benders, not a duel move).
- ADDED, look NOT FIXED b9dee4f3, 91fa6522 (new form): mire_mudbending (SHIFT) with a Jing-full release (no held charge; the tap bolus is unchanged) from a mire pool or mud soil pushes a 3x2 mud wall of 6 lumps at 3 blocks/s for 4 to 8 blocks, carries creatures, stops and slumps at walls and leaves a 5 s thick-mud patch; a caster standing in the pool rides a 3x3, 2-block mesa of mud blocks that holds 70 ticks (MudSurgeTest, 5 GameTests). mire_mudbending_mud_surge.jpg @20-40 the mesa rises under the caster, @27-86 a dark lumpy mass travels to the husks and shoves one, @93-132 it slumps to a patch. Gameplay works, but a show viewer would not read it as mud: the mesa is a flat dark-grey box, the wall a cluster of dark cubes, with no gloss, drip shape or slumped profile.

## 10 Seismic sense, clearer reference (Toph's first sight; Aang finding Ozai)  ->  seismic_sense, primary tap; UPDATES round-1 item 08
- Show: part6_2 0:22.0 to 0:29.0. 0:22.0 to 0:22.8: bare foot plants, the image goes grey. 0:23.6 (overhead):
  5 crisp concentric white rings at once round Toph, band about 0.4 m wide, spacing about 1 m, out to about 5 m.
  0:25.1 to 0:25.9: a person seen from behind, grey; a bright white horizontal band sits at the ankles at 0:25.1
  and at the head at 0:25.9: the band climbs from the feet to the head in about 0.8 s, and the head then glows.
  0:29.0: rings centred on another person's feet. part13_1 8:43.0 to 8:45.3: on a black image one thick white ring
  spreads from Aang's hand on the ground, passes under Ozai at 8:43.9, then Ozai's body lights with white bands
  that rise to a bright head (8:44.4 to 8:45.3).
- Ours: seismic_sense_primary_tap.jpg: thin gold rings, red/green blobs (see round 1).
  Side-by-side: cmp2/earth/sbs_E18_seismic.jpg.
- Verdict: GAP (unchanged).
- Changes to round-1 item 08's fix:
  1. Band direction: the body bands move UP, feet to head, in about 0.8 s, and end with a bright head glow;
     round 1 said "down the body".
  2. Rings: 4 to 5 rings at once, about 1 block apart, band about 0.4 block (round 1 said 3 rings, 1.5 apart).
     A single thick ring that sweeps outward is also canon (part13_1), so one ring per pulse at 0.4 block width
     is acceptable if the count costs too much.
  3. The world grey-out is confirmed twice (part6_2 0:22.8, part13_1 8:43.0).
  Files as in round 1: `core/earth/SeismicOverlayStyle.java`, `client/earth/SeismicOverlayRenderer.java`.
- Priority: H (only if the fix lane has not finished item 08; otherwise pass these three numbers on).

---
- FIXED bbc865d1, a4e1d494: 5 rings 1.0 apart, 0.4 wide, out to 5.5 blocks; body bands climb feet to head in 16 ticks then the head glows; neutral grey-out (see round-1 item 08).

## Not judgeable from these parts
- Dai Li rock gloves and wall clinging, metalbending, sandbending: not found in the new footage I scanned (see the
  catalogue corrections above). Our rock_gloves, rock_gloves_rock_shoes/magnetization, metalbending and sand rows
  have no new reference.
- E11 tank crush: not at the catalogue time; not searched further.
- E17: the moment the shackles form (only the result is in the footage).
- E10: too dark and fast for body detail; judged only as "stomp raises a block in a dust burst".

## Top fixes (round 2)
1. Taller, faster earth wall (01, H): `EarthRules.wallHeight` tapped minimum 3, `EarthWall.STAGGER_TICKS` 2 to 1,
   base dust burst in `EarthWallVfx.curtain`.
2. Seismic sense numbers for the fix lane (10, H): bands climb feet to head in 0.8 s with a head glow; 4 to 5
   rings 1 block apart, 0.4 block wide.
3. Shelter as a dome, not a box (03, M): stair-stepped profile in `core/earth/ShelterShape`, base dust ring.
4. Sinking leaves the head out, flush ground ripples instead of a rubble collar (02, M): `SlabShackles.sink`,
   `SlabShacklesRules`, `SlabShacklesVfx.sinkChurn`.
5. Palisade of tall thin planks for the held outward surge (05, M): `EarthWaveConstruct` SURGE mode,
   `EarthWaveVfx`; depends on round-1 item 03's non-uniform scale.
6. Disc boulders and an upward launch for the earth bomb (08, M): disc render mode in
   `EarthBlockConstructRenderer`, pitched launch in `EarthquakeStompEarthBomb`.
7. Wall topple on a second tap (01, L): slab construct falls flat and slides 3 to 4 blocks.
8. Palms-to-ground end key and loose-rubble crest for the surge (06, L): `earth_wave_outward_surge.json`,
   `EarthWaveVfx`.
9. Small wrist cuffs when the shackle slabs clap (04, L): `SlabShacklesSlabShackles`.
10. Flying-island ground shift and mud surge variants (07, 09, L): `RockColumnGroundShift`, `MireMudbending`.

## Re-record wanted (10 fps, do not run while other work shares the machine)
- earth_wall_tap from the side at about 8 blocks with the caster beside the wall, after the height change, so the
  wall-to-body ratio (target 1.7x) can be judged.
- earth_wall_earth_shelter_tap from a level side camera at about 8 blocks: the 3/4 camera is inside the dome's
  footprint and the high camera looks down, so neither shows the dome's profile.
- slab_shackles_primary_full with the camera about 5 blocks from the target at head height, to judge the
  head-out end state and the collar.
- earth_wave_outward_surge_tap (and a held take, if the palisade lands) from the side, to judge crest height.
- earthquake_stomp_earth_bomb aimed at a raised or flying target, if the upward launch is added.
