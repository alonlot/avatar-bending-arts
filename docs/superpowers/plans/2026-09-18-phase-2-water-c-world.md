# Phase 2 (Water) — Plan C: Water World — Blocks, Trials, Structures, Scrolls, Loot

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Water Tribes exist in the world: a non-bender is awakened by Pakku's rhythm drill, an Adept earns Master tier and Healing at a healing-hut mannequin, a healer arms the full-moon rite at the Spirit Oasis (Plan D finishes it with the counter), Tui and La punish anyone who harms them, the canal lock rises only for a waterbender, Hama's scroll teaches bloodbending with permanent consequences (or not at all when the server says so), the Foggy Swamp elder sells Plantbending, and all of it stands in five generated structures with their scrolls and loot.

**Architecture:** Trials and mechanisms are *interaction blocks* (ruling P-3 / D10) whose rules live in pure, JUnit-tested classes under `core/water/` and whose world-side state machines live in `worldgen/water/`, driven by block `use()` and scheduled `tick()`. Structures are Python scripts that write gzipped NBT templates (own writer, ruling P-12); each is placed by a **single-piece data-driven jigsaw** structure with a biome tag (ruling C-1) — the ice city is composed in Python from its building modules, and each mechanism building is also saved as a standalone "piece" template so GameTests can run the real trial blocks inside the real build. "Never freezes" is implemented with vanilla's own rule: water freezes and snow settles only where block light is below 10, so the oasis, canals, harbor and dodging lane are lit (ruling C-5).

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, GameTest (`runGameTestServer`), Python 3 + Pillow 10.4, the `rendering-minecraft-structures` skill (headless Playwright + system Chrome).

**Spec:**
- `docs/superpowers/specs/2026-09-17-water-tribes-design.md` — the authority for content (sections 2.2, 2.3, 3, 5, 6 are this plan's)
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` — master (5.4 world edits, 8 progression, 10.1 sound, 11 verification are binding)
- `docs/superpowers/sdd/phase-2/architecture.md` — the cross-plan contract (names fixed; this plan is "C — world")
- `docs/superpowers/sdd/water-world/progress.md` — rulings P-1..P-12 (binding)
- `docs/superpowers/plans/2026-09-18-phase-2-water-a-foundation.md` and `...-b-gear-culture-sound.md` — the names this plan consumes (table below)

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. mod_id `avatarbending`, package `com.avatarbending`. Never change versions.
- Work only in `/home/user/avatar-bending-arts` (branch `lane-water-world`, from `origin/dev`). Absolute paths. Plan A is on dev; Plan B (lane-water-gear) and Plan D (lane-water) run in parallel lanes (see Amendments).
- **Memory lock:** EVERY Gradle command is `./gradlew <args> --console=plain`, run from the worktree root. Waiting for the lock is normal; never bypass it.
- **No GUI, ever.** In-game verification = GameTests via `runGameTestServer`, plus log inspection. Structures are verified by the headless textured renderer (`build_scripts/render_textured.py`, system Chrome via Playwright — not desktop control).
- **Purity:** classes under `core/`, `primitive/`, `ability/` import no `net.minecraft.*` / `net.minecraftforge.*`. `ClientBoundaryTest` must pass. This plan's pure classes live in `core/water/`.
- **Server authority:** trials, offerings, trades and the lock run only on the server (`level.isClientSide` returns early in every `use()`).
- **World edits** (rules §6): the canal lock's one bender-driven change (the stone's stage) is snapshot → set → `ForgeEventFactory.onBlockPlace` with the bender as actor → `snapshot.restore(true, false)` on veto; chamber cells are only ever air/water/gate, never a block entity; nothing drops.
- **Packets:** this plan adds none. (Any future packet: 6-arg `registerMessage`, explicit `NetworkDirection`, bounded decoder.)
- **Resource ids in JSON are namespaced** `avatarbending:...` — every model, blockstate, loot table, pool and tag here is.
- **SRG names for reflection** — this plan uses no reflection.
- **Tests that can fail:** every key GameTest/unit test has a "temporarily break X, confirm RED, restore" step. Do it and report it.
- **Structures are never committed unseen:** every structure task ends with textured renders (yaw/pitch in RADIANS) including `--cut z` and `--hide minecraft:water` for sealed/flooded builds, saved under `build/shots/water/`, which the reviewer must open; plus a block census; plus a GameTest that the template loads at its declared size.
- **Sound** (master 10.1): this plan generates nothing. It plays vanilla events, or Plan B's `avatarbending:water.release|healing|full_moon` looked up by id with a vanilla fallback.
- **Merge safety:** registrations go in `WaterBlocks` / `WaterItems` / `WaterEntities` (Plan A's classes, append-only) and in the new `WaterLootConditions`; the only shared-file edits are one line in `WaterRegistries.register`, one line in `build.gradle`'s `gameTestOnlyPatterns`, and appended keys in `en_us.json`. Never touch the mixin refmap properties, the playerAnimator patch/JarJar machinery, `CREDITS.txt`, or the SHA-256 pin.
- **Git:** never commit `build/`, `.gradle/`, `run/`, `.superpowers/`. `git add` explicit paths only. Commit trailer `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`; if git lacks an identity use `git commit ...`.
- **No invented content:** every feature traces to the water spec; canon names go in Javadoc and `en_us.json`; deviations are labelled (D1-D12, and this plan's rulings C-1..C-19).

## Rulings made by this plan

- Ruling C-1: every water structure is a **single-piece** jigsaw (`size` 1); Agna Qel'a is composed in Python from its building modules, and the mechanism buildings are also written as standalone templates under `structures/water/pieces/` (excluded from the shipped jar) for GameTests and cutaway renders — internal jigsaw connectors would have to align water surfaces across pieces and fail silently when they don't; a single piece is deterministic and testable end to end with `Structure.generate` — cost if wrong: no randomised city layout.
- Ruling C-2: the rendering tooling is checked out from commit `54d9939` (Plan 1E Task 1: the Hogwarts skill copied verbatim **plus** two deepslate atlas fixes and `build_scripts/render_textured.py`) instead of re-copying from the Hogwarts repo — P-12's intent (identical files merge clean) holds, and the fixes come along — cost if wrong: if 1E later edits those files the Phase-2/1E merge is an add/add conflict to resolve in 1E's favour.
- Ruling C-3: twelve `scroll_<root>` items (the Novice and Adept roots) plus `hama_scroll` as the **only** bloodbending scroll; no `scroll_bloodbending` — a second bloodbending item would either bypass P-7's consequences and config gate or duplicate them — cost if wrong: one alias item to add.
- Ruling C-4: water scrolls learn through the pure `WaterScrollCatalog` (root → tier, from the contract table) instead of `Abilities.REGISTRY`, and the trials call `BenderState.learn` directly — so scrolls and trials work, and are GameTested, before Plan D registers the abilities — cost if wrong: Plan D must declare the same `requiredTier()` per root (Plan D's Task 1 pre-flight can assert it).
- Ruling C-5: "never freezes" = vanilla's rule, verified in the jar: `Biome.shouldFreeze` and `shouldSnow` need block light < 10; ice melts above 11 minus its light opacity, snow layers above 11. The oasis is lit with invisible `minecraft:light` blocks, canals/harbor/lane with sea lanterns in the bed; lanterns near ice windows are soul lanterns (light 10). Build scripts assert both rules; GameTests check the real biome logic — cost if wrong: glow visible in the canals.
- Ruling C-6: an armed rite lives in memory until dawn (per player UUID), not in `SavedData` — it is night-scoped — cost if wrong: a server restart mid-night means one more offering.
- Ruling C-7: no Southern-elder block; the ice-dodging quest hook is Plan B's `ice_dodging_start` marker on the Southern village dock (the contract lists only the lectern and the swamp elder seat as Plan C's master/elder blocks) — cost if wrong: P-3's "Southern elder" has no dialogue block (listed under "not included").
- Ruling C-8: the Foggy Swamp elder also refuses bloodbenders (spec 2.3: Water Tribe NPCs turn on them; the Foggy Swamp Tribe is a Water Tribe) — cost if wrong: one verdict line.
- Ruling C-9: trial and mechanism blocks are unbreakable fixtures (`strength(-1, 3600000)`, no loot, `PushReaction.BLOCK`); decorative blocks are ordinary — a broken target, node or gate soft-locks a trial (1E Task 2 review finding) — cost if wrong: creative mode needed to remove them.
- Ruling C-10: Tui and La cannot be hurt; harming them triggers the eclipse and they live on; only `/kill` and the void remove them — cost if wrong: none.
- Ruling C-11: the awakening drill is the scroll's 22 named figures (spec table figures 1-22 of the 24-step form), one 30-tick beat per figure, on eight targets (one per posture); one wrong strike or one unstruck beat fails — cost if wrong: timing constants in `PostureRhythm`.
- Ruling C-12: the chi path is 6 route nodes and 4 branch stubs, 30 seconds; re-touching the node just traced is harmless (1E R4 lesson) — cost if wrong: constants.
- Ruling C-13: Plantbending's 16 emeralds (D11) are paid from the main-hand stack — cost if wrong: an inventory-count helper.
- Ruling C-14: the lunar blessing lasts 12000 ticks — cost if wrong: one constant.
- Ruling C-15: "permanent and public" = the profile flag plus a server-wide system message, set only when the scroll actually teaches — cost if wrong: message wording.
- Ruling C-16: the canal lock rises and falls three layers at 10 ticks each between 3x3 gates; a veto of the stone's stage change refuses the whole cycle — cost if wrong: constants in `CanalLockGeometry`/`CanalLockCycle`.
- Ruling C-17: the armory's "captured Fire Nation uniforms" are red-dyed leather on armor stands (1E's armor is not on this branch) — cost if wrong: swap item ids after the merge.
- Ruling C-18: catgators are not built (no entity in any plan); their pens are — cost if wrong: empty pens.
- Ruling C-19: the koi renderer registers in Plan C's own `client/water/WaterWorldClientSetup`, not in Plan B's `WaterClientSetup` — no edits to another plan's class — cost if wrong: two small client subscriber classes.

## Amendments: lane-water-world drift check (2026-11-30). AUTHORITATIVE: they override the task text below

The plan was written on 2026-09-18 for a Windows worktree on which Plans A and B ran first. It now
runs on branch `lane-water-world` (from `origin/dev`), in parallel with the Plan B lane
(`lane-water-gear`) and the Plan D lane (`lane-water`). A drift check of all 16 tasks against dev
(7b27c76) produced the amendments below. Global text fixes are already applied in place: Gradle runs
as `./gradlew ...` (no heavy.py; at most two Gradle builds per container), repo path
`/home/user/avatar-bending-arts`, trailers `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`
plus the session's `Claude-Session:` line, ledger `docs/superpowers/sdd/water-world/progress.md`
(committed), and `export_assets.py --mod-namespace avatarbending`.

### Harness and shared files
- **AM-1** `gametest/water/WaterGameTestSupport` already exists on dev (owned by the Plan D lane). Plan C's
  helpers (`ARENA`, `player`, `state`, `waterBender`, `markBloodbender`, `floor(h,int,int,Block)`,
  `findAll`, `findOne`) go in a NEW class `gametest/water/WaterWorldTestSupport` (every Plan C
  reference is already renamed in this file). Never edit `WaterGameTestSupport`.
- **AM-2** Every Plan C GameTest class has its own named batch (`water_world_templates`, `water_world_decor`,
  `water_world_drill`, `water_world_healing`, `water_world_moon`, `water_world_lock`,
  `water_world_scrolls`, `water_world_gen`). No Plan C test runs in the default batch. Each batch
  that sets day time or weather gets an `@AfterBatch` restore in a new Plan C class
  `gametest/water/WaterWorldBatchHygiene` (not D's `WaterBatchHygiene`, R-INT-6).
- **AM-3** GameTest plots are under natural terrain near y=-60 (R-INT-5). Freeze and snow checks use block
  light only and hold there. A test that needs sky uses `AbilityGameTestSupport.relYAboveSurface`.
  A test that needs `Structure.generate` uses a far chunk (`new ChunkPos(2000, 2000)`, as
  `FireWorldGameTests`) so it does not generate next to other plots. The world is NOT flat.
- **AM-4** `block/water/WaterBendingTarget` already exists (R-T1-2): Task 6 implements it and does not create
  it. Task 6 also writes D's deferred acceptance test `waterBendingTargetIsNotifiedNotEdited`
  (the placeholder at `WaterWorldEditGameTests.java:166` belongs to D; Plan C's version lives in
  `CanalLockGameTests` and calls the target through `WaterWorldEdit` if that path exists on dev,
  otherwise directly).
- **AM-5** Registration: Plan C's blocks, items, entities and loot conditions live in Plan C holder classes
  that register on the existing DeferredRegisters, so Plan B and Plan C never append to the same
  class body: `registry/WaterWorldBlocks` (on `WaterBlocks.BLOCKS`), `registry/WaterWorldItems`
  (on `WaterItems.ITEMS`), `registry/WaterWorldEntities` (on `WaterEntities.ENTITIES`) and
  `registry/WaterLootConditions` (own DeferredRegister). Each holder has
  `static void bootstrap() {}`; `WaterRegistries.register` gets ONE line
  `WaterWorldRegistries.bootstrap();` as its first statement, which loads the holders. Every
  `WaterBlocks.X` / `WaterItems.X` / `WaterEntities.X` the task code names for a Plan C object
  becomes `WaterWorldBlocks.X` / `WaterWorldItems.X` / `WaterWorldEntities.X`. A registry class is
  still registered once (P-32). Every `register("literal")` stays a literal (AbilityLangTest).
- **AM-6** `en_us.json`: Plan C keys form ONE contiguous block placed right after the existing water block
  (after `entity.avatarbending.water_mass`). Never reformat other keys. Task 7's 16
  `ability.avatarbending.<root>` keys are DELETED (Plan D owns them; `AbilityLangTest` fails on
  keys for unregistered abilities).
- **AM-7** `build.gradle` gets one line in `gameTestOnlyPatterns`
  (`'data/avatarbending/structures/water/pieces/**',`). Shared file: report it to the integrator.

### Scrolls and loot
- **AM-8** `WaterScrollItem extends Item` (not `ScrollItem`): `FireScrollGameTests` walks every
  `ScrollItem` and asserts it is one of the 13 fire roots. It carries its own `abilityId()`/`root()`.
- **AM-9** Scroll items are registered with literal names, like `FireItems.registerScroll`:
  `waterScroll("scroll_stream_the_water", "stream_the_water", Rarity.UNCOMMON)`.
- **AM-10** `WaterScrollCatalog` is derived from the pure `core/water/WaterAbilityIds.FAMILIES` (root and
  tier) instead of re-typing tiers; its unit test asserts the 12 Novice/Adept roots and that
  bloodbending is MASTER and taught only by `hama_scroll`.
- **AM-11** Plan B is absent from dev. Loot tables that name an unknown item fail to parse as a whole in
  1.20.1. `generate_water_loot.py` has a `PLAN_B_ITEMS` set and reads which of them exist from
  `registry/*.java` (`register("<id>"` literal); entries for missing ids are left out and the
  script prints them. When Plan B merges into dev, re-running the script restores them (no edit).
  Templates may name Plan B ids now: an unknown block reads as air, an unknown entity is skipped, an
  item frame with an unknown item is empty. The render export lists those ids as known-pending
  (`PLAN_B_PENDING` in `water_nbt.py`), not as failures.
- **AM-12** Task 12's Java must not reference `WaterBlocks.ICE_DODGING_START/FINISH`: it checks the
  template palette by block id string (`template.save()` palette, as fire's `templateStates`).
  The live marker count test is added when Plan B is on dev.
- **AM-13** Sounds: Plan B's `water.release|healing|full_moon` are looked up by id with a vanilla fallback,
  as planned. Reuse D's `ability/water/WaterSoundCues` if it exists on dev at implementation time.

### The full-moon rite (Plan D ruling D-R2)
- **AM-14** A real client cannot cast `phase_change_counter` before Phase Change is learned (only equipped,
  learned families are sent). So an ARMED offering (full moon, healing learned, not a
  bloodbender) TEACHES `phase_change` at once (MASTER) and arms the rite until dawn. Plan D's
  counter, cast while the rite is armed, calls `completeCounter`, which completes the rite (chat
  line + `water.full_moon` cue + lunar blessing refresh) and is idempotent for teaching. The tests
  `completeCounterTeachesPhaseChangeOnlyWhenArmed` become `armedOfferingTeachesPhaseChange` and
  `completeCounterCompletesOnlyWhenArmed`.
- **AM-15** Task 5 installs the rite into D's seam: `WaterPlanHooks.setRite(...)` (or the setter the class on
  dev actually has) from a `FMLCommonSetupEvent` listener in `WaterWorldEntityEvents`, mapping
  `isRiteArmed` and `completeCounter` to `SpiritOasisRite`. No edit to `AvatarBending.java`.

### Plan bugs fixed
- **AM-16** Palace: the middle insignia carving sits in the waterfall column; move it out of the column.
- **AM-17** Healing hut: the mannequin head is inside the roof layer; raise the roof (the hut is redesigned,
  AM-20; the route shape and the 6-node/4-branch rule stay).
- **AM-18** Spirit Oasis: its moon gate must open onto open ground (in the redesign it opens onto the
  palace's rear terrace).
- **AM-19** Swamp walkways start at each hut's door and route around huts; ladders always face a solid
  backing block; prison cage chains hang from a real beam; prison structure set gets
  `exclusion_zone {other_set: "avatarbending:caldera_town", chunk_count: 4}`.

### Structures: the scale and style bar (owner's directive), replaces the geometry of Tasks 8-15
The plan's geometry is box-on-grid with slab roofs, two tiers 5 blocks apart and a 3-block "cliff".
That does not meet the bar: structures must be large, detailed, and recognisably Water Tribe in
the show's style. Tasks 8-15 keep their mechanisms (lock, school targets, chi-path route, oasis gate
and threshold, swamp elder seat, Hama's cell, every chest/loot id and every GameTest contract), and
their GEOMETRY is replaced by the briefs below. Each structure is iterated against textured renders
(whole build, cutaways, close-ups) until it reads as the show; JPEG evidence goes to
`docs/superpowers/evidence/water-world/`.

- **AM-20 Size limit (WW-S1).** A single-piece jigsaw places the template from the start chunk's corner, and
  only chunks within 8 of the start get a reference. So each template must stay at or below
  112 x 112 blocks horizontally (12-block beard margin); height is free (up to ~96). Agna Qel'a
  uses the full 112 x 112 and rises to ~85 blocks.
- **AM-21 Agna Qel'a (Task 8, 9, 10, 11 composed into one template, 112 x ~90 x 112).** Front (south) to
  back (north):
  the bay with an offshore field of blue-ice spikes leaning outward (z ~100-111); a great
  curtain wall ~28 high, with buttress pillars, recessed tall arches, a crenellated walk and a large
  carved Water Tribe emblem (crescent moon over three waves) in light-blue/blue ice on its outer
  face, the main canal passing through a blue-ice water gate with the canal lock beside it;
  inside, four or five stepped tiers each 7-9 blocks higher than the last, climbing north to the
  palace. Every tier has canals (connected by waterfalls between tiers) bridged by packed-ice
  arches. Buildings are varied in size and shape: domed ice houses (rounded snow/packed-ice
  domes), tall slender towers with pointed spires, arched doorways and windows, light-blue
  concrete painted trim bands, whale-bone (bone block) ribs inside every large span, one carved-ice
  block per facade. The side edges are carved ice-cliff masses rising above the city. The palace
  (Task 9) crowns the top tier: a stepped pyramid with a 45-55 wide base, 4-5 tiers, a wide
  grand staircase flanked by totem poles, a moat pool with waterfalls fed from pipes, and the
  interior hall (arch on four pillars, two cauldron sculptures, insignia, waterfall behind the
  arch). The Spirit Oasis (Task 11) sits behind and below the palace in a cove at the foot of an
  ice cliff with a waterfall, walled, green and warm, its moon gate opening onto the palace's rear
  terrace. Pakku's school (Task 10) is an open courtyard on a middle tier with spectator steps,
  ice walls, the target ring and a water channel. Healing huts (Task 10) are small domed ice
  classrooms. The armory (Task 9) is on the warriors' training ground with a yard. Mechanism
  pieces (canal_lock, pakku_school, healing_hut, spirit_oasis) are still also saved standalone
  under `structures/water/pieces/` for GameTests.
- **AM-22 Southern village (Task 12).** Raided (common, ~64 x 64): conical and A-frame sealskin hide tents
  (white/brown wool and leather-coloured blocks over spruce/bamboo poles), a few snow igloos,
  the elder's larger tent with the canon interior (pelts over bamboo floor, square fire pit with one
  course of bricks, mats on four sides, a stew pot hung on a chain, headdresses/spears/skins on the
  walls), drying racks, kayaks/canoes on the shore, a lookout tower, and the gapped snow wall; the
  ice-dodging dock and lane on the shoreline. Rebuilt (rarer, ~80 x 80): a gated ice-and-snow
  compound in the Northern manner but lower and squarer, with domes, watchtowers, an obstacle
  course, sub-level pens, a central plaza and the dock.
- **AM-23 Foggy Swamp village (Task 13, ~72 x 72).** Irregular huts of different sizes and heights
  built around and between living mangrove trunks, on stripped-log and fence stilts in shallow
  water; curving plank walkways without railings that connect every door; moss, hanging leaves and
  mangrove-root roofs; a raised central platform with the communal fire pit; moored skiffs;
  catgator pens (empty, C-18). Greens and browns, no ice.
- **AM-24 Banyan-grove tree (Task 14, ~96 x 60 x 96).** One enormous tree made of many fused prop-root
  trunks forming a grove, a broad canopy with layered leaves, hundreds of hanging aerial roots, the
  hollow root chamber with the elder's seat. Not a lollipop.
- **AM-25 Fire Nation prison (Task 15).** Size stays (a small ruin, P-7); fix AM-19.
- **AM-26 NPC hooks.** Every settlement script records named NPC spawn points (Pakku in the school, the
  healer in the huts, the chief in the palace, guards on the wall, villagers, the Southern elder,
  the swamp elder, canoe-poling benders on the canals) in a `NPC_POINTS` table; the build writes
  them to `docs/superpowers/sdd/water-world/npc_points.json` (template-local coordinates, role,
  facing). Nothing is placed in the world for them (P-3); the NPC lane reads the file.

## Names this plan consumes (verify in Task 1, Step 1)

| From | Name | Used for |
|---|---|---|
| A | `core/water/WaterProfile`: `isBloodbender()`, `setBloodbender(boolean)`, `getEclipseStrippedUntilDay()`, `setEclipseStrippedUntilDay(long)`, `getOasisBlessingUntil()`, `setOasisBlessingUntil(long)`, `hasOasisBlessing(long gameTime)`, `isStripped(long currentDay)` | consequences, blessing, eclipse |
| A | `core/water/WaterProfiles.get(ServerPlayer)`, `save(ServerPlayer, WaterProfile)` | profile I/O |
| A | `core/water/WaterChiSampler.inputsFor(ServerPlayer)` → `WaterChiConditions.Inputs` with `oasisBlessing()`, `eclipseStripped()` | contract-seam assertions in GameTests |
| A | `core/water/LunarCalendar.isFullMoonNight(long)`; `LunarEclipseSchedule.nextFullMoonDay(long)` ("the day index of the first full moon strictly after the current day") | offering, koi eclipse |
| A | `core/water/WaterPhase.LIQUID` | `WaterBendingTarget` signature |
| A | `config/WaterConfig.BLOODBENDING_ENABLED` (`ForgeConfigSpec.BooleanValue`), `WaterConfig.bloodbendingEnabled()` | P-7 gate |
| A | `registry/WaterRegistries.register(IEventBus)`, `WaterBlocks.BLOCKS`, `WaterItems.ITEMS`, `WaterEntities.ENTITIES`; `WaterCreativeTab` lists every `WaterItems` entry automatically | registration |
| B | item ids `water_skin`, `sea_prunes`, `seaweed_bread`, `seaweed_noodles`, `seaweed_cookies`, `swamp_skiff`, `bone_spear`, `wolf_shield`, `battle_club`, `jaw_blade`, `whale_tooth_scimitar`, `whale_tooth_machete`, `water_tribe_axe`, `boomerang`, `betrothal_necklace` (NBT `Carver`, `Motif`, `Heirloom`) | loot, item frames |
| B | block ids `spirit_oasis_spring`, `ice_dodging_start`, `ice_dodging_finish`; fields `WaterBlocks.ICE_DODGING_START`, `WaterBlocks.ICE_DODGING_FINISH`; the markers count a boat within 2 blocks horizontally | oasis, Southern lane |
| B | entity id `avatarbending:swamp_skiff` (a `Boat` subclass) | moored skiffs |
| B | sound ids `avatarbending:water.release`, `water.healing`, `water.full_moon` (looked up by id) | trial cues |
| D | calls `WaterBendingTarget.onWaterBending`, `SpiritOasisRite.isRiteArmed`, `completeCounter`, `arm` (its plan names `arm(ServerLevel, ServerPlayer)`) | produced here |

---

## File Structure

| File | Responsibility |
|---|---|
| `.claude/skills/rendering-minecraft-structures/**`, `.claude/launch.json`, `build_scripts/render_textured.py` | rendering tooling, checked out from `54d9939` (C-2) |
| `build_scripts/water/water_nbt.py` (+ `test_water_nbt.py`) | NBT writer/reader, geometry helpers, fence connections, melt / light / absence checks (P-12) |
| `build_scripts/water/gametest_arena.py` | the 24x12x24 empty GameTest template |
| `build_scripts/water/generate_water_world_textures.py`, `generate_water_world_assets.py` | every Plan C texture; every blockstate, model and block loot table |
| `build_scripts/water/generate_water_loot.py` | the six chest loot tables |
| `build_scripts/water/canal_lock.py`, `agna_qela.py`, `agna_qela_palace.py`, `agna_qela_school.py`, `spirit_oasis.py` | Agna Qel'a: lock, city core + composition, palace + armory, school + healing hut, oasis |
| `build_scripts/water/southern_village.py`, `foggy_swamp_village.py`, `banyan_grove_tree.py`, `fire_nation_prison.py` | the other four structures |
| `build_scripts/water/generate_water_worldgen.py` | structure / structure_set / template_pool / biome-tag JSON |
| `core/water/WaterScrollForm`, `PostureRhythm` | the scroll's 22 figures; the drill's beat engine (pure) |
| `core/water/ChiPathRoute` | the mannequin route rules (pure) |
| `core/water/SpiritOasisRules` | offering, blessing, rite verdict (pure) |
| `core/water/CanalLockGeometry`, `CanalLockCycle` | lock chamber cells and cycle (pure) |
| `core/water/WaterScrollCatalog` | scroll roots → tiers (pure) |
| `core/water/SwampElderRules` | plantbending sale verdict (pure) |
| `block/water/WaterFacingBlock`, `TotemPoleBlock`, `MoonGateArcBlock` | decorative family |
| `block/water/TrainingTargetBlock`, `MastersLecternBlock` | Pakku's school |
| `block/water/ChiPathNodeBlock`, `ChiPathMannequinBlock` | healing huts |
| `block/water/MoonGateThresholdBlock` | the oasis offering stone |
| `block/water/WaterBendingTarget`, `CanalLockStoneBlock` | the contract seam and the lock |
| `block/water/SwampElderSeatBlock` | the banyan elder |
| `worldgen/water/WaterTrials`, `AwakeningDrill`, `HealingHutTrial`, `SpiritOasisRite` | trial state machines + chat |
| `entity/water/SpiritKoi`, `WaterWorldEntityEvents` | Tui and La |
| `client/water/SpiritKoiRenderer`, `WaterWorldClientSetup` | koi rendering (C-19) |
| `item/water/WaterScrollItem` | scrolls and Hama's scroll |
| `loot/water/BloodbendingEnabledCondition`, `registry/WaterLootConditions` | the P-7 loot gate |
| `gametest/water/*GameTests`, `WaterWorldTestSupport` | in-game verification |
| `src/test/java/com/avatarbending/core/water/*Test` | unit tests for the pure classes |

---

### Task 1: Pre-flight, structure tooling, the water NBT writer and the GameTest harness

Everything later rests on three things: the names Plans A and B actually produced, a structure
pipeline whose output a reviewer can see, and a GameTest volume big enough for the lock chamber.

**Files:**
- Create (checked out from `54d9939`): `.claude/skills/rendering-minecraft-structures/**`, `.claude/launch.json`, `build_scripts/render_textured.py`
- Modify: `.gitignore` (the same four lines `54d9939` adds)
- Create: `build_scripts/water/water_nbt.py`, `build_scripts/water/test_water_nbt.py`, `build_scripts/water/gametest_arena.py`
- Create (generated): `src/main/resources/data/avatarbending/structures/water/pieces/arena.nbt`
- Modify: `build.gradle` (one line in `gameTestOnlyPatterns`)
- Create: `src/main/java/com/avatarbending/gametest/water/WaterWorldTestSupport.java`
- Create: `src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java`

**Interfaces:**
- Consumes: Plan A's `WaterProfile` / `WaterProfiles` (see the table above); `BenderData.of(Player)`; the 1E commit `54d9939`.
- Produces:
  - Python `water_nbt`: `ROOT`, `STRUCTURES`, `PIECES`; `write_nbt(path, root)`, `build_template(blocks, size, entities=None)`, `save(path, blocks, size, entities=None)`, `read_template(path)`, `census(blocks)`; `noise`, `tex`, `put`, `fill`, `fill_tex`, `hollow`, `stair`, `slab`, `facing`, `bone`, `leaves`, `log`, `light`, `water`, `chest`, `lantern`, `blit`, `shift_entities`; `auto_connect(b)`; `assert_no_melting(b, label)`, `assert_absent(b, label, substrings)`, `assert_at_least(b, label, block, n)`, `light_map(b, size)`, `assert_surfaces_lit(b, size, x0, z0, x1, z1, label, minimum=11, water_only=False)`, `print_census(b, label)`; `entity(x, y, z, nbt)`, `item_frame(x, y, z, direction, item_id, tag=None)`, `armor_stand(x, y, z, yaw, armor)`, `dyed(item_id, color)`.
  - GameTest template `avatarbending:water/pieces/arena` (24 x 12 x 24, empty).
  - `WaterWorldTestSupport.ARENA` (`"water/pieces/arena"`), `player(GameTestHelper)`, `state(ServerPlayer)`, `waterBender(GameTestHelper, MasteryTier, String... learnedIds)`, `markBloodbender(ServerPlayer)`, `floor(GameTestHelper, int, int, Block)`, `findAll(GameTestHelper, Predicate<BlockState>)`, `findOne(GameTestHelper, Predicate<BlockState>, String)`.
  - `WaterStructureTemplateGameTests.template(helper, path, x, y, z)`, `count(StructureTemplate, Block)`, `snowyPlains(helper)` — later tasks append test methods to this class.

- [ ] **Step 1: Reconcile the names Plans A and B produced**

Run from the worktree root:

```bash
cd /home/user/avatar-bending-arts
grep -n "isBloodbender\|setBloodbender\|EclipseStrippedUntilDay\|OasisBlessingUntil\|hasOasisBlessing\|isStripped" src/main/java/com/avatarbending/core/water/WaterProfile.java
grep -n "public static .* get(\|public static void save(" src/main/java/com/avatarbending/core/water/WaterProfiles.java
grep -n "public static .*inputsFor\|oasisBlessing\|eclipseStripped" src/main/java/com/avatarbending/core/water/WaterChiSampler.java src/main/java/com/avatarbending/core/water/WaterChiConditions.java
grep -n "isFullMoonNight\|nextFullMoonDay" src/main/java/com/avatarbending/core/water/LunarCalendar.java src/main/java/com/avatarbending/core/water/LunarEclipseSchedule.java
grep -n "BLOODBENDING_ENABLED\|bloodbendingEnabled" src/main/java/com/avatarbending/config/WaterConfig.java
grep -n "register(\"" src/main/java/com/avatarbending/registry/WaterItems.java src/main/java/com/avatarbending/registry/WaterBlocks.java src/main/java/com/avatarbending/registry/WaterEntities.java
grep -n "ICE_DODGING_START\|ICE_DODGING_FINISH\|SPIRIT_OASIS_SPRING" src/main/java/com/avatarbending/registry/WaterBlocks.java
grep -n "\"Carver\"\|\"Motif\"\|\"Heirloom\"" -r src/main/java/com/avatarbending/item
grep -n "water.release\|water.healing\|water.full_moon" src/main/java/com/avatarbending/registry/WaterSounds.java
```

Expected: every name in the "Names this plan consumes" table is present exactly as written, and
the `register("...")` lists contain every Plan B id in that table. If any differs, substitute the
real name everywhere it appears in this plan's code (Java, `generate_water_loot.py`, the structure
scripts) before using it, and write one line per substitution in
`docs/superpowers/sdd/water-world/progress.md` (`Ruling: C-name <old> -> <new> — Plan A/B produced it —
none`). Do not rename anything in Plan A's or Plan B's files.

- [ ] **Step 2: Check out the rendering tooling from Plan 1E's Task 1 commit (ruling C-2)**

```bash
cd /home/user/avatar-bending-arts
git cat-file -t 54d9939                      # expect: commit (worktrees share one repository)
git checkout 54d9939 -- .claude/skills/rendering-minecraft-structures .claude/launch.json build_scripts/render_textured.py
git diff 5727180 54d9939 -- .gitignore | git apply
git diff --stat
```

Expected: the skill (`SKILL.md`, `render_structure.py`, `block_census.py`, `textured/export_assets.py`,
`textured/serve.py`, `textured/viewer.html`, `textured/vendor/*`), `.claude/launch.json` and
`build_scripts/render_textured.py` are staged; `.gitignore` gains the four lines ignoring
`.claude/skills/rendering-minecraft-structures/textured/build/` and `__pycache__/`. If
`git apply` reports a context mismatch (Plan A or B edited `.gitignore`), append those four lines
by hand at the end of the file, byte-for-byte as `git show 54d9939 -- .gitignore` prints them.
Read `.claude/skills/rendering-minecraft-structures/SKILL.md` in full now — its rules bind every
structure task.

- [ ] **Step 3: Write the NBT library**

Create `build_scripts/water/water_nbt.py`:

```python
"""NBT authoring library for the Water Tribes structures (Phase 2, Plan C).

Ruling P-12: water structure tooling lives under build_scripts/water/ with its own writer so it
cannot collide with Plan 1E's build_scripts/nbt_writer.py.

A build is a dict {(x, y, z): (block_id, props_or_None, block_entity_or_None)}. Only listed
cells are written; unlisted cells keep whatever the world had (terrain, or the swamp's own
water). Coordinates are template-local and must lie inside the declared size.

    python build_scripts/water/test_water_nbt.py     # self-test of this module
"""

import collections
import gzip
import io
import os
import struct

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
STRUCTURES = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending',
                          'structures', 'water')
PIECES = os.path.join(STRUCTURES, 'pieces')

DATA_VERSION = 3465  # Minecraft 1.20.1

TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT, TAG_LONG = 0, 1, 2, 3, 4
TAG_FLOAT, TAG_DOUBLE, TAG_STRING, TAG_LIST, TAG_COMPOUND = 5, 6, 8, 9, 10
TYPE_IDS = {'byte': TAG_BYTE, 'short': TAG_SHORT, 'int': TAG_INT, 'long': TAG_LONG,
            'float': TAG_FLOAT, 'double': TAG_DOUBLE, 'string': TAG_STRING,
            'list': TAG_LIST, 'compound': TAG_COMPOUND}


# --- writer ---------------------------------------------------------------------------------

def _payload(out, value):
    kind = value[0]
    if kind == 'byte':
        out.write(struct.pack('>b', value[1]))
    elif kind == 'short':
        out.write(struct.pack('>h', value[1]))
    elif kind == 'int':
        out.write(struct.pack('>i', value[1]))
    elif kind == 'long':
        out.write(struct.pack('>q', value[1]))
    elif kind == 'float':
        out.write(struct.pack('>f', value[1]))
    elif kind == 'double':
        out.write(struct.pack('>d', value[1]))
    elif kind == 'string':
        data = value[1].encode('utf-8')
        out.write(struct.pack('>H', len(data)))
        out.write(data)
    elif kind == 'list':
        elem, items = value[1], value[2]
        out.write(struct.pack('>b', TYPE_IDS[elem] if items else TAG_END))
        out.write(struct.pack('>i', len(items)))
        for item in items:
            _payload(out, item)
    elif kind == 'compound':
        for name, child in value[1].items():
            out.write(struct.pack('>b', TYPE_IDS[child[0]]))
            raw = name.encode('utf-8')
            out.write(struct.pack('>H', len(raw)))
            out.write(raw)
            _payload(out, child)
        out.write(struct.pack('>b', TAG_END))
    else:
        raise ValueError('unknown tag kind ' + kind)


def write_nbt(path, root):
    """Gzipped unnamed root compound; mtime=0 so unchanged builds do not dirty git."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    buf = io.BytesIO()
    buf.write(struct.pack('>b', TAG_COMPOUND))
    buf.write(struct.pack('>H', 0))
    _payload(buf, root)
    with open(path, 'wb') as raw:
        with gzip.GzipFile(filename='', mode='wb', fileobj=raw, mtime=0) as fh:
            fh.write(buf.getvalue())


def _wrap(v):
    """Block-entity / entity NBT convenience: plain str -> string tag, int -> int tag."""
    if isinstance(v, tuple):
        return v
    if isinstance(v, bool):
        return ('byte', 1 if v else 0)
    if isinstance(v, int):
        return ('int', v)
    if isinstance(v, float):
        return ('float', v)
    if isinstance(v, str):
        return ('string', v)
    raise TypeError(repr(v))


def build_template(blocks, size, entities=None):
    """blocks: {(x,y,z): (name, props, be)}; size: (sx, sy, sz), declared explicitly so the
    Java GameTests can assert it. Every coordinate must lie inside [0, size)."""
    sx, sy, sz = size
    for (x, y, z) in blocks:
        if not (0 <= x < sx and 0 <= y < sy and 0 <= z < sz):
            raise ValueError('block %s outside declared size %s' % ((x, y, z), size))
    palette, index, tags = [], {}, []
    for pos in sorted(blocks, key=lambda p: (p[1], p[2], p[0])):
        name, props, be = blocks[pos]
        key = (name, tuple(sorted((props or {}).items())))
        if key not in index:
            index[key] = len(palette)
            entry = {'Name': ('string', name)}
            if props:
                entry['Properties'] = ('compound', {k: ('string', str(v)) for k, v in props.items()})
            palette.append(('compound', entry))
        tag = {'pos': ('list', 'int', [('int', c) for c in pos]), 'state': ('int', index[key])}
        if be:
            tag['nbt'] = ('compound', {k: _wrap(v) for k, v in be.items()})
        tags.append(('compound', tag))
    return ('compound', {
        'DataVersion': ('int', DATA_VERSION),
        'size': ('list', 'int', [('int', c) for c in size]),
        'palette': ('list', 'compound', palette),
        'blocks': ('list', 'compound', tags),
        'entities': ('list', 'compound', [('compound', e) for e in (entities or [])]),
    })


def save(path, blocks, size, entities=None):
    write_nbt(path, build_template(blocks, size, entities))
    print('wrote %s  size=%s  cells=%d  entities=%d' % (os.path.relpath(path, ROOT), size,
                                                        len(blocks), len(entities or [])))


# --- reader (for self-tests and census) -----------------------------------------------------

class _R:
    def __init__(self, b):
        self.b, self.i = b, 0

    def take(self, fmt):
        v = struct.unpack_from(fmt, self.b, self.i)[0]
        self.i += struct.calcsize(fmt)
        return v

    def s(self):
        n = self.take('>H')
        v = self.b[self.i:self.i + n].decode('utf-8')
        self.i += n
        return v

    def payload(self, t):
        if t == TAG_BYTE: return self.take('>b')
        if t == TAG_SHORT: return self.take('>h')
        if t == TAG_INT: return self.take('>i')
        if t == TAG_LONG: return self.take('>q')
        if t == TAG_FLOAT: return self.take('>f')
        if t == TAG_DOUBLE: return self.take('>d')
        if t == TAG_STRING: return self.s()
        if t == TAG_LIST:
            et = self.take('>b')
            n = self.take('>i')
            return [self.payload(et) for _ in range(n)]
        if t == TAG_COMPOUND:
            out = {}
            while True:
                ct = self.take('>b')
                if ct == TAG_END:
                    return out
                name = self.s()
                out[name] = self.payload(ct)
        raise ValueError('tag %d' % t)


def read_template(path):
    raw = gzip.open(path, 'rb').read()
    r = _R(raw)
    assert r.take('>b') == TAG_COMPOUND
    r.s()
    return r.payload(TAG_COMPOUND)


def census(blocks):
    return collections.Counter(v[0] for v in blocks.values())


# --- geometry helpers -----------------------------------------------------------------------

def noise(x, y, z, salt=0):
    """Deterministic 0..1 hash. No RNG anywhere: a re-run must write identical bytes."""
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def tex(palette, x, y, z, salt=0):
    total = sum(w for _, w in palette)
    roll = noise(x, y, z, salt) * total
    for block, weight in palette:
        roll -= weight
        if roll < 0:
            return block
    return palette[-1][0]


def put(b, pos, name, props=None, be=None):
    b[tuple(pos)] = (name, props, be)


def fill(b, x0, y0, z0, x1, y1, z1, name, props=None):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = (name, props, None)


def fill_tex(b, x0, y0, z0, x1, y1, z1, palette, salt=0):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = (tex(palette, x, y, z, salt), None, None)


def hollow(b, x0, y0, z0, x1, y1, z1):
    """Explicit air inside a room, so terrain the beard left behind is cleared."""
    fill(b, x0, y0, z0, x1, y1, z1, 'minecraft:air')


def stair(b, pos, name, facing, half='bottom', shape='straight'):
    b[tuple(pos)] = (name, {'facing': facing, 'half': half, 'shape': shape,
                            'waterlogged': 'false'}, None)


def slab(b, pos, name, kind='bottom'):
    b[tuple(pos)] = (name, {'type': kind, 'waterlogged': 'false'}, None)


def facing(b, pos, name, direction, extra=None):
    props = {'facing': direction}
    props.update(extra or {})
    b[tuple(pos)] = (name, props, None)


def bone(b, pos, axis='y'):
    b[tuple(pos)] = ('minecraft:bone_block', {'axis': axis}, None)


def leaves(b, pos, name):
    """Structure leaves must be persistent or they decay with no log within six blocks."""
    b[tuple(pos)] = (name, {'persistent': 'true', 'distance': '7', 'waterlogged': 'false'}, None)


def log(b, pos, name, axis='y'):
    b[tuple(pos)] = (name, {'axis': axis}, None)


def light(b, pos, level=15):
    b[tuple(pos)] = ('minecraft:light', {'level': str(level), 'waterlogged': 'false'}, None)


def water(b, pos):
    b[tuple(pos)] = ('minecraft:water', {'level': '0'}, None)


def chest(b, pos, direction, loot):
    b[tuple(pos)] = ('minecraft:chest', {'facing': direction, 'type': 'single',
                                         'waterlogged': 'false'},
                     {'id': 'minecraft:chest', 'LootTable': loot})


def lantern(b, pos, hanging=False, soul=False):
    name = 'minecraft:soul_lantern' if soul else 'minecraft:lantern'
    b[tuple(pos)] = (name, {'hanging': 'true' if hanging else 'false', 'waterlogged': 'false'}, None)


def blit(dst, src, dx, dy, dz):
    """Copy a sub-build into a larger one at an offset (used to compose the city from pieces)."""
    for (x, y, z), v in src.items():
        dst[(x + dx, y + dy, z + dz)] = v


def shift_entities(entities, dx, dy, dz):
    """Entities of a blitted piece, moved by the same offset (pos, blockPos and Tile*)."""
    out = []
    for e in entities:
        pos = [('double', v[1] + d) for v, d in zip(e['pos'][2], (dx, dy, dz))]
        bpos = [('int', v[1] + d) for v, d in zip(e['blockPos'][2], (dx, dy, dz))]
        nbt = dict(e['nbt'][1])
        for key, d in (('TileX', dx), ('TileY', dy), ('TileZ', dz)):
            if key in nbt:
                nbt[key] = ('int', nbt[key][1] + d)
        out.append({'pos': ('list', 'double', pos), 'blockPos': ('list', 'int', bpos),
                    'nbt': ('compound', nbt)})
    return out


# --- connection-state pass -------------------------------------------------------------------
# Structure placement writes states exactly as stored: a fence with no north/south/east/west
# set renders as a lone post. This pass computes the connections from the neighbours.

_CONNECTORS = ('_fence', 'iron_bars', '_pane')
_SOLID_HINTS = ('planks', '_log', '_wood', 'stone', 'bricks', 'packed_ice', 'blue_ice',
                'concrete', 'wool', 'terracotta', 'mud', 'snow_block', 'bone_block', 'blackstone',
                'quartz', 'deepslate', 'sandstone', 'obsidian', 'basalt')


def _connectable(name):
    return any(t in name for t in _CONNECTORS) and 'gate' not in name


def _solid(name):
    return any(t in name for t in _SOLID_HINTS) and not any(
        t in name for t in ('_slab', '_stairs', '_wall', '_fence', 'button', 'carpet'))


def auto_connect(b):
    sides = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0)}
    for pos, (name, props, be) in list(b.items()):
        if not _connectable(name):
            continue
        new = dict(props or {})
        family = 'fence' if '_fence' in name else name
        for side, (dx, dy, dz) in sides.items():
            n = b.get((pos[0] + dx, pos[1] + dy, pos[2] + dz))
            ok = False
            if n:
                nn = n[0]
                ok = (family == 'fence' and ('_fence' in nn)) or nn == name or _solid(nn)
            new[side] = 'true' if ok else 'false'
        new.setdefault('waterlogged', 'false')
        b[pos] = (name, new, be)


# --- safety checks ---------------------------------------------------------------------------
# Vanilla ice and snow layers melt when the block light at them exceeds 11 (IceBlock /
# SnowLayerBlock randomTick). Every emitter at Manhattan distance d contributes at most L - d,
# so the check demands L - d <= 10 (one level of margin) for every ice/snow-layer cell.

EMITTERS = {'minecraft:lantern': 15, 'minecraft:sea_lantern': 15, 'minecraft:glowstone': 15,
            'minecraft:shroomlight': 15, 'minecraft:campfire': 15, 'minecraft:torch': 14,
            'minecraft:wall_torch': 14, 'minecraft:jack_o_lantern': 15,
            'minecraft:soul_lantern': 10, 'minecraft:soul_campfire': 10,
            'avatarbending:chi_path_node': 10, 'avatarbending:training_target': 7}
MELTABLE = ('minecraft:ice', 'minecraft:snow')


def _emission(name, props):
    if name == 'minecraft:light':
        return int((props or {}).get('level', '15'))
    if name == 'minecraft:campfire' and (props or {}).get('lit') == 'false':
        return 0
    return EMITTERS.get(name, 0)


def assert_no_melting(b, label):
    emitters = [(p, _emission(v[0], v[1])) for p, v in b.items() if _emission(v[0], v[1]) > 0]
    bad = []
    for p, v in b.items():
        if v[0] not in MELTABLE:
            continue
        for e, level in emitters:
            d = abs(p[0] - e[0]) + abs(p[1] - e[1]) + abs(p[2] - e[2])
            if level - d > 10:
                bad.append((p, v[0], e, level))
                break
    if bad:
        raise AssertionError('%s: %d ice/snow cells would melt, e.g. %s' % (label, len(bad), bad[:5]))


def assert_absent(b, label, substrings):
    found = sorted({v[0] for v in b.values() if any(s in v[0] for s in substrings)})
    if found:
        raise AssertionError('%s must contain none of %s, found %s' % (label, substrings, found))


def assert_at_least(b, label, block, n):
    count = sum(1 for v in b.values() if v[0] == block)
    if count < n:
        raise AssertionError('%s: expected >= %d %s, found %d' % (label, n, block, count))


def print_census(b, label, top=25):
    c = census(b)
    total = sum(c.values())
    print('census %s: %d cells, %d distinct' % (label, total, len(c)))
    for name, n in c.most_common(top):
        print('  %7d %6.2f%%  %s' % (n, 100.0 * n / total, name))


# --- entities --------------------------------------------------------------------------------

def entity(x, y, z, nbt, block_pos=None):
    """A template entity at block-centre (x+0.5, y, z+0.5); nbt values go through _wrap."""
    bx, by, bz = block_pos or (int(x), int(y), int(z))
    return {
        'pos': ('list', 'double', [('double', float(x)), ('double', float(y)), ('double', float(z))]),
        'blockPos': ('list', 'int', [('int', bx), ('int', by), ('int', bz)]),
        'nbt': ('compound', {k: _wrap(v) for k, v in nbt.items()}),
    }


FRAME_FACING = {'down': 0, 'up': 1, 'north': 2, 'south': 3, 'west': 4, 'east': 5}


def item_frame(x, y, z, direction, item_id, tag=None):
    """An item frame hanging in cell (x,y,z), its back against the neighbour opposite `direction`."""
    item = {'id': ('string', item_id), 'Count': ('byte', 1)}
    if tag:
        item['tag'] = tag
    return entity(x + 0.5, y + 0.5, z + 0.5, {
        'id': 'minecraft:item_frame', 'Facing': ('byte', FRAME_FACING[direction]),
        'TileX': x, 'TileY': y, 'TileZ': z, 'Item': ('compound', item), 'Fixed': True,
    }, (x, y, z))


def armor_stand(x, y, z, yaw, armor):
    """armor: [feet, legs, chest, head] item compounds or None."""
    items = []
    for it in armor:
        items.append(('compound', it if it else {}))
    return entity(x + 0.5, y, z + 0.5, {
        'id': 'minecraft:armor_stand', 'ArmorItems': ('list', 'compound', items),
        'Rotation': ('list', 'float', [('float', float(yaw)), ('float', 0.0)]),
        'ShowArms': True, 'Invulnerable': False,
    }, (x, y, z))


def dyed(item_id, color):
    return {'id': ('string', item_id), 'Count': ('byte', 1),
            'tag': ('compound', {'display': ('compound', {'color': ('int', color)})})}


# --- block-light estimate --------------------------------------------------------------------
# Vanilla water freezes and snow settles only where block light < 10 (Biome.shouldFreeze /
# shouldSnow, verified in the 1.20.1 jar). The Spirit Oasis and the canals must never freeze,
# so their scripts light them and this estimate proves it before the GameTest does it for real.

def _opaque(name):
    return _solid(name) or name.endswith(('grass_block', 'dirt', 'podzol', 'moss_block', 'clay',
                                          '_log', '_wood', 'sand', 'gravel', '_slab', '_stairs'))


def light_map(b, size):
    import heapq
    sx, sy, sz = size
    best = {}
    heap = []
    for p, v in b.items():
        level = _emission(v[0], v[1])
        if level > 0:
            best[p] = level
            heapq.heappush(heap, (-level, p))
    while heap:
        neg, p = heapq.heappop(heap)
        level = -neg
        if best.get(p, 0) > level:
            continue
        for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            q = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
            if not (0 <= q[0] < sx and 0 <= q[1] < sy and 0 <= q[2] < sz):
                continue
            v = b.get(q)
            name = v[0] if v else 'minecraft:air'
            if _opaque(name):
                continue
            nl = level - 1   # water and leaves have light opacity 1: still one level per step

            if nl > best.get(q, 0):
                best[q] = nl
                heapq.heappush(heap, (-nl, q))
    return best


def assert_surfaces_lit(b, size, x0, z0, x1, z1, label, minimum=11, water_only=False):
    """Every column's top cell (water) or the air above it (anything else) must be lit to
    `minimum` -- one above vanilla's threshold of 10, as margin for the estimate."""
    lit = light_map(b, size)
    tops = {}
    for (px, y, pz), v in b.items():
        if x0 <= px <= x1 and z0 <= pz <= z1 and v[0] not in ('minecraft:air', 'minecraft:light'):
            if y > tops.get((px, pz), -1):
                tops[(px, pz)] = y
    dark = []
    for (x, z), top in sorted(tops.items()):
        name = b[(x, top, z)][0]
        if water_only and name != 'minecraft:water':
            continue
        probe = (x, top, z) if name == 'minecraft:water' else (x, top + 1, z)
        if lit.get(probe, 0) < minimum:
            dark.append((probe, name, lit.get(probe, 0)))
    if dark:
        raise AssertionError('%s: %d surfaces below block light %d, e.g. %s'
                             % (label, len(dark), minimum, dark[:6]))
```

- [ ] **Step 4: Write its self-test, run it, and prove it can fail**

Create `build_scripts/water/test_water_nbt.py`:

```python
"""Self-test for water_nbt.py: round trip, size guard, connection pass, melt and absence checks.

    python build_scripts/water/test_water_nbt.py
"""
import os
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W


def expect_raises(fn, label):
    try:
        fn()
    except (AssertionError, ValueError):
        return
    raise SystemExit('FAIL: %s did not raise' % label)


def main():
    b = {}
    W.fill(b, 0, 0, 0, 3, 0, 3, 'minecraft:packed_ice')
    W.put(b, (1, 1, 1), 'minecraft:oak_fence')
    W.put(b, (2, 1, 1), 'minecraft:oak_fence')
    W.chest(b, (0, 1, 0), 'south', 'avatarbending:chests/water/agna_qela_novice')
    W.auto_connect(b)
    assert b[(1, 1, 1)][1]['east'] == 'true', b[(1, 1, 1)]
    assert b[(1, 1, 1)][1]['west'] == 'false', b[(1, 1, 1)]

    path = os.path.join(tempfile.mkdtemp(), 't.nbt')
    W.write_nbt(path, W.build_template(b, (4, 3, 4), [W.item_frame(3, 1, 3, 'north', 'minecraft:bone')]))
    root = W.read_template(path)
    assert root['size'] == [4, 3, 4], root['size']
    assert root['DataVersion'] == 3465
    names = {p['Name'] for p in root['palette']}
    assert 'minecraft:chest' in names and 'minecraft:oak_fence' in names, names
    chests = [x for x in root['blocks'] if 'nbt' in x]
    assert chests[0]['nbt']['LootTable'] == 'avatarbending:chests/water/agna_qela_novice'
    assert root['entities'][0]['nbt']['id'] == 'minecraft:item_frame'

    expect_raises(lambda: W.build_template({(4, 0, 0): ('minecraft:stone', None, None)}, (4, 1, 1)),
                  'out-of-size block')

    melt = {}
    W.put(melt, (0, 0, 0), 'minecraft:ice')
    W.lantern(melt, (2, 0, 0))
    expect_raises(lambda: W.assert_no_melting(melt, 'melt'), 'lantern two blocks from ice')
    safe = {}
    W.put(safe, (0, 0, 0), 'minecraft:ice')
    W.lantern(safe, (2, 0, 0), soul=True)
    W.assert_no_melting(safe, 'soul lantern next to ice')
    expect_raises(lambda: W.assert_absent(melt, 'swamp', ('ice',)), 'ice in a no-ice build')
    assert W.noise(1, 2, 3, 4) == W.noise(1, 2, 3, 4)
    print('water_nbt self-test OK')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/test_water_nbt.py`
Expected: `water_nbt self-test OK`.

Break it: in `water_nbt.py` `assert_no_melting`, change `if level - d > 10:` to `if level - d > 99:`.
Run again. Expected: `FAIL: lantern two blocks from ice did not raise` (exit code 1). Restore
the line and re-run: `water_nbt self-test OK`.

- [ ] **Step 5: Write the GameTest arena generator and run it**

Create `build_scripts/water/gametest_arena.py`:

```python
"""Writes structures/water/pieces/arena.nbt: an empty 24x12x24 GameTest volume.

The shared empty.nbt (16x6x12) is too low for the canal-lock chamber and too small for the
awakening courtyard, so the water GameTests reserve this larger block-free box instead. The
GameTest framework clears the whole volume before each test.

    python build_scripts/water/gametest_arena.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

SIZE = (24, 12, 24)


def main():
    W.save(os.path.join(W.PIECES, 'arena.nbt'), {}, SIZE)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/gametest_arena.py`
Expected: `wrote src\main\resources\data\avatarbending\structures\water\pieces\arena.nbt  size=(24, 12, 24)  cells=0  entities=0`.

- [ ] **Step 6: Keep the test-only piece templates out of the shipped jar**

In `build.gradle`, append one entry to the existing `gameTestOnlyPatterns` list so it reads:

```groovy
def gameTestOnlyPatterns = [
        'com/avatarbending/gametest/**',
        'com/avatarbending/verification/**',
        'data/avatarbending/structures/empty.nbt',
        'data/avatarbending/structures/water/pieces/**',
]
```

(`runGameTestServer` runs from `build/` output, so the GameTests still see the pieces.)

- [ ] **Step 7: Write the shared GameTest support**

Create `src/main/java/com/avatarbending/gametest/water/WaterWorldTestSupport.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Shared helpers for Plan C's GameTests. The player is built exactly as
 * {@code verification/ScrollAndEquipGameTests#newNetworkedServerPlayer} does -- a real ServerPlayer
 * with a channel-less Connection, never placed through PlayerList -- so chat messages and
 * BenderCapability.sync queue harmlessly instead of NPEing (see that class's Javadoc).
 */
public final class WaterWorldTestSupport {

    /** The water GameTests' empty volume: structures/water/pieces/arena.nbt, 24 x 12 x 24. */
    public static final String ARENA = "water/pieces/arena";

    private WaterWorldTestSupport() {}

    /** A player standing in the test's own volume, so anything that scans around it scans the test. */
    public static ServerPlayer player(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-water-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0f, 0f);
        return player;
    }

    public static BenderState state(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData missing on the test player"))
                .state();
    }

    /** A water bender at {@code tier} who already knows each of {@code learned} (namespaced ids). */
    public static ServerPlayer waterBender(GameTestHelper helper, MasteryTier tier, String... learned) {
        ServerPlayer player = player(helper);
        BenderState state = state(player);
        state.forceElement(Element.WATER);
        state.setTier(tier);
        for (String id : learned) state.learn(id, Element.WATER, MasteryTier.NOVICE);
        return player;
    }

    public static void markBloodbender(ServerPlayer player) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setBloodbender(true);
        WaterProfiles.save(player, profile);
    }

    public static void floor(GameTestHelper helper, int width, int depth, Block block) {
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) helper.setBlock(x, 0, z, block);
        }
    }

    /** Every relative position in the test's structure whose block matches (immutable copies). */
    public static List<BlockPos> findAll(GameTestHelper helper, Predicate<BlockState> match) {
        List<BlockPos> found = new ArrayList<>();
        helper.forEveryBlockInStructure(pos -> {
            if (match.test(helper.getBlockState(pos))) found.add(pos.immutable());
        });
        return found;
    }

    public static BlockPos findOne(GameTestHelper helper, Predicate<BlockState> match, String what) {
        List<BlockPos> found = findAll(helper, match);
        if (found.size() != 1) {
            throw new IllegalStateException("expected exactly one " + what + " in the template, found " + found.size());
        }
        return found.get(0);
    }
}
```

- [ ] **Step 8: Write the template test class with its first test**

Create `src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

/**
 * Plan C structure checks: every water template loads at the size its build script declares,
 * and the mechanism pieces work when placed from their real templates -- which is what proves
 * the Python builds and the Java blocks agree (geometry, properties, lighting).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterStructureTemplateGameTests {

    private WaterStructureTemplateGameTests() {}

    // ------------------------------------------------------------------ shared

    static StructureTemplate template(GameTestHelper helper, String path, int x, int y, int z) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, path);
        Optional<StructureTemplate> template = helper.getLevel().getStructureManager().get(id);
        helper.assertTrue(template.isPresent(), "template " + id + " must load from data/avatarbending/structures/");
        Vec3i size = template.get().getSize();
        helper.assertTrue(size.getX() == x && size.getY() == y && size.getZ() == z,
                id + " must be " + x + "x" + y + "x" + z + " as its build script declares, got " + size);
        return template.get();
    }

    static int count(StructureTemplate template, Block block) {
        return template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block).size();
    }

    /** The snowy-plains biome's own freeze/snow rules, applied at a real position in the test. */
    static Biome snowyPlains(GameTestHelper helper) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(Biomes.SNOWY_PLAINS).value();
    }

    // ------------------------------------------------------------------ Task 1

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void waterArenaTemplateLoads(GameTestHelper helper) {
        template(helper, "water/pieces/arena", 24, 12, 24);
        helper.succeed();
    }
}
```

- [ ] **Step 9: Run the GameTests and prove the size check can fail**

Run: `./gradlew runGameTestServer --console=plain`
Expected: the log ends with `All <N> required tests passed :)` and the test list includes
`waterarenatemplateloads`.

Break it: change `template(helper, "water/pieces/arena", 24, 12, 24);` to `..., 25, 12, 24);`.
Run again. Expected: `1 required tests failed :(` naming `waterarenatemplateloads` with
"must be 25x12x24 as its build script declares". Restore and re-run to green.

- [ ] **Step 10: Prove the headless textured renderer works in this worktree**

```bash
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending \
  src/main/resources/data/avatarbending/structures/water/pieces/arena.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py arena.nbt --out build/shots/water --suffix _smoke
```

Expected: `arena.nbt -> build/shots/water/arena_smoke.png  (ok)` (an empty frame: the arena
has no blocks — this only proves Playwright, Chrome and `serve.py` work here). Delete the PNG.
If Chrome is not found, install nothing: report it (the renders are a hard gate for Tasks 8-15).

- [ ] **Step 11: Commit**

```bash
git add .claude/skills/rendering-minecraft-structures .claude/launch.json build_scripts/render_textured.py .gitignore \
  build_scripts/water/water_nbt.py build_scripts/water/test_water_nbt.py build_scripts/water/gametest_arena.py \
  src/main/resources/data/avatarbending/structures/water/pieces/arena.nbt build.gradle \
  src/main/java/com/avatarbending/gametest/water/WaterWorldTestSupport.java \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java
git commit -m "chore(water-world): structure tooling, water NBT writer and GameTest arena

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 2: The Water Tribe block family — carved ice, totem poles, the moon gate arc, and every Plan C asset

Spec section 3: "custom carved-ice blocks (a small family of directional models), one per
building facade"; "totem poles of animal spirits (custom carved spruce/bone column blocks)";
"Custom moon gate (a circular aperture block set)". This task also generates the textures,
blockstates and models of **every** Plan C block and item (one table, so no block's JSON can
drift from its neighbours'); the mechanism blocks that use them are registered in Tasks 3-6 and 14.

**Files:**
- Create: `src/main/java/com/avatarbending/block/water/WaterFacingBlock.java`
- Create: `src/main/java/com/avatarbending/block/water/TotemPoleBlock.java`
- Create: `src/main/java/com/avatarbending/block/water/MoonGateArcBlock.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterBlocks.java` (append)
- Modify: `src/main/java/com/avatarbending/registry/WaterItems.java` (append)
- Create: `build_scripts/water/generate_water_world_textures.py`, `build_scripts/water/generate_water_world_assets.py`
- Create (generated): `src/main/resources/assets/avatarbending/textures/{block,item,entity}/...` (41 PNGs), `assets/avatarbending/blockstates/*.json`, `assets/avatarbending/models/{block,item}/*.json`, `data/avatarbending/loot_tables/blocks/{carved_ice_wave,carved_ice_moon,carved_ice_ancestor,totem_pole,moon_gate_arc}.json`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append)
- Test: `src/main/java/com/avatarbending/gametest/water/WaterDecorGameTests.java`

**Interfaces:**
- Consumes: `WaterBlocks.BLOCKS`, `WaterItems.ITEMS` (Plan A).
- Produces:
  - `block/water/WaterFacingBlock extends HorizontalDirectionalBlock` — `FACING`, placement faces the placer.
  - `TotemPoleBlock` with `SECTION` (`EnumProperty<TotemPoleBlock.Section>`: `base`, `middle`, `top`).
  - `MoonGateArcBlock` with `CORNER` (`EnumProperty<MoonGateArcBlock.Corner>`: `upper_left`, `upper_right`, `lower_left`, `lower_right`).
  - `WaterBlocks.CARVED_ICE_WAVE`, `CARVED_ICE_MOON`, `CARVED_ICE_ANCESTOR`, `TOTEM_POLE`, `MOON_GATE_ARC` (`RegistryObject<Block>`); `WaterBlocks.fixture(MapColor, SoundType)` → `BlockBehaviour.Properties` (ruling C-9).
  - `WaterItems.worldBlockItem(String, RegistryObject<Block>)` (private) and the five block items.
  - Block ids used by the structure scripts: `avatarbending:carved_ice_{wave,moon,ancestor}[facing]`, `avatarbending:totem_pole[facing,section]`, `avatarbending:moon_gate_arc[facing,corner]`.
  - Assets (models/blockstates/textures) for `training_target`, `masters_lectern`, `chi_path_mannequin`, `chi_path_node`, `moon_gate_threshold`, `canal_lock_stone`, `canal_lock_gate`, `swamp_elder_seat`, the 12 `scroll_<root>` items, `hama_scroll`, and `textures/entity/water_spirit_koi_{tui,la}.png`.

- [ ] **Step 1: Write the failing GameTest**

Create `src/main/java/com/avatarbending/gametest/water/WaterDecorGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * Plan C Task 2: the decorative block family is placeable and mines back into itself -- which
 * proves each block's loot table JSON exists and parses (a missing or broken table drops nothing).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterDecorGameTests {

    private WaterDecorGameTests() {}

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void waterDecorBlocksDropThemselves(GameTestHelper helper) {
        List<RegistryObject<Block>> decor = List.of(WaterBlocks.CARVED_ICE_WAVE, WaterBlocks.CARVED_ICE_MOON,
                WaterBlocks.CARVED_ICE_ANCESTOR, WaterBlocks.TOTEM_POLE, WaterBlocks.MOON_GATE_ARC);
        int x = 1;
        for (RegistryObject<Block> block : decor) {
            BlockPos rel = new BlockPos(x, 2, 2);
            helper.setBlock(rel, block.get());
            BlockState placed = helper.getBlockState(rel);
            helper.assertTrue(placed.is(block.get()), block.getId() + " must be placeable");
            List<ItemStack> drops = Block.getDrops(placed, helper.getLevel(), helper.absolutePos(rel), null);
            helper.assertTrue(drops.size() == 1 && drops.get(0).is(block.get().asItem()),
                    block.getId() + " must drop exactly itself, got " + drops);
            x += 2;
        }
        helper.succeed();
    }
}
```

Run: `./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol ... WaterBlocks.CARVED_ICE_WAVE`.

- [ ] **Step 2: Write the three block classes**

`src/main/java/com/avatarbending/block/water/WaterFacingBlock.java`:

```java
package com.avatarbending.block.water;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * A horizontally facing block whose carved face looks back at whoever placed it. The carved-ice
 * family uses it directly; the lectern, mannequin, elder seat and lock stone extend it.
 */
public class WaterFacingBlock extends HorizontalDirectionalBlock {

    public WaterFacingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
}
```

`src/main/java/com/avatarbending/block/water/TotemPoleBlock.java`:

```java
package com.avatarbending.block.water;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

/**
 * A carved spruce totem-pole section (water spec section 3: the palace's grand staircase is
 * "flanked by totem poles of animal spirits"). Base = wolf, middle = whale, top = owl. Stacking
 * a section on another totem makes it a middle; the structures place tops explicitly.
 */
public class TotemPoleBlock extends WaterFacingBlock {

    public enum Section implements StringRepresentable {
        BASE, MIDDLE, TOP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Section> SECTION = EnumProperty.create("section", Section.class);

    public TotemPoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SECTION, Section.BASE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SECTION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean onTotem = context.getLevel().getBlockState(context.getClickedPos().below()).is(this);
        return super.getStateForPlacement(context).setValue(SECTION, onTotem ? Section.MIDDLE : Section.BASE);
    }
}
```

`src/main/java/com/avatarbending/block/water/MoonGateArcBlock.java`:

```java
package com.avatarbending.block.water;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

/**
 * One rounded corner of a moon gate's circular aperture (water spec section 3: "Custom moon gate
 * (a circular aperture block set)"). Four corners round a square opening into a circle; the
 * block models are stair-stepped quarter circles (generate_water_world_assets.py ARC_BOXES).
 */
public class MoonGateArcBlock extends WaterFacingBlock {

    public enum Corner implements StringRepresentable {
        UPPER_LEFT, UPPER_RIGHT, LOWER_LEFT, LOWER_RIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Corner> CORNER = EnumProperty.create("corner", Corner.class);

    public MoonGateArcBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CORNER, Corner.UPPER_LEFT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CORNER);
    }
}
```

- [ ] **Step 3: Register them**

In `WaterBlocks.java` add these imports (skip any already present):

```java
import com.avatarbending.block.water.MoonGateArcBlock;
import com.avatarbending.block.water.TotemPoleBlock;
import com.avatarbending.block.water.WaterFacingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;
```

and append inside the class body, after Plan B's entries:

```java
    // ---- Plan C, Task 2: the decorative family (water spec section 3) ----
    private static BlockBehaviour.Properties carvedIce() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(0.5f).friction(0.98f)
                .sound(SoundType.GLASS);
    }

    /** Structure fixtures (ruling C-9): unbreakable, no drops, immovable -- a broken trial block
     *  would soft-lock its trial. Creative mode still removes them. */
    public static BlockBehaviour.Properties fixture(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3600000.0f).noLootTable()
                .pushReaction(PushReaction.BLOCK).sound(sound);
    }

    public static final RegistryObject<Block> CARVED_ICE_WAVE =
            BLOCKS.register("carved_ice_wave", () -> new WaterFacingBlock(carvedIce()));
    public static final RegistryObject<Block> CARVED_ICE_MOON =
            BLOCKS.register("carved_ice_moon", () -> new WaterFacingBlock(carvedIce()));
    public static final RegistryObject<Block> CARVED_ICE_ANCESTOR =
            BLOCKS.register("carved_ice_ancestor", () -> new WaterFacingBlock(carvedIce()));
    public static final RegistryObject<Block> TOTEM_POLE = BLOCKS.register("totem_pole",
            () -> new TotemPoleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f)
                    .sound(SoundType.WOOD)));
    public static final RegistryObject<Block> MOON_GATE_ARC = BLOCKS.register("moon_gate_arc",
            () -> new MoonGateArcBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5f)
                    .noOcclusion().sound(SoundType.STONE)));
```

In `WaterItems.java` add the imports (skip any already present):

```java
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;
```

and append inside the class body:

```java
    // ---- Plan C, Task 2: block items for Plan C's blocks (each later task adds its own) ----
    private static RegistryObject<Item> worldBlockItem(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static final RegistryObject<Item> CARVED_ICE_WAVE_ITEM = worldBlockItem("carved_ice_wave", WaterBlocks.CARVED_ICE_WAVE);
    public static final RegistryObject<Item> CARVED_ICE_MOON_ITEM = worldBlockItem("carved_ice_moon", WaterBlocks.CARVED_ICE_MOON);
    public static final RegistryObject<Item> CARVED_ICE_ANCESTOR_ITEM = worldBlockItem("carved_ice_ancestor", WaterBlocks.CARVED_ICE_ANCESTOR);
    public static final RegistryObject<Item> TOTEM_POLE_ITEM = worldBlockItem("totem_pole", WaterBlocks.TOTEM_POLE);
    public static final RegistryObject<Item> MOON_GATE_ARC_ITEM = worldBlockItem("moon_gate_arc", WaterBlocks.MOON_GATE_ARC);
```

(`WaterCreativeTab` lists every `WaterItems` entry automatically — nothing to add there.)

- [ ] **Step 4: Generate every Plan C texture**

Create `build_scripts/water/generate_water_world_textures.py`:

```python
"""Procedural textures for every Plan C block, item and entity (Pillow 10.4).

Canon notes (water spec section 3): carved ice honours family histories, elders and legends;
totem poles show animal spirits; chi-path mannequins carry glowing carved lines; the moon gate
is a circular aperture; Tui is white with a black forehead mark, La black with a white mark.

    python build_scripts/water/generate_water_world_textures.py
"""
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from water_nbt import ROOT, noise

ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures')
BLOCK = os.path.join(ASSETS, 'block')
ITEM = os.path.join(ASSETS, 'item')
ENTITY = os.path.join(ASSETS, 'entity')

ICE = (160, 196, 232, 255)
ICE_LIGHT = (206, 228, 250, 255)
ICE_DEEP = (96, 140, 200, 255)
SPRUCE = (104, 78, 48, 255)
SPRUCE_DARK = (72, 52, 30, 255)
BONE = (228, 222, 196, 255)
PAINT_RED = (170, 52, 40, 255)
PAINT_BLUE = (40, 84, 160, 255)
STONE = (206, 204, 196, 255)
STONE_DARK = (150, 148, 140, 255)
CHI_GLOW = (120, 230, 255, 255)
CHI_DIM = (70, 110, 140, 255)
MOSS = (84, 110, 50, 255)
ROOT_BROWN = (92, 66, 40, 255)
PARCHMENT = (226, 210, 170, 255)
ROD = (110, 80, 50, 255)
TIER_BAND = {'novice': (60, 110, 190, 255), 'adept': (90, 60, 170, 255),
             'hama': (120, 20, 30, 255)}

NOVICE = ['stream_the_water', 'water_bullet', 'water_whip', 'water_shield', 'ice_claws']
ADEPT = ['water_cloak', 'ice_spear', 'ice_prison', 'ice_sled', 'ice_breath', 'water_spout',
         'water_rings']


def base(color, salt, spread=10, size=16):
    img = Image.new('RGBA', (size, size), color)
    px = img.load()
    r, g, b, a = color
    for x in range(size):
        for y in range(size):
            n = int((noise(x, y, salt) - 0.5) * 2 * spread)
            px[x, y] = (max(0, min(255, r + n)), max(0, min(255, g + n)),
                        max(0, min(255, b + n)), a)
    return img


def save(img, folder, name):
    os.makedirs(folder, exist_ok=True)
    img.save(os.path.join(folder, name + '.png'))


def carved_ice(name, motif):
    img = base(ICE, 11)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=ICE_DEEP)
    if motif == 'wave':          # family history: the tribe's wave emblem
        for x in range(2, 14):
            y = 8 + ((x % 6) - 3) // 2
            d.point((x, y), fill=ICE_DEEP)
            d.point((x, y + 1), fill=ICE_LIGHT)
    elif motif == 'moon':        # legend: Tui, the moon spirit
        d.ellipse([3, 3, 12, 12], outline=ICE_DEEP)
        d.ellipse([6, 3, 14, 11], fill=ICE)
    else:                        # elders: a carved ancestor face
        d.rectangle([4, 3, 11, 12], outline=ICE_DEEP)
        d.point((6, 6), fill=ICE_DEEP)
        d.point((9, 6), fill=ICE_DEEP)
        d.line([6, 10, 9, 10], fill=ICE_DEEP)
    save(img, BLOCK, name)


def totem(section):
    img = base(SPRUCE, 21 + len(section))
    d = ImageDraw.Draw(img)
    if section == 'base':        # wolf spirit
        d.polygon([(3, 2), (5, 6), (10, 6), (12, 2), (12, 12), (3, 12)], outline=SPRUCE_DARK)
        d.point((6, 8), fill=PAINT_RED)
        d.point((9, 8), fill=PAINT_RED)
    elif section == 'middle':    # whale spirit
        d.ellipse([2, 4, 13, 11], outline=SPRUCE_DARK)
        d.line([3, 8, 12, 8], fill=PAINT_BLUE)
    else:                        # owl spirit, wings spread
        d.line([0, 5, 15, 5], fill=PAINT_BLUE)
        d.ellipse([5, 6, 10, 12], outline=SPRUCE_DARK)
        d.point((6, 8), fill=BONE)
        d.point((9, 8), fill=BONE)
    save(img, BLOCK, 'water_totem_' + section)


def simple(name, color, salt, border=None):
    img = base(color, salt)
    if border:
        ImageDraw.Draw(img).rectangle([0, 0, 15, 15], outline=border)
    save(img, BLOCK, name)


def target(name, lit):
    img = base(SPRUCE, 31)
    d = ImageDraw.Draw(img)
    ring = CHI_GLOW if lit else BONE
    d.ellipse([2, 2, 13, 13], outline=ring)
    d.ellipse([5, 5, 10, 10], outline=ring)
    d.point((7, 7), fill=PAINT_RED)
    save(img, BLOCK, name)


def chi_node(name, lit):
    img = base(BONE, 41, spread=6)
    d = ImageDraw.Draw(img)
    line = CHI_GLOW if lit else CHI_DIM
    d.line([0, 8, 15, 8], fill=line)
    d.line([8, 0, 8, 15], fill=line)
    d.ellipse([6, 6, 10, 10], fill=line)
    save(img, BLOCK, name)


def mannequin(face):
    img = base(BONE, 51, spread=6)
    d = ImageDraw.Draw(img)
    if face == 'front':          # the carved figure's head and the start of its chi lines
        d.ellipse([5, 1, 10, 6], outline=SPRUCE_DARK)
        d.line([7, 6, 7, 14], fill=CHI_DIM)
        d.line([3, 8, 12, 8], fill=CHI_DIM)
    save(img, BLOCK, 'water_chi_mannequin_' + face)


def lock_front():
    img = base(ICE_DEEP, 61)
    d = ImageDraw.Draw(img)
    d.rectangle([1, 1, 14, 14], outline=ICE_LIGHT)
    for x in range(3, 13, 3):    # the rising water the stone commands
        d.line([x, 11, x + 1, 4], fill=ICE_LIGHT)
    save(img, BLOCK, 'water_canal_lock_stone_front')


def scroll(name, tier):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 3, 13, 12], fill=PARCHMENT)
    d.rectangle([2, 7, 13, 8], fill=TIER_BAND[tier])
    d.rectangle([1, 2, 14, 3], fill=ROD)
    d.rectangle([1, 12, 14, 13], fill=ROD)
    if tier == 'hama':           # a dark stain: the scroll of a forbidden art
        d.point((5, 5), fill=TIER_BAND['hama'])
        d.point((10, 10), fill=TIER_BAND['hama'])
    save(img, ITEM, name)


def koi(name, body, mark):
    """32x32 on CodModel's UV layout (verified: head texOffs(11,0), box 2x4x3): body colour
    everywhere, the contrasting forehead mark over the head's top and front faces."""
    img = Image.new('RGBA', (32, 32), body)
    d = ImageDraw.Draw(img)
    d.rectangle([14, 0, 15, 2], fill=mark)
    d.rectangle([14, 3, 15, 5], fill=mark)
    save(img, ENTITY, name)


def main():
    carved_ice('water_carved_ice_wave', 'wave')
    carved_ice('water_carved_ice_moon', 'moon')
    carved_ice('water_carved_ice_ancestor', 'ancestor')
    simple('water_carved_ice_side', ICE, 12, border=ICE_DEEP)
    for section in ('base', 'middle', 'top'):
        totem(section)
    simple('water_totem_side', SPRUCE, 22)
    simple('water_totem_top', SPRUCE_DARK, 23, border=SPRUCE)
    simple('water_moon_gate', STONE, 71, border=STONE_DARK)
    simple('water_moon_gate_threshold_top', STONE_DARK, 72, border=BONE)
    target('water_training_target', False)
    target('water_training_target_lit', True)
    simple('water_masters_lectern_side', SPRUCE, 81)
    simple('water_masters_lectern_top', PARCHMENT, 82, border=SPRUCE_DARK)
    img = base(SPRUCE, 83)
    ImageDraw.Draw(img).ellipse([4, 4, 11, 11], outline=PAINT_BLUE)
    save(img, BLOCK, 'water_masters_lectern_front')
    for face in ('front', 'side', 'top'):
        mannequin(face)
    chi_node('water_chi_node', False)
    chi_node('water_chi_node_lit', True)
    lock_front()
    simple('water_canal_lock_stone_side', ICE_DEEP, 62, border=ICE)
    simple('water_canal_lock_gate', ICE_DEEP, 63, border=ICE_LIGHT)
    simple('water_swamp_elder_seat_side', ROOT_BROWN, 91)
    simple('water_swamp_elder_seat_top', MOSS, 92)
    img = base(ROOT_BROWN, 93)
    ImageDraw.Draw(img).line([2, 12, 13, 12], fill=MOSS)
    save(img, BLOCK, 'water_swamp_elder_seat_front')
    for n in NOVICE:
        scroll('scroll_' + n, 'novice')
    for n in ADEPT:
        scroll('scroll_' + n, 'adept')
    scroll('hama_scroll', 'hama')
    koi('water_spirit_koi_tui', (236, 236, 230, 255), (20, 20, 24, 255))
    koi('water_spirit_koi_la', (24, 24, 28, 255), (236, 236, 230, 255))
    print('wrote Plan C textures under', os.path.relpath(ASSETS, ROOT))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/generate_water_world_textures.py`
Expected: `wrote Plan C textures under src\main\resources\assets\avatarbending\textures`; 41 new
PNGs (`git status --short src/main/resources/assets | wc -l`).

- [ ] **Step 5: Generate every Plan C blockstate, model and block loot table**

Create `build_scripts/water/generate_water_world_assets.py`:

```python
"""Blockstates, block/item models and block loot tables for every Plan C block and item.

One table drives everything, so a block's JSON can never drift from its neighbours'. Re-run
after editing; every file is overwritten. Resource ids are always namespaced (CONTROLLER_RULES:
an un-namespaced id silently resolves to minecraft:).

    python build_scripts/water/generate_water_world_assets.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from water_nbt import ROOT

RES = os.path.join(ROOT, 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'avatarbending')
LOOT = os.path.join(RES, 'data', 'avatarbending', 'loot_tables', 'blocks')
NS = 'avatarbending:'
FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def model(name, data):
    write(os.path.join(ASSETS, 'models', 'block', name + '.json'), data)


def item_model(name, data):
    write(os.path.join(ASSETS, 'models', 'item', name + '.json'), data)


def blockstate(name, data):
    write(os.path.join(ASSETS, 'blockstates', name + '.json'), data)


def orientable(name, front, side, top):
    model(name, {'parent': 'minecraft:block/orientable',
                 'textures': {'front': NS + 'block/' + front, 'side': NS + 'block/' + side,
                              'top': NS + 'block/' + top}})


def cube_all(name, texture):
    model(name, {'parent': 'minecraft:block/cube_all',
                 'textures': {'all': NS + 'block/' + texture}})


def facing_states(block, model_name, extra=''):
    """extra: a property prefix such as 'section=base,' -- variants keys may name a subset of
    the block's properties; unnamed properties match any value (vanilla lectern.json does this)."""
    return {extra + 'facing=' + f: {'model': NS + 'block/' + model_name, 'y': y}
            if y else {'model': NS + 'block/' + model_name}
            for f, y in FACING_Y.items()}


def drop_self(name):
    write(os.path.join(LOOT, name + '.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0,
                   'entries': [{'type': 'minecraft:item', 'name': NS + name}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


# The moon gate arc: a stair-stepped quarter circle in the x/y plane, extruded through z.
# Which corner of the aperture the block rounds decides which quarter is solid.
ARC_BOXES = {
    'upper_left': [(0, 0, 4, 16), (4, 6, 8, 16), (8, 10, 12, 16), (12, 13, 16, 16)],
    'upper_right': [(12, 0, 16, 16), (8, 6, 12, 16), (4, 10, 8, 16), (0, 13, 4, 16)],
    'lower_left': [(0, 0, 4, 16), (4, 0, 8, 10), (8, 0, 12, 6), (12, 0, 16, 3)],
    'lower_right': [(12, 0, 16, 16), (8, 0, 12, 10), (4, 0, 8, 6), (0, 0, 4, 3)],
}


def arc_model(corner):
    faces = {f: {'texture': '#stone'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
    elements = [{'from': [x0, y0, 0], 'to': [x1, y1, 16], 'faces': faces}
                for (x0, y0, x1, y1) in ARC_BOXES[corner]]
    model('moon_gate_arc_' + corner, {
        'parent': 'minecraft:block/block',
        'textures': {'stone': NS + 'block/water_moon_gate', 'particle': NS + 'block/water_moon_gate'},
        'elements': elements})


def main():
    # carved ice family (spec section 3: one carving per building facade)
    for motif in ('wave', 'moon', 'ancestor'):
        name = 'carved_ice_' + motif
        orientable(name, 'water_carved_ice_' + motif, 'water_carved_ice_side', 'water_carved_ice_side')
        blockstate(name, {'variants': facing_states(name, name)})
        item_model(name, {'parent': NS + 'block/' + name})
        drop_self(name)

    # totem pole: three carved sections of animal spirits
    variants = {}
    for section in ('base', 'middle', 'top'):
        orientable('totem_pole_' + section, 'water_totem_' + section, 'water_totem_side', 'water_totem_top')
        variants.update(facing_states('totem_pole', 'totem_pole_' + section, 'section=' + section + ','))
    blockstate('totem_pole', {'variants': variants})
    item_model('totem_pole', {'parent': NS + 'block/totem_pole_middle'})
    drop_self('totem_pole')

    # moon gate arc
    variants = {}
    for corner in ARC_BOXES:
        arc_model(corner)
        variants.update(facing_states('moon_gate_arc', 'moon_gate_arc_' + corner, 'corner=' + corner + ','))
    blockstate('moon_gate_arc', {'variants': variants})
    item_model('moon_gate_arc', {'parent': NS + 'block/moon_gate_arc_upper_left'})
    drop_self('moon_gate_arc')

    # offering threshold beneath the moon gate: a half-height plinth
    model('moon_gate_threshold', {'parent': 'minecraft:block/slab', 'textures': {
        'bottom': NS + 'block/water_moon_gate', 'top': NS + 'block/water_moon_gate_threshold_top',
        'side': NS + 'block/water_moon_gate'}})
    blockstate('moon_gate_threshold', {'variants': {'': {'model': NS + 'block/moon_gate_threshold'}}})
    item_model('moon_gate_threshold', {'parent': NS + 'block/moon_gate_threshold'})

    # training target (awakening trial) and chi-path node (healing trial): lit / unlit
    for block, tex in (('training_target', 'water_training_target'), ('chi_path_node', 'water_chi_node')):
        cube_all(block, tex)
        cube_all(block + '_lit', tex + '_lit')
        blockstate(block, {'variants': {'lit=false': {'model': NS + 'block/' + block},
                                        'lit=true': {'model': NS + 'block/' + block + '_lit'}}})
        item_model(block, {'parent': NS + 'block/' + block})

    # facing interaction blocks
    for block, prefix in (('masters_lectern', 'water_masters_lectern'),
                          ('chi_path_mannequin', 'water_chi_mannequin'),
                          ('swamp_elder_seat', 'water_swamp_elder_seat')):
        orientable(block, prefix + '_front', prefix + '_side', prefix + '_top')
        blockstate(block, {'variants': facing_states(block, block)})
        item_model(block, {'parent': NS + 'block/' + block})

    orientable('canal_lock_stone', 'water_canal_lock_stone_front', 'water_canal_lock_stone_side',
               'water_canal_lock_stone_side')
    blockstate('canal_lock_stone', {'variants': facing_states('canal_lock_stone', 'canal_lock_stone')})
    item_model('canal_lock_stone', {'parent': NS + 'block/canal_lock_stone'})
    cube_all('canal_lock_gate', 'water_canal_lock_gate')
    blockstate('canal_lock_gate', {'variants': {'': {'model': NS + 'block/canal_lock_gate'}}})
    item_model('canal_lock_gate', {'parent': NS + 'block/canal_lock_gate'})

    # scrolls: twelve non-master roots plus Hama's scroll (ruling C-3)
    scrolls = ['stream_the_water', 'water_bullet', 'water_whip', 'water_shield', 'ice_claws',
               'water_cloak', 'ice_spear', 'ice_prison', 'ice_sled', 'ice_breath', 'water_spout',
               'water_rings']
    for name in ['scroll_' + s for s in scrolls] + ['hama_scroll']:
        item_model(name, {'parent': 'minecraft:item/generated',
                          'textures': {'layer0': NS + 'item/' + name}})
    print('wrote Plan C blockstates, models and block loot tables')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/generate_water_world_assets.py`
Expected: `wrote Plan C blockstates, models and block loot tables`. Spot-check
`assets/avatarbending/blockstates/totem_pole.json`: twelve variants keyed
`"section=base,facing=north"` etc., every model id beginning `avatarbending:block/`.

- [ ] **Step 6: Lang entries**

Append to `src/main/resources/assets/avatarbending/lang/en_us.json` (inside the one JSON object;
add a comma after the previous last entry):

```json
  "block.avatarbending.carved_ice_wave": "Carved Ice (Family Wave)",
  "block.avatarbending.carved_ice_moon": "Carved Ice (Moon Spirit)",
  "block.avatarbending.carved_ice_ancestor": "Carved Ice (Elder)",
  "block.avatarbending.totem_pole": "Totem Pole of Animal Spirits",
  "block.avatarbending.moon_gate_arc": "Moon Gate Arc"
```

Validate: `python -c "import json; json.load(open('src/main/resources/assets/avatarbending/lang/en_us.json', encoding='utf-8'))"` — no output means valid.

- [ ] **Step 7: Run the GameTest, and prove it can fail**

Run: `./gradlew runGameTestServer --console=plain`
Expected: `All <N> required tests passed :)`, including `waterdecorblocksdropthemselves`.

Break it: rename `src/main/resources/data/avatarbending/loot_tables/blocks/carved_ice_moon.json`
to `carved_ice_moon.json.off`. Run again. Expected: `waterdecorblocksdropthemselves` fails with
"avatarbending:carved_ice_moon must drop exactly itself, got []". Rename it back; green again.

- [ ] **Step 8: Build**

Run: `./gradlew build --console=plain`
Expected: `BUILD SUCCESSFUL` (unit tests, including `ClientBoundaryTest`, pass).

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/block/water/WaterFacingBlock.java \
  src/main/java/com/avatarbending/block/water/TotemPoleBlock.java \
  src/main/java/com/avatarbending/block/water/MoonGateArcBlock.java \
  src/main/java/com/avatarbending/registry/WaterBlocks.java src/main/java/com/avatarbending/registry/WaterItems.java \
  src/main/java/com/avatarbending/gametest/water/WaterDecorGameTests.java \
  build_scripts/water/generate_water_world_textures.py build_scripts/water/generate_water_world_assets.py \
  src/main/resources/assets/avatarbending/textures src/main/resources/assets/avatarbending/blockstates \
  src/main/resources/assets/avatarbending/models src/main/resources/data/avatarbending/loot_tables/blocks \
  src/main/resources/assets/avatarbending/lang/en_us.json
git status --short   # nothing of Plan C's left unstaged; nothing of build/ or run/ staged
git commit -m "feat(water-world): carved ice, totem poles, moon gate arcs and all Plan C block/item art

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 3: Pakku's school — the awakening rhythm drill

Water spec 2.2: "The master NPC drills the scroll form; the trial is to reproduce the 24-step
sequence on moving targets — the same postures the ability animations are authored from,
performed as a rhythm challenge. Passing awakens water." Ruling P-6: awaken WATER at NOVICE.
P-3/P-7: the master refuses a bloodbender. Ruling C-11: the scroll's 22 named figures, one
30-tick beat each, on eight posture targets; the lit target travels around the courtyard.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterScrollForm.java`, `PostureRhythm.java`
- Test: `src/test/java/com/avatarbending/core/water/PostureRhythmTest.java`
- Create: `src/main/java/com/avatarbending/worldgen/water/WaterTrials.java`, `AwakeningDrill.java`
- Create: `src/main/java/com/avatarbending/block/water/TrainingTargetBlock.java`, `MastersLecternBlock.java`
- Modify: `WaterBlocks.java`, `WaterItems.java` (append), `en_us.json` (append)
- Test: `src/main/java/com/avatarbending/gametest/water/AwakeningTrialGameTests.java`

**Interfaces:**
- Consumes: `WaterFacingBlock`, `WaterBlocks.fixture(...)` (Task 2); `BenderState.awaken/setTier`, `BenderCapability.sync` (1A); `WaterProfiles.get(...).isBloodbender()` (A); `WaterWorldTestSupport` (Task 1).
- Produces:
  - `WaterScrollForm.Posture` (8 values), `FIGURES` (`List<Posture>`, 22), `POSTURE_COUNT` (8), `FIGURE_COUNT` (22), `postureIndexOfFigure(int)`.
  - `PostureRhythm`: `BEAT_TICKS` (30), `Outcome {CONTINUE, PASSED, FAILED_WRONG_TARGET, FAILED_MISSED_BEAT}`, `onStrike(int posture)`, `onBeat()`, `expectedPosture()`, `figure()`, `struckThisBeat()`, `isOver()`.
  - `WaterTrials.state(ServerPlayer)`, `say(ServerPlayer, String key, Object... args)` (key under `message.avatarbending.`), `play(ServerLevel, BlockPos, SoundEvent, float pitch)`, `waterSound(String name, SoundEvent fallback)`.
  - `AwakeningDrill.onLecternUsed(ServerLevel, BlockPos, ServerPlayer)`, `onBeat(ServerLevel, BlockPos)`, `onStrike(ServerLevel, BlockPos, ServerPlayer)`, `isActive(ServerLevel, BlockPos)`, `SEARCH_RADIUS` (20), `SEARCH_HEIGHT` (4).
  - `TrainingTargetBlock.POSTURE` (`IntegerProperty` 0..7), `LIT`; `MastersLecternBlock` (facing).
  - `WaterBlocks.TRAINING_TARGET`, `MASTERS_LECTERN`; block ids `avatarbending:training_target[posture,lit]`, `avatarbending:masters_lectern[facing]`.
  - `AwakeningTrialGameTests.DRILL_TIMEOUT` (constant), `buildCourtyard`, `targets`, `strikeEveryLitTarget` (package-private, reused in Task 10).

- [ ] **Step 1: Write the failing unit test**

Create `src/test/java/com/avatarbending/core/water/PostureRhythmTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PostureRhythmTest {

    @Test
    void theScrollHasTwentyTwoFiguresOverEightPostures() {
        assertEquals(22, WaterScrollForm.FIGURES.size());
        assertEquals(WaterScrollForm.FIGURE_COUNT, WaterScrollForm.FIGURES.size());
        assertEquals(8, WaterScrollForm.POSTURE_COUNT);
        assertEquals(WaterScrollForm.Posture.BEGINNING_POSTURE, WaterScrollForm.FIGURES.get(0));
        assertEquals(WaterScrollForm.Posture.BEGINNING_POSTURE, WaterScrollForm.FIGURES.get(3));
        assertEquals(WaterScrollForm.Posture.WARD_OFF_LEFT, WaterScrollForm.FIGURES.get(4));
        assertEquals(WaterScrollForm.Posture.SQUATTING_WHIP, WaterScrollForm.FIGURES.get(10));
        assertEquals(WaterScrollForm.Posture.SINGLE_WHIP, WaterScrollForm.FIGURES.get(12));
        assertEquals(WaterScrollForm.Posture.SINGLE_WHIP, WaterScrollForm.FIGURES.get(17));
        assertEquals(WaterScrollForm.Posture.PUSH, WaterScrollForm.FIGURES.get(21));
    }

    @Test
    void strikingEveryFigureOnItsBeatPasses() {
        PostureRhythm rhythm = new PostureRhythm();
        for (int i = 0; i < WaterScrollForm.FIGURES.size(); i++) {
            PostureRhythm.Outcome strike = rhythm.onStrike(rhythm.expectedPosture());
            if (i < WaterScrollForm.FIGURES.size() - 1) {
                assertEquals(PostureRhythm.Outcome.CONTINUE, strike, "figure " + i);
                assertEquals(PostureRhythm.Outcome.CONTINUE, rhythm.onBeat(), "beat " + i);
            } else {
                assertEquals(PostureRhythm.Outcome.PASSED, strike);
            }
        }
        assertTrue(rhythm.isOver());
    }

    @Test
    void theWrongTargetFails() {
        PostureRhythm rhythm = new PostureRhythm();
        int wrong = (rhythm.expectedPosture() + 1) % WaterScrollForm.POSTURE_COUNT;
        assertEquals(PostureRhythm.Outcome.FAILED_WRONG_TARGET, rhythm.onStrike(wrong));
        assertTrue(rhythm.isOver());
    }

    @Test
    void anUnstruckBeatFails() {
        PostureRhythm rhythm = new PostureRhythm();
        assertEquals(PostureRhythm.Outcome.FAILED_MISSED_BEAT, rhythm.onBeat());
        assertTrue(rhythm.isOver());
    }

    @Test
    void aDoubleStrikeOnOneBeatDoesNotSkipAFigure() {
        PostureRhythm rhythm = new PostureRhythm();
        int posture = rhythm.expectedPosture();
        rhythm.onStrike(posture);
        assertEquals(PostureRhythm.Outcome.CONTINUE, rhythm.onStrike(posture));
        assertEquals(0, rhythm.figure());
        rhythm.onBeat();
        assertEquals(1, rhythm.figure());
    }

    @Test
    void theLastFigureMustStillBeStruck() {
        PostureRhythm rhythm = new PostureRhythm();
        for (int i = 0; i < WaterScrollForm.FIGURES.size() - 1; i++) {
            rhythm.onStrike(rhythm.expectedPosture());
            rhythm.onBeat();
        }
        assertEquals(PostureRhythm.Outcome.FAILED_MISSED_BEAT, rhythm.onBeat());
    }
}
```

Run: `./gradlew test --tests 'com.avatarbending.core.water.PostureRhythmTest' --console=plain`
Expected: FAIL — compilation, `cannot find symbol: class WaterScrollForm`.

- [ ] **Step 2: Implement the scroll form and the beat engine (pure)**

`src/main/java/com/avatarbending/core/water/WaterScrollForm.java`:

```java
package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The waterbending scroll's form, figure by figure (water spec section 1): the in-show scroll is
 * drawn from the 24-step Tai Chi form, and the wiki names its postures for figures 1-22. Pakku's
 * awakening drill (section 2.2) makes the student reproduce this sequence as a rhythm challenge,
 * one beat per figure, on eight targets -- one per posture (ruling C-11). Pure: no Minecraft.
 */
public final class WaterScrollForm {

    /** The eight named postures, in the order they first appear on the scroll. */
    public enum Posture {
        /** Figures 1-4: Beginning Posture (Ch'i Shih). */
        BEGINNING_POSTURE,
        /** Figures 5-7: Grasp Sparrow's Tail, Ward-off Left (Lan Ch'iao Wei, P'eng, Tso). */
        WARD_OFF_LEFT,
        /** Figures 8-10: Turn and Strike with Heel (Chuan Shen Teng Chiao). */
        TURN_AND_STRIKE_WITH_HEEL,
        /** Figure 11: Squatting Whip (Tan Pien Hsia Shih). */
        SQUATTING_WHIP,
        /** Figure 12: Brush Left Knee and Twist Step (Tso Lou Hsi Yao Pu). */
        BRUSH_KNEE_AND_TWIST_STEP,
        /** Figures 13-18: Single Whip (Tan Pien). */
        SINGLE_WHIP,
        /** Figures 19-20: Grasp Sparrow's Tail, Press (Lan Ch'iao Wei, Chi). */
        PRESS,
        /** Figures 21-22: Grasp Sparrow's Tail, Push (Lan Ch'iao Wei, An). */
        PUSH
    }

    /** Figures per posture, straight from the spec's table: 4, 3, 3, 1, 1, 6, 2, 2 = 22. */
    private static final int[] FIGURES_PER_POSTURE = {4, 3, 3, 1, 1, 6, 2, 2};

    /** The scroll's 22 figures in order; element i is the posture of figure i + 1. */
    public static final List<Posture> FIGURES;

    static {
        List<Posture> figures = new ArrayList<>();
        Posture[] postures = Posture.values();
        for (int p = 0; p < postures.length; p++) {
            for (int i = 0; i < FIGURES_PER_POSTURE[p]; i++) figures.add(postures[p]);
        }
        FIGURES = Collections.unmodifiableList(figures);
    }

    public static final int POSTURE_COUNT = Posture.values().length;

    /** A compile-time constant for GameTest timeouts; the unit test pins it to FIGURES.size(). */
    public static final int FIGURE_COUNT = 22;

    private WaterScrollForm() {}

    /** The posture of figure {@code index} (0-based), as the target index the drill lights. */
    public static int postureIndexOfFigure(int index) {
        return FIGURES.get(index).ordinal();
    }
}
```

`src/main/java/com/avatarbending/core/water/PostureRhythm.java`:

```java
package com.avatarbending.core.water;

/**
 * The beat engine of Pakku's awakening drill (water spec 2.2: "reproduce the 24-step sequence
 * on moving targets ... performed as a rhythm challenge"). One figure per beat: the target of the
 * figure's posture lights, and the student must strike it before the next beat. A strike on any
 * other target, or a beat that passes unstruck, ends the drill. Striking the last figure passes.
 *
 * <p>Pure and tick-free: the caller ({@code worldgen/water/AwakeningDrill}) calls
 * {@link #onBeat()} from the lectern's scheduled tick every {@link #BEAT_TICKS}.
 */
public final class PostureRhythm {

    /** One figure every 1.5 seconds -- the tempo of the drill. */
    public static final int BEAT_TICKS = 30;

    public enum Outcome { CONTINUE, PASSED, FAILED_WRONG_TARGET, FAILED_MISSED_BEAT }

    private int figure = 0;
    private boolean struck = false;
    private boolean over = false;

    public int figure() { return figure; }

    public boolean struckThisBeat() { return struck; }

    public boolean isOver() { return over; }

    /** The posture index (0..7) whose target should be lit for the current figure. */
    public int expectedPosture() {
        return WaterScrollForm.postureIndexOfFigure(figure);
    }

    /** The student struck the target of {@code posture}. */
    public Outcome onStrike(int posture) {
        if (over) throw new IllegalStateException("the drill is over");
        if (posture != expectedPosture()) {
            over = true;
            return Outcome.FAILED_WRONG_TARGET;
        }
        if (struck) return Outcome.CONTINUE; // a second strike on the same beat is not a new figure
        struck = true;
        if (figure == WaterScrollForm.FIGURES.size() - 1) {
            over = true;
            return Outcome.PASSED;
        }
        return Outcome.CONTINUE;
    }

    /** The beat ended: advance to the next figure, or fail if this one went unstruck. */
    public Outcome onBeat() {
        if (over) throw new IllegalStateException("the drill is over");
        if (!struck) {
            over = true;
            return Outcome.FAILED_MISSED_BEAT;
        }
        figure++;
        struck = false;
        return Outcome.CONTINUE;
    }
}
```

- [ ] **Step 3: Run the unit test; prove the wrong-target test can fail**

Run the Step 1 command. Expected: `BUILD SUCCESSFUL`, 6 tests passed.

Break it: in `PostureRhythm.onStrike`, change `if (posture != expectedPosture()) {` to
`if (false) {`. Run again. Expected: `theWrongTargetFails()` FAILS (expected
`FAILED_WRONG_TARGET`, was `CONTINUE`). Restore; green.

- [ ] **Step 4: Write the failing GameTests**

Create `src/main/java/com/avatarbending/gametest/water/AwakeningTrialGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.TrainingTargetBlock;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.PostureRhythm;
import com.avatarbending.core.water.WaterScrollForm;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.worldgen.water.AwakeningDrill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan C Task 3: Pakku's awakening drill, driven through the real blocks -- the lectern's use and
 * scheduled beat, and each target's use -- on a courtyard built in the arena. Task 10 repeats
 * the passing run on the real pakku_school template.
 *
 * <p>Every test that starts a drill runs in its own batch: the lectern searches 20 blocks for its
 * eight targets, and GameTest instances in one batch stand close enough to see each other's.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AwakeningTrialGameTests {

    /** Enough for 22 beats of 30 ticks plus margin. */
    static final int DRILL_TIMEOUT = WaterScrollForm.FIGURE_COUNT * PostureRhythm.BEAT_TICKS + 200;
    private static final BlockPos LECTERN = new BlockPos(11, 1, 2);

    private AwakeningTrialGameTests() {}

    /** Floor, the lectern facing south, and eight targets (postures 0..7) in a row at z = 8. */
    static void buildCourtyard(GameTestHelper helper) {
        WaterWorldTestSupport.floor(helper, 24, 24, Blocks.PACKED_ICE);
        helper.setBlock(LECTERN, WaterBlocks.MASTERS_LECTERN.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        for (int posture = 0; posture < 8; posture++) {
            helper.setBlock(new BlockPos(4 + 2 * posture, 1, 8), WaterBlocks.TRAINING_TARGET.get().defaultBlockState()
                    .setValue(TrainingTargetBlock.POSTURE, posture));
        }
    }

    static List<BlockPos> targets(GameTestHelper helper) {
        return WaterWorldTestSupport.findAll(helper, s -> s.getBlock() instanceof TrainingTargetBlock);
    }

    /** Strikes whichever target is lit, once per lighting, until the student is a waterbender. */
    static void strikeEveryLitTarget(GameTestHelper helper, ServerPlayer student, List<BlockPos> targets) {
        helper.onEachTick(() -> {
            for (BlockPos t : targets) {
                BlockState s = helper.getBlockState(t);
                if (s.getBlock() instanceof TrainingTargetBlock && s.getValue(TrainingTargetBlock.LIT)) {
                    helper.useBlock(t, student);
                    return;
                }
            }
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = DRILL_TIMEOUT, batch = "water_drill_pass")
    public static void awakeningDrillAwakensANonBender(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        List<BlockPos> targets = targets(helper);
        helper.assertTrue(targets.size() == 8, "the courtyard needs all eight posture targets");
        helper.useBlock(LECTERN, student);
        helper.assertTrue(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                "using the lectern as a non-bender must begin the drill");
        strikeEveryLitTarget(helper, student, targets);
        helper.succeedWhen(() -> {
            BenderState state = WaterWorldTestSupport.state(student);
            helper.assertTrue(state.getElement() == Element.WATER, "the student must be awakened to water");
            helper.assertTrue(state.getTier() == MasteryTier.NOVICE, "an awakened student starts at Novice");
            helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                    "the drill must end when it is passed");
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_drill_wrong")
    public static void awakeningDrillFailsOnTheWrongTarget(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        helper.useBlock(LECTERN, student);
        // figure 1 is Beginning Posture (posture 0); strike the Ward-off target (posture 1) instead
        BlockPos wrong = WaterWorldTestSupport.findOne(helper, s -> s.getBlock() instanceof TrainingTargetBlock
                && s.getValue(TrainingTargetBlock.POSTURE) == 1, "posture-1 target");
        helper.useBlock(wrong, student);
        helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                "a strike on the wrong posture must end the drill");
        helper.assertTrue(WaterWorldTestSupport.state(student).getElement() == Element.NONE,
                "a failed drill must not awaken anyone");
        for (BlockPos t : targets(helper)) {
            helper.assertFalse(helper.getBlockState(t).getValue(TrainingTargetBlock.LIT), "a failed drill puts every target out");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = 200, batch = "water_drill_miss")
    public static void awakeningDrillFailsOnAMissedBeat(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        helper.useBlock(LECTERN, student);
        helper.runAfterDelay(PostureRhythm.BEAT_TICKS + 10, () -> {
            helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                    "a beat that passes unstruck must end the drill (the lectern's scheduled tick)");
            helper.assertTrue(WaterWorldTestSupport.state(student).getElement() == Element.NONE,
                    "a failed drill must not awaken anyone");
            helper.succeed();
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void mastersLecternRefusesABloodbender(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        WaterWorldTestSupport.markBloodbender(student);
        helper.useBlock(LECTERN, student);
        helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                "the master must refuse a bloodbender (water spec 2.3, ruling P-3)");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void mastersLecternDoesNotReawakenABender(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer firebender = WaterWorldTestSupport.player(helper);
        WaterWorldTestSupport.state(firebender).forceElement(Element.FIRE);
        helper.useBlock(LECTERN, firebender);
        helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                "awakening is permanent; a bender of another element gets no drill");
        helper.assertTrue(WaterWorldTestSupport.state(firebender).getElement() == Element.FIRE, "still a firebender");
        helper.succeed();
    }
}
```

Run: `./gradlew compileJava --console=plain`
Expected: FAIL — `cannot find symbol: class TrainingTargetBlock` / `AwakeningDrill`.

- [ ] **Step 5: Write the shared trial plumbing**

`src/main/java/com/avatarbending/worldgen/water/WaterTrials.java`:

```java
package com.avatarbending.worldgen.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Shared plumbing for the water trials and interaction blocks (ruling P-3 / D10: masters and
 * elders are blocks that speak in chat). Server-side only.
 */
public final class WaterTrials {

    private WaterTrials() {}

    /** The player's bending state, or null if the capability is missing. */
    public static BenderState state(ServerPlayer player) {
        return BenderData.of(player).resolve().map(BenderData::state).orElse(null);
    }

    /** A chat line keyed {@code message.avatarbending.<key>}. */
    public static void say(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.avatarbending." + key, args), false);
    }

    public static void play(ServerLevel level, BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0f, pitch);
    }

    /**
     * Plan B's {@code avatarbending:water.<name>} event if registered, else the vanilla fallback
     * (resolved by id so this compiles whatever WaterSounds' field names are).
     */
    public static SoundEvent waterSound(String name, SoundEvent fallback) {
        SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(
                new ResourceLocation(AvatarBending.MODID, "water." + name));
        return event != null ? event : fallback;
    }
}
```

- [ ] **Step 6: Write the drill**

`src/main/java/com/avatarbending/worldgen/water/AwakeningDrill.java`:

```java
package com.avatarbending.worldgen.water;

import com.avatarbending.block.water.TrainingTargetBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.PostureRhythm;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterScrollForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Pakku's school, the awakening trial (water spec 2.2): the master drills the scroll form and
 * the student reproduces it on moving targets as a rhythm challenge. Passing awakens water at
 * Novice (ruling P-6). The master refuses bloodbenders outright (P-3/P-7), and his dialogue
 * carries the canon change the spec asks for -- the old Northern school would not teach women
 * to fight, and a girl from the South ended that; nothing is gated by player appearance.
 *
 * <p>One drill per lectern at a time, in memory (a drill lasts 33 seconds). The lectern's
 * scheduled tick drives {@link #onBeat}; each target's use drives {@link #onStrike}.
 */
public final class AwakeningDrill {

    /** How far from the lectern the eight posture targets may stand. */
    public static final int SEARCH_RADIUS = 20;
    public static final int SEARCH_HEIGHT = 4;

    private record Key(ResourceKey<Level> dimension, BlockPos lectern) {}

    private static final class Session {
        final UUID player;
        final BlockPos[] targets;
        final PostureRhythm rhythm = new PostureRhythm();

        Session(UUID player, BlockPos[] targets) {
            this.player = player;
            this.targets = targets;
        }
    }

    private static final Map<Key, Session> SESSIONS = new HashMap<>();

    private AwakeningDrill() {}

    public static boolean isActive(ServerLevel level, BlockPos lectern) {
        return SESSIONS.containsKey(new Key(level.dimension(), lectern.immutable()));
    }

    public static void onLecternUsed(ServerLevel level, BlockPos lectern, ServerPlayer player) {
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        if (WaterProfiles.get(player).isBloodbender()) {
            WaterTrials.say(player, "pakku_refuses_bloodbender");
            return;
        }
        if (state.getElement() == Element.WATER) {
            WaterTrials.say(player, state.getTier() == MasteryTier.MASTER
                    ? "pakku_master_dialogue" : "pakku_student_dialogue");
            return;
        }
        if (state.getElement() != Element.NONE) {
            WaterTrials.say(player, "pakku_other_element");
            return;
        }
        Key key = new Key(level.dimension(), lectern.immutable());
        if (SESSIONS.containsKey(key)) {
            WaterTrials.say(player, "drill_busy");
            return;
        }
        BlockPos[] targets = findTargets(level, lectern);
        if (targets == null) {
            WaterTrials.say(player, "drill_courtyard_incomplete");
            return;
        }
        Session session = new Session(player.getUUID(), targets);
        SESSIONS.put(key, session);
        WaterTrials.say(player, "drill_begins");
        lightOnly(level, session, session.rhythm.expectedPosture());
        level.scheduleTick(lectern, level.getBlockState(lectern).getBlock(), PostureRhythm.BEAT_TICKS);
    }

    /** The lectern's scheduled tick: one beat of the form. */
    public static void onBeat(ServerLevel level, BlockPos lectern) {
        Key key = new Key(level.dimension(), lectern.immutable());
        Session session = SESSIONS.get(key);
        if (session == null) return;
        PostureRhythm.Outcome outcome = session.rhythm.onBeat();
        if (outcome == PostureRhythm.Outcome.CONTINUE) {
            lightOnly(level, session, session.rhythm.expectedPosture());
            level.scheduleTick(lectern, level.getBlockState(lectern).getBlock(), PostureRhythm.BEAT_TICKS);
            return;
        }
        // a missed beat: the student may have walked off, so look them up rather than assume
        finish(level, key, session, outcome, level.getServer().getPlayerList().getPlayer(session.player));
    }

    /** A target was struck (used) by {@code player}. */
    public static void onStrike(ServerLevel level, BlockPos target, ServerPlayer player) {
        for (Map.Entry<Key, Session> entry : SESSIONS.entrySet()) {
            Session session = entry.getValue();
            if (!entry.getKey().dimension().equals(level.dimension())) continue;
            if (!session.player.equals(player.getUUID())) continue;
            if (!contains(session.targets, target)) continue;
            BlockState state = level.getBlockState(target);
            if (!(state.getBlock() instanceof TrainingTargetBlock)) return;
            PostureRhythm.Outcome outcome = session.rhythm.onStrike(state.getValue(TrainingTargetBlock.POSTURE));
            if (outcome == PostureRhythm.Outcome.CONTINUE) {
                level.setBlock(target, state.setValue(TrainingTargetBlock.LIT, false), 3);
                level.sendParticles(ParticleTypes.SPLASH, target.getX() + 0.5, target.getY() + 1.0,
                        target.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.1);
                WaterTrials.play(level, target, SoundEvents.PLAYER_SPLASH, 1.2f);
                return;
            }
            finish(level, entry.getKey(), session, outcome, player);
            return;
        }
        WaterTrials.say(player, "target_idle");
    }

    private static void finish(ServerLevel level, Key key, Session session, PostureRhythm.Outcome outcome,
                               ServerPlayer student) {
        SESSIONS.remove(key);
        lightOnly(level, session, -1);
        if (outcome == PostureRhythm.Outcome.PASSED) {
            awaken(level, key.lectern(), student);
            return;
        }
        if (student != null) {
            WaterTrials.say(student, outcome == PostureRhythm.Outcome.FAILED_WRONG_TARGET
                    ? "drill_wrong_target" : "drill_missed_beat");
        }
        WaterTrials.play(level, key.lectern(), SoundEvents.VILLAGER_NO, 0.8f);
    }

    /** Passing is always reached through a strike, so the student is the striking player. */
    private static void awaken(ServerLevel level, BlockPos lectern, ServerPlayer student) {
        BenderState state = WaterTrials.state(student);
        if (state == null || !state.awaken(Element.WATER)) return;
        state.setTier(MasteryTier.NOVICE);
        BenderCapability.sync(student);
        level.sendParticles(ParticleTypes.SPLASH, lectern.getX() + 0.5, lectern.getY() + 1.2,
                lectern.getZ() + 0.5, 40, 0.6, 0.4, 0.6, 0.2);
        WaterTrials.play(level, lectern, WaterTrials.waterSound("release", SoundEvents.PLAYER_SPLASH), 1.0f);
        WaterTrials.say(student, "awakened_water");
    }

    /** Lights the target of {@code posture} and puts out all the others; -1 puts all out. */
    private static void lightOnly(ServerLevel level, Session session, int posture) {
        for (BlockPos pos : session.targets) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof TrainingTargetBlock)) continue;
            boolean lit = state.getValue(TrainingTargetBlock.POSTURE) == posture;
            if (state.getValue(TrainingTargetBlock.LIT) != lit) {
                level.setBlock(pos, state.setValue(TrainingTargetBlock.LIT, lit), 3);
            }
        }
    }

    /** Finds one target per posture near the lectern; null if any posture is missing. */
    private static BlockPos[] findTargets(ServerLevel level, BlockPos lectern) {
        BlockPos[] found = new BlockPos[WaterScrollForm.POSTURE_COUNT];
        for (BlockPos pos : BlockPos.betweenClosed(
                lectern.offset(-SEARCH_RADIUS, -SEARCH_HEIGHT, -SEARCH_RADIUS),
                lectern.offset(SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof TrainingTargetBlock) {
                int posture = state.getValue(TrainingTargetBlock.POSTURE);
                if (found[posture] == null) found[posture] = pos.immutable();
            }
        }
        for (BlockPos pos : found) {
            if (pos == null) return null;
        }
        return found;
    }

    private static boolean contains(BlockPos[] targets, BlockPos pos) {
        for (BlockPos t : targets) {
            if (t.equals(pos)) return true;
        }
        return false;
    }
}
```

- [ ] **Step 7: Write the two blocks**

`src/main/java/com/avatarbending/block/water/TrainingTargetBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.AwakeningDrill;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A training target in Pakku's courtyard (water spec 3: "open ice courtyard with training
 * targets"). Each stands for one scroll posture (0..7 in {@code WaterScrollForm.Posture} order);
 * the drill lights the target of the current figure and the student strikes it.
 */
public class TrainingTargetBlock extends Block {

    public static final IntegerProperty POSTURE = IntegerProperty.create("posture", 0, 7);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public TrainingTargetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POSTURE, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POSTURE, LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            AwakeningDrill.onStrike(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }
}
```

`src/main/java/com/avatarbending/block/water/MastersLecternBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.AwakeningDrill;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The master's lectern in Pakku's school (deviation D10 / ruling P-3: the master is a block that
 * speaks in chat, not an NPC). A non-bender who uses it begins the awakening drill; a
 * bloodbender is refused; a water bender hears the master's dialogue.
 */
public class MastersLecternBlock extends WaterFacingBlock {

    public MastersLecternBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            AwakeningDrill.onLecternUsed(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    /** The drill's beat. */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        AwakeningDrill.onBeat(level, pos);
    }
}
```

- [ ] **Step 8: Register them**

`WaterBlocks.java` — add imports `com.avatarbending.block.water.MastersLecternBlock`,
`com.avatarbending.block.water.TrainingTargetBlock`, and append:

```java
    // ---- Plan C, Task 3: Pakku's school ----
    public static final RegistryObject<Block> TRAINING_TARGET = BLOCKS.register("training_target",
            () -> new TrainingTargetBlock(fixture(MapColor.WOOD, SoundType.WOOD)
                    .lightLevel(s -> s.getValue(TrainingTargetBlock.LIT) ? 7 : 0)));
    public static final RegistryObject<Block> MASTERS_LECTERN = BLOCKS.register("masters_lectern",
            () -> new MastersLecternBlock(fixture(MapColor.WOOD, SoundType.WOOD)));
```

`WaterItems.java` — append:

```java
    public static final RegistryObject<Item> TRAINING_TARGET_ITEM = worldBlockItem("training_target", WaterBlocks.TRAINING_TARGET);
    public static final RegistryObject<Item> MASTERS_LECTERN_ITEM = worldBlockItem("masters_lectern", WaterBlocks.MASTERS_LECTERN);
```

- [ ] **Step 9: Lang entries (the master's dialogue carries the canon change, spec 2.2)**

Append to `en_us.json`:

```json
  "block.avatarbending.training_target": "Training Target",
  "block.avatarbending.masters_lectern": "Master's Lectern",
  "message.avatarbending.drill_begins": "The master raises the scroll. \"This school once taught its daughters only to heal, never to fight. A girl from the South changed that. Strike each target as it lights, and follow the form.\"",
  "message.avatarbending.drill_busy": "Another student is at the targets. Wait your turn.",
  "message.avatarbending.drill_courtyard_incomplete": "The master frowns: the courtyard is missing some of its eight targets.",
  "message.avatarbending.drill_wrong_target": "Wrong posture. The water falls. Return to the lectern to begin again.",
  "message.avatarbending.drill_missed_beat": "You lost the rhythm of the form. Return to the lectern to begin again.",
  "message.avatarbending.target_idle": "The target is still. The master's lectern begins the drill.",
  "message.avatarbending.awakened_water": "The water rises with your hands. You are a waterbender.",
  "message.avatarbending.pakku_student_dialogue": "The master: \"Practise the scroll forms. When your control is sure, the healers' mannequins will test it.\"",
  "message.avatarbending.pakku_master_dialogue": "The master: \"You have mastered the forms. Do not ask me for the dark art. Bloodbending is outlawed, and no master of this tribe will teach it.\"",
  "message.avatarbending.pakku_refuses_bloodbender": "The master turns his back. \"You bend blood. Bloodbending is outlawed, and I will teach you nothing more.\"",
  "message.avatarbending.pakku_other_element": "The master shakes his head. \"Another element answered you long ago. Water will not.\""
```

Validate the JSON as in Task 2 Step 6.

- [ ] **Step 10: Run the GameTests; prove the beat can fail**

Run: `./gradlew runGameTestServer --console=plain`
Expected: `All <N> required tests passed :)`, including `awakeningdrillawakensanonbender`,
`awakeningdrillfailsonthewrongtarget`, `awakeningdrillfailsonamissedbeat`,
`masterslecternrefusesabloodbender`, `masterslecterndoesnotreawakenabender`.

Break it: in `AwakeningDrill.onBeat`, delete the `level.scheduleTick(...)` line inside the
`CONTINUE` branch. Run again. Expected: `awakeningdrillawakensanonbender` FAILS (times out: the
second figure never lights). Restore; green.

Break it again: in `AwakeningDrill.onLecternUsed`, delete the `isBloodbender()` block. Expected:
`masterslecternrefusesabloodbender` FAILS. Restore; green.

- [ ] **Step 11: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterScrollForm.java src/main/java/com/avatarbending/core/water/PostureRhythm.java \
  src/test/java/com/avatarbending/core/water/PostureRhythmTest.java \
  src/main/java/com/avatarbending/worldgen/water/WaterTrials.java src/main/java/com/avatarbending/worldgen/water/AwakeningDrill.java \
  src/main/java/com/avatarbending/block/water/TrainingTargetBlock.java src/main/java/com/avatarbending/block/water/MastersLecternBlock.java \
  src/main/java/com/avatarbending/registry/WaterBlocks.java src/main/java/com/avatarbending/registry/WaterItems.java \
  src/main/java/com/avatarbending/gametest/water/AwakeningTrialGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-world): Pakku's awakening drill on the scroll's 22 figures

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 4: The healing huts — the chi-path mannequin trial

Water spec 2.2, master trial part one: the huts house "mannequins with human chi paths carved
into them", and the trial is "a precision minigame on a mannequin: route water along the carved
path, in order, without crossing a branch, against a timer. Succeeding grants Healing". Ruling
P-6: needs ADEPT, grants MASTER and learns `avatarbending:healing`. Ruling C-12: 6 route nodes, 4
branch stubs, 600 ticks.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/ChiPathRoute.java`
- Test: `src/test/java/com/avatarbending/core/water/ChiPathRouteTest.java`
- Create: `src/main/java/com/avatarbending/worldgen/water/HealingHutTrial.java`
- Create: `src/main/java/com/avatarbending/block/water/ChiPathNodeBlock.java`, `ChiPathMannequinBlock.java`
- Modify: `WaterBlocks.java`, `WaterItems.java`, `en_us.json` (append)
- Test: `src/main/java/com/avatarbending/gametest/water/HealingHutTrialGameTests.java`

**Interfaces:**
- Consumes: `WaterTrials` (Task 3); `WaterFacingBlock`, `WaterBlocks.fixture` (Task 2); `BenderState.learn/setTier/hasLearned`, `BenderCapability.sync`.
- Produces:
  - `ChiPathRoute(int length, long startTick)`: `TIME_LIMIT_TICKS` (600), `Outcome {CONTINUE, COMPLETED, FAILED_BRANCH, FAILED_ORDER, FAILED_TIMEOUT}`, `touch(int step, boolean branch, long now)`, `expire(long now)`, `next()`, `deadline()`, `isOver()`, `static isWellFormed(int[])`.
  - `HealingHutTrial.HEALING_ID` (`"avatarbending:healing"`), `FIGURE_RADIUS` (6), `onMannequinUsed(ServerLevel, BlockPos, ServerPlayer)`, `onNodeTouched(ServerLevel, BlockPos, ServerPlayer)`, `onMannequinTick(ServerLevel, BlockPos)`, `isActive(ServerPlayer)`.
  - `ChiPathNodeBlock.STEP` (0..11), `BRANCH`, `LIT`, `MAX_STEPS` (12); `ChiPathMannequinBlock` (facing).
  - `WaterBlocks.CHI_PATH_MANNEQUIN`, `CHI_PATH_NODE`; ids `avatarbending:chi_path_mannequin[facing]`, `avatarbending:chi_path_node[step,branch,lit]`.
  - `HealingHutTrialGameTests.route(helper)` (route nodes sorted by step), `branches(helper)` — reused in Task 10.

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/water/ChiPathRouteTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChiPathRouteTest {

    @Test
    void tracingEveryStepInOrderCompletes() {
        ChiPathRoute route = new ChiPathRoute(4, 100);
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.touch(0, false, 110));
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.touch(1, false, 120));
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.touch(2, false, 130));
        assertEquals(ChiPathRoute.Outcome.COMPLETED, route.touch(3, false, 140));
        assertTrue(route.isOver());
    }

    @Test
    void aBranchFailsEvenWhenItIsTheNextStepNumber() {
        ChiPathRoute route = new ChiPathRoute(4, 0);
        route.touch(0, false, 1);
        assertEquals(ChiPathRoute.Outcome.FAILED_BRANCH, route.touch(1, true, 2));
    }

    @Test
    void skippingAStepFails() {
        ChiPathRoute route = new ChiPathRoute(4, 0);
        route.touch(0, false, 1);
        assertEquals(ChiPathRoute.Outcome.FAILED_ORDER, route.touch(2, false, 2));
    }

    @Test
    void reTouchingThePreviousStepIsHarmless() {
        ChiPathRoute route = new ChiPathRoute(3, 0);
        route.touch(0, false, 1);
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.touch(0, false, 2));
        assertEquals(1, route.next());
    }

    @Test
    void touchingAfterTheDeadlineTimesOut() {
        ChiPathRoute route = new ChiPathRoute(3, 0);
        route.touch(0, false, 1);
        assertEquals(ChiPathRoute.Outcome.FAILED_TIMEOUT,
                route.touch(1, false, ChiPathRoute.TIME_LIMIT_TICKS + 1));
    }

    @Test
    void expiryFailsOnlyPastTheDeadline() {
        ChiPathRoute route = new ChiPathRoute(3, 0);
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.expire(ChiPathRoute.TIME_LIMIT_TICKS));
        assertEquals(ChiPathRoute.Outcome.FAILED_TIMEOUT, route.expire(ChiPathRoute.TIME_LIMIT_TICKS + 1));
    }

    @Test
    void wellFormedFiguresNumberTheirStepsFromZero() {
        assertTrue(ChiPathRoute.isWellFormed(new int[] {2, 0, 1}));
        assertFalse(ChiPathRoute.isWellFormed(new int[] {0, 2}));
        assertFalse(ChiPathRoute.isWellFormed(new int[] {0, 0, 1}));
        assertFalse(ChiPathRoute.isWellFormed(new int[] {}));
    }
}
```

Run: `./gradlew test --tests 'com.avatarbending.core.water.ChiPathRouteTest' --console=plain`
Expected: FAIL — `cannot find symbol: class ChiPathRoute`.

- [ ] **Step 2: Implement it (pure)**

`src/main/java/com/avatarbending/core/water/ChiPathRoute.java`:

```java
package com.avatarbending.core.water;

import java.util.Arrays;

/**
 * The healing-hut trial (water spec 2.2, master trial part one): the mannequins carry human chi
 * paths carved into them, and the trial is "a precision minigame on a mannequin: route water
 * along the carved path, in order, without crossing a branch, against a timer". Pure.
 *
 * <p>Steps are 0..length-1 along the carved route. Touching a branch node, touching a step out of
 * order, or touching anything after the deadline fails. Re-touching the step just traced is
 * harmless (Plan 1E ruling R4: a re-fire of the previous correct step must not reset progress).
 */
public final class ChiPathRoute {

    /** Thirty seconds to trace the whole path. */
    public static final int TIME_LIMIT_TICKS = 600;

    public enum Outcome { CONTINUE, COMPLETED, FAILED_BRANCH, FAILED_ORDER, FAILED_TIMEOUT }

    private final int length;
    private final long deadline;
    private int next = 0;
    private boolean over = false;

    public ChiPathRoute(int length, long startTick) {
        if (length < 1) throw new IllegalArgumentException("a chi path needs at least one node");
        this.length = length;
        this.deadline = startTick + TIME_LIMIT_TICKS;
    }

    public int length() { return length; }

    public int next() { return next; }

    public long deadline() { return deadline; }

    public boolean isOver() { return over; }

    public Outcome touch(int step, boolean branch, long now) {
        if (over) throw new IllegalStateException("the route is over");
        if (now > deadline) {
            over = true;
            return Outcome.FAILED_TIMEOUT;
        }
        if (branch) {
            over = true;
            return Outcome.FAILED_BRANCH;
        }
        if (step == next - 1) return Outcome.CONTINUE;
        if (step != next) {
            over = true;
            return Outcome.FAILED_ORDER;
        }
        next++;
        if (next == length) {
            over = true;
            return Outcome.COMPLETED;
        }
        return Outcome.CONTINUE;
    }

    /** Called from the mannequin's scheduled tick: fails a route whose time has run out. */
    public Outcome expire(long now) {
        if (!over && now > deadline) {
            over = true;
            return Outcome.FAILED_TIMEOUT;
        }
        return Outcome.CONTINUE;
    }

    /** True when {@code steps} is exactly 0..n-1, each once -- a well-carved figure. */
    public static boolean isWellFormed(int[] steps) {
        if (steps.length == 0) return false;
        int[] sorted = steps.clone();
        Arrays.sort(sorted);
        for (int i = 0; i < sorted.length; i++) {
            if (sorted[i] != i) return false;
        }
        return true;
    }
}
```

- [ ] **Step 3: Green, then prove the branch rule can fail**

Run the Step 1 command. Expected: 7 tests pass.
Break it: in `touch`, delete the `if (branch) { ... }` block. Expected:
`aBranchFailsEvenWhenItIsTheNextStepNumber()` FAILS (was `CONTINUE`). Restore; green.

- [ ] **Step 4: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/HealingHutTrialGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.ChiPathNodeBlock;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.ChiPathRoute;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.worldgen.water.HealingHutTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Comparator;
import java.util.List;

/**
 * Plan C Task 4: the healing-hut chi-path trial, through the real mannequin and node blocks.
 * The figure here mirrors agna_qela_school.py's ROUTE and BRANCHES; Task 10 repeats the passing
 * run on the real healing_hut template.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class HealingHutTrialGameTests {

    private static final BlockPos HEAD = new BlockPos(10, 6, 5);
    /** Route steps 0..5, then the branches, as (x, y) on the plane z = 5 (same as the hut). */
    private static final int[][] ROUTE = {{10, 5}, {10, 4}, {10, 3}, {11, 3}, {12, 3}, {12, 2}};
    private static final int[][] BRANCHES = {{9, 5}, {11, 5}, {9, 3}, {11, 2}};

    private HealingHutTrialGameTests() {}

    static void buildFigure(GameTestHelper helper) {
        WaterWorldTestSupport.floor(helper, 24, 24, Blocks.PACKED_ICE);
        helper.setBlock(HEAD, WaterBlocks.CHI_PATH_MANNEQUIN.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        for (int step = 0; step < ROUTE.length; step++) {
            helper.setBlock(new BlockPos(ROUTE[step][0], ROUTE[step][1], 5), WaterBlocks.CHI_PATH_NODE.get()
                    .defaultBlockState().setValue(ChiPathNodeBlock.STEP, step));
        }
        for (int[] b : BRANCHES) {
            helper.setBlock(new BlockPos(b[0], b[1], 5), WaterBlocks.CHI_PATH_NODE.get().defaultBlockState()
                    .setValue(ChiPathNodeBlock.BRANCH, true));
        }
    }

    /** The route's nodes found in the structure, ordered by step. */
    static List<BlockPos> route(GameTestHelper helper) {
        List<BlockPos> nodes = WaterWorldTestSupport.findAll(helper, s -> s.getBlock() instanceof ChiPathNodeBlock
                && !s.getValue(ChiPathNodeBlock.BRANCH));
        nodes.sort(Comparator.comparingInt(p -> helper.getBlockState(p).getValue(ChiPathNodeBlock.STEP)));
        return nodes;
    }

    static List<BlockPos> branches(GameTestHelper helper) {
        return WaterWorldTestSupport.findAll(helper, s -> s.getBlock() instanceof ChiPathNodeBlock
                && s.getValue(ChiPathNodeBlock.BRANCH));
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void healingTrialTeachesHealingWhenTracedInOrder(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(HEAD, adept);
        helper.assertTrue(HealingHutTrial.isActive(adept), "an Adept using the mannequin must begin the trial");
        List<BlockPos> route = route(helper);
        for (int i = 0; i < route.size() - 1; i++) {
            helper.useBlock(route.get(i), adept);
            helper.assertTrue(helper.getBlockState(route.get(i)).getValue(ChiPathNodeBlock.LIT),
                    "a traced node glows (step " + i + ")");
        }
        helper.useBlock(route.get(route.size() - 1), adept);
        BenderState state = WaterWorldTestSupport.state(adept);
        helper.assertTrue(state.hasLearned(HealingHutTrial.HEALING_ID), "completing the path teaches Healing");
        helper.assertTrue(state.getTier() == MasteryTier.MASTER, "completing the path grants Master tier");
        helper.assertFalse(HealingHutTrial.isActive(adept), "the trial ends on success");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void healingTrialFailsOnABranch(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(HEAD, adept);
        helper.useBlock(route(helper).get(0), adept);
        helper.useBlock(branches(helper).get(0), adept);
        BenderState state = WaterWorldTestSupport.state(adept);
        helper.assertFalse(HealingHutTrial.isActive(adept), "crossing a branch ends the trial");
        helper.assertFalse(state.hasLearned(HealingHutTrial.HEALING_ID), "a failed trial teaches nothing");
        helper.assertTrue(state.getTier() == MasteryTier.ADEPT, "a failed trial grants nothing");
        for (BlockPos p : route(helper)) {
            helper.assertFalse(helper.getBlockState(p).getValue(ChiPathNodeBlock.LIT), "a failed trial puts the path out");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void healingTrialFailsOutOfOrder(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(HEAD, adept);
        helper.useBlock(route(helper).get(2), adept);
        helper.assertFalse(HealingHutTrial.isActive(adept), "skipping ahead on the path ends the trial");
        helper.assertFalse(WaterWorldTestSupport.state(adept).hasLearned(HealingHutTrial.HEALING_ID), "nothing learned");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = ChiPathRoute.TIME_LIMIT_TICKS + 100)
    public static void healingTrialFailsOnTimeout(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(HEAD, adept);
        helper.useBlock(route(helper).get(0), adept);
        helper.runAfterDelay(ChiPathRoute.TIME_LIMIT_TICKS + 10, () -> {
            helper.assertFalse(HealingHutTrial.isActive(adept),
                    "the mannequin's scheduled tick must end a trial whose time ran out");
            List<BlockPos> route = route(helper);
            for (BlockPos p : route) helper.useBlock(p, adept);
            helper.assertFalse(WaterWorldTestSupport.state(adept).hasLearned(HealingHutTrial.HEALING_ID),
                    "tracing after the timeout teaches nothing");
            helper.succeed();
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void healingTrialNeedsAdept(GameTestHelper helper) {
        buildFigure(helper);
        ServerPlayer novice = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        helper.useBlock(HEAD, novice);
        helper.assertFalse(HealingHutTrial.isActive(novice), "a Novice may not take the master trial (ruling P-6)");
        ServerPlayer bloodbender = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        WaterWorldTestSupport.markBloodbender(bloodbender);
        helper.useBlock(HEAD, bloodbender);
        helper.assertFalse(HealingHutTrial.isActive(bloodbender), "the healers refuse a bloodbender (P-3)");
        helper.succeed();
    }

}
```

Run `compileJava` (command as in Task 3 Step 4). Expected: FAIL — `cannot find symbol: class ChiPathNodeBlock`.

- [ ] **Step 5: Write the trial**

`src/main/java/com/avatarbending/worldgen/water/HealingHutTrial.java`:

```java
package com.avatarbending.worldgen.water;

import com.avatarbending.block.water.ChiPathNodeBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.ChiPathRoute;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The healing-hut trial, master trial part one (water spec 2.2): route the water along the
 * mannequin's carved chi path, in order, without crossing a branch, against a timer. Success
 * grants MASTER tier and teaches Healing (ruling P-6) -- the one Master ability that is not a
 * weapon, taught first on purpose. Needs ADEPT; refused to bloodbenders (P-3).
 *
 * <p>Sessions live in memory for the thirty seconds a trial lasts (ruling C-12).
 */
public final class HealingHutTrial {

    public static final String HEALING_ID = "avatarbending:healing";
    /** How far from the mannequin's head its carved nodes may be. */
    public static final int FIGURE_RADIUS = 6;

    private static final class Session {
        final ResourceKey<Level> dimension;
        final BlockPos mannequin;
        final List<BlockPos> nodes;
        final ChiPathRoute route;

        Session(ResourceKey<Level> dimension, BlockPos mannequin, List<BlockPos> nodes, ChiPathRoute route) {
            this.dimension = dimension;
            this.mannequin = mannequin;
            this.nodes = nodes;
            this.route = route;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private HealingHutTrial() {}

    public static boolean isActive(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static void onMannequinUsed(ServerLevel level, BlockPos mannequin, ServerPlayer player) {
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        if (state.getElement() != Element.WATER) {
            WaterTrials.say(player, "healer_water_only");
            return;
        }
        if (WaterProfiles.get(player).isBloodbender()) {
            WaterTrials.say(player, "healer_refuses_bloodbender");
            return;
        }
        if (state.hasLearned(HEALING_ID)) {
            WaterTrials.say(player, "healer_already_taught");
            return;
        }
        if (!state.getTier().allows(MasteryTier.ADEPT)) {
            WaterTrials.say(player, "healer_needs_adept");
            return;
        }
        if (SESSIONS.containsKey(player.getUUID())) {
            WaterTrials.say(player, "healer_in_progress");
            return;
        }
        List<BlockPos> nodes = findNodes(level, mannequin);
        int[] steps = nodes.stream().map(level::getBlockState)
                .filter(s -> !s.getValue(ChiPathNodeBlock.BRANCH))
                .mapToInt(s -> s.getValue(ChiPathNodeBlock.STEP)).toArray();
        if (!ChiPathRoute.isWellFormed(steps)) {
            WaterTrials.say(player, "healer_figure_incomplete");
            return;
        }
        setLit(level, nodes, false);
        SESSIONS.put(player.getUUID(), new Session(level.dimension(), mannequin.immutable(), nodes,
                new ChiPathRoute(steps.length, level.getGameTime())));
        WaterTrials.say(player, "healer_begin");
        level.scheduleTick(mannequin, level.getBlockState(mannequin).getBlock(), ChiPathRoute.TIME_LIMIT_TICKS + 1);
    }

    public static void onNodeTouched(ServerLevel level, BlockPos node, ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !session.dimension.equals(level.dimension()) || !session.nodes.contains(node)) {
            WaterTrials.say(player, "node_idle");
            return;
        }
        BlockState state = level.getBlockState(node);
        ChiPathRoute.Outcome outcome = session.route.touch(state.getValue(ChiPathNodeBlock.STEP),
                state.getValue(ChiPathNodeBlock.BRANCH), level.getGameTime());
        switch (outcome) {
            case CONTINUE -> {
                level.setBlock(node, state.setValue(ChiPathNodeBlock.LIT, true), 3);
                level.sendParticles(ParticleTypes.GLOW, node.getX() + 0.5, node.getY() + 0.5,
                        node.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.01);
            }
            case COMPLETED -> succeed(level, session, player);
            default -> fail(level, player.getUUID(), session, player, outcome);
        }
    }

    /** The mannequin's scheduled tick: fails any trial on it whose time has run out. */
    public static void onMannequinTick(ServerLevel level, BlockPos mannequin) {
        List<UUID> expired = new ArrayList<>();
        for (Map.Entry<UUID, Session> entry : SESSIONS.entrySet()) {
            Session s = entry.getValue();
            if (s.dimension.equals(level.dimension()) && s.mannequin.equals(mannequin)
                    && s.route.expire(level.getGameTime()) == ChiPathRoute.Outcome.FAILED_TIMEOUT) {
                expired.add(entry.getKey());
            }
        }
        for (UUID uuid : expired) {
            Session s = SESSIONS.get(uuid);
            fail(level, uuid, s, level.getServer().getPlayerList().getPlayer(uuid),
                    ChiPathRoute.Outcome.FAILED_TIMEOUT);
        }
    }

    private static void succeed(ServerLevel level, Session session, ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        state.setTier(MasteryTier.MASTER);
        state.learn(HEALING_ID, Element.WATER, MasteryTier.MASTER);
        BenderCapability.sync(player);
        setLit(level, session.nodes, false);
        BlockPos m = session.mannequin;
        level.sendParticles(ParticleTypes.GLOW, m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5,
                30, 0.5, 0.8, 0.5, 0.02);
        WaterTrials.play(level, m, WaterTrials.waterSound("healing", SoundEvents.AMETHYST_BLOCK_CHIME), 1.0f);
        WaterTrials.say(player, "healer_success");
    }

    private static void fail(ServerLevel level, UUID uuid, Session session, ServerPlayer player,
                             ChiPathRoute.Outcome outcome) {
        SESSIONS.remove(uuid);
        setLit(level, session.nodes, false);
        WaterTrials.play(level, session.mannequin, SoundEvents.VILLAGER_NO, 0.9f);
        if (player == null) return;
        WaterTrials.say(player, switch (outcome) {
            case FAILED_BRANCH -> "healer_failed_branch";
            case FAILED_ORDER -> "healer_failed_order";
            default -> "healer_failed_timeout";
        });
    }

    private static List<BlockPos> findNodes(ServerLevel level, BlockPos mannequin) {
        List<BlockPos> nodes = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(mannequin.offset(-FIGURE_RADIUS, -FIGURE_RADIUS, -FIGURE_RADIUS),
                mannequin.offset(FIGURE_RADIUS, FIGURE_RADIUS, FIGURE_RADIUS))) {
            if (level.getBlockState(pos).getBlock() instanceof ChiPathNodeBlock) nodes.add(pos.immutable());
        }
        return nodes;
    }

    private static void setLit(ServerLevel level, List<BlockPos> nodes, boolean lit) {
        for (BlockPos pos : nodes) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof ChiPathNodeBlock && state.getValue(ChiPathNodeBlock.LIT) != lit) {
                level.setBlock(pos, state.setValue(ChiPathNodeBlock.LIT, lit), 3);
            }
        }
    }
}
```

- [ ] **Step 6: Write the two blocks**

`src/main/java/com/avatarbending/block/water/ChiPathNodeBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.HealingHutTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One node of a chi path carved into a healing-hut mannequin (water spec section 3: "mannequins
 * with human chi paths carved into them ... custom blocks with glowing line textures").
 * {@code step} orders the route; {@code branch} marks a dead-end offshoot that fails the trial;
 * {@code lit} glows as the student's water traces the path.
 */
public class ChiPathNodeBlock extends Block {

    public static final int MAX_STEPS = 12;
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, MAX_STEPS - 1);
    public static final BooleanProperty BRANCH = BooleanProperty.create("branch");
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public ChiPathNodeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STEP, 0).setValue(BRANCH, false)
                .setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STEP, BRANCH, LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            HealingHutTrial.onNodeTouched(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }
}
```

`src/main/java/com/avatarbending/block/water/ChiPathMannequinBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.HealingHutTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The head of a healing-hut mannequin. Using it begins the master trial part one (water spec
 * 2.2) over the chi-path nodes carved below it; its scheduled tick enforces the timer.
 */
public class ChiPathMannequinBlock extends WaterFacingBlock {

    public ChiPathMannequinBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            HealingHutTrial.onMannequinUsed(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        HealingHutTrial.onMannequinTick(level, pos);
    }
}
```

- [ ] **Step 7: Register them**

`WaterBlocks.java` — imports `com.avatarbending.block.water.ChiPathMannequinBlock`,
`com.avatarbending.block.water.ChiPathNodeBlock`; append:

```java
    // ---- Plan C, Task 4: the healing huts ----
    public static final RegistryObject<Block> CHI_PATH_MANNEQUIN = BLOCKS.register("chi_path_mannequin",
            () -> new ChiPathMannequinBlock(fixture(MapColor.SNOW, SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> CHI_PATH_NODE = BLOCKS.register("chi_path_node",
            () -> new ChiPathNodeBlock(fixture(MapColor.SNOW, SoundType.BONE_BLOCK)
                    .lightLevel(s -> s.getValue(ChiPathNodeBlock.LIT) ? 10 : 3)));
```

`WaterItems.java` — append:

```java
    public static final RegistryObject<Item> CHI_PATH_MANNEQUIN_ITEM = worldBlockItem("chi_path_mannequin", WaterBlocks.CHI_PATH_MANNEQUIN);
    public static final RegistryObject<Item> CHI_PATH_NODE_ITEM = worldBlockItem("chi_path_node", WaterBlocks.CHI_PATH_NODE);
```

- [ ] **Step 8: Lang entries**

```json
  "block.avatarbending.chi_path_mannequin": "Chi-Path Mannequin",
  "block.avatarbending.chi_path_node": "Chi-Path Node",
  "message.avatarbending.healer_begin": "The healer's voice: \"Draw the water along the carved path, in order. Never cross into a branch. Be quick; the water will not wait.\"",
  "message.avatarbending.healer_success": "The water glows silver-blue along the whole path. You have learned Healing, and you are a master.",
  "message.avatarbending.healer_failed_branch": "The water spills into a branch. The path goes dark. Try again.",
  "message.avatarbending.healer_failed_order": "You skipped along the path. The water scatters. Try again.",
  "message.avatarbending.healer_failed_timeout": "Too slow: the water has cooled. Try again.",
  "message.avatarbending.healer_water_only": "Only a waterbender can guide water along a chi path.",
  "message.avatarbending.healer_refuses_bloodbender": "The healers will not teach one who bends blood.",
  "message.avatarbending.healer_already_taught": "You already know the healing arts.",
  "message.avatarbending.healer_needs_adept": "Master the Novice forms before the healers will test you.",
  "message.avatarbending.healer_in_progress": "Finish the path you have begun.",
  "message.avatarbending.healer_figure_incomplete": "This mannequin's carved path is damaged.",
  "message.avatarbending.node_idle": "Begin at the mannequin's head."
```

Validate the JSON.

- [ ] **Step 9: Run the GameTests; prove the timer and the order can fail**

Run `runGameTestServer`. Expected: `All <N> required tests passed :)`, including
`healingtrialteacheshealingwhentracedinorder`, `healingtrialfailsonabranch`,
`healingtrialfailsoutoforder`, `healingtrialfailsontimeout`, `healingtrialneedsadept`.

Break it: in `HealingHutTrial.onMannequinUsed`, delete the `level.scheduleTick(...)` line.
Expected: `healingtrialfailsontimeout` FAILS ("the mannequin's scheduled tick must end a trial
whose time ran out"). Restore; green.

Break it again: in `onMannequinUsed`, delete the `getTier().allows(MasteryTier.ADEPT)` block.
Expected: `healingtrialneedsadept` FAILS. Restore; green.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/ChiPathRoute.java src/test/java/com/avatarbending/core/water/ChiPathRouteTest.java \
  src/main/java/com/avatarbending/worldgen/water/HealingHutTrial.java \
  src/main/java/com/avatarbending/block/water/ChiPathNodeBlock.java src/main/java/com/avatarbending/block/water/ChiPathMannequinBlock.java \
  src/main/java/com/avatarbending/registry/WaterBlocks.java src/main/java/com/avatarbending/registry/WaterItems.java \
  src/main/java/com/avatarbending/gametest/water/HealingHutTrialGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-world): healing-hut chi-path trial grants Master and Healing

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 5: The Spirit Oasis — offering, lunar blessing, the rite, Tui and La, the koi-harm eclipse

Water spec 2.2 part two: "during each full moon, the tribe makes an offering to the spirits ...
by placing food and objects beneath the oasis gate"; the rite then needs Pakku's counter
(Plan D's `phase_change_counter` calls `completeCounter`). Section 6: the offering "is a
repeatable ritual ... making an offering on a full moon grants a temporary lunar blessing";
"harming either fish triggers a local lunar eclipse effect, stripping the player's waterbending
until the next full moon". Section 3: "Tui white with a black forehead marking, La black with a
white marking ... two custom koi entities on a fixed circling path".

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/SpiritOasisRules.java`
- Test: `src/test/java/com/avatarbending/core/water/SpiritOasisRulesTest.java`
- Create: `src/main/java/com/avatarbending/worldgen/water/SpiritOasisRite.java`
- Create: `src/main/java/com/avatarbending/block/water/MoonGateThresholdBlock.java`
- Create: `src/main/java/com/avatarbending/entity/water/SpiritKoi.java`, `WaterWorldEntityEvents.java`
- Create: `src/main/java/com/avatarbending/client/water/SpiritKoiRenderer.java`, `WaterWorldClientSetup.java`
- Modify: `WaterEntities.java`, `WaterBlocks.java`, `WaterItems.java`, `en_us.json` (append)
- Test: `src/main/java/com/avatarbending/gametest/water/SpiritOasisGameTests.java`

**Interfaces:**
- Consumes: `LunarCalendar.isFullMoonNight`, `LunarEclipseSchedule.nextFullMoonDay`, `WaterProfile` / `WaterProfiles`, `WaterChiSampler.inputsFor` (A); `HealingHutTrial.HEALING_ID` (Task 4); `WaterTrials` (Task 3).
- Produces:
  - `SpiritOasisRules`: `BLESSING_TICKS` (12000), `RiteVerdict {ARMED, NOT_WATER, BLOODBENDER, NEEDS_HEALING, ALREADY_MASTERED}`, `acceptsOffering(long dayTime)`, `blessingUntil(long gameTime)`, `riteVerdict(boolean water, boolean bloodbender, boolean learnedHealing, boolean learnedPhaseChange)`, `ticksUntilDawn(long dayTime)`.
  - **Contract seam:** `SpiritOasisRite.isRiteArmed(ServerLevel, ServerPlayer)`, `completeCounter(ServerLevel, ServerPlayer)`; also `arm(ServerLevel, ServerPlayer)` (Plan D's rite test entry), `onOffering(ServerLevel, BlockPos, ServerPlayer, ItemStack)`, `onKoiHarmed(ServerLevel, ServerPlayer)`, `PHASE_CHANGE_ID`.
  - `SpiritKoi` (`TUI` 0, `LA` 1, `ANGULAR_SPEED`, `getVariant()`, `setVariant(int)`, `setCircle(float radius, float phase)`, `center()`); NBT keys `Variant`, `Radius`, `Phase`, `CenterX/Y/Z`.
  - `WaterEntities.SPIRIT_KOI` (`RegistryObject<EntityType<SpiritKoi>>`, id `avatarbending:spirit_koi`).
  - `WaterBlocks.MOON_GATE_THRESHOLD` (id `avatarbending:moon_gate_threshold`).

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/water/SpiritOasisRulesTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpiritOasisRulesTest {

    private static final long FULL_MOON_NIGHT = 8 * 24000L + 14000L;   // day 8: moon phase 0
    private static final long HALF_MOON_NIGHT = 2 * 24000L + 14000L;   // day 2: moon phase 2
    private static final long FULL_MOON_NOON = 8 * 24000L + 6000L;

    @Test
    void offeringsNeedAFullMoonNight() {
        assertTrue(SpiritOasisRules.acceptsOffering(FULL_MOON_NIGHT));
        assertFalse(SpiritOasisRules.acceptsOffering(HALF_MOON_NIGHT));
        assertFalse(SpiritOasisRules.acceptsOffering(FULL_MOON_NOON));
    }

    @Test
    void theRiteArmsOnlyForAHealerWhoIsNotABloodbender() {
        assertEquals(SpiritOasisRules.RiteVerdict.ARMED, SpiritOasisRules.riteVerdict(true, false, true, false));
        assertEquals(SpiritOasisRules.RiteVerdict.NOT_WATER, SpiritOasisRules.riteVerdict(false, false, true, false));
        assertEquals(SpiritOasisRules.RiteVerdict.BLOODBENDER, SpiritOasisRules.riteVerdict(true, true, true, false));
        assertEquals(SpiritOasisRules.RiteVerdict.NEEDS_HEALING, SpiritOasisRules.riteVerdict(true, false, false, false));
        assertEquals(SpiritOasisRules.RiteVerdict.ALREADY_MASTERED, SpiritOasisRules.riteVerdict(true, false, true, true));
    }

    @Test
    void theBlessingAndTheRiteAreTimeBounded() {
        assertEquals(1000L + SpiritOasisRules.BLESSING_TICKS, SpiritOasisRules.blessingUntil(1000L));
        assertEquals(9000L, SpiritOasisRules.ticksUntilDawn(FULL_MOON_NIGHT));
        assertEquals(0L, SpiritOasisRules.ticksUntilDawn(FULL_MOON_NOON));
    }
}
```

Run: `./gradlew test --tests 'com.avatarbending.core.water.SpiritOasisRulesTest' --console=plain`
Expected: FAIL — `cannot find symbol: class SpiritOasisRules`.

- [ ] **Step 2: Implement it (pure; LunarCalendar is Plan A's pure class)**

`src/main/java/com/avatarbending/core/water/SpiritOasisRules.java`:

```java
package com.avatarbending.core.water;

/**
 * The Spirit Oasis rules (water spec 2.2 part two and section 6). Pure.
 *
 * <p>Canon: "during each full moon, the tribe makes an offering to the spirits in thanks for
 * their protection by placing food and objects beneath the oasis gate." The offering is a
 * repeatable ritual that grants a temporary lunar blessing; for an eligible student it also arms
 * the master's rite, which Plan D's phase_change_counter completes.
 */
public final class SpiritOasisRules {

    /** The lunar blessing lasts half a day (ruling C-14). */
    public static final long BLESSING_TICKS = 12000L;

    public enum RiteVerdict { ARMED, NOT_WATER, BLOODBENDER, NEEDS_HEALING, ALREADY_MASTERED }

    private SpiritOasisRules() {}

    /** Offerings are accepted only on a full-moon night. */
    public static boolean acceptsOffering(long dayTime) {
        return LunarCalendar.isFullMoonNight(dayTime);
    }

    public static long blessingUntil(long gameTime) {
        return gameTime + BLESSING_TICKS;
    }

    /**
     * Ruling P-6: the rite needs healing learned and not a bloodbender; it teaches phase_change,
     * so a bender who already has it gains nothing more.
     */
    public static RiteVerdict riteVerdict(boolean water, boolean bloodbender, boolean learnedHealing,
                                          boolean learnedPhaseChange) {
        if (!water) return RiteVerdict.NOT_WATER;
        if (bloodbender) return RiteVerdict.BLOODBENDER;
        if (learnedPhaseChange) return RiteVerdict.ALREADY_MASTERED;
        if (!learnedHealing) return RiteVerdict.NEEDS_HEALING;
        return RiteVerdict.ARMED;
    }

    /** Ticks left until dawn (time of day 23000) on a night; 0 by day. The rite expires at dawn. */
    public static long ticksUntilDawn(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return (t >= 13000L && t < 23000L) ? 23000L - t : 0L;
    }
}
```

Run Step 1's command: 3 tests pass. Break it: make `acceptsOffering` return `true`. Expected:
`offeringsNeedAFullMoonNight()` FAILS. Restore; green.

- [ ] **Step 3: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/SpiritOasisGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.entity.water.SpiritKoi;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.worldgen.water.HealingHutTrial;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Plan C Task 5: the Spirit Oasis -- offering, lunar blessing, rite arming, the rite's completion
 * seam for Plan D, and the koi-harm eclipse -- through the real threshold block and koi entity.
 *
 * <p>These tests set the level's day time, which every test in a batch shares, so each one that
 * does runs in its own batch. Times: day 8 is a full moon (phase 0); day 2 is not. Time of day
 * 14000 is night and outside D8's eclipse window (16000-20000), whatever the eclipse schedule.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpiritOasisGameTests {

    static final int FULL_MOON_NIGHT = 8 * 24000 + 14000;
    static final int OTHER_NIGHT = 2 * 24000 + 14000;
    static final int FULL_MOON_NOON = 8 * 24000 + 6000;
    private static final BlockPos THRESHOLD = new BlockPos(5, 1, 5);

    private SpiritOasisGameTests() {}

    private static ServerPlayer healerHolding(GameTestHelper helper, ItemStack offering) {
        ServerPlayer player = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER, HealingHutTrial.HEALING_ID);
        player.setItemInHand(InteractionHand.MAIN_HAND, offering);
        return player;
    }

    private static void placeThreshold(GameTestHelper helper) {
        WaterWorldTestSupport.floor(helper, 12, 12, Blocks.GRASS_BLOCK);
        helper.setBlock(THRESHOLD, WaterBlocks.MOON_GATE_THRESHOLD.get());
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_moon_offering_full")
    public static void fullMoonOfferingBlessesAndArmsTheRite(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NIGHT);
        placeThreshold(helper);
        ItemStack offering = new ItemStack(Items.COOKED_COD);
        ServerPlayer player = healerHolding(helper, offering);
        helper.useBlock(THRESHOLD, player);
        long now = helper.getLevel().getGameTime();
        WaterProfile profile = WaterProfiles.get(player);
        helper.assertTrue(offering.isEmpty(), "the offering is placed beneath the gate (consumed)");
        helper.assertTrue(profile.hasOasisBlessing(now), "a full-moon offering grants the lunar blessing");
        helper.assertTrue(WaterChiSampler.inputsFor(player).oasisBlessing(),
                "Plan A's chi sampler must see the blessing (contract seam)");
        helper.assertTrue(SpiritOasisRite.isRiteArmed(helper.getLevel(), player),
                "a healer's offering on a full moon arms the rite");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_moon_offering_other_night")
    public static void offeringOnAnotherNightIsRefused(GameTestHelper helper) {
        helper.setDayTime(OTHER_NIGHT);
        placeThreshold(helper);
        ItemStack offering = new ItemStack(Items.COOKED_COD);
        ServerPlayer player = healerHolding(helper, offering);
        helper.useBlock(THRESHOLD, player);
        helper.assertTrue(offering.getCount() == 1, "no offering is taken without a full moon");
        helper.assertFalse(WaterProfiles.get(player).hasOasisBlessing(helper.getLevel().getGameTime()),
                "no blessing without a full moon");
        helper.assertFalse(SpiritOasisRite.isRiteArmed(helper.getLevel(), player), "no rite without a full moon");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_moon_offering_noon")
    public static void offeringByDayIsRefused(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NOON);
        placeThreshold(helper);
        ItemStack offering = new ItemStack(Items.COOKED_COD);
        ServerPlayer player = healerHolding(helper, offering);
        helper.useBlock(THRESHOLD, player);
        helper.assertTrue(offering.getCount() == 1, "the full moon must be up: no offering by day");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_moon_rite_counter")
    public static void completeCounterTeachesPhaseChangeOnlyWhenArmed(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NIGHT);
        placeThreshold(helper);
        ServerPlayer player = healerHolding(helper, new ItemStack(Items.COOKED_COD));
        SpiritOasisRite.completeCounter(helper.getLevel(), player);
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SpiritOasisRite.PHASE_CHANGE_ID),
                "the counter teaches nothing unless the rite was armed by an offering");
        helper.useBlock(THRESHOLD, player);
        SpiritOasisRite.completeCounter(helper.getLevel(), player);
        helper.assertTrue(WaterWorldTestSupport.state(player).hasLearned(SpiritOasisRite.PHASE_CHANGE_ID),
                "Pakku's counter during an armed rite teaches Phase Change");
        helper.assertFalse(SpiritOasisRite.isRiteArmed(helper.getLevel(), player), "the rite is spent");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_moon_rite_bloodbender")
    public static void aBloodbendersOfferingNeverArmsTheRite(GameTestHelper helper) {
        helper.setDayTime(FULL_MOON_NIGHT);
        placeThreshold(helper);
        ServerPlayer player = healerHolding(helper, new ItemStack(Items.COOKED_COD));
        WaterWorldTestSupport.markBloodbender(player);
        helper.useBlock(THRESHOLD, player);
        helper.assertFalse(SpiritOasisRite.isRiteArmed(helper.getLevel(), player),
                "the master never completes a bloodbender's training (spec 2.3, ruling P-6)");
        helper.assertTrue(WaterProfiles.get(player).hasOasisBlessing(helper.getLevel().getGameTime()),
                "the spirits' blessing itself is for anyone who makes the offering");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_moon_koi")
    public static void harmingAKoiStripsWaterbendingUntilTheNextFullMoon(GameTestHelper helper) {
        helper.setDayTime(OTHER_NIGHT);
        WaterWorldTestSupport.floor(helper, 12, 12, Blocks.STONE);
        SpiritKoi koi = helper.spawn(WaterEntities.SPIRIT_KOI.get(), new BlockPos(5, 1, 5));
        ServerPlayer player = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        boolean hurt = koi.hurt(helper.getLevel().damageSources().playerAttack(player), 4.0f);
        WaterProfile profile = WaterProfiles.get(player);
        long expected = LunarEclipseSchedule.nextFullMoonDay(OTHER_NIGHT);
        helper.assertFalse(hurt, "the spirit itself cannot be hurt by mortal hands");
        helper.assertTrue(koi.isAlive(), "the koi lives");
        helper.assertTrue(profile.getEclipseStrippedUntilDay() == expected,
                "stripped until the next full moon (day " + expected + "), got " + profile.getEclipseStrippedUntilDay());
        helper.assertTrue(WaterChiSampler.inputsFor(player).eclipseStripped(),
                "Plan A's chi sampler must see the local eclipse (contract seam)");
        helper.setDayTime((int) (expected * 24000L + 14000L));
        helper.assertFalse(WaterChiSampler.inputsFor(player).eclipseStripped(),
                "waterbending returns with the next full moon");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = 120)
    public static void theKoiCircleThePond(GameTestHelper helper) {
        WaterWorldTestSupport.floor(helper, 16, 16, Blocks.STONE);
        SpiritKoi koi = helper.spawn(WaterEntities.SPIRIT_KOI.get(), new BlockPos(8, 1, 8));
        koi.setCircle(3.0f, 0f);
        helper.runAfterDelay(40, () -> {
            Vec3 center = koi.center();
            helper.assertTrue(center != null, "the koi remembers its spawn point as the centre");
            double r = Math.hypot(koi.getX() - center.x, koi.getZ() - center.z);
            helper.assertTrue(Math.abs(r - 3.0) < 0.3, "the koi circles at its radius, got " + r);
            Vec3 before = koi.position();
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(koi.position().distanceTo(before) > 0.5, "the koi keeps moving round the pond");
                helper.succeed();
            });
        });
    }
}
```

`compileJava` FAILS — `cannot find symbol: class SpiritKoi` / `SpiritOasisRite`.

- [ ] **Step 4: Write the rite**

`src/main/java/com/avatarbending/worldgen/water/SpiritOasisRite.java`:

```java
package com.avatarbending.worldgen.water;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.SpiritOasisRules;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Spirit Oasis rite (water spec 2.2 part two, section 6). Architecture contract seam:
 * {@link #isRiteArmed} and {@link #completeCounter} -- Plan D's {@code phase_change_counter}
 * calls {@code completeCounter} when it seizes the rite stream, and that grants Phase Change.
 *
 * <ul>
 *   <li>An offering beneath the moon gate on a full-moon night grants the temporary lunar
 *       blessing to anyone (a repeatable ritual), and arms the rite for an eligible student
 *       (water, healing learned, not a bloodbender -- ruling P-6).</li>
 *   <li>Harming Tui or La triggers a local lunar eclipse on the offender: waterbending is
 *       stripped until the next full moon (canon: what happened when Zhao killed Tui).</li>
 * </ul>
 * Armed rites are kept in memory until dawn (ruling C-6).
 */
public final class SpiritOasisRite {

    public static final String PHASE_CHANGE_ID = "avatarbending:phase_change";
    public static final String HEALING_ID = HealingHutTrial.HEALING_ID;

    private record Armed(ResourceKey<Level> dimension, long expiresAt) {}

    private static final Map<UUID, Armed> ARMED = new HashMap<>();

    private SpiritOasisRite() {}

    /** Returns true when the offering was accepted (and one item consumed). */
    public static boolean onOffering(ServerLevel level, BlockPos threshold, ServerPlayer player, ItemStack offering) {
        if (offering.isEmpty()) {
            WaterTrials.say(player, "offering_empty_hand");
            return false;
        }
        if (!SpiritOasisRules.acceptsOffering(level.getDayTime())) {
            WaterTrials.say(player, "offering_not_full_moon");
            return false;
        }
        offering.shrink(1);
        WaterProfile profile = WaterProfiles.get(player);
        profile.setOasisBlessingUntil(SpiritOasisRules.blessingUntil(level.getGameTime()));
        WaterProfiles.save(player, profile);
        level.sendParticles(ParticleTypes.GLOW, threshold.getX() + 0.5, threshold.getY() + 1.0,
                threshold.getZ() + 0.5, 20, 0.4, 0.6, 0.4, 0.02);
        WaterTrials.play(level, threshold, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f);
        WaterTrials.say(player, "offering_blessed");

        switch (verdict(player, profile)) {
            case ARMED -> {
                armFor(level, player);
                WaterTrials.say(player, "rite_armed");
            }
            case BLOODBENDER -> WaterTrials.say(player, "rite_refuses_bloodbender");
            case NEEDS_HEALING -> WaterTrials.say(player, "rite_needs_healing");
            default -> { }
        }
        return true;
    }

    /**
     * Arms the rite without an offering item, for an eligible player on a full-moon night; returns
     * whether the rite is now armed. The offering calls the same rules; Plan D's rite GameTests
     * call this directly (its plan names {@code arm(ServerLevel, ServerPlayer)}).
     */
    public static boolean arm(ServerLevel level, ServerPlayer player) {
        if (!SpiritOasisRules.acceptsOffering(level.getDayTime())) return false;
        if (verdict(player, WaterProfiles.get(player)) != SpiritOasisRules.RiteVerdict.ARMED) return false;
        armFor(level, player);
        return true;
    }

    private static SpiritOasisRules.RiteVerdict verdict(ServerPlayer player, WaterProfile profile) {
        BenderState state = WaterTrials.state(player);
        boolean water = state != null && state.getElement() == Element.WATER;
        return SpiritOasisRules.riteVerdict(water, profile.isBloodbender(),
                water && state.hasLearned(HEALING_ID), water && state.hasLearned(PHASE_CHANGE_ID));
    }

    private static void armFor(ServerLevel level, ServerPlayer player) {
        ARMED.put(player.getUUID(), new Armed(level.dimension(),
                level.getGameTime() + SpiritOasisRules.ticksUntilDawn(level.getDayTime())));
    }

    /** True while the player's rite is armed: same dimension, before dawn, still a full-moon night. */
    public static boolean isRiteArmed(ServerLevel level, ServerPlayer player) {
        Armed armed = ARMED.get(player.getUUID());
        if (armed == null) return false;
        if (!armed.dimension().equals(level.dimension())) return false;
        if (level.getGameTime() >= armed.expiresAt() || !LunarCalendar.isFullMoonNight(level.getDayTime())) {
            ARMED.remove(player.getUUID());
            return false;
        }
        return true;
    }

    /** Plan D's phase_change_counter calls this when it seizes the rite stream: grants Phase Change. */
    public static void completeCounter(ServerLevel level, ServerPlayer player) {
        if (!isRiteArmed(level, player)) return;
        ARMED.remove(player.getUUID());
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        if (state.learn(PHASE_CHANGE_ID, Element.WATER, MasteryTier.MASTER) != BenderState.LearnResult.LEARNED) return;
        BenderCapability.sync(player);
        WaterTrials.play(level, player.blockPosition(),
                WaterTrials.waterSound("full_moon", SoundEvents.BEACON_ACTIVATE), 1.0f);
        WaterTrials.say(player, "rite_complete");
    }

    /** Tui or La was harmed by {@code player}: a local lunar eclipse until the next full moon. */
    public static void onKoiHarmed(ServerLevel level, ServerPlayer player) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setEclipseStrippedUntilDay(LunarEclipseSchedule.nextFullMoonDay(level.getDayTime()));
        WaterProfiles.save(player, profile);
        ARMED.remove(player.getUUID());
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0));
        WaterTrials.play(level, player.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.6f);
        WaterTrials.say(player, "koi_harmed");
    }
}
```

- [ ] **Step 5: Write the offering stone**

`src/main/java/com/avatarbending/block/water/MoonGateThresholdBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The offering stone beneath the Spirit Oasis moon gate (water spec 2.2 / 6: "the tribe makes
 * an offering to the spirits ... by placing food and objects beneath the oasis gate"). Using it
 * with an item in hand on a full-moon night makes the offering.
 */
public class MoonGateThresholdBlock extends Block {

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public MoonGateThresholdBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            SpiritOasisRite.onOffering(serverLevel, pos, serverPlayer, serverPlayer.getItemInHand(hand));
        }
        return InteractionResult.CONSUME;
    }
}
```

- [ ] **Step 6: Write Tui and La**

`src/main/java/com/avatarbending/entity/water/SpiritKoi.java`:

```java
package com.avatarbending.entity.water;

import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Tui and La, the moon and ocean spirits, as koi circling the Spirit Oasis pond (water spec
 * section 3: "Tui white with a black forehead marking, La black with a white marking ... two
 * custom koi entities on a fixed circling path").
 *
 * <p>The circle's centre is the koi's spawn point, remembered on its first tick -- the oasis
 * template spawns both fish at the pond's centre, so the path survives any template rotation.
 * Harm from a player triggers {@link SpiritOasisRite#onKoiHarmed}; the spirit itself cannot be
 * killed by mortal hands (only {@code /kill} and the void remove it -- ruling C-10).
 */
public class SpiritKoi extends WaterAnimal {

    public static final int TUI = 0;
    public static final int LA = 1;
    /** Radians per tick: one lap in about six seconds. */
    public static final double ANGULAR_SPEED = 0.05;

    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(SpiritKoi.class, EntityDataSerializers.INT);

    private float radius = 2.5f;
    private float phase = 0f;
    private Vec3 center;

    public SpiritKoi(EntityType<? extends SpiritKoi> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, TUI);
    }

    public int getVariant() { return entityData.get(VARIANT); }

    public void setVariant(int variant) { entityData.set(VARIANT, variant == LA ? LA : TUI); }

    public void setCircle(float radius, float phase) {
        this.radius = radius;
        this.phase = phase;
    }

    public Vec3 center() { return center; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (center == null) center = position();
        double angle = phase + tickCount * ANGULAR_SPEED;
        setPos(center.x + radius * Math.cos(angle), center.y, center.z + radius * Math.sin(angle));
        setDeltaMovement(Vec3.ZERO);
        // Minecraft yaw faces (-sin, cos); the circle's tangent at angle a is (-sin a, cos a).
        float yaw = (float) Math.toDegrees(angle);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return super.hurt(source, amount);
        }
        if (!level().isClientSide && level() instanceof ServerLevel serverLevel
                && source.getEntity() instanceof ServerPlayer player) {
            SpiritOasisRite.onKoiHarmed(serverLevel, player);
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean requiresCustomPersistence() { return true; }

    @Override
    public boolean canBeLeashed(Player player) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        tag.putFloat("Radius", radius);
        tag.putFloat("Phase", phase);
        if (center != null) {
            tag.putDouble("CenterX", center.x);
            tag.putDouble("CenterY", center.y);
            tag.putDouble("CenterZ", center.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        if (tag.contains("Radius")) radius = Math.max(0.5f, Math.min(8f, tag.getFloat("Radius")));
        if (tag.contains("Phase")) phase = tag.getFloat("Phase");
        if (tag.contains("CenterX")) {
            center = new Vec3(tag.getDouble("CenterX"), tag.getDouble("CenterY"), tag.getDouble("CenterZ"));
        }
    }
}
```

`src/main/java/com/avatarbending/entity/water/WaterWorldEntityEvents.java`:

```java
package com.avatarbending.entity.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterEntities;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Attributes for Plan C's living entities (the spirit koi). Mod bus. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WaterWorldEntityEvents {

    private WaterWorldEntityEvents() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(WaterEntities.SPIRIT_KOI.get(), SpiritKoi.createAttributes().build());
    }
}
```

`src/main/java/com/avatarbending/client/water/SpiritKoiRenderer.java`:

```java
package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.water.SpiritKoi;
import net.minecraft.client.model.CodModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Tui and La on vanilla's cod model, with their own white/black textures (CodModel UV layout). */
public class SpiritKoiRenderer extends MobRenderer<SpiritKoi, CodModel<SpiritKoi>> {

    private static final ResourceLocation TUI =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/water_spirit_koi_tui.png");
    private static final ResourceLocation LA =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/water_spirit_koi_la.png");

    public SpiritKoiRenderer(EntityRendererProvider.Context context) {
        super(context, new CodModel<>(context.bakeLayer(ModelLayers.COD)), 0.2f);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritKoi koi) {
        return koi.getVariant() == SpiritKoi.LA ? LA : TUI;
    }
}
```

`src/main/java/com/avatarbending/client/water/WaterWorldClientSetup.java`:

```java
package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Plan C's client registrations, in their own subscriber so Plan B's WaterClientSetup is never
 * edited (ruling C-19). Client-only; nothing server-side references this package.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterWorldClientSetup {

    private WaterWorldClientSetup() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WaterEntities.SPIRIT_KOI.get(), SpiritKoiRenderer::new);
    }
}
```

(The textures `water_spirit_koi_tui.png` / `_la.png` were generated in Task 2 on CodModel's UV
layout, verified from the jar: head `texOffs(11, 0)`, box 2x4x3.)

- [ ] **Step 7: Register them**

`WaterEntities.java` — imports `com.avatarbending.entity.water.SpiritKoi`,
`net.minecraft.world.entity.MobCategory`, `net.minecraftforge.registries.RegistryObject`
(skip any present); append:

```java
    // ---- Plan C, Task 5: Tui and La ----
    public static final RegistryObject<EntityType<SpiritKoi>> SPIRIT_KOI = ENTITIES.register("spirit_koi",
            () -> EntityType.Builder.<SpiritKoi>of(SpiritKoi::new, MobCategory.WATER_AMBIENT)
                    .sized(0.5f, 0.3f).clientTrackingRange(8).build("avatarbending:spirit_koi"));
```

`WaterBlocks.java` — import `com.avatarbending.block.water.MoonGateThresholdBlock`; append:

```java
    // ---- Plan C, Task 5: the Spirit Oasis ----
    public static final RegistryObject<Block> MOON_GATE_THRESHOLD = BLOCKS.register("moon_gate_threshold",
            () -> new MoonGateThresholdBlock(fixture(MapColor.QUARTZ, SoundType.STONE).noOcclusion()));
```

`WaterItems.java` — append:

```java
    public static final RegistryObject<Item> MOON_GATE_THRESHOLD_ITEM = worldBlockItem("moon_gate_threshold", WaterBlocks.MOON_GATE_THRESHOLD);
```

- [ ] **Step 8: Lang entries**

```json
  "block.avatarbending.moon_gate_threshold": "Offering Stone of the Moon Gate",
  "entity.avatarbending.spirit_koi": "Spirit Koi",
  "message.avatarbending.offering_blessed": "Tui and La circle closer. The moon's blessing settles on you.",
  "message.avatarbending.offering_not_full_moon": "The spirits accept offerings beneath a full moon.",
  "message.avatarbending.offering_empty_hand": "Hold your offering -- food, or something you value -- beneath the gate.",
  "message.avatarbending.rite_armed": "The master is waiting in the oasis: \"Now show me the counter. Deflect my stream, freeze it, and ride it past me.\"",
  "message.avatarbending.rite_needs_healing": "The master: \"First learn to heal. Then come back beneath a full moon.\"",
  "message.avatarbending.rite_refuses_bloodbender": "The master will not complete the training of one who bends blood.",
  "message.avatarbending.rite_complete": "Deflect, freeze, slide: three states of water in one breath. You have learned Phase Change.",
  "message.avatarbending.koi_harmed": "The moon goes dark for you. Your waterbending is gone until the next full moon."
```

Validate the JSON.

- [ ] **Step 9: Run the GameTests; prove the rules can fail**

Run `runGameTestServer`. Expected: `All <N> required tests passed :)`, including
`fullmoonofferingblessesandarmstherite`, `offeringonanothernightisrefused`,
`offeringbydayisrefused`, `completecounterteachesphasechangeonlywhenarmed`,
`abloodbendersofferingneverarmstherite`, `harmingakoistripswaterbendinguntilthenextfullmoon`,
`thekoicirclethepond`.

Break it: in `SpiritKoi.hurt`, delete the `SpiritOasisRite.onKoiHarmed(...)` call. Expected:
`harmingakoistripswaterbendinguntilthenextfullmoon` FAILS. Restore.
Break it again: in `SpiritOasisRite.onOffering`, delete the `acceptsOffering` early return.
Expected: `offeringonanothernightisrefused` and `offeringbydayisrefused` FAIL. Restore; green.

If `harmingakoistrips...` fails only on its **last** assertion ("waterbending returns with the
next full moon"), that is a contract mismatch in Plan A's `WaterProfile.isStripped` /
`nextFullMoonDay` semantics, not in this task: record it in the ledger and hand it to the
controller rather than patching Plan A's classes.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/SpiritOasisRules.java src/test/java/com/avatarbending/core/water/SpiritOasisRulesTest.java \
  src/main/java/com/avatarbending/worldgen/water/SpiritOasisRite.java src/main/java/com/avatarbending/block/water/MoonGateThresholdBlock.java \
  src/main/java/com/avatarbending/entity/water/SpiritKoi.java src/main/java/com/avatarbending/entity/water/WaterWorldEntityEvents.java \
  src/main/java/com/avatarbending/client/water/SpiritKoiRenderer.java src/main/java/com/avatarbending/client/water/WaterWorldClientSetup.java \
  src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/registry/WaterBlocks.java \
  src/main/java/com/avatarbending/registry/WaterItems.java \
  src/main/java/com/avatarbending/gametest/water/SpiritOasisGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-world): Spirit Oasis offering, lunar blessing, rite arming and the koi eclipse

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 6: The canal lock — `WaterBendingTarget`, the lock stone and its gates

Water spec section 3: "a sealed chamber with a lower and upper gate. A boat enters, the gate
closes, and the water level rises — no redstone. Opening it is a bending-only interaction: it
responds to a water ability being cast at the lock stone. Non-benders cannot enter the city by
water." Spec 2.3: the canal locks refuse a bloodbender. Ruling P-8: the lock ships. Ruling C-16:
three layers at 10 ticks, 3x3 gates. The contract seam `WaterBendingTarget` is defined here; Plan D
calls it when a water ability hits the stone.

**Files:**
- Create: `src/main/java/com/avatarbending/block/water/WaterBendingTarget.java`
- Create: `src/main/java/com/avatarbending/core/water/CanalLockGeometry.java`, `CanalLockCycle.java`
- Test: `src/test/java/com/avatarbending/core/water/CanalLockCycleTest.java`
- Create: `src/main/java/com/avatarbending/block/water/CanalLockStoneBlock.java`
- Modify: `WaterBlocks.java`, `WaterItems.java`, `en_us.json` (append)
- Test: `src/main/java/com/avatarbending/gametest/water/CanalLockGameTests.java`

**Interfaces:**
- Consumes: `WaterPhase` (A); `WaterProfiles` (A); `WaterTrials` (Task 3); `WaterFacingBlock`, `WaterBlocks.fixture` (Task 2).
- Produces:
  - **Contract seam:** `block/water/WaterBendingTarget` — `void onWaterBending(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase)`.
  - `CanalLockGeometry`: `HALF_LENGTH` 3, `WIDTH` 3, `GATE_OFFSET` 4, `LAYERS` 3, `FLOOR_DY` -4, `LOW_SURFACE_DY` -1, `HIGH_SURFACE_DY` 2; `record Cell(int along, int inward, int up)`; `layer(int)`, `gate(boolean upper)`.
  - `CanalLockCycle`: `STEP_TICKS` 10; `Stage {LOW, RISING, HIGH, FALLING}`; `Action {NONE, FILL_LAYER, DRAIN_LAYER, OPEN_UPPER, OPEN_LOWER}`; `record Step(Stage stage, int level, Action action, int layer)`; `onBend(Stage)`, `step(Stage, int)`, `moving(Stage)`.
  - `CanalLockStoneBlock implements WaterBendingTarget`: `STAGE` (`EnumProperty<CanalLockStoneBlock.Stage>`: `low`, `rising`, `high`, `falling`), `LEVEL` (0..3), `static BlockPos cellPos(BlockPos stone, Direction facing, CanalLockGeometry.Cell)`.
  - `WaterBlocks.CANAL_LOCK_STONE`, `CANAL_LOCK_GATE`; ids `avatarbending:canal_lock_stone[facing,stage,level]`, `avatarbending:canal_lock_gate`.
  - `CanalLockGameTests.rel(...)`, `assertHigh(helper, stone, facing)` — reused in Task 8.

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/water/CanalLockCycleTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CanalLockCycleTest {

    @Test
    void aBendStartsTheRiseFromLowAndTheFallFromHigh() {
        assertEquals(CanalLockCycle.Stage.RISING, CanalLockCycle.onBend(CanalLockCycle.Stage.LOW));
        assertEquals(CanalLockCycle.Stage.FALLING, CanalLockCycle.onBend(CanalLockCycle.Stage.HIGH));
        assertEquals(CanalLockCycle.Stage.RISING, CanalLockCycle.onBend(CanalLockCycle.Stage.RISING));
        assertEquals(CanalLockCycle.Stage.FALLING, CanalLockCycle.onBend(CanalLockCycle.Stage.FALLING));
    }

    @Test
    void theRiseFillsEachLayerBottomUpThenOpensTheUpperGate() {
        CanalLockCycle.Stage stage = CanalLockCycle.Stage.RISING;
        int level = 0;
        for (int expected = 0; expected < CanalLockGeometry.LAYERS; expected++) {
            CanalLockCycle.Step step = CanalLockCycle.step(stage, level);
            assertEquals(CanalLockCycle.Action.FILL_LAYER, step.action());
            assertEquals(expected, step.layer());
            stage = step.stage();
            level = step.level();
        }
        CanalLockCycle.Step open = CanalLockCycle.step(stage, level);
        assertEquals(CanalLockCycle.Action.OPEN_UPPER, open.action());
        assertEquals(CanalLockCycle.Stage.HIGH, open.stage());
        assertFalse(CanalLockCycle.moving(open.stage()));
    }

    @Test
    void theFallDrainsTopDownThenOpensTheLowerGate() {
        CanalLockCycle.Stage stage = CanalLockCycle.Stage.FALLING;
        int level = CanalLockGeometry.LAYERS;
        for (int expected = CanalLockGeometry.LAYERS - 1; expected >= 0; expected--) {
            CanalLockCycle.Step step = CanalLockCycle.step(stage, level);
            assertEquals(CanalLockCycle.Action.DRAIN_LAYER, step.action());
            assertEquals(expected, step.layer());
            stage = step.stage();
            level = step.level();
        }
        CanalLockCycle.Step open = CanalLockCycle.step(stage, level);
        assertEquals(CanalLockCycle.Action.OPEN_LOWER, open.action());
        assertEquals(CanalLockCycle.Stage.LOW, open.stage());
    }

    @Test
    void restingStagesDoNothing() {
        assertEquals(CanalLockCycle.Action.NONE, CanalLockCycle.step(CanalLockCycle.Stage.LOW, 0).action());
        assertEquals(CanalLockCycle.Action.NONE, CanalLockCycle.step(CanalLockCycle.Stage.HIGH, 3).action());
    }

    @Test
    void layersCoverTheWholeChamberAndGatesSitAtItsEnds() {
        Set<CanalLockGeometry.Cell> all = new HashSet<>();
        for (int layer = 0; layer < CanalLockGeometry.LAYERS; layer++) {
            all.addAll(CanalLockGeometry.layer(layer));
        }
        assertEquals(7 * 3 * 3, all.size());
        assertTrue(CanalLockGeometry.gate(true).stream().allMatch(c -> c.along() == 4));
        assertTrue(CanalLockGeometry.gate(false).stream().allMatch(c -> c.along() == -4));
        assertEquals(9, CanalLockGeometry.gate(true).size());
        assertEquals(CanalLockGeometry.HIGH_SURFACE_DY, CanalLockGeometry.LAYERS - 1);
    }
}
```

Run: `./gradlew test --tests 'com.avatarbending.core.water.CanalLockCycleTest' --console=plain`
Expected: FAIL — `cannot find symbol: class CanalLockCycle`.

- [ ] **Step 2: Implement the geometry and the cycle (pure)**

`src/main/java/com/avatarbending/core/water/CanalLockGeometry.java`:

```java
package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.List;

/**
 * The canal lock chamber, in lock-local coordinates (water spec section 3; ruling P-8). Pure.
 * {@code build_scripts/water/canal_lock.py} mirrors these constants; the GameTest on the real
 * {@code pieces/canal_lock} template fails if the two ever drift.
 *
 * <pre>
 *   along  a : chamber -3..3, lower gate -4, upper gate +4   (the stone's facing.getClockWise())
 *   inward w : 0 the stone's wall, 1..3 the chamber, 4 the far wall (facing.getOpposite())
 *   up     dy: floor -4, low surface -1, the rise fills 0, 1, 2 (high surface +2)
 * </pre>
 */
public final class CanalLockGeometry {

    public static final int HALF_LENGTH = 3;
    public static final int WIDTH = 3;
    public static final int GATE_OFFSET = 4;
    public static final int LAYERS = 3;
    public static final int FLOOR_DY = -4;
    public static final int LOW_SURFACE_DY = -1;
    public static final int HIGH_SURFACE_DY = 2;

    public record Cell(int along, int inward, int up) {}

    private CanalLockGeometry() {}

    /** The chamber cells the rise fills at height {@code layer} (0..LAYERS-1). */
    public static List<Cell> layer(int layer) {
        if (layer < 0 || layer >= LAYERS) throw new IllegalArgumentException("layer " + layer);
        List<Cell> cells = new ArrayList<>();
        for (int a = -HALF_LENGTH; a <= HALF_LENGTH; a++) {
            for (int w = 1; w <= WIDTH; w++) cells.add(new Cell(a, w, layer));
        }
        return cells;
    }

    /** The gate cells above the low water: lower gate at a = -4, upper gate at a = +4. */
    public static List<Cell> gate(boolean upper) {
        int a = upper ? GATE_OFFSET : -GATE_OFFSET;
        List<Cell> cells = new ArrayList<>();
        for (int dy = 0; dy < LAYERS; dy++) {
            for (int w = 1; w <= WIDTH; w++) cells.add(new Cell(a, w, dy));
        }
        return cells;
    }
}
```

`src/main/java/com/avatarbending/core/water/CanalLockCycle.java`:

```java
package com.avatarbending.core.water;

/**
 * The canal lock's cycle (water spec section 3): "A boat enters, the gate closes, and the water
 * level rises -- no redstone. Opening it is a bending-only interaction." Pure.
 *
 * <p>LOW (lower gate open) --bend--> RISING: the lower gate closes, then one layer fills per step
 * until {@link CanalLockGeometry#LAYERS} are full, then the upper gate opens: HIGH. HIGH --bend-->
 * FALLING: the upper gate closes, one layer drains per step, then the lower gate opens: LOW.
 * A bend while the water is moving does nothing.
 */
public final class CanalLockCycle {

    /** One layer every half second. */
    public static final int STEP_TICKS = 10;

    public enum Stage { LOW, RISING, HIGH, FALLING }

    public enum Action { NONE, FILL_LAYER, DRAIN_LAYER, OPEN_UPPER, OPEN_LOWER }

    /** What one scheduled step does, and the stone's stage and level afterwards. */
    public record Step(Stage stage, int level, Action action, int layer) {}

    private CanalLockCycle() {}

    /** The stage a bend moves the lock into; unchanged while the water is already moving. */
    public static Stage onBend(Stage stage) {
        return switch (stage) {
            case LOW -> Stage.RISING;
            case HIGH -> Stage.FALLING;
            default -> stage;
        };
    }

    /** One scheduled step from ({@code stage}, {@code level} = layers currently risen). */
    public static Step step(Stage stage, int level) {
        switch (stage) {
            case RISING:
                if (level < CanalLockGeometry.LAYERS) {
                    return new Step(Stage.RISING, level + 1, Action.FILL_LAYER, level);
                }
                return new Step(Stage.HIGH, level, Action.OPEN_UPPER, -1);
            case FALLING:
                if (level > 0) {
                    return new Step(Stage.FALLING, level - 1, Action.DRAIN_LAYER, level - 1);
                }
                return new Step(Stage.LOW, 0, Action.OPEN_LOWER, -1);
            default:
                return new Step(stage, level, Action.NONE, -1);
        }
    }

    /** True while scheduled steps must keep coming. */
    public static boolean moving(Stage stage) {
        return stage == Stage.RISING || stage == Stage.FALLING;
    }
}
```

Run Step 1's command: 5 tests pass. Break it: in `step`, change the RISING branch's
`new Step(Stage.RISING, level + 1, Action.FILL_LAYER, level)` to `..., level + 1)` (wrong layer).
Expected: `theRiseFillsEachLayerBottomUpThenOpensTheUpperGate()` FAILS. Restore; green.

- [ ] **Step 3: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/CanalLockGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.CanalLockStoneBlock;
import com.avatarbending.block.water.WaterBendingTarget;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.CanalLockGeometry;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.registry.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Plan C Task 6: the canal lock, driven through the {@link WaterBendingTarget} seam exactly as
 * Plan D's WaterWorldEdit will call it. The chamber is built in the arena from
 * {@link CanalLockGeometry}; Task 8 repeats the rise on the real canal_lock template, which is
 * what proves canal_lock.py and the Java geometry agree.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CanalLockGameTests {

    /** Stone facing north: inward = south (+z), along = east (+x). */
    private static final BlockPos STONE = new BlockPos(6, 6, 3);
    private static final Direction FACING = Direction.NORTH;
    /** Three layers at 10 ticks each, plus the gate, plus margin. */
    static final int CYCLE_TICKS = 120;

    private CanalLockGameTests() {}

    static BlockPos rel(BlockPos stone, Direction facing, int along, int inward, int up) {
        return CanalLockStoneBlock.cellPos(stone, facing, new CanalLockGeometry.Cell(along, inward, up));
    }

    /** A LOW lock: walls, floor, low water, lower gate open (air), upper gate shut. */
    static void buildChamber(GameTestHelper helper) {
        for (int a = -5; a <= 5; a++) {
            for (int w = 0; w <= 4; w++) {
                helper.setBlock(rel(STONE, FACING, a, w, CanalLockGeometry.FLOOR_DY), Blocks.STONE);
                for (int dy = CanalLockGeometry.FLOOR_DY + 1; dy <= 3; dy++) {
                    boolean wall = w == 0 || w == 4 || Math.abs(a) == 5;
                    if (wall) helper.setBlock(rel(STONE, FACING, a, w, dy), Blocks.STONE);
                    else if (dy <= CanalLockGeometry.LOW_SURFACE_DY) helper.setBlock(rel(STONE, FACING, a, w, dy), Blocks.WATER);
                }
            }
        }
        for (CanalLockGeometry.Cell c : CanalLockGeometry.gate(true)) {
            helper.setBlock(rel(STONE, FACING, c.along(), c.inward(), c.up()), WaterBlocks.CANAL_LOCK_GATE.get());
        }
        helper.setBlock(STONE, WaterBlocks.CANAL_LOCK_STONE.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, FACING));
    }

    static void bend(GameTestHelper helper, BlockPos stoneRel, ServerPlayer bender) {
        BlockState state = helper.getBlockState(stoneRel);
        ((WaterBendingTarget) state.getBlock()).onWaterBending(helper.getLevel(), helper.absolutePos(stoneRel),
                bender, WaterPhase.LIQUID);
    }

    static void assertHigh(GameTestHelper helper, BlockPos stone, Direction facing) {
        helper.assertTrue(helper.getBlockState(stone).getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.HIGH,
                "the lock must come to rest HIGH");
        for (int layer = 0; layer < CanalLockGeometry.LAYERS; layer++) {
            for (CanalLockGeometry.Cell c : CanalLockGeometry.layer(layer)) {
                helper.assertTrue(helper.getBlockState(rel(stone, facing, c.along(), c.inward(), c.up())).is(Blocks.WATER),
                        "the water level must really rise: layer " + layer + " at " + c);
            }
        }
        for (CanalLockGeometry.Cell c : CanalLockGeometry.gate(true)) {
            helper.assertTrue(helper.getBlockState(rel(stone, facing, c.along(), c.inward(), c.up())).is(Blocks.WATER),
                    "the upper gate opens into the upper canal");
        }
        for (CanalLockGeometry.Cell c : CanalLockGeometry.gate(false)) {
            helper.assertTrue(helper.getBlockState(rel(stone, facing, c.along(), c.inward(), c.up()))
                    .is(WaterBlocks.CANAL_LOCK_GATE.get()), "the lower gate closed behind the boat");
        }
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = CYCLE_TICKS)
    public static void canalLockRisesWhenWaterIsBentAtIt(GameTestHelper helper) {
        buildChamber(helper);
        bend(helper, STONE, WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE));
        helper.succeedWhen(() -> assertHigh(helper, STONE, FACING));
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = 2 * CYCLE_TICKS)
    public static void canalLockFallsBackWhenBentAgain(GameTestHelper helper) {
        buildChamber(helper);
        ServerPlayer bender = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        bend(helper, STONE, bender);
        helper.runAfterDelay(CYCLE_TICKS - 20, () -> {
            assertHigh(helper, STONE, FACING);
            bend(helper, STONE, bender);
        });
        helper.runAfterDelay(2 * CYCLE_TICKS - 30, () -> {
            helper.assertTrue(helper.getBlockState(STONE).getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.LOW,
                    "a second bend lowers the lock");
            for (CanalLockGeometry.Cell c : CanalLockGeometry.layer(0)) {
                helper.assertTrue(helper.getBlockState(rel(STONE, FACING, c.along(), c.inward(), c.up())).isAir(),
                        "the risen water drains away");
            }
            for (CanalLockGeometry.Cell c : CanalLockGeometry.gate(false)) {
                helper.assertTrue(helper.getBlockState(rel(STONE, FACING, c.along(), c.inward(), c.up())).isAir(),
                        "the lower gate opens again");
            }
            helper.succeed();
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = CYCLE_TICKS)
    public static void canalLockRefusesABloodbender(GameTestHelper helper) {
        buildChamber(helper);
        ServerPlayer bloodbender = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER);
        WaterWorldTestSupport.markBloodbender(bloodbender);
        bend(helper, STONE, bloodbender);
        helper.runAfterDelay(CYCLE_TICKS - 20, () -> {
            helper.assertTrue(helper.getBlockState(STONE).getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.LOW,
                    "the canal locks refuse to open for a bloodbender (water spec 2.3)");
            for (CanalLockGeometry.Cell c : CanalLockGeometry.layer(0)) {
                helper.assertTrue(helper.getBlockState(rel(STONE, FACING, c.along(), c.inward(), c.up())).isAir(),
                        "no water rose");
            }
            helper.succeed();
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = CYCLE_TICKS)
    public static void canalLockIgnoresANonWaterbender(GameTestHelper helper) {
        buildChamber(helper);
        ServerPlayer firebender = WaterWorldTestSupport.player(helper);
        WaterWorldTestSupport.state(firebender).forceElement(Element.FIRE);
        bend(helper, STONE, firebender);
        helper.runAfterDelay(CYCLE_TICKS - 20, () -> {
            helper.assertTrue(helper.getBlockState(STONE).getValue(CanalLockStoneBlock.STAGE) == CanalLockStoneBlock.Stage.LOW,
                    "only waterbending opens the lock");
            helper.succeed();
        });
    }
}
```

`compileJava` FAILS — `cannot find symbol: class WaterBendingTarget`.

- [ ] **Step 4: Write the seam and the lock stone**

`src/main/java/com/avatarbending/block/water/WaterBendingTarget.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.core.water.WaterPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * A block that responds to waterbending cast at it (architecture contract "Shared seams").
 * Plan D's {@code WaterWorldEdit} calls this on any block implementing it that a water ability
 * hits; Plan C's canal lock stone is the first implementer. Server thread only.
 */
public interface WaterBendingTarget {

    void onWaterBending(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase);
}
```

`src/main/java/com/avatarbending/block/water/CanalLockStoneBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.CanalLockCycle;
import com.avatarbending.core.water.CanalLockGeometry;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.worldgen.water.WaterTrials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.Locale;

/**
 * The canal lock stone of Agna Qel'a (water spec section 3; ruling P-8): "Opening it is a
 * bending-only interaction: it responds to a water ability being cast at the lock stone.
 * Non-benders cannot enter the city by water." Bloodbenders are refused (spec 2.3: "the ice
 * city's canal locks refuse to open").
 *
 * <p>The chamber is found from the stone alone ({@link #cellPos}, geometry in
 * {@link CanalLockGeometry}); its cycle is {@link CanalLockCycle}, one layer per scheduled tick.
 * The only block the bender changes directly is this stone (its stage), so that change goes
 * through snapshot, set, Forge place event with the bender as actor, restore on veto (rules §6);
 * a veto refuses the whole cycle. Chamber cells are only ever air, water or gate blocks and
 * never hold a block entity; nothing drops.
 */
public class CanalLockStoneBlock extends WaterFacingBlock implements WaterBendingTarget {

    public enum Stage implements StringRepresentable {
        LOW, RISING, HIGH, FALLING;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public CanalLockCycle.Stage cycle() { return CanalLockCycle.Stage.valueOf(name()); }

        public static Stage of(CanalLockCycle.Stage stage) { return valueOf(stage.name()); }
    }

    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, CanalLockGeometry.LAYERS);

    public CanalLockStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STAGE, Stage.LOW).setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STAGE, LEVEL);
    }

    /** A chamber cell in the world: inward = away from the carved face, along = its clockwise. */
    public static BlockPos cellPos(BlockPos stone, Direction facing, CanalLockGeometry.Cell cell) {
        return stone.relative(facing.getOpposite(), cell.inward())
                .relative(facing.getClockWise(), cell.along())
                .above(cell.up());
    }

    @Override
    public void onWaterBending(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(this)) return;
        BenderState bending = WaterTrials.state(bender);
        if (bending == null || bending.getElement() != Element.WATER) {
            WaterTrials.say(bender, "lock_needs_waterbender");
            return;
        }
        if (WaterProfiles.get(bender).isBloodbender()) {
            WaterTrials.say(bender, "lock_refuses_bloodbender");
            return;
        }
        Stage stage = state.getValue(STAGE);
        CanalLockCycle.Stage next = CanalLockCycle.onBend(stage.cycle());
        if (next == stage.cycle()) return;
        Direction facing = state.getValue(FACING);
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, state.setValue(STAGE, Stage.of(next)), Block.UPDATE_ALL);
        if (ForgeEventFactory.onBlockPlace(bender, snapshot, facing)) {
            snapshot.restore(true, false);
            WaterTrials.say(bender, "lock_protected");
            return;
        }
        // close the gate on the side the water is leaving
        setGate(level, pos, facing, next == CanalLockCycle.Stage.FALLING, WaterBlocks.CANAL_LOCK_GATE.get().defaultBlockState());
        WaterTrials.play(level, pos, SoundEvents.PLAYER_SPLASH, 0.6f);
        level.scheduleTick(pos, this, CanalLockCycle.STEP_TICKS);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Direction facing = state.getValue(FACING);
        CanalLockCycle.Step step = CanalLockCycle.step(state.getValue(STAGE).cycle(), state.getValue(LEVEL));
        switch (step.action()) {
            case FILL_LAYER -> setLayer(level, pos, facing, step.layer(), Blocks.WATER.defaultBlockState());
            case DRAIN_LAYER -> setLayer(level, pos, facing, step.layer(), Blocks.AIR.defaultBlockState());
            case OPEN_UPPER -> setGate(level, pos, facing, true, Blocks.WATER.defaultBlockState());
            case OPEN_LOWER -> setGate(level, pos, facing, false, Blocks.AIR.defaultBlockState());
            case NONE -> { }
        }
        level.setBlock(pos, state.setValue(STAGE, Stage.of(step.stage())).setValue(LEVEL, step.level()),
                Block.UPDATE_ALL);
        if (step.action() == CanalLockCycle.Action.FILL_LAYER || step.action() == CanalLockCycle.Action.DRAIN_LAYER) {
            WaterTrials.play(level, pos, SoundEvents.BUCKET_EMPTY, 0.7f + 0.1f * step.layer());
        }
        if (CanalLockCycle.moving(step.stage())) level.scheduleTick(pos, this, CanalLockCycle.STEP_TICKS);
    }

    private static void setLayer(ServerLevel level, BlockPos stone, Direction facing, int layer, BlockState to) {
        for (CanalLockGeometry.Cell cell : CanalLockGeometry.layer(layer)) setCell(level, cellPos(stone, facing, cell), to);
    }

    private static void setGate(ServerLevel level, BlockPos stone, Direction facing, boolean upper, BlockState to) {
        for (CanalLockGeometry.Cell cell : CanalLockGeometry.gate(upper)) setCell(level, cellPos(stone, facing, cell), to);
    }

    /** Only air, water and gate cells are ever changed; anything else (or a block entity) is left alone. */
    private static void setCell(ServerLevel level, BlockPos pos, BlockState to) {
        if (level.getBlockEntity(pos) != null) return;
        BlockState current = level.getBlockState(pos);
        boolean ours = current.isAir() || current.is(Blocks.WATER) || current.is(WaterBlocks.CANAL_LOCK_GATE.get());
        if (ours && current != to) level.setBlock(pos, to, Block.UPDATE_ALL);
    }
}
```

- [ ] **Step 5: Register them**

`WaterBlocks.java` — import `com.avatarbending.block.water.CanalLockStoneBlock`; append:

```java
    // ---- Plan C, Task 6: the canal lock ----
    public static final RegistryObject<Block> CANAL_LOCK_STONE = BLOCKS.register("canal_lock_stone",
            () -> new CanalLockStoneBlock(fixture(MapColor.ICE, SoundType.GLASS)));
    public static final RegistryObject<Block> CANAL_LOCK_GATE = BLOCKS.register("canal_lock_gate",
            () -> new Block(fixture(MapColor.ICE, SoundType.GLASS)));
```

`WaterItems.java` — append:

```java
    public static final RegistryObject<Item> CANAL_LOCK_STONE_ITEM = worldBlockItem("canal_lock_stone", WaterBlocks.CANAL_LOCK_STONE);
    public static final RegistryObject<Item> CANAL_LOCK_GATE_ITEM = worldBlockItem("canal_lock_gate", WaterBlocks.CANAL_LOCK_GATE);
```

- [ ] **Step 6: Lang entries**

```json
  "block.avatarbending.canal_lock_stone": "Canal Lock Stone",
  "block.avatarbending.canal_lock_gate": "Canal Lock Gate",
  "message.avatarbending.lock_needs_waterbender": "The lock stone does not move. Only waterbending opens the canals of Agna Qel'a.",
  "message.avatarbending.lock_refuses_bloodbender": "The water in the lock lies still. The city's canals will not open for a bloodbender.",
  "message.avatarbending.lock_protected": "Something protects this place; the lock will not answer you here."
```

Validate the JSON.

- [ ] **Step 7: Run the GameTests; prove the rise and the refusal can fail**

Run `runGameTestServer`. Expected: `All <N> required tests passed :)`, including
`canallockriseswhenwaterisbentatit`, `canallockfallsbackwhenbentagain`,
`canallockrefusesabloodbender`, `canallockignoresanonwaterbender`.

Break it: in `CanalLockStoneBlock.tick`, change the `FILL_LAYER` case to set `Blocks.AIR`.
Expected: `canallockriseswhenwaterisbentatit` FAILS ("the water level must really rise").
Restore. Break it again: delete the `isBloodbender()` block in `onWaterBending`. Expected:
`canallockrefusesabloodbender` FAILS. Restore; green.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/block/water/WaterBendingTarget.java \
  src/main/java/com/avatarbending/core/water/CanalLockGeometry.java src/main/java/com/avatarbending/core/water/CanalLockCycle.java \
  src/test/java/com/avatarbending/core/water/CanalLockCycleTest.java \
  src/main/java/com/avatarbending/block/water/CanalLockStoneBlock.java \
  src/main/java/com/avatarbending/registry/WaterBlocks.java src/main/java/com/avatarbending/registry/WaterItems.java \
  src/main/java/com/avatarbending/gametest/water/CanalLockGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-world): the bending-only canal lock and the WaterBendingTarget seam

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 7: Scrolls, Hama's scroll and its consequences, the config-gated loot condition, the six loot tables

Water spec section 5: the scroll is "ancient, authentic, illustrated with the 24-step Tai Chi
postures; canon price two hundred gold pieces, so it is expensive rare loot". Section 3 "Loot":
Novice scrolls throughout the city and the villages; Adept scrolls in the palace and the armory.
Section 2.3 / ruling P-7: bloodbending comes only from **Hama's scroll**, only in the Fire Nation
prison, learnable only at MASTER tier, and "learning it is permanent and public"; the server flag
`bloodbending.enabled` = false means the scroll never generates and refuses to teach. Rulings
C-3, C-4, C-15.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterScrollCatalog.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterScrollCatalogTest.java`
- Create: `src/main/java/com/avatarbending/item/water/WaterScrollItem.java`
- Create: `src/main/java/com/avatarbending/loot/water/BloodbendingEnabledCondition.java`
- Create: `src/main/java/com/avatarbending/registry/WaterLootConditions.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterRegistries.java` (one line)
- Modify: `WaterItems.java`, `en_us.json` (append)
- Create: `build_scripts/water/generate_water_loot.py`; generated `src/main/resources/data/avatarbending/loot_tables/chests/water/{agna_qela_novice,agna_qela_palace,agna_qela_armory,southern_village,foggy_swamp,fire_nation_prison}.json`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterScrollLootGameTests.java`

**Interfaces:**
- Consumes: `ScrollItem(Properties, String abilityId)` + `abilityId()` (1A); `WaterConfig.BLOODBENDING_ENABLED`, `WaterConfig.bloodbendingEnabled()`, `WaterProfile(s)` (A); Plan B's item ids (table above); `WaterTrials.state` (Task 3).
- Produces:
  - `WaterScrollCatalog`: `BLOODBENDING` (`"bloodbending"`), `all()` (`Map<String, MasteryTier>`, 13 roots), `tierOf(String)`, `ofTier(MasteryTier)`, `trialTaught(String)`, `abilityId(String)`.
  - `WaterScrollItem extends ScrollItem` — `(Properties, String root)`, `root()`.
  - `WaterItems.SCROLL_<ROOT>` for the 12 Novice/Adept roots, `WaterItems.HAMA_SCROLL`; ids `avatarbending:scroll_<root>`, `avatarbending:hama_scroll`.
  - Loot condition type `avatarbending:bloodbending_enabled` (`WaterLootConditions.CONDITIONS`, `BLOODBENDING_ENABLED`).
  - Loot tables `avatarbending:chests/water/<name>` for the six names above — the structure scripts' chests name them.

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/water/WaterScrollCatalogTest.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WaterScrollCatalogTest {

    @Test
    void theNoviceScrollsAreExactlyTheFiveNoviceFamilies() {
        assertEquals(List.of("stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws"),
                WaterScrollCatalog.ofTier(MasteryTier.NOVICE));
    }

    @Test
    void theAdeptScrollsAreTheSevenAdeptFamilies() {
        assertEquals(List.of("water_cloak", "ice_spear", "ice_prison", "ice_sled", "ice_breath",
                "water_spout", "water_rings"), WaterScrollCatalog.ofTier(MasteryTier.ADEPT));
    }

    @Test
    void bloodbendingIsTheOnlyMasterScrollAndTrialMastersHaveNone() {
        assertEquals(List.of("bloodbending"), WaterScrollCatalog.ofTier(MasteryTier.MASTER));
        for (String root : List.of("healing", "phase_change", "plantbending")) {
            assertTrue(WaterScrollCatalog.trialTaught(root));
            assertFalse(WaterScrollCatalog.all().containsKey(root), root);
        }
        assertThrows(IllegalArgumentException.class, () -> WaterScrollCatalog.tierOf("healing"));
    }

    @Test
    void idsAreNamespaced() {
        assertEquals("avatarbending:ice_spear", WaterScrollCatalog.abilityId("ice_spear"));
    }
}
```

Run: `./gradlew test --tests 'com.avatarbending.core.water.WaterScrollCatalogTest' --console=plain`
Expected: FAIL — `cannot find symbol: class WaterScrollCatalog`.

- [ ] **Step 2: Implement it (pure)**

`src/main/java/com/avatarbending/core/water/WaterScrollCatalog.java`:

```java
package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Which water roots have scrolls, and at what tier (architecture contract ability table; water
 * spec section 2). Twelve Novice/Adept roots get a {@code scroll_<root>} item; the three
 * trial-taught masters (healing, phase_change, plantbending) get none; bloodbending's only
 * scroll is Hama's (ruling C-3). Pure: {@link MasteryTier} is the mod's own enum.
 *
 * <p>Ruling C-4: scrolls learn through this table rather than {@code Abilities.REGISTRY}, so they
 * work (and are GameTested) before Plan D registers the abilities. Plan D's abilities must
 * declare the same {@code requiredTier()} as this table.
 */
public final class WaterScrollCatalog {

    public static final String BLOODBENDING = "bloodbending";

    private static final Map<String, MasteryTier> SCROLLS;

    static {
        Map<String, MasteryTier> m = new LinkedHashMap<>();
        m.put("stream_the_water", MasteryTier.NOVICE);
        m.put("water_bullet", MasteryTier.NOVICE);
        m.put("water_whip", MasteryTier.NOVICE);
        m.put("water_shield", MasteryTier.NOVICE);
        m.put("ice_claws", MasteryTier.NOVICE);
        m.put("water_cloak", MasteryTier.ADEPT);
        m.put("ice_spear", MasteryTier.ADEPT);
        m.put("ice_prison", MasteryTier.ADEPT);
        m.put("ice_sled", MasteryTier.ADEPT);
        m.put("ice_breath", MasteryTier.ADEPT);
        m.put("water_spout", MasteryTier.ADEPT);
        m.put("water_rings", MasteryTier.ADEPT);
        m.put(BLOODBENDING, MasteryTier.MASTER);
        SCROLLS = Collections.unmodifiableMap(m);
    }

    private WaterScrollCatalog() {}

    /** Every root that has a scroll, bloodbending included, in contract order. */
    public static Map<String, MasteryTier> all() { return SCROLLS; }

    public static MasteryTier tierOf(String root) {
        MasteryTier tier = SCROLLS.get(root);
        if (tier == null) throw new IllegalArgumentException("no water scroll for " + root);
        return tier;
    }

    public static List<String> ofTier(MasteryTier tier) {
        return SCROLLS.entrySet().stream().filter(e -> e.getValue() == tier)
                .map(Map.Entry::getKey).collect(Collectors.toList());
    }

    /** The masters taught only by trials (healing hut, full-moon rite, banyan elder). */
    public static boolean trialTaught(String root) {
        return root.equals("healing") || root.equals("phase_change") || root.equals("plantbending");
    }

    public static String abilityId(String root) {
        return "avatarbending:" + root;
    }
}
```

Run Step 1's command: 4 tests pass. Break it: change `m.put("ice_spear", MasteryTier.ADEPT);` to
`NOVICE`. Expected: both tier-list tests FAIL. Restore; green.

- [ ] **Step 3: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterScrollLootGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterScrollCatalog;
import com.avatarbending.item.water.WaterScrollItem;
import com.avatarbending.registry.WaterItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan C Task 7: water scrolls, Hama's scroll and its consequences, the config gate, and the
 * six water loot tables. Tests that flip {@code bloodbending.enabled} run in their own batches
 * and always restore it, because the config is server-wide.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterScrollLootGameTests {

    static final List<String> TABLES = List.of("agna_qela_novice", "agna_qela_palace", "agna_qela_armory",
            "southern_village", "foggy_swamp", "fire_nation_prison");

    private WaterScrollLootGameTests() {}

    static ResourceLocation table(String name) {
        return new ResourceLocation(AvatarBending.MODID, "chests/water/" + name);
    }

    static List<ItemStack> roll(GameTestHelper helper, String name) {
        LootTable table = helper.getLevel().getServer().getLootData().getLootTable(table(name));
        return table.getRandomItems(new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST));
    }

    private static boolean use(GameTestHelper helper, ServerPlayer player, ItemStack scroll) {
        player.setItemInHand(InteractionHand.MAIN_HAND, scroll);
        ((WaterScrollItem) scroll.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        return scroll.isEmpty();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void noviceWaterScrollTeachesItsRoot(GameTestHelper helper) {
        ServerPlayer novice = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        boolean consumed = use(helper, novice, new ItemStack(WaterItems.SCROLL_WATER_WHIP.get()));
        helper.assertTrue(WaterWorldTestSupport.state(novice).hasLearned("avatarbending:water_whip"), "Water Whip learned");
        helper.assertTrue(consumed, "a scroll that teaches is consumed");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void adeptWaterScrollRefusesANovice(GameTestHelper helper) {
        ServerPlayer novice = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        boolean consumed = use(helper, novice, new ItemStack(WaterItems.SCROLL_ICE_SPEAR.get()));
        helper.assertFalse(WaterWorldTestSupport.state(novice).hasLearned("avatarbending:ice_spear"), "tier gate");
        helper.assertFalse(consumed, "a refused scroll is kept");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void waterScrollRefusesAFirebender(GameTestHelper helper) {
        ServerPlayer firebender = WaterWorldTestSupport.player(helper);
        WaterWorldTestSupport.state(firebender).forceElement(com.avatarbending.core.Element.FIRE);
        boolean consumed = use(helper, firebender, new ItemStack(WaterItems.SCROLL_STREAM_THE_WATER.get()));
        helper.assertFalse(consumed, "a water scroll is not for another element");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_config_on_hama")
    public static void hamaScrollTeachesBloodbendingAndMarksTheBender(GameTestHelper helper) {
        ServerPlayer master = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER);
        boolean consumed = use(helper, master, new ItemStack(WaterItems.HAMA_SCROLL.get()));
        helper.assertTrue(WaterWorldTestSupport.state(master).hasLearned("avatarbending:bloodbending"),
                "Hama's scroll teaches bloodbending");
        helper.assertTrue(WaterProfiles.get(master).isBloodbender(), "learning it is permanent: the profile is marked");
        helper.assertTrue(consumed, "the scroll is consumed");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void hamaScrollRefusesBelowMaster(GameTestHelper helper) {
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        boolean consumed = use(helper, adept, new ItemStack(WaterItems.HAMA_SCROLL.get()));
        helper.assertFalse(WaterWorldTestSupport.state(adept).hasLearned("avatarbending:bloodbending"), "MASTER only (P-7)");
        helper.assertFalse(WaterProfiles.get(adept).isBloodbender(), "no consequence without learning");
        helper.assertFalse(consumed, "a refused scroll is kept");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_config_off_scroll")
    public static void hamaScrollRefusesWhenBloodbendingIsDisabled(GameTestHelper helper) {
        WaterConfig.BLOODBENDING_ENABLED.set(false);
        try {
            ServerPlayer master = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER);
            boolean consumed = use(helper, master, new ItemStack(WaterItems.HAMA_SCROLL.get()));
            helper.assertFalse(WaterWorldTestSupport.state(master).hasLearned("avatarbending:bloodbending"),
                    "with bloodbending.enabled=false the scroll refuses (P-7)");
            helper.assertFalse(WaterProfiles.get(master).isBloodbender(), "and marks no one");
            helper.assertFalse(consumed, "and is kept");
        } finally {
            WaterConfig.BLOODBENDING_ENABLED.set(true);
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void everyWaterLootTableParses(GameTestHelper helper) {
        var keys = helper.getLevel().getServer().getLootData().getKeys(LootDataType.TABLE);
        for (String name : TABLES) {
            helper.assertTrue(keys.contains(table(name)), "loot table " + table(name)
                    + " failed to load -- an unknown item id (e.g. a Plan B rename) drops the whole table");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_config_on_prison")
    public static void prisonChestYieldsHamasScrollWhileEnabled(GameTestHelper helper) {
        for (int i = 0; i < 20; i++) {
            boolean found = roll(helper, "fire_nation_prison").stream().anyMatch(s -> s.is(WaterItems.HAMA_SCROLL.get()));
            helper.assertTrue(found, "Hama's cell always holds her scroll while bloodbending is enabled");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_config_off_loot")
    public static void prisonChestNeverYieldsHamasScrollWhenDisabled(GameTestHelper helper) {
        WaterConfig.BLOODBENDING_ENABLED.set(false);
        try {
            for (int i = 0; i < 50; i++) {
                boolean found = roll(helper, "fire_nation_prison").stream().anyMatch(s -> s.is(WaterItems.HAMA_SCROLL.get()));
                helper.assertFalse(found, "with bloodbending.enabled=false the scroll never generates (P-7)");
            }
        } finally {
            WaterConfig.BLOODBENDING_ENABLED.set(true);
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = "water_config_on_loot_sites")
    public static void scrollsAppearOnlyAtTheirSites(GameTestHelper helper) {
        for (String name : TABLES) {
            for (int i = 0; i < 100; i++) {
                for (ItemStack stack : roll(helper, name)) {
                    if (stack.is(WaterItems.HAMA_SCROLL.get())) {
                        helper.assertTrue(name.equals("fire_nation_prison"), "Hama's scroll only in the prison, found in " + name);
                    }
                    if (stack.getItem() instanceof WaterScrollItem scroll && !stack.is(WaterItems.HAMA_SCROLL.get())) {
                        MasteryTier tier = WaterScrollCatalog.tierOf(scroll.root());
                        boolean adeptSite = name.equals("agna_qela_palace") || name.equals("agna_qela_armory");
                        helper.assertTrue(adeptSite == (tier == MasteryTier.ADEPT),
                                "Novice scrolls in the city and villages, Adept only in the palace and armory: "
                                        + scroll.root() + " found in " + name);
                    }
                }
            }
        }
        helper.succeed();
    }
}
```

`compileJava` FAILS — `cannot find symbol: class WaterScrollItem`.

- [ ] **Step 4: Write the scroll item**

`src/main/java/com/avatarbending/item/water/WaterScrollItem.java`:

```java
package com.avatarbending.item.water;

import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterScrollCatalog;
import com.avatarbending.item.ScrollItem;
import com.avatarbending.worldgen.water.WaterTrials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A waterbending scroll (water spec section 5: "ancient, authentic, illustrated with the 24-step
 * Tai Chi postures; canon price two hundred gold pieces"). Teaches one family root at the tier in
 * {@link WaterScrollCatalog} (ruling C-4), refusing a wrong element, a low tier or a known
 * technique without being consumed -- the same contract as {@link ScrollItem}.
 *
 * <p>Hama's scroll is this class with root {@code bloodbending} (rulings P-7, C-3): it refuses
 * while {@code WaterConfig.BLOODBENDING_ENABLED} is false, and learning from it is permanent and
 * public (spec 2.3) -- the profile's bloodbender flag is set and the server is told.
 */
public class WaterScrollItem extends ScrollItem {

    private final String root;

    public WaterScrollItem(Properties properties, String root) {
        super(properties, WaterScrollCatalog.abilityId(root));
        WaterScrollCatalog.tierOf(root); // fail fast at registration on an unknown root
        this.root = root;
    }

    public String root() { return root; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        boolean bloodbending = WaterScrollCatalog.BLOODBENDING.equals(root);
        if (bloodbending && !WaterConfig.bloodbendingEnabled()) {
            serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.hama_scroll_disabled"), true);
            return InteractionResultHolder.fail(stack);
        }
        BenderState state = WaterTrials.state(serverPlayer);
        if (state == null) return InteractionResultHolder.fail(stack);
        BenderState.LearnResult result = state.learn(abilityId(), Element.WATER, WaterScrollCatalog.tierOf(root));
        switch (result) {
            case LEARNED -> {
                stack.shrink(1);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
                serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.learned",
                        Component.translatable("ability.avatarbending." + root)), true);
                if (bloodbending) markBloodbender(serverPlayer);
                BenderCapability.sync(serverPlayer);
            }
            case ALREADY_KNOWN -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.already_known"), true);
            case WRONG_ELEMENT -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.wrong_element"), true);
            case TIER_TOO_LOW -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.tier_too_low"), true);
            case NOT_A_BENDER -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.not_a_bender"), true);
        }
        return InteractionResultHolder.success(stack);
    }

    /** Spec 2.3 consequence: permanent and public. Water Tribe blocks read this flag (P-3). */
    private static void markBloodbender(ServerPlayer player) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setBloodbender(true);
        WaterProfiles.save(player, profile);
        player.getServer().getPlayerList().broadcastSystemMessage(Component.translatable(
                "message.avatarbending.bloodbender_known", player.getDisplayName()), false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending." + (WaterScrollCatalog.BLOODBENDING.equals(root)
                ? "hama_scroll" : "scroll_" + root) + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
```

- [ ] **Step 5: Write the loot condition and its register**

`src/main/java/com/avatarbending/loot/water/BloodbendingEnabledCondition.java`:

```java
package com.avatarbending.loot.water;

import com.avatarbending.config.WaterConfig;
import com.avatarbending.registry.WaterLootConditions;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/**
 * Loot condition {@code avatarbending:bloodbending_enabled} (ruling P-7: "when false the scroll
 * never generates"). Evaluated when a chest's loot is rolled -- i.e. when a player first opens it
 * -- so it always reads the live server config, never a stale load-time value
 * ({@code WaterConfig.bloodbendingEnabled()} falls back to the default before the config loads).
 */
public final class BloodbendingEnabledCondition implements LootItemCondition {

    public static final BloodbendingEnabledCondition INSTANCE = new BloodbendingEnabledCondition();

    private BloodbendingEnabledCondition() {}

    @Override
    public LootItemConditionType getType() {
        return WaterLootConditions.BLOODBENDING_ENABLED.get();
    }

    @Override
    public boolean test(LootContext context) {
        return WaterConfig.bloodbendingEnabled();
    }

    public static final class Serializer
            implements net.minecraft.world.level.storage.loot.Serializer<BloodbendingEnabledCondition> {
        @Override
        public void serialize(JsonObject json, BloodbendingEnabledCondition condition, JsonSerializationContext context) {
        }

        @Override
        public BloodbendingEnabledCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            return INSTANCE;
        }
    }
}
```

`src/main/java/com/avatarbending/registry/WaterLootConditions.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.loot.water.BloodbendingEnabledCondition;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Plan C's loot condition types, registered through WaterRegistries (ruling P-10). */
public final class WaterLootConditions {

    public static final DeferredRegister<LootItemConditionType> CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, AvatarBending.MODID);

    public static final RegistryObject<LootItemConditionType> BLOODBENDING_ENABLED = CONDITIONS.register(
            "bloodbending_enabled", () -> new LootItemConditionType(new BloodbendingEnabledCondition.Serializer()));

    private WaterLootConditions() {}
}
```

In `WaterRegistries.register(IEventBus modBus)` add one line after `WaterCreativeTab.TABS.register(modBus);`:

```java
        WaterLootConditions.CONDITIONS.register(modBus);
```

- [ ] **Step 6: Register the scrolls**

`WaterItems.java` — imports `com.avatarbending.item.water.WaterScrollItem`,
`net.minecraft.world.item.Rarity`; append:

```java
    // ---- Plan C, Task 7: scrolls (rulings C-3, C-4) ----
    private static RegistryObject<Item> waterScroll(String root, Rarity rarity) {
        return ITEMS.register("scroll_" + root,
                () -> new WaterScrollItem(new Item.Properties().stacksTo(1).rarity(rarity), root));
    }

    public static final RegistryObject<Item> SCROLL_STREAM_THE_WATER = waterScroll("stream_the_water", Rarity.UNCOMMON);
    public static final RegistryObject<Item> SCROLL_WATER_BULLET = waterScroll("water_bullet", Rarity.UNCOMMON);
    public static final RegistryObject<Item> SCROLL_WATER_WHIP = waterScroll("water_whip", Rarity.UNCOMMON);
    public static final RegistryObject<Item> SCROLL_WATER_SHIELD = waterScroll("water_shield", Rarity.UNCOMMON);
    public static final RegistryObject<Item> SCROLL_ICE_CLAWS = waterScroll("ice_claws", Rarity.UNCOMMON);
    public static final RegistryObject<Item> SCROLL_WATER_CLOAK = waterScroll("water_cloak", Rarity.RARE);
    public static final RegistryObject<Item> SCROLL_ICE_SPEAR = waterScroll("ice_spear", Rarity.RARE);
    public static final RegistryObject<Item> SCROLL_ICE_PRISON = waterScroll("ice_prison", Rarity.RARE);
    public static final RegistryObject<Item> SCROLL_ICE_SLED = waterScroll("ice_sled", Rarity.RARE);
    public static final RegistryObject<Item> SCROLL_ICE_BREATH = waterScroll("ice_breath", Rarity.RARE);
    public static final RegistryObject<Item> SCROLL_WATER_SPOUT = waterScroll("water_spout", Rarity.RARE);
    public static final RegistryObject<Item> SCROLL_WATER_RINGS = waterScroll("water_rings", Rarity.RARE);
    public static final RegistryObject<Item> HAMA_SCROLL = ITEMS.register("hama_scroll",
            () -> new WaterScrollItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), "bloodbending"));
```

(Item models and textures for all 13 were generated in Task 2.)

- [ ] **Step 7: Generate the loot tables**

Create `build_scripts/water/generate_water_loot.py`:

```python
"""Chest loot tables for every water structure (water spec section 3 "Loot"; ruling P-7).

Novice scrolls in the city and the villages, Adept scrolls only in the palace and the armory,
Hama's scroll only in the Fire Nation prison and only while bloodbending.enabled (the
avatarbending:bloodbending_enabled loot condition, evaluated when the chest is first opened).
Scrolls are rare -- canon prices one at two hundred gold pieces -- so every scroll pool carries
an empty entry. Plan B's items are referenced by the ids Plan B registers; an unknown id makes
Minecraft drop the WHOLE table, which WaterScrollLootGameTests.everyWaterLootTableParses catches.

    python build_scripts/water/generate_water_loot.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from water_nbt import ROOT

NS = 'avatarbending:'
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'loot_tables', 'chests', 'water')
NOVICE = ['stream_the_water', 'water_bullet', 'water_whip', 'water_shield', 'ice_claws']
ADEPT = ['water_cloak', 'ice_spear', 'ice_prison', 'ice_sled', 'ice_breath', 'water_spout', 'water_rings']
# Plan B's inherited-pendant NBT (its Task 10: BetrothalItem CARVER / MOTIF / HEIRLOOM keys)
HEIRLOOM_NBT = '{Carver:"Pakku",Motif:"tribe_insignia",Heirloom:1b}'


def item(name, weight=1, count=None, extra=None):
    entry = {'type': 'minecraft:item', 'name': name if ':' in name else NS + name, 'weight': weight}
    functions = []
    if count:
        functions.append({'function': 'minecraft:set_count', 'count': {'min': count[0], 'max': count[1]}})
    if extra:
        functions.append(extra)
    if functions:
        entry['functions'] = functions
    return entry


def empty(weight):
    return {'type': 'minecraft:empty', 'weight': weight}


def scrolls(roots, weight, empty_weight):
    return {'rolls': 1, 'bonus_rolls': 0,
            'entries': [item('scroll_' + r, weight) for r in roots] + [empty(empty_weight)]}


def pool(rmin, rmax, entries):
    return {'rolls': {'min': rmin, 'max': rmax}, 'bonus_rolls': 0, 'entries': entries}


TABLES = {
    'agna_qela_novice': [
        scrolls(NOVICE, 2, 10),
        pool(2, 4, [item('sea_prunes', 3, (1, 4)), item('seaweed_bread', 3, (1, 3)),
                    item('seaweed_cookies', 2, (1, 4)), item('water_skin', 1),
                    item('minecraft:cod', 3, (1, 4)), item('minecraft:snowball', 2, (2, 8))])],
    'agna_qela_palace': [
        scrolls(ADEPT, 1, 7),
        pool(1, 3, [item('minecraft:emerald', 3, (1, 4)), item('minecraft:blue_ice', 2, (1, 3)),
                    item('seaweed_noodles', 3, (1, 3)), item('betrothal_necklace', 1)])],
    'agna_qela_armory': [
        scrolls(ADEPT, 1, 7),
        pool(1, 2, [item('bone_spear', 3), item('water_tribe_axe', 2), item('whale_tooth_scimitar', 2),
                    item('whale_tooth_machete', 2), item('wolf_shield', 1)])],
    'southern_village': [
        scrolls(NOVICE, 2, 10),
        pool(1, 1, [item('jaw_blade', 2), item('battle_club', 2), item('boomerang', 2)]),
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [
            item('betrothal_necklace', 1, extra={'function': 'minecraft:set_nbt', 'tag': HEIRLOOM_NBT}),
            empty(4)]},
        pool(1, 3, [item('sea_prunes', 3, (1, 4)), item('seaweed_bread', 2, (1, 3)), item('water_skin', 1),
                    item('minecraft:leather', 2, (1, 3))])],
    'foggy_swamp': [
        scrolls(NOVICE, 2, 14),
        pool(2, 4, [item('minecraft:kelp', 3, (2, 6)), item('minecraft:dried_kelp', 3, (2, 6)),
                    item('minecraft:mangrove_propagule', 2, (1, 3)), item('minecraft:slime_ball', 1, (1, 2)),
                    item('water_skin', 1), item('swamp_skiff', 1)])],
    'fire_nation_prison': [
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [
            {'type': 'minecraft:item', 'name': NS + 'hama_scroll',
             'conditions': [{'condition': NS + 'bloodbending_enabled'}]}]},
        pool(2, 4, [item('minecraft:chain', 3, (1, 3)), item('minecraft:iron_nugget', 3, (1, 5)),
                    item('minecraft:bone', 3, (1, 3)), item('minecraft:rotten_flesh', 1, (1, 2))])],
}


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, pools in TABLES.items():
        with open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
            json.dump({'type': 'minecraft:chest', 'pools': pools}, fh, indent=2)
            fh.write('\n')
    print('wrote', len(TABLES), 'water loot tables')


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/generate_water_loot.py`
Expected: `wrote 6 water loot tables`.

- [ ] **Step 8: Lang entries — scroll names, their posture lines (spec section 2 animation column), ability names**

```json
  "item.avatarbending.scroll_stream_the_water": "Scroll: Stream the Water",
  "item.avatarbending.scroll_stream_the_water.desc": "Beginning Posture (Ch'i Shih): arms float up, palms turn, the water lifts.",
  "item.avatarbending.scroll_water_bullet": "Scroll: Water Bullet",
  "item.avatarbending.scroll_water_bullet.desc": "Grasp Sparrow's Tail, Push (Lan Ch'iao Wei, An).",
  "item.avatarbending.scroll_water_whip": "Scroll: Water Whip",
  "item.avatarbending.scroll_water_whip.desc": "Single Whip (Tan Pien). The water kick is a later, pro-bending-era technique (D6).",
  "item.avatarbending.scroll_water_shield": "Scroll: Water Shield",
  "item.avatarbending.scroll_water_shield.desc": "Grasp Sparrow's Tail, Ward-off Left (P'eng, Tso): the parry is a circle.",
  "item.avatarbending.scroll_ice_claws": "Scroll: Ice Claws",
  "item.avatarbending.scroll_ice_claws.desc": "Water spirals around each finger and locks with a snap.",
  "item.avatarbending.scroll_water_cloak": "Scroll: Water Cloak",
  "item.avatarbending.scroll_water_cloak.desc": "Both arms circle overhead; the water settles across the shoulders.",
  "item.avatarbending.scroll_ice_spear": "Scroll: Ice Spear",
  "item.avatarbending.scroll_ice_spear.desc": "Turn and Strike with Heel (Chuan Shen Teng Chiao).",
  "item.avatarbending.scroll_ice_prison": "Scroll: Ice Prison",
  "item.avatarbending.scroll_ice_prison.desc": "Brush Left Knee and Twist Step (Tso Lou Hsi Yao Pu).",
  "item.avatarbending.scroll_ice_sled": "Scroll: Ice Sled",
  "item.avatarbending.scroll_ice_sled.desc": "Squatting Whip (Tan Pien Hsia Shih): lay the surface, then ride it.",
  "item.avatarbending.scroll_ice_breath": "Scroll: Ice Breath",
  "item.avatarbending.scroll_ice_breath.desc": "No arms at all: a deep breath, a held beat, a long exhale.",
  "item.avatarbending.scroll_water_spout": "Scroll: Water Spout",
  "item.avatarbending.scroll_water_spout.desc": "Palms circle in opposite phase while the hips turn beneath.",
  "item.avatarbending.scroll_water_rings": "Scroll: Water Rings",
  "item.avatarbending.scroll_water_rings.desc": "Arms sweep circles at waist, chest and overhead; no ring ever stops.",
  "item.avatarbending.hama_scroll": "Hama's Scroll",
  "item.avatarbending.hama_scroll.desc": "The forbidden art, written in a Fire Nation cell. Full moon only. Learning it is permanent, and it will be known.",
  "ability.avatarbending.stream_the_water": "Stream the Water",
  "ability.avatarbending.water_bullet": "Water Bullet",
  "ability.avatarbending.water_whip": "Water Whip",
  "ability.avatarbending.water_shield": "Water Shield",
  "ability.avatarbending.ice_claws": "Ice Claws",
  "ability.avatarbending.water_cloak": "Water Cloak",
  "ability.avatarbending.ice_spear": "Ice Spear",
  "ability.avatarbending.ice_prison": "Ice Prison",
  "ability.avatarbending.ice_sled": "Ice Sled",
  "ability.avatarbending.ice_breath": "Ice Breath",
  "ability.avatarbending.water_spout": "Water Spout",
  "ability.avatarbending.water_rings": "Water Rings",
  "ability.avatarbending.phase_change": "Phase Change",
  "ability.avatarbending.healing": "Healing",
  "ability.avatarbending.plantbending": "Plantbending",
  "ability.avatarbending.bloodbending": "Bloodbending",
  "message.avatarbending.hama_scroll_disabled": "The ink has faded past reading. (Bloodbending is disabled on this server.)",
  "message.avatarbending.bloodbender_known": "%s has learned to bend blood. The Water Tribes will remember it."
```

(Plan D owns the variant names such as `ability.avatarbending.water_whip_ice`; if a key above
already exists when this task runs, keep the existing value and do not add a duplicate.)
Validate the JSON.

- [ ] **Step 9: Run the GameTests; prove the gate and the condition can fail**

Run `runGameTestServer`. Expected: `All <N> required tests passed :)`, including
`novicewaterscrollteachesitsroot`, `adeptwaterscrollrefusesanovice`,
`waterscrollrefusesafirebender`, `hamascrollteachesbloodbendingandmarksthebender`,
`hamascrollrefusesbelowmaster`, `hamascrollrefuseswhenbloodbendingisdisabled`,
`everywaterloottableparses`, `prisonchestyieldshamasscrollwhileenabled`,
`prisonchestneveryieldshamasscrollwhendisabled`, `scrollsappearonlyattheirsites`.

Break it: in `WaterScrollItem.use`, delete the `if (bloodbending && !WaterConfig.bloodbendingEnabled())`
block. Expected: `hamascrollrefuseswhenbloodbendingisdisabled` FAILS. Restore.
Break it again: make `BloodbendingEnabledCondition.test` return `true`. Expected:
`prisonchestneveryieldshamasscrollwhendisabled` FAILS. Restore.
Break it a third time: in `generate_water_loot.py` change `item('bone_spear', 3)` to
`item('bone_spearr', 3)`, re-run the script. Expected: `everywaterloottableparses` FAILS
("chests/water/agna_qela_armory failed to load"). Restore the script, re-run it; green.

- [ ] **Step 10: Build and commit**

Run: `./gradlew build --console=plain` → `BUILD SUCCESSFUL`.

```bash
git add src/main/java/com/avatarbending/core/water/WaterScrollCatalog.java src/test/java/com/avatarbending/core/water/WaterScrollCatalogTest.java \
  src/main/java/com/avatarbending/item/water/WaterScrollItem.java \
  src/main/java/com/avatarbending/loot/water/BloodbendingEnabledCondition.java \
  src/main/java/com/avatarbending/registry/WaterLootConditions.java src/main/java/com/avatarbending/registry/WaterRegistries.java \
  src/main/java/com/avatarbending/registry/WaterItems.java \
  build_scripts/water/generate_water_loot.py src/main/resources/data/avatarbending/loot_tables/chests/water \
  src/main/java/com/avatarbending/gametest/water/WaterScrollLootGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-world): water scrolls, Hama's scroll, the bloodbending loot gate and chest tables

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 8: Agna Qel'a — the ice-cliff city core, the canal lock piece, and the jigsaw placement

Water spec section 3, Agna Qel'a: multi-tiered, built into and out of giant ice cliffs, almost
entirely ice, **whale-bone supports visible inside every large span**, one ice carving per
facade, a tall packed-ice curtain wall with a **blue-ice gate**, an **offshore field of
engineered iceberg spikes in blue ice, angled outward**, canals between tiers bridged by
packed-ice arches, and the **canal lock**. The master spec (9) places the city in snowy biomes.
This task builds the core (platform, terraces, canals, lock, wall, gate, dwellings, harbor,
spike field) with empty lots; Tasks 9-11 fill the lots through `LOTS`.

Placement (ruling C-1): single-piece jigsaw, `start_height` -5 so the template's y 5 (harbor
rim) sits at the surface and the city rises three blocks above it as an ice cliff; snowy plains,
snowy beach, ice spikes; `beard_thin`. Size **96 x 40 x 112** (half-extent 56 < 128); max
distance 80 (+12 beard = 92 <= 128).

**Files:**
- Create: `build_scripts/water/canal_lock.py`, `build_scripts/water/agna_qela.py`, `build_scripts/water/generate_water_worldgen.py`
- Create (generated): `src/main/resources/data/avatarbending/structures/water/agna_qela.nbt`, `.../water/pieces/canal_lock.nbt`, `data/avatarbending/worldgen/{structure,structure_set,template_pool}/water/agna_qela.json`, `data/avatarbending/tags/worldgen/biome/has_structure/agna_qela.json`
- Modify: `src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java` (append)

**Interfaces:**
- Consumes: `water_nbt` (Task 1); block ids from Tasks 2 and 6 (`carved_ice_*`, `canal_lock_stone[facing,stage,level]`, `canal_lock_gate`); loot `avatarbending:chests/water/agna_qela_novice` (Task 7); `CanalLockGameTests.rel/assertHigh` (Task 6).
- Produces:
  - `canal_lock.build_lock(b, stone, facing, lower_len=2, upper_len=2, lower_open=False, upper_open=False)`, `cell(stone, facing, a, w, dy)`, `PIECE_SIZE` (15, 9, 6), `PIECE_STONE` (7, 5, 1) facing north.
  - `agna_qela.LOTS` (list of `(module, function, (dx, dy, dz))`) — Tasks 9-11 append; `agna_qela.SIZE` (96, 40, 112); terrace top layer is city y 12 (walk 13).
  - `generate_water_worldgen.STRUCTURES` — Tasks 12-15 add rows.
  - Structure `avatarbending:water/agna_qela`; templates `avatarbending:water/agna_qela`, `avatarbending:water/pieces/canal_lock`.

- [ ] **Step 1: Write the failing template tests**

In `WaterStructureTemplateGameTests.java` add these imports:

```java
import com.avatarbending.block.water.WaterBendingTarget;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.CanalLockGeometry;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.registry.WaterBlocks;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
```

and append inside the class:

```java
    // ------------------------------------------------------------------ Task 8: Agna Qel'a core + canal lock

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void agnaQelaTemplateLoads(GameTestHelper helper) {
        StructureTemplate city = template(helper, "water/agna_qela", 96, 40, 112);
        helper.assertTrue(count(city, WaterBlocks.CANAL_LOCK_STONE.get()) == 1, "the city has its canal lock");
        helper.assertTrue(count(city, Blocks.BONE_BLOCK) >= 300, "whale-bone ribs in every large span");
        helper.assertTrue(count(city, Blocks.BLUE_ICE) >= 200, "the ice gate and the offshore spike field are blue ice");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void canalLockPieceTemplateLoads(GameTestHelper helper) {
        StructureTemplate lock = template(helper, "water/pieces/canal_lock", 15, 9, 6);
        helper.assertTrue(count(lock, WaterBlocks.CANAL_LOCK_GATE.get()) == 9, "the upper gate starts shut (3x3)");
        helper.succeed();
    }

    /** The real lock piece rises, and its risen surface stays liquid under snowy-plains rules. */
    @GameTest(template = "water/pieces/canal_lock", timeoutTicks = 200)
    public static void canalLockRisesInTheRealTemplate(GameTestHelper helper) {
        BlockPos stone = WaterWorldTestSupport.findOne(helper, s -> s.is(WaterBlocks.CANAL_LOCK_STONE.get()), "lock stone");
        Direction facing = helper.getBlockState(stone).getValue(HorizontalDirectionalBlock.FACING);
        ServerPlayer bender = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        ((WaterBendingTarget) helper.getBlockState(stone).getBlock())
                .onWaterBending(helper.getLevel(), helper.absolutePos(stone), bender, WaterPhase.LIQUID);
        Biome snowy = snowyPlains(helper);
        helper.succeedWhen(() -> {
            CanalLockGameTests.assertHigh(helper, stone, facing);
            for (CanalLockGeometry.Cell c : CanalLockGeometry.layer(CanalLockGeometry.LAYERS - 1)) {
                BlockPos abs = helper.absolutePos(CanalLockGameTests.rel(stone, facing, c.along(), c.inward(), c.up()));
                helper.assertFalse(snowy.shouldFreeze(helper.getLevel(), abs),
                        "the risen surface must never freeze in the snow (block light "
                                + helper.getLevel().getBrightness(LightLayer.BLOCK, abs) + " at " + abs + ")");
            }
        });
    }
```

Run `runGameTestServer`. Expected: `agnaqelatemplateloads`, `canallockpiecetemplateloads` FAIL
("template avatarbending:water/agna_qela must load"), and `canallockrisesintherealtemplate`
errors (its template does not exist yet).

- [ ] **Step 2: Write the canal lock builder (it mirrors `CanalLockGeometry`)**

Create `build_scripts/water/canal_lock.py`:

```python
"""The Agna Qel'a canal lock (water spec section 3; ruling P-8).

"A sealed chamber with a lower and upper gate. A boat enters, the gate closes, and the water
level rises -- no redstone. Opening it is a bending-only interaction." The chamber geometry is
defined ONCE in Java (core/water/CanalLockGeometry) and mirrored here; the constants below must
match it, and the GameTest on pieces/canal_lock.nbt fails if they drift.

Lock-local frame, identical to CanalLockStoneBlock.cellPos():
    facing  = the way the stone's carved face looks (toward the bender's walkway)
    inward  = facing.getOpposite()      w: 0 = the stone's wall, 1..3 chamber, 4 far wall
    along   = facing.getClockWise()     a: chamber -3..3, lower gate -4, upper gate +4
    dy      = height above the stone    floor -4, low surface -1, high surface +2

    python build_scripts/water/canal_lock.py     # writes pieces/canal_lock.nbt
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

# --- mirrored from core/water/CanalLockGeometry.java ---
HALF_LENGTH = 3
WIDTH = 3
GATE_OFFSET = 4
LAYERS = 3
FLOOR_DY = -4
LOW_SURFACE_DY = -1
HIGH_SURFACE_DY = 2
# -------------------------------------------------------

DIRS = {'north': (0, -1), 'east': (1, 0), 'south': (0, 1), 'west': (-1, 0)}
CLOCKWISE = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}

WALL = [('minecraft:packed_ice', 6), ('minecraft:blue_ice', 1)]
GATE_BLOCK = 'avatarbending:canal_lock_gate'

PIECE_SIZE = (15, 9, 6)
PIECE_STONE = (7, 5, 1)      # facing north: x = 7 + a, z = 1 + w, y = 5 + dy


def cell(stone, facing, a, w, dy):
    ix, iz = DIRS[OPPOSITE[facing]]
    ax, az = DIRS[CLOCKWISE[facing]]
    return (stone[0] + ix * w + ax * a, stone[1] + dy, stone[2] + iz * w + az * a)


def build_lock(b, stone, facing, lower_len=2, upper_len=2, lower_open=False, upper_open=False):
    """Writes the chamber, both gates, short canal stubs and the bender's walkway into b.
    Starts in the LOW stage: lower gate open (air above the low water), upper gate closed."""
    a_min = -(GATE_OFFSET + lower_len + (0 if lower_open else 1))
    a_max = GATE_OFFSET + upper_len + (0 if upper_open else 1)
    for a in range(a_min, a_max + 1):
        for w in range(-1, WIDTH + 2):
            put = lambda dy, name, props=None: W.put(b, cell(stone, facing, a, w, dy), name, props)
            put(FLOOR_DY - 1, 'minecraft:packed_ice')                       # foundation
            if w == -1:                                                     # the walkway
                for dy in range(FLOOR_DY, LOW_SURFACE_DY + 1):
                    put(dy, W.tex(WALL, a, dy, w, 3))
                if -HALF_LENGTH <= a <= HALF_LENGTH:
                    for dy in range(0, 4):
                        put(dy, 'minecraft:air')
                continue
            if w in (0, WIDTH + 1):                                         # side walls
                for dy in range(FLOOR_DY, 4):
                    rib = a in (-HALF_LENGTH, HALF_LENGTH)                 # whale-bone ribs
                    put(dy, 'minecraft:bone_block' if rib else W.tex(WALL, a, dy, w, 1),
                        {'axis': 'y'} if rib else None)
                continue
            end = (a == a_min and not lower_open) or (a == a_max and not upper_open)
            if end:
                for dy in range(FLOOR_DY, 4):
                    put(dy, W.tex(WALL, a, dy, w, 2))
                continue
            put(FLOOR_DY, 'minecraft:packed_ice')
            upper_side = a > GATE_OFFSET
            top_water = HIGH_SURFACE_DY if upper_side else LOW_SURFACE_DY
            for dy in range(FLOOR_DY + 1, 4):
                if dy <= top_water:
                    W.water(b, cell(stone, facing, a, w, dy))
                elif a == GATE_OFFSET and dy < LAYERS:                      # upper gate: shut
                    put(dy, GATE_BLOCK)
                else:
                    put(dy, 'minecraft:air')
    # light: canals must not freeze in a snowy biome (block light >= 10 at every surface)
    for a in range(a_min + 1, a_max):
        if a % 3 == 0 and cell(stone, facing, a, 2, FLOOR_DY) in b:
            if b[cell(stone, facing, a, 2, FLOOR_DY)][0] == 'minecraft:packed_ice':
                W.put(b, cell(stone, facing, a, 2, FLOOR_DY), 'minecraft:sea_lantern')
    for a in (-6, -2, 2, 6):
        for w in (0, WIDTH + 1):
            if a_min < a < a_max:
                W.put(b, cell(stone, facing, a, w, 1), 'minecraft:sea_lantern')
    W.put(b, stone, 'avatarbending:canal_lock_stone',
          {'facing': facing, 'stage': 'low', 'level': '0'})


def piece():
    b = {}
    build_lock(b, PIECE_STONE, 'north', lower_len=2, upper_len=2)
    return b


def main():
    b = piece()
    W.assert_no_melting(b, 'canal_lock')
    W.assert_at_least(b, 'canal_lock', 'minecraft:bone_block', 8)
    W.assert_at_least(b, 'canal_lock', GATE_BLOCK, 9)
    # the high surface (dy +2) must stay liquid once the stone raises it
    high = dict(b)
    for w in range(1, WIDTH + 1):
        for dy in range(0, LAYERS):
            for a in range(-HALF_LENGTH, GATE_OFFSET + 1):
                W.water(high, cell(PIECE_STONE, 'north', a, w, dy))
            W.put(high, cell(PIECE_STONE, 'north', -GATE_OFFSET, w, dy), GATE_BLOCK)
    W.assert_surfaces_lit(high, PIECE_SIZE, 1, 2, 13, 4, 'canal_lock (high)', minimum=10,
                           water_only=True)
    W.assert_surfaces_lit(b, PIECE_SIZE, 1, 2, 13, 4, 'canal_lock (low)', minimum=10,
                           water_only=True)
    W.print_census(b, 'canal_lock')
    W.save(os.path.join(W.PIECES, 'canal_lock.nbt'), b, PIECE_SIZE)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/canal_lock.py`
Expected: a census (packed ice, water, bone_block 32, sea_lantern 13, canal_lock_gate 9,
canal_lock_stone 1) and `wrote ...pieces\canal_lock.nbt  size=(15, 9, 6)  cells=778`.
The script itself asserts: no ice/snow within melting light, >= 8 bone ribs, the 9-block upper
gate, and block light >= 10 at every water surface in both the LOW and the risen HIGH state.

- [ ] **Step 3: Write the city core**

Create `build_scripts/water/agna_qela.py`:

```python
"""Agna Qel'a, the Northern Water Tribe's ice city (water spec section 3).

Canon: huge, multi-tiered, built into and out of giant ice cliffs, "built almost completely
using ice", structural supports of whale bone, carvings honouring family histories, elders and
legends on the facades, high walls of ice with an ice gate, an offshore field of engineered
iceberg spikes, and a canal network with a lock passable only by waterbending.

Block translation (spec table): packed/blue ice masses, snow block infill, ice windows, light
blue and white concrete painted trim; bone block ribs in every large span; one carved-ice block
per facade; packed-ice curtain wall with a blue-ice gate; blue-ice spike field angled outward;
waterlogged canals bridged by packed-ice arches; the canal lock (canal_lock.py).

Layout (template-local, x east, z south, y up). The template's y=5 sits at terrain height
(structure JSON start_height -5):
    y 0..7   the city's ice-cliff platform, z 0..95        (tier 1 streets walk at y 8)
    y 8..12  tier-2 terrace x 6..89, z 4..70               (walk at y 13)
    harbor   z 96..111, water y 2..4, spike field
    lock     stone (48, 5, 90) facing west: harbor (surface 4) -> main canal (surface 7)
    lots     filled by the piece modules listed in LOTS (Tasks 9-11)

    python build_scripts/water/agna_qela.py
"""
import importlib
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
from canal_lock import build_lock

SIZE = (96, 40, 112)
ICE_MASS = [('minecraft:packed_ice', 8), ('minecraft:blue_ice', 1), ('minecraft:snow_block', 2)]
WALL = [('minecraft:packed_ice', 10), ('minecraft:blue_ice', 2)]
STREET = [('minecraft:packed_ice', 5), ('minecraft:snow_block', 4)]
CARVINGS = ['avatarbending:carved_ice_wave', 'avatarbending:carved_ice_moon',
            'avatarbending:carved_ice_ancestor']
NOVICE_LOOT = 'avatarbending:chests/water/agna_qela_novice'
LOCK_STONE = (48, 5, 90)

# (module, function, (x, y, z) offset) -- each later task appends its piece here.
LOTS = [
]


def platform(b):
    W.fill(b, 0, 0, 0, 95, 5, 95, 'minecraft:packed_ice')
    W.fill_tex(b, 0, 6, 0, 95, 7, 95, STREET, salt=1)


def terrace(b):
    W.fill(b, 6, 8, 4, 89, 10, 70, 'minecraft:packed_ice')
    W.fill_tex(b, 6, 11, 4, 89, 12, 70, STREET, salt=2)
    for x in range(6, 90):                       # painted trim on the retaining face
        W.put(b, (x, 10, 70), 'minecraft:light_blue_concrete')
        W.put(b, (x, 11, 70), 'minecraft:white_concrete')
    for x0 in (12, 80):                          # stairs up from tier 1
        for k in range(5):
            for x in range(x0, x0 + 3):
                W.fill(b, x, 8, 75 - k, x, 7 + k, 75 - k, 'minecraft:packed_ice')
                W.stair(b, (x, 8 + k, 75 - k), 'minecraft:quartz_stairs', 'north')
    for x in range(8, 90, 9):                    # whale-bone buttresses on the terrace face
        for y in range(8, 12):
            W.bone(b, (x, y, 71))


def canals(b):
    """Main canal from the lock north to the terrace; cross canal along z 79..81.
    Water y 5..7 (surface flush with the street), floor y 4, sea lanterns in the bed so the
    surface keeps block light >= 10 and never freezes."""
    for x in range(8, 89):
        for z in range(79, 82):
            W.put(b, (x, 4, z), 'minecraft:sea_lantern' if (z == 80 and x % 3 == 0)
                  else 'minecraft:packed_ice')
            for y in range(5, 8):
                W.water(b, (x, y, z))
    for z in range(72, 84):
        for x in range(49, 52):
            if not 79 <= z <= 81:                # where they cross, the cross canal's bed stays
                W.put(b, (x, 4, z), 'minecraft:sea_lantern' if (x == 50 and z in (72, 75, 78, 83))
                      else 'minecraft:packed_ice')
            for y in range(5, 8):
                W.water(b, (x, y, z))
    for x0 in (20, 70):                          # arched bridges over the cross canal
        bridge(b, x0, 78, 82, axis='z')
    bridge(b, 48, 76, 76, axis='x', span=(47, 53))


def bridge(b, x0, z0, z1, axis, span=None):
    """A packed-ice arch whose deck clears a boat (deck y 9) with whale-bone edge beams."""
    if axis == 'z':
        for x in range(x0, x0 + 3):
            for z in range(z0, z1 + 1):
                edge = x in (x0, x0 + 2)
                if edge:
                    W.bone(b, (x, 9, z), 'z')
                else:
                    W.put(b, (x, 9, z), 'minecraft:packed_ice')
            W.stair(b, (x, 8, z0 - 1), 'minecraft:quartz_stairs', 'south')
            W.stair(b, (x, 8, z1 + 1), 'minecraft:quartz_stairs', 'north')
    else:
        sx0, sx1 = span
        for x in range(sx0, sx1 + 1):
            for z in range(z0 - 1, z0 + 2):
                if z == z0:
                    W.put(b, (x, 9, z), 'minecraft:packed_ice')
                else:
                    W.bone(b, (x, 9, z), 'x')
        for z in range(z0 - 1, z0 + 2):
            W.stair(b, (sx0 - 1, 8, z), 'minecraft:quartz_stairs', 'east')
            W.stair(b, (sx1 + 1, 8, z), 'minecraft:quartz_stairs', 'west')


def curtain_wall(b):
    """Tall packed-ice curtain wall with a blue-ice gate framed in whale bone. The lock passes
    through the south wall at x 47..52, so the wall leaves it a gap."""
    for x in range(0, 96):
        for z in range(0, 96):
            ring = x < 3 or x > 92 or z < 3 or z > 92
            if not ring or (z > 92 and 46 <= x <= 53):
                continue
            for y in range(8, 20):
                W.put(b, (x, y, z), W.tex(WALL, x, y, z, 5))
            W.put(b, (x, 19, z), 'minecraft:white_concrete')
            if (x + z) % 2 == 0 and (x in (0, 95) or z in (0, 95)):
                W.put(b, (x, 20, z), 'minecraft:blue_ice')      # crenellation
    # the ice gate: opening x 21..26, y 8..14, blue-ice portcullis teeth, bone arch
    for x in range(21, 27):
        for z in range(93, 96):
            for y in range(8, 15):
                W.put(b, (x, y, z), 'minecraft:air')
            W.put(b, (x, 15, z), 'minecraft:blue_ice')
        W.put(b, (x, 14, 94), 'minecraft:blue_ice' if x % 2 else 'minecraft:air')
    for z in range(92, 96):
        for y in range(8, 16):
            W.bone(b, (20, y, z))
            W.bone(b, (27, y, z))
        for x in range(20, 28):
            W.bone(b, (x, 16, z), 'x')
    W.facing(b, (23, 17, 95), 'avatarbending:carved_ice_moon', 'south')
    W.facing(b, (24, 17, 95), 'avatarbending:carved_ice_wave', 'south')


def dwelling(b, x0, z0, salt, door='south', loot=False):
    """A 7x7 ice lodge: packed-ice/snow walls, ice windows, a stepped dome, two whale-bone
    ribs across the ceiling, a soul lantern (light 10 -- vanilla ice melts above 11, so a
    full lantern would eat the windows), one carved-ice block beside the door."""
    x1, z1, y0 = x0 + 6, z0 + 6, 8
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(y0, y0 + 3):
                W.put(b, (x, y, z), W.tex(ICE_MASS, x, y, z, salt) if edge else 'minecraft:air')
            W.put(b, (x, y0 + 3, z), 'minecraft:packed_ice' if edge else 'minecraft:air')
    W.fill(b, x0 + 1, y0 + 4, z0 + 1, x1 - 1, y0 + 4, z1 - 1, 'minecraft:packed_ice')
    W.fill(b, x0 + 2, y0 + 5, z0 + 2, x1 - 2, y0 + 5, z1 - 2, 'minecraft:snow_block')
    for x in range(x0 + 1, x1):                  # whale-bone ribs under the dome
        W.bone(b, (x, y0 + 3, z0 + 2), 'x')
        W.bone(b, (x, y0 + 3, z1 - 2), 'x')
    W.put(b, (x0, y0 + 1, z0 + 3), 'minecraft:ice')
    W.put(b, (x1, y0 + 1, z0 + 3), 'minecraft:ice')
    mid = x0 + 3
    dz, face = (z1, 'south') if door == 'south' else (z0, 'north')
    W.fill(b, mid, y0, dz, mid, y0 + 1, dz, 'minecraft:air')
    W.put(b, (mid - 1, y0, dz), 'minecraft:light_blue_concrete')
    W.put(b, (mid + 1, y0, dz), 'minecraft:light_blue_concrete')
    W.facing(b, (mid + 1, y0 + 2, dz), CARVINGS[salt % 3], face)
    W.lantern(b, (mid, y0, z0 + 3 if door == 'south' else z1 - 3), soul=True)
    if loot:
        W.chest(b, (x0 + 1, y0, z0 + 1 if door == 'south' else z1 - 1),
                'east', NOVICE_LOOT)


def dwellings(b):
    n = 0
    for x0 in range(4, 90, 9):
        if 17 <= x0 <= 28 or 43 <= x0 <= 54:     # the land gate and the lock
            continue
        dwelling(b, x0, 85, n, door='north', loot=(n % 4 == 0))
        n += 1
        if x0 + 6 < 90 and not (10 <= x0 <= 16 or 76 <= x0 <= 84):
            dwelling(b, x0, 72, n, door='north', loot=(n % 4 == 1))
            n += 1
    for x0, z0 in ((66, 38), (75, 38), (66, 50), (75, 50), (66, 60), (75, 60)):
        tier2(b, x0, z0, n)
        n += 1


def tier2(b, x0, z0, salt):
    """Tier-2 lodge: a dwelling lifted onto the terrace (walk y 13)."""
    sub = {}
    dwelling(sub, 0, 0, salt, door='south', loot=(salt % 3 == 0))
    W.blit(b, sub, x0, 5, z0)


def harbor(b):
    """Ice-walled harbor (water y 3..4 over a floor at y 2) with the offshore spike field in
    blue ice, angled outward. Sea lanterns in the floor keep every surface at block light
    >= 10 so the harbor never freezes over."""
    W.fill(b, 0, 0, 96, 95, 1, 111, 'minecraft:packed_ice')
    for x in range(0, 96):
        for z in range(96, 112):
            if x in (0, 95) or z == 111:
                W.fill(b, x, 2, z, x, 5, z, 'minecraft:packed_ice')
                continue
            lit = x % 3 == 1 and (z % 3 == 1 or z == 110)
            W.put(b, (x, 2, z), 'minecraft:sea_lantern' if lit else 'minecraft:packed_ice')
            for y in range(3, 5):
                W.water(b, (x, y, z))
            W.put(b, (x, 5, z), 'minecraft:air')
    n = 0
    for gx in range(4, 92, 7):
        for gz in (99, 104, 108):
            if 42 <= gx <= 57 and gz < 106:      # keep the lock's approach lane clear
                continue
            jx = int(W.noise(gx, 0, gz, 41) * 3)
            height = 6 + int(W.noise(gx, 1, gz, 42) * 6)
            spike(b, gx + jx, gz, height)
            n += 1
    return n


def spike(b, x, z, height):
    """An engineered iceberg spike: blue ice rising from the harbor floor (y 3 up), leaning one block
    outward (+z, away from the city) every third level, tapering to a point."""
    for level in range(height):
        shift = level // 3
        r = 1 if level < height * 0.45 else 0
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if abs(dx) + abs(dz) <= r:
                    pos = (x + dx, 3 + level, min(110, z + dz + shift))
                    W.put(b, pos, 'minecraft:blue_ice')


def lock_steps(b):
    """Steps from the street (walk y 8) down into the lock's walkway trench (walk y 5), where
    the bender faces the lock stone."""
    for k, z in enumerate((86, 85, 84)):
        W.fill(b, 47, 5 + k, z, 47, 8, z, 'minecraft:air')
        W.stair(b, (47, 5 + k, z), 'minecraft:quartz_stairs', 'north')


def compose(b, entities):
    for module, function, (dx, dy, dz) in LOTS:
        blocks, ents = getattr(importlib.import_module(module), function)()
        W.blit(b, blocks, dx, dy, dz)
        entities.extend(W.shift_entities(ents, dx, dy, dz))


def build():
    b, entities = {}, []
    platform(b)
    terrace(b)
    canals(b)
    build_lock(b, LOCK_STONE, 'west', lower_len=1, upper_len=2, lower_open=True, upper_open=True)
    lock_steps(b)
    curtain_wall(b)
    dwellings(b)
    spikes = harbor(b)
    compose(b, entities)
    W.auto_connect(b)
    return b, entities, spikes


def main():
    b, entities, spikes = build()
    W.assert_no_melting(b, 'agna_qela')
    W.assert_at_least(b, 'agna_qela', 'minecraft:bone_block', 300)
    W.assert_at_least(b, 'agna_qela', 'minecraft:ice', 20)
    assert spikes >= 20, 'spike field too sparse: %d' % spikes
    carved = sum(1 for v in b.values() if v[0].startswith('avatarbending:carved_ice_'))
    assert carved >= 20, 'expected a carving per facade, found %d' % carved
    W.assert_surfaces_lit(b, SIZE, 8, 72, 88, 83, 'agna_qela canals', minimum=10, water_only=True)
    W.assert_surfaces_lit(b, SIZE, 1, 96, 94, 110, 'agna_qela harbor', minimum=10, water_only=True)
    W.print_census(b, 'agna_qela')
    W.save(os.path.join(W.STRUCTURES, 'agna_qela.nbt'), b, SIZE, entities)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/agna_qela.py`
Expected: census, then `wrote ...\agna_qela.nbt  size=(96, 40, 112)  cells=129415  entities=0`.
Its asserts: no melting, >= 300 bone blocks (390), >= 20 ice windows (38), >= 20 spikes (35),
>= 20 carvings (21), block light >= 10 on every canal and harbor surface.

- [ ] **Step 4: Write the worldgen generator with the city's row**

Create `build_scripts/water/generate_water_worldgen.py`:

```python
"""Data-driven jigsaw placement for every water structure (ruling C-1: one piece per structure).

Writes, per structure <name>:
    data/avatarbending/worldgen/structure/water/<name>.json        id avatarbending:water/<name>
    data/avatarbending/worldgen/structure_set/water/<name>.json
    data/avatarbending/worldgen/template_pool/water/<name>.json
    data/avatarbending/tags/worldgen/biome/has_structure/<name>.json

1.20.1 schema limits, verified against the jar (JigsawStructure / StructurePlacement codecs):
    size (max jigsaw depth) 0..7; max_distance_from_center 1..128, and
    max_distance_from_center + (terrain_adaptation != none ? 12 : 0) <= 128;
    terrain_adaptation in none | bury | beard_thin | beard_box;
    random_spread spacing 0..4096, separation < spacing; exclusion_zone chunk_count 1..16;
    pool element weight 1..150. Biome membership is the structure's own "biomes" tag -- Forge
    47.4.23 has no add_structures biome modifier.

    python build_scripts/water/generate_water_worldgen.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from water_nbt import ROOT

DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending')
NS = 'avatarbending:'

# name: dict(templates=[(template, weight)], biomes=[...], heightmap, start, terrain, spacing,
#            separation, salt, exclusion=(other_set, chunks) or None)
STRUCTURES = {
    'agna_qela': dict(
        templates=[('water/agna_qela', 1)],
        biomes=['minecraft:snowy_plains', 'minecraft:snowy_beach', 'minecraft:ice_spikes'],
        heightmap='WORLD_SURFACE_WG', start=-5, terrain='beard_thin',
        spacing=64, separation=24, salt=820250901, exclusion=None),
}

MAX_DISTANCE = 80


def write(rel, data):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def main():
    for name, s in STRUCTURES.items():
        assert s['terrain'] in ('none', 'bury', 'beard_thin', 'beard_box')
        assert MAX_DISTANCE + (0 if s['terrain'] == 'none' else 12) <= 128
        assert 0 <= s['separation'] < s['spacing'] <= 4096
        write('worldgen/structure/water/%s.json' % name, {
            'type': 'minecraft:jigsaw',
            'biomes': '#' + NS + 'has_structure/' + name,
            'step': 'surface_structures',
            'spawn_overrides': {},
            'terrain_adaptation': s['terrain'],
            'start_pool': NS + 'water/' + name,
            'size': 1,
            'start_height': {'absolute': s['start']},
            'project_start_to_heightmap': s['heightmap'],
            'max_distance_from_center': MAX_DISTANCE,
            'use_expansion_hack': False,
        })
        placement = {'type': 'minecraft:random_spread', 'spacing': s['spacing'],
                     'separation': s['separation'], 'salt': s['salt']}
        if s['exclusion']:
            other, chunks = s['exclusion']
            assert 1 <= chunks <= 16
            placement['exclusion_zone'] = {'other_set': NS + other, 'chunk_count': chunks}
        write('worldgen/structure_set/water/%s.json' % name, {
            'structures': [{'structure': NS + 'water/' + name, 'weight': 1}],
            'placement': placement,
        })
        write('worldgen/template_pool/water/%s.json' % name, {
            'fallback': 'minecraft:empty',
            'elements': [{'weight': weight, 'element': {
                'element_type': 'minecraft:single_pool_element',
                'location': NS + template,
                'processors': 'minecraft:empty',
                'projection': 'rigid'}} for template, weight in s['templates']],
        })
        write('tags/worldgen/biome/has_structure/%s.json' % name, {'values': s['biomes']})
    print('wrote worldgen JSON for', ', '.join(STRUCTURES))


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/generate_water_worldgen.py`
Expected: `wrote worldgen JSON for agna_qela`, and the four files listed above exist.

- [ ] **Step 5: Render — overview, cutaway without water, the harbor and spike field, the lock**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/agna_qela.nbt $S/pieces/canal_lock.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py agna_qela.nbt --out build/shots/water --yaw 0.7 --pitch 0.6 --suffix _t08_overview
python build_scripts/render_textured.py agna_qela.nbt --out build/shots/water --yaw 0.7 --pitch 0.5 --cut z --hide minecraft:water --suffix _t08_cutz_nowater
python build_scripts/render_textured.py agna_qela.nbt --out build/shots/water --yaw 0.0 --pitch 0.3 --suffix _t08_harbor
python build_scripts/render_textured.py canal_lock.nbt --out build/shots/water --dist 30 --suffix _t08_water
python build_scripts/render_textured.py canal_lock.nbt --out build/shots/water --dist 30 --cut z --hide minecraft:water --suffix _t08_cutz_nowater
python .claude/skills/rendering-minecraft-structures/block_census.py $S/agna_qela.nbt
```

Every render must print `(ok)`; the only acceptable `MISSING` entry is none (Plan B's blocks are
not in this template yet). Open all five PNGs and check, specifically:
- the city reads as a cliff: platform walls rising sheer above the harbor, the terrace stepping up behind;
- `_t08_harbor`: the spike field is a forest of blue-ice spikes **leaning away from the city** (toward +z), distinct from the packed-ice harbor floor — blue on white must read here, not only in the flat renderer; the lane in front of the lock mouth is clear;
- the ice gate in the south wall has a whale-bone frame and blue-ice portcullis teeth;
- `_t08_cutz_nowater`: dwelling interiors show two bone ribs under each dome; canal beds show the sea-lantern grid; the lock chamber is empty down to its floor;
- `canal_lock_t08_cutz_nowater`: bone ribs in both chamber walls, the 3x3 upper gate, the lantern grid, the stone in the near wall;
- the white concrete trim is a band, not a chessboard.
Paste the census's top 15 lines into the task report.

- [ ] **Step 6: Run the GameTests; prove the Python/Java geometry agreement can fail**

Run `runGameTestServer`. Expected: `All <N> required tests passed :)`, including
`agnaqelatemplateloads`, `canallockpiecetemplateloads`, `canallockrisesintherealtemplate`.

Break it (a Python/Java geometry drift): in `canal_lock.py` change the mirrored constant
`WIDTH = 3` to `WIDTH = 2` and replace the line `W.assert_at_least(b, 'canal_lock', GATE_BLOCK, 9)`
with `pass`, then re-run `canal_lock.py` (it writes a 2-wide chamber). Expected:
`canallockrisesintherealtemplate` FAILS ("the water level must really rise": the Java geometry's
third column is a wall in this build). Restore both lines and re-run the script.
Break it again: in `canal_lock.py` delete the wall-lantern loop (`for a in (-6, -2, 2, 6):`) and
comment out the two `assert_surfaces_lit` calls, re-run it. Expected:
`canallockrisesintherealtemplate` FAILS on "the risen surface must never freeze in the snow".
Restore both and re-run the script; green.

- [ ] **Step 7: Commit**

```bash
git add build_scripts/water/canal_lock.py build_scripts/water/agna_qela.py build_scripts/water/generate_water_worldgen.py \
  src/main/resources/data/avatarbending/structures/water/agna_qela.nbt \
  src/main/resources/data/avatarbending/structures/water/pieces/canal_lock.nbt \
  src/main/resources/data/avatarbending/worldgen src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java
git commit -m "feat(water-world): Agna Qel'a city core, the canal lock piece and jigsaw placement

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 9: The Royal Palace and the warriors' armory

Water spec section 3, Royal Palace: "highest tier. Multi-tiered pyramid of packed ice, grand
staircase flanked by totem poles of animal spirits, ringed by a pool with artificial waterfalls
fed from pipes below; interior arch on four pillars, two cauldron-shaped ice sculptures, Water
Tribe insignia carvings, an artificial waterfall behind the arch." Armory: "on the warrior
training grounds; doubles as the war-planning room. Weapon racks, and a few captured Fire Nation
uniforms on stands." Adept scrolls are looted in both (Task 7's tables). Ruling C-17 for the
uniforms. Waterfalls use one rule, stated in the script: a lone water source with air beneath
only falls (vanilla spreads a source sideways only beside two or more other sources), so every
waterfall pours into a rimmed basin or the pool and never floods a floor.

Pieces (piece y 0 = the city terrace's top layer, city y 12): palace **27 x 26 x 33** at city
(35, 12, 33); armory **21 x 10 x 17** at city (9, 12, 38).

**Files:**
- Create: `build_scripts/water/agna_qela_palace.py`
- Modify: `build_scripts/water/agna_qela.py` (`LOTS`)
- Create (generated): `.../structures/water/pieces/agna_qela_palace.nbt`, `.../pieces/agna_qela_armory.nbt`; regenerated `.../water/agna_qela.nbt`
- Modify: `WaterStructureTemplateGameTests.java` (append)

**Interfaces:**
- Consumes: `water_nbt`; `avatarbending:totem_pole[facing,section]`, `carved_ice_*` (Task 2); loot tables `agna_qela_palace`, `agna_qela_armory` (Task 7); Plan B weapon ids (`bone_spear`, `water_tribe_axe`, `whale_tooth_scimitar`, `whale_tooth_machete`, `boomerang`).
- Produces: `agna_qela_palace.palace_piece()` and `armory_piece()` → `(blocks, entities)`; templates `avatarbending:water/pieces/agna_qela_palace`, `.../agna_qela_armory`.

- [ ] **Step 1: Write the failing template test**

Append inside `WaterStructureTemplateGameTests` (no new imports):

```java
    // ------------------------------------------------------------------ Task 9: palace + armory

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void palaceAndArmoryTemplatesLoad(GameTestHelper helper) {
        StructureTemplate palace = template(helper, "water/pieces/agna_qela_palace", 27, 26, 33);
        helper.assertTrue(count(palace, WaterBlocks.TOTEM_POLE.get()) >= 12, "the grand staircase is flanked by totem poles");
        helper.assertTrue(count(palace, Blocks.BONE_BLOCK) >= 30, "the hall's arch on four pillars is whale bone");
        StructureTemplate armory = template(helper, "water/pieces/agna_qela_armory", 21, 10, 17);
        helper.assertTrue(count(armory, Blocks.BONE_BLOCK) >= 40, "whale-bone roof beams span the armory");
        helper.succeed();
    }
```

Run `runGameTestServer`: `palaceandarmorytemplatesload` FAILS (template missing).

- [ ] **Step 2: Write the palace and armory script**

Create `build_scripts/water/agna_qela_palace.py`:

```python
"""The Northern Water Tribe Royal Palace and the warriors' armory (water spec section 3).

Palace, canon: the highest tier; a multi-tiered pyramid of packed ice; a grand staircase
flanked by totem poles of animal spirits; ringed by a pool with artificial waterfalls fed from
pipes below; inside, an arch on four pillars, two cauldron-shaped ice sculptures, Water Tribe
insignia carvings and an artificial waterfall behind the arch. Adept scrolls are found here.

Armory, canon: on the warrior training grounds; doubles as the war-planning room; weapon racks
and a few captured Fire Nation uniforms on stands. Adept scrolls are found here too.

Piece y=0 is the city terrace's top layer (city y 12); walk level on the terrace is y 1.

    python build_scripts/water/agna_qela_palace.py     # writes pieces/agna_qela_palace.nbt
                                                        #    and pieces/agna_qela_armory.nbt
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

PALACE_SIZE = (27, 26, 33)
ARMORY_SIZE = (21, 10, 17)
ICE = [('minecraft:packed_ice', 7), ('minecraft:blue_ice', 1)]
ADEPT_PALACE = 'avatarbending:chests/water/agna_qela_palace'
ADEPT_ARMORY = 'avatarbending:chests/water/agna_qela_armory'
FIRE_NATION_RED = 0x9E2A1E


def totem_column(b, x, y, z, direction):
    for k, section in enumerate(('base', 'middle', 'top')):
        W.facing(b, (x, y + k, z), 'avatarbending:totem_pole', direction, {'section': section})


def palace_piece():
    b, entities = {}, []
    # the palace plateau: y 0..5, walk y 6
    W.fill(b, 0, 0, 0, 26, 4, 26, 'minecraft:packed_ice')
    W.fill_tex(b, 0, 5, 0, 26, 5, 26, [('minecraft:snow_block', 2), ('minecraft:packed_ice', 3)], 7)
    for x in range(27):
        W.put(b, (x, 4, 26), 'minecraft:light_blue_concrete')
        W.put(b, (x, 5, 26), 'minecraft:white_concrete')
    # grand staircase down to the terrace (z 27..32), flanked by totem poles
    for k in range(6):
        z = 27 + k
        top = 5 - k
        for x in range(10, 17):
            if top > 0:
                W.fill(b, x, 0, z, x, top - 1, z, 'minecraft:packed_ice')
            W.stair(b, (x, top, z), 'minecraft:quartz_stairs', 'north')
    totem_column(b, 8, 1, 32, 'south')
    totem_column(b, 18, 1, 32, 'south')
    totem_column(b, 8, 6, 25, 'south')
    totem_column(b, 18, 6, 25, 'south')
    # the pool ring hugging the pyramid base, flush with the plateau, lit from below
    for x in range(3, 24):
        for z in range(3, 24):
            if x in (3, 23) or z in (3, 23):
                W.put(b, (x, 4, z), 'minecraft:sea_lantern' if (x + z) % 3 == 0 else 'minecraft:packed_ice')
                W.water(b, (x, 5, z))
    for x in range(4, 23, 6):                    # the feeding pipes: whale bone in the pool bed
        W.bone(b, (x, 3, 3), 'z')
    for x in (12, 13, 14):                       # a bridge over the ring at the entrance
        W.slab(b, (x, 6, 23), 'minecraft:smooth_quartz_slab')
    # the pyramid: three tiers of packed ice with painted trim courses
    tiers = [(4, 22, 6, 11), (7, 19, 12, 16), (10, 16, 17, 21)]
    for lo, hi, y0, y1 in tiers:
        for x in range(lo, hi + 1):
            for z in range(lo, hi + 1):
                for y in range(y0, y1 + 1):
                    corner = x in (lo, hi) and z in (lo, hi)
                    W.put(b, (x, y, z), 'minecraft:blue_ice' if corner else W.tex(ICE, x, y, z, 11))
                if x in (lo, hi) or z in (lo, hi):
                    W.put(b, (x, y1, z), 'minecraft:white_concrete')
                    W.put(b, (x, y1 - 1, z), 'minecraft:light_blue_concrete')
    W.fill(b, 11, 22, 11, 15, 22, 15, 'minecraft:blue_ice')
    W.fill(b, 12, 23, 12, 14, 23, 14, 'minecraft:white_concrete')
    # the hall inside tier one
    W.hollow(b, 5, 6, 5, 21, 10, 21)
    W.fill_tex(b, 5, 5, 5, 21, 5, 21, [('minecraft:white_concrete', 1), ('minecraft:packed_ice', 3)], 12)
    W.hollow(b, 12, 6, 22, 14, 9, 22)            # the entrance
    W.facing(b, (13, 10, 22), 'avatarbending:carved_ice_wave', 'south')
    # the arch on four pillars: whale-bone pillars and lintels spanning the hall
    for x, z in ((9, 9), (17, 9), (9, 17), (17, 17)):
        for y in range(6, 10):
            W.bone(b, (x, y, z))
    for x in range(9, 18):
        W.bone(b, (x, 10, 9), 'x')
        W.bone(b, (x, 10, 17), 'x')
    for z in range(9, 18):
        W.bone(b, (9, 10, z), 'z')
        W.bone(b, (17, 10, z), 'z')
    # two cauldron-shaped ice sculptures
    for cx in (7, 19):
        W.put(b, (cx, 6, 13), 'minecraft:packed_ice')
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if dx or dz:
                    W.put(b, (cx + dx, 7, 13 + dz), 'minecraft:blue_ice')
    # insignia carvings on the inner walls
    for x in (8, 13, 18):
        W.facing(b, (x, 8, 5), 'avatarbending:carved_ice_moon', 'south')
    for z in (8, 18):
        W.facing(b, (5, 8, z), 'avatarbending:carved_ice_ancestor', 'east')
        W.facing(b, (21, 8, z), 'avatarbending:carved_ice_ancestor', 'west')
    # the artificial waterfall behind the arch. A lone source with air beneath only falls
    # (FlowingFluid spreads a source sideways only beside >= 2 other sources), so it pours
    # straight down against the back wall into a rimmed basin and never floods the hall.
    W.water(b, (13, 10, 5))
    W.water(b, (13, 6, 5))
    for pos in ((12, 6, 5), (14, 6, 5), (13, 6, 6)):
        W.put(b, pos, 'minecraft:packed_ice')
    W.lantern(b, (11, 6, 8))
    W.lantern(b, (15, 6, 8))
    W.lantern(b, (13, 6, 15))
    # outer waterfalls: a whale-bone spout on the south face over the ring, its source
    # hanging beneath the spout and falling into the pool
    for x in (7, 19):
        W.bone(b, (x, 10, 23), 'z')
        W.water(b, (x, 9, 23))
        W.hollow(b, x, 6, 23, x, 8, 23)
    W.chest(b, (6, 6, 20), 'east', ADEPT_PALACE)
    W.chest(b, (20, 6, 20), 'west', ADEPT_PALACE)
    return b, entities


def armory_piece():
    b, entities = {}, []
    wall = [('minecraft:packed_ice', 5), ('minecraft:snow_block', 3)]
    # the building: x 0..20, z 0..10; the training yard: z 11..16
    W.fill(b, 0, 0, 0, 20, 0, 16, 'minecraft:packed_ice')
    for x in range(21):
        for z in range(11):
            edge = x in (0, 20) or z in (0, 10)
            for y in range(1, 7):
                W.put(b, (x, y, z), W.tex(wall, x, y, z, 21) if edge else 'minecraft:air')
            W.put(b, (x, 7, z), 'minecraft:packed_ice')
    for x in range(2, 20, 3):                    # whale-bone roof beams across the span
        for z in range(1, 10):
            W.bone(b, (x, 6, z), 'z')
    W.hollow(b, 9, 1, 10, 11, 3, 10)             # the doors, onto the yard
    W.facing(b, (10, 4, 10), 'avatarbending:carved_ice_wave', 'south')
    for x in (0, 20):
        W.put(b, (x, 3, 5), 'minecraft:ice')     # ice windows; the lanterns stay 6+ away
    # the war-planning table
    W.fill(b, 8, 1, 4, 12, 1, 5, 'minecraft:spruce_planks')
    W.put(b, (10, 2, 4), 'minecraft:cartography_table')
    W.lantern(b, (10, 1, 7))
    W.lantern(b, (4, 1, 2))
    W.lantern(b, (16, 1, 2))
    # weapon racks: item frames on the north wall (Plan B weapons)
    weapons = ['avatarbending:bone_spear', 'avatarbending:water_tribe_axe',
               'avatarbending:whale_tooth_scimitar', 'avatarbending:whale_tooth_machete',
               'avatarbending:boomerang', 'avatarbending:bone_spear']
    for i, item in enumerate(weapons):
        entities.append(W.item_frame(3 + i * 3, 3, 1, 'south', item))
    # captured Fire Nation uniforms on stands (red-dyed leather: 1E's armor is not on this branch)
    for x in (3, 6):
        entities.append(W.armor_stand(x, 1, 8, 180.0, [
            W.dyed('minecraft:leather_boots', FIRE_NATION_RED),
            W.dyed('minecraft:leather_leggings', FIRE_NATION_RED),
            W.dyed('minecraft:leather_chestplate', FIRE_NATION_RED),
            W.dyed('minecraft:leather_helmet', 0x2B2B2B)]))
    W.chest(b, (18, 1, 8), 'west', ADEPT_ARMORY)
    # the training yard: hay-bale targets and a low snow kerb
    for x in range(21):
        W.put(b, (x, 1, 16), 'minecraft:snow_block')
    for x in (4, 10, 16):
        W.put(b, (x, 1, 13), 'minecraft:hay_block', {'axis': 'y'})
        W.put(b, (x, 2, 13), 'minecraft:target')
    return b, entities


def main():
    palace, pal_entities = palace_piece()
    W.assert_no_melting(palace, 'palace')
    W.assert_at_least(palace, 'palace', 'avatarbending:totem_pole', 12)
    W.assert_at_least(palace, 'palace', 'minecraft:bone_block', 30)
    W.assert_surfaces_lit(palace, PALACE_SIZE, 3, 3, 23, 23, 'palace pool', minimum=10,
                          water_only=True)
    W.print_census(palace, 'agna_qela_palace')
    W.save(os.path.join(W.PIECES, 'agna_qela_palace.nbt'), palace, PALACE_SIZE, pal_entities)
    armory, arm_entities = armory_piece()
    W.assert_no_melting(armory, 'armory')
    W.assert_at_least(armory, 'armory', 'minecraft:bone_block', 40)
    W.auto_connect(armory)
    W.print_census(armory, 'agna_qela_armory')
    W.save(os.path.join(W.PIECES, 'agna_qela_armory.nbt'), armory, ARMORY_SIZE, arm_entities)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/agna_qela_palace.py`
Expected: `wrote ...pieces\agna_qela_palace.nbt  size=(27, 26, 33)  cells=7836  entities=0` and
`wrote ...pieces\agna_qela_armory.nbt  size=(21, 10, 17)  cells=2001  entities=8` (two censuses
before them). Its asserts: no melting, >= 12 totem sections, >= 30 bone blocks in the palace,
>= 40 in the armory, the pool ring lit to block light >= 10.

- [ ] **Step 3: Put them into the city**

In `build_scripts/water/agna_qela.py` add to `LOTS`:

```python
LOTS = [
    ('agna_qela_palace', 'palace_piece', (35, 12, 33)),
    ('agna_qela_palace', 'armory_piece', (9, 12, 38)),
]
```

Run: `python build_scripts/water/agna_qela.py`
Expected: `wrote ...\agna_qela.nbt  size=(96, 40, 112)` with more cells and `entities=8`.

- [ ] **Step 4: Render and look**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/agna_qela.nbt $S/pieces/agna_qela_palace.nbt $S/pieces/agna_qela_armory.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py agna_qela_palace.nbt --out build/shots/water --yaw 0.4 --pitch 0.35 --suffix _t09_front
python build_scripts/render_textured.py agna_qela_palace.nbt --out build/shots/water --cut z --hide minecraft:water --suffix _t09_cutz_nowater
python build_scripts/render_textured.py agna_qela_armory.nbt --out build/shots/water --cut z --dist 40 --suffix _t09_cutz
python build_scripts/render_textured.py agna_qela.nbt --out build/shots/water --yaw 0.7 --pitch 0.6 --suffix _t09_city
python .claude/skills/rendering-minecraft-structures/block_census.py $S/pieces/agna_qela_palace.nbt
python .claude/skills/rendering-minecraft-structures/block_census.py $S/pieces/agna_qela_armory.nbt
```

All `(ok)`. Check: the three-tier pyramid with white/light-blue trim courses; the grand staircase
flanked by the two carved totem columns at its foot and head; the pool ring hugging the base
with two whale-bone spouts and their falling water (unhidden shot); in the cutaway, the four
bone pillars and bone lintels framing the arch, both cauldron-shaped blue-ice bowls, the moon
carvings on the back wall, the back-wall waterfall landing in its rimmed basin, both chests
reachable; in the armory, bone beams across the whole roof span, the weapon frames on the north
wall, two red-dyed uniform stands, the cartography table, the hay-bale targets in the yard.
The item frames and armor stands are entities: the renderer may not draw them — confirm them
in the census's entity count (8) instead.

- [ ] **Step 5: Run the GameTests; prove the test can fail**

Run `runGameTestServer`. Expected: `All <N> required tests passed :)` including
`palaceandarmorytemplatesload`. Break it: in `agna_qela_palace.py` change
`totem_column(b, 18, 1, 32, 'south')` to a comment and delete the matching `assert_at_least`
totem line, re-run the script. Expected: `palaceandarmorytemplatesload` FAILS (">= 12 totem
poles"). Restore both, re-run `agna_qela_palace.py` and `agna_qela.py`; green.

- [ ] **Step 6: Commit**

```bash
git add build_scripts/water/agna_qela_palace.py build_scripts/water/agna_qela.py \
  src/main/resources/data/avatarbending/structures/water/pieces/agna_qela_palace.nbt \
  src/main/resources/data/avatarbending/structures/water/pieces/agna_qela_armory.nbt \
  src/main/resources/data/avatarbending/structures/water/agna_qela.nbt \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java
git commit -m "feat(water-world): the Royal Palace and the armory of Agna Qel'a

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 10: Pakku's school and the healing huts — the trial sites, run for real

Water spec section 3: "Pakku's school — open ice courtyard with training targets and a water
channel. Awakening trial." "Healing huts — small ice classrooms containing chi-path mannequins —
custom blocks with glowing line textures. Master trial part one." This task builds both and then
runs Tasks 3 and 4's trials **inside the real templates**, which proves the builds are
well-formed trial sites (eight distinct postures within the lectern's reach; a contiguous carved
route with branches).

Pieces (y 0 = terrace top): school **25 x 8 x 25** at city (64, 12, 6); two healing huts
**11 x 8 x 11** at city (7, 12, 7) and (20, 12, 7). The school's water channel is lit from its
bed; the huts' interiors use soul lanterns (light 10) because their ice windows melt above 11.

**Files:**
- Create: `build_scripts/water/agna_qela_school.py`
- Modify: `build_scripts/water/agna_qela.py` (`LOTS`)
- Create (generated): `.../pieces/pakku_school.nbt`, `.../pieces/healing_hut.nbt`; regenerated `agna_qela.nbt`
- Modify: `WaterStructureTemplateGameTests.java` (append)

**Interfaces:**
- Consumes: `avatarbending:masters_lectern[facing]`, `training_target[posture,lit]` (Task 3); `chi_path_mannequin[facing]`, `chi_path_node[step,branch,lit]` (Task 4); `AwakeningTrialGameTests.DRILL_TIMEOUT`, `strikeEveryLitTarget` (Task 3); `HealingHutTrialGameTests.route` (Task 4); loot `agna_qela_novice`.
- Produces: `agna_qela_school.school_piece()`, `healing_hut_piece()`; `ROUTE`, `BRANCHES`, `MANNEQUIN_HEAD`, `target_positions()`; templates `avatarbending:water/pieces/pakku_school`, `.../healing_hut`.

- [ ] **Step 1: Write the failing template tests**

Add imports to `WaterStructureTemplateGameTests.java`:

```java
import com.avatarbending.block.water.TrainingTargetBlock;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.worldgen.water.AwakeningDrill;
import com.avatarbending.worldgen.water.HealingHutTrial;
import java.util.List;
```

Append inside the class:

```java
    // ------------------------------------------------------------------ Task 10: school + healing hut

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void schoolAndHutTemplatesLoad(GameTestHelper helper) {
        StructureTemplate school = template(helper, "water/pieces/pakku_school", 25, 8, 25);
        helper.assertTrue(count(school, WaterBlocks.TRAINING_TARGET.get()) == 8, "one target per scroll posture");
        helper.assertTrue(count(school, WaterBlocks.MASTERS_LECTERN.get()) == 1, "one master's lectern");
        StructureTemplate hut = template(helper, "water/pieces/healing_hut", 11, 8, 11);
        helper.assertTrue(count(hut, WaterBlocks.CHI_PATH_MANNEQUIN.get()) == 1, "one mannequin per hut");
        helper.assertTrue(count(hut, WaterBlocks.CHI_PATH_NODE.get()) == 10, "six route nodes and four branches");
        helper.succeed();
    }

    @GameTest(template = "water/pieces/pakku_school", timeoutTicks = AwakeningTrialGameTests.DRILL_TIMEOUT,
            batch = "water_drill_school")
    public static void awakeningDrillPassesInThePakkuSchoolTemplate(GameTestHelper helper) {
        BlockPos lectern = WaterWorldTestSupport.findOne(helper, s -> s.is(WaterBlocks.MASTERS_LECTERN.get()), "lectern");
        List<BlockPos> targets = WaterWorldTestSupport.findAll(helper, s -> s.getBlock() instanceof TrainingTargetBlock);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        helper.useBlock(lectern, student);
        helper.assertTrue(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(lectern)),
                "the school's lectern must find all eight of the courtyard's targets");
        AwakeningTrialGameTests.strikeEveryLitTarget(helper, student, targets);
        helper.succeedWhen(() -> helper.assertTrue(WaterWorldTestSupport.state(student).getElement() == Element.WATER,
                "the drill in the real courtyard awakens water"));
    }

    @GameTest(template = "water/pieces/healing_hut")
    public static void healingTrialPassesInTheHutTemplate(GameTestHelper helper) {
        BlockPos head = WaterWorldTestSupport.findOne(helper, s -> s.is(WaterBlocks.CHI_PATH_MANNEQUIN.get()), "mannequin");
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(head, adept);
        for (BlockPos node : HealingHutTrialGameTests.route(helper)) helper.useBlock(node, adept);
        BenderState state = WaterWorldTestSupport.state(adept);
        helper.assertTrue(state.hasLearned(HealingHutTrial.HEALING_ID) && state.getTier() == MasteryTier.MASTER,
                "the hut's carved figure is a well-formed route that teaches Healing");
        helper.succeed();
    }
```

Run `runGameTestServer`: the three new tests FAIL/error (templates missing).

- [ ] **Step 2: Write the school and hut script**

Create `build_scripts/water/agna_qela_school.py`:

```python
"""Pakku's waterbending school and the healing huts (water spec sections 2.2 and 3).

School, canon: an open ice courtyard with training targets and a water channel, where the
master drills the scroll form. The awakening trial runs here: the master's lectern lights the
eight posture targets in the order of the scroll's figures (core/water/WaterScrollForm).

Healing huts, canon: "small classroom-like structures, housing mannequins with human chi paths
carved into them". The master trial part one runs here: route the water along the carved
path, in order, without crossing a branch, against the timer (core/water/ChiPathRoute).

Piece y=0 is the city terrace's top layer (city y 12); walk level is y 1.

    python build_scripts/water/agna_qela_school.py     # writes pieces/pakku_school.nbt
                                                        #    and pieces/healing_hut.nbt
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

SCHOOL_SIZE = (25, 8, 25)
HUT_SIZE = (11, 8, 11)
NOVICE_LOOT = 'avatarbending:chests/water/agna_qela_novice'
CENTER = (12, 13)
TARGET_RADIUS = 7
LECTERN = (12, 1, 2)

# The carved chi path on the mannequin board (x, y on the wall plane z = 1).
MANNEQUIN_HEAD = (5, 5)
ROUTE = [(5, 4), (5, 3), (5, 2), (6, 2), (7, 2), (7, 1)]
BRANCHES = [(4, 4), (6, 4), (4, 2), (6, 1)]


def target_positions():
    """Eight targets on a ring, posture i at 45*i degrees clockwise from north, so the lit
    target visibly travels around the courtyard as the form proceeds ("moving targets")."""
    out = []
    for i in range(8):
        a = math.radians(45 * i)
        out.append((CENTER[0] + round(TARGET_RADIUS * math.sin(a)),
                    CENTER[1] - round(TARGET_RADIUS * math.cos(a))))
    return out


def school_piece():
    b, entities = {}, []
    W.fill_tex(b, 0, 0, 0, 24, 0, 24, [('minecraft:packed_ice', 4), ('minecraft:snow_block', 1)], 31)
    for x in range(25):                          # a low snow kerb around the courtyard
        for z in range(25):
            if x in (0, 24) or z in (0, 24):
                W.put(b, (x, 1, z), 'minecraft:snow_block')
    for z in range(2, 23):                       # the water channel along the west side
        for x in (1, 2):
            if x == 1 and z % 3 == 0:
                W.put(b, (x, 0, z), 'minecraft:sea_lantern')
            else:
                W.water(b, (x, 0, z))
    # the master's lectern on a dais, backed by a carved ancestor wall
    W.fill(b, 10, 1, 1, 14, 1, 1, 'minecraft:packed_ice')
    W.fill(b, 10, 2, 1, 14, 3, 1, 'minecraft:packed_ice')
    W.facing(b, (12, 3, 1), 'avatarbending:carved_ice_ancestor', 'south')
    W.facing(b, LECTERN, 'avatarbending:masters_lectern', 'south')
    for i, (x, z) in enumerate(target_positions()):
        W.put(b, (x, 1, z), 'minecraft:packed_ice')
        W.put(b, (x, 2, z), 'avatarbending:training_target', {'posture': str(i), 'lit': 'false'})
    # whale-bone arch over the courtyard entrance
    for y in range(1, 6):
        W.bone(b, (9, y, 24))
        W.bone(b, (15, y, 24))
    for x in range(9, 16):
        W.bone(b, (x, 6, 24), 'x')
    W.hollow(b, 10, 1, 24, 14, 5, 24)
    W.facing(b, (12, 7, 24), 'avatarbending:carved_ice_wave', 'south')
    for x, z in ((3, 3), (21, 3), (3, 21), (21, 21)):
        W.lantern(b, (x, 1, z), soul=True)
    W.chest(b, (22, 1, 2), 'west', NOVICE_LOOT)
    return b, entities


def healing_hut_piece():
    b, entities = {}, []
    wall = [('minecraft:packed_ice', 4), ('minecraft:snow_block', 2)]
    W.fill(b, 0, 0, 0, 10, 0, 10, 'minecraft:packed_ice')
    W.fill(b, 3, 0, 3, 7, 0, 7, 'minecraft:white_concrete')
    for x in range(11):
        for z in range(11):
            edge = x in (0, 10) or z in (0, 10)
            for y in range(1, 5):
                W.put(b, (x, y, z), W.tex(wall, x, y, z, 41) if edge else 'minecraft:air')
            W.put(b, (x, 5, z), 'minecraft:packed_ice')
    W.fill(b, 2, 6, 2, 8, 6, 8, 'minecraft:snow_block')
    for x in range(1, 10):                       # whale-bone ribs under the roof
        W.bone(b, (x, 4, 4), 'x')
        W.bone(b, (x, 4, 7), 'x')
    W.put(b, (0, 2, 5), 'minecraft:ice')
    W.put(b, (10, 2, 5), 'minecraft:ice')
    W.hollow(b, 5, 1, 10, 5, 2, 10)
    W.facing(b, (5, 3, 10), 'avatarbending:carved_ice_ancestor', 'south')
    # the mannequin board on the north wall: head block, carved route, dead-end branches
    hx, hy = MANNEQUIN_HEAD
    W.facing(b, (hx, hy, 1), 'avatarbending:chi_path_mannequin', 'south')
    for step, (x, y) in enumerate(ROUTE):
        W.put(b, (x, y, 1), 'avatarbending:chi_path_node',
              {'step': str(step), 'branch': 'false', 'lit': 'false'})
    for x, y in BRANCHES:
        W.put(b, (x, y, 1), 'avatarbending:chi_path_node',
              {'step': '0', 'branch': 'true', 'lit': 'false'})
    W.lantern(b, (8, 1, 8), soul=True)
    W.chest(b, (1, 1, 9), 'east', NOVICE_LOOT)
    return b, entities


def main():
    school, s_ent = school_piece()
    W.assert_no_melting(school, 'pakku_school')
    assert sum(1 for v in school.values() if v[0] == 'avatarbending:training_target') == 8
    W.assert_surfaces_lit(school, SCHOOL_SIZE, 1, 2, 2, 22, 'school channel', minimum=10,
                          water_only=True)
    W.print_census(school, 'pakku_school')
    W.save(os.path.join(W.PIECES, 'pakku_school.nbt'), school, SCHOOL_SIZE, s_ent)
    hut, h_ent = healing_hut_piece()
    W.assert_no_melting(hut, 'healing_hut')
    W.print_census(hut, 'healing_hut')
    W.save(os.path.join(W.PIECES, 'healing_hut.nbt'), hut, HUT_SIZE, h_ent)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/agna_qela_school.py`
Expected: `wrote ...pieces\pakku_school.nbt  size=(25, 8, 25)  cells=794` and
`wrote ...pieces\healing_hut.nbt  size=(11, 8, 11)  cells=775`.

- [ ] **Step 3: Put them into the city**

Add to `LOTS` in `agna_qela.py` (after the palace rows):

```python
    ('agna_qela_school', 'school_piece', (64, 12, 6)),
    ('agna_qela_school', 'healing_hut_piece', (7, 12, 7)),
    ('agna_qela_school', 'healing_hut_piece', (20, 12, 7)),
```

Run `python build_scripts/water/agna_qela.py` (asserts still pass).

- [ ] **Step 4: Render and look**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/agna_qela.nbt $S/pieces/pakku_school.nbt $S/pieces/healing_hut.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py pakku_school.nbt --out build/shots/water --yaw 0.7 --pitch 0.8 --suffix _t10_courtyard
python build_scripts/render_textured.py healing_hut.nbt --out build/shots/water --cut z --dist 22 --suffix _t10_cutz
python build_scripts/render_textured.py healing_hut.nbt --out build/shots/water --yaw 3.14 --pitch 0.2 --cut z --dist 22 --suffix _t10_mannequin
python build_scripts/render_textured.py agna_qela.nbt --out build/shots/water --yaw 0.7 --pitch 0.6 --suffix _t10_city
python .claude/skills/rendering-minecraft-structures/block_census.py $S/pieces/pakku_school.nbt
python .claude/skills/rendering-minecraft-structures/block_census.py $S/pieces/healing_hut.nbt
```

All `(ok)`. Check: the eight targets stand on ice plinths in a ring around the courtyard, the
lectern on its dais at the north with the carved ancestor behind it, the lit-bed water channel
along the west side, the whale-bone entrance arch; in the hut cutaway the mannequin board on
the north wall reads as a figure (head block, a spine of nodes, the branch stubs beside it), two
bone ribs under the roof, the soul lantern, the ice windows in the side walls. If the
`_t10_mannequin` angle does not face the north wall, try `--yaw 0` and keep whichever shows the
board; report the value used.

- [ ] **Step 5: Run the GameTests; prove the real-template tests can fail**

Run `runGameTestServer`. Expected: `All <N> required tests passed :)`, including
`schoolandhuttemplatesload`, `awakeningdrillpassesinthepakkuschooltemplate`,
`healingtrialpassesinthehuttemplate`.

Break it: in `healing_hut_piece()` change `{'step': str(step), ...}` to
`{'step': str(step + 1), ...}` (a mis-carved figure numbered 1..6) and re-run the script.
Expected: `healingtrialpassesinthehuttemplate` FAILS — the mannequin refuses a figure whose steps
are not 0..n-1 (`ChiPathRoute.isWellFormed`), so nothing is learned. Restore.
Break it again: in `target_positions()` change `range(8)` to `range(7)`, and in `main()` the
`== 8` assert to `== 7`, and re-run. Expected:
`awakeningdrillpassesinthepakkuschooltemplate` FAILS ("the school's lectern must find all eight
of the courtyard's targets"). Restore, re-run `agna_qela_school.py` and `agna_qela.py`; green.

- [ ] **Step 6: Commit**

```bash
git add build_scripts/water/agna_qela_school.py build_scripts/water/agna_qela.py \
  src/main/resources/data/avatarbending/structures/water/pieces/pakku_school.nbt \
  src/main/resources/data/avatarbending/structures/water/pieces/healing_hut.nbt \
  src/main/resources/data/avatarbending/structures/water/agna_qela.nbt \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java
git commit -m "feat(water-world): Pakku's school and the healing huts, trials verified in-template

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 11: The Spirit Oasis — the walled garden that never freezes

Water spec section 3: "a secluded cove at the base of a waterfall behind the chief's temple,
perpetually warm, verdant and tropical despite the surrounding ice ... a Chinese garden —
enclosed walls, pond, rock works, trees and flowers, a moon gate and a moon bridge. Two koi
circle in the pond." Block translation: "a walled pocket of grass, flowers, jungle/azalea foliage
and a small pond, sealed off with packed ice walls so the contrast is visible from outside. No
snow layer inside, no ice on the water — an explicit biome/temperature override so it never
freezes. Custom moon gate and a small arched moon bridge. Two custom koi entities on a fixed
circling path. Offerings placed beneath the gate on a full moon. This is where the vial of
Spirit Oasis water is obtained" (Plan B's `spirit_oasis_spring`, placed at the pond's edge).

The override, ruling C-5: invisible `minecraft:light` blocks (level 15) on a 4-block grid, above
every canopy and along both sides of the bridge. Vanilla's `Biome.shouldFreeze` / `shouldSnow`
return false wherever block light >= 10; the script's light estimate proves it before writing,
and the GameTest proves it with the real snowy-plains biome logic on the placed template.

Piece **27 x 16 x 27** (y 0 foundation, grass at y 2 = city terrace top) at city (35, 10, 5),
north of the palace: its moon gate opens south toward the palace plateau.

**Files:**
- Create: `build_scripts/water/spirit_oasis.py`
- Modify: `build_scripts/water/agna_qela.py` (`LOTS`)
- Create (generated): `.../pieces/spirit_oasis.nbt`; regenerated `agna_qela.nbt`
- Modify: `WaterStructureTemplateGameTests.java` (append)

**Interfaces:**
- Consumes: `avatarbending:moon_gate_arc[facing,corner]` (Task 2), `moon_gate_threshold` (Task 5), entity `avatarbending:spirit_koi` with NBT `Variant`, `Radius`, `Phase` (Task 5), Plan B's `avatarbending:spirit_oasis_spring`.
- Produces: `spirit_oasis.piece()`; template `avatarbending:water/pieces/spirit_oasis`; `THRESHOLD` (13, 3, 25).

- [ ] **Step 1: Write the failing template tests**

Add imports to `WaterStructureTemplateGameTests.java`:

```java
import com.avatarbending.entity.water.SpiritKoi;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
```

Append inside the class:

```java
    // ------------------------------------------------------------------ Task 11: the Spirit Oasis

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void spiritOasisTemplateLoads(GameTestHelper helper) {
        StructureTemplate oasis = template(helper, "water/pieces/spirit_oasis", 27, 16, 27);
        helper.assertTrue(count(oasis, WaterBlocks.MOON_GATE_THRESHOLD.get()) == 1, "the offering stone beneath the gate");
        helper.assertTrue(count(oasis, WaterBlocks.MOON_GATE_ARC.get()) == 4, "the moon gate's four rounded corners");
        helper.assertTrue(count(oasis, Blocks.ICE) == 0 && count(oasis, Blocks.SNOW) == 0, "no ice, no snow inside");
        helper.succeed();
    }

    /** Snowy-plains rules at every surface of the real oasis: no freezing water, no settling snow. */
    @GameTest(template = "water/pieces/spirit_oasis", timeoutTicks = 200)
    public static void spiritOasisNeverFreezesOrSnows(GameTestHelper helper) {
        Biome snowy = snowyPlains(helper);
        ServerLevel level = helper.getLevel();
        java.util.Map<Long, BlockPos> tops = new java.util.HashMap<>();
        helper.forEveryBlockInStructure(pos -> {
            BlockState s = helper.getBlockState(pos);
            if (s.isAir() || s.is(Blocks.LIGHT)) return;
            long key = (((long) pos.getX()) << 32) ^ (pos.getZ() & 0xffffffffL);
            BlockPos top = tops.get(key);
            if (top == null || pos.getY() > top.getY()) tops.put(key, pos.immutable());
        });
        helper.succeedWhen(() -> {
            int checked = 0;
            for (BlockPos top : tops.values()) {
                BlockState s = helper.getBlockState(top);
                if (s.is(Blocks.PACKED_ICE) || s.is(Blocks.QUARTZ_BLOCK) || s.is(WaterBlocks.MOON_GATE_ARC.get())) continue;
                BlockPos abs = helper.absolutePos(top);
                if (s.is(Blocks.WATER)) {
                    helper.assertFalse(snowy.shouldFreeze(level, abs), "the pond must never freeze: " + abs
                            + " block light " + level.getBrightness(LightLayer.BLOCK, abs));
                } else {
                    helper.assertFalse(snowy.shouldSnow(level, abs.above()), "no snow may settle in the oasis: "
                            + abs.above() + " block light " + level.getBrightness(LightLayer.BLOCK, abs.above()));
                }
                checked++;
            }
            helper.assertTrue(checked > 400, "the interior surfaces were all examined (" + checked + ")");
        });
    }

    @GameTest(template = "water/pieces/spirit_oasis")
    public static void spiritOasisTemplateSpawnsTuiAndLa(GameTestHelper helper) {
        BlockPos threshold = helper.absolutePos(WaterWorldTestSupport.findOne(helper,
                s -> s.is(WaterBlocks.MOON_GATE_THRESHOLD.get()), "threshold"));
        List<SpiritKoi> koi = helper.getLevel().getEntitiesOfClass(SpiritKoi.class, new AABB(threshold).inflate(30));
        helper.assertTrue(koi.size() == 2, "Tui and La both swim in the pond, found " + koi.size());
        helper.assertTrue(koi.stream().anyMatch(k -> k.getVariant() == SpiritKoi.TUI)
                && koi.stream().anyMatch(k -> k.getVariant() == SpiritKoi.LA), "one white Tui, one black La");
        helper.succeed();
    }
```

Run `runGameTestServer`: the three new tests FAIL/error (template missing).

- [ ] **Step 2: Write the oasis**

Create `build_scripts/water/spirit_oasis.py`:

```python
"""The Spirit Oasis, inside Agna Qel'a (water spec sections 3 and 6).

Canon: a secluded cove at the base of a waterfall behind the chief's temple, perpetually warm,
verdant and tropical despite the surrounding ice; a Chinese garden -- enclosed walls, pond, rock
works, trees and flowers, a moon gate and a moon bridge; Tui (white, black forehead mark) and La
(black, white mark) circle the pond. Offerings are placed beneath the gate on a full moon; the
vial of Spirit Oasis water comes from here once (Plan B's spirit_oasis_spring).

Block translation: a walled pocket of grass, flowers, jungle/azalea foliage and a pond, sealed
off with packed-ice walls; NO snow layer inside and NO ice on the water. "An explicit
biome/temperature override so it never freezes": vanilla freezes water and settles snow only
where block light < 10 (Biome.shouldFreeze / shouldSnow, verified in the 1.20.1 jar), so the
oasis is lit throughout with invisible light blocks (level 15) -- the warmth made mechanical.
The GameTest SpiritOasisTemplateGameTests proves it with the real snowy-plains biome logic.

Piece y=0 is the foundation (city y 10); the grass is y 2 (city y 12); walk level y 3.

    python build_scripts/water/spirit_oasis.py     # writes pieces/spirit_oasis.nbt
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

SIZE = (27, 16, 27)
POND_CENTER = (13, 9)
POND_RX, POND_RZ = 6, 7
KOI_RADIUS = 3.0
THRESHOLD = (13, 3, 25)
GROUND = [('minecraft:grass_block', 6), ('minecraft:moss_block', 1), ('minecraft:podzol', 1)]
FLOWERS = ['minecraft:blue_orchid', 'minecraft:allium', 'minecraft:azure_bluet',
           'minecraft:lily_of_the_valley', 'minecraft:poppy', 'minecraft:fern', 'minecraft:grass']


def in_pond(x, z):
    return ((x - POND_CENTER[0]) / POND_RX) ** 2 + ((z - POND_CENTER[1]) / POND_RZ) ** 2 <= 1.0


def walls(b):
    """Packed-ice walls, ten high; the north wall is a two-thick ice cliff for the waterfall."""
    for x in range(27):
        for z in range(27):
            if x in (0, 26) or z in (0, 26) or z == 1:
                height = 15 if z <= 1 else 10
                for y in range(0, height):
                    W.put(b, (x, y, z), 'minecraft:packed_ice')


def garden(b):
    for x in range(1, 26):
        for z in range(2, 26):
            W.put(b, (x, 0, z), 'minecraft:dirt')
            if in_pond(x, z):
                W.put(b, (x, 0, z), 'minecraft:clay')
                W.water(b, (x, 1, z))
                W.water(b, (x, 2, z))
            else:
                W.put(b, (x, 1, z), 'minecraft:dirt')
                W.put(b, (x, 2, z), W.tex(GROUND, x, 2, z, 51))
                roll = W.noise(x, 3, z, 52)
                if roll < 0.22:
                    W.put(b, (x, 3, z), FLOWERS[int(W.noise(x, 4, z, 53) * len(FLOWERS))])
    for x, z in ((11, 5), (15, 12), (10, 14)):   # a few lily pads
        W.put(b, (x, 3, z), 'minecraft:lily_pad')
    for x, z in ((3, 16), (22, 6), (21, 17)):     # rock works
        W.put(b, (x, 3, z), 'minecraft:mossy_cobblestone')
        W.put(b, (x, 4, z), 'minecraft:mossy_cobblestone_wall', {
            'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none',
            'waterlogged': 'false'})


def tree(b, x, z, kind):
    """Small tropical trees: jungle (logs + jungle leaves) or azalea (oak log + azalea leaves)."""
    log = 'minecraft:jungle_log' if kind == 'jungle' else 'minecraft:oak_log'
    height = 6 if kind == 'jungle' else 4
    for y in range(3, 3 + height):
        W.log(b, (x, y, z), log)
    top = 3 + height
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for dy, reach in ((-1, 3), (0, 2)):  # a wider lower layer, a narrower crown
                if abs(dx) + abs(dz) > reach or (dy == -1 and dx == 0 and dz == 0):
                    continue
                if kind == 'jungle':
                    leaf = 'minecraft:jungle_leaves'
                elif W.noise(x + dx, top, z + dz, 54) < 0.4:
                    leaf = 'minecraft:flowering_azalea_leaves'
                else:
                    leaf = 'minecraft:azalea_leaves'
                W.leaves(b, (x + dx, top + dy, z + dz), leaf)
    W.light(b, (x, top + 1, z))                  # keeps snow off the canopy
    for dx, dz in ((2, 0), (-2, 0), (0, 2), (0, -2)):
        W.light(b, (x + dx, top + 1, z + dz))


def moon_gate(b):
    """A circular aperture in the south wall: a quartz ring, the four corners rounded by the
    moon_gate_arc blocks, and the offering threshold beneath it on the oasis side."""
    for x in range(10, 17):
        for y in range(2, 9):
            W.put(b, (x, y, 26), 'minecraft:quartz_block')
    for x in range(11, 16):
        for y in range(3, 8):
            W.put(b, (x, y, 26), 'minecraft:air')
    W.facing(b, (11, 7, 26), 'avatarbending:moon_gate_arc', 'north', {'corner': 'upper_left'})
    W.facing(b, (15, 7, 26), 'avatarbending:moon_gate_arc', 'north', {'corner': 'upper_right'})
    W.facing(b, (11, 3, 26), 'avatarbending:moon_gate_arc', 'north', {'corner': 'lower_left'})
    W.facing(b, (15, 3, 26), 'avatarbending:moon_gate_arc', 'north', {'corner': 'lower_right'})
    W.put(b, THRESHOLD, 'avatarbending:moon_gate_threshold')


def moon_bridge(b):
    """An arched bridge across the pond's waist, stone-white, high enough for the koi below."""
    z = POND_CENTER[1] + 3
    for x in range(6, 21):
        rise = round(2 * math.sin(math.pi * (x - 6) / 14))
        y = 3 + rise
        for dz in (0, 1):
            W.put(b, (x, y, z + dz), 'minecraft:smooth_quartz')
            if y > 3:
                W.slab(b, (x, y + 1, z + dz), 'minecraft:smooth_quartz_slab')
        W.light(b, (x, y + 2, z - 1))
        W.light(b, (x, y + 2, z + 2))


def waterfall(b):
    """The cove's waterfall: a lone source in a notch of the ice cliff falls into the pond."""
    W.water(b, (13, 13, 2))
    W.put(b, (13, 14, 2), 'minecraft:packed_ice')
    for y in range(3, 13):
        W.put(b, (13, y, 2), 'minecraft:air')


def light_grid(b):
    for x in range(2, 26, 4):
        for z in range(3, 26, 4):
            if (x, 3, z) not in b or b[(x, 3, z)][0] in FLOWERS:
                W.light(b, (x, 3, z))


def koi():
    """Tui and La, spawned at the pond's centre; each circles it (SpiritKoi keeps its spawn
    point as the centre, which survives any template rotation)."""
    cx, cz = POND_CENTER
    return [W.entity(cx + 0.5, 1.2, cz + 0.5, {
                'id': 'avatarbending:spirit_koi', 'Variant': variant, 'Radius': KOI_RADIUS,
                'Phase': phase, 'PersistenceRequired': True})
            for variant, phase in ((0, 0.0), (1, math.pi))]


def piece():
    b = {}
    walls(b)
    garden(b)
    for x, z, kind in ((4, 5, 'jungle'), (22, 20, 'jungle'), (4, 21, 'azalea'), (21, 5, 'azalea')):
        tree(b, x, z, kind)
    moon_gate(b)
    moon_bridge(b)
    waterfall(b)
    W.put(b, (13, 2, 17), 'avatarbending:spirit_oasis_spring')
    light_grid(b)
    return b, koi()


def main():
    b, entities = piece()
    W.assert_absent({p: v for p, v in b.items() if 1 <= p[0] <= 25 and 2 <= p[2] <= 25},
                    'spirit oasis interior', ('minecraft:ice', 'minecraft:snow', 'blue_ice'))
    # z from 3: row z=2 is the waterfall notch under the ice cliff's cap, part of the wall
    W.assert_surfaces_lit(b, SIZE, 1, 3, 25, 25, 'spirit oasis', minimum=10)
    W.print_census(b, 'spirit_oasis')
    W.save(os.path.join(W.PIECES, 'spirit_oasis.nbt'), b, SIZE, entities)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/spirit_oasis.py`
Expected: census, then `wrote ...pieces\spirit_oasis.nbt  size=(27, 16, 27)  cells=3777  entities=2`.
Its asserts: no ice / snow / blue ice inside the walls; every interior surface lit to >= 10.

- [ ] **Step 3: Put it into the city**

Add to `LOTS` in `agna_qela.py`:

```python
    ('spirit_oasis', 'piece', (35, 10, 5)),
```

Run `python build_scripts/water/agna_qela.py`. Expected: `entities=10` (8 armory + 2 koi).

- [ ] **Step 4: Render and look**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/agna_qela.nbt $S/pieces/spirit_oasis.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py spirit_oasis.nbt --out build/shots/water --yaw 0.7 --pitch 0.55 --suffix _t11_walls
python build_scripts/render_textured.py spirit_oasis.nbt --out build/shots/water --cut z --suffix _t11_cutz
python build_scripts/render_textured.py spirit_oasis.nbt --out build/shots/water --cut z --hide minecraft:water --suffix _t11_cutz_nowater
python build_scripts/render_textured.py spirit_oasis.nbt --out build/shots/water --yaw 3.14 --pitch 0.3 --suffix _t11_moon_gate
python build_scripts/render_textured.py agna_qela.nbt --out build/shots/water --yaw 0.7 --pitch 0.6 --suffix _t11_city
python .claude/skills/rendering-minecraft-structures/block_census.py $S/pieces/spirit_oasis.nbt
```

All `(ok)` (Plan B's `spirit_oasis_spring` has its assets by now; a MISSING entry for it means
Plan B's id differs — go back to Task 1 Step 1). Check: from outside the oasis is a blank
packed-ice box (the contrast the spec asks for); cut open, green grass, flowers and moss, two
jungle and two azalea trees, the pond with lily pads, the white arched bridge over its waist,
the waterfall notch in the tall north cliff, the spring block at the south bank; from the south
(`_t11_moon_gate`) the round aperture — four arc blocks rounding a quartz frame — with the
offering stone beneath it. `minecraft:light` blocks draw nothing: if the viewer reports them in
`__missing`, re-run with `--hide minecraft:light` (the oasis contains no `light_blue_*` block,
so the substring match hides only them) and note it.

- [ ] **Step 5: Run the GameTests; prove the no-freeze test can fail**

Run `runGameTestServer`. Expected: `All <N> required tests passed :)`, including
`spiritoasistemplateloads`, `spiritoasisneverfreezesorsnows`, `spiritoasistemplatespawnstuiandla`.

Break it: in `spirit_oasis.py` make `light_grid` return immediately (`return` as its first line)
and change the `assert_surfaces_lit` call's `minimum=10` to `minimum=0`, re-run the script.
Expected: `spiritoasisneverfreezesorsnows` FAILS ("the pond must never freeze" or "no snow may
settle", with the block light it saw). Restore both, re-run `spirit_oasis.py` and
`agna_qela.py`; green.

- [ ] **Step 6: Commit**

```bash
git add build_scripts/water/spirit_oasis.py build_scripts/water/agna_qela.py \
  src/main/resources/data/avatarbending/structures/water/pieces/spirit_oasis.nbt \
  src/main/resources/data/avatarbending/structures/water/agna_qela.nbt \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java
git commit -m "feat(water-world): the Spirit Oasis garden, lit so it never freezes, with Tui and La

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 12: The Southern Water Tribe village — raided (common) and rebuilt (rarer)

Water spec section 3: after the Southern Raiders' attacks "most residents slept in tents made of
sealskin. Interiors: animal pelts over bamboo floors, a sleeping tent at one end, ceremonial
animal headdresses, spears and animal skins on the walls, a square fire pit in the center
bordered by a single line of bricks with mats on all four sides, and a stew pot suspended from
the ceiling above the fire." Variant table: **raided** (common) — sealskin tents, bamboo floors,
brown carpet pelts, a campfire ringed by a single course of bricks, a cauldron on a chain, item
frames with spears and headdresses, a hastily built, gapped snow wall; **rebuilt** (rarer) —
packed-ice and snow buildings lower and squarer than the North's, a gated compound with
watchtowers, an obstacle course and sub-level pens. Loot: Novice scrolls, the jaw blade, battle
club and boomerang, and an heirloom necklace carrying its carver's name (section 6). Section 6:
ice dodging is "the settlement's introductory quest" — both variants carry the hazard lane with
Plan B's start and finish markers (ruling C-7: the markers are the quest hook).

Placement: one structure `avatarbending:water/southern_village`, start pool weights raided 3 :
rebuilt 1; snowy plains, snowy beach, snowy taiga; `start_height` -1 (ground layer at grade);
`beard_thin`; an `exclusion_zone` of 10 chunks from Agna Qel'a's set. Sizes: raided
**41 x 12 x 41**, rebuilt **41 x 16 x 41**. Plan B's markers count a boat within 2 blocks
horizontally, so each end of the 7-wide lane gets three markers (dock, mid-lane buoy, far wall).

**Files:**
- Create: `build_scripts/water/southern_village.py`
- Modify: `build_scripts/water/generate_water_worldgen.py` (one row)
- Create (generated): `.../structures/water/southern_village_raided.nbt`, `southern_village_rebuilt.nbt`, `worldgen/{structure,structure_set,template_pool}/water/southern_village.json`, `tags/worldgen/biome/has_structure/southern_village.json`
- Modify: `WaterStructureTemplateGameTests.java` (append)

**Interfaces:**
- Consumes: `water_nbt`; Plan B's `ice_dodging_start`, `ice_dodging_finish` (+ `WaterBlocks.ICE_DODGING_START/FINISH`), `bone_spear`; loot `southern_village` (Task 7); `carved_ice_wave`.
- Produces: templates `avatarbending:water/southern_village_raided`, `..._rebuilt`; structure `avatarbending:water/southern_village`.

- [ ] **Step 1: Write the failing template test**

Append inside `WaterStructureTemplateGameTests` (no new imports):

```java
    // ------------------------------------------------------------------ Task 12: the Southern village

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void southernVillageTemplatesLoad(GameTestHelper helper) {
        for (String variant : List.of("southern_village_raided", "southern_village_rebuilt")) {
            StructureTemplate village = template(helper, "water/" + variant, 41,
                    variant.endsWith("raided") ? 12 : 16, 41);
            helper.assertTrue(count(village, WaterBlocks.ICE_DODGING_START.get()) == 3
                    && count(village, WaterBlocks.ICE_DODGING_FINISH.get()) == 3,
                    variant + ": the ice-dodging lane has start and finish markers across its width");
        }
        helper.succeed();
    }
```

Run `runGameTestServer`: `southernvillagetemplatesload` FAILS.

- [ ] **Step 2: Write the village script**

Create `build_scripts/water/southern_village.py`:

```python
"""The Southern Water Tribe village, raided and rebuilt (water spec section 3).

Canon: originally igloo-like; after the Southern Raiders most residents slept in tents of
sealskin -- animal pelts over bamboo floors, a sleeping tent at one end, ceremonial headdresses,
spears and skins on the walls, a square fire pit in the centre bordered by a single line of
bricks with mats on all four sides, a stew pot hung from the ceiling over the fire. Post-war the
capital was rebuilt in larger ice and snow like its sister tribe: a gated compound with
watchtowers, an obstacle course and sub-level pens.

Both variants carry the ice-dodging lane (section 6) with Plan B's start/finish markers: the
settlement's introductory quest. The lane water is lit from the bed so it never freezes.

Piece y=0 is foundation; ground is y 1 (structure JSON start_height -1); walk level y 2.

    python build_scripts/water/southern_village.py     # writes southern_village_raided.nbt
                                                        #    and southern_village_rebuilt.nbt
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

RAIDED_SIZE = (41, 12, 41)
REBUILT_SIZE = (41, 16, 41)
LOOT = 'avatarbending:chests/water/southern_village'
GROUND = [('minecraft:snow_block', 6), ('minecraft:packed_ice', 1), ('minecraft:white_concrete_powder', 1)]
LANE_X0, LANE_X1 = 33, 39            # the ice-dodging lane: x 33..39, z 2..38
DOCK_X = 32
# Plan B's markers count a boat within 2 blocks horizontally (2 below to 1 above), so each end of
# the lane gets three: on the dock, as a buoy mid-lane, and on the far wall.
START_Z, FINISH_Z = 37, 3
MARKER_X = (DOCK_X, (LANE_X0 + LANE_X1) // 2, LANE_X1 + 1)
HEADDRESS = {'display': ('compound', {
    'color': ('int', 0xE8E4D8),
    'Name': ('string', '{"text":"Ceremonial Headdress","italic":false}')})}


def ground(b):
    W.fill(b, 0, 0, 0, 40, 0, 40, 'minecraft:packed_ice')
    W.fill_tex(b, 0, 1, 0, 40, 1, 40, GROUND, 61)


def ice_dodging_lane(b):
    """Seven-wide water lane with packed-ice floes to steer between; sea lanterns in two rows
    in the bed keep every surface at block light >= 10 (no freezing in a snowy biome)."""
    for x in range(LANE_X0 - 1, LANE_X1 + 2):
        for z in range(1, 40):
            edge = x in (LANE_X0 - 1, LANE_X1 + 1) or z in (1, 39)
            if edge:
                W.put(b, (x, 0, z), 'minecraft:packed_ice')
                W.put(b, (x, 1, z), 'minecraft:packed_ice')
                continue
            lit = x in (LANE_X0 + 1, LANE_X1 - 1) and z % 4 == 2
            W.put(b, (x, 0, z), 'minecraft:sea_lantern' if lit else 'minecraft:packed_ice')
            W.water(b, (x, 1, z))
            W.put(b, (x, 2, z), 'minecraft:air')
    for z in range(5, 36, 4):                     # floes, staggered left and right
        x = LANE_X0 + 1 + int(W.noise(z, 0, 0, 62) * 5)
        W.put(b, (x, 1, z), 'minecraft:packed_ice')
        W.put(b, (x, 2, z), 'minecraft:packed_ice')
        if W.noise(z, 1, 0, 63) < 0.5:
            W.put(b, (min(LANE_X1, x + 1), 1, z), 'minecraft:packed_ice')
    for z in range(2, 39):                        # the dock along the lane (also its west wall)
        W.put(b, (DOCK_X, 1, z), 'minecraft:spruce_planks')
    for x in MARKER_X:
        W.put(b, (x, 1, START_Z), 'avatarbending:ice_dodging_start')
        W.put(b, (x, 1, FINISH_Z), 'avatarbending:ice_dodging_finish')


def tent(b, x0, z0, w, d, salt, entities, loot=False):
    """A sealskin tent: spruce frame, white/brown wool canopy, bamboo floor, pelt carpets, a
    sleeping tent at the far end, spears and a headdress on the walls."""
    x1, z1 = x0 + w - 1, z0 + d - 1
    canopy = 'minecraft:white_wool' if salt % 2 else 'minecraft:brown_wool'
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            W.put(b, (x, 1, z), 'minecraft:bamboo_planks')
            edge_x = x in (x0, x1)
            for y in (2, 3):
                if edge_x or z in (z0, z1):
                    W.put(b, (x, y, z), canopy)
                else:
                    W.put(b, (x, y, z), 'minecraft:air')
            W.put(b, (x, 4, z), canopy if x in (x0 + 1, x1 - 1) or edge_x else 'minecraft:air')
            if x0 + 1 < x < x1 - 1:
                W.put(b, (x, 5, z), canopy)
    for x, z in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        for y in range(2, 5):
            W.log(b, (x, y, z), 'minecraft:stripped_spruce_log')
    mid = (x0 + x1) // 2
    W.hollow(b, mid, 2, z1, mid, 3, z1)
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            if W.noise(x, 1, z, salt) < 0.5:
                W.put(b, (x, 2, z), 'minecraft:brown_carpet')
    W.fill(b, x0 + 1, 2, z0 + 1, x1 - 1, 2, z0 + 1, 'minecraft:white_carpet')   # sleeping tent
    entities.append(W.item_frame(x0 + 1, 3, z0 + 1, 'south', 'avatarbending:bone_spear'))
    entities.append(W.item_frame(x1 - 1, 3, z0 + 1, 'south', 'minecraft:leather_helmet',
                                 ('compound', HEADDRESS)))
    if loot:
        W.chest(b, (x1 - 1, 2, z1 - 1), 'west', LOOT)


def chief_lodge(b, cx, cz, entities):
    """The big tent: the square fire pit bordered by a single raised course of bricks, mats on
    all four sides, the stew pot hung on a chain from the ceiling above the fire."""
    tent(b, cx - 4, cz - 4, 9, 9, 1, entities, loot=True)
    for x in range(cx - 1, cx + 2):
        for z in range(cz - 1, cz + 2):
            W.put(b, (x, 1, z), 'minecraft:coarse_dirt')
            W.put(b, (x, 2, z), 'minecraft:air')
    W.put(b, (cx, 2, cz), 'minecraft:campfire', {'lit': 'true', 'signal_fire': 'false',
                                                 'facing': 'north', 'waterlogged': 'false'})
    for x in range(cx - 2, cx + 3):
        for z in range(cz - 2, cz + 3):
            if x in (cx - 2, cx + 2) or z in (cz - 2, cz + 2):
                W.put(b, (x, 2, z), 'minecraft:bricks')
    for x, z in ((cx, cz - 3), (cx, cz + 3), (cx - 3, cz), (cx + 3, cz)):
        W.put(b, (x, 2, z), 'minecraft:brown_carpet')
    W.put(b, (cx, 4, cz), 'minecraft:cauldron')
    W.put(b, (cx, 5, cz), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
    W.put(b, (cx, 6, cz), 'minecraft:stripped_spruce_log', {'axis': 'x'})


def snow_wall(b, gapped):
    """A defensive snow wall around the village; the raided one is hastily built and gapped."""
    for x in range(1, 31):
        for z in range(1, 40):
            if not (x in (1, 30) or z in (1, 39)):
                continue
            if gapped and W.noise(x, 0, z, 64) < 0.25:
                W.put(b, (x, 2, z), 'minecraft:snow', {'layers': '3'})
                continue
            W.put(b, (x, 2, z), 'minecraft:snow_block')
            if not gapped or W.noise(x, 1, z, 65) < 0.6:
                W.put(b, (x, 3, z), 'minecraft:snow_block')


def raided():
    b, entities = {}, []
    ground(b)
    snow_wall(b, gapped=True)
    chief_lodge(b, 15, 20, entities)
    for i, (x0, z0) in enumerate(((4, 4), (21, 4), (4, 30), (21, 30), (4, 17), (23, 13))):
        tent(b, x0, z0, 5, 7, i, entities, loot=(i == 2))
    ice_dodging_lane(b)
    return b, entities


def ice_house(b, x0, z0, w, d, h, salt, loot=False):
    """Rebuilt-town building: packed ice and snow, lower and squarer than the North's."""
    x1, z1 = x0 + w - 1, z0 + d - 1
    wall = [('minecraft:packed_ice', 3), ('minecraft:snow_block', 3)]
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(2, 2 + h):
                W.put(b, (x, y, z), W.tex(wall, x, y, z, salt) if edge else 'minecraft:air')
            W.put(b, (x, 2 + h, z), 'minecraft:packed_ice')
    for x in range(x0 + 1, x1):                   # whale-bone ceiling beam
        W.bone(b, (x, 1 + h, (z0 + z1) // 2), 'x')
    mid = (x0 + x1) // 2
    W.hollow(b, mid, 2, z1, mid, 3, z1)
    W.facing(b, (mid + 1, 4, z1), 'avatarbending:carved_ice_wave', 'south')
    W.lantern(b, (x0 + 1, 2, z0 + 1), soul=True)
    if loot:
        W.chest(b, (x1 - 1, 2, z0 + 1), 'west', LOOT)


def watchtower(b, x, z):
    for y in range(2, 11):
        for dx, dz in ((0, 0), (2, 0), (0, 2), (2, 2)):
            W.log(b, (x + dx, y, z + dz), 'minecraft:spruce_log')
    W.fill(b, x - 1, 11, z - 1, x + 3, 11, z + 3, 'minecraft:packed_ice')
    for dx in range(-1, 4):
        for dz in range(-1, 4):
            if dx in (-1, 3) or dz in (-1, 3):
                W.put(b, (x + dx, 12, z + dz), 'minecraft:spruce_fence')
    W.lantern(b, (x + 1, 12, z + 1))
    for y in range(2, 11):
        W.put(b, (x + 1, y, z), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})


def rebuilt():
    b, entities = {}, []
    ground(b)
    # the gated compound: a solid snow-block wall with a packed-ice gate
    for x in range(1, 31):
        for z in range(1, 40):
            if x in (1, 30) or z in (1, 39):
                for y in range(2, 5):
                    W.put(b, (x, y, z), 'minecraft:snow_block')
    W.hollow(b, 14, 2, 39, 16, 4, 39)
    for y in range(2, 6):
        W.put(b, (13, y, 39), 'minecraft:packed_ice')
        W.put(b, (17, y, 39), 'minecraft:packed_ice')
    W.fill(b, 13, 5, 39, 17, 5, 39, 'minecraft:blue_ice')
    watchtower(b, 2, 2)
    watchtower(b, 26, 35)
    for i, (x0, z0, w, d) in enumerate(((5, 5, 7, 7), (15, 5, 9, 7), (5, 15, 7, 9), (18, 16, 9, 9))):
        ice_house(b, x0, z0, w, d, 4, 70 + i, loot=(i == 1))
    # the obstacle course: hurdles, a hay wall and a balance beam
    for z in range(28, 36, 2):
        W.put(b, (6, 2, z), 'minecraft:spruce_fence')
        W.put(b, (7, 2, z), 'minecraft:spruce_fence')
    W.fill(b, 10, 2, 30, 12, 3, 30, 'minecraft:hay_block', {'axis': 'y'})
    for z in range(27, 36):
        W.slab(b, (14, 2, z), 'minecraft:spruce_slab')
    # sub-level pens: sunken yards with a fence kerb
    for x in range(20, 27):
        for z in range(28, 34):
            edge = x in (20, 26) or z in (28, 33)
            W.put(b, (x, 1, z), 'minecraft:packed_ice' if edge else 'minecraft:air')
            W.put(b, (x, 0, z), 'minecraft:coarse_dirt')
            if edge:
                W.put(b, (x, 2, z), 'minecraft:spruce_fence')
    ice_dodging_lane(b)
    return b, entities


def main():
    for name, fn, size in (('southern_village_raided', raided, RAIDED_SIZE),
                           ('southern_village_rebuilt', rebuilt, REBUILT_SIZE)):
        b, entities = fn()
        W.auto_connect(b)
        W.assert_no_melting(b, name)
        W.assert_surfaces_lit(b, size, LANE_X0, 2, LANE_X1, 38, name + ' lane', minimum=10,
                              water_only=True)
        for x in MARKER_X:
            assert b[(x, 1, START_Z)][0] == 'avatarbending:ice_dodging_start'
            assert b[(x, 1, FINISH_Z)][0] == 'avatarbending:ice_dodging_finish'
        W.print_census(b, name)
        W.save(os.path.join(W.STRUCTURES, name + '.nbt'), b, size, entities)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/southern_village.py`
Expected: `wrote ...\southern_village_raided.nbt  size=(41, 12, 41)  cells=4781  entities=14` and
`wrote ...\southern_village_rebuilt.nbt  size=(41, 16, 41)  cells=5527  entities=0`.
Asserts: no melting (the chief's campfire, lanterns and the gapped wall's snow layers), the
lane's water lit to >= 10, all six markers in place.

- [ ] **Step 3: Add the placement row**

In `generate_water_worldgen.py`, add to `STRUCTURES` after the `agna_qela` entry:

```python
    'southern_village': dict(
        templates=[('water/southern_village_raided', 3), ('water/southern_village_rebuilt', 1)],
        biomes=['minecraft:snowy_plains', 'minecraft:snowy_beach', 'minecraft:snowy_taiga'],
        heightmap='WORLD_SURFACE_WG', start=-1, terrain='beard_thin',
        spacing=34, separation=12, salt=820250902, exclusion=('water/agna_qela', 10)),
```

Run: `python build_scripts/water/generate_water_worldgen.py` →
`wrote worldgen JSON for agna_qela, southern_village`.

- [ ] **Step 4: Render and look**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/southern_village_raided.nbt $S/southern_village_rebuilt.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py southern_village_raided.nbt --out build/shots/water --suffix _t12_overview
python build_scripts/render_textured.py southern_village_raided.nbt --out build/shots/water --maxy 4 --suffix _t12_interiors
python build_scripts/render_textured.py southern_village_rebuilt.nbt --out build/shots/water --suffix _t12_overview
python build_scripts/render_textured.py southern_village_rebuilt.nbt --out build/shots/water --cut z --suffix _t12_cutz
python .claude/skills/rendering-minecraft-structures/block_census.py $S/southern_village_raided.nbt
python .claude/skills/rendering-minecraft-structures/block_census.py $S/southern_village_rebuilt.nbt
```

All `(ok)`. Check: raided — white and brown wool tents on stripped-spruce frames, the chief's
lodge with the brick-kerbed pit, the four mats, the cauldron hanging on its chain above the fire
(`--maxy 4` removes the canopies so the interiors show), bamboo floors and pelt carpets, the snow
wall visibly gapped; rebuilt — low square ice houses with a bone beam, the walled compound and
its blue-ice gate, two watchtowers with ladders and lanterns, hurdles / hay wall / balance beam,
the sunken fenced pens; both — the lane of water with staggered packed-ice floes, three markers
at each end. Census check: snow layers are few (accents), not a blanket.

- [ ] **Step 5: Run the GameTests; prove the marker check can fail**

Run `runGameTestServer`: `All <N> required tests passed :)`, including `southernvillagetemplatesload`.
Break it: change `MARKER_X` to two entries (drop the buoy) and re-run the script. Expected:
`southernvillagetemplatesload` FAILS ("markers across its width"). Restore, re-run; green.

- [ ] **Step 6: Commit**

```bash
git add build_scripts/water/southern_village.py build_scripts/water/generate_water_worldgen.py \
  src/main/resources/data/avatarbending/structures/water/southern_village_raided.nbt \
  src/main/resources/data/avatarbending/structures/water/southern_village_rebuilt.nbt \
  src/main/resources/data/avatarbending/worldgen src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java
git commit -m "feat(water-world): the Southern Water Tribe village, raided and rebuilt, with the ice-dodging lane

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 13: The Foggy Swamp stilt village

Water spec section 3: "people live in small huts supported a few feet above ground to protect
them from flooding. Tribespeople navigate by skiff, wear greens and browns ... Block
translation: mangrove and jungle wood huts on stilt legs of stripped logs and fences standing in
shallow water, connected by plank walkways with no railings; roofs of moss, hanging leaves and
mangrove roots; a raised central platform with a communal fire pit; skiff boats moored beneath.
Catgator pens. Greens and browns throughout — **no ice anywhere**." Ruling C-18: the pens are
built, catgators are not. The skiffs are Plan B's `avatarbending:swamp_skiff` entities.

Placement: swamp and mangrove swamp; `project_start_to_heightmap` **OCEAN_FLOOR_WG** with
`terrain_adaptation` **none**, so template y 0 is the swamp floor and the swamp's own water stands
around the stilts (the template writes no water at all). Size **45 x 14 x 45**; max distance 80
(<= 128 with no beard).

**Files:**
- Create: `build_scripts/water/foggy_swamp_village.py`
- Modify: `build_scripts/water/generate_water_worldgen.py` (one row)
- Create (generated): `.../structures/water/foggy_swamp_village.nbt`, `worldgen/{structure,structure_set,template_pool}/water/foggy_swamp_village.json`, `tags/worldgen/biome/has_structure/foggy_swamp_village.json`
- Modify: `WaterStructureTemplateGameTests.java` (append)

**Interfaces:**
- Consumes: `water_nbt` (`assert_absent`, `auto_connect`); loot `foggy_swamp` (Task 7); Plan B entity `avatarbending:swamp_skiff`.
- Produces: template and structure `avatarbending:water/foggy_swamp_village`.

- [ ] **Step 1: Write the failing template test**

Append inside `WaterStructureTemplateGameTests` (no new imports):

```java
    // ------------------------------------------------------------------ Task 13: the Foggy Swamp village

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void foggySwampVillageTemplateLoads(GameTestHelper helper) {
        StructureTemplate village = template(helper, "water/foggy_swamp_village", 45, 14, 45);
        for (Block frozen : List.of(Blocks.ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SNOW, Blocks.SNOW_BLOCK)) {
            helper.assertTrue(count(village, frozen) == 0, "no ice anywhere in the swamp: found " + frozen);
        }
        helper.succeed();
    }
```

Run `runGameTestServer`: `foggyswampvillagetemplateloads` FAILS.

- [ ] **Step 2: Write the village script**

Create `build_scripts/water/foggy_swamp_village.py`:

```python
"""The Foggy Swamp stilt village (water spec section 3).

Canon: "people live in small huts supported a few feet above ground to protect them from
flooding"; tribespeople navigate by skiff and wear greens and browns. Block translation:
mangrove and jungle wood huts on stilt legs of stripped logs and fences standing in shallow
water, plank walkways with no railings, roofs of moss, hanging leaves and mangrove roots, a
raised central platform with a communal fire pit, skiffs moored beneath, catgator pens. Greens
and browns throughout -- NO ICE ANYWHERE (swampbenders rarely use it); the script asserts it.

y=0 is the swamp floor: the structure JSON projects to OCEAN_FLOOR_WG with no terrain
adaptation, so the swamp's own water stands around the stilts (the template writes no water).

    python build_scripts/water/foggy_swamp_village.py     # writes foggy_swamp_village.nbt
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

VILLAGE_SIZE = (45, 14, 45)
LOOT = 'avatarbending:chests/water/foggy_swamp'
DECK_Y = 4
PLANKS = [('minecraft:mangrove_planks', 3), ('minecraft:jungle_planks', 2)]
NO_ICE = ('ice', 'snow')


def stilts(b, x0, z0, x1, z1):
    for x, z in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        for y in range(0, DECK_Y):
            W.log(b, (x, y, z), 'minecraft:stripped_mangrove_log')
    for x, z in (((x0 + x1) // 2, z0), ((x0 + x1) // 2, z1)):
        for y in range(0, DECK_Y):
            W.put(b, (x, y, z), 'minecraft:mangrove_fence')


def hut(b, x0, z0, salt, loot=False):
    """A 7x7 stilt hut: plank deck at y 4, walls y 5..7, a moss roof with hanging leaves and
    mangrove roots draped from the eaves."""
    x1, z1 = x0 + 6, z0 + 6
    stilts(b, x0, z0, x1, z1)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            W.put(b, (x, DECK_Y, z), W.tex(PLANKS, x, DECK_Y, z, salt))
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(DECK_Y + 1, DECK_Y + 4):
                W.put(b, (x, y, z), W.tex(PLANKS, x, y, z, salt + 1) if edge else 'minecraft:air')
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            W.put(b, (x, DECK_Y + 4, z), 'minecraft:moss_block')
            if x in (x0 - 1, x1 + 1) or z in (z0 - 1, z1 + 1):
                roll = W.noise(x, 0, z, salt + 2)
                if roll < 0.3:
                    W.leaves(b, (x, DECK_Y + 3, z), 'minecraft:mangrove_leaves')
                elif roll < 0.45:
                    W.put(b, (x, DECK_Y + 3, z), 'minecraft:mangrove_roots', {'waterlogged': 'false'})
                elif roll < 0.6:
                    W.put(b, (x, DECK_Y + 3, z), 'minecraft:hanging_roots', {'waterlogged': 'false'})
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if W.noise(x, 1, z, salt + 3) < 0.5:
                W.put(b, (x, DECK_Y + 5, z), 'minecraft:moss_carpet')
    mid = x0 + 3
    W.hollow(b, mid, DECK_Y + 1, z1, mid, DECK_Y + 2, z1)
    W.lantern(b, (x0 + 1, DECK_Y + 1, z0 + 1))
    if loot:
        W.chest(b, (x1 - 1, DECK_Y + 1, z0 + 1), 'west', LOOT)


def walkway(b, x0, z0, x1, z1):
    """Plank walkways at deck height, no railings, on fence posts every third block."""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            if (x, DECK_Y, z) not in b:
                W.slab(b, (x, DECK_Y, z), 'minecraft:mangrove_slab', 'top')
                if (x + z) % 3 == 0:
                    for y in range(0, DECK_Y):
                        W.put(b, (x, y, z), 'minecraft:mangrove_fence')


def central_platform(b, cx, cz):
    """The raised communal platform (one higher than the huts) with its fire pit."""
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 6, cz + 7):
            W.put(b, (x, DECK_Y + 1, z), W.tex(PLANKS, x, 5, z, 81))
    for x, z in ((cx - 6, cz - 6), (cx + 6, cz - 6), (cx - 6, cz + 6), (cx + 6, cz + 6),
                 (cx, cz - 6), (cx, cz + 6), (cx - 6, cz), (cx + 6, cz)):
        for y in range(0, DECK_Y + 1):
            W.log(b, (x, y, z), 'minecraft:stripped_mangrove_log')
    for x in range(cx - 1, cx + 2):
        for z in range(cz - 1, cz + 2):
            if (x, z) != (cx, cz):
                W.put(b, (x, DECK_Y + 2, z), 'minecraft:mud_bricks')
    W.put(b, (cx, DECK_Y + 1, cz), 'minecraft:packed_mud')
    W.put(b, (cx, DECK_Y + 2, cz), 'minecraft:campfire', {'lit': 'true', 'signal_fire': 'false',
                                                           'facing': 'north', 'waterlogged': 'false'})
    for k in range(3):                            # steps down to the walkways
        W.stair(b, (cx - 2 + k, DECK_Y + 1, cz + 7), 'minecraft:mangrove_stairs', 'north')


def catgator_pen(b, x0, z0):
    """A fenced pen of mud at the swamp floor (catgators themselves are not in this plan)."""
    for x in range(x0, x0 + 7):
        for z in range(z0, z0 + 5):
            W.put(b, (x, 0, z), 'minecraft:mud')
            if x in (x0, x0 + 6) or z in (z0, z0 + 4):
                W.put(b, (x, 1, z), 'minecraft:mangrove_fence')
                W.put(b, (x, 2, z), 'minecraft:mangrove_fence')


def skiff(x, z, yaw):
    """A moored skiff: Plan B's swamp_skiff entity (a Boat subclass), mangrove-hulled."""
    return W.entity(x + 0.5, 1.0, z + 0.5, {
        'id': 'avatarbending:swamp_skiff', 'Type': 'mangrove',
        'Rotation': ('list', 'float', [('float', float(yaw)), ('float', 0.0)])})


def village():
    b, entities = {}, []
    cx, cz = 22, 22
    central_platform(b, cx, cz)
    huts = [(3, 3), (15, 2), (34, 4), (3, 18), (35, 20), (4, 34), (18, 36), (34, 34)]
    for i, (x0, z0) in enumerate(huts):
        hut(b, x0, z0, 90 + i, loot=i in (1, 5))
    for x0, z0 in huts:                           # walkways from each hut door to the platform
        hx, hz = x0 + 3, z0 + 7
        walkway(b, hx, hz, hx, cz)
        walkway(b, min(hx, cx), cz, max(hx, cx), cz)
    catgator_pen(b, 30, 14)
    entities += [skiff(12, 12, 45.0), skiff(28, 30, 180.0), skiff(10, 28, 90.0)]
    return b, entities


def main():
    b, entities = village()
    W.auto_connect(b)
    W.assert_absent(b, 'foggy_swamp_village', NO_ICE)
    W.print_census(b, 'foggy_swamp_village')
    W.save(os.path.join(W.STRUCTURES, 'foggy_swamp_village.nbt'), b, VILLAGE_SIZE, entities)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/foggy_swamp_village.py`
Expected: `wrote ...\foggy_swamp_village.nbt  size=(45, 14, 45)  cells=3225  entities=3`.
The script asserts no block id containing `ice` or `snow`.

- [ ] **Step 3: Add the placement row**

Add to `STRUCTURES` in `generate_water_worldgen.py`:

```python
    'foggy_swamp_village': dict(
        templates=[('water/foggy_swamp_village', 1)],
        biomes=['minecraft:swamp', 'minecraft:mangrove_swamp'],
        heightmap='OCEAN_FLOOR_WG', start=0, terrain='none',
        spacing=32, separation=12, salt=820250903, exclusion=None),
```

Run the generator: `wrote worldgen JSON for agna_qela, southern_village, foggy_swamp_village`.

- [ ] **Step 4: Render and look**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/foggy_swamp_village.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py foggy_swamp_village.nbt --out build/shots/water --suffix _t13_overview
python build_scripts/render_textured.py foggy_swamp_village.nbt --out build/shots/water --yaw 0.7 --pitch 0.25 --suffix _t13_stilts
python build_scripts/render_textured.py foggy_swamp_village.nbt --out build/shots/water --cut z --maxy 8 --suffix _t13_cutz_interiors
python .claude/skills/rendering-minecraft-structures/block_census.py $S/foggy_swamp_village.nbt
```

All `(ok)`. Check: eight huts clearly up on stilts (the low `_t13_stilts` angle shows open air
under every deck), walkways with no railings between each hut and the raised central platform,
the mud-brick fire pit on the platform, moss roofs with hanging mangrove leaves, roots and
hanging roots draped at the eaves (accents, not a solid curtain — count them in the census),
the fenced mud pen; no blue or white anywhere in the palette.

- [ ] **Step 5: Run the GameTests; prove the no-ice test can fail**

Run `runGameTestServer`: `All <N> required tests passed :)` including `foggyswampvillagetemplateloads`.
Break it: in `central_platform` change `'minecraft:packed_mud'` to `'minecraft:packed_ice'` and
delete the `assert_absent` line in `main()`, re-run the script. Expected:
`foggyswampvillagetemplateloads` FAILS ("no ice anywhere in the swamp: found ...packed_ice").
Restore both, re-run; green.

- [ ] **Step 6: Commit**

```bash
git add build_scripts/water/foggy_swamp_village.py build_scripts/water/generate_water_worldgen.py \
  src/main/resources/data/avatarbending/structures/water/foggy_swamp_village.nbt \
  src/main/resources/data/avatarbending/worldgen src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java
git commit -m "feat(water-world): the Foggy Swamp stilt village

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 14: The banyan-grove tree and the Foggy Swamp elder

Water spec section 3: "At the center of the swamp, separate from the village: the banyan-grove
tree, a very large custom tree with a hollow root chamber and hanging aerial roots. Meditating at
it is the hook for Plantbending, and the Foggy Swamp elder is the NPC who teaches it." Section
2.2: Plantbending "becomes purchasable from the Foggy Swamp elder afterward" (after the rite).
D4 (any waterbender who trains there), D10 (the elder is a block), D11 / ruling P-6 (16 emeralds,
after Phase Change), rulings C-8 (refuses bloodbenders) and C-13 (paid from the main hand).

Placement: swamp and mangrove swamp, `WORLD_SURFACE_WG` (the chamber floor sits just above the
water line), `beard_thin` (the swamp bank rises under the tree), 6-chunk exclusion from the
village's set. Size **41 x 30 x 41**.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/SwampElderRules.java`
- Test: `src/test/java/com/avatarbending/core/water/SwampElderRulesTest.java`
- Create: `src/main/java/com/avatarbending/block/water/SwampElderSeatBlock.java`
- Modify: `WaterBlocks.java`, `WaterItems.java`, `en_us.json` (append)
- Test: `src/main/java/com/avatarbending/gametest/water/SwampElderGameTests.java`
- Create: `build_scripts/water/banyan_grove_tree.py`
- Modify: `build_scripts/water/generate_water_worldgen.py` (one row)
- Create (generated): `.../structures/water/banyan_grove_tree.nbt` + its four worldgen JSON files
- Modify: `WaterStructureTemplateGameTests.java` (append)

**Interfaces:**
- Consumes: `WaterTrials`, `WaterFacingBlock`, `WaterBlocks.fixture`, `WaterProfiles`; `"avatarbending:phase_change"` (learned by Task 5's `completeCounter`).
- Produces: `SwampElderRules.PRICE_EMERALDS` (16), `Verdict {SELL, NOT_WATER, BLOODBENDER, NEEDS_PHASE_CHANGE, ALREADY_KNOWN, NEEDS_EMERALDS}`, `decide(boolean water, boolean bloodbender, boolean learnedPhaseChange, boolean learnedPlantbending, int emeraldsInHand)`; `SwampElderSeatBlock.PLANTBENDING_ID`, `PHASE_CHANGE_ID`, `static trade(ServerLevel, BlockPos, ServerPlayer)`; `WaterBlocks.SWAMP_ELDER_SEAT` (id `avatarbending:swamp_elder_seat[facing]`); template/structure `avatarbending:water/banyan_grove_tree`.

- [ ] **Step 1: Write the failing unit test**

`src/test/java/com/avatarbending/core/water/SwampElderRulesTest.java`:

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SwampElderRulesTest {

    @Test
    void sellsForSixteenEmeraldsOnlyAfterPhaseChange() {
        assertEquals(SwampElderRules.Verdict.SELL, SwampElderRules.decide(true, false, true, false, 16));
        assertEquals(SwampElderRules.Verdict.SELL, SwampElderRules.decide(true, false, true, false, 64));
        assertEquals(SwampElderRules.Verdict.NEEDS_EMERALDS, SwampElderRules.decide(true, false, true, false, 15));
        assertEquals(SwampElderRules.Verdict.NEEDS_PHASE_CHANGE, SwampElderRules.decide(true, false, false, false, 16));
    }

    @Test
    void refusesOthers() {
        assertEquals(SwampElderRules.Verdict.NOT_WATER, SwampElderRules.decide(false, false, true, false, 16));
        assertEquals(SwampElderRules.Verdict.BLOODBENDER, SwampElderRules.decide(true, true, true, false, 16));
        assertEquals(SwampElderRules.Verdict.ALREADY_KNOWN, SwampElderRules.decide(true, false, true, true, 16));
    }
}
```

Run: `./gradlew test --tests 'com.avatarbending.core.water.SwampElderRulesTest' --console=plain`
→ FAIL (`cannot find symbol: class SwampElderRules`).

- [ ] **Step 2: Implement it (pure)**

`src/main/java/com/avatarbending/core/water/SwampElderRules.java`:

```java
package com.avatarbending.core.water;

/**
 * The Foggy Swamp elder at the banyan-grove tree (water spec 2.2 and section 3; deviations D4,
 * D10, D11). Plantbending "becomes purchasable from the Foggy Swamp elder" after the full-moon
 * rite (ruling P-6); the price is sixteen emeralds (D11). Pure.
 */
public final class SwampElderRules {

    public static final int PRICE_EMERALDS = 16;

    public enum Verdict { SELL, NOT_WATER, BLOODBENDER, NEEDS_PHASE_CHANGE, ALREADY_KNOWN, NEEDS_EMERALDS }

    private SwampElderRules() {}

    /** Ruling C-8: the swamp tribe is a Water Tribe, and refuses a bloodbender like the North. */
    public static Verdict decide(boolean water, boolean bloodbender, boolean learnedPhaseChange,
                                 boolean learnedPlantbending, int emeraldsInHand) {
        if (!water) return Verdict.NOT_WATER;
        if (bloodbender) return Verdict.BLOODBENDER;
        if (learnedPlantbending) return Verdict.ALREADY_KNOWN;
        if (!learnedPhaseChange) return Verdict.NEEDS_PHASE_CHANGE;
        if (emeraldsInHand < PRICE_EMERALDS) return Verdict.NEEDS_EMERALDS;
        return Verdict.SELL;
    }
}
```

Run Step 1's command: 2 tests pass. Break it: change `PRICE_EMERALDS = 16` to `15`. Expected:
`sellsForSixteenEmeraldsOnlyAfterPhaseChange()` FAILS (15 emeralds would sell). Restore; green.

- [ ] **Step 3: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/water/SwampElderGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.SwampElderSeatBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.SwampElderRules;
import com.avatarbending.registry.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan C Task 14: the banyan elder sells Plantbending for sixteen emeralds after Phase Change. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SwampElderGameTests {

    private static final BlockPos SEAT = new BlockPos(5, 1, 5);

    private SwampElderGameTests() {}

    private static ServerPlayer customer(GameTestHelper helper, int emeralds, String... learned) {
        helper.setBlock(SEAT, WaterBlocks.SWAMP_ELDER_SEAT.get());
        ServerPlayer player = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER, learned);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, emeralds));
        return player;
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void swampElderSellsPlantbendingAfterPhaseChange(GameTestHelper helper) {
        ServerPlayer player = customer(helper, 20, SwampElderSeatBlock.PHASE_CHANGE_ID);
        helper.useBlock(SEAT, player);
        helper.assertTrue(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "the elder teaches plantbending (D4, D11)");
        helper.assertTrue(player.getMainHandItem().getCount() == 20 - SwampElderRules.PRICE_EMERALDS,
                "exactly sixteen emeralds are taken");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void swampElderRefusesBeforeTheRite(GameTestHelper helper) {
        ServerPlayer player = customer(helper, 64);
        helper.useBlock(SEAT, player);
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "plantbending becomes purchasable only after Phase Change (P-6)");
        helper.assertTrue(player.getMainHandItem().getCount() == 64, "no emeralds are taken");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void swampElderWantsTheFullPrice(GameTestHelper helper) {
        ServerPlayer player = customer(helper, SwampElderRules.PRICE_EMERALDS - 1, SwampElderSeatBlock.PHASE_CHANGE_ID);
        helper.useBlock(SEAT, player);
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "fifteen emeralds are not enough");
        helper.assertTrue(player.getMainHandItem().getCount() == SwampElderRules.PRICE_EMERALDS - 1, "nothing taken");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void swampElderRefusesABloodbender(GameTestHelper helper) {
        ServerPlayer player = customer(helper, 20, SwampElderSeatBlock.PHASE_CHANGE_ID);
        WaterWorldTestSupport.markBloodbender(player);
        helper.useBlock(SEAT, player);
        helper.assertFalse(WaterWorldTestSupport.state(player).hasLearned(SwampElderSeatBlock.PLANTBENDING_ID),
                "ruling C-8: the swamp tribe refuses a bloodbender");
        helper.succeed();
    }
}
```

`compileJava` FAILS (`cannot find symbol: class SwampElderSeatBlock`).

- [ ] **Step 4: Write the elder's seat and register it**

`src/main/java/com/avatarbending/block/water/SwampElderSeatBlock.java`:

```java
package com.avatarbending.block.water;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.SwampElderRules;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.worldgen.water.WaterTrials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Foggy Swamp elder's seat in the banyan-grove tree's root chamber (water spec section 3:
 * "Meditating at it is the hook for Plantbending, and the Foggy Swamp elder is the NPC who
 * teaches it"; D4, D10, D11). After the full-moon rite, a water bender holding sixteen emeralds
 * in the main hand buys Plantbending (ruling C-13).
 */
public class SwampElderSeatBlock extends WaterFacingBlock {

    public static final String PLANTBENDING_ID = "avatarbending:plantbending";
    public static final String PHASE_CHANGE_ID = "avatarbending:phase_change";

    public SwampElderSeatBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            trade(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    public static void trade(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        ItemStack held = player.getMainHandItem();
        int emeralds = held.is(Items.EMERALD) ? held.getCount() : 0;
        boolean water = state.getElement() == Element.WATER;
        SwampElderRules.Verdict verdict = SwampElderRules.decide(water, WaterProfiles.get(player).isBloodbender(),
                state.hasLearned(PHASE_CHANGE_ID), state.hasLearned(PLANTBENDING_ID), emeralds);
        switch (verdict) {
            case SELL -> {
                if (state.learn(PLANTBENDING_ID, Element.WATER, MasteryTier.MASTER) != BenderState.LearnResult.LEARNED) {
                    return;
                }
                held.shrink(SwampElderRules.PRICE_EMERALDS);
                BenderCapability.sync(player);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0,
                        pos.getZ() + 0.5, 20, 0.5, 0.5, 0.5, 0.02);
                WaterTrials.play(level, pos, SoundEvents.PLAYER_LEVELUP, 0.8f);
                WaterTrials.say(player, "swamp_elder_teaches");
            }
            case NOT_WATER -> WaterTrials.say(player, "swamp_elder_not_water");
            case BLOODBENDER -> WaterTrials.say(player, "swamp_elder_refuses_bloodbender");
            case NEEDS_PHASE_CHANGE -> WaterTrials.say(player, "swamp_elder_needs_rite");
            case ALREADY_KNOWN -> WaterTrials.say(player, "swamp_elder_already_taught");
            case NEEDS_EMERALDS -> WaterTrials.say(player, "swamp_elder_price", SwampElderRules.PRICE_EMERALDS);
        }
    }
}
```

`WaterBlocks.java` — import `com.avatarbending.block.water.SwampElderSeatBlock`; append:

```java
    // ---- Plan C, Task 14: the Foggy Swamp elder ----
    public static final RegistryObject<Block> SWAMP_ELDER_SEAT = BLOCKS.register("swamp_elder_seat",
            () -> new SwampElderSeatBlock(fixture(MapColor.PLANT, SoundType.ROOTS)));
```

`WaterItems.java` — append:

```java
    public static final RegistryObject<Item> SWAMP_ELDER_SEAT_ITEM = worldBlockItem("swamp_elder_seat", WaterBlocks.SWAMP_ELDER_SEAT);
```

Lang:

```json
  "block.avatarbending.swamp_elder_seat": "Seat of the Foggy Swamp Elder",
  "message.avatarbending.swamp_elder_teaches": "The elder smiles. \"Everything here is one living thing, and water runs through all of it. Now you can feel it too.\" You have learned Plantbending.",
  "message.avatarbending.swamp_elder_price": "The elder: \"The swamp asks %s emeralds for its secret. Hold them out.\"",
  "message.avatarbending.swamp_elder_needs_rite": "The elder: \"Master the changes of water first -- come back when the full-moon rite has taught you.\"",
  "message.avatarbending.swamp_elder_already_taught": "The elder: \"You already hear the swamp.\"",
  "message.avatarbending.swamp_elder_not_water": "The elder: \"Only a waterbender can learn to bend the water in living things.\"",
  "message.avatarbending.swamp_elder_refuses_bloodbender": "The elder turns away. \"Water bent against the living has no place here.\""
```

Validate the JSON. Run `runGameTestServer`: `swampeldersellsplantbendingafterphasechange`,
`swampelderrefusesbeforetherite`, `swampelderwantsthefullprice`, `swampelderrefusesabloodbender`
pass. Break it: in `SwampElderSeatBlock.trade` remove `held.shrink(...)`. Expected:
`swampeldersellsplantbendingafterphasechange` FAILS ("exactly sixteen emeralds are taken").
Restore; green.

- [ ] **Step 5: Write the failing template test, then the tree**

Append inside `WaterStructureTemplateGameTests` (no new imports):

```java
    // ------------------------------------------------------------------ Task 14: the banyan-grove tree

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void banyanGroveTreeTemplateLoads(GameTestHelper helper) {
        StructureTemplate tree = template(helper, "water/banyan_grove_tree", 41, 30, 41);
        helper.assertTrue(count(tree, WaterBlocks.SWAMP_ELDER_SEAT.get()) == 1, "the elder sits in the root chamber");
        helper.assertTrue(count(tree, Blocks.PACKED_ICE) == 0 && count(tree, Blocks.ICE) == 0, "no ice in the swamp");
        helper.succeed();
    }
```

Create `build_scripts/water/banyan_grove_tree.py`:

```python
"""The banyan-grove tree at the heart of the Foggy Swamp (water spec section 3).

Canon: the banyan-grove tree is the source of Huu's enlightenment and the symbol of the swamp
as one organism -- "a very large custom tree with a hollow root chamber and hanging aerial
roots. Meditating at it is the hook for Plantbending, and the Foggy Swamp elder is the NPC who
teaches it" (ruling P-3 / D10: the elder is the swamp_elder_seat block in the root chamber).
No ice anywhere, as in the village.

    python build_scripts/water/banyan_grove_tree.py     # writes banyan_grove_tree.nbt
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

BANYAN_SIZE = (41, 30, 41)
NO_ICE = ('ice', 'snow')

TRUNK = (20, 20)
TRUNK_R = 5
CHAMBER_R = 3
CHAMBER_TOP = 6
CANOPY_Y = 21
CANOPY_R = 17
ELDER_SEAT = (20, 1, 18)


def banyan():
    b, entities = {}, []
    tx, tz = TRUNK
    # the trunk: a fused column of wood, hollow at its base for the root chamber
    for x in range(tx - TRUNK_R, tx + TRUNK_R + 1):
        for z in range(tz - TRUNK_R, tz + TRUNK_R + 1):
            d = math.hypot(x - tx, z - tz)
            if d > TRUNK_R + 0.3:
                continue
            for y in range(0, CANOPY_Y):
                inside = d <= CHAMBER_R + 0.3 and 1 <= y <= CHAMBER_TOP
                if inside:
                    W.put(b, (x, y, z), 'minecraft:air')
                else:
                    W.log(b, (x, y, z), 'minecraft:jungle_wood' if (x + y + z) % 5 else
                          'minecraft:mangrove_wood')
            if d <= CHAMBER_R + 0.3:
                W.put(b, (x, 0, z), 'minecraft:moss_block')
                W.put(b, (x, 1, z), 'minecraft:moss_carpet')
    # the chamber entrance on the south side
    for y in range(1, 5):
        for x in range(tx - 1, tx + 2):
            for z in range(tz + CHAMBER_R, tz + TRUNK_R + 1):
                W.put(b, (x, y, z), 'minecraft:air')
    W.facing(b, ELDER_SEAT, 'avatarbending:swamp_elder_seat', 'south')
    W.lantern(b, (tx, CHAMBER_TOP, tz), hanging=True)
    # root flare at the base
    for ang in range(0, 360, 20):
        a = math.radians(ang)
        for r in range(TRUNK_R + 1, TRUNK_R + 5):
            x, z = round(tx + r * math.cos(a)), round(tz + r * math.sin(a))
            W.put(b, (x, 0, z), 'minecraft:muddy_mangrove_roots', {'axis': 'y'})
            if r < TRUNK_R + 3:
                W.put(b, (x, 1, z), 'minecraft:mangrove_roots', {'waterlogged': 'false'})
    # branches radiating to the canopy
    for ang in range(0, 360, 45):
        a = math.radians(ang + 10)
        axis = 'x' if abs(math.cos(a)) > abs(math.sin(a)) else 'z'
        for r in range(TRUNK_R, 14):
            x, z = round(tx + r * math.cos(a)), round(tz + r * math.sin(a))
            y = 15 + (r - TRUNK_R) // 2
            W.log(b, (x, y, z), 'minecraft:jungle_wood', axis)
    # the canopy: a broad, slightly domed disc of leaves
    for x in range(tx - CANOPY_R, tx + CANOPY_R + 1):
        for z in range(tz - CANOPY_R, tz + CANOPY_R + 1):
            d = math.hypot(x - tx, z - tz)
            if d > CANOPY_R:
                continue
            base = CANOPY_Y + (2 if d < 8 else 1 if d < 13 else 0)
            for y in range(CANOPY_Y - 1, base + 1):
                if y == CANOPY_Y - 1 and W.noise(x, y, z, 101) < 0.5:
                    continue
                leaf = 'minecraft:jungle_leaves' if W.noise(x, y, z, 102) < 0.6 else 'minecraft:mangrove_leaves'
                W.leaves(b, (x, y, z), leaf)
    # hanging aerial roots dropping from the canopy toward the ground
    for ang in range(0, 360, 17):
        a = math.radians(ang)
        r = 8 + int(W.noise(ang, 0, 0, 103) * 8)
        x, z = round(tx + r * math.cos(a)), round(tz + r * math.sin(a))
        bottom = 1 + int(W.noise(ang, 1, 0, 104) * 12)
        for y in range(bottom, CANOPY_Y - 1):
            W.put(b, (x, y, z), 'minecraft:mangrove_roots', {'waterlogged': 'false'})
        W.put(b, (x, bottom - 1, z), 'minecraft:hanging_roots', {'waterlogged': 'false'})
    return b, entities


def main():
    b, entities = banyan()
    W.assert_absent(b, 'banyan_grove_tree', NO_ICE)
    assert b[ELDER_SEAT][0] == 'avatarbending:swamp_elder_seat'
    W.print_census(b, 'banyan_grove_tree')
    W.save(os.path.join(W.STRUCTURES, 'banyan_grove_tree.nbt'), b, BANYAN_SIZE, entities)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/banyan_grove_tree.py`
Expected: `wrote ...\banyan_grove_tree.nbt  size=(41, 30, 41)  cells=4385  entities=0`.

Add to `STRUCTURES` in `generate_water_worldgen.py`:

```python
    'banyan_grove_tree': dict(
        templates=[('water/banyan_grove_tree', 1)],
        biomes=['minecraft:swamp', 'minecraft:mangrove_swamp'],
        heightmap='WORLD_SURFACE_WG', start=0, terrain='beard_thin',
        spacing=48, separation=18, salt=820250904, exclusion=('water/foggy_swamp_village', 6)),
```

Run the generator (four structures listed).

- [ ] **Step 6: Render and look**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/banyan_grove_tree.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py banyan_grove_tree.nbt --out build/shots/water --suffix _t14_overview
python build_scripts/render_textured.py banyan_grove_tree.nbt --out build/shots/water --pitch 0.15 --suffix _t14_roots
python build_scripts/render_textured.py banyan_grove_tree.nbt --out build/shots/water --cut z --maxy 12 --suffix _t14_cutz_chamber
python .claude/skills/rendering-minecraft-structures/block_census.py $S/banyan_grove_tree.nbt
```

All `(ok)`. Check: a broad domed canopy on a massive fused trunk; aerial roots hanging from the
canopy's underside at many radii and lengths (not a regular fence of equal columns — the skill's
"mechanical regularity" warning); the root flare at the base; in the cutaway the hollow chamber
with its moss floor, hanging lantern, the south entrance, and the elder's seat facing it.

- [ ] **Step 7: Run all GameTests; prove the template test can fail**

Run `runGameTestServer`: `All <N> required tests passed :)` including `banyangrovetreetemplateloads`.
Break it: delete the `W.facing(b, ELDER_SEAT, 'avatarbending:swamp_elder_seat', 'south')` line in
`banyan()` and the `assert b[ELDER_SEAT]...` line in `main()`; re-run the script. Expected:
`banyangrovetreetemplateloads` FAILS ("the elder sits in the root chamber"). Restore both, re-run;
green.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/SwampElderRules.java src/test/java/com/avatarbending/core/water/SwampElderRulesTest.java \
  src/main/java/com/avatarbending/block/water/SwampElderSeatBlock.java \
  src/main/java/com/avatarbending/registry/WaterBlocks.java src/main/java/com/avatarbending/registry/WaterItems.java \
  src/main/java/com/avatarbending/gametest/water/SwampElderGameTests.java \
  build_scripts/water/banyan_grove_tree.py build_scripts/water/generate_water_worldgen.py \
  src/main/resources/data/avatarbending/structures/water/banyan_grove_tree.nbt \
  src/main/resources/data/avatarbending/worldgen src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water-world): the banyan-grove tree and the Foggy Swamp elder who sells Plantbending

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 15: The Fire Nation waterbender prison ruin — Hama's cell

Water spec 2.3: bloodbending "was invented by Hama in a Fire Nation prison built to hold
waterbenders"; the source is "Hama's scroll, rare loot in a Fire Nation prison structure — the
canon site of its invention. The player must go looking." Ruling P-7: a small ruin in hot
biomes, the only source of the scroll, and the scroll never generates while
`bloodbending.enabled` is false (the chest names `chests/water/fire_nation_prison`, whose first
pool carries Task 7's `avatarbending:bloodbending_enabled` condition). The prison's purpose was to
keep water away from its inmates, so the build holds **no water, ice, snow, kelp, seagrass or
cauldron** (asserted); cages are raised on pillars and hung on chains. Fire Nation colour comes in
horizontal red bands on black stone (the skill's palette-contrast rule: no red/black speckle).

Placement: desert, badlands (three kinds), savanna, savanna plateau; `start_height` -1 (floor
half a step into the ground); `beard_thin`; spacing 56 / separation 20. Size **27 x 14 x 21**.

**Files:**
- Create: `build_scripts/water/fire_nation_prison.py`
- Modify: `build_scripts/water/generate_water_worldgen.py` (one row)
- Create (generated): `.../structures/water/fire_nation_prison.nbt` + its four worldgen JSON files
- Modify: `WaterStructureTemplateGameTests.java` (append)

**Interfaces:**
- Consumes: `water_nbt`; loot table `avatarbending:chests/water/fire_nation_prison` (Task 7).
- Produces: template and structure `avatarbending:water/fire_nation_prison`; `HAMA_CHEST` (23, 5, 10).

- [ ] **Step 1: Write the failing template test**

Append inside `WaterStructureTemplateGameTests` (no new imports):

```java
    // ------------------------------------------------------------------ Task 15: the prison ruin

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void fireNationPrisonTemplateLoads(GameTestHelper helper) {
        StructureTemplate prison = template(helper, "water/fire_nation_prison", 27, 14, 21);
        helper.assertTrue(count(prison, Blocks.WATER) == 0 && count(prison, Blocks.ICE) == 0,
                "the prison was built to keep water away from its inmates");
        List<StructureTemplate.StructureBlockInfo> chests =
                prison.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.CHEST);
        helper.assertTrue(chests.size() == 1 && chests.get(0).nbt() != null
                        && "avatarbending:chests/water/fire_nation_prison".equals(chests.get(0).nbt().getString("LootTable")),
                "exactly one chest, Hama's, with the prison loot table");
        helper.succeed();
    }
```

Run `runGameTestServer`: `firenationprisontemplateloads` FAILS.

- [ ] **Step 2: Write the prison**

Create `build_scripts/water/fire_nation_prison.py`:

```python
"""The Fire Nation waterbender prison ruin (water spec section 2.3; ruling P-7).

Canon: bloodbending was invented by Hama in a Fire Nation prison built to hold waterbenders --
the captives were kept in cages lifted off the ground, away from any water they could bend.
The only source of Hama's scroll in the game is the chest in her cell here, and only while the
server config bloodbending.enabled is true (the loot table's avatarbending:bloodbending_enabled
condition, Task 7).

Block translation: a small, half-collapsed red-and-black stone keep in a hot biome; iron-bar
cages raised on stone pillars with chains; a guard room with Fire Nation red banners and a cold
brazier; Hama's cell at the far end. NOT ONE WATER BLOCK -- the script asserts it -- because the
prison's whole design was to keep water away from its inmates.

    python build_scripts/water/fire_nation_prison.py     # writes fire_nation_prison.nbt
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

SIZE = (27, 14, 21)
LOOT = 'avatarbending:chests/water/fire_nation_prison'
# One hue family per surface (skill rule: mixing blocks ~60 luma apart reads as a chessboard);
# the Fire Nation red comes as horizontal bands, not as speckle.
WALL = [('minecraft:polished_blackstone_bricks', 4), ('minecraft:cracked_polished_blackstone_bricks', 2),
        ('minecraft:blackstone', 1)]
RED_BAND_Y = (3, 7)
FLOOR = [('minecraft:polished_blackstone', 3), ('minecraft:blackstone', 2), ('minecraft:basalt', 1)]
HAMA_CHEST = (23, 5, 10)
DRY = ('water', 'ice', 'kelp', 'seagrass', 'snow', 'cauldron')


def keep(b):
    """The keep's shell, x 0..26, z 0..20: walls to y 9, broken away by noise near the top."""
    W.fill_tex(b, 0, 0, 0, 26, 0, 20, FLOOR, 111)
    for x in range(27):
        for z in range(21):
            if not (x in (0, 26) or z in (0, 20)):
                W.hollow(b, x, 1, z, x, 9, z)
                continue
            for y in range(1, 10):
                ruined = y >= 6 and W.noise(x, y, z, 112) < 0.35 + 0.1 * (y - 6)
                block = 'minecraft:red_nether_bricks' if y in RED_BAND_Y else W.tex(WALL, x, y, z, 113)
                W.put(b, (x, y, z), 'minecraft:air' if ruined else block)
    # a partial roof: only the guard-room end survived
    W.fill_tex(b, 1, 10, 1, 8, 10, 19, WALL, 114)
    W.hollow(b, 12, 1, 20, 14, 4, 20)             # the broken gate
    # an interior wall splits the guard room (x 1..8) from the cell hall
    for z in range(1, 20):
        for y in range(1, 7):
            if not (9 <= z <= 11 and y <= 3):
                W.put(b, (9, y, z), W.tex(WALL, 9, y, z, 115))


def guard_room(b):
    for z in (4, 16):
        W.put(b, (1, 5, z), 'minecraft:red_wall_banner', {'facing': 'east'})
    W.put(b, (8, 5, 10), 'minecraft:red_wall_banner', {'facing': 'west'})
    W.put(b, (4, 1, 10), 'minecraft:campfire', {'lit': 'false', 'signal_fire': 'false',
                                                'facing': 'north', 'waterlogged': 'false'})
    for x, z in ((3, 9), (5, 9), (3, 11), (5, 11)):
        W.put(b, (x, 1, z), 'minecraft:polished_blackstone_brick_wall', {
            'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none',
            'waterlogged': 'false'})
    W.put(b, (2, 1, 2), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})


def cage(b, x0, z0):
    """A 3x3 iron-bar cage lifted three blocks off the floor on a stone pillar, chained to the
    ceiling beam: the waterbender cages, kept dry and off the ground."""
    W.fill(b, x0 + 1, 1, z0 + 1, x0 + 1, 3, z0 + 1, 'minecraft:polished_blackstone_bricks')
    W.fill(b, x0, 4, z0, x0 + 2, 4, z0 + 2, 'minecraft:polished_blackstone')
    for x in range(x0, x0 + 3):
        for z in range(z0, z0 + 3):
            for y in (5, 6):
                if x in (x0, x0 + 2) or z in (z0, z0 + 2):
                    W.put(b, (x, y, z), 'minecraft:iron_bars')
            W.put(b, (x, 7, z), 'minecraft:polished_blackstone_slab', {'type': 'bottom',
                                                                     'waterlogged': 'false'})
    for y in range(8, 10):
        W.put(b, (x0 + 1, y, z0 + 1), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})


def hama_cell(b):
    """The last cage, larger, where Hama waited out the dry years: her scroll's only chest."""
    x0, z0 = 21, 8
    W.fill(b, x0, 1, z0, x0 + 4, 3, z0 + 4, 'minecraft:polished_blackstone_bricks')
    W.fill(b, x0, 4, z0, x0 + 4, 4, z0 + 4, 'minecraft:polished_blackstone')
    for x in range(x0, x0 + 5):
        for z in range(z0, z0 + 5):
            for y in (5, 6, 7):
                edge = x in (x0, x0 + 4) or z in (z0, z0 + 4)
                W.put(b, (x, y, z), 'minecraft:iron_bars' if edge else 'minecraft:air')
    W.hollow(b, x0, 5, z0 + 2, x0, 6, z0 + 2)     # its door, bent open
    W.chest(b, HAMA_CHEST, 'west', LOOT)
    for k in range(3):                            # steps up to the cell floor
        W.stair(b, (x0 - 1 - k, 4 - k, z0 + 2), 'minecraft:polished_blackstone_brick_stairs', 'east')
        W.fill(b, x0 - 1 - k, 1, z0 + 2, x0 - 1 - k, 3 - k, z0 + 2, 'minecraft:polished_blackstone_bricks')


def main():
    b = {}
    keep(b)
    guard_room(b)
    for x0, z0 in ((11, 2), (15, 2), (11, 15), (15, 15)):
        cage(b, x0, z0)
    hama_cell(b)
    W.auto_connect(b)
    W.assert_absent(b, 'fire_nation_prison', DRY)
    chests = [p for p, v in b.items() if v[0] == 'minecraft:chest']
    assert chests == [HAMA_CHEST], chests
    W.print_census(b, 'fire_nation_prison')
    W.save(os.path.join(W.STRUCTURES, 'fire_nation_prison.nbt'), b, SIZE)


if __name__ == '__main__':
    main()
```

Run: `python build_scripts/water/fire_nation_prison.py`
Expected: `wrote ...\fire_nation_prison.nbt  size=(27, 14, 21)  cells=5822  entities=0`.
Asserts: nothing wet anywhere; exactly one chest, at `HAMA_CHEST`.

- [ ] **Step 3: Add the placement row**

```python
    'fire_nation_prison': dict(
        templates=[('water/fire_nation_prison', 1)],
        biomes=['minecraft:desert', 'minecraft:badlands', 'minecraft:eroded_badlands',
                'minecraft:wooded_badlands', 'minecraft:savanna', 'minecraft:savanna_plateau'],
        heightmap='WORLD_SURFACE_WG', start=-1, terrain='beard_thin',
        spacing=56, separation=20, salt=820250905, exclusion=None),
```

Run the generator: all five structures listed.

- [ ] **Step 4: Render and look**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/fire_nation_prison.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
python build_scripts/render_textured.py fire_nation_prison.nbt --out build/shots/water --suffix _t15_overview
python build_scripts/render_textured.py fire_nation_prison.nbt --out build/shots/water --cut z --suffix _t15_cutz
python build_scripts/render_textured.py fire_nation_prison.nbt --out build/shots/water --cut x --suffix _t15_cutx
python .claude/skills/rendering-minecraft-structures/block_census.py $S/fire_nation_prison.nbt
```

All `(ok)`. Check: a ruined black keep whose wall tops are broken away, two red bands running
round it (bands, not speckle); inside, four iron-bar cages standing on stone pillars and hung on
chains, the guard room under its surviving roof with red wall banners and a cold brazier, and at
the far end Hama's larger cage, its door bent open, the steps up to it and the chest inside.

- [ ] **Step 5: Run the GameTests; prove the test can fail**

Run `runGameTestServer`: `All <N> required tests passed :)` including `firenationprisontemplateloads`.
Break it: add `W.chest(b, (4, 1, 4), 'south', LOOT)` at the end of `guard_room`, and change the
`assert chests == [HAMA_CHEST]` line to `pass`; re-run. Expected: `firenationprisontemplateloads`
FAILS ("exactly one chest, Hama's"). Restore both, re-run; green.

- [ ] **Step 6: Commit**

```bash
git add build_scripts/water/fire_nation_prison.py build_scripts/water/generate_water_worldgen.py \
  src/main/resources/data/avatarbending/structures/water/fire_nation_prison.nbt \
  src/main/resources/data/avatarbending/worldgen src/main/resources/data/avatarbending/tags/worldgen/biome/has_structure \
  src/main/java/com/avatarbending/gametest/water/WaterStructureTemplateGameTests.java
git commit -m "feat(water-world): the Fire Nation waterbender prison ruin and Hama's cell

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

### Task 16: The worldgen really assembles — jigsaw generation, chest references, final verification

Every structure so far was proven as a template. This task proves the **placement data**: the
structure, structure set, start pool and biome tag of all five structures parse into the
registries, and vanilla's own `Structure.generate` — the path chunk generation and
`/place structure` use — returns a valid start whose single piece spans its template (in either
rotation), and generates both Southern variants from the weighted pool. It also proves every
chest in every water template names a loaded loot table and only the prison names the prison's.
Then the whole suite, the build, the renders and the log get one final pass.

**Files:**
- Test: `src/main/java/com/avatarbending/gametest/water/WaterWorldgenGameTests.java`
- Modify: `docs/superpowers/sdd/water-world/progress.md` (ledger lines; never committed)

**Interfaces:**
- Consumes: every template and worldgen file from Tasks 7-15; Task 7's loot tables.
- Produces: nothing new — verification only.

- [ ] **Step 1: Write the worldgen GameTests**

`src/main/java/com/avatarbending/gametest/water/WaterWorldgenGameTests.java`:

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Plan C Task 16: the data-driven worldgen really assembles. For every water structure the
 * structure, structure set, start pool and biome tag parse into the registries, and vanilla's own
 * {@link Structure#generate} -- the code path chunk generation and {@code /place structure} use --
 * produces a valid start whose single piece has the template's size. Biomes are bypassed with an
 * always-true predicate (the GameTest world is a flat plains world); the tags are checked apart.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterWorldgenGameTests {

    /** name, template sizes it may generate at (x, y, z). The Southern village has two variants. */
    private record Expected(String name, int[][] sizes) {}

    private static final List<Expected> STRUCTURES = List.of(
            new Expected("agna_qela", new int[][] {{96, 40, 112}}),
            new Expected("southern_village", new int[][] {{41, 12, 41}, {41, 16, 41}}),
            new Expected("foggy_swamp_village", new int[][] {{45, 14, 45}}),
            new Expected("banyan_grove_tree", new int[][] {{41, 30, 41}}),
            new Expected("fire_nation_prison", new int[][] {{27, 14, 21}}));

    private static final List<String> TEMPLATES = List.of("water/agna_qela", "water/southern_village_raided",
            "water/southern_village_rebuilt", "water/foggy_swamp_village", "water/banyan_grove_tree",
            "water/fire_nation_prison", "water/pieces/agna_qela_palace", "water/pieces/agna_qela_armory",
            "water/pieces/pakku_school", "water/pieces/healing_hut", "water/pieces/spirit_oasis",
            "water/pieces/canal_lock");

    private WaterWorldgenGameTests() {}

    private static ResourceLocation id(String path) {
        return new ResourceLocation(AvatarBending.MODID, path);
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void waterWorldgenRegistriesParse(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        for (Expected e : STRUCTURES) {
            Structure structure = access.registryOrThrow(Registries.STRUCTURE).get(id("water/" + e.name()));
            helper.assertTrue(structure != null, "structure avatarbending:water/" + e.name() + " must parse");
            helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).get(id("water/" + e.name())) != null,
                    "structure set water/" + e.name() + " must parse");
            helper.assertTrue(access.registryOrThrow(Registries.TEMPLATE_POOL).get(id("water/" + e.name())) != null,
                    "template pool water/" + e.name() + " must parse");
            var tag = access.registryOrThrow(Registries.BIOME)
                    .getTag(TagKey.create(Registries.BIOME, id("has_structure/" + e.name())));
            helper.assertTrue(tag.isPresent() && tag.get().size() > 0, "biome tag has_structure/" + e.name() + " must list biomes");
            helper.assertTrue(structure.biomes().size() == tag.get().size(), e.name() + " must place in exactly its tag's biomes");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = 400)
    public static void waterStructuresAssembleThroughJigsaw(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        ChunkPos origin = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        for (Expected e : STRUCTURES) {
            Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id("water/" + e.name()));
            Set<Integer> heightsSeen = new HashSet<>();
            int attempts = e.sizes().length > 1 ? 40 : 1;
            for (int i = 0; i < attempts; i++) {
                ChunkPos at = new ChunkPos(origin.x + i * 16, origin.z);
                StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(),
                        level.getChunkSource().randomState(), level.getStructureManager(), level.getSeed(), at, 0,
                        level, biome -> true);
                helper.assertTrue(start.isValid(), e.name() + " must produce a valid structure start");
                helper.assertTrue(start.getPieces().size() == 1, e.name() + " is a single-piece jigsaw (ruling C-1), got "
                        + start.getPieces().size() + " pieces");
                BoundingBox box = start.getPieces().get(0).getBoundingBox();
                boolean matches = false;
                for (int[] size : e.sizes()) {
                    boolean flat = (box.getXSpan() == size[0] && box.getZSpan() == size[2])
                            || (box.getXSpan() == size[2] && box.getZSpan() == size[0]);   // rotated 90 degrees
                    matches |= flat && box.getYSpan() == size[1];
                }
                helper.assertTrue(matches, e.name() + " piece must span its template, got " + box);
                heightsSeen.add(box.getYSpan());
            }
            if (e.sizes().length > 1) {
                helper.assertTrue(heightsSeen.size() == e.sizes().length,
                        e.name() + " must generate every variant of its start pool in 40 tries, saw heights " + heightsSeen);
            }
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA)
    public static void everyWaterChestNamesALoadedLootTable(GameTestHelper helper) {
        var keys = helper.getLevel().getServer().getLootData().getKeys(LootDataType.TABLE);
        for (String path : TEMPLATES) {
            StructureTemplate template = helper.getLevel().getStructureManager().get(id(path)).orElseThrow();
            for (StructureTemplate.StructureBlockInfo chest :
                    template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.CHEST)) {
                String table = chest.nbt() == null ? "" : chest.nbt().getString("LootTable");
                helper.assertTrue(keys.contains(new ResourceLocation(table)), path + " chest at " + chest.pos()
                        + " names loot table '" + table + "', which is not loaded");
                helper.assertTrue(!table.endsWith("fire_nation_prison") || path.endsWith("fire_nation_prison"),
                        "only the prison's chest may hold Hama's scroll (P-7), found in " + path);
            }
        }
        helper.succeed();
    }

}
```

- [ ] **Step 2: Run everything**

```bash
./gradlew build --console=plain
./gradlew runGameTestServer --console=plain
```

Expected: `BUILD SUCCESSFUL` (all unit tests, `ClientBoundaryTest` included), then
`All <N> required tests passed :)` where the list includes `waterworldgenregistriesparse`,
`waterstructuresassemblethroughjigsaw`, `everywaterchestnamesaloadedloottable` and every test
named in Tasks 1-15.

- [ ] **Step 3: Prove the jigsaw test can fail**

Break it: in `generate_water_worldgen.py` change the `fire_nation_prison` row's template to
`('water/fire_nation_prisonx', 1)`, re-run the generator. Expected:
`waterstructuresassemblethroughjigsaw` FAILS for `fire_nation_prison` (no valid start, or a
piece that does not span the template — the pool's only element names a missing template).
Restore, re-run; green.
Break it again: set `MAX_DISTANCE = 120` and delete the generator's `assert MAX_DISTANCE + ...`
line, re-run it. Expected: the game test server logs a registry load error for
`avatarbending:water/agna_qela` ("Structure size including terrain adaptation must not exceed
128") and `waterworldgenregistriesparse` fails or the server refuses to start — either proves the
limit is enforced by the jar exactly as the generator's docstring states. Restore, re-run; green.

- [ ] **Step 4: Read the server log for silent failures**

```bash
grep -inE "Couldn't parse|Failed to load|Unknown (block|item)|Missing|Invalid|avatarbending.*error" run/logs/latest.log | grep -iv "optional" | head -40
```

Expected: nothing that names an `avatarbending` resource. Any hit naming a water template,
loot table, pool, structure, tag, model or blockstate is a bug to fix now (rules: log load
failures loudly; silent degradation is how a feature ships inert).

- [ ] **Step 5: The full render set, for the reviewer**

```bash
S=src/main/resources/data/avatarbending/structures/water
python .claude/skills/rendering-minecraft-structures/textured/export_assets.py --mod-namespace avatarbending $S/*.nbt $S/pieces/*.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar --mod src/main/resources/assets/avatarbending
for n in agna_qela southern_village_raided southern_village_rebuilt foggy_swamp_village banyan_grove_tree fire_nation_prison; do
  python build_scripts/render_textured.py $n.nbt --out build/shots/water --suffix _final
done
for n in agna_qela agna_qela_palace spirit_oasis canal_lock healing_hut agna_qela_armory fire_nation_prison; do
  python build_scripts/render_textured.py $n.nbt --out build/shots/water --cut z --hide minecraft:water --suffix _final_cutz_nowater
done
python build_scripts/render_textured.py agna_qela.nbt --out build/shots/water --yaw 0.0 --pitch 0.3 --suffix _final_harbor
for f in $S/*.nbt $S/pieces/*.nbt; do echo "== $f"; python .claude/skills/rendering-minecraft-structures/block_census.py $f | head -12; done
```

(Run the renders one structure per call, as written: one failed page must not abort the rest.)
Every render prints `(ok)` with no `MISSING`. List every PNG path in the task report; the
reviewer opens each one. The export must report zero missing blockstates — Plan B's
`spirit_oasis_spring`, `ice_dodging_start` and `ice_dodging_finish` included.

- [ ] **Step 6: Ledger**

Append to `docs/superpowers/sdd/water-world/progress.md` (not committed): one line per Task 1 name
substitution (if any), and:

```
Plan C complete: structures agna_qela 96x40x112, southern_village_raided 41x12x41, southern_village_rebuilt 41x16x41, foggy_swamp_village 45x14x45, banyan_grove_tree 41x30x41, fire_nation_prison 27x14x21; pieces palace 27x26x33, armory 21x10x17, school 25x8x25, hut 11x8x11, oasis 27x16x27, canal_lock 15x9x6, arena 24x12x24.
Plan C shared-file edits (for the merger): WaterRegistries.register +1 line (WaterLootConditions); build.gradle gameTestOnlyPatterns +1 entry (structures/water/pieces/**); en_us.json appended keys; .gitignore +4 lines identical to 54d9939; .claude/skills/rendering-minecraft-structures + render_textured.py identical to 54d9939 (C-2).
Plan C -> Plan D: call WaterBendingTarget.onWaterBending on any water hit; SpiritOasisRite.completeCounter from phase_change_counter; SpiritOasisRite.arm for rite tests; keep requiredTier() equal to WaterScrollCatalog (C-4).
```

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/gametest/water/WaterWorldgenGameTests.java
git status --short    # expect: nothing else of Plan C's unstaged; nothing from build/, run/, .superpowers/
git commit -m "test(water-world): water worldgen assembles through jigsaw; chests name loaded tables

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

---

## Self-Review

### 1. Spec coverage (every row this plan owns → task)

| Spec row | Where |
|---|---|
| 2.2 Awakening — Pakku's school, the scroll form as a rhythm challenge on moving targets, passing awakens water (P-6) | Task 3 (mechanic, arena GameTests), Task 10 (in the real courtyard) |
| 2.2 the master's dialogue carries the "school refused to teach women to fight" change; no appearance gating | Task 3 lang `drill_begins`; no gate exists anywhere |
| 2.2 Master trial part one — chi-path mannequins, in order, no branch, timer; grants Healing (P-6: needs Adept, grants Master) | Task 4 (mechanic), Task 10 (real hut) |
| 2.2 Master trial part two — offering beneath the moon gate, moon bridge, Tui and La circling, rite armed; Pakku's counter finishes it | Task 5 (offering, arming, `completeCounter`/`isRiteArmed`/`arm` seam), Task 11 (gate, bridge, koi in the oasis); the counter itself is Plan D |
| 2.2 Plantbending purchasable from the Foggy Swamp elder afterwards (D4, D11) | Task 14 |
| 2.3 not taught by the master, who names the ban | Task 3 (`pakku_master_dialogue`, `pakku_refuses_bloodbender`) |
| 2.3 source: Hama's scroll, rare loot in a Fire Nation prison (P-7) | Task 7 (item, table), Task 15 (prison, only chest) |
| 2.3 consequence: permanent and public; master teaches nothing more; canal locks refuse | Task 7 (flag + broadcast), Tasks 3/4/5 (refusals), Task 6 (lock refuses), Task 14 (elder, C-8) |
| 2.3 config flag disables the scroll's spawn (P-7: and the scroll refuses) | Task 7 (loot condition + item gate, both GameTested with the flag off) |
| 3 Agna Qel'a: ice masses, snow infill, ice windows, painted trim | Task 8 |
| 3 whale-bone ribs visible in every large span | Tasks 6/8 (lock walls, gate arch, bridges, dwellings, buttresses), 9 (hall arch, armory beams), 10 (hut ribs, school arch), 12 (rebuilt beams); asserted counts |
| 3 one carved-ice block per facade | Task 2 (blocks), Tasks 8-10, 12 (placed; >= 20 asserted in the city) |
| 3 curtain wall, blue-ice gate, offshore blue-ice spike field angled outward | Task 8 (harbor render checks the lean) |
| 3 canals between tiers bridged by packed-ice arches | Task 8 (bridges clear a boat) |
| 3 canal lock — sealed chamber, gates, water rises, bending-only, non-benders cannot enter by water (P-8) | Task 6 (mechanic + `WaterBendingTarget`), Task 8 (in the city and as a real-template GameTest) |
| 3 Royal Palace — pyramid, grand staircase with totem poles, pool with waterfalls fed from pipes, arch on four pillars, cauldron sculptures, insignia, waterfall behind the arch | Task 9 |
| 3 healing huts with chi-path mannequins; armory with weapon racks and captured uniforms; Pakku's school with targets and a water channel | Tasks 9, 10 |
| 3 loot: Novice throughout, Adept in palace and armory | Task 7 (tables + `scrollsappearonlyattheirsites`), chests placed Tasks 8-10 |
| 3 Spirit Oasis — walled, verdant, pond, rock works, trees, flowers, moon gate, moon bridge, koi on a circling path, no snow, no ice, never freezes; the vial obtained here | Task 11 (+ B's spring placed), Task 5 (koi) |
| 3 Southern village — raided (common) and rebuilt (rarer) with every listed feature; its loot; the ice-dodging hook | Task 12, Task 7 |
| 3 Foggy Swamp stilt village — stilts in shallow water, no-railing walkways, moss roofs, central fire pit, skiffs, pens, no ice anywhere | Task 13 |
| 3 banyan-grove tree — very large, hollow root chamber, hanging aerial roots; the elder | Task 14 |
| 3 rendering note — `cut=z` and `hide=water` on the canal lock chambers, the ice domes and tiered interiors, the walled oasis; spike field checked in the textured viewer | Tasks 8-11, 15, 16 (explicit shots) |
| 5 waterbending scroll (24-step postures, expensive rare loot) | Tasks 2 (art), 7 (items, tooltips, rare pools) |
| 6 the full-moon offering is a repeatable ritual granting a temporary lunar blessing | Task 5 |
| 6 harming either koi triggers a local lunar eclipse until the next full moon | Task 5 |
| 6 heirloom necklace with the carver's name as Southern-village loot | Task 7 (`set_nbt` with Plan B's keys) |
| Rulings P-3 (blocks not NPCs), P-5 (Adept tier gates: Adept scrolls and the healing trial), P-6, P-7, P-8, D10, D11 | Tasks 3-7, 14; P-5 promotion itself is Plan A's |
| Master spec 5.4 world edits (lock), 11 verification (textured, cut-away renders before commit) | Task 6; Tasks 8-16 |

### 2. Placeholder scan

Searched for TBD / TODO / "similar to" / "add validation" / "implement later": none. Every code
step carries complete code; every file is inlined in full. The two
explicitly conditional steps are Task 1 Step 1 (substitute a Plan A/B name if it differs —
exact grep commands and a ledger line) and Task 5 Step 9's note (route a Plan A semantic mismatch
to the controller); both say exactly what to do.

### 3. Type and name consistency

- `WaterScrollForm.FIGURE_COUNT` (22) is a compile-time constant so `AwakeningTrialGameTests.DRILL_TIMEOUT` can be an annotation value; `PostureRhythmTest` pins it to `FIGURES.size()`.
- `TrainingTargetBlock.POSTURE` 0..7 = `WaterScrollForm.Posture.ordinal()`; `agna_qela_school.target_positions()` writes `posture` 0..7.
- `ChiPathNodeBlock.STEP` 0..11, `BRANCH`, `LIT`; `agna_qela_school.ROUTE` (6) / `BRANCHES` (4) and `HealingHutTrialGameTests.ROUTE` / `BRANCHES` have the same shape; the template test asserts 10 nodes.
- `CanalLockGeometry` constants = `canal_lock.py`'s mirrored block; `CanalLockStoneBlock.cellPos` (inward = `facing.getOpposite()`, along = `facing.getClockWise()`) = `canal_lock.cell()` (`OPPOSITE`, `CLOCKWISE` tables); the real-template GameTest is the tie-breaker.
- Block-state property names in the scripts (`facing`, `section`, `corner`, `posture`, `lit`, `step`, `branch`, `stage`, `level`) equal the Java property names; enum values are the lower-case `getSerializedName()`s.
- Template sizes: script `SIZE`/`*_SIZE` constants = `WaterStructureTemplateGameTests` expectations = `WaterWorldgenGameTests.STRUCTURES` = the Task 16 ledger line.
- Loot table ids in `generate_water_loot.py` = the `chests/water/...` strings the structure scripts write = `WaterScrollLootGameTests.TABLES`.
- `SpiritOasisRite.HEALING_ID` is `HealingHutTrial.HEALING_ID`; `PHASE_CHANGE_ID` = `SwampElderSeatBlock.PHASE_CHANGE_ID` = `"avatarbending:phase_change"`.
- GameTest names are the lower-cased method names (verified: Forge's `GameTestRegistry` patch with `@PrefixGameTestTemplate(false)`); all are unique across the Plan C classes and do not collide with `FireFistsGameTests` / `ScrollAndEquipGameTests`.
- Every test that changes shared state (day time, the server config, drill searches) runs in its own `batch`.

Verification done while writing this plan (scratchpad only, nothing in the worktree): every
Python script was run and its asserts pass with the sizes and cell counts quoted in the tasks;
every template was exported and rendered headlessly (only Plan B's then-unwritten blocks were
missing); every Java file in this plan was compiled with `javac` against the 1.20.1 mapped Forge
jar and Plan A's committed classes (stubs only for `WaterProfile`/`WaterProfiles`/`WaterChiSampler`
and Plan B's two marker fields); the pure classes' 27 unit tests were run with JUnit 5 and pass.

## What this plan deliberately does not include

| Item | Owner |
|---|---|
| Pakku's counter performed live; the rite's incoming stream; calling `completeCounter` | Plan D (`phase_change_counter`) |
| Bloodbending's full-moon-only cast gate, resistance window, the ability refusing when the config is off | Plan D |
| The sixteen abilities themselves, their variant lang names, `WaterWorldEdit` calling `WaterBendingTarget` | Plan D |
| The chi-sampler effect of the blessing / eclipse flag, the D8 eclipse schedule, D9 Adept promotion | Plan A (done) |
| Water skin, weapons, foods, necklaces, spirit oasis spring and vial, ice-dodging markers / run / marks, swamp skiff, all sounds | Plan B |
| NPC entities: Pakku, the Southern elder, the swamp elder, canoe-poling benders, hostile-neutral reactions to bloodbenders | master spec Phase 5 (ruling P-3); rulings C-7 (no Southern elder block) |
| Catgators | none — no plan has the entity (ruling C-18) |
| The submarine and its static wreck | cut (D12); no plan |
| Style variants (Northern / Southern / Foggy Swamp animation) | deferred with animation (P-2, P-8) |
| Spiritbending | deferred to Phase 5 (spec open item 4) |

## API verification

Checked in `build/createMcpToSrg/output.tsrg`, with `javap` (JDK 17) on
`forge-1.20.1-47.4.23_mapped_official_1.20.1.jar`, and in `forge-1.20.1-47.4.23-sources.jar`;
then every Java file here was compiled against that jar.

| Name | Where verified | Verdict |
|---|---|---|
| `BlockBehaviour.use(BlockState, Level, BlockPos, Player, InteractionHand, BlockHitResult)`, `tick(BlockState, ServerLevel, BlockPos, RandomSource)`, `getShape(...)` | javap `BlockBehaviour` | OK |
| `LevelAccessor.scheduleTick(BlockPos, Block, int)` | javap | OK |
| `HorizontalDirectionalBlock.FACING` (abstract class, protected ctor) | javap | OK |
| `EnumProperty.create(String, Class)`, `IntegerProperty.create(String,int,int)`, `BooleanProperty.create(String)`, `StateDefinition.Builder.add(Property...)` | javap | OK |
| `BlockBehaviour.Properties.of/mapColor/strength(float,float)/noLootTable/pushReaction/lightLevel/noOcclusion/friction/sound`; `MapColor.ICE/WOOD/QUARTZ/SNOW/PLANT`; `SoundType.GLASS/WOOD/STONE/BONE_BLOCK/ROOTS`; `PushReaction.BLOCK` | javap | OK |
| `Block.box`, `Block.getDrops(BlockState, ServerLevel, BlockPos, BlockEntity)`, `Block.UPDATE_ALL` | javap | OK |
| `BlockPlaceContext.getHorizontalDirection()` (from `UseOnContext`), `getClickedPos`, `getLevel` | javap | OK |
| `BlockSnapshot.create(ResourceKey<Level>, LevelAccessor, BlockPos)`, `restore(boolean, boolean)` | Forge sources | OK |
| `ForgeEventFactory.onBlockPlace(Entity, BlockSnapshot, Direction)` → `boolean` cancelled | Forge sources | OK |
| `ForgeConfigSpec.ConfigValue.set(T)` (needs the config loaded) ; `GameTestServer` fires `handleServerAboutToStart` (loads SERVER configs) | Forge sources, `GameTestServer.java.patch` | OK |
| `DeferredRegister.create(ResourceKey, String)`; `Registries.LOOT_CONDITION_TYPE`; `LootItemConditionType(Serializer)`; `Serializer.serialize/deserialize`; `LootItemCondition.getType()` + `Predicate<LootContext>` | Forge sources, javap | OK |
| `MinecraftServer.getLootData()`; `LootDataResolver.getLootTable(ResourceLocation)` (returns `EMPTY` if absent); `LootDataManager.getKeys(LootDataType.TABLE)` (an unparsable table is absent) | javap | OK |
| `LootParams.Builder(ServerLevel).withParameter(...).create(LootContextParamSets.CHEST)`; `LootContextParams.ORIGIN`; `LootTable.getRandomItems(LootParams)` → `ObjectArrayList<ItemStack>` | javap | OK |
| Loot JSON: entry types `item` / `empty`; `weight`, `functions`, `conditions`, `rolls`, `bonus_rolls`; functions `set_count`, `set_nbt` (`tag`); condition `survives_explosion` | javap string constants (`LootPoolEntries`, `LootItemFunctions`, `SetNbtFunction$Serializer`, `LootPool$Serializer`, `LootItemConditions`) | OK |
| `Biome.shouldFreeze(LevelReader, BlockPos)` / `shouldSnow` — false when block light >= 10 | javap -c (`bipush 10`) | OK |
| `IceBlock.randomTick` melts when block light > 11 - lightBlock; `SnowLayerBlock.randomTick` when > 11 | javap -c (`bipush 11`) | OK |
| `JigsawStructure` codec: `size` 0..7, `max_distance_from_center` 1..128, `verifyRange` max + (12 unless `none`) <= 128; `start_pool`, `start_height`, `project_start_to_heightmap`, `use_expansion_hack` | javap -c `JigsawStructure` | OK |
| `Structure` settings `biomes`, `spawn_overrides`, `step`, `terrain_adaptation`; `TerrainAdjustment` = none/bury/beard_thin/beard_box | javap | OK |
| `RandomSpreadStructurePlacement` spacing/separation 0..4096, "Spacing has to be larger than separation"; `StructurePlacement` `salt`, `exclusion_zone` {`other_set`, `chunk_count` 1..16} | javap | OK |
| `StructureTemplatePool` `fallback`, `elements`, `weight` 1..150; `SinglePoolElement` `location`, `processors`; projection `rigid`; `Heightmap.Types` `WORLD_SURFACE_WG`, `OCEAN_FLOOR_WG` | javap | OK |
| No `forge:add_structures` biome modifier — biome membership is the structure's own `biomes` tag | Forge sources (1E controller check) | OK |
| `JigsawPlacement` places children inside the parent's bounds when the connector is inside (not used: C-1) | javap -c (`BoundingBox.isInside`) | noted |
| `Structure.generate(RegistryAccess, ChunkGenerator, BiomeSource, RandomState, StructureTemplateManager, long, ChunkPos, int, LevelHeightAccessor, Predicate<Holder<Biome>>)`; `StructureStart.isValid/getPieces`; `StructurePiece.getBoundingBox`; `BoundingBox.getX/Y/ZSpan` | javap | OK |
| `ServerLevel.getStructureManager()` → `StructureTemplateManager.get(ResourceLocation)` → `Optional<StructureTemplate>`; `StructureTemplate.getSize()`, `filterBlocks(BlockPos, StructurePlaceSettings, Block)`; `StructureBlockInfo.pos/state/nbt` | javap | OK |
| `ServerLevel.getChunkSource()` → `ServerChunkCache.getGenerator()`, `randomState()`; `ChunkGenerator.getBiomeSource()`; `ServerLevel.getSeed()`, `setDayTime(long)` | javap | OK |
| `RegistryAccess.registryOrThrow`; `Registry.get(ResourceLocation)`, `getTag(TagKey)`, `getHolderOrThrow`; `TagKey.create`; `HolderSet.size()`; `Biomes.SNOWY_PLAINS` etc. | javap | OK |
| `GameTestHelper.useBlock(BlockPos, Player)` (uses `MAIN_HAND`), `forEveryBlockInStructure` (relative positions), `onEachTick`, `succeedWhen`, `runAfterDelay`, `setDayTime(int)`, `spawn(EntityType, BlockPos)`, `absolutePos`, `startSequence` | javap / javap -c | OK |
| `@GameTest` `template`, `timeoutTicks`, `batch`; Forge names the template `<ns>:<template>` and the test the lower-cased method name under `@PrefixGameTestTemplate(false)`; templates load from `structures/` (plural) | javap, `GameTestRegistry.java.patch`, `StructureUtils.java.patch`, 1E ruling R2 | OK |
| GameTest log lines `All {} required tests passed :)`, `{} required tests failed :(`, `{} failed! {}` | javap constants (`GameTestServer`, `LogTestReporter`) | OK |
| `WaterAnimal(EntityType, Level)` protected; `Mob.createMobAttributes()`, `setPersistenceRequired`, `removeWhenFarAway`, `requiresCustomPersistence`, `canBeLeashed(Player)`, `addAdditionalSaveData/readAdditionalSaveData`; `LivingEntity.setYBodyRot/setYHeadRot/addEffect`; `Entity.level()`, `defineSynchedData`, `position`, `setDeltaMovement`, `setNoGravity` | javap | OK |
| `SynchedEntityData.defineId/define/get/set`; `EntityDataSerializers.INT` | javap | OK |
| `DamageSource.is(ResourceKey)`, `getEntity`; `DamageTypes.GENERIC_KILL`, `FELL_OUT_OF_WORLD`; `DamageSources.playerAttack(Player)` | javap | OK |
| `EntityType.Builder.of/sized/clientTrackingRange/build`; `MobCategory.WATER_AMBIENT`; `EntityAttributeCreationEvent.put` | javap | OK |
| `EntityRenderersEvent.RegisterRenderers.registerEntityRenderer`; `MobRenderer(Context, M, float)`; `CodModel(ModelPart)`; `ModelLayers.COD`; `Context.bakeLayer`; `EntityRenderer.getTextureLocation(T)` | javap | OK |
| CodModel UV: head `texOffs(11, 0)`, box 2x4x3 (koi textures) | javap -c `CodModel` | OK |
| Template entity NBT keys: `ItemFrame` `Facing` (3D data value) / `Item` / `Fixed`, `HangingEntity` `TileX/Y/Z`, `ArmorStand` `ArmorItems` / `ShowArms`, `Boat` `Type`, `Mob` `PersistenceRequired` | javap constants | OK |
| `SoundEvents.AMETHYST_BLOCK_CHIME`, `PLAYER_SPLASH`, `BEACON_ACTIVATE`, `ELDER_GUARDIAN_CURSE`, `VILLAGER_NO`, `PLAYER_LEVELUP`, `BUCKET_EMPTY` are plain `SoundEvent`s; `ParticleTypes.SPLASH/GLOW/HAPPY_VILLAGER`; `MobEffects.DARKNESS` | javap | OK |
| `PlayerList.broadcastSystemMessage(Component, boolean)`; `Entity.getServer()`, `getDisplayName()`; `LivingEntity.getMainHandItem()`; `ItemStack.is(Item)` | javap | OK |
| `Item.appendHoverText(ItemStack, Level, List<Component>, TooltipFlag)`; `Item.Properties.rarity/stacksTo`; `Rarity.UNCOMMON/RARE/EPIC` | javap | OK |
| Vanilla block ids / states used by the scripts (bamboo_planks, mangrove_roots, muddy_mangrove_roots, hanging_roots, mud_bricks, packed_mud, light, sea_lantern, ...) | the textured exporter resolved every blockstate from `client-extra.jar` (0 missing except Plan B's, unwritten at planning time) | OK |
| **UNVERIFIED** — exact placement offset of a GameTest template relative to `GameTestHelper` coordinates | every template GameTest locates blocks with `forEveryBlockInStructure` + `findOne`, never with hard-coded template coordinates | mitigated |
| **UNVERIFIED** — light-engine settle time after template placement in `runGameTestServer` | `spiritOasisNeverFreezesOrSnows`, `canalLockRisesInTheRealTemplate` use `succeedWhen` (retries to the timeout) | mitigated |
| **UNVERIFIED** — `Structure.generate` in the flat GameTest world returns a valid start for a heightmap-projected single piece | `waterStructuresAssembleThroughJigsaw` (Task 16); if it proves invalid there, fall back to asserting registries + template presence and log it | at the call site |
| **UNVERIFIED** — the deepslate viewer may list `minecraft:light` in `__missing` | Task 11 Step 4 gives the `--hide minecraft:light` fallback | at the call site |
| **UNVERIFIED** — Plan A's `WaterChiSampler.inputsFor` on a detached GameTest player, and Plan B's final ids | Task 1 Step 1 greps; Task 5 Step 9 routes an A-side mismatch to the controller | at the call site |
