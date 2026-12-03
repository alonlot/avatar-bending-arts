# Fight feel: FIRE duels (show reference vs avatarbending)

Scope: what makes the show's fire fights feel good (timing, impact, clashes, flow, clean VFX), measured beat by beat, turned into numbers for the mod, then compared with our current fire code and evidence sheets.

## Method

- Footage: `*-1000121343_partN_M.mp4`, 640x360, 23.976 fps. The show is animated mostly "on twos" (about 12 drawings/s), so I sampled windows at **12 fps** (one sample = 83 ms = **1.67 ticks**). Long windups were also sampled at 6 or 8 fps (stated where used).
- Conversion: ticks = seconds x 20. "fr" below always means a 12 fps sample unless stated.
- Sheets (local only, not in the repo): `scratchpad/ref/feel/fire/*.jpg`. Pixel palettes from single frames in `scratchpad/ref/feel/fire/px/` (median-cut on bright, saturated pixels).
- Body height (BH) and block distances are estimates from the frame; all distance numbers are marked as estimates. Camera shake is hard to see at contact-sheet scale; I report it only where I saw it.
- 6 fight sequences, 38 beats.

| Seq | File / window | Fighters |
|---|---|---|
| S1 | part1_1 5:35-6:49 | Zuko vs Zhao, first Agni Kai (sheets agni_0, agni_a..agni_l) |
| S2 | part3_2 3:34-3:46 | Zhao vs Aang (zhao_a, zhao_b) |
| S3 | part3_2 0:42-0:59 | Zuko vs Aang, abbey well (abbey_a..c) |
| S4 | part4_2 8:14-8:24 | Azula lightning, Iroh redirect (iroh_az, iroh_az2, iroh_az3) |
| S5 | part9_2 2:30-2:37 | Zuko vs Katara, crystal cave (cave_a, cave_b) |
| S6 | part13_1 2:56-3:48 | Zuko vs Azula, final Agni Kai (az_a..az_e) |
| S7 | part12_2 2:11-2:21 | Ozai lightning, Zuko redirect (ozai_a 6 fps, ozai_b, ozai_c) |

Note: the catalogue window for the crystal cave (2:30) opens on a grey-green dust burst (cave_c, 2:27-2:30). That burst is not fire and not steam; I did not count it.

## Colour samples (measured hex, share of bright pixels)

| Frame | Palette |
|---|---|
| Zhao's fist jet in flight, part1_1 6:11.9 | #e44b20 31%, #d32b0b 24%, #f4ca14 20%, #f08927 13%, #f5d534 12% |
| Split fireball swirl, part1_1 5:40.6 | #af2809, #ce5c25, #e0ab4e, #da9947, #e4bd4c |
| Zuko engulfed (heavy hit), part1_1 6:15.9 | #b13105 29%, #fad854 23%, #fbdb88 18%, #ce8336 16%, #f5cd5d 14% |
| Zhao fireball comet, part3_2 3:35.8 | #f5d34b, #db9f3e, #c47a37, #a5602c (rim) |
| Barrage explosions, part3_2 3:44.8 | #f8dd82 26%, #faba4c 21%, #fb8a1f 18%, #c74d17 15%, smoke/dirt #ad7547 20% |
| Dome explosion, part13_1 3:32.8 | #fcf9d1 15%, #fcf7af 16%, #fbe271 19%, #f8991a 29%, rim #c14b11 22% |
| Azula blue sweep, part13_1 2:57.0 | #d9f8fb 14%, #c1f6fb 21%, #a4f4fc 33%, #74c6ec 14% |
| Azula blue flame, part13_1 3:36.5 | #e0f9fc, #c6f7fb, #95f1fc, #59d8f9 31%, #5191ba 17% |
| Blue/orange clash, part13_1 3:01.7 | #f7e5a7, #f7b460, #c68654 + blue-white #c5cdc0 |
| Ozai bolt and room, part12_2 2:13.0 | core near-white #d2f3f7, room tint #328f9b / #4f919a / #44b2bf |
| Redirected bolt hits Ozai, part12_2 2:19.6 | #fcd968, #f48925, #e46821, #bc6028, #a44d1f |
| Azula's arcs (close-up), part4_2 8:17.3 | white #fee7de highlights, blue-violet outline (eyeballed ~#5050ff) |

