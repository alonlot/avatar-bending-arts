# Airbending and Avatar gap list, round 2: new show footage vs avatarbending (Forge 1.20.1)

The test is the same as round 1 (`docs/superpowers/sdd/show-compare/gaps_air.md`): "would a viewer of the show
recognise this move in our frame?". Show colours were sampled from 640x360 frames with pixel masks (only the effect's
pixels, quantiles 10/50/90 %). Hex values are approximate, and scene lighting shifts them, which matters a lot in
round 2 (see the systemic update below). Our side was judged from the committed contact sheets in
`docs/superpowers/evidence/air/` and `docs/superpowers/evidence/npc/` and from the code on the current checkout
(`275bc0a6`). No new recordings were made. Branch `lane-show-air` (the round-1 fix lane) is not on this checkout,
so its changes were not seen.

Time codes are `part m:ss.s`. File map: part1_1 = 91fc1210, part2_2 = e4816171, part3_2 = 619703ca,
part4_2 = 6d0493b4, part7_2 = cc3941c1, part10_2 = e192cfb2, part13_1 = 2db53112 (all `*-1000121343_<part>.mp4`
in the uploads folder). Show frames and side-by-side images are only in the scratchpad (`ref/cmp2/air/`:
`s01..s09` show sheets, `o1..o5` our sheets, `01..10_*.jpg` side by side, `fr/` single frames). None of them are
part of this file.

## Scope

- Judged (catalogue NEW / BETTER REF): A01, A02, A03, A04, A05, A07, A08, A12 (air); V04, V05 (avatar/other).
- Left to the water agent: V01 (Avatar State water spout and water tornado) and V02 (Ocean Spirit tendril).
- DUP rows not judged again: A06, A09, A10, A11, A13, A14, V03, V06. A13 (part13_1 6:40.7-7:48) and A11 were used
  only as support for R2-09.
- Note on A01: the catalogue calls it a "cupped air ball". In the frames it is the coal cannon from "Imprisoned":
  a ball of air forms in the cupped palm and opens into a horizontal funnel. That is our `directed_funnel`
  ("Aang's coal cannon" in its javadoc). It is judged as R2-01, and the ball beat is also judged as R2-02.

## Systemic update: air colour (UPDATES round-1 "Systemic finding")

Round 1 sampled the later parts (Book 2 and Book 3: p5, p6, p11) and found grey-white air. It asked to shift `AIR` and
`AIR_STREAK` toward a neutral #E4E8E6. The new Book 1 footage draws air as a translucent pale CYAN-TEAL:

- A01 funnel (part2_2 2:03.3-2:05.8): mid #9FD2E0, light #BEDFDD, dark stripes #8BAFB0, about 45-60 % opaque,
  with white highlight lines.
