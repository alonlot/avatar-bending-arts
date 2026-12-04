# Fight feel: AIR, multi-element and the AVATAR

Scope: Aang's fights (air, evasion, counters), group fights, and the Avatar State. 8 fight sequences, 36 beats.

Method. Every file is 640x360 at 23.976 fps. The show animates "on twos" for most motion (a new drawing every 2 frames, about 12 drawings/s), so I measured at **12 fps** (1 frame = 0.083 s = 1.67 ticks) and used **24 fps** (1 frame = 0.042 s = 0.83 ticks) for the two fastest beats. Ticks = seconds x 20. Times are absolute file times (m:ss.ss). Sheets are in `scratchpad/ref/feel/air_avatar/` (`d01_*` to `d28_*` dense, `ov_*` overview, `colour_frames_grid.jpg` plus `frames/c_*.png` for colour samples). Hex values come from median-cut quantising of crops of single frames. Where the effect is semi-transparent, the sample is mixed with the background, and I say so. "Body height" (bh) means the fighter's own height. In Minecraft 1 bh is about 1.8 blocks. Anything marked **(guess)** is an estimate, not a measurement.

Note on part13_1. This copy of "Sozin's Comet" holds only the **Avatar State half** of Aang vs Ozai (6:19-8:12). The fight before the Avatar State is not in the file.

---

## 1. Beats

### Fight A. Aang vs Zuko in the ship's hold (part1_1 2:50-3:02, 12 fps; sheets d01, d02)
| # | time | what happens | measured |
|---|---|---|---|
| A1 | 2:50.67-2:52.17 | Zuko throws three curved flame arcs. Aang runs and leaps along the upper wall across the room. | Shots at 2:50.83, 2:51.33 and 2:51.92: gaps of 0.50 s and 0.58 s (**10, 12 ticks**). Each arc lives 0.33-0.5 s (7-10 t). Aang crosses the room in 1.25 s and stays about **0.25 s (5 t) ahead** of each flame. The flames hit the wall where he just was. |
| A2 | 2:53.50-2:54.33 | Aang lands crouched beside Zuko. Zuko answers with a low spinning fire sweep along the floor, and Aang jumps out of the frame upward. | Reaction 0.17 s (**3 t**). The flame sheet hugs the floor for 0.67 s (13 t) and is 1 bh tall. |
| A3 | 2:54.42-2:55.92 | Aang hangs spread-eagled upside down on the ceiling. A fireball fills the frame, and he drops away. | Hang 0.92 s (**18 t**). The fireball fills the screen for 2 frames (0.17 s). |
| A4 | 2:57.67-2:58.33 | Utility counter: Aang flings a blanket over Zuko's head and wraps him. | Throw 0.67 s (13 t). Zuko stays blinded for 2.9 s, and Aang uses the time to **escape, not to attack**. |
| A5 | 3:01.33-3:02.17 | Zuko burns free with a radial flame burst from his body. | Glow starts on the body, and the burst reaches the frame edge in 0.17 s (**3 t**). Residual flames are gone by 3:02.17 (**16 t total**). |

