# NPC Benders, the Avatar, Energybending and Scrolls - Design Addendum

Lane: `lane-npc-avatar`. Status: approved scope from the coordinator (HANDOFF section 1: NPC benders and
the Avatar are in scope now). This addendum extends the master spec
(`2026-09-17-avatar-bending-arts-design.md`) sections 8 (Progression) and 9 (Nations in the world),
and the "nation NPC" and "scroll" sections of the four element specs. Where an element spec says
"masters are interaction blocks, not NPC entities" (water D10, ruling P-3), this addendum replaces
that ruling: masters are NPC entities now.

## 0. Principles

1. **One cast path.** An NPC casts through `server.AbilityCaster.cast` with its own `BenderState`.
   No shortcut: learned family, equipped family, cooldown, element, tier, eclipse, element gates
   and the chi spend are the same rules a player meets.
2. **No element code edits.** This lane never edits an element's ability classes. An element's
   abilities become available to NPCs by adding a row to the lane-owned tactics table
   (`npc/NpcTactics`), once the element lane has merged them into `dev`.
3. **The martial art is the identity.** NPCs play the element's own clips (fire Northern Shaolin,
   water Tai Chi, earth Hung Gar, air Baguazhang) plus lane-owned stance, hit and bark clips in the
   same style.
4. **Original art and names.** Named masters carry original names styled like the show; no canon
   character is recreated. Skins are original procedural textures.

## 1. NPC bender framework

### 1.1 Entity

`NpcBenderEntity extends PathfinderMob`, one entity type per nation (`fire_nation_bender`,
`water_tribe_bender`, `earth_kingdom_bender`, `air_nomad_bender`) so spawn rules, biome
modifiers and renderers stay per nation. Each instance carries:

| Field | Saved | Synced | Meaning |
|---|---|---|---|
| `BenderState state` | yes (BenderCodec) | no | element, tier, learned families, chi, cooldowns |
| `NpcRank rank` | yes | yes | `RECRUIT`, `SOLDIER`, `VETERAN`, `MASTER`, `NAMED_MASTER` |
| `NpcRole role` | yes | yes | `WARRIOR`, `HEALER`, `AGENT`, `MONK`, `SAGE`, `CIVILIAN` |
| `int skin` | yes | yes | outfit variant index within the nation/role |
| `String masterName` | yes | yes | lang key of a named master, empty otherwise |
| `NpcDisposition disposition` | yes | no | `GUARD` (hostile to nation enemies), `NEUTRAL`, `HOSTILE` |

Rank decides tier and roster size:

| Rank | Tier | Families | Health | Notes |
|---|---|---|---|---|
| RECRUIT | NOVICE | 1-2 novice | 20 | barks often, flees at 25% hp |
| SOLDIER | NOVICE | 2-3 novice | 24 | patrol unit |
| VETERAN | ADEPT | 3 novice + 2 adept | 30 | squad leader |
| MASTER | MASTER | all novice + adept + 1-2 master | 40 | teaches scrolls |
| NAMED_MASTER | MASTER | full element roster | 60 | one per settlement, teaches master families, opens the Avatar's next element |

The roster is chosen deterministically from the entity's UUID and the rank's family pool
(`NpcRoster`), so the same NPC always fights with the same set, and a test can predict it.

### 1.2 The caster proxy (ruling N-1)

Every ability's `execute` takes `AbilityContext(ServerPlayer player, ...)`, and 49 fire/water
classes use the `ServerPlayer` directly. Rewriting them to `LivingEntity` would touch every element
lane at once. Instead, each NPC owns a transient **caster proxy**: a Forge `FakePlayer` subclass
(`NpcCasterProxy`) that

- shares the NPC's **UUID** (so every construct's `isOwner(e)` UUID check excludes the NPC body),
- shares the NPC's **entity id** (`setId`), so `PacketDistributor.TRACKING_ENTITY_AND_SELF` finds the
  NPC's tracker entry and every VFX/animation packet reaches each player tracking the NPC, and the
  client resolves `casterId` to the NPC,
- is never added to the level or the player list, never ticks, and has a no-op connection,
- is synced to the NPC's position, rotation, head yaw, ground state and held items right before each
  cast and each tick a construct of the NPC lives.