- A04 slice (part3_2 9:34.8): #8CC6CE to #BEEEFF, white core line.
- A05 blast (part2_2 10:37.8): #5A8681 to #5B908B over a dark forest, which is about 45 % of #9FD2E0.
- Later air is grey: A02 crescents (part7_2, sunset) are neutral grey tinted by the scene (#937361 to #A2836D
  against a #FA9E54 sky), and Roku's jets in A07/A08 (ash light) are #AEAA97 to #C8BAA0 and #93A19E to #A0B0AD.

Our `AirRamps.AIR` peak (0.86, 0.92, 1.00) = #DBEBFF has a hue of about 213 deg. The show's cyan is about
190-195 deg, so ours is too BLUE for Book 1 and too saturated for Book 3. Fully neutral grey would lose the Book 1
look. Suggested target that sits between both eras: `AIR` peak (0.83, 0.91, 0.91) = #D4E8E8 and `AIR_STREAK` peak
(0.88, 0.94, 0.94) = #E0F0F0 in `src/main/java/com/avatarbending/primitive/air/AirRamps.java`. Keep round 1's
neutral cream `AIR_BILLOW` for big gusts that carry dust. **KEEP OURS?** in part: any pale tint is recognised. The
fix that matters is moving the hue from blue to cyan-grey, not removing the tint.

---

## R2-01 Coal cannon: horizontal funnel from the palms (directed_funnel primary)

- Show: part2_2 2:02.3 to 2:08.2. At 2:02.3 the palms circle (a close-up shows a cyan swirl ring round the hand). At
  2:02.8 a swirl forms in the cupped right hand. From 2:03.3 to 2:04.8 Aang stands with both forearms INSIDE the
  narrow end of a large horizontal cyan funnel. The mouth is about 1 body height across (about 1.8 blocks) and the
  funnel is about 1.3 body heights long (about 2.3 blocks). It is translucent cyan (#9FD2E0, about 50 % opaque) with
  3-4 darker teal spiral stripes (#8BAFB0) inside and a white rim line. From 2:05.3 to 2:06.3 a smaller detached
  sideways whirlwind (about 0.6 body wide) catches thrown coal in mid-air. From 2:06.7 to 2:08.2 the funnel wraps
  round Aang and his friends while the coal flies.
- Ours: directed_funnel primary_full (`air/directed_funnel_primary_full.jpg` t47 to t206.67). The horizontal cone
  (`AirAreaVfx.funnelBarrel`: narrow 0.22, wide 1.15, length 3.0) hangs 2.5 blocks ahead of the eye and 0.4 down.
  It is made of thin white line layers, mostly see-through. Coal is fired out at t57.
- Verdict: CLOSE
- Gaps:
  - Hands: the intake is about 1 block in front of the hands. In the show the forearms are inside the narrow end.
    The final review already flagged this.
  - Body: ours is a wire cage of thin white lines. The show's funnel is a filled, tinted translucent body with a few
    broad darker stripes.
  - Size and shape match: the mouth radius is 1.15 vs about 0.9-1.0 in the show, and the narrow end is at the
    bender in both.
- Suggested fix: `DirectedFunnel.placeAt` / `PLACE_AHEAD` (src/main/java/com/avatarbending/ability/air/DirectedFunnel.java
  l.54, l.81): set PLACE_AHEAD to about 1.9 and the drop to -0.6, so that the intake (centre minus LENGTH/2 along the
  axis) sits at the palms, about 0.5 in front of the chest. `AirAreaVfx.funnelBarrel` (l.470): add one filled CONE
  mesh under the line layers (same intake, axis and length, radius 1.0, tint #A8D8DC, alpha 0.35-0.45). Make 2 of
  the 5 RING bands broad, darker stripes (#7FB0B0, length 0.25). `air_funnel_loop.json`: forearms forward and
  parallel, palms facing each other about 0.4 apart.
- Priority: M

## R2-02 Air ball forming in the cupped palms (air_ball hold)

- Show: part2_2 2:02.3 to 2:02.8 (same scene as R2-01). A cyan swirl disc wraps the spread fingers, then a small
  cyan ball (about 0.25 body, about 0.45 block) spins in the cupped palm before it is thrown or opened.
- Ours: air_ball primary_full. The final review (`final-review/air.md` air_ball row) says: "1.8 s hold with only
  faint wisps and no ball between the hands". In `air/air_ball_primary_tap.jpg` the ball appears only at release
  (t23.67).
- Verdict: GAP
- Gaps: no visible ball between the palms during the windup or hold. The release ball is white-blue, not cyan.
- Suggested fix: during the hold, play a small anchored `AirLook.ball` at the palm midpoint (radius 0.2 growing to
  0.45 with charge, 2 swirl rings) and refresh it each tick from the channel tick in `AirBall`. Use the cyan-grey
  tint from the systemic update.
- Priority: L (the final review already lists it).

## R2-03 Air crescent from an arm swing, splitting a boulder (air_blades primary, hand)

- Show: part7_2 5:05.6 to 5:07.4 (A02) and 6:19.8 to 6:20.2 (A03). Aang has no staff (Momo is on his head). From a
  wide horse stance, each arm swing throws one thin crescent: about 1 body height long (about 1.8 blocks), about
  0.1 body thick in the middle and tapering to points. It is grey-white with a darker grey edge (about 70 % opaque;
  sampled #937361 to #A2836D in sunset light) and stands upright or diagonal. He throws 3-4 crescents in about
  1.5 s, each flying a different way. At 5:07.4 one crescent cuts an incoming earth boulder, which bursts into a
  cloud of tan dust puffs about 2x his size. At 6:20.2 a single crescent is swung low from the hip, edge-on.
- Ours: air_blades primary_tap. The final review says: "bold blue-white crescent (body, white core, glow, echoes)
  leaves the hand @16, hits the zombie @20-24". The staff version (`air/air_blades_modifier_tap.jpg` t21 to t26) is
  an upright crescent with a 3.2-block chord and 3-4 echo arcs.
- Verdict: KEEP OURS?
- Reason: the shape, size, orientation and arm-swing delivery match. Ours is bolder and brighter, with echo arcs,
  which reads better in Minecraft lighting, and a viewer still recognises the air crescent.
- Gaps:
  - Ours is brighter and blue-tinted, with echoes. The show has one plain grey blade per swing.
  - Missing beat: a crescent that meets a thrown rock splits it into dust. Ours leaves other elements' constructs
    alone (`AirForce`, drift E21), so an earth boulder flies through.
- Suggested fix: keep the blade look (move the colour to cyan-grey per the systemic update). In the projectile hit
  path of `AirBlades` and `AirSwipe` (AirProjectileConstruct BLADE / crescent sweep), when the crescent crosses an
  earth projectile construct, play an AIR_DUST burst at the contact (10-12 puffs, scale 2-3, life 14 ticks,
  #D8C8A0). With a design OK, also discard the boulder. This is consistent with blades already cutting soft stone
  blocks.
- Priority: M (the boulder split is the recognisable beat).

## R2-04 Flat air slice that knocks a projectile off course (air_swipe primary)

- Show: part3_2 9:34.8 to 9:35.4 (A04). A long, flat, horizontal lens-shaped streak, about 3 body lengths long and
  about 0.1 body thick, crosses the frame at the height of a flaming catapult boulder. It is cyan (#8CC6CE to
  #BEEEFF) with a white core line. The boulder is knocked off course and falls (9:35.4).
- Ours: air_swipe primary_full (`air/air_swipe_primary_full.jpg` t58 to t65.67). A flat, wide crescent of thin
  white lines (about 3 blocks) at waist height crosses the lane and throws two mobs. When held, it sends projectiles
  along its heading (`AirForce.redirectAlong`).
- Verdict: CLOSE
- Gaps: ours is a fan of many thin lines. The show is one solid lens band with a bright core line. Ours is blue-white
  where the show is cyan.
- Suggested fix: `AirVfx.swipeFlight` (src/main/java/com/avatarbending/ability/air/AirVfx.java l.607): add one solid
  RIBBON along the crescent chord (width 0.2, #BFE3E8, alpha 0.8) with a white core ribbon (width 0.06). Keep 2-3 of
  the thin lines as edges.
- Priority: L

## R2-05 Air blast as a tapered cyan stream (air_blast primary tap and kick) - UPDATES round-1 item 04

- Show: part2_2 10:37.8 (A05, wide). Aang kicks in mid-air and a straight tapered beam runs to Zuko. It is about
  0.15 body wide at the foot, about 0.4 body at the far end and about 4 body lengths long. It ends in a fan of cyan
  curls about 1 body wide that splash up off the roof.
  10:39.4 (close-up): a two-palm thrust from a deep lunge. A broad turquoise stream with white streak lines leaves
  both palms, about 0.5 body wide at the hands.
  10:39.8: the stream reaches Zuko about 8 body lengths away as one continuous tube.
  Colour: translucent cyan (#5A8681 over the dark forest, about 45 % of #9FD2E0) with white highlight lines, no grey.
- Ours: air_blast primary_tap and modifier_tap (round 1: puff at the fist or foot, flight almost invisible, ring
  swirl on the target). `air/air_blast_primary_full.jpg` t53 to t65: thin streak trail and a ring at the target.
- Verdict: GAP (same as round 1; the target is now clearer)
- Changes to the round-1 target:
  - Colour: translucent cyan in Book 1, not grey.
  - Shape: the stream gets WIDER toward the target. Round 1 described it as narrowing.
  - Impact: a fan or splash of curled streaks thrown back toward the caster, not a ring.
- Suggested fix: as in round-1 #04, a persistent RIBBON from the release point to the packet in the `AirVfx.flight`
  PACKET branch (l.243), but tapered: width 0.25 at the hand growing to 0.7 at the head, life 8-10 ticks. In
  `AirVfx.impact` (l.287), add 6-8 short curled STREAK ribbons in a half fan facing back along the heading
  (length 0.8-1.2, life 8 ticks).
- Priority: H (as round 1)

## R2-06 Sustained two-palm air jet (air_blast SHIFT = push) - UPDATES round-1 item 14

- Show: part10_2 6:29.5 to 6:31.5 (A07, Avatar Roku). Roku leaps and brings both palms together side by side in
  front of his face (6:30.0). A wide cone of air pours from the palms. It starts as wide as the hands (about
  0.3 body) and opens to about 3 body heights over about 5 body lengths (half angle about 15-18 deg). It is dense and
  nearly opaque near the hands (warm grey-white #AEAA97 to #C8BAA0 in the ash light, lighter core) with streaky
  edges. It holds for about 1.5 s and blows the ash cloud away.
- Ours: air_blast shift_full (round-1 #14: a wide see-through cone of thin streaks, about 6 blocks wide, about 30 %
  opaque, `air/air_blast_shift_full.jpg`). The look that matches is breath_of_wind's gale
  (`air/breath_of_wind_primary_full.jpg` t57 to t86: a dense tube that widens over the lane), but that comes from
  the mouth.
- Verdict: GAP
- Gaps:
  - Origin: the show's cone visibly starts at the joined palms. Ours is a broad fan from the body.
  - Density: about 85 % opaque near the hands vs about 30 %.
  - Pose: palms together at face height vs palms out walking sideways.
- Suggested fix: in `AirVfx.push` (l.386), reuse the cone body of `AirAreaVfx.breath(look, range, halfAngle,
  gale=true)` (l.132) with its origin at the palm midpoint, half angle 16 deg, alpha 0.75 at the palms falling to
  0.3 at the far end. Keep round 1's rolling billow front. Push clip (`air_blast_push_*` / the shift release clip):
  palms together side by side at face height for the first 6 ticks, then driven forward.
- Priority: M

## R2-07 Air sweep that parts a lava wave, and an updraft (air_swipe full / breath_of_wind)

- Show: part10_2 6:37.6 to 6:43.0 (A08, Roku).
  - 6:37.6 to 6:38.2: a vertical updraft column beside him, about 2 body widths wide and taller than the frame
    (translucent grey with white vertical streaks), lifts the ash.
  - 6:39.4: a one-palm push cone in pale cyan-grey (#778582 to #899E9A).
  - 6:40.6 to 6:41.2: a curved sweeping arc of pale cyan-grey air (#93A19E to #A0B0AD) meets an oncoming lava wave
    and splits it.
  - 6:42.4 to 6:43.0: a tall wall-like column of streaky air with grey smoke puffs at its foot.
- Ours: air_swipe held deflects projectiles and puts out fires. breath_of_wind gale cools lava into basalt
  (R4B-MAGMA). Nothing parts a lava flow, and the updraft only exists as air_spout's column.
- Verdict: CLOSE (the parts exist across two abilities, but a viewer would not see "air splits the lava")
- Gaps: no lava response to the swipe. No standalone updraft (only the spout).
- Suggested fix: in `AirSwipe`, a full-hold crescent runs the lava cooling that `BreathOfWind` already has along its
  path (same caps, through AirWorldEdit), with an AIR_DUST and smoke puff where lava turns to stone.
- Priority: L (a Roku-only scene)

## R2-08 Avatar State rise on a sand-loaded column (air_spout / tornado_ride in the Avatar State) - BETTER REF for round-1 items 12 and 13

- Show: part4_2 8:41.0 to 8:47.3 (A12, Aang in the Avatar State at General Fong's base).
  - 8:41.0 to 8:41.7: he rises on a tall spiralling column of wind full of sand. It is wide at the ground (about
    4 body widths, 3-4 blocks) and tapers to about 1 body width under his feet. It is about 8-10 body heights tall,
    built of stacked spiral bands, opaque and sand-coloured (#D8B16F mid, #A97F3E shade, #E7D09D light). Loose sand
    ribbons peel off its edge.
  - 8:42.4 to 8:43.1: the sand swirl wraps round his body.
  - 8:43.8 to 8:44.5: eyes and arrow glow (see R2-10).
  - 8:45.2: the column spins out sideways.
  - 8:45.9: a huge round dust cloud (3-4 body heights) throws the soldiers.
  - 8:47.3: sand spiral waves sweep the courtyard.
- Ours: air_spout primary_full (`air/air_spout_primary_full.jpg` t59.67 to t206.67): a narrow straight column about
  0.7 block wide and about 5 tall, made of thin white streak lines, the same width from top to bottom, with the
  rider on top. tornado_ride: a funnel that is wide at the top. Nothing changes in the Avatar State.
- Verdict: GAP
- Gaps:
  - Shape: the show's column is wide at the ground and narrow at the feet. Ours is narrow and the same width all
    the way up.
  - Material: the show's column picks up the ground's sand and is opaque. Ours is white lines.
  - Scale in the Avatar State: no change in ours.
  - Ending: no dust blast when the column ends.
- Suggested fix: `AirMobilityVfx.spoutColumn(float height)` (src/main/java/com/avatarbending/ability/air/AirMobilityVfx.java
  l.229):
  - Flare the base: radius 0.35 at the feet growing to 1.2 at the ground, with 6-8 stacked spiral bands.
  - When the block under the column is sand, red sand, dirt, gravel or snow, tint it with the AIR_DUST ramp (sand
    #D8B16F) and alpha 0.8.
  - While `AvatarState` is active: radius x1.5 and height +4. When it ends, play an AIR_DUST billow ring (this shares
    round-1 #15's `AirAreaVfx.bombBlast` billow fix).
- Priority: M

## R2-09 Avatar State element rings and flying bubble (Avatar State aura) - UPDATES round-1 item 12

- Show: part13_1 7:24.0 to 7:44.0 (V04). A13 (6:40.7 to 7:48.0) shows the same look.
  - 7:24.0, 7:39.0 to 7:40.5: Aang flies inside a clear bubble about 2.5x his height across, with white spiral
    streaks inside and a thick FLAT RING OF FIRE round its equator. The ring's outer diameter is about 1.5x the
    bubble, and the fire is opaque (yellow core #FFEF64, mid #F8C03B, orange edge #D68A45).
  - 7:27.0: front view. A wide cream-white air ribbon (about 0.4 body) and fire ribbons spiral round him.
  - 7:34.5 to 7:36.0: wide shot. The bubble and fire ring trail a long white air ribbon (about 10 body lengths) in
    loops.
  - 7:37.5: the bubble hits the rocks as a dome-shaped shockwave.
  - 7:42.0 to 7:43.5: close-up. Arms out, fire blobs and grey rock slabs orbit him, with vertical air streaks
    behind.
- Ours: `AvatarStateVfx.awaken` (src/main/java/com/avatarbending/avatar/AvatarStateVfx.java l.29): a flash, a
  radius-6 shockwave, an air RING at the feet (r 1.4), one mote ring (r 1.2) and three thin ribbons (r 1.1). There
  is no bubble (removed) and no fire, earth or water element. Evidence: `npc/avatar_state_closeup.jpg` t36 to t192
  (white ribbons spiralling, white diamonds; recorded on a fire_fists take).
- Verdict: MISSING
- Not a new ability: it belongs to the Avatar State aura (`AvatarStateVfx.awaken`), because these rings are what
  marks the Avatar apart from an airbender.
- Gaps: no orbiting elements, no bubble, no flight, no trailing ribbon.
- Suggested fix: in `AvatarStateVfx.awaken`, add one orbiting part to the anchored aura per element the Avatar has
  mastered:
  - Fire: a flat RING at waist height (y 1.0), radius 1.8, thickness 0.3, spin 1.5, FIRE ramp (#FFEF64 to #F8C03B
    to #D68A45).
  - Earth: 3-4 small rock chunks orbiting at radius 1.6, tilted 30 deg.
  - Water: a thin water ring tilted the other way.
  - Air: the existing ribbons made broader (0.3), plus one long ribbon trailing behind while the Avatar moves faster
    than 0.3 blocks/tick.
  The bubble from round-1 #12 (rim-only SHELL, radius 2.6, fill alpha at most 0.15) carries them. Flying in the
  bubble is a gameplay change that needs a design OK.
- Priority: H (the iconic finale image)

## R2-10 Avatar State glow colour - UPDATES round-1 item 11

- Show:
  - part13_1 7:28.5 (V04, red comet sky): eyes and arrow are flat near-white (#F5FCFB, with #E6FDFF), and the halo
    is cool pale cyan (#D1F1F1 to #E6FCFF).
  - part4_2 8:43.8 to 8:44.5 (A12, daylight): the halo is warm cream (#FCEDC5 to #FEE1AD).
  The core is always near-white. The halo takes the scene's light. Round 1 took the desert's warm halo (#F9DC9E) as
  the target, but that is scene lighting, not the glow's own colour.
- Ours: `AvatarGlowClient` (src/main/java/com/avatarbending/client/avatar/AvatarGlowClient.java l.100-112):
  - eye core quad: white
  - eye halo: (0.9, 0.95, 1.0) = #E6F2FF
  - face sprite: (0.7, 0.85, 1.0) = #B3D9FF
  - body sprite: (0.55, 0.7, 1.0) = #8CB3FF
  - tattoo sprites: (0.7, 0.9, 1.0) = #B3E6FF
- Verdict: KEEP OURS? for the cool near-white core and halo (that is canon in Book 3). The outer sprites are too
  blue: #8CB3FF and #B3D9FF are bluer than any show halo.
- Gap: blue outer glow. The round-1 fix (warm yellow halo) would be wrong for Book 3.
- Suggested fix: tell lane-show-air NOT to move to yellow. Use:
  - core (1, 1, 1)
  - eye halo (0.92, 0.97, 0.98) = #EBF8FA
  - face sprite (0.85, 0.94, 0.96) = #D9F0F5
  - tattoo sprites (0.88, 0.96, 0.98)
  - body sprite (0.8, 0.92, 0.95) at alpha 0.25 or less, or drop it
  Round 1's removal of END_ROD confetti still stands: neither new scene has particles round the body.
- Priority: H (it conflicts with a fix already in flight)

## R2-11 Energybending (Energybending.contestVfx)

- Show: part13_1 9:31.0 to 10:23.0 (V05).
  - 9:31: Aang puts his thumb on Ozai's forehead and the other hand on his chest.
  - 9:38 to 9:40: light bursts from Aang's eyes, mouth and arrow. Orange-yellow light pours from Ozai's eyes and
    mouth as face-wide beams (core #FCFAD9).
  - 9:43 (wide shot): a fan of 5-6 light beams, blue and orange, each about 1 body wide, rises from the pair into
    the sky, tens of body heights tall.
  - 9:46 to 9:52: Aang's WHOLE BODY turns glowing cyan (#62C7EE mid, #34A1CF dark, #B4F4FF light) and Ozai's turns
    red-orange (#FD5405). The frame splits blue | orange.
  - 9:55 to 9:58: the light fills the frame, half blue and half orange.
  - 10:01 to 10:04: orange creeps over Aang, who is nearly overwhelmed.
  - 10:07 to 10:10: blue pushes back, and Aang's cyan figure stands in the light.
  - 10:14 to 10:18: a single blue-white beam rises from Ozai's head.
  - 10:23: the light fades with a last thin blue streak.
  About 50 s in the show.
- Ours: `npc/energybending.jpg` t11 to t56:
  - The Avatar leans in, with the near hand on the chest (orange-white glow) and a forehead flare.
  - Two short thin columns (core 0.09, glow about 0.23, length 1.5) start 2.2 above the feet, about 0.4 above the
    heads. They are ENERGY_BLUE (0.35, 0.65, 1.0) = #59A6FF and orange.
  - t56: a white-blue flash. t65 to t173: the target slumps. The channel lasts 55 ticks.
- Verdict: GAP. The hand placement, the contest and the slump read. The light, which is what a viewer remembers, is
  10-20x too small.
- Gaps:
  - Column size: the show's beams are 1 body wide or more and run out of the frame. Ours are 0.09-0.23 wide and 1.5
    long.
  - Source: the show's light comes from the eyes, mouth and arrow. Ours starts above the head.
  - Body tint: missing. In the show both bodies become glowing silhouettes (caster cyan, target orange).
  - Hue: ours is #59A6FF; the show is cyan #62C7EE with a light #B4F4FF.
  - The orange-advance phase (`orangeInAvatar`) exists in code but cannot be seen at this width.
- Suggested fix in `src/main/java/com/avatarbending/avatar/Energybending.java`:
  - `contestVfx`: COLUMN_BASE 2.2 to 1.7 (eye height). COLUMN_LEN 1.5 to 12, grown over the first 10 ticks. Beam
    core width 0.09 to 0.35 (glow 2.6x, about 0.9). Add 2-3 extra beams per body fanned at plus or minus 8-12 deg.
  - Eye and mouth beams: short ribbons from both bodies' eye positions (use the eye offsets in `AvatarGlowClient`).
  - Body tint (client side, while `SEnergyPosePacket` is on): a full-body glow on each body (glow sprites per limb,
    or an emissive overlay layer). Caster #62C7EE at alpha 0.6, target #FD5405 at alpha 0.6, and the target's tint
    turns to cyan as `blueInTarget` rises.
  - `VfxRamp.ENERGY_BLUE` (`primitive/VfxRamp.java` l.82): (0.38, 0.78, 0.93) = #62C7EE, with a light core
    (0.70, 0.96, 1.00) = #B4F4FF.
  - KEEP OURS? for the duration: 55 ticks is right for play; the show's 50 s is not playable.
- Priority: H

---

## Verdict counts

11 moves compared: MATCH 0, CLOSE 3 (R2-01, R2-04, R2-07), GAP 5 (R2-02, R2-05, R2-06, R2-08, R2-11),
MISSING 1 (R2-09), KEEP OURS? 2 (R2-03, R2-10).
Round-1 items updated: 04 (R2-05), 11 (R2-10), 12 (R2-09, R2-08), 13 (R2-08), 14 (R2-06), and the systemic colour
finding.

## Top fixes (round 2)

1. Avatar State glow: do NOT warm it to yellow (round-1 #11 target was scene light). White core, near-white cool
   halo, drop the blue outer sprites (#8CB3FF, #B3D9FF). `AvatarGlowClient`. (R2-10, affects lane-show-air now)
2. Energybending light at show scale: 12-block columns about 0.9 wide from the eyes and mouth, a fan of beams,
   cyan/orange body tint, ENERGY_BLUE to #62C7EE. `Energybending.contestVfx`, `VfxRamp.ENERGY_BLUE`, client glow. (R2-11)
3. Avatar State orbiting element rings (fire torus r 1.8, rocks, water ring, trailing air ribbon) on round-1's
   bubble. `AvatarStateVfx.awaken`. (R2-09)
4. Air colour: shift the hue from blue (#DBEBFF) to pale cyan-grey (#D4E8E8), not pure neutral grey.
   `AirRamps.AIR` / `AIR_STREAK`. (systemic, UPDATES round 1)
5. Air blast as a tapered cyan tube (0.25 to 0.7) with a fan-of-curls impact. `AirVfx.flight` PACKET,
   `AirVfx.impact`. (R2-05)
6. Push as a dense cone from joined palms (reuse the breath gale cone). `AirVfx.push`, push clip. (R2-06)
7. Air spout flared at the base and sand-tinted on sand, bigger in the Avatar State, with a dust blast at the end.
   `AirMobilityVfx.spoutColumn`. (R2-08)
8. Crescent splits an earth boulder into a dust burst. `AirBlades` / `AirSwipe` hit path. (R2-03)
9. Directed funnel intake at the palms, with a tinted filled cone and broad stripes. `DirectedFunnel.PLACE_AHEAD`,
   `AirAreaVfx.funnelBarrel`. (R2-01)
10. Air ball visible in the cupped palms during the hold. `AirBall` channel tick, `AirLook.ball`. (R2-02)

## Re-record wanted

- Energybending after the fix: the current close side camera, plus a wide shot (8-10 blocks) to see the full column
  height and the fan of beams.
- Avatar State on an AIR bender with all four elements mastered, close (eyes, arrow, outer glow colour) and wide
  (orbiting rings, bubble), standing and moving.
- air_spout primary_full in the Avatar State over sand, side camera, ground to rider in frame.
- air_blades primary_tap against a staged earth NPC boulder throw (to judge the dust split).
- directed_funnel primary_full from a 3/4 front camera at about 3 blocks, so the hands and the intake show.
- air_blast shift_full side-on at 4-5 blocks with the palms in frame (cone origin and density).
- From round 1, still wanted: air_blast primary_tap side-on (the stream in flight).

## What could not be judged

- Branch `lane-show-air` is not on this checkout, so whether the glow already moved to warm yellow is unknown.
- The show's air colour depends on the season and the scene light. The cyan-grey target is a judgement call
  between eras.
- Duration and timing of energybending: the show's 50 s contest is cinematic. Only the look was compared.
- The small detached whirlwind that carries coal in A01 (part2_2 2:05.3-2:06.3) was treated as part of the funnel.
  No ability models a mobile carrier whirlwind.
- Sound (no audio in the parts). Sizes are estimated from Aang's height taken as 1.8 blocks.
- V01 and V02 (left to the water agent) and all DUP rows.

## Fix log round 2 (lane-show-air)

- R2-03 KEPT OURS (crescent look) + FIXED a726ad34: bold crescent kept; a BLADE or CRESCENT that touches a thrown or falling earth boulder (any rival's EarthBlockConstruct in FLY/FALL) now deletes it and bursts it into 12 cream dust billows plus grit (AirVfx.rockSplit, AirProjectileConstruct.splitRock). Recorder staging: rival boulder timed to meet the crescent 5 blocks ahead (air_blades primary tap). Seen in docs/superpowers/evidence/air/air_blades_primary_tap.jpg ticks 16.67-23.67: boulder bursts mid-lane, the crescent flies on, caster never covered. The dust is cream (AIR_BILLOW), not the show's tan.
- R2-08 FIXED a726ad34: spout is now a trumpet (ground radius 1.2, feet 0.35, 6-8 stacked bands, 5+5 broad spiral ribbons), sand-loaded tan on sand/dirt/gravel (new AIR_SAND ramp, wire id 38, solid ribbons), x1.5 radius and bands 4 blocks past the feet in the Avatar State, and a dust ring blast when the column ends (AirMobilityVfx.spoutBlast). Seen in air_spout_primary_full_avatar_sand.jpg: ticks 59-122 solid sand column with flared dusty base, tick 133 dust cloud at the foot after the column is stopped (recorder stops it at tick ~130). Sheet column is much taller than the show's proportions because the spout rises high; not changed.
- R2-01 FIXED 73534d8a: PLACE_AHEAD 1.9 / drop 0.6 (intake at the palms), filled cyan AIR_CYAN cone plus teal inner cone, 3 broad AIR_GREY spiral stripes, 2 thin bands and a rim ring, mouth radius 1.0. Seen in directed_funnel_primary_full.jpg ticks 57-206: filled translucent cone starting at the hands. air_funnel_loop.json NOT changed (forearm pose left as is).
- R2-02 FIXED a726ad34: AirChargeCue draws a growing (0.2 to 0.4 radius) teal puff ball with swirl curls between the palms while air_ball / air_ball_levitate is held. Seen in air_ball_primary_full.jpg ticks 15-47: a visible cyan ball at the palms, caster visible. Reads hazy rather than crisp.
- R2-04 NOT FIXED (visually unconfirmed): AirVfx.swipeFlight now has a solid AIR_CYAN lens ribbon, a white core ribbon and 2 thin edge lines (changed in 73534d8a), but in air_swipe_primary_full.jpg ticks 58-62 (camera behind the caster) only thin arcs and a streaky cyan wake read; the solid band is not clearly visible. Two record rounds used.
- R2-07 FIXED 73534d8a: a full-hold (charge >= 0.9) swipe crescent cools lava on its path with Breath of Wind's cap (9 blocks) and plays a dust puff per block (AirProjectileConstruct.sweepPath, AirVfx.lavaCooled). The standalone updraft is NOT added. Seen in air_swipe_primary_full_lava.jpg ticks 57-70: basalt strip where the crescent crossed the lava trough.

## Fix log (lane-show-air, lead)
- R2-11 Energybending: FIXED 65f6c3c4: 12-block columns (base at eye height, glow ~0.9 wide, grown over 10 ticks), a fan of 4 beams per body, mouth beam and eye ribbons, cyan (caster) / orange (target) body tint ribbons alpha 0.55, ENERGY_BLUE ~#62C7EE, ENERGY_ORANGE_BODY/CORE on ids 32/33; 55 ticks kept (KEPT OURS: duration). Seen in energybending_r2.jpg ticks 11-56 (close camera). Wide shot NOT obtained (the scene camera overrides SHOWCASE_CAMERA), so the full 12-block column and fan are not verified.
- R2-09 Avatar State element rings: FIXED 65f6c3c4: fire ring r 1.8 at hip height, water ring r 1.45 above the head, 4 orbiting rocks + 2 fire blobs, wider air ribbons with a trailing ribbon, all inside the existing wind sphere; one ring per element the Avatar bends. Seen in avatar_state_all_close.jpg ticks 36-192 (face and torso visible; the fire ring crosses the hips in most frames). The flying bubble is NOT done (needs a design ok). avatar_state_all_wide.jpg shows the earlier ring height.

## Fix log round 3 (lane-show-air, coordinator review)
- R2-03 boulder staging: FIXED. Cause: the staged rock itself was whole but shed its own flight trail (EarthConstructVfx.trail: brown dust plus grit every tick) from spawn at tick 2, so on the old sheet it looked already broken with dust round it before the release at tick 13; no leftover entity and no early hit. The staged rock now flies with `EarthBlockConstruct.quietFlight()` (no trail until it breaks). Seen in air_blades_primary_tap.jpg and air_blades_primary_tap_strip10fps.jpg (10 fps, ticks 2-26): a clean dark cube, whole and tumbling in flight ticks 2-16, the crescent leaves at 16, the cube bursts into cream dust at ticks 18-20 and the crescent flies on.
- Energybending wide shot: FIXED. The energybend scene honours SHOWCASE_CAMERA when set (NpcScenes.camera returns null so the override applies); unset keeps the close framing. Recorded with `SHOWCASE_CAMERA="6.5,4.0,-6.0,0,6.0,0.5,80" build_scripts/showcase/run_showcase.sh scene:energybend`. Seen in energybending_wide.jpg (ticks 10-58, every 4 ticks): two tall columns (cyan caster, orange target) filling the frame from the figures to the top edge (about 12 blocks, the tips touch the top edge), each a fan of 4 beams that spread slightly toward the top, the flash at tick 54 and the dissolve at 58. The very tip is at the frame edge, so the 12-block height is read, not measured.
- R2-04 air swipe lens band: NOT FIXED (partly). Added VfxRamp.AIR_LENS (wire id 39, #BFE3E8 alpha 0.8), a flat horizontal chord (AirVfx.flatChord, no tilt), a 0.3 wide AIR_LENS band drawn with the solid wind_fill style (brightness 2.6) with a 0.06 white core, and a recorder camera (3.6, 2.0, -1.0) for air_swipe. Seen in air_swipe_primary_full.jpg and air_swipe_primary_full_strip10fps.jpg ticks 54-60: the flat pale band is there across the frame at mob height, but it still reads as a translucent glass strip mixed with the streak sprites of the trail and the release arcs, not a clear solid cyan band with a bright core. Two record rounds used. Next idea: drop the streak sprites of streakTrail for the swipe and make the band opaque in the solid renderer.
- R2-04 round 3: NOT FIXED (improved). swipeFlight no longer has the streak-trail ribbon or sprites (the band and 2 thin edge lines plus tip wisps only), AIR_LENS band brightness 4.0, white core 0.07, and the release arcs are about 40 % smaller. Seen at full size in air_swipe_primary_full.jpg ticks 54-60 and the strip: the sheet is much cleaner and the flat pale band crosses the frame at mob height, but it is still a ghosted translucent strip with torn, streaky edges and no crisp white core; it does not read as the show's solid cyan lens. Three record rounds used; the solid wind_fill mesh itself looks partly transparent (texture alpha), which needs a renderer change to fix.
- R2-09 flight in the bubble: FIXED (code, unit tests, GameTests; recorded): an Avatar in the Avatar State who bends air gets vanilla flight (FloatGrants.AVATAR_STATE, mayfly, flying speed 0.06, the old speed restored exactly), never for creative or spectator players; exit, death, logout, dimension change and server stop all call AvatarState.endFlight; the idle hover rule still works. The trailing air ribbon is 14 ticks slow and ceil(10/speed) ticks (max 40) above 0.3 blocks/tick. A hard stop (>= 0.45 blocks/tick down to 30 percent) plays a 3.4-radius dome shell plus a ring with the existing air_bomb impact cue (no damage). Seen in docs/superpowers/evidence/air/avatar_state_fly.jpg (scene avatar_state_fly, side 3/4 follow camera about 9 blocks out, level with the Avatar: the body, sphere rim, orbiting rings and a long trailing ribbon fill the frame in ticks 26-124). The wall-impact dome is now large and readable (ticks 134-143: a billowing dome of rings over the wall, with dust ring and shake).

FIXED 705154ca: fight feel 2.4 blade rock split. The cut rock becomes 2 flat slabs (thin plates with the block texture) that separate sideways, plus one small flat beige puff. Evidence air_blades_primary_tap_strip10fps.jpg. Weak point: each slab still breaks into 8-10 small dark chips when it lands (ticks 25-31).
FIXED e1e37f63..5457c1c8: fight feel 2.4 strokes, beige bomb dust (AIR_BEIGE id 40), blades cooldown 5 t, counters strike at 3 t, light releases 0.8-0.95 s. Weak points: the ground V reads only faintly on the kick sheet; the swipe crescent is drawn 1.3 long but still hits 3-6 blocks wide.
FIXED b2c389f0: swipe drawn as a fan of 3 thin strokes over the full 3.6-6.6 block hit width, life 4 t (air_swipe_primary_full_strip10fps.jpg). Ground V: clear beige dust on both sides of the kick path for about 12 t (air_kick_groundV_strip10fps.jpg). Weak: it reads as puffs at each end, not a crisp V, and the puffs cover the kicker's legs to the waist for about 12 t (head and torso stay visible).
FIXED 03072448/9f24165f: fight feel 2.5 big Avatar moves (key B, element from the bar). Air dome: windup 40 t, a dome slams on the target and holds it 34 t, target visible inside (avatar_bigmove_air_strip10fps.jpg). Water carry: windup 25 t, a white stream wraps the target and carries it 5.5 blocks over 58 t (avatar_bigmove_water_strip10fps.jpg); weak: the target leaves the frame near the end. Fire has no big move yet (braided stream is a NICE item).
NOT FIXED (look only): earth stone pin. Gameplay holds the target 50 t (GameTest), but in avatar_bigmove_earth_strip10fps.jpg the target stands at the edge of the Avatar State ribbons, the pin rocks are small and the hold does not read. 3 rounds used.
