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

### M2c — Task 7: the large earth coin (2026-11-30)
- `LargeEarthCoinEntity` (wall section / tower piece / vehicle / thrown shot, P-9), `LargeEarthCoinItem`,
  `EarthEntities.LARGE_EARTH_COIN`, `EarthItems.LARGE_EARTH_COIN`, `client.earth.LargeEarthCoinRenderer`
  + `LargeEarthCoinClient` (own registration class, no shared client setup file).
- Ruling G-9 (replaces plan Deviation 9): the coin's faces are alpha-cut textured quads over the
  stepped-disc rim, so the face is round and carries the carved ring, the raised square boss and the
  hole; the coin is stone (bent from rock), not bronze — cost if wrong: one texture.
- Bug in the plan's code, found by its own GameTests: `Level.noCollision` counts any entity whose box
  touches (1e-7 inflation), so a coin flush beside or on another was refused (wall and tower tests red).
  Fixed with `LargeEarthCoinItem.fits` (box deflated by 1e-4).
- Tests: `LargeEarthCoinGameTests` (5, batch `earth_large_coin`). Run: 597/598; the one red was
  water's `bloodbendingServerFlagRefusesEvenAtFullMoon` right after "avatarbending-water-server.toml
  changed" while the server ran 225 ticks behind: an open finding for lane-water (load flake?), not
  touched here.
- Evidence: `m2_large_earth_coin.jpg` (read): three upright stone coins stand as a wall with a Royal
  Guard visible through a hole; four flat coins stack into a drum-like lookout tower. Weak: the rim
  steps show at the silhouette; the tower reads as a barrel from the side.

