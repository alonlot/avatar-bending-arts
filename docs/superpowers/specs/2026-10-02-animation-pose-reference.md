# Animation Pose Reference - from in-show scrolls, statues and title-card poses

Date: 2026-10-02
Parent: `2026-09-17-avatar-bending-arts-design.md` (section 7, animation); the four nation specs
(`fire-nation`, `water-tribes`, `earth-kingdom`, `air-nomads`).
Status: reference only. Nothing here changes a spec, a clip or a rig. It is input for whoever
keys a clip.

Reference images are copyrighted. They live in
`.superpowers/reference/scrolls/` (git-ignored, never committed). This file only describes them.

## 0. Read this first

### 0.1 What actually exists in the show

| Element | Canonical "illustrates the moves" artefact | Found |
|---|---|---|
| Water | **The waterbending scroll** ("The Waterbending Scroll", Book 1 ep 9): 22 numbered tai chi figures | yes, but only as a 333x250 screenshot (about 25 px per figure). Section 1. |
| Fire | **The Dancing Dragon statues** (sunstone chamber, "The Firebending Masters"): twenty statues, one step each | partly: 3 of the steps (4, 7, 10) plus the chamber overview. Section 2. |
| Earth | **None.** There is no earthbending scroll or statue set in the series. | no. Section 3 uses title-card and episode stills instead. |
| Air | **None.** No scroll, carving or mural in ATLA illustrates airbending stances. The wiki lists no scroll for the Northern Air Temple episode. | no. Section 4 uses title-card and episode stills instead. |

The user's brief assumed scrolls exist for all four nations; only water has one. Earth and air
sections are therefore built from the title-sequence silhouettes and episode stills, which are
real in-show poses but are not instructional diagrams. Treat them as lower authority.

### 0.2 Confidence tags

- **[S]** read directly off an image I opened (source image named).
- **[S~]** read off an image that is too small or too stylised to be sure (most scroll figures,
  all silhouettes). The silhouette fixes stance direction, lead leg and rough arm height; angles
  are my estimate.
- **[R]** standard description of the real martial-arts posture, written from general knowledge.
  I tried to fetch limb-level descriptions from the web (Wikipedia, wiki pages, several tai chi
  sites); the pages that loaded gave posture names and prose without limb positions, and the
  better ones were blocked (HTTP 403/402). So [R] text is **not** quoted from a fetched source.
  The one real-world image I did open is the public-domain photo of Yang Chengfu in Single Whip.
- **[I]** inference or recommendation, not visible anywhere.

### 0.3 Keying vocabulary (matches the mod rig)

From `FireFistsAnimation.java`: the vanilla player arm is **rigid** (no elbow), and current clips
use no `bend` keys. So every arm description has two parts: what the pose looks like (with an
elbow angle), and what a rigid arm can approximate.

- Shoulder **pitch**: 0 = hanging, -90 = horizontal forward, -180 = straight overhead, +20 = hand
  drawn back to the hip.
- Shoulder **roll** (abduction): 0 = at the side, 90 = horizontal out to the side. The mod's right
  arm uses positive = outward, left arm negative = outward. I quote roll as a magnitude ("out 90").
- **Elbow**: degrees of flexion, 0 = straight. Needs playerAnimator bend; today unavailable.
- **Torso yaw**: mod convention, positive = striking-side shoulder rotated forward.
- **Stance**: foot spacing in shoulder widths (SW); knee flexion in degrees (0 = straight leg).
- Figures are described as **lead / rear** limbs, plus which way they face on screen. Mirror
  for a left-hand-lead version.

---

## 1. WATER

### 1.1 The waterbending scroll (figures 1-22)

