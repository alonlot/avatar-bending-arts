# SDD ledger: lane-earth-gear (Plan 3D, earth equipment)

Branch `lane-earth-gear`, from origin/dev 7b27c76 on 2026-11-30 (cloud session, Linux container).
Plan: `docs/superpowers/plans/2026-09-18-phase-3-earth-d-equipment.md`. Spec authority:
`docs/superpowers/specs/2026-09-17-earth-kingdom-design.md`.

## Drift check of Plan 3D against dev (2026-11-30)

| Plan assumption | On dev | Ruling |
|---|---|---|
| Worktree `C:\...\phase-3-earth`, Gradle through `heavy.py` | Linux container, branch `lane-earth-gear` | D-1: run `./gradlew` directly; at most 2 Gradle processes (LANE_RULES). |
| Order 3A -> 3C -> 3D -> 3B; `EarthItems`/`EarthBlocks` created by 3C | 3C not run; `EarthItems`, `EarthBlocks`, `EarthEntities`, `EarthSounds` are 3B Task 1 stubs (P-29) | D-2: extend the stubs in place, never a second `register(modBus)` line (P-32). |
| Task 1 creates `EarthSoundNames`, `EarthSoundLayers`, `EarthSounds` | already on dev with 3D's API (3B T1 stub): 93 names, `play`, `get`, `cue`, `hero`; no `sounds.json` entries; stub layer table | D-3: Task 1 shrinks to: named handles, the real `EarthSoundLayers` table, the `sounds.json` generator, subtitles, tests. |
| `EarthArmorEffects`, `SurveyorsChains` created by Task 3 / Task 5 | stubs on dev; `SurveyorsChains` is already Task 5's exact code | D-4: fill `EarthArmorEffects` in place; Task 5 adds only the item and entity. |
| Armor helper `earthArmorPiece("id", ...)` | `AbilityLangTest` scans `register\w*("id"` in `registry/*.java` for stale lang keys | D-5: the helper is named `registerArmor`, so every id stays visible to the scan. |
| ElevenLabs key file `C:\Users\alonl\eleven_key.txt` | env `ELEVENLABS_API_KEY`; proxy injects it (`ELEVENLABS_KEY_VIA_PROXY=1`) | D-6: Task 14's generator follows `build_scripts/generate_fire_sounds.py` on dev. |
| No GUI; verification = tests + structure renders | owner's bar (HANDOFF section 1): items must look like the show, verified by eye | D-7: every visual asset is rendered in the real client by `build_scripts/earth/gear_showcase.sh` (lane-built harness) and the contact sheet is read and committed under `docs/superpowers/evidence/earth-gear/`. |
| Deviation 1: flat textures only (no sculpted helmets) | owner wants "very good textures and models" | D-8: hand-held weapons get 3D box models (`forge:separate_transforms`: flat icon in GUI, 3D in hand). Sculpted helmets (conical helmet, Dai Li hat, straw hat) are scheduled as custom `HumanoidModel` layers in the armor milestone, not deferred. |
| Commit trailer "Sonnet 5.5 / Opus 5.5" by CONTROLLER_RULES | LANE_RULES trailers | D-9: `Co-Authored-By: Claude Opus 5.5` + this session's `Claude-Session:` line. |
| Task 13 appends to 3C's `loot_tables/chests/earth_*.json` | 3C (lane-earth-world) has not created them | D-10: Task 13 runs after lane-earth-world lands its loot tables; until then 3D items are creative-tab only. |
| Recorder on `origin/recorder` | does not exist yet | D-11: use the lane harness above; switch to the recorder when it is merged. |

## Rulings (this lane)

