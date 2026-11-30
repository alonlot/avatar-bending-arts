# SDD ledger: creatures lane (wildlife and mounts)

Branch `lane-creatures` from `origin/dev` c747596 (2026-11-30, cloud session, Linux container).
Spec: `docs/superpowers/specs/2026-11-30-creatures-design.md`.
Plan: `docs/superpowers/plans/2026-11-30-creatures.md`.

## Resume point
Milestone 2 (flying bison) built, tested and recorded (commit after e6f5cce). Next: milestone 3,
winged lemur and badgermole (sub-agents in worktrees, see "Sub-agents"), then the mounts.

## How to work on a creature
- Model/texture/animations: `python3 build_scripts/creatures/<species>.py` (uses `creature_model.py`);
  never edit the generated `client/creatures/model/*ModelGeometry.java` / `*Animations.java`.
- Sounds: add cues to `CreatureSoundCatalog` and `generate_creature_sounds.py` CUES, then
  `ELEVENLABS_KEY_VIA_PROXY=1 CREATURE_SFX_CACHE=<scratch>/sfx python3 build_scripts/creatures/generate_creature_sounds.py <one cue>`
  first, then without arguments (it never regenerates a successful cue).
- Recorder: `build_scripts/showcase/run_showcase.sh creature:<species>[:<action>]` (takes defined in
  `showcase/CreatureTakes.java`, staged by `showcase/CreatureStage.java`); output under
  `run/showcase/creature_<species>/`.
- Gradle builds take `flock $SCRATCH/gradle.lock` (at most two builds per container).

## Rulings
See spec section 5 (C-1 .. C-10). New rulings are appended here.

