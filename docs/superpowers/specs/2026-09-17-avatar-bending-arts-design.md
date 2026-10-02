# Avatar: Bending Arts — Master Design

Date: 2026-09-17
Status: approved design, pending implementation plan

This is the master spec. It covers everything not specific to one element. Each nation has
its own content spec alongside this file:

- `2026-09-17-fire-nation-design.md`
- `2026-09-17-water-tribes-design.md`
- `2026-09-17-earth-kingdom-design.md`
- `2026-09-17-air-nomads-design.md`

## 1. What this is

A Minecraft mod recreating bending from *Avatar: The Last Airbender*. Four elements, each
with its own fighting style, ability roster, nation architecture, armor and items.
Abilities are learned from scrolls and from nation masters. The visual and animation
quality bar is the point of the project, not a finishing touch.

### Goals

1. **Fire, water and air must not look like vanilla particles.** This is the headline
   requirement and it drives the VFX engine in section 6. Earth may lean on vanilla blocks.
2. **Every ability has a custom animation** matched to what the move is.
3. **Each element fights differently**, as the four arts differ in the show.
4. **At least 12 abilities per element.**
5. **Show accuracy** — see the rule in section 4.
6. Four nation settlement types generated in the world.
7. Armor and items drawn from the show.
8. Custom sounds throughout.

### Non-goals (explicitly out of scope)

- Energybending and the Avatar State — deferred past the element phases.
- The Spirit World as a dimension.
- Pro-bending as a minigame.
- Reproducing show *characters*. Nations, techniques, architecture and material culture only.

## 2. Platform

| | |
|---|---|
| Minecraft | 1.20.1 |
| Loader | Forge 47.3.x |
| Java | 17 |
| mod_id | `avatarbending` |
| Location | `C:\Users\alonl\OneDrive\Desktop\avatar_mod` |

### Dependencies

| Library | Version | Why |
|---|---|---|
| GeckoLib | 4.8.4 (forge-1.20.1) | animation for entities, bending constructs, NPCs |
| playerAnimator (KosmX) | 1.0.2-rc1 (forge, 1.20/1.20.1) | animates the **player** model |
| Mixin | bundled with Forge | player render hooks, post-processing injection |

**Why 1.20.1 and not 1.21.x.** playerAnimator is the tool for player-body animation and its
last Forge build targets 1.20.1 — every 1.21+ build is NeoForge or Fabric only (verified
against the Modrinth API, not search snippets). Targeting 1.21 on Forge would mean writing
a player animation system from scratch before any bending existed: the single largest risk
in the project. 1.20.1 also has the deepest mod ecosystem for players (Oculus/Iris,
Embeddium, JEI).

This differs from the Hogwarts Magic mod (1.21 / Forge 51.0.33). The projects are
independent; the API gap costs little and buys the animation library.

## 3. Repository layout

```
avatar_mod/
  build.gradle, gradle.properties, settings.gradle
  docs/superpowers/specs/          design specs (this file)
  build_scripts/                   python asset generation, previews
  blockbench_models/               .bbmodel sources
  animations/                      Blockbench-authored player animation .json
  src/main/java/com/avatarbending/
    core/        BenderData capability, chi, element, mastery, persistence
    ability/     Ability base, registry, lifecycle, cooldowns
    ability/fire|water|earth|air/
    primitive/   targeting, VfxSpec, AnimationBinding, construct base
    entity/      BendingConstruct entities, nation NPCs
    client/      radial HUD, particle engine, ribbon renderer, post chain
    client/anim/ playerAnimator binding
    item/        scrolls, armor, weapons, tools
    worldgen/    nation settlements, structures
    network/     packets
    mixin/
  src/main/resources/
    assets/avatarbending/{textures,models,sounds,shaders,animations,lang}
    data/avatarbending/
```

## 4. The show-accuracy rule

**No invented abilities.** Every ability maps to a technique named on the Avatar wiki. Each
nation spec records, per ability: the canon technique name, what it looks like, how it is
physically performed, and the character or scene it appears in.

If gameplay needs something the show lacks, it is written down as an explicit deviation in
the nation spec. It does not get slipped in silently.

The same rule governs architecture, armor and items: each traced to a wiki description.

## 5. Bending core

### 5.1 Player data

A capability attached to the player, persisted and synced:

```
BenderData
  element          NONE | FIRE | WATER | EARTH | AIR
  chi              float, current and max
  learnedAbilities Set<ResourceLocation>
  masteryTier      NOVICE | ADEPT | MASTER
  equippedAbility  ResourceLocation
  cooldowns        Map<ResourceLocation, tick>
  activeConstructs List<entity id>
```

