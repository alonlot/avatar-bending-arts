# SDD ledger: air world (Plan 4C, lane `lane-air-world`)

Plan: `docs/superpowers/plans/2026-09-18-phase-4-air-world.md` (Tasks 1-14). Spec authority:
`docs/superpowers/specs/2026-09-17-air-nomads-design.md` sections 4, 5, 7, 8, 9, 10.
Branch `lane-air-world` from origin/dev 7b27c76 (2026-11-30). Coordinator:
session_01RfGAouYW6XPdgB7P1aKzJR. Lane `lane-air` owns 4A Tasks 8-12 and 4B.

## Drift check against dev 7b27c76 (2026-11-30)

The plan was written for the Windows worktree `phase-4-air` (base 5727180, HEAVY lock wrapper,
`C:/Users/alonl/...` paths). Global amendments, binding on every task:

| Plan text | On dev | Amendment |
|---|---|---|
| `HEAVY <args>` / `python C:/.../heavy.py P4 -- bash ./gradlew` | no lock wrapper in the cloud | run `./gradlew <args>` from the repo root; at most two Gradle processes in the container |
| worktree `C:/Users/alonl/avatar_wt/phase-4-air` | `/home/user/avatar-bending-arts` | use the repo root |
| `git merge master` checks | lanes merge `origin/dev` | merge `origin/dev` at the start of each block and before READY TO MERGE |
| trailer `Claude Opus 5` | LANE_RULES | `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` + `Claude-Session:` line of this session |
| Task 1 Step 1: copy skill + `render_flythrough.py` from the Hogwarts project | both already on dev (skill under `.claude/skills/rendering-minecraft-structures`, `build_scripts/render_flythrough.py`, `build_scripts/render_textured.py`) | skip the copy; `render_textured.py` patched to find `/opt/pw-browsers/chromium` with `--no-sandbox` (Linux container); `pip install playwright` (Python package only, browser is pre-installed) |
| Playwright + system Chrome | Chromium at `/opt/pw-browsers/chromium` | as above |
| Interfaces: `AirState.reduceAttachment(float)` | absent; `getAttachment()/setAttachment(float)` (clamped) | `AirAccess.reduceAttachment` = `setAttachment(getAttachment() - amount)` |
| Interfaces: `AirData.sync(ServerPlayer)` | it is `AirCapability.sync(ServerPlayer)` | `AirAccess.sync` calls `AirCapability.sync` |
| Interfaces: `item.air.SandVialItem` with `color()` | absent: vials are `AirLoreItem`s `AirItems.SAND_VIAL_{RED,YELLOW,BLUE,GREEN}` | `AirAccess.vialColor(ItemStack)` maps those four items to `DyeColor` RED/YELLOW/BLUE/GREEN; no new item class |
| Interfaces: block `avatarbending:moon_peach` | registered id is `avatarbending:moon_peach_crop` (`AirBlocks.MOON_PEACH_CROP`) | generators place `moon_peach_crop` |
| `AirState` tiers / tattoo / temple bar / gliding | present: `clearTier`, `isTierCleared`, `clearedTierCount`, `isTattooed/setTattooed`, `isTempleBarred/setTempleBarred`, `isGliding/setGliding` | none |
| `AirItems.ANOINTING_ROBE` | present (also `ANOINTING_HOOD`) | none |

Per-task drift (anchors in `AvatarBending.java`, `Net.java`, `en_us.json`, `ScrollItem`, `Abilities`,
`BenderState.learn`, `MasteryTier`, `AbilityGameTestSupport`) is scanned by each implementer before
the task and listed below.

### Per-task drift

