# SDD ledger: creatures lane (wildlife and mounts)

Branch `lane-creatures` from `origin/dev` c747596 (2026-11-30, cloud session, Linux container).
Spec: `docs/superpowers/specs/2026-11-30-creatures-design.md`.
Plan: `docs/superpowers/plans/2026-11-30-creatures.md`.

## Resume point (2026-12-03, session_01RfGAoupDeimeWtFKV74td8, FINAL polish round, STOPPED after READY)
State: lane-creatures = origin/dev (batch 28) + final-round rows (8 commits 41b536dd..4f2d78d9): chase/fixed
follow camera for creature takes (CreatureTakes.Spec.follow, ShowcaseCamera.frameChase); bison fly/move chase
(WEAK: low altitude, rear only); bison calf 1.6x head, no arrow (PASS); ostrich horse move + jump-over-wall
(PASS); polar bear dog snow spray + SwimLift buoyancy, snow and swim takes (WEAK: snow take); eel hound head +
ride chase (WEAK: dives at t65); winged lemur translucent membranes, glide take, fetch framing (WEAK: small
glide, no apple visible); badgermole (earth entity) big round head, cream muzzle/chest, idle/calm/attack takes
(PASS; it has no dig); koi saturated patterns, top-down surface take (PASS). Rows updated in
final-review/world.md. ./gradlew test (2754, 0 failures) and runGameTestServer (1570/1570) green on 4f2d78d9,
no flakes seen.
Open findings (next session, if any): bison fly at 20+ blocks with a 3/4 front chase; polar bear dog snow take
from 3/4 front on snow only; eel hound ridden at the surface (SwimLift) and a turn before the wall, red flash at
spawn; lemur glide chase at 2 blocks and a visible apple in the fetch; older items from the previous resume
point (energybending, Lion Turtle camera) belong to other lanes now.
Note: in this container the work branch was `lane-creatures-final` (pushed to origin/lane-creatures); a stale
local `lane-creatures` was left untouched.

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
See spec section 5 (C-1 .. C-10). New rulings and deviations from the spec:
- C-11 Flying bison steering follows the rider's look (yaw and pitch) like vanilla horses, not A/D
  turning; A/D drift sideways. Cost if wrong: one method (`tickRidden`).
- C-12 Komodo rhino charge builds in 20 ticks (spec: 1.5 s). Recorded: at sprint speed 30 ticks
  carried it through typical targets before arming. Cost if wrong: one constant.
