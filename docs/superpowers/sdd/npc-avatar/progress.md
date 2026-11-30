# lane-npc-avatar progress

Spec: `docs/superpowers/specs/2026-11-30-npc-avatar-design.md`
Plan: `docs/superpowers/plans/2026-11-30-npc-avatar.md`

## Resume point

Milestones A (fire NPC framework), B (Caldera Town roster, fire patrols), C (Avatar path, Avatar
State, energybending, Lion Turtle) and D (scrolls for every family, teaching) are implemented with
JUnit + GameTests. Next:
1. Barks: blocked on the Fish Audio key (see Open findings F-1). When fixed, run
   `FISH_KEY_VIA_PROXY=1 python3 build_scripts/npc/generate_npc_barks.py fire_soldier_spot_1` first,
   then the batch; merge `build_scripts/npc/npc_sounds_json_block.json` into `sounds.json` and the
   subtitle lang keys into the lane's lang block. Event keys are already registered in `NpcBarks`.
2. Recorder evidence: done with `origin/recorder` merged. Scenes `scene:npc_fight` and
   `scene:avatar_state` (`showcase/NpcScenes.java`, small hooks in ShowcaseRoster/Stage/Director):
   `build_scripts/showcase/run_showcase.sh scene:npc_fight,scene:avatar_state`.
3. Milestone E: water/earth/air NPC tactics rows, as each element lane merges abilities to dev.
   Clips (`npc_<nation>_guard|hit|bark`), skins and roster entities already exist for all four.
4. Settlement rows for water (2C), earth (3C), air (4C) structure ids in `SettlementPopulator.ROSTERS`.

## What exists (code map)

- `npc/`: `NpcBenderEntity` (state in NBT, chi/cooldowns, hit stagger, barks, interaction),
  `NpcCasterProxy` (FakePlayer, shared UUID + entity id), `NpcDamageRedirect`, `NpcCaster`
  (the single cast entry), `NpcBendGoal` + pure `NpcDecision`, `NpcTactics` (fire rows), `NpcRoster`,
  `NpcFleeGoal`, `NpcAnimations` + `SNpcAnimPacket`, `NpcBarks` (sound events), `NpcSkins`,
  `NpcInteractions` (handler chain), `NpcTeaching`, `SettlementPopulator`, `NpcLaneSetup`.
- `avatar/`: `AvatarRules` (pure), `AvatarWorldData`, `AvatarInteractions` (relic, opening,
  promotion), `AvatarState` (+ `SAvatarGlowPacket`), `Energybending`, `LionTurtleEntity`,
  `AvatarCommand` (`/avatar state|energybend|info|grant|open`), `CAvatarActionPacket`.
- `registry/`: `NpcEntities` (4 nation types + eggs), `AvatarItems` (relic, Lion Turtle + egg),
  `ElementScrolls` (47 water/earth/air scrolls).
- `core/AvatarData` + engine edits (ruling N-4): `BenderState.bends/tierFor`, `CastRules`,
  `BenderState.learn`, `AbilityRegistry.available`, `CBeginChargePacket`, `BenderCodec`/`BenderData`
  (optional `avatar` key), `AbilityCaster` (Avatar State: no chi, cooldown / 4).
- client: `client/npc/*` (renderer on the player model), `client/anim/NpcAnimDriver` (keyframe clips
  on the NPC model), `client/avatar/AvatarGlowClient` (glow layer, aura, keys V / unbound).
- Data: `forge/biome_modifier/fire_nation_patrols.json`, `lion_turtle.json`; loot tables
  `chests/<element>_scrolls_<novice|adept>.json` (not yet referenced by any structure: the element
  lanes own their settlements).
- Assets: 19 skins + glow textures (`build_scripts/npc/generate_npc_skins.py`), 47 scroll icons
  (`generate_element_scrolls.py`), 12 NPC clips (`generate_npc_clips.py`, preview
  `preview_npc_clips.py`).

## Verification (2026-11-30, after merging origin/dev 5213354)

- `./gradlew test`: 1585 tests, 0 failures (after merging dev c747596). Earlier: 1536. `./gradlew runGameTestServer`: all 640 (after merging dev c747596; earlier 607)
  required tests passed (latest run: 640), including NpcFireBenderGameTests (5), AvatarGameTests (7),
  ElementScrollGameTests (2). Not verified: anything visual in game (F-2), barks (F-1).

## Rulings