**Chi** is the universal resource. Its regeneration is element-conditioned, which is how
each element gets a different rhythm of play. Canon conditions, detailed per nation spec:

| Element | Stronger | Weaker | Negated |
|---|---|---|---|
| Fire | daytime, noon peak, hot biomes, near lava | night, full moon, rain, cold, wet | solar eclipse |
| Water | night, full moon, rain, snow, cold biomes | hot biomes, no water source | lunar eclipse |
| Earth | feet on natural ground, bare feet | on wood, metal, ice, airborne | fully enclosed in metal |
| Air | open sky, altitude, autumn | enclosed spaces | — |

**Server authority.** The client predicts for responsiveness; the server validates every
cost, cooldown, range and line-of-sight check. No ability applies damage or changes the
world from the client.

### 5.2 Ability architecture

Chosen approach: **Java ability classes assembled from shared declarative primitives.**

Rejected alternatives, recorded so the decision is not relitigated:

- *Fully data-driven JSON abilities* — bending moves share almost nothing mechanically (an
  earth pillar, a water-arm grapple and lightning redirection have no common shape). The
  schema would grow into a scripting language. Over-engineering.
- *Plain Java class per ability with no shared layer* — 50+ copies of raycast, cost check,
  particle spawn and animation trigger boilerplate, and the visual quality bar drifts
  between abilities because each hand-rolls its own effects.

The four primitives:

| Primitive | Responsibility |
|---|---|
| `Targeting` | `raycastEntity`, `raycastBlock`, `cone`, `sphere`, `surfacePick`, `tether` |
| `VfxSpec` | declarative effect description — emitter shape, sprite, lifetime, turbulence, color ramp, light. Abilities never touch GL. |
| `AnimationBinding` | `ability -> { windup, loop, release, modifier }` clips |
| `BendingConstruct` | base entity for anything that flies, floats or persists |

An ability class ends up roughly 40-80 lines. Constructs are **real server-side entities**,
not client VFX, so they collide, damage, interact with the world and work in multiplayer.

### 5.3 Ability lifecycle and controls

```
select (radial wheel) -> windup / charge (hold LMB) -> release -> recover
                                                 \-> modifier (RMB)
```

- Hold a key to open a **radial wheel** of learned abilities; scroll or mouse to pick.
- **Left click** fires. **Holding** left click charges: bigger, stronger, longer.
- **Right click** is the ability's modifier variant.
- **Shift** provides a third variant where an ability has one.

This gives 12+ abilities real depth without 12 keybinds, and the charge mechanic gives
animations time to read.

### 5.4 World interaction — bending changes the world

**Bending is not a cosmetic overlay. Every element genuinely affects the world, and those
changes are permanent by default.** A firebender burns things down. A waterbender moves real
water and leaves real ice. An earthbender reshapes terrain and it stays reshaped. This is a
core requirement, not a configurable nicety.

| Element | What it does to the world |
|---|---|
| **Fire** | ignites flammable blocks with real spreading fire; melts ice to water and removes snow; burns away leaves, grass and crops; lights campfires, candles, furnaces and TNT; **heat control** smelts in place — sand to glass, cobblestone to stone, clay to terracotta, ore to nothing but slag (canon: Baku the blacksmith heating steel between his palms) |
| **Water** | picks up and places real water source blocks; freezes water to ice and ice back to water; waterlogs blocks; extinguishes fire; hydrates farmland and turns dirt to mud; lays snow in cold biomes; **plantbending** grows and drains real plants, leaving them withered |
| **Earth** | raises, lowers, throws and removes every block in the `bendable` tag; tunnels; builds walls and pillars that stay; **earth compression** converts gravel to stone and stone to deepslate; **metalbending** moves metal blocks |
| **Air** | pushes entities, items and projectiles; extinguishes fires and blows out candles; scatters snow layers; **gale slice** shears leaves, grass and flowers. Air deliberately does the least permanent terrain change — canon makes it the element of movement, not construction |

**Three tiers of block effect**, used by all four elements:

| Tier | What it is | World writes |
|---|---|---|
| **Construct** | a `BendingConstruct` entity carrying a `BlockState`, rendered with that block's model — rocks in flight, floating water, held walls, armour plates | none while in flight; **resolves into a real block on landing** |
| **Permanent** (default) | the change stays: burnt ground, a raised pillar, placed ice, a dug tunnel | yes, lasting |
| **Borrowed** (opt-in) | the change reverts after a duration, via the journal below | yes, then restored |