- Ruling G-1: the war hammer also gets +1.0 `generic.attack_knockback` (a heavy blunt head throws a target back, as Gow's hammers do) — earth spec 6 names the hammer, not its numbers — cost if wrong: one attribute line.
- Ruling G-2: the meteorite lockpick only works on iron doors and iron trapdoors and needs a learned metalbender (plan Task 6 ruling); a wooden door is untouched — cost if wrong: one condition.
- Ruling G-4 (LANE_RULES sound ownership, merged from dev after M1): `lane-earth` owns the earth sound catalog (`EarthSounds`, `EarthSoundLayers`, `sounds.json` earth entries, generator, manifest) and every ability cue. Plan 3D Task 1 (ability-cue layers and primaries) and the six ability hero cues of Task 14 move to `lane-earth`. This lane adds only its own item / badgermole / gate cues (`earth.item.*`, `earth.lesson.*`, `earth.badgermole.*`, `earth.gate.*`, heroes `badgermole_rumble`, `neutral_jing_gate`) INTO that catalog after merging `lane-earth` and checking its manifest — cost if wrong: two lanes regenerating the same cue.
- Ruling G-3: milestone 1 registers only the Si Wong set of the 39 armor pieces (the piece 3B needs); the other ten sets come in the armor milestone with their own art — cost if wrong: none (ids unchanged).

## Milestones

### M1 — the four items Plan 3B waits on (2026-11-30)
- `WAR_HAMMER` (`EarthMeleeWeaponItem`: 7 + iron 2 damage, -3.2 speed, +0.5 reach, +1 knockback; 3D hand model, flat icon).
- `SI_WONG_SANDBENDER_HELMET` (+ chest, leggings, boots; material `avatarbending:si_wong_sandbender`); `EarthArmorEffects.immuneToDustBlind(Player)` is real: true only with the helmet in the head slot.
- `METAL_CABLE_SPOOL` (stacks to 16, tooltip; the grapple is Plan 3B's), `METEORITE_INGOT` (metalbender lockpick on iron doors / trapdoors, `earth.item.lockpick` sound), `EARTH_KINGDOM_COIN`.
- `EarthArmorMaterials` (all 11 materials), `MetalbendingEligibility` (+JUnit), `EarthBenders`, `EarthEquipmentTestSupport`, `EarthGearGameTests` (9 tests, batch `earth_gear`).
- Scripts: `earth_pixels.py`, `generate_earth_weapon_textures.py`, `generate_earth_metal_textures.py`, `generate_earth_armor_textures.py`, `earth_gear_lang.py`.
- Harness: `client/earth/dev/GearShowcase.java` (inert unless `-Davatarbending.gearShowcase`), `build_scripts/earth/gear_showcase.sh`, scenes under `build_scripts/earth/scenes/`.
- Verified: `./gradlew test` 1483 green; `runGameTestServer` 576/576 green. Fail-first: making the head-wrap check also accept a held helmet turned `theSandbenderHeadWrapIsImmuneToDustBlindness` red; letting any earthbender use the lockpick turned `meteoriteIsJustMetalToANonMetalbender` red; exactly those 2 failed; sources restored.
- Evidence: `docs/superpowers/evidence/earth-gear/m1_priority_items.jpg` (in-game, read). Judgement: the
  icons read clearly in item frames and the hotbar (banded iron hammer with green grip, wooden cable
  reel, near-black meteorite ingot with flecks, square-holed copper coin, sandbender wrap with
  goggles). Worn, the Si Wong set reads as a desert sandbender: wrapped head, brass goggles, tan robe
  with green sash, dark trousers, shin wraps. The hammer's 3D model sits with the grip in the fist in
  third person (fixed after the first render showed the fist on mid-shaft) and reads as a heavy
  banded hammer in first person. Weak points: the head wrap is a flat box (no sculpted folds), the
  first-person hammer still fills the right edge of the view.

### M2a — the eleven armor sets and sculpted headgear (2026-11-30)
- All 39 pieces registered (`EarthArmorItem`), lang names, icons, worn sheets for 11 materials.
- Sculpted helmets (D-8): `EarthArmorItem` names a headgear style; `client.earth.EarthHeadgear` builds a
  `HumanoidModel` per style from `assets/avatarbending/headgear/earth_headgear.json` (written by
  `generate_earth_armor_textures.py` together with the textures, so geometry and paint cannot drift).
  Styles: `conical_helmet` (6 army sets), `dai_li_hat`, `kyoshi_headdress` (with the face paint), `straw_hat`.
- Bug found by the render and fixed: Forge calls `initializeClient` from `Item`'s constructor, before
  subclass fields are set, so the first build rendered the vanilla box with the 64x64 headgear texture.
  The extension now reads the style lazily from the item.
- Ruling G-5: the geometry JSON lives in `assets/avatarbending/headgear/`, not `geo/` (GeckoLib parses
  every file in `geo/` as a model and crashes the resource reload) — cost if wrong: none.
- Ruling G-6: bender sets roll the trousers to the knee (layer 2 rows 9-11 clear) so the bare calves and
  feet show; the set has no boots by design (earth spec 5) — cost if wrong: art only.
- Tests: `EarthArmorGameTests` (5, batch `earth_armor`): no bender boots, nonbender heavier, straw hat is
  the farmer helmet, every piece has worn sheet + icon + model (39), every sculpted helmet (9) has
  geometry and texture. GameTests 587/587.
- Evidence: `m2_armor_sets.jpg`, `m2_armor_closeup_daili_kyoshi.jpg` (in game, read). Judgement: the
  row of stands reads as Earth Kingdom troops at a glance: pointed conical helmets with a flared gold
  rim and the emblem, beige / olive / yellow / leaf-green / mixed / deep-green lamellar by set, the
  officer clearly yellow. The Dai Li read (black lacquered summer hat with red knob, near-black green
  robe, mandarin square with the emblem, pale cuffs), the Kyoshi Warrior read (gold crest with a red
  jewel, white face with the red of honour round eyes and lips, green kimono, gold shoulder plates,
  red-corded obi), the straw hat is a wide woven cone. Weak points: the lamellar is busy at a
  distance; the Metal Clan set is blocky; the overhead shot in the sheet is framed badly (shows ground).

### M2b — Task 6 rest: bracelet, Dai Li kit, Pai Sho tile, Earth Rumble belt, jennamite (2026-11-30)
- `METEORITE_BRACELET` (trembles near a latent metalbender, P-6: NBT flag, glint, tooltip, sound + sparks
  every 40 ticks), `ROCK_GLOVES`, `ROCK_SHOES` (Dai Li kit; techniques are 3B's), `PAI_SHO_ROCK_TILE`,
  `EARTH_RUMBLE_BELT` (trophy), `JENNAMITE_CRYSTAL` block + item (creeps 3 generations by random tick,
  sneak-place = dormant building material, slows walkers, bendable, drops itself).
- `EarthMetalItemGameTests` (6, batch `earth_metal_items`). GameTests 593/593.
- Fail-first (one batched run, 4 breaks, exactly 4 reds): creep without retiring the parent ->
  `jennamiteCreepsButOnlyThreeGenerations` (25 blocks); jennamite removed from bendable.json ->
  `dormantJennamiteIsABendableBuildingMaterial`; latent ignoring tier -> `braceletStaysStillForTheIneligible`;
  Dai Li headgear texture removed -> `sculptedHelmetsHaveGeometryAndTexture`. All restored.
- Fix: commit 223bcfc broke `ItemEntityClientBoundaryTest` (EarthArmorItem overrode `initializeClient`,
  naming `net/minecraftforge/client`); I had run only GameTests before that commit. Ruling G-7: items name
  no client type; `client.earth.EarthHeadgear` attaches the extension at FMLClientSetupEvent by setting
  Forge's own `Item.renderProperties` field (a Forge-added field, not obfuscated). Re-rendered: hats show.
- Ruling G-8: `EarthTagDataTest.everyValueIsVanillaNamespacedOrForgeGlass` now also accepts
  `avatarbending:<id>` when `<id>` is a literal `BLOCKS.register` in `EarthBlocks` (plan Task 6 adds
  jennamite to the bendable tag); the typo guard the test exists for is kept — cost if wrong: one test line.
- Evidence: `m2_kit_and_jennamite.jpg` (read). The kit reads in frames and hotbar (ring bracelet, stone fist,
  stone clog, ivory tile with a green emblem, gold-and-red belt); jennamite reads as jade crystal shards.
  Weak: icons are small in frames at this distance; the belt in first person is a flat sprite.

### M3 badgermole — Plan 3D Task 8 (2026-11-30)
- What: `EarthEntities.BADGERMOLE` (CREATURE, 2.0 x 1.5 box, never spawns naturally, no biome modifier), GeckoLib
  `BadgermoleEntity` (80 hp, 7 dmg, 0.9 knockback resistance, step 1, persistent, not a mount: `canAddPassenger` false),
  `VibrationSense` (pure, P-7 constants), `BadgermoleVibrationTargetGoal` (blind: samples players every 10 ticks, no
  sight, walls ignored, sneaking/still silent, target forgotten after 40 silent ticks), `BadgermoleCircleGoal` /
  `BadgermoleLeadGoal` (trial hooks for Tasks 9-11), `world.earth.BadgermoleMusic` (Forge `VanillaGameEvent`:
  NOTE_BLOCK_PLAY / JUKEBOX_PLAY / INSTRUMENT_PLAY within 16 blocks calm it 6000 ticks; a calmed mole drops its target,
  stops wandering and lies down), `world.earth.EarthEntityAttributes` (attributes + egg in the vanilla spawn-egg tab),
  `BADGERMOLE_SPAWN_EGG` (0x6B4A2E / 0xEFE8D8), six `EarthSounds.BADGERMOLE_*` handles (names already in MOMENTS; no
  sounds.json edit, G-4: the client logs "missing sound" until lane-earth generates the cues), lang via `earth_gear_lang.py`.
- Client (G-7 boundary kept): `client/earth/BadgermoleModel`, `BadgermoleRenderer`, `EarthGearEntityRenderers`
  (Dist.CLIENT, MOD bus). Calm state is a synced data flag so the calm animation plays client side; the attack
  triggers the `stamp` animation through GeckoLib's triggerable-animation packet.
- Assets: `build_scripts/earth/generate_badgermole_assets.py` writes geo (bones body, head, snout, 4 legs, 2 forepaw
  bones with claws, tail; trunk = chest + shoulder hump + hind + rump + cut-out fur skirt + belly), 4 animations (idle
  breathing + blind head sweep + snout sniffs; walk; stamp, play-once; calm, sphinx lie-down), a 256x128 texture with
  auto-packed UVs (fur strands, darker belly/legs, white-between-black stripe from forehead over hump to tail, white
  mask with a dark band where eyes would be, dark nose, pale claws), spawn egg model.
- Fix vs the plan: the plan's target goal used `tickCount % SAMPLE_TICKS == 0`, but goal selection only runs on ticks
  where `tickCount + id` is even, so a mole with an odd entity id would never sample. The goal keeps its own clock.
- Tests: `VibrationSenseTest` (4), `BadgermoleAssetsTest` (5: entity anim names exist, anims move only real bones, nets
  fit and only the skirt has holes, stripe pixels, pale claws + darker belly, no natural spawn data).
  `BadgermoleGameTests` (16, batch `earth_badgermole`): direct sense tests (walker targeted, still/sneaking ignored,
  walls do not hide, beyond 6 ignored, forgotten after 40 ticks), LIVE tests with real in-level players and the mole's
  real AI (a pacing player is targeted and attacked; a sneaking pacer and a statue are left alone; a calmed mole never
  attacks), music through the real vanilla paths (redstone-powered note block, jukebox block entity playing a disc,
  goat horn `InstrumentItem#use`), radius 16 and non-music events, calm wears off, attributes/size/egg, not a mount +
  no biome spawns it, calm and home survive a save.
- Fail-first (restored after): JUnit: `sneaking ||` removed from `VibrationSense.perceives` -> `stillnessSneakingAndDistanceAreSilent` red.
  GameTests, one batched run of 4 breaks, exactly 7 red and nothing else: handler body disabled ->
  `aNoteBlockPlayedNearbyCalmsIt`, `aJukeboxPlayingADiscCalmsIt`, `aGoatHornSoundedNearbyCalmsIt`; `isShiftKeyDown()` ->
  `false` in the entity -> `aStillOrSneakingPlayerIsNotFelt`, `liveASneakingPlayerAndAStillOneAreLeftAlone`; melee goal
  removed -> `liveAnApproachingPlayerWhoMovesIsAttacked`; `canAddPassenger` true -> `itIsNoMountAndNeverSpawnsNaturally`.
  (A first red run showed that test mounting a DETACHED player crashes the server on the next tick; it now uses a
  networked player, so the red is the assertion, not a crash.)
- Evidence: `docs/superpowers/evidence/earth-gear/m3_badgermole.jpg` (in game, read). Judgement: from the
  three-quarter and front it reads as a badger-like giant mole: low broad brown body heaviest at a shoulder hump, a
  wedge head tapering to a long blunt pale snout and dark nose, white cheek mask with a black band where the eyes
  would be (no eyes), white forehead blaze, three big pale claws per forepaw. From above the one-white-between-two-black
  stripe runs cleanly from forehead to tail. The calm pose (pacified) lies sphinx-like with claws flat in front; the
  stamp rears up with the forepaws and claws raised, then slams. Next to the armor stand it is about chest high
  standing and waist high lying, as the brief asked (2.8 long, 1.5 tall).
- Weak points: from a pure side view the stripe is invisible (it sits on top) and the body reads as a generic brown
  boxy mammal; the fur skirt's ragged hem is subtle at distance; canon badgermoles are bigger than this brief's size;
  in the attack shots the third-person camera puts the player in front of the mole; no sounds until lane-earth
  generates the six `earth.badgermole.*` cues; `/ride` (force) can still seat a player, only normal mounting is refused.

## RESUME POINT
M1 merged-ready (READY sent 3b1b9a7). M2a armor art committed. A sub-agent builds Task 4 (nine weapons + EarthEquipmentRules + hook-sword reach) in a worktree. Next: merge its branch, then Task 3 set effects (raised helmet vs fire, Kyoshi counter) on top of its EarthEquipmentRules, fail-first proofs (incl. a missing headgear texture), push, READY. Then Task 5 (war fans, chains, wrist shields), Task 6 rest (bracelet, jennamite, Dai Li kit, tile, belt), Task 7 coin, Task 8 badgermole, Tasks 9-12 gates, Task 13 loot (after lane-earth-world), gear cues into lane-earth's catalog (G-4).
