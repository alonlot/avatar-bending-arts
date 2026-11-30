# Plan: creatures lane (wildlife and mounts)

Spec: `docs/superpowers/specs/2026-11-30-creatures-design.md`. Ledger:
`docs/superpowers/sdd/creatures/progress.md`. Branch `lane-creatures`.

Every task ends with: compile, the task's JUnit and GameTests green, generated assets committed,
the ledger updated. Every creature task also ends with recorder evidence (milestone level).

## Milestone 1: spec and plan
- T1 Spec addendum, rulings C-1..C-10, roster with biomes and settlement use.
- T2 This plan; ledger with resume point; coordinator message with the spawn requests to the
  world lanes.

## Milestone 2: shared framework and flying bison
- T3 **Model pipeline.** `build_scripts/creatures/creature_model.py`: a bone/box model description
  that (a) writes `client/creatures/model/<Name>ModelGeometry.java` (`createBodyLayer()` with
  `CubeListBuilder`/`PartPose`), (b) paints the box-UV texture net with per-face painters (fur,
  gradient, markings, noise) and writes `textures/entity/creatures/<name>.png`, (c) writes a debug
  UV map. JUnit: generated geometry compiles and every box fits the texture.
- T4 **Registries.** `CreatureEntities`, `CreatureItems` (spawn eggs, materials), `CreatureSounds`,
  `CreatureRegistries.register(modBus)` (one line in `AvatarBending`), lang block, creative tab
  entries through `BuildCreativeModeTabContentsEvent`, attributes event, spawn placements.
- T5 **Client.** `CreatureRenderers` (mod bus, client only), the descend key, `RiderInput`
  (client-filled rider input holder; GameTests set it directly).
- T6 **FlightModel** (pure): velocity step from input (forward, strafe/turn, up, down, look pitch),
  cruise/climb/dive/hover-sink limits, landing detection. JUnit.
- T7 **Flying bison entity**: stats, herd AI (follow herd leader, graze, rest, daytime circling
  flights, dusk landing), calf growth, fur shedding, fruit feeding, Bonding (trust, one living bond
  per player, whistle keying and granting), saddle (synced flag + layer), seats (driver on the head,
  3 saddle seats), ridden ground walk and flight (FlightModel), flying flag derived from motion,
  tail shockwave defence, no fall damage, loot table (fur only).
- T8 **BisonBond** saved data (owner -> bison uuid, dimension, last position; updated every 5 s
  and on unload) and the whistle call: loaded -> `CalledGoal` flies to the player; far or unloaded
  -> placed 40 blocks away high in the sky and flies in; other dimension -> refused with a message.
  One-call edit in `BisonWhistleItem.use`.
- T9 **Bison model, texture, animations** (idle, walk, run, takeoff, fly, glide, land, rest,
  tail slam, calf hop) and the saddle layer.
- T10 **Sounds**: generator `build_scripts/creatures/generate_creature_sounds.py` (fire-script
  discipline, ELEVENLABS_KEY_VIA_PROXY=1, one cue first), manifest, `sounds.json` entries, test
  oracle `CreatureSoundAssetsTest`. Bison cues first.
- T11 **GameTests**: bonding keys the whistle and is one per player; whistle calls only the keyed
  bison; a far bison is brought near; saddle enables 4 seats; owner-only driving; flight step climbs
  with jump, sinks with descend, lands on ground; fur shedding; loot has no meat; spawn rules.
- T12 **Recorder creature takes** (append-only): target `creature:<id>` and `creatures`; stage
  spawns the creature on the arena; takes `idle`, `move` (walks a path), `fly` (bison: scripted
  takeoff, circle, land), `ride` (the caster mounts and the director drives with real key input).
  Evidence JPEGs under `docs/superpowers/evidence/creatures/`.
- T13 Biome modifiers for the bison. Milestone: test + GameTests green, merge dev, push, report.

## Milestone 3: winged lemur and badgermole
- T14 Lemur entity (`ShoulderRidingEntity`), taming, sit, follow, glide/flap movement, fetch fruit
  goal, shoulder layer on the player renderer, model/texture/animations, sounds, GameTests (tame,
  fetch delivers fruit to owner, shoulder hop), spawns.
- T15 Badgermole entity: vibration hearing, territorial warning/attack, music pacification
  (jukebox, note block, goat horn events), taming with roots, saddle and tunnelling mount, surface
  paving, debris clearing, wild tunnel reshaping, the lesson tracker + `BadgermoleLessonEvent`,
  claw drop + claw pick item, model/texture/animations, sounds, GameTests (still player is not
  heard; music pacifies; ridden tunnelling digs only earth matter and never ores; lesson fires after
  60 s of stillness and resets on movement), spawns.
- T16 Evidence takes, milestone report.

## Milestone 4: the four nation mounts and the eel hound
- T17 `CreatureHorse` base over `AbstractHorse` (our model, stats per species, no vanilla
  variants/markings), ostrich horse.
- T18 Polar bear dog (fish taming, snow speed, swim, defend rider).
- T19 Komodo rhino (sprint charge ram, fire immunity, magma).
- T20 Eel hound (water mount, surface leap, dive, rider air).
- T21 Models/textures/animations/sounds/loot/spawns for each; GameTests (tame, saddle, ride speed
  modifiers, charge damage, swim speed), evidence takes, milestone report.

## Milestone 5: wild and ambient fauna
- T22 Armadillo lion (stalk, roar, roll attack with armor while curled).
- T23 Turtle duck (ducklings on the shell, bread following/breeding).
- T24 Koi (schooling, bucket, patterns, circling anchor).
- T25 Cat owl (night flight, day perching, hunting).
- T26 Hog monkey if time remains.
- T27 GameTests, evidence takes, final report.

## Concurrency
At most two Gradle builds at once in this container. Builds take a shared `flock` on
`$SCRATCH/gradle.lock`; sub-agents get one creature each and the same lock.
