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
| T14 winged lemur | done (branch `creatures-lemur`) | `WingedLemurEntity` (vanilla `ShoulderRidingEntity`), `LemurGoals` (fetch fruit and ripe berry bushes, shoulder, wild leap), pure `GlideModel` (5 JUnit), wall climbing, shoulder layer on both player skins (`LemurOnShoulderLayer`), fruit in the mouth while fetching; 5 cues (25 credits, 0 retries; format checked only, nobody has listened); 7 GameTests (batch `creatures_lemur`); spawns cherry_grove + windswept_forest (weight 6) and jungle (weight 1), on grass, leaves or logs in the light; empty loot table (C-6); takes idle, move, fetch, shoulder |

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

## Open findings
- Lemur: vanilla ticks every-tick goals on odd ticks without `canContinueToUse`; the fetch goal
  now guards for a finished delivery (crashed the recorder once). The fetch GameTest passed before
  the fix only by tick parity; no test forces that parity.
