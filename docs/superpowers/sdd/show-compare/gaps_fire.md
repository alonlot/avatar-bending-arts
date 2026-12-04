# Firebending: show vs mod gap list

Scope: firebending moves visible in show parts p5, p6, p9, p10, p11 (640x360, 23.976 fps) compared with the committed
evidence sheets in `docs/superpowers/evidence/fire/` (and `earth/lavabending_*`). Strict test: would a viewer of the
show recognise this move in our frame?

Method: a per-frame colour scan of all five parts at 4 fps (orange/blue/white pixel fractions) found the fire moments;
2 to 4 fps sheets confirmed them. Show hex colours are medians of the saturated flame pixels in one frame (edge = darkest
10 %, mid = middle, core = brightest 5 %). Our hex values are measured the same way on evidence tiles. Sizes are
estimated by eye in body heights (1 body = about 1.8 blocks) and are approximate (+-30 %).
Side-by-side images exist only in the session scratchpad (`ref/cmp/fire/NN_*.jpg`). They are not part of the repo.

Time codes are `part m:ss.ss`. Sheet ticks are given as `sheet @tick`.

Cross-cutting findings (they apply to most moves below):
- **C1, flame colour saturation.** Show orange fire is a saturated yellow-amber. In p5 3:07 it measures core #faea8e, mid #f4b81c and
  edge #d07400. In p11 4:11.5 (Ozai's wall) it is mid #fb9923 and edge #e04604. Our rendered mid-tones are pale peach: fire_whip mid #fcb167,
  blazing_ring mid #f8a368, fire_whip_barrage mid #fbc68b, with the blue channel at 0x67-0x8b against 0x1c-0x55 in the show.
  The flames read pinkish-pale on the grey stage instead of amber. Fix: in `primitive/VfxRamp.java` FIRE, take the 0.10 stop
  blue from 0.30 to about 0.12 and the 0.55 stop from (0.98,0.45,0.08) to about (0.95,0.55,0.02). Check the ribbon
  shader or additive layers in `client/vfx/RibbonRenderer.java` for white bleeding into the mid-tones.
- **C2, anticipation.** Show punches have a visible 0.5-0.75 s cock-back. p5 3:04.25-3:06.5 raises the arm overhead and then
  draws it back, and p6 7:20.00-7:20.50 draws the arm back. Ours: `FireFistsAnimation.STRIKE_SECONDS = 0.1f`, so the fireball appears 0.18 s
  after input. The review already flagged about 0.15 s anticipation for most taps.
- **C3, effects die early.** Show effects stay on screen 0.75-1.5 s. Our tap effects are mostly gone after 0.3-0.5 s, or they
  break into separate "candle" flames that drift up. This happens in fire_fists tap @21.33-28.67, fire_fists full @65.67, fire_blade @23.67 and
  fireball_barrage @31.

---

