# Airbending gap list: show vs avatarbending (Forge 1.20.1)

Test applied: "would a viewer of the show recognise this move in our frame?" Show colours were sampled from
640x360 frames (palette quantisation; hex values are approximate, scene lighting shifts them). Our side was judged
from the committed contact sheets in `docs/superpowers/evidence/air/` and `docs/superpowers/evidence/npc/`
(recorded on origin/dev before this review); no new recordings were made. Time codes are `part m:ss.ss` in the
supplied video parts (p5, p6, p9, p10, p11). The side-by-side images live only in the scratchpad
(`ref/cmp/air/NN_<ability>.jpg`) and are not part of this file.

## Scope notes (what is and is not airbending in the parts)

- p5 3:09 to 3:31: Aang (in Kyoshi costume, fans) vs the Rough Rhinos: scooter, blast, aerial spin, wind run. Rich.
- p6 2:52 to 3:45: Aang vs Azula in the ghost town: glider, leaps, seated scooter, ground blast, wall jumps.
- p6 9:15 to 10:10: Avatar State in the desert. It is a SPHERE of wind and sand round a levitating Aang, not a
  tornado. Glowing eyes and arrow.
- p11 5:48 to 5:56: Aang vs Combustion Man (Western Air Temple): rolling air wave, whirlwind column, slam landing.
- p9 0:20 to 5:00: the fog and clouds over the river village are WATERBENDING (Katara as the Painted Lady). The
  white burst at p9 4:36.5 to 4:38 is a white-blue water wave with ice-blue shards swept by the Painted Lady: water,
  not air. Excluded.
- p10 1:41 to 2:04: white-blue glassy wedges that hit Combustion Man come from Katara (waterbending; Aang lies dazed
  on the ground in these shots). p10 9:53 to 9:59: water tendrils (Katara on the drill/ship). Excluded.
- p10 9:45 has no glider flight in these frames. No air swipe, air ball, air blades, air pull, air spout,
  breath of wind, spiritual projection, funnel, aircupressure or Yangchen move appears in the five parts, so those
  ids were NOT judged.

## Systemic finding (applies to most moves)

