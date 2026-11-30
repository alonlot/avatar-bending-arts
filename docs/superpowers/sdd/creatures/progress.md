# SDD ledger: creatures lane (wildlife and mounts)

Branch `lane-creatures` from `origin/dev` c747596 (2026-11-30, cloud session, Linux container).
Spec: `docs/superpowers/specs/2026-11-30-creatures-design.md`.
Plan: `docs/superpowers/plans/2026-11-30-creatures.md`.

## Resume point
Milestones 2-4 done on `lane-creatures`: flying bison, winged lemur, badgermole (both merged from
sub-agent branches), the nation mounts (ostrich horse, polar bear dog, komodo rhino, eel hound),
and part of milestone 5 (turtle duck, koi). In progress: armadillo lion and cat owl on a sub-agent
branch `creatures-wild`. After that: merge it, full test + GameTests, merge origin/dev, report.
Stretch (not started): hog monkey.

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

## Open findings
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
