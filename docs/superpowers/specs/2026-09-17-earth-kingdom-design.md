# Earth Kingdom — Content Design (Phase 3)

Date: 2026-09-17
Parent: `2026-09-17-avatar-bending-arts-design.md`

Every entry traces to a named technique or description on the Avatar wiki. Source pages:
*Earthbending*, *Earth Kingdom*, *Ba Sing Se*, *Lower Ring*, *Omashu*, *Omashu Royal Palace*,
*Omashu delivery system*, *Gaoling*, *Master Yu's Earthbending Academy*, *Earth Rumble*,
*Metalbending*, *Lavabending*, *Sandbending* (redirects to *Earthbending#Special techniques*),
*Seismic sense*, *Dai Li*, *Kyoshi Warriors*, *Royal Earthbender Guards*,
*Military of the Earth Kingdom*, *Badgermole*, *Earth Kingdom Royal Palace*,
*Large earth coins*, *Architecture in the World of Avatar*, *Fashion in the World of Avatar*,
*Weaponry in the World of Avatar*.

## 1. Identity

Earth is the element of substance. Earthbending is the only art whose key is **restraint**:
the wiki states flatly that the key to earthbending is **neutral jing** — *waiting and
listening for the right moment to strike and, when that moment comes, acting decisively*.
Earthbenders endure their enemies' attacks until the opportunity reveals itself. Humans did
not invent it; **Oma and Shu learned it by watching badgermoles**, and Toph later learned the
same way, by copying the badgermoles' movements as they navigated their tunnels.

Two canon strengths define the feel. **Lack of need for precision** — earthbending emphasises
brute strength over agile accuracy, so it is the forgiving element to aim. **Variety of
bendable matter** — earthbenders have the greatest range of bendable material of the four
arts: rock, soil, coal, gems, crystals, chalk, salt, meteorite, jennamite, mud, sand, glass,
dried pigment, and (for the rare few) metal and lava.

**Martial art: Hung Gar.** Heavily rooted stances and strong kicks and punches that evoke the
mass and power of earth; the wiki names the tiger's hard blows and the crane's graceful
landing as its animal sources, and places earthbending inside the wider Nanquan (southern
fist) family. **Toph is the canon exception: Southern Praying Mantis**, a precise stepping
skill she uses to keep constant contact with the ground and visualise her surroundings with
seismic sense. The wiki explicitly links neutral jing to **"sticky hands"** — reading an
opponent through sustained contact rather than sight.

**Deviation (animation scope):** Toph's style is shipped as a **second selectable animation
set**, "Blind Bandit", unlocked alongside seismic sense. Same abilities, same mechanics —
lower, shorter, constantly stepping, hands trapping rather than smashing. It is a variant
skin over the Hung Gar clips, not a separate ability roster.

### Chi conditions

| | |
|---|---|
| Stronger | feet in direct contact with natural ground, **bare feet**, spring, stone/mountain/badlands biomes, underground |
| Weaker | standing on wood, metal, ice, wool, glass; airborne; on sand (imprecise, not weak); over water |
| **Negated** | **fully enclosed in metal** — metalbenders excepted, and even they cannot bend highly purified metal |

Canon note: *Reliance on the lower body* — earthbending is at its strongest with the feet in
direct contact with the ground, transferring kinetic energy into the bending. The weakness
**can be overcome by bringing other body parts into contact with the earth**, which is the
canon basis for the crouch-and-palm recovery pose used when the player's boots are occupied.

Opposing art is airbending; spring is the dominant season (more earthbenders are born in
spring, and all earthbenders gain power during it).

## 2. Visual identity — real blocks

**This is the one element that does not get a bespoke particle look, and that is deliberate.**
Fire, water and air need the custom particle engine, the ribbon meshes and the post-chain
because their subject matter has no vanilla equivalent. Earth's subject matter *is* the
vanilla world. A granite pillar erupting from a granite hillside, keeping granite's own
texture and light, reads as earthbending more convincingly than any authored sprite. So
earthbending's visual identity is **manipulation of actual Minecraft block states**: real
stone, deepslate, dirt, gravel, sand, clay, terracotta and ore, raised, thrown, reshaped and
put back. Particles are reduced to a supporting role — dust plumes, grit, chips — and the
ribbon layer is unused except for lavabending.

This buys quality cheaply on a 16 GB machine (section 6 of the master spec): no additive
blending, no extra render target, no ribbon tessellation. It costs something else instead —
the risk of griefing and of stranded world edits. That risk is the rest of this section.

### 2.1 Three tiers of block effect

| Tier | What it is | World writes |
|---|---|---|
| **Construct** | a `BendingConstruct` server entity carrying a `BlockState` and rendered with that block's model — thrown rocks, floating slabs, walls held in the air, armour plates, rock gloves | none in flight; **resolves into a real block where it lands** |
| **Permanent** (default) | earth that genuinely leaves or enters the terrain and **stays that way** — a pillar out of the floor, a fissure, a tunnel, a wall grown from the ground, a thrown boulder that lands | yes, lasting |
| **Borrowed** (opt-in) | the same edits, but reverted after a duration, for servers that prefer it | journalled, reverted |

**Earthbending permanently reshapes terrain. That is the point of the element** — an
earthbender who cannot dig a tunnel that stays dug is not an earthbender. Permanence is the
default; the Borrowed tier exists only for server owners who opt into it via the master
spec's `world_edits` config. See master spec 5.4.

### 2.2 The edit journal

Every world change is written through one server-side service, never by an ability class
directly. The journal record is `(BlockPos, oldState, oldBlockEntityNbt, newState,
expiryTick, ownerUUID, abilityId)`.

Under the default **Permanent** tier the journal is still written, but only for crash safety
and for an admin undo command — edits are not reverted on a timer. Under the opt-in
**Borrowed** tier, restoration fires on **expiry**, on **chunk unload**, on **dimension
unload** and on **server shutdown**, whichever comes first.

- The journal lives in `SavedData`, so an ability interrupted by a crash or a `/stop` cannot
  strand a half-finished hole — an in-flight, partially applied edit completes or rolls back
  on next boot. A *completed* permanent edit stays.
- Restoration is **state-and-NBT exact**; a borrowed block returns with its original state.
- Constructs **never drop items** and borrowed blocks **never drop items**. Earthbending
  cannot be used to farm. Breaking a construct deletes it.
- A per-player cap on live journal entries and a per-ability cap on displaced blocks, both
  configurable. When a cap is hit, the ability **degrades to construct-only** rather than
  failing — the player still sees a rock, it just was not taken from the floor.

### 2.3 What can be bent

Two data tags, both overridable by packs:

- `avatarbending:bendable` — stone and its families, deepslate, tuff, calcite, dirt, coarse
  dirt, rooted dirt, mud, packed mud, gravel, sand, red sand, clay, terracotta (all colours),
  the ore blocks, amethyst, coal, and the crystal/salt/chalk analogues. Canon backs the
  breadth: *earth material manipulation* names coal, gems, crystals, chalk, salt, meteorites
  and jennamite.
- `avatarbending:unbendable` — bedrock, obsidian, reinforced deepslate, end portal frame,
  spawners, **anything with a block entity** (chests, furnaces, hoppers, signs, beds, banners),
  command blocks, and all metal blocks for non-metalbenders. Netherite stands in for
  **platinum** and is unbendable by everyone, forever (section 3, Master).

Blocks with inventories are excluded categorically rather than case by case, so a storage room
can never be dissolved.

### 2.4 Protection and multiplayer

- Every borrowed edit is posted through Forge's `BlockEvent.BreakEvent` and
  `BlockEvent.EntityPlaceEvent` with the bending player as the actor, so claim mods
  (GriefPrevention, FTB Chunks, Open Parties and Claims) veto it the same way they veto a
  pickaxe. A vetoed block is simply skipped; the ability continues with whatever it got.
- Vanilla spawn protection and `/gamerule` block-change rules are honoured.
- All targeting, cost, range and line-of-sight checks are server-side, per the master spec.
  The client predicts the construct's motion only.
- Constructs are entities, so they collide, are pushed, can be destroyed and are visible to
  everyone — no client-only illusions that desync in multiplayer.

### 2.5 Where custom art still applies

Dust, grit and chips use the standard particle engine at Low cost. **Lavabending is the one
earth ability that uses the full VFX stack** — emissive particles, a ribbon for streams and
the bloom pass — because molten rock is a light source and a fluid, not a block.

## 3. Abilities

L = left click, **hold L** = charge, R = modifier, shift = third variant.

### Novice — common scrolls

| # | Ability | Canon technique(s) | Inputs | Animation reference |
|---|---|---|---|---|
| 1 | **Earth Fists** | *earth and stone levitation*; *earth block*; *earth compression*; *earth smash* | L: levitate a nearby block and punch it at the target · hold: **compress** several small chunks into one big dense rock, slower and heavier · R: *earth smash* — shatter an incoming earthen projectile or break out of a binding | Deep **horse stance**, weight dropped straight down through both heels. The rock rises on an upward scooping bridge-hand; the punch is a Hung Gar straight fist from the hip with the shoulder square, not rotated — force travels floor to fist. Charge holds the rock at chest height, both palms pressing inward, elbows wide, visibly squeezing it smaller. Haru; Tyro and Haru compressing coal. |
| 2 | **Rock Column** | *rock column*; *ground shift* | L: force a column of rock up under the target · hold: a running **stream of small ruts and protrusions** racing along the ground toward them · R: *ground shift* — slide the ground itself sideways to shove and disorient | Drop into a low bow stance and drive one fist upward from the floor in a rising uppercut, chest opening. The stream version is a sustained forward press on a stepping advance, palm down, skimming. Ground shift is a flat sweeping palm across the body at hip height. |
| 3 | **Earth Wall** | *earth wall*; *rock shield*; *earth shelter* | L: raise a wall between you and your aim · hold: taller and wider · R: **rock shield** — a levitated slab that tracks your look direction and can be hurled for retaliation · shift: **earth shelter**, an instant dome for cover or to sleep in | Both forearms rise from crossed-low to chest height, palms out, in a hard double bridge — the classic Hung Gar "iron bridge" block. The shield variant keeps one palm up and forward, the other cocked at the hip to throw. The dome is a two-handed upward-and-over gather, ending in a crouch. Toph's travel shelters. |
| 4 | **Earth Gauntlet** | *earth gauntlet*; *earth etching*; *earth writing* | L: sheathe a fist in rock and punch — heavy knockback in melee · hold: both gauntlets, slower but stronger · R: **earth etching** — wave two fingers over the ground **without touching it** to engrave a mark; used for claim sigils and for arming a trap glyph · shift: *earth writing* — spell a short message in pebbles at range | Gauntlet forms as a tiger-claw grab pulled in to the ribs, then the punch is a short, hard, close-range straight with the elbow dropped. Canon's point about the gauntlet is that it gives some of earth armour's protection while leaving the body flexible, so the stance stays mobile. Etching is a still, upright pose, wrist loose, two fingers tracing in the air over the ground. Aang on the drill; Toph tracing a line while training Aang. |
| 5 | **Earthquake Stomp** | *earthquakes / fissures* (*tectonic rift*); *earth bomb* | L: stomp to throw everyone nearby off balance · hold: a **narrow precise fissure** running toward the target · R: **earth bomb** — drive a levitated rock down into the ground for an area knockdown | Everything in this ability comes off the lower body. Rise onto one leg and slam the heel down, both fists dropping to the hips at the same instant. Canon says the ground is struck **with feet, fists or hammers** — with a war hammer equipped, the stomp becomes a two-handed overhead hammer strike into the dirt. **Gow**'s dual hammers. The fissure is a stomp followed by a long forward point, body low. |

### Adept — rare scrolls

| # | Ability | Canon technique(s) | Inputs | Animation reference |
|---|---|---|---|---|
| 6 | **Slab Shackles** | *rock cuff*; *slab shackles*; *earth sinking* | L: **rock cuffs** snap around the target's feet · hold: **earth sinking** — force them down into the ground, progressively immobilising · R: **slab shackles** — two triangular slabs clap over the arms; only lands on a target already rooted, downed or slowed, per canon | Both hands snap from open to closed fists at the same height, a short sharp clap of the wrists — a praying-mantis trap gesture even in the Hung Gar set. Earth sinking is a slow two-palm press downward from chest to knee in a widening horse stance, the whole body sinking with it. Aang pinning Ozai; Lin and Suyin on Zaheer; General Fong on Katara. |
| 7 | **Mire** | *quicksand*; *thick mud*; *mudbending* | L: turn a patch of ground to **quicksand** — also a soft landing for yourself from a height · R: **thick mud**, sticky and slowing rather than sinking · shift: **mudbending** — gather a bolus of mud and throw it, blinding | Palms down and low, fingers spread, wrists rolling in small alternating circles — the one earth form with a wet, churning quality. Toph and Katara pushing the drill slurry back; Toph in the swamp with Korra. |
| 8 | **Earth Wave** | *earth wave / earth skating*; *earth elevator*; *stair folding* | L hold: raise a wave of earth and ride it · R: force the wave outward as an offensive surge · shift: **earth elevator** — slide the chunk you are standing on up a vertical face; **stair folding** when aimed at a staircase, collapsing it into a slide | Surfer's stance turned inward: lead knee deep, rear leg extended and straight, trunk rotated to face the direction of travel, both arms trailing back and down as if dragging the ground along. Canon is explicit that it **costs enormous energy and concentration and the slightest distraction loses control** — see the passive table. Aang and Toph riding; General Fong's outward surge; Aang and Toph scaling the Ba Sing Se walls in tandem. |
| 9 | **Rock Gloves** | *rock gloves*; *rock hanging*; *rock shoes*; *magnetization* | L: fire the gloves as **detachable stone hands** that grab and restrain at a distance · R: **rock shoes** — slide fast along the ground, cling to sheer walls, hang from ceilings · shift: **magnetization**, scale stone hands-free, including upside down | Dai Li posture throughout: upright, robed, minimal, the opposite of Hung Gar's heaviness. A single flat forward push of both palms launches the hands; the fingers close in the air. Wall work is performed hanging with the spine straight and the head level — the stillness is the intimidation. Long Feng and the Dai Li at Lake Laogai. |
| 10 | **Dust Cloud** | *dust cloud*; *summon the storm*; *dust-stepping* | L: shake the ground to raise a **dust cloud** for cover — blinds non-seismic viewers · R: **summon the storm**, swirling grit around you that abrades attackers · shift: **dust-stepping** — thin pillars raised underfoot, so you appear to walk on air | Dust cloud is a fast low shimmy, both feet stamping alternately, hands shaking palm-down at hip height. Dust-stepping is the elegant one: upright, chin level, an unhurried walking cadence with each foot landing on nothing, arms floating at the sides. Canon credits the **Flying Opera Company**, later taught to Avatar Kyoshi. |
| 11 | **Sand Spout** | *sandbending*; *sand spout*; sand **compaction** | L: a whirling column of sand that lifts and disorients · hold: taller spout, ridden for travel · R: **compact** sand into a hard projectile, or into firm footing underfoot | **Deliberately not Hung Gar.** Canon: because sand is sediment that travels in flows, the sandbending style **resembles air- and waterbending more than earthbending** — so this clip set is authored circular and continuous, weight high, feet light, both arms describing long spirals. Si Wong sandbenders driving their sand-sailers; Lin and Su spouting Zaheer. |

### Master — taught by the master NPC only

| # | Ability | Canon technique(s) | Inputs | Animation reference |
|---|---|---|---|---|
| 12 | **Seismic Sense** | *seismic sense*; lie detection ("truth-seeing") | L toggle: 360-degree vibration sense — an overlay marking entities, blocks and cavities through walls and dust · R: hold on a nearby player or NPC to read **heartbeat and breathing** · shift: probe downward for **subterranean cavities** | Absolute stillness, which is the whole point after ten abilities of stomping. Feet flat and parallel, knees soft, arms hanging, head level and eyes closed. A single toe-tap begins it; thereafter only the breathing moves. Toph at the Earth Rumble; Lin finding the Equalist factory under the Sato estate. |
| 13 | **Metalbending** | *metal levitation*; *hurl metal*; *creeping metal*; *ironshard cloud*; *liquid metal whip*; *metal arm hook*; *metal cables* / *line skating*; *metal armor* | L: levitate and hurl metal — with a cable spool equipped, a grapple instead · hold: **ironshard cloud**, a fan of metal shards · R: **creeping metal** — squeeze a metal surface so a ripple of warped metal races along it to the target · shift: **metal armor** from carried ingots or plates; with cables, **line skating** along wires and roof edges | The signature beat is a **squeeze**: both hands close slowly on nothing, forearms tensing, before anything moves — this is the seismic lock onto the trace earth inside the metal, and it must be legible. Hurl is a flat two-handed shove. Line skating is upright, knees bent, one arm extended along the cable. Toph escaping Xin Fu's cage; Republic City police on the power lines; Kuvira's shard cloud. |
| 14 | **Lavabending** | *lavabending*; the **lava disc**; lava moats, columns, streams and waves | L: the **shuriken-like lava disc made from three small rocks** — spins, burns through wood and thin metal · hold: a lava **column** or **stream** out of the ground · R: a **lava moat** ringing you, area denial · shift: revert lava back to solid earth | Canon calls lava's handling closer to waterbending: more fluid movement, a more supple style. The disc is spun up on a flat upturned palm with the other hand circling above it, then flicked out sidearm. The moat is a kneeling pose with both hands **pushed into the earth**. Ghazan liquefying the base of Ba Sing Se's Inner Wall on his knees; Bolin turning a wave back to stone. |
| 15 | **Earth Armor** | *earth armor*; *earth tunneling*; *meteor fall* | L: mould rock, pebbles or crystal around the body — heavy fire resistance, **reduced reach and attack speed** · R: **earth tunneling** — swim through the ground, out of sight · shift: **meteor fall** — drop from height onto a target with massive force | Armour assembles in a wide crane stance, arms swept up and then crossed hard over the chest as the plates clap on; afterwards every clip in the set plays at reduced range with shortened extension, which is the canon trade — great against fire, poor for offence because it limits range of motion. Tunneling starts as a diving breaststroke into the floor. Meteor fall lands in a full-depth horse stance, both fists driven into the ground. Aang in crystal armour; Toph against Combustion Man and Ozai. |

**Deviation — Avatar-level techniques excluded.** *Compressed rock bullets*, *powered
compression* (rocks orbiting the bender), *enhanced earth levitation*, *enhanced earth armor*,
*dust devil* and *tectonics* are canonically Avatar-only. They are **not** in the player
roster. *Earth compression* at ability 1 is the ordinary, non-Avatar version, which canon
attributes to Haru and Tyro.

**Deviation — lava and the world.** Lavabending never writes real lava blocks by default; the
molten form is a construct with the full VFX treatment, and on expiry the borrowed block
returns to stone. A config flag `lavabending.writesRealLava` enables true lava placement for
servers that want it. Default off, because fire spread and lava flow are the single worst
griefing vector this mod could ship.

### Passives

| Passive | Canon | Effect |
|---|---|---|
| **Ground contact** | *reliance on earth*; earthbending is strongest with the feet on the ground | full chi regeneration and full ability range only while standing on a `bendable` block; reduced on wood, wool, glass and ice; heavily reduced airborne |
| **Bare feet** | bending soldiers **are often barefoot in order to fully utilise their earthbending**; a shoe sole interferes with seismic sense | empty boots slot grants a chi and range bonus, and is **required** for full-fidelity seismic sense; with boots on, seismic sense degrades to a short radius |
| **Neutral jing** | the key to earthbending — wait and listen, then act decisively | standing still without attacking builds a **Jing** meter; releasing an ability at full Jing grants a large bonus to damage, size and knockback. Canon consequence made mechanical: **if the bender lacks determination the earth does not respond** — Jing drains to zero and abilities cost double while the player is fleeing (moving directly away from the nearest hostile) |
| **Spring** | more earthbenders are born in spring, and all earthbenders gain power during it | flat chi and regeneration bonus for the in-game spring window (Serene Seasons if present; otherwise a configurable slice of the world-day cycle) |
| **Metal enclosure** | bending is negated by securing the bender inside a metal barrier | fully surrounded by `unbendable` metal on all six sides: bending disabled. **Metalbenders exempt — except in netherite (platinum), where no one bends.** Encasing a player is a real PvP play |
| **Lack of need for precision** | canon strength; earthbending emphasises strength over agile accuracy | no accuracy penalty while sprinting or turning, unlike fire's *proper form* |
| **Variety of bendable matter** | the widest material range of the four arts | the `bendable` tag is deliberately broad, and ore blocks bend without dropping — earthbending is not a mining tool |
| **Earth is cancelled by earth** | canon: trapping techniques do not work on an earthbending opponent, who cancels them out | another earthbender in range can break your constructs and bindings outright |
| **Concentration** | the earth wave costs enormous energy and the slightest distraction loses control | taking damage while riding **Earth Wave** ends it and dismounts the player |
| **Sand fuzz** | sand renders seismic sense fuzzy and imprecise; lie detection is impossible on sand | on sand, seismic sense loses entity detail and the heartbeat read is disabled |

### Master gate — the badgermole cavern and neutral jing

The earth counterpart to the Fire Nation's Dancing Dragon, and like it, canon-exact rather
than invented.

**The site.** A lightless cavern system beneath a mountain, generated as a labyrinth in the
manner of the **Cave of Two Lovers** — the tunnels Oma and Shu bent so that only they could
navigate them. Two adult **badgermoles** live in it: enormous, blind, brown-furred with one
white stripe between two black ones down the back and white mask-like patches on the face.
Canon states they **rearrange the tunnel layout with their own earthbending**, so the maze
reconfigures between visits; the structure ships with several pre-authored layout variants
and swaps on a timer.

**The trial, in three canon beats.**

1. **Enter without light.** Torches are extinguished at the threshold. The corridors are
   navigable, but only by feel.
2. **Neutral jing — wait and listen.** The chamber at the centre has no puzzle and no enemy.
   The badgermoles circle. Any attack, any bending, any attempt to force a passage fails the
   trial and resets it. The player must **stand still** and let the Jing meter fill to full,
   through several minutes of an approaching, sniffing, enormous blind animal doing nothing in
   particular. The trial is passed by doing nothing, correctly, for a long time. This is the
   most on-theme thing in the mod and it should not be softened.
3. **Copy the badgermoles.** Once pacified, the badgermoles move through the tunnels and the
   player mirrors them — the wiki's account of how Toph learned: *she learned from them by
   copying their movements*. Mechanically, a short follow-and-match sequence.

**Reward.** Master tier, and **seismic sense** directly — canonically a badgermole technique,
developed by blind animals and learned from them. The Blind Bandit animation set unlocks here.

**Metalbending is a second, later gate**, and it must be, because canon insists on its rarity:
**only one in a hundred earthbenders ever masters the art**. The master NPC teaches it exactly
as Toph taught her first students — by making them **remotely bend coins**, never by direct
contact, specifically to break down the illusion that purified metal and bendable earth are
separate things. The player is given a purse of Earth Kingdom coins and must move them from a
distance, with the seismic overlay showing the trace unpurified earth inside each one. A
**meteorite bracelet** in the master's possession trembles near a latent metalbender and is
the tell that the player is eligible.

**Lavabending is the third gate** and is intentionally the rarest: taught only after both of
the above, by a lavabending NPC in the Earth Rumble underground circuit — canon places
**Sun** using lavabending in exactly that setting, in underground bending tournaments, where
Toph detected his unusual tremors by seismic sense and recruited him.

**Platinum is the hard counter and it is real.** Netherite blocks, netherite-plated structures
and the netherite cage are unbendable by every player of every tier, forever, with no
exception and no scaling. It is the only unconditional wall in the element, and the spec keeps
it unconditional on purpose. Canon even supplies the decoration: Earth King Feishan plated the
giant badgermole statues in the Royal Palace throne room with **captured platinum**, as a
political statement — which is exactly the flavour for the one thing an earthbender cannot
touch.

## 4. Structures

### Walled Town (common settlement)

Canon basis: Earth Kingdom buildings in developed areas are **stone with wood supports and
plaster** outside, with **tiled, sloping roofs**; a great many are built by earthbenders, who
do most of the work in a fraction of the normal time. The marker of wealth is whether the
house is built from stone taken from the ground beneath it — **the farther the rock has
travelled, the fancier it is**. Roads are **flagstone** in the wealthy districts and **muddy
dirt paths** in the poor ones. **Roof tile colour encodes rank**: black or dark green and
brown at the bottom, vibrant green in the middle, **yellow at the top**.

Rank-encoded roofs, in vanilla blocks:

| Rank | Roof | Walls | Streets |
|---|---|---|---|
| Lower | deepslate tile stairs and slabs (black); spruce stairs (brown); moss carpet patches for the dark green | cobblestone, mud bricks, packed mud, spruce log posts | coarse dirt, packed mud, dirt path |
| Middle | **oxidized cut copper stairs and slabs** — the one genuinely vibrant green roof material in vanilla; weathered cut copper for eaves | stone bricks with stripped spruce log frames and white terracotta plaster panels | stone bricks, polished andesite |
| Upper | **bamboo stairs and slabs** — pale gold, the closest vanilla read for yellow tile; gold block ridge caps on the grandest compounds | polished andesite and smooth stone, chiselled stone brick detailing, full walled compounds | polished andesite, chiselled stone brick borders |

The whole town sits inside a stone curtain wall with an **earthbent gate**: canon's Ba Sing Se
gates have **no hinges or hardware and are opened by earthbending**, so the gate is a solid
slab with no door block at all. Non-benders use a side postern; an earthbender opens the main
gate with **Earth Wall** aimed at it. Sentry quarters are **built into the wall itself**, as
canon describes of the Outer Wall's guard-tower complexes.

**Deviation — wall height.** Ba Sing Se's Outer Wall is canonically **six hundred feet** and
the largest man-made structure in the world. At Minecraft's metre-per-block scale that is
roughly 180 blocks, which is unbuildable as a settlement wall. The town wall ships at **16
blocks**; a dedicated Ba Sing Se-scale structure, if it is ever built, takes **48** and is
flagged as a scale compromise rather than pretending otherwise.

Other fixtures: the **Earth Kingdom emblem** — a square inscribed with a circle around a much
smaller square, like a Chinese coin or the Pai Sho 'Rock' tile — on the gates, the militia
hall and the granary. A **Master Yu's-style earthbending academy**: a roofless stone courtyard
with an entrance in front and **rocks of various sizes set out for practice**, which canon
notes is roofless precisely so students can hurl rocks without wrecking the neighbourhood.
Conical straw hats on pegs. Scroll loot: Novice tier. The academy courtyard is the **awakening
trial** site.

If the town generates on flat ground with room outside the wall, it gets an **agrarian belt**
— tilled farmland, no houses — modelled on Ba Sing Se's Agrarian Zone, which canon describes
as both farmland and a deliberate **land buffer** widening the gap between invaders and
citizens.

### Mountain City, Omashu variant (rare)

Canon basis: Omashu sits in a mountain range **surrounded on all sides by steep canyons and an
enormous gorge**, reachable only by a long narrow stone bridge. It is built **on a number of
hills, with the palace on the tallest, centred behind the others**. Its buildings are **stone,
unlike most of the Earth Kingdom, with green tiled roofs**. Its **three gates are massive
blocks of stone, each five feet thick and over thirty feet tall**, openable only by skilled
earthbenders.

- Terrain: a stone spire ringed by a gorge, one long stone-brick bridge in.
- Gates: three slabs, **2 blocks thick and 9 blocks tall** (5 ft / 30 ft at Minecraft's
  metre-per-block scale), stone brick and chiselled stone brick, no door block. They are
  opened by bending, or not at all.
- Buildings: stone bricks and andesite throughout, **oxidized cut copper** roofs, terraced up
  the hillsides. Thousands of homes is not buildable; the structure ships a dense
  representative district, pottery workshops and shopfronts included.
- **The delivery chute system.** Canon: a network of slides and chutes carrying mail and
  parcels, **driven up by earthbending and down by gravity**, with loading points that also
  operate by earthbending, and open carts that people have been known to ride. Built as open
  troughs — stone brick slabs for the floor, stone brick walls for the sides — spiralling down
  the spire. Downhill is a genuine gravity ride in a cart entity. Uphill is an
  earthbending-powered lift: a **Rock Column** or **Earth Wave** at a marked loading pad drives
  the cart up a segment. Non-benders can only ride down.
- **The palace consists entirely of earthbending-operated doors** — canon says it was
  impossible for anyone but an earthbender to enter or leave. This is implemented literally:
  stone slab doors with no vanilla opening mechanism, each keyed to a bending pulse. Inside,
  a plain tall all-rock **throne room** with a simply carved stone throne, and a **dueling
  arena made entirely of earth with overlooking balconies**. Scroll loot: Adept tier.

### Earth Rumble Arena (rare, underground)

Canon basis: an **underground** earthbending tournament in a **giant earthen arena** in
Gaoling — **an enormous cavern with seating carved into the surrounding earth, overlooking a
central ring encircled by a recessed pit, illuminated by glowing crystals**. The front rows
are regularly destroyed by rocks flying out of the ring. Badgermoles clear the debris between
bouts.

- Cavern hollowed out of deepslate and tuff, reached by a stair shaft from a Gaoling-style
  marketplace above — ornately decorated shopfronts, expansive estates on the outskirts.
- Ring: a raised rectangular platform of polished andesite and smooth stone, ringed by a
  recessed pit two blocks down.
- Seating: concentric tiers of stone brick stairs and slabs cut back into the cavern wall,
  the innermost row deliberately built cracked and broken.
- Lighting: **verdant froglights hung from the ceiling on chains**, which is as close as
  vanilla gets to glowing green gemstones, with glow lichen and amethyst clusters massed
  around them.
- A back passage large enough for a **badgermole**, which is how the ring gets cleared.
- Scroll loot: Adept tier; the lavabending master's circuit.

**Rendering note.** Three of these are sealed builds and per the master spec must be reviewed
with `cut=z` in the textured deepslate renderer before anything is committed — not the flat
renderer, which will lie about density. The **Omashu palace interior** is the worst case in
the whole project: an interior with no openable doors at all, where a mistake is invisible
from outside and unreachable in game. The **Earth Rumble cavern** is entirely interior. The
**sentry homes built into the town wall** are a third. Run `render_flythrough.py` on the
mountain city as a whole; a terraced hillside city is exactly the kind of build that audits
clean building by building and reads as chaos in motion.

## 5. Armor

| Set | Canon | Notes |
|---|---|---|
| **Earth Army bender** | specially-armored **conical helmet**, **pointed** and decorated with the Earth Kingdom emblem; green and beige with yellow touches; **often barefoot** | the common set. Boots slot is **empty by design** — the set is built around the bare-feet passive, and R raises the helmet as an **improvised shield against fire blasts**, which canon shows it doing |
| **Earth Army nonbender** | conical helmet over a **headdress**; **more heavily protected** than the bending troops, and **wears boots**; olive drab green | higher armour value, no bending passives. The honest trade |
| **Officer's yellow armor** | canon: **officers wear yellow armor instead of the standard green** | command tier; a small aura buff to nearby Earth Kingdom NPCs |
| **Omashu leaf green** / **Ba Sing Se mixed** | canon colour-codes bending infantry by origin: Omashu leaf green; Ba Sing Se troops in dark green, light green, brown and yellow | cosmetic variants on the bender set, used to differentiate settlement guards |
| **Royal Earthbender Guard** | elite palace troops of Ba Sing Se, gatekeepers of the Outer and Inner Walls; fight with **large earth coins** and surface-to-air rocks | rarest Earth Kingdom military set; drops the coin item |
| **Dai Li robes** | Qing-Mandarin **court robe with a rank badge (Mandarin square) bearing the Earth Kingdom emblem** and a black **official's summer hat**; weapons concealed in the sleeves | grants **rock gloves**, **rock shoes** and **surveyors' chains**; a stealth-flavoured set, low armour, high utility |
| **Kyoshi Warrior** | ornate **armored green kimono**, **metal headdress**, white-faced makeup | non-bender set. Its fighting style is canonically **about using the opponent's force against them**, not strength — so the set gives parry and counter bonuses rather than raw armour |
| **Si Wong sandbender** | **head wraps and goggles** to keep out sand; tan and brown, some traditional green | immunity to sandstorm blindness; pairs with **Sand Spout** |
| **Farmer / refugee** | **conical straw hat secured with a string**, simple greens and browns | disguise value with Earth Kingdom NPCs; sun and rain flavour |
| **Metal Clan (Zaofu)** | green, grey and black, utilitarian with clean lines and metal jewellery; cable spools | **Deviation: post-war era.** Included because it is the metalbending silhouette; flagged as anachronistic to the Hundred Year War setting |

Palette throughout: greens, browns, golds, yellows and beiges. Canon's own note on Earth
Kingdom fashion is that colour reads class — darker for the poor, lighter for the wealthy.

**Face paint.** The white-and-red kabuki paint is canonically **Flying Opera Company**
tradition, adopted by Avatar Kyoshi as her signature and inherited by the Kyoshi Warriors:
**white symbolises treachery, a sinister nature and willingness to do harm**, the face shown
to outsiders; **red symbolises honour, loyalty and heroism**, the face shown to sworn brothers
and sisters, buried in a field of white. Shipped as a cosmetic layer with both readings.

## 6. Items

| Item | Canon |
|---|---|
| **Large earth coin** | the correct wiki name for the emblem discs. **Ten feet across with a three-foot square hole**, a physical rendering of the Earth Kingdom insignia. Canon uses: catapult shot, thrown projectile, **positioned side by side as a mobile defensive wall**, **stacked into a makeshift lookout tower**, and **ridden as a vehicle by standing in the centre hole**. All four uses ship |
| **Dual war hammers** | **Gow** channels his earthbending through them; with hammers equipped, **Earthquake Stomp** becomes a hammer strike and gains reach |
| **Hammer and chain** | canon: a sledgehammer that can be connected to an iron chain as a medium-distance weapon |
| **Meteor hammer** | two weights on a rope or chain, easily concealed; **Kori Morishita**'s weapon |
| **Kama** | sickle-type farming implement doubling as a weapon |
| **Axe, spear, polearm** | standard Earth Army issue alongside the hammers and sickles |
| **Dadao / dual broadswords** | single-edged chopping swords |
| **Hook swords** | Jet's weapon; three weapons in one, and the ends hook together to double reach |
| **Metal war fans** | Kyoshi's own fans, inherited by the Kyoshi Warriors as their main weapon; **thrown and returned** |
| **Retractable wrist shields** | Kyoshi Warrior gear; **combine edge to edge to shield the whole unit** — a genuine multiplayer formation bonus |
| **Katana** | Kyoshi Warrior sidearm |
| **Rock gloves** | Dai Li; detachable stone hands |
| **Rock shoes** | Dai Li; slide along the ground, cling to walls, hang from ceilings |
| **Surveyors' chains** | Dai Li binding weapon **thrown from the sleeves**, used specifically to inhibit other earthbenders' bending |
| **Earth Kingdom coins** | metalbending training currency; the master's lesson item |
| **Spool of metal cable** | Republic City police and Zaofu guard kit; enables grapple and **line skating** |
| **Meteorite bracelet** | Toph's; canon notes meteorite metal **vibrates when a latent metalbender is near** — the eligibility tell for the metalbending gate |
| **Meteorite ingot** | "space metal"; **easier to bend than other metals**, and canonically reformed into a **lockpick**. The premium metalbending material |
| **Jennamite (creeping crystal)** | bendable growing crystal; a trap and a building material |
| **Platinum (netherite)** | the unbendable counter-material. Plate a chest, a door or a cage in it and no earthbender in the game touches it |
| **Conical straw hat** | peasants and farmers; **secured with a string**, broad for shade |
| **Pai Sho 'Rock' tile** | the emblem in miniature; a collectible and the academy's teaching token |
| **Badgermole** | giant blind mammal, brown fur, one white stripe between two black down the back, white mask-like face patches. **Tamed by music** — canon shows nomads pacifying them with song and Prince Wu commanding two by singing. Once tamed, a beast of burden that **paves pathways and clears stone debris** |

## 7. Culture as gameplay

**Earth Rumble.** Canon rules are already a game mode: **knock the opponent out of the ring
with earthbending** to advance; the winner of the bracket challenges the reigning champion for
the **Earth Rumble belt**; the host offers **prize money to any spectator who thinks they can
beat the champion**. Shipped as a bracket of NPC fighters in the Gaoling cavern with a
ring-out win condition rather than a health bar, an announcer NPC in the Xin Fu mould, a belt
item worn in the cosmetic slot, and an open challenge that any player in the stands can
accept — which is how Aang got into it. **Badgermoles clear the ring between bouts**, which is
both canon and the excuse for a tame badgermole to be standing there when the player first
needs one.

**Badgermoles and music.** Canon is unusually specific: badgermoles **enjoy music, which puts
them in an almost tranquil state in which one can get them to do nearly anything**. Playing a
note block sequence, a jukebox disc or a goat horn near a wild badgermole pacifies it; a full
taming produces a mount that tunnels, paves paths and clears debris. Hostile if approached
without music. They are also the earthbending master NPC in every sense that matters — the
gate in section 3 is them.

**The Dai Li.** Canon's secret police: earthbending masters whose skill **surpassed even the
Royal Earthbender Guards**, housed in the palace's west wing, using rock gloves, rock shoes,
wall-clinging and sleeve-thrown surveyors' chains. In game they are an elite hostile faction
in the wealthy quarter and the mountain city, and the only source of the rock glove and rock
shoe items. Their signature is verticality: they attack from ceilings and sheer walls that the
player cannot reach until **magnetization** is learned. A Dai Li patrol that has spotted the
player does not charge — it **waits**, which is both neutral jing and the correct read on the
faction.

## 8. Sound

Per the master spec, generated through the ElevenLabs SFX API, four cues per ability (windup,
release, impact, loop), and generated in this phase only — not up front.

Earth's palette is the heaviest in the project and the least bright. The low grind of stone
sliding on stone for every windup. A dry, hard crack for rock splitting or a fissure opening.
For **Earthquake Stomp**, a genuine sub-bass thud with a long tail — the one sound in the mod
that should be felt more than heard. Gravel patter and small debris skittering for every
impact. A sustained grinding rumble as the loop under **Earth Wave** and **Earth Tunneling**,
pitched to the player's speed. Sand is the exception: a dry hiss, closer to the water and air
palettes, matching the style's canon kinship with them.

Three sub-arts get their own voices. **Metalbending** groans and rings — a stressed structural
creak on the squeeze, a bright tensile ping on release, and cable work gets a zip and a whip
crack. **Lavabending** hisses and roars: a wet crackle on phase change, a low furnace roar for
streams, a sharp sizzle on contact. **Seismic sense** is the quietest thing in the mod — a
soft low pulse on activation and a barely-there ping per detected entity, with all other
ambient sound ducked while it is active, so the overlay reads as a different sense rather than
a HUD.

## 9. Open items

**Abilities awaiting visual reference** (would benefit most from screenshots):

- **Earth Wave** — the riding posture is described in canon but not in enough detail to
  animate confidently, and it is the most visible movement ability in the set.
- **Dust-stepping** — the illusion depends entirely on the cadence of the walk.
- **Rock Gloves** — the detach-and-grab moment, and how the Dai Li hold themselves while
  hanging from a ceiling.
- **Lava disc** — the spin-up on the palm, and how three small rocks become one disc.
- **The Hung Gar / Southern Praying Mantis split** — the two sets need to be visibly different
  or the second one is not worth authoring. Reference for Toph's low, short, constantly
  stepping style against the standard rooted forms would settle it.
- **Metalbending's squeeze** — the single most important readable beat in the master tier, and
  currently the least documented.

**Unresolved scope questions:**

1. **Three master gates is a lot.** Seismic sense, metalbending and lavabending are each
   gated separately, which is canon-correct (one in a hundred earthbenders metalbends) but is
   three trials in one phase where fire had one. Options: ship lavabending in Phase 5 with the
   remaining sub-elements, or collapse the metalbending coin lesson into the badgermole trial.
   Recommendation: defer **lavabending** to Phase 5. It is also the only earth ability needing
   the full VFX stack, so deferring it removes the phase's only non-block rendering work.
2. **Badgermoles as a rideable mount** — a large custom entity with tunnelling behaviour,
   music-taming and a saddle is a meaningful addition to Phase 3 scope, comparable to the Ran
   and Shaw question in Phase 1. The master gate needs badgermoles to *exist*; it does not
   need them to be rideable.
3. **Real lava writes** — default off is the safe call, but a lavabender whose lava is not lava
   may feel hollow. Needs a play test before the flag's default is final.
4. **Large earth coin** as an item, an entity, or both. The ridden and stacked-tower uses
   demand an entity; the thrown use is cheaper as an item.
5. **Sandbending as a separate animation set.** Canon says the style resembles air- and
   waterbending rather than earthbending. One ability currently carries that whole idea. If
   Si Wong settlements ever ship, it deserves more.
6. **Serene Seasons dependency** for the spring passive, or a self-contained season model. The
   master spec lists no seasons mod; a configurable slice of the world-day cycle is the
   fallback and is assumed here.
7. **Journal cap tuning.** The per-player live-edit cap governs both server memory and how
   often abilities silently degrade to construct-only. It needs a number from a multiplayer
   test, not from this document.