**Safety that does not compromise the requirement.** These are performance and multiplayer
courtesy, not restrictions on what bending can do:

- **Protection mods are always honoured.** Every block edit is posted through Forge's
  `BlockEvent.BreakEvent` / `BlockEvent.EntityPlaceEvent` with the bending player as actor, so
  claim mods and vanilla spawn protection veto it exactly as they veto a pickaxe. A vetoed
  block is skipped and the ability continues.
- **Per-ability block caps**, configurable, so one move cannot try to move ten thousand blocks
  and stall the server. This bounds cost, not capability.
- **Unbendable list**: bedrock, obsidian, reinforced deepslate, end portal frame, spawners,
  command blocks, and **anything with a block entity** (chests, furnaces, hoppers, signs,
  beds) — so a storage room can never be dissolved and items can never be voided. Netherite
  stands in for **platinum** and is unbendable by everyone, per canon.
- **Nothing drops items.** Bending reshapes the world; it is not an item duplicator. A
  destroyed construct is deleted, not dropped.
- **The edit journal** still exists, but now serves the opt-in Borrowed tier and crash safety:
  it lives in `SavedData` so an ability interrupted by a crash or `/stop` cannot strand a
  half-finished hole.
- **Config toggle** `world_edits`: `permanent` (default) / `reverting` / `constructs_only`,
  for server owners who want the safer behaviour.

## 6. VFX engine

Three layers, all behind a **Low / Medium / High / Ultra** config. Medium is default.

**Layer 1 — custom particle engine.** A custom `ParticleRenderType` with additive blending
and no depth write; animated soft sprite sheets generated in Python; curl-noise turbulence
so flames churn rather than drift; per-particle emissive light; correct back-to-front
sorting.

**Layer 2 — ribbon / trail meshes.** Fire whips, water arcs and air currents are
*continuous shapes*; particles cannot express those. These are generated triangle strips
following a spline, tapering along their length. The single largest contributor to "looks
like the show".

**Layer 3 — bloom and heat-haze post-chain.** A custom chain under `shaders/post/` attached
to the main render target, giving fire and lightning real glow and a refraction shimmer.
**Auto-disables when Iris/Oculus is active** so shaderpack users are not broken.

**Performance constraint.** The development machine is 16 GB and already runs at 82-96%
memory commit. The quality slider is not optional polish; Low and Medium must be genuinely
light, and particle counts and ribbon segment counts scale with the setting.

## 7. Animation

### 7.1 The reference

Bending in the show is not invented movement. Martial arts consultant **Sifu Kisu**
choreographed each element from a distinct real martial art. That is what this mod animates
against:

| Element | Martial art | Movement character |
|---|---|---|
| Fire | **Northern Shaolin** | long extended stances, leaping kicks, spinning parries, explosive linear attacks driven by whole-body rotation |
| Water | **Tai Chi** | continuous circular motion, push and pull, weight transfer, defense flowing into offense |
| Earth | **Hung Gar** (Toph: **Praying Mantis**) | rooted low stances, hard direct hand techniques, stomping; neutral jing — wait, then strike |
| Air | **Baguazhang** | circle walking, spiraling evasion, continuous direction change, never meeting force head-on |

Canon gives an unusually precise handle on water: the in-show **waterbending scroll** is
illustrated with 24-step Tai Chi postures, named on the wiki — Beginning Posture (Chi Shih),
Grasp Sparrow's Tail, Single Whip, Squatting Whip, Brush Knee and Twist Step, Turn and
Strike with Heel. Those are the literal forms to animate.

Fire gets a second literal reference: the **Dancing Dragon** is taught in the show by
**twenty statues** in the Sun Warrior sunstone chamber, each showing one step of the form.

### 7.2 Commitments

1. **Every ability is windup -> release -> recover**, never a single loop. The three-beat
   structure is what makes a move read as martial arts instead of a button press. Charged
   abilities hold a visible stance loop while powering up.
2. **Each animation is authored against a named technique and a cited scene.** The nation
   specs record the reference for every ability.
3. **Mechanics follow from choreography.** Committed moves root the player briefly. Where
   canon names a limitation it becomes a real mechanic:
   - firebending's stated *reliance on arms* is why Leg Forms and Fire Breathing still work
     when the arms are bound;
   - earthbending's reliance on ground contact is why seismic sense needs bare feet and
     fails on wood, ice and metal;
   - waterbending being *almost entirely dependent on arm movement* is why binding or
     chi-blocking the arms disables it;
   - airbending's *constant spiritual awareness* requirement becomes a real debuff.