- N-1: NPCs cast through `AbilityCaster.cast` with a `FakePlayer` caster proxy that shares the
  NPC's UUID and entity id. Cost if wrong: an ability that keys on the proxy object (not UUID) may
  treat the NPC body as a stranger; mitigated by `NpcDamageRedirect` (cancels self-damage) and a
  snapshot/restore of self-effects around each cast. On `pvp=false` servers NPC bending cannot hurt
  players (vanilla refuses Player-sourced damage before Forge's event).
- N-2: Movement families are excluded from NPC rosters. Cost if wrong: NPCs look less mobile than
  players; fixable later by copying proxy motion back to the NPC.
- N-3: Masters are NPC entities, replacing water D10 / ruling P-3 "interaction blocks".
- N-4: The Avatar is stored in `BenderState` (`AvatarData`: avatar flag + extra element tiers);
  `CastRules`, `learn`, `available` and the charge packet use `bends()`/`tierFor()`. Cost if wrong:
  an engine edit other lanes merge against; additive, and the codec writes the key only for an
  Avatar, so old saves and non-Avatar saves are byte-identical in content.
- N-5: This lane owns every `scroll_<family>` item for water, earth and air (`registry/ElementScrolls`).
  Element lanes must not register their own scroll items. Cost if wrong: a duplicate registry name
  crashes startup; the family id list must match the ids the element lanes choose (snake_case of the
  spec's family name).
- N-6: Element passives (chi samplers, fire breath, lunar water) stay keyed to the birth element; an
  Avatar's opened elements regenerate chi through the birth element's sampler. Cost if wrong: an
  Avatar firebender feels no lunar bonus to their water; acceptable for now.
- N-7: Config values (`AvatarState.deathEndsCycle`, one Avatar per world) are constants for now, not
  a Forge config file. Cost if wrong: server owners cannot toggle them yet.

## Open findings

- F-1 (BLOCKED, reported to coordinator): Fish Audio returns 401 "Invalid Token" through the proxy;
  the stored api.fish.audio secret is expired or lacks the `Bearer ` prefix. No barks generated
  (0/43, 2 requests spent, nothing charged). Bark events are registered with no `sounds.json`
  entries, so the client logs a missing-sound warning per event until the files exist.
- F-2: Partly closed by the recorder scenes (see Evidence). Still never watched: water/earth/air NPCs
  (no abilities yet), the guard/hit/bark clips in isolation, the Lion Turtle, energybending VFX.
- F-3: playerAnimator rotates the torso without carrying the arms (arms are root parts); clips with a
  torso yaw (fire guard 28 deg, air guard 34 deg) therefore twist the chest away from the arms. The
  fire lane's clips solve this with shoulder position keys; the NPC clips do not yet.
- F-4: Skins: fire soldier masks read skull-like (canon-adjacent); earth helmets and the Dai Li hat
  read as flat caps (the hat layer cannot overhang); faces share one template.
- F-5: Scroll icons are placeholder-grade (diagonal streak with a tier pixel), like fire's flat-band
  scrolls; a proper scroll art pass is owed for all elements.
- F-6: Lion Turtle renders as the vanilla turtle model at 8x with the vanilla texture referenced at runtime; it needs its own model. Spawns at
  weight 1 in deep ocean with a 512-block uniqueness check.
- F-7: The water/earth/air chest loot tables exist but no structure references them yet.
- F-8: LANE_RULES (merged from dev) now says NPC voice cues go INTO each element's sound catalog,
  not a second catalog. `NpcBarks` currently registers its own events (no audio exists yet). When
  the Fish Audio key works: register each nation's bark events in that element's catalog
  (fire: `FireSounds`; others after their ability lane's catalog lands) and keep `NpcBarks` only as
  the lookup from (nation, voice, situation) to those events. Asked the coordinator to confirm.

## Evidence judgements

- NPC fight (`docs/superpowers/evidence/npc/npc_fight.jpg`, `npc_fight_caster.jpg`; 9 s, a Fire Nation
  named master vs three armoured dummies): it fights through the real cast path and real fire VFX:
  fingertip lightning from a bow stance kills the first dummy at t47, a fire-breathing wall erupts
  ahead at t95, fire projectiles finish the rest by t150. The skin (red robe, gold flame crown) reads
  well on the player model and the windup/charge/release clips visibly drive arms and legs.
  Weaknesses: the NPC never moves (all targets stay inside its range bands), it ends up surrounded by
  its own lingering fire (a step-out-of-fire rule was added; the last take does not show clearly
  whether the NPC was inside the fire, so the fix is unverified), and the default camera sees it
  from behind. The barks are silent (F-1).
- Avatar State (`docs/superpowers/evidence/npc/avatar_state.jpg`; fire master Avatar with air opened,
  facing the camera): after two fixes (silhouette aura pass, waist-centred scaling) the whole body
  glows pale blue-white with a bright rim on shoulders and arms, the arrow tattoos glow, and light
  motes spiral around it for the whole take. Honest verdict: clearly "glowing", not yet the show's
  blinding white radiance. There is no bloom, the 2-px eyes are hard to see at this distance, and a
  faint haze sits above the head (the hat layer). The first two takes were much weaker: flat white
  tattoo lines seen from behind, and they were rejected.

- Skins (`docs/superpowers/evidence/npc/skins_contact.jpg`): every skin reads as its nation and role
  at a glance (Fire red/black/gold with masks and flame crowns, Water blue with fur trim and wolf
  tails, Earth green/tan lamellar and the Dai Li robe, Air orange/yellow robes with blue arrows).
  Weaknesses in F-4. Flattened preview only; not seen on the 3D model.
- Clips (stick-figure preview, not committed): fire bow stance with lead fist forward, water soft
  rounded arms, earth wide horse stance with tiger claws, air circle step; barks read correctly.
  The first hit clip flung the arms inward (sign error); fixed and re-checked.
