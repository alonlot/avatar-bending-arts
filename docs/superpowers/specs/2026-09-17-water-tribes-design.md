# Water Tribes — Content Design (Phase 2)

Date: 2026-09-17
Parent: `2026-09-17-avatar-bending-arts-design.md`

Every entry traces to a named technique or description on the Avatar wiki. Source pages:
*Waterbending*, *Water Tribe*, *Northern Water Tribe*, *Southern Water Tribe*, *Foggy Swamp
Tribe*, *Foggy Swamp*, *Agna Qel'a*, *Northern Water Tribe Royal Palace*, *Spirit Oasis*,
*Bloodbending*, *Healing*, *Waterbending scroll*, *Betrothal necklace*, *Ice dodging*,
*Architecture in the World of Avatar*, *Weaponry in the World of Avatar*, *Military of the
Water Tribe*, *Fashion in the World of Avatar*, *Body markings in the World of Avatar*.

## 1. Identity

Water is **the element of change**. It is the only element whose entire identity is
*transformation*: the wiki states plainly that **the mark of a master waterbender is the
ability to swiftly change from one state of water to another and rapidly switch techniques
mid-combat**. Pakku's demonstration is the thesis statement of this spec — he *deflected a
stream of water, froze it, and used it to slide behind Katara and counterattack*. That
sequence is three phases of water in one exchange, and this mod is built around it.

Where fire generates, water **manipulates a source**. Where fire has no defense, water is
**defense first** — the wiki: waterbending "employs defensive techniques that can be
transformed into attacks and counters, defense into offense," achieved through **control**,
turning the opponent's strength against them rather than harming them directly. Firebenders
attack first; waterbenders wait and turn the attack around.

**Martial art: Tai Chi** (taijiquan — Yang and Chen styles, plus Gu Ruzhang's line).
Continuous circular motion, push and pull, weight transfer, softness over hard aggression.
The two jings — **Tui, "push"** and **La, "pull"** — are the literal mechanical vocabulary.

Canon hands us an unusually precise animation reference: the in-show **waterbending scroll**
is drawn from the **24-step Tai Chi form**, and the wiki names the postures figure by figure.
Those names are used throughout the animation column below:

| Figures | Posture |
|---|---|
| 1-4 | **Beginning Posture** (Ch'i Shih) |
| 5-7 | **Grasp Sparrow's Tail, Ward-off Left** (Lan Ch'iao Wei, P'eng, Tso) |
| 8-10 | **Turn and Strike with Heel** (Chuan Shen Teng Chiao) |
| 11 | **Squatting Whip** (Tan Pien Hsia Shih) |
| 12 | **Brush Left Knee and Twist Step** (Tso Lou Hsi Yao Pu) |
| 13-18 | **Single Whip** (Tan Pien) |
| 19-20 | **Grasp Sparrow's Tail, Press** (Lan Ch'iao Wei, Chi) |
| 21-22 | **Grasp Sparrow's Tail, Push** (Lan Ch'iao Wei, An) |

**Three styles, one roster.** The wiki separates Northern (defensive, strategic,
architectural), Southern (aggressive, offensive) and Foggy Swamp (rigid, straight-backed,
stiff propeller-like circular arms, pronounced foot movements, little ice, plantbending).
These are *animation variants over the same abilities*, selected by which settlement taught
you, not three separate ability trees. Pro-bending style is canon but post-war and mostly
out of scope; one technique borrowed from it is labelled as such.

### Chi conditions

