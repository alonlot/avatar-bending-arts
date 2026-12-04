# Firebending, round 2: show vs mod gap list (new footage)

Scope: the fire rows marked NEW or BETTER REF in `ref/catalogue_new.md` (F09, F17, F18, F19, F20, F21, F23, F25, F26, F27, F29),
compared with the committed evidence sheets in `docs/superpowers/evidence/fire/`. Strict test, as in round 1: would a viewer of the show
recognise this move in our frame? Round-1 items (docs/superpowers/sdd/show-compare/gaps_fire.md, numbers 01-16) are not repeated unless
the new footage changes the target; such entries say "UPDATES round-1 item <n>". The C1 (saturation), C2 (anticipation) and C3 (effects die
early) findings from round 1 still apply and are not restated per move.

Method: show frames pulled at 0.33-1 s spacing (2-4 fps on the key moments) into tiled sheets, with larger 426-640 px frames for the
details. Show hex colours are measured the same way as in round 1 (edge = darkest 5 %, mid = median, core = brightest 3 % of the
saturated flame or bolt pixels in one frame). In the red-sky scenes (part13_1 1:4x, 2:3x, 6:5x; part2_2 3:56) the edge value picks up
background, so use mid and core there. Sizes are by eye in body heights (1 body = about 1.8 blocks), +-30 % unless marked rougher.
Our colours are not re-measured on the stone stage here, because the orange guide stripe and the skin tones contaminate the masks;
round 1's C1 numbers stand.

Files (session scratchpad only, not in the repo): `ref/cmp2/fire/s_*.jpg` (show sheets), `z_*.jpg` (large show frames) and the
side-by-sides `01_redirect.jpg`, `02_lightning_windup.jpg`, `03_windup_ring.jpg`, `04_claw.jpg`, `05_pillar.jpg`, `06_roku_ring.jpg`,
`07_camp_ring.jpg`. File parts: part12_2 = `1be34e3d-...part12_2.mp4`, part13_1 = `2db53112-...`, part4_2 = `6d0493b4-...`,
part2_2 = `e4816171-...`, part1_1 = `91fc1210-...`.

Catalogue corrections found while checking:
- F19 is not a fire-breath attack. Iroh breathes slowly in the middle of the White Lotus camp, a head-sized flame curls at his mouth on the
  exhale, and the ring of fire around the camp swells with each breath (F20 is the same shot, seen wide). They are treated as one move (05).
- F29 is not the fire sages. It is Avatar Roku in his temple (part2_2 3:54.5-3:57.5) raising both palms and sending an expanding ring of fire
  across the floor (06).
- F26 at 6:38-6:47 is mostly Aang's Avatar State element rings (V04, not fire lane). The curved streams at 6:47.8-6:50.6 come from the
  rock cloud Aang is inside, so they may be his, not Ozai's (12). Ozai's own jet flight is only visible as a small figure at 6:50.2-6:52.2 (11).
- F25 "blue crescents with orange tips": at 3:46.5-3:47.5 the orange crescents cut through blue ground waves. Whose crescents they are
  (Zuko's orange or Azula's) cannot be told from the frames. The colour is plain orange (09).

---

## 01 Lightning redirection (in one hand, through the body, out the other)
- **Show:** part12_2 2:11.5-2:20.0 (Ozai fires, Zuko redirects). Clear and slow, several angles.
  - Ozai's charge at 2:12.0: both arms swing in a circle and leave white arcs about 1 body across around the arms.
  - Bolt at 2:13.5-2:14.0: one channel the length of the hall (more than 10 bodies) with many side branches, held on screen about 2 s.
    Core #f3fcff, fringe #609da4 to #6eb0bb, edge #308e9f (cyan/teal). No violet.
  - Catch at 2:14.5-2:15.0: Zuko stands in a wide side stance with the catching arm straight out toward the bolt, two fingers extended. The bolt
    enters the fingertips and white arcs spread over his arm and shoulder.
  - Through the body at 2:16.0-2:18.0 (close-ups): arcs run down the arm, across the stomach and into the other arm. The catching arm folds
    in toward the stomach.
  - Out at 2:18.5-2:19.0: a deep lunge with the other arm thrust straight out, two fingers pointing. The bolt leaves from those fingers along
    the floor and back up the hall to Ozai. A white flash at 2:19.5, then an orange explosion at the throne at 2:20.0.
  - In to out takes about 4 s of screen time (stretched by the close-ups). The in-world flow reads as at least 1 s.
