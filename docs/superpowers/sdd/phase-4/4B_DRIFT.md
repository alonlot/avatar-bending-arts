# Plan 4B (air abilities) - Task 0 drift check against the real tree

Checked: branch `lane-air` @ 7b27c76 (= origin/dev; lane-earth / lane-water / untitled-session have
no commits beyond dev yet). Plan: `docs/superpowers/plans/2026-10-02-phase-4-air-b-abilities.md`
(written against `0d4130c`). Paths below are under `src/main/java/com/avatarbending/` unless they start
with `src/test`, `docs`, `build_scripts` or `src/main/resources`. Read-only check: nothing built, nothing edited.

Severity: **blocks** = the plan text as written fails to compile, fails an existing test, or breaks a
user rule; **adjust** = works but must be changed to match the tree or a newer ruling; **none** = verified as planned.

## 1. Drift table

### 1a. Process / environment (Task 0 and every task)

| # | Plan assumption | Real tree | Sev | Binding amendment |
|---|---|---|---|---|
| P1 | Windows worktree `C:\Users\alonl\avatar_wt\phase-4-air`, branch `phase-4-air`; Gradle via `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew ...` | Linux cloud container, branch `lane-air` from `origin/dev`; `docs/superpowers/sdd/LANE_RULES.md`; integration `progress.md` env notes | blocks | Run `./gradlew <args> --console=plain` from the worktree root (`--max-workers=1` on a cold cache, else 2). At most two Gradle runs per container at once (a runClient counts). Merge `origin/dev` at the start of each work block, not `master`. |
| P2 | Ledger `.superpowers/sdd/phase-4/progress.md`, never committed | `docs/superpowers/sdd/phase-4/progress.md` (tracked) | adjust | Ledger in `docs/superpowers/sdd/phase-4/progress.md` and commit it (LANE_RULES "Process"). |
| P3 | Commit trailer `Co-Authored-By: Claude Sonnet 5.5`; `git -c user.email=...` fallback | LANE_RULES: trailer `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` plus the session's `Claude-Session:` line; no model names in code/docs | adjust | Use the two trailer lines from the session's system reminder. No personal-identity `git -c` fallback. |
| P4 | `runGameTestServer` once, only in Task 27 (R4B-GT-ONCE) | LANE_RULES: `./gradlew test` and `runGameTestServer` must be green before "ready to merge"; one known fire flake | adjust | Keep the "GameTests written per task" rule, but you may run `runGameTestServer` per batch (cloud has no shared lock). Task 27 still does the sabotage runs. |
| P5 | No visual evidence step | LANE_RULES "Evidence": record each ability with `build_scripts/showcase/run_showcase.sh <id>` (branch `recorder`, not on dev yet), read the contact sheet, commit `docs/superpowers/evidence/air/<ability>.jpg` + a judgement in progress.md | adjust | Add evidence as step 10 of every ability task (9-26), once the recorder is merged. Until then ledger "evidence pending" per task. |
| P6 | 4B adds **nothing** to `sounds.json`; every sound via Plan 4C's `AirCueTable` / `AirSounds.play` (D13) | 4C not executed. Coordinator ruling (header of `build_scripts/air/generate_air_sounds.py:1-13`, commit b17716c): **lane-air owns the air sound catalog and every ability cue**, ElevenLabs-generated once, `ABILITY_CUES` names `<family>_<beat>`, OGG in `assets/avatarbending/sounds/air/<name>.ogg`, manifest `build_scripts/air/air_sounds_manifest.json` = test oracle; lane-air-world appends WORLD cues | blocks | 4B now generates its ability cues (fill `ABILITY_CUES`, one cue first, then batch, `ELEVENLABS_KEY_VIA_PROXY=1`), adds the `air.<name>` entries to `sounds.json` in one contiguous block, and registers them in an air sound registry (see S1-S3 below). `AirLinks.cueFor` keeps its signature but plays 4B's own cue table, not 4C's. |
| P7 | Animation quality: clips from the pose reference | LANE_RULES "Quality bar": air = Baguazhang circle walking/evasive spirals; key head AND legs; long anticipation and follow-through; 1-2.5 s signature moves; varied easing | adjust | Task 8 generator must key head and legs on every clip and give each family's release 1-2.5 s with anticipation/follow-through; record it in AirClipJsonTest (length bounds). |
| P8 | Renderers: plan's own `client/air/AirConstructRenderers` with a private `NoopRenderer` | LANE_RULES: element renderers live in their own class (water: `client/water/WaterConstructRenderers.java`), `client/ConstructRenderers` belongs to the vfx-engine lane; new construct geometry comes from `vfx-engine` | none | As planned (own class, own NoopRenderer). Keep each construct's look in `AirVfx` so it can be re-skinned when vfx-engine lands. |

### 1b. Prerequisites D1-D14 (Task 0 Step 3)