## 01 Fire punch / fireball (signature)
- **Show:** p6 7:20.00-7:21.00 (a Fire Nation soldier against Iroh). p5 3:18.50-3:19.50 (topknot firebender). p11 8:51.00 (Zuko).
  - Windup: in p6 7:20.00 the striking arm is drawn back past the head, with the other hand forward and an open palm. It lasts about 0.5 s.
  - Release: in 7:20.50 the fist punches straight and a flame bursts at the knuckles.
  - Flight: in 7:20.75 a single coherent comet. The head is about 0.4-0.5 body heights long (about 0.8 block) and teardrop shaped. It has a white-yellow core
    (#fdfad7) and an orange rim (#ef811c), and it trails a 1-2 body-length tail that stays attached to the ball.
  - End: in 7:21.00 it fills the frame towards the target, and Iroh deflects it (see 14).
- **Ours:** `fire_fists` primary tap, `fire/fire_fists_primary_tap.jpg`.
- **Verdict: GAP**
- **Gaps:**
  - Shape: at @19 a ball of about 0.4 block with a faint tail. By @21.33 it splits into 2-3 separate small flames (about 0.3 block each), and by @26.33-28.67 these
    drift upward as loose candles. The show ball never fragments in flight.
  - Size: our ball is about 0.4 block. The show head is about 0.8 block, with a 2-4 block tail.
  - Timing: the cock-back is 0.1 s (C2). The show takes about 0.5 s.
  - Colour: C1.
- **Suggested fix:** `ability/fire/FireProjectileVfx.flight`:
  - Raise the ORB radius `0.3f + p*0.22f` to about `0.45f + p*0.3f`.
  - Make the ribbon `anchorTrail(TRAIL_TICKS=4, 0.32f...)` longer and wider, for example TRAIL_TICKS 8 and width 0.5.
  - Cut the loose-flame emitter (`count(1+2p)` with scale 0.9) so the ball reads as one body.
  - Check why the construct's flames rise after about 0.3 s (gravity or buoyancy on the CORE/EMBER emitters).
  - `FireFistsAnimation.STRIKE_SECONDS` 0.1 -> about 0.3, as in the Fire Whip strike-beat pattern.
- **Priority: H**

## 02 Charged fire blast (fist orb, big blast)
- **Show:** p5 3:27.75-3:30.25.
  - Windup: a deep horse stance, with one arm drawn back at the hip.
  - Charge: at 3:28.00-3:28.25 a spiralling fire orb grows in the cupped hand to about head size or larger (about 0.6 block).
  - Release: at 3:28.50 the blast whites out the frame.
  - Flight: at 3:30.00 the stream-like blast is about 1 body height thick.
- **Ours:** `fire_fists` primary full, `fire/fire_fists_primary_full.jpg` @11-65.67.
- **Verdict: CLOSE**
- **Gaps:**
  - The charge orb at @32-44.67 is a small glow of about 0.3 block against the show's head-sized swirling orb.
  - There is no horse-stance drop. The caster stands almost upright through the 1.8 s charge.
  - The released blast at @60 is a streak about 0.4 block thick, against about 1 body (1.8 blocks) in the show. At @65.67 it breaks into candles (C3).
- **Suggested fix:**
  - The charge orb in `FireFists` / the charge cue: scale the radius with charge up to about 0.35 block (0.7 diameter) and add a spiral ember ring.
  - `player_animation/fire_fists_charge_loop.json`: lower the body about 0.3 and widen the legs.
  - Charged `FireProjectileVfx.flight(power=1)`: ORB about 0.8 block and ribbon width about 1.0.
- **Priority: M**

## 03 Fire jet from the fist (flamethrower punch)
- **Show:** p5 3:04.25-3:07.75.
  - Windup: at 3:04.25-3:04.75 the arm goes straight up, then is cocked back across the chest (about 0.75 s).
  - Release: at 3:06.50 the fist punches forward.
  - Jet: from 3:06.50 to 3:07.75, about 1.25 s. One continuous jet, about 0.3 block thick at the fist and widening to about 1 block. It is more than 3 body lengths long.
    Core #faea8e, mid #f4b81c, edge #d07400. The edges flicker but the jet stays one body.
- **Ours:** `fire_stream` primary tap, `fire/fire_stream_primary_tap.jpg` @16-33.
- **Verdict: GAP**
- **Gaps:**
  - Thickness: at @23-28.67 the jet is a thin line about 0.1-0.15 block thick for its whole length (about 7 blocks). The show jet is 2-6x thicker
    and widens away from the fist.
  - Duration: our line is visible about 0.3 s (@23-31). The show jet lasts 1.25 s.
  - Windup: 0.3 s, which is within the ruling but half of the show's.
- **Suggested fix:** `ability/fire/FireStreamVfx.build`:
  - The CONE `radius(0.4f + c*1.1f)` is the radius at the far end, but the rendered cone is visually thin. Raise the tap radius to about 0.8.
  - Raise the line emitter `radius(0.1f + c*0.45f)` to about 0.25 for c=0.
  - Raise `LINE_LIFE_TICKS` 10 and `CONE_LIFE_TICKS` 12 to about 18-20.
  - Optionally re-emit the flow for 0.5 s on a tap, as the full hold already does.
- **Priority: H**

## 04 Sustained two-hand fire stream
- **Show:** p9 11:11.50-11:14.00 (Fire Lord Sozin on the volcano).
  - Both arms extend to one side.
  - A thick deep-orange stream comes out: mid #e2a352, edge #d06429, core #f8e06b. It mixes with dark smoke and pushes across the frame for 2.5 s or more.
- **Ours:** `fire_stream` primary full, `fire/fire_stream_primary_full.jpg` @56-82.
- **Verdict: CLOSE**
- **Gaps:**
  - Ours is a one-handed thick stream with a white-yellow core along the whole length (@61.67-78). The show stream is darker and redder,
    smoke-laden, and comes from two hands.
  - Our flow lasts about 1.1 s. The show stream lasts 2.5 s or more.
  - Recognisable as a flamethrower.
- **Suggested fix:**
  - `FireStreamVfx.flow`: fade the core to the 0.55 FIRE stop over the second half of the length (core only near the hands) and add a soft dark smoke emitter.
  - `fire_stream_release.json`: a two-hand variant for the full hold.
- **Priority: L**

## 05 Fire whips / sweeping arcs
- **Show:** p5 3:10.00-3:11.50.
  - The bender drops into a wide horse stance with both arms out. Two flame whips, one per arm, swirl in curved arcs on both sides of the body.
    Each is about 2 body heights long, yellow-amber (mid #ebad3f, edge #d26f00).
  - At 3:10.75 both fists rise and vertical flame columns shoot up.
  - At 3:11.00-3:11.25 two arcs cross and converge on the target from both sides.
- **Ours:** `fire_whip` primary tap and `fire_whip_barrage` modifier. Sheets `fire/fire_whip_primary_tap.jpg` @16.67-33 and
  `fire/fire_whip_modifier_tap.jpg` @21-33.
- **Verdict: CLOSE**
- **Gaps:**
  - We have one lash from one hand only. The show uses two whips (left and right) that curve sideways around the body. Ours arcs straight up and over.
  - Colour: our lash is red/peach (mid #fcb167, edge #d6652b). The show is yellow-amber (C1).
  - No horse stance.
  - Recognisable as a fire whip.
- **Suggested fix:**
  - `FireWhipBarrage`: alternate the lash origin between the left and right hand, and give the arcs a lateral bend (FireWhipGeometry).
  - Colour per C1. The barrage uses a WHIP_* ramp (`FireWhipVfx` line 117): move its mid-stop toward #ebad3f.
- **Priority: M**

## 06 Blue fire (Azula)
- **Show:**
  - p6 4:24.25-4:27.75: Azula's blue blasts in the abandoned town. These are a full-frame flash, an arc swing at 4:25.25 and a large jet at 4:27.50.
  - p11 4:15.50-4:16.75: a blue corkscrew blast.
  - p11 8:20.00-8:22.75: a kick wave (see 07).
  - p11 8:36.50: a horizontal blue jet.
  - p11 8:38.50 and 8:43.00: frame-filling spiral blasts.
  - p11 8:58.25: blue fireballs from a spin.
  - p11 9:24.25: a blue fireball.
  - Colour (p11 8:36.5): core #d9fafe, mid #8aecfb (pale cyan), edge #559fe2. Other frames: edge #238bfa, mid #8dd3fb.
- **Ours:** `VfxRamp.BLUE_FIRE` (opt-in, MASTER, `/bending bluefire on`). **No evidence sheet exists** for any blue-fire cast.
- **Verdict: GAP** (ramp). The rendered result could not be judged.
- **Gaps:**
  - The ramp's 0.55 stop is (0.18,0.40,1.00) = #2e66ff royal blue, and its end is #0a126b navy. The show has no royal or navy blue.
    Its body is pale cyan (#8aecfb) and its darkest edge is sky blue (#559fe2 / #238bfa).
  - Our blue fire will read as electric or purple-blue, not as Azula's.
- **Suggested fix:** `primitive/VfxRamp.java` BLUE_FIRE stops:
  - 0.10 -> about (0.60,0.93,0.99) (#99edfc)
  - 0.55 -> about (0.30,0.62,0.90) (#4d9ee6)
  - 1.00 -> about (0.10,0.30,0.65)
- **Priority: H** (Azula's signature, shown in at least 9 shots in these clips)

## 07 Fire kick wave (Azula, cable car)
- **Show:** p11 8:19.50-8:22.75.
  - Chamber: at 8:19.50 a low crouch on the cable-car roof.
  - Kick: at 8:19.75 a straight front or side kick with the sole forward.
  - Wave: at 8:20.00 a long low horizontal sheet of blue fire leaves the foot. It is about 0.5 body high and crosses the whole frame (10+ body lengths).
  - At 8:21.00-8:21.75 it collides with Zuko's orange blast, and at 8:22.25 a curling tail remains. About 1 s on screen in total.
  - The same idea in orange: p11 9:22.00-9:22.75, where Zuko kicks a fire arc along the roof.
- **Ours:** `leg_forms` primary tap (somersault kick), `fire/leg_forms_primary_tap.jpg` @13-26.33.
- **Verdict: GAP**
- **Gaps:**
  - Body: ours is a backflip, with the caster upside down at @16.67-21.33. The show's main fire kick is a standing kick.
  - Effect: ours is a pale crescent of about 1.5 blocks at the caster (`LegFormsMath.SOMERSAULT_REACH = 3.5`), gone by @23.67.
    The show's effect travels as a projectile wave across 10+ body lengths.
  - Colour: our crescent is near white (C1).
- **Suggested fix:**
  - Add a "kick wave" to the leg_forms family, or make the grounded primary launch one.
  - Use a flat travelling construct like `FireBladeDisc` stretched horizontally: about 3 blocks wide, 0.8 high, speed about 1.2 b/t, range 12.
    Spawn it from the kicking foot on the strike beat.
  - `leg_forms_release.json`: a standing chambered kick instead of the somersault (keep the somersault for the airborne or modifier input).
- **Priority: H**

## 08 Lightning
- **Show:** p11 3:54.25-3:58.25 (Azula in the crystal catacombs). Also p11 4:00.50-4:01.75 and p6 4:26.00.
  - Windup: at 3:54.25-3:54.75 both arms sweep in a circle and white arcs crackle along the arms and around the body (about 0.5 s).
  - Release: at 3:55.00, from two extended fingers, with a white flash about 1 body across at the hand.
  - Bolt: from 3:55.25 to 3:56.50, at least 1.25 s with flicker. One jagged channel from the fingers to the far wall, more than 15 body lengths long,
    with 3-5 side branches. Core #fbffff, fringe #89d4df, edge #4bc1cf (cyan). It stays connected to the hand the whole time.
  - Close-up at 3:57.25-3:58.25: thick jagged white bolts with a cyan rim.
- **Ours:** `lightning` primary tap and full, `fire/lightning_primary_tap.jpg` @13-28.67 and `fire/lightning_primary_full.jpg` @11-50.
- **Verdict: GAP**
- **Gaps:**
  - Length and persistence: our bolt is a travelling head with `BOLT_TRAIL = 14` blocks and `lifetime(4)`. On the sheet it shows about 3-5 blocks for about 0.15-0.3 s
    (@21.33-24). The show channel spans the whole distance at once and holds about 1.25 s.
  - Colour: our afterglow at @26.33-28.67 is a violet smudge. The LIGHTNING ramp's 0.30 stop is #ccadff and its 0.60 stop is #7373ff. The show has no violet; its fringe is
    cyan #89d4df.
  - Windup: the tap shows a small spark only. The full hold shows a hand glow of about 0.2 block (`LightningVfx.stance` ORB radius 0.18) and no arcs on the arms.
    The show has bright arcs on both arms during the circle.
  - Branches: ours has 1-2 short branches. The show has 3-5 that reach about 2 body lengths.
- **Suggested fix:**
  - `ability/fire/LightningVfx.flight`: draw the full channel from the hand to the hit point as soon as it resolves (the BOLT mesh anchored at the hand and
    `length` set to the path length). Keep it re-shaping every 2 ticks for about 20-25 ticks with flicker.
  - `primitive/VfxRamp.LIGHTNING`: 0.30 stop -> (0.75,0.95,1.0) and 0.60 stop -> (0.30,0.75,0.82) (cyan instead of violet).
  - `LightningVfx.stance` / the charge cue (`client/vfx/ChargeEmberCue.java`): crackling arc segments along both arms during
    `lightning_windup.json` (1.5 s).
- **Priority: H**

## 09 Jet propulsion (fire from the feet)
- **Show:** p11 8:45.00-8:45.75 and 8:52.00-8:53.25 (Azula on the cable car and cables).
  - Takeoff: at 8:45.25 she is upright and a wide burst of flame blooms under both feet. It is about 1.5 body widths wide and 0.4 body high.
  - Airborne: at 8:45.50-8:45.75 the knees are tucked, flames trail under both soles, and the hop is about 1 body high.
  - Cable hop: at 8:52.00-8:52.25 she rides along the cable with fire under the feet. Colour mid #fbd243, edge #eaa01d.
  - She is never prone or "superman" in these clips.
- **Ours:**
  - `jet_propulsion_air_walk` modifier, `fire/jet_propulsion_modifier_tap.jpg` @17-42.
  - `jet_propulsion` primary, `fire/jet_propulsion_primary_tap.jpg` @19-40 and `_primary_full.jpg` @54-102.
- **Verdict: CLOSE** for air walk. **GAP** for the primary flight pose.
- **Gaps:**
  - Air walk: one downward cone per step (about 1.3 blocks, under one foot) reads as foot jets. The takeoff burst is smaller and narrower than the
    show's two-foot bloom.
  - Primary: the caster flies prone and horizontal (`jet_propulsion_flight_hold.json`) with a long horizontal exhaust trail. The show's
    propulsion is upright hops or rides with the flame under the feet.
- **Suggested fix:**
  - `JetPropulsionVfx.liftoff` / `step`: a two-foot burst on takeoff, about 1.2 blocks wide, as a flat ring plus a cone.
  - Add an upright "boosted leap" pose option for short flights: tucked knees, arms back.
- **Priority: M**

## 10 Wall / curtain of fire (Ozai)
- **Show:** p11 4:08.50-4:12.25.
  - At 4:08.50-4:10.00 the flames rise from the floor around the seated Fire Lord until a solid wall fills the frame behind him
    (mid #fb9923, edge #e04604).
  - At 4:10.75-4:12.25 a continuous low wall of fire runs across the throne-room floor, about 1 body high. The flame tongues merge into one sheet.
- **Ours:** `flame_shield_wall` modifier, `fire/flame_shield_modifier_tap.jpg` @19-82.
- **Verdict: CLOSE**
- **Gaps:**
  - Ours is a row of separate tongues (picket fence) about 1.3 blocks tall and about 4 wide (@27-78), with gaps between them. The show wall is one continuous sheet.
  - The rise: ours appears in about 0.2 s. The show grows over about 1.5 s.
  - Colour: C1.
- **Suggested fix:** `FlameShieldVfx.wall`:
  - Add a continuous base band (a CONE or WALL mesh along the span), so there are no gaps below about 60 % of the height.
  - Increase the tongue overlap.
- **Priority: M**

## 11 Fire crescent / arc blast (Zuko vs Combustion Man)
- **Show:** p11 5:34.25-5:35.25.
  - Swing: Zuko swings both arms in a horse stance.
  - Crescent: at 5:34.50-5:34.75 a horizontal crescent of flame wraps around his waist, about 2 body widths across (edge #eb5708, mid #fbeb76).
  - Blast: at 5:35.00-5:35.25 it is thrown forward as a broad flat blast that fills the frame and meets the explosion.
- **Ours:** `fire_blade` primary tap, `fire/fire_blade_primary_tap.jpg` @13-23.67. Also `fire_blade_disc` modifier @25.
- **Verdict: GAP**
- **Gaps:**
  - Orientation: ours is a vertical crescent about 1.5 blocks tall in front of the caster. The show crescent is horizontal and wraps around the body.
  - Travel: ours stays at reach (`FireBladeArc.CRESCENT_REACH = 3.4`) and is gone by @23.67. The show crescent becomes a projectile.
  - Colour: ours is a near-white pale yellow. The show is saturated orange (C1).
  - Wind-up: `FireBlade.STRIKE_SECONDS = 0.15f`. The show takes about 0.5 s.
- **Suggested fix:**
  - `FireBladeVfx.slash`: allow a horizontal arc plane, and add a thrown variant where the crescent travels about 8 blocks (`FireBladeDisc`
    could take a flat-crescent shape).
  - Raise STRIKE_SECONDS to 0.35.
- **Priority: M**

## 12 Splitting or deflecting an incoming fireball
- **Show:** p11 9:24.25-9:25.25.
  - A blue fireball reaches Zuko (9:24.50).
  - He sweeps both arms out, the fire splits into two arcs that curl around his arms and shoulders (9:24.75-9:25.00), and the arcs dissipate.
- **Ours:** `flame_shield` primary, `fire/flame_shield_primary_tap.jpg`. It is a static vertical ring of fire in front of the hands.
- **Verdict: GAP**
- **Gaps:** ours blocks by holding a ring. The show parts the attack around the body with moving arcs. No arcs follow the arms.
- **Suggested fix:** in `FlameShieldVfx.deflect`, on a blocked projectile spawn two short ribbons that curve from the impact point around
  each arm and fade over about 0.5 s. Optionally add an arms-apart sweep in `flame_shield_release.json`.
- **Priority: M**

## 13 Combustion bending (Combustion Man)
- **Show:** p10 1:29.25-1:31.75, 1:35.50-1:36.00, 2:13.50-2:16.75. p11 4:57.00-4:58.00, 5:13.00-5:15.00, 5:26.50-5:28.00, 5:33.00-5:36.00.
  - Windup: a wide stance, chest out, and the third-eye tattoo glows.
  - At p10 2:15.00-2:15.75 and p11 5:33.50-5:34.00, concentric thin rings and a sparkle trail around the head mark the aim line.
  - Explosion: at the target a frame-filling yellow fireball about 3-5 body heights across (mid #f9e144, core #fef8d1).
  - Seen in at least 8 shots in these clips.
- **Ours:** none. No combustion or third-eye ability exists. "combustion" appears only in air-ability comments.
- **Verdict: MISSING**
- **Suggested fix:**
  - A new fire ability: a forehead beam (thin line with a few rings around the head), delayed about 0.5 s, then a large explosion at the hit point.
  - The VFX can reuse the `FireProjectileVfx.impact` flash and orb scaled 4x.
  - Gate it as a rare or specialist ability (canon: very rare).
- **Priority: M** (a distinctive and recurring villain move, but not general firebending)

## 14 Redirecting a fire blast (Iroh)
- **Show:** p6 7:21.50-7:22.75.
  - Catch: at 7:21.50 Iroh meets the incoming fireball with an open palm.
  - Swing: at 7:21.75-7:22.00 he swings it around his body in a wide arc (a ribbon about 2 body lengths long, following the hand).
  - Throw back: at 7:22.50 he punches it back as a larger blast.
- **Ours:** none for fire. `src/main/java/com/avatarbending/worldgen/fire/DancingDragonTrial.java` notes Ruling R8, "flame redirection is not implemented".
  `lightning_redirect` (`fire/lightning_modifier_tap.jpg`) covers lightning only.
- **Verdict: MISSING**
- **Suggested fix:**
  - A fire-redirect variant, for example on flame_shield with a timed press: capture the incoming fire projectile, run it along an arm-following arc
    for about 0.5 s (reuse the `LightningRedirect` body-path arc and a fire ribbon), then relaunch it at about 1.3x size.
- **Priority: M**

## 15 Lava flow / lava wave (Roku)
- **Show:** p9 9:54.00-9:55.25.
  - Avatar Roku sweeps both arms and a wide wave of lava surges along the ground around him, about 3+ body widths wide.
  - Also p9 9:16.50-9:22.50 and 9:31.50-9:33.50: whole slopes of molten lava flow (bright cracked plates, #fb9923 / #e04604).
- **Ours:** `lavabending`:
  - primary tap, `earth/lavabending_primary_tap_r5.jpg`: a small lava ball and ring that hits a block at @36.
  - primary full, `earth/lavabending_primary_full_r3.jpg`: a vertical lava column about 4 blocks tall.
- **Verdict: GAP**
- **Gaps:**
  - No ground-level lava wave or flow driven by an arm sweep.
  - Our column reads as a spiral pillar. The show's lava is a spreading sheet.
- **Suggested fix:** a lavabending variant that converts and pushes a 3-5 wide strip of ground forward as flowing lava for about 1.5 s.
  This is a gameplay-heavy change; the earth lane owns it.
- **Priority: L** (Avatar-level scene)

## 16 Rapid fireballs (alternating jabs)
- **Show:** p11 8:50.75-8:51.50 (Zuko on the gondola) and p11 9:21.50-9:22.00.
  - Alternating jabs about 0.25 s apart.
  - Each jab throws a round fireball about head size (about 0.4 block) with a short tail (mid #fdca32, edge #f59311) that flies as a ball.
- **Ours:** `fireball_barrage` primary tap, `fire/fireball_barrage_primary_tap.jpg` @16.67-31.
- **Verdict: CLOSE**
- **Gaps:**
  - The muzzle bloom whites out both fists for about 0.5 s (@16.67-26.33; the review also says to cut it by 30 %).
  - The projectiles read as thin streaks plus loose flames, not as round balls.
- **Suggested fix:**
  - `FireballBarrageVfx`: cut the muzzle flash radius by about 40 %.
  - Give each dart an ORB head of about 0.2 radius (as in `FireProjectileVfx.flight`).
- **Priority: M**

---

## Not judged (no clear show reference in these five parts)
- fire_breathing: the "man breathing fire" at p10 2:15 is Combustion Man's third-eye attack, not fire breath.
- flame_charge and flame_knives: Azula holds a tall blue flame at p11 4:22.15, but it is too brief to call a fire dagger.
- blazing_ring: no low spin-kick ring was seen.
- fire_blade_disc, flame_shield_sphere, jet_propulsion_wall_run, leg_forms dropkick and fire bomb, fire_stream_track, fireball_barrage_scatter.

## Verdict count
16 moves: MATCH 0, CLOSE 6, GAP 8, MISSING 2. The CLOSE moves are 02, 04, 05, 09 (air walk), 10 and 16. Two items need a re-record to confirm:
06 (blue fire, never rendered) and 09 (the primary flight is a GAP, the air walk is CLOSE).

## Top fixes (ranked)
1. **Lightning (08):** the full channel from the hand to the target held about 1.25 s, cyan instead of violet in `VfxRamp.LIGHTNING`, and arcs on the arms
   during the windup (`LightningVfx.flight`, `stance`).
2. **Fire punch fireball (01):** one coherent comet ball about 0.8 block with an attached 2-4 block tail and no breaking into candles, and a 0.3 s
   cock-back (`FireProjectileVfx.flight`, `FireFistsAnimation.STRIKE_SECONDS`).
3. **Blue fire ramp (06):** pale cyan body (#8aecfb) and sky-blue edge (#559fe2) instead of royal or navy (`VfxRamp.BLUE_FIRE`). Then record it.
4. **Fire jet tap thickness and duration (03):** 0.3 block at the fist widening to 0.8-1 block, visible about 1 s (`FireStreamVfx.build`
   radii and `LINE_LIFE_TICKS` / `CONE_LIFE_TICKS`).
5. **Global flame saturation (C1):** mid-tones amber #f4b81c instead of peach #fcb167 (`VfxRamp.FIRE` 0.10 and 0.55 stops, ribbon blending).
6. **Travelling kick wave (07):** a standing kick that launches a flat travelling fire wave (leg_forms family).
7. **Fire redirection (14):** the Iroh-style catch, swing and throw-back for fire projectiles (Ruling R8 gap).
8. **Horizontal crescent that travels (11):** fire_blade arc plane and thrown variant, STRIKE_SECONDS 0.15 -> 0.35.
9. **Continuous wall (10)** and **two-arm whips (05)**.
10. **Combustion bending (13):** a new ability (third-eye beam plus a large delayed explosion).

## Re-record wanted (10 fps, wide side camera, a target about 8 blocks away)
- Blue fire on (MASTER, `/bending bluefire on`): fire_fists tap, fire_stream tap and full, fire_whip, leg_forms primary. No blue sheet exists.
- lightning primary full: measure the bolt length and persistence frame by frame. At 60 fps playback the sheet tiles skip most of the bolt's 4-tick life.
- fire_fists primary tap: confirm whether the ball truly fragments in flight (@19-26) or whether only the tiles sample that moment.
- jet_propulsion primary tap from a side camera, to compare the takeoff burst with the show's two-foot bloom.
- fire_stream primary tap with a side camera close to the caster, to measure the jet's thickness at the fist.

## Lane results (lane-show-fire)
- 08 Lightning: FIXED ff85eb48 + 54f14571: on resolve one jagged channel from the hand to the end point, held 28 ticks (visible 15 frames at 10 fps, about 1.5 s with fade), sideways stray capped at 8 % of the length (max 0.8 block), 3-5 branches 1.5-3 blocks, white core with cyan rim, no violet; release flash at the fingers; no sky stroke when a channel is drawn; white-cyan arcs along both arms and around the body through the windup. Seen in lightning_primary_full / _primary_tap sheets and 10 fps tiles.
- 06 Blue fire ramp: FIXED ff85eb48: BLUE_FIRE stops (0.60,0.93,0.99) / (0.30,0.62,0.90) / (0.10,0.30,0.65). Measured body about #57c6ff (target #8aecfb), edge about #66bdf2 (target #559fe2): sky blue, not royal or navy; a little more saturated than the target. New sheets bluefire_fire_fists_primary_tap.jpg, bluefire_fire_stream_primary_tap.jpg.
- C1 Flame saturation: FIXED ff85eb48: FIRE 0.10 stop blue 0.12, 0.55 stop (0.95,0.55,0.02). Mid-tone fire_fists #dbac3b -> #ffc400 (target #f4b81c), fire_whip #ef9e43 -> #ffc425, blazing_ring #f18d4f -> #ff964a (still orange). All fire abilities re-recorded once; none turned white, pink or invisible. RibbonRenderer white bleed not checked.
- 01 Fire punch fireball: REOPENED (coordinator review of b6c3dfa9: in flight at +0.60 s and +0.67 s the ball is a thin streak with no head). Earlier 57a7b0a6: one comet, ORB radius 0.65+0.3p (ball about 0.6-0.7 block, white-yellow core, orange rim), attached 8-tick ribbon tail about 3-4 blocks, no loose candles in flight (launch puff removed, flight flames 4 ticks without drift); cock-back STRIKE_SECONDS 0.1 -> 0.3 (arm back, other hand forward); tap speed 2.5 -> 1.2 b/t so the ball is seen in flight (about 0.3 s to the 8-block target). Median colour #e9a814. Open (minor): a few small flames stay along the path for about 0.3 s after impact.
- 03 Fire jet tap: FIXED 57a7b0a6: cone radius 0.8, line radius 0.25, ribbon 0.5, life 18/20/16 ticks: one thick continuous jet widening to about 1 block at the target, visible about 0.8 s (target 1-1.25 s). Open (minor): a few rising flames at the end.
- 16 Rapid fireballs: FIXED 57a7b0a6: muzzle flash 0.35 (about -40 %), dart ORB head 0.26 radius with a short wide trail: round balls with tails. Open (minor): the muzzle flash is still bright at the fist for a moment.
- 07 Fire kick wave: FIXED feb229da + 7f4124b3: the grounded leg_forms primary is a standing chambered kick (0.35 s chamber, sole forward); on the beat a flat fire sheet (3 wide, 0.8 high, 1.2 b/t, range 12, each creature hit once, stops at walls, no fire blocks) travels from the foot; seen crossing about 8 blocks and hitting both dummies, on screen about 0.7-0.8 s, colour #e1a414; vertical shove capped at 0.3 (dummies stagger along the ground). The airborne cast keeps the somersault/spiral (KEPT OURS for the air case).
- 11 Crescent: FIXED 4e7cdbf2 + 7f4124b3 (target updated by gaps_fire_2.md item 10: near-vertical, several arcs): STRIKE_SECONDS 0.15 -> 0.35 with a two-arm horse-stance swing; the vertical close slash is kept, then a volley of 3 near-vertical claw arcs (2.6 tall, 2.4 wide, ticks 0/2/4, 1.2 b/t, range 8, each creature cut once) travels to the far dummy. Median colour #f2b32f (a little more yellow than #f8a945). Open (minor): a thin yellow trail streak runs through the arcs.
- 10 Continuous wall: FIXED 0858b1ab: base band + curtain mesh along the full span with overlapping tongues: one continuous sheet, no gaps, about 1-1.2 bodies tall; grows from the floor over about 1.25 s (effect resent every 2 ticks for 25 ticks; the hit volume stays full from tick 0). Open: colour too yellow (median about #ffd847 against the show's #fb9923); a few loose flames float near the caster.
- 05 Two-arm whips: FIXED 49708662: barrage lashes alternate hands and bow round the outside of their own hand (mostly lateral), horse stance in the barrage clip; WHIP_BODY/OUTER/LICKS ramps moved to amber (median about #ffac3a; also used by blazing_ring, flame_knives and Energybending). 10 fps tiles show an upper and a lower lash converging on the target. Open (minor): the near lash fills the lower half of the frame for about 0.2 s at the start.
- 01 Fire punch fireball (after reopen): FIXED e549c50a + bf5bc774: ORB radius 0.85+0.2p (about 0.8 block tap, 1.0 charged) at the front of the flight in every 10 fps frame until impact; on impact the anchor trail vanishes within 2 ticks (RibbonTrail.release, all anchor-trail users) and an impact orb of about 2 blocks (3 charged) bursts on the target for 0.4 s. Flight to the 8-block target takes about 0.3 s. Open (minor): a few small loose flames after the hit.
- 02 Charged fire blast: FIXED e549c50a: charge orb grows to about 0.7 block across with a spiral ember ring; deeper horse stance (about 0.25-0.3 block lower); charged comet about 1.0 block thick with a 1.0-wide tail; burst about 3 blocks on the target.
- 04 Sustained stream (reduced by gaps_fire_2 item 08: one arm kept, no smoke): FIXED 5d995c75 + bf5bc774: the flow re-emits for the whole hold (about 2.5-2.8 s on screen, re-aimed each pulse), about 0.3 block at the fist widening to about 1.1-1.4 blocks, targets readable through it; damage stays at the strike (the longer flow is visual). Open: colour still yellow-orange rather than #e2a352; a few loose flames rise near the far end.
- 09 Jet propulsion (reduced by gaps_fire_2 item 11): KEPT OURS: the prone flight stays (coordinator decision; it reads as Ozai/Azula jet flight). Trail FIXED aec5161d: three layered ribbons (1.0/0.85/0.6 wide, about 7 blocks long) form one thick continuous jet behind the feet; foot flames live 5 ticks, nothing hangs after the caster passes (jet_propulsion_primary_full @54-118). Median #ffcc3e. The optional upright boosted hop was not added.
- 12 Splitting an incoming fireball: FIXED aec5161d: a blocked fire projectile spawns two ribbons from the impact point that curve out round each side of the caster for about 0.5 s (FlameShieldVfx.split); new showcase take FireballStage (a master hurls a real fireball at the shield). 10 fps tiles show the ball arriving and the arcs splitting round the caster. Open (minor): one arc is partly hidden by the shield ring; no arms-apart sweep.
- 15 Lava flow: NOT FIXED: lavabending belongs to the earth lane (gap list says so); not touched here.
- 14 Fire redirection (Iroh): NEW VARIANT 1b59bb32 (+ fbff4c3f, 5b30879b, c19599ec, d5ef9f0a): a timed parry on the flame_shield L shield (all three flame_shield inputs were taken): a fire projectile of another bender that meets the shield in its first 16 ticks is caught, swung round the body as a fire ribbon for 10 ticks (arc about 4.4 blocks), then returned along the caster's look as a FireRedirectBlast with 1.3x damage and radius, owned by the redirector (one catch per shield; a returned blast and lightning are never caught). New clip flame_shield_parry, JUnit FireRedirectMathTest, GameTests (blast hits the creature in the new direction, not the old line; source is the redirector; one catch). Sound: existing flame_shield cues. flame_shield_primary_tap_parry.jpg: ball arrives @19.67, swung round the body @24-28, bursts on the hurler @33. Open (minor): the swing reads short; the shield ring stays up.