Damage dealt by the proxy is re-attributed to the NPC (`NpcDamageRedirect`, `LivingAttackEvent`):
the event is cancelled and the same damage type is re-applied with the NPC as the attacker (direct
entity kept unless it is the proxy). Mobs retaliate against the NPC, death messages name the NPC,
and damage from an NPC's cast to the NPC itself is cancelled. Instant self-effects of a cast
(ignition, knockback) are undone by a snapshot/restore around `cast`.

Movement families (Jet Propulsion, Flame Charge, Wind Run, Air Scooter, ...) are part of NPC
rosters (coordinator review): whatever velocity, teleport, fall-distance reset or effect a cast or a
movement construct gives the proxy is pushed into the NPC body right after the cast and every body
tick (`NpcCasterProxy.pushIntoBody`, abilities flag velocity with `hurtMarked` as for a player);
then the proxy is re-synced from the body. The decision scorer uses movement to close a long gap or
to break away when badly hurt. A GameTest proves a Flame Charge and a Jet Propulsion cast move the
NPC. A family that cannot work this way is recorded as a ruling with its reason.

Known limit (accepted): on a server with `pvp=false`, vanilla refuses damage from any `Player`
source to a player before Forge's attack event fires, so NPC bending cannot hurt players there.

### 1.3 AI

Goals (priority order):

1. `FloatGoal`
2. `NpcFleeGoal` - RECRUIT only, at 25% health.
3. `NpcBendGoal` - the combat brain (below).
4. `MeleeAttackGoal`-like close strike for non-bender roles only (civilians do not fight).
5. `NpcPatrolGoal` / `WaterAvoidingRandomStrollGoal`, `LookAtPlayerGoal`, `RandomLookAroundGoal`.

Targets: `HurtByTargetGoal` (calls nation allies within 16 blocks), `NearestAttackableTargetGoal`
for `Monster` (guards), for players whose nation standing is hostile (bloodbenders for water,
see water spec), and for NPCs of an enemy disposition.

`NpcBendGoal` each decision tick (every 10 ticks, jittered):

1. Read the situation: target distance, line of sight, own health fraction, whether a projectile or
   a bending construct is incoming within 6 blocks, whether the target is airborne, whether the NPC
   is burning or in water.
2. Score every learned family's variants the NPC may cast (tier allows it, cooldown ready, chi
   enough) with its `NpcTactics` row: preferred range band, role (`STRIKE`, `RANGED`, `AREA`,
   `DEFENSE`, `CONTROL`, `HEAL`, `MOVEMENT`), charge to hold, and situational bonuses (defense when
   something is incoming or health is low, area when 2+ enemies are near, ranged when the target
   is outside melee).
3. Pick the best score with a small random term (rank-scaled: masters choose well, recruits
   miss), move to the preferred range band, face the target, play the windup clip for the row's
   charge ticks, then call `AbilityCaster.cast(proxy, state, id, charge)`.
4. Record the result (`NpcCastLog`, a bounded ring per entity, read by GameTests and the debug
   command). A refused cast backs the family off for 40 ticks.

Chi regenerates with the element's own sampler where one exists for players (fire's sun/biome
rules use the proxy positioned at the NPC); cooldowns tick on the NPC.

### 1.4 Animation, hit reactions, barks

- The NPC renderer uses the vanilla player model with ORIGINAL procedural skins and outfits per
  nation, role and rank (`build_scripts/npc/generate_npc_skins.py`), styled like the show: Fire
  Nation soldiers in black lamellar with bone-white masks, officers with crests, masters in red robes
  with a gold flame crown, sages in tall headpieces; Water Tribe parkas with fur trim; Earth Kingdom
  green/tan lamellar, yellow officers, Dai Li robes; Air Nomad orange/yellow robes with blue arrows.
- Clips are the element's playerAnimator JSON clips, applied to the NPC model on the client by
  `client/anim/NpcAnimDriver` (the same keyframe player as players; the lane-owned driver applies
  head, torso, arms and legs to the humanoid model).
- The server sends `SNpcAnimPacket(entityId, clipId)` on windup, release and hit; the generic VFX
  packets already reach the NPC's watchers through the proxy id (1.2).
- Lane-owned clips per element style: `npc_<element>_guard` (combat idle loop), `npc_<element>_hit`
  (stagger, 0.5 s), `npc_<element>_bark` (gesture with a shout). Fire: Northern Shaolin bow stance,
  sharp; water: Tai Chi weight shift; earth: Hung Gar horse stance; air: Baguazhang circle step.
