# Creatures of the four nations: design addendum

Lane `lane-creatures`, branch from `dev` (2026-11-30). This addendum extends the master spec and
the four element specs. It does not change them. Where an element spec already describes an animal
(air: flying bison, winged lemur, Bonding Day, bison whistle; earth: badgermoles; water: Spirit
Oasis koi), this document only adds the parts the element spec leaves open. The dragons of the Sun
Warrior rite belong to the fire lane (`lane-fire`) and are not in this roster.

## 1. Principles

- **Species, not characters.** Every creature is a species of the show's world (a flying bison, a
  winged lemur). No entity, item, variant or text uses the name of a character's animal.
- **Original art in the show's style.** The show's animals are hybrids of two real animals with a
  clear, simple silhouette, a soft palette and big readable shapes. Our models are layered vanilla
  `ModelPart` boxes, textured by committed Python/Pillow generators, with flat fills, soft painted
  shading and a few strong markings (the bison's arrow, the badgermole's stripes, the lemur's black
  face). No texture is copied or traced.
- **Every creature has a job.** A creature ships only with real gameplay: a mount, a companion, a
  teacher, a hazard, a resource or a spirit-world consequence. Ambient fauna exists to make each
  nation's land read as that nation, and each still drops or does something.
- **Vanilla animation system.** Models are `HierarchicalModel`s animated with vanilla
  `AnimationDefinition` keyframes (`KeyframeAnimations`, `AnimationState`, `animateWalk`), the
  system the camel, frog, sniffer and warden use. Ruling C-1 below.

## 2. Final roster

| # | Species | Nation | Role | Wild spawn (biomes) | Settlement use |
|---|---|---|---|---|---|
| 1 | **Flying bison** | Air | flying mount, bonded companion, whistle call | herds of 2-4 (one calf) on `#minecraft:is_mountain` peaks: `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `windswept_hills`, `meadow`; weight low | air temple **bison pen** (Bonding Day herd of calves), stables |
| 2 | **Winged lemur** | Air | companion: follows, glides, rides the shoulder, fetches fruit | `cherry_grove`, `windswept_forest`, `jungle` (rare) | air temple orchards and roofs |
| 3 | **Badgermole** | Earth | blind tunnelling giant; earthbending teacher (neutral jing); tamed by music; tunnelling mount | underground (y < 50, no sky) under `#minecraft:is_mountain`, `dripstone_caves`, `lush_caves` | badgermole cavern (master gate), Earth Rumble ring |
| 4 | **Ostrich horse** | Earth | fast mount, high jump | `plains`, `sunflower_plains`, `meadow`, `savanna` (edge) | walled town stables, Ba Sing Se outer ring |
| 5 | **Polar bear dog** | Water | snow mount, fast on snow and ice, swims, defends its rider | `snowy_plains`, `snowy_taiga`, `ice_spikes`, `snowy_beach`, `frozen_river` | Southern village and ice city kennels |
| 6 | **Eel hound** | Water | sea mount: very fast swimmer, slow on land, can dive | `cold_ocean`, `frozen_ocean`, `deep_frozen_ocean`, `deep_cold_ocean` | ice city canals and docks |
| 7 | **Komodo rhino** | Fire | heavy cavalry mount; mounted charge rams and knocks back; fire immune | `badlands`, `wooded_badlands`, `eroded_badlands`, `savanna_plateau` | caldera town stables, fire army camps |
| 8 | **Armadillo lion** | Earth (wild) | dangerous predator: stalks, roars, curls into an armoured ball and rolls at prey | `desert`, `windswept_gravelly_hills`, `stony_peaks` (rare, solitary) | none (a threat on the roads) |
| 9 | **Turtle duck** | all | passive pond bird; ducklings ride on the mother's shell; feeding with bread | `river`, `swamp`, `cherry_grove`, `flower_forest`, `plains` ponds | palace ponds, temple ponds, Ba Sing Se gardens |
| 10 | **Koi** | Water / Air | temple-pond fish; two moon/ocean patterns that can circle an anchor | `river` (rare), and rivers that cross `cherry_grove` and `flower_forest` | air temple koi ponds; Spirit Oasis pair (water world lane places them) |
| 11 | **Cat owl** | all | nocturnal ambient flier: perches, hoots, hunts small prey at night | `taiga`, `old_growth_spruce_taiga`, `dark_forest`, `birch_forest` | none |
| 12 | **Hog monkey** (stretch) | Earth | ambient tree-dwelling forager; steals food from chests left open nearby | `jungle`, `bamboo_jungle` | none |

