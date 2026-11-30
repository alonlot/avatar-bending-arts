# Phase 3B — Earthbending Abilities: EarthWorldEdit, block constructs, the fourteen abilities, seismic sense, metalbending

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ship the playable earthbending roster — earth spec section 3 abilities 1-13 and 15 (lavabending #14 deferred, ruling P-2) with every input variant the spec table lists — on top of Plan 1D's engine (BendingConstruct, BlockEditBudget, the corrected block-edit routine, AbilityCaster, ability families) and Plan 3A's earth foundation (tags, journal, config, ground/jing/fidelity models, pulses). World effects are real and permanent by default, journalled, capped, vetoable, and never drop items.

**Architecture:** One MC-aware world-write service (`world.earth.EarthWorldEdit` / `EarthEditSession`) copies 1D's corrected snapshot→set→event→restore routine, adds the earth journal, caps, tag checks and the degrade-to-construct-only rule, and is the only thing that ever writes a block for earth. Everything that flies, floats or is held is an `entity.earth.EarthBlockConstruct` (a 1D `BendingConstruct` carrying a synced `BlockState`, rendered with that block's own model — P-15) that resolves into a real block on landing through the same service. A generic, element-agnostic `server.CastHook` seam added to 1D's `AbilityCaster` lets `world.earth.EarthCastHook` enforce metal-enclosure negation, surveyors'-chain inhibition, the fleeing cost doubling and the neutral-jing release bonus without earth code inside the engine. Pure rules (raise planning, conversions, the pebble font, shelter geometry, timed statuses, the heart read, seismic markers and ducking) live in `core.earth` with JUnit TDD; every ability ends in GameTests that drive the real `AbilityCaster.tryCast` path against a channel-less networked `ServerPlayer`.

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, Forge GameTest.

**Spec:**
- `docs/superpowers/specs/2026-09-17-earth-kingdom-design.md` — sections 2 (real blocks, journal, bendability, protection), 3 (abilities + passives), 8 (sound). The authority.
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` — 5.2 (primitives), 5.3 (controls), 5.4 (world interaction, binding).
- `.superpowers/sdd/phase-3/progress.md` Phase rulings P-1..P-20 (binding; P-2, P-3, P-11..P-15, P-19 shape this plan) and `.superpowers/sdd/phase-3/interfaces.md` (fixed cross-plan names).
- Plan 1D `C:\Users\alonl\avatar_wt\phase-1d\docs\superpowers\plans\2026-09-17-phase-1d-fire-abilities.md` + its ledger rulings R-FWE, R-HIT, R-B, R-CAST, R-INPUT, R-VFX, R-MS, R-PROJ.

**Execution precondition:** 3B executes only after Plan 1D's foundation milestone (F1-F5, 1D plan Task 1 `BendingConstruct`, FF-P) is merged into `phase-3-earth`, and after 3A, 3C and 3D (order in interfaces.md: 3A -> 3C -> 3D -> merge 1D -> 3B). Task 1 verifies every assumption below against the merged code before any other task starts.

---

## Engine assumptions (verify at merge)

Every symbol this plan consumes from another plan, with the signature this plan's code is written against. Task 1 checks each row against the merged tree and records the verdict in the ledger; if a row differs, Task 1 amends every later task's code in this file (search-and-replace of the call sites) before Task 2 is dispatched. Rows marked *(seen)* were read in the 1D worktree at commit `1178db8` on 2026-09-18; the rest are from 1D's plan/ledger or from interfaces.md.

### From Plan 1D (engine)

| # | Symbol | Expected signature | Source |
|---|---|---|---|
| D1 | `com.avatarbending.primitive.BlockEditBudget` | `public BlockEditBudget(int cap)`; `boolean take()`; `int spent()`; `int remaining()`; `boolean exhausted()` (negative cap = 0) | *(seen)* 1D `5d86ba9` |
| D2 | `com.avatarbending.primitive.FireWorldEdit` routine | **3B-T1: DIFFERS (merged 04408c3)** — real `place(ServerLevel, ServerPlayer actor, BlockPos, Direction face, BlockState, BlockEditBudget)`: `canEdit(level,pos)` guard (block entity / unbendable) → `budget.take()` → inside `EditDropSuppression.open(level, pos)`: `level.captureBlockSnapshots = true` → `level.setBlock(pos, state, UPDATE_ALL)` → collect this edit's captured snapshots → `onMultiBlockPlace`/`onBlockPlace(actor, snapshot, face)` → on veto restore ALL snapshots newest-first under `restoringBlockSnapshots` → on success replay `onPlace` + `markAndNotifyBlock(..., 512)`; real `breakBlock`: guard → take → post `BreakEvent` BEFORE removal → inside `EditDropSuppression.open` `setBlock(pos, AIR, UPDATE_ALL \| UPDATE_SUPPRESS_DROPS)` (double-plant partner removed too). Task 2's `placeRaw`/`breakRaw`/`rollback` and its fail-first steps are amended to mirror it. Was: private `place`: block-entity guard → `budget.take()` → `BlockSnapshot.create(level.dimension(), level, pos)` → `level.setBlockAndUpdate` → `ForgeEventFactory.onBlockPlace(actor, snapshot, face)` → `snapshot.restore(true, false)` on veto; private `breakBlock`: guard → take → post `new BlockEvent.BreakEvent(level, pos, state, actor)` BEFORE removal → `level.setBlock(pos, AIR, Block.UPDATE_ALL)`. Earth copies this routine; it does not call FireWorldEdit. | *(seen)* 1D `5baaf4c`, R-FWE |
| D3 | `com.avatarbending.primitive.Targeting` | **3B-T1: OK** (also has `lookBlock(Player,double)` and `tether(...)`, unused here). `static @Nullable LivingEntity raycastEntity(Player, double)`; `static BlockHitResult raycastBlock(Player, double)`; `static Vec3 lookPoint(Player, double)`; `static List<LivingEntity> cone(Player, double range, double halfAngleDegrees)` (excludes caster, LOS-checked, nearest first); `static List<LivingEntity> sphere(Level, Vec3 centre, double radius, @Nullable Entity exclude)`; `record SurfacePick(BlockPos surface, Direction face, BlockPos adjacent, Vec3 location)`; `static @Nullable SurfacePick surfacePick(Player, double)` | *(seen)* 1D `b312cdf` |
| D4 | `com.avatarbending.entity.BendingConstruct` | **3B-T1: DIFFERS** — real: `spawn(ServerLevel, EntityType<T>, ServerPlayer owner, ResourceLocation abilityId, Vec3 pos, int lifeTicks)` (+ overload with a trailing `Consumer<? super T> beforeAdd`); `configure(ServerPlayer, ResourceLocation abilityId, int lifeTicks)`; `protected @Nullable ServerPlayer owner()` (not final; prefers the live owner object, so a detached test owner works) + `protected boolean isOwner(Entity)` (UUID); `public @Nullable ResourceLocation abilityId()`, `public @Nullable UUID ownerId()`, `public int lifeTicks()`; `protected List<LivingEntity> hitOnce(AABB box, float damage, DamageSource source)` (damage BEFORE source); `protected boolean damageOnce(LivingEntity, float, DamageSource)`; `protected VfxEmitter vfx()`; `canChangeDimensions/isPickable/isPushable/isAttackable` false. Plan amended: the four `BendingConstruct.spawn` calls (Tasks 3, 12, 14, 15) pass the ability id; the two `hitOnce` calls (Tasks 3, 12) swap the last two arguments; `EarthBlockConstruct.abilityId()` (String, clashes with the base's `ResourceLocation abilityId()`) is renamed `earthAbilityId()`. Was: `public abstract class BendingConstruct extends Entity`; ctor `protected BendingConstruct(EntityType<? extends BendingConstruct>, Level)` (sets no-gravity); `public static <T extends BendingConstruct> T spawn(ServerLevel, EntityType<T>, ServerPlayer owner, Vec3 pos, int lifeTicks)`; `public void configure(ServerPlayer, int)`; `@Nullable protected ServerPlayer owner()` (overridable, PlayerList lookup); `protected int life`; `protected abstract void constructTick()`; `protected void onExpire()`; `tick()` = `super.tick(); if client return; if (life-- <= 0) { onExpire(); discard(); return; } constructTick();`; `protected List<LivingEntity> hitOnce(AABB box, DamageSource source, float damage)` (R-HIT; excludes `owner()`, one hit per target per construct); `protected void moveByDelta(Vec3)`; `defineSynchedData`/`readAdditionalSaveData`/`addAdditionalSaveData` implemented (subclasses call `super`); `isPickable()`/`isPushable()` return false | 1D plan Task 1 + R-HIT |
| D5 | `com.avatarbending.server.AbilityCaster` | **3B-T1: OK signature, DIFFERS body** — the checks are `CastRules.check(state, ability)` (adds `NOT_EQUIPPED`: the cast's family must be `state.getEquipped()`), the spend is `if (!state.chi().spend(CastRules.chiCost(ability, charge))) return false;`, and `execute` runs inside `AnimationSync.openCast(player); try { ... } finally { AnimationSync.closeCast(player); }`; sync only when `player.connection != null`. Plan amended: `EarthTestSupport.cast` equips the family first (Task 2); Task 5 Step 4 (b)/(c) rewritten against the real lines. Expected: `public static boolean tryCast(ServerPlayer player, BenderState state, String abilityId, float rawCharge)` with the order: bender → registered `ServerAbility` → `hasLearned(ability.family())` → cooldown ready (variant id) → element → tier allows the variant's tier → finite+clamp charge → `cost = chiCost() * (1 + charge)` → `chi().spend(cost)` → cooldown set → `execute(new AbilityContext(player, state, charge, new ResourceLocation(ability.id())))` → `BenderCapability.sync(player)` → `true` | R-CAST, F5 brief |
| D6 | `com.avatarbending.ability.AbilityVariant` | **3B-T1: OK** `enum AbilityVariant { PRIMARY, MODIFIER, SHIFT }` (pure; also `static fromInput(boolean modifierHeld, boolean shiftHeld)`) | R-INPUT, F5 brief |
| D7 | `com.avatarbending.ability.Ability` | **3B-T1: OK** (`id()`, `element()`, `requiredTier()`, `chiCost()`, `cooldownTicks()`, `translationKey()`) adds `default String family() { return id(); }` and `default AbilityVariant variant() { return AbilityVariant.PRIMARY; }` | R-INPUT |
| D8 | `com.avatarbending.ability.AbilityRegistry` | **3B-T1: OK** (`register` throws `IllegalArgumentException`/`IllegalStateException`; `familyRoots(Element)` returns `List<Ability>`; also `familyRoot(String)`, `resolve(String familyId, AbilityVariant)`, `isFamilyRoot`). `register` validates: a variant's family is already registered with the same element; one ability per (family, variant) slot; `familyRoots(Element)` returns roots | F5 brief |
| D9 | `com.avatarbending.ability.Abilities.bootstrap()` | **3B-T1: DIFFERS** — at 04408c3 the body is `REGISTRY.register(FIRE_FISTS); ANIMATIONS.register(FIRE_FISTS.id(), new AnimationClipSet(...), FireFistsAnimation.STRIKE_SECONDS); bootstrapped = true;` (no `FireAbilities` line yet; 1D adds `FireAbilities.bootstrap()` later). Task 4 Step 8 adds its one line directly before `bootstrapped = true;`. Was expected: after R-MS: `REGISTRY.register(FIRE_FISTS); FireAbilities.register(REGISTRY);` (one line per element) | R-MS |
| D10 | `com.avatarbending.core.BenderCapability.tickPlayer` regen line | **3B-T1: OK** (`state.chi().tick(0.25f, 1.0f); // element multipliers arrive with Task 8's conditions`, no FIRE branch at 04408c3) `state.chi().tick(0.25f, 1.0f);` (if 1D Task 4 has also merged: the non-FIRE `else` branch holds that line) | 1D plan Task 4 Step 8, ledger row 7 |
| D11 | Custom damage-type pattern | **3B-T1: OK** (`fire_bending.json` also has `"effects": "burning"`; `data/minecraft/tags/damage_type/` holds only `is_fire.json`, so Task 3 creates `is_projectile.json`) `core.fire.FireDamage`: `ResourceKey<DamageType>` via `ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(MODID, name))`; `new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(KEY), direct, causing)`; JSON `data/avatarbending/damage_type/<name>.json` with `exhaustion`, `message_id`, `scaling`; tag file `data/minecraft/tags/damage_type/is_fire.json` `replace:false`; lang `death.attack.avatarbending.<name>` + `.item` + `.player` | *(seen)* 1D `ea4e88c`, R-B |
| D12 | `com.avatarbending.gametest` harness pattern | **3B-T1: OK** (shared harness is `gametest.AbilityGameTestSupport`; see the batch rule in Global Constraints) event listeners: `MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, Class, Consumer)` + `unregister(listener)` in `finally`; networked player = `new ServerPlayer(server, level, profile)` + `new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player)` | *(seen)* 1D `FireWorldEditGameTests`, `ScrollAndEquipGameTests` |
| D13 | `@GameTestHolder` / template resolution | **3B-T1: OK** (3A's earth tests use `@GameTest(template = "empty")` → `avatarbending:empty` the same way; every `@GameTest` also carries `batch`, Global Constraints) `@GameTest(template = "earth/gametest_arena")` + `@PrefixGameTestTemplate(false)` resolves to `avatarbending:earth/gametest_arena` → `data/avatarbending/structures/earth/gametest_arena.nbt`; test names are the lower-cased method names and must be globally unique | Forge 47.4.23 `GameTestRegistry.java.patch`, `ForgeGameTestHooks.getTemplateNamespace` (read) |

### From Plan 3A (earth foundation — interfaces.md "3A produces")

| # | Symbol | Expected signature |
|---|---|---|
| A1 | `core.earth.EarthMatter` | **3B-T1: OK**; `enum Bendability { BENDABLE, METAL, NEVER }`; `static Bendability classify(boolean hasBlockEntity, boolean platinum, boolean unbendable, boolean metal, boolean bendable)`; `static boolean canBend(Bendability, boolean metalbender)` |
| A2 | `world.earth.EarthBlockTags` | **3B-T1: OK**; `TagKey<Block> BENDABLE, UNBENDABLE, METAL, PLATINUM`; `static EarthMatter.Bendability of(BlockGetter, BlockPos, BlockState)`; `static boolean canBend(BlockGetter, BlockPos, BlockState, boolean metalbender)`; the `bendable` tag file is `src/main/resources/data/avatarbending/tags/blocks/bendable.json` |
| A3 | `core.earth.EarthGround` | **3B-T1: OK** (`GroundKind` is `core.earth.GroundKind`); `record EarthGround(GroundKind kind, boolean barefoot, boolean underground, boolean stoneBiome, boolean spring, boolean enclosedInMetal, boolean enclosedInPlatinum, boolean metalbender, boolean palmContact)`. The 9th component `palmContact` is 3A cross-plan request 1, and the 8-argument constructor is kept (it defaults `palmContact` to false), so every 8-argument call in this plan compiles unchanged. Also `earthContact()`, `groundIsBendable()` |
| A4 | `core.earth.EarthChiConditions` | **3B-T1: OK** (also `accuracyMultiplier`, `maxChiBonus`); `static float regenMultiplier(EarthGround)`; `static float rangeMultiplier(EarthGround)`; `static boolean negated(EarthGround)` (metal enclosure; metalbenders exempt unless platinum) |
| A5 | `core.earth.SeismicFidelity` | **3B-T1: OK** (radii FULL/DEGRADED 8, FUZZY 16; NONE when negated or ground not bendable); `enum { FULL, DEGRADED, FUZZY, NONE }`; `static SeismicFidelity of(EarthGround)`; `int radius()`; `boolean entityDetail()`; `boolean heartbeat()`; FUZZY on sand (no entity detail, no heartbeat); DEGRADED with boots |
| A6 | `core.earth.JingMeter` | **3B-T1: OK** (`jing(ServerPlayer)` creates state on first use); `void tick(boolean still, boolean fleeing)`; `void interrupt()`; `float value()`; `boolean full()`; `boolean fleeing()`; `float releaseMultiplier()` (bonus when full, then resets); `float costMultiplier()` (2.0 while fleeing else 1.0); plus (3A request 4) `int fullTicks()`, `static boolean isStill(double dx, double dy, double dz, boolean onGround)`, `static boolean isFleeing(double moveX, double moveZ, double awayX, double awayZ)`, and `EarthPlayerTracker.tickPlayer(ServerPlayer)`. This plan reads only the original members |
| A7 | `world.earth.EarthEditJournal` | **3B-T1: OK**; `static EarthEditJournal get(ServerLevel)`; `long beginOperation(UUID owner, String abilityId)`, which sets the `reverting` expiry itself from `borrowedDurationTicks`, so `EarthEditSession` needs no expiry argument; the overload `beginOperation(UUID, String, long expiryTick)` (3A request 5) exists for callers with their own duration; `void record(long op, BlockPos pos, BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState)`; `void endOperation(long op)`; `int undo(ServerLevel, UUID owner, int count)`, which returns **blocks** restored (count = operations); `boolean atLiveCap(UUID owner)` |
| A8 | `world.earth.EarthConfig` | **3B-T1: OK** (`WorldEditMode` nested; the server config is loaded on the GameTest server, so `.set` works); `EarthConfig.worldEdits()` (safe accessor: PERMANENT before the config loads; production code uses it) and `EarthConfig.WORLD_EDITS` (tests `.set` it) is a `ForgeConfigSpec.EnumValue<EarthConfig.WorldEditMode>` with `enum WorldEditMode { PERMANENT, REVERTING, CONSTRUCTS_ONLY }` nested in `EarthConfig`; `EarthConfig.JOURNAL_CAP_PER_PLAYER` is a `ForgeConfigSpec.IntValue`; `static int capFor(String abilityPath, int dflt)` (path = id without namespace; returns `dflt` when unconfigured); values settable with `.set(v)` |
| A9 | `world.earth.EarthGroundSampler` | **3B-T1: OK** (reads `player.onGround()`: an unticked test player that never moved may sample as airborne; tests that need ground contact set `setOnGround(true)`); `static EarthGround sample(ServerPlayer)` — works on a player that is not ticked and not in the level's player list (reads blocks at the player's position) |
| A10 | `world.earth.EarthPlayerTracker` | **3B-T1: OK** (`ground` falls back to a fresh `EarthGroundSampler.sample` for an untracked player); `static JingMeter jing(ServerPlayer)` (creates on first use); `static EarthGround ground(ServerPlayer)` (cached, sampled each tick for earthbenders) |
| A11 | `world.earth.EarthCastBus` | **3B-T1: OK** (the JingMeter interrupt is seeded in `EarthCastBus`'s static initializer: no `EarthSetup` line needed); `static void addListener(BiConsumer<ServerPlayer,String>)`; `static void fire(ServerPlayer caster, String abilityId)`; 3A registers the JingMeter-interrupt listener itself |
| A12 | `world.earth.EarthPulses` / `EarthPulseKind` / `EarthPulseReceiver` | **3B-T1: OK** (receiver = the block or its block entity implementing `EarthPulseReceiver.onEarthPulse(level, pos, state, bender, kind)`); `static boolean deliver(ServerLevel, BlockPos, ServerPlayer, EarthPulseKind)`; `enum EarthPulseKind { STRIKE, RAISE, WAVE, WALL }` |

### From Plan 3C (world) and Plan 3D (equipment)

| # | Symbol | Expected signature |
|---|---|---|
| C1 | `registry.EarthBlocks` | **3B-T1: MISSING → stub created by 3B T1 (P-29); 3C extends it in place.** The stub holds only `public static final DeferredRegister<Block> BLOCKS`, already registered on the mod bus in `AvatarBending` (3C must not add a second register line). `EARTHBENT_GATE`/`CHUTE_LIFT_PAD` do NOT exist until 3C: the two GameTests that use them are deferred (Tasks 6 and 7, see there). Original: `public static final DeferredRegister<Block> BLOCKS` (registered on the mod bus by 3C); `RegistryObject<Block> EARTHBENT_GATE, CHUTE_LIFT_PAD`; 3B appends `QUICKSAND`, `THICK_MUD`, `EARTH_GLYPH` |
| C2 | `block.earth.EarthbentGateBlock.OPEN` | **3B-T1: MISSING — blocked on 3C** (Task 7's `earthWallOpensAnEarthbentGate` deferred; production code only calls 3A's `EarthPulses.deliver`, which compiles). `public static final BooleanProperty OPEN`; an earth pulse opens the whole connected gate (P-19) |
| C3 | `block.earth.ChuteLiftPadBlock.FACING` | **3B-T1: MISSING — blocked on 3C** (Task 6's `rockColumnAtAChutePadLaunchesTheCart` deferred). horizontal `DirectionProperty FACING`; a pulse launches a minecart standing on the rail directly above the pad toward `FACING` (non-zero horizontal velocity the same tick) |
| E1 | `registry.EarthEntities` | **3B-T1: MISSING → stub created by 3B T1 (P-29); 3D extends it in place.** `public static final DeferredRegister<EntityType<?>> ENTITIES`, already registered on the mod bus in `AvatarBending` (3D must not add a second line); 3B appends its construct types |
| E2 | `registry.EarthItems` | **3B-T1: MISSING → stub created by 3B T1 (P-29): only `DeferredRegister<Item> ITEMS` (registered on the mod bus); 3C/3D extend it. The four items below do not exist until 3D: Tasks 9 (`WAR_HAMMER`), 14 (`SI_WONG_SANDBENDER_HELMET`) and 18 (`METAL_CABLE_SPOOL`, `METEORITE_INGOT`) are blocked on 3D.** Original: `RegistryObject<Item> WAR_HAMMER, METAL_CABLE_SPOOL, METEORITE_INGOT, SI_WONG_SANDBENDER_HELMET` (the Si Wong sandbender head wrap and goggles; 3D Task 2) |
| E3 | `world.earth.EarthArmorEffects` | **3B-T1: MISSING → stub created by 3B T1 (P-29), returns false; 3D extends it in place.** `static boolean immuneToDustBlind(Player)` (3D Task 3; a mob is never immune) |
| E4 | `world.earth.SurveyorsChains` | **3B-T1: MISSING → created by 3B T1 (P-29) with 3D Task 5's exact code (`UNTIL_KEY` persistent-data deadline, `INHIBIT_TICKS = 100`, `remainingTicks`); 3D adds the chains entity/item.** `static boolean inhibited(ServerPlayer)`; `static void bind(ServerPlayer)` (binds for `INHIBIT_TICKS = 100`; 3D Task 5) |
| E5 | Earth sound events (3D) | **3B-T1: MISSING → stub created by 3B T1 (P-29) with 3D Task 1's exact API: `core.earth.EarthSoundNames` (verbatim from 3D, 93 names), `registry.EarthSounds` (`SOUNDS` registered on the mod bus, `get/cue/hero/all`, `play(Level, @Nullable Player, x, y, z, RegistryObject<SoundEvent>, SoundSource, float, float)`) and `core.earth.EarthSoundLayers` (stub: one vanilla stone/gravel layer per cue suffix, since no `sounds.json` primary exists yet). 3D extends all three in place (named handles, sounds.json, real layer table). Task 3's `EarthSoundCues` compiles unchanged.** registered `SoundEvent`s named `avatarbending:earth.<family>.<cue>` for cue in `windup`, `release`, `impact`, `loop` for all 14 families, and `avatarbending:earth.hero.<name>` for the P-16 hero cues (`earth_release`, `earthquake_thud`, `seismic_pulse`, `metal_groan_ping`, `earth_grind_loop`, `sand_hiss`, `badgermole_rumble`, `neutral_jing_gate`). 3B looks them up by name at runtime; a missing name logs one error and falls back to a vanilla stone sound. |

---

## Global Constraints

- **GameTest batches (3B-T1, from Plan 1D `d7494c9`; binding):** every `@GameTest` carries `batch = "<name>"`, ONE distinct batch name per test class (snake_case of the class name without `GameTests`, e.g. `EarthWorldEditGameTests` → `batch = "earth_world_edit"`). With ~130 tests in the default batch the framework's grid put far rows outside the entity-ticking range and tests failed at random ("flew 0.0"). Keep a class under ~40 tests; a new test class gets a new batch name. Every `@GameTest` in this plan's code already carries its batch; 3A's earth classes use `earth_command_pulse`, `earth_config`, `earth_ground`, `earth_journal`, `earth_matter`, `earth_tracker`.
- Minecraft 1.20.1, Forge 47.4.23, Java 17; mod id `avatarbending`; base package `com.avatarbending`. Never change versions.
- Worktree `C:\Users\alonl\avatar_wt\phase-3-earth`, branch `phase-3-earth`; absolute paths only; never touch another worktree.
- Memory lock, every Gradle command, run from the worktree root: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew <args> --console=plain`.
- Unit tests: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`.
- GameTests: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`.
- No GUI; in-game verification is GameTests plus one `runClient` log check (Task 17 and Task 20).
- Purity: classes under `core/`, `primitive/`, `ability/` (except ability implementations under `ability/earth/` and `EarthAbilities`) import no `net.minecraft.*` / `net.minecraftforge.*`; `ClientBoundaryTest` must pass.
- No ability class may have a static initializer that touches a Minecraft registry (`Blocks`, `Items`, `MobEffects`, `Attributes`, `ForgeMod`, `EarthEntities`...): `EarthRosterTest` loads every ability class in plain JUnit. Registry objects are read only inside methods.
- Every earth block write goes through `world.earth.EarthEditSession` (Task 2) — never `level.setBlock` in an ability, construct or block class, except the session's own veto rollback.
- `world_edits` default is `permanent` (P-11); `constructs_only` and the journal/ability caps degrade an ability to construct-only (no world write, the construct never resolves); `reverting` is handled by 3A's journal.
- Nothing ever drops an item: removal is `setBlock(AIR)` after `BreakEvent`, never `destroyBlock(pos, true)`; a destroyed construct is deleted.
- Netherite (platinum) is never bent by anyone; metal blocks are moved only by the Metalbending ability, only for players who learned the `avatarbending:metalbending` family.
- Seed block positions from a hit with `hit.getBlockPos().relative(hit.getDirection())`; pass the real hit face to every place event.
- Hold semantics (R-INPUT): the spec's "hold L" technique is the PRIMARY id cast with `charge >= EarthRules.HOLD_THRESHOLD` (0.35); MODIFIER ids are the spec's "R", SHIFT ids the spec's "shift".
- Particles are vanilla `ParticleTypes.BLOCK` / `FALLING_DUST` of the actual block via `ServerLevel.sendParticles` (P-14), at most 24 per call, never the VFX engine.
- Sounds are played by name through `world.earth.EarthSoundCues` (`earth.<family>.<cue>`, `earth.hero.<name>`), which hands every known name to 3D's `EarthSounds.play` so the cue's Tier 2 vanilla layers fire with it. CONTROLLER_RULES: sound layering is done in code; a `sounds.json` list is a random choice, never a layer. No sound file is generated in this plan.
- No body animation (P-3): each ability class javadoc quotes its spec animation reference for the 1C follow-up.
- GameTests use the template `earth/gametest_arena` (16 x 14 x 16, Task 2), `@GameTestHolder(AvatarBending.MODID)` + `@PrefixGameTestTemplate(false)`; every test method name starts with its class's prefix so lower-cased names stay globally unique.
- Mobs in tests that must not take unrelated damage are `EntityType.HUSK` (does not burn in daylight).
- Shared files get append-style hooks only, each ledgered: `ability/Abilities.java` (1 line), `server/AbilityCaster.java` (generic hook seam), `core/BenderCapability.java` (1 line), `network/Net.java` (1 registration), `assets/avatarbending/lang/en_us.json` (appends), `registry/EarthEntities.java` (3D's; appends), `registry/EarthBlocks.java` (3C's; appends), `data/avatarbending/tags/blocks/bendable.json` (3A's; appends), `data/minecraft/tags/damage_type/is_projectile.json` (new, vanilla namespace).
- Never commit `build/`, `.gradle/`, `run/`, `run-data/`, `.superpowers/`; add specific paths; trailer names the model that wrote the commit (CONTROLLER_RULES, 2026-10-02): `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` for routine tasks, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` for a task escalated to opus; if identity is missing use `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.
- Every test guarding key behaviour must be shown able to fail: the step names the break; the implementer breaks it, sees red, restores, and reports it.

---

## File Structure

All paths below are relative to `C:\Users\alonl\avatar_wt\phase-3-earth\`. `J` = `src/main/java/com/avatarbending`, `T` = `src/test/java/com/avatarbending`, `R` = `src/main/resources`.

| File | Responsibility | Task |
|---|---|---|
| `J/core/earth/RaisePlan.java` | pure: which offsets move where when a column is raised, material-conserving | 2 |
| `J/core/earth/EarthConversions.java` | pure: compression, etching, mire, stair-fold id tables | 2 |
| `J/world/earth/EarthStates.java` | id <-> BlockState lookups over `EarthConversions` | 2 |
| `J/world/earth/EarthEditSession.java` | the only earth block writer: take/place/convert/raise/move, caps, journal, veto rollback, degrade | 2 |
| `J/world/earth/EarthWorldEdit.java` | session factory, world_edits mode | 2 |
| `build_scripts/earth/generate_earth_gametest_arena.py` | writes the 16x14x16 empty GameTest template | 2 |
| `R/data/avatarbending/structures/earth/gametest_arena.nbt` | generated template | 2 |
| `J/gametest/earth/EarthTestSupport.java` | networked caster, earthbender state, cast via `AbilityCaster`, arena helpers | 2 |
| `J/gametest/earth/EarthWorldEditGameTests.java` | raise/cap/tags/veto/modes/no-drops/journal | 2 |
| `J/world/earth/EarthDamage.java` | `earth_bending` / `earth_bending_projectile` damage sources | 3 |
| `R/data/avatarbending/damage_type/earth_bending*.json`, `R/data/minecraft/tags/damage_type/is_projectile.json` | damage types | 3 |
| `J/world/earth/EarthParticles.java` | P-14 block-crumb / dust helpers | 3 |
| `J/world/earth/EarthSoundCues.java` | sound lookup by name with logged fallback | 3 |
| `J/world/earth/EarthScheduler.java` | bounded delayed server tasks (racing ruts, fissures, ripples) | 3 |
| `J/world/earth/EarthTargets.java` | earth-specific aiming helpers over `Targeting` | 3 |
| `J/entity/earth/EarthBlockConstruct.java` | the block construct: rise/fly/fall/shield/attached/bomb/platform, resolves on landing | 3 |
| `J/client/earth/EarthRenderers.java`, `EarthBlockConstructRenderer.java` | renderer registration; block-model renderer (P-15) | 3 |
| `J/gametest/earth/EarthConstructGameTests.java` | landing, damage type, phantom, deletion, expiry, scheduler | 3 |
| `J/core/earth/EarthRules.java` | pure: hold threshold, release clamp, sizes and lengths | 4 |
| `J/world/earth/EarthCastContext.java` | per-cast release multiplier and ground | 4 |
| `J/world/earth/EarthBindings.java` | cuffs/sinking/shackles/glove grab, anchoring, attack cancel | 4 |
| `J/ability/earth/EarthAbility.java` | base class: id/family/variant/tier/cost/cooldown | 4 |
| `J/ability/earth/EarthAbilities.java` | registers all earth abilities (roots first) | 4 |
| `J/ability/earth/EarthFists.java`, `EarthFistsEarthSmash.java` | #1 | 4 |
| `J/server/CastHook.java` | generic cast hook seam (engine, element-agnostic) | 5 |
| `J/world/earth/EarthCastHook.java`, `EarthSetup.java`; `EarthChiSampler.java` (3A's; +1 overload) | earth passives at cast time; regen multiplier; common-setup install | 5 |
| `J/ability/earth/RockColumn.java`, `RockColumnGroundShift.java` | #2 | 6 |
| `J/core/earth/ShelterShape.java`, `J/ability/earth/EarthWall*.java` | #3 | 7 |
| `J/core/earth/PebbleFont.java`, `J/block/earth/EarthGlyphBlock.java`, `J/world/earth/EarthGlyphs.java`, `J/ability/earth/EarthGauntlet*.java` | #4 | 8 |
| `J/ability/earth/EarthquakeStomp*.java` | #5 | 9 |
| `J/ability/earth/SlabShackles*.java` | #6 | 10 |
| `J/block/earth/QuicksandBlock.java`, `J/ability/earth/Mire*.java` | #7 | 11 |
| `J/entity/earth/EarthWaveConstruct.java`, `J/world/earth/EarthWaveEvents.java`, `J/ability/earth/EarthWave*.java`, `J/client/earth/EarthWaveRenderer.java` | #8 | 12 |
| `J/core/earth/EarthStatus.java`, `TimedFlags.java`, `J/world/earth/EarthStatuses.java`, `StatusBehaviour.java`, `EarthStatusTicker.java`, `EarthGravity.java`, `J/ability/earth/RockGloves*.java` | statuses + #9 | 13 |
| `J/entity/earth/DustCloudConstruct.java`, `J/ability/earth/DustCloud*.java` | #10 | 14 |
| `J/entity/earth/SandSpoutConstruct.java`, `J/ability/earth/SandSpout*.java`, `J/client/earth/SandSpoutRenderer.java` | #11 | 15 |
| `J/core/earth/SeismicMarker.java`, `HeartRead.java`, `J/network/earth/SSeismicSensePacket.java`, `J/world/earth/SeismicScanner.java`, `J/world/earth/SeismicSense.java`, `J/client/earth/ClientSeismicState.java`, `ClientSeismicHandler.java`, `J/ability/earth/SeismicSense*.java` | #12 server side | 16 |
| `J/core/earth/SeismicDucking.java`, `J/client/earth/SeismicOverlayRenderer.java`, `SeismicSoundDucker.java` | #12 client overlay + ducking | 17 |
| `J/ability/earth/Metalbending*.java` | #13 | 18 |
| `J/world/earth/EarthArmorEvents.java`, `J/ability/earth/EarthArmor*.java` | #15 | 19 |
| `T/ability/earth/EarthRosterTest.java`, `T/ability/earth/EarthLangTest.java` | roster, ids, lang completeness | 20 |

Ability id table (FIXED here; family roots are interfaces.md's):

| # | Family (root, PRIMARY: spec "L"; hold = charge >= 0.35) | MODIFIER (spec "R") | SHIFT (spec "shift") | Tier |
|---|---|---|---|---|
| 1 | `avatarbending:earth_fists` (levitate+punch / hold: earth compression) | `avatarbending:earth_fists_earth_smash` | — | NOVICE |
| 2 | `avatarbending:rock_column` (column / hold: rut stream) | `avatarbending:rock_column_ground_shift` | — | NOVICE |
| 3 | `avatarbending:earth_wall` (wall / hold: taller, wider) | `avatarbending:earth_wall_rock_shield` | `avatarbending:earth_wall_earth_shelter` | NOVICE |
| 4 | `avatarbending:earth_gauntlet` (gauntlet / hold: both) | `avatarbending:earth_gauntlet_earth_etching` | `avatarbending:earth_gauntlet_earth_writing` | NOVICE |
| 5 | `avatarbending:earthquake_stomp` (stomp / hold: fissure; war hammer = reach) | `avatarbending:earthquake_stomp_earth_bomb` | — | NOVICE |
| 6 | `avatarbending:slab_shackles` (rock cuffs / hold: earth sinking) | `avatarbending:slab_shackles_slab_shackles` | — | ADEPT |
| 7 | `avatarbending:mire` (quicksand + soft landing / hold: larger patch) | `avatarbending:mire_thick_mud` | `avatarbending:mire_mudbending` | ADEPT |
| 8 | `avatarbending:earth_wave` (ride the wave; hold: longer) | `avatarbending:earth_wave_outward_surge` | `avatarbending:earth_wave_earth_elevator` (+ stair folding) | ADEPT |
| 9 | `avatarbending:rock_gloves` (detachable stone hands) | `avatarbending:rock_gloves_rock_shoes` | `avatarbending:rock_gloves_magnetization` | ADEPT |
| 10 | `avatarbending:dust_cloud` (dust cloud) | `avatarbending:dust_cloud_summon_the_storm` | `avatarbending:dust_cloud_dust_stepping` | ADEPT |
| 11 | `avatarbending:sand_spout` (spout / hold: ridden spout) | `avatarbending:sand_spout_compaction` | — | ADEPT |
| 12 | `avatarbending:seismic_sense` (toggle overlay) | `avatarbending:seismic_sense_truth_seeing` | `avatarbending:seismic_sense_cavity_probe` | MASTER |
| 13 | `avatarbending:metalbending` (levitate & hurl / cable grapple / hold: ironshard cloud) | `avatarbending:metalbending_creeping_metal` | `avatarbending:metalbending_metal_armor` (+ line skating) | MASTER |
| 15 | `avatarbending:earth_armor` (earth armor) | `avatarbending:earth_armor_earth_tunneling` | `avatarbending:earth_armor_meteor_fall` | MASTER |

37 registrations: 14 roots + 14 MODIFIER + 9 SHIFT. No lava id (P-2).

---
### Task 1: Merge reconciliation

Verify every row of "Engine assumptions (verify at merge)" against the merged tree, fix this plan where the real code differs, and record a green baseline. No production code is written in this task.

**Files:**
- Modify (only if a row differs): `docs/superpowers/plans/2026-09-18-phase-3-earth-b-abilities.md`
- Ledger (not committed): `.superpowers/sdd/phase-3/progress.md`

**Interfaces:**
- Consumes: every row D1-D13, A1-A12, C1-C3, E1-E5 above.
- Produces: a ledger line per row (`3B-T1 <row>: OK` or `3B-T1 <row>: DIFFERS — <real signature> — plan amended in Tasks <n..>`), and the baseline unit/GameTest counts.

- [ ] **Step 1: Confirm the preconditions are merged**

Run (from `C:\Users\alonl\avatar_wt\phase-3-earth`):

```bash
git log --oneline -40
git log --oneline 5727180..master
ls src/main/java/com/avatarbending/server/AbilityCaster.java src/main/java/com/avatarbending/entity/BendingConstruct.java src/main/java/com/avatarbending/primitive/BlockEditBudget.java src/main/java/com/avatarbending/world/earth/EarthEditJournal.java src/main/java/com/avatarbending/registry/EarthBlocks.java src/main/java/com/avatarbending/registry/EarthEntities.java src/main/java/com/avatarbending/registry/EarthItems.java
```

Expected: the log shows the merge of `phase-1d-fire-abilities` (foundation milestone) and the 3A, 3C, 3D commits; every listed file exists. If `master` has commits not in this branch, run `git merge master`, resolve conflicts, re-run Step 2 and ledger it (CONTROLLER_RULES "Master moves while you work"). If any listed file is missing, STOP and report "3B precondition not met: <file>" to the controller — nothing below compiles without it.

- [ ] **Step 2: Record the green baseline**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL; note the completed-test count as `baseline-unit`.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: `All <n> required tests passed :)`; note `<n>` as `baseline-gametests`.

- [ ] **Step 3: Check the 1D rows (D1-D13)**

```bash
grep -n "public" src/main/java/com/avatarbending/primitive/BlockEditBudget.java
grep -n "private static boolean place\|private static boolean breakBlock\|onBlockPlace\|restore(true, false)\|BreakEvent" src/main/java/com/avatarbending/primitive/FireWorldEdit.java
grep -n "public static\|public record" src/main/java/com/avatarbending/primitive/Targeting.java
grep -n "class BendingConstruct\|protected BendingConstruct\|public static <T\|configure(\|owner()\|protected int life\|constructTick\|onExpire\|hitOnce\|moveByDelta\|defineSynchedData\|SaveData\|isPickable\|isPushable\|final" src/main/java/com/avatarbending/entity/BendingConstruct.java
grep -n "public static boolean tryCast\|family()\|spend(\|cooldowns().set\|execute(\|sync(" src/main/java/com/avatarbending/server/AbilityCaster.java
grep -rn "enum AbilityVariant" src/main/java/com/avatarbending/ability/
grep -n "default String family\|default AbilityVariant variant" src/main/java/com/avatarbending/ability/Ability.java
grep -n "public .*(" src/main/java/com/avatarbending/ability/AbilityRegistry.java
grep -n "REGISTRY.register\|register(REGISTRY)" src/main/java/com/avatarbending/ability/Abilities.java
grep -n "chi().tick" src/main/java/com/avatarbending/core/BenderCapability.java
cat src/main/resources/data/avatarbending/damage_type/fire_bending.json src/main/resources/data/minecraft/tags/damage_type/is_fire.json
ls src/main/resources/data/minecraft/tags/damage_type/
```

Decision rules (apply, then ledger):
- D4 `owner()` is `final` or `private`: in Task 3's `EarthBlockConstruct` rename the override to `public @Nullable ServerPlayer ownerPlayer()` (same body, no `@Override`) and replace every `owner()` call made by earth constructs in Tasks 3-19 with `ownerPlayer()`. `hitOnce` then may not exclude a detached test owner, so in `tickFlight` start the swept box 0.6 blocks ahead of the construct (`getBoundingBox().move(velocity.normalize().scale(0.6))`). Ledger the change.
- D4 `hitOnce` has a different parameter order or takes a `Function<LivingEntity, DamageSource>`: rewrite the two call sites (Task 3 `EarthBlockConstruct.tickFlight`, Task 12 `EarthWaveConstruct.constructTick`) to the real signature.
- D4 `spawn` does not exist: build with `type.create(level)`, `configure(owner, life)`, `setPos`, `level.addFreshEntity` inside `EarthBlockConstruct.create`, `EarthWaveConstruct.launch`, `SandSpoutConstruct.launch`, `DustCloudConstruct.launch`.
- D5 `tryCast` has another name/signature: replace the call in `EarthTestSupport.cast` (Task 2) and the hook insertion points in Task 5 Step 4.
- D6/D7 different enum/method names: replace `AbilityVariant`, `family()`, `variant()` in `EarthAbility` (Task 4) and `EarthRosterTest` (Task 20).
- D9 `Abilities.bootstrap` shape differs: Task 4 Step 8 still adds exactly one line `com.avatarbending.ability.earth.EarthAbilities.register(REGISTRY);` after the last existing registration.
- D10 regen line differs (e.g. 1D Task 4's FIRE branch landed): Task 5 Step 6 replaces only the non-FIRE regen call; the FIRE branch is untouched.
- D11 `is_projectile.json` already exists under `data/minecraft/tags/damage_type/`: Task 3 Step 6 appends `"avatarbending:earth_bending_projectile"` to its `values` instead of creating the file.

- [ ] **Step 4: Check the 3A rows (A1-A12)**

```bash
grep -n "enum Bendability\|static .* classify\|static boolean canBend" src/main/java/com/avatarbending/core/earth/EarthMatter.java
grep -n "TagKey\|static .* of(\|static boolean canBend" src/main/java/com/avatarbending/world/earth/EarthBlockTags.java
grep -n "record EarthGround" src/main/java/com/avatarbending/core/earth/EarthGround.java
grep -n "static\|public" src/main/java/com/avatarbending/core/earth/EarthChiConditions.java src/main/java/com/avatarbending/core/earth/SeismicFidelity.java
grep -n "public" src/main/java/com/avatarbending/core/earth/JingMeter.java
grep -n "public" src/main/java/com/avatarbending/world/earth/EarthEditJournal.java
grep -n "WORLD_EDITS\|WorldEditMode\|JOURNAL_CAP_PER_PLAYER\|capFor" src/main/java/com/avatarbending/world/earth/EarthConfig.java
grep -rn "enum WorldEditMode" src/main/java/com/avatarbending/
grep -n "public static" src/main/java/com/avatarbending/world/earth/EarthGroundSampler.java src/main/java/com/avatarbending/world/earth/EarthPlayerTracker.java src/main/java/com/avatarbending/world/earth/EarthCastBus.java src/main/java/com/avatarbending/world/earth/EarthPulses.java
grep -n "STRIKE\|RAISE\|WAVE\|WALL" src/main/java/com/avatarbending/world/earth/EarthPulseKind.java
grep -rn "addListener" src/main/java/com/avatarbending/world/earth/
ls src/main/resources/data/avatarbending/tags/blocks/
```

Decision rules:
- A8 `WorldEditMode` is a top-level enum: replace `EarthConfig.WorldEditMode` with its real qualified name in Tasks 2, 3, 4 and 6 (imports and the GameTests that set the mode).
- A8 `WORLD_EDITS` is not settable with `.set(...)`: add to Task 2's `EarthWorldEdit` a `private static EarthConfig.WorldEditMode testOverride` with `public static void overrideModeForTest(@Nullable EarthConfig.WorldEditMode)`, read first by `mode()`; switch the mode-setting GameTests to it; ledger it as a declared test seam.
- A9 `sample` needs a ticked player: keep the call in `EarthCastHook` (Task 5) and prime the sampler in `EarthTestSupport.caster` through 3A's public API; ledger what was used.
- A10 `jing` returns null for an untracked player: `EarthCastHook` treats null as cost 1.0 / release 1.0; `EarthTestSupport.earthbender` registers the player through 3A's public API; ledger it.
- A11 3A does not already interrupt the JingMeter on `EarthCastBus.fire` (no `addListener` call found in `world/earth`): add in `EarthSetup` (Task 5 Step 5) the line `EarthCastBus.addListener((p, id) -> EarthPlayerTracker.jing(p).interrupt());`.
- A12 `deliver` has another parameter order: fix the call sites in Tasks 3, 6, 7, 12.
- The bendable tag file path differs from `data/avatarbending/tags/blocks/bendable.json`: use the real path in Tasks 8 and 11.

- [ ] **Step 5: Check the 3C and 3D rows (C1-C3, E1-E5)**

```bash
grep -n "DeferredRegister\|EARTHBENT_GATE\|CHUTE_LIFT_PAD" src/main/java/com/avatarbending/registry/EarthBlocks.java
grep -n "OPEN\|FACING\|onEarthPulse" src/main/java/com/avatarbending/block/earth/EarthbentGateBlock.java src/main/java/com/avatarbending/block/earth/ChuteLiftPadBlock.java
grep -n "DeferredRegister" src/main/java/com/avatarbending/registry/EarthEntities.java
grep -n "WAR_HAMMER\|METAL_CABLE_SPOOL\|METEORITE_INGOT\|SI_WONG" src/main/java/com/avatarbending/registry/EarthItems.java
grep -rn "immuneToDustBlind\|boolean inhibited\|void inhibit" src/main/java/com/avatarbending/
grep -o '"earth\.[a-z_]*\.[a-z_]*"' src/main/resources/assets/avatarbending/sounds.json | sort
```

Decision rules:
- E2 the Si Wong helmet item has another name: replace `EarthItems.SI_WONG_SANDBENDER_HELMET` in Task 14's GameTest.
- E3/E4 live in another package: fix the imports in Tasks 5 and 14.
- E4 has no `inhibit(LivingEntity, int)`: Task 5's `earthHookSurveyorsChainsRefuse` applies inhibition through the public entry point 3D exposes; if none exists, mark only that GameTest `@GameTest(template = ..., required = false)`, ledger a cross-plan follow-up, and keep the production refusal code.
- E5 cue names differ: keep `EarthSoundCues.play(level, pos, family, cue, ...)`; fill the `CUE_ALIASES` map in `EarthSoundCues` (Task 3) from this plan's cue names (`windup`, `release`, `impact`, `loop`) to 3D's; ledger it.
- C3 the pad does not set the cart's velocity the same tick: Task 6's chute test asserts at `runAtTickTime(10)` that the cart moved from its start position instead of reading velocity.

- [ ] **Step 6: Commit the plan amendments (only if Steps 3-5 changed this file)**

```bash
git add docs/superpowers/plans/2026-09-18-phase-3-earth-b-abilities.md
git commit -m "docs(plan-3b): reconcile engine assumptions with the merged 1D/3A/3C/3D code

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

Expected: one commit, or nothing to commit when every row was OK (say so in the report).

---

### Task 2: `EarthWorldEdit` — the one earth block writer

Earth spec 2.1-2.4 and master spec 5.4: every earth world change goes through one server-side service that posts Forge's place/break events with the bender as actor, respects tags, caps and the journal, restores on veto, never touches a block entity and never drops an item, and degrades to construct-only when a cap or `constructs_only` is hit. This task builds it on 1D's corrected routine (R-FWE) and 3A's journal/config/tags, plus the GameTest arena and harness every later task uses.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/RaisePlan.java`
- Create: `src/main/java/com/avatarbending/core/earth/EarthConversions.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthStates.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthEditSession.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthWorldEdit.java`
- Create: `build_scripts/earth/generate_earth_gametest_arena.py`
- Create (generated): `src/main/resources/data/avatarbending/structures/earth/gametest_arena.nbt`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthTestSupport.java`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthWorldEditGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/RaisePlanTest.java`
- Test: `src/test/java/com/avatarbending/core/earth/EarthConversionsTest.java`

**Interfaces:**
- Consumes: D1 `BlockEditBudget`; D2 routine; D5 `AbilityCaster.tryCast`; D12 harness pattern; A1 `EarthMatter.Bendability`; A2 `EarthBlockTags.canBend/of`; A7 `EarthEditJournal.get/beginOperation/record/endOperation/undo/atLiveCap`; A8 `EarthConfig.WORLD_EDITS`, `JOURNAL_CAP_PER_PLAYER`, `capFor`.
- Produces:
  - `RaisePlan.plan(int segmentLength, int freeCells, int height) -> RaisePlan.Plan(List<Move> moves, List<Integer> vacated)`; `record Move(int from, int to)`; `Plan.height()`.
  - `EarthConversions.compress/etch/foldStair(String id) -> Optional<String>`, `isEtched(String)`, `mireable(String)`, `QUICKSAND_ID`, `THICK_MUD_ID`, `GLYPH_ID`.
  - `EarthStates.id(BlockState)`, `byId(String) -> Optional<BlockState>`, `compressed(BlockState)`, `etched(BlockState) -> Optional<BlockState>`, `isEtched(BlockState)`, `mireable(BlockState)`, `folded(BlockState) -> Optional<BlockState>`.
  - `EarthEditSession` (AutoCloseable): `enum Outcome { EDITED, DEGRADED, VETOED, REFUSED }`; `record Take(Outcome outcome, BlockState state)` with `construct()` and `phantom()`; `level()`, `actor()`, `writesAllowed()`, `degraded()`, `remaining()`, `canBend(BlockPos)`, `isMetal(BlockPos)`, `isPlaceable(BlockPos)`, `take(BlockPos, Direction)`, `remove(BlockPos, Direction)`, `place(BlockPos, BlockState, Direction)`, `convert(BlockPos, BlockState, Direction)`, `raise(BlockPos surface, Direction dir, int height) -> int`, `lastOutcome()`, `move(BlockPos from, BlockPos to, Direction face)`, `close()`.
  - `EarthWorldEdit.begin(ServerLevel, ServerPlayer, String abilityId, int defaultCap)`, `beginMetal(...)`, `mode()`, `METALBENDING_ID`.
  - `EarthTestSupport` (GameTest harness): `ARENA`, `ground`, `caster`, `earthbender`, `learnRaw`, `state`, `cast`, `arena`, `itemEntities`, `entities`, `at`, `count`, `withListener`, `withWorldEdits`, `attackBy`.

- [ ] **Step 1: Write the failing pure tests**

`src/test/java/com/avatarbending/core/earth/RaisePlanTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RaisePlanTest {

    @Test
    void heightIsClampedToOneLessThanTheSegmentSoTheColumnNeverFloats() {
        RaisePlan.Plan p = RaisePlan.plan(3, 10, 5);
        assertEquals(2, p.height());
    }

    @Test
    void heightIsClampedByTheFreeCells() {
        RaisePlan.Plan p = RaisePlan.plan(10, 1, 5);
        assertEquals(1, p.height());
    }

    @Test
    void aLoneSurfaceBlockCannotBeRaised() {
        assertTrue(RaisePlan.plan(1, 10, 3).moves().isEmpty());
        assertTrue(RaisePlan.plan(0, 10, 3).moves().isEmpty());
        assertTrue(RaisePlan.plan(5, 0, 3).moves().isEmpty());
        assertTrue(RaisePlan.plan(5, 5, 0).moves().isEmpty());
    }

    @Test
    void segmentOfFourRaisedByTwoMovesFrontFirstAndVacatesTheDeepestTwo() {
        RaisePlan.Plan p = RaisePlan.plan(4, 10, 2);
        assertEquals(List.of(new RaisePlan.Move(0, 2), new RaisePlan.Move(-1, 1),
                new RaisePlan.Move(-2, 0), new RaisePlan.Move(-3, -1)), p.moves());
        assertEquals(List.of(-3, -2), p.vacated());
    }

    @Test
    void materialIsConservedVacatedCountEqualsHeight() {
        for (int seg = 2; seg <= 12; seg++) {
            for (int h = 1; h <= 6; h++) {
                RaisePlan.Plan p = RaisePlan.plan(seg, 20, h);
                assertEquals(p.height(), p.vacated().size(), "seg=" + seg + " h=" + h);
            }
        }
    }

    @Test
    void noMoveOverwritesABlockThatHasNotMovedYet() {
        for (int seg = 2; seg <= 12; seg++) {
            for (int h = 1; h <= 6; h++) {
                RaisePlan.Plan p = RaisePlan.plan(seg, 20, h);
                int len = p.moves().size();
                Set<Integer> unmoved = new HashSet<>();
                for (int o = -(len - 1); o <= 0; o++) unmoved.add(o);
                for (RaisePlan.Move m : p.moves()) {
                    assertFalse(unmoved.contains(m.to()) && m.to() != m.from(),
                            "move " + m + " would overwrite an unmoved block (seg=" + seg + ", h=" + h + ")");
                    unmoved.remove(m.from());
                }
            }
        }
    }

    @Test
    void theRaisedColumnIsContinuousFromTheSurfaceUp() {
        RaisePlan.Plan p = RaisePlan.plan(8, 20, 3);
        Set<Integer> occupied = new HashSet<>();
        for (RaisePlan.Move m : p.moves()) occupied.add(m.to());
        for (int o = 0; o <= p.height(); o++) {
            assertTrue(occupied.contains(o), "offset " + o + " must be solid after the raise");
        }
    }
}
```

`src/test/java/com/avatarbending/core/earth/EarthConversionsTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class EarthConversionsTest {

    @Test
    void earthCompressionFollowsMasterSpec54() {
        assertEquals(Optional.of("minecraft:stone"), EarthConversions.compress("minecraft:gravel"));
        assertEquals(Optional.of("minecraft:deepslate"), EarthConversions.compress("minecraft:stone"));
        assertEquals(Optional.of("minecraft:stone"), EarthConversions.compress("minecraft:cobblestone"));
        assertEquals(Optional.of("minecraft:sandstone"), EarthConversions.compress("minecraft:sand"));
        assertEquals(Optional.of("minecraft:red_sandstone"), EarthConversions.compress("minecraft:red_sand"));
    }

    @Test
    void deepslateIsAlreadyAsDenseAsItGets() {
        assertEquals(Optional.empty(), EarthConversions.compress("minecraft:deepslate"));
    }

    @Test
    void etchingCarvesStoneFamiliesIntoTheirChiselledOrPolishedForm() {
        assertEquals(Optional.of("minecraft:chiseled_stone_bricks"), EarthConversions.etch("minecraft:stone"));
        assertEquals(Optional.of("minecraft:chiseled_deepslate"), EarthConversions.etch("minecraft:deepslate"));
        assertEquals(Optional.of("minecraft:polished_andesite"), EarthConversions.etch("minecraft:andesite"));
        assertEquals(Optional.of("minecraft:chiseled_sandstone"), EarthConversions.etch("minecraft:sandstone"));
        assertEquals(Optional.empty(), EarthConversions.etch("minecraft:dirt"));
    }

    @Test
    void anEtchedBlockIsRecognisedSoASecondEtchArmsTheGlyph() {
        assertTrue(EarthConversions.isEtched("minecraft:chiseled_stone_bricks"));
        assertTrue(EarthConversions.isEtched("minecraft:polished_granite"));
        assertFalse(EarthConversions.isEtched("minecraft:stone"));
    }

    @Test
    void mireTakesSoilAndSandButNotStone() {
        assertTrue(EarthConversions.mireable("minecraft:sand"));
        assertTrue(EarthConversions.mireable("minecraft:dirt"));
        assertTrue(EarthConversions.mireable("minecraft:grass_block"));
        assertFalse(EarthConversions.mireable("minecraft:stone"));
        assertFalse(EarthConversions.mireable(EarthConversions.QUICKSAND_ID));
    }

    @Test
    void stairsFoldIntoTheirMaterialsSlab() {
        assertEquals(Optional.of("minecraft:stone_brick_slab"), EarthConversions.foldStair("minecraft:stone_brick_stairs"));
        assertEquals(Optional.of("minecraft:cobblestone_slab"), EarthConversions.foldStair("minecraft:cobblestone_stairs"));
        assertEquals(Optional.empty(), EarthConversions.foldStair("minecraft:stone_slab"));
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*RaisePlanTest*" --tests "*EarthConversionsTest*" --console=plain`
Expected: FAIL — compilation error, cannot find symbol `RaisePlan` / `EarthConversions`.

- [ ] **Step 3: Implement `RaisePlan` and `EarthConversions`**

`src/main/java/com/avatarbending/core/earth/RaisePlan.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure planner for earthbending's "raise": a segment of real blocks is pushed out of the ground
 * (or out of a wall) along a direction, conserving material — master spec 5.4 "raises, lowers,
 * throws and removes every block in the bendable tag ... builds walls and pillars that stay".
 *
 * <p>Offsets are measured along the raise direction from the surface block (0), negative going
 * deeper. The top {@code len} blocks of the segment each move {@code h} cells outward, processed
 * surface-first so no move ever overwrites a block that has not moved yet; the deepest {@code h}
 * cells are vacated (a hidden void underground). The height is clamped to one less than the
 * segment so the raised column always stays continuous with the ground it came out of, and the
 * segment to at most {@code 2h} so the void sits well below the surface.
 */
public final class RaisePlan {

    /** One block moving from offset {@code from} to offset {@code to}. */
    public record Move(int from, int to) {}

    /** The ordered moves, then the offsets to clear afterwards. */
    public record Plan(List<Move> moves, List<Integer> vacated) {
        public int height() {
            return moves.isEmpty() ? 0 : moves.get(0).to() - moves.get(0).from();
        }
    }

    public static final Plan EMPTY = new Plan(List.of(), List.of());

    private RaisePlan() {}

    /**
     * @param segmentLength consecutive bendable blocks from the surface going against the direction
     * @param freeCells     consecutive placeable cells beyond the surface along the direction
     * @param height        requested height
     */
    public static Plan plan(int segmentLength, int freeCells, int height) {
        int h = Math.min(Math.max(0, height), Math.max(0, freeCells));
        h = Math.min(h, Math.max(0, segmentLength - 1));
        if (h <= 0) return EMPTY;
        int len = Math.min(segmentLength, 2 * h);
        List<Move> moves = new ArrayList<>(len);
        for (int i = 0; i < len; i++) moves.add(new Move(-i, -i + h));
        int lowestNew = h - len + 1;
        List<Integer> vacated = new ArrayList<>(h);
        for (int o = -(len - 1); o <= 0; o++) {
            if (o < lowestNew) vacated.add(o);
        }
        return new Plan(List.copyOf(moves), List.copyOf(vacated));
    }
}
```

`src/main/java/com/avatarbending/core/earth/EarthConversions.java`:

```java
package com.avatarbending.core.earth;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Pure block-id tables for the earth techniques that change what a block IS rather than where
 * it is. Ids are plain strings so this stays free of Minecraft types; {@code world.earth.EarthStates}
 * turns them into block states.
 *
 * <ul>
 *   <li><b>Earth compression</b> (earth spec #1, master spec 5.4 "converts gravel to stone and
 *       stone to deepslate"; canon: Haru, Tyro compressing coal). Cobblestone re-knits to stone;
 *       sand compacts to sandstone (Sand Spout's canon "compaction").</li>
 *   <li><b>Earth etching</b> (earth spec #4: engrave a mark without touching the ground) — a
 *       stone-family block becomes its chiselled or polished form; a second etch arms a glyph.</li>
 *   <li><b>Mire</b> (earth spec #7: quicksand, thick mud) — soil and sand only.</li>
 *   <li><b>Stair folding</b> (earth spec #8) — a stair folds flat into its material's slab.</li>
 * </ul>
 */
public final class EarthConversions {
    public static final String QUICKSAND_ID = "avatarbending:quicksand";
    public static final String THICK_MUD_ID = "avatarbending:thick_mud";
    public static final String GLYPH_ID = "avatarbending:earth_glyph";

    private static final Map<String, String> COMPRESS = Map.of(
            "minecraft:gravel", "minecraft:stone",
            "minecraft:cobblestone", "minecraft:stone",
            "minecraft:stone", "minecraft:deepslate",
            "minecraft:cobbled_deepslate", "minecraft:deepslate",
            "minecraft:sand", "minecraft:sandstone",
            "minecraft:red_sand", "minecraft:red_sandstone",
            "minecraft:mud", "minecraft:packed_mud");

    private static final Map<String, String> ETCH = Map.ofEntries(
            Map.entry("minecraft:stone", "minecraft:chiseled_stone_bricks"),
            Map.entry("minecraft:stone_bricks", "minecraft:chiseled_stone_bricks"),
            Map.entry("minecraft:cobblestone", "minecraft:chiseled_stone_bricks"),
            Map.entry("minecraft:deepslate", "minecraft:chiseled_deepslate"),
            Map.entry("minecraft:cobbled_deepslate", "minecraft:chiseled_deepslate"),
            Map.entry("minecraft:polished_deepslate", "minecraft:chiseled_deepslate"),
            Map.entry("minecraft:sandstone", "minecraft:chiseled_sandstone"),
            Map.entry("minecraft:red_sandstone", "minecraft:chiseled_red_sandstone"),
            Map.entry("minecraft:andesite", "minecraft:polished_andesite"),
            Map.entry("minecraft:granite", "minecraft:polished_granite"),
            Map.entry("minecraft:diorite", "minecraft:polished_diorite"),
            Map.entry("minecraft:tuff", "minecraft:chiseled_stone_bricks"));

    private static final Set<String> ETCHED = Set.copyOf(ETCH.values());

    private static final Set<String> MIREABLE = Set.of(
            "minecraft:sand", "minecraft:red_sand", "minecraft:dirt", "minecraft:coarse_dirt",
            "minecraft:grass_block", "minecraft:rooted_dirt", "minecraft:podzol", "minecraft:mycelium",
            "minecraft:mud", "minecraft:gravel", "minecraft:clay");

    private EarthConversions() {}

    public static Optional<String> compress(String id) {
        return Optional.ofNullable(COMPRESS.get(id));
    }

    public static Optional<String> etch(String id) {
        return Optional.ofNullable(ETCH.get(id));
    }

    public static boolean isEtched(String id) {
        return ETCHED.contains(id);
    }

    public static boolean mireable(String id) {
        return MIREABLE.contains(id);
    }

    public static Optional<String> foldStair(String id) {
        if (id == null || !id.endsWith("_stairs")) return Optional.empty();
        return Optional.of(id.substring(0, id.length() - "_stairs".length()) + "_slab");
    }
}
```

- [ ] **Step 4: Run the pure tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*RaisePlanTest*" --tests "*EarthConversionsTest*" --console=plain`
Expected: PASS, 13 tests (7 + 6).

Prove `noMoveOverwritesABlockThatHasNotMovedYet` can fail: temporarily change the move loop to `for (int i = len - 1; i >= 0; i--)` (deepest first); expected FAIL (the deepest move's target is still occupied by an unmoved block). Restore. Prove `materialIsConservedVacatedCountEqualsHeight` can fail: temporarily change `if (o < lowestNew)` to `if (o <= lowestNew)`; expected FAIL. Restore.

- [ ] **Step 5: Commit the pure layer**

```bash
git add src/main/java/com/avatarbending/core/earth/RaisePlan.java src/main/java/com/avatarbending/core/earth/EarthConversions.java src/test/java/com/avatarbending/core/earth/RaisePlanTest.java src/test/java/com/avatarbending/core/earth/EarthConversionsTest.java
git commit -m "feat(earth): add pure raise planner and earth conversion tables

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

- [ ] **Step 6: Implement `EarthStates`**

`src/main/java/com/avatarbending/world/earth/EarthStates.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthConversions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** Bridges {@link EarthConversions}' pure id tables to real block states. */
public final class EarthStates {
    private EarthStates() {}

    public static String id(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    /** The default state of the block with this id, or empty when no such block is registered. */
    public static Optional<BlockState> byId(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return Optional.empty();
        Block block = BuiltInRegistries.BLOCK.get(rl);
        if (block == Blocks.AIR && !"minecraft:air".equals(rl.toString())) return Optional.empty();
        return Optional.of(block.defaultBlockState());
    }

    /** Earth compression: the denser form, or the same state when there is none. */
    public static BlockState compressed(BlockState state) {
        return EarthConversions.compress(id(state)).flatMap(EarthStates::byId).orElse(state);
    }

    public static Optional<BlockState> etched(BlockState state) {
        return EarthConversions.etch(id(state)).flatMap(EarthStates::byId);
    }

    public static boolean isEtched(BlockState state) {
        return EarthConversions.isEtched(id(state));
    }

    public static boolean mireable(BlockState state) {
        return EarthConversions.mireable(id(state));
    }

    public static Optional<BlockState> folded(BlockState stair) {
        return EarthConversions.foldStair(id(stair)).flatMap(EarthStates::byId);
    }
}
```

- [ ] **Step 7: Implement `EarthEditSession` and `EarthWorldEdit`**

`src/main/java/com/avatarbending/world/earth/EarthEditSession.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.RaisePlan;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.EditDropSuppression;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The only thing that writes a block for earthbending (earth spec 2.2: "every world change is
 * written through one server-side service, never by an ability class directly"). One session per
 * ability invocation; close it (try-with-resources) to end the journal operation.
 *
 * <p>Every write copies Plan 1D's corrected routine (ruling R-FWE, Amendment 3): place =
 * snapshot, set the block, THEN post {@code ForgeEventFactory.onBlockPlace} with the bender as
 * actor and the real face, {@code snapshot.restore(true, false)} on veto; break = post
 * {@code BlockEvent.BreakEvent} BEFORE removal (a cancellable pre-event), then set air with no
 * drops. Multi-block edits (raise, move) are transactional: one veto rolls the whole edit back to
 * the exact prior states, so a vetoed column never duplicates or loses material.
 *
 * <p>Caps and modes (earth spec 2.2, P-11, P-12): the per-ability cap comes from
 * {@code EarthConfig.capFor}; a cap, the {@code reverting} journal cap or the
 * {@code constructs_only} mode makes the session <i>degraded</i> — no further world writes, and
 * {@link #take} still hands the ability the block's state so it shows a rock that "was not taken
 * from the floor". A cap never refunds: it bounds work attempted. Blocks with a block entity,
 * unbendable/platinum blocks, and metal (unless the session is a metalbender's) are refused.
 */
public final class EarthEditSession implements AutoCloseable {

    public enum Outcome { EDITED, DEGRADED, VETOED, REFUSED }

    /** A block taken out of the world for a construct. */
    public record Take(Outcome outcome, BlockState state) {
        /** The ability should still show a construct for this block. */
        public boolean construct() { return outcome == Outcome.EDITED || outcome == Outcome.DEGRADED; }
        /** The construct must never become a block (the ground was not actually taken). */
        public boolean phantom() { return outcome != Outcome.EDITED; }
    }

    private record Pending(BlockPos pos, BlockState oldState, BlockState newState) {}

    private static final int MAX_SEGMENT = 24;

    private final ServerLevel level;
    private final ServerPlayer actor;
    private final String abilityId;
    private final BlockEditBudget budget;
    private final boolean metalbender;
    private final EarthConfig.WorldEditMode mode;
    private final EarthEditJournal journal;
    private boolean degraded;
    private long op = -1L;
    private Outcome lastOutcome = Outcome.REFUSED;

    EarthEditSession(ServerLevel level, ServerPlayer actor, String abilityId, int cap,
                     boolean metalbender, EarthConfig.WorldEditMode mode) {
        this.level = level;
        this.actor = actor;
        this.abilityId = abilityId;
        this.budget = new BlockEditBudget(cap);
        this.metalbender = metalbender;
        this.mode = mode;
        this.journal = EarthEditJournal.get(level);
    }

    public ServerLevel level() { return level; }
    public ServerPlayer actor() { return actor; }

    /** False once degraded or in constructs_only mode: the ability must not expect world writes. */
    public boolean writesAllowed() {
        return mode != EarthConfig.WorldEditMode.CONSTRUCTS_ONLY && !degraded;
    }

    public boolean degraded() { return !writesAllowed(); }

    public int remaining() { return budget.remaining(); }

    /** The outcome of the last {@link #raise} call. */
    public Outcome lastOutcome() { return lastOutcome; }

    /** Bendable by this session: not air, no block entity, tag rules (P-13), metal only for a metalbender session. */
    public boolean canBend(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;
        if (level.getBlockEntity(pos) != null) return false;
        return EarthBlockTags.canBend(level, pos, state, metalbender);
    }

    /** True for a block in the metal tag (whether or not this session may bend it). */
    public boolean isMetal(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && EarthBlockTags.of(level, pos, state) == EarthMatter.Bendability.METAL;
    }

    /** Air or a replaceable block (grass, water, snow layer) with no block entity. */
    public boolean isPlaceable(BlockPos pos) {
        if (!level.isInWorldBounds(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (level.getBlockEntity(pos) != null) return false;
        return state.isAir() || state.canBeReplaced();
    }

    /** Takes a block out of the world for a construct (remove-to-construct). */
    public Take take(BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (!canBend(pos) || !level.mayInteract(actor, pos)) return new Take(Outcome.REFUSED, state);
        if (!admit(1)) return new Take(Outcome.DEGRADED, state);
        List<Pending> pending = new ArrayList<>(1);
        if (!breakRaw(pos, pending)) return new Take(Outcome.VETOED, state);
        commit(pending);
        return new Take(Outcome.EDITED, state);
    }

    /** Digs a block away (fissures, tunnels, craters). Same rules as {@link #take}. */
    public Outcome remove(BlockPos pos, Direction face) {
        return take(pos, face).outcome();
    }

    /** Places a state into air or a replaceable block (a construct resolving on landing). */
    public Outcome place(BlockPos pos, BlockState state, Direction face) {
        if (!isPlaceable(pos) || !level.mayInteract(actor, pos)) return Outcome.REFUSED;
        if (!admit(1)) return Outcome.DEGRADED;
        List<Pending> pending = new ArrayList<>(1);
        if (!placeRaw(pos, state, face, pending)) return Outcome.VETOED;
        commit(pending);
        return Outcome.EDITED;
    }

    /** Changes a bendable block into another state in place (compression, etching, mire, folding). */
    public Outcome convert(BlockPos pos, BlockState to, Direction face) {
        if (!canBend(pos) || !level.mayInteract(actor, pos)) return Outcome.REFUSED;
        if (level.getBlockState(pos) == to) return Outcome.REFUSED;
        if (!admit(1)) return Outcome.DEGRADED;
        List<Pending> pending = new ArrayList<>(1);
        if (!placeRaw(pos, to, face, pending)) return Outcome.VETOED;
        commit(pending);
        return Outcome.EDITED;
    }

    /**
     * Pushes the bendable segment behind {@code surface} out along {@code dir} by up to
     * {@code height} (see {@link RaisePlan}). Returns the height actually raised (0 when refused,
     * degraded or vetoed; {@link #lastOutcome()} says which).
     */
    public int raise(BlockPos surface, Direction dir, int height) {
        if (height <= 0) { lastOutcome = Outcome.REFUSED; return 0; }
        int maxSeg = Math.min(2 * height, MAX_SEGMENT);
        int seg = 0;
        while (seg < maxSeg) {
            BlockPos p = surface.relative(dir, -seg);
            if (!canBend(p) || !level.mayInteract(actor, p)) break;
            seg++;
        }
        int free = 0;
        while (free < height) {
            BlockPos p = surface.relative(dir, free + 1);
            if (!isPlaceable(p) || !level.mayInteract(actor, p)) break;
            free++;
        }
        RaisePlan.Plan plan = RaisePlan.plan(seg, free, height);
        if (plan.moves().isEmpty()) { lastOutcome = Outcome.REFUSED; return 0; }
        if (!admit(plan.moves().size() + plan.vacated().size())) { lastOutcome = Outcome.DEGRADED; return 0; }

        BlockState[] states = new BlockState[plan.moves().size()];
        for (RaisePlan.Move m : plan.moves()) {
            states[-m.from()] = level.getBlockState(surface.relative(dir, m.from()));
        }
        List<Pending> pending = new ArrayList<>();
        for (RaisePlan.Move m : plan.moves()) {
            if (!placeRaw(surface.relative(dir, m.to()), states[-m.from()], dir, pending)) {
                rollback(pending);
                lastOutcome = Outcome.VETOED;
                return 0;
            }
        }
        for (int offset : plan.vacated()) {
            if (!breakRaw(surface.relative(dir, offset), pending)) {
                rollback(pending);
                lastOutcome = Outcome.VETOED;
                return 0;
            }
        }
        commit(pending);
        lastOutcome = Outcome.EDITED;
        return plan.height();
    }

    /** Moves one block from {@code from} into the placeable cell {@code to} (ground shift). */
    public Outcome move(BlockPos from, BlockPos to, Direction face) {
        if (!canBend(from) || !isPlaceable(to)) return Outcome.REFUSED;
        if (!level.mayInteract(actor, from) || !level.mayInteract(actor, to)) return Outcome.REFUSED;
        if (!admit(2)) return Outcome.DEGRADED;
        BlockState state = level.getBlockState(from);
        List<Pending> pending = new ArrayList<>(2);
        if (!placeRaw(to, state, face, pending)) return Outcome.VETOED;
        if (!breakRaw(from, pending)) {
            rollback(pending);
            return Outcome.VETOED;
        }
        commit(pending);
        return Outcome.EDITED;
    }

    private boolean admit(int writes) {
        if (!writesAllowed()) return false;
        if (budget.remaining() < writes) { degraded = true; return false; }
        if (mode == EarthConfig.WorldEditMode.REVERTING && journal.atLiveCap(actor.getUUID())) {
            degraded = true;
            return false;
        }
        for (int i = 0; i < writes; i++) budget.take();
        return true;
    }

    /**
     * Mirrors 1D's merged {@code FireWorldEdit.place} (R-FWE as merged at 04408c3, 3B-T1 row D2):
     * capture the block snapshots this one {@code setBlock} produces, post
     * {@code onBlockPlace}/{@code onMultiBlockPlace} with the bender as actor and the real face,
     * restore every captured snapshot newest-first on veto, replay the deferred
     * {@code onPlace}/neighbour updates on success. Drops are suppressed for the edit.
     */
    private boolean placeRaw(BlockPos pos, BlockState state, Direction face, List<Pending> pending) {
        BlockState old = level.getBlockState(pos);
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, pos)) {
            List<BlockSnapshot> snapshots;
            boolean wasCapturing = level.captureBlockSnapshots;
            int alreadyCaptured = level.capturedBlockSnapshots.size();
            level.captureBlockSnapshots = true;
            try {
                level.setBlock(pos, state, Block.UPDATE_ALL);
            } finally {
                level.captureBlockSnapshots = wasCapturing;
                // Take only what this edit captured, leaving any enclosing capture intact.
                List<BlockSnapshot> mine = level.capturedBlockSnapshots
                        .subList(alreadyCaptured, level.capturedBlockSnapshots.size());
                snapshots = new ArrayList<>(mine);
                mine.clear();
            }
            if (snapshots.isEmpty()) return false; // the chunk refused the change

            boolean vetoed = snapshots.size() > 1
                    ? ForgeEventFactory.onMultiBlockPlace(actor, snapshots, face)
                    : ForgeEventFactory.onBlockPlace(actor, snapshots.get(0), face);
            if (vetoed) {
                for (int i = snapshots.size() - 1; i >= 0; i--) {
                    level.restoringBlockSnapshots = true;
                    try {
                        snapshots.get(i).restore(true, false); // a protection mod vetoed it
                    } finally {
                        level.restoringBlockSnapshots = false;
                    }
                }
                return false;
            }
            for (BlockSnapshot snap : snapshots) {
                BlockPos p = snap.getPos();
                BlockState oldBlock = snap.getReplacedBlock();
                BlockState newBlock = level.getBlockState(p);
                newBlock.onPlace(level, p, oldBlock, false);
                level.markAndNotifyBlock(p, level.getChunkAt(p), oldBlock, newBlock, snap.getFlag(), 512);
            }
        }
        pending.add(new Pending(pos.immutable(), old, state));
        return true;
    }

    /** BreakEvent before removal (Forge's pre-event contract), then air with no drops
     *  (mirrors the merged {@code FireWorldEdit.breakBlock}). */
    private boolean breakRaw(BlockPos pos, List<Pending> pending) {
        BlockState old = level.getBlockState(pos);
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, old, actor);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) return false;
        BlockState air = Blocks.AIR.defaultBlockState();
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, pos)) {
            level.setBlock(pos, air, Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        pending.add(new Pending(pos.immutable(), old, air));
        return true;
    }

    /** Restores every write of a failed multi-block edit, newest first, without drops. */
    private void rollback(List<Pending> pending) {
        BlockPos[] touched = pending.stream().map(Pending::pos).toArray(BlockPos[]::new);
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, touched)) {
            for (int i = pending.size() - 1; i >= 0; i--) {
                Pending p = pending.get(i);
                level.setBlock(p.pos(), p.oldState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        pending.clear();
    }

    private void commit(List<Pending> pending) {
        if (pending.isEmpty()) return;
        if (op < 0) op = journal.beginOperation(actor.getUUID(), abilityId);
        for (Pending p : pending) journal.record(op, p.pos(), p.oldState(), null, p.newState());
    }

    @Override
    public void close() {
        if (op >= 0) {
            journal.endOperation(op);
            op = -1L;
        }
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthWorldEdit.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.BenderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Opens {@link EarthEditSession}s. The per-ability cap is {@code EarthConfig.capFor(path, dflt)};
 * the mode is the server's {@code world_edits} setting (P-11; default {@code permanent}).
 * Only {@link #beginMetal} sessions may bend metal, and only for a player who learned the
 * metalbending family (earth spec 2.3, P-13); netherite stays refused by the tags for everyone.
 */
public final class EarthWorldEdit {
    public static final String METALBENDING_ID = "avatarbending:metalbending";

    private EarthWorldEdit() {}

    public static EarthEditSession begin(ServerLevel level, ServerPlayer actor, String abilityId, int defaultCap) {
        return new EarthEditSession(level, actor, abilityId,
                EarthConfig.capFor(path(abilityId), defaultCap), false, mode());
    }

    public static EarthEditSession beginMetal(ServerLevel level, ServerPlayer actor, String abilityId, int defaultCap) {
        boolean metalbender = BenderData.of(actor).resolve()
                .map(d -> d.state().hasLearned(METALBENDING_ID)).orElse(false);
        return new EarthEditSession(level, actor, abilityId,
                EarthConfig.capFor(path(abilityId), defaultCap), metalbender, mode());
    }

    public static EarthConfig.WorldEditMode mode() {
        return EarthConfig.worldEdits(); // 3A accessor: falls back to PERMANENT before the config loads
    }

    static String path(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
```

- [ ] **Step 8: Generate the GameTest arena template**

`build_scripts/earth/generate_earth_gametest_arena.py`:

```python
#!/usr/bin/env python3
"""
Writes src/main/resources/data/avatarbending/structures/earth/gametest_arena.nbt: an empty
16 x 14 x 16 structure template reserving the volume every Plan 3B earth GameTest builds its
ground, walls, mobs and caster into (template id avatarbending:earth/gametest_arena). Taller
than the shared "empty" template because earth tests need a thick bendable floor plus room for
columns, walls and domes above it. Same minimal format as build_scripts/generate_empty_gametest_structure.py.

Run: python build_scripts/earth/generate_earth_gametest_arena.py
"""
import gzip
import os
import struct

WIDTH, HEIGHT, DEPTH = 16, 14, 16
DATA_VERSION = 3465  # Minecraft 1.20.1

TAG_END, TAG_INT, TAG_LIST, TAG_COMPOUND = 0, 3, 9, 10


def _string(buf, s):
    data = s.encode("utf-8")
    buf.append(struct.pack(">H", len(data)))
    buf.append(data)


def _header(buf, tag_id, name):
    buf.append(struct.pack(">b", tag_id))
    _string(buf, name)


def build():
    buf = []
    _header(buf, TAG_COMPOUND, "")
    _header(buf, TAG_LIST, "size")
    buf.append(struct.pack(">b", TAG_INT))
    buf.append(struct.pack(">i", 3))
    for v in (WIDTH, HEIGHT, DEPTH):
        buf.append(struct.pack(">i", v))
    for name in ("palette", "blocks", "entities"):
        _header(buf, TAG_LIST, name)
        buf.append(struct.pack(">b", TAG_COMPOUND))
        buf.append(struct.pack(">i", 0))
    _header(buf, TAG_INT, "DataVersion")
    buf.append(struct.pack(">i", DATA_VERSION))
    buf.append(struct.pack(">b", TAG_END))
    return b"".join(buf)


def main():
    root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    out = os.path.join(root, "src", "main", "resources", "data", "avatarbending",
                       "structures", "earth", "gametest_arena.nbt")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    payload = build()
    with gzip.GzipFile(out, "wb", mtime=0) as f:
        f.write(payload)
    print(f"Wrote {out} ({len(payload)} raw bytes, size={WIDTH}x{HEIGHT}x{DEPTH})")


if __name__ == "__main__":
    main()
```

Run: `python build_scripts/earth/generate_earth_gametest_arena.py`
Expected: `Wrote ...gametest_arena.nbt (... raw bytes, size=16x14x16)`.

- [ ] **Step 9: Implement `EarthTestSupport`**

`src/main/java/com/avatarbending/gametest/earth/EarthTestSupport.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.world.earth.EarthConfig;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Shared harness for every Plan 3B earth GameTest.
 *
 * <p>Casters are real {@link ServerPlayer}s built outside {@code PlayerList#placeNewPlayer} with a
 * channel-less {@link Connection} (the {@code ScrollAndEquipGameTests} technique): packets sent to
 * them (bender sync, messages, teleports, riding) are queued and dropped instead of NPEing, and
 * the join sequence that crashes headlessly never runs. They are not added to the level, so
 * nothing ticks them: tests that need a player's per-tick behaviour call the production tick
 * entry point (e.g. {@code EarthStatuses.tick}) directly.
 *
 * <p>Every cast goes through the real {@link AbilityCaster#tryCast} — the same validation,
 * chi spend, cooldown and cast hooks a {@code CUseAbilityPacket} runs (ruling R-CAST).
 */
public final class EarthTestSupport {
    public static final String ARENA = "earth/gametest_arena";
    public static final int SIZE_X = 16;
    public static final int SIZE_Y = 14;
    public static final int SIZE_Z = 16;
    private static final String NS = "avatarbending:";

    private EarthTestSupport() {}

    /** Fills every column of the arena from y=0 up to and including {@code topY}. */
    public static void ground(GameTestHelper h, Block block, int topY) {
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                for (int y = 0; y <= topY; y++) h.setBlock(x, y, z, block);
            }
        }
    }

    /** A networked (channel-less) ServerPlayer standing at a relative position (use x.5/z.5 for a block centre). */
    public static ServerPlayer caster(GameTestHelper h, double x, double y, double z, float yaw, float pitch) {
        Abilities.bootstrap();
        ServerLevel level = h.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "earth-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        Vec3 abs = h.absoluteVec(new Vec3(x, y, z));
        player.moveTo(abs.x, abs.y, abs.z, yaw, pitch);
        return player;
    }

    public static BenderState state(ServerPlayer p) {
        return BenderData.of(p).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached")).state();
    }

    /** Earthbender at {@code tier} who learned the given family roots (paths without namespace), full chi. */
    public static BenderState earthbender(ServerPlayer p, MasteryTier tier, String... familyPaths) {
        Abilities.bootstrap();
        BenderState s = state(p);
        s.forceElement(Element.EARTH);
        s.setTier(tier);
        for (String path : familyPaths) {
            Ability a = Abilities.REGISTRY.get(NS + path)
                    .orElseThrow(() -> new IllegalStateException("not registered: " + path));
            BenderState.LearnResult r = s.learn(a.id(), Element.EARTH, a.requiredTier());
            if (r != BenderState.LearnResult.LEARNED && r != BenderState.LearnResult.ALREADY_KNOWN) {
                throw new IllegalStateException("could not learn " + path + ": " + r);
            }
        }
        s.chi().setAbsolute(s.chi().getMax());
        return s;
    }

    /** Learns raw ids without the registry (for families registered by a later task). */
    public static BenderState learnRaw(ServerPlayer p, MasteryTier tier, String... fullIds) {
        BenderState s = state(p);
        s.forceElement(Element.EARTH);
        s.setTier(tier);
        for (String id : fullIds) s.learn(id, Element.EARTH, MasteryTier.NOVICE);
        return s;
    }

    /**
     * Casts {@code avatarbending:<idPath>} through the real server caster. The server only casts
     * the EQUIPPED family (merged {@code CastRules} refusal {@code NOT_EQUIPPED}; 3B-T1 row D5), so
     * the id's family is equipped first, as a player picks it on the wheel. {@code equip} refuses
     * an unlearned family, so refusal tests are unaffected.
     */
    public static boolean cast(ServerPlayer p, String idPath, float charge) {
        BenderState s = state(p);
        String id = NS + idPath;
        Abilities.REGISTRY.get(id).ifPresent(a -> s.equip(a.family()));
        return AbilityCaster.tryCast(p, s, id, charge);
    }

    public static AABB arena(GameTestHelper h) {
        BlockPos a = h.absolutePos(BlockPos.ZERO);
        BlockPos b = h.absolutePos(new BlockPos(SIZE_X, SIZE_Y, SIZE_Z));
        return new AABB(a, b).inflate(1.0);
    }

    public static int itemEntities(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, arena(h)).size();
    }

    public static <T extends Entity> List<T> entities(GameTestHelper h, Class<T> type) {
        return h.getLevel().getEntitiesOfClass(type, arena(h));
    }

    public static BlockState at(GameTestHelper h, int x, int y, int z) {
        return h.getBlockState(new BlockPos(x, y, z));
    }

    /** How many blocks of {@code block} are in the arena layer {@code y}. */
    public static int count(GameTestHelper h, Block block, int y) {
        int n = 0;
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                if (at(h, x, y, z).is(block)) n++;
            }
        }
        return n;
    }

    /** Registers a global Forge listener for the duration of {@code body} (filter on your own positions). */
    public static <E extends Event> void withListener(Class<E> type, Consumer<E> listener, Runnable body) {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, type, listener);
        try {
            body.run();
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    /** Runs {@code body} synchronously under another world_edits mode, restoring the old one. */
    public static void withWorldEdits(EarthConfig.WorldEditMode mode, Runnable body) {
        EarthConfig.WorldEditMode old = EarthConfig.WORLD_EDITS.get();
        EarthConfig.WORLD_EDITS.set(mode);
        try {
            body.run();
        } finally {
            EarthConfig.WORLD_EDITS.set(old);
        }
    }

    /** A damage source caused by {@code attacker} that passes a fresh player's spawn invulnerability. */
    public static DamageSource attackBy(ServerLevel level, LivingEntity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.GENERIC_KILL), attacker, attacker);
    }
}
```

- [ ] **Step 10: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthWorldEditGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthEditJournal;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Plan 3B Task 2: {@link EarthEditSession} against the real level. Global event listeners filter
 * on this test's own absolute positions; config changes are set and restored synchronously
 * inside one test body, so concurrent GameTests never observe them.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWorldEditGameTests {

    private static final Block[] LAYERS = {Blocks.GRANITE, Blocks.ANDESITE, Blocks.STONE, Blocks.COARSE_DIRT, Blocks.DIRT};

    private EarthWorldEditGameTests() {}

    private static void layeredColumn(GameTestHelper h, int x, int z) {
        for (int y = 0; y < LAYERS.length; y++) h.setBlock(x, y, z, LAYERS[y]);
    }

    private static void assertColumn(GameTestHelper h, int x, int z, Block[] expected, String when) {
        for (int y = 0; y < expected.length; y++) {
            BlockState s = EarthTestSupport.at(h, x, y, z);
            h.assertTrue(s.is(expected[y]), when + ": y=" + y + " must be " + expected[y] + ", got " + s);
        }
    }

    // A raised column moves REAL blocks, keeps their order, conserves material, and stays.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit", timeoutTicks = 140)
    public static void earthEditRaiseMovesRealBlocksThatStay(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        layeredColumn(h, 5, 5);
        ServerPlayer actor = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        ServerLevel level = h.getLevel();
        int raised;
        try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:rock_column", 24)) {
            raised = s.raise(h.absolutePos(new BlockPos(5, 4, 5)), Direction.UP, 2);
        }
        h.assertTrue(raised == 2, "the column must rise 2 blocks, got " + raised);
        Block[] expected = {Blocks.GRANITE, Blocks.AIR, Blocks.AIR, Blocks.ANDESITE, Blocks.STONE,
                Blocks.COARSE_DIRT, Blocks.DIRT};
        assertColumn(h, 5, 5, expected, "right after the raise");
        h.runAtTickTime(100, () -> {
            assertColumn(h, 5, 5, expected, "100 ticks later (permanent)");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "a raise must never drop an item");
            h.succeed();
        });
    }

    // The per-ability cap degrades the session instead of editing past it.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditCapDegradesToConstructOnly(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        BlockPos a = h.absolutePos(new BlockPos(6, 4, 6));
        BlockPos b = h.absolutePos(new BlockPos(7, 4, 6));
        BlockPos c = h.absolutePos(new BlockPos(8, 4, 6));
        EarthEditSession.Take ta, tb, tc;
        boolean degraded;
        try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_test_cap", 2)) {
            ta = s.take(a, Direction.UP);
            tb = s.take(b, Direction.UP);
            tc = s.take(c, Direction.UP);
            degraded = s.degraded();
        }
        h.assertTrue(ta.outcome() == EarthEditSession.Outcome.EDITED, "first take within cap: " + ta);
        h.assertTrue(tb.outcome() == EarthEditSession.Outcome.EDITED, "second take within cap: " + tb);
        h.assertTrue(tc.outcome() == EarthEditSession.Outcome.DEGRADED, "third take must degrade: " + tc);
        h.assertTrue(tc.construct() && tc.phantom(), "a degraded take still yields a phantom construct");
        h.assertTrue(h.getLevel().getBlockState(c).is(Blocks.STONE), "the degraded block must stay in the ground");
        h.assertTrue(h.getLevel().getBlockState(a).isAir(), "an edited take must remove the block");
        h.assertTrue(degraded, "the session must report degraded after the cap");
        h.succeed();
    }

    // Tags: block entities, netherite, bedrock never; iron only for a metalbender's metal session.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditRespectsBendabilityTags(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(3, 4, 3, Blocks.CHEST);
        h.setBlock(3, 4, 5, Blocks.NETHERITE_BLOCK);
        h.setBlock(3, 4, 7, Blocks.BEDROCK);
        h.setBlock(3, 4, 9, Blocks.IRON_BLOCK);
        h.setBlock(5, 4, 9, Blocks.IRON_BLOCK);
        ServerLevel level = h.getLevel();
        ServerPlayer plain = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        EarthTestSupport.learnRaw(plain, MasteryTier.MASTER);
        ServerPlayer metal = EarthTestSupport.caster(h, 1.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.learnRaw(metal, MasteryTier.MASTER, EarthWorldEdit.METALBENDING_ID);
        BlockPos chest = h.absolutePos(new BlockPos(3, 4, 3));
        BlockPos netherite = h.absolutePos(new BlockPos(3, 4, 5));
        BlockPos bedrock = h.absolutePos(new BlockPos(3, 4, 7));
        BlockPos iron = h.absolutePos(new BlockPos(3, 4, 9));
        BlockPos iron2 = h.absolutePos(new BlockPos(5, 4, 9));
        BlockPos stone = h.absolutePos(new BlockPos(3, 4, 11));
        try (EarthEditSession s = EarthWorldEdit.begin(level, plain, "avatarbending:earth_fists", 16)) {
            h.assertTrue(s.take(chest, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED, "chest");
            h.assertTrue(s.take(netherite, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED, "netherite");
            h.assertTrue(s.take(bedrock, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED, "bedrock");
            h.assertTrue(s.take(iron, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED,
                    "iron must be refused by a non-metal session");
            h.assertTrue(s.take(stone, Direction.UP).outcome() == EarthEditSession.Outcome.EDITED, "stone");
        }
        try (EarthEditSession s = EarthWorldEdit.beginMetal(level, plain, "avatarbending:metalbending", 16)) {
            h.assertTrue(s.take(iron2, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED,
                    "a player who never learned metalbending must not bend iron");
        }
        try (EarthEditSession s = EarthWorldEdit.beginMetal(level, metal, "avatarbending:metalbending", 16)) {
            h.assertTrue(s.take(iron, Direction.UP).outcome() == EarthEditSession.Outcome.EDITED,
                    "a metalbender's metal session bends iron");
            h.assertTrue(s.take(netherite, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED,
                    "netherite (platinum) is refused even to a metalbender");
            h.assertTrue(s.take(chest, Direction.UP).outcome() == EarthEditSession.Outcome.REFUSED,
                    "a block entity is refused even to a metalbender");
        }
        h.assertTrue(level.getBlockState(chest).is(Blocks.CHEST), "the chest must be untouched");
        h.assertTrue(level.getBlockState(netherite).is(Blocks.NETHERITE_BLOCK), "netherite untouched");
        h.assertTrue(level.getBlockState(bedrock).is(Blocks.BEDROCK), "bedrock untouched");
        h.assertTrue(level.getBlockState(iron2).is(Blocks.IRON_BLOCK), "iron2 untouched");
        h.succeed();
    }

    // Veto: a cancelled place restores, a cancelled break keeps the block, a vetoed raise rolls back whole.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditVetoRestoresEverything(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(4, 4, 4, Blocks.GRAVEL);
        layeredColumn(h, 10, 10);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos gravel = h.absolutePos(new BlockPos(4, 4, 4));
        BlockPos stone = h.absolutePos(new BlockPos(6, 4, 4));
        // The raise of (10,4,10) by 2 moves y4->y6, y3->y5, y2->y4, y1->y3 in that order; vetoing
        // the LAST move (into y3) forces the three earlier writes to be rolled back.
        BlockPos raiseVeto = h.absolutePos(new BlockPos(10, 3, 10));
        List<EarthEditSession.Outcome> results = new ArrayList<>();
        int[] raised = {-1};
        EarthTestSupport.withListener(BlockEvent.EntityPlaceEvent.class, e -> {
            if (e.getPos().equals(gravel) || e.getPos().equals(raiseVeto)) e.setCanceled(true);
        }, () -> EarthTestSupport.withListener(BlockEvent.BreakEvent.class, e -> {
            if (e.getPos().equals(stone)) e.setCanceled(true);
        }, () -> {
            try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:earth_fists", 16)) {
                results.add(s.convert(gravel, Blocks.STONE.defaultBlockState(), Direction.UP));
                results.add(s.take(stone, Direction.UP).outcome());
                raised[0] = s.raise(h.absolutePos(new BlockPos(10, 4, 10)), Direction.UP, 2);
                results.add(s.lastOutcome());
            }
        }));
        h.assertTrue(results.get(0) == EarthEditSession.Outcome.VETOED, "vetoed convert: " + results.get(0));
        h.assertTrue(level.getBlockState(gravel).is(Blocks.GRAVEL), "a vetoed convert must restore the gravel");
        h.assertTrue(results.get(1) == EarthEditSession.Outcome.VETOED, "vetoed take: " + results.get(1));
        h.assertTrue(level.getBlockState(stone).is(Blocks.STONE), "a vetoed break must leave the stone");
        h.assertTrue(raised[0] == 0 && results.get(2) == EarthEditSession.Outcome.VETOED,
                "a raise with one vetoed cell must report VETOED and 0, got " + raised[0] + " " + results.get(2));
        assertColumn(h, 10, 10, LAYERS, "after the vetoed raise rolled back");
        h.assertTrue(EarthTestSupport.at(h, 10, 5, 10).isAir() && EarthTestSupport.at(h, 10, 6, 10).isAir(),
                "no raised block may survive a rollback");
        h.succeed();
    }

    // constructs_only: no world writes, the ability still gets a (phantom) construct.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditConstructsOnlyModeNeverWrites(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos pos = h.absolutePos(new BlockPos(6, 4, 6));
        EarthEditSession.Take[] take = new EarthEditSession.Take[1];
        boolean[] writes = {true};
        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.CONSTRUCTS_ONLY, () -> {
            try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_fists", 16)) {
                take[0] = s.take(pos, Direction.UP);
                writes[0] = s.writesAllowed();
            }
        });
        h.assertTrue(take[0].outcome() == EarthEditSession.Outcome.DEGRADED, "constructs_only take: " + take[0]);
        h.assertTrue(take[0].construct() && take[0].phantom(), "the rock is still shown, as a phantom");
        h.assertFalse(writes[0], "constructs_only sessions allow no writes");
        h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.STONE), "the ground must be untouched");
        h.succeed();
    }

    // reverting mode with the live journal cap hit degrades (P-12).
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditRevertingJournalCapDegrades(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos pos = h.absolutePos(new BlockPos(6, 4, 6));
        EarthEditSession.Take[] take = new EarthEditSession.Take[1];
        int oldCap = EarthConfig.JOURNAL_CAP_PER_PLAYER.get();
        EarthConfig.JOURNAL_CAP_PER_PLAYER.set(0);
        try {
            EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.REVERTING, () -> {
                try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_fists", 16)) {
                    take[0] = s.take(pos, Direction.UP);
                }
            });
        } finally {
            EarthConfig.JOURNAL_CAP_PER_PLAYER.set(oldCap);
        }
        h.assertTrue(take[0].outcome() == EarthEditSession.Outcome.DEGRADED,
                "reverting mode at the live journal cap must degrade, got " + take[0]);
        h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.STONE), "the ground must be untouched");
        h.succeed();
    }

    // Nothing drops: ores and soil removed, a column raised; zero item entities.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit", timeoutTicks = 60)
    public static void earthEditNeverDropsItems(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(3, 4, 3, Blocks.IRON_ORE);
        h.setBlock(4, 4, 3, Blocks.COAL_ORE);
        h.setBlock(5, 4, 3, Blocks.GRAVEL);
        h.setBlock(6, 4, 3, Blocks.DIRT);
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_fists", 16)) {
            for (int x = 3; x <= 6; x++) {
                EarthEditSession.Outcome o = s.remove(h.absolutePos(new BlockPos(x, 4, 3)), Direction.UP);
                h.assertTrue(o == EarthEditSession.Outcome.EDITED, "x=" + x + " must be removed, got " + o);
            }
            s.raise(h.absolutePos(new BlockPos(9, 4, 9)), Direction.UP, 2);
        }
        h.runAtTickTime(20, () -> {
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0,
                    "earthbending must never drop an item, found " + EarthTestSupport.itemEntities(h));
            h.succeed();
        });
    }

    // Every committed edit is journalled: an undo restores the raised column exactly.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditIsJournalledForUndo(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        layeredColumn(h, 7, 7);
        ServerLevel level = h.getLevel();
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        try (EarthEditSession s = EarthWorldEdit.begin(level, actor, "avatarbending:rock_column", 24)) {
            s.raise(h.absolutePos(new BlockPos(7, 4, 7)), Direction.UP, 2);
        }
        h.assertTrue(EarthTestSupport.at(h, 7, 6, 7).is(Blocks.DIRT), "setup: the raise must have happened");
        int undone = EarthEditJournal.get(level).undo(level, actor.getUUID(), 1);
        h.assertTrue(undone > 0, "the journal must hold the raise, undo returned " + undone);
        assertColumn(h, 7, 7, LAYERS, "after undo");
        h.assertTrue(EarthTestSupport.at(h, 7, 5, 7).isAir() && EarthTestSupport.at(h, 7, 6, 7).isAir(),
                "undo must clear the raised cells");
        h.succeed();
    }

    // The place event reports the real placed block and the real face (R-FWE).
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_world_edit")
    public static void earthEditPlaceEventSeesRealBlockAndFace(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer actor = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        BlockPos target = h.absolutePos(new BlockPos(6, 5, 6));
        List<BlockState> placed = new ArrayList<>();
        List<BlockState> against = new ArrayList<>();
        EarthEditSession.Outcome[] out = new EarthEditSession.Outcome[1];
        EarthTestSupport.withListener(BlockEvent.EntityPlaceEvent.class, e -> {
            if (e.getPos().equals(target)) {
                placed.add(e.getPlacedBlock());
                against.add(e.getPlacedAgainst());
            }
        }, () -> {
            try (EarthEditSession s = EarthWorldEdit.begin(h.getLevel(), actor, "avatarbending:earth_fists", 4)) {
                out[0] = s.place(target, Blocks.GRANITE.defaultBlockState(), Direction.UP);
            }
        });
        h.assertTrue(out[0] == EarthEditSession.Outcome.EDITED, "place: " + out[0]);
        h.assertTrue(placed.size() == 1 && placed.get(0).is(Blocks.GRANITE),
                "the event must see the granite that was placed, got " + placed);
        h.assertTrue(against.get(0).is(Blocks.DIRT), "placedAgainst must be the block behind the UP face, got " + against);
        h.succeed();
    }
}
```

- [ ] **Step 11: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; count = `baseline-gametests` + 9.

Prove the guards can fail (break, run, see red, restore, report):
- `earthEditPlaceEventSeesRealBlockAndFace`: in `placeRaw` post `ForgeEventFactory.onBlockPlace(actor, BlockSnapshot.create(level.dimension(), level, pos), face)` BEFORE the capture/`setBlock` block (and skip the captured-snapshot event) → red (event sees air).
- `earthEditVetoRestoresEverything`: delete the `rollback(pending);` line in `raise`'s place loop → red (cells above the column survive).
- `earthEditRespectsBendabilityTags`: in `canBend` delete `if (level.getBlockEntity(pos) != null) return false;` AND pass `true` instead of `metalbender` → red (iron taken by a plain session).
- `earthEditNeverDropsItems`: in `breakRaw` remove the `EditDropSuppression` scope and replace the `setBlock(pos, air, Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS)` with `level.destroyBlock(pos, true)` → red (the scope alone would still swallow the drop).
- `earthEditCapDegradesToConstructOnly`: make `admit` return `true` without checking `budget.remaining()` → red.

- [ ] **Step 12: Commit**

```bash
git add src/main/java/com/avatarbending/world/earth/EarthStates.java src/main/java/com/avatarbending/world/earth/EarthEditSession.java src/main/java/com/avatarbending/world/earth/EarthWorldEdit.java build_scripts/earth/generate_earth_gametest_arena.py src/main/resources/data/avatarbending/structures/earth/gametest_arena.nbt src/main/java/com/avatarbending/gametest/earth/EarthTestSupport.java src/main/java/com/avatarbending/gametest/earth/EarthWorldEditGameTests.java
git commit -m "feat(earth): add EarthWorldEdit, the journalled, capped, vetoable earth block writer

Copies Plan 1D's corrected place/break routine (R-FWE), adds transactional
raise/move with rollback, tag and metalbender checks, the constructs_only and
journal-cap degrade rule, and the earth GameTest arena and harness.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 3: Earth damage, the block construct, and the shared earth services

Earth spec 2.1 (the Construct tier: "a `BendingConstruct` server entity carrying a `BlockState` and rendered with that block's model ... resolves into a real block where it lands"), P-14 (dust and grit are the actual block's vanilla particles), P-15 (renderer draws the carried state's own model), R-HIT / R-B (element-agnostic `hitOnce` with a custom damage type). This task adds everything the fourteen abilities share: the two earth damage types, `EarthBlockConstruct` and its renderer, particles, sounds-by-name, a delayed-task scheduler, aiming helpers and the binding service.

**Ruling (damage types):** earth has two damage types. `avatarbending:earth_bending` (columns, stomps, gauntlets, fissures, bombs, abrasion) is in no vanilla damage tag — it is a blunt earth blow. `avatarbending:earth_bending_projectile` (a thrown/hurled construct striking in flight) is in `minecraft:is_projectile`, so Projectile Protection and projectile rules apply to a thrown rock exactly as to an arrow. Neither is in `is_fire`. Cost if wrong: a JSON tag line.

**Files:**
- Create: `src/main/java/com/avatarbending/world/earth/EarthDamage.java`
- Create: `src/main/resources/data/avatarbending/damage_type/earth_bending.json`
- Create: `src/main/resources/data/avatarbending/damage_type/earth_bending_projectile.json`
- Create (or append, see Task 1 D11): `src/main/resources/data/minecraft/tags/damage_type/is_projectile.json`
- Create: `src/main/java/com/avatarbending/world/earth/EarthParticles.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthSoundCues.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthScheduler.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthTargets.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthBindings.java`
- Create: `src/main/java/com/avatarbending/entity/earth/EarthBlockConstruct.java`
- Modify (3D's file, append): `src/main/java/com/avatarbending/registry/EarthEntities.java`
- Create: `src/main/java/com/avatarbending/client/earth/EarthRenderers.java`
- Create: `src/main/java/com/avatarbending/client/earth/EarthBlockConstructRenderer.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthConstructGameTests.java`

**Interfaces:**
- Consumes: D3 `Targeting.lookPoint/sphere/raycastBlock`; D4 `BendingConstruct`; D11 damage-type pattern; A2 `EarthBlockTags.canBend`; A12 `EarthPulses.deliver`, `EarthPulseKind.STRIKE`; E1 `EarthEntities.ENTITIES`; E5 sound names; Task 2 `EarthWorldEdit`, `EarthEditSession`, `EarthTestSupport`.
- Produces:
  - `EarthDamage.EARTH_BENDING`, `EARTH_BENDING_PROJECTILE`; `source(ServerLevel, @Nullable Entity direct, @Nullable Entity causing)`, `source(ServerPlayer)`, `projectile(ServerLevel, Entity construct, @Nullable Entity owner)`.
  - `EarthParticles.crumble(ServerLevel, Vec3, BlockState, int)`, `dust(ServerLevel, Vec3, BlockState, int, double spread)`.
  - `EarthSoundCues.play(ServerLevel, Vec3, String family, String cue, float volume, float pitch)`, `hero(ServerLevel, Vec3, String name, float, float)`, `familyOf(String abilityId)`, `resolve(ResourceLocation)`.
  - `EarthScheduler.schedule(ServerLevel, int delayTicks, Runnable)`.
  - `EarthTargets.groundBelow(Level, BlockPos, int)`, `groundUnder(Entity, int)`, `horizontalLook(Entity)`, `bendableSource(ServerPlayer, EarthEditSession, double)`, `bendableSurfaceAround(ServerPlayer, EarthEditSession, int radius, int max)`, `bendableAt(Level, BlockPos)`, `adjacentBendableWall(Entity)`, `bendableCeiling(Entity)`, `onBendableGround(Entity)`.
  - `EarthBindings.Kind { ROCK_CUFFS, EARTH_SINKING, SLAB_SHACKLES, GLOVE_GRAB }`; `bind(LivingEntity, Kind, int ticks, @Nullable ServerPlayer owner)`, `isBound(LivingEntity)`, `kind(LivingEntity)`, `owner(LivingEntity)`, `release(LivingEntity)`, `rootedDownedOrSlowed(LivingEntity)`.
  - `EarthBlockConstruct`: `create(ServerLevel, EntityType<EarthBlockConstruct>, ServerPlayer owner, Vec3 pos, BlockState, String abilityId, int lifeTicks)`; fluent `damage(float, double)`, `phantom()`, `grab(int)`, `mud()`, `rise(int ticks, double launchSpeed)`, `fly(Vec3)`, `fall()`, `shield()`, `hurl(Vec3, float, double, int)`, `bomb(Vec3 target, float radius)`, `platform()`; `carried()`, `mode()`, `resolves()`, `ownedBy(ServerPlayer)`, `crumble()`; `enum Mode { RISE, FLY, FALL, SHIELD, ATTACHED, BOMB, PLATFORM }`.
  - `EarthEntities.EARTH_BLOCK` (`RegistryObject<EntityType<EarthBlockConstruct>>`, 0.98 x 0.98).

- [ ] **Step 1: Add the damage types**

`src/main/resources/data/avatarbending/damage_type/earth_bending.json`:

```json
{
  "exhaustion": 0.1,
  "message_id": "avatarbending.earth_bending",
  "scaling": "when_caused_by_living_non_player"
}
```

`src/main/resources/data/avatarbending/damage_type/earth_bending_projectile.json`:

```json
{
  "exhaustion": 0.1,
  "message_id": "avatarbending.earth_bending_projectile",
  "scaling": "when_caused_by_living_non_player"
}
```

`src/main/resources/data/minecraft/tags/damage_type/is_projectile.json` (if Task 1 found the file already present, append the value to its `values` array instead):

```json
{
  "replace": false,
  "values": [
    "avatarbending:earth_bending_projectile"
  ]
}
```

`src/main/java/com/avatarbending/world/earth/EarthDamage.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Earthbending damage (ruling R-B pattern, Plan 1D's {@code FireDamage}). Blunt earth blows use
 * {@code avatarbending:earth_bending} (no vanilla tag); a construct striking in flight uses
 * {@code avatarbending:earth_bending_projectile}, which is in {@code minecraft:is_projectile}.
 * Neither is fire. Always pass the bender as the causing entity so kill credit, aggro and the
 * death message name them.
 */
public final class EarthDamage {
    public static final ResourceKey<DamageType> EARTH_BENDING = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "earth_bending"));
    public static final ResourceKey<DamageType> EARTH_BENDING_PROJECTILE = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "earth_bending_projectile"));

    private EarthDamage() {}

    public static DamageSource source(ServerLevel level, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(holder(level, EARTH_BENDING), direct, causing);
    }

    public static DamageSource source(ServerPlayer caster) {
        return source(caster.serverLevel(), caster, caster);
    }

    public static DamageSource projectile(ServerLevel level, Entity construct, @Nullable Entity owner) {
        return new DamageSource(holder(level, EARTH_BENDING_PROJECTILE), construct, owner);
    }

    private static Holder<DamageType> holder(ServerLevel level, ResourceKey<DamageType> key) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
    }
}
```

- [ ] **Step 2: Implement the particle, sound and scheduler services**

`src/main/java/com/avatarbending/world/earth/EarthParticles.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * P-14: earth's particles are vanilla block crumbs and falling dust of the ACTUAL block (earth
 * spec 2: "particles are reduced to a supporting role — dust plumes, grit, chips"). Counts are
 * capped per call so a busy fight stays light on a 16 GB machine.
 */
public final class EarthParticles {
    public static final int MAX_PER_CALL = 24;

    private EarthParticles() {}

    public static void crumble(ServerLevel level, Vec3 at, BlockState state, int count) {
        if (state.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                at.x, at.y, at.z, clamp(count), 0.3, 0.3, 0.3, 0.1);
    }

    public static void dust(ServerLevel level, Vec3 at, BlockState state, int count, double spread) {
        if (state.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, state),
                at.x, at.y, at.z, clamp(count), spread, 0.2, spread, 0.02);
    }

    private static int clamp(int n) {
        return Math.max(1, Math.min(n, MAX_PER_CALL));
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthSoundCues.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.earth.EarthSoundNames;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plays Plan 3D's earth sound events by NAME (interfaces.md: {@code earth.<ability_family>.<cue>}
 * and {@code earth.hero.<name>}), so 3B never depends on 3D's field names. Every known name goes
 * through 3D's {@code EarthSounds.play}, which also plays the cue's Tier 2 vanilla layers. A name 3D did not
 * register is logged once at ERROR (a silent miss is how a feature ships inert) and falls back to
 * vanilla stone breaking. Earth spec 8: heavy stone grind for windups, dry crack on release,
 * gravel patter on impact.
 */
public final class EarthSoundCues {
    /** This plan's cue name -> 3D's, filled by Task 1 only if 3D named a cue differently. */
    static final Map<String, String> CUE_ALIASES = Map.of();

    private static final Set<ResourceLocation> REPORTED = ConcurrentHashMap.newKeySet();

    private EarthSoundCues() {}

    public static void play(ServerLevel level, Vec3 at, String family, String cue, float volume, float pitch) {
        String c = CUE_ALIASES.getOrDefault(cue, cue);
        emit(level, at, new ResourceLocation(AvatarBending.MODID, "earth." + family + "." + c), volume, pitch);
    }

    public static void hero(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        emit(level, at, new ResourceLocation(AvatarBending.MODID, "earth.hero." + name), volume, pitch);
    }

    /** The family path of an ability id ("avatarbending:earth_wall_rock_shield" -> "earth_wall"). */
    public static String familyOf(String abilityId) {
        String family = Abilities.REGISTRY.get(abilityId).map(Ability::family).orElse(abilityId);
        int colon = family.indexOf(':');
        return colon >= 0 ? family.substring(colon + 1) : family;
    }

    public static SoundEvent resolve(ResourceLocation id) {
        SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (event != null) return event;
        if (REPORTED.add(id)) {
            AvatarBending.LOGGER.error("Earth sound event {} is not registered (Plan 3D sounds); "
                    + "falling back to minecraft:block.stone.break", id);
        }
        return SoundEvents.STONE_BREAK;
    }

    private static void emit(ServerLevel level, Vec3 at, ResourceLocation id, float volume, float pitch) {
        // CONTROLLER_RULES "Sound layering is done in CODE": 3D's EarthSounds.play fires the cue AND its
        // Tier 2 vanilla layers (EarthSoundLayers) together. A bare level.playSound would play only the
        // sounds.json primary, because a sounds.json list is a random choice, never a layer.
        if (AvatarBending.MODID.equals(id.getNamespace()) && EarthSoundNames.all().contains(id.getPath())) {
            EarthSounds.play(level, null, at.x, at.y, at.z, EarthSounds.get(id.getPath()), SoundSource.PLAYERS, volume, pitch);
            return;
        }
        level.playSound(null, at.x, at.y, at.z, resolve(id), SoundSource.PLAYERS, volume, pitch);
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthScheduler.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Runs earth effects that race across the ground over several ticks (Rock Column's rut stream,
 * Earthquake Stomp's fissure, Earth Wave's surge, creeping metal) — AbilityContext resolves an
 * ability once, at release, so a travelling effect is a chain of scheduled steps. Server thread
 * only; bounded; cleared on server stop so nothing leaks between worlds.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthScheduler {
    private static final int MAX_PENDING = 4096;

    private record Task(ResourceKey<Level> dimension, long runAt, Runnable action) {}

    private static final List<Task> PENDING = new ArrayList<>();

    private EarthScheduler() {}

    public static void schedule(ServerLevel level, int delayTicks, Runnable action) {
        if (PENDING.size() >= MAX_PENDING) {
            AvatarBending.LOGGER.error("EarthScheduler full ({} tasks); running a task immediately", MAX_PENDING);
            action.run();
            return;
        }
        PENDING.add(new Task(level.dimension(), level.getGameTime() + Math.max(1, delayTicks), action));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || PENDING.isEmpty()) return;
        long now = event.level.getGameTime();
        ResourceKey<Level> dim = event.level.dimension();
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Task> it = PENDING.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.dimension() == dim && t.runAt() <= now) {
                due.add(t.action());
                it.remove();
            }
        }
        for (Runnable r : due) {
            try {
                r.run();
            } catch (RuntimeException e) {
                AvatarBending.LOGGER.error("Scheduled earth effect failed", e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING.clear();
    }
}
```

- [ ] **Step 3: Implement `EarthTargets` and `EarthBindings`**

`src/main/java/com/avatarbending/world/earth/EarthTargets.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Earth-specific aiming on top of {@link Targeting}: where the ground is, what can be lifted, what can be clung to. */
public final class EarthTargets {
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    private EarthTargets() {}

    /** The first block with a collision shape at or below {@code from}, at most {@code maxDepth} below; null if none. */
    @Nullable
    public static BlockPos groundBelow(Level level, BlockPos from, int maxDepth) {
        for (int i = 0; i <= maxDepth; i++) {
            BlockPos p = from.below(i);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return p.immutable();
        }
        return null;
    }

    /** The ground block an entity stands on (or hovers over, within {@code maxDepth}). */
    @Nullable
    public static BlockPos groundUnder(Entity e, int maxDepth) {
        return groundBelow(e.level(), BlockPos.containing(e.getX(), e.getY() - 0.2, e.getZ()), maxDepth);
    }

    /** Unit horizontal look vector; the facing direction when looking straight up or down. */
    public static Vec3 horizontalLook(Entity e) {
        Vec3 look = e.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) {
            Direction d = e.getDirection();
            return new Vec3(d.getStepX(), 0, d.getStepZ());
        }
        return flat.normalize();
    }

    /**
     * A block to lift out of the earth: the aimed block if the session may bend it, otherwise the
     * ground one or two blocks ahead of the feet (Hung Gar's rising scoop takes the earth in front).
     */
    @Nullable
    public static BlockPos bendableSource(ServerPlayer p, EarthEditSession s, double reach) {
        BlockHitResult hit = Targeting.raycastBlock(p, reach);
        if (hit.getType() == HitResult.Type.BLOCK && s.canBend(hit.getBlockPos())) return hit.getBlockPos().immutable();
        Level level = p.level();
        Direction facing = p.getDirection();
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        for (int i = 1; i <= 2; i++) {
            BlockPos c = under.relative(facing, i);
            if (s.canBend(c) && level.getBlockState(c.above()).isAir()) return c.immutable();
        }
        return null;
    }

    /** Up to {@code max} bendable surface blocks (air above) within {@code radius} of the feet, nearest first; never the one underfoot. */
    public static List<BlockPos> bendableSurfaceAround(ServerPlayer p, EarthEditSession s, int radius, int max) {
        Level level = p.level();
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        List<BlockPos> found = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx == 0 && dz == 0) continue;
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos c = under.offset(dx, dy, dz);
                    if (s.canBend(c) && level.getBlockState(c.above()).isAir()) {
                        found.add(c.immutable());
                        break;
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(c -> c.distSqr(under)));
        return found.size() > max ? new ArrayList<>(found.subList(0, max)) : found;
    }

    /** Solid, non-metal bendable block with no block entity. */
    public static boolean bendableAt(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || level.getBlockEntity(pos) != null) return false;
        if (s.getCollisionShape(level, pos).isEmpty()) return false;
        return EarthBlockTags.canBend(level, pos, s, false);
    }

    /** The side on which a bendable wall touches the entity (feet or head height), or null. */
    @Nullable
    public static Direction adjacentBendableWall(Entity e) {
        double reach = e.getBbWidth() / 2.0 + 0.2;
        for (Direction d : HORIZONTAL) {
            for (double dy : new double[]{0.5, 1.5}) {
                BlockPos p = BlockPos.containing(e.getX() + d.getStepX() * reach, e.getY() + dy,
                        e.getZ() + d.getStepZ() * reach);
                if (bendableAt(e.level(), p)) return d;
            }
        }
        return null;
    }

    public static boolean bendableCeiling(Entity e) {
        return bendableAt(e.level(), BlockPos.containing(e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ()));
    }

    public static boolean onBendableGround(Entity e) {
        return bendableAt(e.level(), BlockPos.containing(e.getX(), e.getY() - 0.2, e.getZ()));
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthBindings.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Earth's trapping techniques (earth spec #6 rock cuffs / earth sinking / slab shackles, #9 rock
 * gloves' grab, #4's trap glyph): the target is anchored in place — slowness at an immobilising
 * amplifier plus a horizontal snap back to the anchor every tick — until the binding expires.
 * Slab shackles also pin the arms: weakness, mining fatigue, and every attack the shackled entity
 * makes is cancelled. "Earth is cancelled by earth" (passive): {@link #release} is how another
 * earthbender's earth smash breaks a binding outright. Server thread only; cleared on stop.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthBindings {

    public enum Kind { ROCK_CUFFS, EARTH_SINKING, SLAB_SHACKLES, GLOVE_GRAB }

    private record Binding(Kind kind, @Nullable UUID owner, long until, double anchorX, double anchorZ) {}

    private static final int MAX_TICKS = 600;
    private static final int IMMOBILE_AMPLIFIER = 6;
    private static final Map<UUID, Binding> BOUND = new HashMap<>();

    private EarthBindings() {}

    public static void bind(LivingEntity target, Kind kind, int ticks, @Nullable ServerPlayer owner) {
        int t = Math.max(1, Math.min(ticks, MAX_TICKS));
        BOUND.put(target.getUUID(), new Binding(kind, owner == null ? null : owner.getUUID(),
                target.level().getGameTime() + t, target.getX(), target.getZ()));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, t, IMMOBILE_AMPLIFIER, false, false, true));
        if (kind == Kind.SLAB_SHACKLES) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, t, 4, false, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, t, 4, false, false, true));
        }
        Vec3 v = target.getDeltaMovement();
        target.setDeltaMovement(0, Math.min(0, v.y), 0);
        target.hurtMarked = true;
    }

    public static boolean isBound(LivingEntity e) {
        Binding b = BOUND.get(e.getUUID());
        return b != null && b.until() > e.level().getGameTime();
    }

    @Nullable
    public static Kind kind(LivingEntity e) {
        Binding b = BOUND.get(e.getUUID());
        return b == null ? null : b.kind();
    }

    @Nullable
    public static UUID owner(LivingEntity e) {
        Binding b = BOUND.get(e.getUUID());
        return b == null ? null : b.owner();
    }

    /** Ends a binding and the effects it applied. True if there was one. */
    public static boolean release(LivingEntity e) {
        Binding b = BOUND.remove(e.getUUID());
        if (b == null) return false;
        e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (b.kind() == Kind.SLAB_SHACKLES) {
            e.removeEffect(MobEffects.WEAKNESS);
            e.removeEffect(MobEffects.DIG_SLOWDOWN);
        }
        return true;
    }

    /** Slab shackles' canon precondition: "only lands on a target already rooted, downed or slowed". */
    public static boolean rootedDownedOrSlowed(LivingEntity e) {
        if (isBound(e)) return true;
        if (e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) return true;
        return e.getPose() == Pose.SLEEPING || (e.getPose() == Pose.SWIMMING && !e.isInWater());
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide) return;
        Binding b = BOUND.get(e.getUUID());
        if (b == null) return;
        if (!e.isAlive() || b.until() <= e.level().getGameTime()) {
            release(e);
            return;
        }
        double dx = e.getX() - b.anchorX();
        double dz = e.getZ() - b.anchorZ();
        if (dx * dx + dz * dz > 0.09) e.teleportTo(b.anchorX(), e.getY(), b.anchorZ());
        Vec3 v = e.getDeltaMovement();
        e.setDeltaMovement(0, Math.min(0, v.y), 0);
        if (e instanceof ServerPlayer) e.hurtMarked = true;
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && isBound(attacker) && kind(attacker) == Kind.SLAB_SHACKLES) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BOUND.clear();
    }
}
```

- [ ] **Step 4: Implement `EarthBlockConstruct`**

`src/main/java/com/avatarbending/entity/earth/EarthBlockConstruct.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.UUID;

/**
 * The earth construct (earth spec 2.1 Construct tier; master spec 5.2 {@code BendingConstruct}):
 * a real server entity carrying a real {@link BlockState}, drawn with that block's own model on
 * the client (P-15). Rocks in flight, levitated shields, detachable stone hands, earth bombs and
 * dust-stepping platforms are all this one class in different {@link Mode}s.
 *
 * <p>No world writes while it exists; when it lands it <b>resolves into a real block</b> through
 * {@link EarthWorldEdit} (journalled, vetoable, capped). A {@link #phantom()} construct — made
 * when the rock could not be taken from the ground (caps, {@code constructs_only}) or when the
 * technique consumes it (ironshard, mud bolus, dust steps) — never becomes a block. Breaking a
 * construct deletes it; nothing ever drops (earth spec 2.2).
 */
public class EarthBlockConstruct extends BendingConstruct {

    public enum Mode { RISE, FLY, FALL, SHIELD, ATTACHED, BOMB, PLATFORM }

    public enum Impact { DAMAGE, GRAB, MUD_BLIND }

    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Byte> DATA_MODE =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.BYTE);

    private static final double FLY_GRAVITY = 0.02;
    private static final double FALL_GRAVITY = 0.08;
    private static final double SHIELD_DISTANCE = 1.8;

    private Vec3 velocity = Vec3.ZERO;
    private double launchSpeed = 1.5;
    private float damage;
    private double knockback;
    private boolean resolves = true;
    private Impact impact = Impact.DAMAGE;
    private int grabTicks;
    private String abilityId = "avatarbending:earth_fists";
    private int riseTicks;
    @Nullable private UUID attachedTo;
    @Nullable private Vec3 bombTarget;
    private boolean bombArmed;
    private float bombRadius;
    private WeakReference<ServerPlayer> ownerRef = new WeakReference<>(null);

    public EarthBlockConstruct(EntityType<? extends EarthBlockConstruct> type, Level level) {
        super(type, level);
    }

    /** Spawns a construct carrying {@code state}; it falls unless a mode setter is called. */
    public static EarthBlockConstruct create(ServerLevel level, EntityType<EarthBlockConstruct> type,
                                             ServerPlayer owner, Vec3 pos, BlockState state,
                                             String abilityId, int lifeTicks) {
        EarthBlockConstruct c = BendingConstruct.spawn(level, type, owner,
                new net.minecraft.resources.ResourceLocation(abilityId), pos, lifeTicks);
        c.ownerRef = new WeakReference<>(owner);
        c.setCarried(state);
        c.abilityId = abilityId;
        c.setMode(Mode.FALL);
        return c;
    }

    // ---------------------------------------------------------------- configuration

    public EarthBlockConstruct damage(float amount, double knock) {
        this.damage = Math.max(0f, amount);
        this.knockback = Math.max(0.0, knock);
        return this;
    }

    public EarthBlockConstruct phantom() { this.resolves = false; return this; }

    public EarthBlockConstruct grab(int ticks) {
        this.impact = Impact.GRAB;
        this.grabTicks = Math.max(1, Math.min(ticks, 200));
        return this;
    }

    public EarthBlockConstruct mud() { this.impact = Impact.MUD_BLIND; return this; }

    public EarthBlockConstruct rise(int ticks, double speed) {
        this.riseTicks = Math.max(1, ticks);
        this.launchSpeed = speed;
        setMode(Mode.RISE);
        return this;
    }

    public EarthBlockConstruct fly(Vec3 v) {
        this.velocity = v;
        setMode(Mode.FLY);
        return this;
    }

    public EarthBlockConstruct fall() {
        this.velocity = new Vec3(0, Math.min(0, velocity.y), 0);
        setMode(Mode.FALL);
        return this;
    }

    public EarthBlockConstruct shield() { setMode(Mode.SHIELD); return this; }

    /** Throws a held construct (rock shield retaliation) with fresh damage and lifetime. */
    public EarthBlockConstruct hurl(Vec3 v, float dmg, double knock, int lifeTicks) {
        damage(dmg, knock);
        this.life = lifeTicks;
        return fly(v);
    }

    public EarthBlockConstruct bomb(Vec3 target, float radius) {
        this.bombTarget = target;
        this.bombRadius = radius;
        setMode(Mode.BOMB);
        return this;
    }

    /** A collidable step that never becomes a block (dust-stepping). */
    public EarthBlockConstruct platform() {
        this.resolves = false;
        setMode(Mode.PLATFORM);
        return this;
    }

    // ---------------------------------------------------------------- accessors

    public BlockState carried() { return this.entityData.get(DATA_STATE); }

    private void setCarried(BlockState state) { this.entityData.set(DATA_STATE, state); }

    public Mode mode() {
        Mode[] all = Mode.values();
        int i = this.entityData.get(DATA_MODE);
        return all[Math.max(0, Math.min(i, all.length - 1))];
    }

    private void setMode(Mode mode) { this.entityData.set(DATA_MODE, (byte) mode.ordinal()); }

    public boolean resolves() { return resolves; }

    /** The casting ability id as a String (the base's {@code abilityId()} returns a ResourceLocation). */
    public String earthAbilityId() { return abilityId; }

    @Override
    @Nullable
    public ServerPlayer owner() {
        ServerPlayer direct = ownerRef.get();
        if (direct != null && !direct.isRemoved()) return direct;
        return super.owner();
    }

    public boolean ownedBy(ServerPlayer p) {
        ServerPlayer o = owner();
        return o != null && o.getUUID().equals(p.getUUID());
    }

    // ---------------------------------------------------------------- behaviour

    @Override
    protected void constructTick() {
        switch (mode()) {
            case RISE -> tickRise();
            case FLY -> tickFlight(FLY_GRAVITY, true);
            case FALL -> tickFlight(FALL_GRAVITY, false);
            case SHIELD -> tickShield();
            case ATTACHED -> tickAttached();
            case BOMB -> tickBomb();
            case PLATFORM -> { }
        }
    }

    private void tickRise() {
        setPos(getX(), getY() + 0.25, getZ());
        if (--riseTicks > 0) return;
        ServerPlayer owner = owner();
        if (owner == null || launchSpeed <= 0) {
            fall();
            return;
        }
        Vec3 aim = Targeting.lookPoint(owner, 32.0);
        Vec3 dir = aim.subtract(position().add(0, getBbHeight() / 2.0, 0));
        if (dir.lengthSqr() < 1.0E-4) dir = owner.getLookAngle();
        fly(dir.normalize().scale(launchSpeed));
    }

    private void tickFlight(double gravity, boolean hits) {
        ServerLevel level = (ServerLevel) level();
        velocity = velocity.add(0, -gravity, 0);
        if (!hits) velocity = new Vec3(velocity.x * 0.9, velocity.y, velocity.z * 0.9);
        if (hits) {
            AABB swept = getBoundingBox().expandTowards(velocity).inflate(0.15);
            DamageSource source = EarthDamage.projectile(level, this, owner());
            List<LivingEntity> struck = hitOnce(swept, damage, source);
            if (!struck.isEmpty()) {
                for (LivingEntity t : struck) applyImpact(t);
                afterEntityHit(struck.get(0));
                return;
            }
        }
        Vec3 from = position().add(0, getBbHeight() / 2.0, 0);
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(velocity),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            land(hit.getBlockPos().relative(hit.getDirection()), hit.getDirection(), hit.getBlockPos());
            return;
        }
        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
        if (getY() < level.getMinBuildHeight()) discard();
    }

    private void tickShield() {
        ServerPlayer owner = owner();
        if (owner == null) {
            fall();
            return;
        }
        Vec3 spot = owner.getEyePosition().add(owner.getLookAngle().scale(SHIELD_DISTANCE))
                .subtract(0, getBbHeight() / 2.0, 0);
        setPos(spot.x, spot.y, spot.z);
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(0.4),
                pr -> pr.getOwner() != owner)) {
            EarthParticles.crumble((ServerLevel) level(), p.position(), carried(), 4);
            p.discard();
        }
    }

    private void tickAttached() {
        Entity t = attachedTo == null ? null : ((ServerLevel) level()).getEntity(attachedTo);
        if (!(t instanceof LivingEntity living) || !living.isAlive() || --grabTicks <= 0
                || !EarthBindings.isBound(living)) {
            fall();
            return;
        }
        setPos(living.getX(), living.getY(), living.getZ());
    }

    private void tickBomb() {
        if (bombTarget == null) {
            fall();
            return;
        }
        Vec3 above = bombTarget.add(0, 4.0, 0);
        Vec3 delta = above.subtract(position());
        if (delta.length() < 0.8) {
            bombArmed = true;
            fly(new Vec3(0, -1.6, 0));
            return;
        }
        Vec3 step = delta.normalize().scale(0.8);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    private void applyImpact(LivingEntity target) {
        switch (impact) {
            case DAMAGE -> {
                if (knockback > 0 && velocity.lengthSqr() > 1.0E-6) {
                    Vec3 push = velocity.normalize();
                    target.knockback(knockback, -push.x, -push.z);
                }
            }
            case GRAB -> EarthBindings.bind(target, EarthBindings.Kind.GLOVE_GRAB, grabTicks, owner());
            case MUD_BLIND -> {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
            }
        }
        EarthSoundCues.play((ServerLevel) level(), target.position(), EarthSoundCues.familyOf(abilityId),
                "impact", 0.9f, 1.0f);
    }

    private void afterEntityHit(LivingEntity first) {
        if (impact == Impact.GRAB) {
            attachedTo = first.getUUID();
            setMode(Mode.ATTACHED);
            return;
        }
        if (bombArmed) {
            BlockPos ground = EarthTargets.groundUnder(first, 4);
            if (ground != null) {
                land(ground.above(), Direction.UP, ground);
                return;
            }
        }
        if (resolves) fall(); else crumble();
    }

    private void land(BlockPos landing, Direction face, BlockPos struck) {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = owner();
        if (owner != null && EarthPulses.deliver(level, struck, owner, EarthPulseKind.STRIKE)) {
            crumble();
            return;
        }
        BlockPos target = landing;
        if (bombArmed) target = detonate(level, owner, struck);
        if (resolveAt(target, face)) discard(); else crumble();
    }

    /** Places the carried block at (or just above) {@code landing}; false when it must crumble instead. */
    private boolean resolveAt(BlockPos landing, Direction face) {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = owner();
        if (!resolves || owner == null) return false;
        try (EarthEditSession session = EarthWorldEdit.begin(level, owner, abilityId, 2)) {
            BlockPos target = session.isPlaceable(landing) ? landing : landing.above();
            if (session.place(target, carried(), face) != EarthEditSession.Outcome.EDITED) return false;
            EarthParticles.crumble(level, Vec3.atCenterOf(target), carried(), 8);
            EarthSoundCues.play(level, Vec3.atCenterOf(target), EarthSoundCues.familyOf(abilityId), "impact", 0.8f, 1.0f);
            return true;
        }
    }

    /** Earth bomb impact: area knockdown and a 3x3 crater; returns where the bomb block settles. */
    private BlockPos detonate(ServerLevel level, @Nullable ServerPlayer owner, BlockPos struck) {
        Vec3 centre = Vec3.atCenterOf(struck.above());
        DamageSource source = EarthDamage.source(level, this, owner);
        for (LivingEntity t : Targeting.sphere(level, centre, bombRadius, owner)) {
            t.hurt(source, damage);
            Vec3 away = t.position().subtract(centre);
            Vec3 dir = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : away.normalize();
            t.setDeltaMovement(t.getDeltaMovement().add(dir.x * 0.8, 0.5, dir.z * 0.8));
            t.hurtMarked = true;
        }
        EarthParticles.dust(level, centre, level.getBlockState(struck), 24, bombRadius / 2.0);
        EarthSoundCues.hero(level, centre, "earthquake_thud", 1.0f, 1.0f);
        bombArmed = false;
        if (owner == null) return struck.above();
        try (EarthEditSession s = EarthWorldEdit.begin(level, owner, abilityId, 9)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) s.remove(struck.offset(dx, 0, dz), Direction.UP);
            }
        }
        return level.getBlockState(struck).isAir() ? struck : struck.above();
    }

    /** Breaks apart: grit of its own block, deleted, never dropped. */
    public void crumble() {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel level) {
            EarthParticles.crumble(level, position().add(0, getBbHeight() / 2.0, 0), carried(), 12);
        }
        discard();
    }

    @Override
    protected void onExpire() {
        if (!(level() instanceof ServerLevel level)) return;
        if (mode() == Mode.PLATFORM || !resolves) {
            EarthParticles.crumble(level, position(), carried(), 8);
            return;
        }
        BlockPos ground = EarthTargets.groundBelow(level, blockPosition(), 8);
        if (ground == null || !resolveAt(ground.above(), Direction.UP)) {
            EarthParticles.crumble(level, position(), carried(), 8);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (source.getEntity() instanceof Player) {
            crumble();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPickable() { return !isRemoved(); }

    @Override
    public boolean canBeCollidedWith() { return mode() == Mode.PLATFORM; }

    // ---------------------------------------------------------------- sync + save

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, Blocks.STONE.defaultBlockState());
        this.entityData.define(DATA_MODE, (byte) Mode.FALL.ordinal());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Carried")) {
            setCarried(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("Carried")));
        }
        Mode[] all = Mode.values();
        Mode saved = all[Math.max(0, Math.min(tag.getByte("Mode"), all.length - 1))];
        // Held modes need a live owner or target a reload cannot restore: they fall instead.
        setMode(saved == Mode.FLY || saved == Mode.PLATFORM ? saved : Mode.FALL);
        velocity = new Vec3(tag.getDouble("VX"), tag.getDouble("VY"), tag.getDouble("VZ"));
        damage = tag.getFloat("Damage");
        knockback = tag.getDouble("Knockback");
        resolves = tag.getBoolean("Resolves");
        abilityId = tag.getString("Ability");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Carried", NbtUtils.writeBlockState(carried()));
        tag.putByte("Mode", (byte) mode().ordinal());
        tag.putDouble("VX", velocity.x);
        tag.putDouble("VY", velocity.y);
        tag.putDouble("VZ", velocity.z);
        tag.putFloat("Damage", damage);
        tag.putDouble("Knockback", knockback);
        tag.putBoolean("Resolves", resolves);
        tag.putString("Ability", abilityId);
    }
}
```

- [ ] **Step 5: Register the entity type and its renderer**

Append to `src/main/java/com/avatarbending/registry/EarthEntities.java` (3D's file; at 3B-T1 a stub holding only `ENTITIES`; add the imports `com.avatarbending.entity.earth.EarthBlockConstruct`, `net.minecraft.world.entity.MobCategory` and `net.minecraftforge.registries.RegistryObject` if absent; place the field after the last existing field):

```java
    /** Plan 3B: earthbent rocks, shields, stone hands, bombs (EarthBlockConstruct). */
    public static final RegistryObject<EntityType<EarthBlockConstruct>> EARTH_BLOCK =
            ENTITIES.register("earth_block", () -> EntityType.Builder
                    .<EarthBlockConstruct>of(EarthBlockConstruct::new, MobCategory.MISC)
                    .sized(0.98f, 0.98f).clientTrackingRange(64).updateInterval(1)
                    .build(com.avatarbending.AvatarBending.MODID + ":earth_block"));
```

`src/main/java/com/avatarbending/client/earth/EarthBlockConstructRenderer.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * P-15: a construct is drawn with its carried block's own baked model, scaled to the entity's
 * box, so a granite rock thrown from a granite hillside keeps granite's texture and light
 * (earth spec 2). A dust-stepping platform additionally draws a thin pillar beneath it.
 */
public class EarthBlockConstructRenderer extends EntityRenderer<EarthBlockConstruct> {
    private final BlockRenderDispatcher blocks;

    public EarthBlockConstructRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.3f;
    }

    @Override
    public void render(EarthBlockConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState state = entity.carried();
        if (state.getRenderShape() == RenderShape.MODEL) {
            float w = entity.getBbWidth();
            float h = entity.getBbHeight();
            pose.pushPose();
            pose.translate(-w / 2.0, 0.0, -w / 2.0);
            pose.scale(w, h, w);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            if (entity.mode() == EarthBlockConstruct.Mode.PLATFORM) {
                float pw = w * 0.4f;
                pose.pushPose();
                pose.translate(-pw / 2.0, -2.0, -pw / 2.0);
                pose.scale(pw, 2.0f, pw);
                blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EarthBlockConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
```

`src/main/java/com/avatarbending/client/earth/EarthRenderers.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.EarthEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only renderer registration for Plan 3B's earth entity types (each later task appends one line). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EarthRenderers {
    private EarthRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EarthEntities.EARTH_BLOCK.get(), EarthBlockConstructRenderer::new);
    }
}
```

- [ ] **Step 6: Lang entries**

Add to `src/main/resources/assets/avatarbending/lang/en_us.json` (insert before the final `}`, adding a comma after the previous last entry):

```json
  "entity.avatarbending.earth_block": "Earthbent Rock",
  "death.attack.avatarbending.earth_bending": "%1$s was crushed by %2$s's earthbending",
  "death.attack.avatarbending.earth_bending.item": "%1$s was crushed by %2$s's earthbending using %3$s",
  "death.attack.avatarbending.earth_bending.player": "%1$s was crushed by earthbending while fighting %2$s",
  "death.attack.avatarbending.earth_bending_projectile": "%1$s was struck down by %2$s's hurled rock",
  "death.attack.avatarbending.earth_bending_projectile.item": "%1$s was struck down by %2$s's hurled rock using %3$s",
  "death.attack.avatarbending.earth_bending_projectile.player": "%1$s was struck down by a hurled rock while fighting %2$s"
```

- [ ] **Step 7: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthConstructGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 3: the earth construct's landing, damage type, phantom/deletion rules, shield, bindings, scheduler. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthConstructGameTests {

    private EarthConstructGameTests() {}

    private static EarthBlockConstruct rock(GameTestHelper h, ServerPlayer owner, double x, double y, double z, int life) {
        return EarthBlockConstruct.create(h.getLevel(), EarthEntities.EARTH_BLOCK.get(), owner,
                h.absoluteVec(new Vec3(x, y, z)), Blocks.GRANITE.defaultBlockState(), "avatarbending:earth_fists", life);
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 100)
    public static void earthConstructLandsAsARealBlock(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 9, 8.5, 100);
        c.fall();
        h.runAtTickTime(60, () -> {
            h.assertTrue(c.isRemoved(), "the construct must be gone once it has landed");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).is(Blocks.GRANITE),
                    "the falling rock must resolve into a real granite block on the ground");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "landing must not drop anything");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 60)
    public static void earthConstructHitsWithEarthProjectileDamage(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float start = husk.getHealth();
        EarthBlockConstruct c = rock(h, owner, 8.5, 5.4, 4.5, 60);
        c.damage(4f, 0.5).fly(new Vec3(0, 0, 1.0));
        h.runAtTickTime(20, () -> {
            h.assertTrue(husk.getHealth() < start, "the flying rock must damage the husk in its path");
            DamageSource src = husk.getLastDamageSource();
            h.assertTrue(src != null && src.is(EarthDamage.EARTH_BENDING_PROJECTILE),
                    "a construct in flight deals earth_bending_projectile, got " + (src == null ? null : src.type().msgId()));
            h.assertTrue(src.is(DamageTypeTags.IS_PROJECTILE), "a thrown rock is a projectile");
            h.assertFalse(src.is(DamageTypeTags.IS_FIRE), "earth is not fire");
            h.assertTrue(src.getEntity() == owner, "the bender must be the causing entity");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 100)
    public static void earthConstructPhantomNeverBecomesABlock(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 9, 8.5, 100);
        c.phantom().fall();
        h.runAtTickTime(60, () -> {
            h.assertTrue(c.isRemoved(), "the phantom must crumble on landing");
            h.assertTrue(EarthTestSupport.count(h, Blocks.GRANITE, 5) == 0,
                    "a phantom (degraded) construct must never place a block");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct")
    public static void earthConstructPlayerHitDeletesIt(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        ServerPlayer other = EarthTestSupport.caster(h, 4.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 6, 8.5, 100);
        c.platform();
        boolean hit = c.hurt(h.getLevel().damageSources().playerAttack(other), 1f);
        h.assertTrue(hit && c.isRemoved(), "a player's blow must delete the construct");
        h.runAtTickTime(5, () -> {
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "a deleted construct drops nothing");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 60)
    public static void earthConstructExpiryResolvesInPlace(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 7, 8.5, 3);
        c.rise(100, 0);
        h.runAtTickTime(20, () -> {
            h.assertTrue(c.isRemoved(), "the construct must expire");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).is(Blocks.GRANITE),
                    "an expiring construct drops to the ground below it and becomes a block");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 40)
    public static void earthConstructShieldTracksLookAndStopsArrows(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthBlockConstruct c = rock(h, owner, 8.5, 5, 5.5, 200);
        c.shield();
        h.runAtTickTime(3, () -> {
            Vec3 expected = owner.getEyePosition().add(owner.getLookAngle().scale(1.8));
            h.assertTrue(c.position().add(0, 0.49, 0).distanceTo(expected) < 0.2,
                    "the shield must hover 1.8 blocks along the owner's look, at " + c.position());
            ServerLevel level = h.getLevel();
            Arrow arrow = new Arrow(level, c.getX(), c.getY() + 0.5, c.getZ());
            level.addFreshEntity(arrow);
            h.runAtTickTime(6, () -> {
                h.assertTrue(arrow.isRemoved(), "a projectile entering the rock shield must be stopped");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 60)
    public static void earthBindingAnchorsAndExpires(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer owner = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        h.runAtTickTime(2, () -> {
            double ax = husk.getX();
            double az = husk.getZ();
            EarthBindings.bind(husk, EarthBindings.Kind.ROCK_CUFFS, 20, owner);
            MobEffectInstance slow = husk.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            h.assertTrue(slow != null && slow.getAmplifier() >= 6, "a binding must immobilise (slowness >= 6)");
            husk.teleportTo(ax + 2.0, husk.getY(), az);
            h.runAtTickTime(5, () -> {
                h.assertTrue(Math.abs(husk.getX() - ax) < 0.4 && Math.abs(husk.getZ() - az) < 0.4,
                        "a bound entity must be snapped back to its anchor");
                h.runAtTickTime(30, () -> {
                    h.assertFalse(EarthBindings.isBound(husk), "the binding must expire");
                    h.assertFalse(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "expiry removes the slowness");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_construct", timeoutTicks = 40)
    public static void earthSchedulerRunsTasksLater(GameTestHelper h) {
        boolean[] ran = {false};
        EarthScheduler.schedule(h.getLevel(), 10, () -> ran[0] = true);
        h.runAtTickTime(4, () -> h.assertFalse(ran[0], "a task must not run before its delay"));
        h.runAtTickTime(15, () -> {
            h.assertTrue(ran[0], "a scheduled task must run after its delay");
            h.succeed();
        });
    }
}
```

- [ ] **Step 8: Run all tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: PASS (ClientBoundaryTest included).

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +8 over Task 2.

Prove the guards can fail (break, see red, restore, report):
- `earthConstructHitsWithEarthProjectileDamage`: in `tickFlight` use `EarthDamage.source(level, this, owner())` instead of `projectile(...)` → red (not a projectile).
- `earthConstructPhantomNeverBecomesABlock`: delete `!resolves ||` from `resolveAt` → red.
- `earthConstructPlayerHitDeletesIt`: make `hurt` return `false` without crumbling → red.
- `earthBindingAnchorsAndExpires`: delete the `teleportTo` line in `onLivingTick` → red.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/world/earth/EarthDamage.java src/main/resources/data/avatarbending/damage_type/earth_bending.json src/main/resources/data/avatarbending/damage_type/earth_bending_projectile.json src/main/resources/data/minecraft/tags/damage_type/is_projectile.json src/main/java/com/avatarbending/world/earth/EarthParticles.java src/main/java/com/avatarbending/world/earth/EarthSoundCues.java src/main/java/com/avatarbending/world/earth/EarthScheduler.java src/main/java/com/avatarbending/world/earth/EarthTargets.java src/main/java/com/avatarbending/world/earth/EarthBindings.java src/main/java/com/avatarbending/entity/earth/EarthBlockConstruct.java src/main/java/com/avatarbending/registry/EarthEntities.java src/main/java/com/avatarbending/client/earth/EarthRenderers.java src/main/java/com/avatarbending/client/earth/EarthBlockConstructRenderer.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/EarthConstructGameTests.java
git commit -m "feat(earth): add the earth block construct, earth damage types and shared earth services

EarthBlockConstruct (BendingConstruct carrying a synced BlockState, P-15
renderer) resolves into a real block on landing through EarthWorldEdit;
phantoms never do. earth_bending and earth_bending_projectile (is_projectile)
damage types; P-14 particles; sounds by name; scheduler; bindings.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 4: Earth ability scaffolding and Earth Fists (#1)

Earth spec ability 1, **Earth Fists** — canon *earth and stone levitation*, *earth block*, *earth compression*, *earth smash*. L: levitate a nearby block and punch it at the target. Hold: **compress** several small chunks into one big dense rock, slower and heavier. R: *earth smash* — shatter an incoming earthen projectile or break out of a binding. This task also lays the scaffolding every earth ability shares (`EarthAbility`, `EarthAbilities`, `EarthRules`, `EarthCastContext`) and the one-line bootstrap hook.

**Ruling (hold):** the spec's "hold L" is the PRIMARY id cast with `charge >= 0.35` (`EarthRules.HOLD_THRESHOLD`); below it the tap technique runs. Earth's held techniques are different techniques, not just bigger taps, so a threshold (not a continuous scale) selects them; charge still scales the held technique. Cost if wrong: one constant.

**Ruling (release multiplier):** the neutral-jing release bonus reaches abilities through `EarthCastContext.release(player)` — a per-player value the cast hook (Task 5) sets immediately before `execute` and clears right after; 1.0 when absent. Every earth ability multiplies its damage, size and knockback by it (clamped to [1, 3]). Cost if wrong: an extra parameter on `AbilityContext` instead (a shared-record change this plan avoids).

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/EarthRules.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthCastContext.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthAbility.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthFists.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthFistsEarthSmash.java`
- Modify (shared, one line): `src/main/java/com/avatarbending/ability/Abilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Modify: `src/main/java/com/avatarbending/gametest/earth/EarthTestSupport.java` (casters start on the ground)
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthFistsGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/EarthRulesTest.java`
- Test: `src/test/java/com/avatarbending/ability/earth/EarthFistsDefinitionTest.java`

**Interfaces:**
- Consumes: D3 `Targeting.cone`; D6-D9; A3 `EarthGround`; A4 `EarthChiConditions.rangeMultiplier`; A9 `EarthGroundSampler.sample`; Task 2 session/support; Task 3 construct, targets, bindings, particles, sounds.
- Produces:
  - `EarthRules.HOLD_THRESHOLD`, `MAX_RELEASE`, `held(float)`, `clampRelease(float)`, `scaled(float base, float release)`, `columnHeight(float release)`, `wallWidth(float charge, float release)`, `wallHeight(float charge, float release)`, `fissureLength(float charge, float release)`, `rutSteps(float charge, float release)`, `scaledTicks(int base, float release, int max)`.
  - `EarthCastContext.Cast(float release, EarthGround ground)`; `begin(ServerPlayer, Cast)`, `end(ServerPlayer)`, `release(ServerPlayer)`, `ground(ServerPlayer)`, `range(ServerPlayer, double base)`.
  - `EarthAbility(String path, String familyPath, AbilityVariant, MasteryTier, float chi, int cooldown)` with final `id()`, `family()`, `variant()`, `element()`, `requiredTier()`, `chiCost()`, `cooldownTicks()`, `familyPath()`.
  - `EarthAbilities.register(AbilityRegistry)`.
  - ids `avatarbending:earth_fists` (NOVICE, 6 chi, 10 t), `avatarbending:earth_fists_earth_smash` (NOVICE, MODIFIER, 5 chi, 20 t).

- [ ] **Step 1: Write the failing pure and definition tests**

`src/test/java/com/avatarbending/core/earth/EarthRulesTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthRulesTest {

    @Test
    void holdThresholdSeparatesTapFromHold() {
        assertFalse(EarthRules.held(0f));
        assertFalse(EarthRules.held(0.34f));
        assertTrue(EarthRules.held(0.35f));
        assertTrue(EarthRules.held(1f));
    }

    @Test
    void releaseIsClampedAndNeverBelowOne() {
        assertEquals(1f, EarthRules.clampRelease(0.2f));
        assertEquals(1f, EarthRules.clampRelease(Float.NaN));
        assertEquals(EarthRules.MAX_RELEASE, EarthRules.clampRelease(99f));
        assertEquals(1.5f, EarthRules.clampRelease(1.5f));
    }

    @Test
    void fullJingMakesEverythingBigger() {
        assertTrue(EarthRules.scaled(4f, 2f) > EarthRules.scaled(4f, 1f));
        assertTrue(EarthRules.columnHeight(2f) > EarthRules.columnHeight(1f));
    }

    @Test
    void wallsAreOddWidthAndGrowWithHold() {
        assertEquals(3, EarthRules.wallWidth(0f, 1f));
        assertEquals(2, EarthRules.wallHeight(0f, 1f));
        assertEquals(5, EarthRules.wallWidth(1f, 1f));
        assertEquals(4, EarthRules.wallHeight(1f, 1f));
        assertEquals(7, EarthRules.wallWidth(1f, 3f));
        assertEquals(5, EarthRules.wallHeight(1f, 3f));
        for (float c = 0f; c <= 1f; c += 0.1f) assertEquals(1, EarthRules.wallWidth(c, 1f) % 2);
    }

    @Test
    void lengthsAreBounded() {
        assertEquals(6, EarthRules.fissureLength(0f, 1f));
        assertEquals(16, EarthRules.fissureLength(1f, 3f));
        assertEquals(4, EarthRules.rutSteps(0f, 1f));
        assertEquals(12, EarthRules.rutSteps(1f, 3f));
        assertEquals(40, EarthRules.scaledTicks(40, 1f, 100));
        assertEquals(100, EarthRules.scaledTicks(40, 3f, 100));
    }
}
```

`src/test/java/com/avatarbending/ability/earth/EarthFistsDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthFistsDefinitionTest {

    @Test
    void earthFistsFamilyIsRegisteredWithItsEarthSmashModifier() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:earth_fists").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.NOVICE, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals("avatarbending:earth_fists", root.family());

        Ability smash = Abilities.REGISTRY.get("avatarbending:earth_fists_earth_smash").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, smash.variant());
        assertEquals("avatarbending:earth_fists", smash.family());
        assertEquals(MasteryTier.NOVICE, smash.requiredTier());
        assertEquals(Element.EARTH, smash.element());
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*EarthRulesTest*" --tests "*EarthFistsDefinitionTest*" --console=plain`
Expected: FAIL — cannot find symbol `EarthRules`, `EarthAbility` classes.

- [ ] **Step 3: Implement `EarthRules`**

`src/main/java/com/avatarbending/core/earth/EarthRules.java`:

```java
package com.avatarbending.core.earth;

/**
 * Pure sizing rules shared by the earth abilities. {@code release} is the neutral-jing release
 * multiplier (earth spec passive "Neutral jing": "releasing an ability at full Jing grants a
 * large bonus to damage, size and knockback"); it is clamped to [1, {@link #MAX_RELEASE}].
 */
public final class EarthRules {
    /** Charge at or above which the spec's "hold L" technique runs instead of the tap. */
    public static final float HOLD_THRESHOLD = 0.35f;
    public static final float MAX_RELEASE = 3f;

    private EarthRules() {}

    public static boolean held(float charge) {
        return charge >= HOLD_THRESHOLD;
    }

    public static float clampRelease(float release) {
        if (!Float.isFinite(release)) return 1f;
        return Math.max(1f, Math.min(release, MAX_RELEASE));
    }

    public static float scaled(float base, float release) {
        return base * clampRelease(release);
    }

    /** Rock Column height: 3 at a plain release, up to 6. */
    public static int columnHeight(float release) {
        return clamp(Math.round(3f * clampRelease(release)), 2, 6);
    }

    /** Earth Wall width: always odd so the wall is centred on the aim; 3 tapped, 5 held, up to 7. */
    public static int wallWidth(float charge, float release) {
        int w = clamp(Math.round((3f + 2f * clamp01(charge)) * clampRelease(release)), 3, 7);
        return (w % 2 == 0) ? Math.min(7, w + 1) : w;
    }

    /** Earth Wall height: 2 tapped, 4 held, up to 5. */
    public static int wallHeight(float charge, float release) {
        return clamp(Math.round((2f + 2f * clamp01(charge)) * clampRelease(release)), 2, 5);
    }

    /** Earthquake Stomp's precise fissure length. */
    public static int fissureLength(float charge, float release) {
        return clamp(Math.round((6f + 8f * clamp01(charge)) * clampRelease(release)), 4, 16);
    }

    /** Rock Column's rut stream: number of protrusions racing toward the target. */
    public static int rutSteps(float charge, float release) {
        return clamp(Math.round((4f + 8f * clamp01(charge)) * clampRelease(release)), 4, 12);
    }

    public static int scaledTicks(int base, float release, int max) {
        return clamp(Math.round(base * clampRelease(release)), 1, max);
    }

    private static float clamp01(float v) {
        return Float.isFinite(v) ? Math.max(0f, Math.min(1f, v)) : 0f;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
```

- [ ] **Step 4: Implement `EarthCastContext`, `EarthAbility`, `EarthAbilities`**

`src/main/java/com/avatarbending/world/earth/EarthCastContext.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.EarthRules;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the cast hook (Task 5) knows at the moment an earth ability executes: the neutral-jing
 * release multiplier it consumed, and the ground the bender stood on. Set immediately before
 * {@code execute} and cleared right after (server thread only). Outside a cast every accessor
 * falls back to a neutral value, so abilities and constructs can always call it.
 */
public final class EarthCastContext {

    public record Cast(float release, EarthGround ground) {}

    private static final Map<UUID, Cast> CURRENT = new HashMap<>();

    private EarthCastContext() {}

    public static void begin(ServerPlayer player, Cast cast) {
        CURRENT.put(player.getUUID(), cast);
    }

    public static void end(ServerPlayer player) {
        CURRENT.remove(player.getUUID());
    }

    /** The neutral-jing release multiplier for the cast in progress, clamped to [1, 3]; 1 outside a cast. */
    public static float release(ServerPlayer player) {
        Cast c = CURRENT.get(player.getUUID());
        return c == null ? 1f : EarthRules.clampRelease(c.release());
    }

    public static EarthGround ground(ServerPlayer player) {
        Cast c = CURRENT.get(player.getUUID());
        return c != null ? c.ground() : EarthGroundSampler.sample(player);
    }

    /** Earth spec passive "Ground contact": full range only on bendable ground. */
    public static double range(ServerPlayer player, double base) {
        return base * EarthChiConditions.rangeMultiplier(ground(player));
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthAbility.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;

/**
 * Common definition for every earth ability and variant (ruling R-INPUT families): a variant
 * names its family root; learning a scroll teaches the root; the server checks the variant's own
 * tier. Each concrete class is a public top-level class (ruling R-A).
 */
public abstract class EarthAbility implements ServerAbility {
    public static final String NS = "avatarbending:";

    private final String path;
    private final String familyPath;
    private final AbilityVariant variant;
    private final MasteryTier tier;
    private final float chi;
    private final int cooldown;

    protected EarthAbility(String path, String familyPath, AbilityVariant variant, MasteryTier tier,
                           float chi, int cooldown) {
        this.path = path;
        this.familyPath = familyPath;
        this.variant = variant;
        this.tier = tier;
        this.chi = chi;
        this.cooldown = cooldown;
    }

    @Override public final String id() { return NS + path; }
    @Override public final String family() { return NS + familyPath; }
    @Override public final AbilityVariant variant() { return variant; }
    @Override public final Element element() { return Element.EARTH; }
    @Override public final MasteryTier requiredTier() { return tier; }
    @Override public final float chiCost() { return chi; }
    @Override public final int cooldownTicks() { return cooldown; }

    /** The family path used for sound names ({@code earth.<family>.<cue>}). */
    public final String familyPath() { return familyPath; }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;

/**
 * Registers every earth ability (merge safety: earth registrations live here, with one hook line
 * in {@code Abilities.bootstrap}). Each family's root is registered before its variants, because
 * the registry validates that a variant's family exists. Lavabending is not registered (P-2).
 */
public final class EarthAbilities {
    private EarthAbilities() {}

    public static void register(AbilityRegistry registry) {
        registry.register(new EarthFists());
        registry.register(new EarthFistsEarthSmash());
    }
}
```

- [ ] **Step 5: Implement Earth Fists**

`src/main/java/com/avatarbending/ability/earth/EarthFists.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Earth spec ability 1, <b>Earth Fists</b> — canon <i>earth and stone levitation</i>,
 * <i>earth block</i>, <i>earth compression</i>. L: levitate a nearby block (really taken out of
 * the ground) and punch it at the target; it lands and stays as a real block. Hold: <b>earth
 * compression</b> — up to three surface blocks squeezed into one dense rock (gravel to stone,
 * stone to deepslate, master spec 5.4), slower and heavier. Canon: Haru; Tyro and Haru
 * compressing coal (the ordinary, non-Avatar compression).
 *
 * <p>Animation reference (P-3, for Plan 1C): Deep <b>horse stance</b>, weight dropped straight
 * down through both heels. The rock rises on an upward scooping bridge-hand; the punch is a Hung
 * Gar straight fist from the hip with the shoulder square, not rotated — force travels floor to
 * fist. Charge holds the rock at chest height, both palms pressing inward, elbows wide, visibly
 * squeezing it smaller.
 */
public class EarthFists extends EarthAbility {
    static final double SOURCE_REACH = 5.0;
    static final float PUNCH_DAMAGE = 4f;
    static final float COMPRESSED_MIN = 5f;
    static final float COMPRESSED_MAX = 10f;
    static final int COMPRESS_SOURCES = 3;

    public EarthFists() {
        super("earth_fists", "earth_fists", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 6f, 10);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        try (EarthEditSession session = EarthWorldEdit.begin(level, player, id(), COMPRESS_SOURCES + 1)) {
            if (EarthRules.held(ctx.charge())) {
                compress(player, level, session, ctx.charge(), release);
            } else {
                levitateAndPunch(player, level, session, release);
            }
        }
    }

    private void levitateAndPunch(ServerPlayer player, ServerLevel level, EarthEditSession session, float release) {
        BlockPos source = EarthTargets.bendableSource(player, session, EarthCastContext.range(player, SOURCE_REACH));
        if (source == null) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        EarthEditSession.Take take = session.take(source, Direction.UP);
        if (!take.construct()) return;
        EarthParticles.crumble(level, Vec3.atCenterOf(source), take.state(), 10);
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                Vec3.atBottomCenterOf(source), take.state(), id(), 100);
        rock.damage(EarthRules.scaled(PUNCH_DAMAGE, release), 0.6 * release).rise(4, 1.6);
        if (take.phantom()) rock.phantom();
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 1.0f);
    }

    private void compress(ServerPlayer player, ServerLevel level, EarthEditSession session, float charge, float release) {
        List<BlockPos> sources = EarthTargets.bendableSurfaceAround(player, session, 3, COMPRESS_SOURCES);
        BlockState first = null;
        int taken = 0;
        boolean phantom = false;
        for (BlockPos p : sources) {
            EarthEditSession.Take t = session.take(p, Direction.UP);
            if (!t.construct()) continue;
            if (first == null) first = t.state();
            taken++;
            phantom |= t.phantom();
            EarthParticles.crumble(level, Vec3.atCenterOf(p), t.state(), 6);
        }
        if (first == null) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        BlockState dense = EarthStates.compressed(first);
        float base = COMPRESSED_MIN + (COMPRESSED_MAX - COMPRESSED_MIN) * Math.min(1f, charge);
        float damage = EarthRules.scaled(base * (0.6f + 0.2f * taken), release);
        Vec3 spawn = player.position().add(EarthTargets.horizontalLook(player).scale(1.5)).add(0, 0.5, 0);
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                spawn, dense, id(), 120);
        rock.damage(damage, 1.2 * release).rise(6, 1.0);
        if (phantom) rock.phantom();
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 0.7f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthFistsEarthSmash.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Earth Fists' R modifier — canon <i>earth smash</i>: "shatter an incoming earthen projectile or
 * break out of a binding". Implements the passive <b>earth is cancelled by earth</b>: another
 * earthbender's constructs in front of you are shattered (deleted, never dropped) and bindings
 * are broken outright — your own, and any on a target in front of you that someone else placed.
 *
 * <p>Animation reference (P-3): the Earth Fists set's straight fist, driven through the rock.
 */
public class EarthFistsEarthSmash extends EarthAbility {
    static final double RANGE = 7.0;
    static final double HALF_ANGLE = 50.0;

    public EarthFistsEarthSmash() {
        super("earth_fists_earth_smash", "earth_fists", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 5f, 20);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double cos = Math.cos(Math.toRadians(HALF_ANGLE));
        for (EarthBlockConstruct c : level.getEntitiesOfClass(EarthBlockConstruct.class,
                player.getBoundingBox().inflate(RANGE), c -> !c.ownedBy(player))) {
            Vec3 to = c.position().add(0, c.getBbHeight() / 2.0, 0).subtract(eye);
            double d = to.length();
            if (d > RANGE) continue;
            if (d > 1.0 && to.normalize().dot(look) < cos) continue;
            c.crumble();
        }
        EarthBindings.release(player);
        for (LivingEntity t : Targeting.cone(player, RANGE, HALF_ANGLE)) {
            UUID owner = EarthBindings.owner(t);
            if (EarthBindings.isBound(t) && (owner == null || !owner.equals(player.getUUID()))) {
                EarthBindings.release(t);
            }
        }
        EarthParticles.crumble(level, eye.add(look.scale(1.5)), Blocks.STONE.defaultBlockState(), 10);
        EarthSoundCues.play(level, player.position(), familyPath(), "impact", 1.0f, 0.8f);
    }
}
```

- [ ] **Step 6: Casters start on the ground**

In `src/main/java/com/avatarbending/gametest/earth/EarthTestSupport.java`, in `caster(...)`, after `player.moveTo(...)` add:

```java
        // Never ticked, so vanilla never computes it: every caster starts grounded. Tests that
        // need an airborne bender call setOnGround(false) themselves.
        player.setOnGround(true);
```

- [ ] **Step 7: Lang**

Add to `en_us.json` (before the final `}`, comma after the previous entry):

```json
  "ability.avatarbending.earth_fists": "Earth Fists",
  "ability.avatarbending.earth_fists_earth_smash": "Earth Fists: Earth Smash"
```

- [ ] **Step 8: Hook the earth roster into bootstrap (shared file, one line)**

In `src/main/java/com/avatarbending/ability/Abilities.java`, inside `bootstrap()`, directly before `bootstrapped = true;` (3B-T1 row D9: at 04408c3 the last statement before it is the multi-line `ANIMATIONS.register(FIRE_FISTS.id(), ..., FireFistsAnimation.STRIKE_SECONDS);`; if 1D's later `FireAbilities.bootstrap();` line is present, go after it), add:

```java
        com.avatarbending.ability.earth.EarthAbilities.register(REGISTRY);
```

Ledger: `Shared-file touch: ability/Abilities.java +1 line (EarthAbilities.register) — 3B Task 4`.

- [ ] **Step 9: Run the unit tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*EarthRulesTest*" --tests "*EarthFistsDefinitionTest*" --tests "*ClientBoundaryTest*" --console=plain`
Expected: PASS (5 + 1 + ClientBoundaryTest). Prove `wallsAreOddWidthAndGrowWithHold` can fail: delete the even-width correction line in `wallWidth` → red; restore.

- [ ] **Step 10: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthFistsGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 4: Earth Fists (#1) through the real AbilityCaster. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthFistsGameTests {

    private EarthFistsGameTests() {}

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 80)
    public static void earthFistsTakesTheGroundAndStrikes(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float start = husk.getHealth();
        int dirtOnFloorBefore = EarthTestSupport.count(h, Blocks.DIRT, 5);

        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);

        h.assertTrue(cast, "the cast must be accepted");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(),
                "Earth Fists must take the real block in front of the feet out of the ground");
        h.runAtTickTime(40, () -> {
            h.assertTrue(husk.getHealth() < start, "the punched rock must hit the husk");
            h.assertTrue(husk.getLastDamageSource() != null
                    && husk.getLastDamageSource().is(EarthDamage.EARTH_BENDING_PROJECTILE), "earth projectile damage");
            h.assertTrue(EarthTestSupport.count(h, Blocks.DIRT, 5) == dirtOnFloorBefore + 1,
                    "the rock must have landed and stayed as one real dirt block on the floor");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing may drop");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 100)
    public static void earthFistsCompressionMakesADenseRock(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 35f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        int gravelBefore = EarthTestSupport.count(h, Blocks.GRAVEL, 4);

        EarthTestSupport.cast(caster, "earth_fists", 1f);

        h.assertTrue(EarthTestSupport.count(h, Blocks.GRAVEL, 4) == gravelBefore - 3,
                "earth compression must take three gravel blocks out of the ground");
        List<EarthBlockConstruct> rocks = EarthTestSupport.entities(h, EarthBlockConstruct.class);
        h.assertTrue(rocks.size() == 1 && rocks.get(0).carried().is(Blocks.STONE),
                "the three chunks must be compressed into ONE stone rock (gravel -> stone)");
        h.runAtTickTime(70, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 5) + EarthTestSupport.count(h, Blocks.STONE, 4) >= 1,
                    "the dense rock must land and stay as a real stone block");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing may drop");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists")
    public static void earthFistsNeverTakesUnbendableGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.BEDROCK, 4);
        h.setBlock(8, 4, 3, Blocks.CHEST);
        h.setBlock(8, 4, 4, Blocks.NETHERITE_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");

        EarthTestSupport.cast(caster, "earth_fists", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.CHEST), "a chest is never bent");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).is(Blocks.NETHERITE_BLOCK), "netherite is never bent");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(),
                "no rock may be conjured from unbendable ground");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists")
    public static void earthFistsHitsTheWallFaceOnPositiveZ(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 8; y++) h.setBlock(x, y, 6, Blocks.STONE);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");

        EarthTestSupport.cast(caster, "earth_fists", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 6, 6).isAir(),
                "aiming at a wall on +Z must lift the wall block that was hit, not the air in front of it");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists")
    public static void earthFistsSmashShattersForeignRocksOnly(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        ServerPlayer rival = EarthTestSupport.caster(h, 8.5, 5, 12.5, 180f, 0f);
        EarthBlockConstruct foreign = EarthBlockConstruct.create(h.getLevel(), EarthEntities.EARTH_BLOCK.get(), rival,
                h.absoluteVec(new Vec3(8.5, 6, 7.5)), Blocks.GRANITE.defaultBlockState(), "avatarbending:earth_fists", 200);
        foreign.platform();
        EarthBlockConstruct mine = EarthBlockConstruct.create(h.getLevel(), EarthEntities.EARTH_BLOCK.get(), caster,
                h.absoluteVec(new Vec3(8.5, 6, 6.5)), Blocks.GRANITE.defaultBlockState(), "avatarbending:earth_fists", 200);
        mine.platform();

        boolean cast = EarthTestSupport.cast(caster, "earth_fists_earth_smash", 0f);

        h.assertTrue(cast, "earth smash is part of the learned earth_fists family");
        h.assertTrue(foreign.isRemoved(), "another earthbender's rock in front must be shattered");
        h.assertFalse(mine.isRemoved(), "your own construct is not smashed");
        h.runAtTickTime(5, () -> {
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "a shattered rock drops nothing");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists")
    public static void earthFistsSmashBreaksOutOfBindings(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        ServerPlayer rival = EarthTestSupport.caster(h, 2.5, 5, 12.5, 0f, 0f);
        LivingEntity ally = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 7));
        LivingEntity myPrisoner = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 5, 8));
        h.runAtTickTime(2, () -> {
            EarthBindings.bind(caster, EarthBindings.Kind.ROCK_CUFFS, 200, rival);
            EarthBindings.bind(ally, EarthBindings.Kind.ROCK_CUFFS, 200, rival);
            EarthBindings.bind(myPrisoner, EarthBindings.Kind.ROCK_CUFFS, 200, caster);

            EarthTestSupport.cast(caster, "earth_fists_earth_smash", 0f);

            h.assertFalse(EarthBindings.isBound(caster), "earth smash must break the bender out of a binding");
            h.assertFalse(EarthBindings.isBound(ally), "earth is cancelled by earth: a rival's binding in front breaks");
            h.assertTrue(EarthBindings.isBound(myPrisoner), "the bender's own binding on a target is kept");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_fists", timeoutTicks = 80)
    public static void earthFistsConstructsOnlyKeepsTheGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        int dirtOnFloorBefore = EarthTestSupport.count(h, Blocks.DIRT, 5);

        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.CONSTRUCTS_ONLY,
                () -> EarthTestSupport.cast(caster, "earth_fists", 0f));

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.DIRT), "constructs_only must leave the ground intact");
        List<EarthBlockConstruct> rocks = EarthTestSupport.entities(h, EarthBlockConstruct.class);
        h.assertTrue(rocks.size() == 1 && !rocks.get(0).resolves(),
                "the player still sees a rock, and it will never become a block");
        h.runAtTickTime(60, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.DIRT, 5) == dirtOnFloorBefore,
                    "a phantom rock must not create a block where it lands");
            h.succeed();
        });
    }
}
```

- [ ] **Step 11: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +7.

Prove the guards can fail (break, red, restore, report):
- `earthFistsHitsTheWallFaceOnPositiveZ`: in `EarthTargets.bendableSource` return `hit.getBlockPos().relative(hit.getDirection())` for the aimed case → red.
- `earthFistsSmashShattersForeignRocksOnly`: change the filter to `c -> true` → red (own rock smashed).
- `earthFistsConstructsOnlyKeepsTheGround`: in `levitateAndPunch` delete `if (take.phantom()) rock.phantom();` → red at tick 60.

- [ ] **Step 12: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/EarthRules.java src/main/java/com/avatarbending/world/earth/EarthCastContext.java src/main/java/com/avatarbending/ability/earth/EarthAbility.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/java/com/avatarbending/ability/earth/EarthFists.java src/main/java/com/avatarbending/ability/earth/EarthFistsEarthSmash.java src/main/java/com/avatarbending/ability/Abilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/EarthTestSupport.java src/main/java/com/avatarbending/gametest/earth/EarthFistsGameTests.java src/test/java/com/avatarbending/core/earth/EarthRulesTest.java src/test/java/com/avatarbending/ability/earth/EarthFistsDefinitionTest.java
git commit -m "feat(earth): add the earth ability scaffold and Earth Fists with compression and earth smash

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 5: The cast hook — earth passives at cast time

Earth spec passives enforced at the moment of casting: **metal enclosure** ("fully surrounded by `unbendable` metal on all six sides: bending disabled. Metalbenders exempt — except in netherite (platinum), where no one bends"), **neutral jing** ("releasing an ability at full Jing grants a large bonus to damage, size and knockback ... abilities cost double while the player is fleeing"), Dai Li **surveyors' chains** (earth spec 6: "used specifically to inhibit other earthbenders' bending"), and **ground contact** chi regeneration (full regen only on natural ground). 3A owns the rules (`EarthChiConditions`, `JingMeter`); this task wires them into 1D's `AbilityCaster` through the smallest possible, element-agnostic seam.

**Ruling (hook seam):** instead of calling earth code from inside 1D's engine, `AbilityCaster` gains a generic `server.CastHook` list (cost multiplier / before / after execute). Earth registers one hook from common setup; water/air can register theirs later without touching `AbilityCaster` again. The engine change is ~15 lines, ledgered as a shared-file touch. Cost if wrong: a merge conflict with another element that edited the same lines differently.

**Ruling (fresh ground at cast):** the hook samples `EarthGroundSampler.sample(player)` at the cast instead of reading 3A's per-tick cache, so enclosure is judged on the exact moment of release (and works for GameTest players nothing ticks). Regeneration keeps using the cached `EarthPlayerTracker.ground`. Cost if wrong: one extra 6-neighbour sample per earth cast.

**Files:**
- Create: `src/main/java/com/avatarbending/server/CastHook.java`
- Modify (shared, engine): `src/main/java/com/avatarbending/server/AbilityCaster.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthCastHook.java`
- Modify (3A's file; add one overload): `src/main/java/com/avatarbending/world/earth/EarthChiSampler.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthSetup.java`
- Modify (shared, one line): `src/main/java/com/avatarbending/core/BenderCapability.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthCastHookGameTests.java`

**Interfaces:**
- Consumes: D5 `AbilityCaster.tryCast`; D10 regen line; A4 `EarthChiConditions.negated/regenMultiplier`; A6 `JingMeter.costMultiplier/releaseMultiplier/tick/full/fleeing`; A9 `EarthGroundSampler.sample`; A10 `EarthPlayerTracker.jing/ground`; A11 `EarthCastBus.fire/addListener`; E4 `SurveyorsChains.inhibited/bind`; Task 4 `EarthCastContext`.
- Produces: `CastHook` (`costMultiplier`, `beforeExecute`, `afterExecute`); `AbilityCaster.addHook(CastHook)`; `EarthCastHook.INSTANCE`, `install()`; `EarthChiSampler.regenMultiplier(ServerPlayer, BenderState)`; `EarthSetup` (MOD-bus common-setup installer, the place later tasks register status behaviours).

- [ ] **Step 1: Add the generic hook interface**

`src/main/java/com/avatarbending/server/CastHook.java`:

```java
package com.avatarbending.server;

import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderState;
import net.minecraft.server.level.ServerPlayer;

/**
 * Element-agnostic extension point in {@link AbilityCaster} (added by Plan 3B; ledgered engine
 * touch). An element registers one hook to apply its passives at cast time without the engine
 * importing element code. Hooks run on the server thread, in registration order.
 */
public interface CastHook {

    /**
     * Multiplier applied to the chi cost. Return 0 (or anything not &gt; 0, or non-finite) to
     * refuse the cast before any chi is spent or cooldown set.
     */
    default float costMultiplier(ServerPlayer player, BenderState state, ServerAbility ability) {
        return 1f;
    }

    /** After chi is spent and the cooldown set, immediately before {@code execute}. */
    default void beforeExecute(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {}

    /** Immediately after {@code execute}, even if it threw. */
    default void afterExecute(ServerPlayer player, BenderState state, ServerAbility ability) {}
}
```

- [ ] **Step 2: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthCastHookGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.world.earth.SurveyorsChains;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.world.earth.EarthCastBus;
import com.avatarbending.world.earth.EarthChiSampler;
import com.avatarbending.world.earth.EarthPlayerTracker;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.core.earth.EarthChiConditions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Plan 3B Task 5: EarthCastHook through the real AbilityCaster.tryCast. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthCastHookGameTests {
    private static final String EARTH_FISTS = "avatarbending:earth_fists";
    private static final Map<UUID, String> LAST_CAST = new ConcurrentHashMap<>();
    private static boolean listening;

    private EarthCastHookGameTests() {}

    private static synchronized void listenToBus() {
        if (listening) return;
        listening = true;
        EarthCastBus.addListener((p, id) -> LAST_CAST.put(p.getUUID(), id));
    }

    /** Encloses the 1x2 cell whose feet block is (x,y,z) on all six sides. */
    private static void enclose(GameTestHelper h, int x, int y, int z, Block block) {
        h.setBlock(x, y - 1, z, block);
        h.setBlock(x, y + 2, z, block);
        for (int dy = 0; dy <= 1; dy++) {
            h.setBlock(x - 1, y + dy, z, block);
            h.setBlock(x + 1, y + dy, z, block);
            h.setBlock(x, y + dy, z - 1, block);
            h.setBlock(x, y + dy, z + 1, block);
        }
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookMetalEnclosureRefuses(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.IRON_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        float chi = s.chi().get();
        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertFalse(cast, "a non-metalbender sealed in iron cannot bend");
        h.assertTrue(s.chi().get() == chi, "a refused cast spends no chi");
        h.assertTrue(s.cooldowns().isReady(EARTH_FISTS), "a refused cast sets no cooldown");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookMetalbenderIsExempt(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.IRON_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.learnRaw(caster, MasteryTier.MASTER, EARTH_FISTS, EarthWorldEdit.METALBENDING_ID);
        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertTrue(cast, "a metalbender is exempt from iron enclosure");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookPlatinumNegatesEveryone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.NETHERITE_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.learnRaw(caster, MasteryTier.MASTER, EARTH_FISTS, EarthWorldEdit.METALBENDING_ID);
        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertFalse(cast, "no one bends inside platinum (netherite), not even a metalbender");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookFleeingDoublesTheCost(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        JingMeter jing = EarthPlayerTracker.jing(caster);
        jing.tick(false, true);
        h.assertTrue(jing.fleeing(), "setup: the meter must register the flight");
        float chi = s.chi().get();
        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertTrue(cast, "a fleeing bender can still cast");
        float spent = chi - s.chi().get();
        h.assertTrue(Math.abs(spent - 12f) < 0.001f,
                "fleeing must double Earth Fists' 6 chi to 12, spent " + spent);
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook", timeoutTicks = 80)
    public static void earthHookFullJingBoostsTheRelease(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer plain = EarthTestSupport.caster(h, 3.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(plain, MasteryTier.NOVICE, "earth_fists");
        ServerPlayer patient = EarthTestSupport.caster(h, 12.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(patient, MasteryTier.NOVICE, "earth_fists");
        JingMeter jing = EarthPlayerTracker.jing(patient);
        for (int i = 0; i < 200_000 && !jing.full(); i++) jing.tick(true, false);
        h.assertTrue(jing.full(), "setup: standing still must fill the Jing meter");
        LivingEntity a = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 5, 10));
        LivingEntity b = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 10));
        float aStart = a.getHealth();
        float bStart = b.getHealth();

        EarthTestSupport.cast(plain, "earth_fists", 0f);
        EarthTestSupport.cast(patient, "earth_fists", 0f);

        h.assertFalse(jing.full(), "releasing an ability spends the full Jing");
        h.runAtTickTime(40, () -> {
            float plainDamage = aStart - a.getHealth();
            float jingDamage = bStart - b.getHealth();
            h.assertTrue(plainDamage > 0f, "setup: the plain punch must land");
            h.assertTrue(jingDamage > plainDamage,
                    "a release at full Jing must hit harder (plain " + plainDamage + ", jing " + jingDamage + ")");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookFiresTheCastBus(GameTestHelper h) {
        listenToBus();
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertTrue(EARTH_FISTS.equals(LAST_CAST.get(caster.getUUID())),
                "a successful earth cast must fire EarthCastBus with its id");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookSurveyorsChainsRefuse(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        SurveyorsChains.bind(caster);
        float chi = s.chi().get();
        boolean cast = EarthTestSupport.cast(caster, "earth_fists", 0f);
        h.assertFalse(cast, "surveyors' chains inhibit earthbending");
        h.assertTrue(s.chi().get() == chi, "an inhibited cast spends nothing");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthHookLeavesOtherElementsAlone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        enclose(h, 8, 5, 8, Blocks.IRON_BLOCK);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        BenderState s = EarthTestSupport.state(caster);
        s.forceElement(Element.FIRE);
        s.setTier(MasteryTier.NOVICE);
        s.learn("avatarbending:fire_fists", Element.FIRE, MasteryTier.NOVICE);
        // Fire Fists is a travelling fireball since 1D FF-P: keep it out of neighbouring tests (1D M2).
        com.avatarbending.gametest.AbilityGameTestSupport.containProjectilesOf(h, caster);
        boolean cast = AbilityCaster.tryCast(caster, s, "avatarbending:fire_fists", 0f);
        h.assertTrue(cast, "a firebender in an iron box is not affected by earth's metal enclosure");
        h.assertTrue(EarthChiSampler.regenMultiplier(caster, s) == 1.0f,
                "non-earth chi regeneration is untouched by the earth sampler");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_cast_hook")
    public static void earthChiSamplerUsesTheTrackedGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_fists");
        float expected = EarthChiConditions.regenMultiplier(EarthPlayerTracker.ground(caster));
        h.assertTrue(EarthChiSampler.regenMultiplier(caster, s) == expected,
                "earth regen must be EarthChiConditions.regenMultiplier of the tracked ground");
        h.succeed();
    }
}
```

- [ ] **Step 3: Run them to make sure they fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: FAIL — compilation error: `EarthChiSampler.regenMultiplier(ServerPlayer, BenderState)` does not exist (3A's class has only the one-argument form; after the overload exists and before the hook is installed, the enclosure/fleeing/jing/bus/chains tests fail on their assertions).

- [ ] **Step 4: Add the hook seam to `AbilityCaster` (engine; smallest change)**

In `src/main/java/com/avatarbending/server/AbilityCaster.java`:

(a) Add inside the class, above `tryCast`:

```java
    /** Element cast hooks (Plan 3B; see {@link CastHook}). */
    private static final java.util.List<CastHook> HOOKS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Registers an element's cast hook; registering the same hook twice is a no-op. */
    public static void addHook(CastHook hook) {
        if (!HOOKS.contains(hook)) HOOKS.add(hook);
    }
```

(b) Replace the merged spend line (3B-T1 row D5: `if (!state.chi().spend(CastRules.chiCost(ability, charge))) return false;`) with:

```java
        float costMultiplier = 1f;
        for (CastHook hook : HOOKS) {
            float m = hook.costMultiplier(player, state, ability);
            if (!(m > 0f) || !Float.isFinite(m)) return false;
            costMultiplier *= m;
        }
        if (!state.chi().spend(CastRules.chiCost(ability, charge) * costMultiplier)) return false;
```

(c) The merged `execute` already sits in `AnimationSync.openCast(player); try { ... } finally { AnimationSync.closeCast(player); }` (Plan 1C cast window). Keep that and add the hooks INSIDE it, keeping the `execute` argument exactly as it is:

```java
        AnimationSync.openCast(player);
        try {
            for (CastHook hook : HOOKS) hook.beforeExecute(player, state, ability, charge);
            ability.execute(new AbilityContext(player, state, charge,
                    new ResourceLocation(ability.id())));
        } finally {
            for (CastHook hook : HOOKS) hook.afterExecute(player, state, ability);
            AnimationSync.closeCast(player);
        }
```

If the local variable names in the merged `tryCast` differ (e.g. `clamped` instead of `charge`), use the real names — behaviour must be exactly: hooks can refuse before the spend; cost multiplied; before/after around execute. Ledger: `Shared-file touch: server/AbilityCaster.java — CastHook list + 3 call sites — 3B Task 5`.

- [ ] **Step 5: Implement the earth hook, the regen sampler and the setup installer**

`src/main/java/com/avatarbending/world/earth/EarthCastHook.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.world.earth.SurveyorsChains;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.server.CastHook;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth's cast-time passives (earth spec 3 passives table):
 * <ul>
 *   <li><b>Metal enclosure</b> — sealed in metal on all six sides, the cast is refused (nothing
 *       spent); metalbenders exempt, except in platinum/netherite. Rule: 3A's
 *       {@code EarthChiConditions.negated}.</li>
 *   <li><b>Surveyors' chains</b> — the Dai Li's chains inhibit earthbending (3D).</li>
 *   <li><b>Neutral jing</b> — cost doubles while fleeing; a release at full Jing consumes the
 *       meter's bonus into {@link EarthCastContext} for the ability to scale damage, size and
 *       knockback; every successful cast fires {@link EarthCastBus} (3A interrupts the meter).</li>
 * </ul>
 * Non-earth abilities pass through untouched.
 */
public final class EarthCastHook implements CastHook {
    public static final EarthCastHook INSTANCE = new EarthCastHook();

    private EarthCastHook() {}

    public static void install() {
        AbilityCaster.addHook(INSTANCE);
    }

    @Override
    public float costMultiplier(ServerPlayer player, BenderState state, ServerAbility ability) {
        if (ability.element() != Element.EARTH) return 1f;
        EarthGround ground = EarthGroundSampler.sample(player);
        if (EarthChiConditions.negated(ground)) {
            tell(player, "message.avatarbending.earth.negated");
            return 0f;
        }
        if (SurveyorsChains.inhibited(player)) {
            tell(player, "message.avatarbending.earth.inhibited");
            return 0f;
        }
        return EarthPlayerTracker.jing(player).costMultiplier();
    }

    @Override
    public void beforeExecute(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {
        if (ability.element() != Element.EARTH) return;
        float release = EarthPlayerTracker.jing(player).releaseMultiplier();
        EarthCastContext.begin(player, new EarthCastContext.Cast(release, EarthGroundSampler.sample(player)));
    }

    @Override
    public void afterExecute(ServerPlayer player, BenderState state, ServerAbility ability) {
        if (ability.element() != Element.EARTH) return;
        EarthCastContext.end(player);
        EarthCastBus.fire(player, ability.id());
    }

    private static void tell(ServerPlayer player, String key) {
        if (player.connection != null) player.displayClientMessage(Component.translatable(key), true);
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthChiSampler.java` is **3A's** class (3A Task 5: `regenMultiplier/rangeMultiplier/negated/seismic/maxChiBonus(ServerPlayer)`). This is 3A cross-plan request 3: do not create a second class; add this overload inside it, plus the imports `com.avatarbending.core.BenderState` and `com.avatarbending.core.Element`:

```java
    /**
     * Earth's chi-regeneration multiplier for {@code BenderCapability}'s per-tick regen line (earth
     * spec passives "Ground contact", "Bare feet", "Spring"): 3A's {@code EarthChiConditions} over
     * the ground {@code EarthPlayerTracker} caches each tick (no fresh 6-neighbour sample per tick).
     * Exactly 1.0 for every other element. Added by Plan 3B Task 5.
     */
    public static float regenMultiplier(ServerPlayer player, BenderState state) {
        if (state.getElement() != Element.EARTH) return 1.0f;
        return EarthChiConditions.regenMultiplier(EarthPlayerTracker.ground(player));
    }
```

`src/main/java/com/avatarbending/world/earth/EarthSetup.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Plan 3B common setup, self-registered on the MOD bus (no edit to AvatarBending.java): installs
 * the earth cast hook and registers the status behaviours later tasks add.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EarthSetup {
    private EarthSetup() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(EarthSetup::install);
    }

    private static void install() {
        EarthCastHook.install();
    }
}
```

(If Task 1 row A11 found that 3A does not interrupt the meter itself, add as the last line of `install()`: `EarthCastBus.addListener((p, id) -> EarthPlayerTracker.jing(p).interrupt());`.)

- [ ] **Step 6: Earth regeneration (shared file, one line)**

In `src/main/java/com/avatarbending/core/BenderCapability.java`, `tickPlayer`, replace

```java
            state.chi().tick(0.25f, 1.0f); // element multipliers arrive with Task 8's conditions
```

with

```java
            state.chi().tick(0.25f, com.avatarbending.world.earth.EarthChiSampler.regenMultiplier(player, state));
```

(If 1D Task 4's FIRE branch is present, change only the `else` branch's `state.chi().tick(0.25f, 1.0f);`.) Ledger: `Shared-file touch: core/BenderCapability.java regen line — 3B Task 5`.

- [ ] **Step 7: Lang**

```json
  "message.avatarbending.earth.negated": "The earth does not answer: you are sealed in metal",
  "message.avatarbending.earth.inhibited": "Surveyors' chains bind your earthbending"
```

- [ ] **Step 8: Run all tests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --console=plain`
Expected: PASS.

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +9. Every earlier GameTest (fire included) still passes — the hook is inert for fire.

Prove the guards can fail (break, red, restore, report):
- `earthHookMetalEnclosureRefuses`: comment out `EarthCastHook.install();` in `EarthSetup` → red (and fleeing/jing/bus/chains go red too).
- `earthHookFleeingDoublesTheCost`: in `AbilityCaster` drop `* costMultiplier` from the cost line → red.
- `earthHookFullJingBoostsTheRelease`: in `EarthCastHook.beforeExecute` pass `1f` instead of `release` → red.
- `earthHookLeavesOtherElementsAlone`: delete the `if (ability.element() != Element.EARTH) return 1f;` guard → red.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/server/CastHook.java src/main/java/com/avatarbending/server/AbilityCaster.java src/main/java/com/avatarbending/world/earth/EarthCastHook.java src/main/java/com/avatarbending/world/earth/EarthChiSampler.java src/main/java/com/avatarbending/world/earth/EarthSetup.java src/main/java/com/avatarbending/core/BenderCapability.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/EarthCastHookGameTests.java
git commit -m "feat(earth): enforce metal enclosure, surveyors' chains and neutral jing at cast time

Adds a generic CastHook seam to AbilityCaster (engine touch) and the earth hook:
negated/inhibited casts are refused before any spend, fleeing doubles the cost,
a full-Jing release scales the ability, and EarthCastBus fires. Earth chi regen
uses EarthChiConditions over the tracked ground.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 6: Rock Column (#2) and earth pulses into the chute system

Earth spec ability 2, **Rock Column** — canon *rock column*, *ground shift*. L: force a column of rock up under the target. Hold: a running **stream of small ruts and protrusions** racing along the ground toward them. R: *ground shift* — slide the ground itself sideways to shove and disorient. Earth spec 4 (Omashu delivery chutes) + P-19: a **Rock Column** at a marked loading pad drives the cart uphill — any ability striking a block first offers it to `EarthPulses.deliver`.

**Ruling (columns out of walls):** a column raised at a block (no living target on the aim) grows out of that block's hit face — straight up from floors, horizontally out of walls, down from ceilings. Canon columns erupt from any earthen surface; the face rule also keeps the +X/+Z hit-face regression covered. Cost if wrong: restrict to UP only.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/earth/RockColumn.java`
- Create: `src/main/java/com/avatarbending/ability/earth/RockColumnGroundShift.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/RockColumnGameTests.java`
- Test: `src/test/java/com/avatarbending/ability/earth/RockColumnDefinitionTest.java`

**Interfaces:**
- Consumes: D3 `raycastEntity`, `raycastBlock`, `cone`; A12 `EarthPulses.deliver`, `EarthPulseKind.RAISE`; C1 `EarthBlocks.CHUTE_LIFT_PAD`; C3 `ChuteLiftPadBlock.FACING`; Tasks 2-5.
- Produces: `avatarbending:rock_column` (NOVICE, 8 chi, 20 t), `avatarbending:rock_column_ground_shift` (NOVICE, MODIFIER, 10 chi, 40 t).

- [ ] **Step 1: Write the failing definition test**

`src/test/java/com/avatarbending/ability/earth/RockColumnDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RockColumnDefinitionTest {
    @Test
    void rockColumnFamilyIsRegistered() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:rock_column").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.NOVICE, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        Ability shift = Abilities.REGISTRY.get("avatarbending:rock_column_ground_shift").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, shift.variant());
        assertEquals("avatarbending:rock_column", shift.family());
        assertEquals(MasteryTier.NOVICE, shift.requiredTier());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*RockColumnDefinitionTest*" --console=plain`
Expected: FAIL (`NoSuchElementException` — not registered).

- [ ] **Step 2: Implement Rock Column**

`src/main/java/com/avatarbending/ability/earth/RockColumn.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Earth spec ability 2, <b>Rock Column</b> — canon <i>rock column</i>. L: a real column of the
 * ground under the target rises (and stays), launching them. With no living target the column
 * grows out of the aimed block's face — floors, walls, ceilings — and a loading pad in the
 * Omashu chutes receives it as an earth pulse (P-19, earth spec 4). Hold: a running
 * <b>stream of small ruts and protrusions</b> racing along the ground toward the target
 * (permanent bumps).
 *
 * <p>Animation reference (P-3): Drop into a low bow stance and drive one fist upward from the
 * floor in a rising uppercut, chest opening. The stream version is a sustained forward press on
 * a stepping advance, palm down, skimming.
 */
public class RockColumn extends EarthAbility {
    static final double RANGE = 16.0;
    static final int CAP = 24;
    static final float COLUMN_DAMAGE = 3f;
    static final float RUT_DAMAGE = 2f;

    public RockColumn() {
        super("rock_column", "rock_column", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 8f, 20);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        double range = EarthCastContext.range(player, RANGE);
        LivingEntity target = Targeting.raycastEntity(player, range);
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 1.0f);
        if (EarthRules.held(ctx.charge())) {
            rutStream(player, level, target, ctx.charge(), release);
            return;
        }
        int height = EarthRules.columnHeight(release);
        if (target != null) {
            columnUnder(player, level, target, height, release);
            return;
        }
        BlockHitResult hit = Targeting.raycastBlock(player, range);
        if (hit.getType() != HitResult.Type.BLOCK) return;
        if (EarthPulses.deliver(level, hit.getBlockPos(), player, EarthPulseKind.RAISE)) return;
        BlockState surfaceState = level.getBlockState(hit.getBlockPos());
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), CAP)) {
            int got = s.raise(hit.getBlockPos(), hit.getDirection(), height);
            if (got > 0) {
                EarthParticles.dust(level, Vec3.atCenterOf(hit.getBlockPos().relative(hit.getDirection())), surfaceState, 12, 0.5);
            } else if (s.lastOutcome() == EarthEditSession.Outcome.DEGRADED) {
                heave(level, player, hit.getBlockPos().relative(hit.getDirection()), surfaceState, height);
            }
        }
    }

    private void columnUnder(ServerPlayer player, ServerLevel level, LivingEntity target, int height, float release) {
        BlockPos ground = EarthTargets.groundUnder(target, 4);
        if (ground == null) return;
        BlockState groundState = level.getBlockState(ground);
        int got;
        boolean degraded;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), CAP)) {
            got = s.raise(ground, Direction.UP, height);
            degraded = got == 0 && s.lastOutcome() == EarthEditSession.Outcome.DEGRADED;
        }
        if (got > 0) {
            target.teleportTo(target.getX(), target.getY() + got, target.getZ());
            EarthParticles.dust(level, Vec3.atCenterOf(ground.above()), groundState, 16, 0.6);
        } else if (degraded) {
            heave(level, player, ground.above(), groundState, height);
        }
        target.hurt(EarthDamage.source(player), EarthRules.scaled(COLUMN_DAMAGE, release));
        target.setDeltaMovement(target.getDeltaMovement().add(0, 0.45 + 0.1 * Math.max(got, 2), 0));
        target.hurtMarked = true;
    }

    /** Construct-only degrade: a rock heaves up and crumbles; nothing was taken from the floor. */
    private void heave(ServerLevel level, ServerPlayer player, BlockPos at, BlockState state, int height) {
        EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player, Vec3.atBottomCenterOf(at),
                state, id(), 40).phantom().rise(Math.max(1, height * 4), 0);
    }

    private void rutStream(ServerPlayer player, ServerLevel level, @Nullable LivingEntity target,
                           float charge, float release) {
        int steps = EarthRules.rutSteps(charge, release);
        Vec3 start = player.position();
        Vec3 dir;
        if (target != null) {
            Vec3 to = target.position().subtract(start);
            dir = new Vec3(to.x, 0, to.z).lengthSqr() < 1.0E-4 ? EarthTargets.horizontalLook(player)
                    : new Vec3(to.x, 0, to.z).normalize();
        } else {
            dir = EarthTargets.horizontalLook(player);
        }
        Set<UUID> struck = new HashSet<>();
        float damage = EarthRules.scaled(RUT_DAMAGE, release);
        for (int i = 1; i <= steps; i++) {
            final int step = i + 1;
            EarthScheduler.schedule(level, 2 * i, () -> {
                BlockPos column = BlockPos.containing(start.x + dir.x * step, start.y + 0.5, start.z + dir.z * step);
                BlockPos ground = EarthTargets.groundBelow(level, column, 3);
                if (ground == null) return;
                BlockState state = level.getBlockState(ground);
                int got;
                try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 3)) {
                    got = s.raise(ground, Direction.UP, 1);
                }
                EarthParticles.dust(level, Vec3.atCenterOf(ground.above()), state, 6, 0.4);
                AABB box = new AABB(ground.above()).inflate(0.3, 1.0, 0.3);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != player && e.isAlive())) {
                    if (!struck.add(e.getUUID())) continue;
                    if (got > 0) e.teleportTo(e.getX(), e.getY() + got, e.getZ());
                    e.hurt(EarthDamage.source(player), damage);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.45, 0));
                    e.hurtMarked = true;
                }
            });
        }
    }
}
```

`src/main/java/com/avatarbending/ability/earth/RockColumnGroundShift.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Rock Column's R modifier — canon <i>ground shift</i>: slide the ground itself sideways to shove
 * and disorient. Each target in front is shoved to the bender's right and confused, and the
 * surface block under it really slides one block across (and stays).
 *
 * <p>Animation reference (P-3): a flat sweeping palm across the body at hip height.
 */
public class RockColumnGroundShift extends EarthAbility {
    static final double RANGE = 6.0;
    static final double HALF_ANGLE = 40.0;
    static final int CAP = 8;

    public RockColumnGroundShift() {
        super("rock_column_ground_shift", "rock_column", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 10f, 40);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        Direction right = player.getDirection().getClockWise();
        Vec3 push = new Vec3(right.getStepX(), 0, right.getStepZ()).scale(1.1 * release).add(0, 0.2, 0);
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), CAP)) {
            for (LivingEntity t : Targeting.cone(player, EarthCastContext.range(player, RANGE), HALF_ANGLE)) {
                BlockPos ground = EarthTargets.groundUnder(t, 2);
                if (ground != null) {
                    EarthParticles.dust(level, Vec3.atCenterOf(ground.above()), level.getBlockState(ground), 8, 0.5);
                    s.move(ground, ground.relative(right).above(), Direction.UP);
                }
                t.setDeltaMovement(t.getDeltaMovement().add(push));
                t.hurtMarked = true;
                t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
            }
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "loop", 0.9f, 1.0f);
    }
}
```

- [ ] **Step 3: Register and add lang**

Append to `EarthAbilities.register`:

```java
        registry.register(new RockColumn());
        registry.register(new RockColumnGroundShift());
```

Lang:

```json
  "ability.avatarbending.rock_column": "Rock Column",
  "ability.avatarbending.rock_column_ground_shift": "Rock Column: Ground Shift"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*RockColumnDefinitionTest*" --console=plain`
Expected: PASS.

- [ ] **Step 4: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/RockColumnGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.ChuteLiftPadBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 6: Rock Column (#2) and the chute-pad earth pulse. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class RockColumnGameTests {

    private RockColumnGameTests() {}

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 100)
    public static void rockColumnRaisesUnderTheTargetAndStays(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float start = husk.getHealth();

        h.assertTrue(EarthTestSupport.cast(caster, "rock_column", 0f), "cast accepted");

        h.assertTrue(husk.getHealth() < start, "the column must hurt the target");
        h.assertTrue(husk.getLastDamageSource().is(EarthDamage.EARTH_BENDING)
                && !husk.getLastDamageSource().is(DamageTypeTags.IS_PROJECTILE), "a column is a blunt earth blow");
        h.runAtTickTime(60, () -> {
            for (int y = 5; y <= 7; y++) {
                h.assertTrue(EarthTestSupport.at(h, 8, y, 10).is(Blocks.STONE),
                        "the real column must stand at y=" + y + " under where the target was, 60 ticks later");
            }
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing may drop");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column")
    public static void rockColumnGrowsOutOfAWallFace(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 9; y++) {
                for (int z = 11; z <= 15; z++) h.setBlock(x, y, z, Blocks.STONE);
            }
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");

        EarthTestSupport.cast(caster, "rock_column", 0f);

        for (int z = 8; z <= 10; z++) {
            h.assertTrue(EarthTestSupport.at(h, 8, 6, z).is(Blocks.STONE),
                    "aimed at a wall on +Z the column must grow out of its face toward the bender (z=" + z + ")");
        }
        h.assertTrue(EarthTestSupport.at(h, 8, 6, 7).isAir(), "the column is exactly 3 long");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 80)
    public static void rockColumnRutStreamRacesForward(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");

        EarthTestSupport.cast(caster, "rock_column", 1f);

        h.runAtTickTime(4, () -> h.assertTrue(EarthTestSupport.at(h, 8, 5, 12).isAir(),
                "the stream races: far protrusions must not exist yet"));
        h.runAtTickTime(40, () -> {
            int bumps = 0;
            for (int z = 4; z <= 14; z++) if (EarthTestSupport.at(h, 8, 5, z).is(Blocks.STONE)) bumps++;
            h.assertTrue(bumps >= 8, "a held Rock Column must leave a line of permanent ruts, found " + bumps);
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing may drop");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column")
    public static void rockColumnGroundShiftShovesSideways(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "rock_column_ground_shift", 0f);
            h.assertTrue(husk.getDeltaMovement().x < -0.5,
                    "facing +Z the bender's right is -X: the target must be shoved that way, got " + husk.getDeltaMovement());
            h.assertTrue(husk.hasEffect(MobEffects.CONFUSION), "ground shift disorients");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 6).isAir() && EarthTestSupport.at(h, 7, 5, 6).is(Blocks.STONE),
                    "the ground under the target must really slide one block to the right");
            h.succeed();
        });
    }

    // 3B-T1 (P-25/P-29): DEFERRED until Plan 3C lands. EarthBlocks.CHUTE_LIFT_PAD and
    // ChuteLiftPadBlock do not exist in this branch yet: do NOT write this test (nor its
    // ChuteLiftPadBlock/EarthBlocks imports) now; whoever merges 3C adds it verbatim from here.
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 40)
    public static void rockColumnAtAChutePadLaunchesTheCart(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 4, 8, EarthBlocks.CHUTE_LIFT_PAD.get().defaultBlockState()
                .setValue(ChuteLiftPadBlock.FACING, Direction.SOUTH));
        h.setBlock(8, 5, 8, Blocks.RAIL);
        AbstractMinecart cart = h.spawn(EntityType.MINECART, new Vec3(8.5, 5.1, 8.5));
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 5.5, 0f, 28f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");
        Vec3 before = cart.position();

        EarthTestSupport.cast(caster, "rock_column", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).is(Blocks.RAIL), "the pad takes the pulse; no column is raised");
        h.runAtTickTime(10, () -> {
            h.assertTrue(cart.position().distanceTo(before) > 0.3 || cart.getDeltaMovement().horizontalDistance() > 0.05,
                    "a Rock Column at a chute loading pad must launch the cart (P-19)");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column")
    public static void rockColumnDegradesUnderConstructsOnly(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float start = husk.getHealth();

        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.CONSTRUCTS_ONLY,
                () -> EarthTestSupport.cast(caster, "rock_column", 0f));

        h.assertTrue(EarthTestSupport.at(h, 8, 5, 10).isAir(), "constructs_only: no real column");
        h.assertTrue(husk.getHealth() < start, "the target is still struck");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).stream().anyMatch(c -> !c.resolves()),
                "the player still sees the rock heave (a phantom construct)");
        h.succeed();
    }
}
```

- [ ] **Step 5: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +6.

Prove the guards can fail: `rockColumnGrowsOutOfAWallFace` — pass `Direction.UP` instead of `hit.getDirection()` → red; `rockColumnAtAChutePadLaunchesTheCart` — delete the `EarthPulses.deliver` line → red (a column rises instead) (DEFERRED until 3C, see the test comment: skip this break and expect one GameTest fewer); `rockColumnRutStreamRacesForward` — schedule every step at delay 1 → red at tick 4.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/ability/earth/RockColumn.java src/main/java/com/avatarbending/ability/earth/RockColumnGroundShift.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/RockColumnGameTests.java src/test/java/com/avatarbending/ability/earth/RockColumnDefinitionTest.java
git commit -m "feat(earth): add Rock Column with rut stream, ground shift and chute-pad pulses

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 7: Earth Wall (#3) — wall, rock shield, earth shelter, and bending-keyed gates

Earth spec ability 3, **Earth Wall** — canon *earth wall*, *rock shield*, *earth shelter*. L: raise a wall between you and your aim. Hold: taller and wider. R: **rock shield** — a levitated slab that tracks your look direction and can be hurled for retaliation. Shift: **earth shelter**, an instant dome for cover or to sleep in (Toph's travel shelters). Earth spec 4 + P-19: an earthbender opens the town's earthbent gate "with **Earth Wall** aimed at it" — the wall's aim is offered to `EarthPulses.deliver(..., WALL)` first.

**Ruling (conservation):** walls are raised columns (material moves up out of the ground). The shelter's shell is built from real blocks taken from 2-4 blocks beneath its own footprint (hidden voids, the floor layer stays), so no earth is conjured from nothing and a dome cannot be mined for free stone. Cost if wrong: an easier, less honest dome.

**Ruling (shield recast):** casting Rock Shield while your shield is up hurls it (the spec's "can be hurled for retaliation"); its cooldown is therefore short (10 ticks). Cost if wrong: one number.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/ShelterShape.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthWall.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthWallRockShield.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthWallEarthShelter.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthWallGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/ShelterShapeTest.java`
- Test: `src/test/java/com/avatarbending/ability/earth/EarthWallDefinitionTest.java`

**Interfaces:**
- Consumes: A12 `EarthPulseKind.WALL`; C1 `EarthBlocks.EARTHBENT_GATE`; C2 `EarthbentGateBlock.OPEN`; Tasks 2-5.
- Produces: `ShelterShape.shell(int radius) -> List<int[]>` (dx, dy, dz from the feet block, bottom-up); ids `avatarbending:earth_wall` (NOVICE, 10 chi, 40 t), `avatarbending:earth_wall_rock_shield` (NOVICE, MODIFIER, 8 chi, 10 t), `avatarbending:earth_wall_earth_shelter` (NOVICE, SHIFT, 14 chi, 100 t).

- [ ] **Step 1: Write the failing pure and definition tests**

`src/test/java/com/avatarbending/core/earth/ShelterShapeTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ShelterShapeTest {

    private static Set<String> keys(List<int[]> cells) {
        Set<String> s = new HashSet<>();
        for (int[] c : cells) s.add(c[0] + "," + c[1] + "," + c[2]);
        return s;
    }

    @Test
    void theBenderFitsInsideStanding() {
        Set<String> shell = keys(ShelterShape.shell(2));
        assertFalse(shell.contains("0,0,0"), "feet cell must be open");
        assertFalse(shell.contains("0,1,0"), "head cell must be open");
        assertTrue(shell.contains("0,2,0"), "the roof is right above the head");
    }

    @Test
    void nothingIsBelowTheGround() {
        for (int[] c : ShelterShape.shell(2)) assertTrue(c[1] >= 0);
    }

    @Test
    void cellsAreOrderedBottomUp() {
        List<int[]> cells = ShelterShape.shell(2);
        for (int i = 1; i < cells.size(); i++) assertTrue(cells.get(i)[1] >= cells.get(i - 1)[1]);
    }

    @Test
    void theDomeIsClosed() {
        int r = 2;
        Set<String> shell = keys(ShelterShape.shell(r));
        Deque<int[]> open = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        open.add(new int[]{0, 0, 0});
        seen.add("0,0,0");
        int[][] steps = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!open.isEmpty()) {
            int[] c = open.poll();
            assertTrue(Math.abs(c[0]) <= r + 1 && Math.abs(c[2]) <= r + 1 && c[1] <= r + 1,
                    "air inside the dome leaks out at " + c[0] + "," + c[1] + "," + c[2]);
            for (int[] s : steps) {
                int[] n = {c[0] + s[0], c[1] + s[1], c[2] + s[2]};
                if (n[1] < 0) continue; // the ground
                String k = n[0] + "," + n[1] + "," + n[2];
                if (shell.contains(k) || !seen.add(k)) continue;
                open.add(n);
            }
        }
    }
}
```

`src/test/java/com/avatarbending/ability/earth/EarthWallDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthWallDefinitionTest {
    @Test
    void earthWallFamilyHasShieldAndShelter() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:earth_wall").orElseThrow();
        assertEquals(MasteryTier.NOVICE, root.requiredTier());
        Ability shield = Abilities.REGISTRY.get("avatarbending:earth_wall_rock_shield").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, shield.variant());
        assertEquals("avatarbending:earth_wall", shield.family());
        Ability shelter = Abilities.REGISTRY.get("avatarbending:earth_wall_earth_shelter").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, shelter.variant());
        assertEquals("avatarbending:earth_wall", shelter.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*ShelterShapeTest*" --tests "*EarthWallDefinitionTest*" --console=plain`
Expected: FAIL (missing classes).

- [ ] **Step 2: Implement `ShelterShape`**

`src/main/java/com/avatarbending/core/earth/ShelterShape.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry of the earth shelter (earth spec #3: "an instant dome for cover or to sleep in";
 * Toph's travel shelters): the integer cells whose distance from the bender's feet block lies in
 * [r - 0.5, r + 0.5), at or above ground level, ordered bottom-up so the dome is built from the
 * ground like a real one. For r = 2 the feet and head cells stay open and the roof sits right
 * above the head; the shell is closed to 6-connected air.
 */
public final class ShelterShape {
    private ShelterShape() {}

    public static List<int[]> shell(int radius) {
        List<int[]> out = new ArrayList<>();
        double inner = radius - 0.5;
        double outer = radius + 0.5;
        for (int dy = 0; dy <= radius + 1; dy++) {
            for (int dx = -radius - 1; dx <= radius + 1; dx++) {
                for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d >= inner && d < outer) out.add(new int[]{dx, dy, dz});
                }
            }
        }
        return out;
    }
}
```

- [ ] **Step 3: Implement the three Earth Wall classes**

`src/main/java/com/avatarbending/ability/earth/EarthWall.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Earth spec ability 3, <b>Earth Wall</b> — canon <i>earth wall</i>. L: a real wall rises out of
 * the ground three blocks ahead, across the line of sight (3 wide x 2 tall); hold: taller and
 * wider (5 x 4); full Jing up to 7 x 5. Aimed at an earthbent gate or palace door, the wall's
 * pulse opens it instead (earth spec 4, P-19: gates "opened by earthbending, or not at all").
 *
 * <p>Animation reference (P-3): Both forearms rise from crossed-low to chest height, palms out, in
 * a hard double bridge — the classic Hung Gar "iron bridge" block.
 */
public class EarthWall extends EarthAbility {
    static final double RANGE = 12.0;
    static final int CAP = 80;
    static final int DISTANCE = 3;

    public EarthWall() {
        super("earth_wall", "earth_wall", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 10f, 40);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        BlockHitResult hit = Targeting.raycastBlock(player, EarthCastContext.range(player, RANGE));
        if (hit.getType() == HitResult.Type.BLOCK
                && EarthPulses.deliver(level, hit.getBlockPos(), player, EarthPulseKind.WALL)) {
            EarthSoundCues.play(level, Vec3.atCenterOf(hit.getBlockPos()), familyPath(), "impact", 1.0f, 0.8f);
            return;
        }
        int width = EarthRules.wallWidth(ctx.charge(), release);
        int height = EarthRules.wallHeight(ctx.charge(), release);
        Vec3 ahead = player.position().add(EarthTargets.horizontalLook(player).scale(DISTANCE));
        Direction along = player.getDirection().getClockWise();
        BlockPos centre = EarthTargets.groundBelow(level, BlockPos.containing(ahead.x, ahead.y + 1, ahead.z), 4);
        if (centre == null) return;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), CAP)) {
            for (int i = -(width / 2); i <= width / 2; i++) {
                BlockPos col = EarthTargets.groundBelow(level, centre.relative(along, i).above(2), 4);
                if (col == null) continue;
                if (s.raise(col, Direction.UP, height) > 0) {
                    EarthParticles.dust(level, Vec3.atCenterOf(col.above()), level.getBlockState(col.above()), 6, 0.4);
                }
            }
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 0.9f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthWallRockShield.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Earth Wall's R modifier — canon <i>rock shield</i>: a slab lifted from the ground hovers in front
 * of the bender, tracking the look direction and stopping projectiles; cast again to hurl it for
 * retaliation. When it expires it falls and becomes a block again.
 *
 * <p>Animation reference (P-3): one palm up and forward, the other cocked at the hip to throw.
 */
public class EarthWallRockShield extends EarthAbility {
    static final double SEARCH = 6.0;
    static final float HURL_DAMAGE = 6f;
    static final int SHIELD_LIFE = 400;

    public EarthWallRockShield() {
        super("earth_wall_rock_shield", "earth_wall", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 8f, 10);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        EarthBlockConstruct held = level.getEntitiesOfClass(EarthBlockConstruct.class,
                        player.getBoundingBox().inflate(SEARCH),
                        c -> c.ownedBy(player) && c.mode() == EarthBlockConstruct.Mode.SHIELD)
                .stream().findFirst().orElse(null);
        if (held != null) {
            held.hurl(player.getLookAngle().scale(1.6), EarthRules.scaled(HURL_DAMAGE, release), release, 100);
            EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 1.1f);
            return;
        }
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
            BlockPos source = EarthTargets.bendableSource(player, s, 5.0);
            if (source == null) return;
            EarthEditSession.Take take = s.take(source, Direction.UP);
            if (!take.construct()) return;
            EarthBlockConstruct shield = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                    Vec3.atBottomCenterOf(source), take.state(), id(), SHIELD_LIFE).shield();
            if (take.phantom()) shield.phantom();
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.9f, 1.0f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthWallEarthShelter.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.ShelterShape;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Earth Wall's shift variant — canon <i>earth shelter</i>: an instant closed dome of real earth
 * around the bender, for cover or to sleep in (Toph's travel shelters). Built bottom-up from
 * blocks drawn out of the ground 2-4 blocks beneath its own footprint, so the floor stays and no
 * stone is conjured. It stays until someone bends or breaks it.
 *
 * <p>Animation reference (P-3): a two-handed upward-and-over gather, ending in a crouch.
 */
public class EarthWallEarthShelter extends EarthAbility {
    static final int RADIUS = 2;
    static final int CAP = 160;

    public EarthWallEarthShelter() {
        super("earth_wall_earth_shelter", "earth_wall", AbilityVariant.SHIFT, MasteryTier.NOVICE, 14f, 100);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), CAP)) {
            Deque<BlockPos> sources = new ArrayDeque<>();
            for (int depth = 2; depth <= 4; depth++) {
                for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                    for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                        BlockPos p = feet.offset(dx, -1 - depth, dz);
                        if (s.canBend(p)) sources.add(p);
                    }
                }
            }
            for (int[] o : ShelterShape.shell(RADIUS)) {
                BlockPos cell = feet.offset(o[0], o[1], o[2]);
                if (!s.isPlaceable(cell)) continue;
                BlockPos src = sources.pollFirst();
                if (src == null || !s.writesAllowed()) break;
                EarthEditSession.Take take = s.take(src, Direction.UP);
                if (take.outcome() != EarthEditSession.Outcome.EDITED) continue;
                if (s.place(cell, take.state(), Direction.UP) != EarthEditSession.Outcome.EDITED) {
                    s.place(src, take.state(), Direction.UP); // put the earth back where it came from
                }
            }
        }
        EarthParticles.dust(level, player.position(), level.getBlockState(feet.below()), 16, 1.5);
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 0.7f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new EarthWall());
        registry.register(new EarthWallRockShield());
        registry.register(new EarthWallEarthShelter());
```

Lang:

```json
  "ability.avatarbending.earth_wall": "Earth Wall",
  "ability.avatarbending.earth_wall_rock_shield": "Earth Wall: Rock Shield",
  "ability.avatarbending.earth_wall_earth_shelter": "Earth Wall: Earth Shelter"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*ShelterShapeTest*" --tests "*EarthWallDefinitionTest*" --console=plain`
Expected: PASS (4 + 1). Prove `theDomeIsClosed` can fail: change `d >= inner && d < outer` to `d >= inner && d < outer - 0.3` → red; restore.

- [ ] **Step 4: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthWallGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.EarthbentGateBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.ShelterShape;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 7: Earth Wall (#3). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWallGameTests {

    private EarthWallGameTests() {}

    private static int solidIn(GameTestHelper h, int x0, int x1, int y0, int y1, int z) {
        int n = 0;
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) if (!EarthTestSupport.at(h, x, y, z).isAir()) n++;
        }
        return n;
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 100)
    public static void earthWallRisesAcrossTheAimAndStays(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall", 0f);

        h.assertTrue(solidIn(h, 7, 9, 5, 6, 5) == 6, "a tapped wall is 3 wide x 2 tall across the aim at z=5");
        h.assertTrue(EarthTestSupport.at(h, 8, 7, 5).isAir(), "and no taller");
        h.runAtTickTime(80, () -> {
            h.assertTrue(solidIn(h, 7, 9, 5, 6, 5) == 6, "the wall stays (permanent)");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall")
    public static void earthWallHeldIsTallerAndWider(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall", 1f);

        h.assertTrue(solidIn(h, 6, 10, 5, 8, 5) == 20, "a held wall is 5 wide x 4 tall, got " + solidIn(h, 6, 10, 5, 8, 5));
        h.succeed();
    }

    // 3B-T1 (P-25/P-29): DEFERRED until Plan 3C lands. EarthBlocks.EARTHBENT_GATE and
    // EarthbentGateBlock do not exist in this branch yet: do NOT write this test (nor its
    // EarthbentGateBlock/EarthBlocks imports) now; whoever merges 3C adds it verbatim from here.
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall")
    public static void earthWallOpensAnEarthbentGate(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 5, 9, EarthBlocks.EARTHBENT_GATE.get());
        h.setBlock(8, 6, 9, EarthBlocks.EARTHBENT_GATE.get());
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 6, 9).getValue(EarthbentGateBlock.OPEN),
                "Earth Wall aimed at an earthbent gate must open it (earth spec 4, P-19)");
        h.assertTrue(EarthTestSupport.at(h, 8, 5, 9).getValue(EarthbentGateBlock.OPEN),
                "the whole connected gate opens");
        h.assertTrue(EarthTestSupport.at(h, 8, 5, 7).isAir(), "opening the gate is the whole use: no wall rises");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallRockShieldTracksTheLookThenHurls(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall_rock_shield", 0f);

        List<EarthBlockConstruct> shields = EarthTestSupport.entities(h, EarthBlockConstruct.class);
        h.assertTrue(shields.size() == 1, "one rock shield must be lifted from the ground");
        EarthBlockConstruct shield = shields.get(0);
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 5).isAir(), "the slab really comes out of the ground");
        h.runAtTickTime(3, () -> {
            h.assertTrue(shield.getZ() > caster.getZ() + 1.0, "the shield hovers in front (+Z)");
            caster.setYRot(90f); // now looking -X
            h.runAtTickTime(6, () -> {
                h.assertTrue(shield.getX() < caster.getX() - 1.0, "the shield must follow the look to -X, at " + shield.position());
                h.runAtTickTime(14, () -> {
                    EarthTestSupport.cast(caster, "earth_wall_rock_shield", 0f);
                    h.assertTrue(shield.mode() == EarthBlockConstruct.Mode.FLY, "casting again hurls the shield");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall")
    public static void earthWallShelterDomesTheBender(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall_earth_shelter", 0f);

        List<int[]> shell = ShelterShape.shell(2);
        int solid = 0;
        for (int[] o : shell) if (!EarthTestSupport.at(h, 8 + o[0], 5 + o[1], 8 + o[2]).isAir()) solid++;
        h.assertTrue(solid == shell.size(), "every shell cell must be real earth, got " + solid + "/" + shell.size());
        h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).isAir() && EarthTestSupport.at(h, 8, 6, 8).isAir(),
                "the bender's own cells stay open");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(Blocks.STONE) && EarthTestSupport.at(h, 8, 3, 8).is(Blocks.STONE),
                "the floor and the layer under it stay; the earth comes from deeper");
        int voids = 0;
        for (int x = 6; x <= 10; x++) {
            for (int z = 6; z <= 10; z++) {
                for (int y = 0; y <= 2; y++) if (EarthTestSupport.at(h, x, y, z).isAir()) voids++;
            }
        }
        h.assertTrue(voids == shell.size(), "material is conserved: one void underground per dome block, got " + voids);
        h.succeed();
    }
}
```

- [ ] **Step 5: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +5.

Prove the guards can fail: `earthWallOpensAnEarthbentGate` — delete the `EarthPulses.deliver` branch → red (DEFERRED until 3C, see the test comment: skip this break and expect one GameTest fewer); `earthWallShelterDomesTheBender` — replace the `take`+`place` pair with `s.place(cell, Blocks.STONE.defaultBlockState(), Direction.UP)` → red on the void count; `earthWallRockShieldTracksTheLookThenHurls` — in `EarthBlockConstruct.tickShield` use a fixed `new Vec3(0, 0, 1)` instead of the look → red.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/ShelterShape.java src/main/java/com/avatarbending/ability/earth/EarthWall.java src/main/java/com/avatarbending/ability/earth/EarthWallRockShield.java src/main/java/com/avatarbending/ability/earth/EarthWallEarthShelter.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/EarthWallGameTests.java src/test/java/com/avatarbending/core/earth/ShelterShapeTest.java src/test/java/com/avatarbending/ability/earth/EarthWallDefinitionTest.java
git commit -m "feat(earth): add Earth Wall with rock shield, earth shelter and gate pulses

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 8: Earth Gauntlet (#4) — gauntlet, earth etching and trap glyphs, earth writing

Earth spec ability 4, **Earth Gauntlet** — canon *earth gauntlet*, *earth etching*, *earth writing*. L: sheathe a fist in rock and punch — heavy knockback in melee. Hold: both gauntlets, slower but stronger. R: **earth etching** — wave two fingers over the ground *without touching it* to engrave a mark; used for claim sigils and for arming a trap glyph. Shift: *earth writing* — spell a short message in pebbles at range (Toph tracing a line while training Aang; Aang on the drill).

**Ruling (etching):** the first etch of a stone-family block carves it into its chiselled/polished form (the claim sigil, `EarthConversions.etch`); etching an already-etched block arms it as an `avatarbending:earth_glyph` owned by the etcher. A non-owner who steps on an armed glyph is caught in rock cuffs (80 ticks); the glyph stays armed. Canon names both uses; the cuff effect is Slab Shackles' rock cuff. Cost if wrong: glyph effect tuning.

**Ruling (earth writing):** the message is the offhand item's custom name, otherwise the bender's name, upper-cased, max 12 characters, characters outside A-Z 0-9 space ! ? . - become '?'. Each lit cell of a 3x5 pebble font is raised one block out of the ground (conserving material), laid flat facing the writer, top line farthest. Cost if wrong: font art.

**Ruling (gauntlet armour):** the gauntlet grants Resistance I for 3 s (both gauntlets: Resistance II) — canon: "it gives some of earth armour's protection while leaving the body flexible". The rock sheathing the fist is drawn from and returned to the ground under the bender (no net world edit). Cost if wrong: effect tuning.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/PebbleFont.java`
- Create: `src/main/java/com/avatarbending/block/earth/EarthGlyphBlock.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthGlyphs.java`
- Modify (3C's file, append): `src/main/java/com/avatarbending/registry/EarthBlocks.java`
- Create: `src/main/resources/assets/avatarbending/blockstates/earth_glyph.json`
- Create: `src/main/resources/assets/avatarbending/models/block/earth_glyph.json`
- Modify (3A's tag, append): `src/main/resources/data/avatarbending/tags/blocks/bendable.json`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthGauntlet.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthGauntletEarthEtching.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthGauntletEarthWriting.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthGauntletGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/PebbleFontTest.java`
- Test: `src/test/java/com/avatarbending/ability/earth/EarthGauntletDefinitionTest.java`

**Interfaces:**
- Consumes: C1 `EarthBlocks.BLOCKS`; D3 `raycastEntity`, `raycastBlock`, `surfacePick`; Tasks 2-5 (`EarthStates.etched/isEtched`, `EarthBindings`).
- Produces: `PebbleFont.WIDTH/HEIGHT/SPACING/MAX_CHARS`, `record Cell(int col, int row)`, `sanitize(String, int)`, `layout(String) -> List<Cell>`, `widthOf(String)`, `lit(char, int col, int row)`; `EarthGlyphs.get(ServerLevel)`, `arm(BlockPos, UUID)`, `owner(BlockPos)`, `disarm(BlockPos)`; `EarthGlyphBlock.trigger(ServerLevel, BlockPos, LivingEntity)`; `EarthBlocks.EARTH_GLYPH`; ids `avatarbending:earth_gauntlet` (NOVICE, 7 chi, 16 t), `avatarbending:earth_gauntlet_earth_etching` (NOVICE, MODIFIER, 4 chi, 20 t), `avatarbending:earth_gauntlet_earth_writing` (NOVICE, SHIFT, 8 chi, 40 t).

- [ ] **Step 1: Write the failing pure and definition tests**

`src/test/java/com/avatarbending/core/earth/PebbleFontTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PebbleFontTest {

    @Test
    void sanitizeUpperCasesTrimsAndReplacesUnsupported() {
        assertEquals("TOPH BEIFONG", PebbleFont.sanitize("toph beifong!!", 12));
        assertEquals("A?B", PebbleFont.sanitize("a@b", 12));
        assertEquals("", PebbleFont.sanitize(null, 12));
        assertEquals(12, PebbleFont.sanitize("abcdefghijklmnopqrstuvwxyz", 12).length());
    }

    @Test
    void everySupportedCharacterIsAFullGlyph() {
        for (char c : "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 !?.-".toCharArray()) {
            for (int row = 0; row < PebbleFont.HEIGHT; row++) {
                for (int col = 0; col < PebbleFont.WIDTH; col++) {
                    assertDoesNotThrow(() -> PebbleFont.lit(c, 0, 0));
                }
            }
        }
    }

    @Test
    void hiLaysOutTwentyPebblesSevenWide() {
        List<PebbleFont.Cell> cells = PebbleFont.layout("HI");
        assertEquals(20, cells.size());
        assertEquals(7, PebbleFont.widthOf("HI"));
        for (PebbleFont.Cell c : cells) {
            assertTrue(c.col() >= 0 && c.col() < 7 && c.row() >= 0 && c.row() < 5, c.toString());
        }
    }

    @Test
    void theLetterHHasItsCrossbarInTheMiddleRow() {
        assertTrue(PebbleFont.lit('H', 1, 2));
        assertFalse(PebbleFont.lit('H', 1, 0));
    }

    @Test
    void spacesAddWidthButNoPebbles() {
        assertEquals(0, PebbleFont.layout(" ").size());
        assertEquals(11, PebbleFont.widthOf("A A"));
    }
}
```

`src/test/java/com/avatarbending/ability/earth/EarthGauntletDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthGauntletDefinitionTest {
    @Test
    void earthGauntletFamilyHasEtchingAndWriting() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.NOVICE, Abilities.REGISTRY.get("avatarbending:earth_gauntlet").orElseThrow().requiredTier());
        Ability etch = Abilities.REGISTRY.get("avatarbending:earth_gauntlet_earth_etching").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, etch.variant());
        assertEquals("avatarbending:earth_gauntlet", etch.family());
        Ability write = Abilities.REGISTRY.get("avatarbending:earth_gauntlet_earth_writing").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, write.variant());
        assertEquals("avatarbending:earth_gauntlet", write.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*PebbleFontTest*" --tests "*EarthGauntletDefinitionTest*" --console=plain`
Expected: FAIL (missing classes).

- [ ] **Step 2: Implement `PebbleFont`**

`src/main/java/com/avatarbending/core/earth/PebbleFont.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure 3x5 pebble font for <i>earth writing</i> (earth spec #4: "spell a short message in
 * pebbles at range"). Row 0 is the top line of a glyph. Characters outside the table become '?'.
 */
public final class PebbleFont {
    public static final int WIDTH = 3;
    public static final int HEIGHT = 5;
    public static final int SPACING = 1;
    public static final int MAX_CHARS = 12;

    public record Cell(int col, int row) {}

    private static final Map<Character, String[]> GLYPHS = new HashMap<>();

    static {
        put('A', ".#.", "#.#", "###", "#.#", "#.#");
        put('B', "##.", "#.#", "##.", "#.#", "##.");
        put('C', ".##", "#..", "#..", "#..", ".##");
        put('D', "##.", "#.#", "#.#", "#.#", "##.");
        put('E', "###", "#..", "##.", "#..", "###");
        put('F', "###", "#..", "##.", "#..", "#..");
        put('G', ".##", "#..", "#.#", "#.#", ".##");
        put('H', "#.#", "#.#", "###", "#.#", "#.#");
        put('I', "###", ".#.", ".#.", ".#.", "###");
        put('J', "..#", "..#", "..#", "#.#", ".#.");
        put('K', "#.#", "#.#", "##.", "#.#", "#.#");
        put('L', "#..", "#..", "#..", "#..", "###");
        put('M', "#.#", "###", "###", "#.#", "#.#");
        put('N', "##.", "#.#", "#.#", "#.#", "#.#");
        put('O', ".#.", "#.#", "#.#", "#.#", ".#.");
        put('P', "##.", "#.#", "##.", "#..", "#..");
        put('Q', ".#.", "#.#", "#.#", "##.", ".##");
        put('R', "##.", "#.#", "##.", "#.#", "#.#");
        put('S', ".##", "#..", ".#.", "..#", "##.");
        put('T', "###", ".#.", ".#.", ".#.", ".#.");
        put('U', "#.#", "#.#", "#.#", "#.#", "###");
        put('V', "#.#", "#.#", "#.#", "#.#", ".#.");
        put('W', "#.#", "#.#", "###", "###", "#.#");
        put('X', "#.#", "#.#", ".#.", "#.#", "#.#");
        put('Y', "#.#", "#.#", ".#.", ".#.", ".#.");
        put('Z', "###", "..#", ".#.", "#..", "###");
        put('0', "###", "#.#", "#.#", "#.#", "###");
        put('1', ".#.", "##.", ".#.", ".#.", "###");
        put('2', "##.", "..#", ".#.", "#..", "###");
        put('3', "##.", "..#", ".#.", "..#", "##.");
        put('4', "#.#", "#.#", "###", "..#", "..#");
        put('5', "###", "#..", "##.", "..#", "##.");
        put('6', ".##", "#..", "###", "#.#", "###");
        put('7', "###", "..#", ".#.", ".#.", ".#.");
        put('8', "###", "#.#", "###", "#.#", "###");
        put('9', "###", "#.#", "###", "..#", "##.");
        put(' ', "...", "...", "...", "...", "...");
        put('!', ".#.", ".#.", ".#.", "...", ".#.");
        put('?', "##.", "..#", ".#.", "...", ".#.");
        put('.', "...", "...", "...", "...", ".#.");
        put('-', "...", "...", "###", "...", "...");
    }

    private PebbleFont() {}

    private static void put(char c, String... rows) {
        GLYPHS.put(c, rows);
    }

    /** Upper-cases, maps unsupported characters to '?', and cuts to {@code maxChars}. */
    public static String sanitize(String raw, int maxChars) {
        if (raw == null) return "";
        String up = raw.toUpperCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < up.length() && sb.length() < Math.max(0, maxChars); i++) {
            char c = up.charAt(i);
            sb.append(GLYPHS.containsKey(c) ? c : '?');
        }
        return sb.toString();
    }

    public static boolean lit(char c, int col, int row) {
        String[] rows = GLYPHS.getOrDefault(Character.toUpperCase(c), GLYPHS.get('?'));
        if (row < 0 || row >= HEIGHT || col < 0 || col >= WIDTH) return false;
        return rows[row].charAt(col) == '#';
    }

    public static int widthOf(String text) {
        int n = text == null ? 0 : text.length();
        return n == 0 ? 0 : n * (WIDTH + SPACING) - SPACING;
    }

    /** Every lit cell of the (already sanitized) text, left to right, top row = 0. */
    public static List<Cell> layout(String text) {
        List<Cell> out = new ArrayList<>();
        if (text == null) return out;
        for (int i = 0; i < text.length(); i++) {
            int x0 = i * (WIDTH + SPACING);
            for (int row = 0; row < HEIGHT; row++) {
                for (int col = 0; col < WIDTH; col++) {
                    if (lit(text.charAt(i), col, row)) out.add(new Cell(x0 + col, row));
                }
            }
        }
        return out;
    }
}
```

- [ ] **Step 3: The glyph block, its saved owners, registration and assets**

`src/main/java/com/avatarbending/world/earth/EarthGlyphs.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who armed each earth glyph in a dimension (SavedData via computeIfAbsent — no SavedData.Factory in 1.20.1). */
public final class EarthGlyphs extends SavedData {
    private static final String NAME = "avatarbending_earth_glyphs";
    private final Map<Long, UUID> owners = new HashMap<>();

    public static EarthGlyphs get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(EarthGlyphs::load, EarthGlyphs::new, NAME);
    }

    public void arm(BlockPos pos, UUID owner) {
        owners.put(pos.asLong(), owner);
        setDirty();
    }

    @Nullable
    public UUID owner(BlockPos pos) {
        return owners.get(pos.asLong());
    }

    public void disarm(BlockPos pos) {
        if (owners.remove(pos.asLong()) != null) setDirty();
    }

    static EarthGlyphs load(CompoundTag tag) {
        EarthGlyphs g = new EarthGlyphs();
        ListTag list = tag.getList("Glyphs", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            if (c.hasUUID("Owner")) g.owners.put(c.getLong("Pos"), c.getUUID("Owner"));
        }
        return g;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, UUID> e : owners.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putLong("Pos", e.getKey());
            c.putUUID("Owner", e.getValue());
            list.add(c);
        }
        tag.put("Glyphs", list);
        return tag;
    }
}
```

`src/main/java/com/avatarbending/block/earth/EarthGlyphBlock.java`:

```java
package com.avatarbending.block.earth;

import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthGlyphs;
import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * An armed trap glyph (earth spec #4 <i>earth etching</i>: "used for claim sigils and for arming a
 * trap glyph"): an etched stone that catches anyone but its maker in rock cuffs when they step on
 * it. Sneaking past avoids it, as vanilla {@code stepOn} is skipped for a careful step.
 */
public class EarthGlyphBlock extends Block {
    public static final int CUFF_TICKS = 80;

    public EarthGlyphBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel server && entity instanceof LivingEntity living) {
            trigger(server, pos, living);
        }
        super.stepOn(level, pos, state, entity);
    }

    /** Cuffs {@code living} if the glyph is armed by someone else and it is not already bound. */
    public static boolean trigger(ServerLevel level, BlockPos pos, LivingEntity living) {
        UUID owner = EarthGlyphs.get(level).owner(pos);
        if (owner == null || owner.equals(living.getUUID()) || EarthBindings.isBound(living)) return false;
        ServerPlayer ownerPlayer = level.getServer().getPlayerList().getPlayer(owner);
        EarthBindings.bind(living, EarthBindings.Kind.ROCK_CUFFS, CUFF_TICKS, ownerPlayer);
        EarthParticles.crumble(level, living.position(), level.getBlockState(pos), 10);
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            EarthGlyphs.get(server).disarm(pos);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
```

Append to `src/main/java/com/avatarbending/registry/EarthBlocks.java` (3C's file; add imports `com.avatarbending.block.earth.EarthGlyphBlock`, `net.minecraft.world.level.block.Blocks`, `net.minecraft.world.level.block.state.BlockBehaviour` if absent):

```java
    /** Plan 3B: an armed earth-etching trap glyph (no item; made only by earthbending, drops nothing). */
    public static final RegistryObject<Block> EARTH_GLYPH = BLOCKS.register("earth_glyph",
            () -> new EarthGlyphBlock(BlockBehaviour.Properties.copy(Blocks.CHISELED_STONE_BRICKS).noLootTable()));
```

`src/main/resources/assets/avatarbending/blockstates/earth_glyph.json`:

```json
{
  "variants": {
    "": { "model": "avatarbending:block/earth_glyph" }
  }
}
```

`src/main/resources/assets/avatarbending/models/block/earth_glyph.json`:

```json
{
  "parent": "minecraft:block/cube_all",
  "textures": {
    "all": "minecraft:block/chiseled_stone_bricks"
  }
}
```

In `src/main/resources/data/avatarbending/tags/blocks/bendable.json` (3A's tag) append `"avatarbending:earth_glyph"` to `values` (the glyph is carved stone and bends like it). Ledger the shared-file touch.

- [ ] **Step 4: Implement the three Earth Gauntlet classes**

`src/main/java/com/avatarbending/ability/earth/EarthGauntlet.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Earth spec ability 4, <b>Earth Gauntlet</b> — canon <i>earth gauntlet</i>: a fist sheathed in rock
 * for a short, hard punch with heavy knockback in melee; hold for both gauntlets, slower but
 * stronger. Canon's point is that the gauntlet "gives some of earth armour's protection while
 * leaving the body flexible": brief Resistance.
 *
 * <p>Animation reference (P-3): Gauntlet forms as a tiger-claw grab pulled in to the ribs, then
 * the punch is a short, hard, close-range straight with the elbow dropped.
 */
public class EarthGauntlet extends EarthAbility {
    static final double REACH = 3.5;
    static final float ONE_DAMAGE = 5f;
    static final float BOTH_DAMAGE = 8f;

    public EarthGauntlet() {
        super("earth_gauntlet", "earth_gauntlet", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 7f, 16);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        boolean both = EarthRules.held(ctx.charge());
        float release = EarthCastContext.release(player);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, both ? 1 : 0));
        BlockPos ground = EarthTargets.groundUnder(player, 2);
        BlockState rock = ground == null ? Blocks.STONE.defaultBlockState() : level.getBlockState(ground);
        EarthParticles.crumble(level, player.getEyePosition().add(player.getLookAngle()), rock, 6);
        LivingEntity target = Targeting.raycastEntity(player, REACH);
        if (target == null) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.6f, 1.0f);
            return;
        }
        target.hurt(EarthDamage.source(player), EarthRules.scaled(both ? BOTH_DAMAGE : ONE_DAMAGE, release));
        Vec3 look = player.getLookAngle();
        target.knockback((both ? 2.4 : 1.5) * release, -look.x, -look.z);
        EarthParticles.crumble(level, target.position().add(0, target.getBbHeight() / 2.0, 0), rock, 10);
        EarthSoundCues.play(level, target.position(), familyPath(), "impact", 1.0f, both ? 0.7f : 0.9f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthGauntletEarthEtching.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthGlyphs;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Earth Gauntlet's R modifier — canon <i>earth etching</i>: "wave two fingers over the ground
 * without touching it to engrave a mark; used for claim sigils and for arming a trap glyph". The
 * first etch carves the aimed stone into its chiselled/polished form (the sigil); etching a carved
 * stone arms it as a trap glyph owned by the etcher.
 *
 * <p>Animation reference (P-3): a still, upright pose, wrist loose, two fingers tracing in the air
 * over the ground.
 */
public class EarthGauntletEarthEtching extends EarthAbility {
    static final double RANGE = 6.0;

    public EarthGauntletEarthEtching() {
        super("earth_gauntlet_earth_etching", "earth_gauntlet", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 4f, 20);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockHitResult hit = Targeting.raycastBlock(player, RANGE);
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.is(EarthBlocks.EARTH_GLYPH.get())) return;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
            Optional<BlockState> carved = EarthStates.etched(state);
            if (carved.isPresent()) {
                s.convert(pos, carved.get(), hit.getDirection());
            } else if (EarthStates.isEtched(state)
                    && s.convert(pos, EarthBlocks.EARTH_GLYPH.get().defaultBlockState(), hit.getDirection())
                    == EarthEditSession.Outcome.EDITED) {
                EarthGlyphs.get(level).arm(pos, player.getUUID());
            }
        }
        EarthParticles.dust(level, Vec3.atCenterOf(pos.relative(hit.getDirection())), state, 6, 0.3);
        EarthSoundCues.play(level, Vec3.atCenterOf(pos), familyPath(), "loop", 0.5f, 1.4f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthGauntletEarthWriting.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.PebbleFont;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Earth Gauntlet's shift variant — canon <i>earth writing</i>: "spell a short message in pebbles
 * at range". The text (the offhand item's custom name, else the bender's name; 12 characters) is
 * raised one block out of the aimed floor in a 3x5 pebble font, facing the writer.
 *
 * <p>Animation reference (P-3): the etching pose — upright, two fingers tracing in the air.
 */
public class EarthGauntletEarthWriting extends EarthAbility {
    static final double RANGE = 12.0;
    static final int CAP = 400;

    public EarthGauntletEarthWriting() {
        super("earth_gauntlet_earth_writing", "earth_gauntlet", AbilityVariant.SHIFT, MasteryTier.NOVICE, 8f, 40);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Targeting.SurfacePick pick = Targeting.surfacePick(player, RANGE);
        if (pick == null || pick.face() != Direction.UP) return;
        ItemStack offhand = player.getOffhandItem();
        String raw = !offhand.isEmpty() && offhand.hasCustomHoverName()
                ? offhand.getHoverName().getString() : player.getName().getString();
        String text = PebbleFont.sanitize(raw, PebbleFont.MAX_CHARS);
        if (text.isEmpty()) return;
        Direction facing = player.getDirection();
        Direction right = facing.getClockWise();
        int half = PebbleFont.widthOf(text) / 2;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), CAP)) {
            for (PebbleFont.Cell cell : PebbleFont.layout(text)) {
                BlockPos at = pick.surface().relative(right, cell.col() - half)
                        .relative(facing, (PebbleFont.HEIGHT - 1) - cell.row());
                BlockPos ground = EarthTargets.groundBelow(level, at.above(2), 4);
                if (ground != null) s.raise(ground, Direction.UP, 1);
            }
        }
        EarthSoundCues.play(level, Vec3.atCenterOf(pick.adjacent()), familyPath(), "release", 0.7f, 1.3f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new EarthGauntlet());
        registry.register(new EarthGauntletEarthEtching());
        registry.register(new EarthGauntletEarthWriting());
```

Lang:

```json
  "ability.avatarbending.earth_gauntlet": "Earth Gauntlet",
  "ability.avatarbending.earth_gauntlet_earth_etching": "Earth Gauntlet: Earth Etching",
  "ability.avatarbending.earth_gauntlet_earth_writing": "Earth Gauntlet: Earth Writing",
  "block.avatarbending.earth_glyph": "Earth Glyph"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*PebbleFontTest*" --tests "*EarthGauntletDefinitionTest*" --console=plain`
Expected: PASS (5 + 1). Prove `theLetterHHasItsCrossbarInTheMiddleRow` can fail: change H's middle row to `"#.#"` → red; restore.

- [ ] **Step 5: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthGauntletGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.EarthGlyphBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.PebbleFont;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthGlyphs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 8: Earth Gauntlet (#4). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthGauntletGameTests {

    private EarthGauntletGameTests() {}

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet")
    public static void earthGauntletPunchesHardInMelee(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 4));
        float start = husk.getHealth();

        EarthTestSupport.cast(caster, "earth_gauntlet", 0f);

        h.assertTrue(husk.getHealth() < start, "the gauntlet must hit a target in melee");
        h.assertTrue(husk.getLastDamageSource().is(EarthDamage.EARTH_BENDING), "a blunt earth blow");
        h.assertTrue(husk.getDeltaMovement().z > 0.5, "heavy knockback along the punch (+Z), got " + husk.getDeltaMovement());
        h.assertTrue(caster.hasEffect(MobEffects.DAMAGE_RESISTANCE), "the gauntlet gives some of earth armour's protection");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet")
    public static void earthGauntletCannotReachPastMelee(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        float start = husk.getHealth();
        EarthTestSupport.cast(caster, "earth_gauntlet", 0f);
        h.assertTrue(husk.getHealth() == start, "a gauntlet is a melee weapon: 6 blocks away is out of reach");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet")
    public static void earthGauntletBothFistsHitHarder(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer one = EarthTestSupport.caster(h, 3.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(one, MasteryTier.NOVICE, "earth_gauntlet");
        ServerPlayer both = EarthTestSupport.caster(h, 12.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(both, MasteryTier.NOVICE, "earth_gauntlet");
        LivingEntity a = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 5, 4));
        LivingEntity b = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 4));
        float as = a.getHealth();
        float bs = b.getHealth();
        EarthTestSupport.cast(one, "earth_gauntlet", 0f);
        EarthTestSupport.cast(both, "earth_gauntlet", 1f);
        h.assertTrue(bs - b.getHealth() > as - a.getHealth(), "both gauntlets must hit harder than one");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet")
    public static void earthEtchingCarvesASigilThenArmsAGlyph(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        BlockPos rel = new BlockPos(8, 4, 8);

        EarthTestSupport.cast(caster, "earth_gauntlet_earth_etching", 0f);
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(Blocks.CHISELED_STONE_BRICKS),
                "etching must carve the aimed stone without touching it, got " + EarthTestSupport.at(h, 8, 4, 8));

        h.runAtTickTime(22, () -> {
            EarthTestSupport.cast(caster, "earth_gauntlet_earth_etching", 0f);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(EarthBlocks.EARTH_GLYPH.get()),
                    "etching a carved stone arms a trap glyph");
            h.assertTrue(caster.getUUID().equals(EarthGlyphs.get(h.getLevel()).owner(h.absolutePos(rel))),
                    "the glyph belongs to the etcher");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet")
    public static void earthGlyphCuffsAnyoneButItsMaker(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        BlockPos glyph = h.absolutePos(new BlockPos(8, 4, 8));
        h.setBlock(8, 4, 8, EarthBlocks.EARTH_GLYPH.get());
        EarthGlyphs.get(h.getLevel()).arm(glyph, caster.getUUID());
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));

        boolean ownerCaught = EarthGlyphBlock.trigger(h.getLevel(), glyph, caster);
        boolean huskCaught = EarthGlyphBlock.trigger(h.getLevel(), glyph, husk);

        h.assertFalse(ownerCaught, "the maker never triggers their own glyph");
        h.assertTrue(huskCaught && EarthBindings.isBound(husk)
                        && EarthBindings.kind(husk) == EarthBindings.Kind.ROCK_CUFFS,
                "anyone else stepping on it is caught in rock cuffs");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_gauntlet")
    public static void earthWritingRaisesTheTextInPebbles(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 22f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_gauntlet");
        ItemStack note = new ItemStack(Items.PAPER);
        note.setHoverName(Component.literal("hi"));
        caster.setItemInHand(InteractionHand.OFF_HAND, note);

        EarthTestSupport.cast(caster, "earth_gauntlet_earth_writing", 0f);

        int raised = 0;
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                if (!EarthTestSupport.at(h, x, 5, z).isAir()) raised++;
            }
        }
        h.assertTrue(raised == PebbleFont.layout("HI").size(),
                "every lit pebble of 'HI' must be raised from the ground: expected "
                        + PebbleFont.layout("HI").size() + ", got " + raised);
        h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
        h.succeed();
    }
}
```

- [ ] **Step 6: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +6.

Prove the guards can fail: `earthGlyphCuffsAnyoneButItsMaker` — delete `owner.equals(living.getUUID()) ||` → red; `earthGauntletCannotReachPastMelee` — raise `REACH` to 8 → red; `earthWritingRaisesTheTextInPebbles` — skip rows (`cell.row() == 0` only) → red.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/PebbleFont.java src/main/java/com/avatarbending/block/earth/EarthGlyphBlock.java src/main/java/com/avatarbending/world/earth/EarthGlyphs.java src/main/java/com/avatarbending/registry/EarthBlocks.java src/main/resources/assets/avatarbending/blockstates/earth_glyph.json src/main/resources/assets/avatarbending/models/block/earth_glyph.json src/main/resources/data/avatarbending/tags/blocks/bendable.json src/main/java/com/avatarbending/ability/earth/EarthGauntlet.java src/main/java/com/avatarbending/ability/earth/EarthGauntletEarthEtching.java src/main/java/com/avatarbending/ability/earth/EarthGauntletEarthWriting.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/EarthGauntletGameTests.java src/test/java/com/avatarbending/core/earth/PebbleFontTest.java src/test/java/com/avatarbending/ability/earth/EarthGauntletDefinitionTest.java
git commit -m "feat(earth): add Earth Gauntlet with earth etching trap glyphs and earth writing

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 9: Earthquake Stomp (#5) — stomp, fissure, earth bomb, war hammer

Earth spec ability 5, **Earthquake Stomp** — canon *earthquakes / fissures* (*tectonic rift*), *earth bomb*. L: stomp to throw everyone nearby off balance. Hold: a **narrow precise fissure** running toward the target. R: **earth bomb** — drive a levitated rock down into the ground for an area knockdown. Canon: the ground is struck "with feet, fists or hammers" — with `EarthItems.WAR_HAMMER` held, the stomp becomes a hammer strike and **gains reach** (earth spec 6, Gow's dual hammers).

**Ruling (off balance):** "throw off balance" = grounded living entities in the radius take a small earth blow, are jolted upward and get Slowness III for 3 s; airborne entities are unaffected (a quake moves the ground, not the air). Cost if wrong: effect tuning.

**Ruling (fissure material):** the fissure's two-deep trench is dug out and stays; the displaced earth is not placed anywhere (it is pushed into the walls), and nothing drops. Cost if wrong: none (not farmable either way).

**Files:**
- Create: `src/main/java/com/avatarbending/ability/earth/EarthquakeStomp.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthquakeStompEarthBomb.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthquakeStompGameTests.java`
- Test: `src/test/java/com/avatarbending/ability/earth/EarthquakeStompDefinitionTest.java`

**Interfaces:**
- Consumes: D3 `sphere`, `lookPoint`; E2 `EarthItems.WAR_HAMMER`; E5 hero cue `earthquake_thud`; Tasks 2-5 (construct `bomb` mode).
- Produces: `avatarbending:earthquake_stomp` (NOVICE, 10 chi, 40 t), `avatarbending:earthquake_stomp_earth_bomb` (NOVICE, MODIFIER, 14 chi, 60 t); `EarthquakeStomp.holdsWarHammer(ServerPlayer)`.

- [ ] **Step 1: Write the failing definition test**

`src/test/java/com/avatarbending/ability/earth/EarthquakeStompDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthquakeStompDefinitionTest {
    @Test
    void earthquakeStompFamilyHasEarthBomb() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.NOVICE, Abilities.REGISTRY.get("avatarbending:earthquake_stomp").orElseThrow().requiredTier());
        Ability bomb = Abilities.REGISTRY.get("avatarbending:earthquake_stomp_earth_bomb").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, bomb.variant());
        assertEquals("avatarbending:earthquake_stomp", bomb.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*EarthquakeStompDefinitionTest*" --console=plain`
Expected: FAIL.

- [ ] **Step 2: Implement both classes**

`src/main/java/com/avatarbending/ability/earth/EarthquakeStomp.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Earth spec ability 5, <b>Earthquake Stomp</b> — canon <i>earthquakes / fissures</i>
 * (<i>tectonic rift</i>). L: a stomp throws every grounded creature nearby off balance. Hold: a
 * <b>narrow precise fissure</b>, two blocks deep, racing along the look line — it stays open. With
 * a war hammer the ground is struck by the hammer and the quake reaches further (Gow).
 *
 * <p>Animation reference (P-3): Everything comes off the lower body. Rise onto one leg and slam
 * the heel down, both fists dropping to the hips at the same instant; with a war hammer, a
 * two-handed overhead hammer strike into the dirt. The fissure is a stomp followed by a long
 * forward point, body low.
 */
public class EarthquakeStomp extends EarthAbility {
    static final double RADIUS = 5.0;
    static final double HAMMER_REACH = 3.0;
    static final float DAMAGE = 2f;
    static final float HAMMER_BONUS = 2f;
    static final float FISSURE_DAMAGE = 4f;

    public EarthquakeStomp() {
        super("earthquake_stomp", "earthquake_stomp", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 10f, 40);
    }

    public static boolean holdsWarHammer(ServerPlayer player) {
        return player.getMainHandItem().is(EarthItems.WAR_HAMMER.get())
                || player.getOffhandItem().is(EarthItems.WAR_HAMMER.get());
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        boolean hammer = holdsWarHammer(player);
        if (EarthRules.held(ctx.charge())) {
            fissure(player, level, ctx.charge(), release);
            return;
        }
        double radius = EarthCastContext.range(player, (RADIUS + (hammer ? HAMMER_REACH : 0)) * EarthRules.clampRelease(release));
        float damage = EarthRules.scaled(DAMAGE + (hammer ? HAMMER_BONUS : 0f), release);
        for (LivingEntity t : Targeting.sphere(level, player.position(), radius, player)) {
            if (!t.onGround()) continue;
            t.hurt(EarthDamage.source(player), damage);
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            t.setDeltaMovement(t.getDeltaMovement().add(0, 0.35, 0));
            t.hurtMarked = true;
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            BlockPos ground = EarthTargets.groundBelow(level, BlockPos.containing(
                    player.getX() + Math.cos(a) * radius * 0.6, player.getY() + 0.5,
                    player.getZ() + Math.sin(a) * radius * 0.6), 3);
            if (ground != null) EarthParticles.dust(level, Vec3.atCenterOf(ground.above()), level.getBlockState(ground), 3, 0.3);
        }
        EarthSoundCues.hero(level, player.position(), "earthquake_thud", 1.2f, hammer ? 0.8f : 1.0f);
    }

    private void fissure(ServerPlayer player, ServerLevel level, float charge, float release) {
        int length = EarthRules.fissureLength(charge, release);
        Vec3 dir = EarthTargets.horizontalLook(player);
        Vec3 start = player.position();
        Set<UUID> struck = new HashSet<>();
        float damage = EarthRules.scaled(FISSURE_DAMAGE, release);
        for (int i = 1; i <= length; i++) {
            final int step = i + 1;
            EarthScheduler.schedule(level, i, () -> {
                BlockPos column = BlockPos.containing(start.x + dir.x * step, start.y + 0.5, start.z + dir.z * step);
                BlockPos ground = EarthTargets.groundBelow(level, column, 3);
                if (ground == null) return;
                BlockState state = level.getBlockState(ground);
                try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 2)) {
                    s.remove(ground, Direction.UP);
                    s.remove(ground.below(), Direction.UP);
                }
                EarthParticles.crumble(level, Vec3.atCenterOf(ground), state, 8);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(ground).inflate(0.4, 2.0, 0.4), e -> e != player && e.isAlive())) {
                    if (!struck.add(e.getUUID())) continue;
                    e.hurt(EarthDamage.source(player), damage);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
                }
            });
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.2f, 0.7f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthquakeStompEarthBomb.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Earthquake Stomp's R modifier — canon <i>earth bomb</i>: a levitated rock is carried over the
 * aimed spot and driven down into the ground for an area knockdown; it leaves a 3x3 crater and
 * the bomb rock settles at its centre.
 *
 * <p>Animation reference (P-3): the stomp set's slam, both fists dropping as the rock comes down.
 */
public class EarthquakeStompEarthBomb extends EarthAbility {
    static final double RANGE = 14.0;
    static final float DAMAGE = 5f;
    static final float RADIUS = 3f;

    public EarthquakeStompEarthBomb() {
        super("earthquake_stomp_earth_bomb", "earthquake_stomp", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 14f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        Vec3 target = Targeting.lookPoint(player, EarthCastContext.range(player, RANGE));
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
            BlockPos source = EarthTargets.bendableSource(player, s, 5.0);
            if (source == null) return;
            EarthEditSession.Take take = s.take(source, Direction.UP);
            if (!take.construct()) return;
            EarthBlockConstruct bomb = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                    Vec3.atBottomCenterOf(source), take.state(), id(), 200)
                    .damage(EarthRules.scaled(DAMAGE, release), 0)
                    .bomb(target, RADIUS * Math.min(2f, EarthRules.clampRelease(release)));
            if (take.phantom()) bomb.phantom();
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 1.0f, 0.8f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new EarthquakeStomp());
        registry.register(new EarthquakeStompEarthBomb());
```

Lang:

```json
  "ability.avatarbending.earthquake_stomp": "Earthquake Stomp",
  "ability.avatarbending.earthquake_stomp_earth_bomb": "Earthquake Stomp: Earth Bomb"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*EarthquakeStompDefinitionTest*" --console=plain` — Expected: PASS.

- [ ] **Step 3: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthquakeStompGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.EarthItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 9: Earthquake Stomp (#5). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthquakeStompGameTests {

    private EarthquakeStompGameTests() {}

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp")
    public static void earthquakeStompThrowsNearbyOffBalance(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earthquake_stomp");
        LivingEntity near = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(11, 5, 8));
        LivingEntity far = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 15));
        h.runAtTickTime(5, () -> {
            float nearStart = near.getHealth();
            float farStart = far.getHealth();
            EarthTestSupport.cast(caster, "earthquake_stomp", 0f);
            h.assertTrue(near.getHealth() < nearStart && near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "a grounded creature 3 blocks away must be thrown off balance");
            h.assertTrue(far.getHealth() == farStart && !far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "6.5 blocks away is outside a plain stomp");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp")
    public static void earthquakeStompWarHammerGainsReach(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer bare = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(bare, MasteryTier.NOVICE, "earthquake_stomp");
        ServerPlayer gow = EarthTestSupport.caster(h, 13.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(gow, MasteryTier.NOVICE, "earthquake_stomp");
        gow.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.WAR_HAMMER.get()));
        LivingEntity a = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 5, 9));
        LivingEntity b = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(13, 5, 9));
        h.runAtTickTime(5, () -> {
            float as = a.getHealth();
            float bs = b.getHealth();
            EarthTestSupport.cast(bare, "earthquake_stomp", 0f);
            EarthTestSupport.cast(gow, "earthquake_stomp", 0f);
            h.assertTrue(a.getHealth() == as, "6.5 blocks is beyond a bare-footed stomp");
            h.assertTrue(b.getHealth() < bs, "with a war hammer the strike reaches 6.5 blocks (Gow)");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 60)
    public static void earthquakeStompFissureStaysOpen(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 1.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earthquake_stomp");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        float start = husk.getHealth();

        EarthTestSupport.cast(caster, "earthquake_stomp", 0.5f);

        h.runAtTickTime(40, () -> {
            for (int z = 3; z <= 12; z++) {
                h.assertTrue(EarthTestSupport.at(h, 8, 4, z).isAir() && EarthTestSupport.at(h, 8, 3, z).isAir(),
                        "the fissure must be two deep at z=" + z);
                h.assertTrue(EarthTestSupport.at(h, 8, 2, z).is(Blocks.STONE), "and no deeper at z=" + z);
            }
            h.assertTrue(EarthTestSupport.at(h, 7, 4, 8).is(Blocks.STONE) && EarthTestSupport.at(h, 9, 4, 8).is(Blocks.STONE),
                    "a narrow, precise fissure: one block wide");
            h.assertTrue(husk.getHealth() < start, "a creature on the line is struck");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 120)
    public static void earthquakeStompEarthBombLeavesACrater(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 12f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earthquake_stomp");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 5, 10));
        float start = husk.getHealth();

        EarthTestSupport.cast(caster, "earthquake_stomp_earth_bomb", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(), "the bomb rock is lifted from the ground in front");
        h.runAtTickTime(90, () -> {
            h.assertTrue(husk.getHealth() < start, "the bomb's area knockdown must hit the husk beside the impact");
            int crater = 0;
            for (int x = 7; x <= 9; x++) {
                for (int z = 9; z <= 11; z++) if (EarthTestSupport.at(h, x, 4, z).isAir()) crater++;
            }
            h.assertTrue(crater == 8, "a 3x3 crater with the bomb rock settled at its centre, air cells " + crater);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 10).is(Blocks.DIRT), "the bomb rock itself stays as a block");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
            h.succeed();
        });
    }
}
```

- [ ] **Step 4: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +4.

Prove the guards can fail: `earthquakeStompWarHammerGainsReach` — make `holdsWarHammer` return false → red; `earthquakeStompFissureStaysOpen` — delete `s.remove(ground.below(), Direction.UP);` → red; `earthquakeStompEarthBombLeavesACrater` — skip the crater loop in `EarthBlockConstruct.detonate` → red.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/ability/earth/EarthquakeStomp.java src/main/java/com/avatarbending/ability/earth/EarthquakeStompEarthBomb.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/EarthquakeStompGameTests.java src/test/java/com/avatarbending/ability/earth/EarthquakeStompDefinitionTest.java
git commit -m "feat(earth): add Earthquake Stomp with fissure, earth bomb and war-hammer reach

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 10: Slab Shackles (#6) — rock cuffs, earth sinking, slab shackles

Earth spec ability 6, **Slab Shackles** — canon *rock cuff*, *slab shackles*, *earth sinking*. L: **rock cuffs** snap around the target's feet. Hold: **earth sinking** — force them down into the ground, progressively immobilising. R: **slab shackles** — two triangular slabs clap over the arms; only lands on a target already rooted, downed or slowed, per canon (Aang pinning Ozai; Lin and Suyin on Zaheer; General Fong on Katara).

**Ruling (variant id):** the R variant's canon name is the family's own name, so its id is `avatarbending:slab_shackles_slab_shackles` (interfaces.md rule `<family>_<canon_variant_name>`, applied literally). Cost if wrong: an id rename before release.

**Ruling (sinking):** earth sinking digs one block from under the target (two at charge >= 0.8), drops the target into the pit and binds it for 6 s; the pit stays (permanent tier). "Rooted" for slab shackles = bound by any earth binding, or Slowness, or lying/crawling pose. Cost if wrong: tuning.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/earth/SlabShackles.java`
- Create: `src/main/java/com/avatarbending/ability/earth/SlabShacklesSlabShackles.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/SlabShacklesGameTests.java`
- Test: `src/test/java/com/avatarbending/ability/earth/SlabShacklesDefinitionTest.java`

**Interfaces:**
- Consumes: Task 3 `EarthBindings` (`bind`, `isBound`, `kind`, `rootedDownedOrSlowed`, `onAttack`); D3 `raycastEntity`; Tasks 2, 4.
- Produces: `avatarbending:slab_shackles` (ADEPT, 12 chi, 60 t), `avatarbending:slab_shackles_slab_shackles` (ADEPT, MODIFIER, 14 chi, 80 t).

- [ ] **Step 1: Write the failing definition test**

`src/test/java/com/avatarbending/ability/earth/SlabShacklesDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlabShacklesDefinitionTest {
    @Test
    void slabShacklesIsAnAdeptFamily() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:slab_shackles").orElseThrow().requiredTier());
        Ability arms = Abilities.REGISTRY.get("avatarbending:slab_shackles_slab_shackles").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, arms.variant());
        assertEquals("avatarbending:slab_shackles", arms.family());
        assertEquals(MasteryTier.ADEPT, arms.requiredTier());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*SlabShacklesDefinitionTest*" --console=plain`
Expected: FAIL.

- [ ] **Step 2: Implement both classes**

`src/main/java/com/avatarbending/ability/earth/SlabShackles.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Earth spec ability 6, <b>Slab Shackles</b> — canon <i>rock cuff</i>, <i>earth sinking</i>.
 * L: rock cuffs snap shut around the target's feet (it must be standing on the ground).
 * Hold: <b>earth sinking</b> — the ground under the target is dug away and the target is forced
 * down into the pit and held there.
 *
 * <p>Animation reference (P-3): Both hands snap from open to closed fists at the same height, a
 * short sharp clap of the wrists — a praying-mantis trap gesture even in the Hung Gar set. Earth
 * sinking is a slow two-palm press downward from chest to knee in a widening horse stance.
 */
public class SlabShackles extends EarthAbility {
    static final double RANGE = 12.0;
    static final int CUFF_TICKS = 60;
    static final int SINK_TICKS = 120;

    public SlabShackles() {
        super("slab_shackles", "slab_shackles", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 12f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        LivingEntity target = Targeting.raycastEntity(player, EarthCastContext.range(player, RANGE));
        if (target == null) return;
        BlockPos ground = EarthTargets.groundUnder(target, 1);
        if (ground == null) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.5f, 0.6f);
            return;
        }
        BlockState state = level.getBlockState(ground);
        if (EarthRules.held(ctx.charge())) {
            int depth = ctx.charge() >= 0.8f ? 2 : 1;
            int dug = 0;
            try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), depth)) {
                for (int d = 0; d < depth; d++) {
                    if (s.remove(ground.below(d), Direction.UP) != EarthEditSession.Outcome.EDITED) break;
                    dug++;
                }
            }
            if (dug > 0) target.teleportTo(target.getX(), target.getY() - dug, target.getZ());
            EarthBindings.bind(target, EarthBindings.Kind.EARTH_SINKING, EarthRules.scaledTicks(SINK_TICKS, release, 600), player);
        } else {
            EarthBindings.bind(target, EarthBindings.Kind.ROCK_CUFFS, EarthRules.scaledTicks(CUFF_TICKS, release, 400), player);
        }
        EarthParticles.crumble(level, target.position(), state, 12);
        EarthSoundCues.play(level, target.position(), familyPath(), "impact", 1.0f, 1.0f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/SlabShacklesSlabShackles.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

/**
 * Slab Shackles' R modifier — canon <i>slab shackles</i>: two triangular slabs clap over the arms.
 * Per canon it only lands on a target that is already rooted, downed or slowed; a shackled target
 * is pinned (immobile, weakened, mining-fatigued) and every attack it makes is cancelled.
 *
 * <p>Animation reference (P-3): the same clap of the wrists, arms crossing to close the slabs.
 */
public class SlabShacklesSlabShackles extends EarthAbility {
    static final double RANGE = 12.0;
    static final int SHACKLE_TICKS = 100;

    public SlabShacklesSlabShackles() {
        super("slab_shackles_slab_shackles", "slab_shackles", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 14f, 80);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = Targeting.raycastEntity(player, EarthCastContext.range(player, RANGE));
        if (target == null) return;
        if (!EarthBindings.rootedDownedOrSlowed(target)) {
            if (player.connection != null) {
                player.displayClientMessage(Component.translatable("message.avatarbending.earth.shackles_need_rooted"), true);
            }
            return;
        }
        float release = EarthCastContext.release(player);
        EarthBindings.bind(target, EarthBindings.Kind.SLAB_SHACKLES,
                EarthRules.scaledTicks(SHACKLE_TICKS, release, 400), player);
        EarthParticles.crumble(level, target.position().add(0, target.getBbHeight() * 0.6, 0),
                Blocks.STONE.defaultBlockState(), 14);
        EarthSoundCues.play(level, target.position(), familyPath(), "impact", 1.0f, 0.8f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new SlabShackles());
        registry.register(new SlabShacklesSlabShackles());
```

Lang:

```json
  "ability.avatarbending.slab_shackles": "Slab Shackles",
  "ability.avatarbending.slab_shackles_slab_shackles": "Slab Shackles: Arm Slabs",
  "message.avatarbending.earth.shackles_need_rooted": "Slab shackles only close on a rooted, downed or slowed target"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*SlabShacklesDefinitionTest*" --console=plain` — Expected: PASS.

- [ ] **Step 3: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/SlabShacklesGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.world.earth.EarthBindings;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 10: Slab Shackles (#6). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SlabShacklesGameTests {

    private SlabShacklesGameTests() {}

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 40)
    public static void slabShacklesRockCuffsRootTheTarget(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles", 0f);
            h.assertTrue(EarthBindings.isBound(husk) && EarthBindings.kind(husk) == EarthBindings.Kind.ROCK_CUFFS,
                    "rock cuffs must bind the target");
            double x = husk.getX();
            husk.teleportTo(x + 2.0, husk.getY(), husk.getZ());
            h.runAtTickTime(6, () -> {
                h.assertTrue(Math.abs(husk.getX() - x) < 0.4, "a cuffed target stays rooted to the spot");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles", timeoutTicks = 60)
    public static void slabShacklesEarthSinkingPullsTheTargetDown(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            double y = husk.getY();
            EarthTestSupport.cast(caster, "slab_shackles", 1f);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).isAir() && EarthTestSupport.at(h, 8, 3, 9).isAir(),
                    "a full hold sinks the target two blocks into a real pit");
            h.assertTrue(husk.getY() <= y - 1.9, "the target is forced down into the ground, y " + y + " -> " + husk.getY());
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.EARTH_SINKING, "and held there");
            h.runAtTickTime(40, () -> {
                h.assertTrue(EarthTestSupport.at(h, 8, 4, 9).isAir(), "the pit stays");
                h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles")
    public static void slabShacklesRefusedOnAFreeTarget(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles_slab_shackles", 0f);
            h.assertFalse(EarthBindings.isBound(husk), "slab shackles only land on a rooted, downed or slowed target");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles")
    public static void slabShacklesCloseOnACuffedTarget(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "slab_shackles");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(3, () -> {
            EarthTestSupport.cast(caster, "slab_shackles", 0f);
            EarthTestSupport.cast(caster, "slab_shackles_slab_shackles", 0f);
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.SLAB_SHACKLES, "a cuffed target can be shackled");
            h.assertTrue(husk.hasEffect(MobEffects.WEAKNESS), "the slabs pin the arms");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "slab_shackles")
    public static void slabShacklesCancelTheWearersAttacks(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 2.5, 5, 2.5, 0f, 0f);
        LivingEntity shackled = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        LivingEntity free = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 5, 8));
        LivingEntity victim = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 5, 10));
        EarthBindings.bind(shackled, EarthBindings.Kind.SLAB_SHACKLES, 100, caster);

        LivingAttackEvent fromShackled = new LivingAttackEvent(victim, h.getLevel().damageSources().mobAttack(shackled), 3f);
        LivingAttackEvent fromFree = new LivingAttackEvent(victim, h.getLevel().damageSources().mobAttack(free), 3f);
        MinecraftForge.EVENT_BUS.post(fromShackled);
        MinecraftForge.EVENT_BUS.post(fromFree);

        h.assertTrue(fromShackled.isCanceled(), "a shackled creature's attack must be cancelled");
        h.assertFalse(fromFree.isCanceled(), "control: a free creature's attack goes through");
        h.succeed();
    }
}
```

- [ ] **Step 4: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +5.

Prove the guards can fail: `slabShacklesRefusedOnAFreeTarget` — delete the `rootedDownedOrSlowed` check → red; `slabShacklesCancelTheWearersAttacks` — remove `@SubscribeEvent` from `EarthBindings.onAttack` → red; `slabShacklesEarthSinkingPullsTheTargetDown` — delete the `teleportTo` line → red.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/ability/earth/SlabShackles.java src/main/java/com/avatarbending/ability/earth/SlabShacklesSlabShackles.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/SlabShacklesGameTests.java src/test/java/com/avatarbending/ability/earth/SlabShacklesDefinitionTest.java
git commit -m "feat(earth): add Slab Shackles with rock cuffs, earth sinking and arm slabs

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 11: Mire (#7) — quicksand and soft landing, thick mud, mudbending

Earth spec ability 7, **Mire** — canon *quicksand*, *thick mud*, *mudbending*. L: turn a patch of ground to **quicksand** — also a soft landing for yourself from a height. R: **thick mud**, sticky and slowing rather than sinking. Shift: **mudbending** — gather a bolus of mud and throw it, blinding (Toph and Katara pushing the drill slurry back; Toph in the swamp with Korra).

**Ruling (quicksand block):** vanilla has no quicksand, so 3B adds `avatarbending:quicksand` (looks like sand; no collision; anything inside is slowed to a crawl and sinks; being inside resets fall distance — the soft landing) and `avatarbending:thick_mud` (mud look, walk speed x0.35, jump x0.5). Both have no loot table (nothing earthbent is farmable) and no item. Mire converts soil and sand only (`EarthConversions.mireable`), top two layers for quicksand, top layer for thick mud; the patch is permanent (permanent tier) and bendable again. Cost if wrong: two block textures to author later.

**Ruling (soft landing trigger):** casting Mire while falling (not on ground, fall distance > 3) turns the ground beneath the bender to quicksand instead of the aimed patch. Cost if wrong: none.

**Files:**
- Create: `src/main/java/com/avatarbending/block/earth/QuicksandBlock.java`
- Modify (3C's file, append): `src/main/java/com/avatarbending/registry/EarthBlocks.java`
- Create: `src/main/resources/assets/avatarbending/blockstates/quicksand.json`, `thick_mud.json`
- Create: `src/main/resources/assets/avatarbending/models/block/quicksand.json`, `thick_mud.json`
- Modify (3A's tag, append): `src/main/resources/data/avatarbending/tags/blocks/bendable.json`
- Create: `src/main/java/com/avatarbending/ability/earth/Mire.java`, `MireThickMud.java`, `MireMudbending.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/MireGameTests.java`
- Test: `src/test/java/com/avatarbending/ability/earth/MireDefinitionTest.java`

**Interfaces:**
- Consumes: D3 `surfacePick`; C1 `EarthBlocks.BLOCKS`; Tasks 2-5 (`EarthStates.mireable`, construct `mud()`).
- Produces: `EarthBlocks.QUICKSAND`, `EarthBlocks.THICK_MUD`; `QuicksandBlock`; ids `avatarbending:mire` (ADEPT, 12 chi, 60 t), `avatarbending:mire_thick_mud` (ADEPT, MODIFIER, 12 chi, 60 t), `avatarbending:mire_mudbending` (ADEPT, SHIFT, 8 chi, 30 t).

- [ ] **Step 1: Write the failing definition test**

`src/test/java/com/avatarbending/ability/earth/MireDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MireDefinitionTest {
    @Test
    void mireFamilyHasThickMudAndMudbending() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:mire").orElseThrow().requiredTier());
        Ability mud = Abilities.REGISTRY.get("avatarbending:mire_thick_mud").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, mud.variant());
        assertEquals("avatarbending:mire", mud.family());
        Ability bolus = Abilities.REGISTRY.get("avatarbending:mire_mudbending").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, bolus.variant());
        assertEquals("avatarbending:mire", bolus.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*MireDefinitionTest*" --console=plain`
Expected: FAIL.

- [ ] **Step 2: Blocks and assets**

`src/main/java/com/avatarbending/block/earth/QuicksandBlock.java`:

```java
package com.avatarbending.block.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Earthbent quicksand (earth spec #7 <i>quicksand</i>): looks like sand, but anything that steps
 * on it sinks into it at a crawl. Being inside it resets fall distance — Mire's soft landing
 * ("also a soft landing for yourself from a height"). Made only by earthbending; drops nothing.
 */
public class QuicksandBlock extends Block {
    private static final Vec3 STUCK = new Vec3(0.5, 0.35, 0.5);

    public QuicksandBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.makeStuckInBlock(state, STUCK);
    }
}
```

Append to `src/main/java/com/avatarbending/registry/EarthBlocks.java` (import `com.avatarbending.block.earth.QuicksandBlock`):

```java
    /** Plan 3B Mire: earthbent quicksand (no item, drops nothing). */
    public static final RegistryObject<Block> QUICKSAND = BLOCKS.register("quicksand",
            () -> new QuicksandBlock(BlockBehaviour.Properties.copy(Blocks.SAND).noLootTable()
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)));

    /** Plan 3B Mire: thick mud, sticky and slowing (no item, drops nothing). */
    public static final RegistryObject<Block> THICK_MUD = BLOCKS.register("thick_mud",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.MUD).speedFactor(0.35f).jumpFactor(0.5f).noLootTable()));
```

`src/main/resources/assets/avatarbending/blockstates/quicksand.json`:

```json
{
  "variants": {
    "": { "model": "avatarbending:block/quicksand" }
  }
}
```

`src/main/resources/assets/avatarbending/models/block/quicksand.json`:

```json
{
  "parent": "minecraft:block/cube_all",
  "textures": {
    "all": "minecraft:block/sand"
  }
}
```

`src/main/resources/assets/avatarbending/blockstates/thick_mud.json`:

```json
{
  "variants": {
    "": { "model": "avatarbending:block/thick_mud" }
  }
}
```

`src/main/resources/assets/avatarbending/models/block/thick_mud.json`:

```json
{
  "parent": "minecraft:block/cube_all",
  "textures": {
    "all": "minecraft:block/mud"
  }
}
```

In `src/main/resources/data/avatarbending/tags/blocks/bendable.json` append `"avatarbending:quicksand"` and `"avatarbending:thick_mud"` to `values`.

- [ ] **Step 3: Implement the three Mire classes**

`src/main/java/com/avatarbending/ability/earth/Mire.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Earth spec ability 7, <b>Mire</b> — canon <i>quicksand</i>. L: the aimed patch of soil or sand
 * (3x3, two deep; held: 5x5) turns to quicksand that swallows whoever stands on it. Cast while
 * falling from a height and the ground beneath the bender turns to quicksand instead — a soft
 * landing.
 *
 * <p>Animation reference (P-3): Palms down and low, fingers spread, wrists rolling in small
 * alternating circles — the one earth form with a wet, churning quality.
 */
public class Mire extends EarthAbility {
    static final double RANGE = 12.0;
    static final int CAP = 60;

    public Mire() {
        super("mire", "mire", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 12f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        boolean softLanding = !player.onGround() && player.fallDistance > 3f;
        BlockPos centre;
        if (softLanding) {
            centre = EarthTargets.groundBelow(level, player.blockPosition(), 24);
        } else {
            Targeting.SurfacePick pick = Targeting.surfacePick(player, EarthCastContext.range(player, RANGE));
            if (pick == null || pick.face() != Direction.UP) return;
            centre = pick.surface();
        }
        if (centre == null) return;
        int r = EarthRules.held(ctx.charge()) ? 2 : 1;
        BlockState quicksand = EarthBlocks.QUICKSAND.get().defaultBlockState();
        BlockState surface = level.getBlockState(centre);
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), CAP)) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int depth = 0; depth <= 1; depth++) {
                        BlockPos p = centre.offset(dx, -depth, dz);
                        if (EarthStates.mireable(level.getBlockState(p))) s.convert(p, quicksand, Direction.UP);
                    }
                }
            }
        }
        EarthParticles.dust(level, Vec3.atCenterOf(centre.above()), surface, 12, r);
        EarthSoundCues.play(level, Vec3.atCenterOf(centre), familyPath(), "loop", 0.9f, 0.8f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/MireThickMud.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Mire's R modifier — canon <i>thick mud</i>: the aimed 3x3 of soil or sand becomes thick mud,
 * "sticky and slowing rather than sinking".
 *
 * <p>Animation reference (P-3): the Mire churn, slower, palms pressing flat.
 */
public class MireThickMud extends EarthAbility {
    static final double RANGE = 12.0;

    public MireThickMud() {
        super("mire_thick_mud", "mire", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 12f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Targeting.SurfacePick pick = Targeting.surfacePick(player, EarthCastContext.range(player, RANGE));
        if (pick == null || pick.face() != Direction.UP) return;
        BlockState mud = EarthBlocks.THICK_MUD.get().defaultBlockState();
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 9)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = pick.surface().offset(dx, 0, dz);
                    if (EarthStates.mireable(level.getBlockState(p))) s.convert(p, mud, Direction.UP);
                }
            }
        }
        EarthParticles.dust(level, Vec3.atCenterOf(pick.adjacent()), mud, 10, 1.0);
        EarthSoundCues.play(level, Vec3.atCenterOf(pick.surface()), familyPath(), "impact", 0.8f, 0.7f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/MireMudbending.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Mire's shift variant — canon <i>mudbending</i>: a bolus of soil is gathered into mud and thrown;
 * it blinds and slows whoever it hits and splatters (it never becomes a block).
 *
 * <p>Animation reference (P-3): the churn gathered into both palms, then a two-handed push.
 */
public class MireMudbending extends EarthAbility {
    public MireMudbending() {
        super("mire_mudbending", "mire", AbilityVariant.SHIFT, MasteryTier.ADEPT, 8f, 30);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
            BlockPos source = EarthTargets.bendableSource(player, s, 5.0);
            if (source == null || !EarthStates.mireable(level.getBlockState(source))) {
                EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
                return;
            }
            EarthEditSession.Take take = s.take(source, Direction.UP);
            if (!take.construct()) return;
            EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player, Vec3.atBottomCenterOf(source),
                            Blocks.MUD.defaultBlockState(), id(), 60)
                    .damage(1f, 0.2).mud().phantom().rise(3, 1.4);
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 0.9f, 1.2f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new Mire());
        registry.register(new MireThickMud());
        registry.register(new MireMudbending());
```

Lang:

```json
  "ability.avatarbending.mire": "Mire",
  "ability.avatarbending.mire_thick_mud": "Mire: Thick Mud",
  "ability.avatarbending.mire_mudbending": "Mire: Mudbending",
  "block.avatarbending.quicksand": "Quicksand",
  "block.avatarbending.thick_mud": "Thick Mud"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*MireDefinitionTest*" --console=plain` — Expected: PASS.

- [ ] **Step 4: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/MireGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.EarthBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 11: Mire (#7). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class MireGameTests {

    private MireGameTests() {}

    private static int countIn(GameTestHelper h, Block b, int y0, int y1) {
        int n = 0;
        for (int y = y0; y <= y1; y++) n += EarthTestSupport.count(h, b, y);
        return n;
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 60)
    public static void mireTurnsTheGroundToQuicksand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "mire");

        EarthTestSupport.cast(caster, "mire", 0f);

        Block qs = EarthBlocks.QUICKSAND.get();
        h.assertTrue(countIn(h, qs, 3, 4) == 18, "a 3x3 patch two deep must become quicksand, got " + countIn(h, qs, 3, 4));
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(qs), "centred on the aim");
        h.runAtTickTime(40, () -> {
            h.assertTrue(countIn(h, qs, 3, 4) == 18, "the quicksand stays");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 80)
    public static void mireQuicksandSwallowsWhoeverStandsOnIt(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "mire");
        EarthTestSupport.cast(caster, "mire", 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        h.runAtTickTime(60, () -> {
            double y = h.relativeVec(husk.position()).y;
            h.assertTrue(y < 4.5, "the husk must have sunk into the quicksand, relative y " + y);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire")
    public static void mireSoftLandingForAFallingBender(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 11, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "mire");
        caster.setOnGround(false);
        caster.fallDistance = 10f;

        EarthTestSupport.cast(caster, "mire", 0f);

        BlockPos landing = h.absolutePos(new BlockPos(8, 4, 8));
        h.assertTrue(h.getLevel().getBlockState(landing).is(EarthBlocks.QUICKSAND.get()),
                "falling, the bender turns the ground beneath them to quicksand");
        EarthBlocks.QUICKSAND.get().entityInside(h.getLevel().getBlockState(landing), h.getLevel(), landing, caster);
        h.assertTrue(caster.fallDistance == 0f, "landing in the quicksand cancels the fall");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire")
    public static void mireThickMudSlowsRatherThanSinks(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "mire");

        EarthTestSupport.cast(caster, "mire_thick_mud", 0f);

        Block mud = EarthBlocks.THICK_MUD.get();
        h.assertTrue(EarthTestSupport.count(h, mud, 4) == 9, "a 3x3 of thick mud");
        h.assertTrue(mud.getSpeedFactor() < 0.5f, "thick mud is sticky and slowing");
        h.assertFalse(EarthTestSupport.at(h, 8, 4, 8).getCollisionShape(h.getLevel(), h.absolutePos(new BlockPos(8, 4, 8))).isEmpty(),
                "thick mud does not swallow: it has a floor");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire", timeoutTicks = 60)
    public static void mireMudbendingBlindsAndSplatters(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "mire");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));

        EarthTestSupport.cast(caster, "mire_mudbending", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(), "the bolus is gathered from the ground");
        h.runAtTickTime(30, () -> {
            h.assertTrue(husk.hasEffect(MobEffects.BLINDNESS), "the mud bolus blinds");
            h.assertTrue(countIn(h, Blocks.MUD, 4, 6) == 0, "the bolus splatters: it never becomes a mud block");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "mire")
    public static void mireLeavesStoneAlone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 22f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "mire");
        EarthTestSupport.cast(caster, "mire", 0f);
        h.assertTrue(countIn(h, EarthBlocks.QUICKSAND.get(), 3, 4) == 0, "stone cannot be turned to quicksand");
        h.succeed();
    }
}
```

- [ ] **Step 5: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +6.

Prove the guards can fail: `mireSoftLandingForAFallingBender` — make `QuicksandBlock.entityInside` do nothing → red; `mireQuicksandSwallowsWhoeverStandsOnIt` — return `Shapes.block()` from `getCollisionShape` → red; `mireLeavesStoneAlone` — drop the `mireable` check → red.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/block/earth/QuicksandBlock.java src/main/java/com/avatarbending/registry/EarthBlocks.java src/main/resources/assets/avatarbending/blockstates/quicksand.json src/main/resources/assets/avatarbending/blockstates/thick_mud.json src/main/resources/assets/avatarbending/models/block/quicksand.json src/main/resources/assets/avatarbending/models/block/thick_mud.json src/main/resources/data/avatarbending/tags/blocks/bendable.json src/main/java/com/avatarbending/ability/earth/Mire.java src/main/java/com/avatarbending/ability/earth/MireThickMud.java src/main/java/com/avatarbending/ability/earth/MireMudbending.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/MireGameTests.java src/test/java/com/avatarbending/ability/earth/MireDefinitionTest.java
git commit -m "feat(earth): add Mire with quicksand soft landing, thick mud and mudbending

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 12: Earth Wave (#8) — ride the wave, outward surge, earth elevator, stair folding

Earth spec ability 8, **Earth Wave** — canon *earth wave / earth skating*, *earth elevator*, *stair folding*. L hold: raise a wave of earth and ride it. R: force the wave outward as an offensive surge (General Fong). Shift: **earth elevator** — slide the chunk you are standing on up a vertical face (Aang and Toph scaling the Ba Sing Se walls); **stair folding** when aimed at a staircase, collapsing it into a slide. Passive **Concentration**: "the earth wave costs enormous energy and the slightest distraction loses control" — taking damage while riding ends it and dismounts the player.

**Ruling (the ridden wave is a construct):** the wave is an `EarthWaveConstruct` the bender rides; it rolls over the terrain (stepping up one block, down up to two, stopped by walls) and leaves the ground as it was — the earth tier for "earth skating" is the construct tier (a mound carried along), so riding does not carve permanent highways. It drains 0.4 chi per tick (the "enormous energy") and ends when chi runs out, when its time is up, or on any damage to the rider. It also offers each new ground block it rolls onto to `EarthPulses` (`WAVE`) — earth spec 4 names Earth Wave at a chute pad. Cost if wrong: permanent trail on request.

**Ruling (stair folding):** each connected stone-family stair block (26-neighbour flood, cap 16) is converted into its material's bottom slab — Minecraft has no slope block, so a stair folds flat into a walkable half-height ramp. Task 12 adds the stone-family stairs to the `bendable` tag. Cost if wrong: the fold target block.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/earth/EarthWaveConstruct.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthWaveEvents.java`
- Modify (3D's file, append): `src/main/java/com/avatarbending/registry/EarthEntities.java`
- Create: `src/main/java/com/avatarbending/client/earth/EarthWaveRenderer.java`
- Modify: `src/main/java/com/avatarbending/client/earth/EarthRenderers.java`
- Modify (3A's tag, append): `src/main/resources/data/avatarbending/tags/blocks/bendable.json`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthWave.java`, `EarthWaveOutwardSurge.java`, `EarthWaveEarthElevator.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthWaveGameTests.java`
- Test: `src/test/java/com/avatarbending/ability/earth/EarthWaveDefinitionTest.java`

**Interfaces:**
- Consumes: D4 `BendingConstruct`, `hitOnce`; A12 `EarthPulseKind.WAVE`; E5 hero cue `earth_grind_loop`; Tasks 2-5 (`EarthStates.folded`).
- Produces: `EarthEntities.EARTH_WAVE`; `EarthWaveConstruct.launch(ServerLevel, EntityType<EarthWaveConstruct>, ServerPlayer rider, BlockState ground, int life)`, `collapse()`, `carried()`; `EarthWaveEvents.onHurt`; ids `avatarbending:earth_wave` (ADEPT, 16 chi, 80 t), `avatarbending:earth_wave_outward_surge` (ADEPT, MODIFIER, 16 chi, 80 t), `avatarbending:earth_wave_earth_elevator` (ADEPT, SHIFT, 14 chi, 60 t).

- [ ] **Step 1: Write the failing definition test**

`src/test/java/com/avatarbending/ability/earth/EarthWaveDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthWaveDefinitionTest {
    @Test
    void earthWaveFamilyHasSurgeAndElevator() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:earth_wave").orElseThrow().requiredTier());
        Ability surge = Abilities.REGISTRY.get("avatarbending:earth_wave_outward_surge").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, surge.variant());
        assertEquals("avatarbending:earth_wave", surge.family());
        Ability elevator = Abilities.REGISTRY.get("avatarbending:earth_wave_earth_elevator").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, elevator.variant());
        assertEquals("avatarbending:earth_wave", elevator.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*EarthWaveDefinitionTest*" --console=plain`
Expected: FAIL.

- [ ] **Step 2: The wave construct, the concentration handler, registration and renderer**

`src/main/java/com/avatarbending/entity/earth/EarthWaveConstruct.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;

/**
 * The ridden earth wave (earth spec #8, canon <i>earth wave / earth skating</i>): a mound of the
 * ground's own block that carries its bender along the look direction over the terrain. It costs
 * enormous energy (chi every tick) and any damage to the rider breaks it ({@code EarthWaveEvents}).
 * Creatures in its path are bumped aside once each.
 */
public class EarthWaveConstruct extends BendingConstruct {
    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(EarthWaveConstruct.class, EntityDataSerializers.BLOCK_STATE);

    public static final double SPEED = 0.55;
    public static final float CHI_PER_TICK = 0.4f;
    private static final float BUMP_DAMAGE = 2f;

    @Nullable private BlockPos lastGround;
    private WeakReference<ServerPlayer> ownerRef = new WeakReference<>(null);

    public EarthWaveConstruct(EntityType<? extends EarthWaveConstruct> type, Level level) {
        super(type, level);
    }

    public static EarthWaveConstruct launch(ServerLevel level, EntityType<EarthWaveConstruct> type,
                                            ServerPlayer rider, BlockState ground, int life) {
        EarthWaveConstruct wave = BendingConstruct.spawn(level, type, rider,
                new net.minecraft.resources.ResourceLocation("avatarbending:earth_wave"), rider.position(), life);
        wave.ownerRef = new WeakReference<>(rider);
        wave.entityData.set(DATA_STATE, ground);
        rider.startRiding(wave, true);
        return wave;
    }

    public BlockState carried() { return this.entityData.get(DATA_STATE); }

    @Override
    @Nullable
    public ServerPlayer owner() {
        ServerPlayer direct = ownerRef.get();
        if (direct != null && !direct.isRemoved()) return direct;
        return super.owner();
    }

    @Override
    protected void constructTick() {
        Entity first = getFirstPassenger();
        if (!(first instanceof ServerPlayer rider) || !rider.isAlive()) {
            collapse();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        boolean paid = BenderData.of(rider).resolve().map(d -> d.state().chi().spend(CHI_PER_TICK)).orElse(false);
        if (!paid) {
            collapse();
            return;
        }
        Vec3 dir = EarthTargets.horizontalLook(rider);
        double nx = getX() + dir.x * SPEED;
        double nz = getZ() + dir.z * SPEED;
        BlockPos ground = EarthTargets.groundBelow(level, BlockPos.containing(nx, getY() + 1.5, nz), 4);
        if (ground == null) {
            collapse();
            return;
        }
        double ny = ground.getY() + 1.0;
        if (ny - getY() > 1.01) {
            collapse();
            return;
        }
        setPos(nx, ny, nz);
        if (!ground.equals(lastGround)) {
            lastGround = ground.immutable();
            EarthPulses.deliver(level, ground, rider, EarthPulseKind.WAVE);
            EarthParticles.dust(level, position(), level.getBlockState(ground), 4, 0.5);
        }
        for (LivingEntity hit : hitOnce(getBoundingBox().inflate(0.5, 0.5, 0.5).move(dir.x, 0, dir.z),
                BUMP_DAMAGE, EarthDamage.source(level, this, rider))) {
            if (hit == rider) continue;
            hit.setDeltaMovement(hit.getDeltaMovement().add(dir.z * 0.6, 0.3, -dir.x * 0.6));
            hit.hurtMarked = true;
        }
    }

    /** The bender loses control: the wave falls apart and the rider is dropped. */
    public void collapse() {
        if (isRemoved()) return;
        ejectPassengers();
        if (level() instanceof ServerLevel level) EarthParticles.crumble(level, position(), carried(), 12);
        discard();
    }

    @Override
    protected void onExpire() {
        ejectPassengers();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    public double getPassengersRidingOffset() {
        return getBbHeight();
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, Blocks.DIRT.defaultBlockState());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.life = 0; // a ridden wave cannot survive a reload without its rider
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthWaveEvents.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Earth spec passive <b>Concentration</b>: "the earth wave costs enormous energy and the slightest
 * distraction loses control" — any damage to a rider collapses the wave and dismounts them.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthWaveEvents {
    private EarthWaveEvents() {}

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide) return;
        if (e.getVehicle() instanceof EarthWaveConstruct wave) wave.collapse();
    }
}
```

Append to `src/main/java/com/avatarbending/registry/EarthEntities.java` (import `com.avatarbending.entity.earth.EarthWaveConstruct`):

```java
    /** Plan 3B: the ridden earth wave. */
    public static final RegistryObject<EntityType<EarthWaveConstruct>> EARTH_WAVE =
            ENTITIES.register("earth_wave", () -> EntityType.Builder
                    .<EarthWaveConstruct>of(EarthWaveConstruct::new, MobCategory.MISC)
                    .sized(1.4f, 0.6f).clientTrackingRange(64).updateInterval(1)
                    .build(com.avatarbending.AvatarBending.MODID + ":earth_wave"));
```

`src/main/java/com/avatarbending/client/earth/EarthWaveRenderer.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** P-15: the wave is a low mound of the ground's own block under the rider. */
public class EarthWaveRenderer extends EntityRenderer<EarthWaveConstruct> {
    private final BlockRenderDispatcher blocks;

    public EarthWaveRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.7f;
    }

    @Override
    public void render(EarthWaveConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState state = entity.carried();
        if (state.getRenderShape() == RenderShape.MODEL) {
            float w = entity.getBbWidth();
            float h = entity.getBbHeight();
            pose.pushPose();
            pose.translate(-w / 2.0, 0.0, -w / 2.0);
            pose.scale(w, h, w);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EarthWaveConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
```

In `EarthRenderers.register` add:

```java
        event.registerEntityRenderer(EarthEntities.EARTH_WAVE.get(), EarthWaveRenderer::new);
```

In `src/main/resources/data/avatarbending/tags/blocks/bendable.json` append to `values` (stone-family stairs; duplicates with 3A's entries are harmless):

```json
    "minecraft:stone_stairs", "minecraft:cobblestone_stairs", "minecraft:stone_brick_stairs",
    "minecraft:mossy_stone_brick_stairs", "minecraft:mossy_cobblestone_stairs",
    "minecraft:andesite_stairs", "minecraft:polished_andesite_stairs",
    "minecraft:granite_stairs", "minecraft:polished_granite_stairs",
    "minecraft:diorite_stairs", "minecraft:polished_diorite_stairs",
    "minecraft:sandstone_stairs", "minecraft:smooth_sandstone_stairs",
    "minecraft:red_sandstone_stairs", "minecraft:smooth_red_sandstone_stairs",
    "minecraft:cobbled_deepslate_stairs", "minecraft:polished_deepslate_stairs",
    "minecraft:deepslate_brick_stairs", "minecraft:deepslate_tile_stairs", "minecraft:mud_brick_stairs"
```

- [ ] **Step 3: Implement the three Earth Wave classes**

`src/main/java/com/avatarbending/ability/earth/EarthWave.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth spec ability 8, <b>Earth Wave</b> — canon <i>earth wave / earth skating</i>: a wave of the
 * ground rises under the bender and carries them (Aang and Toph riding). Holding longer rides
 * longer. Concentration: any damage ends it.
 *
 * <p>Animation reference (P-3): Surfer's stance turned inward: lead knee deep, rear leg extended and
 * straight, trunk rotated to face the direction of travel, both arms trailing back and down as if
 * dragging the ground along.
 */
public class EarthWave extends EarthAbility {
    public EarthWave() {
        super("earth_wave", "earth_wave", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 16f, 80);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (player.isPassenger()) return;
        BlockPos ground = EarthTargets.groundUnder(player, 1);
        if (ground == null || !EarthTargets.bendableAt(level, ground)) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        int life = EarthRules.scaledTicks(60 + Math.round(100 * Math.min(1f, ctx.charge())),
                EarthCastContext.release(player), 400);
        EarthWaveConstruct.launch(level, EarthEntities.EARTH_WAVE.get(), player, level.getBlockState(ground), life);
        EarthSoundCues.hero(level, player.position(), "earth_grind_loop", 1.0f, 1.0f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthWaveOutwardSurge.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Earth Wave's R modifier — the wave forced outward as an offensive surge (General Fong's outward
 * surge): a three-wide swell races forward, throwing creatures along it, and crashes into a
 * two-high berm of real earth where it ends.
 *
 * <p>Animation reference (P-3): the wave stance, both arms thrown forward from the trailing position.
 */
public class EarthWaveOutwardSurge extends EarthAbility {
    static final float DAMAGE = 4f;

    public EarthWaveOutwardSurge() {
        super("earth_wave_outward_surge", "earth_wave", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 16f, 80);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        int length = Math.max(5, Math.min(14, Math.round(8 * EarthRules.clampRelease(release))));
        Vec3 dir = EarthTargets.horizontalLook(player);
        Direction rightDir = player.getDirection().getClockWise();
        Vec3 right = new Vec3(rightDir.getStepX(), 0, rightDir.getStepZ());
        Vec3 start = player.position();
        Set<UUID> struck = new HashSet<>();
        float damage = EarthRules.scaled(DAMAGE, release);
        for (int i = 1; i <= length; i++) {
            final int step = i;
            final boolean last = i == length;
            EarthScheduler.schedule(level, i, () -> {
                for (int w = -1; w <= 1; w++) {
                    Vec3 at = start.add(dir.scale(step + 1)).add(right.scale(w));
                    BlockPos ground = EarthTargets.groundBelow(level, BlockPos.containing(at.x, at.y + 0.5, at.z), 3);
                    if (ground == null) continue;
                    EarthParticles.dust(level, Vec3.atCenterOf(ground.above()), level.getBlockState(ground), 4, 0.4);
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(ground.above()).inflate(0.3, 1.0, 0.3), e -> e != player && e.isAlive())) {
                        if (!struck.add(e.getUUID())) continue;
                        e.hurt(EarthDamage.source(player), damage);
                        e.setDeltaMovement(e.getDeltaMovement().add(dir.x * 1.2, 0.3, dir.z * 1.2));
                        e.hurtMarked = true;
                    }
                    if (last) {
                        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 8)) {
                            s.raise(ground, Direction.UP, 2);
                        }
                    }
                }
            });
        }
        EarthSoundCues.hero(level, player.position(), "earth_grind_loop", 1.0f, 1.3f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthWaveEarthElevator.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Earth Wave's shift variant — canon <i>earth elevator</i>: the chunk of ground the bender stands
 * on slides up the adjacent vertical face to its top (Aang and Toph scaling the Ba Sing Se walls);
 * and <i>stair folding</i> when aimed at a staircase: connected stone stairs fold flat into a slide
 * (their material's slabs).
 *
 * <p>Animation reference (P-3): the wave stance held upright, palms pressing up.
 */
public class EarthWaveEarthElevator extends EarthAbility {
    static final int MAX_LIFT = 12;
    static final int FOLD_CAP = 16;
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    public EarthWaveEarthElevator() {
        super("earth_wave_earth_elevator", "earth_wave", AbilityVariant.SHIFT, MasteryTier.ADEPT, 14f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockHitResult hit = Targeting.raycastBlock(player, 6.0);
        if (hit.getType() == HitResult.Type.BLOCK && level.getBlockState(hit.getBlockPos()).is(BlockTags.STAIRS)) {
            foldStairs(player, level, hit.getBlockPos());
            return;
        }
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        int height = 0;
        for (Direction d : HORIZONTAL) {
            int h = 0;
            while (h < MAX_LIFT) {
                BlockPos p = feet.relative(d).above(h);
                if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()) break;
                h++;
            }
            height = Math.max(height, h);
        }
        if (height == 0) return;
        int got;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 3 * MAX_LIFT)) {
            got = s.raise(feet.below(), Direction.UP, height);
        }
        if (got > 0) player.teleportTo(player.getX(), player.getY() + got, player.getZ());
        EarthSoundCues.play(level, player.position(), familyPath(), "loop", 1.0f, 0.9f);
    }

    private void foldStairs(ServerPlayer player, ServerLevel level, BlockPos start) {
        Deque<BlockPos> open = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        open.add(start.immutable());
        seen.add(start.immutable());
        int folded = 0;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), FOLD_CAP)) {
            while (!open.isEmpty() && folded < FOLD_CAP) {
                BlockPos p = open.poll();
                BlockState state = level.getBlockState(p);
                if (!state.is(BlockTags.STAIRS)) continue;
                Optional<BlockState> slab = EarthStates.folded(state);
                if (slab.isPresent() && s.convert(p, slab.get(), Direction.UP) == EarthEditSession.Outcome.EDITED) folded++;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            BlockPos n = p.offset(dx, dy, dz);
                            if (seen.add(n) && level.getBlockState(n).is(BlockTags.STAIRS)) open.add(n);
                        }
                    }
                }
            }
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "impact", 0.9f, 1.1f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new EarthWave());
        registry.register(new EarthWaveOutwardSurge());
        registry.register(new EarthWaveEarthElevator());
```

Lang:

```json
  "ability.avatarbending.earth_wave": "Earth Wave",
  "ability.avatarbending.earth_wave_outward_surge": "Earth Wave: Outward Surge",
  "ability.avatarbending.earth_wave_earth_elevator": "Earth Wave: Earth Elevator",
  "entity.avatarbending.earth_wave": "Earth Wave"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*EarthWaveDefinitionTest*" --console=plain` — Expected: PASS.

- [ ] **Step 4: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthWaveGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Plan 3B Task 12: Earth Wave (#8). The rider is a channel-less networked player (see
 * {@link EarthTestSupport}); once riding, the level ticks it as a passenger, which only queues
 * packets on its connection.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWaveGameTests {

    private EarthWaveGameTests() {}

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveCarriesTheRiderAcrossTheGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

        EarthTestSupport.cast(caster, "earth_wave", 0f);

        h.assertTrue(caster.getVehicle() instanceof EarthWaveConstruct, "the bender must be riding the wave");
        EarthWaveConstruct wave = (EarthWaveConstruct) caster.getVehicle();
        double startZ = wave.getZ();
        float chiAfterCast = s.chi().get();
        h.runAtTickTime(15, () -> {
            h.assertTrue(wave.getZ() - startZ > 4.0, "the wave must travel along the look (+Z), moved " + (wave.getZ() - startZ));
            h.assertTrue(s.chi().get() < chiAfterCast, "riding the wave costs chi every tick");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 6).isAir(), "earth skating leaves the ground as it was");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave")
    public static void earthWaveAnyDamageEndsTheRide(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        EarthTestSupport.cast(caster, "earth_wave", 0f);
        EarthWaveConstruct wave = (EarthWaveConstruct) caster.getVehicle();
        h.assertTrue(wave != null, "setup: riding");

        MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(caster, h.getLevel().damageSources().generic(), 1f));

        h.assertFalse(caster.isPassenger(), "concentration: any damage dismounts the rider");
        h.assertTrue(wave.isRemoved(), "and the wave falls apart");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveOutwardSurgeCrashesIntoABerm(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        float start = husk.getHealth();

        EarthTestSupport.cast(caster, "earth_wave_outward_surge", 0f);

        h.runAtTickTime(30, () -> {
            h.assertTrue(husk.getHealth() < start, "the surge must strike a creature in its path");
            for (int x = 7; x <= 9; x++) {
                h.assertTrue(EarthTestSupport.at(h, x, 5, 11).is(Blocks.STONE) && EarthTestSupport.at(h, x, 6, 11).is(Blocks.STONE),
                        "the surge ends in a two-high berm, three wide (x=" + x + ")");
            }
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave")
    public static void earthWaveEarthElevatorClimbsTheWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int y = 5; y <= 7; y++) h.setBlock(9, y, 8, Blocks.STONE);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 60f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

        EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f);

        for (int y = 5; y <= 7; y++) {
            h.assertTrue(EarthTestSupport.at(h, 8, y, 8).is(Blocks.STONE), "the ground chunk rose beside the wall at y=" + y);
        }
        h.assertTrue(Math.abs(h.relativeVec(caster.position()).y - 8.0) < 0.01,
                "the bender rides it to the top of the wall, y=" + h.relativeVec(caster.position()).y);
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave")
    public static void earthWaveStairFoldingFlattensTheStaircase(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 5, 6, Blocks.STONE_BRICK_STAIRS);
        h.setBlock(8, 6, 7, Blocks.STONE_BRICK_STAIRS);
        h.setBlock(8, 7, 8, Blocks.STONE_BRICK_STAIRS);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

        EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 5, 6).is(Blocks.STONE_BRICK_SLAB)
                        && EarthTestSupport.at(h, 8, 6, 7).is(Blocks.STONE_BRICK_SLAB)
                        && EarthTestSupport.at(h, 8, 7, 8).is(Blocks.STONE_BRICK_SLAB),
                "every connected stair folds into a slab");
        h.succeed();
    }
}
```

- [ ] **Step 5: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +5. If `earthWaveCarriesTheRiderAcrossTheGround` crashes inside `ServerPlayer.tick` for the channel-less rider, STOP and report the stack trace (do not weaken the test): the fix is in the harness (e.g. giving the rider a game mode), not in the ability.

Prove the guards can fail: `earthWaveAnyDamageEndsTheRide` — remove `@SubscribeEvent` from `EarthWaveEvents.onHurt` → red; `earthWaveStairFoldingFlattensTheStaircase` — use 6-neighbours only in the flood → red; `earthWaveEarthElevatorClimbsTheWall` — drop the `teleportTo` → red.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/entity/earth/EarthWaveConstruct.java src/main/java/com/avatarbending/world/earth/EarthWaveEvents.java src/main/java/com/avatarbending/registry/EarthEntities.java src/main/java/com/avatarbending/client/earth/EarthWaveRenderer.java src/main/java/com/avatarbending/client/earth/EarthRenderers.java src/main/resources/data/avatarbending/tags/blocks/bendable.json src/main/java/com/avatarbending/ability/earth/EarthWave.java src/main/java/com/avatarbending/ability/earth/EarthWaveOutwardSurge.java src/main/java/com/avatarbending/ability/earth/EarthWaveEarthElevator.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/EarthWaveGameTests.java src/test/java/com/avatarbending/ability/earth/EarthWaveDefinitionTest.java
git commit -m "feat(earth): add Earth Wave riding with concentration, outward surge, earth elevator and stair folding

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 13: Timed earth statuses and Rock Gloves (#9) — stone hands, rock shoes, magnetization

Earth spec ability 9, **Rock Gloves** — canon *rock gloves*, *rock hanging*, *rock shoes*, *magnetization* (Long Feng and the Dai Li at Lake Laogai). L: fire the gloves as **detachable stone hands** that grab and restrain at a distance. R: **rock shoes** — slide fast along the ground, cling to sheer walls, hang from ceilings. Shift: **magnetization**, scale stone hands-free, including upside down. This task also adds the timed-status service the later statuses (dust-stepping, storm, seismic sense, armours, tunneling, meteor fall, line skating) plug into.

**Ruling (movement on the server):** clinging, hanging and climbing are applied server-side by toggling the player's synced no-gravity flag and setting velocity with `hurtMarked` (the client applies both); a sneak releases the grip. Everything is undone when the status ends, on logout, death, dimension change and server stop. Cost if wrong: slight rubber-banding at high ping.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/EarthStatus.java`
- Create: `src/main/java/com/avatarbending/core/earth/TimedFlags.java`
- Create: `src/main/java/com/avatarbending/world/earth/StatusBehaviour.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthStatuses.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthStatusTicker.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthGravity.java`
- Create: `src/main/java/com/avatarbending/world/earth/RockShoesBehaviour.java`
- Create: `src/main/java/com/avatarbending/world/earth/MagnetizationBehaviour.java`
- Modify: `src/main/java/com/avatarbending/world/earth/EarthSetup.java`
- Create: `src/main/java/com/avatarbending/ability/earth/RockGloves.java`, `RockGlovesRockShoes.java`, `RockGlovesMagnetization.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/RockGlovesGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/TimedFlagsTest.java`
- Test: `src/test/java/com/avatarbending/ability/earth/RockGlovesDefinitionTest.java`

**Interfaces:**
- Consumes: Tasks 2-5 (construct `grab`, `EarthTargets.adjacentBendableWall/bendableCeiling/onBendableGround`, `EarthSetup`).
- Produces:
  - `enum EarthStatus { SEISMIC_SENSE, ROCK_SHOES, MAGNETIZATION, DUST_STEPPING, SUMMON_THE_STORM, EARTH_ARMOR, EARTH_TUNNELING, METEOR_FALL, METAL_ARMOR, LINE_SKATING }`.
  - `TimedFlags<K extends Enum<K>>(Class<K>)`: `set(K, long until)`, `active(K, long now)`, `clear(K) -> boolean`, `expired(long now) -> List<K>`, `active(long now) -> List<K>`, `keys() -> List<K>`, `isEmpty()`.
  - `StatusBehaviour` (`start(ServerPlayer, float)`, `tick(ServerPlayer, float)`, `end(ServerPlayer)`, `NONE`).
  - `EarthStatuses.INDEFINITE`, `register(EarthStatus, StatusBehaviour)`, `apply(ServerPlayer, EarthStatus, int ticks, float magnitude)`, `has(Entity, EarthStatus)`, `magnitude(Entity, EarthStatus)`, `clear(ServerPlayer, EarthStatus)`, `clearAll(ServerPlayer)`, `tick(ServerPlayer)`.
  - `EarthGravity.hold(ServerPlayer)`, `release(ServerPlayer)`, `holding(ServerPlayer)`.
  - ids `avatarbending:rock_gloves` (ADEPT, 12 chi, 40 t), `avatarbending:rock_gloves_rock_shoes` (ADEPT, MODIFIER, 10 chi, 200 t), `avatarbending:rock_gloves_magnetization` (ADEPT, SHIFT, 14 chi, 300 t).

- [ ] **Step 1: Write the failing pure and definition tests**

`src/test/java/com/avatarbending/core/earth/TimedFlagsTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TimedFlagsTest {

    @Test
    void aFlagIsActiveUntilItsTick() {
        TimedFlags<EarthStatus> f = new TimedFlags<>(EarthStatus.class);
        f.set(EarthStatus.ROCK_SHOES, 100);
        assertTrue(f.active(EarthStatus.ROCK_SHOES, 99));
        assertFalse(f.active(EarthStatus.ROCK_SHOES, 100));
        assertFalse(f.active(EarthStatus.MAGNETIZATION, 0));
    }

    @Test
    void expiredListsOnlyFinishedFlags() {
        TimedFlags<EarthStatus> f = new TimedFlags<>(EarthStatus.class);
        f.set(EarthStatus.ROCK_SHOES, 10);
        f.set(EarthStatus.SEISMIC_SENSE, Long.MAX_VALUE);
        assertEquals(List.of(EarthStatus.ROCK_SHOES), f.expired(10));
        assertEquals(List.of(EarthStatus.SEISMIC_SENSE), f.active(10));
    }

    @Test
    void clearReportsWhetherSomethingWasSet() {
        TimedFlags<EarthStatus> f = new TimedFlags<>(EarthStatus.class);
        assertFalse(f.clear(EarthStatus.EARTH_ARMOR));
        f.set(EarthStatus.EARTH_ARMOR, 5);
        assertTrue(f.clear(EarthStatus.EARTH_ARMOR));
        assertTrue(f.isEmpty());
    }

    @Test
    void keysListsEverythingSetExpiredOrNot() {
        TimedFlags<EarthStatus> f = new TimedFlags<>(EarthStatus.class);
        f.set(EarthStatus.ROCK_SHOES, 1);
        f.set(EarthStatus.METEOR_FALL, 50);
        assertEquals(List.of(EarthStatus.ROCK_SHOES, EarthStatus.METEOR_FALL), f.keys());
    }
}
```

`src/test/java/com/avatarbending/ability/earth/RockGlovesDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RockGlovesDefinitionTest {
    @Test
    void rockGlovesFamilyHasShoesAndMagnetization() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:rock_gloves").orElseThrow().requiredTier());
        Ability shoes = Abilities.REGISTRY.get("avatarbending:rock_gloves_rock_shoes").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, shoes.variant());
        assertEquals("avatarbending:rock_gloves", shoes.family());
        Ability mag = Abilities.REGISTRY.get("avatarbending:rock_gloves_magnetization").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, mag.variant());
        assertEquals("avatarbending:rock_gloves", mag.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*TimedFlagsTest*" --tests "*RockGlovesDefinitionTest*" --console=plain`
Expected: FAIL (missing classes).

- [ ] **Step 2: Pure status model**

`src/main/java/com/avatarbending/core/earth/EarthStatus.java`:

```java
package com.avatarbending.core.earth;

/** Timed earth states a bender carries after casting (pure; behaviour lives in world.earth). */
public enum EarthStatus {
    SEISMIC_SENSE, ROCK_SHOES, MAGNETIZATION, DUST_STEPPING, SUMMON_THE_STORM,
    EARTH_ARMOR, EARTH_TUNNELING, METEOR_FALL, METAL_ARMOR, LINE_SKATING
}
```

`src/main/java/com/avatarbending/core/earth/TimedFlags.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Pure per-holder expiry bookkeeping: each key is active while {@code now < until}. */
public final class TimedFlags<K extends Enum<K>> {
    private final EnumMap<K, Long> until;

    public TimedFlags(Class<K> type) {
        this.until = new EnumMap<>(type);
    }

    public void set(K key, long untilTick) {
        until.put(key, untilTick);
    }

    public boolean active(K key, long now) {
        Long u = until.get(key);
        return u != null && now < u;
    }

    public boolean clear(K key) {
        return until.remove(key) != null;
    }

    public List<K> expired(long now) {
        List<K> out = new ArrayList<>();
        for (Map.Entry<K, Long> e : until.entrySet()) if (now >= e.getValue()) out.add(e.getKey());
        return out;
    }

    public List<K> active(long now) {
        List<K> out = new ArrayList<>();
        for (Map.Entry<K, Long> e : until.entrySet()) if (now < e.getValue()) out.add(e.getKey());
        return out;
    }

    public List<K> keys() {
        return new ArrayList<>(until.keySet());
    }

    public boolean isEmpty() {
        return until.isEmpty();
    }
}
```

Run the two unit tests again: Expected PASS for `TimedFlagsTest` (4); the definition test still fails until Step 5. Prove `aFlagIsActiveUntilItsTick` can fail: change `now < u` to `now <= u` → red; restore.

- [ ] **Step 3: The status service**

`src/main/java/com/avatarbending/world/earth/StatusBehaviour.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.server.level.ServerPlayer;

/** What an {@code EarthStatus} does while it is active. Registered in {@code EarthSetup}. */
public interface StatusBehaviour {
    StatusBehaviour NONE = new StatusBehaviour() {};

    default void start(ServerPlayer player, float magnitude) {}

    default void tick(ServerPlayer player, float magnitude) {}

    default void end(ServerPlayer player) {}
}
```

`src/main/java/com/avatarbending/world/earth/EarthStatuses.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.TimedFlags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Timed earth states per player (server thread only). Re-applying a status restarts it cleanly
 * (its behaviour's {@code end} runs before the new {@code start}). {@link #tick} is driven by
 * {@code EarthStatusTicker} every player tick and runs expiry first, then each active behaviour.
 */
public final class EarthStatuses {
    public static final int INDEFINITE = -1;

    private static final Map<UUID, TimedFlags<EarthStatus>> FLAGS = new HashMap<>();
    private static final Map<UUID, EnumMap<EarthStatus, Float>> MAGNITUDES = new HashMap<>();
    private static final EnumMap<EarthStatus, StatusBehaviour> BEHAVIOURS = new EnumMap<>(EarthStatus.class);

    private EarthStatuses() {}

    public static void register(EarthStatus status, StatusBehaviour behaviour) {
        BEHAVIOURS.put(status, behaviour);
    }

    public static void apply(ServerPlayer player, EarthStatus status, int ticks, float magnitude) {
        long now = player.level().getGameTime();
        TimedFlags<EarthStatus> flags = FLAGS.computeIfAbsent(player.getUUID(), k -> new TimedFlags<>(EarthStatus.class));
        if (flags.active(status, now)) behaviour(status).end(player);
        flags.set(status, ticks < 0 ? Long.MAX_VALUE : now + ticks);
        MAGNITUDES.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(EarthStatus.class)).put(status, magnitude);
        behaviour(status).start(player, magnitude);
    }

    public static boolean has(Entity entity, EarthStatus status) {
        TimedFlags<EarthStatus> flags = FLAGS.get(entity.getUUID());
        return flags != null && flags.active(status, entity.level().getGameTime());
    }

    public static float magnitude(Entity entity, EarthStatus status) {
        EnumMap<EarthStatus, Float> m = MAGNITUDES.get(entity.getUUID());
        Float v = m == null ? null : m.get(status);
        return v == null ? 0f : v;
    }

    public static void clear(ServerPlayer player, EarthStatus status) {
        TimedFlags<EarthStatus> flags = FLAGS.get(player.getUUID());
        if (flags != null && flags.clear(status)) behaviour(status).end(player);
    }

    public static void clearAll(ServerPlayer player) {
        TimedFlags<EarthStatus> flags = FLAGS.remove(player.getUUID());
        MAGNITUDES.remove(player.getUUID());
        if (flags != null) for (EarthStatus s : flags.keys()) behaviour(s).end(player);
    }

    public static void tick(ServerPlayer player) {
        TimedFlags<EarthStatus> flags = FLAGS.get(player.getUUID());
        if (flags == null) return;
        long now = player.level().getGameTime();
        for (EarthStatus s : flags.expired(now)) {
            flags.clear(s);
            behaviour(s).end(player);
        }
        for (EarthStatus s : flags.active(now)) behaviour(s).tick(player, magnitude(player, s));
    }

    static void reset() {
        FLAGS.clear();
        MAGNITUDES.clear();
    }

    private static StatusBehaviour behaviour(EarthStatus status) {
        return BEHAVIOURS.getOrDefault(status, StatusBehaviour.NONE);
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthStatusTicker.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Drives {@link EarthStatuses} every server player tick and clears them when a player leaves, dies or changes dimension. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthStatusTicker {
    private EarthStatusTicker() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            EarthStatuses.tick(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) EarthStatuses.clearAll(player);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) EarthStatuses.clearAll(player);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) EarthStatuses.clearAll(player);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        EarthStatuses.reset();
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthGravity.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Tracks which players earth has taken gravity away from (clinging, hanging, climbing,
 * tunneling), so it is only ever given back to players earth took it from.
 */
public final class EarthGravity {
    private static final Set<UUID> HELD = new HashSet<>();

    private EarthGravity() {}

    public static void hold(ServerPlayer player) {
        HELD.add(player.getUUID());
        player.setNoGravity(true);
        player.resetFallDistance();
    }

    public static void release(ServerPlayer player) {
        if (HELD.remove(player.getUUID())) player.setNoGravity(false);
    }

    public static boolean holding(ServerPlayer player) {
        return HELD.contains(player.getUUID());
    }
}
```

- [ ] **Step 4: Rock shoes and magnetization behaviours**

`src/main/java/com/avatarbending/world/earth/RockShoesBehaviour.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Rock shoes (earth spec #9, Dai Li): fast sliding on bendable ground; airborne against a bendable
 * wall or under a bendable ceiling the bender clings/hangs in place; sneaking lets go.
 */
public final class RockShoesBehaviour implements StatusBehaviour {
    static final UUID SLIDE_ID = UUID.fromString("5b0c6f2e-7d1a-4d0e-9d3a-3f1e8a6c2b01");

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean onEarth = player.onGround() && EarthTargets.onBendableGround(player);
        if (speed != null) {
            boolean has = speed.getModifier(SLIDE_ID) != null;
            if (onEarth && !has) {
                speed.addTransientModifier(new AttributeModifier(SLIDE_ID, "avatarbending rock shoes slide",
                        0.4, AttributeModifier.Operation.MULTIPLY_TOTAL));
            } else if (!onEarth && has) {
                speed.removeModifier(SLIDE_ID);
            }
        }
        boolean cling = !player.onGround() && !player.isShiftKeyDown()
                && (EarthTargets.adjacentBendableWall(player) != null || EarthTargets.bendableCeiling(player));
        if (cling) {
            EarthGravity.hold(player);
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.5, 0.0, v.z * 0.5);
            player.hurtMarked = true;
        } else {
            EarthGravity.release(player);
        }
    }

    @Override
    public void end(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLIDE_ID);
        EarthGravity.release(player);
    }
}
```

`src/main/java/com/avatarbending/world/earth/MagnetizationBehaviour.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Magnetization (earth spec #9): scale stone hands-free — against a bendable wall, look up to
 * climb and down to descend; under a bendable ceiling, hang upside down and walk along it.
 * Sneaking lets go.
 */
public final class MagnetizationBehaviour implements StatusBehaviour {
    @Override
    public void tick(ServerPlayer player, float magnitude) {
        Vec3 v = player.getDeltaMovement();
        if (!player.isShiftKeyDown() && EarthTargets.adjacentBendableWall(player) != null) {
            float pitch = player.getXRot();
            double vy = pitch < -20f ? 0.2 : pitch > 20f ? -0.2 : 0.0;
            EarthGravity.hold(player);
            player.setDeltaMovement(v.x * 0.6, vy, v.z * 0.6);
            player.hurtMarked = true;
        } else if (!player.isShiftKeyDown() && !player.onGround() && EarthTargets.bendableCeiling(player)) {
            EarthGravity.hold(player);
            player.setDeltaMovement(v.x * 0.8, 0.02, v.z * 0.8);
            player.hurtMarked = true;
        } else {
            EarthGravity.release(player);
        }
    }

    @Override
    public void end(ServerPlayer player) {
        EarthGravity.release(player);
    }
}
```

In `EarthSetup.install()` add after `EarthCastHook.install();`:

```java
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.ROCK_SHOES, new RockShoesBehaviour());
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.MAGNETIZATION, new MagnetizationBehaviour());
```

- [ ] **Step 5: Implement the three Rock Gloves classes**

`src/main/java/com/avatarbending/ability/earth/RockGloves.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Earth spec ability 9, <b>Rock Gloves</b> — canon <i>rock gloves</i>: stone hands are fired as
 * detachable gloves that grab and restrain a target at a distance, clinging to it until the grip
 * ends; then the stone falls and becomes a block again.
 *
 * <p>Animation reference (P-3): Dai Li posture throughout: upright, robed, minimal. A single flat
 * forward push of both palms launches the hands; the fingers close in the air.
 */
public class RockGloves extends EarthAbility {
    static final int GRAB_TICKS = 60;

    public RockGloves() {
        super("rock_gloves", "rock_gloves", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 12f, 40);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
            BlockPos source = EarthTargets.bendableSource(player, s, 5.0);
            if (source == null) return;
            EarthEditSession.Take take = s.take(source, Direction.UP);
            if (!take.construct()) return;
            EarthBlockConstruct glove = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                            Vec3.atBottomCenterOf(source), take.state(), id(), 200)
                    .damage(1f, 0).grab(EarthRules.scaledTicks(GRAB_TICKS, release, 200)).rise(2, 1.8);
            if (take.phantom()) glove.phantom();
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 0.9f, 1.2f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/RockGlovesRockShoes.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;

/**
 * Rock Gloves' R modifier — canon <i>rock shoes</i> / <i>rock hanging</i>: "slide fast along the
 * ground, cling to sheer walls, hang from ceilings" (behaviour: {@code RockShoesBehaviour}).
 *
 * <p>Animation reference (P-3): wall work performed hanging with the spine straight and the head
 * level — the stillness is the intimidation.
 */
public class RockGlovesRockShoes extends EarthAbility {
    public RockGlovesRockShoes() {
        super("rock_gloves_rock_shoes", "rock_gloves", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 10f, 200);
    }

    @Override
    public void execute(AbilityContext ctx) {
        EarthStatuses.apply(ctx.player(), EarthStatus.ROCK_SHOES,
                EarthRules.scaledTicks(400, EarthCastContext.release(ctx.player()), 1200), 1f);
        EarthSoundCues.play(ctx.player().serverLevel(), ctx.player().position(), familyPath(), "windup", 0.7f, 1.3f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/RockGlovesMagnetization.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;

/**
 * Rock Gloves' shift variant — canon <i>magnetization</i>: "scale stone hands-free, including
 * upside down" (behaviour: {@code MagnetizationBehaviour}). The Dai Li's verticality.
 *
 * <p>Animation reference (P-3): the Dai Li hanging posture, arms at the sides.
 */
public class RockGlovesMagnetization extends EarthAbility {
    public RockGlovesMagnetization() {
        super("rock_gloves_magnetization", "rock_gloves", AbilityVariant.SHIFT, MasteryTier.ADEPT, 14f, 300);
    }

    @Override
    public void execute(AbilityContext ctx) {
        EarthStatuses.apply(ctx.player(), EarthStatus.MAGNETIZATION,
                EarthRules.scaledTicks(600, EarthCastContext.release(ctx.player()), 1600), 1f);
        EarthSoundCues.play(ctx.player().serverLevel(), ctx.player().position(), familyPath(), "windup", 0.7f, 1.0f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new RockGloves());
        registry.register(new RockGlovesRockShoes());
        registry.register(new RockGlovesMagnetization());
```

Lang:

```json
  "ability.avatarbending.rock_gloves": "Rock Gloves",
  "ability.avatarbending.rock_gloves_rock_shoes": "Rock Gloves: Rock Shoes",
  "ability.avatarbending.rock_gloves_magnetization": "Rock Gloves: Magnetization"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*TimedFlagsTest*" --tests "*RockGlovesDefinitionTest*" --console=plain` — Expected: PASS (4 + 1).

- [ ] **Step 6: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/RockGlovesGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 13: Rock Gloves (#9) and the timed-status service. Status ticks are driven directly (test players are never ticked). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class RockGlovesGameTests {

    private RockGlovesGameTests() {}

    private static void wall(GameTestHelper h) {
        for (int y = 5; y <= 12; y++) h.setBlock(9, y, 8, Blocks.STONE);
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves", timeoutTicks = 60)
    public static void rockGlovesGrabAndRestrainAtRange(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));

        EarthTestSupport.cast(caster, "rock_gloves", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(), "the stone hands are taken from the ground");
        h.runAtTickTime(20, () -> {
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.GLOVE_GRAB, "the stone hands grab and restrain at range");
            List<EarthBlockConstruct> gloves = EarthTestSupport.entities(h, EarthBlockConstruct.class);
            h.assertTrue(gloves.size() == 1 && gloves.get(0).mode() == EarthBlockConstruct.Mode.ATTACHED,
                    "the glove holds on to the target");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void rockShoesClingToASheerWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);
        caster.setOnGround(false);
        caster.setDeltaMovement(0, -0.5, 0);

        EarthStatuses.tick(caster);
        h.assertTrue(caster.isNoGravity() && caster.getDeltaMovement().y == 0.0, "airborne against a stone wall the bender clings");

        caster.setShiftKeyDown(true);
        EarthStatuses.tick(caster);
        h.assertFalse(caster.isNoGravity(), "sneaking lets go of the wall");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void rockShoesSlideOnlyOnEarth(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 4.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        double base = caster.getAttributeValue(Attributes.MOVEMENT_SPEED);
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);

        EarthStatuses.tick(caster);
        h.assertTrue(caster.getAttributeValue(Attributes.MOVEMENT_SPEED) > base * 1.3, "rock shoes slide fast on stone");
        caster.setOnGround(false);
        EarthStatuses.tick(caster);
        h.assertTrue(Math.abs(caster.getAttributeValue(Attributes.MOVEMENT_SPEED) - base) < 1.0E-6,
                "off the ground the slide ends");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void magnetizationWalksUpAWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 90f, -40f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_magnetization", 0f);

        EarthStatuses.tick(caster);

        h.assertTrue(caster.isNoGravity() && Math.abs(caster.getDeltaMovement().y - 0.2) < 1.0E-6,
                "looking up against a stone wall the bender climbs it hands-free, dy=" + caster.getDeltaMovement().y);
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves", timeoutTicks = 30)
    public static void earthStatusExpiryGivesGravityBack(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 8.5, 0f, 0f);
        caster.setOnGround(false);
        EarthStatuses.apply(caster, EarthStatus.ROCK_SHOES, 3, 1f);
        EarthStatuses.tick(caster);
        h.assertTrue(caster.isNoGravity(), "setup: clinging");
        h.runAtTickTime(8, () -> {
            EarthStatuses.tick(caster);
            h.assertFalse(EarthStatuses.has(caster, EarthStatus.ROCK_SHOES), "the status expires");
            h.assertFalse(caster.isNoGravity(), "and earth gives gravity back");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void earthStatusesClearOnLogout(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 8.5, 0f, 0f);
        caster.setOnGround(false);
        EarthStatuses.apply(caster, EarthStatus.ROCK_SHOES, 400, 1f);
        EarthStatuses.tick(caster);
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(caster));
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.ROCK_SHOES), "logout clears earth statuses");
        h.assertFalse(caster.isNoGravity(), "and restores gravity");
        h.succeed();
    }
}
```

- [ ] **Step 7: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +6.

Prove the guards can fail: `rockShoesClingToASheerWall` — drop `!player.isShiftKeyDown() &&` → red on the release assertion; `earthStatusExpiryGivesGravityBack` — delete `behaviour(s).end(player);` in the expiry loop → red; `earthStatusesClearOnLogout` — remove `@SubscribeEvent` from `onLogout` → red.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/EarthStatus.java src/main/java/com/avatarbending/core/earth/TimedFlags.java src/main/java/com/avatarbending/world/earth/StatusBehaviour.java src/main/java/com/avatarbending/world/earth/EarthStatuses.java src/main/java/com/avatarbending/world/earth/EarthStatusTicker.java src/main/java/com/avatarbending/world/earth/EarthGravity.java src/main/java/com/avatarbending/world/earth/RockShoesBehaviour.java src/main/java/com/avatarbending/world/earth/MagnetizationBehaviour.java src/main/java/com/avatarbending/world/earth/EarthSetup.java src/main/java/com/avatarbending/ability/earth/RockGloves.java src/main/java/com/avatarbending/ability/earth/RockGlovesRockShoes.java src/main/java/com/avatarbending/ability/earth/RockGlovesMagnetization.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/RockGlovesGameTests.java src/test/java/com/avatarbending/core/earth/TimedFlagsTest.java src/test/java/com/avatarbending/ability/earth/RockGlovesDefinitionTest.java
git commit -m "feat(earth): add timed earth statuses and Rock Gloves with rock shoes and magnetization

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 14: Dust Cloud (#10) — dust cloud, summon the storm, dust-stepping

Earth spec ability 10, **Dust Cloud** — canon *dust cloud*, *summon the storm*, *dust-stepping*. L: shake the ground to raise a **dust cloud** for cover — blinds non-seismic viewers. R: **summon the storm**, swirling grit around you that abrades attackers. Shift: **dust-stepping** — thin pillars raised underfoot, so you appear to walk on air (the Flying Opera Company, later Avatar Kyoshi). Earth spec 5: Si Wong sandbender armour gives immunity to sandstorm blindness (3D's `EarthArmorEffects.immuneToDustBlind`).

**Ruling (who the cloud blinds):** every living thing in the cloud except the caster, anyone with Seismic Sense active (they "see" through dust by vibration) and anyone 3D's `immuneToDustBlind` protects; Blindness 2 s, re-applied every half second while inside. Cost if wrong: a predicate line.

**Ruling (storm):** "abrades attackers" = everything that comes within 2.5 blocks of the bender takes a small earth blow and a flash of blindness every half second while the storm lasts. Cost if wrong: tuning.

**Ruling (dust-step permanence):** dust-stepping pillars are collidable constructs (a 0.6 x 0.4 step with a thin pillar drawn beneath it) that crumble after 2 s and never become blocks — a real pillar per step would litter the world with hundreds of columns; the spec's own word is "appear to walk on air". Declared deviation from the permanent-by-default rule. Cost if wrong: a borrowed-tier pillar instead.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/earth/DustCloudConstruct.java`
- Create: `src/main/java/com/avatarbending/world/earth/SummonTheStormBehaviour.java`
- Create: `src/main/java/com/avatarbending/world/earth/DustSteppingBehaviour.java`
- Modify: `src/main/java/com/avatarbending/world/earth/EarthSetup.java`
- Modify (3D's file, append): `src/main/java/com/avatarbending/registry/EarthEntities.java`
- Create: `src/main/java/com/avatarbending/client/earth/InvisibleRenderer.java`
- Modify: `src/main/java/com/avatarbending/client/earth/EarthRenderers.java`
- Create: `src/main/java/com/avatarbending/ability/earth/DustCloud.java`, `DustCloudSummonTheStorm.java`, `DustCloudDustStepping.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/DustCloudGameTests.java`
- Test: `src/test/java/com/avatarbending/ability/earth/DustCloudDefinitionTest.java`

**Interfaces:**
- Consumes: E2 `EarthItems.SI_WONG_SANDBENDER_HELMET`; E3 `EarthArmorEffects.immuneToDustBlind(Player)`; D3 `sphere`; Task 13 statuses; Task 3 construct `platform()`.
- Produces: `EarthEntities.DUST_CLOUD`, `EarthEntities.DUST_STEP`; `DustCloudConstruct.launch(...)`, `DustCloudConstruct.blinds(LivingEntity, @Nullable ServerPlayer owner)`; ids `avatarbending:dust_cloud` (ADEPT, 10 chi, 60 t), `avatarbending:dust_cloud_summon_the_storm` (ADEPT, MODIFIER, 14 chi, 200 t), `avatarbending:dust_cloud_dust_stepping` (ADEPT, SHIFT, 12 chi, 200 t).

- [ ] **Step 1: Write the failing definition test**

`src/test/java/com/avatarbending/ability/earth/DustCloudDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DustCloudDefinitionTest {
    @Test
    void dustCloudFamilyHasStormAndDustStepping() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:dust_cloud").orElseThrow().requiredTier());
        Ability storm = Abilities.REGISTRY.get("avatarbending:dust_cloud_summon_the_storm").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, storm.variant());
        assertEquals("avatarbending:dust_cloud", storm.family());
        Ability step = Abilities.REGISTRY.get("avatarbending:dust_cloud_dust_stepping").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, step.variant());
        assertEquals("avatarbending:dust_cloud", step.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*DustCloudDefinitionTest*" --console=plain`
Expected: FAIL.

- [ ] **Step 2: The cloud construct, behaviours, entity types and renderers**

`src/main/java/com/avatarbending/entity/earth/DustCloudConstruct.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.world.earth.EarthArmorEffects;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;

/**
 * A raised dust cloud (earth spec #10, canon <i>dust cloud</i>): a volume of the ground's own dust
 * that blinds everyone inside except its maker, seismic-sense users and Si Wong goggles.
 */
public class DustCloudConstruct extends BendingConstruct {
    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(DustCloudConstruct.class, EntityDataSerializers.BLOCK_STATE);

    private double radius = 4.0;
    private WeakReference<ServerPlayer> ownerRef = new WeakReference<>(null);

    public DustCloudConstruct(EntityType<? extends DustCloudConstruct> type, Level level) {
        super(type, level);
    }

    public static DustCloudConstruct launch(ServerLevel level, EntityType<DustCloudConstruct> type, ServerPlayer owner,
                                            BlockState dust, double radius, int life) {
        DustCloudConstruct cloud = BendingConstruct.spawn(level, type, owner,
                new net.minecraft.resources.ResourceLocation("avatarbending:dust_cloud"), owner.position(), life);
        cloud.ownerRef = new WeakReference<>(owner);
        cloud.radius = Math.max(1.0, Math.min(radius, 10.0));
        cloud.entityData.set(DATA_STATE, dust);
        return cloud;
    }

    public BlockState carried() { return this.entityData.get(DATA_STATE); }

    public double radius() { return radius; }

    @Override
    @Nullable
    public ServerPlayer owner() {
        ServerPlayer direct = ownerRef.get();
        if (direct != null && !direct.isRemoved()) return direct;
        return super.owner();
    }

    /** Whether the cloud blinds {@code e}: not its maker, not a seismic-sense user, not Si Wong goggles. */
    public static boolean blinds(LivingEntity e, @Nullable ServerPlayer owner) {
        if (owner != null && e.getUUID().equals(owner.getUUID())) return false;
        if (EarthStatuses.has(e, EarthStatus.SEISMIC_SENSE)) return false;
        return !(e instanceof net.minecraft.world.entity.player.Player p && EarthArmorEffects.immuneToDustBlind(p));
    }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        if (tickCount % 5 == 0) EarthParticles.dust(level, position().add(0, 1.0, 0), carried(), 16, radius * 0.6);
        if (tickCount % 10 != 0) return;
        ServerPlayer owner = owner();
        for (LivingEntity e : Targeting.sphere(level, position(), radius, owner)) {
            if (blinds(e, owner)) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, Blocks.DIRT.defaultBlockState());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        radius = tag.contains("Radius") ? Math.max(1.0, Math.min(tag.getDouble("Radius"), 10.0)) : 4.0;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("Radius", radius);
    }
}
```

`src/main/java/com/avatarbending/world/earth/SummonTheStormBehaviour.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.world.earth.EarthArmorEffects;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Summon the storm (earth spec #10): grit swirls around the bender and abrades anyone who closes in. */
public final class SummonTheStormBehaviour implements StatusBehaviour {
    static final double RADIUS = 2.5;
    static final float DAMAGE = 1.5f;

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        if (player.tickCount % 10 != 0) return;
        ServerLevel level = player.serverLevel();
        BlockPos ground = EarthTargets.groundUnder(player, 3);
        BlockState grit = ground == null ? Blocks.SAND.defaultBlockState() : level.getBlockState(ground);
        EarthParticles.dust(level, player.position().add(0, 1.0, 0), grit, 12, RADIUS * 0.7);
        for (LivingEntity e : Targeting.sphere(level, player.position(), RADIUS, player)) {
            e.hurt(EarthDamage.source(player), DAMAGE * Math.max(1f, magnitude));
            if (!(e instanceof net.minecraft.world.entity.player.Player p && EarthArmorEffects.immuneToDustBlind(p))) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0));
        }
    }
}
```

`src/main/java/com/avatarbending/world/earth/DustSteppingBehaviour.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dust-stepping (earth spec #10, the Flying Opera Company): while the bender is falling, a thin
 * earthen step rises under their feet so they appear to walk on air. Steps are collidable
 * constructs that crumble after 2 s and never become blocks (declared deviation).
 */
public final class DustSteppingBehaviour implements StatusBehaviour {
    static final int STEP_LIFE = 40;

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        if (player.onGround() || player.getDeltaMovement().y >= 0) return;
        ServerLevel level = player.serverLevel();
        AABB below = new AABB(player.getX() - 0.5, player.getY() - 1.5, player.getZ() - 0.5,
                player.getX() + 0.5, player.getY(), player.getZ() + 0.5);
        if (!level.getEntitiesOfClass(EarthBlockConstruct.class, below,
                c -> c.mode() == EarthBlockConstruct.Mode.PLATFORM).isEmpty()) return;
        BlockPos ground = EarthTargets.groundUnder(player, 24);
        BlockState state = ground == null ? Blocks.SANDSTONE.defaultBlockState() : level.getBlockState(ground);
        EarthBlockConstruct.create(level, EarthEntities.DUST_STEP.get(), player,
                new Vec3(player.getX(), player.getY() - 0.4, player.getZ()), state,
                "avatarbending:dust_cloud_dust_stepping", STEP_LIFE).platform();
        player.resetFallDistance();
        EarthParticles.dust(level, player.position(), state, 4, 0.3);
    }
}
```

In `EarthSetup.install()` add:

```java
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.SUMMON_THE_STORM, new SummonTheStormBehaviour());
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.DUST_STEPPING, new DustSteppingBehaviour());
```

Append to `src/main/java/com/avatarbending/registry/EarthEntities.java` (import `com.avatarbending.entity.earth.DustCloudConstruct`):

```java
    /** Plan 3B: the dust-stepping step (an EarthBlockConstruct at step size). */
    public static final RegistryObject<EntityType<EarthBlockConstruct>> DUST_STEP =
            ENTITIES.register("dust_step", () -> EntityType.Builder
                    .<EarthBlockConstruct>of(EarthBlockConstruct::new, MobCategory.MISC)
                    .sized(0.6f, 0.4f).clientTrackingRange(64).updateInterval(2)
                    .build(com.avatarbending.AvatarBending.MODID + ":dust_step"));

    /** Plan 3B: a raised dust cloud (drawn only by its particles). */
    public static final RegistryObject<EntityType<DustCloudConstruct>> DUST_CLOUD =
            ENTITIES.register("dust_cloud", () -> EntityType.Builder
                    .<DustCloudConstruct>of(DustCloudConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(64).updateInterval(20)
                    .build(com.avatarbending.AvatarBending.MODID + ":dust_cloud"));
```

`src/main/java/com/avatarbending/client/earth/InvisibleRenderer.java`:

```java
package com.avatarbending.client.earth;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** For earth entities that are seen only through their server-sent block particles (the dust cloud). */
public class InvisibleRenderer<T extends Entity> extends EntityRenderer<T> {
    public InvisibleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        // Deliberately nothing: P-14 dust particles are the visual.
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
```

In `EarthRenderers.register` add:

```java
        event.registerEntityRenderer(EarthEntities.DUST_STEP.get(), EarthBlockConstructRenderer::new);
        event.registerEntityRenderer(EarthEntities.DUST_CLOUD.get(), InvisibleRenderer::new);
```

- [ ] **Step 3: Implement the three Dust Cloud classes**

`src/main/java/com/avatarbending/ability/earth/DustCloud.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.DustCloudConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Earth spec ability 10, <b>Dust Cloud</b> — canon <i>dust cloud</i>: the bender shakes the ground to
 * raise a cloud of its own dust for cover; it blinds everyone inside who cannot see by vibration.
 *
 * <p>Animation reference (P-3): a fast low shimmy, both feet stamping alternately, hands shaking
 * palm-down at hip height.
 */
public class DustCloud extends EarthAbility {
    public DustCloud() {
        super("dust_cloud", "dust_cloud", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 10f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        BlockPos ground = EarthTargets.groundUnder(player, 2);
        BlockState dust = ground == null ? Blocks.DIRT.defaultBlockState() : level.getBlockState(ground);
        DustCloudConstruct.launch(level, EarthEntities.DUST_CLOUD.get(), player, dust,
                4.0 * Math.min(2f, EarthRules.clampRelease(release)), EarthRules.scaledTicks(120, release, 300));
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 0.8f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/DustCloudSummonTheStorm.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;

/**
 * Dust Cloud's R modifier — canon <i>summon the storm</i>: swirling grit around the bender that
 * abrades attackers (behaviour: {@code SummonTheStormBehaviour}).
 *
 * <p>Animation reference (P-3): the dust-cloud shimmy with both arms circling.
 */
public class DustCloudSummonTheStorm extends EarthAbility {
    public DustCloudSummonTheStorm() {
        super("dust_cloud_summon_the_storm", "dust_cloud", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 14f, 200);
    }

    @Override
    public void execute(AbilityContext ctx) {
        float release = EarthCastContext.release(ctx.player());
        EarthStatuses.apply(ctx.player(), EarthStatus.SUMMON_THE_STORM, EarthRules.scaledTicks(200, release, 600), release);
        EarthSoundCues.hero(ctx.player().serverLevel(), ctx.player().position(), "sand_hiss", 1.0f, 0.8f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/DustCloudDustStepping.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;

/**
 * Dust Cloud's shift variant — canon <i>dust-stepping</i> (the Flying Opera Company, taught to
 * Avatar Kyoshi): thin pillars raised underfoot so the bender appears to walk on air (behaviour:
 * {@code DustSteppingBehaviour}).
 *
 * <p>Animation reference (P-3): upright, chin level, an unhurried walking cadence with each foot
 * landing on nothing, arms floating at the sides.
 */
public class DustCloudDustStepping extends EarthAbility {
    public DustCloudDustStepping() {
        super("dust_cloud_dust_stepping", "dust_cloud", AbilityVariant.SHIFT, MasteryTier.ADEPT, 12f, 200);
    }

    @Override
    public void execute(AbilityContext ctx) {
        float release = EarthCastContext.release(ctx.player());
        EarthStatuses.apply(ctx.player(), EarthStatus.DUST_STEPPING, EarthRules.scaledTicks(160, release, 480), 1f);
        EarthSoundCues.play(ctx.player().serverLevel(), ctx.player().position(), familyPath(), "windup", 0.6f, 1.4f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new DustCloud());
        registry.register(new DustCloudSummonTheStorm());
        registry.register(new DustCloudDustStepping());
```

Lang:

```json
  "ability.avatarbending.dust_cloud": "Dust Cloud",
  "ability.avatarbending.dust_cloud_summon_the_storm": "Dust Cloud: Summon the Storm",
  "ability.avatarbending.dust_cloud_dust_stepping": "Dust Cloud: Dust-Stepping",
  "entity.avatarbending.dust_cloud": "Dust Cloud",
  "entity.avatarbending.dust_step": "Dust Step"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*DustCloudDefinitionTest*" --console=plain` — Expected: PASS.

- [ ] **Step 4: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/DustCloudGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.DustCloudConstruct;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 14: Dust Cloud (#10). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class DustCloudGameTests {

    private DustCloudGameTests() {}

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud", timeoutTicks = 40)
    public static void dustCloudBlindsTheSightedOnly(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        ServerPlayer seer = EarthTestSupport.caster(h, 7.5, 5, 8.5, 0f, 0f);
        EarthStatuses.apply(seer, EarthStatus.SEISMIC_SENSE, EarthStatuses.INDEFINITE, 1f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 5, 8));
        LivingEntity goggled = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        goggled.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.SI_WONG_SANDBENDER_HELMET.get()));

        EarthTestSupport.cast(caster, "dust_cloud", 0f);

        h.runAtTickTime(15, () -> {
            h.assertTrue(husk.hasEffect(MobEffects.BLINDNESS), "a sighted creature in the cloud is blinded");
            h.assertFalse(goggled.hasEffect(MobEffects.BLINDNESS), "Si Wong goggles keep the sand out");
            h.assertFalse(DustCloudConstruct.blinds(seer, caster), "a seismic-sense user sees through the dust");
            h.assertFalse(DustCloudConstruct.blinds(caster, caster), "the cloud never blinds its maker");
            h.assertTrue(DustCloudConstruct.blinds(husk, caster), "control: the predicate blinds an ordinary creature");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud")
    public static void summonTheStormAbradesWhoeverClosesIn(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        LivingEntity near = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 5, 9));
        LivingEntity far = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(14, 5, 14));
        float nearStart = near.getHealth();
        float farStart = far.getHealth();

        EarthTestSupport.cast(caster, "dust_cloud_summon_the_storm", 0f);
        EarthStatuses.tick(caster);

        h.assertTrue(near.getHealth() < nearStart && near.hasEffect(MobEffects.BLINDNESS), "grit abrades a creature beside the bender");
        h.assertTrue(far.getHealth() == farStart, "the storm is close around the bender only");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "dust_cloud", timeoutTicks = 80)
    public static void dustSteppingPutsAStepUnderfoot(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SANDSTONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 9, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "dust_cloud");
        EarthTestSupport.cast(caster, "dust_cloud_dust_stepping", 0f);
        caster.setOnGround(false);
        caster.setDeltaMovement(0, -0.4, 0);

        EarthStatuses.tick(caster);
        EarthStatuses.tick(caster);

        List<EarthBlockConstruct> steps = EarthTestSupport.entities(h, EarthBlockConstruct.class);
        h.assertTrue(steps.size() == 1, "one step (not one per tick) must rise under a falling bender, got " + steps.size());
        EarthBlockConstruct step = steps.get(0);
        h.assertTrue(step.canBeCollidedWith() && step.mode() == EarthBlockConstruct.Mode.PLATFORM, "the step can be stood on");
        h.assertTrue(Math.abs(step.getBoundingBox().maxY - caster.getY()) < 0.01, "its top is at the bender's feet");
        h.assertTrue(EarthTestSupport.at(h, 8, 8, 8).isAir(), "no real block is placed");
        h.runAtTickTime(50, () -> {
            h.assertTrue(step.isRemoved(), "the step crumbles after 2 s");
            h.assertTrue(EarthTestSupport.at(h, 8, 8, 8).isAir() && EarthTestSupport.itemEntities(h) == 0,
                    "and leaves nothing behind");
            h.succeed();
        });
    }
}
```

- [ ] **Step 5: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +3.

Prove the guards can fail: `dustCloudBlindsTheSightedOnly` — delete the seismic line from `blinds` → red; `dustSteppingPutsAStepUnderfoot` — remove the "already a step below" early return → red (two steps).

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/entity/earth/DustCloudConstruct.java src/main/java/com/avatarbending/world/earth/SummonTheStormBehaviour.java src/main/java/com/avatarbending/world/earth/DustSteppingBehaviour.java src/main/java/com/avatarbending/world/earth/EarthSetup.java src/main/java/com/avatarbending/registry/EarthEntities.java src/main/java/com/avatarbending/client/earth/InvisibleRenderer.java src/main/java/com/avatarbending/client/earth/EarthRenderers.java src/main/java/com/avatarbending/ability/earth/DustCloud.java src/main/java/com/avatarbending/ability/earth/DustCloudSummonTheStorm.java src/main/java/com/avatarbending/ability/earth/DustCloudDustStepping.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/DustCloudGameTests.java src/test/java/com/avatarbending/ability/earth/DustCloudDefinitionTest.java
git commit -m "feat(earth): add Dust Cloud with summon the storm and dust-stepping

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 15: Sand Spout (#11) — spout, ridden spout, compaction

Earth spec ability 11, **Sand Spout** — canon *sandbending*, *sand spout*, sand **compaction**. L: a whirling column of sand that lifts and disorients. Hold: taller spout, ridden for travel (Si Wong sandbenders; Lin and Su spouting Zaheer). R: **compact** sand into a hard projectile, or into firm footing underfoot. Sand only.

**Ruling (sand only):** every Sand Spout technique needs `minecraft:sand`-tag ground (sand, red sand) under its spout or source; elsewhere it fizzles (chi spent — the earth did not answer). The ridden spout collapses when it leaves sand. Compaction converts sand to sandstone (red sand to red sandstone) through `EarthConversions.compress`. Cost if wrong: none.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/earth/SandSpoutConstruct.java`
- Modify (3D's file, append): `src/main/java/com/avatarbending/registry/EarthEntities.java`
- Create: `src/main/java/com/avatarbending/client/earth/SandSpoutRenderer.java`
- Modify: `src/main/java/com/avatarbending/client/earth/EarthRenderers.java`
- Create: `src/main/java/com/avatarbending/ability/earth/SandSpout.java`, `SandSpoutCompaction.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/SandSpoutGameTests.java`
- Test: `src/test/java/com/avatarbending/ability/earth/SandSpoutDefinitionTest.java`

**Interfaces:**
- Consumes: D3 `raycastEntity`, `raycastBlock`, `surfacePick`; E5 hero cue `sand_hiss`; Tasks 2-5.
- Produces: `EarthEntities.SAND_SPOUT`; `SandSpoutConstruct.lift(ServerLevel, EntityType<SandSpoutConstruct>, ServerPlayer owner, Vec3 base, float height, int life)`, `ride(ServerLevel, EntityType<SandSpoutConstruct>, ServerPlayer rider, float height, int life)`, `height()`, `collapse()`; ids `avatarbending:sand_spout` (ADEPT, 14 chi, 60 t), `avatarbending:sand_spout_compaction` (ADEPT, MODIFIER, 10 chi, 40 t).

- [ ] **Step 1: Write the failing definition test**

`src/test/java/com/avatarbending/ability/earth/SandSpoutDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SandSpoutDefinitionTest {
    @Test
    void sandSpoutFamilyHasCompaction() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.ADEPT, Abilities.REGISTRY.get("avatarbending:sand_spout").orElseThrow().requiredTier());
        Ability compaction = Abilities.REGISTRY.get("avatarbending:sand_spout_compaction").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, compaction.variant());
        assertEquals("avatarbending:sand_spout", compaction.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*SandSpoutDefinitionTest*" --console=plain`
Expected: FAIL.

- [ ] **Step 2: The spout construct, registration and renderer**

`src/main/java/com/avatarbending/entity/earth/SandSpoutConstruct.java`:

```java
package com.avatarbending.entity.earth;

import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A whirling column of sand (earth spec #11, canon <i>sand spout</i>). Unridden it lifts and
 * disorients whatever stands in it; ridden it carries its bender up and along over sand, and
 * collapses the moment it leaves sand.
 */
public class SandSpoutConstruct extends BendingConstruct {
    private static final EntityDataAccessor<Float> DATA_HEIGHT =
            SynchedEntityData.defineId(SandSpoutConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_RIDDEN =
            SynchedEntityData.defineId(SandSpoutConstruct.class, EntityDataSerializers.BOOLEAN);

    private float targetHeight = 3f;
    private final Set<UUID> disoriented = new HashSet<>();
    private WeakReference<ServerPlayer> ownerRef = new WeakReference<>(null);

    public SandSpoutConstruct(EntityType<? extends SandSpoutConstruct> type, Level level) {
        super(type, level);
    }

    public static SandSpoutConstruct lift(ServerLevel level, EntityType<SandSpoutConstruct> type, ServerPlayer owner,
                                          Vec3 base, float height, int life) {
        SandSpoutConstruct spout = BendingConstruct.spawn(level, type, owner,
                new net.minecraft.resources.ResourceLocation("avatarbending:sand_spout"), base, life);
        spout.ownerRef = new WeakReference<>(owner);
        spout.targetHeight = Math.max(1f, Math.min(height, 12f));
        return spout;
    }

    public static SandSpoutConstruct ride(ServerLevel level, EntityType<SandSpoutConstruct> type, ServerPlayer rider,
                                          float height, int life) {
        SandSpoutConstruct spout = lift(level, type, rider, rider.position(), height, life);
        spout.entityData.set(DATA_RIDDEN, true);
        rider.startRiding(spout, true);
        return spout;
    }

    public float height() { return this.entityData.get(DATA_HEIGHT); }

    public boolean ridden() { return this.entityData.get(DATA_RIDDEN); }

    @Override
    @Nullable
    public ServerPlayer owner() {
        ServerPlayer direct = ownerRef.get();
        if (direct != null && !direct.isRemoved()) return direct;
        return super.owner();
    }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        float h = height();
        if (ridden()) {
            Entity first = getFirstPassenger();
            if (!(first instanceof ServerPlayer rider) || !rider.isAlive()) {
                collapse();
                return;
            }
            Vec3 dir = EarthTargets.horizontalLook(rider);
            double nx = getX() + dir.x * 0.25;
            double nz = getZ() + dir.z * 0.25;
            BlockPos ground = EarthTargets.groundBelow(level, BlockPos.containing(nx, getY() + 0.5, nz), 12);
            if (ground == null || !level.getBlockState(ground).is(BlockTags.SAND)) {
                collapse();
                return;
            }
            setPos(nx, ground.getY() + 1.0, nz);
            if (h < targetHeight) this.entityData.set(DATA_HEIGHT, Math.min(targetHeight, h + 0.3f));
        } else {
            if (h < targetHeight) this.entityData.set(DATA_HEIGHT, Math.min(targetHeight, h + 0.5f));
            ServerPlayer owner = owner();
            AABB column = new AABB(getX() - 1.3, getY(), getZ() - 1.3, getX() + 1.3, getY() + height() + 1.0, getZ() + 1.3);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, column, e -> e.isAlive() && e != owner)) {
                Vec3 v = e.getDeltaMovement();
                e.setDeltaMovement(v.x * 0.5, Math.max(v.y, 0.45), v.z * 0.5);
                e.hurtMarked = true;
                if (disoriented.add(e.getUUID())) e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
            }
        }
        if (tickCount % 3 == 0) {
            EarthParticles.dust(level, position().add(0, height() / 2.0, 0), Blocks.SAND.defaultBlockState(), 8, 0.6);
        }
    }

    public void collapse() {
        if (isRemoved()) return;
        ejectPassengers();
        if (level() instanceof ServerLevel level) {
            EarthParticles.dust(level, position(), Blocks.SAND.defaultBlockState(), 16, 0.8);
        }
        discard();
    }

    @Override
    protected void onExpire() {
        ejectPassengers();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    public double getPassengersRidingOffset() {
        return height();
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HEIGHT, 0.5f);
        this.entityData.define(DATA_RIDDEN, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.life = 0; // a whirling column does not survive a reload
    }
}
```

Append to `src/main/java/com/avatarbending/registry/EarthEntities.java` (import `com.avatarbending.entity.earth.SandSpoutConstruct`):

```java
    /** Plan 3B: the sand spout. */
    public static final RegistryObject<EntityType<SandSpoutConstruct>> SAND_SPOUT =
            ENTITIES.register("sand_spout", () -> EntityType.Builder
                    .<SandSpoutConstruct>of(SandSpoutConstruct::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f).clientTrackingRange(64).updateInterval(1)
                    .build(com.avatarbending.AvatarBending.MODID + ":sand_spout"));
```

`src/main/java/com/avatarbending/client/earth/SandSpoutRenderer.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.SandSpoutConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** P-15: the spout is a turning stack of sand blocks, one per block of height, narrowing upward. */
public class SandSpoutRenderer extends EntityRenderer<SandSpoutConstruct> {
    private final BlockRenderDispatcher blocks;

    public SandSpoutRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.5f;
    }

    @Override
    public void render(SandSpoutConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState sand = Blocks.SAND.defaultBlockState();
        int layers = Math.max(1, (int) Math.ceil(entity.height()));
        for (int i = 0; i < layers; i++) {
            float w = 0.9f - 0.4f * i / Math.max(1, layers);
            pose.pushPose();
            pose.translate(0.0, i, 0.0);
            pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 20f + i * 25f));
            pose.translate(-w / 2.0, 0.0, -w / 2.0);
            pose.scale(w, 1.0f, w);
            blocks.renderSingleBlock(sand, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SandSpoutConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
```

In `EarthRenderers.register` add:

```java
        event.registerEntityRenderer(EarthEntities.SAND_SPOUT.get(), SandSpoutRenderer::new);
```

- [ ] **Step 3: Implement both Sand Spout classes**

`src/main/java/com/avatarbending/ability/earth/SandSpout.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.SandSpoutConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Earth spec ability 11, <b>Sand Spout</b> — canon <i>sandbending</i>, <i>sand spout</i>. L: a
 * whirling column of sand rises under the target (or the aimed sand), lifting and disorienting.
 * Hold: a taller spout under the bender, ridden for travel over sand. Sand only.
 *
 * <p>Animation reference (P-3): <b>deliberately not Hung Gar</b> — canon says the sandbending style
 * resembles air- and waterbending: circular and continuous, weight high, feet light, both arms
 * describing long spirals.
 */
public class SandSpout extends EarthAbility {
    static final double RANGE = 12.0;

    public SandSpout() {
        super("sand_spout", "sand_spout", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 14f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthRules.clampRelease(EarthCastContext.release(player));
        if (EarthRules.held(ctx.charge())) {
            BlockPos ground = EarthTargets.groundUnder(player, 1);
            if (player.isPassenger() || ground == null || !level.getBlockState(ground).is(BlockTags.SAND)) {
                EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
                return;
            }
            float height = Math.min(12f, (4f + 6f * Math.min(1f, ctx.charge())) * Math.min(2f, release));
            int life = EarthRules.scaledTicks(100 + Math.round(100 * Math.min(1f, ctx.charge())), release, 400);
            SandSpoutConstruct.ride(level, EarthEntities.SAND_SPOUT.get(), player, height, life);
        } else {
            double range = EarthCastContext.range(player, RANGE);
            LivingEntity target = Targeting.raycastEntity(player, range);
            Vec3 spot;
            if (target != null) {
                spot = target.position();
            } else {
                Targeting.SurfacePick pick = Targeting.surfacePick(player, range);
                if (pick == null) return;
                spot = Vec3.atBottomCenterOf(pick.adjacent());
            }
            BlockPos ground = EarthTargets.groundBelow(level, BlockPos.containing(spot.x, spot.y + 0.5, spot.z), 3);
            if (ground == null || !level.getBlockState(ground).is(BlockTags.SAND)) {
                EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
                return;
            }
            SandSpoutConstruct.lift(level, EarthEntities.SAND_SPOUT.get(), player,
                    new Vec3(spot.x, ground.getY() + 1.0, spot.z), 3f * Math.min(2f, release), 40);
        }
        EarthSoundCues.hero(level, player.position(), "sand_hiss", 1.0f, 1.0f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/SandSpoutCompaction.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Sand Spout's R modifier — sand <b>compaction</b>: looking down, the 3x3 of sand underfoot is
 * compacted into firm sandstone footing; otherwise the aimed sand block is pulled out and compacted
 * into a hard sandstone projectile.
 *
 * <p>Animation reference (P-3): the sandbending spiral closing into a two-handed squeeze.
 */
public class SandSpoutCompaction extends EarthAbility {
    static final double RANGE = 8.0;
    static final float DAMAGE = 6f;

    public SandSpoutCompaction() {
        super("sand_spout_compaction", "sand_spout", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 10f, 40);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (player.getXRot() > 60f) {
            BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
            try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 9)) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos p = under.offset(dx, 0, dz);
                        BlockState st = level.getBlockState(p);
                        if (!st.is(BlockTags.SAND)) continue;
                        BlockState firm = EarthStates.compressed(st);
                        if (firm != st) s.convert(p, firm, Direction.UP);
                    }
                }
            }
            EarthSoundCues.play(level, player.position(), familyPath(), "impact", 0.8f, 1.2f);
            return;
        }
        BlockHitResult hit = Targeting.raycastBlock(player, EarthCastContext.range(player, RANGE));
        if (hit.getType() != HitResult.Type.BLOCK || !level.getBlockState(hit.getBlockPos()).is(BlockTags.SAND)) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        float release = EarthCastContext.release(player);
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
            EarthEditSession.Take take = s.take(hit.getBlockPos(), hit.getDirection());
            if (!take.construct()) return;
            EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                            Vec3.atBottomCenterOf(hit.getBlockPos()), EarthStates.compressed(take.state()), id(), 100)
                    .damage(EarthRules.scaled(DAMAGE, release), 0.8 * release).rise(2, 1.8);
            if (take.phantom()) rock.phantom();
        }
        EarthSoundCues.hero(level, player.position(), "sand_hiss", 0.8f, 1.3f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new SandSpout());
        registry.register(new SandSpoutCompaction());
```

Lang:

```json
  "ability.avatarbending.sand_spout": "Sand Spout",
  "ability.avatarbending.sand_spout_compaction": "Sand Spout: Compaction",
  "entity.avatarbending.sand_spout": "Sand Spout"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*SandSpoutDefinitionTest*" --console=plain` — Expected: PASS.

- [ ] **Step 4: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/SandSpoutGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.entity.earth.SandSpoutConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 15: Sand Spout (#11). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SandSpoutGameTests {

    private SandSpoutGameTests() {}

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 40)
    public static void sandSpoutLiftsAndDisorients(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "sand_spout");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        h.runAtTickTime(2, () -> {
            EarthTestSupport.cast(caster, "sand_spout", 0f);
            h.runAtTickTime(10, () -> {
                h.assertTrue(h.relativeVec(husk.position()).y > 5.5, "the sand spout must lift the target, y=" + h.relativeVec(husk.position()).y);
                h.assertTrue(husk.hasEffect(MobEffects.CONFUSION), "and disorient it");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout")
    public static void sandSpoutNeedsSand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "sand_spout");
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        EarthTestSupport.cast(caster, "sand_spout", 0f);
        EarthTestSupport.cast(caster, "sand_spout", 1f);
        h.assertTrue(EarthTestSupport.entities(h, SandSpoutConstruct.class).isEmpty(), "no sand, no spout");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 60)
    public static void sandSpoutIsRiddenOverSand(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "sand_spout");

        EarthTestSupport.cast(caster, "sand_spout", 1f);

        h.assertTrue(caster.getVehicle() instanceof SandSpoutConstruct, "a held Sand Spout is ridden");
        h.runAtTickTime(25, () -> {
            h.assertTrue(h.relativeVec(caster.position()).y > 9.0, "the spout carries its bender up, y=" + h.relativeVec(caster.position()).y);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout")
    public static void sandCompactionFirmsTheFooting(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 90f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "sand_spout");

        EarthTestSupport.cast(caster, "sand_spout_compaction", 0f);

        h.assertTrue(EarthTestSupport.count(h, Blocks.SANDSTONE, 4) == 9, "the 3x3 underfoot compacts into sandstone");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "sand_spout", timeoutTicks = 60)
    public static void sandCompactionThrowsAHardenedProjectile(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 8; y++) h.setBlock(x, y, 6, Blocks.SAND);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "sand_spout");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));
        float start = husk.getHealth();

        EarthTestSupport.cast(caster, "sand_spout_compaction", 0f);

        h.assertTrue(EarthTestSupport.at(h, 8, 6, 6).isAir(), "the aimed sand is pulled out");
        List<EarthBlockConstruct> rocks = EarthTestSupport.entities(h, EarthBlockConstruct.class);
        h.assertTrue(rocks.size() == 1 && rocks.get(0).carried().is(Blocks.SANDSTONE), "compacted into sandstone");
        h.runAtTickTime(30, () -> {
            h.assertTrue(husk.getHealth() < start, "the compacted sand hits hard");
            h.succeed();
        });
    }
}
```

- [ ] **Step 5: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +5.

Prove the guards can fail: `sandSpoutNeedsSand` — delete both `is(BlockTags.SAND)` checks → red; `sandSpoutLiftsAndDisorients` — set the lift velocity to `v.y` → red.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/entity/earth/SandSpoutConstruct.java src/main/java/com/avatarbending/registry/EarthEntities.java src/main/java/com/avatarbending/client/earth/SandSpoutRenderer.java src/main/java/com/avatarbending/client/earth/EarthRenderers.java src/main/java/com/avatarbending/ability/earth/SandSpout.java src/main/java/com/avatarbending/ability/earth/SandSpoutCompaction.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/SandSpoutGameTests.java src/test/java/com/avatarbending/ability/earth/SandSpoutDefinitionTest.java
git commit -m "feat(earth): add Sand Spout with ridden spout and sand compaction

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 16: Seismic Sense (#12), server side — the vibration scan, truth-seeing, cavity probe, bounded packet

Earth spec ability 12, **Seismic Sense** — canon *seismic sense*; lie detection ("truth-seeing"). L toggle: 360-degree vibration sense — an overlay marking entities, blocks and cavities through walls and dust. R: hold on a nearby player or NPC to read **heartbeat and breathing**. Shift: probe downward for **subterranean cavities** (Toph at the Earth Rumble; Lin finding the Equalist factory). Passives: **Bare feet** (boots degrade seismic sense to a short radius) and **Sand fuzz** (on sand the sense loses entity detail and the heartbeat read is disabled) — both are 3A's `SeismicFidelity`.

**Ruling (what is sensed):** living entities that touch the ground (on ground, in water, or climbing — flying things make no vibration) within `SeismicFidelity.radius()`; with entity detail they are marked as player/hostile/passive at their true box, without it (sand) as a fuzzy blob jittered up to 1.2 blocks; with entity detail the scan also marks metal-tag blocks within 6 (canon: metal "feels" different — the metal coin lesson reads the earth inside metal) and air pockets 2-12 blocks down (cavities). Rescanned every 10 ticks, at most 192 markers per packet. Cost if wrong: marker tuning.

**Ruling ("lying?"):** the heartbeat read reports beats per minute (64 at rest, +38 if hurt in the last 2 s, +30 if sprinting, up to +24 as health falls), "breathing fast" at 100+ bpm, and flags "lying?" whenever the heart is stressed (recently hurt or sprinting) — canon Toph reads a racing heart as a lie; the flag is honest about being a stress read. Disabled on sand. Cost if wrong: formula tuning.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/SeismicMarker.java`
- Create: `src/main/java/com/avatarbending/core/earth/HeartRead.java`
- Create: `src/main/java/com/avatarbending/core/earth/SeismicOverlayModel.java`
- Create: `src/main/java/com/avatarbending/network/earth/SSeismicSensePacket.java`
- Modify (shared, one registration): `src/main/java/com/avatarbending/network/Net.java`
- Create: `src/main/java/com/avatarbending/client/earth/ClientSeismicState.java`
- Create: `src/main/java/com/avatarbending/client/earth/ClientSeismicHandler.java`
- Create: `src/main/java/com/avatarbending/world/earth/SeismicScanner.java`
- Create: `src/main/java/com/avatarbending/world/earth/SeismicSense.java`
- Create: `src/main/java/com/avatarbending/world/earth/SeismicSenseBehaviour.java`
- Modify: `src/main/java/com/avatarbending/world/earth/EarthSetup.java`
- Create: `src/main/java/com/avatarbending/ability/earth/SeismicSenseToggle.java` (the root; named Toggle because `world.earth.SeismicSense` is the service), `SeismicSenseTruthSeeing.java`, `SeismicSenseCavityProbe.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/SeismicSenseGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/HeartReadTest.java`, `SeismicOverlayModelTest.java`
- Test: `src/test/java/com/avatarbending/network/earth/SSeismicSensePacketTest.java`
- Test: `src/test/java/com/avatarbending/ability/earth/SeismicSenseDefinitionTest.java`

**Interfaces:**
- Consumes: A5 `SeismicFidelity.of/radius/entityDetail/heartbeat`; A9 `EarthGroundSampler.sample`; A2 `EarthBlockTags.of`; E5 hero cue `seismic_pulse`; Task 13 statuses.
- Produces:
  - `SeismicMarker(byte kind, float x, float y, float z, float width, float height)`; kinds `PLAYER=0, HOSTILE=1, PASSIVE=2, FUZZY=3, CAVITY=4, METAL=5`; `MAX_MARKERS=192`, `MAX_LIFE_TICKS=200`; `validKind(int)`, `finite()`, `jitter(int id, int axis)`.
  - `HeartRead.Reading(int bpm, boolean breathingFast, boolean lying)`, `HeartRead.of(boolean recentlyHurt, boolean sprinting, float healthFraction)`.
  - `SeismicOverlayModel`: `apply(boolean active, int lifeTicks, List<SeismicMarker>)`, `tick()`, `active()`, `markers()`, `MAX_STORED=384`.
  - `SSeismicSensePacket(boolean active, int lifeTicks, List<SeismicMarker> markers)` with bounded `encode/decode/handle`.
  - `ClientSeismicState.model()`, `ClientSeismicHandler.apply(SSeismicSensePacket)`.
  - `SeismicScanner.scan(ServerPlayer, SeismicFidelity) -> List<SeismicMarker>`.
  - `world.earth.SeismicSense.readHeart(LivingEntity, SeismicFidelity) -> Optional<HeartRead.Reading>`, `probe(ServerLevel, BlockPos feet, int maxDepth) -> Optional<Cavity>`, `record Cavity(int depth, int cells, List<SeismicMarker> markers)`, `lastReading(ServerPlayer)`, `lastProbeDepth(ServerPlayer)`, `send(ServerPlayer, boolean, int, List<SeismicMarker>)`.
  - ids `avatarbending:seismic_sense` (MASTER, 4 chi, 10 t), `avatarbending:seismic_sense_truth_seeing` (MASTER, MODIFIER, 4 chi, 40 t), `avatarbending:seismic_sense_cavity_probe` (MASTER, SHIFT, 6 chi, 60 t).

- [ ] **Step 1: Write the failing pure, packet and definition tests**

`src/test/java/com/avatarbending/core/earth/HeartReadTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeartReadTest {
    @Test
    void aCalmHealthyHeartIsSlowAndTruthful() {
        HeartRead.Reading r = HeartRead.of(false, false, 1f);
        assertEquals(64, r.bpm());
        assertFalse(r.breathingFast());
        assertFalse(r.lying());
    }

    @Test
    void aFreshWoundRacesTheHeart() {
        HeartRead.Reading r = HeartRead.of(true, false, 1f);
        assertTrue(r.bpm() >= 100);
        assertTrue(r.breathingFast());
        assertTrue(r.lying());
    }

    @Test
    void sprintingIsStressToo() {
        assertTrue(HeartRead.of(false, true, 1f).lying());
    }

    @Test
    void lowHealthRaisesTheRateWithoutFlaggingALie() {
        HeartRead.Reading r = HeartRead.of(false, false, 0.1f);
        assertTrue(r.bpm() > 64);
        assertFalse(r.lying());
    }

    @Test
    void badHealthInputIsClamped() {
        assertEquals(64, HeartRead.of(false, false, Float.NaN).bpm());
        assertTrue(HeartRead.of(true, true, -5f).bpm() <= 190);
    }
}
```

`src/test/java/com/avatarbending/core/earth/SeismicOverlayModelTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SeismicOverlayModelTest {
    private static SeismicMarker m(float x) {
        return new SeismicMarker(SeismicMarker.HOSTILE, x, 0, 0, 1, 1);
    }

    @Test
    void markersExpireAfterTheirLife() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        model.apply(true, 3, List.of(m(1)));
        model.tick();
        model.tick();
        assertEquals(1, model.markers().size());
        model.tick();
        assertEquals(0, model.markers().size());
        assertTrue(model.active());
    }

    @Test
    void turningTheSenseOffClearsEverything() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        model.apply(true, 100, List.of(m(1), m(2)));
        model.apply(false, 1, List.of());
        assertFalse(model.active());
        assertTrue(model.markers().isEmpty());
    }

    @Test
    void storageIsBounded() {
        SeismicOverlayModel model = new SeismicOverlayModel();
        List<SeismicMarker> many = new ArrayList<>();
        for (int i = 0; i < 150; i++) many.add(m(i));
        for (int k = 0; k < 5; k++) model.apply(true, 100, many);
        assertTrue(model.markers().size() <= SeismicOverlayModel.MAX_STORED);
    }
}
```

`src/test/java/com/avatarbending/network/earth/SSeismicSensePacketTest.java`:

```java
package com.avatarbending.network.earth;

import com.avatarbending.core.earth.SeismicMarker;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SSeismicSensePacketTest {

    @Test
    void roundTripKeepsEveryField() {
        List<SeismicMarker> markers = List.of(
                new SeismicMarker(SeismicMarker.PLAYER, 1.5f, 64f, -3.25f, 0.6f, 1.8f),
                new SeismicMarker(SeismicMarker.CAVITY, -10f, 12f, 7f, 1f, 1f),
                new SeismicMarker(SeismicMarker.METAL, 0f, 70f, 0f, 1f, 1f));
        SSeismicSensePacket in = new SSeismicSensePacket(true, 15, markers);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSeismicSensePacket.encode(in, buf);
        SSeismicSensePacket out = SSeismicSensePacket.decode(buf);
        assertEquals(in, out);
    }

    @Test
    void encodeCapsTheMarkerCount() {
        List<SeismicMarker> many = new ArrayList<>();
        for (int i = 0; i < 500; i++) many.add(new SeismicMarker(SeismicMarker.HOSTILE, i, 0, 0, 1, 1));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSeismicSensePacket.encode(new SSeismicSensePacket(true, 15, many), buf);
        assertEquals(SeismicMarker.MAX_MARKERS, SSeismicSensePacket.decode(buf).markers().size());
    }

    @Test
    void decodeRejectsAnOversizedCount() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeBoolean(true);
        buf.writeVarInt(15);
        buf.writeVarInt(1_000_000);
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(buf));
    }

    @Test
    void decodeRejectsNaNAndBadKinds() {
        FriendlyByteBuf nan = new FriendlyByteBuf(Unpooled.buffer());
        nan.writeBoolean(true);
        nan.writeVarInt(15);
        nan.writeVarInt(1);
        nan.writeByte(SeismicMarker.HOSTILE);
        nan.writeFloat(Float.NaN).writeFloat(0).writeFloat(0).writeFloat(1).writeFloat(1);
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(nan));

        FriendlyByteBuf kind = new FriendlyByteBuf(Unpooled.buffer());
        kind.writeBoolean(true);
        kind.writeVarInt(15);
        kind.writeVarInt(1);
        kind.writeByte(99);
        kind.writeFloat(0).writeFloat(0).writeFloat(0).writeFloat(1).writeFloat(1);
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(kind));
    }

    @Test
    void decodeRejectsAnOutOfRangeLifetime() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeBoolean(true);
        buf.writeVarInt(SeismicMarker.MAX_LIFE_TICKS + 1);
        buf.writeVarInt(0);
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(buf));
    }
}
```

`src/test/java/com/avatarbending/ability/earth/SeismicSenseDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeismicSenseDefinitionTest {
    @Test
    void seismicSenseIsAMasterFamily() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.MASTER, Abilities.REGISTRY.get("avatarbending:seismic_sense").orElseThrow().requiredTier());
        Ability truth = Abilities.REGISTRY.get("avatarbending:seismic_sense_truth_seeing").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, truth.variant());
        assertEquals("avatarbending:seismic_sense", truth.family());
        Ability probe = Abilities.REGISTRY.get("avatarbending:seismic_sense_cavity_probe").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, probe.variant());
        assertEquals("avatarbending:seismic_sense", probe.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*HeartReadTest*" --tests "*SeismicOverlayModelTest*" --tests "*SSeismicSensePacketTest*" --tests "*SeismicSenseDefinitionTest*" --console=plain`
Expected: FAIL (missing classes).

- [ ] **Step 2: Pure seismic model**

`src/main/java/com/avatarbending/core/earth/SeismicMarker.java`:

```java
package com.avatarbending.core.earth;

/**
 * One thing the seismic sense felt (earth spec #12): an entity box, a fuzzy blob (on sand), a
 * cavity cell or a metal block. Pure value; the packet codec enforces the bounds below.
 */
public record SeismicMarker(byte kind, float x, float y, float z, float width, float height) {
    public static final byte PLAYER = 0;
    public static final byte HOSTILE = 1;
    public static final byte PASSIVE = 2;
    public static final byte FUZZY = 3;
    public static final byte CAVITY = 4;
    public static final byte METAL = 5;

    public static final int MAX_MARKERS = 192;
    public static final int MAX_LIFE_TICKS = 200;

    public static boolean validKind(int kind) {
        return kind >= PLAYER && kind <= METAL;
    }

    /** Finite coordinates and a sane, positive size. */
    public boolean finite() {
        return Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z)
                && Float.isFinite(width) && Float.isFinite(height)
                && width > 0f && height > 0f && width <= 16f && height <= 16f;
    }

    /** Deterministic sand-fuzz offset in [-1.2, 1.2] for an entity id and axis. */
    public static float jitter(int entityId, int axis) {
        int k = Math.floorMod(entityId * 31 + axis * 17, 7) - 3;
        return k * 0.4f;
    }
}
```

`src/main/java/com/avatarbending/core/earth/HeartRead.java`:

```java
package com.avatarbending.core.earth;

/**
 * Pure heartbeat-and-breathing read (earth spec #12 R, canon lie detection / "truth-seeing").
 * A stressed heart — freshly hurt or sprinting — is what the bender reads as a possible lie.
 */
public final class HeartRead {

    public record Reading(int bpm, boolean breathingFast, boolean lying) {}

    private HeartRead() {}

    public static Reading of(boolean recentlyHurt, boolean sprinting, float healthFraction) {
        float h = Float.isFinite(healthFraction) ? Math.max(0f, Math.min(1f, healthFraction)) : 1f;
        int bpm = 64 + (recentlyHurt ? 38 : 0) + (sprinting ? 30 : 0) + Math.round((1f - h) * 24f);
        bpm = Math.min(bpm, 190);
        return new Reading(bpm, bpm >= 100, recentlyHurt || sprinting);
    }
}
```

`src/main/java/com/avatarbending/core/earth/SeismicOverlayModel.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Pure client-side bookkeeping of the seismic overlay: markers with a remaining life in client
 * ticks (aged on the 20 Hz client tick, never per frame), the overlay-active flag, a hard cap.
 */
public final class SeismicOverlayModel {
    public static final int MAX_STORED = 384;

    private static final class Entry {
        final SeismicMarker marker;
        int ticksLeft;

        Entry(SeismicMarker marker, int ticksLeft) {
            this.marker = marker;
            this.ticksLeft = ticksLeft;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private boolean active;

    public void apply(boolean overlayActive, int lifeTicks, List<SeismicMarker> markers) {
        active = overlayActive;
        if (!overlayActive) {
            entries.clear();
            return;
        }
        int life = Math.max(1, Math.min(lifeTicks, SeismicMarker.MAX_LIFE_TICKS));
        for (SeismicMarker m : markers) {
            if (entries.size() >= MAX_STORED) entries.remove(0);
            entries.add(new Entry(m, life));
        }
    }

    public void tick() {
        for (Iterator<Entry> it = entries.iterator(); it.hasNext(); ) {
            Entry e = it.next();
            if (--e.ticksLeft <= 0) it.remove();
        }
    }

    public boolean active() {
        return active;
    }

    public List<SeismicMarker> markers() {
        List<SeismicMarker> out = new ArrayList<>(entries.size());
        for (Entry e : entries) out.add(e.marker);
        return out;
    }
}
```

- [ ] **Step 3: The packet and its client handler**

`src/main/java/com/avatarbending/network/earth/SSeismicSensePacket.java`:

```java
package com.avatarbending.network.earth;

import com.avatarbending.client.earth.ClientSeismicHandler;
import com.avatarbending.core.earth.SeismicMarker;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server to client: what the bender's seismic sense feels. Registered PLAY_TO_CLIENT with the
 * 6-argument registerMessage. Bounded both ways: at most {@link SeismicMarker#MAX_MARKERS}
 * markers, a lifetime in [1, {@link SeismicMarker#MAX_LIFE_TICKS}], only known kinds, only finite
 * coordinates — anything else is a {@link DecoderException} (Forge disconnects), never an OOM.
 */
public record SSeismicSensePacket(boolean active, int lifeTicks, List<SeismicMarker> markers) {

    public static void encode(SSeismicSensePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active());
        buf.writeVarInt(Math.max(1, Math.min(msg.lifeTicks(), SeismicMarker.MAX_LIFE_TICKS)));
        int n = Math.min(msg.markers().size(), SeismicMarker.MAX_MARKERS);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            SeismicMarker m = msg.markers().get(i);
            buf.writeByte(m.kind());
            buf.writeFloat(m.x());
            buf.writeFloat(m.y());
            buf.writeFloat(m.z());
            buf.writeFloat(m.width());
            buf.writeFloat(m.height());
        }
    }

    public static SSeismicSensePacket decode(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        int life = buf.readVarInt();
        if (life < 1 || life > SeismicMarker.MAX_LIFE_TICKS) throw new DecoderException("seismic lifetime out of range: " + life);
        int n = buf.readVarInt();
        if (n < 0 || n > SeismicMarker.MAX_MARKERS) throw new DecoderException("too many seismic markers: " + n);
        List<SeismicMarker> markers = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            byte kind = buf.readByte();
            if (!SeismicMarker.validKind(kind)) throw new DecoderException("unknown seismic marker kind: " + kind);
            SeismicMarker m = new SeismicMarker(kind, buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat());
            if (!m.finite()) throw new DecoderException("malformed seismic marker: " + m);
            markers.add(m);
        }
        return new SSeismicSensePacket(active, life, List.copyOf(markers));
    }

    public static void handle(SSeismicSensePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientSeismicHandler.apply(msg)));
        ctx.get().setPacketHandled(true);
    }
}
```

`src/main/java/com/avatarbending/client/earth/ClientSeismicState.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.SeismicOverlayModel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The local player's seismic overlay state; markers age on the 20 Hz client tick. Cleared on logout. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientSeismicState {
    private static final SeismicOverlayModel MODEL = new SeismicOverlayModel();

    private ClientSeismicState() {}

    public static SeismicOverlayModel model() {
        return MODEL;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) MODEL.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        MODEL.apply(false, 1, java.util.List.of());
    }
}
```

`src/main/java/com/avatarbending/client/earth/ClientSeismicHandler.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.network.earth.SSeismicSensePacket;

/** Isolated so the packet class never touches client-only types on a dedicated server. */
public final class ClientSeismicHandler {
    private ClientSeismicHandler() {}

    public static void apply(SSeismicSensePacket msg) {
        ClientSeismicState.model().apply(msg.active(), msg.lifeTicks(), msg.markers());
    }
}
```

Register in `src/main/java/com/avatarbending/network/Net.java`, at the end of `register()` (shared file, one call; ledger it):

```java
        // Plan 3B: seismic sense overlay (server to client only; bounded decoder).
        CHANNEL.registerMessage(id++, com.avatarbending.network.earth.SSeismicSensePacket.class,
                com.avatarbending.network.earth.SSeismicSensePacket::encode,
                com.avatarbending.network.earth.SSeismicSensePacket::decode,
                com.avatarbending.network.earth.SSeismicSensePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
```

Run the four unit tests: Expected PASS except the definition test (until Step 5). Prove `decodeRejectsAnOversizedCount` can fail: delete the `n > MAX_MARKERS` check → red (it tries to read 1,000,000 markers and hits the end of the buffer with an `IndexOutOfBoundsException`, not a `DecoderException`); restore.

- [ ] **Step 4: The server scan, reads and probe**

`src/main/java/com/avatarbending/world/earth/SeismicScanner.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Seismic sense's vibration scan (earth spec #12): grounded creatures within the fidelity's
 * radius (through walls — vibration, not sight), plus — with entity detail — nearby metal blocks
 * and underground cavities. On sand (no entity detail) creatures are fuzzy blobs.
 */
public final class SeismicScanner {
    public static final int MAX_ENTITIES = 64;
    public static final int MAX_METAL = 32;
    public static final int MAX_CAVITIES = 64;

    private SeismicScanner() {}

    public static List<SeismicMarker> scan(ServerPlayer player, SeismicFidelity fidelity) {
        List<SeismicMarker> out = new ArrayList<>();
        if (fidelity == SeismicFidelity.NONE) return out;
        ServerLevel level = player.serverLevel();
        int r = Math.max(1, fidelity.radius());
        Vec3 centre = player.position();
        int entities = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r),
                e -> e != player && e.isAlive())) {
            if (entities >= MAX_ENTITIES) break;
            if (e.position().distanceTo(centre) > r) continue;
            if (!e.onGround() && !e.isInWater() && !e.onClimbable()) continue;
            if (fidelity.entityDetail()) {
                byte kind = e instanceof Player ? SeismicMarker.PLAYER
                        : e instanceof Enemy ? SeismicMarker.HOSTILE : SeismicMarker.PASSIVE;
                out.add(new SeismicMarker(kind, (float) e.getX(), (float) e.getY(), (float) e.getZ(),
                        e.getBbWidth(), e.getBbHeight()));
            } else {
                out.add(new SeismicMarker(SeismicMarker.FUZZY,
                        (float) e.getX() + SeismicMarker.jitter(e.getId(), 0), (float) e.getY(),
                        (float) e.getZ() + SeismicMarker.jitter(e.getId(), 2), 1.5f, 1.5f));
            }
            entities++;
        }
        if (!fidelity.entityDetail()) return out;

        BlockPos feet = player.blockPosition();
        int metalR = Math.min(r, 6);
        int metal = 0;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-metalR, -metalR, -metalR), feet.offset(metalR, metalR, metalR))) {
            if (metal >= MAX_METAL) break;
            BlockState s = level.getBlockState(pos);
            if (!s.isAir() && EarthBlockTags.of(level, pos, s) == EarthMatter.Bendability.METAL) {
                out.add(new SeismicMarker(SeismicMarker.METAL, pos.getX() + 0.5f, pos.getY(), pos.getZ() + 0.5f, 1f, 1f));
                metal++;
            }
        }

        int cavR = Math.min(r, 15);
        int cavities = 0;
        for (int dx = -cavR; dx <= cavR && cavities < MAX_CAVITIES; dx += 3) {
            for (int dz = -cavR; dz <= cavR && cavities < MAX_CAVITIES; dz += 3) {
                for (int dy = -12; dy <= -2 && cavities < MAX_CAVITIES; dy += 2) {
                    BlockPos pos = feet.offset(dx, dy, dz);
                    if (level.getBlockState(pos).isAir() && enclosedAbove(level, pos)) {
                        out.add(new SeismicMarker(SeismicMarker.CAVITY, pos.getX() + 0.5f, pos.getY(), pos.getZ() + 0.5f, 1f, 1f));
                        cavities++;
                    }
                }
            }
        }
        return out;
    }

    private static boolean enclosedAbove(ServerLevel level, BlockPos pos) {
        for (int i = 1; i <= 4; i++) {
            if (!level.getBlockState(pos.above(i)).isAir()) return true;
        }
        return false;
    }
}
```

`src/main/java/com/avatarbending/world/earth/SeismicSense.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.HeartRead;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.network.Net;
import com.avatarbending.network.earth.SSeismicSensePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Seismic sense's server services: the heartbeat read, the cavity probe, and the overlay packet. */
public final class SeismicSense {
    private static final Map<UUID, HeartRead.Reading> LAST_READING = new HashMap<>();
    private static final Map<UUID, Integer> LAST_PROBE = new HashMap<>();

    public record Cavity(int depth, int cells, List<SeismicMarker> markers) {}

    private SeismicSense() {}

    /** Heartbeat and breathing of {@code target}; empty when the fidelity allows no heartbeat (sand). */
    public static Optional<HeartRead.Reading> readHeart(LivingEntity target, SeismicFidelity fidelity) {
        if (!fidelity.heartbeat()) return Optional.empty();
        boolean hurt = target.getLastDamageSource() != null || target.hurtTime > 0;
        float health = target.getHealth() / Math.max(1f, target.getMaxHealth());
        return Optional.of(HeartRead.of(hurt, target.isSprinting(), health));
    }

    /** The shallowest air pocket in the 5x5 columns under {@code feet}, 2..maxDepth blocks down. */
    public static Optional<Cavity> probe(ServerLevel level, BlockPos feet, int maxDepth) {
        int first = -1;
        int cells = 0;
        List<SeismicMarker> markers = new ArrayList<>();
        int depthCap = Math.max(2, Math.min(maxDepth, 48));
        for (int d = 2; d <= depthCap; d++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos pos = feet.offset(dx, -d, dz);
                    if (!level.isInWorldBounds(pos) || !level.getBlockState(pos).isAir()) continue;
                    if (first < 0) first = d;
                    cells++;
                    if (markers.size() < SeismicMarker.MAX_MARKERS) {
                        markers.add(new SeismicMarker(SeismicMarker.CAVITY, pos.getX() + 0.5f, pos.getY(), pos.getZ() + 0.5f, 1f, 1f));
                    }
                }
            }
        }
        return first < 0 ? Optional.empty() : Optional.of(new Cavity(first, cells, markers));
    }

    public static void rememberReading(ServerPlayer caster, HeartRead.Reading reading) {
        LAST_READING.put(caster.getUUID(), reading);
    }

    public static Optional<HeartRead.Reading> lastReading(ServerPlayer caster) {
        return Optional.ofNullable(LAST_READING.get(caster.getUUID()));
    }

    public static void rememberProbe(ServerPlayer caster, int depth) {
        LAST_PROBE.put(caster.getUUID(), depth);
    }

    /** Depth of the last probe's cavity, -1 for solid ground, empty if never probed. */
    public static Optional<Integer> lastProbeDepth(ServerPlayer caster) {
        return Optional.ofNullable(LAST_PROBE.get(caster.getUUID()));
    }

    public static void send(ServerPlayer player, boolean active, int lifeTicks, List<SeismicMarker> markers) {
        if (player.connection == null) return;
        Net.sendToClient(player, new SSeismicSensePacket(active, lifeTicks, markers));
    }
}
```

`src/main/java/com/avatarbending/world/earth/SeismicSenseBehaviour.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** While seismic sense is on: rescan every 10 ticks and send the overlay; off sends a clear. */
public final class SeismicSenseBehaviour implements StatusBehaviour {
    static final int SCAN_PERIOD = 10;

    @Override
    public void start(ServerPlayer player, float magnitude) {
        SeismicSense.send(player, true, 1, List.of());
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        if (player.tickCount % SCAN_PERIOD != 0) return;
        List<SeismicMarker> markers = SeismicScanner.scan(player, SeismicFidelity.of(EarthGroundSampler.sample(player)));
        SeismicSense.send(player, true, SCAN_PERIOD + 5, markers);
        if (markers.stream().anyMatch(m -> m.kind() <= SeismicMarker.FUZZY)) {
            EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "impact", 0.15f, 1.6f);
        }
    }

    @Override
    public void end(ServerPlayer player) {
        SeismicSense.send(player, false, 1, List.of());
    }
}
```

In `EarthSetup.install()` add:

```java
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.SEISMIC_SENSE, new SeismicSenseBehaviour());
```

- [ ] **Step 5: The three Seismic Sense abilities**

`src/main/java/com/avatarbending/ability/earth/SeismicSenseToggle.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth spec ability 12, <b>Seismic Sense</b> — canon <i>seismic sense</i> (the badgermoles' art;
 * Toph). L toggles a 360-degree vibration sense: an overlay marking creatures, metal and cavities
 * through walls and dust. Fidelity follows 3A's rules (bare feet for full range; sand is fuzzy).
 *
 * <p>Animation reference (P-3): Absolute stillness — feet flat and parallel, knees soft, arms
 * hanging, head level and eyes closed. A single toe-tap begins it; thereafter only the breathing
 * moves.
 */
public class SeismicSenseToggle extends EarthAbility {
    public SeismicSenseToggle() {
        super("seismic_sense", "seismic_sense", AbilityVariant.PRIMARY, MasteryTier.MASTER, 4f, 10);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (EarthStatuses.has(player, EarthStatus.SEISMIC_SENSE)) {
            EarthStatuses.clear(player, EarthStatus.SEISMIC_SENSE);
            return;
        }
        EarthStatuses.apply(player, EarthStatus.SEISMIC_SENSE, EarthStatuses.INDEFINITE, 1f);
        EarthSoundCues.hero(player.serverLevel(), player.position(), "seismic_pulse", 0.5f, 1.0f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/SeismicSenseTruthSeeing.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.HeartRead;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthGroundSampler;
import com.avatarbending.world.earth.SeismicSense;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * Seismic Sense's R modifier — canon lie detection ("truth-seeing"): read a nearby player's or
 * NPC's heartbeat and breathing; a stressed heart is flagged as a possible lie. Impossible on sand.
 *
 * <p>Animation reference (P-3): the stillness pose, one palm turned toward the subject.
 */
public class SeismicSenseTruthSeeing extends EarthAbility {
    static final double RANGE = 8.0;

    public SeismicSenseTruthSeeing() {
        super("seismic_sense_truth_seeing", "seismic_sense", AbilityVariant.MODIFIER, MasteryTier.MASTER, 4f, 40);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        if (target == null) return;
        SeismicFidelity fidelity = SeismicFidelity.of(EarthGroundSampler.sample(player));
        Optional<HeartRead.Reading> reading = SeismicSense.readHeart(target, fidelity);
        if (reading.isEmpty()) {
            tell(player, Component.translatable("message.avatarbending.earth.seismic_fuzzy"));
            return;
        }
        HeartRead.Reading r = reading.get();
        SeismicSense.rememberReading(player, r);
        tell(player, Component.translatable("message.avatarbending.earth.heartbeat", target.getDisplayName(), r.bpm(),
                Component.translatable(r.breathingFast() ? "message.avatarbending.earth.breathing_fast"
                        : "message.avatarbending.earth.breathing_calm"),
                Component.translatable(r.lying() ? "message.avatarbending.earth.lying"
                        : "message.avatarbending.earth.truthful")));
    }

    private static void tell(ServerPlayer player, Component message) {
        if (player.connection != null) player.displayClientMessage(message, true);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/SeismicSenseCavityProbe.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.SeismicSense;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Seismic Sense's shift variant — probe downward for <b>subterranean cavities</b> (Lin finding the
 * Equalist factory under the Sato estate): reports the depth and size of the nearest hollow below
 * and marks it on the overlay for 10 s.
 *
 * <p>Animation reference (P-3): the stillness pose, a single heavier heel-tap.
 */
public class SeismicSenseCavityProbe extends EarthAbility {
    static final int MAX_DEPTH = 32;

    public SeismicSenseCavityProbe() {
        super("seismic_sense_cavity_probe", "seismic_sense", AbilityVariant.SHIFT, MasteryTier.MASTER, 6f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        Optional<SeismicSense.Cavity> cavity = SeismicSense.probe(player.serverLevel(), feet, MAX_DEPTH);
        EarthSoundCues.hero(player.serverLevel(), player.position(), "seismic_pulse", 0.4f, 0.7f);
        if (cavity.isEmpty()) {
            SeismicSense.rememberProbe(player, -1);
            if (player.connection != null) {
                player.displayClientMessage(Component.translatable("message.avatarbending.earth.no_cavity"), true);
            }
            return;
        }
        SeismicSense.Cavity c = cavity.get();
        SeismicSense.rememberProbe(player, c.depth());
        SeismicSense.send(player, true, 200, c.markers());
        if (player.connection != null) {
            player.displayClientMessage(Component.translatable("message.avatarbending.earth.cavity", c.depth(), c.cells()), true);
        }
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new SeismicSenseToggle());
        registry.register(new SeismicSenseTruthSeeing());
        registry.register(new SeismicSenseCavityProbe());
```

Lang:

```json
  "ability.avatarbending.seismic_sense": "Seismic Sense",
  "ability.avatarbending.seismic_sense_truth_seeing": "Seismic Sense: Truth-Seeing",
  "ability.avatarbending.seismic_sense_cavity_probe": "Seismic Sense: Cavity Probe",
  "message.avatarbending.earth.seismic_fuzzy": "The sand scatters the vibrations: no heartbeat can be read",
  "message.avatarbending.earth.heartbeat": "%s: heart %s bpm, %s, %s",
  "message.avatarbending.earth.breathing_fast": "breathing fast",
  "message.avatarbending.earth.breathing_calm": "breathing calm",
  "message.avatarbending.earth.lying": "lying?",
  "message.avatarbending.earth.truthful": "steady",
  "message.avatarbending.earth.cavity": "Hollow ground %s blocks below (%s open cells)",
  "message.avatarbending.earth.no_cavity": "Solid earth below"
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*HeartReadTest*" --tests "*SeismicOverlayModelTest*" --tests "*SSeismicSensePacketTest*" --tests "*SeismicSenseDefinitionTest*" --tests "*ClientBoundaryTest*" --console=plain`
Expected: PASS (5 + 3 + 5 + 1 + ClientBoundaryTest). Prove `aFreshWoundRacesTheHeart` can fail: change `recentlyHurt ? 38` to `recentlyHurt ? 8` → red; restore.

- [ ] **Step 6: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/SeismicSenseGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.HeartRead;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.world.earth.EarthGroundSampler;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.SeismicScanner;
import com.avatarbending.world.earth.SeismicSense;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 16: Seismic Sense (#12), server side. Fidelity comes from 3A's rules. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SeismicSenseGameTests {

    private SeismicSenseGameTests() {}

    private static boolean sees(List<SeismicMarker> markers, LivingEntity e, byte kind) {
        for (SeismicMarker m : markers) {
            if (m.kind() == kind && Math.abs(m.x() - e.getX()) < 0.6 && Math.abs(m.z() - e.getZ()) < 0.6) return true;
        }
        return false;
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 40)
    public static void seismicSenseToggles(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");
        EarthTestSupport.cast(caster, "seismic_sense", 0f);
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.SEISMIC_SENSE), "L turns seismic sense on");
        h.runAtTickTime(12, () -> {
            EarthTestSupport.cast(caster, "seismic_sense", 0f);
            h.assertFalse(EarthStatuses.has(caster, EarthStatus.SEISMIC_SENSE), "L again turns it off");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 20)
    public static void seismicSenseFeelsThroughWalls(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 0; x < 16; x++) {
            for (int y = 5; y <= 9; y++) h.setBlock(x, y, 6, Blocks.STONE);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        h.runAtTickTime(4, () -> {
            SeismicFidelity f = SeismicFidelity.of(EarthGroundSampler.sample(caster));
            h.assertTrue(f == SeismicFidelity.FULL && f.radius() >= 7,
                    "setup: barefoot on stone must be FULL fidelity reaching 7 blocks (3A), got " + f + " r=" + f.radius());
            h.assertTrue(sees(SeismicScanner.scan(caster, f), husk, SeismicMarker.HOSTILE),
                    "seismic sense must feel a hostile creature behind a solid wall");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 20)
    public static void seismicSenseBootsShortenTheRange(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer barefoot = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        ServerPlayer booted = EarthTestSupport.caster(h, 1.5, 5, 1.5, 0f, 0f);
        booted.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        int full = SeismicFidelity.FULL.radius();
        int degraded = SeismicFidelity.DEGRADED.radius();
        int d = Math.min(full - 1, 13);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 5, 1 + d));
        h.runAtTickTime(4, () -> {
            SeismicFidelity fb = SeismicFidelity.of(EarthGroundSampler.sample(booted));
            h.assertTrue(fb == SeismicFidelity.DEGRADED, "setup: boots degrade seismic sense (3A), got " + fb);
            boolean bareSees = sees(SeismicScanner.scan(barefoot, SeismicFidelity.of(EarthGroundSampler.sample(barefoot))), husk, SeismicMarker.HOSTILE);
            boolean bootSees = sees(SeismicScanner.scan(booted, fb), husk, SeismicMarker.HOSTILE);
            h.assertTrue(bareSees, "barefoot, a creature " + d + " blocks away is felt");
            h.assertTrue(bootSees == (d <= degraded), "with boots only within " + degraded + " blocks (d=" + d + ")");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 20)
    public static void seismicSenseSandIsFuzzyAndHidesHearts(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.SAND, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        h.runAtTickTime(4, () -> {
            SeismicFidelity f = SeismicFidelity.of(EarthGroundSampler.sample(caster));
            List<SeismicMarker> markers = SeismicScanner.scan(caster, f);
            h.assertTrue(markers.stream().anyMatch(m -> m.kind() == SeismicMarker.FUZZY), "on sand the creature is felt, fuzzily");
            h.assertTrue(markers.stream().noneMatch(m -> m.kind() == SeismicMarker.HOSTILE), "with no entity detail");
            h.assertTrue(SeismicSense.readHeart(husk, f).isEmpty(), "lie detection is impossible on sand");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense", timeoutTicks = 20)
    public static void truthSeeingReadsAStressedHeart(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");
        LivingEntity stressed = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        LivingEntity calm = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(14, 5, 14));
        h.runAtTickTime(3, () -> {
            stressed.hurt(h.getLevel().damageSources().generic(), 1f);
            EarthTestSupport.cast(caster, "seismic_sense_truth_seeing", 0f);
            HeartRead.Reading r = SeismicSense.lastReading(caster).orElseThrow();
            h.assertTrue(r.lying() && r.bpm() >= 100, "a freshly hurt heart races and reads as a lie: " + r);
            HeartRead.Reading c = SeismicSense.readHeart(calm, SeismicFidelity.FULL).orElseThrow();
            h.assertFalse(c.lying(), "a calm heart reads steady: " + c);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "seismic_sense")
    public static void cavityProbeFindsTheHollowBelow(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 1, 8, Blocks.AIR);
        h.setBlock(8, 2, 8, Blocks.AIR);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "seismic_sense");

        EarthTestSupport.cast(caster, "seismic_sense_cavity_probe", 0f);

        h.assertTrue(SeismicSense.lastProbeDepth(caster).orElse(-99) == 3,
                "the hollow's top is 3 blocks below the feet, got " + SeismicSense.lastProbeDepth(caster));
        h.succeed();
    }
}
```

- [ ] **Step 7: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +6. If a setup assertion about 3A's fidelity fails, that is a 3A contract difference: ledger it and fix the expectation to 3A's documented rule (do not change 3A).

Prove the guards can fail: `seismicSenseFeelsThroughWalls` — add a line-of-sight clip filter to the entity loop → red; `seismicSenseSandIsFuzzyAndHidesHearts` — drop `if (!fidelity.heartbeat()) return Optional.empty();` → red; `cavityProbeFindsTheHollowBelow` — start the probe loop at `d = 4` → red.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/SeismicMarker.java src/main/java/com/avatarbending/core/earth/HeartRead.java src/main/java/com/avatarbending/core/earth/SeismicOverlayModel.java src/main/java/com/avatarbending/network/earth/SSeismicSensePacket.java src/main/java/com/avatarbending/network/Net.java src/main/java/com/avatarbending/client/earth/ClientSeismicState.java src/main/java/com/avatarbending/client/earth/ClientSeismicHandler.java src/main/java/com/avatarbending/world/earth/SeismicScanner.java src/main/java/com/avatarbending/world/earth/SeismicSense.java src/main/java/com/avatarbending/world/earth/SeismicSenseBehaviour.java src/main/java/com/avatarbending/world/earth/EarthSetup.java src/main/java/com/avatarbending/ability/earth/SeismicSenseToggle.java src/main/java/com/avatarbending/ability/earth/SeismicSenseTruthSeeing.java src/main/java/com/avatarbending/ability/earth/SeismicSenseCavityProbe.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/SeismicSenseGameTests.java src/test/java/com/avatarbending/core/earth/HeartReadTest.java src/test/java/com/avatarbending/core/earth/SeismicOverlayModelTest.java src/test/java/com/avatarbending/network/earth/SSeismicSensePacketTest.java src/test/java/com/avatarbending/ability/earth/SeismicSenseDefinitionTest.java
git commit -m "feat(earth): add Seismic Sense scan, truth-seeing and cavity probe with a bounded overlay packet

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 17: Seismic Sense client overlay and sound ducking

Earth spec ability 12 (L toggle): "an overlay marking entities, blocks and cavities **through walls and dust**". Earth spec 8: "Seismic sense is the quietest thing in the mod — a soft low pulse on activation and a barely-there ping per detected entity, **with all other ambient sound ducked while it is active**, so the overlay reads as a different sense rather than a HUD." Task 16 ships the server scan and the bounded packet into `ClientSeismicState`. This task draws what that model holds and ducks the world's sound while the sense is on. It also fixes Task 16's per-scan cue to spec 8's "ping" (3D registers `earth.seismic_sense.ping`).

**Ruling (how the overlay looks):** each marker is drawn as a wire box with no depth test (it shows through walls) and no depth write. Entities get their true box (a 1.5-block blob on sand), cavity and metal cells get a unit cube. Colours per kind: players pale blue, hostiles red, passive creatures green, fuzzy sand blobs ochre, cavities deep blue, metal grey-white. The alpha pulses between 0.45 and 0.85 over 40 client ticks (2 s, the slow breath of the stillness pose). It is driven by the 20 Hz client tick counter plus partial ticks, never by frame count. Cost if wrong: colour and pulse tuning.

**Ruling (what is ducked):** while the overlay is active, every newly started sound is played at 0.25 of its volume. Exceptions: the `players`, `master` and `voice` categories (bending, including the seismic pulse and pings, and UI), the `avatarbending:earth.seismic_sense.*` and `avatarbending:earth.hero.seismic_pulse` events, and tickable sounds (minecarts, bees, the guardian beam). Tickable sounds are excluded because a delegating wrapper would stop their ticking. Sounds already playing when the sense turns on keep their volume until they end. Forge's `PlaySoundEvent` only sees sounds as they start, and reaching into `SoundEngine`'s live channels needs reflection this plan does not want. Cost if wrong: long ambient loops started before activation are not ducked.

**Ruling (verification):** there is no GUI (rules), so the draw path cannot be exercised headlessly. The world never renders in `runClient` without someone clicking into a world. This task proves the pure parts with JUnit, proves the wrapper's volume maths with a fake `SoundInstance` in JUnit, and runs one `runClient` log check with a temporary hook. The hook builds the render type at client setup and logs its name, so a broken shard or shader supplier fails loudly at startup. The hook is removed before commit. The visual look is a Deferred user check. Cost if wrong: a visual defect is found by the user, not by a test.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/SeismicDucking.java`
- Create: `src/main/java/com/avatarbending/core/earth/SeismicOverlayStyle.java`
- Create: `src/main/java/com/avatarbending/client/earth/SeismicRenderTypes.java`
- Create: `src/main/java/com/avatarbending/client/earth/SeismicOverlayRenderer.java`
- Create: `src/main/java/com/avatarbending/client/earth/DuckedSoundInstance.java`
- Create: `src/main/java/com/avatarbending/client/earth/SeismicSoundDucker.java`
- Modify: `src/main/java/com/avatarbending/client/earth/ClientSeismicState.java` (Task 16's; adds a client tick counter)
- Modify: `src/main/java/com/avatarbending/world/earth/SeismicSenseBehaviour.java` (Task 16's; cue `impact` -> `ping`)
- Test: `src/test/java/com/avatarbending/core/earth/SeismicDuckingTest.java`, `SeismicOverlayStyleTest.java`
- Test: `src/test/java/com/avatarbending/client/earth/DuckedSoundInstanceTest.java`

**Interfaces:**
- Consumes: Task 16 `SeismicMarker` (kinds, `finite()`), `SeismicOverlayModel.active()/markers()`, `ClientSeismicState.model()`; 3D sound names `earth.seismic_sense.ping`, `earth.hero.seismic_pulse`.
- Produces:
  - `SeismicDucking.DUCKED_VOLUME` (0.25f), `SeismicDucking.ducks(boolean senseActive, String sourceName, boolean tickable, String soundId)`, `SeismicDucking.volume(float original, boolean ducked)`.
  - `SeismicOverlayStyle.rgb(byte kind) -> float[3]`, `alpha(int clientTicks, float partialTick)`, `bounds(SeismicMarker) -> double[6]` (minX, minY, minZ, maxX, maxY, maxZ), `PULSE_TICKS` (40), `MIN_ALPHA` (0.45f), `MAX_ALPHA` (0.85f).
  - `SeismicRenderTypes.lines()` (no-depth translucent lines `RenderType`).
  - `DuckedSoundInstance(SoundInstance delegate, float factor)`, `delegate()`.
  - `ClientSeismicState.ticks()`.

- [ ] **Step 1: Write the failing pure tests**

`src/test/java/com/avatarbending/core/earth/SeismicDuckingTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeismicDuckingTest {

    @Test
    void nothingIsDuckedWhileTheSenseIsOff() {
        assertFalse(SeismicDucking.ducks(false, "ambient", false, "minecraft:ambient.cave"));
    }

    @Test
    void ambientWorldSoundIsDuckedWhileTheSenseIsOn() {
        assertTrue(SeismicDucking.ducks(true, "ambient", false, "minecraft:ambient.cave"));
        assertTrue(SeismicDucking.ducks(true, "weather", false, "minecraft:weather.rain"));
        assertTrue(SeismicDucking.ducks(true, "hostile", false, "minecraft:entity.zombie.ambient"));
        assertTrue(SeismicDucking.ducks(true, "music", false, "minecraft:music.game"));
    }

    @Test
    void bendingUiAndVoiceAreNeverDucked() {
        assertFalse(SeismicDucking.ducks(true, "players", false, "avatarbending:earth.earth_fists.release"));
        assertFalse(SeismicDucking.ducks(true, "master", false, "minecraft:ui.button.click"));
        assertFalse(SeismicDucking.ducks(true, "voice", false, "minecraft:ambient.cave"));
    }

    @Test
    void theSensesOwnSoundsAreNeverDucked() {
        assertFalse(SeismicDucking.ducks(true, "blocks", false, "avatarbending:earth.seismic_sense.ping"));
        assertFalse(SeismicDucking.ducks(true, "blocks", false, "avatarbending:earth.hero.seismic_pulse"));
    }

    @Test
    void tickableSoundsAreLeftAlone() {
        assertFalse(SeismicDucking.ducks(true, "neutral", true, "minecraft:entity.minecart.riding"));
    }

    @Test
    void volumeIsScaledAndSane() {
        assertEquals(0.25f, SeismicDucking.volume(1f, true), 1e-6);
        assertEquals(0.8f, SeismicDucking.volume(0.8f, false), 1e-6);
        assertEquals(0f, SeismicDucking.volume(Float.NaN, true), 1e-6);
        assertEquals(0f, SeismicDucking.volume(-3f, true), 1e-6);
    }
}
```

`src/test/java/com/avatarbending/core/earth/SeismicOverlayStyleTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeismicOverlayStyleTest {

    @Test
    void everyKindHasItsOwnColour() {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (byte k = SeismicMarker.PLAYER; k <= SeismicMarker.METAL; k++) {
            float[] c = SeismicOverlayStyle.rgb(k);
            assertEquals(3, c.length);
            for (float v : c) assertTrue(v >= 0f && v <= 1f);
            assertTrue(seen.add(c[0] + "," + c[1] + "," + c[2]), "kind " + k + " shares a colour");
        }
    }

    @Test
    void hostilesAreRed() {
        float[] c = SeismicOverlayStyle.rgb(SeismicMarker.HOSTILE);
        assertTrue(c[0] > c[1] && c[0] > c[2]);
    }

    @Test
    void alphaPulsesOnClientTicksWithinItsBounds() {
        float lo = 1f, hi = 0f;
        for (int t = 0; t < SeismicOverlayStyle.PULSE_TICKS; t++) {
            float a = SeismicOverlayStyle.alpha(t, 0f);
            lo = Math.min(lo, a);
            hi = Math.max(hi, a);
        }
        assertTrue(lo >= SeismicOverlayStyle.MIN_ALPHA - 1e-4 && hi <= SeismicOverlayStyle.MAX_ALPHA + 1e-4);
        assertTrue(hi - lo > 0.3f, "the pulse must be visible");
        assertEquals(SeismicOverlayStyle.alpha(3, 0.5f), SeismicOverlayStyle.alpha(3 + SeismicOverlayStyle.PULSE_TICKS, 0.5f), 1e-5,
                "the pulse is periodic in client ticks");
    }

    @Test
    void entityBoxesStandOnTheirFeetAndCellsAreUnitCubes() {
        double[] b = SeismicOverlayStyle.bounds(new SeismicMarker(SeismicMarker.PLAYER, 10f, 64f, -5f, 0.6f, 1.8f));
        assertArrayEquals(new double[]{9.7, 64, -5.3, 10.3, 65.8, -4.7}, b, 1e-5);
        double[] cell = SeismicOverlayStyle.bounds(new SeismicMarker(SeismicMarker.CAVITY, 3.5f, 12f, 7.5f, 1f, 1f));
        assertArrayEquals(new double[]{3, 12, 7, 4, 13, 8}, cell, 1e-5);
    }
}
```

`src/test/java/com/avatarbending/client/earth/DuckedSoundInstanceTest.java` (a client class tested in plain JUnit with a hand-written fake, so no sound engine or bootstrap is needed):

```java
package com.avatarbending.client.earth;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DuckedSoundInstanceTest {

    private static SoundInstance fake(float volume) {
        return new SoundInstance() {
            public ResourceLocation getLocation() { return new ResourceLocation("minecraft", "ambient.cave"); }
            public WeighedSoundEvents resolve(SoundManager manager) { return null; }
            public Sound getSound() { return null; }
            public SoundSource getSource() { return SoundSource.AMBIENT; }
            public boolean isLooping() { return true; }
            public boolean isRelative() { return false; }
            public int getDelay() { return 7; }
            public float getVolume() { return volume; }
            public float getPitch() { return 0.9f; }
            public double getX() { return 1; }
            public double getY() { return 2; }
            public double getZ() { return 3; }
            public SoundInstance.Attenuation getAttenuation() { return SoundInstance.Attenuation.LINEAR; }
        };
    }

    @Test
    void volumeIsScaledEverythingElsePassesThrough() {
        SoundInstance inner = fake(0.8f);
        DuckedSoundInstance d = new DuckedSoundInstance(inner, 0.25f);
        assertEquals(0.2f, d.getVolume(), 1e-6);
        assertEquals(inner.getLocation(), d.getLocation());
        assertEquals(SoundSource.AMBIENT, d.getSource());
        assertTrue(d.isLooping());
        assertEquals(7, d.getDelay());
        assertEquals(0.9f, d.getPitch(), 1e-6);
        assertEquals(3.0, d.getZ(), 1e-9);
        assertEquals(SoundInstance.Attenuation.LINEAR, d.getAttenuation());
        assertSame(inner, d.delegate());
    }

    @Test
    void aBadFactorNeverAmplifies() {
        assertEquals(0.8f, new DuckedSoundInstance(fake(0.8f), Float.NaN).getVolume(), 1e-6);
        assertEquals(0.8f, new DuckedSoundInstance(fake(0.8f), 4f).getVolume(), 1e-6);
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*SeismicDuckingTest*" --tests "*SeismicOverlayStyleTest*" --tests "*DuckedSoundInstanceTest*" --console=plain`
Expected: FAIL (missing classes).

- [ ] **Step 2: The pure ducking rule and overlay style**

`src/main/java/com/avatarbending/core/earth/SeismicDucking.java`:

```java
package com.avatarbending.core.earth;

import java.util.Set;

/**
 * Earth spec 8: "with all other ambient sound ducked while [seismic sense] is active, so the
 * overlay reads as a different sense rather than a HUD". Pure rule over a sound's category name
 * ({@code SoundSource.getName()}), whether it is tickable, and its full event id.
 */
public final class SeismicDucking {
    public static final float DUCKED_VOLUME = 0.25f;

    /** Bending (players), UI (master) and voice chat are never ducked. */
    private static final Set<String> KEPT_SOURCES = Set.of("players", "master", "voice");

    private SeismicDucking() {}

    public static boolean ducks(boolean senseActive, String sourceName, boolean tickable, String soundId) {
        if (!senseActive || tickable) return false;
        if (sourceName == null || KEPT_SOURCES.contains(sourceName)) return false;
        if (soundId != null && (soundId.startsWith("avatarbending:earth.seismic_sense.")
                || soundId.equals("avatarbending:earth.hero.seismic_pulse"))) return false;
        return true;
    }

    public static float volume(float original, boolean ducked) {
        if (!Float.isFinite(original) || original <= 0f) return 0f;
        return ducked ? original * DUCKED_VOLUME : original;
    }
}
```

`src/main/java/com/avatarbending/core/earth/SeismicOverlayStyle.java`:

```java
package com.avatarbending.core.earth;

/**
 * How the seismic overlay draws a marker (pure): a colour per kind, a slow alpha pulse driven by
 * client ticks (20 Hz; never frames), and the box a marker occupies.
 */
public final class SeismicOverlayStyle {
    public static final int PULSE_TICKS = 40;
    public static final float MIN_ALPHA = 0.45f;
    public static final float MAX_ALPHA = 0.85f;

    private static final float[][] RGB = {
            {0.55f, 0.85f, 1.00f}, // PLAYER
            {1.00f, 0.32f, 0.28f}, // HOSTILE
            {0.55f, 1.00f, 0.50f}, // PASSIVE
            {0.85f, 0.72f, 0.45f}, // FUZZY (sand)
            {0.35f, 0.42f, 1.00f}, // CAVITY
            {0.88f, 0.88f, 0.92f}, // METAL
    };
    private static final float[] UNKNOWN = {0.6f, 0.6f, 0.6f};

    private SeismicOverlayStyle() {}

    public static float[] rgb(byte kind) {
        return SeismicMarker.validKind(kind) ? RGB[kind].clone() : UNKNOWN.clone();
    }

    public static float alpha(int clientTicks, float partialTick) {
        float p = Float.isFinite(partialTick) ? Math.max(0f, Math.min(1f, partialTick)) : 0f;
        double phase = ((Math.floorMod(clientTicks, PULSE_TICKS) + p) / PULSE_TICKS) * 2.0 * Math.PI;
        float wave = (float) (0.5 - 0.5 * Math.cos(phase));
        return MIN_ALPHA + (MAX_ALPHA - MIN_ALPHA) * wave;
    }

    /** {minX, minY, minZ, maxX, maxY, maxZ}: the marker's x/z is its centre, y its bottom. */
    public static double[] bounds(SeismicMarker m) {
        double hw = m.width() / 2.0;
        return new double[]{m.x() - hw, m.y(), m.z() - hw, m.x() + hw, m.y() + m.height(), m.z() + hw};
    }
}
```

Run the two pure tests: Expected PASS (6 + 4). Prove `bendingUiAndVoiceAreNeverDucked` can fail: remove `"players"` from `KEPT_SOURCES` → red; restore. Prove `alphaPulsesOnClientTicksWithinItsBounds` can fail: replace `Math.floorMod(clientTicks, PULSE_TICKS)` with `clientTicks` and `PULSE_TICKS` in the divisor with `PULSE_TICKS * 3` → red (not periodic); restore.

- [ ] **Step 3: The ducking wrapper and the ducker**

`src/main/java/com/avatarbending/client/earth/DuckedSoundInstance.java`:

```java
package com.avatarbending.client.earth;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

import java.util.concurrent.CompletableFuture;

/**
 * A non-tickable sound played quieter while seismic sense is on (earth spec 8). Everything is
 * delegated, including {@code resolve} (which picks the delegate's {@code Sound}) and Forge's
 * {@code getStream}; only {@link #getVolume} is scaled. A factor outside (0, 1] is ignored, so
 * ducking can never amplify.
 */
public final class DuckedSoundInstance implements SoundInstance {
    private final SoundInstance delegate;
    private final float factor;

    public DuckedSoundInstance(SoundInstance delegate, float factor) {
        this.delegate = delegate;
        this.factor = Float.isFinite(factor) && factor > 0f && factor <= 1f ? factor : 1f;
    }

    public SoundInstance delegate() { return delegate; }

    @Override public ResourceLocation getLocation() { return delegate.getLocation(); }
    @Override public WeighedSoundEvents resolve(SoundManager manager) { return delegate.resolve(manager); }
    @Override public Sound getSound() { return delegate.getSound(); }
    @Override public SoundSource getSource() { return delegate.getSource(); }
    @Override public boolean isLooping() { return delegate.isLooping(); }
    @Override public boolean isRelative() { return delegate.isRelative(); }
    @Override public int getDelay() { return delegate.getDelay(); }
    @Override public float getVolume() { return delegate.getVolume() * factor; }
    @Override public float getPitch() { return delegate.getPitch(); }
    @Override public double getX() { return delegate.getX(); }
    @Override public double getY() { return delegate.getY(); }
    @Override public double getZ() { return delegate.getZ(); }
    @Override public SoundInstance.Attenuation getAttenuation() { return delegate.getAttenuation(); }
    @Override public boolean canStartSilent() { return delegate.canStartSilent(); }
    @Override public boolean canPlaySound() { return delegate.canPlaySound(); }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary library, Sound sound, boolean looping) {
        return delegate.getStream(library, sound, looping);
    }
}
```

`src/main/java/com/avatarbending/client/earth/SeismicSoundDucker.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.SeismicDucking;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Earth spec 8: every other ambient sound is ducked while the local player's seismic sense is on. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class SeismicSoundDucker {
    private SeismicSoundDucker() {}

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || sound instanceof DuckedSoundInstance) return;
        boolean ducks = SeismicDucking.ducks(ClientSeismicState.model().active(), sound.getSource().getName(),
                sound instanceof TickableSoundInstance, sound.getLocation().toString());
        if (ducks) event.setSound(new DuckedSoundInstance(sound, SeismicDucking.DUCKED_VOLUME));
    }
}
```

Run: `... test --tests "*DuckedSoundInstanceTest*" --console=plain` → PASS (2). Prove `volumeIsScaledEverythingElsePassesThrough` can fail: return `delegate.getVolume()` unscaled → red; restore.

- [ ] **Step 4: The no-depth line render type and the overlay renderer**

`src/main/java/com/avatarbending/client/earth/SeismicRenderTypes.java`:

```java
package com.avatarbending.client.earth;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

import java.util.OptionalDouble;

/**
 * The seismic overlay's line type: vanilla's lines shader, translucent, depth test ALWAYS (GL
 * 519) so boxes show through walls and dust, colour-only writes (no depth write). Built only from
 * public RenderStateShard constructors (verified against the 1.20.1 mapped jar); every GL state
 * the shards change is restored by their own clear runnables (blend off + default blend func;
 * the depth shard restores LEQUAL).
 */
public final class SeismicRenderTypes {
    private static final int GL_ALWAYS = 519;

    private static final RenderType LINES = RenderType.create("avatarbending_seismic_lines",
            DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 4096, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getRendertypeLinesShader))
                    .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(2.0)))
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard("avatarbending_seismic_translucent",
                            () -> {
                                RenderSystem.enableBlend();
                                RenderSystem.defaultBlendFunc();
                            },
                            () -> {
                                RenderSystem.disableBlend();
                                RenderSystem.defaultBlendFunc();
                            }))
                    .setDepthTestState(new RenderStateShard.DepthTestStateShard("always", GL_ALWAYS))
                    .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
                    .createCompositeState(false));

    private SeismicRenderTypes() {}

    public static RenderType lines() {
        return LINES;
    }
}
```

`src/main/java/com/avatarbending/client/earth/SeismicOverlayRenderer.java`:

```java
package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.core.earth.SeismicOverlayModel;
import com.avatarbending.core.earth.SeismicOverlayStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Draws seismic sense's markers (earth spec #12: "marking entities, blocks and cavities through
 * walls and dust") after translucent blocks, in camera-relative space, as wire boxes. Boxes are
 * volumes, so they read from every view angle (no flat band seen edge-on). One draw batch, ended
 * explicitly so no other render type shares the no-depth state.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class SeismicOverlayRenderer {
    private SeismicOverlayRenderer() {}

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        SeismicOverlayModel model = ClientSeismicState.model();
        if (!model.active()) return;
        List<SeismicMarker> markers = model.markers();
        if (markers.isEmpty()) return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(SeismicRenderTypes.lines());
        float alpha = SeismicOverlayStyle.alpha(ClientSeismicState.ticks(), event.getPartialTick());

        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (SeismicMarker m : markers) {
            if (!m.finite()) continue;
            double[] b = SeismicOverlayStyle.bounds(m);
            float[] c = SeismicOverlayStyle.rgb(m.kind());
            LevelRenderer.renderLineBox(pose, lines, b[0], b[1], b[2], b[3], b[4], b[5], c[0], c[1], c[2], alpha);
        }
        pose.popPose();
        buffers.endBatch(SeismicRenderTypes.lines());
    }
}
```

In `src/main/java/com/avatarbending/client/earth/ClientSeismicState.java` (Task 16), add a tick counter: a field `private static int ticks;`, increment it in `onClientTick` when `event.phase == TickEvent.Phase.END` (next to `MODEL.tick()`), and add:

```java
    /** Client ticks since start (20 Hz), for the overlay pulse; never frame-counted. */
    public static int ticks() {
        return ticks;
    }
```

In `src/main/java/com/avatarbending/world/earth/SeismicSenseBehaviour.java` (Task 16), change the per-scan cue to spec 8's ping (3D registers `earth.seismic_sense.ping`):

```java
            EarthSoundCues.play(player.serverLevel(), player.position(), "seismic_sense", "ping", 0.15f, 1.6f);
```

- [ ] **Step 5: Build, boundary test, and one runClient log check**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL; `ClientBoundaryTest` green (`core/earth/SeismicDucking`, `SeismicOverlayStyle` import nothing from `client` or `net.minecraft`).

Temporary hook (remove before commit). In `SeismicRenderTypes`, add:

```java
    // TEMP Task 17 log check - remove before commit
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.avatarbending.AvatarBending.MODID,
            bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD, value = net.minecraftforge.api.distmarker.Dist.CLIENT)
    public static final class TempCheck {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void onClientSetup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) {
            com.avatarbending.AvatarBending.LOGGER.info("SEISMIC-CHECK render type ready: {}", lines());
        }
    }
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runClient --console=plain` in the background. Once `run/logs/latest.log` contains the `SEISMIC-CHECK` line and `Sound engine started`, stop the client with a process kill. Find the PID with `tasklist | grep -i java`, then run `taskkill //F //PID <pid>`. This is a process kill, not desktop control, and the lock is released when the command ends. Then:

```bash
grep -n "SEISMIC-CHECK" run/logs/latest.log
grep -n -i "avatarbending" run/logs/latest.log | grep -i -E "error|exception" || echo "no avatarbending errors"
```

Expected: one `SEISMIC-CHECK render type ready: ...` line containing `avatarbending_seismic_lines`, and `no avatarbending errors`. Delete `TempCheck`, then `git diff src/main/java/com/avatarbending/client/earth/SeismicRenderTypes.java` must show only the final file (no `TempCheck`). Report the two grep outputs.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/SeismicDucking.java src/main/java/com/avatarbending/core/earth/SeismicOverlayStyle.java src/main/java/com/avatarbending/client/earth/SeismicRenderTypes.java src/main/java/com/avatarbending/client/earth/SeismicOverlayRenderer.java src/main/java/com/avatarbending/client/earth/DuckedSoundInstance.java src/main/java/com/avatarbending/client/earth/SeismicSoundDucker.java src/main/java/com/avatarbending/client/earth/ClientSeismicState.java src/main/java/com/avatarbending/world/earth/SeismicSenseBehaviour.java src/test/java/com/avatarbending/core/earth/SeismicDuckingTest.java src/test/java/com/avatarbending/core/earth/SeismicOverlayStyleTest.java src/test/java/com/avatarbending/client/earth/DuckedSoundInstanceTest.java
git commit -m "feat(earth): draw the seismic overlay through walls and duck ambient sound while it is on

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 18: Metalbending (#13) — hurl metal, cable grapple, ironshard cloud, creeping metal, metal armor, line skating

Earth spec ability 13, **Metalbending**. Canon *metal levitation*, *hurl metal*, *creeping metal*, *ironshard cloud*, *metal cables* / *line skating*, *metal armor*. Inputs:
- L: levitate and hurl metal. With a cable spool equipped, a grapple instead.
- Hold: **ironshard cloud**, a fan of metal shards.
- R: **creeping metal**. Squeeze a metal surface so a ripple of warped metal races along it to the target.
- Shift: **metal armor** from carried ingots or plates. With cables, **line skating** along wires and roof edges.

Toph escaping Xin Fu's cage; Republic City police on the power lines; Kuvira's shard cloud. Metal is bent only by players who learned the `avatarbending:metalbending` family. That is the engine's `hasLearned(family)` check plus `EarthWorldEdit.beginMetal` for block writes, both from Task 2. Netherite (platinum) is never bent by anyone, because 3A's tags classify it `NEVER`.

**Ruling (sources):** "hurl metal" lifts a real metal-tag block: the aimed one within 6 blocks, otherwise the nearest metal block with air above within 3 blocks of the feet. The block is taken out of the world through a metalbender session and lands as a real block, like Earth Fists' rock. The ironshard cloud uses carried iron first (1 iron ingot, or up to 6 iron nuggets). Otherwise it shatters the aimed metal block. Shards are consumed and are phantom (they never become blocks), so a shattered block is gone: earthbending is not a farm (spec 2.2). Cost if wrong: one source rule.

**Ruling (cable grapple):** the cable is not an entity. With `EarthItems.METAL_CABLE_SPOOL` in either hand, L casts a 24-block line. If it hits a block, the bender is pulled toward the hit point at up to 2.0 blocks/tick with a 0.25 lift, and fall distance resets. Nothing is consumed (the cable retracts). This is a labelled deviation: the canon cable is a visible line, and drawing one is deferred. Cost if wrong: grapple feel.

**Ruling (creeping metal is not a world edit):** Minecraft blocks cannot be warped. The ripple is metal dust and a groan racing one block per tick along a face-connected path of metal-tag blocks (pure BFS, `MetalRipple`, at most 256 cells searched). The path runs from the metal the bender stands on (or the aimed metal within 6) to metal under or beside the target. When the ripple arrives the target takes 6 earth damage (× release) and is cuffed (`EarthBindings.Kind.ROCK_CUFFS`, 40 ticks), because the metal snapped around their feet. With no unbroken metal path, nothing happens. Netherite is not a path. Cost if wrong: a deviation (no permanent warping) and one damage constant.

**Ruling (metal armor):** the armor is made of carried ingots that are **not consumed**. Points are 2 per ingot-equivalent: an iron ingot is 1, a meteorite ingot 2 (3D's `METEORITE_INGOT`, the canon meteorite metal), capped at 4 equivalents (8 armor points, +0.4 knockback resistance). The `METAL_ARMOR` status re-counts carried ingots every 20 ticks and ends when none are left, because the armor is the metal on you. Cost if wrong: one consume call if the armor should eat its metal.

**Ruling (line skating):** while `LINE_SKATING` is active and a cable spool is held, the bender rides any line under the feet with gravity held, at 0.7 blocks/tick along the horizontal look. A line is a metal-tag block such as chains, iron bars or rails (3A's tag lists `minecraft:chain` and `minecraft:iron_bars`), or any `#minecraft:rails`. Sneaking lets go. Cost if wrong: speed tuning.

**Deferred (declared):** *liquid metal whip* and *metal arm hook* are listed among the spec's canon techniques but have no input in the spec's Inputs column; they are not implemented (see `## Deferred`).

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/MetalRipple.java`
- Create: `src/main/java/com/avatarbending/core/earth/MetalArmorRule.java`
- Create: `src/main/java/com/avatarbending/core/earth/ShardFan.java`
- Create: `src/main/java/com/avatarbending/world/earth/MetalArmorBehaviour.java`
- Create: `src/main/java/com/avatarbending/world/earth/LineSkatingBehaviour.java`
- Create: `src/main/java/com/avatarbending/world/earth/Metal.java` (metal sources, carried-iron helpers)
- Modify: `src/main/java/com/avatarbending/world/earth/EarthSetup.java`
- Modify (3D's file; append): `src/main/java/com/avatarbending/registry/EarthEntities.java` (`EARTH_SHARD`)
- Modify: `src/main/java/com/avatarbending/client/earth/EarthRenderers.java`
- Create: `src/main/java/com/avatarbending/ability/earth/Metalbending.java`, `MetalbendingCreepingMetal.java`, `MetalbendingMetalArmor.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/MetalbendingGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/MetalRippleTest.java`, `MetalArmorRuleTest.java`, `ShardFanTest.java`
- Test: `src/test/java/com/avatarbending/ability/earth/MetalbendingDefinitionTest.java`

**Interfaces:**
- Consumes: Task 2 `EarthWorldEdit.beginMetal`, `EarthEditSession.isMetal/canBend/take`; Task 3 `EarthBlockConstruct` (`create`, `damage`, `rise`, `hurl`, `phantom`, `resolves`), `EarthDamage.source`, `EarthParticles.crumble`, `EarthScheduler.schedule`, `EarthBindings.bind`, `EarthSoundCues`; Task 4 `EarthAbility`, `EarthRules`, `EarthCastContext`; Task 13 `EarthStatuses`, `EarthStatus.METAL_ARMOR/LINE_SKATING`, `EarthGravity`; A2 `EarthBlockTags.of/canBend`; D3 `Targeting.raycastBlock/raycastEntity`; E2 `EarthItems.METAL_CABLE_SPOOL`, `METEORITE_INGOT`; E5 `earth.metalbending.cable_zip`, `earth.hero.metal_groan_ping`.
- Produces:
  - `MetalRipple.MAX_NODES` (256), `interface Cells { boolean metal(int x, int y, int z); }`, `path(int[] start, int[] goal, Cells, int maxNodes) -> List<int[]>` (start first; empty when unreachable).
  - `MetalArmorRule.MAX_EQUIVALENTS` (4), `points(int ironIngots, int meteoriteIngots)`, `knockbackResistance(int points)`.
  - `ShardFan.directions(float yawDeg, float pitchDeg, int count, float spreadDeg) -> List<double[]>` (unit vectors).
  - `Metal.source(ServerPlayer, EarthEditSession, double reach)`, `Metal.aimed(ServerPlayer, EarthEditSession, double reach)`, `Metal.holdsSpool(Player)`, `Metal.count(Player, Item)`, `Metal.consume(Player, Item, int max)`, `Metal.isLine(Level, BlockPos)`, `Metal.isRippleMetal(Level, BlockPos)`.
  - `EarthEntities.EARTH_SHARD` (`EntityType<EarthBlockConstruct>`, 0.25 x 0.25).
  - ids `avatarbending:metalbending` (MASTER, 10 chi, 20 t), `avatarbending:metalbending_creeping_metal` (MASTER, MODIFIER, 14 chi, 60 t), `avatarbending:metalbending_metal_armor` (MASTER, SHIFT, 16 chi, 200 t).

- [ ] **Step 1: Write the failing pure and definition tests**

`src/test/java/com/avatarbending/core/earth/MetalRippleTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MetalRippleTest {
    private static MetalRipple.Cells line(int fromZ, int toZ, int... gaps) {
        Set<Integer> holes = new HashSet<>();
        for (int g : gaps) holes.add(g);
        return (x, y, z) -> x == 0 && y == 0 && z >= fromZ && z <= toZ && !holes.contains(z);
    }

    @Test
    void theRippleRacesAlongAnUnbrokenLine() {
        List<int[]> path = MetalRipple.path(new int[]{0, 0, 0}, new int[]{0, 1, 8}, line(0, 8), MetalRipple.MAX_NODES);
        assertFalse(path.isEmpty());
        assertArrayEquals(new int[]{0, 0, 0}, path.get(0));
        int[] last = path.get(path.size() - 1);
        assertTrue(Math.abs(last[2] - 8) <= 1, "it ends under or beside the target");
        assertEquals(path.size() - 1, Math.abs(last[2]), "shortest path, one cell per step");
    }

    @Test
    void aGapBreaksTheRipple() {
        assertTrue(MetalRipple.path(new int[]{0, 0, 0}, new int[]{0, 1, 8}, line(0, 8, 4), MetalRipple.MAX_NODES).isEmpty());
    }

    @Test
    void theSearchIsBounded() {
        MetalRipple.Cells everything = (x, y, z) -> y == 0;
        assertTrue(MetalRipple.path(new int[]{0, 0, 0}, new int[]{0, 1, 500}, everything, MetalRipple.MAX_NODES).isEmpty());
    }

    @Test
    void theStartMustBeMetal() {
        assertTrue(MetalRipple.path(new int[]{5, 5, 5}, new int[]{0, 1, 3}, line(0, 8), MetalRipple.MAX_NODES).isEmpty());
    }
}
```

`src/test/java/com/avatarbending/core/earth/MetalArmorRuleTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetalArmorRuleTest {
    @Test
    void meteoriteMetalCountsDouble() {
        assertEquals(8, MetalArmorRule.points(2, 1));
        assertEquals(4, MetalArmorRule.points(0, 1));
        assertEquals(2, MetalArmorRule.points(1, 0));
    }

    @Test
    void armorIsCappedAndNeverNegative() {
        assertEquals(8, MetalArmorRule.points(64, 64));
        assertEquals(0, MetalArmorRule.points(0, 0));
        assertEquals(0, MetalArmorRule.points(-3, -1));
        assertEquals(0.4f, MetalArmorRule.knockbackResistance(8), 1e-6);
    }
}
```

`src/test/java/com/avatarbending/core/earth/ShardFanTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShardFanTest {
    @Test
    void aFanOfUnitVectorsCentredOnTheLook() {
        List<double[]> fan = ShardFan.directions(0f, 0f, 6, 30f);
        assertEquals(6, fan.size());
        double sumX = 0;
        for (double[] d : fan) {
            assertEquals(1.0, Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]), 1e-6);
            assertTrue(d[2] > 0.8, "yaw 0 looks along +Z");
            sumX += d[0];
        }
        assertEquals(0.0, sumX, 1e-6, "symmetric about the look");
    }

    @Test
    void countIsBounded() {
        assertEquals(1, ShardFan.directions(0f, 0f, 0, 30f).size());
        assertEquals(ShardFan.MAX_SHARDS, ShardFan.directions(0f, 0f, 500, 30f).size());
    }
}
```

`src/test/java/com/avatarbending/ability/earth/MetalbendingDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetalbendingDefinitionTest {
    @Test
    void metalbendingIsAMasterFamilyOfThree() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:metalbending").orElseThrow();
        assertEquals(MasteryTier.MASTER, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        Ability creep = Abilities.REGISTRY.get("avatarbending:metalbending_creeping_metal").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, creep.variant());
        assertEquals("avatarbending:metalbending", creep.family());
        Ability armor = Abilities.REGISTRY.get("avatarbending:metalbending_metal_armor").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, armor.variant());
        assertEquals("avatarbending:metalbending", armor.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*MetalRippleTest*" --tests "*MetalArmorRuleTest*" --tests "*ShardFanTest*" --tests "*MetalbendingDefinitionTest*" --console=plain`
Expected: FAIL (missing classes).

- [ ] **Step 2: The pure rules**

`src/main/java/com/avatarbending/core/earth/MetalRipple.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Creeping metal's path (earth spec #13 R: "a ripple of warped metal races along [a metal
 * surface] to the target"): the shortest face-connected path through metal cells from the start
 * to any metal cell under or beside the goal (|dx| <= 1, |dz| <= 1, goalY - 1 <= y <= goalY).
 * Breadth-first, bounded by {@code maxNodes} visited cells. Pure.
 */
public final class MetalRipple {
    public static final int MAX_NODES = 256;

    @FunctionalInterface
    public interface Cells {
        boolean metal(int x, int y, int z);
    }

    private static final int[][] STEPS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private MetalRipple() {}

    public static List<int[]> path(int[] start, int[] goal, Cells cells, int maxNodes) {
        if (!cells.metal(start[0], start[1], start[2])) return List.of();
        Map<Long, Long> parent = new HashMap<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        long s = key(start[0], start[1], start[2]);
        parent.put(s, s);
        queue.add(start.clone());
        int visited = 0;
        while (!queue.isEmpty() && visited < Math.max(1, maxNodes)) {
            int[] c = queue.poll();
            visited++;
            if (arrived(c, goal)) return unwind(parent, key(c[0], c[1], c[2]));
            for (int[] d : STEPS) {
                int x = c[0] + d[0], y = c[1] + d[1], z = c[2] + d[2];
                long k = key(x, y, z);
                if (parent.containsKey(k) || !cells.metal(x, y, z)) continue;
                parent.put(k, key(c[0], c[1], c[2]));
                queue.add(new int[]{x, y, z});
            }
        }
        return List.of();
    }

    private static boolean arrived(int[] c, int[] goal) {
        return Math.abs(c[0] - goal[0]) <= 1 && Math.abs(c[2] - goal[2]) <= 1 && c[1] >= goal[1] - 1 && c[1] <= goal[1];
    }

    private static List<int[]> unwind(Map<Long, Long> parent, long end) {
        List<int[]> out = new ArrayList<>();
        long k = end;
        while (true) {
            out.add(unkey(k));
            long p = parent.get(k);
            if (p == k) break;
            k = p;
        }
        Collections.reverse(out);
        return out;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    private static int[] unkey(long k) {
        int x = (int) (k >> 38);
        int z = (int) (k << 26 >> 38);
        int y = (int) (k << 52 >> 52);
        return new int[]{x, y, z};
    }
}
```

(The key packs x and z in 26 bits and y in 12 bits, signed, the same layout as vanilla `BlockPos.asLong`, so negative coordinates round-trip.)

`src/main/java/com/avatarbending/core/earth/MetalArmorRule.java`:

```java
package com.avatarbending.core.earth;

/**
 * Metal armor (earth spec #13 shift: "metal armor from carried ingots or plates"): 2 armor
 * points per ingot-equivalent (iron 1, meteorite 2 — the canon sky metal), at most 4 equivalents.
 */
public final class MetalArmorRule {
    public static final int MAX_EQUIVALENTS = 4;
    public static final int POINTS_PER_EQUIVALENT = 2;

    private MetalArmorRule() {}

    public static int points(int ironIngots, int meteoriteIngots) {
        int eq = Math.max(0, ironIngots) + 2 * Math.max(0, meteoriteIngots);
        return Math.min(eq, MAX_EQUIVALENTS) * POINTS_PER_EQUIVALENT;
    }

    public static float knockbackResistance(int points) {
        return Math.max(0, Math.min(points, MAX_EQUIVALENTS * POINTS_PER_EQUIVALENT)) * 0.05f;
    }
}
```

`src/main/java/com/avatarbending/core/earth/ShardFan.java`:

```java
package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/** The ironshard cloud's fan (Kuvira): {@code count} unit directions spread evenly in yaw about the look. */
public final class ShardFan {
    public static final int MAX_SHARDS = 12;

    private ShardFan() {}

    public static List<double[]> directions(float yawDeg, float pitchDeg, int count, float spreadDeg) {
        int n = Math.max(1, Math.min(count, MAX_SHARDS));
        float spread = Float.isFinite(spreadDeg) ? Math.max(0f, Math.min(spreadDeg, 90f)) : 0f;
        List<double[]> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double offset = n == 1 ? 0 : -spread / 2.0 + spread * i / (n - 1);
            double yaw = Math.toRadians(yawDeg + offset);
            double pitch = Math.toRadians(pitchDeg);
            // Minecraft look vector: x = -sin(yaw)cos(pitch), y = -sin(pitch), z = cos(yaw)cos(pitch)
            out.add(new double[]{-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)});
        }
        return out;
    }
}
```

Run the three pure tests: Expected PASS (4 + 2 + 2). Prove `aGapBreaksTheRipple` can fail: make `cells.metal` checks skip the neighbour test (replace `!cells.metal(x, y, z)` with `false`) → red; restore. Prove `meteoriteMetalCountsDouble` can fail: change `2 * Math.max(0, meteoriteIngots)` to `Math.max(0, meteoriteIngots)` → red; restore.

- [ ] **Step 3: Metal helpers, the shard entity type, the two status behaviours**

`src/main/java/com/avatarbending/world/earth/Metal.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/** Metalbending's world helpers: metal sources, carried iron, lines and ripple cells. Netherite is never metal here (3A: platinum = NEVER). */
public final class Metal {
    private Metal() {}

    /** The aimed metal block within {@code reach} that this (metalbender) session may bend, or null. */
    @Nullable
    public static BlockPos aimed(ServerPlayer p, EarthEditSession s, double reach) {
        BlockHitResult hit = Targeting.raycastBlock(p, reach);
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        return s.isMetal(pos) && s.canBend(pos) ? pos.immutable() : null;
    }

    /** The aimed metal, else the nearest bendable metal block with air above within 3 of the feet. */
    @Nullable
    public static BlockPos source(ServerPlayer p, EarthEditSession s, double reach) {
        BlockPos aimed = aimed(p, s, reach);
        if (aimed != null) return aimed;
        Level level = p.level();
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos c = under.offset(dx, dy, dz);
                    if (c.equals(under) || !s.isMetal(c) || !s.canBend(c) || !level.getBlockState(c.above()).isAir()) continue;
                    double d = c.distSqr(under);
                    if (d < bestD) {
                        bestD = d;
                        best = c.immutable();
                    }
                }
            }
        }
        return best;
    }

    public static boolean holdsSpool(Player p) {
        return p.isHolding(EarthItems.METAL_CABLE_SPOOL.get());
    }

    public static int count(Player p, Item item) {
        return p.getInventory().countItem(item);
    }

    /** Removes up to {@code max} of {@code item} from the inventory; returns how many were removed. */
    public static int consume(Player p, Item item, int max) {
        Inventory inv = p.getInventory();
        int left = max;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(item)) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        return max - left;
    }

    /** A line for line skating: a metal-tag block (chains, bars, rails...) or any rail. */
    public static boolean isLine(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir()) return false;
        return s.is(BlockTags.RAILS) || EarthBlockTags.of(level, pos, s) == EarthMatter.Bendability.METAL;
    }

    /** A cell creeping metal can travel through: metal a metalbender may bend (never netherite, never a block entity). */
    public static boolean isRippleMetal(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return !s.isAir() && EarthBlockTags.of(level, pos, s) == EarthMatter.Bendability.METAL
                && EarthBlockTags.canBend(level, pos, s, true);
    }
}
```

Append to `src/main/java/com/avatarbending/registry/EarthEntities.java` (3D's file; after the last field):

```java
    /** Plan 3B Task 18: ironshard-cloud shards (an EarthBlockConstruct drawn at a quarter block). */
    public static final RegistryObject<EntityType<EarthBlockConstruct>> EARTH_SHARD =
            ENTITIES.register("earth_shard", () -> EntityType.Builder
                    .<EarthBlockConstruct>of(EarthBlockConstruct::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(64).updateInterval(1)
                    .build(com.avatarbending.AvatarBending.MODID + ":earth_shard"));
```

In `EarthRenderers.register` add (the block renderer scales the carried block to the entity box, P-15):

```java
        event.registerEntityRenderer(EarthEntities.EARTH_SHARD.get(), EarthBlockConstructRenderer::new);
```

`src/main/java/com/avatarbending/world/earth/MetalArmorBehaviour.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.MetalArmorRule;
import com.avatarbending.registry.EarthItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;

import java.util.UUID;

/**
 * Metal armor (earth spec #13 shift): armor and knockback resistance from the ingots the bender
 * carries (they are the armor; not consumed). Re-counted every 20 ticks; ends with no metal left.
 */
public final class MetalArmorBehaviour implements StatusBehaviour {
    static final UUID ARMOR_ID = UUID.fromString("3f6a1c52-1b7e-4b8e-9a41-6d0c2e7f9a11");
    static final UUID KNOCKBACK_ID = UUID.fromString("3f6a1c52-1b7e-4b8e-9a41-6d0c2e7f9a12");

    public static int carriedPoints(ServerPlayer player) {
        return MetalArmorRule.points(Metal.count(player, Items.IRON_INGOT), Metal.count(player, EarthItems.METEORITE_INGOT.get()));
    }

    @Override
    public void start(ServerPlayer player, float magnitude) {
        apply(player, Math.round(magnitude));
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        if (player.tickCount % 20 != 0) return;
        int points = carriedPoints(player);
        if (points <= 0) {
            EarthStatuses.clear(player, EarthStatus.METAL_ARMOR);
            return;
        }
        apply(player, points);
    }

    @Override
    public void end(ServerPlayer player) {
        remove(player);
    }

    private static void apply(ServerPlayer player, int points) {
        remove(player);
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.addTransientModifier(new AttributeModifier(ARMOR_ID, "avatarbending metal armor", points,
                    AttributeModifier.Operation.ADDITION));
        }
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.addTransientModifier(new AttributeModifier(KNOCKBACK_ID, "avatarbending metal armor",
                    MetalArmorRule.knockbackResistance(points), AttributeModifier.Operation.ADDITION));
        }
    }

    private static void remove(ServerPlayer player) {
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ARMOR_ID);
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) kb.removeModifier(KNOCKBACK_ID);
    }
}
```

`src/main/java/com/avatarbending/world/earth/LineSkatingBehaviour.java`:

```java
package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Line skating (earth spec #13 shift with cables; Republic City police on the power lines): with
 * a cable spool held, ride a line (chain, bars, rail, any metal) under the feet along the
 * horizontal look, gravity held. Sneaking or leaving the line lets go.
 */
public final class LineSkatingBehaviour implements StatusBehaviour {
    static final double SPEED = 0.7;

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        boolean onLine = Metal.holdsSpool(player) && !player.isShiftKeyDown()
                && (Metal.isLine(player.level(), under) || Metal.isLine(player.level(), under.below()));
        if (!onLine) {
            EarthGravity.release(player);
            return;
        }
        EarthGravity.hold(player);
        Vec3 dir = EarthTargets.horizontalLook(player).scale(SPEED);
        player.setDeltaMovement(dir.x, 0.0, dir.z);
        player.hurtMarked = true;
    }

    @Override
    public void end(ServerPlayer player) {
        EarthGravity.release(player);
    }
}
```

In `EarthSetup.install()` add:

```java
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.METAL_ARMOR, new MetalArmorBehaviour());
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.LINE_SKATING, new LineSkatingBehaviour());
```

- [ ] **Step 4: The three Metalbending abilities**

`src/main/java/com/avatarbending/ability/earth/Metalbending.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.ShardFan;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.Metal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Earth spec ability 13, <b>Metalbending</b> — canon <i>metal levitation</i>, <i>hurl metal</i>,
 * <i>metal cables</i>, <i>ironshard cloud</i>. L: lift a real metal block and hurl it (it lands as
 * a block); with a cable spool held, a grapple instead. Hold: the <b>ironshard cloud</b> — a fan
 * of shards from carried iron, or from a shattered metal block. Only for players who learned the
 * metalbending family; netherite (platinum) never bends.
 *
 * <p>Animation reference (P-3): the signature beat is a <b>squeeze</b> — both hands close slowly
 * on nothing, forearms tensing, before anything moves (the seismic lock onto the trace earth in
 * the metal). Hurl is a flat two-handed shove. Toph escaping Xin Fu's cage; Kuvira's shard cloud.
 */
public class Metalbending extends EarthAbility {
    static final double REACH = 6.0;
    static final float HURL_DAMAGE = 7f;
    static final double GRAPPLE_RANGE = 24.0;
    static final double GRAPPLE_SPEED = 2.0;
    static final int SHARDS = 6;
    static final float SHARD_DAMAGE = 3f;
    static final float SHARD_SPREAD = 30f;

    public Metalbending() {
        super("metalbending", "metalbending", AbilityVariant.PRIMARY, MasteryTier.MASTER, 10f, 20);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        if (EarthRules.held(ctx.charge())) {
            ironshardCloud(player, level, release);
        } else if (Metal.holdsSpool(player)) {
            grapple(player, level);
        } else {
            hurl(player, level, release);
        }
    }

    private void hurl(ServerPlayer player, ServerLevel level, float release) {
        try (EarthEditSession s = EarthWorldEdit.beginMetal(level, player, id(), 1)) {
            BlockPos source = Metal.source(player, s, EarthCastContext.range(player, REACH));
            if (source == null) {
                EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
                return;
            }
            EarthEditSession.Take take = s.take(source, Direction.UP);
            if (!take.construct()) return;
            EarthParticles.crumble(level, Vec3.atCenterOf(source), take.state(), 8);
            EarthBlockConstruct metal = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                    Vec3.atBottomCenterOf(source), take.state(), id(), 100);
            metal.damage(EarthRules.scaled(HURL_DAMAGE, release), 0.8 * release).rise(3, 1.8);
            if (take.phantom()) metal.phantom();
        }
        EarthSoundCues.hero(level, player.position(), "metal_groan_ping", 0.8f, 1.0f);
    }

    private void grapple(ServerPlayer player, ServerLevel level) {
        BlockHitResult hit = Targeting.raycastBlock(player, GRAPPLE_RANGE);
        if (hit.getType() != HitResult.Type.BLOCK) {
            EarthSoundCues.play(level, player.position(), "metalbending", "cable_crack", 0.5f, 1.4f);
            return;
        }
        Vec3 to = hit.getLocation().subtract(player.position());
        double distance = to.length();
        if (distance < 1.5) return;
        Vec3 pull = to.normalize().scale(Math.min(GRAPPLE_SPEED, 0.25 * distance)).add(0, 0.25, 0);
        player.setDeltaMovement(pull);
        player.hurtMarked = true;
        player.resetFallDistance();
        EarthSoundCues.play(level, player.position(), "metalbending", "cable_zip", 0.9f, 1.0f);
    }

    private void ironshardCloud(ServerPlayer player, ServerLevel level, float release) {
        int shards = Metal.consume(player, Items.IRON_INGOT, 1) == 1 ? SHARDS : Metal.consume(player, Items.IRON_NUGGET, SHARDS);
        BlockState shardState = Blocks.IRON_BLOCK.defaultBlockState();
        if (shards == 0) {
            try (EarthEditSession s = EarthWorldEdit.beginMetal(level, player, id(), 1)) {
                BlockPos pos = Metal.aimed(player, s, EarthCastContext.range(player, REACH));
                if (pos != null) {
                    EarthEditSession.Take take = s.take(pos, Direction.UP);
                    if (take.construct()) {
                        shards = SHARDS;
                        shardState = take.state();
                        EarthParticles.crumble(level, Vec3.atCenterOf(pos), take.state(), 12);
                    }
                }
            }
        }
        if (shards == 0) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        Vec3 eye = player.getEyePosition();
        float damage = EarthRules.scaled(SHARD_DAMAGE, release);
        for (double[] d : ShardFan.directions(player.getYRot(), player.getXRot(), shards, SHARD_SPREAD)) {
            Vec3 dir = new Vec3(d[0], d[1], d[2]);
            EarthBlockConstruct.create(level, EarthEntities.EARTH_SHARD.get(), player, eye.add(dir.scale(0.8)).subtract(0, 0.125, 0),
                            shardState, id(), 40)
                    .phantom()
                    .hurl(dir.scale(1.8), damage, 0.2 * release, 40);
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 1.3f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/MetalbendingCreepingMetal.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.MetalRipple;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.Metal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Metalbending's R modifier — canon <i>creeping metal</i>: squeeze a metal surface so a ripple of
 * warped metal races along it to the target, snapping around their feet. The ripple follows an
 * unbroken metal path (no path, no ripple); it is dust and sound, not a world edit (labelled
 * deviation — Minecraft blocks cannot warp).
 *
 * <p>Animation reference (P-3): the squeeze, then both palms pressed down and pushed forward
 * along the floor.
 */
public class MetalbendingCreepingMetal extends EarthAbility {
    static final double RANGE = 16.0;
    static final float DAMAGE = 6f;
    static final int CUFF_TICKS = 40;

    public MetalbendingCreepingMetal() {
        super("metalbending_creeping_metal", "metalbending", AbilityVariant.MODIFIER, MasteryTier.MASTER, 14f, 60);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        LivingEntity target = Targeting.raycastEntity(player, EarthCastContext.range(player, RANGE));
        if (target == null) return;
        BlockPos start = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        if (!Metal.isRippleMetal(level, start)) {
            try (EarthEditSession s = EarthWorldEdit.beginMetal(level, player, id(), 0)) {
                start = Metal.aimed(player, s, 6.0);
            }
        }
        if (start == null) {
            tell(player);
            return;
        }
        BlockPos goal = target.blockPosition();
        List<int[]> path = MetalRipple.path(new int[]{start.getX(), start.getY(), start.getZ()},
                new int[]{goal.getX(), goal.getY(), goal.getZ()},
                (x, y, z) -> Metal.isRippleMetal(level, new BlockPos(x, y, z)), MetalRipple.MAX_NODES);
        if (path.isEmpty()) {
            tell(player);
            return;
        }
        EarthSoundCues.hero(level, player.position(), "metal_groan_ping", 0.7f, 0.8f);
        for (int i = 0; i < path.size(); i++) {
            BlockPos cell = new BlockPos(path.get(i)[0], path.get(i)[1], path.get(i)[2]);
            EarthScheduler.schedule(level, i + 1, () ->
                    EarthParticles.crumble(level, Vec3.atCenterOf(cell).add(0, 0.6, 0), level.getBlockState(cell), 4));
        }
        float damage = EarthRules.scaled(DAMAGE, release);
        int[] last = path.get(path.size() - 1);
        BlockPos end = new BlockPos(last[0], last[1], last[2]);
        EarthScheduler.schedule(level, path.size() + 1, () -> {
            if (!target.isAlive() || target.blockPosition().distManhattan(end) > 3) return;
            target.hurt(EarthDamage.source(player), damage);
            EarthBindings.bind(target, EarthBindings.Kind.ROCK_CUFFS, CUFF_TICKS, player);
            EarthSoundCues.play(level, target.position(), familyPath(), "impact", 0.9f, 0.9f);
        });
    }

    private static void tell(ServerPlayer player) {
        if (player.connection != null) {
            player.displayClientMessage(Component.translatable("message.avatarbending.earth.no_metal_path"), true);
        }
    }
}
```

`src/main/java/com/avatarbending/ability/earth/MetalbendingMetalArmor.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.Metal;
import com.avatarbending.world.earth.MetalArmorBehaviour;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Metalbending's shift variant — canon <i>metal armor</i> from carried ingots or plates; with a
 * cable spool held, <i>line skating</i> along wires and roof edges instead.
 *
 * <p>Animation reference (P-3): the squeeze, then both hands swept down the body as the plates
 * close; line skating is upright, knees bent, one arm extended along the cable.
 */
public class MetalbendingMetalArmor extends EarthAbility {
    public MetalbendingMetalArmor() {
        super("metalbending_metal_armor", "metalbending", AbilityVariant.SHIFT, MasteryTier.MASTER, 16f, 200);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        float release = EarthCastContext.release(player);
        if (Metal.holdsSpool(player)) {
            EarthStatuses.apply(player, EarthStatus.LINE_SKATING, EarthRules.scaledTicks(600, release, 1600), 1f);
            EarthSoundCues.play(player.serverLevel(), player.position(), "metalbending", "cable_zip", 0.8f, 1.2f);
            return;
        }
        int points = MetalArmorBehaviour.carriedPoints(player);
        if (points <= 0) {
            if (player.connection != null) {
                player.displayClientMessage(Component.translatable("message.avatarbending.earth.no_metal"), true);
            }
            return;
        }
        EarthStatuses.apply(player, EarthStatus.METAL_ARMOR, EarthRules.scaledTicks(1200, release, 2400), points);
        EarthSoundCues.hero(player.serverLevel(), player.position(), "metal_groan_ping", 0.8f, 1.1f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new Metalbending());
        registry.register(new MetalbendingCreepingMetal());
        registry.register(new MetalbendingMetalArmor());
```

Lang:

```json
  "ability.avatarbending.metalbending": "Metalbending",
  "ability.avatarbending.metalbending_creeping_metal": "Metalbending: Creeping Metal",
  "ability.avatarbending.metalbending_metal_armor": "Metalbending: Metal Armor",
  "entity.avatarbending.earth_shard": "Iron Shard",
  "message.avatarbending.earth.no_metal_path": "No unbroken metal runs to your target",
  "message.avatarbending.earth.no_metal": "You carry no metal to armor yourself with"
```

Run: `... test --tests "*MetalRippleTest*" --tests "*MetalArmorRuleTest*" --tests "*ShardFanTest*" --tests "*MetalbendingDefinitionTest*" --tests "*ClientBoundaryTest*" --console=plain` → PASS.

- [ ] **Step 5: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/MetalbendingGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Plan 3B Task 18: Metalbending (#13). Status ticks are driven directly (test players are never ticked). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class MetalbendingGameTests {

    private MetalbendingGameTests() {}

    private static List<EarthBlockConstruct> shards(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class).stream()
                .filter(c -> c.getType() == EarthEntities.EARTH_SHARD.get()).toList();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending")
    public static void metalbendingHurlsIronOnlyForMetalbenders(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 4, 4, Blocks.IRON_BLOCK);
        ServerPlayer plain = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(plain, MasteryTier.MASTER, "earth_fists");
        h.assertFalse(EarthTestSupport.cast(plain, "metalbending", 0f), "a master who never learned metalbending cannot cast it");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).is(Blocks.IRON_BLOCK), "and the iron does not move");

        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        h.assertTrue(EarthTestSupport.cast(metal, "metalbending", 0f), "a metalbender casts");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).isAir(), "the iron block is lifted out of the ground");
        List<EarthBlockConstruct> held = EarthTestSupport.entities(h, EarthBlockConstruct.class);
        h.assertTrue(held.size() == 1 && held.get(0).carried().is(Blocks.IRON_BLOCK) && held.get(0).resolves(),
                "it flies as real iron that will land as a block");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending")
    public static void metalbendingNeverBendsNetherite(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 4, 4, Blocks.NETHERITE_BLOCK);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        EarthTestSupport.cast(metal, "metalbending", 0f);
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).is(Blocks.NETHERITE_BLOCK), "platinum never bends");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "and nothing is lifted");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending")
    public static void ironshardCloudFansShardsFromCarriedIron(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        metal.getInventory().add(new ItemStack(Items.IRON_NUGGET, 6));

        EarthTestSupport.cast(metal, "metalbending", 1f);

        List<EarthBlockConstruct> s = shards(h);
        h.assertTrue(s.size() == 6, "six shards fan out, got " + s.size());
        h.assertTrue(s.stream().noneMatch(EarthBlockConstruct::resolves), "shards never become blocks");
        h.assertTrue(metal.getInventory().countItem(Items.IRON_NUGGET) == 0, "the nuggets became the shards");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending")
    public static void ironshardCloudShattersAimedMetalWhenEmptyHanded(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.setBlock(8, 6, 5, Blocks.IRON_BLOCK);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");

        EarthTestSupport.cast(metal, "metalbending", 1f);

        h.assertTrue(EarthTestSupport.at(h, 8, 6, 5).isAir(), "the aimed iron block shatters");
        h.assertTrue(shards(h).size() == 6, "into six shards");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending")
    public static void cableGrapplePullsTheBenderToTheWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 4; x <= 12; x++) {
            for (int y = 5; y <= 9; y++) h.setBlock(x, y, 13, Blocks.STONE);
        }
        ServerPlayer withSpool = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(withSpool, MasteryTier.MASTER, "metalbending");
        withSpool.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METAL_CABLE_SPOOL.get()));
        EarthTestSupport.cast(withSpool, "metalbending", 0f);
        h.assertTrue(withSpool.getDeltaMovement().z > 0.5, "the cable pulls the bender toward the wall, dz=" + withSpool.getDeltaMovement().z);

        ServerPlayer without = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(without, MasteryTier.MASTER, "metalbending");
        EarthTestSupport.cast(without, "metalbending", 0f);
        h.assertTrue(without.getDeltaMovement().z < 0.1, "without a spool there is no grapple");
        h.succeed();
    }

    private static void ironLine(GameTestHelper h, int gapZ) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int z = 2; z <= 11; z++) if (z != gapZ) h.setBlock(8, 4, z, Blocks.IRON_BLOCK);
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void creepingMetalRacesAlongIronToTheTarget(GameTestHelper h) {
        ironLine(h, -1);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 8f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        h.runAtTickTime(2, () -> EarthTestSupport.cast(metal, "metalbending_creeping_metal", 0f));
        h.runAtTickTime(30, () -> {
            h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the ripple strikes the target at the end of the metal");
            h.assertTrue(EarthBindings.isBound(husk), "and the metal snaps around its feet");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending", timeoutTicks = 60)
    public static void creepingMetalNeedsAnUnbrokenPath(GameTestHelper h) {
        ironLine(h, 6);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 8f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        h.runAtTickTime(2, () -> EarthTestSupport.cast(metal, "metalbending_creeping_metal", 0f));
        h.runAtTickTime(30, () -> {
            h.assertTrue(husk.getHealth() == husk.getMaxHealth(), "a gap in the metal stops the ripple");
            h.assertFalse(EarthBindings.isBound(husk), "nothing binds the target");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending")
    public static void metalArmorCountsMeteoriteDoubleAndEndsWithoutMetal(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        double base = metal.getAttributeValue(Attributes.ARMOR);
        metal.getInventory().add(new ItemStack(Items.IRON_INGOT, 2));
        metal.getInventory().add(new ItemStack(EarthItems.METEORITE_INGOT.get(), 1));

        EarthTestSupport.cast(metal, "metalbending_metal_armor", 0f);
        h.assertTrue(Math.abs(metal.getAttributeValue(Attributes.ARMOR) - (base + 8)) < 1e-6,
                "two iron + one meteorite ingot = 8 armor points, got " + (metal.getAttributeValue(Attributes.ARMOR) - base));

        metal.getInventory().clearContent();
        EarthStatuses.tick(metal);
        h.assertFalse(EarthStatuses.has(metal, EarthStatus.METAL_ARMOR), "with no metal carried the armor falls away");
        h.assertTrue(Math.abs(metal.getAttributeValue(Attributes.ARMOR) - base) < 1e-6, "and the armor bonus is gone");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "metalbending")
    public static void lineSkatingRidesAChain(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int z = 1; z <= 14; z++) h.setBlock(8, 8, z, Blocks.CHAIN);
        ServerPlayer metal = EarthTestSupport.caster(h, 8.5, 9.0, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(metal, MasteryTier.MASTER, "metalbending");
        metal.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METAL_CABLE_SPOOL.get()));
        EarthTestSupport.cast(metal, "metalbending_metal_armor", 0f);
        h.assertTrue(EarthStatuses.has(metal, EarthStatus.LINE_SKATING), "with a spool, shift is line skating");
        metal.setOnGround(false);

        EarthStatuses.tick(metal);
        h.assertTrue(metal.isNoGravity() && metal.getDeltaMovement().z > 0.5, "the bender rides the chain along the look");

        metal.setShiftKeyDown(true);
        EarthStatuses.tick(metal);
        h.assertFalse(metal.isNoGravity(), "sneaking lets go of the line");
        h.succeed();
    }
}
```

- [ ] **Step 6: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +9.

Prove the guards can fail (break, red, restore, report):
- `metalbendingNeverBendsNetherite`: temporarily make `EarthEditSession.canBend` return `true` for any non-air block without a block entity (skip the `EarthBlockTags.canBend` line) → red (the netherite block is lifted); restore.
- `ironshardCloudFansShardsFromCarriedIron`: drop `.phantom()` on the shards → red.
- `creepingMetalNeedsAnUnbrokenPath`: replace the `MetalRipple.path(...)` cells lambda with `(x, y, z) -> true` → red.
- `metalArmorCountsMeteoriteDoubleAndEndsWithoutMetal`: remove `EarthStatuses.clear(...)` in `MetalArmorBehaviour.tick` → red.
- `lineSkatingRidesAChain`: remove `!player.isShiftKeyDown() &&` → red.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/MetalRipple.java src/main/java/com/avatarbending/core/earth/MetalArmorRule.java src/main/java/com/avatarbending/core/earth/ShardFan.java src/main/java/com/avatarbending/world/earth/Metal.java src/main/java/com/avatarbending/world/earth/MetalArmorBehaviour.java src/main/java/com/avatarbending/world/earth/LineSkatingBehaviour.java src/main/java/com/avatarbending/world/earth/EarthSetup.java src/main/java/com/avatarbending/registry/EarthEntities.java src/main/java/com/avatarbending/client/earth/EarthRenderers.java src/main/java/com/avatarbending/ability/earth/Metalbending.java src/main/java/com/avatarbending/ability/earth/MetalbendingCreepingMetal.java src/main/java/com/avatarbending/ability/earth/MetalbendingMetalArmor.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/MetalbendingGameTests.java src/test/java/com/avatarbending/core/earth/MetalRippleTest.java src/test/java/com/avatarbending/core/earth/MetalArmorRuleTest.java src/test/java/com/avatarbending/core/earth/ShardFanTest.java src/test/java/com/avatarbending/ability/earth/MetalbendingDefinitionTest.java
git commit -m "feat(earth): add Metalbending with hurl, cable grapple, ironshard cloud, creeping metal, metal armor and line skating

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 19: Earth Armor (#15) — earth armor, earth tunneling, meteor fall

Earth spec ability 15, **Earth Armor**. Canon *earth armor*, *earth tunneling*, *meteor fall*. Inputs:
- L: mould rock, pebbles or crystal around the body. This gives heavy fire resistance, with **reduced reach and attack speed** ("great against fire, poor for offence because it limits range of motion").
- R: **earth tunneling**, swimming through the ground out of sight.
- Shift: **meteor fall**, dropping from height onto a target with massive force.

Aang in crystal armour; Toph against Combustion Man and Ozai. The armour is real earth taken from the ground around the bender (earth spec 2.1 construct tier). When it is shed it falls back as constructs that land as real blocks, so material is conserved. The tunnel is a permanent world edit (spec 2.1: "an earthbender who cannot dig a tunnel that stays dug is not an earthbender").

**Ruling (armor numbers):** while `EARTH_ARMOR` is active:
- ARMOR +10 (addition)
- attack speed ×0.7 (multiply-total -0.3)
- `forge:entity_reach` -1 and `forge:block_reach` -1 (addition)
- movement speed ×0.9 (multiply-total -0.1)
- fire damage ×0.25

The armour takes up to 4 bendable surface blocks within 3 of the feet, and integrity is 6 per block. Every point of fire damage the armour absorbs costs a point of integrity. At 0 integrity the armour cracks off (sheds). It lasts 1200 ticks (× release, max 3600). L again sheds it on purpose. Cost if wrong: tuning.

**Ruling (tunneling):** `EARTH_TUNNELING` lasts 200 ticks with gravity held. Each tick the bender drifts 0.3 blocks/tick along the full look vector, and the two cells ahead (feet and head height, along the look) are dug through a fresh `EarthEditSession` (`remove`, journalled, vetoable, never drops). The total is capped by `EarthConfig.capFor("earth_armor_earth_tunneling", 96)` blocks per cast. The status ends:
- when the cap is reached;
- on sneak;
- when a cell ahead is solid and refused (unbendable, metal, platinum, block entity, or a claim veto), so tunneling stops at obsidian.

Ruling: "out of sight" is literal. The bender is inside the earth, so no invisibility effect is added. Cost if wrong: a stealth effect later.

**Ruling (meteor fall):** it needs at least 3 non-collidable cells directly below the feet; otherwise the cast does nothing and says so (chi is spent, like an Earth Fists cast with no source). On cast the bender is driven down at 2.0 blocks/tick. On landing, the `LivingFallEvent` listener does four things:
- cancels the bender's fall damage (multiplier 0);
- strikes every living thing within 4 blocks for `min(20, 6 + 0.5 × fall distance) × release` earth damage, with an upward knock;
- digs a 3×3 crater one block deep under the landing (permanent, journalled, never drops);
- plays the `earthquake_thud` hero cue.

The release multiplier is carried as the status magnitude because the cast context ends before the landing. Cost if wrong: tuning.

**Files:**
- Create: `src/main/java/com/avatarbending/core/earth/EarthArmorRule.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthArmorBehaviour.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthTunnelingBehaviour.java`
- Create: `src/main/java/com/avatarbending/world/earth/MeteorFallBehaviour.java`
- Create: `src/main/java/com/avatarbending/world/earth/EarthArmorEvents.java`
- Modify: `src/main/java/com/avatarbending/world/earth/EarthSetup.java`
- Create: `src/main/java/com/avatarbending/ability/earth/EarthArmor.java`, `EarthArmorEarthTunneling.java`, `EarthArmorMeteorFall.java`
- Modify: `src/main/java/com/avatarbending/ability/earth/EarthAbilities.java`
- Modify (append): `src/main/resources/assets/avatarbending/lang/en_us.json`
- Create: `src/main/java/com/avatarbending/gametest/earth/EarthArmorGameTests.java`
- Test: `src/test/java/com/avatarbending/core/earth/EarthArmorRuleTest.java`
- Test: `src/test/java/com/avatarbending/ability/earth/EarthArmorDefinitionTest.java`

**Interfaces:**
- Consumes: Task 2 `EarthWorldEdit.begin`, `EarthEditSession.take/remove/canBend`; Task 3 `EarthBlockConstruct` (`create`, `fall`, `phantom`), `EarthDamage.source`, `EarthParticles.crumble`, `EarthTargets.bendableSurfaceAround`, `EarthSoundCues`; Task 4 `EarthAbility`, `EarthRules.scaledTicks`, `EarthCastContext.release`; Task 13 `EarthStatuses`, `EarthStatus.EARTH_ARMOR/EARTH_TUNNELING/METEOR_FALL`, `EarthGravity`; A8 `EarthConfig.capFor`; D3 `Targeting.sphere`; E5 hero cues `earthquake_thud`, `earth_grind_loop`.
- Produces:
  - `EarthArmorRule`: `ARMOR_BONUS` (10), `ATTACK_SPEED_FACTOR` (-0.3), `REACH_PENALTY` (-1.0), `SPEED_FACTOR` (-0.1), `FIRE_FACTOR` (0.25f), `INTEGRITY_PER_BLOCK` (6), `MAX_BLOCKS` (4), `METEOR_MIN_DROP` (3), `fireTaken(float)`, `integrityAfter(float integrity, float incoming)`, `meteorDamage(float fallDistance, float release)`.
  - `EarthArmorBehaviour.Shell(BlockState state, boolean phantom)`, `EarthArmorBehaviour.store(ServerPlayer, List<Shell>)`, `integrity(ServerPlayer)`, `absorbFire(ServerPlayer, float) -> float`.
  - `EarthArmorEvents.onLivingHurt`, `onLivingFall`; `MeteorFallBehaviour.impact(ServerPlayer, float fallDistance, float release)`.
  - ids `avatarbending:earth_armor` (MASTER, 16 chi, 300 t), `avatarbending:earth_armor_earth_tunneling` (MASTER, MODIFIER, 12 chi, 200 t), `avatarbending:earth_armor_meteor_fall` (MASTER, SHIFT, 18 chi, 200 t).

- [ ] **Step 1: Write the failing pure and definition tests**

`src/test/java/com/avatarbending/core/earth/EarthArmorRuleTest.java`:

```java
package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthArmorRuleTest {
    @Test
    void armorTakesAQuarterOfFire() {
        assertEquals(2f, EarthArmorRule.fireTaken(8f), 1e-6);
        assertEquals(0f, EarthArmorRule.fireTaken(Float.NaN), 1e-6);
        assertEquals(0f, EarthArmorRule.fireTaken(-4f), 1e-6);
    }

    @Test
    void integrityDropsByWhatTheArmorAbsorbed() {
        assertEquals(18f, EarthArmorRule.integrityAfter(24f, 8f), 1e-6, "8 fire: 2 taken, 6 absorbed");
        assertEquals(0f, EarthArmorRule.integrityAfter(3f, 100f), 1e-6, "never below zero");
    }

    @Test
    void meteorDamageGrowsWithTheDropAndIsCapped() {
        assertEquals(8f, EarthArmorRule.meteorDamage(4f, 1f), 1e-6);
        assertEquals(20f, EarthArmorRule.meteorDamage(400f, 1f), 1e-6);
        assertEquals(16f, EarthArmorRule.meteorDamage(4f, 2f), 1e-6, "neutral jing doubles it");
        assertEquals(6f, EarthArmorRule.meteorDamage(Float.NaN, 1f), 1e-6);
    }
}
```

`src/test/java/com/avatarbending/ability/earth/EarthArmorDefinitionTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthArmorDefinitionTest {
    @Test
    void earthArmorIsAMasterFamilyOfThree() {
        Abilities.bootstrap();
        assertEquals(MasteryTier.MASTER, Abilities.REGISTRY.get("avatarbending:earth_armor").orElseThrow().requiredTier());
        Ability tunnel = Abilities.REGISTRY.get("avatarbending:earth_armor_earth_tunneling").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, tunnel.variant());
        assertEquals("avatarbending:earth_armor", tunnel.family());
        Ability meteor = Abilities.REGISTRY.get("avatarbending:earth_armor_meteor_fall").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, meteor.variant());
        assertEquals("avatarbending:earth_armor", meteor.family());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*EarthArmorRuleTest*" --tests "*EarthArmorDefinitionTest*" --console=plain`
Expected: FAIL (missing classes).

- [ ] **Step 2: The pure rule**

`src/main/java/com/avatarbending/core/earth/EarthArmorRule.java`:

```java
package com.avatarbending.core.earth;

/**
 * Earth armor's numbers (earth spec #15): heavy fire resistance, reduced reach and attack speed
 * ("great against fire, poor for offence because it limits range of motion"), and meteor fall's
 * landing force. Pure.
 */
public final class EarthArmorRule {
    public static final double ARMOR_BONUS = 10.0;
    public static final double ATTACK_SPEED_FACTOR = -0.3;
    public static final double REACH_PENALTY = -1.0;
    public static final double SPEED_FACTOR = -0.1;
    public static final float FIRE_FACTOR = 0.25f;
    public static final int INTEGRITY_PER_BLOCK = 6;
    public static final int MAX_BLOCKS = 4;
    public static final int METEOR_MIN_DROP = 3;

    private EarthArmorRule() {}

    /** Fire damage that gets through the armor. */
    public static float fireTaken(float amount) {
        if (!Float.isFinite(amount) || amount <= 0f) return 0f;
        return amount * FIRE_FACTOR;
    }

    /** Integrity left after a fire hit of {@code incoming}: the absorbed part is spent. */
    public static float integrityAfter(float integrity, float incoming) {
        float absorbed = Float.isFinite(incoming) && incoming > 0f ? incoming - fireTaken(incoming) : 0f;
        return Math.max(0f, integrity - absorbed);
    }

    public static float meteorDamage(float fallDistance, float release) {
        float fall = Float.isFinite(fallDistance) ? Math.max(0f, fallDistance) : 0f;
        float r = Float.isFinite(release) ? Math.max(1f, Math.min(release, 3f)) : 1f;
        return Math.min(20f, 6f + 0.5f * fall) * r;
    }
}
```

Run: Expected PASS (3) for `EarthArmorRuleTest`. Prove `integrityDropsByWhatTheArmorAbsorbed` can fail: return `integrity - incoming` → red; restore.

- [ ] **Step 3: The three behaviours and the events**

`src/main/java/com/avatarbending/world/earth/EarthArmorBehaviour.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Earth armor (earth spec #15 L): the earth taken from the ground is worn as plates. Heavy
 * defence and fire resistance; reduced reach, attack speed and pace. When it ends the plates
 * fall away as constructs that land as real blocks (material conserving; phantom plates — taken
 * under a cap or constructs_only — vanish).
 */
public final class EarthArmorBehaviour implements StatusBehaviour {
    public record Shell(BlockState state, boolean phantom) {}

    static final UUID ARMOR_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e01");
    static final UUID ATTACK_SPEED_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e02");
    static final UUID ENTITY_REACH_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e03");
    static final UUID BLOCK_REACH_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e04");
    static final UUID SPEED_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e05");

    private static final Map<UUID, List<Shell>> SHELLS = new HashMap<>();
    private static final Map<UUID, Float> INTEGRITY = new HashMap<>();

    /** Called by the ability right before it applies the status. */
    public static void store(ServerPlayer player, List<Shell> shells) {
        SHELLS.put(player.getUUID(), List.copyOf(shells));
        INTEGRITY.put(player.getUUID(), (float) (shells.size() * EarthArmorRule.INTEGRITY_PER_BLOCK));
    }

    public static float integrity(ServerPlayer player) {
        return INTEGRITY.getOrDefault(player.getUUID(), 0f);
    }

    /** Returns the fire damage that gets through; cracks the armor off when integrity runs out. */
    public static float absorbFire(ServerPlayer player, float amount) {
        float left = EarthArmorRule.integrityAfter(integrity(player), amount);
        INTEGRITY.put(player.getUUID(), left);
        float taken = EarthArmorRule.fireTaken(amount);
        if (left <= 0f) EarthStatuses.clear(player, EarthStatus.EARTH_ARMOR);
        return taken;
    }

    @Override
    public void start(ServerPlayer player, float magnitude) {
        modify(player, Attributes.ARMOR, ARMOR_ID, EarthArmorRule.ARMOR_BONUS, AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, EarthArmorRule.ATTACK_SPEED_FACTOR, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modify(player, ForgeMod.ENTITY_REACH.get(), ENTITY_REACH_ID, EarthArmorRule.REACH_PENALTY, AttributeModifier.Operation.ADDITION);
        modify(player, ForgeMod.BLOCK_REACH.get(), BLOCK_REACH_ID, EarthArmorRule.REACH_PENALTY, AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.MOVEMENT_SPEED, SPEED_ID, EarthArmorRule.SPEED_FACTOR, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void end(ServerPlayer player) {
        remove(player, Attributes.ARMOR, ARMOR_ID);
        remove(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID);
        remove(player, ForgeMod.ENTITY_REACH.get(), ENTITY_REACH_ID);
        remove(player, ForgeMod.BLOCK_REACH.get(), BLOCK_REACH_ID);
        remove(player, Attributes.MOVEMENT_SPEED, SPEED_ID);
        INTEGRITY.remove(player.getUUID());
        List<Shell> shells = SHELLS.remove(player.getUUID());
        if (shells == null) return;
        for (int i = 0; i < shells.size(); i++) {
            Shell s = shells.get(i);
            double angle = i * (Math.PI * 2 / Math.max(1, shells.size()));
            Vec3 at = player.position().add(Math.cos(angle) * 0.9, 1.0, Math.sin(angle) * 0.9);
            EarthBlockConstruct plate = EarthBlockConstruct.create(player.serverLevel(), EarthEntities.EARTH_BLOCK.get(),
                    player, at, s.state(), "avatarbending:earth_armor", 100).fall();
            if (s.phantom()) plate.phantom();
        }
        EarthSoundCues.play(player.serverLevel(), player.position(), "earth_armor", "impact", 0.8f, 0.9f);
    }

    private static void modify(ServerPlayer p, Attribute attribute, UUID id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst == null) return;
        inst.removeModifier(id);
        inst.addTransientModifier(new AttributeModifier(id, "avatarbending earth armor", amount, op));
    }

    private static void remove(ServerPlayer p, Attribute attribute, UUID id) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst != null) inst.removeModifier(id);
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthTunnelingBehaviour.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Earth tunneling (earth spec #15 R): swim through the ground. Each tick the two cells ahead
 * along the look (feet and head height) are dug through the earth session — a permanent,
 * journalled tunnel (spec 2.1) — and the bender drifts forward with gravity held. Stops at the
 * per-cast cap, on sneak, or at anything that refuses to be dug (obsidian, metal, a veto).
 */
public final class EarthTunnelingBehaviour implements StatusBehaviour {
    public static final String ABILITY_ID = "avatarbending:earth_armor_earth_tunneling";
    static final int DEFAULT_CAP = 96;
    static final double DRIFT = 0.3;

    private static final Map<UUID, Integer> DUG = new HashMap<>();

    @Override
    public void start(ServerPlayer player, float magnitude) {
        DUG.put(player.getUUID(), 0);
        EarthGravity.hold(player);
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        if (player.isShiftKeyDown()) {
            EarthStatuses.clear(player, EarthStatus.EARTH_TUNNELING);
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Direction face = Direction.getNearest(look.x, look.y, look.z).getOpposite();
        BlockPos feet = BlockPos.containing(player.position().add(look.scale(0.9)).add(0, 0.1, 0));
        int cap = EarthConfig.capFor("earth_armor_earth_tunneling", DEFAULT_CAP);
        int dug = DUG.getOrDefault(player.getUUID(), 0);
        boolean blocked = false;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, ABILITY_ID, 2)) {
            for (BlockPos cell : new BlockPos[]{feet, feet.above()}) {
                BlockState state = level.getBlockState(cell);
                if (state.isAir() || state.getCollisionShape(level, cell).isEmpty()) continue;
                if (dug >= cap) { blocked = true; break; }
                EarthEditSession.Outcome o = s.remove(cell, face);
                if (o == EarthEditSession.Outcome.EDITED || o == EarthEditSession.Outcome.DEGRADED) {
                    if (o == EarthEditSession.Outcome.EDITED) EarthParticles.crumble(level, Vec3.atCenterOf(cell), state, 6);
                    dug++;
                    if (o == EarthEditSession.Outcome.DEGRADED) blocked = true;
                } else {
                    blocked = true;
                }
            }
        }
        DUG.put(player.getUUID(), dug);
        if (blocked) {
            EarthStatuses.clear(player, EarthStatus.EARTH_TUNNELING);
            return;
        }
        EarthGravity.hold(player);
        player.setDeltaMovement(look.scale(DRIFT));
        player.hurtMarked = true;
        if (player.tickCount % 10 == 0) {
            EarthSoundCues.play(level, player.position(), "earth_armor", "loop", 0.6f, 0.8f);
        }
    }

    @Override
    public void end(ServerPlayer player) {
        DUG.remove(player.getUUID());
        EarthGravity.release(player);
    }

    /** Blocks dug so far in the current cast (tests). */
    public static int dug(ServerPlayer player) {
        return DUG.getOrDefault(player.getUUID(), 0);
    }
}
```

`src/main/java/com/avatarbending/world/earth/MeteorFallBehaviour.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Meteor fall (earth spec #15 shift): the bender is driven down; on landing ({@link
 * EarthArmorEvents#onLivingFall}) they take no fall damage, everything within 4 blocks is struck,
 * and a 3x3 crater one block deep is dug under the landing (permanent, journalled, no drops).
 * The status magnitude carries the cast's neutral-jing release multiplier.
 */
public final class MeteorFallBehaviour implements StatusBehaviour {
    public static final String ABILITY_ID = "avatarbending:earth_armor_meteor_fall";
    static final double RADIUS = 4.0;

    @Override
    public void start(ServerPlayer player, float magnitude) {
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x * 0.3, -2.0, v.z * 0.3);
        player.hurtMarked = true;
    }

    public static void impact(ServerPlayer player, float fallDistance, float release) {
        ServerLevel level = player.serverLevel();
        float damage = EarthArmorRule.meteorDamage(fallDistance, release);
        for (LivingEntity e : Targeting.sphere(level, player.position(), RADIUS, player)) {
            e.hurt(EarthDamage.source(player), damage);
            Vec3 away = e.position().subtract(player.position()).multiply(1, 0, 1);
            Vec3 push = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(0.6);
            e.setDeltaMovement(e.getDeltaMovement().add(push.x, 0.5, push.z));
            e.hurtMarked = true;
        }
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, ABILITY_ID, 9)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = under.offset(dx, 0, dz);
                    if (s.canBend(p)) {
                        EarthParticles.crumble(level, Vec3.atCenterOf(p), level.getBlockState(p), 4);
                        s.remove(p, Direction.UP);
                    }
                }
            }
        }
        EarthSoundCues.hero(level, player.position(), "earthquake_thud", 1.2f, 1.0f);
    }
}
```

`src/main/java/com/avatarbending/world/earth/EarthArmorEvents.java`:

```java
package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthStatus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Earth armor's fire resistance and meteor fall's landing (earth spec #15). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthArmorEvents {
    private EarthArmorEvents() {}

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!EarthStatuses.has(player, EarthStatus.EARTH_ARMOR)) return;
        if (!event.getSource().is(DamageTypeTags.IS_FIRE)) return;
        event.setAmount(EarthArmorBehaviour.absorbFire(player, event.getAmount()));
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!EarthStatuses.has(player, EarthStatus.METEOR_FALL)) return;
        float release = EarthStatuses.magnitude(player, EarthStatus.METEOR_FALL);
        event.setDamageMultiplier(0f);
        EarthStatuses.clear(player, EarthStatus.METEOR_FALL);
        MeteorFallBehaviour.impact(player, event.getDistance(), release);
    }
}
```

In `EarthSetup.install()` add:

```java
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.EARTH_ARMOR, new EarthArmorBehaviour());
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.EARTH_TUNNELING, new EarthTunnelingBehaviour());
        EarthStatuses.register(com.avatarbending.core.earth.EarthStatus.METEOR_FALL, new MeteorFallBehaviour());
```

- [ ] **Step 4: The three Earth Armor abilities**

`src/main/java/com/avatarbending/ability/earth/EarthArmor.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthArmorBehaviour;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Earth spec ability 15, <b>Earth Armor</b> — canon <i>earth armor</i>: mould rock, pebbles or
 * crystal from the surrounding ground around the body. Heavy fire resistance, reduced reach and
 * attack speed (the canon trade). L again sheds it; the plates fall back as real blocks.
 * Aang in crystal armour (amethyst ground gives crystal plates).
 *
 * <p>Animation reference (P-3): armour assembles in a wide crane stance, arms swept up and then
 * crossed hard over the chest as the plates clap on; afterwards every clip in the set plays at
 * reduced range with shortened extension.
 */
public class EarthArmor extends EarthAbility {
    public EarthArmor() {
        super("earth_armor", "earth_armor", AbilityVariant.PRIMARY, MasteryTier.MASTER, 16f, 300);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (EarthStatuses.has(player, EarthStatus.EARTH_ARMOR)) {
            EarthStatuses.clear(player, EarthStatus.EARTH_ARMOR);
            return;
        }
        List<EarthArmorBehaviour.Shell> shells = new ArrayList<>();
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), EarthArmorRule.MAX_BLOCKS)) {
            for (BlockPos p : EarthTargets.bendableSurfaceAround(player, s, 3, EarthArmorRule.MAX_BLOCKS)) {
                EarthEditSession.Take t = s.take(p, Direction.UP);
                if (!t.construct()) continue;
                shells.add(new EarthArmorBehaviour.Shell(t.state(), t.phantom()));
                EarthParticles.crumble(level, Vec3.atCenterOf(p), t.state(), 6);
            }
        }
        if (shells.isEmpty()) {
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        EarthArmorBehaviour.store(player, shells);
        EarthStatuses.apply(player, EarthStatus.EARTH_ARMOR,
                EarthRules.scaledTicks(1200, EarthCastContext.release(player), 3600), shells.size());
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 0.8f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthArmorEarthTunneling.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;

/**
 * Earth Armor's R modifier — canon <i>earth tunneling</i>: swim through the ground, out of sight;
 * the tunnel stays dug (spec 2.1). Behaviour: {@code EarthTunnelingBehaviour}.
 *
 * <p>Animation reference (P-3): starts as a diving breaststroke into the floor.
 */
public class EarthArmorEarthTunneling extends EarthAbility {
    static final int TICKS = 200;

    public EarthArmorEarthTunneling() {
        super("earth_armor_earth_tunneling", "earth_armor", AbilityVariant.MODIFIER, MasteryTier.MASTER, 12f, 200);
    }

    @Override
    public void execute(AbilityContext ctx) {
        EarthStatuses.apply(ctx.player(), EarthStatus.EARTH_TUNNELING, TICKS, EarthCastContext.release(ctx.player()));
        EarthSoundCues.hero(ctx.player().serverLevel(), ctx.player().position(), "earth_grind_loop", 0.7f, 1.0f);
    }
}
```

`src/main/java/com/avatarbending/ability/earth/EarthArmorMeteorFall.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth Armor's shift variant — canon <i>meteor fall</i>: drop from height onto a target with
 * massive force. Needs at least {@link EarthArmorRule#METEOR_MIN_DROP} open blocks below.
 *
 * <p>Animation reference (P-3): lands in a full-depth horse stance, both fists driven into the
 * ground.
 */
public class EarthArmorMeteorFall extends EarthAbility {
    static final int TICKS = 200;

    public EarthArmorMeteorFall() {
        super("earth_armor_meteor_fall", "earth_armor", AbilityVariant.SHIFT, MasteryTier.MASTER, 18f, 200);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        for (int i = 1; i <= EarthArmorRule.METEOR_MIN_DROP; i++) {
            BlockPos below = feet.below(i);
            if (!player.level().getBlockState(below).getCollisionShape(player.level(), below).isEmpty()) {
                if (player.connection != null) {
                    player.displayClientMessage(Component.translatable("message.avatarbending.earth.meteor_too_low"), true);
                }
                return;
            }
        }
        EarthStatuses.apply(player, EarthStatus.METEOR_FALL, TICKS, EarthCastContext.release(player));
        EarthSoundCues.play(player.serverLevel(), player.position(), familyPath(), "windup", 0.9f, 0.6f);
    }
}
```

Append to `EarthAbilities.register`:

```java
        registry.register(new EarthArmor());
        registry.register(new EarthArmorEarthTunneling());
        registry.register(new EarthArmorMeteorFall());
```

Lang:

```json
  "ability.avatarbending.earth_armor": "Earth Armor",
  "ability.avatarbending.earth_armor_earth_tunneling": "Earth Armor: Earth Tunneling",
  "ability.avatarbending.earth_armor_meteor_fall": "Earth Armor: Meteor Fall",
  "message.avatarbending.earth.meteor_too_low": "Too close to the ground for a meteor fall"
```

Run: `... test --tests "*EarthArmorRuleTest*" --tests "*EarthArmorDefinitionTest*" --tests "*ClientBoundaryTest*" --console=plain` → PASS.

- [ ] **Step 5: Write the GameTests**

`src/main/java/com/avatarbending/gametest/earth/EarthArmorGameTests.java`:

```java
package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 3B Task 19: Earth Armor (#15). Status ticks are driven directly (test players are never ticked or moved). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthArmorGameTests {

    private EarthArmorGameTests() {}

    private static ServerPlayer armored(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "earth_armor");
        return caster;
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_armor")
    public static void earthArmorTakesTheGroundAndTradesReachForDefence(GameTestHelper h) {
        ServerPlayer caster = armored(h);
        double armor = caster.getAttributeValue(Attributes.ARMOR);
        double reach = caster.getAttributeValue(ForgeMod.ENTITY_REACH.get());
        double attackSpeed = caster.getAttributeValue(Attributes.ATTACK_SPEED);
        int stoneBefore = EarthTestSupport.count(h, Blocks.STONE, 4);

        EarthTestSupport.cast(caster, "earth_armor", 0f);

        h.assertTrue(EarthStatuses.has(caster, EarthStatus.EARTH_ARMOR), "the armor is on");
        h.assertTrue(stoneBefore - EarthTestSupport.count(h, Blocks.STONE, 4) == 4, "four plates of real stone came out of the floor");
        h.assertTrue(Math.abs(caster.getAttributeValue(Attributes.ARMOR) - (armor + 10)) < 1e-6, "heavy defence");
        h.assertTrue(Math.abs(caster.getAttributeValue(ForgeMod.ENTITY_REACH.get()) - (reach - 1)) < 1e-6, "reduced reach");
        h.assertTrue(caster.getAttributeValue(Attributes.ATTACK_SPEED) < attackSpeed * 0.75, "reduced attack speed");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_armor")
    public static void earthArmorAbsorbsMostFire(GameTestHelper h) {
        ServerPlayer caster = armored(h);
        LivingHurtEvent bare = new LivingHurtEvent(caster, h.getLevel().damageSources().inFire(), 8f);
        MinecraftForge.EVENT_BUS.post(bare);
        h.assertTrue(bare.getAmount() == 8f, "without armor fire hurts in full");

        EarthTestSupport.cast(caster, "earth_armor", 0f);
        LivingHurtEvent fire = new LivingHurtEvent(caster, h.getLevel().damageSources().inFire(), 8f);
        MinecraftForge.EVENT_BUS.post(fire);
        h.assertTrue(fire.getAmount() == 2f, "earth armor takes three quarters of fire, got " + fire.getAmount());
        LivingHurtEvent blade = new LivingHurtEvent(caster, h.getLevel().damageSources().generic(), 8f);
        MinecraftForge.EVENT_BUS.post(blade);
        h.assertTrue(blade.getAmount() == 8f, "the fire resistance is for fire only (armor points handle the rest)");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_armor")
    public static void earthArmorCracksUnderEnoughFire(GameTestHelper h) {
        ServerPlayer caster = armored(h);
        EarthTestSupport.cast(caster, "earth_armor", 0f);
        for (int i = 0; i < 5; i++) {
            MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(caster, h.getLevel().damageSources().lava(), 8f));
        }
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.EARTH_ARMOR), "24 integrity is spent after five 8-point fire hits");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_armor")
    public static void earthArmorShedsBackIntoRealBlocks(GameTestHelper h) {
        ServerPlayer caster = armored(h);
        double armor = caster.getAttributeValue(Attributes.ARMOR);
        EarthTestSupport.cast(caster, "earth_armor", 0f);
        EarthStatuses.clear(caster, EarthStatus.EARTH_ARMOR);

        h.assertTrue(Math.abs(caster.getAttributeValue(Attributes.ARMOR) - armor) < 1e-6, "shedding removes the bonus");
        long plates = EarthTestSupport.entities(h, EarthBlockConstruct.class).stream().filter(EarthBlockConstruct::resolves).count();
        h.assertTrue(plates == 4, "four plates fall away and will land as blocks, got " + plates);
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_armor", timeoutTicks = 60)
    public static void earthTunnelingDigsATunnelThatStays(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 8; y++) {
                for (int z = 3; z <= 12; z++) h.setBlock(x, y, z, Blocks.STONE);
            }
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "earth_armor");
        EarthTestSupport.cast(caster, "earth_armor_earth_tunneling", 0f);
        for (int i = 0; i < 4; i++) {
            EarthStatuses.tick(caster);
            caster.moveTo(caster.getX(), caster.getY(), caster.getZ() + 0.9);
        }
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.EARTH_TUNNELING), "still tunneling through stone");
        h.assertTrue(EarthTestSupport.at(h, 8, 5, 3).isAir() && EarthTestSupport.at(h, 8, 6, 3).isAir(),
                "the first cells ahead are dug at feet and head height");
        h.runAtTickTime(40, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 4).isAir() && EarthTestSupport.at(h, 8, 6, 4).isAir(),
                    "and the tunnel stays dug (permanent, spec 2.1)");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "digging drops nothing");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_armor")
    public static void earthTunnelingStopsAtObsidian(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 8; y++) h.setBlock(x, y, 3, Blocks.OBSIDIAN);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "earth_armor");
        EarthTestSupport.cast(caster, "earth_armor_earth_tunneling", 0f);
        EarthStatuses.tick(caster);
        h.assertTrue(EarthTestSupport.at(h, 8, 5, 3).is(Blocks.OBSIDIAN), "obsidian is never dug");
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.EARTH_TUNNELING), "and the tunneling stops there");
        h.assertFalse(caster.isNoGravity(), "gravity is given back");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_armor")
    public static void meteorFallNeedsHeight(GameTestHelper h) {
        ServerPlayer caster = armored(h);
        EarthTestSupport.cast(caster, "earth_armor_meteor_fall", 0f);
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.METEOR_FALL), "standing on the ground there is no meteor fall");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_armor")
    public static void meteorFallLandsSafelyStrikesAndCraters(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 11, 8.5, 0f, 90f);
        EarthTestSupport.earthbender(caster, MasteryTier.MASTER, "earth_armor");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 5, 8));

        EarthTestSupport.cast(caster, "earth_armor_meteor_fall", 0f);
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.METEOR_FALL), "high up, the meteor fall begins");
        h.assertTrue(caster.getDeltaMovement().y <= -1.9, "the bender is driven down");

        BlockPos landing = h.absolutePos(new BlockPos(8, 5, 8));
        caster.moveTo(landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5);
        LivingFallEvent fall = new LivingFallEvent(caster, 6f, 1f);
        MinecraftForge.EVENT_BUS.post(fall);

        h.assertTrue(fall.getDamageMultiplier() == 0f, "the bender takes no fall damage");
        h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the landing strikes whoever is near");
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).isAir() && EarthTestSupport.at(h, 7, 4, 7).isAir()
                && EarthTestSupport.at(h, 9, 4, 9).isAir(), "a 3x3 crater is punched into the ground");
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.METEOR_FALL), "the meteor fall is spent");
        h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "the crater drops nothing");
        h.succeed();
    }
}
```

- [ ] **Step 6: Run the GameTests**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain`
Expected: all required tests pass; +8.

Prove the guards can fail (break, red, restore, report):
- `earthArmorAbsorbsMostFire`: remove `@SubscribeEvent` from `onLivingHurt` → red.
- `earthArmorCracksUnderEnoughFire`: drop the `if (left <= 0f) ... clear` line → red.
- `earthArmorShedsBackIntoRealBlocks`: in `EarthArmorBehaviour.end` call `.phantom()` on every plate → red.
- `earthTunnelingStopsAtObsidian`: treat `REFUSED` like `EDITED` (do not set `blocked`) → red on the status assertion.
- `meteorFallLandsSafelyStrikesAndCraters`: remove `event.setDamageMultiplier(0f);` → red.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/earth/EarthArmorRule.java src/main/java/com/avatarbending/world/earth/EarthArmorBehaviour.java src/main/java/com/avatarbending/world/earth/EarthTunnelingBehaviour.java src/main/java/com/avatarbending/world/earth/MeteorFallBehaviour.java src/main/java/com/avatarbending/world/earth/EarthArmorEvents.java src/main/java/com/avatarbending/world/earth/EarthSetup.java src/main/java/com/avatarbending/ability/earth/EarthArmor.java src/main/java/com/avatarbending/ability/earth/EarthArmorEarthTunneling.java src/main/java/com/avatarbending/ability/earth/EarthArmorMeteorFall.java src/main/java/com/avatarbending/ability/earth/EarthAbilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/earth/EarthArmorGameTests.java src/test/java/com/avatarbending/core/earth/EarthArmorRuleTest.java src/test/java/com/avatarbending/ability/earth/EarthArmorDefinitionTest.java
git commit -m "feat(earth): add Earth Armor with earth tunneling and meteor fall

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 20: Roster, lang and sound-name guards, the passives audit, and final verification

Three cross-cutting guards and the whole-plan verification. The roster test pins the 37 ids, families, variants and tiers fixed in this plan's id table (P-2: no lava id). Plan 3D teaches `seismic_sense`, `earth_armor` and `metalbending` by id, so a renamed id would silently break the master gate. The lang test fails on any ability or earth message key that has no English string. The sound-name test fails on any cue name the abilities play that 3D never registered, because `EarthSoundCues` only logs those at runtime, and a logged error is how a feature ships inert.

**Ruling (how the sound guard reads the code):** it scans the Java sources under `ability/earth`, `world/earth` and `entity/earth` for `EarthSoundCues.play(..., <family>, "<cue>", ...)` and `EarthSoundCues.hero(..., "<name>", ...)` calls. A call whose family is `familyPath()` must use one of 3D's four standard cues (`windup`, `release`, `impact`, `loop`). Under 3D's names every family has all four, while the extra cues are family-specific. A call with a literal family must name an event in 3D's `EarthSoundNames.all()`, and a `hero` call must name one of the eight P-16 cues. A source scan is cruder than a runtime check, but it runs in plain JUnit with no server. Cost if wrong: an exotic call shape escapes the regex, so the test also asserts it found at least 40 calls (the plan has more than that).

**Files:**
- Create: `src/test/java/com/avatarbending/ability/earth/EarthRosterTest.java`
- Create: `src/test/java/com/avatarbending/ability/earth/EarthLangTest.java`
- Create: `src/test/java/com/avatarbending/ability/earth/EarthSoundCueNamesTest.java`

**Interfaces:**
- Consumes: every earlier task's ability ids; 3D's `core.earth.EarthSoundNames` (`all()`, `CUES`, `HERO`); the shared `en_us.json`.
- Produces: the three guard tests; the ledger's passives audit and final verification record.

- [ ] **Step 1: The roster test**

`src/test/java/com/avatarbending/ability/earth/EarthRosterTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 3B's id table, pinned: 37 registrations, 14 families, no lavabending (P-2). */
class EarthRosterTest {
    /** Package-private so EarthLangTest can read the table. */
    record Row(String id, String family, AbilityVariant variant, MasteryTier tier) {}

    private static Row r(String id, String family, AbilityVariant v, MasteryTier t) {
        return new Row("avatarbending:" + id, "avatarbending:" + family, v, t);
    }

    private static final AbilityVariant P = AbilityVariant.PRIMARY, M = AbilityVariant.MODIFIER, S = AbilityVariant.SHIFT;
    private static final MasteryTier N = MasteryTier.NOVICE, A = MasteryTier.ADEPT, X = MasteryTier.MASTER;

    static final List<Row> ROSTER = List.of(
            r("earth_fists", "earth_fists", P, N), r("earth_fists_earth_smash", "earth_fists", M, N),
            r("rock_column", "rock_column", P, N), r("rock_column_ground_shift", "rock_column", M, N),
            r("earth_wall", "earth_wall", P, N), r("earth_wall_rock_shield", "earth_wall", M, N),
            r("earth_wall_earth_shelter", "earth_wall", S, N),
            r("earth_gauntlet", "earth_gauntlet", P, N), r("earth_gauntlet_earth_etching", "earth_gauntlet", M, N),
            r("earth_gauntlet_earth_writing", "earth_gauntlet", S, N),
            r("earthquake_stomp", "earthquake_stomp", P, N), r("earthquake_stomp_earth_bomb", "earthquake_stomp", M, N),
            r("slab_shackles", "slab_shackles", P, A), r("slab_shackles_slab_shackles", "slab_shackles", M, A),
            r("mire", "mire", P, A), r("mire_thick_mud", "mire", M, A), r("mire_mudbending", "mire", S, A),
            r("earth_wave", "earth_wave", P, A), r("earth_wave_outward_surge", "earth_wave", M, A),
            r("earth_wave_earth_elevator", "earth_wave", S, A),
            r("rock_gloves", "rock_gloves", P, A), r("rock_gloves_rock_shoes", "rock_gloves", M, A),
            r("rock_gloves_magnetization", "rock_gloves", S, A),
            r("dust_cloud", "dust_cloud", P, A), r("dust_cloud_summon_the_storm", "dust_cloud", M, A),
            r("dust_cloud_dust_stepping", "dust_cloud", S, A),
            r("sand_spout", "sand_spout", P, A), r("sand_spout_compaction", "sand_spout", M, A),
            r("seismic_sense", "seismic_sense", P, X), r("seismic_sense_truth_seeing", "seismic_sense", M, X),
            r("seismic_sense_cavity_probe", "seismic_sense", S, X),
            r("metalbending", "metalbending", P, X), r("metalbending_creeping_metal", "metalbending", M, X),
            r("metalbending_metal_armor", "metalbending", S, X),
            r("earth_armor", "earth_armor", P, X), r("earth_armor_earth_tunneling", "earth_armor", M, X),
            r("earth_armor_meteor_fall", "earth_armor", S, X));

    @Test
    void theTableHasThirtySevenRowsAndFourteenFamilies() {
        assertEquals(37, ROSTER.size());
        Set<String> families = new HashSet<>();
        for (Row row : ROSTER) families.add(row.family());
        assertEquals(14, families.size());
    }

    @Test
    void everyIdIsRegisteredExactlyAsTheTableSays() {
        Abilities.bootstrap();
        for (Row row : ROSTER) {
            Ability a = Abilities.REGISTRY.get(row.id()).orElseThrow(() -> new AssertionError("not registered: " + row.id()));
            assertEquals(row.family(), a.family(), row.id() + " family");
            assertEquals(row.variant(), a.variant(), row.id() + " variant");
            assertEquals(row.tier(), a.requiredTier(), row.id() + " tier");
            assertEquals(Element.EARTH, a.element(), row.id() + " element");
        }
    }

    @Test
    void theMasterGateIdsArePlan3DsFixedIds() {
        Abilities.bootstrap();
        for (String id : List.of("avatarbending:seismic_sense", "avatarbending:earth_armor", "avatarbending:metalbending")) {
            assertTrue(Abilities.REGISTRY.get(id).isPresent(), id + " is taught by Plan 3D by this exact id");
        }
    }

    @Test
    void thereAreFourteenEarthFamiliesAndNoLavabending() {
        Abilities.bootstrap();
        Set<String> expected = new HashSet<>();
        for (Row row : ROSTER) expected.add(row.family());
        int roots = 0;
        for (Object root : Abilities.REGISTRY.familyRoots(Element.EARTH)) {
            String id = root instanceof Ability a ? a.id() : String.valueOf(root);
            assertFalse(id.contains("lava"), "lavabending is deferred (P-2): " + id);
            assertTrue(expected.contains(id), "unexpected earth family " + id);
            roots++;
        }
        assertEquals(14, roots);
        assertTrue(Abilities.REGISTRY.get("avatarbending:lavabending").isEmpty());
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew test --tests "*EarthRosterTest*" --console=plain` → PASS (4). Prove it can fail: change `MetalbendingMetalArmor`'s tier to `ADEPT` → red; restore.

- [ ] **Step 2: The lang test**

`src/test/java/com/avatarbending/ability/earth/EarthLangTest.java`:

```java
package com.avatarbending.ability.earth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Every earth ability and every earth message key used in code has an English string. */
class EarthLangTest {
    private static final Path LANG = Paths.get("src/main/resources/assets/avatarbending/lang/en_us.json");
    private static final List<Path> SOURCES = List.of(
            Paths.get("src/main/java/com/avatarbending/ability/earth"),
            Paths.get("src/main/java/com/avatarbending/world/earth"),
            Paths.get("src/main/java/com/avatarbending/entity/earth"));

    private static JsonObject lang() throws IOException {
        return JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyAbilityHasAName() throws IOException {
        JsonObject lang = lang();
        for (var row : EarthRosterTest.ROSTER) {
            String key = "ability." + row.id().replace(':', '.');
            assertTrue(lang.has(key), "missing lang key " + key);
        }
    }

    @Test
    void everyEarthMessageInCodeHasAString() throws IOException {
        JsonObject lang = lang();
        Pattern key = Pattern.compile("\"((?:message|death\\.attack)\\.avatarbending\\.[a-z0-9_.]+)\"");
        List<String> missing = new ArrayList<>();
        int found = 0;
        for (Path dir : SOURCES) {
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    Matcher m = key.matcher(Files.readString(f, StandardCharsets.UTF_8));
                    while (m.find()) {
                        found++;
                        if (!lang.has(m.group(1))) missing.add(m.group(1) + " (" + f.getFileName() + ")");
                    }
                }
            }
        }
        assertTrue(found >= 10, "the scan found only " + found + " keys; the regex is broken");
        assertTrue(missing.isEmpty(), "missing lang keys: " + missing);
    }
}
```

Run: `... test --tests "*EarthLangTest*" --console=plain` → PASS (2). Prove it can fail: delete the `"message.avatarbending.earth.no_metal"` line from `en_us.json` → red; restore.

- [ ] **Step 3: The sound-name test**

`src/test/java/com/avatarbending/ability/earth/EarthSoundCueNamesTest.java`:

```java
package com.avatarbending.ability.earth;

import com.avatarbending.core.earth.EarthSoundNames;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every sound cue Plan 3B plays is one Plan 3D registered (EarthSoundNames, pure). EarthSoundCues
 * only logs a missing name at runtime; this test makes it a build failure.
 */
class EarthSoundCueNamesTest {
    private static final List<Path> SOURCES = List.of(
            Paths.get("src/main/java/com/avatarbending/ability/earth"),
            Paths.get("src/main/java/com/avatarbending/world/earth"),
            Paths.get("src/main/java/com/avatarbending/entity/earth"));

    private static final Pattern PLAY = Pattern.compile(
            "EarthSoundCues\\.play\\([^;]*?,\\s*(familyPath\\(\\)|\"([a-z_]+)\")\\s*,\\s*\"([a-z_]+)\"", Pattern.DOTALL);
    private static final Pattern HERO = Pattern.compile("EarthSoundCues\\.hero\\([^;]*?,\\s*\"([a-z_]+)\"", Pattern.DOTALL);

    @Test
    void everyPlayedCueIsRegisteredBy3D() throws IOException {
        List<String> bad = new ArrayList<>();
        int calls = 0;
        for (Path dir : SOURCES) {
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    if (f.getFileName().toString().equals("EarthSoundCues.java")) continue;
                    String src = Files.readString(f, StandardCharsets.UTF_8);
                    Matcher m = PLAY.matcher(src);
                    while (m.find()) {
                        calls++;
                        String family = m.group(2);
                        String cue = m.group(3);
                        if (family == null) {
                            if (!EarthSoundNames.CUES.contains(cue)) bad.add(f.getFileName() + ": familyPath() + " + cue);
                        } else if (!EarthSoundNames.all().contains("earth." + family + "." + cue)) {
                            bad.add(f.getFileName() + ": earth." + family + "." + cue);
                        }
                    }
                    Matcher h = HERO.matcher(src);
                    while (h.find()) {
                        calls++;
                        if (!EarthSoundNames.HERO.contains(h.group(1))) bad.add(f.getFileName() + ": hero " + h.group(1));
                    }
                }
            }
        }
        assertTrue(calls >= 40, "the scan found only " + calls + " calls; the regex is broken");
        assertTrue(bad.isEmpty(), "cues 3D never registered: " + bad);
    }
}
```

Run: `... test --tests "*EarthSoundCueNamesTest*" --console=plain` → PASS. If it fails on a real name, fix the call site to 3D's name (or `EarthSoundCues.CUE_ALIASES`, Task 3), never 3D's list, and ledger it. Prove it can fail: change `"cable_zip"` in `MetalbendingMetalArmor` to `"cable_zipp"` → red; restore.

- [ ] **Step 4: The passives audit (ledger)**

Append this table to `.superpowers/sdd/phase-3/progress.md` under a `## 3B passives audit` heading, with each test's final status (PASS, or the reason it is not):

| Earth spec passive | Enforced by | Test(s) |
|---|---|---|
| Ground contact (full regen/range only on bendable ground) | `EarthChiSampler.regenMultiplier(ServerPlayer, BenderState)` in `BenderCapability.tickPlayer`; `EarthCastContext.range` | `earthChiSamplerUsesTheTrackedGround`; 3A `EarthChiConditionsTest` |
| Bare feet (chi/range bonus; full seismic sense needs it) | 3A `EarthChiConditions`, `SeismicFidelity` | `seismicSenseBootsShortenTheRange`; 3A tests |
| Neutral jing (release bonus; double cost while fleeing) | `EarthCastHook` (cost multiplier, `EarthCastContext.release`) | `earthHookFullJingBoostsTheRelease`, `earthHookFleeingDoublesTheCost`, `earthHookFiresTheCastBus` |
| Spring (flat chi and regen bonus) | regen: 3A `EarthChiConditions.regenMultiplier` via the regen line. The **+10 max chi** (`EarthChiSampler.maxChiBonus`) is not applied: see Deferred | 3A `EarthChiConditionsTest`, `SpringCalendarTest` |
| Metal enclosure (negated; metalbenders exempt except platinum) | `EarthCastHook.costMultiplier` → refuse | `earthHookMetalEnclosureRefuses`, `earthHookMetalbenderIsExempt`, `earthHookPlatinumNegatesEveryone` |
| Lack of need for precision (no accuracy penalty) | no penalty applied anywhere in earth code | 3A `accuracyMultiplier` test |
| Variety of bendable matter (broad tag; ores bend without dropping) | 3A tags; `EarthEditSession` never drops | `earthEditRespectsBendabilityTags`, `earthEditNeverDropsItems`, `earthFistsNeverTakesUnbendableGround` |
| Earth is cancelled by earth (another earthbender breaks your constructs and bindings) | Earth Smash (Task 4) | `earthFistsSmashShattersForeignRocksOnly`, `earthFistsSmashBreaksOutOfBindings` |
| Concentration (damage ends Earth Wave) | `EarthWaveEvents.onHurt` | `earthWaveAnyDamageEndsTheRide` |
| Sand fuzz (no entity detail; no heartbeat on sand) | 3A `SeismicFidelity.FUZZY`; `SeismicSense.readHeart` | `seismicSenseSandIsFuzzyAndHidesHearts` |
| Surveyors' chains (spec 6; Dai Li inhibit earthbending) | `EarthCastHook` + 3D `SurveyorsChains.inhibited` | `earthHookSurveyorsChainsRefuse` |

- [ ] **Step 5: Final verification of the whole plan**

```bash
cd C:/Users/alonl/avatar_wt/phase-3-earth
python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew build --console=plain
python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runGameTestServer --console=plain
```

Expected:
- BUILD SUCCESSFUL. Every unit test is green, including `ClientBoundaryTest`, `EarthRosterTest`, `EarthLangTest` and `EarthSoundCueNamesTest`.
- The GameTest server prints `All N required tests passed :)`, where N = the count before this plan + this plan's 107 GameTests (Tasks 2-16: 90, Task 18: 9, Task 19: 8).
- Grep the GameTest log for `avatarbending` together with `ERROR`, `Exception` or `is not registered` and account for every hit. An `Earth sound event ... is not registered` line is a failure: fix the name.

Then one `runClient` log check with no temporary hook. Start it with `python C:/Users/alonl/.avatar-tools/heavy.py P3 -- bash ./gradlew runClient --console=plain` in the background. Wait until `run/logs/latest.log` shows `Sound engine started`, then kill the java process (`taskkill //F //PID <pid>`). Run:

```bash
grep -n -i "avatarbending" run/logs/latest.log | grep -i -E "error|exception|missing|not registered" || echo "client clean"
```

Expected: `client clean`. Record the build line, the GameTest line, both grep results and the passives audit in the ledger.

- [ ] **Step 6: Commit**

```bash
git add src/test/java/com/avatarbending/ability/earth/EarthRosterTest.java src/test/java/com/avatarbending/ability/earth/EarthLangTest.java src/test/java/com/avatarbending/ability/earth/EarthSoundCueNamesTest.java
git commit -m "test(earth): pin the 37-id roster and guard lang keys and sound cue names

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Deviations

Every gameplay deviation from, or interpretation of, the earth spec made by this plan, labelled. Numbers are tuning. Task rulings carry the full reasoning.

1. **Hold = charge ≥ 0.35 (Task 4).** The spec's "hold L" is the PRIMARY id cast with charge ≥ 0.35. Held techniques are different techniques, not bigger taps.
2. **Two earth damage types (Task 3).** `earth_bending` is a blunt blow in no vanilla tag. `earth_bending_projectile` is in `#minecraft:is_projectile`.
3. **Release multiplier (Task 4).** The neutral-jing bonus reaches abilities through `EarthCastContext.release`, clamped to [1, 3]. Abilities scale damage, size, knockback and duration by it.
4. **Columns out of walls (Task 6).** A column grows out of the aimed block's hit face: up from floors, sideways from walls, down from ceilings.
5. **Wall and shelter conservation (Task 7).** Walls are raised columns. The shelter shell is real blocks taken from 2-4 blocks below its own footprint, so it leaves hidden voids.
6. **Rock shield recast hurls it (Task 7).** Recasting is the spec's "can be hurled for retaliation", so the cooldown is 10 ticks.
7. **Etching and glyphs (Task 8).** The first etch chisels a block into its polished form (the claim sigil). Etching again arms a trap glyph that cuffs anyone but its maker.
8. **Earth writing (Task 8).** The message is the offhand item's name, otherwise the bender's name, upper-cased, max 12 characters, raised in a 3×5 pebble font.
9. **Gauntlet protection (Task 8).** Resistance I for 3 s (both gauntlets: II), standing in for "some of earth armour's protection".
10. **Off balance (Task 9).** Grounded entities take a small blow, a jolt and Slowness III for 3 s. Airborne entities are unaffected.
11. **Fissure material (Task 9).** The trench stays and the displaced earth is "pushed into the walls". Nothing is placed and nothing drops.
12. **`slab_shackles_slab_shackles` id (Task 10).** The interfaces.md naming rule applied literally.
13. **Earth sinking digs a pit (Task 10).** One block, or two at charge ≥ 0.8, and the pit stays. "Rooted" means bound by any earth binding, slowed or downed.
14. **Quicksand and thick mud are new blocks (Task 11).** Vanilla has neither. Casting Mire while falling makes a soft landing under the bender.
15. **The ridden wave is a construct (Task 12).** It rolls over terrain and leaves the ground as it was. Stair folding turns stone-family stairs into bottom slabs, because Minecraft has no slope block.
16. **Server-side movement (Task 13).** Clinging, hanging, climbing, line skating and tunneling toggle the synced no-gravity flag and set velocity with `hurtMarked`. Sneaking lets go.
17. **Dust cloud blinding (Task 14).** It blinds everyone but the caster, Seismic Sense users and 3D's Si Wong sandbender headgear wearers. Summon the storm is a 2.5-block abrasion aura. Dust-stepping pillars are constructs that crumble after 2 s.
18. **Sand only (Task 15).** Sand Spout techniques need sand-tag ground and fizzle elsewhere (chi spent).
19. **What seismic sense feels (Task 16).** Grounded creatures (flying ones make no vibration), metal within 6 blocks and cavities 2-12 blocks down, rescanned every 10 ticks. "Lying?" is honestly a stress read: hurt in the last 2 s or sprinting.
20. **Seismic overlay and ducking (Task 17).** No-depth wire boxes with a 2 s pulse. Only sounds that *start* while the sense is on are ducked (to 0.25). Tickable sounds, the players, master and voice categories, and the sense's own cues are never ducked.
21. **Metal sources and shards (Task 18).** The ironshard cloud eats carried iron or shatters a metal block, and shards never become blocks.
22. **The cable grapple is an impulse (Task 18).** No rope entity and no line is drawn; nothing is consumed.
23. **Creeping metal does not warp blocks (Task 18).** The ripple is dust and sound along an unbroken metal path, ending in a strike and 2 s cuffs.
24. **Metal armor does not consume its ingots (Task 18).** Iron counts 1, meteorite 2, capped at 8 points. The armor ends when the metal is no longer carried.
25. **Earth armor numbers (Task 19).** +10 armor, ×0.7 attack speed, -1 entity and block reach, ×0.9 speed, fire ×0.25, integrity 6 per plate. Plates fall back as real blocks.
26. **Tunneling (Task 19).** Permanent, capped at 96 blocks per cast, stopped by anything unbendable. "Out of sight" means inside the earth, with no invisibility effect.
27. **Meteor fall (Task 19).** It needs 3 open blocks below. On landing: no fall damage, a strike within 4 blocks of up to 20 (× release), and a 3×3 crater one block deep.
28. **Lavabending is absent (P-2).** The roster ships 14 families.
29. **No body animation (P-3).** Each ability's javadoc quotes its spec animation reference for the 1C follow-up.

## Deferred

| What | Why | Owner |
|---|---|---|
| Lavabending (#14) and its config flag `lavabending.writesRealLava` | P-2 | Phase 5 |
| Hung Gar / Praying Mantis animation clips per ability; Blind Bandit set keyed off `EarthPersistentFlags.blindBandit` | P-3: needs Plan 1C's clip format | follow-up after 1C |
| *Liquid metal whip* and *metal arm hook* (canon techniques named under spec #13 with no input in the spec's Inputs column) | no input slot; the spec does not ask for them | a later spec revision |
| A visible cable line for the grapple and line skating | needs a rope renderer; the mechanics work without it | follow-up |
| Spring's **+10 max chi** (`EarthChiSampler.maxChiBonus`, 3A's Deferred row) | 1D's `ChiPool` exposes no max-chi modifier this plan has verified; regen and the other spring bonuses do apply. Ruling: deferred, not guessed — cost if wrong: spring is a little weaker than the spec says until wired | merge follow-up (one line where 1D sets max chi) |
| Ducking sounds that were already playing when seismic sense turned on | needs reflection into `SoundEngine` channels | not planned |
| Visual check of the seismic overlay and the earth constructs in a real world | no GUI (rules); `runClient` never enters a world unattended | the user, at the phase demo |
| Real-world unload/restart paths of the `reverting` journal | not testable headlessly (3A's declared gap) | declared |
| NPC uses of earth (Dai Li with rock gloves, EK soldiers) | P-4 | Phase 5 |

## Cross-plan requests

1. **From Plan 3D, taken in this commit:** 3B now uses 3D's real names:
   - `EarthEntities.ENTITIES` (was `ENTITY_TYPES`)
   - `world.earth.EarthArmorEffects.immuneToDustBlind(Player)` (was `item.earth`, `LivingEntity`)
   - `world.earth.SurveyorsChains.inhibited/bind` (was `item.earth`, `inhibit(LivingEntity, int)`)
   - `EarthItems.SI_WONG_SANDBENDER_HELMET` (was `SI_WONG_HEADWRAP`)

   Task 1's merge-reconciliation greps still run and catch any later drift.
2. **Sound layering (CONTROLLER_RULES):** `EarthSoundCues.emit` (Task 3) now plays every known earth name through 3D's `EarthSounds.play`, so each cue's Tier 2 vanilla layers fire too. `sounds.json` lists are never relied on to layer. Task 17 switches the per-scan seismic cue to 3D's `earth.seismic_sense.ping`. Task 18 uses 3D's `earth.metalbending.cable_zip` / `cable_crack`.
3. **From Plan 3A, taken in this commit:**
   - (1) `EarthGround`'s 9th component `palmContact`, with the 8-argument constructor kept (row A3).
   - (3) `EarthChiSampler` is 3A's class. Task 5 adds one overload `regenMultiplier(ServerPlayer, BenderState)` instead of creating a second class.
   - (4) `JingMeter.fullTicks/isStill/isFleeing` are noted (row A6). This plan reads only the original members.
   - (5) `beginOperation` sets its own `reverting` expiry; the overload with an expiry exists; `undo` returns blocks restored (row A7).
   - (8) The cast-hook order is negation → cost multiplier → release multiplier → `EarthCastBus.fire`. Task 5's `EarthCastHook` already implements exactly this order: `costMultiplier` refuses before any spend, `beforeExecute` consumes the release, `afterExecute` fires the bus.
   - `EarthWorldEdit.mode()` now reads 3A's `EarthConfig.worldEdits()` accessor, which is safe before the config loads.
4. **To Plan 3C (confirmation):** every ability that strikes a block calls `EarthPulses.deliver` before the bendability check, with `RAISE` for Rock Column and `WAVE` for Earth Wave (Tasks 6, 7, 12; 3C request 1). The 14 `ability.avatarbending.<family>` lang keys, plus the 23 variant keys, ship here (3C request 4) and are guarded by `EarthLangTest`.
5. **To Plan 3D:** the three master-gate family ids (`seismic_sense`, `earth_armor`, `metalbending`) are pinned by `EarthRosterTest`. 3D's coin lesson and badgermole trial teach them by id.
6. **To the merger (shared-file touches, all append-style):**
   - `server/AbilityCaster.java` (CastHook seam, Task 5)
   - `core/BenderCapability.java` (regen line, Task 5)
   - `network/Net.java` (one packet, Task 16)
   - `ability/Abilities.java` (one line, Task 4)
   - `en_us.json` (appends)
   - 3D's `EarthEntities.java` (`EARTH_BLOCK`, `EARTH_WAVE`, `DUST_STEP`, `DUST_CLOUD`, `SAND_SPOUT`, `EARTH_SHARD`)
   - 3C's `EarthBlocks.java` (`QUICKSAND`, `THICK_MUD`, `EARTH_GLYPH`)
   - 3A's `bendable.json` and `EarthChiSampler.java`

## API verification

Re-checked on 2026-10-02 against `javap` on `forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (minecraft_user_repo), the Forge 47.4.23 sources jar, the class lists of fmlcore/fmlloader/javafmllanguage 47.4.23, mergetool-api (`Dist`) and the netty jars, and vanilla data in `client-extra.jar`. Every one of the 125 distinct `net.minecraft.*` / `net.minecraftforge.*` / `com.mojang.*` / `io.netty.*` classes imported by this plan's code resolves to a real class. Symbols from Plans 1D, 3A, 3C and 3D are verified against the merged tree by Task 1 (Engine assumptions), not here.

| API / fact | Where verified | Verdict |
|---|---|---|
| `BlockSnapshot.create(ResourceKey, LevelAccessor, BlockPos)`, `restore(boolean, boolean)`; `ForgeEventFactory.onBlockPlace(Entity, BlockSnapshot, Direction)`; `BlockEvent.BreakEvent(Level, BlockPos, BlockState, Player)` | javap; 1D R-FWE (read at `5baaf4c`) | ✅ |
| `Level.setBlock(BlockPos, BlockState, int)`, `mayInteract(Player, BlockPos)`, `isInWorldBounds`; `Block.UPDATE_ALL` | javap | ✅ |
| `BlockStateBase.is(TagKey<Block>)`, `getCollisionShape(BlockGetter, BlockPos)`, `canBeReplaced()`; `VoxelShape.isEmpty()`; `BlockTags.RAILS` | javap | ✅ |
| `EntityType.Builder.of/sized/clientTrackingRange/updateInterval/build`; `MobCategory.MISC` | javap | ✅ |
| `SynchedEntityData.defineId`, `EntityDataSerializers.BLOCK_STATE/BYTE` (construct state sync) | javap | ✅ (planner, Task 3) |
| `Entity.setDeltaMovement/getDeltaMovement`, `hurtMarked`, `setNoGravity`, `resetFallDistance`, `isShiftKeyDown`, `getLookAngle`, `getEyePosition()`, `getXRot/getYRot`, `moveTo(double,double,double)` | javap | ✅ |
| `LivingEntity.hurt(DamageSource, float)`, `getHealth/getMaxHealth`, `isHolding(Item)`, `setItemInHand`, `getAttribute`, `getAttributeValue`, `onClimbable` | javap | ✅ |
| `Attributes.ARMOR/ATTACK_SPEED/KNOCKBACK_RESISTANCE/MOVEMENT_SPEED`; `ForgeMod.ENTITY_REACH/BLOCK_REACH`; `AttributeInstance.addTransientModifier/removeModifier(UUID)/getModifier(UUID)`; `AttributeModifier(UUID, String, double, Operation)`; `Operation.ADDITION/MULTIPLY_TOTAL` | javap | ✅ |
| `Player.getInventory()`; `Container.countItem(Item)`; `Inventory.getContainerSize/getItem/add`; `ItemStack.is(Item)/shrink/getCount`; `Items.IRON_NUGGET/IRON_INGOT`; `Blocks.IRON_BLOCK/NETHERITE_BLOCK/CHAIN/IRON_BARS/OBSIDIAN/RAIL` | javap | ✅ |
| `DamageSource.is(TagKey<DamageType>)`; `DamageTypeTags.IS_FIRE/IS_PROJECTILE`; `DamageSources.inFire/onFire/lava/generic` | javap | ✅ |
| Vanilla `#minecraft:is_fire` contains `in_fire`, `on_fire`, `lava`, `hot_floor`, `fireball`, `unattributed_fireball` | `client-extra.jar` `data/minecraft/tags/damage_type/is_fire.json` | ✅ |
| `LivingHurtEvent(LivingEntity, DamageSource, float)` + `getAmount/setAmount/getSource`; `LivingFallEvent(LivingEntity, float, float)` + `getDistance/setDamageMultiplier/getDamageMultiplier` | javap | ✅ (both constructible in GameTests) |
| `RenderLevelStageEvent.getStage/getPoseStack/getCamera/getPartialTick`; `Stage.AFTER_TRANSLUCENT_BLOCKS` | javap | ✅ |
| `RenderType.create(String, VertexFormat, Mode, int, boolean, boolean, CompositeState)` is public; `CompositeState.builder()` and `setShaderState/setLineState/setTransparencyState/setDepthTestState/setWriteMaskState/createCompositeState(boolean)` | javap | ✅ |
| Public constructors `RenderStateShard.ShaderStateShard(Supplier<ShaderInstance>)`, `LineStateShard(OptionalDouble)`, `TransparencyStateShard(String, Runnable, Runnable)`, `DepthTestStateShard(String, int)`, `WriteMaskStateShard(boolean, boolean)`. The prebuilt shards (`TRANSLUCENT_TRANSPARENCY`, …) are `protected`, which is why Task 17 builds its own | javap | ✅ |
| `GameRenderer.getRendertypeLinesShader()`; `DefaultVertexFormat.POSITION_COLOR_NORMAL`; `VertexFormat.Mode.LINES`; `LevelRenderer.renderLineBox(PoseStack, VertexConsumer, double×6, float×4)` | javap | ✅ |
| `Minecraft.renderBuffers().bufferSource()`; `MultiBufferSource.BufferSource.getBuffer/endBatch(RenderType)`; `Camera.getPosition()`; `PoseStack.pushPose/popPose/translate(double,double,double)`; `RenderSystem.enableBlend/disableBlend/defaultBlendFunc` | javap | ✅ |
| `PlaySoundEvent.getSound/setSound`; `SoundInstance` abstract members + defaults `canStartSilent/canPlaySound/getStream(SoundBufferLibrary, Sound, boolean)`; `TickableSoundInstance`; `SoundSource.getName()` and the `PLAYERS/MASTER/VOICE` constants | javap | ✅ (every abstract member is delegated in `DuckedSoundInstance`) |
| `ClientPlayerNetworkEvent.LoggingOut`; `TickEvent.ClientTickEvent` | javap | ✅ |
| `Vec3i.distManhattan(Vec3i)`, `distSqr(Vec3i)`; `BlockPos.below(int)`; `Direction.getNearest(double,double,double)`; `Inventory.clearContent()`; `ServerPlayer.serverLevel()`; `GameTestHelper.spawnWithNoFreeWill/absolutePos/getLevel` | javap | ✅ |
| `com.google.gson.JsonParser.parseString(String)` (EarthLangTest) | javap gson 2.10.1 (Minecraft's bundled gson) | ✅ |
| `FriendlyByteBuf` var-int/float/byte I/O; `DecoderException` (netty codec); 6-argument `SimpleChannel.registerMessage(..., Optional<NetworkDirection>)` | javap; netty jar; CONTROLLER_RULES | ✅ |
| `@GameTestHolder`, `@PrefixGameTestTemplate(false)`; template `earth/gametest_arena` → `data/avatarbending/structures/earth/gametest_arena.nbt` (PLURAL `structures/`) | Forge 47.4.23 `GameTestRegistry` patch and `ForgeGameTestHooks.getTemplateNamespace` (row D13); CONTROLLER_RULES folder rule | ✅ |

## Self-Review

**1. Spec coverage (earth spec section 3, abilities 1-13 and 15; passives; section 2; section 8).**
- Earth Fists (Task 4), Rock Column (6), Earth Wall (7), Earth Gauntlet (8), Earthquake Stomp (9), Slab Shackles (10), Mire (11), Earth Wave (12), Rock Gloves (13), Dust Cloud (14), Sand Spout (15).
- Seismic Sense: server side in Task 16, overlay and ducking in Task 17.
- Metalbending (18) and Earth Armor (19).
- Every spec Inputs entry has a technique and a GameTest. The two canon-only metal techniques with no input are Deferred.
- The world-edit rules (spec 2.1-2.4: one writer, journal, caps, degrade-to-construct, veto via Forge events, no drops, no block entities, netherite never) are in Task 2 and are exercised by every ability.
- The passives audit is in Task 20.
- Sound (spec 8): every cue is played by name through 3D's layering helper, the names are guarded by `EarthSoundCueNamesTest`, and seismic ducking is in Task 17.

**2. Rules re-check (2026-10-02).**
- The GameTest template lives under `data/avatarbending/structures/earth/` (PLURAL). This plan writes no loot tables.
- Sound layering goes through 3D's `EarthSounds.play` in code. No `sounds.json` list is used as a layer, and this plan writes no sound files (P-16 hero cues are 3D's).
- Packets use the 6-argument registration with a bounded decoder (Task 16).
- Seed positions from hit faces (Global Constraints).
- `ClientBoundaryTest` stays green: the new pure classes `SeismicDucking`, `SeismicOverlayStyle`, `MetalRipple`, `MetalArmorRule`, `ShardFan` and `EarthArmorRule` import nothing from Minecraft.

**3. Placeholder scan.** Every step has complete code or an exact command. No TBD/TODO.

**4. Type consistency.**
- `EarthStatus` (Task 13) already lists `METAL_ARMOR`, `LINE_SKATING`, `EARTH_ARMOR`, `EARTH_TUNNELING` and `METEOR_FALL`, which Tasks 18-19 register behaviours for.
- `EarthBlockConstruct` fluent calls (`create/damage/rise/hurl/phantom/fall`) match Task 3's signatures.
- `EarthEntities.EARTH_SHARD` uses the same `ENTITIES` register as every other 3B type.
- `EarthRosterTest.ROSTER` is reused by `EarthLangTest`.
- `SeismicMarker` kinds index `SeismicOverlayStyle.RGB` in order (0-5).

**5. GameTest count.** Tasks 2-16: 90 `@GameTest` methods. Task 18: 9. Task 19: 8. Total 107. Task 17 has none (client code), and its JUnit tests stand in.

**6. Known risks for implementers.**
- (a) Test players are not ticked or moved by velocity. Status tests drive `EarthStatuses.tick` directly, and the tunneling test moves the player by hand.
- (b) If `AbilityRegistry.familyRoots` returns ids rather than abilities, `EarthRosterTest` already handles both.
- (c) If the `runClient` log check cannot reach `Sound engine started` within the memory lock's patience, report it and rely on the build; do not loop.
- (d) If the merged `Ability` interface has no `element()`, read it from `EarthAbility` in `EarthRosterTest` (every row is an `EarthAbility`). Ledger the difference.