Pattern: orange fire = **4 flat tones plus a dark rim**: pale core (#fcf7af-#fbe271), yellow (#f5d34b-#faba4c), orange (#f8991a-#f08927), red-orange rim (#e44b20-#c14b11), darkest edge (#af2809). Blue fire = the same ladder in cyan (#e0f9fc, #a4f4fc, #59d8f9, #5191ba). Lightning = white core with one blue/violet outline, plus a whole-scene teal tint.

## Beat log

Format: time, what happens, measured frames at 12 fps -> seconds -> ticks.

### S1 Zuko vs Zhao, first Agni Kai (part1_1)

- **B1 5:37.2-5:39.6 Zuko opening fist fireball (agni_0 f24-54).** Windup: fire gathers on the rear fist, hand drawn back, 6 fr (0.5 s, 10 t). Face turn 2 fr. Punch: arm crosses frame 3 fr (0.25 s, 5 t). Fireball emerges at the fist and swells 5 fr; size about head-and-shoulders at close range. Zhao punches straight through it (reverse angle f42-45). The fire then fills the whole frame for 9 fr (0.75 s, 15 t). Zhao is unharmed, back in a ready stance f55.
- **B2 5:40.0-5:42.0 Zhao breaks a fireball with a punch (agni_a f0-24).** After the split the remnant is a spiral of thin bright-yellow swirl strokes over an orange mass; it drifts away, shrinks and fades in 13 fr (1.1 s, 22 t). Second ball: fills frame f16-21, Zhao's fist goes through f22-24 and it breaks into concentric broken arcs. Clean look: one bold mass, 2-3 swirl strokes, a handful of sparks, no confetti.
- **B3 5:45.0-5:47.1 Zhao crossed-arm windup into a flame sheet; Zuko blocks (agni_b f0-25).** Windup: forearms crossed, a few embers on the arms, 6 fr (0.5 s, 10 t). Flame sheet sweeps across frame 8 fr (0.67 s). Zuko's block: the fire bunches into a ball in front of his torso for 8 fr, then bursts into an expanding ring of broken arcs and sparks around him and is gone in 4 fr (0.33 s, 7 t).
- **B4 5:50.6-5:53.4 Zuko spin kick; Zhao palm block (agni_c f7-41).** Turn 2 fr, leg rises 3 fr (windup 5 fr, 0.42 s, 8 t). Fire arc off the foot 4 fr. Screen goes white-yellow 6 fr (0.5 s, 10 t). Zhao takes it on an open palm: the flame splashes on the palm and washes past both sides of him (f22-40, 1.6 s), he steps out unhurt.
- **B5 5:53.5-5:54.6 Zhao crouch sweep (agni_c f42-55).** Low crouch, arm drawn back with fire 5 fr (0.42 s, 8 t); sweep 2 fr (3 t); fire fills 4 fr; follow-through with arm extended held 3+ fr (5 t+).
- **B6 5:55.75-5:56.7 Zuko two-kick combo (agni_d f9-20).** Crouch 2 fr, kick 1 (f11), turn 2 fr, hop on one leg with chambered knee 5 fr, kick 2 (f19-20). Kick to kick 8 fr (0.67 s, 13 t).
- **B7 5:56.75-5:57.6 Zhao parries two blobs, counters at once (agni_d f21-31).** Palms out, two fire blobs pass either side of him 6 fr; he lunges and punches in the next 2 fr; fireball f29-31. Block to counter: 0.5 s (10 t) total.
- **B8 5:57.75-6:03.2 Zhao ground sweep into a fire wall; Zuko crouches behind it (agni_d f32-59, agni_e f23-38).** Zuko backs off 8 fr of steps. Zhao: low crouch 7 fr (0.58 s, 12 t), arms sweep along the ground 4 fr, a wall of fire rolls at the camera 9+ fr. After an Iroh cutaway (static 1.9 s), Zuko is crouched with the fire breaking over his guard and dividing around him for 16 fr (1.3 s).
- **B9 6:08.8-6:10.1 Zhao punch A; Zuko blocks (agni_f f46-59, agni_g f0-14).** Guard 2 fr, step + rear fist chambered at hip 3 fr (0.25 s, 5 t), the arm is fully extended and the jet is already out **in the same drawing** (f52). Arm held out 3+ fr (5 t). Jet: long tapered flame about 3x arm length, yellow core, orange body, red rim (palette above). Zuko's forearm guard splits it: the sheet is shoved down and aside, thin red-orange trails fade by 9 fr (0.75 s, 15 t). Zuko's feet slide back about half a step (f10-14).
- **B10 6:11.3-6:12.6 Zhao punch B (agni_g f15-39).** Step 4 fr, punch f19 (fire swirl at the fist 1-2 fr), jet travels the gap in 3 fr (0.25 s, 5 t), Zuko blocks, the fire clears in 12 fr (1 s, 20 t), Zuko slides back again f35-39.
- **B11 6:13.3-6:14.9 Zhao punch C (agni_g f40-59).** Recovery step 4 fr, punch f44, block f48-58. Interval A to B 2.25 s, B to C 2.08 s: a heavy advancing punch about every **42 t**, defender losing about half a block per block.
- **B12 6:15.0-6:20 Zhao's stomp-punch knockdown (agni_h).** Stomp brace with a dust ring under the planted foot 4 fr (0.33 s, 7 t). Punch 2 fr (motion smear). Fire bursts from the fist 4 fr. Zuko engulfed, frame almost all pale yellow 7 fr (0.58 s, 12 t). Launched: arms flung up, back arched, 2 fr in the air in view, lands f20-22 (airborne about 4-5 fr, 0.35-0.4 s, 7-8 t). Rolls backwards with a trailing tan dust cloud 7 fr (0.58 s, 12 t), small dark debris specks. Dust keeps hanging 14+ fr (1.2 s, 24 t). Next shot he is still on the ground on one elbow for 16 fr (1.3 s) and more. Estimated travel 3-4 BH (guess, wide shot). No camera shake visible; the impact is sold by the engulf frames, the launch pose and the dust.
- **B13 6:28.3-6:29.5 Zhao low fire sweep; Zuko cartwheel dodge (agni_i f4-18).** The cartwheel starts in the same drawing as the sweep (anticipated dodge), lasts 8 fr (0.67 s, 13 t), lands crouched 3 fr, stands 4 fr.
- **B14 6:34.4-6:38.8 Zuko's kick chain, the comeback (agni_j, agni_k f0-14).** Kick 1 6:34.75 (fire runs along the ground from the foot, frame fill 2 fr), step 3 fr, kick 2 6:35.5 (white fill 2 fr). Zhao reaction shot: staggering backwards, arms flailing, 15 fr (1.25 s, 25 t). Kick 3 6:37.6, step 4 fr, kick 4 6:38.4, embers left burning on the ground 4 fr then gone. Kick to kick in one shot: 9 fr (0.75 s, 15 t). One step forward per kick.
- **B15 6:42.0-6:44 Zuko's kick hits Zhao (agni_k f48-71).** Windup: crouch, knee raised, fist chambered 9 fr (0.75 s, 15 t). Kick f57, white fill 2 fr. Zhao: fire splashes on his chest, a small burn mark stays on the chest (f66-69), he staggers back, legs buckle f70-71.
- **B16 6:45.5-6:48.7 the final kick, Zhao knocked down (agni_l).** Face-off 6 fr (0.5 s). Windup 6 fr (0.5 s, 10 t). Kick f24. White-yellow fill 8 fr (0.67 s, 13 t). Zhao already falling as the frame clears, hits the ground and rolls 11 fr, slides with dust 11 fr, lies still: hit to still about 2.1 s (42 t). Estimated travel along the ground about 1.5 BH (guess).

### S2 Zhao vs Aang (part3_2)

- **B17 3:34.5-3:37.5 Zhao overhead fireball; Aang drops into a split (zhao_a).** Turn 3 fr + arm overhead 2 fr: windup 5 fr (0.42 s, 8 t). Ball fills the frame 3 fr at release. Travel 5 fr (0.42 s, 8 t). Aang drops into the split as it arrives (dust ring on the ground). The ball passes over him 8 fr: a comet, head about 1 BH across (estimate), tail about 3x the head, yellow core, orange body, darker brown-orange rim. It hits the ground behind him and blooms into a cauliflower puff (f21-24, 4 fr), breaks into a few flickering clumps, then sparse orange flecks, all gone 12 fr later (1.25 s after impact, 25 t).
- **B18 3:40.75-3:44 long-range fireball; Aang spin-dodge; ground burst (zhao_b f0-40).** From far background to foreground in 4 fr (0.33 s, 7 t). Aang's spin-dodge blur 13 fr (1 s). Impact: frame whited out 3 fr (0.25 s, 5 t). Top view: radial flame splash plus a ring of dark grey-brown smoke/scorch (eyeballed #5a4a3a) around the impact, ring about 3 BH across (estimate). Two long burning lines across the ground fade to broken patches in 12 fr (1 s).
- **B19 3:44.4-3:46 fireball barrage (zhao_b f47-65).** Round puffy explosions land around Aang about every 4-6 fr (0.33-0.5 s, 7-10 t), each 1.5-2 BH tall, palette above, dark smoke only on the tops. Aang dodges by stepping and leaning, not by big moves.

### S3 Zuko vs Aang, abbey well (part3_2)

- **B20 0:42-0:47 rapid jab chain (abbey_a).** 11 fire jabs in 5 s: interval 5-8 fr (0.42-0.67 s, **8-13 t**). Each jab: a thin tapered streak 1-1.5 BH long, visible 2-4 fr (0.17-0.33 s, 3-6 t), white-yellow core, orange edge, no smoke, flies off-screen. One point-blank jab fills the frame white 1 fr. Aang (swinging round the pillar) is already moving out of line before each jet appears.
- **B21 0:47.25-0:47.9 kick-up flame arc (abbey_b f0-11).** Arc 3 fr, frame white 2 fr, fire scorches the canopy 4 fr.
- **B22 0:48-0:52 close exchange on the well rim (abbey_b f12-59).** Zuko jabs at f18, f27-29, f43-44, f50-52, f58-59 (9-16 fr apart, 0.75-1.3 s); Aang's air swipes f22, f24, f34-35. Turn-taking attack, dodge, counter every 6-8 fr (0.5-0.67 s, 10-13 t). Both keep stepping round the rim between strikes; short fire bursts about half a BH long at this range.
- **B23 0:58.3-0:59.2 Zuko thrown off the well (abbey_c f12-38).** Two more jabs (3 fr each), then Zuko is knocked off and flies flat, horizontal, about 3 body lengths in 3 fr.

### S4 Azula lightning, Iroh redirect (part4_2)

- **B24 8:14.6-8:17.7 Azula's lightning (iroh_az 8 fps; iroh_az2 12 fps f0-8).** Windup at 8 fps: arms circle, leaving a white-blue arc ribbon around her, 18 fr (2.25 s, 45 t); close-up of crackling arcs 0.5 s more. At 12 fps: arcs bloom 2 fr, release 2 fr, then **pure white frames 2 fr (0.17 s, 3 t)**. Arcs are 3-6 bold strokes, white core with a blue-violet outline, not fine noise.
- **B25 8:17.9-8:20.7 Iroh catches and redirects (iroh_az2 f9-47, iroh_az3 f0-14).** Iroh's reaction 3 fr, grip on her wrist 10 fr (0.75 s), finger traces the path 9 fr (0.75 s), release. **Whole frame tinted cyan/teal 13 fr (1.1 s, 22 t)**. Bolt hits the cliff: white-blue starburst core, rock chunks thrown, a dark crater with blue arcs flickering 11 fr (0.9 s).
- **B26 8:21.75-8:24.4 Iroh's shove; Azula thrown into the sea (iroh_az3 f15-47).** Palm shove 1 s, she tumbles down the sloped hull 10 fr (0.8 s), falls to the water 0.5 s. Big launch, many BH.

### S5 Zuko vs Katara, crystal cave (part9_2)

- **B27 2:30.67-2:32.5 Zuko's two-arm fire arc; Katara douses it (cave_a f8-29).** Windup: fire coils around both forearms 5 fr (0.42 s, 8 t). Strike: a big arc 3 fr, fills frame 1 fr. Katara's whip loops around the flame like a lasso (f19-23); the fire turns dark red wisps and is gone in 6 fr (0.5 s, 10 t). No steam visible.
- **B28 2:34.3-2:35.5 fire jet vs water jet (cave_a f46-59, cave_b f0-6).** Both fire jets at the same time; the water bursts into a spiky blue splash at the target, the fire jet is cut short and dies in about 6 fr. No steam visible.
- **B29 2:35.6-2:37.5 Zuko punch jet; Katara sidesteps and counters (cave_b f7-35).** Jet from the fist grows to frame fill in 3 fr. Katara turns past it (f12-16), spins a water disk 2 fr, counter wave 11 fr, which hits Zuko as a spiky blue burst.

### S6 Zuko vs Azula, final Agni Kai (part13_1)

- **B30 2:56.75-2:58.6 blue sweep, orange counter (az_a f9-31).** Azula's blue flame fills the frame 11 fr (0.9 s); mixing 4 fr; Zuko's orange counter fills 8 fr.
- **B31 2:58.7-2:59.6 Zuko two-hand push (az_a f32-43).** Arm raised 2 fr, fists together at the chest 5 fr: windup 7 fr (0.58 s, 12 t). Push and fill 5 fr.
- **B32 2:59.7-3:02.6 head-on clash in the corridor (az_a f44-59, az_b f0-19).** Blue and orange bolts close the gap in 2 fr; contact; a **spiky starburst** (orange core, blue spikes at the rim, about 2 BH across, estimate) churns in place 33 fr (2.75 s, 55 t), then organises into a split: orange half and blue half pushing, with a wobbling border. No smoke, no steam.
- **B33 3:02.7-3:04.7 sustained stream push struggle (az_b f20-44).** Zuko's narrow orange cone (fists to half the frame) against a blue wall that fills the background, 25 fr (2.1 s, 42 t). His stance is static and wide; the tip of his stream bulges and flickers (f35-39) as it is pushed.
- **B34 3:14.2-3:18.9 blue column-wave; Zuko's radial burst splits it (az_c).** A blue column rises 10 fr (0.8 s) and curls into a wave 12 fr (1 s). Zuko is lit blue by it (scene grade changes). His windup: spin and arms crossed 8 fr (0.67 s, 13 t); engulfed 5 fr; then an orange-yellow **radial burst of rays** from his body 5 fr, and the blue wave is parted into a V around him for 11 fr (0.9 s).
- **B35 3:28-3:33 ground fire sheet, rolling fireball, leap dodge, dome explosion (az_d).** Ground sheet 12 fr with a bold "cell" pattern (pale yellow blobs separated by orange-red veins). A ground-hugging fireball with an orbiting ring rolls at the camera 16 fr (1.3 s). Katara's reaction 6 fr. Azula is airborne in a tuck over a huge wall of fire 21 fr (1.75 s). Dome explosion: round, layered concentric shells, about 3 BH wide (estimate), palette above.
- **B36 3:42-3:48 orange blast vs braced Azula, white collision flash, claw arcs (az_e).** Azula braced low in her blue flame while Zuko's orange blast hits from the side 11 fr, black rock chips flying. She lunges; blue meets orange: **white flash 4 fr (0.33 s, 7 t)**; then 4-5 stacked parallel orange crescent arcs swirl inside blue spray for 26 fr (2.2 s).

### S7 Ozai lightning, Zuko redirect (part12_2)

- **B37 2:11.5-2:14 Ozai's bolt (ozai_a 6 fps, ozai_b 12 fps).** The room's light changes from warm to teal **the moment he starts charging** (f4). Windup 11 fr (0.92 s, 18 t): 2-3 bold white ribbon loops trail his hands. Release; **one pure white frame (about 2 source frames, 0.08 s, 2 t)**, then a semi-white overlay 1 fr. The bolt crosses the hall in 2 fr (0.17 s, 3 t) and then **stays connected as a beam 17 fr (1.4 s, 28 t)**, side branches redrawn every drawing, one brightness pulse in the middle.
- **B38 2:18.3-2:21 Zuko's redirected bolt hits Ozai (ozai_c).** Bolt leaves his fingers 7 fr (0.6 s), thick, white, jagged, the background behind it darkened to near black. Hit: the room tint flips teal to warm orange; a flat radial burst of orange spikes 9 fr (0.75 s); tan dust clouds 11+ fr (1 s+); Ozai thrown back and up against the wall.

### Sound (low confidence)

Music is mixed in, so the audio envelope (8 kHz RMS, 50 ms) is noisy. Around Zhao's punches B10/B11 the level jumps 0.1-0.3 s before the visible strike drawing and stays up 0.5-0.8 s. Around Ozai's release (B37) the level rises from 2:12.1, peaks at 2:12.6-2:12.8 (about 0.3 s after the white frame) and decays by 2:13.5. Guess: the whoosh starts with the strike, the crack/boom peaks a few ticks after the visual release.

## What the beats add up to

1. **Short, readable windups; instant fire.** Light attacks wind up in under half a second (8-10 t typical: B1, B4, B5, B9, B17, B27); heavy ones 10-15 t (B3, B8, B15, B16, B31, B34); lightning 18 t (Ozai) to 45 t (Azula). The fire appears in the same drawing the limb reaches extension (B9, B10, B20). There is never a dead pause between pose and fire.
2. **Rhythm.** Rapid jabs 8-13 t apart (B20, B22); kick chains about 13-15 t (B6, B14); heavy advancing punches about 42 t (B9-B11); barrage explosions 7-10 t (B19). Initiative changes hands: Zhao attacks 3-4 times while Zuko only blocks and slides back, then Zuko attacks 4 times while Zhao staggers back. A step (3-4 drawings, 5-7 t) separates most strikes.
3. **Every attack has an answer.** Of 38 beats, defence appears in about 25: palm or forearm blocks that split the fire (B3, B4, B7, B8, B9-B11), dodges started at or before the strike (B13, B17, B18, B20, B29, B35), clashes (B2, B27, B28, B30, B32, B33, B34, B36) and redirects (B25, B38). Clean hits are rare and therefore big: B12, B15, B16, B26, B38.
4. **Clean hits are huge, everything else is small.** A landed heavy hit = frame fill 7-13 t, launch, roll, dust, down 30-60 t. Light contact = splash and a half-step slide.
5. **Clean VFX = few bold tones, hard silhouette, short life.** Every fire shape is one solid mass with 2-3 internal swirl strokes, a darker red-orange rim, and at most a few bold sparks. Dissipation is "bloom, break into a few clumps, a few flecks, gone" in about 1 s. Smoke appears only on heavy ground hits and explosions.

## REQUIREMENTS for the mod

Numbers are ticks (20/s). "Evidence" lists the beats.

### MUST (seen in many beats)

- **M1 Strike timing.** Light jab/kick: windup 6-10 t, strike 2-3 t, follow-through hold 4-6 t, ready for the next strike 8-13 t after the previous one. Heavy blast/kick: windup 10-15 t, strike 2-4 t, hold 5-8 t. Fire must appear on the strike tick (0-1 t after full extension), with a visible gather glow at the fist/foot during the windup and no dead ticks between pose and fire. Evidence: B1, B4, B5, B9, B15-B17, B20, B27, B31, B34.
- **M2 Chain cadence.** Rapid jab chain: one jab every 8-13 t. Kick chain: 13-15 t per kick, with a forward step of about 0.5-1 block per kick. Heavy advancing shots: about 40 t apart. Barrage impacts 7-10 t apart. Evidence: B6, B9-B11, B14, B19, B20, B22.
- **M3 Projectile speed.** A shot crosses a duel gap in 4-8 t (Zhao's jet 5 t, fireball 8 t, long-range ball 7 t). For a 10-15 block duel that is 1.5-3 blocks/tick. Evidence: B9, B10, B17, B18.
- **M4 Shape and palette.** Fire is one bold mass with a hard outline: 4 tones plus a darker rim (core #fcf7af/#fbe271, yellow #f5d34b, orange #f8991a, rim #e44b20 to #c14b11, darkest edge #af2809). Blue fire the same in #e0f9fc / #a4f4fc / #59d8f9 / #5191ba. Add 2-3 bright swirl strokes inside a fireball. Loose bits: at most 3-8 bold sparks/embers per hit, no fine confetti. The rim must stay visibly darker than the core against a bright sky (the show never blows out to plain white except in deliberate flash frames). Jab jet: tapered streak 1-1.5 BH long (2-3 blocks), visible 3-6 t. Fireball: about 1 BH across (1.5-2 blocks) for a strong shot, comet tail 2-3x the head. Evidence: B2, B9, B17, B20, palettes.
- **M5 Dissipation.** On impact: bloom to 1.5-2x target height in 3-5 t, hold as a cauliflower puff 4-8 t, break into 3-8 clumps, flecks gone by 20-25 t after impact. A dodged/blocked remnant shrinks and fades in about 20 t. Dark smoke only on heavy ground impacts, rising from the top of the burst, plus an optional scorch ring 3 BH wide. Evidence: B2, B17, B18, B19.
- **M6 Heavy-hit reaction (knockdown).** Target engulfed in a flash overlay 6-12 t; launched back with a small arc: initial horizontal speed about 0.6-0.9 blocks/tick, vertical 0.35-0.45, airborne 7-8 t, then a roll/slide 10-12 t with a dust trail that hangs 20-30 t; target stays down (no attacks, slowed) 30-60 t before getting up. Travel about 3-4 BH (5-7 blocks; estimate) for a finishing blast, about 1.5 BH (3 blocks) for a kick. Evidence: B12, B16, B23, B26, B38.
- **M7 Light-hit reaction (stagger).** A hit that does not knock down: shove back 0.5-1 block, stagger/flinch pose 15-25 t, interrupt the target's windup. A burn mark may stay on the body. Evidence: B14, B15.
- **M8 Block = split the fire.** A guarding fighter (crossed forearms or open palm, raised in 2-4 t) splits incoming fire into two lobes or a broken ring that passes either side; the defender slides back 0.3-0.6 block per blocked shot; the fire clears in 7-20 t; a counter can come out in 0-10 t. Evidence: B3, B4, B7, B8, B9-B11.
- **M9 Clash.** When two fire attacks meet: a spiky starburst at the contact point, 1-2 BH across, holding both colours (orange core and blue spikes when the colours differ). Projectile vs projectile: starburst 10-20 t, then both gone. Stream vs stream: held as long as both are fed (seen 40-55 t), the contact point drifting toward the weaker side, the stream tip bulging and flickering as it loses. Blue vs orange: a white flash 4-7 t at first contact. Fire vs water: the water wraps or meets the fire and the fire turns dark red and dies in 6-10 t, with a spiky water splash (no steam seen in these clips). Evidence: B2, B27, B28, B30, B32, B33, B36.
- **M10 Screen flash for near or heavy impacts.** When a heavy impact is within a few blocks of the viewer, or the viewer is the one hit: a near-full-screen fill in the attack's colour, 2-3 t for a light near hit, 6-13 t for a heavy hit; lightning release gets 2-3 t of pure white. This is how the show sells impact; I saw no clear camera shake. Evidence: B1, B4, B12, B14-B16, B18, B20, B21, B24, B36, B37.
- **M11 Dodge window.** Dodges start at or before the strike drawing and last 13-20 t (cartwheel 13 t, split drop, spin), so every attack needs a readable windup tell (glow at the limb, pose) of at least 6 t and players need a fast evade (side-step/roll 10-15 t). Evidence: B13, B17, B18, B20, B29, B35.
- **M12 Exchange rhythm.** At close range the fighters alternate attack, dodge/block, counter about every 10-13 t; at mid range one fighter keeps initiative for 3-4 strikes, then it flips. Design the costs/cooldowns so neither side can keep firing forever: e.g. fire fists cooldown 8 t is fine, but a 3-4 shot burst should cost enough chi to force a pause of about 20-40 t. Evidence: B9-B11, B14, B20, B22.

### NICE (seen once or twice, or style polish)

- **N1 Lightning set dressing.** Tint the whole scene teal (#328f9b range) from the start of the charge until the beam ends; pure white frame 2 t at release; the bolt crosses in 2-3 t and stays connected as a beam 20-30 t with branches redrawn every tick; windup 18-45 t with 2-3 bold white ribbon loops around the arms (not thin noise). On the redirected hit, flip the tint back to warm orange. Evidence: B24, B25, B37, B38.
- **N2 Radial burst defence.** A crossed-arm windup (13 t) then a burst of rays from the body that parts an incoming wave into a V for about 18 t. Evidence: B34.
- **N3 Stomp brace.** A dust ring under the planted foot 5-7 t before a heavy punch. Evidence: B12.
- **N4 Ground fire.** Ground flame sheets with a bold cell pattern; a ground-hugging rolling fireball with an orbit ring; burning lines left on the ground 20 t. Evidence: B18, B35.
- **N5 Layered dome explosion** with concentric shells (pale core, yellow, orange, dark rim). Evidence: B35.
- **N6 Scene lighting from the fire colour** (Zuko lit blue by Azula's attack). Evidence: B34.
- **N7 Scorch marks.** A burn mark on the hit body; a dark scorch ring on the ground. Evidence: B15, B18.
- **N8 Sound timing (low confidence).** Whoosh starting with the strike, crack/boom peaking about 4-6 t after a lightning release.
- **N9 Steam on fire-meets-water.** Not observed in these clips; only add it if another reference supports it.

## Our mod now (code and evidence read)

Code read: `src/main/java/com/avatarbending/ability/fire/FireFistsCurve.java`, `FireFists.java`, `FireFistsAnimation.java`, `FireProjectileVfx.java`, `FireLook.java`, `LightningCurve.java` (+ grep of `Lightning.java`, `LightningVfx.java`), constants of `FireStreamCurve`, `FireWhipCurve`, `FireballBarrageCurve`, `FlameShieldMath`, `entity/fire/FireProjectileConstruct.java` (hit code), `client/vfx/CameraShaker.java`, `primitive/vfx/CameraShake.java`, `primitive/VfxRamp.java`. Evidence sheets viewed: `docs/superpowers/evidence/fire/fire_fists_primary_full_beat.jpg`, `fire_stream_primary_full.jpg`, `lightning_primary_tap_beat.jpg`, `leg_forms_primary_tap.jpg`.

What already matches: fire fists tap speed 2.5 blocks/tick (`FireFistsCurve.TAP_SPEED`) and cooldown 8 t fit M2/M3; the tap jab's strike is 2 t after release (`FireFistsAnimation.STRIKE_SECONDS` 0.1 s); fire whip extend 3 t + hold 2 t (`FireWhipCurve`) is in the show's range; the leg forms crescent (`leg_forms_primary_tap.jpg`, ticks 19-23) is a bold arc with an orange rim, the closest thing we have to the show's look.

### Biggest differences in feel

1. **No hit reaction.** `entity/fire/FireProjectileConstruct.java` `hitEntity` (around lines 440-460) only deals damage and `setSecondsOnFire`; there is no stagger, launch arc, knockdown or down time, only vanilla's small hurt knockback. In `fire_stream_primary_full.jpg` (ticks 56-82) the two zombies stand inside the stream burning and do not move. Only BlazingRing, LegForms, FlameCharge and FlameShield add a push (`BlazingRingMath.SWEEP_KNOCKBACK` 0.6, `FlameShieldMath.DEFLECT_KNOCKBACK` 0.5). The show's best moments (B12, B16, B26, B38) are all about the target's reaction. Needs M6/M7.
2. **No clashes.** No class handles fire meeting fire or fire meeting water: grep finds no clash logic, and `FireProjectileConstruct.canHit` explicitly skips any `BendingConstruct`, so two fireballs fly through each other. In the show, clashes are the centrepiece of every duel (B32 and B33 alone are about 5 s of the final Agni Kai). Needs M9. The only defence is Flame Shield (`FlameShieldMath`: a 1.6-block disc living 60-120 t), a separate ability, not a quick 2-4 t guard that splits fire (M8).
3. **Impact is not sold on screen.** `primitive/vfx/CameraShake.java` shows `trauma^2`; the fire impulses are 0.08-0.3 (`FireLook.impact` gives `0.18 + 0.3p`, only when `heavy`, i.e. power above 0.6), so a typical heavy fire hit gives intensity about 0.03-0.23, which is at most about 0.5 degrees of yaw, decaying at 0.065 trauma per tick (gone in 3-7 t). There is no screen flash / fill overlay anywhere in `client/vfx` (I found no overlay class). The show uses 2-13 t frame fills and 2 t pure-white lightning frames instead (M10).
4. **Soft, glowy, white-hot look instead of bold flat shapes.** `VfxRamp.FIRE` is an additive ramp (white-yellow to orange to dark, alpha 0 at both ends) and `FireLook.impact` spawns 8-16 flame sprites + 8-18 sparks + 5-10 embers + 2-6 smoke per hit. On the sheets: the charged fire fist (`fire_fists_primary_full_beat.jpg`, tick 57) appears as a white lens-flare starburst; the fire stream is a long white-yellow glow with no darker rim, and its end is a mess of small flame sprites and vanilla fire blocks; the lightning release (`lightning_primary_tap_beat.jpg`, tick 21-23) is a soft white bloom with a thin bolt. The show's fire has a darker red-orange rim (#c14b11 to #af2809), 4 flat tones, 2-3 swirl strokes, and 3-8 bold sparks at most (M4, M5).
5. **Dead time between pose and fire, long recovery.** Charged fire fists: the fist glow ends at tick 50 and the blast appears at tick 57, with about 6 t of cock-back showing no fire (`FireFists.CHARGED_LAUNCH_DELAY_TICKS` = 8 t). Lightning tap: arcs at ticks 13-14, then about 6 t with nothing visible before the bolt at tick 21 (`Lightning.STRIKE_SECONDS` 0.4 s = 8 t cock-back after release). Fire stream: release at tick 47, nothing visible until about tick 53, the jet reaches the target at tick 56 (show: jet out in the same drawing as the arm, across the gap in 5 t). Recovery: `FireFistsAnimation.RELEASE_SECONDS` 1.0 s (20 t clip) vs the show's 4-6 t hold and next strike 8-13 t later. Needs M1.
6. **Lightning lacks scene treatment.** No scene tint or white frame; the charge arcs are thin and hand-local; windup is the generic 30 t charge plus 8 t cock (`LightningCurve`, `Lightning.STRIKE_TICKS`), the bolt is a travelling projectile at 4 blocks/tick, not a beam that stays connected 20-30 t. Needs N1.

## Sheets made (local only)

`scratchpad/ref/feel/fire/`: agni_pre, agni_ov, agni_0, agni_a..agni_l, zhao_ov, zhao_a, zhao_b, abbey_ov, abbey_a..c, iroh_az, iroh_az2, iroh_az3, cave_ov, cave_a..c, az_ov, az_a..az_e, ozai_a..c; colour sample frames in `px/`.
