# lane-npc-avatar progress

Spec: `docs/superpowers/specs/2026-11-30-npc-avatar-design.md`
Plan: `docs/superpowers/plans/2026-11-30-npc-avatar.md`

## Resume point

2026-12-03 (lane-npc-d): the two WEAK world rows re-judged, both now PASS (rows in final-review/world.md).
- Energybending: root cause was the recorder, not the pose: every scene take is a fire_fists tap, so the BEND press
  replaced energybend_pose and RECOVER faded it out. The energybend scene presses no key; EnergyPoseKeeper re-plays
  the stance while the channel is on (also protects real play). Held pose seen t11-t56.
- Air Nomad fight: the NPC already used the player's air_blast VFX (NpcCaster proxy, heavy charge). Fixed the framing:
  ShowcaseCamera MODE_SIDE_OF_LINE + a polished-deepslate disc under the fight (restored by NpcScenes.cleanup).
Open findings: energybending forehead hand hidden by the Avatar's head (try camera {-2.7,1.45,0.1,0,1.4,0.45,50} in
NpcScenes.camera); SHOWCASE_CAMERA override is ignored for scene takes; air fight monk smaller than the target.
WIP branches: none.

## Previous resume point (2026-12-02 final polish)

2026-12-02 (final polish round): all 8 world rows of this lane re-judged (max 2 record rounds each). Rows updated in
docs/superpowers/sdd/final-review/world.md. Evidence in docs/superpowers/evidence/npc/.
New scenes: scene:npc_clips, npc_dai_li, npc_heal, npc_civilians, avatar_awaken (NpcClipScenes, NpcRoleScenes,
NpcCivilianScene, AvatarAwakenScene). New: NpcAirVisual (NPC air blast bundle + impact, thin fading trail), DaiLiHatLayer,
civilian skins (build_scripts/npc/generate_civilian_skins.py), npc_water_heal_hands clip, longer npc_*_hit/bark clips.
Energybending: columns above the heads, WHIP_BODY orange, forehead flare, target slump (energy_slump). No new VfxRamp ids
(LavaLookTest allows ids >= 28 only for lava).