Source: `water_Waterbending_scroll.png` (333x250, wiki file `Waterbending scroll.png`),
`water_Film_-_Waterbending_scroll.png` (the 2010 film's scroll; not used, different art).
The figure numbers and names are the wiki's ("Waterbending scroll" article, Postures list); the
scroll text reads "Waterbending practice, form one" down the left and "Single water whip" at the
bottom right (wiki trivia; Chinese-in-Avatar blog). The wiki says the art follows the **24-step
(Yang simplified) tai chi form** and "all the moves shown on the scroll are used in the series".

Layout as I counted it from an 8x enlargement: row 1 = figures 1-7, row 2 = 8-12, row 3 = 13-18,
row 4 = 19-22. Water-stroke marks (crescents, ribbons, waves) are drawn trailing the hands and
feet, which is what lets you read arm and leg direction at this size.

**Honest limit.** A figure is ~25 px tall. I can read: stance width, lead leg, whether the torso
is upright or leaning, whether an arm is high or low, and where the water mark goes. I cannot
read hand shape, elbow angle or head turn. Numbers below are therefore [S~] for the silhouette
plus [R] for the real posture, merged. Where they disagree I say so.

#### WS-1 Beginning Posture (Ch'i Shih), figures 1-4 [S~ + R]
- Faces: the viewer (front-on), all four figures.
- Stance: fig 1 feet together; figs 2-4 feet shoulder width (~1 SW), toes forward, knees soft
  (~10-15 deg flexion, visible as a slight drop in fig 4).
- Torso: upright, no lean, no twist.
- Arms, as drawn: fig 1 hang at sides; fig 2 hands out from the hips with elbows flared (triangle
  silhouette; pitch ~0, out ~25); fig 3 hands raised in front of the chest, forearms near-parallel
  (pitch ~-70 to -90, elbow ~60); fig 4 hands lowered, arms rounded in front of the lower belly
  (pitch ~-25, elbow ~40).
- Arms, real posture [R]: from the sides the arms rise **forward** to shoulder height, nearly
  straight (elbow ~15), palms down, shoulder width apart; then elbows drop and palms sink to
  waist height as the knees bend slightly. The scroll compresses this to four frames.
- Head: level, looking forward [R].
- Mapping: **Stream the Water** (water spec ability 1) windup. The spec already quotes this
  posture; the scroll confirms the rise and sink. The "palms turn over and draw back toward the
  belly" half is not visible in the scroll at this size [I]. Also the natural neutral/ready pose
  before any water ability.

#### WS-2 Grasp Sparrow's Tail, Ward-off Left (Lan Ch'iao Wei, P'eng, Tso), figures 5-7 [S~ + R]
- Faces: screen right.
- Fig 5: feet ~1 SW apart, weight on the rear leg; both arms rounded in front of the chest as if
  holding a ball (lead hand low, rear hand high), torso upright. Fig 6: lead foot stepping
  forward, lead forearm out in front at chest height with a crescent mark on it. Fig 7: **long
  front lunge**, front knee bent (~100-110 deg flexion), rear leg extended back-diagonal
  (~165-170 deg, nearly straight), torso upright to slightly forward, lead arm rising forward and
  up with the crescent sweeping up and back over the shoulder.
- Real posture [R]: lead (left) foot steps forward heel first into a bow stance, weight ends about
  70% front; lead forearm arcs up in front of the chest, **palm facing the body**, wrist at
  shoulder height, elbow slightly lower than the wrist, elbow bent ~100-110; rear hand sinks to
  the hip, palm down, elbow ~90; torso faces forward-left, hips level.
- Discrepancy: the water spec says "70% of the weight on the rear leg". That is fig 5 (the setup),
  not fig 7. The finished Ward-off is front-weighted. [S~/R]
- Mapping: **Water Shield** (ability 4), L hold: windup = fig 5, hold = fig 6-7 forearm. The
  circular "parry never a flat block" reading fits the arc drawn on fig 7. Also opening beat of
  **Phase Change** (ability 13; spec says "a rising Ward-off").

#### WS-3 Turn and Strike with Heel (Chuan Shen Teng Chiao), figures 8-10 [S~ + R]
- Faces: screen right.
- Fig 8: single-leg stance, the other knee drawn up (hip flexion ~90), upper body slightly
  back, wrists crossed in front of the chest with a ring mark behind them. Fig 9: support leg
  straight (knee ~10), kicking leg thrown out **horizontal at hip height**, heel leading, foot
  flexed; arms separated, one reaching forward over the kick and the other back and up with an arc
  above the head; **a long horizontal water streak leaves the heel/foot** (the strike). Fig 10:
  recovery, narrow upright stance, one arm swept back in an arc, the other in front.
- Real posture [R]: pivot on the ball of the rear foot to turn (this is the "turn"), cross the
  wrists at the chest (palms in, ~elbow 90), lift the knee, then push the heel out at hip-to-waist
  height with toes hooked up while both palms separate to shoulder height, fingers up (pitch -90,
  out 60-90, elbow ~20), torso upright, gaze along the kick.
- Mapping: **Ice Spear** (ability 7): windup = fig 8 (wrists cross), release = fig 9, recover =
  fig 10. The spec's description matches the scroll. **Also Water Whip shift "water kick"**
  (ability 3): the spec cites Korra's pro-bending kick, but fig 9 shows the same idea on the
  scroll itself, a stream driven off the foot. That is a better canon anchor than the spec
  currently names [I].

#### WS-4 Squatting Whip (Tan Pien Hsia Shih), figure 11 [S~ + R]
- Faces: screen right.
- Rear leg in a deep squat (hip and knee ~120-130 deg flexion, thigh near horizontal), lead leg
  extended straight forward along the ground, torso folded forward over the squat (~35-45 deg),
  one arm trailing back/up behind (reads as the hooked hand), the other hand low, skimming along
  the extended leg; a water streak trails off the lead foot.
- Real posture [R]: from Single Whip, sink onto the rear leg with the knee tracking over the toes,
  front leg straight with foot flat, torso inclined but spine long; hook hand stays high behind
  (pitch +20..+40, out ~70); front palm lowers along the inside of the front leg, facing forward.
- Mapping: **Ice Sled** (ability 9), exactly as the spec says; and the middle beat of **Phase
  Change** ("drops into Squatting Whip"). Rig note: this needs hip and knee flexion; a rigid-leg
  skeleton cannot do it without a body-height drop of ~4-6 px plus bends [I].

#### WS-5 Brush Left Knee and Twist Step (Tso Lou Hsi Yao Pu), figure 12 [S~ + R]
- Faces: screen right.
- Wide bow stance (~2.5 SW long), front knee ~100 deg, rear leg diagonal and straight, torso
  upright, one arm extended forward at about shoulder height with a long water ribbon running out
  past the hand (the push), the other arm low and back.
- Real posture [R]: lead (left) palm sweeps down across the left knee and stops beside the left
  hip, palm down, elbow ~120; rear (right) hand pushes forward at nose/shoulder height, palm
  forward, elbow ~120 to 150; weight ~70% front; torso upright and square.
- Mapping: **Ice Prison** (ability 8): low sweep = creeping ice (windup/early release), high
  push = seal (release). The spec's two-hand split is the real posture; the scroll shows only the
  pushing arm clearly.

#### WS-6 Single Whip (Tan Pien), figures 13-18 [S~ + R + photo]
- Faces: screen right for figures 14-18.
- Figs 13-17 (the sequence into the whip): 13 upright, one arm angled down-and-out to the
  figure's lower right; 14 a stepping lunge with the arm low and a splash mark; 15 weight rear,
  ball-hold on the left side; 16 upright, hands held at chest as if holding a ball; 17 an arm
  circles up on the left with a wave mark (reads like Cloud Hands). I can see the progression but
  I cannot assign each to a specific real sub-move with confidence.
- **Fig 18, the finished whip**: long deep bow stance, lead knee ~100-110 deg, rear leg straight,
  torso upright, lead arm extended **horizontally forward** with open hand and the whip line
  running from the palm out of frame, rear arm out the other side.
- Real posture [R] and the photo `real_Yang_single_whip.jpg` [S] (Yang Chengfu, c.1930, public
  domain, Wikimedia Commons "Yang-single (restoration).jpg"): wide bow stance with the weight
  forward, torso upright and turned slightly toward the rear; **both arms out horizontally**
  (pitch about -90 for the lead arm, the rear arm out ~90 and slightly behind), lead palm open,
  fingers up, heel of the hand pushing out; rear hand a **hook** (fingertips pinched to the thumb,
  wrist bent down); head turned to look past the lead palm. In the photo the arms read as a
  straight line from fingertip to fingertip.
- Cross-check in the show: `water_Water_whip.png` shows **Aang in exactly this pose** (deep bow,
  both arms out in a line, whip streaming from the lead hand across the lake) [S]. So fig 18 is the
  pose the show animates.
- Mapping: **Water Whip** (ability 3): windup = fig 17 circle (arm arcs up/back), release = fig 18,
  recover = back to fig 16. The spec ("rear hand hooks, waist turns, lead palm sweeps out
  horizontally") matches. Katara's first attempt `water_Katara_practises_the_water_whip.png` [S]
  is the same move seen from behind: arms raised shoulder height or higher and splayed, feet close
  together, whip arcing above and to the right (the beginner's mistake version).

#### WS-7 Grasp Sparrow's Tail, Press (Lan Ch'iao Wei, Chi), figures 19-20 [S~ + R]
- Faces: screen right. Fig 19: bow stance, forearm(s) forward at chest height, wave rising ahead.
  Fig 20: upright narrow stance, both hands forward at chest height, wave mark.
- Real posture [R]: rear palm placed on the inside of the lead wrist, forearms form a "square"
  in front of the chest at chest height (pitch about -70, elbows ~100), weight shifts to ~70% front,
  torso upright.
- Mapping: **no ability cites it.** Candidate [I]: the held "compress" beat of Water Bullet hold-L
  (ability 2); not stated by the spec.

#### WS-8 Grasp Sparrow's Tail, Push (Lan Ch'iao Wei, An), figures 21-22 [S~ + R]
- Faces: screen right. Fig 21: tall narrow stance, weight settled back, hands drawn in toward the
  belly, wave crest at the rear. Fig 22: bow stance, both hands extended forward at chest/shoulder
  height, a very large horizontal wave rolling forward.
- Real posture [R]: from weight-back, palms (shoulder width apart, fingers up) press forward and
  slightly up at chest height (pitch -80 to -90, elbows ~20-30 at the end) while the weight rolls
  forward to ~70% front; torso stays upright; the push comes from the rear leg through the waist.
- Mapping: **Water Bullet** (ability 2): windup = fig 21 draw-in, release = fig 22. The spec's
  description matches the scroll. This is the best-supported water mapping because fig 22 is
  also the scroll's final frame.

### 1.2 Water, supporting in-show stills

| ID | Source (local file) | Read | Maps to |
|---|---|---|---|
| WA-1 | `open_Opening_Pakku_waterbending.png` (ATLA title sequence) | [S] Deep wide horse stance (~2 SW, knees ~110), torso upright and square, one arm thrown up and out to the upper left with the water band running along it, the other hand low at the hip on the opposite side. A diagonal line from high hand to low hand. | Spec calls this the Beginning Posture. It is **not**: the Beginning Posture figures are standing and narrow. The title pose is closer to a deep-stance arc (scroll fig 7 or Water Cloak). The wiki says Pakku's move is "the move on the top of the scroll", which only fixes it somewhere in figs 1-7. [I] |
| WA-2 | `water_Streaming_the_water.png` (Katara, "Waterbending" lesson) | [S] Standing, feet shoulder width, lead hand low and extended with a thin stream hugging the forearm, other hand open and out at the side, palm forward, face tense. | **Stream the Water** (L): the stream hugs the lead arm. Use for the hold. |
| WA-3 | `water_Pakku_waterbends.png` | [S] Both arms raised overhead (pitch ~-160, elbows ~60), feet apart (~1.5 SW), body upright, wave fanning behind him. | **Water Cloak** (ability 6, "both arms circle overhead and down") start pose; **Water Rings** overhead ring. |
| WA-4 | `water_Ice_claws.png` (Hama) | [S] Close-up: hand raised before the face, fingers splayed, ice formed on each fingertip. Body not shown. | **Ice Claws** (ability 5): confirms splayed fingers; the spec's "chamber at the hips" is not visible here. |
| WA-5 | `water_Katara_heals_her_hands.png` | [S] First-person view: both palms open and spread, slow circular strokes around them. | **Healing** (14): hands open, palms toward the target. |
| WA-6 | `water_Kya_dueling_Zaheer.png` | [S~] Low wide stance, one arm sweeping a large figure-eight ring of water around the body, the other tucked. | **Water Rings** (12): arms in horizontal circles, torso turning with them. |
| WA-7 | `water_Ming-Hua_s_multiple_arms.png` | [S] Standing rear view, tendrils spread behind and above, arms hidden. | **Water Cloak** octopus form: tendrils from the back. The arms need not move. |
| WA-8 | `water_Katara_fighting_Azula.png` | [S~] Low crouch facing left, a winged water arc spread behind her. | **Water Cloak** (Katara vs Azula in the spec). |
| WA-9 | `water_Draining_the_fire_lilies.png` | [S~] Figure at centre of a spiral drain of water. Pose unreadable. | **Plantbending** drain (15); no stance info. |

Also seen, not used: `water_Katara_and_Zuko_fight.png` shows Katara in a wide stance with a
palm pushed out and a water screen; not enough resolution to key. Not used.

---

## 2. FIRE

### 2.1 The Dancing Dragon (sunstone chamber statues)

Facts [wiki, "Sun Warriors' ancient city", "Dancing Dragon", transcript]: **twenty statues** on a
circular floor, each a step of the form. Two performers enter at the gap and walk **opposite ways**
round the ring, each taking the pose of the statue in front of them; each statue has a pressure
tile. They finish in mirrored statues "with their waists bent toward each other, arms toward each
other". The wiki trivia: the form "has a similar appearance to Northern Shaolin"; based on "low
kicks, high punches or hits, and double punches"; and "bears a striking resemblance to the
real-life Long Ying Mo Kui (Southern Dragon style)". The wiki names a "step 10" as the final move.
So 20 statues = 10 steps x 2 mirrored performers [I].

Source stills: `fire_Dancing_Dragon_statues.png` (overview, statues ~10 px, unreadable),
`fire_Dancing_Dragon_step_four.png`, `..._step_seven.png`, `..._step_10.png`,
`fire_Wan_learning_the_Dancing_Dragon.png`, `fire_Statues_glow.png` (this one is the Southern Air
Temple Avatar statues, not Sun Warrior; do not use).

#### DD-4 Step 4 (Aang) [S]
- Faces: screen right; body side-on to the camera, shoulders turned ~30 deg open toward it.
- Stance: very wide low side stance (feet ~2.5 SW), lead knee deeply bent (~110 deg), rear leg
  straight, weight ~60% front, hips low.
- Torso: upright, rotated about 30-40 deg toward the lead side.
- Arms: **both arms straight and horizontal, in one line, fists clenched**: lead arm forward
  (pitch -90, elbow ~5), rear arm back (the line through the shoulders, out ~90). Fists, not
  palms.
- Head: turned forward over the lead shoulder, eyes level.
- Beat: sustained, a held "dragon neck" line.

#### DD-7 Step 7 (Zuko) [S]
- Same wide low stance, faces screen right.
- Torso: upright, slightly turned.
- Arms: lead arm extended forward, a little below shoulder height, **open hand, palm up/flat**;
  rear arm out and a little **above** shoulder height (out ~110) with the hand open. Arms read as a
  shallow diagonal, rear hand higher.
- Head: forward.

#### DD-10 Step 10, the finale (both performers) [S]
- The two stand facing each other, ~1.5 body-lengths apart, in deep lunges toward each other
  (front knee ~100, rear leg straight), torsos leaning inward ~25 deg.
- Near arm (high) extended up and across so the two **fists meet above** (pitch ~-130, out ~30,
  elbow ~20) forming an arch; far arm extended forward low at hip height so the **lower fists**
  meet. Together they form a ring/arch.
- Needs two players; in single-player this is a solo pose with the arm line implying the arch.

#### DD-W Wan's version (`fire_Wan_learning_the_Dancing_Dragon.png`) [S]
- Same arm-spread form as DD-4 with open palms, a fireball leaving the lead hand. Wan faces right,
  stance lunging, torso upright. Useful because it shows **fire leaving the form's lead hand**.

#### What I could not get
Steps 1-3, 5-6, 8-9 (and statue-by-statue poses for the other 14 statues). The wiki has no
frame-grabs for them. I did not guess them. If the Dancing Dragon gate needs ten key poses, three
(4, 7, 10) are sourced; the other seven need frame-grabs from the episode.

Mapping: the **Dancing Dragon master gate** (fire spec section 2), as the gate sequence itself.
Not mappable to a normal ability phase. Candidates for borrowing [I]: DD-4/DD-7 arm lines for
the held beat of Fire Stream when you want a Sun Warrior look; DD-10 for any two-player co-op cue.

### 2.2 Other fire stills

| ID | Source | Read | Maps to |
|---|---|---|---|
| FA-1 | `fire_Zuko_s_enhanced_firebending.png` (file name: Zuko's enhanced firebending) | [S] Chest nearly square to the camera, **lead (right) arm shot straight at the viewer** at shoulder height, hand open at the end, rear (left) fist **raised and tucked at cheek height behind**, shoulders rotated ~35-45 deg into the strike, jaw set. | **Fire Fists** release (strike frame): see 2.3. |
| FA-2 | `fire_Zuko_firebending.png` | [S~] Deep lunge, torso upright, rear fist raised at head height, lead arm swung low and across with a big crescent of fire sweeping from low to high. | **Fire Whip** (6) big arc; **Fire Blade** (7) crescent. Rear fist guard again at the head. |
| FA-3 | `fire_Fire_stream.png` (Aang and Zuko, wiki caption "large streams of fire") | [S] Aang: **one-leg stance**, kicking leg raised (hip ~100, knee ~80, foot at waist-to-chest height, toes up), lead arm punched forward at shoulder height with the elbow slightly bent, rear fist near the shoulder; torso leaning back ~10. Stream leaving the fist and the foot. | **Fire Stream** (2): the wiki states streams come from "fingertips, fists, palms, or legs". The spec's Iroh posture is not shown here. **Leg Forms** (9) front-snap variant. |
| FA-4 | `fire_Agni_Kai_between_Zhao_and_Zuko.png` (Zhao, foreground) | [S~] Deep lunge, torso leaning in, **both hands forward** at waist-to-chest height, palms out, fingers curled; flames arcing from the hands. | **Fire Fists** charged release: the spec's "double-palm thrust" [spec text; this is the closest still]. |
| FA-5 | `fire_Jeong_Jeong_firebends.png`, `fire_Wave_of_fire.png` | [S~] Deep wide horse stance (~2 SW, knees ~120), **both arms raised overhead** (elbows bent ~60, hands near the head), a wall of fire erupting ahead. | **Flame Shield** (8) R "placed wall"; also a good **horse-stance charge** reference for Fire Fists charge-loop. |
| FA-6 | `fire_Jeong_Jeong_s_jet_propulsion.png` | [S] Body vertical, **arms straight overhead**, legs together trailing down, jets below. Seen from the front; he rises vertically. | **Jet Propulsion** (12), vertical wall-run/air-walk; the spec's "arms and legs angled back" describes the horizontal flight (Azula), not this. |
| FA-7 | `fire_Azula_generates_lightning.png` | [S] Deep side lunge (front knee ~110, rear leg straight), torso upright, **one arm raised straight up** with two fingers extended, the other arm swept low across the body: a single wide circle of arm and electricity. | **Lightning** (13): the spec's "slow circular arm motions with tension, two fingers extended, sweeping wide" matches. |
| FA-8 | `fire_Iroh_generates_lightning.png` | [S] Standing in a wide stance, torso upright, **lead arm raised in front at shoulder height with the glow at the hand**, other hand low at the hip with the second glow; lightning arcs between them. | **Lightning** (13) windup/charge (Iroh's slower version; spec's "redirection follows Iroh's path: in one arm, through the stomach, out the other"). |
| FA-9 | `fire_Lightning_redirection_path.png` (comic panel; wiki file `Lightning redirection path`) | [S~] Rear fist raised to the chin, **forearms crossed in front of the face**, two fingers extended on the other hand. | **Lightning** R redirection stance: the crossed forearms are a [S~] match for the spec's R input. Labelled comic; I did not identify which comic. |
| FA-10 | `fire_Fire_circle.png` (Sun Warriors) | [S] Low lunge, one arm **raised up** with palm out, the other **extended horizontally** the opposite way; a fire ring suspended between them. | **Blazing Ring** (5) R "Sun Warrior suspended burning circle": best match in the roster. |
| FA-11 | `fire_Spinning_flame_kick.png` | [S~] Figure low and horizontal, spinning on one hand/foot, a flame ring spinning with the sweep. | **Blazing Ring** L low spinning sweep. |
| FA-12 | `fire_Rangi_firebending_kick.png` (Rangi, comic art) | [S] High roundhouse, leg up at ~100 deg, fists clenched at chest/hip, torso leaning back, fire arc behind the leg. | **Leg Forms** (9) spiral flare/tornado kick. |
| FA-13 | `fire_Zuko_s_firebending_training.png` | [S] Airborne figure, body near horizontal, one leg stretched forward, lead fist forward, trailing flame arcs. | **Leg Forms** (9) airborne kick / **Flame Charge** (10) launch. |
| FA-14 | `open_Opening_Zuko_firebending.png` (Avatar Legends RPG title) | [S~] Deep crouch, both hands pressed forward and low, fire fanning both sides along the ground. | **Flame Charge** (10) launch crouch: the spec says "arms flung back", the still has arms forward. Only the crouch matches. |
| FA-15 | `open_Opening_Roku_firebending.png` (Korra title) | [S~] Low wide lunge, leaning forward, lead arm extended forward with fingers open, cape swept back. | **Fire Stream** (2) hold: lead palm extended; matches the spec's text. |
| FA-16 | `open_Opening_Azula_firebending.png` | [S~] Low crouch sliding forward, one arm raised, a ground-hugging sweep of fire. | **Blazing Ring** sweep; weak. |
| FA-17 | `fire_Iroh_s_fire_breath.png` (wiki file `Iroh's fire breath`) | [S] Face close-up, mouth wide, head driving forward. | **Fire Breathing** (11): head forward, no arm motion shown (face only). |

Not found for fire: Iroh's Fire Stream stance (the spec cites it; no still saved), any Fire Whip
body pose with elbow-level detail, Fire Blade, Flame Knives, Fireball Barrage.

### 2.3 Fire Fists: compare with the current animation

Looked at: `build_scripts/anim_preview/output/fire_fists_windup_release.png` (skeleton projection,
side and front) and `fire_fists_pose.py` / `fire_fists_release.json`.

**What is there now.** Right arm chambers at pitch +20 (windup keys 0 to +25 to +20, roll +5),
then in release goes +20, -75 (0.1 s), -90 with roll +90 (0.2 s strike), holds, back to +10.
Left arm sits at pitch +20, roll -5 for the entire release. Torso yaw -15 then +20 then 0.
Legs: +/-24 deg fore-aft split, 1 px body drop, straight legs and arms (no bends).
Charge loop: both arms at +20, legs spread in roll +/-24..26 (horse), drop -1.0..-1.2 px.

**Verdict: keep the structure; three small changes are worth making, none urgent.**

The overall shape matches the show: a rotation-driven straight punch to horizontal and a hip
chamber (FA-1, FA-3, FA-4 all show a horizontal-arm strike with shoulders turned). Nothing in the
stills says the clip is wrong.

1. **Stance depth.** Every strike still shows a low bow or horse stance (FA-1 and FA-4 deep
   lunge; Jeong Jeong and DD-4 horse stance ~2 SW). Ours is a 48 deg total straight-leg split with a
   1 px drop: reads tall. If bends stay out of scope, widen the split to about +/-32 deg and drop the
   body by about 12*(1-cos 32) = 1.8 px so the feet still touch the floor. For the charge loop,
   roll +/-26 to about +/-34 with a drop of about 2.0 px. Without knee bend this reads as an
   A-frame, so this is "less tall", not "deeper". [I]
2. **Off hand.** All stills (FA-1, FA-2, FA-3) show the rear fist **raised to cheek or shoulder
   height** as a guard, not hanging at the hip, and retracting as the strike lands. Ours is a
   fixed +20/-5 for 0.7 s, a dead arm. The spec says "off-hand chambered at the ribs", so the
   current choice is spec-faithful. The raised guard needs an elbow bend, which the rig lacks.
   Cheap rig-compatible improvement: counter-rotate the off arm with the strike (for example +20
   to +28 over 0.1-0.2 s, back to +20), so it pulls back as the right arm goes forward. [I]
3. **Torso range.** In FA-1 the shoulders are turned ~35-45 deg into the strike. Ours goes -15 to
   +20 at the strike, a 35 deg sweep. Raising the strike side to
   about +28 and the windup to about -20 would read closer. Note the shoulder-offset keys are
   derived from the torso yaw by formula and the drift test pins all of it; this change touches
   the Java constants, JSON and the Python mirror together. [I]

What the stills do **not** support changing: the straight-line fist path, the 0.2 s strike time,
the corkscrew (stills cannot show it), the snap-back. And "double-palm thrust" for the charged
release is only supported by FA-4 (Zhao), a [S~] still.

Fire spec reference text for Fire Fists says "bow stance, hip rotation drives a straight
corkscrew punch". The "straight corkscrew" and the Northern Shaolin basis are consistent with the
stills; the show does not distinguish bow from horse for punches.

### 2.4 Real-posture notes for fire [R]

- **Northern Shaolin (changquan) bow stance** (gong bu): feet ~3 foot-lengths apart on a line,
  front knee bent to ~90 over the toes, rear leg straight with the heel down, hips square, torso
  upright. Punch: from a fist chambered at the waist, palm up, elbow back; the punching arm drives
  forward and the fist rotates palm-down at the end; the other fist stays at the waist.
- **Horse stance** (ma bu): feet ~2 SW apart, toes forward, thighs near parallel to the floor
  (knee ~90-100 deg), back straight, fists at the hips.
- **Long Ying Mo Kui** (the wiki's named resemblance for the Dancing Dragon): a Southern dragon
  style, characterised by low, wide, fluid transitions and dragon-shaped hand forms. I have no
  image or description beyond the wiki's one sentence.

---

## 3. EARTH

There is no earthbending scroll in the show (section 0.1). The show's earth styles are:
**Hung Gar** (common) and **Praying Mantis** (Toph), per the wiki "Fighting style" section.
Everything below is a still or title-sequence pose.

### 3.1 Earth stills

| ID | Source | Read | Maps to |
|---|---|---|---|
| EA-1 | `earth_Haru_earthbending.png` | [S] Faces right, **bow stance**, lead knee bent ~100, rear leg extended, torso leaning forward ~10, **lead arm extended forward, open palm**, rock in front of the palm; rear arm drawn in near the chest. | **Earth Fists** (1) release. The spec says horse stance and square shoulders; the show's Haru uses a bow stance with an open palm. Both are defensible; the spec's is the Hung Gar version. |
| EA-2 | `earth_Compression.png` (Haru and Tyro) | [S] Both hands flank a coal boulder at ground level, palms facing inward, fingers up. Bodies not shown. | **Earth Fists** hold-L "compress": palms pressing in. Height of the hands is lower than the spec's chest height. |
| EA-3 | `earth_Aang_creates_earth_wall.png` | [S] Faces left, lunge, **right fist punched forward** to the boulder at chest height, rear hand open at the shoulder. | **Earth Wall** (3). Spec says a double Hung Gar bridge block with both forearms; the show uses a single punch-push. |
| EA-4 | `earth_Toph_s_fighting_stance.png` (Toph, from above) | [S] Staggered feet (~1 SW), knees soft, torso turned ~45 deg sideways to the opponent, lead forearm vertical in front of the chest with the open palm facing out, rear forearm vertical in front of the belly; compact, weight ~60% rear. **Praying Mantis guard.** | **Slab Shackles** (6) (spec cites "praying-mantis trap gesture"); also a Toph-style ready stance. |
| EA-5 | `open_Opening_unknown_earthbending.png` (ATLA title, unnamed earthbender; wiki says concept design for Toph) | [S~] On one leg with the other lifted behind, one arm up, a boulder above, debris spraying from the ground below. | **Earthquake Stomp** (5) windup (one leg up); **Rock Column** (2). Silhouette only. |
| EA-6 | `open_Opening_Kyoshi_earthbending.png` (Korra title) | [S] Wide deep stance (~2.5 SW, front knee ~100), torso upright, **one fist straight up overhead** (pitch ~-170), the other fist low at the hip, a slab rising in front. | **Rock Column** (2): spec says "rising uppercut from the floor, chest opening"; this is a close match. |
| EA-7 | `earth_Toph_slides.png` | [S] Crouched forward lean, lead knee bent, rear leg back, one arm forward, one arm back; body low riding the slab. | **Earth Wave** (8): spec's "surfer's stance" with the trailing arm; the still shows a forward lean rather than trunk rotation. |
| EA-8 | `earth_Toph_teaches_Aang.png` | [S] Aang in a wide squat holding a rock between his legs, thighs near horizontal, knees out. | Horse-stance reference for **Earthquake Stomp**/**Earth Armor** meteor landing (deep horse stance). |
| EA-9 | `earth_Earthbending.png` (wiki lead image; I did not identify the figure) | [S] Wide horse stance, feet ~2.5 SW, **both fists raised in a V overhead**, two rock spikes erupting either side. | **Earth Armor** (15) meteor-fall landing or **Earth Fists** charge release; a "both arms up" read. |
| EA-10 | `earth_Ghazan_bringing_down_the_Inner_Wall.png` | [S] **Kneeling**, both hands pressed to the ground, lava glowing through the wall. | **Lavabending** (14) moat: spec says "kneeling pose with both hands pushed into the earth"; this still is Ghazan doing exactly that. |
| EA-11 | `earth_Toph_s_vision.png` | [S] Close-up of a bare foot flat on stone, vibration lines. | **Seismic Sense** (12): bare foot flat, consistent with the spec. The spec's "arms hanging" is not shown. |
| EA-12 | `earth_Aang_carries_a_rock.png`, `earth_Rock_armor_training.png`, `earth_Earthbending_lesson.png` | [S~] Training stills with groups in lunges or carrying; too small to read stance details. | None. Context only. |

### 3.2 Real-posture notes for earth [R]

- **Hung Gar horse stance (si ping ma)**: feet ~2 SW apart, toes forward, knees pushed out over
  the toes to ~90-100 deg, back vertical, hips low; fists at the hips with palms up. "Bridge
  hands" (kiu sau): forearms rotated so the back of the wrist faces forward, elbows tucked.
- **Tiger claw**: fingers hooked into a claw, wrist bent, used for gripping/raking; the earth
  gauntlet's "tiger-claw grab" in the spec is a real Hung Gar hand.
- **Praying Mantis**: the lead hand a **hook** (fingertips pinched to the thumb, wrist bent
  down), the rear hand near the lead elbow; weight on the rear leg, stance narrow and quick, torso
  turned. This is what EA-4 is.

---

## 4. AIR

There is no airbending scroll in ATLA (section 0.1). The wiki lists *Scroll of Freedom*
("ink drawings of airbending techniques") only for the mobile game *Avatar: Generations*; I got no
image of it. The Air Nomad basis is **Baguazhang** ("circle walking", with a little Xingyiquan);
the wiki also says Korra practises on a Baguazhang platform on Air Temple Island.

### 4.1 Air stills

| ID | Source | Read | Maps to |
|---|---|---|---|
| AA-1 | `open_Opening_Aang_airbending.png` (Korra title) | [S] Standing on one leg, **rear leg lifted horizontal behind**, torso pitched forward ~60, **one arm punched forward** at shoulder height. A long horizontal line from rear foot to fist. | **Air Blast** (1): alternating straight punches off a turning waist; the long-line extension is a good "release" key. |
| AA-2 | `open_Opening_Zaheer_airbending.png` | [S~] Standing on one leg, other leg raised high **to the side/rear** (hip ~100), torso leaning away. | **Tornado** (13) ranged: the spec's "horizontal roundhouse thrown from a jump"; or **Air Blast** R air kick. |
| AA-3 | `open_Opening_unknown_airbending.png` (ATLA title, unnamed Air Nomad) | [S~] Upright, feet planted, a horizontal disc of air around the chest, one arm sweeping. | **Air Shield** (3); **Air Spout** (12) spiral. |
| AA-4 | `air_Air_jets.png` ("Aang performing two air blasts") | [S] Deep forward lunge, **lead arm up and forward in front of the face with the open hand**, rear arm swept back; torso leaning ~20 forward; both palms flat. | **Air Blast** (1) hold, "single heavy pulse". |
| AA-5 | `air_Air_swipe.png` | [S] Low lunge to the floor, **arms extended horizontally along the staff**, body near ground, crescent sweeping horizontal. | **Air Swipe** (4): spec says the arc starts low-outside; the still is the low-outside start, the finish (high-across) is not shown. |
| AA-6 | `air_Airbending_funnel.png` | [S] Torso turned, lead hand extended forward at chest height, the other hand drawn back near the hip, a wide funnel of air around him. | **Directed Funnel** (9): one hand at each end of the spiral, a good match. |
| AA-7 | `air_Aang_inhales.png` | [S] Rear view, **both arms raised with hands near the head**, elbows wide, standing feet together, air spirals either side. | **Breath of Wind** (8): the spec says "zero arm motion". The show's inhale raises the arms. That is a conflict; the spec keeps the zero-arm rule so the ability works while bound [spec text]. |
| AA-8 | `air_Roku_uses_airspout.png` | [S~] Upright, a tight vertical spiral under him, arms hidden. | **Air Spout** (12). Arms not readable. |
| AA-9 | `air_Zaheer_flying.png` | [S] **Hovering**, feet together and slightly bent (knees ~25), arms **out and slightly down** (out ~35-45, elbows ~30, palms down), torso upright. | **Air Spout** (12) hover idle or **Wind Run** air-walk. The spec does not cover flight [spec gap]. |
| AA-10 | `air_Floating_in_air_sphere.png` | [S~] Aang seated, cross-legged, inside a sphere. | **Spiritual Projection** (16) seated posture; hands unreadable. |
| AA-11 | `air_Meditation_practice.png` (Tenzin and children) | [S] Seated cross-legged, upright, hands in the lap or on the knees. | **Spiritual Projection** (16). |
| AA-12 | `air_Jinora_demonstrates.png` | [S] Close-up of feet pivoting through a turn at the "airbending gates", lead foot turned in. Body not shown. | **Concussive Wake** circle-walk footwork [I]. |
| AA-13 | `air_Hide_and_Aang.png` | [S~] Aang matching the attacker's movement; wiki says it shows the Baguazhang "mirror the opponent from behind" tactic. | **Air Shield** side-step evasion [I]. |

Not found for air: any still for Air Ball, Air Pull, Air Bomb, Aircupressure, Air Scooter,
Air Blades, or the Air Shield cocoon.

### 4.2 Real-posture notes for air [R]

**Baguazhang circle walking** (the ground for Concussive Wake and Air Shield): walk a circle with
the torso turned ~45-90 deg to face the centre; knees bent ~20-30 deg; "mud-walking" step: the
foot slides flat just above the ground, heel leads, weight stays low and level; the **lead arm
extended forward at shoulder-to-eye height, palm facing forward and slightly up**, the rear hand
near the lead elbow or under it, palm down; the head turned to look over the lead hand toward
the circle's centre. Palm changes (the "eight palms") turn this posture around by twisting the
spine and swapping arms, one continuous coil.

---

## 5. Ability map by element (only abilities in the specs)

Windup = prepare; release = the pose that launches it; recover = return to neutral. "-" = nothing
sourced; I have not invented one.

### 5.1 Water

| # | Ability | Windup | Release | Recover | Strength |
|---|---|---|---|---|---|
| 1 | Stream the Water | WS-1 fig 1-3 | WS-1 fig 3 hold | WS-1 fig 4 | good |
| 2 | Water Bullet | WS-8 fig 21 | WS-8 fig 22 | - | **strongest** (matches spec) |
| 3 | Water Whip | WS-6 fig 17 | WS-6 fig 18 (and the Aang whip still in WS-6) | WS-6 fig 16 | **strongest** |
| 3s | Water kick (shift) | WS-3 fig 8 | WS-3 fig 9 | WS-3 fig 10 | good, better than spec's cite |
| 4 | Water Shield | WS-2 fig 5 | WS-2 fig 6-7 | - | good |
| 5 | Ice Claws | - | WA-4 (hand only) | - | weak |
| 6 | Water Cloak | WA-3 (arms overhead) | WA-7/WA-8 | - | partial |
| 7 | Ice Spear | WS-3 fig 8 | WS-3 fig 9 | WS-3 fig 10 | **strongest** |
| 8 | Ice Prison | WS-5 low sweep | WS-5 push | - | good |
| 9 | Ice Sled | WS-4 fig 11 | WS-4 skim | - | good |
| 10 | Ice Breath | none sourced | - | - | no image |
| 11 | Water Spout | none sourced | - | - | no image |
| 12 | Water Rings | WA-3 | WA-6 | - | partial |
| 13 | Phase Change | WS-2 -> WS-4 -> WS-5 | (per spec) | - | spec order is consistent with the scroll |
| 14 | Healing | WA-5 | - | - | partial |
| 15, 16 | Plantbending, Bloodbending | none | - | - | no image |

Press (WS-7) is cited by no ability. Beginning Posture is the natural neutral/ready pose for all
water.

### 5.2 Fire

| # | Ability | Windup | Release | Recover | Strength |
|---|---|---|---|---|---|
| 1 | Fire Fists | FA-1 chamber | FA-1 strike | FA-3 | good; see 2.3 |
| 1c | Fire Fists charged | FA-5 horse stance | FA-4 double-hand | - | partial |
| 2 | Fire Stream | FA-15 | FA-15 / DD-4/7 arm line, FA-3 (leg) | - | partial |
| 5 | Blazing Ring | FA-11 | FA-11; R: FA-10 | - | good |
| 6 | Fire Whip | FA-2 | FA-2 | - | partial |
| 7 | Fire Blade | FA-2 | FA-2 | - | weak |
| 8 | Flame Shield | FA-5 | FA-5 | - | partial |
| 9 | Leg Forms | FA-3, FA-13 | FA-12, FA-13 | - | partial |
| 10 | Flame Charge | FA-14 | - | - | weak |
| 11 | Fire Breathing | FA-17 | FA-17 | - | head only |
| 12 | Jet Propulsion | FA-6 | - | - | partial |
| 13 | Lightning | FA-8 charge | FA-7 | FA-9 for R | good |
| 3, 4 | Fireball Barrage, Flame Knives | none | - | - | no image |
| gate | Dancing Dragon | DD-4, DD-7, DD-10 | - | - | steps 4, 7, 10 only |

### 5.3 Earth

| # | Ability | Windup | Release | Strength |
|---|---|---|---|---|
| 1 | Earth Fists | EA-2 | EA-1 | partial |
| 2 | Rock Column | EA-6 | EA-6 | good |
| 3 | Earth Wall | EA-3 | EA-3 | partial (differs from spec) |
| 5 | Earthquake Stomp | EA-5 | EA-5 | weak |
| 6 | Slab Shackles | EA-4 | - | weak |
| 8 | Earth Wave | EA-7 | - | partial |
| 12 | Seismic Sense | EA-11 | - | weak |
| 14 | Lavabending | EA-10 | EA-10 | good |
| 15 | Earth Armor | EA-9 or EA-8 | - | weak |
| 4, 7, 9, 10, 11, 13 | Gauntlet, Mire, Rock Gloves, Dust Cloud, Sand Spout, Metalbending | none | - | no image |

### 5.4 Air

| # | Ability | Windup | Release | Strength |
|---|---|---|---|---|
| 1 | Air Blast | AA-4 | AA-1 | good |
| 3 | Air Shield | AA-3 / AA-13 | - | weak |
| 4 | Air Swipe | AA-5 | - | partial |
| 8 | Breath of Wind | AA-7 (conflicts with spec) | - | conflict |
| 9 | Directed Funnel | AA-6 | AA-6 | good |
| 12 | Air Spout | AA-8, AA-9 | - | partial |
| 13 | Tornado | AA-2 | AA-2 | weak |
| 15 | Concussive Wake | AA-12 / Bagua walk | - | weak |
| 16 | Spiritual Projection | AA-10, AA-11 | - | good |
| 2, 5, 6, 7, 10, 11, 14 | Air Ball, Pull, Wind Run, Air Bomb, Aircupressure, Scooter, Blades | none | - | no image |

---

## 6. Spec discrepancies found while reading the images

1. Water spec WS-2: "70% weight on the rear leg" is the setup; the finished Ward-off is front-weighted.
2. Water spec attributes Pakku's opening pose to the Beginning Posture; the title-card still is a
   deep-stance arc, closer to a later scroll figure. (Wiki says only "the move on top of the
   scroll".)
3. Earth spec Earth Fists: horse stance, square shoulders. The show's Haru uses a bow stance with an
   open palm. Hung Gar basis is correct for the spec's choice; the screen shows something else.
4. Earth spec Earth Wall: "double iron bridge". The show shows a single punch/push.
5. Air spec Breath of Wind: "zero arm motion". The show's Aang inhale lifts both arms. The spec's
   rule is a design decision, not a canon description.
6. Fire spec: "twenty statues each showing one step". The wiki says twenty statues, step 10 is the
   final move, so 10 steps x 2 mirrored performers [I].
7. Fire spec Jet Propulsion "angled back": Jeong Jeong's jet is a vertical rise, arms overhead.

## 7. Gaps

- **Scroll resolution.** The only scroll image available is a 333x250 episode screenshot. I could
  not find a higher-resolution scan anywhere (wiki, Neoseeker, DeviantArt recreations were not
  usable). Joint angles for figures 1-22 are inferred; hand shape, elbow angle and head turn are
  not readable. The 2010 film's scroll image is a different design and not used.
- **Dancing Dragon.** Only steps 4, 7, 10 (and Wan) as images. Seven steps unsourced; the
  statue overview image is unreadable. Frame-grabs from "The Firebending Masters" would close this.
- **No earth or air scroll exists in the show.** Section 3 and 4 use title-sequence and episode
  stills; they carry less authority. The brief's "airbending scroll in the Northern Air Temple"
  does not appear in the wiki entries I read, and I could not find it. The *Avatar: Generations*
  scrolls (Freedom, War, Unity), the *Lost Scrolls* books and the *Earth Kingdom Royal Library*
  scroll mentioned on the wiki were not examined; no images were obtained.
- **Legend of Korra / comics.** No scroll that clearly illustrates stances was found. The only
  comic panel used is the lightning-redirection panel (FA-9) and a Rangi kick panel (FA-12).
- **Real-posture descriptions.** The web pages I could read gave names, not limb positions; the
  better ones were blocked. All [R] limb descriptions are general knowledge. One real photo
  (Yang Chengfu Single Whip) was opened. No Hung Gar, Praying Mantis, Baguazhang, Northern
  Shaolin or Long Ying Mo Kui images were obtained (Wikimedia Commons search returned nothing
  usable).
- **Elbow, knee and head.** Almost every still is too small for a reliable elbow or knee angle;
  numbers are estimates. And the rig has no elbow bend today (section 0.3).
- **Motion.** Stills give poses, not timing or arcs.
- **Abilities with no image at all:** Ice Breath, Water Spout, Plantbending, Bloodbending,
  Fireball Barrage, Flame Knives, Earth Gauntlet, Mire, Rock Gloves, Dust Cloud, Sand Spout,
  Metalbending, Air Ball, Air Pull, Wind Run, Air Bomb, Aircupressure, Air Scooter, Air Blades.

---

## 8. Sources

Wiki pages (https://avatar.fandom.com/wiki/...): `Waterbending_scroll`, `The_Waterbending_Scroll`,
`Waterbending`, `Firebending`, `Dancing_Dragon`, `Sun_Warriors'_ancient_city`,
`Transcript:The_Firebending_Masters`, `Earthbending`, `Airbending`, `Opening_sequence`,
`Writing_and_literature_in_the_World_of_Avatar`, `Arts_in_the_World_of_Avatar`.
Also: Chinese in Avatar blog (translation of the scroll text,
https://www.tumblr.com/chineseinavatar/27916121717/avatar-the-last-airbender-book-1-water);
Avatar Fighting Forms blog
(https://www.tumblr.com/avatarfightingforms/44535441229/the-waterbending-scroll-is-a-document-used-by-the);
Wikipedia 24-form tai chi (movement names; no limb detail), Single whip (hook-and-palm
asymmetry; photo file), Baguazhang (circle walking), Hung Gar (horse stance, bridge hand, tiger
claw);
Wikimedia Commons, `File:Yang-single (restoration).jpg` (public domain).

Local copies (git-ignored) under `.superpowers/reference/scrolls/` and their source URLs:

- `fire_Dancing_Dragon_statues.png` - https://static.wikia.nocookie.net/avatar/images/0/0d/Dancing_Dragon_statues.png
- `fire_Dancing_Dragon_step_four.png` - https://static.wikia.nocookie.net/avatar/images/d/dc/Dancing_Dragon_step_four.png
- `fire_Dancing_Dragon_step_seven.png` - https://static.wikia.nocookie.net/avatar/images/f/fd/Dancing_Dragon_step_seven.png
- `fire_Dancing_Dragon_step_10.png` - https://static.wikia.nocookie.net/avatar/images/e/ee/Dancing_Dragon_step_10.png
- `fire_Wan_learning_the_Dancing_Dragon.png` - https://static.wikia.nocookie.net/avatar/images/7/74/Wan_learning_the_Dancing_Dragon.png
- `fire_Origin_of_firebending_mural.png` - https://static.wikia.nocookie.net/avatar/images/8/80/Origin_of_firebending_mural.png
- `fire_Zuko_s_firebending_training.png` - https://static.wikia.nocookie.net/avatar/images/0/09/Zuko%27s_firebending_training.png
- `fire_Aang_firebends_at_the_Sun_Warriors__city.png` - https://static.wikia.nocookie.net/avatar/images/6/6c/Aang_firebends_at_the_Sun_Warriors%27_city.png
- `fire_Dragons_firebending.png` - https://static.wikia.nocookie.net/avatar/images/1/13/Dragons_firebending.png
- `fire_Statues_glow.png` - https://static.wikia.nocookie.net/avatar/images/5/59/Statues_glow.png
- `water_Waterbending_scroll.png` - https://static.wikia.nocookie.net/avatar/images/3/3b/Waterbending_scroll.png
- `water_Film_-_Waterbending_scroll.png` - https://static.wikia.nocookie.net/avatar/images/8/86/Film_-_Waterbending_scroll.png
- `water_Water_whip.png` - https://static.wikia.nocookie.net/avatar/images/e/e2/Water_whip.png
- `water_Katara_practises_the_water_whip.png` - https://static.wikia.nocookie.net/avatar/images/5/5e/Katara_practises_the_water_whip.png
- `water_Pakku_waterbends.png` - https://static.wikia.nocookie.net/avatar/images/d/da/Pakku_waterbends.png
- `water_Streaming_the_water.png` - https://static.wikia.nocookie.net/avatar/images/3/3f/Streaming_the_water.png
- `real_Yang_single_whip.jpg` - https://commons.wikimedia.org/wiki/File:Yang-single_(restoration).jpg (public domain, Yang Chengfu c.1930)
- `fire_Fire_stream.png` - https://static.wikia.nocookie.net/avatar/images/b/bc/Fire_stream.png
- `fire_Fire_circle.png` - https://static.wikia.nocookie.net/avatar/images/e/e7/Fire_circle.png
- `fire_Heat_redirection.png` - https://static.wikia.nocookie.net/avatar/images/7/7e/Heat_redirection.png
- `fire_Iroh_generates_lightning.png` - https://static.wikia.nocookie.net/avatar/images/7/7d/Iroh_generates_lightning.png
- `fire_Zuko_blocks_Azula_s_fire.png` - https://static.wikia.nocookie.net/avatar/images/4/4d/Zuko_blocks_Azula%27s_fire.png
- `fire_Zuko_firebending.png` - https://static.wikia.nocookie.net/avatar/images/0/03/Zuko_firebending.png
- `fire_Azula_s_blue_fire_jets.png` - https://static.wikia.nocookie.net/avatar/images/e/ea/Azula%27s_blue_fire_jets.png
- `fire_Zuko_augmenting_fire.png` - https://static.wikia.nocookie.net/avatar/images/4/4b/Zuko_augmenting_fire.png
- `fire_Fire_shield.png` - https://static.wikia.nocookie.net/avatar/images/7/76/Fire_shield.png
- `fire_Jeong_Jeong_firebends.png` - https://static.wikia.nocookie.net/avatar/images/c/cc/Jeong_Jeong_firebends.png
- `fire_Jeong_Jeong_s_jet_propulsion.png` - https://static.wikia.nocookie.net/avatar/images/2/27/Jeong_Jeong%27s_jet_propulsion.png
- `fire_Iroh_s_fire_breath.png` - https://static.wikia.nocookie.net/avatar/images/5/54/Iroh%27s_fire_breath.png
- `fire_Spinning_flame_kick.png` - https://static.wikia.nocookie.net/avatar/images/0/0c/Spinning_flame_kick.png
- `fire_Rangi_firebending_kick.png` - https://static.wikia.nocookie.net/avatar/images/f/fe/Rangi_firebending_kick.png
- `fire_Avatar_State_fire_whips.png` - https://static.wikia.nocookie.net/avatar/images/0/02/Avatar_State_fire_whips.png
- `fire_Azula_generates_lightning.png` - https://static.wikia.nocookie.net/avatar/images/f/fa/Azula_generates_lightning.png
- `fire_Zuko_absorbs_lightning.png` - https://static.wikia.nocookie.net/avatar/images/3/35/Zuko_absorbs_lightning.png
- `fire_Lightning_redirection_path.png` - https://static.wikia.nocookie.net/avatar/images/0/00/Lightning_redirection_path.png
- `fire_Zuko_s_enhanced_firebending.png` - https://static.wikia.nocookie.net/avatar/images/8/82/Zuko%27s_enhanced_firebending.png
- `fire_Agni_Kai_between_Zhao_and_Zuko.png` - https://static.wikia.nocookie.net/avatar/images/8/84/Agni_Kai_between_Zhao_and_Zuko.png
- `fire_Katara_and_Zuko_fight.png` - https://static.wikia.nocookie.net/avatar/images/5/5b/Katara_and_Zuko_fight.png
- `fire_Zuko_blocking_a_fire_attack.png` - https://static.wikia.nocookie.net/avatar/images/6/64/Zuko_blocking_a_fire_attack.png
- `fire_Aang_redirecting_lightning_pencil_test.png` - https://static.wikia.nocookie.net/avatar/images/0/08/Aang_redirecting_lightning_pencil_test.png
- `fire_Wave_of_fire.png` - https://static.wikia.nocookie.net/avatar/images/f/f5/Wave_of_fire.png
- `open_Opening_Pakku_waterbending.png` - https://static.wikia.nocookie.net/avatar/images/4/43/Opening_Pakku_waterbending.png
- `open_Opening_Katara_waterbending.png` - https://static.wikia.nocookie.net/avatar/images/4/47/Opening_Katara_waterbending.png
- `open_Opening_Roku_firebending.png` - https://static.wikia.nocookie.net/avatar/images/a/ac/Opening_Roku_firebending.png
- `open_Opening_Zuko_firebending.png` - https://static.wikia.nocookie.net/avatar/images/5/57/Opening_Zuko_firebending.png
- `open_Opening_Azula_firebending.png` - https://static.wikia.nocookie.net/avatar/images/d/d5/Opening_Azula_firebending.png
- `open_Opening_Aang_airbending.png` - https://static.wikia.nocookie.net/avatar/images/6/60/Opening_Aang_airbending.png
- `open_Opening_unknown_airbending.png` - https://static.wikia.nocookie.net/avatar/images/d/de/Opening_unknown_airbending.png
- `open_Opening_unknown_earthbending.png` - https://static.wikia.nocookie.net/avatar/images/e/e8/Opening_unknown_earthbending.png
- `open_Opening_Kyoshi_earthbending.png` - https://static.wikia.nocookie.net/avatar/images/a/a8/Opening_Kyoshi_earthbending.png
- `open_Opening_Bolin_earthbending.png` - https://static.wikia.nocookie.net/avatar/images/e/e0/Opening_Bolin_earthbending.png
- `open_Opening_Zaheer_airbending.png` - https://static.wikia.nocookie.net/avatar/images/f/fd/Opening_Zaheer_airbending.png
- `open_Opening_Korra_waterbending.png` - https://static.wikia.nocookie.net/avatar/images/3/36/Opening_Korra_waterbending.png
- `open_Pilot_opening_unknown_waterbending.png` - https://static.wikia.nocookie.net/avatar/images/7/7e/Pilot_opening_unknown_waterbending.png
- `open_Pilot_opening_unknown_earthbending.png` - https://static.wikia.nocookie.net/avatar/images/0/02/Pilot_opening_unknown_earthbending.png
- `open_Pilot_opening_unknown_firebending.png` - https://static.wikia.nocookie.net/avatar/images/a/a4/Pilot_opening_unknown_firebending.png
- `open_Pilot_opening_Aang_airbending.png` - https://static.wikia.nocookie.net/avatar/images/2/26/Pilot_opening_Aang_airbending.png
- `open_Movie_opening_Toph_earthbending.png` - https://static.wikia.nocookie.net/avatar/images/b/bd/Movie_opening_Toph_earthbending.png
- `earth_Toph_s_fighting_stance.png` - https://static.wikia.nocookie.net/avatar/images/0/05/Toph%27s_fighting_stance.png
- `earth_Haru_earthbending.png` - https://static.wikia.nocookie.net/avatar/images/4/49/Haru_earthbending.png
- `earth_Compression.png` - https://static.wikia.nocookie.net/avatar/images/a/a7/Compression.png
- `earth_Aang_creates_earth_wall.png` - https://static.wikia.nocookie.net/avatar/images/3/3b/Aang_creates_earth_wall.png
- `earth_Earthbending_lesson.png` - https://static.wikia.nocookie.net/avatar/images/7/79/Earthbending_lesson.png
- `earth_Rock_armor_training.png` - https://static.wikia.nocookie.net/avatar/images/5/52/Rock_armor_training.png
- `earth_Toph_teaches_Aang.png` - https://static.wikia.nocookie.net/avatar/images/5/54/Toph_teaches_Aang.png
- `earth_Roku_s_earthbending_training.png` - https://static.wikia.nocookie.net/avatar/images/2/2d/Roku%27s_earthbending_training.png
- `earth_Aang_carries_a_rock.png` - https://static.wikia.nocookie.net/avatar/images/d/df/Aang_carries_a_rock.png
- `earth_Toph_slides.png` - https://static.wikia.nocookie.net/avatar/images/0/0c/Toph_slides.png
- `earth_Aang_s_crystal_armor.png` - https://static.wikia.nocookie.net/avatar/images/5/50/Aang%27s_crystal_armor.png
- `earth_Canyon_guide_earthbends.png` - https://static.wikia.nocookie.net/avatar/images/1/1d/Canyon_guide_earthbends.png
- `earth_Earthbending.png` - https://static.wikia.nocookie.net/avatar/images/8/8f/Earthbending.png
- `earth_Ghazan_bringing_down_the_Inner_Wall.png` - https://static.wikia.nocookie.net/avatar/images/d/d9/Ghazan_bringing_down_the_Inner_Wall.png
- `earth_Toph_s_vision.png` - https://static.wikia.nocookie.net/avatar/images/c/c6/Toph%27s_vision.png
- `air_Air_swipe.png` - https://static.wikia.nocookie.net/avatar/images/7/78/Air_swipe.png
- `air_Airbending_funnel.png` - https://static.wikia.nocookie.net/avatar/images/6/6d/Airbending_funnel.png
- `air_Aang_inhales.png` - https://static.wikia.nocookie.net/avatar/images/3/37/Aang_inhales.png
- `air_Air_jets.png` - https://static.wikia.nocookie.net/avatar/images/7/74/Air_jets.png
- `air_Roku_uses_airspout.png` - https://static.wikia.nocookie.net/avatar/images/7/78/Roku_uses_airspout.png
- `air_Jinora_demonstrates.png` - https://static.wikia.nocookie.net/avatar/images/7/76/Jinora_demonstrates.png
- `air_Meditation_practice.png` - https://static.wikia.nocookie.net/avatar/images/0/06/Meditation_practice.png
- `air_Floating_in_air_sphere.png` - https://static.wikia.nocookie.net/avatar/images/1/14/Floating_in_air_sphere.png
- `air_Zaheer_flying.png` - https://static.wikia.nocookie.net/avatar/images/f/fe/Zaheer_flying.png
- `air_Stretched_out_fan.png` - https://static.wikia.nocookie.net/avatar/images/2/27/Stretched_out_fan.png
- `air_A_leaf_in_the_wind.png` - https://static.wikia.nocookie.net/avatar/images/0/02/A_leaf_in_the_wind.png
- `air_Hide_and_Aang.png` - https://static.wikia.nocookie.net/avatar/images/f/fb/Hide_and_Aang.png
- `water_Ice_claws.png` - https://static.wikia.nocookie.net/avatar/images/9/94/Ice_claws.png
- `water_Katara_creating_an_ice_sled.png` - https://static.wikia.nocookie.net/avatar/images/f/f1/Katara_creating_an_ice_sled.png
- `water_Spinning_the_serpent.png` - https://static.wikia.nocookie.net/avatar/images/d/d6/Spinning_the_serpent.png
- `water_Water_spout.png` - https://static.wikia.nocookie.net/avatar/images/3/39/Water_spout.png
- `water_Katara_heals_her_hands.png` - https://static.wikia.nocookie.net/avatar/images/a/a5/Katara_heals_her_hands.png
- `water_Kya_dueling_Zaheer.png` - https://static.wikia.nocookie.net/avatar/images/d/d1/Kya_dueling_Zaheer.png
- `water_Ming-Hua_s_multiple_arms.png` - https://static.wikia.nocookie.net/avatar/images/c/cc/Ming-Hua%27s_multiple_arms.png
- `water_Katara_fighting_Azula.png` - https://static.wikia.nocookie.net/avatar/images/3/31/Katara_fighting_Azula.png
- `water_Katara_and_Zuko_fight.png` - https://static.wikia.nocookie.net/avatar/images/5/5b/Katara_and_Zuko_fight.png
- `water_Draining_the_fire_lilies.png` - https://static.wikia.nocookie.net/avatar/images/3/35/Draining_the_fire_lilies.png
- `water_Katara_freezes_Azula.png` - https://static.wikia.nocookie.net/avatar/images/0/03/Katara_freezes_Azula.png
- `water_Katara_stops_her_attack.png` - https://static.wikia.nocookie.net/avatar/images/1/16/Katara_stops_her_attack.png
- `water_Kuruk_waterbending.png` - https://static.wikia.nocookie.net/avatar/images/4/4a/Kuruk_waterbending.png

All fandom.wikia images are episode screenshots or comic panels owned by their rights holders; used here as private reference only.
