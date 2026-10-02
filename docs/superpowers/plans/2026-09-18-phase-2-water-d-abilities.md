# Phase 2 (Water) — Plan D: the sixteen waterbending abilities

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** All sixteen waterbending ability families (47 ability ids) from the water spec's section 2
tables, running server-authoritatively on Plan 1D's shared engine: a custom `water_bending` damage
type, real and vetoable world edits (master spec 5.4, water row), placed ice that melts back on a
restart-safe timer (D2), water constructs whose phase changes on R (D1, the signature verb), a blue
water particle through the generic VFX emitter, the water chi sampler wired into the per-tick regen,
and every canon gate in the cast path (lunar eclipse, arm binding, source proximity, bloodbending
full moon + config, full-moon cost, push-pull window) — plus the Spirit Oasis rite's counter finish.

**Architecture:** Each ability family is ONE public class in `ability/water/` extending a small
`WaterAbility` base; its L / R / shift variants are three registered *instances* of that class
(distinct ids, `family()` = root, `variant()` = PRIMARY / MODIFIER / SHIFT per Plan 1D ruling
R-INPUT). Every 1D engine call goes through a thin, water-named adapter so that the reconciliation
in Task 1 only ever edits one file per engine seam: `WaterDamage` (damage type, after 1D's committed
`FireDamage`), `WaterWorldEdit` (on 1D's corrected place/break routine in `FireWorldEdit`),
`WaterVfx` (1D's generic `VfxSpec`), `WaterConstruct` (1D's `BendingConstruct`), `WaterCastGate`
(a per-element hook this plan adds to 1D's `AbilityCaster.tryCast`). Pure rules (cast gates, spout
height, shield compression, melt queue, bloodbending resistance) live under `core/water/` with no
Minecraft imports and are JUnit-tested; gameplay is proven by GameTests that cast through
`AbilityCaster.tryCast`, exactly the path `CUseAbilityPacket` uses.

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5, GameTest.

**Spec:**
- `docs/superpowers/specs/2026-09-17-water-tribes-design.md` (content authority — section 2 tables, 2.1 passives, 2.3 bloodbending, 2.4 deviations D1-D7, section 7 sound)
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master — 5.2 primitives, 5.3 inputs, **5.4 world edits (water row)**, **10.1 sound**, **11 verification** are binding)
- `.superpowers/sdd/phase-2/architecture.md` (cross-plan contract: ids, tiers, Plan A/B/C names, "D — abilities" ownership row) and `.superpowers/sdd/phase-2/progress.md` (rulings P-1..P-12)
- Plan 1D (read-only, engine): `C:\Users\alonl\avatar_wt\phase-1d\docs\superpowers\plans\2026-09-17-phase-1d-fire-abilities.md` (Task 1, Task 2, Amendments 1-4 and A-I) and its ledger rulings R-A, R-B, R-C, R-D, R-FWE, R-I, R-HIT, R-FD, R-CAST, R-INPUT, R-MERGE, R-VFX, R-MS, R-FOUNDATION

**Execution precondition:** Plans A, B and C of Phase 2 are merged on `phase-2-water`, and Plan 1D's
FOUNDATION MILESTONE (F1-F5 + 1D plan Task 1, ruling R-FOUNDATION) is recorded complete+reviewed in
`C:\Users\alonl\avatar_wt\phase-1d\.superpowers\sdd\phase-1d\progress.md`. Task 1 merges it.

---

## Global Constraints

Copied from `C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md` where relevant. Binding on every task.

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. Never change versions. mod_id `avatarbending`, package `com.avatarbending`.
- Worktree `C:\Users\alonl\avatar_wt\phase-2-water`, branch `phase-2-water`. Work only there, absolute paths. Read-only everywhere else (including `C:\Users\alonl\avatar_wt\phase-1d`).
- **Memory lock — never skip.** EVERY Gradle command is written and run as
  `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew <args> --console=plain`
  from the worktree root (`cd /c/Users/alonl/avatar_wt/phase-2-water && ...`). Waiting for the lock is normal; never kill or bypass it. Run heavy commands in the background or with a 600000 ms timeout and redirect output to a log under `.superpowers/sdd/phase-2/`.
- **No GUI, ever.** In-game verification = headless GameTests (`runGameTestServer`) plus `runClient` / `runServer` **log inspection** only. Never request desktop control.
- **Purity.** Classes under `core/`, `primitive/`, `ability/` (except ability implementations under `ability/water/`) that hold logic import no `net.minecraft.*` / `net.minecraftforge.*`. Minecraft-aware helpers in those trees (`WaterDamage`, `IceMeltData`, `IceMeltTicker` in `core/water/`; everything in `ability/water/`) keep their math in a pure sibling with JUnit tests. `ClientBoundaryTest` must always pass: nothing in `ability/`, `core/`, `primitive/` references `com/avatarbending/client` or `net/minecraft/client`.
- **Server authority.** Clients send intent only. Cost, cooldown, tier, range, line of sight, sources and every gate are checked on the server in `AbilityCaster.tryCast` (+ this plan's `CastGates` hook). No damage, chi spend or world edit on the client.
- **Packets:** this plan adds none. Any packet ever added uses the 6-argument `registerMessage` with an explicit `NetworkDirection` and a bounded decoder.
- **World edits (master spec 5.4, CONTROLLER_RULES 6-7):** snapshot → set block → post Forge place event with the bending player as actor → `snapshot.restore(true, false)` on veto; breaks post `BlockEvent.BreakEvent` before removal; the **real hit face**; a per-cast `BlockEditBudget` capped by `WaterConfig.MAX_WATER_EDITS_PER_CAST`; never touch a block with a block entity; never drop items. Block seeds from a ray use `hit.getBlockPos().relative(hit.getDirection())`, never `BlockPos.containing(hitLocation)`.
- **No invented content.** Every ability maps to a technique in the water spec section 2 tables; canon names in class Javadoc and `en_us.json`. Deviations are labelled D1-D12 (spec 2.4 + architecture contract). Each ability's Javadoc records its spec animation reference; **no animation is wired** (ruling P-2).
- **Sound (master 10.1):** play only the `WaterSounds` events Plan B registered (`avatarbending:water.<name>`), through `WaterSoundCues` (id lookup, vanilla fallback, error-logged once). This plan generates no audio.
- **Resource ids in JSON are namespaced** (`avatarbending:...`); particle texture ids omit the `particle/` folder. Reflection on Minecraft members only with SRG names (this plan uses none).
- **Merge safety.** Water registrations live in Water* classes (`WaterEntities`, `WaterParticles`, `WaterAbilities`); shared files get one-line, append-style hooks only (`Abilities.bootstrap`, `BenderCapability.tickPlayer`, `AbilityCaster.tryCast`, `ClientVfxHandler`, `VfxRamp`, `en_us.json`). Every edit to a 1D-owned engine file is the smallest possible and is ledgered in `.superpowers/sdd/phase-2/progress.md` so the six-plan merge can find it.
- **Tests that can fail.** Every test guarding key behaviour has a "temporarily break X, see RED, restore" step; the implementer reports the red line.
- Never commit `build/`, `.gradle/`, `run/`, `run-data/`, `.superpowers/`. `git add` explicit paths only. Commit trailer `Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>`; on identity errors use `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`. Do not touch the mixin refmap run-config properties, the playerAnimator patch/JarJar machinery, `CREDITS.txt`, or the SHA-256 pin in `build.gradle`.

### Command shorthands used in every task

- **UNIT** = `cd /c/Users/alonl/avatar_wt/phase-2-water && python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew test --console=plain > .superpowers/sdd/phase-2/d-unit.log 2>&1; tail -40 .superpowers/sdd/phase-2/d-unit.log`
- **UNIT(<pattern>)** = same, with `test --tests '<pattern>'`
- **GAMETEST** = `cd /c/Users/alonl/avatar_wt/phase-2-water && python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain > .superpowers/sdd/phase-2/d-gametest.log 2>&1; grep -E "passed|failed|required tests|Exception" .superpowers/sdd/phase-2/d-gametest.log | tail -40`
- **BUILD** = `cd /c/Users/alonl/avatar_wt/phase-2-water && python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew build --console=plain > .superpowers/sdd/phase-2/d-build.log 2>&1; tail -30 .superpowers/sdd/phase-2/d-build.log`

GameTests in this plan run in **named batches** (`@GameTest(batch = ...)`) because lunar time,
weather and the bloodbending config are level-global: batches run one after another, so the
tests of one batch can set the same time/weather without racing another batch (ruling R-D6).

---

## File Structure

Paths relative to `src/main/java/com/avatarbending/` unless they start with `src/` or `build_scripts/`.

| File | Responsibility | Task |
|---|---|---|
| `core/water/WaterAbilityIds.java` | pure: the 16-family / 47-id roster table, tiers, offensive set | 2 |
| `core/water/WaterCastRules.java` | pure: every water cast gate as one decision function | 2 |
| `core/water/WaterDamage.java` | MC-aware: `avatarbending:water_bending` damage source factory | 3 |
| `src/main/resources/data/avatarbending/damage_type/water_bending.json` | the damage type (no vanilla tags) | 3 |
| `ability/water/WaterSoundCues.java` | plays Plan B's `water.*` events by id, vanilla fallback | 3 |
| `core/water/MeltQueue.java` | pure: due-time queue of placed ice | 4 |
| `core/water/IceMeltData.java` | `SavedData` holding the queue (survives restart) | 4 |
| `core/water/IceMeltTicker.java` | Forge bus: melts due ice back to what it replaced | 4 |
| `ability/water/WaterWorldEdit.java` | master 5.4 water row on 1D's place/break routine | 4 |
| `primitive/water/WaterRamps.java` | pure colour ramps: water, ice, vapor, healing, blood | 5 |
| `primitive/VfxRamp.java` (1D) | append WATER, ICE, VAPOR, HEALING, BLOOD | 5 |
| `vfx/water/WaterDropOptions.java` | common-side particle options (ramp + scale + life) | 5 |
| `registry/WaterParticles.java` | `water_drop` particle type | 5 |
| `client/water/WaterDropParticle.java`, `client/water/WaterParticleClientSetup.java` | translucent greyscale droplet tinted by the ramp | 5 |
| `client/vfx/RampSpriteFactories.java` + one-line hook in 1D's `ClientVfxHandler` | lets the generic interpreter spawn `avatarbending:water_drop` with the honoured ramp | 5 |
| `ability/water/WaterVfx.java` | the only builder of 1D `VfxSpec`s for water | 5 |
| `build_scripts/water/gen_water_sprites.py` → `textures/particle/water_drop_sheet.png` | greyscale soft droplet/mist sheet | 5 |
| `server/CastGates.java` + hook in 1D's `server/AbilityCaster.java` | per-element cast gate: deny, cost multiplier, commit, rite allowance | 6 |
| `ability/water/ArmBinding.java` | arm-bound state (ice prison encase, bloodbending hold) | 6 |
| `ability/water/WaterSources.java` | find/draw real sources, count water, water skin, held liquids | 6 |
| `ability/water/WaterCast.java` | per-cast power: lunar scale, emotion, push-pull, D1 freeze | 6 |
| `ability/water/WaterCastGate.java` | water's `CastGates.Gate` (feeds `WaterCastRules`) | 6 |
| `ability/water/WaterAbility.java`, `ability/water/WaterAbilities.java` | family base class; registration (one line in `Abilities.bootstrap`) | 6 |
| `core/BenderCapability.java` (shared) | `WaterChiSampler` branch next to 1D's fire branch | 6 |
| `entity/water/WaterConstruct.java` | base on 1D `BendingConstruct`: synced phase + size, owner binding, D1 set time, eclipse collapse, held-water tracking, sustained VFX | 7 |
| `entity/water/WaterMassConstruct.java`, `entity/water/WaterConstructs.java` | the held mass; owner lookups | 7 |
| `client/water/WaterConstructRenderer.java`, `client/water/WaterConstructRenderers.java` | ICE phase renders the ice block model; liquid/vapor are particles | 7 |
| `entity/water/WaterProjectileConstruct.java` | bullet, blast, ice slug, snowball, dart, spear, disc | 8 |
| `entity/water/WaterWardConstruct.java`, `core/water/ShieldMath.java` | shield disc, sphere, rings (+razor, pinwheel); compression rule | 9 |
| `entity/water/VaporCloudConstruct.java`, `ability/water/WaterDefenseHandler.java`, `core/water/ConeMath.java` | freezing mist, steam screen; ice gauntlet parry; pure cone test | 10 |
| `entity/water/WaterCloakConstruct.java` | cloak, octopus form, ice-spear tips | 11 |
| `entity/water/IceSledConstruct.java` | sled ride, mist-stepping | 12 |
| `entity/water/WaterSpoutConstruct.java`, `core/water/SpoutMath.java`, `entity/water/SuspendedRainConstruct.java` | spout, maelstrom, suspending rain | 13 |
| `entity/water/HuuVineGolem.java`, `entity/water/WaterEntityAttributes.java`, `client/water/HuuVineRenderer.java`, `build_scripts/water/gen_huu_vine_texture.py` | Huu's vine construct (P-8) | 15 |
| `entity/water/BloodHoldConstruct.java`, `core/water/BloodbendingRules.java` | hold / marionette; master-tier resistance | 16 |
| `ability/water/*.java` (16 family classes) | the abilities | 8-16 |
| `gametest/water/WaterGameTestSupport.java` + `gametest/water/*GameTests.java` | headless verification through `AbilityCaster.tryCast` | 3-17 |

---

## Engine names this plan relies on (reconciled in Task 1)

**Plan 1D engine** — cited per call. "Committed" = in 1D commit `ea4e88c` at planning time; every
other row is from 1D's plan text, amendments and ledger rulings and is **not yet in 1D's committed
code** (also listed in the Return summary). Task 1 Step 6 greps each row in the merged tree.

| # | Name this plan calls | 1D source | Status at planning |
|---|---|---|---|
| E1 | `core.fire.FireDamage.source(ServerLevel, @Nullable Entity direct, @Nullable Entity causing)` + `data/avatarbending/damage_type/*.json` pattern | F1, Amendment 1, R-B | **committed** (`ea4e88c`) |
| E2 | `server.AbilityCaster.tryCast(ServerPlayer, BenderState, String abilityId, float rawCharge) -> boolean` | F5 brief, R-CAST | planned |
| E3 | `ability.AbilityVariant { PRIMARY, MODIFIER, SHIFT }` | F5 brief, R-INPUT | planned |
| E4 | `Ability.family()` (default `id()`), `Ability.variant()` (default `PRIMARY`) | F5 brief, R-INPUT | planned |
| E5 | `AbilityRegistry.resolve(String familyId, AbilityVariant)`, `AbilityRegistry.familyRoots(Element)`; registration requires the family root first | F5 brief | planned |
| E6 | `entity.BendingConstruct`: ctor `(EntityType<? extends BendingConstruct>, Level)`, `static <T extends BendingConstruct> T spawn(ServerLevel, EntityType<T>, ServerPlayer, Vec3, int)`, `configure(ServerPlayer, int)`, `protected @Nullable ServerPlayer owner()`, `protected abstract void constructTick()`, `protected void onExpire()`, `protected int life`, overridable `defineSynchedData` / `readAdditionalSaveData` / `addAdditionalSaveData` | 1D Task 1 + R-HIT | planned |
| E7 | `primitive.BlockEditBudget(int)` with `take()`, `spent()`, `remaining()`, `exhausted()` | 1D Task 2 (verbatim, F2) | planned (F2's test file is untracked in 1D) |
| E8 | `primitive.FireWorldEdit.place(ServerLevel, ServerPlayer, BlockPos, BlockState, Direction face, BlockEditBudget)` and `FireWorldEdit.breakBlock(ServerLevel, ServerPlayer, BlockPos, BlockEditBudget)` — the corrected routine (snapshot → set → `onBlockPlace(face)` → restore on veto; `BreakEvent` before removal; skip block entities and the unbendable list; no drops) | 1D Task 2 + Amendment 3 + R-FWE | planned — **private** in 1D's plan text; Task 1 widens to `public` if still private (ruling R-D9) |
| E9 | `primitive.Targeting.raycastEntity(Player, double)`, `Targeting.lookBlock(Player, double) -> BlockHitResult` | Plan 1A | **committed** (base `5727180`) |
| E10 | `primitive.Targeting.cone(Player, double range, double halfAngleDegrees) -> List<LivingEntity>`, `Targeting.sphere(Level, Vec3, double, @Nullable Entity) -> List<LivingEntity>`, `Targeting.surfacePick(Player, double) -> @Nullable Targeting.SurfacePick` (record with `hitPos()`, `face()`, `placePos()`), `Targeting.tether(Entity anchor, Entity target, double maxLength, double strength) -> Vec3` | Amendment 2, F2 brief | planned |
| E11 | `ability.VfxSpec` generic description: `VfxSpec(List<VfxSpec.Emitter>, List<VfxSpec.Ribbon>, List<VfxSpec.HeatSource>)`; `VfxSpec.Emitter(VfxSpec.Shape, Vec3 origin, Vec3 axis, double radius, ResourceLocation sprite, int baseCount, int lifetimeTicks, float scale, float speed, float turbulence, VfxRamp ramp, int light)`; `VfxSpec.Ribbon(List<Vec3>, float width, int lifetimeTicks, VfxRamp ramp, float brightness)`; `VfxSpec.Shape { POINT, LINE, CONE, SPHERE, RING }` | Amendment A-E, R-VFX, F3 brief | planned — **only `WaterVfx`'s three private factories touch it** |
| E12 | `primitive.VfxRamp` enum of ramps, each exposing `ColorRamp colorRamp()` | F3 brief | planned |
| E13 | `ability.VfxEmitter.start(VfxSpec) -> VfxHandle` with `update(VfxSpec)` / `stop()`; `network.ServerVfxEmitter.forEntity(Entity anchor, ResourceLocation abilityId) -> VfxEmitter` | Amendment F, F4 brief | planned |
| E14 | the F3 generic client interpreter `client.vfx.ClientVfxHandler`, method resolving an emitter's sprite id to `ParticleOptions` | F3 brief | planned — one-line hook (Task 5) |
| E15 | `core.BenderCapability.tickPlayer` regen line after 1D Task 4 (`if FIRE { FireChiSampler... } else { state.chi().tick(0.25f, 1.0f); }`) | 1D Task 4 Step 8 | planned (not in the foundation milestone — Task 6 handles both shapes) |
| E16 | `network.VfxSpecCodec.encode(VfxSpec, FriendlyByteBuf)` / `decode(FriendlyByteBuf)` | F3 brief ("e.g. network/VfxSpecCodec") | planned |

**Phase 2 Plans A/B/C** — names from the architecture contract (verbatim), merged before this plan
runs; Task 1 Step 6 greps them too.

| Name | Owner | Used by task |
|---|---|---|
| `core/water/WaterPhase` (`LIQUID, ICE, VAPOR`, `next()`) | A | 4-16 |
| `core/water/LunarCalendar` (`moonPhase`, `isNight`, `isFullMoonNight`) | A | 6, tests |
| `core/water/LunarEclipseSchedule.isEclipse(long)` | A | 6, 7, tests |
| `core/water/WaterChiConditions` (`Inputs` record with components `dayTime, raining, snowing, coldBiome, hotBiome, nether, inOrAdjacentWater, anySourceInRange, oasisBlessing, northernWarriorArmorAtNight, eclipseStripped`; `costMultiplier`, `constructScale`) | A | 6 |
| `core/water/WaterSourceRules` (`SourceKind`, `SourceReport(Set<SourceKind> kinds, double nearestDistance)`, `canDraw(String family, SourceReport)`) | A | 2, 6 |
| `core/water/WaterPassives` (`allowedWhileArmsBound(String)`, `emotionalScale(float)`, `emotionalAccuracyPenalty(float)`, `PUSH_PULL_WINDOW_TICKS`, `pushPullCostMultiplier(boolean)`, `pushPullDamageMultiplier(boolean)`) | A | 2, 6 |
| `core/water/PhaseChangeRules` (`Freeze(setTicks, lifetimeTicks, brittleness)`, `freezeFor(MasteryTier, boolean)`, `canCounterPhase(boolean)`) | A | 6, 7, 14 |
| `core/water/MeltTimer.meltTicks(float, boolean)` | A | 4 |
| `core/water/WaterEditRules` (`Target`, `Action`, `onWater(Target, boolean)`, `onFreeze(Target)`, `onMelt(Target)`) | A | 4 |
| `core/water/WaterProfile` getters/setters (assumed bean names: `isBloodbender()`, `getEclipseStrippedUntilDay()`, `setEclipseStrippedUntilDay(long)`, `getPushPullWindowUntil()`, `setPushPullWindowUntil(long)`) and `WaterProfiles.get/save(ServerPlayer, ...)` | A | 6, 9 |
| `core/water/WaterSourceScanner.scan(ServerPlayer, int)`, `WaterChiSampler.inputsFor/tick`, `HeldWaterTracker.set/clear/holdsLiquid/phaseOf` | A | 6, 7 |
| `config/WaterConfig.BLOODBENDING_ENABLED` (`BooleanValue`), `MAX_WATER_EDITS_PER_CAST` (`IntValue`) | A | 4, 6, 16 |
| `registry/WaterRegistries.register(IEventBus)`, `registry/WaterEntities.ENTITIES` | A | 5, 7 |
| `WaterSounds` event ids `avatarbending:water.*` (hero: `water.release`, `water.ice_freeze`, `water.whip`, `water.ice_breath`, `water.spout_loop`, `water.healing`, `water.bloodbending`) | B | 3 |
| `item/water/WaterSkinItem.charges/consume/fill`, `MAX_CHARGES`; item id `avatarbending:water_skin` | B | 6, 10, 15 |
| `block/water/WaterBendingTarget.onWaterBending(ServerLevel, BlockPos, ServerPlayer, WaterPhase)` | C | 4 |
| `worldgen/water/SpiritOasisRite.isRiteArmed(ServerLevel, ServerPlayer)`, `completeCounter(ServerLevel, ServerPlayer)` | C | 14 |

---

## Task 1 reconciliation (authoritative)

Done by Task 1 on 2026-10-02 against the merged tree (merge commit `7a2eaf7` = phase-2-water `3c24598`
+ 1D foundation `04408c3`, which already contains master `b140d36`, the Plan 1C animation layer and
`docs/superpowers/specs/2026-10-02-animation-pose-reference.md`). **Where this section or an
"Amendment (Task 1)" line under a task disagrees with the plan's code blocks, this section wins.**
The code blocks were not rewritten; apply the amendments while implementing.

### Baseline after the merge (Task 1 Steps 4-5)

- `./gradlew build`: BUILD SUCCESSFUL. Unit tests **539** (1D + master side 448, Phase 2 Plan A water 91), 0 failed, 0 skipped. `ClientBoundaryTest`: 1 run, 0 failures, 0 skipped.
- `./gradlew runGameTestServer`: **All 106 required tests passed** (1D + master side 71, Plan A water 35). (The earlier "50 GameTests" figure for Plan A included the 15 base-tree GameTests that 1D also carries.)
- Merge conflicts: `AvatarBending.java` (kept 1D's `FireEntities.register` + the moved `vfx.VfxConfig.register()` and Plan A's `WaterRegistries`/`WaterConfig` lines), `en_us.json` (kept both sides' keys; file now ends with `entity.avatarbending.fire_projectile`). No Plan A code needed a fix; no `core/water` / `ability/water` name collides with 1D.
- 1D moved `client/vfx/VfxConfig` -> `vfx/VfxConfig` and `client/vfx/FlameParticleOptions` -> `vfx/FlameParticleOptions` (common side).

### Engine rows (E1-E16): plan name -> real name in the merged tree

| Row | Plan assumed | Real (merged tree) | Verdict |
|---|---|---|---|
| E1 | `FireDamage.source(ServerLevel, @Nullable Entity, @Nullable Entity)`, `source(ServerPlayer)` | identical (`core/fire/FireDamage`) | OK |
| E2 | `AbilityCaster.tryCast(ServerPlayer, BenderState, String, float) -> boolean` | identical signature. Body differs from the F5 brief: ONE pure call `CastRules.check(state, ability)` (bender, learned family, **equipped family (m7)**, cooldown of the variant id, element, tier of the variant) -> `CastRules.clampCharge` -> `state.chi().spend(CastRules.chiCost(ability, charge))` -> cooldown -> `execute` inside `AnimationSync.openCast/closeCast` -> sync only if `player.connection != null` | **changed** - Task 6 hook rewritten (below) |
| E3 | `ability.AbilityVariant { PRIMARY, MODIFIER, SHIFT }` | identical, plus `fromInput(boolean modifierHeld, boolean shiftHeld)` | OK |
| E4 | `Ability.family()` default `id()`, `variant()` default `PRIMARY` | identical | OK |
| E5 | `AbilityRegistry.resolve(String, AbilityVariant)`, `familyRoots(Element)`; root registered first | identical; also `familyRoot(id)`, `isFamilyRoot`, `chargeId`, `learn(state,id)`. Registration also rejects a variant whose element differs from its root and a taken (family, variant) slot | OK |
| E6 | `BendingConstruct.spawn(ServerLevel, EntityType<T>, ServerPlayer, Vec3, int)`, `configure(ServerPlayer, int)`, `owner()` null for players not in the player list | `spawn(ServerLevel, EntityType<T>, ServerPlayer owner, ResourceLocation abilityId, Vec3 pos, int lifeTicks[, Consumer<? super T> beforeAdd])`; `configure(ServerPlayer, ResourceLocation abilityId, int lifeTicks)`; `owner()` returns the **live reference first** (so detached GameTest players DO resolve), then the player list; `protected isOwner(Entity)`; **`public UUID ownerId()` already exists**; `abilityId()`, `lifeTicks()`; `protected VfxEmitter vfx()` (construct emitter incl. owner); `hitOnce(AABB, float, DamageSource) -> List<LivingEntity>`; `damageOnce(LivingEntity[, Entity struck], float, DamageSource) -> boolean` (false if already hit OR the target refused); `moveByDelta(Vec3)`; noGravity on by default; never changes dimension; not pickable/pushable/attackable; no `getAddEntityPacket` override needed | **changed** - Task 7 |
| E7 | `BlockEditBudget(int)`, `take/spent/remaining/exhausted` | identical | OK |
| E8 | `FireWorldEdit.place(level, actor, pos, BlockState, Direction face, budget)`, `breakBlock(level, actor, pos, budget)` | `private static boolean place(ServerLevel, ServerPlayer, BlockPos, Direction face, BlockState state, BlockEditBudget)` (**face before state**); `private static boolean breakBlock(ServerLevel, ServerPlayer, BlockPos, BlockState state, BlockEditBudget)` (**takes the current state, no face**). Still private. `public static canEdit(ServerLevel, BlockPos)`. Both run inside `EditDropSuppression` (pos +/-1, R-NODROP); a vetoed edit is not refunded | **changed** - Task 4 |
| E9 | `Targeting.raycastEntity(Player, double)`, `lookBlock(Player, double)` | identical (+ `raycastBlock`, `lookPoint`) | OK |
| E10 | `cone`, `sphere`, `tether(anchor, target, maxLength, strength)`, `surfacePick -> SurfacePick(hitPos, face, placePos)` | cone/sphere/tether identical (+ 5-arg `tether` with slack). `record SurfacePick(BlockPos surface, Direction face, BlockPos adjacent, Vec3 location)`: **`hitPos()` -> `surface()`, `placePos()` -> `adjacent()`** | **renamed** - Tasks 11, 12 |
| E11 | `VfxSpec.Emitter(VfxSpec.Shape, Vec3, Vec3, double radius, ResourceLocation, int, int, float, float, float, VfxRamp, int light)`; `VfxSpec.Shape` | `VfxSpec.Emitter(EmitterShape shape, Vec3 origin, Vec3 axis, float radius, float halfAngleDegrees, ResourceLocation sprite, int baseCount, int lifetimeTicks, float scale, float speed, float turbulence, VfxRamp ramp, float emissive)`; shape enum is **`primitive.EmitterShape { POINT, LINE, CONE, SPHERE, RING }`**; CONE spreads by `halfAngleDegrees` (radius = origin jitter); `emissive` 0..1 float replaces `int light`. Compact ctor validates (baseCount 0..512, lifetime 1..400, radius 0..1024, finite vectors) and throws. Builders: `VfxSpec.builder()`, `Emitter.point/line/cone/sphere/ring(...)...build()`. `Ribbon(List<Vec3>, float width, int lifetime, VfxRamp, float brightness)` 5-arg ctor exists (6th component `anchorTrailTicks`), `Ribbon.arc(from, to, lift, n)` helper; width <= 16, brightness <= 4 | **changed** - Task 5 `WaterVfx` factories |
| E12 | `VfxRamp` constants built from `ColorRamp`, accessor `colorRamp()` | enum ctor **`(int wireId, ColorRamp)`**, accessor **`ramp()`**, `wireId()`, `byWireId(int)`. Existing ids FIRE 0, BLUE_FIRE 1, LIGHTNING 2, SMOKE 3. `VfxRampTest` checks every ramp is well formed, starts/ends alpha 0, unique ids | **changed** - Task 5 |
| E13 | `VfxEmitter.start(VfxSpec) -> VfxHandle` (`update`, `stop`); `ServerVfxEmitter.forEntity(Entity, ResourceLocation)` | identical, plus `startAnchored(spec)` (offset space), `VfxHandle.id()/isStopped()`, `forEntity(Entity, @Nullable ServerPlayer owner, ResourceLocation)`. Sustained effects expire after 10 s without `update`. `AbilityContext.vfx()` = `new ServerVfxEmitter(player, abilityId)`; its `play` during `tryCast` is flagged **castStart** (client routes it through `CastAnimations.onCast`: if the ability has a RELEASE clip bound it plays the clip and delays the spec by the strike time; with no clip it draws at once) | OK (+ owner overload) |
| E14 | `ClientVfxHandler` method resolving a sprite id to `ParticleOptions` | `private static ParticleOptions optionsFor(VfxSpec.Emitter e)`: `VfxSpec.FLAME_EMBER` -> `vfx.FlameParticleOptions`; else a registered vanilla `SimpleParticleType`; else error-logged once and skipped | name + param `e` - Task 5 |
| E15 | regen line shape | **shape 2** (foundation only): `state.chi().tick(0.25f, 1.0f); // element multipliers arrive with Task 8's conditions` (`BenderCapability` line 77). On the 1D branch tip (not merged here) 1D Task 4 turns it into `if (state.getElement() == Element.FIRE) { FireChiSampler.tickRegen(player, state.chi()); } else { state.chi().tick(0.25f, 1.0f); }` | Task 6 uses shape 2 |
| E16 | `VfxSpecCodec.encode(VfxSpec, FriendlyByteBuf)` / `decode(FriendlyByteBuf)` | **`VfxSpecCodec.write(FriendlyByteBuf, VfxSpec)` / `read(FriendlyByteBuf)`** | **renamed** - Task 5 test |
| F5 harness | `gametest/AbilityGameTestSupport` | `buildFloor`, `freshFireState(tier, families...)` (sets MASTER, learns roots, **equips the first**, then sets tier), `cast` (= `tryCast`), `spawnCaster`, `newDetachedServerPlayer`, `newNetworkedServerPlayer`, `fakeContext`, `containProjectilesOf(helper, player)` (a level-tick listener discards the player's `FireProjectileConstruct`s once they leave the test's X/Z footprint, milestone M2) | reuse - Tasks 3, 8 |
| other 1D | - | `ability/CastRules` (pure: `Refusal {NONE, NOT_A_BENDER, NOT_LEARNED, NOT_EQUIPPED, ON_COOLDOWN, WRONG_ELEMENT, TIER_TOO_LOW}`, `check`, `clampCharge`, `chiCost`); `entity/fire/FireProjectileConstruct` (R-PROJ template: `Params`, `launch`, `MUZZLE_OFFSET`, swept collision); `primitive/HitTracker`, `primitive/ProjectileMath` (`segmentBoxEntry`, `entityIsNearer`, `lifeTicksFor`, `stepScale`); `registry/FireEntities` (own DeferredRegister); `client/ConstructRenderers` (no-op renderers for fire constructs); animation: `Abilities.ANIMATIONS.register(id, new AnimationClipSet(windup, loop, release, modifier), strikeSeconds)` + `assets/avatarbending/player_animation/*.json`, pattern `ability/fire/FireFistsAnimation` | informational |

### Plan A / B / C rows

| Row | Plan assumed | Real | Verdict |
|---|---|---|---|
| `WaterPhase`, `LunarCalendar`, `MeltTimer.meltTicks`, `PhaseChangeRules`, `HeldWaterTracker`, `WaterProfiles.get/save` | as planned | identical | OK |
| `LunarEclipseSchedule.isEclipse(long)` | the only form | also `isEclipse(long, int periodFullMoons)`; Plan A uses the configured period `WaterConfig.eclipsePeriod()` | use the 2-arg form everywhere (or `WaterChiSampler.negatedNow(player)`) |
| `WaterChiConditions.Inputs` (11 components), `costMultiplier`, `constructScale` | as planned | identical; also `negated(Inputs[, period])`, `constructScale(Inputs, period)`. Plan A ledger: `costMultiplier` ignores the eclipse (gate the eclipse first) | OK |
| `WaterSourceRules` | `SourceKind`, `SourceReport(kinds, nearestDistance)`, `canDraw(String family, report)` | identical; `SourceKind {WATER_SOURCE, FLOWING_WATER, ICE, SNOW, CAULDRON, RAIN, WATER_SKIN, PLANT, CONDENSATION}`; `canDraw` accepts a namespaced OR bare family root | OK |
| `WaterPassives.allowedWhileArmsBound(String)` argument | bare name | accepts namespaced or bare (strips through `WaterIds.path`) | OK |
| `WaterPassives.emotionalAccuracyPenalty(float)` unit | 0..1 fraction (WaterCast multiplies by 12) | **returns DEGREES (0..12)** | **drop the `* MAX_SPREAD_DEGREES` in Task 6 `WaterCast`** (else spread reaches 144 deg) |
| `WaterEditRules` | `Target`, `Action`, `onWater/onFreeze/onMelt` | `Target {FIRE, FARMLAND, DIRT, WATER_SOURCE, ICE, SNOW_LAYER_SPOT, WATERLOGGABLE, OTHER}`, `Action {EXTINGUISH, HYDRATE, MUD, FREEZE, MELT, LAY_SNOW, WATERLOG, NONE}`; Plan A ledger: LAY_SNOW needs a cold-biome gate in the caller | OK |
| `WaterProfile` beans | `isBloodbender`, `get/setEclipseStrippedUntilDay`, `get/setPushPullWindowUntil` | identical; also `pushPullWindowOpen(long gameTime)`, `isStripped(long day)` | OK |
| `WaterSourceScanner.scan(ServerPlayer, int)` | as planned | identical (`MAX_RADIUS` 8, `cached`, `WATER_SKIN_ID`); CONDENSATION is reported in every non-ultrawarm dimension (not only open air); PLANT by block class | OK |
| `WaterChiSampler` | `inputsFor`, `tick`, 0.2/tick | identical (`tick(player, chi, ticksElapsed)`, `BASE_REGEN_PER_TICK = 0.2f`), plus `negatedNow`, `lunarDayTime(level)`, `costMultiplierFor`, `constructScaleFor` | OK |
| `WaterConfig.BLOODBENDING_ENABLED`, `MAX_WATER_EDITS_PER_CAST` | fields | fields exist; **use the safe accessors `WaterConfig.bloodbendingEnabled()`, `maxWaterEditsPerCast()`, `eclipsePeriod()` in production code** (they work before the server config loads); GameTests that toggle still use `BLOODBENDING_ENABLED.set(...)` | amend Tasks 4, 6, 16 |
| `WaterRegistries.register(IEventBus)`, `WaterEntities.ENTITIES` | as planned | identical | OK |
| `WaterSounds` `water.*` events (Plan B) | registered | **Plan B is NOT on this branch**: `WaterSounds.SOUNDS` is empty and `sounds.json` has no `water.*` ids. `WaterSoundCues` falls back to vanilla by design | hero-cue GameTest deferred (Task 3) |
| `item/water/WaterSkinItem` (Plan B) | exists | **absent** | seam (ruling R-T1-2) |
| `block/water/WaterBendingTarget` (Plan C) | exists | **absent** | Plan D creates the contract interface (R-T1-2) |
| `worldgen/water/SpiritOasisRite` (Plan C) incl. `arm` | exists | **absent** | seam (R-T1-2); rite tests deferred |

### Task 1 rulings

- Ruling R-T1-1: one merge of `04408c3` covers master too (master `b140d36` is an ancestor of `04408c3`); no separate master merge — cost if wrong: none (master-included check passes on HEAD).
- Ruling R-T1-2: Plans B and C are not implemented on this branch, but Plan D runs now. Plan D therefore (a) creates `src/main/java/com/avatarbending/block/water/WaterBendingTarget.java` verbatim from the architecture contract (`void onWaterBending(ServerLevel, BlockPos, ServerPlayer, WaterPhase)`), which Plan C later implements and must not recreate; (b) routes the water skin and the Spirit Oasis rite through a new `ability/water/WaterPlanHooks` with settable static hooks (same pattern as Plan A's `WaterChiSampler.setNorthernWarriorSetCheck`): `skin` = {`int charges(ItemStack)`, `boolean consume(ItemStack, int)`, `void fill(ItemStack, int)`, `int maxCharges()`} defaulting to "no charges / false / no-op / 8", `rite` = {`boolean isRiteArmed(ServerLevel, ServerPlayer)`, `void completeCounter(ServerLevel, ServerPlayer)`} defaulting to "false / no-op"; Plan B and Plan C each install theirs with one line. Tests that need a registered target block, a skin with charges, an armed rite or a registered hero sound are **deferred** (listed per task below) and become acceptance tests of Plan B / C — cost if wrong: two one-line hook installs later; the deferred tests must actually be added by B/C.
- Ruling R-T1-3: the R-D2 "unlearned" allowance is implemented as a pure overload `CastRules.check(BenderState, Ability, boolean waiveFamily)` that skips only `NOT_LEARNED` and `NOT_EQUIPPED` (the 2-arg form delegates with `false`), so the rite cast still gets the cooldown, element and tier checks — cost if wrong: one more ledgered touch of a 1D-owned pure file.
- Ruling R-T1-4: water's `VfxRamp` wire ids are 16-20 (block 16-31 reserved for water) so Earth / Air / later Fire appends starting at 4 never collide in the six-plan merge — cost if wrong: none (ids only need to be unique).
- Ruling R-T1-5: the water harness builds casters with `AbilityGameTestSupport.newNetworkedServerPlayer(h)` (gets 1D's containment registration) and its `cast(...)` equips the cast's family root before `tryCast` (1D m7 refuses any cast of a non-equipped family) — cost if wrong: a test that wants to observe `NOT_EQUIPPED` must call `AbilityCaster.tryCast` directly.
- Ruling R-T1-6: in Task 8 widen `AbilityGameTestSupport.cullStrays` from `FireProjectileConstruct` to `BendingConstruct` (one type token, ledgered gametest-code touch) so stray water projectiles cannot hit neighbouring tests (1D milestone M2) — cost if wrong: a construct deliberately sent outside its own test footprint is culled (none planned).
- Ruling R-T1-7: `WaterConstruct` drops its parallel owner fields and uses 1D's `owner()` / `isOwner` / `ownerId()` — 1D's `owner()` already prefers the live reference, which is what the plan's `boundOwner` existed for, and `ownerId()` would otherwise be silently overridden — cost if wrong: if 1D later drops the live reference, re-add a bound field.
- Ruling R-T1-8: the solar-eclipse day the harness must avoid is `Math.floorMod(day, 100) == 60` (1D Tasks 3-5 ruling, `SolarEclipseSchedule.ECLIPSE_DAY_OFFSET`), not `day % 100 == 0` — cost if wrong: none for water batches (separate batches), cosmetic otherwise.
- Ruling R-T1-9: ruling P-2 ("no animation wired") is superseded by the controller's 2026-10-02 instruction (as 1D's R-ANIM-NOW): abilities' animations follow the WATER section of `docs/superpowers/specs/2026-10-02-animation-pose-reference.md`. Each ability task below carries its pose mapping; the wiring itself (clip JSON + `Abilities.ANIMATIONS.register` from `WaterAbilities`) is done when the controller dispatches it, not by Task 1 — cost if wrong: the mapping notes are unused.

### Flags: things that are unrunnable or unreachable as written

1. **Plans B and C absent** (see R-T1-2): as written, Task 3's hero-cue GameTest fails; Task 4's `WaterBendingTarget` import and GameTest, Task 6's `WaterSkinItem` / `SpiritOasisRite` imports, Task 10/15 skin-refill assertions and Task 14's rite tests do not compile or cannot pass. Apply the per-task amendments.
2. **R-D2 is unreachable from a real client.** `KeyBinds` only ever sends `Abilities.REGISTRY.resolve(equipped, variant)`, `CBeginChargePacket` and `CastRules` require the cast's family to be the equipped one, and an unlearned family cannot be equipped. So a player who has not learned Phase Change can never send `phase_change_counter`; only GameTests (direct `tryCast`) reach the allowance. Needs a design decision before Task 14 (e.g. Plan C's rite arming temporarily teaches + equips Phase Change, or the server maps the armed player's MODIFIER cast of any water family to the counter). Not decided here.
3. Task 6 Step 2's hook text edits lines that do not exist in the real `tryCast` (rewritten under Task 6).
4. Task 6 `WaterCast` multiplies an already-in-degrees penalty by 12 (fixed under Task 6).
5. Task 5's `VfxRamp` append, `VfxSpec.Shape`, `VfxSpec.Emitter` arity and the codec method names do not compile as written (fixed under Task 5).
6. Task 7's `spawn`/`configure` calls do not compile and its `ownerId()` silently overrides the engine's (fixed under Task 7).

### Animation: what the WATER section of the pose reference says (apply in the ability tasks)

Global: the WS-1 Beginning Posture is the neutral/ready pose for every water ability; the rig has
**no elbow bend** (section 0.3), so every elbow angle is approximated with shoulder pitch/roll; follow
`ability/fire/FireFistsAnimation` for authoring and register clips with `Abilities.ANIMATIONS`.
Section 5.1 mapping and the water discrepancies the doc records:

| Task | Ability | Windup / release / recover (doc 5.1) | Discrepancy or limit the doc notes |
|---|---|---|---|
| 8 | #1 Stream the Water | WS-1 figs 1-3 / fig 3 hold / fig 4 | Spec ties Pakku's title-card pose to the Beginning Posture; the still (WA-1) is a deep-stance arc closer to fig 7 / Water Cloak. Key Stream from the scroll WS-1 (standing, narrow), not the title still. The "palms turn over and draw back to the belly" half is not visible (I). |
| 8 | #2 Water Bullet | WS-8 fig 21 / fig 22 / - | Strongest mapping, matches spec. Optional (I): WS-7 Press as the hold-L "compress" beat; no spec cite. |
| 9 | #3 Water Whip | WS-6 fig 17 / fig 18 / fig 16 | Matches spec. |
| 9 | #3 shift water kick | WS-3 fig 8 / 9 / 10 | Spec cites Korra's pro-bending kick; scroll fig 9 (stream driven off the foot) is a better canon anchor. Keep the D6 label; change the animation anchor to WS-3. |
| 9 | #4 Water Shield | WS-2 fig 5 / figs 6-7 / - | Spec's "70% weight on the rear leg" is fig 5 (the setup); the finished Ward-off is **front-weighted**. |
| 10 | #5 Ice Claws | - / WA-4 (hand only) / - | Weak: only splayed fingers before the face are sourced; the spec's "chamber at the hips" is not visible anywhere. |
| 10 | #10 Ice Breath | none | No image: do not invent; the spec's "zero arm motion" stays a design choice (comment it). |
| 11 | #6 Water Cloak | WA-3 (arms overhead) / WA-7, WA-8 / - | Partial. |
| 11 | #7 Ice Spear | WS-3 fig 8 / 9 / 10 | Strongest. |
| 12 | #8 Ice Prison | WS-5 low sweep / WS-5 push / - | Two-hand split is the real posture; the scroll shows only the pushing arm clearly. |
| 12 | #9 Ice Sled | WS-4 fig 11 / skim / - | Rig limit: needs hip and knee flexion; a rigid-leg skeleton needs a 4-6 px body drop plus bends. |
| 13 | #11 Water Spout | none | No image. |
| 13 | #12 Water Rings | WA-3 / WA-6 / - | Partial. |
| 14 | #13 Phase Change | WS-2 -> WS-4 -> WS-5 | Consistent with the spec order; the "rising Ward-off" beat ends front-weighted (same note as #4); the WS-4 beat has the Ice Sled rig limit. |
| 15 | #14 Healing | WA-5 / - / - | Partial: palms open, slow circular strokes. |
| 15, 16 | #15 Plantbending, #16 Bloodbending | none | No image; comment the spec description, do not invent. |

---

### Task 1: Merge Plan 1D's foundation, reconcile engine names, re-baseline

- Amendment (Task 1, DONE 2026-10-02): merged commit `04408c3` (not the branch tip; it already contains master `b140d36`) as `7a2eaf7`. Baseline: unit 539 (448 + 91 water), GameTests 106/106 (71 + 35 water), `ClientBoundaryTest` ran with 0 failures/0 skipped. Reconciliation, rulings R-T1-1..9 and flags are in "Task 1 reconciliation (authoritative)" above; Step 6's table is filled in there. Precondition note: Plans B and C are NOT on this branch (only Plan A) - see ruling R-T1-2.

**Files:**
- Modify (merge): whatever `git merge phase-1d-fire-abilities` touches
- Modify: this plan file (reconciliation amendments, controller-recorded)
- Modify: `.superpowers/sdd/phase-2/progress.md` (ledger — not committed)

**Interfaces:**
- Consumes: branch `phase-1d-fire-abilities` at its FOUNDATION MILESTONE commit or later
- Produces: a `phase-2-water` tree containing 1D's engine; a filled-in reconciliation table (Step 6); green baseline counts recorded in the ledger

- [ ] **Step 1: Confirm the precondition**

```bash
grep -n "FOUNDATION\|Task F5: complete\|Task 1: complete" /c/Users/alonl/avatar_wt/phase-1d/.superpowers/sdd/phase-1d/progress.md
git -C /c/Users/alonl/avatar_wt/phase-1d log --oneline 5727180..phase-1d-fire-abilities
```
Expected: the ledger records F1..F5 and plan Task 1 complete+reviewed. If not, STOP this plan (it is
the only precondition that is not a ruling) and record `Task D1: blocked — 1D foundation not landed`.

- [ ] **Step 2: Clean tree, then merge**

```bash
cd /c/Users/alonl/avatar_wt/phase-2-water
git status --short            # must show nothing staged/modified outside .superpowers/
git merge --no-ff phase-1d-fire-abilities -m "Merge Plan 1D engine foundation into phase-2-water

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```
The branch is local to the shared repository (worktrees share refs), so no fetch is needed.

- [ ] **Step 3: Resolve conflicts (expected files and the rule for each)**

Expected conflict sites, because Plans A/B/C and 1D both appended to them:
`src/main/resources/assets/avatarbending/lang/en_us.json` (keep BOTH sides' keys, one JSON object,
no duplicate keys, valid JSON — check with `python -c "import json,sys;json.load(open(sys.argv[1],encoding='utf-8'))" <file>`),
`src/main/java/com/avatarbending/AvatarBending.java` (keep both sides' one-line hooks),
`src/main/java/com/avatarbending/ability/Abilities.java` (keep 1D's `FireAbilities` hook; Plan D adds
its own line in Task 6), `src/main/java/com/avatarbending/core/BenderCapability.java` (take 1D's side
entirely — no Phase 2 plan edits it before Task 6), `data/minecraft/tags/**` (union of `values`).
For any other conflict: take 1D's version of engine files (`primitive/`, `entity/BendingConstruct`,
`server/`, `network/`, `client/vfx/`, `ability/Ability*.java`, `ability/VfxSpec.java`), take Phase 2's
version of `*/water/*` files, and ledger each resolution as
`Task D1: merge conflict <file> — resolved by <rule>`.

```bash
git add <each resolved path>   # explicit paths, never -A
git commit                      # the merge commit, same message + trailer as Step 2
```

- [ ] **Step 4: Build and run both suites (baseline)**

Run BUILD, then UNIT, then GAMETEST.
Expected: BUILD SUCCESSFUL; all unit tests pass (count = Phase 2 A/B/C total + 1D's total —
record both numbers and the sum in the ledger); `All N required tests passed` with N = the Phase 2
GameTests + 1D's GameTests. Any red here is a merge defect: fix it before Step 5 (smallest change,
ledgered).

- [ ] **Step 5: Confirm ClientBoundaryTest actually ran**

```bash
grep -n "ClientBoundaryTest" .superpowers/sdd/phase-2/d-unit.log build/test-results/test/*.xml | head
```
Expected: a result file for `ClientBoundaryTest` with `failures="0"` and `skipped="0"`.

- [ ] **Step 6: Reconciliation — grep every engine name this plan uses**

Run each grep; fill the Verdict column; for every row that differs, amend THIS plan's text
(the controller records the amendment in the ledger as `Amendment D-<row>`), before Task 2 starts.

```bash
cd /c/Users/alonl/avatar_wt/phase-2-water/src/main/java/com/avatarbending
grep -n "public static boolean tryCast" server/AbilityCaster.java                                  # E2
grep -rn "enum AbilityVariant" ability/                                                            # E3
grep -n "default String family\|default AbilityVariant variant" ability/Ability.java               # E4
grep -n "resolve(\|familyRoots(" ability/AbilityRegistry.java                                       # E5
grep -n "public static <T extends BendingConstruct> T spawn\|void configure\|ServerPlayer owner()\|hitOnce(\|constructTick\|onExpire\|defineSynchedData\|getAddEntityPacket" entity/BendingConstruct.java  # E6
grep -n "public BlockEditBudget\|boolean take\|int spent\|int remaining\|boolean exhausted" primitive/BlockEditBudget.java  # E7
grep -n "static boolean place(\|static boolean breakBlock(" primitive/FireWorldEdit.java            # E8
grep -n "public static .* raycastEntity\|lookBlock\|raycastBlock\|cone(\|sphere(\|surfacePick\|record SurfacePick\|tether(" primitive/Targeting.java  # E9, E10
grep -n "record Emitter\|record Ribbon\|record HeatSource\|enum Shape\|public record VfxSpec\|interface VfxSpec" ability/VfxSpec.java  # E11
grep -rn "enum VfxRamp" primitive/ ; grep -n "colorRamp\|ColorRamp" primitive/VfxRamp.java           # E12
grep -n "VfxHandle start\|interface VfxHandle\|forEntity" ability/VfxEmitter.java ability/VfxHandle.java network/ServerVfxEmitter.java  # E13
grep -n "flame_ember\|ParticleOptions\|SimpleParticleType" client/vfx/ClientVfxHandler.java         # E14
grep -n "FireChiSampler\|chi().tick" core/BenderCapability.java                                    # E15
grep -rn "class VfxSpecCodec\|static .* encode\|static .* decode" network/                          # E16
grep -rn "gametest\|AbilityGameTestSupport" gametest/AbilityGameTestSupport.java | head -5         # F5 harness (informational)
```

Plans A/B/C names:

```bash
grep -rn "enum WaterPhase\|class LunarCalendar\|class LunarEclipseSchedule\|record Inputs\|costMultiplier\|constructScale" core/water/
grep -rn "static boolean canDraw\|enum SourceKind\|record SourceReport" core/water/WaterSourceRules.java
grep -rn "allowedWhileArmsBound\|emotionalScale\|emotionalAccuracyPenalty\|PUSH_PULL_WINDOW_TICKS\|pushPullCostMultiplier\|pushPullDamageMultiplier" core/water/WaterPassives.java
grep -rn "record Freeze\|freezeFor\|canCounterPhase" core/water/PhaseChangeRules.java
grep -rn "meltTicks" core/water/MeltTimer.java
grep -rn "enum Target\|enum Action\|onWater\|onFreeze\|onMelt" core/water/WaterEditRules.java
grep -n "public .*(" core/water/WaterProfile.java core/water/WaterProfiles.java core/water/HeldWaterTracker.java core/water/WaterSourceScanner.java core/water/WaterChiSampler.java
grep -n "BLOODBENDING_ENABLED\|MAX_WATER_EDITS_PER_CAST" config/WaterConfig.java
grep -n "ENTITIES\|public static void register" registry/WaterRegistries.java registry/WaterEntities.java
grep -n "\"water\." ../../../resources/assets/avatarbending/sounds.json
grep -n "static int charges\|static boolean consume\|static void fill\|MAX_CHARGES" item/water/WaterSkinItem.java
grep -n "void onWaterBending" block/water/WaterBendingTarget.java
grep -n "isRiteArmed\|completeCounter\|public static" worldgen/water/SpiritOasisRite.java
```

Fill in (copy into the ledger):

| Row | Expected (this plan's text) | Found in merged tree | Verdict / amendment |
|---|---|---|---|
| E2 … E16 | as in "Engine names" table | | |
| Plan A/B/C rows | as in "Engine names" table | | |
| `WaterProfile` bean names | `isBloodbender`, `get/setEclipseStrippedUntilDay`, `get/setPushPullWindowUntil` | | |
| `WaterSourceRules.canDraw` / `WaterPassives.allowedWhileArmsBound` argument form | family / ability **name without namespace** (as `WaterProgression.NOVICE_FAMILIES` is) | | |
| `WaterSkinItem.fill(ItemStack, int)` semantics | adds charges, clamped to `MAX_CHARGES` | | |
| `WaterPassives.emotionalAccuracyPenalty(float)` unit | a 0..1 fraction (`WaterCast` multiplies by `MAX_SPREAD_DEGREES` = 12) | | if Plan A returns degrees, drop the multiplication |
| `WaterChiSampler` base regen | 0.2 chi/tick (contract: "like FireChiSampler") | | the Task 6 chi GameTest uses it |
| `WaterSourceScanner` reports `PLANT` / `CONDENSATION` | PLANT near foliage; CONDENSATION always in the open air | | if not, Plantbending gates fall back to `canDraw` (tests carry a pool) and the Task 10 condensation tests need Plan A's rule |
| `sounds.json` ids beyond the 7 hero cues | `water.draw`, `water.impact`, `water.ice_shatter`, `water.creeping_ice`, `water.sled`, `water.steam`, `water.plant` | | missing ids simply fall back (Task 3); rename the `Cue` ids to whatever B registered |
| `SpiritOasisRite` arming entry point for the Task 14 positive rite test | `SpiritOasisRite.arm(ServerLevel, ServerPlayer)` (assumed) | | substitute the real call in `PhaseChangeGameTests.counterCompletesArmedRite` |
| `BendingConstruct.owner()` for a player not in the player list | returns null (1D plan text) | | if 1D already keeps a direct reference, `WaterConstruct.waterOwner()` still works unchanged |

Rules for amending: rename calls to the merged names; keep every behaviour and every test; if a
planned engine member does not exist at all, add the SMALLEST possible member to the engine file
(ledgered as an engine touch) rather than re-implementing it under `*/water/`. Two members are
pre-decided: E8 (widen `place`/`breakBlock` to `public` — nothing else in `FireWorldEdit` changes),
and the `CastGates` hook (Task 6).

- [ ] **Step 7: Ledger and hand back**

Append to `.superpowers/sdd/phase-2/progress.md`:
`Task D1: merged phase-1d-fire-abilities at <sha>; unit <n>, GameTests <m>; reconciliation rows changed: <list or none>`.
No commit in this step (the merge commit was made in Step 3; the plan-text amendments are the
controller's to commit).

---

### Task 2: The water roster table and the pure cast-gate rules

- Amendment (Task 1): no engine renames. `WaterSourceRules.canDraw` and `WaterPassives.allowedWhileArmsBound` accept namespaced or bare ids. Plan A's `WaterChiConditions.costMultiplier` ignores the eclipse, so `decide` must keep the eclipse denial first (it does).

The contract's "Ability ids" table and spec 2.1's gates (lunar eclipse, arm dependence, water source
proximity, bloodbending 2.3, push and pull, lunar attunement cost) as pure, JUnit-tested logic. Every
later task reads ids from `WaterAbilityIds` and every cast decision comes from `WaterCastRules`.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterAbilityIds.java`
- Create: `src/main/java/com/avatarbending/core/water/WaterCastRules.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterAbilityIdsTest.java`
- Test: `src/test/java/com/avatarbending/core/water/WaterCastRulesTest.java`

**Interfaces:**
- Consumes: `MasteryTier` (1A); `WaterSourceRules.SourceKind/SourceReport/canDraw`, `WaterPassives.allowedWhileArmsBound/pushPullCostMultiplier` (Plan A, pure)
- Produces: `WaterAbilityIds.Family(int number, String root, MasteryTier tier, String modifier, @Nullable String shift)` with `names()`; `WaterAbilityIds.FAMILIES`, `id(String)`, `name(String)`, `familyOf(String name)`, `allNames()`, `isOffensive(String name)`, name constants; `WaterCastRules.Inputs`, `WaterCastRules.Decision(boolean allowed, String denyKey, float costMultiplier, boolean consumeSkinCharge)`, `WaterCastRules.decide(Inputs)`, the `DENY_*` message keys

- [ ] **Step 1: Write the failing tests**

```java
package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WaterAbilityIdsTest {
    @Test
    void sixteenFamiliesFortySevenUniqueNames() {
        assertEquals(16, WaterAbilityIds.FAMILIES.size());
        List<String> all = WaterAbilityIds.allNames();
        assertEquals(47, all.size());
        assertEquals(47, new HashSet<>(all).size(), "every name must be unique");
    }

    @Test
    void tiersMatchTheContract() {
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            MasteryTier expected = f.number() <= 5 ? MasteryTier.NOVICE
                    : f.number() <= 12 ? MasteryTier.ADEPT : MasteryTier.MASTER;
            assertEquals(expected, f.tier(), f.root());
        }
    }

    @Test
    void bloodbendingHasNoShiftVariantAndEveryOtherFamilyHasThree() {
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            int expected = f.root().equals("bloodbending") ? 2 : 3;
            assertEquals(expected, f.names().size(), f.root());
        }
    }

    @Test
    void familyOfFindsTheRootForEveryVariant() {
        assertEquals("water_whip", WaterAbilityIds.familyOf("water_whip_kick").root());
        assertEquals("phase_change", WaterAbilityIds.familyOf("phase_change_counter").root());
        assertEquals("bloodbending", WaterAbilityIds.familyOf("bloodbending").root());
        assertThrows(IllegalArgumentException.class, () -> WaterAbilityIds.familyOf("fire_fists"));
    }

    @Test
    void idAndNameRoundTrip() {
        assertEquals("avatarbending:ice_sled_ramp", WaterAbilityIds.id("ice_sled_ramp"));
        assertEquals("ice_sled_ramp", WaterAbilityIds.name("avatarbending:ice_sled_ramp"));
        assertEquals("ice_sled_ramp", WaterAbilityIds.name("ice_sled_ramp"));
    }

    @Test
    void offensiveSetExcludesDefenceMobilityAndHealing() {
        assertTrue(WaterAbilityIds.isOffensive("water_bullet"));
        assertTrue(WaterAbilityIds.isOffensive("avatarbending:water_rings_razor"));
        assertFalse(WaterAbilityIds.isOffensive("water_shield"));
        assertFalse(WaterAbilityIds.isOffensive("water_rings"));
        assertFalse(WaterAbilityIds.isOffensive("ice_sled"));
        assertFalse(WaterAbilityIds.isOffensive("healing_ally"));
    }
}
```

```java
package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WaterCastRulesTest {
    private static final Set<SourceKind> POOL = EnumSet.of(SourceKind.WATER_SOURCE);
    private static final Set<SourceKind> NOTHING = EnumSet.noneOf(SourceKind.class);

    private static WaterCastRules.Inputs in(String name, boolean eclipse, boolean stripped,
                                            boolean armsBound, Set<SourceKind> kinds, boolean cold,
                                            boolean raining, boolean liquid, boolean bloodOn,
                                            boolean fullMoon, float lunarCost, boolean pushPull) {
        return new WaterCastRules.Inputs(name, WaterAbilityIds.familyOf(name).root(), eclipse,
                stripped, armsBound, new SourceReport(kinds, kinds.isEmpty() ? -1 : 2.0), cold,
                raining, liquid, bloodOn, fullMoon, lunarCost, pushPull);
    }

    /** Everything favourable: a pool nearby, day, clear sky, config on. */
    private static WaterCastRules.Inputs ok(String name) {
        return in(name, false, false, false, POOL, false, false, false, true, false, 1f, false);
    }

    @Test
    void streamWithAPoolIsAllowedAtFullCost() {
        WaterCastRules.Decision d = WaterCastRules.decide(ok("stream_the_water"));
        assertTrue(d.allowed());
        assertEquals(1f, d.costMultiplier(), 1e-6);
        assertFalse(d.consumeSkinCharge());
    }

    @Test
    void lunarEclipseRefusesEveryVariantOfEveryFamily() {
        for (String name : WaterAbilityIds.allNames()) {
            WaterCastRules.Decision d = WaterCastRules.decide(
                    in(name, true, false, false, POOL, false, true, true, true, true, 1f, false));
            assertFalse(d.allowed(), name);
            assertEquals(WaterCastRules.DENY_ECLIPSE, d.denyKey(), name);
        }
    }

    @Test
    void koiStrippedBenderIsRefusedLikeAnEclipse() {
        WaterCastRules.Decision d = WaterCastRules.decide(
                in("water_whip", false, true, false, POOL, false, false, false, true, false, 1f, false));
        assertFalse(d.allowed());
        assertEquals(WaterCastRules.DENY_ECLIPSE, d.denyKey());
    }

    @Test
    void armsBoundRefusesArmBendingButNotKickSledOrBreath() {
        assertEquals(WaterCastRules.DENY_ARMS_BOUND, WaterCastRules.decide(
                in("water_whip", false, false, true, POOL, false, false, false, true, false, 1f, false)).denyKey());
        for (String name : new String[]{"water_whip_kick", "ice_sled", "ice_sled_ramp",
                "ice_sled_mist_step", "ice_breath", "ice_breath_steam", "ice_breath_condense"}) {
            assertTrue(WaterCastRules.decide(
                    in(name, false, false, true, POOL, false, false, false, true, false, 1f, false)).allowed(), name);
        }
    }

    @Test
    void bloodbendingNeedsTheConfigFlagAndAFullMoon() {
        assertEquals(WaterCastRules.DENY_BLOODBENDING_DISABLED, WaterCastRules.decide(
                in("bloodbending", false, false, false, NOTHING, false, false, false, false, true, 1f, false)).denyKey());
        assertEquals(WaterCastRules.DENY_NOT_FULL_MOON, WaterCastRules.decide(
                in("bloodbending_marionette", false, false, false, NOTHING, false, false, false, true, false, 1f, false)).denyKey());
        assertTrue(WaterCastRules.decide(
                in("bloodbending", false, false, false, NOTHING, false, false, false, true, true, 1f, false)).allowed(),
                "bloodbending needs no water source: it bends the target's blood");
    }

    @Test
    void suspendingRainNeedsRain() {
        assertEquals(WaterCastRules.DENY_NEEDS_RAIN, WaterCastRules.decide(ok("water_rings_suspend_rain")).denyKey());
        assertTrue(WaterCastRules.decide(in("water_rings_suspend_rain", false, false, false,
                EnumSet.of(SourceKind.RAIN), false, true, false, true, false, 1f, false)).allowed());
    }

    @Test
    void snowballNeedsSnowIceOrACold() {
        assertEquals(WaterCastRules.DENY_NEEDS_SNOW, WaterCastRules.decide(ok("water_bullet_snowball")).denyKey());
        assertTrue(WaterCastRules.decide(in("water_bullet_snowball", false, false, false,
                EnumSet.of(SourceKind.SNOW), false, false, false, true, false, 1f, false)).allowed());
        assertTrue(WaterCastRules.decide(in("water_bullet_snowball", false, false, false,
                POOL, true, false, false, true, false, 1f, false)).allowed());
    }

    @Test
    void noSourceRefusesStreamButCondensationFeedsClawsAndBreath() {
        Set<SourceKind> air = EnumSet.of(SourceKind.CONDENSATION);
        assertEquals(WaterCastRules.DENY_NO_SOURCE, WaterCastRules.decide(in("stream_the_water",
                false, false, false, air, false, false, false, true, false, 1f, false)).denyKey());
        assertTrue(WaterCastRules.decide(in("ice_claws", false, false, false, air, false, false,
                false, true, false, 1f, false)).allowed());
        assertTrue(WaterCastRules.decide(in("ice_breath_condense", false, false, false, air, false,
                false, false, true, false, 1f, false)).allowed());
    }

    @Test
    void phaseChangeNeedsNoSource() {
        assertTrue(WaterCastRules.decide(in("phase_change_counter", false, false, false, NOTHING,
                false, false, false, true, false, 1f, false)).allowed());
    }

    @Test
    void bendingLiquidsNeedsAHeldLiquidInsteadOfASource() {
        assertEquals(WaterCastRules.DENY_NO_LIQUID, WaterCastRules.decide(ok("plantbending_liquids")).denyKey());
        assertTrue(WaterCastRules.decide(in("plantbending_liquids", false, false, false, NOTHING,
                false, false, true, true, false, 1f, false)).allowed());
    }

    @Test
    void plantbendingDrawsFromPlants() {
        assertTrue(WaterCastRules.decide(in("plantbending_drain", false, false, false,
                EnumSet.of(SourceKind.PLANT), false, false, false, true, false, 1f, false)).allowed());
    }

    @Test
    void aWaterSkinAloneCostsOneCharge() {
        WaterCastRules.Decision d = WaterCastRules.decide(in("water_bullet", false, false, false,
                EnumSet.of(SourceKind.WATER_SKIN), false, false, false, true, false, 1f, false));
        assertTrue(d.allowed());
        assertTrue(d.consumeSkinCharge());
        assertFalse(WaterCastRules.decide(in("water_bullet", false, false, false,
                EnumSet.of(SourceKind.WATER_SKIN, SourceKind.WATER_SOURCE), false, false, false,
                true, false, 1f, false)).consumeSkinCharge(), "a real source is used first");
    }

    @Test
    void pushPullDiscountsOnlyOffensiveCastsAndStacksWithTheMoon() {
        float lunar = 0.5f;
        WaterCastRules.Decision attack = WaterCastRules.decide(in("water_bullet", false, false,
                false, POOL, false, false, false, true, true, lunar, true));
        WaterCastRules.Decision guard = WaterCastRules.decide(in("water_shield", false, false,
                false, POOL, false, false, false, true, true, lunar, true));
        assertEquals(lunar * WaterPassives.pushPullCostMultiplier(true), attack.costMultiplier(), 1e-6);
        assertEquals(lunar, guard.costMultiplier(), 1e-6);
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: UNIT with `test --tests '*WaterAbilityIdsTest*' --tests '*WaterCastRulesTest*'`.
Expected: FAIL — compilation error, cannot find symbol `WaterAbilityIds` / `WaterCastRules`.

- [ ] **Step 3: Implement `WaterAbilityIds`**

```java
package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * The Phase 2 waterbending roster exactly as the architecture contract's "Ability ids" table
 * lists it: sixteen families, each a root (L tap / hold L), an R (MODIFIER chord) variant and a
 * shift (sneak chord) variant — bloodbending has no shift variant. Names are id paths without the
 * namespace, the same form {@code WaterProgression.NOVICE_FAMILIES} uses. Pure: no Minecraft types.
 */
public final class WaterAbilityIds {
    public static final String NAMESPACE = "avatarbending";

    public static final String WATER_BULLET_SNOWBALL = "water_bullet_snowball";
    public static final String WATER_WHIP_KICK = "water_whip_kick";
    public static final String WATER_RINGS_SUSPEND_RAIN = "water_rings_suspend_rain";
    public static final String PHASE_CHANGE = "phase_change";
    public static final String PHASE_CHANGE_COUNTER = "phase_change_counter";
    public static final String PLANTBENDING_LIQUIDS = "plantbending_liquids";
    public static final String BLOODBENDING = "bloodbending";

    /** One row of the contract table. {@code shift} is null only for bloodbending. */
    public record Family(int number, String root, MasteryTier tier, String modifier, String shift) {
        public List<String> names() {
            List<String> out = new ArrayList<>(3);
            out.add(root);
            out.add(modifier);
            if (shift != null) out.add(shift);
            return Collections.unmodifiableList(out);
        }
    }

    public static final List<Family> FAMILIES = List.of(
            new Family(1, "stream_the_water", MasteryTier.NOVICE, "stream_the_water_freeze", "stream_the_water_return"),
            new Family(2, "water_bullet", MasteryTier.NOVICE, "water_bullet_frozen", "water_bullet_snowball"),
            new Family(3, "water_whip", MasteryTier.NOVICE, "water_whip_ice", "water_whip_kick"),
            new Family(4, "water_shield", MasteryTier.NOVICE, "water_shield_ice_wall", "water_shield_sphere"),
            new Family(5, "ice_claws", MasteryTier.NOVICE, "ice_claws_darts", "ice_claws_gauntlet"),
            new Family(6, "water_cloak", MasteryTier.ADEPT, "water_cloak_octopus", "water_cloak_ice_spears"),
            new Family(7, "ice_spear", MasteryTier.ADEPT, "ice_spear_discs", "ice_spear_anchor"),
            new Family(8, "ice_prison", MasteryTier.ADEPT, "ice_prison_encase", "ice_prison_line"),
            new Family(9, "ice_sled", MasteryTier.ADEPT, "ice_sled_ramp", "ice_sled_mist_step"),
            new Family(10, "ice_breath", MasteryTier.ADEPT, "ice_breath_steam", "ice_breath_condense"),
            new Family(11, "water_spout", MasteryTier.ADEPT, "water_spout_drill", "water_spout_maelstrom"),
            new Family(12, "water_rings", MasteryTier.ADEPT, "water_rings_razor", "water_rings_suspend_rain"),
            new Family(13, "phase_change", MasteryTier.MASTER, "phase_change_counter", "phase_change_tunnel"),
            new Family(14, "healing", MasteryTier.MASTER, "healing_ally", "healing_cleanse"),
            new Family(15, "plantbending", MasteryTier.MASTER, "plantbending_drain", "plantbending_liquids"),
            new Family(16, "bloodbending", MasteryTier.MASTER, "bloodbending_marionette", null));

    /**
     * Casts that count as "the next offensive ability" for the push-and-pull passive (spec 2.1):
     * everything that strikes, binds or cuts. Shields and rings OPEN the window; mobility,
     * healing and phase change neither open nor consume it.
     */
    private static final Set<String> OFFENSIVE = Set.of(
            "water_bullet", "water_bullet_frozen", "water_bullet_snowball",
            "water_whip", "water_whip_ice", "water_whip_kick",
            "ice_claws", "ice_claws_darts",
            "water_cloak_octopus", "water_cloak_ice_spears",
            "ice_spear", "ice_spear_discs",
            "ice_prison", "ice_prison_encase", "ice_prison_line",
            "ice_breath",
            "water_spout_drill", "water_spout_maelstrom",
            "water_rings_razor",
            "plantbending", "bloodbending", "bloodbending_marionette");

    private WaterAbilityIds() {}

    public static String id(String name) { return NAMESPACE + ":" + name; }

    /** Strips a namespace if present: {@code avatarbending:ice_sled -> ice_sled}. */
    public static String name(String idOrName) {
        int colon = idOrName.indexOf(':');
        return colon < 0 ? idOrName : idOrName.substring(colon + 1);
    }

    public static Family familyOf(String idOrName) {
        String n = name(idOrName);
        for (Family f : FAMILIES) if (f.names().contains(n)) return f;
        throw new IllegalArgumentException("not a waterbending ability: " + idOrName);
    }

    public static List<String> allNames() {
        List<String> out = new ArrayList<>();
        for (Family f : FAMILIES) out.addAll(f.names());
        return Collections.unmodifiableList(out);
    }

    public static boolean isOffensive(String idOrName) { return OFFENSIVE.contains(name(idOrName)); }
}
```

- [ ] **Step 4: Implement `WaterCastRules`**

```java
package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceRules.SourceReport;

import java.util.EnumSet;
import java.util.Set;

/**
 * Every water-specific cast gate in one pure decision (water spec 2.1 and 2.3), evaluated by
 * {@code WaterCastGate} inside {@code AbilityCaster.tryCast} after the generic learned / cooldown /
 * element / tier checks and before chi is spent. Order is part of the contract:
 * <ol>
 *   <li><b>Lunar eclipse</b> (D8) or a koi-stripped bender (spec section 6): the moon's absence is
 *       a complete loss of waterbending — every variant of every family is refused.</li>
 *   <li><b>Arm dependence</b>: arm-bound benders keep only the lower-body and breath techniques
 *       ({@link WaterPassives#allowedWhileArmsBound}).</li>
 *   <li><b>Bloodbending</b> (2.3, P-7): the server flag, then full moon only.</li>
 *   <li>Variant needs: suspending rain needs rain; the snowball needs snow, ice or a cold biome.</li>
 *   <li><b>Water source proximity</b> ({@link WaterSourceRules#canDraw}); plantbending may draw on
 *       plants, bending liquids draws on the held potion/stew; phase change and bloodbending bend
 *       what is already there. When a water skin is the only source one charge is consumed.</li>
 *   <li><b>Cost</b>: the lunar multiplier (about 0.5 at a full-moon night) times the push-and-pull
 *       discount for an offensive cast while the window is open.</li>
 * </ol>
 */
public final class WaterCastRules {
    public static final String DENY_ECLIPSE = "message.avatarbending.water.eclipse";
    public static final String DENY_ARMS_BOUND = "message.avatarbending.water.arms_bound";
    public static final String DENY_NO_SOURCE = "message.avatarbending.water.no_source";
    public static final String DENY_BLOODBENDING_DISABLED = "message.avatarbending.water.bloodbending_disabled";
    public static final String DENY_NOT_FULL_MOON = "message.avatarbending.water.not_full_moon";
    public static final String DENY_NEEDS_RAIN = "message.avatarbending.water.needs_rain";
    public static final String DENY_NEEDS_SNOW = "message.avatarbending.water.needs_snow";
    public static final String DENY_NO_LIQUID = "message.avatarbending.water.no_liquid";

    public static final float MIN_COST_MULTIPLIER = 0.1f;
    public static final float MAX_COST_MULTIPLIER = 4f;

    private static final Set<String> SOURCE_FREE_FAMILIES = Set.of("phase_change", "bloodbending");
    private static final Set<String> CONDENSATION_FAMILIES = Set.of("ice_claws", "ice_breath");
    private static final Set<SourceKind> WORLD_SOURCES = EnumSet.of(SourceKind.WATER_SOURCE,
            SourceKind.FLOWING_WATER, SourceKind.ICE, SourceKind.SNOW, SourceKind.CAULDRON,
            SourceKind.RAIN);

    /**
     * @param abilityName         id path of the variant being cast, e.g. {@code water_whip_kick}
     * @param familyName          id path of its family root, e.g. {@code water_whip}
     * @param lunarCostMultiplier {@code WaterChiConditions.costMultiplier} for the caster now
     * @param pushPullOpen        the caster's push-and-pull window is open (spec 2.1)
     */
    public record Inputs(String abilityName, String familyName, boolean eclipse,
                         boolean eclipseStripped, boolean armsBound, SourceReport sources,
                         boolean coldBiome, boolean raining, boolean holdingBendableLiquid,
                         boolean bloodbendingEnabled, boolean fullMoonNight,
                         float lunarCostMultiplier, boolean pushPullOpen) {}

    public record Decision(boolean allowed, String denyKey, float costMultiplier,
                           boolean consumeSkinCharge) {
        static Decision deny(String key) { return new Decision(false, key, 1f, false); }
    }

    private WaterCastRules() {}

    public static Decision decide(Inputs in) {
        String name = in.abilityName();
        String family = in.familyName();
        Set<SourceKind> kinds = in.sources().kinds();

        if (in.eclipse() || in.eclipseStripped()) return Decision.deny(DENY_ECLIPSE);
        if (in.armsBound() && !WaterPassives.allowedWhileArmsBound(name)) {
            return Decision.deny(DENY_ARMS_BOUND);
        }
        if (WaterAbilityIds.BLOODBENDING.equals(family)) {
            if (!in.bloodbendingEnabled()) return Decision.deny(DENY_BLOODBENDING_DISABLED);
            if (!in.fullMoonNight()) return Decision.deny(DENY_NOT_FULL_MOON);
        }
        if (WaterAbilityIds.WATER_RINGS_SUSPEND_RAIN.equals(name) && !in.raining()) {
            return Decision.deny(DENY_NEEDS_RAIN);
        }
        if (WaterAbilityIds.WATER_BULLET_SNOWBALL.equals(name) && !in.coldBiome()
                && !kinds.contains(SourceKind.SNOW) && !kinds.contains(SourceKind.ICE)) {
            return Decision.deny(DENY_NEEDS_SNOW);
        }

        boolean consumeSkin = false;
        if (WaterAbilityIds.PLANTBENDING_LIQUIDS.equals(name)) {
            if (!in.holdingBendableLiquid()) return Decision.deny(DENY_NO_LIQUID);
        } else if (!SOURCE_FREE_FAMILIES.contains(family)) {
            boolean fromPlants = "plantbending".equals(family) && kinds.contains(SourceKind.PLANT);
            if (!fromPlants && !WaterSourceRules.canDraw(family, in.sources())) {
                return Decision.deny(DENY_NO_SOURCE);
            }
            consumeSkin = !fromPlants && !CONDENSATION_FAMILIES.contains(family)
                    && skinIsTheOnlySource(kinds);
        }

        float cost = in.lunarCostMultiplier();
        if (in.pushPullOpen() && WaterAbilityIds.isOffensive(name)) {
            cost *= WaterPassives.pushPullCostMultiplier(true);
        }
        cost = Math.max(MIN_COST_MULTIPLIER, Math.min(MAX_COST_MULTIPLIER, cost));
        return new Decision(true, "", cost, consumeSkin);
    }

    static boolean skinIsTheOnlySource(Set<SourceKind> kinds) {
        if (!kinds.contains(SourceKind.WATER_SKIN)) return false;
        for (SourceKind k : kinds) if (WORLD_SOURCES.contains(k)) return false;
        return true;
    }
}
```

- [ ] **Step 5: Run the tests**

Run: UNIT with `test --tests '*WaterAbilityIdsTest*' --tests '*WaterCastRulesTest*'`.
Expected: PASS, 19 tests (6 + 13). If `noSourceRefusesStreamButCondensationFeedsClawsAndBreath` or
`armsBoundRefusesArmBendingButNotKickSledOrBreath` fails, the cause is Plan A's argument form for
`canDraw` / `allowedWhileArmsBound` (full id vs name): apply the Task 1 reconciliation row (pass
`WaterAbilityIds.id(name)` instead of `name`) rather than a workaround.

- [ ] **Step 6: Prove the eclipse test can fail**

Temporarily change `if (in.eclipse() || in.eclipseStripped())` to `if (in.eclipseStripped())`.
Re-run. Expected RED: `lunarEclipseRefusesEveryVariantOfEveryFamily` fails with
`stream_the_water ==> expected: <false> but was: <true>`. Restore, re-run, GREEN. Report the red line.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterAbilityIds.java src/main/java/com/avatarbending/core/water/WaterCastRules.java src/test/java/com/avatarbending/core/water/WaterAbilityIdsTest.java src/test/java/com/avatarbending/core/water/WaterCastRulesTest.java
git commit -m "feat(water): roster table and pure cast-gate rules

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 3: `WaterDamage`, `WaterSoundCues`, and the water GameTest harness

- Amendment (Task 1): `WaterDamage` is correct as written (E1 identical).
- Amendment (Task 1, R-T1-5): `WaterGameTestSupport.caster` builds the player with `AbilityGameTestSupport.newNetworkedServerPlayer(h)` and then `moveTo(...)` (still never added to the level), so 1D's projectile containment is registered for it.
- Amendment (Task 1, R-T1-5): `water(...)` must follow `AbilityGameTestSupport.freshFireState`: `setTier(MASTER)`, `learn(rootId, WATER, MasteryTier.NOVICE)` for each family (fail the setup on any result other than `LEARNED`), `equip` the first family, then `setTier(tier)`. As written, learning a family above `tier` silently fails.
- Amendment (Task 1, R-T1-5): `cast(...)` equips the family root first: `state.equip(WaterAbilityIds.id(WaterAbilityIds.familyOf(name).root()));` then `AbilityCaster.tryCast(...)`. 1D's `CastRules.check` refuses `NOT_EQUIPPED` for any family that is not the equipped one (m7); `equip` returns false for an unlearned family, so "not learned" tests still refuse.
- Amendment (Task 1, R-T1-8): in `ordinaryDayTime/eclipseTime/fullMoonTime` replace `day % 100 != 0` with `Math.floorMod(day, 100) != 60` (1D's solar eclipse is day 60 of each 100). Use `LunarEclipseSchedule.isEclipse(t, WaterConfig.eclipsePeriod())`.
- Amendment (Task 1, R-T1-2): Plan B is absent, so `heroCuesResolveToPlanBWaterSounds` cannot pass. Do not add it now; add instead `unregisteredCueFallsBackToVanilla` (asserts `WaterSoundCues.resolve(Cue.RELEASE) == SoundEvents.PLAYER_SPLASH` while `avatarbending:water.release` is unregistered; break-to-red: return `null`/another event). The hero test moves to Plan B's acceptance. Step 7's GameTest count is "baseline 106 + 2".
- Amendment (Task 1): `en_us.json` currently ends with `"entity.avatarbending.fire_projectile": "Fireball"` - add the comma there.

1D Amendment 1 / ruling R-B established that bending damage must be its own data-driven damage type
(`FireDamage`, committed in `ea4e88c`, is the pattern — row E1). Water is not fire, and it is not
drowning or freezing either: **ruling R-D4** — `avatarbending:water_bending` joins **no** vanilla
damage-type tag. Justification, tag by tag (vanilla 1.20.1 tag files read from the client jar):
`is_drowning` (only `minecraft:drown`) makes `Player.isInvulnerableTo` consult the
`drowningDamage` game rule — a server that turns drowning off would switch water combat off;
`is_freezing` (only `minecraft:freeze`) consults `freezeDamage` and multiplies damage x5 against
`freeze_hurts_extra_types` — ice bending is blunt kinetic force, not frostbite (Ice Breath's cold is
applied as real freeze ticks, not as damage type); `is_projectile` would let Projectile Protection
and bow-specific rules treat a bent mass as an arrow; `is_fire` obviously not; `bypasses_armor`
not — a water blast is armour-mitigated like any blow. So: plain attributed damage, `exhaustion 0.1`,
scaling `when_caused_by_living_non_player`, exactly `fire_bending`'s shape minus the burning effect.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/WaterDamage.java`
- Create: `src/main/resources/data/avatarbending/damage_type/water_bending.json`
- Create: `src/main/java/com/avatarbending/ability/water/WaterSoundCues.java`
- Create: `src/main/java/com/avatarbending/gametest/water/WaterGameTestSupport.java`
- Create: `src/main/java/com/avatarbending/gametest/water/WaterDamageGameTests.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (append 3 death-message keys)

**Interfaces:**
- Consumes: E1 pattern (`FireDamage`), `LunarCalendar.moonPhase/isFullMoonNight`, `LunarEclipseSchedule.isEclipse`, `WaterAbilityIds` (Task 2), `AbilityCaster.tryCast` (E2), `BenderData.of` (1A)
- Produces: `WaterDamage.WATER_BENDING`, `WaterDamage.source(ServerLevel, @Nullable Entity, @Nullable Entity)`, `WaterDamage.source(ServerPlayer)`; `WaterSoundCues.Cue` (enum), `WaterSoundCues.play(ServerLevel, Vec3, Cue, float)`, `WaterSoundCues.resolve(Cue)`; `WaterGameTestSupport` (batches, time/weather/biome setters, `caster`, `water`, `cast`, `floor`, `pool`, `constructs`, `countBlocks`)

- [ ] **Step 1: Write the damage type JSON**

`src/main/resources/data/avatarbending/damage_type/water_bending.json`:
```json
{
  "exhaustion": 0.1,
  "message_id": "avatarbending.water_bending",
  "scaling": "when_caused_by_living_non_player"
}
```

- [ ] **Step 2: Implement `WaterDamage` (mirrors 1D's `FireDamage.source`, row E1)**

```java
package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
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
 * The one damage helper every waterbending ability and construct uses — the water counterpart of
 * Plan 1D's {@code FireDamage} (Amendment 1, ruling R-B), built the same way.
 *
 * <p>{@code avatarbending:water_bending} ({@code data/avatarbending/damage_type/water_bending.json})
 * deliberately joins no vanilla damage-type tag (ruling R-D4): not {@code is_drowning} (the
 * drowningDamage game rule would switch water combat off), not {@code is_freezing} (the
 * freezeDamage game rule, x5 against blazes), not {@code is_projectile}, not {@code is_fire}.
 * Ice constructs use the same type: a flung ice slug is kinetic force, and Ice Breath's cold is
 * applied as real freeze ticks rather than as a damage type.
 *
 * <p>Death messages: {@code death.attack.avatarbending.water_bending} (+ {@code .player},
 * {@code .item}) — same key semantics 1D's F1 report verified for {@code fire_bending}. Always
 * pass the bender as the causing entity.
 */
public final class WaterDamage {
    public static final ResourceKey<DamageType> WATER_BENDING = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "water_bending"));

    private WaterDamage() {}

    /**
     * @param direct  the entity that physically struck (a construct, or the bender for a melee lash)
     * @param causing the bender responsible — pass it whenever one exists
     */
    public static DamageSource source(ServerLevel level, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(WATER_BENDING), direct, causing);
    }

    /** Dealt directly by {@code caster} (direct = causing = caster). */
    public static DamageSource source(ServerPlayer caster) {
        return source(caster.serverLevel(), caster, caster);
    }
}
```

- [ ] **Step 3: Append the death messages to `en_us.json`**

Add before the closing brace (keep the file one valid JSON object; add a comma to the previous last line):
```json
  "death.attack.avatarbending.water_bending": "%1$s was struck down by %2$s's waterbending",
  "death.attack.avatarbending.water_bending.player": "%1$s was struck down by waterbending while fighting %2$s",
  "death.attack.avatarbending.water_bending.item": "%1$s was struck down by %2$s's waterbending using %3$s"
```

- [ ] **Step 4: Implement `WaterSoundCues` (master spec 10.1: play Plan B's events, never generate)**

```java
package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.EnumSet;
import java.util.Set;

/**
 * Plays the {@code avatarbending:water.*} sound events Plan B registered in {@code WaterSounds}
 * (Tier-3 hero cues per ruling P-9, Tier-1/2 composites for the rest). Looked up by id, not by
 * {@code WaterSounds} field, so this compiles independently of Plan B's field names; a cue Plan B
 * did not register falls back to the retuned vanilla event named here and is logged ONCE at error
 * level (CONTROLLER_RULES: silent degradation is how features ship inert). Spec section 7: water
 * swells (draw, release surge), ice is its own palette (the freeze crackle on every R press).
 */
public final class WaterSoundCues {
    /** The seven ability hero cues of ruling P-9 (full_moon belongs to Plan A's LunarEvents). */
    static final Set<String> HERO = Set.of("water.release", "water.ice_freeze", "water.whip",
            "water.ice_breath", "water.spout_loop", "water.healing", "water.bloodbending");

    public enum Cue {
        DRAW("water.draw", SoundEvents.BUCKET_FILL, 0.8f),
        RELEASE("water.release", SoundEvents.PLAYER_SPLASH, 1.0f),
        IMPACT("water.impact", SoundEvents.PLAYER_SPLASH, 1.4f),
        ICE_FREEZE("water.ice_freeze", SoundEvents.GLASS_PLACE, 1.6f),
        ICE_SHATTER("water.ice_shatter", SoundEvents.GLASS_BREAK, 1.2f),
        CREEPING_ICE("water.creeping_ice", SoundEvents.POWDER_SNOW_STEP, 1.5f),
        WHIP("water.whip", SoundEvents.BOAT_PADDLE_WATER, 1.3f),
        ICE_BREATH("water.ice_breath", SoundEvents.PLAYER_HURT_FREEZE, 0.7f),
        SPOUT_LOOP("water.spout_loop", SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 0.8f),
        SLED("water.sled", SoundEvents.HONEY_BLOCK_SLIDE, 1.4f),
        STEAM("water.steam", SoundEvents.FIRE_EXTINGUISH, 0.8f),
        PLANT("water.plant", SoundEvents.VINE_BREAK, 0.8f),
        HEALING("water.healing", SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f),
        BLOODBENDING("water.bloodbending", SoundEvents.WARDEN_HEARTBEAT, 0.8f);

        public final String path;
        final SoundEvent fallback;
        final float fallbackPitch;

        Cue(String path, SoundEvent fallback, float fallbackPitch) {
            this.path = path;
            this.fallback = fallback;
            this.fallbackPitch = fallbackPitch;
        }

        public ResourceLocation id() { return new ResourceLocation(AvatarBending.MODID, path); }

        public boolean hero() { return HERO.contains(path); }
    }

    private static final Set<Cue> LOGGED = EnumSet.noneOf(Cue.class);

    private WaterSoundCues() {}

    public static SoundEvent resolve(Cue cue) {
        if (ForgeRegistries.SOUND_EVENTS.containsKey(cue.id())) {
            SoundEvent registered = ForgeRegistries.SOUND_EVENTS.getValue(cue.id());
            if (registered != null) return registered;
        }
        synchronized (LOGGED) {
            if (LOGGED.add(cue)) {
                AvatarBending.LOGGER.error("Water sound event {} is not registered (Plan B WaterSounds); "
                        + "falling back to {}", cue.id(), cue.fallback.getLocation());
            }
        }
        return cue.fallback;
    }

    public static void play(ServerLevel level, Vec3 at, Cue cue, float volume) {
        SoundEvent event = resolve(cue);
        float pitch = event == cue.fallback ? cue.fallbackPitch : 1f;
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, pitch);
    }
}
```

- [ ] **Step 5: Implement the harness `WaterGameTestSupport`**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.server.AbilityCaster;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Shared harness for every water GameTest (ruling R-D11). Casters are real {@link ServerPlayer}s
 * built outside {@code PlayerList#placeNewPlayer} (see {@code FireFistsGameTests}' javadoc) but
 * with a channel-less {@link Connection} wired on, exactly as {@code ScrollAndEquipGameTests}
 * does, so VFX, sounds, chat denials and effect packets queue instead of NPEing. They are NOT
 * added to the level (a player added to the level outlives the test: the GameTest cleaner never
 * kills players). Every cast goes through {@link AbilityCaster#tryCast} — the exact server path
 * {@code CUseAbilityPacket} uses (1D ruling R-CAST) — so gates, cost and cooldown are real.
 *
 * <p><b>Batches (ruling R-D6).</b> Day time, weather and the bloodbending config are
 * level-global. Vanilla runs GameTest batches one after another, so each water test declares the
 * batch whose conditions it needs and sets them at its start; all tests of a batch set the same
 * values. No water test runs in the default batch, so fire tests never see these changes
 * mid-batch. Chosen days are never a multiple of 100, so they are never 1D's solar-eclipse day.
 */
public final class WaterGameTestSupport {
    public static final String TEMPLATE = "empty";
    public static final String BATCH = "water";
    public static final String BATCH_ECLIPSE = "water_eclipse";
    public static final String BATCH_FULL_MOON = "water_full_moon";
    public static final String BATCH_BLOOD_OFF = "water_bloodbending_off";
    public static final String BATCH_RAIN = "water_rain";

    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private WaterGameTestSupport() {}

    // ---------------------------------------------------------------- time and weather

    public static void ordinaryDay(GameTestHelper h) { weather(h, false); h.getLevel().setDayTime(ordinaryDayTime()); }
    public static void rainyDay(GameTestHelper h) { weather(h, true); h.getLevel().setDayTime(ordinaryDayTime()); }
    public static void eclipseNight(GameTestHelper h) { weather(h, false); h.getLevel().setDayTime(eclipseTime()); }
    public static void fullMoonNight(GameTestHelper h) { weather(h, false); h.getLevel().setDayTime(fullMoonTime()); }

    /** Mid-morning of a day that is not a full moon, not an eclipse and not a fire eclipse day. */
    public static long ordinaryDayTime() {
        for (long day = 1; day < 10_000; day++) {
            long t = day * 24000L + 1000L;
            if (day % 100 != 0 && LunarCalendar.moonPhase(t) != 0 && !LunarEclipseSchedule.isEclipse(t)) return t;
        }
        throw new IllegalStateException("no ordinary day found");
    }

    public static long eclipseTime() {
        for (long day = 1; day < 10_000; day++) {
            long t = day * 24000L + 18000L;
            if (day % 100 != 0 && LunarEclipseSchedule.isEclipse(t)) return t;
        }
        throw new IllegalStateException("no lunar eclipse within 10000 days");
    }

    public static long fullMoonTime() {
        for (long day = 1; day < 10_000; day++) {
            long t = day * 24000L + 18000L;
            if (day % 100 != 0 && LunarCalendar.isFullMoonNight(t) && !LunarEclipseSchedule.isEclipse(t)) return t;
        }
        throw new IllegalStateException("no plain full moon within 10000 days");
    }

    /**
     * Sets the weather AND the current rain level: {@code Level.isRaining()} is
     * {@code getRainLevel(1) > 0.2}, and the level only ramps 0.01 per tick toward the new weather,
     * so without {@code setRainLevel} a test would see the old weather for ~20 ticks.
     */
    private static void weather(GameTestHelper h, boolean rain) {
        h.getLevel().setWeatherParameters(rain ? 0 : 24000, rain ? 24000 : 0, rain, false);
        h.getLevel().setRainLevel(rain ? 1f : 0f);
        h.getLevel().setThunderLevel(0f);
    }

    /**
     * Sets the biome of the inner box [4..11] x [0..4] x [4..7] (relative) with vanilla
     * {@code /fillbiome}. Biomes are stored per 4x4x4 cell, so the box is kept 4 blocks inside the
     * 16x6x12 test volume and cannot recolour a neighbouring test.
     */
    public static void setInnerBiome(GameTestHelper h, String biomeId) {
        BlockPos a = h.absolutePos(new BlockPos(4, 0, 4));
        BlockPos b = h.absolutePos(new BlockPos(11, 4, 7));
        MinecraftServer server = h.getLevel().getServer();
        int ok = server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                "fillbiome " + a.getX() + " " + a.getY() + " " + a.getZ() + " "
                        + b.getX() + " " + b.getY() + " " + b.getZ() + " " + biomeId);
        h.assertTrue(ok > 0, "setup: /fillbiome " + biomeId + " must succeed");
    }

    // ---------------------------------------------------------------- terrain

    public static void floor(GameTestHelper h, Block block) {
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) h.setBlock(x, 0, z, block);
    }

    /** Water sources at y=1 over [x0..x1] x [z0..z1], ringed by stone at y=1 so nothing flows. */
    public static void pool(GameTestHelper h, int x0, int z0, int x1, int z1) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean inside = x >= x0 && x <= x1 && z >= z0 && z <= z1;
                if (x < 0 || z < 0 || x >= WIDTH || z >= DEPTH) continue;
                h.setBlock(x, 1, z, inside ? Blocks.WATER : Blocks.STONE);
            }
        }
    }

    public static int countBlocks(GameTestHelper h, Block block, BlockPos from, BlockPos to) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(from, to)) if (h.getBlockState(p).is(block)) n++;
        return n;
    }

    // ---------------------------------------------------------------- casters

    /** A channel-less networked ServerPlayer standing at block (x, y, z) facing yaw/pitch. */
    public static ServerPlayer caster(GameTestHelper h, int x, int y, int z, float yaw, float pitch) {
        Abilities.bootstrap();
        ServerLevel level = h.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "water-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        Vec3 abs = h.absoluteVec(new Vec3(x + 0.5, y, z + 0.5));
        player.moveTo(abs.x, abs.y, abs.z, yaw, pitch);
        return player;
    }

    /**
     * Turns the player's OWN capability into a water bender at {@code tier} with the given family
     * roots learned (learning teaches the family, 1D R-INPUT) and returns that live state, so
     * everything that reads {@code BenderData.of(player)} sees the same state the cast uses.
     */
    public static BenderState water(ServerPlayer player, MasteryTier tier, String... familyNames) {
        BenderState state = BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached")).state();
        state.forceElement(Element.WATER);
        state.setTier(tier);
        for (String family : familyNames) {
            state.learn(WaterAbilityIds.id(family), Element.WATER, WaterAbilityIds.familyOf(family).tier());
        }
        return state;
    }

    /** Casts {@code avatarbending:<name>} through the shared server path. */
    public static boolean cast(ServerPlayer player, BenderState state, String name, float charge) {
        return AbilityCaster.tryCast(player, state, WaterAbilityIds.id(name), charge);
    }

    /** Entities of {@code type} anywhere inside this test's volume. */
    public static <T extends Entity> List<T> inTest(GameTestHelper h, Class<T> type) {
        BlockPos a = h.absolutePos(new BlockPos(0, 0, 0));
        BlockPos b = h.absolutePos(new BlockPos(WIDTH, 6, DEPTH));
        AABB box = new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), b.getY(), Math.max(a.getZ(), b.getZ()));
        return h.getLevel().getEntitiesOfClass(type, box, e -> e.isAlive());
    }
}
```

- [ ] **Step 6: Write the GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.WaterDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** R-D4: water bending damage is its own type — not fire, not drowning, not freezing. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterDamageGameTests {
    private WaterDamageGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterBendingDamageIsItsOwnTypeAndIgnoresFireResistance(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        zombie.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200));
        float before = zombie.getHealth();

        boolean hurt = zombie.hurt(WaterDamage.source(caster), 4f);

        h.assertTrue(hurt && zombie.getHealth() < before,
                "water must hurt a fire-resistant zombie (" + before + " -> " + zombie.getHealth() + ")");
        DamageSource s = zombie.getLastDamageSource();
        h.assertTrue(s != null && s.is(WaterDamage.WATER_BENDING),
                "recorded source must be avatarbending:water_bending, got " + (s == null ? "null" : s.type().msgId()));
        h.assertFalse(s.is(DamageTypeTags.IS_FIRE), "water bending must not be in is_fire");
        h.assertFalse(s.is(DamageTypeTags.IS_DROWNING), "water bending must not be in is_drowning");
        h.assertFalse(s.is(DamageTypeTags.IS_FREEZING), "water bending must not be in is_freezing");
        h.assertFalse(s.is(DamageTypeTags.IS_PROJECTILE), "water bending must not be in is_projectile");
        h.assertTrue(s.getEntity() == caster, "the bender must be the causing entity");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heroCuesResolveToPlanBWaterSounds(GameTestHelper h) {
        for (WaterSoundCues.Cue cue : WaterSoundCues.Cue.values()) {
            if (!cue.hero()) continue;
            SoundEvent e = WaterSoundCues.resolve(cue);
            h.assertTrue(e.getLocation().getNamespace().equals(AvatarBending.MODID),
                    "hero cue " + cue.id() + " must be registered by Plan B, resolved to " + e.getLocation());
        }
        h.succeed();
    }
}
```

- [ ] **Step 7: Run and see it pass; prove it can fail**

Run BUILD, then GAMETEST. Expected: `All N required tests passed` (N = Task 1 baseline + 2).
Break-to-red: temporarily make `WaterDamage.source(ServerPlayer)` return
`caster.serverLevel().damageSources().drown()`. Run GAMETEST. Expected RED:
`waterbendingdamageisitsowntypeandignoresfireresistance failed! recorded source must be avatarbending:water_bending, got drown`.
Restore, GAMETEST green. For the sound test: temporarily change `RELEASE`'s path to
`"water.release_x"`; expected RED `hero cue avatarbending:water.release_x must be registered by Plan B`
(it also logs the error line once — confirm it appears in `d-gametest.log`). Restore.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/WaterDamage.java src/main/resources/data/avatarbending/damage_type/water_bending.json src/main/java/com/avatarbending/ability/water/WaterSoundCues.java src/main/java/com/avatarbending/gametest/water/WaterGameTestSupport.java src/main/java/com/avatarbending/gametest/water/WaterDamageGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(water): water_bending damage type, sound cue lookup, water GameTest harness

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 4: `WaterWorldEdit` on 1D's corrected routine, and restart-safe ice melting (D2)

- Amendment (Task 1, E8): widen ONLY the two modifiers in `primitive/FireWorldEdit.java` (`private static boolean place(` ~line 217, `private static boolean breakBlock(` ~line 267) to `public`. The real signatures are `place(ServerLevel, ServerPlayer actor, BlockPos, Direction face, BlockState state, BlockEditBudget)` (face BEFORE state) and `breakBlock(ServerLevel, ServerPlayer actor, BlockPos, BlockState state, BlockEditBudget)` (the CURRENT state, no face). Rewrite every call in `WaterWorldEdit`: `FireWorldEdit.place(level, actor, pos, X, face, budget)` -> `FireWorldEdit.place(level, actor, pos, face, X, budget)`; `FireWorldEdit.breakBlock(level, actor, pos, budget)` -> `FireWorldEdit.breakBlock(level, actor, pos, level.getBlockState(pos), budget)`. Pre-checks use the public `FireWorldEdit.canEdit(level, pos)`. Drop suppression (R-NODROP, pos +/-1) and the "vetoed edit is not refunded" budget rule come with the routine; do not re-implement them. Melting ice in an ultrawarm dimension: `FireWorldEdit.meltIce` already evaporates through the break routine.
- Amendment (Task 1): `budget(...)` uses `WaterConfig.maxWaterEditsPerCast()` (safe before the config loads), not `MAX_WATER_EDITS_PER_CAST.get()`. Plan A carry: `LAY_SNOW` needs a cold-biome gate in the caller.
- Amendment (Task 1, R-T1-2): Plan C is absent. Create `src/main/java/com/avatarbending/block/water/WaterBendingTarget.java` in this task, verbatim from the architecture contract: `public interface WaterBendingTarget { void onWaterBending(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase); }` (Plan C implements it later and must not recreate it). The GameTest `waterBendingTargetIsNotifiedNotEdited` needs a registered implementing block, so it is deferred to Plan C; ledger it.

Master spec 5.4, water row: "picks up and places real water source blocks; freezes water to ice and
ice back to water; waterlogs blocks; extinguishes fire; hydrates farmland and turns dirt to mud; lays
snow in cold biomes; plantbending grows and drains real plants, leaving them withered". Plan A's
pure `WaterEditRules` decides the action for each block class; this task performs it through 1D's
corrected place/break routine (row E8, Amendment 3, ruling R-FWE) so every edit is snapshot → set →
place event with the bender as actor → restore on veto, with the real hit face, a per-cast budget,
the unbendable list, no block entities and no drops. Plan C's `WaterBendingTarget` blocks are
notified instead of edited.

**D2 melt (ruling R-D3):** placed ice melts back to exactly what it replaced — a water source
if it froze one, otherwise air — after `min(MeltTimer.meltTicks(biome temperature, packed),
PhaseChangeRules.Freeze.lifetimeTicks, ability cap)` ticks. The due times live in a `SavedData`
(`avatarbending_ice_melt`), so a restart or `/stop` never strands ice: overdue entries melt on the
first pass after load, entries in unloaded chunks wait 200 ticks and retry. Melting is a natural
process like vanilla ice melting, so it posts no block event (the placement it undoes already did);
if a player replaced the ice meanwhile, nothing happens.

**Files:**
- Modify (if still private — row E8): `src/main/java/com/avatarbending/primitive/FireWorldEdit.java`
- Create: `src/main/java/com/avatarbending/core/water/MeltQueue.java`
- Create: `src/main/java/com/avatarbending/core/water/IceMeltData.java`
- Create: `src/main/java/com/avatarbending/core/water/IceMeltTicker.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterWorldEdit.java`
- Test: `src/test/java/com/avatarbending/core/water/MeltQueueTest.java`
- Test: `src/test/java/com/avatarbending/core/water/IceMeltDataTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterWorldEditGameTests.java`

**Interfaces:**
- Consumes: E7 `BlockEditBudget`, E8 `FireWorldEdit.place/breakBlock`, E9 `Targeting.lookBlock`; Plan A `WaterEditRules`, `MeltTimer.meltTicks`, `PhaseChangeRules.Freeze/freezeFor`, `WaterPhase`, `WaterConfig.MAX_WATER_EDITS_PER_CAST`; Plan C `WaterBendingTarget.onWaterBending`
- Produces: `MeltQueue` (`Entry(long pos, long dueTick, boolean revertToWater)`, `schedule`, `cancel`, `isScheduled`, `pollDue(long now, int max)`, `size`, `entries`); `IceMeltData.get(ServerLevel)`, `load(CompoundTag)`, `schedule(BlockPos, long, boolean)`, `cancel(BlockPos)`, `isScheduled(BlockPos)`, `pollDue`, `queue()`; `IceMeltTicker.PERIOD_TICKS`; `WaterWorldEdit.budget(int)`, `classify`, `coldAt`, `temperatureAt`, `notifyTarget`, `notifyTargetInSight`, `applyWater`, `freeze`, `melt`, `drawSource`, `placeWater`, `placeIce`, `meltDelay`, `evaporate`, `drillBreak`, `shatterBrittle`, `wither`, `grow`, `splash`, `NO_CAP`

- [ ] **Step 1: Widen 1D's routine if it is still private (row E8, ruling R-D9)**

If the Task 1 grep showed `private static boolean place(` / `private static boolean breakBlock(`
in `primitive/FireWorldEdit.java`, change ONLY those two modifiers to `public`:
```java
    public static boolean place(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockState state,
                                Direction face, BlockEditBudget budget) {
```
```java
    public static boolean breakBlock(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
```
Ledger: `Task D4: engine touch — FireWorldEdit.place/breakBlock private -> public (visibility only), so WaterWorldEdit reuses the one corrected routine (R-D9)`.
If 1D already exposes the routine under another public name, use that name everywhere below instead.

- [ ] **Step 2: Write the failing unit tests**

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MeltQueueTest {
    @Test
    void dueEntriesComeOutInDueOrderAndOnlyWhenDue() {
        MeltQueue q = new MeltQueue();
        q.schedule(1L, 300L, false);
        q.schedule(2L, 100L, true);
        q.schedule(3L, 200L, false);
        assertTrue(q.pollDue(99L, 10).isEmpty());
        List<MeltQueue.Entry> due = q.pollDue(250L, 10);
        assertEquals(List.of(2L, 3L), due.stream().map(MeltQueue.Entry::pos).toList());
        assertTrue(due.get(0).revertToWater());
        assertEquals(1, q.size());
    }

    @Test
    void reschedulingAPositionReplacesTheOldEntry() {
        MeltQueue q = new MeltQueue();
        q.schedule(7L, 100L, false);
        q.schedule(7L, 500L, true);
        assertTrue(q.pollDue(200L, 10).isEmpty(), "the stale 100-tick entry must not fire");
        List<MeltQueue.Entry> due = q.pollDue(500L, 10);
        assertEquals(1, due.size());
        assertTrue(due.get(0).revertToWater());
    }

    @Test
    void cancelRemovesAndMaxBoundsOnePass() {
        MeltQueue q = new MeltQueue();
        for (long p = 0; p < 10; p++) q.schedule(p, 10L, false);
        assertTrue(q.cancel(3L));
        assertFalse(q.isScheduled(3L));
        assertEquals(4, q.pollDue(10L, 4).size());
        assertEquals(5, q.size());
        assertEquals(5, q.pollDue(10L, 100).size());
        assertEquals(0, q.size());
    }
}
```

```java
package com.avatarbending.core.water;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** D2: scheduled melts survive a save/load (restart). */
class IceMeltDataTest {
    @Test
    void saveThenLoadKeepsEveryEntry() {
        IceMeltData data = new IceMeltData();
        data.queue().schedule(123456789L, 4000L, true);
        data.queue().schedule(-42L, 9000L, false);

        IceMeltData loaded = IceMeltData.load(data.save(new CompoundTag()));

        assertEquals(2, loaded.queue().size());
        assertTrue(loaded.queue().isScheduled(123456789L));
        MeltQueue.Entry water = loaded.queue().pollDue(4000L, 10).get(0);
        assertEquals(123456789L, water.pos());
        assertEquals(4000L, water.dueTick());
        assertTrue(water.revertToWater());
        assertFalse(loaded.queue().pollDue(9000L, 10).get(0).revertToWater());
    }
}
```

- [ ] **Step 3: Run them to make sure they fail**

Run: UNIT with `test --tests '*MeltQueueTest*' --tests '*IceMeltDataTest*'`.
Expected: FAIL — cannot find symbol `MeltQueue` / `IceMeltData`.

- [ ] **Step 4: Implement `MeltQueue` (pure)**

```java
package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Due-time queue of placed ice (D2). One live entry per block position (packed as
 * {@code BlockPos.asLong}); re-scheduling a position replaces its entry and the stale heap node is
 * skipped when it surfaces. Pure: no Minecraft types, so the ordering rules are unit tested.
 */
public final class MeltQueue {
    /** @param revertToWater true when the ice froze a water source and must melt back to one */
    public record Entry(long pos, long dueTick, boolean revertToWater) {}

    private final Map<Long, Entry> byPos = new HashMap<>();
    private final PriorityQueue<Entry> byDue = new PriorityQueue<>(Comparator.comparingLong(Entry::dueTick));

    public void schedule(long pos, long dueTick, boolean revertToWater) {
        Entry e = new Entry(pos, dueTick, revertToWater);
        byPos.put(pos, e);
        byDue.add(e);
    }

    public boolean cancel(long pos) { return byPos.remove(pos) != null; }

    public boolean isScheduled(long pos) { return byPos.containsKey(pos); }

    /** Removes and returns at most {@code max} live entries whose due tick is at or before {@code now}. */
    public List<Entry> pollDue(long now, int max) {
        List<Entry> out = new ArrayList<>();
        while (out.size() < max && !byDue.isEmpty() && byDue.peek().dueTick() <= now) {
            Entry e = byDue.poll();
            if (byPos.get(e.pos()) == e) {
                byPos.remove(e.pos());
                out.add(e);
            }
        }
        return out;
    }

    public int size() { return byPos.size(); }

    public List<Entry> entries() { return new ArrayList<>(byPos.values()); }
}
```

- [ ] **Step 5: Implement `IceMeltData`**

```java
package com.avatarbending.core.water;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.List;

/**
 * Per-dimension {@link SavedData} holding every scheduled melt (D2, ruling R-D3), so placed ice
 * melts back even across a restart. Obtained through
 * {@code DimensionDataStorage.computeIfAbsent(load, create, name)} — 1.20.1 has no
 * {@code SavedData.Factory} (CONTROLLER_RULES known fact).
 */
public final class IceMeltData extends SavedData {
    public static final String NAME = "avatarbending_ice_melt";

    private final MeltQueue queue = new MeltQueue();

    public static IceMeltData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(IceMeltData::load, IceMeltData::new, NAME);
    }

    public static IceMeltData load(CompoundTag tag) {
        IceMeltData data = new IceMeltData();
        ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            data.queue.schedule(e.getLong("Pos"), e.getLong("Due"), e.getBoolean("Water"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (MeltQueue.Entry entry : queue.entries()) {
            CompoundTag e = new CompoundTag();
            e.putLong("Pos", entry.pos());
            e.putLong("Due", entry.dueTick());
            e.putBoolean("Water", entry.revertToWater());
            list.add(e);
        }
        tag.put("Entries", list);
        return tag;
    }

    public void schedule(BlockPos pos, long dueTick, boolean revertToWater) {
        queue.schedule(pos.asLong(), dueTick, revertToWater);
        setDirty();
    }

    public void cancel(BlockPos pos) {
        if (queue.cancel(pos.asLong())) setDirty();
    }

    public boolean isScheduled(BlockPos pos) { return queue.isScheduled(pos.asLong()); }

    public List<MeltQueue.Entry> pollDue(long now, int max) {
        List<MeltQueue.Entry> due = queue.pollDue(now, max);
        if (!due.isEmpty()) setDirty();
        return due;
    }

    public MeltQueue queue() { return queue; }
}
```

- [ ] **Step 6: Run the unit tests**

Run: UNIT with `test --tests '*MeltQueueTest*' --tests '*IceMeltDataTest*'`. Expected: PASS, 4 tests.
Break-to-red: in `MeltQueue.pollDue` delete the `if (byPos.get(e.pos()) == e)` guard (always add).
Expected RED: `reschedulingAPositionReplacesTheOldEntry` — `the stale 100-tick entry must not fire`.
Restore, GREEN.

- [ ] **Step 7: Implement `IceMeltTicker`**

```java
package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * Melts due bent ice back to what it replaced (D2, ruling R-D3). Runs every
 * {@link #PERIOD_TICKS} server ticks per dimension, at most {@link #MAX_PER_PASS} blocks a pass.
 * No block event is posted: melting is a natural process (vanilla ice melting posts none) that
 * undoes an edit which already passed the place event. Ice that is no longer there (mined,
 * replaced) is simply forgotten.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class IceMeltTicker {
    public static final int PERIOD_TICKS = 10;
    public static final int MAX_PER_PASS = 64;
    public static final int UNLOADED_RETRY_TICKS = 200;

    private IceMeltTicker() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.level instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (now % PERIOD_TICKS != 0) return;
        IceMeltData data = IceMeltData.get(level);
        for (MeltQueue.Entry entry : data.pollDue(now, MAX_PER_PASS)) melt(level, data, entry, now);
    }

    static void melt(ServerLevel level, IceMeltData data, MeltQueue.Entry entry, long now) {
        BlockPos pos = BlockPos.of(entry.pos());
        if (!level.isLoaded(pos)) {
            data.schedule(pos, now + UNLOADED_RETRY_TICKS, entry.revertToWater());
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.ICE) && !state.is(Blocks.PACKED_ICE)) return;
        BlockState result = entry.revertToWater() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        level.setBlock(pos, result, Block.UPDATE_ALL);
    }
}
```

- [ ] **Step 8: Implement `WaterWorldEdit`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.block.water.WaterBendingTarget;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.MeltTimer;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterEditRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Master spec 5.4, water row, for every water ability. Plan A's pure {@link WaterEditRules}
 * decides WHAT happens to each class of block; this class performs it through Plan 1D's corrected
 * routine {@link FireWorldEdit#place} / {@link FireWorldEdit#breakBlock} (Amendment 3, ruling
 * R-FWE: snapshot, set, place event with the bender as actor, restore on veto; BreakEvent before
 * removal; block entities and the unbendable list skipped; no drops), inside a per-cast
 * {@link BlockEditBudget} capped by {@code WaterConfig.MAX_WATER_EDITS_PER_CAST}. Blocks that
 * implement Plan C's {@link WaterBendingTarget} (the canal lock stone) are notified instead of
 * edited. Ice placed here is scheduled to melt back (D2, {@link IceMeltData}).
 */
public final class WaterWorldEdit {
    /** Reach within which a cast "at" a WaterBendingTarget notifies it (ruling R-D12). */
    public static final int TARGET_REACH = 16;
    /** No ability-specific lifetime cap for placed ice. */
    public static final int NO_CAP = Integer.MAX_VALUE;
    /** Hardest block the water drill bores (deepslate is 3.0; obsidian is unbendable anyway). */
    public static final float DRILL_MAX_HARDNESS = 3.0f;
    /** Softest-class blocks an ice construct shatters on impact (glass 0.3, leaves 0.2). */
    public static final float BRITTLE_MAX_HARDNESS = 0.6f;

    private WaterWorldEdit() {}

    public static BlockEditBudget budget(int abilityCap) {
        return new BlockEditBudget(Math.min(abilityCap, WaterConfig.MAX_WATER_EDITS_PER_CAST.get()));
    }

    public static boolean coldAt(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().coldEnoughToSnow(pos);
    }

    public static float temperatureAt(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().getBaseTemperature();
    }

    public static WaterEditRules.Target classify(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.is(BlockTags.FIRE)) return WaterEditRules.Target.FIRE;
        if (s.is(Blocks.FARMLAND)) return WaterEditRules.Target.FARMLAND;
        if (s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.ROOTED_DIRT)) return WaterEditRules.Target.DIRT;
        if (s.is(Blocks.WATER) && s.getFluidState().isSource()) return WaterEditRules.Target.WATER_SOURCE;
        if (s.is(BlockTags.ICE)) return WaterEditRules.Target.ICE;
        if (s.hasProperty(BlockStateProperties.WATERLOGGED) && !s.getValue(BlockStateProperties.WATERLOGGED)) {
            return WaterEditRules.Target.WATERLOGGABLE;
        }
        if (s.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, pos)) return WaterEditRules.Target.SNOW_LAYER_SPOT;
        return WaterEditRules.Target.OTHER;
    }

    /** Plan C's seam: a {@link WaterBendingTarget} is told it was bent, and is not edited. */
    public static boolean notifyTarget(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase) {
        if (level.getBlockState(pos).getBlock() instanceof WaterBendingTarget target) {
            target.onWaterBending(level, pos, bender, phase);
            return true;
        }
        return false;
    }

    /** Every water cast aimed at a WaterBendingTarget within reach notifies it (R-D12). */
    public static void notifyTargetInSight(ServerPlayer bender, WaterPhase phase) {
        BlockHitResult hit = Targeting.lookBlock(bender, TARGET_REACH);
        if (hit.getType() == HitResult.Type.BLOCK) notifyTarget(bender.serverLevel(), hit.getBlockPos(), bender, phase);
    }

    /** Liquid water arrives at {@code pos}: extinguish, hydrate, mud, waterlog, or (cold) snow/freeze. */
    public static boolean applyWater(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                     BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        if (notifyTarget(level, pos, actor, WaterPhase.LIQUID)) return true;
        WaterEditRules.Action action = WaterEditRules.onWater(classify(level, pos), coldAt(level, pos));
        return perform(level, actor, pos, face, budget, action, freeze);
    }

    /** Freezing reaches {@code pos} (R press, ice breath, creeping ice). */
    public static boolean freeze(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                 BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        if (notifyTarget(level, pos, actor, WaterPhase.ICE)) return true;
        return perform(level, actor, pos, face, budget, WaterEditRules.onFreeze(classify(level, pos)), freeze);
    }

    /** Warmth / phase change reaches {@code pos}: ice back to water. */
    public static boolean melt(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                               BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        if (notifyTarget(level, pos, actor, WaterPhase.LIQUID)) return true;
        return perform(level, actor, pos, face, budget, WaterEditRules.onMelt(classify(level, pos)), freeze);
    }

    private static boolean perform(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                   BlockEditBudget budget, WaterEditRules.Action action,
                                   PhaseChangeRules.Freeze freeze) {
        BlockState s = level.getBlockState(pos);
        switch (action) {
            case EXTINGUISH: return FireWorldEdit.breakBlock(level, actor, pos, budget);
            case HYDRATE: return FireWorldEdit.place(level, actor, pos,
                    s.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), face, budget);
            case MUD: return FireWorldEdit.place(level, actor, pos, Blocks.MUD.defaultBlockState(), face, budget);
            case FREEZE: return placeIce(level, actor, pos, face, budget, freeze, false, NO_CAP);
            case MELT: {
                boolean ok = FireWorldEdit.place(level, actor, pos, Blocks.WATER.defaultBlockState(), face, budget);
                if (ok) IceMeltData.get(level).cancel(pos);
                return ok;
            }
            case LAY_SNOW: return FireWorldEdit.place(level, actor, pos, Blocks.SNOW.defaultBlockState(), face, budget);
            case WATERLOG: return FireWorldEdit.place(level, actor, pos,
                    s.setValue(BlockStateProperties.WATERLOGGED, true), face, budget);
            default: return false;
        }
    }

    /**
     * Takes water from a real source block (spec: "picks up real water source blocks"): a water
     * source, ice, snow or powder snow is removed; a water cauldron loses one level.
     */
    public static boolean drawSource(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (s.is(Blocks.WATER_CAULDRON)) {
            int lvl = s.getValue(LayeredCauldronBlock.LEVEL);
            BlockState next = lvl <= 1 ? Blocks.CAULDRON.defaultBlockState() : s.setValue(LayeredCauldronBlock.LEVEL, lvl - 1);
            return FireWorldEdit.place(level, actor, pos, next, Direction.UP, budget);
        }
        boolean drawable = (s.is(Blocks.WATER) && s.getFluidState().isSource()) || s.is(BlockTags.ICE)
                || s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW);
        if (!drawable) return false;
        boolean ok = FireWorldEdit.breakBlock(level, actor, pos, budget);
        if (ok) IceMeltData.get(level).cancel(pos);
        return ok;
    }

    /** Puts a real water source block into air (spec: "places real water source blocks"). */
    public static boolean placeWater(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face, BlockEditBudget budget) {
        if (!level.getBlockState(pos).isAir()) return false;
        return FireWorldEdit.place(level, actor, pos, Blocks.WATER.defaultBlockState(), face, budget);
    }

    /**
     * Places bent ice into air or a water source and schedules its melt (D2):
     * {@link #meltDelay}. {@code maxLifetimeTicks} lets an ability shorten it (mist-stepping).
     */
    public static boolean placeIce(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                   BlockEditBudget budget, PhaseChangeRules.Freeze freeze, boolean packed,
                                   int maxLifetimeTicks) {
        BlockState s = level.getBlockState(pos);
        boolean wasWater = s.is(Blocks.WATER) && s.getFluidState().isSource();
        if (!s.isAir() && !wasWater) return false;
        BlockState ice = (packed ? Blocks.PACKED_ICE : Blocks.ICE).defaultBlockState();
        if (!FireWorldEdit.place(level, actor, pos, ice, face, budget)) return false;
        int delay = meltDelay(temperatureAt(level, pos), packed, freeze, maxLifetimeTicks);
        IceMeltData data = IceMeltData.get(level);
        if (delay == Integer.MAX_VALUE) data.cancel(pos);
        else data.schedule(pos, level.getGameTime() + delay, wasWater);
        return true;
    }

    /** D1 + D2: the shortest of the biome melt time, the caster's freeze lifetime and the ability cap. */
    public static int meltDelay(float biomeTemperature, boolean packed, PhaseChangeRules.Freeze freeze, int cap) {
        return Math.min(Math.min(MeltTimer.meltTicks(biomeTemperature, packed), freeze.lifetimeTicks()), cap);
    }

    /** Steam screen: boils a water source away. */
    public static boolean evaporate(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (!(s.is(Blocks.WATER) && s.getFluidState().isSource())) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, budget);
    }

    /** Water drill: bores out a solid, non-fluid block no harder than deepslate. */
    public static boolean drillBreak(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        float hardness = s.getDestroySpeed(level, pos);
        if (hardness < 0f || hardness > DRILL_MAX_HARDNESS) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, budget);
    }

    /** "Frozen constructs become hard, heavy, block-damaging": glass and leaves shatter. */
    public static boolean shatterBrittle(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        float hardness = s.getDestroySpeed(level, pos);
        if (hardness < 0f || hardness > BRITTLE_MAX_HARDNESS) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, budget);
    }

    /** Plantbending drain (5.4: "drains real plants, leaving them withered"). */
    public static boolean wither(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof CropBlock crop) {
            if (crop.getAge(s) == 0) return false;
            return FireWorldEdit.place(level, actor, pos, crop.getStateForAge(0), Direction.UP, budget);
        }
        if (s.is(Blocks.GRASS) || s.is(Blocks.FERN) || s.is(BlockTags.SMALL_FLOWERS) || s.is(BlockTags.SAPLINGS)) {
            BlockState dead = Blocks.DEAD_BUSH.defaultBlockState();
            if (dead.canSurvive(level, pos)) return FireWorldEdit.place(level, actor, pos, dead, Direction.UP, budget);
            return FireWorldEdit.breakBlock(level, actor, pos, budget);
        }
        if (s.is(BlockTags.LEAVES) || s.is(Blocks.VINE)) return FireWorldEdit.breakBlock(level, actor, pos, budget);
        if (s.is(Blocks.GRASS_BLOCK)) return FireWorldEdit.place(level, actor, pos, Blocks.DIRT.defaultBlockState(), Direction.UP, budget);
        return false;
    }

    /** Plantbending seize (5.4: "grows ... real plants"): a crop advances one age. */
    public static boolean grow(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof CropBlock crop) || crop.isMaxAge(s)) return false;
        return FireWorldEdit.place(level, actor, pos, crop.getStateForAge(crop.getAge(s) + 1), Direction.UP, budget);
    }

    /**
     * A liquid impact on a block face: wets the struck block and every position within
     * {@code radius} (at least 1) of the air in front of the struck face — the CONTROLLER_RULES 7
     * seed {@code hit.getBlockPos().relative(hit.getDirection())}, where fire sits on a wall.
     */
    public static int splash(ServerLevel level, ServerPlayer actor, BlockHitResult hit, int radius,
                             BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        BlockPos struck = hit.getBlockPos();
        if (notifyTarget(level, struck, actor, WaterPhase.LIQUID)) return 1;
        Direction face = hit.getDirection();
        BlockPos seed = struck.relative(face);
        int r = Math.max(1, radius);
        int edits = 0;
        for (BlockPos p : BlockPos.betweenClosed(seed.offset(-r, -r, -r), seed.offset(r, r, r))) {
            if (budget.exhausted()) break;
            if (applyWater(level, actor, p.immutable(), face, budget, freeze)) edits++;
        }
        return edits;
    }
}
```

- [ ] **Step 9: Write the GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.block.water.WaterBendingTarget;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.IceMeltTicker;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.primitive.BlockEditBudget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Consumer;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** Master spec 5.4 water row through WaterWorldEdit, and the D2 melt timer. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterWorldEditGameTests {
    private static final PhaseChangeRules.Freeze ADEPT = PhaseChangeRules.freezeFor(MasteryTier.ADEPT, false);

    private WaterWorldEditGameTests() {}

    private static BlockPos abs(GameTestHelper h, int x, int y, int z) { return h.absolutePos(new BlockPos(x, y, z)); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterExtinguishesHydratesMudsAndWaterlogs(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        h.setBlock(2, 1, 2, Blocks.FIRE);
        h.setBlock(4, 1, 2, Blocks.FARMLAND);
        h.setBlock(6, 1, 2, Blocks.DIRT);
        h.setBlock(8, 1, 2, Blocks.OAK_SLAB);
        BlockEditBudget budget = WaterWorldEdit.budget(8);

        for (int x : new int[]{2, 4, 6, 8}) {
            h.assertTrue(WaterWorldEdit.applyWater(level, actor, abs(h, x, 1, 2), Direction.UP, budget, ADEPT),
                    "applyWater must edit the block at x=" + x);
        }

        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 2)).isAir(), "fire must be extinguished");
        h.assertTrue(h.getBlockState(new BlockPos(4, 1, 2)).getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE,
                "farmland must be fully hydrated");
        h.assertTrue(h.getBlockState(new BlockPos(6, 1, 2)).is(Blocks.MUD), "dirt must turn to mud");
        h.assertTrue(h.getBlockState(new BlockPos(8, 1, 2)).getValue(BlockStateProperties.WATERLOGGED),
                "the slab must be waterlogged");
        h.assertTrue(budget.spent() == 4, "each edit takes one unit of budget, spent " + budget.spent());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void drawFreezeAndMeltMoveRealWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 3, 3, 4, 3);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        BlockEditBudget budget = WaterWorldEdit.budget(8);

        h.assertTrue(WaterWorldEdit.drawSource(level, actor, abs(h, 3, 1, 3), budget), "draw must take the source");
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).isAir(), "the drawn source must be gone");

        BlockPos water = abs(h, 4, 1, 3);
        h.assertTrue(WaterWorldEdit.freeze(level, actor, water, Direction.UP, budget, ADEPT), "freeze must act");
        h.assertTrue(h.getBlockState(new BlockPos(4, 1, 3)).is(Blocks.ICE), "water must freeze to ice");
        h.assertTrue(IceMeltData.get(level).isScheduled(water), "placed ice must be scheduled to melt (D2)");

        h.assertTrue(WaterWorldEdit.melt(level, actor, water, Direction.UP, budget, ADEPT), "melt must act");
        h.assertTrue(h.getBlockState(new BlockPos(4, 1, 3)).is(Blocks.WATER), "ice must melt back to water");
        h.assertFalse(IceMeltData.get(level).isScheduled(water), "a melted block is no longer scheduled");

        h.assertTrue(WaterWorldEdit.placeWater(level, actor, abs(h, 3, 1, 3), Direction.UP, budget),
                "returning water must place a real source");
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).getFluidState().isSource(), "a source, not flowing water");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void vetoedPlaceRestoresAndBlockEntitiesAreSkipped(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        h.setBlock(3, 1, 3, Blocks.DIRT);
        h.setBlock(5, 1, 3, Blocks.CHEST);
        BlockPos dirt = abs(h, 3, 1, 3);
        Consumer<BlockEvent.EntityPlaceEvent> veto = e -> {
            if (e.getPos().equals(dirt)) e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(veto);
        boolean edited;
        try {
            edited = WaterWorldEdit.applyWater(level, actor, dirt, Direction.UP, WaterWorldEdit.budget(4), ADEPT);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(veto);
        }
        h.assertFalse(edited, "a vetoed edit must report failure");
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.DIRT), "the veto must restore the dirt");

        h.assertFalse(WaterWorldEdit.applyWater(level, actor, abs(h, 5, 1, 3), Direction.UP,
                WaterWorldEdit.budget(4), ADEPT), "a chest (block entity) must never be edited");
        h.assertFalse(h.getBlockState(new BlockPos(5, 1, 3)).getValue(BlockStateProperties.WATERLOGGED),
                "the chest must not be waterlogged");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void coldBiomeLaysSnowWarmBiomeDoesNot(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        String original = originalBiome(h);
        setInnerBiome(h, "minecraft:snowy_plains");
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();

        WaterWorldEdit.applyWater(level, actor, abs(h, 6, 1, 5), Direction.UP, WaterWorldEdit.budget(4), ADEPT);
        WaterWorldEdit.applyWater(level, actor, abs(h, 0, 1, 0), Direction.UP, WaterWorldEdit.budget(4), ADEPT);

        boolean snowInCold = h.getBlockState(new BlockPos(6, 1, 5)).is(Blocks.SNOW);
        boolean airInWarm = h.getBlockState(new BlockPos(0, 1, 0)).isAir();
        setInnerBiome(h, original);
        h.assertTrue(snowInCold, "water in a cold biome must lay a snow layer");
        h.assertTrue(airInWarm, "water in a warm biome must not lay snow");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void witherAndGrowChangeRealPlants(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        h.setBlock(3, 0, 3, Blocks.FARMLAND);
        h.setBlock(3, 1, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        h.setBlock(5, 1, 3, Blocks.GRASS);
        h.setBlock(7, 0, 3, Blocks.FARMLAND);
        h.setBlock(7, 1, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(2));
        BlockEditBudget budget = WaterWorldEdit.budget(8);

        h.assertTrue(WaterWorldEdit.wither(level, actor, abs(h, 3, 1, 3), budget), "wither must act on ripe wheat");
        h.assertTrue(WaterWorldEdit.wither(level, actor, abs(h, 5, 1, 3), budget), "wither must act on grass");
        h.assertTrue(WaterWorldEdit.grow(level, actor, abs(h, 7, 1, 3), budget), "grow must act on young wheat");

        h.assertTrue(((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(new BlockPos(3, 1, 3))) == 0, "drained wheat is age 0");
        h.assertTrue(h.getBlockState(new BlockPos(5, 1, 3)).is(Blocks.DEAD_BUSH), "drained grass is a dead bush");
        h.assertTrue(((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(new BlockPos(7, 1, 3))) == 3, "grown wheat is one age older");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterBendingTargetIsNotifiedNotEdited(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        Block target = null;
        for (Block b : ForgeRegistries.BLOCKS.getValues()) {
            if (b instanceof WaterBendingTarget) { target = b; break; }
        }
        h.assertTrue(target != null, "setup: Plan C must register at least one WaterBendingTarget block");
        h.setBlock(3, 1, 3, target);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        BlockEditBudget budget = WaterWorldEdit.budget(4);

        boolean handled = WaterWorldEdit.applyWater(h.getLevel(), actor, abs(h, 3, 1, 3), Direction.UP, budget, ADEPT);

        h.assertTrue(handled, "a WaterBendingTarget must report it was bent");
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).is(target), "and must not be edited");
        h.assertTrue(budget.spent() == 0, "notifying spends no edit budget");
        h.succeed();
    }

    /** D2: ice placed in a desert melts back to what it replaced once its timer is due. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void placedIceMeltsBackInAHotBiome(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        String original = originalBiome(h);
        setInnerBiome(h, "minecraft:desert");
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        pool(h, 8, 5, 8, 5);
        BlockPos air = abs(h, 6, 1, 5);
        BlockPos water = abs(h, 8, 1, 5);
        float temperature = WaterWorldEdit.temperatureAt(level, air);
        int delay = WaterWorldEdit.meltDelay(temperature, false, ADEPT, WaterWorldEdit.NO_CAP);
        h.assertTrue(temperature >= 1.5f, "setup: the inner box must be a hot biome, got " + temperature);
        h.assertTrue(delay < 2000, "setup: desert melt must be due within the test (got " + delay + " ticks)");

        BlockEditBudget budget = WaterWorldEdit.budget(4);
        h.assertTrue(WaterWorldEdit.placeIce(level, actor, air, Direction.UP, budget, ADEPT, false, WaterWorldEdit.NO_CAP), "ice into air");
        h.assertTrue(WaterWorldEdit.placeIce(level, actor, water, Direction.UP, budget, ADEPT, false, WaterWorldEdit.NO_CAP), "ice into water");

        h.runAfterDelay(delay + 2L * IceMeltTicker.PERIOD_TICKS + 5, () -> {
            boolean airBack = h.getBlockState(new BlockPos(6, 1, 5)).isAir();
            boolean waterBack = h.getBlockState(new BlockPos(8, 1, 5)).is(Blocks.WATER);
            setInnerBiome(h, original);
            h.assertTrue(airBack, "ice placed in air must melt back to air");
            h.assertTrue(waterBack, "ice that froze a source must melt back to a water source");
            h.succeed();
        });
    }

    /** The biome id currently at the inner box, so biome tests can restore it (R-D6). */
    static String originalBiome(GameTestHelper h) {
        return h.getLevel().getBiome(h.absolutePos(new BlockPos(6, 1, 5))).unwrapKey()
                .map(k -> k.location().toString()).orElse("minecraft:plains");
    }
}
```

- [ ] **Step 10: Run, then prove the key guards can fail**

Run BUILD, UNIT, GAMETEST. Expected: all green; GameTest count +7.
Break-to-red (one at a time, restore after each):
1. In `WaterWorldEdit.placeIce` delete the `IceMeltData ... schedule` lines. Expected RED:
   `drawfreezeandmeltmoverealwater failed! placed ice must be scheduled to melt (D2)` and
   `placedicemeltsbackinahotbiome failed! ice placed in air must melt back to air`.
2. In `IceMeltTicker.melt` replace `entry.revertToWater() ? WATER : AIR` with `AIR`. Expected RED:
   `ice that froze a source must melt back to a water source`.
3. In `WaterWorldEdit.splash`-independent guard: change `perform`'s `HYDRATE` case to place
   `Blocks.FARMLAND.defaultBlockState()` (moisture 0). Expected RED: `farmland must be fully hydrated`.
Report the three red lines.

- [ ] **Step 11: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/MeltQueue.java src/main/java/com/avatarbending/core/water/IceMeltData.java src/main/java/com/avatarbending/core/water/IceMeltTicker.java src/main/java/com/avatarbending/ability/water/WaterWorldEdit.java src/test/java/com/avatarbending/core/water/MeltQueueTest.java src/test/java/com/avatarbending/core/water/IceMeltDataTest.java src/main/java/com/avatarbending/gametest/water/WaterWorldEditGameTests.java
git add src/main/java/com/avatarbending/primitive/FireWorldEdit.java   # only if Step 1 changed it
git commit -m "feat(water): WaterWorldEdit on 1D's vetoable routine; restart-safe ice melt (D2)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 5: Water VFX — greyscale droplet sprite, blue ramps, and the one `VfxSpec` builder

- Amendment (Task 1, E12, R-T1-4): `VfxRamp`'s constructor is `(int wireId, ColorRamp)`, so the append is `WATER(16, com.avatarbending.primitive.water.WaterRamps.WATER), ICE(17, ...ICE), VAPOR(18, ...VAPOR), HEALING(19, ...HEALING), BLOOD(20, ...BLOOD);` (replace `SMOKE(...)`'s `;` with `,`). The accessor is `ramp()`, not `colorRamp()`: in `WaterDropParticle` use `options.rampEnum().ramp()`. 1D's `VfxRampTest` will cover the new ramps (well-formed, alpha 0 at both ends, unique ids).
- Amendment (Task 1): `WaterDropOptions` carries the ramp as its WIRE ID (`ramp.wireId()` / `VfxRamp.byWireId(id)`, unknown id -> `WATER`), never `ordinal()` / `values()[i]`, because other elements append ramps. Model the record, `CODEC`, `DESERIALIZER` and bounded decode on 1D's `vfx/FlameParticleOptions` (same common-side package).
- Amendment (Task 1, E14): the interpreter method is `private static ParticleOptions optionsFor(VfxSpec.Emitter e)` in `client/vfx/ClientVfxHandler`; insert as its first statements `ParticleOptions rampSprite = RampSpriteFactories.create(e.sprite(), e.ramp(), e.scale(), e.lifetimeTicks()); if (rampSprite != null) return rampSprite;`.
- Amendment (Task 1, E16): `WaterVfxCodecTest` uses `VfxSpecCodec.write(buf, spec)` and `VfxSpecCodec.read(buf)`.
- Amendment (Task 1, E11): in `WaterVfx` the shape type is `com.avatarbending.primitive.EmitterShape` (`EmitterShape.LINE/SPHERE/CONE/RING`; there is no `VfxSpec.Shape`). The private factory becomes `emitter(EmitterShape shape, Vec3 origin, Vec3 axis, float radius, float halfAngleDegrees, int baseCount, int lifetimeTicks, float scale, float speed, VfxRamp ramp)` -> `new VfxSpec.Emitter(shape, origin, axis, radius, halfAngleDegrees, SPRITE, clampedCount, lifetimeTicks, scale, speed, 0.02f, ramp, 0f)` (`emissive` 0 = lit by the world; water is not a light). Pass `halfAngleDegrees = 0` except for `cone`, which passes its half angle and a small origin jitter radius (e.g. 0.1f) instead of the end radius. Cast `double` radii to `float`. The record validates and THROWS on out-of-range values (baseCount 0..512, lifetime 1..400; ribbon width <= 16, brightness <= 4), so keep the clamps. The 5-argument `VfxSpec.Ribbon(points, width, lifetime, ramp, brightness)` exists; `VfxSpec.Ribbon.arc(from, to, lift, n)` may replace the local `arc`.
- Amendment (Task 1, E13): `emitterFor(Entity)` stays only for non-construct anchors and becomes `ServerVfxEmitter.forEntity(anchor, owner, abilityId)`; constructs use their own `vfx()` (Task 7).

Master spec 6 layer 1-2 via Plan 1D's generic emitter (ruling R-VFX, Amendments A-E): water gets
ONE new particle, `avatarbending:water_drop` — a greyscale soft droplet/mist sheet (Amendment C's
lesson: no colour baked into the sprite) tinted entirely by the ramp the emitter carries
(the "honoured colour"), translucent rather than additive (water is not a light source), and five
ramps appended to 1D's `VfxRamp`: WATER, ICE, VAPOR, HEALING (the spec's "silvery-blue glow"),
BLOOD. `WaterVfx` is the only class that constructs 1D's `VfxSpec` parts (rows E11-E13): its three
private factories are what Task 1's reconciliation rewrites if F3 chose different names.

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/water/WaterRamps.java`
- Modify (1D engine, append-only): `src/main/java/com/avatarbending/primitive/VfxRamp.java` (row E12)
- Create: `src/main/java/com/avatarbending/vfx/water/WaterDropOptions.java`
- Create: `src/main/java/com/avatarbending/registry/WaterParticles.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterRegistries.java` (one line)
- Create: `src/main/java/com/avatarbending/client/water/WaterDropParticle.java`
- Create: `src/main/java/com/avatarbending/client/water/WaterParticleClientSetup.java`
- Create: `src/main/java/com/avatarbending/client/vfx/RampSpriteFactories.java`
- Modify (1D engine, one hook): `src/main/java/com/avatarbending/client/vfx/ClientVfxHandler.java` (row E14)
- Create: `src/main/java/com/avatarbending/ability/water/WaterVfx.java`
- Create: `build_scripts/water/gen_water_sprites.py`
- Create (generated): `src/main/resources/assets/avatarbending/textures/particle/water_drop_sheet.png` and `.png.mcmeta`
- Create: `src/main/resources/assets/avatarbending/particles/water_drop.json`
- Test: `src/test/java/com/avatarbending/primitive/water/WaterRampsTest.java`
- Test: `src/test/java/com/avatarbending/vfx/water/WaterDropOptionsTest.java`
- Test: `src/test/java/com/avatarbending/ability/water/WaterVfxCodecTest.java`

**Interfaces:**
- Consumes: `ColorRamp` (1B, committed); E11 `VfxSpec` parts, E12 `VfxRamp`, E13 `ServerVfxEmitter.forEntity` / `VfxHandle`, E14 `ClientVfxHandler`, E16 `VfxSpecCodec`; `WaterPhase` (A); `WaterRegistries.register` (A)
- Produces: `WaterRamps.WATER/ICE/VAPOR/HEALING/BLOOD`; `VfxRamp.WATER/ICE/VAPOR/HEALING/BLOOD`; `WaterDropOptions(int ramp, float scale, int lifetime)`; `WaterParticles.WATER_DROP`; `RampSpriteFactories.register/create`; `WaterVfx.SPRITE`, `ramp(WaterPhase)`, `stream`, `burst`, `cone`, `ring`, `glow`, `blood`, `emitterFor(Entity)`

- [ ] **Step 1: Write the failing unit tests**

```java
package com.avatarbending.primitive.water;

import com.avatarbending.primitive.ColorRamp;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WaterRampsTest {
    private static final Map<String, ColorRamp> ALL = Map.of("water", WaterRamps.WATER, "ice", WaterRamps.ICE,
            "vapor", WaterRamps.VAPOR, "healing", WaterRamps.HEALING, "blood", WaterRamps.BLOOD);

    @Test
    void everyRampFadesInAndOut() {
        ALL.forEach((name, ramp) -> {
            assertEquals(0f, ramp.sample(0f)[3], 1e-6, name + " starts transparent");
            assertEquals(0f, ramp.sample(1f)[3], 1e-6, name + " ends transparent");
            assertTrue(ramp.sample(0.3f)[3] > 0.3f, name + " is visible mid-life");
        });
    }

    @Test
    void waterIceAndHealingAreBlueAndBloodIsRed() {
        for (ColorRamp blue : new ColorRamp[]{WaterRamps.WATER, WaterRamps.ICE, WaterRamps.HEALING}) {
            float[] c = blue.sample(0.4f);
            assertTrue(c[2] > c[0], "blue channel must dominate red");
        }
        float[] blood = WaterRamps.BLOOD.sample(0.4f);
        assertTrue(blood[0] > blood[2], "blood must be red");
    }
}
```

```java
package com.avatarbending.vfx.water;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** CONTROLLER_RULES: bounded decoders — clamp counts, reject NaN/infinite floats, cap lifetimes. */
class WaterDropOptionsTest {
    @Test
    void networkRoundTrip() {
        WaterDropOptions o = new WaterDropOptions(1, 1.5f, 30);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        o.writeToNetwork(buf);
        assertEquals(o, WaterDropOptions.DESERIALIZER.fromNetwork(null, buf));
    }

    @Test
    void decoderClampsHostileValues() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(9999);
        buf.writeFloat(Float.NaN);
        buf.writeVarInt(1_000_000);
        WaterDropOptions o = WaterDropOptions.DESERIALIZER.fromNetwork(null, buf);
        assertTrue(o.ramp() >= 0 && o.ramp() < WaterDropOptions.rampCount(), "ramp index clamped");
        assertEquals(WaterDropOptions.MIN_SCALE, o.scale(), 1e-6, "NaN scale replaced by the minimum");
        assertEquals(WaterDropOptions.MAX_LIFETIME, o.lifetime(), "lifetime capped");
    }
}
```

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.network.VfxSpecCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** A water spec survives 1D's single codec (row E16) with its sprite and blue ramp intact. */
class WaterVfxCodecTest {
    @Test
    void streamSpecRoundTripsThroughTheGenericCodec() {
        VfxSpec spec = WaterVfx.stream(new Vec3(0, 1.6, 0), new Vec3(0, 1.2, 6), WaterPhase.LIQUID, 1f);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        VfxSpecCodec.encode(spec, buf);
        VfxSpec back = VfxSpecCodec.decode(buf);
        assertEquals(spec, back);
        assertEquals(WaterVfx.SPRITE, back.emitters().get(0).sprite());
        assertEquals(com.avatarbending.primitive.VfxRamp.WATER, back.emitters().get(0).ramp());
        assertTrue(back.ribbons().get(0).points().size() >= 5, "the stream ribbon is a real arc");
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: UNIT with `test --tests '*WaterRampsTest*' --tests '*WaterDropOptionsTest*' --tests '*WaterVfxCodecTest*'`.
Expected: FAIL — cannot find symbol `WaterRamps` / `WaterDropOptions` / `WaterVfx`.

- [ ] **Step 3: Implement `WaterRamps` (pure)**

```java
package com.avatarbending.primitive.water;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.ColorRamp.Stop;

/**
 * Water's colour ramps (life fraction -> rgba). The water_drop sprite is greyscale, so these are
 * the ONLY source of its colour (1B Amendment C). Mirrored as comments in
 * build_scripts/water/gen_water_sprites.py, which bakes shape and alpha only.
 */
public final class WaterRamps {
    /** Clear blue water: pale surface glint to deep blue body. */
    public static final ColorRamp WATER = new ColorRamp(
            new Stop(0.00f, 0.80f, 0.93f, 1.00f, 0.00f),
            new Stop(0.10f, 0.45f, 0.72f, 0.98f, 0.85f),
            new Stop(0.60f, 0.18f, 0.45f, 0.90f, 0.70f),
            new Stop(1.00f, 0.10f, 0.30f, 0.75f, 0.00f));
    /** Ice crystals: near-white cyan. */
    public static final ColorRamp ICE = new ColorRamp(
            new Stop(0.00f, 0.95f, 0.99f, 1.00f, 0.00f),
            new Stop(0.10f, 0.82f, 0.95f, 1.00f, 0.90f),
            new Stop(0.70f, 0.62f, 0.85f, 0.98f, 0.75f),
            new Stop(1.00f, 0.55f, 0.78f, 0.95f, 0.00f));
    /** Mist / steam: soft grey-white, low alpha. */
    public static final ColorRamp VAPOR = new ColorRamp(
            new Stop(0.00f, 0.95f, 0.97f, 1.00f, 0.00f),
            new Stop(0.20f, 0.90f, 0.93f, 0.97f, 0.45f),
            new Stop(1.00f, 0.85f, 0.88f, 0.92f, 0.00f));
    /** Healing: the spec's "silvery-blue glow". */
    public static final ColorRamp HEALING = new ColorRamp(
            new Stop(0.00f, 0.90f, 0.95f, 1.00f, 0.00f),
            new Stop(0.15f, 0.75f, 0.88f, 1.00f, 0.90f),
            new Stop(0.70f, 0.55f, 0.75f, 1.00f, 0.60f),
            new Stop(1.00f, 0.45f, 0.65f, 0.95f, 0.00f));
    /** Bloodbending: a dark, unpleasant red — nothing else in the element is this colour. */
    public static final ColorRamp BLOOD = new ColorRamp(
            new Stop(0.00f, 0.55f, 0.05f, 0.08f, 0.00f),
            new Stop(0.15f, 0.45f, 0.02f, 0.05f, 0.80f),
            new Stop(1.00f, 0.20f, 0.00f, 0.02f, 0.00f));

    private WaterRamps() {}
}
```

- [ ] **Step 4: Append the five ramps to 1D's `VfxRamp` (row E12; ledger as an engine touch)**

Add after the last existing constant (replace that constant's `;` with `,`):
```java
    // Phase 2 water (Plan D Task 5) — stop tables in primitive/water/WaterRamps.
    WATER(com.avatarbending.primitive.water.WaterRamps.WATER),
    ICE(com.avatarbending.primitive.water.WaterRamps.ICE),
    VAPOR(com.avatarbending.primitive.water.WaterRamps.VAPOR),
    HEALING(com.avatarbending.primitive.water.WaterRamps.HEALING),
    BLOOD(com.avatarbending.primitive.water.WaterRamps.BLOOD);
```
This is exact when `VfxRamp` holds its `ColorRamp` as a constructor argument (the F3 brief's
"mapping to ColorRamp stop tables"). If the merged `VfxRamp` maps in a `switch` instead, add the
five constants bare and five `case X -> WaterRamps.X;` arms to that switch. If 1D has a ramp
well-formedness test that iterates `VfxRamp.values()`, it now covers these too.

- [ ] **Step 5: Implement `WaterDropOptions` (common package — 1B Amendment I)**

```java
package com.avatarbending.vfx.water;

import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.WaterParticles;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * One water_drop emission: which {@link VfxRamp} tints the greyscale sprite, its scale and its
 * lifetime. Lives in a common package (loaded by the common particle registry) and imports no
 * client type. Decoding is bounded (CONTROLLER_RULES 4): ramp index clamped, NaN/infinite scale
 * replaced, lifetime capped.
 */
public record WaterDropOptions(int ramp, float scale, int lifetime) implements ParticleOptions {
    public static final float MIN_SCALE = 0.05f;
    public static final float MAX_SCALE = 4f;
    public static final int MAX_LIFETIME = 200;

    public static final Codec<WaterDropOptions> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("ramp").forGetter(WaterDropOptions::ramp),
            Codec.FLOAT.fieldOf("scale").forGetter(WaterDropOptions::scale),
            Codec.INT.fieldOf("lifetime").forGetter(WaterDropOptions::lifetime)
    ).apply(i, WaterDropOptions::bounded));

    @SuppressWarnings("deprecation")
    public static final Deserializer<WaterDropOptions> DESERIALIZER = new Deserializer<>() {
        @Override
        public WaterDropOptions fromCommand(ParticleType<WaterDropOptions> type, StringReader reader)
                throws CommandSyntaxException {
            reader.expect(' ');
            int ramp = reader.readInt();
            reader.expect(' ');
            float scale = reader.readFloat();
            reader.expect(' ');
            int lifetime = reader.readInt();
            return bounded(ramp, scale, lifetime);
        }

        @Override
        public WaterDropOptions fromNetwork(ParticleType<WaterDropOptions> type, FriendlyByteBuf buf) {
            return bounded(buf.readVarInt(), buf.readFloat(), buf.readVarInt());
        }
    };

    public static int rampCount() { return VfxRamp.values().length; }

    public static WaterDropOptions bounded(int ramp, float scale, int lifetime) {
        int r = Math.max(0, Math.min(rampCount() - 1, ramp));
        float s = Float.isFinite(scale) ? Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale)) : MIN_SCALE;
        int l = Math.max(1, Math.min(MAX_LIFETIME, lifetime));
        return new WaterDropOptions(r, s, l);
    }

    public VfxRamp rampEnum() { return VfxRamp.values()[Math.max(0, Math.min(rampCount() - 1, ramp))]; }

    @Override
    public ParticleType<WaterDropOptions> getType() { return WaterParticles.WATER_DROP.get(); }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeVarInt(ramp);
        buf.writeFloat(scale);
        buf.writeVarInt(lifetime);
    }

    @Override
    public String writeToString() {
        return ForgeRegistries.PARTICLE_TYPES.getKey(getType()) + " " + ramp + " " + scale + " " + lifetime;
    }
}
```

- [ ] **Step 6: Implement `WaterParticles` and hook it into `WaterRegistries`**

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.vfx.water.WaterDropOptions;
import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Water's particle types (merge safety: its own register, hooked by one line in WaterRegistries). */
public final class WaterParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, AvatarBending.MODID);

    public static final RegistryObject<ParticleType<WaterDropOptions>> WATER_DROP =
            PARTICLES.register("water_drop", () -> new ParticleType<>(false, WaterDropOptions.DESERIALIZER) {
                @Override
                public Codec<WaterDropOptions> codec() { return WaterDropOptions.CODEC; }
            });

    private WaterParticles() {}
}
```

In `registry/WaterRegistries.register(IEventBus modBus)` add one line next to the other registers:
```java
        WaterParticles.PARTICLES.register(modBus);
```

- [ ] **Step 7: Implement the client particle and its registration**

```java
package com.avatarbending.client.water;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.vfx.water.WaterDropOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import org.jetbrains.annotations.Nullable;

/**
 * One water droplet / wisp of mist. The sprite sheet is greyscale; colour and alpha come only from
 * the emitter's ramp (1B Amendment C), sampled over life each client tick (time advances on the
 * 20 Hz tick, never per frame — CONTROLLER_RULES). Translucent, not additive, and lit by the world:
 * water reflects light, it does not emit it. Uses the inherited {@code Particle.age} — no shadowing
 * field (1B Amendment H).
 */
public class WaterDropParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final ColorRamp ramp;
    private final float baseSize;

    protected WaterDropParticle(ClientLevel level, double x, double y, double z,
                                double dx, double dy, double dz, SpriteSet sprites, WaterDropOptions options) {
        super(level, x, y, z, dx, dy, dz);
        this.sprites = sprites;
        this.ramp = options.rampEnum().colorRamp();
        this.baseSize = 0.22f * options.scale();
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        this.lifetime = options.lifetime();
        this.hasPhysics = false;
        this.gravity = options.rampEnum() == com.avatarbending.primitive.VfxRamp.VAPOR ? -0.02f : 0.05f;
        this.friction = 0.92f;
        this.quadSize = baseSize;
        tint();
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) return;
        tint();
        setSpriteFromAge(sprites);
    }

    private void tint() {
        float life = lifetime <= 0 ? 1f : Math.min(1f, age / (float) lifetime);
        float[] rgba = ramp.sample(life);
        setColor(rgba[0], rgba[1], rgba[2]);
        setAlpha(rgba[3]);
        quadSize = baseSize * (1f + 0.4f * life);
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    public record Provider(SpriteSet sprites) implements ParticleProvider<WaterDropOptions> {
        @Nullable
        @Override
        public Particle createParticle(WaterDropOptions options, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new WaterDropParticle(level, x, y, z, dx, dy, dz, sprites, options);
        }
    }
}
```

```java
package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.RampSpriteFactories;
import com.avatarbending.registry.WaterParticles;
import com.avatarbending.vfx.water.WaterDropOptions;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only registration of the water_drop provider and its ramp-sprite factory. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterParticleClientSetup {
    private WaterParticleClientSetup() {}

    @SubscribeEvent
    public static void registerProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WaterParticles.WATER_DROP.get(), WaterDropParticle.Provider::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        RampSpriteFactories.register(WaterParticles.WATER_DROP.getId(),
                (ramp, scale, lifetime) -> WaterDropOptions.bounded(ramp.ordinal(), scale, lifetime));
    }
}
```

- [ ] **Step 8: Implement `RampSpriteFactories` and the one-line interpreter hook (row E14)**

```java
package com.avatarbending.client.vfx;

import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lets the generic VFX interpreter spawn mod sprites other than flame_ember that take a ramp
 * (1B Amendment C: the emitter's colour must be honoured). An element registers its sprite id
 * and how to build the particle options from (ramp, scale, lifetime); the interpreter asks here
 * before falling back to vanilla SimpleParticleTypes. Client-only.
 */
public final class RampSpriteFactories {
    @FunctionalInterface
    public interface Factory {
        ParticleOptions create(VfxRamp ramp, float scale, int lifetimeTicks);
    }

    private static final Map<ResourceLocation, Factory> FACTORIES = new ConcurrentHashMap<>();

    private RampSpriteFactories() {}

    public static void register(ResourceLocation sprite, Factory factory) { FACTORIES.put(sprite, factory); }

    @Nullable
    public static ParticleOptions create(ResourceLocation sprite, VfxRamp ramp, float scale, int lifetimeTicks) {
        Factory f = FACTORIES.get(sprite);
        return f == null ? null : f.create(ramp, scale, lifetimeTicks);
    }
}
```

In 1D's `client/vfx/ClientVfxHandler`, at the top of the method that turns an emitter into
`ParticleOptions` (the branch that currently special-cases `avatarbending:flame_ember` and
otherwise looks up a vanilla `SimpleParticleType`), insert as the first statement:
```java
        ParticleOptions rampSprite = RampSpriteFactories.create(emitter.sprite(), emitter.ramp(),
                emitter.scale(), emitter.lifetimeTicks());
        if (rampSprite != null) return rampSprite;
```
(`emitter` is that method's `VfxSpec.Emitter` parameter; rename to the merged name per row E14.)
Ledger: `Task D5: engine touch — ClientVfxHandler: RampSpriteFactories lookup before the vanilla fallback (2 lines)`.

- [ ] **Step 9: Generate the greyscale sprite sheet**

`build_scripts/water/gen_water_sprites.py`:
```python
"""Generates the water_drop particle sheet: a greyscale soft droplet that diffuses into mist.

    python build_scripts/water/gen_water_sprites.py

Writes src/main/resources/assets/avatarbending/textures/particle/water_drop_sheet.png (8 frames,
32x32, vertical strip, animated by the .mcmeta) and its .mcmeta. Pixels are WHITE with alpha
carrying the shape only: all colour comes from the emitter ramp at runtime (1B Amendment C;
ramps live in src/main/java/com/avatarbending/primitive/water/WaterRamps.java - water, ice,
vapor, healing, blood).
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending',
                   'textures', 'particle', 'water_drop_sheet.png')
FRAME = 32
FRAMES = 8
FRAME_TIME_TICKS = 2


def frame_alpha(i, x, y):
    """Frame 0 is a tight droplet with a highlight; the last frame is a wide, faint mist puff."""
    t = i / float(FRAMES - 1)
    cx, cy = FRAME / 2.0, FRAME / 2.0 + 1.5 * (1.0 - t)
    spread = 0.28 + 0.20 * t                      # droplet grows into mist
    stretch = 1.25 - 0.25 * t                     # droplets are slightly taller than wide
    dx = (x + 0.5 - cx) / (FRAME * spread)
    dy = (y + 0.5 - cy) / (FRAME * spread * stretch)
    r = math.sqrt(dx * dx + dy * dy)
    body = math.exp(-(r * r) * (3.2 - 1.6 * t))
    wobble = 0.08 * t * math.sin(6.0 * math.atan2(dy, dx) + i)   # mist edges break up
    body = max(0.0, body - wobble)
    alpha = body * (1.0 - 0.55 * t)
    hx, hy = cx - FRAME * 0.08, cy - FRAME * 0.10  # specular glint, fades as it becomes mist
    glint = math.exp(-(((x + 0.5 - hx) ** 2 + (y + 0.5 - hy) ** 2) / (FRAME * 0.05) ** 2))
    alpha = min(1.0, alpha + 0.35 * glint * (1.0 - t))
    return int(round(255 * max(0.0, min(1.0, alpha))))


def main():
    sheet = Image.new('RGBA', (FRAME, FRAME * FRAMES), (0, 0, 0, 0))
    px = sheet.load()
    for i in range(FRAMES):
        for y in range(FRAME):
            for x in range(FRAME):
                a = frame_alpha(i, x, y)
                if a > 2:
                    px[x, i * FRAME + y] = (255, 255, 255, a)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    with open(OUT + '.mcmeta', 'w', encoding='utf-8') as f:
        json.dump({'animation': {'frametime': FRAME_TIME_TICKS, 'frames': list(range(FRAMES))}}, f, indent=2)
    print('wrote', OUT)


if __name__ == '__main__':
    main()
```
Run (system Python with PIL; not a Gradle command, no lock): `python build_scripts/water/gen_water_sprites.py`.
Expected: `wrote ...water_drop_sheet.png`. Check: `python -c "from PIL import Image; im=Image.open('src/main/resources/assets/avatarbending/textures/particle/water_drop_sheet.png'); print(im.size, set(p[:3] for p in im.getdata() if p[3]))"` prints `(32, 256) {(255, 255, 255)}` — white only, i.e. greyscale.

`src/main/resources/assets/avatarbending/particles/water_drop.json` (namespaced, no `particle/` folder):
```json
{
  "textures": [
    "avatarbending:water_drop_sheet"
  ]
}
```

- [ ] **Step 10: Implement `WaterVfx`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Every water effect as a Plan 1D generic {@link VfxSpec} (ruling R-VFX): data, never GL. This is
 * the ONLY class that constructs VfxSpec parts for water — the three private factories at the
 * bottom (rows E11/E12) — so a change in the engine's constructor shapes is a three-method edit.
 * Sprite is always {@link #SPRITE}; colour always comes from a water {@link VfxRamp}.
 */
public final class WaterVfx {
    public static final ResourceLocation SPRITE = new ResourceLocation(AvatarBending.MODID, "water_drop");
    public static final ResourceLocation CONSTRUCT_EFFECT = new ResourceLocation(AvatarBending.MODID, "water_construct");
    /** Server-side base count cap per emitter; the client scales by quality (1B Amendment B). */
    public static final int MAX_BASE_COUNT = 64;

    private WaterVfx() {}

    public static VfxRamp ramp(WaterPhase phase) {
        return switch (phase) {
            case LIQUID -> VfxRamp.WATER;
            case ICE -> VfxRamp.ICE;
            case VAPOR -> VfxRamp.VAPOR;
        };
    }

    /** A bent stream from hand to target: droplets along the line and a curved ribbon (Amendment D). */
    public static VfxSpec stream(Vec3 from, Vec3 to, WaterPhase phase, float scale) {
        return compose(List.of(emitter(VfxSpec.Shape.LINE, from, to.subtract(from), 0.15 * scale,
                        (int) (10 + 14 * scale), 14, 0.9f * scale, 0.04f, ramp(phase))),
                List.of(ribbon(arc(from, to, 0.35 * scale), 0.35f * scale, 8, ramp(phase))));
    }

    /** Splash, shatter or puff at a point. */
    public static VfxSpec burst(Vec3 at, WaterPhase phase, int count, double radius) {
        return compose(List.of(emitter(VfxSpec.Shape.SPHERE, at, new Vec3(0, 1, 0), radius, count, 16,
                1.0f, 0.12f, ramp(phase))), List.of());
    }

    /** Ice breath / steam: a cone from the mouth. */
    public static VfxSpec cone(Vec3 apex, Vec3 direction, double range, double halfAngleDegrees, WaterPhase phase) {
        Vec3 axis = direction.normalize().scale(range);
        double radiusAtEnd = Math.tan(Math.toRadians(halfAngleDegrees)) * range;
        return compose(List.of(emitter(VfxSpec.Shape.CONE, apex, axis, radiusAtEnd, 40, 18, 1.2f, 0.25f,
                ramp(phase))), List.of());
    }

    /** Horizontal ring: water rings, sphere shield equator, maelstrom surface. */
    public static VfxSpec ring(Vec3 center, double radius, WaterPhase phase) {
        return compose(List.of(emitter(VfxSpec.Shape.RING, center, new Vec3(0, 1, 0), radius,
                (int) (12 + 6 * radius), 10, 0.8f, 0.02f, ramp(phase))), List.of());
    }

    /** Healing's silvery-blue glow around a body. */
    public static VfxSpec glow(Vec3 center, double radius) {
        return compose(List.of(emitter(VfxSpec.Shape.SPHERE, center, new Vec3(0, 1, 0), radius, 24, 24,
                0.8f, 0.03f, VfxRamp.HEALING)), List.of());
    }

    /** Bloodbending: a small dark-red pulse on the victim. */
    public static VfxSpec blood(Vec3 center) {
        return compose(List.of(emitter(VfxSpec.Shape.SPHERE, center, new Vec3(0, 1, 0), 0.5, 10, 12,
                0.6f, 0.02f, VfxRamp.BLOOD)), List.of());
    }

    /** Sustained-effect sink anchored on a construct entity (row E13, 1D Amendment F). */
    public static VfxEmitter emitterFor(Entity anchor) {
        return ServerVfxEmitter.forEntity(anchor, CONSTRUCT_EFFECT);
    }

    /** Six points from {@code from} to {@code to} lifted by a sine bulge, so the ribbon curves. */
    static List<Vec3> arc(Vec3 from, Vec3 to, double lift) {
        List<Vec3> pts = new ArrayList<>(6);
        for (int i = 0; i < 6; i++) {
            double t = i / 5.0;
            pts.add(from.lerp(to, t).add(0, Math.sin(Math.PI * t) * lift, 0));
        }
        return pts;
    }

    // ------------------------------------------------ the only engine-shape-dependent code (E11)

    private static VfxSpec.Emitter emitter(VfxSpec.Shape shape, Vec3 origin, Vec3 axis, double radius,
                                           int baseCount, int lifetimeTicks, float scale, float speed, VfxRamp ramp) {
        return new VfxSpec.Emitter(shape, origin, axis, radius, SPRITE,
                Math.max(1, Math.min(MAX_BASE_COUNT, baseCount)), lifetimeTicks, scale, speed, 0.02f, ramp, 0);
    }

    private static VfxSpec.Ribbon ribbon(List<Vec3> points, float width, int lifetimeTicks, VfxRamp ramp) {
        return new VfxSpec.Ribbon(points, width, lifetimeTicks, ramp, 0.8f);
    }

    private static VfxSpec compose(List<VfxSpec.Emitter> emitters, List<VfxSpec.Ribbon> ribbons) {
        return new VfxSpec(emitters, ribbons, List.of());
    }
}
```

- [ ] **Step 11: Run the unit tests, prove the bound can fail, build**

Run: UNIT with `test --tests '*WaterRampsTest*' --tests '*WaterDropOptionsTest*' --tests '*WaterVfxCodecTest*'`.
Expected: PASS, 5 tests. Break-to-red: in `WaterDropOptions.bounded` replace
`Float.isFinite(scale) ? ... : MIN_SCALE` with `scale`. Expected RED:
`decoderClampsHostileValues ... NaN scale replaced by the minimum ==> expected: <0.05> but was: <NaN>`.
Restore. Then BUILD (the unit suite includes `ClientBoundaryTest`: `WaterVfx` and `WaterDropOptions`
must not reference any client class — they do not).

- [ ] **Step 12: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/water/WaterRamps.java src/main/java/com/avatarbending/primitive/VfxRamp.java src/main/java/com/avatarbending/vfx/water/WaterDropOptions.java src/main/java/com/avatarbending/registry/WaterParticles.java src/main/java/com/avatarbending/registry/WaterRegistries.java src/main/java/com/avatarbending/client/water/WaterDropParticle.java src/main/java/com/avatarbending/client/water/WaterParticleClientSetup.java src/main/java/com/avatarbending/client/vfx/RampSpriteFactories.java src/main/java/com/avatarbending/client/vfx/ClientVfxHandler.java src/main/java/com/avatarbending/ability/water/WaterVfx.java build_scripts/water/gen_water_sprites.py src/main/resources/assets/avatarbending/textures/particle/water_drop_sheet.png src/main/resources/assets/avatarbending/textures/particle/water_drop_sheet.png.mcmeta src/main/resources/assets/avatarbending/particles/water_drop.json src/test/java/com/avatarbending/primitive/water/WaterRampsTest.java src/test/java/com/avatarbending/vfx/water/WaterDropOptionsTest.java src/test/java/com/avatarbending/ability/water/WaterVfxCodecTest.java
git commit -m "feat(water): greyscale water_drop particle, water ramps, WaterVfx on the generic emitter

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 6: The water cast path — `CastGates` hook, gates, per-cast power, the ability base, chi wiring

- Amendment (Task 1, E2, R-T1-3): Step 2 is replaced. The real `tryCast` has no `hasLearned` line and no `cost` line. Make exactly these edits and ledger them:
  (a) add to the pure `ability/CastRules` an overload `public static Refusal check(BenderState state, Ability ability, boolean waiveFamily)` that skips ONLY the `NOT_LEARNED` and `NOT_EQUIPPED` checks when `waiveFamily` is true; the existing 2-arg `check` delegates with `false`; add JUnit cases (waived unlearned cast still refused on cooldown/element/tier; not waived -> `NOT_LEARNED`/`NOT_EQUIPPED`);
  (b) in `AbilityCaster.tryCast` replace `if (CastRules.check(state, ability) != CastRules.Refusal.NONE) return false;` with `if (CastRules.check(state, ability, CastGates.permitsUnlearned(player, state, ability)) != CastRules.Refusal.NONE) return false;`;
  (c) directly before the chi spend insert `CastGates.Verdict verdict = CastGates.check(player, state, ability, charge); if (!verdict.allowed()) return false;` (after `float charge = CastRules.clampCharge(rawCharge);`);
  (d) change the spend to `if (!state.chi().spend(CastRules.chiCost(ability, charge) * verdict.costMultiplier())) return false;` and insert `verdict.onCommit().run();` on the next line. Leave `AnimationSync.openCast/closeCast` and the `player.connection != null` sync guard untouched. The break-to-red step (remove `if (!verdict.allowed()) return false;`) still applies.
- Amendment (Task 1): `WaterCast.power`: `WaterPassives.emotionalAccuracyPenalty(hp)` already returns DEGREES (0..12); drop `* MAX_SPREAD_DEGREES` (as written the spread reaches 144 degrees). Remove the "0..1 fraction" comment.
- Amendment (Task 1): `WaterCastGate` and `WaterCast.eclipseNow` use `LunarEclipseSchedule.isEclipse(dayTime, WaterConfig.eclipsePeriod())` and `WaterConfig.bloodbendingEnabled()` (safe accessors), matching Plan A's sampler.
- Amendment (Task 1, R-T1-2): Plan B/C are absent. Create `ability/water/WaterPlanHooks` (skin + rite hooks, see the ruling) and have `WaterSources.findSkin/consumeSkinCharge/fillSkin` and `WaterCastGate.permitsUnlearned` call it instead of importing `item.water.WaterSkinItem` / `worldgen.water.SpiritOasisRite`. Skin detection by item id (`WaterSourceScanner.WATER_SKIN_ID`) stays. Any Task 6 GameTest that needs skin charges or an armed rite is deferred (ledger it).
- Amendment (Task 1): `Abilities.bootstrap` at `04408c3` has no `FireAbilities` hook yet; put `com.avatarbending.ability.water.WaterAbilities.registerAll(REGISTRY);` immediately before `bootstrapped = true;` (after the Fire Fists `ANIMATIONS.register(...)`). When 1D's later `FireAbilities.bootstrap(REGISTRY, ANIMATIONS);` merges in, keep both lines.
- Amendment (Task 1, E15): apply shape 2 (foundation only). When 1D Task 4 later merges, its line is `if (state.getElement() == Element.FIRE) { FireChiSampler.tickRegen(player, state.chi()); } else { state.chi().tick(0.25f, 1.0f); ... }`; the merged result must be `if (WATER) {...} else if (FIRE) {...} else {...}`.
- Amendment (Task 1): every GameTest that casts a family other than the first learned one relies on the harness `cast` equipping it (Task 3 amendment). Flag 2 (R-D2 unreachable from a real client) applies to `permitsUnlearned`.

Spec 2.1's gates must refuse a cast BEFORE chi is spent and change what it costs, so they belong in
the one server cast path, Plan 1D's `AbilityCaster.tryCast` (row E2, ruling R-CAST). **Ruling R-D1:**
this plan adds a tiny per-element hook, `server/CastGates`, consulted by `tryCast` after its tier
check: a gate may refuse, multiply the chi cost, run a commit action once chi is spent (the water
skin charge), and — **ruling R-D2** — permit ONE unlearned cast: `phase_change_counter` while the
Spirit Oasis rite is armed for that player, because the rite is how Phase Change is learned (P-6,
spec 2.2: "performed live... completing it grants Phase Change") and the contract names
`phase_change_counter` as the move that completes it. Earth and Air can register their own gates.

This task also wires Plan A's `WaterChiSampler` into `BenderCapability.tickPlayer` next to 1D's fire
branch (row E15), and creates `WaterAbility` — every family class extends it — and
`WaterAbilities.registerAll` (one line in `Abilities.bootstrap`).

**Files:**
- Create: `src/main/java/com/avatarbending/server/CastGates.java`
- Modify (1D engine, ledgered): `src/main/java/com/avatarbending/server/AbilityCaster.java`
- Create: `src/main/java/com/avatarbending/ability/water/ArmBinding.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterSources.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterCast.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterCastGate.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterAbility.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterAbilities.java`
- Modify (shared, one line): `src/main/java/com/avatarbending/ability/Abilities.java`
- Modify (shared, one branch): `src/main/java/com/avatarbending/core/BenderCapability.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (8 deny messages)
- Test: `src/main/java/com/avatarbending/gametest/water/WaterCastPathGameTests.java`

**Interfaces:**
- Consumes: E2 `AbilityCaster.tryCast`, E3 `AbilityVariant`, E4 `family()/variant()`, `ServerAbility`, `AbilityContext`, `BenderState`, `BenderData`; Plan A `WaterChiSampler.inputsFor/tick`, `WaterChiConditions.costMultiplier/constructScale`, `WaterSourceScanner.scan`, `LunarCalendar.isFullMoonNight`, `LunarEclipseSchedule.isEclipse`, `WaterPassives`, `PhaseChangeRules.freezeFor`, `WaterProfiles.get/save`, `WaterProfile.get/setPushPullWindowUntil`, `WaterConfig.BLOODBENDING_ENABLED`; Plan B `WaterSkinItem.consume/fill/charges`; Plan C `SpiritOasisRite.isRiteArmed`; Task 2 `WaterCastRules`, `WaterAbilityIds`; Task 4 `WaterWorldEdit.notifyTargetInSight`
- Produces: `CastGates.Gate` (`check`, default `permitsUnlearned`), `CastGates.Verdict(boolean allowed, float costMultiplier, @Nullable String denyKey, Runnable onCommit)` with `ALLOW` / `deny(String)`, `CastGates.register(Element, Gate)`, `CastGates.check(...)`, `CastGates.permitsUnlearned(...)`; `ArmBinding.bind(LivingEntity, int)`, `isBound`, `release`; `WaterSources.nearestDrawable`, `isDrawable`, `countWater`, `holdingBendableLiquid`, `emptiedContainer`, `findSkin`, `consumeSkinCharge`, `fillSkin`, `DRAW_RADIUS`; `WaterCast.HOLD_THRESHOLD`, `WaterCast.Power(scale, damageMultiplier, spreadDegrees, freeze, phaseChangeLearned)` with `damage(float)` / `blocks(int)`, `power(AbilityContext, WaterAbility)`, `freezeOf(ServerPlayer)`, `eclipseNow`, `stripped`, `bendingNegated`, `pushPullOpen`, `openPushPullWindow`, `aim`; `WaterCastGate`; `WaterAbility.Spec(String name, AbilityVariant variant, float chiCost, int cooldownTicks, WaterPhase castPhase)`, `WaterAbility.name()`, `familyName()`, `offensive()`, abstract `run(AbilityContext, WaterCast.Power)`, `held(AbilityContext)`; `WaterAbilities.registerAll(AbilityRegistry)`, `WaterAbilities.all()`

- [ ] **Step 1: Implement `CastGates`**

```java
package com.avatarbending.server;

import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Per-element cast gates consulted by {@link AbilityCaster#tryCast} (Phase 2 ruling R-D1). The
 * generic checks (bender, registered, learned family, cooldown, element, tier) stay in
 * AbilityCaster; an element's gate adds its canon conditions — water's lunar eclipse, arm
 * binding, sources, bloodbending — refuses before any chi is spent, scales the cost, and names a
 * commit action that runs only once the chi spend succeeded. Elements without a gate are
 * unaffected ({@link Verdict#ALLOW}).
 */
public final class CastGates {
    public interface Gate {
        Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge);

        /** Rare exception to "the family must be learned" (water: the Spirit Oasis rite, R-D2). */
        default boolean permitsUnlearned(ServerPlayer player, BenderState state, ServerAbility ability) {
            return false;
        }
    }

    public record Verdict(boolean allowed, float costMultiplier, @Nullable String denyKey, Runnable onCommit) {
        public static final Verdict ALLOW = new Verdict(true, 1f, null, () -> {});

        public static Verdict deny(String key) { return new Verdict(false, 1f, key, () -> {}); }
    }

    private static final Map<Element, Gate> GATES = new EnumMap<>(Element.class);

    private CastGates() {}

    /** Registers (or replaces) the gate for an element. Called from the element's registration hook. */
    public static synchronized void register(Element element, Gate gate) { GATES.put(element, gate); }

    public static Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {
        Gate gate;
        synchronized (CastGates.class) { gate = GATES.get(ability.element()); }
        return gate == null ? Verdict.ALLOW : gate.check(player, state, ability, charge);
    }

    public static boolean permitsUnlearned(ServerPlayer player, BenderState state, ServerAbility ability) {
        Gate gate;
        synchronized (CastGates.class) { gate = GATES.get(ability.element()); }
        return gate != null && gate.permitsUnlearned(player, state, ability);
    }
}
```

- [ ] **Step 2: Hook it into 1D's `AbilityCaster.tryCast` (3 edits; ledger each)**

In `server/AbilityCaster.tryCast` (row E2; F5 brief order: bender; registered `ServerAbility`;
`hasLearned(ability.family())`; cooldown; element; tier; finite+clamp charge; chi spend; cooldown
set; execute; sync), change exactly:

(a) the learned check —
```java
        if (!state.hasLearned(ability.family())) return false;
```
becomes
```java
        if (!state.hasLearned(ability.family()) && !CastGates.permitsUnlearned(player, state, ability)) return false;
```
(b) immediately before the chi spend, insert
```java
        CastGates.Verdict verdict = CastGates.check(player, state, ability, charge);
        if (!verdict.allowed()) return false;
```
(c) the cost line —
```java
        float cost = ability.chiCost() * (1f + charge);
```
becomes
```java
        float cost = ability.chiCost() * (1f + charge) * verdict.costMultiplier();
```
and directly after the successful `state.chi().spend(cost)` check, insert
```java
        verdict.onCommit().run();
```
Nothing else in `AbilityCaster` changes. Ledger: `Task D6: engine touch — AbilityCaster.tryCast: CastGates hook (learned allowance, verdict before spend, cost multiplier, commit after spend) (R-D1)`.

- [ ] **Step 3: Implement `ArmBinding`**

```java
package com.avatarbending.ability.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/**
 * Water spec 2.1 "Arm dependence": waterbending is "almost entirely dependent on the movement of
 * the bender's arms"; arm-bound, grappled or chi-blocked states disable everything except #3
 * shift, #9 and #10 (enforced by {@code WaterCastRules} through
 * {@code WaterPassives.allowedWhileArmsBound}). The state is an expiry game time in the entity's
 * Forge persistent data, so any system (Ice Prison's full encasement, Bloodbending's hold, a
 * future chi-blocker) can bind anyone, player or mob.
 */
public final class ArmBinding {
    public static final String KEY = "avatarbending_arms_bound_until";

    private ArmBinding() {}

    /** Binds for at least {@code ticks} more ticks (never shortens an existing binding). */
    public static void bind(LivingEntity entity, int ticks) {
        long until = entity.level().getGameTime() + Math.max(0, ticks);
        CompoundTag data = entity.getPersistentData();
        if (data.getLong(KEY) < until) data.putLong(KEY, until);
    }

    public static boolean isBound(LivingEntity entity) {
        return entity.getPersistentData().getLong(KEY) > entity.level().getGameTime();
    }

    public static void release(LivingEntity entity) { entity.getPersistentData().remove(KEY); }
}
```

- [ ] **Step 4: Implement `WaterSources`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.water.WaterSkinItem;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Where a waterbender's water physically comes from (spec 2.1 "Water source proximity", section 5
 * water skin). The cast gate only decides whether a cast is allowed (Plan A's scanner +
 * {@code WaterCastRules}); abilities that move real water use this to find and take the actual
 * block (master spec 5.4: "picks up real water source blocks").
 */
public final class WaterSources {
    public static final int DRAW_RADIUS = 8;
    public static final ResourceLocation WATER_SKIN_ID = new ResourceLocation(AvatarBending.MODID, "water_skin");

    private WaterSources() {}

    public static boolean isDrawable(BlockState s) {
        return (s.is(Blocks.WATER) && s.getFluidState().isSource()) || s.is(BlockTags.ICE)
                || s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)
                || s.is(Blocks.WATER_CAULDRON);
    }

    /** The block being looked at if drawable, else the nearest drawable block within {@code radius}. */
    @Nullable
    public static BlockPos nearestDrawable(ServerPlayer player, int radius) {
        ServerLevel level = player.serverLevel();
        BlockHitResult look = level.clip(new ClipContext(player.getEyePosition(),
                player.getEyePosition().add(player.getLookAngle().scale(radius)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (look.getType() == HitResult.Type.BLOCK && isDrawable(level.getBlockState(look.getBlockPos()))) {
            return look.getBlockPos();
        }
        BlockPos center = player.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            if (!isDrawable(level.getBlockState(pos))) continue;
            double d = pos.distSqr(center);
            if (d < bestDist) {
                bestDist = d;
                best = pos.immutable();
            }
        }
        return best;
    }

    /** Water source blocks in the box [-h..h] x [-down..up] x [-h..h] around {@code center}. */
    public static int countWater(ServerLevel level, BlockPos center, int horizontal, int down, int up) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-horizontal, -down, -horizontal),
                center.offset(horizontal, up, horizontal))) {
            BlockState s = level.getBlockState(pos);
            if (s.is(Blocks.WATER) && s.getFluidState().isSource()) n++;
        }
        return n;
    }

    /** Spec #15 shift: "any water-bearing liquid (potion, stew, wine)" held in the main hand. */
    public static boolean holdingBendableLiquid(Player player) {
        return !emptiedContainer(player.getMainHandItem()).isEmpty();
    }

    /** The empty container a bent liquid leaves behind, or EMPTY if the stack is not bendable. */
    public static ItemStack emptiedContainer(ItemStack held) {
        if (held.getItem() instanceof PotionItem) return new ItemStack(Items.GLASS_BOTTLE);
        if (held.is(Items.MUSHROOM_STEW) || held.is(Items.BEETROOT_SOUP) || held.is(Items.RABBIT_STEW)
                || held.is(Items.SUSPICIOUS_STEW)) return new ItemStack(Items.BOWL);
        return ItemStack.EMPTY;
    }

    /** First water skin in the inventory (by item id, Plan B), or EMPTY. */
    public static ItemStack findSkin(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && WATER_SKIN_ID.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()))) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static boolean consumeSkinCharge(ServerPlayer player) {
        ItemStack skin = findSkin(player);
        return !skin.isEmpty() && WaterSkinItem.consume(skin, 1);
    }

    /** Adds charges to the first water skin; returns how many were actually added. */
    public static int fillSkin(ServerPlayer player, int charges) {
        ItemStack skin = findSkin(player);
        if (skin.isEmpty()) return 0;
        int before = WaterSkinItem.charges(skin);
        WaterSkinItem.fill(skin, charges);
        return WaterSkinItem.charges(skin) - before;
    }
}
```

- [ ] **Step 5: Implement `WaterCast`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterPassives;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Per-cast power, read once at the start of every water ability (spec 2.1 passives):
 * <ul>
 *   <li><b>Lunar attunement</b>: construct size scales with the moon — {@code constructScale}
 *       (about 2.0 at a full-moon night).</li>
 *   <li><b>Emotional state</b>: below 30% health constructs grow and aim degrades.</li>
 *   <li><b>Push and pull</b>: an offensive cast while the window is open hits harder and CLOSES
 *       the window (the cost discount was already applied by the gate).</li>
 *   <li><b>D1</b>: the caster's freeze — Novice slow, brittle and short-lived; Phase Change
 *       learned makes it instant ({@code PhaseChangeRules.freezeFor}).</li>
 * </ul>
 */
public final class WaterCast {
    /** "hold L" variants switch at this charge (ruling R-D5; R-INPUT: hold = charge). */
    public static final float HOLD_THRESHOLD = 0.6f;
    /** Plan A's emotionalAccuracyPenalty is a 0..1 fraction; this is its worst spread in degrees. */
    public static final float MAX_SPREAD_DEGREES = 12f;

    public record Power(float scale, float damageMultiplier, float spreadDegrees,
                        PhaseChangeRules.Freeze freeze, boolean phaseChangeLearned) {
        public float damage(float base) { return base * damageMultiplier * (0.75f + 0.25f * scale); }

        public int blocks(int base) { return Math.max(1, Math.round(base * scale)); }
    }

    private WaterCast() {}

    public static Power power(AbilityContext ctx, WaterAbility ability) {
        ServerPlayer player = ctx.player();
        WaterChiConditions.Inputs in = WaterChiSampler.inputsFor(player);
        float hp = player.getHealth() / Math.max(1f, player.getMaxHealth());
        float scale = clamp(WaterChiConditions.constructScale(in) * WaterPassives.emotionalScale(hp), 0.5f, 2.5f);
        float damage = 1f;
        if (ability.offensive() && pushPullOpen(player)) {
            damage = WaterPassives.pushPullDamageMultiplier(true);
            setPushPullWindow(player, 0L);
        }
        boolean learned = phaseChangeLearned(ctx.state());
        return new Power(scale, damage, WaterPassives.emotionalAccuracyPenalty(hp) * MAX_SPREAD_DEGREES,
                PhaseChangeRules.freezeFor(ctx.state().getTier(), learned), learned);
    }

    public static boolean phaseChangeLearned(BenderState state) {
        return state.hasLearned(WaterAbilityIds.id(WaterAbilityIds.PHASE_CHANGE));
    }

    /** The freeze a construct's owner commands right now (constructs have no AbilityContext). */
    public static PhaseChangeRules.Freeze freezeOf(ServerPlayer owner) {
        return BenderData.of(owner).resolve()
                .map(d -> PhaseChangeRules.freezeFor(d.state().getTier(), phaseChangeLearned(d.state())))
                .orElse(PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false));
    }

    public static boolean eclipseNow(ServerLevel level) { return LunarEclipseSchedule.isEclipse(level.getDayTime()); }

    public static boolean stripped(ServerPlayer player) { return WaterChiSampler.inputsFor(player).eclipseStripped(); }

    /** Lunar eclipse or koi-stripped: no waterbending at all, and constructs collapse. */
    public static boolean bendingNegated(ServerPlayer player) {
        return eclipseNow(player.serverLevel()) || stripped(player);
    }

    public static boolean pushPullOpen(ServerPlayer player) {
        return WaterProfiles.get(player).getPushPullWindowUntil() > player.serverLevel().getGameTime();
    }

    /** Called by a successful #4 / #12 deflection (spec 2.1 push and pull). */
    public static void openPushPullWindow(ServerPlayer player) {
        setPushPullWindow(player, player.serverLevel().getGameTime() + WaterPassives.PUSH_PULL_WINDOW_TICKS);
    }

    private static void setPushPullWindow(ServerPlayer player, long until) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setPushPullWindowUntil(until);
        WaterProfiles.save(player, profile);
    }

    /** The look vector, jittered by the emotional-state spread. */
    public static Vec3 aim(ServerPlayer player, float spreadDegrees) {
        Vec3 look = player.getLookAngle();
        if (spreadDegrees <= 0f) return look;
        RandomSource r = player.getRandom();
        float yaw = (r.nextFloat() * 2f - 1f) * spreadDegrees;
        float pitch = (r.nextFloat() * 2f - 1f) * spreadDegrees;
        return look.yRot((float) Math.toRadians(yaw)).xRot((float) Math.toRadians(pitch)).normalize();
    }

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
}
```

- [ ] **Step 6: Implement `WaterAbility`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterPhase;

/**
 * Base of every waterbending ability. One public class per family; its L / R / shift variants
 * are separate registered INSTANCES with their own ids (ruling R-D10 — it satisfies 1D's R-A,
 * whose point was that every registered type be a referenceable public class), each declaring
 * {@link #family()} = the root id and {@link #variant()} (1D R-INPUT). Tier comes from the family
 * row of the contract table ({@link WaterAbilityIds}); variants share it.
 *
 * <p>{@link #execute} runs on the server only (AbilityCaster). It computes {@link WaterCast.Power}
 * once, notifies a WaterBendingTarget the caster is aiming at (Plan C's canal lock, R-D12), then
 * delegates to {@link #run}.
 */
public abstract class WaterAbility implements ServerAbility {
    /**
     * @param castPhase the state of water this variant bends — what a WaterBendingTarget is told
     */
    public record Spec(String name, AbilityVariant variant, float chiCost, int cooldownTicks, WaterPhase castPhase) {}

    private final Spec spec;
    private final WaterAbilityIds.Family family;

    protected WaterAbility(Spec spec) {
        this.spec = spec;
        this.family = WaterAbilityIds.familyOf(spec.name());
        String expected = switch (spec.variant()) {
            case PRIMARY -> family.root();
            case MODIFIER -> family.modifier();
            case SHIFT -> family.shift();
        };
        if (!spec.name().equals(expected)) {
            throw new IllegalArgumentException(spec.name() + " is not the " + spec.variant()
                    + " variant of " + family.root() + " (expected " + expected + ")");
        }
    }

    public Spec spec() { return spec; }
    public String name() { return spec.name(); }
    public String familyName() { return family.root(); }
    public boolean offensive() { return WaterAbilityIds.isOffensive(spec.name()); }

    @Override public String id() { return WaterAbilityIds.id(spec.name()); }
    @Override public String family() { return WaterAbilityIds.id(family.root()); }
    @Override public AbilityVariant variant() { return spec.variant(); }
    @Override public Element element() { return Element.WATER; }
    @Override public MasteryTier requiredTier() { return family.tier(); }
    @Override public float chiCost() { return spec.chiCost(); }
    @Override public int cooldownTicks() { return spec.cooldownTicks(); }

    @Override
    public final void execute(AbilityContext ctx) {
        WaterCast.Power power = WaterCast.power(ctx, this);
        WaterWorldEdit.notifyTargetInSight(ctx.player(), spec.castPhase());
        run(ctx, power);
    }

    protected abstract void run(AbilityContext ctx, WaterCast.Power power);

    /** Spec "hold L": a charge at or above {@link WaterCast#HOLD_THRESHOLD}. */
    protected static boolean held(AbilityContext ctx) { return ctx.charge() >= WaterCast.HOLD_THRESHOLD; }
}
```

- [ ] **Step 7: Implement `WaterCastGate`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.ServerAbility;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterCastRules;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterSourceRules;
import com.avatarbending.core.water.WaterSourceScanner;
import com.avatarbending.server.CastGates;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Water's {@link CastGates.Gate}: gathers the world state and asks the pure
 * {@link WaterCastRules#decide} (spec 2.1, 2.3). A refusal shows its reason on the action bar and
 * spends nothing; an allowed cast gets the lunar / push-pull cost multiplier and, when a water
 * skin is the only source, consumes one charge after chi is spent.
 */
public final class WaterCastGate implements CastGates.Gate {
    public static final int SOURCE_SCAN_RADIUS = 8;

    @Override
    public CastGates.Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {
        if (!(ability instanceof WaterAbility water)) return CastGates.Verdict.ALLOW;
        ServerLevel level = player.serverLevel();
        long dayTime = level.getDayTime();
        WaterChiConditions.Inputs chi = WaterChiSampler.inputsFor(player);
        WaterSourceRules.SourceReport sources = WaterSourceScanner.scan(player, SOURCE_SCAN_RADIUS);
        WaterCastRules.Decision d = WaterCastRules.decide(new WaterCastRules.Inputs(
                water.name(), water.familyName(), LunarEclipseSchedule.isEclipse(dayTime),
                chi.eclipseStripped(), ArmBinding.isBound(player), sources, chi.coldBiome(),
                chi.raining() || chi.snowing(), WaterSources.holdingBendableLiquid(player),
                WaterConfig.BLOODBENDING_ENABLED.get(), LunarCalendar.isFullMoonNight(dayTime),
                WaterChiConditions.costMultiplier(chi), WaterCast.pushPullOpen(player)));
        if (!d.allowed()) {
            if (player.connection != null) player.displayClientMessage(Component.translatable(d.denyKey()), true);
            return CastGates.Verdict.deny(d.denyKey());
        }
        Runnable commit = d.consumeSkinCharge() ? () -> WaterSources.consumeSkinCharge(player) : () -> {};
        return new CastGates.Verdict(true, d.costMultiplier(), null, commit);
    }

    /** R-D2: the rite's counter is castable before Phase Change is learned — it is how it is learned. */
    @Override
    public boolean permitsUnlearned(ServerPlayer player, BenderState state, ServerAbility ability) {
        return ability instanceof WaterAbility w
                && WaterAbilityIds.PHASE_CHANGE_COUNTER.equals(w.name())
                && SpiritOasisRite.isRiteArmed(player.serverLevel(), player);
    }
}
```

- [ ] **Step 8: Implement `WaterAbilities` and hook it into `Abilities.bootstrap()`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.Element;
import com.avatarbending.server.CastGates;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers every waterbending ability (merge safety: water's own registration class, called by
 * ONE line in {@code Abilities.bootstrap()}) and water's cast gate. Families are added root first
 * so 1D's registry validation (a variant's family must already be registered, row E5) holds.
 */
public final class WaterAbilities {
    private static final List<WaterAbility> ALL = new ArrayList<>();

    private WaterAbilities() {}

    public static synchronized void registerAll(AbilityRegistry registry) {
        CastGates.register(Element.WATER, new WaterCastGate());
        for (WaterAbility ability : build()) {
            registry.register(ability);
            ALL.add(ability);
        }
    }

    public static synchronized List<WaterAbility> all() { return List.copyOf(ALL); }

    static List<WaterAbility> build() {
        List<WaterAbility> out = new ArrayList<>();
        // One line per family is appended by Tasks 8-16, in contract order.
        return out;
    }
}
```

In `ability/Abilities.bootstrap()`, add one line after the existing registrations (after 1D's
`FireAbilities` hook), inside the `if (bootstrapped) return; ... bootstrapped = true;` block:
```java
        com.avatarbending.ability.water.WaterAbilities.registerAll(REGISTRY);
```

- [ ] **Step 9: Wire `WaterChiSampler` into `BenderCapability.tickPlayer` (row E15)**

The merged regen line is one of two shapes. **If 1D Task 4 has landed**, it reads
```java
            if (state.getElement() == com.avatarbending.core.Element.FIRE) {
```
— insert directly before it, turning it into an `else if`:
```java
            if (state.getElement() == com.avatarbending.core.Element.WATER) {
                if (player.tickCount % 10 == 0) {
                    com.avatarbending.core.water.WaterChiSampler.tick(player, state.chi(), 10);
                }
            } else if (state.getElement() == com.avatarbending.core.Element.FIRE) {
```
**If only the foundation landed**, the line is still `state.chi().tick(0.25f, 1.0f); // element multipliers ...`
— replace it with:
```java
            if (state.getElement() == com.avatarbending.core.Element.WATER) {
                if (player.tickCount % 10 == 0) {
                    com.avatarbending.core.water.WaterChiSampler.tick(player, state.chi(), 10);
                }
            } else {
                state.chi().tick(0.25f, 1.0f); // fire's sampler arrives with 1D Task 4
            }
```
Ledger which shape was applied (`Task D6: BenderCapability water branch — shape <1|2>`) so the later
1D Task 4 merge knows to keep the water branch in front of the fire branch.

- [ ] **Step 10: Append the deny messages to `en_us.json`**

```json
  "message.avatarbending.water.eclipse": "The moon is hidden. Your waterbending is gone.",
  "message.avatarbending.water.arms_bound": "Your arms are bound. Only breath and footwork can bend.",
  "message.avatarbending.water.no_source": "There is no water within reach.",
  "message.avatarbending.water.bloodbending_disabled": "Bloodbending is disabled on this server.",
  "message.avatarbending.water.not_full_moon": "Bloodbending needs the full moon.",
  "message.avatarbending.water.needs_rain": "There is no rain to suspend.",
  "message.avatarbending.water.needs_snow": "There is no snow to pack.",
  "message.avatarbending.water.no_liquid": "You are not holding a liquid to bend."
```

- [ ] **Step 11: Write the GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.WaterAbility;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterCastRules;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.server.CastGates;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** The CastGates hook, water's gate and the water chi branch, exercised on real players. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterCastPathGameTests {
    private WaterCastPathGameTests() {}

    /** An UNREGISTERED probe (never added to the shared registry): lets the gate be tested before any family exists. */
    private static final class Probe extends WaterAbility {
        Probe(String name, AbilityVariant v) { super(new Spec(name, v, 5f, 10, WaterPhase.LIQUID)); }
        @Override protected void run(AbilityContext ctx, WaterCast.Power power) {}
    }

    private static final Probe STREAM = new Probe("stream_the_water", AbilityVariant.PRIMARY);
    private static final Probe KICK = new Probe("water_whip_kick", AbilityVariant.SHIFT);

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void gateAllowsWithASourceAndRefusesWithout(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer near = caster(h, 2, 1, 2, 0f, 0f);
        BenderState s1 = water(near, MasteryTier.NOVICE, "stream_the_water");
        CastGates.Verdict ok = CastGates.check(near, s1, STREAM, 0f);
        h.assertTrue(ok.allowed(), "a pool within reach must allow Stream the Water");
        h.assertTrue(ok.costMultiplier() > 0f, "cost multiplier must be positive");

        ServerPlayer far = caster(h, 14, 30, 10, 0f, 0f);   // high in the air, no water within 8
        BenderState s2 = water(far, MasteryTier.NOVICE, "stream_the_water");
        CastGates.Verdict none = CastGates.check(far, s2, STREAM, 0f);
        h.assertFalse(none.allowed(), "no water in range must refuse");
        h.assertTrue(WaterCastRules.DENY_NO_SOURCE.equals(none.denyKey()), "reason must be no_source, got " + none.denyKey());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void armsBoundRefusesArmsButNotTheWaterKick(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water", "water_whip");
        ArmBinding.bind(caster, 200);
        h.assertTrue(ArmBinding.isBound(caster), "setup: arms must be bound");
        h.assertFalse(CastGates.check(caster, state, STREAM, 0f).allowed(), "arm bending must be refused while bound");
        h.assertTrue(CastGates.check(caster, state, KICK, 0f).allowed(), "the water kick (D6) is lower-body bending");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_ECLIPSE)
    public static void eclipseRefusesAndCollapsesTheChiBranch(GameTestHelper h) {
        eclipseNight(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "stream_the_water");
        CastGates.Verdict v = CastGates.check(caster, state, STREAM, 1f);
        h.assertFalse(v.allowed(), "a lunar eclipse must refuse waterbending");
        h.assertTrue(WaterCastRules.DENY_ECLIPSE.equals(v.denyKey()), "reason must be the eclipse");

        state.chi().spend(50f);
        float before = state.chi().get();
        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, caster));
        h.assertTrue(state.chi().get() == before,
                "no chi regenerates for a waterbender during an eclipse (" + before + " -> " + state.chi().get() + ")");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterChiRegenGoesThroughTheWaterSampler(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE);
        state.chi().spend(50f);
        float before = state.chi().get();
        float expected = Math.min(state.chi().getMax(), before + 0.2f * 10 * WaterChiSampler.multiplierFor(caster));

        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, caster));

        h.assertTrue(Math.abs(state.chi().get() - expected) < 1e-3f,
                "water regen must be WaterChiSampler's (expected " + expected + ", got " + state.chi().get() + ")");
        h.succeed();
    }
}
```
(`caster.tickCount` is 0 for a player the level never ticked, so `tickCount % 10 == 0` holds and the
branch runs once. `0.2f * 10` is Plan A's documented base regen "0.2/tick like FireChiSampler" times
the 10-tick batch; if Task 1 found a different base, use `WaterChiSampler`'s constant here.)

- [ ] **Step 12: Run, then prove the guards can fail**

Run BUILD, UNIT (registry tests still pass — `WaterAbilities.build()` is empty), GAMETEST (+4).
Break-to-red, restoring after each:
1. In `BenderCapability` swap the water branch body for `state.chi().tick(0.25f, 1.0f);`. Expected RED:
   `eclipserefusesandcollapsesthechibranch failed! no chi regenerates for a waterbender during an eclipse` and
   `waterchiregengoesthroughthewatersampler failed! water regen must be WaterChiSampler's`.
2. In `WaterCastGate.check` pass `false` for the `armsBound` argument. Expected RED:
   `armsboundrefusesarmsbutnotthewaterkick failed! arm bending must be refused while bound`.
3. In `AbilityCaster` remove the `if (!verdict.allowed()) return false;` line; this is proven red by
   Task 17's eclipse sweep (`everyFamilyIsRefusedDuringALunarEclipse`) — note it here, re-check there.

- [ ] **Step 13: Commit**

```bash
git add src/main/java/com/avatarbending/server/CastGates.java src/main/java/com/avatarbending/server/AbilityCaster.java src/main/java/com/avatarbending/ability/water/ArmBinding.java src/main/java/com/avatarbending/ability/water/WaterSources.java src/main/java/com/avatarbending/ability/water/WaterCast.java src/main/java/com/avatarbending/ability/water/WaterCastGate.java src/main/java/com/avatarbending/ability/water/WaterAbility.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/ability/Abilities.java src/main/java/com/avatarbending/core/BenderCapability.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/WaterCastPathGameTests.java
git commit -m "feat(water): CastGates hook in AbilityCaster, water gate, per-cast power, chi sampler wiring

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 7: `WaterConstruct` — the phase-changing water mass on 1D's `BendingConstruct`

- Amendment (Task 1, E6): `BendingConstruct.spawn` is `spawn(ServerLevel, EntityType<T>, ServerPlayer owner, ResourceLocation abilityId, Vec3 pos, int lifeTicks, Consumer<? super T> beforeAdd)` (6-arg form without `beforeAdd` too). Add a `ResourceLocation abilityId` parameter to `WaterConstruct.spawnFor` (callers pass `ctx.abilityId()`), and set brittleness, size and phase inside `beforeAdd` so the entity joins the level with them.
- Amendment (Task 1, E6): `transferTo` calls `configure(newOwner, abilityId(), Math.max(life, 40))`.
- Amendment (Task 1, R-T1-7): delete `waterOwnerId`, `boundOwner`, `bindOwner`, the `ownerId()` method (the base already declares `public UUID ownerId()`; the plan's version would silently override it) and the `WaterOwner` NBT key (the base saves `Owner`). `waterOwner()` becomes `return owner();` (1D's `owner()` returns the live reference first, so detached GameTest players resolve). `isOwnedBy(Entity e)` becomes a public alias `return isOwner(e);`. `remove(...)`/`transferTo` read the previous owner from `ownerId()`.
- Amendment (Task 1, E13): sustained VFX use the construct's own emitter: `vfx = vfx().start(spec)` (BendingConstruct's protected `vfx()`, which also reaches the owner when the owner is not tracking the entity), not `WaterVfx.emitterFor(this)`. Call it before `discard()`. The 2-tick update cadence satisfies the 10 s lease.
- Amendment (Task 1): hits on living targets go through `damageOnce(target, amount, damageSource())` (or `damageOnce(parent, part, ...)` for multi-part creatures, or `hitOnce(box, amount, source)` for sweeps) and every side effect of a hit (knockback, slowness, freeze ticks, `clearFire`) is gated on the boolean it returns - 1D milestone M1: a refused hit does nothing. Applies to every construct in Tasks 8-16.
- Amendment (Task 1): `EntityType.Builder.clientTrackingRange(...)` is in CHUNKS. Use `4` (64 blocks, as 1D's `fire_projectile`) for every water construct type in Tasks 7-16, not `64`. Base defaults to know: noGravity on, not pickable/pushable/attackable, never changes dimension. Water renderers stay in `client/water/WaterConstructRenderers`; do not edit 1D's `client/ConstructRenderers`.

Water spec 2 "The phase-change rule": every ability that produces a body of water accepts R to
freeze it; frozen constructs are hard and persistent, liquid ones fast and controllable. Master spec
5.4 "Construct" tier: a real server entity rendered with a block model. `WaterConstruct` extends
1D's `BendingConstruct` (row E6) and adds what every water construct shares: a **synced phase and
size**, an **owner reference that survives GameTest players** (1D's `owner()` resolves through the
player list, which never contains a detached test player — row "BendingConstruct.owner()" in Task 1),
**D1 set time** (`requestPhase(ICE, freeze.setTicks)`), **eclipse collapse** (spec 2.1: "existing
constructs collapse"), **held-water tracking** for Plan A's conductivity passive
(`HeldWaterTracker`), and a **sustained VFX handle** (row E13; liquid and vapor are water_drop
particles re-sent every 2 ticks as the construct moves; ICE stops the handle and the client renders
the vanilla ice block model — ruling R-D7). `WaterMassConstruct` is the held mass of #1.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/water/WaterConstruct.java`
- Create: `src/main/java/com/avatarbending/entity/water/WaterMassConstruct.java`
- Create: `src/main/java/com/avatarbending/entity/water/WaterConstructs.java`
- Modify: `src/main/java/com/avatarbending/registry/WaterEntities.java` (append `WATER_MASS`)
- Create: `src/main/java/com/avatarbending/client/water/WaterConstructRenderer.java`
- Create: `src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (entity name)
- Test: `src/main/java/com/avatarbending/gametest/water/WaterConstructGameTests.java`

**Interfaces:**
- Consumes: E6 `BendingConstruct` (`spawn`, `configure`, `owner()`, `constructTick`, `onExpire`, `life`, NBT hooks), E13 `VfxHandle`; `WaterPhase`, `HeldWaterTracker` (A); `WaterVfx` (5), `WaterCast.eclipseNow/stripped/freezeOf` (6), `WaterSoundCues` (3), `WaterWorldEdit.applyWater/budget` (4)
- Produces: `WaterConstruct.spawnFor(ServerLevel, EntityType<T>, ServerPlayer, Vec3, int life, WaterPhase, float size)`, `bindOwner`, `waterOwner()`, `ownerId()`, `isOwnedBy(Entity)`, `phase()`, `size()`, `setSize`, `rendersAsBlock()`, `setPhaseNow`, `requestPhase(WaterPhase, int)`, `isSetting()`, `transferTo(ServerPlayer)`, `collapse()`, `holdsWater()`, protected `waterTick(@Nullable ServerPlayer)`, `vfxSpec()`, `onPhaseChanged`, `damageSource()`; `WaterMassConstruct` (`setVolume`, `volume`, `addOrigin`, `origins`); `WaterConstructs.ownedBy`, `heldMass`, `refreshHeld`; `WaterEntities.WATER_MASS`; `WaterConstructRenderer`

- [ ] **Step 1: Implement `WaterConstruct`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.BendingConstruct;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Base of every waterbending construct (see the task text above for the full contract). Server
 * logic runs in {@link #constructTick} (1D's BendingConstruct tick, server side only); the client
 * only reads the synced phase and size to pick a model.
 */
public abstract class WaterConstruct extends BendingConstruct {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(WaterConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE =
            SynchedEntityData.defineId(WaterConstruct.class, EntityDataSerializers.FLOAT);

    @Nullable private UUID waterOwnerId;
    @Nullable private ServerPlayer boundOwner;
    @Nullable private WaterPhase pendingPhase;
    private int pendingTicks;
    @Nullable private VfxHandle vfx;
    /** D1: Novice ice is brittle — ice damage is scaled by (1 - brittleness / 2). */
    protected float brittleness;

    protected WaterConstruct(EntityType<? extends WaterConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, WaterPhase.LIQUID.ordinal());
        this.entityData.define(DATA_SIZE, 1f);
    }

    /** Spawns through 1D's {@code BendingConstruct.spawn} and binds owner, size and phase. */
    public static <T extends WaterConstruct> T spawnFor(ServerLevel level, EntityType<T> type, ServerPlayer owner,
                                                        Vec3 pos, int lifeTicks, WaterPhase phase, float size) {
        T construct = BendingConstruct.spawn(level, type, owner, pos, lifeTicks);
        construct.bindOwner(owner);
        construct.brittleness = WaterCast.freezeOf(owner).brittleness();
        construct.setSize(size);
        construct.setPhaseNow(phase);
        return construct;
    }

    public void bindOwner(ServerPlayer owner) {
        this.boundOwner = owner;
        this.waterOwnerId = owner.getUUID();
    }

    /** 1D's player-list lookup first; else the directly bound player (GameTest casters, R-D11). */
    @Nullable
    public ServerPlayer waterOwner() {
        ServerPlayer viaEngine = owner();
        if (viaEngine != null) return viaEngine;
        return boundOwner != null && !boundOwner.isRemoved() ? boundOwner : null;
    }

    @Nullable public UUID ownerId() { return waterOwnerId; }

    public boolean isOwnedBy(Entity entity) { return waterOwnerId != null && waterOwnerId.equals(entity.getUUID()); }

    public WaterPhase phase() {
        WaterPhase[] all = WaterPhase.values();
        return all[Math.max(0, Math.min(all.length - 1, this.entityData.get(DATA_PHASE)))];
    }

    public float size() { return this.entityData.get(DATA_SIZE); }

    public void setSize(float size) { this.entityData.set(DATA_SIZE, Math.max(0.1f, Math.min(4f, size))); }

    public boolean isSetting() { return pendingPhase != null; }

    /** Changes phase now (Phase Change, counter-phase, a finished D1 set). */
    public void setPhaseNow(WaterPhase phase) {
        pendingPhase = null;
        WaterPhase old = phase();
        this.entityData.set(DATA_PHASE, phase.ordinal());
        if (holdsWater() && waterOwnerId != null) HeldWaterTracker.set(waterOwnerId, phase);
        if (old != phase && level() instanceof ServerLevel server) {
            WaterSoundCues.play(server, position(), switch (phase) {
                case ICE -> WaterSoundCues.Cue.ICE_FREEZE;
                case VAPOR -> WaterSoundCues.Cue.STEAM;
                case LIQUID -> WaterSoundCues.Cue.IMPACT;
            }, 0.7f);
            onPhaseChanged(old, phase);
        }
    }

    /** D1: the phase "sets" over {@code setTicks} (Novice freeze is slow; 0 = instant). */
    public void requestPhase(WaterPhase phase, int setTicks) {
        if (setTicks <= 0) {
            setPhaseNow(phase);
        } else {
            pendingPhase = phase;
            pendingTicks = setTicks;
        }
    }

    /** Counter-phase (#13 R): the construct now belongs to {@code newOwner}. */
    public void transferTo(ServerPlayer newOwner) {
        UUID previous = waterOwnerId;
        configure(newOwner, Math.max(life, 40));
        bindOwner(newOwner);
        if (level() instanceof ServerLevel server && previous != null && holdsWater()) {
            WaterConstructs.refreshHeld(server, previous, position());
        }
        if (holdsWater()) HeldWaterTracker.set(newOwner.getUUID(), phase());
    }

    /** True for constructs the owner is "holding" (conductivity, Plan A's HeldWaterTracker). */
    public boolean holdsWater() { return false; }

    /**
     * Whether the ICE phase is drawn as the vanilla ice block model (master 5.4 construct tier).
     * Diffuse ice — frozen rain, ice-spear tendril tips — stays particles instead.
     */
    public boolean rendersAsBlock() { return true; }

    protected void onPhaseChanged(WaterPhase from, WaterPhase to) {}

    protected abstract void waterTick(@Nullable ServerPlayer owner);

    /** The sustained effect for LIQUID / VAPOR phases; ICE renders as a block model instead. */
    protected VfxSpec vfxSpec() {
        return WaterVfx.burst(position().add(0, size() * 0.5, 0), phase(), (int) (6 + 6 * size()), 0.3 * size());
    }

    protected DamageSource damageSource() {
        return WaterDamage.source((ServerLevel) level(), this, waterOwner());
    }

    /** D1: brittle ice hits softer. */
    protected float iceDamage(float base) { return base * (1f - brittleness * 0.5f); }

    @Override
    protected final void constructTick() {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = waterOwner();
        if (WaterCast.eclipseNow(level) || (owner != null && WaterCast.stripped(owner))) {
            collapse();
            return;
        }
        if (pendingPhase != null && --pendingTicks <= 0) setPhaseNow(pendingPhase);
        waterTick(owner);
        if (!isRemoved()) tickVfx();
    }

    private void tickVfx() {
        if (phase() == WaterPhase.ICE && rendersAsBlock()) {
            stopVfx();
            return;
        }
        if (tickCount % 2 != 0) return;
        VfxSpec spec = vfxSpec();
        if (vfx == null) vfx = WaterVfx.emitterFor(this).start(spec);
        else vfx.update(spec);
    }

    private void stopVfx() {
        if (vfx != null) {
            vfx.stop();
            vfx = null;
        }
    }

    /** Spec 2.1 lunar eclipse: "existing constructs collapse". Also used when a mass loses its bender. */
    public void collapse() {
        if (level() instanceof ServerLevel server) {
            WaterSoundCues.play(server, position(),
                    phase() == WaterPhase.ICE ? WaterSoundCues.Cue.ICE_SHATTER : WaterSoundCues.Cue.IMPACT, 0.6f);
        }
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        stopVfx();
        super.remove(reason);
        if (level() instanceof ServerLevel server && holdsWater() && waterOwnerId != null) {
            WaterConstructs.refreshHeld(server, waterOwnerId, position());
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_PHASE, tag.getInt("WaterPhase"));
        this.entityData.set(DATA_SIZE, tag.contains("WaterSize") ? tag.getFloat("WaterSize") : 1f);
        if (tag.hasUUID("WaterOwner")) waterOwnerId = tag.getUUID("WaterOwner");
        brittleness = tag.getFloat("Brittleness");
        if (tag.contains("PendingPhase")) {
            WaterPhase[] all = WaterPhase.values();
            pendingPhase = all[Math.max(0, Math.min(all.length - 1, tag.getInt("PendingPhase")))];
            pendingTicks = tag.getInt("PendingTicks");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("WaterPhase", phase().ordinal());
        tag.putFloat("WaterSize", size());
        if (waterOwnerId != null) tag.putUUID("WaterOwner", waterOwnerId);
        tag.putFloat("Brittleness", brittleness);
        if (pendingPhase != null) {
            tag.putInt("PendingPhase", pendingPhase.ordinal());
            tag.putInt("PendingTicks", pendingTicks);
        }
    }
}
```

- [ ] **Step 2: Implement `WaterMassConstruct` and `WaterConstructs`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * #1 Stream the Water's held mass: "draw a mass from any source and hold it orbiting the lead
 * hand". Remembers the real source blocks it was drawn from so shift can return it (5.4: water is
 * moved, not conjured). A mass whose bender is gone collapses; one that simply times out falls
 * where it hangs, wetting the block below (hydrate / extinguish / mud via WaterWorldEdit).
 */
public class WaterMassConstruct extends WaterConstruct {
    public static final int LIFE_TICKS = 1200;
    public static final int MAX_VOLUME = 8;

    private final List<Long> origins = new ArrayList<>();
    private int volume = 1;

    public WaterMassConstruct(EntityType<? extends WaterMassConstruct> type, Level level) {
        super(type, level);
    }

    public void setVolume(int blocks) {
        volume = Math.max(1, Math.min(MAX_VOLUME, blocks));
        setSize(0.5f + 0.25f * volume);
    }

    public int volume() { return volume; }

    public void addOrigin(BlockPos pos) { origins.add(pos.asLong()); }

    public List<BlockPos> origins() {
        List<BlockPos> out = new ArrayList<>(origins.size());
        for (long l : origins) out.add(BlockPos.of(l));
        return out;
    }

    @Override public boolean holdsWater() { return true; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null) {
            collapse();
            return;
        }
        double t = tickCount * 0.25;
        Vec3 hand = owner.getEyePosition().add(owner.getLookAngle().scale(1.6))
                .add(Math.cos(t) * 0.35, -0.35 + Math.sin(t * 0.5) * 0.12, Math.sin(t) * 0.35);
        setPos(hand.x, hand.y - size() * 0.5, hand.z);
    }

    @Override
    protected void onExpire() {
        ServerPlayer owner = waterOwner();
        if (owner != null && phase() == WaterPhase.LIQUID && level() instanceof ServerLevel server) {
            BlockPos below = blockPosition().below();
            WaterWorldEdit.applyWater(server, owner, below, Direction.UP, WaterWorldEdit.budget(1), WaterCast.freezeOf(owner));
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        volume = Math.max(1, tag.getInt("Volume"));
        origins.clear();
        for (long l : tag.getLongArray("Origins")) origins.add(l);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Volume", volume);
        tag.putLongArray("Origins", origins);
    }
}
```

```java
package com.avatarbending.entity.water;

import com.avatarbending.core.water.HeldWaterTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Owner-side lookups for water constructs (entities are the source of truth — no static maps). */
public final class WaterConstructs {
    public static final double SEARCH_RADIUS = 32;

    private WaterConstructs() {}

    public static <T extends WaterConstruct> List<T> ownedBy(ServerPlayer owner, Class<T> type) {
        return owner.serverLevel().getEntitiesOfClass(type, owner.getBoundingBox().inflate(SEARCH_RADIUS),
                c -> c.isAlive() && c.isOwnedBy(owner));
    }

    @Nullable
    public static WaterMassConstruct heldMass(ServerPlayer owner) {
        return ownedBy(owner, WaterMassConstruct.class).stream()
                .min(Comparator.comparingDouble(c -> c.distanceToSqr(owner))).orElse(null);
    }

    /** Re-derives Plan A's HeldWaterTracker for {@code owner} from the constructs still alive. */
    public static void refreshHeld(ServerLevel level, UUID owner, Vec3 near) {
        List<WaterConstruct> held = level.getEntitiesOfClass(WaterConstruct.class,
                new AABB(near, near).inflate(SEARCH_RADIUS),
                c -> c.isAlive() && c.holdsWater() && owner.equals(c.ownerId()));
        if (held.isEmpty()) HeldWaterTracker.clear(owner);
        else HeldWaterTracker.set(owner, held.get(0).phase());
    }
}
```

- [ ] **Step 3: Register the entity type (append to `registry/WaterEntities`)**

```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterMassConstruct>> WATER_MASS =
            ENTITIES.register("water_mass", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterMassConstruct>of(
                            com.avatarbending.entity.water.WaterMassConstruct::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f).clientTrackingRange(64).updateInterval(1).build("water_mass"));
```
(Add `import net.minecraft.world.entity.EntityType; import net.minecraft.world.entity.MobCategory; import net.minecraftforge.registries.RegistryObject;` if Plan A's empty class lacks them.)

Lang (`en_us.json`): `"entity.avatarbending.water_mass": "Water Mass"`.

- [ ] **Step 4: Implement the renderer and its registration**

```java
package com.avatarbending.client.water;

import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;

/**
 * Master spec 5.4 construct tier: a frozen construct is drawn with the vanilla ice block model,
 * scaled to the synced size. Liquid and vapor constructs draw nothing here — the server streams
 * their water_drop particles through the sustained emitter (R-D7).
 */
public class WaterConstructRenderer<T extends WaterConstruct> extends EntityRenderer<T> {
    private final BlockRenderDispatcher blocks;

    public WaterConstructRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0f;
    }

    @Override
    public void render(T entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        if (entity.phase() == WaterPhase.ICE && entity.rendersAsBlock()) {
            float s = entity.size();
            pose.pushPose();
            pose.translate(-0.5 * s, 0.0, -0.5 * s);
            pose.scale(s, s, s);
            blocks.renderSingleBlock(Blocks.ICE.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return InventoryMenu.BLOCK_ATLAS; }
}
```

```java
package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Renderers for every water construct (one line per construct type; Tasks 8-16 append). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterConstructRenderers {
    private WaterConstructRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WaterEntities.WATER_MASS.get(), WaterConstructRenderer::new);
    }
}
```

- [ ] **Step 5: Write the GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** The shared construct contract: D1 set time, held-water tracking, eclipse collapse, persistence. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterConstructGameTests {
    private WaterConstructGameTests() {}

    private static WaterMassConstruct spawnMass(GameTestHelper h, ServerPlayer owner) {
        return WaterConstruct.spawnFor(h.getLevel(), WaterEntities.WATER_MASS.get(), owner,
                owner.getEyePosition().add(0, 0, 1.6), 400, WaterPhase.LIQUID, 1f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void noviceFreezeSetsSlowlyAndTracksHeldIce(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster);
        h.assertTrue(HeldWaterTracker.holdsLiquid(caster.getUUID()), "a held liquid mass must be tracked");

        mass.requestPhase(WaterPhase.ICE, 20);
        h.runAfterDelay(5, () -> {
            h.assertTrue(mass.phase() == WaterPhase.LIQUID && mass.isSetting(), "D1: a Novice freeze is still setting at 5 ticks");
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(mass.phase() == WaterPhase.ICE, "the freeze must have set by 25 ticks");
            h.assertTrue(HeldWaterTracker.phaseOf(caster.getUUID()) == WaterPhase.ICE, "tracker must follow the phase");
            h.assertFalse(HeldWaterTracker.holdsLiquid(caster.getUUID()), "frozen water no longer conducts (spec 2.1)");
            mass.discard();
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_ECLIPSE)
    public static void constructsCollapseDuringALunarEclipse(GameTestHelper h) {
        eclipseNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.MASTER);
        spawnMass(h, caster);
        h.runAfterDelay(3, () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "every water construct must collapse in an eclipse");
            h.assertFalse(HeldWaterTracker.holdsLiquid(caster.getUUID()), "and the bender no longer holds water");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void phaseSizeAndOwnerSurviveSaveAndLoad(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster);
        mass.setPhaseNow(WaterPhase.ICE);
        mass.setVolume(3);
        CompoundTag tag = mass.saveWithoutId(new CompoundTag());
        WaterMassConstruct copy = WaterEntities.WATER_MASS.get().create(h.getLevel());
        h.assertTrue(copy != null, "setup: entity type must create");
        copy.load(tag);
        h.assertTrue(copy.phase() == WaterPhase.ICE, "phase must persist");
        h.assertTrue(Math.abs(copy.size() - mass.size()) < 1e-6f, "size must persist");
        h.assertTrue(copy.volume() == 3, "volume must persist");
        h.assertTrue(copy.isOwnedBy(caster), "owner must persist");
        mass.discard();
        h.succeed();
    }
}
```

- [ ] **Step 6: Run and prove the guards can fail**

Run BUILD, GAMETEST (+3). Break-to-red, restoring after each:
1. In `WaterConstruct.constructTick` delete the eclipse `collapse(); return;` block. Expected RED:
   `constructscollapseduringalunareclipse failed! every water construct must collapse in an eclipse`.
2. In `requestPhase` make it always call `setPhaseNow(phase)`. Expected RED:
   `noviceFreezeSetsSlowlyAndTracksHeldIce ... D1: a Novice freeze is still setting at 5 ticks`.
(If Plan A's `freezeFor(NOVICE, false).setTicks()` is not 20, the test's 20 is its own explicit
request, so it stays valid.)

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/entity/water/WaterConstruct.java src/main/java/com/avatarbending/entity/water/WaterMassConstruct.java src/main/java/com/avatarbending/entity/water/WaterConstructs.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderer.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/WaterConstructGameTests.java
git commit -m "feat(water): WaterConstruct on BendingConstruct - synced phase, D1 set time, eclipse collapse

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 8: #1 Stream the Water and #2 Water Bullet (+ the water projectile construct)

- Amendment (Task 7, DONE 2026-10-02; the REAL `WaterConstruct` API - code against this, not the Task 7 Produces list). Package `com.avatarbending.entity.water`; entity type `WaterEntities.WATER_MASS` (`avatarbending:water_mass`, tracking range 4 chunks) is the only type registered so far - append yours to `registry/WaterEntities` and a renderer line to `client/water/WaterConstructRenderers`.
  - `static <T extends WaterConstruct> T spawnFor(ServerLevel, EntityType<T>, ServerPlayer owner, ResourceLocation abilityId, Vec3 pos, int lifeTicks, WaterPhase phase, float size)` (abilityId is the 4th argument; pass `ctx.abilityId()`). Brittleness (from `WaterCast.freezeOf(owner)`), size and phase are set before the entity joins the level; a construct spawned as ICE plays no freeze cue and does not call `onPhaseChanged`; a `holdsWater()` construct registers in `HeldWaterTracker` at spawn. There is NO `bindOwner` and NO `ownerId()` override.
  - Owner: `@Nullable ServerPlayer waterOwner()` (= the base's protected `owner()`: live reference first, then the player list); `boolean isOwnedBy(Entity)` (= base `isOwner`); `UUID ownerId()` is 1D's (`@Nullable`, saved as `Owner`); `abilityId()` and `lifeTicks()` are 1D's. Subclasses may call the base's `owner()` / `isOwner` / `vfx()` / `hitOnce` / `damageOnce` / `moveByDelta` directly.
  - Phase: `WaterPhase phase()`, `float size()`, `void setSize(float)` (clamped to `MIN_SIZE` 0.1 .. `MAX_SIZE` 4, non-finite becomes 1), `boolean isSetting()`, `void setPhaseNow(WaterPhase)` (sound cue + `onPhaseChanged(from, to)` only when the phase changes), `void requestPhase(WaterPhase, int setTicks)` (0 = instant; otherwise a D1 pending set that finishes in `constructTick` and is saved in NBT), `void transferTo(ServerPlayer)` (calls `configure(newOwner, abilityId(), max(life, TRANSFER_MIN_LIFE = 40))`, restarts the sustained VFX against the new owner, moves the held-water tracking), `void collapse()` (shatter/splash cue then `discard()`), `boolean holdsWater()` (default false; override true for held masses), `boolean rendersAsBlock()` (default true).
  - Hooks for subclasses: `protected abstract void waterTick(@Nullable ServerPlayer owner)` (`constructTick` is FINAL in `WaterConstruct`; it runs the eclipse / koi-strip collapse first, so `waterTick` is never called in an eclipse; `owner` is null when the owner is offline, so decide yourself whether to `collapse()`), `protected void onPhaseChanged(WaterPhase from, WaterPhase to)`, `protected VfxSpec vfxSpec()` (default `WaterVfx.burst`; sent every 2nd tick through the construct's own `vfx()`, and stopped while ICE and `rendersAsBlock()`), `protected DamageSource damageSource()` (`WaterDamage.source(level, this, waterOwner())`), `protected float brittleness`, `public float iceDamage(float base)` = `base * (1 - brittleness / 2)` (PUBLIC so tests can call it), and the base's `onExpire()` (override it; `WaterMassConstruct` drops its water on the block below).
  - NBT keys written by the base: `WaterPhase`, `WaterSize`, `Brittleness`, and `PendingPhase` / `PendingTicks` while a set is pending (plus 1D's `Life`, `Owner`, `Ability`). Subclass keys must not reuse these.
  - The per-tick collapse check is `WaterCast.eclipseNow(level) || WaterCast.bendingNegated(owner)` (NOT `WaterCast.stripped`, which runs `inputsFor` and its block scan every tick).
  - `WaterMassConstruct`: `LIFE_TICKS` 1200, `MAX_VOLUME` 8, `setVolume(int)` (size = `0.5 + 0.25 * volume`), `volume()`, `addOrigin(BlockPos)` (capped at 64), `origins()`; it orbits the owner's lead hand in `waterTick` and collapses when the owner is offline.
  - `WaterConstructs.ownedBy(ServerPlayer, Class<T>)`, `heldMass(ServerPlayer)`, `refreshHeld(ServerLevel, UUID owner, Vec3 near)` (re-derives `HeldWaterTracker` from the live constructs; `remove()` calls it for `holdsWater()` constructs).
  - Test pattern: `WaterConstructGameTests.spawnMass` = `spawnFor(h.getLevel(), WaterEntities.WATER_MASS.get(), caster, ABILITY, eye.add(0, 0, 1.6), life, WaterPhase.LIQUID, 1f)`. Renderer: `client.water.WaterConstructRenderer<T extends WaterConstruct>` draws the vanilla ice block when `phase() == ICE && rendersAsBlock()` (not visually verified: no GUI).
- Amendment (Task 1, R-T1-6): widen `AbilityGameTestSupport.cullStrays` from `FireProjectileConstruct` to `BendingConstruct` (one type token; ledger it as a gametest-code touch) so a missed water projectile cannot fly into a neighbouring test (1D milestone M2).
- Amendment (Task 1): `WaterProjectileConstruct` should match 1D's projectile template `entity/fire/FireProjectileConstruct` behaviour (R-PROJ): exclude the owner AND the owner's vehicle/passengers from hits (m2), hit multi-part creatures through their parts with `damageOnce(parent, part, ...)`, gate knockback/slowness/freeze/`clearFire` on the hit landing (M1), spawn at a muzzle offset with a wall-clip guard (`FireProjectileConstruct.MUZZLE_OFFSET`, 1D test 4f591eb), and use `ProjectileMath.lifeTicksFor(range, speed, margin)` so it flies exactly its range (m3). `spawnFor` takes `ctx.abilityId()` (Task 7 amendment).
- Amendment (Task 1, animation, R-T1-9): Stream the Water = WS-1 figs 1-3 / fig 3 hold / fig 4, keyed from the scroll, NOT from Pakku's title-card still (pose doc discrepancy 2: that still is a deep-stance arc). Water Bullet = WS-8 fig 21 -> 22 (strongest); WS-7 Press is an optional hold-L compress beat (inference, no spec cite).

Spec section 2 Novice rows 1-2. Stream draws REAL source blocks into a held mass (5.4), R freezes the
held mass with the D1 set time, shift returns it to the very blocks it came from. Water Bullet drives
the held mass out (or draws one block if nothing is held); hold L is the wave-like blast; R throws it
frozen — an ice slug that shatters brittle blocks and **leaves ice on impact, seeded on the struck
face** (CONTROLLER_RULES 7 — the test fires horizontally at a +Z wall, the case a downward-only test
hid in 1A); shift is the cheap snow-biome snowball.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/water/WaterProjectileConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/water/StreamTheWater.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterBullet.java`
- Modify: `src/main/java/com/avatarbending/ability/water/WaterAbilities.java` (2 lines in `build()`)
- Modify: `src/main/java/com/avatarbending/registry/WaterEntities.java` (append `WATER_PROJECTILE`)
- Modify: `src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java` (1 line)
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (entity name)
- Test: `src/main/java/com/avatarbending/gametest/water/StreamAndBulletGameTests.java`

**Interfaces:**
- Consumes: Tasks 3-7 (`WaterDamage`, `WaterWorldEdit.drawSource/placeWater/freeze/placeIce/shatterBrittle/splash/notifyTarget`, `WaterVfx`, `WaterSoundCues`, `WaterAbility`, `WaterCast`, `WaterSources`, `WaterConstruct`, `WaterMassConstruct`, `WaterConstructs.heldMass`); `ProjectileUtil.getEntityHitResult` (vanilla); `PhaseChangeRules.freezeFor` (A)
- Produces: `WaterProjectileConstruct` (`Kind` enum with `baseDamage()`, `launch(Kind, Vec3, float)`, `redirect(Vec3)`, `kind()`, `velocity()`, `LIFE_TICKS`); `StreamTheWater.family()`, `StreamTheWater.drawMass(ServerPlayer, float, WaterCast.Power)`; `WaterBullet.family()`, `WaterBullet.fire(ServerPlayer, WaterProjectileConstruct.Kind, WaterPhase, float size, WaterCast.Power)`; `WaterEntities.WATER_PROJECTILE`; ids `stream_the_water`, `stream_the_water_freeze`, `stream_the_water_return`, `water_bullet`, `water_bullet_frozen`, `water_bullet_snowball`

- [ ] **Step 1: Write the failing GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #1 Stream the Water and #2 Water Bullet through AbilityCaster.tryCast. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class StreamAndBulletGameTests {
    private StreamAndBulletGameTests() {}

    private static int poolWater(GameTestHelper h) {
        return countBlocks(h, Blocks.WATER, new BlockPos(2, 1, 5), new BlockPos(3, 1, 6));
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void streamDrawsARealSourceAndRFreezesTheHeldMass(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(poolWater(h) == 4, "setup: four sources");

        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "the draw must be accepted");
        h.assertTrue(poolWater(h) == 3, "a tap must take exactly one real source block, left " + poolWater(h));
        List<WaterMassConstruct> masses = inTest(h, WaterMassConstruct.class);
        h.assertTrue(masses.size() == 1 && masses.get(0).phase() == WaterPhase.LIQUID, "one liquid mass must be held");
        WaterMassConstruct mass = masses.get(0);
        h.assertTrue(mass.origins().size() == 1, "the mass remembers where it came from");

        h.assertTrue(cast(caster, state, "stream_the_water_freeze", 0f), "R must be accepted");
        int setTicks = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false).setTicks();
        h.runAfterDelay(setTicks + 2L, () -> {
            h.assertTrue(mass.isAlive() && mass.phase() == WaterPhase.ICE, "R must freeze the held mass solid (D1)");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void shiftReturnsTheWaterToItsSource(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(cast(caster, state, "stream_the_water", 1f), "a held draw must be accepted");
        int afterDraw = poolWater(h);
        h.assertTrue(afterDraw < 4, "hold L must draw at least one block");

        h.assertTrue(cast(caster, state, "stream_the_water_return", 0f), "shift must be accepted");
        h.assertTrue(poolWater(h) == 4, "shift must put every drawn block back, pool has " + poolWater(h));
        h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "and the mass is gone");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterBulletDrivesTheHeldMassIntoATarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water", "water_bullet");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "draw first");
        h.assertTrue(cast(caster, state, "water_bullet", 0f), "the bullet must be accepted");
        h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "the held mass is compressed into the bullet");
        h.succeedWhen(() -> {
            h.assertTrue(zombie.getHealth() < before, "the bullet must hit the zombie");
            h.assertTrue(zombie.getLastDamageSource() != null
                    && zombie.getLastDamageSource().is(WaterDamage.WATER_BENDING), "with water bending damage");
        });
    }

    /** CONTROLLER_RULES 7 regression shape: a horizontal +Z shot must leave ice on the NEAR face. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void frozenBulletLeavesIceOnTheNearFaceOfAWall(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 3; y++) h.setBlock(x, y, 7, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 3, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        h.assertTrue(cast(caster, state, "water_bullet_frozen", 0f), "R must be accepted");
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).is(Blocks.ICE),
                    "the ice slug must leave ice in front of the wall at z=6");
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 7)).is(Blocks.STONE), "the wall itself is untouched");
            h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(), "the slug shattered");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void snowballNeedsSnowAndFreezesItsTarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 1, 2, 2);
        String original = WaterWorldEditGameTests.originalBiome(h);
        ServerPlayer warm = caster(h, 2, 1, 8, 0f, 0f);   // 6 blocks from the pool: a source is in range
        BenderState warmState = water(warm, MasteryTier.NOVICE, "water_bullet");
        h.assertFalse(cast(warm, warmState, "water_bullet_snowball", 0f), "no snow, no cold: the snowball is refused");

        setInnerBiome(h, "minecraft:snowy_plains");
        ServerPlayer cold = caster(h, 6, 1, 4, 0f, 0f);
        BenderState coldState = water(cold, MasteryTier.NOVICE, "water_bullet");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 7));
        float before = zombie.getHealth();
        h.assertTrue(cast(cold, coldState, "water_bullet_snowball", 0f), "in a snowy biome the snowball is allowed");
        h.succeedWhen(() -> {
            h.assertTrue(zombie.getHealth() < before, "the snowball does a little damage");
            h.assertTrue(zombie.getTicksFrozen() > 0, "and chills the target");
            setInnerBiome(h, original);
        });
    }
}
```

- [ ] **Step 2: Run to see it fail**

Run BUILD. Expected: compilation FAILS — `StreamTheWater`/`WaterProjectileConstruct` do not exist.

- [ ] **Step 3: Implement `WaterProjectileConstruct`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.BlockEditBudget;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A thrown body of water or ice: water bullet, water blast, ice slug (#2), ice darts (#5 R), ice
 * spear and ice discs (#7). Flies by swept ray each tick (blocks, then entities), so a fast slug
 * never tunnels. Liquid arcs, splashes and wets the world (extinguish, hydrate, mud); ice flies
 * truer, hits harder (scaled by D1 brittleness), shatters glass-class blocks ("frozen constructs
 * become hard, heavy, block-damaging") and — slug and spear — leaves real ice on the struck face.
 * Its phase can be changed in flight by Phase Change, and it can be stolen by counter-phase.
 */
public class WaterProjectileConstruct extends WaterConstruct {
    public static final int LIFE_TICKS = 60;

    public enum Kind {
        BULLET(4f, 1.6, 0.4f, 0.35),
        BLAST(6f, 1.2, 1.2f, 1.2),
        ICE_SLUG(7f, 1.8, 0.5f, 0.35),
        SNOWBALL(1f, 1.5, 0.15f, 0.25),
        ICE_DART(3f, 2.0, 0.1f, 0.2),
        ICE_SPEAR(8f, 2.2, 0.3f, 0.3),
        ICE_DISC(5f, 1.8, 0.3f, 0.35);

        private final float baseDamage;
        final double speed;
        final float knockback;
        final double radius;

        Kind(float baseDamage, double speed, float knockback, double radius) {
            this.baseDamage = baseDamage;
            this.speed = speed;
            this.knockback = knockback;
            this.radius = radius;
        }

        public float baseDamage() { return baseDamage; }
    }

    private Kind kind = Kind.BULLET;
    private Vec3 velocity = Vec3.ZERO;
    private float damage;

    public WaterProjectileConstruct(EntityType<? extends WaterProjectileConstruct> type, Level level) {
        super(type, level);
    }

    public void launch(Kind kind, Vec3 direction, float damage) {
        this.kind = kind;
        this.velocity = direction.normalize().scale(kind.speed);
        this.damage = damage;
    }

    /** Counter-phase sends a stolen projectile back where its new owner looks. */
    public void redirect(Vec3 direction) { this.velocity = direction.normalize().scale(kind.speed); }

    public Kind kind() { return kind; }

    public Vec3 velocity() { return velocity; }

    @Override
    protected void onPhaseChanged(WaterPhase from, WaterPhase to) {
        if (to == WaterPhase.VAPOR) {
            WaterVfx.emitterFor(this).play(WaterVfx.burst(position(), WaterPhase.VAPOR, 16, 0.6));
            discard();
        }
    }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        Vec3 from = position();
        Vec3 to = from.add(velocity);
        BlockHitResult blockHit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? to : blockHit.getLocation();
        AABB sweep = getBoundingBox().expandTowards(end.subtract(from)).inflate(kind.radius + 0.3);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, this, from, end, sweep,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && !isOwnedBy(e));
        if (entityHit != null) {
            hitEntity((LivingEntity) entityHit.getEntity(), owner);
            discard();
            return;
        }
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            hitBlock(blockHit, owner);
            discard();
            return;
        }
        setPos(to.x, to.y, to.z);
        velocity = velocity.add(0, phase() == WaterPhase.LIQUID ? -0.03 : -0.012, 0);
    }

    private void hitEntity(LivingEntity target, @Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        boolean ice = phase() == WaterPhase.ICE;
        float amount = ice ? iceDamage(damage * 1.25f) : damage;
        DamageSource source = damageSource();
        if (kind == Kind.BLAST) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(1.5),
                    e -> e.isAlive() && !isOwnedBy(e) && e != target)) {
                e.hurt(source, amount * 0.7f);
                e.knockback(kind.knockback, -velocity.x, -velocity.z);
            }
        }
        target.hurt(source, amount);
        target.knockback(kind.knockback * Math.max(1f, size()), -velocity.x, -velocity.z);
        if (ice) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        if (kind == Kind.SNOWBALL) {
            target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 20, target.getTicksFrozen() + 60));
        }
        if (!ice) target.clearFire();
        WaterSoundCues.play(level, target.position(), ice ? WaterSoundCues.Cue.ICE_SHATTER : WaterSoundCues.Cue.IMPACT, 0.9f);
        WaterVfx.emitterFor(this).play(WaterVfx.burst(target.position().add(0, target.getBbHeight() * 0.5, 0), phase(), 20, 0.5));
    }

    private void hitBlock(BlockHitResult hit, @Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        WaterVfx.emitterFor(this).play(WaterVfx.burst(hit.getLocation(), phase(), 18, 0.5));
        if (owner == null) return;
        PhaseChangeRules.Freeze freeze = WaterCast.freezeOf(owner);
        if (phase() == WaterPhase.ICE) {
            WaterSoundCues.play(level, hit.getLocation(), WaterSoundCues.Cue.ICE_SHATTER, 1f);
            if (WaterWorldEdit.notifyTarget(level, hit.getBlockPos(), owner, WaterPhase.ICE)) return;
            BlockEditBudget budget = WaterWorldEdit.budget(4);
            WaterWorldEdit.shatterBrittle(level, owner, hit.getBlockPos(), budget);
            BlockPos seed = hit.getBlockPos().relative(hit.getDirection());   // CONTROLLER_RULES 7
            if (kind == Kind.ICE_SLUG || kind == Kind.ICE_SPEAR) {
                WaterWorldEdit.placeIce(level, owner, seed, hit.getDirection(), budget, freeze,
                        kind == Kind.ICE_SPEAR, WaterWorldEdit.NO_CAP);
            } else if (kind == Kind.SNOWBALL) {
                WaterWorldEdit.applyWater(level, owner, seed, hit.getDirection(), budget, freeze);
            }
        } else {
            WaterSoundCues.play(level, hit.getLocation(), WaterSoundCues.Cue.IMPACT, 1f);
            int radius = kind == Kind.BLAST ? 2 : 1;
            WaterWorldEdit.splash(level, owner, hit, radius, WaterWorldEdit.budget(kind == Kind.BLAST ? 16 : 6), freeze);
        }
    }

    @Override
    protected VfxSpec vfxSpec() {
        return WaterVfx.stream(position().subtract(velocity), position(), phase(), Math.max(0.4f, size()));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Kind[] all = Kind.values();
        kind = all[Math.max(0, Math.min(all.length - 1, tag.getInt("Kind")))];
        velocity = new Vec3(tag.getDouble("VX"), tag.getDouble("VY"), tag.getDouble("VZ"));
        damage = tag.getFloat("Damage");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        tag.putDouble("VX", velocity.x);
        tag.putDouble("VY", velocity.y);
        tag.putDouble("VZ", velocity.z);
        tag.putFloat("Damage", damage);
    }
}
```

- [ ] **Step 4: Implement `StreamTheWater`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * #1 Stream the Water (Novice). Canon: <i>stream the water</i>; <i>water manipulation</i>;
 * <i>condensation</i>; <i>water skin</i>.
 * <ul>
 *   <li>L: draw a mass from any source and hold it orbiting the lead hand; hold L: a larger mass
 *       (up to three real source blocks, scaled by the moon) at a higher chi drain.</li>
 *   <li>R: freeze the held mass solid — a carried ice bolus (D1: Novice sets slowly; Phase Change
 *       makes it instant). With nothing held, R freezes the water looked at.</li>
 *   <li>shift: return the water to its source — the exact blocks it was drawn from, or back into
 *       the water skin if it came from the skin, rain or condensation.</li>
 * </ul>
 * Animation reference (not wired, P-2): <b>Beginning Posture (Ch'i Shih)</b> — feet
 * shoulder-width, knees soft, both arms float up from the thighs to chest height palms down, then
 * palms turn over and draw back toward the belly as the water lifts with them. Pakku.
 */
public final class StreamTheWater extends WaterAbility {
    public static final Spec DRAW = new Spec("stream_the_water", AbilityVariant.PRIMARY, 6f, 10, WaterPhase.LIQUID);
    public static final Spec FREEZE = new Spec("stream_the_water_freeze", AbilityVariant.MODIFIER, 4f, 10, WaterPhase.ICE);
    public static final Spec RETURN = new Spec("stream_the_water_return", AbilityVariant.SHIFT, 1f, 10, WaterPhase.LIQUID);
    public static final int MAX_DRAW_BLOCKS = 3;

    public StreamTheWater(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new StreamTheWater(DRAW), new StreamTheWater(FREEZE), new StreamTheWater(RETURN));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        switch (variant()) {
            case PRIMARY -> {
                WaterMassConstruct mass = drawMass(ctx.player(), ctx.charge(), power);
                ctx.vfx().play(WaterVfx.stream(ctx.player().getEyePosition().add(ctx.player().getLookAngle().scale(4)),
                        mass.position(), WaterPhase.LIQUID, mass.size()));
            }
            case MODIFIER -> freeze(ctx, power);
            case SHIFT -> giveBack(ctx);
        }
    }

    /**
     * Draws {@code 1 + round(2 * charge)} real source blocks (a tap takes exactly one, a full hold
     * three) into the bender's held mass, creating it if needed. The moon never conjures extra
     * blocks (5.4: water is moved, not made) — it scales the mass's size instead. Used by Stream
     * (L) and Plantbending's bend-liquids.
     */
    public static WaterMassConstruct drawMass(ServerPlayer player, float charge, WaterCast.Power power) {
        ServerLevel level = player.serverLevel();
        int wanted = Math.min(MAX_DRAW_BLOCKS, 1 + Math.round(2 * charge));
        BlockEditBudget budget = WaterWorldEdit.budget(wanted);
        List<BlockPos> taken = new ArrayList<>();
        while (taken.size() < wanted) {
            BlockPos source = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
            if (source == null || !WaterWorldEdit.drawSource(level, player, source, budget)) break;
            taken.add(source);
        }
        WaterMassConstruct mass = WaterConstructs.heldMass(player);
        if (mass == null) {
            mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player,
                    player.getEyePosition().add(player.getLookAngle().scale(1.6)),
                    WaterMassConstruct.LIFE_TICKS, WaterPhase.LIQUID, 1f);
            mass.setVolume(Math.max(1, taken.size()));
        } else {
            mass.setVolume(mass.volume() + Math.max(1, taken.size()));
        }
        for (BlockPos p : taken) mass.addOrigin(p);
        mass.setSize(mass.size() * power.scale());   // lunar attunement: "construct mass roughly doubles"
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.DRAW, 0.8f);
        return mass;
    }

    private static void freeze(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterMassConstruct mass = WaterConstructs.heldMass(player);
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f);
        if (mass != null) {
            mass.requestPhase(WaterPhase.ICE, power.freeze().setTicks());
            return;
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(8)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (hit.getType() == HitResult.Type.BLOCK && level.getBlockState(hit.getBlockPos()).is(Blocks.WATER)) {
            WaterWorldEdit.freeze(level, player, hit.getBlockPos(), hit.getDirection(), WaterWorldEdit.budget(1), power.freeze());
        }
    }

    private static void giveBack(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        WaterMassConstruct mass = WaterConstructs.heldMass(player);
        if (mass == null) return;
        List<BlockPos> origins = mass.origins();
        if (origins.isEmpty()) {
            WaterSources.fillSkin(player, mass.volume());
        } else {
            BlockEditBudget budget = WaterWorldEdit.budget(origins.size());
            for (BlockPos origin : origins) WaterWorldEdit.placeWater(player.serverLevel(), player, origin, Direction.UP, budget);
            ctx.vfx().play(WaterVfx.stream(mass.position(), Vec3.atCenterOf(origins.get(0)), WaterPhase.LIQUID, mass.size()));
        }
        WaterSoundCues.play(player.serverLevel(), player.position(), WaterSoundCues.Cue.RELEASE, 0.6f);
        mass.discard();
    }
}
```

- [ ] **Step 5: Implement `WaterBullet`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct.Kind;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #2 Water Bullet (Novice). Canon: <i>water bullet</i>; <i>water blast</i>; <i>snowball</i>;
 * <i>ice projectiles</i>.
 * <ul>
 *   <li>L: compress the held mass (or one freshly drawn source block) and drive it out; hold L: a
 *       scaled-up, wave-like water blast with knockback that splashes everything near the hit.</li>
 *   <li>R: throw it frozen — a solid ice slug that shatters and leaves ice on impact.</li>
 *   <li>shift: snowball (snow biomes only — gated by {@code WaterCastRules}; cheap, low damage).</li>
 * </ul>
 * Animation reference (P-2): <b>Grasp Sparrow's Tail, Push (Lan Ch'iao Wei, An)</b> — weight rocks
 * back onto the rear leg while both palms draw in past the ribs, then the rear leg drives the hips
 * forward and both palms press out at chest height. Hama's water bullet; Sangok's snowball.
 */
public final class WaterBullet extends WaterAbility {
    public static final Spec DRIVE = new Spec("water_bullet", AbilityVariant.PRIMARY, 8f, 16, WaterPhase.LIQUID);
    public static final Spec FROZEN = new Spec("water_bullet_frozen", AbilityVariant.MODIFIER, 10f, 20, WaterPhase.ICE);
    public static final Spec SNOWBALL = new Spec("water_bullet_snowball", AbilityVariant.SHIFT, 2f, 8, WaterPhase.ICE);

    public WaterBullet(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new WaterBullet(DRIVE), new WaterBullet(FROZEN), new WaterBullet(SNOWBALL));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        if (variant() == AbilityVariant.SHIFT) {
            fire(player, Kind.SNOWBALL, WaterPhase.ICE, 0.4f, power);
            return;
        }
        WaterMassConstruct held = WaterConstructs.heldMass(player);
        float size;
        WaterPhase phase;
        if (held != null) {
            size = held.size();
            phase = held.phase();
            held.discard();
        } else {
            BlockPos source = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
            if (source != null) WaterWorldEdit.drawSource(player.serverLevel(), player, source, WaterWorldEdit.budget(1));
            size = 0.6f * power.scale();
            phase = WaterPhase.LIQUID;
        }
        if (variant() == AbilityVariant.MODIFIER) {
            fire(player, Kind.ICE_SLUG, WaterPhase.ICE, size, power);
        } else if (phase == WaterPhase.ICE) {
            fire(player, Kind.ICE_SLUG, WaterPhase.ICE, size, power);   // Pakku: freeze, then throw
        } else {
            fire(player, held(ctx) ? Kind.BLAST : Kind.BULLET, WaterPhase.LIQUID,
                    held(ctx) ? size * 1.8f : size, power);
        }
        ctx.vfx().play(WaterVfx.stream(player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(3)),
                variant() == AbilityVariant.MODIFIER ? WaterPhase.ICE : phase, size));
    }

    /** Spawns and launches one projectile from the bender's hands along their (emotion-jittered) aim. */
    public static WaterProjectileConstruct fire(ServerPlayer player, Kind kind, WaterPhase phase, float size, WaterCast.Power power) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = WaterCast.aim(player, power.spreadDegrees());
        WaterProjectileConstruct p = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(), player,
                player.getEyePosition().add(dir.scale(0.8)).subtract(0, 0.2, 0),
                WaterProjectileConstruct.LIFE_TICKS, phase, size);
        p.launch(kind, dir, power.damage(kind.baseDamage()));
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.RELEASE, 0.9f);
        return p;
    }
}
```

- [ ] **Step 6: Register everything**

`WaterAbilities.build()` — replace the comment line with (and keep appending in later tasks):
```java
        out.addAll(StreamTheWater.family());
        out.addAll(WaterBullet.family());
```
`WaterEntities` — append:
```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterProjectileConstruct>> WATER_PROJECTILE =
            ENTITIES.register("water_projectile", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterProjectileConstruct>of(
                            com.avatarbending.entity.water.WaterProjectileConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(64).updateInterval(1).build("water_projectile"));
```
`WaterConstructRenderers.register` — append:
```java
        event.registerEntityRenderer(WaterEntities.WATER_PROJECTILE.get(), WaterConstructRenderer::new);
```
`en_us.json`: `"entity.avatarbending.water_projectile": "Bent Water"`.

- [ ] **Step 7: Run and prove the key guards can fail**

Run BUILD, GAMETEST (+5). Expected green. Break-to-red, restoring after each:
1. In `WaterProjectileConstruct.hitBlock` change the seed to `hit.getBlockPos()` (inside the wall).
   Expected RED: `frozenbulletleavesiceonthenearfaceofawall failed! the ice slug must leave ice in front of the wall at z=6`
   (the pre-1A-fix bug shape: placing into stone silently does nothing).
2. In `StreamTheWater.drawMass` skip the `drawSource` call (take nothing). Expected RED:
   `a tap must take exactly one real source block, left 4`.
3. In `StreamTheWater.giveBack` remove the `placeWater` loop. Expected RED:
   `shift must put every drawn block back`.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/entity/water/WaterProjectileConstruct.java src/main/java/com/avatarbending/ability/water/StreamTheWater.java src/main/java/com/avatarbending/ability/water/WaterBullet.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/StreamAndBulletGameTests.java
git commit -m "feat(water): Stream the Water and Water Bullet on real sources, frozen slug leaves ice

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 9: #3 Water Whip and #4 Water Shield (+ the ward construct and push-and-pull)

- Amendment (Task 1): constructs here (ward, razor rings) follow the Task 7 hit / tracking-range amendments; direct `target.hurt(...)` calls from abilities gate their side effects on the returned boolean.
- Amendment (Task 1, animation): Water Whip = WS-6 fig 17 / 18 / 16. The shift water kick's animation anchor is WS-3 figs 8-10 (pose doc: a better canon anchor than the spec's Korra pro-bending cite); keep the D6 label and name. Water Shield = WS-2 fig 5 -> figs 6-7; the spec's "70% weight on the rear leg" is only the fig 5 setup - the finished Ward-off is front-weighted (pose doc discrepancy 1).

Spec rows 3-4 and passive "push and pull". The whip lashes (reach grows with the hold), R freezes
the far end around the target and hauls it in (1D `Targeting.tether`, row E10), shift is the water
kick — lower-body bending that survives arm binding, labelled post-war pro-bending (**D6**). The
shield is a disc that tracks the crosshair and deflects projectiles; the canon caveat is a mechanic:
**an uncompressed shield blocks little** (a tap barely slows an arrow; only a held, compressed disc
turns it around — Katara's hasty shield at the Spirit Oasis did not stop the fire). R freezes it into
a real ice wall (melting per D2); shift is the water sphere. A successful deflection opens the
**push-and-pull window**: the next offensive cast costs less (gate, Task 6) and hits harder (power).

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/ShieldMath.java`
- Create: `src/main/java/com/avatarbending/entity/water/WaterWardConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterWhip.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterShield.java`
- Modify: `WaterAbilities.java` (2 lines), `WaterEntities.java` (`WATER_WARD`), `WaterConstructRenderers.java` (1 line), `en_us.json` (entity name)
- Test: `src/test/java/com/avatarbending/core/water/ShieldMathTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WhipAndShieldGameTests.java`

**Interfaces:**
- Consumes: E9 `Targeting.raycastEntity`, `lookBlock`; E10 `Targeting.tether`, `Targeting.sphere`; Tasks 3-8; `Projectile.getOwner/setOwner` (vanilla)
- Produces: `ShieldMath.MIN_COMPRESSION`, `deflects(float)`, `slowFactor(float)`, `segmentHitsSphere(...)`, `DEFLECT_RETURN`, `PINWHEEL_RETURN`; `WaterWardConstruct` (`Kind { DISC, SPHERE, RINGS }`, `setup(Kind, float compression, int rings)`, `sharpen()`, `spin()`, `deflectedCount()`, `slowedCount()`, `rings()`, `isRazor()`, `isPinwheel()`, `kind()`); `WaterWhip.family()`, `WaterShield.family()`; `WaterEntities.WATER_WARD`

- [ ] **Step 1: Write the failing tests**

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Spec #4 caveat: "the shield needs compression or it fails". */
class ShieldMathTest {
    @Test
    void onlyACompressedShieldDeflects() {
        assertFalse(ShieldMath.deflects(0f));
        assertFalse(ShieldMath.deflects(ShieldMath.MIN_COMPRESSION - 0.01f));
        assertTrue(ShieldMath.deflects(ShieldMath.MIN_COMPRESSION));
        assertTrue(ShieldMath.deflects(1f));
    }

    @Test
    void anUncompressedShieldBarelySlowsAProjectile() {
        assertTrue(ShieldMath.slowFactor(0f) >= 0.85, "a tap blocks little");
        assertTrue(ShieldMath.slowFactor(0.4f) < ShieldMath.slowFactor(0f), "more compression, more slowing");
    }

    @Test
    void segmentSphereIntersection() {
        assertTrue(ShieldMath.segmentHitsSphere(0, 0, -5, 0, 0, 5, 0, 0, 0, 1));
        assertFalse(ShieldMath.segmentHitsSphere(3, 0, -5, 3, 0, 5, 0, 0, 0, 1));
        assertTrue(ShieldMath.segmentHitsSphere(0.5, 0, 0, 0.6, 0, 0, 0, 0, 0, 1), "a segment inside the sphere");
        assertFalse(ShieldMath.segmentHitsSphere(0, 0, -5, 0, 0, -3, 0, 0, 0, 1), "stops short");
    }
}
```

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.WaterBullet;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.IceMeltTicker;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterPassives;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.entity.water.WaterWardConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #3 Water Whip and #4 Water Shield, plus push-and-pull. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WhipAndShieldGameTests {
    private WhipAndShieldGameTests() {}

    static Arrow arrow(GameTestHelper h, double x, double y, double z, Vec3 velocity) {
        Arrow arrow = EntityType.ARROW.create(h.getLevel());
        h.assertTrue(arrow != null, "setup: arrow");
        Vec3 abs = h.absoluteVec(new Vec3(x, y, z));
        arrow.moveTo(abs.x, abs.y, abs.z, 0f, 0f);
        arrow.setDeltaMovement(velocity);
        h.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterWhipLashesATarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "water_whip", 0f), "the lash must be accepted");
        h.assertTrue(zombie.getHealth() < before, "the whip must hit a zombie 4 blocks away");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceWhipPullsTheTargetIn(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 9));
        h.assertTrue(cast(caster, state, "water_whip_ice", 0f), "R must be accepted");
        h.assertTrue(zombie.getDeltaMovement().z < -0.2,
                "the frozen whip end must haul the target toward the bender, v=" + zombie.getDeltaMovement());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterKickStillWorksWithArmsBound(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_whip");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
        float before = zombie.getHealth();
        ArmBinding.bind(caster, 200);
        h.assertFalse(cast(caster, state, "water_whip", 0f), "arms bound: the arm lash is refused");
        h.assertTrue(cast(caster, state, "water_whip_kick", 0f), "arms bound: the kick is lower-body bending (D6)");
        h.assertTrue(zombie.getHealth() < before, "the low stream must hit");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void compressedShieldDeflectsAndOpensPushPull(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "a held (compressed) shield must be accepted");
        List<WaterWardConstruct> wards = inTest(h, WaterWardConstruct.class);
        h.assertTrue(wards.size() == 1, "one shield disc");
        WaterWardConstruct disc = wards.get(0);
        Arrow arrow = arrow(h, 2.5, 2.6, 10.5, new Vec3(0, 0, -1.2));
        h.succeedWhen(() -> {
            h.assertTrue(disc.deflectedCount() == 1, "the compressed disc must deflect the arrow");
            h.assertTrue(arrow.getDeltaMovement().z > 0, "the arrow must be turned back");
            h.assertTrue(WaterCast.pushPullOpen(caster), "a deflection opens the push-and-pull window");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void uncompressedShieldBlocksLittle(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield", 0f), "a tapped shield must be accepted");
        WaterWardConstruct disc = inTest(h, WaterWardConstruct.class).get(0);
        Arrow arrow = arrow(h, 2.5, 2.6, 10.5, new Vec3(0, 0, -1.2));
        h.succeedWhen(() -> {
            h.assertTrue(disc.slowedCount() == 1, "the arrow must pass through the uncompressed disc");
            h.assertTrue(disc.deflectedCount() == 0, "spec #4 caveat: an uncompressed shield does not stop it");
            h.assertTrue(arrow.getDeltaMovement().z < 0, "the arrow keeps coming");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void sphereShieldDeflectsFromBehind(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 6, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield_sphere", 0f), "shift must be accepted");
        WaterWardConstruct sphere = inTest(h, WaterWardConstruct.class).get(0);
        Arrow arrow = arrow(h, 2.5, 2.2, 0.5, new Vec3(0, 0, 1.2));
        h.succeedWhen(() -> {
            h.assertTrue(sphere.deflectedCount() == 1, "the sphere encloses the bender: attacks from behind are turned");
            h.assertTrue(arrow.getDeltaMovement().z < 0, "the arrow is sent back the way it came");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void iceWallIsRealIceThatMeltsInTheDesert(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 12, 1, 13, 2);
        String original = WaterWorldEditGameTests.originalBiome(h);
        setInnerBiome(h, "minecraft:desert");
        ServerPlayer caster = caster(h, 6, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield_ice_wall", 0f), "R must be accepted");
        int ice = countBlocks(h, Blocks.ICE, new BlockPos(5, 1, 5), new BlockPos(7, 3, 5));
        h.assertTrue(ice == 9, "R must raise a 3x3 wall of real ice at z=5, found " + ice);
        PhaseChangeRules.Freeze novice = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false);
        int delay = WaterWorldEdit.meltDelay(WaterWorldEdit.temperatureAt(h.getLevel(), h.absolutePos(new BlockPos(6, 1, 5))),
                false, novice, WaterWorldEdit.NO_CAP);
        h.assertTrue(delay < 2000, "setup: the wall must be due to melt within the test, delay " + delay);
        h.runAfterDelay(delay + 2L * IceMeltTicker.PERIOD_TICKS + 5, () -> {
            int left = countBlocks(h, Blocks.ICE, new BlockPos(5, 1, 5), new BlockPos(7, 3, 5));
            setInnerBiome(h, original);
            h.assertTrue(left == 0, "the ice wall must have melted back to air, " + left + " blocks left");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void pushPullWindowCheapensAndIsConsumedByTheNextAttack(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 7, 1, 8, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        WaterCast.openPushPullWindow(caster);
        float lunar = WaterChiConditions.costMultiplier(WaterChiSampler.inputsFor(caster));
        float before = state.chi().get();
        h.assertTrue(cast(caster, state, "water_bullet", 0f), "the counter-attack must be accepted");
        float spent = before - state.chi().get();
        float expected = WaterBullet.DRIVE.chiCost() * lunar * WaterPassives.pushPullCostMultiplier(true);
        h.assertTrue(Math.abs(spent - expected) < 1e-3f, "cost must be discounted: spent " + spent + ", expected " + expected);
        h.assertFalse(WaterCast.pushPullOpen(caster), "the offensive cast consumes the window");
        h.succeed();
    }
}
```

- [ ] **Step 2: Run to see them fail**

Run: UNIT with `test --tests '*ShieldMathTest*'` — FAIL (cannot find `ShieldMath`). BUILD — FAIL (missing classes).

- [ ] **Step 3: Implement `ShieldMath` (pure)**

```java
package com.avatarbending.core.water;

/**
 * Water Shield's canon caveat as numbers (spec #4): "the shield needs compression or it fails —
 * Katara's hasty shield at the Spirit Oasis did not stop the fire — so an uncharged shield blocks
 * little". Compression is the cast's charge (hold L). Pure: no Minecraft types.
 */
public final class ShieldMath {
    public static final float MIN_COMPRESSION = 0.5f;
    /** Speed factor of a deflected projectile, reversed. */
    public static final double DEFLECT_RETURN = 0.8;
    /** Phase Change's water pinwheel throws deflections back harder. */
    public static final double PINWHEEL_RETURN = 1.3;

    private ShieldMath() {}

    public static boolean deflects(float compression) { return compression >= MIN_COMPRESSION; }

    /** Velocity factor for a projectile that gets through: 0.9 for a tap down to 0.5 near the threshold. */
    public static double slowFactor(float compression) {
        double c = Math.max(0.0, Math.min(1.0, compression / MIN_COMPRESSION));
        return 0.9 - 0.4 * c;
    }

    /** True if the segment a-b passes within {@code r} of centre c. */
    public static boolean segmentHitsSphere(double ax, double ay, double az, double bx, double by, double bz,
                                            double cx, double cy, double cz, double r) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double len2 = dx * dx + dy * dy + dz * dz;
        double t = len2 < 1e-12 ? 0 : ((cx - ax) * dx + (cy - ay) * dy + (cz - az) * dz) / len2;
        t = Math.max(0, Math.min(1, t));
        double px = ax + dx * t - cx, py = ay + dy * t - cy, pz = az + dz * t - cz;
        return px * px + py * py + pz * pz <= r * r;
    }
}
```

- [ ] **Step 4: Implement `WaterWardConstruct`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.core.water.ShieldMath;
import com.avatarbending.primitive.Targeting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Water's defensive masses: the #4 shield disc (tracks the crosshair), the #4 shift water sphere,
 * and the #12 water rings (1-3 rings orbiting the body; R sharpens them into razor rings). Each tick
 * it intercepts projectiles crossing it by swept segment test: a compressed ward turns them back
 * (and the bender's push-and-pull window opens, spec 2.1), an uncompressed one only slows them
 * ({@link ShieldMath}). Phase Change's water pinwheel ({@link #spin()}) throws deflections back
 * harder and shoves nearby attackers.
 */
public class WaterWardConstruct extends WaterConstruct {
    public enum Kind { DISC, SPHERE, RINGS }

    public static final float RAZOR_DAMAGE = 4f;

    private Kind kind = Kind.DISC;
    private float compression = 1f;
    private int rings = 1;
    private boolean razor;
    private boolean pinwheel;
    private int deflected;
    private int slowed;
    private final Set<UUID> handled = new HashSet<>();

    public WaterWardConstruct(EntityType<? extends WaterWardConstruct> type, Level level) {
        super(type, level);
    }

    public void setup(Kind kind, float compression, int rings) {
        this.kind = kind;
        this.compression = Math.max(0f, Math.min(1f, compression));
        this.rings = Math.max(1, Math.min(3, rings));
    }

    public void sharpen() { razor = true; }
    public void spin() { pinwheel = true; }
    public Kind kind() { return kind; }
    public int rings() { return rings; }
    public boolean isRazor() { return razor; }
    public boolean isPinwheel() { return pinwheel; }
    public int deflectedCount() { return deflected; }
    public int slowedCount() { return slowed; }

    @Override public boolean holdsWater() { return true; }

    private Vec3 center(ServerPlayer owner) {
        return kind == Kind.DISC
                ? owner.getEyePosition().add(owner.getLookAngle().scale(1.8))
                : owner.position().add(0, 1.0, 0);
    }

    private double radius() {
        return switch (kind) {
            case DISC -> 1.3 * Math.max(0.8, size());
            case SPHERE -> 2.2;
            case RINGS -> 1.6 + 0.4 * rings;
        };
    }

    private boolean crosses(Vec3 center, double r, Vec3 a, Vec3 b) {
        if (kind == Kind.DISC) {
            AABB disc = AABB.ofSize(center, 2 * r, 2 * r, 2 * r);
            return disc.contains(a) || disc.clip(a, b).isPresent();
        }
        return ShieldMath.segmentHitsSphere(a.x, a.y, a.z, b.x, b.y, b.z, center.x, center.y, center.z, r);
    }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null) {
            collapse();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        Vec3 center = center(owner);
        setPos(center.x, center.y, center.z);
        double r = radius();
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, new AABB(center, center).inflate(r + 3),
                p -> p.isAlive() && !handled.contains(p.getUUID()) && p.getOwner() != owner)) {
            Vec3 v = p.getDeltaMovement();
            if (v.lengthSqr() < 0.0025) continue;
            if (!crosses(center, r, p.position(), p.position().add(v))) continue;
            handled.add(p.getUUID());
            if (kind != Kind.DISC || ShieldMath.deflects(compression)) {
                p.setDeltaMovement(v.scale(-(pinwheel ? ShieldMath.PINWHEEL_RETURN : ShieldMath.DEFLECT_RETURN)));
                p.setOwner(owner);
                p.hurtMarked = true;
                deflected++;
                WaterCast.openPushPullWindow(owner);
                WaterSoundCues.play(level, p.position(), WaterSoundCues.Cue.IMPACT, 0.8f);
            } else {
                p.setDeltaMovement(v.scale(ShieldMath.slowFactor(compression)));
                p.hurtMarked = true;
                slowed++;
            }
        }
        if ((razor || pinwheel) && tickCount % 10 == 0) {
            for (LivingEntity e : Targeting.sphere(level, center, r + 0.8, owner)) {
                if (isOwnedBy(e)) continue;
                if (razor) e.hurt(damageSource(), RAZOR_DAMAGE);
                if (pinwheel) e.knockback(0.6, center.x - e.getX(), center.z - e.getZ());
            }
        }
    }

    @Override
    protected VfxSpec vfxSpec() {
        return kind == Kind.DISC
                ? WaterVfx.burst(position(), phase(), 14, radius() * 0.8)
                : WaterVfx.ring(position(), radius(), phase());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Kind[] all = Kind.values();
        kind = all[Math.max(0, Math.min(all.length - 1, tag.getInt("Kind")))];
        compression = tag.getFloat("Compression");
        rings = Math.max(1, tag.getInt("Rings"));
        razor = tag.getBoolean("Razor");
        pinwheel = tag.getBoolean("Pinwheel");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        tag.putFloat("Compression", compression);
        tag.putInt("Rings", rings);
        tag.putBoolean("Razor", razor);
        tag.putBoolean("Pinwheel", pinwheel);
    }
}
```

- [ ] **Step 5: Implement `WaterWhip`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * #3 Water Whip (Novice). Canon: <i>water whip</i>; <i>water lashing</i>; <i>partial ice whip</i>;
 * <i>water kick</i> (pro-bending).
 * <ul>
 *   <li>L: lashing tendril; hold L: longer, heavier whip (reach 6 to 10). A lash that misses wets
 *       what it strikes (puts out fire).</li>
 *   <li>R: partial ice whip — freeze the far end around the target and haul them in
 *       ({@code Targeting.tether}).</li>
 *   <li>shift: <b>water kick</b> — a high arcing kick drives a low stream along the ground. Lower-body
 *       bending, so it works while arm-bound. <b>D6</b>: pro-bending style, post-war (Korra's first
 *       pro-bending match), labelled as a later-era technique in its in-game name.</li>
 * </ul>
 * Animation reference (P-2): <b>Single Whip (Tan Pien)</b> — the rear hand closes into a hook and
 * extends behind, the waist turns, the lead palm sweeps out horizontally; the whip trails the lead
 * palm and cracks at the end of the turn. The move Katara learned off the scroll.
 */
public final class WaterWhip extends WaterAbility {
    public static final Spec LASH = new Spec("water_whip", AbilityVariant.PRIMARY, 7f, 14, WaterPhase.LIQUID);
    public static final Spec ICE = new Spec("water_whip_ice", AbilityVariant.MODIFIER, 10f, 30, WaterPhase.ICE);
    public static final Spec KICK = new Spec("water_whip_kick", AbilityVariant.SHIFT, 6f, 20, WaterPhase.LIQUID);

    public WaterWhip(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new WaterWhip(LASH), new WaterWhip(ICE), new WaterWhip(KICK));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        switch (variant()) {
            case PRIMARY -> lash(ctx, power);
            case MODIFIER -> iceWhip(ctx, power);
            case SHIFT -> kick(ctx, power);
        }
    }

    private static void lash(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        double reach = 6 + 4 * ctx.charge();
        LivingEntity target = Targeting.raycastEntity(player, reach);
        Vec3 tip;
        if (target != null) {
            target.hurt(WaterDamage.source(player), power.damage(4f + 3f * ctx.charge()));
            target.knockback(0.4 + 0.4 * ctx.charge(), player.getX() - target.getX(), player.getZ() - target.getZ());
            target.clearFire();
            tip = target.position().add(0, target.getBbHeight() * 0.6, 0);
        } else {
            BlockHitResult hit = Targeting.lookBlock(player, reach);
            tip = hit.getLocation();
            if (hit.getType() == HitResult.Type.BLOCK) {
                WaterWorldEdit.splash(level, player, hit, 1, WaterWorldEdit.budget(4), power.freeze());
            }
        }
        ctx.vfx().play(WaterVfx.stream(player.getEyePosition().subtract(0, 0.3, 0), tip, WaterPhase.LIQUID, power.scale()));
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.WHIP, 1f);
    }

    private static void iceWhip(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = Targeting.raycastEntity(player, 12);
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.WHIP, 1f);
        if (target == null) return;
        target.hurt(WaterDamage.source(player), power.damage(3f));
        Vec3 pull = Targeting.tether(player, target, 14, 1.0);
        if (pull.lengthSqr() < 1e-6) {   // inside the tether's slack: still yank one step closer
            pull = player.position().subtract(target.position()).normalize().scale(0.6);
        }
        target.setDeltaMovement(target.getDeltaMovement().add(pull.x, Math.max(pull.y, 0.15), pull.z));
        target.hurtMarked = true;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
        WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f);
        ctx.vfx().play(WaterVfx.stream(player.getEyePosition().subtract(0, 0.3, 0),
                target.position().add(0, target.getBbHeight() * 0.5, 0), WaterPhase.ICE, power.scale()));
    }

    /** D6: the low stream along the ground, up to 8 blocks, hits each body once and douses fire on its path. */
    private static void kick(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 flat = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
        if (flat.lengthSqr() < 1e-6) flat = Vec3.directionFromRotation(0, player.getYRot());
        flat = flat.normalize();
        Set<LivingEntity> struck = new HashSet<>();
        Vec3 start = player.position().add(0, 0.5, 0);
        for (double d = 1; d <= 8; d += 0.5) {
            Vec3 p = start.add(flat.scale(d));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(p, 0.8, 1.0, 0.8),
                    e -> e.isAlive() && e != player)) {
                if (struck.add(e)) {
                    e.hurt(WaterDamage.source(player), power.damage(4f));
                    e.knockback(0.5, -flat.x, -flat.z);
                    e.clearFire();
                }
            }
            BlockPos feet = BlockPos.containing(p.x, player.getY(), p.z);
            if (level.getBlockState(feet).is(BlockTags.FIRE)) {
                WaterWorldEdit.applyWater(level, player, feet, Direction.UP, WaterWorldEdit.budget(1), power.freeze());
            }
        }
        ctx.vfx().play(WaterVfx.stream(start, start.add(flat.scale(8)), WaterPhase.LIQUID, power.scale()));
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.RELEASE, 0.9f);
    }
}
```
(`BlockPos.containing(x, feetY, z)` here samples the air cell the stream flows through at foot level — not
a ray-hit seed, so CONTROLLER_RULES 7 does not apply.)

- [ ] **Step 6: Implement `WaterShield`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * #4 Water Shield (Novice). Canon: <i>water wall / water shield</i>; <i>water sphere shield</i>;
 * <i>ice wall</i>.
 * <ul>
 *   <li>L hold: a compressed disc of water tracks the crosshair and deflects projectiles —
 *       compression is the hold; an uncompressed (tapped) shield blocks little (spec caveat,
 *       {@code ShieldMath}). Deflections open the push-and-pull window.</li>
 *   <li>R: freeze it into a standing ice wall placed in the world — 3 wide (5 when held), 3 high,
 *       three blocks ahead; real ice that melts on the D2 timer.</li>
 *   <li>shift: water sphere shield enclosing the bender, turning attacks from every side.</li>
 * </ul>
 * Animation reference (P-2): <b>Grasp Sparrow's Tail, Ward-off Left (P'eng, Tso)</b> — left forearm
 * rises across the body palm-inward, right palm settles low at the hip, 70% of the weight on the
 * rear leg; the parry is a circle, never a flat block. Katara against Zuko.
 */
public final class WaterShield extends WaterAbility {
    public static final Spec DISC = new Spec("water_shield", AbilityVariant.PRIMARY, 6f, 20, WaterPhase.LIQUID);
    public static final Spec ICE_WALL = new Spec("water_shield_ice_wall", AbilityVariant.MODIFIER, 12f, 60, WaterPhase.ICE);
    public static final Spec SPHERE = new Spec("water_shield_sphere", AbilityVariant.SHIFT, 12f, 80, WaterPhase.LIQUID);

    public WaterShield(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new WaterShield(DISC), new WaterShield(ICE_WALL), new WaterShield(SPHERE));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                for (WaterWardConstruct old : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
                    if (old.kind() == WaterWardConstruct.Kind.DISC) old.discard();
                }
                WaterWardConstruct disc = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(), player,
                        player.getEyePosition().add(player.getLookAngle().scale(1.8)),
                        40 + Math.round(80 * ctx.charge()), WaterPhase.LIQUID, power.scale());
                disc.setup(WaterWardConstruct.Kind.DISC, ctx.charge(), 1);
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.DRAW, 0.8f);
            }
            case MODIFIER -> iceWall(ctx, power);
            case SHIFT -> {
                WaterWardConstruct sphere = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(), player,
                        player.position().add(0, 1, 0), 100, WaterPhase.LIQUID, power.scale());
                sphere.setup(WaterWardConstruct.Kind.SPHERE, 1f, 1);
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.DRAW, 1f);
            }
        }
    }

    private static void iceWall(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Direction facing = Direction.fromYRot(player.getYRot());
        BlockPos base = player.blockPosition().relative(facing, 3);
        int half = held(ctx) ? 2 : 1;
        BlockEditBudget budget = WaterWorldEdit.budget((2 * half + 1) * 3);
        for (int w = -half; w <= half; w++) {
            for (int h = 0; h < 3; h++) {
                BlockPos pos = base.relative(facing.getClockWise(), w).above(h);
                WaterWorldEdit.placeIce(level, player, pos, facing.getOpposite(), budget, power.freeze(), false, WaterWorldEdit.NO_CAP);
            }
        }
        WaterSoundCues.play(level, base.getCenter(), WaterSoundCues.Cue.ICE_FREEZE, 1f);
        ctx.vfx().play(WaterVfx.burst(base.above().getCenter(), WaterPhase.ICE, 30, 1.5));
    }
}
```

- [ ] **Step 7: Register, run, prove the guards can fail**

`WaterAbilities.build()` append:
```java
        out.addAll(WaterWhip.family());
        out.addAll(WaterShield.family());
```
`WaterEntities` append:
```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterWardConstruct>> WATER_WARD =
            ENTITIES.register("water_ward", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterWardConstruct>of(
                            com.avatarbending.entity.water.WaterWardConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f).clientTrackingRange(64).updateInterval(1).build("water_ward"));
```
`WaterConstructRenderers.register` append: `event.registerEntityRenderer(WaterEntities.WATER_WARD.get(), WaterConstructRenderer::new);`
`en_us.json`: `"entity.avatarbending.water_ward": "Water Ward"`.

Run UNIT (`*ShieldMathTest*` → 3 pass), BUILD, GAMETEST (+8). Break-to-red, restoring after each:
1. `ShieldMath.MIN_COMPRESSION = 0f`. Expected RED: `ShieldMathTest.onlyACompressedShieldDeflects` and
   `uncompressedshieldblockslittle failed! ... spec #4 caveat: an uncompressed shield does not stop it`.
2. Remove `WaterCast.openPushPullWindow(owner);` from the ward. Expected RED:
   `compressedshielddeflectsandopenspushpull failed! a deflection opens the push-and-pull window`.
3. In `WaterCastRules.decide` drop the push-pull factor. Expected RED:
   `pushpullwindowcheapensandisconsumedbythenextattack failed! cost must be discounted`.
4. In `WaterWhip.iceWhip` delete the `setDeltaMovement` line. Expected RED: `the frozen whip end must haul the target`.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/ShieldMath.java src/main/java/com/avatarbending/entity/water/WaterWardConstruct.java src/main/java/com/avatarbending/ability/water/WaterWhip.java src/main/java/com/avatarbending/ability/water/WaterShield.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/test/java/com/avatarbending/core/water/ShieldMathTest.java src/main/java/com/avatarbending/gametest/water/WhipAndShieldGameTests.java
git commit -m "feat(water): Water Whip (ice pull, D6 kick) and Water Shield (compression, ice wall, sphere), push-pull

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 10: #5 Ice Claws and #10 Ice Breath — the condensation techniques

- Amendment (Task 1, R-T1-2): Plan B is absent - the water-skin refill assertion (`WaterSkinItem.charges` before/after) is deferred to Plan B; `WaterSources.fillSkin` goes through `WaterPlanHooks`.
- Amendment (Task 1): `VaporCloudConstruct` uses `clientTrackingRange(4)` and the Task 7 hit amendments.
- Amendment (Task 1, animation): Ice Claws has only WA-4 (splayed fingers before the face) - the spec's "chamber at the hips" is not sourced (weak). Ice Breath has no image: comment the spec's "zero arm motion", do not invent a pose.

Spec rows 5 and 10, passive "water source proximity": away from every source, only these two work,
via condensation (Plan A's `canDraw`; `WaterCastRules` skips the skin charge for them). Ice Claws is
close work (claws, darts, a parrying gauntlet); Ice Breath has **zero arm motion**, so it survives
arm binding (Task 2 rules) — a freezing cone that freezes water surfaces for real, a held breath's
lingering freezing mist, R's steam screen that boils a real source away into concealing fog, and
shift's condensation that refills the water skin.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/ConeMath.java`
- Create: `src/main/java/com/avatarbending/entity/water/VaporCloudConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterDefenseHandler.java`
- Create: `src/main/java/com/avatarbending/ability/water/IceClaws.java`
- Create: `src/main/java/com/avatarbending/ability/water/IceBreath.java`
- Modify: `WaterAbilities.java` (2 lines), `WaterEntities.java` (`VAPOR_CLOUD`), `WaterConstructRenderers.java` (1 line), `en_us.json`
- Test: `src/test/java/com/avatarbending/core/water/ConeMathTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/ClawsAndBreathGameTests.java`

**Interfaces:**
- Consumes: E9/E10 `Targeting.raycastEntity`, `lookBlock`, `cone`, `sphere`; Tasks 3-8 (`WaterProjectileConstruct.launch`, `WaterSources.fillSkin/nearestDrawable`, `WaterWorldEdit.freeze/evaporate/drawSource`); Plan B `WaterSkinItem.charges`
- Produces: `ConeMath.inCone(...)`; `VaporCloudConstruct` (`Kind { FREEZING_MIST, STEAM }`, `setup(Kind, double)`, `kind()`); `WaterDefenseHandler.armGauntlet(LivingEntity, int)`, `gauntletActive(LivingEntity)`, `PARRY_FACTOR`; `IceClaws.family()`, `IceBreath.family()`, `IceBreath.freezeSurfacesInCone(...)`; `WaterEntities.VAPOR_CLOUD`

- [ ] **Step 1: Write the failing tests**

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConeMathTest {
    @Test
    void onAxisWithinRangeIsInside() {
        assertTrue(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, 3, 5, 20));
    }

    @Test
    void justInsideAndJustOutsideTheHalfAngle() {
        double in = Math.tan(Math.toRadians(19));
        double out = Math.tan(Math.toRadians(21));
        assertTrue(ConeMath.inCone(0, 0, 0, 0, 0, 1, in, 0, 1, 5, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, out, 0, 1, 5, 20));
    }

    @Test
    void behindTheApexBeyondRangeAndTheApexItselfAreOutside() {
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, -2, 5, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, 6, 5, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 1, 0, 0, 0, 5, 20));
        assertFalse(ConeMath.inCone(0, 0, 0, 0, 0, 0, 0, 0, 1, 5, 20), "a zero axis is no cone");
    }
}
```

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterDefenseHandler;
import com.avatarbending.ability.water.WaterSources;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.water.VaporCloudConstruct;
import com.avatarbending.item.water.WaterSkinItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #5 Ice Claws and #10 Ice Breath: condensation, freezing, steam, the parrying gauntlet. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ClawsAndBreathGameTests {
    private ClawsAndBreathGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceClawsWorkOffCondensationAlone(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);   // no water, ice, snow or skin anywhere
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "ice_claws", "stream_the_water");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        float before = zombie.getHealth();
        h.assertFalse(cast(caster, state, "stream_the_water", 0f), "control: no source, so Stream is refused");
        h.assertTrue(cast(caster, state, "ice_claws", 0f), "Ice Claws uses very little water: condensation suffices");
        h.assertTrue(zombie.getHealth() < before, "the claws must strike");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceDartsFlyAndHit(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "ice_claws");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "ice_claws_darts", 0f), "R must be accepted");
        h.succeedWhen(() -> h.assertTrue(zombie.getHealth() < before, "the darts must reach the zombie"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceGauntletParriesMelee(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "ice_claws");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 3));
        h.assertTrue(cast(caster, state, "ice_claws_gauntlet", 0f), "shift must be accepted");
        h.assertTrue(WaterDefenseHandler.gauntletActive(caster), "the gauntlet is sheathed");
        LivingHurtEvent event = new LivingHurtEvent(caster, h.getLevel().damageSources().mobAttack(zombie), 10f);
        MinecraftForge.EVENT_BUS.post(event);
        h.assertTrue(Math.abs(event.getAmount() - 10f * WaterDefenseHandler.PARRY_FACTOR) < 1e-4f,
                "a melee blow must be parried down to " + (10f * WaterDefenseHandler.PARRY_FACTOR) + ", got " + event.getAmount());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceBreathFreezesAWaterSurface(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 4, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 40f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        h.assertTrue(cast(caster, state, "ice_breath", 0f), "the breath must be accepted");
        int ice = countBlocks(h, Blocks.ICE, new BlockPos(1, 1, 4), new BlockPos(3, 1, 6));
        h.assertTrue(ice >= 1, "the freezing cone must turn real water to ice, froze " + ice);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldBreathLeavesAFreezingMist(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 10, 1, 11, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
        h.assertTrue(cast(caster, state, "ice_breath", 1f), "a held breath must be accepted");
        List<VaporCloudConstruct> clouds = inTest(h, VaporCloudConstruct.class);
        h.assertTrue(clouds.size() == 1 && clouds.get(0).kind() == VaporCloudConstruct.Kind.FREEZING_MIST,
                "hold L must leave a cloud of freezing mist");
        h.succeedWhen(() -> h.assertTrue(zombie.getTicksFrozen() > 0, "the mist must freeze whoever stands in it"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void steamScreenBoilsASourceAndBlindsInside(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 4, 3, 5);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 35f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 7));
        h.assertTrue(cast(caster, state, "ice_breath_steam", 0f), "R must be accepted");
        int left = countBlocks(h, Blocks.WATER, new BlockPos(2, 1, 4), new BlockPos(3, 1, 5));
        h.assertTrue(left < 4, "the steam screen boils real water away, " + left + " of 4 left");
        h.succeedWhen(() -> h.assertTrue(zombie.hasEffect(MobEffects.BLINDNESS), "the fog must blind those inside"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void condensationRefillsTheWaterSkin(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_breath");
        Item skinItem = ForgeRegistries.ITEMS.getValue(WaterSources.WATER_SKIN_ID);
        h.assertTrue(skinItem != null, "setup: Plan B's water skin must be registered");
        ItemStack skin = new ItemStack(skinItem);
        caster.getInventory().setItem(0, skin);
        int before = WaterSkinItem.charges(skin);
        h.assertTrue(cast(caster, state, "ice_breath_condense", 0f), "shift must be accepted with no source");
        h.assertTrue(WaterSkinItem.charges(caster.getInventory().getItem(0)) > before,
                "condensing vapour must refill the water skin");
        h.succeed();
    }
}
```

- [ ] **Step 2: Run to see them fail**

Run UNIT with `test --tests '*ConeMathTest*'` → FAIL (missing `ConeMath`); BUILD → FAIL.

- [ ] **Step 3: Implement `ConeMath` (pure)**

```java
package com.avatarbending.core.water;

/** Point-in-cone test for Ice Breath's world edits (entities use 1D's Targeting.cone). Pure. */
public final class ConeMath {
    private ConeMath() {}

    /**
     * @param a apex; @param d axis direction (any length, non-zero); @param p the point.
     * @return true if p lies strictly beyond the apex, within {@code range}, and within
     *         {@code halfAngleDegrees} of the axis.
     */
    public static boolean inCone(double ax, double ay, double az, double dx, double dy, double dz,
                                 double px, double py, double pz, double range, double halfAngleDegrees) {
        double vx = px - ax, vy = py - ay, vz = pz - az;
        double dist2 = vx * vx + vy * vy + vz * vz;
        double axis = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist2 < 1e-12 || axis < 1e-12 || dist2 > range * range) return false;
        double cos = (vx * dx + vy * dy + vz * dz) / (Math.sqrt(dist2) * axis);
        return cos >= Math.cos(Math.toRadians(halfAngleDegrees));
    }
}
```

- [ ] **Step 4: Implement `VaporCloudConstruct`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.Targeting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Water as gas (#10): the held breath's cloud of freezing mist (Katara freezing Jet to a tree)
 * and the steam screen (Katara's steam cloud hiding a ship). Mist builds real freeze ticks and
 * slows; steam blinds everyone inside except the bender, whom it hides.
 */
public class VaporCloudConstruct extends WaterConstruct {
    public enum Kind { FREEZING_MIST, STEAM }

    private Kind kind = Kind.FREEZING_MIST;
    private double radius = 3.0;

    public VaporCloudConstruct(EntityType<? extends VaporCloudConstruct> type, Level level) {
        super(type, level);
    }

    public void setup(Kind kind, double radius) {
        this.kind = kind;
        this.radius = Math.max(1.0, Math.min(6.0, radius));
    }

    public Kind kind() { return kind; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        for (LivingEntity e : Targeting.sphere(level, position(), radius, null)) {
            boolean own = isOwnedBy(e);
            if (kind == Kind.FREEZING_MIST && !own) {
                e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 40, e.getTicksFrozen() + 6));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1));
            } else if (kind == Kind.STEAM) {
                if (own) e.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 0, false, false));
                else e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            }
        }
    }

    @Override
    protected VfxSpec vfxSpec() {
        return WaterVfx.burst(position(), WaterPhase.VAPOR, (int) (20 + 8 * radius), radius);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = tag.getInt("Kind") == 1 ? Kind.STEAM : Kind.FREEZING_MIST;
        radius = tag.contains("Radius") ? tag.getDouble("Radius") : 3.0;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        tag.putDouble("Radius", radius);
    }
}
```

- [ ] **Step 5: Implement `WaterDefenseHandler` (the ice gauntlet's parry)**

```java
package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * #5 shift, the ice gauntlet: "a hand sheath that parries". While sheathed, a melee blow (a living
 * direct attacker, not a projectile) is cut to {@link #PARRY_FACTOR} and the attacker is shoved
 * back. Server-side Forge bus handler; the sheath is an expiry time in persistent data.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterDefenseHandler {
    public static final String GAUNTLET_KEY = "avatarbending_ice_gauntlet_until";
    public static final float PARRY_FACTOR = 0.4f;

    private WaterDefenseHandler() {}

    public static void armGauntlet(LivingEntity entity, int ticks) {
        entity.getPersistentData().putLong(GAUNTLET_KEY, entity.level().getGameTime() + ticks);
    }

    public static boolean gauntletActive(LivingEntity entity) {
        return entity.getPersistentData().getLong(GAUNTLET_KEY) > entity.level().getGameTime();
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !gauntletActive(victim)) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return;
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        event.setAmount(event.getAmount() * PARRY_FACTOR);
        attacker.knockback(0.5, victim.getX() - attacker.getX(), victim.getZ() - attacker.getZ());
        if (victim.level() instanceof ServerLevel server) {
            WaterSoundCues.play(server, victim.position(), WaterSoundCues.Cue.ICE_SHATTER, 0.6f);
        }
    }
}
```

- [ ] **Step 6: Implement `IceClaws`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #5 Ice Claws (Novice). Canon: <i>ice claws</i>; <i>ice gauntlet</i>; <i>condensation</i>. The
 * technique "uses very little water", so it is the one attack that works off pure condensation
 * with no source nearby ({@code WaterCastRules}).
 * <ul>
 *   <li>L: melee strikes with frozen claws (reach 3.5).</li>
 *   <li>R: fire the claws forward as three ice darts.</li>
 *   <li>shift: ice gauntlet — a hand sheath that parries melee for ten seconds
 *       ({@link WaterDefenseHandler}).</li>
 * </ul>
 * Animation reference (P-2): hands chamber at the hips palms-up, fingers splayed; water spirals
 * around each finger and locks with a snap; short raking arcs from a high guard, elbows in. Hama.
 */
public final class IceClaws extends WaterAbility {
    public static final Spec CLAWS = new Spec("ice_claws", AbilityVariant.PRIMARY, 4f, 10, WaterPhase.ICE);
    public static final Spec DARTS = new Spec("ice_claws_darts", AbilityVariant.MODIFIER, 7f, 24, WaterPhase.ICE);
    public static final Spec GAUNTLET = new Spec("ice_claws_gauntlet", AbilityVariant.SHIFT, 8f, 100, WaterPhase.ICE);
    public static final int GAUNTLET_TICKS = 200;

    public IceClaws(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new IceClaws(CLAWS), new IceClaws(DARTS), new IceClaws(GAUNTLET));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                LivingEntity target = Targeting.raycastEntity(player, 3.5);
                if (target != null) {
                    target.hurt(WaterDamage.source(player), power.damage(4f + 2f * ctx.charge()));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 0));
                    WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.ICE_SHATTER, 0.7f);
                }
                ctx.vfx().play(WaterVfx.burst(player.getEyePosition().add(player.getLookAngle().scale(1.2)), WaterPhase.ICE, 8, 0.3));
            }
            case MODIFIER -> {
                Vec3 aim = WaterCast.aim(player, power.spreadDegrees());
                for (int i = -1; i <= 1; i++) {
                    Vec3 dir = aim.yRot((float) Math.toRadians(6 * i));
                    WaterProjectileConstruct dart = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(), player,
                            player.getEyePosition().add(dir.scale(0.8)).subtract(0, 0.2, 0),
                            WaterProjectileConstruct.LIFE_TICKS, WaterPhase.ICE, 0.25f);
                    dart.launch(WaterProjectileConstruct.Kind.ICE_DART, dir,
                            power.damage(WaterProjectileConstruct.Kind.ICE_DART.baseDamage()));
                }
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.RELEASE, 0.8f);
            }
            case SHIFT -> {
                WaterDefenseHandler.armGauntlet(player, GAUNTLET_TICKS);
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f);
                ctx.vfx().play(WaterVfx.burst(player.position().add(0, 1.2, 0), WaterPhase.ICE, 12, 0.4));
            }
        }
    }
}
```

- [ ] **Step 7: Implement `IceBreath`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.ConeMath;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.VaporCloudConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #10 Ice Breath (Adept). Canon: <i>ice breath</i>; <i>steam manipulation</i>;
 * <i>condensation</i>; <i>phase change</i> (gas). Zero arm motion — it works arm-bound.
 * <ul>
 *   <li>L: cone of freezing vapor (6 blocks, 25 degrees): real freeze ticks and a slow on bodies,
 *       and every exposed water surface in the cone freezes.</li>
 *   <li>hold L: a deep breath, then a lingering cloud of freezing mist where the bender looks.</li>
 *   <li>R: steam screen — flip the phase the other way and boil a real source into concealing fog.</li>
 *   <li>shift: condense vapor from the air to refill the water skin (or into the hand if none).</li>
 * </ul>
 * Animation reference (P-2): <b>zero arm motion</b> — deep diaphragmatic inhale, shoulders
 * dropping, chin tucked, a held beat, then a long exhale with the head driving forward and the
 * spine unrolling. Katara freezing Jet to a tree; Katara's steam cloud hiding a ship.
 */
public final class IceBreath extends WaterAbility {
    public static final Spec BREATH = new Spec("ice_breath", AbilityVariant.PRIMARY, 9f, 30, WaterPhase.ICE);
    public static final Spec STEAM = new Spec("ice_breath_steam", AbilityVariant.MODIFIER, 10f, 80, WaterPhase.VAPOR);
    public static final Spec CONDENSE = new Spec("ice_breath_condense", AbilityVariant.SHIFT, 5f, 60, WaterPhase.VAPOR);
    public static final double RANGE = 6;
    public static final double HALF_ANGLE = 25;

    public IceBreath(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new IceBreath(BREATH), new IceBreath(STEAM), new IceBreath(CONDENSE));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_BREATH, 1f);
                if (held(ctx)) {
                    BlockHitResult aim = Targeting.lookBlock(player, 8);
                    Vec3 at = aim.getLocation();
                    VaporCloudConstruct cloud = WaterConstruct.spawnFor(level, WaterEntities.VAPOR_CLOUD.get(), player,
                            at, 100, WaterPhase.VAPOR, power.scale());
                    cloud.setup(VaporCloudConstruct.Kind.FREEZING_MIST, 3.0 * Math.max(1f, power.scale()));
                    BlockPos centre = aim.getType() == HitResult.Type.BLOCK
                            ? aim.getBlockPos().relative(aim.getDirection())   // CONTROLLER_RULES 7
                            : BlockPos.containing(at);                          // a miss ends in open air
                    freezeSurfacesNear(level, player, centre, 3, power.freeze());
                    return;
                }
                for (LivingEntity e : Targeting.cone(player, RANGE, HALF_ANGLE)) {
                    e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 40, e.getTicksFrozen() + 60));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                    e.hurt(WaterDamage.source(player), power.damage(1.5f));
                }
                freezeSurfacesInCone(level, player, power.freeze());
                ctx.vfx().play(WaterVfx.cone(player.getEyePosition(), player.getLookAngle(), RANGE, HALF_ANGLE, WaterPhase.ICE));
            }
            case MODIFIER -> steam(ctx, power);
            case SHIFT -> {
                int added = WaterSources.fillSkin(player, 2 + Math.round(2 * ctx.charge()));
                if (added == 0) {
                    WaterMassConstruct mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player,
                            player.getEyePosition().add(player.getLookAngle().scale(1.6)),
                            WaterMassConstruct.LIFE_TICKS, WaterPhase.LIQUID, 0.6f);
                    mass.setVolume(1);
                }
                ctx.vfx().play(WaterVfx.burst(player.getEyePosition(), WaterPhase.VAPOR, 16, 1.2));
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.DRAW, 0.6f);
            }
        }
    }

    /** Freezes every water source with open air above it inside the breath cone (budget 12). */
    public static int freezeSurfacesInCone(ServerLevel level, ServerPlayer player, PhaseChangeRules.Freeze freeze) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockPos c = player.blockPosition();
        int r = (int) Math.ceil(RANGE);
        BlockEditBudget budget = WaterWorldEdit.budget(12);
        int frozen = 0;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (budget.exhausted()) break;
            if (!isSurface(level, pos)) continue;
            Vec3 p = Vec3.atCenterOf(pos);
            if (!ConeMath.inCone(eye.x, eye.y, eye.z, look.x, look.y, look.z, p.x, p.y, p.z, RANGE + 0.5, HALF_ANGLE)) continue;
            if (WaterWorldEdit.freeze(level, player, pos.immutable(), Direction.UP, budget, freeze)) frozen++;
        }
        return frozen;
    }

    private static void freezeSurfacesNear(ServerLevel level, ServerPlayer player, BlockPos center, int r,
                                           PhaseChangeRules.Freeze freeze) {
        BlockEditBudget budget = WaterWorldEdit.budget(16);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 1, r))) {
            if (budget.exhausted()) return;
            if (isSurface(level, pos)) WaterWorldEdit.freeze(level, player, pos.immutable(), Direction.UP, budget, freeze);
        }
    }

    private static boolean isSurface(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource()
                && !level.getBlockState(pos.above()).is(Blocks.WATER);
    }

    private static void steam(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockEditBudget budget = WaterWorldEdit.budget(3);
        BlockPos first = null;
        for (int i = 0; i < 3; i++) {
            BlockPos source = WaterSources.nearestDrawable(player, 6);
            if (source == null) break;
            boolean boiled = level.getBlockState(source).is(Blocks.WATER)
                    ? WaterWorldEdit.evaporate(level, player, source, budget)
                    : WaterWorldEdit.drawSource(level, player, source, budget);
            if (!boiled) break;
            if (first == null) first = source;
        }
        Vec3 at = first != null ? Vec3.atCenterOf(first) : player.getEyePosition().add(player.getLookAngle().scale(3));
        VaporCloudConstruct cloud = WaterConstruct.spawnFor(level, WaterEntities.VAPOR_CLOUD.get(), player,
                at, 160, WaterPhase.VAPOR, power.scale());
        cloud.setup(VaporCloudConstruct.Kind.STEAM, 3.5 * Math.max(1f, power.scale()));
        WaterSoundCues.play(level, at, WaterSoundCues.Cue.STEAM, 1f);
    }
}
```

- [ ] **Step 8: Register, run, prove the guards can fail**

`WaterAbilities.build()` append (contract order: #5 now, #10 is added here too because the two
share this task — `build()` order only needs roots before their variants):
```java
        out.addAll(IceClaws.family());
        out.addAll(IceBreath.family());
```
`WaterEntities` append:
```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.VaporCloudConstruct>> VAPOR_CLOUD =
            ENTITIES.register("vapor_cloud", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.VaporCloudConstruct>of(
                            com.avatarbending.entity.water.VaporCloudConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f).clientTrackingRange(64).updateInterval(2).build("vapor_cloud"));
```
`WaterConstructRenderers.register` append: `event.registerEntityRenderer(WaterEntities.VAPOR_CLOUD.get(), WaterConstructRenderer::new);`
`en_us.json`: `"entity.avatarbending.vapor_cloud": "Vapor"`.

Run UNIT (`*ConeMathTest*` 3 pass), BUILD, GAMETEST (+7). Break-to-red, restoring after each:
1. In `IceBreath.freezeSurfacesInCone` return 0 before the loop. Expected RED:
   `icebreathfreezesawatersurface failed! the freezing cone must turn real water to ice, froze 0`.
2. In `WaterDefenseHandler.onHurt` delete `event.setAmount(...)`. Expected RED:
   `icegauntletparriesmelee failed! a melee blow must be parried down to 4.0, got 10.0`.
3. In `WaterCastRules` remove `"ice_claws"` from the condensation logic by making claws need a source
   (temporarily pass `"stream_the_water"` as the family to `canDraw` for claws). Expected RED:
   `iceclawsworkoffcondensationalone failed! Ice Claws uses very little water: condensation suffices`.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/ConeMath.java src/main/java/com/avatarbending/entity/water/VaporCloudConstruct.java src/main/java/com/avatarbending/ability/water/WaterDefenseHandler.java src/main/java/com/avatarbending/ability/water/IceClaws.java src/main/java/com/avatarbending/ability/water/IceBreath.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/test/java/com/avatarbending/core/water/ConeMathTest.java src/main/java/com/avatarbending/gametest/water/ClawsAndBreathGameTests.java
git commit -m "feat(water): Ice Claws (condensation, darts, gauntlet) and Ice Breath (freeze, mist, steam, condense)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 11: #6 Water Cloak and #7 Ice Spear

- Amendment (Task 1, E10): `Targeting.SurfacePick` is `(BlockPos surface, Direction face, BlockPos adjacent, Vec3 location)`: replace `pick.placePos()` with `pick.adjacent()` and, in the break-to-red step, `pick.hitPos()` with `pick.surface()`.
- Amendment (Task 1, animation): Water Cloak = WA-3 (arms overhead) -> WA-7 / WA-8 (partial). Ice Spear = WS-3 figs 8 / 9 / 10 (strongest).

Spec Adept rows 6-7. The cloak is a held construct riding the bender's shoulders whose tentacles
auto-parry projectiles and grab hostiles (water rope); R turns it into octopus form — six tendrils
striking independently; shift freezes the tendril tips into ice spears mid-swing (a phase change of
the live construct). Ice Spear fires a spike (leaving packed ice where it strikes), hold L erupts an
**iceberg spike** from the water or ice beneath the target (real packed-ice columns that launch it),
R fans ice discs, shift plants a spear in a wall as a foothold (1D `Targeting.surfacePick`, row E10).

**Files:**
- Create: `src/main/java/com/avatarbending/entity/water/WaterCloakConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterCloak.java`
- Create: `src/main/java/com/avatarbending/ability/water/IceSpear.java`
- Modify: `WaterAbilities.java` (2 lines), `WaterEntities.java` (`WATER_CLOAK`), `WaterConstructRenderers.java` (1 line), `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/water/CloakAndSpearGameTests.java`

**Interfaces:**
- Consumes: E10 `Targeting.sphere`, `tether`, `surfacePick` (`SurfacePick.placePos()`, `face()`), E9 `raycastEntity`; Tasks 3-10
- Produces: `WaterCloakConstruct` (`setup(boolean octopus, float damageScale)`, `becomeOctopus()`, `freezeTips()`, `isOctopus()`, `strikeCount()`); `WaterCloak.family()`; `IceSpear.family()`, `IceSpear.icebergSpike(...)`; `WaterEntities.WATER_CLOAK`

- [ ] **Step 1: Write the failing GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterCloakConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #6 Water Cloak and #7 Ice Spear. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CloakAndSpearGameTests {
    private CloakAndSpearGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void cloakTentaclesGrabANearbyHostile(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 10, 1, 11, 2);
        ServerPlayer caster = caster(h, 7, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_cloak");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(7, 1, 5));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "water_cloak", 0f), "the cloak must be accepted");
        List<WaterCloakConstruct> cloaks = inTest(h, WaterCloakConstruct.class);
        h.assertTrue(cloaks.size() == 1, "one cloak");
        h.succeedWhen(() -> {
            h.assertTrue(cloaks.get(0).strikeCount() >= 1, "a tentacle must reach the zombie");
            h.assertTrue(zombie.getHealth() < before, "and hurt it");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void octopusFormStrikesSeveralTargetsAtOnce(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 12, 8, 13, 9);
        ServerPlayer caster = caster(h, 6, 1, 3, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_cloak");
        Zombie left = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 6));
        Zombie right = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 6));
        float l0 = left.getHealth(), r0 = right.getHealth();
        h.assertTrue(cast(caster, state, "water_cloak_octopus", 0f), "R must be accepted");
        h.assertTrue(inTest(h, WaterCloakConstruct.class).get(0).isOctopus(), "octopus form");
        h.succeedWhen(() -> {
            h.assertTrue(left.getHealth() < l0, "the left zombie must be struck");
            h.assertTrue(right.getHealth() < r0, "the right zombie must be struck by another tendril");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceSpearTipsFreezeTheCloak(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 10, 1, 11, 2);
        ServerPlayer caster = caster(h, 7, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_cloak");
        h.assertTrue(cast(caster, state, "water_cloak", 0f), "cloak first");
        h.assertTrue(HeldWaterTracker.holdsLiquid(caster.getUUID()), "a liquid cloak is held water");
        h.assertTrue(cast(caster, state, "water_cloak_ice_spears", 0f), "shift must be accepted");
        WaterCloakConstruct cloak = inTest(h, WaterCloakConstruct.class).get(0);
        h.assertTrue(cloak.phase() == WaterPhase.ICE, "the tendril tips must freeze into ice spears");
        h.assertFalse(HeldWaterTracker.holdsLiquid(caster.getUUID()), "frozen, it no longer conducts");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceSpearAndDiscsHit(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 4, 4, 5, 5);
        ServerPlayer spearman = caster(h, 2, 1, 1, 0f, 0f);
        ServerPlayer discer = caster(h, 6, 1, 1, 0f, 0f);
        BenderState s1 = water(spearman, MasteryTier.ADEPT, "ice_spear");
        BenderState s2 = water(discer, MasteryTier.ADEPT, "ice_spear");
        Zombie a = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 9));
        Zombie b = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 8));
        float a0 = a.getHealth(), b0 = b.getHealth();
        h.assertTrue(cast(spearman, s1, "ice_spear", 0f), "L must be accepted");
        h.assertTrue(cast(discer, s2, "ice_spear_discs", 0f), "R must be accepted");
        h.succeedWhen(() -> {
            h.assertTrue(a.getHealth() < a0, "the ice spear must hit");
            h.assertTrue(b.getHealth() < b0, "the centre ice disc must hit");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void icebergSpikeEruptsFromTheWaterBeneathTheTarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 7, 3, 9);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_spear");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "ice_spear", 1f), "hold L must be accepted");
        for (BlockPos p : new BlockPos[]{new BlockPos(1, 1, 8), new BlockPos(3, 1, 8), new BlockPos(2, 1, 7), new BlockPos(2, 1, 9)}) {
            h.assertTrue(h.getBlockState(p).is(Blocks.PACKED_ICE), "an iceberg spike must rise from the water at " + p);
            h.assertTrue(h.getBlockState(p.above()).is(Blocks.PACKED_ICE), "spikes are at least two blocks tall at " + p);
        }
        h.assertTrue(zombie.getHealth() < before && zombie.getDeltaMovement().y > 0.3, "the target is struck and thrown up");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void anchorPlantsAFootholdInTheWall(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 4; y++) h.setBlock(x, y, 5, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_spear");
        h.assertTrue(cast(caster, state, "ice_spear_anchor", 0f), "shift must be accepted");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 4)).is(Blocks.PACKED_ICE),
                "the anchor must be planted on the near face of the wall at eye height");
        h.succeed();
    }
}
```

- [ ] **Step 2: Run to see it fail** — BUILD fails (missing classes).

- [ ] **Step 3: Implement `WaterCloakConstruct`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.Targeting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * #6 Water Cloak: water climbs the back and settles across the shoulders; tentacles auto-parry
 * projectiles and grab hostiles (water rope). Octopus form: six tendrils striking independently
 * every quarter second. Frozen tips (shift): ice spears — longer reach, harder hits (D1
 * brittleness applies). Targets are hostiles and whoever last hurt the bender.
 */
public class WaterCloakConstruct extends WaterConstruct {
    public static final int LIFE_TICKS = 300;

    private boolean octopus;
    private float damageScale = 1f;
    private int strikes;
    private final Set<UUID> parried = new HashSet<>();

    public WaterCloakConstruct(EntityType<? extends WaterCloakConstruct> type, Level level) {
        super(type, level);
    }

    public void setup(boolean octopus, float damageScale) {
        this.octopus = octopus;
        this.damageScale = damageScale;
    }

    public void becomeOctopus() { this.octopus = true; }

    /** Shift: "freeze the tendril tips into ice spears mid-swing" — an instant phase change. */
    public void freezeTips() { setPhaseNow(WaterPhase.ICE); }

    public boolean isOctopus() { return octopus; }

    public int strikeCount() { return strikes; }

    @Override public boolean holdsWater() { return true; }

    /** Frozen tendril tips are drawn as ice particles, not as a block on the bender's shoulders. */
    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null) {
            collapse();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        setPos(owner.getX(), owner.getY() + 0.8, owner.getZ());
        Vec3 chest = owner.position().add(0, 1.0, 0);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, new AABB(chest, chest).inflate(3.5),
                p -> p.isAlive() && p.getOwner() != owner && !parried.contains(p.getUUID()))) {
            Vec3 v = p.getDeltaMovement();
            if (v.lengthSqr() < 0.0025 || v.dot(chest.subtract(p.position())) <= 0) continue;
            parried.add(p.getUUID());
            p.setDeltaMovement(v.scale(-0.6));
            p.setOwner(owner);
            p.hurtMarked = true;
        }
        boolean ice = phase() == WaterPhase.ICE;
        int period = octopus ? 5 : 10;
        if (tickCount % period != 0) return;
        double reach = ice ? 6.0 : (octopus ? 5.0 : 4.0);
        LivingEntity attacker = owner.getLastHurtByMob();
        List<LivingEntity> targets = Targeting.sphere(level, chest, reach, owner).stream()
                .filter(e -> !isOwnedBy(e) && (e instanceof Enemy || e == attacker))
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(chest)))
                .limit(octopus ? 6 : 1)
                .toList();
        for (LivingEntity e : targets) {
            float amount = (ice ? iceDamage(6f) : (octopus ? 3f : 2f)) * damageScale;
            e.hurt(damageSource(), amount);
            if (!octopus && !ice) {
                Vec3 pull = Targeting.tether(owner, e, reach + 2, 0.6);
                if (pull.lengthSqr() < 1e-6) pull = chest.subtract(e.position()).normalize().scale(0.4);
                e.setDeltaMovement(e.getDeltaMovement().add(pull));
                e.hurtMarked = true;
            }
            strikes++;
        }
        if (!targets.isEmpty()) WaterSoundCues.play(level, chest, WaterSoundCues.Cue.WHIP, 0.6f);
    }

    @Override
    protected VfxSpec vfxSpec() {
        return WaterVfx.ring(position().add(0, 0.4, 0), octopus ? 1.8 : 1.1, phase());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        octopus = tag.getBoolean("Octopus");
        damageScale = tag.contains("DamageScale") ? tag.getFloat("DamageScale") : 1f;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Octopus", octopus);
        tag.putFloat("DamageScale", damageScale);
    }
}
```

- [ ] **Step 4: Implement `WaterCloak`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterCloakConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * #6 Water Cloak (Adept). Canon: <i>water cloak</i>; <i>octopus form</i>; <i>multiple water
 * whips</i>; <i>water rope</i>; <i>crushing grip of seas</i>.
 * <ul>
 *   <li>L: cloak with tentacle arms that auto-parry and grab.</li>
 *   <li>R: octopus form — six tendrils striking and intercepting independently.</li>
 *   <li>shift: freeze the tendril tips into ice spears mid-swing.</li>
 * </ul>
 * Animation reference (P-2): both arms circle overhead and down, water climbing the back and
 * settling across the shoulder blades; the tendrils track the elbows and shoulders, not the hands.
 * Katara against Azula in the Crystal Catacombs; Ming-Hua's variant grows the arms from the torso.
 */
public final class WaterCloak extends WaterAbility {
    public static final Spec CLOAK = new Spec("water_cloak", AbilityVariant.PRIMARY, 14f, 60, WaterPhase.LIQUID);
    public static final Spec OCTOPUS = new Spec("water_cloak_octopus", AbilityVariant.MODIFIER, 20f, 100, WaterPhase.LIQUID);
    public static final Spec ICE_SPEARS = new Spec("water_cloak_ice_spears", AbilityVariant.SHIFT, 8f, 40, WaterPhase.ICE);

    public WaterCloak(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new WaterCloak(CLOAK), new WaterCloak(OCTOPUS), new WaterCloak(ICE_SPEARS));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        List<WaterCloakConstruct> existing = WaterConstructs.ownedBy(player, WaterCloakConstruct.class);
        WaterCloakConstruct cloak = existing.isEmpty() ? null : existing.get(0);
        switch (variant()) {
            case PRIMARY -> {
                if (cloak != null) cloak.discard();
                spawn(player, level, power, false);
            }
            case MODIFIER -> {
                if (cloak != null) cloak.becomeOctopus();
                else spawn(player, level, power, true);
            }
            case SHIFT -> {
                if (cloak == null) cloak = spawn(player, level, power, false);
                cloak.freezeTips();
            }
        }
        WaterSoundCues.play(level, player.position(), variant() == AbilityVariant.SHIFT
                ? WaterSoundCues.Cue.ICE_FREEZE : WaterSoundCues.Cue.DRAW, 0.9f);
    }

    private static WaterCloakConstruct spawn(ServerPlayer player, ServerLevel level, WaterCast.Power power, boolean octopus) {
        WaterCloakConstruct cloak = WaterConstruct.spawnFor(level, WaterEntities.WATER_CLOAK.get(), player,
                player.position().add(0, 0.8, 0), WaterCloakConstruct.LIFE_TICKS, WaterPhase.LIQUID, power.scale());
        cloak.setup(octopus, power.damage(1f));
        return cloak;
    }
}
```

- [ ] **Step 5: Implement `IceSpear`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct.Kind;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #7 Ice Spear (Adept). Canon: <i>ice spear</i>; <i>ice disc</i>; <i>ice projectiles</i>;
 * <i>iceberg spike</i>.
 * <ul>
 *   <li>L: freeze a stream into a spike and fire it (it leaves packed ice where it strikes).</li>
 *   <li>hold L: <b>iceberg spike</b> — packed-ice spikes erupt upward from the water or ice
 *       beneath the target, striking and throwing it. Needs water or ice under the target.</li>
 *   <li>R: a fan of five ice discs.</li>
 *   <li>shift: plant a spear in a surface as a climbable anchor (a packed-ice foothold on the
 *       face you aim at — 1D {@code Targeting.surfacePick}).</li>
 * </ul>
 * Animation reference (P-2): <b>Turn and Strike with Heel (Chuan Shen Teng Chiao)</b> — pivot on
 * the ball of the rear foot, wrists cross at the chest then split apart as the heel kicks out; the
 * spike leaves along the front arm as the heel lands. Pakku; Katara and Yon Rha; the Northern
 * Tribe's offshore spikes.
 */
public final class IceSpear extends WaterAbility {
    public static final Spec SPEAR = new Spec("ice_spear", AbilityVariant.PRIMARY, 12f, 30, WaterPhase.ICE);
    public static final Spec DISCS = new Spec("ice_spear_discs", AbilityVariant.MODIFIER, 14f, 40, WaterPhase.ICE);
    public static final Spec ANCHOR = new Spec("ice_spear_anchor", AbilityVariant.SHIFT, 5f, 20, WaterPhase.ICE);

    public IceSpear(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new IceSpear(SPEAR), new IceSpear(DISCS), new IceSpear(ANCHOR));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                if (held(ctx)) {
                    LivingEntity target = Targeting.raycastEntity(player, 24);
                    if (target != null) icebergSpike(level, player, target, power, ctx.charge() >= 0.95f ? 3 : 2);
                } else {
                    WaterBullet.fire(player, Kind.ICE_SPEAR, WaterPhase.ICE, 0.35f, power);
                }
            }
            case MODIFIER -> {
                Vec3 aim = WaterCast.aim(player, power.spreadDegrees());
                for (int i = -2; i <= 2; i++) {
                    Vec3 dir = aim.yRot((float) Math.toRadians(10 * i));
                    WaterProjectileConstruct disc = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(),
                            player, player.getEyePosition().add(dir.scale(0.8)).subtract(0, 0.2, 0),
                            WaterProjectileConstruct.LIFE_TICKS, WaterPhase.ICE, 0.35f);
                    disc.launch(Kind.ICE_DISC, dir, power.damage(Kind.ICE_DISC.baseDamage()));
                }
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.RELEASE, 0.9f);
            }
            case SHIFT -> {
                Targeting.SurfacePick pick = Targeting.surfacePick(player, 6);
                if (pick == null) return;
                WaterWorldEdit.placeIce(level, player, pick.placePos(), pick.face(), WaterWorldEdit.budget(1),
                        power.freeze(), true, WaterWorldEdit.NO_CAP);
                WaterSoundCues.play(level, Vec3.atCenterOf(pick.placePos()), WaterSoundCues.Cue.ICE_FREEZE, 0.9f);
            }
        }
    }

    /**
     * Raises packed-ice spikes {@code height} tall at the four sides of the target wherever there is
     * water or ice at or just below that spot, then strikes and throws the target. Nothing happens
     * over dry ground (canon: the spike comes from water or ice beneath).
     */
    public static int icebergSpike(ServerLevel level, ServerPlayer player, LivingEntity target, WaterCast.Power power, int height) {
        BlockPos feet = target.blockPosition();
        BlockEditBudget budget = WaterWorldEdit.budget(4 * height);
        int spikes = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos base = feet.relative(side);
            if (!isWaterOrIce(level.getBlockState(base)) && !isWaterOrIce(level.getBlockState(base.below()))) continue;
            boolean raised = false;
            for (int h = 0; h < height; h++) {
                raised |= WaterWorldEdit.placeIce(level, player, base.above(h), Direction.UP, budget, power.freeze(), true, WaterWorldEdit.NO_CAP);
            }
            if (raised) spikes++;
        }
        if (spikes > 0) {
            target.hurt(WaterDamage.source(player), power.damage(6f));
            target.setDeltaMovement(target.getDeltaMovement().add(0, 0.9, 0));
            target.hurtMarked = true;
            WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.ICE_FREEZE, 1.2f);
        }
        return spikes;
    }

    private static boolean isWaterOrIce(BlockState s) {
        return (s.is(Blocks.WATER) && s.getFluidState().isSource()) || s.is(BlockTags.ICE);
    }
}
```

- [ ] **Step 6: Register, run, prove the guards can fail**

`WaterAbilities.build()` append:
```java
        out.addAll(WaterCloak.family());
        out.addAll(IceSpear.family());
```
`WaterEntities` append:
```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterCloakConstruct>> WATER_CLOAK =
            ENTITIES.register("water_cloak", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterCloakConstruct>of(
                            com.avatarbending.entity.water.WaterCloakConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 1.2f).clientTrackingRange(64).updateInterval(1).build("water_cloak"));
```
`WaterConstructRenderers.register` append: `event.registerEntityRenderer(WaterEntities.WATER_CLOAK.get(), WaterConstructRenderer::new);`
`en_us.json`: `"entity.avatarbending.water_cloak": "Water Cloak"`.

Run BUILD, GAMETEST (+6). Break-to-red, restoring after each:
1. `WaterCloakConstruct`: change `.limit(octopus ? 6 : 1)` to `.limit(1)`. Expected RED:
   `octopusformstrikesseveraltargetsatonce failed! the right zombie must be struck by another tendril`
   (or the left one — whichever is farther).
2. `IceSpear.icebergSpike`: replace `placeIce(... base.above(h) ...)` with `base.above(h + 1)` (spikes
   start above the water). Expected RED: `an iceberg spike must rise from the water at ...`.
3. `IceSpear` SHIFT: pass `pick.hitPos()` instead of `pick.placePos()`. Expected RED:
   `anchorplantsafootholdinthewall failed! the anchor must be planted on the near face`.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/entity/water/WaterCloakConstruct.java src/main/java/com/avatarbending/ability/water/WaterCloak.java src/main/java/com/avatarbending/ability/water/IceSpear.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/CloakAndSpearGameTests.java
git commit -m "feat(water): Water Cloak (octopus, ice spear tips) and Ice Spear (iceberg spike, discs, anchor)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 12: #8 Ice Prison and #9 Ice Sled

- Amendment (Task 1, E10): in `IceSled.ramp` replace `pick.placePos()` with `pick.adjacent()`.
- Amendment (Task 1): `IceSledConstruct` inherits noGravity = true from `BendingConstruct`; if the sled relies on vanilla gravity or `move`, call `setNoGravity(false)` in its constructor. It is not pickable; `player.startRiding(sled, true)` (force) is still required.
- Amendment (Task 1, animation): Ice Prison = WS-5 low sweep (creeping ice) -> WS-5 push (seal). Ice Sled = WS-4 fig 11 -> skim; rig limit: needs hip/knee flexion (4-6 px body drop plus bends).

Spec Adept rows 8-9. Ice Prison is all real blocks: creeping ice races along the ground (freezing
the water on its path) and locks the target's feet; hold L envelops the target in a sealed ice dome;
R is full encasement — ice on every side of the target's body and **arms bound** (spec 2.1: a
bound bender loses arm bending — Katara pinning Azula); shift raises Unalaq's ice line. Ice Sled is
lower-body bending that survives arm binding: a ridden sled that lays ice over water, a stepped ice
ramp up a wall with ice hooks where it is sheer, and mist-stepping — short-lived ice under each
footfall.

**Files:**
- Create: `src/main/java/com/avatarbending/entity/water/IceSledConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/water/IcePrison.java`
- Create: `src/main/java/com/avatarbending/ability/water/IceSled.java`
- Modify: `WaterAbilities.java` (2 lines), `WaterEntities.java` (`ICE_SLED`), `WaterConstructRenderers.java` (1 line), `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/water/PrisonAndSledGameTests.java`

**Interfaces:**
- Consumes: E9 `raycastEntity`, E10 `surfacePick`; `ArmBinding` (6); `WaterWorldEdit.placeIce/freeze` (4); Tasks 3-8
- Produces: `IceSledConstruct` (`Kind { SLED, MIST_STEP }`, `setup(Kind, Vec3 direction)`, `kind()`, `MIST_ICE_TICKS`); `IcePrison.family()`, `IcePrison.encase(...)`, `IcePrison.dome(...)`; `IceSled.family()`, `IceSled.ramp(...)`; `WaterEntities.ICE_SLED`

- [ ] **Step 1: Write the failing GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.water.IceSledConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #8 Ice Prison and #9 Ice Sled — real ice, arm binding, lower-body bending. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class PrisonAndSledGameTests {
    private PrisonAndSledGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void creepingIceFreezesThePathAndLocksTheFeet(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 4, 2, 4);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        h.assertTrue(cast(caster, state, "ice_prison", 0f), "the creeping ice must be accepted");
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 4)).is(Blocks.ICE), "water on the path must freeze");
        MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        h.assertTrue(slow != null && slow.getAmplifier() >= 5, "the target's feet must be locked");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceprisonEncasesTheTargetAndBindsItsArms(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        h.assertTrue(cast(caster, state, "ice_prison_encase", 0f), "R must be accepted");
        BlockPos[] shell = {new BlockPos(1, 1, 6), new BlockPos(3, 1, 6), new BlockPos(2, 1, 5), new BlockPos(2, 1, 7),
                new BlockPos(1, 2, 6), new BlockPos(3, 2, 6), new BlockPos(2, 2, 5), new BlockPos(2, 2, 7),
                new BlockPos(2, 3, 6)};
        for (BlockPos p : shell) h.assertTrue(h.getBlockState(p).is(Blocks.ICE), "the prison must be ice at " + p);
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 6)).isAir() && h.getBlockState(new BlockPos(2, 2, 6)).isAir(),
                "the target's own space is left clear (encased, not entombed)");
        h.assertTrue(ArmBinding.isBound(zombie), "full encasement binds the arms (spec 2.1)");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void heldIcePrisonSealsADome(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 1, 2, 2);
        ServerPlayer caster = caster(h, 7, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(7, 1, 7));
        h.assertTrue(cast(caster, state, "ice_prison", 1f), "hold L must be accepted");
        int walls = countBlocks(h, Blocks.ICE, new BlockPos(5, 1, 5), new BlockPos(9, 3, 9));
        h.assertTrue(walls >= 40, "the dome's walls must be real ice (" + walls + ")");
        h.assertTrue(h.getBlockState(new BlockPos(7, 4, 7)).is(Blocks.ICE), "and it is sealed overhead");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceLineRaisesAColumnRow(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        h.assertTrue(cast(caster, state, "ice_prison_line", 0f), "shift must be accepted");
        for (int z = 3; z <= 8; z++) {
            h.assertTrue(h.getBlockState(new BlockPos(2, 1, z)).is(Blocks.ICE)
                    && h.getBlockState(new BlockPos(2, 2, z)).is(Blocks.ICE), "a two-high ice column at z=" + z);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceRampClimbsTheWall(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 4; y++) h.setBlock(x, y, 6, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        h.assertTrue(cast(caster, state, "ice_sled_ramp", 0f), "R must be accepted");
        h.assertTrue(h.getBlockState(new BlockPos(2, 4, 5)).is(Blocks.ICE), "the ramp's top step reaches the wall top");
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.ICE), "the bottom step starts near the bender");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 2)).isAir(), "steps descend: the first step is one block high");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void mistSteppingWorksWithArmsBound(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 3, 2, 0f, 0f);   // standing on nothing, two blocks up
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        ArmBinding.bind(caster, 200);
        h.assertTrue(cast(caster, state, "ice_sled_mist_step", 0f), "the lower body can bend: allowed while arm-bound");
        h.assertTrue(inTest(h, IceSledConstruct.class).get(0).kind() == IceSledConstruct.Kind.MIST_STEP, "mist-stepping");
        h.succeedWhen(() -> h.assertTrue(h.getBlockState(new BlockPos(2, 2, 2)).is(Blocks.ICE),
                "an ice pillar must form under the footfall"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceSledLaysIceAcrossWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        // A stone platform at y=1 with a sunken water lane x1..3, z3..10; a stop wall at z=11.
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 11; z++) h.setBlock(x, 1, z, Blocks.STONE);
        for (int x = 1; x <= 3; x++) for (int z = 3; z <= 10; z++) h.setBlock(x, 1, z, Blocks.WATER);
        for (int x = 0; x <= 4; x++) h.setBlock(x, 2, 11, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 2, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        h.assertTrue(cast(caster, state, "ice_sled", 0f), "L must be accepted");
        h.assertTrue(caster.getVehicle() instanceof IceSledConstruct, "the bender rides the sled");
        h.succeedWhen(() -> {
            h.assertTrue(countBlocks(h, Blocks.ICE, new BlockPos(1, 1, 3), new BlockPos(3, 1, 10)) >= 3,
                    "the sled must slip over the water on a trail of real ice");
            h.assertTrue(inTest(h, IceSledConstruct.class).isEmpty(), "and stop at the wall");
        });
    }
}
```

- [ ] **Step 2: Run to see it fail** — BUILD fails (missing classes).

- [ ] **Step 3: Implement `IceSledConstruct`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * #9: the ice sled / surfboard (a server-driven vehicle the bender rides; it follows the rider's
 * look, lays ice over water — "slip over ice" — and falls off ledges), and mist-stepping (follows
 * the bender and freezes a short-lived ice pillar under each footfall over air or water).
 */
public class IceSledConstruct extends WaterConstruct {
    public enum Kind { SLED, MIST_STEP }

    public static final int SLED_TICKS = 200;
    public static final int MIST_TICKS = 100;
    /** Mist-step pillars melt after 3 seconds (ability cap on the D2 timer). */
    public static final int MIST_ICE_TICKS = 60;
    /** Sled ice trails melt after 10 seconds. */
    public static final int TRAIL_ICE_TICKS = 200;

    private Kind kind = Kind.SLED;
    private Vec3 direction = new Vec3(0, 0, 1);

    public IceSledConstruct(EntityType<? extends IceSledConstruct> type, Level level) {
        super(type, level);
    }

    public void setup(Kind kind, Vec3 direction) {
        this.kind = kind;
        Vec3 flat = new Vec3(direction.x, 0, direction.z);
        this.direction = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    public Kind kind() { return kind; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null) {
            collapse();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (kind == Kind.MIST_STEP) {
            setPos(owner.getX(), owner.getY(), owner.getZ());
            BlockPos below = owner.blockPosition().below();
            BlockState s = level.getBlockState(below);
            if (s.isAir() || (s.is(Blocks.WATER) && s.getFluidState().isSource())) {
                WaterWorldEdit.placeIce(level, owner, below, Direction.UP, WaterWorldEdit.budget(1),
                        WaterCast.freezeOf(owner), false, MIST_ICE_TICKS);
            }
            return;
        }
        if (tickCount > 2 && owner.getVehicle() != this) {   // the rider dismounted: the sled melts away
            discard();
            return;
        }
        Vec3 look = owner.getLookAngle();
        if (look.x * look.x + look.z * look.z > 1e-6) direction = new Vec3(look.x, 0, look.z).normalize();
        double speed = 0.6 * Math.max(1f, size());
        Vec3 next = position().add(direction.scale(speed));
        BlockPos ahead = BlockPos.containing(next.x, getY() + 0.1, next.z);
        if (level.getBlockState(ahead).blocksMotion()) {
            ejectPassengers();
            discard();
            return;
        }
        BlockPos below = BlockPos.containing(next.x, getY() - 0.5, next.z);
        BlockState under = level.getBlockState(below);
        if (under.is(Blocks.WATER) && under.getFluidState().isSource()) {
            WaterWorldEdit.placeIce(level, owner, below, Direction.UP, WaterWorldEdit.budget(1),
                    WaterCast.freezeOf(owner), false, TRAIL_ICE_TICKS);
        }
        double y = level.getBlockState(below).isAir() ? getY() - 0.3 : getY();
        setPos(next.x, y, next.z);
        if (tickCount % 20 == 0) WaterSoundCues.play(level, position(), WaterSoundCues.Cue.SLED, 0.7f);
    }

    @Override
    protected VfxSpec vfxSpec() { return WaterVfx.burst(position(), WaterPhase.ICE, 6, 0.4); }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = tag.getInt("Kind") == 1 ? Kind.MIST_STEP : Kind.SLED;
        direction = new Vec3(tag.getDouble("DX"), 0, tag.getDouble("DZ"));
        if (direction.lengthSqr() < 1e-6) direction = new Vec3(0, 0, 1);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        tag.putDouble("DX", direction.x);
        tag.putDouble("DZ", direction.z);
    }
}
```
(`BlockPos.containing(...)` here samples the cell the sled is moving into, not a ray-hit seed —
CONTROLLER_RULES 7 is about hit faces.) The sled is spawned in the ICE phase, so the client draws it
as a flat ice block (size 0.5) and no particle handle runs; mist-step spawns in VAPOR (particles only).

- [ ] **Step 4: Implement `IcePrison`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * #8 Ice Prison (Adept). Canon: <i>ice prison</i>; <i>ice dome</i>; <i>ice cover</i>; <i>quiet grip
 * of ice</i>; <i>creeping ice</i>; <i>ice line</i>.
 * <ul>
 *   <li>L: creeping ice races along the ground (freezing any water on the path) and locks the
 *       target's feet.</li>
 *   <li>hold L: ice dome — envelop the target, then seal it (a 5x5 ring, three high, roofed).</li>
 *   <li>R: ice prison — full encasement: ice on every side of the body and overhead, arms bound.</li>
 *   <li>shift: ice line — a row of two-high twisting ice columns along the ground.</li>
 * </ul>
 * All ice is real and melts on the D2 timer. Animation reference (P-2): <b>Brush Left Knee and
 * Twist Step (Tso Lou Hsi Yao Pu)</b> — the left palm sweeps down across the knee (laying the
 * creeping ice) while the right palm pushes forward at head height (sealing it). Katara's dome on
 * Zuko; Katara pinning Azula; Unalaq's ice line.
 */
public final class IcePrison extends WaterAbility {
    public static final Spec CREEPING = new Spec("ice_prison", AbilityVariant.PRIMARY, 12f, 40, WaterPhase.ICE);
    public static final Spec ENCASE = new Spec("ice_prison_encase", AbilityVariant.MODIFIER, 22f, 120, WaterPhase.ICE);
    public static final Spec LINE = new Spec("ice_prison_line", AbilityVariant.SHIFT, 14f, 60, WaterPhase.ICE);
    public static final int ENCASE_BIND_TICKS = 100;

    public IcePrison(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new IcePrison(CREEPING), new IcePrison(ENCASE), new IcePrison(LINE));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                LivingEntity target = Targeting.raycastEntity(player, 16);
                if (target == null) return;
                if (held(ctx)) dome(level, player, target, power);
                else creep(level, player, target, power, ctx.charge());
            }
            case MODIFIER -> {
                LivingEntity target = Targeting.raycastEntity(player, 16);
                if (target != null) encase(level, player, target, power);
            }
            case SHIFT -> line(level, player, power);
        }
    }

    private static void creep(ServerLevel level, ServerPlayer player, LivingEntity target, WaterCast.Power power, float charge) {
        Vec3 from = player.position();
        Vec3 to = target.position();
        int steps = (int) Math.ceil(from.distanceTo(to));
        BlockEditBudget budget = WaterWorldEdit.budget(24);
        for (int i = 1; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            BlockPos feet = BlockPos.containing(p.x, from.y, p.z);
            for (BlockPos pos : new BlockPos[]{feet, feet.below()}) {
                if (level.getBlockState(pos).is(Blocks.WATER)) {
                    WaterWorldEdit.freeze(level, player, pos, Direction.UP, budget, power.freeze());
                }
            }
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + Math.round(60 * charge), 6));
        WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.CREEPING_ICE, 1f);
    }

    /** Hold L: a 5x5 ring three high around the target's feet, roofed over the inner 3x3. */
    public static int dome(ServerLevel level, ServerPlayer player, LivingEntity target, WaterCast.Power power) {
        BlockPos c = target.blockPosition();
        BlockEditBudget budget = WaterWorldEdit.budget(60);
        int placed = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean ring = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (ring) {
                    for (int y = 0; y < 3; y++) {
                        if (WaterWorldEdit.placeIce(level, player, c.offset(dx, y, dz), Direction.UP, budget,
                                power.freeze(), false, WaterWorldEdit.NO_CAP)) placed++;
                    }
                } else if (WaterWorldEdit.placeIce(level, player, c.offset(dx, 3, dz), Direction.DOWN, budget,
                        power.freeze(), false, WaterWorldEdit.NO_CAP)) {
                    placed++;
                }
            }
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
        WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.ICE_FREEZE, 1.2f);
        return placed;
    }

    /** R: ice against every side of the body (feet and head level) and overhead; arms bound. */
    public static int encase(ServerLevel level, ServerPlayer player, LivingEntity target, WaterCast.Power power) {
        BlockPos feet = target.blockPosition();
        BlockEditBudget budget = WaterWorldEdit.budget(9);
        int placed = 0;
        for (int y = 0; y < 2; y++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (WaterWorldEdit.placeIce(level, player, feet.above(y).relative(side), side.getOpposite(), budget,
                        power.freeze(), false, WaterWorldEdit.NO_CAP)) placed++;
            }
        }
        if (WaterWorldEdit.placeIce(level, player, feet.above(2), Direction.DOWN, budget, power.freeze(), false,
                WaterWorldEdit.NO_CAP)) placed++;
        target.hurt(WaterDamage.source(player), power.damage(2f));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ENCASE_BIND_TICKS, 6));
        ArmBinding.bind(target, ENCASE_BIND_TICKS);
        WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.ICE_FREEZE, 1.2f);
        return placed;
    }

    private static void line(ServerLevel level, ServerPlayer player, WaterCast.Power power) {
        Direction facing = Direction.fromYRot(player.getYRot());
        BlockPos start = player.blockPosition();
        BlockEditBudget budget = WaterWorldEdit.budget(16);
        Set<LivingEntity> struck = new HashSet<>();
        for (int d = 2; d <= 9; d++) {
            BlockPos col = start.relative(facing, d);
            WaterWorldEdit.placeIce(level, player, col, Direction.UP, budget, power.freeze(), false, WaterWorldEdit.NO_CAP);
            WaterWorldEdit.placeIce(level, player, col.above(), Direction.UP, budget, power.freeze(), false, WaterWorldEdit.NO_CAP);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(col).inflate(0.8, 1, 0.8),
                    e -> e.isAlive() && e != player)) {
                if (struck.add(e)) {
                    e.hurt(WaterDamage.source(player), power.damage(4f));
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
                    e.hurtMarked = true;
                }
            }
        }
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.CREEPING_ICE, 1f);
    }
}
```
(`BlockPos.containing(p.x, from.y, p.z)` samples the ground cells along the path at the bender's foot
level — a walk, not a ray hit.)

- [ ] **Step 5: Implement `IceSled`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.IceSledConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * #9 Ice Sled (Adept). Canon: <i>ice sled</i>; <i>ice ramp</i>; <i>ice ladder</i>; <i>ice hook</i>;
 * <i>slip over ice</i>; <i>mist-stepping</i>; <i>water gliding</i>. "The lower body can bend" —
 * the whole family survives arm binding ({@code WaterPassives.allowedWhileArmsBound}).
 * <ul>
 *   <li>L: form a sled/surfboard and ride it at speed; it lays ice over water.</li>
 *   <li>R: ice ramp up a vertical surface — stepped ice columns from the wall face back toward the
 *       bender (up to five steps); where the wall is taller than the ramp (sheer), ice hooks
 *       every second block up the face.</li>
 *   <li>shift: mist-stepping — short-lived ice pillars form under each footfall (the waterbending
 *       derivative of the Flying Opera Company's dust-stepping).</li>
 * </ul>
 * Animation reference (P-2): <b>Squatting Whip (Tan Pien Hsia Shih)</b> — the body drops low along
 * the rear leg with the lead hand skimming the ground, laying a surface and then riding it. Katara's
 * surfboard at the Serpent's Pass; Ming-Hua's hooks up P'Li's prison wall.
 */
public final class IceSled extends WaterAbility {
    public static final Spec SLED = new Spec("ice_sled", AbilityVariant.PRIMARY, 10f, 60, WaterPhase.ICE);
    public static final Spec RAMP = new Spec("ice_sled_ramp", AbilityVariant.MODIFIER, 12f, 60, WaterPhase.ICE);
    public static final Spec MIST_STEP = new Spec("ice_sled_mist_step", AbilityVariant.SHIFT, 8f, 80, WaterPhase.VAPOR);
    public static final int MAX_STEPS = 5;
    public static final int MAX_WALL = 12;

    public IceSled(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new IceSled(SLED), new IceSled(RAMP), new IceSled(MIST_STEP));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                IceSledConstruct sled = WaterConstruct.spawnFor(level, WaterEntities.ICE_SLED.get(), player,
                        player.position(), IceSledConstruct.SLED_TICKS, WaterPhase.ICE, 0.5f * power.scale());
                sled.setup(IceSledConstruct.Kind.SLED, player.getLookAngle());
                player.startRiding(sled, true);
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.SLED, 1f);
            }
            case MODIFIER -> ramp(level, player, power);
            case SHIFT -> {
                IceSledConstruct steps = WaterConstruct.spawnFor(level, WaterEntities.ICE_SLED.get(), player,
                        player.position(), IceSledConstruct.MIST_TICKS, WaterPhase.VAPOR, 0.5f);
                steps.setup(IceSledConstruct.Kind.MIST_STEP, player.getLookAngle());
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.6f);
            }
        }
    }

    /** R: stepped ice ramp against the wall the bender aims at, plus hooks where it is sheer. */
    public static int ramp(ServerLevel level, ServerPlayer player, WaterCast.Power power) {
        Targeting.SurfacePick pick = Targeting.surfacePick(player, 6);
        if (pick == null || pick.face().getAxis().isVertical()) return 0;
        Direction face = pick.face();
        BlockPos base = pick.placePos();
        int guard = 0;
        while (level.getBlockState(base.below()).isAir() && guard++ < 8) base = base.below();
        BlockPos wall = base.relative(face.getOpposite());
        int height = 0;
        while (height < MAX_WALL && level.getBlockState(wall.above(height)).blocksMotion()) height++;
        if (height == 0) return 0;
        BlockEditBudget budget = WaterWorldEdit.budget(MAX_STEPS * (MAX_STEPS + 1) / 2 + MAX_WALL / 2);
        int placed = 0;
        int steps = Math.min(height, MAX_STEPS);
        for (int k = 0; k < steps; k++) {
            BlockPos column = base.relative(face, k);
            for (int y = 0; y < height - k && y < MAX_STEPS; y++) {
                if (WaterWorldEdit.placeIce(level, player, column.above(y), face, budget, power.freeze(), false,
                        WaterWorldEdit.NO_CAP)) placed++;
            }
        }
        for (int y = MAX_STEPS + 1; y < height; y += 2) {   // sheer: ice hooks up the face
            if (WaterWorldEdit.placeIce(level, player, base.above(y), face, budget, power.freeze(), true,
                    WaterWorldEdit.NO_CAP)) placed++;
        }
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 1f);
        return placed;
    }
}
```

- [ ] **Step 6: Register, run, prove the guards can fail**

`WaterAbilities.build()` append:
```java
        out.addAll(IcePrison.family());
        out.addAll(IceSled.family());
```
`WaterEntities` append:
```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.IceSledConstruct>> ICE_SLED =
            ENTITIES.register("ice_sled", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.IceSledConstruct>of(
                            com.avatarbending.entity.water.IceSledConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 0.4f).clientTrackingRange(64).updateInterval(1).build("ice_sled"));
```
`WaterConstructRenderers.register` append: `event.registerEntityRenderer(WaterEntities.ICE_SLED.get(), WaterConstructRenderer::new);`
`en_us.json`: `"entity.avatarbending.ice_sled": "Ice Sled"`.

Run BUILD, GAMETEST (+7). Break-to-red, restoring after each:
1. `IcePrison.encase`: delete `ArmBinding.bind(...)`. Expected RED: `full encasement binds the arms (spec 2.1)`.
2. `IcePrison.encase`: offset the shell by one more block (`relative(side, 2)`). Expected RED: `the prison must be ice at ...`.
3. In `WaterCastRules.decide`, pass `false` to nothing but force `armsBound` denial for every name
   (replace the `allowedWhileArmsBound` call with `false`). Expected RED:
   `miststeppingworkswitharmsbound failed! the lower body can bend: allowed while arm-bound`.
4. `IceSled.ramp`: swap `base.relative(face, k)` for `base.relative(face.getOpposite(), k)` (into the wall). Expected RED:
   `the bottom step starts near the bender`.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/entity/water/IceSledConstruct.java src/main/java/com/avatarbending/ability/water/IcePrison.java src/main/java/com/avatarbending/ability/water/IceSled.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/PrisonAndSledGameTests.java
git commit -m "feat(water): Ice Prison (creeping ice, dome, encase binds arms, ice line) and Ice Sled (sled, ramp, mist-step)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 13: #11 Water Spout and #12 Water Rings (+ suspending rain, D7)

- Amendment (Task 1): `WaterSpoutConstruct` / `SuspendedRainConstruct` use `clientTrackingRange(4)` and the Task 7 hit amendments; spout and rain eclipse checks use `LunarEclipseSchedule.isEclipse(t, WaterConfig.eclipsePeriod())`.
- Amendment (Task 1, animation): Water Spout has no image (comment the spec description). Water Rings = WA-3 -> WA-6 (partial).

Spec Adept rows 11-12. The spout lifts its bender on a coiling pillar whose height is **capped by the
water actually around them** (canon; `SpoutMath`, rain adds its share); R is the water drill that
bores real blocks along the look line (hit block first, then deeper along the axis opposite the hit
face); shift is a maelstrom on open water that drags bodies to its centre. Water Rings are one to
three rings orbiting the body — defensive (they turn projectiles and open push-and-pull) and a
**firing platform** (Water Bullet spends a ring instead of drawing a source); R sharpens them into
razor rings; shift is **suspending rain** — during rain, every drop in the vicinity freezes in place
and **projectiles through the field stop dead (D7)**.

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/SpoutMath.java`
- Create: `src/main/java/com/avatarbending/entity/water/WaterSpoutConstruct.java`
- Create: `src/main/java/com/avatarbending/entity/water/SuspendedRainConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterSpout.java`
- Create: `src/main/java/com/avatarbending/ability/water/WaterRings.java`
- Modify: `src/main/java/com/avatarbending/entity/water/WaterWardConstruct.java` (`spendRing()`)
- Modify: `src/main/java/com/avatarbending/ability/water/WaterBullet.java` (fire from a ring)
- Modify: `WaterAbilities.java` (2 lines), `WaterEntities.java` (`WATER_SPOUT`, `SUSPENDED_RAIN`), `WaterConstructRenderers.java` (2 lines), `en_us.json`
- Test: `src/test/java/com/avatarbending/core/water/SpoutMathTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/SpoutAndRingsGameTests.java`

**Interfaces:**
- Consumes: E9 `Targeting.lookBlock`, E10 `Targeting.sphere`, `tether`; Tasks 3-12 (`WaterWardConstruct`, `WaterSources.countWater`, `WaterWorldEdit.drillBreak`)
- Produces: `SpoutMath.height(int waterBlocks, float charge)`, `WATER_PER_BLOCK`, `MAX_HEIGHT`, `RAIN_BONUS_WATER`; `WaterSpoutConstruct` (`Kind { SPOUT, MAELSTROM }`, `setupSpout(int, double)`, `setupMaelstrom()`, `maxHeight()`, `kind()`); `SuspendedRainConstruct` (`haltedCount()`, `RADIUS`); `WaterWardConstruct.spendRing()`; `WaterSpout.family()`, `WaterSpout.COUNT_RADIUS/COUNT_DOWN/COUNT_UP`, `WaterSpout.availableWater(ServerPlayer)`; `WaterRings.family()`; `WaterEntities.WATER_SPOUT`, `SUSPENDED_RAIN`

- [ ] **Step 1: Write the failing tests**

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Spec #11: "hold L: greater height — capped by available water, per canon". */
class SpoutMathTest {
    @Test
    void heightIsCappedByAvailableWater() {
        assertEquals(2, SpoutMath.height(6, 1f));
        assertEquals(5, SpoutMath.height(15, 1f));
        assertTrue(SpoutMath.height(6, 1f) < SpoutMath.height(60, 1f));
    }

    @Test
    void heightIsCappedByTheHoldAndByTheMaximum() {
        assertEquals(3, SpoutMath.height(1000, 0f), "a tap asks for three blocks");
        assertEquals(SpoutMath.MAX_HEIGHT, SpoutMath.height(1000, 1f));
    }

    @Test
    void noWaterNoSpout() {
        assertEquals(0, SpoutMath.height(0, 1f));
        assertEquals(0, SpoutMath.height(SpoutMath.WATER_PER_BLOCK - 1, 1f));
    }
}
```

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSpout;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.entity.water.SuspendedRainConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterSpoutConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #11 Water Spout and #12 Water Rings. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpoutAndRingsGameTests {
    private SpoutAndRingsGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void spoutHeightIsCappedByNearbyWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 3, 3, 4);        // 6 sources beside the small lane
        pool(h, 9, 3, 13, 5);       // 15 sources beside the big lane
        ServerPlayer small = caster(h, 2, 1, 1, 0f, 0f);
        ServerPlayer big = caster(h, 11, 1, 1, 0f, 0f);
        BenderState s1 = water(small, MasteryTier.ADEPT, "water_spout");
        BenderState s2 = water(big, MasteryTier.ADEPT, "water_spout");
        int waterSmall = WaterSpout.availableWater(small);
        int waterBig = WaterSpout.availableWater(big);
        h.assertTrue(cast(small, s1, "water_spout", 1f), "small lane spout accepted");
        h.assertTrue(cast(big, s2, "water_spout", 1f), "big lane spout accepted");
        WaterSpoutConstruct a = WaterConstructs.ownedBy(small, WaterSpoutConstruct.class).get(0);
        WaterSpoutConstruct b = WaterConstructs.ownedBy(big, WaterSpoutConstruct.class).get(0);
        h.assertTrue(a.maxHeight() == SpoutMath.height(waterSmall, 1f), "small spout height = SpoutMath(" + waterSmall + ")");
        h.assertTrue(b.maxHeight() == SpoutMath.height(waterBig, 1f), "big spout height = SpoutMath(" + waterBig + ")");
        h.assertTrue(a.maxHeight() < b.maxHeight(), "less water, lower spout: " + a.maxHeight() + " vs " + b.maxHeight());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterDrillBoresThroughTheWall(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) for (int z = 5; z <= 6; z++) h.setBlock(x, y, z, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        h.assertTrue(cast(caster, state, "water_spout_drill", 0f), "R must be accepted");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 5)).isAir(), "the drill bores the struck block");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).isAir(), "and the one behind it");
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 5)).is(Blocks.STONE), "a single-row bore, nothing else");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void maelstromDragsBodiesToItsCentre(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 4, 7, 10);
        ServerPlayer caster = caster(h, 4, 1, 1, 0f, 30f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 9));
        h.assertTrue(cast(caster, state, "water_spout_maelstrom", 0f), "shift on open water must be accepted");
        WaterSpoutConstruct maelstrom = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
        h.assertTrue(maelstrom.kind() == WaterSpoutConstruct.Kind.MAELSTROM, "a maelstrom");
        h.succeedWhen(() -> {
            Vec3 toCentre = maelstrom.position().subtract(zombie.position());
            h.assertTrue(zombie.getDeltaMovement().dot(toCentre) > 0, "the zombie must be pulled toward the centre");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void ringsTurnAnArrowAndFeedTheBullet(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings", "water_bullet");
        h.assertTrue(cast(caster, state, "water_rings", 1f), "held rings accepted");
        WaterWardConstruct rings = WaterConstructs.ownedBy(caster, WaterWardConstruct.class).get(0);
        h.assertTrue(rings.kind() == WaterWardConstruct.Kind.RINGS && rings.rings() == 3, "hold L: three rings");
        int poolBefore = countBlocks(h, Blocks.WATER, new BlockPos(8, 1, 1), new BlockPos(9, 1, 2));
        h.assertTrue(cast(caster, state, "water_bullet", 0f), "the bullet fires from a ring");
        h.assertTrue(rings.rings() == 2, "one ring spent as the bullet");
        h.assertTrue(countBlocks(h, Blocks.WATER, new BlockPos(8, 1, 1), new BlockPos(9, 1, 2)) == poolBefore,
                "no source block drawn: the ring was the water");
        Arrow arrow = WhipAndShieldGameTests.arrow(h, 2.5, 2.0, 9.5, new Vec3(0, 0, -1.2));
        h.succeedWhen(() -> {
            h.assertTrue(rings.deflectedCount() == 1 && arrow.getDeltaMovement().z > 0, "the rings turn the arrow");
            h.assertTrue(WaterCast.pushPullOpen(caster), "and open the push-and-pull window");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void razorRingsCut(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "water_rings_razor", 0f), "R must be accepted");
        h.assertTrue(WaterConstructs.ownedBy(caster, WaterWardConstruct.class).get(0).isRazor(), "razor rings");
        h.succeedWhen(() -> h.assertTrue(zombie.getHealth() < before, "razor rings must cut a body inside their reach"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH_RAIN)
    public static void suspendingRainStopsAnArrowInMidAir(GameTestHelper h) {
        rainyDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        h.assertTrue(cast(caster, state, "water_rings_suspend_rain", 0f), "in rain, shift must be accepted");
        SuspendedRainConstruct field = WaterConstructs.ownedBy(caster, SuspendedRainConstruct.class).get(0);
        Arrow arrow = WhipAndShieldGameTests.arrow(h, 2.5, 2.6, 8.5, new Vec3(0, 0, -1.2));
        h.runAfterDelay(6, () -> {
            h.assertTrue(field.haltedCount() >= 1, "D7: the field must catch the arrow");
            h.assertTrue(arrow.getDeltaMovement().length() < 0.01, "the arrow must hang still, v=" + arrow.getDeltaMovement());
            h.assertTrue(arrow.getY() > h.absoluteVec(new Vec3(0, 1.5, 0)).y, "and hang in the air, not on the ground");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void suspendingRainNeedsRain(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        h.assertFalse(cast(caster, state, "water_rings_suspend_rain", 0f), "no rain: nothing to suspend");
        h.succeed();
    }
}
```

- [ ] **Step 2: Run to see them fail** — UNIT `*SpoutMathTest*` fails; BUILD fails.

- [ ] **Step 3: Implement `SpoutMath` (pure)**

```java
package com.avatarbending.core.water;

/**
 * Water Spout height (spec #11): the hold asks for 3 to 12 blocks; the water around the bender
 * caps it — every {@link #WATER_PER_BLOCK} source blocks lift one block of spout. Rain counts as
 * {@link #RAIN_BONUS_WATER} blocks of water. Pure.
 */
public final class SpoutMath {
    public static final int WATER_PER_BLOCK = 3;
    public static final int MAX_HEIGHT = 12;
    public static final int RAIN_BONUS_WATER = 12;

    private SpoutMath() {}

    public static int height(int waterBlocks, float charge) {
        float c = Math.max(0f, Math.min(1f, charge));
        int requested = 3 + Math.round(9 * c);
        int available = Math.max(0, waterBlocks) / WATER_PER_BLOCK;
        return Math.min(MAX_HEIGHT, Math.min(requested, available));
    }
}
```

- [ ] **Step 4: Implement `WaterSpoutConstruct`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.primitive.Targeting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * #11: the water spout (a coiling pillar under the bender; lifts them to its capped height and
 * holds them there, fall damage cleared, mobile while raised) and the maelstrom (a whirlpool on
 * open water that drags every other body toward its centre and batters those at the eye).
 */
public class WaterSpoutConstruct extends WaterConstruct {
    public enum Kind { SPOUT, MAELSTROM }

    public static final double MAELSTROM_RADIUS = 6.0;

    private Kind kind = Kind.SPOUT;
    private int maxHeight;
    private double baseY;

    public WaterSpoutConstruct(EntityType<? extends WaterSpoutConstruct> type, Level level) {
        super(type, level);
    }

    public void setupSpout(int maxHeight, double baseY) {
        this.kind = Kind.SPOUT;
        this.maxHeight = maxHeight;
        this.baseY = baseY;
    }

    public void setupMaelstrom() { this.kind = Kind.MAELSTROM; }

    public Kind kind() { return kind; }

    public int maxHeight() { return maxHeight; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        if (kind == Kind.SPOUT) {
            if (owner == null) {
                collapse();
                return;
            }
            setPos(owner.getX(), baseY, owner.getZ());
            double top = baseY + maxHeight;
            Vec3 v = owner.getDeltaMovement();
            owner.setDeltaMovement(v.x, owner.getY() < top - 0.2 ? 0.35 : 0.0, v.z);
            owner.resetFallDistance();
            owner.hurtMarked = true;
            if (tickCount % 30 == 0) WaterSoundCues.play(level, position(), WaterSoundCues.Cue.SPOUT_LOOP, 0.8f);
            return;
        }
        Vec3 centre = position();
        for (LivingEntity e : Targeting.sphere(level, centre, MAELSTROM_RADIUS, owner)) {
            if (isOwnedBy(e)) continue;
            Vec3 pull = Targeting.tether(this, e, MAELSTROM_RADIUS + 1, 0.25);
            if (pull.lengthSqr() < 1e-6) pull = centre.subtract(e.position()).normalize().scale(0.25);
            e.setDeltaMovement(e.getDeltaMovement().add(pull));
            e.hurtMarked = true;
            if (tickCount % 10 == 0 && e.distanceToSqr(centre) < 2.25) e.hurt(damageSource(), 2f);
        }
        if (tickCount % 30 == 0) WaterSoundCues.play(level, centre, WaterSoundCues.Cue.SPOUT_LOOP, 1f);
    }

    @Override
    protected VfxSpec vfxSpec() {
        return kind == Kind.SPOUT
                ? WaterVfx.stream(new Vec3(getX(), baseY, getZ()), new Vec3(getX(), baseY + Math.max(1, maxHeight), getZ()),
                        phase(), 1.2f)
                : WaterVfx.ring(position(), 3.0, phase());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = tag.getInt("Kind") == 1 ? Kind.MAELSTROM : Kind.SPOUT;
        maxHeight = tag.getInt("MaxHeight");
        baseY = tag.getDouble("BaseY");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        tag.putInt("MaxHeight", maxHeight);
        tag.putDouble("BaseY", baseY);
    }
}
```

- [ ] **Step 5: Implement `SuspendedRainConstruct` (D7)**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * #12 shift, suspending rain: during rain every droplet near the bender freezes in place for a few
 * seconds (the suspended rain in front of Yon Rha). <b>D7</b>: it also halts projectiles through
 * the field — canon shows only an atmospheric effect; the defensive function is what makes it
 * worth a slot. Halted projectiles hang weightless until the field ends, then fall.
 */
public class SuspendedRainConstruct extends WaterConstruct {
    public static final double RADIUS = 8.0;
    public static final int LIFE_TICKS = 100;

    private final Map<UUID, Boolean> held = new HashMap<>();
    private int halted;

    public SuspendedRainConstruct(EntityType<? extends SuspendedRainConstruct> type, Level level) {
        super(type, level);
    }

    public int haltedCount() { return halted; }

    /** Frozen rain is a haze of ice glints, not a block. */
    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        Vec3 centre = owner != null ? owner.position().add(0, 1, 0) : position();
        setPos(centre.x, centre.y, centre.z);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, new AABB(centre, centre).inflate(RADIUS),
                p -> p.isAlive() && p.getOwner() != owner && p.position().distanceToSqr(centre) <= RADIUS * RADIUS)) {
            if (!held.containsKey(p.getUUID())) {
                held.put(p.getUUID(), p.isNoGravity());
                halted++;
            }
            p.setDeltaMovement(Vec3.ZERO);
            p.setNoGravity(true);
            p.hurtMarked = true;
        }
    }

    private void release() {
        if (!(level() instanceof ServerLevel level)) return;
        for (Map.Entry<UUID, Boolean> e : held.entrySet()) {
            Entity entity = level.getEntity(e.getKey());
            if (entity instanceof Projectile p && p.isAlive()) p.setNoGravity(e.getValue());
        }
        held.clear();
    }

    @Override
    protected void onExpire() { release(); }

    @Override
    public void remove(RemovalReason reason) {
        release();
        super.remove(reason);
    }

    @Override
    protected VfxSpec vfxSpec() {
        return WaterVfx.burst(position(), WaterPhase.ICE, 40, RADIUS * 0.8);
    }
}
```

- [ ] **Step 6: Add `spendRing()` to `WaterWardConstruct` and let Water Bullet fire from a ring**

In `WaterWardConstruct`, add:
```java
    /** #12 "a firing platform": spends one ring as a bullet's water; the last ring ends the ward. */
    public boolean spendRing() {
        if (kind != Kind.RINGS || rings <= 0) return false;
        rings--;
        if (rings == 0) discard();
        return true;
    }
```
In `WaterBullet.run`, replace the `else { BlockPos source = ... }` fallback block with:
```java
        } else {
            WaterWardConstruct ring = WaterConstructs.ownedBy(player, WaterWardConstruct.class).stream()
                    .filter(w -> w.kind() == WaterWardConstruct.Kind.RINGS).findFirst().orElse(null);
            if (ring == null || !ring.spendRing()) {
                BlockPos source = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
                if (source != null) WaterWorldEdit.drawSource(player.serverLevel(), player, source, WaterWorldEdit.budget(1));
            }
            size = 0.6f * power.scale();
            phase = WaterPhase.LIQUID;
        }
```
(add `import com.avatarbending.entity.water.WaterWardConstruct;`).

- [ ] **Step 7: Implement `WaterSpout`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterSpoutConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #11 Water Spout (Adept). Canon: <i>water spout / water vortex / water tower</i>; <i>water
 * drill</i>; <i>maelstrom</i>; <i>water slide</i>.
 * <ul>
 *   <li>L: rise on a coiling pillar, mobile while raised; hold L: greater height — capped by
 *       available water ({@link SpoutMath}: the source blocks within 4 blocks around and below, plus
 *       rain).</li>
 *   <li>R: water drill — the spinning column projected forward bores through the struck block and
 *       deeper along the look line (2-4 blocks, no harder than deepslate).</li>
 *   <li>shift: maelstrom on open water (at least 9 source blocks around the aimed point), pulling
 *       entities in.</li>
 * </ul>
 * Animation reference (P-2): both palms describe continuous vertical circles on opposite phase
 * while the hips rotate beneath; the spout coils like a snake around the lower body and lifts it
 * clear of the surface. Aang's first spout; Pakku during the siege; Unalaq's drill.
 */
public final class WaterSpout extends WaterAbility {
    public static final Spec SPOUT = new Spec("water_spout", AbilityVariant.PRIMARY, 14f, 60, WaterPhase.LIQUID);
    public static final Spec DRILL = new Spec("water_spout_drill", AbilityVariant.MODIFIER, 16f, 60, WaterPhase.LIQUID);
    public static final Spec MAELSTROM = new Spec("water_spout_maelstrom", AbilityVariant.SHIFT, 20f, 120, WaterPhase.LIQUID);
    public static final int COUNT_RADIUS = 4;
    public static final int COUNT_DOWN = 4;
    public static final int COUNT_UP = 1;
    public static final int MAELSTROM_MIN_WATER = 9;

    public WaterSpout(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new WaterSpout(SPOUT), new WaterSpout(DRILL), new WaterSpout(MAELSTROM));
    }

    /** Water available to lift a spout: nearby source blocks plus rain. */
    public static int availableWater(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        int water = WaterSources.countWater(level, feet, COUNT_RADIUS, COUNT_DOWN, COUNT_UP);
        if (level.isRainingAt(feet.above())) water += SpoutMath.RAIN_BONUS_WATER;
        return water;
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                int height = SpoutMath.height(availableWater(player), ctx.charge());
                if (height == 0) {
                    if (player.connection != null) {
                        player.displayClientMessage(Component.translatable("message.avatarbending.water.spout_too_little"), true);
                    }
                    return;
                }
                for (WaterSpoutConstruct old : WaterConstructs.ownedBy(player, WaterSpoutConstruct.class)) {
                    if (old.kind() == WaterSpoutConstruct.Kind.SPOUT) old.discard();
                }
                WaterSpoutConstruct spout = WaterConstruct.spawnFor(level, WaterEntities.WATER_SPOUT.get(), player,
                        player.position(), 100 + Math.round(100 * ctx.charge()), WaterPhase.LIQUID, power.scale());
                spout.setupSpout(height, player.getY());
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.SPOUT_LOOP, 1f);
            }
            case MODIFIER -> drill(ctx, power);
            case SHIFT -> {
                Vec3 eye = player.getEyePosition();
                BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(12)),
                        ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
                BlockPos centre = null;
                if (hit.getType() == HitResult.Type.BLOCK && level.getBlockState(hit.getBlockPos()).is(Blocks.WATER)) {
                    centre = hit.getBlockPos();
                } else {
                    BlockPos near = WaterSources.nearestDrawable(player, 12);
                    if (near != null && level.getBlockState(near).is(Blocks.WATER)) centre = near;
                }
                if (centre == null || WaterSources.countWater(level, centre, 3, 2, 0) < MAELSTROM_MIN_WATER) return;
                WaterSpoutConstruct maelstrom = WaterConstruct.spawnFor(level, WaterEntities.WATER_SPOUT.get(), player,
                        Vec3.atCenterOf(centre), 120, WaterPhase.LIQUID, power.scale());
                maelstrom.setupMaelstrom();
            }
        }
    }

    private static void drill(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockHitResult hit = Targeting.lookBlock(player, 12);
        if (hit.getType() != HitResult.Type.BLOCK) return;
        int depth = 2 + Math.round(2 * ctx.charge());
        Direction inward = hit.getDirection().getOpposite();
        BlockEditBudget budget = WaterWorldEdit.budget(depth);
        for (int d = 0; d < depth; d++) {
            if (!WaterWorldEdit.drillBreak(level, player, hit.getBlockPos().relative(inward, d), budget)) break;
        }
        ctx.vfx().play(WaterVfx.stream(player.getEyePosition(), hit.getLocation(), WaterPhase.LIQUID, 1.4f * power.scale()));
        WaterSoundCues.play(level, hit.getLocation(), WaterSoundCues.Cue.SPOUT_LOOP, 1.2f);
    }
}
```

- [ ] **Step 8: Implement `WaterRings`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.SuspendedRainConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * #12 Water Rings (Adept). Canon: <i>water ring</i>; <i>rings of water</i>; <i>razor rings</i>;
 * <i>suspending rain</i>.
 * <ul>
 *   <li>L: one, two or three rings (by the hold) orbiting the body — defensive (they turn
 *       projectiles and open push-and-pull) and a firing platform (Water Bullet spends a ring).</li>
 *   <li>R: razor rings — the rings sharpen and cut whoever is inside their reach.</li>
 *   <li>shift: suspending rain — during rain, freeze every droplet nearby in place for five
 *       seconds, halting projectiles through the field (D7). Refused without rain.</li>
 * </ul>
 * Animation reference (P-2): arms sweep in horizontal circles at three heights — waist, chest,
 * overhead — the torso spiralling between them so no ring ever stops. Pakku's ring; Kya against
 * Zaheer; Katara's razor rings; the suspended rain in front of Yon Rha.
 */
public final class WaterRings extends WaterAbility {
    public static final Spec RINGS = new Spec("water_rings", AbilityVariant.PRIMARY, 10f, 40, WaterPhase.LIQUID);
    public static final Spec RAZOR = new Spec("water_rings_razor", AbilityVariant.MODIFIER, 12f, 60, WaterPhase.LIQUID);
    public static final Spec SUSPEND_RAIN = new Spec("water_rings_suspend_rain", AbilityVariant.SHIFT, 16f, 200, WaterPhase.ICE);
    public static final int RING_TICKS = 200;

    public WaterRings(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new WaterRings(RINGS), new WaterRings(RAZOR), new WaterRings(SUSPEND_RAIN));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterWardConstruct rings = WaterConstructs.ownedBy(player, WaterWardConstruct.class).stream()
                .filter(w -> w.kind() == WaterWardConstruct.Kind.RINGS).findFirst().orElse(null);
        switch (variant()) {
            case PRIMARY -> {
                if (rings != null) rings.discard();
                spawnRings(player, level, power, 1 + Math.round(2 * ctx.charge()));
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.DRAW, 0.9f);
            }
            case MODIFIER -> {
                if (rings == null) rings = spawnRings(player, level, power, 1);
                rings.sharpen();
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.WHIP, 1f);
            }
            case SHIFT -> {
                WaterConstruct.spawnFor(level, WaterEntities.SUSPENDED_RAIN.get(), player,
                        player.position().add(0, 1, 0), SuspendedRainConstruct.LIFE_TICKS, WaterPhase.ICE, 1f);
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 1f);
            }
        }
    }

    private static WaterWardConstruct spawnRings(ServerPlayer player, ServerLevel level, WaterCast.Power power, int count) {
        WaterWardConstruct w = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(), player,
                player.position().add(0, 1, 0), RING_TICKS, WaterPhase.LIQUID, power.scale());
        w.setup(WaterWardConstruct.Kind.RINGS, 1f, count);
        return w;
    }
}
```

- [ ] **Step 9: Register, run, prove the guards can fail**

`WaterAbilities.build()` append:
```java
        out.addAll(WaterSpout.family());
        out.addAll(WaterRings.family());
```
`WaterEntities` append:
```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterSpoutConstruct>> WATER_SPOUT =
            ENTITIES.register("water_spout", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterSpoutConstruct>of(
                            com.avatarbending.entity.water.WaterSpoutConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f).clientTrackingRange(64).updateInterval(1).build("water_spout"));
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.SuspendedRainConstruct>> SUSPENDED_RAIN =
            ENTITIES.register("suspended_rain", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.SuspendedRainConstruct>of(
                            com.avatarbending.entity.water.SuspendedRainConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(64).updateInterval(2).build("suspended_rain"));
```
`WaterConstructRenderers.register` append:
```java
        event.registerEntityRenderer(WaterEntities.WATER_SPOUT.get(), WaterConstructRenderer::new);
        event.registerEntityRenderer(WaterEntities.SUSPENDED_RAIN.get(), WaterConstructRenderer::new);
```
`en_us.json`: `"entity.avatarbending.water_spout": "Water Spout"`, `"entity.avatarbending.suspended_rain": "Suspended Rain"`,
`"message.avatarbending.water.spout_too_little": "Too little water here to raise a spout."`.

Run UNIT (`*SpoutMathTest*` 3 pass), BUILD, GAMETEST (+7). Break-to-red, restoring after each:
1. `WaterSpout` PRIMARY: pass `1000` instead of `availableWater(player)`. Expected RED:
   `spoutheightiscappedbynearbywater failed! small spout height = SpoutMath(6)` (both lanes hit 12).
2. `SuspendedRainConstruct.waterTick`: delete `p.setDeltaMovement(Vec3.ZERO);`. Expected RED:
   `suspendingrainstopsanarrowinmidair failed! the arrow must hang still`.
3. `WaterSpout.drill`: use `hit.getDirection()` (outward) instead of its opposite. Expected RED:
   `and the one behind it` (the drill would stop after the struck block).
4. `WaterBullet`: skip `ring.spendRing()` (always draw). Expected RED: `one ring spent as the bullet`.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/SpoutMath.java src/main/java/com/avatarbending/entity/water/WaterSpoutConstruct.java src/main/java/com/avatarbending/entity/water/SuspendedRainConstruct.java src/main/java/com/avatarbending/entity/water/WaterWardConstruct.java src/main/java/com/avatarbending/ability/water/WaterBullet.java src/main/java/com/avatarbending/ability/water/WaterSpout.java src/main/java/com/avatarbending/ability/water/WaterRings.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/test/java/com/avatarbending/core/water/SpoutMathTest.java src/main/java/com/avatarbending/gametest/water/SpoutAndRingsGameTests.java
git commit -m "feat(water): Water Spout (water-capped height, drill, maelstrom) and Water Rings (razor, D7 suspending rain)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 14: #13 Phase Change — the mastery verb, counter-phase, and the Spirit Oasis rite finish

- Amendment (Task 1, R-T1-2): Plan C is absent - `SpiritOasisRite.isRiteArmed/completeCounter` go through `WaterPlanHooks.rite`, and `SpiritOasisRite.arm` does not exist. `counterCompletesArmedRite` (the positive rite test) is deferred to Plan C; the "no rite armed -> unlearned counter refused" test stays (default hook = not armed).
- Amendment (Task 1, flag 2): R-D2's unlearned counter is reachable only through direct `tryCast` (GameTests), not from a real client (the client sends only variants of the equipped family and an unlearned family cannot be equipped). Resolve the design before relying on the rite in play.
- Amendment (Task 1, animation): Phase Change = WS-2 -> WS-4 -> WS-5, consistent with the spec; the rising Ward-off beat ends front-weighted; the WS-4 beat carries the Ice Sled rig limit.

Spec Master row 13 and 2.2 part two. **D1's other half:** Novice freezing is slow and brittle; Phase
Change is instant, free-form, mid-flight and applicable to ENEMY constructs. L re-phases every
construct the bender owns at once (liquid → ice → vapor → liquid), with no re-cast. R is Pakku's
counter: seize an incoming enemy water or ice construct in front of you, change its state and send it
back — and when the Spirit Oasis rite is armed for this bender (Plan C), the counter completes it
(`SpiritOasisRite.completeCounter`), which is how Phase Change is learned (P-6; castable unlearned
only then — ruling R-D2, Task 6). Shift is ice tunneling (the ice ahead melts into a swimmable
passage) or, while a shield or rings are up, the water pinwheel.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/water/PhaseChange.java`
- Modify: `WaterAbilities.java` (1 line)
- Test: `src/main/java/com/avatarbending/gametest/water/PhaseChangeGameTests.java`

**Interfaces:**
- Consumes: `WaterConstruct.setPhaseNow/transferTo/isOwnedBy`, `WaterProjectileConstruct.redirect`, `WaterWardConstruct.spin`, `WaterConstructs.ownedBy` (7-13); `ConeMath.inCone` (10); `WaterWorldEdit.melt` (4); E9 `Targeting.lookBlock`; Plan A `PhaseChangeRules.canCounterPhase`, `WaterPhase.next()`; Plan C `SpiritOasisRite.isRiteArmed/completeCounter`
- Produces: `PhaseChange.family()`, `PhaseChange.counter(ServerPlayer, WaterCast.Power) -> @Nullable WaterConstruct`, `COUNTER_RANGE`, `COUNTER_HALF_ANGLE`, `TUNNEL_DEPTH`

- [ ] **Step 1: Write the failing GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #13 Phase Change: instant re-phase, counter-phase theft, ice tunneling, pinwheel, the rite. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class PhaseChangeGameTests {
    private PhaseChangeGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void phaseChangeRephasesOwnedConstructsInstantly(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 4, 7, 5);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "stream_the_water", "phase_change");
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "draw a mass first");
        WaterMassConstruct mass = inTest(h, WaterMassConstruct.class).get(0);
        h.assertTrue(mass.phase() == WaterPhase.LIQUID, "setup: liquid");
        h.assertTrue(cast(caster, state, "phase_change", 0f), "L must be accepted");
        h.assertTrue(mass.phase() == WaterPhase.ICE, "Phase Change re-phases instantly — no set time, no re-cast (D1)");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void counterPhaseStealsAnIncomingEnemyConstruct(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 4, 7, 6);
        ServerPlayer attacker = caster(h, 2, 1, 10, 180f, 0f);
        ServerPlayer master = caster(h, 2, 1, 1, 0f, 0f);
        BenderState a = water(attacker, MasteryTier.NOVICE, "water_bullet");
        BenderState m = water(master, MasteryTier.MASTER, "phase_change");
        h.assertTrue(cast(attacker, a, "water_bullet", 0f), "the attack must be accepted");
        WaterProjectileConstruct incoming = inTest(h, WaterProjectileConstruct.class).get(0);
        h.assertTrue(incoming.isOwnedBy(attacker) && incoming.velocity().z < 0, "setup: flying at the master");
        h.assertTrue(cast(master, m, "phase_change_counter", 0f), "R must be accepted");
        h.assertTrue(incoming.isOwnedBy(master), "the counter must seize the enemy construct");
        h.assertTrue(incoming.phase() == WaterPhase.ICE, "and change its state");
        h.assertTrue(incoming.velocity().z > 0, "and send it back the way the master looks");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceTunnelingMeltsASwimmablePassage(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) for (int z = 4; z <= 6; z++) h.setBlock(x, y, z, Blocks.ICE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "phase_change");
        h.assertTrue(cast(caster, state, "phase_change_tunnel", 0f), "shift must be accepted");
        for (int z = 4; z <= 6; z++) {
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, z)).is(Blocks.WATER)
                    && h.getBlockState(new BlockPos(2, 1, z)).is(Blocks.WATER), "a two-high water passage at z=" + z);
        }
        h.assertTrue(h.getBlockState(new BlockPos(1, 2, 5)).is(Blocks.ICE), "only the passage melts");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void pinwheelSpinsARaisedShield(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "water_shield", "phase_change");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "shield up");
        h.assertTrue(cast(caster, state, "phase_change_tunnel", 0f), "shift while blocking");
        List<WaterWardConstruct> wards = inTest(h, WaterWardConstruct.class);
        h.assertTrue(wards.size() == 1 && wards.get(0).isPinwheel(), "while blocking, shift is the water pinwheel");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void counterIsRefusedUnlearnedWithoutTheRite(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        h.assertFalse(SpiritOasisRite.isRiteArmed(h.getLevel(), caster), "setup: no rite armed");
        h.assertFalse(cast(caster, state, "phase_change_counter", 0f),
                "R-D2 is a rite allowance, not a blanket bypass: unlearned Phase Change is refused");
        h.succeed();
    }

    /** P-6 / spec 2.2: the armed full-moon rite is finished by the counter, which teaches Phase Change. */
    @GameTest(template = TEMPLATE, batch = BATCH_FULL_MOON)
    public static void counterCompletesAnArmedRite(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        SpiritOasisRite.arm(h.getLevel(), caster);   // Task 1 reconciliation: Plan C's real arming call
        h.assertTrue(SpiritOasisRite.isRiteArmed(h.getLevel(), caster), "setup: the rite is armed");
        h.assertTrue(cast(caster, state, "phase_change_counter", 0f),
                "the armed rite lets the counter be performed before it is learned (R-D2)");
        h.assertTrue(state.hasLearned(WaterAbilityIds.id("phase_change")), "completing the rite grants Phase Change");
        h.succeed();
    }
}
```

- [ ] **Step 2: Run to see it fail** — BUILD fails (missing `PhaseChange`).

- [ ] **Step 3: Implement `PhaseChange`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.ConeMath;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * #13 Phase Change (Master — taught only by the full-moon rite). Canon: <i>phase change</i>;
 * <i>water pinwheel</i>; <i>partial ice whip</i>; <i>ice tunneling</i>. The wiki names the ability
 * to swiftly change from one state of water to another as the mark of a master.
 * <ul>
 *   <li>L: instantly re-phase every construct you own — liquid / ice / gas — with no re-cast.</li>
 *   <li>R: counter-phase — seize an incoming enemy water or ice construct (10 blocks, 35 degrees),
 *       change its state and send it back: it is now yours. When the Spirit Oasis rite is armed for
 *       this bender, the counter completes it ({@code SpiritOasisRite.completeCounter}).</li>
 *   <li>shift: ice tunneling — the ice ahead melts into a two-high swimmable passage (6 deep);
 *       while a shield or rings are raised, the water pinwheel instead.</li>
 * </ul>
 * Animation reference (P-2): Pakku's counter in three beats — a rising <b>Ward-off</b> turns the
 * incoming stream aside, the body drops into <b>Squatting Whip</b> as the palm flattens and
 * freezes the water into a sheet, then the lead foot steps onto it and the bender slides through
 * behind the opponent. The mastery animation the roster is built toward.
 */
public final class PhaseChange extends WaterAbility {
    public static final Spec REPHASE = new Spec("phase_change", AbilityVariant.PRIMARY, 8f, 20, WaterPhase.ICE);
    public static final Spec COUNTER = new Spec("phase_change_counter", AbilityVariant.MODIFIER, 10f, 40, WaterPhase.ICE);
    public static final Spec TUNNEL = new Spec("phase_change_tunnel", AbilityVariant.SHIFT, 10f, 40, WaterPhase.LIQUID);
    public static final double COUNTER_RANGE = 10;
    public static final double COUNTER_HALF_ANGLE = 35;
    public static final int TUNNEL_DEPTH = 6;

    public PhaseChange(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new PhaseChange(REPHASE), new PhaseChange(COUNTER), new PhaseChange(TUNNEL));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                for (WaterConstruct c : WaterConstructs.ownedBy(player, WaterConstruct.class)) {
                    c.setPhaseNow(c.phase().next());
                }
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 1f);
            }
            case MODIFIER -> {
                counter(player, power);
                if (SpiritOasisRite.isRiteArmed(level, player)) SpiritOasisRite.completeCounter(level, player);
            }
            case SHIFT -> {
                List<WaterWardConstruct> wards = WaterConstructs.ownedBy(player, WaterWardConstruct.class);
                if (!wards.isEmpty()) {
                    for (WaterWardConstruct w : wards) w.spin();
                    WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.WHIP, 1f);
                } else {
                    tunnel(level, player, power);
                }
            }
        }
    }

    /**
     * Seizes the nearest water construct in front of the bender that someone ELSE owns: it changes
     * owner, (if Phase Change is learned) changes state, and a projectile is sent back along the
     * bender's look. Returns the seized construct, or null.
     */
    @Nullable
    public static WaterConstruct counter(ServerPlayer player, WaterCast.Power power) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        WaterConstruct seized = level.getEntitiesOfClass(WaterConstruct.class,
                        new AABB(eye, eye).inflate(COUNTER_RANGE),
                        c -> c.isAlive() && !c.isOwnedBy(player)
                                && ConeMath.inCone(eye.x, eye.y, eye.z, look.x, look.y, look.z,
                                c.getX(), c.getY(), c.getZ(), COUNTER_RANGE, COUNTER_HALF_ANGLE))
                .stream().min(Comparator.comparingDouble(c -> c.distanceToSqr(eye))).orElse(null);
        if (seized == null) return null;
        seized.transferTo(player);
        if (PhaseChangeRules.canCounterPhase(power.phaseChangeLearned())) {
            seized.setPhaseNow(seized.phase() == WaterPhase.LIQUID ? WaterPhase.ICE : WaterPhase.LIQUID);
        }
        if (seized instanceof WaterProjectileConstruct projectile) projectile.redirect(look);
        WaterSoundCues.play(level, seized.position(), WaterSoundCues.Cue.ICE_FREEZE, 1.2f);
        return seized;
    }

    private static void tunnel(ServerLevel level, ServerPlayer player, WaterCast.Power power) {
        BlockHitResult hit = Targeting.lookBlock(player, 8);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getBlockState(hit.getBlockPos()).is(BlockTags.ICE)) return;
        Direction inward = hit.getDirection().getOpposite();
        BlockEditBudget budget = WaterWorldEdit.budget(TUNNEL_DEPTH * 2);
        for (int d = 0; d < TUNNEL_DEPTH; d++) {
            BlockPos p = hit.getBlockPos().relative(inward, d);
            boolean any = false;
            for (BlockPos q : new BlockPos[]{p, p.below()}) {
                if (level.getBlockState(q).is(BlockTags.ICE)) {
                    any |= WaterWorldEdit.melt(level, player, q, hit.getDirection(), budget, power.freeze());
                }
            }
            if (!any) break;
        }
        WaterSoundCues.play(level, hit.getLocation(), WaterSoundCues.Cue.IMPACT, 1f);
    }
}
```

- [ ] **Step 4: Register, run, prove the guards can fail**

`WaterAbilities.build()` append: `out.addAll(PhaseChange.family());`

Run BUILD, GAMETEST (+6 — the rite test runs in the `water_full_moon` batch). Break-to-red,
restoring after each:
1. `PhaseChange` PRIMARY: replace `setPhaseNow(...)` with `requestPhase(c.phase().next(), 20)`.
   Expected RED: `Phase Change re-phases instantly — no set time, no re-cast (D1)`.
2. `PhaseChange.counter`: remove `seized.transferTo(player);`. Expected RED: `the counter must seize the enemy construct`.
3. `WaterCastGate.permitsUnlearned`: return `false`. Expected RED:
   `countercompletesanarmedrite failed! the armed rite lets the counter be performed before it is learned (R-D2)`.
4. `WaterCastGate.permitsUnlearned`: return `true` unconditionally. Expected RED:
   `counterisrefusedunlearnedwithouttherite failed! R-D2 is a rite allowance, not a blanket bypass`.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/avatarbending/ability/water/PhaseChange.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/gametest/water/PhaseChangeGameTests.java
git commit -m "feat(water): Phase Change - instant re-phase, counter-phase theft, ice tunnel, pinwheel, rite finish

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 15: #14 Healing and #15 Plantbending (+ Huu's vine construct, ruling P-8)

- Amendment (Task 1, R-T1-2): Plan B is absent - the "refill the water skin" assertions are deferred to Plan B; skin access goes through `WaterPlanHooks`.
- Amendment (Task 1, animation): Healing = WA-5 (palms open toward the target, slow circular strokes; partial). Plantbending has no image.

Spec Master rows 14-15. Healing is the one non-weapon: a watery glove that heals the bender (more
when the hands are in water, and it warms a freezing body — "body temperature control"), R heals a
targeted ally — players and NPC allies, never hostiles (**D5**) — and shift cleanses poison, wither
and the brainwashing/confusion debuff. Canon limits are mechanical limits: it heals health and
cleanses those three effects, nothing more, and it never touches a bender's element — **it cannot
restore severed bending** (the mod has no severing at all, spec 2.3; healing reads and writes only
health and effects). Plantbending (**D4**, taught in the swamp) seizes plants around a target to bind
it and makes crops there grow; hold L raises **Huu's vine construct** — per P-8 a short-lived owned
summon on the vanilla iron-golem model with a moss texture; R drains nearby plants, leaving them
withered, into the water skin; shift bends any water-bearing liquid (potion, stew — Kirima's wine)
into a held mass.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/water/Healing.java`
- Create: `src/main/java/com/avatarbending/ability/water/Plantbending.java`
- Create: `src/main/java/com/avatarbending/entity/water/HuuVineGolem.java`
- Create: `src/main/java/com/avatarbending/entity/water/WaterEntityAttributes.java`
- Create: `src/main/java/com/avatarbending/client/water/HuuVineRenderer.java`
- Create: `build_scripts/water/gen_huu_vine_texture.py` → `src/main/resources/assets/avatarbending/textures/entity/water/huu_vine.png`
- Modify: `WaterAbilities.java` (2 lines), `WaterEntities.java` (`HUU_VINE`), `WaterConstructRenderers.java` (1 line), `en_us.json`
- Test: `src/main/java/com/avatarbending/gametest/water/HealingAndPlantGameTests.java`

**Interfaces:**
- Consumes: E9 `Targeting.raycastEntity`, `lookBlock`; `ArmBinding` (6), `WaterSources.fillSkin/emptiedContainer/holdingBendableLiquid` (6), `WaterWorldEdit.wither/grow` (4), `WaterMassConstruct` (7), `WaterVfx.glow` (5); `IronGolem` (vanilla), `IronGolemRenderer` (vanilla client); Plan A `LunarEclipseSchedule`
- Produces: `Healing.family()`, `Healing.heal(LivingEntity, float)`, `Healing.cleanse(LivingEntity)`; `Plantbending.family()`, `Plantbending.isPlant(BlockState)`, `Plantbending.plantsNear(ServerLevel, BlockPos, int)`; `HuuVineGolem` (`bind(ServerPlayer, int)`, `isOwnedBy(Entity)`, `LIFE_TICKS`); `WaterEntities.HUU_VINE`

- [ ] **Step 1: Write the failing GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.WaterSources;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.water.HuuVineGolem;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.item.water.WaterSkinItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #14 Healing and #15 Plantbending. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class HealingAndPlantGameTests {
    private HealingAndPlantGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void healingGloveHealsTheBender(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        caster.setHealth(8f);
        h.assertTrue(cast(caster, state, "healing", 1f), "the watery glove must be accepted");
        h.assertTrue(caster.getHealth() > 8f, "the bender must be healed, health " + caster.getHealth());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void healingHealsAnAllyButNeverAHostile(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer healer = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer other = caster(h, 10, 1, 2, 0f, 0f);
        BenderState s1 = water(healer, MasteryTier.MASTER, "healing");
        BenderState s2 = water(other, MasteryTier.MASTER, "healing");
        Villager ally = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 5));
        Zombie foe = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(10, 1, 5));
        ally.setHealth(10f);
        foe.setHealth(10f);
        h.assertTrue(cast(healer, s1, "healing_ally", 1f), "R on an ally must be accepted");
        h.assertTrue(ally.getHealth() > 10f, "the villager ally must be healed (D5)");
        cast(other, s2, "healing_ally", 1f);
        h.assertTrue(foe.getHealth() == 10f, "a hostile is never healed");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void cleanseRemovesPoisonWitherAndConfusion(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "healing");
        Villager ally = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 5));
        ally.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        ally.addEffect(new MobEffectInstance(MobEffects.WITHER, 400));
        ally.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400));
        ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400));
        h.assertTrue(cast(caster, state, "healing_cleanse", 0f), "shift must be accepted");
        h.assertFalse(ally.hasEffect(MobEffects.POISON), "poison cleansed");
        h.assertFalse(ally.hasEffect(MobEffects.WITHER), "wither cleansed");
        h.assertFalse(ally.hasEffect(MobEffects.CONFUSION), "confusion (brainwashing) cleansed");
        h.assertTrue(ally.hasEffect(MobEffects.MOVEMENT_SPEED), "healing does not repair everything: other effects stay");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void plantbendingDrainWithersPlantsAndRefillsTheSkin(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 8, 1, 9, 2);
        for (int x = 1; x <= 3; x++) for (int z = 3; z <= 4; z++) h.setBlock(x, 1, z, Blocks.GRASS);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        ItemStack skin = new ItemStack(ForgeRegistries.ITEMS.getValue(WaterSources.WATER_SKIN_ID));
        caster.getInventory().setItem(0, skin);
        int before = WaterSkinItem.charges(skin);
        h.assertTrue(cast(caster, state, "plantbending_drain", 0f), "R must be accepted");
        int dead = countBlocks(h, Blocks.DEAD_BUSH, new BlockPos(1, 1, 3), new BlockPos(3, 1, 4));
        h.assertTrue(dead >= 3, "draining must leave real plants withered (" + dead + " dead bushes)");
        h.assertTrue(WaterSkinItem.charges(caster.getInventory().getItem(0)) > before, "and refill the water skin");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void seizeBindsATargetAmongThePlants(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        h.setBlock(1, 1, 6, Blocks.OAK_LEAVES);
        h.setBlock(3, 1, 6, Blocks.OAK_LEAVES);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        h.assertTrue(cast(caster, state, "plantbending", 0f), "L must be accepted");
        h.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && ArmBinding.isBound(zombie),
                "the vines and leaves around the target must bind it");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void huuVineConstructFightsForItsBender(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        h.assertTrue(cast(caster, state, "plantbending", 1f), "hold L must be accepted");
        List<HuuVineGolem> vines = inTest(h, HuuVineGolem.class);
        h.assertTrue(vines.size() == 1 && vines.get(0).isOwnedBy(caster), "Huu's vine construct must rise, owned by the bender");
        h.assertTrue(vines.get(0).isPlayerCreated(), "it is a bender's construct, never hostile to players by default");
        vines.get(0).discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void bendingLiquidsTurnsAPotionIntoHeldWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);   // no water anywhere: the potion is the only source
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "plantbending");
        caster.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.POTION));
        h.assertTrue(cast(caster, state, "plantbending_liquids", 0f), "shift must be accepted with a potion in hand");
        h.assertTrue(caster.getMainHandItem().is(Items.GLASS_BOTTLE), "the potion's water is bent out of the bottle");
        h.assertTrue(inTest(h, WaterMassConstruct.class).size() == 1, "and held as a mass");
        h.succeed();
    }
}
```

- [ ] **Step 2: Run to see it fail** — BUILD fails (missing classes).

- [ ] **Step 3: Implement `Healing`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

import java.util.List;

/**
 * #14 Healing (Master — the healing-hut trial, P-6). Canon: <i>healing</i>; <i>watery glove</i>;
 * <i>body temperature control</i>; <i>spirit water</i> (the vial is Plan B's item).
 * <ul>
 *   <li>L hold: watery glove — self-heal (2 to 8, half again with hands in water), warms a freezing
 *       body; the silvery-blue glow.</li>
 *   <li>R: heal a targeted ally — players and NPC allies (D5); never a hostile.</li>
 *   <li>shift: cleanse — remove poison, wither and the brainwashing/confusion debuff (from the ally
 *       looked at, else yourself).</li>
 * </ul>
 * Canon limits are mechanical limits: it restores health and removes those three effects and
 * nothing else, and it <b>cannot restore severed bending</b> — this class never reads or writes a
 * bender's element (the mod has no severing, spec 2.3). Animation reference (P-2): both hands are
 * submerged, then lifted with the water clinging to the palms; slow circular passes travel along
 * the limb following a chi path; almost no lower-body movement, long even breath. Katara at the
 * creek; Yagoda's class.
 */
public final class Healing extends WaterAbility {
    public static final Spec GLOVE = new Spec("healing", AbilityVariant.PRIMARY, 12f, 40, WaterPhase.LIQUID);
    public static final Spec ALLY = new Spec("healing_ally", AbilityVariant.MODIFIER, 14f, 60, WaterPhase.LIQUID);
    public static final Spec CLEANSE = new Spec("healing_cleanse", AbilityVariant.SHIFT, 10f, 80, WaterPhase.LIQUID);
    public static final double REACH = 8;

    public Healing(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new Healing(GLOVE), new Healing(ALLY), new Healing(CLEANSE));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                float amount = (2f + 6f * ctx.charge()) * (player.isInWater() ? 1.5f : 1f);
                heal(player, amount * (0.75f + 0.25f * power.scale()));
                player.setTicksFrozen(0);
                ctx.vfx().play(WaterVfx.glow(player.position().add(0, 1, 0), 0.8));
            }
            case MODIFIER -> {
                LivingEntity target = Targeting.raycastEntity(player, REACH);
                if (target == null || target instanceof Enemy) return;
                heal(target, (4f + 6f * ctx.charge()) * (0.75f + 0.25f * power.scale()));
                ctx.vfx().play(WaterVfx.glow(target.position().add(0, target.getBbHeight() * 0.5, 0), 0.8));
            }
            case SHIFT -> {
                LivingEntity target = Targeting.raycastEntity(player, REACH);
                LivingEntity who = target != null && !(target instanceof Enemy) ? target : player;
                cleanse(who);
                ctx.vfx().play(WaterVfx.glow(who.position().add(0, who.getBbHeight() * 0.5, 0), 0.6));
            }
        }
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.HEALING, 1f);
    }

    public static void heal(LivingEntity who, float amount) { who.heal(Math.max(0f, amount)); }

    public static void cleanse(LivingEntity who) {
        who.removeEffect(MobEffects.POISON);
        who.removeEffect(MobEffects.WITHER);
        who.removeEffect(MobEffects.CONFUSION);
    }
}
```

- [ ] **Step 4: Implement `HuuVineGolem`, its attributes and renderer**

```java
package com.avatarbending.entity.water;

import com.avatarbending.core.water.LunarEclipseSchedule;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Huu's vine construct (#15 hold L): "a hulking plant body that fights alongside you for a
 * duration". Ruling P-8: a short-lived owned summon on the vanilla iron-golem model and AI with a
 * moss texture. It attacks hostiles (golem AI) and whatever last hurt its bender, never its bender;
 * it withers away after {@link #LIFE_TICKS} or at a lunar eclipse (it is waterbending — the water
 * in the plants), and like every construct it is deleted, never dropped (master 5.4: no loot).
 */
public class HuuVineGolem extends IronGolem {
    public static final int LIFE_TICKS = 600;

    @Nullable private UUID ownerId;
    private int life = LIFE_TICKS;

    public HuuVineGolem(EntityType<? extends IronGolem> type, Level level) {
        super(type, level);
        setPlayerCreated(true);
    }

    public void bind(ServerPlayer owner, int lifeTicks) {
        this.ownerId = owner.getUUID();
        this.life = lifeTicks;
    }

    public boolean isOwnedBy(Entity entity) { return ownerId != null && ownerId.equals(entity.getUUID()); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (--life <= 0 || LunarEclipseSchedule.isEclipse(level().getDayTime())) {
            discard();
            return;
        }
        if (ownerId != null && level().getServer() != null) {
            ServerPlayer owner = level().getServer().getPlayerList().getPlayer(ownerId);
            LivingEntity threat = owner == null ? null : owner.getLastHurtByMob();
            if (threat != null && threat.isAlive() && threat != this) setTarget(threat);
        }
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isOwnedBy(target) && super.canAttack(target);
    }

    @Override
    protected boolean shouldDropLoot() { return false; }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("VineOwner")) ownerId = tag.getUUID("VineOwner");
        life = tag.contains("VineLife") ? tag.getInt("VineLife") : LIFE_TICKS;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("VineOwner", ownerId);
        tag.putInt("VineLife", life);
    }
}
```

```java
package com.avatarbending.entity.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Attribute sets for water's living constructs (only Huu's vine: iron-golem stats). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WaterEntityAttributes {
    private WaterEntityAttributes() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(WaterEntities.HUU_VINE.get(), IronGolem.createAttributes().build());
    }
}
```

```java
package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.IronGolem;

/** P-8: Huu's vine construct is the vanilla iron-golem model wearing a moss-and-vine texture. */
public class HuuVineRenderer extends IronGolemRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/water/huu_vine.png");

    public HuuVineRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public ResourceLocation getTextureLocation(IronGolem entity) { return TEXTURE; }
}
```

`build_scripts/water/gen_huu_vine_texture.py` (system Python + PIL, no lock):
```python
"""Generates Huu's vine construct texture (ruling P-8): a 128x128 moss-and-vine skin laid over the
vanilla iron-golem UV layout. The layout is not copied from vanilla - every pixel is procedural,
so any UV island simply receives moss, bark and vine strands.

    python build_scripts/water/gen_huu_vine_texture.py
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending',
                   'textures', 'entity', 'water', 'huu_vine.png')
SIZE = 128
MOSS = [(62, 94, 38), (78, 112, 44), (96, 128, 52), (54, 80, 34)]
BARK = (86, 64, 40)
VINE = (40, 70, 30)


def main():
    rnd = random.Random(20260918)
    img = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 255))
    px = img.load()
    for y in range(SIZE):
        for x in range(SIZE):
            n = (math.sin(x * 0.37) + math.sin(y * 0.29) + math.sin((x + y) * 0.17)) / 3.0
            base = MOSS[int((n + 1.0) * 1.999) % len(MOSS)]
            if rnd.random() < 0.08:
                base = BARK
            jitter = rnd.randint(-8, 8)
            px[x, y] = tuple(max(0, min(255, c + jitter)) for c in base) + (255,)
    for _ in range(40):                      # hanging vine strands
        x = rnd.randrange(SIZE)
        y = rnd.randrange(SIZE)
        for step in range(rnd.randint(6, 20)):
            if 0 <= y + step < SIZE:
                px[x, y + step] = VINE + (255,)
            x = max(0, min(SIZE - 1, x + rnd.choice((-1, 0, 0, 1))))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img.save(OUT)
    print('wrote', OUT)


if __name__ == '__main__':
    main()
```
Run: `python build_scripts/water/gen_huu_vine_texture.py` → `wrote ...huu_vine.png` (128x128).

- [ ] **Step 5: Implement `Plantbending`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.HuuVineGolem;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * #15 Plantbending (Master; D4 — any waterbender who trains with the swamp village; sold by the
 * banyan elder, D11). Canon: <i>plantbending</i>; <i>water extraction from plants</i>;
 * <i>solutions</i>.
 * <ul>
 *   <li>L: seize vines, leaves, kelp and roots near the target and bind it (slowed, arms bound);
 *       the crops there grow as the water moves through them (master 5.4: "grows ... real plants").</li>
 *   <li>hold L: Huu's vine construct — a hulking plant body that fights alongside you (P-8).</li>
 *   <li>R: drain nearby plants to refill your water, leaving them withered (dead bushes, crops back
 *       to seedlings, leaves and vines gone) — into the water skin, or the hand if you carry none.</li>
 *   <li>shift: bend any water-bearing liquid held in the main hand (potion, stew — Kirima's wine)
 *       into a held mass; the bottle or bowl is left empty.</li>
 * </ul>
 * Animation reference (P-2): Foggy Swamp style, deliberately not Tai Chi — rigid straight back,
 * stiff propeller-like arm rotations, pronounced audible foot placement; step-and-shield with both
 * forearms, then step forward into a single punch. Huu, Tho and Due on the Day of Black Sun.
 */
public final class Plantbending extends WaterAbility {
    public static final Spec SEIZE = new Spec("plantbending", AbilityVariant.PRIMARY, 12f, 40, WaterPhase.LIQUID);
    public static final Spec DRAIN = new Spec("plantbending_drain", AbilityVariant.MODIFIER, 6f, 60, WaterPhase.LIQUID);
    public static final Spec LIQUIDS = new Spec("plantbending_liquids", AbilityVariant.SHIFT, 4f, 20, WaterPhase.LIQUID);
    public static final int SEIZE_RADIUS = 4;
    public static final int DRAIN_RADIUS = 5;
    public static final int DRAIN_CAP = 12;

    public Plantbending(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new Plantbending(SEIZE), new Plantbending(DRAIN), new Plantbending(LIQUIDS));
    }

    public static boolean isPlant(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(Blocks.VINE) || s.is(Blocks.GRASS) || s.is(Blocks.FERN)
                || s.is(Blocks.TALL_GRASS) || s.is(BlockTags.SMALL_FLOWERS) || s.is(BlockTags.SAPLINGS)
                || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT) || s.is(Blocks.HANGING_ROOTS)
                || s.is(Blocks.MANGROVE_ROOTS) || s.getBlock() instanceof CropBlock;
    }

    public static List<BlockPos> plantsNear(ServerLevel level, BlockPos centre, int radius) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
            if (isPlant(level.getBlockState(p))) out.add(p.immutable());
        }
        return out;
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        switch (variant()) {
            case PRIMARY -> {
                if (held(ctx)) vine(level, player, ctx.charge());
                else seize(level, player, power, ctx.charge());
            }
            case MODIFIER -> drain(level, player);
            case SHIFT -> liquids(level, player);
        }
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.PLANT, 1f);
    }

    private static void seize(ServerLevel level, ServerPlayer player, WaterCast.Power power, float charge) {
        LivingEntity target = Targeting.raycastEntity(player, 16);
        if (target == null) return;
        List<BlockPos> plants = plantsNear(level, target.blockPosition(), SEIZE_RADIUS);
        if (plants.isEmpty()) return;
        int bindTicks = 40 + Math.round(60 * charge);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, bindTicks, 4));
        ArmBinding.bind(target, bindTicks);
        target.hurt(WaterDamage.source(player), power.damage(2f));
        BlockEditBudget budget = WaterWorldEdit.budget(3);
        for (BlockPos p : plants) {
            if (budget.exhausted()) break;
            WaterWorldEdit.grow(level, player, p, budget);
        }
    }

    private static void vine(ServerLevel level, ServerPlayer player, float charge) {
        Vec3 at = Targeting.lookBlock(player, 6).getLocation();
        HuuVineGolem vine = WaterEntities.HUU_VINE.get().create(level);
        if (vine == null) return;
        vine.moveTo(at.x, at.y, at.z, player.getYRot(), 0f);
        vine.bind(player, Math.round(HuuVineGolem.LIFE_TICKS * (0.5f + 0.5f * charge)));
        level.addFreshEntity(vine);
    }

    private static void drain(ServerLevel level, ServerPlayer player) {
        BlockEditBudget budget = WaterWorldEdit.budget(DRAIN_CAP);
        int drained = 0;
        for (BlockPos p : plantsNear(level, player.blockPosition(), DRAIN_RADIUS)) {
            if (budget.exhausted()) break;
            if (WaterWorldEdit.wither(level, player, p, budget)) drained++;
        }
        if (drained == 0) return;
        int water = Math.max(1, drained / 3);
        if (WaterSources.fillSkin(player, water) == 0) {
            WaterMassConstruct mass = WaterConstructs.heldMass(player);
            if (mass == null) {
                mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player,
                        player.getEyePosition().add(player.getLookAngle().scale(1.6)),
                        WaterMassConstruct.LIFE_TICKS, WaterPhase.LIQUID, 1f);
                mass.setVolume(water);
            } else {
                mass.setVolume(mass.volume() + water);
            }
        }
    }

    private static void liquids(ServerLevel level, ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        ItemStack empty = WaterSources.emptiedContainer(held);
        if (empty.isEmpty()) return;
        player.setItemInHand(InteractionHand.MAIN_HAND, empty);
        WaterMassConstruct mass = WaterConstructs.heldMass(player);
        if (mass == null) {
            mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player,
                    player.getEyePosition().add(player.getLookAngle().scale(1.6)),
                    WaterMassConstruct.LIFE_TICKS, WaterPhase.LIQUID, 0.6f);
            mass.setVolume(1);
        } else {
            mass.setVolume(mass.volume() + 1);
        }
    }
}
```

- [ ] **Step 6: Register, run, prove the guards can fail**

`WaterAbilities.build()` append:
```java
        out.addAll(Healing.family());
        out.addAll(Plantbending.family());
```
`WaterEntities` append:
```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.HuuVineGolem>> HUU_VINE =
            ENTITIES.register("huu_vine", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.HuuVineGolem>of(
                            com.avatarbending.entity.water.HuuVineGolem::new, MobCategory.MISC)
                    .sized(1.4f, 2.7f).clientTrackingRange(10).build("huu_vine"));
```
`WaterConstructRenderers.register` append: `event.registerEntityRenderer(WaterEntities.HUU_VINE.get(), HuuVineRenderer::new);`
`en_us.json`: `"entity.avatarbending.huu_vine": "Huu's Vine Construct"`.

Run the texture script, then BUILD, GAMETEST (+7). Break-to-red, restoring after each:
1. `Healing` MODIFIER: delete the `target instanceof Enemy` check. Expected RED: `a hostile is never healed`.
2. `Healing.cleanse`: also `who.removeAllEffects()`. Expected RED:
   `healing does not repair everything: other effects stay`.
3. `Plantbending.drain`: skip the `wither` call. Expected RED: `draining must leave real plants withered (0 dead bushes)`.
4. `Plantbending.liquids`: don't replace the held item. Expected RED: `the potion's water is bent out of the bottle`.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/ability/water/Healing.java src/main/java/com/avatarbending/ability/water/Plantbending.java src/main/java/com/avatarbending/entity/water/HuuVineGolem.java src/main/java/com/avatarbending/entity/water/WaterEntityAttributes.java src/main/java/com/avatarbending/client/water/HuuVineRenderer.java build_scripts/water/gen_huu_vine_texture.py src/main/resources/assets/avatarbending/textures/entity/water/huu_vine.png src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/water/HealingAndPlantGameTests.java
git commit -m "feat(water): Healing (glove, ally D5, cleanse) and Plantbending (seize, Huu's vine P-8, drain, liquids)

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 16: #16 Bloodbending — full moon only, server flag, master resistance

- Amendment (Task 1): production code reads `WaterConfig.bloodbendingEnabled()`; the GameTest that toggles the flag keeps `BLOODBENDING_ENABLED.get()/set(...)` (the server config is loaded in GameTests). `BloodHoldConstruct` uses `clientTrackingRange(4)` and the Task 7 hit amendments.
- Amendment (Task 1, animation): Bloodbending has no image; comment the spec's "rigid and abrupt" description, do not invent.

Spec Master row 16 and section 2.3 (D3, ruling P-7). Learned only from Hama's scroll (Plan C); this
task is the technique itself. The hard gates are in `WaterCastRules` (Task 2): the server flag
`WaterConfig.BLOODBENDING_ENABLED` (off → refused everywhere) and **full moon only**. L seizes one
target — it is lifted, held and dragged where the bender looks, its arms bound; R is the marionette —
the victim is walked where the bender looks and, if it is a mob, made to strike whoever stands next
to it (Hama made Aang and Sokka fight). **Resistance:** a player who is a MASTER-tier waterbender
gets a struggle-free window — the hold breaks after half a second (`BloodbendingRules`). Bending
severing and psychic bloodbending are not included (spec 2.3). No shift variant exists — 1D's
registry falls a sneak-chord cast back to the root (R-INPUT).

**Files:**
- Create: `src/main/java/com/avatarbending/core/water/BloodbendingRules.java`
- Create: `src/main/java/com/avatarbending/entity/water/BloodHoldConstruct.java`
- Create: `src/main/java/com/avatarbending/ability/water/Bloodbending.java`
- Modify: `WaterAbilities.java` (1 line), `WaterEntities.java` (`BLOOD_HOLD`), `WaterConstructRenderers.java` (1 line), `en_us.json`
- Test: `src/test/java/com/avatarbending/core/water/BloodbendingRulesTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/BloodbendingGameTests.java`

**Interfaces:**
- Consumes: E9 `raycastEntity`; `ArmBinding` (6); `WaterConstruct` (7); `BenderData` (1A); Plan A `WaterConfig.BLOODBENDING_ENABLED`
- Produces: `BloodbendingRules.resists(boolean isPlayer, boolean isWaterBender, boolean isMaster)`, `holdTicks(float charge, boolean resists)`, `RESIST_WINDOW_TICKS`, `BASE_HOLD_TICKS`, `CHARGED_EXTRA_TICKS`; `BloodHoldConstruct` (`Kind { HOLD, MARIONETTE }`, `setup(Kind, LivingEntity)`, `kind()`, `strikeCount()`); `Bloodbending.family()`, `Bloodbending.holdTicksFor(LivingEntity, float)`; `WaterEntities.BLOOD_HOLD`

- [ ] **Step 1: Write the failing tests**

```java
package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Spec 2.3 "Resistance": master-tier water players get a struggle-free window. */
class BloodbendingRulesTest {
    @Test
    void onlyMasterWaterbendingPlayersResist() {
        assertTrue(BloodbendingRules.resists(true, true, true));
        assertFalse(BloodbendingRules.resists(true, true, false), "an Adept waterbender does not");
        assertFalse(BloodbendingRules.resists(true, false, true), "a master of another element does not");
        assertFalse(BloodbendingRules.resists(false, true, true), "mobs never do");
    }

    @Test
    void resistanceCapsTheHoldToTheWindow() {
        assertEquals(BloodbendingRules.BASE_HOLD_TICKS, BloodbendingRules.holdTicks(0f, false));
        assertEquals(BloodbendingRules.BASE_HOLD_TICKS + BloodbendingRules.CHARGED_EXTRA_TICKS,
                BloodbendingRules.holdTicks(1f, false));
        assertEquals(BloodbendingRules.RESIST_WINDOW_TICKS, BloodbendingRules.holdTicks(1f, true));
    }
}
```

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.Bloodbending;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.BloodbendingRules;
import com.avatarbending.entity.water.BloodHoldConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** #16 Bloodbending under its three gates: full moon, the server flag, master resistance. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BloodbendingGameTests {
    private BloodbendingGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH_FULL_MOON)
    public static void bloodbendingSeizesATargetUnderTheFullMoon(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        h.assertTrue(cast(caster, state, "bloodbending", 1f), "at a full moon the hold must be accepted");
        h.assertTrue(inTest(h, BloodHoldConstruct.class).size() == 1, "a hold is established");
        h.succeedWhen(() -> {
            h.assertTrue(ArmBinding.isBound(zombie), "the victim's arms are bound (puppet)");
            h.assertTrue(zombie.getDeltaMovement().y > 0, "and it is lifted");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_FULL_MOON, timeoutTicks = 200)
    public static void marionetteForcesThePuppetToStrike(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
        Zombie victim = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 6));
        float before = victim.getHealth();
        h.assertTrue(cast(caster, state, "bloodbending_marionette", 0f), "R must be accepted");
        h.succeedWhen(() -> h.assertTrue(victim.getHealth() < before, "the puppet must be forced to strike its neighbour"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH_FULL_MOON)
    public static void masterWaterbendersResistTheHold(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer master = caster(h, 2, 1, 6, 0f, 0f);
        ServerPlayer adept = caster(h, 6, 1, 6, 0f, 0f);
        BenderData.of(master).resolve().orElseThrow().state().forceElement(Element.WATER);
        BenderData.of(master).resolve().orElseThrow().state().setTier(MasteryTier.MASTER);
        BenderData.of(adept).resolve().orElseThrow().state().forceElement(Element.WATER);
        BenderData.of(adept).resolve().orElseThrow().state().setTier(MasteryTier.ADEPT);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(10, 1, 6));
        h.assertTrue(Bloodbending.holdTicksFor(master, 1f) == BloodbendingRules.RESIST_WINDOW_TICKS,
                "a master waterbender breaks free after the window");
        h.assertTrue(Bloodbending.holdTicksFor(adept, 1f) > BloodbendingRules.RESIST_WINDOW_TICKS, "an adept does not");
        h.assertTrue(Bloodbending.holdTicksFor(zombie, 1f) > BloodbendingRules.RESIST_WINDOW_TICKS, "a mob does not");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void bloodbendingIsRefusedOutsideTheFullMoon(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        h.assertFalse(cast(caster, state, "bloodbending", 1f), "no full moon, no bloodbending (spec 2.3)");
        h.assertFalse(cast(caster, state, "bloodbending_marionette", 1f), "for either variant");
        h.assertTrue(inTest(h, BloodHoldConstruct.class).isEmpty(), "nothing was seized");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_BLOOD_OFF)
    public static void bloodbendingIsRefusedWhenTheServerDisablesIt(GameTestHelper h) {
        fullMoonNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, "bloodbending");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        boolean was = WaterConfig.BLOODBENDING_ENABLED.get();
        boolean accepted;
        try {
            WaterConfig.BLOODBENDING_ENABLED.set(false);
            accepted = cast(caster, state, "bloodbending", 1f);
        } finally {
            WaterConfig.BLOODBENDING_ENABLED.set(was);
        }
        h.assertFalse(accepted, "bloodbending.enabled=false must refuse it even at a full moon (P-7)");
        h.succeed();
    }
}
```

- [ ] **Step 2: Run to see them fail** — UNIT `*BloodbendingRulesTest*` fails; BUILD fails.

- [ ] **Step 3: Implement `BloodbendingRules` (pure)**

```java
package com.avatarbending.core.water;

/**
 * Bloodbending's numbers (spec 2.3). "A waterbender of similar or greater skill can break the
 * hold": only MASTER-tier waterbending players resist, and for them the hold lasts only the
 * struggle-free window. Pure.
 */
public final class BloodbendingRules {
    public static final int BASE_HOLD_TICKS = 60;
    public static final int CHARGED_EXTRA_TICKS = 60;
    public static final int RESIST_WINDOW_TICKS = 10;

    private BloodbendingRules() {}

    public static boolean resists(boolean targetIsPlayer, boolean targetIsWaterBender, boolean targetIsMaster) {
        return targetIsPlayer && targetIsWaterBender && targetIsMaster;
    }

    public static int holdTicks(float charge, boolean resists) {
        float c = Math.max(0f, Math.min(1f, charge));
        int ticks = BASE_HOLD_TICKS + Math.round(CHARGED_EXTRA_TICKS * c);
        return resists ? Math.min(ticks, RESIST_WINDOW_TICKS) : ticks;
    }
}
```

- [ ] **Step 4: Implement `BloodHoldConstruct`**

```java
package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterVfx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.UUID;

/**
 * The bloodbender's grip on one body (#16). HOLD lifts, holds and drags the victim to a point in
 * front of the bender; MARIONETTE walks it along the bender's gaze and, every second, makes a mob
 * puppet strike the nearest other body. Either way the victim's arms are bound every tick
 * ({@link ArmBinding}) and fall damage is cleared. Rigid and abrupt, never flowing (spec).
 */
public class BloodHoldConstruct extends WaterConstruct {
    public enum Kind { HOLD, MARIONETTE }

    private Kind kind = Kind.HOLD;
    @Nullable private UUID targetId;
    @Nullable private LivingEntity targetRef;
    private int strikes;

    public BloodHoldConstruct(EntityType<? extends BloodHoldConstruct> type, Level level) {
        super(type, level);
    }

    public void setup(Kind kind, LivingEntity target) {
        this.kind = kind;
        this.targetRef = target;
        this.targetId = target.getUUID();
    }

    public Kind kind() { return kind; }

    public int strikeCount() { return strikes; }

    @Override public boolean rendersAsBlock() { return false; }

    @Nullable
    private LivingEntity target(ServerLevel level) {
        if (targetRef != null && targetRef.isAlive()) return targetRef;
        if (targetId == null) return null;
        Entity e = level.getEntity(targetId);
        return e instanceof LivingEntity living && living.isAlive() ? (targetRef = living) : null;
    }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        LivingEntity target = target(level);
        if (owner == null || target == null || target.distanceToSqr(owner) > 24 * 24) {
            discard();
            return;
        }
        setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ());
        ArmBinding.bind(target, 5);
        target.resetFallDistance();
        if (kind == Kind.HOLD) {
            Vec3 anchor = owner.getEyePosition().add(owner.getLookAngle().scale(4)).add(0, 0.6, 0);
            Vec3 pull = anchor.subtract(target.position()).scale(0.35);
            if (pull.length() > 0.8) pull = pull.normalize().scale(0.8);
            target.setDeltaMovement(pull.x, Math.max(pull.y, 0.04), pull.z);
        } else {
            Vec3 look = owner.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            if (flat.lengthSqr() > 1e-6) flat = flat.normalize().scale(0.2);
            target.setDeltaMovement(flat.x, target.getDeltaMovement().y, flat.z);
            if (tickCount % 20 == 0 && target instanceof Mob puppet) {
                LivingEntity victim = level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3),
                                e -> e.isAlive() && e != target && e != owner && !isOwnedBy(e))
                        .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(target))).orElse(null);
                if (victim != null) {
                    puppet.swing(InteractionHand.MAIN_HAND);
                    puppet.doHurtTarget(victim);
                    strikes++;
                }
            }
        }
        target.hurtMarked = true;
        if (tickCount % 20 == 0) WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.BLOODBENDING, 0.8f);
    }

    @Override
    protected VfxSpec vfxSpec() { return WaterVfx.blood(position()); }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = tag.getInt("Kind") == 1 ? Kind.MARIONETTE : Kind.HOLD;
        if (tag.hasUUID("Target")) targetId = tag.getUUID("Target");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        if (targetId != null) tag.putUUID("Target", targetId);
    }
}
```

- [ ] **Step 5: Implement `Bloodbending`**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.BloodbendingRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.BloodHoldConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * #16 Bloodbending (Master; D3 — learnable only from Hama's scroll, spec 2.3, P-7). Canon:
 * <i>bloodbending</i>; <i>body fluid manipulation</i>. "Deemed to be a dark art", invented by
 * Hama in a Fire Nation prison, outlawed after the war. <b>Full moon only</b> and switched off
 * entirely by {@code WaterConfig.BLOODBENDING_ENABLED} — both enforced in {@code WaterCastRules}.
 * <ul>
 *   <li>L: seize one target — lift, hold, drag (3 to 6 seconds by the hold).</li>
 *   <li>R: marionette pull, forcing movement — and a mob puppet strikes its neighbours.</li>
 *   <li>No shift variant (the sneak chord falls back to L, 1D R-INPUT).</li>
 * </ul>
 * A MASTER-tier waterbending player resists: the grip breaks after
 * {@link BloodbendingRules#RESIST_WINDOW_TICKS}. Not included: bending severing, psychic
 * bloodbending (Yakone-line abilities). Animation reference (P-2): rigid and abrupt, a
 * puppeteer's claws — fingers tensed and twitching, elbows jerking upward in short arcs, the body
 * leaning back against the weight. Hama in the woods; Tarrlok in City Hall.
 */
public final class Bloodbending extends WaterAbility {
    public static final Spec SEIZE = new Spec("bloodbending", AbilityVariant.PRIMARY, 25f, 200, WaterPhase.LIQUID);
    public static final Spec MARIONETTE = new Spec("bloodbending_marionette", AbilityVariant.MODIFIER, 30f, 240, WaterPhase.LIQUID);
    public static final double REACH = 12;

    public Bloodbending(Spec spec) { super(spec); }

    public static List<WaterAbility> family() {
        return List.of(new Bloodbending(SEIZE), new Bloodbending(MARIONETTE));
    }

    /** How long this bender can hold {@code target} at this charge (spec 2.3 resistance). */
    public static int holdTicksFor(LivingEntity target, float charge) {
        boolean resists = false;
        if (target instanceof Player player) {
            resists = BenderData.of(player).resolve().map(d -> BloodbendingRules.resists(true,
                    d.state().getElement() == Element.WATER, d.state().getTier() == MasteryTier.MASTER)).orElse(false);
        }
        return BloodbendingRules.holdTicks(charge, resists);
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = Targeting.raycastEntity(player, REACH);
        if (target == null) return;
        int ticks = holdTicksFor(target, ctx.charge());
        BloodHoldConstruct hold = WaterConstruct.spawnFor(level, WaterEntities.BLOOD_HOLD.get(), player,
                target.position(), ticks, WaterPhase.LIQUID, 0.5f);
        hold.setup(variant() == AbilityVariant.MODIFIER ? BloodHoldConstruct.Kind.MARIONETTE : BloodHoldConstruct.Kind.HOLD, target);
        ArmBinding.bind(target, ticks);
        WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.BLOODBENDING, 1f);
        ctx.vfx().play(WaterVfx.blood(target.position().add(0, target.getBbHeight() * 0.5, 0)));
    }
}
```

- [ ] **Step 6: Register, run, prove the guards can fail**

`WaterAbilities.build()` append: `out.addAll(Bloodbending.family());`
`WaterEntities` append:
```java
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.BloodHoldConstruct>> BLOOD_HOLD =
            ENTITIES.register("blood_hold", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.BloodHoldConstruct>of(
                            com.avatarbending.entity.water.BloodHoldConstruct::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(64).updateInterval(1).build("blood_hold"));
```
`WaterConstructRenderers.register` append: `event.registerEntityRenderer(WaterEntities.BLOOD_HOLD.get(), WaterConstructRenderer::new);`
`en_us.json`: `"entity.avatarbending.blood_hold": "Bloodbending"`.

Run UNIT (`*BloodbendingRulesTest*` 2 pass), BUILD, GAMETEST (+5, across batches `water`,
`water_full_moon`, `water_bloodbending_off`). Break-to-red, restoring after each:
1. `WaterCastRules`: delete the `fullMoonNight` check. Expected RED:
   `bloodbendingisrefusedoutsidethefullmoon failed! no full moon, no bloodbending (spec 2.3)`.
2. `WaterCastRules`: delete the `bloodbendingEnabled` check. Expected RED:
   `bloodbendingisrefusedwhentheserverdisablesit failed! bloodbending.enabled=false must refuse it even at a full moon (P-7)`.
3. `BloodbendingRules.resists`: return `false`. Expected RED: `BloodbendingRulesTest` and
   `masterwaterbendersresistthehold failed! a master waterbender breaks free after the window`.
4. `BloodHoldConstruct` MARIONETTE: skip `doHurtTarget`. Expected RED (timeout): `the puppet must be forced to strike its neighbour`.
Confirm afterwards that the config value is back to `true` (the `finally` restores it; a later
batch reading `false` would be a harness bug).

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/water/BloodbendingRules.java src/main/java/com/avatarbending/entity/water/BloodHoldConstruct.java src/main/java/com/avatarbending/ability/water/Bloodbending.java src/main/java/com/avatarbending/ability/water/WaterAbilities.java src/main/java/com/avatarbending/registry/WaterEntities.java src/main/java/com/avatarbending/client/water/WaterConstructRenderers.java src/main/resources/assets/avatarbending/lang/en_us.json src/test/java/com/avatarbending/core/water/BloodbendingRulesTest.java src/main/java/com/avatarbending/gametest/water/BloodbendingGameTests.java
git commit -m "feat(water): Bloodbending - full moon only, server flag, master resistance, marionette

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 17: Roster, the eclipse sweep, koi stripping, and the lang file

- Amendment (Task 1): roster tests use the real `AbilityRegistry.familyRoots(Element)` / `resolve(String, AbilityVariant)` (identical to the plan). Lang appends go after the last key (currently fire's `entity.avatarbending.fire_projectile` unless later tasks appended). Eclipse sweep: use the configured period (`WaterConfig.eclipsePeriod()`).

The safety net for the whole plan: every one of the 16 families and all 47 ids is registered with
the contract's tier, element, family and variant; the MODIFIER/SHIFT chords resolve to the right ids
(bloodbending's missing shift falls back to its root — 1D R-INPUT); **every variant of every family is
refused during a lunar eclipse** and for a koi-stripped bender, with no chi or cooldown spent, while
the same roots are castable on an ordinary day (the positive control that makes the refusal
meaningful); and every id has its canon name in `en_us.json`.

**Files:**
- Test: `src/test/java/com/avatarbending/ability/water/WaterRosterTest.java`
- Test: `src/test/java/com/avatarbending/ability/water/WaterLangTest.java`
- Test: `src/main/java/com/avatarbending/gametest/water/WaterRosterGameTests.java`
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (47 ability names)

**Interfaces:**
- Consumes: `Abilities.REGISTRY`, `Abilities.bootstrap()` (1A), E3-E5 (`AbilityVariant`, `family()`, `variant()`, `AbilityRegistry.resolve`, `familyRoots`), `WaterAbilities.all()`, `WaterAbilityIds`, `WaterProfiles`, `WaterProfile.setEclipseStrippedUntilDay`, `ChiPool.setAbsolute/getMax`
- Produces: nothing new (tests + lang)

- [ ] **Step 1: Write the roster and lang unit tests**

```java
package com.avatarbending.ability.water;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.WaterAbilityIds;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** All 16 families / 47 ids registered exactly as the architecture contract's table says. */
class WaterRosterTest {
    @Test
    void everyFamilyAndVariantIsRegisteredWithTheContractTier() {
        Abilities.bootstrap();
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            String root = WaterAbilityIds.id(f.root());
            check(root, root, AbilityVariant.PRIMARY, f);
            check(WaterAbilityIds.id(f.modifier()), root, AbilityVariant.MODIFIER, f);
            if (f.shift() != null) check(WaterAbilityIds.id(f.shift()), root, AbilityVariant.SHIFT, f);
        }
        long water = Abilities.REGISTRY.all().stream().filter(a -> a.element() == Element.WATER).count();
        assertEquals(47, water, "exactly 47 waterbending ids");
        assertEquals(16, Abilities.REGISTRY.familyRoots(Element.WATER).size(), "16 family roots on the wheel");
    }

    private static void check(String id, String root, AbilityVariant variant, WaterAbilityIds.Family f) {
        Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError("missing " + id));
        assertEquals(Element.WATER, a.element(), id);
        assertEquals(f.tier(), a.requiredTier(), id);
        assertEquals(root, a.family(), id);
        assertEquals(variant, a.variant(), id);
        assertTrue(a.chiCost() > 0 && a.cooldownTicks() > 0, id + " costs chi and has a cooldown");
    }

    @Test
    void chordsResolveToTheRightVariantAndBloodbendingShiftFallsBack() {
        Abilities.bootstrap();
        assertEquals("avatarbending:water_whip_ice",
                Abilities.REGISTRY.resolve("avatarbending:water_whip", AbilityVariant.MODIFIER));
        assertEquals("avatarbending:water_whip_kick",
                Abilities.REGISTRY.resolve("avatarbending:water_whip", AbilityVariant.SHIFT));
        assertEquals("avatarbending:bloodbending",
                Abilities.REGISTRY.resolve("avatarbending:bloodbending", AbilityVariant.SHIFT));
    }
}
```

```java
package com.avatarbending.ability.water;

import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterCastRules;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Every water id, deny message and entity has an English name (canon names, rule 5). */
class WaterLangTest {
    private static final Path LANG = Path.of("src/main/resources/assets/avatarbending/lang/en_us.json");

    @Test
    void everyWaterKeyIsNamed() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
        for (String name : WaterAbilityIds.allNames()) present(lang, "ability.avatarbending." + name);
        for (String key : List.of(WaterCastRules.DENY_ECLIPSE, WaterCastRules.DENY_ARMS_BOUND,
                WaterCastRules.DENY_NO_SOURCE, WaterCastRules.DENY_BLOODBENDING_DISABLED,
                WaterCastRules.DENY_NOT_FULL_MOON, WaterCastRules.DENY_NEEDS_RAIN,
                WaterCastRules.DENY_NEEDS_SNOW, WaterCastRules.DENY_NO_LIQUID)) present(lang, key);
        for (String entity : List.of("water_mass", "water_projectile", "water_ward", "vapor_cloud", "water_cloak",
                "ice_sled", "water_spout", "suspended_rain", "huu_vine", "blood_hold")) {
            present(lang, "entity.avatarbending." + entity);
        }
        present(lang, "death.attack.avatarbending.water_bending");
        assertTrue(lang.get("ability.avatarbending.water_whip_kick").getAsString().contains("post-war"),
                "D6: the water kick is labelled as a later-era (pro-bending) technique");
    }

    private static void present(JsonObject lang, String key) {
        assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "missing lang key " + key);
    }
}
```

- [ ] **Step 2: Run them to see the lang test fail**

Run: UNIT with `test --tests '*WaterRosterTest*' --tests '*WaterLangTest*'`.
Expected: `WaterRosterTest` PASSES already (Tasks 8-16 registered everything — if it fails, a family
line is missing from `WaterAbilities.build()`: fix there); `WaterLangTest` FAILS with
`missing lang key ability.avatarbending.stream_the_water`.

- [ ] **Step 3: Append the 47 ability names to `en_us.json`**

```json
  "ability.avatarbending.stream_the_water": "Stream the Water",
  "ability.avatarbending.stream_the_water_freeze": "Stream the Water: Freeze",
  "ability.avatarbending.stream_the_water_return": "Stream the Water: Return to Source",
  "ability.avatarbending.water_bullet": "Water Bullet",
  "ability.avatarbending.water_bullet_frozen": "Water Bullet: Ice Slug",
  "ability.avatarbending.water_bullet_snowball": "Water Bullet: Snowball",
  "ability.avatarbending.water_whip": "Water Whip",
  "ability.avatarbending.water_whip_ice": "Water Whip: Partial Ice Whip",
  "ability.avatarbending.water_whip_kick": "Water Whip: Water Kick (pro-bending, post-war)",
  "ability.avatarbending.water_shield": "Water Shield",
  "ability.avatarbending.water_shield_ice_wall": "Water Shield: Ice Wall",
  "ability.avatarbending.water_shield_sphere": "Water Shield: Water Sphere",
  "ability.avatarbending.ice_claws": "Ice Claws",
  "ability.avatarbending.ice_claws_darts": "Ice Claws: Ice Darts",
  "ability.avatarbending.ice_claws_gauntlet": "Ice Claws: Ice Gauntlet",
  "ability.avatarbending.water_cloak": "Water Cloak",
  "ability.avatarbending.water_cloak_octopus": "Water Cloak: Octopus Form",
  "ability.avatarbending.water_cloak_ice_spears": "Water Cloak: Ice Spears",
  "ability.avatarbending.ice_spear": "Ice Spear",
  "ability.avatarbending.ice_spear_discs": "Ice Spear: Ice Discs",
  "ability.avatarbending.ice_spear_anchor": "Ice Spear: Anchor",
  "ability.avatarbending.ice_prison": "Ice Prison",
  "ability.avatarbending.ice_prison_encase": "Ice Prison: Full Encasement",
  "ability.avatarbending.ice_prison_line": "Ice Prison: Ice Line",
  "ability.avatarbending.ice_sled": "Ice Sled",
  "ability.avatarbending.ice_sled_ramp": "Ice Sled: Ice Ramp",
  "ability.avatarbending.ice_sled_mist_step": "Ice Sled: Mist-Stepping",
  "ability.avatarbending.ice_breath": "Ice Breath",
  "ability.avatarbending.ice_breath_steam": "Ice Breath: Steam Screen",
  "ability.avatarbending.ice_breath_condense": "Ice Breath: Condensation",
  "ability.avatarbending.water_spout": "Water Spout",
  "ability.avatarbending.water_spout_drill": "Water Spout: Water Drill",
  "ability.avatarbending.water_spout_maelstrom": "Water Spout: Maelstrom",
  "ability.avatarbending.water_rings": "Water Rings",
  "ability.avatarbending.water_rings_razor": "Water Rings: Razor Rings",
  "ability.avatarbending.water_rings_suspend_rain": "Water Rings: Suspending Rain",
  "ability.avatarbending.phase_change": "Phase Change",
  "ability.avatarbending.phase_change_counter": "Phase Change: Counter-Phase",
  "ability.avatarbending.phase_change_tunnel": "Phase Change: Ice Tunneling",
  "ability.avatarbending.healing": "Healing",
  "ability.avatarbending.healing_ally": "Healing: Heal Ally",
  "ability.avatarbending.healing_cleanse": "Healing: Cleanse",
  "ability.avatarbending.plantbending": "Plantbending",
  "ability.avatarbending.plantbending_drain": "Plantbending: Drain",
  "ability.avatarbending.plantbending_liquids": "Plantbending: Bend Liquids",
  "ability.avatarbending.bloodbending": "Bloodbending",
  "ability.avatarbending.bloodbending_marionette": "Bloodbending: Marionette"
```
Validate: `python -c "import json;json.load(open('src/main/resources/assets/avatarbending/lang/en_us.json',encoding='utf-8'));print('ok')"`.

- [ ] **Step 4: Write the eclipse sweep, koi-stripping and positive-control GameTests**

```java
package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterAbilities;
import com.avatarbending.ability.water.WaterAbility;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** The eclipse is total (spec 2.1): all 47 ids refused, nothing spent; ordinary days cast. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterRosterGameTests {
    private WaterRosterGameTests() {}

    private static String[] allRoots() {
        return WaterAbilityIds.FAMILIES.stream().map(WaterAbilityIds.Family::root).toArray(String[]::new);
    }

    private static void assertAllRefused(GameTestHelper h, ServerPlayer caster, BenderState state, String why) {
        List<WaterAbility> all = WaterAbilities.all();
        h.assertTrue(all.size() == 47, "setup: 47 water abilities registered, got " + all.size());
        for (WaterAbility a : all) {
            state.chi().setAbsolute(state.chi().getMax());
            float before = state.chi().get();
            boolean cast = cast(caster, state, a.name(), 1f);
            h.assertFalse(cast, why + ": " + a.id() + " must be refused");
            h.assertTrue(state.chi().get() == before, why + ": no chi spent on " + a.id());
            h.assertTrue(state.cooldowns().isReady(a.id()), why + ": no cooldown set on " + a.id());
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH_ECLIPSE)
    public static void everyFamilyIsRefusedDuringALunarEclipse(GameTestHelper h) {
        eclipseNight(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 4, 4, 8, 8);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, allRoots());
        assertAllRefused(h, caster, state, "lunar eclipse");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aKoiStrippedBenderCannotBendAtAll(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 4, 4, 8, 8);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, allRoots());
        WaterProfile profile = WaterProfiles.get(caster);
        profile.setEclipseStrippedUntilDay(h.getLevel().getDayTime() / 24000L + 30);
        WaterProfiles.save(caster, profile);
        assertAllRefused(h, caster, state, "koi-stripped (spec section 6)");
        h.succeed();
    }

    /** Positive control: on an ordinary day with water at hand, every root except bloodbending casts. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void everyRootCastsOnAnOrdinaryDay(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        pool(h, 4, 4, 8, 8);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.MASTER, allRoots());
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            if (f.root().equals(WaterAbilityIds.BLOODBENDING)) continue;   // full moon only: Task 16
            state.chi().setAbsolute(state.chi().getMax());
            h.assertTrue(cast(caster, state, f.root(), 0f), f.root() + " must be castable on an ordinary day");
        }
        for (com.avatarbending.entity.water.WaterConstruct c : inTest(h, com.avatarbending.entity.water.WaterConstruct.class)) {
            c.discard();
        }
        h.succeed();
    }
}
```

- [ ] **Step 5: Run everything; prove the sweep can fail**

Run UNIT (roster + lang pass), BUILD, GAMETEST (+3). Break-to-red, restoring after each:
1. `AbilityCaster`: remove the `if (!verdict.allowed()) return false;` line (Task 6 hook). Expected RED:
   `everyfamilyisrefusedduringalunareclipse failed! lunar eclipse: avatarbending:stream_the_water must be refused`.
2. Comment out `out.addAll(IceSled.family());` in `WaterAbilities.build()`. Expected RED:
   `WaterRosterTest ... missing avatarbending:ice_sled` and `setup: 47 water abilities registered, got 44`.
3. Delete the `water_whip_kick` lang line. Expected RED: `WaterLangTest ... missing lang key ability.avatarbending.water_whip_kick`.

- [ ] **Step 6: Commit**

```bash
git add src/test/java/com/avatarbending/ability/water/WaterRosterTest.java src/test/java/com/avatarbending/ability/water/WaterLangTest.java src/main/java/com/avatarbending/gametest/water/WaterRosterGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "test(water): 16-family / 47-id roster, eclipse and koi sweeps, positive control, lang names

Co-Authored-By: Claude Opus 5 <noreply@anthropic.com>"
```

---

### Task 18: Final verification

- Amendment (Task 1): the engine-touch list in the ledger line also includes the `CastRules.check(state, ability, waiveFamily)` overload (R-T1-3), the `AbilityGameTestSupport.cullStrays` type widening (R-T1-6), and `VfxRamp` ids 16-20 (R-T1-4); the deferred B/C tests (R-T1-2) are listed in the hand-back.

**Files:** none new (ledger only).

- [ ] **Step 1: Full suites**

Run BUILD, UNIT, GAMETEST. Expected: BUILD SUCCESSFUL; unit tests = Task 1 baseline + 42 new
(WaterAbilityIds 6, WaterCastRules 13, MeltQueue 3, IceMeltData 1, WaterRamps 2, WaterDropOptions 2,
WaterVfxCodec 1, ShieldMath 3, ConeMath 3, SpoutMath 3, BloodbendingRules 2, WaterRoster 2, WaterLang 1
— recount from the log and record the real number); GameTests = Task 1 baseline + 77 (Tasks 3-17:
2+7+4+3+5+8+7+6+7+7+6+7+5+3) across
batches `water`, `water_eclipse`, `water_full_moon`, `water_bloodbending_off`, `water_rain`
(recount from the log). `All N required tests passed`. The GameTest server is a dedicated-server
distribution, so a green run also proves no client class is reachable from server code.

- [ ] **Step 2: Purity and boundary**

```bash
grep -rln "import net.minecraft\|import net.minecraftforge" src/main/java/com/avatarbending/core/water/{WaterAbilityIds,WaterCastRules,MeltQueue,ShieldMath,ConeMath,SpoutMath,BloodbendingRules}.java src/main/java/com/avatarbending/primitive/water/WaterRamps.java
```
Expected: no output (all pure). `ClientBoundaryTest` passed in Step 1 (check the XML shows `skipped="0"`).

- [ ] **Step 3: `runClient` log check (no GUI interaction — CONTROLLER_RULES)**

```bash
cd /c/Users/alonl/avatar_wt/phase-2-water
python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runClient --console=plain > .superpowers/sdd/phase-2/d-runclient.log 2>&1 &
```
Wait (Monitor with an until-loop on the log) until it contains `Sound engine started` or
`Created: .* textures-atlas` for the particle atlas, or an exception. Then:
```bash
grep -nE "avatarbending.*(Exception|Error|missing|Failed to load|Unable to)|water_drop|huu_vine" .superpowers/sdd/phase-2/d-runclient.log | head -40
```
Expected: no error lines about `avatarbending:water_drop` (particle json / sprite), `water_drop_sheet`,
`textures/entity/water/huu_vine.png`, entity renderers or the `water_bending` damage type. Stop ONLY
the client process this command started (its java child; find it by the command line containing
`phase-2-water` and `runClient`), never touch the window. Record the result.

- [ ] **Step 4: Ledger and hand-off**

Append to `.superpowers/sdd/phase-2/progress.md`:
`Task D18: complete — unit <n>, GameTests <m> (batches water/eclipse/full_moon/bloodbending_off/rain), runClient log clean|<issues>; engine touches: FireWorldEdit visibility (D4), VfxRamp +5 (D5), ClientVfxHandler hook (D5), AbilityCaster CastGates (D6), BenderCapability water branch (D6), Abilities.bootstrap line (D6)`.
Every engine touch listed there is what the six-plan merge must preserve.

---

## Rulings made by this plan (ledger them as `Ruling: ...` when the controller adopts the plan)

| # | Ruling | Why | Cost if wrong |
|---|---|---|---|
| R-D1 | A per-element `server/CastGates` hook in 1D's `AbilityCaster.tryCast` (refuse before spend, cost multiplier, commit after spend) | spec 2.1 gates must refuse without spending and change the cost; the one cast path is 1D's (R-CAST) | a 4-line engine edit to re-apply if 1D rewrites `tryCast` |
| R-D2 | `phase_change_counter` may be cast unlearned while `SpiritOasisRite.isRiteArmed` — the only unlearned allowance | P-6: the rite *grants* Phase Change, yet the contract names `phase_change_counter` as the move that completes it | if Plan C expected another path, the allowance is dead code (tested both ways) |
| R-D3 | Placed ice melts back to exactly what it replaced (air, or the water source it froze); melts post no block event; unloaded entries retry; SavedData survives restart | D2 says "melt on a timer"; melting walls into free water would flood; vanilla ice melt posts no event | a flag flip to melt to water always |
| R-D4 | `water_bending` damage type joins no vanilla tag | is_drowning/is_freezing tie combat to game rules (and x5 vs blazes); not a projectile; not fire | balance only |
| R-D5 | "hold L" variants switch at charge >= 0.6 (Ice Spear's iceberg spike, Ice Prison's dome, Ice Breath's mist, Plantbending's vine) | 1D R-INPUT: hold = charge on the same id; the spec gives these hold behaviours distinct shapes | the threshold constant `WaterCast.HOLD_THRESHOLD` |
| R-D6 | Water GameTests run only in named batches (`water`, `water_eclipse`, `water_full_moon`, `water_bloodbending_off`, `water_rain`) that each set time/weather/config at start; biome tests restore the original biome | day time, weather and config are level-global; vanilla runs batches sequentially | none (test harness) |
| R-D7 | Liquid/vapor constructs stream water_drop particles via a sustained handle updated every 2 ticks; ICE renders the vanilla ice block model (except frozen rain, cloak tips, blood hold) | the user brief; the block model is master 5.4's construct tier | packet volume per construct (bounded: one handle each) |
| R-D8 | Sounds are looked up by id (`avatarbending:water.*`) with a vanilla fallback logged once at error | compiles independently of Plan B's field names; CONTROLLER_RULES "log at error" | none |
| R-D9 | If 1D's `FireWorldEdit.place/breakBlock` are still private, widen them to public (visibility only) rather than copy the routine | one corrected routine for every element (Amendment 3) | a trivial merge conflict |
| R-D10 | One public class per family; the three variants are registered instances | satisfies R-A's reason (every registered type is a referenceable public class) with 16 files, not 47 | none |
| R-D11 | Water GameTests use channel-less networked players (not added to the level); `WaterConstruct` keeps a direct owner reference for them | detached players NPE on sends; 1D's `owner()` resolves via the player list | none |
| R-D12 | Every water cast aimed at a `WaterBendingTarget` within 16 blocks notifies it (Plan C's canal lock) | spec 3: the lock "responds to a water ability being cast at the lock stone" | a lock also opened by a cast that was "aimed past" it |

---

## API verification

Mappings/jars used: `C:\Users\alonl\.gradle\caches\forge_gradle\minecraft_user_repo\net\minecraftforge\forge\1.20.1-47.4.23_mapped_official_1.20.1\forge-1.20.1-47.4.23_mapped_official_1.20.1.jar` (javap, official names),
eventbus 6.x and fmlcore 1.20.1-47.4.23 jars from the Gradle cache, the vanilla 1.20.1 `client-extra.jar` (data files), and
committed repository code (`5727180`, 1D `ea4e88c`).

| Name | Where verified | Verdict |
|---|---|---|
| `ServerLevel.setDayTime(long)`, `getDayTime`, `getGameTime`, `setWeatherParameters(int,int,boolean,boolean)`, `isRaining`, `isRainingAt(BlockPos)`, `getDataStorage`, `getEntity(UUID)` | javap ServerLevel/Level | OK |
| `Level.setRainLevel(float)`, `setThunderLevel(float)`; `isRaining()` = `getRainLevel(1) > 0.2` | javap -c Level | OK (why the harness sets the rain level) |
| `DimensionDataStorage.computeIfAbsent(Function, Supplier, String)`, `SavedData.save(CompoundTag)`, `setDirty()` | javap | OK (no `SavedData.Factory` in 1.20.1) |
| `Entity`: `getAddEntityPacket()` (concrete), protected abstract `defineSynchedData/readAdditionalSaveData/addAdditionalSaveData`, `entityData`, `hurtMarked`, `setTicksFrozen/getTicksFrozen/getTicksRequiredToFreeze`, `resetFallDistance`, `startRiding(Entity,boolean)`, `getVehicle`, `ejectPassengers`, `setNoGravity/isNoGravity`, `getPersistentData`, `saveWithoutId`, `load`, `clearFire`, `isInWater`, `getEyePosition`, `getLookAngle`, `distanceToSqr(Entity/Vec3)`, `remove(RemovalReason)`, `discard`, `isRemoved`, `getRandom` | javap Entity | OK |
| `LivingEntity`: `heal`, `getHealth`, `setHealth`, `getMaxHealth`, `addEffect`, `removeEffect`, `hasEffect`, `getEffect`, `knockback(double,double,double)`, `getLastHurtByMob`, `getLastDamageSource`, `swing(InteractionHand)`, `canAttack(LivingEntity)`, protected `shouldDropLoot()` | javap LivingEntity | OK |
| `Mob.doHurtTarget(Entity)`, `setTarget` | javap Mob | OK |
| `IronGolem(EntityType<? extends IronGolem>, Level)`, `createAttributes()`, `setPlayerCreated`, `isPlayerCreated`; `IronGolemRenderer(Context)`, `getTextureLocation(IronGolem)` | javap | OK |
| `Biome.coldEnoughToSnow(BlockPos)`, `getBaseTemperature()`; `LevelReader.getBiome`; `Holder.value/unwrapKey/is(TagKey)` | javap | OK |
| `ProjectileUtil.getEntityHitResult(Level, Entity, Vec3, Vec3, AABB, Predicate)`; `Projectile.getOwner/setOwner` | javap | OK |
| `CropBlock.getAge/getStateForAge/isMaxAge`; `FarmBlock.MOISTURE/MAX_MOISTURE`; `LayeredCauldronBlock.LEVEL`; `BlockStateProperties.WATERLOGGED`; `StateHolder.hasProperty/getValue/setValue`; `BlockStateBase.canSurvive/isAir/getDestroySpeed/blocksMotion/getFluidState`; `FluidState.isSource`; `Block.UPDATE_ALL` | javap | OK |
| `Blocks.{ICE, PACKED_ICE, BLUE_ICE, FROSTED_ICE, WATER, WATER_CAULDRON, CAULDRON, SNOW, SNOW_BLOCK, POWDER_SNOW, MUD, DIRT, COARSE_DIRT, ROOTED_DIRT, FARMLAND, GRASS, TALL_GRASS, FERN, DEAD_BUSH, VINE, KELP, KELP_PLANT, HANGING_ROOTS, MANGROVE_ROOTS, WHEAT, OAK_LEAVES, OAK_SLAB, STONE, GRASS_BLOCK, CHEST, FIRE}`; `BlockTags.{FIRE, ICE, LEAVES, SMALL_FLOWERS, SAPLINGS, CROPS}` | javap Blocks/BlockTags | OK |
| `MobEffects.{MOVEMENT_SLOWDOWN, MOVEMENT_SPEED, POISON, WITHER, CONFUSION, BLINDNESS, INVISIBILITY, FIRE_RESISTANCE}`; `Items.{POTION, GLASS_BOTTLE, MUSHROOM_STEW, BEETROOT_SOUP, RABBIT_STEW, SUSPICIOUS_STEW, BOWL}`; `PotionItem` | javap | OK |
| `SoundEvents.{BUCKET_FILL, PLAYER_SPLASH, GLASS_PLACE, GLASS_BREAK, POWDER_SNOW_STEP, BOAT_PADDLE_WATER, PLAYER_HURT_FREEZE, BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, HONEY_BLOCK_SLIDE, FIRE_EXTINGUISH, VINE_BREAK, AMETHYST_BLOCK_CHIME, WARDEN_HEARTBEAT}` (all plain `SoundEvent`), `SoundEvent.getLocation()` | javap | OK |
| `DamageTypeTags.IS_FIRE/IS_DROWNING/IS_FREEZING/IS_PROJECTILE`; tag contents (`is_drowning` = drown, `is_freezing` = freeze, `is_projectile` list) | javap + client-extra.jar data | OK |
| `new DamageSource(Holder<DamageType>, Entity, Entity)`, `registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow` | committed `FireDamage` (1D `ea4e88c`) | OK |
| `DamageSources.mobAttack(LivingEntity)` | javap | OK |
| `EntityType.Builder.of/sized/clientTrackingRange/updateInterval/build(String)`, `EntityType.create(Level)`, `MobCategory.MISC` | javap | OK |
| `SynchedEntityData.defineId/define/get/set`, `EntityDataSerializers.INT/FLOAT` | javap | OK |
| `CompoundTag.getList(String,int)/putLongArray/getLongArray/putUUID/hasUUID/getUUID/getFloat/contains`, `Tag.TAG_COMPOUND` (byte), `ListTag` | javap | OK |
| `BlockPos.of/asLong/containing/betweenClosed/immutable/getCenter`; `Vec3.lerp/dot/yRot/xRot/directionFromRotation/atCenterOf`; `AABB(6 doubles)`, `AABB(Vec3,Vec3)`, `ofSize`, `inflate`, `contains`, `clip`, `expandTowards`; `Direction.fromYRot/getOpposite/getClockWise/getAxis`, `Direction.Plane.HORIZONTAL` (Iterable), `Axis.isVertical` | javap | OK |
| `ClipContext(Vec3,Vec3,Block,Fluid,Entity)`, `Block.OUTLINE/COLLIDER`, `Fluid.SOURCE_ONLY/NONE` | javap | OK |
| `@GameTest(batch, timeoutTicks, template)`; `GameTestHelper.{absolutePos, absoluteVec, setBlock, getBlockState, spawnWithNoFreeWill, runAfterDelay, succeedWhen, succeed, assertTrue, assertFalse, getLevel}` | javap | OK |
| `/fillbiome` registered unconditionally in `Commands` (not dedicated-only); `Commands.performPrefixedCommand`; `CommandSourceStack.withSuppressedOutput/withPermission` | javap -c Commands | OK |
| `ServerGamePacketListenerImpl(MinecraftServer, Connection, ServerPlayer)`, `Connection(PacketFlow)` | committed `ScrollAndEquipGameTests` | OK |
| `TextureSheetParticle.setSpriteFromAge`; `Particle.{lifetime, age, gravity, friction, hasPhysics, quadSize, setColor, setAlpha, tick, isAlive}`; `ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT`; `ParticleType(boolean, Deserializer)` + `codec()`; `ParticleOptions` methods; `FriendlyByteBuf(ByteBuf)`, `readVarInt/writeVarInt/readFloat/writeFloat` | javap | OK |
| `BlockRenderDispatcher.renderSingleBlock(BlockState, PoseStack, MultiBufferSource, int, int)`, `OverlayTexture.NO_OVERLAY`, `InventoryMenu.BLOCK_ATLAS`, protected `EntityRenderer(Context)` + `shadowRadius`, `Context.getBlockRenderDispatcher` | javap | OK |
| Forge `TickEvent.LevelTickEvent` (`level`, `phase`, `side`), `TickEvent.PlayerTickEvent(Phase, Player)`, `LivingHurtEvent.getSource/getAmount/setAmount`, `EntityAttributeCreationEvent.put`, `RegisterParticleProvidersEvent.registerSpriteSet`, `EntityRenderersEvent.RegisterRenderers.registerEntityRenderer(EntityType<? extends T>, Provider<T>)`, `ForgeConfigSpec.ConfigValue.get/set`, `ForgeRegistries.{SOUND_EVENTS, ITEMS, BLOCKS, PARTICLE_TYPES}` + `getValue/containsKey/getValues/getKey`, `BlockEvent.EntityPlaceEvent.getPos` | javap mapped jar | OK |
| `IEventBus.addListener(Consumer)`, `IEventBus.unregister(Object)` | javap eventbus 6.x | OK |
| `LogicalSide.SERVER` | javap fmlcore 1.20.1-47.4.23 | OK |
| Gson `JsonParser.parseString` (unit-test classpath) | gson 2.10.1 in the Gradle cache (MC dependency) | OK |
| **E2-E16** (`AbilityCaster.tryCast`, `AbilityVariant`, `family()/variant()`, `AbilityRegistry.resolve/familyRoots`, `BendingConstruct` members (`spawn`, `configure`, `owner()`, `constructTick`, `onExpire`, `life`, NBT hooks), `BlockEditBudget`, `FireWorldEdit.place/breakBlock`, `Targeting.cone/sphere/surfacePick/SurfacePick/tether/raycastBlock`, `VfxSpec.Emitter/Ribbon/Shape/HeatSource` ctors, `VfxRamp.colorRamp()`, `VfxEmitter.start/VfxHandle.update/stop`, `ServerVfxEmitter.forEntity`, `ClientVfxHandler` sprite method, `VfxSpecCodec.encode/decode`, the post-1D-Task-4 `BenderCapability` line) | 1D plan + briefs + ledger only | **UNVERIFIED** — not in 1D's committed code; Task 1 Step 6 reconciles each (call sites: Tasks 3-17 as cited per row) |
| Plan A/B/C names (the second table in "Engine names") incl. `WaterProfile` bean names, `WaterSkinItem.fill` semantics, `emotionalAccuracyPenalty` unit, `SpiritOasisRite.arm` | architecture contract only (plans A/B/C not yet written) | **UNVERIFIED** — Task 1 Step 6 |
| `Targeting.sphere` distance semantics (bounding box vs centre) | F2 brief says "choose, document" | **UNVERIFIED** — test geometry keeps targets well inside either reading |
| A detached `ServerPlayer` can `startRiding` a construct (`iceSledLaysIceAcrossWater`) | reasoning over `Entity.startRiding`/`ServerPlayer.startRiding` (teleport via a channel-less connection) | **UNVERIFIED at runtime** — the test asserts it first, so a failure is explicit |

---

## Self-Review

**1. Spec coverage** (every row Plan D owns → task):

| Spec / contract item | Task |
|---|---|
| Merge `phase-1d-fire-abilities`, reconcile engine names | 1 |
| `WaterDamage` custom damage type (1D Amendment 1 pattern), tag decision justified | 3 |
| `WaterWorldEdit` on 1D's corrected routine, master 5.4 water row (move sources, freeze/melt, waterlog, extinguish, hydrate, mud, lay snow, plant grow/wither), `WaterBendingTarget` calls | 4 (plant grow/wither used in 15) |
| D2 melt timers, restart-safe (`MeltQueue` + `IceMeltData` SavedData + ticker) | 4 |
| Water constructs on `BendingConstruct`, phase change on R (D1 via `PhaseChangeRules`), ICE renders the ice block model, liquid via the generic emitter | 7 (+ each construct 8-16) |
| Water particle sprite (greyscale, coloured by the honoured ramp) | 5 |
| `WaterChiSampler` wired next to 1D's fire branch | 6 |
| Cast gates: eclipse / koi-stripped, arm binding (`allowedWhileArmsBound`), source proximity (`canDraw` + water-skin charges), bloodbending full moon + `BLOODBENDING_ENABLED`, full-moon cost/size multipliers, push-pull window opened by #4/#12 | 2 (rules), 6 (wiring), 9 & 13 (window opened), 16 (bloodbending), 17 (sweeps) |
| #1 Stream the Water (L, hold L, R freeze, shift return) | 8 |
| #2 Water Bullet (L, hold L blast, R frozen slug leaves ice, shift snowball) | 8 (+ ring platform 13) |
| #3 Water Whip (L, hold L, R ice whip pull, shift kick D6) | 9 |
| #4 Water Shield (L hold compression caveat, R ice wall that melts, shift sphere) | 9 |
| #5 Ice Claws (condensation; L, R darts, shift gauntlet) | 10 |
| #6 Water Cloak (L auto-parry/grab, R octopus, shift ice spears) | 11 |
| #7 Ice Spear (L, hold L iceberg spike, R discs, shift anchor) | 11 |
| #8 Ice Prison (L creeping ice, hold L dome, R encase + arms bound, shift ice line) | 12 |
| #9 Ice Sled (L sled, R ramp/ladder/hooks, shift mist-step; arm-bound OK) | 12 |
| #10 Ice Breath (L cone freezes water, hold L mist, R steam, shift condense; arm-bound OK) | 10 |
| #11 Water Spout (L height capped by water, R drill, shift maelstrom) | 13 |
| #12 Water Rings (L rings + firing platform, R razor, shift suspending rain D7) | 13 |
| #13 Phase Change (L re-phase, R counter-phase, shift tunnel/pinwheel) + Spirit Oasis rite finish | 14 |
| #14 Healing (L glove, R ally D5, shift cleanse; cannot restore severed bending) | 15 |
| #15 Plantbending (L seize/grow, hold L Huu's vine P-8, R drain/wither, shift liquids) | 15 |
| #16 Bloodbending (full moon, config, master resistance, marionette, no shift) | 16 |
| Sounds: play Plan B's `WaterSounds` events | 3 (every task calls `WaterSoundCues`) |
| Animation: none (P-2), spec reference in each ability's Javadoc | 8-16 (each family class) |
| Roster test (16 families, 47 ids, tiers), eclipse refusal of every family, lang | 17 |
| Final verification (suites, purity, `runClient` log) | 18 |

**2. Placeholder scan.** No "TBD", "TODO", "similar to Task N" or "add validation" in any step; every
step carries its full code. Three places are *explicitly conditional on the Task 1 reconciliation*
and say exactly what to substitute: the `VfxRamp` append form (Task 5 Step 4), the
`ClientVfxHandler` hook's method/parameter name (Task 5 Step 8) and `SpiritOasisRite.arm` in the rite
test (Task 14). The `BenderCapability` edit is written out for both possible merged shapes (Task 6
Step 9).

**3. Type consistency.** `WaterAbility.Spec(name, variant, chiCost, cooldownTicks, castPhase)` is used
identically by all 16 family classes; each family exposes `static List<WaterAbility> family()` added
to `WaterAbilities.build()` in contract order (roots before variants). Every construct is spawned by
`WaterConstruct.spawnFor(ServerLevel, EntityType<T>, ServerPlayer, Vec3, int, WaterPhase, float)`,
registered in `WaterEntities` with the factory `X::new` matching its `(EntityType<? extends X>, Level)`
constructor, and rendered by `WaterConstructRenderer` (Huu's vine by `HuuVineRenderer`). All damage is
`WaterDamage.source(...)`; all block edits go through `WaterWorldEdit` → `FireWorldEdit.place/breakBlock`
with a `BlockEditBudget` from `WaterWorldEdit.budget(cap)`; all ice placement is `placeIce(..., freeze,
packed, cap)` so every placed block is melt-scheduled. `WaterCast.Power` is created once per cast in
`WaterAbility.execute`. Test counts: 42 new unit tests, 77 new GameTests (Task 18 lists the split).

**4. Checked against CONTROLLER_RULES.** Every ray-derived placement seeds with
`hit.getBlockPos().relative(hit.getDirection())` or bores along `hit.getDirection().getOpposite()`
(drill, tunnel); the three `BlockPos.containing` uses sample cells along a walk (whip kick stream,
creeping ice path, sled motion) and are commented as such. The +Z wall test (Task 8) is the regression
shape of the 1A Critical. Every guard test has a break-to-red step.

---

## What this plan deliberately does not include

| Excluded | Owner |
|---|---|
| Pure water rules and profile (`WaterPhase`, `LunarCalendar`, `LunarEclipseSchedule`, `WaterChiConditions`, `WaterSourceRules`, `WaterPassives`, `PhaseChangeRules`, `MeltTimer`, `WaterEditRules`, `WaterProfile(s)`, `WaterProgression`, `WaterSourceScanner`, `WaterChiSampler`, `HeldWaterTracker`), `WaterConfig`, `LunarEvents` (full-moon cue, eclipse messages), `WaterPassiveHandler` (healer's touch, D9 Adept promotion, lightning conductivity damage) | Plan A |
| Every `WaterSounds` event, `sounds.json` composites and the 8 Tier-3 ElevenLabs generations; water skin, vial of Spirit Oasis water, weapons, armour and all other section-5 items | Plan B |
| Scroll items and `hama_scroll` (and the bloodbender flag it sets), the canal lock stone (`WaterBendingTarget`), the Spirit Oasis offering/koi/eclipse-on-harm and rite **arming**, the awakening and healing-hut trials, all structures and loot | Plan C |
| Engine seams themselves (`AbilityCaster`, families/variants, `BendingConstruct`, `BlockEditBudget`, `FireWorldEdit`, `Targeting` primitives, generic `VfxSpec`/codec/handles/interpreter) — Plan D only adds the smallest hooks listed in its ledger | Plan 1D |
| playerAnimator clips for water (each ability's reference is in its Javadoc) | later animation pass (ruling P-2; Plan 1C owns the layer) |
| Style variants Northern / Southern / Foggy Swamp, spiritbending, the submarine (D12), bending severing, psychic bloodbending | deferred (P-8, spec 2.3, D12) |
| Hostile/neutral NPC reactions to a bloodbender | Phase 5 NPCs (P-3) |