### 7.3 Technique

Blockbench-authored `.json` animations driven through playerAnimator, layered *over* the
vanilla pose so walking and looking still work. Third person is the priority; first person
gets arm-only variants.

**Known limit:** the author of this spec cannot watch the show. Animations are grounded in
the wiki's technique descriptions plus the documented martial-arts basis. Still images and
reference screenshots **can** be used directly and would raise the ceiling; abilities
awaiting visual reference are flagged in each nation spec.

## 8. Progression

1. Players begin as non-benders.
2. Visiting a nation settlement and completing that nation's **master trial** awakens **one**
   element. Permanent, barring a rare item.
3. **Novice** abilities are taught by scrolls from common settlement and ruin loot.
4. **Adept** abilities come from scrolls in rarer structures.
5. **Master** abilities are taught only by that nation's master NPC after a second trial,
   drawn from the show:

| Nation | Awakening trial | Master trial |
|---|---|---|
| Fire | firebending academy in the caldera town | **the Dancing Dragon** at the Sun Warrior sunstone chamber, then the Eternal Flame offering to Ran and Shaw |
| Water | Pakku-style waterbending school | healing hut chi-path mannequins; full-moon rite |
| Earth | earthbending academy courtyard | badgermole cavern; **neutral jing** — wait and listen |
| Air | airbending gates, "be like the leaf" | thirty-six levels of airbending, or invent a technique — then the tattoo anointing |

6. Scrolls are right-clicked to learn; they check element and tier and refuse otherwise.

Single-element identity is deliberate: it preserves the show's premise that you *are* a
firebender, and it gives the settlements a reason to exist.

## 9. Nations in the world

| Nation | Biomes | Settlements |
|---|---|---|
| Fire | volcanic, badlands, savanna | caldera town; **Sun Warrior ziggurat ruins** (separate, ancient, Mesoamerican) |
| Water | snowy, frozen ocean | **Northern-style ice city** with canals and whalebone supports; **Foggy Swamp stilt village** in swamps |
| Earth | plains, mountains, stone | **walled town**, tiered green-tile roofs; Omashu-style mountain variant |
| Air | mountain peaks, high altitude | **air temple** on a summit; a hanging **Western-style** variant under a cliff overhang |

## 10. Asset pipeline

Reused wholesale from the Hogwarts Magic mod, which has a working version of each.

| Asset | Tool | Notes |
|---|---|---|
| Textures | Python + Pillow 10.4 | procedural generation scripts per asset family |
| Models | Blockbench | `.bbmodel` sources committed, exported to JSON |
| Animations | Blockbench | `.json`, played through playerAnimator |
| **Sounds** | **vanilla-first, custom for hero cues** | see the three-tier policy below |
| Structures | Python build scripts writing `.nbt` | plus the `schem_to_nbt.py` pattern |

### 10.1 Sound policy — vanilla first, custom where it counts

A naive pass would be ~13 abilities x 4 elements x 4 cues (windup, release, impact, loop) =
**about 200 generated clips**, which is more ElevenLabs credit than this project should spend.
Instead, sound is tiered, and **most cues cost nothing**:

**Tier 1 — retuned vanilla (free, the default).** Minecraft's own library is deep and most
bending cues can be built from it by shifting pitch and volume. A non-exhaustive mapping:

| Need | Vanilla source |
|---|---|
| fire ignition / release | `entity.blaze.shoot`, `item.firecharge.use`, `entity.ghast.shoot` |
| fire loop, embers | `block.fire.ambient`, `block.lava.pop`, `block.campfire.crackle` |
| water surge, throw | `entity.player.splash`, `item.bucket.empty`, `entity.boat.paddle_water` |
| ice form / shatter | `block.glass.break`, `block.powder_snow.break`, `entity.player.hurt_freeze` |
| earth raise / slam | `block.stone.place`, `block.stone.break`, `entity.ravager.step` |
| air gust, glide | `item.elytra.flying`, `entity.phantom.flap`, `entity.horse.breathe` |
| lightning | `entity.lightning_bolt.thunder`, `block.beacon.activate` |

**Tier 2 — layered composites (free).** Two or three vanilla events fired together with
small pitch offsets and tick delays read as a genuinely new sound — an earth pillar becomes
`block.stone.place` at 0.6 pitch under `entity.ravager.step`, and it no longer sounds like
either one. **Layering must be done in code:** a `sounds.json` `sounds` list is a weighted
*random* choice (`WeighedSoundEvents` plays exactly one entry per trigger), so it gives random
variation, never simultaneous layers. A small helper plays each cue's layers together from a
per-cue table. *(Corrected 2026-09-18; the original text wrongly said composites could be
declared as data in `sounds.json`.)*