### Fight B. Aang vs Zuko at the abbey (part2_2 10:32-10:40.8, then part3_2 0:00-1:04)
| # | time | what happens | measured |
|---|---|---|---|
| B1 | p2_2 10:32.42-10:34.08 (12 fps) | Zuko on the roof draws his arm back, then sends up a fire column and fire whip. The camera is hit by **full-frame fire**. | Windup and hold 0.9 s (**18 t**). Strike at 10:33.42. The screen is a flat yellow-orange fill for 4 frames (0.33 s, **7 t**). |
| B2 | 10:34.42-10:36.00 | **Air-assisted leap** from the roof to the top of the tower. | Airborne **1.6 s (32 t)**, arms and legs spread, robe fluttering. Rise above take-off about 3-4 bh **(guess, no common scale)**. |
| B3 | 10:36.67-10:37.92 | Zuko leaps with a fire kick, fire arcs up at Aang in the air, and Aang spins (cyan ring round him) and fires a diagonal cyan cone down. | Spin 0.42 s. The cone is visible 0.25 s. |
| B4 | 10:38.14-10:38.77 (**24 fps**, d05) | **Fire split by an air spin.** A fire stream reaches Aang on the roof. He spins, the fire curls into a closed ring round him with thin white air-ring strokes inside, and then the fire is gone. | Fire ring 10:38.31-10:38.56 = 6 frames, **0.25 s (5 t)**. Ring diameter about 1.5 bh. After the fire vanishes, 2-3 thin white arcs and a few ember dots stay **0.17 s (3-4 t)**. |
| B5 | 10:38.60-10:39.97 (24 fps) | Recovery and **counter**: he tumbles, comes up crouched, pushes both palms, and a long cyan air blast goes out. | Tumble 0.37 s (7 t). From the crouch to the blast appearing is about **0.1 s (2 t)**. The cone reaches full length in 2-3 frames (about 0.1 s, 2 t). It is visible 0.83 s (**17 t**). Wide shot: tube about **9 bh long**, 1.5-2 bh wide at the far end. |
| B6 | 10:40.27-10:40.82, then p3_2 0:00.5-0:01.5 | Zuko crosses his arms to brace (0.17 s), then is blown back along the roof ridge. Roof tiles and dust spray out in a **V-shaped wake** on both sides. He ends up hanging from the tower ledge. | He travels from near the camera to the tower base in 0.35 s (7 t), about **8-10 bh (guess, perspective)**. He hangs from the ledge for at least 1 s before the cut. |
| B7 | p3_2 0:30.58-0:32.17 | Aang drops into the courtyard and lands crouched. Zuko's fire crashes behind him as he runs. | Landing hold 0.42 s (8 t). Fire wall at full size 0.5 s, broken into small flames by 0:32.0, gone 0:32.17 (**15 t total**). |
| B8 | 0:33.42-0:35.25 | Rooftop: three fire shots, and Aang avoids each with a **twisting sidestep** (feet nearly in place). | Shots at 0:33.5, 0:34.33 and 0:34.92: gaps 0.83 s and 0.58 s (**17, 12 t**). Each flame lives 0.25-0.33 s (5-7 t). Each misses by **about 0.5 bh**. The twist starts in the same frame the flame arrives (**0-2 t before contact**). |
| B9 | 0:41.9-0:47.4 (d06) | Aang **swings round the gazebo posts upside down** while Zuko fires 11 jets from below. Aang never attacks. | 11 jets in 4.35 s: mean gap **0.43 s (9 t)**, min 0.17 s, max 0.67 s. Each jet lives 3-4 frames (5-7 t). One frame at 0:43.67 is a near-white full-frame flash (1 frame, 0.08 s). Pure evasion for 5.5 s. |
| B10 | 0:57.0-0:58.92 | Close fight on the well rim. Zuko throws two low fire kicks and Aang hops over them. Then Zuko is thrown off horizontally (the cause is not shown; **guess**: Aang's kick or air). | Kicks at 0:57.42 and 0:58.33: gap 0.9 s (18 t). Zuko's flight speed is about 2 bh per 1/12 s. |
| B11 | 0:59.25-1:01.6 | Aang takes a fall and **cartwheels down the roof slope**, then is back on his feet in the courtyard. | 2.3 s tumble. |

### Fight C. Aang vs Zhao (part3_2 3:34.5-3:46.4, 12 fps; d10, d11)
| # | time | what happens | measured |
|---|---|---|---|
| C1 | 3:34.5-3:37.5 | Zhao pulls his fist back by his face and shoots a fireball that fills the frame. Aang **drops into a full split**: the first ball passes over his head and the second passes beside him. The fire breaks into floating blobs and then sparks. | Windup **0.33 s (7 t)**. Fill 2 frames. Ball travel 3:35.17-3:35.5. The split starts **0-1 frame after** the ball reaches him. The fire passes over him for 0.6 s (12 t). The second ball comes 0.67 s later. Break-up to nothing takes **1.0 s (20 t)**. He holds the split for 1.9 s, grinning. |
| C2 | 3:40.75-3:43.83 | Fireball. Aang hop-spin runs (white-cyan curved speed strokes round him). The ball lands on his spot: an impact flash, then a ground view where a **pale cyan air vortex sits in the crater and the fire flows round it in two streams**. | Spin 1.0 s. Impact flash 0.25 s (5 t). Split fire 3:42.42-3:43.17, faded by 3:43.83 (**33 t total**). Aang is unhurt. |
| C3 | 3:43.92-3:46.42 | Aang comes down from a high leap, lands, and holds a wide stance while 5-7 fireballs burst left and right. He turns and finally **back-flips over a big blast**. | Fall 0.4 s, landing at 3:44.33. Flurry gaps **0.17-0.25 s (3-5 t)**. Back-flip 0.17 s through the blast at 3:46.0. Fire walls stay on the ground afterwards. |

### Fight D. The Drill (part7_2; d12, d13)
| # | time | what happens | measured |
|---|---|---|---|
| D1 | 5:04.9-5:08.0 (12 fps) | Aang jumps in, plants a wide stance and throws a **volley of air crescents** with knife-hand swings, splitting the boulders thrown at him. | **10 crescents in 2.33 s, one per 0.25 s (5 t)**. Shape: a single thin sickle, thick in the middle, tapering to two points, **0.5-0.7 bh long**, at most about 0.08 bh thick. One semi-transparent whitish tone with a slightly brighter edge. Each is visible only **2-3 frames (3-5 t)** and moves about 1 bh per frame. Boulders (about 1 bh) burst at 5:07.17 and 5:07.42 into flat tan dust puffs (2 tones) that linger about 0.5 s. |
| D2 | 6:18.9-6:21.2 (**24 fps**) | **Clash**: Azula throws a blue fire kick and holds her stance. Aang throws 4 crescents, the last one an overhead swing, and the blue fire meets it: a blue-white flash turns into a dust cloud, and Aang is pushed back. | Azula's hold 0.45 s. Crescents at 6:19.73, 6:20.00, 6:20.19 and 6:20.36: gaps **4-5 t**. Flash 6:20.44-6:20.65 (**0.21 s, 4 t**). Pale cyan core for 0.15 s more, then a beige dust cloud 6:20.69 onward for **10+ t**. Aang slides back 1-2 bh with cyan sparks at his feet (0.3 s). **Outcome: mutual cancel, both pushed.** |

### Fight E. Combustion Man (part10_2 night; part12_2 Western Air Temple)
| # | time | what happens | measured |
|---|---|---|---|
| E1 | p10_2 4:01.0-4:05.75 (d22) | Combustion Man aims and fires. A thin beam with small concentric shimmer rings crosses the sky. On the ground the target point **twinkles as a white 4-point star**, then a **white shock ring grows** and a yellow cell explosion with black rocks erupts. The victim is thrown tumbling. | Aim hold 0.9 s (18 t). Beam 0.33 s. Ground twinkle 0.67 s (13 t). Ring growth 4:03.5-4:04.17 = **0.67 s (13 t)**, from 0.5 to about 3 bh. The explosion grows for at least **1.75 s**. The victim's visible tumble is 2-3 bh. Hard edges: three yellows with an orange outline. |
| E2 | p12_2 4:04.3-4:08.7 (d23) | Aang leaps down from the ledge, and an **air sweep raises a dust screen** that fills the screen in 0.33 s. Combustion Man's blast hits the dust: a yellow core with black spikes, then orange fill frames with yellow crescents. | Dust wave 4:06.0-4:06.83. Explosion fill **1.2 s**. |
| E3 | 4:09.13-4:11.47 (d26) | A **horizontal air tornado**, grey-teal with white curl strokes and a white ring at the tip, drives broken masonry at Combustion Man, who braces with one arm and is not knocked down. | Tornado 1.2 s (24 t). Debris push 1.1 s. |
| E4 | 4:12.3-4:13.97 | A second ground gust: a wall of pale grey wind strokes with a **V-shaped beige dust wake** on both sides. Combustion Man crouches, fires his beam through it (2-frame yellow flash) and is shoved back. | Gust 0.7 s. Beam flash 2 frames (3 t). The push-back begins 0.17 s after his shot. |

### Fight F. The invasion, Aang in a group fight (part11_2 8:04-8:12.4; d24, d27, d28)
| # | time | what happens | measured |
|---|---|---|---|
| F1 | 8:04.9-8:07.08 | Aang bounds up into the rafters in several air-assisted jumps. | 2.2 s to the top. |
| F2 | 8:09.6-8:12.4 | Several earthbenders throw rocks. Aang **plants his feet and swings his staff**, and each rock is shattered in the air into tan dust with dark chips. | Rocks broken at 8:09.8, 8:10.5 and 8:11.9: gaps 0.7 s and 1.4 s (**14, 28 t**). Each dust puff drifts about 0.4 s and is gone. He only turns; he does not step. |

### Fight G. Avatar State vs Ozai (part13_1 6:19-8:12)
| # | time | what happens | measured |
|---|---|---|---|
| G1 | 6:26.0-6:31.25 (d14) | Ozai pours fire onto Aang, who lies on the ground. The Avatar State triggers: the fire swirls into a ring, then **bursts out as a translucent dome** (with one white stroke curve) that throws rocks and brown dust out radially. | Fire on him 2 s. Ring 0.17 s. Burst 0.25 s. Dome radius about 2.5 bh. The dust ring lingers **2.2 s (44 t)**. The fire ring re-forms round the sphere at 6:30.67. |
| G2 | 6:56.5-7:01.75 (d15) | Ozai flies on jets and rakes a **fire claw** (3-5 thin parallel streaks that grow toward the camera). Aang sits inside an air sphere with an **orbiting horizontal fire ring and a white air loop**, and flicks a small rock out of his hand. | The claw grows over 1.6 s. The pebble flick takes 0.25 s while the rings keep orbiting (**several elements at once**). |
| G3 | 7:06.25-7:09.0 (d16) | **Air coils round fire**: thin white spiral loops ride along Ozai's fire jet, the fire is squeezed, breaks into a dotted line of embers, and vanishes. | Coil 1.2 s. Squeeze 0.33 s. **Ember trail 0.8 s (17 t), then nothing. No smoke.** |
| G4 | 7:13.5-7:19.4 (d17) | Chase through the rock spires. Ozai's fireballs stream at the speeding sphere, a spire shatters into chunks with a spiky dust burst, and the passage through dust is shown with heavy motion blur. | Fireball gaps **0.17-0.33 s (3-7 t)**. The spire puff lingers 0.9 s. |
| G5 | 7:29.5-7:33.2 (d18) | Ozai fires; a whitish **water stream swallows the fire**, then wraps his arm and body and **carries him off**. | Fire shredded into thin curls and gone in 0.58 s (12 t). Wrap and carry **2.9 s**. White water spray dots along the edges. |
| G6 | 7:36.5-7:39.75 (d19) | The sphere's white ribbon slams down, and a **translucent splash dome** covers the plateau with Ozai flat on top. Then the sphere hovers slowly. | Dome **1.7 s (34 t)**. It runs off the plateau edges like a waterfall. |
| G7 | 7:41.0-7:47.58 (d20) | Inside the fire ring Aang draws two rocks to his hands, holds his arms out, and **pins Ozai to the ground**. A white radial ground ring rolls outward. | Gathering 1.5 s. Arms-out hold 1.25 s. Ozai pinned **2.5 s (50 t)** and struggling. |
| G8 | 7:58.8-8:04.7 (d21) | Big gathering: arms circle and cross, then spread wide with a yell. A **braided fire-plus-air stream** snakes over the spires at Ozai. | Gathering **2.3 s**, yell pose 0.6 s (**total windup 58 t**). The stream travels at least 2.7 s. |

### Fight H. Avatar State water spout on Zuko's ship (part1_1 4:44.5-4:49.75, 12 fps; d25)
| # | time | what happens | measured |
|---|---|---|---|
| H1 | 4:44.5-4:49.75 | Glowing eyes and a raised hand. A spiral water tornado lands on the deck and becomes a ring round his landing spot, then a **radial ground wave** sweeps the soldiers off their feet. Zuko is swept to the edge and hangs from the rim. | Hand raised 0.42 s. Tornado 1.25 s. Ring 1.0 s. Wave 0.5 s. Soldiers airborne about 1 bh for **0.8 s (16 t)**, carried 3-5 bh, arms flailing, then sliding. |

---

## 2. Cross-beat measurements

### Windup, strike, follow-through and recovery
| who / move | windup | strike shows | follow-through / hold | recovery to next action |
|---|---|---|---|---|
| Aang counter air blast (B5) | about 0.1 s (2 t) from the crouch | about 0.1 s (2 t) to full length | 0.83 s (17 t) visible | 0.37 s tumble before it (7 t) |
| Aang crescent volley (D1, D2) | one knife-hand swing, 0.25 s (5 t) per crescent | 3-5 t in flight | none, flows into the next | 5 t cycle |
| Aang staff deflection (F2) | almost none (turn and swing) | 1-2 frames | 0.2 s | 14-28 t between deflections |
| Zuko normal fire shot (A1, B8, B9) | 0.1-0.3 s | 3-5 t | 5-7 t flame life | 9-17 t between shots |
| Zuko big move (B1) | 0.9 s (18 t) | 7 t full-screen fill | n/a | n/a |
| Zhao fireball (C1) | 0.33 s (7 t) | fill 2 frames | flame 12 t over the target | 13 t to the next ball; flurries 3-5 t |
| Combustion Man (E1) | 0.9 s aim (18 t), then 13 t ground telegraph, then 13 t ring | 35+ t explosion | n/a | n/a |
| Avatar State big move (G7, G8, H1) | 1.25-2.9 s (25-58 t) | sustained 1.7-2.9 s | n/a | n/a |

### Air attack shapes (clean vs messy)
- **Crescent (D1)**: one sickle stroke, 0.5-0.7 bh long, semi-transparent whitish. Sampled over the orange sky: `#c0a790`, `#a18770` (white at roughly 40-60% alpha, **guess** from the mix). Hard edge, **1 tone plus a brighter edge**. Lives 3-5 t. It just stops being drawn: no fade, no trail.
- **Book 1 air blast (B5)**: a cone/tube, turquoise with white swirl highlights. Sampled `#659994`, `#50807c`, `#2e5653` (3 tones plus white). Hard-edged swirl shapes, 9 bh long. Lives 17 t.
- **Air spin ring in fire (B4)**: 2-3 thin near-white strokes `#fefdef` / `#f8fceb`, gone within 3-4 t after the fire.
- **Tornado / gust (E3, E4)**: grey-teal body `#717b75`, `#8c9590`, `#9da49f` with white curl strokes (**3 tones plus white**). Ground dust in the wake: `#d4d3c5`, `#bdc1b6`, `#afae9e`.
- **Avatar State sphere (G1, G2)**: a translucent dome (light tint over the background) plus **one** white stroke. Sampled stroke and edge `#ffeee0`, `#e1cec7`, `#b4a6a1` (tinted by the red sky). The orbiting fire ring has 3 tones (`#f6da76`, `#cf803d`, `#9b4e2e`).
- **Avatar water**: G5 stream `#efc6ba`, `#ce9e91`, `#b68679`, `#a16c5d` (white water lit pink). H1 tornado `#d5f4fb`, `#a1d0e1`, `#76a9bf`, `#3f7f9f` (**4 tones**), with white foam lines.
- **What makes it clean.** One silhouette per attack. 1-3 strokes for air. Flat fills with 2-4 tones and hard edges. High contrast against the background. Strokes live only 3-5 t and simply end. The only residue is a few flat dust puffs. Nothing drifts in front of the faces. Blur appears only as speed blur on very fast camera moves (G4 7:18.5-7:19.1, G5 7:32.8-7:33.2).
- **What would look messy (not seen in the show).** Many parallel thin lines, particle noise, grey smoke, glow haze, effects lingering after the action.

### Impact
- **Target reactions.** Zuko after the air blast: braces 0.17 s, then is blown 8-10 bh (guess) in 0.35 s and ends hanging from a ledge (B6). Soldiers: airborne about 1 bh for 0.8 s, carried 3-5 bh, then slide (H1). A tumbling victim is thrown 2-3 bh visible (E1). Combustion Man braced against a gust is only shoved (E3, E4). Ozai: carried 2.9 s (G5), pinned 50 t (G7), flattened by the dome (G6).
- **Recovery.** Aang after a fall needs 0.37 s (B5) to 2.3 s (B11). Opponents are normally cut away after a heavy hit; Zuko hangs for 1 s or more.
- **Hit flash.** Heavy fire impacts fill most or all of the frame with flat bright colour for **2-7 t** (B1 7 t, C1 3 t, C2 5 t, A3 3 t, B9 1 frame near white). Explosions: E1 is 35+ t, E2 has 1.2 s of orange fill frames.
- **Freeze frames / hit-stop.** **None seen** at 12 or 24 fps. The animation runs on twos, so held drawings of 2 frames are normal and not hit-stop. The impact is carried by the flash, the debris and the reaction instead.
- **Camera shake.** **No clear shake** in any beat at this sampling. Fast moments use camera travel and motion blur instead (G4, G5). A small shake could be invisible in thumbnails **(guess)**.
- **Dust.** Flat cel puffs with 2 tones (tan `#ddcaa2`/`#b3a491`, brown in the Ozai fight), hard-edged, lingering 0.4-2.2 s and thinning in place. Gusts throw a **V-shaped dust wake** on both sides of their path (B6, E4).

### Defence, clash and evasion
- **Dodge types and timing.**
  - Twisting sidestep: miss by about 0.5 bh, started 0-2 t before contact (B8).
  - Split / duck: about 0.4 bh high, started 0-1 frame after the ball reaches him, held up to 38 t (C1).
  - Air leap: 32 t airtime (B2). Back-flip over a blast: 3-4 t (C3).
  - Wall run: crosses the room in 25 t, staying 5 t ahead of the fire (A1).
  - Ceiling hang: 18 t (A3). Pole swing: 5.5 s (B9).
  - Every dodge is a **visible, last-moment move**.
- **Deflections.** A staff swing shatters an incoming rock (F2). A crescent volley splits boulders (D1). A spin makes the fire ring round him and vanish (B4).
- **Clashes.**
  - Air spin vs fire stream: the fire **wraps round and is gone in 5 t** (B4).
  - Air vortex vs fireball on the ground: the fire **splits into two streams round the vortex** (C2).
  - Crescent vs blue fire: **mutual cancel**, a 4 t flash, then dust; the airbender is pushed back 1-2 bh (D2).
  - Air coil vs fire jet: the fire breaks into embers in 17 t (G3).
  - Water vs fire: the fire is shredded in 12 t, then the water grabs the firebender (G5).
- **Avatar element switching.**
  - Several elements are active **at the same time**: a fire ring and an air loop orbit him while he throws a rock (G2) or gathers rocks (G7).
  - Between offensive elements in the Ozai fight (with cuts): rock 7:00.4, air coil 7:06.3, water 7:29.7, water/air dome 7:37, earth 7:44.5, fire plus air 8:02.
  - Inside one shot, the switch is **instant**: there is no change pose.
- **Flow.**
  - Same-fighter attack gaps: firebenders 9-17 t normally, flurries 3-7 t. Aang's crescents 5 t, his deflections 14-28 t.
  - **Evade:attack ratio.** Abbey: about 25 dodged shots against 3 air counters (8:1). Zhao: about 10 dodges against 0 counters. Drill and invasion: pure defence. Aang's attacks come right after a dodge, as counters.
  - In the Avatar State the ratio flips: Aang dominates, with long windups and long sustained effects.

---

## 3. REQUIREMENTS for the mod

### MUST (seen in many beats)
1. **Visible dodges.** A dodge is a move, not a damage-roll cancel. Types and numbers:
   - **sidestep twist**: 0.8-1.0 block lateral in 4-6 t;
   - **duck/split**: hitbox down to 0.6-0.8 block for 10-40 t;
   - **air leap**: 3-5 blocks up, rising in 6-8 t, 20-32 t airtime, with drift control;
   - **back-flip**: 2 blocks back and 1.5 blocks up in 4-6 t;
   - **wall run**: up to 25 t.
   - The best dodge starts **0-3 t before contact** and the attack misses by 0.5-1 block. Airbender NPCs must use these every time they are attacked.
2. **Fast counters.**
   - A tapped air strike lands **2-4 t** after input (show 2 t), and the follow-through can be cancelled into a dodge or the next strike after **5 t**.
   - The crescent volley repeats at **one per 5 t**, alternating hands, for up to 10 crescents.
3. **Opponent rhythm.** Firebender NPC shots every 9-17 t normally and 3-7 t in a flurry (10-burst cap). A big telegraphed move every 3-6 s with an 18 t windup.
4. **Clean air VFX.**
   - At most 1-3 strokes per attack, one silhouette, hard edge, 1 tone plus a bright edge.
   - Crescent: 0.9-1.3 blocks long, 0.1-0.15 thick, white at 50-70% alpha, flight life 3-5 t, and it ends by **stopping** (2 t fade at most).
   - Big blast: one tube up to 16 blocks long, 2.5-3.5 wide, 3 tones, life 15-17 t.
   - No strokes in front of the caster's face.
5. **Heavy knockback with a story.**
   - A heavy air hit throws the target **6-15 blocks** (show 8-10 bh), lifted 1-2 blocks, airborne 15-20 t, landing in a slide or tumble.
   - A light hit or crescent pushes 1-2 blocks.
   - Recovery: 8-20 t for light hits, 20-40 t for heavy.
   - Guarding cuts the push to a 1-3 block shove (E3, E4).
6. **Ground wake.** A gust along the ground throws two flat beige dust sheets in a V on both sides of its path, lasting 10-20 t (B6, E4).
7. **Clash outcomes.**
   - (a) A spin or vortex defence makes incoming fire **wrap round and vanish in about 5 t** (B4, C2).
   - (b) Equal projectiles cancel with a **4 t flash, then a 10-20 t dust cloud**, and both casters are pushed 1-2 blocks (D2).
   - (c) A sustained air or water stream wraps fire and breaks it into embers in **12-17 t** (G3, G5).
8. **Impact flash.** A heavy hit shows one flat bright disc or fill at the impact, radius 1.5-3 blocks, for **2-7 t**, then debris and dust. No long bloom haze.
9. **Telegraphs for big attacks.** A windup of 7-18 t with a readable pose. A long-range explosive marks the ground point for about 13 t and shows a growing white ring for 13 t before it blows (E1).
10. **Avatar State.**
    - Switching elements is **instant (≤ 4 t)**, with no menu.
    - A fire ring (radius 2-2.5 blocks, horizontal), a white air loop and 2-4 orbiting rocks are visible together.
    - The Avatar flies inside a translucent sphere (radius 1.5-2 blocks) with one white stroke.
    - Big Avatar moves take a 25-60 t windup and **control** the target (carry 40-60 t, pin 50 t, dome 34 t) rather than only knocking it back.
11. **Fight ratio for airbender AI.** About 3-8 evasions per attack, and attacks fired as counters within 5-10 t after a dodge.
12. **Fire dissipation.** Fire breaks into separate blobs, then ember dots, and is gone in 15-20 t. No grey smoke.

### NICE
- Ceiling or wall hang up to 18 t. Pole-swing evasion round a post.
- Utility tricks such as a cloth throw that blinds for 2-3 s.
- A comedic hold pose after a dodge (split held about 40 t).
- Braided combined streams in the Avatar State (fire plus air, at least 2.7 s of travel).
- Speed-blur trails on fast flight.
- A full-screen colour fill (player camera only) when a heavy explosion lands within about 3 blocks of the camera.
- A radial ground ring after the Avatar lands or slams (G7, H1).
- A water tornado that ends in a ring, then a radial wave (H1).

---

## 4. CROSS-ELEMENT rules (all elements)
- **Hit reaction.** Light: a flinch plus a 0.5-2 block slide, recovery 8-20 t. Heavy: an airborne arc of 6-15 blocks with tumble, then a slide or ledge catch, recovery 20-40 t. A braced or guarding target is only shoved.
- **Hit-stop.** The show has **no visible freeze frames**. At most 1-2 t on the heaviest hits **(guess)**; rely on the flash.
- **Impact flash.** A flat bright disc or fill for 2-7 t at heavy impacts, then debris and flat dust.
- **Clash.**
  - Equal strength: mutual cancel, 4 t flash, 10-20 t dust, both pushed 1-2 blocks.
  - Defensive spin or vortex: the attack splits or wraps round and vanishes in about 5 t.
  - A sustained stream against a projectile: the projectile is swallowed or extinguished in 12-17 t.
- **Camera shake.** Barely or never visible. Keep it very small, only for heavy impacts within about 8 blocks, and none for light hits **(guess, from the absence of shake)**.
- **Telegraphs.** Fast attacks: 2-7 t windup. Big attacks: 18 t windup plus a ground or air marker.
- **Clean dissipation.** Strokes stop in 2-4 t. Fire becomes blobs, then embers, in 15-20 t. Water ends as spray dots. Dust thins in place in 10-45 t as flat 2-tone puffs, never grey vanilla smoke. Air strokes use 1-2 tones; fire, water and explosions use 3-4; everything is hard-edged.

---

## 5. Our mod now: biggest differences in feel (code and evidence read)
1. **Evasion is invisible.** `core/air/Evasion.java` plus `core/air/AgilityModel.java` (dodge chance 5% plus 1%/s, up to 35%), applied in `core/air/AirPassivesHandler.java` around lines 140-158. A dodge just cancels the damage event; there is no movement or animation. The show's style depends on visible last-moment dodges.
2. **Timing is slower and locked.** `ability/air/AirClips.java`: windup at least 0.5 s, release clips at least 1.0 s. `air_blast_release` strikes at 0.3 s (6 t) and the follow-through is not cancellable. `AirTuning.java` cooldowns: air_blast 8 t, air_blades 24 t. In the evidence sheet `docs/superpowers/evidence/air/air_blast_primary_tap.jpg` the impact comes 10 t after the release. The show's counters strike in 2 t, and crescents repeat every 5 t.
3. **There is no impact layer.** No hit-stop or impact-flash class exists (grep finds none). The impact is just a knockback velocity (`ability/air/AirBlast.java` `packet`: 0.7 tap, 1.4-2.4 heavy, lift 0.15-0.35). In the evidence sheets the zombie is pushed about 3-5 blocks with a small hop: no tumble, no slide, no dust wake, no ledge catch.
4. **There is no clash system.** No class handles element-vs-element collisions. Only `ability/air/AirSwipe.java` redirects projectiles (via `AirForce.redirectAlong`). Nothing models split-round, mutual cancel or extinguish-to-embers.
5. **The VFX are denser than the show's.**
   - `air_shield_shift_tap.jpg`: the cocoon is a scribbled shell of dozens of thin white lines. The show uses one translucent dome plus one stroke.
   - `air_blades_primary_tap.jpg`: each blade is 4-5 stacked parallel arcs. The show uses one sickle.
   - `air_bomb_primary_full.jpg`: grey round smoke puffs drift for more than 1 s. The show's dust is flat, beige or brown, and thins in place.
6. **The Avatar State is mostly a buff.**
   - `avatar/AvatarState.java`: full chi, damage multiplier, cooldowns at 1/4.
   - `avatar/AvatarStateVfx.java`: a flash, a shockwave, a feet ring and 3 thin ribbons, with a camera shake of 0.45 over 24 blocks.
   - The player still uses one equipped ability at a time, picked in the radial wheel (`client/RadialScreen.java`, `network/CEquipAbilityPacket.java`). There are no orbiting multi-element rings, no sphere flight, no instant element switch, and no carry or pin control moves.
7. **The camera shakes; the show's camera does not.** `client/vfx/CameraShaker.java` adds trauma shake for impacts and heavy casts. The show sells impact with flash fills and debris.

## 6. Duel showcase?
**No NPC-vs-NPC or player-vs-player duel scene exists.**
- `src/main/java/com/avatarbending/showcase/NpcScenes.java` (scenes `npc_fight`, `npc_fight_earth`, `npc_fight_water`, `npc_fight_air`, about lines 97-135): one named-master NPC fights a **pinned dummy** (knockback resistance 1.0; for air also `setNoAi(true)`). The dummy never attacks, dodges or flies back.
- `src/main/java/com/avatarbending/showcase/StoryScenes.java` (`story_defend_air` etc.): an air monk plus fire soldiers on a capture-clock script, with `script(...)`, `windup(n)` and `cast(n, id, target, charge)` helpers. This is the best base for a scripted exchange (dodge, counter, clash), but it currently casts once (`air_swipe` at k=10).
- `npc/NpcBenderEntity.java` lines 105-106: NPCs target `Monster`s and whoever hurt them. Two benders should fight each other if each is given the other with `setTarget` **(guess, not tested)**.
- `build_scripts/showcase/` holds only `run_showcase.sh` and `make_media.py` (the recorder runner).