| D | Plan assumption | Real tree | Sev | Amendment |
|---|---|---|---|---|
| D1 | 1D foundation at `0d4130c` | 1D finished on master and merged into dev (chi bar, cooldown hints, creative free-bending, CastGates from water) | adjust | See section 1c. |
| D2 | `AirState`, `AirData`, `AirCapability.sync`, `AirBenders` | present: `core/air/AirState.java:27-72` (`getAttachment/setAttachment/isGliding/setGliding`), `core/air/AirData.java:32` `of(Player)`, `core/air/AirCapability.java:93` `sync(ServerPlayer)`, `core/air/AirBenders.java:14-24` | none | - |
| D3 | `SpiritualAwareness` band API | present `core/air/SpiritualAwareness.java:44` `regenMultiplier(float,float)`, `:49` `cooldownMultiplier(float,float)`, `:55` `misfires(float attachment,float charge,float roll)` (returns false for charge<=0), `:69` `canFlyUnassisted(AirState,int,int)` | none | - |
| D4 | `AirChiSampler.multiplier(Player)` | present `core/air/AirChiSampler.java:31` | none | - |
| D5 | `BisonWhistleItem.blow(ServerPlayer,double)`, `FruitPieItem` | present `item/air/BisonWhistleItem.java:56` (`CALL_RANGE=48` :30), `FruitPieItem`; `AirItems.FRUIT_PIE_ORANGE` :55, `BISON_WHISTLE` :43 | adjust | Batch-2 review minor n3 (cleanup commit in flight) wants `blow` clamped to a MAX range: the clamp must be >= 96 or R4B-AMPLIFY (2x48) is silently cut. Check after the cleanup lands. |
| D6 | `AirClothingHandler.bonusFor(Player).chiRegen()` | present `core/air/AirClothingHandler.java:40`, `AirClothing.Bonus(speed,jumpBoost,chiRegen,attachmentResistance,gliderDrainFactor)` `core/air/AirClothing.java:39` | none | - |
| D7 | `SpiritualAwarenessHandler.carriedUnits/storedUnits(Player)` | present `core/air/SpiritualAwarenessHandler.java:64,76` | none | - |
| D8 | `AirEncounters.onAirAbilityHit` (4A T9) | **MISSING** (`core/air/AirEncounters.java`) | blocks Task 2 as written | 4A Task 9. See section 3 for running without it. |
| D9 | `StaffFocus.Stat/Kind/isStaff`, `AirFocus.multiplier/kindFor` (4A T10) | **MISSING** (`core/air/StaffFocus.java`, `item/air/AirFocus.java`) | blocks Task 2 as written | 4A Task 10 (4A plan defines `StaffFocus.Kind{NONE,AIRBENDER_STAFF,MECHANIST_GLIDER,METAL_FANS}`, `Stat{RANGE,RADIUS,DAMAGE}`, `AirFocus.multiplier(LivingEntity, Stat)`, `kindFor(LivingEntity)` - same names the plan uses). |
| D10 | `GliderController` sets `AirState.isGliding()` (4A T11) | flag exists (`AirState.java:71-72`); `GliderController`, `AirItems.AIRBENDER_STAFF` **MISSING** | adjust | Task 26 compiles (reads the flag only) but the glide pose is inert until 4A T11. Task 22's staff GameTest needs `AirItems.AIRBENDER_STAFF` (4A T11). |
| D11 | `MasterBrackets.ORDER/YANGCHEN` (4C T2) | **MISSING** | adjust | Only Task 27's roster test uses it (Task 25 mentions it in Javadoc only). |
| D12 | `AirTempleHooks.*`, `AirHit`, `WindChimesBlock.ringByAir` (4C T7-9) | **MISSING** (`world/air/`, `block/air/WindChimesBlock.java`) | blocks Task 2 as written | 4C. See section 3. |
| D13 | `AirCueTable`, `AirSounds.play` (4C T13) | **MISSING**, and superseded by P6 | blocks Task 2 as written | 4B builds its own cue table + registry (S1-S3). |
| D14 | 4C T14 hero cues | n/a | none | Superseded by P6 (lane-air generates ability cues). |
| - | `Abilities.bootstrap` FireAbilities line (D-1D-NEXT) | `ability/Abilities.java:28` FireAbilities, `:29` `WaterAbilities.registerAll(REGISTRY)`, `:30` `bootstrapped = true;` | none | Insert the AirAbilities line between :29 and :30 (as planned). |

### 1c. Engine API (Tasks 1-8 and the ability tasks)