- Hit reaction: on damage the NPC plays its hit clip, gets 8 ticks of interrupted windup (a hit
  during a windup cancels the cast with nothing spent - same rule as a player's cancelled hold).
- Barks: Fish Audio TTS lines per nation and situation (`spot`, `attack`, `hurt`, `flee`, `victory`,
  `greet`, `teach`, `refuse`), generated once, cached, mono 44.1 kHz OGG, with a manifest that is the
  test oracle (`build_scripts/npc/generate_npc_barks.py`). Subtitles carry the line text. A
  per-entity cooldown (8-20 s) stops chatter.

## 2. Nation rosters

| Nation | Roles and ranks | Families pool (by tier) | Style |
|---|---|---|---|
| Fire Nation | soldier (RECRUIT/SOLDIER), officer (VETERAN), firebending master (MASTER), named master, Fire Sage (SAGE, non-combat, starts the Avatar path) | novice: fire_fists, fire_stream, fireball_barrage, flame_knives, blazing_ring; adept: fire_whip, fire_blade, flame_shield, leg_forms, flame_charge; master: fire_breathing, lightning (jet_propulsion excluded, movement) | Northern Shaolin |
| Water Tribe | warrior (SOLDIER/VETERAN), healer (HEALER, heals allies, fights only in defense), master, named master | from the water lane as it merges | Tai Chi |
| Earth Kingdom | soldier, officer (yellow armor, aura), Dai Li agent (AGENT, rock gloves and restraint), master, named master | from the earth lane as it merges | Hung Gar (Dai Li: upright, minimal) |
| Air Nomads | monk (MONK, evasive, never kills: damage stops at 1 hp), elder (SAGE), master, named master | from the air lane as it merges | Baguazhang |

Air Nomad NPCs follow the pacifist canon: their bending knocks back and disarms; their damage to a
living target is clamped so it never kills.

### 2.1 Spawning

- **Settlements.** `SettlementPopulator` watches structure starts by id: when a player first comes
  within 48 blocks of an unpopulated start, it spawns that settlement's roster on walkable surface
  inside the bounding box and marks the start populated (`SettlementNpcData`, level saved data).
  NPCs are persistent and do not despawn. Rosters: Caldera Town = 6 soldiers, 2 officers,
  1 master, 1 named master, 1 Fire Sage. The water, earth and air settlements get rows here as their
  lanes merge worldgen (2C, 3C, 4C); the populator only needs the structure id.
- **Wild.** Biome modifiers add small patrols (2-4) at low weight: Fire Nation in the fire biomes
  (`#avatarbending:has_structure/caldera_town`), others in their nation's biome tag when it exists.
  Wild patrols are not persistent (despawn like other mobs far from players).

### 2.2 Disposition

Default: nation NPCs are `GUARD` - they attack hostile mobs and anyone who attacks them or a nearby
ally. Players of any element are neutral to them. (Nation-war reputation is out of scope.)

## 3. The Avatar

### 3.1 Becoming the Avatar

Canon: the Avatar is born, and is identified (relic test) and then taught the other elements in
cycle order. The mod:

1. **One Avatar per world** (server config `avatar.onePerWorld`, default true). `AvatarWorldData`
   holds the living Avatar's UUID.
2. **Recognition.** A bender at MASTER tier of their birth element brings an **Avatar relic** (rare
   loot: Sun Warrior adept chest, settlement master chests; one per chest at 8%) to a Sage NPC
   (Fire Sage, Air elder, water and earth sages as their settlements arrive). The sage tests the
   relic and proclaims the Avatar. Effects: `avatar = true`, the next element of the cycle opens.
   Refused (with the sage's line) when the bender is not MASTER, another Avatar lives in the world,
   or the relic is missing.
3. **The cycle.** Canon order: Fire -> Air -> Water -> Earth -> Fire. The Avatar learns the next
   element only after mastering the previous one: a named master of that next nation accepts them
   (`teach` line), grants the element at NOVICE and teaches one novice family. Scrolls of an opened
   element work as for a native bender.
4. **Tier in a learned element.** A named master promotes the Avatar in their element to ADEPT
   once all novice families of it are learned, and to MASTER once all adept families are learned
   (the Avatar's study replaces the native master trials; the native trials stay the path for
   single-element benders).

Data: `BenderState` gains `avatar` (bool) and `extraElements` (element -> tier), saved and synced by
`BenderCodec` (absent keys read as "not the Avatar", so old saves load unchanged). The engine rules
change in exactly two places: `CastRules` asks `state.bends(element)` and `state.tierFor(element)`
instead of comparing the birth element and tier; `BenderState.learn` uses the same two methods.

### 3.2 The Avatar State

| Aspect | Rule |
|---|---|
| Unlock | being the Avatar with two or more elements |
| Trigger (involuntary) | the Avatar falls below 20% health from an attacker: enters automatically, once per in-game day |
| Trigger (voluntary) | `/bending avatarstate` key (keybind `Avatar State`) once all four elements are MASTER |
| Duration | 20 s (400 ticks) |
| Effects | chi full and free (no chi spent), cooldowns x0.25, bending damage x1.5, knockback resistance, Resistance II, levitation-free hover is NOT granted (movement stays with the element abilities) |
| Visuals | glowing white eyes; glowing arrow tattoos if the Avatar is an airbender by birth or element; a white-blue aura; the whole-body rim light; a shout and a low resonant drone |
| Cost | on exit: chi 0, Weakness I and Slowness I for 60 s, a one-day cooldown |
| Risk | dying in the Avatar State ends the Avatar cycle for that player: `avatar = false`, extra elements are lost, the birth element stays (config `avatarState.deathEndsCycle`, default true) |

### 3.3 Energybending (Lion Turtle style, strict limits)

- **Granted** only by a **Lion Turtle** (rare passive giant entity in deep ocean; one per world at a
  time) to an Avatar with all four elements at MASTER. The blessing is permanent.
- **Use:** `energybending` action (key, or `/bending energybend`). Requires the target in reach
  (2.5 blocks) and **subdued**: health <= 25%, or immobilized (slowness IV+ or an earth/ice binding).
- **Channel:** 100 ticks, both caster and target held still; the caster takes no other action. Any
  damage to the caster breaks it.
- **Struggle:** each second, if the target is a bender of MASTER tier (or the Avatar), a contest:
  caster wins at 75%. A lost contest is **backlash**: the caster loses 6 hearts and is knocked back,
  and the channel ends.
- **Effect:** `remove` takes the target's bending (`element = NONE`; for an NPC its roster empties;
  for a player the taken element is recorded so it can be restored), or `restore` gives a recorded
  element back (to the same target only).
- **Limits:** the Avatar only; never on the Avatar; one use per three in-game days; cannot be used in
  the Avatar State (canon: Aang nearly lost himself; the mod keeps it a deliberate act).

## 4. Scrolls and teaching

- **Every family root of every element has a scroll item** `scroll_<family>`. Fire's exist.
  Water, earth and air scrolls are registered by this lane in a lane-owned `NpcScrolls` registry
  for every family id their specs name; a scroll whose ability is not in the build is inert and
  says so (existing `scroll_inert` behaviour), and becomes live when its element lane merges.
- **Loot.** Novice scrolls: common settlement chests and wild NPC drops (soldier 3%). Adept: rare
  structures and VETERAN drops (5%). Master: never loot. A master NPC teaches a master family only
  to a student at MASTER tier in that element (the native master trial, or the Avatar's promotion).
- **Teaching flow.** Right-click a MASTER or NAMED_MASTER NPC of your element (or an element the
  Avatar has opened): the master offers the first family you have not learned that they know and
  your tier allows; Novice and Adept lessons cost an emerald fee (novice 4, adept 12), Master lessons
  are free but gated as above. The lesson plays the master's `teach` bark and a demonstration cast
  aimed at the sky (a real cast through the cast path), then the student learns the family.
- **Texture.** One parchment-and-cord scroll base per nation (red-gold fire, blue-white water,
  green-brown earth, orange-yellow air) with the family's glyph.

## 5. Evidence and tests

- GameTests: an NPC firebender fights a target and every cast it makes is one its tier allows;
  a NOVICE NPC whose pool lists a MASTER family never fires it (refused, nothing spent); damage is
  attributed to the NPC; the NPC never hurts itself; chi and cooldowns are the NPC's; settlement
  population is once per start; the Avatar cycle order; the Avatar State effects and cost; the
  energybending limits; the master teaching flow; every scroll id maps to a family root of a spec.
- Recorder: an NPC fight (the evidence for milestone A) and the Avatar State, as recorder scenes
  (`/bending showcase scene:npc_fight`, `scene:avatar_state`); contact sheets under
  `docs/superpowers/evidence/npc/`.