## Status per task
| Task | State | Notes |
|---|---|---|
| T1 spec | done | |
| T2 plan + ledger | done | |
| T3 model pipeline | done | `creature_model.py`: skyline UV packer, Java geometry + keyframes, 3D-field painter |
| T4/T5 registries, client | done | `CreatureRegistries` (one line in AvatarBending), `CreatureClient`, descend key X |
| T6 FlightModel | done | 9 JUnit |
| T7-T9 flying bison | done | bonding, keyed whistle (one call added in `BisonWhistleItem.use`), saddle, 4 seats, ridden flight, call goal, herd/graze/rest/sky-flight, tail slam, fur shedding |
| T10 sounds | done | 9 cues, 91 credits, 0 retries; checked for format and level only (no audio device here, nobody has listened) |
| T11 GameTests | done | 14 bison GameTests; full suite 640/640 green on e6f5cce |
| T12 recorder takes | done | `creature:<species>[:<action>]`; camera subject + per-take framing; ridden takes press the real keys |
| T13 spawns | done | biome modifier: jagged/frozen/stony peaks, windswept hills, meadow; y >= 90, sky, solid ground |
| Badgermole (branch `creatures-badgermole`) | done | `BadgermoleEntity`: hearing via `BadgermoleVibrations` (footsteps, jumps, casts read from the VFX counter), temper warn -> charge, music (note block event, jukebox/note/goat-horn game events, playing jukebox re-check) -> tranquil 5 min, roots tame 1 in 4 only while tranquil, saddle, ridden 3 x 3 tunnelling (two slices per step, every 8 ticks, mobGriefing, earth matter via `EarthBlockTags`, never ores/block entities/unbendables/hardness >= 50, no drops), surface paving, debris clearing, wild passages that refill the old one; `BadgermoleLessonEvent` after 60 s of stillness (ruling C-4, nothing granted). 11 JUnit (`BadgermoleRulesTest`) + 1 loot test; 12 GameTests in batches `creatures_badgermole` and `creatures_badgermole_music` (music carries 16 blocks into neighbouring plots, so the two music tests run alone). 6 sounds, 63 credits, 0 retries; checked for format only. Claw + claw pick (iron-tier DiggerItem, tag `mineable/badgermole_claw`), biome modifiers (`#minecraft:is_mountain`; dripstone/lush caves), spawn rule y < 50, no sky. |
| Armadillo lion (branch `creatures-wild`) | done | `ArmadilloLionEntity` (Animal, CREATURE): by day it stalks survival players (a crouching one only within 6 blocks) and sheep/pigs/chickens/rabbits within 16 blocks, crouched low (stalk walk); 3.5-12 blocks off and in sight it roars (30 ticks), curls (10 ticks), then rolls as an armoured ball at 0.55 blocks/tick, homing gently: a hit deals 7 and a 1.2 knockback along the roll; the roll ends on a hit, a wall or after 50 ticks, it uncurls (12 ticks) and stalks again with a 160-tick roll cooldown, biting (6) when close. Curled = a synced flag + a transient +16 armor modifier (4 -> 20); the model hides the lion and shows a separate plated ball that spins. Whatever hurts it becomes its prey, day or night. Pure rules `ArmadilloLionRules`. 40 health. Drops 1-2 `armadillo_lion_plate` (16x16 from `item_textures.py`) and 0-2 leather. Spawns: desert, windswept gravelly hills, stony peaks (weight 2, solitary). 5 sounds. |
| Cat owl (branch `creatures-wild`) | done | `CatOwlEntity` (Animal + FlyingAnimal, AMBIENT): parrot-style `FlyingMoveControl` + `FlyingPathNavigation`. Night = day time 13000..23000 (`CatOwlRules`). By day it flies to the nearest leaf/log top and sleeps there (synced flag, eyelids bone), or on open ground after 200 ticks of not finding a perch; a blow wakes it for 200 ticks. At night it flies perch to perch (another tree, landing exactly on the top block; else a random spot in the air), rests 40-160 ticks between flights, hoots, and hunts rabbits, chickens and silverfish within 16 blocks (night only; a pounce of 4, which kills a rabbit or a chicken; 100-tick cooldown). Passive to players. Modelled at twice its size (2 texels per unit for the face) and scaled 0.5 by `CatOwlRenderer`. Drops 0-2 feathers. Spawns: taiga, old growth spruce taiga, dark forest, birch forest (on the tree tops: MOTION_BLOCKING heightmap). 5 sounds. |
| Wild creatures: tests, sounds, takes | done | 11 JUnit (`WildCreatureRulesTest`) + 1 loot JUnit; 5 GameTests (`WildCreatureGameTests`), each time-setting or player-adding test in a batch of its own (`creatures_wild_lion_roll`, `_lion_sneak`, `_owl_cycle`, `_owl_hunt`; the day time is level-wide and the lion sees into neighbouring plots) and they put the clock back. 10 sounds, 77 credits (one cue first, then nine), 0 retries; checked for format and level only (nobody has listened). Takes `creature:armadillo_lion:{idle,roar_roll,move}`, `creature:cat_owl:{perch,sleep,fly}` (owl takes staged on a spruce log + leaf post; the fly take at day time 13000, a second post 8 blocks off). |

## Evidence judgements
- **Flying bison** (`evidence/creatures/flying_bison_*.jpg`, 3rd recording). First recording was a
  grey brick: dim fur, hard box body, tiny head, a jaw wedge sticking out, a plank tail, an
  invisible arrow. Rebuilt with a six-slab superellipse body, a 30-unit round head with flush jaw,
  nose pad and brow fur, a thick paddle tail, a wide arrow from tail tip to forehead, near-white fur
  and darkened slab ledges. Now: it reads as a show-style flying bison from the front and in the
  ridden flight (face, arrow, saddle, rider on the head with reins, legs tucked, tail strokes).
  Weaknesses that remain: the body is still visibly stepped from the side; the fringe reads as thin
  strands rather than thick shag; the wide takes (move, fly) are far away and small. Calf take was
  framed badly twice (mother inside a pillar, then in front of the camera); fixed in staging, not yet
  re-recorded.