Results: PASS Dai Li agent, Water healer, Civilian skins, Teaching, Becoming the Avatar, Guard/hit/bark clips.
WEAK (cap reached): Air Nomad fight (blasts still thin streaks from the raised camera, weak hit), Energybending (the hand at
the forehead is hidden behind the Avatar's head; the flare and slump read).

Open findings / next: air fight lower camera or denser cone + shock ring; energybending 3/4 camera from the far side or
forehead hand on the near arm; child civilian skins render at adult size (no entity scale); awakening earth burst is pale
grey (pick a green-brown existing ramp); teach demo residual burst overlaps the master at t65.
WIP branches: none. Old local history kept only in this container as branch stale-local-lane-npc-avatar (not pushed).
Gate (on merged head 5d16cb03, dev 3183f3d3 included): ./gradlew test green; runGameTestServer: all required tests passed (also before the merge, 1569/1569), no flakes seen.

## Previous resume point (2026-12-02 late)

2026-12-02 (late): group "water NPC Tai Chi readability + air NPC fight framing" done (2 rounds).
Commits on lane-npc-avatar: 0730465a (round 1), e3b91391 (round 2), then the review rows in
docs/superpowers/sdd/final-review/world.md and this resume point.
Gate: ./gradlew test green; runGameTestServer run 1: 1 failure, StreamAndBulletGameTests.holdLIsAWaveLikeBlast...
("the wave drenches the creature beside it too", player water code, not touched here, already logged as
intermittent in integration/progress.md); run 2: all 1568 required tests passed.

Results:
- PASS: Water fight. 1.5 s two-arm circle windup (npc_water_windup, 30-tick hold via NpcBendGoal.holdTicks;
  DEFENSE/REACTION rows keep their quick timing), side step, 0.6 s pull-back clip after the strike,
  NpcWaterWindupVisual draws a WaterLook ribbon band along each hand path (only with a water source in reach),
  profile camera at ~3.4 blocks (ShowcaseCamera.frameFighters, NpcScenes.fighterCamera).
- WEAK (cap reached): Air fight. Framing fixed (raised orbit camera behind the monk, props cleared by
  NpcScenes.clearProps, floor trail NpcBendGoal.airTrail shows the ring). Open: air blasts hardly visible from
  the raised camera; the trail looks like a thick dust cloud. Next: thicker NPC blast bundles, thinner fading
  spiral trail.

Behaviour changes to know: water NPCs hold offensive casts at least 30 ticks; Air Nomad NPCs leave a pale floor
trail while moving in combat; the NPC fight scenes for water and air use the new fighter camera; ShowcaseDirector
picks the nearest non-NPC mob as the fight target.

Next task for a fresh session: air fight blast visibility (above), civilian skins F-11, teaching close-up,
becoming-the-Avatar take, Dai Li / healer takes, guard/hit/bark clip takes.

## Previous resume point (2026-12-02 ~20:20 UTC)

2026-12-02 ~20:20 UTC: WEAK group "NPC fights per nation, Avatar State look, scrolls" done (2 rounds max).
Gate after merging origin/dev (10af8512): ./gradlew test green; runGameTestServer all 1568 required passed, no flakes seen.
Commits on lane-npc-avatar: bcb760c0 (scrolls), 923610e8 (round 1), 5dad1a42 (round 2) + review rows in
docs/superpowers/sdd/final-review/world.md.

Results (rows updated in final-review/world.md):
- PASS: Fire fight, Earth fight (close 3/4 camera, nation windup clips), Avatar State (vortex ribbons, no
  shell, eyes brightest; close-up npc/avatar_state_closeup.jpg), Element scrolls, Fire scrolls
  (build_scripts/generate_scroll_textures.py, evidence npc/scroll_icons.jpg).
- WEAK: Water fight (effects read, Tai Chi windup does not read in frames; next: 1.5 s two-arm circle with a
  side step, camera at 90 degrees). Air fight (round-2 cap; next: a camera that orbits with the monk at 4 blocks).
- Not touched (other owners / out of scope): Energybending (creatures session), Dai Li, water healer, civilian
  skins (F-11), teaching, becoming the Avatar, guard/hit/bark clips, Hama scroll in-game frame.

Behaviour changes to know: every NPC now plays its nation's windup clip (npc_<nation>_windup.json) instead of
the ability's windup clip; fire NPCs hold the windup 4 ticks longer; Air Nomad NPCs circle-walk a 3-block ring;
water whip/bullet spray and the air blast packet look are thicker for players too; each recorder scene except
energybend clears the player's Avatar State first (AvatarState.clearForShowcase).

Next task for a fresh session: the remaining NPC WEAK rows above (water Tai Chi readability, air orbit camera,
civilian skins F-11, teaching close-up, becoming-the-Avatar take, Dai Li / healer takes).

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

Latest (after merging dev b596b85; footwork, radiant Avatar State, teaching scene, fire barks in FireSounds,
no generic bloodbending scroll, earth NPCs): unit 1586 / 0 failures,
GameTests 800 / 800 (dev merged 2026-11-30 20:10, settlement markers).

## Rulings

- N-1: NPCs cast through `AbilityCaster.cast` with a `FakePlayer` caster proxy that shares the
  NPC's UUID and entity id. Cost if wrong: an ability that keys on the proxy object (not UUID) may
  treat the NPC body as a stranger; mitigated by `NpcDamageRedirect` (cancels self-damage) and a
  snapshot/restore of self-effects around each cast. On `pvp=false` servers NPC bending cannot hurt
  players (vanilla refuses Player-sourced damage before Forge's event).
- N-2 (revised after coordinator review): movement families ARE in NPC rosters; the proxy's motion is
  pushed into the body after each cast and every tick (`NpcCasterProxy.pushIntoBody`). GameTest
  `aMovementCastMovesTheNpcBody` (Flame Charge, Jet Propulsion). Cost if wrong: an ability that moves
  the caster without `hurtMarked` and without changing position (e.g. only via an effect the body
  copies late) would move the NPC one tick late.
- N-3: Masters are NPC entities, replacing water D10 / ruling P-3 "interaction blocks".
- N-4: The Avatar is stored in `BenderState` (`AvatarData`: avatar flag + extra element tiers);
  `CastRules`, `learn`, `available` and the charge packet use `bends()`/`tierFor()`. Cost if wrong:
  an engine edit other lanes merge against; additive, and the codec writes the key only for an
  Avatar, so old saves and non-Avatar saves are byte-identical in content.
- N-5: this lane registers the scroll items of every element (`registry/ElementScrolls`, 47 water/earth/
  air); element lanes never register `scroll_<family>` items. Confirmed in LANE_RULES by the
  coordinator (b596b85), which supersedes the earlier scope note that element lanes own them; a brief
  removal of the scrolls on this branch was reverted from dev.
- N-6: Element passives (chi samplers, fire breath, lunar water) stay keyed to the birth element; an
  Avatar's opened elements regenerate chi through the birth element's sampler. Cost if wrong: an
  Avatar firebender feels no lunar bonus to their water; acceptable for now.
- N-7: Config values (`AvatarState.deathEndsCycle`, one Avatar per world) are constants for now, not
  a Forge config file. Cost if wrong: server owners cannot toggle them yet.

## Open findings

- F-1 (closed): the owner replaced the Fish Audio key; 43/43 barks generated, balance 1.420395 before
  and after (the wallet did not show a change at read time).
- F-2: Partly closed by the recorder scenes (see Evidence). Still never watched: water/earth/air NPCs
  (no abilities yet), the guard/hit/bark clips in isolation, the Lion Turtle, energybending VFX.
- F-3 (fixed): NPC clips now carry the arms with the torso yaw via shoulder position keys.
- F-4: Skins: fire soldier masks read skull-like (canon-adjacent); earth helmets and the Dai Li hat
  read as flat caps (the hat layer cannot overhang); faces share one template.
- F-6: Lion Turtle renders as the vanilla turtle model at 8x with the vanilla texture referenced at runtime; it needs its own model. Spawns at
  weight 1 in deep ocean with a 512-block uniqueness check.
- F-13: After merging dev 118c129: `placedIceMeltsBackInAHotBiome` (water) and
  `aDrivenBisonTakesOffClimbsThenSinksAndLands` (creatures) fail on this branch AND on a clean
  origin/dev worktree (same two, every run); dev documents them as position-sensitive tests exposed by
  the earth-gear merge. Not this lane's code; 798/800 otherwise green.
- F-16: After merging dev 49d0da98: `calmWearsOff` and `aDrivenBisonTakesOffClimbsThenSinksAndLands`
  (creatures) fail on this branch AND on a clean origin/dev worktree; `aCalledBisonFliesToItsCaller`
  failed once on this branch only (creatures, likely flaky). Not this lane's code.
- F-14: After the VFX toolkit merge, `RenderType.eyes` layers on players rendered dark/invisible
  (likely the glow pipeline's state around entity batches). Worked around by drawing the Avatar glow
  layer with `entityTranslucentEmissive`. Reported to the coordinator for the vfx-engine lane (vanilla
  spider/enderman eyes may be affected too - not verified).
- F-15: `ServerVfxEmitter.forEntity(player, player, id)` (anchor == owner) never reaches the owner's
  own client (`ownerNotTracking` is false for oneself, and TRACKING_ENTITY excludes self). Worked
  around with the player emitter `new ServerVfxEmitter(player, id)`. Reported to the coordinator.
- F-11: Civilian roles (merchant, farmer, townsfolk, child, noble, ...) wear the nation's soldier/
  warrior skins: no civilian skins yet. They do not bend or fight.
- F-12: Flake seen once (1 of 2 runs): `LightningGameTests.aFullChargeHitsMuchHarderThanATap` (full 0.0).
  Passed on the rerun (800/800). Fire lane code.
- F-10: Flake seen once (1 of 2 runs, after merging dev 187073b): `eartheditrevertingjournalcapdegrades`
  (earth lane); passed on the rerun. Not this lane's code.
- F-9: Known flake seen once (1 of 2 runs): `WaterCastPathGameTests.bloodbendingServerFlagRefusesEvenAtFullMoon`
  flips a shared ForgeConfigSpec value; it passed on the rerun. Not this lane's code.
- F-8 (closed by coordinator ruling 19:50): voice barks stay in this lane's NpcBarks catalog with its
  own TTS manifest; lane-fire's kiai shouts stay in fire's catalog; never generate a line twice.
  Old note: LANE_RULES said NPC voice cues go INTO each element's sound catalog,
  not a second catalog. `NpcBarks` currently registers its own events (no audio exists yet). When
  the Fish Audio key works: register each nation's bark events in that element's catalog
  (fire: `FireSounds`; others after their ability lane's catalog lands) and keep `NpcBarks` only as
  the lookup from (nation, voice, situation) to those events. Asked the coordinator to confirm.

## Evidence judgements

- Water NPC fight (`npc_fight_water.jpg`; Water Tribe named master, water skin + 2x2 pool): water
  bullets splash on the dummies (t56, t134) and water whips lash (t95, t173); the dummies are hit and
  knocked back. Reads as a water fight; effects are small at this camera distance. Harness artefact
  (F-17): the recording player still carries an Avatar State from an earlier take saved in the
  showcase world (stray motes, "The Avatar State fades"); the fight scenes should reset the player's
  Avatar data. Water work: WIP reviewed and finished by one sonnet agent (2 bugs fixed: healer learned
  a bare id; healers had no water skin), reviewed by the lane owner.

Re-recorded after the recorder camera rotation fix (dev aaea13af; earlier sheets had particle
billboards facing the wrong way):
- Avatar State (`avatar_state.jpg`): with billboards facing correctly the client accent particles were
  far too dense (blocky cloud puffs hid the body); a sonnet sub-agent cut them to light accents
  (one cloud puff per 3 ticks, one spiral mote per tick, one glow mote per 2 ticks). Now the body,
  the energy shell and the blazing eyes read clearly; a few motes still collect at the shell's upper
  left (minor). Reviewed by the lane owner.
- NPC fire fight (`npc_fight.jpg`): fire streams, fireballs, a fire wall and lightning (t143); the master
  moves through the arena. Good.
- Earth fight (`npc_fight_earth.jpg`): rocks lifted, thrown and shattering into dust; rooted master. Good.
- Teaching (`npc_teach.jpg`): gesture, then the demonstration burst at t65. Good.

Process: since 2026-11-30 21:01 (LANE_RULES, owner rule) all coding is delegated to sonnet sub-agents;
the lane owner plans, briefs, reviews diffs and contact sheets, and integrates.

Recorder scenes: `build_scripts/showcase/run_showcase.sh scene:npc_fight,scene:avatar_state,scene:npc_teach`.

- NPC fight (`npc_fight.jpg`, `npc_fight_caster.jpg`; 9 s, Fire Nation named master vs three armoured
  dummies), after the coordinator's review: the master now FIGHTS LIKE A FIREBENDER IN MOTION. It lays
  a fire-breathing wall, kills a dummy with fingertip lightning (t75), steps in and out of range on
  the attack line in guard stance between casts (Northern Shaolin footwork), then takes off on Jet
  Propulsion (t124-134, high in the air) and lands among the dummies to finish them up close (t143+).
  Not burning any more (fire NPCs shed fire-block burning; footwork never steps toward fire).
  Rejected earlier takes: (1) static master that never moved; (2) footwork walked it into its own
  fire wall and the step-out rule ran it off-camera while burning. Remaining weakness: fire lingers on
  the arena floor for the whole take (fire lane's wall behaviour, not NPC code).
- Avatar State with the VFX toolkit's TRUE BLOOM (`avatar_state.jpg`, `avatar_state_closeup.jpg` = an
  awakening sequence t18-28 plus t135): the awakening is a blinding white flash with radial rays and a
  camera shake (t20-23), then a crackling electric energy shell (SHELL mesh, LIGHTNING ramp) surrounds
  the Avatar for the whole state over a floor shockwave; the eyes are hot white cores with real bloom
  halos (toolkit glowSprite), the forehead arrow glows, a translucent aura hugs the body. The fake
  bloom sprites were removed. Weakness: the shell is strong enough to veil the body a little; the
  spinning foot ring is hidden under it. Earlier take with the toolkit: no meshes at all (F-15) and a
  dark body (F-14), both fixed. Previous judgement (fake bloom): front camera ( recorded with
  `SHOWCASE_CAMERA="1.4,1.9,4.2,0,1.55,0,46" build_scripts/showcase/run_showcase.sh scene:avatar_state`):
  facing the camera, the eyes and face blaze white, the body glows and light spills onto the floor
  around the feet for the whole take. This closes the "head turned away" weakness. Previous judgement:
  RADIANT now. Blazing white light at
  the eyes/face (two eye flares that merge at range), a blue-white glow over the whole body with a
  bright rim, a soft halo, light motes spiralling up and a wind ring at the feet. Done with fake bloom
  (camera-facing additive sprites placed in front of the body) because vanilla has no bloom.
  Rejected earlier takes: flat white tattoo lines seen from behind; a pale frosted shell with tiny
  eyes; bloom sprites hidden inside the body by depth testing; sprites off to the side and stretched
  (camera-orientation billboard). Weakness: the player's head turns away from the camera during the
  take, so the face is seen at an angle; a true bloom pass from the vfx-engine lane would be better.
- Earth NPC fight (`npc_fight_earth.jpg`; Earth Kingdom named master vs dummies, abilities from
  lane-earth 3B on dev): it tears rock out of the arena floor and punches it at the dummies through
  the real cast path and earth gate (hits at t10, t65, t124), rooted with short Hung Gar steps.
  Weaknesses: thrown rocks are small at this camera distance; they stay on the arena as blocks
  (earth lane behaviour).
- Teaching (`npc_teach.jpg`): the novice (holding 4 emeralds) gets the lesson at t29 ("Learned Fire
  Fists"); the master faces the student and performs the new teaching gesture (`npc_fire_teach`:
  fist-in-palm salute, offered palm, chamber; t36-46), then turns a quarter away and demonstrates
  through the real cast path (flame burst at t65-75). Rejected take: the lesson landed before the
  recorder's bend-key press, so the student punched the master off-screen with the fresh lesson.
  Weakness: the demonstration flame is small (it strikes the pillar beside the master).
- Skins (`skins_contact.jpg`): every skin reads as its nation and role at a glance. Weaknesses in F-4.
- Clips (stick-figure preview, not committed): fire bow stance, water rounded arms, earth horse stance,
  air circle step; hit clip sign error found and fixed.