- **Ours:** `lightning_redirect` modifier tap, `fire/lightning_modifier_tap.jpg`. Pose: `lightning_redirect_release.json`, forearms crossed in front of the face.
  The in-bolt and out-bolt form a V at @26-31 (about 0.2 s). The out-bolt fires on the same tick as the absorb (`LightningRedirectHandler`,
  `LightningBoltConstruct.reflect` at line 121). Lilac sparks (#b8adcb) sit around the caster from @16 to @52.
- **Verdict: GAP**
- **Gaps:**
  - Body: crossed forearms over the face read as a guard or block, not as a redirect. The show pose is the signature: one arm out to catch, the
    arm drawn to the stomach, then a lunge with the other arm out. None of this is in our clip.
  - Path: the show draws a visible bolt path along the arm, across the stomach and into the other arm. Ours has an `arcHead` FLASH of radius 0.22 over
    `ARC_TICKS = 10`, which cannot be seen on the sheet.
  - Timing: the out-bolt leaves 0 ticks after the catch. The show holds the energy in the body for at least 1 s before the release.
  - Colour: lilac sparks and a white-violet bolt (the LIGHTNING ramp, round-1 item 08) against cyan or teal in the show.
- **Suggested fix:**
  - `player_animation/lightning_redirect_release.json`, a three-beat clip:
    1. Hold (0-0.3 s): the catching arm (right) straight out at the incoming side, the left arm back, a wide stance.
    2. Absorb (on the catch, 0.3 s): the right arm sweeps down to the stomach and the body turns.
    3. Release (0.3 s): a lunge, with the left arm thrust along the look vector.
    The client needs to play beats 2 and 3 on the absorb event, not at the cast.
  - `LightningRedirectHandler`: delay the `reflect` call by about 12-16 ticks (0.6-0.8 s) after the absorb, so that the arc head finishes
    `ARC_TICKS` first. The GameTests that count the out-bolt at the strike need re-keying (they are the reason it fires instantly today).
  - `LightningVfx.arcHead`: replace the single FLASH with a BOLT or ribbon segment that grows along the fingers, elbow, stomach, other elbow and other fingers. Use a radius of about 0.08,
    a FLASH of radius 0.35 at the head, and redraw it every 2 ticks so it crackles.
  - Keep the in-bolt (hurler to fingers) drawn until the absorb, so the viewer sees the hurler connected to the caster's fingers.
- **Priority: H** (the most recognisable fire scene in the new footage; we already have the ability, but it does not read)

## 02 Lightning windup: arcs around the whole body and the finger-drawn ring
- **Show:**
  - part13_1 4:16.0-4:24.0 (Azula, final Agni Kai). Both arms circle slowly. Thick white arcs crackle around her whole body and reach 1-2 body lengths out
    from her. 4-6 arcs are visible at a time and they change shape every frame, for about 8 s of charge. At 4:19.0 the core is #f2fcfa, the mid #7490c1 and the edge #266ba9
    (a night scene; the blue is darker than in daylight). The bolt leaves her two fingers at 4:25.0.
  - part4_2 8:15.0-8:16.5 (Azula on the Fire Nation ship). In a crouched side stance she sweeps two fingers around in a full circle. The fingertip leaves
    a white-blue arc that closes into a ring about 1.2 body heights across, framing her whole body (8:16.5). This takes about 1.5 s. Core #eef5ff, then the bolt at 8:17.5.
  - part12_2 2:12.0 (Ozai): the same arm-circle arcs, about 1 body across.
- **Ours:** `lightning` primary full, `fire/lightning_primary_full.jpg` @11-47. The arm circling is present, but the only light is a spark of about 0.15 block at
  the hand (`LightningVfx.stance` ORB radius 0.18) for the whole 1.8 s charge.
- **Verdict: GAP**. **UPDATES round-1 item 08** (windup part). Round 1 asked for arcs "along both arms". The new reference shows arcs around the
  whole body, out to 1-2 bodies, plus a closed finger-drawn ring.
- **Gaps:**
  - Size: our spark is about 0.15 block. The show's arc envelope is about 3-5 blocks across.
  - Shape: we have no arcs and no ring. The show has a visible circle traced by the fingertip, and jagged arcs that wrap the torso and arms.
  - Colour: the round-1 C/08 cyan fix applies (no violet).
  - Bolt persistence: this confirms round-1 item 08. part12_2 2:13.5-2:15.5 holds the channel about 2 s (round 1 had 1.25 s).
- **Suggested fix:**
  - `client/vfx/ChargeEmberCue.java` / `LightningVfx.stance` for the lightning charge: every 2-3 ticks spawn 3-5 BOLT meshes (radius 0.04-0.06, `lifetime(3)`) from
    random points on the arms and torso to points 0.8-1.8 blocks out. Scale the count with charge.
  - A fingertip ring: a ribbon trail on the leading hand during the arm circle in `lightning_windup.json`, kept alive about 1 s, so the
    circle closes into a ring of about 2 blocks diameter. The `RibbonRenderer` anchor trail used by the fire whip can follow the hand.
  - Hold the released channel about 30-40 ticks with a re-shape every 2 ticks (round-1 08 said 20-25; the new footage supports longer).
- **Priority: H**

## 03 Wrist-grab deflection of lightning (Iroh vs Azula)
- **Show:** part4_2 8:17.0-8:21.0.
  - Azula fires (8:17.5, white-blue frame).
  - Iroh steps in, seizes her wrist (8:18.0-8:18.5) and forces her arm up (8:19.5: her two fingers point at the sky).
  - The bolt goes wild: a full-frame blue-white flash at 8:20.0-8:20.5, and the bolt hits the cliff at 8:21.0 (rock burst, #eef5ff core).
  - This is not a body redirect. It is a melee counter on the caster's arm.
- **Ours:** none. `lightning_redirect` only turns bolts that would hit the stance user.
- **Verdict: MISSING**
- **Suggested fix:** add it to `lightning_redirect` (MODIFIER, same family), not a new slot. While the stance is active, if a creature within 2.5
  blocks in front of the caster releases a lightning bolt, rotate that bolt's direction about 60 degrees upward (or toward the stance user's
  look) instead of letting it fly. Same canon (Iroh's lightning teaching), same timing window, and no new input. The VFX is the existing
  out-bolt plus the absorb flash at the grabbed hand.
- **Priority: L** (a memorable beat, but it needs a nearby lightning caster, which is rare in play)

## 04 Lightning bolt (BETTER REF only)
- part13_1 4:25.0-4:31.0 and 4:35.0 (Azula's bolt, Zuko hit) and part12_2 2:13.5 confirm round-1 item 08's bolt targets (a full channel, held, cyan
  fringe). Nothing new to add beyond the longer hold noted in 02. No separate verdict.

## 05 Breath-paced ring of fire around a camp (Iroh, White Lotus)
- **Show:** part13_1 1:37.5-1:47.0 (F19 + F20).
  - Close shots, 1:37.5-1:42.5: Iroh stands still with eyes closed and breathes. On each exhale (1:38.5-1:39.5 and 1:40.5-1:42.0, about 2.5 s apart) a
    head-sized flame curls at his mouth and a wall of flame rises in front of and around him. On the inhale (1:40.0, 1:42.5) it drops back.
    Mid #ffc226, core #feb781-#fae180.
  - Wide shot, 1:43.0-1:47.0: a ring of fire on the plain around the whole camp. Judged against the people inside (about 25 px), it is about 19 bodies across
    (about 35 blocks). The rim flames are 2-4 bodies tall and spike outward. The ring flares at 1:44.0 and 1:45.5 and calms between. It is held for the whole shot.
    Mid #daaa2d, core #fae180.
- **Ours:** none. `blazing_ring` (`fire/blazing_ring_primary_tap.jpg`) is a 3.5-block sweep that lasts one tile (@27), then 8 separate candles.
  `blazing_ring_sun_warrior` is a waist-height ring of radius 2.8 with tongues at most 0.45 high. Neither is a stationary, tall-rimmed ring that encloses an area.
- **Verdict: MISSING**
- **Suggested fix:** make it the `blazing_ring` **primary full hold** (the family is "a ring of fire around the caster"; the full hold of that slot is free
  of meaning today, and holding to breathe fits the show).
  - While held: a stationary ground ring centred on the cast point. The radius grows with charge from 3.5 to about 8 blocks (35 blocks is camp-scale, too big for play).
  - Continuous rim flames 1.5-2.5 blocks tall, spiking outward 20-30 degrees.
  - It pulses every 50 ticks (about 2.5 s): the height goes x1.4 for 15 ticks, in step with a breathing pose (a chest-up loop in a new `blazing_ring_charge_loop.json`).
  - On release it stays about 3 s, then sinks.
  - Reuse `BlazingRingVfx.suspended` / `groundFlame` with a CONE or WALL ring mesh, so it is one band, not candles.
  - Optional: a small mouth flame (reuse `FireBreathVfx.flame` at scale 0.2) on each pulse.
- **Priority: L** (a calm, scene-setting move; it is distinctive but not a fight move)

## 06 Expanding ring of fire around the caster (Avatar Roku)
- **Show:** part2_2 3:54.5-3:57.5.
  - Raise: at 3:54.5 Roku stands upright with both palms raised overhead, fingers spread. At 3:55.0 a fire vortex swirls up around his body.
  - Ring: at 3:56.0-3:56.75, seen from above, a thick continuous band of fire on the floor around him. At 3:56.0 its radius is about 3 bodies, and by
    3:56.75 it has rolled outward past the sages, at about 6 bodies or more. The band is about 1 body tall and 0.8 body thick, with no gaps. Mid #dd5700,
    core #fdf256 (deep orange with a yellow core).
  - Then (3:57.0-3:58.0) the flames wash over the sages.
- **Ours:** `blazing_ring` primary tap, `fire/blazing_ring_primary_tap.jpg`. A 0.37 s squat, a low spin kick, and a ring sweep at @27 (radius 3.5,
  flames about 1 block tall, peach-white). From @33 to @132 there are 8 separate candle flames on the ground for 5 s.
- **Verdict: CLOSE**, with **KEEP OURS?** for the body motion.
- **Gaps:**
  - The ring is on screen for one tile (about 0.3 s) at a fixed radius. The show's ring is a continuous band that visibly rolls outward over about 0.75 s.
  - The aftermath is 8 candle tongues for 5 s. In the show the ring passes and is gone, with no lingering candles (the review already asks for about 2 s).
  - Colour: C1. Our ring is peach-white; the show is deep orange (#dd5700) with a yellow core.
  - Body: an arms-overhead raise in the show against our low spin kick. KEEP OURS? The spin kick ring is a standard firebending form, it reads well as
    "ring of fire around me", and a viewer recognises the ring itself. Roku's palms-up pose is an Avatar-scale variant.
- **Suggested fix:** `BlazingRingVfx.sweep`:
  - Animate the radius from about 1.0 to `SWEEP_RADIUS` (3.5), then to about 5.0 as a fading outer edge, over 14-16 ticks.
  - Use one continuous band (a ring CONE or WALL mesh, height about 1.2, band width about 0.6) instead of a single-frame flash.
  - Shift the ring colour per C1 toward #dd5700 mid.
  - `BlazingRingMath.GROUND_FLAME_LIFE_TICKS` 100 -> about 40.
- **Priority: M**

## 07 Fire pillars erupting from the ground (White Lotus master, Ba Sing Se)
- **Show:** part13_1 2:30.0-2:47.3.
  - At 2:32.5-2:33.0 a column of fire roars up from the ground in front of the old master; at 2:33.0 he is seen leaping up inside it. It is about 1.5
    bodies wide and taller than the frame (more than 4 bodies).
  - At 2:33.75-2:41.25 (wide shot over the tank field) tall narrow pillars appear one after another at different spots. Each is about 1.5 tank widths
    wide and 4-6 bodies tall, and stands about 1.5-2 s. A new one appears every 1-1.5 s. Mid #fa8608, core #ffe15c.
  - Gesture at 2:38.25-2:39.75: both arms flung up and out with open palms, then swept down and across.
  - At 2:42.0-2:42.75 one gigantic column fills the screen in front of the tanks (mid #ffdc2f).
  - (2:30.0-2:30.75 and 2:44.25 are tank flamethrowers, not bending.)
- **Ours:** none as a pillar. The nearest look is `fire_breathing_wall` (`fire/fire_breathing_modifier_tap.jpg` @16.33-29): a burst of fire about 2.5 blocks tall
  and 3 wide, placed at the aim, that rises in about 0.15 s and is gone by @32 (about 0.8 s). It reads as a bonfire or a low wall, not as a pillar, and it is breathed
  from the mouth rather than raised by the arms.
- **Verdict: MISSING**
- **Suggested fix:** make it the `fire_stream` **SHIFT** variant, "fire pillar" (the SHIFT slot is free).
  - Why fire_stream: a pillar is a sustained jet that comes out of the ground instead of the fist. `FireStreamVfx.flow` / `build` already draws a sustained
    CONE and line flow and only needs a +Y axis and a ground origin at the aimed block.
  - Shape: base radius about 1.2, height 7-9 blocks, standing 30-40 ticks, with a 4-tick rise and a ground flash ring at the base.
  - Gameplay: damage and lift for creatures inside the column, range about 16 blocks.
  - Pose: a new `fire_stream_pillar_release.json`, with both arms thrown up and out (palms open), then driven down.
  - Do not stretch `fire_breathing_wall`. It is a mouth move and a barrier, and the pillar is an arm-driven strike.
- **Priority: M** (a clear new silhouette from the finale; usable as area denial)

## 08 Sustained fire stream, one arm (Zuko vs Azula, final Agni Kai)
- **Show:** part13_1 3:02.6-3:04.0 and 3:36.0-3:38.0.
  - At 3:03.3 Zuko stands in a wide stance with ONE arm straight out and the other at his side. A bright yellow-orange stream comes from his hand: about 0.4 body thick
    at the hand, widening to about 0.8 body at 2 bodies out, more than 3 bodies long, and held at least 1.4 s. Mid #fae131 (yellow), with no smoke.
  - At 3:36.5 Azula lunges deep with one arm thrust forward. A blue stream about 2 bodies thick fills the right third of the frame.
  - At 3:38.0 the two streams meet in a bright burst, the head-on clash.
- **Ours:** `fire_stream` primary full, `fire/fire_stream_primary_full.jpg` @56-82: a one-handed thick stream with a white-yellow core, about 1.1 s.
- **Verdict: KEEP OURS?** (CLOSE on duration). **UPDATES round-1 item 04.**
  - Round 1 asked for a two-hand variant, plus a darker, redder and smoke-laden stream, based on Sozin on the volcano.
  - The new and much clearer reference is ONE arm with a bright yellow body and no smoke, which is what we have.
  - So drop the two-hand animation and the smoke from round-1 item 04. Keep the white-yellow core (the show's own core is near white).
  - A viewer recognises ours.
- **Gaps that remain:**
  - Duration: ours lasts about 1.1 s; the show holds at least 1.4 s. Fix: make the flow re-emit for the whole hold in `FireStreamVfx.flow`.
  - Stance: Zuko's stance is wider and lower than ours (C2-style body motion). Fix in `fire_stream_release.json`: drop the root about 0.2 and widen the feet.
  - Clash (new, optional): when two fire_stream flows meet within about 1 block, spawn a bright FLASH plus a spark burst at the meeting point every 4 ticks and stop
    both flows there. This is a gameplay-heavy change, so mark it optional.
- **Priority: L**

## 09 Blue fire: body and jet exhaust (Azula, final Agni Kai)
- **Show:** part13_1 3:02.6-3:49.3.
  - Colours: at 3:03.3 the stream is edge #32aeeb, mid #6eddf8, core #b7f8f9. At 3:36.5 it is edge #1c73b4, mid #65dcf3, core #b8f9f8.
  - Exhaust at 3:43.0-3:45.0: Azula travels low on blue jets, and the exhaust is bulbous cloud masses 1-2 bodies tall with white highlights, not thin cones.
  - Ground waves at 3:46.5-3:49.0: low blue sheets about 0.5-1 body tall roll along the floor.
- **Ours:** `VfxRamp.BLUE_FIRE`. Still no evidence sheet of any blue cast.
- **Verdict: GAP** (unchanged). This confirms round-1 item 06's ramp targets (pale cyan body, sky-blue edge) almost to the digit; nothing to change
  in that fix. New to round 1:
  - In blue mode the jet exhaust should puff into clouds. Fix in `JetPropulsionVfx.exhaust`: when blue, add a soft cloud emitter (scale 1.5-2.5, `lifetime` 14-18,
    low speed) behind the jet cones.
  - The blue ground waves confirm round-1 item 07 (kick wave).
- **Priority: H** (as in round 1; this is not a new item)

## 10 Thrown fire crescents (final Agni Kai)
- **Show:** part13_1 3:46.5-3:47.5.
  - Four orange crescent arcs side by side, each about 1.5-2 bodies long (rough, +-50 %), curved like claw slashes in a near-vertical plane. They travel across the arena
    floor through the blue ground fire, about a third of the frame per 0.25 s.
  - Mid #f8a945, edge #d36223, core #fcdd83.
- **Ours:** `fire_blade` primary tap (a vertical crescent at reach 3.4 that does not travel) and the `fire_blade_disc` modifier.
- **Verdict: CLOSE**, with **KEEP OURS?** on orientation. **UPDATES round-1 item 11.**
  - Round 1 targeted a horizontal, waist-wrapping crescent from one shot.
  - This reference shows near-vertical crescents, which is our orientation. So drop the "horizontal arc plane" part of round-1 item 11.
  - The travel gap stays: round-1 item 11 already proposes the thrown crescent of about 8 blocks.
- **New gap:** the show throws several (3-4) parallel crescents together. If the thrown variant from round-1 item 11 is built, spawn 2-3 arcs about
  0.4 blocks apart on staggered ticks (0, 2, 4).
- **Priority: L** (on top of round-1 item 11, which stays M)

## 11 Jet flight with a long trailing jet (Ozai, Azula)
- **Show:**
  - part13_1 6:50.2-6:52.2: a small figure (Ozai, about 15 px) travels horizontally across the rock spires at the head of a long jet. The trail is about 0.5-0.8 bodies
    thick, many bodies long, and stays about 1 s (mid #ff820b, core #fdf483). The body orientation cannot be judged at this size.
  - part13_1 2:53-2:55 (F22, DUP): both duellists circle the arena on jets.
  - Azula at 3:43-3:45 travels low and fast on jets (see 09).
- **Ours:** `jet_propulsion` primary, `fire/jet_propulsion_primary_full.jpg` @54-102: a prone, horizontal flight with two 1.9-block foot jets and an ember trail.
- **Verdict: KEEP OURS?** **UPDATES round-1 item 09.**
  - Round 1 called the prone primary a GAP because the cable-car clips showed only upright hops.
  - The finale shows sustained horizontal travel with a long trailing jet, which our primary already gives, and it is cooler in play.
  - Keep the prone flight. Keep round-1 item 09's "boosted leap" only as an option for short hops.
- **Gap that remains:** the trail. The show trail is one thick continuous jet about 1-1.4 blocks wide and saturated orange. Ours is two pale-core
  cones plus loose embers that hang after the flight (review note).
- **Suggested fix:** `JetPropulsionVfx.exhaust`: add a ribbon trail of about 1.0 width and 20 ticks anchored at the feet, with colour per C1. Cut the hanging ember emitter count.
- **Priority: L**

## 12 Long curving fire streams across the sky (finale)
- **Show:** part13_1 6:47.8-6:50.6.
  - 4-5 long streams fan out from one source (the rock cloud) and each bends through 60-120 degrees in flight. They are 10 or more bodies long and about 0.3 body
    thick, with a fireball-like head (mid #ff820b).
  - The source is probably Aang in the Avatar State, not Ozai (see the catalogue corrections).
- **Ours:** `fire_stream_track` modifier (a homing missile that curves at `TRACK_TURN_DEGREES_PER_TICK`), `fire/fire_stream_modifier_tap.jpg`. The take uses a static
  target in a straight line, so the sheet shows no curving.
- **Verdict: CLOSE** (not verified; re-record wanted).
- **Gaps:** we cannot judge the curve from the evidence. If the head is a ball with a short tail, the show's long, attached, bending trail is
  missing. A ribbon trail of about 12 ticks on the track missile would show the bend.
- **Priority: L**

## 13 Ozai's five-finger fire claw
- **Show:** part13_1 6:57.3-6:59.0 and 7:06.0-7:07.3.
  - From one hand (fingers spread), 3-5 thin, straight flame streaks fan out from a single point: about 55 degrees across at 6:58.25, and 4-5 nearly parallel
    streaks about 40 degrees across at 7:06.75.
  - Each streak is a continuous rod, about 0.15-0.2 body thick and 4-6 bodies long. It grows out from the hand over about 0.5 s and stays attached to it.
  - At 7:06.75 white shock rings sit along each streak, about every 0.5 body.
  - Mid #f06014 to #ffbc32, core #fbf772 to #ffee85 (deep orange-red with a yellow core).
- **Ours:** `fireball_barrage_scatter` modifier, `fire/fireball_barrage_modifier_tap.jpg` @18-36. Three two-handed throws, each a 3-dart fan of 50 degrees (`FireballBarrageCurve.SCATTER`:
  jabs 3, darts per jab 3, half-angle 25, roll 45). The darts are thin streaks with a white-yellow head (@24-29), and they leave candle flames on the ground.
- **Verdict: CLOSE**
- **Gaps:**
  - Count and origin: the show has 4-5 streaks from ONE hand in one burst; ours has 3 per throw from both fists, in 3 throws.
  - Shape: our darts are short heads with a fading streak. The show's streaks are long rods that stay connected to the hand while they extend.
  - The white shock rings along the streaks are missing.
  - Colour: ours is white-yellow and peach (C1); the show is deep orange-red (#f06014) with a yellow core.
  - The fan width is fine (50 against about 40-55 degrees).
- **Suggested fix:**
  - `FireballBarrageCurve.SCATTER`: set darts per jab to 5 and fan half-angle to 20-25 on the final jab, or add a single 5-dart "claw" volley as the last jab.
  - `FireballBarrageVfx.dartFlight`: attach an anchor ribbon from the hand to the head for the first 8-10 ticks (width about 0.25), and add a RING mesh (radius 0.3,
    `lifetime(4)`) every 3 ticks at the head.
  - `fireball_barrage_scatter_release.json`: make the last throw a one-hand rake with the fingers spread.
- **Priority: M** (Ozai's finale signature; ours is already close in idea)

---

## Not judged / out of scope
- Fire breathing from the mouth as an attack: still no show reference. F19 is a breath-paced ring (05), not a mouth blast.
- V04 (Aang's orbiting ring of fire, part13_1 6:38-6:46): avatar lane. Note for that lane: it is a horizontal band of fire about 2 bodies in radius
  at waist height, orbiting continuously. It resembles `blazing_ring_sun_warrior`'s ring (radius 2.8), but it is thicker and keeps spinning.
- F02 (DUP), part1_1 6:12.0-6:14.6: Zuko parries Zhao's blasts with forearm sweeps and the fire splits around him. This confirms round-1 item 12 as
  it stands (no change). The blazing_ring spin kick still has no clean show reference (6:15.3-6:15.6 is a foot sweep into a fire kick, too short to judge).
- Combustion bending (F30, DUP): round-1 item 13 stands.

## Verdict count (round 2)
13 entries, 12 with verdicts (04 is a BETTER REF note folded into 02):
- MATCH 0
- CLOSE 4: 06, 10, 12 (unverified), 13
- GAP 3: 01, 02, 09 (09 unchanged from round 1)
- MISSING 3: 03, 05, 07
- KEEP OURS? 2 as the main verdict (08, 11), plus KEEP OURS? sub-points in 06 (spin kick) and 10 (vertical crescent)

Round-1 items updated: 04 (drop the two-hand variant and smoke), 08 (windup arcs around the whole body plus the finger ring, and a longer bolt hold),
09 (keep the prone flight), 11 (keep the vertical crescent; travel and multiple arcs remain). Round-1 06, 07 and 12 are confirmed and unchanged.

## Top fixes (round 2)
1. **Lightning redirection pose and flow (01):**
   - a catch-arm, absorb-to-stomach, out-arm lunge clip in `lightning_redirect_release.json`
   - the out-bolt delayed 12-16 ticks in `LightningRedirectHandler`
   - a visible arm-stomach-arm bolt path in `LightningVfx.arcHead`
2. **Lightning windup arcs around the whole body plus the fingertip ring (02, updates round-1 08):** in `LightningVfx.stance` / `ChargeEmberCue` and
   `lightning_windup.json`; hold the bolt channel 30-40 ticks.
3. **Fire pillar as the fire_stream SHIFT variant (07):** a ground-origin vertical `FireStreamVfx.flow`, 7-9 blocks tall, standing 1.5-2 s, with an arms-up-and-down pose.
4. **Ozai claw on the scatter (13):** 5 rods from one hand, attached ribbons, shock rings, deep orange (`FireballBarrageCurve.SCATTER`, `FireballBarrageVfx.dartFlight`).
5. **Expanding continuous blazing ring (06):** a radius that rolls 1 -> 3.5 -> 5 over about 15 ticks as one band, and fewer, shorter candles (`BlazingRingVfx.sweep`,
   `GROUND_FLAME_LIFE_TICKS`).
6. **Breath-paced camp ring as the blazing_ring full hold (05):** a stationary pulsing ground ring with a radius of 3.5-8.
7. **Stream duration and stance (08):** re-emit for the whole hold; drop round-1 item 04's two-hand and smoke asks.
8. **Blue-mode jet exhaust clouds (09)** in `JetPropulsionVfx.exhaust`, on top of the round-1 06 ramp fix.
9. **Thick continuous jet-flight trail (11):** a ribbon of about 1.0 width at the feet; keep the prone flight.
10. **Wrist-grab deflection on the redirect stance (03).**

## Re-record wanted (10 fps, wide side camera, target about 8 blocks away)
- `lightning_redirect` from a side camera with the hurler about 10 blocks away, to show the catch arm, the body path and the out-arm separately (after fix 1).
- `lightning` primary full, close-up of the caster, to judge the charge arcs and the ring (after fix 2).
- `fire_stream_track` against an off-axis or moving target, so the curve shows (12 cannot be judged otherwise).
- Blue fire on: `fire_stream` full and `jet_propulsion` primary (09). There is still no blue sheet.
- `blazing_ring` primary tap from a high 3/4 camera at 10 fps, to see whether the ring visibly expands (06).

## Lane results (lane-show-fire)
- 01 Lightning redirection: FIXED c288627a + b381f6a5: the out-bolt leaves 14 ticks after the catch (LightningCurve.REDIRECT_DELAY_TICKS, server Release queue), from the other hand's fingertips; arm-stomach-arm arc (redirectPath + arcHead) during the delay; catch / absorb / lunge clips; high front-left camera with the hurler 7 blocks to the side. lightning_modifier_tap.jpg: in-bolt @26-29 ends at the catch hand, charge held on the body, out-bolt @45 in a new direction (clear V). Open: the arm-stomach-arm path reads as a glow on the body, not as a distinct line at recorder distance.
- 02 Lightning windup: FIXED c288627a + 8e3b10d5: 3-4 kinked arcs 0.55-2.6 blocks round the whole body (kept below head height) and a fingertip ring (radius 0.55, tilted 40 degrees, in front of the hands) through the windup; channel held 36 ticks (visible about 40 ticks). 10 fps tiles: head and arms readable in every frame, arcs surround the body. Open (minor): a white glow covers part of the torso for a few frames near the release.
- 13 Ozai claw: FIXED (lane commit "Ozai five-rod claw" + 60abaa57): the scatter throws 3 jabs of 5 rods from ONE hand (fan half-angle 25 degrees), comet-tail orbs with anchor ribbons and shock rings; per-dart damage 1.5 -> 0.9 so a throw stays about 4.5. fireball_barrage_modifier_tap.jpg @22-36: five rods fan out and reach both dummies. Open: colour #ecad19 (more yellow than #f06014); both arms still fling (clip unchanged).
- 06 Expanding blazing ring: FIXED (same batch): one band rolling 1 -> 3.5 -> 5 blocks over 15 ticks (high 3/4 camera, blazing_ring_primary_tap.jpg @24-38); 5 candles for 2 s (were 8 for 5 s). KEPT OURS: squat and low spin kick. Hit radius stays 3.5 (the 3.5-5 stretch is a fading visual edge).
- 09 Blue fire: FIXED (round-1 ramp ff85eb48 + this batch): blue exhaust with soft cloud puffs, no orange left; new sheets bluefire_jet_propulsion_primary_full.jpg, bluefire_fire_stream_primary_full.jpg, bluefire_fire_stream_primary_tap.jpg, bluefire_fire_fists_primary_tap.jpg. Open (minor): blue loose flames hang for about 0.5 s after the flight ends.
- 12 Curving streams: CLOSE, not changed: new take track_aside (target 27 degrees off-axis, top camera) shows the missile leave along the look line and bend onto the target as a sharp kink (15 degrees per tick); a smooth sky-wide arc would need a wider lock cone and slower turn (gameplay change, not made).
- 08 Sustained one-arm stream: KEPT OURS (one arm, no smoke); duration fixed (see gaps_fire.md 04).
- 11 Jet flight: KEPT OURS (prone flight); trail fixed (see gaps_fire.md 09).
- 10 Thrown crescents: FIXED (see gaps_fire.md 11: 3 near-vertical arcs on ticks 0/2/4).
- 03 Wrist-grab deflection: NEW BEHAVIOUR 1b59bb32 + 29a1f611 (fix) + 59feff4b: on the lightning_redirect stance, a caster within 3 blocks aiming a bolt at the stance user (within 40 degrees) has it turned 60 degrees up into the sky; the grabbed bolt can never hit or be caught by the grabber (first version returned it after 15 ticks; fixed). GameTests incl. aGrabbedBoltIsNeverCaughtAndReturnedToTheCaster. lightning_modifier_tap_grab.jpg: grab flash @23.67, full channel up into the sky to the end of the take, hurler not hit. Open (minor): the grab pose reuses the absorb/lunge clip.
- 05 Breath-paced camp ring: NEW VARIANT 6f21be6f + 2e3a72c7 + a02b9405: blazing_ring full hold (charge >= 0.8, chi scales with charge) makes one sustained ring, radius 3.5 at threshold up to 8 at full charge, standing 7 s; rim flames swell 1.8 -> 2.7 blocks every 1.8 s with a mouth flame on each exhale; a creature crossing the band is burned and pushed out (once per 16 ticks), the inside is safe; no fire blocks. Own calm breathing clip. blazing_ring_primary_full.jpg: ring about 16 blocks wide from +0.8 s to +7.5 s, breath visible as flame swell; caster head attached. GameTests in FireShowMovesGameTests. Open (minor): the ring does not end on release (holds resolve at release; 7 s cap instead); push not checked in video, only in GameTests.
- 07 Fire pillars from the ground: NEW VARIANT 6f21be6f + 186bac67: fire_stream SHIFT (fire_stream_pillar, cooldown 45 t, chi 14): column erupts on the creature on the look line (else the ground at the aim, range 14), two smaller side columns 6 and 12 ticks later; each 1.3 radius, 8 tall, standing 1.8 s; pulse every 12 t burns, lifts and pushes out; no fire blocks. Amber ground ring + sparks + rumble at the target from the release tick; own clip with the slam on the eruption. fire_stream_shift_tap.jpg + 10 fps tile: ring at t15, column at t21 (8 t after release), slam crouch at t21, columns about 4.5 dummy heights tall, standing about 2 s; flame median #ffaf3a. GameTests in FireShowMovesGameTests. Open (minor): the ground ring is faint at t17-t19; columns read yellow-white in the core (palette pass 2.1 is next).