| Task | Drift | Amendment |
|---|---|---|
| 2 | none: `core.MasteryTier {NOVICE, ADEPT, MASTER}` exists as the plan assumes; `ClientBoundaryTest` scans `core` (so `core/air/temple` is guarded) | none |
| 2 | plan says "5 classes, 30 tests"; the plan's own test code has 31 (TrialAttemptTest has 11) | none (count only) |
| 3 | `AirAccess` assumes `AirState.reduceAttachment`, `AirData.sync`, `item.air.SandVialItem` | per the global table: `setAttachment(getAttachment() - amount)`; `AirCapability.sync`; new `AirAccess.vialColor(ItemStack)` maps `AirItems.SAND_VIAL_{RED,YELLOW,BLUE,GREEN}` to `DyeColor`, `sandDyeId` uses it |
| 3 | `AirBlocks` has no `templeBlock` helper and no 4C section; `AirItems.ITEMS` / `AirBlocks.BLOCKS` already registered once in the 4A block of `AvatarBending` | appended the plan's section at the end of `AirBlocks` (helper registers the `BlockItem` in `AirItems.ITEMS`); no new registration line |
| 3 | `AirTestKit` builds its own channel-less player and a naive floor | delegates to `AbilityGameTestSupport.newNetworkedServerPlayer` (also registers fireball containment) and `buildFloor` (clears blocks left by earlier batches); WIDTH/DEPTH from it |
| 3 | dev rule (AbilityGameTestSupport "BATCHES"): every new GameTest class gets its own `batch` | `AirCourseGameTests` uses `batch = "aircourse"`; later 4C classes get their own batch names too |
| 3 | `en_us.json` air block ends at `item.avatarbending.pilgrim_leggings` (line 226), water keys follow | the 4C air-world keys are inserted right after it, one contiguous block |
| 4 | none in the touched APIs (`BlockStateProperties.LIT`, `LevelAccessor.scheduleTick`, `Vec3.dot/normalize`, `Block.use` 1.20.1 signature all compile as written) | `AirPracticeGameTests` gets `batch = "airpractice"`; lang keys appended after `message.avatarbending.air_trial.abandoned` |
| 5 | plan puts `AirBlockEntities.BLOCK_ENTITIES.register(modBus)` "after the existing `ModParticles` line" | LANE_RULES: registration lines only inside the element's block; added once (P-32) at the end of the Plan 4A air block in `AvatarBending` (after `AirItems.ITEMS.register`) |
| 5 | `BenderState.chi().spend(float)` returns boolean, `MasteryTier.allows` exists; `ClientBoundaryTest` scans `registry` and `entity` (top-level), not `block/air/entity` | none: `AirBlockEntities`, `SpinningBoard` and `GatePanelBlockEntity` reference no client type; client classes live in `client/air` (`AirClientSetup` MOD-bus, Dist.CLIENT, its own class) |
| 5 | `AirGatesGameTests` | `batch = "airgates"` |
| 6 | plan registers the airball BER/entity renderer in `client/air/AirClientSetup` | coordinator ruling R-AW-CLIENTSETUP: appended to `client/air/AirTempleClientSetup` instead; lane-air's `AirClientSetup` untouched |
| 6 | no `AirEntities` class on the lane (creatures are a separate lane) | created `registry/AirEntities` holding only `airball` (not a creature); registered once in the air block of `AvatarBending` after `AirBlockEntities`. If the CREATURES lane also wants an `AirEntities`, it must extend this one (P-32) |
| 6 | `AirItems` ends with lane-air's staff/glider items + private constructor | `AIRBALL` appended at the end of the class (after the constructor, a `// ==== Plan 4C ====` section) |
| 6 | sound | TempleSfx vanilla fallbacks only; no sounds.json entries (coordinator note 2) |
| 6 | `AirballGameTests` | `batch = "airball"` |
| 7 | none in the touched APIs (`ChiPool.spend/refund`, `BlockStateProperties.OPEN/HORIZONTAL_FACING`, `BaseEntityBlock.createTickerHelper`) | `AirDoorGameTests` gets `batch = "airdoor"`; ids/properties as the plan: `air_door[facing,open]`, `air_door_lock[facing,master_only]`, `air_door_bellows[facing]` |
| 8 | `MasterSeatBlock.teach` sends `message.avatarbending.tier_too_low` on TIER_TOO_LOW; on dev that key is the scroll's "You are not skilled enough to read this" | uses the cast refusal keys `message.avatarbending.cast.tier_too_low.{adept,master}` with the ability name |
| 8 | `Ability`, `AbilityRegistry.get(String) : Optional<Ability>`, `BenderState.learn/hasLearned/restoreLearned` exist as the plan assumes; no scroll item is referenced (coordinator note 3: the seat teaches by ability id only) | none |
| 8 | `ElementScrolls.SCROLL_AIR_SCOOTER` (lane-npc-avatar) declares air_scooter as MASTER, while R-BRACKET-TIER asks 4B to declare the six bracket techniques ADEPT | flagged, not changed: if 4B registers air_scooter as MASTER, the seat refuses an Adept with "needs Master mastery" until anointing (fail-safe) |
| 8 | `MasterSeatGameTests` | `batch = "airseat"` |
| 8 | plan's break-it #2 (delete the barred check in `use`) could never go red: the test right-clicks the seat, which reads the real registry, where 4B's ids are not registered, so nothing is taught either way | the right-click body moved into `MasterSeatBlock.visit(ServerPlayer, BlockPos, lookup)` (behaviour unchanged, `use` calls it with `Abilities.REGISTRY::get`); `theSeatRefusesTheBarred` also asserts `visit(..., LOOKUP)` teaches nothing (test strengthened, not weakened) |
| 9 | `AirTempleHooksGameTests` looks up a `SandVialItem` in the item registry | uses `AirItems.SAND_VIAL_BLUE` (an `AirLoreItem`) and asserts the grain is exactly `DyeColor.BLUE` (stronger than the plan's `>= 0`) |
| 9 | plan registers `SandPaintingRenderer` in `AirClientSetup` | registered in `AirTempleClientSetup` (R-AW-CLIENTSETUP) |
| 9 | ids/properties: `incense_burner[lit]`, `wind_chimes`, `air_nomad_banner[facing]`, `presiding_master[facing]`, `sand_painting`, `air_insignia` | as the plan and as the templates place them; batches `airanointing`, `airhooks` |
| 9+ | world sound wiring replaces plan Tasks 13/14 for this lane; lane-air (merged at 767c8fe) already registers the 8 world cues: `core/sound/AirCueTable` rows `world_*` (NAMED/LOOP), events `avatarbending:air.world_<name>`, its `registry/AirSounds` and sounds.json entries | no 4C `AirSounds`, `AirCueTable`, sounds.json entries or subtitles (a first draft that added them was removed before commit). `TempleSfx` resolves `AirCueTable.row(name).eventId()` through `FireCues.resolve`, routes AWAKENING, GATE_SPIN, DOOR_OPEN, CHIMES, ANOINTING, AIRBALL_GOAL and the two air_ambience loops to them (vanilla stand-in if a cue does not resolve); the loud door cue plays at volume 0.5 from code since lane-air's sounds.json entry has none. JUnit for OGG/manifest consistency skipped: lane-air's `AirSoundAssetsTest` already covers every table row incl. `world_*`. Routing held by `AirSoundGameTests` (batch `airsound`) |
| 9+ | R-MANIFEST and placement GameTests | `AirManifestGameTests` (batch `airmanifest`), `AirTemplePlacementGameTests` (batch `airplacement`; templates placed at (6144,-60,6144) and (6144,-60,6656), chunks force-loaded for the test) |

## What 4C needs from 4A Tasks 8-12 (lane-air)

| 4A task | 4C use | Hard dependency? |
|---|---|---|
| 8 body passives (air cushion) | the hanging temple's drop is survivable thanks to the cushion (gameplay only) | no |
| 9 hypersensitivity (`SAirCuePacket`, Net id 9) | none; 4C adds no packets | no (Net is append-only; ids shift at merge, harmless) |
| 10-11 glider physics / staff | `AirState.isGliding` (exists); glider landing platform is a structure | no |
| 12 tattoo renderer, head styles, commands | the anointing sets `tattooed=true` (field exists); the arrows on the model are 4A's renderer | no (visual reward appears once lane-air lands Task 12) |

Conclusion: every 4C task can be built now. Merge-conflict surface with lane-air: `AirBlocks`,
`AirItems` (append-only sections), `AvatarBending.java` air block, `en_us.json` air block,
`sounds.json`. Keep 4C appends in their own clearly marked section.

## Rulings (lane)

- Ruling R-AW-SOUNDSPLIT -> superseded by the coordinator's catalog rule: one air sound catalog,
  lane-air's `build_scripts/air/generate_air_sounds.py`. The eight world cues this lane generated
  (once, 8 requests, 0 retries) are folded into its WORLD_CUES as world_* names and marked success
  in `air_sounds_manifest.json`; this lane's own script/manifest were removed (0bf12a5).
- Ruling N-5 (coordinator): scroll items are registered by lane-npc-avatar; this lane registers no
  scroll items; temple loot tables reference `avatarbending:scroll_<name>` ids.
- Ruling R-AW-CLIENTSETUP: 4C client registrations live in `client/air/AirTempleClientSetup.java`,
  never in lane-air's `AirClientSetup.java` (both lanes created that class; merge e9c9c44).

- Ruling R-AW-ORDER: structures (Tasks 1, 11, 12) are built in parallel with the Java tasks 2-10,
  by the lane controller, because they are the visual centre of 4C and need render iterations;
  Java blocks they place are referenced by id, and R-MANIFEST's GameTest proves the ids register.
  Cost if wrong: a template re-generation when a Java property name changes.
- Ruling R-AW-TESTKIT: `AirTestKit` keeps the plan's API (`floor/player/airbender/bender/clearTiers/
  use/inside/stepOn/hit`) but its floor and player delegate to `AbilityGameTestSupport` (one copy of
  the channel-less-player recipe, plot clearing between batches, fireball containment). Cost if
  wrong: none; a test needing a bare player can still build one.
- Ruling R-AW-BATCH: each 4C GameTest class has its own batch (`aircourse`, `airpractice`,
  `airgates`; later classes follow `air<topic>`), per the dev BATCHES rule. Cost if wrong: none.
- Ruling R-AW-VIALS: `AirAccess.vialColor` returns null (and `sandDyeId` -1) for any item that is
  not one of 4A's four vials; no new item class. Cost if wrong: one mapping line per new vial.
- Ruling R-AW-BREAKIT: Task 2's six JUnit "break it" mutations were applied together in one run
  (they touch independent guards); exactly the six named tests went red, then all green after
  restore. GameTest "break it" steps were not run per task (controller instruction: one
  runGameTestServer at the end of Task 5). Cost if wrong: a GameTest guard that cannot fail goes
  unnoticed until review re-runs the break-it list.

- Ruling R-AW-ONEPIECE: each temple is ONE template (`air/summit_temple`, `air/hanging_temple`),
  not the plan's jigsaw / list_pool pieces: the rock massif, cliffs and buildings only read as one
  mountain top (or one cliff) when generated together. Structure JSON: jigsaw, size 1, one
  single_pool_element, `start_height` = -GRADE (summit 12, hanging 6) projected to
  WORLD_SURFACE_WG, `beard_thin`. Cost if wrong: split a template later.
- Ruling R-AW-BLUE: Southern spires are light_blue_concrete with lapis bands and gold trim; a swatch
  render showed light_blue_terracotta reads grey-lavender. Hall roofs are orange acacia. Hanging
  Temple spires are plain green terracotta (spec: "green, plain"). Cost if wrong: palette constants.
- Ruling R-AW-SCALE (labelled deviation, canon gives no numbers): summit template 148 x 130 x 160
  (layout 120 x 120 plus a 14-block rock apron, 26 on the north for the meditation needles),
  sanctuary 19 wide x 38 tall + 30-tall spire, 20 Avatar statues on a 1.25-turn helix; hanging
  template 100 x 104 x 80, ~45-block drop from the lowest hall. Cost if wrong: constants.
- Ruling R-AW-BIOMES: summit in meadow, grove, snowy_slopes, windswept_hills,
  windswept_gravelly_hills (spacing 40 / sep 16); hanging in grove, snowy_slopes, windswept_* (72 /
  28). Jagged/frozen/stony peaks are excluded: their surface + the template height can pass the
  320 build limit. Cost if wrong: tag edit.
- Ruling R-AW-TILES: the browser renderer's memory grows with a template's bounding size (a
  120x118x120 template exhausts V8's 4 GB heap even when hulled to 11k cells), so whole-temple
  renders use `build_scripts/air/render_tiles.py`: hulled, cropped column tiles rendered under one
  camera (viewer `centre` param) and composited far-to-near. The viewer now also culls faces
  between opaque full blocks. Cost if wrong: none (render-only).
- Ruling R-AW-DUCT: the Hanging Temple sanctuary's non-master route is the air duct: rungs up the
  cliff face from the tier-B walkway to a one-wide duct into the sanctuary's west wall. The
  generator asserts the sanctuary is reachable with every door shut. The library's airbending
  door is bypassed through the anointing hall (its door is on the cliff-tunnel side).
- Ruling N-5 (coordinator): scroll items for ALL elements are registered by lane-npc-avatar, not
  by 4C. Task 10 here is only the two loot tables (`chests/summit_temple_novice`: the 5 Novice
  scroll ids; `chests/hanging_temple_adept`: the 5 Adept ids; no Master id anywhere), written
  against `avatarbending:scroll_<name>`. No scroll items, textures, models or lang. The loot
  GameTest parses the JSON and checks the tier split by id; it does not require the items. Until
  lane-npc-avatar lands, the server logs `Couldn't parse element loot_tables:avatarbending:chests/...`
  for both tables at load and the temple chests are empty. Cost if wrong: if lane-npc-avatar
  names the items differently, both tables (and the test's id lists) need a rename.
- Ruling R-AW-PAINTSPOT: the flying_bison painting's texture lives in `generate_air_textures.py`
  in one marked section after the helpers (not above `main()`), so it merges cleanly with the
  temple-block textures of Tasks 5-9; the variant is not in `minecraft:placeable` (temple-only).
  Cost if wrong: a tag file if players should hang it.
- Ruling R-AW-BREAK-WORLDGEN: the worldgen GameTest's break-it removes the hanging STRUCTURE SET
  (nothing references a set), not a template pool: a missing pool referenced by a structure makes
  the whole datapack refuse to load and fails every GameTest. Cost if wrong: none (test-only).

### Per-task drift (Task 10 / Task 12 Step 1 / AirWorldDataGameTests worktree)

| Task | Drift | Amendment |
|---|---|---|
| 10 | Ruling N-5: scrolls belong to lane-npc-avatar | only the two loot tables; no items/textures/models/lang |
| 10 | (moot under N-5, recorded for lane-npc-avatar) the plan's `airScroll("air_blast")` helper hides the item name from AbilityLangTest's `register\w*("name")` source scan, and `FireScrollGameTests.everyScrollTeaches...` counts EVERY registered `ScrollItem` as a fire scroll (16 air scrolls would turn it red; air abilities are not registered on this branch) | whoever registers air scrolls: spell names as `registerScroll("scroll_<x>", "<x>")` like FireItems, and scope that fire test to fire scrolls |
| 10 | the plan's `bothTempleLootTablesLoad` (LootData keys) cannot pass while the items are unregistered | replaced by `templeLootIsTieredAndNoMasterScrollIsEverLooted` on the JSON (per N-5); the load check belongs with the items |
| 11/12 | R-AW-ONEPIECE: one template/pool per temple | worldgen test checks `air/summit_temple`, `air/hanging_temple` pools, `{summit,hanging}_air_temple` structures and sets |
| 12.1 | none: Forge 47 has `ForgeRegistries.PAINTING_VARIANTS`, `PaintingVariant(int,int)`; vanilla lang `painting.<ns>.<id>.title/.author` | `AirPaintings` registered once, right after the AirCapability line of the air block |
| all | `StructureTemplateManager.get` of a missing template returned a present, 0x0x0 template in the break run | the template test's size check (not `isPresent`) is what goes red |
- Ruling R-AW-AMBIENT: the two 6-second ambience loops are replayed client-side from the marker's
  animateTick (1 in 3 for the Zephyr hum, 1 in 4 for a wind hallway). animateTick reaches one block
  only every few seconds at random, so this approximates a continuous hum without a sound-instance
  manager. Not heard in game yet. Cost if wrong: two constants, or a client loop instance later.
- Ruling R-AW-PLACEAREA: the placement GameTests place the full templates in dedicated areas
  thousands of blocks from the GameTest plots (fresh world every run, so nothing accumulates);
  positions asserted are read from the written .nbt files, not re-derived. Cost if wrong: a
  generator change moves a block and the test names the exact template position that changed.

## NPC spawn points (for lane-npc-avatar)

Template-relative feet positions per role, written by the generators to
`src/main/resources/data/avatarbending/air_npc_spawns/{summit_temple,hanging_temple}.json`
(`grade_y` = the template y that sits at terrain level). Roles: summit — monk_elder_sanctuary,
monk_cloister_cells, monk_wind_hallway, monk_plaza, avatar_quarters_keeper, trainer_gates,
trainer_pole_field, trainer_bagua, trainer_obstacle, trainer_straw, monk_meditation_terrace,
bison_keeper_stables, airball_players, glider_platform_watch, pilgrims_leaf_courtyard,
garden_monks, gatekeeper_torii, meditation_pinnacles; hanging — monk_elder_anointing,
monk_librarian, monk_pai_sho, zephyr_yard_meditators, airball_players, echo_chamber_monk,
statue_hall_keeper, gallery_monks, bridge_watch, sanctuary_guardian, meditation_circle.
Creature markers (for lane-creatures, entity ids avatarbending:<species>) are in the same summit
file under `creatures`: flying_bison_adult (1) and flying_bison_calf (3) on the stable floor,
winged_lemur (4) on the orchard path, koi (6) water cells in the two koi ponds. The generator
asserts each is open floor (or water two deep). Wire to CreatureSpawns once it is on dev.
To spawn in a placed structure: world pos = structure piece origin + rotated template pos (the
pieces use rigid projection; read the piece's rotation from its StructurePiece).

## Structure evidence and judgement (v1, 2026-11-30)

Renders in `docs/superpowers/evidence/air-world/` (`*_v1_*`; temple blocks from Java Tasks 3-9
had no textures yet, so they are absent from these images).
- Summit: reads as an Air Temple on a mountain top: a cluster of round white towers with orange
  pilasters and tall blue spires around the taller sanctuary, the orange-roofed wind hallway, the
  terraced garden curving around the slope down to the torii and the entrance stair. The north
  needles with rope bridges and the cantilevered glider deck read. Weak: the summit plateau is
  dense; the apron is a broad grey mound (in a world the terrain covers it).
- Sanctuary cutaway: the 20 stone Avatar statues with nation-colour sashes rise as one band on a
  spiral ledge; first version (3-block coloured statues) read as blobs and was redone.
- Hanging: from below, halls hang under the shelf with green spires pointing down, the basalt
  mushroom rock and its bridge read; from above only the meadow and Meditation Circle show
  (asserted: 0 built blocks visible from straight above). Weak: the halls read as flat trays from
  below; more inverted-pagoda detail would help.

## Final state and judgement (2026-11-30)

Plan 4C status: Tasks 1-12 done (11/12 as one template each, R-AW-ONEPIECE). Tasks 13/14 are
replaced by the coordinator's catalog rule: the 8 world cues were generated once, live in lane-air's
catalog, and temple moments and ambience play them (TempleSfx; vanilla fallback when a cue does not
resolve). Scroll items are not ours (N-5); temple loot tables reference their ids.

Final renders (every temple block textured): `docs/superpowers/evidence/air-world/*_final_*`.
Judgement:
- Summit: reads as an Air Temple on a mountain peak: the round white towers with orange pilasters,
  flared blue spires with gold trim and lapis bands around the taller sanctuary, orange hall roofs,
  the training plateau (Bagua ring and trigrams, straw ring, pole field, obstacle course, gate
  arches), stables and glider deck, five rounded bison on the leaf terrace, the garden switchbacks
  down to the sky-blue torii. The gate panels and airball goal board are drawn by BERs, which the
  offline renderer cannot show (placement is proven by GameTests).
- Hanging: from below the halls hang under the shelf as tiered inverted pagodas with plain green
  spires pointing down; the mushroom rock and one-wide bridge read; from above only meadow and the
  Meditation Circle (asserted). Hall of Statues: three 15-tall pale nun statues on 5-block daises.

Open findings (honest):
- Hanging Temple back face is a flat rock wall ~90 tall; fine against a mountain, stark on open
  ground. Its sanctuary is small (R7, 14 tall) and the 12 statues crowd the wall; the summit
  sanctuary is the full version.
- Not seen in a game client: placement on real terrain (beard_thin, sinking), lighting, BER boards,
  sounds. The placement GameTests prove the templates place and key blocks/chests/paintings exist.
- Temple chests generate empty until lane-npc-avatar registers the `scroll_<name>` items.
- Air scooter tier: lane-npc-avatar's scroll declares MASTER; R-BRACKET-TIER needs ADEPT (fail-safe).
- Creatures lane: `adrivenbisontakesoffclimbsthensinksandlands`, `acalledbisonfliestoitscaller`
  fail in this lane's GameTest runs after merging dev (see below for dev itself).
- Water `bloodbendingServerFlagRefusesEvenAtFullMoon`, fire `LightningGameTests.aFullChargeHits...`
  failed once each in implementer runs, passed in later runs: flakes outside this lane.

## RESUME POINT

- 2026-11-30: `templeChestsRollRegisteredScrollsOfTheirTierOnly` (AirWorldDataGameTests) rolls both temple chest tables 200x each from the server's LootDataManager; break-it (`scroll_tornado` added to hanging_temple_adept.json) went red ("rolled Master scroll avatarbending:scroll_tornado", 848 run, 4 failed: the two known bison tests, the older tier-split test, the new one); restored, green (848 run, 2 failed: only the known non-air `adrivenbisontakesoff...`, `acalledbisonflies...`).
- 2026-11-30: branch created and pushed; drift check done (above).
- fde07de: Task 1 tooling (air_nbt.py, tiled renderer), Task 11 and Task 12 structures (v1),
  worldgen JSON, NPC spawn points. NOT yet done for 11/12: the manifest/worldgen GameTest
  (AirWorldDataGameTests), AirPaintings (`avatarbending:flying_bison` variant used by 4 painting
  entities in the hanging template), loot tables (Task 10), final renders with temple-block
  textures.
- Java Tasks 2-4 committed by the implementer in its worktree (bd79df6, 76678fc, 2e86a4a), merged
  into the lane (f73bd53). Task 5 in progress (implementer A, branch air-world-tasks-2-5).
- Implementer C (parallel): Task 10 scrolls + loot, AirPaintings flying_bison, AirWorldDataGameTests
  (templates load, structures/sets/pools registered, painting registered).
- Sounds: 8 world cues generated once (Ruling R-AW-SOUNDSPLIT), committed, NOT wired yet (Task 13
  wiring after Task 9's chimes/incense blocks exist).
- Leaf courtyard rebuilt (statues read as beds -> rounded bison at 0.8 scale, terrace 54 x 22).
- NEXT: A continues with Tasks 6, 7, 8; then Task 9 + Task 13 wiring (AirSounds/AirCueTable with
  the 8 world cues + Tier-1/2 layers for 4B) + the manifest GameTest (every placed block id
  registered) + a structure-placement GameTest (place both templates, check key blocks); then
  final renders with block textures, runGameTestServer, READY TO MERGE.
- 2026-11-30: Task 2 (pure rules, `core/air/temple`) done on the implementer branch: 31 JUnit
  green; all six "break it" guards proved red (applied together, exactly the six named tests
  failed) then restored green; `./gradlew build` green (1511 JUnit, 0 failures).
- 2026-11-30: Task 3 (AirAccess, TempleSfx, AirTrialTracker, course blocks trial_mat / trial_hazard /
  trial_checkpoint / air_ambience, textures, AirTestKit, AirCourseGameTests) done on the implementer
  branch; `./gradlew build` green. GameTests and their "break it" steps not run per task (one
  runGameTestServer at the end of Task 5).
- 2026-11-30: Task 4 (meditation_mat[zephyr], bagua_centre, straw_burner[lit], straw_bundle[burning],
  AirPracticeGameTests) done on the implementer branch; `./gradlew build` green.
- 2026-11-30: Task 5 (gate_panel + GatePanelBlockEntity/SpinningBoard BER, GateCourse,
  AirBlockEntities registered once in the air block, TrialMatBlock spins the gates on a GATES start,
  AirGatesGameTests) done on the implementer branch; `./gradlew build` green (1511 JUnit, 0
  failures); one `./gradlew runGameTestServer`: "All 585 required tests passed" (batches aircourse 7,
  airpractice 6, airgates 5 ran; the known fire flake did not fire this run). GameTest "break it"
  steps of Tasks 3-5 not yet run. Not seen in game: the BER-drawn gate boards and block textures
  (no client run). Next: Tasks 6-10.
- 2026-11-30: Task 10 (loot tables only, Ruling N-5), Task 12 Step 1 (`AirPaintings` flying_bison
  + generated 64x32 texture, judged from a 12x render: reads as a white six-legged sky bison with
  horns, flat tail and brown arrow over cloud swirls in an orange frame; weak: the arrowhead is a
  blob at 1x, the muzzle is a little pig-like), `AirWorldDataGameTests` (4 tests, batch
  `airworlddata`: loot tier split, both templates load non-empty, structures/sets/pools registered,
  painting registered 64x32). Break-it, all four applied in one run: exactly these four went red
  (+ the expected `everyavatarbendingtemplateloadsandeverypoolelementresolves` from the renamed nbt)
  then restored. `./gradlew build` green (1511 JUnit, 0 failures). Green run: 584 GameTests, 1
  failure, `bloodbendingserverflagrefusesevenatfullmoon` (water; red in both runs in this worktree:
  the log shows the water-server TOML watcher failing "Table [bloodbending] declared twice" while
  the test sets the flag, likely a write/re-read race; not investigated, no 4C file involved). Open: the manifest
  "every block id is registered" test (controller, after Tasks 5-9).
- b0cd971 (lane after merging origin/lane-air, origin/dev, Tasks 2-5, Task 10 loot + painting +
  worldgen GameTests): `./gradlew build` green; `runGameTestServer` "All 699 required tests passed".
  WaterCastPathGameTests.bloodbendingServerFlagRefusesEvenAtFullMoon failed twice in implementer
  C's worktree (water TOML watcher "Table [bloodbending] declared twice") but passed here; not this
  lane's code; watch it.
- 2026-11-30: merged lane-air-world e9c9c44 into the implementer branch. Task 6 (airball entity,
  airball_goal[facing] + BER, AirEntities, AirItems.AIRBALL, AirballGameTests) done; `./gradlew
  build` green (1658 JUnit, 0 failures). GameTests at the end of Task 8.
- 2026-11-30: Task 7 (air_door / air_door_lock + AirDoorLockBlockEntity / air_door_bellows,
  AirDoorGameTests) done; `./gradlew build` green. GameTests at the end of Task 8.
- 2026-11-30: Task 8 (master_seat[facing], AirTempleData invention memory, MasterSeatGameTests)
  done; `./gradlew build` green (1658 JUnit). runGameTestServer before the seat refactor: "All 708
  required tests passed" (airball 3, airdoor 6, airseat 4 + the Task 3-5 batches).
- 2026-11-30: GameTest "break it" for Tasks 3-8 (one run, nine mutations on independent guards,
  script `build/tmp_extract/break68.py`, not committed): exactly the 10 expected tests went red and
  no other -- airbendingPushesTheBall (pushByAir without setDeltaMovement), enteringTheGoalScores...
  (scored without onPoint), aBarredMasterFindsTheSanctuaryShut... (no mechanism check),
  theDoorClosesItselfAgain (no close), theSeatRefusesTheBarred (no barred check in visit),
  theInventionPath... (no hasLearned(air_scooter)), sandbagContactEndsTheObstacleRun (no onContact),
  spiralGustPutsOutTheFire + straightGustDrivesTheFireIntoTheStraw (spiral inverted),
  anyPanelContactEndsTheAttempt (strikeAll without onContact). Restored; final
  `./gradlew runGameTestServer` on 7f53dac: "All 708 required tests passed".
- 2026-11-30: merged lane-air-world 4d9a5d6. Task 9 (incense_burner, wind_chimes, air_nomad_banner,
  presiding_master + BE, sand_painting + BE + renderer, air_insignia, AnointingSite, AirTempleHooks
  facade, AnointingGameTests, AirTempleHooksGameTests) done; `./gradlew build` green (1658 JUnit).
- 2026-11-30: merged lane-air-world 767c8fe (lane-air's sound catalog). World chunk done on the
  implementer branch: Task 9 (f23e675), R-MANIFEST + placement GameTests (d9dfc69; the FULL summit
  148x129x160 and hanging 100x104x80 templates place in a GameTest in seconds, no memory trouble),
  TempleSfx routed through lane-air's AirCueTable world rows (aaa14fa). `./gradlew build` green
  (1726 JUnit). runGameTestServer before the lane-air merge: "All 724 required tests passed".
  Break it (one run, 8 mutations, script build/tmp_extract/break9.py, not committed): exactly the
  10 expected tests red -- chimesRungByBentSmokeEndTheCeremony + thePresidingMasterBendsTheSmoke...
  + theInventionPathQualifiesAtThirty (anoint() removed), aHallWithoutIncenseIsRefused (incense
  count forced to 1), onlyASustainedBlastDrivesThePipes (SUSTAINED guard dropped),
  aVialPaintsAndAGustScattersThePainting (u/v swapped), everyModBlockTheTemplatesPlaceIsRegistered
  (unknown id in the manifest), theSummitTemplePlaces... (insignia asserted one block off),
  theHangingTemplePlaces... (5 paintings expected, found 4), theHeroMomentsAndAmbiencePlayTheWorldCues
  (DOOR_OPEN routed to the vanilla flute). Restored.
  Final runGameTestServer on aaa14fa (twice, all air batches green both times, incl. airsound,
  airmanifest, airplacement, airanointing, airhooks): run 1 "1 required tests failed" =
  WaterCastPathGameTests.bloodbendingServerFlagRefusesEvenAtFullMoon; run 2 "1 required tests
  failed" = LightningGameTests.aFullChargeHitsMuchHarderThanATap ("full 0.0"). Each passed in the
  other run and in the break run; neither touches air-world code. Reported as flakes (new since the
  lane-air merge), not hidden; open finding for the coordinator.
- dfd9fd9: Bagua lap float-rounding fix. `./gradlew build` green; runGameTestServer: all air
  batches pass; 2 required failures, both creatures-lane bison tests from dev.
- RESUME: if resumed, see "Open findings". Next candidate work: in-client screenshots of a placed
  temple (recorder on dev), Hanging sanctuary enlargement, a sloped back for the hanging cliff.
- Owner rule (coordinator, dev aa692d85, LANE_RULES "Process"): any further 4C work is coded by
  Agent-tool sub-agents with model "sonnet"; this session only plans, briefs, reviews renders/diffs
  and integrates. Plan 4C was reported READY TO MERGE (015a492) before the rule arrived.
- 2026-11-30 PAUSE (coordinator, owner order). State at pause:
  - Plan 4C merged into dev by the coordinator (015a492). Later lane commits: dc9eb264 (chest-roll
    GameTest, READY sent), bde534e3 (merge origin/dev, clean). Lane branch clean and pushed.
  - Decor pass on the Hanging Temple (banners, wind chimes, prayer flags, lanterns; coordinator's
    polish idea) was stopped mid-task. Its unreviewed work is a WIP commit c7444ebf on branch
    `air-world-decor` (pushed). On RESUME: review its renders, re-run the generator checks (nothing
    visible from above, rooms under the ridge, walk check, support for chimes/lanterns), build and
    runGameTestServer, then merge into lane-air-world and send READY.
  - Open findings unchanged (see "Final state and judgement").