### M2 weapons — Plan 3D Task 4, the other nine melee weapons (2026-11-30)
- `HAMMER_AND_CHAIN` (8 dmg, -3.4 speed, +2.0 reach), `METEOR_HAMMER` (5, -2.8, +2.5), `KAMA` (a real `HoeItem`: tills soil), `EARTH_ARMY_AXE` (`AxeItem`), `EARTH_ARMY_SPEAR` (+1.0 reach), `EARTH_ARMY_POLEARM` (+1.5), `EARTH_KINGDOM_DADAO` (7, -2.9), `HOOK_SWORD` (`HookSwordItem`), `KYOSHI_KATANA` (`SwordItem`); stats and ids exactly as the plan (fire owns `dadao` / `spear`). Reach is `forge:entity_reach` through `EarthMeleeWeaponItem`.
- `core/earth/EarthEquipmentRules` with ALL of Task 3 Step 2's constants and methods (the armor work uses the rest) + `EarthEquipmentRulesTest` (5 JUnit). `world/earth/EarthWeaponEvents`: a hook sword in each hand adds a transient +1.5 `entity_reach` modifier each server tick, removed when either is put away.
- Art (`generate_earth_weapon_textures.py`, war hammer untouched): nine 16x16 icons painted on an integer diagonal grid (t = x - y along, s = x + y across) so every shaft and edge is an unbroken staircase; 1px outline, light from the top left. Nine 3D hand models (`forge:separate_transforms`, flat icon in gui/fixed) built from one shared 32x32 parts atlas (`earth_weapon_parts.png`). Models are mirrored so edges and heads sit on -x like vanilla tools (forward in third person, toward the screen centre in first person); the third-person transform tilts each weapon up (15-40 degrees) with the translation solved so the fist stays on the grip the war hammer was fitted to; first-person scale 0.4 (0.32 for long weapons).
- Ruling G-10 (numbered G-5 on the sub-agent branch): the hammer and chain and the meteor hammer are modelled as held mid-swing (rigid chain / S-curved rope ending in the hammer or weight), so they read as long in hand; a swinging chain needs a custom renderer — cost if wrong: a BEWLR later.
- Tests: `EarthWeaponGameTests` (batch `earth_weapons`, 8): reach of every weapon applied to a real player as `EarthGearGameTests.wield` does; chained hammer heavier and slower than the meteor hammer which flies furthest; real tool classes; dadao vs katana; durability per blow; hook swords paired -> +1.5 via the real `updateHookSwordReach`, single -> none, applied once, removed when one is put away; a hook sword does not hook onto a katana or dadao; the kama tills dirt (not stone) through `useOn`. `./gradlew test` 1488 green; `runGameTestServer` 590/590 green.
- Fail-first: `hookSwordReachBonus` returning 0 -> JUnit `hookSwordsExtendReachOnlyWhenPaired` red. One GameTest run with the reach modifier dropped from `EarthMeleeWeaponItem` + the kama registered as a `SwordItem` (+ the rules break) -> `longWeaponsCarryRealEntityReach`, `theChainedHammerOutweighs...`, `theWarHammerHits...` (earth_gear), `theKamaTillsSoil`, `earthArmyIssueUsesTheRealToolClasses`, `hookSwordsExtendReach...` red (6). Removal branch of `updateHookSwordReach` disabled alone -> exactly `hookSwordsExtendReachOnlyWhenHookedTogether` red ("putting one sword away ..."). Sources restored.
- Open finding: `FlameChargeGameTests.theDashKeepsPushingAlongTheLineFadingThenEnds` ("the dash is running, elapsed 0": the construct never ticked in 4 ticks) failed in 2 of 6 full GameTest runs on identical Java, at load average 7-16 on this 4-core box; fire-lane code, untouched here. A second timing flake next to the known `theWallLightsALineOfFire`.
- Evidence: `docs/superpowers/evidence/earth-gear/m2_weapons.jpg` (in game, read; cropped and tiled from the `build_scripts/earth/scenes/earth_gear_weapons.txt` shots). Judgement: in item frames all nine icons are told apart at a glance — leaf-bladed spear with green tassel, broad guandao blade, banded sledge on a chain with a hand ring, two iron weights on a rope, crescent-bit axe, sickle kama, broad clipped dadao with ring pommel, hook sword with its crook and crescent guard, slim katana with gold tsuba and green hilt. In hand every weapon sits with the fist on its grip (stands, the player in third person, first person), the long weapons read as long (the polearm and spear reach well above the player's head), the hook swords read unmistakably as a hooked pair, and the Kyoshi katana shows its pale-diamond green wrap. Weak points: the meteor hammer's weights are bevelled cubes, the hammer and chain is rigid (no swing), the katana is straight (a 22.5-degree element kink looked like a bent blade, so the sori was dropped for a kissaki), the dadao's ring pommel is square, and the spear and polearm icons share a palette and differ mainly by head shape.

### M2d — Task 3: armor set effects (2026-11-30)
- `EarthArmorEffects` filled in place: raised bender helmet (sneaking, any bender-style helmet) cuts
  frontal fire to x0.4; Kyoshi Warrior (3+ pieces) takes x0.6 of a frontal melee blow and returns 40%
  as thorns; `immuneToDustBlind` now by material (same result as M1). Officer aura, farmer disguise,
  Dai Li stealth stay no-ops until EK NPCs exist (plan Deviation 4).
- Sub-agent branch (Task 4, 8fd369f) merged: nine weapons, `EarthEquipmentRules` (+JUnit),
  `EarthWeaponEvents`, 8 GameTests, `m2_weapons.jpg` (read and accepted: nine distinct silhouettes,
  grips in the fist, Jet's paired hook swords).
- Tests: `EarthArmorGameTests` +3 (helmet vs frontal fire, not from behind, Kyoshi counter; the Kyoshi
  test needs `networked` players because a mob hit sends packets). Unit 1488 green; GameTests 609/609.
- Fail-first: (a) removing `event.setAmount(...)` -> `raisedBenderHelmetBlocksFrontalFire` (10 vs 10) and
  `kyoshiWarriorTurnsAFrontalBlowBack` (5 vs 5) red; coin driver check removed -> `aNonbenderCannotDriveTheCoin`
  red; exactly 3 reds. (b) frontal check forced true -> exactly `raisedHelmetDoesNothingAgainstFireFromBehind` red (4.0 vs 10.0). All restored.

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


### M3 integration (2026-11-30, lane session)
- Ruling G-11: the badgermole is drawn at 1.6x (GeckoLib `withScale`) with a 3.2 x 2.4 hitbox: the
  sub-agent's 2.0 x 1.5 mole stood chest-high to a soldier, and canon badgermoles are enormous. Cost if
  wrong: one constant; Task 11's cavern passages must be at least 4 blocks wide and 3 high.
- Re-rendered (`m3_badgermole.jpg` replaced, read): calm, it lies higher than a soldier's shoulder;
  rearing for the stamp it dwarfs the player; the stripe, mask, pale snout and claws read at a glance.
- Suites on the merged tree: unit green, GameTests 775/775. In the run before (same code but 2.0 x 1.5)
  two reds were known flakes owned by other lanes (EarthWorldEditGameTests scheduled-tick drops,
  WaterCastPathGameTests bloodbending flag), both listed in integration/progress.md.

### M5a — Tasks 9 and 10: trial model, cavern geometry, the coin lesson (2026-11-30)
- Task 9: `NeutralJingTrialModel` (pure state machine: 3600 still ticks + full Jing, then follow-and-match
  5 of 8 pads; fail = attack / bending / forcing, 200-tick cooldown) and `BadgermoleCavernGeometry`.
  Ruling G-12: cell pitch 5 (4-wide corridors; maze 41 x 41; chamber 19 x 19; pads on a radius-6 ring,
  >= 4 apart) because the giant badgermole is 3.2 wide; new JUnit `corridorsAreWideEnoughForTheGiantBadgermole`.
  JUnit all green. Fail-first: stillness never broken -> `movingRestartsTheWaitButIsNotAFailure` red.
- Task 10: `CoinLessonModel` (+JUnit), `LessonCoinEntity` (`EarthEntities.LESSON_COIN`, drawn by
  `ThrownItemRenderer` as the coin item), `CoinPurseItem` (`EarthItems.COIN_PURSE`), `world.earth.CoinLesson`;
  sound handles COIN_LIFT / COIN_DROP / COIN_MASTERED and `METAL_GROAN_PING = hero("metal_groan_ping")`
  (lane-earth's cue, only referenced). Purse icon by `generate_coin_purse_texture.py`.
- GameTests `CoinLessonGameTests` (4, batch `earth_coin_lesson`) green; the run's only red was the known
  water flake. Fail-first: eligibility check removed -> `onlyALatentMetalbenderMayBegin` red; touch distance
  disabled -> `touchingACoinBreaksTheHold` red; exactly 2 reds; restored.
- Evidence: `m5_coin_lesson.jpg` (read): the green purse with the gold emblem in a frame and the hotbar,
  three copper lesson coins held in the air in front of the player. Weak: the coins are flat item
  billboards, not 3D discs.

### M4 thrown kit — Plan 3D Task 5: war fans, surveyors' chains, wrist shields (2026-11-30)
- `METAL_WAR_FAN` (`MetalWarFanItem`, a `SwordItem`: iron + 2; use throws it) + `MetalWarFanEntity` (no gravity,
  12 ticks out or until it hits, 6 damage, then back through blocks to the thrower's eyes, caught within 1.5 into the
  inventory; drops as an item if the thrower is gone or after 100 ticks). `SURVEYORS_CHAINS` (stack 4, 10-tick
  cooldown) + `SurveyorsChainsEntity` (2 damage, Slowness II 100 ticks, a player is `SurveyorsChains.bind`-ed so 3B's
  existing `EarthCastGate` refuses earthbending for `INHIBIT_TICKS`; the chains drop where they land). `WRIST_SHIELD`
  (`WristShieldItem extends ShieldItem`, 250 durability, lock sound on raise, plain item name) + `WristShieldFormation`
  (LivingHurtEvent: 2+ raised shields within 1.6 blocks horizontally halve projectile damage for every player there,
  from any side). `EarthEntities.METAL_WAR_FAN / SURVEYORS_CHAINS`; five `EarthSounds` handles (names already in
  MOMENTS; no sounds.json edit, G-4: the client logs "missing sound" until lane-earth generates them); lang via
  `earth_gear_lang.py` (items, entities, three tooltips).
- Client (G-7 boundary kept): `client/earth/EarthThrownKitClient` (own Dist.CLIENT MOD-bus class): `ThrownKitRenderer`
  draws the thrown item's 3D hand model spinning (fan: banked 28 degrees, whirling like a discus; chains: end over end
  like a bola), and the `blocking` item property for the wrist shield (vanilla registers it for the vanilla shield only).
- Art: `build_scripts/earth/generate_earth_kit_textures.py`. Fan: one painter draws the 16x16 icon and a 32x32 open fan
  (144 degrees of gold pleats on iron ribs, green lacquer border, bright sharpened steel edge, green cord grip, bronze
  rivet); in hand / in flight the 32x32 sprite is extruded into box elements (one per pixel run). Chains: dark Dai Li
  iron links held mid-swing with an octagonal weight at each end (weapon-script transforms). Wrist shield: two models
  in the vanilla shield's item frame (vanilla `shield.json` / `shield_blocking.json` transforms): retracted = a small
  gold-rimmed bracer plate on a lacquered cuff; raised = the full plate (green lacquer, gold rim, gold seams between
  the leaves that slide out, gold boss), round alpha-cut faces over a stepped gold core (as G-9). 64x64 `earth_kit_parts.png`.
- Ruling G-13 (numbered G-12 on the sub-agent branch): a `forge:item_layers` base inside `forge:separate_transforms` ignored its display transforms in game
  (first-person fan unchanged between scale 0.68 and 0.5); the generator extrudes the sprite into elements instead —
  cost if wrong: none (same look).
- Harness: `GearShowcase` gains `use true|false` (hold / release the use key: throws, raises a shield). Scene
  `build_scripts/earth/scenes/earth_gear_thrown_kit.txt`; mid-flight shots summon fans owned (UUID) by a stand with
  `Life:-100000` so they hover on the outbound leg, and chains with NoGravity; real throws are shot 3 ticks after `use`.
- Tests: `EarthThrownKitGameTests` (7, batch `earth_kit`): fan cuts a villager for exactly 6 and is back in the
  thrower's hand (not dropped); a missed fan flies > 12 blocks, turns and is caught; a fan whose thrower is gone drops;
  thrown chains bind an in-level earthbender (Slowness II, chains dropped, `AbilityCaster.cast` refused with
  `INHIBITED_KEY`, no chi spent) and the binding is gone after `INHIBIT_TICKS`; thrown chains slow a mob; a raised wrist
  shield (vanilla 5-tick raise via `doTick`) blocks a frontal shot and takes wear, not a shot from behind; two raised
  shields halve a projectile for the man behind them and for the bearers, not a blow, not a far player, and not with
  one shield (real LivingHurtEvent path, in-level networked players). `./gradlew test` 1757 green; GameTests 782/782.
- Fail-first (restored after each): run A, 3 breaks, exactly 5 red: fan never caught (`catchBy` skipped) ->
  `warFanStrikesAndReturns...`, `aMissedFanFliesOut...`; chains entity not calling `SurveyorsChains.bind` ->
  `thrownChainsBindAnEarthbender...`; `FORMATION_MIN_SHIELDS = 1` -> `twoRaisedWristShields...` ("one raised shield is
  not a formation"), `aRaisedWristShieldBlocks...` ("a shot from behind"). Run B, 3 breaks: drop-on-lost-thrower removed
  -> `aFanWithNoThrowerLeftFallsAsAnItem`; projectile check removed from the formation -> `twoRaised...` ("not a blow");
  Slowness I instead of II -> both chains tests. Run B also turned the NPC lane's `aMovementCastMovesTheNpcBody` and
  `noviceNpcFightsATarget...` red (as did my first run, when the chains tests crashed on a detached thrower's cooldown
  packet): a failed GameTest stops its scheduled cleanup, so the in-level earthbender leaked into later batches. The
  chains test now removes its players before rethrowing (`guarded`); the same Slowness break re-run gave exactly the 2
  chains reds + the listed `EarthWorldEditGameTests` scheduled-tick flake, the NPC tests green.
- Evidence: `docs/superpowers/evidence/earth-gear/m4_thrown_kit.jpg` (in game, read). Judgement: in frames the three
  icons read at a glance (open gold fan with steel edge and green grip; dark chain hanging in a U between two iron
  weights; round green shield with gold rim and boss). A Kyoshi Warrior stand holds the fan open in front of her, grip
  in the fist, gold pleats and green border visible; the Dai Li agent holds the chain mid-swing with the weights at both
  ends. In flight the fans are banked spinning gold discs, the chains tumble end over end, and real throws from first
  person show the fan whirling away and the chains flying. Raised, the wrist shield shows its full gold-rimmed green
  face beside a Kyoshi katana in third person and its strapped back in first person, like a vanilla shield.
- Weak points: the retracted bracer is barely visible (a small plate seen edge-on in third person, off-screen in first
  person); the raised shield in first person shows only its dark back; the first-person fan still fills the bottom
  right corner; the in-flight fan is small and edge-on from directly behind; no formation picture (one player in the
  harness); no sounds until lane-earth's catalog has the five cues; Kyoshi fans open wider in the show than these 144 degrees.


### M5b — coordinator rulings applied, Task 13 loot, Task 5 merged (2026-11-30)
- Rulings received late (queued 18:25-20:41): cavern structure + trial controller + BadgermoleLessonEvent /
  BadgermoleTrialActor belong to lane-earth-world; seismic sense from the lesson to lane-earth; the
  badgermole STAYS here (stop reversed at 20:32). Done: BadgermoleEntity implements BadgermoleTrialActor
  (cherry-picked earth-world's 339262d); `calmWearsOff` made deterministic (music tests in single-test batches);
  reported 0246359a. Task 9's pure model is offered to earth-world's controller; this lane builds no controller.
- Task 5 sub-branch merged (`m4_thrown_kit.jpg` read: gold Kyoshi fan, green-gold wrist shield, Dai Li
  chains; weak: the chains read as a rigid staff with weights). Its ruling renumbered G-13.
- Task 13 loot: `append_equipment_loot.py` appends one equipment pool to `earth_town_novice`,
  `earth_omashu_adept`, `earth_rumble_adept` as TEXT before the closing bracket (earth-world's hand-written
  formatting untouched; result parsed and checked); idempotent. Ruling G-14: `earth_scrolls_*` are scroll-only
  catalog tables, skipped. `EarthLootPoolsTest` (JUnit 3) + `EarthLootGameTests` (tables load). Fail-first:
  belt removed from the rumble pool -> `daiLiKitAndTheBeltAreLootableUntilTheirNpcsExist` red; restored.
- Suites: unit green; GameTests 958/958.

### M6a — armor polish: garment system + Si Wong (coordinator request 18:54) (2026-11-30)
- Garment system: `EarthArmorItem.style()` works for any slot; `client.earth.EarthHeadgear` builds a
  `HumanoidModel` per style whose boxes hang on any humanoid part (head/body/arms/legs, vanilla poses,
  optional mirror) with a per-style texture size. Styles live in `build_scripts/earth/earth_garments.py`
  (geometry + per-box painters), written to the same `headgear/earth_headgear.json`; chest/legs/boots
  textures go to `textures/models/armor/garments/<style>_<material>.png`.
- Si Wong: helmet `sandbender_hood` (face cloth layer, loose hood open at the face with a rolled rim,
  rust-brown fringed tail down the back, leather goggle strap, two big brass-rimmed smoked lenses with
  a glint and a bridge); chest `sandbender_robe` (folded robe with crossed collar, rust-brown wrapped
  shawl over both shoulders, green sash, fringed robe skirt over the thighs, sleeves wrapped from the
  elbow). Leggings and foot wraps stay on the vanilla model.
- Iterations from close-ups (`make_armor_closeups.py`): elbow flares removed (read as mittens), the
  shawl's front fringe removed (read as teeth under the chin), a rust second cloth added for value contrast.
- Evidence `m6_si_wong_polish.jpg` (read: front, three-quarter, side, back). Judgement: now reads as a
  hooded desert raider with big goggles at a glance, much stronger than M1's flat tan box. Weak: the
  torso front is still plain apart from the collar and sash; the hood from the side is a tall block.
- `EarthArmorGameTests.sculptedHelmetsHaveGeometryAndTexture` now counts 10 sculpted helmets plus garments.
  Unit green; GameTests 958/958.

### M7 — gear sound cues in lane-earth's catalog (ruling G-4) (2026-11-30)
- 20 cues generated ONCE each with ElevenLabs through lane-earth's `generate_earth_sounds.py` (key via the
  proxy, `ELEVENLABS_KEY_VIA_PROXY=1`): `earth.item.*` (11: large coin place/hurl/impact, war fan
  throw/catch, chains throw/bind, wrist shield lock, bracelet tremble, lockpick, jennamite creep),
  `earth.lesson.*` (3), `earth.badgermole.*` (6). Pipeline proven on one cue first (3 credits), then 19
  (120 credits); 0 retries; all mono 44.1 kHz OGG within tolerance. Manifest updated (oracle).
- `sounds.json`: 20 entries with subtitles (lang via earth_gear_lang.py) + `earth.hero.badgermole_rumble`
  aliased to the badgermole ambient (no extra credits, like lane-earth's hero aliases).
  `neutral_jing_gate` stays for lane-earth-world (trial owner).
- `EarthSoundLayers.of`: MOMENTS names get no stub stone layer (they have their own primaries); ability
  cues untouched. New JUnit `EarthGearSoundLayersTest`. `EarthSoundAssetsTest` oracle now includes MOMENTS.
- Not verified by ear: the container has no audio device. Checked by format, length and the oracle only.
- Fail-first: an item OGG removed -> `EarthSoundAssetsTest` 2 reds; restored. Unit green; GameTests 1055/1055.

### M8 — final polish round (lane-gear-earth-final, 2026-12-02)
- Armour (2 render rounds, evidence/earth-gear/final_armor_polish.jpg): `conical_helmet` face hollowed below the brim
  (all army helmets show the face); Omashu brown brim + brown leather sash; Ba Sing Se dark green helmet and brown
  sleeves/tassets/trousers; Royal Guard own helmet `royal_guard_helm` (wide gold brim, crest fin, cheek guards) and
  gold-trimmed tabard (`army_cuirass_royal`); Metal Clan open-face `metal_clan_cap` with green crest stripe and a
  cable spool on the hip (`metal_clan_greaves`). Test EarthArmorPolishGeometryTest; EarthArmorGameTests counts 11/22.
- Surveyors' chains (1 round, final_chains.jpg): linked links along a sagging arch, weights at both ends
  (`chains_model()`), test SurveyorsChainsModelTest. The thrown renderer uses the same item model.
- Kit in use (1 round, final_kit_in_use.jpg): recorder takes of rock gloves, rock shoes (wall run) and the spool grapple.
- Tool fix: gear_showcase.sh starts Xvfb with setsid and closed fds (it held a caller's flock fd forever).
- Ruling: all seven rows PASS; weak points kept as notes in final-review/world.md - cost if wrong: one more polish round.

## RESUME POINT
Final polish round DONE (rows in final-review/world.md updated). Open findings, in order of value:
1. Royal Guard crest reads as a flat board: taper it or split it into a fan.
2. Metal Clan spool: the dark cable winding shows only up close; cap is slightly beret-like.
3. Chains weights are cubes: build them as a rough sphere of 3 rotated boxes; first-person links chunky.
4. Rock shoes have no visible look on the feet during the slide; rock gloves small on screen.
5. Omashu sash a little busy against the chest medallion.