| # | Plan assumption | Real tree (file:line, signature) | Sev | Binding amendment |
|---|---|---|---|---|
| E1 | `Ability` members `id, element, requiredTier, chiCost, cooldownTicks, translationKey, family, variant` | `ability/Ability.java:10-66` - same, **plus `default boolean usesCharge() { return false; }` (:58)** | **blocks** | `AbilityCaster` zeroes the charge of any ability that does not override it (`CastRules.effectiveCharge`, `ability/CastRules.java:98`). As written `AirTechnique` never sees a charge: every hold (R4B-HOLD), every charged scaling and every misfire (`misfires` needs charge>0) is dead. Add `usesCharge()` to `AirTechnique` from a new `AirTuning.Entry` column `boolean charged` (true iff the body reads `c.charge()`; R-INT-4 parity: default true, false only for bodies that never read it, e.g. `directed_funnel_aim`, `breath_of_wind_amplify`). Chi is then billed `chi*(1+charge)` only for those. |
| E2 | `ChargeUsageTest` not mentioned | `src/test/java/com/avatarbending/ability/ChargeUsageTest.java:21-30` pins the EXACT set of `usesCharge()` ids across `REGISTRY.all()` (fire only) | **blocks** | The first air family registered breaks it. Ledgered shared-test touch: filter that test to `Element.FIRE` (as `FireRosterTest.java:157` already does) and add `AirChargeUsageTest` pinning the air set from `AirTuning`. |
| E3 | Lang per id: `ability.avatarbending.<path>` only | `src/test/.../ability/AbilityLangTest.java:176-215`: EVERY registered ability needs `ability.avatarbending.<path>` (<=48 chars) AND `ability.avatarbending.<path>.desc` (longer than the name). `KeyHintOverlay` (`client/KeyHintOverlay.java:37,185`) reads `hint.avatarbending.<path>` and `.charged`; `HintLangTest.java:75-97`: hints <=48 chars, `.charged` only on `usesCharge()` ids | **blocks** (AbilityLangTest) | Step 6 of every ability task adds, per id: name, `.desc` (a sentence, longer than the name), `hint.avatarbending.<path>` (<=48 chars) and, for `charged` ids, `hint.avatarbending.<path>.charged`. Variant names keep the `Family: Variant` form (`KeyHintLines.variantName`, `primitive/KeyHintLines.java:142`). Add an `AirHintLangTest` (copy of the fire one filtered to AIR). |
| E4 | `LightningDefinitionTest` not mentioned | `src/test/.../ability/LightningDefinitionTest.java:30-42`: Lightning (30 chi / 200 cd, `ability/fire/LightningCurve.java:22-23`) must STRICTLY out-cost and out-cooldown **every registered ability** | **blocks** | Air rows with cooldown >= 200: `air_shield_cocoon` 200, `tornado_merge` 240, `air_spout_cloud` 300, `spiritual_projection`(+`_seek`) 400, `yangchen_suffocation` 600. Ledgered shared-test touch: scope that loop to `Element.FIRE` (its own message says "most expensive Fire ability"). Do not retune air to satisfy a fire test. |
| E5 | `AbilityCaster.tryCast` validates, spends chi, sets cooldown, executes | `server/AbilityCaster.java:48-93`: `canAct` -> `CastRules.check(state, ability, eclipse, freeCasting, waiveFamily)` (:61) -> `effectiveCharge` (:68) -> **`CastGates.check` (:71)** (deny -> `CastResult.gateDenied`, nothing spent) -> cost `chiCost*(1+charge)*verdict.costMultiplier()` (:73) -> **only if not creative (`freeCasting = getAbilities().instabuild`, :58)**: spend + `cooldowns().set(id, cooldownTicks)` (:75-78) -> `verdict.onCommit()` (:79) -> cast window + `execute` (:82-88) -> `BenderCapability.sync` if connected (:91) | adjust | R4B-SPIRIT-WIRING stays in `AirTechnique.execute`, but the cooldown re-set must be skipped in creative: `if (!player.getAbilities().instabuild) ctx.state().cooldowns().set(...)` (user rule: creative = no chi, no cooldown). |
| E6 | `CastRules.check` (NOT_EQUIPPED) | `ability/CastRules.java:75-85` 5-arg form; creative skips only the cooldown check (:80); tier is checked per VARIANT (:82) | none | R-BRACKET-TIER and the MASTER variants work as planned. |
| E7 | (absent) | `server/CastGates.java:20-61`: per-element `Gate.check(player,state,ability,charge) -> Verdict(allowed,costMultiplier,denyKey,onCommit)`, `register(Element,Gate)` (:44); water registers its gate inside its registration hook (`ability/water/WaterAbilities.java:21`). A `GATE_DENIED` with a null/empty key shows nothing (`primitive/RefusalMessages.java:48`) and `CUseAbilityPacket.release` then broadcasts RECOVER | adjust | R4B-CHANNEL's release guard (`AirChannels.guard`, a cooldown) does NOT work in creative, where cooldowns are not checked: the release of the re-press would restart the channel. Register `CastGates.register(Element.AIR, ...)` in `AirAbilities.bootstrap` whose `check` returns `Verdict.deny(null)` while `AirChannels` has an active release guard for the ability's family (silent refusal, RECOVER broadcast, nothing spent). Keep the cooldown guard for the hint panel. |
| E8 | Channels drain chi every tick (`state.chi().spend(r.drain)`) | No per-tick drain precedent in the engine; creative never pays chi (`AbilityCaster.java:75`) | adjust | `AirChannels.tickPlayer`: skip the drain AND the chi-out end when `player.getAbilities().instabuild`. |
| E9 | `BenderCapability` chi line 77 is plain `state.chi().tick(0.25f, 1.0f)` (form A) or 1D's `if FIRE ... else` (form B) | `core/BenderCapability.java:77-87`: `if (FIRE) FireChiSampler.tickRegen` / `else if (WATER) { if (tickCount % 10 == 0) WaterChiSampler.tick(player, chi, 10); }` / `else state.chi().tick(0.25f, 1.0f);` | adjust | **Form C**: insert one `} else if (state.getElement() == Element.AIR) { AirChiRegen.tickRegen(player, state.chi()); }` between the WATER branch and the final `else` (after :85). `FirePassivesGameTests.otherElementsKeepTheFlatPerTickChiRegeneration` (`gametest/FirePassivesGameTests.java:129`) uses EARTH as control - unaffected. Ledger "form C". |
| E10 | `AbilityContext(player, state, charge, abilityId)`, `vfx()` | `ability/AbilityContext.java:18-35` | none | - |
| E11 | `AbilityRegistry.register/get/familyRoot/all/resolve/chargeId` | `ability/AbilityRegistry.java:30` register (variant needs root registered first, same element, free slot), `:71` get, `:124` familyRoot, `:112` all, `:115` familyRoots, `:137` chargeId, `:163` resolve, `:180` learn | none | - |
| E12 | `AnimationBinding.register(id, clips, strikeSeconds)`, `AnimationClipSet(windup,loop,release,modifier)` | `primitive/AnimationBinding.java:34` (duplicate id throws), `primitive/AnimationClipSet.java:18` (windup+release required) | none | - |
| E13 | (absent) | `src/test/.../animation/AbilityClipJsonTest.java:15-33`: every clip named in `Abilities.ANIMATIONS` must exist as `assets/avatarbending/player_animation/<name>.json` and parse | adjust | Task 8 (all 66 clips) must be merged before the first family hook (Task 9), or `./gradlew test` goes red. Water registers no clips yet; fire has 50 JSONs. |
| E14 | Release clip from the packet's id; fallback RELEASE keyed by the family root | `network/CUseAbilityPacket.java:59-91`: `chargeId` = family root (:73), `CastAnimationRules.phaseAfterRelease` (`primitive/CastAnimationRules.java`) -> RELEASE fallback on the ROOT only if no VFX was emitted (:88-89); `network/ServerVfxEmitter.java:73-79` marks `castStart` only while the cast window is open; `client/anim/CastAnimations.java:116-120` | none | R4B-ANIM (`castPuff` last in every body) is still required. |
| E15 | `CBeginChargePacket.begin` stamps `stampChargeStart(rootId, tick)`, broadcasts WINDUP | `network/CBeginChargePacket.java:68-100`: same; the client always sends begin for the EQUIPPED root on key-down (`client/KeyBinds.java:117-124`), even on cooldown; also starts `LoopingSounds.startBeat(player,"charge",id,Beat.CHARGE,...)` (fire table; air gets nothing) | none | `AirChannels.repressed` via `state.chargeStart()` works. New: `CCancelChargePacket` / `BenderState.cancelCharge` (:115) clear the start when a screen opens - harmless. |
| E16 | `ChargeClock.MAX_CHARGE_TICKS = 30`, `Start(abilityId, tick)` | `core/ChargeClock.java:17,20` | none | - |
| E17 | `ChiPool get/spend/refund/tick` | `core/ChiPool.java:13-41` (`tick(regen, mult)` ignores mult<=0) | none | - |
| E18 | `CooldownTracker set/isReady/remaining` | `core/CooldownTracker.java:11-23` | none | - |
| E19 | `BendingConstruct.spawn(level,type,owner,abilityId,pos,life,beforeAdd)`, `damageOnce`, `hitOnce`, `vfx()`, `ownerId()`, `onExpire`, `canChangeDimensions=false` | `entity/BendingConstruct.java:81-99,102,111,121,134,142,152-178,202-218,253` | none | - |
| E20 | `FireProjectileConstruct` as model; `ProjectileMath`, `Targeting`, `TargetingMath.Vec/inCone`, `HitTracker`, `BlockEditBudget(int)` | `entity/fire/FireProjectileConstruct.java:102-657` (`launch` :175, `Params` record :129, part entities :400-423); `primitive/ProjectileMath.java:17-116`; `primitive/Targeting.java:36` raycastEntity, `:86` raycastBlock, `:102` lookPoint, `:114` cone, `:141` sphere(level,centre,r,exclude), `:169` SurfacePick, `:178` surfacePick; `primitive/TargetingMath.java:23,46`; `primitive/BlockEditBudget.java:12` | none | - |
| E21 | R4B-DEFLECT: any other `BendingConstruct` is dispersed with `discard()` | Since the plan, dev has water (`entity/water/WaterMassConstruct`) and earth entities, and fire has walls/rings/shields/jets that are `BendingConstruct`s; `FireProjectileConstruct.absorb()` (`entity/fire/FireProjectileConstruct.java:500`) is the public "swallowed by a shield" hook that stops the flight VFX first | adjust | In `AirForce.deflect/redirectAlong` (plan lines ~2617-2670): `FireProjectileConstruct` -> `absorb()` (not `discard()`, which leaves its sustained flight effect running up to 10 s); every other non-air construct is left alone (an air shield must not delete an earth wall or a flame wall). |
| E22 | `FireWorldEdit.place` / `breakBlock` are **private** (217, 267); Task 3 Step 1 removes `private` | `primitive/FireWorldEdit.java:288` `public static boolean place(level, actor, pos, face, state, budget)`, `:339` `public static boolean breakBlock(level, actor, pos, state, budget)`; also public `canEdit` :253, `mayEdit` :239 (spawn protection / Adventure) | adjust | **Drop Task 3 Step 1** (no FireWorldEdit edit, no ledger touch). `AirWorldEdit` calls the public routines as written. |
| E23 | `VfxRamp` FIRE..SMOKE (0-3); append `AIR(10)` | `primitive/VfxRamp.java:17-55`: 0-3 fire, **16-20 water** (comment: 16-31 reserved for water, "others append from 4 upward"); stops in `primitive/water/WaterRamps.java` | adjust | `AIR(10, AirRamps.AIR)` with the stops in a pure `primitive/air/AirRamps.java` (water's pattern), append after BLOOD; comment "8-15 reserved for air"; tell the coordinator so earth takes 4-7. |
| E24 | "only the flame sprite honours ramps"; air uses vanilla `cloud`/`poof` + `FLAME_EMBER` with the AIR ramp | `client/vfx/RampSpriteFactories.java:17-34`: an element can register its own ramp-honouring sprite (water: `client/water/WaterParticleClientSetup.java:26`, sprite `ability/water/WaterVfx.java:26`); `ClientVfxHandler` asks it first (:155) | adjust (optional) | Plan approach still valid. Optional: an air wisp sprite registered in `client/air/` via `RampSpriteFactories` (additive FLAME_EMBER brightens only, so a white wind wisp reads better as its own sprite). |
| E25 | `VfxSpec`, `Emitter.point/line/cone/sphere/ring`, `Ribbon(...)`, `Ribbon.anchorTrail`, `Ribbon.arc` | `ability/VfxSpec.java:46-280` (caps :48-57, `FLAME_EMBER` :61, Emitter :107-166, Ribbon :196-237); `ServerVfxHandle.requirePlayable` rejects anchor trails in `play` (`network/ServerVfxHandle.java:58`) | none | - |
| E26 | `VfxHandle` idle expiry 10 s, renew <=100 ticks | `primitive/SustainedEffects.java:34` `IDLE_TIMEOUT_TICKS = 200`; `ability/VfxHandle.java:22,25` | none | - |
| E27 | `AvatarBending` hook: one line "after `FireEntities.register(modBus)`" | `AvatarBending.java:33-38`: Plan 4A air block (comment "keep contiguous") at :33-36 | adjust | Put `AirAbilityEntities.register(modBus)` (and any air SoundEvent registry line) inside the air block, after `AirItems.ITEMS.register(modBus);` (:36). |
| E28 | `AbilityGameTestSupport.cullStrays` generalised to every `BendingConstruct` (R4B-CONTAIN) | `gametest/AbilityGameTestSupport.java:117-140` (fire-only cull); file is shared by fire/water/earth GameTests | adjust | Do not widen the shared cull (a wider cull can delete fire/water/earth constructs that other lanes' tests place near the footprint edge). Add a second, air-only loop (`AirProjectileConstruct` + every `entity/air` type) in the same method, or register an identical listener from `AirAbilityTestSupport`. Ledger it. |
| E29 | GameTest world: open plot, `@GameTest(template = "empty")`, "aimed up: nothing in the way" | R-INT-5: plots sit near y=-60 under ~120 blocks of rock; "empty" template is 16x6x12 (`build_scripts/generate_empty_gametest_structure.py:26-28`), `buildFloor` clears y 0-7 (`AbilityGameTestSupport.java:146-174`); `relYAboveSurface(helper, relX, relZ, clearance)` :82; class comment :65-71 requires `batch = "<classname>"` on every new GameTest class | **blocks** (these tests will fail) | (a) Every new air GameTest class sets its own `batch`. (b) Any test that aims upward, rises or hovers more than ~4 blocks, or needs a long free path or open sky (Task 5 `anUnhitCurrentFliesExactlyItsRange`, Task 18 `aTapFiresABurstOfThreeBullets` pitch -30, Task 22 staff test pitch -40, Task 20 spout `BASE_HEIGHT = 6`, Task 21 tornado ride, Task 26 flight, cloud/spout/scooter hover) places the caster and its floor with `relYAboveSurface` (or aims along the 16-block X axis). (c) R-INT-6: a batch that moves time/weather adds an `@AfterBatch` restore. |
| E30 | `AbilityGameTestSupport.cast/spawnCaster/newDetached/newNetworked/buildFloor/containProjectilesOf` | `:213 cast`, `:223 castResult`, `:233 spawnCaster(helper,x,y,z,yaw,pitch)`, `:254 newDetachedServerPlayer`, `:269 newNetworkedServerPlayer`, `:146 buildFloor`, `:117 containProjectilesOf`, `:187 freshFireState(tier, families...)`; 4A `gametest/air/AirTestSupport.java:48 makeAirBender` (MASTER, no learning) | none | `freshAirState` must learn roots and `equip` the first (CastRules NOT_EQUIPPED). |
| E31 | `ClientBoundaryTest` | `src/test/.../architecture/ClientBoundaryTest.java:46` scans ability, core, primitive, vfx, entity, registry | none | Plan's split already obeys it. Optional: `AirBendingPurityTest` like `src/test/.../core/water/WaterPurityTest.java` for `core/air/bending` pure classes. |
| E32 | Entity registry pattern `FireEntities` (R-MS) | `registry/FireEntities.java:32,42,212`; water `registry/WaterEntities.java` (`ENTITIES`); `AbilityLangTest` pins FIRE's 12 entities only (:219, reads FireEntities.java) | none | `registry/AirAbilityEntities` as planned; add `entity.avatarbending.<id>` names. |
| E33 | `AirWorldEdit` reuses fire routine | also `primitive/EditDropSuppression`, budget charged per attempt after `canEdit`/`mayEdit` | none | - |
| E34 | (absent) | `client/vfx/ChargeEmberCue.java` (fire embers) is opt-in per ability (`registerHoldPose`) | none | Air charge shows no embers - correct. |
| E35 | 4A Task 8 (body passives) not considered | 4A T8 (in progress) adds `ForgeMod.STEP_HEIGHT_ADDITION` +0.5, speed +10%, a dodge `LivingAttackEvent`, and cancels every airbender `LivingFallEvent` | adjust | `AirMotion` attribute modifiers use their own UUIDs (not `AirClothingHandler.SPEED_MODIFIER_ID` nor 4A T8's); fall damage of air channels is already moot for airbenders; AirGuard's LivingAttack handlers must not assume they are the only canceller. |
| E36 | Abilities.mayfly etc. | `com.avatarbending.ability.Abilities` shadows `net.minecraft.world.entity.player.Abilities` | none | Use `player.getAbilities().mayfly` (fully qualified if needed). |

### 1d. Sound (replaces D13)

| # | Plan assumption | Real tree | Sev | Amendment |
|---|---|---|---|---|
| S1 | `AirLinks.cueFor` -> `AirCueTable.forAbility(path)` + `AirSounds.play(level,x,y,z,cue,source)` | Fire: pure `core/sound/FireCueTable.java` (cue name -> `SoundCue(name, List<SoundLayer>)`, `core/sound/SoundCue.java:6`, `SoundLayer(soundId,volume,pitch,delayTicks)` `core/sound/SoundLayer.java:20`) + server player `sound/FireCues.java:61-160` (`play(Level, Entity, cue)`, `playAttached`, delays via `sound/DelayedSounds.java:37`); registry `registry/FireSounds.java:23-55` (`fire.<name>` from a name array) | blocks (Task 2 compile) | Create pure `core/sound/AirCueTable` (cue `<family>_<phase>` -> layers: generated `avatarbending:air.<name>` first, vanilla body layers allowed) and a server `sound/AirCues.play(Level, Vec3, cue)` built like `FireCues.play` (reuse `SoundLayer`, `DelayedSounds`). `AirLinks.cueFor` calls it. |
| S2 | 4C owns `registry/AirSounds` | 4C not executed; lane-air-world may also want `AirSounds` | adjust (coordinate) | One registry class per element (ruling P-32): 4B creates `registry/AirSounds` (DeferredRegister `SOUNDS`, `air.<name>` from the manifest names, like `FireSounds`) and lane-air-world appends WORLD names to the same array. Tell the coordinator before creating it. |
| S3 | no `sounds.json` edit | `assets/avatarbending/sounds.json` holds 44 `fire.*` entries only | adjust | Append the `air.*` entries as one contiguous block; add an air sound wiring test against the manifest (like `src/test/.../sound/FireSoundWiringTest.java`). |

## 2. Per-task amendments (summary)

- **Task 0**: replace every Windows path / heavy.py line (P1). Expected outcome today: D2-D7 ok, D8-D13 MISSING (stop condition hit unless the controller adopts section 3). Chi line is form C (E9).
- **Task 1**: add `charged` (usesCharge) column to `AirTuning.Entry` (E1); test that every R4B-HOLD root (`air_blast`, `breath_of_wind`, `tornado`, `air_scooter`) and every `c.charge()` reader is charged. `AirCastGate` unchanged.
- **Task 2**: `AirTechnique` adds `usesCharge()` (E1) and the creative guard on the cooldown re-set (E5); `AirAbilities.bootstrap` also registers the AIR `CastGates` gate (E7); `AirLinks` sound section rewired (S1); AirLinks section for D8/D9/D12 per section 3; lang adds `.desc` + `hint.*` keys (E3); shared-test touches E2/E4 land with the first family (Task 9), not here.
- **Task 3**: drop Step 1 (E22).
- **Task 4**: `VfxRamp.AIR(10, AirRamps.AIR)` (E23); `AirForce.deflect/redirectAlong` per E21.
- **Task 5**: `AvatarBending` line inside the air block (E27); containment per E28; GameTests per E29.
- **Task 6**: creative-safe drain (E8); release guard also through the CastGate (E7); AirMotion modifier UUIDs (E35).
- **Task 7**: form C (E9).
- **Task 8**: generator meets the LANE_RULES quality bar (P7); must merge before Task 9 (E13).
- **Tasks 9-26**: lang keys (E3), batch names + surface placement (E29), evidence step (P5), sound cues generated per family (P6), E2/E4 test scoping with Task 9.
- **Task 27**: R4B-GT-ONCE relaxed (P4); roster test needs D11; temple integration needs D12.

## 3. Dependencies on Plan 4A (Tasks 8-12) and Plan 4C, per 4B task

Where the dependency is reached: every family body goes through `AirCast.range/radius/damage` (D9 focus) and
`AirCast.cue` (D13, now 4B's own); temple / chime / scooter hooks and `onHitLiving` go through `AirLinks`.

| 4B task | Needs (as written) | Truly needs to be merged first |
|---|---|---|
| 1 roster, clips table, cast gate | D3 | nothing (can start now) |
| 2 AirLinks/AirTechnique/AirCast | D2-D7 (present), D8, D9, D12, D13 | D8 (4A T9), D9 (4A T10), D12 (4C T9) only because AirLinks names them. Sound (D13) no longer needed (S1). |
| 3 AirWorldEdit | none | nothing |
| 4 PushMath/ConeSampler/AirForce/AirVfx | D8 (onHitLiving), D12 (templeEntity) via AirLinks | via Task 2 only |
| 5 AirProjectileConstruct | D12 (templeBlock) via AirLinks | via Task 2 only |
| 6 Channels | AirLinks.cueFor | nothing beyond Task 2 |
| 7 Chi regen | D4, D6 (present) | nothing beyond Task 2 |
| 8 Clips | none | nothing (can start now) |
| 9 Air Blast | D12 (SUSTAINED door hit), D9 | via AirLinks |
| 10 Air Ball | D5 (present), D12 | via AirLinks |
| 11 Air Shield + AirGuard | D9 | via AirLinks |
| 12 Air Swipe, 13 Air Pull, 14 Wind Run, 15 Air Bomb, 17 Funnel, 18 Aircupressure, 20 Spout, 21 Tornado, 23 Concussive Wake, 24 Projection | D9 (focus) only | via AirLinks |
| 16 Breath of Wind | D5 whistle (present; check clamp), D12 `WindChimesBlock.ringByAir` (ringChimesNear), D12 templeBlock | via AirLinks; chimes behaviour only real with 4C |
| 19 Air Scooter | D12 `onAirScooterActive` (invention path) | via AirLinks |
| 22 Air Blades | D9 `holdsStaff`; GameTest needs `AirItems.AIRBENDER_STAFF` | 4A T10 + T11 for the staff GameTest |
| 25 Yangchen | D2 (present) | nothing beyond Task 2 |
| 26 Flight + poses | D2, D3, D7 (present), D10 for the glide pose | 4A T11 only for the glide pose to fire |
| 27 Integration | D11, D12 (+ D13 superseded) | **4C T2 and T7-T9** |
| 28 Final review | all | all |

**Conclusion for the controller.** No 4B task needs 4C before Task 27. The only hard blockers are the
4A/4C names in `AirLinks` (D8, D9, D12). Two ways to start now:
1. Wait for 4A T9-T11 (D8-D10, same lane, sequential), then start 4B with `AirLinks` carrying a 4C
   section of NEUTRAL seams (`templeBlock/templeEntity/scooterActive` return false, `ringChimesNear`
   returns 0), each listed in the ledger as "4C seam, replace when 4C T9 merges". This is a ruling
   change to R4B-PREREQ ("do not stub"), so the controller must make it; Task 27 must assert the
   real hooks (it already does).
2. Start 4B Tasks 1, 3, 8 immediately (no 4A/4C names at all), and Task 2 onward once (1) is ruled.
Tasks 4A T8 and T12 are not 4B dependencies (but see E35 for T8 overlaps).

---

# Engine cheat-sheet for air abilities (real API on dev @ 7b27c76)

All paths under `src/main/java/com/avatarbending/`.

**Define a family (root + variants).** Implement `ability/ServerAbility` (`void execute(AbilityContext)`,
`ServerAbility.java:4`) over `ability/Ability.java:10-66`:
```java
@Override public String id()                 // "avatarbending:air_blast"
@Override public Element element()           // Element.AIR (core/Element.java:6)
@Override public MasteryTier requiredTier()  // NOVICE/ADEPT/MASTER, checked per VARIANT (CastRules.java:82)
@Override public float chiCost()             // billed chi*(1+charge) only if usesCharge()
@Override public int cooldownTicks()         // set by the caster, keyed by this id
@Override public boolean usesCharge()        // MUST be true to receive ctx.charge() (Ability.java:58)
@Override public String family()             // variants: the root id (default = id())
@Override public AbilityVariant variant()    // PRIMARY / MODIFIER (Alt) / SHIFT (sneak) (AbilityVariant.java:9)
```
Model: `ability/fire/FlameShield.java:60-103` (root) + `FlameShieldWall.java` (`family()=FlameShield.ID`,
`variant()=MODIFIER`). Three slots per family only; input precedence modifier > sneak
(`AbilityVariant.fromInput`, :16). Water's data-driven base: `ability/water/WaterAbility.java:22-72`.

**Register.** One line per element in `ability/Abilities.java:21-31` (`bootstrap()`); add
`com.avatarbending.ability.air.AirAbilities.bootstrap(REGISTRY, ANIMATIONS);` before `bootstrapped = true;` (:30).
Per family, like `FlameShield.register` (`FlameShield.java:90-103`):
```java
registry.register(root); registry.register(variant);          // root FIRST (AbilityRegistry.java:30-69)
animations.register(id, new AnimationClipSet(windup, loop, release, modifierOrNull), 0f); // AnimationBinding.java:34
```
An element gate: `CastGates.register(Element.AIR, gate)` (`server/CastGates.java:44`), as
`WaterAbilities.registerAll` does (`ability/water/WaterAbilities.java:21`).

**Cast path (server).** Client: key-down sends `CBeginChargePacket(equippedRoot)` (`client/KeyBinds.java:117-124`);
key-up sends `CUseAbilityPacket(resolve(root, VariantInput.current()))` (:127-139).
Server `CBeginChargePacket.begin` (`network/CBeginChargePacket.java:68`) stamps `state.stampChargeStart(root, tick)` and
broadcasts WINDUP. `CUseAbilityPacket.release` (`network/CUseAbilityPacket.java:59`) measures charge against the root
(`AbilityRegistry.chargeAt`, :146; saturates at `ChargeClock.MAX_CHARGE_TICKS = 30`, `core/ChargeClock.java:17`) and calls
`AbilityCaster.cast` (`server/AbilityCaster.java:48`): checks -> `CastGates.check` -> spend `chiCost*(1+charge)*mult`
and `cooldowns().set(id, cooldownTicks())` **unless creative** (:58,75-78) -> `onCommit` -> `execute` inside the cast
window (:82-88) -> sync. There is no press-time cast: "hold to maintain" = a server-side channel started at release.

**Charge.** `ctx.charge()` in [0,1] only if `usesCharge()`; else always 0 (`CastRules.effectiveCharge`, `CastRules.java:98`).

**Chi.** `ctx.state().chi()` -> `core/ChiPool.java`: `get()`, `canSpend(c)`, `spend(c)` (false = nothing spent), `refund(a)`,
`tick(regen, mult)`. Per-tick drains: skip when `player.getAbilities().instabuild`. Regen branch:
`core/BenderCapability.java:77-87` (add `else if (AIR)` before the final `else`).

**Cooldown.** `ctx.state().cooldowns()` -> `core/CooldownTracker.java:11 set(id,ticks)` (replaces), `:19 isReady`,
`:23 remaining`. The caster already set the base; to stretch it, re-set inside `execute` when not creative.
The key-hint panel shows it (synced after execute).

**Spawn a construct.** Subclass `entity/BendingConstruct.java` (implement `constructTick()`, optional `onExpire()`); spawn with
```java
BendingConstruct.spawn(serverLevel, AirAbilityEntities.X.get(), player, ctx.abilityId(), pos, lifeTicks, e -> e.setup(...)); // :81
```
Inside: `owner()` (:111, may be null), `isOwner(e)` (:121), `damageOnce(target, dmg, src)` (:202; gate side effects on its
boolean), `hitOnce(box, dmg, src)` (:178), `vfx()` (:142, construct emitter, never a cast start), `life` counts down and
discards (:157-166). Projectile reference: `entity/fire/FireProjectileConstruct.java` (`launch(owner, abilityId, Params, lifeTicks)` :175,
swept hit with `primitive/ProjectileMath.java`, part entities :400-423, `absorb()` :500).
Entity type: own `DeferredRegister` like `registry/FireEntities.java:32-45,212` (`MobCategory.MISC`, `clientTrackingRange(4)`,
`updateInterval(1)` for fast movers), hooked in the air block of `AvatarBending.java:33-36`. Client renderer: own class
`@Mod.EventBusSubscriber(bus=MOD, value=Dist.CLIENT)` like `client/water/WaterConstructRenderers.java`, no-op renderer
(`client/ConstructRenderers.java:42` shape).

**Damage.** Data damage type JSON `data/avatarbending/damage_type/<name>.json` (copy `water_bending.json`) + key
`ResourceKey.create(Registries.DAMAGE_TYPE, ...)`, source with the bender as causing entity (model `core/fire/FireDamage`).
Lang `death.attack.avatarbending.<name>[.player|.item]`.

**Send VFX.** `ctx.vfx()` (`ability/AbilityContext.java:32`) -> `ability/VfxEmitter.java`: `play(spec)` (:19, one-shot; while
`execute` runs it is the CAST START: the client plays `ANIMATIONS.clipFor(<this id>, RELEASE)`), `start(spec)` (:23) /
`startAnchored(spec)` (:33) -> `VfxHandle.update(spec)` / `stop()` (`VfxHandle.java:22,25`; renew at least every 200 ticks,
`SustainedEffects.IDLE_TIMEOUT_TICKS`). Build: `VfxSpec.builder().emitter(VfxSpec.Emitter.cone(origin, dir, halfDeg)
.sprite(rl).count(n).lifetime(t).scale(s).speed(v).turbulence(x).ramp(VfxRamp.X).emissive(e)).ribbon(new VfxSpec.Ribbon(points,
width, life, ramp, brightness)).build()` (`ability/VfxSpec.java:72-280`; shapes point/line/cone/sphere/ring :128-136; caps :48-57).
Sprites: `VfxSpec.FLAME_EMBER` (honours ramp) or any vanilla `SimpleParticleType` id (`minecraft:cloud`, `minecraft:poof`); or
an element sprite registered client-side with `client/vfx/RampSpriteFactories.register` (water: `client/water/WaterParticleClientSetup.java:26`).
Ramps: `primitive/VfxRamp.java` (append with an unused wire id; water 16-20).

**Play an animation clip.** Clip files: `src/main/resources/assets/avatarbending/player_animation/<name>.json` (playerAnimator
format; 50 fire clips there; generator precedent `build_scripts/anim_preview/`), named `avatarbending:<name>` in the
`AnimationClipSet`. Automatic: WINDUP on begin (client predicts the equipped root's windup, `client/anim/ChargePrediction.java:36`),
LOOP after the windup ends (`primitive/AnimationChaining.java`), RELEASE from the cast-start VFX (variant id) or the server fallback
(root id, only if nothing was emitted, `primitive/CastAnimationRules.java`), RECOVER on refusal. Manual:
`AnimationSync.broadcastPhase(player, id, AnimationPhase.X)` (`network/AnimationSync.java:37`, null-connection safe; any id bound in
`ANIMATIONS`, need not be an ability). Strike delay: `register(..., strikeSeconds)`; 0 = immediate. Guarded by
`src/test/.../animation/AbilityClipJsonTest.java` (every bound clip must exist and parse).

**Play a sound.** Today only fire has a cue layer: `sound/FireCues.play(Level, Entity, cue)` (:61) /
`play(Level, Vec3, cue)` (:77) / `playAttached(...)` (:121) over the pure `core/sound/FireCueTable`
(`SoundCue`/`SoundLayer`, delays via `sound/DelayedSounds.schedule` :37). Registration: `registry/FireSounds.java:27-55`
(`fire.<name>` events + `sounds.json`). Air: build the same pair for `air.<name>` (see S1-S3); generated audio via
`build_scripts/air/generate_air_sounds.py` (fill `ABILITY_CUES`, names `<family>_<beat>`). Simplest one-off:
`level.playSound(null, x, y, z, SoundEvents.X, SoundSource.PLAYERS, vol, pitch)` (what `BisonWhistleItem.blow` does).

**Push entities.** No engine push helper: vanilla `entity.setDeltaMovement(v)` / `push(x,y,z)` then `entity.hurtMarked = true`
(players need it to receive the velocity). Targets: `primitive/Targeting.java` `cone(player, range, halfDeg)` :114,
`sphere(level, centre, r, exclude)` :141, `raycastEntity(player, range[, accept])` :36/:46, `raycastBlock(player, range)` :86
(use `hit.getBlockPos()` / `.relative(hit.getDirection())`, never `BlockPos.containing(hitLocation)`), `surfacePick` :178,
`lookPoint` :102, `tether` :196. Swallow an enemy fireball: `FireProjectileConstruct.absorb()` (:500).

**World edits.** `primitive/FireWorldEdit.java`: `place(level, actor, pos, face, newState, budget)` :288,
`breakBlock(level, actor, pos, state, budget)` :339 (both public; capture -> event with the bender as actor -> restore on veto;
no drops), guards `canEdit` :253 / `mayEdit` :239; per-cast `new BlockEditBudget(cap)` (`primitive/BlockEditBudget.java:12`).

**Air state (4A).** `AirData.of(player).resolve()` -> `state()` (`core/air/AirData.java:32`; `AirState.getAttachment/
setAttachment/isGliding`, `AirState.java:27-72`); `AirCapability.sync(serverPlayer)` (:93, two packets - not per tick);
`AirBenders.isAirBender(player)` (:20); `SpiritualAwareness.cooldownMultiplier/regenMultiplier/misfires/canFlyUnassisted`
(:44-69); `AirChiSampler.multiplier(player)` (:31); `AirClothingHandler.bonusFor(player).chiRegen()` (:40).

**Refusal messages.** `CastGates.Verdict.deny(langKey)` shows the key on the action bar; `deny(null)` refuses silently
(`primitive/RefusalMessages.java:48`); `CUseAbilityPacket.release` then broadcasts RECOVER.

**GameTest helpers.** `gametest/AbilityGameTestSupport.java`: `spawnCaster(helper, x, y, z, yaw, pitch)` :233 (detached,
no connection, never ticked by the level: drive per-tick logic through public static seams), `newNetworkedServerPlayer` :269,
`cast(player, state, id, charge)` :213 (real `AbilityCaster`), `castResult` :223 (refusal reason), `buildFloor(helper, block)`
:146 (clears y 0-7), `relYAboveSurface(helper, x, z, clearance)` :82 (open sky / tall tests), `containProjectilesOf` :117,
`freshFireState(tier, families...)` :187 (pattern for `freshAirState`: learn roots, equip the first, then set tier),
`fakeContext(player)` :290 (drive packet handlers). Projectile helpers `gametest/ProjectileGameTestSupport.java`
(`watch`, `logAttacksOn`, `blockAttacksOn`). Air: `gametest/air/AirTestSupport.java` (`makeAirBender` :48, `airData` :61).
Every new GameTest class: `@GameTestHolder(AvatarBending.MODID) @PrefixGameTestTemplate(false)`,
`@GameTest(template = "empty", batch = "<className>")`; restore time/weather in an `@AfterBatch`
(`gametest/water/WaterBatchHygiene.java:28`). Plots are underground (R-INT-5).

**Tests that see every registered ability** (an air registration must satisfy them): `ChargeUsageTest`,
`LightningDefinitionTest`, `AbilityLangTest`, `HintLangTest`, `AbilityIdNormalizeTest`, `AbilityClipJsonTest`,
`FireFistsDefinitionTest.bootstrapIsIdempotent` (all under `src/test/java/com/avatarbending/`).