**Tier 3 — custom ElevenLabs (paid, reserved).** Only for the signature cues no amount of
vanilla layering can fake. Budget roughly **8-10 clips per element, ~40 total** rather than
200. Reserved for:

- one distinctive **release** cue per element, the sound the mod is remembered for
- **Lightning** generation charge and snap
- **Fire Breathing**, the Dancing Dragon, and Ran and Shaw's roars
- **Bloodbending** and the full-moon rite
- **Seismic sense** and metalbending
- master-gate and awakening moments

Key at `C:\Users\alonl\eleven_key.txt`; MP3 out, converted to mono OGG Vorbis with ffmpeg
6.0; registered in `ModSounds` and mapped in `sounds.json`. Prompts are written as direction
to a sound designer, following the existing Hogwarts Magic scripts' style.

**Rule:** build every cue from Tier 1 or 2 first, play it in game, and only escalate an
individual cue to Tier 3 when the free version demonstrably fails. Generate per phase, never
up front.

## 11. Verification

**Structures** — the `rendering-minecraft-structures` skill from the Hogwarts Magic repo,
copied into this project. Two renderers: `render_structure.py` (flat, fast, for layout while
iterating) and the textured deepslate viewer (real block models and textures, **used before
committing any structure**). Playwright and Chrome are installed and working.

Rules inherited from that skill, learned the hard way there:

- **Never judge density from the flat renderer.** It draws busy transparent blocks as dots.
  The Death Eater camp passed every automated audit with 367 cobwebs covering 81% of a dome
  — a blizzard in game, invisible in the flat render.
- **Always cut away sealed builds** (`cut=z`, `hide=water`). This matters immediately: the
  Northern Water Tribe's domes and canals, Omashu's earthbent interior, the Fire Nation
  caldera and the air temple sanctuaries are all builds whose insides are the point.
- `yaw`/`pitch` are radians, not degrees.
- `render_flythrough.py` produces an MP4 flythrough — how a whole settlement gets judged
  rather than a single building.

**VFX and animation** — the structure renderers cannot show a move. These use the mirror
script pattern from `preview_vault_door.py`: a Python script mirroring the Java pose
function, rendering an ability's timeline to a PNG strip. A whip with no crack or a charge
that does nothing becomes visible in seconds without a game launch. Mirrors drift from the
Java, so the constants live at the top of both files, as in the original.

**Tests** — a test source set covering chi math, cooldowns, the ability registry, scroll
gating and tier rules.

**In game** — `gradlew runClient` for everything the above cannot reach. No ability is
called done on a render alone.

## 12. Phase plan

Each phase gets its own implementation plan and ends in a playable state.

| Phase | Contents |
|---|---|
| **1** | Engine: capability, chi, ability registry and primitives, radial HUD, netcode, scroll system, VFX engine all three layers, animation layer. Plus **Fire** complete: abilities, VFX, animations, sounds, caldera town, Sun Warrior ruins, armor and items. |
| **2** | **Water** — abilities including water/ice phase change, Northern ice city, Foggy Swamp variant, armor and items. |
| **3** | **Earth** — abilities including seismic sense and metalbending, walled town, armor and items. |
| **4** | **Air** — abilities including the glider staff, air temple, clothing and items. |
| **5** | Cross-cutting polish: remaining sub-elements, nation NPC behaviour, balance, sound pass. |

Phase 1 is deliberately a vertical slice: it proves the VFX and animation bar on one element
before that bar is repeated three more times.

## 13. Risks

| Risk | Mitigation |
|---|---|
| Post-processing chain conflicts with shaderpacks | auto-disable under Iris/Oculus; config toggle |
| Particle engine cost on a 16 GB machine | quality slider is a first-class feature |
| ElevenLabs credit cost | vanilla-first tiered policy (10.1) cuts ~200 clips to ~40; escalate a cue to custom only when the free version fails in game |
| Animation mirror scripts drift from Java | shared constants at the top of both files |
| playerAnimator is a third-party dep on an older loader | it is the reason 1.20.1 was chosen; no 1.21 Forge equivalent exists |
| Scope — four elements, four settlements, ~50 abilities | strict phasing; each phase independently playable |
| Cannot watch the show for animation reference | wiki technique descriptions + documented martial arts; reference images used where supplied |