| | |
|---|---|
| Stronger | night; **absolute zenith at full moon**; rain and snow; cold biomes and winter; standing in or adjacent to water |
| Weaker | hot/dry biomes, desert, nether; **no water source in range** |
| **Negated** | **lunar eclipse** (not solar — the moon's absence is total loss of bending) |

Two further canon weaknesses become real mechanics, not flavor text:

- **Binding.** Waterbending is "almost entirely dependent on the movement of the bender's
  arms." Arm-bound or chi-blocked states disable everything except the lower-body and
  breath-driven abilities (#3 shift, #9, #10).
- **Lightning.** Impure water conducts. Holding a water construct while struck by lightning,
  or while a firebender's Lightning ability connects, takes amplified damage. This is how
  Mako beat Ming-Hua.

## 2. Abilities

L = left click, **hold L** = charge, R = modifier, shift = third variant.

**The phase-change rule.** Every ability that produces a body of water accepts **R to freeze
it**. This is the mod's signature verb and it recurs from the first Novice scroll to the
Master gate. Frozen constructs become hard, heavy, block-damaging and *persistent*; liquid
constructs are fast, cheap and controllable. See deviation **D1** in section 2.4.

### Novice — common scrolls

| # | Ability | Canon technique(s) | Inputs | Animation reference |
|---|---|---|---|---|
| 1 | **Stream the Water** | *stream the water*; *water manipulation*; *condensation*; *water skin* | L: draw a mass from any source and hold it orbiting the lead hand · hold L: larger mass, higher chi drain · R: **freeze the held mass solid** — it becomes a carried ice bolus · shift: return the water to its source | **Beginning Posture (Ch'i Shih)**, verbatim: feet shoulder-width, knees soft, both arms float up from the thighs to chest height with palms down, then palms turn over and draw back toward the belly as the water lifts with them. Weight stays centered. The shadowed opening-sequence waterbender — Pakku. |
| 2 | **Water Bullet** | *water bullet*; *water blast*; *snowball*; *ice projectiles* | L: compress the held mass and drive it out · hold L: scaled-up water blast, wave-like, knockback · **R: throw it frozen** — the mass leaves as a solid ice slug that shatters and leaves ice on impact · shift: snowball (snow biomes; cheap, low damage) | **Grasp Sparrow's Tail, Push (Lan Ch'iao Wei, An)**: weight rocks back onto the rear leg while both palms draw in and down past the ribs, then the rear leg drives the hips forward and both palms press out at chest height. The water goes where the palms go. Hama's water bullet at Katara; Sangok's snowball. |
| 3 | **Water Whip** | *water whip*; *water lashing*; *partial ice whip*; *water kick* (pro-bending) | L: lashing tendril · hold L: longer, heavier whip · R: **partial ice whip** — freeze the far end around the target and haul them in · shift: **water kick** — high arcing kick drives a low stream | **Single Whip (Tan Pien)**: the rear hand closes into a hook and extends behind, the waist turns, and the lead palm sweeps out horizontally across the body. The whip trails the lead palm and cracks at the end of the turn. This is the move Katara actually learned off the scroll. The kick is Korra's first pro-bending match — see deviation **D7**. |
| 4 | **Water Shield** | *water wall / water shield*; *water sphere shield*; *ice wall* | L hold: compressed disc of water tracks the crosshair and deflects projectiles · R: **freeze it into a standing ice wall** placed in the world · shift: water sphere shield enclosing the bender | **Grasp Sparrow's Tail, Ward-off Left (P'eng, Tso)**: left forearm rises across the body palm-inward, right palm settles low at the hip, 70% of the weight on the rear leg. The parry is a *circle*, never a flat block. Katara against Zuko. Canon caveat becomes a mechanic: the shield **needs compression or it fails** — Katara's hasty shield at the Spirit Oasis did not stop the fire — so an uncharged shield blocks little. |
| 5 | **Ice Claws** | *ice claws*; *ice gauntlet*; *condensation* | L: melee strikes with frozen claws · R: fire the claws forward as darts · shift: ice gauntlet — a hand sheath that parries | Hands chamber at the hips palms-up, fingers splayed; water spirals around each finger and locks with a snap. Strikes are short raking arcs from a high guard, elbows in. Hama's demonstration to Katara. Canon: the technique **uses very little water**, so it is the one attack that works off pure condensation with no source nearby. |

### Adept — rare scrolls

| # | Ability | Canon technique(s) | Inputs | Animation reference |
|---|---|---|---|---|
| 6 | **Water Cloak** | *water cloak*; *octopus form*; *multiple water whips*; *water rope*; *crushing grip of seas* | L: cloak with tentacle arms that auto-parry and grab · R: **octopus form** — six tendrils striking and intercepting independently · shift: **freeze the tendril tips** into ice spears mid-swing | Both arms circle overhead and down, water climbing the back and settling across the shoulder blades; the tendrils track the elbows and shoulders, not the hands, so the bender can keep a guard while six arms work. Katara against Azula in the Crystal Catacombs; Ming-Hua's variant grows the arms straight out of the torso. |
| 7 | **Ice Spear** | *ice spear*; *ice disc*; *ice projectiles*; *iceberg spike* | L: freeze a stream into a spike and fire it · hold L: **iceberg spike** erupts upward from water or ice beneath the target · R: fan of ice discs · shift: plant a spear as a climbable anchor | **Turn and Strike with Heel (Chuan Shen Teng Chiao)**: pivot on the ball of the rear foot, wrists cross at the chest and then split apart as the heel kicks out. The spike leaves along the line of the front arm at the instant the heel lands. Pakku firing on Katara; Katara's spear stopped an inch from Yon Rha; the Northern Tribe's offshore spikes. |
| 8 | **Ice Prison** | *ice prison*; *ice dome*; *ice cover*; *quiet grip of ice*; *creeping ice*; *ice line* | L: **creeping ice** races along the ground and locks the target's feet · hold L: **ice dome** — envelop the target in water, then seal it · R: **ice prison**, full encasement, high chi · shift: **ice line** — a row of twisting columns | **Brush Left Knee and Twist Step (Tso Lou Hsi Yao Pu)**: the left palm sweeps down and across the knee while the right palm pushes forward at head height and the body steps in. The low sweep is what lays the creeping ice; the high push is what seals it. Katara's dome on Zuko at the Spirit Oasis; Katara pinning Azula in the Comet-Enhanced Agni Kai; Unalaq's ice line. |
| 9 | **Ice Sled** | *ice sled*; *ice ramp*; *ice ladder*; *ice hook*; *slip over ice*; *mist-stepping*; *water gliding* | L: form a sled/surfboard and ride it at speed · R: **ice ramp or ladder** up a vertical surface; **ice hooks** where the surface is sheer · shift: **mist-stepping** — small ice pillars form under each footfall | **Squatting Whip (Tan Pien Hsia Shih)**: the body drops low along the rear leg with the lead hand skimming just above the ground — literally the posture for laying a surface and then riding it. Katara's ice surfboard at the Serpent's Pass; Ming-Hua's hooks up P'Li's prison wall. Mist-stepping is the waterbending derivative of the Flying Opera Company's dust-stepping. Canon: **the lower body can bend** — so this survives arm-binding. |
| 10 | **Ice Breath** | *ice breath*; *steam manipulation*; *condensation*; *phase change* (gas) | L: cone of freezing vapor · hold L: deep breath, then a cloud of freezing mist · R: **steam screen** — flip the phase the other way and boil a source into concealing fog · shift: condense vapor from the air to refill the water skin | **Zero arm motion**, and that is the point — the water counterpart to Fire Breathing and the reason it works when bound. Deep diaphragmatic inhale, shoulders dropping, chin tucked, a held beat, then a long exhale with the head driving forward and the spine unrolling. Katara freezing Jet to a tree; Katara's steam cloud hiding a ship. |
| 11 | **Water Spout** | *water spout / water vortex / water tower*; *water drill*; *maelstrom*; *water slide* | L: rise on a coiling pillar, mobile while raised · hold L: greater height — **capped by available water**, per canon · R: **water drill** — the spinning column projected forward to bore through blocks · shift: **maelstrom** on open water, pulling entities in | Both palms describe continuous vertical circles on opposite phase while the hips rotate beneath — circle-walking done with the arms. The spout coils like a snake around the lower body and lifts it clear of the surface. Aang's first spout; Pakku fighting firebenders during the siege; Unalaq's drill at the spirit portal. |
| 12 | **Water Rings** | *water ring*; *rings of water*; *razor rings*; *suspending rain* | L: one, two or three rings orbiting the body — defensive, and a firing platform · R: **razor rings** — the rings sharpen and cut · shift: **suspending rain** — during rain, freeze every droplet in the vicinity in place for a few seconds, halting projectiles through the field | Arms sweep in horizontal circles at three heights — waist, chest, overhead — the torso spiralling between them so no ring ever stops. Pakku's ring against Katara; Kya against Zaheer on Air Temple Island; Katara's razor rings against the swamp monster; the suspended rain in front of Yon Rha. |

### Master — taught by the master NPC only

| # | Ability | Canon technique(s) | Inputs | Animation reference |
|---|---|---|---|---|
| 13 | **Phase Change** | *phase change*; *water pinwheel*; *partial ice whip*; *ice tunneling* | L: instantly re-phase every construct you own — liquid / ice / gas — with no re-cast · R: **counter-phase** — seize an incoming enemy water or ice construct and change its state, stealing it · shift: **ice tunneling**, swim through solid ice; **water pinwheel** while blocking | Pakku's counter, animated exactly as the wiki describes it: a rising **Ward-off** turns the incoming stream aside, the body drops into **Squatting Whip** as the palm flattens and freezes the water into a sheet, then the lead foot steps onto it and the bender slides through behind the opponent. Three beats, three phases. This is the mastery animation the whole roster is built toward. |
| 14 | **Healing** | *healing*; *watery glove*; *body temperature control*; *spirit water* | L hold: watery glove, self-heal, **silvery-blue glow** · R: heal a targeted ally · shift: **cleanse** — remove poison, wither and the brainwashing/confusion debuff | Both hands are submerged, then lifted with the water clinging to the palms; slow circular passes travel *along the limb*, following a chi path rather than hovering over the wound. Almost no lower-body movement; breath is long and even. Katara's discovery at the creek after Aang burned her; Yagoda's beginner class. Canon limits are mechanical limits: it does not repair everything, and **it cannot restore severed bending**. |
| 15 | **Plantbending** | *plantbending*; *water extraction from plants*; *solutions* | L: seize vines, leaves, kelp and roots near the target and bind them · hold L: Huu's **vine construct** — a hulking plant body that fights alongside you for a duration · R: **drain** nearby plants to refill your water, withering them · shift: bend any water-bearing liquid (potion, stew, wine — Kirima froze bent wine to trip guards) | Foggy Swamp style, and deliberately *not* Tai Chi: rigid straight back, stiff circular propeller-like arm rotations, pronounced audible foot placement — step-and-shield with both forearms, then step forward into a single elegant punch. Huu, Tho and Due on the Day of Black Sun. Taught only in the swamp village — see deviation **D4**. |
| 16 | **Bloodbending** | *bloodbending*; *body fluid manipulation* | **Full moon only.** L: seize one target — lift, hold, drag · R: marionette pull, forcing movement · no shift variant | Everything else in this spec is round; this is not. Canon: the forms "resemble how a puppeteer controls a marionette," **rigid and abrupt** rather than flowing — hands hooked into claws, fingers tensed and twitching, elbows jerking upward in short arcs, the whole body leaning back against the weight of a body being pulled. Hama in the woods; Tarrlok in City Hall. See section 2.5. |

### 2.1 Passives

| Passive | Canon | Effect |
|---|---|---|
| **Lunar attunement** | the moon was the first waterbender; power is stronger at night, at its **absolute zenith during a full moon** | chi regen and construct size scale with moon phase and with night; at full moon, ability cost drops sharply and construct mass roughly doubles |
| **Lunar eclipse** | the moon's absence is a **complete loss** of waterbending | all abilities disabled for the duration; existing constructs collapse. Deliberately harsher than fire's solar eclipse, because canon is harsher |
| **Rain and snow** | "a waterbender's power is also enhanced during the rain, for obvious reasons" | during precipitation, every ability may draw from the weather with no source block; chi regen bonus. Snow and cold biomes give a smaller standing bonus |
| **Water source proximity** | canon's defining weakness — power scales with water in the vicinity | a scaling radius check on water, ice, snow, cauldrons, rain and the **water skin**. Away from all of it, only Ice Claws and Ice Breath remain usable, both via **condensation** |
| **Healer's touch** | healing was the only waterbending taught to Northern women; Katara becomes the best healer in the world | a standing passive even before ability #14: slow out-of-combat regeneration while standing in water, and a small bonus to potion/food effects applied to nearby allies |
| **Push and pull** | defense flows into offense; waterbenders wait, then turn the attack around | blocking or deflecting with #4 or #12 opens a short window in which the next offensive ability costs less and hits harder. The counter-attacking element, mechanically |
| **Arm dependence** | "almost entirely dependent on the movement of the bender's arms" | arm-bound, grappled or chi-blocked states disable everything except #3 shift, #9 and #10 |
| **Conductivity** | impure water conducts; Mako defeated Ming-Hua this way | holding a liquid construct when struck by lightning amplifies the damage. Freezing it first removes the penalty — another reason to press R |
| **Emotional state** | an inexperienced bender losing their temper gains force and loses control | at low health, constructs grow but accuracy and control degrade |

### 2.2 Master gate — the chi-path mannequins, Pakku's school, and the full-moon rite

Water has no single twenty-statue chamber the way fire has the Dancing Dragon. Canon instead
gives three separate, well-documented gates, and the mod uses all three in sequence.

**Awakening — Pakku's school.** The waterbending training ground in the ice city. The master
NPC drills the scroll form; the trial is to reproduce the **24-step sequence** on moving
targets — the same postures the ability animations are authored from, performed as a rhythm
challenge. Passing awakens water. Canon note worth preserving as flavor rather than as a
gameplay restriction: the historical Northern school **refused to teach combat to women**,
and Katara's duel with Pakku ended that. The master NPC's dialogue carries the change; the
mod does not gate anything by player appearance.

**Master trial, part one — the healing huts.** Canon: the huts are "small classroom-like
structures, housing **mannequins with human chi paths carved into them**." The trial is a
precision minigame on a mannequin: route water along the carved path, in order, without
crossing a branch, against a timer. Succeeding grants **Healing** (#14). This is the one
Master ability that is not a weapon, and putting it first is deliberate — the show teaches
healing before it teaches anything lethal.

**Master trial, part two — the full-moon rite at the Spirit Oasis.** Runs only on a full
moon. Canon: "during each full moon, the tribe makes an offering to the spirits in thanks for
their protection by placing food and objects beneath the oasis gate." The player carries an
offering through the moon gate, over the moon bridge, and places it while **Tui and La**
circle the pond. The master then requires **Pakku's counter** — deflect the incoming stream,
freeze it, ride it behind him — performed live. Completing it grants **Phase Change** (#13),
which the wiki names outright as the mark of a master, and **Plantbending** (#15) becomes
purchasable from the Foggy Swamp elder afterward.

### 2.3 How Bloodbending is handled

Canon is unambiguous and unflattering: bloodbending was **invented by Hama in a Fire Nation
prison built to hold waterbenders**, it is "deemed to be a dark art," and **it was outlawed
after the Hundred Year War with Katara leading the motion**. It is not something a Water
Tribe master would teach. So the mod does not let one teach it.

| | |
|---|---|
| **Not from the master NPC** | the Pakku-style master refuses it explicitly in dialogue, naming the ban |
| **Source** | **Hama's scroll**, rare loot in a Fire Nation prison structure — the canon site of its invention. The player must go looking |
| **Hard gate** | **full moon only**, per canon. Yakone, Tarrlok and Amon bent blood without one; the player is not any of them, and psychic bloodbending is out of scope |
| **Consequence** | learning it is permanent and public. Water Tribe NPCs turn hostile-neutral; the master will not teach further techniques; the ice city's canal locks refuse to open. This mirrors Katara's own reaction to Hama |
| **Resistance** | canon: a waterbender of similar or greater skill can break the hold. Master-tier water players get a struggle-free window; the Avatar State would negate it entirely, but that is out of scope per the master spec |
| **Not included** | **bending severing** (Amon's forehead technique) and **psychic bloodbending**. Permanently removing another player's element is not a mechanic this mod wants, and both are explicitly Yakone-line abilities |
| **Config** | a server flag disables the scroll's spawn entirely, off by default for servers that want none of it |

### 2.4 Deviations

| # | Deviation | Why |
|---|---|---|
| **D1** | **Freezing a thrown mass (R) is available from Novice tier.** Canon makes phase change the mark of a *master*. | It is the mod's signature verb and has to be learnable early or the element never reads as water. Mitigated by scaling: the Novice freeze is small, slow to set, and the ice is brittle and short-lived. **Phase Change** (#13) is what makes it instant, free-form, mid-flight and applicable to *enemy* constructs — the master-tier version stays master-tier. |
| **D2** | **Ice constructs persist as real world blocks** and melt on a timer. | Canon ice is transient. Minecraft has real ice blocks and players will expect to build with and shelter behind them. Melt timers scale with biome temperature, which keeps the canon hot-biome weakness meaningful. |
| **D3** | **Bloodbending is learnable at all.** | Canon outlaws it. Handled by section 2.3 rather than omitted, because the technique is too central to the show to leave out, and the ban is more interesting as a mechanic than as a missing feature. |
| **D4** | **Plantbending is available to any waterbender** who trains with the swamp village. | Canon frames it as a Foggy Swamp speciality developed by Huu, though Hama was unsurprised by it. Requiring travel to the swamp settlement preserves the regional identity without locking the player out by origin. |
| **D5** | **Healing applies to other players and to NPC allies.** | Canon healing is person-to-person, so this is a small stretch only in that it is a targeted multiplayer action rather than a scene. |
| **D6** | **Water kick** (#3 shift) is **pro-bending style**, which is post-war and not Aang-era. | It is the cleanest canon precedent for lower-body bending, which the arm-dependence passive needs a counterweight for. Labelled as a later-era technique in the scroll's in-game text. |
| **D7** | **Suspending rain halts projectiles**, not just raindrops. | Canon shows it as an atmospheric effect only. Giving it a defensive function is what makes it worth a slot. |
| **D8** | **Lunar eclipse is a deterministic schedule**: every 8th full moon, night ticks 16000-20000 of that night. | Vanilla has no eclipse. Open item 6 recommends a shortened window over a whole night of total loss; four in-game hours (~3.3 real minutes) keeps the canon "complete loss" without benching the class for a full night. Period is the server config `lunar.eclipse_period_full_moons`. |
| **D9** | **ADEPT tier is granted on learning all five Novice water abilities.** | No spec or plan grants Adept. Promotion is checked once per second, so it also covers `/bending learn` and trial-taught abilities. |
| **D10** | **Masters and elders are interaction blocks with chat dialogue**, not NPC entities. | NPC behaviour is master-spec Phase 5 (ruling P-3). |
| **D11** | **Plantbending costs 16 emeralds** at the banyan elder. | The spec says "purchasable" without a price (ruling P-6). |
| **D12** | **The waterbending submarine is cut.** | Section 8 open item 2 recommends it; only the hull survives as a static wreck idea. |

## 3. Structures

### Agna Qel'a — Northern ice city (primary settlement)

Canon basis: huge, **multi-tiered**, built into and out of giant **ice cliffs**, "built almost
completely using ice," with **structural supports fashioned from whale bones**. Buildings are
adorned with **ice carvings honoring family histories, elders and legends**. Protected by
**high walls of ice and an ice gate**, and a **canal lock system passable only by
waterbending**. The canal network is Venice-derived; canoes are poled by waterbenders.

| Feature | Block translation |
|---|---|
| City blocks and dwellings | packed ice and blue ice masses, snow block infill, ice windows; light blue and white concrete for painted trim |
| Whale bone supports | **bone block** ribs, arches and roof beams — visible inside every large span |
| Ice carvings | custom carved-ice blocks (a small family of directional models), one per building facade |
| Outer defense | tall packed-ice curtain wall with a blue-ice gate; **offshore field of engineered iceberg spikes** in blue ice, angled outward |
| Canals | waterlogged channels between tiers, bridged by packed-ice arches; canoe entities poled by NPC benders |
| **Canal lock** | a sealed chamber with a lower and upper gate. A boat enters, the gate closes, and the water level *rises* — no redstone. Opening it is a **bending-only interaction**: it responds to a water ability being cast at the lock stone. Non-benders cannot enter the city by water |
| **Royal Palace** | highest tier. Multi-tiered **pyramid** of packed ice, grand staircase flanked by **totem poles of animal spirits** (custom carved spruce/bone column blocks), ringed by a pool with **artificial waterfalls** fed from pipes below; interior arch on four pillars, two cauldron-shaped ice sculptures, Water Tribe insignia carvings, an artificial waterfall behind the arch |
| **Healing huts** | small ice classrooms containing **chi-path mannequins** — custom blocks with glowing line textures. Master trial part one |
| **Armory** | on the warrior training grounds; doubles as the war-planning room. Weapon racks, and a few captured Fire Nation uniforms on stands, per canon |
| **Pakku's school** | open ice courtyard with training targets and a water channel. Awakening trial |
| Loot | Novice scrolls throughout; Adept scrolls in the palace and armory |

### Spirit Oasis (inside the ice city, walled)

Canon basis: a secluded **cove at the base of a waterfall behind the chief's temple**,
perpetually **warm, verdant and tropical** despite the surrounding ice. The wiki calls the
layout a **Chinese garden** — enclosed walls, pond, rock works, trees and flowers, a **moon
gate** and a **moon bridge**. Two koi circle in the pond: **Tui white with a black forehead
marking, La black with a white marking**.

Block translation: a walled pocket of grass, flowers, jungle/azalea foliage and a small pond,
sealed off with packed ice walls so the contrast is visible from outside. No snow layer
inside, no ice on the water — an explicit biome/temperature override so it never freezes.
Custom **moon gate** (a circular aperture block set) and a small arched **moon bridge**. Two
custom koi entities on a fixed circling path. Offerings placed beneath the gate on a full
moon. This is where the **vial of Spirit Oasis water** is obtained, once.

### Southern Water Tribe village (secondary settlement)

Canon basis: originally **igloo-like structures**; after the Southern Raiders' attacks, most
residents **slept in tents made of sealskin**. Interiors: **animal pelts over bamboo floors**,
a sleeping tent at one end, **ceremonial animal headdresses, spears and animal skins on the
walls**, a **square fire pit in the center bordered by a single line of bricks** with mats on
all four sides, and a **stew post suspended from the ceiling** above the fire. Post-war, the
capital was rebuilt with larger ice and snow construction like its sister tribe.

Two variants generate, and which one you get is worth making visible:

| Variant | Build |
|---|---|
| **Raided village** (common) | sealskin tents — white and brown wool/leather canopies over spruce and bamboo frames; bamboo plank floors; brown carpet "pelts"; a campfire ringed by a single course of bricks; a cauldron on a chain above it; item frames holding spears and carved headdresses on the walls. A defensive snow wall, hastily built and gapped |
| **Rebuilt town** (rarer) | packed-ice and snow-block buildings in the Northern manner but lower and squarer, a gated compound with **watchtowers**, an obstacle course and sub-level pens per the Southern compound description |

Loot: Novice scrolls; the **jaw blade**, **battle club** and **boomerang** as village-tier
weapons; ice-dodging quest hook from the village elder.

### Foggy Swamp stilt village (swamp biomes)

Canon basis: "people live in **small huts supported a few feet above ground to protect them
from flooding**." Tribespeople navigate by **skiff**, wear greens and browns, and revere the
**banyan-grove tree** at the heart of the swamp — the source of Huu's enlightenment and the
symbol of everything in the swamp being one organism.

Block translation: mangrove and jungle wood huts on **stilt legs of stripped logs and fences**
standing in shallow water, connected by plank walkways with no railings; roofs of moss,
hanging leaves and mangrove roots; a raised central platform with a communal fire pit;
**skiff boats** moored beneath. Catgator pens. Greens and browns throughout — no ice anywhere,
matching the canon note that swampbenders rarely use it.

At the center of the swamp, separate from the village: the **banyan-grove tree**, a very large
custom tree with a hollow root chamber and hanging aerial roots. Meditating at it is the hook
for **Plantbending**, and the Foggy Swamp elder is the NPC who teaches it.

**Rendering note.** Per the master spec, sealed builds must be reviewed with `cut=z` in the
textured renderer before committing — and water is the worst offender in the project. The
**canal lock chambers**, the **ice domes and tiered interiors** of Agna Qel'a, and the
**walled Spirit Oasis** are all builds whose insides are the entire point and which render as
opaque white masses from outside. Use `cut=z` **and** `hide=water`, because the canals will
otherwise fill every cutaway with blue. The iceberg spike field should also be checked in the
textured viewer rather than the flat renderer: blue ice on white ice reads as nothing at all
in the flat pass, exactly the failure mode the Death Eater cobwebs produced.

## 4. Armor

| Set | Canon | Notes |
|---|---|---|
| **Water Tribe parka** | heavy **hooded fur coat**, lined and trimmed, exterior bearing **wave designs**; women's with a fur or leather **belt-wrap tied below the chest**, men's untied with **string-like fur hangings from the collar**; fur-trimmed leggings; **mukluks** | the common set; cold-immunity and freezing resistance. Blues, purples and whites — Northern men darker blue, royalty and Northern women toward purple |
| **Southern warrior kit** | gray **greaves and bracers** each marked with a small white circle; bone-headed spear; **black and white face paint in a wolf-like pattern** applied before battle | light armor, movement-friendly; the aggressive Southern style's set |
| **Water Tribe wolf armor** | Hakoda's invasion force: **wolf-head helmet**, bracers, greaves, and a **hexagonal blue shield rimmed in white bone-like material, notched on each side to fit a spear through** | the iconic Day of Black Sun silhouette. The shield notch is modelled and functional — spear and shield can be held together without the shield blocking the thrust |
| **Northern Water Warrior** | elite master waterbenders who defended the ramparts of Agna Qel'a; **hoods and face masks covering the mouth**; **three red lines across the forehead** over the black-and-white paint | the bending-tier set: bonuses to construct size and to chi regen at night |
| **Foggy Swamp** | greens and browns; **single giant leaf hat**, loincloth, armbands, shin and forearm wrappings; **barefoot and bare-chested** for men, skirt and chest bands for women; armor is only **simple wooden chest and arm guards** | almost no protection, large movement and swim bonuses, and the plantbending style variant |

Palette throughout: blue, purple and white, with fur brown, bone white and gray. The Foggy
Swamp set is the deliberate outlier — canon points out that swamp water is green, so the
tribe still wears the color of its element.

## 5. Items

| Item | Canon |
|---|---|
| **Water skin / pouch** | the standard traveling kit; carries a bendable water supply into deserts and cities. Refilled from any source, or from **condensation** and **plant draining**. The single most important non-weapon item in the element |
| **Waterbending scroll** | ancient, authentic, illustrated with the **24-step Tai Chi postures**; canon price **two hundred gold pieces**, so it is expensive rare loot and a valuable trade good, not common drop |
| **Vial of Spirit Oasis water** | "special properties" — canonically **revived Aang after a fatal lightning strike**. One-use, one-per-world from the oasis, revives on death |
| **Battle club** | base carved from a **polar bear femur**; heavy ball head and a **hooking notch for catching enemy weapons** — the notch disarms |
| **Jaw blade** | the sharpened **jawbone and teeth of an arctic wolf**. One edge saws, the other scrapes hides — and it **amplifies environmental vibrations**, which becomes a held-item intruder detector |
| **Boomerang** | small L-shaped metal weapon that returns to the thrower when thrown correctly |
| **Whale's tooth scimitar** | made from the tooth of a whale dolphin |
| **Machete with whale teeth** | teeth set along the dull side of the blade |
| **Bone-headed spear** | wooden haft, bone head; the shared Northern and Southern warrior weapon, used for fishing as well as war |
| **Axe** | blue-and-white blade, medium white handle |
| **Flower throwing stars** | Misu's — **freeze the water inside living blossoms** to make them rigid and sharp, then propel them by bending. Fragile; they shatter on a hard block |
| **Tangle mine** ("Stink 'n Sink") | bamboo frame, dried animal skin, filled with skunk fish and seaweed; floats and detonates on contact. Hakoda's invention |
| **Portable water pump** | Roku-era anti-firebender device; a placeable that suppresses fire in a radius |
| **Betrothal necklace** | hand-carved: a **blue stone pendant on a navy choker**, made by the giver. See section 6 |
| **Ice-dodging marks** | **Mark of the Brave**, **Mark of the Wise**, **Mark of the Trusted** — painted on the forehead at fourteen. Cosmetic with a small stat rider each |
| **Waterbending-powered submarine** | Day of Black Sun craft; moves only while a waterbender is aboard bending, and fires **ice torpedoes**. Large-scope, flagged in section 8 |
| **Swamp skiff** | flat-bottomed boat propelled by the rigid Foggy Swamp propeller motion; faster than a vanilla boat for a bender |
| **Sea prunes, seaweed bread, seaweed noodles, seaweed cookies** | Water Tribe cuisine; sea prunes are the tribe's favorite. Minor cold-resistance and chi-regen foods |

## 6. Culture as gameplay

**Ice dodging.** Canon: at **fourteen**, a boy is taken to sea by his father and challenged to
**guide the boat through iceberg-studded waters** while the father watches and does not
interfere. On success the father paints a mark on his forehead for the virtue most shown —
the **Mark of the Wise** for leadership and decisiveness, the **Mark of the Brave** for
courage, the **Mark of the Trusted** for steadiness. Canon also establishes it can be adapted:
Bato ran it in **rocky Earth Kingdom waters** and declared Aang an honorary tribe member.

In-game: a timed boat run through a generated hazard lane. Which mark you receive is chosen
by how you actually ran it — fastest line, most damage absorbed, or fewest collisions — so
the three marks are three play patterns rather than a menu choice. It is the settlement's
introductory quest and the source of the first water skin.

**Betrothal necklaces.** Canon: a **hand-carved** stone pendant on a choker, made by the giver
and worn by the recipient to signify the engagement; there is **no single standard design**,
and Katara's was carved by **Pakku for her grandmother Kanna**. In the era of Yangchen,
**Akuudan and Tayagum both wore betrothal armbands instead**, using the failed carvings.

In-game: a craftable pendant with a player-chosen carved motif, given to another player. Both
parties gain a small linked buff — shared chi regen while nearby, and a death-location marker
for the partner. The armband variant is included so the item is not gendered. The heirloom
case matters too: an inherited necklace carries the carver's name, which is a nice hook for a
loot item found in the Southern village ruins.

**The Spirit Oasis.** The **full-moon offering beneath the gate** is a repeatable ritual, not
just the master trial: making an offering on a full moon grants a temporary lunar blessing.
Disturbing the koi is the one action in the settlement with a hard consequence — canon is
brutally clear about what happened when Zhao killed Tui, so harming either fish triggers a
local **lunar eclipse effect**, stripping the player's waterbending until the next full moon.

## 7. Sound

Per the master spec, generated through the ElevenLabs SFX API, per phase rather than up front.
Each ability needs windup, release, impact and loop cues.

Water's palette is defined against fire's by **pitch direction and attack shape**: fire cues
are hard-attack and decaying; water cues **swell**. The gathering draw of water pulling out of
a source and rising; the heavy sloshing weight of a held mass; a low pressurized surge on
release; a wet slap on impact; a rolling loop for streams and spouts.

**Ice is the separate palette and the mod's signature sound.** The freeze must be audible as a
distinct event on every R press: a fast rising crystalline crackle that *stops*, then settles
into a low structural groan. Ice impacts are a dry shatter with a spray of small fragments.
Creeping ice is a travelling tick that races away from the player. The ice sled is a
continuous scraping hiss with a rising pitch under speed.

Specific cues that carry their abilities:

- **Water Whip** — a rising draw into a sharp liquid crack, unmistakably a whip and not a lash of flame.
- **Ice Breath** — a long inhale with real breath noise, a held silence, then a soft hissing exhale and a crackle of frost spreading outward.
- **Water Spout** — a deep rotating rumble with a hollow core, looping without an obvious seam.
- **Healing** — the one non-percussive cue: a soft sustained chime with a watery shimmer, matched to the **silvery-blue glow**.
- **Bloodbending** — deliberately unpleasant and unlike anything else in the element: a low wet pulse at heartbeat tempo, with the ambient track ducking around it.
- **Full moon** — an ambient cue when the moon rises full, so the player learns the buff without reading the HUD.

## 8. Open items

**Abilities awaiting visual reference** (these would benefit most from screenshots):

- **Phase Change** (#13) — Pakku's deflect-freeze-slide counter is a single continuous
  three-phase action and the most important animation in the element. Written from the wiki's
  prose description alone.
- **Octopus form** (#6 R) — six independently tracking tendrils. The limb rig and how the
  tendrils attach differ between Aang's version (surrounding) and Ming-Hua's (body-mounted).
- **Foggy Swamp style** (#15) — "stiff and circular arm movements to move water like a
  propeller" plus "noticeable foot movements... step and perform an elegant punching motion"
  is the only style description in the whole project written entirely in the abstract.
- **Water Spout** (#11) — the coiling snake-of-water around the lower body and how the bender
  stands within it.
- **Bloodbending** (#16) — the marionette posture. Getting this wrong makes the ability read as
  generic telekinesis, which defeats the point of including it.

**Unresolved scope questions:**

1. **Does the canal lock ship in Phase 2?** It is a genuinely novel interaction — a sealed
   chamber whose water level responds to bending — and it is the ice city's defining feature.
   It is also the only structure in the project with moving-fluid state to synchronize.
2. **Waterbending-powered submarines with ice torpedoes.** Canon and iconic, but a rideable
   multi-passenger vehicle entity is a Phase 5 item at minimum. Recommend cutting from Phase 2
   and keeping only the hull as a static wreck structure.
3. **Huu's vine construct** (#15 hold) — a full custom entity with its own animation set.
   Same scope shape as the Ran and Shaw dragons in the Fire spec, and the same decision to
   make: ship it, or ship Plantbending without it.
4. **Spiritbending.** Canon waterbending sub-skill (Unalaq, Korra, Makittuq), and the wiki
   even records the choreography's production nickname. It is inseparable from dark spirits
   and the Spirit World, which the master spec puts out of scope. Deferred to Phase 5;
   recorded here so it is not forgotten.
5. **Style selection.** Northern / Southern / Foggy Swamp are animation variants over one
   roster. Open question: is the variant fixed by the settlement that awakened you, or
   switchable? Fixed is more flavorful; switchable is friendlier to a player who only ever
   finds one settlement.
6. **How harsh should the lunar eclipse be?** Canon says total loss. Total loss for the full
   duration of a Minecraft night event is a long time to be unable to play the class. A
   shortened eclipse window is the likely compromise and would be a **deviation**.
</content>
</invoke>