- C-13 Eel hound drops leather, not a new "slimy hide" item (one item fewer for no gameplay).
- C-14 A player-steered mount's server-side "is it moving" test uses its position one tick ago:
  its server velocity is zero and `xo` is reset before `aiStep` (found by the recorder; the
  rhino's charge never armed).
- C-16 One badgermole: the earth-gear lane's (coordinator ruling, dev 20:47). This lane's
  badgermole (06ef3d7: tunnelling mount, paving, debris clearing, BadgermoleLessonEvent, claw pick,
  6 ElevenLabs cues for 63 credits) was merged and then removed, because both registered
  `avatarbending:badgermole` and `badgermole_spawn_egg` (a startup crash). The credits are spent;
  the OGGs and code are recoverable from 06ef3d7 if the earth lanes want them.
- C-15 Koi circle through navigation, not the move control (vanilla fish move control acts only
  while a path is followed).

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
| Badgermole (branch `creatures-badgermole`) | REMOVED (C-16) | `BadgermoleEntity`: hearing via `BadgermoleVibrations` (footsteps, jumps, casts read from the VFX counter), temper warn -> charge, music (note block event, jukebox/note/goat-horn game events, playing jukebox re-check) -> tranquil 5 min, roots tame 1 in 4 only while tranquil, saddle, ridden 3 x 3 tunnelling (two slices per step, every 8 ticks, mobGriefing, earth matter via `EarthBlockTags`, never ores/block entities/unbendables/hardness >= 50, no drops), surface paving, debris clearing, wild passages that refill the old one; `BadgermoleLessonEvent` after 60 s of stillness (ruling C-4, nothing granted). 11 JUnit (`BadgermoleRulesTest`) + 1 loot test; 12 GameTests in batches `creatures_badgermole` and `creatures_badgermole_music` (music carries 16 blocks into neighbouring plots, so the two music tests run alone). 6 sounds, 63 credits, 0 retries; checked for format only. Claw + claw pick (iron-tier DiggerItem, tag `mineable/badgermole_claw`), biome modifiers (`#minecraft:is_mountain`; dripstone/lush caves), spawn rule y < 50, no sky. |
| T14 winged lemur | done (branch `creatures-lemur`) | `WingedLemurEntity` (vanilla `ShoulderRidingEntity`), `LemurGoals` (fetch fruit and ripe berry bushes, shoulder, wild leap), pure `GlideModel` (5 JUnit), wall climbing, shoulder layer on both player skins (`LemurOnShoulderLayer`), fruit in the mouth while fetching; 5 cues (25 credits, 0 retries; format checked only, nobody has listened); 7 GameTests (batch `creatures_lemur`); spawns cherry_grove + windswept_forest (weight 6) and jungle (weight 1), on grass, leaves or logs in the light; empty loot table (C-6); takes idle, move, fetch, shoulder |

| T17 ostrich horse | done | `CreatureMount` base on `AbstractHorse` (C-9); speed 0.30-0.36, jump 0.8-1.0; Earth Kingdom green saddle; feathers + leather |
| T18 polar bear dog | done | tamed with fish (1 in 3), x1.4 ridden speed on snow/ice, rides under water, bites what hurts its rider; pelt -> white wool |
| T19 komodo rhino | done | fire immune; sprint while ridden builds a charge (20 ticks), the ram deals 10 and throws back, 80-tick cooldown; horn drop |
| T20 eel hound | done | water mount on `FlightModel` with buoyant params; surface leap, dive, rider air topped up; amphibious AI |
| T21 mount sounds/tests/takes | done | 17 cues (128 credits, 0 retries); 7 mount GameTests + 3 eel GameTests; takes idle, move, ride (+ charge; eel swim/ride in a pool stage) |
| T23 turtle duck | done | ducklings ride the swimming mother (max 3), buoyant, bread/seed breeding, feathers; 4 cues (16 credits) |
| T24 koi | done | 4 patterns (red_white, gold, black_white, white_crown), ordinary koi only, schooling, bucket keeps the pattern, circling anchor (NBT `AnchorX/Y/Z`, `Radius`; `KoiEntity.setCirclingAnchor`, `isCircling`), drops nothing; 4 pond GameTests |
| Armadillo lion (branch `creatures-wild`) | done | `ArmadilloLionEntity` (Animal, CREATURE): by day it stalks survival players (a crouching one only within 6 blocks) and sheep/pigs/chickens/rabbits within 16 blocks, crouched low (stalk walk); 3.5-12 blocks off and in sight it roars (30 ticks), curls (10 ticks), then rolls as an armoured ball at 0.55 blocks/tick, homing gently: a hit deals 7 and a 1.2 knockback along the roll; the roll ends on a hit, a wall or after 50 ticks, it uncurls (12 ticks) and stalks again with a 160-tick roll cooldown, biting (6) when close. Curled = a synced flag + a transient +16 armor modifier (4 -> 20); the model hides the lion and shows a separate plated ball that spins. Whatever hurts it becomes its prey, day or night. Pure rules `ArmadilloLionRules`. 40 health. Drops 1-2 `armadillo_lion_plate` (16x16 from `item_textures.py`) and 0-2 leather. Spawns: desert, windswept gravelly hills, stony peaks (weight 2, solitary). 5 sounds. |
| Cat owl (branch `creatures-wild`) | done | `CatOwlEntity` (Animal + FlyingAnimal, AMBIENT): parrot-style `FlyingMoveControl` + `FlyingPathNavigation`. Night = day time 13000..23000 (`CatOwlRules`). By day it flies to the nearest leaf/log top and sleeps there (synced flag, eyelids bone), or on open ground after 200 ticks of not finding a perch; a blow wakes it for 200 ticks. At night it flies perch to perch (another tree, landing exactly on the top block; else a random spot in the air), rests 40-160 ticks between flights, hoots, and hunts rabbits, chickens and silverfish within 16 blocks (night only; a pounce of 4, which kills a rabbit or a chicken; 100-tick cooldown). Passive to players. Modelled at twice its size (2 texels per unit for the face) and scaled 0.5 by `CatOwlRenderer`. Drops 0-2 feathers. Spawns: taiga, old growth spruce taiga, dark forest, birch forest (on the tree tops: MOTION_BLOCKING heightmap). 5 sounds. |
| Spawn markers (branch `creatures-markers`) | done | `build_scripts/creatures/build_creature_markers.py` turns the earth/water/air marker sources into `data/avatarbending/creature_markers/<nation>_<template>.json`; `CreatureMarkers` (reload listener) spawns them per structure piece (rotation/mirror transform), once per start, from `CreatureSettlements`' tick. `CreatureSpawns` now also spawns any registered `avatarbending:` mob (badgermole). 7 JUnit + 3 GameTests (batch `creatures_markers`). |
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
  framed badly twice (mother inside a pillar, then in front of the camera); the third recording shows
  calf and mother side by side, the calf trotting to the front (`flying_bison_calf.jpg`).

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
- **Winged lemur** (`evidence/creatures/winged_lemur_*.jpg`, 4th recording; the 3rd crashed on a
  real fetch-goal bug, fixed). It reads as the show's winged lemur in the idle and shoulder takes:
  big round blocky head, very wide pink-lined ears, large green eyes in a black face mask, a small
  dark muzzle, white body with black bands over the back, black bands on the forearms, and a long
  ringed tail that curls up and sways; the eat one-shot (paws to the mouth, nibbling) and the head
  tilt are visible. On the shoulder it sits on the player's left shoulder at about head size, tail
  hanging down the back. The move take shows it standing on a six-block log, leaping, gliding down
  across the arena with arms out and the tail trailing straight, landing and hopping on. The fetch
  take shows it running to an apple, carrying it in its mouth (seen in a close crop) and stopping by
  the player; the dropped apple is mostly hidden behind the player's legs at that angle. Weaknesses:
  the head and body are boxy (Minecraft blocks, not the show's round shapes); the pupils read as
  vertical bars rather than round pupils; the spread membranes read only as a small pale fan below
  the arm from the recorded angle, not as a clear wing silhouette; the move and fetch takes are wide
  enough that the lemur is small in frame.

- **Nation mounts** (`evidence/creatures/{ostrich_horse,polar_bear_dog,komodo_rhino,eel_hound}_*.jpg`).
  Ostrich horse: reads clearly (feathered bird body with folded dark wings, cream breast, yellow
  three-toed legs, a horse's neck and head with a dark mane); call and kick play. Polar bear dog:
  white bear-dog with upright ears and a curled tail, blue Water Tribe saddle; small in the wide
  takes. Komodo rhino: armoured lizard-rhino with ivory horn, back plates, club tail and a red,
  gold-trimmed saddle; it looks more boar-like than lizard-like from the side because the sprawl of
  the legs does not show. The charge take shows the ridden rhino ramming a husk (log line + hit at
  tick 44), but the following camera then loses it behind the back wall. Eel hound: sleek blue eel
  body with fins and flippers swims in the pool; ridden, it swims, leaps out onto the rim and back;
  the framing of the ridden take is busy. Recording mistakes on the way: the first pool dug through
  the superflat bedrock and the rider fell out of the world; fixed and bedrock restored.
- **Turtle duck and koi**: the first swim take had the family submerged (staging aimed under the
  waterline and nothing made them float); with buoyancy added, the re-recording shows the mother
  floating with three ducklings riding her shell, turning in the pool (`turtle_duck_swim.jpg`). Koi: the four patterns circle their anchors and read from above, dimmed by the water.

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

- **Polish round (2026-12-01, branch creatures-wild-polish 96d48e3, 3 recordings, after the camera
  fix).** Armadillo lion: front and 3/4 now read fierce: the face sits inside a layered ruff that
  darkens at its edge, narrow amber eyes under a dark brow, broad muzzle, dark nose, fangs
  (`armadillo_lion_idle.jpg`); the roar's red mouth is small at take distance. The ball is now a
  clean drum of plate rings with a hub cap: rounder end-on but it reads as a wheel, not a curled
  animal (no better than before). From the side the mane is still one big brown plate. Cat owl:
  egg body wider than the head base with a pale barred bib (`cat_owl_perch.jpg`), head swivel,
  ears, whiskers intact; the folded wings hang out and down to the perch and read as crutch legs
  (a new defect).

- **Lion ball and owl wings (2026-12-01, session_01RfGAoumoYXddxHS3vBVKwf, 3 record rounds each).**
  Armadillo lion (`armadillo_lion_roar_roll.jpg`): the ball is now a round sphere (diameter 19) of
  staggered, tilted armour plates closed at the poles, a mane fringe and a paw pad at one seam; it
  grows out of the shrinking lion (tick 37), rolls with ground dust behind it (ticks 44-55) and opens
  back into the lion (tick 60). A viewer recognises "rolled into an armoured ball and rolls": PASS.
  Weak: the ball is small in the wide take, rather dark, the spin reads only in motion, the tail wrap
  and nose are not visible at take distance. Cat owl perch (`cat_owl_perch.jpg`): the folded wings
  now hug the egg body as narrow side panels, nothing reaches the perch: the "crutch legs" are gone,
  PASS; weak: from the front they read as dark side panels more than feathers. New take
  `creature:cat_owl:wings` (`cat_owl_wings.jpg`, owl held in flight, high 3/4): broad, long, barred
  wings out of the shoulders, deep downstroke, tips curling on the upstroke, then a steady glide:
  reads as owl wings, PASS; the four primary fingers read as stepped tips, the pale underside is
  hardly seen. Fly take (`cat_owl_fly.jpg`): now at noon (the owl startled awake, rules unchanged)
  and closer; spread wings visible in a few frames, the owl is still small and sits on the post for
  most of the take: weak evidence, the wings take carries the judgement.

## Open findings
- Hog monkey: monkey body fixed (00911cc2). Still: no climb or panic take; no natural spawn (spec has no
  biome); vanilla pig sounds; tail hidden in the idle 3/4 camera.
- Koi: cause = biome water colour tints the translucent water top. Pale-water stage biome `koi_pond`
  (data only) removed the blue, but the koi are still dim and the floor does not show.
- Komodo rhino: horn is a straight spike, side dark; seat height 1.05 judged by eye.
- VfxRamp gained SPIRIT_DUSK (wire id 22) for the spirit koi glow (vfx toolkit file, append-only).
- Lion Turtle: island scale (render scale 12, ~130 blocks) and pale face fixed. Still: the head hides
  the island from the front camera, mane brown, tail hidden, legs blocky; in deep ocean the legs float.
- Spirit koi: the black koi trails a dark grey smoke cloud that reads as dirt (use a soft dark-blue
  glow); pond is a cross-shaped square; koi render at 2x their hitbox.
- Energybending: crisp columns, 2.75 s channel, header fixed (7ea900fb). Still: thumb to forehead
  does not read, orange looks pinkish, no target slump.
- Bison slam: the bison does not turn to the target, the take calls the slam directly (not via the
  defend-owner goal). Rhino charge: rhino at the frame edge, short run-up (rider client resets start).
- Armadillo lion ball: fixed (sphere); still small/dark in the wide take, spin readable only in motion.
- Cat owl: wings fixed; the fly take keeps the owl small and perched most of the time (needs a
  chase camera); primary fingers read as stepped tips.
- Markers (and settlement rows) spawn when a player is within ~48 blocks of a start; a marker in a
  big structure (summit temple) can fall in a chunk that is not loaded yet. Not seen to fail; watch it.
- Every creature's body made of stacked slabs reads as stepped from the side (bison, badgermole).
- The mount, eel and turtle duck takes need a re-recording pass with tighter framing.
- Lemur: vanilla ticks every-tick goals on odd ticks without `canContinueToUse`; the fetch goal
  now guards for a finished delivery (crashed the recorder once). The fetch GameTest passed before
  the fix only by tick parity; no test forces that parity.

## CreatureSpawns API
Other lanes spawn creatures through `com.avatarbending.entity.creatures.CreatureSpawns` (works in a
`WorldGenRegion` during structure placement and at runtime):

```java
static List<Mob> spawn(ServerLevelAccessor level, BlockPos pos, ResourceLocation entityId, int count, CompoundTag options)
static List<Mob> spawnFromJson(ServerLevelAccessor level, BlockPos pos, JsonObject marker) // {"id": "...", "count": n, ...options}
static Set<ResourceLocation> species()   // every entity type in CreatureEntities; unknown ids -> empty list + warning
```

Option keys (all optional; JSON accepts snake_case or CamelCase): `Babies` (int, how many of the
count are young), `Saddled` (bool, saddled but wild: mounts, bison, eel hound), `Persistent` (bool,
default true), `Radius` (int, default 2), `KoiPattern` (`red_white`, `gold`, `black_white`,
`white_crown`), `Circle` (bool) + `CircleRadius` (double, default 2.5) for koi.

`CreatureSettlements.SETTLEMENTS` (structure id -> entries) populates settlements when a player first
comes within 48 blocks (own saved data); caldera town has three komodo rhinos (one saddled). Other
lanes append rows. GameTest seam: `CreatureSettlements.populate(level, startKey, box, structureId)`.

Besides `species()`, `spawn` accepts any other registered `avatarbending:` entity type that is a Mob
(spawned with defaults, options it does not understand ignored; the earth lane's badgermole). Other
namespaces (`minecraft:cow`) still give an empty list and a warning.

### Spawn markers for a structure template
Add the marker to the world lane's source file (earth `creature_spawns/<template>.json`, water
`npc_points.json` role `creature:<species>` or `creature:koi_anchor r=N`, air `air_npc_spawns/*.json`
`creatures`), then run `python3 build_scripts/creatures/build_creature_markers.py` (`--check` verifies
the committed output) and commit `data/avatarbending/creature_markers/*.json`. Each marker is
`{"id": "avatarbending:<species>", "x", "y", "z", "count", + option keys}` in template-local feet
positions; the loader `CreatureMarkers` rotates them with each jigsaw piece (name matched like
`SettlementPopulator`) and spawns them once per structure start when a player comes within 48 blocks
(`CreatureSettlements` tick; key `markers:<structure>@<chunk>` in its saved data). Mappings: calf ->
`flying_bison` with `babies`, `koi_anchor r=N` -> koi `circle` + `circle_radius` (count 3), tame flags are
dropped (wild creatures, never saddled). GameTest seam: `CreatureMarkers.populate(level, onceKey, pieces)`.

## Lane-creatures-d 2026-12-03 (resume point)
- Eel hound ride: PASS (eel_hound_ride_d.jpg). Ruling: a ridden eel hound without descend floats back to the surface (SwimLift.eelLift) - cost if wrong: a rider must hold descend to stay deep.
- Bison calf: own model (flying_bison_calf.py), WEAK near PASS (flying_bison_calf_d.jpg). Open: pig-like nose pad, stick-like tail side-on, legs merge.
- Lemur glide: kite membranes + preview_pose.py, WEAK (winged_lemur_glide_d.jpg). Open: camera too far and behind; next a camera straight below at ~1.8 blocks.
- Round caps used: calf 2, glide 2, ride 1.