The show draws air two ways: (a) thin streak arcs, off-white to light grey (#D0D4D0 to #E8ECE8 in daylight,
#979589 to #ACA495 in shade), 60-90 % opaque, with a darker grey line on one edge; (b) for big gusts, filled
cel-shaded BILLOWS: an opaque cream-grey body (#BFBDAD to #D1D0C2) with a darker grey shade tone (#868476 to
#9AA195), 85-100 % opaque, that hides what is behind it. Our air is one family: near-white BLUE line art
(`AirRamps.AIR` 0.86/0.92/1.00 = #DBEBFF at peak alpha 0.66, falling to 0.42), sparse and see-through. Small streaks
are close; every large air mass (push, bomb, tornado, Avatar sphere) reads as a wire cage instead of a cloud.
Fix once: add a neutral `AIR_BILLOW` ramp in `src/main/java/com/avatarbending/primitive/air/AirRamps.java`
(core #D6D4C6 a 0.85, shade #8E8C7E a 0.8, edge fade to 0) plus a soft round cloud sprite, and use it for the
large-gust builders named below. Shift `AIR` and `AIR_STREAK` from blue-white toward neutral (#E4E8E6).

---

## 01 Air scooter ride (air_scooter)

- Show: p5 3:12.5 to 3:14.25 low ride down a street, rider crouched with knees deeply bent and body pitched ~35 deg
  forward, a tan dust trail (#CDBF98) rolling behind; p5 3:17.0 to 3:18.0 ball close-up; p5 3:20.25 to 3:20.5 and
  3:22.25 to 3:22.85 rider hops on top of the ball. The ball is a solid-looking SPHERE, diameter ~0.55 of the rider's
  height (~1.0 block for a 1.8-block player), pale teal-cyan fill (#82C0C0 mid, #A3C1BA light, #6F9B9C dark bands)
  with lighter horizontal swirl bands (#D4D7C8), ~70-85 % opaque, dark cast shadow on the ground under it.
- Ours: air_scooter primary_full (`air_scooter_primary_full.jpg` t59.67 to t206.67) and caster close-up
  (`air_scooter_caster.jpg` t42 to t172.67).
- Verdict: GAP
- Gaps:
  - Shape: ours is a flat white ring/disc of swirl lines at the feet (reads as a hovering ring), no ball volume. Show:
    a round ball, top at shin height.
  - Colour/opacity: ours near-white blue lines, mostly transparent. Show: filled pale teal, mostly opaque.
  - Size: ours `BALL_RADIUS = 0.45` but drawn as orbits; visually ~0.3 block tall. Show ~1.0 block diameter.
  - Body: ours stands upright, arms out (scooter loop body pitch 6 deg, legs -9 deg). Show crouches, body forward.
  - Ground: show leaves a rolling tan dust trail and a dark shadow under the ball; ours shows neither clearly.
- Suggested fix: `AirMobilityVfx.scooterBall(boolean, boolean)` (src/main/java/com/avatarbending/ability/air/AirMobilityVfx.java ~l.154):
  add an `MeshKind.ORB` (or SHELL arc 360) fill at `BALL_CENTRE` radius 0.5, teal tint (#8CC4C0, alpha ~0.6) with two
  lighter horizontal bands spinning fast; raise `BALL_RADIUS` to 0.5 and `BALL_CENTRE.y` to 0.5; keep the orbits as
  the band lines. `player_animation/air_scooter_loop.json`: body pitch 25-35 deg, body position down ~0.25, legs bent
  forward ~-40 deg, arms back/low for balance.
- Priority: H (signature move, on screen several times in p5; ours does not read as a ball).

## 02 Scooter mount and dismount (air_scooter)

- Show: p5 3:16.6 to 3:16.9 Aang swings both arms in a big circle; three or four broad off-white arcs wrap round him
  and close into the ball by 3:17.05. Dismount p5 3:23.0 to 3:23.15: as he leaps off, the ball bursts into a spray of
  10+ curved white-grey streak arcs that fly outward and fade in ~0.3 s.
- Ours: air_scooter primary_tap caster close-up (`air_scooter_caster.jpg` t11 to t33): small ring and wisps at the
  feet, slight gold glint at t24; no dismount visible (the take ends while riding).
- Verdict: GAP
- Gaps: mount arcs are small and at knee height (radius 0.3-0.4) instead of body-sized arcs from the arm swing; no
  dismount burst exists in the evidence.
- Suggested fix: `AirMobilityVfx.scooterMount` (~l.132): arcs of radius ~1.0 traced from the hands down to the ball
  over 4-6 ticks. Add a `scooterDismount` one-shot (10-12 STREAK ribbons flung outward, 6-8 ticks) played where
  the ride ends in `AirScooter`.
- Priority: M

## 03 Seated scooter (meditation hover)

- Show: p6 3:26.0 to 3:31.2 Aang sits cross-legged, hands on knees, on a small pale ball (#CFCDAD / #F3F1D9 in warm
  light, diameter ~0.5 of his sitting width), hovering while he waits for Azula.
- Ours: no seated variant; the rider always stands (`air_scooter_caster.jpg`).
- Verdict: MISSING
- Gaps: no sitting pose on the ball.
- Suggested fix: when the rider is still (no input) for ~1 s on the scooter, blend to a seated cross-legged clip
  (new `air_scooter_sit.json`, legs crossed forward, hands on knees) and lower the body by ~0.5 block; or add it as a
  scooter modifier. Hook in `AirScooter` channel tick.
- Priority: M (iconic, appears in one scene here).

## 04 Air blast (air_blast primary tap)

- Show: p5 3:20.75 to 3:21.5: a single long STREAM of compressed air sweeps across the frame into the rider: a tapered
  band as wide as the target's torso, several body lengths long, off-white to grey (#ACA495 core, #979589 shade),
  60-80 % opaque, with darker grey edge lines; the rider is knocked off the rhino.
- Ours: air_blast primary_tap (`air_blast_primary_tap.jpg` t16.67 to t31): lunge punch, small swirl puff at the fist
  @21.33 (~0.6 block), almost nothing visible in flight, ring swirl at the target @23-28 (~1 block).
- Verdict: GAP
- Gaps:
  - Flight: show has a continuous visible band from hand to target for ~0.5 s; ours is invisible between the puff and
    the impact at recorder distance.
  - Width: show ~0.6-0.8 block band; ours the packet trail is a few thin lines.
  - Colour: ours blue-white thin lines; show neutral grey-white filled band.
- Suggested fix: `AirVfx.flight` PACKET branch (src/main/java/com/avatarbending/ability/air/AirVfx.java ~l.243) and
  `AirVfx.blastRelease` (~l.187): draw a persistent RIBBON from the release point to the current packet position
  (width 0.6-0.8, AIR_STREAK made neutral, alpha 0.75, life 8-10 ticks) so the stream stays on screen; impact keeps
  the swirl.
- Priority: H (the basic airbending attack; ours does not read in flight). The review note "make the streak
  brighter" in final-review/air.md is the same finding.

## 05 Low ground sweep (air_blast modifier tap, kick)

- Show: p6 3:39.33 to 3:40.67: Aang drops into a deep crouch, sweeps an arm/leg low; a ground-hugging gust runs along
  the street raising a tan dust trail (#CDBF98) 2-3 blocks long and knocks Azula flat on her back.
- Ours: air_blast modifier_tap (`air_blast_modifier_tap.jpg` t16.67 to t28.67): standing snap kick, small swirl off
  the foot @21, ring swirl on the target @24.
- Verdict: GAP
- Gaps: no ground-level travel, no dust trail; the body stays upright (show: crouch, centre of mass ~0.5 lower).
- Suggested fix: for the kick variant, spawn the packet at ankle height and emit `AirVfx.dustSwirl`/AIR_DUST along
  its path every tick (`AirVfx.flight` with a `ground` flag); `air_blast_kick_release.json`: crouch (body position
  -0.4) and a low sweeping leg.
- Priority: M

## 06 Aerial spin / spin through fire (air_shield shift = cocoon)

- Show: p5 3:11.0 to 3:11.75: Aang flips upside down above the firebender; two or three broad grey-white swirl bands
  (#D0D4D0, ~70 % opaque, dark grey edge line) orbit him in a ring ~2x his width and split the fire around him.
  p5 3:30.2 to 3:30.35: horizontal corkscrew spin, body sheathed in a tight spiral of grey-white bands, drilling
  through a fireball.
- Ours: air_shield shift_tap cocoon (`air_shield_shift_tap.jpg` t19 to t52.67): jumping spin @19-21, then a sphere
  ~2 blocks wide of many thin white streak lines round the caster, caster visible inside.
- Verdict: CLOSE
- Gaps: ours is a closed cage of many thin lines; show is 2-4 broad bands with open gaps, slightly darker (grey edge).
  No horizontal (drilling) orientation option.
- Suggested fix: `AirVfx.cocoonWrap(float)` (~l.513): fewer, broader ribbons (3 bands, width 0.35-0.45), neutral
  colour, a darker edge ribbon offset behind each band; orient the band axis along the body when the caster is
  moving fast.
- Priority: M

## 07 Wind run (wind_run primary)

- Show: p5 3:27.4 to 3:27.7: each running step whips up curled white-tan wisps (#D8D0B0 to #E8E4D8) at ankle height
  that trail 1-2 blocks behind and curl upward.
- Ours: wind_run primary_full (`wind_run_primary_full.jpg` t53 to t93.67): body pitched forward, streak trail behind,
  cannonball crash @84.
- Verdict: CLOSE
- Gaps: our trail is straight streaks at body height; show has curling puffs at the feet, per step.
- Suggested fix: `AirMobilityVfx.windRunTrail` (~l.56): emit a short curled WISP ribbon at the planted foot on each
  step (alternate sides), mixed AIR/AIR_DUST.
- Priority: L

## 08 Glider (glider_staff gear)

- Show: p6 2:52.67 to 2:53.67: Aang spins the staff, wings snap open, he launches off a roof; p6 2:56.5 to 2:56.67
  close-up: both hands on the crossbar overhead, body hanging below, legs together. Wings are muted brick/maroon
  red-brown (eyeballed #8B3A26 in daylight; sampled #512514 in the blue-lit shot) with a tan wooden frame.
- Ours: gear_air_glider (`glider_staff.jpg` t11 to t175.67, close-ups in the last row): wings open, rider under it,
  arms 140 deg overhead (`air_glider_glide.json`), body pitch 40 deg.
- Verdict: CLOSE
- Gaps:
  - Colour: our wing texture is vivid orange-red #D65424 / #BA4420 with yellow #E0B03E flame details
    (`textures/item/airbender_staff_open_3d.png`); show is darker, desaturated red-brown with no yellow pattern.
  - Pose: in flight shots Aang lies nearly horizontal (body ~70-80 deg); ours 40 deg.
  - Opening: show has a staff twirl and a snap-open; not checked on ours (sheet too distant).
- Suggested fix: recolour the wing texels to #8B3A26 / #6E2C1E, drop the yellow flames; body pitch 65-75 deg in
  `air_glider_glide.json` while moving fast.
- Priority: M

## 09 Air-assisted high leap (no ability)

- Show: p6 3:19.33 to 3:22.33 and 3:37.67: Aang leaps roof to roof, ~3x his height up and several blocks across,
  body tucked/horizontal in the air, and lands in a wide crouch, arms spread, with a small puff of dust. No big
  effect: the "air" is in the height and the hang time. This is the most frequent airbending action in p6.
- Ours: no dedicated air jump. The nearest is air_bomb modifier_tap (`air_bomb_modifier_tap.jpg` t17.33 to t55.67):
  ~2-block leap, crash with a ring and brown dust.
- Verdict: MISSING
- Gaps: no boosted jump (height ~3x body, 6-8 blocks forward) with soft landing; no tuck/flip pose.
- Suggested fix: a passive or tap "air jump" for airbenders (jump + sprint gives ~3x jump height, fall damage
  cancelled, a small swirl puff under the feet on take-off and landing), in `AirMotion`/`AirChannels` with a
  tuck clip. Could be the wind_run modifier on a jump.
- Priority: H (signature, constant in the show).

## 10 Wall jumping (wind_run modifier = wall)

- Show: p6 3:43.0 to 3:44.67: Aang zig-zags up a narrow gap, kicking from one wall to the facing wall, about one
  body height per kick; no visible air effect.
- Ours: wind_run modifier_full (`wind_run_modifier_full.jpg` t47 to t106): runs straight up one wall with white
  streaks, over and down; red particles after landing @91-106.
- Verdict: CLOSE
- Gaps: no wall-to-wall kick; streaks are extra (fine); red ground particles still present (look like blood).
- Suggested fix: allow alternating wall kicks when two walls are within ~3 blocks; find and remove the red
  particle source (already flagged in final-review/air.md).
- Priority: L

## 11 Avatar State glow (avatar state)

- Show: p6 9:15 to 9:19 and 9:48 to 10:09: the eyes become flat pure white with no pupils, the arrow tattoo on the
  head glows white (#F5F7F4) with a warm yellow-white halo (#F9DC9E / #ECC481) that lights the whole face; the glow
  stays steady; at 10:09 to 10:10 it fades back to blue tattoos. No particles.
- Ours: Avatar State (`npc/avatar_state.jpg`, `npc/avatar_state_closeup.jpg`, recorded on a fire bender with
  fire_fists): big white flash @19, then small blue-white eye glows, plus many white diamond/star particles
  around the body for the whole state, and a large white square blob at t46 (closeup).
- Verdict: GAP
- Gaps:
  - Colour: our glow sprites are cool blue-white (0.9/0.95/1.0, `AvatarGlowClient` ~l.102-105); show is warm white
    with yellow halo.
  - Extras: END_ROD diamond particles (60 on entry in `AvatarState.tryEnter`, 3 every second in
    `AvatarState.tickPlayer`) read as confetti; the show has none.
  - Tattoo glow not visible in the evidence because the recorded caster is not an airbender (re-record needed).
  - White square at t46 (closeup): unknown source (possibly fire_fists or a sprite without texture); check.
- Suggested fix: `src/main/java/com/avatarbending/client/avatar/AvatarGlowClient.java`: core colour warm white
  (1.0, 0.98, 0.92), halo (0.98, 0.86, 0.62); remove the END_ROD sends in
  `src/main/java/com/avatarbending/avatar/AvatarState.java` (tryEnter and tickPlayer).
- Priority: H (the Avatar State is a signature moment).

## 12 Avatar State air sphere and levitation (avatar state)

- Show: p6 9:29.5 forms: a low translucent dome rises round him; 9:41 to 9:42.5 Aang floats ~1 body height off the
  ground inside a huge sphere (seen from inside, edge arcs overhead, diameter 6-10x his height); 9:52 to 9:53 seen
  from outside: a clear SPHERE ~3x his height round the floating Aang (and Katara holding him), thin bright rim,
  inside tinted only slightly (#E0DCC0 at ~25 % over the sand), sand blowing round it.
- Ours: `AvatarStateVfx.awaken` (src/main/java/com/avatarbending/avatar/AvatarStateVfx.java): a flash, a radius-6
  shockwave, then a ring at the feet (radius 1.4), one sparse mote ring and three thin ribbons at radius 1.1. The
  Avatar stays on the ground. Evidence: `npc/avatar_state.jpg` t19 to t192.
- Verdict: MISSING
- Gaps: no enclosing sphere, no levitation, no wind/dust drawn round it. The code comment says the hard shell was
  removed because it veiled the body; the show's sphere is a thin-rimmed, mostly clear bubble, so a rim-lit shell
  with very low fill alpha would not veil the body.
- Suggested fix: in `AvatarStateVfx.awaken` add an anchored SHELL (radius 2.6, rim-only look: fill alpha <= 0.15,
  rim alpha 0.6, neutral #E8E6D8), slow spin, plus AIR_DUST motes orbiting outside it; in `AvatarState.tickPlayer`
  hold the Avatar ~1 block up while not moving (slow-fall/hover). Gameplay effect of hovering needs a design ok.
- Priority: H

## 13 Whirlwind column / tornado (tornado, tornado_ride)

- Show: p11 5:51.67 to 5:54.0: Aang spins and a vertical whirlwind column rises round and under him; dense grey-white
  spiral streak bands (#6A7570 to #B3B9AF in shade), a cylinder ~2x body wide, taller than the frame, opaque enough
  to hide what is behind; it slams Combustion Man. p6 9:35 (Avatar State): a sand-coloured ball of swirling wind
  gathers sand off the dunes (ripples spiral into it).
- Ours: tornado primary_full (`tornado_primary_full.jpg` t70 to t206.67): an inverted cone of thin white lines
  ~5 blocks wide at the top, ~3 blocks tall, see-through, mobs lifted; tornado_ride (`tornado_modifier_full.jpg`):
  rings at the feet, rider ~2 blocks up.
- Verdict: GAP
- Gaps: our funnel is wide at the top and squat, made of sparse thin lines; show is a tall narrow dense column of
  thick spiral bands. Colour blue-white vs neutral grey. Brown pixel dust at the base (flagged before).
- Suggested fix: `AirAreaVfx.vortex` (~l.339) and `rideVortex` (~l.389) in
  src/main/java/com/avatarbending/ability/air/AirAreaVfx.java: height:width ratio >= 3:1 (e.g. 6 tall, 2 wide),
  6-8 broad spiral ribbons with the new AIR_BILLOW ramp, alpha ~0.75; replace DUST sprite puffs with soft cloud puffs.
- Priority: M

## 14 Rolling ground wave (air_blast shift = push)

- Show: p11 5:48.67 to 5:49.67: Aang throws a wave of air that rolls along the ground as a thick opaque billow,
  2-3 body heights tall, cream-grey (#BFBDAD body, #868476 shade), hiding the background as it passes.
- Ours: air_blast shift_full (`air_blast_shift_full.jpg` t47 to t86.67): a wide see-through cone of thin white streaks
  ~6 blocks wide, targets pushed back.
- Verdict: GAP
- Gaps: opacity (ours ~30 %, show ~90 %), fill (lines vs volume), colour (blue-white vs cream-grey), height (ours
  ~1.5 blocks, show 3-5 blocks at the front).
- Suggested fix: `AirVfx.push` (~l.386): add a rolling wall of soft cloud puffs at the gust front (AIR_BILLOW,
  scale 2-3, life 10-14 ticks) that advances with the push; keep a few streaks on top.
- Priority: M

## 15 Slam landing (air_bomb modifier = shockwave)

- Show: p11 5:55.0 to 5:56.0: Aang drops inside a whirling column and hits the ground; thick billowing plumes
  (#D1D0C2 body, #9AA195 shade, opaque) burst outward and upward ~2 body heights all round him.
- Ours: air_bomb modifier_tap (`air_bomb_modifier_tap.jpg` t45 to t55.67): landing @48 with thin white rings on the
  ground, then brown pixel dust puffs that hang ~1 s.
- Verdict: GAP
- Gaps: ring is flat and thin, no upward billow; the brown pixel squares (#8C7A5A-like AIR_DUST with the pixel DUST
  sprite at scale 5) read as Minecraft smoke, not show air.
- Suggested fix: `AirAreaVfx.bombBlast` (~l.66-90): replace the `AirVfx.DUST` sprite at scale 5.0 with soft cloud puffs
  in AIR_BILLOW, emitted on a ring with upward+outward speed, life 12-16 ticks; optional falling whirl column
  (`vortex` short) in the 3-4 ticks before landing.
- Priority: M

---

## Verdict counts

15 moves compared: MATCH 0, CLOSE 4 (06, 07, 08, 10), GAP 8 (01, 02, 04, 05, 11, 13, 14, 15), MISSING 3 (03, 09, 12).

## Top fixes (ranked)

1. Air scooter as a real ball (teal-tinted filled sphere ~1 block, crouched rider) - `AirMobilityVfx.scooterBall`,
   `BALL_RADIUS`, `air_scooter_loop.json`. (01)
2. Avatar State sphere + levitation - `AvatarStateVfx.awaken`, `AvatarState.tickPlayer`. (12)
3. Air blast visible as a continuous stream from hand to target - `AirVfx.flight` PACKET, `AirVfx.blastRelease`. (04)
4. Air jump: boosted high leap with soft landing - new in `AirMotion`/`AirChannels`. (09)
5. Avatar State glow warm white, remove END_ROD confetti - `AvatarGlowClient`, `AvatarState.tryEnter/tickPlayer`. (11)
6. Neutral `AIR_BILLOW` ramp + soft cloud sprite for big gusts; make `AIR`/`AIR_STREAK` less blue -
   `primitive/air/AirRamps.java`. (systemic: 13, 14, 15)
7. Air bomb landing billows instead of brown pixel dust - `AirAreaVfx.bombBlast`. (15)
8. Push as a rolling opaque billow wall - `AirVfx.push`. (14)
9. Tornado tall and narrow with thick bands - `AirAreaVfx.vortex`, `rideVortex`. (13)
10. Glider wing recolour to brick red-brown and flatter glide pitch - `airbender_staff_open_3d.png`,
    `air_glider_glide.json`. (08)

## Re-record wanted (10 fps, close camera)

- air_scooter primary_full with a side camera at 3-4 blocks while the ball MOVES (current take hovers in place and
  is wide), plus the end of the ride (dismount).
- air_blast primary_tap side-on at 4-5 blocks to judge the stream in flight (2-3 tick flight is lost at 20 fps
  sheets).
- Avatar State on an AIR bender at close range (current evidence is a fire bender with fire_fists, so the arrow
  tattoo glow cannot be judged); identify the white square at closeup t46.
- glider_staff side view in level flight at ~5 blocks to judge body pitch and the open animation.
- tornado_ride side view showing the full column height.
- air_shield shift_tap (cocoon) close-up to judge band width.

## What could not be judged

- Ids not shown in these parts: air_ball, air_blades, air_pull, air_spout, air_swipe (the arcs at p5 3:16.6 are the
  scooter mount, not a swipe), breath_of_wind, concussive_wake, directed_funnel, aircupressure, spiritual_projection,
  yangchen_suffocation, air_flight (unassisted flight).
- Sound (show parts have no audio).
- Exact scale: show sizes are estimated relative to Aang's height (taken as one player height, 1.8 blocks).

---

## Fix log (lane-show-air)

- 01 Air scooter: OPEN (coordinator review 18:31: the committed close-up cuts off the ball; re-framing, full re-record and dismount check in progress). Code c2bb184e: solid pale-teal ball (AIR_TEAL, radius 0.5, ~1 block wide) with two light spinning bands, dark ground shadow, tan dust trail; rider stands on the ball top (RIDE_OFFSET 1.0, player riding offset dropped), crouched loop pose (body pitch ~30 deg, body down 0.25, legs -40 deg, arms back). Seen in air_scooter_primary_tap.jpg / air_scooter_caster.jpg (moving take).
- 02 Scooter mount and dismount: FIXED c2bb184e (code): 4 body-sized mount arcs (radius 1.0, 5 ticks) and a new 11-ribbon dismount burst played from the single ride exit. Mount seen only at small size on the sheet; dismount NOT verified in an image (the take ends while riding).
- 05 Low ground sweep (kick): FIXED dc7bc6ea: deep crouch (body ~0.4 block lower), low sweeping leg, packet at ankle height with a ground band and dust trail; hit box stays tall. Seen in air_blast_modifier_tap.jpg ticks 16-26.
- 11 Avatar State glow: FIXED 769bbdcf: END_ROD and client confetti (END_ROD, CLOUD, GLOW particles in AvatarGlowClient) removed, steady glow, warm eye bloom, white glowing arrow tattoo (new *_glow textures), blue aura box passes removed, flash texture edge faded. Recorded on an air Avatar (new scene avatar_state_air): avatar_state_air.jpg, glow on in every sampled frame ticks 36-192.
- 12 Avatar State sphere and levitation: FIXED 769bbdcf: a thin spinning wind SHELL radius 2.6 round the chest, low dust ring and ribbons outside it; an air Avatar in the state hovers ~1 block up when idle (AvatarRules.hoverVelocityY, unit test + GameTest). Seen in avatar_state_air.jpg: body clear inside the sphere, feet ~1 block up.
- 06 Aerial spin / cocoon: FIXED 0593586b: the line cage is replaced by 3 broad tilted bands (width 0.45, 80 deg arcs, ring radius ~0.77) with an AIR_GREY edge band each and open gaps; band axis turns along the motion above 0.4 blocks/tick. Seen in air_shield_shift_tap.jpg ticks 26-52 (caster visible inside). The drilling orientation is NOT verified in an image (the take barely moves).
- 07 Wind run: FIXED baec6009: a curled wisp ribbon at alternate feet every 4 ticks (ankle height, trailing 1.6 blocks, curling 0.8 up) plus a dust puff; colour alternates AIR / AIR_DUST. Seen in wind_run_primary_full.jpg ticks 53-76. Not synced to the real footfalls.
- 08 Glider: FIXED baec6009: wing texels recoloured by build_scripts/air/recolor_glider_wings.py to #8B3A26 / #6E2C1E (no yellow left); glide body pitch 70-72 deg, arms 108-110 deg, legs together. Seen in glider_staff.jpg ticks 87-113 (near-flat rider, brick wings).
- 10 Wall jumping: red particles: NOT FIXED (not our VFX): the red chunks are vanilla landing/crack particles of the recorder's RED_CONCRETE lane marks (ShowcaseStage.buildArena) under the runner, wind_run_modifier_full.jpg ticks 96-106. Alternating wall-to-wall kicks: NOT FIXED (needs a two-wall climb rewrite; deferred).
- 04 Air blast (with R2-05): FIXED 3e56ae99: translucent cyan tube (AIR_CYAN #9FD2E0, alpha 0.55) widening from 0.25 at the hand to 0.7 at the head, continuous from hand to impact, fading ~9 ticks after impact; impact adds a half fan of 7 curled streaks back along the heading. Seen in air_blast_primary_tap.jpg ticks 19-29 and air_blast_primary_tap_flight.jpg (full-size crops, frames 57-81 at 10 fps: the tube spans to the target). Faint near the hand.
- 13 Tornado / ride column: FIXED 3e56ae99: tall narrow column (height:width >= 3.2:1, ~7.8 tall x 2 wide), all meshes one handedness, 7 AIR_BILLOW + 7 AIR_GREY solid soft bands (new wind_fill.png), billow puffs at the base, no pixel dust. Seen in tornado_primary_full.jpg. Still brighter white than the show's grey bands. Ride column checked only at contact size (tornado_modifier_full.jpg).
- 14 Rolling ground wave / push (with R2-06): FIXED 3e56ae99: dense cyan-white cone from the joined palms (half angle 16 deg, 6 long) plus ONE rolling billow wave at release that passes the targets by ~0.4 s; new push release clip joins the palms first. Seen in air_blast_shift_full.jpg ticks 50-72.
- 15 Slam landing: FIXED 3e56ae99: brown pixel dust replaced by 6 slanted billow jets (128 px cloud sprite) rising ~3.6 blocks plus a skid ring; caster visible ~8 ticks after landing. Seen in air_bomb_modifier_tap.jpg end frames.
- Systemic colour (round 1 + round 2): FIXED 3e56ae99: AIR #D4E8E8, AIR_STREAK #E0F0F0 (cyan-grey), AIR_BILLOW cream #D6D4C6 / #8E8C7E for dust-carrying gusts, AIR_GREY edge #93A3A4, AIR_TEAL scooter ball, AIR_CYAN stream.
- 11 Avatar State glow (R2-10 correction): FIXED 3e56ae99: halo near-white (0.97, 0.99, 1.0) with a faint cyan edge (0.82, 0.945, 0.945), no yellow, no blue outer sprites. Seen in avatar_state_air.jpg (re-recorded).
- 01 Air scooter (reopened item): FIXED 3136d869 (evidence): per-family close-up framing in make_media.py; air_scooter_caster.jpg ticks 20-107 shows the whole ~1-block teal ball under the crouched rider (shadow faint); air_scooter.jpg is the new combined family sheet.
- 02 Dismount: FIXED 3136d869: the take now ends the ride; air_scooter_caster.jpg tick 113.67 shows the streak burst, the ball gone and the rider set down. Checked for primary_tap only.
- 03 Seated scooter: FIXED 6414b50a (new behaviour): after 20 still ticks the rider sits cross-legged, hands on knees, lowered 0.55 onto the ball top (synced SEATED entity data); any input stands the rider up. JUnit ScooterSeatTest, GameTests in AirScooterGameTests. Seen in air_scooter_primary_full_caster.jpg ticks 74-167.
- 09 Air-boosted high leap: FIXED 6414b50a (new behaviour): jump during a primary Wind Run leaps (LEAP_VY 0.75, LEAP_FORWARD 0.78, 8 chi, 30-tick cooldown), tuck clip in the air, landing clip, take-off wisp and landing dust, fall damage cancelled. Measured in game: 4.5 blocks up, 9.9 across (target 3.5-4 / 6-8: a little high and long; desc text updated). Seen in wind_run_leap.jpg ticks 20-54. The landing crouch with spread arms reads weakly.
- 10 Wall jumping (wall-to-wall kicks): FIXED (code + GameTest; recorded): a clinging wall runner who has climbed 1.8 blocks kicks off to a facing wall within 3 blocks behind (KICK_SPEED 0.42, then climbs the new wall pressing in at 0.2) and zig-zags up the gap; a lone wall behaves as before; small streak puff and the existing wind_run cue at each kick; new looping clip air_wall_kick (legs thrust at the wall left behind, tucked while crossing). GameTest builds a 3-wide shaft and checks >= 3 kicks and >= 4.8 blocks gained. Seen in docs/superpowers/evidence/air/wind_run_wall_kicks.jpg (new take wind_run_wall_kicks, ticks 56-156: the runner crosses the gap four times and climbs both walls, head and limbs attached). Tried and reverted: a relative-position teleport to turn the body to the new wall at each kick; in the recording it threw the runner out of the shaft, so the runner still crosses the gap backwards (player yaw is client-owned). Re-recorded after the revert: ticks 59-196 show the zig-zag up and a fall back down; the red landing particles are still the recorder's lane marks (NOT FIXED, not ours).