- **Badgermole** (`evidence/creatures/badgermole_*.jpg`, 3rd recording; the dig take re-recorded a
  4th time). First recording: a small head lost in front of a log-stack body, dark slab ledges
  like barrel bands, camera on the flank; the dig camera saw only the long side of a ridge, and an
  ore placed dead centre stopped the mount in the tunnel mouth. Rebuilt: a bigger wedge head with
  broad white side masks (no eyes), the white-between-black stripe running from the snout over the
  head and down the back to the stubby tail, pink nose, ivory three-claw forepaws, seven slabs with
  softer ledges; the dig wall is bored from behind. Now: from the front three-quarter it reads as a
  show-style badgermole (massive, blind, brown, striped, masked, big claws) (`badgermole_closeup.jpg`).
  The tranquil take shows the head and body sway beside a playing jukebox; the warn take shows a clear
  rear-up on the hips toward a walking villager; the dig take shows a 3 x 3 tunnel opening in a stone
  wall with the ore left in the tunnel's upper edge, the mount boring out through the arena's back
  wall and paving a dirt path on the grass behind it. Weaknesses: the body is still visibly stepped
  (like the bison); the raised forelegs in the rear-up are small on screen; the dig camera passes
  inside the wall for about 1.5 s; the rider's head clips the 3-high tunnel roof; no music-note
  particles were visible in the tranquil frames; the warn stand-in is a villager (a scripted
  `warn()`), because the recorder's player is the camera.

- **Armadillo lion** (`evidence/creatures/armadillo_lion_*.jpg`, 4th recording). First cut in the
  preview was a table on stilts with a flat mane wall; rebuilt with a deep chest, haunches, a mane of
  five stacked layers round a broad face, and five arched plate bands (crown, shoulder steps, flank
  skirts) from behind the shoulders to the rump, ending in a stubby ringed tail. Recording 1 had the
  camera behind the arena wall and the husk flung over it (knockback plus an extra lift); recording 2
  showed the lion stuck in its tucked pose after the roll (a one-shot keyframe animation holds its
  last frame while its state runs: the curl state is now stopped when the phase changes), and the
  first tuck threw the legs out sideways (legs hang from the base, not the body; the tuck now only
  lifts and folds them). Now: from the side and three-quarter it reads as a show-style armadillo
  lion (big brown mane, sandy lion body, brown-grey bands over the back), and the attack reads in
  order: head up and jaw wide (roar), head tucked, a rolling plated ball raising dust, the husk hit
  and thrown, the lion unrolling, stalking low and biting (`armadillo_lion_roar_roll.jpg`); the move
  take shows the walk turning into the crouched stalk with the head down (`armadillo_lion_move.jpg`).
  Weaknesses: the ball is a stacked-slab barrel with a ringed hub, more wheel than curled animal; the
  face is cute rather than fierce (a block muzzle, small eyes, a grey brow plate that reads as a
  visor); the curl-to-ball swap is a cut, not a morph; the roar has no breath/dust effect.
- **Cat owl** (`evidence/creatures/cat_owl_*.jpg`, 3rd recording of the fly take). At 1 texel per
  unit the eyes were two texels and read as black bars, so the owl is modelled at twice its size and
  rendered at half. Now: front-on it reads as a cat owl (tabby-barred grey-brown, pointed ears with
  black tufts, big yellow slit-pupil eyes in a pale facial disc, pink nose, whiskers, barred chest,
  ringed cat tail hanging below the perch); the perch take shows the owl's head swivelling to look
  straight backward one way, then the other (`cat_owl_perch.jpg`); asleep the lids close and the
  head sinks (`cat_owl_sleep.jpg`); at dusk it takes off with spread barred wings, crosses to the
  second post, lands on it, sits, and flies back (`cat_owl_fly.jpg`). The first fly recording hovered
  over the far post forever (re-aiming the move control every tick keeps it in no-gravity; it now
  drops onto the perch once right over it). Weaknesses: the body is a box from the front (the round
  owl silhouette is lost behind the cat face); the flying owl is small in the wide shot and the dusk
  frames are dark; the pounce animation is defined but no take shows a hunt.

## Open findings
(none yet)