Not in the roster: the dragons (fire lane), spirits (NPC/Avatar lane), and named canon animals.

## 3. Per-species design

Size is the `EntityType` hitbox (width x height, blocks). Health in half-hearts.

### 3.1 Flying bison (air)

- **Look.** Air spec section 7: six legs, three toes per foot, shaggy white fur, flat broad
  manatee-like tail, two short horns, brown eyes, a **brown arrow along the back from the tail tip to
  the forehead**. Adult 3.4 x 2.6, calf 1.4 x 1.1 (scale 0.4 with a larger head ratio). Thick fur
  fringe boxes along the flanks and the brow; the fringe moves with a slow secondary sway.
- **Stats.** Adult 80 health, armor 4, ground speed 0.18, flight speed 0.55 blocks/tick cruise.
  Takes no fall damage. Knockback resistance 0.8.
- **Wild behaviour.** Grazes, wanders in herds (follows the herd's oldest adult), lies down to rest,
  takes off and circles the peak in the day, lands at dusk. Calves stay near an adult. Never hostile.
  Sheds **bison fur** every 6-10 in-game minutes (like a chicken's egg); bison fur crafts to white
  wool and to the temple's woven carpet. Killed: drops 1-3 bison fur only, **no meat** (ruling C-6).
- **Bonding Day** (air spec section 8). Feed a calf or a wild adult its favourite fruit (apple,
  melon slice, sweet berries, any fruit pie; a calf needs 3, a wild adult 10). Hearts show trust.
  At full trust it **bonds**: owner = the player, and the bison whistle in the player's inventory is
  keyed to it (`BondedBison` UUID, already reserved by the air lane); a player without a whistle is
  given one, keyed. **One living bond per player**: a second bonding is refused while the first
  bison lives (a one-time choice). A bonded calf grows to an adult in 2 in-game days.
- **Saddle.** Use a saddle on a bonded adult: the bison wears the show-style saddle (a broad leather
  saddle with a brass-trimmed rim and reins to the horns), rendered as a layer. Without it, only the
  owner can ride bareback on the head (driver seat only).
- **Riding.** Up to 4 riders when saddled: the driver on the head with the reins, 3 passengers in
  the saddle. Only the owner drives; other players can ride as passengers.
- **Flight controls** (driver). W/S forward/back, A/D turn, **jump** = take off, then climb;
  **descend key** (new key, default `X`) = sink; looking up or down while moving forward climbs or
  dives. Release everything = hover with a slow sinking glide and a lazy tail beat. Touching the
  ground while sinking lands. Pure flight physics in `FlightModel` (unit-tested).
- **Whistle call** (air spec line 387, 416-418). Blowing the keyed whistle calls **that** bison and
  no other: if loaded anywhere in the same dimension, it takes off and flies to the player; if it is
  further than 128 blocks or its chunk is not loaded, it is brought to within 40 blocks of the
  player behind cover of the sky (it arrives flying in, not popping in at the feet); another
  dimension: it follows on the next call made in its dimension (ruling C-5). The whistle stays near
  silent (air lane ruling); the bison answers with a far-off low groan.
- **Tail shockwave** (air spec "the tail can throw a shockwave"). A bonded bison whose owner is hurt
  by a mob within 16 blocks slams its tail: a cone of wind that knocks back mobs (no damage to
  players unless they hurt the owner). Cooldown 10 s. Also the "attack" animation.
- **Animations.** idle (breathing, ear and tail flick), walk (six-leg wave gait), run, takeoff,
  fly (slow deep tail strokes, legs tucked and paddling), glide, land, lie down, tail slam, calf
  play-hop.
- **Sounds.** low warm groan (ambient), soft grumble (calf), hurt, death, takeoff whoosh, tail slam,
  distant answer to the whistle.

### 3.2 Winged lemur (air)

- **Look.** Air spec: membrane wings on the arms, black face, large green eyes, mostly white fur with
  black stripes (rings on the tail), two very wide long ears. 0.5 x 0.6.
- **Behaviour.** Wild: climbs and leaps between trees, glides down from heights, flaps briefly
  (cannot sustain climbing flight for long). Tamed with fruit (apple, sweet berries, melon slice,
  fruit pie: 1 in 3 chance per fruit). Tamed: follows, sits on command (use with empty hand),
  **rides the owner's shoulder** like a parrot (rendered by our own player layer), and **fetches
  fruit**: every few seconds a tame, not sitting, not on the shoulder lemur looks for fruit item
  entities and ripe sweet berry bushes within 12 blocks, glides to them, takes or harvests them and
  drops them at the owner's feet. 12 health. Drops nothing when killed (ruling C-6).
- **Animations.** idle (ear twitch, tail curl), hop/walk, glide (wings spread), flap, perch on
  shoulder, eat.
- **Sounds.** chitter (ambient), happy trill (fed, fetch delivered), screech (hurt), death.

### 3.3 Badgermole (earth) - SUPERSEDED

Coordinator ruling (dev merge log, 2026-11-30 20:47): the earth-gear lane's
`EarthEntities.BADGERMOLE` is the one badgermole; this lane does not build one. The design below
was built once (branch `creatures-badgermole`, commit 06ef3d7: tunnelling mount, surface paving,
debris clearing, `BadgermoleLessonEvent`, claw pick, 6 sounds) and removed again; it is kept here
and in git history as a source for the earth lanes.

- **Look.** Earth spec: enormous, blind, brown fur, one white stripe between two black ones down the
  back, white mask-like patches on the face, huge digging claws, no visible eyes. 2.4 x 1.8.
- **Senses.** Blind: it does not see. It **hears vibration**: a player who walks, sprints, jumps or
  casts within 12 blocks is heard; a crouching or still player is not (the earth spec's neutral jing).
- **Temper.** Wild badgermoles are **territorial**: a heard player within 6 blocks makes it rear up
  and growl (warning), then charge and claw. **Music pacifies** (earth spec section 7): a jukebox
  playing, a note block played or a goat horn used within 16 blocks makes every badgermole there
  tranquil for 5 minutes (no aggression, it sways and hums).
- **Taming.** While tranquil, feed it root vegetables (carrot, potato, beetroot; 1 in 4 chance).
  Tamed: follows its owner, rideable with a saddle. **Tunnelling mount**: while ridden and moving
  forward into earth (blocks in the earth lane's earth matter: stone, deepslate, dirt, gravel, sand,
  clay, tuff, granite, diorite, andesite, sandstone, terracotta), it bends a 3 wide x 3 high tunnel
  ahead (rate-limited, respects `mobGriefing` and block hardness < 50, never ores, never block
  entities, never bedrock or obsidian; ores are left standing in the tunnel wall). On the surface it
  **paves**: grass and dirt under its path become dirt path. Unridden tame badgermoles **clear
  debris**: cobblestone, gravel and dirt item piles nearby are pushed into the ground (destroyed).
- **The lesson** (earth spec master gate, beat 2). A wild or tame badgermole **approaches and
  sniffs** a player who stands still nearby. Each second a player stays still within 4 blocks of a
  sniffing badgermole, without bending or attacking, adds to a lesson counter; moving resets the
  current streak; attacking it fails the lesson. At 60 s of stillness the badgermole fires a Forge
  event `BadgermoleLessonEvent` (player, badgermole). The earth lane's master gate listens to it
  and grants seismic sense; this lane grants nothing itself (ruling C-4).
- **Wild tunnelling.** A wild badgermole underground occasionally reshapes its tunnels: it digs a
  short new passage (4-8 blocks) and refills an old one with stone (only when `mobGriefing`, only
  earth matter).
- **Stats.** 60 health, armor 6, attack 8, knockback resistance 1.0. Drops 1-2 badgermole claws
  (a tool ingredient: craft a **badgermole claw pick** = a shovel that digs earth matter fast).
- **Animations.** idle (sniffing, head sway), walk, dig (claws alternating), rear-up warning,
  claw swipe, tranquil sway.
- **Sounds.** sniffs, deep growl, rumble of digging, contented hum, hurt, death.

### 3.4 Ostrich horse (earth)

- **Look.** A tall flightless bird body with two long strong legs, a horse-like head and neck with a
  short mane, a tuft tail, beige-tan plumage with darker wings folded at the sides. 1.2 x 2.2.
- **Function.** Extends vanilla horse taming (`AbstractHorse`): tamed by riding until it accepts,
  saddle slot, breed with wheat or apples. Fastest land mount (speed 0.3-0.35), jump strength high
  (0.8-1.0). Two-leg run with a bobbing neck. 25 health. Drops feathers and leather.
- **Sounds.** squawk-whinny call, hurt, death, quick footfalls.

### 3.5 Polar bear dog (water)

- **Look.** A huge white bear with a dog's long muzzle, upright ears and a wagging tail. 1.6 x 1.7.
- **Function.** `AbstractHorse`-based mount, tamed with raw fish (cod, salmon) instead of riding.
  Fast (0.28), +40 % speed on snow, ice and packed ice, swims well (does not throw its rider in
  water). Defends its rider: bites mobs that hurt the rider. 40 health. Drops leather and a polar
  bear dog pelt (warm armor trim ingredient; crafts to white wool and leather).
- **Sounds.** bark, growl, happy whine, hurt, death.

### 3.6 Eel hound (water)

- **Look.** A long eel body with four flipper-legs, a broad flat seal-like head with whiskers,
  dark blue back fading to a pale belly, a fin crest along the spine. 1.4 x 1.0, long render.
- **Function.** Water mount. Tamed with raw fish. In water: very fast (2.5x a dolphin's swim),
  rider keeps air (the hound surfaces), jump = surface leap, descend key = dive. On land: slow
  wriggle (0.12). 30 health. Drops a slimy hide (crafts to leather).
- **Sounds.** whistling chirp call, surface splash leap, hurt, death.

### 3.7 Komodo rhino (fire)

- **Look.** A heavy armoured lizard with a rhino's single horn on the snout, plated dark red-grey
  scales with bony ridges, thick legs, a club-ended tail. 1.8 x 1.6.
- **Function.** `AbstractHorse`-based mount, tamed by riding. Slow (0.2) but sprinting while ridden
  builds a **charge**: after 1.5 s of sprint, hitting a mob or player deals 10 damage and a big
  knockback (cooldown 4 s). Fire immune, walks on magma blocks unharmed. 50 health, armor 8.
  Drops leather and a rhino horn (a fire army weapon ingredient).
- **Sounds.** low snort, bellow, charge stomp, hurt, death.

### 3.8 Armadillo lion (earth, wild hazard)

- **Look.** A lion's body and mane with armadillo bands of armour plates over the back, a stubby
  armoured tail. Sandy fur, brown-grey plates. 1.4 x 1.3.
- **Function.** Predator (an `Animal` in the CREATURE category that hunts, not a Monster): stalks
  players and livestock in daylight within 16 blocks, roars, then **curls into an armoured ball and
  rolls** at the target (fast, 7 damage, knockback). While curled it has armor 20. Uncurls after
  the roll. 40 health, attack 6 bite. Drops armadillo lion plates (craft: plated hide armor trim).
- **Sounds.** roar, growl, rolling rumble, hurt, death.

### 3.9 Turtle duck (all nations)

- **Look.** A duck's head and neck on a turtle's domed shell, green-brown shell with a pale rim,
  orange beak, small webbed feet. Adult 0.5 x 0.5; ducklings ride on the mother's shell when she
  swims (canon image).
- **Function.** Passive. Swims, dabbles, follows players holding bread; breeds with bread or seeds;
  lays nothing. Drops 0-2 feathers (ruling C-7).
- **Sounds.** soft quack, peep (duckling), hurt, death.

### 3.10 Koi (water / air)

- **Look.** Long-bodied carp with flowing fins and barbels. Patterns: red-white, gold, black-white
  (*ocean*), white with a black forehead mark (*moon*). 0.6 x 0.3.
- **Function.** Schooling fish (`AbstractSchoolingFish`), bucketable (`koi_bucket`); koi drop
  nothing when killed, temple fish are not food (ruling C-8). An
  optional **circling anchor** (`AnchorX/Y/Z`, `Radius` in NBT) makes a koi swim a fixed circle,
  which is what the water world lane uses for the Spirit Oasis pair; the eclipse consequence of
  harming them is the water lane's (it can read `KoiEntity.isCircling()`).
- **Sounds.** vanilla fish flop and swim (no new cue).

### 3.11 Cat owl (all)

- **Look.** An owl's body and wings with a cat's face, pointed ears with tufts, a striped tail.
  Grey-brown with darker stripes, yellow eyes. 0.5 x 0.7.
- **Function.** Ambient, nocturnal. By day it perches still on leaves or logs (sleeping); at night
  it flies between trees, hoots and hunts rabbits, chickens and silverfish. Passive to players.
  Drops 0-2 feathers.
- **Sounds.** hoot, meow-screech, wing flap.

### 3.12 Hog monkey (stretch)

Only if the schedule allows after 1-11. A pig-snouted monkey that climbs trees, forages, and
steals bread from players who drop it. Drops nothing.

## 4. Shared systems

- **Registry.** One new `CreatureEntities` registry class (entities), plus `CreatureItems` (spawn
  eggs, bison fur, claws, pelts, plates, koi bucket, claw pick) and `CreatureSounds`; all three
  registered by one `CreatureRegistries.register(modBus)` line in `AvatarBending` (ruling P-32: each
  registry registered once).
- **Client.** `client/creatures/CreatureRenderers` (its own mod-bus subscriber, client only):
  renderers, layer definitions, the lemur shoulder layer on both player skins, and the mount
  descend key.
- **Spawning.** Forge biome modifiers (`data/avatarbending/forge/biome_modifier/*.json`,
  `forge:add_spawns`) and spawn placements (`SpawnPlacementRegisterEvent`). Settlement spawns are
  placed by the world lanes with the spawn eggs' entity ids; this lane publishes the ids and an
  API (`CreatureSpawns`) for "spawn a herd/pair here".
- **Sounds.** ElevenLabs, generated once, own catalog and manifest
  `build_scripts/creatures/creature_sounds_manifest.json` (test oracle), mono 44.1 kHz OGG under
  `assets/avatarbending/sounds/creatures/`.
- **Textures and models.** One Python source per species (`build_scripts/creatures/`) defines the
  model (bones, boxes, texture offsets), paints the texture, and writes the generated Java
  geometry (`*ModelGeometry.java`), so the box layout and the texture net can never drift apart.

## 5. Rulings

- **C-1 Vanilla keyframes, not GeckoLib.** GeckoLib is on the classpath but unused anywhere in the
  mod. Vanilla `HierarchicalModel` + `AnimationDefinition` gives keyframed, eased, layered
  animation with no extra runtime and nothing to version. Cost if wrong: re-export animations to
  GeckoLib JSON later; the bones map one to one.
- **C-2 One Python source of truth per model.** Geometry Java is generated; never edit
  `*ModelGeometry.java` by hand. Cost if wrong: one regeneration.
- **C-3 Ridden flight is simulated by the rider's client** (vanilla 1.20 rule for player-controlled
  vehicles); the pure `FlightModel` runs there and in GameTests, and the server derives the flying
  flag from motion for animation sync. Cost if wrong: rubber-banding on laggy servers; fix with a
  server-side input packet.
- **C-4 The badgermole only teaches; the earth lane certifies.** This lane fires
  `BadgermoleLessonEvent` and never grants tiers or abilities. Cost if wrong: one listener moves.
- **C-5 The whistle crosses distance, not dimensions in one call.** Same dimension: any distance
  (an unloaded bison is brought near from its saved record). Another dimension: refused with a
  hint. Cost if wrong: add a portal-follow later.
- **C-6 No meat from sapient-adjacent companions.** Bison, lemurs and koi drop no food (air
  vegetarianism; canon treats bison poaching as villainy). Cost if wrong: a loot-table edit.
- **C-7 Turtle ducks drop feathers only.** Cost if wrong: a loot-table edit.
- **C-8 Koi drop nothing; buckets carry them.**
- **C-9 Mounts that fit horse rules extend `AbstractHorse`** (ostrich horse, polar bear dog,
  komodo rhino): taming, saddle slot, inventory screen, breeding and jump come from vanilla, and
  only the model, stats and specials are ours. The bison, badgermole and eel hound have their own
  control code.
- **C-10 Descend key `X`** (no conflict with the mod's V, R, Left Alt or vanilla defaults).

## 6. Coordination

- **Air world lane:** place a Bonding Day herd (3 calves, 1 adult) in the bison pen and 2-4 lemurs
  in the temple orchard with `CreatureSpawns`; koi in the temple koi ponds.
- **Earth world lane:** two adult badgermoles in the badgermole cavern (listen for
  `BadgermoleLessonEvent`), one tame badgermole by the Earth Rumble ring, ostrich horses in town
  stables, turtle ducks in palace ponds.
- **Water world lane:** the Spirit Oasis koi pair (`moon` and `ocean` patterns, circling anchor),
  polar bear dogs in the Southern village, eel hounds at the ice city docks.
- **Fire lanes:** komodo rhinos in caldera town stables. The dragons are `lane-fire`'s.
- **Air ability/gear lane:** this lane edits `BisonWhistleItem.use` by one call into
  `BisonBond.callFrom(...)` (the reserved `BondedBison` key becomes live).
